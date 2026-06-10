package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

enum class SchoolRole {
    ROLE_SELECTION,
    TEACHER,
    STUDENT,
    PARENT
}

data class ParentNotificationLog(
    val id: String = UUID.randomUUID().toString(),
    val studentName: String,
    val parentName: String,
    val parentPhone: String,
    val className: String,
    val messageText: String,
    val timestamp: Long = System.currentTimeMillis(),
    val sentVia: String = "SMS Direct Portal",
    val status: String = "Delivered"
)

class SchoolViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: SchoolRepository
    
    // Core Database Flows
    val students: StateFlow<List<Student>>
    val subjects: StateFlow<List<Subject>>
    val allGrades: StateFlow<List<Grade>>
    val allAttendance: StateFlow<List<Attendance>>
    val allAssignments: StateFlow<List<Assignment>>
    val allBehaviourReports: StateFlow<List<BehaviourReport>>
    val allAnnouncements: StateFlow<List<Announcement>>

    // Role Selection / Session State
    private val _currentRole = MutableStateFlow(SchoolRole.ROLE_SELECTION)
    val currentRole: StateFlow<SchoolRole> = _currentRole.asStateFlow()

    private val _selectedStudent = MutableStateFlow<Student?>(null)
    val selectedStudent: StateFlow<Student?> = _selectedStudent.asStateFlow()

    private val _selectedTerm = MutableStateFlow(4) // Current active term
    val selectedTerm: StateFlow<Int> = _selectedTerm.asStateFlow()

    // Authentication for Secure Teacher Portal
    private val _isTeacherAuthenticated = MutableStateFlow(false)
    val isTeacherAuthenticated: StateFlow<Boolean> = _isTeacherAuthenticated.asStateFlow()

    private val _authErrorMessage = MutableStateFlow<String?>(null)
    val authErrorMessage: StateFlow<String?> = _authErrorMessage.asStateFlow()

    // Authentication for Secure Student Portal
    private val _isStudentAuthenticated = MutableStateFlow(false)
    val isStudentAuthenticated: StateFlow<Boolean> = _isStudentAuthenticated.asStateFlow()

    private val _studentAuthError = MutableStateFlow<String?>(null)
    val studentAuthError: StateFlow<String?> = _studentAuthError.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    // Real-Time Parental Notifications Log
    private val _triggeredNotifications = MutableStateFlow<List<ParentNotificationLog>>(emptyList())
    val triggeredNotifications: StateFlow<List<ParentNotificationLog>> = _triggeredNotifications.asStateFlow()

    // Gemini AI Advice & Performance Insights
    private val _aiInsightText = MutableStateFlow<String?>(null)
    val aiInsightText: StateFlow<String?> = _aiInsightText.asStateFlow()

    private val _isAiInsightLoading = MutableStateFlow(false)
    val isAiInsightLoading: StateFlow<Boolean> = _isAiInsightLoading.asStateFlow()

    init {
        val database = SchoolDatabase.getDatabase(application)
        repository = SchoolRepository(database.schoolDao())

        // Collect database queries as reactive state flows
        students = repository.allStudents.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
        subjects = repository.allSubjects.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
        allGrades = repository.allGrades.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
        allAttendance = repository.allAttendance.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
        allAssignments = repository.allAssignments.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
        allBehaviourReports = repository.allBehaviourReports.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
        allAnnouncements = repository.allAnnouncements.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

        // Set default selected student once roster loads
        viewModelScope.launch {
            students.collect { list ->
                if (_selectedStudent.value == null && list.isNotEmpty()) {
                    _selectedStudent.value = list.first()
                }
            }
        }

        // Try auto-syncing if Firestore parameters exist
        viewModelScope.launch {
            try {
                if (com.example.data.FirestoreManager.isConfigured(application)) {
                    syncWithFirestore()
                }
            } catch (e: Exception) {
                Log.e("SchoolViewModel", "Initial Cloud Sync auto-fail: ${e.message}")
            }
        }
    }

    // --- Role Management ---
    fun selectRole(role: SchoolRole) {
        _currentRole.value = role
        // Erase insights when role shifts
        _aiInsightText.value = null
    }

    fun selectStudent(student: Student) {
        _selectedStudent.value = student
        _aiInsightText.value = null
    }

    fun selectTerm(term: Int) {
        if (term in 1..4) {
            _selectedTerm.value = term
        }
    }

    // --- Teacher Portal Security (PIN match: "1234") ---
    fun authenticateTeacher(enteredPin: String): Boolean {
        return if (enteredPin == "1234") {
            _isTeacherAuthenticated.value = true
            _authErrorMessage.value = null
            true
        } else {
            _authErrorMessage.value = "Access Denied: Invalid Teacher PIN Code"
            false
        }
    }

    fun logoutTeacher() {
        _isTeacherAuthenticated.value = false
    }

    // --- Student Portal Security ---
    fun authenticateStudent(rollNumber: String, pin: String): Boolean {
        if (rollNumber.isBlank() || pin.isBlank()) {
            _studentAuthError.value = "Credentials cannot be blank"
            return false
        }
        val match = students.value.find { it.rollNumber.equals(rollNumber.trim(), ignoreCase = true) }
        return if (match != null && pin == "1234") {
            _selectedStudent.value = match
            _isStudentAuthenticated.value = true
            _studentAuthError.value = null
            true
        } else {
            _studentAuthError.value = "Invalid Student Roll Number or PIN Code"
            false
        }
    }

    fun logoutStudent() {
        _isStudentAuthenticated.value = false
        _studentAuthError.value = null
    }

    // --- Live Firestore synchronization routines ---
    fun pushRecordToFirestore(collectionName: String, docId: String, data: Map<String, Any>) {
        val firestore = com.example.data.FirestoreManager.getFirestore(getApplication()) ?: return
        firestore.collection(collectionName).document(docId).set(data)
            .addOnSuccessListener {
                Log.i("FirestoreSync", "Live synchronized $docId to $collectionName")
            }
            .addOnFailureListener { e ->
                Log.w("FirestoreSync", "Deferred live sync for $docId (offline mode active)", e)
            }
    }

    fun syncWithFirestore() {
        val firestore = com.example.data.FirestoreManager.getFirestore(getApplication()) ?: return
        _isSyncing.value = true
        Log.i("FirestoreSync", "Cloud integration active: performing database sync")
        
        firestore.collection("students").get().addOnSuccessListener { query ->
            if (query.isEmpty) {
                // Seed cloud with current SQLite snapshot if cloud was empty
                uploadLocalSnapshotToCloud()
                _isSyncing.value = false
            } else {
                viewModelScope.launch {
                    try {
                        // 1. Sync students
                        query.documents.forEach { doc ->
                            val s = Student(
                                id = doc.getLong("id")?.toInt() ?: 0,
                                name = doc.getString("name") ?: "",
                                rollNumber = doc.getString("rollNumber") ?: "",
                                gradeLevel = doc.getString("gradeLevel") ?: "",
                                parentName = doc.getString("parentName") ?: "",
                                parentEmail = doc.getString("parentEmail") ?: "",
                                parentPhone = doc.getString("parentPhone") ?: ""
                            )
                            repository.insertStudent(s)
                        }
                        
                        // 2. Sync grades
                        firestore.collection("grades").get().addOnSuccessListener { gQ ->
                            viewModelScope.launch {
                                gQ.documents.forEach { doc ->
                                    val g = Grade(
                                        id = doc.getLong("id")?.toInt() ?: 0,
                                        studentId = doc.getLong("studentId")?.toInt() ?: 0,
                                        subjectId = doc.getLong("subjectId")?.toInt() ?: 0,
                                        term = doc.getLong("term")?.toInt() ?: 4,
                                        category = doc.getString("category") ?: "Exam",
                                        score = doc.getDouble("score") ?: 0.0,
                                        maxScore = doc.getDouble("maxScore") ?: 100.0,
                                        date = doc.getString("date") ?: ""
                                    )
                                    repository.insertGrade(g)
                                }
                            }
                        }

                        // 3. Sync attendance
                        firestore.collection("attendance").get().addOnSuccessListener { aQ ->
                            viewModelScope.launch {
                                aQ.documents.forEach { doc ->
                                    val a = Attendance(
                                        id = doc.getLong("id")?.toInt() ?: 0,
                                        studentId = doc.getLong("studentId")?.toInt() ?: 0,
                                        subjectId = doc.getLong("subjectId")?.toInt() ?: 0,
                                        date = doc.getString("date") ?: "",
                                        status = doc.getString("status") ?: "Present",
                                        term = doc.getLong("term")?.toInt() ?: 4,
                                        parentNotified = doc.getBoolean("parentNotified") ?: false
                                    )
                                    repository.insertAttendance(a)
                                }
                            }
                        }

                        // 4. Sync assignments
                        firestore.collection("assignments").get().addOnSuccessListener { asQ ->
                            viewModelScope.launch {
                                asQ.documents.forEach { doc ->
                                    val h = Assignment(
                                        id = doc.getLong("id")?.toInt() ?: 0,
                                        subjectId = doc.getLong("subjectId")?.toInt() ?: 0,
                                        term = doc.getLong("term")?.toInt() ?: 4,
                                        title = doc.getString("title") ?: "",
                                        description = doc.getString("description") ?: "",
                                        dueDate = doc.getString("dueDate") ?: "",
                                        dateCreated = doc.getString("dateCreated") ?: ""
                                    )
                                    repository.insertAssignment(h)
                                }
                            }
                        }

                        // 5. Sync behaviour reports
                        firestore.collection("behaviour_reports").get().addOnSuccessListener { bQ ->
                            viewModelScope.launch {
                                bQ.documents.forEach { doc ->
                                    val b = BehaviourReport(
                                        id = doc.getLong("id")?.toInt() ?: 0,
                                        studentId = doc.getLong("studentId")?.toInt() ?: 0,
                                        category = doc.getString("category") ?: "Positive",
                                        title = doc.getString("title") ?: "",
                                        description = doc.getString("description") ?: "",
                                        pointsChange = doc.getLong("pointsChange")?.toInt() ?: 0,
                                        date = doc.getString("date") ?: ""
                                    )
                                    repository.insertBehaviourReport(b)
                                }
                            }
                        }

                        // 6. Sync announcements
                        firestore.collection("announcements").get().addOnSuccessListener { nQ ->
                            viewModelScope.launch {
                                nQ.documents.forEach { doc ->
                                    val n = Announcement(
                                        id = doc.getLong("id")?.toInt() ?: 0,
                                        title = doc.getString("title") ?: "",
                                        content = doc.getString("content") ?: "",
                                        author = doc.getString("author") ?: "",
                                        date = doc.getString("date") ?: "",
                                        category = doc.getString("category") ?: "General"
                                    )
                                    repository.insertAnnouncement(n)
                                }
                            }
                        }

                    } catch (ex: Exception) {
                        Log.e("FirestoreSync", "Error writing SQLite replica updates", ex)
                    } finally {
                        _isSyncing.value = false
                    }
                }
            }
        }.addOnFailureListener {
            Log.e("FirestoreSync", "Could not connect to Cloud instance")
            _isSyncing.value = false
        }
    }

    fun uploadLocalSnapshotToCloud() {
        val firestore = com.example.data.FirestoreManager.getFirestore(getApplication()) ?: return
        Log.i("FirestoreSync", "Uploading local snapshots to Cloud...")

        students.value.forEach { s ->
            firestore.collection("students").document("student_${s.id}").set(mapOf(
                "id" to s.id, "name" to s.name, "rollNumber" to s.rollNumber, "gradeLevel" to s.gradeLevel,
                "parentName" to s.parentName, "parentEmail" to s.parentEmail, "parentPhone" to s.parentPhone
            ))
        }
        allGrades.value.forEach { g ->
            firestore.collection("grades").document("grade_${g.id}").set(mapOf(
                "id" to g.id, "studentId" to g.studentId, "subjectId" to g.subjectId, "term" to g.term,
                "category" to g.category, "score" to g.score, "maxScore" to g.maxScore, "date" to g.date
            ))
        }
        allAttendance.value.forEach { a ->
            firestore.collection("attendance").document("attend_${a.id}").set(mapOf(
                "id" to a.id, "studentId" to a.studentId, "subjectId" to a.subjectId,
                "date" to a.date, "status" to a.status, "term" to a.term, "parentNotified" to a.parentNotified
            ))
        }
        allAssignments.value.forEach { h ->
            firestore.collection("assignments").document("assign_${h.id}").set(mapOf(
                "id" to h.id, "subjectId" to h.subjectId, "term" to h.term, "title" to h.title,
                "description" to h.description, "dueDate" to h.dueDate, "dateCreated" to h.dateCreated
            ))
        }
        allBehaviourReports.value.forEach { b ->
            firestore.collection("behaviour_reports").document("report_${b.id}").set(mapOf(
                "id" to b.id, "studentId" to b.studentId, "category" to b.category, "title" to b.title,
                "description" to b.description, "pointsChange" to b.pointsChange, "date" to b.date
            ))
        }
        allAnnouncements.value.forEach { n ->
            firestore.collection("announcements").document("ann_${n.id}").set(mapOf(
                "id" to n.id, "title" to n.title, "content" to n.content, "author" to n.author,
                "date" to n.date, "category" to n.category
            ))
        }
    }

    // ==========================================
    // ACTION HANDLERS (PERSISTENT DATA UPDATES)
// ==========================================

    /**
     * Records a student grade and updates real-time score lists
     */
    fun addGrade(
        studentId: Int,
        subjectId: Int,
        term: Int,
        category: String,
        score: Double,
        maxScore: Double
    ) {
        viewModelScope.launch {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val dateStr = sdf.format(Date())
            repository.insertGrade(
                Grade(
                    studentId = studentId,
                    subjectId = subjectId,
                    term = term,
                    category = category,
                    score = score,
                    maxScore = maxScore,
                    date = dateStr
                )
            )
        }
    }

    /**
     * Publishes a daily assignment and updates notifications
     */
    fun postAssignment(
        subjectId: Int,
        term: Int,
        title: String,
        description: String,
        dueDate: String
    ) {
        viewModelScope.launch {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val todayStr = sdf.format(Date())
            repository.insertAssignment(
                Assignment(
                    subjectId = subjectId,
                    term = term,
                    title = title,
                    description = description,
                    dueDate = dueDate,
                    dateCreated = todayStr
                )
            )
        }
    }

    /**
     * Logs positive or corrective behavioral reports
     */
    fun logBehaviourReport(
        studentId: Int,
        category: String,
        title: String,
        description: String,
        points: Int
    ) {
        viewModelScope.launch {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val dateStr = sdf.format(Date())
            repository.insertBehaviourReport(
                BehaviourReport(
                    studentId = studentId,
                    category = category,
                    title = title,
                    description = description,
                    pointsChange = points,
                    date = dateStr
                )
            )
        }
    }

    /**
     * Saves class attendance. If a student is marked ABSENT, we can trigger
     * a real-time Parent notification either automatically or on teacher button submit.
     */
    fun recordAttendance(
        studentId: Int,
        subjectId: Int,
        status: String,
        term: Int,
        autoNotifyParent: Boolean = true
    ) {
        viewModelScope.launch {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val dateStr = sdf.format(Date())
            
            val attendanceId = repository.insertAttendance(
                Attendance(
                    studentId = studentId,
                    subjectId = subjectId,
                    date = dateStr,
                    status = status,
                    term = term,
                    parentNotified = false
                )
            )

            // If ABSENT and automated notify is checked, automatically fire off parent alert message!
            if (status.lowercase() == "absent" && autoNotifyParent) {
                triggerParentNotification(
                    attendanceId = attendanceId.toInt(),
                    studentId = studentId,
                    subjectId = subjectId,
                    dateStr = dateStr
                )
            }
        }
    }

    /**
     * Generates a notification content (using Gemini AI Flash) and records it to Parent Notification Feed.
     */
    fun triggerParentNotification(
        attendanceId: Int,
        studentId: Int,
        subjectId: Int,
        dateStr: String
    ) {
        viewModelScope.launch {
            val targetStudent = students.value.find { it.id == studentId } ?: return@launch
            val targetSubject = subjects.value.find { it.id == subjectId }?.name ?: "Required Academic Core"

            Log.i("NotificationCenter", "Triggering real-time parental notice: ${targetStudent.name} missed $targetSubject.")

            // Generate content through Gemini Service (including fallbacks)
            val generatedNotice = GeminiService.generateAttendanceAlert(
                studentName = targetStudent.name,
                parentName = targetStudent.parentName,
                className = targetSubject,
                dateString = dateStr
            )

            // Append to in-memory alerts
            val notificationLog = ParentNotificationLog(
                studentName = targetStudent.name,
                parentName = targetStudent.parentName,
                parentPhone = targetStudent.parentPhone,
                className = targetSubject,
                messageText = generatedNotice
            )

            _triggeredNotifications.update { list ->
                listOf(notificationLog) + list
            }

            // Flag on DB
            repository.markParentNotified(attendanceId)
        }
    }

    /**
     * Calculates analytics metrics and queries Gemini AI for personalized recommendations.
     */
    fun loadSmartAdvisingInsight(student: Student) {
        viewModelScope.launch {
            _isAiInsightLoading.value = true
            _aiInsightText.value = null

            // Compile stats for Gemini
            val studentGrades = allGrades.value.filter { it.studentId == student.id }
            val studentAttendance = allAttendance.value.filter { it.studentId == student.id }
            val studentBehaviors = allBehaviourReports.value.filter { it.studentId == student.id }

            // 1. Calculate subject averages
            val subjectAverages = mutableMapOf<String, Double>()
            subjects.value.forEach { sub ->
                val gradesForSub = studentGrades.filter { it.subjectId == sub.id }
                if (gradesForSub.isNotEmpty()) {
                    val average = gradesForSub.map { (it.score / it.maxScore) * 100 }.average()
                    subjectAverages[sub.name] = average
                } else {
                    subjectAverages[sub.name] = 85.0 // fallback default baseline
                }
            }

            // 2. Count absences
            val absencesCount = studentAttendance.count { it.status.lowercase() == "absent" }

            // 3. Extract positive and negative feedback headings
            val positiveRemarks = studentBehaviors.filter { it.category.lowercase() == "positive" }.map { "${it.title}: ${it.description}" }
            val negativeRemarks = studentBehaviors.filter { it.category.lowercase() == "negative" }.map { "${it.title}: ${it.description}" }

            val generatedInsight = GeminiService.generateStudyAdvisorInsight(
                studentName = student.name,
                subjectAverages = subjectAverages,
                absences = absencesCount,
                positiveRemarks = positiveRemarks,
                negativeRemarks = negativeRemarks
            )

            _aiInsightText.value = generatedInsight
            _isAiInsightLoading.value = false
        }
    }
}

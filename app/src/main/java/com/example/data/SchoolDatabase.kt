package com.example.data

import android.content.Context
import androidx.room.*
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

// ==========================================
// 1. DATABASE ENTITIES
// ==========================================

@Entity(tableName = "students")
data class Student(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val rollNumber: String,
    val gradeLevel: String,
    val parentName: String,
    val parentEmail: String,
    val parentPhone: String
)

@Entity(tableName = "subjects")
data class Subject(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String
)

@Entity(tableName = "grades")
data class Grade(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val studentId: Int,
    val subjectId: Int,
    val term: Int, // 1, 2, 3, or 4
    val category: String, // "Exam", "Quiz", "Homework", "Project"
    val score: Double,
    val maxScore: Double,
    val date: String
)

@Entity(tableName = "attendance")
data class Attendance(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val studentId: Int,
    val subjectId: Int,
    val date: String, // "yyyy-MM-dd"
    val status: String, // "Present", "Absent", "Tardy"
    val term: Int,
    val parentNotified: Boolean = false
)

@Entity(tableName = "assignments")
data class Assignment(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val subjectId: Int,
    val term: Int,
    val title: String,
    val description: String,
    val dueDate: String,
    val dateCreated: String
)

@Entity(tableName = "behaviour_reports")
data class BehaviourReport(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val studentId: Int,
    val category: String, // "Positive", "Negative"
    val title: String,
    val description: String,
    val pointsChange: Int, // e.g. +10, -5
    val date: String
)

@Entity(tableName = "announcements")
data class Announcement(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val content: String,
    val author: String,
    val date: String,
    val category: String // "Event", "Exam", "General"
)

// ==========================================
// 2. DATA ACCESS OBJECT (DAOs)
// ==========================================

@Dao
interface SchoolDao {

    // --- Students ---
    @Query("SELECT * FROM students ORDER BY name ASC")
    fun getAllStudents(): Flow<List<Student>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudent(student: Student): Long

    // --- Subjects ---
    @Query("SELECT * FROM subjects ORDER BY name ASC")
    fun getAllSubjects(): Flow<List<Subject>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubject(subject: Subject): Long

    // --- Grades ---
    @Query("SELECT * FROM grades WHERE studentId = :studentId")
    fun getGradesForStudent(studentId: Int): Flow<List<Grade>>

    @Query("SELECT * FROM grades")
    fun getAllGrades(): Flow<List<Grade>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGrade(grade: Grade)

    @Query("DELETE FROM grades WHERE id = :gradeId")
    suspend fun deleteGrade(gradeId: Int)

    // --- Attendance ---
    @Query("SELECT * FROM attendance WHERE studentId = :studentId")
    fun getAttendanceForStudent(studentId: Int): Flow<List<Attendance>>

    @Query("SELECT * FROM attendance")
    fun getAllAttendance(): Flow<List<Attendance>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendance(attendance: Attendance): Long

    @Query("UPDATE attendance SET parentNotified = :notified WHERE id = :attendanceId")
    suspend fun updateAttendanceNotificationStatus(attendanceId: Int, notified: Boolean)

    // --- Assignments ---
    @Query("SELECT * FROM assignments ORDER BY dateCreated DESC")
    fun getAllAssignments(): Flow<List<Assignment>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAssignment(assignment: Assignment)

    @Query("DELETE FROM assignments WHERE id = :assignmentId")
    suspend fun deleteAssignment(assignmentId: Int)

    // --- Behaviour Reports ---
    @Query("SELECT * FROM behaviour_reports WHERE studentId = :studentId ORDER BY date DESC")
    fun getBehaviourForStudent(studentId: Int): Flow<List<BehaviourReport>>

    @Query("SELECT * FROM behaviour_reports ORDER BY date DESC")
    fun getAllBehaviourReports(): Flow<List<BehaviourReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBehaviourReport(report: BehaviourReport)

    // --- Announcements ---
    @Query("SELECT * FROM announcements ORDER BY date DESC")
    fun getAllAnnouncements(): Flow<List<Announcement>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnnouncement(announcement: Announcement)

    @Query("DELETE FROM announcements WHERE id = :announcementId")
    suspend fun deleteAnnouncement(announcementId: Int)
}

// ==========================================
// 3. DATABASE HOLDER & SEEDING DEFINITION
// ==========================================

@Database(
    entities = [
        Student::class,
        Subject::class,
        Grade::class,
        Attendance::class,
        Assignment::class,
        BehaviourReport::class,
        Announcement::class
    ],
    version = 2,
    exportSchema = false
)
abstract class SchoolDatabase : RoomDatabase() {
    abstract fun schoolDao(): SchoolDao

    companion object {
        @Volatile
        private var INSTANCE: SchoolDatabase? = null

        fun getDatabase(context: Context): SchoolDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SchoolDatabase::class.java,
                    "school_manager_db"
                )
                .fallbackToDestructiveMigration()
                .addCallback(DatabaseSeederCallback())
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class DatabaseSeederCallback : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            // Seed base core lookup values & sample records in background thread
            INSTANCE?.let { database ->
                CoroutineScope(Dispatchers.IO).launch {
                    val dao = database.schoolDao()

                    // 1. Seed Subjects
                    val mathId = dao.insertSubject(Subject(name = "Mathematics"))
                    val scienceId = dao.insertSubject(Subject(name = "General Science"))
                    val historyId = dao.insertSubject(Subject(name = "World History"))
                    val englishId = dao.insertSubject(Subject(name = "English Literature"))

                    // 2. Seed Students
                    val liamId = dao.insertStudent(Student(
                        name = "Liam Vance",
                        rollNumber = "STD-2026-001",
                        gradeLevel = "10th Grade (Sophomore)",
                        parentName = "Emily Vance",
                        parentEmail = "emily.vance@parent.edu",
                        parentPhone = "+1 (555) 349-2180"
                    ))

                    val oliviaId = dao.insertStudent(Student(
                        name = "Olivia Carter",
                        rollNumber = "STD-2026-002",
                        gradeLevel = "10th Grade (Sophomore)",
                        parentName = "David Carter",
                        parentEmail = "david.carter@parent.edu",
                        parentPhone = "+1 (555) 912-7360"
                    ))

                    val sophieId = dao.insertStudent(Student(
                        name = "Sophie Miller",
                        rollNumber = "STD-2026-003",
                        gradeLevel = "10th Grade (Sophomore)",
                        parentName = "Arthur Miller",
                        parentEmail = "arthur.miller@parent.edu",
                        parentPhone = "+1 (555) 745-1294"
                    ))

                    // Dates helper
                    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                    val calendar = Calendar.getInstance()

                    // Helper to subtract days
                    val daysAgo = { days: Int ->
                        val cal = calendar.clone() as Calendar
                        cal.add(Calendar.DAY_OF_YEAR, -days)
                        sdf.format(cal.time)
                    }

                    // 3. Seed Grades (Across Terms 1 to 4 to populate rich analytics charts!)
                    val studentIds = listOf(liamId.toInt(), oliviaId.toInt(), sophieId.toInt())
                    val subjectIds = listOf(mathId.toInt(), scienceId.toInt(), historyId.toInt(), englishId.toInt())

                    // Liam's Grades - customized to show strengths and weakness
                    // Term 1
                    dao.insertGrade(Grade(studentId = liamId.toInt(), subjectId = mathId.toInt(), term = 1, category = "Exam", score = 88.0, maxScore = 100.0, date = daysAgo(90)))
                    dao.insertGrade(Grade(studentId = liamId.toInt(), subjectId = mathId.toInt(), term = 1, category = "Quiz", score = 92.0, maxScore = 100.0, date = daysAgo(98)))
                    dao.insertGrade(Grade(studentId = liamId.toInt(), subjectId = scienceId.toInt(), term = 1, category = "Exam", score = 84.0, maxScore = 100.0, date = daysAgo(88)))
                    dao.insertGrade(Grade(studentId = liamId.toInt(), subjectId = historyId.toInt(), term = 1, category = "Exam", score = 91.0, maxScore = 100.0, date = daysAgo(85)))
                    dao.insertGrade(Grade(studentId = liamId.toInt(), subjectId = englishId.toInt(), term = 1, category = "Exam", score = 95.0, maxScore = 100.0, date = daysAgo(82)))

                    // Term 2
                    dao.insertGrade(Grade(studentId = liamId.toInt(), subjectId = mathId.toInt(), term = 2, category = "Exam", score = 82.0, maxScore = 100.0, date = daysAgo(60)))
                    dao.insertGrade(Grade(studentId = liamId.toInt(), subjectId = scienceId.toInt(), term = 2, category = "Exam", score = 79.0, maxScore = 100.0, date = daysAgo(58)))
                    dao.insertGrade(Grade(studentId = liamId.toInt(), subjectId = historyId.toInt(), term = 2, category = "Exam", score = 89.0, maxScore = 100.0, date = daysAgo(55)))
                    dao.insertGrade(Grade(studentId = liamId.toInt(), subjectId = englishId.toInt(), term = 2, category = "Exam", score = 91.0, maxScore = 100.0, date = daysAgo(52)))

                    // Term 3
                    dao.insertGrade(Grade(studentId = liamId.toInt(), subjectId = mathId.toInt(), term = 3, category = "Exam", score = 85.0, maxScore = 100.0, date = daysAgo(30)))
                    dao.insertGrade(Grade(studentId = liamId.toInt(), subjectId = scienceId.toInt(), term = 3, category = "Exam", score = 88.0, maxScore = 100.0, date = daysAgo(28)))
                    dao.insertGrade(Grade(studentId = liamId.toInt(), subjectId = historyId.toInt(), term = 3, category = "Exam", score = 93.0, maxScore = 100.0, date = daysAgo(25)))
                    dao.insertGrade(Grade(studentId = liamId.toInt(), subjectId = englishId.toInt(), term = 3, category = "Exam", score = 94.0, maxScore = 100.0, date = daysAgo(22)))

                    // Term 4 (Current)
                    dao.insertGrade(Grade(studentId = liamId.toInt(), subjectId = mathId.toInt(), term = 4, category = "Homework", score = 95.0, maxScore = 100.0, date = daysAgo(10)))
                    dao.insertGrade(Grade(studentId = liamId.toInt(), subjectId = mathId.toInt(), term = 4, category = "Quiz", score = 78.0, maxScore = 100.0, date = daysAgo(5)))
                    dao.insertGrade(Grade(studentId = liamId.toInt(), subjectId = scienceId.toInt(), term = 4, category = "Quiz", score = 85.0, maxScore = 100.0, date = daysAgo(8)))
                    dao.insertGrade(Grade(studentId = liamId.toInt(), subjectId = historyId.toInt(), term = 4, category = "Quiz", score = 95.0, maxScore = 100.0, date = daysAgo(3)))
                    dao.insertGrade(Grade(studentId = liamId.toInt(), subjectId = englishId.toInt(), term = 4, category = "Quiz", score = 96.0, maxScore = 100.0, date = daysAgo(2)))

                    // Olivia's Grades (Top Performer)
                    subjectIds.forEach { subId ->
                        dao.insertGrade(Grade(studentId = oliviaId.toInt(), subjectId = subId, term = 1, category = "Exam", score = 94.0, maxScore = 100.0, date = daysAgo(90)))
                        dao.insertGrade(Grade(studentId = oliviaId.toInt(), subjectId = subId, term = 2, category = "Exam", score = 96.0, maxScore = 100.0, date = daysAgo(60)))
                        dao.insertGrade(Grade(studentId = oliviaId.toInt(), subjectId = subId, term = 3, category = "Exam", score = 95.0, maxScore = 100.0, date = daysAgo(30)))
                        dao.insertGrade(Grade(studentId = oliviaId.toInt(), subjectId = subId, term = 4, category = "Quiz", score = 98.0, maxScore = 100.0, date = daysAgo(4)))
                    }

                    // Sophie's Grades (Improving Star)
                    // Subject Math: 70 -> 75 -> 82 -> 88
                    dao.insertGrade(Grade(studentId = sophieId.toInt(), subjectId = mathId.toInt(), term = 1, category = "Exam", score = 70.0, maxScore = 100.0, date = daysAgo(90)))
                    dao.insertGrade(Grade(studentId = sophieId.toInt(), subjectId = mathId.toInt(), term = 2, category = "Exam", score = 75.0, maxScore = 100.0, date = daysAgo(60)))
                    dao.insertGrade(Grade(studentId = sophieId.toInt(), subjectId = mathId.toInt(), term = 3, category = "Exam", score = 82.0, maxScore = 100.0, date = daysAgo(30)))
                    dao.insertGrade(Grade(studentId = sophieId.toInt(), subjectId = mathId.toInt(), term = 4, category = "Quiz", score = 88.0, maxScore = 100.0, date = daysAgo(3)))

                    dao.insertGrade(Grade(studentId = sophieId.toInt(), subjectId = scienceId.toInt(), term = 1, category = "Exam", score = 80.0, maxScore = 100.0, date = daysAgo(90)))
                    dao.insertGrade(Grade(studentId = sophieId.toInt(), subjectId = scienceId.toInt(), term = 2, category = "Exam", score = 82.0, maxScore = 100.0, date = daysAgo(60)))
                    dao.insertGrade(Grade(studentId = sophieId.toInt(), subjectId = scienceId.toInt(), term = 3, category = "Exam", score = 85.0, maxScore = 100.0, date = daysAgo(30)))
                    dao.insertGrade(Grade(studentId = sophieId.toInt(), subjectId = scienceId.toInt(), term = 4, category = "Quiz", score = 89.0, maxScore = 100.0, date = daysAgo(4)))


                    // 4. Seed Attendance (Some absences to test the Real-Time Notification system!)
                    // Liam's Attendance
                    dao.insertAttendance(Attendance(studentId = liamId.toInt(), subjectId = mathId.toInt(), date = daysAgo(1), status = "Absent", term = 4, parentNotified = true))
                    dao.insertAttendance(Attendance(studentId = liamId.toInt(), subjectId = scienceId.toInt(), date = daysAgo(2), status = "Present", term = 4))
                    dao.insertAttendance(Attendance(studentId = liamId.toInt(), subjectId = historyId.toInt(), date = daysAgo(2), status = "Present", term = 4))
                    dao.insertAttendance(Attendance(studentId = liamId.toInt(), subjectId = englishId.toInt(), date = daysAgo(2), status = "Present", term = 4))
                    dao.insertAttendance(Attendance(studentId = liamId.toInt(), subjectId = mathId.toInt(), date = daysAgo(3), status = "Present", term = 4))
                    dao.insertAttendance(Attendance(studentId = liamId.toInt(), subjectId = scienceId.toInt(), date = daysAgo(3), status = "Tardy", term = 4))

                    // Seed multiple older entries to construct a high overall attendance rate (e.g. 92%)
                    for (i in 5..25) {
                        dao.insertAttendance(Attendance(studentId = liamId.toInt(), subjectId = mathId.toInt(), date = daysAgo(i), status = "Present", term = if (i > 20) 3 else 4))
                        dao.insertAttendance(Attendance(studentId = liamId.toInt(), subjectId = scienceId.toInt(), date = daysAgo(i), status = "Present", term = if (i > 20) 3 else 4))
                    }

                    // Olivia's Attendance (Perfect)
                    for (i in 1..15) {
                        subjectIds.forEach { subId ->
                            dao.insertAttendance(Attendance(studentId = oliviaId.toInt(), subjectId = subId, date = daysAgo(i), status = "Present", term = 4))
                        }
                    }

                    // Sophie's Attendance (One Absent)
                    dao.insertAttendance(Attendance(studentId = sophieId.toInt(), subjectId = englishId.toInt(), date = daysAgo(4), status = "Absent", term = 4, parentNotified = false))
                    for (i in 1..12) {
                        dao.insertAttendance(Attendance(studentId = sophieId.toInt(), subjectId = mathId.toInt(), date = daysAgo(i), status = "Present", term = 4))
                        dao.insertAttendance(Attendance(studentId = sophieId.toInt(), subjectId = scienceId.toInt(), date = daysAgo(i), status = "Present", term = 4))
                    }

                    // 5. Seed Behaviour Reports
                    // Liam
                    dao.insertBehaviourReport(BehaviourReport(
                        studentId = liamId.toInt(),
                        category = "Positive",
                        title = "Exceptional Leadership",
                        description = "Helped clean up the laboratory and organize project boards after the science experiment.",
                        pointsChange = 10,
                        date = daysAgo(4)
                    ))
                    dao.insertBehaviourReport(BehaviourReport(
                        studentId = liamId.toInt(),
                        category = "Negative",
                        title = "Inattentive in class",
                        description = "Using personal cellular phone multiple times during math lectures after warning.",
                        pointsChange = -5,
                        date = daysAgo(2)
                    ))

                    // Olivia
                    dao.insertBehaviourReport(BehaviourReport(
                        studentId = oliviaId.toInt(),
                        category = "Positive",
                        title = "Outstanding Peer Tutoring",
                        description = "Volunteered and spent lunch recess explaining complex geometry proofs to struggling classmates.",
                        pointsChange = 15,
                        date = daysAgo(7)
                    ))

                    // Sophie
                    dao.insertBehaviourReport(BehaviourReport(
                        studentId = sophieId.toInt(),
                        category = "Positive",
                        title = "Great Improvement and Focus",
                        description = "Showed tremendous diligence and active participation in reading review sessions.",
                        pointsChange = 10,
                        date = daysAgo(3)
                    ))

                    // 6. Seed Daily Assignments
                    dao.insertAssignment(Assignment(
                        subjectId = mathId.toInt(),
                        term = 4,
                        title = "Geometry Trigonometric Proofs",
                        description = "Complete exercises 4 to 12 on page 144 of the textbook. Show all work and intermediate calculations.",
                        dueDate = daysAgo(-1), // Due Tomorrow
                        dateCreated = daysAgo(0)
                    ))
                    dao.insertAssignment(Assignment(
                        subjectId = scienceId.toInt(),
                        term = 4,
                        title = "Circuits Lab Writeup",
                        description = "Submit a 2-page detailed report explaining Ohm's law experiment observations and calculated errors.",
                        dueDate = daysAgo(-3), // Due in 3 days
                        dateCreated = daysAgo(0)
                    ))
                    dao.insertAssignment(Assignment(
                        subjectId = historyId.toInt(),
                        term = 4,
                        title = "Industrial Revolution Essay Draft",
                        description = "Choose any three developments (e.g. steam engine, telegraph, spinning jenny) and draft a 500-word analysis of social impacts.",
                        dueDate = daysAgo(2), // Submitted / Past due
                        dateCreated = daysAgo(5)
                    ))

                    // 7. Seed Announcements
                    dao.insertAnnouncement(Announcement(
                        title = "Annual Science Exhibition 2026",
                        content = "Meadowbrook Academy's annual Science Exhibition will be held next Friday. All 10th-grade sophomore students are required to display their trimester lab results. Parents are cordially invited to visit the exhibits starting at 2:00 PM.",
                        author = "Principal's Office",
                        date = daysAgo(1),
                        category = "Event"
                    ))
                    dao.insertAnnouncement(Announcement(
                        title = "Final Assessment Schedule Clarification",
                        content = "Please note that Mathematics Term 4 Algebra progress evaluations has been shifted from Tuesday to Thursday. Ensure you complete all practice worksheets in preparation.",
                        author = "Head of Mathematics Desk",
                        date = daysAgo(2),
                        category = "Exam"
                    ))
                    dao.insertAnnouncement(Announcement(
                        title = "Campus Security Measures",
                        content = "For safety compliance, all visitors and family caretakers are requested to register at the main gates and wear active visitor cards while present on the campus quarters.",
                        author = "Office of Administrator",
                        date = daysAgo(5),
                        category = "General"
                    ))
                }
            }
        }
    }
}

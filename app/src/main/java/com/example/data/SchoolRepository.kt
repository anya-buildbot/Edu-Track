package com.example.data

import kotlinx.coroutines.flow.Flow

class SchoolRepository(private val schoolDao: SchoolDao) {

    // --- Student Selectors ---
    val allStudents: Flow<List<Student>> = schoolDao.getAllStudents()
    val allSubjects: Flow<List<Subject>> = schoolDao.getAllSubjects()
    val allGrades: Flow<List<Grade>> = schoolDao.getAllGrades()
    val allAttendance: Flow<List<Attendance>> = schoolDao.getAllAttendance()
    val allAssignments: Flow<List<Assignment>> = schoolDao.getAllAssignments()
    val allBehaviourReports: Flow<List<BehaviourReport>> = schoolDao.getAllBehaviourReports()
    val allAnnouncements: Flow<List<Announcement>> = schoolDao.getAllAnnouncements()

    fun getGradesForStudent(studentId: Int): Flow<List<Grade>> = 
        schoolDao.getGradesForStudent(studentId)

    fun getAttendanceForStudent(studentId: Int): Flow<List<Attendance>> = 
        schoolDao.getAttendanceForStudent(studentId)

    fun getBehaviourForStudent(studentId: Int): Flow<List<BehaviourReport>> = 
        schoolDao.getBehaviourForStudent(studentId)

    // --- Inserters ---
    suspend fun insertStudent(student: Student): Long = schoolDao.insertStudent(student)
    
    suspend fun insertSubject(subject: Subject): Long = schoolDao.insertSubject(subject)

    suspend fun insertGrade(grade: Grade) = schoolDao.insertGrade(grade)

    suspend fun deleteGrade(gradeId: Int) = schoolDao.deleteGrade(gradeId)

    suspend fun insertAttendance(attendance: Attendance): Long = schoolDao.insertAttendance(attendance)

    suspend fun markParentNotified(attendanceId: Int) = 
        schoolDao.updateAttendanceNotificationStatus(attendanceId, true)

    suspend fun insertAssignment(assignment: Assignment) = 
        schoolDao.insertAssignment(assignment)

    suspend fun deleteAssignment(assignmentId: Int) = 
        schoolDao.deleteAssignment(assignmentId)

    suspend fun insertBehaviourReport(report: BehaviourReport) = 
        schoolDao.insertBehaviourReport(report)

    suspend fun insertAnnouncement(announcement: Announcement) =
        schoolDao.insertAnnouncement(announcement)
}

package com.aistudio.classroomlms.data.repository

import androidx.room.withTransaction
import com.aistudio.classroomlms.data.database.AppDatabase
import com.aistudio.classroomlms.data.database.SampleDataGenerator
import com.aistudio.classroomlms.data.entity.AssignmentEntity
import com.aistudio.classroomlms.data.entity.AttendanceRecordEntity
import com.aistudio.classroomlms.data.entity.ClassroomEntity
import com.aistudio.classroomlms.data.entity.DailyLogEntity
import com.aistudio.classroomlms.data.entity.DisciplineRecordEntity
import com.aistudio.classroomlms.data.entity.HomeworkRecordEntity
import com.aistudio.classroomlms.data.entity.InterventionEntity
import com.aistudio.classroomlms.data.entity.LessonPlanEntity
import com.aistudio.classroomlms.data.entity.LiveAssessmentEntity
import com.aistudio.classroomlms.data.entity.StudentEntity
import com.aistudio.classroomlms.data.entity.SubmissionEntity
import com.aistudio.classroomlms.data.entity.SubmissionStatus
import com.aistudio.classroomlms.data.dao.*
import com.aistudio.classroomlms.util.StudentPhotoStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import javax.inject.Inject
import javax.inject.Singleton

open class ClassroomRepository(private val database: AppDatabase?) {

    private val classroomDao by lazy { database!!.classroomDao() }
    private val studentDao by lazy { database!!.studentDao() }
    private val assignmentDao by lazy { database!!.assignmentDao() }
    private val submissionDao by lazy { database!!.submissionDao() }
    private val homeworkDao by lazy { database!!.homeworkRecordDao() }
    private val attendanceDao by lazy { database!!.attendanceDao() }
    private val interventionDao by lazy { database!!.interventionDao() }
    private val plannerDao by lazy { database!!.plannerDao() }
    private val disciplineDao by lazy { database!!.disciplineDao() }
    private val liveAssessmentDao by lazy { database!!.liveAssessmentDao() }

    // Classrooms
    fun getAllClassrooms(): Flow<List<ClassroomEntity>> = classroomDao.getAllClassrooms()
    fun getClassroomById(id: Long): Flow<ClassroomEntity?> = classroomDao.getClassroomById(id)
    suspend fun insertClassroom(classroom: ClassroomEntity): Long = classroomDao.insertClassroom(classroom)
    suspend fun updateClassroom(classroom: ClassroomEntity) = classroomDao.updateClassroom(classroom)
    suspend fun deleteClassroom(id: Long) {
        val photos = studentDao.getStudentsByClassroomOnce(id).mapNotNull { it.photoPath }
        classroomDao.deleteClassroomById(id)
        photos.forEach { StudentPhotoStorage.deletePhoto(it) }
    }

    // Students
    fun getStudents(classroomId: Long): Flow<List<StudentEntity>> = studentDao.getStudentsByClassroom(classroomId)
    fun getAllStudents(): Flow<List<StudentEntity>> = studentDao.getAllStudents()
    fun getStudentById(id: Long): Flow<StudentEntity?> = studentDao.getStudentById(id)
    suspend fun insertStudent(student: StudentEntity): Long {
        val studentId = studentDao.insertStudent(student)
        backfillPendingSubmissionsForStudents(student.classroomId, listOf(studentId))
        return studentId
    }

    suspend fun insertStudents(students: List<StudentEntity>) {
        val insertedIds = studentDao.insertStudents(students)
        students.zip(insertedIds)
            .groupBy({ it.first.classroomId }, { it.second })
            .forEach { (classroomId, studentIds) ->
                backfillPendingSubmissionsForStudents(classroomId, studentIds)
            }
    }

    private suspend fun backfillPendingSubmissionsForStudents(classroomId: Long, studentIds: List<Long>) {
        if (studentIds.isEmpty()) return
        val assignments = assignmentDao.getAssignmentsByClassroomOnce(classroomId)
        if (assignments.isEmpty()) return
        val existingSubmissions = submissionDao.getSubmissionsByClassroomOnce(classroomId)
            .map { it.assignmentId to it.studentId }
            .toSet()
        val missingSubmissions = buildList {
            assignments.forEach { assignment ->
                studentIds.forEach { studentId ->
                    if ((assignment.id to studentId) !in existingSubmissions) {
                        add(
                            SubmissionEntity(
                                assignmentId = assignment.id,
                                studentId = studentId,
                                classroomId = classroomId,
                                status = SubmissionStatus.PENDING,
                                score = null
                            )
                        )
                    }
                }
            }
        }
        if (missingSubmissions.isNotEmpty()) {
            submissionDao.insertSubmissions(missingSubmissions)
        }
    }

    suspend fun reassignStudentClassroom(student: StudentEntity, newClassroomId: Long) {
        if (student.classroomId == newClassroomId) return
        val db = database ?: return
        db.withTransaction {
            studentDao.updateStudent(student.copy(classroomId = newClassroomId))
            val writableDb = db.openHelper.writableDatabase
            val args = arrayOf<Any>(newClassroomId, student.id, student.classroomId)
            writableDb.execSQL("UPDATE discipline_records SET classroomId = ? WHERE studentId = ? AND classroomId = ?", args)
            writableDb.execSQL("UPDATE interventions SET classroomId = ? WHERE studentId = ? AND classroomId = ?", args)
            writableDb.execSQL("UPDATE live_assessments SET classroomId = ? WHERE studentId = ? AND classroomId = ?", args)
            writableDb.execSQL(
                "DELETE FROM submissions WHERE studentId = ? AND classroomId = ?",
                arrayOf<Any>(student.id, student.classroomId)
            )
            backfillPendingSubmissionsForStudents(newClassroomId, listOf(student.id))
        }
    }
    suspend fun updateStudent(student: StudentEntity) = studentDao.updateStudent(student)
    suspend fun deleteStudent(id: Long) {
        val photoPath = studentDao.getStudentById(id).firstOrNull()?.photoPath
        studentDao.deleteStudentById(id)
        StudentPhotoStorage.deletePhoto(photoPath)
    }

    // Assignments
    fun getAssignments(classroomId: Long): Flow<List<AssignmentEntity>> = assignmentDao.getAssignmentsByClassroom(classroomId)
    suspend fun getAssignmentsByClassroomOnce(classroomId: Long): List<AssignmentEntity> = assignmentDao.getAssignmentsByClassroomOnce(classroomId)
    open fun getAssignmentById(id: Long): Flow<AssignmentEntity?> = assignmentDao.getAssignmentById(id)
    open suspend fun insertAssignment(assignment: AssignmentEntity, autoCreateSubmissions: Boolean = true): Long {
        val assignmentId = assignmentDao.insertAssignment(assignment)
        if (autoCreateSubmissions) {
            val students = studentDao.getStudentsByClassroomOnce(assignment.classroomId)
            val submissions = students.map { s ->
                SubmissionEntity(
                    assignmentId = assignmentId,
                    studentId = s.id,
                    classroomId = assignment.classroomId,
                    status = SubmissionStatus.PENDING,
                    score = null
                )
            }
            if (submissions.isNotEmpty()) {
                submissionDao.insertSubmissions(submissions)
            }
        }
        return assignmentId
    }
    open suspend fun updateAssignment(assignment: AssignmentEntity) = assignmentDao.updateAssignment(assignment)
    open suspend fun deleteAssignment(id: Long) {
        submissionDao.deleteSubmissionsByAssignmentId(id)
        assignmentDao.deleteAssignmentById(id)
    }

    // Submissions
    open fun getSubmissionsByAssignment(assignmentId: Long): Flow<List<SubmissionEntity>> = submissionDao.getSubmissionsByAssignment(assignmentId)
    open fun getSubmissionsByClassroom(classroomId: Long): Flow<List<SubmissionEntity>> = submissionDao.getSubmissionsByClassroom(classroomId)
    open suspend fun getSubmissionsForStudentOnce(studentId: Long): List<SubmissionEntity> = submissionDao.getSubmissionsByStudentOnce(studentId)
    open fun getSubmissionsByStudent(studentId: Long): Flow<List<SubmissionEntity>> = submissionDao.getSubmissionsByStudent(studentId)
    open suspend fun updateSubmission(submission: SubmissionEntity) = submissionDao.updateSubmission(submission)
    open suspend fun insertOrUpdateSubmissions(submissions: List<SubmissionEntity>) = submissionDao.insertSubmissions(submissions)

    // Homework Records
    fun getHomeworkRecords(classroomId: Long, date: String): Flow<List<HomeworkRecordEntity>> = homeworkDao.getHomeworkRecords(classroomId, date)
    fun getAllHomeworkRecordsForClassroom(classroomId: Long): Flow<List<HomeworkRecordEntity>> = homeworkDao.getAllHomeworkRecordsForClassroom(classroomId)
    fun getHomeworkRecordsForStudent(studentId: Long): Flow<List<HomeworkRecordEntity>> = homeworkDao.getHomeworkRecordsForStudent(studentId)
    fun getDistinctHomeworkDates(classroomId: Long): Flow<List<String>> = homeworkDao.getDistinctHomeworkDates(classroomId)
    suspend fun saveHomeworkRecord(record: HomeworkRecordEntity) = homeworkDao.insertHomeworkRecord(record)
    suspend fun saveHomeworkBatch(records: List<HomeworkRecordEntity>) = homeworkDao.insertHomeworkRecords(records)
    suspend fun updateHomeworkRecord(record: HomeworkRecordEntity) = homeworkDao.updateHomeworkRecord(record)
    suspend fun deleteHomeworkRecord(record: HomeworkRecordEntity) = homeworkDao.deleteHomeworkRecord(record)
    suspend fun deleteHomeworkBatch(classroomId: Long, date: String, topic: String) = homeworkDao.deleteHomeworkBatch(classroomId, date, topic)

    // Attendance Records
    fun getAttendanceByDate(classroomId: Long, date: String): Flow<List<AttendanceRecordEntity>> = attendanceDao.getAttendanceByDate(classroomId, date)
    fun getAttendanceForClassroom(classroomId: Long): Flow<List<AttendanceRecordEntity>> = attendanceDao.getAttendanceForClassroom(classroomId)
    fun getAttendanceForStudent(studentId: Long): Flow<List<AttendanceRecordEntity>> = attendanceDao.getAttendanceForStudent(studentId)
    fun getDistinctAttendanceDates(classroomId: Long): Flow<List<String>> = attendanceDao.getDistinctAttendanceDates(classroomId)
    suspend fun saveAttendanceRecord(record: AttendanceRecordEntity) = attendanceDao.insertAttendanceRecord(record)
    suspend fun saveAttendanceBatch(records: List<AttendanceRecordEntity>) = attendanceDao.insertAttendanceRecords(records)
    suspend fun updateAttendanceRecord(record: AttendanceRecordEntity) = attendanceDao.updateAttendanceRecord(record)

    // Teacher Intervention Records
    fun getInterventionsByClassroom(classroomId: Long): Flow<List<InterventionEntity>> = interventionDao.getInterventionsByClassroom(classroomId)
    fun getInterventionsByStudent(studentId: Long): Flow<List<InterventionEntity>> = interventionDao.getInterventionsByStudent(studentId)
    suspend fun saveIntervention(intervention: InterventionEntity): Long = interventionDao.insertIntervention(intervention)
    suspend fun updateIntervention(intervention: InterventionEntity) = interventionDao.updateIntervention(intervention)
    suspend fun deleteIntervention(id: Long) = interventionDao.deleteInterventionById(id)

    // Behavior & Discipline Records
    fun getDisciplineRecordsByClassroom(classroomId: Long): Flow<List<DisciplineRecordEntity>> = disciplineDao.getDisciplineRecordsByClassroom(classroomId)
    suspend fun getDisciplineRecordsByClassroomOnce(classroomId: Long): List<DisciplineRecordEntity> = disciplineDao.getDisciplineRecordsByClassroomOnce(classroomId)
    fun getDisciplineRecordsByStudent(studentId: Long): Flow<List<DisciplineRecordEntity>> = disciplineDao.getDisciplineRecordsByStudent(studentId)
    suspend fun getDisciplineRecordsByStudentOnce(studentId: Long): List<DisciplineRecordEntity> = disciplineDao.getDisciplineRecordsByStudentOnce(studentId)
    suspend fun saveDisciplineRecord(record: DisciplineRecordEntity): Long = disciplineDao.insertDisciplineRecord(record)
    suspend fun deleteDisciplineRecord(record: DisciplineRecordEntity) = disciplineDao.deleteDisciplineRecord(record)

    // Formative Live Class Assessment Records
    fun getLiveAssessmentsByClassroom(classroomId: Long): Flow<List<LiveAssessmentEntity>> = liveAssessmentDao.getAssessmentsByClassroom(classroomId)
    suspend fun getLiveAssessmentsByClassroomOnce(classroomId: Long): List<LiveAssessmentEntity> = liveAssessmentDao.getAssessmentsByClassroomOnce(classroomId)
    fun getLiveAssessmentsByStudent(studentId: Long): Flow<List<LiveAssessmentEntity>> = liveAssessmentDao.getAssessmentsByStudent(studentId)
    suspend fun saveLiveAssessment(assessment: LiveAssessmentEntity): Long = liveAssessmentDao.insertAssessment(assessment)
    suspend fun updateLiveAssessment(assessment: LiveAssessmentEntity) = liveAssessmentDao.updateAssessment(assessment)
    suspend fun deleteLiveAssessment(assessment: LiveAssessmentEntity) = liveAssessmentDao.deleteAssessment(assessment)

    // Lesson Plans & Daily Diary
    fun getLessonPlans(classroomId: Long): Flow<List<LessonPlanEntity>> = plannerDao.getLessonPlansForClassroom(classroomId)
    suspend fun saveLessonPlan(plan: LessonPlanEntity): Long = plannerDao.insertLessonPlan(plan)
    suspend fun updateLessonPlan(plan: LessonPlanEntity) = plannerDao.updateLessonPlan(plan)
    suspend fun deleteLessonPlan(plan: LessonPlanEntity) = plannerDao.deleteLessonPlan(plan)

    fun getDailyLogs(classroomId: Long): Flow<List<DailyLogEntity>> = plannerDao.getDailyLogsForClassroom(classroomId)
    suspend fun saveDailyLog(log: DailyLogEntity): Long = plannerDao.insertDailyLog(log)
    suspend fun updateDailyLog(log: DailyLogEntity) = plannerDao.updateDailyLog(log)
    suspend fun deleteDailyLog(log: DailyLogEntity) = plannerDao.deleteDailyLog(log)

    // Initialize or Reset Demo Data
    suspend fun checkAndSeedInitialData() {
        if (com.aistudio.classroomlms.data.database.LegacyDatabaseMigrator.hasMigrationFailed) {
            // Guard: Never seed dummy demo data if legacy migration failed
            return
        }
        val existing = classroomDao.getAllClassrooms().firstOrNull()
        if (existing.isNullOrEmpty()) {
            if (database != null) {
                SampleDataGenerator.populateSampleData(database)
            }
        }
    }

    suspend fun resetWithSampleData() {
        database?.clearAllTables()
        if (database != null) {
            SampleDataGenerator.populateSampleData(database)
        }
    }
}

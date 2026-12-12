package com.aistudio.classroomlms.data.repository

import android.content.Context
import android.net.Uri
import com.aistudio.classroomlms.data.database.AppDatabase
import com.aistudio.classroomlms.data.entity.AcademicEventEntity
import com.aistudio.classroomlms.data.entity.AssignmentEntity
import com.aistudio.classroomlms.data.entity.ClassroomActivityEntity
import com.aistudio.classroomlms.data.entity.SchoolEntity
import com.aistudio.classroomlms.data.entity.AttendanceRecordEntity
import com.aistudio.classroomlms.data.entity.ClassScheduleEntity
import com.aistudio.classroomlms.data.entity.ClassroomEntity
import com.aistudio.classroomlms.data.entity.DailyLogEntity
import com.aistudio.classroomlms.data.entity.DisciplineRecordEntity
import com.aistudio.classroomlms.data.entity.ExamEntity
import com.aistudio.classroomlms.data.entity.ExamMarkEntity
import com.aistudio.classroomlms.data.entity.HomeworkRecordEntity
import com.aistudio.classroomlms.data.entity.InterventionEntity
import com.aistudio.classroomlms.data.entity.LessonPlanEntity
import com.aistudio.classroomlms.data.entity.LessonPlanSessionEntity
import com.aistudio.classroomlms.data.entity.LiveAssessmentEntity
import com.aistudio.classroomlms.data.entity.StudentEntity
import com.aistudio.classroomlms.data.entity.SubmissionEntity
import com.aistudio.classroomlms.data.entity.WebSubmissionEntity
import com.aistudio.classroomlms.util.SafeLogger
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import javax.inject.Inject
import javax.inject.Singleton

@JsonClass(generateAdapter = true)
data class DatabaseBackupData(
    val formatVersion: Int = CURRENT_FORMAT_VERSION,
    val appMarker: String = APP_MARKER,
    val classrooms: List<ClassroomEntity> = emptyList(),
    val students: List<StudentEntity> = emptyList(),
    val assignments: List<AssignmentEntity> = emptyList(),
    val submissions: List<SubmissionEntity> = emptyList(),
    val homeworkRecords: List<HomeworkRecordEntity> = emptyList(),
    val attendanceRecords: List<AttendanceRecordEntity> = emptyList(),
    val interventions: List<InterventionEntity> = emptyList(),
    val lessonPlans: List<LessonPlanEntity> = emptyList(),
    val lessonPlanSessions: List<LessonPlanSessionEntity> = emptyList(),
    val dailyLogs: List<DailyLogEntity> = emptyList(),
    val classSchedules: List<ClassScheduleEntity> = emptyList(),
    val disciplineRecords: List<DisciplineRecordEntity> = emptyList(),
    val liveAssessments: List<LiveAssessmentEntity> = emptyList(),
    val exams: List<ExamEntity> = emptyList(),
    val examMarks: List<ExamMarkEntity> = emptyList(),
    val academicEvents: List<AcademicEventEntity> = emptyList(),
    val schools: List<SchoolEntity> = emptyList(),
    val classroomActivities: List<ClassroomActivityEntity> = emptyList(),
    val webSubmissions: List<WebSubmissionEntity> = emptyList()
) {
    companion object {
        const val CURRENT_FORMAT_VERSION = 1
        const val APP_MARKER = "com.aistudio.classroomlms"

        /**
         * Validates backup JSON structure before deserializing or clearing any local data.
         * Accepts both versioned backups (with appMarker/formatVersion) and legacy backups
         * as long as core array keys ("classrooms", "students") are present.
         */
        fun parseAndValidate(
            json: String,
            moshi: Moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
        ): Result<DatabaseBackupData> = runCatching {
            val trimmed = json.trim()
            require(trimmed.startsWith("{") && trimmed.endsWith("}")) {
                "Backup file is not a valid JSON object."
            }
            val mapType = Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
            val rootAdapter = moshi.adapter<Map<String, Any?>>(mapType)
            val root = rootAdapter.fromJson(trimmed)
                ?: throw IllegalArgumentException("Backup file is not a valid JSON object.")

            val marker = root["appMarker"]
            if (marker != null) {
                require(marker is String && marker == APP_MARKER) {
                    "Backup file belongs to a different application."
                }
            }

            val rawVersion = root["formatVersion"]
            if (rawVersion != null) {
                val version = (rawVersion as? Number)?.toInt() ?: -1
                require(version in 1..CURRENT_FORMAT_VERSION) {
                    "Unsupported backup format version: $rawVersion"
                }
            }

            require(root.containsKey("classrooms") && root["classrooms"] is List<*>) {
                "Backup file is missing required 'classrooms' array."
            }
            require(root.containsKey("students") && root["students"] is List<*>) {
                "Backup file is missing required 'students' array."
            }

            val adapter = moshi.adapter(DatabaseBackupData::class.java)
            adapter.fromJson(trimmed) ?: throw IllegalStateException("Failed to parse JSON backup")
        }
    }
}

@Singleton
class DatabaseBackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: AppDatabase
) {

    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val adapter = moshi.adapter(DatabaseBackupData::class.java)

    suspend fun exportDatabaseBackup(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val backupData = DatabaseBackupData(
                classrooms = db.classroomDao().getAllClassroomsIncludingArchived(),
                students = db.studentDao().getAllStudentsOnce(),
                assignments = db.assignmentDao().getAllAssignmentsOnce(),
                submissions = db.submissionDao().getAllSubmissionsOnce(),
                homeworkRecords = db.homeworkRecordDao().getAllHomeworkRecordsOnce(),
                attendanceRecords = db.attendanceDao().getAllAttendanceRecordsOnce(),
                interventions = db.interventionDao().getAllInterventionsOnce(),
                lessonPlans = db.plannerDao().getAllLessonPlansOnce(),
                lessonPlanSessions = db.plannerDao().getAllLessonPlanSessionsOnce(),
                dailyLogs = db.plannerDao().getAllDailyLogsOnce(),
                classSchedules = db.classScheduleDao().getAllSchedulesOnce(),
                disciplineRecords = db.disciplineDao().getAllDisciplineRecordsOnce(),
                liveAssessments = db.liveAssessmentDao().getAllAssessmentsOnce(),
                exams = db.examDao().getAllExamsOnce(),
                examMarks = db.examDao().getAllExamMarksOnce(),
                academicEvents = db.academicEventDao().getAllEventsOnce(),
                schools = db.schoolDao().getAllSchoolsOnce(),
                classroomActivities = db.classroomActivityDao().getAllActivitiesOnce(),
                webSubmissions = db.webSubmissionDao().getAllSubmissionsOnce()
            )

            val json = adapter.toJson(backupData)

            context.contentResolver.openOutputStream(uri)?.use { outputStream: OutputStream ->
                outputStream.write(json.toByteArray())
            } ?: throw IllegalStateException("Could not open output stream for URI")

            Result.success(Unit)
        } catch (e: Exception) {
            SafeLogger.e("DatabaseBackupManager", "Failed to export database backup", e)
            Result.failure(e)
        }
    }

    suspend fun importDatabaseBackup(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val json = context.contentResolver.openInputStream(uri)?.use { inputStream: InputStream ->
                inputStream.bufferedReader().use { it.readText() }
            } ?: throw IllegalStateException("Could not open input stream for URI")

            val backupData = DatabaseBackupData.parseAndValidate(json, moshi).getOrThrow()

            // Save an automatic local rollback snapshot before clearing any tables
            saveAutoPreRestoreBackup()

            db.runInTransaction {
                // Preserve on-device biometric templates across restore (never exported to JSON)
                val existingEmbeddings = db.studentFaceEmbeddingDao().getAllEmbeddingsSync()
                val restoredStudentIds = backupData.students.map { it.id }.toSet()

                db.clearAllTables()
                db.classroomDao().insertClassroomsSync(backupData.classrooms)
                db.studentDao().insertStudentsSync(backupData.students)
                db.assignmentDao().insertAssignmentsSync(backupData.assignments)
                db.submissionDao().insertSubmissionsSync(backupData.submissions)
                db.homeworkRecordDao().insertHomeworkRecordsSync(backupData.homeworkRecords)
                db.attendanceDao().insertAttendanceRecordsSync(backupData.attendanceRecords)
                db.interventionDao().insertInterventionsSync(backupData.interventions)
                db.plannerDao().insertLessonPlansSync(backupData.lessonPlans)
                db.plannerDao().insertLessonPlanSessionsSync(backupData.lessonPlanSessions)
                db.plannerDao().insertDailyLogsSync(backupData.dailyLogs)
                db.classScheduleDao().insertScheduleEntriesSync(backupData.classSchedules)
                db.disciplineDao().insertDisciplineRecordsSync(backupData.disciplineRecords)
                db.liveAssessmentDao().insertAssessmentsSync(backupData.liveAssessments)
                db.examDao().insertExamsSync(backupData.exams)
                db.examDao().insertExamMarksSync(backupData.examMarks)
                db.academicEventDao().insertEventsSync(backupData.academicEvents)
                db.schoolDao().insertSchoolsSync(backupData.schools)
                db.classroomActivityDao().insertActivitiesSync(backupData.classroomActivities)
                db.webSubmissionDao().insertSubmissionsSync(backupData.webSubmissions)

                val embeddingsToRestore = existingEmbeddings.filter { it.studentId in restoredStudentIds }
                if (embeddingsToRestore.isNotEmpty()) {
                    db.studentFaceEmbeddingDao().insertEmbeddingsSync(embeddingsToRestore)
                }
            }

            Result.success(Unit)
        } catch (e: Exception) {
            SafeLogger.e("DatabaseBackupManager", "Failed to import database backup", e)
            Result.failure(e)
        }
    }

    private suspend fun saveAutoPreRestoreBackup() {
        val currentSnapshot = DatabaseBackupData(
            classrooms = db.classroomDao().getAllClassroomsIncludingArchived(),
            students = db.studentDao().getAllStudentsOnce(),
            assignments = db.assignmentDao().getAllAssignmentsOnce(),
            submissions = db.submissionDao().getAllSubmissionsOnce(),
            homeworkRecords = db.homeworkRecordDao().getAllHomeworkRecordsOnce(),
            attendanceRecords = db.attendanceDao().getAllAttendanceRecordsOnce(),
            interventions = db.interventionDao().getAllInterventionsOnce(),
            lessonPlans = db.plannerDao().getAllLessonPlansOnce(),
            lessonPlanSessions = db.plannerDao().getAllLessonPlanSessionsOnce(),
            dailyLogs = db.plannerDao().getAllDailyLogsOnce(),
            classSchedules = db.classScheduleDao().getAllSchedulesOnce(),
            disciplineRecords = db.disciplineDao().getAllDisciplineRecordsOnce(),
            liveAssessments = db.liveAssessmentDao().getAllAssessmentsOnce(),
            exams = db.examDao().getAllExamsOnce(),
            examMarks = db.examDao().getAllExamMarksOnce(),
            academicEvents = db.academicEventDao().getAllEventsOnce(),
            schools = db.schoolDao().getAllSchoolsOnce(),
            classroomActivities = db.classroomActivityDao().getAllActivitiesOnce(),
            webSubmissions = db.webSubmissionDao().getAllSubmissionsOnce()
        )
        val backupDir = File(context.filesDir, "backups").apply { mkdirs() }
        val backupFile = File(backupDir, "pre_restore_auto_backup.json")
        backupFile.writeText(adapter.toJson(currentSnapshot))
    }
}

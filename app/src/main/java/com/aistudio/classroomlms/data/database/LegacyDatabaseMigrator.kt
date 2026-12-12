package com.aistudio.classroomlms.data.database

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import androidx.room.Room
import com.aistudio.classroomlms.data.repository.DatabaseBackupData
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import java.io.File
import java.io.OutputStream
import javax.inject.Inject
import javax.inject.Singleton

sealed class MigrationResult {
    data class Success(val classroomsMigrated: Int, val studentsMigrated: Int) : MigrationResult()
    object AlreadyMigrated : MigrationResult()
    object NotRequired : MigrationResult()
    data class Failure(val error: Throwable, val message: String) : MigrationResult()
}

/**
 * Executes safe, atomic, one-time migration from unencrypted Room DB (classroom_lms_db)
 * to encrypted SQLCipher Room DB (classroom_lms_db_encrypted).
 */
@Singleton
class LegacyDatabaseMigrator @Inject constructor(
    context: Context
) {
    private val context: Context = context.applicationContext

    companion object {
        @SuppressLint("StaticFieldLeak") // Stores applicationContext only
        @Volatile
        private var INSTANCE: LegacyDatabaseMigrator? = null

        @Volatile
        var hasMigrationFailed: Boolean = false
            private set

        @Volatile
        var lastFailure: MigrationResult.Failure? = null
            private set

        fun getInstance(context: Context): LegacyDatabaseMigrator {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: LegacyDatabaseMigrator(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private val migrationLock = Any()

    fun isMigrationRequired(): Boolean = isMigrationRequired(context)

    fun isMigrationRequired(ctx: Context): Boolean {
        val legacyDbFile = ctx.getDatabasePath(DatabaseMigrationEvaluator.LEGACY_DB_NAME)
        val encryptedDbFile = ctx.getDatabasePath(DatabaseMigrationEvaluator.ENCRYPTED_DB_NAME)
        val isDone = DatabaseSecurityHelper.isMigrationV1Completed(ctx)

        val legacyExists = legacyDbFile.exists() && legacyDbFile.length() > 0L
        val encryptedExists = encryptedDbFile.exists()

        val state = DatabaseMigrationEvaluator.evaluate(
            legacyDbExists = legacyExists,
            encryptedDbExists = encryptedExists,
            isMigrationDoneInPrefs = isDone,
            encryptedDbHasData = false
        )

        return state == MigrationState.MIGRATION_REQUIRED
    }

    fun isMigrationFailed(): Boolean = hasMigrationFailed

    fun getLastFailure(): MigrationResult.Failure? = lastFailure

    /**
     * Performs migration from the unencrypted legacy database to the encrypted database.
     * This operation is thread-safe and idempotent.
     */
    fun performMigration(): MigrationResult = synchronized(migrationLock) {
        if (!isMigrationRequired(context)) {
            val isDone = DatabaseSecurityHelper.isMigrationV1Completed(context)
            return if (isDone) MigrationResult.AlreadyMigrated else MigrationResult.NotRequired
        }

        var legacyDb: AppDatabase? = null
        var encryptedDb: AppDatabase? = null

        return kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
            try {
                // 1. Open unencrypted legacy database with Room
                val sourceDb = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DatabaseMigrationEvaluator.LEGACY_DB_NAME
                )
                .addMigrations(
                    Migrations.MIGRATION_6_7,
                    Migrations.MIGRATION_7_8,
                    Migrations.MIGRATION_8_9,
                    Migrations.MIGRATION_9_10,
                    Migrations.MIGRATION_10_11,
                    Migrations.MIGRATION_11_12,
                    Migrations.MIGRATION_12_13,
                    Migrations.MIGRATION_13_14,
                    Migrations.MIGRATION_14_15,
                    Migrations.MIGRATION_15_16,
                    Migrations.MIGRATION_16_17
                )
                .allowMainThreadQueries()
                .build()
                legacyDb = sourceDb

                // 2. Fetch ALL 20 tables from legacy database (including archived classrooms)
                val classrooms = sourceDb.classroomDao().getAllClassroomsIncludingArchived()
                val students = sourceDb.studentDao().getAllStudentsOnce()
                val assignments = sourceDb.assignmentDao().getAllAssignmentsOnce()
                val submissions = sourceDb.submissionDao().getAllSubmissionsOnce()
                val homeworkRecords = sourceDb.homeworkRecordDao().getAllHomeworkRecordsOnce()
                val attendanceRecords = sourceDb.attendanceDao().getAllAttendanceRecordsOnce()
                val interventions = sourceDb.interventionDao().getAllInterventionsOnce()
                val lessonPlans = sourceDb.plannerDao().getAllLessonPlansOnce()
                val lessonPlanSessions = sourceDb.plannerDao().getAllLessonPlanSessionsOnce()
                val dailyLogs = sourceDb.plannerDao().getAllDailyLogsOnce()
                val classSchedules = sourceDb.classScheduleDao().getAllSchedulesOnce()
                val disciplineRecords = sourceDb.disciplineDao().getAllDisciplineRecordsOnce()
                val liveAssessments = sourceDb.liveAssessmentDao().getAllAssessmentsOnce()
                val exams = sourceDb.examDao().getAllExamsOnce()
                val examMarks = sourceDb.examDao().getAllExamMarksOnce()
                val academicEvents = sourceDb.academicEventDao().getAllEventsOnce()
                val schools = sourceDb.schoolDao().getAllSchoolsOnce()
                val classroomActivities = sourceDb.classroomActivityDao().getAllActivitiesOnce()
                val webSubmissions = sourceDb.webSubmissionDao().getAllSubmissionsOnce()
                val faceEmbeddings = sourceDb.studentFaceEmbeddingDao().getAllEmbeddingsSync()

                // 3. Write to a temporary encrypted SQLCipher database first
                val tempDbName = "${DatabaseMigrationEvaluator.ENCRYPTED_DB_NAME}.tmp"
                deleteDbFiles(context, tempDbName)

                System.loadLibrary("sqlcipher")
                val passphrase = DatabaseSecurityHelper.getOrGeneratePassphrase(context)
                val factory = SupportOpenHelperFactory(passphrase)
                val targetDb = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    tempDbName
                )
                .openHelperFactory(factory)
                .addMigrations(
                    Migrations.MIGRATION_6_7,
                    Migrations.MIGRATION_7_8,
                    Migrations.MIGRATION_8_9,
                    Migrations.MIGRATION_9_10,
                    Migrations.MIGRATION_10_11,
                    Migrations.MIGRATION_11_12,
                    Migrations.MIGRATION_12_13,
                    Migrations.MIGRATION_13_14,
                    Migrations.MIGRATION_14_15,
                    Migrations.MIGRATION_15_16,
                    Migrations.MIGRATION_16_17
                )
                .allowMainThreadQueries()
                .build()
                encryptedDb = targetDb

                // 4. Copy all 20 tables in a single atomic transaction (respecting FK order)
                targetDb.runInTransaction {
                    if (schools.isNotEmpty()) targetDb.schoolDao().insertSchoolsSync(schools)
                    if (classrooms.isNotEmpty()) targetDb.classroomDao().insertClassroomsSync(classrooms)
                    if (students.isNotEmpty()) targetDb.studentDao().insertStudentsSync(students)
                    if (assignments.isNotEmpty()) targetDb.assignmentDao().insertAssignmentsSync(assignments)
                    if (submissions.isNotEmpty()) targetDb.submissionDao().insertSubmissionsSync(submissions)
                    if (homeworkRecords.isNotEmpty()) targetDb.homeworkRecordDao().insertHomeworkRecordsSync(homeworkRecords)
                    if (attendanceRecords.isNotEmpty()) targetDb.attendanceDao().insertAttendanceRecordsSync(attendanceRecords)
                    if (interventions.isNotEmpty()) targetDb.interventionDao().insertInterventionsSync(interventions)
                    if (lessonPlans.isNotEmpty()) targetDb.plannerDao().insertLessonPlansSync(lessonPlans)
                    if (lessonPlanSessions.isNotEmpty()) targetDb.plannerDao().insertLessonPlanSessionsSync(lessonPlanSessions)
                    if (dailyLogs.isNotEmpty()) targetDb.plannerDao().insertDailyLogsSync(dailyLogs)
                    if (classSchedules.isNotEmpty()) targetDb.classScheduleDao().insertScheduleEntriesSync(classSchedules)
                    if (disciplineRecords.isNotEmpty()) targetDb.disciplineDao().insertDisciplineRecordsSync(disciplineRecords)
                    if (liveAssessments.isNotEmpty()) targetDb.liveAssessmentDao().insertAssessmentsSync(liveAssessments)
                    if (exams.isNotEmpty()) targetDb.examDao().insertExamsSync(exams)
                    if (examMarks.isNotEmpty()) targetDb.examDao().insertExamMarksSync(examMarks)
                    if (academicEvents.isNotEmpty()) targetDb.academicEventDao().insertEventsSync(academicEvents)
                    if (classroomActivities.isNotEmpty()) targetDb.classroomActivityDao().insertActivitiesSync(classroomActivities)
                    if (webSubmissions.isNotEmpty()) targetDb.webSubmissionDao().insertSubmissionsSync(webSubmissions)
                    if (faceEmbeddings.isNotEmpty()) targetDb.studentFaceEmbeddingDao().insertEmbeddingsSync(faceEmbeddings)
                }

                // 5. Verify row counts for every single table
                val mismatches = mutableListOf<String>()
                fun checkCount(table: String, expected: Int, actual: Int) {
                    if (actual != expected) mismatches.add("$table: expected $expected, got $actual")
                }
                checkCount("schools", schools.size, targetDb.schoolDao().getAllSchoolsOnce().size)
                checkCount("classrooms", classrooms.size, targetDb.classroomDao().getAllClassroomsIncludingArchived().size)
                checkCount("students", students.size, targetDb.studentDao().getAllStudentsOnce().size)
                checkCount("assignments", assignments.size, targetDb.assignmentDao().getAllAssignmentsOnce().size)
                checkCount("submissions", submissions.size, targetDb.submissionDao().getAllSubmissionsOnce().size)
                checkCount("homework_records", homeworkRecords.size, targetDb.homeworkRecordDao().getAllHomeworkRecordsOnce().size)
                checkCount("attendance_records", attendanceRecords.size, targetDb.attendanceDao().getAllAttendanceRecordsOnce().size)
                checkCount("interventions", interventions.size, targetDb.interventionDao().getAllInterventionsOnce().size)
                checkCount("lesson_plans", lessonPlans.size, targetDb.plannerDao().getAllLessonPlansOnce().size)
                checkCount("lesson_plan_sessions", lessonPlanSessions.size, targetDb.plannerDao().getAllLessonPlanSessionsOnce().size)
                checkCount("daily_logs", dailyLogs.size, targetDb.plannerDao().getAllDailyLogsOnce().size)
                checkCount("class_schedules", classSchedules.size, targetDb.classScheduleDao().getAllSchedulesOnce().size)
                checkCount("discipline_records", disciplineRecords.size, targetDb.disciplineDao().getAllDisciplineRecordsOnce().size)
                checkCount("live_assessments", liveAssessments.size, targetDb.liveAssessmentDao().getAllAssessmentsOnce().size)
                checkCount("exams", exams.size, targetDb.examDao().getAllExamsOnce().size)
                checkCount("exam_marks", examMarks.size, targetDb.examDao().getAllExamMarksOnce().size)
                checkCount("academic_events", academicEvents.size, targetDb.academicEventDao().getAllEventsOnce().size)
                checkCount("classroom_activities", classroomActivities.size, targetDb.classroomActivityDao().getAllActivitiesOnce().size)
                checkCount("web_submissions", webSubmissions.size, targetDb.webSubmissionDao().getAllSubmissionsOnce().size)
                checkCount("student_face_embeddings", faceEmbeddings.size, targetDb.studentFaceEmbeddingDao().getAllEmbeddingsSync().size)

                if (mismatches.isNotEmpty()) {
                    throw IllegalStateException("Sanity check failed: ${mismatches.joinToString("; ")}")
                }

                // Close databases cleanly before swapping files
                try { sourceDb.close() } catch (_: Exception) {}
                try { targetDb.close() } catch (_: Exception) {}
                legacyDb = null
                encryptedDb = null

                // 6. Move verified temp DB into place
                renameDbFiles(context, tempDbName, DatabaseMigrationEvaluator.ENCRYPTED_DB_NAME)

                // 7. Keep the original legacy DB as .bak for at least one release for recovery
                renameDbFiles(
                    context,
                    DatabaseMigrationEvaluator.LEGACY_DB_NAME,
                    DatabaseMigrationEvaluator.LEGACY_BACKUP_DB_NAME
                )
                DatabaseSecurityHelper.setMigrationV1Completed(context, true)

                hasMigrationFailed = false
                lastFailure = null

                MigrationResult.Success(
                    classroomsMigrated = classrooms.size,
                    studentsMigrated = students.size
                )
            } catch (e: Exception) {
                hasMigrationFailed = true
                val failure = MigrationResult.Failure(e, e.localizedMessage ?: "Unknown migration error")
                lastFailure = failure

                // Clean up only the temp DB so any existing encrypted/legacy DB stays untouched
                deleteDbFiles(context, "${DatabaseMigrationEvaluator.ENCRYPTED_DB_NAME}.tmp")

                failure
            } finally {
                try { legacyDb?.close() } catch (_: Exception) {}
                try { encryptedDb?.close() } catch (_: Exception) {}
            }
        }
    }

    /**
     * Safely exports legacy unencrypted database content to a JSON backup stream.
     * Can be invoked even when SQLCipher migration fails, providing teachers an emergency rescue path.
     */
    fun exportLegacyDatabaseToJson(uri: Uri): Result<Unit> {
        val legacyDbFile = context.getDatabasePath(DatabaseMigrationEvaluator.LEGACY_DB_NAME)
        val backupDbFile = context.getDatabasePath(DatabaseMigrationEvaluator.LEGACY_BACKUP_DB_NAME)

        val targetName = when {
            legacyDbFile.exists() -> DatabaseMigrationEvaluator.LEGACY_DB_NAME
            backupDbFile.exists() -> DatabaseMigrationEvaluator.LEGACY_BACKUP_DB_NAME
            else -> return Result.failure(IllegalStateException("No legacy database file found to export."))
        }

        var legacyDb: AppDatabase? = null
        return kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val sourceDb = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    targetName
                )
                .addMigrations(
                    Migrations.MIGRATION_6_7,
                    Migrations.MIGRATION_7_8,
                    Migrations.MIGRATION_8_9,
                    Migrations.MIGRATION_9_10,
                    Migrations.MIGRATION_10_11,
                    Migrations.MIGRATION_11_12,
                    Migrations.MIGRATION_12_13,
                    Migrations.MIGRATION_13_14,
                    Migrations.MIGRATION_14_15,
                    Migrations.MIGRATION_15_16,
                    Migrations.MIGRATION_16_17
                )
                .allowMainThreadQueries()
                .build()
                legacyDb = sourceDb

                val backupData = DatabaseBackupData(
                    classrooms = sourceDb.classroomDao().getAllClassroomsIncludingArchived(),
                    students = sourceDb.studentDao().getAllStudentsOnce(),
                    assignments = sourceDb.assignmentDao().getAllAssignmentsOnce(),
                    submissions = sourceDb.submissionDao().getAllSubmissionsOnce(),
                    homeworkRecords = sourceDb.homeworkRecordDao().getAllHomeworkRecordsOnce(),
                    attendanceRecords = sourceDb.attendanceDao().getAllAttendanceRecordsOnce(),
                    interventions = sourceDb.interventionDao().getAllInterventionsOnce(),
                    lessonPlans = sourceDb.plannerDao().getAllLessonPlansOnce(),
                    lessonPlanSessions = sourceDb.plannerDao().getAllLessonPlanSessionsOnce(),
                    dailyLogs = sourceDb.plannerDao().getAllDailyLogsOnce(),
                    classSchedules = sourceDb.classScheduleDao().getAllSchedulesOnce(),
                    disciplineRecords = sourceDb.disciplineDao().getAllDisciplineRecordsOnce(),
                    liveAssessments = sourceDb.liveAssessmentDao().getAllAssessmentsOnce(),
                    exams = sourceDb.examDao().getAllExamsOnce(),
                    examMarks = sourceDb.examDao().getAllExamMarksOnce(),
                    academicEvents = sourceDb.academicEventDao().getAllEventsOnce(),
                    schools = sourceDb.schoolDao().getAllSchoolsOnce(),
                    classroomActivities = sourceDb.classroomActivityDao().getAllActivitiesOnce(),
                    webSubmissions = sourceDb.webSubmissionDao().getAllSubmissionsOnce()
                )

                val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
                val adapter = moshi.adapter(DatabaseBackupData::class.java)
                val json = adapter.toJson(backupData)

                context.contentResolver.openOutputStream(uri)?.use { outputStream: OutputStream ->
                    outputStream.write(json.toByteArray())
                } ?: throw IllegalStateException("Could not open output stream for destination URI")

                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                try { legacyDb?.close() } catch (_: Exception) {}
            }
        }
    }

    private fun deleteDbFiles(ctx: Context, dbName: String) {
        val dbFile = ctx.getDatabasePath(dbName)
        listOf("", "-wal", "-shm", "-journal").forEach { suffix ->
            val target = if (suffix.isEmpty()) dbFile else File(dbFile.parentFile, "$dbName$suffix")
            if (target.exists()) {
                runCatching { target.delete() }
            }
        }
    }

    private fun renameDbFiles(ctx: Context, fromName: String, toName: String) {
        val fromMain = ctx.getDatabasePath(fromName)
        val toMain = ctx.getDatabasePath(toName)
        deleteDbFiles(ctx, toName)
        listOf("", "-wal", "-shm", "-journal").forEach { suffix ->
            val src = if (suffix.isEmpty()) fromMain else File(fromMain.parentFile, "$fromName$suffix")
            val dst = if (suffix.isEmpty()) toMain else File(toMain.parentFile, "$toName$suffix")
            if (src.exists()) {
                if (!src.renameTo(dst)) {
                    src.copyTo(dst, overwrite = true)
                    src.delete()
                }
            }
        }
    }
}

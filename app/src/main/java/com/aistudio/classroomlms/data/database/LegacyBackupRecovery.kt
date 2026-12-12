package com.aistudio.classroomlms.data.database

import android.content.Context
import androidx.room.Room
import com.aistudio.classroomlms.util.SafeLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LegacyRecoveryReport(
    val schoolsRecovered: Int = 0,
    val schoolLinksRestored: Int = 0,
    val lessonPlanSessionsRecovered: Int = 0,
    val lessonPlanSessionsSkipped: Int = 0,
    val academicEventsRecovered: Int = 0,
    val classroomActivitiesRecovered: Int = 0,
    val classroomActivitiesSkipped: Int = 0,
    val webSubmissionsRecovered: Int = 0
) {
    val totalRecovered: Int
        get() = schoolsRecovered + schoolLinksRestored + lessonPlanSessionsRecovered +
            academicEventsRecovered + classroomActivitiesRecovered + webSubmissionsRecovered
}

/**
 * One-time, non-destructive recovery of tables that earlier 1.7.x builds omitted when migrating
 * from unencrypted `classroom_lms_db` to SQLCipher `classroom_lms_db_encrypted`.
 *
 * Reads `classroom_lms_db.bak` if present, copies only missing records into the encrypted DB
 * (never overwriting newer rows, remapping IDs if collisions exist, skipping orphaned rows),
 * and keeps the `.bak` file untouched until a later release confirms recovery.
 */
object LegacyBackupRecovery {
    private const val TAG = "LegacyBackupRecovery"

    suspend fun recoverMissingDataIfNeeded(
        context: Context,
        targetDb: AppDatabase
    ): LegacyRecoveryReport? = withContext(Dispatchers.IO) {
        if (DatabaseSecurityHelper.isBakRecoveryV1Completed(context)) {
            return@withContext null
        }

        val bakFile = context.getDatabasePath(DatabaseMigrationEvaluator.LEGACY_BACKUP_DB_NAME)
        if (!bakFile.exists() || bakFile.length() == 0L) {
            DatabaseSecurityHelper.setBakRecoveryV1Completed(context, true)
            return@withContext null
        }

        var sourceDb: AppDatabase? = null
        try {
            sourceDb = Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                DatabaseMigrationEvaluator.LEGACY_BACKUP_DB_NAME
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

            val report = recoverFromSource(sourceDb, targetDb)
            DatabaseSecurityHelper.setBakRecoveryV1Completed(context, true)
            SafeLogger.i(
                TAG,
                "Recovery complete: recovered=${report.totalRecovered} " +
                    "(schools=${report.schoolsRecovered}, links=${report.schoolLinksRestored}, " +
                    "sessions=${report.lessonPlanSessionsRecovered}/${report.lessonPlanSessionsSkipped} skipped, " +
                    "events=${report.academicEventsRecovered}, " +
                    "activities=${report.classroomActivitiesRecovered}/${report.classroomActivitiesSkipped} skipped, " +
                    "web=${report.webSubmissionsRecovered})"
            )
            report
        } catch (e: Exception) {
            SafeLogger.e(TAG, "Legacy .bak recovery failed; will retry on next launch", e)
            null
        } finally {
            try { sourceDb?.close() } catch (_: Exception) {}
        }
    }

    /**
     * Pure DB-to-DB recovery logic separated for direct Robolectric / in-memory Room testing.
     */
    suspend fun recoverFromSource(
        sourceDb: AppDatabase,
        targetDb: AppDatabase
    ): LegacyRecoveryReport {
        val srcSchools = sourceDb.schoolDao().getAllSchoolsOnce()
        val srcClassrooms = sourceDb.classroomDao().getAllClassroomsIncludingArchived()
        val srcSessions = sourceDb.plannerDao().getAllLessonPlanSessionsOnce()
        val srcEvents = sourceDb.academicEventDao().getAllEventsOnce()
        val srcActivities = sourceDb.classroomActivityDao().getAllActivitiesOnce()
        val srcWebSubmissions = sourceDb.webSubmissionDao().getAllSubmissionsOnce()

        var schoolsRecovered = 0
        var schoolLinksRestored = 0
        var sessionsRecovered = 0
        var sessionsSkipped = 0
        var eventsRecovered = 0
        var activitiesRecovered = 0
        var activitiesSkipped = 0
        var webRecovered = 0

        targetDb.runInTransaction {
            // 1. Schools (match by normalized name + type; allocate new ID if old ID is taken)
            val existingSchools = targetDb.schoolDao().getAllSchoolsOnce().toMutableList()
            val usedSchoolIds = existingSchools.map { it.id }.toMutableSet()
            val schoolIdMap = mutableMapOf<Long, Long>()

            for (src in srcSchools) {
                val match = existingSchools.firstOrNull {
                    it.name.trim().equals(src.name.trim(), ignoreCase = true) &&
                        it.institutionType == src.institutionType
                }
                if (match != null) {
                    schoolIdMap[src.id] = match.id
                } else {
                    val toInsert = if (src.id in usedSchoolIds) src.copy(id = 0) else src
                    val rowId = targetDb.schoolDao().insertSchoolSync(toInsert)
                    schoolIdMap[src.id] = rowId
                    usedSchoolIds.add(rowId)
                    existingSchools.add(toInsert.copy(id = rowId))
                    schoolsRecovered++
                }
            }

            // 2. Restore classroom schoolId links where current classroom has schoolId == null
            val targetClassrooms = targetDb.classroomDao().getAllClassroomsIncludingArchivedSync()
            val targetClassroomById = targetClassrooms.associateBy { it.id }
            val existingClassroomIds = targetClassroomById.keys
            for (srcClass in srcClassrooms) {
                val oldSchoolId = srcClass.schoolId ?: continue
                val mappedSchoolId = schoolIdMap[oldSchoolId] ?: continue
                val currentClass = targetClassroomById[srcClass.id] ?: continue
                if (currentClass.schoolId == null) {
                    targetDb.classroomDao().updateSchoolIdSync(currentClass.id, mappedSchoolId)
                    schoolLinksRestored++
                }
            }

            // 3. Lesson plan sessions (skip orphaned lessonPlanId; never overwrite existing)
            val existingPlanIds = targetDb.plannerDao().getAllLessonPlansOnce().map { it.id }.toSet()
            val existingSessions = targetDb.plannerDao().getAllLessonPlanSessionsOnce()
            val usedSessionIds = existingSessions.map { it.id }.toMutableSet()
            val existingSessionKeys = existingSessions.map {
                Triple(it.lessonPlanId, it.sessionOrder, it.content.trim().lowercase())
            }.toMutableSet()

            val sessionsToInsert = srcSessions.mapNotNull { src ->
                if (src.lessonPlanId !in existingPlanIds) {
                    sessionsSkipped++
                    return@mapNotNull null
                }
                val key = Triple(src.lessonPlanId, src.sessionOrder, src.content.trim().lowercase())
                if (key in existingSessionKeys) return@mapNotNull null
                existingSessionKeys.add(key)
                val prepared = if (src.id in usedSessionIds) src.copy(id = 0) else src
                if (prepared.id != 0L) usedSessionIds.add(prepared.id)
                sessionsRecovered++
                prepared
            }
            if (sessionsToInsert.isNotEmpty()) {
                targetDb.plannerDao().insertLessonPlanSessionsSync(sessionsToInsert)
            }

            // 4. Academic events (never overwrite existing)
            val existingEvents = targetDb.academicEventDao().getAllEventsOnce()
            val usedEventIds = existingEvents.map { it.id }.toMutableSet()
            val existingEventKeys = existingEvents.map {
                Triple(it.title.trim().lowercase(), it.startDate, it.endDate)
            }.toMutableSet()

            val eventsToInsert = srcEvents.mapNotNull { src ->
                val key = Triple(src.title.trim().lowercase(), src.startDate, src.endDate)
                if (key in existingEventKeys) return@mapNotNull null
                existingEventKeys.add(key)
                val prepared = if (src.id in usedEventIds) src.copy(id = 0) else src
                if (prepared.id != 0L) usedEventIds.add(prepared.id)
                eventsRecovered++
                prepared
            }
            if (eventsToInsert.isNotEmpty()) {
                targetDb.academicEventDao().insertEventsSync(eventsToInsert)
            }

            // 5. Classroom activities (skip orphaned classroomId; never overwrite existing)
            val existingActivities = targetDb.classroomActivityDao().getAllActivitiesOnce()
            val usedActivityIds = existingActivities.map { it.id }.toMutableSet()
            val existingActivityKeys = existingActivities.map {
                Triple(it.classroomId, it.date, it.title.trim().lowercase())
            }.toMutableSet()

            val activitiesToInsert = srcActivities.mapNotNull { src ->
                if (src.classroomId !in existingClassroomIds) {
                    activitiesSkipped++
                    return@mapNotNull null
                }
                val key = Triple(src.classroomId, src.date, src.title.trim().lowercase())
                if (key in existingActivityKeys) return@mapNotNull null
                existingActivityKeys.add(key)
                val prepared = if (src.id in usedActivityIds) src.copy(id = 0) else src
                if (prepared.id != 0L) usedActivityIds.add(prepared.id)
                activitiesRecovered++
                prepared
            }
            if (activitiesToInsert.isNotEmpty()) {
                targetDb.classroomActivityDao().insertActivitiesSync(activitiesToInsert)
            }

            // 6. Web submissions (keyed by String id; never overwrite existing)
            val existingWebIds = targetDb.webSubmissionDao().getAllSubmissionsOnce().map { it.id }.toSet()
            val webToInsert = srcWebSubmissions.filter { it.id !in existingWebIds }
            if (webToInsert.isNotEmpty()) {
                targetDb.webSubmissionDao().insertSubmissionsSync(webToInsert)
                webRecovered = webToInsert.size
            }
        }

        return LegacyRecoveryReport(
            schoolsRecovered = schoolsRecovered,
            schoolLinksRestored = schoolLinksRestored,
            lessonPlanSessionsRecovered = sessionsRecovered,
            lessonPlanSessionsSkipped = sessionsSkipped,
            academicEventsRecovered = eventsRecovered,
            classroomActivitiesRecovered = activitiesRecovered,
            classroomActivitiesSkipped = activitiesSkipped,
            webSubmissionsRecovered = webRecovered
        )
    }
}

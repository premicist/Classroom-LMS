package com.aistudio.classroomlms.data.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.aistudio.classroomlms.data.entity.AcademicEventCategory
import com.aistudio.classroomlms.data.entity.AcademicEventEntity
import com.aistudio.classroomlms.data.entity.ClassroomActivityEntity
import com.aistudio.classroomlms.data.entity.ClassroomEntity
import com.aistudio.classroomlms.data.entity.InstitutionType
import com.aistudio.classroomlms.data.entity.LessonPlanEntity
import com.aistudio.classroomlms.data.entity.LessonPlanSessionEntity
import com.aistudio.classroomlms.data.entity.SchoolEntity
import com.aistudio.classroomlms.data.entity.WebSubmissionEntity
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LegacyBackupRecoveryTest {

    private lateinit var sourceDb: AppDatabase
    private lateinit var targetDb: AppDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        sourceDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        targetDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun teardown() {
        sourceDb.close()
        targetDb.close()
    }

    @Test
    fun recoversMissingRecordsLinksSchoolsSkipsOrphansAndDoesNotOverwriteNewer() = runTest {
        // Seed source (.bak) database
        val oldSchool = SchoolEntity(id = 1L, name = "Everest High", institutionType = InstitutionType.SCHOOL)
        sourceDb.schoolDao().insertSchoolsSync(listOf(oldSchool))

        val oldClassroom = ClassroomEntity(
            id = 10L, name = "Grade 10 A", subject = "Math", gradeLevel = "10",
            roomNumber = "101", scheduleInfo = "Mon-Fri", schoolId = 1L
        )
        sourceDb.classroomDao().insertClassroomsSync(listOf(oldClassroom))

        val plan = LessonPlanEntity(
            id = 100L, classroomId = 10L, unitTitle = "Unit 1 Algebra",
            description = "Core algebra unit", targetDate = 1791590400000L
        )
        sourceDb.plannerDao().insertLessonPlansSync(listOf(plan))

        val validSession = LessonPlanSessionEntity(id = 200L, lessonPlanId = 100L, sessionOrder = 1, content = "Linear equations")
        val orphanSession = LessonPlanSessionEntity(id = 201L, lessonPlanId = 999L, sessionOrder = 1, content = "Orphan")
        sourceDb.plannerDao().insertLessonPlansSync(
            listOf(
                LessonPlanEntity(
                    id = 999L, classroomId = 10L, unitTitle = "Deleted later",
                    description = "Will be deleted", targetDate = 1791763200000L
                )
            )
        )
        sourceDb.plannerDao().insertLessonPlanSessionsSync(listOf(validSession, orphanSession))

        val event = AcademicEventEntity(
            id = 300L, title = "Dashain Break", category = AcademicEventCategory.FESTIVAL_BREAK,
            startDate = "2026-10-15", endDate = "2026-10-25"
        )
        sourceDb.academicEventDao().insertEventsSync(listOf(event))

        val validActivity = ClassroomActivityEntity(id = 400L, classroomId = 10L, title = "Math Quiz", date = "2026-10-01")
        val deletedClass = ClassroomEntity(
            id = 99L, name = "Deleted", subject = "X", gradeLevel = "1",
            roomNumber = "0", scheduleInfo = ""
        )
        sourceDb.classroomDao().insertClassroomsSync(listOf(deletedClass))
        val orphanActivity = ClassroomActivityEntity(id = 401L, classroomId = 99L, title = "Orphan Activity", date = "2026-10-02")
        sourceDb.classroomActivityDao().insertActivitiesSync(listOf(validActivity, orphanActivity))

        val oldWeb = WebSubmissionEntity(
            id = "practice:1:row:2", sourceType = "PRACTICE", setOrTestId = "1", rowNumber = 2,
            studentName = "Aarav", studentClass = "10", section = "A", rollNo = "1",
            numericalScore = 5.0, numericalTotal = 10.0, answersJson = "{}", teacherGrade = "OLD"
        )
        val missingWeb = WebSubmissionEntity(
            id = "practice:1:row:3", sourceType = "PRACTICE", setOrTestId = "1", rowNumber = 3,
            studentName = "Sita", studentClass = "10", section = "A", rollNo = "2",
            numericalScore = 9.0, numericalTotal = 10.0, answersJson = "{}", teacherGrade = "A+"
        )
        sourceDb.webSubmissionDao().insertSubmissionsSync(listOf(oldWeb, missingWeb))

        // Seed target (encrypted) DB simulating an earlier 1.7.x migration with newer edits
        val targetSchoolDifferent = SchoolEntity(id = 1L, name = "New School", institutionType = InstitutionType.COLLEGE)
        targetDb.schoolDao().insertSchoolsSync(listOf(targetSchoolDifferent))
        val targetClassroom = oldClassroom.copy(schoolId = null)
        targetDb.classroomDao().insertClassroomsSync(listOf(targetClassroom))
        targetDb.plannerDao().insertLessonPlansSync(listOf(plan))
        val newerWeb = oldWeb.copy(teacherGrade = "NEW_UPDATED")
        targetDb.webSubmissionDao().insertSubmissionsSync(listOf(newerWeb))

        // Run recovery
        val report = LegacyBackupRecovery.recoverFromSource(sourceDb, targetDb)

        assertEquals(1, report.schoolsRecovered)
        assertEquals(1, report.schoolLinksRestored)
        assertEquals(1, report.lessonPlanSessionsRecovered)
        assertEquals(1, report.lessonPlanSessionsSkipped)
        assertEquals(1, report.academicEventsRecovered)
        assertEquals(1, report.classroomActivitiesRecovered)
        assertEquals(1, report.classroomActivitiesSkipped)
        assertEquals(1, report.webSubmissionsRecovered)

        // Verify remapped schoolId link on classroom (id=1 was taken by New School)
        val recoveredSchool = targetDb.schoolDao().getAllSchoolsOnce().first { it.name == "Everest High" }
        val updatedClass = targetDb.classroomDao().getClassroomByIdOnce(10L)!!
        assertEquals(recoveredSchool.id, updatedClass.schoolId)

        // Verify newer web submission was NOT overwritten
        val targetWebById = targetDb.webSubmissionDao().getAllSubmissionsOnce().associateBy { it.id }
        assertEquals("NEW_UPDATED", targetWebById["practice:1:row:2"]?.teacherGrade)
        assertEquals("A+", targetWebById["practice:1:row:3"]?.teacherGrade)

        // Verify running recovery a second time is idempotent
        val secondReport = LegacyBackupRecovery.recoverFromSource(sourceDb, targetDb)
        assertEquals(0, secondReport.totalRecovered)
        assertEquals(1, secondReport.lessonPlanSessionsSkipped)
        assertEquals(1, secondReport.classroomActivitiesSkipped)
    }
}

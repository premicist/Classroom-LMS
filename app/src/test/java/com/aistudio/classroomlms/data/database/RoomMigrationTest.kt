package com.aistudio.classroomlms.data.database

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RoomMigrationTest {

    private val testDbName = "migration-test-db"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun migrate10To16_validatesAllMigrations() {
        helper.createDatabase(testDbName, 10).close()

        val db = helper.runMigrationsAndValidate(
            testDbName,
            16,
            true,
            Migrations.MIGRATION_10_11,
            Migrations.MIGRATION_11_12,
            Migrations.MIGRATION_12_13,
            Migrations.MIGRATION_13_14,
            Migrations.MIGRATION_14_15,
            Migrations.MIGRATION_15_16
        )
        db.close()
    }

    @Test
    fun migrate15To16_addsExpectedIndices() {
        helper.createDatabase(testDbName, 15).close()

        val db = helper.runMigrationsAndValidate(
            testDbName,
            16,
            true,
            Migrations.MIGRATION_15_16
        )
        db.close()
    }

    @Test
    fun migrate16To17_deduplicatesExamMarksAndAddsUniqueIndex() {
        helper.createDatabase(testDbName, 16).apply {
            execSQL("INSERT INTO classrooms (id, name, subject, gradeLevel, roomNumber, scheduleInfo, colorHex, iconName, academicYear, linkedSpreadsheetId, createdAt, isArchived, schoolId) VALUES (1, '10A', 'Math', '10', '101', 'Daily', 0, 'school', '2026', NULL, 1000, 0, NULL)")
            execSQL("INSERT INTO students (id, classroomId, name, studentNumber, email, guardianContact, avatarColorHex, photoPath, notes, customAttributes, createdAt) VALUES (10, 1, 'Aarav', '01', '', '', 0, NULL, '', '', 1000)")
            execSQL("INSERT INTO exams (id, classroomId, category, title, topicOrChapter, fullMarks, passMarks, date, createdAt) VALUES (100, 1, 'TERMINAL', 'Term 1', 'All', 100.0, 40.0, '2026-10-01', 1000)")
            // Duplicate rows for same (examId=100, studentId=10); id=2 is newer and must survive
            execSQL("INSERT INTO exam_marks (id, examId, studentId, marksObtained, remarks, isAbsent, updatedAt) VALUES (1, 100, 10, 50.0, 'old', 0, 1000)")
            execSQL("INSERT INTO exam_marks (id, examId, studentId, marksObtained, remarks, isAbsent, updatedAt) VALUES (2, 100, 10, 88.0, 'new', 0, 2000)")
            close()
        }

        val db = helper.runMigrationsAndValidate(
            testDbName,
            17,
            true,
            Migrations.MIGRATION_16_17
        )
        db.query("SELECT id, marksObtained, remarks FROM exam_marks").use { cursor ->
            assertEquals(1, cursor.count)
            cursor.moveToFirst()
            assertEquals(2L, cursor.getLong(0))
            assertEquals(88.0, cursor.getDouble(1), 0.001)
            assertEquals("new", cursor.getString(2))
        }
        db.close()
    }
}

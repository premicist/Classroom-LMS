package com.aistudio.classroomlms.data.database

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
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
}

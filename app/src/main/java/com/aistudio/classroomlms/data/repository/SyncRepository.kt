package com.aistudio.classroomlms.data.repository

import com.aistudio.classroomlms.data.database.AppDatabase
import com.aistudio.classroomlms.data.network.AddSheetRequest
import com.aistudio.classroomlms.data.network.BatchUpdateSpreadsheetRequest
import com.aistudio.classroomlms.data.network.GoogleSheetsApi
import com.aistudio.classroomlms.data.network.Request
import com.aistudio.classroomlms.data.network.SheetProperties
import com.aistudio.classroomlms.data.repository.sync.AcademicSheetsSync
import com.aistudio.classroomlms.data.repository.sync.RosterSheetsSync
import com.aistudio.classroomlms.data.repository.sync.SheetsSyncContext
import com.aistudio.classroomlms.data.repository.sync.SheetsSyncSupport
import com.aistudio.classroomlms.data.repository.sync.SupportAndExamSheetsSync
import com.aistudio.classroomlms.util.SafeLogger
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

class SyncRepository(
    private val database: AppDatabase,
    private val accessToken: String
) {
    private val tag = "SyncRepository"
    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl("https://sheets.googleapis.com/")
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    private val api = retrofit.create(GoogleSheetsApi::class.java)

    /**
     * Downloads and merges roster, attendance, homework, grades, interventions,
     * discipline, and exam marks from the linked spreadsheet.
     */
    suspend fun downloadFromSheets(classroomId: Long, spreadsheetId: String): String = withContext(Dispatchers.IO) {
        val ctx = SheetsSyncContext(database, api, spreadsheetId, "Bearer $accessToken", tag)

        val spreadsheet = try {
            api.getSpreadsheet(spreadsheetId, ctx.authHeader)
        } catch (e: Exception) {
            SafeLogger.e(tag, "Failed to connect to spreadsheet", e)
            return@withContext "Download failed: Could not connect to Google Sheet. Check Sheet ID and permissions."
        }

        SupportAndExamSheetsSync.downloadExamMarks(ctx, classroomId, spreadsheet)

        val rosterResult = RosterSheetsSync.downloadRoster(ctx, classroomId, spreadsheet)
        if (rosterResult.errorMessage != null) {
            return@withContext rosterResult.errorMessage
        }

        val allStudents = database.studentDao().getStudentsByClassroomOnce(classroomId)
        AcademicSheetsSync.downloadAttendance(ctx, classroomId, allStudents)
        AcademicSheetsSync.downloadHomework(ctx, classroomId, allStudents)
        AcademicSheetsSync.downloadGrades(ctx, classroomId, allStudents)
        SupportAndExamSheetsSync.downloadInterventions(ctx, classroomId, allStudents)
        SupportAndExamSheetsSync.downloadDiscipline(ctx, classroomId, allStudents)

        if (rosterResult.addedCount == 0 && rosterResult.updatedCount == 0) {
            "Download complete. Roster is up to date."
        } else {
            "Download complete. Roster: added ${rosterResult.addedCount}, updated ${rosterResult.updatedCount}."
        }
    }

    suspend fun uploadToSheets(classroomId: Long, spreadsheetId: String): String = withContext(Dispatchers.IO) {
        val ctx = SheetsSyncContext(database, api, spreadsheetId, "Bearer $accessToken", tag)
        val students = database.studentDao().getStudentsByClassroomOnce(classroomId).sortedBy { it.name }
        if (students.isEmpty()) return@withContext "No students to export."

        val spreadsheet = try {
            api.getSpreadsheet(spreadsheetId, ctx.authHeader)
        } catch (e: Exception) {
            SafeLogger.e(tag, "Failed to get spreadsheet metadata", e)
            return@withContext "Upload failed: Cannot access Google Sheet."
        }

        val exams = database.examDao().getExamsForClassroomOnce(classroomId)
        val existingTitles = spreadsheet.sheets?.map { it.properties.title }?.toSet() ?: emptySet()
        val requiredSheets = listOf("Attendance", "Homework", "Grades", "Interventions", "Discipline_Log") +
            exams.map { SheetsSyncSupport.examSheetTitle(it) }.distinct()
        val missingSheets = requiredSheets.filter { !existingTitles.contains(it) }

        if (missingSheets.isNotEmpty()) {
            try {
                val requests = missingSheets.map { title ->
                    Request(addSheet = AddSheetRequest(properties = SheetProperties(title = title)))
                }
                api.batchUpdate(spreadsheetId, ctx.authHeader, BatchUpdateSpreadsheetRequest(requests))
            } catch (e: Exception) {
                SafeLogger.w(tag, "Failed to auto-create missing tabs, attempting export anyway: ${e.message}")
            }
        }

        try {
            RosterSheetsSync.uploadRoster(ctx, spreadsheet, students)
            AcademicSheetsSync.uploadAttendance(ctx, classroomId, students)
            AcademicSheetsSync.uploadHomework(ctx, classroomId, students)
            AcademicSheetsSync.uploadGrades(ctx, classroomId, students)
            SupportAndExamSheetsSync.uploadInterventions(ctx, classroomId, students)
            SupportAndExamSheetsSync.uploadDiscipline(ctx, classroomId, students)
            SupportAndExamSheetsSync.uploadExams(ctx, exams, students)
            "Upload complete."
        } catch (e: Exception) {
            SafeLogger.e(tag, "Export error", e)
            "Upload failed: Check connection, spreadsheet permissions, and try again."
        }
    }
}

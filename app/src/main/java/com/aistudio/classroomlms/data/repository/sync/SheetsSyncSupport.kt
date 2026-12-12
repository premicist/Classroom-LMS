package com.aistudio.classroomlms.data.repository.sync

import com.aistudio.classroomlms.data.database.AppDatabase
import com.aistudio.classroomlms.data.entity.ExamEntity
import com.aistudio.classroomlms.data.entity.StudentEntity
import com.aistudio.classroomlms.data.network.GoogleSheetsApi
import com.aistudio.classroomlms.data.network.ValueRange
import com.aistudio.classroomlms.util.SafeLogger
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal data class SheetsSyncContext(
    val database: AppDatabase,
    val api: GoogleSheetsApi,
    val spreadsheetId: String,
    val authHeader: String,
    val tag: String = "SyncRepository"
)

internal data class StudentColumnIndices(
    val studentIdIdx: Int,
    val nameIdx: Int
)

internal object SheetsSyncSupport {

    fun todayIsoDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun findStudentColumnIndices(headers: List<String>): StudentColumnIndices {
        val studentIdIdx = headers.indexOfFirst {
            it.equals("Student ID", ignoreCase = true) || it.equals("Student Number", ignoreCase = true)
        }
        val nameIdx = headers.indexOfFirst {
            it.equals("Student Name", ignoreCase = true) || it.equals("Name", ignoreCase = true)
        }
        return StudentColumnIndices(studentIdIdx, nameIdx)
    }

    fun matchStudent(
        row: List<String>,
        indices: StudentColumnIndices,
        students: List<StudentEntity>
    ): StudentEntity? {
        val studentIdStr = if (indices.studentIdIdx >= 0) row.getOrNull(indices.studentIdIdx).orEmpty() else ""
        val nameStr = if (indices.nameIdx >= 0) row.getOrNull(indices.nameIdx).orEmpty() else ""
        return students.find {
            (studentIdStr.isNotBlank() && it.studentNumber == studentIdStr) ||
                (nameStr.isNotBlank() && it.name.equals(nameStr, ignoreCase = true))
        }
    }

    suspend fun readSheetRowsOrNull(
        ctx: SheetsSyncContext,
        range: String,
        tabLabel: String
    ): List<List<String>>? {
        return try {
            ctx.api.getSheetValues(ctx.spreadsheetId, range, ctx.authHeader).values
        } catch (e: Exception) {
            SafeLogger.d(ctx.tag, "$tabLabel tab not found or unreadable: ${e.message}")
            null
        }
    }

    suspend fun writeSheetRows(
        ctx: SheetsSyncContext,
        range: String,
        rows: List<List<String>>
    ) {
        ctx.api.updateSheetValues(
            spreadsheetId = ctx.spreadsheetId,
            range = range,
            authHeader = ctx.authHeader,
            body = ValueRange(range, "ROWS", rows)
        )
    }

    fun examSheetTitle(exam: ExamEntity): String {
        val raw = if (exam.title.startsWith(exam.category.sheetPrefix, ignoreCase = true)) {
            exam.title
        } else {
            "${exam.category.sheetPrefix}-${exam.title.ifBlank { exam.id.toString() }}"
        }
        return raw.replace(Regex("[\\[\\]:*?/\\\\]"), "_").take(95)
    }
}

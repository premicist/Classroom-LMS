package com.aistudio.classroomlms.data.repository.sync

import com.aistudio.classroomlms.data.entity.StudentEntity
import com.aistudio.classroomlms.data.network.Spreadsheet
import com.aistudio.classroomlms.util.SafeLogger

internal object RosterSheetsSync {

    data class RosterDownloadResult(
        val errorMessage: String? = null,
        val addedCount: Int = 0,
        val updatedCount: Int = 0
    )

    suspend fun downloadRoster(
        ctx: SheetsSyncContext,
        classroomId: Long,
        spreadsheet: Spreadsheet
    ): RosterDownloadResult {
        val rosterSheetTitle = spreadsheet.sheets?.firstOrNull()?.properties?.title ?: "Sheet1"
        val rows = try {
            ctx.api.getSheetValues(ctx.spreadsheetId, "$rosterSheetTitle!A:Z", ctx.authHeader).values
        } catch (e: Exception) {
            SafeLogger.e(ctx.tag, "Failed to read sheet values", e)
            return RosterDownloadResult(errorMessage = "Download failed: Could not read sheet '$rosterSheetTitle'.")
        }

        if (rows.isNullOrEmpty()) {
            return RosterDownloadResult(errorMessage = "Download failed: Sheet '$rosterSheetTitle' is empty.")
        }

        val headers = rows[0]
        val studentNumberIndex = headers.indexOfFirst {
            it.equals("Student Number", ignoreCase = true) || it.equals("Student ID", ignoreCase = true)
        }
        val nameIndex = headers.indexOfFirst {
            it.equals("Name", ignoreCase = true) ||
                it.equals("Student Name", ignoreCase = true) ||
                it.equals("First Name", ignoreCase = true)
        }
        val emailIndex = headers.indexOfFirst { it.equals("Email", ignoreCase = true) }

        if (nameIndex == -1) {
            return RosterDownloadResult(
                errorMessage = "Download failed: Could not find a 'Name' column in row 1 of '$rosterSheetTitle'."
            )
        }

        val parsedStudents = mutableListOf<StudentEntity>()
        for (i in 1 until rows.size) {
            val row = rows[i]
            if (row.isEmpty()) continue

            val studentNumber = if (studentNumberIndex >= 0) row.getOrNull(studentNumberIndex).orEmpty() else ""
            val name = if (nameIndex >= 0) row.getOrNull(nameIndex).orEmpty() else ""
            val email = if (emailIndex >= 0) row.getOrNull(emailIndex).orEmpty() else ""
            if (name.isBlank()) continue

            val customAttributes = mutableMapOf<String, String>()
            for (j in headers.indices) {
                if (j != studentNumberIndex && j != nameIndex && j != emailIndex) {
                    val headerName = headers[j]
                    val value = row.getOrNull(j)
                    if (headerName.isNotBlank() && !value.isNullOrBlank()) {
                        customAttributes[headerName] = value
                    }
                }
            }

            parsedStudents.add(
                StudentEntity(
                    classroomId = classroomId,
                    name = name,
                    studentNumber = studentNumber,
                    email = email,
                    customAttributes = customAttributes
                )
            )
        }

        val existingStudents = ctx.database.studentDao().getStudentsByClassroomOnce(classroomId)
        var addedCount = 0
        var updatedCount = 0

        for (parsed in parsedStudents) {
            val existing = existingStudents.find { candidate ->
                if (parsed.studentNumber.isNotBlank() && candidate.studentNumber.isNotBlank()) {
                    candidate.studentNumber.equals(parsed.studentNumber, ignoreCase = true)
                } else {
                    candidate.name.equals(parsed.name, ignoreCase = true)
                }
            }

            if (existing != null) {
                if (existing.name != parsed.name ||
                    existing.studentNumber != parsed.studentNumber ||
                    existing.email != parsed.email ||
                    existing.customAttributes != parsed.customAttributes
                ) {
                    ctx.database.studentDao().updateStudent(
                        existing.copy(
                            name = parsed.name,
                            studentNumber = parsed.studentNumber,
                            email = parsed.email,
                            customAttributes = parsed.customAttributes
                        )
                    )
                    updatedCount++
                }
            } else {
                ctx.database.studentDao().insertStudent(parsed)
                addedCount++
            }
        }

        return RosterDownloadResult(addedCount = addedCount, updatedCount = updatedCount)
    }

    suspend fun uploadRoster(
        ctx: SheetsSyncContext,
        spreadsheet: Spreadsheet,
        students: List<StudentEntity>
    ) {
        val rosterSheetTitle = spreadsheet.sheets?.firstOrNull()?.properties?.title ?: "Sheet1"
        val existingRosterRows = try {
            ctx.api.getSheetValues(ctx.spreadsheetId, "$rosterSheetTitle!A:Z", ctx.authHeader).values ?: emptyList()
        } catch (e: Exception) {
            SafeLogger.d(ctx.tag, "Could not read existing roster tab '$rosterSheetTitle': ${e.message}")
            emptyList()
        }

        val headers = if (existingRosterRows.isNotEmpty() && existingRosterRows[0].isNotEmpty()) {
            existingRosterRows[0].toMutableList()
        } else {
            mutableListOf("Student ID", "Name", "Email")
        }

        var studentNumberIdx = headers.indexOfFirst {
            it.equals("Student Number", ignoreCase = true) || it.equals("Student ID", ignoreCase = true)
        }
        var nameIdx = headers.indexOfFirst {
            it.equals("Name", ignoreCase = true) ||
                it.equals("Student Name", ignoreCase = true) ||
                it.equals("First Name", ignoreCase = true)
        }
        var emailIdx = headers.indexOfFirst { it.equals("Email", ignoreCase = true) }

        if (studentNumberIdx == -1) {
            headers.add("Student ID")
            studentNumberIdx = headers.lastIndex
        }
        if (nameIdx == -1) {
            headers.add("Name")
            nameIdx = headers.lastIndex
        }
        if (emailIdx == -1) {
            headers.add("Email")
            emailIdx = headers.lastIndex
        }

        val updatedRosterRows = mutableListOf<List<String>>()
        updatedRosterRows.add(headers)
        val matchedStudentIds = mutableSetOf<Long>()

        for (i in 1 until existingRosterRows.size) {
            val existingRow = existingRosterRows[i]
            if (existingRow.all { it.isBlank() }) continue

            val rowNumber = existingRow.getOrNull(studentNumberIdx)?.trim().orEmpty()
            val rowName = existingRow.getOrNull(nameIdx)?.trim().orEmpty()

            val matchedStudent = students.find { s ->
                if (rowNumber.isNotBlank() && s.studentNumber.isNotBlank()) {
                    s.studentNumber.equals(rowNumber, ignoreCase = true)
                } else if (rowName.isNotBlank()) {
                    s.name.equals(rowName, ignoreCase = true)
                } else {
                    false
                }
            }

            if (matchedStudent != null) {
                matchedStudentIds.add(matchedStudent.id)
                val newRow = MutableList(headers.size) { col -> existingRow.getOrNull(col).orEmpty() }
                newRow[studentNumberIdx] = matchedStudent.studentNumber
                newRow[nameIdx] = matchedStudent.name
                newRow[emailIdx] = matchedStudent.email
                headers.forEachIndexed { col, header ->
                    if (col != studentNumberIdx && col != nameIdx && col != emailIdx) {
                        matchedStudent.customAttributes[header]?.let { attrVal ->
                            newRow[col] = attrVal
                        }
                    }
                }
                updatedRosterRows.add(newRow)
            } else {
                val paddedRow = MutableList(headers.size) { col -> existingRow.getOrNull(col).orEmpty() }
                updatedRosterRows.add(paddedRow)
            }
        }

        for (student in students) {
            if (student.id !in matchedStudentIds) {
                val newRow = MutableList(headers.size) { "" }
                newRow[studentNumberIdx] = student.studentNumber
                newRow[nameIdx] = student.name
                newRow[emailIdx] = student.email
                headers.forEachIndexed { col, header ->
                    if (col != studentNumberIdx && col != nameIdx && col != emailIdx) {
                        student.customAttributes[header]?.let { attrVal ->
                            newRow[col] = attrVal
                        }
                    }
                }
                updatedRosterRows.add(newRow)
            }
        }

        SheetsSyncSupport.writeSheetRows(ctx, "$rosterSheetTitle!A1", updatedRosterRows)
    }
}

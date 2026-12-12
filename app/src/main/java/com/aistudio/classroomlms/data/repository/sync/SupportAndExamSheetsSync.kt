package com.aistudio.classroomlms.data.repository.sync

import com.aistudio.classroomlms.data.entity.BehaviorCategory
import com.aistudio.classroomlms.data.entity.BehaviorSeverity
import com.aistudio.classroomlms.data.entity.DisciplineRecordEntity
import com.aistudio.classroomlms.data.entity.ExamCategory
import com.aistudio.classroomlms.data.entity.ExamEntity
import com.aistudio.classroomlms.data.entity.ExamMarkEntity
import com.aistudio.classroomlms.data.entity.InterventionEntity
import com.aistudio.classroomlms.data.entity.InterventionType
import com.aistudio.classroomlms.data.entity.StudentEntity
import com.aistudio.classroomlms.data.network.Spreadsheet
import com.aistudio.classroomlms.util.SafeLogger

internal object SupportAndExamSheetsSync {

    suspend fun downloadInterventions(
        ctx: SheetsSyncContext,
        classroomId: Long,
        students: List<StudentEntity>
    ) {
        val rows = SheetsSyncSupport.readSheetRowsOrNull(ctx, "Interventions!A:Z", "Interventions") ?: return
        if (rows.size < 2) return

        val headers = rows[0]
        val indices = SheetsSyncSupport.findStudentColumnIndices(headers)
        val dateIdx = headers.indexOfFirst { it.equals("Date", ignoreCase = true) }
        val typeIdx = headers.indexOfFirst { it.equals("Type", ignoreCase = true) }
        val titleIdx = headers.indexOfFirst { it.equals("Title", ignoreCase = true) }
        val notesIdx = headers.indexOfFirst { it.equals("Notes", ignoreCase = true) }
        val resolvedIdx = headers.indexOfFirst { it.equals("Resolved", ignoreCase = true) }

        val todayStr = SheetsSyncSupport.todayIsoDate()
        val existingInterventions = ctx.database.interventionDao().getInterventionsByClassroomOnce(classroomId)

        for (i in 1 until rows.size) {
            val row = rows[i]
            if (row.isEmpty()) continue
            val student = SheetsSyncSupport.matchStudent(row, indices, students) ?: continue

            val dateStr = if (dateIdx >= 0) row.getOrNull(dateIdx)?.trim()?.ifBlank { todayStr } ?: todayStr else todayStr
            val titleStr = if (titleIdx >= 0) row.getOrNull(titleIdx)?.trim().orEmpty() else ""
            if (titleStr.isBlank()) continue

            val typeStr = if (typeIdx >= 0) row.getOrNull(typeIdx)?.trim().orEmpty() else ""
            val notesStr = if (notesIdx >= 0) row.getOrNull(notesIdx)?.trim().orEmpty() else ""
            val resolvedBool = parseBooleanCell(row, resolvedIdx)

            val typeEnum = InterventionType.entries.find {
                it.displayName.equals(typeStr, ignoreCase = true) || it.name.equals(typeStr, ignoreCase = true)
            } ?: InterventionType.TUTORING

            val existing = existingInterventions.find {
                it.studentId == student.id && it.date == dateStr && it.title.equals(titleStr, ignoreCase = true)
            }
            if (existing != null) {
                ctx.database.interventionDao().updateIntervention(
                    existing.copy(type = typeEnum, notes = notesStr, resolved = resolvedBool)
                )
            } else {
                ctx.database.interventionDao().insertIntervention(
                    InterventionEntity(
                        studentId = student.id,
                        classroomId = classroomId,
                        date = dateStr,
                        type = typeEnum,
                        title = titleStr,
                        notes = notesStr,
                        resolved = resolvedBool
                    )
                )
            }
        }
    }

    suspend fun uploadInterventions(
        ctx: SheetsSyncContext,
        classroomId: Long,
        students: List<StudentEntity>
    ) {
        val interventions = ctx.database.interventionDao().getInterventionsByClassroomOnce(classroomId)
        val rows = mutableListOf<List<String>>()
        rows.add(listOf("Student Name", "Student ID", "Date", "Type", "Title", "Notes", "Resolved"))

        for (intervention in interventions) {
            val student = students.find { it.id == intervention.studentId }
            rows.add(
                listOf(
                    student?.name ?: "Unknown",
                    student?.studentNumber.orEmpty(),
                    intervention.date,
                    intervention.type.displayName,
                    intervention.title,
                    intervention.notes,
                    if (intervention.resolved) "Yes" else "No"
                )
            )
        }

        SheetsSyncSupport.writeSheetRows(ctx, "Interventions!A1", rows)
    }

    suspend fun downloadDiscipline(
        ctx: SheetsSyncContext,
        classroomId: Long,
        students: List<StudentEntity>
    ) {
        val rows = SheetsSyncSupport.readSheetRowsOrNull(ctx, "Discipline_Log!A:Z", "Discipline_Log") ?: return
        if (rows.size < 2) return

        val headers = rows[0]
        val indices = SheetsSyncSupport.findStudentColumnIndices(headers)
        val dateIdx = headers.indexOfFirst { it.equals("Date", ignoreCase = true) }
        val categoryIdx = headers.indexOfFirst { it.equals("Category", ignoreCase = true) }
        val severityIdx = headers.indexOfFirst { it.equals("Severity", ignoreCase = true) }
        val titleIdx = headers.indexOfFirst { it.equals("Title", ignoreCase = true) }
        val descIdx = headers.indexOfFirst { it.equals("Description", ignoreCase = true) }
        val actionIdx = headers.indexOfFirst { it.equals("Action Taken", ignoreCase = true) }
        val parentNotifiedIdx = headers.indexOfFirst { it.equals("Parent Notified", ignoreCase = true) }
        val resolvedIdx = headers.indexOfFirst { it.equals("Resolved", ignoreCase = true) }

        val todayStr = SheetsSyncSupport.todayIsoDate()
        val existingDiscipline = ctx.database.disciplineDao().getDisciplineRecordsByClassroomOnce(classroomId)

        for (i in 1 until rows.size) {
            val row = rows[i]
            if (row.isEmpty()) continue
            val student = SheetsSyncSupport.matchStudent(row, indices, students) ?: continue

            val dateStr = if (dateIdx >= 0) row.getOrNull(dateIdx)?.trim()?.ifBlank { todayStr } ?: todayStr else todayStr
            val titleStr = if (titleIdx >= 0) row.getOrNull(titleIdx)?.trim().orEmpty() else ""
            if (titleStr.isBlank()) continue

            val categoryStr = if (categoryIdx >= 0) row.getOrNull(categoryIdx)?.trim().orEmpty() else ""
            val severityStr = if (severityIdx >= 0) row.getOrNull(severityIdx)?.trim().orEmpty() else ""
            val descStr = if (descIdx >= 0) row.getOrNull(descIdx)?.trim().orEmpty() else ""
            val actionStr = if (actionIdx >= 0) row.getOrNull(actionIdx)?.trim().orEmpty() else ""
            val parentNotifiedBool = parseBooleanCell(row, parentNotifiedIdx)
            val resolvedBool = parseBooleanCell(row, resolvedIdx)

            val categoryEnum = BehaviorCategory.entries.find {
                it.displayName.equals(categoryStr, ignoreCase = true) || it.name.equals(categoryStr, ignoreCase = true)
            } ?: BehaviorCategory.CLASSROOM_DISRUPTION

            val severityEnum = BehaviorSeverity.entries.find {
                it.displayName.equals(severityStr, ignoreCase = true) || it.name.equals(severityStr, ignoreCase = true)
            } ?: BehaviorSeverity.LOW_WARNING

            val existing = existingDiscipline.find {
                it.studentId == student.id && it.date == dateStr && it.title.equals(titleStr, ignoreCase = true)
            }
            if (existing != null) {
                ctx.database.disciplineDao().updateDisciplineRecord(
                    existing.copy(
                        category = categoryEnum,
                        severity = severityEnum,
                        description = descStr,
                        actionTaken = actionStr,
                        parentNotified = parentNotifiedBool,
                        resolved = resolvedBool
                    )
                )
            } else {
                ctx.database.disciplineDao().insertDisciplineRecord(
                    DisciplineRecordEntity(
                        studentId = student.id,
                        classroomId = classroomId,
                        date = dateStr,
                        category = categoryEnum,
                        severity = severityEnum,
                        title = titleStr,
                        description = descStr,
                        actionTaken = actionStr,
                        parentNotified = parentNotifiedBool,
                        resolved = resolvedBool
                    )
                )
            }
        }
    }

    suspend fun uploadDiscipline(
        ctx: SheetsSyncContext,
        classroomId: Long,
        students: List<StudentEntity>
    ) {
        val disciplineRecords = ctx.database.disciplineDao().getDisciplineRecordsByClassroomOnce(classroomId)
        val rows = mutableListOf<List<String>>()
        rows.add(
            listOf(
                "Student Name", "Student ID", "Date", "Category", "Severity",
                "Title", "Description", "Action Taken", "Parent Notified", "Resolved"
            )
        )

        for (record in disciplineRecords) {
            val student = students.find { it.id == record.studentId }
            rows.add(
                listOf(
                    student?.name ?: "Unknown",
                    student?.studentNumber.orEmpty(),
                    record.date,
                    record.category.displayName,
                    record.severity.displayName,
                    record.title,
                    record.description,
                    record.actionTaken,
                    if (record.parentNotified) "Yes" else "No",
                    if (record.resolved) "Yes" else "No"
                )
            )
        }

        SheetsSyncSupport.writeSheetRows(ctx, "Discipline_Log!A1", rows)
    }

    suspend fun downloadExamMarks(
        ctx: SheetsSyncContext,
        classroomId: Long,
        spreadsheet: Spreadsheet
    ) {
        val students = ctx.database.studentDao().getStudentsByClassroomOnce(classroomId)
        if (students.isEmpty()) return

        val examCategories = ExamCategory.entries
        val examSheets = spreadsheet.sheets?.filter { sheet ->
            val title = sheet.properties.title
            examCategories.any { cat -> title.startsWith(cat.sheetPrefix, ignoreCase = true) }
        } ?: return

        for (sheet in examSheets) {
            val title = sheet.properties.title
            val category = examCategories.find { title.startsWith(it.sheetPrefix, ignoreCase = true) } ?: continue

            val rows = try {
                ctx.api.getSheetValues(spreadsheet.spreadsheetId, "'$title'!A1:Z1000", ctx.authHeader).values
            } catch (_: Exception) {
                continue
            } ?: continue
            if (rows.size < 2) continue

            val configRow = rows[0]
            val headers = rows[1]

            val dateStr = configRow.find { it.startsWith("Date:", ignoreCase = true) }?.substringAfter(":")?.trim() ?: "2024-01-01"
            val fullMarks = configRow.find { it.startsWith("Full Marks:", ignoreCase = true) }?.substringAfter(":")?.trim()?.toDoubleOrNull() ?: 100.0
            val passMarks = configRow.find { it.startsWith("Pass Marks:", ignoreCase = true) }?.substringAfter(":")?.trim()?.toDoubleOrNull() ?: 40.0
            val topic = configRow.find { it.startsWith("Topic:", ignoreCase = true) }?.substringAfter(":")?.trim().orEmpty()

            val existingExams = ctx.database.examDao().getExamsForClassroomOnce(classroomId)
            var exam = existingExams.find {
                it.category == category && (
                    it.title.equals(title, ignoreCase = true) ||
                        title.equals("${it.category.sheetPrefix}-${it.title}", ignoreCase = true)
                    )
            }

            if (exam == null) {
                val newExam = ExamEntity(
                    classroomId = classroomId,
                    category = category,
                    title = title,
                    topicOrChapter = topic,
                    fullMarks = fullMarks,
                    passMarks = passMarks,
                    date = dateStr
                )
                val id = ctx.database.examDao().insertExam(newExam)
                exam = newExam.copy(id = id)
            } else if (exam.fullMarks != fullMarks || exam.passMarks != passMarks || exam.date != dateStr || exam.topicOrChapter != topic) {
                exam = exam.copy(fullMarks = fullMarks, passMarks = passMarks, date = dateStr, topicOrChapter = topic)
                ctx.database.examDao().updateExam(exam)
            }

            val existingMarks = ctx.database.examDao().getMarksForExamOnce(exam.id)
            val indices = SheetsSyncSupport.findStudentColumnIndices(headers)
            val markIdx = headers.indexOfFirst { it.equals("Marks Obtained", ignoreCase = true) }
            val absentIdx = headers.indexOfFirst { it.equals("Absent", ignoreCase = true) }

            for (i in 2 until rows.size) {
                val row = rows[i]
                if (row.isEmpty()) continue
                val student = SheetsSyncSupport.matchStudent(row, indices, students) ?: continue

                val isAbsent = if (absentIdx >= 0) row.getOrNull(absentIdx)?.trim()?.equals("yes", ignoreCase = true) == true else false
                val marksVal = if (markIdx >= 0) row.getOrNull(markIdx)?.trim()?.toDoubleOrNull() else null

                val markEntity = existingMarks.find { it.studentId == student.id }
                if (markEntity != null) {
                    if (markEntity.marksObtained != marksVal || markEntity.isAbsent != isAbsent) {
                        ctx.database.examDao().updateMark(markEntity.copy(marksObtained = marksVal, isAbsent = isAbsent))
                    }
                } else {
                    ctx.database.examDao().insertMark(
                        ExamMarkEntity(
                            examId = exam.id,
                            studentId = student.id,
                            marksObtained = marksVal,
                            isAbsent = isAbsent
                        )
                    )
                }
            }
        }
    }

    suspend fun uploadExams(
        ctx: SheetsSyncContext,
        exams: List<ExamEntity>,
        students: List<StudentEntity>
    ) {
        for (exam in exams) {
            val sheetTitle = SheetsSyncSupport.examSheetTitle(exam)
            val examMarks = ctx.database.examDao().getMarksForExamOnce(exam.id)
            val examRows = mutableListOf<List<String>>()

            examRows.add(
                listOf(
                    "Date: ${exam.date}",
                    "Full Marks: ${exam.fullMarks.toInt()}",
                    "Pass Marks: ${exam.passMarks.toInt()}",
                    "Topic: ${exam.topicOrChapter}"
                )
            )
            examRows.add(listOf("Student Name", "Student ID", "Marks Obtained", "Absent"))

            for (student in students) {
                val markEntry = examMarks.find { it.studentId == student.id }
                val marksStr = markEntry?.marksObtained?.toString().orEmpty()
                val absentStr = if (markEntry?.isAbsent == true) "YES" else "NO"
                examRows.add(listOf(student.name, student.studentNumber, marksStr, absentStr))
            }

            try {
                SheetsSyncSupport.writeSheetRows(ctx, "'$sheetTitle'!A1", examRows)
            } catch (e: Exception) {
                SafeLogger.e(ctx.tag, "Failed to push exam '$sheetTitle'", e)
            }
        }
    }

    private fun parseBooleanCell(row: List<String>, colIdx: Int): Boolean {
        if (colIdx < 0) return false
        val value = row.getOrNull(colIdx)?.trim().orEmpty()
        return value.equals("true", ignoreCase = true) || value.equals("yes", ignoreCase = true)
    }
}

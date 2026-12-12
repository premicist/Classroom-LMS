package com.aistudio.classroomlms.data.repository.sync

import com.aistudio.classroomlms.data.entity.AssignmentEntity
import com.aistudio.classroomlms.data.entity.AttendanceRecordEntity
import com.aistudio.classroomlms.data.entity.AttendanceStatus
import com.aistudio.classroomlms.data.entity.HomeworkRecordEntity
import com.aistudio.classroomlms.data.entity.HomeworkStatus
import com.aistudio.classroomlms.data.entity.StudentEntity
import com.aistudio.classroomlms.data.entity.SubmissionEntity
import com.aistudio.classroomlms.data.entity.SubmissionStatus
import java.util.Locale

internal object AcademicSheetsSync {

    suspend fun downloadAttendance(
        ctx: SheetsSyncContext,
        classroomId: Long,
        students: List<StudentEntity>
    ) {
        val rows = SheetsSyncSupport.readSheetRowsOrNull(ctx, "Attendance!A:Z", "Attendance") ?: return
        if (rows.size < 2) return

        val headers = rows[0]
        val indices = SheetsSyncSupport.findStudentColumnIndices(headers)
        val dateIndices = headers.indices
            .filter { it != indices.studentIdIdx && it != indices.nameIdx && headers[it].trim().isNotBlank() }
            .map { it to headers[it].trim() }

        val existingRecords = ctx.database.attendanceDao().getAttendanceForClassroomOnce(classroomId)

        for (i in 1 until rows.size) {
            val row = rows[i]
            if (row.isEmpty()) continue
            val student = SheetsSyncSupport.matchStudent(row, indices, students) ?: continue

            for ((colIdx, dateStr) in dateIndices) {
                val cellVal = row.getOrNull(colIdx)?.trim().orEmpty()
                if (cellVal.isBlank()) continue

                val status = parseAttendanceStatus(cellVal)
                val existing = existingRecords.find { it.studentId == student.id && it.date == dateStr }
                if (existing != null) {
                    if (existing.status != status) {
                        ctx.database.attendanceDao().updateAttendanceRecord(existing.copy(status = status))
                    }
                } else {
                    ctx.database.attendanceDao().insertAttendanceRecord(
                        AttendanceRecordEntity(
                            classroomId = classroomId,
                            studentId = student.id,
                            date = dateStr,
                            status = status
                        )
                    )
                }
            }
        }
    }

    suspend fun uploadAttendance(
        ctx: SheetsSyncContext,
        classroomId: Long,
        students: List<StudentEntity>
    ) {
        val attendanceRecords = ctx.database.attendanceDao().getAttendanceForClassroomOnce(classroomId)
        val distinctDates = attendanceRecords.map { it.date }.distinct().sorted()

        val rows = mutableListOf<List<String>>()
        rows.add(listOf("Student Name", "Student ID") + distinctDates)

        for (student in students) {
            val studentAtt = attendanceRecords.filter { it.studentId == student.id }
            val row = mutableListOf(student.name, student.studentNumber)
            for (date in distinctDates) {
                row.add(studentAtt.find { it.date == date }?.status?.displayName.orEmpty())
            }
            rows.add(row)
        }

        SheetsSyncSupport.writeSheetRows(ctx, "Attendance!A1", rows)
    }

    suspend fun downloadHomework(
        ctx: SheetsSyncContext,
        classroomId: Long,
        students: List<StudentEntity>
    ) {
        val rows = SheetsSyncSupport.readSheetRowsOrNull(ctx, "Homework!A:Z", "Homework") ?: return
        if (rows.size < 2) return

        val headers = rows[0]
        val indices = SheetsSyncSupport.findStudentColumnIndices(headers)
        val todayStr = SheetsSyncSupport.todayIsoDate()

        val taskIndices = headers.indices
            .filter { it != indices.studentIdIdx && it != indices.nameIdx && headers[it].trim().isNotBlank() }
            .map { j ->
                val header = headers[j].trim()
                val parts = header.split(" - ", limit = 2)
                val hasDatePrefix = parts.size == 2 && parts[0].matches(Regex("\\d{4}-\\d{2}-\\d{2}"))
                val dateStr = if (hasDatePrefix) parts[0] else todayStr
                val topicStr = if (hasDatePrefix) parts[1] else header
                Triple(j, dateStr, topicStr)
            }

        val existingRecords = ctx.database.homeworkRecordDao().getAllHomeworkRecordsForClassroomOnce(classroomId)

        for (i in 1 until rows.size) {
            val row = rows[i]
            if (row.isEmpty()) continue
            val student = SheetsSyncSupport.matchStudent(row, indices, students) ?: continue

            for ((colIdx, dateStr, topicStr) in taskIndices) {
                val cellVal = row.getOrNull(colIdx)?.trim().orEmpty()
                if (cellVal.isBlank()) continue

                val status = parseHomeworkStatus(cellVal)
                val existing = existingRecords.find {
                    it.studentId == student.id && it.date == dateStr && it.topic.equals(topicStr, ignoreCase = true)
                }
                if (existing != null) {
                    if (existing.status != status) {
                        ctx.database.homeworkRecordDao().updateHomeworkRecord(existing.copy(status = status))
                    }
                } else {
                    ctx.database.homeworkRecordDao().insertHomeworkRecord(
                        HomeworkRecordEntity(
                            classroomId = classroomId,
                            studentId = student.id,
                            date = dateStr,
                            topic = topicStr,
                            status = status
                        )
                    )
                }
            }
        }
    }

    suspend fun uploadHomework(
        ctx: SheetsSyncContext,
        classroomId: Long,
        students: List<StudentEntity>
    ) {
        val homeworkRecords = ctx.database.homeworkRecordDao().getAllHomeworkRecordsForClassroomOnce(classroomId)
        val distinctTasks = homeworkRecords.map { "${it.date} - ${it.topic}" }.distinct().sorted()

        val rows = mutableListOf<List<String>>()
        rows.add(listOf("Student Name", "Student ID") + distinctTasks)

        for (student in students) {
            val studentHw = homeworkRecords.filter { it.studentId == student.id }
            val row = mutableListOf(student.name, student.studentNumber)
            for (task in distinctTasks) {
                val parts = task.split(" - ", limit = 2)
                val date = parts.getOrNull(0).orEmpty()
                val topic = parts.getOrNull(1).orEmpty()
                val record = studentHw.find { it.date == date && it.topic.equals(topic, ignoreCase = true) }
                row.add(record?.status?.displayName.orEmpty())
            }
            rows.add(row)
        }

        SheetsSyncSupport.writeSheetRows(ctx, "Homework!A1", rows)
    }

    suspend fun downloadGrades(
        ctx: SheetsSyncContext,
        classroomId: Long,
        students: List<StudentEntity>
    ) {
        val rows = SheetsSyncSupport.readSheetRowsOrNull(ctx, "Grades!A:Z", "Grades") ?: return
        if (rows.size < 2) return

        val headers = rows[0]
        val indices = SheetsSyncSupport.findStudentColumnIndices(headers)
        val todayStr = SheetsSyncSupport.todayIsoDate()

        val existingAssignments = ctx.database.assignmentDao().getAssignmentsByClassroomOnce(classroomId).toMutableList()
        val assignmentColMap = mutableListOf<Pair<Int, AssignmentEntity>>()

        for (j in headers.indices) {
            if (j != indices.studentIdIdx && j != indices.nameIdx) {
                val header = headers[j].trim()
                if (header.isBlank()) continue

                val title = header.substringBefore("(").trim()
                val maxPts = if (header.contains("(") && header.contains("pts")) {
                    header.substringAfter("(").substringBefore("pts").trim().toDoubleOrNull() ?: 100.0
                } else 100.0

                var assignment = existingAssignments.find { it.title.equals(title, ignoreCase = true) }
                if (assignment == null) {
                    val newAssign = AssignmentEntity(
                        classroomId = classroomId,
                        title = title,
                        maxPoints = maxPts,
                        dueDate = todayStr,
                        isGraded = true
                    )
                    val newId = ctx.database.assignmentDao().insertAssignment(newAssign)
                    assignment = newAssign.copy(id = newId)
                    existingAssignments.add(assignment)
                }
                assignmentColMap.add(j to assignment)
            }
        }

        val existingSubmissions = ctx.database.submissionDao().getSubmissionsByClassroomOnce(classroomId)

        for (i in 1 until rows.size) {
            val row = rows[i]
            if (row.isEmpty()) continue
            val student = SheetsSyncSupport.matchStudent(row, indices, students) ?: continue

            for ((colIdx, assignment) in assignmentColMap) {
                val cellVal = row.getOrNull(colIdx)?.trim().orEmpty()
                if (cellVal.isBlank()) continue

                val scoreDouble = cellVal.toDoubleOrNull()
                val status = when {
                    scoreDouble != null -> SubmissionStatus.GRADED
                    cellVal.equals("MISSING", ignoreCase = true) || cellVal.equals("M", ignoreCase = true) -> SubmissionStatus.MISSING
                    cellVal.equals("LATE", ignoreCase = true) -> SubmissionStatus.LATE
                    cellVal.equals("SUBMITTED", ignoreCase = true) -> SubmissionStatus.SUBMITTED
                    else -> SubmissionStatus.GRADED
                }

                val existing = existingSubmissions.find { it.assignmentId == assignment.id && it.studentId == student.id }
                if (existing != null) {
                    ctx.database.submissionDao().updateSubmission(
                        existing.copy(score = scoreDouble ?: existing.score, status = status)
                    )
                } else {
                    ctx.database.submissionDao().insertSubmission(
                        SubmissionEntity(
                            assignmentId = assignment.id,
                            studentId = student.id,
                            classroomId = classroomId,
                            status = status,
                            score = scoreDouble
                        )
                    )
                }
            }
        }
    }

    suspend fun uploadGrades(
        ctx: SheetsSyncContext,
        classroomId: Long,
        students: List<StudentEntity>
    ) {
        val assignments = ctx.database.assignmentDao().getAssignmentsByClassroomOnce(classroomId)
        val submissions = ctx.database.submissionDao().getSubmissionsByClassroomOnce(classroomId)

        val rows = mutableListOf<List<String>>()
        rows.add(listOf("Student Name", "Student ID") + assignments.map { "${it.title} (${it.maxPoints} pts)" })

        for (student in students) {
            val studentSubs = submissions.filter { it.studentId == student.id }
            val row = mutableListOf(student.name, student.studentNumber)
            for (assignment in assignments) {
                val sub = studentSubs.find { it.assignmentId == assignment.id }
                val value = when {
                    sub?.status == SubmissionStatus.GRADED && sub.score != null -> sub.score.toString()
                    sub?.status == SubmissionStatus.MISSING -> "MISSING"
                    sub?.status?.name == "EXCUSED" -> "EXCUSED"
                    else -> ""
                }
                row.add(value)
            }
            rows.add(row)
        }

        SheetsSyncSupport.writeSheetRows(ctx, "Grades!A1", rows)
    }

    private fun parseAttendanceStatus(value: String): AttendanceStatus {
        return when (value.uppercase(Locale.US)) {
            "P", "PRESENT", "1" -> AttendanceStatus.PRESENT
            "A", "ABSENT", "0" -> AttendanceStatus.ABSENT
            "T", "TARDY", "L", "LATE" -> AttendanceStatus.LATE
            "E", "EXCUSED" -> AttendanceStatus.EXCUSED
            else -> AttendanceStatus.PRESENT
        }
    }

    private fun parseHomeworkStatus(value: String): HomeworkStatus {
        return when (value.uppercase(Locale.US)) {
            "DONE", "D", "1", "1.0", "P", "PRESENT" -> HomeworkStatus.DONE
            "PARTIAL", "PART", "0.5", "HALF" -> HomeworkStatus.PARTIAL
            "MISSING", "M", "0", "0.0", "ABSENT" -> HomeworkStatus.MISSING
            "EXCUSED", "E", "EX" -> HomeworkStatus.EXCUSED
            else -> HomeworkStatus.DONE
        }
    }
}

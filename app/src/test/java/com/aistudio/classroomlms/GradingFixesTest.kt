package com.aistudio.classroomlms

import com.aistudio.classroomlms.data.entity.AssignmentEntity
import com.aistudio.classroomlms.data.entity.AssignmentType
import com.aistudio.classroomlms.data.entity.StudentEntity
import com.aistudio.classroomlms.data.entity.SubmissionEntity
import com.aistudio.classroomlms.data.entity.SubmissionStatus
import com.aistudio.classroomlms.util.ClassroomAnalyticsEngine
import org.junit.Assert.assertEquals
import org.junit.Test

class GradingFixesTest {

    @Test
    fun computeStudentGrades_countsSubmittedAndLateWithScores() {
        val student = StudentEntity(id = 1L, classroomId = 1L, name = "Aarav", studentNumber = "01", email = "")
        val a1 = AssignmentEntity(id = 10L, classroomId = 1L, title = "HW1", type = AssignmentType.HOMEWORK, maxPoints = 20.0, dueDate = "2026-10-01")
        val a2 = AssignmentEntity(id = 11L, classroomId = 1L, title = "HW2", type = AssignmentType.HOMEWORK, maxPoints = 20.0, dueDate = "2026-10-02")
        val a3 = AssignmentEntity(id = 12L, classroomId = 1L, title = "HW3", type = AssignmentType.HOMEWORK, maxPoints = 20.0, dueDate = "2026-10-03")

        val submissions = listOf(
            SubmissionEntity(id = 1L, classroomId = 1L, assignmentId = 10L, studentId = 1L, status = SubmissionStatus.SUBMITTED, score = 18.0),
            SubmissionEntity(id = 2L, classroomId = 1L, assignmentId = 11L, studentId = 1L, status = SubmissionStatus.LATE, score = 12.0),
            SubmissionEntity(id = 3L, classroomId = 1L, assignmentId = 12L, studentId = 1L, status = SubmissionStatus.SUBMITTED, score = null)
        )

        val result = ClassroomAnalyticsEngine.computeStudentGrades(
            students = listOf(student),
            assignments = listOf(a1, a2, a3),
            submissions = submissions,
            homeworks = emptyList(),
            attendance = emptyList()
        ).single()

        assertEquals(2, result.gradedCount)
        assertEquals(1, result.pendingCount)
        assertEquals(30.0, result.earnedPoints, 0.001)
        assertEquals(40.0, result.possiblePoints, 0.001)
        assertEquals(75.0, result.percentage, 0.001)
        assertEquals(true, result.isGraded)
    }

    @Test
    fun computeStudentGrades_ungradedStudentReturnsNotGradedInsteadOf100Percent() {
        val student = StudentEntity(id = 2L, classroomId = 1L, name = "Sita", studentNumber = "02", email = "")
        val result = ClassroomAnalyticsEngine.computeStudentGrades(
            students = listOf(student),
            assignments = emptyList(),
            submissions = emptyList(),
            homeworks = emptyList(),
            attendance = emptyList()
        ).single()

        assertEquals(false, result.isGraded)
        assertEquals(0.0, result.percentage, 0.001)
        assertEquals("N/A", result.letterGrade)
        assertEquals(0.0, result.gpa, 0.001)
    }
}

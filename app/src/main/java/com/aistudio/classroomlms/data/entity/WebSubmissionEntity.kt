package com.aistudio.classroomlms.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Raw web-portal submission (`PRACTICE` or `SCHEDULED` test) synced via `WebExamSyncRepository`.
 * Stored unlinked from local foreign keys and matched by `studentName`, `rollNo`, and `section`.
 * Distinct from [HomeworkRecordEntity] (daily topic completion) and [SubmissionEntity]
 * (per-assignment numeric grading).
 */
@Entity(
    tableName = "web_submissions",
    indices = [
        Index(value = ["sourceType"]),
        Index(value = ["submittedAt"])
    ]
)
data class WebSubmissionEntity(
    @PrimaryKey
    val id: String,
    val sourceType: String, // "PRACTICE" or "SCHEDULED"
    val setOrTestId: String,
    val rowNumber: Int,
    val studentName: String,
    val studentClass: String,
    val section: String,
    val rollNo: String,
    val numericalScore: Double?,
    val numericalTotal: Double?,
    val answersJson: String,
    val teacherGrade: String = "",
    val teacherRemarks: String = "",
    val submittedAt: String = "",
    val syncedAt: Long = System.currentTimeMillis()
)

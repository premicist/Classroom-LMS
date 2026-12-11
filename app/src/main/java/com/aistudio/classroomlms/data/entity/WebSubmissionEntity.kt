package com.aistudio.classroomlms.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "web_submissions")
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

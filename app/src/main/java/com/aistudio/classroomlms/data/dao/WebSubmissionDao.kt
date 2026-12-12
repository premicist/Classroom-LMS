package com.aistudio.classroomlms.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.aistudio.classroomlms.data.entity.WebSubmissionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WebSubmissionDao {
    @Query("SELECT * FROM web_submissions ORDER BY submittedAt DESC")
    fun getAllSubmissions(): Flow<List<WebSubmissionEntity>>

    @Query("SELECT * FROM web_submissions ORDER BY submittedAt DESC")
    fun getAllSubmissionsOnce(): List<WebSubmissionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<WebSubmissionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertSubmissionsSync(items: List<WebSubmissionEntity>)

    @Query("UPDATE web_submissions SET teacherGrade = :grade, teacherRemarks = :remarks WHERE id = :id")
    suspend fun updateGrade(id: String, grade: String, remarks: String)

    @Query("DELETE FROM web_submissions WHERE sourceType = :sourceType")
    suspend fun deleteBySourceType(sourceType: String)

    @Transaction
    suspend fun replaceBySourceType(sourceType: String, items: List<WebSubmissionEntity>) {
        deleteBySourceType(sourceType)
        if (items.isNotEmpty()) {
            upsertAll(items)
        }
    }
}

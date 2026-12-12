package com.aistudio.classroomlms.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.aistudio.classroomlms.data.entity.StudentFaceEmbeddingEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StudentFaceEmbeddingDao {

    @Query(
        """
        SELECT e.* FROM student_face_embeddings e
        INNER JOIN students s ON s.id = e.studentId
        WHERE s.classroomId = :classroomId
        """
    )
    fun getEmbeddingsForClassroom(classroomId: Long): Flow<List<StudentFaceEmbeddingEntity>>

    @Query(
        """
        SELECT e.* FROM student_face_embeddings e
        INNER JOIN students s ON s.id = e.studentId
        WHERE s.classroomId = :classroomId
        """
    )
    suspend fun getEmbeddingsForClassroomOnce(classroomId: Long): List<StudentFaceEmbeddingEntity>

    @Query("SELECT * FROM student_face_embeddings WHERE studentId = :studentId LIMIT 1")
    suspend fun getEmbeddingForStudent(studentId: Long): StudentFaceEmbeddingEntity?

    @Query("SELECT * FROM student_face_embeddings")
    fun getAllEmbeddingsSync(): List<StudentFaceEmbeddingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertEmbeddingsSync(items: List<StudentFaceEmbeddingEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: StudentFaceEmbeddingEntity)

    @Query("DELETE FROM student_face_embeddings WHERE studentId = :studentId")
    suspend fun deleteForStudent(studentId: Long)

    @Query("DELETE FROM student_face_embeddings")
    suspend fun deleteAll()
}

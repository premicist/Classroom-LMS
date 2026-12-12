package com.aistudio.classroomlms.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Encrypted on-device face embedding vector for a [StudentEntity], stored exclusively
 * inside the local SQLCipher Room database (never exported or synced to external sheets).
 *
 * Cascading delete ensures biometric templates are removed automatically when a student is deleted.
 */
@Entity(
    tableName = "student_face_embeddings",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["studentId"], unique = true)
    ]
)
data class StudentFaceEmbeddingEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val studentId: Long,
    val embedding: ByteArray,
    val sourceType: String = SOURCE_PORTRAIT,
    val sourceHash: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is StudentFaceEmbeddingEntity) return false
        return id == other.id &&
            studentId == other.studentId &&
            embedding.contentEquals(other.embedding) &&
            sourceType == other.sourceType &&
            sourceHash == other.sourceHash &&
            createdAt == other.createdAt
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + studentId.hashCode()
        result = 31 * result + embedding.contentHashCode()
        result = 31 * result + sourceType.hashCode()
        result = 31 * result + sourceHash.hashCode()
        result = 31 * result + createdAt.hashCode()
        return result
    }

    companion object {
        const val SOURCE_PORTRAIT = "PORTRAIT"
        const val SOURCE_CAMERA = "CAMERA"
    }
}

package com.aistudio.classroomlms.data.face

import com.aistudio.classroomlms.data.dao.StudentFaceEmbeddingDao
import com.aistudio.classroomlms.data.entity.StudentEntity
import com.aistudio.classroomlms.data.entity.StudentFaceEmbeddingEntity
import com.aistudio.classroomlms.domain.face.FaceEmbeddingMath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class FaceEnrollmentReport(
    val enrolledNow: Int = 0,
    val alreadyUpToDate: Int = 0,
    val missingPortraitCount: Int = 0,
    val failedNames: List<String> = emptyList()
)

@Singleton
class FaceEnrollmentRepository @Inject constructor(
    private val embeddingDao: StudentFaceEmbeddingDao,
    private val embeddingEngine: FaceEmbeddingEngine
) {
    suspend fun enrollFromPortraits(
        classroomId: Long,
        students: List<StudentEntity>,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }
    ): FaceEnrollmentReport = withContext(Dispatchers.IO) {
        val existingByStudent = embeddingDao
            .getEmbeddingsForClassroomOnce(classroomId)
            .associateBy { it.studentId }

        var enrolledNow = 0
        var alreadyUpToDate = 0
        var missingPortraitCount = 0
        val failedNames = mutableListOf<String>()
        val total = students.size

        students.forEachIndexed { index, student ->
            val path = student.photoPath
            if (path.isNullOrBlank()) {
                missingPortraitCount++
                onProgress(index + 1, total)
                return@forEachIndexed
            }

            val file = File(path)
            if (!file.exists()) {
                failedNames.add(student.name)
                onProgress(index + 1, total)
                return@forEachIndexed
            }

            val hash = "${file.absolutePath}:${file.length()}:${file.lastModified()}"
            val existing = existingByStudent[student.id]
            if (existing != null && existing.sourceHash == hash) {
                alreadyUpToDate++
                onProgress(index + 1, total)
                return@forEachIndexed
            }

            val vector = embeddingEngine.embedPortrait(path)
            if (vector != null) {
                embeddingDao.upsert(
                    StudentFaceEmbeddingEntity(
                        id = existing?.id ?: 0L,
                        studentId = student.id,
                        embedding = FaceEmbeddingMath.floatArrayToByteArray(vector),
                        sourceType = StudentFaceEmbeddingEntity.SOURCE_PORTRAIT,
                        sourceHash = hash
                    )
                )
                enrolledNow++
            } else {
                failedNames.add(student.name)
            }
            onProgress(index + 1, total)
        }

        FaceEnrollmentReport(
            enrolledNow = enrolledNow,
            alreadyUpToDate = alreadyUpToDate,
            missingPortraitCount = missingPortraitCount,
            failedNames = failedNames
        )
    }
}

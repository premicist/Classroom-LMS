package com.aistudio.classroomlms.domain.face

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

data class FaceCandidate(
    val studentId: Long,
    val name: String,
    val embedding: FloatArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is FaceCandidate) return false
        return studentId == other.studentId && name == other.name && embedding.contentEquals(other.embedding)
    }

    override fun hashCode(): Int {
        var result = studentId.hashCode()
        result = 31 * result + name.hashCode()
        result = 31 * result + embedding.contentHashCode()
        return result
    }
}

sealed class FaceMatchResult {
    data class Matched(
        val studentId: Long,
        val name: String,
        val similarity: Float
    ) : FaceMatchResult()

    data class Unknown(val bestSimilarity: Float) : FaceMatchResult()
}

object FaceEmbeddingMath {

    fun floatArrayToByteArray(values: FloatArray): ByteArray {
        val buffer = ByteBuffer.allocate(values.size * 4).order(ByteOrder.LITTLE_ENDIAN)
        for (v in values) buffer.putFloat(v)
        return buffer.array()
    }

    fun byteArrayToFloatArray(bytes: ByteArray): FloatArray {
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val count = bytes.size / 4
        val out = FloatArray(count)
        for (i in 0 until count) out[i] = buffer.getFloat()
        return out
    }

    fun l2Normalize(vector: FloatArray): FloatArray {
        var sumSq = 0.0
        for (v in vector) sumSq += v * v
        val norm = sqrt(sumSq).toFloat()
        if (norm < 1e-12f) return vector.copyOf()
        return FloatArray(vector.size) { i -> vector[i] / norm }
    }

    fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        if (a.size != b.size || a.isEmpty()) return 0f
        var dot = 0f
        var normA = 0f
        var normB = 0f
        for (i in a.indices) {
            dot += a[i] * b[i]
            normA += a[i] * a[i]
            normB += b[i] * b[i]
        }
        val denom = sqrt(normA) * sqrt(normB)
        return if (denom < 1e-12f) 0f else dot / denom
    }
}

class FaceMatcher(
    val threshold: Float = DEFAULT_THRESHOLD
) {
    fun match(query: FloatArray, candidates: List<FaceCandidate>): FaceMatchResult {
        if (candidates.isEmpty() || query.isEmpty()) {
            return FaceMatchResult.Unknown(0f)
        }
        val normalizedQuery = FaceEmbeddingMath.l2Normalize(query)
        var bestCandidate: FaceCandidate? = null
        var bestScore = -1f

        for (candidate in candidates) {
            val score = FaceEmbeddingMath.cosineSimilarity(normalizedQuery, candidate.embedding)
            if (score > bestScore) {
                bestScore = score
                bestCandidate = candidate
            }
        }

        return if (bestCandidate != null && bestScore >= threshold) {
            FaceMatchResult.Matched(
                studentId = bestCandidate.studentId,
                name = bestCandidate.name,
                similarity = bestScore
            )
        } else {
            FaceMatchResult.Unknown(bestScore.coerceAtLeast(0f))
        }
    }

    companion object {
        const val DEFAULT_THRESHOLD = 0.72f
    }
}

/**
 * Requires [requiredConsecutiveFrames] matches within [windowMs] before confirming
 * a student, preventing single-frame false positives from auto-marking attendance.
 */
class FaceConfirmationTracker(
    private val requiredConsecutiveFrames: Int = 3,
    private val windowMs: Long = 2_000L
) {
    private data class Streak(val count: Int, val lastSeenMs: Long)

    private val streaks = mutableMapOf<Long, Streak>()

    fun recordHit(studentId: Long, nowMs: Long = System.currentTimeMillis()): Boolean {
        val previous = streaks[studentId]
        val nextCount = if (previous != null && (nowMs - previous.lastSeenMs) <= windowMs) {
            previous.count + 1
        } else {
            1
        }
        if (nextCount >= requiredConsecutiveFrames) {
            streaks.remove(studentId)
            return true
        }
        streaks[studentId] = Streak(nextCount, nowMs)
        return false
    }

    fun pruneStale(nowMs: Long = System.currentTimeMillis()) {
        streaks.entries.removeAll { (_, streak) -> (nowMs - streak.lastSeenMs) > windowMs }
    }

    fun reset() {
        streaks.clear()
    }
}

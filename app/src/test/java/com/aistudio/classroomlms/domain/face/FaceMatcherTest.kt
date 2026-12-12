package com.aistudio.classroomlms.domain.face

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FaceMatcherTest {

    @Test
    fun `byte array round-trip preserves float embeddings`() {
        val original = floatArrayOf(0.12f, -0.85f, 0.0f, 1.25f, -0.003f)
        val bytes = FaceEmbeddingMath.floatArrayToByteArray(original)
        val decoded = FaceEmbeddingMath.byteArrayToFloatArray(bytes)
        assertArrayEquals(original, decoded, 1e-6f)
    }

    @Test
    fun `cosine similarity returns 1 for identical vectors and 0 for orthogonal`() {
        val a = floatArrayOf(1f, 0f, 0f)
        val b = floatArrayOf(0f, 1f, 0f)
        assertEquals(1f, FaceEmbeddingMath.cosineSimilarity(a, a), 1e-5f)
        assertEquals(0f, FaceEmbeddingMath.cosineSimilarity(a, b), 1e-5f)
    }

    @Test
    fun `matcher returns matched student above threshold and unknown below`() {
        val aliceVec = FaceEmbeddingMath.l2Normalize(floatArrayOf(1f, 0.1f, 0f))
        val bobVec = FaceEmbeddingMath.l2Normalize(floatArrayOf(0f, 1f, 0.1f))
        val candidates = listOf(
            FaceCandidate(studentId = 1L, name = "Alice", embedding = aliceVec),
            FaceCandidate(studentId = 2L, name = "Bob", embedding = bobVec)
        )
        val matcher = FaceMatcher(threshold = 0.72f)

        val closeQuery = floatArrayOf(0.95f, 0.2f, 0f)
        val matched = matcher.match(closeQuery, candidates)
        assertTrue(matched is FaceMatchResult.Matched)
        assertEquals(1L, (matched as FaceMatchResult.Matched).studentId)

        val strangerQuery = floatArrayOf(0f, 0f, 1f)
        val unknown = matcher.match(strangerQuery, candidates)
        assertTrue(unknown is FaceMatchResult.Unknown)
    }

    @Test
    fun `confirmation tracker requires consecutive hits within window`() {
        val tracker = FaceConfirmationTracker(requiredConsecutiveFrames = 3, windowMs = 2_000L)
        assertFalse(tracker.recordHit(studentId = 10L, nowMs = 1_000L))
        assertFalse(tracker.recordHit(studentId = 10L, nowMs = 1_500L))
        assertTrue(tracker.recordHit(studentId = 10L, nowMs = 2_000L))

        // Counter resets after confirmation
        assertFalse(tracker.recordHit(studentId = 10L, nowMs = 2_500L))
        // Stale gap resets streak back to 1
        assertFalse(tracker.recordHit(studentId = 10L, nowMs = 6_000L))
        assertFalse(tracker.recordHit(studentId = 10L, nowMs = 6_500L))
        assertTrue(tracker.recordHit(studentId = 10L, nowMs = 7_000L))
    }
}

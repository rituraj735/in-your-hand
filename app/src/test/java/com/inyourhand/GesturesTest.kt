package com.inyourhand

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GesturesTest {
    @Test fun tracksReversalsFromActualPeaksInShortSampledScrubs() {
        val short = listOf(0f, 12f, 16f, 23f, 10f, 3f, 12f, 16f, 23f, 10f, 3f)
        assertTrue(isScrub(short.mapIndexed { i, x -> InkPoint(x, 0f, i * 25L) }, 16f))
        assertTrue(isScrub(short.mapIndexed { i, x -> InkPoint(x, x, i * 25L) }, 16f))
        assertTrue(isScrub(short.mapIndexed { i, y -> InkPoint(0f, y, i * 25L) }, 16f))
    }

    @Test fun leavesAdvancingZigzagsAndSmallJitterForHandwriting() {
        val w = (0..4).map { i -> InkPoint(i * 15f, (i % 2) * 28f, i * 90L) }
        val jitter = (0..8).map { i -> InkPoint((i % 2) * 6f, 0f, i * 25L) }
        assertFalse(isScrub(w, 16f))
        assertFalse(isScrub(jitter, 16f))
    }

    @Test fun compactRetracingGestureNeedsOnlyTwoReversals() {
        val compact = listOf(0f, 11f, 0f, 11f).mapIndexed { i, x -> InkPoint(x, x, i * 120L) }
        assertTrue(isScrub(compact, 12f))
        val z = listOf(0f to 0f, 24f to 0f, 0f to 20f, 24f to 20f)
            .mapIndexed { i, (x, y) -> InkPoint(x, y, i * 120L) }
        assertFalse(isScrub(z, 12f))
    }

    @Test fun detectsFastAlternatingScrub() {
        val points = listOf(0f, 60f, 0f, 60f, 0f).mapIndexed { i, x -> InkPoint(x, 0f, i * 100L) }
        assertTrue(isScrub(points, 20f))
        assertFalse(isScrub(points.map { it.copy(time = it.time * 10) }, 20f))
    }

    @Test fun choosesTheFirstValidLetterCandidate() {
        org.junit.Assert.assertEquals(listOf("o", "c"), letterCandidates(listOf("0", " O ", "c", "o")))
        org.junit.Assert.assertTrue(letterCandidates(listOf("0", "ab", "")).isEmpty())
    }

    @Test fun straightLineIsNotScrub() {
        assertFalse(isScrub(listOf(InkPoint(0f, 0f, 0), InkPoint(100f, 0f, 100)), 20f))
    }
}

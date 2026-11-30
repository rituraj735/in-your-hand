package com.inyourhand

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GesturesTest {
    @Test fun detectsFastAlternatingScrub() {
        val points = listOf(0f, 60f, 0f, 60f, 0f).mapIndexed { i, x -> InkPoint(x, 0f, i * 100L) }
        assertTrue(isScrub(points, 20f))
        assertFalse(isScrub(points.map { it.copy(time = it.time * 10) }, 20f))
    }

    @Test fun choosesTheFirstValidLetterCandidate() {
        org.junit.Assert.assertEquals("o", firstLetter(listOf("0", " O ", "c")))
        org.junit.Assert.assertNull(firstLetter(listOf("0", "ab", "")))
    }

    @Test fun straightLineIsNotScrub() {
        assertFalse(isScrub(listOf(InkPoint(0f, 0f, 0), InkPoint(100f, 0f, 100)), 20f))
    }
}

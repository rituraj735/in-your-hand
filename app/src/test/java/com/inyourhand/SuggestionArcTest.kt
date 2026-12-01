package com.inyourhand

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SuggestionArcTest {
    @Test fun segmentsRunFromTopToBottomAndMirror() {
        val right = Rect(100f, 0f, 200f, 200f)
        val left = Rect(0f, 0f, 100f, 200f)
        val points = listOf(30f to 35f, 65f to 70f, 65f to 130f, 30f to 165f)
        points.forEachIndexed { index, (dx, y) ->
            assertEquals(index, arcSegmentAt(right, true, 200f - dx, y))
            assertEquals(index, arcSegmentAt(left, false, dx, y))
        }
    }

    @Test fun emptyCenterAndOutsideAreNotSuggestions() {
        val bounds = Rect(100f, 0f, 200f, 200f)
        assertNull(arcSegmentAt(bounds, true, 190f, 100f))
        assertNull(arcSegmentAt(bounds, true, 99f, 100f))
        assertNull(arcSegmentAt(bounds, true, 210f, 100f))
    }
}

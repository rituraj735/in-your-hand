package com.inyourhand

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlacementTest {
    @Test fun firstStrokeChoosesTheNearSideAndCenterKeepsThePreviousSide() {
        assertFalse(initialAutoSide(0.20f, previousRight = true))
        assertTrue(initialAutoSide(0.80f, previousRight = false))
        assertFalse(initialAutoSide(0.50f, previousRight = false))
        assertTrue(initialAutoSide(0.50f, previousRight = true))
    }
}

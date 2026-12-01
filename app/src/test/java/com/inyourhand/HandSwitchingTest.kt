package com.inyourhand

import org.junit.Assert.*
import org.junit.Test

class HandSwitchingTest {
    private val left = GravityVector.normalized(-.4f, 0f, .92f)!!
    private val right = GravityVector.normalized(.4f, 0f, .92f)!!
    private val middle = GravityVector.normalized(0f, 0f, 1f)!!

    @Test fun calibrationRequiresDistinctStableGravitySamples() {
        assertFalse(HandCalibration(left, left).usable())
        assertTrue(HandCalibration(left, right).usable())
        assertNull(GravityVector.average(List(4) { left }))
        assertNull(GravityVector.average(listOf(left, right, left, right, left, right)))
        assertEquals(left.x, GravityVector.average(List(10) { left })!!.x, .001f)
        assertNull(GravityVector.normalized(Float.NaN, 0f, 1f))
    }

    @Test fun switchesOnlyAfterConsistentConfidentReadings() {
        val detector = HandSwitchDetector(HandCalibration(left, right))
        assertTrue(detector.update(left, 1000, true))
        assertTrue(detector.update(left, 1400, true))
        assertTrue(detector.update(left, 1800, true))
        assertFalse(detector.update(left, 2000, true))
        assertFalse(detector.update(right, 2200, false))
        assertFalse(detector.update(middle, 2400, false)) // ambiguity cancels the candidate
        assertFalse(detector.update(right, 2600, false))
        assertFalse(detector.update(right, 3000, false))
        assertFalse(detector.update(right, 3400, false))
        assertTrue(detector.update(right, 3600, false))
    }

    @Test fun distantPoseAndGapsDoNotProduceFalseSwitches() {
        val detector = HandSwitchDetector(HandCalibration(left, right))
        val upsideDown = GravityVector(0f, 0f, -1f)
        assertTrue(detector.update(left, 1000, true))
        assertTrue(detector.update(left, 2000, true)) // a long gap restarts the dwell
        assertTrue(detector.update(upsideDown, 2200, true))
        assertTrue(detector.update(upsideDown, 2400, true))
        assertTrue(detector.update(upsideDown, 2600, true))
        assertTrue(detector.update(upsideDown, 2800, true))
        assertTrue(detector.update(upsideDown, 3200, true))
    }
}

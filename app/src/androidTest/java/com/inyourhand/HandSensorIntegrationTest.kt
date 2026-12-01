package com.inyourhand

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class HandSensorIntegrationTest {
    @Test fun receivesRealGravitySamplesAndStops() {
        val samples = CountDownLatch(3)
        val monitor = GravityMonitor(InstrumentationRegistry.getInstrumentation().targetContext) { _, _ -> samples.countDown() }
        assumeTrue("The device has no gravity or accelerometer sensor", monitor.available)
        try {
            assertTrue("Sensor registration failed", monitor.start())
            assertTrue("No usable motion samples arrived", samples.await(8, TimeUnit.SECONDS))
        } finally { monitor.stop() }
    }
}

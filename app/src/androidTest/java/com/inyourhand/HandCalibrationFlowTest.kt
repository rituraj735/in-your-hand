package com.inyourhand

import android.os.Bundle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Opt-in: the host must change the emulator's acceleration in response to phase markers. */
@RunWith(AndroidJUnit4::class)
class HandCalibrationFlowTest {
    @Test fun calibrationSwitchesSidesWithSensorReadings() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        assumeTrue(InstrumentationRegistry.getArguments().getString("iyh_sensor_test") == "true")
        val context = instrumentation.targetContext
        val prefs = context.getSharedPreferences("launcher", 0)
        val keys = listOf("hand", "auto_right", "hand_calibrated", "hand_left_x", "hand_left_y", "hand_left_z", "hand_right_x", "hand_right_y", "hand_right_z")
        val before = keys.associateWith { prefs.all[it] }
        fun phase(name: String) { instrumentation.sendStatus(0, Bundle().apply { putString("iyh_phase", name) }) }
        try {
            prefs.edit().putString("hand", "auto").putBoolean("auto_right", true).remove("hand_calibrated").commit()
            val device = UiDevice.getInstance(instrumentation)
            ActivityScenario.launch(MainActivity::class.java).use {
                assertTrue(device.wait(Until.hasObject(By.text("Settings")), 15_000))
                device.findObject(By.text("Settings")).click()
                device.findObject(By.text("Calibrate automatic switching")).click()
                assertTrue(device.wait(Until.hasObject(By.text("Capture left")), 5000))
                phase("left_calibration")
                Thread.sleep(5000)
                device.findObject(By.text("Capture left")).click()
                val leftReady = device.wait(Until.hasObject(By.text("Capture right")), 12_000)
                assertTrue("Left calibration failed: ${device.findObjects(By.clazz("android.widget.TextView")).map { it.text }}", leftReady)
                phase("right_calibration")
                Thread.sleep(5000)
                device.findObject(By.text("Capture right")).click()
                assertTrue("Calibration failed", device.wait(Until.hasObject(By.text("Automatic switching calibrated. Test both hands.")), 12_000))
                assertTrue(device.hasObject(By.text("Placement: Auto (Right)")))
                phase("left_switch")
                assertTrue("Sensor should switch to left", device.wait(Until.hasObject(By.text("Placement: Auto (Left)")), 15_000))
                phase("right_switch")
                assertTrue("Sensor should switch to right", device.wait(Until.hasObject(By.text("Placement: Auto (Right)")), 15_000))
            }
        } finally {
            val editor = prefs.edit()
            before.forEach { (key, value) -> when (value) {
                null -> editor.remove(key)
                is String -> editor.putString(key, value)
                is Boolean -> editor.putBoolean(key, value)
                is Float -> editor.putFloat(key, value)
            } }
            editor.commit()
        }
    }
}

package com.inyourhand

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EmulatorControlsTest {
    @Test fun moreMenuExposesOptionalControls() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val device = UiDevice.getInstance(instrumentation)
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)!!
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        val more = device.wait(Until.findObject(By.text("Settings")), 10_000)
        assertNotNull(more)
        more.click()
        assertTrue(device.wait(Until.hasObject(By.text("Usage access")), 5000))
        assertTrue(device.hasObject(By.text("Export log")))
        assertTrue(device.hasObject(By.text("Logging off")) || device.hasObject(By.text("Logging on")))
        device.findObject(By.text("Gesture help")).click()
        assertTrue(device.wait(Until.hasObject(By.text("Replay")), 5000))
        device.findObject(By.text("Replay")).click()
        device.findObject(By.text("Done")).click()
    }
}

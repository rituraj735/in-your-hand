package com.inyourhand

import android.content.Intent
import android.graphics.Point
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
class EmulatorGestureTest {
    @Test fun acceptsInkOutsideTheFormerDrawingPanel() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val device = UiDevice.getInstance(instrumentation)
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)!!
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        assertTrue(device.wait(Until.hasObject(By.text("Draw a letter. Scribble to delete.")), 45_000))
        val width = device.displayWidth
        val height = device.displayHeight
        fun point(x: Float, y: Float) = Point((width * x).toInt(), (height * y).toInt())
        val stroke = arrayOf(point(.925f, .075f), point(.843f, .071f), point(.769f, .083f),
            point(.741f, .108f), point(.769f, .133f), point(.833f, .146f), point(.917f, .138f))
        assertTrue(device.swipe(stroke, 5))
        assertTrue("Upper screen ink should be recognized", device.wait(Until.hasObject(By.text("Added c.")), 15_000))
        device.findObject(By.text("Clear")).click()
    }

    @Test fun drawnCharacterCanBeScrubbedAndPendingInkCleared() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val device = UiDevice.getInstance(instrumentation)
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)!!
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        assertTrue("Handwriting model did not become ready", device.wait(Until.hasObject(By.text("Draw a letter. Scribble to delete.")), 45_000))
        val width = device.displayWidth
        val height = device.displayHeight
        fun point(x: Float, y: Float) = Point((width * x).toInt(), (height * y).toInt())
        val c = arrayOf(point(.56f, .31f), point(.46f, .30f), point(.37f, .33f), point(.34f, .40f),
            point(.37f, .46f), point(.46f, .49f), point(.56f, .47f))
        assertTrue(device.swipe(c, 5))
        assertTrue("The drawn character was not added", device.wait(Until.hasObject(By.text("Added c.")), 15_000))
        device.findObject(By.text("Clear")).click()
        assertTrue(device.hasObject(By.text("Draw to search")))
        device.findObject(By.text("Undo clear")).click()
        assertTrue(device.wait(Until.hasObject(By.text("c")), 5000))
        val start = point(.32f, .38f)
        val density = context.resources.displayMetrics.density
        val end = Point(start.x + (11 * density).toInt(), start.y + (10 * density).toInt())
        val scrub = arrayOf(start, end, start, end)
        assertTrue(device.swipe(scrub, 10))
        assertTrue("Scrub did not remove the character", device.wait(Until.hasObject(By.text("Last character removed.")), 5000))
        assertTrue(device.hasObject(By.text("Draw to search")))
        assertTrue(device.swipe(c, 5))
        val clear = device.findObject(By.text("Clear"))
        assertNotNull(clear)
        clear.click()
        Thread.sleep(1200)
        assertTrue("Cleared ink must not add a character later", device.hasObject(By.text("Draw to search")))
    }
}

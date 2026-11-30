package com.inyourhand

import android.graphics.Point
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ActivityRecreationTest {
    @Test fun acceptedQuerySurvivesActivityRecreation() {
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            assertTrue(device.wait(Until.hasObject(By.text("Draw a letter. Scribble to delete.")), 45_000))
            val width = device.displayWidth
            val height = device.displayHeight
            fun point(x: Float, y: Float) = Point((width * x).toInt(), (height * y).toInt())
            val stroke = arrayOf(point(.56f, .31f), point(.46f, .30f), point(.37f, .33f), point(.34f, .40f),
                point(.37f, .46f), point(.46f, .49f), point(.56f, .47f))
            assertTrue(device.swipe(stroke, 5))
            assertTrue(device.wait(Until.hasObject(By.text("Added c.")), 15_000))
            scenario.recreate()
            assertTrue("The accepted query should survive recreation", device.wait(Until.hasObject(By.text("c")), 10_000))
        }
    }
}

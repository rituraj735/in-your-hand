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
class PlacementIntegrationTest {
    @Test fun autoStaysOnFirstStrokeSideUntilSearchIsCleared() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("launcher", 0)
        val oldHand = prefs.all["hand"]
        val oldAutoRight = prefs.all["auto_right"]
        try {
            prefs.edit().putString("hand", "auto").putBoolean("auto_right", true).commit()
            val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                assertTrue(device.wait(Until.hasObject(By.text("Draw a letter. Scribble to delete.")), 45_000))
                fun p(x: Float, y: Float) = Point((device.displayWidth * x).toInt(), (device.displayHeight * y).toInt())
                fun drawC(center: Float) {
                    val stroke = arrayOf(p(center + .09f, .31f), p(center, .30f), p(center - .08f, .33f),
                        p(center - .10f, .40f), p(center - .08f, .46f), p(center, .49f), p(center + .09f, .47f))
                    assertTrue(device.swipe(stroke, 5))
                }
                drawC(.20f)
                assertTrue("The first left stroke should choose the left arc", device.wait(Until.hasObject(By.text("Placement: Auto (Left)")), 10_000))
                assertTrue(device.wait(Until.hasObject(By.text("Added c.")), 15_000))
                val leftArc = device.wait(Until.findObject(By.desc("App suggestions")), 5000)
                assertTrue(leftArc != null && leftArc.visibleBounds.centerX() < device.displayWidth / 2)
                drawC(.80f)
                assertTrue("Writing on the other side should not move the arc during the search", device.hasObject(By.text("Placement: Auto (Left)")))
                scenario.recreate()
                assertTrue("Placement should survive activity recreation", device.wait(Until.hasObject(By.text("Placement: Auto (Left)")), 10_000))
                device.findObject(By.text("Clear")).click()
                drawC(.80f)
                assertTrue("A new search should be able to choose the right arc", device.wait(Until.hasObject(By.text("Placement: Auto (Right)")), 10_000))
            }
        } finally {
            val editor = prefs.edit()
            if (oldHand == null) editor.remove("hand") else editor.putString("hand", oldHand as String)
            if (oldAutoRight == null) editor.remove("auto_right") else editor.putBoolean("auto_right", oldAutoRight as Boolean)
            editor.commit()
        }
    }
}

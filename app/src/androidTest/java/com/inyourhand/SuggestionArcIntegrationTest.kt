package com.inyourhand

import android.content.Context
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
class SuggestionArcIntegrationTest {
    @Test fun menuMirrorsAndPagesWithoutLosingAppActions() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("launcher", Context.MODE_PRIVATE)
        val oldHand = prefs.getString("hand", null)
        val oldAutoRight = prefs.all["auto_right"]
        val oldCount = prefs.all["count:com.inyourhand.test"]
        val oldLast = prefs.all["last:com.inyourhand.test"]
        try {
            prefs.edit().putString("hand", "right").putInt("count:com.inyourhand.test", 1_000_000)
                .putLong("last:com.inyourhand.test", System.currentTimeMillis()).commit()
            val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
            ActivityScenario.launch(MainActivity::class.java).use {
                val first = device.wait(Until.findObject(By.text("A Sample Launch")), 10_000)
                assertTrue("Sample should be present", first != null)
                val rightX = first.visibleBounds.centerX()
                assertTrue("Right placement should put the top option on the right", rightX > device.displayWidth / 2)
                val delete = device.findObject(By.text("Delete"))
                assertTrue("Correction controls should sit below the arc", delete != null && delete.visibleBounds.centerY() > first.visibleBounds.centerY())
                val arc = device.wait(Until.findObject(By.desc("App suggestions")), 5000)
                assertTrue("Arc bounds must be discoverable", arc != null)
                val bounds = arc.visibleBounds
                val wedge = Point(bounds.right - bounds.width() / 10, bounds.top + bounds.height() / 20)
                val outside = Point(device.displayWidth / 2, wedge.y)
                assertTrue(device.wait(Until.hasObject(By.text("Draw a letter. Scribble to delete.")), 45_000))
                assertTrue(device.swipe(arrayOf(wedge, outside, wedge, outside, wedge), 5))
                assertTrue("A stroke starting on a wedge should be handled as a scrub",
                    device.wait(Until.hasObject(By.text("Last character removed.")), 5000))
                device.click(wedge.x, wedge.y)
                assertTrue("The wedge outside its label should launch the app", device.wait(Until.hasObject(By.text("Sample app opened")), 5000))
                device.pressBack()
                assertTrue(device.wait(Until.hasObject(By.text("A Sample Launch")), 5000))
                val page = device.wait(Until.findObject(By.text("More apps (1/2)")), 10_000)
                assertTrue("Additional results should be reachable", page != null)
                page.click()
                assertTrue(device.wait(Until.hasObject(By.text("More apps (2/2)")), 5000))
                device.findObject(By.text("More apps (2/2)")).click()
                device.findObject(By.text("Placement: Right")).click()
                device.findObject(By.text("Left")).click()
                val left = device.wait(Until.findObject(By.text("A Sample Launch")), 5000)
                assertTrue("Left placement should mirror the top option", left != null && left.visibleBounds.centerX() < device.displayWidth / 2)
                assertTrue("Correction controls should follow the chosen side", device.findObject(By.text("Clear")).visibleBounds.centerX() < device.displayWidth / 2)
                left.click()
                assertTrue("Option must remain launchable after mirroring", device.wait(Until.hasObject(By.text("Sample app opened")), 5000))
                device.pressBack()
            }
        } finally {
            val editor = prefs.edit()
            if (oldHand == null) editor.remove("hand") else editor.putString("hand", oldHand)
            if (oldAutoRight == null) editor.remove("auto_right") else editor.putBoolean("auto_right", oldAutoRight as Boolean)
            if (oldCount == null) editor.remove("count:com.inyourhand.test") else editor.putInt("count:com.inyourhand.test", oldCount as Int)
            if (oldLast == null) editor.remove("last:com.inyourhand.test") else editor.putLong("last:com.inyourhand.test", oldLast as Long)
            editor.commit()
        }
    }
}

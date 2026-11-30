package com.inyourhand

import android.content.Intent
import android.graphics.Point
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EmulatorSemanticFlowTest {
    @Test fun drawingFoodFindsAndLaunchesAnUncataloguedMealsApp() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val fixture = instrumentation.context.assets.open("emulator_apps.json").bufferedReader().use {
            JSONObject(it.readText()).getJSONArray("apps").getJSONObject(1)
        }
        val packageName = fixture.getString("packageName")
        assertEquals(0.0, nameScore("food", fixture.getString("label")), 0.0)
        assertEquals(0.0, intentScore("food", packageName), 0.0)
        assumeTrue("Install the meals fixture for this integration check", context.packageManager.getLaunchIntentForPackage(packageName) != null)
        val device = UiDevice.getInstance(instrumentation)
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)!!
        context.startActivity(launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        assertTrue(device.wait(Until.hasObject(By.text("Draw a letter. Scribble to delete.")), 45_000))
        val width = device.displayWidth
        val height = device.displayHeight
        fun p(x: Float, y: Float) = Point((width * x).toInt(), (height * y).toInt())
        fun swipe(vararg points: Point) = assertTrue(device.swipe(points, 5))
        swipe(p(.537f, .304f), p(.49f, .30f), p(.444f, .32f), p(.426f, .396f), p(.426f, .508f))
        swipe(p(.352f, .392f), p(.546f, .392f))
        assertTrue("Expected f", device.wait(Until.hasObject(By.text("f")), 15_000))
        val circle = arrayOf(p(.463f, .342f), p(.37f, .35f), p(.324f, .396f), p(.343f, .45f),
            p(.426f, .479f), p(.519f, .463f), p(.565f, .413f), p(.537f, .363f), p(.463f, .342f))
        swipe(*circle)
        assertTrue("Expected fo", device.wait(Until.hasObject(By.text("fo")), 15_000))
        swipe(*circle)
        assertTrue("Expected foo", device.wait(Until.hasObject(By.text("foo")), 15_000))
        swipe(p(.463f, .371f), p(.38f, .375f), p(.333f, .408f), p(.352f, .45f),
            p(.435f, .471f), p(.519f, .454f), p(.528f, .388f))
        swipe(p(.528f, .292f), p(.528f, .471f))
        assertTrue("Expected food", device.wait(Until.hasObject(By.text("food")), 15_000))
        val suggestion = device.wait(Until.findObject(By.text(fixture.getString("label"))), 30_000)
        assertTrue("An app whose name lacks food should appear from its semantic vector", suggestion != null)
        suggestion.click()
        assertTrue(device.wait(Until.hasObject(By.text(fixture.getString("expectedScreenText"))), 5000))
        device.pressBack()
    }
}

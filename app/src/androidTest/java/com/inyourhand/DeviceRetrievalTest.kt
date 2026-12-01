package com.inyourhand

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Point
import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeviceRetrievalTest {
    @Test fun drawnFoodQueryLaunchesAnInstalledFoodApp() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val pm = context.packageManager
        @Suppress("DEPRECATION")
        val activities = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        val foodApps = activities.filter { intentScore("food", it.activityInfo.packageName) > 0.0 }
            .associate { it.loadLabel(pm).toString() to it.activityInfo.packageName }
        assumeTrue("A supported food app is needed for this device-specific check", foodApps.isNotEmpty())
        val prefs = context.getSharedPreferences("launcher", 0)
        val priorHistory = foodApps.values.associateWith { pkg ->
            prefs.all["count:$pkg"] to prefs.all["last:$pkg"]
        }
        val device = UiDevice.getInstance(instrumentation)
        try {
            val launch = pm.getLaunchIntentForPackage(context.packageName)!!
            context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
            assertTrue(device.wait(Until.hasObject(By.text("Draw a letter. Scribble to delete.")), 45_000))
            val width = device.displayWidth
            val height = device.displayHeight
            fun p(x: Float, y: Float) = Point((width * x).toInt(), (height * y).toInt())
            fun draw(vararg points: Point) = assertTrue(device.swipe(points, 5))
            draw(p(.537f, .304f), p(.49f, .30f), p(.444f, .32f), p(.426f, .396f), p(.426f, .508f))
            draw(p(.352f, .392f), p(.546f, .392f))
            assertTrue("Expected f", device.wait(Until.hasObject(By.text("f")), 15_000))
            val circle = arrayOf(p(.463f, .342f), p(.37f, .35f), p(.324f, .396f), p(.343f, .45f),
                p(.426f, .479f), p(.519f, .463f), p(.565f, .413f), p(.537f, .363f), p(.463f, .342f))
            draw(*circle)
            assertTrue("Expected fo", device.wait(Until.hasObject(By.text("fo")), 15_000))
            draw(*circle)
            assertTrue("Expected foo", device.wait(Until.hasObject(By.text("foo")), 15_000))
            draw(p(.463f, .371f), p(.38f, .375f), p(.333f, .408f), p(.352f, .45f),
                p(.435f, .471f), p(.519f, .454f), p(.528f, .388f))
            draw(p(.528f, .292f), p(.528f, .471f))
            assertTrue("Expected food", device.wait(Until.hasObject(By.text("food")), 15_000))
            val found = foodApps.entries.firstOrNull { (label, _) ->
                device.wait(Until.hasObject(By.text(label)), 5_000)
            }
            assertTrue("A supported food app should appear in the top suggestions", found != null)
            device.findObject(By.text(found!!.key)).click()
            assertTrue("The selected food app should open", device.wait(Until.hasObject(By.pkg(found.value).depth(0)), 15_000))
            device.pressBack()
        } finally {
            val editor = prefs.edit()
            priorHistory.forEach { (pkg, history) ->
                if (history.first == null) editor.remove("count:$pkg") else editor.putInt("count:$pkg", history.first as Int)
                if (history.second == null) editor.remove("last:$pkg") else editor.putLong("last:$pkg", history.second as Long)
            }
            editor.commit()
        }
    }

    @Test fun foodIntentAndInstalledAppEmbeddingsWork() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val pm = context.packageManager
        @Suppress("DEPRECATION")
        val activities = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        val descriptions = activities.associate { activity ->
            val label = activity.loadLabel(pm).toString()
            val category = ApplicationInfo.getCategoryTitle(context, activity.activityInfo.applicationInfo.category)?.toString().orEmpty()
            activity.activityInfo.packageName to "$label $category".trim()
        }
        val foodPackages = descriptions.keys.filter { intentScore("food", it) > 0.0 }
        assumeTrue("A supported food app is needed for this device-specific check", foodPackages.isNotEmpty())
        val start = SystemClock.elapsedRealtime()
        SemanticSearch(context).use { search ->
            val scores = search.scores("food", descriptions)
            val coldMs = SystemClock.elapsedRealtime() - start
            val warmStart = SystemClock.elapsedRealtime()
            search.scores("food", descriptions)
            val warmMs = SystemClock.elapsedRealtime() - warmStart
            assertTrue(foodPackages.all { scores.getValue(it).isFinite() })
            Log.i("IYHPhoneTest", "apps=${descriptions.size} cold_ms=$coldMs warm_ms=$warmMs food_count=${foodPackages.size}")
        }
    }
}

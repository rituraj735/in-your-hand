package com.inyourhand

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EmulatorLaunchTest {
    @Test fun fixtureNamesAVisibleAndLaunchableActivity() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val target = instrumentation.targetContext
        val json = instrumentation.context.assets.open("emulator_apps.json").bufferedReader().use { JSONObject(it.readText()) }
        val app = json.getJSONArray("apps").getJSONObject(0)
        val packageName = app.getString("packageName")
        val activityName = app.getString("activityName")
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        @Suppress("DEPRECATION")
        val activities = target.packageManager.queryIntentActivities(intent, 0)
        val sample = activities.firstOrNull {
            it.activityInfo.packageName == packageName && it.activityInfo.name == activityName
        }
        assertTrue("Sample app must be installed and visible", sample != null)
        assertEquals(app.getString("label"), sample!!.loadLabel(target.packageManager).toString())
        val preferences = target.getSharedPreferences("launcher", android.content.Context.MODE_PRIVATE)
        val countKey = "count:$packageName"
        val lastKey = "last:$packageName"
        val hadCount = preferences.contains(countKey)
        val hadLast = preferences.contains(lastKey)
        val oldCount = preferences.getInt(countKey, 0)
        val oldLast = preferences.getLong(lastKey, 0L)
        try {
            preferences.edit().putInt(countKey, 1_000_000).putLong(lastKey, System.currentTimeMillis()).commit()
            val device = UiDevice.getInstance(instrumentation)
            val launcherIntent = target.packageManager.getLaunchIntentForPackage(target.packageName)!!
            target.startActivity(launcherIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
            val suggestion = device.wait(Until.findObject(By.text(app.getString("label"))), 10000)
            assertTrue("Sample app must appear in launcher suggestions", suggestion != null)
            suggestion.click()
            assertTrue("Sample app did not open", device.wait(Until.hasObject(By.text(app.getString("expectedScreenText"))), 5000))
            device.pressBack()
        } finally {
            val editor = preferences.edit()
            if (hadCount) editor.putInt(countKey, oldCount) else editor.remove(countKey)
            if (hadLast) editor.putLong(lastKey, oldLast) else editor.remove(lastKey)
            editor.commit()
        }
    }
}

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
class DiagnosticFeedbackTest {
    @Test fun evaluatorCanRecordRecognitionAndLaunchErrors() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val diagnosticsPreferences = context.getSharedPreferences("diagnostics", 0)
        val launcherPreferences = context.getSharedPreferences("launcher", 0)
        val previousDiagnostics = diagnosticsPreferences.all.toMap()
        val packageName = "com.inyourhand.test"
        val countKey = "count:$packageName"
        val lastKey = "last:$packageName"
        val hadHand = launcherPreferences.contains("hand")
        val oldHand = launcherPreferences.getString("hand", null)
        val hadCount = launcherPreferences.contains(countKey)
        val hadLast = launcherPreferences.contains(lastKey)
        val oldCount = launcherPreferences.getInt(countKey, 0)
        val oldLast = launcherPreferences.getLong(lastKey, 0L)
        try {
            diagnosticsPreferences.edit().clear().putBoolean("enabled", true).commit()
            launcherPreferences.edit().putInt(countKey, 1_000_000).putLong(lastKey, System.currentTimeMillis())
                .putString("hand", "right").commit()
            val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
            ActivityScenario.launch(MainActivity::class.java).use {
                assertTrue(device.wait(Until.hasObject(By.text("Draw a letter. Scribble to delete.")), 45_000))
                val width = device.displayWidth
                val height = device.displayHeight
                val firstSuggestion = device.wait(Until.findObject(By.text("A Sample Launch")), 10_000)
                assertTrue("Sample app must be available", firstSuggestion != null)
                device.click((width * .1f).toInt(), firstSuggestion.visibleBounds.centerY())
                assertTrue("An empty suggestion-area tap should be logged", Diagnostics(context).csv().contains(",suggestion_area_tap,"))
                device.findObject(By.text("Clear")).click()
                fun point(x: Float, y: Float) = Point((width * x).toInt(), (height * y).toInt())
                val stroke = arrayOf(point(.56f, .31f), point(.46f, .30f), point(.37f, .33f), point(.34f, .40f),
                    point(.37f, .46f), point(.46f, .49f), point(.56f, .47f))
                assertTrue(device.swipe(stroke, 5))
                assertTrue(device.wait(Until.hasObject(By.text("Added c.")), 15_000))
                device.findObject(By.text("Settings")).click()
                val markLetter = device.wait(Until.findObject(By.text("Mark last letter incorrect")), 5000)
                assertTrue("Recognition feedback must be available", markLetter != null)
                markLetter.click()
                assertTrue(device.wait(Until.hasObject(By.text("Recognition error recorded.")), 5000))
                assertTrue(Diagnostics(context).csv().contains(",recognition_error,\"c\""))
                val sample = device.wait(Until.findObject(By.text("A Sample Launch")), 10_000)
                assertTrue("Sample app must be available", sample != null)
                val missesBeforeHit = Diagnostics(context).csv().split(",suggestion_area_tap,").size - 1
                sample.click()
                assertTrue(device.wait(Until.hasObject(By.text("Sample app opened")), 5000))
                device.pressBack()
                assertTrue(device.wait(Until.hasObject(By.text("Settings")), 5000))
                device.findObject(By.text("Settings")).click()
                val markApp = device.wait(Until.findObject(By.text("Mark last app incorrect")), 5000)
                assertTrue("Wrong-app feedback must be available after returning", markApp != null)
                markApp.click()
                assertTrue(device.wait(Until.hasObject(By.text("Wrong app recorded.")), 5000))
                val csv = Diagnostics(context).csv()
                assertTrue(csv.contains(",suggestion_hit,\"$packageName\""))
                assertTrue("A successful hit must not be recorded as an area tap", csv.split(",suggestion_area_tap,").size - 1 == missesBeforeHit)
                assertTrue(csv.contains(",wrong_app,\"$packageName\""))
                val diagnostics = Diagnostics(context)
                val session = diagnostics.sessionCsv(diagnostics.latestSessionId()!!)!!
                assertTrue(session.contains(",recognition_error,\"c\""))
                assertTrue(session.contains(",wrong_app,\"$packageName\""))
                device.findObject(By.text("Settings")).click()
                assertTrue(device.wait(Until.hasObject(By.text("Export last session")), 5000))
                device.pressBack()
            }
        } finally {
            val restoreDiagnostics = diagnosticsPreferences.edit().clear()
            previousDiagnostics.forEach { (key, value) ->
                when (value) {
                    is String -> restoreDiagnostics.putString(key, value)
                    is Boolean -> restoreDiagnostics.putBoolean(key, value)
                }
            }
            restoreDiagnostics.commit()
            val restoreLauncher = launcherPreferences.edit()
            if (hadHand) restoreLauncher.putString("hand", oldHand) else restoreLauncher.remove("hand")
            if (hadCount) restoreLauncher.putInt(countKey, oldCount) else restoreLauncher.remove(countKey)
            if (hadLast) restoreLauncher.putLong(lastKey, oldLast) else restoreLauncher.remove(lastKey)
            restoreLauncher.commit()
        }
    }
}

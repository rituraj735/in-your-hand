package com.inyourhand

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DiagnosticsTest {
    @Test fun sessionsRemainSeparateAndLegacyEventsArePreserved() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("diagnostics", 0)
        val before = prefs.all.toMap()
        try {
            prefs.edit().clear().putString("events", "1,legacy,\"old\"\n").commit()
            val diagnostics = Diagnostics(context)
            diagnostics.enabled = true
            diagnostics.log("session_start")
            val first = diagnostics.activeSessionId()!!
            diagnostics.log("recognized", "c")
            diagnostics.log("session_end")
            diagnostics.log("session_start")
            val second = diagnostics.activeSessionId()!!
            diagnostics.log("recognized", "o")
            diagnostics.log("wrong_app", "example.app", first)
            diagnostics.log("wrong_app", "unscoped.app", sessionId = null)
            assertTrue(diagnostics.csv().contains(",wrong_app,\"unscoped.app\""))
            assertFalse(diagnostics.sessionCsv(second)!!.contains("unscoped.app"))
            assertTrue(diagnostics.csv().contains(",legacy,\"old\""))
            assertTrue(diagnostics.sessionCsv(first)!!.contains(",wrong_app,\"example.app\""))
            assertFalse(diagnostics.sessionCsv(first)!!.contains(",recognized,\"o\""))
            assertTrue(diagnostics.sessionCsv(second)!!.contains(",recognized,\"o\""))
            assertFalse(diagnostics.sessionCsv(second)!!.contains(",wrong_app,"))
            diagnostics.log("session_start")
            assertTrue(diagnostics.sessionCsv(second)!!.contains(",session_end,\"interrupted\""))
            val third = diagnostics.activeSessionId()!!
            diagnostics.enabled = false
            assertTrue(diagnostics.sessionCsv(third)!!.contains(",session_end,\"logging disabled\""))
        } finally {
            val editor = prefs.edit().clear()
            before.forEach { (key, value) ->
                when (value) {
                    is String -> editor.putString(key, value)
                    is Boolean -> editor.putBoolean(key, value)
                }
            }
            editor.commit()
        }
    }

    @Test fun respectsOptInAndEscapesCsv() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("diagnostics", 0)
        val before = prefs.all.toMap()
        try {
            prefs.edit().clear().commit()
            val diagnostics = Diagnostics(context)
            diagnostics.log("ignored")
            assertFalse(diagnostics.csv().contains("ignored"))
            diagnostics.enabled = true
            diagnostics.log("launch", "example,\"test\"")
            assertTrue(diagnostics.csv().contains("launch,\"example,\"\"test\"\"\""))
        } finally {
            val editor = prefs.edit().clear()
            before.forEach { (key, value) ->
                when (value) {
                    is String -> editor.putString(key, value)
                    is Boolean -> editor.putBoolean(key, value)
                }
            }
            editor.commit()
        }
    }
}

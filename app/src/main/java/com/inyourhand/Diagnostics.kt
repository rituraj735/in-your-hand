package com.inyourhand

import android.content.Context
import java.util.UUID

/** Local opt-in events. Exports contain app package names and timing information. */
class Diagnostics(context: Context) {
    private val preferences = context.getSharedPreferences("diagnostics", Context.MODE_PRIVATE)
    private val launcherPreferences = context.getSharedPreferences("launcher", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = preferences.getBoolean("enabled", false)
        set(value) {
            if (!value && enabled && activeSessionId() != null) log("session_end", "logging disabled")
            preferences.edit().putBoolean("enabled", value).apply()
        }

    fun activeSessionId(): String? = preferences.getString("active_session_id", null)

    fun latestSessionId(): String? = preferences.getString("latest_session_id", null)

    @Synchronized
    fun log(event: String, detail: String = "", sessionId: String? = activeSessionId()) {
        if (!enabled) return
        if (event == "session_start" && activeSessionId() != null) log("session_end", "interrupted")
        val escaped = detail.replace("\"", "\"\"")
        val line = "${System.currentTimeMillis()},$event,\"$escaped\"\n"
        val activeSession = activeSessionId()
        val targetSession = if (event == "session_start") UUID.randomUUID().toString() else sessionId
        val editor = preferences.edit()
            .putString("events", preferences.getString("events", "").orEmpty() + line)
        if (targetSession != null) {
            val key = "session:$targetSession"
            editor.putString(key, preferences.getString(key, "").orEmpty() + line)
        }
        if (event == "session_start") {
            editor.putString("active_session_id", targetSession)
            editor.putString("latest_session_id", targetSession)
        } else if (event == "session_end" && targetSession == activeSession) {
            editor.remove("active_session_id")
        }
        editor.apply()
    }

    fun csv(): String = header + preferences.getString("events", "").orEmpty() + historyCsv()

    fun sessionCsv(sessionId: String): String? = preferences.getString("session:$sessionId", null)?.let {
        header + it + historyCsv()
    }

    private fun historyCsv(): String = launcherPreferences.all.entries
        .filter { it.key.startsWith("count:") && it.value is Int }
        .sortedBy { it.key }
        .joinToString("") { (key, count) ->
            val packageName = key.removePrefix("count:")
            val last = launcherPreferences.getLong("last:$packageName", 0L)
            "$last,history,\"$packageName,count=$count\"\n"
        }

    private companion object {
        const val header = "timestamp_ms,event,detail\n"
    }
}

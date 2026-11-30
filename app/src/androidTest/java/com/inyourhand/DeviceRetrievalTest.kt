package com.inyourhand

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeviceRetrievalTest {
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

package com.inyourhand

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SemanticIntegrationTest {
    @Test fun singleWordIntentsRankRelevantAppsAboveUnrelatedExamples() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val examples = listOf(
            Triple("food", "com.dd.doordash", "com.spotify.music"),
            Triple("ride", "me.lyft.android", "com.spotify.music"),
            Triple("pay", "com.venmo", "com.spotify.music"),
            Triple("music", "com.spotify.music", "me.lyft.android"),
            Triple("message", "com.google.android.apps.messaging", "me.lyft.android")
        )
        SemanticSearch(context).use { search ->
            examples.forEach { (query, relevant, unrelated) ->
                val scores = search.scores(query)
                assertTrue("$query should rank $relevant above $unrelated", scores.getValue(relevant) > scores.getValue(unrelated))
            }
        }
    }

    @Test fun curatedIntentBenchmarkRetainsRelevantResults() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val cases = instrumentation.context.assets.open("semantic_evaluation.json").bufferedReader().use { JSONObject(it.readText()) }
        var relevantCount = 0
        var resultCount = 0
        var expectedCount = 0
        SemanticSearch(context).use { search ->
            cases.keys().forEach { query ->
                val expectedJson = cases.getJSONArray(query)
                val expected = (0 until expectedJson.length()).map { expectedJson.getString(it) }.toSet()
                val weights = RankingWeights()
                val results = search.scores(query).mapValues { (pkg, similarity) ->
                    semanticScore(similarity, intentScore(query, pkg), weights)
                }.filterValues { it > 0.0 }.entries.sortedByDescending { it.value }.take(6)
                val hits = results.count { it.key in expected }
                assertTrue("$query should return a relevant app in the top six", hits > 0)
                relevantCount += hits
                resultCount += results.size
                expectedCount += expected.size
            }
        }
        assertTrue("Semantic precision on the curated fixture fell below 70%", relevantCount.toDouble() / resultCount >= 0.70)
        assertTrue("Semantic recall on the curated fixture fell below 80%", relevantCount.toDouble() / expectedCount >= 0.80)
    }

    @Test fun uncataloguedAppIsReindexedWhenItsDescriptionChanges() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val packageName = "test.dynamic"
        SemanticSearch(context).use { search ->
            val food = search.scores("food", mapOf(packageName to "Food delivery and restaurant ordering")).getValue(packageName)
            val music = search.scores("food", mapOf(packageName to "Music songs and podcasts")).getValue(packageName)
            assertTrue("An updated app description should replace its cached vector", food > music)
        }
    }

    @Test fun bundledModelLoadsAndScoresCuratedApps() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        SemanticSearch(context).use { search ->
            val scores = search.scores("food delivery from a restaurant")
            assertTrue("DoorDash must have a finite similarity", scores.getValue("com.dd.doordash").isFinite())
            assertTrue("Food should be closer to DoorDash than music", scores.getValue("com.dd.doordash") > scores.getValue("com.spotify.music"))
            val fallback = search.scores("camera", mapOf("test.camera" to "Camera photos and video"))
            assertTrue("An uncurated app should be embedded", fallback.getValue("test.camera").isFinite())
        }
    }
}

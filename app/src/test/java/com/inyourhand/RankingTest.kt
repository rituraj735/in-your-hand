package com.inyourhand

import org.junit.Assert.*
import org.junit.Test

class RankingTest {
    @Test fun ranksNamesAndToleratesOneError() {
        assertEquals(1.0, nameScore("map", "Maps"), 0.001)
        assertEquals(0.75, nameScore("aps", "Maps"), 0.001)
        assertEquals(0.45, nameScore("mzp", "Maps"), 0.001)
        assertEquals(0.0, nameScore("xy", "Maps"), 0.001)
    }
    @Test fun combinesNormalizedSemanticAndUsageSignals() {
        val weights = RankingWeights()
        assertEquals(0.0, semanticScore(0.87, 0.0, weights), 0.0)
        assertEquals(0.5, semanticScore((1.0 + weights.semanticThreshold) / 2.0, 0.0, weights), 0.0001)
        assertEquals(1.0, semanticScore(0.0, 1.0, weights), 0.0)
        assertEquals(1.1, combinedScore(1.0, 1.0, 0.5, weights), 0.0001)
    }
    @Test fun ranksOnlyInstalledMatchingAppsAndHandlesEmptyCatalog() {
        val maps = LaunchableApp("Maps", "maps", "Main", "Maps")
        val food = LaunchableApp("DoorDash", "com.dd.doordash", "Main", "Food delivery")
        val music = LaunchableApp("Music", "music", "Main", "Music")
        assertTrue(rankApps(emptyList(), "food", emptyMap(), emptyMap()).isEmpty())
        assertEquals(listOf(food), rankApps(listOf(maps, food, music), "food", emptyMap(), emptyMap()))
        assertEquals(listOf(maps), rankApps(listOf(maps, food), "map", emptyMap(), emptyMap()))
        assertTrue(rankApps(listOf(maps), "food", emptyMap(), mapOf(food.packageName to 1.0)).isEmpty())
        assertEquals(listOf(music, maps), rankApps(listOf(maps, music), "", mapOf("music" to 1.0), emptyMap()))
    }
    @Test fun usageIsBoundedAndDecays() {
        assertEquals(0.0, usageScore(0, 0, 100), 0.0)
        assertTrue(usageScore(3, 1000, 1000) > usageScore(3, 1000, 1000 + 86_400_000L * 30))
        assertTrue(usageScore(100, 1000, 1000) <= 1.0)
    }
}

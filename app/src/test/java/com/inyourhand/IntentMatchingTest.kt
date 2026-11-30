package com.inyourhand

import org.junit.Assert.assertEquals
import org.junit.Test

class IntentMatchingTest {
    @Test fun matchesCuratedIntentAndRejectsUnrelatedApps() {
        assertEquals(1.0, intentScore("food", "com.dd.doordash"), 0.0)
        assertEquals(1.0, intentScore("foo", "com.dd.doordash"), 0.0)
        assertEquals(0.0, intentScore("food", "com.spotify.music"), 0.0)
        assertEquals(0.0, intentScore("fo", "com.dd.doordash"), 0.0)
        assertEquals(1.0, intentScore("msg", "com.whatsapp"), 0.0)
        assertEquals(0.0, intentScore("msg", "com.spotify.music"), 0.0)
        assertEquals(1.0, intentScore("navigation", "com.google.android.apps.maps"), 0.0)
        assertEquals(1.0, intentScore("nav", "com.waze"), 0.0)
        assertEquals(0.0, intentScore("navigation", "com.google.android.youtube"), 0.0)
        assertEquals(1.0, intentScore("taxi", "me.lyft.android"), 0.0)
        assertEquals(1.0, intentScore("rest", "com.dd.doordash"), 0.0)
        assertEquals(1.0, intentScore("chat", "com.whatsapp"), 0.0)
        assertEquals(1.0, intentScore("songs", "com.spotify.music"), 0.0)
        assertEquals(0.0, intentScore("taxi", "com.spotify.music"), 0.0)
    }
}

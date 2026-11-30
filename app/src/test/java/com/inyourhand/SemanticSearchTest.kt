package com.inyourhand

import org.junit.Assert.assertEquals
import org.junit.Test

class SemanticSearchTest {
    @Test fun cosineHandlesInvalidAndOrthogonalVectors() {
        assertEquals(1.0, cosineSimilarity(floatArrayOf(1f, 0f), floatArrayOf(2f, 0f)), 0.0001)
        assertEquals(0.0, cosineSimilarity(floatArrayOf(1f, 0f), floatArrayOf(0f, 1f)), 0.0001)
        assertEquals(0.0, cosineSimilarity(floatArrayOf(0f), floatArrayOf(0f)), 0.0)
        assertEquals(0.0, cosineSimilarity(floatArrayOf(1f), floatArrayOf(1f, 2f)), 0.0)
    }
}

package com.inyourhand

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class SemanticConcurrencyTest {
    @Test fun curatedQueryCanRunBeforeFallbackIndexingFinishes() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val executor = Executors.newSingleThreadExecutor()
        SemanticSearch(context).use { search ->
            val descriptions = (0 until 500).associate { "test.app.$it" to "Example application $it" }
            val started = CountDownLatch(1)
            val indexing = executor.submit {
                started.countDown()
                search.index(descriptions)
            }
            try {
                assertTrue(started.await(2, TimeUnit.SECONDS))
                Thread.sleep(150)
                assumeFalse("Indexing completed before this concurrency check could run", indexing.isDone)
                val results = search.scores("food")
                assertTrue(results.containsKey("com.dd.doordash"))
                assertFalse("A curated query waited for all fallback apps to be indexed", indexing.isDone)
            } finally {
                indexing.cancel(true)
                executor.shutdownNow()
                executor.awaitTermination(30, TimeUnit.SECONDS)
            }
        }
    }
}

package com.inyourhand

import android.content.Context
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.text.textembedder.TextEmbedder
import org.json.JSONObject
import kotlin.math.sqrt
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/** The bundled vectors and query model are generated with the same model and settings. */
class SemanticSearch(context: Context) : AutoCloseable {
    private val vectors: MutableMap<String, FloatArray>
    private val embedder: TextEmbedder
    private val curatedPackages: Set<String>
    private val cachedDescriptions = mutableMapOf<String, String>()
    private val lock = ReentrantLock(true)
    private var closed = false

    init {
        val json = context.assets.open("app_embeddings.json").bufferedReader().use { JSONObject(it.readText()) }
        vectors = json.keys().asSequence().associateWith { packageName ->
            val values = json.getJSONArray(packageName)
            FloatArray(values.length()) { values.getDouble(it).toFloat() }
        }.toMutableMap()
        curatedPackages = vectors.keys.toSet()
        val base = BaseOptions.builder().setModelAssetPath("universal_sentence_encoder.tflite").build()
        val options = TextEmbedder.TextEmbedderOptions.builder().setBaseOptions(base).setL2Normalize(true).build()
        embedder = TextEmbedder.createFromOptions(context, options)
    }

    fun index(descriptions: Map<String, String>, shouldContinue: () -> Boolean = { true }): Boolean {
        for ((packageName, description) in descriptions) {
            if (!shouldContinue() || Thread.currentThread().isInterrupted) return false
            val stillOpen = lock.withLock {
                if (closed) {
                    false
                } else {
                    if (packageName !in curatedPackages && cachedDescriptions[packageName] != description) {
                        vectors[packageName] = embedder.embed(description).embeddingResult().embeddings().first().floatEmbedding()
                        cachedDescriptions[packageName] = description
                    }
                    true
                }
            }
            if (!stillOpen) return false
        }
        return true
    }

    fun scores(query: String, descriptions: Map<String, String> = emptyMap()): Map<String, Double> {
        if (query.length < 3) return emptyMap()
        if (descriptions.isNotEmpty()) index(descriptions)
        return lock.withLock {
            check(!closed) { "Semantic search is closed" }
            val queryVector = embedder.embed(query).embeddingResult().embeddings().first().floatEmbedding()
            vectors.mapValues { (_, vector) -> cosineSimilarity(queryVector, vector) }
        }
    }

    override fun close() {
        lock.withLock {
            if (!closed) {
                closed = true
                embedder.close()
            }
        }
    }
}

fun cosineSimilarity(a: FloatArray, b: FloatArray): Double {
    if (a.size != b.size || a.isEmpty()) return 0.0
    var dot = 0.0
    var normA = 0.0
    var normB = 0.0
    for (index in a.indices) {
        dot += a[index] * b[index]
        normA += a[index] * a[index]
        normB += b[index] * b[index]
    }
    if (normA == 0.0 || normB == 0.0) return 0.0
    return (dot / sqrt(normA * normB)).coerceIn(-1.0, 1.0)
}

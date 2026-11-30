package com.inyourhand

import java.util.Locale
import kotlin.math.max

internal data class LaunchableApp(
    val label: String,
    val packageName: String,
    val className: String,
    val description: String
)

data class RankingWeights(
    val prefix: Double = 0.6,
    val usage: Double = 0.2,
    val semantic: Double = 0.6,
    val semanticThreshold: Double = 0.89
)

fun nameScore(query: String, label: String): Double {
    val q = query.trim().lowercase(Locale.ROOT)
    val name = label.lowercase(Locale.ROOT)
    if (q.isEmpty()) return 0.0
    if (name.startsWith(q)) return 1.0
    if (name.contains(q)) return 0.75
    if (q.length < 3) return 0.0
    val prefix = name.take(q.length)
    var previous = IntArray(prefix.length + 1) { it }
    for ((i, ch) in q.withIndex()) {
        val current = IntArray(prefix.length + 1)
        current[0] = i + 1
        for ((j, other) in prefix.withIndex()) {
            current[j + 1] = minOf(current[j] + 1, previous[j + 1] + 1, previous[j] + if (ch == other) 0 else 1)
        }
        previous = current
    }
    return if (previous.last() <= 1) 0.45 else 0.0
}

fun usageScore(count: Int, lastLaunch: Long, now: Long): Double {
    if (count <= 0) return 0.0
    val ageDays = max(0L, now - lastLaunch) / 86_400_000.0
    return (0.5 * count.toDouble() / (count + 5.0) + 0.5 / (1.0 + ageDays / 7.0)).coerceIn(0.0, 1.0)
}

fun semanticScore(similarity: Double, curatedScore: Double, weights: RankingWeights): Double {
    val normalized = ((similarity - weights.semanticThreshold) / (1.0 - weights.semanticThreshold))
        .coerceIn(0.0, 1.0)
    return maxOf(curatedScore.coerceIn(0.0, 1.0), normalized)
}

fun combinedScore(name: Double, usage: Double, semantic: Double, weights: RankingWeights): Double =
    weights.prefix * name + weights.usage * usage + weights.semantic * semantic

internal fun rankApps(
    apps: List<LaunchableApp>,
    query: String,
    usageScores: Map<String, Double>,
    similarities: Map<String, Double>,
    weights: RankingWeights = RankingWeights(),
    limit: Int = 6
): List<LaunchableApp> = apps.map { app ->
    val name = nameScore(query, app.label)
    val semantic = semanticScore(similarities[app.packageName] ?: 0.0, intentScore(query, app.packageName), weights)
    val score = combinedScore(name, usageScores[app.packageName] ?: 0.0, semantic, weights)
    Triple(app, maxOf(name, semantic), score)
}.filter { query.isBlank() || it.second > 0.0 }
    .sortedWith(compareByDescending<Triple<LaunchableApp, Double, Double>> { it.third }.thenBy { it.first.label })
    .take(limit)
    .map { it.first }

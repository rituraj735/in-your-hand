package com.inyourhand

import kotlin.math.abs

data class InkPoint(val x: Float, val y: Float, val time: Long)

/** A scrub must travel horizontally in alternating directions several times. */
fun isScrub(points: List<InkPoint>, minTravel: Float): Boolean {
    if (points.size < 4 || points.last().time - points.first().time > 1500) return false
    var direction = 0
    var anchor = points.first().x
    var turns = 0
    for (point in points.drop(1)) {
        val delta = point.x - anchor
        if (abs(delta) < minTravel) continue
        val next = if (delta > 0) 1 else -1
        if (direction != 0 && direction != next) turns++
        direction = next
        anchor = point.x
    }
    return turns >= 3
}

fun firstLetter(candidates: List<String>): String? = candidates.asSequence()
    .map { it.trim().lowercase(java.util.Locale.ROOT) }
    .firstOrNull { it.length == 1 && it[0] in 'a'..'z' }

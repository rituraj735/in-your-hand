package com.inyourhand

data class InkPoint(val x: Float, val y: Float, val time: Long)

private const val DIAGONAL = 0.70710677f
private val scrubAxes = listOf(1f to 0f, 0f to 1f, DIAGONAL to DIAGONAL, DIAGONAL to -DIAGONAL)

/** A scrub reverses repeatedly along a narrow track, regardless of the grip angle. */
fun isScrub(points: List<InkPoint>, minTravel: Float): Boolean {
    if (points.size < 4 || points.last().time - points.first().time > 2200) return false
    return scrubAxes.any { (x, y) ->
        val along = points.map { it.x * x + it.y * y }
        val across = points.map { -it.x * y + it.y * x }
        val width = along.max() - along.min()
        val drift = across.max() - across.min()
        if (width < minTravel || drift > width * .65f) return@any false
        // A shorter scrub must retrace a tighter path than a longer scribble.
        val requiredTurns = if (drift <= width * .35f) 2 else 3
        hasScrubReversals(along, minTravel, requiredTurns)
    }
}

private fun hasScrubReversals(positions: List<Float>, minTravel: Float, requiredTurns: Int): Boolean {
    var direction = 0
    val start = positions.first()
    var extreme = start
    var turns = 0
    for (position in positions.drop(1)) {
        if (direction == 0) {
            val delta = position - start
            if (delta >= minTravel) direction = 1
            else if (delta <= -minTravel) direction = -1
            if (direction != 0) extreme = position
            continue
        }
        val travel = (position - extreme) * direction
        if (travel > 0f) {
            extreme = position
        } else if (travel <= -minTravel) {
            direction = -direction
            extreme = position
            if (++turns >= requiredTurns) return true
        }
    }
    return false
}

internal fun letterCandidates(candidates: List<String>): List<String> = candidates.asSequence()
    .map { it.trim().lowercase(java.util.Locale.ROOT) }
    .filter { it.length == 1 && it[0] in 'a'..'z' }
    .distinct()
    .toList()

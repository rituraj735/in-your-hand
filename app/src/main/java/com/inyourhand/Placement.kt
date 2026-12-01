package com.inyourhand

/** Stroke position is a reach hint, not a measurement of which hand is holding the phone. */
internal fun initialAutoSide(normalizedX: Float, previousRight: Boolean): Boolean = when {
    normalizedX < 0.44f -> false
    normalizedX > 0.56f -> true
    else -> previousRight
}

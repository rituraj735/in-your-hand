package com.inyourhand

import android.content.Context
import android.content.SharedPreferences
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

data class GravityVector(val x: Float, val y: Float, val z: Float) {
    fun distanceSquared(other: GravityVector): Float =
        (x - other.x) * (x - other.x) + (y - other.y) * (y - other.y) + (z - other.z) * (z - other.z)

    companion object {
        fun normalized(x: Float, y: Float, z: Float): GravityVector? {
            val magnitude = sqrt(x * x + y * y + z * z)
            if (!magnitude.isFinite() || magnitude < 0.001f) return null
            return GravityVector(x / magnitude, y / magnitude, z / magnitude)
        }
        fun average(samples: List<GravityVector>): GravityVector? {
            if (samples.size < 5) return null
            val mean = normalized(samples.map { it.x }.average().toFloat(), samples.map { it.y }.average().toFloat(), samples.map { it.z }.average().toFloat()) ?: return null
            if (samples.map { it.distanceSquared(mean) }.average() > .01) return null
            return mean
        }
    }
}

internal data class HandCalibration(val left: GravityVector, val right: GravityVector) {
    val separationSquared get() = left.distanceSquared(right)
    // Roughly 9 degrees of separation; smaller differences are too noise-sensitive.
    fun usable(): Boolean = separationSquared >= 0.025f

    fun save(preferences: SharedPreferences) {
        preferences.edit().putFloat("hand_left_x", left.x).putFloat("hand_left_y", left.y).putFloat("hand_left_z", left.z)
            .putFloat("hand_right_x", right.x).putFloat("hand_right_y", right.y).putFloat("hand_right_z", right.z)
            .putBoolean("hand_calibrated", true).apply()
    }

    companion object {
        fun load(preferences: SharedPreferences): HandCalibration? {
            if (!preferences.getBoolean("hand_calibrated", false)) return null
            fun vector(side: String) = GravityVector.normalized(preferences.getFloat("hand_${side}_x", 0f),
                preferences.getFloat("hand_${side}_y", 0f), preferences.getFloat("hand_${side}_z", 0f))
            return HandCalibration(vector("left") ?: return null, vector("right") ?: return null).takeIf { it.usable() }
        }
    }
}

/** Requires a confident, sustained reading before changing sides. */
internal class HandSwitchDetector(private val calibration: HandCalibration) {
    private var candidate: Boolean? = null
    private var candidateSince = 0L
    private var lastReading = 0L
    fun reset() { candidate = null; candidateSince = 0L; lastReading = 0L }

    fun update(reading: GravityVector, timeMs: Long, currentRight: Boolean): Boolean {
        if (!calibration.usable()) return currentRight
        if (lastReading != 0L && (timeMs <= lastReading || timeMs - lastReading > 500L)) reset()
        lastReading = timeMs
        val leftDistance = reading.distanceSquared(calibration.left)
        val rightDistance = reading.distanceSquared(calibration.right)
        val margin = calibration.separationSquared * .25f
        val next = when {
            leftDistance + margin < rightDistance && leftDistance < .5f -> false
            rightDistance + margin < leftDistance && rightDistance < .5f -> true
            else -> null
        }
        if (next == null || next == currentRight) { candidate = null; return currentRight }
        if (candidate != next) { candidate = next; candidateSince = timeMs; return currentRight }
        if (timeMs - candidateSince < 1000L) return currentRight
        candidate = null
        return next
    }
}

/** Gravity direction reflects phone orientation, not hand identity. Calibration is required. */
internal class GravityMonitor(context: Context, private val onReading: (GravityVector, Long) -> Unit) : SensorEventListener {
    private val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val gravity = manager.getDefaultSensor(Sensor.TYPE_GRAVITY)
    private val sensor = gravity ?: manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private var filtered: FloatArray? = null
    val available: Boolean get() = sensor != null

    fun start(): Boolean = sensor?.let { manager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) } ?: false
    fun stop() { manager.unregisterListener(this); filtered = null }
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    override fun onSensorChanged(event: SensorEvent) {
        if (event.values.size < 3) return
        val values = event.values
        val magnitude = sqrt(values[0] * values[0] + values[1] * values[1] + values[2] * values[2])
        if (!magnitude.isFinite() || magnitude < 7f || magnitude > 12.5f) return
        val components = if (gravity != null) values else {
            val state = filtered ?: floatArrayOf(values[0], values[1], values[2]).also { filtered = it }
            for (i in 0..2) state[i] += .12f * (values[i] - state[i])
            state
        }
        GravityVector.normalized(components[0], components[1], components[2])?.let {
            onReading(it, event.timestamp / 1_000_000L)
        }
    }
}

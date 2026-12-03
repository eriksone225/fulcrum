package com.remotepad.core.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.sign

class GyroSteeringController(context: Context) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotationSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    val isSensorAvailable: Boolean get() = rotationSensor != null

    var maxAngleDeg: Float = 45f
    var deadzoneDeg: Float = 2f
    var sensitivity: Float = 1f
    var invert: Boolean = false

    private var zeroAngleDeg: Float? = null
    private var currentRawDeg: Float = 0f
    private var listener: ((angleDeg: Float, normalizedAxis: Short) -> Unit)? = null

    fun start(onSteer: (angleDeg: Float, normalizedAxis: Short) -> Unit) {
        listener = onSteer
        zeroAngleDeg = null
        rotationSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
        listener = null
    }

    fun recenter() {
        zeroAngleDeg = currentRawDeg
        listener?.invoke(0f, 0)
    }

    override fun onSensorChanged(event: SensorEvent) {
        val rotMatrix = FloatArray(9)
        SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
        // In landscape orientation, roll/pitch across screen X/Y gives steering wheel tilt
        val sinTilt = rotMatrix[6].coerceIn(-1f, 1f)
        val rawDeg = Math.toDegrees(asin(sinTilt.toDouble())).toFloat()
        currentRawDeg = rawDeg

        val zero = zeroAngleDeg ?: rawDeg.also { zeroAngleDeg = it }
        var rel = rawDeg - zero
        if (invert) rel = -rel

        val absRel = abs(rel)
        val effective = if (absRel <= deadzoneDeg) {
            0f
        } else {
            sign(rel) * (absRel - deadzoneDeg) * sensitivity
        }

        val clampedNorm = (effective / maxAngleDeg.coerceAtLeast(15f)).coerceIn(-1f, 1f)
        val axis = (clampedNorm * 32767f).toInt().coerceIn(-32767, 32767).toShort()
        listener?.invoke(effective.coerceIn(-maxAngleDeg, maxAngleDeg), axis)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}

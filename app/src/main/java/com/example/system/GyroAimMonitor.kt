package com.example.system

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class GyroAimState(
    val sensorAvailable: Boolean = false,
    val active: Boolean = false,
    val pitchRadPerSec: Float = 0f,
    val yawRadPerSec: Float = 0f,
    val rollRadPerSec: Float = 0f,
    val smoothedAimOffsetX: Float = 0f,
    val smoothedAimOffsetY: Float = 0f
)

class GyroAimMonitor(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val gyroSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    private val _state = MutableStateFlow(
        GyroAimState(sensorAvailable = gyroSensor != null)
    )
    val state: StateFlow<GyroAimState> = _state.asStateFlow()

    private var integratedX = 0f
    private var integratedY = 0f
    private var lastTimestampNs = 0L

    fun start() {
        val sensor = gyroSensor ?: return
        if (_state.value.active) return
        lastTimestampNs = 0L
        sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
        _state.value = _state.value.copy(sensorAvailable = true, active = true)
    }

    fun stop() {
        if (!_state.value.active) return
        sensorManager?.unregisterListener(this)
        _state.value = _state.value.copy(active = false)
    }

    fun recenter() {
        integratedX = 0f
        integratedY = 0f
        _state.value = _state.value.copy(smoothedAimOffsetX = 0f, smoothedAimOffsetY = 0f)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_GYROSCOPE) return
        val pitch = event.values[0]
        val yaw = event.values[1]
        val roll = event.values[2]

        if (lastTimestampNs != 0L) {
            val dt = ((event.timestamp - lastTimestampNs) / 1_000_000_000f).coerceIn(0f, 0.1f)
            // Apply subtle damping so aim reticle gently recenters when held still
            integratedX = ((integratedX + yaw * dt * 0.45f) * 0.94f).coerceIn(-0.18f, 0.18f)
            integratedY = ((integratedY + pitch * dt * 0.45f) * 0.94f).coerceIn(-0.18f, 0.18f)
        }
        lastTimestampNs = event.timestamp

        _state.value = GyroAimState(
            sensorAvailable = true,
            active = true,
            pitchRadPerSec = pitch,
            yawRadPerSec = yaw,
            rollRadPerSec = roll,
            smoothedAimOffsetX = integratedX,
            smoothedAimOffsetY = integratedY
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}

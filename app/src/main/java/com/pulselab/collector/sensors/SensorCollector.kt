package com.pulselab.collector.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.pulselab.collector.data.model.ConsentState
import com.pulselab.collector.data.model.SensorSample
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class SensorCollector(context: Context) {

    private val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    fun availableSensors(): Map<String, Boolean> = mapOf(
        "accelerometer" to (manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null),
        "gyroscope" to (manager.getDefaultSensor(Sensor.TYPE_GYROSCOPE) != null),
        "magnetometer" to (manager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null),
        "light" to (manager.getDefaultSensor(Sensor.TYPE_LIGHT) != null),
        "proximity" to (manager.getDefaultSensor(Sensor.TYPE_PROXIMITY) != null),
        "pressure" to (manager.getDefaultSensor(Sensor.TYPE_PRESSURE) != null),
        "gravity" to (manager.getDefaultSensor(Sensor.TYPE_GRAVITY) != null),
        "linear_acceleration" to (manager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION) != null),
        "rotation_vector" to (manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null)
    )

    fun samples(sessionId: String, consent: ConsentState): Flow<SensorSample> = callbackFlow {
        val listeners = mutableListOf<Pair<Sensor, SensorEventListener>>()

        fun register(type: Int, name: String) {
            val sensor = manager.getDefaultSensor(type) ?: return
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val values = event.values
                    val sample = SensorSample(
                        sessionId = sessionId,
                        timestampMs = System.currentTimeMillis(),
                        sensorType = name,
                        accuracy = event.accuracy,
                        x = values.getOrElse(0) { 0f },
                        y = values.getOrElse(1) { 0f },
                        z = values.getOrElse(2) { 0f },
                        extra = values.getOrElse(3) { 0f }
                    )
                    trySend(sample)
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
            listeners += sensor to listener
        }

        if (consent.collectMotionSensors) {
            register(Sensor.TYPE_ACCELEROMETER, "accelerometer")
            register(Sensor.TYPE_GYROSCOPE, "gyroscope")
            register(Sensor.TYPE_MAGNETIC_FIELD, "magnetometer")
            register(Sensor.TYPE_GRAVITY, "gravity")
            register(Sensor.TYPE_LINEAR_ACCELERATION, "linear_acceleration")
            register(Sensor.TYPE_ROTATION_VECTOR, "rotation_vector")
        }
        if (consent.collectAmbientSensors) {
            register(Sensor.TYPE_LIGHT, "light")
            register(Sensor.TYPE_PROXIMITY, "proximity")
            register(Sensor.TYPE_PRESSURE, "pressure")
        }

        awaitClose {
            listeners.forEach { (sensor, listener) ->
                manager.unregisterListener(listener, sensor)
            }
        }
    }
}

package com.pulselab.collector.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "sessions")
data class ResearchSession(
    @PrimaryKey val id: String,
    val startedAt: Long,
    val endedAt: Long? = null,
    val label: String = "Untitled session",
    val screenWidthPx: Int = 0,
    val screenHeightPx: Int = 0,
    val densityDpi: Int = 0,
    val touchCount: Int = 0,
    val sensorSampleCount: Int = 0,
    val notes: String = ""
)

@Entity(
    tableName = "touch_points",
    foreignKeys = [
        ForeignKey(
            entity = ResearchSession::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId"), Index("timestampMs")]
)
data class TouchPoint(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val timestampMs: Long,
    val pointerId: Int,
    val action: String,
    val x: Float,
    val y: Float,
    val rawX: Float,
    val rawY: Float,
    val pressure: Float,
    val size: Float,
    val touchMajor: Float,
    val touchMinor: Float,
    val orientation: Float,
    val toolType: String,
    val pointerCount: Int,
    val eventTimeMs: Long,
    val downTimeMs: Long
)

@Entity(
    tableName = "sensor_samples",
    foreignKeys = [
        ForeignKey(
            entity = ResearchSession::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId"), Index("timestampMs")]
)
data class SensorSample(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val timestampMs: Long,
    val sensorType: String,
    val accuracy: Int,
    val x: Float,
    val y: Float,
    val z: Float,
    val extra: Float = 0f
)

@Entity(tableName = "device_snapshots")
data class DeviceSnapshot(
    @PrimaryKey val sessionId: String,
    val capturedAt: Long,
    val manufacturer: String,
    val brand: String,
    val model: String,
    val device: String,
    val product: String,
    val hardware: String,
    val board: String,
    val androidVersion: String,
    val sdkInt: Int,
    val securityPatch: String,
    val locale: String,
    val timezone: String,
    val screenWidthPx: Int,
    val screenHeightPx: Int,
    val densityDpi: Int,
    val density: Float,
    val refreshRateHz: Float,
    val batteryPercent: Int,
    val batteryCharging: Boolean,
    val batteryTemperatureC: Float,
    val networkType: String,
    val isWifiConnected: Boolean,
    val isCellularConnected: Boolean,
    val availableRamMb: Long,
    val totalRamMb: Long,
    val availableStorageMb: Long,
    val totalStorageMb: Long,
    val accelerometerPresent: Boolean,
    val gyroscopePresent: Boolean,
    val magnetometerPresent: Boolean,
    val lightSensorPresent: Boolean,
    val proximityPresent: Boolean,
    val pressureSensorPresent: Boolean,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationAccuracyM: Float? = null
)

data class ConsentState(
    val accepted: Boolean = false,
    val acceptedAt: Long? = null,
    val collectTouch: Boolean = true,
    val collectMotionSensors: Boolean = true,
    val collectAmbientSensors: Boolean = true,
    val collectDeviceProfile: Boolean = true,
    val collectBatteryNetwork: Boolean = true,
    val collectLocation: Boolean = false,
    val participantId: String = ""
)

data class SessionSummary(
    val session: ResearchSession,
    val touchCount: Int,
    val sensorCount: Int,
    val durationMs: Long
)

data class LiveStats(
    val touchCount: Int = 0,
    val sensorCount: Int = 0,
    val lastTouchX: Float? = null,
    val lastTouchY: Float? = null,
    val lastPressure: Float? = null,
    val accelMagnitude: Float? = null,
    val gyroMagnitude: Float? = null,
    val lightLux: Float? = null,
    val isRecording: Boolean = false,
    val elapsedMs: Long = 0
)

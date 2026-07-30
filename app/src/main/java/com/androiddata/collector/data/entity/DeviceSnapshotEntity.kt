package com.androiddata.collector.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "device_snapshots")
data class DeviceSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val capturedAtMs: Long,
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
    val abis: String,
    val screenWidthPx: Int,
    val screenHeightPx: Int,
    val densityDpi: Int,
    val density: Float,
    val scaledDensity: Float,
    val xdpi: Float,
    val ydpi: Float,
    val refreshRateHz: Float,
    val touchscreenClassification: String,
    val locale: String,
    val timezone: String,
    val batteryPercent: Int,
    val isCharging: Boolean,
    val networkType: String,
    val totalRamMb: Long,
    val availableRamMb: Long,
    val hasAccelerometer: Boolean,
    val hasGyroscope: Boolean,
    val hasMagnetometer: Boolean,
    val hasPressureSensor: Boolean,
    val hasLightSensor: Boolean,
    val hasProximity: Boolean
)

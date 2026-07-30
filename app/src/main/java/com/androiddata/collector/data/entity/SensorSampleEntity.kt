package com.androiddata.collector.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "sensor_samples",
    indices = [Index("sessionId"), Index("timestampMs")]
)
data class SensorSampleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val timestampMs: Long,
    val sensorType: String,
    val accuracy: Int,
    val x: Float,
    val y: Float,
    val z: Float,
    val w: Float = 0f
)

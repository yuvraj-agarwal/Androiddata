package com.androiddata.collector.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "touch_events",
    indices = [Index("sessionId"), Index("timestampMs")]
)
data class TouchEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val timestampMs: Long,
    val action: String,
    val pointerId: Int,
    val pointerCount: Int,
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
    val buttonState: Int,
    val metaState: Int,
    val downTimeMs: Long,
    val eventTimeMs: Long,
    val screenWidth: Int,
    val screenHeight: Int,
    val viewTag: String
)

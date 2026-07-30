package com.androiddata.collector.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "gesture_events",
    indices = [Index("sessionId"), Index("timestampMs")]
)
data class GestureEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val timestampMs: Long,
    val gestureType: String,
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val distancePx: Float,
    val durationMs: Long,
    val velocityX: Float,
    val velocityY: Float,
    val pointerCount: Int
)

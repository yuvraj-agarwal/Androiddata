package com.androiddata.collector.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey val sessionId: String,
    val startedAtMs: Long,
    val endedAtMs: Long? = null,
    val label: String = "default",
    val touchCount: Int = 0,
    val sensorCount: Int = 0,
    val notes: String = ""
)

package com.pulselab.collector.util

import android.os.Build
import android.view.MotionEvent
import com.pulselab.collector.data.model.TouchPoint

object TouchMapper {

    fun actionName(action: Int): String = when (action) {
        MotionEvent.ACTION_DOWN -> "DOWN"
        MotionEvent.ACTION_UP -> "UP"
        MotionEvent.ACTION_MOVE -> "MOVE"
        MotionEvent.ACTION_CANCEL -> "CANCEL"
        MotionEvent.ACTION_POINTER_DOWN -> "POINTER_DOWN"
        MotionEvent.ACTION_POINTER_UP -> "POINTER_UP"
        MotionEvent.ACTION_HOVER_ENTER -> "HOVER_ENTER"
        MotionEvent.ACTION_HOVER_MOVE -> "HOVER_MOVE"
        MotionEvent.ACTION_HOVER_EXIT -> "HOVER_EXIT"
        MotionEvent.ACTION_SCROLL -> "SCROLL"
        else -> "OTHER_$action"
    }

    fun toolTypeName(toolType: Int): String = when (toolType) {
        MotionEvent.TOOL_TYPE_FINGER -> "FINGER"
        MotionEvent.TOOL_TYPE_STYLUS -> "STYLUS"
        MotionEvent.TOOL_TYPE_MOUSE -> "MOUSE"
        MotionEvent.TOOL_TYPE_ERASER -> "ERASER"
        else -> "UNKNOWN"
    }

    fun fromMotionEvent(sessionId: String, event: MotionEvent): List<TouchPoint> {
        val action = event.actionMasked
        val now = System.currentTimeMillis()
        val points = mutableListOf<TouchPoint>()

        when (action) {
            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until event.pointerCount) {
                    points += pointAt(sessionId, event, i, actionName(action), now)
                }
            }
            MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_POINTER_UP -> {
                val index = event.actionIndex
                points += pointAt(sessionId, event, index, actionName(action), now)
            }
            else -> {
                val index = event.actionIndex.coerceAtLeast(0)
                points += pointAt(sessionId, event, index, actionName(action), now)
            }
        }
        return points
    }

    private fun pointAt(
        sessionId: String,
        event: MotionEvent,
        index: Int,
        action: String,
        now: Long
    ): TouchPoint {
        val (rawX, rawY) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            event.getRawX(index) to event.getRawY(index)
        } else {
            event.rawX to event.rawY
        }
        return TouchPoint(
            sessionId = sessionId,
            timestampMs = now,
            pointerId = event.getPointerId(index),
            action = action,
            x = event.getX(index),
            y = event.getY(index),
            rawX = rawX,
            rawY = rawY,
            pressure = event.getPressure(index),
            size = event.getSize(index),
            touchMajor = event.getTouchMajor(index),
            touchMinor = event.getTouchMinor(index),
            orientation = event.getOrientation(index),
            toolType = toolTypeName(event.getToolType(index)),
            pointerCount = event.pointerCount,
            eventTimeMs = event.eventTime,
            downTimeMs = event.downTime
        )
    }
}

fun formatDuration(ms: Long): String {
    val totalSec = ms / 1000
    val m = totalSec / 60
    val s = totalSec % 60
    return "%d:%02d".format(m, s)
}

fun Float.mag3(x: Float = this, y: Float = 0f, z: Float = 0f): Float =
    kotlin.math.sqrt(x * x + y * y + z * z)

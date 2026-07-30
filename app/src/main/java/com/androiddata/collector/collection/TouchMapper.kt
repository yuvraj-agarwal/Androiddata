package com.androiddata.collector.collection

import android.view.MotionEvent
import com.androiddata.collector.data.entity.GestureEventEntity
import com.androiddata.collector.data.entity.TouchEventEntity
import kotlin.math.hypot

object TouchMapper {
    fun mapEvent(
        event: MotionEvent,
        sessionId: String,
        screenWidth: Int,
        screenHeight: Int,
        viewTag: String
    ): List<TouchEventEntity> {
        val actionMasked = event.actionMasked
        val actionName = actionName(actionMasked)
        val now = System.currentTimeMillis()
        val results = mutableListOf<TouchEventEntity>()

        val indices = when (actionMasked) {
            MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_POINTER_UP ->
                listOf(event.actionIndex)
            else -> (0 until event.pointerCount).toList()
        }

        for (i in indices) {
            val pointerId = event.getPointerId(i)
            results += TouchEventEntity(
                sessionId = sessionId,
                timestampMs = now,
                action = actionName,
                pointerId = pointerId,
                pointerCount = event.pointerCount,
                x = event.getX(i),
                y = event.getY(i),
                rawX = event.rawX,
                rawY = event.rawY,
                pressure = event.getPressure(i),
                size = event.getSize(i),
                touchMajor = event.getTouchMajor(i),
                touchMinor = event.getTouchMinor(i),
                orientation = event.getOrientation(i),
                toolType = toolTypeName(event.getToolType(i)),
                buttonState = event.buttonState,
                metaState = event.metaState,
                downTimeMs = event.downTime,
                eventTimeMs = event.eventTime,
                screenWidth = screenWidth,
                screenHeight = screenHeight,
                viewTag = viewTag
            )
        }
        return results
    }

    private fun actionName(action: Int): String = when (action) {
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
        else -> "ACTION_$action"
    }

    private fun toolTypeName(toolType: Int): String = when (toolType) {
        MotionEvent.TOOL_TYPE_FINGER -> "finger"
        MotionEvent.TOOL_TYPE_STYLUS -> "stylus"
        MotionEvent.TOOL_TYPE_MOUSE -> "mouse"
        MotionEvent.TOOL_TYPE_ERASER -> "eraser"
        else -> "unknown"
    }
}

class GestureDetectorHelper(private val sessionIdProvider: () -> String?) {
    private var downX = 0f
    private var downY = 0f
    private var downTime = 0L
    private var maxPointers = 1
    private var tracking = false

    fun onTouch(event: MotionEvent): GestureEventEntity? {
        val sessionId = sessionIdProvider() ?: return null
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                downTime = event.eventTime
                maxPointers = 1
                tracking = true
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                maxPointers = maxOf(maxPointers, event.pointerCount)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (!tracking) return null
                tracking = false
                val endX = event.x
                val endY = event.y
                val dx = endX - downX
                val dy = endY - downY
                val distance = hypot(dx.toDouble(), dy.toDouble()).toFloat()
                val duration = (event.eventTime - downTime).coerceAtLeast(1L)
                val velocityX = dx / duration * 1000f
                val velocityY = dy / duration * 1000f
                val type = classify(distance, duration, maxPointers, dx, dy)
                return GestureEventEntity(
                    sessionId = sessionId,
                    timestampMs = System.currentTimeMillis(),
                    gestureType = type,
                    startX = downX,
                    startY = downY,
                    endX = endX,
                    endY = endY,
                    distancePx = distance,
                    durationMs = duration,
                    velocityX = velocityX,
                    velocityY = velocityY,
                    pointerCount = maxPointers
                )
            }
        }
        return null
    }

    private fun classify(
        distance: Float,
        duration: Long,
        pointers: Int,
        dx: Float,
        dy: Float
    ): String {
        if (pointers >= 2) return "multi_touch"
        if (distance < 24f && duration < 250) return "tap"
        if (distance < 24f && duration >= 250) return "long_press"
        val speed = distance / duration
        val absDx = kotlin.math.abs(dx)
        val absDy = kotlin.math.abs(dy)
        return when {
            speed > 1.2f && absDx > absDy * 1.5f && dx > 0 -> "swipe_right"
            speed > 1.2f && absDx > absDy * 1.5f && dx < 0 -> "swipe_left"
            speed > 1.2f && absDy > absDx * 1.5f && dy > 0 -> "swipe_down"
            speed > 1.2f && absDy > absDx * 1.5f && dy < 0 -> "swipe_up"
            else -> "drag"
        }
    }
}

package com.touchlab.analytics.capture

import android.os.Build
import android.view.MotionEvent
import android.view.ViewConfiguration
import com.touchlab.analytics.model.GestureEvent
import com.touchlab.analytics.model.GestureType
import com.touchlab.analytics.model.ToolType
import com.touchlab.analytics.model.TouchAction
import com.touchlab.analytics.model.TouchPoint
import kotlin.math.hypot
import kotlin.math.max

/**
 * Converts MotionEvents into touch samples and high-level gestures for UX research.
 * Sampling of MOVE events is throttled to keep storage bounded while preserving path shape.
 */
class TouchCaptureEngine(
    private val touchSlopPx: Int,
    private val longPressTimeoutMs: Long = ViewConfiguration.getLongPressTimeout().toLong(),
    private val doubleTapTimeoutMs: Long = ViewConfiguration.getDoubleTapTimeout().toLong(),
    private val moveSampleMinIntervalMs: Long = 16L
) {

    data class CaptureResult(
        val touches: List<TouchPoint>,
        val gestures: List<GestureEvent>
    )

    private data class PointerState(
        var downX: Float,
        var downY: Float,
        var lastX: Float,
        var lastY: Float,
        var downAtMs: Long,
        var lastSampleAtMs: Long,
        var movedBeyondSlop: Boolean = false
    )

    private val pointers = mutableMapOf<Int, PointerState>()
    private var lastTapAtMs: Long = 0L
    private var lastTapX: Float = 0f
    private var lastTapY: Float = 0f
    private var activePointers: Int = 0
    private var pinchStartDistance: Float = 0f

    fun onMotionEvent(
        event: MotionEvent,
        sessionId: String,
        screenName: String
    ): CaptureResult {
        val touches = mutableListOf<TouchPoint>()
        val gestures = mutableListOf<GestureEvent>()
        val now = event.eventTime

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val index = event.actionIndex
                val id = event.getPointerId(index)
                val x = event.getX(index)
                val y = event.getY(index)
                pointers[id] = PointerState(
                    downX = x,
                    downY = y,
                    lastX = x,
                    lastY = y,
                    downAtMs = now,
                    lastSampleAtMs = now
                )
                activePointers = event.pointerCount
                if (event.pointerCount == 2) {
                    pinchStartDistance = distanceBetweenPointers(event)
                }
                touches += sample(event, index, sessionId, screenName, actionForDown(event), 0)
            }

            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until event.pointerCount) {
                    val id = event.getPointerId(i)
                    val state = pointers[id] ?: continue
                    val x = event.getX(i)
                    val y = event.getY(i)
                    val dist = hypot(x - state.downX, y - state.downY)
                    if (dist > touchSlopPx) state.movedBeyondSlop = true
                    if (now - state.lastSampleAtMs >= moveSampleMinIntervalMs) {
                        touches += sample(event, i, sessionId, screenName, TouchAction.MOVE, now - state.downAtMs)
                        state.lastSampleAtMs = now
                        state.lastX = x
                        state.lastY = y
                    }
                }
                if (event.pointerCount >= 2 && pinchStartDistance > 0f) {
                    val current = distanceBetweenPointers(event)
                    val delta = kotlin.math.abs(current - pinchStartDistance)
                    if (delta > touchSlopPx * 2) {
                        gestures += GestureEvent(
                            sessionId = sessionId,
                            screenName = screenName,
                            type = GestureType.PINCH,
                            startX = event.getX(0),
                            startY = event.getY(0),
                            endX = event.getX(1),
                            endY = event.getY(1),
                            distancePx = current,
                            durationMs = 0,
                            timestampMs = System.currentTimeMillis()
                        )
                        pinchStartDistance = current
                    }
                }
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                val index = event.actionIndex
                val id = event.getPointerId(index)
                val state = pointers.remove(id)
                val x = event.getX(index)
                val y = event.getY(index)
                val duration = state?.let { now - it.downAtMs } ?: 0L
                touches += sample(
                    event,
                    index,
                    sessionId,
                    screenName,
                    if (event.actionMasked == MotionEvent.ACTION_UP) TouchAction.UP else TouchAction.POINTER_UP,
                    duration
                )
                if (state != null) {
                    gestures += inferGesture(
                        sessionId = sessionId,
                        screenName = screenName,
                        state = state,
                        endX = x,
                        endY = y,
                        durationMs = duration,
                        timestampMs = System.currentTimeMillis()
                    )
                }
                activePointers = max(0, event.pointerCount - 1)
                if (activePointers < 2) pinchStartDistance = 0f
            }

            MotionEvent.ACTION_CANCEL -> {
                for (i in 0 until event.pointerCount) {
                    touches += sample(event, i, sessionId, screenName, TouchAction.CANCEL, 0)
                }
                pointers.clear()
                activePointers = 0
                pinchStartDistance = 0f
            }
        }

        return CaptureResult(touches, gestures)
    }

    private fun inferGesture(
        sessionId: String,
        screenName: String,
        state: PointerState,
        endX: Float,
        endY: Float,
        durationMs: Long,
        timestampMs: Long
    ): GestureEvent {
        val distance = hypot(endX - state.downX, endY - state.downY)
        val type = when {
            !state.movedBeyondSlop && durationMs >= longPressTimeoutMs -> GestureType.LONG_PRESS
            !state.movedBeyondSlop &&
                lastTapAtMs > 0 &&
                timestampMs - lastTapAtMs <= doubleTapTimeoutMs &&
                hypot(endX - lastTapX, endY - lastTapY) <= touchSlopPx * 2 -> {
                lastTapAtMs = 0
                GestureType.DOUBLE_TAP
            }
            !state.movedBeyondSlop -> {
                lastTapAtMs = timestampMs
                lastTapX = endX
                lastTapY = endY
                GestureType.TAP
            }
            durationMs < 250 && distance > touchSlopPx * 4 -> GestureType.FLING
            distance > touchSlopPx * 2 -> GestureType.SWIPE
            else -> GestureType.SCROLL
        }
        return GestureEvent(
            sessionId = sessionId,
            screenName = screenName,
            type = type,
            startX = state.downX,
            startY = state.downY,
            endX = endX,
            endY = endY,
            distancePx = distance,
            durationMs = durationMs,
            timestampMs = timestampMs
        )
    }

    private fun sample(
        event: MotionEvent,
        index: Int,
        sessionId: String,
        screenName: String,
        action: TouchAction,
        durationMs: Long
    ): TouchPoint {
        val x = event.getX(index)
        val y = event.getY(index)
        val (rawX, rawY) = rawCoordinates(event, index, x, y)
        return TouchPoint(
            sessionId = sessionId,
            screenName = screenName,
            pointerId = event.getPointerId(index),
            action = action,
            x = x,
            y = y,
            rawX = rawX,
            rawY = rawY,
            pressure = event.getPressure(index),
            size = event.getSize(index),
            orientation = event.getOrientation(index),
            toolType = mapToolType(event.getToolType(index)),
            timestampMs = System.currentTimeMillis(),
            durationMs = durationMs
        )
    }

    private fun rawCoordinates(
        event: MotionEvent,
        index: Int,
        x: Float,
        y: Float
    ): Pair<Float, Float> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            event.getRawX(index) to event.getRawY(index)
        } else {
            // Pre-API 29: approximate non-primary raw coords from primary raw + local delta.
            val rawX = event.rawX + (x - event.x)
            val rawY = event.rawY + (y - event.y)
            rawX to rawY
        }
    }

    private fun actionForDown(event: MotionEvent): TouchAction {
        return if (event.actionMasked == MotionEvent.ACTION_POINTER_DOWN) {
            TouchAction.POINTER_DOWN
        } else {
            TouchAction.DOWN
        }
    }

    private fun mapToolType(toolType: Int): ToolType = when (toolType) {
        MotionEvent.TOOL_TYPE_FINGER -> ToolType.FINGER
        MotionEvent.TOOL_TYPE_STYLUS -> ToolType.STYLUS
        MotionEvent.TOOL_TYPE_MOUSE -> ToolType.MOUSE
        MotionEvent.TOOL_TYPE_ERASER -> ToolType.ERASER
        else -> ToolType.UNKNOWN
    }

    private fun distanceBetweenPointers(event: MotionEvent): Float {
        if (event.pointerCount < 2) return 0f
        return hypot(
            event.getX(0) - event.getX(1),
            event.getY(0) - event.getY(1)
        )
    }

    fun reset() {
        pointers.clear()
        activePointers = 0
        pinchStartDistance = 0f
        lastTapAtMs = 0
    }
}

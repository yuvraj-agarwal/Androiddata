package com.maxtouch.logger.capture

import android.view.InputDevice
import android.view.MotionEvent

/**
 * One pointer's full state at a single instant (one hardware sample).
 *
 * Every field the platform exposes for a pointer is captured here so the
 * recorded trace is the maximum-fidelity representation of what the digitizer
 * reported: geometry, pressure, contact ellipse, tool ellipse, orientation and
 * stylus tilt/hover distance, plus any additional device axes.
 */
data class PointerSample(
    val pointerId: Int,
    val toolType: Int,
    val x: Float,
    val y: Float,
    val rawX: Float,
    val rawY: Float,
    val pressure: Float,
    val size: Float,
    val touchMajor: Float,
    val touchMinor: Float,
    val toolMajor: Float,
    val toolMinor: Float,
    val orientation: Float,
    val tilt: Float,
    val distance: Float,
    /** Any additional non-zero axes keyed by axis name (scroll, relative, gesture…). */
    val extraAxes: Map<String, Float>,
)

/**
 * One motion sample for the whole event — the state of every active pointer at
 * a single [eventTimeMs]. A delivered [MotionEvent] is expanded into one
 * [EventSample] per historical sample plus one for the current sample, so no
 * batched hardware sample is lost.
 */
data class EventSample(
    val seq: Long,
    val wallClockMs: Long,
    val eventTimeMs: Long,
    val eventTimeNanos: Long,
    val downTimeMs: Long,
    val isHistorical: Boolean,
    val historyIndex: Int,
    val action: String,
    val actionMasked: Int,
    val actionIndex: Int,
    val pointerCount: Int,
    val deviceId: Int,
    val deviceName: String,
    val source: Int,
    val sourceName: String,
    val metaState: Int,
    val buttonState: Int,
    val flags: Int,
    val edgeFlags: Int,
    val classification: Int,
    val classificationName: String,
    val xPrecision: Float,
    val yPrecision: Float,
    val pointers: List<PointerSample>,
)

/** Human-readable names for enum-like MotionEvent constants. */
object MotionNames {

    fun toolType(type: Int): String = when (type) {
        MotionEvent.TOOL_TYPE_FINGER -> "finger"
        MotionEvent.TOOL_TYPE_STYLUS -> "stylus"
        MotionEvent.TOOL_TYPE_MOUSE -> "mouse"
        MotionEvent.TOOL_TYPE_ERASER -> "eraser"
        // TOOL_TYPE_PALM (5) is @hide / SystemApi — map by value.
        5 -> "palm"
        MotionEvent.TOOL_TYPE_UNKNOWN -> "unknown"
        else -> "type_$type"
    }

    fun classification(c: Int): String = when (c) {
        MotionEvent.CLASSIFICATION_NONE -> "none"
        MotionEvent.CLASSIFICATION_AMBIGUOUS_GESTURE -> "ambiguous_gesture"
        MotionEvent.CLASSIFICATION_DEEP_PRESS -> "deep_press"
        // Touchpad gesture classifications (two-finger/multi-finger swipe, pinch)
        // are reported by number to avoid referencing SystemApi/hidden constants.
        3 -> "two_finger_swipe"
        4 -> "multi_finger_swipe"
        5 -> "pinch"
        else -> "class_$c"
    }

    /** Decompose an input-source bitmask into readable source names. */
    fun source(source: Int): String {
        val parts = buildList {
            if (source and InputDevice.SOURCE_TOUCHSCREEN == InputDevice.SOURCE_TOUCHSCREEN) add("touchscreen")
            if (source and InputDevice.SOURCE_STYLUS == InputDevice.SOURCE_STYLUS) add("stylus")
            if (source and InputDevice.SOURCE_MOUSE == InputDevice.SOURCE_MOUSE) add("mouse")
            if (source and InputDevice.SOURCE_TOUCHPAD == InputDevice.SOURCE_TOUCHPAD) add("touchpad")
            if (source and InputDevice.SOURCE_TRACKBALL == InputDevice.SOURCE_TRACKBALL) add("trackball")
            if (source and InputDevice.SOURCE_MOUSE_RELATIVE == InputDevice.SOURCE_MOUSE_RELATIVE) add("mouse_relative")
            if (source and InputDevice.SOURCE_JOYSTICK == InputDevice.SOURCE_JOYSTICK) add("joystick")
            if (source and InputDevice.SOURCE_TOUCH_NAVIGATION == InputDevice.SOURCE_TOUCH_NAVIGATION) add("touch_navigation")
        }
        return if (parts.isEmpty()) "0x%08x".format(source) else parts.joinToString("|")
    }
}

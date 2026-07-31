package com.maxtouch.logger.capture

import android.os.Build
import android.view.InputDevice
import android.view.MotionEvent
import java.util.concurrent.atomic.AtomicLong

/**
 * Converts a delivered [MotionEvent] into the maximum-fidelity set of
 * [EventSample]s and serializes them to JSONL / CSV.
 *
 * A single delivered MotionEvent is often a *batch* of several hardware
 * samples: the "current" sample plus [MotionEvent.getHistorySize] earlier ones
 * that arrived between frames. Expanding the batch is what makes the recording
 * "maximum real-time data" rather than one point per frame.
 */
class MotionEventCapture {

    private val seq = AtomicLong(0L)
    private val deviceNameCache = HashMap<Int, String>()

    fun resetSequence() = seq.set(0L)

    fun currentSeq(): Long = seq.get()

    private fun deviceName(deviceId: Int): String =
        deviceNameCache.getOrPut(deviceId) {
            runCatching { InputDevice.getDevice(deviceId)?.name }.getOrNull() ?: "device_$deviceId"
        }

    /** Extra (non-primary) axes probed on every pointer; only non-zero ones are kept. */
    private data class AxisRef(val name: String, val axis: Int)

    private val extraAxes: List<AxisRef> = buildList {
        add(AxisRef("hscroll", MotionEvent.AXIS_HSCROLL))
        add(AxisRef("vscroll", MotionEvent.AXIS_VSCROLL))
        add(AxisRef("scroll", MotionEvent.AXIS_SCROLL))
        add(AxisRef("relative_x", MotionEvent.AXIS_RELATIVE_X))
        add(AxisRef("relative_y", MotionEvent.AXIS_RELATIVE_Y))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(AxisRef("gesture_x_offset", MotionEvent.AXIS_GESTURE_X_OFFSET))
            add(AxisRef("gesture_y_offset", MotionEvent.AXIS_GESTURE_Y_OFFSET))
            add(AxisRef("gesture_scroll_x_distance", MotionEvent.AXIS_GESTURE_SCROLL_X_DISTANCE))
            add(AxisRef("gesture_scroll_y_distance", MotionEvent.AXIS_GESTURE_SCROLL_Y_DISTANCE))
            add(AxisRef("gesture_pinch_scale_factor", MotionEvent.AXIS_GESTURE_PINCH_SCALE_FACTOR))
        }
    }

    /**
     * Expand a MotionEvent into one [EventSample] per hardware sample.
     *
     * @param captureHistory when false, only the current (most recent) sample is
     *   emitted; when true (default) every batched historical sample is emitted.
     */
    fun expand(event: MotionEvent, captureHistory: Boolean = true): List<EventSample> {
        val wallClock = System.currentTimeMillis()
        val pointerCount = event.pointerCount
        val historySize = if (captureHistory) event.historySize else 0

        // The (rawX - x) window offset is constant within one event, so it can be
        // reconstructed for historical samples (which have no historical-raw API).
        val offX = FloatArray(pointerCount)
        val offY = FloatArray(pointerCount)
        for (i in 0 until pointerCount) {
            offX[i] = event.getRawX(i) - event.getX(i)
            offY[i] = event.getRawY(i) - event.getY(i)
        }

        val out = ArrayList<EventSample>(historySize + 1)
        for (h in 0 until historySize) {
            out += buildSample(event, wallClock, pointerCount, offX, offY, historical = true, pos = h)
        }
        out += buildSample(event, wallClock, pointerCount, offX, offY, historical = false, pos = -1)
        return out
    }

    private fun buildSample(
        event: MotionEvent,
        wallClock: Long,
        pointerCount: Int,
        offX: FloatArray,
        offY: FloatArray,
        historical: Boolean,
        pos: Int,
    ): EventSample {
        val pointers = ArrayList<PointerSample>(pointerCount)
        for (i in 0 until pointerCount) {
            val x = if (historical) event.getHistoricalX(i, pos) else event.getX(i)
            val y = if (historical) event.getHistoricalY(i, pos) else event.getY(i)

            val extras = LinkedHashMap<String, Float>()
            for (a in extraAxes) {
                val v = if (historical) event.getHistoricalAxisValue(a.axis, i, pos)
                else event.getAxisValue(a.axis, i)
                if (v != 0f) extras[a.name] = v
            }

            pointers += PointerSample(
                pointerId = event.getPointerId(i),
                toolType = event.getToolType(i),
                x = x,
                y = y,
                rawX = x + offX[i],
                rawY = y + offY[i],
                pressure = axis(event, MotionEvent.AXIS_PRESSURE, i, historical, pos),
                size = axis(event, MotionEvent.AXIS_SIZE, i, historical, pos),
                touchMajor = axis(event, MotionEvent.AXIS_TOUCH_MAJOR, i, historical, pos),
                touchMinor = axis(event, MotionEvent.AXIS_TOUCH_MINOR, i, historical, pos),
                toolMajor = axis(event, MotionEvent.AXIS_TOOL_MAJOR, i, historical, pos),
                toolMinor = axis(event, MotionEvent.AXIS_TOOL_MINOR, i, historical, pos),
                orientation = axis(event, MotionEvent.AXIS_ORIENTATION, i, historical, pos),
                tilt = axis(event, MotionEvent.AXIS_TILT, i, historical, pos),
                distance = axis(event, MotionEvent.AXIS_DISTANCE, i, historical, pos),
                extraAxes = extras,
            )
        }

        val eventTimeMs = if (historical) event.getHistoricalEventTime(pos) else event.eventTime
        val eventTimeNanos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            if (historical) event.getHistoricalEventTimeNanos(pos) else event.eventTimeNanos
        } else {
            eventTimeMs * 1_000_000L
        }

        return EventSample(
            seq = seq.getAndIncrement(),
            wallClockMs = wallClock,
            eventTimeMs = eventTimeMs,
            eventTimeNanos = eventTimeNanos,
            downTimeMs = event.downTime,
            isHistorical = historical,
            historyIndex = pos,
            action = MotionEvent.actionToString(event.action),
            actionMasked = event.actionMasked,
            actionIndex = event.actionIndex,
            pointerCount = pointerCount,
            deviceId = event.deviceId,
            deviceName = deviceName(event.deviceId),
            source = event.source,
            sourceName = MotionNames.source(event.source),
            metaState = event.metaState,
            buttonState = event.buttonState,
            flags = event.flags,
            edgeFlags = event.edgeFlags,
            classification = event.classification,
            classificationName = MotionNames.classification(event.classification),
            xPrecision = event.xPrecision,
            yPrecision = event.yPrecision,
            pointers = pointers,
        )
    }

    private fun axis(event: MotionEvent, axis: Int, i: Int, historical: Boolean, pos: Int): Float =
        if (historical) event.getHistoricalAxisValue(axis, i, pos) else event.getAxisValue(axis, i)

    // ---- Serialization -------------------------------------------------------

    /** Append one compact JSON object per line (JSONL) for [sample]. */
    fun appendJsonl(sb: StringBuilder, sample: EventSample) {
        sb.append('{')
        sb.jsonNum("seq", sample.seq).c()
        sb.jsonNum("wall_ms", sample.wallClockMs).c()
        sb.jsonNum("event_ms", sample.eventTimeMs).c()
        sb.jsonNum("event_ns", sample.eventTimeNanos).c()
        sb.jsonNum("down_ms", sample.downTimeMs).c()
        sb.jsonBool("historical", sample.isHistorical).c()
        sb.jsonStr("action", sample.action).c()
        sb.jsonNum("action_index", sample.actionIndex.toLong()).c()
        sb.jsonNum("pointer_count", sample.pointerCount.toLong()).c()
        sb.jsonNum("device_id", sample.deviceId.toLong()).c()
        sb.jsonStr("device", sample.deviceName).c()
        sb.jsonStr("source", sample.sourceName).c()
        sb.jsonHex("button_state", sample.buttonState).c()
        sb.jsonHex("meta_state", sample.metaState).c()
        sb.jsonHex("flags", sample.flags).c()
        sb.jsonHex("edge_flags", sample.edgeFlags).c()
        sb.jsonStr("classification", sample.classificationName).c()
        sb.jsonNum("x_precision", sample.xPrecision).c()
        sb.jsonNum("y_precision", sample.yPrecision).c()
        sb.append("\"pointers\":[")
        sample.pointers.forEachIndexed { idx, p ->
            if (idx > 0) sb.append(',')
            appendPointerJson(sb, p)
        }
        sb.append("]}")
    }

    private fun appendPointerJson(sb: StringBuilder, p: PointerSample) {
        sb.append('{')
        sb.jsonNum("id", p.pointerId.toLong()).c()
        sb.jsonStr("tool", MotionNames.toolType(p.toolType)).c()
        sb.jsonNum("x", p.x).c()
        sb.jsonNum("y", p.y).c()
        sb.jsonNum("raw_x", p.rawX).c()
        sb.jsonNum("raw_y", p.rawY).c()
        sb.jsonNum("pressure", p.pressure).c()
        sb.jsonNum("size", p.size).c()
        sb.jsonNum("touch_major", p.touchMajor).c()
        sb.jsonNum("touch_minor", p.touchMinor).c()
        sb.jsonNum("tool_major", p.toolMajor).c()
        sb.jsonNum("tool_minor", p.toolMinor).c()
        sb.jsonNum("orientation", p.orientation).c()
        sb.jsonNum("tilt", p.tilt)
        if (p.distance != 0f) {
            sb.c(); sb.jsonNum("distance", p.distance)
        }
        if (p.extraAxes.isNotEmpty()) {
            sb.c().append("\"axes\":{")
            var first = true
            for ((k, v) in p.extraAxes) {
                if (!first) sb.append(','); first = false
                sb.jsonNum(k, v)
            }
            sb.append('}')
        }
        sb.append('}')
    }

    /** Emit one CSV row per pointer for [sample]. */
    fun appendCsv(sb: StringBuilder, sample: EventSample) {
        for (p in sample.pointers) {
            sb.append(sample.seq).append(',')
                .append(sample.wallClockMs).append(',')
                .append(sample.eventTimeMs).append(',')
                .append(sample.eventTimeNanos).append(',')
                .append(sample.downTimeMs).append(',')
                .append(if (sample.isHistorical) 1 else 0).append(',')
                .append(csvEscape(sample.action)).append(',')
                .append(sample.pointerCount).append(',')
                .append(sample.deviceId).append(',')
                .append(csvEscape(sample.deviceName)).append(',')
                .append(csvEscape(sample.sourceName)).append(',')
                .append(p.pointerId).append(',')
                .append(csvEscape(MotionNames.toolType(p.toolType))).append(',')
                .append(p.x).append(',')
                .append(p.y).append(',')
                .append(p.rawX).append(',')
                .append(p.rawY).append(',')
                .append(p.pressure).append(',')
                .append(p.size).append(',')
                .append(p.touchMajor).append(',')
                .append(p.touchMinor).append(',')
                .append(p.toolMajor).append(',')
                .append(p.toolMinor).append(',')
                .append(p.orientation).append(',')
                .append(p.tilt).append(',')
                .append(p.distance).append(',')
                .append("0x%08x".format(sample.buttonState)).append(',')
                .append("0x%08x".format(sample.metaState)).append(',')
                .append(csvEscape(sample.classificationName))
                .append('\n')
        }
    }

    companion object {
        const val CSV_HEADER =
            "seq,wall_ms,event_ms,event_ns,down_ms,historical,action,pointer_count," +
                "device_id,device,source,pointer_id,tool,x,y,raw_x,raw_y," +
                "pressure,size,touch_major,touch_minor,tool_major,tool_minor,orientation," +
                "tilt,distance,button_state,meta_state,classification\n"

        private fun csvEscape(s: String): String =
            if (s.indexOf(',') >= 0 || s.indexOf('"') >= 0 || s.indexOf('\n') >= 0) {
                "\"" + s.replace("\"", "\"\"") + "\""
            } else {
                s
            }
    }
}

// ---- Tiny JSON append helpers (allocation-light, no reflection) -------------

private fun StringBuilder.c(): StringBuilder = append(',')

private fun StringBuilder.jsonKey(key: String): StringBuilder =
    append('"').append(key).append("\":")

private fun StringBuilder.jsonStr(key: String, value: String): StringBuilder {
    jsonKey(key).append('"')
    for (ch in value) {
        when (ch) {
            '"' -> append("\\\"")
            '\\' -> append("\\\\")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else -> if (ch < ' ') append("\\u%04x".format(ch.code)) else append(ch)
        }
    }
    return append('"')
}

private fun StringBuilder.jsonNum(key: String, value: Long): StringBuilder =
    jsonKey(key).append(value)

private fun StringBuilder.jsonNum(key: String, value: Float): StringBuilder {
    jsonKey(key)
    if (value.isFinite()) append(value) else append("null")
    return this
}

private fun StringBuilder.jsonBool(key: String, value: Boolean): StringBuilder =
    jsonKey(key).append(if (value) "true" else "false")

private fun StringBuilder.jsonHex(key: String, value: Int): StringBuilder =
    jsonKey(key).append('"').append("0x%08x".format(value)).append('"')

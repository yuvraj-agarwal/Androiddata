package com.touchlab.analytics.export

import com.google.gson.GsonBuilder
import com.touchlab.analytics.model.AnalyticsSnapshot
import com.touchlab.analytics.model.GestureEvent
import com.touchlab.analytics.model.GestureType
import com.touchlab.analytics.model.HeatmapCell
import com.touchlab.analytics.model.SessionSummary
import com.touchlab.analytics.model.TouchPoint
import kotlin.math.max

object AnalyticsExporter {
    private val gson = GsonBuilder().setPrettyPrinting().create()

    fun toJson(snapshot: AnalyticsSnapshot): String = gson.toJson(snapshot)

    fun touchesToCsv(points: List<TouchPoint>): String {
        val header = "id,sessionId,screenName,pointerId,action,x,y,rawX,rawY,pressure,size,orientation,toolType,timestampMs,durationMs"
        val rows = points.joinToString("\n") { p ->
            listOf(
                p.id, p.sessionId, p.screenName, p.pointerId, p.action,
                p.x, p.y, p.rawX, p.rawY, p.pressure, p.size, p.orientation,
                p.toolType, p.timestampMs, p.durationMs
            ).joinToString(",")
        }
        return "$header\n$rows"
    }

    fun gesturesToCsv(gestures: List<GestureEvent>): String {
        val header = "id,sessionId,screenName,type,startX,startY,endX,endY,distancePx,durationMs,timestampMs"
        val rows = gestures.joinToString("\n") { g ->
            listOf(
                g.id, g.sessionId, g.screenName, g.type,
                g.startX, g.startY, g.endX, g.endY,
                g.distancePx, g.durationMs, g.timestampMs
            ).joinToString(",")
        }
        return "$header\n$rows"
    }
}

object HeatmapBuilder {
    fun build(
        points: List<TouchPoint>,
        gridCols: Int = 24,
        gridRows: Int = 40,
        screenWidthPx: Int,
        screenHeightPx: Int
    ): List<HeatmapCell> {
        if (points.isEmpty() || screenWidthPx <= 0 || screenHeightPx <= 0) return emptyList()
        val width = max(1, screenWidthPx)
        val height = max(1, screenHeightPx)
        val buckets = IntArray(gridCols * gridRows)
        var maxCount = 0
        for (p in points) {
            if (p.action.name !in setOf("DOWN", "UP", "MOVE", "POINTER_DOWN", "POINTER_UP")) continue
            val gx = ((p.x / width) * gridCols).toInt().coerceIn(0, gridCols - 1)
            val gy = ((p.y / height) * gridRows).toInt().coerceIn(0, gridRows - 1)
            val idx = gy * gridCols + gx
            buckets[idx] += 1
            if (buckets[idx] > maxCount) maxCount = buckets[idx]
        }
        if (maxCount == 0) return emptyList()
        val cells = ArrayList<HeatmapCell>()
        for (gy in 0 until gridRows) {
            for (gx in 0 until gridCols) {
                val count = buckets[gy * gridCols + gx]
                if (count == 0) continue
                cells += HeatmapCell(
                    gridX = gx,
                    gridY = gy,
                    count = count,
                    intensity = count.toFloat() / maxCount.toFloat()
                )
            }
        }
        return cells
    }
}

object SessionSummarizer {
    fun summarize(
        sessionId: String,
        durationMs: Long,
        touchCount: Int,
        gestures: List<GestureEvent>,
        uniqueScreens: Int
    ): SessionSummary {
        return SessionSummary(
            sessionId = sessionId,
            durationMs = durationMs,
            touchCount = touchCount,
            gestureCount = gestures.size,
            uniqueScreens = uniqueScreens,
            taps = gestures.count { it.type == GestureType.TAP || it.type == GestureType.DOUBLE_TAP },
            swipes = gestures.count { it.type == GestureType.SWIPE || it.type == GestureType.FLING },
            longPresses = gestures.count { it.type == GestureType.LONG_PRESS }
        )
    }
}

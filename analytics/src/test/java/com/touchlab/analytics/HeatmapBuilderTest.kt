package com.touchlab.analytics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import com.touchlab.analytics.export.HeatmapBuilder
import com.touchlab.analytics.model.ToolType
import com.touchlab.analytics.model.TouchAction
import com.touchlab.analytics.model.TouchPoint

class HeatmapBuilderTest {
    @Test
    fun buildsIntensityRelativeToMaxBucket() {
        val points = listOf(
            touch(10f, 10f),
            touch(12f, 10f),
            touch(100f, 200f)
        )
        val cells = HeatmapBuilder.build(
            points = points,
            gridCols = 10,
            gridRows = 10,
            screenWidthPx = 200,
            screenHeightPx = 400
        )
        assertTrue(cells.isNotEmpty())
        assertEquals(1f, cells.maxOf { it.intensity })
        assertTrue(cells.any { it.count >= 2 })
    }

    private fun touch(x: Float, y: Float) = TouchPoint(
        sessionId = "s",
        screenName = "demo",
        pointerId = 0,
        action = TouchAction.DOWN,
        x = x,
        y = y,
        rawX = x,
        rawY = y,
        pressure = 1f,
        size = 0.1f,
        orientation = 0f,
        toolType = ToolType.FINGER,
        timestampMs = 1L
    )
}

package com.touchlab.analytics.export

import com.touchlab.analytics.model.GestureEvent
import com.touchlab.analytics.model.GestureType
import org.junit.Assert.assertEquals
import org.junit.Test

class SessionSummarizerTest {
    @Test
    fun countsGestureBuckets() {
        val gestures = listOf(
            gesture(GestureType.TAP),
            gesture(GestureType.DOUBLE_TAP),
            gesture(GestureType.SWIPE),
            gesture(GestureType.FLING),
            gesture(GestureType.LONG_PRESS)
        )
        val summary = SessionSummarizer.summarize(
            sessionId = "abc",
            durationMs = 5_000,
            touchCount = 12,
            gestures = gestures,
            uniqueScreens = 2
        )
        assertEquals(2, summary.taps)
        assertEquals(2, summary.swipes)
        assertEquals(1, summary.longPresses)
        assertEquals(5, summary.gestureCount)
        assertEquals(12, summary.touchCount)
    }

    private fun gesture(type: GestureType) = GestureEvent(
        sessionId = "abc",
        screenName = "home",
        type = type,
        startX = 0f,
        startY = 0f,
        endX = 10f,
        endY = 10f,
        distancePx = 14f,
        durationMs = 40,
        timestampMs = 1L
    )
}

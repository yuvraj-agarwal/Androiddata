package com.pulselab.collector.util

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatDurationTest {
    @Test
    fun formatsMinutesAndSeconds() {
        assertEquals("0:05", formatDuration(5_000))
        assertEquals("1:01", formatDuration(61_000))
        assertEquals("12:00", formatDuration(720_000))
    }
}

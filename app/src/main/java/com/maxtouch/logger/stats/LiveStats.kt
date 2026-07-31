package com.maxtouch.logger.stats

/** Lightweight per-pointer snapshot for the live on-screen visualizer. */
data class PointerViz(
    val id: Int,
    val x: Float,
    val y: Float,
    val pressure: Float,
    val tool: String,
)

/**
 * Immutable snapshot of everything the UI renders. Published at a fixed cadence
 * (a few times per second) rather than per input sample, so a 300 Hz digitizer
 * never drives 300 recompositions per second.
 */
data class LiveSnapshot(
    val serviceConnected: Boolean = false,
    val capturing: Boolean = false,
    val sessionStartMs: Long? = null,
    val totalEvents: Long = 0,
    val totalSamples: Long = 0,
    val totalPointerRows: Long = 0,
    val eventsPerSec: Double = 0.0,
    val samplesPerSec: Double = 0.0,
    val peakSamplesPerSec: Double = 0.0,
    val activePointers: List<PointerViz> = emptyList(),
    val lastAction: String = "—",
    val lastDeviceName: String = "—",
    val lastSource: String = "—",
    val displayWidthPx: Int = 0,
    val displayHeightPx: Int = 0,
    val bytesWritten: Long = 0,
    val bytesOnDisk: Long = 0,
    val droppedSamples: Long = 0,
    val currentFile: String? = null,
    val rootActive: Boolean = false,
    val rootLines: Long = 0,
)

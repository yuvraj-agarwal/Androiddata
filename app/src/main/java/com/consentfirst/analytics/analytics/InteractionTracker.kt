package com.consentfirst.analytics.analytics

import com.consentfirst.analytics.data.InteractionDao
import com.consentfirst.analytics.data.InteractionEvent
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Records interaction samples — but only ever when [consentGranted] returns true.
 *
 * The consent check happens on every single record call, not once at startup, so
 * that revoking consent stops collection immediately with no restart required.
 */
class InteractionTracker(
    private val dao: InteractionDao,
    private val scope: CoroutineScope,
    private val consentGranted: () -> Boolean
) {
    /** Random per-session identifier, regenerated each process start. */
    private val sessionId: String = UUID.randomUUID().toString()

    enum class Gesture { TAP, LONG_PRESS, SWIPE, SCROLL }

    /**
     * @param xNormalized 0..1 position within the tracked surface
     * @param yNormalized 0..1 position within the tracked surface
     */
    fun record(
        screen: String,
        gesture: Gesture,
        xNormalized: Float,
        yNormalized: Float
    ) {
        // Hard gate: no consent, no collection. Nothing is buffered either.
        if (!consentGranted()) return

        val event = InteractionEvent(
            sessionId = sessionId,
            screen = screen,
            gestureType = gesture.name,
            xNormalized = xNormalized.coerceIn(0f, 1f),
            yNormalized = yNormalized.coerceIn(0f, 1f),
            // Truncate to the minute so we never keep millisecond-precise timing.
            timestampMinute = (System.currentTimeMillis() / 60_000L) * 60_000L
        )
        scope.launch { dao.insert(event) }
    }
}

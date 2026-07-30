package com.consentfirst.analytics.analytics

import com.consentfirst.analytics.data.InteractionEvent

/**
 * Serializes collected events to CSV so the user can see exactly what was
 * stored before deciding to share or delete it. Export is always user-initiated
 * and goes through the system share sheet — the app never uploads anything.
 */
object AnalyticsExporter {

    fun toCsv(events: List<InteractionEvent>): String {
        val header = "sessionId,screen,gestureType,xNormalized,yNormalized,timestampMinute"
        if (events.isEmpty()) return header + "\n"
        return buildString {
            appendLine(header)
            events.forEach { e ->
                appendLine(
                    listOf(
                        e.sessionId,
                        e.screen,
                        e.gestureType,
                        e.xNormalized.toString(),
                        e.yNormalized.toString(),
                        e.timestampMinute.toString()
                    ).joinToString(",")
                )
            }
        }
    }
}

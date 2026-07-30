package com.consentfirst.analytics.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A single interaction sample.
 *
 * By design this record captures only coarse, non-identifying signals:
 *  - where on the screen a gesture happened (normalized 0..1 so it is
 *    resolution-independent and not tied to a specific device),
 *  - what kind of gesture it was,
 *  - a semantic screen label (e.g. "dashboard"), never the actual content
 *    the user typed or read,
 *  - a coarse timestamp.
 *
 * It deliberately does NOT store: text input, clipboard, view text, keystrokes,
 * account identifiers, advertising IDs, IMEI, or anything that can single out a
 * person. The [sessionId] is a random per-session UUID that is not persisted
 * across reinstalls and is not linked to any account.
 */
@Entity(tableName = "interaction_events")
data class InteractionEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,

    /** Random UUID generated per app session. Not tied to any identity. */
    val sessionId: String,

    /** Semantic screen name, e.g. "dashboard". Never free-form user content. */
    val screen: String,

    /** One of TAP, LONG_PRESS, SWIPE, SCROLL. */
    val gestureType: String,

    /** Normalized 0..1 horizontal position of the gesture. */
    val xNormalized: Float,

    /** Normalized 0..1 vertical position of the gesture. */
    val yNormalized: Float,

    /** Epoch millis, truncated to the minute to reduce timing precision. */
    val timestampMinute: Long
)

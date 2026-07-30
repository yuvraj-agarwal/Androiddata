package com.touchlab.analytics.model

/**
 * A single touch / pointer sample captured during consented research sessions.
 *
 * Coordinates are in screen pixels relative to the instrumented view.
 * Pressure and size are platform-reported (may be 0/1 on devices without sensors).
 */
data class TouchPoint(
    val id: Long = 0,
    val sessionId: String,
    val screenName: String,
    val pointerId: Int,
    val action: TouchAction,
    val x: Float,
    val y: Float,
    val rawX: Float,
    val rawY: Float,
    val pressure: Float,
    val size: Float,
    val orientation: Float,
    val toolType: ToolType,
    val timestampMs: Long,
    val durationMs: Long = 0
)

enum class TouchAction {
    DOWN,
    MOVE,
    UP,
    CANCEL,
    POINTER_DOWN,
    POINTER_UP
}

enum class ToolType {
    FINGER,
    STYLUS,
    MOUSE,
    ERASER,
    UNKNOWN
}

data class GestureEvent(
    val id: Long = 0,
    val sessionId: String,
    val screenName: String,
    val type: GestureType,
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val distancePx: Float,
    val durationMs: Long,
    val timestampMs: Long
)

enum class GestureType {
    TAP,
    DOUBLE_TAP,
    LONG_PRESS,
    SWIPE,
    FLING,
    SCROLL,
    PINCH
}

data class ResearchSession(
    val sessionId: String,
    val startedAtMs: Long,
    val endedAtMs: Long? = null,
    val appVersion: String,
    val screenWidthPx: Int,
    val screenHeightPx: Int,
    val densityDpi: Int,
    val touchCount: Int = 0,
    val gestureCount: Int = 0
)

/**
 * Non-identifying device context useful for UX research segmentation.
 * Does not include IMEI, phone number, accounts, or advertising IDs.
 */
data class DeviceContext(
    val manufacturer: String,
    val model: String,
    val brand: String,
    val androidVersion: String,
    val sdkInt: Int,
    val locale: String,
    val timezone: String,
    val screenWidthPx: Int,
    val screenHeightPx: Int,
    val densityDpi: Int,
    val isTablet: Boolean,
    val navigationMode: String
)

data class ScreenVisit(
    val id: Long = 0,
    val sessionId: String,
    val screenName: String,
    val enteredAtMs: Long,
    val exitedAtMs: Long? = null,
    val interactionCount: Int = 0
)

data class AnalyticsSnapshot(
    val generatedAtMs: Long,
    val consent: ConsentSnapshot,
    val device: DeviceContext,
    val sessions: List<ResearchSession>,
    val touchPoints: List<TouchPoint>,
    val gestures: List<GestureEvent>,
    val screenVisits: List<ScreenVisit>
)

data class ConsentSnapshot(
    val researchConsentGranted: Boolean,
    val touchCaptureEnabled: Boolean,
    val gestureCaptureEnabled: Boolean,
    val deviceContextEnabled: Boolean,
    val consentedAtMs: Long?,
    val policyVersion: String
)

data class HeatmapCell(
    val gridX: Int,
    val gridY: Int,
    val count: Int,
    val intensity: Float
)

data class SessionSummary(
    val sessionId: String,
    val durationMs: Long,
    val touchCount: Int,
    val gestureCount: Int,
    val uniqueScreens: Int,
    val taps: Int,
    val swipes: Int,
    val longPresses: Int
)

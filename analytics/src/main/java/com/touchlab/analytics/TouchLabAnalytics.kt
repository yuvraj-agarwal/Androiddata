package com.touchlab.analytics

import android.content.Context
import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.room.Room
import com.touchlab.analytics.capture.TouchCaptureEngine
import com.touchlab.analytics.consent.ConsentManager
import com.touchlab.analytics.device.DeviceContextCollector
import com.touchlab.analytics.export.AnalyticsExporter
import com.touchlab.analytics.export.HeatmapBuilder
import com.touchlab.analytics.export.SessionSummarizer
import com.touchlab.analytics.model.AnalyticsSnapshot
import com.touchlab.analytics.model.ConsentSnapshot
import com.touchlab.analytics.model.DeviceContext
import com.touchlab.analytics.model.GestureEvent
import com.touchlab.analytics.model.HeatmapCell
import com.touchlab.analytics.model.ResearchSession
import com.touchlab.analytics.model.SessionSummary
import com.touchlab.analytics.model.TouchPoint
import com.touchlab.analytics.session.SessionManager
import com.touchlab.analytics.session.toModel
import com.touchlab.analytics.storage.AnalyticsDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * TouchLab Analytics — consent-first UX research SDK for Android.
 *
 * Collects touch points, gestures, screen visits, and non-identifying device context
 * only after the participant explicitly opts in. Designed for product research, not surveillance.
 */
class TouchLabAnalytics private constructor(
    private val appContext: Context,
    private val db: AnalyticsDatabase,
    val consent: ConsentManager,
    private val sessions: SessionManager,
    private val engine: TouchCaptureEngine,
    private val scope: CoroutineScope
) {

    val consentFlow: Flow<ConsentSnapshot> = consent.consentFlow

    fun startSession(appVersion: String) {
        scope.launch {
            val consentState = consent.consentFlow.first()
            if (!consentState.researchConsentGranted) return@launch
            val device = DeviceContextCollector.collect(appContext)
            sessions.startSession(
                appVersion = appVersion,
                screenWidthPx = device.screenWidthPx,
                screenHeightPx = device.screenHeightPx,
                densityDpi = device.densityDpi
            )
        }
    }

    fun endSession() {
        scope.launch { sessions.endSession() }
    }

    fun trackScreen(screenName: String) {
        scope.launch {
            val consentState = consent.consentFlow.first()
            if (!consentState.researchConsentGranted) return@launch
            sessions.openScreen(screenName)
        }
    }

    /**
     * Feed a MotionEvent from an instrumented view / Compose pointer interceptor.
     * Returns true when the event was accepted for research capture (does not consume UI events).
     */
    fun onTouchEvent(event: MotionEvent): Boolean {
        val sessionId = sessions.sessionId ?: return false
        scope.launch {
            val consentState = consent.consentFlow.first()
            if (!consentState.researchConsentGranted) return@launch
            if (!consentState.touchCaptureEnabled && !consentState.gestureCaptureEnabled) return@launch

            val result = engine.onMotionEvent(event, sessionId, sessions.screenName)
            if (consentState.touchCaptureEnabled) {
                sessions.persistTouches(result.touches)
            }
            if (consentState.gestureCaptureEnabled) {
                sessions.persistGestures(result.gestures)
            }
        }
        return true
    }

    suspend fun grantConsent(
        touch: Boolean = true,
        gestures: Boolean = true,
        device: Boolean = true
    ) {
        consent.grantConsent(touch = touch, gestures = gestures, device = device)
    }

    suspend fun updateConsentToggles(
        touch: Boolean? = null,
        gestures: Boolean? = null,
        device: Boolean? = null
    ) {
        consent.updateToggles(touch, gestures, device)
    }

    suspend fun revokeConsentAndErase() {
        sessions.clearAllData()
        engine.reset()
        consent.revokeAll()
    }

    suspend fun eraseCollectedData() {
        sessions.clearAllData()
        engine.reset()
    }

    suspend fun snapshot(): AnalyticsSnapshot = withContext(Dispatchers.IO) {
        val consentState = consent.consentFlow.first()
        val device = if (consentState.deviceContextEnabled) {
            DeviceContextCollector.collect(appContext)
        } else {
            DeviceContext(
                manufacturer = "redacted",
                model = "redacted",
                brand = "redacted",
                androidVersion = "redacted",
                sdkInt = 0,
                locale = "redacted",
                timezone = "redacted",
                screenWidthPx = 0,
                screenHeightPx = 0,
                densityDpi = 0,
                isTablet = false,
                navigationMode = "redacted"
            )
        }
        AnalyticsSnapshot(
            generatedAtMs = System.currentTimeMillis(),
            consent = consentState,
            device = device,
            sessions = db.dao().allSessions().map { it.toModel() },
            touchPoints = db.dao().allTouches().map { it.toModel() },
            gestures = db.dao().allGestures().map { it.toModel() },
            screenVisits = db.dao().allScreenVisits().map { it.toModel() }
        )
    }

    suspend fun exportJson(): String = AnalyticsExporter.toJson(snapshot())

    suspend fun exportTouchesCsv(): String =
        AnalyticsExporter.touchesToCsv(db.dao().allTouches().map { it.toModel() })

    suspend fun exportGesturesCsv(): String =
        AnalyticsExporter.gesturesToCsv(db.dao().allGestures().map { it.toModel() })

    suspend fun heatmap(
        sessionId: String? = null,
        gridCols: Int = 24,
        gridRows: Int = 40
    ): List<HeatmapCell> = withContext(Dispatchers.IO) {
        val points = if (sessionId == null) {
            db.dao().allTouches().map { it.toModel() }
        } else {
            db.dao().touchesForSession(sessionId).map { it.toModel() }
        }
        val session = sessionId?.let { db.dao().session(it)?.toModel() }
            ?: db.dao().allSessions().firstOrNull()?.toModel()
        val width = session?.screenWidthPx ?: DeviceContextCollector.collect(appContext).screenWidthPx
        val height = session?.screenHeightPx ?: DeviceContextCollector.collect(appContext).screenHeightPx
        HeatmapBuilder.build(points, gridCols, gridRows, width, height)
    }

    suspend fun counts(): Triple<Int, Int, Int> = withContext(Dispatchers.IO) {
        Triple(db.dao().sessionCount(), db.dao().touchCount(), db.dao().gestureCount())
    }

    suspend fun sessionSummaries(): List<SessionSummary> = withContext(Dispatchers.IO) {
        db.dao().allSessions().map { entity ->
            val gestures = db.dao().gesturesForSession(entity.sessionId).map { it.toModel() }
            val screens = db.dao().uniqueScreensForSession(entity.sessionId)
            val duration = (entity.endedAtMs ?: System.currentTimeMillis()) - entity.startedAtMs
            SessionSummarizer.summarize(
                sessionId = entity.sessionId,
                durationMs = duration,
                touchCount = entity.touchCount,
                gestures = gestures,
                uniqueScreens = screens
            )
        }
    }

    suspend fun recentTouches(limit: Int = 50): List<TouchPoint> = withContext(Dispatchers.IO) {
        db.dao().allTouches().map { it.toModel() }.takeLast(limit).reversed()
    }

    suspend fun recentGestures(limit: Int = 50): List<GestureEvent> = withContext(Dispatchers.IO) {
        db.dao().allGestures().map { it.toModel() }.takeLast(limit).reversed()
    }

    suspend fun sessions(): List<ResearchSession> = withContext(Dispatchers.IO) {
        db.dao().allSessions().map { it.toModel() }
    }

    companion object {
        @Volatile
        private var instance: TouchLabAnalytics? = null

        fun getInstance(context: Context): TouchLabAnalytics {
            return instance ?: synchronized(this) {
                instance ?: create(context.applicationContext).also { instance = it }
            }
        }

        private fun create(context: Context): TouchLabAnalytics {
            val db = Room.databaseBuilder(
                context,
                AnalyticsDatabase::class.java,
                "touchlab_analytics.db"
            ).fallbackToDestructiveMigration().build()
            val consent = ConsentManager(context)
            val sessions = SessionManager(db.dao())
            val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
            val engine = TouchCaptureEngine(touchSlopPx = touchSlop)
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            return TouchLabAnalytics(context, db, consent, sessions, engine, scope)
        }
    }
}

package com.touchlab.analytics.session

import com.touchlab.analytics.model.GestureEvent
import com.touchlab.analytics.model.ResearchSession
import com.touchlab.analytics.model.ScreenVisit
import com.touchlab.analytics.model.TouchPoint
import com.touchlab.analytics.storage.AnalyticsDao
import com.touchlab.analytics.storage.GestureEntity
import com.touchlab.analytics.storage.ScreenVisitEntity
import com.touchlab.analytics.storage.SessionEntity
import com.touchlab.analytics.storage.TouchPointEntity
import java.util.UUID
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class SessionManager(
    private val dao: AnalyticsDao
) {
    private val mutex = Mutex()
    private var activeSessionId: String? = null
    private var currentScreen: String? = null
    private var currentVisitId: Long? = null
    private var touchCount: Int = 0
    private var gestureCount: Int = 0
    private var screenWidthPx: Int = 0
    private var screenHeightPx: Int = 0
    private var densityDpi: Int = 0
    private var appVersion: String = "unknown"

    val sessionId: String?
        get() = activeSessionId

    val screenName: String
        get() = currentScreen ?: "unknown"

    suspend fun startSession(
        appVersion: String,
        screenWidthPx: Int,
        screenHeightPx: Int,
        densityDpi: Int
    ): String = mutex.withLock {
        endSessionLocked()
        val id = UUID.randomUUID().toString()
        this.appVersion = appVersion
        this.screenWidthPx = screenWidthPx
        this.screenHeightPx = screenHeightPx
        this.densityDpi = densityDpi
        touchCount = 0
        gestureCount = 0
        activeSessionId = id
        dao.insertSession(
            SessionEntity(
                sessionId = id,
                startedAtMs = System.currentTimeMillis(),
                endedAtMs = null,
                appVersion = appVersion,
                screenWidthPx = screenWidthPx,
                screenHeightPx = screenHeightPx,
                densityDpi = densityDpi,
                touchCount = 0,
                gestureCount = 0
            )
        )
        id
    }

    suspend fun endSession() = mutex.withLock { endSessionLocked() }

    private suspend fun endSessionLocked() {
        val id = activeSessionId ?: return
        closeScreenLocked()
        val existing = dao.session(id) ?: return
        dao.updateSession(
            existing.copy(
                endedAtMs = System.currentTimeMillis(),
                touchCount = touchCount,
                gestureCount = gestureCount
            )
        )
        activeSessionId = null
        currentScreen = null
        currentVisitId = null
    }

    suspend fun openScreen(name: String) = mutex.withLock {
        if (activeSessionId == null) return@withLock
        if (currentScreen == name) return@withLock
        closeScreenLocked()
        currentScreen = name
        currentVisitId = dao.insertScreenVisit(
            ScreenVisitEntity(
                sessionId = activeSessionId!!,
                screenName = name,
                enteredAtMs = System.currentTimeMillis(),
                exitedAtMs = null,
                interactionCount = 0
            )
        )
    }

    private suspend fun closeScreenLocked() {
        val visitId = currentVisitId ?: return
        val visit = dao.screenVisit(visitId) ?: return
        dao.updateScreenVisit(visit.copy(exitedAtMs = System.currentTimeMillis()))
        currentVisitId = null
    }

    suspend fun persistTouches(points: List<TouchPoint>) = mutex.withLock {
        if (points.isEmpty() || activeSessionId == null) return@withLock
        dao.insertTouches(points.map { it.toEntity() })
        touchCount += points.size
        bumpInteractionLocked(points.size)
        flushSessionCountsLocked()
    }

    suspend fun persistGestures(gestures: List<GestureEvent>) = mutex.withLock {
        if (gestures.isEmpty() || activeSessionId == null) return@withLock
        gestures.forEach { dao.insertGesture(it.toEntity()) }
        gestureCount += gestures.size
        bumpInteractionLocked(gestures.size)
        flushSessionCountsLocked()
    }

    private suspend fun bumpInteractionLocked(delta: Int) {
        val visitId = currentVisitId ?: return
        val visit = dao.screenVisit(visitId) ?: return
        dao.updateScreenVisit(visit.copy(interactionCount = visit.interactionCount + delta))
    }

    private suspend fun flushSessionCountsLocked() {
        val id = activeSessionId ?: return
        val existing = dao.session(id) ?: return
        dao.updateSession(existing.copy(touchCount = touchCount, gestureCount = gestureCount))
    }

    suspend fun clearAllData() = mutex.withLock {
        endSessionLocked()
        dao.clearTouches()
        dao.clearGestures()
        dao.clearSessions()
        dao.clearScreenVisits()
    }
}

private fun TouchPoint.toEntity() = TouchPointEntity(
    sessionId = sessionId,
    screenName = screenName,
    pointerId = pointerId,
    action = action,
    x = x,
    y = y,
    rawX = rawX,
    rawY = rawY,
    pressure = pressure,
    size = size,
    orientation = orientation,
    toolType = toolType,
    timestampMs = timestampMs,
    durationMs = durationMs
)

private fun GestureEvent.toEntity() = GestureEntity(
    sessionId = sessionId,
    screenName = screenName,
    type = type,
    startX = startX,
    startY = startY,
    endX = endX,
    endY = endY,
    distancePx = distancePx,
    durationMs = durationMs,
    timestampMs = timestampMs
)

fun SessionEntity.toModel() = ResearchSession(
    sessionId = sessionId,
    startedAtMs = startedAtMs,
    endedAtMs = endedAtMs,
    appVersion = appVersion,
    screenWidthPx = screenWidthPx,
    screenHeightPx = screenHeightPx,
    densityDpi = densityDpi,
    touchCount = touchCount,
    gestureCount = gestureCount
)

fun TouchPointEntity.toModel() = TouchPoint(
    id = id,
    sessionId = sessionId,
    screenName = screenName,
    pointerId = pointerId,
    action = action,
    x = x,
    y = y,
    rawX = rawX,
    rawY = rawY,
    pressure = pressure,
    size = size,
    orientation = orientation,
    toolType = toolType,
    timestampMs = timestampMs,
    durationMs = durationMs
)

fun GestureEntity.toModel() = GestureEvent(
    id = id,
    sessionId = sessionId,
    screenName = screenName,
    type = type,
    startX = startX,
    startY = startY,
    endX = endX,
    endY = endY,
    distancePx = distancePx,
    durationMs = durationMs,
    timestampMs = timestampMs
)

fun ScreenVisitEntity.toModel() = ScreenVisit(
    id = id,
    sessionId = sessionId,
    screenName = screenName,
    enteredAtMs = enteredAtMs,
    exitedAtMs = exitedAtMs,
    interactionCount = interactionCount
)

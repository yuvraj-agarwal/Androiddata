package com.pulselab.collector.data.repo

import com.pulselab.collector.data.db.PulseDatabase
import com.pulselab.collector.data.model.DeviceSnapshot
import com.pulselab.collector.data.model.ResearchSession
import com.pulselab.collector.data.model.SensorSample
import com.pulselab.collector.data.model.SessionSummary
import com.pulselab.collector.data.model.TouchPoint
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.UUID

class ResearchRepository(private val db: PulseDatabase) {

    val sessions: Flow<List<ResearchSession>> = db.sessionDao().observeAll()

    val totals: Flow<Pair<Int, Int>> = combine(
        db.touchDao().observeTotalCount(),
        db.sensorDao().observeTotalCount()
    ) { touches, sensors -> touches to sensors }

    suspend fun startSession(
        label: String,
        screenWidthPx: Int,
        screenHeightPx: Int,
        densityDpi: Int
    ): ResearchSession {
        val session = ResearchSession(
            id = UUID.randomUUID().toString(),
            startedAt = System.currentTimeMillis(),
            label = label.ifBlank { "Session ${System.currentTimeMillis()}" },
            screenWidthPx = screenWidthPx,
            screenHeightPx = screenHeightPx,
            densityDpi = densityDpi
        )
        db.sessionDao().insert(session)
        return session
    }

    suspend fun endSession(sessionId: String) {
        val current = db.sessionDao().getById(sessionId) ?: return
        val touchCount = db.touchDao().countForSession(sessionId)
        val sensorCount = db.sensorDao().countForSession(sessionId)
        db.sessionDao().update(
            current.copy(
                endedAt = System.currentTimeMillis(),
                touchCount = touchCount,
                sensorSampleCount = sensorCount
            )
        )
    }

    suspend fun addTouch(point: TouchPoint) {
        db.touchDao().insert(point)
    }

    suspend fun addTouches(points: List<TouchPoint>) {
        if (points.isEmpty()) return
        db.touchDao().insertAll(points)
        // Counts are reconciled when the session ends; live UI uses in-memory stats.
    }

    suspend fun addSensors(samples: List<SensorSample>) {
        if (samples.isEmpty()) return
        db.sensorDao().insertAll(samples)
    }

    suspend fun saveDeviceSnapshot(snapshot: DeviceSnapshot) {
        db.deviceDao().insert(snapshot)
    }

    suspend fun getSession(id: String): ResearchSession? = db.sessionDao().getById(id)

    suspend fun touchesFor(sessionId: String): List<TouchPoint> =
        db.touchDao().forSession(sessionId)

    suspend fun sensorsFor(sessionId: String): List<SensorSample> =
        db.sensorDao().forSession(sessionId)

    suspend fun deviceFor(sessionId: String): DeviceSnapshot? =
        db.deviceDao().forSession(sessionId)

    fun observeSummaries(): Flow<List<SessionSummary>> =
        sessions.map { list ->
            list.map { session ->
                SessionSummary(
                    session = session,
                    touchCount = session.touchCount,
                    sensorCount = session.sensorSampleCount,
                    durationMs = (session.endedAt ?: System.currentTimeMillis()) - session.startedAt
                )
            }
        }

    suspend fun deleteSession(id: String) {
        db.sessionDao().delete(id)
    }

    suspend fun wipeAll() {
        db.touchDao().deleteAll()
        db.sensorDao().deleteAll()
        db.deviceDao().deleteAll()
        db.sessionDao().deleteAll()
    }
}

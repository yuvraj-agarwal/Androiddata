package com.androiddata.collector.collection

import android.content.Context
import com.androiddata.collector.consent.ConsentPreferences
import com.androiddata.collector.consent.ConsentStore
import com.androiddata.collector.data.dao.CollectorDao
import com.androiddata.collector.data.db.CollectorDatabase
import com.androiddata.collector.data.entity.GestureEventEntity
import com.androiddata.collector.data.entity.SessionEntity
import com.androiddata.collector.data.entity.TouchEventEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class CollectionRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dao: CollectorDao = CollectorDatabase.get(appContext).collectorDao()
    private val consentStore = ConsentStore(appContext)
    private val sensorCollector = SensorCollector(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _activeSessionId = MutableStateFlow<String?>(null)
    val activeSessionId: StateFlow<String?> = _activeSessionId.asStateFlow()

    private val _isCollecting = MutableStateFlow(false)
    val isCollecting: StateFlow<Boolean> = _isCollecting.asStateFlow()

    private val _liveTouchCount = MutableStateFlow(0)
    val liveTouchCount: StateFlow<Int> = _liveTouchCount.asStateFlow()

    val consent = consentStore.preferences.stateIn(
        scope,
        SharingStarted.Eagerly,
        ConsentPreferences()
    )

    val sessions = dao.observeSessions().stateIn(scope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val touchCount = dao.observeTouchCount().stateIn(scope, SharingStarted.WhileSubscribed(5_000), 0)
    val sensorCount = dao.observeSensorCount().stateIn(scope, SharingStarted.WhileSubscribed(5_000), 0)
    val gestureCount = dao.observeGestureCount().stateIn(scope, SharingStarted.WhileSubscribed(5_000), 0)
    val sessionCount = dao.observeSessionCount().stateIn(scope, SharingStarted.WhileSubscribed(5_000), 0)
    val recentTouches = dao.observeRecentTouches(40).stateIn(scope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val latestDevice = dao.observeLatestDevice().stateIn(scope, SharingStarted.WhileSubscribed(5_000), null)

    private var sensorJob: Job? = null
    private val touchBuffer = mutableListOf<TouchEventEntity>()
    private val gestureHelper = GestureDetectorHelper { _activeSessionId.value }

    suspend fun grantConsent(
        touch: Boolean,
        gesture: Boolean,
        sensor: Boolean,
        device: Boolean
    ) = consentStore.grantConsent(touch, gesture, sensor, device)

    suspend fun revokeConsent() {
        stopSession()
        consentStore.revokeConsent()
    }

    suspend fun updateCategories(
        touch: Boolean,
        gesture: Boolean,
        sensor: Boolean,
        device: Boolean
    ) = consentStore.updateCategories(touch, gesture, sensor, device)

    suspend fun startSession(label: String = "lab"): String {
        val prefs = consentStore.preferences.first()
        require(prefs.researchConsent) { "Consent required before collection" }

        stopSession()
        val sessionId = UUID.randomUUID().toString()
        dao.upsertSession(
            SessionEntity(
                sessionId = sessionId,
                startedAtMs = System.currentTimeMillis(),
                label = label
            )
        )
        _activeSessionId.value = sessionId
        _isCollecting.value = true
        _liveTouchCount.value = 0

        if (prefs.collectDevice) {
            dao.insertDeviceSnapshot(DeviceInfoCollector.capture(appContext, sessionId))
        }
        if (prefs.collectSensor) {
            sensorCollector.start(sessionId)
            sensorJob = scope.launch {
                sensorCollector.samples.collect { sample ->
                    dao.insertSensor(sample)
                }
            }
        }
        return sessionId
    }

    suspend fun stopSession() {
        val sessionId = _activeSessionId.value
        flushTouches()
        sensorCollector.stop()
        sensorJob?.cancel()
        sensorJob = null
        _isCollecting.value = false
        if (sessionId != null) {
            val existing = dao.getSession(sessionId)
            if (existing != null) {
                dao.updateSession(
                    existing.copy(
                        endedAtMs = System.currentTimeMillis(),
                        touchCount = dao.countTouches(sessionId),
                        sensorCount = dao.countSensors(sessionId)
                    )
                )
            }
        }
        _activeSessionId.value = null
    }

    fun onMotionEvent(
        event: android.view.MotionEvent,
        screenWidth: Int,
        screenHeight: Int,
        viewTag: String
    ): GestureEventEntity? {
        if (!_isCollecting.value) return null
        val sessionId = _activeSessionId.value ?: return null
        val prefs = consent.value
        var gesture: GestureEventEntity? = null

        if (prefs.collectTouch) {
            val mapped = TouchMapper.mapEvent(event, sessionId, screenWidth, screenHeight, viewTag)
            synchronized(touchBuffer) {
                touchBuffer += mapped
                _liveTouchCount.value += mapped.size
                if (touchBuffer.size >= 24 || event.actionMasked == android.view.MotionEvent.ACTION_UP) {
                    val batch = touchBuffer.toList()
                    touchBuffer.clear()
                    scope.launch { dao.insertTouches(batch) }
                }
            }
        }
        if (prefs.collectGesture) {
            gesture = gestureHelper.onTouch(event)
            if (gesture != null) {
                scope.launch { dao.insertGesture(gesture) }
            }
        }
        return gesture
    }

    private suspend fun flushTouches() {
        val batch = synchronized(touchBuffer) {
            val copy = touchBuffer.toList()
            touchBuffer.clear()
            copy
        }
        if (batch.isNotEmpty()) dao.insertTouches(batch)
    }

    suspend fun clearAllData() {
        stopSession()
        dao.clearTouches()
        dao.clearSensors()
        dao.clearGestures()
        dao.clearDevices()
        dao.clearSessions()
        _liveTouchCount.value = 0
    }

    suspend fun exportBundle(sessionId: String?): ExportPayload {
        val sessions = if (sessionId == null) {
            this.sessions.value
        } else {
            listOfNotNull(dao.getSession(sessionId))
        }
        val touches = sessions.flatMap { dao.getTouches(it.sessionId) }
        val sensors = sessions.flatMap { dao.getSensors(it.sessionId) }
        val gestures = sessions.flatMap { dao.getGestures(it.sessionId) }
        val devices = sessions.mapNotNull { dao.getDeviceSnapshot(it.sessionId) }
        return ExportPayload(
            exportedAtMs = System.currentTimeMillis(),
            app = "TouchLab",
            version = "1.0.0",
            notice = "Data collected only inside TouchLab with user consent. No other-app interception.",
            sessions = sessions,
            touches = touches,
            sensors = sensors,
            gestures = gestures,
            devices = devices
        )
    }

    data class ExportPayload(
        val exportedAtMs: Long,
        val app: String,
        val version: String,
        val notice: String,
        val sessions: List<SessionEntity>,
        val touches: List<TouchEventEntity>,
        val sensors: List<com.androiddata.collector.data.entity.SensorSampleEntity>,
        val gestures: List<GestureEventEntity>,
        val devices: List<com.androiddata.collector.data.entity.DeviceSnapshotEntity>
    )
}

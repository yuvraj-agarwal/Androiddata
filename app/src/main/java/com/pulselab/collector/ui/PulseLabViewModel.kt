package com.pulselab.collector.ui

import android.app.Application
import android.view.MotionEvent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pulselab.collector.PulseLabApp
import com.pulselab.collector.data.model.ConsentState
import com.pulselab.collector.data.model.LiveStats
import com.pulselab.collector.data.model.ResearchSession
import com.pulselab.collector.data.model.SensorSample
import com.pulselab.collector.data.model.SessionSummary
import com.pulselab.collector.data.model.TouchPoint
import com.pulselab.collector.util.TouchMapper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sqrt

data class UiState(
    val consent: ConsentState = ConsentState(),
    val summaries: List<SessionSummary> = emptyList(),
    val totalTouches: Int = 0,
    val totalSensors: Int = 0,
    val activeSession: ResearchSession? = null,
    val liveStats: LiveStats = LiveStats(),
    val heatmapPoints: List<Pair<Float, Float>> = emptyList(),
    val message: String? = null,
    val isExporting: Boolean = false,
    val lastExportPath: String? = null
)

class PulseLabViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as PulseLabApp
    private val repository = app.repository
    private val consentStore = app.consentStore
    private val sensorCollector = app.sensorCollector
    private val deviceProfiler = app.deviceProfiler
    private val dataExporter = app.dataExporter

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var sensorJob: Job? = null
    private var tickerJob: Job? = null
    private var touchBuffer = mutableListOf<TouchPoint>()
    private var sensorBuffer = mutableListOf<SensorSample>()
    private var flushJob: Job? = null
    private var sessionStartMs: Long = 0L

    init {
        viewModelScope.launch {
            combine(
                consentStore.consent,
                repository.observeSummaries(),
                repository.totals
            ) { consent, summaries, totals ->
                Triple(consent, summaries, totals)
            }.collect { (consent, summaries, totals) ->
                _state.update {
                    it.copy(
                        consent = consent,
                        summaries = summaries,
                        totalTouches = totals.first,
                        totalSensors = totals.second
                    )
                }
            }
        }
        flushJob = viewModelScope.launch {
            while (isActive) {
                delay(400)
                flushBuffers()
            }
        }
    }

    fun updateConsentDraft(transform: (ConsentState) -> ConsentState) {
        _state.update { it.copy(consent = transform(it.consent)) }
    }

    fun acceptConsent(draft: ConsentState) {
        viewModelScope.launch {
            consentStore.save(
                draft.copy(
                    accepted = true,
                    acceptedAt = System.currentTimeMillis(),
                    participantId = draft.participantId.ifBlank {
                        "P-${System.currentTimeMillis() % 100000}"
                    }
                )
            )
        }
    }

    fun revokeConsent() {
        viewModelScope.launch {
            stopRecording()
            consentStore.revoke()
        }
    }

    fun startRecording(label: String, widthPx: Int, heightPx: Int, densityDpi: Int) {
        val consent = _state.value.consent
        if (!consent.accepted) {
            _state.update { it.copy(message = "Consent required before recording.") }
            return
        }
        viewModelScope.launch {
            stopRecordingInternal()
            val session = repository.startSession(label, widthPx, heightPx, densityDpi)
            sessionStartMs = session.startedAt
            _state.update {
                it.copy(
                    activeSession = session,
                    liveStats = LiveStats(isRecording = true),
                    heatmapPoints = emptyList(),
                    message = null
                )
            }
            if (consent.collectDeviceProfile || consent.collectBatteryNetwork || consent.collectLocation) {
                val snapshot = deviceProfiler.capture(session.id, consent)
                repository.saveDeviceSnapshot(snapshot)
            }
            if (consent.collectMotionSensors || consent.collectAmbientSensors) {
                sensorJob = launch {
                    sensorCollector.samples(session.id, consent).collect { sample ->
                        synchronized(sensorBuffer) { sensorBuffer += sample }
                        val mag = when (sample.sensorType) {
                            "accelerometer", "linear_acceleration" ->
                                sqrt(sample.x * sample.x + sample.y * sample.y + sample.z * sample.z)
                            "gyroscope" ->
                                sqrt(sample.x * sample.x + sample.y * sample.y + sample.z * sample.z)
                            else -> null
                        }
                        _state.update { st ->
                            val live = st.liveStats
                            st.copy(
                                liveStats = live.copy(
                                    sensorCount = live.sensorCount + 1,
                                    accelMagnitude = if (sample.sensorType == "accelerometer") mag else live.accelMagnitude,
                                    gyroMagnitude = if (sample.sensorType == "gyroscope") mag else live.gyroMagnitude,
                                    lightLux = if (sample.sensorType == "light") sample.x else live.lightLux
                                )
                            )
                        }
                    }
                }
            }
            tickerJob = launch {
                while (isActive) {
                    delay(250)
                    _state.update { st ->
                        st.copy(
                            liveStats = st.liveStats.copy(
                                elapsedMs = System.currentTimeMillis() - sessionStartMs
                            )
                        )
                    }
                }
            }
        }
    }

    fun onTouchEvent(event: MotionEvent): Boolean {
        val session = _state.value.activeSession ?: return false
        if (!_state.value.consent.collectTouch) return false
        if (!_state.value.liveStats.isRecording) return false

        val points = TouchMapper.fromMotionEvent(session.id, event)
        if (points.isEmpty()) return true

        synchronized(touchBuffer) { touchBuffer += points }

        val last = points.last()
        _state.update { st ->
            val heat = (st.heatmapPoints + points.map { it.x to it.y }).takeLast(800)
            st.copy(
                heatmapPoints = heat,
                liveStats = st.liveStats.copy(
                    touchCount = st.liveStats.touchCount + points.size,
                    lastTouchX = last.x,
                    lastTouchY = last.y,
                    lastPressure = last.pressure
                )
            )
        }
        return true
    }

    fun stopRecording() {
        viewModelScope.launch { stopRecordingInternal() }
    }

    private suspend fun stopRecordingInternal() {
        sensorJob?.cancel()
        sensorJob = null
        tickerJob?.cancel()
        tickerJob = null
        flushBuffers()
        val session = _state.value.activeSession
        if (session != null) {
            repository.endSession(session.id)
        }
        _state.update {
            it.copy(
                activeSession = null,
                liveStats = it.liveStats.copy(isRecording = false)
            )
        }
    }

    private suspend fun flushBuffers() {
        val touches: List<TouchPoint>
        val sensors: List<SensorSample>
        synchronized(touchBuffer) {
            touches = touchBuffer.toList()
            touchBuffer.clear()
        }
        synchronized(sensorBuffer) {
            sensors = sensorBuffer.toList()
            sensorBuffer.clear()
        }
        if (touches.isNotEmpty()) repository.addTouches(touches)
        if (sensors.isNotEmpty()) repository.addSensors(sensors)
    }

    fun exportSession(sessionId: String, onReady: (android.content.Intent) -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(isExporting = true, message = null) }
            try {
                val bundle = dataExporter.exportSession(sessionId)
                val intent = dataExporter.shareIntent(listOf(bundle.jsonFile, bundle.csvFile))
                _state.update {
                    it.copy(
                        isExporting = false,
                        lastExportPath = bundle.jsonFile.absolutePath,
                        message = "Exported ${bundle.touches.size} touches, ${bundle.sensors.size} sensor samples."
                    )
                }
                onReady(intent)
            } catch (e: Exception) {
                _state.update {
                    it.copy(isExporting = false, message = "Export failed: ${e.message}")
                }
            }
        }
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch { repository.deleteSession(sessionId) }
    }

    fun wipeAllData() {
        viewModelScope.launch {
            stopRecordingInternal()
            repository.wipeAll()
            _state.update {
                it.copy(
                    heatmapPoints = emptyList(),
                    message = "All on-device research data deleted."
                )
            }
        }
    }

    fun clearMessage() {
        _state.update { it.copy(message = null) }
    }

    fun availableSensors(): Map<String, Boolean> = sensorCollector.availableSensors()

    override fun onCleared() {
        super.onCleared()
        sensorJob?.cancel()
        tickerJob?.cancel()
        flushJob?.cancel()
    }
}

class PulseLabViewModelFactory(private val app: PulseLabApp) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return PulseLabViewModel(app) as T
    }
}

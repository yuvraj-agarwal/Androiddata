package com.touchlab.ux

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.touchlab.analytics.TouchLabAnalytics
import com.touchlab.analytics.model.ConsentSnapshot
import com.touchlab.analytics.model.GestureEvent
import com.touchlab.analytics.model.HeatmapCell
import com.touchlab.analytics.model.SessionSummary
import com.touchlab.analytics.model.TouchPoint
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DashboardUiState(
    val consent: ConsentSnapshot? = null,
    val sessionCount: Int = 0,
    val touchCount: Int = 0,
    val gestureCount: Int = 0,
    val summaries: List<SessionSummary> = emptyList(),
    val recentTouches: List<TouchPoint> = emptyList(),
    val recentGestures: List<GestureEvent> = emptyList(),
    val heatmap: List<HeatmapCell> = emptyList(),
    val recording: Boolean = false,
    val message: String? = null,
    val busy: Boolean = false
)

class AnalyticsViewModel(
    private val analytics: TouchLabAnalytics,
    private val appVersion: String
) : ViewModel() {

    val consent: StateFlow<ConsentSnapshot?> = analytics.consentFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _ui = MutableStateFlow(DashboardUiState())
    val ui: StateFlow<DashboardUiState> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            analytics.consentFlow.collect { c ->
                _ui.update { it.copy(consent = c) }
                refresh()
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            val counts = analytics.counts()
            _ui.update {
                it.copy(
                    sessionCount = counts.first,
                    touchCount = counts.second,
                    gestureCount = counts.third,
                    summaries = analytics.sessionSummaries(),
                    recentTouches = analytics.recentTouches(40),
                    recentGestures = analytics.recentGestures(40),
                    heatmap = analytics.heatmap()
                )
            }
        }
    }

    fun grantConsent(touch: Boolean, gestures: Boolean, device: Boolean) {
        viewModelScope.launch {
            analytics.grantConsent(touch, gestures, device)
            analytics.startSession(appVersion)
            _ui.update { it.copy(recording = true, message = "Research session started") }
            refresh()
        }
    }

    fun updateToggles(touch: Boolean? = null, gestures: Boolean? = null, device: Boolean? = null) {
        viewModelScope.launch {
            analytics.updateConsentToggles(touch, gestures, device)
        }
    }

    fun startRecording() {
        analytics.startSession(appVersion)
        _ui.update { it.copy(recording = true, message = "Recording interactions") }
    }

    fun stopRecording() {
        analytics.endSession()
        _ui.update { it.copy(recording = false, message = "Session saved") }
        refresh()
    }

    fun eraseData() {
        viewModelScope.launch {
            _ui.update { it.copy(busy = true) }
            analytics.eraseCollectedData()
            _ui.update { it.copy(busy = false, message = "Collected data erased", recording = false) }
            refresh()
        }
    }

    fun revokeAndErase() {
        viewModelScope.launch {
            _ui.update { it.copy(busy = true) }
            analytics.revokeConsentAndErase()
            _ui.update {
                it.copy(busy = false, recording = false, message = "Consent revoked and data erased")
            }
            refresh()
        }
    }

    fun exportAndShare(context: Context, format: ExportFormat) {
        viewModelScope.launch {
            _ui.update { it.copy(busy = true) }
            try {
                val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                val file = when (format) {
                    ExportFormat.JSON -> File(dir, "touchlab_export.json").also {
                        it.writeText(analytics.exportJson())
                    }
                    ExportFormat.TOUCH_CSV -> File(dir, "touchlab_touches.csv").also {
                        it.writeText(analytics.exportTouchesCsv())
                    }
                    ExportFormat.GESTURE_CSV -> File(dir, "touchlab_gestures.csv").also {
                        it.writeText(analytics.exportGesturesCsv())
                    }
                }
                val uri: Uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.export",
                    file
                )
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = when (format) {
                        ExportFormat.JSON -> "application/json"
                        else -> "text/csv"
                    }
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Export TouchLab data"))
                _ui.update { it.copy(message = "Export ready") }
            } catch (t: Throwable) {
                _ui.update { it.copy(message = "Export failed: ${t.message}") }
            } finally {
                _ui.update { it.copy(busy = false) }
            }
        }
    }

    fun clearMessage() {
        _ui.update { it.copy(message = null) }
    }

    class Factory(
        private val analytics: TouchLabAnalytics,
        private val appVersion: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AnalyticsViewModel(analytics, appVersion) as T
        }
    }
}

enum class ExportFormat { JSON, TOUCH_CSV, GESTURE_CSV }

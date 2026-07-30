package com.androiddata.collector.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.androiddata.collector.collection.CollectionRepository
import com.androiddata.collector.consent.ConsentPreferences
import com.androiddata.collector.data.entity.DeviceSnapshotEntity
import com.androiddata.collector.data.entity.GestureEventEntity
import com.androiddata.collector.data.entity.SessionEntity
import com.androiddata.collector.data.entity.TouchEventEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CollectorViewModel(private val repository: CollectionRepository) : ViewModel() {
    val consent: StateFlow<ConsentPreferences> = repository.consent
    val isCollecting: StateFlow<Boolean> = repository.isCollecting
    val activeSessionId: StateFlow<String?> = repository.activeSessionId
    val liveTouchCount: StateFlow<Int> = repository.liveTouchCount
    val touchCount: StateFlow<Int> = repository.touchCount
    val sensorCount: StateFlow<Int> = repository.sensorCount
    val gestureCount: StateFlow<Int> = repository.gestureCount
    val sessionCount: StateFlow<Int> = repository.sessionCount
    val sessions: StateFlow<List<SessionEntity>> = repository.sessions
    val recentTouches: StateFlow<List<TouchEventEntity>> = repository.recentTouches
    val latestDevice: StateFlow<DeviceSnapshotEntity?> = repository.latestDevice

    private val _lastGesture = MutableStateFlow<GestureEventEntity?>(null)
    val lastGesture: StateFlow<GestureEventEntity?> = _lastGesture.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _exportPath = MutableStateFlow<String?>(null)
    val exportPath: StateFlow<String?> = _exportPath.asStateFlow()

    fun grantConsent(touch: Boolean, gesture: Boolean, sensor: Boolean, device: Boolean) {
        viewModelScope.launch {
            repository.grantConsent(touch, gesture, sensor, device)
        }
    }

    fun revokeConsent() {
        viewModelScope.launch { repository.revokeConsent() }
    }

    fun updateCategories(touch: Boolean, gesture: Boolean, sensor: Boolean, device: Boolean) {
        viewModelScope.launch {
            repository.updateCategories(touch, gesture, sensor, device)
        }
    }

    fun startSession() {
        viewModelScope.launch {
            runCatching { repository.startSession("touch_lab") }
                .onSuccess { _message.value = "Session started" }
                .onFailure { _message.value = it.message }
        }
    }

    fun stopSession() {
        viewModelScope.launch {
            repository.stopSession()
            _message.value = "Session stopped"
        }
    }

    fun onMotion(
        event: android.view.MotionEvent,
        screenWidth: Int,
        screenHeight: Int,
        viewTag: String
    ) {
        val gesture = repository.onMotionEvent(event, screenWidth, screenHeight, viewTag)
        if (gesture != null) _lastGesture.value = gesture
    }

    fun clearAll() {
        viewModelScope.launch {
            repository.clearAllData()
            _message.value = "All local data deleted"
            _exportPath.value = null
        }
    }

    fun consumeMessage() {
        _message.value = null
    }

    suspend fun buildExport(sessionId: String? = null): CollectionRepository.ExportPayload {
        return repository.exportBundle(sessionId)
    }

    fun setExportPath(path: String) {
        _exportPath.value = path
    }
}

class CollectorViewModelFactory(
    private val repository: CollectionRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return CollectorViewModel(repository) as T
    }
}

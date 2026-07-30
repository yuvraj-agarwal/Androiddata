package com.consentfirst.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.consentfirst.analytics.analytics.AnalyticsExporter
import com.consentfirst.analytics.analytics.InteractionTracker
import com.consentfirst.analytics.consent.ConsentManager
import com.consentfirst.analytics.consent.ConsentState
import com.consentfirst.analytics.data.GestureCount
import com.consentfirst.analytics.data.InteractionDao
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AnalyticsViewModel(
    private val dao: InteractionDao,
    private val consentManager: ConsentManager
) : ViewModel() {

    val consentState: StateFlow<ConsentState> =
        consentManager.state.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            ConsentState(granted = false, decidedAtEpochMillis = 0L)
        )

    val eventCount: StateFlow<Int> =
        dao.countFlow().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _gestureBreakdown = MutableStateFlow<List<GestureCount>>(emptyList())
    val gestureBreakdown: StateFlow<List<GestureCount>> = _gestureBreakdown

    /** Tracker consults consentState on every record call, so revoke is instant. */
    val tracker = InteractionTracker(
        dao = dao,
        scope = viewModelScope,
        consentGranted = { consentState.value.granted }
    )

    fun grantConsent() = viewModelScope.launch { consentManager.grant() }

    /** Revoking consent also erases everything already collected. */
    fun revokeConsentAndDelete() = viewModelScope.launch {
        consentManager.revoke()
        dao.deleteAll()
        refreshBreakdown()
    }

    fun deleteAllData() = viewModelScope.launch {
        dao.deleteAll()
        refreshBreakdown()
    }

    fun refreshBreakdown() = viewModelScope.launch {
        _gestureBreakdown.value = dao.countByGesture()
    }

    suspend fun exportCsv(): String = AnalyticsExporter.toCsv(dao.getAll())

    class Factory(
        private val dao: InteractionDao,
        private val consentManager: ConsentManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            AnalyticsViewModel(dao, consentManager) as T
    }
}

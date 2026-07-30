package com.touchlab.analytics.consent

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.touchlab.analytics.model.ConsentSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.consentDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "touchlab_consent"
)

/**
 * Explicit opt-in consent store. Collection is disabled until the participant grants consent.
 */
class ConsentManager(private val context: Context) {

    private val researchConsent = booleanPreferencesKey("research_consent")
    private val touchCapture = booleanPreferencesKey("touch_capture")
    private val gestureCapture = booleanPreferencesKey("gesture_capture")
    private val deviceContext = booleanPreferencesKey("device_context")
    private val consentedAt = longPreferencesKey("consented_at_ms")
    private val policyVersion = stringPreferencesKey("policy_version")

    val consentFlow: Flow<ConsentSnapshot> = context.consentDataStore.data.map { prefs ->
        ConsentSnapshot(
            researchConsentGranted = prefs[researchConsent] ?: false,
            touchCaptureEnabled = prefs[touchCapture] ?: false,
            gestureCaptureEnabled = prefs[gestureCapture] ?: false,
            deviceContextEnabled = prefs[deviceContext] ?: false,
            consentedAtMs = prefs[consentedAt],
            policyVersion = prefs[policyVersion] ?: CURRENT_POLICY_VERSION
        )
    }

    suspend fun grantConsent(
        touch: Boolean = true,
        gestures: Boolean = true,
        device: Boolean = true,
        atMs: Long = System.currentTimeMillis()
    ) {
        context.consentDataStore.edit { prefs ->
            prefs[researchConsent] = true
            prefs[touchCapture] = touch
            prefs[gestureCapture] = gestures
            prefs[deviceContext] = device
            prefs[consentedAt] = atMs
            prefs[policyVersion] = CURRENT_POLICY_VERSION
        }
    }

    suspend fun updateToggles(
        touch: Boolean? = null,
        gestures: Boolean? = null,
        device: Boolean? = null
    ) {
        context.consentDataStore.edit { prefs ->
            touch?.let { prefs[touchCapture] = it }
            gestures?.let { prefs[gestureCapture] = it }
            device?.let { prefs[deviceContext] = it }
        }
    }

    suspend fun revokeAll() {
        context.consentDataStore.edit { prefs ->
            prefs.clear()
            prefs[researchConsent] = false
            prefs[touchCapture] = false
            prefs[gestureCapture] = false
            prefs[deviceContext] = false
            prefs[policyVersion] = CURRENT_POLICY_VERSION
        }
    }

    companion object {
        const val CURRENT_POLICY_VERSION = "1.0.0"
    }
}

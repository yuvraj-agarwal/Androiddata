package com.androiddata.collector.consent

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "consent_prefs")

class ConsentStore(private val context: Context) {
    private val consentedKey = booleanPreferencesKey("research_consent")
    private val touchKey = booleanPreferencesKey("collect_touch")
    private val gestureKey = booleanPreferencesKey("collect_gesture")
    private val sensorKey = booleanPreferencesKey("collect_sensor")
    private val deviceKey = booleanPreferencesKey("collect_device")
    private val consentedAtKey = longPreferencesKey("consented_at_ms")

    val preferences: Flow<ConsentPreferences> = context.dataStore.data.map { prefs ->
        ConsentPreferences(
            researchConsent = prefs[consentedKey] == true,
            collectTouch = prefs[touchKey] != false,
            collectGesture = prefs[gestureKey] != false,
            collectSensor = prefs[sensorKey] != false,
            collectDevice = prefs[deviceKey] != false,
            consentedAtMs = prefs[consentedAtKey] ?: 0L
        )
    }

    suspend fun grantConsent(
        touch: Boolean,
        gesture: Boolean,
        sensor: Boolean,
        device: Boolean
    ) {
        context.dataStore.edit { prefs ->
            prefs[consentedKey] = true
            prefs[touchKey] = touch
            prefs[gestureKey] = gesture
            prefs[sensorKey] = sensor
            prefs[deviceKey] = device
            prefs[consentedAtKey] = System.currentTimeMillis()
        }
    }

    suspend fun revokeConsent() {
        context.dataStore.edit { prefs ->
            prefs[consentedKey] = false
            prefs[consentedAtKey] = 0L
        }
    }

    suspend fun updateCategories(
        touch: Boolean,
        gesture: Boolean,
        sensor: Boolean,
        device: Boolean
    ) {
        context.dataStore.edit { prefs ->
            prefs[touchKey] = touch
            prefs[gestureKey] = gesture
            prefs[sensorKey] = sensor
            prefs[deviceKey] = device
        }
    }
}

data class ConsentPreferences(
    val researchConsent: Boolean = false,
    val collectTouch: Boolean = true,
    val collectGesture: Boolean = true,
    val collectSensor: Boolean = true,
    val collectDevice: Boolean = true,
    val consentedAtMs: Long = 0L
)

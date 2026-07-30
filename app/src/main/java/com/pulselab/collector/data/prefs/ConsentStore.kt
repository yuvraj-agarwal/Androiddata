package com.pulselab.collector.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pulselab.collector.data.model.ConsentState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pulselab_prefs")

class ConsentStore(private val context: Context) {

    private object Keys {
        val accepted = booleanPreferencesKey("consent_accepted")
        val acceptedAt = longPreferencesKey("consent_accepted_at")
        val touch = booleanPreferencesKey("collect_touch")
        val motion = booleanPreferencesKey("collect_motion")
        val ambient = booleanPreferencesKey("collect_ambient")
        val device = booleanPreferencesKey("collect_device")
        val battery = booleanPreferencesKey("collect_battery")
        val location = booleanPreferencesKey("collect_location")
        val participant = stringPreferencesKey("participant_id")
    }

    val consent: Flow<ConsentState> = context.dataStore.data.map { prefs ->
        ConsentState(
            accepted = prefs[Keys.accepted] ?: false,
            acceptedAt = prefs[Keys.acceptedAt],
            collectTouch = prefs[Keys.touch] ?: true,
            collectMotionSensors = prefs[Keys.motion] ?: true,
            collectAmbientSensors = prefs[Keys.ambient] ?: true,
            collectDeviceProfile = prefs[Keys.device] ?: true,
            collectBatteryNetwork = prefs[Keys.battery] ?: true,
            collectLocation = prefs[Keys.location] ?: false,
            participantId = prefs[Keys.participant] ?: ""
        )
    }

    suspend fun save(state: ConsentState) {
        context.dataStore.edit { prefs ->
            prefs[Keys.accepted] = state.accepted
            if (state.accepted) {
                prefs[Keys.acceptedAt] = state.acceptedAt ?: System.currentTimeMillis()
            } else {
                prefs.remove(Keys.acceptedAt)
            }
            prefs[Keys.touch] = state.collectTouch
            prefs[Keys.motion] = state.collectMotionSensors
            prefs[Keys.ambient] = state.collectAmbientSensors
            prefs[Keys.device] = state.collectDeviceProfile
            prefs[Keys.battery] = state.collectBatteryNetwork
            prefs[Keys.location] = state.collectLocation
            prefs[Keys.participant] = state.participantId
        }
    }

    suspend fun revoke() {
        save(ConsentState(accepted = false))
    }
}

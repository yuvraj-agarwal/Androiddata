package com.consentfirst.analytics.consent

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "consent")

/**
 * Single source of truth for whether the user has opted in to interaction
 * collection.
 *
 * Principles enforced here:
 *  - Opt-in, not opt-out: [ConsentState.granted] defaults to false. Nothing is
 *    collected until the user actively grants consent.
 *  - Revocable at any time: [revoke] flips it back to false and callers are
 *    expected to also erase already-collected data.
 *  - Auditable: the timestamp of the decision is recorded so the app can show
 *    the user when they consented.
 */
class ConsentManager(private val context: Context) {

    private object Keys {
        val GRANTED = booleanPreferencesKey("collection_granted")
        val DECIDED_AT = longPreferencesKey("decided_at")
    }

    val state: Flow<ConsentState> = context.dataStore.data.map { prefs ->
        ConsentState(
            granted = prefs[Keys.GRANTED] ?: false,
            decidedAtEpochMillis = prefs[Keys.DECIDED_AT] ?: 0L
        )
    }

    suspend fun grant() = setGranted(true)

    suspend fun revoke() = setGranted(false)

    private suspend fun setGranted(value: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.GRANTED] = value
            prefs[Keys.DECIDED_AT] = System.currentTimeMillis()
        }
    }
}

data class ConsentState(
    val granted: Boolean,
    val decidedAtEpochMillis: Long
) {
    val hasDecided: Boolean get() = decidedAtEpochMillis > 0L
}

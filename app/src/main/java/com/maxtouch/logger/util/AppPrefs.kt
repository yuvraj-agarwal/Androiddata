package com.maxtouch.logger.util

import android.content.Context
import android.content.SharedPreferences

/** Small typed wrapper over SharedPreferences for user-facing capture options. */
class AppPrefs(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    var consentAccepted: Boolean
        get() = prefs.getBoolean(KEY_CONSENT, false)
        set(v) = prefs.edit().putBoolean(KEY_CONSENT, v).apply()

    var writeJsonl: Boolean
        get() = prefs.getBoolean(KEY_JSONL, true)
        set(v) = prefs.edit().putBoolean(KEY_JSONL, v).apply()

    var writeCsv: Boolean
        get() = prefs.getBoolean(KEY_CSV, true)
        set(v) = prefs.edit().putBoolean(KEY_CSV, v).apply()

    var captureHistorical: Boolean
        get() = prefs.getBoolean(KEY_HISTORICAL, true)
        set(v) = prefs.edit().putBoolean(KEY_HISTORICAL, v).apply()

    var logAccessibilityEvents: Boolean
        get() = prefs.getBoolean(KEY_A11Y_EVENTS, true)
        set(v) = prefs.edit().putBoolean(KEY_A11Y_EVENTS, v).apply()

    var rootEvdev: Boolean
        get() = prefs.getBoolean(KEY_ROOT, false)
        set(v) = prefs.edit().putBoolean(KEY_ROOT, v).apply()

    companion object {
        private const val NAME = "maxtouch_prefs"
        private const val KEY_CONSENT = "consent_accepted"
        private const val KEY_JSONL = "write_jsonl"
        private const val KEY_CSV = "write_csv"
        private const val KEY_HISTORICAL = "capture_historical"
        private const val KEY_A11Y_EVENTS = "log_a11y_events"
        private const val KEY_ROOT = "root_evdev"
    }
}

package com.maxtouch.logger.util

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.text.TextUtils
import com.maxtouch.logger.service.TouchLoggerAccessibilityService

/** Helpers for checking / prompting the accessibility-service enablement state. */
object ServiceUtils {

    /**
     * Whether our accessibility service is currently enabled in system settings.
     * Reads the canonical `enabled_accessibility_services` secure setting rather
     * than relying on a possibly-not-yet-connected service instance.
     */
    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val expected = ComponentName(context, TouchLoggerAccessibilityService::class.java)
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false

        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabled)
        for (entry in splitter) {
            val comp = ComponentName.unflattenFromString(entry) ?: continue
            if (comp == expected ||
                comp.flattenToString().equals(expected.flattenToString(), ignoreCase = true)
            ) {
                return true
            }
        }
        return false
    }
}

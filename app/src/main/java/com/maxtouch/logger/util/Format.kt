package com.maxtouch.logger.util

import java.util.Locale

/** Shared human-readable formatting helpers used by the UI. */
object Format {

    fun bytes(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb)
        return String.format(Locale.US, "%.2f GB", mb / 1024.0)
    }

    fun count(n: Long): String = String.format(Locale.US, "%,d", n)

    fun rate(perSec: Double): String =
        if (perSec >= 100) String.format(Locale.US, "%,.0f/s", perSec)
        else String.format(Locale.US, "%.1f/s", perSec)

    fun duration(ms: Long): String {
        val totalSec = ms / 1000
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.US, "%02d:%02d", m, s)
    }
}

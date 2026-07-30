package com.touchlab.analytics.device

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.util.DisplayMetrics
import android.view.WindowManager
import com.touchlab.analytics.model.DeviceContext
import java.util.Locale
import java.util.TimeZone

object DeviceContextCollector {

    fun collect(context: Context): DeviceContext {
        val metrics = displayMetrics(context)
        val smallestWidthDp = context.resources.configuration.smallestScreenWidthDp
        return DeviceContext(
            manufacturer = Build.MANUFACTURER.orEmpty(),
            model = Build.MODEL.orEmpty(),
            brand = Build.BRAND.orEmpty(),
            androidVersion = Build.VERSION.RELEASE.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
            locale = Locale.getDefault().toLanguageTag(),
            timezone = TimeZone.getDefault().id,
            screenWidthPx = metrics.widthPixels,
            screenHeightPx = metrics.heightPixels,
            densityDpi = metrics.densityDpi,
            isTablet = smallestWidthDp >= 600,
            navigationMode = navigationMode(context)
        )
    }

    private fun displayMetrics(context: Context): DisplayMetrics {
        val metrics = DisplayMetrics()
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        @Suppress("DEPRECATION")
        wm.defaultDisplay.getRealMetrics(metrics)
        return metrics
    }

    private fun navigationMode(context: Context): String {
        val cfg = context.resources.configuration
        return when (cfg.orientation) {
            Configuration.ORIENTATION_LANDSCAPE -> "landscape"
            Configuration.ORIENTATION_PORTRAIT -> "portrait"
            else -> "undefined"
        }
    }
}

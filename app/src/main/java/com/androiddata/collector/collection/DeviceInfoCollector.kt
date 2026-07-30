package com.androiddata.collector.collection

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.hardware.Sensor
import android.hardware.SensorManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.util.DisplayMetrics
import android.view.WindowManager
import com.androiddata.collector.data.entity.DeviceSnapshotEntity
import java.util.Locale
import java.util.TimeZone

object DeviceInfoCollector {
    fun capture(context: Context, sessionId: String): DeviceSnapshotEntity {
        val metrics = context.resources.displayMetrics
        @Suppress("DEPRECATION")
        val scaledDensity = metrics.scaledDensity
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val refreshRate = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            context.display?.refreshRate ?: 60f
        } else {
            @Suppress("DEPRECATION")
            wm.defaultDisplay.refreshRate
        }

        val battery = readBattery(context)
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }

        @Suppress("DEPRECATION")
        val touchClass = when (context.resources.configuration.touchscreen) {
            Configuration.TOUCHSCREEN_FINGER -> "finger"
            Configuration.TOUCHSCREEN_STYLUS -> "stylus"
            Configuration.TOUCHSCREEN_NOTOUCH -> "none"
            else -> "undefined"
        }

        return DeviceSnapshotEntity(
            sessionId = sessionId,
            capturedAtMs = System.currentTimeMillis(),
            manufacturer = Build.MANUFACTURER,
            brand = Build.BRAND,
            model = Build.MODEL,
            device = Build.DEVICE,
            product = Build.PRODUCT,
            hardware = Build.HARDWARE,
            board = Build.BOARD,
            androidVersion = Build.VERSION.RELEASE,
            sdkInt = Build.VERSION.SDK_INT,
            securityPatch = Build.VERSION.SECURITY_PATCH,
            abis = Build.SUPPORTED_ABIS.joinToString(","),
            screenWidthPx = metrics.widthPixels,
            screenHeightPx = metrics.heightPixels,
            densityDpi = metrics.densityDpi,
            density = metrics.density,
            scaledDensity = scaledDensity,
            xdpi = metrics.xdpi,
            ydpi = metrics.ydpi,
            refreshRateHz = refreshRate,
            touchscreenClassification = touchClass,
            locale = Locale.getDefault().toLanguageTag(),
            timezone = TimeZone.getDefault().id,
            batteryPercent = battery.first,
            isCharging = battery.second,
            networkType = networkType(context),
            totalRamMb = memInfo.totalMem / (1024 * 1024),
            availableRamMb = memInfo.availMem / (1024 * 1024),
            hasAccelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null,
            hasGyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE) != null,
            hasMagnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null,
            hasPressureSensor = sensorManager.getDefaultSensor(Sensor.TYPE_PRESSURE) != null,
            hasLightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT) != null,
            hasProximity = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY) != null
        )
    }

    private fun readBattery(context: Context): Pair<Int, Boolean> {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        return pct to charging
    }

    private fun networkType(context: Context): String {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return "none"
        val caps = cm.getNetworkCapabilities(network) ?: return "unknown"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "wifi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> "bluetooth"
            else -> "other"
        }
    }

    fun densityBucket(dpi: Int): String = when {
        dpi >= DisplayMetrics.DENSITY_XXXHIGH -> "xxxhdpi"
        dpi >= DisplayMetrics.DENSITY_XXHIGH -> "xxhdpi"
        dpi >= DisplayMetrics.DENSITY_XHIGH -> "xhdpi"
        dpi >= DisplayMetrics.DENSITY_HIGH -> "hdpi"
        dpi >= DisplayMetrics.DENSITY_MEDIUM -> "mdpi"
        else -> "ldpi"
    }
}

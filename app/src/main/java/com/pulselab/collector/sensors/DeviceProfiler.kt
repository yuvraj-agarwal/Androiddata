package com.pulselab.collector.sensors

import android.Manifest
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.pulselab.collector.data.model.ConsentState
import com.pulselab.collector.data.model.DeviceSnapshot
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume

class DeviceProfiler(private val context: Context) {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    suspend fun capture(sessionId: String, consent: ConsentState): DeviceSnapshot {
        val metrics = displayMetrics()
        val battery = batteryInfo()
        val network = if (consent.collectBatteryNetwork) networkInfo() else NetworkInfo()
        val memory = memoryInfo()
        val storage = storageInfo()
        val location = if (consent.collectLocation) lastLocation() else null

        return DeviceSnapshot(
            sessionId = sessionId,
            capturedAt = System.currentTimeMillis(),
            manufacturer = if (consent.collectDeviceProfile) Build.MANUFACTURER else "redacted",
            brand = if (consent.collectDeviceProfile) Build.BRAND else "redacted",
            model = if (consent.collectDeviceProfile) Build.MODEL else "redacted",
            device = if (consent.collectDeviceProfile) Build.DEVICE else "redacted",
            product = if (consent.collectDeviceProfile) Build.PRODUCT else "redacted",
            hardware = if (consent.collectDeviceProfile) Build.HARDWARE else "redacted",
            board = if (consent.collectDeviceProfile) Build.BOARD else "redacted",
            androidVersion = Build.VERSION.RELEASE,
            sdkInt = Build.VERSION.SDK_INT,
            securityPatch = Build.VERSION.SECURITY_PATCH,
            locale = Locale.getDefault().toLanguageTag(),
            timezone = TimeZone.getDefault().id,
            screenWidthPx = metrics.widthPixels,
            screenHeightPx = metrics.heightPixels,
            densityDpi = metrics.densityDpi,
            density = metrics.density,
            refreshRateHz = refreshRate(),
            batteryPercent = if (consent.collectBatteryNetwork) battery.percent else -1,
            batteryCharging = if (consent.collectBatteryNetwork) battery.charging else false,
            batteryTemperatureC = if (consent.collectBatteryNetwork) battery.tempC else 0f,
            networkType = network.type,
            isWifiConnected = network.wifi,
            isCellularConnected = network.cellular,
            availableRamMb = memory.availableMb,
            totalRamMb = memory.totalMb,
            availableStorageMb = storage.availableMb,
            totalStorageMb = storage.totalMb,
            accelerometerPresent = hasSensor(Sensor.TYPE_ACCELEROMETER),
            gyroscopePresent = hasSensor(Sensor.TYPE_GYROSCOPE),
            magnetometerPresent = hasSensor(Sensor.TYPE_MAGNETIC_FIELD),
            lightSensorPresent = hasSensor(Sensor.TYPE_LIGHT),
            proximityPresent = hasSensor(Sensor.TYPE_PROXIMITY),
            pressureSensorPresent = hasSensor(Sensor.TYPE_PRESSURE),
            latitude = location?.first,
            longitude = location?.second,
            locationAccuracyM = location?.third
        )
    }

    private fun hasSensor(type: Int): Boolean =
        sensorManager.getDefaultSensor(type) != null

    private fun displayMetrics(): DisplayMetrics {
        val metrics = DisplayMetrics()
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        @Suppress("DEPRECATION")
        wm.defaultDisplay.getRealMetrics(metrics)
        return metrics
    }

    private fun refreshRate(): Float {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            context.display?.refreshRate ?: 60f
        } else {
            @Suppress("DEPRECATION")
            wm.defaultDisplay.refreshRate
        }
    }

    private data class BatteryInfo(val percent: Int, val charging: Boolean, val tempC: Float)

    private fun batteryInfo(): BatteryInfo {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val temp = (intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val percent = if (scale > 0) (level * 100) / scale else -1
        return BatteryInfo(percent, charging, temp)
    }

    private data class NetworkInfo(
        val type: String = "unknown",
        val wifi: Boolean = false,
        val cellular: Boolean = false
    )

    private fun networkInfo(): NetworkInfo {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return NetworkInfo(type = "none")
        val caps = cm.getNetworkCapabilities(network) ?: return NetworkInfo(type = "none")
        val wifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        val cellular = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
        val type = when {
            wifi -> "wifi"
            cellular -> "cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "ethernet"
            else -> "other"
        }
        return NetworkInfo(type, wifi, cellular)
    }

    private data class MemoryInfo(val availableMb: Long, val totalMb: Long)

    private fun memoryInfo(): MemoryInfo {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        return MemoryInfo(
            availableMb = info.availMem / (1024 * 1024),
            totalMb = info.totalMem / (1024 * 1024)
        )
    }

    private data class StorageInfo(val availableMb: Long, val totalMb: Long)

    private fun storageInfo(): StorageInfo {
        val path = Environment.getDataDirectory()
        val stat = StatFs(path.path)
        val blockSize = stat.blockSizeLong
        return StorageInfo(
            availableMb = (stat.availableBlocksLong * blockSize) / (1024 * 1024),
            totalMb = (stat.blockCountLong * blockSize) / (1024 * 1024)
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun lastLocation(): Triple<Double, Double, Float>? {
        val fine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) return null

        val client = LocationServices.getFusedLocationProviderClient(context)
        return suspendCancellableCoroutine { cont ->
            val token = CancellationTokenSource()
            cont.invokeOnCancellation { token.cancel() }
            client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, token.token)
                .addOnSuccessListener { loc ->
                    if (loc != null) {
                        cont.resume(Triple(loc.latitude, loc.longitude, loc.accuracy))
                    } else {
                        cont.resume(null)
                    }
                }
                .addOnFailureListener { cont.resume(null) }
        }
    }
}

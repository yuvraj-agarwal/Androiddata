package com.pulselab.collector.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.pulselab.collector.data.model.DeviceSnapshot
import com.pulselab.collector.data.model.ResearchSession
import com.pulselab.collector.data.model.SensorSample
import com.pulselab.collector.data.model.TouchPoint
import com.pulselab.collector.data.repo.ResearchRepository
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DataExporter(
    private val context: Context,
    private val repository: ResearchRepository
) {

    data class ExportBundle(
        val session: ResearchSession,
        val touches: List<TouchPoint>,
        val sensors: List<SensorSample>,
        val device: DeviceSnapshot?,
        val jsonFile: File,
        val csvFile: File
    )

    suspend fun exportSession(sessionId: String): ExportBundle {
        val session = repository.getSession(sessionId)
            ?: error("Session not found")
        val touches = repository.touchesFor(sessionId)
        val sensors = repository.sensorsFor(sessionId)
        val device = repository.deviceFor(sessionId)

        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val base = "pulselab_${sessionId.take(8)}_$stamp"
        val jsonFile = File(dir, "$base.json")
        val csvFile = File(dir, "$base-touches.csv")

        jsonFile.writeText(toJson(session, touches, sensors, device).toString(2))
        csvFile.writeText(toTouchCsv(touches))

        return ExportBundle(session, touches, sensors, device, jsonFile, csvFile)
    }

    fun shareIntent(files: List<File>): Intent {
        val uris = ArrayList(files.map { file ->
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        })
        return Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "*/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            putExtra(Intent.EXTRA_SUBJECT, "PulseLab research export")
        }
    }

    private fun toJson(
        session: ResearchSession,
        touches: List<TouchPoint>,
        sensors: List<SensorSample>,
        device: DeviceSnapshot?
    ): JSONObject {
        return JSONObject().apply {
            put("schemaVersion", 1)
            put("app", "PulseLab Collector")
            put("scope", "in_app_only")
            put("privacy", JSONObject().apply {
                put("systemWideCapture", false)
                put("otherApps", false)
                put("onDeviceUntilExport", true)
            })
            put("session", JSONObject().apply {
                put("id", session.id)
                put("label", session.label)
                put("startedAt", session.startedAt)
                put("endedAt", session.endedAt)
                put("screenWidthPx", session.screenWidthPx)
                put("screenHeightPx", session.screenHeightPx)
                put("densityDpi", session.densityDpi)
                put("touchCount", session.touchCount)
                put("sensorSampleCount", session.sensorSampleCount)
                put("notes", session.notes)
            })
            device?.let { put("device", deviceJson(it)) }
            put("touchPoints", JSONArray().apply {
                touches.forEach { put(touchJson(it)) }
            })
            put("sensorSamples", JSONArray().apply {
                sensors.forEach { put(sensorJson(it)) }
            })
        }
    }

    private fun deviceJson(d: DeviceSnapshot) = JSONObject().apply {
        put("capturedAt", d.capturedAt)
        put("manufacturer", d.manufacturer)
        put("brand", d.brand)
        put("model", d.model)
        put("device", d.device)
        put("product", d.product)
        put("hardware", d.hardware)
        put("board", d.board)
        put("androidVersion", d.androidVersion)
        put("sdkInt", d.sdkInt)
        put("securityPatch", d.securityPatch)
        put("locale", d.locale)
        put("timezone", d.timezone)
        put("screenWidthPx", d.screenWidthPx)
        put("screenHeightPx", d.screenHeightPx)
        put("densityDpi", d.densityDpi)
        put("density", d.density.toDouble())
        put("refreshRateHz", d.refreshRateHz.toDouble())
        put("batteryPercent", d.batteryPercent)
        put("batteryCharging", d.batteryCharging)
        put("batteryTemperatureC", d.batteryTemperatureC.toDouble())
        put("networkType", d.networkType)
        put("isWifiConnected", d.isWifiConnected)
        put("isCellularConnected", d.isCellularConnected)
        put("availableRamMb", d.availableRamMb)
        put("totalRamMb", d.totalRamMb)
        put("availableStorageMb", d.availableStorageMb)
        put("totalStorageMb", d.totalStorageMb)
        put("sensors", JSONObject().apply {
            put("accelerometer", d.accelerometerPresent)
            put("gyroscope", d.gyroscopePresent)
            put("magnetometer", d.magnetometerPresent)
            put("light", d.lightSensorPresent)
            put("proximity", d.proximityPresent)
            put("pressure", d.pressureSensorPresent)
        })
        if (d.latitude != null && d.longitude != null) {
            put("location", JSONObject().apply {
                put("latitude", d.latitude)
                put("longitude", d.longitude)
                put("accuracyM", d.locationAccuracyM)
            })
        }
    }

    private fun touchJson(t: TouchPoint) = JSONObject().apply {
        put("timestampMs", t.timestampMs)
        put("pointerId", t.pointerId)
        put("action", t.action)
        put("x", t.x.toDouble())
        put("y", t.y.toDouble())
        put("rawX", t.rawX.toDouble())
        put("rawY", t.rawY.toDouble())
        put("pressure", t.pressure.toDouble())
        put("size", t.size.toDouble())
        put("touchMajor", t.touchMajor.toDouble())
        put("touchMinor", t.touchMinor.toDouble())
        put("orientation", t.orientation.toDouble())
        put("toolType", t.toolType)
        put("pointerCount", t.pointerCount)
        put("eventTimeMs", t.eventTimeMs)
        put("downTimeMs", t.downTimeMs)
    }

    private fun sensorJson(s: SensorSample) = JSONObject().apply {
        put("timestampMs", s.timestampMs)
        put("sensorType", s.sensorType)
        put("accuracy", s.accuracy)
        put("x", s.x.toDouble())
        put("y", s.y.toDouble())
        put("z", s.z.toDouble())
        put("extra", s.extra.toDouble())
    }

    private fun toTouchCsv(touches: List<TouchPoint>): String {
        val header = listOf(
            "timestampMs", "pointerId", "action", "x", "y", "rawX", "rawY",
            "pressure", "size", "touchMajor", "touchMinor", "orientation",
            "toolType", "pointerCount", "eventTimeMs", "downTimeMs"
        ).joinToString(",")
        val rows = touches.joinToString("\n") { t ->
            listOf(
                t.timestampMs, t.pointerId, t.action, t.x, t.y, t.rawX, t.rawY,
                t.pressure, t.size, t.touchMajor, t.touchMinor, t.orientation,
                t.toolType, t.pointerCount, t.eventTimeMs, t.downTimeMs
            ).joinToString(",")
        }
        return "$header\n$rows\n"
    }
}

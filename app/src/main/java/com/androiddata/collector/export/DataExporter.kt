package com.androiddata.collector.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.androiddata.collector.collection.CollectionRepository
import com.google.gson.GsonBuilder
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DataExporter {
    private val gson = GsonBuilder().setPrettyPrinting().create()

    fun writeJson(context: Context, payload: CollectionRepository.ExportPayload): File {
        val dir = File(context.cacheDir, "exports").also { it.mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(dir, "touchlab_export_$stamp.json")
        file.writeText(gson.toJson(payload))
        return file
    }

    fun writeCsvTouches(context: Context, payload: CollectionRepository.ExportPayload): File {
        val dir = File(context.cacheDir, "exports").also { it.mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(dir, "touchlab_touches_$stamp.csv")
        val header = listOf(
            "id", "sessionId", "timestampMs", "action", "pointerId", "pointerCount",
            "x", "y", "rawX", "rawY", "pressure", "size", "touchMajor", "touchMinor",
            "orientation", "toolType", "screenWidth", "screenHeight", "viewTag"
        ).joinToString(",")
        val rows = payload.touches.joinToString("\n") { t ->
            listOf(
                t.id, t.sessionId, t.timestampMs, t.action, t.pointerId, t.pointerCount,
                t.x, t.y, t.rawX, t.rawY, t.pressure, t.size, t.touchMajor, t.touchMinor,
                t.orientation, t.toolType, t.screenWidth, t.screenHeight, t.viewTag
            ).joinToString(",")
        }
        file.writeText("$header\n$rows")
        return file
    }

    fun shareFile(context: Context, file: File, mime: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share TouchLab export"))
    }
}

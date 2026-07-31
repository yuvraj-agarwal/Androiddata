package com.maxtouch.logger.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/** Builds share intents for captured log files via the app's FileProvider. */
object LogExporter {

    private fun authority(context: Context) = "${context.packageName}.fileprovider"

    fun uriFor(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, authority(context), file)

    /** Share a single log file. */
    fun shareFile(context: Context, file: File) {
        val uri = uriFor(context, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime(file)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        launchChooser(context, intent, "Share ${file.name}")
    }

    /** Share every captured log file at once. */
    fun shareAll(context: Context, files: List<File>) {
        if (files.isEmpty()) return
        if (files.size == 1) {
            shareFile(context, files.first())
            return
        }
        val uris = ArrayList<Uri>(files.size)
        files.forEach { uris.add(uriFor(context, it)) }
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "application/octet-stream"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        launchChooser(context, intent, "Share ${files.size} log files")
    }

    private fun launchChooser(context: Context, intent: Intent, title: String) {
        val chooser = Intent.createChooser(intent, title)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(chooser)
    }

    private fun mime(file: File): String = when (file.extension.lowercase()) {
        "jsonl", "json" -> "application/json"
        "csv" -> "text/csv"
        "log", "txt" -> "text/plain"
        else -> "application/octet-stream"
    }
}

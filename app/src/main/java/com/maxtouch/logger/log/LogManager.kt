package com.maxtouch.logger.log

import android.content.Context
import com.maxtouch.logger.capture.EventSample
import com.maxtouch.logger.capture.MotionEventCapture
import java.io.BufferedWriter
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/** Formats the writer is allowed to emit for a session. */
data class LogFormats(
    val jsonl: Boolean = true,
    val csv: Boolean = true,
)

/**
 * Owns the on-disk log for a capture session: a dedicated writer thread drains
 * a bounded queue of [EventSample]s, serializes them off the input thread, and
 * writes size-rotated JSONL and/or CSV files.
 *
 * Serialization is done on the writer thread so the accessibility service's
 * input callback returns as fast as possible — the queue is the only work done
 * on the hot path.
 */
class LogManager(
    context: Context,
    private val capture: MotionEventCapture,
) {
    private val appContext = context.applicationContext
    val logDir: File = File(
        appContext.getExternalFilesDir(null) ?: appContext.filesDir,
        "touch_logs",
    ).apply { mkdirs() }

    private val queue = ArrayBlockingQueue<EventSample>(QUEUE_CAPACITY)
    private val auxQueue = ArrayBlockingQueue<String>(AUX_QUEUE_CAPACITY)
    @Volatile private var worker: Thread? = null
    @Volatile private var running = false
    @Volatile private var auxEnabled = false

    val samplesWritten = AtomicLong(0)
    val bytesWritten = AtomicLong(0)
    val dropped = AtomicLong(0)
    @Volatile var currentFileName: String? = null
        private set
    @Volatile var sessionId: String? = null
        private set

    fun isRunning(): Boolean = running

    @Synchronized
    fun startSession(
        formats: LogFormats,
        logAuxEvents: Boolean = true,
        maxFileBytes: Long = DEFAULT_MAX_FILE_BYTES,
    ) {
        if (running) return
        logDir.mkdirs()
        val id = SESSION_FMT.format(System.currentTimeMillis())
        sessionId = id
        samplesWritten.set(0)
        bytesWritten.set(0)
        dropped.set(0)
        queue.clear()
        auxQueue.clear()
        auxEnabled = logAuxEvents

        val jsonl = if (formats.jsonl) RollingFile(logDir, "touch_$id", "jsonl", maxFileBytes, null) else null
        val csv = if (formats.csv) RollingFile(logDir, "touch_$id", "csv", maxFileBytes, MotionEventCapture.CSV_HEADER) else null
        val aux = if (logAuxEvents) RollingFile(logDir, "events_$id", "jsonl", maxFileBytes, null) else null
        running = true

        worker = Thread({ drain(jsonl, csv, aux) }, "touchlog-writer").apply {
            priority = Thread.NORM_PRIORITY - 1
            start()
        }
    }

    /** Hot-path enqueue. Never blocks the caller; overflow is counted, not awaited. */
    fun submit(sample: EventSample) {
        if (!running) return
        if (!queue.offer(sample)) dropped.incrementAndGet()
    }

    /** Enqueue a pre-serialized auxiliary JSON line (e.g. an accessibility event). */
    fun submitAux(jsonLine: String) {
        if (!running || !auxEnabled) return
        if (!auxQueue.offer(jsonLine)) dropped.incrementAndGet()
    }

    @Synchronized
    fun stopSession() {
        if (!running) return
        running = false
        worker?.let {
            it.interrupt()
            runCatching { it.join(3000) }
        }
        worker = null
        currentFileName = null
    }

    private fun drain(jsonl: RollingFile?, csv: RollingFile?, aux: RollingFile?) {
        val sb = StringBuilder(4096)
        var lastFlush = System.nanoTime()
        try {
            while (running || queue.isNotEmpty() || auxQueue.isNotEmpty()) {
                drainAux(aux)
                val sample = queue.poll(200, TimeUnit.MILLISECONDS) ?: run {
                    maybeFlush(jsonl, csv, aux)
                    lastFlush = System.nanoTime()
                    null
                } ?: continue

                if (jsonl != null) {
                    sb.setLength(0)
                    capture.appendJsonl(sb, sample)
                    sb.append('\n')
                    val n = jsonl.write(sb)
                    bytesWritten.addAndGet(n.toLong())
                    currentFileName = jsonl.currentName
                }
                if (csv != null) {
                    sb.setLength(0)
                    capture.appendCsv(sb, sample)
                    val n = csv.write(sb)
                    bytesWritten.addAndGet(n.toLong())
                    if (jsonl == null) currentFileName = csv.currentName
                }
                samplesWritten.incrementAndGet()

                if (System.nanoTime() - lastFlush > FLUSH_INTERVAL_NANOS) {
                    maybeFlush(jsonl, csv, aux)
                    lastFlush = System.nanoTime()
                }
            }
        } catch (_: InterruptedException) {
            // Expected on stopSession(); fall through to flush/close.
        } finally {
            // Drain anything still queued before closing.
            drainAux(aux)
            while (true) {
                val sample = queue.poll() ?: break
                jsonl?.let { sb.setLength(0); capture.appendJsonl(sb, sample); sb.append('\n'); it.write(sb) }
                csv?.let { sb.setLength(0); capture.appendCsv(sb, sample); it.write(sb) }
            }
            jsonl?.close()
            csv?.close()
            aux?.close()
        }
    }

    private fun drainAux(aux: RollingFile?) {
        if (aux == null) return
        while (true) {
            val line = auxQueue.poll() ?: break
            val n = aux.write(line)
            bytesWritten.addAndGet(n.toLong())
        }
    }

    private fun maybeFlush(jsonl: RollingFile?, csv: RollingFile?, aux: RollingFile?) {
        jsonl?.flush()
        csv?.flush()
        aux?.flush()
    }

    fun listLogFiles(): List<File> =
        logDir.listFiles()?.filter { it.isFile }?.sortedByDescending { it.lastModified() } ?: emptyList()

    fun totalBytesOnDisk(): Long = listLogFiles().sumOf { it.length() }

    @Synchronized
    fun clearLogs(): Int {
        val files = listLogFiles()
        var removed = 0
        for (f in files) {
            // Never delete files belonging to an active session.
            if (running && sessionId != null && f.name.contains(sessionId!!)) continue
            if (f.delete()) removed++
        }
        return removed
    }

    /** A size-rotated append-only file: rolls to the next index at [maxBytes]. */
    private class RollingFile(
        private val dir: File,
        private val prefix: String,
        private val ext: String,
        private val maxBytes: Long,
        private val header: String?,
    ) {
        private var index = 0
        private var written = 0L
        private var writer: BufferedWriter = openNext()
        var currentName: String = "$prefix-000.$ext"
            private set

        private fun openNext(): BufferedWriter {
            val name = "%s-%03d.%s".format(prefix, index, ext)
            currentName = name
            val file = File(dir, name)
            val w = BufferedWriter(
                OutputStreamWriter(FileOutputStream(file, true), StandardCharsets.UTF_8),
                1 shl 16,
            )
            written = file.length()
            if (written == 0L && header != null) {
                w.write(header)
                written += header.length.toLong()
            }
            return w
        }

        /** @return number of chars written (approx bytes for rotation accounting). */
        fun write(sb: CharSequence): Int {
            if (written >= maxBytes) {
                runCatching { writer.flush(); writer.close() }
                index++
                writer = openNext()
            }
            writer.append(sb)
            val n = sb.length
            written += n
            return n
        }

        fun flush() {
            runCatching { writer.flush() }
        }

        fun close() {
            runCatching { writer.flush(); writer.close() }
        }
    }

    companion object {
        private const val QUEUE_CAPACITY = 200_000
        private const val AUX_QUEUE_CAPACITY = 50_000
        private const val DEFAULT_MAX_FILE_BYTES = 8L * 1024 * 1024 // 8 MiB per file
        private val FLUSH_INTERVAL_NANOS = TimeUnit.MILLISECONDS.toNanos(750)
        private val SESSION_FMT = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US)
    }
}

package com.maxtouch.logger.capture

import android.util.Log
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

/**
 * Optional root-only capture path that taps the kernel evdev layer directly via
 * `getevent -lt`, streaming the raw multitouch protocol (ABS_MT_*, BTN_TOUCH,
 * tracking IDs, raw pressure/major/minor) with kernel timestamps.
 *
 * This is strictly additive to the accessibility path and is the highest-
 * fidelity source available on-device: it sees samples exactly as the digitizer
 * driver reports them, before any framework batching, filtering or resampling.
 * It requires a rooted device and does nothing (reporting unavailable) otherwise.
 */
class RawEvdevReader(private val logDir: File) {

    val linesWritten = AtomicLong(0)
    @Volatile private var process: Process? = null
    @Volatile private var reader: Thread? = null
    @Volatile private var running = false

    fun isRunning(): Boolean = running

    /** Best-effort check that a working `su` granting uid 0 is present. */
    fun isRootAvailable(): Boolean = try {
        val p = ProcessBuilder("su", "-c", "id").redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().use { it.readText() }
        val finished = p.waitFor(2500, java.util.concurrent.TimeUnit.MILLISECONDS)
        if (!finished) p.destroyForcibly()
        out.contains("uid=0")
    } catch (t: Throwable) {
        Log.d(TAG, "root check failed: ${t.message}")
        false
    }

    @Synchronized
    fun start(sessionId: String, onLine: ((String) -> Unit)? = null): Boolean {
        if (running) return true
        return try {
            val file = File(logDir, "raw_getevent_$sessionId.log")
            val out = BufferedWriter(
                OutputStreamWriter(FileOutputStream(file, true), StandardCharsets.UTF_8),
                1 shl 15,
            )
            // -l label type/code names, -t add kernel timestamps; no device arg =>
            // stream every input device on the machine.
            val p = ProcessBuilder("su", "-c", "getevent -lt")
                .redirectErrorStream(true)
                .start()
            process = p
            running = true
            linesWritten.set(0)

            reader = Thread({ readLoop(p, out, onLine) }, "raw-evdev-reader").apply {
                priority = Thread.NORM_PRIORITY - 1
                start()
            }
            true
        } catch (t: Throwable) {
            Log.w(TAG, "failed to start raw evdev reader: ${t.message}")
            running = false
            false
        }
    }

    private fun readLoop(p: Process, out: BufferedWriter, onLine: ((String) -> Unit)?) {
        val stamp = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
        try {
            val br: BufferedReader = InputStreamReader(p.inputStream, StandardCharsets.UTF_8).buffered()
            out.write("# raw getevent capture started ${stamp.format(System.currentTimeMillis())}\n")
            var line = br.readLine()
            while (running && line != null) {
                out.write(line)
                out.write("\n")
                val n = linesWritten.incrementAndGet()
                if (n % 256 == 0L) out.flush()
                onLine?.invoke(line)
                line = br.readLine()
            }
        } catch (t: Throwable) {
            Log.d(TAG, "raw read loop ended: ${t.message}")
        } finally {
            runCatching { out.flush(); out.close() }
        }
    }

    @Synchronized
    fun stop() {
        if (!running) return
        running = false
        runCatching { process?.destroy() }
        process = null
        reader?.let {
            it.interrupt()
            runCatching { it.join(1500) }
        }
        reader = null
    }

    companion object {
        private const val TAG = "RawEvdevReader"
    }
}

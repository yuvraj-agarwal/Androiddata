package com.maxtouch.logger

import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import android.view.MotionEvent
import android.view.accessibility.AccessibilityEvent
import com.maxtouch.logger.capture.EventSample
import com.maxtouch.logger.capture.MotionEventCapture
import com.maxtouch.logger.capture.RawEvdevReader
import com.maxtouch.logger.log.LogFormats
import com.maxtouch.logger.log.LogManager
import com.maxtouch.logger.service.CaptureForegroundService
import com.maxtouch.logger.stats.LiveSnapshot
import com.maxtouch.logger.stats.PointerViz
import com.maxtouch.logger.util.AppPrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

/** User-configurable capture options, mirrored from [AppPrefs] for the UI. */
data class CaptureConfig(
    val consentAccepted: Boolean,
    val jsonl: Boolean,
    val csv: Boolean,
    val historical: Boolean,
    val accessibilityEvents: Boolean,
    val rootEvdev: Boolean,
)

/**
 * Process-wide coordinator shared by the accessibility service (producer) and
 * the Compose UI (consumer). It owns the capture pipeline, the session
 * lifecycle, live statistics, and the optional root path.
 *
 * The design keeps the input callback cheap: [onMotionEvent] only expands the
 * event and enqueues samples; rate computation and UI snapshots happen on a
 * separate low-frequency ticker so a high-rate digitizer never floods Compose.
 */
object CaptureController {

    private const val TAG = "CaptureController"

    private lateinit var appContext: Context
    private lateinit var prefs: AppPrefs
    private val capture = MotionEventCapture()
    lateinit var logManager: LogManager
        private set
    private lateinit var rawReader: RawEvdevReader
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _snapshot = MutableStateFlow(LiveSnapshot())
    val snapshot: StateFlow<LiveSnapshot> = _snapshot.asStateFlow()

    private val _config = MutableStateFlow(
        CaptureConfig(false, true, true, true, true, false),
    )
    val config: StateFlow<CaptureConfig> = _config.asStateFlow()

    // Counters (session-scoped).
    private val totalEvents = AtomicLong(0)
    private val totalSamples = AtomicLong(0)
    private val totalPointerRows = AtomicLong(0)

    @Volatile private var lastSample: EventSample? = null
    @Volatile private var serviceConnected = false
    @Volatile private var capturing = false
    @Volatile private var sessionStartMs: Long? = null
    @Volatile private var displayW = 0
    @Volatile private var displayH = 0
    @Volatile private var rootActive = false

    private var tickerJob: Job? = null
    private var initialized = false

    @Synchronized
    fun init(context: Context) {
        if (initialized) return
        appContext = context.applicationContext
        prefs = AppPrefs(appContext)
        logManager = LogManager(appContext, capture)
        rawReader = RawEvdevReader(logManager.logDir)
        _config.value = CaptureConfig(
            consentAccepted = prefs.consentAccepted,
            jsonl = prefs.writeJsonl,
            csv = prefs.writeCsv,
            historical = prefs.captureHistorical,
            accessibilityEvents = prefs.logAccessibilityEvents,
            rootEvdev = prefs.rootEvdev,
        )
        initialized = true
        startTicker()
        publish()
    }

    fun isCapturing(): Boolean = capturing

    // ---- Configuration -------------------------------------------------------

    fun setConsent(accepted: Boolean) = updateConfig { prefs.consentAccepted = accepted; it.copy(consentAccepted = accepted) }
    fun setJsonl(v: Boolean) = updateConfig { prefs.writeJsonl = v; it.copy(jsonl = v) }
    fun setCsv(v: Boolean) = updateConfig { prefs.writeCsv = v; it.copy(csv = v) }
    fun setHistorical(v: Boolean) = updateConfig { prefs.captureHistorical = v; it.copy(historical = v) }
    fun setAccessibilityEvents(v: Boolean) = updateConfig { prefs.logAccessibilityEvents = v; it.copy(accessibilityEvents = v) }
    fun setRootEvdev(v: Boolean) = updateConfig { prefs.rootEvdev = v; it.copy(rootEvdev = v) }

    private inline fun updateConfig(transform: (CaptureConfig) -> CaptureConfig) {
        _config.value = transform(_config.value)
    }

    fun isRootAvailable(): Boolean = if (::rawReader.isInitialized) rawReader.isRootAvailable() else false

    // ---- Service wiring ------------------------------------------------------

    fun setServiceConnected(connected: Boolean) {
        serviceConnected = connected
        publish()
    }

    fun setDisplaySize(width: Int, height: Int) {
        displayW = width
        displayH = height
    }

    // ---- Session lifecycle ---------------------------------------------------

    @Synchronized
    fun startSession() {
        if (capturing) return
        val cfg = _config.value
        val formats = LogFormats(
            jsonl = cfg.jsonl || !cfg.csv, // guarantee at least one output
            csv = cfg.csv,
        )
        capture.resetSequence()
        totalEvents.set(0)
        totalSamples.set(0)
        totalPointerRows.set(0)
        lastSample = null
        logManager.startSession(formats, logAuxEvents = cfg.accessibilityEvents)
        sessionStartMs = System.currentTimeMillis()
        capturing = true

        // Keep the process alive + show the ongoing status notification.
        val intent = Intent(appContext, CaptureForegroundService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            appContext.startForegroundService(intent)
        } else {
            appContext.startService(intent)
        }

        if (cfg.rootEvdev) startRoot()
        publish()
        Log.i(TAG, "capture session started")
    }

    private fun startRoot() {
        scope.launch {
            if (!rawReader.isRootAvailable()) {
                Log.w(TAG, "root requested but unavailable")
                return@launch
            }
            val id = logManager.sessionId ?: return@launch
            rootActive = rawReader.start(id)
            publish()
        }
    }

    @Synchronized
    fun stopSession() {
        if (!capturing) return
        capturing = false
        rawReader.stop()
        rootActive = false
        logManager.stopSession()
        sessionStartMs = null
        appContext.stopService(Intent(appContext, CaptureForegroundService::class.java))
        publish()
        Log.i(TAG, "capture session stopped")
    }

    fun toggleSession() {
        if (capturing) stopSession() else startSession()
    }

    // ---- Producer callbacks (input thread) -----------------------------------

    fun onMotionEvent(event: MotionEvent) {
        val cap = capturing
        val history = cap && _config.value.historical
        val samples = capture.expand(event, history)
        if (samples.isEmpty()) return
        lastSample = samples.last()
        if (!cap) return // update live preview without writing logs
        totalEvents.incrementAndGet()
        for (s in samples) {
            logManager.submit(s)
            totalSamples.incrementAndGet()
            totalPointerRows.addAndGet(s.pointers.size.toLong())
        }
    }

    fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (!capturing || !_config.value.accessibilityEvents) return
        val line = buildString(160) {
            append('{')
            append("\"wall_ms\":").append(System.currentTimeMillis()).append(',')
            append("\"event_ms\":").append(event.eventTime).append(',')
            append("\"type\":\"").append(AccessibilityEvent.eventTypeToString(event.eventType)).append("\",")
            append("\"pkg\":\"").append(jsonSafe(event.packageName?.toString())).append("\",")
            append("\"class\":\"").append(jsonSafe(event.className?.toString())).append('"')
            append('}')
        }
        logManager.submitAux(line)
    }

    private fun jsonSafe(s: String?): String =
        (s ?: "").replace("\\", "\\\\").replace("\"", "\\\"")

    // ---- Snapshot ticker -----------------------------------------------------

    private fun startTicker() {
        if (tickerJob != null) return
        tickerJob = scope.launch {
            var prevEvents = 0L
            var prevSamples = 0L
            var prevNanos = System.nanoTime()
            var peak = 0.0
            var diskTick = 0
            var cachedDiskBytes = 0L
            while (isActive) {
                // Fast while recording, moderate for live preview, slow when idle.
                delay(
                    when {
                        capturing -> TICK_MS
                        serviceConnected -> 500L
                        else -> 1000L
                    },
                )
                val now = System.nanoTime()
                val dt = (now - prevNanos).coerceAtLeast(1) / 1_000_000_000.0
                val ev = totalEvents.get()
                val sm = totalSamples.get()
                val eps = (ev - prevEvents) / dt
                val sps = (sm - prevSamples) / dt
                if (sps > peak) peak = sps
                prevEvents = ev; prevSamples = sm; prevNanos = now

                if (diskTick % DISK_TICK_EVERY == 0) {
                    cachedDiskBytes = runCatching { logManager.totalBytesOnDisk() }.getOrDefault(cachedDiskBytes)
                }
                diskTick++

                publish(eps, sps, peak, cachedDiskBytes)
            }
        }
    }

    private fun activePointers(): List<PointerViz> {
        val s = lastSample ?: return emptyList()
        val fresh = System.currentTimeMillis() - s.wallClockMs < ACTIVE_WINDOW_MS
        if (!fresh) return emptyList()
        when (s.actionMasked) {
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> return emptyList()
        }
        val skipId = if (s.actionMasked == MotionEvent.ACTION_POINTER_UP) {
            s.pointers.getOrNull(s.actionIndex)?.pointerId
        } else {
            null
        }
        return s.pointers
            .asSequence()
            .filter { skipId == null || it.pointerId != skipId }
            .map {
                PointerViz(
                    it.pointerId,
                    it.x,
                    it.y,
                    it.pressure,
                    com.maxtouch.logger.capture.MotionNames.toolType(it.toolType),
                )
            }
            .toList()
    }

    private fun publish(
        eps: Double = _snapshot.value.eventsPerSec,
        sps: Double = _snapshot.value.samplesPerSec,
        peak: Double = _snapshot.value.peakSamplesPerSec,
        diskBytes: Long = _snapshot.value.bytesOnDisk,
    ) {
        if (!initialized) return
        val s = lastSample
        _snapshot.value = LiveSnapshot(
            serviceConnected = serviceConnected,
            capturing = capturing,
            sessionStartMs = sessionStartMs,
            totalEvents = totalEvents.get(),
            totalSamples = totalSamples.get(),
            totalPointerRows = totalPointerRows.get(),
            eventsPerSec = if (capturing) eps else 0.0,
            samplesPerSec = if (capturing) sps else 0.0,
            peakSamplesPerSec = peak,
            activePointers = activePointers(),
            lastAction = s?.action ?: "—",
            lastDeviceName = s?.deviceName ?: "—",
            lastSource = s?.sourceName ?: "—",
            displayWidthPx = displayW,
            displayHeightPx = displayH,
            bytesWritten = logManager.bytesWritten.get(),
            bytesOnDisk = diskBytes,
            droppedSamples = logManager.dropped.get(),
            currentFile = logManager.currentFileName,
            rootActive = rootActive,
            rootLines = if (::rawReader.isInitialized) rawReader.linesWritten.get() else 0,
        )
    }

    private const val TICK_MS = 250L
    private const val DISK_TICK_EVERY = 8 // ~ every 2 s
    private const val ACTIVE_WINDOW_MS = 350L
}

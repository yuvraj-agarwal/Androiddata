package com.maxtouch.logger.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maxtouch.logger.CaptureConfig
import com.maxtouch.logger.stats.LiveSnapshot
import com.maxtouch.logger.util.Format
import java.io.File
import kotlin.math.min

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    snapshot: LiveSnapshot,
    config: CaptureConfig,
    serviceEnabled: Boolean,
    notifGranted: Boolean,
    rootAvailable: Boolean?,
    logFiles: List<File>,
    onToggleCapture: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onRequestNotif: () -> Unit,
    onAcceptConsent: () -> Unit,
    onSetJsonl: (Boolean) -> Unit,
    onSetCsv: (Boolean) -> Unit,
    onSetHistorical: (Boolean) -> Unit,
    onSetA11y: (Boolean) -> Unit,
    onSetRoot: (Boolean) -> Unit,
    onCheckRoot: () -> Unit,
    onShareAll: () -> Unit,
    onShareFile: (File) -> Unit,
    onClearLogs: () -> Unit,
    onRefresh: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("MaxTouch Logger", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxWidth().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
        ) {
            if (!config.consentAccepted) {
                item { ConsentCard(onAcceptConsent) }
            }

            item { CaptureButton(snapshot, enabled = config.consentAccepted && serviceEnabled, onToggleCapture) }

            item {
                SetupCard(
                    serviceEnabled = serviceEnabled,
                    notifGranted = notifGranted,
                    onOpenAccessibility = onOpenAccessibility,
                    onRequestNotif = onRequestNotif,
                )
            }

            item { LiveCard(snapshot) }

            item { VisualizerCard(snapshot) }

            item {
                OptionsCard(
                    config = config,
                    rootAvailable = rootAvailable,
                    enabled = !snapshot.capturing,
                    onSetJsonl = onSetJsonl,
                    onSetCsv = onSetCsv,
                    onSetHistorical = onSetHistorical,
                    onSetA11y = onSetA11y,
                    onSetRoot = onSetRoot,
                    onCheckRoot = onCheckRoot,
                )
            }

            item {
                LogsHeader(
                    fileCount = logFiles.size,
                    totalBytes = logFiles.sumOf { it.length() },
                    onShareAll = onShareAll,
                    onClear = onClearLogs,
                    onRefresh = onRefresh,
                )
            }
            items(logFiles, key = { it.absolutePath }) { file ->
                LogFileRow(file = file, onShare = { onShareFile(file) })
            }

            item { FooterNote() }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                title.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 1.2.sp,
            )
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun ConsentCard(onAccept: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, null, tint = MaterialTheme.colorScheme.tertiary)
                Spacer(Modifier.width(8.dp))
                Text("Before you start", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "This tool records system-wide touch, stylus, mouse and touchpad input across every app while a session is active. " +
                    "Use it only on a device you own or are explicitly authorized to instrument. Logs stay on this device until you share them.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = onAccept, modifier = Modifier.fillMaxWidth()) {
                Text("I understand — enable")
            }
        }
    }
}

@Composable
private fun CaptureButton(snapshot: LiveSnapshot, enabled: Boolean, onToggle: () -> Unit) {
    val capturing = snapshot.capturing
    val container = if (capturing) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val sessionMs = snapshot.sessionStartMs?.let { System.currentTimeMillis() - it } ?: 0L
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Button(
            onClick = onToggle,
            enabled = enabled,
            colors = ButtonDefaults.buttonColors(containerColor = container),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().height(64.dp),
        ) {
            Icon(if (capturing) Icons.Default.Stop else Icons.Default.PlayArrow, null)
            Spacer(Modifier.width(10.dp))
            Text(
                if (capturing) "Stop recording" else "Start recording",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            when {
                capturing -> "Recording • ${Format.duration(sessionMs)}"
                !enabled -> "Enable the accessibility service to begin"
                else -> "Armed — live preview active, not writing"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SetupCard(
    serviceEnabled: Boolean,
    notifGranted: Boolean,
    onOpenAccessibility: () -> Unit,
    onRequestNotif: () -> Unit,
) {
    SectionCard("Setup") {
        StatusRow(
            label = "Accessibility capture service",
            ok = serviceEnabled,
            okText = "Enabled",
            actionText = "Open settings",
            onAction = onOpenAccessibility,
        )
        Spacer(Modifier.height(10.dp))
        StatusRow(
            label = "Notification permission",
            ok = notifGranted,
            okText = "Granted",
            actionText = "Grant",
            onAction = onRequestNotif,
        )
    }
}

@Composable
private fun StatusRow(
    label: String,
    ok: Boolean,
    okText: String,
    actionText: String,
    onAction: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Icon(
            if (ok) Icons.Default.CheckCircle else Icons.Default.Warning,
            null,
            tint = if (ok) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary,
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
            Text(
                if (ok) okText else "Not enabled",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        if (!ok) {
            TextButton(onClick = onAction) { Text(actionText) }
        }
    }
}

@Composable
private fun LiveCard(s: LiveSnapshot) {
    SectionCard("Live metrics") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(Modifier.weight(1f), "Samples/s", Format.rate(s.samplesPerSec), MaterialTheme.colorScheme.primary)
            StatTile(Modifier.weight(1f), "Events/s", Format.rate(s.eventsPerSec), MaterialTheme.colorScheme.secondary)
            StatTile(Modifier.weight(1f), "Pointers", s.activePointers.size.toString(), MaterialTheme.colorScheme.tertiary)
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(Modifier.weight(1f), "Total samples", Format.count(s.totalSamples))
            StatTile(Modifier.weight(1f), "Peak/s", Format.rate(s.peakSamplesPerSec))
            StatTile(Modifier.weight(1f), "Dropped", Format.count(s.droppedSamples))
        }
        Spacer(Modifier.height(12.dp))
        KeyVal("Last action", s.lastAction)
        KeyVal("Input device", s.lastDeviceName)
        KeyVal("Source", s.lastSource)
        KeyVal("Written this session", Format.bytes(s.bytesWritten))
        KeyVal("On disk (all sessions)", Format.bytes(s.bytesOnDisk))
        if (s.rootActive) KeyVal("Root evdev lines", Format.count(s.rootLines))
        s.currentFile?.let { KeyVal("Current file", it) }
    }
}

@Composable
private fun VisualizerCard(s: LiveSnapshot) {
    val outline = MaterialTheme.colorScheme.outline
    val finger = MaterialTheme.colorScheme.primary
    val stylus = MaterialTheme.colorScheme.tertiary
    val mouse = MaterialTheme.colorScheme.secondary
    val other = MaterialTheme.colorScheme.onSurfaceVariant
    SectionCard("Live touch preview") {
        Box(
            Modifier
                .fillMaxWidth()
                .height(240.dp)
                .clip(RoundedCornerShape(14.dp)),
        ) {
            Canvas(Modifier.fillMaxWidth().height(240.dp)) {
                val dw = s.displayWidthPx.toFloat()
                val dh = s.displayHeightPx.toFloat()
                if (dw <= 0f || dh <= 0f) return@Canvas
                val scale = min(size.width / dw, size.height / dh)
                val boundW = dw * scale
                val boundH = dh * scale
                val offX = (size.width - boundW) / 2f
                val offY = (size.height - boundH) / 2f
                drawRect(
                    color = outline,
                    topLeft = Offset(offX, offY),
                    size = Size(boundW, boundH),
                    style = Stroke(width = 2f),
                )
                for (p in s.activePointers) {
                    val cx = offX + p.x * scale
                    val cy = offY + p.y * scale
                    val color = when (p.tool) {
                        "stylus", "eraser" -> stylus
                        "mouse" -> mouse
                        "finger" -> finger
                        else -> other
                    }
                    val radius = 14f + p.pressure.coerceIn(0f, 1f) * 46f
                    drawCircle(color = color.copy(alpha = 0.25f), radius = radius, center = Offset(cx, cy))
                    drawCircle(color = color, radius = 6f, center = Offset(cx, cy))
                }
            }
            if (s.activePointers.isEmpty()) {
                Text(
                    if (s.displayWidthPx == 0) "Enable the service to preview touches"
                    else "Touch anywhere on the device",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }
    }
}

@Composable
private fun OptionsCard(
    config: CaptureConfig,
    rootAvailable: Boolean?,
    enabled: Boolean,
    onSetJsonl: (Boolean) -> Unit,
    onSetCsv: (Boolean) -> Unit,
    onSetHistorical: (Boolean) -> Unit,
    onSetA11y: (Boolean) -> Unit,
    onSetRoot: (Boolean) -> Unit,
    onCheckRoot: () -> Unit,
) {
    SectionCard(if (enabled) "Capture options" else "Capture options (stop to change)") {
        SwitchRow("JSONL output", "One rich JSON object per motion sample", config.jsonl, enabled, onSetJsonl)
        SwitchRow("CSV output", "Flat one-row-per-pointer table", config.csv, enabled, onSetCsv)
        SwitchRow(
            "Historical samples",
            "Expand every batched sub-sample for maximum temporal resolution",
            config.historical, enabled, onSetHistorical,
        )
        SwitchRow(
            "Accessibility events",
            "Also log clicks, scrolls and gesture markers with app package",
            config.accessibilityEvents, enabled, onSetA11y,
        )
        SwitchRow(
            "Raw kernel capture (root)",
            when (rootAvailable) {
                true -> "Root detected — taps /dev/input via getevent"
                false -> "Root not available on this device"
                null -> "Requires root; tap Check to detect"
            },
            config.rootEvdev, enabled, onSetRoot,
        )
        Spacer(Modifier.height(4.dp))
        TextButton(onClick = onCheckRoot, enabled = enabled) { Text("Check root availability") }
    }
}

@Composable
private fun LogsHeader(
    fileCount: Int,
    totalBytes: Long,
    onShareAll: () -> Unit,
    onClear: () -> Unit,
    onRefresh: () -> Unit,
) {
    SectionCard("Logs") {
        Text(
            "$fileCount file(s) • ${Format.bytes(totalBytes)}",
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onShareAll, enabled = fileCount > 0) {
                Icon(Icons.Default.Share, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Share all")
            }
            OutlinedButton(onClick = onRefresh) {
                Icon(Icons.Default.Refresh, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Refresh")
            }
            OutlinedButton(
                onClick = onClear,
                enabled = fileCount > 0,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Icon(Icons.Default.Delete, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Clear")
            }
        }
    }
}

@Composable
private fun LogFileRow(file: File, onShare: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    file.name,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace,
                )
                Text(
                    Format.bytes(file.length()),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            TextButton(onClick = onShare) {
                Icon(Icons.Default.Share, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Share")
            }
        }
    }
}

@Composable
private fun FooterNote() {
    Text(
        "Captured fields per sample: timestamps (wall/event/nanos/down), action, pointer id & tool type, " +
            "x/y and raw x/y, pressure, size, touch & tool major/minor, orientation, tilt, hover distance, " +
            "device/source/display, button & meta state, classification, and all extra axes — including every " +
            "batched historical sub-sample. Logs are stored privately under the app's files directory.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Start,
        modifier = Modifier.padding(top = 4.dp, bottom = 24.dp),
    )
}

@Composable
private fun StatTile(modifier: Modifier, label: String, value: String, accent: Color? = null) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier,
    ) {
        Column(Modifier.padding(vertical = 12.dp, horizontal = 12.dp)) {
            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent ?: MaterialTheme.colorScheme.onSurface,
            )
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun KeyVal(key: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(key, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Text(
            value,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.4f),
        )
    }
}

@Composable
private fun SwitchRow(
    label: String,
    desc: String,
    checked: Boolean,
    enabled: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
            Text(desc, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}

package com.touchlab.ux.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.touchlab.analytics.model.ConsentSnapshot
import com.touchlab.analytics.model.GestureEvent
import com.touchlab.analytics.model.HeatmapCell
import com.touchlab.analytics.model.SessionSummary
import com.touchlab.ux.DashboardUiState
import com.touchlab.ux.ExportFormat

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    state: DashboardUiState,
    consent: ConsentSnapshot?,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onRefresh: () -> Unit,
    onExport: (ExportFormat) -> Unit,
    onErase: () -> Unit,
    onRevoke: () -> Unit,
    onToggleTouch: (Boolean) -> Unit,
    onToggleGestures: (Boolean) -> Unit,
    onToggleDevice: (Boolean) -> Unit,
    onOpenPlayground: () -> Unit
) {
    val context = LocalContext.current
    val pulse by animateFloatAsState(
        targetValue = if (state.recording) 1f else 0.35f,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "pulse"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("TouchLab", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
                Text(
                    if (state.recording) "Live research session" else "Session idle",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box(
                modifier = Modifier
                    .height(14.dp)
                    .width(14.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = pulse))
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            MetricBlock("Sessions", state.sessionCount.toString(), Modifier.weight(1f))
            MetricBlock("Touches", state.touchCount.toString(), Modifier.weight(1f))
            MetricBlock("Gestures", state.gestureCount.toString(), Modifier.weight(1f))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (state.recording) {
                Button(onClick = onStop) {
                    Icon(Icons.Outlined.Stop, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Stop")
                }
            } else {
                Button(onClick = onStart, enabled = consent?.researchConsentGranted == true) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Record")
                }
            }
            OutlinedButton(onClick = onRefresh) { Text("Refresh") }
            OutlinedButton(onClick = onOpenPlayground) { Text("Playground") }
        }

        SectionTitle("Capture controls")
        if (consent != null) {
            ToggleRow("Touch points", consent.touchCaptureEnabled, onToggleTouch)
            ToggleRow("Gestures", consent.gestureCaptureEnabled, onToggleGestures)
            ToggleRow("Device context", consent.deviceContextEnabled, onToggleDevice)
        }

        SectionTitle("Touch heatmap")
        HeatmapCanvas(cells = state.heatmap, cols = 24, rows = 40)

        SectionTitle("Export")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = false,
                onClick = { onExport(ExportFormat.JSON) },
                label = { Text("JSON snapshot") },
                leadingIcon = { Icon(Icons.Outlined.Download, null) }
            )
            FilterChip(
                selected = false,
                onClick = { onExport(ExportFormat.TOUCH_CSV) },
                label = { Text("Touches CSV") }
            )
            FilterChip(
                selected = false,
                onClick = { onExport(ExportFormat.GESTURE_CSV) },
                label = { Text("Gestures CSV") }
            )
        }

        SectionTitle("Recent sessions")
        if (state.summaries.isEmpty()) {
            Text("No sessions yet — open Playground and interact.", style = MaterialTheme.typography.bodyMedium)
        } else {
            state.summaries.take(5).forEach { SummaryRow(it) }
        }

        SectionTitle("Recent gestures")
        state.recentGestures.take(8).forEach { GestureRow(it) }

        SectionTitle("Privacy")
        OutlinedButton(onClick = onErase, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Outlined.DeleteForever, null)
            Spacer(Modifier.width(6.dp))
            Text("Erase collected data")
        }
        OutlinedButton(onClick = onRevoke, modifier = Modifier.fillMaxWidth()) {
            Text("Revoke consent & erase all")
        }

        state.message?.let {
            Text(it, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodyMedium)
        }

        // Keep context referenced for future direct shares from this screen.
        Spacer(Modifier.height(8.dp))
        Text(
            "Package ${context.packageName}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge)
}

@Composable
private fun MetricBlock(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Text(value, style = MaterialTheme.typography.headlineMedium)
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SummaryRow(summary: SessionSummary) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(12.dp)
    ) {
        Text(summary.sessionId.take(8) + "…", style = MaterialTheme.typography.titleMedium)
        Text(
            "${summary.touchCount} touches · ${summary.gestureCount} gestures · " +
                "${summary.taps} taps · ${summary.swipes} swipes · ${(summary.durationMs / 1000)}s",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun GestureRow(gesture: GestureEvent) {
    Text(
        "${gesture.type} on ${gesture.screenName} · ${"%.0f".format(gesture.distancePx)}px · ${gesture.durationMs}ms",
        style = MaterialTheme.typography.bodyMedium
    )
}

@Composable
fun HeatmapCanvas(cells: List<HeatmapCell>, cols: Int, rows: Int) {
    val cool = MaterialTheme.colorScheme.primary
    val hot = MaterialTheme.colorScheme.secondary
    val track = MaterialTheme.colorScheme.surfaceVariant

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(cols / rows.toFloat())
            .clip(RoundedCornerShape(18.dp))
            .background(track)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
    ) {
        val cellW = size.width / cols
        val cellH = size.height / rows
        if (cells.isEmpty()) {
            // idle grid wash
            drawRect(color = track)
            return@Canvas
        }
        cells.forEach { cell ->
            val t = cell.intensity.coerceIn(0f, 1f)
            val color = lerpColor(cool.copy(alpha = 0.25f), hot, t)
            drawRect(
                color = color,
                topLeft = Offset(cell.gridX * cellW, cell.gridY * cellH),
                size = Size(cellW + 0.5f, cellH + 0.5f)
            )
        }
    }
}

private fun lerpColor(a: Color, b: Color, t: Float): Color {
    return Color(
        red = a.red + (b.red - a.red) * t,
        green = a.green + (b.green - a.green) * t,
        blue = a.blue + (b.blue - a.blue) * t,
        alpha = a.alpha + (b.alpha - a.alpha) * t
    )
}

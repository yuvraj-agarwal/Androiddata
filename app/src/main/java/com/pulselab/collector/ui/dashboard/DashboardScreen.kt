package com.pulselab.collector.ui.dashboard

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.pulselab.collector.data.model.SessionSummary
import com.pulselab.collector.ui.UiState
import com.pulselab.collector.ui.components.AtmosphereBackground
import com.pulselab.collector.ui.components.BrandMark
import com.pulselab.collector.ui.components.SectionHeader
import com.pulselab.collector.ui.components.StatChip
import com.pulselab.collector.util.formatDuration
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    state: UiState,
    sensors: Map<String, Boolean>,
    onStartSession: (label: String) -> Unit,
    onExport: (sessionId: String) -> Unit,
    onDelete: (sessionId: String) -> Unit,
    onWipeAll: () -> Unit,
    onRevokeConsent: () -> Unit,
    onClearMessage: () -> Unit
) {
    val context = LocalContext.current
    var label by remember { mutableStateOf("") }
    var confirmWipe by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* proceed either way — location is optional */ }

    LaunchedEffect(Unit) { visible = true }

    Box(Modifier.fillMaxSize()) {
        AtmosphereBackground()
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn() + slideInVertically { it / 8 }
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Spacer(Modifier.height(36.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BrandMark()
                        IconButton(onClick = onRevokeConsent) {
                            Icon(Icons.Outlined.PrivacyTip, contentDescription = "Revoke consent")
                        }
                    }
                }
                item {
                    SectionHeader(
                        title = "Research dashboard",
                        subtitle = "Capture rich in-app interaction data for UX studies. Export JSON + CSV when a session ends."
                    )
                }
                item {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatChip("Touches", state.totalTouches.toString(), Modifier.weight(1f))
                        StatChip("Sensors", state.totalSensors.toString(), Modifier.weight(1f))
                        StatChip("Sessions", state.summaries.size.toString(), Modifier.weight(1f))
                    }
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("New capture session", style = MaterialTheme.typography.titleLarge)
                            OutlinedTextField(
                                value = label,
                                onValueChange = { label = it },
                                label = { Text("Session label") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                singleLine = true
                            )
                            Text(
                                "Available sensors: " + sensors.filter { it.value }.keys.joinToString(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    if (state.consent.collectLocation) {
                                        val needed = arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        ).filter {
                                            ContextCompat.checkSelfPermission(context, it) !=
                                                PackageManager.PERMISSION_GRANTED
                                        }
                                        if (needed.isNotEmpty()) {
                                            permissionLauncher.launch(needed.toTypedArray())
                                        }
                                    }
                                    onStartSession(label.ifBlank { "Session" })
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                                Spacer(Modifier.padding(6.dp))
                                Text("Start touch & sensor capture")
                            }
                        }
                    }
                }
                item {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Past sessions", style = MaterialTheme.typography.titleLarge)
                        TextButton(onClick = { confirmWipe = true }) {
                            Text("Wipe all")
                        }
                    }
                }
                if (state.summaries.isEmpty()) {
                    item {
                        Text(
                            "No sessions yet. Start a capture to record touch heatmaps and sensor streams.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(state.summaries, key = { it.session.id }) { summary ->
                    SessionRow(
                        summary = summary,
                        exporting = state.isExporting,
                        onExport = { onExport(summary.session.id) },
                        onDelete = { onDelete(summary.session.id) }
                    )
                }
                item { Spacer(Modifier.height(32.dp)) }
            }
        }

        state.message?.let { msg ->
            Snackbar(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp),
                action = {
                    TextButton(onClick = onClearMessage) { Text("OK") }
                }
            ) { Text(msg) }
        }
    }

    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text("Delete all research data?") },
            text = { Text("This permanently removes every session, touch point, and sensor sample from the device.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmWipe = false
                    onWipeAll()
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmWipe = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SessionRow(
    summary: SessionSummary,
    exporting: Boolean,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    val fmt = remember {
        SimpleDateFormat("MMM d · HH:mm", Locale.getDefault())
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(summary.session.label, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "${fmt.format(Date(summary.session.startedAt))} · ${formatDuration(summary.durationMs)} · " +
                    "${summary.touchCount} touches · ${summary.sensorCount} sensors",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = onExport,
                    enabled = !exporting && summary.session.endedAt != null,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null)
                    Spacer(Modifier.padding(4.dp))
                    Text("Export")
                }
                OutlinedButton(onClick = onDelete, shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Outlined.Delete, contentDescription = null)
                    Spacer(Modifier.padding(4.dp))
                    Text("Delete")
                }
            }
        }
    }
}

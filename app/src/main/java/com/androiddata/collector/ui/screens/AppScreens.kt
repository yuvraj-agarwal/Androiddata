package com.androiddata.collector.ui.screens

import android.annotation.SuppressLint
import android.view.MotionEvent
import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.androiddata.collector.export.DataExporter
import com.androiddata.collector.ui.CollectorViewModel
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

private object Routes {
    const val Consent = "consent"
    const val Lab = "lab"
    const val Dashboard = "dashboard"
    const val Export = "export"
    const val Privacy = "privacy"
}

@Composable
fun AppNavHost(viewModel: CollectorViewModel, hasConsent: Boolean) {
    if (!hasConsent) {
        ConsentScreen(viewModel = viewModel)
        return
    }

    val navController = rememberNavController()
    val tabs = listOf(
        Routes.Lab to Icons.Outlined.TouchApp,
        Routes.Dashboard to Icons.Outlined.Dashboard,
        Routes.Export to Icons.Outlined.IosShare,
        Routes.Privacy to Icons.Outlined.PrivacyTip
    )
    val labels = mapOf(
        Routes.Lab to "Lab",
        Routes.Dashboard to "Data",
        Routes.Export to "Export",
        Routes.Privacy to "Privacy"
    )

    val snackbar = remember { SnackbarHostState() }
    val message by viewModel.message.collectAsState()
    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            val backStack by navController.currentBackStackEntryAsState()
            val current = backStack?.destination?.route
            NavigationBar {
                tabs.forEach { (route, icon) ->
                    NavigationBarItem(
                        selected = current == route,
                        onClick = {
                            navController.navigate(route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(icon, contentDescription = labels[route]) },
                        label = { Text(labels[route].orEmpty()) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.Lab,
            modifier = Modifier.padding(padding)
        ) {
            composable(Routes.Lab) { TouchLabScreen(viewModel) }
            composable(Routes.Dashboard) { DashboardScreen(viewModel) }
            composable(Routes.Export) { ExportScreen(viewModel) }
            composable(Routes.Privacy) { PrivacyScreen(viewModel) }
        }
    }
}

@Composable
fun ConsentScreen(viewModel: CollectorViewModel) {
    var touch by remember { mutableStateOf(true) }
    var gesture by remember { mutableStateOf(true) }
    var sensor by remember { mutableStateOf(true) }
    var device by remember { mutableStateOf(true) }
    val brandAlpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        brandAlpha.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0B3D2E), Color(0xFF1B7A5A), Color(0xFFF3EFE6))
                )
            )
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(48.dp))
            Text(
                text = "TouchLab",
                style = MaterialTheme.typography.displayLarge,
                color = Color.White.copy(alpha = brandAlpha.value)
            )
            Text(
                text = "In-app interaction research",
                style = MaterialTheme.typography.headlineMedium,
                color = Color(0xFFE8F5EF)
            )
            Text(
                text = "Records touch points, gestures, optional sensors, and device profile only inside this app—after you opt in. No other-app monitoring, no hidden capture.",
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFFE8F5EF)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White.copy(alpha = 0.92f), MaterialTheme.shapes.large)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ConsentCheck("Touch coordinates & pressure", touch) { touch = it }
                ConsentCheck("Gesture classification", gesture) { gesture = it }
                ConsentCheck("Motion / environment sensors", sensor) { sensor = it }
                ConsentCheck("Device & display profile", device) { device = it }
            }

            Text(
                text = "You can pause sessions, change categories, export, or permanently delete local data anytime.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF102019)
            )

            Button(
                onClick = { viewModel.grantConsent(touch, gesture, sensor, device) },
                enabled = touch || gesture || sensor || device,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0B3D2E))
            ) {
                Text("I consent — start research mode")
            }
        }
    }
}

@Composable
private fun ConsentCheck(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TouchLabScreen(viewModel: CollectorViewModel) {
    val collecting by viewModel.isCollecting.collectAsState()
    val liveCount by viewModel.liveTouchCount.collectAsState()
    val lastGesture by viewModel.lastGesture.collectAsState()
    val trail = remember { mutableStateListOf<Offset>() }
    val accent = MaterialTheme.colorScheme.primary
    val pulse = remember { Animatable(0.92f) }

    LaunchedEffect(collecting) {
        if (collecting) {
            while (true) {
                pulse.animateTo(1.05f, tween(700))
                pulse.animateTo(0.92f, tween(700))
            }
        } else {
            pulse.snapTo(1f)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Touch capture lab") },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            actions = {
                FilterChip(
                    selected = collecting,
                    onClick = {
                        if (collecting) viewModel.stopSession() else viewModel.startSession()
                    },
                    label = { Text(if (collecting) "Recording" else "Start") },
                    leadingIcon = {
                        Icon(Icons.Outlined.Fingerprint, contentDescription = null)
                    }
                )
            }
        )

        Text(
            text = if (collecting) {
                "Draw anywhere. Live events: $liveCount" +
                    (lastGesture?.let { " · ${it.gestureType}" } ?: "")
            } else {
                "Start a session to record rich touch samples on this canvas."
            },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(16.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surfaceVariant,
                            MaterialTheme.colorScheme.background
                        )
                    ),
                    shape = MaterialTheme.shapes.extraLarge
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (trail.size > 1) {
                    val path = Path().apply {
                        moveTo(trail.first().x, trail.first().y)
                        for (i in 1 until trail.size) lineTo(trail[i].x, trail[i].y)
                    }
                    drawPath(path, color = accent.copy(alpha = 0.85f), style = Stroke(width = 8f))
                }
                trail.takeLast(12).forEachIndexed { index, point ->
                    drawCircle(
                        color = accent.copy(alpha = (index + 1) / 12f),
                        radius = (10f + index) * pulse.value,
                        center = point
                    )
                }
            }

            MotionEventCaptureBox(
                enabled = collecting,
                onMotion = { event, w, h ->
                    viewModel.onMotion(event, w, h, "lab_canvas")
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN,
                        MotionEvent.ACTION_MOVE,
                        MotionEvent.ACTION_UP -> {
                            trail += Offset(event.x, event.y)
                            while (trail.size > 500) trail.removeAt(0)
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            if (!collecting) {
                Text(
                    text = "Tap Start, then explore with finger or stylus",
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(onClick = { trail.clear() }, modifier = Modifier.weight(1f)) {
                Text("Clear trail")
            }
            Button(
                onClick = {
                    if (collecting) viewModel.stopSession() else viewModel.startSession()
                },
                modifier = Modifier.weight(1f)
            ) {
                Text(if (collecting) "Stop session" else "Start session")
            }
        }
    }
}

@SuppressLint("ClickableViewAccessibility")
@Composable
private fun MotionEventCaptureBox(
    enabled: Boolean,
    onMotion: (MotionEvent, Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val callback = remember { arrayOf(onMotion) }
    callback[0] = onMotion
    val enabledState = remember { booleanArrayOf(enabled) }
    enabledState[0] = enabled

    AndroidView(
        modifier = modifier,
        factory = { context ->
            object : View(context) {
                override fun onTouchEvent(event: MotionEvent): Boolean {
                    if (enabledState[0]) {
                        callback[0](event, width, height)
                    }
                    return true
                }
            }.also { it.isClickable = true }
        }
    )
}

@Composable
fun DashboardScreen(viewModel: CollectorViewModel) {
    val touchCount by viewModel.touchCount.collectAsState()
    val sensorCount by viewModel.sensorCount.collectAsState()
    val gestureCount by viewModel.gestureCount.collectAsState()
    val sessionCount by viewModel.sessionCount.collectAsState()
    val recent by viewModel.recentTouches.collectAsState()
    val device by viewModel.latestDevice.collectAsState()
    val sessions by viewModel.sessions.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Collected data", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Local-only inventory from consented sessions.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatChip("Touches", touchCount.toString(), Modifier.weight(1f))
                StatChip("Gestures", gestureCount.toString(), Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatChip("Sensors", sensorCount.toString(), Modifier.weight(1f))
                StatChip("Sessions", sessionCount.toString(), Modifier.weight(1f))
            }
        }
        item {
            Text("Device profile", style = MaterialTheme.typography.titleLarge)
            if (device == null) {
                Text("No snapshot yet — start a session.", style = MaterialTheme.typography.bodyMedium)
            } else {
                val d = device!!
                Text(
                    "${d.manufacturer} ${d.model} · Android ${d.androidVersion} (API ${d.sdkInt})",
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    "${d.screenWidthPx}×${d.screenHeightPx} @ ${d.densityDpi}dpi · ${d.refreshRateHz}Hz · ${d.touchscreenClassification}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "Battery ${d.batteryPercent}% · ${d.networkType} · RAM ${d.availableRamMb}/${d.totalRamMb} MB",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        item {
            Text("Recent touch events", style = MaterialTheme.typography.titleLarge)
        }
        items(recent) { t ->
            Text(
                "${t.action} p${t.pointerId} (${"%.1f".format(t.x)}, ${"%.1f".format(t.y)}) " +
                    "press=${"%.2f".format(t.pressure)} ${t.toolType}",
                style = MaterialTheme.typography.bodyMedium
            )
            HorizontalDivider()
        }
        item {
            Text("Sessions", style = MaterialTheme.typography.titleLarge)
        }
        items(sessions) { s ->
            val start = DateFormat.getDateTimeInstance().format(Date(s.startedAtMs))
            Text(
                "${s.label} · $start · touches=${s.touchCount} sensors=${s.sensorCount}",
                style = MaterialTheme.typography.bodyMedium
            )
            HorizontalDivider()
        }
    }
}

@Composable
private fun StatChip(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.large)
            .padding(16.dp)
    ) {
        Text(value, style = MaterialTheme.typography.headlineMedium)
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun ExportScreen(viewModel: CollectorViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sessions by viewModel.sessions.collectAsState()
    val exportPath by viewModel.exportPath.collectAsState()
    var busy by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Export", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Share JSON (full bundle) or CSV (touch points) from on-device storage. Nothing is uploaded automatically.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text("${sessions.size} session(s) available", style = MaterialTheme.typography.titleMedium)

        Button(
            enabled = !busy && sessions.isNotEmpty(),
            onClick = {
                busy = true
                scope.launch {
                    val payload = viewModel.buildExport(null)
                    val file = DataExporter.writeJson(context, payload)
                    viewModel.setExportPath(file.absolutePath)
                    DataExporter.shareFile(context, file, "application/json")
                    busy = false
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (busy) "Preparing…" else "Export JSON bundle") }

        OutlinedButton(
            enabled = !busy && sessions.isNotEmpty(),
            onClick = {
                busy = true
                scope.launch {
                    val payload = viewModel.buildExport(null)
                    val file = DataExporter.writeCsvTouches(context, payload)
                    viewModel.setExportPath(file.absolutePath)
                    DataExporter.shareFile(context, file, "text/csv")
                    busy = false
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Export touches CSV") }

        if (exportPath != null) {
            Text("Last file: $exportPath", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun PrivacyScreen(viewModel: CollectorViewModel) {
    val consent by viewModel.consent.collectAsState()
    var touch by remember(consent) { mutableStateOf(consent.collectTouch) }
    var gesture by remember(consent) { mutableStateOf(consent.collectGesture) }
    var sensor by remember(consent) { mutableStateOf(consent.collectSensor) }
    var device by remember(consent) { mutableStateOf(consent.collectDevice) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Privacy & control", style = MaterialTheme.typography.headlineMedium)
        Text(
            "TouchLab is designed for consented research. Collection stays inside this app process. There is no accessibility-service overlay, no keylogging of other apps, and no silent network upload.",
            style = MaterialTheme.typography.bodyMedium
        )

        Text("Active categories", style = MaterialTheme.typography.titleLarge)
        ConsentCheck("Touch points", touch) { touch = it }
        ConsentCheck("Gestures", gesture) { gesture = it }
        ConsentCheck("Sensors", sensor) { sensor = it }
        ConsentCheck("Device profile", device) { device = it }

        Button(
            onClick = { viewModel.updateCategories(touch, gesture, sensor, device) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Save category preferences") }

        OutlinedButton(
            onClick = { viewModel.clearAll() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Outlined.DeleteForever, contentDescription = null)
            Spacer(Modifier.size(8.dp))
            Text("Delete all local data")
        }

        Button(
            onClick = { viewModel.revokeConsent() },
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error
            ),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Revoke consent & stop collection") }

        Text(
            "What is collected when enabled:\n" +
                "• Touch: x/y, pressure, size, tool type, pointer id, timestamps\n" +
                "• Gestures: tap/swipe/drag/long-press classification\n" +
                "• Sensors: accelerometer, gyro, magnetometer, light, proximity, pressure (when present)\n" +
                "• Device: model, OS, display metrics, battery %, network type, RAM",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

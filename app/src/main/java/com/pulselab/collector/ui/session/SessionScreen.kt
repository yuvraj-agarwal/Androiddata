package com.pulselab.collector.ui.session

import android.view.MotionEvent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.pulselab.collector.ui.UiState
import com.pulselab.collector.ui.components.HeatmapCanvas
import com.pulselab.collector.ui.components.StatChip
import com.pulselab.collector.ui.theme.PulseCoral
import com.pulselab.collector.ui.theme.PulseInk
import com.pulselab.collector.ui.theme.PulseMint
import com.pulselab.collector.ui.theme.PulseTeal
import com.pulselab.collector.util.formatDuration

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SessionScreen(
    state: UiState,
    onTouch: (MotionEvent) -> Boolean,
    onStop: () -> Unit
) {
    val live = state.liveStats
    val pulse = rememberInfiniteTransition(label = "rec")
    val glow by pulse.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "glow"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(PulseInk, PulseTeal.copy(alpha = 0.92f), PulseInk)
                )
            )
    ) {
        HeatmapCanvas(
            points = state.heatmapPoints,
            modifier = Modifier
                .fillMaxSize()
                .pointerInteropFilter { event ->
                    onTouch(event)
                    true
                }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "PulseLab",
                        style = MaterialTheme.typography.titleLarge,
                        color = PulseMint
                    )
                    Text(
                        state.activeSession?.label ?: "Recording",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PulseMint.copy(alpha = 0.8f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(PulseCoral.copy(alpha = glow))
                    )
                    Spacer(Modifier.padding(4.dp))
                    Text(
                        "REC ${formatDuration(live.elapsedMs)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = PulseCoral
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatChip("Touches", live.touchCount.toString(), Modifier.weight(1f))
                StatChip("Sensors", live.sensorCount.toString(), Modifier.weight(1f))
                StatChip(
                    "Pressure",
                    live.lastPressure?.let { "%.2f".format(it) } ?: "—",
                    Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatChip(
                    "Accel",
                    live.accelMagnitude?.let { "%.2f".format(it) } ?: "—",
                    Modifier.weight(1f)
                )
                StatChip(
                    "Gyro",
                    live.gyroMagnitude?.let { "%.2f".format(it) } ?: "—",
                    Modifier.weight(1f)
                )
                StatChip(
                    "Lux",
                    live.lightLux?.let { "%.0f".format(it) } ?: "—",
                    Modifier.weight(1f)
                )
            }

            Spacer(Modifier.weight(1f))

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.18f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "Draw anywhere — every contact is logged with x/y, pressure, size, orientation, and pointer metadata.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    live.lastTouchX?.let { x ->
                        Text(
                            "Last point · x=${"%.1f".format(x)} y=${"%.1f".format(live.lastTouchY ?: 0f)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PulseMint
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Button(
                onClick = onStop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PulseCoral,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                )
            ) {
                Text("Stop & save session")
            }
        }
    }
}

@Composable
fun rememberScreenMetrics(): Triple<Int, Int, Int> {
    val config = LocalConfiguration.current
    val density = LocalDensity.current
    val widthPx = with(density) { config.screenWidthDp.dp.roundToPx() }
    val heightPx = with(density) { config.screenHeightDp.dp.roundToPx() }
    val dpi = (density.density * 160f).toInt()
    return Triple(widthPx, heightPx, dpi)
}

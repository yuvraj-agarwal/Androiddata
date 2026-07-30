package com.touchlab.ux.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.touchlab.ux.ui.ResearchTouchInterceptor
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun PlaygroundScreen(
    captureEnabled: Boolean,
    onBack: () -> Unit
) {
    var slider by remember { mutableFloatStateOf(0.4f) }
    var taps by remember { mutableStateOf(0) }
    var lastAction by remember { mutableStateOf("Interact to generate samples") }
    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    ResearchTouchInterceptor(
        screenName = "playground",
        enabled = captureEnabled,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f)
                        )
                    )
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Interaction playground", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Tap, drag, long-press, and pinch-friendly targets below. Events stream into TouchLab when consent + recording are active.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = {
                                taps += 1
                                lastAction = "Tap at ${it.x.roundToInt()}, ${it.y.roundToInt()}"
                            },
                            onLongPress = {
                                lastAction = "Long-press at ${it.x.roundToInt()}, ${it.y.roundToInt()}"
                            },
                            onDoubleTap = {
                                lastAction = "Double-tap"
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            lastAction = "Drag Δ ${drag.x.roundToInt()}, ${drag.y.roundToInt()}"
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("Touch canvas", style = MaterialTheme.typography.titleLarge)
            }

            Text("Draggable beacon", style = MaterialTheme.typography.titleMedium)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(offsetX.value.roundToInt(), offsetY.value.roundToInt()) }
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondary)
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragEnd = {
                                    scope.launch {
                                        offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                        offsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                    }
                                    lastAction = "Beacon released"
                                }
                            ) { change, dragAmount ->
                                change.consume()
                                scope.launch {
                                    offsetX.snapTo(offsetX.value + dragAmount.x)
                                    offsetY.snapTo(offsetY.value + dragAmount.y)
                                }
                                lastAction = "Dragging beacon"
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("●", color = MaterialTheme.colorScheme.onSecondary)
                }
            }

            Text("Slider target", style = MaterialTheme.typography.titleMedium)
            Slider(value = slider, onValueChange = {
                slider = it
                lastAction = "Slider ${"%.0f".format(it * 100)}%"
            })

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { lastAction = "Primary CTA"; taps += 1 }) { Text("Primary CTA") }
                OutlinedButton(onClick = onBack) { Text("Back to dashboard") }
            }

            Text("Taps counted: $taps", style = MaterialTheme.typography.bodyLarge)
            Text(lastAction, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}

package com.touchlab.ux.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

@Composable
fun ConsentScreen(
    onAccept: (touch: Boolean, gestures: Boolean, device: Boolean) -> Unit,
    onDecline: () -> Unit
) {
    var touch by remember { mutableStateOf(true) }
    var gestures by remember { mutableStateOf(true) }
    var device by remember { mutableStateOf(true) }
    val rise = remember { Animatable(40f) }
    val fade = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        fade.animateTo(1f, tween(700))
        rise.animateTo(0f, tween(700))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceVariant,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 48.dp, end = 24.dp)
                .size(160.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = 80.dp, start = (-40).dp)
                .size(220.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.10f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 40.dp)
                .graphicsLayer {
                    alpha = fade.value
                    translationY = rise.value
                },
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "TouchLab",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Consent-first UX research for Android interactions",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "TouchLab records touch points, gestures, and non-identifying device context only after you opt in. Nothing is collected in the background without this consent, and you can erase everything at any time.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(8.dp))
            Text("Choose what to share", style = MaterialTheme.typography.titleLarge)
            ConsentToggle("Touch points (x/y, pressure, tool type)", touch) { touch = it }
            ConsentToggle("Gesture labels (tap, swipe, long-press, pinch)", gestures) { gestures = it }
            ConsentToggle("Device context (model, OS, screen metrics — no ads ID)", device) { device = it }

            AnimatedVisibility(visible = true, enter = fadeIn() + slideInVertically()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Not included: contacts, SMS, call logs, microphone, camera, precise location, notification content, or keylogging.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { onAccept(touch, gestures, device) },
                        enabled = touch || gestures || device,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("I consent — start research session")
                    }
                    OutlinedButton(onClick = onDecline, modifier = Modifier.fillMaxWidth()) {
                        Text("Continue without collecting")
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsentToggle(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Checkbox(checked = checked, onCheckedChange = onChecked)
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 4.dp))
    }
}

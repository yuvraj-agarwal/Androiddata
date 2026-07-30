package com.pulselab.collector.ui.consent

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.pulselab.collector.data.model.ConsentState
import com.pulselab.collector.ui.components.AtmosphereBackground
import com.pulselab.collector.ui.components.BrandMark
import com.pulselab.collector.ui.components.ConsentToggleRow

@Composable
fun ConsentScreen(
    consent: ConsentState,
    onUpdate: (ConsentState) -> Unit,
    onAccept: (ConsentState) -> Unit
) {
    var draft by remember(consent) { mutableStateOf(consent.copy(accepted = false)) }
    val fade = remember { Animatable(0f) }
    val rise = remember { Animatable(24f) }

    LaunchedEffect(Unit) {
        fade.animateTo(1f, tween(700))
        rise.animateTo(0f, tween(700))
    }

    Box(Modifier.fillMaxSize()) {
        AtmosphereBackground()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
                .alpha(fade.value)
                .graphicsLayer { translationY = rise.value },
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(Modifier.height(28.dp))
            BrandMark()
            Text(
                text = "In-app research capture",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "PulseLab records touch points, motion, and device context only inside this app — after you opt in. Nothing is collected from other apps or the system keyboard.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = draft.participantId,
                onValueChange = {
                    draft = draft.copy(participantId = it)
                    onUpdate(draft)
                },
                label = { Text("Participant ID (optional)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                singleLine = true
            )

            ConsentToggleRow(
                title = "Touch points",
                body = "Coordinates, pressure, size, pointer id, multi-touch actions — only on PulseLab screens.",
                checked = draft.collectTouch,
                onCheckedChange = {
                    draft = draft.copy(collectTouch = it)
                    onUpdate(draft)
                }
            )
            ConsentToggleRow(
                title = "Motion sensors",
                body = "Accelerometer, gyroscope, magnetometer, gravity, and rotation vector.",
                checked = draft.collectMotionSensors,
                onCheckedChange = {
                    draft = draft.copy(collectMotionSensors = it)
                    onUpdate(draft)
                }
            )
            ConsentToggleRow(
                title = "Ambient sensors",
                body = "Light, proximity, and barometric pressure when available.",
                checked = draft.collectAmbientSensors,
                onCheckedChange = {
                    draft = draft.copy(collectAmbientSensors = it)
                    onUpdate(draft)
                }
            )
            ConsentToggleRow(
                title = "Device profile",
                body = "Model, OS, screen metrics, locale, timezone, RAM and storage.",
                checked = draft.collectDeviceProfile,
                onCheckedChange = {
                    draft = draft.copy(collectDeviceProfile = it)
                    onUpdate(draft)
                }
            )
            ConsentToggleRow(
                title = "Battery & network",
                body = "Charge level, charging state, temperature, and connection type.",
                checked = draft.collectBatteryNetwork,
                onCheckedChange = {
                    draft = draft.copy(collectBatteryNetwork = it)
                    onUpdate(draft)
                }
            )
            ConsentToggleRow(
                title = "Location (optional)",
                body = "Approximate GPS only if you grant permission. Off by default.",
                checked = draft.collectLocation,
                onCheckedChange = {
                    draft = draft.copy(collectLocation = it)
                    onUpdate(draft)
                }
            )

            Text(
                text = "Data stays on-device until you export a session. You can wipe everything from the dashboard.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = { onAccept(draft) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(18.dp),
                enabled = draft.collectTouch || draft.collectMotionSensors ||
                    draft.collectAmbientSensors || draft.collectDeviceProfile
            ) {
                Text("I understand — start research mode")
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

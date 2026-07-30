package com.consentfirst.analytics.ui

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.consentfirst.analytics.analytics.InteractionTracker

/**
 * A demo surface that reports gestures to the tracker. In a real product this
 * would be your actual UI; here it doubles as a live heatmap so the user can
 * literally watch what the app records about them.
 */
@Composable
fun DashboardScreen(
    tracker: InteractionTracker,
    collectionOn: Boolean
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Live demo surface", style = MaterialTheme.typography.titleLarge)
        Text(
            if (collectionOn)
                "Tap anywhere in the box. Each tap is recorded as a relative " +
                    "position and shown below as a dot — that dot is exactly what " +
                    "gets stored."
            else
                "Collection is off, so taps here are not recorded. Turn it on in " +
                    "Privacy controls to see how it works.",
            style = MaterialTheme.typography.bodyMedium
        )

        val taps = remember { mutableStateListOf<Offset>() }

        Card(Modifier.fillMaxWidth().weight(1f)) {
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(collectionOn) {
                        detectTapGestures { offset ->
                            val xN = offset.x / size.width
                            val yN = offset.y / size.height
                            tracker.record(
                                screen = "dashboard",
                                gesture = InteractionTracker.Gesture.TAP,
                                xNormalized = xN,
                                yNormalized = yN
                            )
                            if (collectionOn) taps.add(offset)
                        }
                    }
                    .drawBehind {
                        taps.forEach { p ->
                            drawCircle(
                                color = Color(0x552196F3),
                                radius = 28f,
                                center = p
                            )
                            drawCircle(
                                color = Color(0xCC1976D2),
                                radius = 8f,
                                center = p
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (taps.isEmpty()) {
                    Text(
                        "Tap here",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

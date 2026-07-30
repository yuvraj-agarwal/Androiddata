package com.consentfirst.analytics.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * First-run consent gate. The app collects nothing until the user taps
 * "Turn on collection". The copy is plain-language and enumerates precisely
 * what is and is not collected — transparency is a design requirement, not a
 * buried policy link.
 */
@Composable
fun ConsentScreen(
    onGrant: () -> Unit,
    onDecline: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Text(
            text = "Before you start",
            style = androidx.compose.material3.MaterialTheme.typography.headlineSmall
        )
        Spacer(Modifier.height(16.dp))

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    "What this app collects (only if you say yes):",
                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(8.dp))
                BulletList(
                    listOf(
                        "Where on the screen you tap, long-press, swipe, or scroll — stored as a relative position (0–1), not exact pixels.",
                        "Which screen the gesture happened on (e.g. \"dashboard\").",
                        "A random session ID that changes every time the app starts.",
                        "The time of the gesture, rounded to the nearest minute."
                    )
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    "What it never collects:",
                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(8.dp))
                BulletList(
                    listOf(
                        "Anything you type, read, or copy.",
                        "Your name, email, phone number, or any account.",
                        "Advertising ID, IMEI, or other device identifiers.",
                        "Location, contacts, microphone, camera, or other apps."
                    )
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    "Where it goes:",
                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Nowhere automatically. Everything stays on this device. The " +
                        "app has no internet permission, so it cannot send your data " +
                        "anywhere. You can view, export, or delete all of it any time, " +
                        "and turning collection off erases what was already stored."
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(onClick = onDecline, modifier = Modifier.weight(1f)) {
                Text("Not now")
            }
            Button(onClick = onGrant, modifier = Modifier.weight(1f)) {
                Text("Turn on collection")
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "You can change this any time in Privacy controls.",
            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun BulletList(items: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEach { item ->
            Row {
                Text("•  ")
                Text(item)
            }
        }
    }
}

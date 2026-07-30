package com.consentfirst.analytics.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.consentfirst.analytics.data.GestureCount
import java.text.DateFormat
import java.util.Date

/**
 * The user's control center: toggle collection, see a summary of what has been
 * stored, export it, or delete it. Every data-subject right (access, export,
 * erasure, withdraw consent) is reachable from this one screen.
 */
@Composable
fun PrivacyControlsScreen(
    collectionOn: Boolean,
    decidedAtMillis: Long,
    eventCount: Int,
    breakdown: List<GestureCount>,
    onToggle: (Boolean) -> Unit,
    onExport: () -> Unit,
    onDeleteAll: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Privacy controls", style = MaterialTheme.typography.titleLarge)

        Card(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Collect interaction data", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (collectionOn) "On — new gestures are being recorded"
                        else "Off — nothing is being recorded",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (decidedAtMillis > 0) {
                        Text(
                            "Last changed: " +
                                DateFormat.getDateTimeInstance().format(Date(decidedAtMillis)),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                Switch(checked = collectionOn, onCheckedChange = onToggle)
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("What's stored right now", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text("$eventCount interaction event(s)")
                breakdown.forEach { g ->
                    Text("• ${g.gestureType}: ${g.count}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(onClick = onExport, modifier = Modifier.weight(1f)) {
                Text("Export my data")
            }
            Button(onClick = onDeleteAll, modifier = Modifier.weight(1f)) {
                Text("Delete my data")
            }
        }

        Text(
            "Turning collection off also deletes everything already collected. " +
                "Your data never leaves this device unless you export and share it yourself.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

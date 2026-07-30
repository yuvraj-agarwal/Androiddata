package com.consentfirst.analytics

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.collectAsState
import com.consentfirst.analytics.ui.ConsentScreen
import com.consentfirst.analytics.ui.DashboardScreen
import com.consentfirst.analytics.ui.PrivacyControlsScreen
import com.consentfirst.analytics.ui.theme.ConsentFirstTheme
import java.io.File
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as ConsentFirstApp

        setContent {
            ConsentFirstTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val vm: AnalyticsViewModel = viewModel(
                        factory = AnalyticsViewModel.Factory(
                            app.database.interactionDao(),
                            app.consentManager
                        )
                    )
                    AppRoot(vm)
                }
            }
        }
    }
}

private enum class Tab { DASHBOARD, PRIVACY }

@Composable
private fun AppRoot(vm: AnalyticsViewModel) {
    val consent by vm.consentState.collectAsState()
    val eventCount by vm.eventCount.collectAsState()
    val breakdown by vm.gestureBreakdown.collectAsState()
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current

    LaunchedEffect(eventCount) { vm.refreshBreakdown() }

    // First run: show the consent gate until the user has made a decision.
    if (!consent.hasDecided) {
        ConsentScreen(
            onGrant = { vm.grantConsent() },
            // Declining records the decision (granted = false) so the gate isn't
            // shown again; the user can still opt in later from Privacy controls.
            onDecline = { vm.revokeConsentAndDelete() }
        )
        return
    }

    var tab by remember { mutableStateOf(Tab.DASHBOARD) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == Tab.DASHBOARD,
                    onClick = { tab = Tab.DASHBOARD },
                    icon = { Icon(Icons.Filled.Dashboard, contentDescription = null) },
                    label = { Text("Demo") }
                )
                NavigationBarItem(
                    selected = tab == Tab.PRIVACY,
                    onClick = { tab = Tab.PRIVACY },
                    icon = { Icon(Icons.Filled.Shield, contentDescription = null) },
                    label = { Text("Privacy") }
                )
            }
        }
    ) { inner ->
        when (tab) {
            Tab.DASHBOARD -> androidx.compose.foundation.layout.Box(Modifier.padding(inner)) {
                DashboardScreen(tracker = vm.tracker, collectionOn = consent.granted)
            }
            Tab.PRIVACY -> androidx.compose.foundation.layout.Box(Modifier.padding(inner)) {
                PrivacyControlsScreen(
                    collectionOn = consent.granted,
                    decidedAtMillis = consent.decidedAtEpochMillis,
                    eventCount = eventCount,
                    breakdown = breakdown,
                    onToggle = { on ->
                        if (on) vm.grantConsent() else vm.revokeConsentAndDelete()
                    },
                    onExport = {
                        scope.launch {
                            val csv = vm.exportCsv()
                            shareCsv(context, csv)
                        }
                    },
                    onDeleteAll = { vm.deleteAllData() }
                )
            }
        }
    }
}

/**
 * Writes the CSV to app-private cache and hands it to the system share sheet.
 * The user chooses the destination; the app itself sends nothing.
 */
private fun shareCsv(context: android.content.Context, csv: String) {
    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
    val file = File(dir, "my-interaction-data.csv")
    file.writeText(csv)

    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Export interaction data"))
}

package com.pulselab.collector.ui.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.pulselab.collector.ui.PulseLabViewModel
import com.pulselab.collector.ui.consent.ConsentScreen
import com.pulselab.collector.ui.dashboard.DashboardScreen
import com.pulselab.collector.ui.session.SessionScreen
import com.pulselab.collector.ui.session.rememberScreenMetrics

object Routes {
    const val Consent = "consent"
    const val Dashboard = "dashboard"
    const val Session = "session"
}

@Composable
fun PulseNav(viewModel: PulseLabViewModel) {
    val state by viewModel.state.collectAsState()
    val navController = rememberNavController()
    val context = LocalContext.current
    val metrics = rememberScreenMetrics()

    LaunchedEffect(state.consent.accepted, state.liveStats.isRecording) {
        val target = when {
            !state.consent.accepted -> Routes.Consent
            state.liveStats.isRecording -> Routes.Session
            else -> Routes.Dashboard
        }
        val current = navController.currentDestination?.route
        if (current != target) {
            navController.navigate(target) {
                popUpTo(navController.graph.startDestinationId) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = if (state.consent.accepted) Routes.Dashboard else Routes.Consent
    ) {
        composable(Routes.Consent) {
            ConsentScreen(
                consent = state.consent,
                onUpdate = { draft -> viewModel.updateConsentDraft { draft } },
                onAccept = { draft -> viewModel.acceptConsent(draft) }
            )
        }
        composable(Routes.Dashboard) {
            DashboardScreen(
                state = state,
                sensors = viewModel.availableSensors(),
                onStartSession = { label ->
                    viewModel.startRecording(
                        label = label,
                        widthPx = metrics.first,
                        heightPx = metrics.second,
                        densityDpi = metrics.third
                    )
                },
                onExport = { id ->
                    viewModel.exportSession(id) { intent ->
                        context.startActivity(
                            android.content.Intent.createChooser(intent, "Share PulseLab export")
                        )
                    }
                },
                onDelete = viewModel::deleteSession,
                onWipeAll = viewModel::wipeAllData,
                onRevokeConsent = viewModel::revokeConsent,
                onClearMessage = viewModel::clearMessage
            )
        }
        composable(Routes.Session) {
            SessionScreen(
                state = state,
                onTouch = viewModel::onTouchEvent,
                onStop = viewModel::stopRecording
            )
        }
    }
}

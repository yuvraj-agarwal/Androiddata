package com.touchlab.ux

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.touchlab.ux.ui.ResearchTouchInterceptor
import com.touchlab.ux.ui.screens.ConsentScreen
import com.touchlab.ux.ui.screens.DashboardScreen
import com.touchlab.ux.ui.screens.PlaygroundScreen
import com.touchlab.ux.ui.theme.TouchLabTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as TouchLabApp
        val version = runCatching {
            packageManager.getPackageInfo(packageName, 0).versionName
        }.getOrNull() ?: "1.0.0"

        setContent {
            TouchLabTheme {
                val vm: AnalyticsViewModel = viewModel(
                    factory = AnalyticsViewModel.Factory(app.analytics, version)
                )
                val consent by vm.consent.collectAsStateWithLifecycle()
                val state by vm.ui.collectAsStateWithLifecycle()
                val nav = rememberNavController()
                val snackbar = remember { SnackbarHostState() }
                var browseWithoutConsent by remember { mutableStateOf(false) }
                val showConsent = consent?.researchConsentGranted != true && !browseWithoutConsent

                LaunchedEffect(state.message) {
                    state.message?.let {
                        snackbar.showSnackbar(it)
                        vm.clearMessage()
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    snackbarHost = { SnackbarHost(snackbar) }
                ) { padding ->
                    if (showConsent) {
                        ConsentScreen(
                            onAccept = { touch, gestures, device ->
                                vm.grantConsent(touch, gestures, device)
                            },
                            onDecline = { browseWithoutConsent = true }
                        )
                    } else {
                        NavHost(
                            navController = nav,
                            startDestination = "dashboard",
                            modifier = Modifier.padding(padding)
                        ) {
                            composable("dashboard") {
                                ResearchTouchInterceptor(
                                    screenName = "dashboard",
                                    enabled = consent?.researchConsentGranted == true && state.recording,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    DashboardScreen(
                                        state = state,
                                        consent = consent,
                                        onStart = vm::startRecording,
                                        onStop = vm::stopRecording,
                                        onRefresh = vm::refresh,
                                        onExport = { format ->
                                            vm.exportAndShare(this@MainActivity, format)
                                        },
                                        onErase = vm::eraseData,
                                        onRevoke = {
                                            vm.revokeAndErase()
                                            browseWithoutConsent = false
                                        },
                                        onToggleTouch = { vm.updateToggles(touch = it) },
                                        onToggleGestures = { vm.updateToggles(gestures = it) },
                                        onToggleDevice = { vm.updateToggles(device = it) },
                                        onOpenPlayground = { nav.navigate("playground") }
                                    )
                                }
                            }
                            composable("playground") {
                                PlaygroundScreen(
                                    captureEnabled = consent?.researchConsentGranted == true &&
                                        state.recording,
                                    onBack = { nav.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

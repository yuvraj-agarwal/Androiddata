package com.maxtouch.logger

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maxtouch.logger.ui.HomeScreen
import com.maxtouch.logger.ui.MaxTouchTheme
import com.maxtouch.logger.util.LogExporter
import com.maxtouch.logger.util.ServiceUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private var onNotifResult: ((Boolean) -> Unit)? = null

    private val notifPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            onNotifResult?.invoke(granted)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CaptureController.init(applicationContext)
        setContent {
            MaxTouchTheme {
                HomeRoute(
                    requestNotif = { cb ->
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            onNotifResult = cb
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            cb(true)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun HomeRoute(requestNotif: ((Boolean) -> Unit) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val snapshot by CaptureController.snapshot.collectAsStateWithLifecycle()
    val config by CaptureController.config.collectAsStateWithLifecycle()

    var serviceEnabled by remember { mutableStateOf(ServiceUtils.isAccessibilityServiceEnabled(context)) }
    var notifGranted by remember { mutableStateOf(hasNotifPermission(context)) }
    var rootAvailable by remember { mutableStateOf<Boolean?>(null) }
    var logFiles by remember { mutableStateOf(CaptureController.logManager.listLogFiles()) }

    fun refreshFiles() { logFiles = CaptureController.logManager.listLogFiles() }

    LifecycleResumeEffect(Unit) {
        serviceEnabled = ServiceUtils.isAccessibilityServiceEnabled(context)
        notifGranted = hasNotifPermission(context)
        refreshFiles()
        onPauseOrDispose { }
    }

    // Keep the file list fresh (size grows) while a session records.
    androidx.compose.runtime.LaunchedEffect(snapshot.capturing) {
        while (snapshot.capturing) {
            delay(2500)
            refreshFiles()
        }
        refreshFiles()
    }

    HomeScreen(
        snapshot = snapshot,
        config = config,
        serviceEnabled = serviceEnabled,
        notifGranted = notifGranted,
        rootAvailable = rootAvailable,
        logFiles = logFiles,
        onToggleCapture = {
            if (!snapshot.capturing && !notifGranted) {
                requestNotif { granted -> notifGranted = granted }
            }
            CaptureController.toggleSession()
            refreshFiles()
        },
        onOpenAccessibility = {
            context.startActivity(
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        },
        onRequestNotif = { requestNotif { granted -> notifGranted = granted } },
        onAcceptConsent = { CaptureController.setConsent(true) },
        onSetJsonl = CaptureController::setJsonl,
        onSetCsv = CaptureController::setCsv,
        onSetHistorical = CaptureController::setHistorical,
        onSetA11y = CaptureController::setAccessibilityEvents,
        onSetRoot = { enable ->
            CaptureController.setRootEvdev(enable)
            if (enable && rootAvailable == null) {
                scope.launch {
                    val r = withContext(Dispatchers.IO) { CaptureController.isRootAvailable() }
                    rootAvailable = r
                }
            }
        },
        onCheckRoot = {
            scope.launch {
                val r = withContext(Dispatchers.IO) { CaptureController.isRootAvailable() }
                rootAvailable = r
            }
        },
        onShareAll = { LogExporter.shareAll(context, CaptureController.logManager.listLogFiles()) },
        onShareFile = { file -> LogExporter.shareFile(context, file) },
        onClearLogs = {
            CaptureController.logManager.clearLogs()
            refreshFiles()
        },
        onRefresh = { refreshFiles() },
    )
}

private fun hasNotifPermission(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    } else {
        true
    }

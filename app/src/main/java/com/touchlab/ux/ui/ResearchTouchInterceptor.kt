package com.touchlab.ux.ui

import android.view.MotionEvent
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalContext
import com.touchlab.analytics.TouchLabAnalytics

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ResearchTouchInterceptor(
    screenName: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val analytics = remember { TouchLabAnalytics.getInstance(context) }

    DisposableEffect(screenName) {
        analytics.trackScreen(screenName)
        onDispose { }
    }

    Box(
        modifier = modifier.pointerInteropFilter { event: MotionEvent ->
            if (enabled) {
                analytics.onTouchEvent(event)
            }
            false
        }
    ) {
        content()
    }
}

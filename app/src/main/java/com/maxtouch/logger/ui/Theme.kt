package com.maxtouch.logger.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Blue = Color(0xFF4F9CF9)
private val BlueDark = Color(0xFF2C6FD6)
private val Cyan = Color(0xFF43E6C6)
private val Amber = Color(0xFFF5B94A)
private val Red = Color(0xFFF56565)

private val DarkColors = darkColorScheme(
    primary = Blue,
    onPrimary = Color(0xFF06122A),
    secondary = Cyan,
    onSecondary = Color(0xFF042420),
    tertiary = Amber,
    error = Red,
    background = Color(0xFF0B1021),
    onBackground = Color(0xFFE6EAF5),
    surface = Color(0xFF151B32),
    onSurface = Color(0xFFE6EAF5),
    surfaceVariant = Color(0xFF1E2743),
    onSurfaceVariant = Color(0xFFAEB8D4),
    outline = Color(0xFF33406A),
)

private val LightColors = lightColorScheme(
    primary = BlueDark,
    secondary = Color(0xFF0F9E86),
    tertiary = Color(0xFFB8781F),
    error = Red,
)

@Composable
fun MaxTouchTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colors,
        typography = Typography(),
        content = content,
    )
}

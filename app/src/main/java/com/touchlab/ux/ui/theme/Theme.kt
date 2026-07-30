package com.touchlab.ux.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF0B1F2A)
private val Lagoon = Color(0xFF0E7C7B)
private val Coral = Color(0xFFE4572E)
private val Sand = Color(0xFFF3EFE7)
private val Mist = Color(0xFFD7E6E5)
private val Foam = Color(0xFFEFF7F6)

private val LightColors = lightColorScheme(
    primary = Lagoon,
    onPrimary = Color.White,
    secondary = Coral,
    onSecondary = Color.White,
    background = Sand,
    onBackground = Ink,
    surface = Foam,
    onSurface = Ink,
    surfaceVariant = Mist,
    onSurfaceVariant = Ink.copy(alpha = 0.72f),
    outline = Ink.copy(alpha = 0.18f)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF2BB5B3),
    onPrimary = Ink,
    secondary = Coral,
    onSecondary = Color.White,
    background = Ink,
    onBackground = Sand,
    surface = Color(0xFF132A36),
    onSurface = Sand,
    surfaceVariant = Color(0xFF1C3745),
    onSurfaceVariant = Mist,
    outline = Mist.copy(alpha = 0.3f)
)

private val TouchLabTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 44.sp,
        lineHeight = 48.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 38.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        letterSpacing = 0.1.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        letterSpacing = 0.4.sp
    )
)

@Composable
fun TouchLabTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = TouchLabTypography,
        content = content
    )
}

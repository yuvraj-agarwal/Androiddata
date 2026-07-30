package com.pulselab.collector.ui.theme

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

val PulseInk = Color(0xFF0B1F1A)
val PulseTeal = Color(0xFF0F6B5C)
val PulseMint = Color(0xFF7DE2C8)
val PulseSand = Color(0xFFE8F2EE)
val PulseCoral = Color(0xFFE86A4A)
val PulseFog = Color(0xFFC5D9D2)
val PulseDeep = Color(0xFF06241E)

private val LightColors = lightColorScheme(
    primary = PulseTeal,
    onPrimary = Color.White,
    primaryContainer = PulseMint,
    onPrimaryContainer = PulseInk,
    secondary = PulseCoral,
    onSecondary = Color.White,
    background = PulseSand,
    onBackground = PulseInk,
    surface = Color.White,
    onSurface = PulseInk,
    surfaceVariant = PulseFog,
    onSurfaceVariant = PulseDeep,
    outline = PulseTeal.copy(alpha = 0.35f)
)

private val DarkColors = darkColorScheme(
    primary = PulseMint,
    onPrimary = PulseInk,
    primaryContainer = PulseTeal,
    onPrimaryContainer = PulseSand,
    secondary = PulseCoral,
    onSecondary = Color.White,
    background = PulseDeep,
    onBackground = PulseSand,
    surface = PulseInk,
    onSurface = PulseSand,
    surfaceVariant = Color(0xFF14352E),
    onSurfaceVariant = PulseFog,
    outline = PulseMint.copy(alpha = 0.4f)
)

private val PulseTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 44.sp,
        lineHeight = 48.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp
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
fun PulseLabTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = PulseTypography,
        content = content
    )
}

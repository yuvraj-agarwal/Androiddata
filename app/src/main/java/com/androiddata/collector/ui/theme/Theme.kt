package com.androiddata.collector.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val Forest = Color(0xFF0B3D2E)
private val Leaf = Color(0xFF1B7A5A)
private val Mist = Color(0xFFE8F5EF)
private val Ink = Color(0xFF102019)
private val Sand = Color(0xFFF3EFE6)
private val Amber = Color(0xFFC9782C)

private val LightColors = lightColorScheme(
    primary = Leaf,
    onPrimary = Color.White,
    secondary = Amber,
    onSecondary = Color.White,
    tertiary = Forest,
    background = Sand,
    onBackground = Ink,
    surface = Mist,
    onSurface = Ink,
    surfaceVariant = Color(0xFFD7E8DF),
    onSurfaceVariant = Color(0xFF2C4A3C)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF6FCFB0),
    onPrimary = Forest,
    secondary = Color(0xFFE0A45A),
    onSecondary = Ink,
    tertiary = Mist,
    background = Color(0xFF0A1611),
    onBackground = Mist,
    surface = Color(0xFF12241C),
    onSurface = Mist,
    surfaceVariant = Color(0xFF1C3328),
    onSurfaceVariant = Color(0xFFB7CFC3)
)

private val DisplayFont = FontFamily.Serif
private val BodyFont = FontFamily.SansSerif

val AppTypography = androidx.compose.material3.Typography(
    displayLarge = TextStyle(
        fontFamily = DisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 44.sp,
        lineHeight = 48.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = DisplayFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 36.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = DisplayFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp
    ),
    titleLarge = TextStyle(
        fontFamily = BodyFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp
    ),
    titleMedium = TextStyle(
        fontFamily = BodyFont,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = BodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = BodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = BodyFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp
    )
)

@Composable
fun TouchLabTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = AppTypography,
        content = content
    )
}

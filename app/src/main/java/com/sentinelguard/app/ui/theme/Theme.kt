package com.sentinelguard.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object SgColors {
    val Background = Color(0xFF0A0E17)
    val Surface = Color(0xFF121826)
    val SurfaceElevated = Color(0xFF192235)
    val Border = Color(0xFF25324B)
    val Cyan = Color(0xFF00E5FF)
    val CyanDim = Color(0xFF0091A8)
    val Safe = Color(0xFF00E676)
    val Medium = Color(0xFFFFB300)
    val High = Color(0xFFFF6D00)
    val Critical = Color(0xFFFF1744)
    val TextPrimary = Color(0xFFEBF1FF)
    val TextSecondary = Color(0xFF93A3C1)
    val TextMuted = Color(0xFF647594)
}

private val SentinelDarkColorScheme = darkColorScheme(
    primary = SgColors.Cyan,
    onPrimary = Color(0xFF04131A),
    primaryContainer = Color(0xFF0B3242),
    onPrimaryContainer = SgColors.Cyan,
    secondary = SgColors.Safe,
    onSecondary = Color(0xFF051A0F),
    background = SgColors.Background,
    onBackground = SgColors.TextPrimary,
    surface = SgColors.Surface,
    onSurface = SgColors.TextPrimary,
    surfaceVariant = SgColors.SurfaceElevated,
    onSurfaceVariant = SgColors.TextSecondary,
    error = SgColors.Critical,
    onError = Color.White,
    outline = SgColors.Border
)

@Composable
fun SentinelGuardTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SentinelDarkColorScheme,
        content = content
    )
}

package com.remotepad.design

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

private val DarkScheme = darkColorScheme(
    primary = RemotePadColors.Accent,
    onPrimary = RemotePadColors.OnAccent,
    background = RemotePadColors.Bg,
    onBackground = RemotePadColors.Text,
    surface = RemotePadColors.Surface,
    onSurface = RemotePadColors.Text,
    surfaceVariant = RemotePadColors.SurfaceElevated,
    onSurfaceVariant = RemotePadColors.TextMuted,
    error = RemotePadColors.Danger,
    onError = RemotePadColors.OnDanger,
    outline = RemotePadColors.BorderInput
)

private val AppTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = RemotePadType.XlSize,
        lineHeight = RemotePadType.XlLine
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = RemotePadType.LgSize,
        lineHeight = RemotePadType.LgLine
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = RemotePadType.BaseSize,
        lineHeight = RemotePadType.BaseLine
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = RemotePadType.SmSize,
        lineHeight = RemotePadType.SmLine
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = RemotePadType.XsSize,
        lineHeight = RemotePadType.XsLine
    )
)

@Composable
fun RemotePadTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkScheme,
        typography = AppTypography,
        content = content
    )
}

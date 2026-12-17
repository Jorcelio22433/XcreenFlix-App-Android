package com.xcreenflix.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val XfDarkColorScheme = darkColorScheme(
    primary = XfGold,
    onPrimary = XfOnGold,
    primaryContainer = XfGold,
    onPrimaryContainer = XfOnGold,
    secondary = XfGoldLight,
    onSecondary = XfOnGold,
    secondaryContainer = XfSurfaceElevated,
    onSecondaryContainer = XfText,
    background = XfBackground,
    onBackground = XfText,
    surface = XfSurface,
    onSurface = XfText,
    surfaceVariant = XfSurfaceElevated,
    onSurfaceVariant = XfMuted,
    outline = XfLine,
    outlineVariant = XfLine,
    error = XfRed,
    onError = XfText
)

@Composable
fun XcreenFlixTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = XfDarkColorScheme,
        typography = XfTypography,
        content = content
    )
}

package com.reign.admin.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = DarkNavyBackground,
    secondary = TechOrange,
    onSecondary = DarkNavyBackground,
    tertiary = TechBlue,
    background = DarkNavyBackground,
    onBackground = TextWhite,
    surface = DarkSurface,
    onSurface = TextWhite,
    surfaceVariant = DarkSurfaceLight,
    onSurfaceVariant = TextMuted,
    outline = BorderDark
)

@Composable
fun ReignAdminTheme(
    darkTheme: Boolean = true, // Default to sleek Admin dark theme
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}

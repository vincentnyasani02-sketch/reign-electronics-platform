package com.reign.admin.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val BlueWhiteColorScheme = lightColorScheme(
    primary = BluePrimary,
    onPrimary = Color.White,
    secondary = BlueVibrant,
    onSecondary = Color.White,
    tertiary = Color(0xFF0284C7),
    background = LightBackground,
    onBackground = TextDark,
    surface = SurfaceWhite,
    onSurface = TextDark,
    surfaceVariant = BlueLight,
    onSurfaceVariant = TextMuted,
    outline = BorderLight
)

@Composable
fun ReignAdminTheme(
    darkTheme: Boolean = false, // Clean, crisp Blue & White Admin theme
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BlueWhiteColorScheme,
        typography = Typography,
        content = content
    )
}

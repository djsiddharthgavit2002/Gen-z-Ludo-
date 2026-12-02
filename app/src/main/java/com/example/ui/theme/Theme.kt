package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val VoiceLudoDarkColorScheme = darkColorScheme(
    primary = BluePrimary,
    onPrimary = Color.White,
    primaryContainer = BlueSoft,
    onPrimaryContainer = TextPrimary,
    secondary = YellowPrimary,
    onSecondary = Color(0xFF1A1400),
    secondaryContainer = YellowSoft,
    onSecondaryContainer = TextPrimary,
    tertiary = GreenPrimary,
    onTertiary = Color(0xFF002412),
    background = NightBg,
    onBackground = TextPrimary,
    surface = NightSurface,
    onSurface = TextPrimary,
    surfaceVariant = NightSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = NightBorder,
    error = RedPrimary,
    onError = Color.White
)

@Composable
fun VoiceLudoTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = VoiceLudoDarkColorScheme,
        typography = VoiceLudoTypography,
        content = content
    )
}

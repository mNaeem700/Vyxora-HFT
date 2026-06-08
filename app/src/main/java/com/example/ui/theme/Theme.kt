package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val VyxoraDarkColorScheme = darkColorScheme(
    primary = VyxoraAccentBlue,
    secondary = VyxoraGreenBull,
    tertiary = VyxoraCoralAmber,
    background = VyxoraBgDark,
    surface = VyxoraSurfaceDark,
    error = VyxoraRedBear,
    onBackground = VyxoraTextPrimary,
    onSurface = VyxoraTextPrimary,
    onPrimary = VyxoraTextPrimary,
    onSecondary = VyxoraTextPrimary
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    // Force a gorgeous dark theme suitable for high-frequency financial platforms
    MaterialTheme(
        colorScheme = VyxoraDarkColorScheme,
        typography = Typography,
        content = content
    )
}

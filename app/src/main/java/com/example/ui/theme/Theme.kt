package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val LosSantosDarkScheme = darkColorScheme(
    primary = CashGreen,
    onPrimary = SantosVoid,
    primaryContainer = CashGreenDark,
    onPrimaryContainer = TextPrimary,
    secondary = GoldAccent,
    onSecondary = SantosVoid,
    tertiary = MichaelBlue,
    onTertiary = SantosVoid,
    background = SantosVoid,
    onBackground = TextPrimary,
    surface = SantosSurface,
    onSurface = TextPrimary,
    surfaceVariant = SantosSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    error = WantedRed,
    onError = TextPrimary,
    outline = SantosBorder
)

@Composable
fun LosSantosTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LosSantosDarkScheme,
        typography = LosSantosTypography,
        content = content
    )
}

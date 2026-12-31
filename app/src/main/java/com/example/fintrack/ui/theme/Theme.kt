package com.example.fintrack.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

@Immutable
data class FinTrackPalette(
    val background: Color,
    val surface: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val border: Color,
    val mutedTrack: Color,
    val accentGreen: Color,
    val accentGreenTint: Color,
    val accentRed: Color,
    val accentRedTint: Color,
    val onPrimaryCta: Color,
    val isDark: Boolean
)

private val LightPalette = FinTrackPalette(
    background = FinTrackColors.LightBackground,
    surface = FinTrackColors.LightSurface,
    primaryText = FinTrackColors.LightPrimaryText,
    secondaryText = FinTrackColors.LightSecondaryText,
    border = FinTrackColors.LightBorder,
    mutedTrack = FinTrackColors.LightMutedTrack,
    accentGreen = FinTrackColors.ActiveGreen,
    accentGreenTint = FinTrackColors.ActiveGreenTintLight,
    accentRed = FinTrackColors.UrgentRed,
    accentRedTint = FinTrackColors.UrgentRedTintLight,
    onPrimaryCta = FinTrackColors.LightSurface,
    isDark = false
)

private val DarkPalette = FinTrackPalette(
    background = FinTrackColors.DarkBackground,
    surface = FinTrackColors.DarkSurface,
    primaryText = FinTrackColors.DarkPrimaryText,
    secondaryText = FinTrackColors.DarkSecondaryText,
    border = FinTrackColors.DarkBorder,
    mutedTrack = FinTrackColors.DarkMutedTrack,
    accentGreen = FinTrackColors.ActiveGreen,
    accentGreenTint = FinTrackColors.ActiveGreenTintDark,
    accentRed = FinTrackColors.UrgentRed,
    accentRedTint = FinTrackColors.UrgentRedTintDark,
    onPrimaryCta = FinTrackColors.LightPrimaryText,
    isDark = true
)

val LocalFinTrackPalette = staticCompositionLocalOf { LightPalette }

private val FinTrackLightColorScheme = lightColorScheme(
    primary = FinTrackColors.LightPrimaryText,
    onPrimary = FinTrackColors.LightSurface,
    secondary = FinTrackColors.ActiveGreen,
    onSecondary = FinTrackColors.LightSurface,
    tertiary = FinTrackColors.LightSecondaryText,
    background = FinTrackColors.LightBackground,
    onBackground = FinTrackColors.LightPrimaryText,
    surface = FinTrackColors.LightSurface,
    onSurface = FinTrackColors.LightPrimaryText,
    surfaceVariant = FinTrackColors.LightMutedTrack,
    onSurfaceVariant = FinTrackColors.LightSecondaryText,
    outline = FinTrackColors.LightBorder,
    outlineVariant = FinTrackColors.LightBorder,
    error = FinTrackColors.UrgentRed,
    onError = FinTrackColors.LightSurface
)

private val FinTrackDarkColorScheme = darkColorScheme(
    primary = FinTrackColors.DarkPrimaryText,
    onPrimary = FinTrackColors.LightPrimaryText,
    secondary = FinTrackColors.ActiveGreen,
    onSecondary = FinTrackColors.LightPrimaryText,
    tertiary = FinTrackColors.DarkSecondaryText,
    background = FinTrackColors.DarkBackground,
    onBackground = FinTrackColors.DarkPrimaryText,
    surface = FinTrackColors.DarkSurface,
    onSurface = FinTrackColors.DarkPrimaryText,
    surfaceVariant = FinTrackColors.DarkMutedTrack,
    onSurfaceVariant = FinTrackColors.DarkSecondaryText,
    outline = FinTrackColors.DarkBorder,
    outlineVariant = FinTrackColors.DarkBorder,
    error = FinTrackColors.UrgentRed,
    onError = FinTrackColors.DarkPrimaryText
)

object FinTrackTheme {
    val palette: FinTrackPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalFinTrackPalette.current
}

@Composable
fun FinTrackTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkPalette else LightPalette
    val colorScheme = if (darkTheme) FinTrackDarkColorScheme else FinTrackLightColorScheme

    CompositionLocalProvider(LocalFinTrackPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

@Composable
fun FinTrackBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        content = content
    )
}

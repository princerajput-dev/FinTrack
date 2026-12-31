package com.example.fintrack.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Calm, minimal semantic palette for FinTrack.
 * Use [MaterialTheme.colorScheme] and [FinTrackTheme.palette] inside composables so both
 * light and dark themes stay consistent.
 */
object FinTrackColors {
    // Light theme tokens
    val LightBackground = Color(0xFFF8F9FA)
    val LightSurface = Color(0xFFFFFFFF)
    val LightPrimaryText = Color(0xFF111111)
    val LightSecondaryText = Color(0xFF6E7681)
    val LightBorder = Color(0xFFEAECEF)
    val LightMutedTrack = Color(0xFFF1F3F5)

    // Dark theme tokens
    val DarkBackground = Color(0xFF0D0E10)
    val DarkSurface = Color(0xFF181A1E)
    val DarkPrimaryText = Color(0xFFFFFFFF)
    val DarkSecondaryText = Color(0xFF8E95A2)
    val DarkBorder = Color(0xFF262930)
    val DarkMutedTrack = Color(0xFF22252B)

    // Restrained status accents
    val ActiveGreen = Color(0xFF10B981)
    val ActiveGreenTintLight = Color(0x1410B981)
    val ActiveGreenTintDark = Color(0x1F10B981)
    val UrgentRed = Color(0xFFEF4444)
    val UrgentRedTintLight = Color(0x12EF4444)
    val UrgentRedTintDark = Color(0x1FEF4444)

    // Compatibility static aliases for non-composable callers (e.g., enum metadata & legacy screens)
    val InkBlack = LightPrimaryText
    val ElectricEmerald = ActiveGreen
    val CoralRed = UrgentRed
    val PositiveGreen = ActiveGreen
    val ObsidianBackground = DarkBackground
    val SlateSurface = DarkMutedTrack
    val SlateCard = DarkSurface
    val SlateCardBorder = DarkBorder
    val SubtleDivider = DarkBorder
    val TextPrimary = DarkPrimaryText
    val TextSecondary = DarkSecondaryText
    val TextMuted = DarkSecondaryText
    val TextEyebrow = DarkSecondaryText
    val EmeraldTranslucent = ActiveGreenTintDark
    val CoralRedTranslucent = UrgentRedTintDark
    val DestructiveText = UrgentRed
    val DestructiveBorder = Color(0x40EF4444)
    val PillBorder = DarkBorder
    val NavBarSurface = DarkSurface
    val NavBarBorder = DarkBorder
    val AmberWarning = Color(0xFFD97706)
    val BlueAccent = Color(0xFF3B82F6)
    val PureWhite = LightSurface
    val VoltLime = ActiveGreen

    // Flat solid brushes for legacy callers — avoids decorative gradients
    val PrimaryActionBrush = Brush.linearGradient(listOf(LightPrimaryText, LightPrimaryText))
    val ProgressGradient = Brush.linearGradient(listOf(ActiveGreen, ActiveGreen))
    val HeroCardGradient = Brush.linearGradient(listOf(DarkSurface, DarkSurface))
}

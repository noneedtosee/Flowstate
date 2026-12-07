package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Deep Obsidian Void & Smoked Frosted Slate Surfaces (Calm Opal aesthetic)
val MonoPureBlack = Color(0xFF04060B)
val MonoVoid = Color(0xFF070B14)
val MonoSurface = Color(0xBA0B101B)
val MonoSurfaceElevated = Color(0xCC111828)
val MonoSurfaceHighlight = Color(0xFF1A2338)
val MonoBorderHairline = Color(0x22FFFFFF)
val MonoBorderStrong = Color(0x3DFFFFFF)

// Crisp Ivory White & Cool Neutral Ink Hierarchy
val MonoPureWhite = Color(0xFFF6F9FF)
val MonoOffWhite = Color(0xFFE2E9F6)
val MonoSilver = Color(0xFF9EAAC0)
val MonoMuted = Color(0xFF727F99)
val MonoDim = Color(0xFF4B566E)

// Refined Iridescent Opal Spectrum Accents (reserved for Gem, Active Aura, Progress Arcs & Status)
val AccentTeal = Color(0xFF7DD3FC)
val AccentTealSoft = Color(0xFF0E2336)
val OpalViolet = Color(0xFFA78BFA)
val OpalVioletSoft = Color(0xFF1D1736)
val OpalMint = Color(0xFF5EEAD4)
val OpalMintSoft = Color(0xFF0E2726)
val OpalSapphire = Color(0xFF60A5FA)

val AccentAmber = Color(0xFFF5B971)
val AccentAmberSoft = Color(0xFF2D2013)
val AccentCoral = Color(0xFFF27D72)
val AccentCoralSoft = Color(0xFF30181A)

// Semantic Smoked Glass & CTA Tokens
val OpalPureBlack = MonoPureBlack
val OpalDeepObsidian = MonoVoid
val OpalGlassCard = Color(0xB80B101B)
val OpalGlassCardElevated = Color(0xCC121A2B)
val OpalDockGlass = Color(0xE8090D17)
val OpalBorderHairline = Color(0x21FFFFFF)
val OpalBorderSubtle = Color(0x36A7C7FF)

val OpalIvoryCta = MonoPureWhite
val OpalIvoryCtaContent = MonoPureBlack

val OpalTextPrimary = MonoPureWhite
val OpalTextSecondary = MonoSilver
val OpalTextMuted = MonoMuted

// Specular Hairline & Restrained Iridescent Brushes
val OpalSpecularBorderBrush = Brush.linearGradient(
    colors = listOf(
        MonoPureWhite.copy(alpha = 0.18f),
        MonoPureWhite.copy(alpha = 0.08f),
        OpalViolet.copy(alpha = 0.06f)
    )
)

val OpalActiveBorderBrush = Brush.linearGradient(
    colors = listOf(
        AccentTeal.copy(alpha = 0.56f),
        OpalViolet.copy(alpha = 0.40f),
        OpalMint.copy(alpha = 0.44f)
    )
)

val OpalPrismLinearBrush = Brush.horizontalGradient(
    colors = listOf(
        AccentTeal,
        OpalSapphire,
        OpalViolet,
        OpalMint
    )
)

val OpalPrismVerticalBrush = Brush.verticalGradient(
    colors = listOf(
        AccentTeal,
        OpalSapphire,
        OpalViolet.copy(alpha = 0.85f)
    )
)

val OpalIvoryCtaBrush = Brush.horizontalGradient(
    colors = listOf(
        MonoPureWhite,
        MonoOffWhite
    )
)

val OpalSmokedSurfaceBrush = Brush.verticalGradient(
    colors = listOf(
        MonoPureWhite.copy(alpha = 0.045f),
        Color.Transparent
    )
)

// Sweep Gradients for Hero Score Ring & Countdown Dial
val MonoSweepRingBrush = Brush.sweepGradient(
    0.0f to AccentTeal,
    0.28f to MonoPureWhite,
    0.55f to OpalViolet,
    0.80f to OpalMint,
    1.0f to AccentTeal
)

val MonoFocusScoreRingBrush = Brush.sweepGradient(
    0.0f to AccentTeal,
    0.34f to MonoPureWhite,
    0.66f to OpalViolet,
    0.86f to OpalMint,
    1.0f to AccentTeal
)

val MonoPausedRingBrush = Brush.sweepGradient(
    0.0f to MonoBorderStrong,
    0.45f to AccentAmber.copy(alpha = 0.85f),
    0.75f to MonoPureWhite.copy(alpha = 0.55f),
    1.0f to MonoBorderStrong
)

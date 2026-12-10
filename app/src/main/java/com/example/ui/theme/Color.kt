package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Pitch-Black OLED Cosmic Void & Neutral Smoked Obsidian Pearl Glass Surfaces
val MonoPureBlack = Color(0xFF000000)
val MonoVoid = Color(0xFF050608)
val MonoSurface = Color(0xCC0D0E14)
val MonoSurfaceElevated = Color(0xE6151720)
val MonoSurfaceHighlight = Color(0xFF1F222E)
val MonoBorderHairline = Color(0x26FFFFFF)
val MonoBorderStrong = Color(0x48FFFFFF)

// Crisp Pearl Ivory White & High-Contrast Cool Mineral Ink Hierarchy
val MonoPureWhite = Color(0xFFF8FAFC)
val MonoOffWhite = Color(0xFFEAF0FA)
val MonoSilver = Color(0xFFB8C2D4)
val MonoMuted = Color(0xFF7E889B)
val MonoDim = Color(0xFF525A6B)

// Authentic Opal Iridescent Spectrum Accents (Ice Cyan, Iris Violet, Seafoam Mint, Rose Opal)
val AccentTeal = Color(0xFF8BE9FD)
val AccentTealSoft = Color(0xFF0F212B)
val OpalViolet = Color(0xFFC4B5FD)
val OpalVioletSoft = Color(0xFF1E1930)
val OpalMint = Color(0xFF6EE7B7)
val OpalMintSoft = Color(0xFF0E241E)
val OpalSapphire = Color(0xFF60A5FA)
val OpalMagentaPrism = Color(0xFFF5A6E6)

val AccentAmber = Color(0xFFF5B971)
val AccentAmberSoft = Color(0xFF2B2014)
val AccentCoral = Color(0xFFF27D72)
val AccentCoralSoft = Color(0xFF2D1719)

// Semantic Smoked Glass & CTA Tokens
val OpalPureBlack = MonoPureBlack
val OpalDeepObsidian = MonoVoid
val OpalGlassCard = Color(0xCC0D0E14)
val OpalGlassCardElevated = Color(0xE6151720)
val OpalDockGlass = Color(0xF50B0C11)
val OpalBorderHairline = Color(0x22FFFFFF)
val OpalBorderSubtle = Color(0x36FFFFFF)

val OpalIvoryCta = MonoPureWhite
val OpalIvoryCtaContent = MonoPureBlack

val OpalTextPrimary = MonoPureWhite
val OpalTextSecondary = MonoSilver
val OpalTextMuted = MonoMuted

// Razor-Thin Top-Lit Pearl Specular Hairline & Iridescent Active Brushes
val OpalSpecularBorderBrush = Brush.verticalGradient(
    colors = listOf(
        MonoPureWhite.copy(alpha = 0.22f),
        MonoPureWhite.copy(alpha = 0.08f),
        MonoPureWhite.copy(alpha = 0.03f)
    )
)

val OpalActiveBorderBrush = Brush.linearGradient(
    colors = listOf(
        MonoPureWhite.copy(alpha = 0.56f),
        AccentTeal.copy(alpha = 0.54f),
        OpalViolet.copy(alpha = 0.44f),
        OpalMint.copy(alpha = 0.42f)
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
        OpalViolet.copy(alpha = 0.88f)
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
        MonoPureWhite.copy(alpha = 0.05f),
        Color.Transparent
    )
)

// Sweep Gradients for Hero Score Ring & Countdown Dial
val MonoSweepRingBrush = Brush.sweepGradient(
    0.0f to AccentTeal,
    0.26f to MonoPureWhite,
    0.54f to OpalViolet,
    0.78f to OpalMint,
    1.0f to AccentTeal
)

val MonoFocusScoreRingBrush = Brush.sweepGradient(
    0.0f to AccentTeal,
    0.32f to MonoPureWhite,
    0.64f to OpalViolet,
    0.85f to OpalMint,
    1.0f to AccentTeal
)

val MonoPausedRingBrush = Brush.sweepGradient(
    0.0f to MonoBorderStrong,
    0.45f to AccentAmber.copy(alpha = 0.85f),
    0.75f to MonoPureWhite.copy(alpha = 0.55f),
    1.0f to MonoBorderStrong
)

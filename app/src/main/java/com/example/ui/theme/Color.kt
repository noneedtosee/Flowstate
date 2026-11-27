package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Refined OLED Void & Layered Slate Surfaces
val MonoPureBlack = Color(0xFF030406)
val MonoVoid = Color(0xFF07090D)
val MonoSurface = Color(0xFF0D1016)
val MonoSurfaceElevated = Color(0xFF151922)
val MonoSurfaceHighlight = Color(0xFF1E2430)
val MonoBorderHairline = Color(0xFF232936)
val MonoBorderStrong = Color(0xFF364054)

// Crisp Ice White & Cool Neutral Ink Hierarchy
val MonoPureWhite = Color(0xFFF5F7FA)
val MonoOffWhite = Color(0xFFE3E8F1)
val MonoSilver = Color(0xFFA7B1C3)
val MonoMuted = Color(0xFF7B8599)
val MonoDim = Color(0xFF4F586B)

// Subtle Semantic Accent Highlights (Ice Sky Blue, Warning Amber, Over-Limit Coral)
val AccentTeal = Color(0xFF7DD3FC)
val AccentTealSoft = Color(0xFF102536)
val AccentAmber = Color(0xFFF5B971)
val AccentAmberSoft = Color(0xFF302414)
val AccentCoral = Color(0xFFF27D72)
val AccentCoralSoft = Color(0xFF321A18)

// Semantic Surface Tokens
val OpalPureBlack = MonoPureBlack
val OpalDeepObsidian = MonoVoid
val OpalGlassCard = MonoSurface
val OpalGlassCardElevated = MonoSurfaceElevated
val OpalBorderHairline = MonoBorderHairline
val OpalBorderSubtle = MonoBorderStrong

val OpalTextPrimary = MonoPureWhite
val OpalTextSecondary = MonoSilver
val OpalTextMuted = MonoMuted

// Sweep Gradients & Subtle Radial Depth
val MonoSweepRingBrush = Brush.sweepGradient(
    0.0f to AccentTeal,
    0.35f to MonoPureWhite,
    0.70f to AccentTeal.copy(alpha = 0.72f),
    0.90f to MonoSilver,
    1.0f to AccentTeal
)

val MonoFocusScoreRingBrush = Brush.sweepGradient(
    0.0f to AccentTeal,
    0.45f to MonoPureWhite,
    0.80f to AccentTeal.copy(alpha = 0.55f),
    1.0f to AccentTeal
)

val MonoPausedRingBrush = Brush.sweepGradient(
    0.0f to MonoBorderStrong,
    0.5f to AccentAmber.copy(alpha = 0.75f),
    1.0f to MonoBorderStrong
)

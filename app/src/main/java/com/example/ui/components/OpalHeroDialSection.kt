package com.example.ui.components

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DailyScreenTimeStats
import com.example.model.FocusProgressState
import com.example.model.FocusSession
import com.example.model.computeAsteroidProximity
import com.example.model.formatSummaryMinutes
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.BrandDisplay
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoBorderHairline
import com.example.ui.theme.MonoFocusScoreRingBrush
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoOffWhite
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.MonoSurfaceHighlight
import com.example.ui.theme.MonoSweepRingBrush
import com.example.ui.theme.OpalMint
import com.example.ui.theme.OpalPrismLinearBrush
import com.example.ui.theme.OpalSpecularBorderBrush
import com.example.ui.theme.OpalViolet
import com.example.ui.theme.PrecisionMono

/**
 * Authentic Opal Home Hero floating openly on pitch-black OLED void:
 * - Floating Tier Crest + Shield presence + Streak & Percentile chips
 * - Open orbital 5-level evolving caustic Gem hovering directly over the starfield
 * - Oversized tabular Focus Score + horizontal Screen Time Budget Bar + Bento summary tiles
 */
@Composable
fun OpalHeroDialSection(
    stats: DailyScreenTimeStats,
    focusSession: FocusSession,
    focusProgress: FocusProgressState,
    modifier: Modifier = Modifier,
    dailyBudgetMinutes: Int = 240,
    streakDays: Int = 0,
    shieldedAppsCount: Int = 0,
    onOpenProfileTab: () -> Unit = {},
    onOpenAppShield: () -> Unit = {},
    onCaptureAsteroid: () -> Int = { 0 },
    isPowerSaveMode: Boolean = false
) {
    val haptics = LocalHapticFeedback.current
    val isSessionActive = focusSession.isRunning
    val activeGem = remember(focusProgress) { focusProgress.activeFocusGem() }
    val gemPalette = remember(activeGem.tier) { gemPaletteFor(activeGem.tier) }
    val proximity = remember(stats.focusScore, focusProgress) {
        computeAsteroidProximity(stats.focusScore, focusProgress)
    }

    val animatedProximityScale by animateFloatAsState(
        targetValue = proximity.asteroidScale,
        animationSpec = tween(720, easing = FastOutSlowInEasing),
        label = "asteroid_proximity_scale"
    )
    val animatedScore by animateFloatAsState(
        targetValue = stats.focusScore.toFloat(),
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "opal_hero_score_sweep"
    )
    val animatedGoalSweep by animateFloatAsState(
        targetValue = focusProgress.dailyGoalProgress * 360f,
        animationSpec = tween(720, easing = FastOutSlowInEasing),
        label = "opal_hero_goal_sweep"
    )
    val animatedScoreInt = rememberAnimatedIntCount(
        target = stats.focusScore,
        label = "opal_hero_score_int"
    )

    val safeDailyBudget = dailyBudgetMinutes.coerceAtLeast(30)
    val budgetRatio = (stats.totalScreenTimeMinutes.toFloat() / safeDailyBudget.toFloat()).coerceIn(0f, 1.2f)
    val animatedBudgetFill by animateFloatAsState(
        targetValue = budgetRatio.coerceIn(0.03f, 1f),
        animationSpec = tween(650, easing = FastOutSlowInEasing),
        label = "home_budget_fill"
    )

    val breathAnim: State<Float>?
    val haloSpinAnim: State<Float>?
    if (!isPowerSaveMode) {
        val infiniteTransition = rememberInfiniteTransition(label = "opal_home_gem_hero")
        breathAnim = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "hero_breath"
        )
        haloSpinAnim = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 20000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "hero_spin"
        )
    } else {
        breathAnim = null
        haloSpinAnim = null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp)
            .testTag("opal_hero_dial_section"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Floating Tier Crest + Shield Status + Streak & Percentile Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = activeGem.tier.tierName.uppercase(),
                        color = gemPalette.primary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono,
                        letterSpacing = 1.1.sp
                    )
                    if (shieldedAppsCount > 0) {
                        Box(
                            modifier = Modifier
                                .size(3.5.dp)
                                .clip(CircleShape)
                                .background(MonoMuted)
                        )
                        Text(
                            text = "$shieldedAppsCount SHIELDED",
                            color = MonoSilver,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono,
                            letterSpacing = 0.6.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Daily Clarity",
                    color = MonoPureWhite,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = BrandDisplay,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (streakDays > 0) {
                    Surface(
                        color = AccentTealSoft.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.55.dp, AccentTeal.copy(alpha = 0.48f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalFireDepartment,
                                contentDescription = "Streak days",
                                tint = AccentTeal,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "${streakDays}d",
                                color = AccentTeal,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PrecisionMono
                            )
                        }
                    }
                }

                Surface(
                    color = MonoSurfaceElevated.copy(alpha = 0.86f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.55.dp, OpalSpecularBorderBrush)
                ) {
                    Text(
                        text = focusProgress.focusPercentileLabel,
                        color = MonoOffWhite,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Open-Space Orbital Asteroid drifting into Capture Reticle as Focus Score climbs
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(218.dp)
        ) {
            Canvas(modifier = Modifier.size(218.dp)) {
                val breathPhase = breathAnim?.value ?: 0.45f
                val haloSpinDeg = haloSpinAnim?.value ?: 0f
                val dialPx = 218.dp.toPx()
                val outerStroke = 6.dp.toPx()
                val outerRadius = (dialPx - outerStroke - 14.dp.toPx()) / 2f
                val innerRadius = outerRadius - 10.dp.toPx()
                val tickOuter = outerRadius + 7.dp.toPx()
                val center = Offset(dialPx / 2f, dialPx / 2f)

                // Atmospheric halo intensifying as asteroid enters foreground capture range
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            gemPalette.glow.copy(
                                alpha = ((if (isSessionActive || proximity.isInCaptureRange) 0.24f else 0.12f) +
                                    0.07f * breathPhase) * (0.75f + proximity.proximityFraction * 0.45f)
                            ),
                            gemPalette.secondary.copy(alpha = 0.09f + 0.04f * breathPhase),
                            Color.Transparent
                        ),
                        center = center,
                        radius = dialPx * (0.52f + 0.04f * breathPhase)
                    ),
                    radius = dialPx * (0.52f + 0.04f * breathPhase),
                    center = center
                )

                // 24 precision astronomical tick marks
                for (step in 0 until 24) {
                    val isCardinal = step % 6 == 0
                    val angleRad = Math.toRadians((step * 15.0) - 90.0)
                    val cosA = kotlin.math.cos(angleRad).toFloat()
                    val sinA = kotlin.math.sin(angleRad).toFloat()
                    val innerTick = tickOuter - (if (isCardinal) 4.5.dp.toPx() else 2.2.dp.toPx())
                    drawLine(
                        color = if (isCardinal) {
                            gemPalette.primary.copy(alpha = 0.56f)
                        } else {
                            MonoPureWhite.copy(alpha = 0.15f)
                        },
                        start = Offset(center.x + innerTick * cosA, center.y + innerTick * sinA),
                        end = Offset(center.x + tickOuter * cosA, center.y + tickOuter * sinA),
                        strokeWidth = if (isCardinal) 1.25.dp.toPx() else 0.75.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                rotate(degrees = haloSpinDeg, pivot = center) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            0.0f to gemPalette.primary.copy(alpha = 0.45f),
                            0.35f to Color.Transparent,
                            0.72f to gemPalette.secondary.copy(alpha = 0.38f),
                            1.0f to gemPalette.primary.copy(alpha = 0.45f),
                            center = center
                        ),
                        radius = outerRadius + 4.5.dp.toPx(),
                        center = center,
                        style = Stroke(width = 0.9.dp.toPx())
                    )
                }

                drawCircle(
                    color = MonoBorderHairline.copy(alpha = 0.52f),
                    radius = outerRadius,
                    style = Stroke(width = outerStroke)
                )

                val sweep = (animatedScore / 100f) * 360f
                if (sweep > 0.5f) {
                    drawArc(
                        brush = MonoFocusScoreRingBrush,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = Stroke(width = outerStroke + 8.dp.toPx(), cap = StrokeCap.Round),
                        alpha = 0.16f + 0.05f * breathPhase
                    )
                    drawArc(
                        brush = MonoFocusScoreRingBrush,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = Stroke(width = outerStroke, cap = StrokeCap.Round)
                    )

                    val tipAngleRad = Math.toRadians((sweep - 90f).toDouble())
                    val tipOffset = Offset(
                        x = center.x + outerRadius * kotlin.math.cos(tipAngleRad).toFloat(),
                        y = center.y + outerRadius * kotlin.math.sin(tipAngleRad).toFloat()
                    )
                    drawCircle(
                        color = gemPalette.glow.copy(alpha = 0.42f + 0.16f * breathPhase),
                        radius = 6.5.dp.toPx(),
                        center = tipOffset
                    )
                    drawCircle(
                        color = MonoPureWhite,
                        radius = 2.8.dp.toPx(),
                        center = tipOffset
                    )
                }

                drawCircle(
                    color = MonoBorderHairline.copy(alpha = 0.28f),
                    radius = innerRadius,
                    style = Stroke(width = 2.4.dp.toPx())
                )
                if (animatedGoalSweep > 0.5f) {
                    drawArc(
                        brush = MonoSweepRingBrush,
                        startAngle = -90f,
                        sweepAngle = animatedGoalSweep,
                        useCenter = false,
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
                        alpha = 0.85f
                    )
                }
            }

            // Floating zero-gravity Space Asteroid inside open capture reticle (no pedestal)
            OpalFocusGemVisual(
                isSessionActive = isSessionActive,
                isPowerSaveMode = isPowerSaveMode,
                size = 148.dp,
                showPedestal = false,
                tier = activeGem.tier,
                growthLevel = activeGem.growthLevel,
                isUnlocked = true,
                showOrbitalHalo = true,
                proximityScale = animatedProximityScale,
                isInCaptureRange = proximity.isInCaptureRange,
                isOverdrive = proximity.isOverdriveBonus,
                showCaptureReticle = true,
                isCapturedToday = proximity.capturedToday,
                veinIntensity = 0.72f + proximity.proximityFraction * 0.58f,
                modifier = Modifier
                    .opalSpringClickable(shape = CircleShape) {
                        if (proximity.canCapture) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onCaptureAsteroid()
                        } else {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenProfileTab()
                        }
                    }
                    .testTag("home_orbital_asteroid_visual")
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Interactive Proximity Telemetry & 97+/99+ Asteroid Capture Pill CTA
        Surface(
            color = when {
                proximity.canCapture && proximity.isOverdriveBonus -> OpalViolet.copy(alpha = 0.24f)
                proximity.canCapture -> AccentTealSoft.copy(alpha = 0.92f)
                proximity.capturedToday -> MonoSurfaceElevated.copy(alpha = 0.86f)
                else -> MonoSurfaceElevated.copy(alpha = 0.72f)
            },
            shape = CircleShape,
            border = BorderStroke(
                width = if (proximity.canCapture) 1.0.dp else 0.55.dp,
                brush = when {
                    proximity.canCapture && proximity.isOverdriveBonus -> OpalPrismLinearBrush
                    proximity.canCapture -> Brush.horizontalGradient(listOf(OpalMint, AccentTeal))
                    proximity.capturedToday -> Brush.horizontalGradient(
                        listOf(OpalMint.copy(alpha = 0.45f), AccentTeal.copy(alpha = 0.45f))
                    )
                    else -> OpalSpecularBorderBrush
                }
            ),
            modifier = Modifier
                .opalSpringClickable(shape = CircleShape) {
                    if (proximity.canCapture) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onCaptureAsteroid()
                    } else {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenProfileTab()
                    }
                }
                .testTag("home_capture_asteroid_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.5.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                proximity.canCapture && proximity.isOverdriveBonus -> OpalViolet
                                proximity.canCapture || proximity.capturedToday -> OpalMint
                                proximity.focusScore >= 82 -> AccentAmber
                                else -> MonoSilver
                            }
                        )
                )
                Text(
                    text = when {
                        proximity.canCapture && proximity.isOverdriveBonus ->
                            "OVERDRIVE 99+ • CAPTURE & LOCK (+60 PTS)"
                        proximity.canCapture ->
                            "CAPTURE & LOCK IN CABINET • +35 PTS"
                        proximity.capturedToday ->
                            "VAULTED IN CABINET (${focusProgress.capturedAsteroids.size}) • TAP TO EQUIP"
                        else ->
                            "${proximity.zoneLabel} • ${proximity.distanceKm} KM • CAPTURE AT 97+"
                    },
                    color = when {
                        proximity.canCapture -> MonoPureWhite
                        proximity.capturedToday -> OpalMint
                        else -> MonoSilver
                    },
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = PrecisionMono,
                    letterSpacing = 0.65.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Compact Active Focus Gem 5-Level Pill right beneath the Capture CTA
        Surface(
            color = MonoSurfaceElevated.copy(alpha = 0.78f),
            shape = CircleShape,
            border = BorderStroke(0.55.dp, OpalSpecularBorderBrush),
            modifier = Modifier
                .opalSpringClickable(shape = CircleShape) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenProfileTab()
                }
                .testTag("home_gem_growth_pill")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                val stageLabel = if (activeGem.growthLevel >= activeGem.maxGrowthLevel) {
                    "TRUE FORM • LV 5"
                } else {
                    "CRACK ${activeGem.growthLevel}/4"
                }
                Text(
                    text = buildString {
                        if (activeGem.isUsingVaultSpecimen) append("EQUIPPED ")
                        append("${activeGem.displayName.uppercase()} • $stageLabel")
                    },
                    color = gemPalette.highlight,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = PrecisionMono,
                    letterSpacing = 0.7.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (lvl in 1..activeGem.maxGrowthLevel) {
                        val filled = lvl <= activeGem.growthLevel
                        Box(
                            modifier = Modifier
                                .size(width = if (lvl == activeGem.growthLevel) 10.dp else 5.dp, height = 5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) gemPalette.primary else MonoSurfaceHighlight
                                )
                        )
                    }
                }
                Text(
                    text = when {
                        activeGem.isMaxedOut -> "TRUE FORM"
                        activeGem.nextGemTier != null && activeGem.growthLevel == activeGem.maxGrowthLevel ->
                            "${activeGem.pointsToMaxOrNextTier}p → ${activeGem.nextGemTier.gemName.substringBefore(" ")}"
                        activeGem.growthLevel == activeGem.maxGrowthLevel - 1 ->
                            "${activeGem.pointsToNextLevel}p → TRUE FORM"
                        else -> "${activeGem.pointsToNextLevel}p"
                    },
                    color = MonoSilver,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = PrecisionMono,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Oversized Borderless Focus Score Readout below the Gem
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "$animatedScoreInt",
                    color = MonoPureWhite,
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = PrecisionMono,
                    lineHeight = 44.sp,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "/100",
                    color = MonoMuted,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PrecisionMono,
                    modifier = Modifier.padding(bottom = 7.dp),
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
            Text(
                text = "FOCUS SCORE  •  ${focusProgress.pointsEarnedToday}/${focusProgress.dailyGoalPoints} PTS TODAY",
                color = AccentTeal,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PrecisionMono,
                letterSpacing = 1.0.sp,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Horizontal Opal Screen Time Budget Bar
        OpalGlassSurface(
            shape = RoundedCornerShape(18.dp),
            elevated = false,
            modifier = Modifier
                .fillMaxWidth()
                .opalSpringClickable(shape = RoundedCornerShape(18.dp)) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenProfileTab()
                }
                .testTag("home_screen_time_budget_bar")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "DAILY SCREEN TIME BUDGET",
                        color = MonoSilver,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PrecisionMono,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = "${stats.totalScreenTimeFormatted} / ${formatSummaryMinutes(safeDailyBudget)}",
                        color = when {
                            budgetRatio >= 1f -> AccentCoral
                            budgetRatio >= 0.8f -> AccentAmber
                            else -> MonoPureWhite
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(MonoSurfaceHighlight)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedBudgetFill)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    budgetRatio >= 1f -> Brush.horizontalGradient(listOf(AccentAmber, AccentCoral))
                                    budgetRatio >= 0.8f -> Brush.horizontalGradient(listOf(AccentTeal, AccentAmber))
                                    else -> OpalPrismLinearBrush
                                }
                            )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Interactive Screen Time Today vs Time Reclaimed Bento Tiles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OpalGlassSurface(
                shape = RoundedCornerShape(18.dp),
                elevated = true,
                modifier = Modifier
                    .weight(1f)
                    .opalSpringClickable(shape = RoundedCornerShape(18.dp)) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenProfileTab()
                    }
                    .testTag("home_screen_time_tile")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.HourglassTop,
                            contentDescription = "Screen time today",
                            tint = MonoSilver,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Screen Time",
                            color = MonoSilver,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = EditorialSans
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stats.totalScreenTimeFormatted,
                        color = MonoPureWhite,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${stats.pickupsToday} pickups • ${stats.firstPickupTime}",
                        color = MonoMuted,
                        fontSize = 10.sp,
                        fontFamily = EditorialSans,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            OpalGlassSurface(
                shape = RoundedCornerShape(18.dp),
                elevated = true,
                modifier = Modifier
                    .weight(1f)
                    .opalSpringClickable(shape = RoundedCornerShape(18.dp)) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenAppShield()
                    }
                    .testTag("home_time_saved_tile")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = "Time reclaimed",
                            tint = OpalMint,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Time Saved",
                            color = MonoSilver,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = EditorialSans
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stats.savedTimeFormatted,
                        color = OpalMint,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${focusProgress.temptationsResistedToday} urges resisted",
                        color = OpalMint.copy(alpha = 0.78f),
                        fontSize = 10.sp,
                        fontFamily = EditorialSans,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

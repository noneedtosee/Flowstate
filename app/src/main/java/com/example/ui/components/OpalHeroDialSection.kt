package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DailyScreenTimeStats
import com.example.model.FocusProgressState
import com.example.model.FocusSession
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoBorderHairline
import com.example.ui.theme.MonoBorderStrong
import com.example.ui.theme.MonoFocusScoreRingBrush
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoOffWhite
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurface
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.MonoSweepRingBrush
import com.example.ui.theme.OpalActiveBorderBrush
import com.example.ui.theme.OpalGlassCardElevated
import com.example.ui.theme.OpalMint
import com.example.ui.theme.OpalSpecularBorderBrush
import com.example.ui.theme.OpalViolet
import com.example.ui.theme.PrecisionMono

enum class HeroDialMode(val label: String) {
    FOCUS_SCORE("Focus Score"),
    DAILY_GOAL("Daily Goal"),
    QUICK_TIMER("Quick Timer")
}

@Composable
fun OpalHeroDialSection(
    stats: DailyScreenTimeStats,
    focusSession: FocusSession,
    focusProgress: FocusProgressState,
    onStartQuickSession: () -> Unit,
    modifier: Modifier = Modifier,
    isPowerSaveMode: Boolean = false
) {
    var selectedMode by remember { mutableStateOf(HeroDialMode.FOCUS_SCORE) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("opal_hero_dial_section"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Sleek Smoked-Glass Pill Switcher (no heavy rainbow blocks)
        OpalGlassSurface(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier.padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                HeroDialMode.values().forEach { mode ->
                    val isSelected = selectedMode == mode
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .opalSpringClickable(shape = RoundedCornerShape(20.dp)) {
                                selectedMode = mode
                            }
                            .background(
                                color = if (isSelected) OpalGlassCardElevated else Color.Transparent,
                                shape = RoundedCornerShape(20.dp)
                            )
                            .then(
                                if (isSelected) {
                                    Modifier.border(0.85.dp, OpalActiveBorderBrush, RoundedCornerShape(20.dp))
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 13.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = mode.label,
                            color = if (isSelected) MonoPureWhite else MonoMuted,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            fontFamily = EditorialSans
                        )
                    }
                }
            }
        }

        AnimatedContent(
            targetState = selectedMode,
            transitionSpec = {
                (fadeIn(tween(240)) + scaleIn(
                    initialScale = 0.97f,
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
                )) togetherWith fadeOut(tween(150))
            },
            label = "hero_dial_transition"
        ) { mode ->
            OpalGlassSurface(
                shape = RoundedCornerShape(26.dp),
                highlighted = focusSession.isRunning,
                modifier = Modifier.fillMaxWidth()
            ) {
                when (mode) {
                    HeroDialMode.FOCUS_SCORE -> {
                        UnifiedOpalGemStageContent(
                            stats = stats,
                            focusSession = focusSession,
                            focusProgress = focusProgress,
                            isPowerSaveMode = isPowerSaveMode,
                            onStartQuickSession = onStartQuickSession
                        )
                    }
                    HeroDialMode.DAILY_GOAL -> {
                        DualFocusBalanceContent(
                            stats = stats,
                            focusProgress = focusProgress,
                            isSessionActive = focusSession.isRunning,
                            isPowerSaveMode = isPowerSaveMode
                        )
                    }
                    HeroDialMode.QUICK_TIMER -> {
                        QuickSessionDialContent(
                            focusSession = focusSession,
                            focusProgress = focusProgress,
                            isPowerSaveMode = isPowerSaveMode,
                            onStartQuickSession = onStartQuickSession
                        )
                    }
                }
            }
        }
    }
}

/**
 * Unified 3-in-1 Opal Home Centerpiece:
 * 1) Floating 3D Opal Focus Gem over cosmic obsidian pedestal
 * 2) Orbital Focus Score & Daily Target arcs
 * 3) Screen Time vs Time Reclaimed + One-tap Ivory Quick Lock / Countdown bar
 */
@Composable
private fun UnifiedOpalGemStageContent(
    stats: DailyScreenTimeStats,
    focusSession: FocusSession,
    focusProgress: FocusProgressState,
    isPowerSaveMode: Boolean,
    onStartQuickSession: () -> Unit
) {
    val isSessionActive = focusSession.isRunning
    val animatedScore by animateFloatAsState(
        targetValue = stats.focusScore.toFloat(),
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "mono_score"
    )
    val animatedGoalSweep by animateFloatAsState(
        targetValue = focusProgress.dailyGoalProgress * 360f,
        animationSpec = tween(720, easing = FastOutSlowInEasing),
        label = "unified_goal_sweep"
    )
    val animatedScoreInt = rememberAnimatedIntCount(
        target = stats.focusScore,
        label = "focus_score_int"
    )

    val breathState: State<Float>?
    val haloSpinState: State<Float>?
    if (!isPowerSaveMode) {
        val infiniteTransition = rememberInfiniteTransition(label = "hero_gem_halo")
        breathState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "hero_breath"
        )
        haloSpinState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 20000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "hero_spin"
        )
    } else {
        breathState = null
        haloSpinState = null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Tier & Focus Rank Smoked Header Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Focus Gem",
                    color = MonoMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = EditorialSans
                )
                Text(
                    text = focusProgress.currentTier.tierName,
                    color = MonoPureWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = EditorialSans
                )
            }

            Surface(
                color = MonoSurfaceElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.75.dp, OpalSpecularBorderBrush)
            ) {
                Text(
                    text = focusProgress.focusPercentileLabel,
                    color = AccentTeal,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = PrecisionMono,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        // Unified Gem Pedestal + Orbital Score & Target Ring Stage
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(236.dp)
        ) {
            Canvas(modifier = Modifier.size(236.dp)) {
                val breathPhase = breathState?.value ?: 0.45f
                val haloSpinDeg = haloSpinState?.value ?: 0f
                val dialPx = 236.dp.toPx()
                val outerStroke = 8.dp.toPx()
                val outerRadius = (dialPx - outerStroke - 10.dp.toPx()) / 2f
                val innerRadius = outerRadius - 12.dp.toPx()
                val center = Offset(dialPx / 2f, dialPx / 2f)

                // Deep cavern breathing aura behind Gem & Ring
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AccentTeal.copy(alpha = (if (isSessionActive) 0.24f else 0.15f) + 0.08f * breathPhase),
                            OpalViolet.copy(alpha = 0.12f + 0.06f * breathPhase),
                            Color.Transparent
                        ),
                        center = center,
                        radius = dialPx * (0.50f + 0.05f * breathPhase)
                    ),
                    radius = dialPx * (0.50f + 0.05f * breathPhase),
                    center = center
                )

                // Rotating fine specular orbit ring
                rotate(degrees = haloSpinDeg, pivot = center) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            0.0f to AccentTeal.copy(alpha = 0.45f),
                            0.35f to Color.Transparent,
                            0.72f to OpalViolet.copy(alpha = 0.40f),
                            1.0f to AccentTeal.copy(alpha = 0.45f),
                            center = center
                        ),
                        radius = outerRadius + 5.dp.toPx(),
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }

                // Outer Focus Score Ring Track + Arc
                drawCircle(
                    color = MonoBorderHairline.copy(alpha = 0.75f),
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
                        style = Stroke(width = outerStroke + 10.dp.toPx(), cap = StrokeCap.Round),
                        alpha = 0.16f + 0.06f * breathPhase
                    )
                    drawArc(
                        brush = MonoFocusScoreRingBrush,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = Stroke(width = outerStroke, cap = StrokeCap.Round)
                    )
                }

                // Subtle Inner Daily Target Orbital Arc
                drawCircle(
                    color = MonoBorderHairline.copy(alpha = 0.42f),
                    radius = innerRadius,
                    style = Stroke(width = 3.dp.toPx())
                )
                if (animatedGoalSweep > 0.5f) {
                    drawArc(
                        brush = MonoSweepRingBrush,
                        startAngle = -90f,
                        sweepAngle = animatedGoalSweep,
                        useCenter = false,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                        alpha = 0.78f
                    )
                }
            }

            // Inner Smoked Obsidian Medallion containing floating 3D Opal Gem + Score Readout
            Box(
                modifier = Modifier
                    .size(182.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(OpalGlassCardElevated, MonoSurface, MonoPureBlack)
                        )
                    )
                    .border(
                        width = 0.85.dp,
                        brush = if (isSessionActive) OpalActiveBorderBrush else OpalSpecularBorderBrush,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    OpalFocusGemVisual(
                        isSessionActive = isSessionActive,
                        isPowerSaveMode = isPowerSaveMode,
                        size = 76.dp,
                        showPedestal = true
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "$animatedScoreInt",
                        color = MonoPureWhite,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono,
                        lineHeight = 36.sp
                    )

                    Text(
                        text = "Focus Score",
                        color = AccentTeal,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = EditorialSans
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Screen Time vs Time Reclaimed Smoked Strip
        OpalGlassSurface(
            shape = RoundedCornerShape(16.dp),
            elevated = true,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.HourglassTop,
                            contentDescription = "Screen time",
                            tint = MonoSilver,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Screen Time",
                            color = MonoMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = EditorialSans
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stats.totalScreenTimeFormatted,
                        color = MonoOffWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(30.dp)
                        .background(MonoBorderHairline)
                )

                Column(horizontalAlignment = Alignment.End) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = "Saved time",
                            tint = OpalMint,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Time Reclaimed",
                            color = MonoSilver,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = EditorialSans
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stats.savedTimeFormatted,
                        color = AccentTeal,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Integrated Quick Focus / Countdown Action Pill
        if (!focusSession.isRunning) {
            OpalPrimaryPillButton(
                onClick = onStartQuickSession,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Start Session",
                    tint = MonoPureBlack,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Start 25-Min Deep Session",
                    color = MonoPureBlack,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = EditorialSans
                )
            }
        } else {
            OpalSecondaryPillButton(
                onClick = onStartQuickSession,
                highlighted = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Active Focus Countdown",
                    tint = AccentTeal,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Session Active • ${focusSession.formattedRemaining}",
                    color = MonoPureWhite,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PrecisionMono
                )
            }
        }
    }
}

@Composable
private fun DualFocusBalanceContent(
    stats: DailyScreenTimeStats,
    focusProgress: FocusProgressState,
    isSessionActive: Boolean,
    isPowerSaveMode: Boolean
) {
    val animatedScoreInt = rememberAnimatedIntCount(stats.focusScore, "dual_score_int")
    val goalPercentTarget = (focusProgress.dailyGoalProgress * 100f).toInt().coerceIn(0, 100)
    val animatedGoalPercent = rememberAnimatedIntCount(goalPercentTarget, "dual_goal_pct_int")
    val animatedScoreSweep by animateFloatAsState(
        targetValue = (stats.focusScore / 100f) * 360f,
        animationSpec = tween(680, easing = FastOutSlowInEasing),
        label = "dual_score_sweep"
    )
    val animatedGoalSweep by animateFloatAsState(
        targetValue = focusProgress.dailyGoalProgress * 360f,
        animationSpec = tween(680, easing = FastOutSlowInEasing),
        label = "dual_goal_sweep"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(116.dp)
                ) {
                    Canvas(modifier = Modifier.size(116.dp)) {
                        val stroke = 8.dp.toPx()
                        val r = (116.dp.toPx() - stroke) / 2
                        drawCircle(MonoBorderHairline, radius = r, style = Stroke(stroke))
                        if (animatedScoreSweep > 0.5f) {
                            drawArc(
                                brush = MonoFocusScoreRingBrush,
                                startAngle = -90f,
                                sweepAngle = animatedScoreSweep,
                                useCenter = false,
                                style = Stroke(stroke + 6.dp.toPx(), cap = StrokeCap.Round),
                                alpha = 0.16f
                            )
                            drawArc(
                                brush = MonoFocusScoreRingBrush,
                                startAngle = -90f,
                                sweepAngle = animatedScoreSweep,
                                useCenter = false,
                                style = Stroke(stroke, cap = StrokeCap.Round)
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$animatedScoreInt",
                            color = MonoPureWhite,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono
                        )
                        Text(
                            text = "SCORE",
                            color = MonoSilver,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Clarity Index",
                    color = MonoSilver,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = EditorialSans
                )
            }

            Text(
                text = "/",
                color = MonoBorderStrong,
                fontSize = 22.sp,
                fontWeight = FontWeight.Light,
                fontFamily = PrecisionMono
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(116.dp)
                ) {
                    Canvas(modifier = Modifier.size(116.dp)) {
                        val stroke = 8.dp.toPx()
                        val r = (116.dp.toPx() - stroke) / 2
                        drawCircle(MonoBorderHairline, radius = r, style = Stroke(stroke))
                        if (animatedGoalSweep > 0.5f) {
                            drawArc(
                                brush = MonoSweepRingBrush,
                                startAngle = -90f,
                                sweepAngle = animatedGoalSweep,
                                useCenter = false,
                                style = Stroke(stroke + 6.dp.toPx(), cap = StrokeCap.Round),
                                alpha = 0.16f
                            )
                            drawArc(
                                brush = MonoSweepRingBrush,
                                startAngle = -90f,
                                sweepAngle = animatedGoalSweep,
                                useCenter = false,
                                style = Stroke(stroke, cap = StrokeCap.Round)
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$animatedGoalPercent%",
                            color = AccentTeal,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono
                        )
                        Text(
                            text = "TARGET",
                            color = MonoSilver,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Daily Goal",
                    color = MonoSilver,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = EditorialSans
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        OpalGlassSurface(
            shape = RoundedCornerShape(14.dp),
            elevated = true,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OpalFocusGemVisual(
                        isSessionActive = isSessionActive,
                        isPowerSaveMode = isPowerSaveMode,
                        size = 26.dp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = focusProgress.currentTier.tierName,
                        color = MonoPureWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = EditorialSans
                    )
                }
                Text(
                    text = "${focusProgress.dailyFocusGoalMinutes}m daily goal",
                    color = AccentTeal,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = EditorialSans
                )
            }
        }
    }
}

@Composable
private fun QuickSessionDialContent(
    focusSession: FocusSession,
    focusProgress: FocusProgressState,
    isPowerSaveMode: Boolean,
    onStartQuickSession: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OpalTimerDial(
            session = focusSession,
            size = 186,
            isPowerSaveMode = isPowerSaveMode
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (!focusSession.isRunning) {
            OpalPrimaryPillButton(
                onClick = onStartQuickSession,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Start Session",
                    tint = MonoPureBlack,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Start 25-Min Deep Session",
                    color = MonoPureBlack,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = EditorialSans
                )
            }
        } else {
            OpalGlassSurface(
                shape = RoundedCornerShape(12.dp),
                elevated = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Text(
                        text = "${focusProgress.currentIntensity.displayName} Depth",
                        color = MonoOffWhite,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = EditorialSans
                    )
                    Text(
                        text = if (focusSession.isDeepFocus) "Strict Lock" else "Balanced",
                        color = AccentTeal,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = EditorialSans
                    )
                }
            }
        }
    }
}

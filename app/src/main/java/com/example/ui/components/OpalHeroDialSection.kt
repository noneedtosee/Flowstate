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
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AmbientSoundscapeState
import com.example.model.BreathPattern
import com.example.model.DailyIntentionEntry
import com.example.model.DailyScreenTimeStats
import com.example.model.FocusProgressState
import com.example.model.FocusSession
import com.example.model.GuidedBreathState
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoBorderHairline
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoOffWhite
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurface
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.MonoFocusScoreRingBrush
import com.example.ui.theme.MonoSweepRingBrush
import com.example.ui.theme.OpalActiveBorderBrush
import com.example.ui.theme.OpalGlassCardElevated
import com.example.ui.theme.OpalMint
import com.example.ui.theme.OpalSpecularBorderBrush
import com.example.ui.theme.OpalViolet
import com.example.ui.theme.PrecisionMono

/**
 * Exact Opal Home Centerpiece Hero:
 * - Tier crest + focus percentile + day streak strip
 * - Luminous 3D Iridescent Focus Gem on obsidian pedestal inside the Focus Score Ring
 *   with cosmic 15-degree compass ticks and orbiting score beacon
 * - Interactive Screen Time vs. Time Reclaimed Bento tiles
 * - Primary Ivory Start Session CTA Pill (or Active Session live status pill)
 */
@Composable
fun OpalHeroDialSection(
    stats: DailyScreenTimeStats,
    focusSession: FocusSession,
    focusProgress: FocusProgressState,
    todayIntention: DailyIntentionEntry,
    breathState: GuidedBreathState,
    soundscapeState: AmbientSoundscapeState,
    onSelectBreathPattern: (BreathPattern) -> Unit,
    onToggleBreathReset: () -> Unit,
    onCycleSoundscapeTrack: () -> Unit,
    onToggleSoundscapePlay: () -> Unit,
    onOpenFocusTab: () -> Unit,
    modifier: Modifier = Modifier,
    streakDays: Int = 0,
    onOpenQuickStartSheet: () -> Unit = onOpenFocusTab,
    onOpenProfileTab: () -> Unit = {},
    onOpenAppShield: () -> Unit = {},
    isPowerSaveMode: Boolean = false
) {
    val haptics = LocalHapticFeedback.current
    val isSessionActive = focusSession.isRunning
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

    OpalGlassSurface(
        shape = RoundedCornerShape(28.dp),
        highlighted = isSessionActive,
        modifier = modifier
            .fillMaxWidth()
            .testTag("opal_hero_dial_section")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Tier Crest + Focus Percentile + Streak Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = focusProgress.currentTier.tierName.uppercase(),
                        color = AccentTeal,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono,
                        letterSpacing = 1.0.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isSessionActive) "Focus Shield Active" else "Daily Clarity",
                        color = MonoPureWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = EditorialSans
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (streakDays > 0) {
                        Surface(
                            color = AccentTealSoft,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(0.7.dp, AccentTeal.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "${streakDays}d streak",
                                color = AccentTeal,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PrecisionMono,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Surface(
                        color = MonoSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.75.dp, OpalSpecularBorderBrush)
                    ) {
                        Text(
                            text = focusProgress.focusPercentileLabel,
                            color = MonoSilver,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Cosmic 3D Focus Gem + Pedestal inside Focus Score Orbital Ring
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(260.dp)
            ) {
                Canvas(modifier = Modifier.size(260.dp)) {
                    val breathPhase = breathAnim?.value ?: 0.45f
                    val haloSpinDeg = haloSpinAnim?.value ?: 0f
                    val dialPx = 260.dp.toPx()
                    val outerStroke = 8.dp.toPx()
                    val outerRadius = (dialPx - outerStroke - 14.dp.toPx()) / 2f
                    val innerRadius = outerRadius - 12.dp.toPx()
                    val tickOuter = outerRadius + 7.dp.toPx()
                    val center = Offset(dialPx / 2f, dialPx / 2f)

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                AccentTeal.copy(alpha = (if (isSessionActive) 0.27f else 0.17f) + 0.08f * breathPhase),
                                OpalViolet.copy(alpha = 0.14f + 0.06f * breathPhase),
                                Color.Transparent
                            ),
                            center = center,
                            radius = dialPx * (0.50f + 0.05f * breathPhase)
                        ),
                        radius = dialPx * (0.50f + 0.05f * breathPhase),
                        center = center
                    )

                    // 24 subtle cosmic compass ticks around the outer orbit
                    for (step in 0 until 24) {
                        val isCardinal = step % 6 == 0
                        val angleRad = Math.toRadians((step * 15.0) - 90.0)
                        val cosA = kotlin.math.cos(angleRad).toFloat()
                        val sinA = kotlin.math.sin(angleRad).toFloat()
                        val innerTick = tickOuter - (if (isCardinal) 4.5.dp.toPx() else 2.2.dp.toPx())
                        drawLine(
                            color = if (isCardinal) {
                                AccentTeal.copy(alpha = 0.45f)
                            } else {
                                MonoPureWhite.copy(alpha = 0.14f)
                            },
                            start = Offset(center.x + innerTick * cosA, center.y + innerTick * sinA),
                            end = Offset(center.x + tickOuter * cosA, center.y + tickOuter * sinA),
                            strokeWidth = if (isCardinal) 1.3.dp.toPx() else 0.8.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    rotate(degrees = haloSpinDeg, pivot = center) {
                        drawCircle(
                            brush = Brush.sweepGradient(
                                0.0f to AccentTeal.copy(alpha = 0.48f),
                                0.35f to Color.Transparent,
                                0.72f to OpalViolet.copy(alpha = 0.42f),
                                1.0f to AccentTeal.copy(alpha = 0.48f),
                                center = center
                            ),
                            radius = outerRadius + 5.dp.toPx(),
                            center = center,
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }

                    drawCircle(
                        color = MonoBorderHairline.copy(alpha = 0.78f),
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
                            alpha = 0.18f + 0.06f * breathPhase
                        )
                        drawArc(
                            brush = MonoFocusScoreRingBrush,
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            style = Stroke(width = outerStroke, cap = StrokeCap.Round)
                        )

                        // Luminous orbiting beacon at the leading edge of the Focus Score arc
                        val tipAngleRad = Math.toRadians((sweep - 90f).toDouble())
                        val tipOffset = Offset(
                            x = center.x + outerRadius * kotlin.math.cos(tipAngleRad).toFloat(),
                            y = center.y + outerRadius * kotlin.math.sin(tipAngleRad).toFloat()
                        )
                        drawCircle(
                            color = OpalMint.copy(alpha = 0.36f + 0.18f * breathPhase),
                            radius = 7.dp.toPx(),
                            center = tipOffset
                        )
                        drawCircle(
                            color = MonoPureWhite,
                            radius = 3.2.dp.toPx(),
                            center = tipOffset
                        )
                    }

                    drawCircle(
                        color = MonoBorderHairline.copy(alpha = 0.45f),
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
                            alpha = 0.85f
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(198.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(OpalGlassCardElevated, MonoSurface, MonoPureBlack)
                            )
                        )
                        .border(
                            width = 0.9.dp,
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
                            size = 82.dp,
                            showPedestal = true
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = "$animatedScoreInt",
                            color = MonoPureWhite,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono,
                            lineHeight = 36.sp,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )

                        Text(
                            text = "FOCUS SCORE",
                            color = AccentTeal,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono,
                            letterSpacing = 1.0.sp
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = "${focusProgress.pointsEarnedToday}/${focusProgress.dailyGoalPoints} PTS",
                            color = MonoMuted,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = PrecisionMono,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Interactive Screen Time Today vs Time Reclaimed Bento Tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OpalGlassSurface(
                    shape = RoundedCornerShape(16.dp),
                    elevated = true,
                    modifier = Modifier
                        .weight(1f)
                        .opalSpringClickable(shape = RoundedCornerShape(16.dp)) {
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
                                color = MonoMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = EditorialSans
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stats.totalScreenTimeFormatted,
                            color = MonoOffWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${stats.pickupsToday} pickups • First ${stats.firstPickupTime}",
                            color = MonoMuted,
                            fontSize = 10.sp,
                            fontFamily = EditorialSans,
                            maxLines = 1
                        )
                    }
                }

                OpalGlassSurface(
                    shape = RoundedCornerShape(16.dp),
                    elevated = true,
                    modifier = Modifier
                        .weight(1f)
                        .opalSpringClickable(shape = RoundedCornerShape(16.dp)) {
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
                            fontSize = 18.sp,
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
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Primary Opal Action Pill OR Active Session Pill
            if (isSessionActive) {
                OpalSecondaryPillButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenFocusTab()
                    },
                    highlighted = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_active_session_pill")
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Active Focus Session",
                        tint = OpalMint,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${focusSession.mode.title} • ${focusSession.formattedRemaining}",
                        color = MonoPureWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PrecisionMono,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OpalPrimaryPillButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onOpenQuickStartSheet()
                        },
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_start_session_cta")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Start Focus Session",
                            tint = MonoPureBlack,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Start Session",
                            color = MonoPureBlack,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = EditorialSans
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(50.dp)
                            .opalSpringClickable(shape = RoundedCornerShape(24.dp)) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenFocusTab()
                            }
                            .background(OpalGlassCardElevated, RoundedCornerShape(24.dp))
                            .border(0.8.dp, OpalSpecularBorderBrush, RoundedCornerShape(24.dp))
                            .testTag("home_configure_timer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Configure focus timer",
                            tint = MonoPureWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

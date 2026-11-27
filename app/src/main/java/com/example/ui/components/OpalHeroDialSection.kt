package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
    modifier: Modifier = Modifier
) {
    var selectedMode by remember { mutableStateOf(HeroDialMode.FOCUS_SCORE) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("opal_hero_dial_section"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Refined Segmented Pill Switcher
        Surface(
            color = MonoSurface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(0.8.dp, MonoBorderHairline),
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
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isSelected) AccentTeal else Color.Transparent)
                            .clickable { selectedMode = mode }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = mode.label,
                            color = if (isSelected) MonoPureBlack else MonoSilver,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = EditorialSans
                        )
                    }
                }
            }
        }

        AnimatedContent(
            targetState = selectedMode,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
            label = "hero_dial_transition"
        ) { mode ->
            Surface(
                color = MonoSurface,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(
                    width = 0.9.dp,
                    color = if (focusSession.isRunning) AccentTeal.copy(alpha = 0.65f) else MonoBorderHairline
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                when (mode) {
                    HeroDialMode.FOCUS_SCORE -> {
                        MonochromeFocusDialContent(stats = stats, focusProgress = focusProgress)
                    }
                    HeroDialMode.DAILY_GOAL -> {
                        DualFocusBalanceContent(stats = stats, focusProgress = focusProgress)
                    }
                    HeroDialMode.QUICK_TIMER -> {
                        QuickSessionDialContent(
                            focusSession = focusSession,
                            focusProgress = focusProgress,
                            onStartQuickSession = onStartQuickSession
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonochromeFocusDialContent(
    stats: DailyScreenTimeStats,
    focusProgress: FocusProgressState
) {
    val animatedScore by animateFloatAsState(
        targetValue = stats.focusScore.toFloat(),
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "mono_score"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(196.dp)
        ) {
            Canvas(modifier = Modifier.size(196.dp)) {
                val strokeWidth = 10.dp.toPx()
                val radius = (196.dp.toPx() - strokeWidth) / 2

                drawCircle(
                    color = MonoBorderHairline,
                    radius = radius,
                    style = Stroke(width = strokeWidth)
                )

                val sweep = (animatedScore / 100f) * 360f
                drawArc(
                    brush = MonoFocusScoreRingBrush,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    style = Stroke(width = strokeWidth + 8.dp.toPx(), cap = StrokeCap.Round),
                    alpha = 0.12f
                )
                drawArc(
                    brush = MonoFocusScoreRingBrush,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }

            Box(
                modifier = Modifier
                    .size(148.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(MonoSurfaceElevated, MonoSurface, MonoPureBlack)
                        )
                    )
                    .border(0.8.dp, MonoBorderStrong, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "FOCUS SCORE",
                        color = MonoMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PrecisionMono,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = "${stats.focusScore}",
                        color = MonoPureWhite,
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono
                    )
                    Surface(
                        color = AccentTealSoft,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.6.dp, AccentTeal.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = focusProgress.focusPercentileLabel,
                            color = AccentTeal,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MonoSurfaceElevated)
                .border(0.7.dp, MonoBorderHairline, RoundedCornerShape(14.dp))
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
                        text = "Today's Screen Time",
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
                        tint = AccentTeal,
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
}

@Composable
private fun DualFocusBalanceContent(
    stats: DailyScreenTimeStats,
    focusProgress: FocusProgressState
) {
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
                        drawArc(
                            brush = MonoFocusScoreRingBrush,
                            startAngle = -90f,
                            sweepAngle = (stats.focusScore / 100f) * 360f,
                            useCenter = false,
                            style = Stroke(stroke, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${stats.focusScore}",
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

            val goalProgress = focusProgress.dailyGoalProgress
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(116.dp)
                ) {
                    Canvas(modifier = Modifier.size(116.dp)) {
                        val stroke = 8.dp.toPx()
                        val r = (116.dp.toPx() - stroke) / 2
                        drawCircle(MonoBorderHairline, radius = r, style = Stroke(stroke))
                        drawArc(
                            brush = MonoSweepRingBrush,
                            startAngle = -90f,
                            sweepAngle = goalProgress * 360f,
                            useCenter = false,
                            style = Stroke(stroke, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${focusProgress.pointsEarnedToday}",
                            color = AccentTeal,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono
                        )
                        Text(
                            text = "PTS",
                            color = MonoSilver,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Daily Target",
                    color = MonoSilver,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = EditorialSans
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MonoSurfaceElevated)
                .border(0.6.dp, MonoBorderHairline, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Tier: ${focusProgress.currentTier.tierName}",
                color = MonoSilver,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = EditorialSans
            )
            Text(
                text = "${focusProgress.careerPoints} TOTAL PTS",
                color = AccentTeal,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                fontFamily = PrecisionMono
            )
        }
    }
}

@Composable
private fun QuickSessionDialContent(
    focusSession: FocusSession,
    focusProgress: FocusProgressState,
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
            size = 186
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (!focusSession.isRunning) {
            Surface(
                color = AccentTeal,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onStartQuickSession() }
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 13.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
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
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MonoSurfaceElevated)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Text(
                    text = "INTENSITY: ${focusProgress.currentIntensity.displayName.uppercase()}",
                    color = MonoOffWhite,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = PrecisionMono
                )
                Text(
                    text = if (focusSession.isDeepFocus) "STRICT LOCK" else "BALANCED",
                    color = AccentTeal,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PrecisionMono
                )
            }
        }
    }
}

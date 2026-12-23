package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BreathPattern
import com.example.model.BreathPhase
import com.example.model.GuidedBreathState
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoBorderHairline
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.OpalActiveBorderBrush
import com.example.ui.theme.OpalMint
import com.example.ui.theme.OpalSpecularBorderBrush
import com.example.ui.theme.OpalViolet
import com.example.ui.theme.PrecisionMono

@Composable
fun GuidedBreathOrbStage(
    breathState: GuidedBreathState,
    onSelectPattern: (BreathPattern) -> Unit,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier,
    orbSize: Dp = 148.dp,
    isPowerSaveMode: Boolean = false
) {
    val haptics = LocalHapticFeedback.current
    var previousPhase by remember { mutableStateOf(breathState.phase) }

    LaunchedEffect(breathState.phase, breathState.isRunning) {
        if (breathState.isRunning && breathState.phase != previousPhase) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        previousPhase = breathState.phase
    }

    val targetOrbScale = when {
        !breathState.isRunning -> 0.52f
        breathState.phase == BreathPhase.INHALE -> 0.48f + 0.44f * breathState.phaseProgress
        breathState.phase == BreathPhase.HOLD -> 0.92f
        breathState.phase == BreathPhase.EXHALE -> 0.92f - 0.44f * breathState.phaseProgress
        breathState.phase == BreathPhase.REST -> 0.48f
        else -> 0.52f
    }

    val animatedOrbScale by animateFloatAsState(
        targetValue = targetOrbScale,
        animationSpec = tween(durationMillis = if (isPowerSaveMode) 220 else 90, easing = FastOutSlowInEasing),
        label = "breath_orb_scale"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("guided_breath_stage"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Pattern pills
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BreathPattern.values().forEach { pattern ->
                val isSelected = breathState.pattern == pattern
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .opalSpringClickable(shape = RoundedCornerShape(14.dp)) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectPattern(pattern)
                        }
                        .background(
                            color = if (isSelected) AccentTealSoft else MonoSurfaceElevated,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .border(
                            width = if (isSelected) 0.95.dp else 0.7.dp,
                            brush = if (isSelected) OpalActiveBorderBrush else OpalSpecularBorderBrush,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                        .testTag("breath_pattern_${pattern.name.lowercase()}")
                ) {
                    Text(
                        text = pattern.title,
                        color = if (isSelected) AccentTeal else MonoSilver,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        fontFamily = EditorialSans
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Pulsing Breath Orb
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(orbSize)
                .opalSpringClickable(shape = CircleShape) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onTogglePlay()
                }
                .testTag("breath_orb_toggle")
        ) {
            Canvas(modifier = Modifier.size(orbSize)) {
                val maxR = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)
                val activeRadius = maxR * animatedOrbScale

                // Outer guide track
                drawCircle(
                    color = MonoBorderHairline.copy(alpha = 0.65f),
                    radius = maxR - 4.dp.toPx(),
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )

                // Phase progress arc
                if (breathState.isRunning) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(AccentTeal, OpalMint, OpalViolet, AccentTeal)
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f * breathState.phaseProgress,
                        useCenter = false,
                        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Soft atmospheric aura
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AccentTeal.copy(alpha = if (breathState.isRunning) 0.42f else 0.22f),
                            OpalViolet.copy(alpha = if (breathState.isRunning) 0.26f else 0.12f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = (activeRadius * 1.35f).coerceAtLeast(1f)
                    ),
                    radius = (activeRadius * 1.35f).coerceAtLeast(1f),
                    center = center
                )

                // Core translucent glass sphere
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            OpalMint.copy(alpha = 0.34f),
                            AccentTeal.copy(alpha = 0.24f),
                            MonoSurfaceElevated.copy(alpha = 0.85f)
                        ),
                        center = center,
                        radius = activeRadius.coerceAtLeast(1f)
                    ),
                    radius = activeRadius.coerceAtLeast(1f),
                    center = center
                )
                drawCircle(
                    brush = if (breathState.isRunning) OpalActiveBorderBrush else OpalSpecularBorderBrush,
                    radius = activeRadius.coerceAtLeast(1f),
                    center = center,
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (breathState.isRunning) {
                    Text(
                        text = "${breathState.phaseRemainingSeconds}s",
                        color = MonoPureWhite,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                    Text(
                        text = breathState.phase.label.uppercase(),
                        color = AccentTeal,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PrecisionMono
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Air,
                        contentDescription = "Start Guided Breath",
                        tint = AccentTeal,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Breathe",
                        color = MonoPureWhite,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = EditorialSans
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (breathState.isRunning) breathState.phase.guidance else breathState.pattern.cadenceLabel,
                    color = MonoSilver,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = EditorialSans
                )
                if (breathState.completedCycles > 0) {
                    Text(
                        text = "${breathState.completedCycles} cycle${if (breathState.completedCycles == 1) "" else "s"} completed",
                        color = AccentTeal,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = PrecisionMono
                    )
                }
            }

            Surface(
                color = if (breathState.isRunning) MonoSurfaceElevated else MonoPureWhite,
                shape = RoundedCornerShape(14.dp),
                border = if (breathState.isRunning) BorderStroke(0.85.dp, OpalActiveBorderBrush) else null,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .opalSpringClickable(shape = RoundedCornerShape(14.dp)) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onTogglePlay()
                    }
                    .testTag("breath_action_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = if (breathState.isRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = if (breathState.isRunning) "Stop Breath" else "Start Breath",
                        tint = if (breathState.isRunning) AccentTeal else MonoPureBlack,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (breathState.isRunning) "Stop" else "Reset",
                        color = if (breathState.isRunning) MonoPureWhite else MonoPureBlack,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = EditorialSans
                    )
                }
            }
        }
    }
}

@Composable
fun GuidedBreathCard(
    breathState: GuidedBreathState,
    onSelectPattern: (BreathPattern) -> Unit,
    onTogglePlay: () -> Unit,
    isPowerSaveMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    OpalGlassSurface(
        shape = RoundedCornerShape(20.dp),
        highlighted = breathState.isRunning,
        modifier = modifier
            .fillMaxWidth()
            .testTag("guided_breath_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pre-Focus Breath Reset",
                        color = MonoPureWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = EditorialSans,
                        maxLines = 2
                    )
                    Text(
                        text = "Steady your nervous system before locking in",
                        color = MonoMuted,
                        fontSize = 11.sp,
                        fontFamily = EditorialSans,
                        maxLines = 2
                    )
                }

                Surface(
                    color = AccentTealSoft,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.6.dp, AccentTeal.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = breathState.pattern.subtitle,
                        color = AccentTeal,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = EditorialSans,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            GuidedBreathOrbStage(
                breathState = breathState,
                onSelectPattern = onSelectPattern,
                onTogglePlay = onTogglePlay,
                orbSize = 144.dp,
                isPowerSaveMode = isPowerSaveMode
            )
        }
    }
}

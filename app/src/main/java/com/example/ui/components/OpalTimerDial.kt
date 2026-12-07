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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FocusSession
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberSoft
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoBorderHairline
import com.example.ui.theme.MonoBorderStrong
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoPausedRingBrush
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurface
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.MonoSweepRingBrush
import com.example.ui.theme.OpalActiveBorderBrush
import com.example.ui.theme.OpalGlassCardElevated
import com.example.ui.theme.OpalMint
import com.example.ui.theme.OpalPrismLinearBrush
import com.example.ui.theme.OpalSapphire
import com.example.ui.theme.OpalSpecularBorderBrush
import com.example.ui.theme.OpalViolet
import com.example.ui.theme.PrecisionMono
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun OpalTimerDial(
    session: FocusSession,
    modifier: Modifier = Modifier,
    size: Int = 220,
    previewMinutes: Int = session.durationMinutes,
    isPowerSaveMode: Boolean = false
) {
    val progress = session.progress
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "timer_progress"
    )

    val breathState: State<Float>?
    val orbitalSpinState: State<Float>?
    if (!isPowerSaveMode) {
        val infiniteTransition = rememberInfiniteTransition(label = "timer_dial_aura")
        breathState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dial_breath"
        )
        orbitalSpinState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 18000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "dial_orbital_spin"
        )
    } else {
        breathState = null
        orbitalSpinState = null
    }

    val tickUnitVectors = remember {
        List(60) { i ->
            val angleRad = Math.toRadians((i * 6f - 90f).toDouble())
            Pair(cos(angleRad).toFloat(), sin(angleRad).toFloat())
        }
    }

    val currentBrush = when {
        session.isPaused -> MonoPausedRingBrush
        session.isRunning -> MonoSweepRingBrush
        else -> Brush.sweepGradient(
            0.0f to AccentTeal.copy(alpha = 0.85f),
            0.35f to OpalSapphire.copy(alpha = 0.85f),
            0.7f to OpalViolet.copy(alpha = 0.85f),
            1.0f to AccentTeal.copy(alpha = 0.85f)
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size.dp)
            .testTag("timer_dial")
    ) {
        Canvas(modifier = Modifier.size(size.dp)) {
            val breathPhase = breathState?.value ?: 0.45f
            val orbitalDeg = if (!isPowerSaveMode && session.isRunning && !session.isPaused) {
                orbitalSpinState?.value ?: 0f
            } else {
                0f
            }
            val strokeWidth = 10.dp.toPx()
            val glowWidth = 26.dp.toPx()
            val dialSizePx = size.dp.toPx()
            val canvasRadius = (dialSizePx - strokeWidth) / 2
            val centerOffset = Offset(dialSizePx / 2, dialSizePx / 2)

            // Breathing Opal halo behind dial
            val haloAlpha = when {
                session.isPaused -> 0.10f + 0.04f * breathPhase
                session.isRunning -> 0.22f + 0.12f * breathPhase
                else -> 0.10f + 0.05f * breathPhase
            }
            val haloTint = if (session.isPaused) AccentAmber else AccentTeal
            val secondaryHaloTint = if (session.isPaused) AccentAmber else OpalViolet
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        haloTint.copy(alpha = haloAlpha),
                        secondaryHaloTint.copy(alpha = haloAlpha * 0.55f),
                        Color.Transparent
                    ),
                    center = centerOffset,
                    radius = dialSizePx * (0.56f + 0.06f * breathPhase)
                ),
                radius = dialSizePx * (0.56f + 0.06f * breathPhase),
                center = centerOffset
            )

            // Slow orbital spectral aura ring when running
            if (session.isRunning && !session.isPaused) {
                rotate(degrees = orbitalDeg, pivot = centerOffset) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            0.0f to AccentTeal.copy(alpha = 0.42f),
                            0.45f to Color.Transparent,
                            0.75f to OpalViolet.copy(alpha = 0.42f),
                            1.0f to AccentTeal.copy(alpha = 0.42f),
                            center = centerOffset
                        ),
                        radius = canvasRadius + 6.dp.toPx(),
                        center = centerOffset,
                        style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            val tickRadiusOuter = dialSizePx / 2 - 2.dp.toPx()
            val minorInner = tickRadiusOuter - 3.dp.toPx()
            val majorInner = tickRadiusOuter - 6.dp.toPx()
            val majorStroke = 1.5.dp.toPx()
            val minorStroke = 0.9.dp.toPx()
            val majorColor = when {
                session.isPaused -> AccentAmber.copy(alpha = 0.6f)
                session.isRunning -> AccentTeal.copy(alpha = 0.7f)
                else -> MonoBorderStrong
            }
            val minorColor = MonoBorderHairline.copy(alpha = 0.75f)

            for (i in 0 until 60) {
                val (dx, dy) = tickUnitVectors[i]
                val isMajor = i % 5 == 0
                val tickRadiusInner = if (isMajor) majorInner else minorInner

                drawLine(
                    color = if (isMajor) majorColor else minorColor,
                    start = Offset(centerOffset.x + tickRadiusInner * dx, centerOffset.y + tickRadiusInner * dy),
                    end = Offset(centerOffset.x + tickRadiusOuter * dx, centerOffset.y + tickRadiusOuter * dy),
                    strokeWidth = if (isMajor) majorStroke else minorStroke,
                    cap = StrokeCap.Round
                )
            }

            drawCircle(
                color = MonoBorderHairline.copy(alpha = 0.85f),
                radius = canvasRadius,
                style = Stroke(width = strokeWidth)
            )

            val sweepAngle = (1f - animatedProgress) * 360f

            if (sweepAngle > 0.5f) {
                if (session.isRunning) {
                    drawArc(
                        brush = currentBrush,
                        startAngle = -90f,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        style = Stroke(width = glowWidth, cap = StrokeCap.Round),
                        alpha = 0.20f + 0.08f * breathPhase
                    )
                }

                drawArc(
                    brush = currentBrush,
                    startAngle = -90f,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                val headAngleRad = Math.toRadians((-90f + sweepAngle).toDouble())
                val headCenter = Offset(
                    x = centerOffset.x + (canvasRadius * cos(headAngleRad)).toFloat(),
                    y = centerOffset.y + (canvasRadius * sin(headAngleRad)).toFloat()
                )

                val tipColor = if (session.isPaused) AccentAmber else OpalMint
                drawCircle(
                    color = tipColor.copy(alpha = 0.28f + 0.16f * breathPhase),
                    radius = (6.5f + 2.0f * breathPhase).dp.toPx(),
                    center = headCenter
                )
                drawCircle(
                    color = MonoPureWhite,
                    radius = 3.5.dp.toPx(),
                    center = headCenter
                )
            }
        }

        // Frosted inner crystal lens core
        Box(
            modifier = Modifier
                .size((size * 0.72f).dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            OpalGlassCardElevated,
                            MonoSurface,
                            MonoPureBlack
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = if (session.isRunning && !session.isPaused) {
                        OpalActiveBorderBrush
                    } else {
                        OpalSpecularBorderBrush
                    },
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                if (session.isRunning && !session.isPaused) {
                    Surface(
                        color = AccentTeal.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(0.85.dp, OpalActiveBorderBrush)
                    ) {
                        Text(
                            text = "ACTIVE",
                            color = AccentTeal,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                } else {
                    Surface(
                        color = if (session.isPaused) AccentAmberSoft else MonoSurfaceElevated,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(
                            0.8.dp,
                            if (session.isPaused) AccentAmber.copy(alpha = 0.6f) else MonoBorderStrong
                        )
                    ) {
                        Text(
                            text = if (session.isPaused) "PAUSED" else "READY",
                            color = if (session.isPaused) AccentAmber else MonoSilver,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = if (session.isRunning) {
                        session.formattedRemaining
                    } else {
                        String.format(Locale.getDefault(), "%02d:00", previewMinutes)
                    },
                    color = MonoPureWhite,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = PrecisionMono,
                    letterSpacing = 1.sp
                )

                Text(
                    text = session.mode.title,
                    color = MonoMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = EditorialSans
                )
            }
        }
    }
}

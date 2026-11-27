package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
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
import com.example.ui.theme.PrecisionMono
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun OpalTimerDial(
    session: FocusSession,
    modifier: Modifier = Modifier,
    size: Int = 220,
    previewMinutes: Int = session.durationMinutes
) {
    val progress = session.progress
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "timer_progress"
    )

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
            0.0f to AccentTeal.copy(alpha = 0.8f),
            0.5f to MonoPureWhite.copy(alpha = 0.85f),
            1.0f to AccentTeal.copy(alpha = 0.8f)
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size.dp)
            .testTag("timer_dial")
    ) {
        Canvas(modifier = Modifier.size(size.dp)) {
            val strokeWidth = 10.dp.toPx()
            val glowWidth = 24.dp.toPx()
            val canvasRadius = (size.dp.toPx() - strokeWidth) / 2
            val centerOffset = Offset(size.dp.toPx() / 2, size.dp.toPx() / 2)

            val tickRadiusOuter = size.dp.toPx() / 2 - 2.dp.toPx()
            val minorInner = tickRadiusOuter - 3.dp.toPx()
            val majorInner = tickRadiusOuter - 6.dp.toPx()
            val majorStroke = 1.5.dp.toPx()
            val minorStroke = 0.9.dp.toPx()
            val majorColor = if (session.isRunning) AccentTeal.copy(alpha = 0.65f) else MonoBorderStrong
            val minorColor = MonoBorderHairline.copy(alpha = 0.8f)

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
                color = MonoBorderHairline,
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
                        alpha = 0.16f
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

                val tipColor = if (session.isPaused) AccentAmber else AccentTeal
                drawCircle(
                    color = tipColor.copy(alpha = 0.35f),
                    radius = 7.dp.toPx(),
                    center = headCenter
                )
                drawCircle(
                    color = tipColor,
                    radius = 3.5.dp.toPx(),
                    center = headCenter
                )
            }
        }

        Box(
            modifier = Modifier
                .size((size * 0.72f).dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            MonoSurfaceElevated,
                            MonoSurface,
                            MonoPureBlack
                        )
                    )
                )
                .border(
                    width = 0.9.dp,
                    brush = Brush.radialGradient(
                        listOf(
                            if (session.isRunning && !session.isPaused) AccentTeal.copy(alpha = 0.38f)
                            else MonoPureWhite.copy(alpha = 0.2f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                Surface(
                    color = when {
                        session.isPaused -> AccentAmberSoft
                        session.isRunning -> AccentTeal
                        else -> MonoSurfaceElevated
                    },
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(
                        0.8.dp,
                        when {
                            session.isPaused -> AccentAmber.copy(alpha = 0.6f)
                            session.isRunning -> AccentTeal
                            else -> MonoBorderStrong
                        }
                    )
                ) {
                    Text(
                        text = when {
                            session.isPaused -> "PAUSED"
                            session.isRunning -> "ACTIVE"
                            else -> "READY"
                        },
                        color = when {
                            session.isPaused -> AccentAmber
                            session.isRunning -> MonoPureBlack
                            else -> MonoSilver
                        },
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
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

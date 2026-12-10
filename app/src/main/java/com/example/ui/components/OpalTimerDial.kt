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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Context
import android.text.format.DateFormat
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import com.example.model.FocusSession
import com.example.model.SessionMode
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
import com.example.ui.theme.MonoVoid
import com.example.ui.theme.OpalActiveBorderBrush
import com.example.ui.theme.OpalGlassCardElevated
import com.example.ui.theme.OpalMint
import com.example.ui.theme.OpalPrismLinearBrush
import com.example.ui.theme.OpalSapphire
import com.example.ui.theme.OpalSpecularBorderBrush
import com.example.ui.theme.OpalViolet
import com.example.ui.theme.PrecisionMono
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

internal fun formatEndTimeClock(targetMillis: Long, context: Context): String {
    return try {
        DateFormat.getTimeFormat(context).format(Date(targetMillis))
    } catch (_: Throwable) {
        java.text.SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(targetMillis))
    }
}

@Composable
fun OpalTimerDial(
    session: FocusSession,
    modifier: Modifier = Modifier,
    size: Int = 220,
    previewMinutes: Int = session.durationMinutes,
    previewMode: SessionMode = session.mode,
    minMinutes: Int = 5,
    maxMinutes: Int = 120,
    onMinutesChanged: ((Int) -> Unit)? = null,
    showEndTimeReadout: Boolean = true,
    isPowerSaveMode: Boolean = false
) {
    val isInteractive = !session.isRunning && !session.isPaused && onMinutesChanged != null
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val currentMinutesCallback by rememberUpdatedState(onMinutesChanged)
    val currentPreviewMinutes by rememberUpdatedState(previewMinutes)

    var idleClockMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(session.isRunning, session.isPaused, previewMinutes) {
        idleClockMillis = System.currentTimeMillis()
        if (!session.isRunning && !session.isPaused) {
            while (true) {
                delay(15_000L)
                idleClockMillis = System.currentTimeMillis()
            }
        }
    }

    val projectedEndTimeMillis = when {
        session.isRunning && !session.isPaused && session.stintEndTimeMillis > 0L -> session.stintEndTimeMillis
        session.isRunning || session.isPaused -> System.currentTimeMillis() + session.remainingSeconds.coerceAtLeast(0) * 1000L
        else -> idleClockMillis + previewMinutes.coerceAtLeast(1) * 60_000L
    }
    val projectedEndTimeText = remember(projectedEndTimeMillis / 60_000L, session.remainingSeconds, previewMinutes) {
        formatEndTimeClock(projectedEndTimeMillis, context)
    }
    val displayedModeTitle = if (session.isRunning || session.isPaused) session.mode.title else previewMode.title

    val idleTargetProgress = remember(previewMinutes, minMinutes, maxMinutes) {
        val span = (maxMinutes - minMinutes).coerceAtLeast(1).toFloat()
        ((previewMinutes - minMinutes).toFloat() / span).coerceIn(0.03f, 1f)
    }
    val progress = if (session.isRunning || session.isPaused) session.progress else (1f - idleTargetProgress)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = if (isInteractive) 110 else 320, easing = FastOutSlowInEasing),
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
            .pointerInput(isInteractive, minMinutes, maxMinutes) {
                if (!isInteractive) return@pointerInput
                val centerX = this.size.width / 2f
                val centerY = this.size.height / 2f
                val outerR = minOf(centerX, centerY)

                fun pointToMinutes(pos: Offset): Int {
                    val dx = pos.x - centerX
                    val dy = pos.y - centerY
                    val clockwiseDeg = ((atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat() + 450f) % 360f
                    val span = (maxMinutes - minMinutes).coerceAtLeast(5)
                    val raw = minMinutes + (clockwiseDeg / 360f) * span
                    val stepped = ((raw / 5f).roundToInt() * 5).coerceIn(minMinutes, maxMinutes)
                    return stepped
                }

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val dist = hypot(down.position.x - centerX, down.position.y - centerY)
                    if (dist < outerR * 0.34f || dist > outerR * 1.25f) {
                        return@awaitEachGesture
                    }
                    var lastSent = currentPreviewMinutes
                    val initialSnap = pointToMinutes(down.position)
                    if (initialSnap != lastSent) {
                        lastSent = initialSnap
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        currentMinutesCallback?.invoke(initialSnap)
                    }
                    drag(down.id) { change ->
                        change.consume()
                        val nextSnap = pointToMinutes(change.position)
                        if (nextSnap != lastSent) {
                            lastSent = nextSnap
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentMinutesCallback?.invoke(nextSnap)
                        }
                    }
                }
            }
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
                    color = tipColor.copy(alpha = if (isInteractive) 0.42f else (0.28f + 0.16f * breathPhase)),
                    radius = (if (isInteractive) 10.5f else (6.5f + 2.0f * breathPhase)).dp.toPx(),
                    center = headCenter
                )
                drawCircle(
                    color = MonoPureWhite,
                    radius = (if (isInteractive) 5.5f else 3.5f).dp.toPx(),
                    center = headCenter
                )
                if (isInteractive) {
                    drawCircle(
                        color = AccentTeal,
                        radius = 5.5.dp.toPx(),
                        center = headCenter,
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }
            }
        }

        // Pitch-black OLED crystal lens core with razor-thin pearl rim
        Box(
            modifier = Modifier
                .size((size * 0.72f).dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            MonoVoid.copy(alpha = 0.94f),
                            MonoPureBlack
                        )
                    )
                )
                .border(
                    width = if (session.isRunning && !session.isPaused) 0.85.dp else 0.55.dp,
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

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = if (session.isRunning) {
                        session.formattedRemaining
                    } else {
                        String.format(Locale.getDefault(), "%02d:00", previewMinutes)
                    },
                    color = MonoPureWhite,
                    fontSize = 31.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = PrecisionMono,
                    letterSpacing = 1.sp,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )

                Text(
                    text = displayedModeTitle,
                    color = if (session.isRunning && !session.isPaused) AccentTeal else MonoSilver,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = EditorialSans,
                    modifier = Modifier.testTag("timer_dial_mode_label")
                )

                if (showEndTimeReadout) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (session.isPaused) "Resumes +$projectedEndTimeText" else "Ends $projectedEndTimeText",
                        color = MonoMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = PrecisionMono,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        modifier = Modifier.testTag("timer_dial_end_time")
                    )
                }
            }
        }
    }
}

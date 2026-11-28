package com.example.wear.ui.components

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.Text
import com.example.wear.ui.theme.WatchBrandDisplay
import com.example.wear.ui.theme.WatchIceBlue
import com.example.wear.ui.theme.WatchPureWhite
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun WatchBreathingBrandLockup(
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "watch_breathing_logo")
    val breathPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "watch_breath"
    )
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "watch_wave"
    )

    val shieldScale = 0.88f + (0.24f * breathPhase)
    val shieldOpacity = (if (isActive) 0.62f else 0.52f) + (0.48f * breathPhase)
    val brandText = buildAnnotatedString {
        withStyle(SpanStyle(color = WatchPureWhite, fontWeight = FontWeight.ExtraBold)) {
            append("Flow")
        }
        withStyle(SpanStyle(color = WatchIceBlue.copy(alpha = 0.78f + 0.22f * breathPhase), fontWeight = FontWeight.Medium)) {
            append("state")
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "Flowstate"
        }
    ) {
        Canvas(
            modifier = Modifier
                .size(16.dp)
                .graphicsLayer {
                    scaleX = shieldScale
                    scaleY = shieldScale
                    alpha = shieldOpacity.coerceIn(0f, 1f)
                }
        ) {
            val w = size.width
            val h = size.height
            val centerPt = Offset(w / 2f, h / 2f)
            val haloRadius = (w * (0.48f + 0.14f * breathPhase)).coerceAtLeast(1f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        WatchIceBlue.copy(alpha = 0.40f * breathPhase + 0.12f),
                        Color.Transparent
                    ),
                    center = centerPt,
                    radius = haloRadius
                ),
                radius = haloRadius,
                center = centerPt
            )

            val shieldPath = Path().apply {
                moveTo(w * 0.50f, h * 0.12f)
                cubicTo(w * 0.70f, h * 0.13f, w * 0.83f, h * 0.19f, w * 0.84f, h * 0.26f)
                lineTo(w * 0.84f, h * 0.50f)
                cubicTo(w * 0.84f, h * 0.71f, w * 0.67f, h * 0.84f, w * 0.50f, h * 0.90f)
                cubicTo(w * 0.33f, h * 0.84f, w * 0.16f, h * 0.71f, w * 0.16f, h * 0.50f)
                lineTo(w * 0.16f, h * 0.26f)
                cubicTo(w * 0.17f, h * 0.19f, w * 0.30f, h * 0.13f, w * 0.50f, h * 0.12f)
                close()
            }

            drawPath(
                path = shieldPath,
                color = WatchIceBlue.copy(alpha = 0.15f + 0.20f * breathPhase)
            )
            drawPath(
                path = shieldPath,
                color = WatchIceBlue,
                style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            val waveAmplitude = h * (0.07f + 0.04f * breathPhase)
            val waveStartX = w * 0.28f
            val waveEndX = w * 0.72f
            val waveCenterY = h * 0.50f
            val steps = 14
            val wavePath = Path().apply {
                for (i in 0..steps) {
                    val t = i.toFloat() / steps.toFloat()
                    val x = waveStartX + (waveEndX - waveStartX) * t
                    val angle = (t * 2.0 * PI) + wavePhase
                    val y = waveCenterY + (sin(angle).toFloat() * waveAmplitude)
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
            }
            drawPath(
                path = wavePath,
                color = WatchPureWhite,
                style = Stroke(width = 1.25.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        Text(
            text = brandText,
            style = TextStyle(
                fontFamily = WatchBrandDisplay,
                fontSize = 13.sp,
                letterSpacing = 0.3.sp
            ),
            maxLines = 1
        )
    }
}

package com.example.ui.components

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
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
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.BrandDisplay
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.OpalViolet
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun FlowstateBreathingBrandLogo(
    isSessionActive: Boolean,
    isPowerSaveMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val breathState: State<Float>?
    val waveState: State<Float>?
    if (!isPowerSaveMode) {
        val transition = rememberInfiniteTransition(label = "flowstate_breathing_logo")
        breathState = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "breath_phase"
        )
        waveState = transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase"
        )
    } else {
        breathState = null
        waveState = null
    }

    val brandText = buildAnnotatedString {
        withStyle(
            SpanStyle(
                color = MonoPureWhite,
                fontWeight = FontWeight.ExtraBold
            )
        ) {
            append("Flow")
        }
        withStyle(
            SpanStyle(
                color = AccentTeal,
                fontWeight = FontWeight.Medium
            )
        ) {
            append("state")
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .semantics(mergeDescendants = true) {
                contentDescription = "Flowstate"
            }
            .drawBehind {
                val breathPhase = breathState?.value ?: 0.45f
                val auraAlpha = (if (isSessionActive) 0.24f else 0.14f) + (0.18f * breathPhase)
                val auraRadius = (size.maxDimension * (0.55f + 0.16f * breathPhase)).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AccentTeal.copy(alpha = auraAlpha * 0.55f),
                            OpalViolet.copy(alpha = auraAlpha * 0.22f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = auraRadius
                    ),
                    radius = auraRadius,
                    center = center
                )
            }
            .graphicsLayer {
                val breathPhase = breathState?.value ?: 0.45f
                val s = 0.99f + (0.018f * breathPhase)
                scaleX = s
                scaleY = s
            }
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer {
                        val breathPhase = breathState?.value ?: 0.45f
                        val shieldScale = 0.90f + (0.18f * breathPhase)
                        scaleX = shieldScale
                        scaleY = shieldScale
                        alpha = 0.68f + (0.32f * breathPhase)
                    }
            ) {
                val breathPhase = breathState?.value ?: 0.45f
                val wavePhase = waveState?.value ?: 0f
                val w = size.width
                val h = size.height
                val centerPt = Offset(w / 2f, h / 2f)

                val haloRadius = (w * (0.48f + 0.12f * breathPhase)).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AccentTeal.copy(alpha = 0.34f * breathPhase + 0.12f),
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
                    cubicTo(
                        w * 0.70f, h * 0.13f,
                        w * 0.83f, h * 0.19f,
                        w * 0.84f, h * 0.26f
                    )
                    lineTo(w * 0.84f, h * 0.50f)
                    cubicTo(
                        w * 0.84f, h * 0.71f,
                        w * 0.67f, h * 0.84f,
                        w * 0.50f, h * 0.90f
                    )
                    cubicTo(
                        w * 0.33f, h * 0.84f,
                        w * 0.16f, h * 0.71f,
                        w * 0.16f, h * 0.50f
                    )
                    lineTo(w * 0.16f, h * 0.26f)
                    cubicTo(
                        w * 0.17f, h * 0.19f,
                        w * 0.30f, h * 0.13f,
                        w * 0.50f, h * 0.12f
                    )
                    close()
                }

                drawPath(
                    path = shieldPath,
                    color = AccentTeal.copy(alpha = 0.10f + (0.18f * breathPhase))
                )

                drawPath(
                    path = shieldPath,
                    color = AccentTeal,
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                val waveAmplitude = h * (0.068f + 0.040f * breathPhase)
                val waveStartX = w * 0.27f
                val waveEndX = w * 0.73f
                val waveCenterY = h * 0.50f
                val steps = 16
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
                    color = MonoPureWhite,
                    style = Stroke(
                        width = 1.55.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            Text(
                text = brandText,
                style = TextStyle(
                    fontFamily = BrandDisplay,
                    fontSize = 21.sp,
                    letterSpacing = 0.35.sp,
                    shadow = Shadow(
                        color = AccentTeal.copy(alpha = if (isSessionActive) 0.36f else 0.22f),
                        offset = Offset.Zero,
                        blurRadius = 12f
                    )
                ),
                maxLines = 1
            )
        }
    }
}

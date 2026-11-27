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
import androidx.compose.runtime.getValue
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
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun FlowstateBreathingBrandLogo(
    isSessionActive: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "flowstate_breathing_logo")

    // Calm, clearly perceptible inhale / exhale cadence (~2.8s inhale, ~2.8s exhale)
    val breathPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_phase"
    )

    // Continuous calm wave drift inside the wave-shield mark
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    // Rhythmic scale and opacity animation for the Ice Sky Blue wave-shield emblem
    val shieldScale = 0.86f + (0.30f * breathPhase)
    val shieldOpacity = 0.48f + (0.52f * breathPhase)

    // Coordinated subtle breathing response on the wordmark lockup
    val lockupScale = 0.985f + (0.025f * breathPhase)
    val auraAlpha = (if (isSessionActive) 0.28f else 0.16f) +
        ((if (isSessionActive) 0.36f else 0.28f) * breathPhase)
    val trackingSp = (0.25f + (0.55f * breathPhase)).sp
    val wordmarkGlowAlpha = (if (isSessionActive) 0.30f else 0.18f) + (0.38f * breathPhase)
    val stateAlpha = 0.72f + (0.28f * breathPhase)
    val flowAlpha = 0.88f + (0.12f * breathPhase)

    val brandText = buildAnnotatedString {
        withStyle(
            SpanStyle(
                color = MonoPureWhite.copy(alpha = flowAlpha),
                fontWeight = FontWeight.ExtraBold
            )
        ) {
            append("Flow")
        }
        withStyle(
            SpanStyle(
                color = AccentTeal.copy(alpha = stateAlpha),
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
                // Soft ambient Ice Sky Blue mist behind the entire lockup
                val auraRadius = (size.maxDimension * (0.55f + 0.20f * breathPhase)).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AccentTeal.copy(alpha = auraAlpha * 0.58f),
                            AccentTeal.copy(alpha = auraAlpha * 0.16f),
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
                scaleX = lockupScale
                scaleY = lockupScale
            }
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Rhythmic Breathing Ice Sky Blue Wave-Shield Element
            Canvas(
                modifier = Modifier
                    .size(26.dp)
                    .graphicsLayer {
                        scaleX = shieldScale
                        scaleY = shieldScale
                        alpha = shieldOpacity
                    }
            ) {
                val w = size.width
                val h = size.height
                val centerPt = Offset(w / 2f, h / 2f)

                // Concentric Ice Sky Blue breathing aura + subtle outer ring
                val haloRadius = (w * (0.48f + 0.14f * breathPhase)).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AccentTeal.copy(alpha = 0.42f * breathPhase + 0.14f),
                            Color.Transparent
                        ),
                        center = centerPt,
                        radius = haloRadius
                    ),
                    radius = haloRadius,
                    center = centerPt
                )
                drawCircle(
                    color = AccentTeal.copy(alpha = 0.14f + 0.28f * breathPhase),
                    radius = w * (0.42f + 0.06f * breathPhase),
                    center = centerPt,
                    style = Stroke(width = 0.9.dp.toPx())
                )

                // Minimal shield contour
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

                // Translucent Ice Sky Blue shield fill that breathes in opacity
                drawPath(
                    path = shieldPath,
                    color = AccentTeal.copy(alpha = 0.12f + (0.22f * breathPhase))
                )

                // Crisp Ice Sky Blue shield outline
                drawPath(
                    path = shieldPath,
                    color = AccentTeal,
                    style = Stroke(
                        width = (1.6.dp.toPx() + 0.4.dp.toPx() * breathPhase),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                // Flowing calm sine wave inside the shield
                val waveAmplitude = h * (0.068f + 0.045f * breathPhase)
                val waveStartX = w * 0.27f
                val waveEndX = w * 0.73f
                val waveCenterY = h * 0.50f
                val steps = 18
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
                        width = 1.65.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            // Breathing Split-Tone Syne Wordmark
            Text(
                text = brandText,
                style = TextStyle(
                    fontFamily = BrandDisplay,
                    fontSize = 23.sp,
                    letterSpacing = trackingSp,
                    shadow = Shadow(
                        color = AccentTeal.copy(alpha = wordmarkGlowAlpha),
                        offset = Offset.Zero,
                        blurRadius = 10f + (14f * breathPhase)
                    )
                ),
                maxLines = 1
            )
        }
    }
}

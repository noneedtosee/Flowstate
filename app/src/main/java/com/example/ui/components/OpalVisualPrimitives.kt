package com.example.ui.components

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.OpalActiveBorderBrush
import com.example.ui.theme.OpalGlassCard
import com.example.ui.theme.OpalGlassCardElevated
import com.example.ui.theme.OpalIvoryCtaBrush
import com.example.ui.theme.OpalMagentaPrism
import com.example.ui.theme.OpalMint
import com.example.ui.theme.OpalPrismLinearBrush
import com.example.ui.theme.OpalSapphire
import com.example.ui.theme.OpalSmokedSurfaceBrush
import com.example.ui.theme.OpalSpecularBorderBrush
import com.example.ui.theme.OpalViolet
import com.example.ui.theme.PrecisionMono
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

private data class CosmicStarSeed(
    val xFrac: Float,
    val yFrac: Float,
    val radiusDp: Float,
    val baseAlpha: Float,
    val phaseOffset: Float,
    val tintType: Int
)

private val OPAL_COSMIC_STARS: List<CosmicStarSeed> = List(54) { idx ->
    val xFrac = ((idx * 0.61803398875f) % 1f)
    val yFrac = (((idx * 0.38196601125f) + 0.07f * (idx % 5)) % 0.92f)
    val radiusDp = when (idx % 6) {
        0 -> 1.65f
        1, 2 -> 1.15f
        else -> 0.8f
    }
    val baseAlpha = when (idx % 4) {
        0 -> 0.58f
        1 -> 0.40f
        2 -> 0.28f
        else -> 0.18f
    }
    CosmicStarSeed(
        xFrac = xFrac,
        yFrac = yFrac,
        radiusDp = radiusDp,
        baseAlpha = baseAlpha,
        phaseOffset = (idx * 0.47f) % (2f * PI.toFloat()),
        tintType = idx % 5
    )
}

/**
 * Calm deep cosmic obsidian starfield + aurora wash drawn in Canvas draw-phase so it stays silky
 * at 60fps on Android 8+ and throttles cleanly in Power Save mode.
 */
@Composable
fun OpalAuroraBackdrop(
    isSessionActive: Boolean,
    isPowerSaveMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val driftState: State<Float>?
    val twinkleState: State<Float>?
    if (!isPowerSaveMode) {
        val transition = rememberInfiniteTransition(label = "opal_aurora_backdrop")
        driftState = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 8600, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "aurora_drift"
        )
        twinkleState = transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI.toFloat()),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "star_twinkle"
        )
    } else {
        driftState = null
        twinkleState = null
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(MonoPureBlack)
    ) {
        val drift = driftState?.value ?: 0.35f
        val twinkle = twinkleState?.value ?: 0.6f
        val w = size.width
        val h = size.height
        val cyanAlpha = if (isSessionActive) 0.14f + 0.04f * drift else 0.085f + 0.03f * drift
        val violetAlpha = if (isSessionActive) 0.12f + 0.04f * (1f - drift) else 0.075f + 0.03f * (1f - drift)
        val mintAlpha = if (isSessionActive) 0.075f + 0.03f * drift else 0.045f

        val topGlowCenter = Offset(
            x = w * (0.36f + 0.10f * drift),
            y = h * (0.14f + 0.03f * drift)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    AccentTeal.copy(alpha = cyanAlpha),
                    OpalSapphire.copy(alpha = cyanAlpha * 0.42f),
                    Color.Transparent
                ),
                center = topGlowCenter,
                radius = (w * 0.80f).coerceAtLeast(1f)
            ),
            radius = (w * 0.80f).coerceAtLeast(1f),
            center = topGlowCenter
        )

        val rightGlowCenter = Offset(
            x = w * (0.76f - 0.10f * drift),
            y = h * (0.28f + 0.05f * (1f - drift))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    OpalViolet.copy(alpha = violetAlpha),
                    OpalViolet.copy(alpha = violetAlpha * 0.34f),
                    Color.Transparent
                ),
                center = rightGlowCenter,
                radius = (w * 0.68f).coerceAtLeast(1f)
            ),
            radius = (w * 0.68f).coerceAtLeast(1f),
            center = rightGlowCenter
        )

        val bottomGlowCenter = Offset(
            x = w * (0.48f + 0.08f * drift),
            y = h * 0.88f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    OpalMint.copy(alpha = mintAlpha),
                    Color.Transparent
                ),
                center = bottomGlowCenter,
                radius = (w * 0.64f).coerceAtLeast(1f)
            ),
            radius = (w * 0.64f).coerceAtLeast(1f),
            center = bottomGlowCenter
        )

        // Subtle drifting cosmic starfield constellation
        OPAL_COSMIC_STARS.forEach { star ->
            val starCenter = Offset(w * star.xFrac, h * star.yFrac)
            val pulse = 0.68f + 0.32f * sin(twinkle + star.phaseOffset)
            val starAlpha = (star.baseAlpha * pulse).coerceIn(0.08f, 0.78f)
            val starColor = when (star.tintType) {
                0 -> AccentTeal.copy(alpha = starAlpha)
                1 -> OpalViolet.copy(alpha = starAlpha)
                else -> MonoPureWhite.copy(alpha = starAlpha)
            }
            val rPx = star.radiusDp.dp.toPx()
            drawCircle(
                color = starColor,
                radius = rPx,
                center = starCenter
            )
            if (star.radiusDp > 1.4f) {
                // Soft glint around brighter cosmic stars
                drawCircle(
                    color = starColor.copy(alpha = starAlpha * 0.28f),
                    radius = rPx * 2.6f,
                    center = starCenter
                )
            }
        }
    }
}

/**
 * Sleek smoked obsidian frosted glass container with subtle specular top edge and fine rim.
 */
@Composable
fun OpalGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    elevated: Boolean = false,
    highlighted: Boolean = false,
    borderColor: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val bgColor = if (elevated) OpalGlassCardElevated else OpalGlassCard
    val borderBrush = when {
        borderColor != null -> Brush.linearGradient(
            listOf(borderColor.copy(alpha = 0.65f), borderColor.copy(alpha = 0.28f))
        )
        highlighted -> OpalActiveBorderBrush
        else -> OpalSpecularBorderBrush
    }

    Surface(
        color = bgColor,
        shape = shape,
        border = BorderStroke(width = if (highlighted) 0.9.dp else 0.75.dp, brush = borderBrush),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.background(
                if (elevated) {
                    Brush.verticalGradient(
                        listOf(
                            MonoPureWhite.copy(alpha = 0.06f),
                            Color.Transparent
                        )
                    )
                } else {
                    OpalSmokedSurfaceBrush
                }
            ),
            content = content
        )
    }
}

@Composable
fun OpalSheetDragHandle(modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 40.dp, height = 4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            MonoPureWhite.copy(alpha = 0.18f),
                            AccentTeal.copy(alpha = 0.42f),
                            MonoPureWhite.copy(alpha = 0.18f)
                        )
                    )
                )
        )
    }
}

/**
 * Clean Opal Ivory primary pill button with tactile spring compression.
 */
@Composable
fun OpalPrimaryPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    usePrismAura: Boolean = false,
    shape: Shape = RoundedCornerShape(24.dp),
    content: @Composable RowScope.() -> Unit
) {
    val bgBrush = when {
        !enabled -> Brush.horizontalGradient(
            listOf(OpalGlassCardElevated, OpalGlassCardElevated)
        )
        usePrismAura -> OpalPrismLinearBrush
        else -> OpalIvoryCtaBrush
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 50.dp)
            .minimumInteractiveComponentSize()
            .opalSpringClickable(enabled = enabled, shape = shape, onClick = onClick)
            .background(bgBrush, shape)
            .then(
                if (!enabled) {
                    Modifier.border(0.75.dp, OpalSpecularBorderBrush, shape)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            content = content
        )
    }
}

/**
 * Secondary smoked glass pill button with thin specular border.
 */
@Composable
fun OpalSecondaryPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    highlighted: Boolean = false,
    shape: Shape = RoundedCornerShape(22.dp),
    content: @Composable RowScope.() -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 48.dp)
            .minimumInteractiveComponentSize()
            .opalSpringClickable(enabled = enabled, shape = shape, onClick = onClick)
            .background(OpalGlassCardElevated, shape)
            .border(
                width = 0.8.dp,
                brush = if (highlighted) OpalActiveBorderBrush else OpalSpecularBorderBrush,
                shape = shape
            )
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            content = content
        )
    }
}

@Composable
fun OpalSectionHeader(
    eyebrow: String,
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = eyebrow,
                color = MonoMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = EditorialSans
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                color = MonoPureWhite,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = EditorialSans
            )
        }
        if (trailing != null) {
            trailing()
        }
    }
}

/**
 * Staggered slide-up + fade-in entrance reveal for Opal cards using draw-layer properties.
 */
@Composable
fun OpalStaggeredReveal(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val delayMs = (index.coerceIn(0, 7) * 32L)
        if (delayMs > 0L) delay(delayMs)
        visible = true
    }

    val alphaState = animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 250),
        label = "stagger_alpha_$index"
    )
    val offsetYPxState = animateFloatAsState(
        targetValue = if (visible) 0f else 18f,
        animationSpec = spring(
            dampingRatio = 0.84f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "stagger_offset_$index"
    )

    Box(
        modifier = modifier.graphicsLayer {
            alpha = alphaState.value
            translationY = offsetYPxState.value
        }
    ) {
        content()
    }
}

/**
 * Tactile spring press micro-interaction modifier with M3 ripple.
 */
fun Modifier.opalSpringClickable(
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(16.dp),
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.968f else 1f,
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "opal_press_scale"
    )
    this
        .graphicsLayer {
            val s = scaleState.value
            scaleX = s
            scaleY = s
        }
        .clip(shape)
        .clickable(
            interactionSource = interactionSource,
            indication = ripple(color = AccentTeal),
            enabled = enabled,
            onClick = onClick
        )
}

@Composable
fun rememberAnimatedIntCount(target: Int, label: String = "animated_counter"): Int {
    val value by animateIntAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 520),
        label = label
    )
    return value
}

/**
 * Faceted iridescent 3D Opal Focus Gem emblem with breathing aura and optional cosmic stone pedestal.
 */
@Composable
fun OpalFocusGemVisual(
    isSessionActive: Boolean,
    isPowerSaveMode: Boolean = false,
    size: Dp = 64.dp,
    showPedestal: Boolean = false,
    modifier: Modifier = Modifier
) {
    val breathState: State<Float>?
    val shimmerState: State<Float>?

    if (!isPowerSaveMode) {
        val transition = rememberInfiniteTransition(label = "opal_focus_gem")
        breathState = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3400, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "gem_breath"
        )
        shimmerState = transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 18000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "gem_rotation"
        )
    } else {
        breathState = null
        shimmerState = null
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val breathPhase = breathState?.value ?: 0.45f
            val shimmerDeg = shimmerState?.value ?: 0f
            val cx = this.size.width / 2f
            val cy = if (showPedestal) this.size.height * 0.43f else this.size.height / 2f
            val center = Offset(cx, cy)
            val maxR = this.size.minDimension / 2f

            // Ambient breathing outer aurora
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AccentTeal.copy(alpha = (if (isSessionActive) 0.34f else 0.22f) + 0.12f * breathPhase),
                        OpalViolet.copy(alpha = 0.16f + 0.06f * breathPhase),
                        OpalMagentaPrism.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxR * (0.94f + 0.10f * breathPhase)
                ),
                radius = maxR * (0.94f + 0.10f * breathPhase),
                center = center
            )

            // Cosmic stone pedestal ellipse & soft beam beneath gem
            if (showPedestal) {
                val pedestalY = this.size.height * 0.85f
                val pedestalWidth = this.size.width * 0.74f
                val pedestalHeight = this.size.height * 0.145f
                val pedestalTopLeft = Offset(cx - pedestalWidth / 2f, pedestalY - pedestalHeight / 2f)

                // Soft under-gem light reflection on pedestal
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AccentTeal.copy(alpha = 0.32f + 0.14f * breathPhase),
                            OpalViolet.copy(alpha = 0.15f),
                            Color.Transparent
                        ),
                        center = Offset(cx, pedestalY),
                        radius = pedestalWidth * 0.68f
                    ),
                    topLeft = Offset(cx - pedestalWidth * 0.64f, pedestalY - pedestalHeight * 0.95f),
                    size = Size(pedestalWidth * 1.28f, pedestalHeight * 1.9f)
                )

                // Sculpted obsidian stone slab pedestal
                drawOval(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF24324E),
                            Color(0xFF0A101D)
                        ),
                        startY = pedestalY - pedestalHeight / 2f,
                        endY = pedestalY + pedestalHeight / 2f
                    ),
                    topLeft = pedestalTopLeft,
                    size = Size(pedestalWidth, pedestalHeight)
                )
                drawOval(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            MonoPureWhite.copy(alpha = 0.32f),
                            AccentTeal.copy(alpha = 0.44f),
                            Color.Transparent
                        )
                    ),
                    topLeft = pedestalTopLeft,
                    size = Size(pedestalWidth, pedestalHeight),
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            // Rotating delicate orbital aura ring
            rotate(degrees = shimmerDeg, pivot = center) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        0.0f to AccentTeal.copy(alpha = 0.82f),
                        0.28f to MonoPureWhite.copy(alpha = 0.72f),
                        0.58f to OpalViolet.copy(alpha = 0.80f),
                        0.84f to OpalMint.copy(alpha = 0.74f),
                        1.0f to AccentTeal.copy(alpha = 0.82f),
                        center = center
                    ),
                    radius = maxR * 0.68f,
                    center = center,
                    style = Stroke(width = 1.35.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Floating vertical hover for gem
            val floatOffsetY = if (showPedestal) -(breathPhase - 0.5f) * 3.8.dp.toPx() else 0f
            val gemCy = cy + floatOffsetY
            val gemScale = if (showPedestal) 0.94f + 0.04f * breathPhase else 0.95f + 0.06f * breathPhase
            val topY = gemCy - maxR * 0.46f * gemScale
            val upperY = gemCy - maxR * 0.17f * gemScale
            val lowerY = gemCy + maxR * 0.17f * gemScale
            val bottomY = gemCy + maxR * 0.46f * gemScale
            val sideW = maxR * 0.38f * gemScale
            val shoulderW = maxR * 0.23f * gemScale

            val outerFacet = Path().apply {
                moveTo(cx, topY)
                lineTo(cx + shoulderW, upperY)
                lineTo(cx + sideW, gemCy)
                lineTo(cx + shoulderW, lowerY)
                lineTo(cx, bottomY)
                lineTo(cx - shoulderW, lowerY)
                lineTo(cx - sideW, gemCy)
                lineTo(cx - shoulderW, upperY)
                close()
            }

            // Base iridescent crystal fill
            drawPath(
                path = outerFacet,
                brush = Brush.linearGradient(
                    colors = listOf(
                        MonoPureWhite.copy(alpha = 0.96f),
                        AccentTeal.copy(alpha = 0.92f),
                        OpalViolet.copy(alpha = 0.88f),
                        OpalSapphire.copy(alpha = 0.90f)
                    ),
                    start = Offset(cx - sideW, topY),
                    end = Offset(cx + sideW, bottomY)
                )
            )

            // Left shadowed prism facet for 3D depth
            val leftFacet = Path().apply {
                moveTo(cx, topY)
                lineTo(cx - shoulderW, upperY)
                lineTo(cx - sideW, gemCy)
                lineTo(cx - shoulderW, lowerY)
                lineTo(cx, bottomY)
                lineTo(cx, gemCy)
                close()
            }
            drawPath(
                path = leftFacet,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        MonoPureWhite.copy(alpha = 0.36f),
                        OpalSapphire.copy(alpha = 0.28f),
                        OpalViolet.copy(alpha = 0.42f)
                    )
                )
            )

            // Right bright prism facet
            val rightFacet = Path().apply {
                moveTo(cx, topY)
                lineTo(cx + shoulderW, upperY)
                lineTo(cx + sideW, gemCy)
                lineTo(cx + shoulderW, lowerY)
                lineTo(cx, bottomY)
                lineTo(cx, gemCy)
                close()
            }
            drawPath(
                path = rightFacet,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        MonoPureWhite.copy(alpha = 0.58f),
                        OpalMint.copy(alpha = 0.32f),
                        OpalMagentaPrism.copy(alpha = 0.16f),
                        AccentTeal.copy(alpha = 0.34f)
                    )
                )
            )

            // Upper crown light refraction facet
            val crownFacet = Path().apply {
                moveTo(cx, topY)
                lineTo(cx + shoulderW, upperY)
                lineTo(cx, gemCy - maxR * 0.04f)
                lineTo(cx - shoulderW, upperY)
                close()
            }
            drawPath(
                path = crownFacet,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        MonoPureWhite.copy(alpha = 0.72f),
                        AccentTeal.copy(alpha = 0.24f)
                    )
                )
            )

            // Inner core diamond highlight
            val innerFacet = Path().apply {
                moveTo(cx, topY + maxR * 0.11f)
                lineTo(cx + shoulderW * 0.60f, gemCy)
                lineTo(cx, bottomY - maxR * 0.11f)
                lineTo(cx - shoulderW * 0.60f, gemCy)
                close()
            }
            drawPath(
                path = innerFacet,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        MonoPureWhite.copy(alpha = 0.70f),
                        OpalMint.copy(alpha = 0.30f),
                        OpalViolet.copy(alpha = 0.22f)
                    )
                )
            )

            // Crisp specular facet ridge lines + edge bevel
            drawLine(
                color = MonoPureWhite.copy(alpha = 0.45f),
                start = Offset(cx, topY),
                end = Offset(cx, bottomY),
                strokeWidth = 0.75.dp.toPx()
            )
            drawLine(
                color = MonoPureWhite.copy(alpha = 0.35f),
                start = Offset(cx - sideW, gemCy),
                end = Offset(cx + sideW, gemCy),
                strokeWidth = 0.75.dp.toPx()
            )
            drawPath(
                path = outerFacet,
                brush = OpalPrismLinearBrush,
                style = Stroke(width = 1.05.dp.toPx())
            )
        }
    }
}

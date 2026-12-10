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
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import com.example.model.FocusTier
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.BrandDisplay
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
import kotlin.math.cos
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
        val cyanAlpha = if (isSessionActive) 0.085f + 0.028f * drift else 0.052f + 0.020f * drift
        val violetAlpha = if (isSessionActive) 0.078f + 0.026f * (1f - drift) else 0.048f + 0.018f * (1f - drift)
        val mintAlpha = if (isSessionActive) 0.045f + 0.018f * drift else 0.026f

        val topGlowCenter = Offset(
            x = w * (0.38f + 0.08f * drift),
            y = h * (0.12f + 0.025f * drift)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    AccentTeal.copy(alpha = cyanAlpha),
                    MonoPureWhite.copy(alpha = cyanAlpha * 0.36f),
                    Color.Transparent
                ),
                center = topGlowCenter,
                radius = (w * 0.72f).coerceAtLeast(1f)
            ),
            radius = (w * 0.72f).coerceAtLeast(1f),
            center = topGlowCenter
        )

        val rightGlowCenter = Offset(
            x = w * (0.76f - 0.08f * drift),
            y = h * (0.26f + 0.04f * (1f - drift))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    OpalViolet.copy(alpha = violetAlpha),
                    OpalMagentaPrism.copy(alpha = violetAlpha * 0.28f),
                    Color.Transparent
                ),
                center = rightGlowCenter,
                radius = (w * 0.62f).coerceAtLeast(1f)
            ),
            radius = (w * 0.62f).coerceAtLeast(1f),
            center = rightGlowCenter
        )

        val bottomGlowCenter = Offset(
            x = w * (0.48f + 0.06f * drift),
            y = h * 0.89f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    OpalMint.copy(alpha = mintAlpha),
                    Color.Transparent
                ),
                center = bottomGlowCenter,
                radius = (w * 0.56f).coerceAtLeast(1f)
            ),
            radius = (w * 0.56f).coerceAtLeast(1f),
            center = bottomGlowCenter
        )

        // Subtle crisp starfield on pitch-black OLED void
        OPAL_COSMIC_STARS.forEach { star ->
            val starCenter = Offset(w * star.xFrac, h * star.yFrac)
            val pulse = 0.68f + 0.32f * sin(twinkle + star.phaseOffset)
            val starAlpha = (star.baseAlpha * pulse).coerceIn(0.10f, 0.84f)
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
                drawCircle(
                    color = starColor.copy(alpha = starAlpha * 0.25f),
                    radius = rPx * 2.4f,
                    center = starCenter
                )
            }
        }
    }
}

/**
 * Sleek smoked obsidian pearl glass container with razor-thin specular top edge.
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
            listOf(borderColor.copy(alpha = 0.62f), borderColor.copy(alpha = 0.24f))
        )
        highlighted -> OpalActiveBorderBrush
        else -> OpalSpecularBorderBrush
    }

    Surface(
        color = bgColor,
        shape = shape,
        border = BorderStroke(width = if (highlighted) 0.85.dp else 0.55.dp, brush = borderBrush),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.background(
                if (elevated) {
                    Brush.verticalGradient(
                        listOf(
                            MonoPureWhite.copy(alpha = 0.068f),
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
                width = if (highlighted) 0.85.dp else 0.65.dp,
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
    eyebrowColor: Color = AccentTeal,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = eyebrow.uppercase(),
                color = eyebrowColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                fontFamily = PrecisionMono,
                letterSpacing = 1.0.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                color = MonoPureWhite,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = BrandDisplay,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailing != null) {
            trailing()
        }
    }
}

/**
 * Borderless cosmic hero header floating cleanly over the aurora backdrop without card chrome.
 */
@Composable
fun OpalBorderlessHeroHeader(
    eyebrow: String,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    eyebrowColor: Color = AccentTeal,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = eyebrow.uppercase(),
                color = eyebrowColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                fontFamily = PrecisionMono,
                letterSpacing = 1.1.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                color = MonoPureWhite,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = BrandDisplay,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = MonoSilver,
                    fontSize = 12.sp,
                    fontFamily = EditorialSans,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.size(10.dp))
            trailing()
        }
    }
}

data class OpalSegmentItem(
    val label: String,
    val testTag: String,
    val badgeDotColor: Color? = null,
    val badgeText: String? = null
)

/**
 * Reusable spring-animated sliding pill segmented bar with optional live status pips.
 */
@Composable
fun OpalSlidingSegmentedBar(
    items: List<OpalSegmentItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    itemHeight: Dp = 42.dp,
    barTag: String? = null
) {
    if (items.isEmpty()) return
    val haptics = LocalHapticFeedback.current
    val safeIndex = selectedIndex.coerceIn(0, items.lastIndex)

    OpalGlassSurface(
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .fillMaxWidth()
            .then(if (barTag != null) Modifier.testTag(barTag) else Modifier)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
        ) {
            val tabWidth = maxWidth / items.size
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * safeIndex,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "sliding_segment_offset"
            )

            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(tabWidth)
                    .height(itemHeight)
                    .clip(RoundedCornerShape(14.dp))
                    .background(OpalGlassCardElevated)
                    .border(0.75.dp, OpalActiveBorderBrush, RoundedCornerShape(14.dp))
            )

            Row(modifier = Modifier.fillMaxWidth()) {
                items.forEachIndexed { index, item ->
                    val isSelected = index == safeIndex
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(itemHeight)
                            .opalSpringClickable(shape = RoundedCornerShape(14.dp)) {
                                if (!isSelected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onSelect(index)
                            }
                            .padding(horizontal = 4.dp)
                            .testTag(item.testTag)
                    ) {
                        if (item.badgeDotColor != null) {
                            Box(
                                modifier = Modifier
                                    .size(5.5.dp)
                                    .clip(CircleShape)
                                    .background(item.badgeDotColor)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                        }
                        Text(
                            text = item.label,
                            color = if (isSelected) MonoPureWhite else MonoSilver.copy(alpha = 0.78f),
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontFamily = EditorialSans,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!item.badgeText.isNullOrBlank()) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = item.badgeText,
                                color = if (isSelected) AccentTeal else MonoMuted,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = PrecisionMono,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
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

data class GemTierPalette(
    val highlight: Color,
    val primary: Color,
    val secondary: Color,
    val refraction: Color,
    val glow: Color
)

fun gemPaletteFor(tier: FocusTier): GemTierPalette = when (tier) {
    FocusTier.INITIATE -> GemTierPalette(
        highlight = Color(0xFFFFFFFF),
        primary = Color(0xFFE6ECF5),
        secondary = Color(0xFFBCC7D8),
        refraction = Color(0xFFA5F3FC),
        glow = Color(0xFFE2E8F0)
    )
    FocusTier.PRACTITIONER -> GemTierPalette(
        highlight = Color(0xFFE0FCFF),
        primary = Color(0xFF8BE9FD),
        secondary = Color(0xFF6EE7B7),
        refraction = Color(0xFF7DD3FC),
        glow = Color(0xFF8BE9FD)
    )
    FocusTier.ARCHITECT -> GemTierPalette(
        highlight = Color(0xFFDBEAFE),
        primary = Color(0xFF60A5FA),
        secondary = Color(0xFF3B82F6),
        refraction = Color(0xFF8BE9FD),
        glow = Color(0xFF60A5FA)
    )
    FocusTier.MASTER -> GemTierPalette(
        highlight = Color(0xFFF3E8FF),
        primary = Color(0xFFC4B5FD),
        secondary = Color(0xFFA78BFA),
        refraction = Color(0xFFF5A6E6),
        glow = Color(0xFFC4B5FD)
    )
    FocusTier.APEX -> GemTierPalette(
        highlight = Color(0xFFFFFFFF),
        primary = Color(0xFF8BE9FD),
        secondary = Color(0xFFC4B5FD),
        refraction = Color(0xFFF5A6E6),
        glow = Color(0xFF6EE7B7)
    )
}

/**
 * Faceted iridescent 3D Opal Focus Gem emblem that grows visually across 5 levels within each mineral
 * tier (Quartz Pearl -> Aqua Chalcedony -> Deep Sapphire -> Amethyst Prism -> Iridescent Opal).
 */
@Composable
fun OpalFocusGemVisual(
    isSessionActive: Boolean,
    isPowerSaveMode: Boolean = false,
    size: Dp = 64.dp,
    showPedestal: Boolean = false,
    tier: FocusTier = FocusTier.INITIATE,
    growthLevel: Int = 5,
    isUnlocked: Boolean = true,
    showOrbitalHalo: Boolean = true,
    modifier: Modifier = Modifier
) {
    val safeLevel = growthLevel.coerceIn(1, 5)
    val palette = remember(tier) { gemPaletteFor(tier) }
    val breathState: State<Float>?
    val shimmerState: State<Float>?

    if (!isPowerSaveMode && isUnlocked) {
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

            // Crystal grows visibly from Level 1 (compact starter seed) to Level 5 (full radiant crown)
            val levelScaleFactor = if (!isUnlocked) {
                0.80f
            } else {
                when (safeLevel) {
                    1 -> 0.72f
                    2 -> 0.79f
                    3 -> 0.86f
                    4 -> 0.94f
                    else -> 1.03f
                }
            }
            val levelGlowBoost = if (isUnlocked) (0.55f + safeLevel * 0.10f) else 0.16f

            // Ambient breathing outer aurora tinted to the active mineral tier
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.glow.copy(
                            alpha = ((if (isSessionActive) 0.30f else 0.18f) + 0.10f * breathPhase) * levelGlowBoost
                        ),
                        palette.secondary.copy(alpha = (0.14f + 0.05f * breathPhase) * levelGlowBoost),
                        palette.refraction.copy(alpha = if (safeLevel >= 4 && isUnlocked) 0.08f else 0.03f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxR * (0.86f + safeLevel * 0.035f + 0.08f * breathPhase)
                ),
                radius = maxR * (0.86f + safeLevel * 0.035f + 0.08f * breathPhase),
                center = center
            )

            // Neutral obsidian stone pedestal beneath gem
            if (showPedestal) {
                val pedestalY = this.size.height * 0.86f
                val pedestalWidth = this.size.width * 0.70f
                val pedestalHeight = this.size.height * 0.135f
                val pedestalTopLeft = Offset(cx - pedestalWidth / 2f, pedestalY - pedestalHeight / 2f)

                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.glow.copy(alpha = (0.28f + 0.12f * breathPhase) * levelGlowBoost),
                            palette.secondary.copy(alpha = 0.12f * levelGlowBoost),
                            Color.Transparent
                        ),
                        center = Offset(cx, pedestalY),
                        radius = pedestalWidth * 0.65f
                    ),
                    topLeft = Offset(cx - pedestalWidth * 0.62f, pedestalY - pedestalHeight * 0.9f),
                    size = Size(pedestalWidth * 1.24f, pedestalHeight * 1.8f)
                )

                drawOval(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF232530),
                            Color(0xFF090A0E)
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
                            MonoPureWhite.copy(alpha = if (isUnlocked) 0.28f else 0.12f),
                            palette.primary.copy(alpha = if (isUnlocked) 0.40f else 0.14f),
                            Color.Transparent
                        )
                    ),
                    topLeft = pedestalTopLeft,
                    size = Size(pedestalWidth, pedestalHeight),
                    style = Stroke(width = 0.8.dp.toPx())
                )
            }

            // Rotating delicate orbital aura ring (stronger as growth level rises)
            if (showOrbitalHalo && isUnlocked) {
                rotate(degrees = shimmerDeg, pivot = center) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            0.0f to palette.primary.copy(alpha = 0.35f + safeLevel * 0.09f),
                            0.28f to palette.highlight.copy(alpha = 0.40f + safeLevel * 0.08f),
                            0.58f to palette.secondary.copy(alpha = 0.38f + safeLevel * 0.08f),
                            0.84f to palette.refraction.copy(alpha = 0.34f + safeLevel * 0.08f),
                            1.0f to palette.primary.copy(alpha = 0.35f + safeLevel * 0.09f),
                            center = center
                        ),
                        radius = maxR * (0.64f + safeLevel * 0.015f),
                        center = center,
                        style = Stroke(width = (0.85f + safeLevel * 0.12f).dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // Level 3+ celestial shimmer motes orbiting the growing gem
            if (isUnlocked && safeLevel >= 3) {
                val moteCount = if (safeLevel >= 5) 4 else if (safeLevel == 4) 3 else 2
                val orbitR = maxR * (0.56f + safeLevel * 0.018f)
                for (m in 0 until moteCount) {
                    val angleRad = Math.toRadians((shimmerDeg * (if (m % 2 == 0) 1f else -0.7f) + m * (360f / moteCount)).toDouble())
                    val motePos = Offset(
                        x = cx + orbitR * cos(angleRad).toFloat(),
                        y = cy + orbitR * sin(angleRad).toFloat()
                    )
                    drawCircle(
                        color = palette.highlight.copy(alpha = 0.72f),
                        radius = (1.1f + (safeLevel - 2) * 0.25f).dp.toPx(),
                        center = motePos
                    )
                }
            }

            // Floating vertical hover for gem
            val floatOffsetY = if (showPedestal && isUnlocked) -(breathPhase - 0.5f) * 3.8.dp.toPx() else 0f
            val gemCy = cy + floatOffsetY
            val gemScale = (if (showPedestal) 0.94f + 0.04f * breathPhase else 0.95f + 0.05f * breathPhase) * levelScaleFactor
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

            if (!isUnlocked) {
                drawPath(
                    path = outerFacet,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF2B2E3B),
                            Color(0xFF14161E)
                        )
                    )
                )
                drawPath(
                    path = outerFacet,
                    color = MonoPureWhite.copy(alpha = 0.22f),
                    style = Stroke(width = 0.9.dp.toPx())
                )
                return@Canvas
            }

            // Base iridescent crystal fill tailored to mineral tier
            drawPath(
                path = outerFacet,
                brush = Brush.linearGradient(
                    colors = listOf(
                        palette.highlight.copy(alpha = 0.96f),
                        palette.primary.copy(alpha = 0.92f),
                        palette.secondary.copy(alpha = 0.88f),
                        palette.refraction.copy(alpha = 0.90f)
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
                        palette.highlight.copy(alpha = 0.34f),
                        palette.primary.copy(alpha = 0.24f),
                        palette.secondary.copy(alpha = 0.44f)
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
                        palette.highlight.copy(alpha = 0.56f),
                        palette.refraction.copy(alpha = 0.34f),
                        palette.secondary.copy(alpha = 0.22f),
                        palette.primary.copy(alpha = 0.34f)
                    )
                )
            )

            // Upper crown light refraction facet (brighter from Lv 2+)
            val crownFacet = Path().apply {
                moveTo(cx, topY)
                lineTo(cx + shoulderW, upperY)
                lineTo(cx, gemCy - maxR * 0.04f * levelScaleFactor)
                lineTo(cx - shoulderW, upperY)
                close()
            }
            drawPath(
                path = crownFacet,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        MonoPureWhite.copy(alpha = 0.55f + safeLevel * 0.05f),
                        palette.primary.copy(alpha = 0.24f)
                    )
                )
            )

            // Inner core diamond caustic heart (appears at Lv 2+ and intensifies at Lv 4–5)
            if (safeLevel >= 2) {
                val coreRatio = 0.46f + (safeLevel - 2) * 0.06f
                val innerFacet = Path().apply {
                    moveTo(cx, topY + maxR * 0.11f * levelScaleFactor)
                    lineTo(cx + shoulderW * coreRatio, gemCy)
                    lineTo(cx, bottomY - maxR * 0.11f * levelScaleFactor)
                    lineTo(cx - shoulderW * coreRatio, gemCy)
                    close()
                }
                drawPath(
                    path = innerFacet,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            MonoPureWhite.copy(alpha = 0.45f + safeLevel * 0.06f),
                            palette.refraction.copy(alpha = 0.28f),
                            palette.secondary.copy(alpha = 0.22f)
                        )
                    )
                )
            }

            // Extra diagonal facet ridge lines for Lv 4–5 crown mastery
            if (safeLevel >= 4) {
                drawLine(
                    color = MonoPureWhite.copy(alpha = 0.36f),
                    start = Offset(cx - shoulderW, upperY),
                    end = Offset(cx + shoulderW, lowerY),
                    strokeWidth = 0.6.dp.toPx()
                )
                drawLine(
                    color = MonoPureWhite.copy(alpha = 0.36f),
                    start = Offset(cx + shoulderW, upperY),
                    end = Offset(cx - shoulderW, lowerY),
                    strokeWidth = 0.6.dp.toPx()
                )
            }

            // Crisp specular facet ridge lines + edge bevel
            drawLine(
                color = MonoPureWhite.copy(alpha = 0.46f),
                start = Offset(cx, topY),
                end = Offset(cx, bottomY),
                strokeWidth = 0.75.dp.toPx()
            )
            drawLine(
                color = MonoPureWhite.copy(alpha = 0.36f),
                start = Offset(cx - sideW, gemCy),
                end = Offset(cx + sideW, gemCy),
                strokeWidth = 0.75.dp.toPx()
            )
            drawPath(
                path = outerFacet,
                brush = Brush.linearGradient(
                    colors = listOf(
                        palette.highlight,
                        palette.primary,
                        palette.refraction,
                        palette.secondary
                    )
                ),
                style = Stroke(width = (0.90f + safeLevel * 0.08f).dp.toPx())
            )
        }
    }
}

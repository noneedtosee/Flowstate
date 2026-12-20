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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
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
import com.example.model.CrystalCutShape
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
    FocusTier.SOLAR_CITRINE -> GemTierPalette(
        highlight = Color(0xFFFFFBEB),
        primary = Color(0xFFFCD34D),
        secondary = Color(0xFFF59E0B),
        refraction = Color(0xFFFDE68A),
        glow = Color(0xFFFBBF24)
    )
    FocusTier.ROSE_MORGANITE -> GemTierPalette(
        highlight = Color(0xFFFFF1F2),
        primary = Color(0xFFFDA4AF),
        secondary = Color(0xFFF472B6),
        refraction = Color(0xFFFBCFE8),
        glow = Color(0xFFFB7185)
    )
    FocusTier.EMERALD_VERIDIAN -> GemTierPalette(
        highlight = Color(0xFFECFDF5),
        primary = Color(0xFF34D399),
        secondary = Color(0xFF059669),
        refraction = Color(0xFF6EE7B7),
        glow = Color(0xFF10B981)
    )
    FocusTier.OBSIDIAN_ONYX -> GemTierPalette(
        highlight = Color(0xFFE2E8F0),
        primary = Color(0xFF94A3B8),
        secondary = Color(0xFF475569),
        refraction = Color(0xFF38BDF8),
        glow = Color(0xFF64748B)
    )
    FocusTier.CRIMSON_GARNET -> GemTierPalette(
        highlight = Color(0xFFFFE4E6),
        primary = Color(0xFFFB7185),
        secondary = Color(0xFFE11D48),
        refraction = Color(0xFFFDBA74),
        glow = Color(0xFFF43F5E)
    )
    FocusTier.CELESTIAL_MOONSTONE -> GemTierPalette(
        highlight = Color(0xFFF8FAFC),
        primary = Color(0xFFBAE6FD),
        secondary = Color(0xFF93C5FD),
        refraction = Color(0xFFE0E7FF),
        glow = Color(0xFF7DD3FC)
    )
    FocusTier.COBALT_TANZANITE -> GemTierPalette(
        highlight = Color(0xFFEEF2FF),
        primary = Color(0xFF818CF8),
        secondary = Color(0xFF4F46E5),
        refraction = Color(0xFFC084FC),
        glow = Color(0xFF6366F1)
    )
    FocusTier.AMBER_TOPAZ -> GemTierPalette(
        highlight = Color(0xFFFFF7ED),
        primary = Color(0xFFFB923C),
        secondary = Color(0xFFD97706),
        refraction = Color(0xFFFCD34D),
        glow = Color(0xFFF97316)
    )
    FocusTier.JADE_NEBULA -> GemTierPalette(
        highlight = Color(0xFFF0FDFA),
        primary = Color(0xFF2DD4BF),
        secondary = Color(0xFF0D9488),
        refraction = Color(0xFFA7F3D0),
        glow = Color(0xFF14B8A6)
    )
    FocusTier.RUBY_STARLIGHT -> GemTierPalette(
        highlight = Color(0xFFFDF2F8),
        primary = Color(0xFFF472B6),
        secondary = Color(0xFFDB2777),
        refraction = Color(0xFFFDA4AF),
        glow = Color(0xFFEC4899)
    )
    FocusTier.PRISMATIC_ALEXANDRITE -> GemTierPalette(
        highlight = Color(0xFFF5F3FF),
        primary = Color(0xFF5EEAD4),
        secondary = Color(0xFFA855F7),
        refraction = Color(0xFFF472B6),
        glow = Color(0xFFC084FC)
    )
    FocusTier.VOID_TOURMALINE -> GemTierPalette(
        highlight = Color(0xFFFAE8FF),
        primary = Color(0xFFE879F9),
        secondary = Color(0xFF7E22CE),
        refraction = Color(0xFF38BDF8),
        glow = Color(0xFFD946EF)
    )
    FocusTier.ASTRAL_DIAMOND -> GemTierPalette(
        highlight = Color(0xFFFFFFFF),
        primary = Color(0xFF67E8F9),
        secondary = Color(0xFFF0ABFC),
        refraction = Color(0xFFFDE68A),
        glow = Color(0xFFFFFFFF)
    )
}

/**
 * Floating zero-gravity Space Asteroid across 18 mineral gems.
 * Levels 1–4 progressively crack the basalt crust open along glowing fissures until Level 5
 * shatters the shell completely to reveal each gem's unique faceted crystal true form.
 */
@Composable
fun OpalFocusGemVisual(
    isSessionActive: Boolean,
    isPowerSaveMode: Boolean = false,
    size: Dp = 64.dp,
    @Suppress("UNUSED_PARAMETER") showPedestal: Boolean = false,
    tier: FocusTier = FocusTier.INITIATE,
    growthLevel: Int = 5,
    isUnlocked: Boolean = true,
    showOrbitalHalo: Boolean = true,
    proximityScale: Float = 1f,
    isInCaptureRange: Boolean = false,
    isOverdrive: Boolean = false,
    showCaptureReticle: Boolean = false,
    isCapturedToday: Boolean = false,
    veinIntensity: Float = 1f,
    modifier: Modifier = Modifier
) {
    val safeLevel = growthLevel.coerceIn(1, 5)
    val palette = remember(tier) { gemPaletteFor(tier) }
    val clampedProximity = proximityScale.coerceIn(0.38f, 1.08f)
    val breathState: State<Float>?
    val tumbleState: State<Float>?

    if (!isPowerSaveMode && isUnlocked) {
        val transition = rememberInfiniteTransition(label = "opal_space_asteroid")
        breathState = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "asteroid_pulse"
        )
        tumbleState = transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 28000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "asteroid_tumble"
        )
    } else {
        breathState = null
        tumbleState = null
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val breathPhase = breathState?.value ?: 0.45f
            val tumbleDeg = tumbleState?.value ?: 0f
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val center = Offset(cx, cy)
            val maxR = this.size.minDimension / 2f

            val levelScaleFactor = if (!isUnlocked) {
                0.82f
            } else {
                0.78f + (safeLevel - 1) * 0.055f
            }
            val effectiveScale = (clampedProximity * levelScaleFactor * (0.97f + 0.03f * breathPhase))
                .coerceIn(0.36f, 1.04f)
            val rockR = maxR * 0.56f * effectiveScale
            val glowAlphaBoost = (if (isUnlocked) (0.55f + safeLevel * 0.10f) else 0.15f) *
                veinIntensity.coerceIn(0.45f, 1.45f) *
                (if (isOverdrive) 1.25f else 1f)

            // Deep space cosmic nebula aura behind the floating asteroid
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (isOverdrive) OpalMagentaPrism else palette.glow).copy(
                            alpha = ((if (isSessionActive || isInCaptureRange) 0.28f else 0.15f) + 0.09f * breathPhase) *
                                glowAlphaBoost.coerceAtMost(1.35f)
                        ),
                        palette.secondary.copy(alpha = (0.11f + 0.04f * breathPhase) * glowAlphaBoost.coerceAtMost(1.2f)),
                        Color.Transparent
                    ),
                    center = center,
                    radius = (rockR * 1.68f).coerceAtLeast(maxR * 0.58f)
                ),
                radius = (rockR * 1.68f).coerceAtLeast(maxR * 0.58f),
                center = center
            )

            // Open-space precision Capture Reticle (no pedestal)
            if (showCaptureReticle) {
                val reticleColor = when {
                    isOverdrive && !isCapturedToday -> OpalMagentaPrism
                    isInCaptureRange && !isCapturedToday -> OpalMint
                    isCapturedToday -> OpalMint.copy(alpha = 0.62f)
                    else -> MonoSilver.copy(alpha = 0.45f)
                }
                val reticleAlpha = when {
                    isOverdrive -> 0.85f + 0.15f * breathPhase
                    isInCaptureRange -> 0.72f + 0.18f * breathPhase
                    isCapturedToday -> 0.52f
                    else -> 0.34f + clampedProximity * 0.20f
                }
                val reticleRadius = maxR * (0.92f - (clampedProximity - 0.44f).coerceAtLeast(0f) * 0.14f)

                rotate(degrees = tumbleDeg * 0.6f, pivot = center) {
                    drawCircle(
                        color = reticleColor.copy(alpha = reticleAlpha * 0.55f),
                        radius = reticleRadius,
                        center = center,
                        style = Stroke(
                            width = 0.9.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(5.dp.toPx(), 6.dp.toPx()),
                                phase = 0f
                            )
                        )
                    )
                }

                // 4 precision corner lock brackets tightening around target
                val bracketDist = maxR * (0.86f - (clampedProximity - 0.44f).coerceAtLeast(0f) * 0.10f)
                val armLen = maxR * 0.17f
                val bracketStroke = if (isInCaptureRange) 1.7.dp.toPx() else 1.1.dp.toPx()
                val corners = listOf(
                    Pair(-1f, -1f),
                    Pair(1f, -1f),
                    Pair(1f, 1f),
                    Pair(-1f, 1f)
                )
                for ((sx, sy) in corners) {
                    val cornerPt = Offset(cx + sx * bracketDist * 0.72f, cy + sy * bracketDist * 0.72f)
                    drawLine(
                        color = reticleColor.copy(alpha = reticleAlpha),
                        start = cornerPt,
                        end = Offset(cornerPt.x - sx * armLen, cornerPt.y),
                        strokeWidth = bracketStroke,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = reticleColor.copy(alpha = reticleAlpha),
                        start = cornerPt,
                        end = Offset(cornerPt.x, cornerPt.y - sy * armLen),
                        strokeWidth = bracketStroke,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Delicate orbital halo & dust motes around the asteroid
            if (showOrbitalHalo && isUnlocked) {
                val haloR = (rockR * 1.32f).coerceAtLeast(maxR * 0.54f)
                rotate(degrees = tumbleDeg, pivot = center) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            0.0f to palette.primary.copy(alpha = 0.30f + safeLevel * 0.08f),
                            0.32f to Color.Transparent,
                            0.65f to palette.refraction.copy(alpha = 0.34f + safeLevel * 0.07f),
                            1.0f to palette.primary.copy(alpha = 0.30f + safeLevel * 0.08f),
                            center = center
                        ),
                        radius = haloR,
                        center = center,
                        style = Stroke(width = (0.75f + safeLevel * 0.10f).dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // Orbiting micro-asteroid pebbles, cosmic dust motes & Lv 5 shattered rock remnants
            if (isUnlocked && safeLevel >= 2) {
                val isTrueForm = safeLevel >= 5
                val moteCount = if (isTrueForm) 7 else safeLevel + 1
                val orbitR = (rockR * (if (isTrueForm) 1.28f else 1.24f)).coerceAtLeast(maxR * 0.50f)
                for (m in 0 until moteCount) {
                    val dir = if (m % 2 == 0) 1f else -0.65f
                    val angleRad = Math.toRadians((tumbleDeg * dir + m * (360f / moteCount) + tier.ordinal * 23f).toDouble())
                    val mPos = Offset(
                        x = cx + orbitR * cos(angleRad).toFloat(),
                        y = cy + orbitR * 0.80f * sin(angleRad).toFloat()
                    )
                    if (isTrueForm && m % 2 == 1) {
                        // Tiny shattered basalt rock splinters orbiting the revealed crystal true form
                        val chipR = (1.55f + (m % 3) * 0.45f).dp.toPx()
                        val chipPath = Path().apply {
                            moveTo(mPos.x, mPos.y - chipR)
                            lineTo(mPos.x + chipR * 0.9f, mPos.y + chipR * 0.2f)
                            lineTo(mPos.x - chipR * 0.4f, mPos.y + chipR * 0.95f)
                            lineTo(mPos.x - chipR * 0.9f, mPos.y - chipR * 0.2f)
                            close()
                        }
                        drawPath(chipPath, color = Color(0xFF3E4454))
                        drawPath(
                            chipPath,
                            color = palette.primary.copy(alpha = 0.45f),
                            style = Stroke(width = 0.55.dp.toPx())
                        )
                    } else {
                        drawCircle(
                            color = if (m % 2 == 0) palette.highlight.copy(alpha = 0.82f) else Color(0xFF7D8599),
                            radius = (0.95f + (m % 3) * 0.35f).dp.toPx(),
                            center = mPos
                        )
                    }
                }
            }

            // Irregular craggy asteroid polygon shaped slightly differently per mineral tier
            val tierPhase = tier.ordinal * 0.18f
            val baseRadii = floatArrayOf(
                0.96f, 0.80f, 1.04f, 0.87f,
                0.98f, 0.75f, 1.03f, 0.88f,
                0.93f, 0.78f, 1.01f, 0.85f
            )
            val floatHoverY = if (isUnlocked) -(breathPhase - 0.5f) * 2.6.dp.toPx() else 0f
            val rockCenter = Offset(cx, cy + floatHoverY)

            val rockPath = Path()
            val vertexCount = baseRadii.size
            val vertices = ArrayList<Offset>(vertexCount)
            for (i in 0 until vertexCount) {
                val angleDeg = (i * (360f / vertexCount)) - 90f + (tier.ordinal * 14f)
                val angleRad = Math.toRadians(angleDeg.toDouble())
                val wobble = 1f + 0.08f * sin((i * 1.7f + tierPhase).toDouble()).toFloat()
                val r = rockR * baseRadii[i] * wobble
                val pt = Offset(
                    x = rockCenter.x + r * cos(angleRad).toFloat(),
                    y = rockCenter.y + r * sin(angleRad).toFloat()
                )
                vertices.add(pt)
                if (i == 0) rockPath.moveTo(pt.x, pt.y) else rockPath.lineTo(pt.x, pt.y)
            }
            rockPath.close()

            // Locked rock silhouette (in Profile Milestone Cabinet before unlock)
            if (!isUnlocked) {
                drawPath(
                    path = rockPath,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF282B36), Color(0xFF101219)),
                        start = Offset(rockCenter.x - rockR, rockCenter.y - rockR),
                        end = Offset(rockCenter.x + rockR, rockCenter.y + rockR)
                    )
                )
                clipPath(rockPath) {
                    drawCircle(
                        color = Color(0xFF0A0B10),
                        radius = rockR * 0.22f,
                        center = Offset(rockCenter.x - rockR * 0.28f, rockCenter.y - rockR * 0.14f)
                    )
                    drawCircle(
                        color = Color(0xFF0B0C12),
                        radius = rockR * 0.16f,
                        center = Offset(rockCenter.x + rockR * 0.26f, rockCenter.y + rockR * 0.22f)
                    )
                }
                drawPath(
                    path = rockPath,
                    color = MonoPureWhite.copy(alpha = 0.20f),
                    style = Stroke(width = 0.85.dp.toPx(), join = StrokeJoin.Round)
                )
                return@Canvas
            }

            // LEVEL 5: Full Crack -> Basalt shell shatters away to reveal the gem's True Faceted Form!
            if (safeLevel >= 5) {
                drawTrueFormCrystal(
                    cutShape = tier.cutShape,
                    center = rockCenter,
                    radius = rockR * 0.96f,
                    palette = palette,
                    breathPhase = breathPhase,
                    isOverdrive = isOverdrive
                )
                return@Canvas
            }

            // LEVELS 1–4: Progressive cracking & separating basalt shell revealing inner crystal heart
            // 1. Inner True Crystal Core glowing beneath/between separating rock shell plates (Lv 2–4)
            if (safeLevel >= 2) {
                val innerCrystalRatio = when (safeLevel) {
                    2 -> 0.56f
                    3 -> 0.72f
                    else -> 0.86f
                }
                drawTrueFormCrystal(
                    cutShape = tier.cutShape,
                    center = rockCenter,
                    radius = rockR * innerCrystalRatio,
                    palette = palette,
                    breathPhase = breathPhase,
                    isOverdrive = isOverdrive
                )
            }

            // Protruding glowing mineral crystal shards erupting from cracks (Lv 2–4)
            val shardAngles = listOf(-42f, 34f, 148f, -138f)
            val visibleShards = (safeLevel - 1).coerceIn(0, shardAngles.size)
            for (s in 0 until visibleShards) {
                val aRad = Math.toRadians((shardAngles[s] + tier.ordinal * 11f).toDouble())
                val cosS = cos(aRad).toFloat()
                val sinS = sin(aRad).toFloat()
                val perpX = -sinS
                val perpY = cosS
                val baseDist = rockR * 0.72f
                val tipDist = rockR * (1.06f + safeLevel * 0.048f)
                val halfBase = rockR * (0.14f + safeLevel * 0.015f)
                val shardPath = Path().apply {
                    moveTo(rockCenter.x + cosS * tipDist, rockCenter.y + sinS * tipDist)
                    lineTo(
                        rockCenter.x + cosS * baseDist + perpX * halfBase,
                        rockCenter.y + sinS * baseDist + perpY * halfBase
                    )
                    lineTo(rockCenter.x + cosS * (baseDist * 0.76f), rockCenter.y + sinS * (baseDist * 0.76f))
                    lineTo(
                        rockCenter.x + cosS * baseDist - perpX * halfBase,
                        rockCenter.y + sinS * baseDist - perpY * halfBase
                    )
                    close()
                }
                drawPath(
                    path = shardPath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            palette.highlight.copy(alpha = 0.96f),
                            palette.primary.copy(alpha = 0.90f),
                            palette.secondary.copy(alpha = 0.82f)
                        ),
                        start = Offset(rockCenter.x + cosS * tipDist, rockCenter.y + sinS * tipDist),
                        end = rockCenter
                    )
                )
                drawPath(
                    path = shardPath,
                    color = palette.highlight.copy(alpha = 0.75f),
                    style = Stroke(width = 0.7.dp.toPx(), join = StrokeJoin.Round)
                )
            }

            // 2. Basalt crust renders either intact (Lv 1–2) or visibly split into parting plates (Lv 3–4)
            //    so the glowing core crystal shines through widening chasms at each level.
            val plateGap = when (safeLevel) {
                1 -> 0f
                2 -> rockR * 0.025f
                3 -> rockR * 0.095f
                else -> rockR * 0.175f
            }

            if (safeLevel <= 2) {
                drawCrackedBasaltShell(
                    rockPath = rockPath,
                    rockCenter = rockCenter,
                    rockR = rockR,
                    safeLevel = safeLevel,
                    palette = palette,
                    breathPhase = breathPhase,
                    veinIntensity = veinIntensity,
                    isOverdrive = isOverdrive
                )
            } else {
                // Split the asteroid rock shell into 3 tectonic shell plates that pull apart cleanly
                val splitDirections = listOf(
                    Offset(-0.88f, -0.52f),
                    Offset(0.92f, -0.34f),
                    Offset(-0.08f, 0.96f)
                )
                val sectorBounds = listOf(
                    Pair(0, 4),
                    Pair(4, 8),
                    Pair(8, 12)
                )
                for (pIdx in splitDirections.indices) {
                    val dir = splitDirections[pIdx]
                    val (startIdx, endIdx) = sectorBounds[pIdx]
                    val shift = Offset(dir.x * plateGap, dir.y * plateGap)
                    val plateCenter = rockCenter + shift
                    val platePath = Path().apply {
                        // Slightly recessed inner crack face near center so core crystal shines cleanly
                        moveTo(plateCenter.x + dir.x * rockR * 0.18f, plateCenter.y + dir.y * rockR * 0.18f)
                        for (vIdx in startIdx..endIdx) {
                            val v = vertices[vIdx % vertexCount]
                            lineTo(v.x + shift.x, v.y + shift.y)
                        }
                        close()
                    }
                    drawCrackedBasaltShell(
                        rockPath = platePath,
                        rockCenter = plateCenter,
                        rockR = rockR * 0.92f,
                        safeLevel = safeLevel,
                        palette = palette,
                        breathPhase = breathPhase,
                        veinIntensity = veinIntensity,
                        isOverdrive = isOverdrive
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawCrackedBasaltShell(
    rockPath: Path,
    rockCenter: Offset,
    rockR: Float,
    safeLevel: Int,
    palette: GemTierPalette,
    breathPhase: Float,
    veinIntensity: Float,
    isOverdrive: Boolean
) {
    drawPath(
        path = rockPath,
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0xFF4B5266),
                Color(0xFF2B303E),
                Color(0xFF171A24),
                Color(0xFF0A0B10)
            ),
            start = Offset(rockCenter.x - rockR * 0.95f, rockCenter.y - rockR * 0.95f),
            end = Offset(rockCenter.x + rockR * 0.95f, rockCenter.y + rockR * 0.95f)
        )
    )

    clipPath(rockPath) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.primary.copy(alpha = 0.16f * veinIntensity.coerceAtMost(1.3f)),
                    Color.Transparent
                ),
                center = Offset(rockCenter.x - rockR * 0.36f, rockCenter.y - rockR * 0.34f),
                radius = rockR * 0.85f
            ),
            radius = rockR * 0.85f,
            center = Offset(rockCenter.x - rockR * 0.36f, rockCenter.y - rockR * 0.34f)
        )

        val craters = listOf(
            Triple(Offset(-0.34f, -0.22f), 0.22f, 0.17f),
            Triple(Offset(0.26f, -0.30f), 0.15f, 0.13f),
            Triple(Offset(0.32f, 0.24f), 0.20f, 0.16f),
            Triple(Offset(-0.18f, 0.36f), 0.14f, 0.11f),
            Triple(Offset(0.02f, -0.02f), 0.11f, 0.09f)
        )
        for ((relPos, rxFrac, ryFrac) in craters) {
            val cCenter = Offset(rockCenter.x + relPos.x * rockR, rockCenter.y + relPos.y * rockR)
            val crW = rockR * rxFrac * 2f
            val crH = rockR * ryFrac * 2f
            val topLeft = Offset(cCenter.x - crW / 2f, cCenter.y - crH / 2f)

            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF07080D), Color(0xFF151822), Color(0xFF232836)),
                    center = Offset(cCenter.x - crW * 0.10f, cCenter.y - crH * 0.10f),
                    radius = crW * 0.65f
                ),
                topLeft = topLeft,
                size = Size(crW, crH)
            )
            drawArc(
                color = palette.primary.copy(alpha = 0.26f),
                startAngle = -15f,
                sweepAngle = 145f,
                useCenter = false,
                topLeft = topLeft,
                size = Size(crW, crH),
                style = Stroke(width = (0.75f + rockR * 0.015f).coerceAtLeast(0.7f))
            )
        }

        // Progressive glowing tectonic fracture veins widening from Lv 1 -> Lv 4
        val veinPaths = buildList {
            add(
                Path().apply {
                    moveTo(rockCenter.x - rockR * 0.72f, rockCenter.y - rockR * 0.12f)
                    lineTo(rockCenter.x - rockR * 0.22f, rockCenter.y + rockR * 0.05f)
                    lineTo(rockCenter.x + rockR * 0.08f, rockCenter.y - rockR * 0.08f)
                    lineTo(rockCenter.x + rockR * 0.66f, rockCenter.y + rockR * 0.16f)
                }
            )
            if (safeLevel >= 2) {
                add(
                    Path().apply {
                        moveTo(rockCenter.x + rockR * 0.08f, rockCenter.y - rockR * 0.08f)
                        lineTo(rockCenter.x + rockR * 0.24f, rockCenter.y - rockR * 0.56f)
                        moveTo(rockCenter.x - rockR * 0.22f, rockCenter.y + rockR * 0.05f)
                        lineTo(rockCenter.x - rockR * 0.06f, rockCenter.y + rockR * 0.68f)
                    }
                )
            }
            if (safeLevel >= 3) {
                add(
                    Path().apply {
                        moveTo(rockCenter.x + rockR * 0.08f, rockCenter.y - rockR * 0.08f)
                        lineTo(rockCenter.x + rockR * 0.46f, rockCenter.y - rockR * 0.36f)
                        moveTo(rockCenter.x - rockR * 0.22f, rockCenter.y + rockR * 0.05f)
                        lineTo(rockCenter.x - rockR * 0.56f, rockCenter.y + rockR * 0.44f)
                    }
                )
            }
            if (safeLevel >= 4) {
                add(
                    Path().apply {
                        moveTo(rockCenter.x - rockR * 0.04f, rockCenter.y - rockR * 0.68f)
                        lineTo(rockCenter.x - rockR * 0.28f, rockCenter.y - rockR * 0.26f)
                        lineTo(rockCenter.x + rockR * 0.44f, rockCenter.y + rockR * 0.52f)
                    }
                )
            }
        }

        val veinGlowAlpha = ((0.36f + safeLevel * 0.12f + 0.14f * breathPhase) *
            veinIntensity.coerceIn(0.6f, 1.35f)).coerceIn(0.25f, 0.96f)
        val veinCoreAlpha = ((0.64f + safeLevel * 0.08f + 0.12f * breathPhase) *
            veinIntensity.coerceIn(0.75f, 1.3f)).coerceIn(0.55f, 1f)
        val glowStrokeW = (2.2f + safeLevel * 0.95f).dp.toPx().coerceAtMost(rockR * 0.24f)
        val coreStrokeW = (0.85f + safeLevel * 0.34f).dp.toPx().coerceAtMost(rockR * 0.11f)

        for (vein in veinPaths) {
            drawPath(
                path = vein,
                color = (if (isOverdrive) OpalMagentaPrism else palette.glow).copy(alpha = veinGlowAlpha * 0.60f),
                style = Stroke(width = glowStrokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = vein,
                brush = Brush.linearGradient(
                    colors = listOf(
                        palette.highlight.copy(alpha = veinCoreAlpha),
                        palette.primary.copy(alpha = veinCoreAlpha),
                        palette.refraction.copy(alpha = veinCoreAlpha)
                    )
                ),
                style = Stroke(width = coreStrokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }

    drawPath(
        path = rockPath,
        brush = Brush.linearGradient(
            colors = listOf(
                palette.highlight.copy(alpha = 0.72f),
                palette.primary.copy(alpha = 0.54f),
                Color(0xFF252936),
                palette.refraction.copy(alpha = if (safeLevel >= 3 || isOverdrive) 0.65f else 0.24f)
            ),
            start = Offset(rockCenter.x - rockR, rockCenter.y - rockR),
            end = Offset(rockCenter.x + rockR, rockCenter.y + rockR)
        ),
        style = Stroke(width = (0.95f + safeLevel * 0.10f).dp.toPx(), join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawTrueFormCrystal(
    cutShape: CrystalCutShape,
    center: Offset,
    radius: Float,
    palette: GemTierPalette,
    breathPhase: Float,
    isOverdrive: Boolean
) {
    val points: List<Offset> = when (cutShape) {
        CrystalCutShape.OCTAHEDRAL_SOLITAIRE -> listOf(
            Offset(center.x, center.y - radius * 1.02f),
            Offset(center.x + radius * 0.54f, center.y - radius * 0.36f),
            Offset(center.x + radius * 0.86f, center.y),
            Offset(center.x + radius * 0.54f, center.y + radius * 0.38f),
            Offset(center.x, center.y + radius * 1.02f),
            Offset(center.x - radius * 0.54f, center.y + radius * 0.38f),
            Offset(center.x - radius * 0.86f, center.y),
            Offset(center.x - radius * 0.54f, center.y - radius * 0.36f)
        )
        CrystalCutShape.MARQUISE_TEARDROP -> listOf(
            Offset(center.x, center.y - radius * 1.08f),
            Offset(center.x + radius * 0.48f, center.y - radius * 0.42f),
            Offset(center.x + radius * 0.64f, center.y),
            Offset(center.x + radius * 0.48f, center.y + radius * 0.42f),
            Offset(center.x, center.y + radius * 1.08f),
            Offset(center.x - radius * 0.48f, center.y + radius * 0.42f),
            Offset(center.x - radius * 0.64f, center.y),
            Offset(center.x - radius * 0.48f, center.y - radius * 0.42f)
        )
        CrystalCutShape.EMERALD_BAGUETTE -> listOf(
            Offset(center.x - radius * 0.44f, center.y - radius * 0.98f),
            Offset(center.x + radius * 0.44f, center.y - radius * 0.98f),
            Offset(center.x + radius * 0.68f, center.y - radius * 0.62f),
            Offset(center.x + radius * 0.68f, center.y + radius * 0.62f),
            Offset(center.x + radius * 0.44f, center.y + radius * 0.98f),
            Offset(center.x - radius * 0.44f, center.y + radius * 0.98f),
            Offset(center.x - radius * 0.68f, center.y + radius * 0.62f),
            Offset(center.x - radius * 0.68f, center.y - radius * 0.62f)
        )
        CrystalCutShape.HEXAGONAL_OBELISK -> listOf(
            Offset(center.x, center.y - radius * 1.08f),
            Offset(center.x + radius * 0.62f, center.y - radius * 0.46f),
            Offset(center.x + radius * 0.62f, center.y + radius * 0.46f),
            Offset(center.x, center.y + radius * 1.08f),
            Offset(center.x - radius * 0.62f, center.y + radius * 0.46f),
            Offset(center.x - radius * 0.62f, center.y - radius * 0.46f)
        )
        CrystalCutShape.RADIANT_STAR -> radialStarPoints(center, radius * 1.04f, radius * 0.62f, 8, -90f)
        CrystalCutShape.SUNBURST_CUSHION -> listOf(
            Offset(center.x, center.y - radius * 0.96f),
            Offset(center.x + radius * 0.72f, center.y - radius * 0.72f),
            Offset(center.x + radius * 0.96f, center.y),
            Offset(center.x + radius * 0.72f, center.y + radius * 0.72f),
            Offset(center.x, center.y + radius * 0.96f),
            Offset(center.x - radius * 0.72f, center.y + radius * 0.72f),
            Offset(center.x - radius * 0.96f, center.y),
            Offset(center.x - radius * 0.72f, center.y - radius * 0.72f)
        )
        CrystalCutShape.LOTUS_SHIELD -> listOf(
            Offset(center.x, center.y - radius * 0.94f),
            Offset(center.x + radius * 0.56f, center.y - radius * 0.78f),
            Offset(center.x + radius * 0.88f, center.y - radius * 0.24f),
            Offset(center.x + radius * 0.60f, center.y + radius * 0.42f),
            Offset(center.x, center.y + radius * 1.04f),
            Offset(center.x - radius * 0.60f, center.y + radius * 0.42f),
            Offset(center.x - radius * 0.88f, center.y - radius * 0.24f),
            Offset(center.x - radius * 0.56f, center.y - radius * 0.78f)
        )
        CrystalCutShape.ASSCHER_OCTAGON -> listOf(
            Offset(center.x - radius * 0.40f, center.y - radius * 0.92f),
            Offset(center.x + radius * 0.40f, center.y - radius * 0.92f),
            Offset(center.x + radius * 0.92f, center.y - radius * 0.40f),
            Offset(center.x + radius * 0.92f, center.y + radius * 0.40f),
            Offset(center.x + radius * 0.40f, center.y + radius * 0.92f),
            Offset(center.x - radius * 0.40f, center.y + radius * 0.92f),
            Offset(center.x - radius * 0.92f, center.y + radius * 0.40f),
            Offset(center.x - radius * 0.92f, center.y - radius * 0.40f)
        )
        CrystalCutShape.TWIN_SPEAR -> listOf(
            Offset(center.x - radius * 0.22f, center.y - radius * 1.06f),
            Offset(center.x + radius * 0.14f, center.y - radius * 0.48f),
            Offset(center.x + radius * 0.52f, center.y - radius * 0.86f),
            Offset(center.x + radius * 0.74f, center.y + radius * 0.08f),
            Offset(center.x + radius * 0.06f, center.y + radius * 1.06f),
            Offset(center.x - radius * 0.72f, center.y + radius * 0.16f)
        )
        CrystalCutShape.IMPERIAL_TRILLIANT -> listOf(
            Offset(center.x, center.y - radius * 1.02f),
            Offset(center.x + radius * 0.56f, center.y - radius * 0.24f),
            Offset(center.x + radius * 0.94f, center.y + radius * 0.62f),
            Offset(center.x, center.y + radius * 0.84f),
            Offset(center.x - radius * 0.94f, center.y + radius * 0.62f),
            Offset(center.x - radius * 0.56f, center.y - radius * 0.24f)
        )
        CrystalCutShape.CRESCENT_HALO -> listOf(
            Offset(center.x, center.y - radius * 0.98f),
            Offset(center.x + radius * 0.82f, center.y - radius * 0.54f),
            Offset(center.x + radius * 0.94f, center.y + radius * 0.22f),
            Offset(center.x + radius * 0.36f, center.y + radius * 0.88f),
            Offset(center.x, center.y + radius * 0.48f),
            Offset(center.x - radius * 0.36f, center.y + radius * 0.88f),
            Offset(center.x - radius * 0.94f, center.y + radius * 0.22f),
            Offset(center.x - radius * 0.82f, center.y - radius * 0.54f)
        )
        CrystalCutShape.KITE_DIAMOND -> listOf(
            Offset(center.x, center.y - radius * 0.96f),
            Offset(center.x + radius * 0.88f, center.y - radius * 0.24f),
            Offset(center.x + radius * 0.46f, center.y + radius * 0.44f),
            Offset(center.x, center.y + radius * 1.08f),
            Offset(center.x - radius * 0.46f, center.y + radius * 0.44f),
            Offset(center.x - radius * 0.88f, center.y - radius * 0.24f)
        )
        CrystalCutShape.CROWNED_PEAR -> listOf(
            Offset(center.x - radius * 0.34f, center.y - radius * 0.94f),
            Offset(center.x, center.y - radius * 0.72f),
            Offset(center.x + radius * 0.34f, center.y - radius * 0.94f),
            Offset(center.x + radius * 0.78f, center.y + radius * 0.08f),
            Offset(center.x + radius * 0.52f, center.y + radius * 0.72f),
            Offset(center.x, center.y + radius * 1.02f),
            Offset(center.x - radius * 0.52f, center.y + radius * 0.72f),
            Offset(center.x - radius * 0.78f, center.y + radius * 0.08f)
        )
        CrystalCutShape.TWIN_CLUSTER -> listOf(
            Offset(center.x - radius * 0.26f, center.y - radius * 1.04f),
            Offset(center.x + radius * 0.22f, center.y - radius * 0.58f),
            Offset(center.x + radius * 0.68f, center.y - radius * 0.76f),
            Offset(center.x + radius * 0.86f, center.y + radius * 0.22f),
            Offset(center.x + radius * 0.20f, center.y + radius * 0.96f),
            Offset(center.x - radius * 0.66f, center.y + radius * 0.68f),
            Offset(center.x - radius * 0.82f, center.y - radius * 0.18f)
        )
        CrystalCutShape.COMPASS_STAR -> radialStarPoints(center, radius * 1.06f, radius * 0.48f, 4, -90f)
        CrystalCutShape.DOUBLE_PYRAMID -> listOf(
            Offset(center.x, center.y - radius * 1.06f),
            Offset(center.x + radius * 0.76f, center.y - radius * 0.28f),
            Offset(center.x + radius * 0.36f, center.y),
            Offset(center.x + radius * 0.76f, center.y + radius * 0.28f),
            Offset(center.x, center.y + radius * 1.06f),
            Offset(center.x - radius * 0.76f, center.y + radius * 0.28f),
            Offset(center.x - radius * 0.36f, center.y),
            Offset(center.x - radius * 0.76f, center.y - radius * 0.28f)
        )
        CrystalCutShape.MONOLITH_BLADE -> listOf(
            Offset(center.x, center.y - radius * 1.10f),
            Offset(center.x + radius * 0.48f, center.y - radius * 0.56f),
            Offset(center.x + radius * 0.42f, center.y + radius * 0.64f),
            Offset(center.x, center.y + radius * 1.10f),
            Offset(center.x - radius * 0.42f, center.y + radius * 0.64f),
            Offset(center.x - radius * 0.48f, center.y - radius * 0.56f)
        )
        CrystalCutShape.ASTRAL_LOTUS_CROWN -> radialStarPoints(center, radius * 1.08f, radius * 0.68f, 6, -90f)
    }

    val outerPath = Path().apply {
        points.forEachIndexed { idx, pt ->
            if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
        }
        close()
    }

    // Radiating true-form prism glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                (if (isOverdrive) OpalMagentaPrism else palette.highlight).copy(alpha = 0.44f + 0.14f * breathPhase),
                palette.primary.copy(alpha = 0.22f),
                Color.Transparent
            ),
            center = center,
            radius = radius * 1.42f
        ),
        radius = radius * 1.42f,
        center = center
    )

    // Base crystal gradient fill
    drawPath(
        path = outerPath,
        brush = Brush.linearGradient(
            colors = listOf(
                palette.highlight.copy(alpha = 0.98f),
                palette.primary.copy(alpha = 0.94f),
                palette.secondary.copy(alpha = 0.90f),
                palette.refraction.copy(alpha = 0.94f)
            ),
            start = Offset(center.x - radius, center.y - radius),
            end = Offset(center.x + radius, center.y + radius)
        )
    )

    // Faceted 3D light/shadow planes & crisp caustic table inside the crystal silhouette
    clipPath(outerPath) {
        val leftShadow = Path().apply {
            moveTo(center.x, center.y - radius * 1.1f)
            lineTo(center.x - radius * 1.1f, center.y)
            lineTo(center.x, center.y + radius * 1.1f)
            lineTo(center.x, center.y)
            close()
        }
        drawPath(
            path = leftShadow,
            brush = Brush.verticalGradient(
                colors = listOf(
                    palette.highlight.copy(alpha = 0.25f),
                    palette.secondary.copy(alpha = 0.42f)
                )
            )
        )

        val rightSpecular = Path().apply {
            moveTo(center.x, center.y - radius * 1.1f)
            lineTo(center.x + radius * 1.1f, center.y)
            lineTo(center.x, center.y + radius * 1.1f)
            lineTo(center.x, center.y)
            close()
        }
        drawPath(
            path = rightSpecular,
            brush = Brush.verticalGradient(
                colors = listOf(
                    MonoPureWhite.copy(alpha = 0.48f),
                    palette.refraction.copy(alpha = 0.26f)
                )
            )
        )

        // Scaled concentric inner table facet unique to each crystal's outer polygon
        val tablePath = Path().apply {
            points.forEachIndexed { idx, pt ->
                val scaledX = center.x + (pt.x - center.x) * 0.50f
                val scaledY = center.y + (pt.y - center.y) * 0.50f
                if (idx == 0) moveTo(scaledX, scaledY) else lineTo(scaledX, scaledY)
            }
            close()
        }
        drawPath(
            path = tablePath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    MonoPureWhite.copy(alpha = 0.56f + 0.14f * breathPhase),
                    palette.refraction.copy(alpha = 0.28f),
                    palette.primary.copy(alpha = 0.24f)
                )
            )
        )
        drawPath(
            path = tablePath,
            color = MonoPureWhite.copy(alpha = 0.55f),
            style = Stroke(width = 0.7.dp.toPx(), join = StrokeJoin.Round)
        )

        // Radial pavilion facet lines connecting outer vertices to inner table vertices
        points.forEach { pt ->
            val innerPt = Offset(
                center.x + (pt.x - center.x) * 0.50f,
                center.y + (pt.y - center.y) * 0.50f
            )
            drawLine(
                color = MonoPureWhite.copy(alpha = 0.34f),
                start = pt,
                end = innerPt,
                strokeWidth = 0.65.dp.toPx()
            )
        }
    }

    // Crisp iridescent outer bevel rim
    drawPath(
        path = outerPath,
        brush = Brush.linearGradient(
            colors = listOf(
                MonoPureWhite,
                palette.highlight,
                palette.primary,
                palette.refraction
            ),
            start = Offset(center.x - radius, center.y - radius),
            end = Offset(center.x + radius, center.y + radius)
        ),
        style = Stroke(width = 1.15.dp.toPx(), join = StrokeJoin.Round)
    )
}

private fun radialStarPoints(
    center: Offset,
    outerR: Float,
    innerR: Float,
    tips: Int,
    startAngleDeg: Float
): List<Offset> {
    val totalVerts = tips * 2
    val out = ArrayList<Offset>(totalVerts)
    val stepDeg = 360f / totalVerts
    for (i in 0 until totalVerts) {
        val rad = Math.toRadians((startAngleDeg + i * stepDeg).toDouble())
        val r = if (i % 2 == 0) outerR else innerR
        out.add(
            Offset(
                x = center.x + r * cos(rad).toFloat(),
                y = center.y + r * sin(rad).toFloat()
            )
        )
    }
    return out
}

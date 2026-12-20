package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AppItem
import com.example.model.DEFAULT_DAILY_BREAK_PASSES
import com.example.model.DEFAULT_DAILY_EMERGENCY_OVERRIDES
import com.example.model.EMERGENCY_OVERRIDE_PRESET_REASONS
import com.example.model.FocusTier
import com.example.model.PREDEFINED_UNLOCK_REASONS
import com.example.model.ShieldPolicyRules
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentCoralSoft
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.BrandDisplay
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoBorderHairline
import com.example.ui.theme.MonoDim
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.MonoSurfaceHighlight
import com.example.ui.theme.OpalActiveBorderBrush
import com.example.ui.theme.OpalGlassCardElevated
import com.example.ui.theme.OpalMint
import com.example.ui.theme.OpalPrismLinearBrush
import com.example.ui.theme.OpalSpecularBorderBrush
import com.example.ui.theme.OpalViolet
import com.example.ui.theme.PrecisionMono
import kotlinx.coroutines.delay
import kotlin.math.abs

private const val BLOCKER_EMERGENCY_HOLD_DURATION_MS = 3000L
private const val BLOCKER_EMERGENCY_HOLD_TICK_MS = 30L

private val OPAL_POETIC_PROMPTS = listOf(
    "Your attention is sacred. Pause before giving it away.",
    "Between impulse and action, there is space to choose calm.",
    "Every quiet minute reclaimed belongs to what matters most.",
    "Take one deep breath—most urges fade in just ten seconds."
)

@Composable
fun OpalBreathingShieldDialog(
    blockedApp: AppItem?,
    reason: String,
    isStrictLock: Boolean,
    snoozePassesRemaining: Int,
    isTimeLimitExpired: Boolean = false,
    requiredBreathingSeconds: Int = ShieldPolicyRules.BASE_BREATHING_SECONDS,
    cooldownRemainingMillis: Long = 0L,
    totalDailyPasses: Int = DEFAULT_DAILY_BREAK_PASSES,
    gemTier: FocusTier = FocusTier.INITIATE,
    gemGrowthLevel: Int = 5,
    isPowerSaveMode: Boolean = false,
    emergencyOverridesRemainingToday: Int = DEFAULT_DAILY_EMERGENCY_OVERRIDES,
    maxDailyEmergencyOverrides: Int = DEFAULT_DAILY_EMERGENCY_OVERRIDES,
    onStayFocused: () -> Unit,
    onTakeBreak: (Int, String) -> Unit,
    onEmergencyOverride: (String) -> Boolean = { false },
    modifier: Modifier = Modifier
) {
    Dialog(
        onDismissRequest = onStayFocused,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        FullScreenAppBlockerContent(
            blockedApp = blockedApp,
            reason = reason,
            isStrictLock = isStrictLock,
            snoozePassesRemaining = snoozePassesRemaining,
            isTimeLimitExpired = isTimeLimitExpired,
            requiredBreathingSeconds = requiredBreathingSeconds,
            cooldownRemainingMillis = cooldownRemainingMillis,
            totalDailyPasses = totalDailyPasses,
            gemTier = gemTier,
            gemGrowthLevel = gemGrowthLevel,
            isPowerSaveMode = isPowerSaveMode,
            emergencyOverridesRemainingToday = emergencyOverridesRemainingToday,
            maxDailyEmergencyOverrides = maxDailyEmergencyOverrides,
            onStayFocused = onStayFocused,
            onUnlockForMinutes = onTakeBreak,
            onEmergencyOverride = onEmergencyOverride,
            modifier = modifier.testTag("opal_breathing_shield_dialog")
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FullScreenAppBlockerContent(
    blockedApp: AppItem?,
    reason: String,
    isStrictLock: Boolean,
    snoozePassesRemaining: Int,
    isTimeLimitExpired: Boolean = false,
    requiredBreathingSeconds: Int = ShieldPolicyRules.BASE_BREATHING_SECONDS,
    cooldownRemainingMillis: Long = 0L,
    totalDailyPasses: Int = DEFAULT_DAILY_BREAK_PASSES,
    gemTier: FocusTier = FocusTier.INITIATE,
    gemGrowthLevel: Int = 5,
    isPowerSaveMode: Boolean = false,
    emergencyOverridesRemainingToday: Int = DEFAULT_DAILY_EMERGENCY_OVERRIDES,
    maxDailyEmergencyOverrides: Int = DEFAULT_DAILY_EMERGENCY_OVERRIDES,
    onStayFocused: () -> Unit,
    onUnlockForMinutes: (Int, String) -> Unit,
    onEmergencyOverride: (String) -> Boolean = { false },
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val presetMinutes = listOf(1, 2, 5, 10, 15, 30)
    var selectedUnlockMinutes by remember(blockedApp?.packageName, isTimeLimitExpired) {
        mutableIntStateOf(5)
    }
    var selectedPredefinedReason by remember(blockedApp?.packageName, isTimeLimitExpired) {
        mutableStateOf<String?>(null)
    }
    var customReasonText by remember(blockedApp?.packageName, isTimeLimitExpired) {
        mutableStateOf("")
    }
    var showSnoozeOptions by remember(blockedApp?.packageName, isTimeLimitExpired) {
        mutableStateOf(false)
    }

    var showEmergencyDrawer by remember(blockedApp?.packageName, isTimeLimitExpired) {
        mutableStateOf(false)
    }
    var selectedEmergencyChip by remember(blockedApp?.packageName, isTimeLimitExpired) {
        mutableStateOf<String?>(null)
    }
    var emergencyReasonText by remember(blockedApp?.packageName, isTimeLimitExpired) {
        mutableStateOf("")
    }
    var emergencyOverrideError by remember(blockedApp?.packageName, isTimeLimitExpired) {
        mutableStateOf<String?>(null)
    }
    var isHoldingEmergency by remember { mutableStateOf(false) }
    var emergencyHoldProgress by remember { mutableFloatStateOf(0f) }

    val safeRequiredSeconds = if (isStrictLock) 0 else requiredBreathingSeconds.coerceAtLeast(0)
    var breathingSecondsLeft by remember(blockedApp?.packageName, isTimeLimitExpired, safeRequiredSeconds) {
        mutableIntStateOf(safeRequiredSeconds)
    }
    var liveCooldownMillis by remember(blockedApp?.packageName, isTimeLimitExpired, cooldownRemainingMillis) {
        mutableLongStateOf(cooldownRemainingMillis.coerceAtLeast(0L))
    }

    LaunchedEffect(blockedApp?.packageName, isTimeLimitExpired, safeRequiredSeconds) {
        breathingSecondsLeft = safeRequiredSeconds
        while (breathingSecondsLeft > 0) {
            delay(1000L)
            breathingSecondsLeft = (breathingSecondsLeft - 1).coerceAtLeast(0)
        }
    }

    LaunchedEffect(blockedApp?.packageName, isTimeLimitExpired, cooldownRemainingMillis) {
        liveCooldownMillis = cooldownRemainingMillis.coerceAtLeast(0L)
        while (liveCooldownMillis > 0L) {
            delay(1000L)
            liveCooldownMillis = (liveCooldownMillis - 1000L).coerceAtLeast(0L)
        }
    }

    val effectiveReason = remember(selectedPredefinedReason, customReasonText) {
        when (selectedPredefinedReason) {
            null -> ""
            "Other" -> customReasonText.trim().ifEmpty { "Other" }
            else -> selectedPredefinedReason.orEmpty()
        }
    }
    val hasValidReason = selectedPredefinedReason != null
    val hasRemainingPass = snoozePassesRemaining > 0
    val isBreathingComplete = breathingSecondsLeft <= 0
    val isCooldownActive = liveCooldownMillis > 0L
    val canInputOptions = !isStrictLock && hasRemainingPass
    val canUnlockTemporarily = canInputOptions && hasValidReason && isBreathingComplete && !isCooldownActive

    val trimmedEmergencyReason = emergencyReasonText.trim()
    val hasValidEmergencyReason = trimmedEmergencyReason.length >= 4
    val canUseEmergencyOverride = emergencyOverridesRemainingToday > 0 &&
        hasValidEmergencyReason &&
        !blockedApp?.packageName.isNullOrBlank()

    LaunchedEffect(isHoldingEmergency, canUseEmergencyOverride) {
        if (!isHoldingEmergency || !canUseEmergencyOverride) {
            emergencyHoldProgress = 0f
            return@LaunchedEffect
        }
        var elapsed = 0L
        while (isHoldingEmergency && elapsed < BLOCKER_EMERGENCY_HOLD_DURATION_MS) {
            delay(BLOCKER_EMERGENCY_HOLD_TICK_MS)
            elapsed += BLOCKER_EMERGENCY_HOLD_TICK_MS
            emergencyHoldProgress = (elapsed.toFloat() / BLOCKER_EMERGENCY_HOLD_DURATION_MS.toFloat())
                .coerceIn(0f, 1f)
        }
        if (isHoldingEmergency && emergencyHoldProgress >= 1f) {
            isHoldingEmergency = false
            emergencyHoldProgress = 0f
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            val unlocked = onEmergencyOverride(trimmedEmergencyReason)
            if (!unlocked) {
                emergencyOverrideError = "Unable to apply emergency override. Check your daily cap or reason."
            }
        }
    }
    val appDisplayName = blockedApp?.appName ?: "Blocked App"

    val poeticPrompt = remember(blockedApp?.packageName) {
        val hash = abs((blockedApp?.packageName ?: "flowstate").hashCode())
        OPAL_POETIC_PROMPTS[hash % OPAL_POETIC_PROMPTS.size]
    }

    val isBreakExpiredReblock = isTimeLimitExpired && reason.contains("Unlock time expired", ignoreCase = true)

    val countdownTargetProgress = when {
        isCooldownActive -> {
            1f - (liveCooldownMillis.toFloat() / ShieldPolicyRules.POST_BREAK_COOLDOWN_MS.toFloat()).coerceIn(0f, 1f)
        }
        !isBreathingComplete && safeRequiredSeconds > 0 -> {
            1f - (breathingSecondsLeft.toFloat() / safeRequiredSeconds.toFloat()).coerceIn(0f, 1f)
        }
        else -> 1f
    }
    val animatedCountdownProgress by animateFloatAsState(
        targetValue = countdownTargetProgress,
        animationSpec = tween(durationMillis = 350),
        label = "shield_countdown_progress"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MonoPureBlack)
            .testTag("fullscreen_app_blocker_screen")
    ) {
        // Cosmic Starfield + Aurora Sanctuary Backdrop
        OpalAuroraBackdrop(
            isSessionActive = true,
            isPowerSaveMode = isPowerSaveMode
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Status Pill
                OpalGlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    elevated = true,
                    highlighted = hasRemainingPass && !isTimeLimitExpired && !isCooldownActive && !isStrictLock,
                    borderColor = when {
                        isStrictLock || isBreakExpiredReblock || (!hasRemainingPass && !isStrictLock) -> AccentCoral
                        isTimeLimitExpired || isCooldownActive -> AccentAmber
                        else -> null
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when {
                                isStrictLock -> Icons.Default.Lock
                                isTimeLimitExpired || isCooldownActive -> Icons.Default.Timer
                                else -> Icons.Default.Shield
                            },
                            contentDescription = "App Blocker Status",
                            tint = when {
                                isStrictLock || isBreakExpiredReblock || (!hasRemainingPass && !isStrictLock) -> AccentCoral
                                isTimeLimitExpired || isCooldownActive -> AccentAmber
                                else -> AccentTeal
                            },
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                isStrictLock -> "Strict Focus Curfew"
                                !hasRemainingPass -> "Daily break passes used"
                                isBreakExpiredReblock -> "Break Limit Ended"
                                isCooldownActive -> "Cooldown • ${ShieldPolicyRules.formatRemainingClock(liveCooldownMillis)}"
                                isTimeLimitExpired -> "Daily limit reached"
                                else -> "Flowstate Shield"
                            },
                            color = when {
                                isStrictLock || isBreakExpiredReblock || (!hasRemainingPass && !isStrictLock) -> AccentCoral
                                isTimeLimitExpired || isCooldownActive -> AccentAmber
                                else -> AccentTeal
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = EditorialSans,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Opal Pearl Pause-Gate Orb around the user's evolving Gem
                CosmicShieldGemStage(
                    secondsRemaining = breathingSecondsLeft,
                    totalSeconds = safeRequiredSeconds,
                    isStrictLock = isStrictLock,
                    hasRemainingPass = hasRemainingPass,
                    gemTier = gemTier,
                    gemGrowthLevel = gemGrowthLevel,
                    isPowerSaveMode = isPowerSaveMode
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = if (isStrictLock || !hasRemainingPass) "FOCUS LOCK ACTIVE" else "TAKE A DEEP BREATH",
                    color = AccentTeal,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = PrecisionMono,
                    letterSpacing = 1.3.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Blocked App Badge + Opal Pause Headline
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    AppPackageIcon(
                        packageName = blockedApp?.packageName,
                        appName = appDisplayName,
                        size = 40.dp,
                        cornerRadius = 12.dp,
                        badgeColor = if (isStrictLock || !hasRemainingPass) AccentCoral else AccentTeal,
                        showStatusDot = true
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "$appDisplayName is paused",
                            color = MonoPureWhite,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = BrandDisplay
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = reason,
                            color = MonoSilver,
                            fontSize = 13.sp,
                            fontFamily = EditorialSans
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Borderless Poetic Reflection Quote floating directly over the aurora stage
                Text(
                    text = "\"$poeticPrompt\"",
                    color = MonoSilver.copy(alpha = 0.92f),
                    fontSize = 14.sp,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Medium,
                    fontFamily = EditorialSans,
                    textAlign = TextAlign.Center,
                    lineHeight = 21.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Daily Break Passes Pips Strip
                OpalGlassSurface(
                    shape = RoundedCornerShape(14.dp),
                    elevated = true,
                    borderColor = if (hasRemainingPass) null else AccentCoral
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.HourglassBottom,
                                contentDescription = "Daily Break Passes",
                                tint = if (hasRemainingPass) AccentTeal else AccentCoral,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (hasRemainingPass) {
                                    "$snoozePassesRemaining / $totalDailyPasses DAILY BREAK PASSES LEFT"
                                } else {
                                    "0 / $totalDailyPasses PASSES LEFT • RESETS AT MIDNIGHT"
                                },
                                color = if (hasRemainingPass) MonoSilver else AccentCoral,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PrecisionMono,
                                modifier = Modifier.testTag("blocker_passes_remaining_text")
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.width(180.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            repeat(totalDailyPasses.coerceAtLeast(1)) { idx ->
                                val isRemaining = idx < snoozePassesRemaining
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(
                                            brush = if (isRemaining) {
                                                OpalPrismLinearBrush
                                            } else {
                                                Brush.horizontalGradient(listOf(MonoSurfaceHighlight, MonoSurfaceHighlight))
                                            }
                                        )
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Pure Full-Pill Opal Ivory CTA: Close App
                OpalPrimaryPillButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onStayFocused()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("shield_stay_focused_button"),
                    shape = CircleShape
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Close App",
                        tint = MonoPureBlack,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Close $appDisplayName",
                        color = MonoPureBlack,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = EditorialSans
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Subtle Frosted Take a Break Pill (expands break drawer cleanly)
                OpalSecondaryPillButton(
                    onClick = {
                        if (canInputOptions) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showSnoozeOptions = !showSnoozeOptions
                        }
                    },
                    enabled = canInputOptions,
                    highlighted = showSnoozeOptions,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shield_expand_snooze_button")
                ) {
                    Text(
                        text = when {
                            isStrictLock -> "Locked by Strict Mode"
                            !hasRemainingPass -> "0 / $totalDailyPasses Daily Passes Left"
                            isCooldownActive -> "Cooldown (${ShieldPolicyRules.formatRemainingClock(liveCooldownMillis)})"
                            showSnoozeOptions -> "Hide Break Options"
                            else -> "Take a Break"
                        },
                        color = if (canInputOptions) MonoSilver else MonoMuted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = EditorialSans
                    )
                    if (canInputOptions) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = if (showSnoozeOptions) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Toggle Break Options",
                            tint = MonoSilver,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Compact Break Chips + Live Countdown Bar Snooze Drawer
                AnimatedVisibility(
                    visible = showSnoozeOptions && canInputOptions,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OpalGlassSurface(
                            shape = RoundedCornerShape(20.dp),
                            elevated = true,
                            highlighted = hasValidReason,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Compact Duration Header + Precision +/- Steppers
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Break limit",
                                        color = MonoPureWhite,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = BrandDisplay
                                    )

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .heightIn(min = 38.dp)
                                                .opalSpringClickable(
                                                    enabled = canInputOptions && selectedUnlockMinutes > 1,
                                                    shape = RoundedCornerShape(9.dp)
                                                ) {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    selectedUnlockMinutes = (selectedUnlockMinutes - 1).coerceAtLeast(1)
                                                }
                                                .background(MonoPureBlack.copy(alpha = 0.72f), RoundedCornerShape(9.dp))
                                                .border(0.65.dp, MonoBorderHairline, RoundedCornerShape(9.dp))
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                                .testTag("blocker_duration_minus_button")
                                        ) {
                                            Text(
                                                text = "-1m",
                                                color = if (canInputOptions && selectedUnlockMinutes > 1) MonoPureWhite else MonoMuted,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = PrecisionMono
                                            )
                                        }

                                        Surface(
                                            color = AccentTealSoft,
                                            shape = RoundedCornerShape(9.dp),
                                            border = BorderStroke(0.65.dp, AccentTeal.copy(alpha = 0.50f))
                                        ) {
                                            Text(
                                                text = "$selectedUnlockMinutes MIN",
                                                color = AccentTeal,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Black,
                                                fontFamily = PrecisionMono,
                                                style = TextStyle(fontFeatureSettings = "tnum"),
                                                modifier = Modifier
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                                    .testTag("blocker_selected_minutes_text")
                                            )
                                        }

                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .heightIn(min = 38.dp)
                                                .opalSpringClickable(
                                                    enabled = canInputOptions && selectedUnlockMinutes < 60,
                                                    shape = RoundedCornerShape(9.dp)
                                                ) {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    selectedUnlockMinutes = (selectedUnlockMinutes + 1).coerceAtMost(60)
                                                }
                                                .background(MonoPureBlack.copy(alpha = 0.72f), RoundedCornerShape(9.dp))
                                                .border(0.65.dp, MonoBorderHairline, RoundedCornerShape(9.dp))
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                                .testTag("blocker_duration_plus_button")
                                        ) {
                                            Text(
                                                text = "+1m",
                                                color = if (canInputOptions && selectedUnlockMinutes < 60) MonoPureWhite else MonoMuted,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = PrecisionMono
                                            )
                                        }
                                    }
                                }

                                // Compact Quick Break Chips
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    presetMinutes.forEach { mins ->
                                        val isSelected = selectedUnlockMinutes == mins
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .heightIn(min = 40.dp)
                                                .opalSpringClickable(
                                                    enabled = canInputOptions,
                                                    shape = RoundedCornerShape(11.dp)
                                                ) {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    selectedUnlockMinutes = mins
                                                }
                                                .background(
                                                    color = if (isSelected) MonoPureWhite else OpalGlassCardElevated,
                                                    shape = RoundedCornerShape(11.dp)
                                                )
                                                .border(
                                                    width = if (isSelected) 0.85.dp else 0.65.dp,
                                                    brush = if (isSelected) OpalActiveBorderBrush else OpalSpecularBorderBrush,
                                                    shape = RoundedCornerShape(11.dp)
                                                )
                                                .padding(horizontal = 13.dp, vertical = 7.dp)
                                                .testTag("blocker_duration_chip_$mins")
                                        ) {
                                            Text(
                                                text = "${mins}m",
                                                color = if (isSelected) MonoPureBlack else MonoSilver,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Black,
                                                fontFamily = PrecisionMono
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(thickness = 0.6.dp, color = MonoBorderHairline)

                                // Compact Reason Chips
                                Text(
                                    text = "Intent for $appDisplayName",
                                    color = MonoSilver,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = EditorialSans
                                )

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    PREDEFINED_UNLOCK_REASONS.forEachIndexed { index, option ->
                                        val isSelected = selectedPredefinedReason == option
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .heightIn(min = 38.dp)
                                                .opalSpringClickable(
                                                    enabled = canInputOptions,
                                                    shape = RoundedCornerShape(11.dp)
                                                ) {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    selectedPredefinedReason = option
                                                }
                                                .background(
                                                    color = if (isSelected) AccentTealSoft else OpalGlassCardElevated,
                                                    shape = RoundedCornerShape(11.dp)
                                                )
                                                .border(
                                                    width = if (isSelected) 0.85.dp else 0.65.dp,
                                                    brush = if (isSelected) OpalActiveBorderBrush else OpalSpecularBorderBrush,
                                                    shape = RoundedCornerShape(11.dp)
                                                )
                                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                                .testTag("blocker_reason_chip_$index")
                                        ) {
                                            Text(
                                                text = option,
                                                color = if (isSelected) MonoPureWhite else MonoSilver,
                                                fontSize = 11.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                fontFamily = EditorialSans
                                            )
                                        }
                                    }
                                }

                                if (selectedPredefinedReason == "Other") {
                                    OutlinedTextField(
                                        value = customReasonText,
                                        onValueChange = { customReasonText = it },
                                        enabled = canInputOptions,
                                        singleLine = true,
                                        placeholder = {
                                            Text(
                                                "Optional: specify why you are opening it...",
                                                color = MonoDim,
                                                fontSize = 12.sp,
                                                fontFamily = EditorialSans
                                            )
                                        },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = AccentTeal,
                                            unfocusedBorderColor = MonoBorderHairline,
                                            focusedTextColor = MonoPureWhite,
                                            unfocusedTextColor = MonoPureWhite,
                                            cursorColor = AccentTeal
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("blocker_custom_reason_input")
                                    )
                                }

                                // Live Countdown Bar
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("shield_countdown_progress_bar")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = when {
                                                isCooldownActive -> "Post-break cooldown"
                                                !isBreathingComplete -> "Mindful breathing gate"
                                                else -> "Mindful gate complete"
                                            },
                                            color = when {
                                                isCooldownActive -> AccentAmber
                                                !isBreathingComplete -> MonoSilver
                                                else -> AccentTeal
                                            },
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = EditorialSans
                                        )
                                        Text(
                                            text = when {
                                                isCooldownActive -> ShieldPolicyRules.formatRemainingClock(liveCooldownMillis)
                                                !isBreathingComplete -> "${breathingSecondsLeft}s left"
                                                else -> "READY"
                                            },
                                            color = when {
                                                isCooldownActive -> AccentAmber
                                                !isBreathingComplete -> OpalMint
                                                else -> AccentTeal
                                            },
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black,
                                            fontFamily = PrecisionMono,
                                            style = TextStyle(fontFeatureSettings = "tnum")
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(MonoSurfaceHighlight)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(animatedCountdownProgress.coerceIn(0f, 1f))
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(
                                                    brush = if (isCooldownActive) {
                                                        Brush.horizontalGradient(listOf(AccentCoral, AccentAmber))
                                                    } else {
                                                        OpalPrismLinearBrush
                                                    }
                                                )
                                        )
                                    }
                                }
                            }
                        }

                        // Confirm Snooze Pass CTA
                        OutlinedButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onUnlockForMinutes(selectedUnlockMinutes, effectiveReason)
                            },
                            enabled = canUnlockTemporarily,
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (canUnlockTemporarily) AccentTealSoft else OpalGlassCardElevated,
                                contentColor = if (canUnlockTemporarily) MonoPureWhite else MonoMuted
                            ),
                            border = BorderStroke(
                                if (canUnlockTemporarily) 0.85.dp else 0.65.dp,
                                if (canUnlockTemporarily) OpalActiveBorderBrush else Brush.linearGradient(listOf(MonoBorderHairline, MonoBorderHairline))
                            ),
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("shield_snooze_pass_button")
                        ) {
                            Text(
                                text = when {
                                    isCooldownActive -> "COOLDOWN (${ShieldPolicyRules.formatRemainingClock(liveCooldownMillis)})"
                                    !isBreathingComplete -> "BREATHE TO UNLOCK (${breathingSecondsLeft}S)"
                                    !hasValidReason -> "SELECT A REASON ABOVE TO UNLOCK"
                                    else -> "USE PASS • UNLOCK FOR $selectedUnlockMinutes MIN"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = PrecisionMono,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Collapsible Manual Emergency Override (works even at 0 Day Passes)
                OpalSecondaryPillButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showEmergencyDrawer = !showEmergencyDrawer
                    },
                    highlighted = showEmergencyDrawer,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("blocker_emergency_toggle_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Emergency Override",
                        tint = AccentCoral,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = "Manual Emergency Override ($emergencyOverridesRemainingToday/$maxDailyEmergencyOverrides left today)",
                        color = if (emergencyOverridesRemainingToday > 0) MonoSilver else AccentCoral,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = EditorialSans,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (showEmergencyDrawer) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Toggle Emergency Override",
                        tint = MonoSilver,
                        modifier = Modifier.size(16.dp)
                    )
                }

                AnimatedVisibility(
                    visible = showEmergencyDrawer,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    OpalGlassSurface(
                        shape = RoundedCornerShape(20.dp),
                        elevated = true,
                        borderColor = AccentCoral,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (emergencyOverridesRemainingToday > 0) {
                                Text(
                                    text = "Need urgent access without a Day Pass? Enter a short reason (min 4 chars) and hold for 3 seconds to unlock $appDisplayName with no daily time limit.",
                                    color = MonoSilver,
                                    fontSize = 12.sp,
                                    fontFamily = EditorialSans,
                                    lineHeight = 17.sp
                                )

                                val emergencyOptions = remember { EMERGENCY_OVERRIDE_PRESET_REASONS + "Other" }
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    emergencyOptions.forEachIndexed { idx, option ->
                                        val isSelected = selectedEmergencyChip == option
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .heightIn(min = 38.dp)
                                                .opalSpringClickable(shape = RoundedCornerShape(10.dp)) {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    selectedEmergencyChip = option
                                                    emergencyOverrideError = null
                                                    if (option != "Other") {
                                                        emergencyReasonText = option
                                                    } else if (emergencyReasonText in EMERGENCY_OVERRIDE_PRESET_REASONS) {
                                                        emergencyReasonText = ""
                                                    }
                                                }
                                                .background(
                                                    color = if (isSelected) AccentCoralSoft else OpalGlassCardElevated,
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                                .border(
                                                    width = if (isSelected) 0.85.dp else 0.65.dp,
                                                    brush = if (isSelected) {
                                                        Brush.linearGradient(listOf(AccentCoral, AccentAmber))
                                                    } else {
                                                        OpalSpecularBorderBrush
                                                    },
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                                .padding(horizontal = 11.dp, vertical = 7.dp)
                                                .testTag("blocker_emergency_reason_chip_$idx")
                                        ) {
                                            Text(
                                                text = option,
                                                color = if (isSelected) MonoPureWhite else MonoSilver,
                                                fontSize = 11.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                fontFamily = EditorialSans
                                            )
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = emergencyReasonText,
                                    onValueChange = {
                                        emergencyReasonText = it
                                        emergencyOverrideError = null
                                    },
                                    singleLine = true,
                                    placeholder = {
                                        Text(
                                            text = "Emergency reason (min 4 characters)...",
                                            color = MonoDim,
                                            fontSize = 12.sp,
                                            fontFamily = EditorialSans
                                        )
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = AccentCoral,
                                        unfocusedBorderColor = MonoBorderHairline,
                                        focusedTextColor = MonoPureWhite,
                                        unfocusedTextColor = MonoPureWhite,
                                        cursorColor = AccentCoral
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("blocker_emergency_reason_input")
                                )

                                if (!emergencyOverrideError.isNullOrBlank()) {
                                    Text(
                                        text = emergencyOverrideError.orEmpty(),
                                        color = AccentCoral,
                                        fontSize = 11.sp,
                                        fontFamily = EditorialSans
                                    )
                                }

                                val holdSecondsLeft = (((1f - emergencyHoldProgress) * 3f) + 0.99f)
                                    .toInt()
                                    .coerceIn(1, 3)

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (canUseEmergencyOverride) AccentCoralSoft else MonoSurfaceHighlight
                                        )
                                        .border(
                                            width = 0.85.dp,
                                            color = if (canUseEmergencyOverride) {
                                                AccentCoral.copy(alpha = 0.65f)
                                            } else {
                                                MonoBorderHairline
                                            },
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .semantics {
                                            contentDescription = "Hold 3 seconds to confirm emergency override"
                                        }
                                        .pointerInput(canUseEmergencyOverride) {
                                            if (!canUseEmergencyOverride) return@pointerInput
                                            detectTapGestures(
                                                onPress = {
                                                    isHoldingEmergency = true
                                                    try {
                                                        tryAwaitRelease()
                                                    } finally {
                                                        isHoldingEmergency = false
                                                    }
                                                }
                                            )
                                        }
                                        .testTag("blocker_emergency_hold_button")
                                ) {
                                    if (emergencyHoldProgress > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.CenterStart)
                                                .fillMaxHeight()
                                                .fillMaxWidth(emergencyHoldProgress.coerceIn(0f, 1f))
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(AccentCoral, AccentAmber)
                                                    )
                                                )
                                        )
                                    }
                                    Text(
                                        text = when {
                                            !hasValidEmergencyReason -> "Enter a short reason (4+ chars) to unlock"
                                            isHoldingEmergency -> "Keep Holding (${holdSecondsLeft}s)..."
                                            else -> "Hold 3s to Emergency Unlock"
                                        },
                                        color = if (canUseEmergencyOverride) MonoPureWhite else MonoMuted,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = EditorialSans
                                    )
                                }
                            } else {
                                Text(
                                    text = "Daily emergency override limit reached (0 / $maxDailyEmergencyOverrides left today). Resets at midnight.",
                                    color = AccentCoral,
                                    fontSize = 12.sp,
                                    fontFamily = EditorialSans,
                                    lineHeight = 18.sp,
                                    modifier = Modifier.testTag("blocker_emergency_limit_reached_text")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CosmicShieldGemStage(
    secondsRemaining: Int,
    totalSeconds: Int,
    isStrictLock: Boolean,
    hasRemainingPass: Boolean,
    gemTier: FocusTier = FocusTier.INITIATE,
    gemGrowthLevel: Int = 5,
    isPowerSaveMode: Boolean = false
) {
    val gemPalette = remember(gemTier) { gemPaletteFor(gemTier) }
    val breathState: androidx.compose.runtime.State<Float>?
    val orbitalSpinState: androidx.compose.runtime.State<Float>?
    if (!isPowerSaveMode) {
        val infiniteTransition = rememberInfiniteTransition(label = "cosmic_shield_gem_stage")
        breathState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(3600, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "breath_phase"
        )
        orbitalSpinState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "breath_spin"
        )
    } else {
        breathState = null
        orbitalSpinState = null
    }

    val elapsed = (totalSeconds - secondsRemaining).coerceAtLeast(0)
    val cyclePos = elapsed % 12
    val phaseLabel = when {
        isStrictLock -> "STRICT"
        !hasRemainingPass -> "LOCKED"
        secondsRemaining <= 0 -> "READY"
        else -> {
            when (cyclePos) {
                in 0..3 -> "INHALE"
                in 4..6 -> "HOLD"
                else -> "EXHALE"
            }
        }
    }

    // Smooth target synchronized to 4s INHALE (expand) / 3s HOLD (luminous steady) / 5s EXHALE (contract)
    val targetBreathExpansion = when {
        isStrictLock || !hasRemainingPass -> 0.80f
        secondsRemaining <= 0 -> 1.0f
        cyclePos in 0..3 -> 0.78f + ((cyclePos + 1) / 4f) * 0.30f
        cyclePos in 4..6 -> 1.08f
        else -> 1.08f - ((cyclePos - 6) / 5f) * 0.30f
    }
    val smoothOrbExpansion by animateFloatAsState(
        targetValue = targetBreathExpansion,
        animationSpec = tween(durationMillis = 880, easing = EaseInOutSine),
        label = "pearl_pause_orb_expansion"
    )

    val isLockedOrExhausted = isStrictLock || !hasRemainingPass
    val primaryGlow = if (isLockedOrExhausted) AccentCoral else gemPalette.primary
    val secondaryGlow = if (isLockedOrExhausted) AccentAmber else OpalViolet

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.testTag("breathing_shield_orb")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(184.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val breathPhase = breathState?.value ?: 0.5f
                val orbitalDeg = orbitalSpinState?.value ?: 0f
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxR = size.minDimension / 2f
                val expansion = smoothOrbExpansion

                // Concentric luminous Pearl Pause-Gate Orb aura
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            MonoPureWhite.copy(alpha = 0.24f + 0.08f * breathPhase),
                            primaryGlow.copy(alpha = 0.22f + 0.08f * breathPhase),
                            secondaryGlow.copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = maxR * 0.92f * expansion
                    ),
                    radius = maxR * 0.92f * expansion,
                    center = center
                )

                // Outer breathing pearl ripple ring
                drawCircle(
                    color = MonoPureWhite.copy(alpha = 0.22f + 0.14f * (expansion - 0.78f)),
                    radius = maxR * 0.84f * expansion,
                    center = center,
                    style = Stroke(width = 0.85.dp.toPx())
                )

                // Middle iridescent pearl-aurora ring
                drawCircle(
                    color = primaryGlow.copy(alpha = 0.42f),
                    radius = maxR * 0.72f * (0.94f + 0.06f * expansion),
                    center = center,
                    style = Stroke(width = 1.1.dp.toPx())
                )

                rotate(degrees = orbitalDeg, pivot = center) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            0.0f to MonoPureWhite.copy(alpha = 0.88f),
                            0.32f to primaryGlow.copy(alpha = 0.82f),
                            0.66f to secondaryGlow.copy(alpha = 0.74f),
                            0.88f to OpalMint.copy(alpha = 0.70f),
                            1.0f to MonoPureWhite.copy(alpha = 0.88f),
                            center = center
                        ),
                        radius = maxR * 0.62f,
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            OpalFocusGemVisual(
                isSessionActive = !isLockedOrExhausted,
                isPowerSaveMode = isPowerSaveMode,
                size = 120.dp,
                showPedestal = false,
                tier = gemTier,
                growthLevel = gemGrowthLevel
            )
        }

        if (!isStrictLock && hasRemainingPass && secondsRemaining > 0) {
            Surface(
                color = MonoSurfaceElevated,
                shape = CircleShape,
                border = BorderStroke(0.55.dp, OpalActiveBorderBrush)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "$phaseLabel • ",
                        color = MonoSilver,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PrecisionMono,
                        letterSpacing = 1.0.sp
                    )
                    Text(
                        text = "${secondsRemaining}s",
                        color = MonoPureWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono,
                        modifier = Modifier.testTag("breathing_countdown_text")
                    )
                }
            }
        }
    }
}

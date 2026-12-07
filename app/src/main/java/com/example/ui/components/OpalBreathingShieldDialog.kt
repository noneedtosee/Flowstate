package com.example.ui.components

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AppItem
import com.example.model.DEFAULT_DAILY_BREAK_PASSES
import com.example.model.PREDEFINED_UNLOCK_REASONS
import com.example.model.ShieldPolicyRules
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberSoft
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentCoralSoft
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoBorderHairline
import com.example.ui.theme.MonoBorderStrong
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
    isPowerSaveMode: Boolean = false,
    onStayFocused: () -> Unit,
    onTakeBreak: (Int, String) -> Unit,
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
            isPowerSaveMode = isPowerSaveMode,
            onStayFocused = onStayFocused,
            onUnlockForMinutes = onTakeBreak,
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
    isPowerSaveMode: Boolean = false,
    onStayFocused: () -> Unit,
    onUnlockForMinutes: (Int, String) -> Unit,
    modifier: Modifier = Modifier
) {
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
    val appDisplayName = blockedApp?.appName ?: "Blocked App"

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MonoPureBlack)
            .testTag("fullscreen_app_blocker_screen")
    ) {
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
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Status Pill
                OpalGlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    elevated = true,
                    highlighted = hasRemainingPass && !isTimeLimitExpired && !isCooldownActive,
                    borderColor = when {
                        !hasRemainingPass && !isStrictLock -> AccentCoral
                        isTimeLimitExpired || isCooldownActive -> AccentAmber
                        else -> null
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isTimeLimitExpired || isCooldownActive) Icons.Default.Timer else Icons.Default.Shield,
                            contentDescription = "App Blocker Status",
                            tint = when {
                                !hasRemainingPass && !isStrictLock -> AccentCoral
                                isTimeLimitExpired || isCooldownActive -> AccentAmber
                                else -> AccentTeal
                            },
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                !hasRemainingPass && !isStrictLock -> "DAILY BREAK PASSES EXHAUSTED"
                                isCooldownActive -> "REPEAT COOLDOWN // ${ShieldPolicyRules.formatRemainingClock(liveCooldownMillis)}"
                                isTimeLimitExpired -> "TIME LIMIT EXPIRED // RE-BLOCKED"
                                else -> "FLOWSTATE SHIELD // APP BLOCKED"
                            },
                            color = when {
                                !hasRemainingPass && !isStrictLock -> AccentCoral
                                isTimeLimitExpired || isCooldownActive -> AccentAmber
                                else -> AccentTeal
                            },
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono,
                            letterSpacing = 1.1.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = appDisplayName,
                    color = MonoPureWhite,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = EditorialSans,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = reason,
                    color = MonoSilver,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = EditorialSans,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Guided Breathing Opal Gem & Aurora Rings
                BreathingShieldOrb(
                    secondsRemaining = breathingSecondsLeft,
                    totalSeconds = safeRequiredSeconds,
                    isStrictLock = isStrictLock,
                    hasRemainingPass = hasRemainingPass,
                    isPowerSaveMode = isPowerSaveMode
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Pass Count Pill + 6 Iridescent Pass Pips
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

                Spacer(modifier = Modifier.height(14.dp))

                // 1. Predefined Reason Selector Card
                OpalGlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    highlighted = hasValidReason,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column {
                            Text(
                                text = "STEP 1 // LOG REASON",
                                color = MonoMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PrecisionMono,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Why are you opening $appDisplayName?",
                                color = MonoPureWhite,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = EditorialSans
                            )
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PREDEFINED_UNLOCK_REASONS.forEachIndexed { index, option ->
                                val isSelected = selectedPredefinedReason == option
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .heightIn(min = 42.dp)
                                        .opalSpringClickable(
                                            enabled = canInputOptions,
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            selectedPredefinedReason = option
                                        }
                                        .background(
                                            color = if (isSelected) AccentTealSoft else OpalGlassCardElevated,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .border(
                                            width = if (isSelected) 0.95.dp else 0.75.dp,
                                            brush = if (isSelected) OpalActiveBorderBrush else OpalSpecularBorderBrush,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .padding(horizontal = 13.dp, vertical = 9.dp)
                                        .testTag("blocker_reason_chip_$index")
                                ) {
                                    Text(
                                        text = option,
                                        color = if (isSelected) MonoPureWhite else MonoSilver,
                                        fontSize = 12.sp,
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
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 2. Ask How Long to Unlock Section
                OpalGlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "STEP 2 // TIME LIMIT",
                                    color = MonoMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = PrecisionMono,
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "How much time to unlock?",
                                    color = MonoPureWhite,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = EditorialSans
                                )
                            }

                            Surface(
                                color = AccentTealSoft,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(0.7.dp, AccentTeal.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "$selectedUnlockMinutes MIN",
                                    color = AccentTeal,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = PrecisionMono,
                                    modifier = Modifier
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                        .testTag("blocker_selected_minutes_text")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            presetMinutes.forEach { mins ->
                                val isSelected = selectedUnlockMinutes == mins
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .opalSpringClickable(
                                            enabled = canInputOptions,
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            selectedUnlockMinutes = mins
                                        }
                                        .background(
                                            color = if (isSelected) MonoPureWhite else OpalGlassCardElevated,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .border(
                                            width = if (isSelected) 0.9.dp else 0.75.dp,
                                            brush = if (isSelected) OpalActiveBorderBrush else OpalSpecularBorderBrush,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                        .testTag("blocker_duration_chip_$mins")
                                ) {
                                    Text(
                                        text = "${mins}M",
                                        color = if (isSelected) MonoPureBlack else MonoSilver,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        fontFamily = PrecisionMono
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .opalSpringClickable(
                                        enabled = canInputOptions && selectedUnlockMinutes > 1,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        selectedUnlockMinutes = (selectedUnlockMinutes - 1).coerceAtLeast(1)
                                    }
                                    .background(MonoPureBlack.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                                    .border(0.8.dp, MonoBorderHairline, RoundedCornerShape(10.dp))
                                    .testTag("blocker_duration_minus_button")
                            ) {
                                Text(
                                    text = "- 1 MIN",
                                    color = if (canInputOptions && selectedUnlockMinutes > 1) MonoPureWhite else MonoMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = PrecisionMono
                                )
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .opalSpringClickable(
                                        enabled = canInputOptions && selectedUnlockMinutes < 60,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        selectedUnlockMinutes = (selectedUnlockMinutes + 1).coerceAtMost(60)
                                    }
                                    .background(MonoPureBlack.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                                    .border(0.8.dp, MonoBorderHairline, RoundedCornerShape(10.dp))
                                    .testTag("blocker_duration_plus_button")
                            ) {
                                Text(
                                    text = "+ 1 MIN",
                                    color = if (canInputOptions && selectedUnlockMinutes < 60) MonoPureWhite else MonoMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = PrecisionMono
                                )
                            }
                        }

                        Text(
                            text = when {
                                isStrictLock -> "Strict Lock is active — temporary unlock is disabled for this session/routine."
                                !hasRemainingPass -> "You have used all $totalDailyPasses daily break passes today. Stay focused to earn bonus points."
                                isCooldownActive -> "Cooldown active (${ShieldPolicyRules.formatRemainingClock(liveCooldownMillis)}) after your last break expired."
                                safeRequiredSeconds > ShieldPolicyRules.BASE_BREATHING_SECONDS ->
                                    "Repeat-unlock mindful pause (${safeRequiredSeconds}s). After $selectedUnlockMinutes min, $appDisplayName re-blocks automatically."
                                else ->
                                    "Reason is logged to Stats. After $selectedUnlockMinutes min, $appDisplayName re-blocks automatically."
                            },
                            color = if (!hasRemainingPass && !isStrictLock) AccentCoral else MonoMuted,
                            fontSize = 11.sp,
                            fontFamily = EditorialSans,
                            lineHeight = 16.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                OpalPrimaryPillButton(
                    onClick = onStayFocused,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("shield_stay_focused_button"),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Stay Focused",
                        tint = MonoPureBlack,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "STAY FOCUSED (+15 PTS)",
                        color = MonoPureBlack,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = { onUnlockForMinutes(selectedUnlockMinutes, effectiveReason) },
                    enabled = canUnlockTemporarily,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = OpalGlassCardElevated,
                        contentColor = if (canUnlockTemporarily) MonoPureWhite else MonoMuted
                    ),
                    border = BorderStroke(
                        0.9.dp,
                        if (canUnlockTemporarily) OpalActiveBorderBrush else Brush.linearGradient(listOf(MonoBorderHairline, MonoBorderHairline))
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("shield_snooze_pass_button")
                ) {
                    Text(
                        text = when {
                            isStrictLock -> "LOCKED BY STRICT MODE"
                            !hasRemainingPass -> "0 / $totalDailyPasses DAILY PASSES LEFT"
                            isCooldownActive -> "COOLDOWN (${ShieldPolicyRules.formatRemainingClock(liveCooldownMillis)})"
                            !isBreathingComplete -> "BREATHE TO UNLOCK (${breathingSecondsLeft}S)"
                            !hasValidReason -> "SELECT A REASON ABOVE TO UNLOCK"
                            else -> "USE PASS • UNLOCK FOR $selectedUnlockMinutes MIN"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono
                    )
                }
            }
        }
    }
}

@Composable
private fun BreathingShieldOrb(
    secondsRemaining: Int,
    totalSeconds: Int,
    isStrictLock: Boolean,
    hasRemainingPass: Boolean,
    isPowerSaveMode: Boolean = false
) {
    val breathState: androidx.compose.runtime.State<Float>?
    val orbitalSpinState: androidx.compose.runtime.State<Float>?
    if (!isPowerSaveMode) {
        val infiniteTransition = rememberInfiniteTransition(label = "breathing_opal_orb")
        breathState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(3400, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "breath_phase"
        )
        orbitalSpinState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(14000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "breath_spin"
        )
    } else {
        breathState = null
        orbitalSpinState = null
    }

    val phaseLabel = when {
        isStrictLock -> "STRICT"
        !hasRemainingPass -> "LOCKED"
        secondsRemaining <= 0 -> "READY"
        else -> {
            val elapsed = (totalSeconds - secondsRemaining).coerceAtLeast(0)
            when ((elapsed % 12)) {
                in 0..3 -> "INHALE"
                in 4..6 -> "HOLD"
                else -> "EXHALE"
            }
        }
    }

    val isLockedOrExhausted = isStrictLock || !hasRemainingPass
    val primaryGlow = if (isLockedOrExhausted) AccentCoral else AccentTeal
    val secondaryGlow = if (isLockedOrExhausted) AccentAmber else OpalViolet

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(144.dp)
            .testTag("breathing_shield_orb")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val breathPhase = breathState?.value ?: 0.5f
            val orbitalDeg = orbitalSpinState?.value ?: 0f
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension / 2f

            // Concentric breathing aurora wash
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.30f + 0.16f * breathPhase),
                        secondaryGlow.copy(alpha = 0.16f + 0.08f * breathPhase),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxR * (0.76f + 0.24f * breathPhase)
                ),
                radius = maxR * (0.76f + 0.24f * breathPhase),
                center = center
            )

            // Expanding outer ripple ring
            drawCircle(
                color = primaryGlow.copy(alpha = 0.42f * (1f - breathPhase * 0.55f)),
                radius = maxR * (0.64f + 0.24f * breathPhase),
                center = center,
                style = Stroke(width = 1.4.dp.toPx())
            )

            // Rotating iridescent halo ring
            rotate(degrees = orbitalDeg, pivot = center) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        0.0f to primaryGlow,
                        0.32f to MonoPureWhite.copy(alpha = 0.85f),
                        0.66f to secondaryGlow,
                        0.88f to OpalMint,
                        1.0f to primaryGlow,
                        center = center
                    ),
                    radius = maxR * 0.66f,
                    center = center,
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        Box(
            modifier = Modifier
                .size(94.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(OpalGlassCardElevated, MonoSurfaceElevated, MonoPureBlack)
                    )
                )
                .border(
                    width = 1.1.dp,
                    brush = if (isLockedOrExhausted) {
                        Brush.linearGradient(listOf(AccentCoral, AccentCoral.copy(alpha = 0.5f)))
                    } else {
                        OpalActiveBorderBrush
                    },
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (!isStrictLock && hasRemainingPass && secondsRemaining > 0) {
                    Text(
                        text = "${secondsRemaining}s",
                        color = OpalMint,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono,
                        modifier = Modifier.testTag("breathing_countdown_text")
                    )
                    Text(
                        text = phaseLabel,
                        color = MonoSilver,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PrecisionMono,
                        letterSpacing = 1.1.sp
                    )
                } else {
                    Icon(
                        imageVector = if (isLockedOrExhausted) Icons.Default.Lock else Icons.Default.CheckCircle,
                        contentDescription = phaseLabel,
                        tint = primaryGlow,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = phaseLabel,
                        color = MonoPureWhite,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono,
                        letterSpacing = 1.1.sp
                    )
                }
            }
        }
    }
}

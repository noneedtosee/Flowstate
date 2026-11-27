package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AppItem
import com.example.model.PREDEFINED_UNLOCK_REASONS
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberSoft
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
import com.example.ui.theme.MonoSurface
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.PrecisionMono

@Composable
fun OpalBreathingShieldDialog(
    blockedApp: AppItem?,
    reason: String,
    isStrictLock: Boolean,
    snoozePassesRemaining: Int,
    isTimeLimitExpired: Boolean = false,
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

    val effectiveReason = remember(selectedPredefinedReason, customReasonText) {
        when (selectedPredefinedReason) {
            null -> ""
            "Other" -> customReasonText.trim().ifEmpty { "Other" }
            else -> selectedPredefinedReason.orEmpty()
        }
    }
    val hasValidReason = selectedPredefinedReason != null
    val canUnlockTemporarily = !isStrictLock && hasValidReason
    val appDisplayName = blockedApp?.appName ?: "Blocked App"

    Surface(
        color = MonoPureBlack,
        modifier = modifier
            .fillMaxSize()
            .testTag("fullscreen_app_blocker_screen")
    ) {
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
                Surface(
                    color = if (isTimeLimitExpired) AccentAmberSoft else AccentTealSoft,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(
                        0.8.dp,
                        if (isTimeLimitExpired) AccentAmber.copy(alpha = 0.65f) else AccentTeal.copy(alpha = 0.6f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isTimeLimitExpired) Icons.Default.Timer else Icons.Default.Shield,
                            contentDescription = "App Blocker Status",
                            tint = if (isTimeLimitExpired) AccentAmber else AccentTeal,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isTimeLimitExpired) {
                                "TIME LIMIT EXPIRED // RE-BLOCKED"
                            } else {
                                "FLOWSTATE SHIELD // APP BLOCKED"
                            },
                            color = if (isTimeLimitExpired) AccentAmber else AccentTeal,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono,
                            letterSpacing = 1.1.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = appDisplayName,
                    color = MonoPureWhite,
                    fontSize = 26.sp,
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

                Spacer(modifier = Modifier.height(18.dp))

                // Subtle Teal-Halo Breathing Ring (isolated from parent recomposition)
                BreathingShieldOrb()

                Spacer(modifier = Modifier.height(18.dp))

                // 1. Predefined Reason Selector Card
                Surface(
                    color = MonoSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(
                        0.8.dp,
                        if (hasValidReason) AccentTeal.copy(alpha = 0.7f) else MonoBorderHairline
                    ),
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
                                Surface(
                                    color = if (isSelected) AccentTeal else MonoSurfaceElevated,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        0.8.dp,
                                        if (isSelected) AccentTeal else MonoBorderHairline
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 42.dp)
                                        .clickable(enabled = !isStrictLock) {
                                            selectedPredefinedReason = option
                                        }
                                        .testTag("blocker_reason_chip_$index")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
                                    ) {
                                        Text(
                                            text = option,
                                            color = if (isSelected) MonoPureBlack else MonoSilver,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            fontFamily = EditorialSans
                                        )
                                    }
                                }
                            }
                        }

                        if (selectedPredefinedReason == "Other") {
                            OutlinedTextField(
                                value = customReasonText,
                                onValueChange = { customReasonText = it },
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
                Surface(
                    color = MonoSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(0.8.dp, MonoBorderHairline),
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
                                Surface(
                                    color = if (isSelected) AccentTeal else MonoSurfaceElevated,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        0.8.dp,
                                        if (isSelected) AccentTeal else MonoBorderHairline
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clickable(enabled = !isStrictLock) {
                                            selectedUnlockMinutes = mins
                                        }
                                        .testTag("blocker_duration_chip_$mins")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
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
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = MonoPureBlack,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(0.8.dp, MonoBorderHairline),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clickable(enabled = !isStrictLock && selectedUnlockMinutes > 1) {
                                        selectedUnlockMinutes = (selectedUnlockMinutes - 1).coerceAtLeast(1)
                                    }
                                    .testTag("blocker_duration_minus_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "- 1 MIN",
                                        color = if (selectedUnlockMinutes > 1) MonoPureWhite else MonoMuted,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = PrecisionMono
                                    )
                                }
                            }

                            Surface(
                                color = MonoPureBlack,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(0.8.dp, MonoBorderHairline),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clickable(enabled = !isStrictLock && selectedUnlockMinutes < 60) {
                                        selectedUnlockMinutes = (selectedUnlockMinutes + 1).coerceAtMost(60)
                                    }
                                    .testTag("blocker_duration_plus_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "+ 1 MIN",
                                        color = if (selectedUnlockMinutes < 60) MonoPureWhite else MonoMuted,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = PrecisionMono
                                    )
                                }
                            }
                        }

                        Text(
                            text = if (isStrictLock) {
                                "Strict Lock is active — temporary unlock is disabled for this session/routine."
                            } else {
                                "Reason is logged to Stats. After $selectedUnlockMinutes min, $appDisplayName re-blocks automatically. ($snoozePassesRemaining passes)"
                            },
                            color = MonoMuted,
                            fontSize = 11.sp,
                            fontFamily = EditorialSans,
                            lineHeight = 16.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = onStayFocused,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentTeal,
                        contentColor = MonoPureBlack
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("shield_stay_focused_button")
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
                        contentColor = if (canUnlockTemporarily) MonoPureWhite else MonoMuted
                    ),
                    border = BorderStroke(
                        0.9.dp,
                        if (canUnlockTemporarily) MonoBorderStrong else MonoBorderHairline
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("shield_snooze_pass_button")
                ) {
                    Text(
                        text = when {
                            isStrictLock -> "LOCKED BY STRICT MODE"
                            !hasValidReason -> "SELECT A REASON ABOVE TO UNLOCK"
                            else -> "UNLOCK FOR $selectedUnlockMinutes MIN"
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
private fun BreathingShieldOrb() {
    val infiniteTransition = rememberInfiniteTransition(label = "breathing")
    val breathScale by infiniteTransition.animateFloat(
        initialValue = 0.84f,
        targetValue = 1.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_scale"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(126.dp)
    ) {
        Box(
            modifier = Modifier
                .size(104.dp)
                .graphicsLayer {
                    scaleX = breathScale
                    scaleY = breathScale
                }
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(AccentTeal.copy(alpha = 0.28f), Color.Transparent)
                    )
                )
        )

        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(MonoSurfaceElevated, MonoPureBlack)
                    )
                )
                .border(1.4.dp, AccentTeal.copy(alpha = 0.78f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Locked",
                    tint = AccentTeal,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "BLOCKED",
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

package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DEFAULT_DAILY_SCROLL_PASSES
import com.example.model.DEFAULT_SCROLL_PASS_MINUTES
import com.example.model.SCROLL_GATE_PRESET_REASONS
import com.example.model.SCROLL_PASS_MAX_MINUTES
import com.example.model.SCROLL_PASS_MIN_MINUTES
import com.example.model.SCROLL_PASS_PRESET_MINUTES
import com.example.model.generateBreakMathQuestion
import com.example.model.requiredBreakMathQuestions
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentCoralSoft
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.BrandDisplay
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoBorderHairline
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.OpalActiveBorderBrush
import com.example.ui.theme.OpalGlassCardElevated
import com.example.ui.theme.OpalMint
import com.example.ui.theme.PrecisionMono

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YouTubeShortsScrollGateScreen(
    scrollPassesRemaining: Int,
    totalDailyScrollPasses: Int = DEFAULT_DAILY_SCROLL_PASSES,
    onBackToYouTube: () -> Unit,
    onUnlockScrollPass: (minutes: Int, reason: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val hasRemainingPass = scrollPassesRemaining > 0

    var selectedMinutes by remember { mutableIntStateOf(DEFAULT_SCROLL_PASS_MINUTES) }
    var selectedReason by remember { mutableStateOf<String?>(null) }

    val requiredMathQuestions = remember(selectedMinutes) {
        requiredBreakMathQuestions(selectedMinutes)
    }
    var solvedMathCount by remember { mutableIntStateOf(0) }
    var currentMathQuestion by remember {
        mutableStateOf(generateBreakMathQuestion(DEFAULT_SCROLL_PASS_MINUTES, questionIndex = 0))
    }
    var mathAnswerInput by remember { mutableStateOf("") }
    var mathErrorMessage by remember { mutableStateOf<String?>(null) }

    // Reset math progress cleanly if the user changes duration into a new tier
    LaunchedEffect(requiredMathQuestions) {
        if (solvedMathCount >= requiredMathQuestions && requiredMathQuestions > 0) {
            // Keep cleared only if no stricter tier was picked
            solvedMathCount = solvedMathCount.coerceAtMost(requiredMathQuestions)
        } else {
            solvedMathCount = 0
            mathAnswerInput = ""
            mathErrorMessage = null
            currentMathQuestion = generateBreakMathQuestion(selectedMinutes, questionIndex = 0)
        }
    }

    val isMathSolved = solvedMathCount >= requiredMathQuestions
    val canUnlock = hasRemainingPass && selectedReason != null && isMathSolved

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(MonoPureBlack, MonoSurfaceElevated.copy(alpha = 0.32f), MonoPureBlack)
                )
            )
            .safeDrawingPadding()
            .testTag("scroll_gate_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Status Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = AccentCoralSoft,
                    shape = CircleShape,
                    border = BorderStroke(0.65.dp, AccentCoral.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayCircleOutline,
                            contentDescription = "YouTube Shorts Shielded",
                            tint = AccentCoral,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "SCROLL GATE",
                            color = AccentCoral,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Surface(
                    color = if (hasRemainingPass) AccentTealSoft else AccentCoralSoft,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        0.65.dp,
                        (if (hasRemainingPass) AccentTeal else AccentCoral).copy(alpha = 0.55f)
                    )
                ) {
                    Text(
                        text = "$scrollPassesRemaining / $totalDailyScrollPasses PASSES",
                        color = if (hasRemainingPass) AccentTeal else AccentCoral,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono,
                        maxLines = 1,
                        softWrap = false,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("scroll_gate_passes_badge")
                    )
                }
            }

            // Headline
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (hasRemainingPass) {
                        "Shorts is paused"
                    } else {
                        "Out of Scroll Passes today"
                    },
                    color = MonoPureWhite,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = BrandDisplay,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (hasRemainingPass) {
                        "Regular YouTube videos stay free to watch. Head back now to keep your Scroll Pass, or unlock a timed break below."
                    } else {
                        "You've used all $totalDailyScrollPasses Scroll Passes for today. They reset at midnight."
                    },
                    color = MonoSilver,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontFamily = EditorialSans,
                    textAlign = TextAlign.Center
                )
            }

            // Primary Stay-Focused Action: Back to YouTube
            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onBackToYouTube()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = OpalMint,
                    contentColor = MonoPureBlack
                ),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("scroll_gate_back_to_youtube_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Back to YouTube",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = EditorialSans,
                    maxLines = 1,
                    softWrap = false
                )
            }

            // Scroll Pass Unlock Card (disabled/read-only when 0 passes remain)
            OpalGlassSurface(
                shape = RoundedCornerShape(22.dp),
                elevated = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("scroll_gate_unlock_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!hasRemainingPass) {
                        Text(
                            text = "No Scroll Passes left today. Emergency Override is disabled on Shorts—enjoy regular YouTube videos or come back tomorrow.",
                            color = MonoSilver,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            fontFamily = EditorialSans,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                        )
                    } else {
                        // Duration Header + Stepper (1..20 min)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Scroll Pass limit",
                                    color = MonoPureWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = EditorialSans
                                )
                                Text(
                                    text = "Auto re-shields when time hits zero",
                                    color = MonoMuted,
                                    fontSize = 11.sp,
                                    fontFamily = EditorialSans
                                )
                            }
                            Surface(
                                color = OpalGlassCardElevated,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(0.65.dp, AccentAmber.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "$selectedMinutes MIN",
                                    color = AccentAmber,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = PrecisionMono,
                                    maxLines = 1,
                                    softWrap = false,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    modifier = Modifier
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                        .testTag("scroll_gate_minutes_badge")
                                )
                            }
                        }

                        // Balanced -1m / +1m row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedMinutes = (selectedMinutes - 1).coerceAtLeast(SCROLL_PASS_MIN_MINUTES)
                                },
                                enabled = selectedMinutes > SCROLL_PASS_MIN_MINUTES,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.7.dp, MonoBorderHairline),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("scroll_gate_minus_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Remove,
                                    contentDescription = "Decrease minutes",
                                    tint = MonoPureWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("1m", color = MonoPureWhite, fontFamily = PrecisionMono, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedMinutes = (selectedMinutes + 1).coerceAtMost(SCROLL_PASS_MAX_MINUTES)
                                },
                                enabled = selectedMinutes < SCROLL_PASS_MAX_MINUTES,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.7.dp, MonoBorderHairline),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("scroll_gate_plus_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Increase minutes",
                                    tint = MonoPureWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("1m", color = MonoPureWhite, fontFamily = PrecisionMono, fontSize = 12.sp)
                            }
                        }

                        // Preset Chips (1m, 3m, 5m, 10m, 15m, 20m)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SCROLL_PASS_PRESET_MINUTES.forEach { preset ->
                                val selected = selectedMinutes == preset
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) AccentTealSoft else MonoPureBlack.copy(alpha = 0.55f))
                                        .clickable {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            selectedMinutes = preset
                                        }
                                        .padding(vertical = 8.dp)
                                        .testTag("scroll_gate_preset_${preset}m")
                                ) {
                                    Text(
                                        text = "${preset}m",
                                        color = if (selected) AccentTeal else MonoSilver,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
                                        fontFamily = PrecisionMono,
                                        maxLines = 1,
                                        softWrap = false,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                }
                            }
                        }

                        // Reason Selector
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Why open Shorts?",
                                color = MonoSilver,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = EditorialSans
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                SCROLL_GATE_PRESET_REASONS.forEach { option ->
                                    val isSelected = selectedReason == option
                                    Surface(
                                        color = if (isSelected) AccentTealSoft else MonoPureBlack.copy(alpha = 0.55f),
                                        shape = CircleShape,
                                        border = BorderStroke(
                                            0.7.dp,
                                            if (isSelected) AccentTeal.copy(alpha = 0.7f) else MonoBorderHairline
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                selectedReason = option
                                            }
                                            .testTag("scroll_gate_reason_${option.lowercase().replace(' ', '_')}")
                                    ) {
                                        Text(
                                            text = option,
                                            color = if (isSelected) MonoPureWhite else MonoSilver,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            fontFamily = EditorialSans,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Offline Mental-Math Gate (always required on Scroll Gate, no opt-out link)
                        if (selectedReason != null) {
                            InlineBreakMathGate(
                                currentQuestion = currentMathQuestion,
                                solvedCount = solvedMathCount.coerceAtMost(requiredMathQuestions),
                                requiredCount = requiredMathQuestions,
                                answerInput = mathAnswerInput,
                                errorMessage = mathErrorMessage,
                                titlePrompt = "Solve math to use Scroll Pass",
                                solvedMessage = "Ready! Tap Use Scroll Pass below to start your break.",
                                showOptOutLink = false,
                                onAnswerChange = { updated ->
                                    mathAnswerInput = updated
                                    mathErrorMessage = null
                                },
                                onSubmitAnswer = {
                                    val parsed = mathAnswerInput.trim().toIntOrNull()
                                    if (parsed == null) {
                                        mathErrorMessage = "Enter a valid number."
                                    } else if (parsed == currentMathQuestion.answer) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        val nextSolved = solvedMathCount + 1
                                        solvedMathCount = nextSolved
                                        mathAnswerInput = ""
                                        mathErrorMessage = null
                                        if (nextSolved < requiredMathQuestions) {
                                            currentMathQuestion = generateBreakMathQuestion(
                                                minutes = selectedMinutes,
                                                questionIndex = nextSolved,
                                                excludePrompt = currentMathQuestion.prompt
                                            )
                                        }
                                    } else {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        mathAnswerInput = ""
                                        mathErrorMessage = "Not quite right — try again."
                                    }
                                },
                                onSwapQuestion = {
                                    mathAnswerInput = ""
                                    mathErrorMessage = null
                                    currentMathQuestion = generateBreakMathQuestion(
                                        minutes = selectedMinutes,
                                        questionIndex = solvedMathCount,
                                        excludePrompt = currentMathQuestion.prompt
                                    )
                                }
                            )
                        }

                        // Confirm Scroll Pass Unlock CTA
                        OutlinedButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onUnlockScrollPass(selectedMinutes, selectedReason.orEmpty())
                            },
                            enabled = canUnlock,
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (canUnlock) AccentTealSoft else OpalGlassCardElevated,
                                contentColor = if (canUnlock) MonoPureWhite else MonoMuted
                            ),
                            border = BorderStroke(
                                if (canUnlock) 0.85.dp else 0.65.dp,
                                if (canUnlock) OpalActiveBorderBrush else Brush.linearGradient(
                                    listOf(MonoBorderHairline, MonoBorderHairline)
                                )
                            ),
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("scroll_gate_confirm_button")
                        ) {
                            Text(
                                text = when {
                                    selectedReason == null -> "SELECT A REASON ABOVE TO UNLOCK"
                                    !isMathSolved -> "SOLVE MATH ($solvedMathCount/$requiredMathQuestions) TO UNLOCK"
                                    else -> "USE SCROLL PASS • $selectedMinutes MIN"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = PrecisionMono,
                                maxLines = 1,
                                softWrap = false,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                }
            }
        }
    }
}

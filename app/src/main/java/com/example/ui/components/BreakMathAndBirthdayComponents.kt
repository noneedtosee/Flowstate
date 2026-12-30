package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.BIRTHDAY_BONUS_POINTS
import com.example.model.BreakMathQuestion
import com.example.model.epochMillisToBirthDateIso
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberSoft
import com.example.ui.theme.AccentCoral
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
import com.example.ui.theme.OpalActiveBorderBrush
import com.example.ui.theme.OpalGlassCardElevated
import com.example.ui.theme.OpalMint
import com.example.ui.theme.PrecisionMono
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun InlineBreakMathGate(
    currentQuestion: BreakMathQuestion,
    solvedCount: Int,
    requiredCount: Int,
    answerInput: String,
    errorMessage: String?,
    onAnswerChange: (String) -> Unit,
    onSubmitAnswer: () -> Unit,
    onSwapQuestion: () -> Unit,
    onOpenMathOptOut: () -> Unit = {},
    titlePrompt: String = "Solve math to use Day Pass",
    solvedMessage: String = "Ready! Tap Use Pass below to begin your timed break.",
    showOptOutLink: Boolean = true,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val isSolved = solvedCount >= requiredCount

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("break_math_gate_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HorizontalDivider(thickness = 0.6.dp, color = MonoBorderHairline)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isSolved) Icons.Default.CheckCircle else Icons.Default.Calculate,
                contentDescription = if (isSolved) "Math Solved" else "Math Gate",
                tint = if (isSolved) OpalMint else AccentTeal,
                modifier = Modifier.size(16.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isSolved) "Math gate cleared" else titlePrompt,
                    color = if (isSolved) OpalMint else MonoPureWhite,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = EditorialSans,
                    maxLines = 1
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(requiredCount) { idx ->
                    val done = idx < solvedCount
                    Box(
                        modifier = Modifier
                            .size(width = if (done) 14.dp else 7.dp, height = 7.dp)
                            .clip(CircleShape)
                            .background(if (done) OpalMint else MonoBorderHairline)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "$solvedCount/$requiredCount",
                    color = if (isSolved) OpalMint else AccentTeal,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = PrecisionMono,
                    maxLines = 1,
                    softWrap = false,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    modifier = Modifier.testTag("break_math_progress_text")
                )
            }
        }

        if (isSolved) {
            Surface(
                color = AccentTealSoft,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.7.dp, OpalMint.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("break_math_solved_badge")
            ) {
                Text(
                    text = solvedMessage,
                    color = MonoPureWhite,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = EditorialSans,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                )
            }
        } else {
            Surface(
                color = MonoPureBlack.copy(alpha = 0.65f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.7.dp, MonoBorderHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentQuestion.prompt,
                            color = MonoPureWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            modifier = Modifier.testTag("break_math_question_text")
                        )
                        Text(
                            text = "${currentQuestion.difficultyLabel} • Question ${solvedCount + 1} of $requiredCount",
                            color = MonoMuted,
                            fontSize = 10.sp,
                            fontFamily = EditorialSans,
                            maxLines = 1
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSwapQuestion()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("break_math_swap_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "New math question",
                            tint = MonoSilver,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = answerInput,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() || it == '-' }.take(6)
                        onAnswerChange(filtered)
                    },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = "Answer",
                            color = MonoDim,
                            fontSize = 12.sp,
                            fontFamily = PrecisionMono
                        )
                    },
                    textStyle = TextStyle(
                        color = MonoPureWhite,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PrecisionMono,
                        fontFeatureSettings = "tnum"
                    ),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { onSubmitAnswer() }
                    ),
                    isError = errorMessage != null,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentTeal,
                        unfocusedBorderColor = MonoBorderHairline,
                        errorBorderColor = AccentCoral,
                        focusedTextColor = MonoPureWhite,
                        unfocusedTextColor = MonoPureWhite,
                        cursorColor = AccentTeal
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("break_math_answer_input")
                )

                Button(
                    onClick = onSubmitAnswer,
                    enabled = answerInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentTeal,
                        contentColor = MonoPureBlack,
                        disabledContainerColor = OpalGlassCardElevated,
                        disabledContentColor = MonoMuted
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("break_math_submit_button")
                ) {
                    Text(
                        text = if (solvedCount + 1 >= requiredCount) "Verify" else "Next",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = EditorialSans,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    color = AccentCoral,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = EditorialSans,
                    modifier = Modifier.testTag("break_math_error_text")
                )
            }

            if (showOptOutLink) {
                Text(
                    text = "Not a student? Turn off math solving",
                    color = MonoMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = EditorialSans,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { onOpenMathOptOut() }
                        .padding(vertical = 4.dp)
                        .testTag("break_math_opt_out_link")
                )
            }
        }
    }
}

@Composable
fun MathOptOutConfirmDialog(
    onConfirmDisableMath: () -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var step by remember { mutableIntStateOf(1) }

    val (title, body, confirmLabel) = when (step) {
        1 -> Triple(
            "Turn off math solving?",
            "Are you sure you aren't a student and want to remove math questions from Day Pass breaks?",
            "Yes, continue (1/3)"
        )
        2 -> Triple(
            "Are you really sure?",
            "Without math, timed breaks only require the mindful breathing gate and a reason—making distracting apps easier to open.",
            "Yes, continue (2/3)"
        )
        else -> Triple(
            "Final confirmation",
            "Last check: turn off math solving completely? You can always switch it back on later in Settings.",
            "Turn Off Math (3/3)"
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        OpalGlassSurface(
            shape = RoundedCornerShape(24.dp),
            elevated = true,
            highlighted = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 420.dp)
                .testTag("math_opt_out_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CONFIRMATION $step OF 3",
                        color = AccentAmber,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono,
                        letterSpacing = 1.sp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("math_opt_out_step_label")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        (1..3).forEach { idx ->
                            Box(
                                modifier = Modifier
                                    .size(width = if (idx == step) 18.dp else 7.dp, height = 7.dp)
                                    .clip(CircleShape)
                                    .background(if (idx <= step) AccentAmber else MonoBorderHairline)
                            )
                        }
                    }
                }

                Text(
                    text = title,
                    color = MonoPureWhite,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = BrandDisplay
                )
                Text(
                    text = body,
                    color = MonoSilver,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    fontFamily = EditorialSans
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(0.7.dp, MonoBorderHairline),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("math_opt_out_cancel_button")
                    ) {
                        Text(
                            text = "Keep Math",
                            color = MonoSilver,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = EditorialSans,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (step < 3) {
                                step += 1
                            } else {
                                onConfirmDisableMath()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (step == 3) AccentAmber else MonoPureWhite,
                            contentColor = MonoPureBlack
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("math_opt_out_confirm_button")
                    ) {
                        Text(
                            text = confirmLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = EditorialSans,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BirthdayDateSheetDialog(
    onSaveBirthDate: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    val todayMillis = remember {
        LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val datePickerState = rememberDatePickerState(
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                return utcTimeMillis <= todayMillis
            }

            override fun isSelectableYear(year: Int): Boolean {
                return year in 1900..LocalDate.now().year
            }
        }
    )
    var errorText by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        OpalGlassSurface(
            shape = RoundedCornerShape(24.dp),
            elevated = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .widthIn(max = 460.dp)
                .testTag("birthday_date_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Cake,
                        contentDescription = "Birthday",
                        tint = AccentAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Your Birthday",
                            color = MonoPureWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = BrandDisplay
                        )
                        Text(
                            text = "Every user gets a birthday notification & +$BIRTHDAY_BONUS_POINTS bonus pts once a year (separate from gem unlocks). Locked after saving.",
                            color = MonoMuted,
                            fontSize = 11.sp,
                            fontFamily = EditorialSans
                        )
                    }
                }

                DatePicker(
                    state = datePickerState,
                    title = null,
                    headline = null,
                    showModeToggle = true,
                    colors = DatePickerDefaults.colors(
                        containerColor = MonoSurfaceElevated,
                        selectedDayContainerColor = AccentTeal,
                        selectedDayContentColor = MonoPureBlack,
                        todayContentColor = AccentTeal,
                        todayDateBorderColor = AccentTeal
                    ),
                    modifier = Modifier.clip(RoundedCornerShape(16.dp))
                )

                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        color = AccentCoral,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = EditorialSans
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("birthday_cancel_button")
                    ) {
                        Text(
                            text = "Cancel",
                            color = MonoSilver,
                            fontFamily = EditorialSans
                        )
                    }
                    Button(
                        onClick = {
                            val millis = datePickerState.selectedDateMillis
                            if (millis == null) {
                                errorText = "Please choose your date of birth."
                            } else {
                                val iso = epochMillisToBirthDateIso(millis)
                                if (onSaveBirthDate(iso)) {
                                    onDismiss()
                                } else {
                                    errorText = "Please select a valid past birth date."
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentAmber,
                            contentColor = MonoPureBlack
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("birthday_save_button")
                    ) {
                        Text(
                            text = "Save Birthday",
                            fontWeight = FontWeight.Black,
                            fontFamily = EditorialSans,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BirthdayCelebrationDialog(
    year: Int,
    totalPoints: Int,
    birthdayBonusPoints: Int,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MonoSurfaceElevated,
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(
                1.dp,
                Brush.linearGradient(listOf(AccentAmber, AccentTeal, OpalMint))
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 420.dp)
                .testTag("birthday_celebration_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(AccentAmberSoft)
                        .border(1.dp, AccentAmber.copy(alpha = 0.6f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Cake,
                        contentDescription = "Happy Birthday",
                        tint = AccentAmber,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Text(
                    text = "Happy Birthday!",
                    color = MonoPureWhite,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = BrandDisplay,
                    textAlign = TextAlign.Center
                )

                Surface(
                    color = AccentAmberSoft,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.8.dp, AccentAmber.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = "+$BIRTHDAY_BONUS_POINTS BIRTHDAY PTS • $year",
                        color = AccentAmber,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }

                Text(
                    text = "Wishing you a calm, focused year ahead! Your total is now $totalPoints pts (incl. $birthdayBonusPoints birthday pts).",
                    color = MonoSilver,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center,
                    fontFamily = EditorialSans
                )

                Text(
                    text = "Birthday gift points are separate from gem unlocks—gems unlock from your focus sessions, goals, and challenges.",
                    color = MonoMuted,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    textAlign = TextAlign.Center,
                    fontFamily = EditorialSans
                )

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentAmber,
                        contentColor = MonoPureBlack
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("birthday_celebration_claim_button")
                ) {
                    Text(
                        text = "Celebrate & Continue",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = EditorialSans
                    )
                }
            }
        }
    }
}

package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DailyIntentionEntry
import com.example.model.IntentionMood
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberSoft
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoBorderHairline
import com.example.ui.theme.MonoBorderStrong
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoOffWhite
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.OpalActiveBorderBrush
import com.example.ui.theme.OpalSpecularBorderBrush
import com.example.ui.theme.PrecisionMono

private val INTENTION_SUGGESTIONS = listOf(
    "Finish one deep deliverable",
    "Zero social media before noon",
    "Protect evening wind-down"
)

@Composable
fun DailyIntentionReflectionCard(
    entry: DailyIntentionEntry,
    onSaveEntry: (intentionText: String, mood: IntentionMood, reflectionText: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var intentionDraft by remember(entry.dateKey) { mutableStateOf(entry.intentionText) }
    var reflectionDraft by remember(entry.dateKey) { mutableStateOf(entry.reflectionText) }
    var selectedMood by remember(entry.dateKey) { mutableStateOf(entry.mood) }
    var showReflectionEditor by remember { mutableStateOf(entry.hasReflection) }
    var justSaved by remember { mutableStateOf(false) }

    LaunchedEffect(entry.intentionText, entry.reflectionText, entry.mood) {
        if (intentionDraft.isEmpty() && entry.intentionText.isNotEmpty()) {
            intentionDraft = entry.intentionText
        }
        if (reflectionDraft.isEmpty() && entry.reflectionText.isNotEmpty()) {
            reflectionDraft = entry.reflectionText
        }
        selectedMood = entry.mood
    }

    val hasUnsavedChanges = intentionDraft.trim() != entry.intentionText ||
        reflectionDraft.trim() != entry.reflectionText ||
        selectedMood != entry.mood

    OpalGlassSurface(
        shape = RoundedCornerShape(20.dp),
        highlighted = entry.hasIntention,
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_intention_reflection_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (entry.hasIntention) AccentTealSoft else MonoSurfaceElevated)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EditNote,
                            contentDescription = "Today's Intention",
                            tint = if (entry.hasIntention) AccentTeal else MonoSilver,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Today's Intention & Reflection",
                            color = MonoPureWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = EditorialSans
                        )
                        Text(
                            text = if (entry.hasReflection) "Intention & reflection logged"
                            else if (entry.hasIntention) "Active anchor for today"
                            else "Anchor your mind before diving in",
                            color = MonoMuted,
                            fontSize = 11.sp,
                            fontFamily = EditorialSans
                        )
                    }
                }

                val badgeText = when {
                    entry.hasReflection -> "REFLECTED"
                    entry.hasIntention -> "SET"
                    else -> "PENDING"
                }
                Surface(
                    color = if (entry.hasIntention) AccentTealSoft else AccentAmberSoft,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        0.65.dp,
                        if (entry.hasIntention) AccentTeal.copy(alpha = 0.45f) else AccentAmber.copy(alpha = 0.45f)
                    )
                ) {
                    Text(
                        text = badgeText,
                        color = if (entry.hasIntention) AccentTeal else AccentAmber,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Mood Selector Pills (2x2 grid for generous touch targets)
            val moodRows = remember { IntentionMood.values().toList().chunked(2) }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Mental state",
                    color = MonoMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = EditorialSans
                )
                moodRows.forEach { rowMoods ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowMoods.forEach { mood ->
                            val isSelected = selectedMood == mood
                            Box(
                                contentAlignment = Alignment.CenterStart,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .opalSpringClickable(shape = RoundedCornerShape(11.dp)) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedMood = mood
                                        justSaved = false
                                    }
                                    .background(
                                        color = if (isSelected) AccentTealSoft else MonoSurfaceElevated,
                                        shape = RoundedCornerShape(11.dp)
                                    )
                                    .border(
                                        width = if (isSelected) 0.95.dp else 0.7.dp,
                                        brush = if (isSelected) OpalActiveBorderBrush else OpalSpecularBorderBrush,
                                        shape = RoundedCornerShape(11.dp)
                                    )
                                    .padding(horizontal = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = mood.displayName,
                                        color = if (isSelected) AccentTeal else MonoOffWhite,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontFamily = EditorialSans
                                    )
                                    Text(
                                        text = mood.shortCode,
                                        color = if (isSelected) AccentTeal.copy(alpha = 0.85f) else MonoMuted,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = PrecisionMono
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = intentionDraft,
                onValueChange = {
                    intentionDraft = it
                    justSaved = false
                },
                label = {
                    Text(
                        text = "One priority that makes today a win",
                        fontFamily = EditorialSans,
                        fontSize = 11.sp
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentTeal,
                    unfocusedBorderColor = MonoBorderStrong,
                    focusedTextColor = MonoPureWhite,
                    unfocusedTextColor = MonoOffWhite,
                    focusedLabelColor = AccentTeal,
                    unfocusedLabelColor = MonoMuted,
                    cursorColor = AccentTeal
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("daily_intention_input")
            )

            // Quick starter pills when intention is blank
            if (intentionDraft.isBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    INTENTION_SUGGESTIONS.forEach { starter ->
                        Surface(
                            color = MonoSurfaceElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.65.dp, MonoBorderHairline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .opalSpringClickable(shape = RoundedCornerShape(10.dp)) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    intentionDraft = starter
                                    justSaved = false
                                }
                        ) {
                            Text(
                                text = "+ $starter",
                                color = MonoSilver,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = EditorialSans,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            // Expandable Reflection Toggle Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .opalSpringClickable(shape = RoundedCornerShape(10.dp)) {
                        showReflectionEditor = !showReflectionEditor
                    }
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .testTag("toggle_reflection_editor"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (showReflectionEditor) "Hide Reflection Note" else "Add / Edit Reflection Note",
                    color = AccentTeal,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = EditorialSans
                )
                Icon(
                    imageVector = if (showReflectionEditor) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = "Toggle reflection note",
                    tint = AccentTeal,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(
                visible = showReflectionEditor,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                OutlinedTextField(
                    value = reflectionDraft,
                    onValueChange = {
                        reflectionDraft = it
                        justSaved = false
                    },
                    label = {
                        Text(
                            text = "How did your focus hold up today?",
                            fontFamily = EditorialSans,
                            fontSize = 11.sp
                        )
                    },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentTeal,
                        unfocusedBorderColor = MonoBorderStrong,
                        focusedTextColor = MonoPureWhite,
                        unfocusedTextColor = MonoOffWhite,
                        focusedLabelColor = AccentTeal,
                        unfocusedLabelColor = MonoMuted,
                        cursorColor = AccentTeal
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("daily_reflection_input")
                )
            }

            OpalPrimaryPillButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSaveEntry(intentionDraft, selectedMood, reflectionDraft)
                    justSaved = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_intention_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (justSaved && !hasUnsavedChanges) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Saved",
                        tint = MonoPureBlack,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Saved for Today",
                        color = MonoPureBlack,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = EditorialSans
                    )
                } else {
                    Text(
                        text = if (hasUnsavedChanges) "Save Intention & Note" else "Update Today's Anchor",
                        color = MonoPureBlack,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = EditorialSans
                    )
                }
            }
        }
    }
}

@Composable
fun FocusTabIntentionBanner(
    entry: DailyIntentionEntry,
    modifier: Modifier = Modifier
) {
    OpalGlassSurface(
        shape = RoundedCornerShape(16.dp),
        highlighted = entry.hasIntention,
        modifier = modifier
            .fillMaxWidth()
            .testTag("focus_tab_intention_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Today's Intention • ${entry.mood.displayName}",
                    color = AccentTeal,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = EditorialSans
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (entry.hasIntention) {
                        "\"${entry.intentionText}\""
                    } else {
                        "Set your intention on Home to anchor this session."
                    },
                    color = if (entry.hasIntention) MonoPureWhite else MonoMuted,
                    fontSize = 13.sp,
                    fontWeight = if (entry.hasIntention) FontWeight.SemiBold else FontWeight.Normal,
                    fontFamily = EditorialSans,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DailyDeviceScreenTimeEntry
import com.example.model.DistractingAppDailyUsage
import com.example.model.WEEKLY_BUDGET_PRESETS_MINUTES
import com.example.model.WeeklyBudgetAlertThreshold
import com.example.model.WeeklyScreenTimeGoal
import com.example.model.computeWeeklyBudgetProgress
import com.example.model.formatSummaryMinutes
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
import com.example.ui.theme.MonoSurface
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.MonoSurfaceHighlight
import com.example.ui.theme.MonoVoid
import com.example.ui.theme.PrecisionMono

@Composable
fun WeeklyScreenTimeGoalCard(
    goal: WeeklyScreenTimeGoal,
    dailyScreenTime: List<DailyDeviceScreenTimeEntry>,
    distractingUsage: List<DistractingAppDailyUsage>,
    todayTotalScreenTimeMinutes: Int,
    onUpdateGoal: (weeklyBudgetMinutes: Int, alertAt80Percent: Boolean, alertAt100Percent: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var showEditDialog by remember { mutableStateOf(false) }

    val progress = remember(
        goal,
        dailyScreenTime,
        distractingUsage,
        todayTotalScreenTimeMinutes
    ) {
        computeWeeklyBudgetProgress(
            dailyScreenTimeEntries = dailyScreenTime,
            distractingUsage = distractingUsage,
            todayTotalScreenTimeMinutes = todayTotalScreenTimeMinutes,
            goal = goal
        )
    }

    val statusBadge = when (progress.thresholdReached) {
        WeeklyBudgetAlertThreshold.EXCEEDED_100 -> "${progress.percentageUsed}% • Over goal"
        WeeklyBudgetAlertThreshold.APPROACHING_80 -> "${progress.percentageUsed}% • 80% alert"
        WeeklyBudgetAlertThreshold.NONE -> "${progress.percentageUsed}% used"
    }

    val semanticAccent = when (progress.thresholdReached) {
        WeeklyBudgetAlertThreshold.EXCEEDED_100 -> AccentCoral
        WeeklyBudgetAlertThreshold.APPROACHING_80 -> AccentAmber
        WeeklyBudgetAlertThreshold.NONE -> AccentTeal
    }

    val semanticSoft = when (progress.thresholdReached) {
        WeeklyBudgetAlertThreshold.EXCEEDED_100 -> AccentCoralSoft
        WeeklyBudgetAlertThreshold.APPROACHING_80 -> AccentAmberSoft
        WeeklyBudgetAlertThreshold.NONE -> AccentTealSoft
    }

    OpalGlassSurface(
        shape = RoundedCornerShape(20.dp),
        highlighted = progress.thresholdReached == WeeklyBudgetAlertThreshold.NONE,
        borderColor = if (progress.thresholdReached == WeeklyBudgetAlertThreshold.NONE) null else semanticAccent,
        modifier = modifier
            .fillMaxWidth()
            .testTag("weekly_screen_time_goal_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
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
                            .size(32.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(semanticSoft)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = "Weekly Screen Time Goal",
                            tint = semanticAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Weekly Screen Time Goal",
                            color = MonoMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = EditorialSans
                        )
                        Text(
                            text = "Mon–Sun • ${progress.weekStartKey}",
                            color = MonoSilver,
                            fontSize = 11.sp,
                            fontFamily = EditorialSans
                        )
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .opalSpringClickable(shape = RoundedCornerShape(10.dp)) {
                            showEditDialog = true
                        }
                        .testTag("edit_weekly_goal_button")
                ) {
                    OpalGlassSurface(
                        shape = RoundedCornerShape(10.dp),
                        elevated = true
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit weekly screen time goal",
                                tint = MonoPureWhite,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Set Goal",
                                color = MonoPureWhite,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = EditorialSans
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${formatSummaryMinutes(progress.usedSeconds)} / ${formatSummaryMinutes(progress.budgetSeconds)}",
                        color = MonoPureWhite,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        modifier = Modifier.testTag("weekly_goal_usage_readout")
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = if (progress.overageSeconds > 0) {
                            "${formatSummaryMinutes(progress.overageSeconds)} over this week's budget"
                        } else {
                            "${formatSummaryMinutes(progress.remainingSeconds)} remaining this week"
                        },
                        color = if (progress.overageSeconds > 0) AccentCoral else MonoSilver,
                        fontSize = 12.sp,
                        fontFamily = EditorialSans
                    )
                }

                Surface(
                    color = semanticSoft,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.8.dp, semanticAccent.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = statusBadge,
                        color = semanticAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PrecisionMono,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        modifier = Modifier
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                            .testTag("weekly_goal_status_badge")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MonoSurfaceHighlight)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.usageFraction.coerceIn(0f, 1f))
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (progress.thresholdReached == WeeklyBudgetAlertThreshold.NONE) {
                                com.example.ui.theme.OpalPrismLinearBrush
                            } else {
                                androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(semanticAccent, semanticAccent))
                            }
                        )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MonoSurfaceElevated)
                    .border(0.6.dp, MonoBorderHairline, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = "Weekly Threshold Alerts",
                        tint = if (goal.alertAt80Percent || goal.alertAt100Percent) AccentTeal else MonoSilver,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Threshold Alerts (80% & 100%)",
                            color = MonoPureWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = EditorialSans
                        )
                        Text(
                            text = "Notify once per week when nearing or hitting limit",
                            color = MonoMuted,
                            fontSize = 11.sp,
                            fontFamily = EditorialSans
                        )
                    }
                }
                Switch(
                    checked = goal.alertAt80Percent || goal.alertAt100Percent,
                    onCheckedChange = { enabled ->
                        onUpdateGoal(goal.safeBudgetMinutes, enabled, enabled)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MonoPureBlack,
                        checkedTrackColor = AccentTeal,
                        uncheckedThumbColor = MonoSilver,
                        uncheckedTrackColor = MonoSurfaceHighlight,
                        uncheckedBorderColor = MonoBorderStrong
                    ),
                    modifier = Modifier.testTag("weekly_goal_alerts_master_switch")
                )
            }
        }
    }

    if (showEditDialog) {
        WeeklyBudgetPickerDialog(
            initialBudgetMinutes = goal.safeBudgetMinutes,
            initialAlert80 = goal.alertAt80Percent,
            initialAlert100 = goal.alertAt100Percent,
            onDismiss = { showEditDialog = false },
            onSave = { budgetMins, alert80, alert100 ->
                onUpdateGoal(budgetMins, alert80, alert100)
                showEditDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeeklyBudgetPickerDialog(
    initialBudgetMinutes: Int,
    initialAlert80: Boolean,
    initialAlert100: Boolean,
    onDismiss: () -> Unit,
    onSave: (Int, Boolean, Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalHapticFeedback.current
    var selectedMinutes by remember { mutableIntStateOf(initialBudgetMinutes) }
    var alert80 by remember { mutableStateOf(initialAlert80) }
    var alert100 by remember { mutableStateOf(initialAlert100) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MonoVoid,
        contentColor = MonoPureWhite,
        scrimColor = MonoPureBlack.copy(alpha = 0.72f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { OpalSheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp)
                .testTag("weekly_goal_picker_dialog"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Weekly Screen Time Budget",
                    color = MonoMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = EditorialSans
                )
                Text(
                    text = "${selectedMinutes / 60}h ${selectedMinutes % 60}m / week (${formatSummaryMinutes((selectedMinutes * 60) / 7)}/day avg)",
                    color = MonoPureWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PrecisionMono,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WEEKLY_BUDGET_PRESETS_MINUTES.forEach { presetMins ->
                    val isSelected = selectedMinutes == presetMins
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .opalSpringClickable(shape = RoundedCornerShape(10.dp)) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedMinutes = presetMins
                            }
                            .background(
                                color = if (isSelected) MonoPureWhite else MonoSurfaceElevated,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .border(
                                0.8.dp,
                                if (isSelected) MonoPureWhite else MonoBorderHairline,
                                RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("weekly_goal_preset_${presetMins / 60}h")
                    ) {
                        Text(
                            text = "${presetMins / 60}h/wk",
                            color = if (isSelected) MonoPureBlack else MonoPureWhite,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedMinutes = (selectedMinutes - 60).coerceAtLeast(60)
                    },
                    border = BorderStroke(0.8.dp, MonoBorderStrong),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("weekly_goal_minus_hour")
                ) {
                    Text(
                        text = "-1 hr",
                        color = MonoPureWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PrecisionMono
                    )
                }
                OutlinedButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedMinutes = (selectedMinutes + 60).coerceAtMost(10080)
                    },
                    border = BorderStroke(0.8.dp, MonoBorderStrong),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("weekly_goal_plus_hour")
                ) {
                    Text(
                        text = "+1 hr",
                        color = MonoPureWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PrecisionMono
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MonoSurfaceElevated)
                    .border(0.6.dp, MonoBorderHairline, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Alert at 80% budget",
                        color = MonoPureWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = EditorialSans
                    )
                    Switch(
                        checked = alert80,
                        onCheckedChange = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            alert80 = it
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MonoPureBlack,
                            checkedTrackColor = AccentAmber,
                            uncheckedThumbColor = MonoSilver,
                            uncheckedTrackColor = MonoDim
                        )
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Alert when 100% reached",
                        color = MonoPureWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = EditorialSans
                    )
                    Switch(
                        checked = alert100,
                        onCheckedChange = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            alert100 = it
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MonoPureBlack,
                            checkedTrackColor = AccentCoral,
                            uncheckedThumbColor = MonoSilver,
                            uncheckedTrackColor = MonoDim
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    border = BorderStroke(0.8.dp, MonoBorderStrong),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(
                        text = "Cancel",
                        color = MonoSilver,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = EditorialSans
                    )
                }
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSave(selectedMinutes, alert80, alert100)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MonoPureWhite,
                        contentColor = MonoPureBlack
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("weekly_goal_save_button")
                ) {
                    Text(
                        text = "Save Goal",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = EditorialSans
                    )
                }
            }
        }
    }
}

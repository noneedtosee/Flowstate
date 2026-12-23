package com.example.ui.components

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.compat.SystemPermissionsStatus
import com.example.model.BIRTHDAY_BONUS_POINTS
import com.example.model.formatBirthDateDisplay
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberSoft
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
import com.example.ui.theme.MonoVoid
import com.example.ui.theme.OpalActiveBorderBrush
import com.example.ui.theme.OpalGlassCardElevated
import com.example.ui.theme.OpalSpecularBorderBrush
import com.example.ui.theme.PrecisionMono

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAndSyncDialog(
    permissionsStatus: SystemPermissionsStatus,
    isWatchSyncRunning: Boolean,
    dailyFocusGoalMinutes: Int,
    birthDateIso: String = "",
    isBirthDateLocked: Boolean = false,
    isNonStudentMode: Boolean = false,
    onSetDailyFocusGoalMinutes: (Int) -> Unit,
    onOpenBirthdayPicker: () -> Unit = {},
    onRequestDisableMath: () -> Unit = {},
    onEnableMath: () -> Unit = {},
    onOpenSetupGuide: () -> Unit,
    onOpenWatchSync: () -> Unit,
    onOpenCloudSync: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalHapticFeedback.current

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp)
                .testTag("settings_sync_dialog"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SETTINGS",
                            color = AccentTeal,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono,
                            letterSpacing = 1.1.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Controls & Sync",
                            color = MonoPureWhite,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = BrandDisplay
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("settings_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Settings",
                            tint = MonoSilver
                        )
                    }
                }

                HorizontalDivider(color = MonoBorderHairline, thickness = 0.7.dp)

                SettingsActionRow(
                    icon = Icons.Default.Tune,
                    title = "Permissions & Setup Guide",
                    subtitle = if (permissionsStatus.isFullyConfigured) {
                        "Usage tracking, overlay & shield ready"
                    } else {
                        "Complete device permissions for reliable blocking"
                    },
                    badgeText = if (permissionsStatus.isFullyConfigured) "Ready" else "Action needed",
                    badgeAccent = if (permissionsStatus.isFullyConfigured) AccentTeal else AccentAmber,
                    badgeBg = if (permissionsStatus.isFullyConfigured) AccentTealSoft else AccentAmberSoft,
                    testTag = "settings_setup_guide_row",
                    onClick = {
                        onDismiss()
                        onOpenSetupGuide()
                    }
                )

                SettingsActionRow(
                    icon = Icons.Default.Watch,
                    title = "Watch Sync",
                    subtitle = "Fossil Gen 6 local Wi-Fi companion bridge",
                    badgeText = if (isWatchSyncRunning) "Active" else "Off",
                    badgeAccent = if (isWatchSyncRunning) AccentTeal else MonoSilver,
                    badgeBg = if (isWatchSyncRunning) AccentTealSoft else MonoSurfaceElevated,
                    testTag = "settings_watch_sync_row",
                    onClick = {
                        onDismiss()
                        onOpenWatchSync()
                    }
                )

                SettingsActionRow(
                    icon = Icons.Default.CloudQueue,
                    title = "Cloud Backup & Sync",
                    subtitle = "Back up routines, screen-time goals & focus logs",
                    badgeText = "Sync",
                    badgeAccent = AccentTeal,
                    badgeBg = AccentTealSoft,
                    testTag = "settings_cloud_sync_row",
                    onClick = {
                        onDismiss()
                        onOpenCloudSync()
                    }
                )

                SettingsActionRow(
                    icon = Icons.Default.Cake,
                    title = "Birthday Celebration",
                    subtitle = if (isBirthDateLocked) {
                        "${formatBirthDateDisplay(birthDateIso)} • +$BIRTHDAY_BONUS_POINTS pts yearly"
                    } else {
                        "Add your birthday for a yearly notification & +$BIRTHDAY_BONUS_POINTS pts"
                    },
                    badgeText = if (isBirthDateLocked) "Saved" else "Add DOB",
                    badgeAccent = AccentAmber,
                    badgeBg = AccentAmberSoft,
                    testTag = "settings_birthday_row",
                    onClick = {
                        if (!isBirthDateLocked) {
                            onDismiss()
                            onOpenBirthdayPicker()
                        }
                    }
                )

                SettingsActionRow(
                    icon = Icons.Default.Calculate,
                    title = "Day Pass Math Gate",
                    subtitle = if (isNonStudentMode) {
                        "Off (Non-Student) • Tap to turn math back on"
                    } else {
                        "On (1–3 Qs by break length) • Tap to turn off (3 checks)"
                    },
                    badgeText = if (isNonStudentMode) "Off" else "On",
                    badgeAccent = if (isNonStudentMode) MonoSilver else AccentTeal,
                    badgeBg = if (isNonStudentMode) MonoSurfaceElevated else AccentTealSoft,
                    testTag = "settings_math_mode_row",
                    onClick = {
                        if (isNonStudentMode) {
                            onEnableMath()
                        } else {
                            onDismiss()
                            onRequestDisableMath()
                        }
                    }
                )

                HorizontalDivider(color = MonoBorderHairline, thickness = 0.7.dp)

                // Compact Daily Focus Goal Selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Flag,
                            contentDescription = "Daily Focus Target",
                            tint = AccentTeal,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Daily Focus Goal",
                            color = MonoPureWhite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = EditorialSans
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(15, 30, 45, 60).forEach { goalMins ->
                            val isSelected = dailyFocusGoalMinutes == goalMins
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .opalSpringClickable(shape = RoundedCornerShape(12.dp)) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSetDailyFocusGoalMinutes(goalMins)
                                    }
                                    .background(
                                        color = if (isSelected) MonoPureWhite else OpalGlassCardElevated,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .border(
                                        width = if (isSelected) 0.85.dp else 0.65.dp,
                                        brush = if (isSelected) OpalActiveBorderBrush else OpalSpecularBorderBrush,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .testTag("settings_daily_goal_chip_$goalMins")
                            ) {
                                Text(
                                    text = "${goalMins}m",
                                    color = if (isSelected) MonoPureBlack else MonoPureWhite,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = PrecisionMono,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }
                        }
                    }
                }
            }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeText: String,
    badgeAccent: Color,
    badgeBg: Color,
    testTag: String,
    onClick: () -> Unit
) {
    OpalGlassSurface(
        shape = RoundedCornerShape(16.dp),
        elevated = false,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .opalSpringClickable(shape = RoundedCornerShape(16.dp), onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(OpalGlassCardElevated)
                        .border(0.65.dp, OpalSpecularBorderBrush, CircleShape)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = AccentTeal,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = title,
                        color = MonoPureWhite,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = EditorialSans
                    )
                    Text(
                        text = subtitle,
                        color = MonoSilver,
                        fontSize = 11.sp,
                        fontFamily = EditorialSans,
                        lineHeight = 15.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = badgeBg,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.6.dp, badgeAccent.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = badgeText,
                        color = badgeAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = EditorialSans,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open $title",
                    tint = MonoSilver,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

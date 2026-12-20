package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppItem
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberSoft
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentCoralSoft
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurfaceHighlight
import com.example.ui.theme.MonoVoid
import com.example.ui.theme.OpalActiveBorderBrush
import com.example.ui.theme.OpalGlassCardElevated
import com.example.ui.theme.OpalPrismLinearBrush
import com.example.ui.theme.OpalSpecularBorderBrush
import com.example.ui.theme.PrecisionMono

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeAppQuickActionSheet(
    app: AppItem,
    snoozedUntilMillis: Long?,
    onToggleBlocked: () -> Unit,
    onEditDailyLimit: () -> Unit,
    onRelockNow: () -> Unit,
    onOpenBlocksTab: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalHapticFeedback.current
    val nowMillis = System.currentTimeMillis()
    val snoozeRemainingMillis = ((snoozedUntilMillis ?: 0L) - nowMillis).coerceAtLeast(0L)
    val isOnBreak = snoozeRemainingMillis > 0L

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
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 16.dp)
                .testTag("home_app_quick_action_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // App Identity & Live Status Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    AppPackageIcon(
                        packageName = app.packageName,
                        appName = app.appName,
                        size = 46.dp,
                        cornerRadius = 14.dp,
                        badgeColor = when {
                            isOnBreak -> AccentAmber
                            app.isLimitExceeded -> AccentCoral
                            else -> AccentTeal
                        },
                        showStatusDot = app.isBlocked || isOnBreak
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.appName,
                            color = MonoPureWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = EditorialSans,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val limitDesc = if (app.dailyLimitMinutes > 0) {
                            "${app.usageMinutesToday}m / ${app.dailyLimitMinutes}m limit"
                        } else {
                            "${app.usageMinutesToday}m today • No limit"
                        }
                        Text(
                            text = "${app.category.displayName} • $limitDesc",
                            color = MonoSilver,
                            fontSize = 12.sp,
                            fontFamily = EditorialSans,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                val statusLabel = when {
                    isOnBreak -> "ON BREAK"
                    app.isLimitExceeded -> "OVER LIMIT"
                    app.isBlocked -> "SHIELDED"
                    else -> "ALLOWED"
                }
                val statusColor = when {
                    isOnBreak -> AccentAmber
                    app.isLimitExceeded -> AccentCoral
                    app.isBlocked -> AccentTeal
                    else -> MonoSilver
                }
                val statusBg = when {
                    isOnBreak -> AccentAmberSoft
                    app.isLimitExceeded -> AccentCoralSoft
                    app.isBlocked -> AccentTealSoft
                    else -> OpalGlassCardElevated
                }
                Surface(
                    color = statusBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.75.dp, statusColor.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = statusLabel,
                        color = statusColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }

            if (app.dailyLimitMinutes > 0) {
                val barBrush = when {
                    app.isLimitExceeded -> Brush.horizontalGradient(listOf(AccentCoral, AccentCoral))
                    app.isApproachingLimit -> Brush.horizontalGradient(listOf(AccentAmber, AccentCoral))
                    else -> OpalPrismLinearBrush
                }
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Daily limit progress",
                            color = MonoMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = EditorialSans
                        )
                        Text(
                            text = "${app.usageMinutesToday} / ${app.dailyLimitMinutes} min",
                            color = if (app.isLimitExceeded) AccentCoral else if (app.isApproachingLimit) AccentAmber else MonoSilver,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(MonoSurfaceHighlight)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(app.limitProgress.coerceIn(0f, 1f))
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(barBrush)
                        )
                    }
                }
            }

            if (isOnBreak) {
                val minsLeft = ((snoozeRemainingMillis + 59_999L) / 60_000L).coerceAtLeast(1L)
                OpalGlassSurface(
                    shape = RoundedCornerShape(14.dp),
                    elevated = true,
                    borderColor = AccentAmber,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Temporary break active • ${minsLeft}m left",
                            color = AccentAmber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = EditorialSans
                        )
                        Surface(
                            color = AccentCoralSoft,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.8.dp, AccentCoral.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 38.dp)
                                .opalSpringClickable(shape = RoundedCornerShape(10.dp)) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onRelockNow()
                                    onDismiss()
                                }
                                .testTag("home_app_sheet_relock_now")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "RE-LOCK",
                                    color = AccentCoral,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = PrecisionMono
                                )
                            }
                        }
                    }
                }
            }

            // Primary Shield & Daily Limit Quick Action Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OpalPrimaryPillButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleBlocked()
                    },
                    usePrismAura = !app.isBlocked,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_app_sheet_toggle_shield")
                ) {
                    Icon(
                        imageVector = if (app.isBlocked) Icons.Default.LockOpen else Icons.Default.Lock,
                        contentDescription = if (app.isBlocked) "Unblock app" else "Shield app",
                        tint = MonoPureBlack,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (app.isBlocked) "Unblock" else "Shield App",
                        color = MonoPureBlack,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = EditorialSans
                    )
                }

                OpalSecondaryPillButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onEditDailyLimit()
                    },
                    highlighted = app.dailyLimitMinutes > 0,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_app_sheet_edit_limit")
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = "Edit daily limit",
                        tint = if (app.dailyLimitMinutes > 0) AccentTeal else MonoPureWhite,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (app.dailyLimitMinutes > 0) "${app.dailyLimitMinutes}m Limit" else "Set Limit",
                        color = MonoPureWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = EditorialSans,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }

            // Shortcut to Full Blocks & Routines Tab
            OpalSecondaryPillButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDismiss()
                    onOpenBlocksTab()
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_app_sheet_open_blocks")
            ) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = "Manage all app blocks",
                    tint = MonoSilver,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Manage Schedules & All App Rules",
                    color = MonoSilver,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = EditorialSans
                )
            }

            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}

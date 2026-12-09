package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppItem
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberSoft
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoBorderHairline
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoVoid
import com.example.ui.theme.OpalActiveBorderBrush
import com.example.ui.theme.OpalGlassCardElevated
import com.example.ui.theme.OpalSpecularBorderBrush
import com.example.ui.theme.PrecisionMono
import kotlin.math.ceil

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppDailyLimitEditorSheet(
    app: AppItem,
    onSaveLimit: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalHapticFeedback.current
    var selectedMinutes by remember(app.packageName) {
        mutableIntStateOf(app.dailyLimitMinutes.coerceIn(0, 480))
    }
    val presetMinutes = listOf(10, 15, 20, 30, 45, 60, 90, 120, 0)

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
                .testTag("app_daily_limit_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                    AppPackageIcon(
                        packageName = app.packageName,
                        appName = app.appName,
                        size = 44.dp,
                        cornerRadius = 13.dp,
                        badgeColor = AccentTeal,
                        showStatusDot = app.isBlocked
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Daily Allowance",
                            color = MonoMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = EditorialSans
                        )
                        Spacer(modifier = Modifier.heightIn(min = 2.dp))
                        Text(
                            text = app.appName,
                            color = MonoPureWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = EditorialSans
                        )
                        Text(
                            text = "${app.category.displayName} • Used ${app.usageMinutesToday}m today",
                            color = MonoSilver,
                            fontSize = 12.sp,
                            fontFamily = EditorialSans
                        )
                    }
                }

                Surface(
                    color = AccentTealSoft,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.85.dp, OpalActiveBorderBrush)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = "Selected Daily Limit",
                            tint = AccentTeal,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (selectedMinutes == 0) "NO LIMIT" else "$selectedMinutes MIN",
                            color = AccentTeal,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono,
                            modifier = Modifier.testTag("limit_editor_value_text")
                        )
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presetMinutes.forEach { mins ->
                    val isSelected = selectedMinutes == mins
                    val label = if (mins == 0) "No Limit" else "${mins}m"
                    Surface(
                        color = if (isSelected) MonoPureWhite else OpalGlassCardElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            0.8.dp,
                            if (isSelected) OpalActiveBorderBrush else OpalSpecularBorderBrush
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .opalSpringClickable(shape = RoundedCornerShape(12.dp)) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedMinutes = mins
                            }
                            .testTag("limit_preset_$mins")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = label,
                                color = if (isSelected) MonoPureBlack else MonoSilver,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = PrecisionMono
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = OpalGlassCardElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.8.dp, OpalSpecularBorderBrush),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .opalSpringClickable(
                            enabled = selectedMinutes > 0,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedMinutes = (selectedMinutes - 5).coerceAtLeast(0)
                        }
                        .testTag("limit_minus_5_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "- 5 MIN",
                            color = if (selectedMinutes > 0) MonoPureWhite else MonoMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono
                        )
                    }
                }

                Surface(
                    color = OpalGlassCardElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.8.dp, OpalSpecularBorderBrush),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .opalSpringClickable(
                            enabled = selectedMinutes < 480,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedMinutes = (selectedMinutes + 5).coerceAtMost(480)
                        }
                        .testTag("limit_plus_5_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "+ 5 MIN",
                            color = if (selectedMinutes < 480) MonoPureWhite else MonoMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono
                        )
                    }
                }
            }

            OpalGlassSurface(
                shape = RoundedCornerShape(14.dp),
                elevated = true,
                borderColor = if (selectedMinutes > 0) AccentAmber else null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = "80% Limit Alert Info",
                        tint = if (selectedMinutes > 0) AccentAmber else MonoMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    val warnAt = ceil(selectedMinutes * 0.80).toInt().coerceAtLeast(1)
                    Text(
                        text = if (selectedMinutes > 0) {
                            "Early alert triggers at $warnAt min (80% of limit) before App Shield locks."
                        } else {
                            "Daily usage limit disabled. Manual shield toggle or schedules still apply."
                        },
                        color = if (selectedMinutes > 0) MonoPureWhite else MonoMuted,
                        fontSize = 11.sp,
                        fontFamily = EditorialSans,
                        lineHeight = 15.sp
                    )
                }
            }

            Button(
                onClick = { onSaveLimit(selectedMinutes) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MonoPureWhite,
                    contentColor = MonoPureBlack
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("save_app_limit_button")
            ) {
                Text(
                    text = "Save Daily Limit",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = EditorialSans
                )
            }
        }
    }
}

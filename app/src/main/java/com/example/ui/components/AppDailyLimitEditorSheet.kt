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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppItem
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberSoft
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentCoralSoft
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.BrandDisplay
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurface
import com.example.ui.theme.MonoSurfaceHighlight
import com.example.ui.theme.MonoVoid
import com.example.ui.theme.OpalActiveBorderBrush
import com.example.ui.theme.OpalGlassCardElevated
import com.example.ui.theme.OpalMint
import com.example.ui.theme.OpalPrismLinearBrush
import com.example.ui.theme.OpalSpecularBorderBrush
import com.example.ui.theme.PrecisionMono
import kotlin.math.ceil
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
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
    val presetRows = listOf(
        listOf(10, 15, 20),
        listOf(30, 45, 60),
        listOf(90, 120, 0)
    )

    val previewRatio = if (selectedMinutes > 0) {
        (app.usageMinutesToday.toFloat() / selectedMinutes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val previewPercent = if (selectedMinutes > 0) {
        ((app.usageMinutesToday.toFloat() / selectedMinutes.toFloat()) * 100f).roundToInt()
    } else {
        0
    }
    val isPreviewExceeded = selectedMinutes > 0 && app.usageMinutesToday >= selectedMinutes
    val isPreviewWarning = selectedMinutes > 0 && !isPreviewExceeded && previewRatio >= 0.80f
    val previewAccent = when {
        selectedMinutes <= 0 -> OpalMint
        isPreviewExceeded -> AccentCoral
        isPreviewWarning -> AccentAmber
        else -> AccentTeal
    }
    val previewSoftBg = when {
        selectedMinutes <= 0 -> AccentTealSoft
        isPreviewExceeded -> AccentCoralSoft
        isPreviewWarning -> AccentAmberSoft
        else -> AccentTealSoft
    }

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
            // App Identity Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                AppPackageIcon(
                    packageName = app.packageName,
                    appName = app.appName,
                    size = 46.dp,
                    cornerRadius = 14.dp,
                    badgeColor = previewAccent,
                    showStatusDot = app.isBlocked
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DAILY ALLOWANCE",
                        color = MonoMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono,
                        letterSpacing = 1.0.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = app.appName,
                        color = MonoPureWhite,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = BrandDisplay
                    )
                    Text(
                        text = "${app.category.displayName} • ${app.usageMinutesToday}m used today",
                        color = MonoSilver,
                        fontSize = 12.sp,
                        fontFamily = EditorialSans
                    )
                }
            }

            // Hero Monospace Gauge + Live Usage Preview Bar
            OpalGlassSurface(
                shape = RoundedCornerShape(18.dp),
                elevated = true,
                borderColor = when {
                    isPreviewExceeded -> AccentCoral
                    isPreviewWarning -> AccentAmber
                    else -> null
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(previewSoftBg)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Timer,
                                    contentDescription = "Selected Daily Limit",
                                    tint = previewAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (selectedMinutes == 0) "NO LIMIT" else "$selectedMinutes MIN",
                                color = MonoPureWhite,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = PrecisionMono,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                modifier = Modifier.testTag("limit_editor_value_text")
                            )
                        }

                        Surface(
                            color = previewSoftBg,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(0.7.dp, previewAccent.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = when {
                                    selectedMinutes <= 0 -> "FREE"
                                    isPreviewExceeded -> "OVER • $previewPercent%"
                                    isPreviewWarning -> "WARN • $previewPercent%"
                                    else -> "$previewPercent% USED"
                                },
                                color = previewAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = PrecisionMono,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }

                    // Live usage-vs-proposed-limit bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MonoSurfaceHighlight)
                    ) {
                        if (selectedMinutes > 0 && previewRatio > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(previewRatio.coerceIn(0.03f, 1f))
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        brush = when {
                                            isPreviewExceeded -> Brush.horizontalGradient(listOf(AccentCoral, AccentCoral))
                                            isPreviewWarning -> Brush.horizontalGradient(listOf(AccentAmber, AccentCoral))
                                            else -> OpalPrismLinearBrush
                                        }
                                    )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Today: ${app.usageMinutesToday}m",
                            color = MonoSilver,
                            fontSize = 11.sp,
                            fontFamily = EditorialSans
                        )
                        Text(
                            text = if (selectedMinutes > 0) {
                                val remaining = (selectedMinutes - app.usageMinutesToday).coerceAtLeast(0)
                                if (isPreviewExceeded) "Shield locks immediately" else "${remaining}m left today"
                            } else {
                                "No daily cap enforced"
                            },
                            color = if (isPreviewExceeded) AccentCoral else MonoMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = EditorialSans
                        )
                    }
                }
            }

            // Balanced 3-Column Preset Grid
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                presetRows.forEach { rowPresets ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowPresets.forEach { mins ->
                            val isSelected = selectedMinutes == mins
                            val label = if (mins == 0) "No Limit" else "${mins}m"
                            Surface(
                                color = if (isSelected) MonoPureWhite else OpalGlassCardElevated,
                                shape = RoundedCornerShape(13.dp),
                                border = BorderStroke(
                                    if (isSelected) 0.9.dp else 0.65.dp,
                                    if (isSelected) OpalActiveBorderBrush else OpalSpecularBorderBrush
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .opalSpringClickable(shape = RoundedCornerShape(13.dp)) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedMinutes = mins
                                    }
                                    .testTag("limit_preset_$mins")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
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
                }
            }

            // Tactile +/- 5m Steppers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MonoSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.75.dp, OpalSpecularBorderBrush),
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
                            text = "− 5 MIN",
                            color = if (selectedMinutes > 0) MonoPureWhite else MonoMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono
                        )
                    }
                }

                Surface(
                    color = MonoSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.75.dp, OpalSpecularBorderBrush),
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
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono
                        )
                    }
                }
            }

            // Early Alert Notice Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(13.dp))
                    .background(if (selectedMinutes > 0) AccentAmberSoft.copy(alpha = 0.6f) else MonoSurface)
                    .border(
                        width = 0.7.dp,
                        brush = if (selectedMinutes > 0) {
                            Brush.linearGradient(
                                listOf(AccentAmber.copy(alpha = 0.55f), AccentAmber.copy(alpha = 0.25f))
                            )
                        } else {
                            OpalSpecularBorderBrush
                        },
                        shape = RoundedCornerShape(13.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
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
                    lineHeight = 16.sp
                )
            }

            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSaveLimit(selectedMinutes)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MonoPureWhite,
                    contentColor = MonoPureBlack
                ),
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("save_app_limit_button")
            ) {
                Text(
                    text = "Save Daily Limit",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = EditorialSans
                )
            }
        }
    }
}

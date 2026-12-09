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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FocusHistoryDateGroup
import com.example.model.FocusTimerHistoryEntry
import com.example.model.HistoryDateSortOrder
import com.example.model.formatSummaryMinutes
import com.example.model.groupAndSortFocusHistory
import com.example.model.summarizeFocusHistory
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoBorderHairline
import com.example.ui.theme.MonoBorderStrong
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoOffWhite
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurface
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.MonoSurfaceHighlight
import com.example.ui.theme.PrecisionMono

@Composable
fun FocusTimerHistorySection(
    entries: List<FocusTimerHistoryEntry>,
    sortOrder: HistoryDateSortOrder,
    onToggleSortOrder: () -> Unit,
    selectedDateLabel: String? = null,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val summary = remember(entries) { summarizeFocusHistory(entries) }
    val dateGroups = remember(entries, sortOrder) {
        groupAndSortFocusHistory(entries, sortOrder)
    }

    OpalGlassSurface(
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("focus_timer_history_section")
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
                            .background(AccentTealSoft)
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = "Focus Timer History",
                            tint = AccentTeal,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Focus Session Log",
                            color = MonoMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = EditorialSans
                        )
                        Text(
                            text = selectedDateLabel ?: "Sorted Date-Wise",
                            color = MonoPureWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = EditorialSans
                        )
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .opalSpringClickable(shape = RoundedCornerShape(9.dp)) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleSortOrder()
                        }
                        .testTag("focus_history_sort_toggle")
                ) {
                    Surface(
                        color = MonoSurfaceElevated,
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(0.8.dp, MonoBorderStrong)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapVert,
                                contentDescription = "Toggle date sort order",
                                tint = MonoPureWhite,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = sortOrder.label,
                                color = MonoPureWhite,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = EditorialSans
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MonoSurfaceElevated)
                    .border(0.6.dp, MonoBorderHairline, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .testTag("focus_history_summary_strip"),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                HistoryMetricCell(
                    label = "Sessions",
                    value = "${summary.totalUses}",
                    accent = AccentTeal,
                    modifier = Modifier.weight(1f)
                )
                HistoryMetricCell(
                    label = "Focused",
                    value = formatSummaryMinutes(summary.totalActualSeconds),
                    accent = MonoOffWhite,
                    modifier = Modifier.weight(1f)
                )
                HistoryMetricCell(
                    label = "Target",
                    value = formatSummaryMinutes(summary.totalIntendedSeconds),
                    accent = MonoSilver,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (dateGroups.isEmpty()) {
                Surface(
                    color = MonoSurfaceElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.6.dp, MonoBorderHairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("focus_history_empty_state")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 22.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = "No sessions yet",
                            tint = MonoMuted,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (selectedDateLabel != null) {
                                "No focus sessions on this date"
                            } else {
                                "No focus sessions logged yet"
                            },
                            color = MonoSilver,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = EditorialSans
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (selectedDateLabel != null) {
                                "No focus timer sessions were logged on $selectedDateLabel. Pick another highlighted day on the calendar or start a session."
                            } else {
                                "Start and finish (or end early from) a focus timer session to track usage count and focused vs intended duration sorted by date."
                            },
                            color = MonoMuted,
                            fontSize = 12.sp,
                            fontFamily = EditorialSans,
                            textAlign = TextAlign.Center,
                            lineHeight = 17.sp
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    dateGroups.forEach { group ->
                        DateGroupHistoryBlock(group = group)
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryMetricCell(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Text(
            text = label,
            color = MonoMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = EditorialSans
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            color = accent,
            fontSize = 15.sp,
            fontWeight = FontWeight.Black,
            fontFamily = PrecisionMono,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
    }
}

@Composable
private fun DateGroupHistoryBlock(group: FocusHistoryDateGroup) {
    Surface(
        color = MonoSurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(0.8.dp, MonoBorderHairline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("focus_history_date_group_${group.dateKey}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = group.displayDate,
                        tint = AccentTeal,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = group.displayDate,
                        color = MonoPureWhite,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono
                    )
                }

                Surface(
                    color = AccentTealSoft,
                    shape = RoundedCornerShape(7.dp)
                ) {
                    Text(
                        text = if (group.usesCount == 1) "1 session" else "${group.usesCount} sessions",
                        color = AccentTeal,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = EditorialSans,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Focused ${formatSummaryMinutes(group.totalActualSeconds)} / ${formatSummaryMinutes(group.totalIntendedSeconds)} intended",
                color = MonoSilver,
                fontSize = 11.sp,
                fontFamily = EditorialSans
            )

            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                group.entries.forEach { entry ->
                    FocusHistoryEntryRow(entry = entry)
                }
            }
        }
    }
}

@Composable
private fun FocusHistoryEntryRow(entry: FocusTimerHistoryEntry) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MonoSurface)
            .border(0.6.dp, MonoBorderHairline, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (entry.completedNaturally) AccentTeal else AccentAmber)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${entry.modeTitle} • ${entry.formattedStartTime}",
                    color = MonoPureWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = EditorialSans
                )
            }

            Surface(
                color = if (entry.completedNaturally) AccentTealSoft else MonoSurfaceHighlight,
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = if (entry.completedNaturally) "Completed" else "Ended early",
                    color = if (entry.completedNaturally) AccentTeal else MonoSilver,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = EditorialSans,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(5.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${entry.formattedActual} focused of ${entry.formattedIntended}",
                color = MonoSilver,
                fontSize = 11.sp,
                fontFamily = PrecisionMono,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
            Text(
                text = "${(entry.completionRatio * 100).toInt()}%",
                color = if (entry.completedNaturally) AccentTeal else MonoSilver,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PrecisionMono,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        LinearProgressIndicator(
            progress = { entry.completionRatio },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = if (entry.completedNaturally) AccentTeal else MonoSilver,
            trackColor = MonoSurfaceHighlight
        )
    }
}

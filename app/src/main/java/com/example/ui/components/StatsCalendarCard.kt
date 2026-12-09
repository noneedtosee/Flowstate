package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.model.CalendarMonthData
import com.example.model.SelectedDayStats
import com.example.model.formatSummaryMinutes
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

private val CALENDAR_WEEKDAY_HEADERS = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")

@Composable
fun StatsCalendarCard(
    calendarMonth: CalendarMonthData,
    selectedDateKey: String,
    selectedDayStats: SelectedDayStats,
    isSelectedDateToday: Boolean,
    onSelectDate: (String) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToToday: () -> Unit,
    isCollapsible: Boolean = false,
    initiallyExpanded: Boolean = true,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember(isCollapsible) {
        mutableStateOf(if (isCollapsible) initiallyExpanded else true)
    }
    val haptics = LocalHapticFeedback.current

    OpalGlassSurface(
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_calendar_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row: Calendar Month Title + Expand Toggle + Navigation
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isCollapsible) {
                            Modifier.clickable { isExpanded = !isExpanded }
                        } else {
                            Modifier
                        }
                    ),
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
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = "Stats Calendar",
                            tint = AccentTeal,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Daily Calendar",
                            color = MonoMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = EditorialSans
                        )
                        Text(
                            text = if (isExpanded) calendarMonth.monthTitle else selectedDayStats.displayDate,
                            color = MonoPureWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = EditorialSans
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isSelectedDateToday || calendarMonth.monthOffset != 0) {
                        Surface(
                            color = AccentTealSoft,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(0.8.dp, AccentTeal.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onJumpToToday()
                                }
                                .testTag("calendar_jump_today")
                        ) {
                            Text(
                                text = "TODAY",
                                color = AccentTeal,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = PrecisionMono,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }

                    if (isExpanded) {
                        IconButton(
                            onClick = onPreviousMonth,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(36.dp)
                                .testTag("calendar_prev_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous month",
                                tint = MonoPureWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        IconButton(
                            onClick = onNextMonth,
                            enabled = calendarMonth.canAdvanceNext,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(36.dp)
                                .testTag("calendar_next_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next month",
                                tint = if (calendarMonth.canAdvanceNext) MonoPureWhite else MonoDim,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (isCollapsible) {
                        IconButton(
                            onClick = { isExpanded = !isExpanded },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(36.dp)
                                .testTag("calendar_expand_toggle")
                        ) {
                            Icon(
                                imageVector = if (isExpanded) {
                                    Icons.Default.KeyboardArrowUp
                                } else {
                                    Icons.Default.KeyboardArrowDown
                                },
                                contentDescription = if (isExpanded) "Collapse calendar" else "Expand calendar",
                                tint = AccentTeal,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            if (isCollapsible && !isExpanded) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MonoSurfaceElevated)
                        .border(0.6.dp, MonoBorderHairline, RoundedCornerShape(12.dp))
                        .clickable { isExpanded = true }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${formatSummaryMinutes(selectedDayStats.totalScreenTimeSeconds)} screen • ${formatSummaryMinutes(selectedDayStats.focusActualSeconds)} focused",
                        color = MonoPureWhite,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = EditorialSans
                    )
                    Text(
                        text = "${selectedDayStats.totalAppOpens} opens • TAP CALENDAR",
                        color = AccentTeal,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono
                    )
                }
            }

            AnimatedVisibility(
                visible = !isCollapsible || isExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(12.dp))

            // Weekday Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                CALENDAR_WEEKDAY_HEADERS.forEach { dayHeader ->
                    Text(
                        text = dayHeader,
                        color = MonoMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PrecisionMono,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 7-Column Calendar Day Rows
            val weeks = calendarMonth.cells.chunked(7)
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                weeks.forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        week.forEach { cell ->
                            if (cell.dayOfMonth == null) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                )
                            } else {
                                val isSelected = cell.dateKey == selectedDateKey
                                val cellBg = when {
                                    isSelected -> MonoPureWhite
                                    cell.hasActivity -> MonoSurfaceElevated
                                    else -> Color.Transparent
                                }
                                val borderColor = when {
                                    isSelected -> MonoPureWhite
                                    cell.isToday -> AccentTeal.copy(alpha = 0.75f)
                                    cell.hasActivity -> MonoBorderHairline
                                    else -> Color.Transparent
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .opalSpringClickable(
                                            enabled = !cell.isFuture,
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectDate(cell.dateKey)
                                        }
                                        .background(
                                            color = cellBg,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .border(
                                            width = if (cell.isToday && !isSelected) 1.1.dp else 0.7.dp,
                                            color = borderColor,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .testTag("calendar_day_${cell.dateKey}")
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = "${cell.dayOfMonth}",
                                            color = when {
                                                isSelected -> MonoPureBlack
                                                cell.isFuture -> MonoDim.copy(alpha = 0.45f)
                                                cell.isToday -> AccentTeal
                                                cell.hasActivity -> MonoPureWhite
                                                else -> MonoSilver
                                            },
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected || cell.isToday || cell.hasActivity) {
                                                FontWeight.Black
                                            } else {
                                                FontWeight.Medium
                                            },
                                            fontFamily = PrecisionMono,
                                            style = TextStyle(fontFeatureSettings = "tnum")
                                        )
                                        if (cell.hasActivity && !cell.isFuture) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(4.5.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isSelected) MonoPureBlack else AccentTeal)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Selected Date Banner & Per-Day Summary Metrics
            Surface(
                color = MonoSurfaceElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.8.dp, MonoBorderStrong),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("calendar_selected_day_summary")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedDayStats.displayDate,
                            color = MonoPureWhite,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = EditorialSans
                        )
                        Surface(
                            color = AccentTealSoft,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "SELECTED DAY",
                                color = AccentTeal,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PrecisionMono,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SelectedDayMetricBox(
                            label = "SCREEN TIME",
                            value = formatSummaryMinutes(selectedDayStats.totalScreenTimeSeconds),
                            sub = if (isSelectedDateToday) "today total" else "day total",
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calendar_selected_day_screen_time")
                        )
                        SelectedDayMetricBox(
                            label = "FOCUSED",
                            value = formatSummaryMinutes(selectedDayStats.focusActualSeconds),
                            sub = "${selectedDayStats.focusEntries.size} ${if (selectedDayStats.focusEntries.size == 1) "session" else "sessions"}",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SelectedDayMetricBox(
                            label = "APP OPENS",
                            value = "${selectedDayStats.totalAppOpens}",
                            sub = "${formatSummaryMinutes(selectedDayStats.totalDistractingSeconds)} distracting",
                            modifier = Modifier.weight(1f)
                        )
                        SelectedDayMetricBox(
                            label = "UNLOCKS",
                            value = "${selectedDayStats.unlockReasons.size}",
                            sub = if (selectedDayStats.unlockReasons.size == 1) "reason logged" else "reasons logged",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
                }
            }
        }
    }
}

@Composable
private fun SelectedDayMetricBox(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MonoSurface)
            .border(0.6.dp, MonoBorderHairline, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            color = MonoMuted,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = PrecisionMono,
            letterSpacing = 0.6.sp
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            color = MonoPureWhite,
            fontSize = 14.sp,
            fontWeight = FontWeight.Black,
            fontFamily = PrecisionMono,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
        Text(
            text = sub,
            color = MonoSilver,
            fontSize = 11.sp,
            fontFamily = EditorialSans
        )
    }
}

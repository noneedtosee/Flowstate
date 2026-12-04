package com.example.ui.tabs

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.compat.OreoCompat
import com.example.compat.SystemPermissionsStatus
import com.example.model.AppItem
import com.example.model.AppScreenTimeDailyEntry
import com.example.model.AppUnlockReasonLog
import com.example.model.DailyDeviceScreenTimeEntry
import com.example.model.DailyScreenTimeStats
import com.example.model.DistractingAppDailyUsage
import com.example.model.FocusTimerHistoryEntry
import com.example.model.HistoryDateSortOrder
import com.example.model.SelectedDayStats
import com.example.model.WeeklyScreenTimeGoal
import com.example.model.buildCalendarMonthGrid
import com.example.model.computeScreenTimeAverages
import com.example.model.filterStatsForDate
import com.example.model.formatSummaryMinutes
import com.example.model.summarizeUnlockReasonCounts
import com.example.model.todayDateKey
import com.example.ui.components.FocusTimerHistorySection
import com.example.ui.components.PerAppScreenTimeBreakdownCard
import com.example.ui.components.StatsCalendarCard
import com.example.ui.components.WeeklyFocusBarChartCard
import com.example.ui.components.WeeklyScreenTimeBarChartCard
import com.example.ui.components.WeeklyScreenTimeGoalCard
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
import com.example.ui.theme.MonoSurface
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.PrecisionMono
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class StatsSectionFilter(val label: String) {
    OVERVIEW("OVERVIEW"),
    APPS("APPS"),
    FOCUS("FOCUS"),
    LOGS("LOGS")
}

@Composable
fun StatsTab(
    stats: DailyScreenTimeStats,
    distractingUsage: List<DistractingAppDailyUsage>,
    focusHistory: List<FocusTimerHistoryEntry>,
    unlockReasonLogs: List<AppUnlockReasonLog> = emptyList(),
    dailyScreenTime: List<DailyDeviceScreenTimeEntry> = emptyList(),
    apps: List<AppItem> = emptyList(),
    allAppDailyUsage: List<AppScreenTimeDailyEntry> = emptyList(),
    weeklyScreenTimeGoal: WeeklyScreenTimeGoal = WeeklyScreenTimeGoal(),
    dailyFocusGoalMinutes: Int = 30,
    temptationsResistedToday: Int = 0,
    lifetimeTemptationsResisted: Int = 0,
    sortOrder: HistoryDateSortOrder,
    permissionsStatus: SystemPermissionsStatus,
    onToggleSortOrder: () -> Unit,
    onRefreshUsage: () -> Unit,
    onUpdateWeeklyGoal: (Int, Boolean, Boolean) -> Unit = { _, _, _ -> },
    onToggleAppBlocked: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(StatsSectionFilter.OVERVIEW) }
    val todayKey = remember { todayDateKey() }
    var selectedDateKey by remember { mutableStateOf(todayKey) }
    var calendarMonthOffset by remember { mutableIntStateOf(0) }
    val context = LocalContext.current

    val averages = remember(distractingUsage, focusHistory, stats.totalScreenTimeMinutes, dailyScreenTime) {
        computeScreenTimeAverages(
            appUsageEntries = distractingUsage,
            focusEntries = focusHistory,
            todayTotalScreenTimeMinutes = stats.totalScreenTimeMinutes,
            dailyScreenTimeEntries = dailyScreenTime
        )
    }

    val calendarMonth = remember(calendarMonthOffset, focusHistory, distractingUsage, unlockReasonLogs, dailyScreenTime) {
        buildCalendarMonthGrid(
            monthOffset = calendarMonthOffset,
            focusEntries = focusHistory,
            distractingUsage = distractingUsage,
            unlockReasonLogs = unlockReasonLogs,
            dailyScreenTime = dailyScreenTime
        )
    }

    val selectedDayStats = remember(
        selectedDateKey,
        focusHistory,
        distractingUsage,
        unlockReasonLogs,
        sortOrder,
        dailyScreenTime,
        stats.totalScreenTimeMinutes
    ) {
        filterStatsForDate(
            dateKey = selectedDateKey,
            focusEntries = focusHistory,
            distractingUsage = distractingUsage,
            unlockReasonLogs = unlockReasonLogs,
            sortOrder = sortOrder,
            dailyScreenTime = dailyScreenTime,
            todayTotalScreenTimeMinutes = stats.totalScreenTimeMinutes
        )
    }

    val dayReasonCounts = remember(selectedDayStats.unlockReasons) {
        summarizeUnlockReasonCounts(selectedDayStats.unlockReasons)
    }

    val reasonsByPkgForSelectedDate = remember(selectedDayStats.unlockReasons) {
        selectedDayStats.unlockReasons.groupBy { it.packageName }
    }

    val selectCalendarDate: (String) -> Unit = { clickedKey ->
        selectedDateKey = clickedKey
        val currentToday = java.time.LocalDate.parse(todayKey)
        val clickedDate = try {
            java.time.LocalDate.parse(clickedKey)
        } catch (_: Exception) {
            currentToday
        }
        val monthDiff = ((clickedDate.year - currentToday.year) * 12) +
            (clickedDate.monthValue - currentToday.monthValue)
        calendarMonthOffset = monthDiff.coerceAtMost(0)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_tab"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Compact Header + Date Sort Toggle + Refresh
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "USAGE ANALYTICS",
                    color = MonoMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PrecisionMono,
                    letterSpacing = 1.1.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Screen Time & Focus",
                    color = MonoPureWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = EditorialSans
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { onToggleSortOrder() }
                        .testTag("stats_date_sort_toggle")
                ) {
                    Surface(
                        color = MonoSurfaceElevated,
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(0.8.dp, MonoBorderStrong)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapVert,
                                contentDescription = "Sort date wise",
                                tint = MonoPureWhite,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = sortOrder.label,
                                color = MonoPureWhite,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = PrecisionMono
                            )
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { onRefreshUsage() }
                        .testTag("stats_refresh_usage_button")
                ) {
                    Surface(
                        color = MonoSurfaceElevated,
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(0.8.dp, MonoBorderHairline)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh usage stats",
                            tint = AccentTeal,
                            modifier = Modifier
                                .padding(7.dp)
                                .size(15.dp)
                        )
                    }
                }
            }
        }

        // Top Sub-Tab Switcher: Overview / Apps / Focus / Logs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MonoSurfaceElevated)
                .border(0.6.dp, MonoBorderHairline, RoundedCornerShape(12.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StatsSectionFilter.values().forEach { filter ->
                val isSelected = selectedFilter == filter
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (isSelected) AccentTeal else Color.Transparent)
                        .clickable { selectedFilter = filter }
                        .testTag("stats_filter_${filter.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = filter.label,
                        color = if (isSelected) MonoPureBlack else MonoSilver,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono
                    )
                }
            }
        }

        // Active Date Context Strip when user picked a past day on a chart or calendar
        if (selectedDateKey != todayKey) {
            Surface(
                color = AccentTealSoft,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.8.dp, AccentTeal.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        calendarMonthOffset = 0
                        selectedDateKey = todayKey
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "VIEWING: ${selectedDayStats.displayDate}",
                        color = AccentTeal,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono
                    )
                    Text(
                        text = "RESET TO TODAY",
                        color = MonoPureWhite,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PrecisionMono
                    )
                }
            }
        }

        // System Usage Access Permission Banner when missing
        if (!permissionsStatus.hasUsageStatsPermission &&
            (selectedFilter == StatsSectionFilter.OVERVIEW || selectedFilter == StatsSectionFilter.APPS)
        ) {
            Surface(
                color = AccentAmberSoft,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(0.8.dp, AccentAmber.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stats_usage_permission_banner")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = "Usage Access Needed",
                            tint = AccentAmber,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ENABLE USAGE ACCESS FOR SYSTEM APP COUNTS",
                            color = AccentAmber,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Grant Usage Stats permission so Android can report exact daily open counts and foreground screen time across your apps.",
                        color = MonoPureWhite,
                        fontSize = 12.sp,
                        fontFamily = EditorialSans,
                        lineHeight = 17.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            try {
                                context.startActivity(OreoCompat.getUsageAccessSettingsIntent())
                            } catch (_: Exception) {
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentAmber,
                            contentColor = MonoPureBlack
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("grant_usage_access_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Grant Usage Access",
                            tint = MonoPureBlack,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "GRANT USAGE ACCESS PERMISSION",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono
                        )
                    }
                }
            }
        }

        AnimatedContent(
            targetState = selectedFilter,
            transitionSpec = {
                fadeIn(animationSpec = tween(180)) togetherWith
                    fadeOut(animationSpec = tween(130))
            },
            label = "stats_sub_tab_transition"
        ) { activeFilter ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (activeFilter) {
                    StatsSectionFilter.OVERVIEW -> {
                        // Compact Screen Time & Focus Overview Card
                        Surface(
                            color = MonoSurface,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(0.8.dp, MonoBorderHairline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("avg_screen_time_card")
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(AccentTealSoft)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.BarChart,
                                                contentDescription = "Average Screen Time",
                                                tint = AccentTeal,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "TOTAL SCREEN TIME & FOCUS",
                                            color = MonoMuted,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = PrecisionMono,
                                            letterSpacing = 1.sp
                                        )
                                    }

                                    Text(
                                        text = "${averages.totalTrackedDays.coerceAtLeast(1)}D WINDOW",
                                        color = MonoSilver,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                        fontFamily = PrecisionMono
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StatGridTile(
                                        label = "TODAY SCREEN TIME",
                                        value = formatSummaryMinutes(averages.todayTotalScreenTimeSeconds),
                                        subLabel = "all apps today",
                                        accent = AccentTeal,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("stats_today_total_screen_time")
                                    )
                                    StatGridTile(
                                        label = "WEEK TOTAL",
                                        value = formatSummaryMinutes(averages.thisWeekTotalScreenTimeSeconds),
                                        subLabel = "7-day cumulative",
                                        accent = MonoPureWhite,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("stats_week_total_screen_time")
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StatGridTile(
                                        label = "AVG SCREEN TIME",
                                        value = formatSummaryMinutes(averages.avgDailyScreenTimeSeconds),
                                        subLabel = "per active day",
                                        accent = MonoPureWhite,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatGridTile(
                                        label = "AVG DISTRACTING",
                                        value = formatSummaryMinutes(averages.avgDailyDistractingSeconds),
                                        subLabel = String.format(Locale.getDefault(), "%.1f opens/day", averages.avgDailyOpens),
                                        accent = MonoOffWhite,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StatGridTile(
                                        label = "TOTAL APP OPENS",
                                        value = "${averages.totalDistractingOpens}",
                                        subLabel = "distracting launches",
                                        accent = MonoPureWhite,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatGridTile(
                                        label = "FOCUS TIMER",
                                        value = "${averages.totalFocusUses} USES",
                                        subLabel = "${formatSummaryMinutes(averages.totalFocusActualSeconds)} / ${formatSummaryMinutes(averages.totalFocusIntendedSeconds)}",
                                        accent = AccentTeal,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StatGridTile(
                                        label = "RESISTED TODAY",
                                        value = "$temptationsResistedToday",
                                        subLabel = "$lifetimeTemptationsResisted total temptations resisted",
                                        accent = AccentTeal,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("stats_temptations_resisted_tile")
                                    )
                                    StatGridTile(
                                        label = "SHIELDED APPS",
                                        value = "${apps.count { it.isBlocked }}",
                                        subLabel = "of ${apps.size} tracked apps",
                                        accent = MonoPureWhite,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        WeeklyScreenTimeGoalCard(
                            goal = weeklyScreenTimeGoal,
                            dailyScreenTime = dailyScreenTime,
                            distractingUsage = distractingUsage,
                            todayTotalScreenTimeMinutes = stats.totalScreenTimeMinutes,
                            onUpdateGoal = onUpdateWeeklyGoal
                        )

                        WeeklyScreenTimeBarChartCard(
                            dailyScreenTime = dailyScreenTime,
                            distractingUsage = distractingUsage,
                            todayTotalScreenTimeMinutes = stats.totalScreenTimeMinutes,
                            onSelectDateKey = selectCalendarDate
                        )
                    }

                    StatsSectionFilter.APPS -> {
                        // Unified Per-App Screen Time & Distracting Activity Breakdown (Top 5 + Show All)
                        PerAppScreenTimeBreakdownCard(
                            allAppDailyUsage = allAppDailyUsage,
                            apps = apps,
                            selectedDateKey = selectedDateKey,
                            onToggleAppBlocked = onToggleAppBlocked,
                            distractingAppsForSelectedDate = selectedDayStats.distractingApps,
                            unlockReasonsByPkg = reasonsByPkgForSelectedDate,
                            totalOpensForSelectedDate = selectedDayStats.totalAppOpens
                        )
                    }

                    StatsSectionFilter.FOCUS -> {
                        WeeklyFocusBarChartCard(
                            focusHistory = focusHistory,
                            dailyGoalMinutes = dailyFocusGoalMinutes,
                            onSelectDateKey = selectCalendarDate
                        )

                        FocusTimerHistorySection(
                            entries = selectedDayStats.focusEntries,
                            sortOrder = sortOrder,
                            onToggleSortOrder = onToggleSortOrder,
                            selectedDateLabel = selectedDayStats.displayDate
                        )
                    }

                    StatsSectionFilter.LOGS -> {
                        // Both Calendar & Unlock Logs start collapsed for compact scanning
                        StatsCalendarCard(
                            calendarMonth = calendarMonth,
                            selectedDateKey = selectedDateKey,
                            selectedDayStats = selectedDayStats,
                            isSelectedDateToday = selectedDateKey == todayKey,
                            onSelectDate = { selectedDateKey = it },
                            onPreviousMonth = { calendarMonthOffset -= 1 },
                            onNextMonth = { if (calendarMonthOffset < 0) calendarMonthOffset += 1 },
                            onJumpToToday = {
                                calendarMonthOffset = 0
                                selectedDateKey = todayKey
                            },
                            isCollapsible = true,
                            initiallyExpanded = false
                        )

                        UnlockReasonsLogCard(
                            selectedDayStats = selectedDayStats,
                            reasonCounts = dayReasonCounts,
                            isCollapsible = true,
                            initiallyExpanded = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatGridTile(
    label: String,
    value: String,
    subLabel: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MonoSurfaceElevated)
            .border(0.6.dp, MonoBorderHairline, RoundedCornerShape(12.dp))
            .padding(horizontal = 11.dp, vertical = 9.dp)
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
            color = accent,
            fontSize = 15.sp,
            fontWeight = FontWeight.Black,
            fontFamily = PrecisionMono
        )
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = subLabel,
            color = MonoSilver,
            fontSize = 10.sp,
            fontFamily = EditorialSans
        )
    }
}

@Composable
private fun UnlockReasonsLogCard(
    selectedDayStats: SelectedDayStats,
    reasonCounts: List<Pair<String, Int>>,
    isCollapsible: Boolean = true,
    initiallyExpanded: Boolean = false
) {
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    var isExpanded by remember(isCollapsible) {
        mutableStateOf(if (isCollapsible) initiallyExpanded else true)
    }

    Surface(
        color = MonoSurface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(0.8.dp, MonoBorderHairline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("unlock_reasons_log_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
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
                            .background(AccentAmberSoft)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LockOpen,
                            contentDescription = "Unlock Reasons Log",
                            tint = AccentAmber,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "APP UNLOCK REASONS",
                            color = MonoMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = selectedDayStats.displayDate,
                            color = MonoPureWhite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = EditorialSans
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${selectedDayStats.unlockReasons.size} ${if (selectedDayStats.unlockReasons.size == 1) "UNLOCK" else "UNLOCKS"}",
                        color = MonoSilver,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PrecisionMono
                    )
                    if (isCollapsible) {
                        IconButton(
                            onClick = { isExpanded = !isExpanded },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(36.dp)
                                .testTag("unlock_reasons_expand_toggle")
                        ) {
                            Icon(
                                imageVector = if (isExpanded) {
                                    Icons.Default.KeyboardArrowUp
                                } else {
                                    Icons.Default.KeyboardArrowDown
                                },
                                contentDescription = if (isExpanded) "Collapse unlock logs" else "Expand unlock logs",
                                tint = AccentAmber,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            if (reasonCounts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    reasonCounts.forEach { (reason, count) ->
                        Surface(
                            color = MonoSurfaceElevated,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(0.6.dp, MonoBorderStrong)
                        ) {
                            Text(
                                text = "$reason ×$count",
                                color = MonoPureWhite,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PrecisionMono,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = !isCollapsible || isExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(12.dp))

                    if (selectedDayStats.unlockReasons.isEmpty()) {
                        Surface(
                            color = MonoSurfaceElevated,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.6.dp, MonoBorderHairline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("unlock_reasons_empty_state")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 20.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = "No unlock reasons logged on this date",
                                    tint = MonoMuted,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "NO UNLOCK REASONS ON THIS DATE",
                                    color = MonoSilver,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = PrecisionMono
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "No blocked apps were unlocked on ${selectedDayStats.displayDate}. Expand the calendar above to inspect earlier days.",
                                    color = MonoMuted,
                                    fontSize = 12.sp,
                                    fontFamily = EditorialSans,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 17.sp
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            selectedDayStats.unlockReasons.forEach { entry ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MonoSurfaceElevated)
                                        .border(0.6.dp, MonoBorderHairline, RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "App: ${entry.appName}",
                                            color = MonoPureWhite,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = EditorialSans
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Reason: ${entry.reason}",
                                            color = MonoSilver,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            fontFamily = EditorialSans
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Surface(
                                            color = AccentAmberSoft,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "${entry.durationMinutes}M",
                                                color = AccentAmber,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Black,
                                                fontFamily = PrecisionMono,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = timeFormatter.format(Date(entry.timestampMillis)),
                                            color = MonoMuted,
                                            fontSize = 9.sp,
                                            fontFamily = PrecisionMono
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

package com.example.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DistractingAppDailyUsage(
    val id: String,
    val dateKey: String, // yyyy-MM-dd
    val timestampMillis: Long,
    val packageName: String,
    val appName: String,
    val categoryLabel: String,
    val openCount: Int,
    val usageSeconds: Int
) {
    val formattedUsageTime: String
        get() = formatSummaryMinutes(usageSeconds)
}

data class DistractingAppDateGroup(
    val dateKey: String,
    val displayDate: String,
    val apps: List<DistractingAppDailyUsage>,
    val totalOpens: Int,
    val totalUsageSeconds: Int
)

data class DailyDeviceScreenTimeEntry(
    val dateKey: String, // yyyy-MM-dd
    val timestampMillis: Long,
    val totalScreenTimeSeconds: Int
)

data class DailyScreenTimeBarEntry(
    val dateKey: String,
    val dayShortLabel: String,
    val fullDateLabel: String,
    val totalSeconds: Int,
    val distractingSeconds: Int,
    val isToday: Boolean
) {
    val totalMinutes: Float
        get() = totalSeconds.coerceAtLeast(0) / 60f

    val roundedMinutes: Int
        get() = kotlin.math.round(totalMinutes).toInt()
}

data class WeeklyScreenTimeChartData(
    val days: List<DailyScreenTimeBarEntry>,
    val totalWeekSeconds: Int,
    val distractingWeekSeconds: Int,
    val maxDaySeconds: Int,
    val dailyAvgSeconds: Int,
    val todaySeconds: Int,
    val weekRangeLabel: String,
    val weekOffset: Int
)

data class ScreenTimeAverages(
    val totalTrackedDays: Int,
    val todayTotalScreenTimeSeconds: Int = 0,
    val thisWeekTotalScreenTimeSeconds: Int = 0,
    val avgDailyScreenTimeSeconds: Int,
    val avgDailyDistractingSeconds: Int,
    val totalDistractingOpens: Int,
    val avgDailyOpens: Float,
    val totalFocusUses: Int,
    val totalFocusActualSeconds: Int,
    val totalFocusIntendedSeconds: Int
)

fun computeScreenTimeAverages(
    appUsageEntries: List<DistractingAppDailyUsage>,
    focusEntries: List<FocusTimerHistoryEntry>,
    todayTotalScreenTimeMinutes: Int,
    nowMillis: Long = System.currentTimeMillis(),
    dailyScreenTimeEntries: List<DailyDeviceScreenTimeEntry> = emptyList()
): ScreenTimeAverages {
    val dateKeyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val todayKey = dateKeyFmt.format(Date(nowMillis))
    val zone = java.time.ZoneId.systemDefault()
    val todayDate = java.time.Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    val weekStartDate = todayDate.minusDays(6L)

    val distinctDates = (
        appUsageEntries.map { it.dateKey } +
            focusEntries.map { it.dateKey } +
            dailyScreenTimeEntries.filter { it.totalScreenTimeSeconds > 0 }.map { it.dateKey }
        )
        .filter { it.isNotBlank() }
        .toSet()

    val trackedDays = distinctDates.size.coerceAtLeast(1)

    val distractingByDate = mutableMapOf<String, Int>()
    for (entry in appUsageEntries) {
        if (entry.dateKey.isNotBlank()) {
            distractingByDate[entry.dateKey] =
                (distractingByDate[entry.dateKey] ?: 0) + entry.usageSeconds.coerceAtLeast(0)
        }
    }

    val totalByDate = mutableMapOf<String, Int>()
    for (entry in dailyScreenTimeEntries) {
        if (entry.dateKey.isNotBlank()) {
            val prev = totalByDate[entry.dateKey] ?: 0
            totalByDate[entry.dateKey] = maxOf(prev, entry.totalScreenTimeSeconds.coerceAtLeast(0))
        }
    }

    val todayDistractingSecs = distractingByDate[todayKey] ?: 0
    val todayRecordedSecs = totalByDate[todayKey] ?: 0
    val todayScreenSecs = maxOf(
        todayRecordedSecs,
        todayDistractingSecs,
        (todayTotalScreenTimeMinutes * 60).coerceAtLeast(0)
    )
    totalByDate[todayKey] = todayScreenSecs

    val allDatesPool = (distinctDates + todayKey).toSet()
    val totalScreenTimePoolSecs = allDatesPool.sumOf { key ->
        maxOf(totalByDate[key] ?: 0, distractingByDate[key] ?: 0)
    }

    var thisWeekTotalSecs = 0
    for (offset in 0L..6L) {
        val key = weekStartDate.plusDays(offset).toString()
        thisWeekTotalSecs += maxOf(totalByDate[key] ?: 0, distractingByDate[key] ?: 0)
    }

    val totalDistractingSecs = appUsageEntries.sumOf { it.usageSeconds.coerceAtLeast(0) }
    val totalOpens = appUsageEntries.sumOf { it.openCount.coerceAtLeast(0) }

    val avgDailyScreenSecs = totalScreenTimePoolSecs / trackedDays
    val avgDailyDistractingSecs = totalDistractingSecs / trackedDays
    val avgOpensPerDay = totalOpens.toFloat() / trackedDays.toFloat()

    val focusSummary = summarizeFocusHistory(focusEntries)

    return ScreenTimeAverages(
        totalTrackedDays = distinctDates.size,
        todayTotalScreenTimeSeconds = todayScreenSecs,
        thisWeekTotalScreenTimeSeconds = thisWeekTotalSecs,
        avgDailyScreenTimeSeconds = avgDailyScreenSecs,
        avgDailyDistractingSeconds = avgDailyDistractingSecs,
        totalDistractingOpens = totalOpens,
        avgDailyOpens = avgOpensPerDay,
        totalFocusUses = focusSummary.totalUses,
        totalFocusActualSeconds = focusSummary.totalActualSeconds,
        totalFocusIntendedSeconds = focusSummary.totalIntendedSeconds
    )
}

fun computeWeeklyScreenTimeChartData(
    dailyScreenTimeEntries: List<DailyDeviceScreenTimeEntry>,
    distractingUsage: List<DistractingAppDailyUsage>,
    todayTotalScreenTimeMinutes: Int,
    weekOffset: Int = 0,
    nowMillis: Long = System.currentTimeMillis()
): WeeklyScreenTimeChartData {
    val safeOffset = weekOffset.coerceAtMost(0)
    val zone = java.time.ZoneId.systemDefault()
    val realToday = java.time.Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    val todayKey = realToday.toString()
    val windowEndDate = realToday.plusDays(safeOffset * 7L)
    val windowStartDate = windowEndDate.minusDays(6L)

    val totalByDateKey = mutableMapOf<String, Int>()
    for (entry in dailyScreenTimeEntries) {
        if (entry.dateKey.isNotBlank()) {
            val prev = totalByDateKey[entry.dateKey] ?: 0
            totalByDateKey[entry.dateKey] = maxOf(prev, entry.totalScreenTimeSeconds.coerceAtLeast(0))
        }
    }

    val distractingByDateKey = mutableMapOf<String, Int>()
    for (entry in distractingUsage) {
        if (entry.dateKey.isNotBlank()) {
            distractingByDateKey[entry.dateKey] =
                (distractingByDateKey[entry.dateKey] ?: 0) + entry.usageSeconds.coerceAtLeast(0)
        }
    }

    val todayFullSecs = maxOf(
        totalByDateKey[todayKey] ?: 0,
        distractingByDateKey[todayKey] ?: 0,
        (todayTotalScreenTimeMinutes * 60).coerceAtLeast(0)
    )
    totalByDateKey[todayKey] = todayFullSecs

    val rangeFormatter = java.time.format.DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
    val fullDateFormatter = java.time.format.DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())

    val days = (0L..6L).map { offset ->
        val date = windowStartDate.plusDays(offset)
        val key = date.toString()
        val isToday = date == realToday
        val shortLabel = if (isToday) {
            "TODAY"
        } else {
            date.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, Locale.getDefault())
                .take(3)
                .uppercase(Locale.getDefault())
        }
        val distractingSecs = distractingByDateKey[key] ?: 0
        val totalSecs = maxOf(totalByDateKey[key] ?: 0, distractingSecs)

        DailyScreenTimeBarEntry(
            dateKey = key,
            dayShortLabel = shortLabel,
            fullDateLabel = date.format(fullDateFormatter).uppercase(Locale.getDefault()),
            totalSeconds = totalSecs,
            distractingSeconds = distractingSecs,
            isToday = isToday
        )
    }

    val totalWeekSeconds = days.sumOf { it.totalSeconds }
    val distractingWeekSeconds = days.sumOf { it.distractingSeconds }
    val maxDaySeconds = days.maxOfOrNull { it.totalSeconds } ?: 0
    val dailyAvgSeconds = totalWeekSeconds / 7
    val weekRangeLabel = "${windowStartDate.format(rangeFormatter).uppercase(Locale.getDefault())} – ${windowEndDate.format(rangeFormatter).uppercase(Locale.getDefault())}"

    return WeeklyScreenTimeChartData(
        days = days,
        totalWeekSeconds = totalWeekSeconds,
        distractingWeekSeconds = distractingWeekSeconds,
        maxDaySeconds = maxDaySeconds,
        dailyAvgSeconds = dailyAvgSeconds,
        todaySeconds = todayFullSecs,
        weekRangeLabel = weekRangeLabel,
        weekOffset = safeOffset
    )
}

fun groupAndSortDistractingUsage(
    entries: List<DistractingAppDailyUsage>,
    sortOrder: HistoryDateSortOrder,
    nowMillis: Long = System.currentTimeMillis()
): List<DistractingAppDateGroup> {
    val activeEntries = entries.filter { it.openCount > 0 || it.usageSeconds > 0 }
    if (activeEntries.isEmpty()) return emptyList()

    val dateKeyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val displayFmt = SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault())

    val todayKey = dateKeyFmt.format(Date(nowMillis))
    val yesterdayCal = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        add(Calendar.DAY_OF_YEAR, -1)
    }
    val yesterdayKey = dateKeyFmt.format(yesterdayCal.time)

    val groupedByDate = activeEntries.groupBy { it.dateKey }
    val sortedKeys = when (sortOrder) {
        HistoryDateSortOrder.NEWEST_FIRST -> groupedByDate.keys.sortedDescending()
        HistoryDateSortOrder.OLDEST_FIRST -> groupedByDate.keys.sorted()
    }

    return sortedKeys.map { key ->
        val rawApps = groupedByDate[key].orEmpty()
        // Merge duplicate packages within the same date
        val mergedApps = rawApps.groupBy { it.packageName }.values.map { samePkg ->
            val first = samePkg.first()
            first.copy(
                openCount = samePkg.sumOf { it.openCount },
                usageSeconds = samePkg.sumOf { it.usageSeconds },
                timestampMillis = samePkg.maxOf { it.timestampMillis }
            )
        }.sortedWith(
            compareByDescending<DistractingAppDailyUsage> { it.usageSeconds }
                .thenByDescending { it.openCount }
        )

        val parsedDateMillis = try {
            dateKeyFmt.parse(key)?.time ?: mergedApps.first().timestampMillis
        } catch (_: Exception) {
            mergedApps.first().timestampMillis
        }
        val baseDisplay = displayFmt.format(Date(parsedDateMillis)).uppercase(Locale.getDefault())
        val displayLabel = when (key) {
            todayKey -> "TODAY • $baseDisplay"
            yesterdayKey -> "YESTERDAY • $baseDisplay"
            else -> baseDisplay
        }

        DistractingAppDateGroup(
            dateKey = key,
            displayDate = displayLabel,
            apps = mergedApps,
            totalOpens = mergedApps.sumOf { it.openCount },
            totalUsageSeconds = mergedApps.sumOf { it.usageSeconds }
        )
    }
}

val PREDEFINED_UNLOCK_REASONS = listOf(
    "Urgent Reply",
    "Work / Study",
    "Quick Check",
    "Waiting on Update",
    "Scheduled Break",
    "Other"
)

data class AppUnlockReasonLog(
    val id: String,
    val timestampMillis: Long,
    val dateKey: String,
    val packageName: String,
    val appName: String,
    val reason: String,
    val durationMinutes: Int
)

data class UnlockReasonDateGroup(
    val dateKey: String,
    val displayDate: String,
    val entries: List<AppUnlockReasonLog>
)

fun groupAndSortUnlockReasonLogs(
    entries: List<AppUnlockReasonLog>,
    sortOrder: HistoryDateSortOrder,
    nowMillis: Long = System.currentTimeMillis()
): List<UnlockReasonDateGroup> {
    if (entries.isEmpty()) return emptyList()

    val dateKeyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val displayFmt = SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault())

    val todayKey = dateKeyFmt.format(Date(nowMillis))
    val yesterdayCal = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        add(Calendar.DAY_OF_YEAR, -1)
    }
    val yesterdayKey = dateKeyFmt.format(yesterdayCal.time)

    val grouped = entries.groupBy { it.dateKey }
    val sortedKeys = when (sortOrder) {
        HistoryDateSortOrder.NEWEST_FIRST -> grouped.keys.sortedDescending()
        HistoryDateSortOrder.OLDEST_FIRST -> grouped.keys.sorted()
    }

    return sortedKeys.map { key ->
        val dayEntries = grouped[key].orEmpty().let { list ->
            when (sortOrder) {
                HistoryDateSortOrder.NEWEST_FIRST -> list.sortedByDescending { it.timestampMillis }
                HistoryDateSortOrder.OLDEST_FIRST -> list.sortedBy { it.timestampMillis }
            }
        }
        val parsedMillis = try {
            dateKeyFmt.parse(key)?.time ?: dayEntries.first().timestampMillis
        } catch (_: Exception) {
            dayEntries.first().timestampMillis
        }
        val baseDisplay = displayFmt.format(Date(parsedMillis)).uppercase(Locale.getDefault())
        val displayLabel = when (key) {
            todayKey -> "TODAY • $baseDisplay"
            yesterdayKey -> "YESTERDAY • $baseDisplay"
            else -> baseDisplay
        }
        UnlockReasonDateGroup(
            dateKey = key,
            displayDate = displayLabel,
            entries = dayEntries
        )
    }
}

fun summarizeUnlockReasonCounts(entries: List<AppUnlockReasonLog>): List<Pair<String, Int>> {
    if (entries.isEmpty()) return emptyList()
    return entries
        .groupBy { it.reason.trim().ifEmpty { "Unspecified" } }
        .mapValues { it.value.size }
        .entries
        .sortedByDescending { it.value }
        .map { it.key to it.value }
}

data class CalendarDayCell(
    val dateKey: String,
    val dayOfMonth: Int?,
    val isToday: Boolean = false,
    val isFuture: Boolean = false,
    val hasActivity: Boolean = false,
    val focusSeconds: Int = 0,
    val distractingOpens: Int = 0,
    val unlockCount: Int = 0,
    val totalScreenTimeSeconds: Int = 0
)

data class CalendarMonthData(
    val monthTitle: String,
    val monthOffset: Int,
    val canAdvanceNext: Boolean,
    val cells: List<CalendarDayCell>
)

data class SelectedDayStats(
    val dateKey: String,
    val displayDate: String,
    val focusEntries: List<FocusTimerHistoryEntry>,
    val distractingApps: List<DistractingAppDailyUsage>,
    val unlockReasons: List<AppUnlockReasonLog>,
    val focusActualSeconds: Int,
    val focusIntendedSeconds: Int,
    val totalAppOpens: Int,
    val totalDistractingSeconds: Int,
    val totalScreenTimeSeconds: Int = 0
)

fun todayDateKey(nowMillis: Long = System.currentTimeMillis()): String {
    val zone = java.time.ZoneId.systemDefault()
    return java.time.Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate().toString()
}

fun formatCalendarDateDisplay(
    dateKey: String,
    nowMillis: Long = System.currentTimeMillis()
): String {
    val zone = java.time.ZoneId.systemDefault()
    val today = java.time.Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    val yesterday = today.minusDays(1)
    val parsed = try {
        java.time.LocalDate.parse(dateKey)
    } catch (_: Exception) {
        today
    }
    val fmt = java.time.format.DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault())
    val base = parsed.format(fmt).uppercase(Locale.getDefault())
    return when (parsed) {
        today -> "TODAY • $base"
        yesterday -> "YESTERDAY • $base"
        else -> base
    }
}

fun buildCalendarMonthGrid(
    monthOffset: Int = 0,
    focusEntries: List<FocusTimerHistoryEntry>,
    distractingUsage: List<DistractingAppDailyUsage>,
    unlockReasonLogs: List<AppUnlockReasonLog>,
    nowMillis: Long = System.currentTimeMillis(),
    dailyScreenTime: List<DailyDeviceScreenTimeEntry> = emptyList()
): CalendarMonthData {
    val safeOffset = monthOffset.coerceAtMost(0)
    val zone = java.time.ZoneId.systemDefault()
    val today = java.time.Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    val targetMonth = java.time.YearMonth.from(today).plusMonths(safeOffset.toLong())

    val focusByDate = mutableMapOf<String, Int>()
    for (entry in focusEntries) {
        val key = entry.dateKey
        if (key.isNotBlank()) {
            focusByDate[key] = (focusByDate[key] ?: 0) + entry.actualDurationSeconds.coerceAtLeast(0)
        }
    }

    val opensByDate = mutableMapOf<String, Int>()
    val distractingSecsByDate = mutableMapOf<String, Int>()
    for (usage in distractingUsage) {
        if (usage.dateKey.isNotBlank() && (usage.openCount > 0 || usage.usageSeconds > 0)) {
            opensByDate[usage.dateKey] = (opensByDate[usage.dateKey] ?: 0) + usage.openCount.coerceAtLeast(0)
            distractingSecsByDate[usage.dateKey] =
                (distractingSecsByDate[usage.dateKey] ?: 0) + usage.usageSeconds.coerceAtLeast(0)
        }
    }

    val screenByDate = mutableMapOf<String, Int>()
    for (entry in dailyScreenTime) {
        if (entry.dateKey.isNotBlank()) {
            screenByDate[entry.dateKey] = maxOf(
                screenByDate[entry.dateKey] ?: 0,
                entry.totalScreenTimeSeconds.coerceAtLeast(0)
            )
        }
    }

    val unlocksByDate = mutableMapOf<String, Int>()
    for (reason in unlockReasonLogs) {
        if (reason.dateKey.isNotBlank()) {
            unlocksByDate[reason.dateKey] = (unlocksByDate[reason.dateKey] ?: 0) + 1
        }
    }

    val firstDay = targetMonth.atDay(1)
    val leadingBlanks = firstDay.dayOfWeek.value - 1 // Monday = 1 -> 0 blanks
    val daysInMonth = targetMonth.lengthOfMonth()

    val cells = mutableListOf<CalendarDayCell>()
    repeat(leadingBlanks) {
        cells.add(CalendarDayCell(dateKey = "BLANK_PRE_$it", dayOfMonth = null))
    }

    for (dayNum in 1..daysInMonth) {
        val date = targetMonth.atDay(dayNum)
        val key = date.toString()
        val fSecs = focusByDate[key] ?: 0
        val opens = opensByDate[key] ?: 0
        val unlocks = unlocksByDate[key] ?: 0
        val screenSecs = maxOf(screenByDate[key] ?: 0, distractingSecsByDate[key] ?: 0)
        cells.add(
            CalendarDayCell(
                dateKey = key,
                dayOfMonth = dayNum,
                isToday = date == today,
                isFuture = date.isAfter(today),
                hasActivity = fSecs > 0 || opens > 0 || unlocks > 0 || screenSecs > 0,
                focusSeconds = fSecs,
                distractingOpens = opens,
                unlockCount = unlocks,
                totalScreenTimeSeconds = screenSecs
            )
        )
    }

    val trailingBlanks = (7 - (cells.size % 7)) % 7
    repeat(trailingBlanks) {
        cells.add(CalendarDayCell(dateKey = "BLANK_POST_$it", dayOfMonth = null))
    }

    val monthTitle = targetMonth.format(
        java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
    ).uppercase(Locale.getDefault())

    return CalendarMonthData(
        monthTitle = monthTitle,
        monthOffset = safeOffset,
        canAdvanceNext = safeOffset < 0,
        cells = cells
    )
}

fun filterStatsForDate(
    dateKey: String,
    focusEntries: List<FocusTimerHistoryEntry>,
    distractingUsage: List<DistractingAppDailyUsage>,
    unlockReasonLogs: List<AppUnlockReasonLog>,
    sortOrder: HistoryDateSortOrder = HistoryDateSortOrder.NEWEST_FIRST,
    nowMillis: Long = System.currentTimeMillis(),
    dailyScreenTime: List<DailyDeviceScreenTimeEntry> = emptyList(),
    todayTotalScreenTimeMinutes: Int = 0
): SelectedDayStats {
    val dayFocus = focusEntries
        .filter { it.dateKey == dateKey }
        .let { list ->
            when (sortOrder) {
                HistoryDateSortOrder.NEWEST_FIRST -> list.sortedByDescending { it.startedAtMillis }
                HistoryDateSortOrder.OLDEST_FIRST -> list.sortedBy { it.startedAtMillis }
            }
        }

    val dayApps = distractingUsage
        .filter { it.dateKey == dateKey && (it.openCount > 0 || it.usageSeconds > 0) }
        .groupBy { it.packageName }
        .values
        .map { samePkg ->
            val first = samePkg.first()
            first.copy(
                openCount = samePkg.sumOf { it.openCount },
                usageSeconds = samePkg.sumOf { it.usageSeconds },
                timestampMillis = samePkg.maxOf { it.timestampMillis }
            )
        }
        .sortedWith(
            compareByDescending<DistractingAppDailyUsage> { it.usageSeconds }
                .thenByDescending { it.openCount }
        )

    val dayReasons = unlockReasonLogs
        .filter { it.dateKey == dateKey }
        .let { list ->
            when (sortOrder) {
                HistoryDateSortOrder.NEWEST_FIRST -> list.sortedByDescending { it.timestampMillis }
                HistoryDateSortOrder.OLDEST_FIRST -> list.sortedBy { it.timestampMillis }
            }
        }

    val totalDistractingSecs = dayApps.sumOf { it.usageSeconds.coerceAtLeast(0) }
    val recordedScreenSecs = dailyScreenTime
        .filter { it.dateKey == dateKey }
        .maxOfOrNull { it.totalScreenTimeSeconds.coerceAtLeast(0) } ?: 0
    val isToday = dateKey == todayDateKey(nowMillis)
    val totalScreenSecs = if (isToday) {
        maxOf(recordedScreenSecs, totalDistractingSecs, (todayTotalScreenTimeMinutes * 60).coerceAtLeast(0))
    } else {
        maxOf(recordedScreenSecs, totalDistractingSecs)
    }

    return SelectedDayStats(
        dateKey = dateKey,
        displayDate = formatCalendarDateDisplay(dateKey, nowMillis),
        focusEntries = dayFocus,
        distractingApps = dayApps,
        unlockReasons = dayReasons,
        focusActualSeconds = dayFocus.sumOf { it.actualDurationSeconds.coerceAtLeast(0) },
        focusIntendedSeconds = dayFocus.sumOf { it.intendedDurationSeconds.coerceAtLeast(0) },
        totalAppOpens = dayApps.sumOf { it.openCount.coerceAtLeast(0) },
        totalDistractingSeconds = totalDistractingSecs,
        totalScreenTimeSeconds = totalScreenSecs
    )
}

enum class PerAppBreakdownPeriod(val label: String) {
    DAY("SELECTED DAY"),
    WEEK("7-DAY WEEK")
}

data class AppScreenTimeDailyEntry(
    val dateKey: String, // yyyy-MM-dd
    val timestampMillis: Long,
    val packageName: String,
    val appName: String,
    val category: AppCategory,
    val usageSeconds: Int,
    val openCount: Int
) {
    val formattedUsageTime: String
        get() = formatSummaryMinutes(usageSeconds)
}

data class PerAppDayMiniBar(
    val dateKey: String,
    val dayShortLabel: String,
    val usageSeconds: Int
)

data class PerAppScreenTimeBreakdownItem(
    val packageName: String,
    val appName: String,
    val category: AppCategory,
    val totalUsageSeconds: Int,
    val totalOpens: Int,
    val shareFraction: Float,
    val isBlocked: Boolean,
    val isDistracting: Boolean,
    val dailySeries: List<PerAppDayMiniBar>
) {
    val formattedUsageTime: String
        get() = formatSummaryMinutes(totalUsageSeconds)

    val sharePercent: Int
        get() = kotlin.math.round(shareFraction * 100f).toInt().coerceIn(0, 100)
}

data class PerAppScreenTimeBreakdownSummary(
    val period: PerAppBreakdownPeriod,
    val rangeLabel: String,
    val totalUsageSeconds: Int,
    val totalOpens: Int,
    val items: List<PerAppScreenTimeBreakdownItem>
)

fun computePerAppScreenTimeBreakdown(
    allAppDailyEntries: List<AppScreenTimeDailyEntry>,
    apps: List<AppItem>,
    selectedDateKey: String,
    period: PerAppBreakdownPeriod,
    categoryFilter: AppCategory? = null,
    searchQuery: String = "",
    nowMillis: Long = System.currentTimeMillis()
): PerAppScreenTimeBreakdownSummary {
    val zone = java.time.ZoneId.systemDefault()
    val realToday = java.time.Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    val realTodayKey = realToday.toString()
    val anchorDate = try {
        java.time.LocalDate.parse(selectedDateKey)
    } catch (_: Exception) {
        realToday
    }
    val weekStartDate = anchorDate.minusDays(6L)
    val windowDates = (0L..6L).map { weekStartDate.plusDays(it) }
    val windowDateKeys = windowDates.map { it.toString() }.toSet()
    val activeDateKeys = when (period) {
        PerAppBreakdownPeriod.DAY -> setOf(anchorDate.toString())
        PerAppBreakdownPeriod.WEEK -> windowDateKeys
    }

    val appsByPkg = apps.associateBy { it.packageName }

    // Deduplicate/merge by (dateKey, packageName) taking max recorded usage/opens
    val mergedByDateAndPkg = mutableMapOf<Pair<String, String>, AppScreenTimeDailyEntry>()
    for (entry in allAppDailyEntries) {
        if (entry.dateKey.isBlank() || entry.packageName.isBlank()) continue
        if (entry.dateKey !in windowDateKeys && entry.dateKey != anchorDate.toString()) continue
        val key = entry.dateKey to entry.packageName
        val prev = mergedByDateAndPkg[key]
        mergedByDateAndPkg[key] = if (prev != null) {
            entry.copy(
                usageSeconds = maxOf(prev.usageSeconds, entry.usageSeconds.coerceAtLeast(0)),
                openCount = maxOf(prev.openCount, entry.openCount.coerceAtLeast(0)),
                timestampMillis = maxOf(prev.timestampMillis, entry.timestampMillis)
            )
        } else {
            entry.copy(
                usageSeconds = entry.usageSeconds.coerceAtLeast(0),
                openCount = entry.openCount.coerceAtLeast(0)
            )
        }
    }

    // Supplement realToday with live AppItem foreground minutes if today is in the window
    if (realTodayKey in windowDateKeys || realTodayKey == anchorDate.toString()) {
        for (app in apps) {
            val liveSecs = (app.usageMinutesToday * 60).coerceAtLeast(0)
            if (liveSecs <= 0) continue
            val key = realTodayKey to app.packageName
            val prev = mergedByDateAndPkg[key]
            mergedByDateAndPkg[key] = if (prev != null) {
                prev.copy(
                    appName = app.appName,
                    category = app.category,
                    usageSeconds = maxOf(prev.usageSeconds, liveSecs),
                    openCount = maxOf(prev.openCount, 1)
                )
            } else {
                AppScreenTimeDailyEntry(
                    dateKey = realTodayKey,
                    timestampMillis = nowMillis,
                    packageName = app.packageName,
                    appName = app.appName,
                    category = app.category,
                    usageSeconds = liveSecs,
                    openCount = 1
                )
            }
        }
    }

    val activeEntries = mergedByDateAndPkg.values.filter {
        it.dateKey in activeDateKeys && (it.usageSeconds > 0 || it.openCount > 0)
    }
    val allEntriesByPkg = mergedByDateAndPkg.values.groupBy { it.packageName }
    val activeByPkg = activeEntries.groupBy { it.packageName }

    val unfilteredTotalSecs = activeEntries.sumOf { it.usageSeconds.coerceAtLeast(0) }
    val normalizedQuery = searchQuery.trim().lowercase(Locale.getDefault())

    val items = activeByPkg.mapNotNull { (pkg, pkgEntries) ->
        val knownApp = appsByPkg[pkg]
        val sample = pkgEntries.first()
        val resolvedCategory = knownApp?.category ?: sample.category
        val resolvedName = knownApp?.appName ?: sample.appName
        if (categoryFilter != null && resolvedCategory != categoryFilter) return@mapNotNull null
        if (normalizedQuery.isNotEmpty() &&
            !resolvedName.lowercase(Locale.getDefault()).contains(normalizedQuery) &&
            !pkg.lowercase(Locale.getDefault()).contains(normalizedQuery)
        ) {
            return@mapNotNull null
        }

        val pkgTotalSecs = pkgEntries.sumOf { it.usageSeconds.coerceAtLeast(0) }
        val pkgTotalOpens = pkgEntries.sumOf { it.openCount.coerceAtLeast(0) }
        val share = if (unfilteredTotalSecs > 0) {
            (pkgTotalSecs.toFloat() / unfilteredTotalSecs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

        val pkgByDate = allEntriesByPkg[pkg].orEmpty().associateBy { it.dateKey }
        val series = windowDates.map { day ->
            val key = day.toString()
            val label = day.dayOfWeek
                .getDisplayName(java.time.format.TextStyle.SHORT, Locale.getDefault())
                .take(2)
                .uppercase(Locale.getDefault())
            PerAppDayMiniBar(
                dateKey = key,
                dayShortLabel = label,
                usageSeconds = pkgByDate[key]?.usageSeconds ?: 0
            )
        }

        PerAppScreenTimeBreakdownItem(
            packageName = pkg,
            appName = resolvedName,
            category = resolvedCategory,
            totalUsageSeconds = pkgTotalSecs,
            totalOpens = pkgTotalOpens,
            shareFraction = share,
            isBlocked = knownApp?.isBlocked ?: false,
            isDistracting = knownApp?.isDistracting ?: (
                resolvedCategory == AppCategory.SOCIAL ||
                    resolvedCategory == AppCategory.ENTERTAINMENT ||
                    resolvedCategory == AppCategory.GAMES
                ),
            dailySeries = series
        )
    }.sortedWith(
        compareByDescending<PerAppScreenTimeBreakdownItem> { it.totalUsageSeconds }
            .thenByDescending { it.totalOpens }
            .thenBy { it.appName.lowercase(Locale.getDefault()) }
    )

    val rangeFormatter = java.time.format.DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
    val rangeLabel = when (period) {
        PerAppBreakdownPeriod.DAY -> formatCalendarDateDisplay(anchorDate.toString(), nowMillis)
        PerAppBreakdownPeriod.WEEK -> "${weekStartDate.format(rangeFormatter).uppercase(Locale.getDefault())} – ${anchorDate.format(rangeFormatter).uppercase(Locale.getDefault())}"
    }

    return PerAppScreenTimeBreakdownSummary(
        period = period,
        rangeLabel = rangeLabel,
        totalUsageSeconds = items.sumOf { it.totalUsageSeconds },
        totalOpens = items.sumOf { it.totalOpens },
        items = items
    )
}




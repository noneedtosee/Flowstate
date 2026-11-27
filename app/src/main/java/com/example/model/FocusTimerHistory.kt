package com.example.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class HistoryDateSortOrder(val label: String) {
    NEWEST_FIRST("NEWEST FIRST"),
    OLDEST_FIRST("OLDEST FIRST")
}

data class FocusTimerHistoryEntry(
    val id: String,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    val intendedDurationSeconds: Int,
    val actualDurationSeconds: Int,
    val modeTitle: String,
    val isLockdownMode: Boolean,
    val completedNaturally: Boolean,
    val earnedPoints: Int
) {
    val completionRatio: Float
        get() = if (intendedDurationSeconds <= 0) 0f
        else (actualDurationSeconds.toFloat() / intendedDurationSeconds.toFloat()).coerceIn(0f, 1f)

    val formattedActual: String
        get() = formatTimerDuration(actualDurationSeconds)

    val formattedIntended: String
        get() = formatTimerDuration(intendedDurationSeconds)

    val formattedStartTime: String
        get() = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(startedAtMillis))

    val dateKey: String
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(startedAtMillis))
}

data class FocusHistoryDateGroup(
    val dateKey: String,
    val displayDate: String,
    val entries: List<FocusTimerHistoryEntry>,
    val usesCount: Int,
    val totalActualSeconds: Int,
    val totalIntendedSeconds: Int
)

data class FocusHistorySummary(
    val totalUses: Int,
    val totalActualSeconds: Int,
    val totalIntendedSeconds: Int,
    val completedCount: Int
)

fun formatTimerDuration(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val hours = safe / 3600
    val mins = (safe % 3600) / 60
    val secs = safe % 60
    return if (hours > 0) {
        String.format(Locale.getDefault(), "%dh %02dm %02ds", hours, mins, secs)
    } else {
        String.format(Locale.getDefault(), "%02d:%02d", mins, secs)
    }
}

fun formatSummaryMinutes(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val hours = safe / 3600
    val mins = (safe % 3600) / 60
    val secs = safe % 60
    return when {
        hours > 0 -> String.format(Locale.getDefault(), "%dh %02dm", hours, mins)
        mins > 0 -> String.format(Locale.getDefault(), "%dm %02ds", mins, secs)
        else -> String.format(Locale.getDefault(), "%ds", secs)
    }
}

fun summarizeFocusHistory(entries: List<FocusTimerHistoryEntry>): FocusHistorySummary {
    return FocusHistorySummary(
        totalUses = entries.size,
        totalActualSeconds = entries.sumOf { it.actualDurationSeconds.coerceAtLeast(0) },
        totalIntendedSeconds = entries.sumOf { it.intendedDurationSeconds.coerceAtLeast(0) },
        completedCount = entries.count { it.completedNaturally }
    )
}

fun groupAndSortFocusHistory(
    entries: List<FocusTimerHistoryEntry>,
    sortOrder: HistoryDateSortOrder,
    nowMillis: Long = System.currentTimeMillis()
): List<FocusHistoryDateGroup> {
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
        val rawList = grouped[key].orEmpty()
        val sortedEntries = when (sortOrder) {
            HistoryDateSortOrder.NEWEST_FIRST -> rawList.sortedByDescending { it.startedAtMillis }
            HistoryDateSortOrder.OLDEST_FIRST -> rawList.sortedBy { it.startedAtMillis }
        }
        val sampleMillis = sortedEntries.first().startedAtMillis
        val baseDisplay = displayFmt.format(Date(sampleMillis)).uppercase(Locale.getDefault())
        val displayLabel = when (key) {
            todayKey -> "TODAY • $baseDisplay"
            yesterdayKey -> "YESTERDAY • $baseDisplay"
            else -> baseDisplay
        }

        FocusHistoryDateGroup(
            dateKey = key,
            displayDate = displayLabel,
            entries = sortedEntries,
            usesCount = sortedEntries.size,
            totalActualSeconds = sortedEntries.sumOf { it.actualDurationSeconds.coerceAtLeast(0) },
            totalIntendedSeconds = sortedEntries.sumOf { it.intendedDurationSeconds.coerceAtLeast(0) }
        )
    }
}

data class DailyFocusBarEntry(
    val dateKey: String,
    val dayShortLabel: String,
    val fullDateLabel: String,
    val totalSeconds: Int,
    val sessionCount: Int,
    val isToday: Boolean
) {
    val totalMinutes: Float
        get() = totalSeconds.coerceAtLeast(0) / 60f

    val roundedMinutes: Int
        get() = kotlin.math.round(totalMinutes).toInt()
}

data class WeeklyFocusChartData(
    val days: List<DailyFocusBarEntry>,
    val totalWeekSeconds: Int,
    val maxDaySeconds: Int,
    val dailyAvgSeconds: Int,
    val weekRangeLabel: String,
    val weekOffset: Int
)

fun computeWeeklyFocusChartData(
    entries: List<FocusTimerHistoryEntry>,
    weekOffset: Int = 0,
    nowMillis: Long = System.currentTimeMillis()
): WeeklyFocusChartData {
    val safeOffset = weekOffset.coerceAtMost(0)
    val zone = java.time.ZoneId.systemDefault()
    val realToday = java.time.Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    val windowEndDate = realToday.plusDays(safeOffset * 7L)
    val windowStartDate = windowEndDate.minusDays(6L)

    val secondsByDate = mutableMapOf<java.time.LocalDate, Int>()
    val countByDate = mutableMapOf<java.time.LocalDate, Int>()

    for (entry in entries) {
        val refMillis = if (entry.startedAtMillis > 0L) entry.startedAtMillis else entry.endedAtMillis
        if (refMillis <= 0L) continue
        val date = java.time.Instant.ofEpochMilli(refMillis).atZone(zone).toLocalDate()
        secondsByDate[date] = (secondsByDate[date] ?: 0) + entry.actualDurationSeconds.coerceAtLeast(0)
        countByDate[date] = (countByDate[date] ?: 0) + 1
    }

    val rangeFormatter = java.time.format.DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
    val fullDateFormatter = java.time.format.DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())

    val days = (0L..6L).map { offset ->
        val date = windowStartDate.plusDays(offset)
        val isToday = date == realToday
        val shortLabel = if (isToday) {
            "TODAY"
        } else {
            date.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, Locale.getDefault())
                .take(3)
                .uppercase(Locale.getDefault())
        }
        DailyFocusBarEntry(
            dateKey = date.toString(),
            dayShortLabel = shortLabel,
            fullDateLabel = date.format(fullDateFormatter).uppercase(Locale.getDefault()),
            totalSeconds = secondsByDate[date] ?: 0,
            sessionCount = countByDate[date] ?: 0,
            isToday = isToday
        )
    }

    val totalWeekSeconds = days.sumOf { it.totalSeconds }
    val maxDaySeconds = days.maxOfOrNull { it.totalSeconds } ?: 0
    val dailyAvgSeconds = totalWeekSeconds / 7
    val weekRangeLabel = "${windowStartDate.format(rangeFormatter).uppercase(Locale.getDefault())} – ${windowEndDate.format(rangeFormatter).uppercase(Locale.getDefault())}"

    return WeeklyFocusChartData(
        days = days,
        totalWeekSeconds = totalWeekSeconds,
        maxDaySeconds = maxDaySeconds,
        dailyAvgSeconds = dailyAvgSeconds,
        weekRangeLabel = weekRangeLabel,
        weekOffset = safeOffset
    )
}


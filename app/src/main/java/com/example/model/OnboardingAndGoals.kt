package com.example.model

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

enum class WeeklyBudgetAlertThreshold {
    NONE,
    APPROACHING_80,
    EXCEEDED_100
}

data class WeeklyScreenTimeGoal(
    val weeklyBudgetMinutes: Int = 1680, // 28h / week (4h / day average)
    val alertAt80Percent: Boolean = true,
    val alertAt100Percent: Boolean = true,
    val lastAlerted80WeekKey: String = "",
    val lastAlerted100WeekKey: String = ""
) {
    val safeBudgetMinutes: Int
        get() = weeklyBudgetMinutes.coerceIn(60, 10080)

    val safeBudgetSeconds: Int
        get() = safeBudgetMinutes * 60
}

data class WeeklyBudgetProgress(
    val weekStartKey: String,
    val weekEndKey: String,
    val usedSeconds: Int,
    val budgetSeconds: Int,
    val usageFraction: Float,
    val percentageUsed: Int,
    val remainingSeconds: Int,
    val overageSeconds: Int,
    val thresholdReached: WeeklyBudgetAlertThreshold
)

data class OnboardingState(
    val hasCompletedOnboarding: Boolean = false,
    val initialWeeklyGoalMinutes: Int = 1680
)

val WEEKLY_BUDGET_PRESETS_MINUTES = listOf(
    840,  // 14h (2h/day)
    1260, // 21h (3h/day)
    1680, // 28h (4h/day)
    2100, // 35h (5h/day)
    2520  // 42h (6h/day)
)

fun currentCalendarWeekStartDate(nowMillis: Long = System.currentTimeMillis()): LocalDate {
    val zone = ZoneId.systemDefault()
    val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    return today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
}

fun computeWeeklyBudgetProgress(
    dailyScreenTimeEntries: List<DailyDeviceScreenTimeEntry>,
    distractingUsage: List<DistractingAppDailyUsage>,
    todayTotalScreenTimeMinutes: Int,
    goal: WeeklyScreenTimeGoal,
    nowMillis: Long = System.currentTimeMillis()
): WeeklyBudgetProgress {
    val zone = ZoneId.systemDefault()
    val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val sunday = monday.plusDays(6L)
    val todayKey = today.toString()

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

    val todayFallbackSecs = (todayTotalScreenTimeMinutes * 60).coerceAtLeast(0)
    totalByDateKey[todayKey] = maxOf(
        totalByDateKey[todayKey] ?: 0,
        distractingByDateKey[todayKey] ?: 0,
        todayFallbackSecs
    )

    var usedSeconds = 0
    for (offset in 0L..6L) {
        val day = monday.plusDays(offset)
        if (day.isAfter(today)) break
        val key = day.toString()
        usedSeconds += maxOf(totalByDateKey[key] ?: 0, distractingByDateKey[key] ?: 0)
    }

    val budgetSeconds = goal.safeBudgetSeconds
    val rawFraction = if (budgetSeconds > 0) usedSeconds.toFloat() / budgetSeconds.toFloat() else 0f
    val percentageUsed = (rawFraction * 100f).roundToInt().coerceAtLeast(0)
    val remainingSeconds = (budgetSeconds - usedSeconds).coerceAtLeast(0)
    val overageSeconds = (usedSeconds - budgetSeconds).coerceAtLeast(0)

    val threshold = when {
        usedSeconds >= budgetSeconds -> WeeklyBudgetAlertThreshold.EXCEEDED_100
        rawFraction >= 0.80f -> WeeklyBudgetAlertThreshold.APPROACHING_80
        else -> WeeklyBudgetAlertThreshold.NONE
    }

    return WeeklyBudgetProgress(
        weekStartKey = monday.toString(),
        weekEndKey = sunday.toString(),
        usedSeconds = usedSeconds,
        budgetSeconds = budgetSeconds,
        usageFraction = rawFraction.coerceIn(0f, 1f),
        percentageUsed = percentageUsed,
        remainingSeconds = remainingSeconds,
        overageSeconds = overageSeconds,
        thresholdReached = threshold
    )
}

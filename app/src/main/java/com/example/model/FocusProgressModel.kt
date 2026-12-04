package com.example.model

enum class FocusIntensity(
    val code: String,
    val displayName: String,
    val subtitle: String,
    val focusMultiplier: Float
) {
    LIGHT("1.0x", "Calm", "Gentle block", 1.0f),
    STANDARD("1.25x", "Focused", "Balanced depth", 1.25f),
    DEEP("1.5x", "Deep", "Full immersion", 1.5f)
}

enum class FocusTier(val tierName: String, val thresholdPoints: Int) {
    INITIATE("Mindful Starter", 0),
    PRACTITIONER("Steady Focus", 150),
    ARCHITECT("Deep Worker", 350),
    MASTER("Monochrome Master", 750),
    APEX("Apex Clarity", 1500)
}

data class FocusPointEvent(
    val id: String,
    val timestamp: Long,
    val pointsDelta: Int,
    val reason: String,
    val category: String // "SESSION", "STREAK", "GOAL"
)

data class FocusMilestone(
    val id: String,
    val title: String,
    val description: String,
    val isUnlocked: Boolean = false
)

val defaultMilestones = listOf(
    FocusMilestone("M1", "First Deep Block", "Completed an uninterrupted 25-minute focus session.", false),
    FocusMilestone("M2", "Digital Minimalist", "Kept daily distracting time under budget.", false),
    FocusMilestone("M3", "Streak Architect", "Earned 250 focus points in daily clarity goals.", false),
    FocusMilestone("M4", "Apex Clarity", "Reached 1,500 lifetime focus points.", false)
)

val defaultFocusEvents: List<FocusPointEvent> = emptyList()

const val DEFAULT_DAILY_BREAK_PASSES = 6

fun currentLocalDateKey(nowMillis: Long = System.currentTimeMillis()): String {
    val zone = java.time.ZoneId.systemDefault()
    return java.time.Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate().toString()
}

data class FocusProgressState(
    val careerPoints: Int = 0,
    val pointsEarnedToday: Int = 0,
    val dailyGoalPoints: Int = 100,
    val dailyFocusGoalMinutes: Int = 30,
    val consecutiveDayStreak: Int = 0,
    val currentIntensity: FocusIntensity = FocusIntensity.STANDARD,
    val milestones: List<FocusMilestone> = defaultMilestones,
    val recentPointEvents: List<FocusPointEvent> = defaultFocusEvents,
    val lastCheckInTimestamp: Long = 0L,
    val emergencySnoozePasses: Int = DEFAULT_DAILY_BREAK_PASSES,
    val dailyResetDateKey: String = currentLocalDateKey(),
    val temptationsResistedToday: Int = 0,
    val lifetimeTemptationsResisted: Int = 0,
    val shieldsTriggeredToday: Int = 0,
    val activeShieldPresetId: String = ShieldPreset.CUSTOM.id
) {
    val currentTier: FocusTier
        get() = when {
            careerPoints >= FocusTier.APEX.thresholdPoints -> FocusTier.APEX
            careerPoints >= FocusTier.MASTER.thresholdPoints -> FocusTier.MASTER
            careerPoints >= FocusTier.ARCHITECT.thresholdPoints -> FocusTier.ARCHITECT
            careerPoints >= FocusTier.PRACTITIONER.thresholdPoints -> FocusTier.PRACTITIONER
            else -> FocusTier.INITIATE
        }

    val dailyGoalProgress: Float
        get() = if (dailyGoalPoints <= 0) 1f
        else (pointsEarnedToday.toFloat() / dailyGoalPoints.toFloat()).coerceIn(0f, 1f)

    val isDailyGoalReached: Boolean
        get() = pointsEarnedToday >= dailyGoalPoints

    val baselineAveragePoints: Int = 0

    val deltaFromBaseline: Int
        get() = careerPoints - baselineAveragePoints

    val focusPercentileLabel: String
        get() = when {
            careerPoints >= 350 -> "TOP 1% CLARITY"
            careerPoints >= 240 -> "TOP 5% FOCUS"
            careerPoints >= 140 -> "TOP 15% STEADY"
            careerPoints >= 75 -> "TOP 35% ACTIVE"
            else -> "RISING FOCUS"
        }

    fun hasClaimedDailyCheckInToday(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (lastCheckInTimestamp <= 0L) return false
        val zone = java.time.ZoneId.systemDefault()
        val lastDate = java.time.Instant.ofEpochMilli(lastCheckInTimestamp).atZone(zone).toLocalDate()
        val currentDate = java.time.Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        return lastDate == currentDate
    }
}

data class FocusStreakDayStatus(
    val dateKey: String,
    val dayInitial: String,
    val focusedSeconds: Int,
    val goalSeconds: Int,
    val isGoalMet: Boolean,
    val isToday: Boolean
)

data class FocusStreakSummary(
    val currentStreakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val todayFocusedSeconds: Int = 0,
    val dailyGoalMinutes: Int = 30,
    val isGoalMetToday: Boolean = false,
    val isStreakAtRiskToday: Boolean = false,
    val last7Days: List<FocusStreakDayStatus> = emptyList()
) {
    val goalSeconds: Int
        get() = dailyGoalMinutes.coerceAtLeast(1) * 60

    val todayProgress: Float
        get() = if (goalSeconds <= 0) 1f
        else (todayFocusedSeconds.toFloat() / goalSeconds.toFloat()).coerceIn(0f, 1f)

    val remainingSecondsToday: Int
        get() = (goalSeconds - todayFocusedSeconds).coerceAtLeast(0)
}

fun computeFocusDurationStreak(
    focusEntries: List<FocusTimerHistoryEntry>,
    dailyGoalMinutes: Int,
    liveElapsedTodaySeconds: Int = 0,
    nowMillis: Long = System.currentTimeMillis()
): FocusStreakSummary {
    val safeGoalMinutes = dailyGoalMinutes.coerceIn(5, 360)
    val goalSeconds = safeGoalMinutes * 60
    val zone = java.time.ZoneId.systemDefault()
    val today = java.time.Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    val yesterday = today.minusDays(1)

    val secondsByDate = mutableMapOf<java.time.LocalDate, Int>()
    for (entry in focusEntries) {
        val actualSecs = entry.actualDurationSeconds.coerceAtLeast(0)
        if (actualSecs <= 0) continue
        val refMillis = if (entry.startedAtMillis > 0L) entry.startedAtMillis else entry.endedAtMillis
        if (refMillis <= 0L) continue
        val date = java.time.Instant.ofEpochMilli(refMillis).atZone(zone).toLocalDate()
        secondsByDate[date] = (secondsByDate[date] ?: 0) + actualSecs
    }

    if (liveElapsedTodaySeconds > 0) {
        secondsByDate[today] = (secondsByDate[today] ?: 0) + liveElapsedTodaySeconds
    }

    val todayFocusedSeconds = secondsByDate[today] ?: 0
    val isGoalMetToday = todayFocusedSeconds >= goalSeconds
    val isGoalMetYesterday = (secondsByDate[yesterday] ?: 0) >= goalSeconds

    // Current consecutive streak: includes today if met, otherwise preserves run through yesterday
    var currentStreak = 0
    var cursor: java.time.LocalDate? = when {
        isGoalMetToday -> today
        isGoalMetYesterday -> yesterday
        else -> null
    }
    while (cursor != null && (secondsByDate[cursor] ?: 0) >= goalSeconds) {
        currentStreak++
        cursor = cursor.minusDays(1)
    }

    // Best historical streak across all qualifying dates
    val qualifyingDates = secondsByDate.entries
        .filter { it.value >= goalSeconds }
        .map { it.key }
        .sorted()
    var bestStreak = currentStreak
    var run = 0
    var prevDate: java.time.LocalDate? = null
    for (date in qualifyingDates) {
        run = if (prevDate != null && prevDate.plusDays(1) == date) {
            run + 1
        } else {
            1
        }
        if (run > bestStreak) {
            bestStreak = run
        }
        prevDate = date
    }

    val last7Days = (6L downTo 0L).map { offset ->
        val day = today.minusDays(offset)
        val focused = secondsByDate[day] ?: 0
        val initial = day.dayOfWeek
            .getDisplayName(java.time.format.TextStyle.NARROW, java.util.Locale.getDefault())
            .uppercase(java.util.Locale.getDefault())
        FocusStreakDayStatus(
            dateKey = day.toString(),
            dayInitial = initial,
            focusedSeconds = focused,
            goalSeconds = goalSeconds,
            isGoalMet = focused >= goalSeconds,
            isToday = day == today
        )
    }

    return FocusStreakSummary(
        currentStreakDays = currentStreak,
        bestStreakDays = bestStreak,
        todayFocusedSeconds = todayFocusedSeconds,
        dailyGoalMinutes = safeGoalMinutes,
        isGoalMetToday = isGoalMetToday,
        isStreakAtRiskToday = !isGoalMetToday && currentStreak > 0,
        last7Days = last7Days
    )
}

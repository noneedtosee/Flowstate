package com.example.wear.model

import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

data class WatchTopApp(
    val name: String,
    val minutes: Int,
    val isBlocked: Boolean
)

data class WatchFocusSessionRecord(
    val id: String,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    val intendedDurationSeconds: Int,
    val actualDurationSeconds: Int,
    val modeTitle: String,
    val isLockdownMode: Boolean = true,
    val completedNaturally: Boolean = true,
    val earnedPoints: Int = 0
) {
    val dateKey: String
        get() = currentWatchDateKey(if (startedAtMillis > 0L) startedAtMillis else endedAtMillis)

    val actualMinutes: Int
        get() = (actualDurationSeconds / 60).coerceAtLeast(if (actualDurationSeconds >= 30) 1 else 0)

    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("id", id)
        put("startedAtMillis", startedAtMillis)
        put("endedAtMillis", endedAtMillis)
        put("intendedDurationSeconds", intendedDurationSeconds)
        put("actualDurationSeconds", actualDurationSeconds)
        put("modeTitle", modeTitle)
        put("isLockdownMode", isLockdownMode)
        put("completedNaturally", completedNaturally)
        put("earnedPoints", earnedPoints)
    }

    companion object {
        fun fromJsonObject(obj: JSONObject): WatchFocusSessionRecord? {
            val id = obj.optString("id", "").trim()
            val started = obj.optLong("startedAtMillis", 0L)
            val ended = obj.optLong("endedAtMillis", 0L)
            if (id.isEmpty() || ended <= 0L) return null
            return WatchFocusSessionRecord(
                id = id,
                startedAtMillis = if (started > 0L) started else ended,
                endedAtMillis = ended,
                intendedDurationSeconds = obj.optInt("intendedDurationSeconds", 0).coerceAtLeast(1),
                actualDurationSeconds = obj.optInt("actualDurationSeconds", 0).coerceAtLeast(0),
                modeTitle = obj.optString("modeTitle", "Pomodoro").ifBlank { "Pomodoro" },
                isLockdownMode = obj.optBoolean("isLockdownMode", true),
                completedNaturally = obj.optBoolean("completedNaturally", true),
                earnedPoints = obj.optInt("earnedPoints", 0).coerceAtLeast(0)
            )
        }
    }
}

data class WatchSyncUploadPayload(
    val dateKey: String,
    val updatedAtMillis: Long,
    val watchCareerPoints: Int,
    val watchPointsEarnedToday: Int,
    val lastCheckInTimestamp: Long,
    val completedSessions: List<WatchFocusSessionRecord>
) {
    fun toJson(): String = JSONObject().apply {
        put("dateKey", dateKey)
        put("updatedAtMillis", updatedAtMillis)
        put("watchCareerPoints", watchCareerPoints)
        put("watchPointsEarnedToday", watchPointsEarnedToday)
        put("lastCheckInTimestamp", lastCheckInTimestamp)
        put(
            "completedSessions",
            JSONArray().apply {
                completedSessions.forEach { put(it.toJsonObject()) }
            }
        )
    }.toString()
}

data class WatchSnapshot(
    val updatedAtMillis: Long = 0L,
    val dateKey: String = currentWatchDateKey(),
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val modeTitle: String = "Deep Work",
    val durationMinutes: Int = 25,
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val stintEndTimeMillis: Long = 0L,
    val startedAtMillis: Long = 0L,
    val isLockdownMode: Boolean = true,
    val careerPoints: Int = 0,
    val pointsEarnedToday: Int = 0,
    val dailyGoalPoints: Int = 100,
    val dailyFocusGoalMinutes: Int = 30,
    val todayFocusedSeconds: Int = 0,
    val streakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val hasClaimedDailyCheckInToday: Boolean = false,
    val lastCheckInTimestamp: Long = 0L,
    val focusScore: Int = 95,
    val todayScreenTimeMinutes: Int = 0,
    val savedTimeMinutes: Int = 0,
    val weeklyBudgetMinutes: Int = 1680,
    val weeklyUsedMinutes: Int = 0,
    val weeklyPercentageUsed: Int = 0,
    val shieldedAppsCount: Int = 0,
    val temptationsResistedToday: Int = 0,
    val activeBreakCount: Int = 0,
    val topApps: List<WatchTopApp> = emptyList(),
    val syncedWatchSessionIds: List<String> = emptyList(),
    val completedSessions: List<WatchFocusSessionRecord> = emptyList()
) {
    val sessionProgress: Float
        get() = if (!isRunning || totalSeconds <= 0) 0f
        else ((totalSeconds - remainingSeconds).toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)

    val dailyFocusGoalSeconds: Int
        get() = dailyFocusGoalMinutes.coerceIn(5, 360) * 60

    val dailyFocusGoalProgress: Float
        get() = if (dailyFocusGoalSeconds <= 0) 1f
        else (todayFocusedSeconds.toFloat() / dailyFocusGoalSeconds.toFloat()).coerceIn(0f, 1f)

    val isDailyGoalMet: Boolean
        get() = todayFocusedSeconds >= dailyFocusGoalSeconds

    val remainingGoalMinutesToday: Int
        get() = ((dailyFocusGoalSeconds - todayFocusedSeconds).coerceAtLeast(0) + 59) / 60

    val todayFocusedMinutes: Int
        get() = todayFocusedSeconds / 60

    val tierName: String
        get() = when {
            careerPoints >= 1500 -> "Apex Clarity"
            careerPoints >= 750 -> "Monochrome Master"
            careerPoints >= 350 -> "Deep Worker"
            careerPoints >= 150 -> "Steady Focus"
            else -> "Mindful Starter"
        }

    val formattedRemaining: String
        get() = formatWatchClock(remainingSeconds)

    val formattedTodayScreenTime: String
        get() = formatWatchHoursMinutes(todayScreenTimeMinutes)

    val formattedSavedTime: String
        get() = "+${formatWatchHoursMinutes(savedTimeMinutes)}"

    val formattedWeeklyUsed: String
        get() = formatWatchHoursMinutes(weeklyUsedMinutes)

    val formattedWeeklyBudget: String
        get() = formatWatchHoursMinutes(weeklyBudgetMinutes)

    fun toJson(): String {
        val appsArr = JSONArray().apply {
            topApps.forEach { app ->
                put(
                    JSONObject().apply {
                        put("name", app.name)
                        put("mins", app.minutes)
                        put("blocked", app.isBlocked)
                    }
                )
            }
        }
        val syncedIdsArr = JSONArray().apply {
            syncedWatchSessionIds.forEach { put(it) }
        }
        val sessionsArr = JSONArray().apply {
            completedSessions.forEach { put(it.toJsonObject()) }
        }
        return JSONObject().apply {
            put("updatedAtMillis", updatedAtMillis)
            put("dateKey", dateKey)
            put("isRunning", isRunning)
            put("isPaused", isPaused)
            put("modeTitle", modeTitle)
            put("durationMinutes", durationMinutes)
            put("totalSeconds", totalSeconds)
            put("remainingSeconds", remainingSeconds)
            put("stintEndTimeMillis", stintEndTimeMillis)
            put("startedAtMillis", startedAtMillis)
            put("isLockdownMode", isLockdownMode)
            put("careerPoints", careerPoints)
            put("pointsEarnedToday", pointsEarnedToday)
            put("dailyGoalPoints", dailyGoalPoints)
            put("dailyFocusGoalMinutes", dailyFocusGoalMinutes)
            put("todayFocusedSeconds", todayFocusedSeconds)
            put("streakDays", streakDays)
            put("bestStreakDays", bestStreakDays)
            put("hasClaimedDailyCheckInToday", hasClaimedDailyCheckInToday)
            put("lastCheckInTimestamp", lastCheckInTimestamp)
            put("focusScore", focusScore)
            put("todayScreenTimeMinutes", todayScreenTimeMinutes)
            put("savedTimeMinutes", savedTimeMinutes)
            put("weeklyBudgetMinutes", weeklyBudgetMinutes)
            put("weeklyUsedMinutes", weeklyUsedMinutes)
            put("weeklyPercentageUsed", weeklyPercentageUsed)
            put("shieldedAppsCount", shieldedAppsCount)
            put("temptationsResistedToday", temptationsResistedToday)
            put("activeBreakCount", activeBreakCount)
            put("topApps", appsArr)
            put("syncedWatchSessionIds", syncedIdsArr)
            put("completedSessions", sessionsArr)
        }.toString()
    }

    companion object {
        fun fromJson(raw: String, nowMillis: Long = System.currentTimeMillis()): WatchSnapshot? {
            return try {
                val obj = JSONObject(raw)
                val appsList = mutableListOf<WatchTopApp>()
                val appsArr = obj.optJSONArray("topApps")
                if (appsArr != null) {
                    for (i in 0 until appsArr.length()) {
                        val item = appsArr.optJSONObject(i) ?: continue
                        val name = item.optString("name", "").trim()
                        if (name.isNotEmpty()) {
                            appsList.add(
                                WatchTopApp(
                                    name = name,
                                    minutes = item.optInt("mins", 0).coerceAtLeast(0),
                                    isBlocked = item.optBoolean("blocked", false)
                                )
                            )
                        }
                    }
                }
                val syncedIds = mutableListOf<String>()
                val syncedArr = obj.optJSONArray("syncedWatchSessionIds")
                if (syncedArr != null) {
                    for (i in 0 until syncedArr.length()) {
                        val sid = syncedArr.optString(i, "").trim()
                        if (sid.isNotEmpty()) syncedIds.add(sid)
                    }
                }
                val sessionList = mutableListOf<WatchFocusSessionRecord>()
                val sessionsArr = obj.optJSONArray("completedSessions")
                if (sessionsArr != null) {
                    for (i in 0 until sessionsArr.length()) {
                        val item = sessionsArr.optJSONObject(i) ?: continue
                        WatchFocusSessionRecord.fromJsonObject(item)?.let { sessionList.add(it) }
                    }
                }

                val isRunning = obj.optBoolean("isRunning", false)
                val isPaused = obj.optBoolean("isPaused", false)
                val totalSeconds = obj.optInt("totalSeconds", 25 * 60).coerceAtLeast(10)
                val endMs = obj.optLong("stintEndTimeMillis", 0L)
                val rawRemaining = obj.optInt("remainingSeconds", totalSeconds).coerceAtLeast(0)
                val computedRemaining = if (isRunning && !isPaused && endMs > 0L) {
                    ((endMs - nowMillis + 999L) / 1000L).toInt().coerceIn(0, totalSeconds)
                } else {
                    rawRemaining
                }
                WatchSnapshot(
                    updatedAtMillis = obj.optLong("updatedAtMillis", 0L),
                    dateKey = obj.optString("dateKey", currentWatchDateKey(nowMillis)),
                    isRunning = isRunning && (isPaused || computedRemaining > 0),
                    isPaused = isPaused,
                    modeTitle = obj.optString("modeTitle", "Deep Work"),
                    durationMinutes = obj.optInt("durationMinutes", 25).coerceIn(5, 180),
                    totalSeconds = totalSeconds,
                    remainingSeconds = computedRemaining,
                    stintEndTimeMillis = endMs,
                    startedAtMillis = obj.optLong("startedAtMillis", 0L),
                    isLockdownMode = obj.optBoolean("isLockdownMode", true),
                    careerPoints = obj.optInt("careerPoints", 0).coerceAtLeast(0),
                    pointsEarnedToday = obj.optInt("pointsEarnedToday", 0).coerceAtLeast(0),
                    dailyGoalPoints = obj.optInt("dailyGoalPoints", 100).coerceAtLeast(10),
                    dailyFocusGoalMinutes = obj.optInt("dailyFocusGoalMinutes", 30).coerceIn(5, 360),
                    todayFocusedSeconds = obj.optInt("todayFocusedSeconds", 0).coerceAtLeast(0),
                    streakDays = obj.optInt("streakDays", 0).coerceAtLeast(0),
                    bestStreakDays = obj.optInt("bestStreakDays", 0).coerceAtLeast(0),
                    hasClaimedDailyCheckInToday = obj.optBoolean("hasClaimedDailyCheckInToday", false),
                    lastCheckInTimestamp = obj.optLong("lastCheckInTimestamp", 0L),
                    focusScore = obj.optInt("focusScore", 95).coerceIn(0, 100),
                    todayScreenTimeMinutes = obj.optInt("todayScreenTimeMinutes", 0).coerceAtLeast(0),
                    savedTimeMinutes = obj.optInt("savedTimeMinutes", 0).coerceAtLeast(0),
                    weeklyBudgetMinutes = obj.optInt("weeklyBudgetMinutes", 1680).coerceIn(60, 10080),
                    weeklyUsedMinutes = obj.optInt("weeklyUsedMinutes", 0).coerceAtLeast(0),
                    weeklyPercentageUsed = obj.optInt("weeklyPercentageUsed", 0).coerceAtLeast(0),
                    shieldedAppsCount = obj.optInt("shieldedAppsCount", 0).coerceAtLeast(0),
                    temptationsResistedToday = obj.optInt("temptationsResistedToday", 0).coerceAtLeast(0),
                    activeBreakCount = obj.optInt("activeBreakCount", 0).coerceAtLeast(0),
                    topApps = appsList,
                    syncedWatchSessionIds = syncedIds,
                    completedSessions = sessionList
                )
            } catch (_: Exception) {
                null
            }
        }
    }
}

data class DiscoveredPhone(
    val name: String,
    val host: String,
    val port: Int = 8765
)

data class WatchUiState(
    val snapshot: WatchSnapshot = WatchSnapshot(),
    val watchSessions: List<WatchFocusSessionRecord> = emptyList(),
    val syncedSessionIds: Set<String> = emptySet(),
    val pendingCheckInTimestamp: Long = 0L,
    val connectedPhoneName: String? = null,
    val directPhoneHost: String? = null,
    val directPhonePort: Int = 8765,
    val directPhoneName: String? = null,
    val discoveredPhones: List<DiscoveredPhone> = emptyList(),
    val isDiscoveringPhones: Boolean = false,
    val pairingError: String? = null,
    val cloudUserEmail: String? = null,
    val isCloudConfigured: Boolean = false,
    val isCloudSyncing: Boolean = false,
    val lastSyncedAtMillis: Long = 0L,
    val isSyncing: Boolean = false,
    val statusMessage: String? = null
) {
    val hasDirectWifiLink: Boolean
        get() = !directPhoneHost.isNullOrBlank()

    val isCloudConnected: Boolean
        get() = !cloudUserEmail.isNullOrBlank()

    val isPhoneConnected: Boolean
        get() = !connectedPhoneName.isNullOrBlank() || hasDirectWifiLink || isCloudConnected

    val unsyncedSessions: List<WatchFocusSessionRecord>
        get() = watchSessions.filter { it.id !in syncedSessionIds }

    val unsyncedSessionCount: Int
        get() = unsyncedSessions.size
}

fun currentWatchDateKey(nowMillis: Long = System.currentTimeMillis()): String {
    return Instant.ofEpochMilli(nowMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .toString()
}

fun formatWatchClock(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format(Locale.getDefault(), "%02d:%02d", mins, secs)
}

fun formatWatchHoursMinutes(totalMinutes: Int): String {
    val safe = totalMinutes.coerceAtLeast(0)
    val hours = safe / 60
    val mins = safe % 60
    return if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
}

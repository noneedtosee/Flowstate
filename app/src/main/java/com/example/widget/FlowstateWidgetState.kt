package com.example.widget

import android.content.Context
import android.text.format.DateFormat
import android.util.Log
import androidx.glance.appwidget.updateAll
import com.example.model.AppItem
import com.example.model.DailyScreenTimeStats
import com.example.model.FocusProgressState
import com.example.model.FocusSession
import com.example.model.FocusTimerHistoryEntry
import com.example.model.computeFocusDurationStreak
import com.example.model.currentLocalDateKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.Date

data class FlowstateWidgetSnapshot(
    val updatedAtMillis: Long = 0L,
    val dateKey: String = currentLocalDateKey(),
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val modeTitle: String = "Deep Work",
    val durationMinutes: Int = 25,
    val remainingSeconds: Int = 25 * 60,
    val stintEndTimeMillis: Long = 0L,
    val careerPoints: Int = 0,
    val pointsEarnedToday: Int = 0,
    val dailyFocusGoalMinutes: Int = 30,
    val todayFocusedSeconds: Int = 0,
    val streakDays: Int = 0,
    val focusScore: Int = 95,
    val todayScreenTimeMinutes: Int = 0,
    val savedTimeMinutes: Int = 0,
    val hasClaimedDailyCheckInToday: Boolean = false,
    val shieldedAppsCount: Int = 0,
    val temptationsResistedToday: Int = 0,
    val activeBreakCount: Int = 0
) {
    val todayFocusedMinutes: Int
        get() = todayFocusedSeconds / 60

    val isDailyGoalMet: Boolean
        get() = todayFocusedMinutes >= dailyFocusGoalMinutes.coerceIn(5, 360)

    fun liveRemainingMinutes(nowMillis: Long = System.currentTimeMillis()): Int {
        val secs = if (isRunning && !isPaused && stintEndTimeMillis > 0L) {
            ((stintEndTimeMillis - nowMillis).coerceAtLeast(0L) / 1000L).toInt()
        } else {
            remainingSeconds.coerceAtLeast(0)
        }
        return ((secs + 59) / 60).coerceAtLeast(1)
    }

    fun formatEndTime(context: Context): String {
        if (stintEndTimeMillis <= 0L) return ""
        return try {
            DateFormat.getTimeFormat(context).format(Date(stintEndTimeMillis))
        } catch (_: Exception) {
            ""
        }
    }

    fun toJson(): String {
        return JSONObject().apply {
            put("updatedAtMillis", updatedAtMillis)
            put("dateKey", dateKey)
            put("isRunning", isRunning)
            put("isPaused", isPaused)
            put("modeTitle", modeTitle)
            put("durationMinutes", durationMinutes)
            put("remainingSeconds", remainingSeconds)
            put("stintEndTimeMillis", stintEndTimeMillis)
            put("careerPoints", careerPoints)
            put("pointsEarnedToday", pointsEarnedToday)
            put("dailyFocusGoalMinutes", dailyFocusGoalMinutes)
            put("todayFocusedSeconds", todayFocusedSeconds)
            put("streakDays", streakDays)
            put("focusScore", focusScore)
            put("todayScreenTimeMinutes", todayScreenTimeMinutes)
            put("savedTimeMinutes", savedTimeMinutes)
            put("hasClaimedDailyCheckInToday", hasClaimedDailyCheckInToday)
            put("shieldedAppsCount", shieldedAppsCount)
            put("temptationsResistedToday", temptationsResistedToday)
            put("activeBreakCount", activeBreakCount)
        }.toString()
    }

    companion object {
        fun fromJson(raw: String, nowMillis: Long = System.currentTimeMillis()): FlowstateWidgetSnapshot? {
            return try {
                val obj = JSONObject(raw)
                val todayKey = currentLocalDateKey(nowMillis)
                val storedDateKey = obj.optString("dateKey", todayKey)
                val sameDay = storedDateKey == todayKey

                val rawRunning = obj.optBoolean("isRunning", false)
                val rawPaused = obj.optBoolean("isPaused", false)
                val endMs = obj.optLong("stintEndTimeMillis", 0L)
                val storedRemaining = obj.optInt("remainingSeconds", 25 * 60).coerceAtLeast(0)
                val liveRemaining = if (rawRunning && !rawPaused && endMs > 0L) {
                    ((endMs - nowMillis + 999L) / 1000L).toInt().coerceAtLeast(0)
                } else {
                    storedRemaining
                }
                val stillRunning = rawRunning && (rawPaused || liveRemaining > 0)

                FlowstateWidgetSnapshot(
                    updatedAtMillis = obj.optLong("updatedAtMillis", 0L),
                    dateKey = todayKey,
                    isRunning = stillRunning,
                    isPaused = rawPaused && stillRunning,
                    modeTitle = obj.optString("modeTitle", "Deep Work"),
                    durationMinutes = obj.optInt("durationMinutes", 25).coerceIn(5, 180),
                    remainingSeconds = liveRemaining,
                    stintEndTimeMillis = endMs,
                    careerPoints = obj.optInt("careerPoints", 0).coerceAtLeast(0),
                    pointsEarnedToday = if (sameDay) obj.optInt("pointsEarnedToday", 0).coerceAtLeast(0) else 0,
                    dailyFocusGoalMinutes = obj.optInt("dailyFocusGoalMinutes", 30).coerceIn(5, 360),
                    todayFocusedSeconds = if (sameDay) obj.optInt("todayFocusedSeconds", 0).coerceAtLeast(0) else 0,
                    streakDays = obj.optInt("streakDays", 0).coerceAtLeast(0),
                    focusScore = obj.optInt("focusScore", 95).coerceIn(0, 100),
                    todayScreenTimeMinutes = if (sameDay) obj.optInt("todayScreenTimeMinutes", 0).coerceAtLeast(0) else 0,
                    savedTimeMinutes = if (sameDay) obj.optInt("savedTimeMinutes", 0).coerceAtLeast(0) else 0,
                    hasClaimedDailyCheckInToday = if (sameDay) obj.optBoolean("hasClaimedDailyCheckInToday", false) else false,
                    shieldedAppsCount = obj.optInt("shieldedAppsCount", 0).coerceAtLeast(0),
                    temptationsResistedToday = if (sameDay) obj.optInt("temptationsResistedToday", 0).coerceAtLeast(0) else 0,
                    activeBreakCount = if (sameDay) obj.optInt("activeBreakCount", 0).coerceAtLeast(0) else 0
                )
            } catch (_: Exception) {
                null
            }
        }
    }
}

object FlowstateWidgetStateStore {

    private const val PREFS_NAME = "flowstate_widget_cache"
    private const val KEY_SNAPSHOT_JSON = "widget_snapshot_json"

    private val updateScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    private var pendingUpdateJob: Job? = null

    fun buildSnapshot(
        session: FocusSession,
        progress: FocusProgressState,
        stats: DailyScreenTimeStats,
        focusHistory: List<FocusTimerHistoryEntry>,
        apps: List<AppItem> = emptyList(),
        snoozedApps: Map<String, Long> = emptyMap(),
        nowMillis: Long = System.currentTimeMillis()
    ): FlowstateWidgetSnapshot {
        val streakSummary = computeFocusDurationStreak(
            focusEntries = focusHistory,
            dailyGoalMinutes = progress.dailyFocusGoalMinutes,
            liveElapsedTodaySeconds = 0,
            nowMillis = nowMillis
        )
        val liveRemaining = if (session.isRunning && !session.isPaused && session.stintEndTimeMillis > 0L) {
            ((session.stintEndTimeMillis - nowMillis + 999L) / 1000L).toInt()
                .coerceIn(0, session.totalSeconds.coerceAtLeast(1))
        } else {
            session.remainingSeconds.coerceAtLeast(0)
        }
        return FlowstateWidgetSnapshot(
            updatedAtMillis = nowMillis,
            dateKey = currentLocalDateKey(nowMillis),
            isRunning = session.isRunning,
            isPaused = session.isPaused,
            modeTitle = session.mode.title,
            durationMinutes = session.durationMinutes,
            remainingSeconds = liveRemaining,
            stintEndTimeMillis = session.stintEndTimeMillis,
            careerPoints = progress.careerPoints,
            pointsEarnedToday = progress.pointsEarnedToday,
            dailyFocusGoalMinutes = progress.dailyFocusGoalMinutes,
            todayFocusedSeconds = streakSummary.todayFocusedSeconds,
            streakDays = maxOf(progress.consecutiveDayStreak, streakSummary.currentStreakDays),
            focusScore = stats.focusScore,
            todayScreenTimeMinutes = stats.totalScreenTimeMinutes,
            savedTimeMinutes = stats.savedTimeMinutes,
            hasClaimedDailyCheckInToday = progress.hasClaimedDailyCheckInToday(nowMillis),
            shieldedAppsCount = apps.count { it.isBlocked },
            temptationsResistedToday = progress.temptationsResistedToday,
            activeBreakCount = snoozedApps.count { (_, expiresAt) -> expiresAt > nowMillis }
        )
    }

    fun saveFromRepository(
        context: Context,
        session: FocusSession,
        progress: FocusProgressState,
        stats: DailyScreenTimeStats,
        focusHistory: List<FocusTimerHistoryEntry>,
        apps: List<AppItem> = emptyList(),
        snoozedApps: Map<String, Long> = emptyMap(),
        nowMillis: Long = System.currentTimeMillis()
    ) {
        try {
            val snapshot = buildSnapshot(
                session = session,
                progress = progress,
                stats = stats,
                focusHistory = focusHistory,
                apps = apps,
                snoozedApps = snoozedApps,
                nowMillis = nowMillis
            )
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_SNAPSHOT_JSON, snapshot.toJson())
                .apply()
        } catch (_: Throwable) {
        }
    }

    fun readSnapshot(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ): FlowstateWidgetSnapshot {
        return try {
            val raw = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_SNAPSHOT_JSON, null)
            if (!raw.isNullOrBlank()) {
                FlowstateWidgetSnapshot.fromJson(raw, nowMillis) ?: FlowstateWidgetSnapshot()
            } else {
                FlowstateWidgetSnapshot()
            }
        } catch (_: Throwable) {
            FlowstateWidgetSnapshot()
        }
    }

    fun scheduleUpdate(context: Context, debounceMs: Long = 180L) {
        val appContext = context.applicationContext
        pendingUpdateJob?.cancel()
        pendingUpdateJob = updateScope.launch {
            if (debounceMs > 0L) {
                delay(debounceMs)
            }
            updateWidgetsNow(appContext)
        }
    }

    suspend fun updateWidgetsNow(context: Context) {
        val appContext = context.applicationContext
        try {
            FlowstateFocusWidget().updateAll(appContext)
        } catch (t: Throwable) {
            Log.d("FlowstateWidget", "Skip FlowstateFocusWidget update: ${t.message}")
        }
        try {
            FlowstateQuickBarWidget().updateAll(appContext)
        } catch (t: Throwable) {
            Log.d("FlowstateWidget", "Skip FlowstateQuickBarWidget update: ${t.message}")
        }
    }
}

fun formatWidgetMinutes(totalMinutes: Int): String {
    val safe = totalMinutes.coerceAtLeast(0)
    val h = safe / 60
    val m = safe % 60
    return if (h > 0) "${h}h ${m}m" else "${m}m"
}

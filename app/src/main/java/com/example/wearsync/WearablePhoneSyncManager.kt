package com.example.wearsync

import android.content.Context
import com.example.cloud.CloudBackupRepository
import com.example.data.OpalRepository
import com.example.model.AppItem
import com.example.model.DailyScreenTimeStats
import com.example.model.FocusProgressState
import com.example.model.FocusSession
import com.example.model.FocusTimerHistoryEntry
import com.example.model.WeeklyScreenTimeGoal
import com.example.model.computeFocusDurationStreak
import com.example.model.computeWeeklyBudgetProgress
import com.example.model.currentLocalDateKey
import com.example.widget.FlowstateWidgetStateStore
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

object WearablePhoneSyncManager {

    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var pendingSyncJob: Job? = null

    @Volatile
    private var pendingCloudSyncJob: Job? = null

    @androidx.annotation.VisibleForTesting
    internal fun cancelPendingForTests() {
        pendingSyncJob?.cancel()
        pendingSyncJob = null
        pendingCloudSyncJob?.cancel()
        pendingCloudSyncJob = null
    }

    fun scheduleSync(context: Context, debounceMs: Long = 150L) {
        val appContext = context.applicationContext
        pendingSyncJob?.cancel()
        pendingSyncJob = syncScope.launch {
            if (debounceMs > 0L) {
                delay(debounceMs)
            }
            pushFromRepository(appContext)
            scheduleCloudSyncIfSignedIn(appContext)
        }
    }

    private fun scheduleCloudSyncIfSignedIn(appContext: Context) {
        val signedIn = try {
            FirebaseApp.getApps(appContext).isNotEmpty() && FirebaseAuth.getInstance().currentUser != null
        } catch (_: Throwable) {
            false
        }
        if (!signedIn) return

        pendingCloudSyncJob?.cancel()
        pendingCloudSyncJob = syncScope.launch {
            delay(5_000L)
            try {
                val cloudRepo = CloudBackupRepository.createOrNull(appContext) ?: return@launch
                val repo = OpalRepository.peekInstanceForSync() ?: return@launch
                cloudRepo.backupUserSnapshot(
                    weeklyGoal = repo.weeklyScreenTimeGoal.value,
                    focusProgress = repo.focusProgress.value,
                    dailyScreenTime = repo.dailyScreenTimeHistory.value,
                    distractingUsage = repo.distractingAppUsageHistory.value,
                    focusHistory = repo.focusHistory.value,
                    routines = repo.routines.value
                )
            } catch (_: Throwable) {
            }
        }
    }

    fun pushFromRepository(context: Context, nowMillis: Long = System.currentTimeMillis()) {
        try {
            val appContext = context.applicationContext
            val repo = OpalRepository.peekInstanceForSync() ?: return
            FlowstateWidgetStateStore.saveFromRepository(
                context = appContext,
                session = repo.focusSession.value,
                progress = repo.focusProgress.value,
                stats = repo.stats.value,
                focusHistory = repo.focusHistory.value,
                apps = repo.apps.value,
                snoozedApps = repo.snoozedApps.value,
                nowMillis = nowMillis
            )
            FlowstateWidgetStateStore.scheduleUpdate(appContext, debounceMs = 0L)

            val json = buildSnapshotJson(
                session = repo.focusSession.value,
                progress = repo.focusProgress.value,
                stats = repo.stats.value,
                focusHistory = repo.focusHistory.value,
                weeklyGoal = repo.weeklyScreenTimeGoal.value,
                dailyScreenTimeHistory = repo.dailyScreenTimeHistory.value,
                distractingUsageHistory = repo.distractingAppUsageHistory.value,
                apps = repo.apps.value,
                snoozedApps = repo.snoozedApps.value,
                syncedWatchSessionIds = repo.ingestedWatchSessionIds.value,
                nowMillis = nowMillis
            )
            pushRawSnapshot(appContext, json, nowMillis)
        } catch (_: Throwable) {
        }
    }

    fun buildSnapshotJson(
        session: FocusSession,
        progress: FocusProgressState,
        stats: DailyScreenTimeStats,
        focusHistory: List<FocusTimerHistoryEntry>,
        weeklyGoal: WeeklyScreenTimeGoal,
        dailyScreenTimeHistory: List<com.example.model.DailyDeviceScreenTimeEntry>,
        distractingUsageHistory: List<com.example.model.DistractingAppDailyUsage>,
        apps: List<AppItem>,
        snoozedApps: Map<String, Long> = emptyMap(),
        syncedWatchSessionIds: Set<String> = emptySet(),
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val streakSummary = computeFocusDurationStreak(
            focusEntries = focusHistory,
            dailyGoalMinutes = progress.dailyFocusGoalMinutes,
            liveElapsedTodaySeconds = 0,
            nowMillis = nowMillis
        )
        val weeklyProgress = computeWeeklyBudgetProgress(
            dailyScreenTimeEntries = dailyScreenTimeHistory,
            distractingUsage = distractingUsageHistory,
            todayTotalScreenTimeMinutes = stats.totalScreenTimeMinutes,
            goal = weeklyGoal,
            nowMillis = nowMillis
        )

        val liveRemainingSeconds = if (session.isRunning && !session.isPaused && session.stintEndTimeMillis > 0L) {
            ((session.stintEndTimeMillis - nowMillis + 999L) / 1000L).toInt().coerceIn(0, session.totalSeconds.coerceAtLeast(1))
        } else {
            session.remainingSeconds.coerceAtLeast(0)
        }

        val topApps = apps
            .filter { it.usageMinutesToday > 0 || it.isBlocked || it.isDistracting }
            .sortedWith(compareByDescending<AppItem> { it.usageMinutesToday }.thenBy { it.appName })
            .take(4)

        val topAppsArray = JSONArray().apply {
            topApps.forEach { app ->
                put(
                    JSONObject().apply {
                        put("name", app.appName)
                        put("mins", app.usageMinutesToday)
                        put("blocked", app.isBlocked)
                    }
                )
            }
        }

        return JSONObject().apply {
            put("updatedAtMillis", nowMillis)
            put("dateKey", currentLocalDateKey(nowMillis))
            put("isRunning", session.isRunning)
            put("isPaused", session.isPaused)
            put("modeTitle", session.mode.title)
            put("durationMinutes", session.durationMinutes)
            put("totalSeconds", session.totalSeconds)
            put("remainingSeconds", liveRemainingSeconds)
            put("stintEndTimeMillis", session.stintEndTimeMillis)
            put("startedAtMillis", session.startedAtMillis)
            put("isLockdownMode", session.isLockdownMode)

            put("careerPoints", progress.careerPoints)
            put("pointsEarnedToday", progress.pointsEarnedToday)
            put("dailyGoalPoints", progress.dailyGoalPoints)
            put("dailyFocusGoalMinutes", progress.dailyFocusGoalMinutes)
            put("todayFocusedSeconds", streakSummary.todayFocusedSeconds)
            put("streakDays", maxOf(progress.consecutiveDayStreak, streakSummary.currentStreakDays))
            put("bestStreakDays", streakSummary.bestStreakDays)
            put("hasClaimedDailyCheckInToday", progress.hasClaimedDailyCheckInToday(nowMillis))
            put("lastCheckInTimestamp", progress.lastCheckInTimestamp)

            put("focusScore", stats.focusScore)
            put("todayScreenTimeMinutes", stats.totalScreenTimeMinutes)
            put("savedTimeMinutes", stats.savedTimeMinutes)
            put("weeklyBudgetMinutes", weeklyGoal.safeBudgetMinutes)
            put("weeklyUsedMinutes", weeklyProgress.usedSeconds / 60)
            put("weeklyPercentageUsed", weeklyProgress.percentageUsed)
            put("shieldedAppsCount", apps.count { it.isBlocked })
            put("temptationsResistedToday", progress.temptationsResistedToday)
            put("activeBreakCount", snoozedApps.count { (_, expiresAt) -> expiresAt > nowMillis })
            put("topApps", topAppsArray)
            put(
                "syncedWatchSessionIds",
                JSONArray().apply {
                    syncedWatchSessionIds.toList().takeLast(120).forEach { put(it) }
                }
            )
        }.toString()
    }

    private fun pushRawSnapshot(context: Context, json: String, nowMillis: Long) {
        try {
            val gmsResult = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context)
            if (gmsResult != ConnectionResult.SUCCESS) return

            val putReq = PutDataMapRequest.create(WearableSyncContract.PATH_SYNC_STATE).apply {
                dataMap.putString(WearableSyncContract.KEY_STATE_JSON, json)
                dataMap.putLong(WearableSyncContract.KEY_UPDATED_AT, nowMillis)
            }.asPutDataRequest().setUrgent()

            Wearable.getDataClient(context).putDataItem(putReq)
        } catch (_: Throwable) {
        }
    }
}

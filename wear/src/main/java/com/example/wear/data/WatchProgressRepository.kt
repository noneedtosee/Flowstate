package com.example.wear.data

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.annotation.VisibleForTesting
import com.example.wear.cloud.WatchCloudSyncManager
import com.example.wear.model.WatchFocusSessionRecord
import com.example.wear.model.WatchSnapshot
import com.example.wear.model.WatchSyncUploadPayload
import com.example.wear.model.WatchUiState
import com.example.wear.model.currentWatchDateKey
import com.example.wear.sync.WatchDirectWifiClient
import com.example.wear.tile.FlowstateTileUpdater
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.nio.charset.StandardCharsets

class WatchProgressRepository private constructor(private val context: Context) {

    companion object {
        const val PATH_SYNC_STATE = "/flowstate/sync_state"
        const val PATH_WATCH_COMMAND = "/flowstate/watch_command"
        const val PATH_WATCH_SYNC_UPLOAD = "/flowstate/watch_upload"
        const val KEY_STATE_JSON = "state_json"

        private const val PREFS_NAME = "flowstate_wear_prefs"
        private const val PREF_SNAPSHOT_JSON = "snapshot_json"
        private const val PREF_WATCH_SESSIONS_JSON = "watch_sessions_json"
        private const val PREF_SYNCED_SESSION_IDS_JSON = "synced_session_ids_json"
        private const val PREF_PENDING_CHECKIN_MS = "pending_checkin_ms"
        private const val PREF_LAST_SYNCED_MS = "last_synced_ms"
        private const val PREF_DIRECT_HOST = "direct_phone_host"
        private const val PREF_DIRECT_PORT = "direct_phone_port"
        private const val PREF_DIRECT_PIN = "direct_phone_pin"
        private const val PREF_DIRECT_NAME = "direct_phone_name"
        private const val MAX_STORED_SESSIONS = 60

        @Volatile
        private var INSTANCE: WatchProgressRepository? = null

        fun getInstance(context: Context): WatchProgressRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: WatchProgressRepository(context.applicationContext).also { INSTANCE = it }
            }
        }

        @VisibleForTesting
        internal fun resetForTests() {
            INSTANCE?.tickerJob?.cancel()
            INSTANCE = null
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null
    private var directPhonePin: String = ""

    private val _uiState = MutableStateFlow(WatchUiState())
    val uiState: StateFlow<WatchUiState> = _uiState.asStateFlow()

    init {
        loadFromPrefs()
        ensureDailyRollover()
        refreshCloudAuthState()
        val snap = _uiState.value.snapshot
        if (snap.isRunning && !snap.isPaused) {
            startTicker()
        }
    }

    fun startFocusSession(durationMinutes: Int, nowMillis: Long = System.currentTimeMillis()) {
        ensureDailyRollover(nowMillis)
        val safeMinutes = durationMinutes.coerceIn(5, 180)
        val totalSeconds = safeMinutes * 60
        val modeTitle = when (safeMinutes) {
            15 -> "Quick Reset"
            25 -> "Pomodoro"
            else -> "Deep Work"
        }
        val endMillis = nowMillis + totalSeconds * 1000L
        val current = _uiState.value.snapshot
        val updated = current.copy(
            updatedAtMillis = nowMillis,
            dateKey = currentWatchDateKey(nowMillis),
            isRunning = true,
            isPaused = false,
            modeTitle = modeTitle,
            durationMinutes = safeMinutes,
            totalSeconds = totalSeconds,
            remainingSeconds = totalSeconds,
            stintEndTimeMillis = endMillis,
            startedAtMillis = nowMillis
        )
        commitSnapshot(updated, statusMessage = "$modeTitle started")
        startTicker()
        vibratePulse(longPulse = false)
        sendWatchCommand("START_FOCUS:$safeMinutes")
    }

    fun pauseFocusSession(nowMillis: Long = System.currentTimeMillis()) {
        tickerJob?.cancel()
        tickerJob = null
        val current = _uiState.value.snapshot
        if (!current.isRunning || current.isPaused) return
        val remaining = if (current.stintEndTimeMillis > 0L) {
            ((current.stintEndTimeMillis - nowMillis + 999L) / 1000L).toInt().coerceIn(0, current.totalSeconds)
        } else {
            current.remainingSeconds
        }
        val updated = current.copy(
            updatedAtMillis = nowMillis,
            isPaused = true,
            remainingSeconds = remaining
        )
        commitSnapshot(updated, statusMessage = "Session paused")
        vibratePulse(longPulse = false)
        sendWatchCommand("PAUSE_FOCUS")
    }

    fun resumeFocusSession(nowMillis: Long = System.currentTimeMillis()) {
        val current = _uiState.value.snapshot
        if (!current.isRunning || !current.isPaused) return
        val newEnd = nowMillis + current.remainingSeconds.coerceAtLeast(1) * 1000L
        val updated = current.copy(
            updatedAtMillis = nowMillis,
            isPaused = false,
            stintEndTimeMillis = newEnd
        )
        commitSnapshot(updated, statusMessage = "Session resumed")
        startTicker()
        vibratePulse(longPulse = false)
        sendWatchCommand("RESUME_FOCUS")
    }

    fun stopFocusSession(nowMillis: Long = System.currentTimeMillis()) {
        tickerJob?.cancel()
        tickerJob = null
        ensureDailyRollover(nowMillis)
        val currentState = _uiState.value
        val current = currentState.snapshot
        if (!current.isRunning) return

        val remaining = if (current.isPaused || current.stintEndTimeMillis <= 0L) {
            current.remainingSeconds
        } else {
            ((current.stintEndTimeMillis - nowMillis).coerceAtLeast(0L) / 1000L).toInt().coerceIn(0, current.totalSeconds)
        }
        val elapsedByRemaining = (current.totalSeconds - remaining).coerceIn(0, current.totalSeconds)
        val elapsedByClock = if (current.startedAtMillis > 0L) {
            ((nowMillis - current.startedAtMillis) / 1000L).toInt().coerceIn(0, current.totalSeconds)
        } else {
            0
        }
        val actualSeconds = maxOf(elapsedByRemaining, elapsedByClock)
        val completedMinutes = actualSeconds / 60
        val earnedPts = if (completedMinutes >= 1) (completedMinutes * 1.5f).toInt().coerceAtLeast(5) else 0

        val existingSessions = currentState.watchSessions
        val updatedSessions = if (actualSeconds >= 1) {
            val startedMs = if (current.startedAtMillis > 0L) current.startedAtMillis else (nowMillis - actualSeconds * 1000L)
            val record = WatchFocusSessionRecord(
                id = "WFH_${nowMillis}_${existingSessions.size + 1}",
                startedAtMillis = startedMs,
                endedAtMillis = nowMillis,
                intendedDurationSeconds = current.totalSeconds,
                actualDurationSeconds = actualSeconds,
                modeTitle = current.modeTitle,
                isLockdownMode = current.isLockdownMode,
                completedNaturally = false,
                earnedPoints = earnedPts
            )
            (existingSessions + record).takeLast(MAX_STORED_SESSIONS)
        } else {
            existingSessions
        }

        val newTodaySeconds = current.todayFocusedSeconds + actualSeconds
        val goalSeconds = current.dailyFocusGoalMinutes.coerceIn(5, 360) * 60
        val newlyMetGoal = !current.isDailyGoalMet && newTodaySeconds >= goalSeconds
        val nextStreak = if (newlyMetGoal) current.streakDays + 1 else current.streakDays

        val updated = current.copy(
            updatedAtMillis = nowMillis,
            isRunning = false,
            isPaused = false,
            remainingSeconds = current.totalSeconds,
            stintEndTimeMillis = 0L,
            startedAtMillis = 0L,
            todayFocusedSeconds = newTodaySeconds,
            careerPoints = current.careerPoints + earnedPts,
            pointsEarnedToday = current.pointsEarnedToday + earnedPts,
            streakDays = nextStreak,
            bestStreakDays = maxOf(current.bestStreakDays, nextStreak),
            completedSessions = updatedSessions
        )
        val note = if (earnedPts > 0) "Saved +$earnedPts PTS" else "Session stopped"
        commitState(
            snapshot = updated,
            watchSessions = updatedSessions,
            statusMessage = note
        )
        vibratePulse(longPulse = false)
        sendWatchCommand("STOP_FOCUS")
        uploadWatchProgressIfConnected()
        syncWithGoogleCloudIfSignedIn()
    }

    fun claimDailyCheckIn(nowMillis: Long = System.currentTimeMillis()) {
        ensureDailyRollover(nowMillis)
        val currentState = _uiState.value
        val current = currentState.snapshot
        if (current.hasClaimedDailyCheckInToday) {
            commitSnapshot(current, statusMessage = "Already checked in today")
            return
        }
        val updated = current.copy(
            updatedAtMillis = nowMillis,
            dateKey = currentWatchDateKey(nowMillis),
            careerPoints = current.careerPoints + 30,
            pointsEarnedToday = current.pointsEarnedToday + 30,
            hasClaimedDailyCheckInToday = true,
            lastCheckInTimestamp = nowMillis
        )
        commitState(
            snapshot = updated,
            pendingCheckInTimestamp = nowMillis,
            statusMessage = "+30 PTS claimed!"
        )
        vibratePulse(longPulse = true)
        sendWatchCommand("CLAIM_CHECKIN")
        uploadWatchProgressIfConnected()
        syncWithGoogleCloudIfSignedIn()
    }

    fun syncWatchTick(nowMillis: Long = System.currentTimeMillis()) {
        ensureDailyRollover(nowMillis)
        val current = _uiState.value.snapshot
        if (!current.isRunning || current.isPaused) return

        val millisLeft = current.stintEndTimeMillis - nowMillis
        val secsLeft = ((millisLeft + 999L) / 1000L).toInt().coerceAtLeast(0)
        if (secsLeft <= 0) {
            completeFocusNaturally(current, nowMillis)
            tickerJob?.cancel()
            tickerJob = null
        } else if (secsLeft != current.remainingSeconds) {
            val updated = current.copy(remainingSeconds = secsLeft)
            _uiState.value = _uiState.value.copy(snapshot = updated)
        }
    }

    private fun completeFocusNaturally(current: WatchSnapshot, nowMillis: Long) {
        val earnedPts = (current.durationMinutes * 1.5f).toInt().coerceAtLeast(15)
        val newTodaySeconds = current.todayFocusedSeconds + current.totalSeconds
        val goalSeconds = current.dailyFocusGoalMinutes.coerceIn(5, 360) * 60
        val newlyMetGoal = !current.isDailyGoalMet && newTodaySeconds >= goalSeconds
        val nextStreak = if (newlyMetGoal) current.streakDays + 1 else current.streakDays

        val existingSessions = _uiState.value.watchSessions
        val startedMs = if (current.startedAtMillis > 0L) {
            current.startedAtMillis
        } else {
            (nowMillis - current.totalSeconds * 1000L).coerceAtLeast(0L)
        }
        val record = WatchFocusSessionRecord(
            id = "WFH_${nowMillis}_${existingSessions.size + 1}",
            startedAtMillis = startedMs,
            endedAtMillis = nowMillis,
            intendedDurationSeconds = current.totalSeconds,
            actualDurationSeconds = current.totalSeconds,
            modeTitle = current.modeTitle,
            isLockdownMode = current.isLockdownMode,
            completedNaturally = true,
            earnedPoints = earnedPts
        )
        val updatedSessions = (existingSessions + record).takeLast(MAX_STORED_SESSIONS)

        val updated = current.copy(
            updatedAtMillis = nowMillis,
            dateKey = currentWatchDateKey(nowMillis),
            isRunning = false,
            isPaused = false,
            remainingSeconds = current.totalSeconds,
            stintEndTimeMillis = 0L,
            startedAtMillis = 0L,
            todayFocusedSeconds = newTodaySeconds,
            careerPoints = current.careerPoints + earnedPts,
            pointsEarnedToday = current.pointsEarnedToday + earnedPts,
            streakDays = nextStreak,
            bestStreakDays = maxOf(current.bestStreakDays, nextStreak),
            completedSessions = updatedSessions
        )
        commitState(
            snapshot = updated,
            watchSessions = updatedSessions,
            statusMessage = "Completed! +$earnedPts PTS"
        )
        vibratePulse(longPulse = true)
        uploadWatchProgressIfConnected()
        syncWithGoogleCloudIfSignedIn()
    }

    fun buildUploadPayload(nowMillis: Long = System.currentTimeMillis()): WatchSyncUploadPayload {
        val state = _uiState.value
        val snap = state.snapshot
        return WatchSyncUploadPayload(
            dateKey = currentWatchDateKey(nowMillis),
            updatedAtMillis = snap.updatedAtMillis.takeIf { it > 0L } ?: nowMillis,
            watchCareerPoints = snap.careerPoints,
            watchPointsEarnedToday = snap.pointsEarnedToday,
            lastCheckInTimestamp = maxOf(state.pendingCheckInTimestamp, snap.lastCheckInTimestamp),
            completedSessions = state.watchSessions.takeLast(40)
        )
    }

    fun buildUploadPayloadJson(nowMillis: Long = System.currentTimeMillis()): String {
        return buildUploadPayload(nowMillis).toJson()
    }

    fun applyRemoteSnapshotJson(rawJson: String, nowMillis: Long = System.currentTimeMillis()) {
        val incoming = WatchSnapshot.fromJson(rawJson, nowMillis) ?: return
        val state = _uiState.value
        val local = state.snapshot
        val sameDay = local.dateKey == incoming.dateKey
        val localIsNewer = local.updatedAtMillis > incoming.updatedAtMillis
        val keepLocalSession = local.isRunning && local.startedAtMillis > incoming.updatedAtMillis

        val updatedSyncedIds = (state.syncedSessionIds + incoming.syncedWatchSessionIds).toSet()
        val mergedSessions = (state.watchSessions + incoming.completedSessions)
            .distinctBy { it.id }
            .sortedBy { it.startedAtMillis }
            .takeLast(MAX_STORED_SESSIONS)

        val stillUnsynced = mergedSessions.filter { it.id !in updatedSyncedIds }
        val unsyncedPoints = stillUnsynced.sumOf { it.earnedPoints.coerceAtLeast(0) }
        val unsyncedTodaySeconds = stillUnsynced
            .filter { it.dateKey == incoming.dateKey }
            .sumOf { it.actualDurationSeconds.coerceAtLeast(0) }

        val checkInWasSynced = incoming.hasClaimedDailyCheckInToday && sameDay
        val remainingPendingCheckIn = when {
            checkInWasSynced -> 0L
            state.pendingCheckInTimestamp > 0L -> state.pendingCheckInTimestamp
            else -> 0L
        }
        val unackedCheckInPoints = if (remainingPendingCheckIn > 0L && sameDay) 30 else 0
        val resolvedCheckInToday = if (sameDay) {
            incoming.hasClaimedDailyCheckInToday ||
                (local.hasClaimedDailyCheckInToday && localIsNewer) ||
                remainingPendingCheckIn > 0L
        } else {
            incoming.hasClaimedDailyCheckInToday
        }

        val resolvedCareerPoints = if (stillUnsynced.isEmpty() && unackedCheckInPoints == 0) {
            if (localIsNewer && sameDay) maxOf(local.careerPoints, incoming.careerPoints) else incoming.careerPoints
        } else {
            maxOf(
                local.careerPoints,
                incoming.careerPoints + unsyncedPoints + unackedCheckInPoints
            )
        }

        val resolvedPointsToday = if (sameDay) {
            if (stillUnsynced.isEmpty() && unackedCheckInPoints == 0) {
                if (localIsNewer) maxOf(local.pointsEarnedToday, incoming.pointsEarnedToday) else incoming.pointsEarnedToday
            } else {
                val unsyncedTodayPoints = stillUnsynced
                    .filter { it.dateKey == incoming.dateKey }
                    .sumOf { it.earnedPoints.coerceAtLeast(0) }
                maxOf(
                    local.pointsEarnedToday,
                    incoming.pointsEarnedToday + unsyncedTodayPoints + unackedCheckInPoints
                )
            }
        } else {
            val unsyncedTodayPoints = stillUnsynced
                .filter { it.dateKey == incoming.dateKey }
                .sumOf { it.earnedPoints.coerceAtLeast(0) }
            incoming.pointsEarnedToday + unsyncedTodayPoints
        }

        val resolvedTodayFocusedSeconds = if (sameDay) {
            maxOf(
                if (localIsNewer) local.todayFocusedSeconds else 0,
                incoming.todayFocusedSeconds + unsyncedTodaySeconds
            )
        } else {
            incoming.todayFocusedSeconds + unsyncedTodaySeconds
        }

        val newlySyncedCount = (incoming.syncedWatchSessionIds.toSet() - state.syncedSessionIds).size
        val statusText = when {
            newlySyncedCount == 1 -> "Synced 1 session to phone"
            newlySyncedCount > 1 -> "Synced $newlySyncedCount sessions to phone"
            else -> "Synced with phone"
        }

        val baseMerged = if (keepLocalSession) {
            incoming.copy(
                updatedAtMillis = maxOf(local.updatedAtMillis, incoming.updatedAtMillis),
                isRunning = local.isRunning,
                isPaused = local.isPaused,
                modeTitle = local.modeTitle,
                durationMinutes = local.durationMinutes,
                totalSeconds = local.totalSeconds,
                remainingSeconds = local.remainingSeconds,
                stintEndTimeMillis = local.stintEndTimeMillis,
                startedAtMillis = local.startedAtMillis
            )
        } else {
            incoming
        }

        val merged = baseMerged.copy(
            updatedAtMillis = if (localIsNewer && sameDay) local.updatedAtMillis else incoming.updatedAtMillis,
            careerPoints = resolvedCareerPoints,
            pointsEarnedToday = resolvedPointsToday,
            todayFocusedSeconds = resolvedTodayFocusedSeconds,
            streakDays = maxOf(incoming.streakDays, if (stillUnsynced.isNotEmpty()) local.streakDays else 0),
            bestStreakDays = maxOf(local.bestStreakDays, incoming.bestStreakDays),
            hasClaimedDailyCheckInToday = resolvedCheckInToday,
            lastCheckInTimestamp = maxOf(incoming.lastCheckInTimestamp, remainingPendingCheckIn),
            completedSessions = mergedSessions
        )

        _uiState.value = state.copy(
            snapshot = merged,
            watchSessions = mergedSessions,
            syncedSessionIds = updatedSyncedIds,
            pendingCheckInTimestamp = remainingPendingCheckIn,
            lastSyncedAtMillis = nowMillis,
            isSyncing = false,
            statusMessage = statusText
        )
        saveAllToPrefs(
            snapshot = merged,
            watchSessions = mergedSessions,
            syncedIds = updatedSyncedIds,
            pendingCheckInTimestamp = remainingPendingCheckIn,
            lastSyncedAtMillis = nowMillis
        )

        if (merged.isRunning && !merged.isPaused) {
            startTicker()
        } else {
            tickerJob?.cancel()
            tickerJob = null
        }
    }

    fun refreshWearableState() {
        if (!isPlayServicesAvailable()) {
            _uiState.value = _uiState.value.copy(
                connectedPhoneName = null,
                isSyncing = false
            )
            return
        }

        _uiState.value = _uiState.value.copy(isSyncing = true)
        try {
            Wearable.getNodeClient(context).connectedNodes
                .addOnSuccessListener { nodes ->
                    val primaryNode = nodes.firstOrNull { it.isNearby } ?: nodes.firstOrNull()
                    _uiState.value = _uiState.value.copy(
                        connectedPhoneName = primaryNode?.displayName
                    )
                    if (primaryNode != null) {
                        val state = _uiState.value
                        if (state.unsyncedSessionCount > 0 || state.pendingCheckInTimestamp > 0L) {
                            sendWatchUploadToNodes()
                        } else {
                            sendWatchCommand("REQUEST_SYNC")
                        }
                    }
                }
                .addOnFailureListener {
                    _uiState.value = _uiState.value.copy(isSyncing = false)
                }

            val uri = Uri.parse("wear://*$PATH_SYNC_STATE")
            Wearable.getDataClient(context).getDataItems(uri)
                .addOnSuccessListener { buffer ->
                    try {
                        for (item in buffer) {
                            if (item.uri.path == PATH_SYNC_STATE) {
                                val dataMap = DataMapItem.fromDataItem(item).dataMap
                                val json = dataMap.getString(KEY_STATE_JSON)
                                if (!json.isNullOrBlank()) {
                                    applyRemoteSnapshotJson(json)
                                }
                            }
                        }
                    } finally {
                        buffer.release()
                        _uiState.value = _uiState.value.copy(isSyncing = false)
                    }
                }
                .addOnFailureListener {
                    _uiState.value = _uiState.value.copy(isSyncing = false)
                }
        } catch (_: Throwable) {
            _uiState.value = _uiState.value.copy(isSyncing = false)
        }
    }

    fun requestSyncFromPhone() {
        refreshWearableState()
        val state = _uiState.value
        if (state.hasDirectWifiLink && directPhonePin.isNotBlank()) {
            syncDirectWifiNow()
        }
        if (state.isCloudConnected) {
            syncWithGoogleCloud()
        } else if (!state.isPhoneConnected) {
            _uiState.value = state.copy(
                statusMessage = "Standalone watch mode active",
                isSyncing = false
            )
        }
    }

    fun refreshCloudAuthState() {
        val configured = WatchCloudSyncManager.isCloudConfigured(context)
        val user = if (configured) WatchCloudSyncManager.currentUserOrNull(context) else null
        _uiState.value = _uiState.value.copy(
            isCloudConfigured = configured,
            cloudUserEmail = user?.email ?: user?.displayName
        )
    }

    fun signInWithGoogleCloud(activityContext: Context) {
        if (_uiState.value.isCloudSyncing) return
        _uiState.value = _uiState.value.copy(isCloudSyncing = true)
        scope.launch {
            val result = WatchCloudSyncManager.signInWithGoogle(activityContext)
            result.onSuccess { user ->
                _uiState.value = _uiState.value.copy(
                    isCloudConfigured = true,
                    cloudUserEmail = user.email ?: user.displayName ?: "Signed in",
                    isCloudSyncing = false,
                    statusMessage = "Google Cloud linked"
                )
                syncWithGoogleCloud()
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isCloudSyncing = false,
                    statusMessage = err.localizedMessage?.take(48) ?: "Google Sign-In failed"
                )
            }
        }
    }

    fun syncWithGoogleCloud() {
        if (_uiState.value.isCloudSyncing) return
        _uiState.value = _uiState.value.copy(isCloudSyncing = true)
        scope.launch {
            val currentState = _uiState.value
            val result = WatchCloudSyncManager.syncWithCloud(
                context = context,
                localSnapshot = currentState.snapshot,
                localSessions = currentState.watchSessions
            )
            result.onSuccess { outcome ->
                val now = System.currentTimeMillis()
                val updatedSyncedIds = currentState.syncedSessionIds + outcome.syncedSessionIds
                val updatedSessions = outcome.mergedSnapshot.completedSessions
                val merged = outcome.mergedSnapshot.copy(
                    hasClaimedDailyCheckInToday = currentState.snapshot.hasClaimedDailyCheckInToday ||
                        outcome.mergedSnapshot.hasClaimedDailyCheckInToday
                )
                _uiState.value = _uiState.value.copy(
                    snapshot = merged,
                    watchSessions = updatedSessions,
                    syncedSessionIds = updatedSyncedIds,
                    lastSyncedAtMillis = now,
                    isCloudSyncing = false,
                    statusMessage = "Synced with Google Cloud"
                )
                saveAllToPrefs(
                    snapshot = merged,
                    watchSessions = updatedSessions,
                    syncedIds = updatedSyncedIds,
                    pendingCheckInTimestamp = _uiState.value.pendingCheckInTimestamp,
                    lastSyncedAtMillis = now
                )
                vibratePulse(longPulse = false)
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isCloudSyncing = false,
                    statusMessage = err.localizedMessage?.take(48) ?: "Cloud sync failed"
                )
            }
        }
    }

    fun signOutGoogleCloud() {
        scope.launch {
            WatchCloudSyncManager.signOut(context)
            _uiState.value = _uiState.value.copy(
                cloudUserEmail = null,
                isCloudSyncing = false,
                statusMessage = "Signed out of Cloud"
            )
        }
    }

    private fun syncWithGoogleCloudIfSignedIn() {
        if (_uiState.value.isCloudConnected) {
            syncWithGoogleCloud()
        }
    }

    fun discoverDirectPhones() {
        if (_uiState.value.isDiscoveringPhones) return
        _uiState.value = _uiState.value.copy(
            isDiscoveringPhones = true,
            pairingError = null
        )
        scope.launch {
            val found = WatchDirectWifiClient.discoverPhones(context)
            _uiState.value = _uiState.value.copy(
                discoveredPhones = found,
                isDiscoveringPhones = false
            )
        }
    }

    fun pairDirectPhone(
        host: String,
        port: Int,
        pin: String,
        phoneName: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        val cleanHost = host.trim()
        val cleanPin = pin.trim()
        val safePort = port.coerceIn(1, 65535)
        if (cleanHost.isEmpty() || cleanPin.length != 4) {
            _uiState.value = _uiState.value.copy(pairingError = "Enter IP and 4-digit PIN")
            return
        }

        _uiState.value = _uiState.value.copy(
            isSyncing = true,
            pairingError = null
        )
        scope.launch {
            val uploadJson = buildUploadPayloadJson()
            val result = WatchDirectWifiClient.syncWithPhone(cleanHost, safePort, cleanPin, uploadJson)
            result.onSuccess { json ->
                val resolvedName = phoneName?.takeIf { it.isNotBlank() } ?: cleanHost
                directPhonePin = cleanPin
                saveDirectPhonePrefs(cleanHost, safePort, cleanPin, resolvedName)
                _uiState.value = _uiState.value.copy(
                    directPhoneHost = cleanHost,
                    directPhonePort = safePort,
                    directPhoneName = resolvedName,
                    pairingError = null
                )
                applyRemoteSnapshotJson(json)
                vibratePulse(longPulse = true)
                onSuccess()
            }.onFailure { err ->
                val message = when (err) {
                    is WatchDirectWifiClient.WrongPinException -> "Wrong 4-digit PIN"
                    else -> "Phone unreachable. Check same Wi-Fi"
                }
                _uiState.value = _uiState.value.copy(
                    isSyncing = false,
                    pairingError = message
                )
            }
        }
    }

    fun unlinkDirectPhone() {
        directPhonePin = ""
        clearDirectPhonePrefs()
        _uiState.value = _uiState.value.copy(
            directPhoneHost = null,
            directPhoneName = null,
            pairingError = null,
            statusMessage = "Unpaired phone unlinked"
        )
    }

    fun clearPairingError() {
        if (_uiState.value.pairingError != null) {
            _uiState.value = _uiState.value.copy(pairingError = null)
        }
    }

    private fun syncDirectWifiNow() {
        val host = _uiState.value.directPhoneHost ?: return
        val port = _uiState.value.directPhonePort
        val pin = directPhonePin
        if (pin.isBlank()) return

        _uiState.value = _uiState.value.copy(isSyncing = true)
        scope.launch {
            val uploadJson = buildUploadPayloadJson()
            val result = WatchDirectWifiClient.syncWithPhone(host, port, pin, uploadJson)
            result.onSuccess { json ->
                applyRemoteSnapshotJson(json)
            }.onFailure { err ->
                val msg = if (err is WatchDirectWifiClient.WrongPinException) {
                    "PIN changed on phone"
                } else {
                    "Phone not on same Wi-Fi"
                }
                _uiState.value = _uiState.value.copy(
                    isSyncing = false,
                    statusMessage = msg
                )
            }
        }
    }

    fun clearStatusMessage() {
        if (_uiState.value.statusMessage != null) {
            _uiState.value = _uiState.value.copy(statusMessage = null)
        }
    }

    fun ensureDailyRollover(nowMillis: Long = System.currentTimeMillis()) {
        val todayKey = currentWatchDateKey(nowMillis)
        val current = _uiState.value.snapshot
        if (current.dateKey == todayKey) return
        val rolled = current.copy(
            dateKey = todayKey,
            pointsEarnedToday = 0,
            todayFocusedSeconds = 0,
            hasClaimedDailyCheckInToday = false,
            todayScreenTimeMinutes = 0,
            temptationsResistedToday = 0,
            activeBreakCount = 0
        )
        commitSnapshot(rolled, statusMessage = null)
    }

    private fun startTicker() {
        tickerJob?.cancel()
        val snap = _uiState.value.snapshot
        if (!snap.isRunning || snap.isPaused) {
            tickerJob = null
            return
        }
        tickerJob = scope.launch {
            while (isActive) {
                val active = _uiState.value.snapshot
                if (!active.isRunning || active.isPaused) break
                val now = System.currentTimeMillis()
                val millisLeft = active.stintEndTimeMillis - now
                val nextDelay = if (millisLeft <= 0L) {
                    0L
                } else {
                    val rem = millisLeft % 1000L
                    if (rem == 0L) 1000L else rem.coerceIn(250L, 1000L)
                }
                if (nextDelay > 0L) delay(nextDelay)
                if (!isActive) break
                syncWatchTick()
            }
        }
    }

    private fun commitSnapshot(snapshot: WatchSnapshot, statusMessage: String?) {
        commitState(
            snapshot = snapshot,
            statusMessage = statusMessage
        )
    }

    private fun commitState(
        snapshot: WatchSnapshot,
        watchSessions: List<WatchFocusSessionRecord> = _uiState.value.watchSessions,
        syncedIds: Set<String> = _uiState.value.syncedSessionIds,
        pendingCheckInTimestamp: Long = _uiState.value.pendingCheckInTimestamp,
        statusMessage: String?
    ) {
        _uiState.value = _uiState.value.copy(
            snapshot = snapshot,
            watchSessions = watchSessions,
            syncedSessionIds = syncedIds,
            pendingCheckInTimestamp = pendingCheckInTimestamp,
            statusMessage = statusMessage
        )
        saveAllToPrefs(
            snapshot = snapshot,
            watchSessions = watchSessions,
            syncedIds = syncedIds,
            pendingCheckInTimestamp = pendingCheckInTimestamp,
            lastSyncedAtMillis = _uiState.value.lastSyncedAtMillis
        )
    }

    private fun uploadWatchProgressIfConnected() {
        sendWatchUploadToNodes()
        val host = _uiState.value.directPhoneHost
        val port = _uiState.value.directPhonePort
        val pin = directPhonePin
        if (!host.isNullOrBlank() && pin.isNotBlank()) {
            scope.launch {
                val uploadJson = buildUploadPayloadJson()
                val result = WatchDirectWifiClient.syncWithPhone(host, port, pin, uploadJson)
                result.onSuccess { json ->
                    applyRemoteSnapshotJson(json)
                }
            }
        }
    }

    private fun sendWatchUploadToNodes() {
        if (!isPlayServicesAvailable()) return
        try {
            val payload = buildUploadPayloadJson().toByteArray(StandardCharsets.UTF_8)
            Wearable.getNodeClient(context).connectedNodes
                .addOnSuccessListener { nodes ->
                    val primary = nodes.firstOrNull { it.isNearby } ?: nodes.firstOrNull()
                    _uiState.value = _uiState.value.copy(connectedPhoneName = primary?.displayName)
                    nodes.forEach { node ->
                        Wearable.getMessageClient(context)
                            .sendMessage(node.id, PATH_WATCH_SYNC_UPLOAD, payload)
                    }
                }
        } catch (_: Throwable) {
        }
    }

    private fun sendWatchCommand(command: String) {
        if (isPlayServicesAvailable()) {
            try {
                val payload = command.toByteArray(StandardCharsets.UTF_8)
                Wearable.getNodeClient(context).connectedNodes
                    .addOnSuccessListener { nodes ->
                        val primary = nodes.firstOrNull { it.isNearby } ?: nodes.firstOrNull()
                        _uiState.value = _uiState.value.copy(connectedPhoneName = primary?.displayName)
                        nodes.forEach { node ->
                            Wearable.getMessageClient(context)
                                .sendMessage(node.id, PATH_WATCH_COMMAND, payload)
                        }
                    }
            } catch (_: Throwable) {
            }
        }

        val host = _uiState.value.directPhoneHost
        val port = _uiState.value.directPhonePort
        val pin = directPhonePin
        if (!host.isNullOrBlank() && pin.isNotBlank()) {
            scope.launch {
                val result = WatchDirectWifiClient.sendCommand(host, port, pin, command)
                result.onSuccess { json ->
                    applyRemoteSnapshotJson(json)
                }
            }
        }
    }

    private fun isPlayServicesAvailable(): Boolean {
        return try {
            GoogleApiAvailability.getInstance()
                .isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS
        } catch (_: Throwable) {
            false
        }
    }

    private fun vibratePulse(longPulse: Boolean) {
        try {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                val effect = if (longPulse) {
                    VibrationEffect.createWaveform(longArrayOf(0, 75, 65, 110), -1)
                } else {
                    VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE)
                }
                vibrator.vibrate(effect)
            }
        } catch (_: Throwable) {
        }
    }

    private fun loadFromPrefs() {
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(PREF_SNAPSHOT_JSON, null)
            val rawSessions = prefs.getString(PREF_WATCH_SESSIONS_JSON, null)
            val rawSyncedIds = prefs.getString(PREF_SYNCED_SESSION_IDS_JSON, null)
            val pendingCheckIn = prefs.getLong(PREF_PENDING_CHECKIN_MS, 0L)
            val lastSynced = prefs.getLong(PREF_LAST_SYNCED_MS, 0L)
            val directHost = prefs.getString(PREF_DIRECT_HOST, null)?.takeIf { it.isNotBlank() }
            val directPort = prefs.getInt(PREF_DIRECT_PORT, 8765)
            val directPin = prefs.getString(PREF_DIRECT_PIN, "").orEmpty()
            val directName = prefs.getString(PREF_DIRECT_NAME, null)?.takeIf { it.isNotBlank() }
            directPhonePin = directPin

            val snapshot = if (!raw.isNullOrBlank()) {
                WatchSnapshot.fromJson(raw) ?: WatchSnapshot()
            } else {
                WatchSnapshot()
            }

            val parsedSessions = mutableListOf<WatchFocusSessionRecord>()
            if (!rawSessions.isNullOrBlank()) {
                val arr = JSONArray(rawSessions)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    WatchFocusSessionRecord.fromJsonObject(obj)?.let { parsedSessions.add(it) }
                }
            } else if (snapshot.completedSessions.isNotEmpty()) {
                parsedSessions.addAll(snapshot.completedSessions)
            }

            val parsedSyncedIds = mutableSetOf<String>()
            if (!rawSyncedIds.isNullOrBlank()) {
                val arr = JSONArray(rawSyncedIds)
                for (i in 0 until arr.length()) {
                    val sid = arr.optString(i, "").trim()
                    if (sid.isNotEmpty()) parsedSyncedIds.add(sid)
                }
            }

            _uiState.value = WatchUiState(
                snapshot = snapshot.copy(completedSessions = parsedSessions),
                watchSessions = parsedSessions,
                syncedSessionIds = parsedSyncedIds,
                pendingCheckInTimestamp = pendingCheckIn,
                directPhoneHost = directHost,
                directPhonePort = directPort,
                directPhoneName = directName,
                lastSyncedAtMillis = lastSynced
            )
        } catch (_: Throwable) {
        }
    }

    private fun saveDirectPhonePrefs(host: String, port: Int, pin: String, phoneName: String) {
        try {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(PREF_DIRECT_HOST, host)
                .putInt(PREF_DIRECT_PORT, port)
                .putString(PREF_DIRECT_PIN, pin)
                .putString(PREF_DIRECT_NAME, phoneName)
                .apply()
        } catch (_: Throwable) {
        }
    }

    private fun clearDirectPhonePrefs() {
        try {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(PREF_DIRECT_HOST)
                .remove(PREF_DIRECT_PORT)
                .remove(PREF_DIRECT_PIN)
                .remove(PREF_DIRECT_NAME)
                .apply()
        } catch (_: Throwable) {
        }
    }

    private fun saveAllToPrefs(
        snapshot: WatchSnapshot,
        watchSessions: List<WatchFocusSessionRecord>,
        syncedIds: Set<String>,
        pendingCheckInTimestamp: Long,
        lastSyncedAtMillis: Long
    ) {
        try {
            val sessionsJson = JSONArray().apply {
                watchSessions.takeLast(MAX_STORED_SESSIONS).forEach { put(it.toJsonObject()) }
            }.toString()
            val syncedIdsJson = JSONArray().apply {
                syncedIds.toList().takeLast(120).forEach { put(it) }
            }.toString()
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(PREF_SNAPSHOT_JSON, snapshot.toJson())
                .putString(PREF_WATCH_SESSIONS_JSON, sessionsJson)
                .putString(PREF_SYNCED_SESSION_IDS_JSON, syncedIdsJson)
                .putLong(PREF_PENDING_CHECKIN_MS, pendingCheckInTimestamp)
                .putLong(PREF_LAST_SYNCED_MS, lastSyncedAtMillis)
                .apply()
            FlowstateTileUpdater.requestUpdate(context)
        } catch (_: Throwable) {
        }
    }
}

package com.example

import android.os.Looper
import com.example.data.OpalRepository
import com.example.model.AppCategory
import com.example.model.AppItem
import com.example.model.DailyDeviceScreenTimeEntry
import com.example.model.DailyScreenTimeStats
import com.example.model.FocusProgressState
import com.example.model.FocusSession
import com.example.model.FocusTimerHistoryEntry
import com.example.model.SessionMode
import com.example.model.WeeklyScreenTimeGoal
import com.example.model.currentLocalDateKey
import com.example.wearsync.LocalWatchSyncServer
import com.example.wearsync.WearablePhoneSyncManager
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
class WearablePhoneSyncManagerTest {

    @Before
    fun setUp() {
        OpalRepository.resetForTests()
    }

    @Test
    fun testBuildSnapshotJsonContainsProgressAndTopApps() {
        val now = System.currentTimeMillis()
        val session = FocusSession(
            isRunning = true,
            isPaused = false,
            mode = SessionMode.POMODORO,
            durationMinutes = 25,
            totalSeconds = 1500,
            remainingSeconds = 1200,
            startedAtMillis = now - 300_000L,
            stintEndTimeMillis = now + 1_200_000L
        )
        val progress = FocusProgressState(
            careerPoints = 360,
            pointsEarnedToday = 65,
            dailyGoalPoints = 100,
            dailyFocusGoalMinutes = 30,
            consecutiveDayStreak = 5,
            lastCheckInTimestamp = now
        )
        val stats = DailyScreenTimeStats(
            totalScreenTimeMinutes = 120,
            savedTimeMinutes = 180,
            focusScore = 89
        )
        val history = listOf(
            FocusTimerHistoryEntry(
                id = "FH_1",
                startedAtMillis = now - 3_600_000L,
                endedAtMillis = now - 1_800_000L,
                intendedDurationSeconds = 1800,
                actualDurationSeconds = 1800,
                modeTitle = "Deep Work",
                isLockdownMode = true,
                completedNaturally = true,
                earnedPoints = 45
            )
        )
        val weeklyGoal = WeeklyScreenTimeGoal(weeklyBudgetMinutes = 1200)
        val dailyEntries = listOf(
            DailyDeviceScreenTimeEntry(
                dateKey = currentLocalDateKey(now),
                timestampMillis = now,
                totalScreenTimeSeconds = 120 * 60
            )
        )
        val apps = listOf(
            AppItem("com.instagram.android", "Instagram", AppCategory.SOCIAL, usageMinutesToday = 45, isBlocked = true),
            AppItem("com.google.android.youtube", "YouTube", AppCategory.ENTERTAINMENT, usageMinutesToday = 30, isBlocked = true)
        )

        val raw = WearablePhoneSyncManager.buildSnapshotJson(
            session = session,
            progress = progress,
            stats = stats,
            focusHistory = history,
            weeklyGoal = weeklyGoal,
            dailyScreenTimeHistory = dailyEntries,
            distractingUsageHistory = emptyList(),
            apps = apps,
            nowMillis = now
        )

        val obj = JSONObject(raw)
        assertTrue(obj.getBoolean("isRunning"))
        assertEquals("Pomodoro", obj.getString("modeTitle"))
        assertEquals(360, obj.getInt("careerPoints"))
        assertEquals(5, obj.getInt("streakDays"))
        assertEquals(1800, obj.getInt("todayFocusedSeconds"))
        assertTrue(obj.getBoolean("hasClaimedDailyCheckInToday"))
        assertEquals(89, obj.getInt("focusScore"))
        assertEquals(120, obj.getInt("todayScreenTimeMinutes"))
        assertEquals(2, obj.getJSONArray("topApps").length())
        assertEquals("Instagram", obj.getJSONArray("topApps").getJSONObject(0).getString("name"))
    }

    @Test
    fun testLocalWatchSyncServerPinAuthAndSync() {
        val app = RuntimeEnvironment.getApplication()
        LocalWatchSyncServer.start(app)
        try {
            val state = LocalWatchSyncServer.state.value
            assertTrue(state.isRunning)
            val port = state.port
            val pin = state.pairingPin
            assertEquals(4, pin.length)

            val pingConn = URL("http://127.0.0.1:$port/ping").openConnection() as HttpURLConnection
            assertEquals(200, pingConn.responseCode)
            val pingBody = pingConn.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
            assertEquals("Flowstate", JSONObject(pingBody).getString("app"))
            pingConn.disconnect()

            val wrongPinConn = (URL("http://127.0.0.1:$port/sync").openConnection() as HttpURLConnection).apply {
                setRequestProperty("X-Flowstate-Pin", "0000".takeIf { it != pin } ?: "9999")
            }
            assertEquals(401, wrongPinConn.responseCode)
            wrongPinConn.disconnect()

            val validConn = (URL("http://127.0.0.1:$port/sync").openConnection() as HttpURLConnection).apply {
                setRequestProperty("X-Flowstate-Pin", pin)
            }
            assertEquals(200, validConn.responseCode)
            val syncBody = validConn.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
            val syncJson = JSONObject(syncBody)
            assertTrue(syncJson.has("careerPoints"))
            assertTrue(syncJson.has("focusScore"))
            validConn.disconnect()
        } finally {
            LocalWatchSyncServer.stop(app)
        }
    }

    @Test
    fun testIngestWatchSyncPayloadAddsSchoolSessionsAndPreventsDoubleCounting() {
        val app = RuntimeEnvironment.getApplication()
        val repo = OpalRepository.getInstance(app)
        val now = System.currentTimeMillis()
        val dateKey = currentLocalDateKey(now)

        // Pre-existing points & 1 live-mirrored session on phone
        repo.awardFocusPoints(20, "Pre-school Morning Bonus", "GOAL", now - 3_600_000L)
        repo.recordFocusHistoryEntry(
            FocusTimerHistoryEntry(
                id = "FH_EXISTING",
                startedAtMillis = now - 3_000_000L,
                endedAtMillis = now - 2_400_000L,
                intendedDurationSeconds = 600,
                actualDurationSeconds = 600,
                modeTitle = "Quick Reset",
                isLockdownMode = true,
                completedNaturally = true,
                earnedPoints = 15
            )
        )

        val payload = JSONObject().apply {
            put("dateKey", dateKey)
            put("updatedAtMillis", now)
            put("lastCheckInTimestamp", now - 60_000L)
            put(
                "completedSessions",
                JSONArray().apply {
                    // Brand-new offline Pomodoro session on watch (30 min = goal met -> streak = 1!)
                    put(
                        JSONObject().apply {
                            put("id", "WFH_SCHOOL_1")
                            put("startedAtMillis", now - 1_800_000L)
                            put("endedAtMillis", now)
                            put("intendedDurationSeconds", 1800)
                            put("actualDurationSeconds", 1800)
                            put("modeTitle", "Pomodoro")
                            put("isLockdownMode", true)
                            put("completedNaturally", true)
                            put("earnedPoints", 45)
                        }
                    )
                    // Duplicate overlapping session matching FH_EXISTING timestamps (should not double add)
                    put(
                        JSONObject().apply {
                            put("id", "WFH_OVERLAP_DUP")
                            put("startedAtMillis", now - 3_002_000L)
                            put("endedAtMillis", now - 2_398_000L)
                            put("intendedDurationSeconds", 600)
                            put("actualDurationSeconds", 600)
                            put("modeTitle", "Quick Reset")
                            put("isLockdownMode", true)
                            put("completedNaturally", true)
                            put("earnedPoints", 15)
                        }
                    )
                }
            )
        }.toString()

        val acked = repo.ingestWatchSyncPayload(payload, nowMillis = now)
        assertTrue("WFH_SCHOOL_1" in acked)
        assertTrue("WFH_OVERLAP_DUP" in acked)

        val history = repo.focusHistory.value
        assertEquals(2, history.size)
        val watchEntry = history.first { it.id == "WFH_SCHOOL_1" }
        assertEquals("Pomodoro (Watch)", watchEntry.modeTitle)
        assertEquals(1800, watchEntry.actualDurationSeconds)
        assertEquals(45, watchEntry.earnedPoints)

        // Points: 20 pre-school + 45 watch Pomodoro + 30 watch check-in = 95
        assertEquals(95, repo.focusProgress.value.careerPoints)
        assertTrue(repo.focusProgress.value.hasClaimedDailyCheckInToday(now))
        assertEquals(1, repo.focusProgress.value.consecutiveDayStreak)

        // Re-ingesting the same payload must be strictly idempotent
        repo.ingestWatchSyncPayload(payload, nowMillis = now + 5_000L)
        assertEquals(2, repo.focusHistory.value.size)
        assertEquals(95, repo.focusProgress.value.careerPoints)
    }

    @Test
    fun testLocalWatchSyncServerPostSyncIngestsWatchSessionsAndReturnsAckedSnapshot() {
        val app = RuntimeEnvironment.getApplication()
        val now = System.currentTimeMillis()
        LocalWatchSyncServer.start(app)
        val executor = Executors.newSingleThreadExecutor()
        try {
            val state = LocalWatchSyncServer.state.value
            val port = state.port
            val pin = state.pairingPin

            val uploadJson = JSONObject().apply {
                put("dateKey", currentLocalDateKey(now))
                put("updatedAtMillis", now)
                put("lastCheckInTimestamp", now)
                put(
                    "completedSessions",
                    JSONArray().apply {
                        put(
                            JSONObject().apply {
                                put("id", "WFH_WIFI_SCHOOL_1")
                                put("startedAtMillis", now - 1_500_000L)
                                put("endedAtMillis", now)
                                put("intendedDurationSeconds", 1500)
                                put("actualDurationSeconds", 1500)
                                put("modeTitle", "Pomodoro")
                                put("isLockdownMode", true)
                                put("completedNaturally", true)
                                put("earnedPoints", 37)
                            }
                        )
                    }
                )
            }.toString()

            val future = executor.submit<Pair<Int, String>> {
                val payloadBytes = uploadJson.toByteArray(StandardCharsets.UTF_8)
                val conn = (URL("http://127.0.0.1:$port/sync").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 4000
                    readTimeout = 4000
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    setRequestProperty("X-Flowstate-Pin", pin)
                    setFixedLengthStreamingMode(payloadBytes.size)
                }
                conn.outputStream.use { it.write(payloadBytes) }
                val code = conn.responseCode
                val body = conn.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
                conn.disconnect()
                code to body
            }

            val deadline = System.currentTimeMillis() + 5000L
            while (!future.isDone && System.currentTimeMillis() < deadline) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                Thread.sleep(20L)
            }

            val (code, body) = future.get(2, TimeUnit.SECONDS)
            assertEquals(200, code)

            val responseJson = JSONObject(body)
            assertEquals(37 + 30, responseJson.getInt("careerPoints"))
            assertEquals(1500, responseJson.getInt("todayFocusedSeconds"))
            assertTrue(responseJson.getBoolean("hasClaimedDailyCheckInToday"))

            val syncedArr = responseJson.getJSONArray("syncedWatchSessionIds")
            val syncedList = (0 until syncedArr.length()).map { syncedArr.getString(it) }
            assertTrue("WFH_WIFI_SCHOOL_1" in syncedList)

            val repo = OpalRepository.getInstance(app)
            assertTrue(repo.focusHistory.value.any { it.id == "WFH_WIFI_SCHOOL_1" && it.modeTitle == "Pomodoro (Watch)" })
        } finally {
            executor.shutdownNow()
            LocalWatchSyncServer.stop(app)
        }
    }
}

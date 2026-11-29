package com.example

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
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

@RunWith(RobolectricTestRunner::class)
class WearablePhoneSyncManagerTest {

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
}

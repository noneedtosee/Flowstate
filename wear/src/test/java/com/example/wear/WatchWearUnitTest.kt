package com.example.wear

import com.example.wear.data.WatchProgressRepository
import com.example.wear.model.WatchSnapshot
import com.example.wear.model.WatchTopApp
import com.example.wear.model.currentWatchDateKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class WatchWearUnitTest {

    @Before
    fun setUp() {
        WatchProgressRepository.resetForTests()
    }

    @Test
    fun testWatchSnapshotJsonRoundTrip() {
        val now = 1_700_000_000_000L
        val original = WatchSnapshot(
            updatedAtMillis = now,
            dateKey = currentWatchDateKey(now),
            isRunning = true,
            isPaused = false,
            modeTitle = "Pomodoro",
            durationMinutes = 25,
            totalSeconds = 1500,
            remainingSeconds = 900,
            stintEndTimeMillis = now + 900_000L,
            startedAtMillis = now - 600_000L,
            isLockdownMode = true,
            careerPoints = 220,
            pointsEarnedToday = 45,
            dailyGoalPoints = 100,
            dailyFocusGoalMinutes = 30,
            todayFocusedSeconds = 1200,
            streakDays = 4,
            bestStreakDays = 7,
            hasClaimedDailyCheckInToday = true,
            focusScore = 91,
            todayScreenTimeMinutes = 85,
            savedTimeMinutes = 155,
            weeklyBudgetMinutes = 1680,
            weeklyUsedMinutes = 620,
            weeklyPercentageUsed = 37,
            shieldedAppsCount = 5,
            temptationsResistedToday = 4,
            activeBreakCount = 1,
            topApps = listOf(
                WatchTopApp(name = "Instagram", minutes = 32, isBlocked = true),
                WatchTopApp(name = "YouTube", minutes = 24, isBlocked = true)
            )
        )

        val parsed = WatchSnapshot.fromJson(original.toJson(), nowMillis = now)
        assertNotNull(parsed)
        assertEquals("Pomodoro", parsed!!.modeTitle)
        assertTrue(parsed.isRunning)
        assertEquals(900, parsed.remainingSeconds)
        assertEquals(220, parsed.careerPoints)
        assertEquals(4, parsed.streakDays)
        assertEquals(5, parsed.shieldedAppsCount)
        assertEquals(4, parsed.temptationsResistedToday)
        assertEquals(1, parsed.activeBreakCount)
        assertEquals(2, parsed.topApps.size)
        assertEquals("Instagram", parsed.topApps[0].name)
        assertTrue(parsed.topApps[0].isBlocked)
    }

    @Test
    fun testStandaloneFocusCompletionUpdatesWatchProgressAndStreak() {
        val app = RuntimeEnvironment.getApplication()
        val repo = WatchProgressRepository.getInstance(app)
        val startMs = System.currentTimeMillis()

        // Default dailyFocusGoalMinutes = 30; complete a 30m standalone session on watch
        repo.startFocusSession(durationMinutes = 30, nowMillis = startMs)
        assertTrue(repo.uiState.value.snapshot.isRunning)
        assertEquals(1800, repo.uiState.value.snapshot.totalSeconds)

        repo.pauseFocusSession(nowMillis = startMs + 5_000L)
        assertTrue(repo.uiState.value.snapshot.isPaused)

        repo.resumeFocusSession(nowMillis = startMs + 10_000L)
        assertFalse(repo.uiState.value.snapshot.isPaused)

        val endMs = repo.uiState.value.snapshot.stintEndTimeMillis
        repo.syncWatchTick(nowMillis = endMs + 100L)

        val after = repo.uiState.value.snapshot
        assertFalse(after.isRunning)
        assertEquals(1800, after.todayFocusedSeconds)
        assertTrue(after.isDailyGoalMet)
        assertEquals(1, after.streakDays)
        assertEquals(45, after.careerPoints)
        assertEquals(45, after.pointsEarnedToday)
    }

    @Test
    fun testDailyCheckInAwardsThirtyPointsOncePerDay() {
        val app = RuntimeEnvironment.getApplication()
        val repo = WatchProgressRepository.getInstance(app)
        val now = System.currentTimeMillis()

        repo.claimDailyCheckIn(nowMillis = now)
        assertTrue(repo.uiState.value.snapshot.hasClaimedDailyCheckInToday)
        assertEquals(30, repo.uiState.value.snapshot.careerPoints)

        // Second claim same day should not double-award
        repo.claimDailyCheckIn(nowMillis = now + 60_000L)
        assertEquals(30, repo.uiState.value.snapshot.careerPoints)
    }

    @Test
    fun testRemoteSnapshotSyncMergesIntoWatchState() {
        val app = RuntimeEnvironment.getApplication()
        val repo = WatchProgressRepository.getInstance(app)
        val now = System.currentTimeMillis()

        val remote = WatchSnapshot(
            updatedAtMillis = now,
            dateKey = currentWatchDateKey(now),
            careerPoints = 540,
            streakDays = 9,
            bestStreakDays = 12,
            todayScreenTimeMinutes = 110,
            weeklyPercentageUsed = 48,
            topApps = listOf(WatchTopApp("TikTok", 40, true))
        )

        repo.applyRemoteSnapshotJson(remote.toJson(), nowMillis = now)

        val merged = repo.uiState.value.snapshot
        assertEquals(540, merged.careerPoints)
        assertEquals("Deep Worker", merged.tierName)
        assertEquals(9, merged.streakDays)
        assertEquals(48, merged.weeklyPercentageUsed)
        assertEquals(1, merged.topApps.size)
        assertEquals("TikTok", merged.topApps.first().name)
    }

    @Test
    fun testOlderRemoteSnapshotPreservesNewerStandaloneProgress() {
        val app = RuntimeEnvironment.getApplication()
        val repo = WatchProgressRepository.getInstance(app)
        val baseMs = System.currentTimeMillis()

        // Complete standalone check-in on watch at baseMs + 10s
        repo.claimDailyCheckIn(nowMillis = baseMs + 10_000L)
        assertEquals(30, repo.uiState.value.snapshot.careerPoints)
        assertTrue(repo.uiState.value.snapshot.hasClaimedDailyCheckInToday)

        // Older phone snapshot (baseMs) arrives with 0 points, check-in false, and phone screen time
        val olderPhoneSnapshot = WatchSnapshot(
            updatedAtMillis = baseMs,
            dateKey = currentWatchDateKey(baseMs),
            careerPoints = 0,
            pointsEarnedToday = 0,
            hasClaimedDailyCheckInToday = false,
            todayScreenTimeMinutes = 95,
            weeklyPercentageUsed = 35
        )
        repo.applyRemoteSnapshotJson(olderPhoneSnapshot.toJson(), nowMillis = baseMs + 12_000L)

        val merged = repo.uiState.value.snapshot
        assertEquals(30, merged.careerPoints)
        assertTrue(merged.hasClaimedDailyCheckInToday)
        assertEquals(95, merged.todayScreenTimeMinutes)
        assertEquals(35, merged.weeklyPercentageUsed)
    }

    @Test
    fun testOfflineSchoolSessionsRecordHistoryAndClearQueueWhenPhoneAcks() {
        val app = RuntimeEnvironment.getApplication()
        val repo = WatchProgressRepository.getInstance(app)
        val baseMs = System.currentTimeMillis()

        // Complete a 25m Pomodoro offline at school
        repo.startFocusSession(durationMinutes = 25, nowMillis = baseMs)
        val endMs = repo.uiState.value.snapshot.stintEndTimeMillis
        repo.syncWatchTick(nowMillis = endMs + 50L)

        // Stop a 15m Quick Reset after 5 minutes (5 * 1.5 = 7 PTS)
        val secondStart = endMs + 10_000L
        repo.startFocusSession(durationMinutes = 15, nowMillis = secondStart)
        repo.stopFocusSession(nowMillis = secondStart + 5 * 60_000L)

        // Claim daily check-in (+30 PTS)
        repo.claimDailyCheckIn(nowMillis = secondStart + 6 * 60_000L)

        val beforeSync = repo.uiState.value
        assertEquals(2, beforeSync.watchSessions.size)
        assertEquals(2, beforeSync.unsyncedSessionCount)
        assertEquals("Pomodoro", beforeSync.watchSessions[0].modeTitle)
        assertTrue(beforeSync.watchSessions[0].completedNaturally)
        assertEquals(37, beforeSync.watchSessions[0].earnedPoints)
        assertFalse(beforeSync.watchSessions[1].completedNaturally)
        assertEquals(7, beforeSync.watchSessions[1].earnedPoints)
        assertEquals(37 + 7 + 30, beforeSync.snapshot.careerPoints)

        // Verify upload payload includes both sessions & check-in timestamp
        val uploadObj = org.json.JSONObject(repo.buildUploadPayloadJson(nowMillis = secondStart + 7 * 60_000L))
        assertEquals(2, uploadObj.getJSONArray("completedSessions").length())
        assertTrue(uploadObj.getLong("lastCheckInTimestamp") > 0L)

        // Simulate older unacked phone snapshot (has 100 phone points, neither watch session acked yet)
        val unackedPhone = WatchSnapshot(
            updatedAtMillis = baseMs - 60_000L,
            dateKey = currentWatchDateKey(baseMs),
            careerPoints = 100,
            pointsEarnedToday = 15,
            hasClaimedDailyCheckInToday = false,
            syncedWatchSessionIds = emptyList()
        )
        repo.applyRemoteSnapshotJson(unackedPhone.toJson(), nowMillis = secondStart + 8 * 60_000L)
        assertEquals(2, repo.uiState.value.unsyncedSessionCount)
        assertEquals(100 + 37 + 7 + 30, repo.uiState.value.snapshot.careerPoints)

        // Simulate phone acknowledging both ingested sessions & check-in (and adding its own 100 pts)
        val ackedPhone = WatchSnapshot(
            updatedAtMillis = secondStart + 9 * 60_000L,
            dateKey = currentWatchDateKey(baseMs),
            careerPoints = 174,
            pointsEarnedToday = 74,
            todayFocusedSeconds = 1800,
            streakDays = 1,
            hasClaimedDailyCheckInToday = true,
            lastCheckInTimestamp = secondStart + 6 * 60_000L,
            syncedWatchSessionIds = beforeSync.watchSessions.map { it.id }
        )
        repo.applyRemoteSnapshotJson(ackedPhone.toJson(), nowMillis = secondStart + 9 * 60_000L)

        val afterSync = repo.uiState.value
        assertEquals(0, afterSync.unsyncedSessionCount)
        assertEquals(174, afterSync.snapshot.careerPoints)
        assertEquals(1800, afterSync.snapshot.todayFocusedSeconds)
        assertTrue(afterSync.snapshot.hasClaimedDailyCheckInToday)
        assertEquals("Synced 2 sessions to phone", afterSync.statusMessage)
    }
}

package com.example

import com.example.data.OpalRepository
import com.example.model.DailyScreenTimeStats
import com.example.model.FocusProgressState
import com.example.model.FocusSession
import com.example.model.FocusTimerHistoryEntry
import com.example.model.SessionMode
import com.example.model.currentLocalDateKey
import com.example.wearsync.WearableCommandHandler
import com.example.wearsync.WearablePhoneSyncManager
import com.example.wearsync.WearableSyncContract
import com.example.widget.FlowstateWidgetSnapshot
import com.example.widget.FlowstateWidgetStateStore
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
class FlowstateWidgetTest {

    @Before
    fun setUp() {
        OpalRepository.resetForTests()
    }

    @Test
    fun testWidgetSnapshotRoundTripAndDailyRollover() {
        val yesterdayMs = 1_700_000_000_000L
        val todayMs = yesterdayMs + 2 * 24 * 60 * 60 * 1000L

        val yesterdaySnap = FlowstateWidgetSnapshot(
            updatedAtMillis = yesterdayMs,
            dateKey = currentLocalDateKey(yesterdayMs),
            isRunning = false,
            careerPoints = 410,
            pointsEarnedToday = 75,
            dailyFocusGoalMinutes = 30,
            todayFocusedSeconds = 1800,
            streakDays = 6,
            focusScore = 92,
            todayScreenTimeMinutes = 95,
            savedTimeMinutes = 145,
            hasClaimedDailyCheckInToday = true
        )

        val sameDayParsed = FlowstateWidgetSnapshot.fromJson(yesterdaySnap.toJson(), nowMillis = yesterdayMs)
        assertNotNull(sameDayParsed)
        assertEquals(410, sameDayParsed!!.careerPoints)
        assertEquals(75, sameDayParsed.pointsEarnedToday)
        assertEquals(1800, sameDayParsed.todayFocusedSeconds)
        assertTrue(sameDayParsed.hasClaimedDailyCheckInToday)

        val rolledOver = FlowstateWidgetSnapshot.fromJson(yesterdaySnap.toJson(), nowMillis = todayMs)
        assertNotNull(rolledOver)
        assertEquals(410, rolledOver!!.careerPoints)
        assertEquals(6, rolledOver.streakDays)
        assertEquals(0, rolledOver.pointsEarnedToday)
        assertEquals(0, rolledOver.todayFocusedSeconds)
        assertEquals(0, rolledOver.todayScreenTimeMinutes)
        assertFalse(rolledOver.hasClaimedDailyCheckInToday)
    }

    @Test
    fun testWidgetCachePersistsFromRepositoryAndCommandHandler() {
        val app = RuntimeEnvironment.getApplication()
        val now = System.currentTimeMillis()
        val repo = OpalRepository.getInstance(app)

        WearableCommandHandler.executeCommandBlocking(app, WearableSyncContract.CMD_CLAIM_CHECKIN)
        WearableCommandHandler.executeCommandBlocking(app, "${WearableSyncContract.CMD_START_PREFIX}25")
        WearablePhoneSyncManager.pushFromRepository(app, nowMillis = now)

        val cachedRunning = FlowstateWidgetStateStore.readSnapshot(app, nowMillis = now)
        assertTrue(cachedRunning.isRunning)
        assertFalse(cachedRunning.isPaused)
        assertEquals("Pomodoro", cachedRunning.modeTitle)
        assertTrue(cachedRunning.hasClaimedDailyCheckInToday)
        assertTrue(cachedRunning.careerPoints >= 30)

        WearableCommandHandler.executeCommandBlocking(app, WearableSyncContract.CMD_PAUSE)
        WearablePhoneSyncManager.pushFromRepository(app, nowMillis = now + 1000L)
        val cachedPaused = FlowstateWidgetStateStore.readSnapshot(app, nowMillis = now + 1000L)
        assertTrue(cachedPaused.isRunning)
        assertTrue(cachedPaused.isPaused)

        WearableCommandHandler.executeCommandBlocking(app, WearableSyncContract.CMD_STOP)
        WearablePhoneSyncManager.pushFromRepository(app, nowMillis = now + 2000L)
        val cachedStopped = FlowstateWidgetStateStore.readSnapshot(app, nowMillis = now + 2000L)
        assertFalse(cachedStopped.isRunning)

        val manual = FlowstateWidgetStateStore.buildSnapshot(
            session = FocusSession(isRunning = true, mode = SessionMode.DEEP_WORK, durationMinutes = 45, totalSeconds = 2700, remainingSeconds = 1500),
            progress = FocusProgressState(careerPoints = 500, dailyFocusGoalMinutes = 30),
            stats = DailyScreenTimeStats(focusScore = 88, totalScreenTimeMinutes = 60, savedTimeMinutes = 120),
            focusHistory = listOf(
                FocusTimerHistoryEntry(
                    id = "FH_W",
                    startedAtMillis = now - 2000_000L,
                    endedAtMillis = now - 200_000L,
                    intendedDurationSeconds = 1800,
                    actualDurationSeconds = 1800,
                    modeTitle = "Deep Work",
                    isLockdownMode = true,
                    completedNaturally = true,
                    earnedPoints = 45
                )
            ),
            nowMillis = now
        )
        assertTrue(manual.isDailyGoalMet)
        assertEquals(88, manual.focusScore)
        assertEquals(500, manual.careerPoints)
    }
}

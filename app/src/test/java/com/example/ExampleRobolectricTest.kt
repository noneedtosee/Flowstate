package com.example

import android.media.AudioManager
import android.telephony.TelephonyManager
import com.example.data.OpalRepository
import com.example.engine.AppBlockerEngine
import com.example.model.AppCategory
import com.example.model.AppItem
import com.example.model.DailyScreenTimeStats
import com.example.model.DistractingAppDailyUsage
import com.example.model.FocusIntensity
import com.example.model.FocusProgressState
import com.example.model.FocusSession
import com.example.model.FocusTier
import com.example.model.FocusTimerHistoryEntry
import com.example.model.HistoryDateSortOrder
import com.example.model.Routine
import com.example.model.RoutineCategory
import com.example.model.RoutineDifficulty
import com.example.model.SessionMode
import com.example.model.computeScreenTimeAverages
import com.example.model.groupAndSortDistractingUsage
import com.example.model.groupAndSortFocusHistory
import com.example.model.summarizeFocusHistory
import com.example.ui.components.ApexNavDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class ExampleRobolectricTest {

    @Test
    fun testFocusProgressTiersAndNavigationTabs() {
        val state = FocusProgressState(careerPoints = 420, pointsEarnedToday = 75, dailyGoalPoints = 100)
        assertEquals(FocusTier.ARCHITECT, state.currentTier)
        assertEquals(0.75f, state.dailyGoalProgress, 0.01f)
        assertFalse(state.isDailyGoalReached)
        assertEquals(listOf("DASHBOARD", "FOCUS_TIMER", "STATS", "ROUTINES", "SHIELD"), ApexNavDestination.values().map { it.name })
    }

    @Test
    fun testAppBlockerEngineBlocking() {
        val distractingApp = AppItem(
            packageName = "com.instagram.android",
            appName = "Instagram",
            category = AppCategory.SOCIAL,
            usageMinutesToday = 45,
            dailyLimitMinutes = 30,
            isBlocked = true,
            isDistracting = true
        )
        val idleSession = FocusSession(isRunning = false)
        val routines = emptyList<Routine>()

        val decisionBlocked = AppBlockerEngine.evaluate(
            app = distractingApp,
            session = idleSession,
            routines = routines,
            isSnoozed = false
        )
        assertTrue(decisionBlocked.shouldBlock)

        // When snoozed, should not block
        val decisionSnoozed = AppBlockerEngine.evaluate(
            app = distractingApp,
            session = idleSession,
            routines = routines,
            isSnoozed = true
        )
        assertFalse(decisionSnoozed.shouldBlock)
    }

    @Test
    fun testFocusSessionProgressAndSnoozePasses() {
        val session = FocusSession(
            isRunning = true,
            totalSeconds = 1500,
            remainingSeconds = 750,
            emergencySnoozePassesRemaining = 3
        )
        assertEquals(0.5f, session.progress, 0.01f)
        assertEquals("12:30", session.formattedRemaining)
        assertEquals(3, session.emergencySnoozePassesRemaining)
    }

    @Test
    fun testFocusIntensityMultipliers() {
        assertEquals(1.5f, FocusIntensity.DEEP.focusMultiplier, 0.01f)
        assertEquals(1.25f, FocusIntensity.STANDARD.focusMultiplier, 0.01f)
        assertEquals(1.0f, FocusIntensity.LIGHT.focusMultiplier, 0.01f)
    }

    @Test
    fun testDailyScreenTimeStatsFormatting() {
        val stats = DailyScreenTimeStats(
            totalScreenTimeMinutes = 135,
            savedTimeMinutes = 225,
            focusScore = 88
        )
        assertEquals("2h 15m", stats.totalScreenTimeFormatted)
        assertEquals("+3h 45m", stats.savedTimeFormatted)
        assertEquals(88, stats.focusScore)
    }

    @Test
    fun testLockdownSessionDefaultsAndFormatting() {
        val lockdownSession = FocusSession(
            isRunning = true,
            durationMinutes = 1,
            totalSeconds = 60,
            remainingSeconds = 42,
            isLockdownMode = true,
            isLockdownCompleted = false,
            stintEndTimeMillis = System.currentTimeMillis() + 42_000L
        )
        assertTrue(lockdownSession.isLockdownMode)
        assertFalse(lockdownSession.isLockdownCompleted)
        assertEquals("00:42", lockdownSession.formattedRemaining)

        val negativeGuard = FocusSession(remainingSeconds = -5)
        assertEquals("00:00", negativeGuard.formattedRemaining)
    }

    @Test
    fun testLockdownCompletedUnlockTransition() {
        val completed = FocusSession(
            isRunning = false,
            durationMinutes = 15,
            totalSeconds = 900,
            remainingSeconds = 0,
            isLockdownMode = true,
            isLockdownCompleted = true,
            lastEarnedPoints = 27
        )
        assertFalse(completed.isRunning)
        assertTrue(completed.isLockdownCompleted)
        assertEquals("00:00", completed.formattedRemaining)
        assertEquals(1.0f, completed.progress, 0.01f)
        assertEquals(27, completed.lastEarnedPoints)
    }

    @Test
    fun testIsCallOngoingOrRingingHelper() {
        assertTrue(
            OpalRepository.isCallOngoingOrRinging(
                TelephonyManager.CALL_STATE_RINGING,
                AudioManager.MODE_NORMAL
            )
        )
        assertTrue(
            OpalRepository.isCallOngoingOrRinging(
                TelephonyManager.CALL_STATE_OFFHOOK,
                AudioManager.MODE_NORMAL
            )
        )
        assertTrue(
            OpalRepository.isCallOngoingOrRinging(
                TelephonyManager.CALL_STATE_IDLE,
                AudioManager.MODE_RINGTONE
            )
        )
        assertTrue(
            OpalRepository.isCallOngoingOrRinging(
                TelephonyManager.CALL_STATE_IDLE,
                AudioManager.MODE_IN_CALL
            )
        )
        assertFalse(
            OpalRepository.isCallOngoingOrRinging(
                TelephonyManager.CALL_STATE_IDLE,
                AudioManager.MODE_NORMAL
            )
        )
    }

    @Test
    fun testIncomingCallReleasesLockdownAndCanReEnable() {
        val context = RuntimeEnvironment.getApplication()
        val repo = OpalRepository.getInstance(context)

        // Start a lockdown session with auto-unlock on call enabled
        repo.startFocusSession(
            durationMinutes = 15,
            mode = SessionMode.DEEP_WORK,
            isDeepFocus = true,
            isLockdownMode = true,
            releaseLockdownOnCall = true
        )
        assertTrue(repo.focusSession.value.isRunning)
        assertTrue(repo.focusSession.value.isLockdownMode)
        assertFalse(repo.focusSession.value.lockdownReleasedForCall)

        // Incoming call turns off lockdown mode while keeping stint active
        repo.releaseLockdownForIncomingCall()
        assertTrue(repo.focusSession.value.isRunning)
        assertFalse(repo.focusSession.value.isLockdownMode)
        assertTrue(repo.focusSession.value.lockdownReleasedForCall)

        // User can re-enable lockdown mode after checking what they needed
        repo.reEnableLockdownMode()
        assertTrue(repo.focusSession.value.isRunning)
        assertTrue(repo.focusSession.value.isLockdownMode)
        assertFalse(repo.focusSession.value.lockdownReleasedForCall)

        // Clean up active ticker
        repo.stopFocusSession()
    }

    @Test
    fun testWhatsAppNotificationDetectionAndLockdownRelease() {
        assertTrue(OpalRepository.isWhatsAppNotificationPackage("com.whatsapp"))
        assertTrue(OpalRepository.isWhatsAppNotificationPackage("com.whatsapp.w4b"))
        assertFalse(OpalRepository.isWhatsAppNotificationPackage("com.instagram.android"))
        assertFalse(OpalRepository.isWhatsAppNotificationPackage(null))

        val context = RuntimeEnvironment.getApplication()
        val repo = OpalRepository.getInstance(context)

        repo.startFocusSession(
            durationMinutes = 15,
            mode = SessionMode.DEEP_WORK,
            isDeepFocus = true,
            isLockdownMode = true,
            releaseLockdownOnCall = true,
            releaseLockdownOnWhatsApp = true
        )
        assertTrue(repo.focusSession.value.isLockdownMode)
        assertFalse(repo.focusSession.value.lockdownReleasedForWhatsApp)

        repo.releaseLockdownForWhatsAppNotification()
        assertTrue(repo.focusSession.value.isRunning)
        assertFalse(repo.focusSession.value.isLockdownMode)
        assertTrue(repo.focusSession.value.lockdownReleasedForWhatsApp)

        repo.reEnableLockdownMode()
        assertTrue(repo.focusSession.value.isLockdownMode)
        assertFalse(repo.focusSession.value.lockdownReleasedForWhatsApp)

        repo.stopFocusSession()
    }

    @Test
    fun testTimerSyncTickProgressesFromWallClock() {
        val context = RuntimeEnvironment.getApplication()
        val repo = OpalRepository.getInstance(context)

        repo.startFocusSession(
            durationMinutes = 1,
            mode = SessionMode.QUICK_RESET,
            isDeepFocus = false,
            isLockdownMode = false
        )
        val initialRemaining = repo.focusSession.value.remainingSeconds
        assertEquals(60, initialRemaining)

        // Advance past 1.1 seconds using system clock Wait / Robolectric shadow or verify syncTimerTick
        Thread.sleep(1150L)
        repo.syncTimerTick()
        assertTrue(repo.focusSession.value.remainingSeconds < initialRemaining)

        repo.stopFocusSession()
    }

    @Test
    fun testFocusGoalCompletionCalculation() {
        val reached = FocusProgressState(careerPoints = 820, pointsEarnedToday = 120, dailyGoalPoints = 100)
        assertEquals(FocusTier.MASTER, reached.currentTier)
        assertEquals(1.0f, reached.dailyGoalProgress, 0.01f)
        assertTrue(reached.isDailyGoalReached)
    }

    @Test
    fun testMainActivityAndLockdownActivityLaunchCleanly() {
        org.robolectric.shadows.ShadowChoreographer.setPostFrameCallbackDelay(16)
        val mainController = org.robolectric.Robolectric.buildActivity(MainActivity::class.java).setup()
        val mainActivity = mainController.get()
        assertNotNull(mainActivity)

        val context = RuntimeEnvironment.getApplication()
        val repo = OpalRepository.getInstance(context)
        repo.startFocusSession(
            durationMinutes = 1,
            mode = SessionMode.DEEP_WORK,
            isDeepFocus = false,
            isLockdownMode = true
        )
        val lockdownController = org.robolectric.Robolectric.buildActivity(
            com.example.ui.lockdown.LockdownActivity::class.java
        ).setup()
        try {
            assertNotNull(lockdownController.get())
        } finally {
            repo.stopFocusSession()
            lockdownController.pause().stop().destroy()
            mainController.pause().stop().destroy()
            org.robolectric.shadows.ShadowChoreographer.setPostFrameCallbackDelay(0)
            OpalRepository.resetForTests()
        }
    }

    @Test
    fun testFocusHistoryLoggingAndDateSorting() {
        val context = RuntimeEnvironment.getApplication()
        val repo = OpalRepository.getInstance(context)
        repo.clearFocusHistory()

        repo.startFocusSession(
            durationMinutes = 25,
            mode = SessionMode.DEEP_WORK,
            isDeepFocus = false,
            isLockdownMode = false
        )
        Thread.sleep(1100L)
        repo.stopFocusSession()

        val afterFirstStop = repo.focusHistory.value
        assertEquals(1, afterFirstStop.size)
        assertEquals(25 * 60, afterFirstStop.first().intendedDurationSeconds)
        assertTrue(afterFirstStop.first().actualDurationSeconds >= 1)
        assertFalse(afterFirstStop.first().completedNaturally)

        val now = System.currentTimeMillis()
        val oneDayMs = 24L * 60L * 60L * 1000L
        val multiDayEntries = listOf(
            FocusTimerHistoryEntry(
                id = "d_old",
                startedAtMillis = now - 2 * oneDayMs,
                endedAtMillis = now - 2 * oneDayMs + 900_000L,
                intendedDurationSeconds = 1500,
                actualDurationSeconds = 900,
                modeTitle = "Pomodoro",
                isLockdownMode = false,
                completedNaturally = false,
                earnedPoints = 22
            ),
            FocusTimerHistoryEntry(
                id = "d_today_1",
                startedAtMillis = now - 3600_000L,
                endedAtMillis = now - 2100_000L,
                intendedDurationSeconds = 1500,
                actualDurationSeconds = 1500,
                modeTitle = "Deep Work",
                isLockdownMode = true,
                completedNaturally = true,
                earnedPoints = 45
            ),
            FocusTimerHistoryEntry(
                id = "d_yesterday",
                startedAtMillis = now - oneDayMs,
                endedAtMillis = now - oneDayMs + 600_000L,
                intendedDurationSeconds = 900,
                actualDurationSeconds = 600,
                modeTitle = "Quick Reset",
                isLockdownMode = true,
                completedNaturally = false,
                earnedPoints = 15
            )
        )

        val summary = summarizeFocusHistory(multiDayEntries)
        assertEquals(3, summary.totalUses)
        assertEquals(3000, summary.totalActualSeconds)
        assertEquals(3900, summary.totalIntendedSeconds)
        assertEquals(1, summary.completedCount)

        val newestFirst = groupAndSortFocusHistory(multiDayEntries, HistoryDateSortOrder.NEWEST_FIRST, now)
        assertEquals(3, newestFirst.size)
        assertTrue(newestFirst[0].displayDate.startsWith("TODAY"))
        assertTrue(newestFirst[1].displayDate.startsWith("YESTERDAY"))
        assertEquals("d_old", newestFirst[2].entries.first().id)

        val oldestFirst = groupAndSortFocusHistory(multiDayEntries, HistoryDateSortOrder.OLDEST_FIRST, now)
        assertEquals(3, oldestFirst.size)
        assertEquals("d_old", oldestFirst[0].entries.first().id)
        assertTrue(oldestFirst[1].displayDate.startsWith("YESTERDAY"))
        assertTrue(oldestFirst[2].displayDate.startsWith("TODAY"))

        repo.clearFocusHistory()
    }

    @Test
    fun testDistractingAppOpenTrackingAndStatsDateSorting() {
        assertTrue(ApexNavDestination.values().contains(ApexNavDestination.STATS))

        val context = RuntimeEnvironment.getApplication()
        val repo = OpalRepository.getInstance(context)
        repo.clearDistractingAppUsage()
        repo.clearFocusHistory()

        val now = System.currentTimeMillis()
        val oneDayMs = 24L * 60L * 60L * 1000L

        repo.recordDistractingAppOpen(
            packageName = "com.instagram.android",
            appName = "Instagram",
            categoryLabel = "Social",
            usageSecondsDelta = 1200,
            eventTimeMillis = now
        )
        repo.recordDistractingAppOpen(
            packageName = "com.instagram.android",
            appName = "Instagram",
            categoryLabel = "Social",
            usageSecondsDelta = 600,
            eventTimeMillis = now + 5_000L
        )
        repo.recordDistractingAppOpen(
            packageName = "com.zhiliaoapp.musically",
            appName = "TikTok",
            categoryLabel = "Social",
            usageSecondsDelta = 2400,
            eventTimeMillis = now - oneDayMs
        )

        val entries = repo.distractingAppUsageHistory.value
        assertEquals(2, entries.size)
        val instaToday = entries.first { it.packageName == "com.instagram.android" }
        assertEquals(2, instaToday.openCount)
        assertEquals(1800, instaToday.usageSeconds)

        val newestFirst = groupAndSortDistractingUsage(entries, HistoryDateSortOrder.NEWEST_FIRST, now)
        assertEquals(2, newestFirst.size)
        assertTrue(newestFirst[0].displayDate.startsWith("TODAY"))
        assertEquals(2, newestFirst[0].totalOpens)
        assertTrue(newestFirst[1].displayDate.startsWith("YESTERDAY"))
        assertEquals(1, newestFirst[1].totalOpens)

        val oldestFirst = groupAndSortDistractingUsage(entries, HistoryDateSortOrder.OLDEST_FIRST, now)
        assertEquals(2, oldestFirst.size)
        assertTrue(oldestFirst[0].displayDate.startsWith("YESTERDAY"))
        assertTrue(oldestFirst[1].displayDate.startsWith("TODAY"))

        val focusSample = listOf(
            FocusTimerHistoryEntry(
                id = "fh_1",
                startedAtMillis = now,
                endedAtMillis = now + 1500_000L,
                intendedDurationSeconds = 1500,
                actualDurationSeconds = 1500,
                modeTitle = "Deep Work",
                isLockdownMode = true,
                completedNaturally = true,
                earnedPoints = 45
            )
        )
        val averages = computeScreenTimeAverages(
            appUsageEntries = entries,
            focusEntries = focusSample,
            todayTotalScreenTimeMinutes = 60,
            nowMillis = now
        )
        assertEquals(2, averages.totalTrackedDays)
        assertEquals(3000, averages.avgDailyScreenTimeSeconds)
        assertEquals(4200 / 2, averages.avgDailyDistractingSeconds)
        assertEquals(3, averages.totalDistractingOpens)
        assertEquals(1.5f, averages.avgDailyOpens, 0.01f)
        assertEquals(1, averages.totalFocusUses)
        assertEquals(1500, averages.totalFocusActualSeconds)
        assertEquals(1500, averages.totalFocusIntendedSeconds)

        repo.clearDistractingAppUsage()
    }

    @Test
    fun testLoadInstalledAppsExcludesUninstalledCuratedApps() {
        val context = RuntimeEnvironment.getApplication()
        val pm = context.packageManager
        val shadowPm = org.robolectric.Shadows.shadowOf(pm)

        val pkgInfo = android.content.pm.PackageInfo().apply {
            packageName = "org.test.installednotes"
            applicationInfo = android.content.pm.ApplicationInfo().apply {
                packageName = "org.test.installednotes"
                nonLocalizedLabel = "Device Notes"
                flags = 0
            }
        }
        @Suppress("DEPRECATION")
        shadowPm.installPackage(pkgInfo)

        val repo = OpalRepository.getInstance(context)
        repo.loadInstalledApps()

        val apps = repo.apps.value
        assertTrue(apps.any { it.packageName == "org.test.installednotes" && it.appName == "Device Notes" })
        assertFalse(apps.any { it.packageName == "com.zhiliaoapp.musically" })
        assertFalse(apps.any { it.packageName == "com.twitter.android" })
        assertFalse(apps.any { it.packageName == "com.netflix.mediaclient" })
    }

    @Test
    @org.robolectric.annotation.Config(sdk = [26])
    fun testAndroid8OreoSdk26Compatibility() {
        assertEquals(android.os.Build.VERSION_CODES.O, android.os.Build.VERSION.SDK_INT)
        val context = RuntimeEnvironment.getApplication()

        // Notification channels & API 26 overlay window type
        com.example.compat.OreoCompat.createNotificationChannels(context)
        assertTrue(com.example.compat.OreoCompat.areNotificationChannelsCreated(context))
        assertEquals(
            android.view.WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            com.example.compat.OreoCompat.getOverlayWindowType()
        )

        // Permissions check & settings intents on API 26 (AppOps fallback + Accessibility + Overlay)
        val permStatus = com.example.compat.OreoCompat.checkAllPermissions(context)
        assertTrue(permStatus.hasNotificationPermission) // No runtime POST_NOTIFICATIONS needed on API 26
        assertNotNull(com.example.compat.OreoCompat.getUsageAccessSettingsIntent().action)
        assertNotNull(com.example.compat.OreoCompat.getOverlaySettingsIntent(context.packageName).action)
        assertNotNull(com.example.compat.OreoCompat.getAccessibilitySettingsIntent().action)
        assertNotNull(com.example.compat.OreoCompat.getNotificationListenerSettingsIntent().action)

        // Installed app discovery & classification on API 26
        val repo = OpalRepository.getInstance(context)
        repo.loadInstalledApps()
        assertNotNull(repo.apps.value)

        // Launch MainActivity & LockdownActivity (API 26 pre-O_MR1 lockscreen flag branch)
        org.robolectric.shadows.ShadowChoreographer.setPostFrameCallbackDelay(16)
        val mainController = org.robolectric.Robolectric.buildActivity(MainActivity::class.java).setup()
        assertNotNull(mainController.get())

        repo.startFocusSession(
            durationMinutes = 1,
            mode = SessionMode.DEEP_WORK,
            isDeepFocus = false,
            isLockdownMode = true
        )
        val lockdownController = org.robolectric.Robolectric.buildActivity(
            com.example.ui.lockdown.LockdownActivity::class.java
        ).setup()
        try {
            assertNotNull(lockdownController.get())
        } finally {
            repo.stopFocusSession()
            lockdownController.pause().stop().destroy()
            mainController.pause().stop().destroy()
            org.robolectric.shadows.ShadowChoreographer.setPostFrameCallbackDelay(0)
        }
    }

    @Test
    fun testRoutineEditingAndPerRoutineAppBlocking() {
        val context = RuntimeEnvironment.getApplication()
        OpalRepository.resetForTests()
        val repo = OpalRepository.getInstance(context)

        val selectedApp = AppItem(
            packageName = "com.example.selectedapp",
            appName = "Selected App",
            category = AppCategory.SOCIAL,
            usageMinutesToday = 10,
            dailyLimitMinutes = 60,
            isBlocked = false,
            isDistracting = true
        )
        val unselectedApp = AppItem(
            packageName = "com.example.unselectedapp",
            appName = "Unselected App",
            category = AppCategory.SOCIAL,
            usageMinutesToday = 5,
            dailyLimitMinutes = 60,
            isBlocked = false,
            isDistracting = true
        )

        // Create and then edit an always-active routine targeting only selectedApp
        val created = Routine(
            id = "R_EDIT_TEST",
            name = "Initial Block",
            category = RoutineCategory.DEEP_WORK,
            difficulty = RoutineDifficulty.BALANCED,
            isEnabled = true,
            startHour = 0,
            startMinute = 0,
            endHour = 23,
            endMinute = 59,
            daysOfWeek = setOf(1, 2, 3, 4, 5, 6, 7),
            blockedAppPackageNames = setOf(unselectedApp.packageName)
        )
        repo.addOrUpdateRoutine(created)

        val edited = created.copy(
            name = "Edited Strict Block",
            difficulty = RoutineDifficulty.STRICT,
            blockedAppPackageNames = setOf(selectedApp.packageName)
        )
        repo.addOrUpdateRoutine(edited)

        val stored = repo.routines.value.firstOrNull { it.id == "R_EDIT_TEST" }
        assertNotNull(stored)
        assertEquals("Edited Strict Block", stored?.name)
        assertEquals(RoutineDifficulty.STRICT, stored?.difficulty)
        assertEquals(setOf(selectedApp.packageName), stored?.blockedAppPackageNames)

        // Verify SharedPreferences persistence saved and reloads our edited routine
        val savedJson = context.getSharedPreferences("apex_routines_prefs", android.content.Context.MODE_PRIVATE)
            .getString("routines_json", null)
        assertNotNull(savedJson)
        assertTrue(savedJson!!.contains("Edited Strict Block"))
        assertTrue(savedJson.contains(selectedApp.packageName))

        OpalRepository.resetForTests()
        val reloadedRepo = OpalRepository.getInstance(context)
        val reloaded = reloadedRepo.routines.value.firstOrNull { it.id == "R_EDIT_TEST" }
        assertNotNull(reloaded)
        assertEquals("Edited Strict Block", reloaded?.name)
        assertEquals(setOf(selectedApp.packageName), reloaded?.blockedAppPackageNames)

        // Verify AppBlockerEngine blocks ONLY selectedApp under the edited routine
        val idleSession = FocusSession(isRunning = false)
        val decisionSelected = AppBlockerEngine.evaluate(
            app = selectedApp,
            session = idleSession,
            routines = listOf(edited),
            isSnoozed = false
        )
        assertTrue(decisionSelected.shouldBlock)
        assertTrue(decisionSelected.isStrictLock)
        assertEquals("Edited Strict Block", decisionSelected.sourceRoutineName)

        val decisionUnselected = AppBlockerEngine.evaluate(
            app = unselectedApp,
            session = idleSession,
            routines = listOf(edited),
            isSnoozed = false
        )
        assertFalse(decisionUnselected.shouldBlock)

        reloadedRepo.deleteRoutine("R_EDIT_TEST")
        OpalRepository.resetForTests()
    }

    @Test
    fun testTimedUnlockExpiresAndReblocksAutomatically() {
        val context = RuntimeEnvironment.getApplication()
        OpalRepository.resetForTests()
        val repo = OpalRepository.getInstance(context)

        val blockedApp = AppItem(
            packageName = "com.example.timedblockapp",
            appName = "Timed Block App",
            category = AppCategory.SOCIAL,
            usageMinutesToday = 20,
            dailyLimitMinutes = 30,
            isBlocked = true,
            isDistracting = true
        )

        // Opening blocked app triggers blocker decision & AppBlockerActivity launches cleanly
        val initialDecision = repo.evaluateExternalAppLaunch(blockedApp)
        assertTrue(initialDecision.shouldBlock)
        assertEquals(blockedApp.packageName, repo.simulatedForegroundApp.value?.packageName)
        assertTrue(repo.activeBlockDecision.value?.shouldBlock == true)

        org.robolectric.shadows.ShadowChoreographer.setPostFrameCallbackDelay(16)
        val blockerController = org.robolectric.Robolectric.buildActivity(
            com.example.ui.blocker.AppBlockerActivity::class.java
        ).setup()
        try {
            assertNotNull(blockerController.get())

            // Grant short temporary unlock while user stays in that app
            repo.grantTemporaryUnlockDuration(
                packageName = blockedApp.packageName,
                durationMillis = 80L,
                fromInAppSimulation = false
            )
            assertTrue(repo.isAppSnoozed(blockedApp.packageName))
            assertFalse(
                AppBlockerEngine.evaluate(
                    app = blockedApp,
                    session = repo.focusSession.value,
                    routines = repo.routines.value,
                    isSnoozed = repo.isAppSnoozed(blockedApp.packageName)
                ).shouldBlock
            )
            assertEquals(null, repo.activeBlockDecision.value)

            // Advance clock & looper past expiry so the unlock timer fires
            Thread.sleep(130L)
            org.robolectric.shadows.ShadowLooper.shadowMainLooper().idleFor(
                java.time.Duration.ofMillis(250L)
            )

            assertFalse(repo.isAppSnoozed(blockedApp.packageName))
            assertTrue(repo.isTimeLimitReblock.value)
            assertTrue(repo.activeBlockDecision.value?.shouldBlock == true)
            assertTrue(repo.activeBlockDecision.value?.reason?.contains("Unlock time expired") == true)
            assertEquals(blockedApp.packageName, repo.simulatedForegroundApp.value?.packageName)
        } finally {
            blockerController.pause().stop().destroy()
            org.robolectric.shadows.ShadowChoreographer.setPostFrameCallbackDelay(0)
            repo.dismissSimulation()
            OpalRepository.resetForTests()
        }
    }

    @Test
    fun testZeroStartingPointsAndUnlockReasonLogging() {
        val context = RuntimeEnvironment.getApplication()
        OpalRepository.resetForTests()
        val repo = OpalRepository.getInstance(context)

        // Fresh install starts strictly at 0 points & 0 streak so user earns everything
        val initialProgress = repo.focusProgress.value
        assertEquals(0, initialProgress.careerPoints)
        assertEquals(0, initialProgress.pointsEarnedToday)
        assertEquals(0, initialProgress.consecutiveDayStreak)
        assertTrue(initialProgress.recentPointEvents.isEmpty())
        assertTrue(initialProgress.milestones.none { it.isUnlocked })

        // Verify earning points increments from 0 and persists across reload
        repo.awardFocusPoints(25, "Completed First Focus Session", "SESSION")
        assertEquals(25, repo.focusProgress.value.careerPoints)
        assertEquals(25, repo.focusProgress.value.pointsEarnedToday)

        OpalRepository.resetForTests()
        val reloaded = OpalRepository.getInstance(context)
        assertEquals(25, reloaded.focusProgress.value.careerPoints)
        assertEquals(25, reloaded.focusProgress.value.pointsEarnedToday)

        // Verify predefined unlock reasons exist and timed unlock logs reason + duration to Stats
        assertTrue(com.example.model.PREDEFINED_UNLOCK_REASONS.contains("Urgent Reply"))
        assertTrue(com.example.model.PREDEFINED_UNLOCK_REASONS.contains("Other"))

        val app = AppItem(
            packageName = "com.example.socialtest",
            appName = "Social Test",
            category = AppCategory.SOCIAL,
            usageMinutesToday = 12,
            dailyLimitMinutes = 30,
            isBlocked = true,
            isDistracting = true
        )
        reloaded.simulateLaunchApp(app)
        reloaded.grantTemporaryBreak(
            packageName = app.packageName,
            minutes = 10,
            reason = "Urgent Reply",
            fromInAppSimulation = true
        )

        val logs = reloaded.unlockReasonLogs.value
        assertEquals(1, logs.size)
        assertEquals("Urgent Reply", logs.first().reason)
        assertEquals(10, logs.first().durationMinutes)
        assertEquals("Social Test", logs.first().appName)

        // Verify date grouping & reason frequency summary helpers
        val grouped = com.example.model.groupAndSortUnlockReasonLogs(logs, HistoryDateSortOrder.NEWEST_FIRST)
        assertEquals(1, grouped.size)
        assertEquals(1, grouped.first().entries.size)
        val counts = com.example.model.summarizeUnlockReasonCounts(logs)
        assertEquals("Urgent Reply" to 1, counts.first())

        // Verify reason logs reload cleanly from SharedPreferences
        OpalRepository.resetForTests()
        val afterRestart = OpalRepository.getInstance(context)
        assertEquals(1, afterRestart.unlockReasonLogs.value.size)
        assertEquals("Urgent Reply", afterRestart.unlockReasonLogs.value.first().reason)

        afterRestart.clearUnlockReasonLogs()
        OpalRepository.resetForTests()
    }

    @Test
    fun testDailyRewardClaimHidesUntilNextDay() {
        val context = RuntimeEnvironment.getApplication()
        OpalRepository.resetForTests()
        val repo = OpalRepository.getInstance(context)

        val nowZoned = java.time.ZonedDateTime.now(java.time.ZoneId.systemDefault())
        val dayOneMillis = nowZoned.withHour(10).withMinute(30).withSecond(0).withNano(0)
            .toInstant().toEpochMilli()
        val dayOneLaterMillis = dayOneMillis + 2 * 60 * 60 * 1000L
        val dayTwoMillis = dayOneMillis + 24 * 60 * 60 * 1000L

        // Initially unclaimed today
        assertFalse(repo.focusProgress.value.hasClaimedDailyCheckInToday(dayOneMillis))
        assertEquals(0, repo.focusProgress.value.careerPoints)

        // First claim awards +30 points and marks claimed for today (without inflating focus duration streak)
        repo.claimDailyCheckIn(dayOneMillis)
        assertTrue(repo.focusProgress.value.hasClaimedDailyCheckInToday(dayOneMillis))
        assertTrue(repo.focusProgress.value.hasClaimedDailyCheckInToday(dayOneLaterMillis))
        assertEquals(30, repo.focusProgress.value.careerPoints)
        assertEquals(0, repo.focusProgress.value.consecutiveDayStreak)

        // Second claim on the same day is ignored (no duplicate points)
        repo.claimDailyCheckIn(dayOneLaterMillis)
        assertEquals(30, repo.focusProgress.value.careerPoints)

        // Persists across repository reload
        OpalRepository.resetForTests()
        val reloaded = OpalRepository.getInstance(context)
        assertTrue(reloaded.focusProgress.value.hasClaimedDailyCheckInToday(dayOneLaterMillis))
        assertEquals(30, reloaded.focusProgress.value.careerPoints)

        // Next calendar day shows the reward again and allows claiming
        assertFalse(reloaded.focusProgress.value.hasClaimedDailyCheckInToday(dayTwoMillis))
        reloaded.claimDailyCheckIn(dayTwoMillis)
        assertTrue(reloaded.focusProgress.value.hasClaimedDailyCheckInToday(dayTwoMillis))
        assertEquals(60, reloaded.focusProgress.value.careerPoints)

        OpalRepository.resetForTests()
    }

    @Test
    fun testFocusDurationGoalAndStreakCounter() {
        val context = RuntimeEnvironment.getApplication()
        OpalRepository.resetForTests()
        val repo = OpalRepository.getInstance(context)

        val now = java.time.ZonedDateTime.of(
            2026, 6, 15, 14, 0, 0, 0, java.time.ZoneId.systemDefault()
        ).toInstant().toEpochMilli()
        val oneDayMs = 24L * 60L * 60L * 1000L

        // Empty history starts at 0 streak and 7-day strip
        val emptySummary = com.example.model.computeFocusDurationStreak(
            focusEntries = emptyList(),
            dailyGoalMinutes = 30,
            nowMillis = now
        )
        assertEquals(0, emptySummary.currentStreakDays)
        assertEquals(0, emptySummary.bestStreakDays)
        assertFalse(emptySummary.isGoalMetToday)
        assertEquals(7, emptySummary.last7Days.size)

        // Helper to build a completed entry on dayOffset (0 = today, 1 = yesterday, ...)
        fun entry(id: String, daysAgo: Long, actualSeconds: Int) = FocusTimerHistoryEntry(
            id = id,
            startedAtMillis = now - daysAgo * oneDayMs,
            endedAtMillis = now - daysAgo * oneDayMs + actualSeconds * 1000L,
            intendedDurationSeconds = actualSeconds,
            actualDurationSeconds = actualSeconds,
            modeTitle = "Deep Work",
            isLockdownMode = true,
            completedNaturally = true,
            earnedPoints = 20
        )

        // 2 consecutive days up through yesterday, today still pending -> active 2-day streak at risk
        val yesterdayStreakEntries = listOf(
            entry("y1", 1, 1800), // 30m yesterday
            entry("y2", 2, 900),  // 15m + 15m two days ago = 30m
            entry("y2b", 2, 900),
            entry("old", 4, 2400) // gap on day 3 breaks older run
        )
        val pendingToday = com.example.model.computeFocusDurationStreak(
            focusEntries = yesterdayStreakEntries,
            dailyGoalMinutes = 30,
            nowMillis = now
        )
        assertEquals(2, pendingToday.currentStreakDays)
        assertEquals(2, pendingToday.bestStreakDays)
        assertFalse(pendingToday.isGoalMetToday)
        assertTrue(pendingToday.isStreakAtRiskToday)

        // Completing today's 30m goal extends streak to 3 days
        val threeDayEntries = yesterdayStreakEntries + entry("t1", 0, 1800)
        val metToday = com.example.model.computeFocusDurationStreak(
            focusEntries = threeDayEntries,
            dailyGoalMinutes = 30,
            nowMillis = now
        )
        assertEquals(3, metToday.currentStreakDays)
        assertEquals(3, metToday.bestStreakDays)
        assertTrue(metToday.isGoalMetToday)
        assertFalse(metToday.isStreakAtRiskToday)
        assertEquals(1800, metToday.todayFocusedSeconds)
        assertTrue(metToday.last7Days.last().isToday)
        assertTrue(metToday.last7Days.last().isGoalMet)

        // Repository records today + yesterday entries against real system clock & persists custom goal
        val realNow = System.currentTimeMillis()
        repo.clearFocusHistory()
        repo.setDailyFocusGoalMinutes(15)
        assertEquals(15, repo.focusProgress.value.dailyFocusGoalMinutes)

        repo.recordFocusHistoryEntry(
            FocusTimerHistoryEntry(
                id = "real_yday",
                startedAtMillis = realNow - oneDayMs,
                endedAtMillis = realNow - oneDayMs + 900_000L,
                intendedDurationSeconds = 900,
                actualDurationSeconds = 900,
                modeTitle = "Deep Work",
                isLockdownMode = true,
                completedNaturally = true,
                earnedPoints = 20
            )
        )
        repo.recordFocusHistoryEntry(
            FocusTimerHistoryEntry(
                id = "real_today",
                startedAtMillis = realNow - 1_200_000L,
                endedAtMillis = realNow - 300_000L,
                intendedDurationSeconds = 900,
                actualDurationSeconds = 900,
                modeTitle = "Deep Work",
                isLockdownMode = true,
                completedNaturally = true,
                earnedPoints = 20
            )
        )
        assertEquals(2, repo.focusProgress.value.consecutiveDayStreak)

        // Raising goal above logged 15m/day resets current duration streak to 0
        repo.setDailyFocusGoalMinutes(45)
        assertEquals(45, repo.focusProgress.value.dailyFocusGoalMinutes)
        assertEquals(0, repo.focusProgress.value.consecutiveDayStreak)

        // Lowering back to 15m restores the 2-day streak and persists across reload
        repo.setDailyFocusGoalMinutes(15)
        assertEquals(2, repo.focusProgress.value.consecutiveDayStreak)

        OpalRepository.resetForTests()
        val reloaded = OpalRepository.getInstance(context)
        assertEquals(15, reloaded.focusProgress.value.dailyFocusGoalMinutes)
        assertEquals(2, reloaded.focusProgress.value.consecutiveDayStreak)

        reloaded.clearFocusHistory()
        OpalRepository.resetForTests()
    }

    @Test
    @org.robolectric.annotation.Config(sdk = [26])
    fun testWeeklyFocusChartAndAppOpenReasonsOnAndroid8() {
        assertEquals(android.os.Build.VERSION_CODES.O, android.os.Build.VERSION.SDK_INT)

        val now = java.time.ZonedDateTime.of(
            2026, 7, 19, 15, 0, 0, 0, java.time.ZoneId.systemDefault()
        ).toInstant().toEpochMilli()
        val oneDayMs = 24L * 60L * 60L * 1000L

        val entries = listOf(
            FocusTimerHistoryEntry(
                id = "w0_today_a",
                startedAtMillis = now - 3600_000L,
                endedAtMillis = now - 1800_000L,
                intendedDurationSeconds = 1800,
                actualDurationSeconds = 1800,
                modeTitle = "Deep Work",
                isLockdownMode = true,
                completedNaturally = true,
                earnedPoints = 30
            ),
            FocusTimerHistoryEntry(
                id = "w0_today_b",
                startedAtMillis = now - 7200_000L,
                endedAtMillis = now - 6300_000L,
                intendedDurationSeconds = 900,
                actualDurationSeconds = 900,
                modeTitle = "Pomodoro",
                isLockdownMode = false,
                completedNaturally = true,
                earnedPoints = 15
            ),
            FocusTimerHistoryEntry(
                id = "w0_day_minus_2",
                startedAtMillis = now - 2 * oneDayMs,
                endedAtMillis = now - 2 * oneDayMs + 1200_000L,
                intendedDurationSeconds = 1200,
                actualDurationSeconds = 1200,
                modeTitle = "Quick Reset",
                isLockdownMode = true,
                completedNaturally = true,
                earnedPoints = 20
            ),
            FocusTimerHistoryEntry(
                id = "w1_prev_week",
                startedAtMillis = now - 8 * oneDayMs,
                endedAtMillis = now - 8 * oneDayMs + 2400_000L,
                intendedDurationSeconds = 2400,
                actualDurationSeconds = 2400,
                modeTitle = "Deep Work",
                isLockdownMode = true,
                completedNaturally = true,
                earnedPoints = 40
            )
        )

        // Current 7-day window aggregates daily totals accurately (today = 2700s = 45m, 2d ago = 1200s = 20m)
        val currentWeek = com.example.model.computeWeeklyFocusChartData(
            entries = entries,
            weekOffset = 0,
            nowMillis = now
        )
        assertEquals(7, currentWeek.days.size)
        assertEquals(3900, currentWeek.totalWeekSeconds)
        assertEquals(2700, currentWeek.maxDaySeconds)
        assertEquals(3900 / 7, currentWeek.dailyAvgSeconds)
        val todayBar = currentWeek.days.last()
        assertTrue(todayBar.isToday)
        assertEquals("TODAY", todayBar.dayShortLabel)
        assertEquals(2700, todayBar.totalSeconds)
        assertEquals(45, todayBar.roundedMinutes)
        assertEquals(2, todayBar.sessionCount)

        // Previous 7-day window captures older session
        val prevWeek = com.example.model.computeWeeklyFocusChartData(
            entries = entries,
            weekOffset = -1,
            nowMillis = now
        )
        assertEquals(7, prevWeek.days.size)
        assertEquals(2400, prevWeek.totalWeekSeconds)

        // Verify opening a distracting app & logging its unlock reason records both app and reason on SDK 26
        val context = RuntimeEnvironment.getApplication()
        OpalRepository.resetForTests()
        val repo = OpalRepository.getInstance(context)
        repo.clearDistractingAppUsage()
        repo.clearUnlockReasonLogs()

        val openedApp = AppItem(
            packageName = "com.example.streamapp",
            appName = "StreamApp",
            category = AppCategory.ENTERTAINMENT,
            usageMinutesToday = 14,
            dailyLimitMinutes = 30,
            isBlocked = true,
            isDistracting = true
        )
        repo.simulateLaunchApp(openedApp)
        repo.grantTemporaryBreak(
            packageName = openedApp.packageName,
            minutes = 10,
            reason = "Work / Study",
            fromInAppSimulation = true
        )

        val openEntry = repo.distractingAppUsageHistory.value.firstOrNull { it.packageName == "com.example.streamapp" }
        assertNotNull(openEntry)
        assertEquals("StreamApp", openEntry?.appName)
        assertEquals(1, openEntry?.openCount)

        val reasonEntry = repo.unlockReasonLogs.value.firstOrNull { it.packageName == "com.example.streamapp" }
        assertNotNull(reasonEntry)
        assertEquals("StreamApp", reasonEntry?.appName)
        assertEquals("Work / Study", reasonEntry?.reason)
        assertEquals(10, reasonEntry?.durationMinutes)

        repo.clearDistractingAppUsage()
        repo.clearUnlockReasonLogs()
        OpalRepository.resetForTests()
    }

    @Test
    @org.robolectric.annotation.Config(sdk = [26])
    fun testFlowstateRenameAndCalendarDayStatsFilteringOnAndroid8() {
        val context = RuntimeEnvironment.getApplication()
        assertEquals("Flowstate", context.getString(R.string.app_name))
        assertTrue(context.resources.getIdentifier("flowstate_launcher_fg", "drawable", context.packageName) != 0)
        assertTrue(context.resources.getIdentifier("ic_launcher_foreground", "drawable", context.packageName) != 0)
        assertTrue(context.resources.getIdentifier("ic_launcher_background", "drawable", context.packageName) != 0)

        val now = java.time.ZonedDateTime.of(
            2026, 8, 18, 14, 0, 0, 0, java.time.ZoneId.systemDefault()
        ).toInstant().toEpochMilli()
        val oneDayMs = 24L * 60L * 60L * 1000L
        val todayKey = com.example.model.todayDateKey(now)
        val yesterdayKey = com.example.model.todayDateKey(now - oneDayMs)

        val focusEntries = listOf(
            FocusTimerHistoryEntry(
                id = "fh_today",
                startedAtMillis = now - 1800_000L,
                endedAtMillis = now,
                intendedDurationSeconds = 1800,
                actualDurationSeconds = 1800,
                modeTitle = "Deep Work",
                isLockdownMode = true,
                completedNaturally = true,
                earnedPoints = 30
            ),
            FocusTimerHistoryEntry(
                id = "fh_yday",
                startedAtMillis = now - oneDayMs,
                endedAtMillis = now - oneDayMs + 1200_000L,
                intendedDurationSeconds = 1200,
                actualDurationSeconds = 1200,
                modeTitle = "Pomodoro",
                isLockdownMode = false,
                completedNaturally = true,
                earnedPoints = 20
            )
        )

        val usageEntries = listOf(
            DistractingAppDailyUsage(
                id = "u_today",
                dateKey = todayKey,
                timestampMillis = now,
                packageName = "com.example.todayapp",
                appName = "TodayApp",
                categoryLabel = "Social",
                openCount = 3,
                usageSeconds = 900
            ),
            DistractingAppDailyUsage(
                id = "u_yday",
                dateKey = yesterdayKey,
                timestampMillis = now - oneDayMs,
                packageName = "com.example.ydayapp",
                appName = "YdayApp",
                categoryLabel = "Social",
                openCount = 5,
                usageSeconds = 1500
            )
        )

        val reasonEntries = listOf(
            com.example.model.AppUnlockReasonLog(
                id = "r_today",
                timestampMillis = now,
                dateKey = todayKey,
                packageName = "com.example.todayapp",
                appName = "TodayApp",
                reason = "Urgent Reply",
                durationMinutes = 5
            ),
            com.example.model.AppUnlockReasonLog(
                id = "r_yday",
                timestampMillis = now - oneDayMs,
                dateKey = yesterdayKey,
                packageName = "com.example.ydayapp",
                appName = "YdayApp",
                reason = "Work / Study",
                durationMinutes = 10
            )
        )

        val monthGrid = com.example.model.buildCalendarMonthGrid(
            monthOffset = 0,
            focusEntries = focusEntries,
            distractingUsage = usageEntries,
            unlockReasonLogs = reasonEntries,
            nowMillis = now
        )
        assertTrue(monthGrid.monthTitle.contains("2026"))
        assertEquals(0, monthGrid.cells.size % 7)
        val todayCell = monthGrid.cells.firstOrNull { it.dateKey == todayKey }
        assertNotNull(todayCell)
        assertTrue(todayCell!!.isToday)
        assertTrue(todayCell.hasActivity)
        assertEquals(1800, todayCell.focusSeconds)
        assertEquals(3, todayCell.distractingOpens)
        assertEquals(1, todayCell.unlockCount)

        // Selecting yesterday returns ONLY yesterday's focus sessions, opens, and unlock reasons
        val yesterdayStats = com.example.model.filterStatsForDate(
            dateKey = yesterdayKey,
            focusEntries = focusEntries,
            distractingUsage = usageEntries,
            unlockReasonLogs = reasonEntries,
            nowMillis = now
        )
        assertEquals(yesterdayKey, yesterdayStats.dateKey)
        assertTrue(yesterdayStats.displayDate.startsWith("YESTERDAY"))
        assertEquals(1, yesterdayStats.focusEntries.size)
        assertEquals("fh_yday", yesterdayStats.focusEntries.first().id)
        assertEquals(1, yesterdayStats.distractingApps.size)
        assertEquals("YdayApp", yesterdayStats.distractingApps.first().appName)
        assertEquals(1, yesterdayStats.unlockReasons.size)
        assertEquals("Work / Study", yesterdayStats.unlockReasons.first().reason)
        assertEquals(1200, yesterdayStats.focusActualSeconds)
        assertEquals(5, yesterdayStats.totalAppOpens)
    }

    @Test
    @org.robolectric.annotation.Config(sdk = [26])
    fun testMidnightDailyPointsAndPassesResetOnAndroid8() {
        val context = RuntimeEnvironment.getApplication()
        OpalRepository.resetForTests()
        val repo = OpalRepository.getInstance(context)

        val zone = java.time.ZoneId.systemDefault()
        val dayOneNight = java.time.ZonedDateTime.of(2026, 9, 20, 23, 55, 0, 0, zone)
            .toInstant().toEpochMilli()
        val dayTwo0001 = java.time.ZonedDateTime.of(2026, 9, 21, 0, 1, 0, 0, zone)
            .toInstant().toEpochMilli()

        // Roll over to Day 1 and earn points + spend break pass
        repo.ensureDailyRollover(dayOneNight)
        repo.awardFocusPoints(45, "Late Night Study", "SESSION", dayOneNight)
        assertEquals(45, repo.focusProgress.value.pointsEarnedToday)
        assertEquals(45, repo.focusProgress.value.careerPoints)

        // Spend a pass on Day 1
        val app = AppItem(
            packageName = "com.example.distraction",
            appName = "Distraction",
            category = AppCategory.SOCIAL,
            usageMinutesToday = 10,
            dailyLimitMinutes = 30,
            isBlocked = true,
            isDistracting = true
        )
        repo.simulateLaunchApp(app)
        repo.grantTemporaryBreak(app.packageName, 5, "Quick Check", fromInAppSimulation = true)
        assertTrue(repo.focusProgress.value.emergencySnoozePasses < com.example.model.DEFAULT_DAILY_BREAK_PASSES)

        // Cross midnight to 00:01 AM on Day 2 while app stays alive in memory
        val rolledOver = repo.ensureDailyRollover(dayTwo0001)
        assertTrue(rolledOver)
        assertEquals(0, repo.focusProgress.value.pointsEarnedToday)
        assertEquals(com.example.model.DEFAULT_DAILY_BREAK_PASSES, repo.focusProgress.value.emergencySnoozePasses)
        assertEquals(com.example.model.DEFAULT_DAILY_BREAK_PASSES, repo.focusSession.value.emergencySnoozePassesRemaining)
        assertEquals(45, repo.focusProgress.value.careerPoints)
        assertEquals("2026-09-21", repo.focusProgress.value.dailyResetDateKey)
        assertFalse(repo.focusProgress.value.hasClaimedDailyCheckInToday(dayTwo0001))

        repo.clearUnlockReasonLogs()
        OpalRepository.resetForTests()
    }

    @Test
    @org.robolectric.annotation.Config(sdk = [26])
    fun testWhatsAppNotificationListenerAndFilteringOnAndroid8() {
        val context = RuntimeEnvironment.getApplication()
        OpalRepository.resetForTests()
        val repo = OpalRepository.getInstance(context)

        assertTrue(OpalRepository.isWhatsAppNotificationPackage("com.whatsapp"))
        assertTrue(OpalRepository.isWhatsAppNotificationPackage("com.whatsapp.w4b"))
        assertTrue(OpalRepository.isWhatsAppNotificationPackage("com.whatsapp.dual"))
        assertFalse(OpalRepository.isWhatsAppNotificationPackage("org.telegram.messenger"))

        val ongoingBanner = android.app.Notification.Builder(context, com.example.compat.OreoCompat.CHANNEL_ALERTS)
            .setContentTitle("WhatsApp Web")
            .setContentText("WhatsApp Web is currently active")
            .setOngoing(true)
            .build()
        val ongoingSbn = android.service.notification.StatusBarNotification(
            "com.whatsapp",
            "com.whatsapp",
            1,
            null,
            1000,
            0,
            0,
            ongoingBanner,
            android.os.Process.myUserHandle(),
            System.currentTimeMillis()
        )
        assertFalse(com.example.service.WhatsAppNotificationListenerService.isRealIncomingWhatsAppAlert(ongoingSbn))

        val incomingMsg = android.app.Notification.Builder(context, com.example.compat.OreoCompat.CHANNEL_ALERTS)
            .setContentTitle("Mom")
            .setContentText("Call me when free")
            .setCategory(android.app.Notification.CATEGORY_MESSAGE)
            .build()
        val messageSbn = android.service.notification.StatusBarNotification(
            "com.whatsapp",
            "com.whatsapp",
            2,
            null,
            1000,
            0,
            0,
            incomingMsg,
            android.os.Process.myUserHandle(),
            System.currentTimeMillis()
        )
        assertTrue(com.example.service.WhatsAppNotificationListenerService.isRealIncomingWhatsAppAlert(messageSbn))

        repo.startFocusSession(
            durationMinutes = 15,
            mode = SessionMode.DEEP_WORK,
            isDeepFocus = true,
            isLockdownMode = true,
            releaseLockdownOnCall = true,
            releaseLockdownOnWhatsApp = true
        )
        assertTrue(repo.focusSession.value.isLockdownMode)

        val listenerController = org.robolectric.Robolectric.buildService(
            com.example.service.WhatsAppNotificationListenerService::class.java
        ).create()
        listenerController.get().onNotificationPosted(messageSbn)

        assertFalse(repo.focusSession.value.isLockdownMode)
        assertTrue(repo.focusSession.value.lockdownReleasedForWhatsApp)
        assertTrue(repo.focusSession.value.isRunning)

        repo.stopFocusSession()
        listenerController.destroy()
        OpalRepository.resetForTests()
    }

    @Test
    @org.robolectric.annotation.Config(sdk = [26])
    fun testBatteryOptimizationScreenOffSleepAndChronometerDeduplicationOnAndroid8() {
        val context = RuntimeEnvironment.getApplication()
        OpalRepository.resetForTests()
        val repo = OpalRepository.getInstance(context)

        // Start a 15-minute lockdown stint
        repo.startFocusSession(
            durationMinutes = 15,
            mode = SessionMode.DEEP_WORK,
            isDeepFocus = true,
            isLockdownMode = true
        )
        val started = repo.focusSession.value
        assertTrue(started.isRunning)
        assertTrue(started.isLockdownMode)

        // Notification signature must NOT change when only remainingSeconds ticks downward
        val sigSec900 = com.example.service.OpalBlockerService.computeNotificationSignature(
            started.copy(remainingSeconds = 900)
        )
        val sigSec842 = com.example.service.OpalBlockerService.computeNotificationSignature(
            started.copy(remainingSeconds = 842)
        )
        assertEquals(sigSec900, sigSec842)

        // State transitions (paused, call release, completed) produce distinct notification signatures
        val sigPaused = com.example.service.OpalBlockerService.computeNotificationSignature(
            started.copy(isPaused = true, remainingSeconds = 842)
        )
        assertFalse(sigSec900 == sigPaused)

        // Built notification on Android 8 uses native countdown chronometer when running unpaused
        val serviceController = org.robolectric.Robolectric.buildService(
            com.example.service.OpalBlockerService::class.java
        ).create()
        val service = serviceController.get()
        val runningNotif = service.buildSessionNotification(started)
        assertTrue(runningNotif.extras.getBoolean(android.app.Notification.EXTRA_SHOW_CHRONOMETER))
        assertTrue(runningNotif.extras.getBoolean(android.app.Notification.EXTRA_CHRONOMETER_COUNT_DOWN))

        val pausedNotif = service.buildSessionNotification(started.copy(isPaused = true, remainingSeconds = 842))
        assertFalse(pausedNotif.extras.getBoolean(android.app.Notification.EXTRA_SHOW_CHRONOMETER))

        // Turning screen OFF halts ticker while preserving stintEndTimeMillis;
        // Turning screen back ON catches up immediately from wall clock or completes stint cleanly
        repo.setScreenInteractive(false)
        assertFalse(repo.isScreenInteractive.value)

        val tenMinutesLater = started.startedAtMillis + 600_000L
        repo.setScreenInteractive(true, tenMinutesLater)
        assertTrue(repo.isScreenInteractive.value)
        assertTrue(repo.focusSession.value.isRunning)
        assertTrue(repo.focusSession.value.remainingSeconds in 299..301)

        // If stint finishes while screen was off, waking screen completes lockdown cleanly
        repo.setScreenInteractive(false)
        repo.setScreenInteractive(true, started.stintEndTimeMillis + 1_000L)
        assertFalse(repo.focusSession.value.isRunning)
        assertTrue(repo.focusSession.value.isLockdownCompleted)
        assertTrue(repo.focusSession.value.lastEarnedPoints >= 15)

        // O(1) package lookup matches loaded app list
        repo.apps.value.firstOrNull()?.let { firstApp ->
            assertEquals(firstApp.packageName, repo.getAppByPackage(firstApp.packageName)?.packageName)
        }

        repo.acknowledgeLockdownCompletion()
        serviceController.destroy()
        OpalRepository.resetForTests()
    }

    @Test
    fun testDailyAndWeeklyTotalScreenTimeAggregationAndPersistence() {
        val context = RuntimeEnvironment.getApplication()
        OpalRepository.resetForTests()
        val repo = OpalRepository.getInstance(context)
        repo.clearDailyScreenTimeHistory()
        repo.clearDistractingAppUsage()

        val zone = java.time.ZoneId.systemDefault()
        val nowMillis = java.time.LocalDate.of(2026, 11, 20)
            .atTime(14, 0)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

        val todayKey = "2026-11-20"
        val threeDaysAgoKey = "2026-11-17"
        val sixDaysAgoKey = "2026-11-14"
        val tenDaysAgoKey = "2026-11-10" // previous week window

        val dailyEntries = listOf(
            com.example.model.DailyDeviceScreenTimeEntry(
                dateKey = todayKey,
                timestampMillis = nowMillis,
                totalScreenTimeSeconds = 5400 // 90m
            ),
            com.example.model.DailyDeviceScreenTimeEntry(
                dateKey = threeDaysAgoKey,
                timestampMillis = nowMillis - 3L * 86_400_000L,
                totalScreenTimeSeconds = 7200 // 120m
            ),
            com.example.model.DailyDeviceScreenTimeEntry(
                dateKey = sixDaysAgoKey,
                timestampMillis = nowMillis - 6L * 86_400_000L,
                totalScreenTimeSeconds = 3600 // 60m
            ),
            com.example.model.DailyDeviceScreenTimeEntry(
                dateKey = tenDaysAgoKey,
                timestampMillis = nowMillis - 10L * 86_400_000L,
                totalScreenTimeSeconds = 9000 // 150m (outside current 7-day week)
            )
        )

        val distractingEntries = listOf(
            DistractingAppDailyUsage(
                id = "u_today",
                dateKey = todayKey,
                timestampMillis = nowMillis,
                packageName = "com.instagram.android",
                appName = "Instagram",
                categoryLabel = "Social",
                openCount = 4,
                usageSeconds = 1800
            )
        )

        // 1. Averages & 7-day rolling weekly total
        val averages = computeScreenTimeAverages(
            appUsageEntries = distractingEntries,
            focusEntries = emptyList(),
            todayTotalScreenTimeMinutes = 60, // 3600s < recorded 5400s -> uses maxOf = 5400s
            nowMillis = nowMillis,
            dailyScreenTimeEntries = dailyEntries
        )
        assertEquals(4, averages.totalTrackedDays)
        assertEquals(5400, averages.todayTotalScreenTimeSeconds)
        assertEquals(5400 + 7200 + 3600, averages.thisWeekTotalScreenTimeSeconds)
        assertEquals((5400 + 7200 + 3600 + 9000) / 4, averages.avgDailyScreenTimeSeconds)

        // 2. Weekly bar chart data: current week (weekOffset = 0) and previous week (weekOffset = -1)
        val currentWeek = com.example.model.computeWeeklyScreenTimeChartData(
            dailyScreenTimeEntries = dailyEntries,
            distractingUsage = distractingEntries,
            todayTotalScreenTimeMinutes = 60,
            weekOffset = 0,
            nowMillis = nowMillis
        )
        assertEquals(7, currentWeek.days.size)
        assertEquals(5400, currentWeek.todaySeconds)
        assertEquals(16200, currentWeek.totalWeekSeconds)
        assertEquals(16200 / 7, currentWeek.dailyAvgSeconds)
        assertTrue(currentWeek.days.last().isToday)
        assertEquals(5400, currentWeek.days.last().totalSeconds)

        val previousWeek = com.example.model.computeWeeklyScreenTimeChartData(
            dailyScreenTimeEntries = dailyEntries,
            distractingUsage = distractingEntries,
            todayTotalScreenTimeMinutes = 60,
            weekOffset = -1,
            nowMillis = nowMillis
        )
        assertEquals(7, previousWeek.days.size)
        assertEquals(9000, previousWeek.totalWeekSeconds)
        assertEquals(9000, previousWeek.days.first { it.dateKey == tenDaysAgoKey }.totalSeconds)

        // 3. Calendar grid & selected day stats carry daily total screen time
        val calendarGrid = com.example.model.buildCalendarMonthGrid(
            monthOffset = 0,
            focusEntries = emptyList(),
            distractingUsage = distractingEntries,
            unlockReasonLogs = emptyList(),
            nowMillis = nowMillis,
            dailyScreenTime = dailyEntries
        )
        val nov17Cell = calendarGrid.cells.firstOrNull { it.dateKey == threeDaysAgoKey }
        assertNotNull(nov17Cell)
        assertTrue(nov17Cell!!.hasActivity)
        assertEquals(7200, nov17Cell.totalScreenTimeSeconds)

        val selectedNov17 = com.example.model.filterStatsForDate(
            dateKey = threeDaysAgoKey,
            focusEntries = emptyList(),
            distractingUsage = distractingEntries,
            unlockReasonLogs = emptyList(),
            nowMillis = nowMillis,
            dailyScreenTime = dailyEntries,
            todayTotalScreenTimeMinutes = 60
        )
        assertEquals(7200, selectedNov17.totalScreenTimeSeconds)

        // 4. Repository persistence across reset and ViewModel exposure
        dailyEntries.forEach { repo.upsertDailyScreenTime(it) }
        assertTrue(repo.dailyScreenTimeHistory.value.any { it.dateKey == tenDaysAgoKey && it.totalScreenTimeSeconds == 9000 })

        OpalRepository.resetForTests()
        val reloadedRepo = OpalRepository.getInstance(context)
        assertTrue(reloadedRepo.dailyScreenTimeHistory.value.any { it.dateKey == threeDaysAgoKey && it.totalScreenTimeSeconds == 7200 })
        assertTrue(reloadedRepo.dailyScreenTimeHistory.value.any { it.dateKey == tenDaysAgoKey && it.totalScreenTimeSeconds == 9000 })

        reloadedRepo.clearDailyScreenTimeHistory()
        reloadedRepo.clearDistractingAppUsage()
        OpalRepository.resetForTests()
    }

    @Test
    fun testPerAppDailyAndWeeklyScreenTimeBreakdownAndPersistence() {
        OpalRepository.resetForTests()
        val context = RuntimeEnvironment.getApplication()
        val repo = OpalRepository.getInstance(context)
        repo.clearAllAppDailyUsage()

        val zone = java.time.ZoneId.systemDefault()
        val today = java.time.LocalDate.of(2026, 11, 25)
        val nowMillis = today.atTime(15, 0).atZone(zone).toInstant().toEpochMilli()
        val todayKey = today.toString()
        val twoDaysAgoKey = today.minusDays(2).toString()

        val apps = listOf(
            AppItem(
                packageName = "com.instagram.android",
                appName = "Instagram",
                category = AppCategory.SOCIAL,
                usageMinutesToday = 45,
                isBlocked = true,
                isDistracting = true
            ),
            AppItem(
                packageName = "com.slack",
                appName = "Slack",
                category = AppCategory.PRODUCTIVITY,
                usageMinutesToday = 30,
                isBlocked = false,
                isDistracting = false
            )
        )

        val entries = listOf(
            com.example.model.AppScreenTimeDailyEntry(
                dateKey = todayKey,
                timestampMillis = nowMillis,
                packageName = "com.instagram.android",
                appName = "Instagram",
                category = AppCategory.SOCIAL,
                usageSeconds = 2700,
                openCount = 6
            ),
            com.example.model.AppScreenTimeDailyEntry(
                dateKey = twoDaysAgoKey,
                timestampMillis = nowMillis - 2L * 86_400_000L,
                packageName = "com.instagram.android",
                appName = "Instagram",
                category = AppCategory.SOCIAL,
                usageSeconds = 1800,
                openCount = 4
            ),
            com.example.model.AppScreenTimeDailyEntry(
                dateKey = twoDaysAgoKey,
                timestampMillis = nowMillis - 2L * 86_400_000L,
                packageName = "com.spotify.music",
                appName = "Spotify",
                category = AppCategory.ENTERTAINMENT,
                usageSeconds = 1200,
                openCount = 2
            )
        )

        val daySummary = com.example.model.computePerAppScreenTimeBreakdown(
            allAppDailyEntries = entries,
            apps = apps,
            selectedDateKey = todayKey,
            period = com.example.model.PerAppBreakdownPeriod.DAY,
            nowMillis = nowMillis
        )
        assertEquals(2, daySummary.items.size)
        assertEquals("com.instagram.android", daySummary.items.first().packageName)
        assertEquals(2700, daySummary.items.first().totalUsageSeconds)
        assertEquals(1800, daySummary.items[1].totalUsageSeconds)
        assertEquals(7, daySummary.items.first().dailySeries.size)

        val weekSummary = com.example.model.computePerAppScreenTimeBreakdown(
            allAppDailyEntries = entries,
            apps = apps,
            selectedDateKey = todayKey,
            period = com.example.model.PerAppBreakdownPeriod.WEEK,
            nowMillis = nowMillis
        )
        assertEquals(3, weekSummary.items.size)
        assertEquals(4500, weekSummary.items.first().totalUsageSeconds)
        assertEquals(10, weekSummary.items.first().totalOpens)

        val filteredProductivity = com.example.model.computePerAppScreenTimeBreakdown(
            allAppDailyEntries = entries,
            apps = apps,
            selectedDateKey = todayKey,
            period = com.example.model.PerAppBreakdownPeriod.WEEK,
            categoryFilter = AppCategory.PRODUCTIVITY,
            searchQuery = "sla",
            nowMillis = nowMillis
        )
        assertEquals(1, filteredProductivity.items.size)
        assertEquals("com.slack", filteredProductivity.items.first().packageName)

        // Repository SharedPreferences persistence check
        entries.forEach { repo.upsertAllAppDailyUsage(it) }
        OpalRepository.resetForTests()
        val reloaded = OpalRepository.getInstance(context)
        assertTrue(reloaded.allAppDailyUsageHistory.value.any { it.packageName == "com.spotify.music" && it.usageSeconds == 1200 })

        reloaded.clearAllAppDailyUsage()
        OpalRepository.resetForTests()
    }

    @Test
    @org.robolectric.annotation.Config(sdk = [26])
    fun testWeeklyScreenTimeGoalProgressAndDeduplicatedAlertsOnApi26() {
        OpalRepository.resetForTests()
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("apex_weekly_goal_prefs", android.content.Context.MODE_PRIVATE)
            .edit().clear().commit()
        val repo = OpalRepository.getInstance(context)
        repo.clearDailyScreenTimeHistory()
        repo.clearDistractingAppUsage()

        val nowMillis = System.currentTimeMillis()
        val zone = java.time.ZoneId.systemDefault()
        val monday = com.example.model.currentCalendarWeekStartDate(nowMillis)
        val mondayKey = monday.toString()
        val mondayMillis = monday.atTime(10, 0).atZone(zone).toInstant().toEpochMilli()

        // Budget: 10 hours (600 mins = 36,000 seconds)
        repo.setWeeklyScreenTimeGoal(
            weeklyBudgetMinutes = 600,
            alertAt80Percent = true,
            alertAt100Percent = true
        )

        // Adding 8.5 hours on Monday (30,600s -> 85% of 36,000s) triggers 80% alert automatically
        repo.upsertDailyScreenTime(
            com.example.model.DailyDeviceScreenTimeEntry(
                dateKey = mondayKey,
                timestampMillis = mondayMillis,
                totalScreenTimeSeconds = 30_600
            )
        )

        val progress85 = com.example.model.computeWeeklyBudgetProgress(
            dailyScreenTimeEntries = repo.dailyScreenTimeHistory.value,
            distractingUsage = emptyList(),
            todayTotalScreenTimeMinutes = 0,
            goal = repo.weeklyScreenTimeGoal.value,
            nowMillis = nowMillis
        )
        assertEquals(mondayKey, progress85.weekStartKey)
        assertEquals(com.example.model.WeeklyBudgetAlertThreshold.APPROACHING_80, progress85.thresholdReached)
        assertEquals(mondayKey, repo.weeklyScreenTimeGoal.value.lastAlerted80WeekKey)

        // Deduplicated within same week
        val repeat80Trigger = repo.evaluateWeeklyScreenTimeBudgetAlert(nowMillis)
        assertEquals(com.example.model.WeeklyBudgetAlertThreshold.NONE, repeat80Trigger)

        val nm = context.getSystemService(android.content.Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        val postedAfter80 = org.robolectric.Shadows.shadowOf(nm).allNotifications
        assertTrue(postedAfter80.any { it.channelId == com.example.compat.OreoCompat.CHANNEL_ALERTS })

        // Cross 100% by updating Monday to 10.5 hours (37,800s > 36,000s) -> automatically triggers 100% alert
        repo.upsertDailyScreenTime(
            com.example.model.DailyDeviceScreenTimeEntry(
                dateKey = mondayKey,
                timestampMillis = mondayMillis,
                totalScreenTimeSeconds = 37_800
            )
        )
        assertEquals(mondayKey, repo.weeklyScreenTimeGoal.value.lastAlerted100WeekKey)

        // Deduplicated for 100% in same week too
        val repeat100Trigger = repo.evaluateWeeklyScreenTimeBudgetAlert(nowMillis)
        assertEquals(com.example.model.WeeklyBudgetAlertThreshold.NONE, repeat100Trigger)

        repo.clearDailyScreenTimeHistory()
        OpalRepository.resetForTests()
    }

    @Test
    fun testGuidedOnboardingCompletionAndReopenPersistence() {
        OpalRepository.resetForTests()
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("apex_onboarding_prefs", android.content.Context.MODE_PRIVATE)
            .edit().clear().commit()

        val repo = OpalRepository.getInstance(context)
        assertFalse(repo.onboardingState.value.hasCompletedOnboarding)
        assertTrue(repo.isOnboardingDialogOpen.value)

        repo.completeOnboarding(initialWeeklyGoalMinutes = 1260)
        assertTrue(repo.onboardingState.value.hasCompletedOnboarding)
        assertFalse(repo.isOnboardingDialogOpen.value)
        assertEquals(1260, repo.weeklyScreenTimeGoal.value.safeBudgetMinutes)

        OpalRepository.resetForTests()
        val reloaded = OpalRepository.getInstance(context)
        assertTrue(reloaded.onboardingState.value.hasCompletedOnboarding)
        assertFalse(reloaded.isOnboardingDialogOpen.value)
        assertEquals(1260, reloaded.weeklyScreenTimeGoal.value.safeBudgetMinutes)

        reloaded.reopenOnboarding()
        assertTrue(reloaded.isOnboardingDialogOpen.value)

        OpalRepository.resetForTests()
    }

    @Test
    fun testCloudBackupModelsPayloadParityAndSafeOfflineAccess() {
        val profile = com.example.cloud.UserCloudProfile(
            id = "alice_uid",
            userId = "alice_uid",
            displayName = "Alice",
            email = "alice@example.com",
            weeklyBudgetMinutes = 1260,
            alertAt80Percent = true,
            alertAt100Percent = false,
            dailyFocusGoalMinutes = 45,
            careerPoints = 350,
            currentStreakDays = 4,
            lastSyncedDevice = null
        )
        val createMap = profile.toCreateMap("alice_uid")
        assertFalse(createMap.containsKey("id"))
        assertFalse(createMap.containsKey("lastSyncedDevice"))
        assertTrue(createMap.containsKey("createdAt"))
        assertTrue(createMap.containsKey("updatedAt"))
        assertEquals("alice_uid", createMap["userId"])

        val updateMap = profile.toUpdateMap()
        assertFalse(updateMap.containsKey("id"))
        assertFalse(updateMap.containsKey("userId"))
        assertFalse(updateMap.containsKey("createdAt"))
        assertTrue(updateMap.containsKey("updatedAt"))

        val routine = Routine(
            id = "R/1:Work",
            name = "Morning Deep Work",
            category = RoutineCategory.DEEP_WORK,
            difficulty = RoutineDifficulty.STRICT,
            isEnabled = true,
            startHour = 9,
            startMinute = 0,
            endHour = 12,
            endMinute = 0,
            daysOfWeek = setOf(1, 2, 3, 4, 5),
            blockedAppPackageNames = setOf("com.instagram.android")
        )
        val cloudRoutine = com.example.cloud.RoutineCloudDoc.fromLocal(routine, "alice_uid")
        assertEquals("R_1_Work", cloudRoutine.id)
        val routineMap = cloudRoutine.toCreateMap("alice_uid")
        assertFalse(routineMap.containsKey("id"))
        assertFalse(routineMap.containsKey("isEnabled"))
        assertEquals(true, routineMap["enabled"])
    }

    @Test
    fun testHeroReplacementIntentionSoundscapeAndBreath() {
        // 1. Verify Opal 3-tab primary navigation structure and route mappings
        val primaryTabs = com.example.ui.components.OpalPrimaryTab.values().map { it.name }
        assertEquals(listOf("HOME", "BLOCKS", "PROFILE"), primaryTabs)
        assertEquals(
            com.example.ui.components.OpalPrimaryTab.HOME,
            com.example.ui.components.OpalPrimaryTab.fromDestination(ApexNavDestination.DASHBOARD)
        )
        assertEquals(
            com.example.ui.components.OpalPrimaryTab.BLOCKS,
            com.example.ui.components.OpalPrimaryTab.fromDestination(ApexNavDestination.SHIELD)
        )
        assertEquals(
            com.example.ui.components.OpalPrimaryTab.BLOCKS,
            com.example.ui.components.OpalPrimaryTab.fromDestination(ApexNavDestination.ROUTINES)
        )
        assertEquals(
            com.example.ui.components.OpalPrimaryTab.BLOCKS,
            com.example.ui.components.OpalPrimaryTab.fromDestination(ApexNavDestination.FOCUS_TIMER)
        )
        assertEquals(
            com.example.ui.components.OpalPrimaryTab.PROFILE,
            com.example.ui.components.OpalPrimaryTab.fromDestination(ApexNavDestination.STATS)
        )

        // 2. Verify Daily Intention & Reflection persistence across repository reload + rollover
        OpalRepository.resetForTests()
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("apex_intentions_prefs", android.content.Context.MODE_PRIVATE)
            .edit().clear().commit()
        context.getSharedPreferences("apex_soundscape_prefs", android.content.Context.MODE_PRIVATE)
            .edit().clear().commit()

        val repo = OpalRepository.getInstance(context)
        val now = System.currentTimeMillis()
        repo.saveTodayIntention(
            intentionText = "Ship Flowstate Intentions & Soundscapes",
            mood = com.example.model.IntentionMood.LOCKED_IN,
            reflectionText = "Stayed off social feeds all morning",
            nowMillis = now
        )
        assertEquals("Ship Flowstate Intentions & Soundscapes", repo.todayIntention.value.intentionText)
        assertEquals(com.example.model.IntentionMood.LOCKED_IN, repo.todayIntention.value.mood)
        assertTrue(repo.todayIntention.value.hasIntention)
        assertTrue(repo.todayIntention.value.hasReflection)

        // 3. Verify Soundscape preferences persistence
        repo.updateSoundscapePreferences(
            com.example.model.AmbientSoundscapeState(
                selectedTrack = com.example.model.SoundscapeTrack.OBSIDIAN_DRONE,
                isPlaying = true,
                volume = 0.72f,
                syncWithFocusSession = false
            )
        )

        OpalRepository.resetForTests()
        val reloaded = OpalRepository.getInstance(context)
        assertEquals("Ship Flowstate Intentions & Soundscapes", reloaded.todayIntention.value.intentionText)
        assertEquals(com.example.model.IntentionMood.LOCKED_IN, reloaded.todayIntention.value.mood)
        assertEquals(
            com.example.model.SoundscapeTrack.OBSIDIAN_DRONE,
            reloaded.soundscapePreferences.value.selectedTrack
        )
        assertEquals(0.72f, reloaded.soundscapePreferences.value.volume, 0.01f)
        assertFalse(reloaded.soundscapePreferences.value.syncWithFocusSession)

        // 4. Verify Guided Breath cadences
        assertEquals(16, com.example.model.BreathPattern.BOX_4_4_4_4.cycleTotalSeconds)
        assertEquals(19, com.example.model.BreathPattern.CALM_4_7_8.cycleTotalSeconds)

        OpalRepository.resetForTests()
    }

    @Test
    fun testSharedSoundscapeRuntimeAndFocusSessionSync() {
        OpalRepository.resetForTests()
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("apex_soundscape_prefs", android.content.Context.MODE_PRIVATE)
            .edit().clear().commit()

        val repo = OpalRepository.getInstance(context)
        assertFalse(repo.soundscapeState.value.isPlaying)
        assertTrue(repo.soundscapeState.value.syncWithFocusSession)

        // Cycling soundscape track advances smoothly across all tracks
        val initialTrack = repo.soundscapeState.value.selectedTrack
        repo.cycleSoundscapeTrack()
        val secondTrack = repo.soundscapeState.value.selectedTrack
        assertTrue(initialTrack != secondTrack)

        // Starting Focus Session auto-starts synced soundscape, pausing pauses it, resuming restarts it, stopping stops it
        repo.startFocusSession(
            durationMinutes = 32,
            mode = SessionMode.DEEP_WORK,
            isDeepFocus = false,
            isLockdownMode = true
        )
        assertEquals(32, repo.focusSession.value.durationMinutes)
        assertTrue(repo.soundscapeState.value.isPlaying)

        repo.pauseFocusSession()
        assertFalse(repo.soundscapeState.value.isPlaying)

        repo.resumeFocusSession()
        assertTrue(repo.soundscapeState.value.isPlaying)

        // Toggling directly during active session (e.g. from Lockdown Mode pill) updates shared state cleanly
        repo.toggleSoundscapePlayback()
        assertFalse(repo.soundscapeState.value.isPlaying)
        repo.toggleSoundscapePlayback()
        assertTrue(repo.soundscapeState.value.isPlaying)

        repo.stopFocusSession()
        assertFalse(repo.soundscapeState.value.isPlaying)

        OpalRepository.resetForTests()
    }

    @Test
    fun testBreakStatePersistenceAcrossReloadAndRelockNow() {
        OpalRepository.resetForTests()
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("apex_break_state_prefs", android.content.Context.MODE_PRIVATE)
            .edit().clear().commit()

        val repo = OpalRepository.getInstance(context)
        val pkg = "com.example.persistedbreakapp"
        assertTrue(
            repo.grantTemporaryUnlockDuration(
                packageName = pkg,
                durationMillis = 180_000L,
                reason = "Work / Study",
                loggedMinutes = 3,
                fromInAppSimulation = false
            )
        )
        assertTrue(repo.snoozedApps.value.containsKey(pkg))
        assertEquals(180_000L, repo.snoozedDurations.value[pkg])
        assertEquals(1, repo.appDailyUnlockCounts.value[pkg])

        // Simulate process restart: active snooze, duration, and daily count reload intact
        OpalRepository.resetForTests()
        val reloaded = OpalRepository.getInstance(context)
        assertTrue(reloaded.isAppSnoozed(pkg))
        assertEquals(180_000L, reloaded.snoozedDurations.value[pkg])
        assertEquals(1, reloaded.appDailyUnlockCounts.value[pkg])

        // 1-tap Re-Lock cancels active break and arms persisted post-break cooldown
        reloaded.relockAppNow(pkg)
        assertFalse(reloaded.isAppSnoozed(pkg))
        assertFalse(reloaded.snoozedDurations.value.containsKey(pkg))
        assertTrue(reloaded.getCooldownRemainingMillis(pkg) > 60_000L)

        OpalRepository.resetForTests()
        val afterRelockReload = OpalRepository.getInstance(context)
        assertFalse(afterRelockReload.isAppSnoozed(pkg))
        assertTrue(afterRelockReload.getCooldownRemainingMillis(pkg) > 60_000L)

        context.getSharedPreferences("apex_break_state_prefs", android.content.Context.MODE_PRIVATE)
            .edit().clear().commit()
        OpalRepository.resetForTests()
    }

    @Test
    fun testBreakExpiryReblocksEvenThroughTransientOverlayEvents() {
        OpalRepository.resetForTests()
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("apex_break_state_prefs", android.content.Context.MODE_PRIVATE)
            .edit().clear().commit()

        val repo = OpalRepository.getInstance(context)
        val blockedApp = AppItem(
            packageName = "com.example.overlaybreakapp",
            appName = "Overlay Break App",
            category = AppCategory.SOCIAL,
            usageMinutesToday = 15,
            dailyLimitMinutes = 30,
            isBlocked = true,
            isDistracting = true
        )

        val initialDecision = repo.evaluateExternalAppLaunch(blockedApp)
        assertTrue(initialDecision.shouldBlock)
        assertEquals(blockedApp.packageName, repo.currentForegroundPackage.value)

        assertTrue(
            repo.grantTemporaryUnlockDuration(
                packageName = blockedApp.packageName,
                durationMillis = 80L,
                reason = "Urgent Reply",
                loggedMinutes = 1,
                fromInAppSimulation = false
            )
        )

        // Simulate SystemUI / PermissionController / Android system overlay window events while inside app
        repo.onForegroundAppChanged("com.android.systemui")
        repo.onForegroundAppChanged("com.google.android.permissioncontroller")
        repo.onForegroundAppChanged("android")
        assertEquals(blockedApp.packageName, repo.currentForegroundPackage.value)

        Thread.sleep(130L)
        org.robolectric.shadows.ShadowLooper.shadowMainLooper().idleFor(
            java.time.Duration.ofMillis(250L)
        )

        assertFalse(repo.isAppSnoozed(blockedApp.packageName))
        assertTrue(repo.isTimeLimitReblock.value)
        assertTrue(repo.activeBlockDecision.value?.shouldBlock == true)
        assertTrue(repo.activeBlockDecision.value?.reason?.contains("Unlock time expired") == true)
        assertEquals(blockedApp.packageName, repo.simulatedForegroundApp.value?.packageName)

        repo.dismissSimulation()
        context.getSharedPreferences("apex_break_state_prefs", android.content.Context.MODE_PRIVATE)
            .edit().clear().commit()
        OpalRepository.resetForTests()
    }

    @Test
    fun testHomeQuickStartPresetsAndAppActionUpdates() {
        OpalRepository.resetForTests()
        val context = RuntimeEnvironment.getApplication()
        val repo = OpalRepository.getInstance(context)

        // 1. Verify 25m Pomodoro quick-duration launch sets mode, duration, and active running state
        repo.startFocusSession(
            durationMinutes = 25,
            mode = SessionMode.POMODORO,
            isDeepFocus = true,
            isLockdownMode = false
        )
        assertTrue(repo.focusSession.value.isRunning)
        assertEquals(25, repo.focusSession.value.durationMinutes)
        assertEquals(SessionMode.POMODORO, repo.focusSession.value.mode)
        assertFalse(repo.focusSession.value.isLockdownMode)
        repo.stopFocusSession()

        // 2. Verify 45m Lockdown quick-duration launch engages Lockdown mode
        repo.startFocusSession(
            durationMinutes = 45,
            mode = SessionMode.DEEP_WORK,
            isDeepFocus = true,
            isLockdownMode = true
        )
        assertTrue(repo.focusSession.value.isRunning)
        assertEquals(45, repo.focusSession.value.durationMinutes)
        assertTrue(repo.focusSession.value.isLockdownMode)
        repo.stopFocusSession()

        // 3. Verify Home quick-action Shield toggle & Daily Limit persistence
        val firstApp = repo.apps.value.firstOrNull()
        if (firstApp != null) {
            val wasBlocked = firstApp.isBlocked
            repo.toggleAppBlocked(firstApp.packageName)
            assertEquals(!wasBlocked, repo.apps.value.first { it.packageName == firstApp.packageName }.isBlocked)

            repo.setAppDailyLimit(firstApp.packageName, 35)
            assertEquals(35, repo.apps.value.first { it.packageName == firstApp.packageName }.dailyLimitMinutes)

            // Restore initial blocked state
            repo.toggleAppBlocked(firstApp.packageName)
        }

        OpalRepository.resetForTests()
    }

    @Test
    fun testFiveLevelGemGrowthAndUnlockSequence() {
        // Starter Gem (Quartz Pearl) grows through Levels 1..5 from 0..149 pts
        val lvl1 = FocusProgressState(careerPoints = 0).gemEvolution()
        assertEquals(FocusTier.INITIATE, lvl1.tier)
        assertEquals("Quartz Pearl", lvl1.tier.gemName)
        assertEquals(1, lvl1.growthLevel)
        assertEquals(FocusTier.PRACTITIONER, lvl1.nextGemTier)
        assertFalse(lvl1.isAllUnlocked)

        val lvl3 = FocusProgressState(careerPoints = 65).gemEvolution()
        assertEquals(FocusTier.INITIATE, lvl3.tier)
        assertEquals(3, lvl3.growthLevel)

        val lvl5 = FocusProgressState(careerPoints = 145).gemEvolution()
        assertEquals(FocusTier.INITIATE, lvl5.tier)
        assertEquals(5, lvl5.growthLevel)
        assertEquals(5, lvl5.pointsToNextGem)

        // Transitions cleanly to Level 1 of the next Gem (Aqua Chalcedony) at 150 pts
        val secondGem = FocusProgressState(careerPoints = 150).gemEvolution()
        assertEquals(FocusTier.PRACTITIONER, secondGem.tier)
        assertEquals("Aqua Chalcedony", secondGem.tier.gemName)
        assertEquals(1, secondGem.growthLevel)

        // Third Gem (Deep Sapphire) & Fourth Gem (Amethyst Prism)
        val thirdGem = FocusProgressState(careerPoints = 430).gemEvolution()
        assertEquals(FocusTier.ARCHITECT, thirdGem.tier)
        assertEquals(2, thirdGem.growthLevel)

        val fourthGem = FocusProgressState(careerPoints = 1050).gemEvolution()
        assertEquals(FocusTier.MASTER, fourthGem.tier)
        assertEquals(3, fourthGem.growthLevel)

        // Final Gem (Iridescent Opal) at 1500+ grows through Lv 1..5 until mastered at 2250+
        val apexLvl1 = FocusProgressState(careerPoints = 1500).gemEvolution()
        assertEquals(FocusTier.APEX, apexLvl1.tier)
        assertEquals("Iridescent Opal", apexLvl1.tier.gemName)
        assertEquals(1, apexLvl1.growthLevel)
        assertTrue(apexLvl1.isAllUnlocked)
        assertFalse(apexLvl1.isMaxedOut)

        val apexMax = FocusProgressState(careerPoints = 2300).gemEvolution()
        assertEquals(FocusTier.APEX, apexMax.tier)
        assertEquals(5, apexMax.growthLevel)
        assertTrue(apexMax.isAllUnlocked)
        assertTrue(apexMax.isMaxedOut)
        assertEquals(0, apexMax.pointsToNextLevel)
    }
}



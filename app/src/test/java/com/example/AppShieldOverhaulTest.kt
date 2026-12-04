package com.example

import com.example.data.OpalRepository
import com.example.model.AppCategory
import com.example.model.AppItem
import com.example.model.DEFAULT_DAILY_BREAK_PASSES
import com.example.model.DailyScreenTimeStats
import com.example.model.FocusProgressState
import com.example.model.FocusSession
import com.example.model.ShieldPolicyRules
import com.example.model.ShieldPreset
import com.example.model.WeeklyScreenTimeGoal
import com.example.model.currentLocalDateKey
import com.example.wearsync.WearablePhoneSyncManager
import com.example.widget.FlowstateWidgetSnapshot
import com.example.widget.FlowstateWidgetStateStore
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
class AppShieldOverhaulTest {

    @Before
    fun setUp() {
        OpalRepository.resetForTests()
    }

    @Test
    fun testSixDailyBreakPassesEnforcedAndResetAtMidnight() {
        val app = RuntimeEnvironment.getApplication()
        val repo = OpalRepository.getInstance(app)

        assertEquals(6, DEFAULT_DAILY_BREAK_PASSES)
        assertEquals(6, repo.focusProgress.value.emergencySnoozePasses)
        assertEquals(6, repo.focusSession.value.emergencySnoozePassesRemaining)

        // Consume all 6 passes across different packages (no cooldown interference)
        for (i in 1..6) {
            val granted = repo.grantTemporaryUnlockDuration(
                packageName = "com.example.app$i",
                durationMillis = 60_000L,
                reason = "Work / Studying",
                loggedMinutes = 1,
                fromInAppSimulation = true
            )
            assertTrue("Expected pass $i of 6 to succeed", granted)
            assertEquals(6 - i, repo.focusProgress.value.emergencySnoozePasses)
        }

        // 7th attempt must be rejected cleanly at 0 / 6 passes remaining
        assertEquals(0, repo.focusProgress.value.emergencySnoozePasses)
        val seventh = repo.grantTemporaryUnlockDuration(
            packageName = "com.example.app7",
            durationMillis = 60_000L,
            reason = "Work / Studying",
            loggedMinutes = 1,
            fromInAppSimulation = true
        )
        assertFalse("7th unlock should fail when 0 / 6 passes remain", seventh)
        assertEquals(0, repo.focusProgress.value.emergencySnoozePasses)

        // Midnight rollover restores all 6 passes and clears daily unlock/cooldown counters
        val nextDayMs = ZonedDateTime.now(ZoneId.systemDefault())
            .plusDays(1)
            .withHour(0)
            .withMinute(5)
            .toInstant()
            .toEpochMilli()
        assertTrue(repo.ensureDailyRollover(nextDayMs))
        assertEquals(6, repo.focusProgress.value.emergencySnoozePasses)
        assertEquals(6, repo.focusSession.value.emergencySnoozePassesRemaining)
        assertTrue(repo.appDailyUnlockCounts.value.isEmpty())
        assertTrue(repo.appUnlockCooldowns.value.isEmpty())
    }

    @Test
    fun testRepeatUnlockBreathingScalingAndPostBreakCooldown() {
        val app = RuntimeEnvironment.getApplication()
        val repo = OpalRepository.getInstance(app)
        val pkg = "com.instagram.android"

        // 0 unlocks today -> base 15s
        assertEquals(15, repo.getRequiredBreathingSeconds(pkg))

        assertTrue(
            repo.grantTemporaryUnlockDuration(
                packageName = pkg,
                durationMillis = 120_000L,
                reason = "Reply to Message",
                loggedMinutes = 2,
                fromInAppSimulation = true
            )
        )
        // 1st unlock completed -> next attempt scales to 25s
        assertEquals(25, repo.getRequiredBreathingSeconds(pkg))
        assertTrue(repo.snoozedApps.value.containsKey(pkg))

        // Early manual re-lock triggers 2-minute post-break cooldown
        val relockAt = System.currentTimeMillis()
        repo.relockAppNow(pkg, nowMillis = relockAt)
        assertFalse(repo.snoozedApps.value.containsKey(pkg))

        val cooldownRem = repo.getCooldownRemainingMillis(pkg, nowMillis = relockAt + 1_000L)
        assertTrue("Expected positive cooldown after re-lock", cooldownRem > 100_000L)

        // Re-unlock attempt during cooldown must fail without consuming another pass
        val passesBeforeCooldownBlock = repo.focusProgress.value.emergencySnoozePasses
        val blockedDuringCooldown = repo.grantTemporaryUnlockDuration(
            packageName = pkg,
            durationMillis = 60_000L,
            reason = "Quick Check",
            loggedMinutes = 1,
            fromInAppSimulation = true
        )
        assertFalse(blockedDuringCooldown)
        assertEquals(passesBeforeCooldownBlock, repo.focusProgress.value.emergencySnoozePasses)

        // Cooldown expires after POST_BREAK_COOLDOWN_MS (120s)
        assertEquals(
            0L,
            repo.getCooldownRemainingMillis(pkg, nowMillis = relockAt + ShieldPolicyRules.POST_BREAK_COOLDOWN_MS + 100L)
        )

        // Verify repeat scaling bounds up to 45s max
        assertEquals(35, ShieldPolicyRules.requiredBreathingSecondsForApp(2))
        assertEquals(45, ShieldPolicyRules.requiredBreathingSecondsForApp(3))
        assertEquals(45, ShieldPolicyRules.requiredBreathingSecondsForApp(8))
    }

    @Test
    fun testPresetsEditableDailyLimitsAnd80PercentAlerts() {
        val app = RuntimeEnvironment.getApplication()
        val repo = OpalRepository.getInstance(app)

        val socialApp = AppItem(
            packageName = "com.example.social80",
            appName = "SocialGram",
            category = AppCategory.SOCIAL,
            usageMinutesToday = 24,
            dailyLimitMinutes = 30,
            isBlocked = true,
            isDistracting = true
        )
        val prodApp = AppItem(
            packageName = "com.example.docs",
            appName = "Docs",
            category = AppCategory.PRODUCTIVITY,
            usageMinutesToday = 10,
            dailyLimitMinutes = 60,
            isBlocked = false,
            isDistracting = false
        )

        // 24 / 30 = 0.80 -> approaching limit is true and 80% alert fires once per day
        assertTrue(socialApp.isApproachingLimit)
        assertFalse(socialApp.isLimitExceeded)
        val todayMs = System.currentTimeMillis()
        val firstAlerted = repo.evaluateAppDailyLimit80PercentAlerts(listOf(socialApp, prodApp), todayMs)
        assertEquals(listOf("com.example.social80"), firstAlerted)

        // Calling again same day deduplicates alert
        val secondAlerted = repo.evaluateAppDailyLimit80PercentAlerts(listOf(socialApp, prodApp), todayMs + 60_000L)
        assertTrue(secondAlerted.isEmpty())

        // Roll over to next day -> 80% alert can fire again
        val nextDayMs = todayMs + 2 * 24 * 60 * 60 * 1000L
        assertTrue(repo.ensureDailyRollover(nextDayMs))
        val nextDayAlerted = repo.evaluateAppDailyLimit80PercentAlerts(listOf(socialApp), nextDayMs)
        assertEquals(listOf("com.example.social80"), nextDayAlerted)

        // Test Presets & Lossless Custom Restore if apps list has items
        if (repo.apps.value.isNotEmpty()) {
            val targetPkg = repo.apps.value.first().packageName
            repo.setAppDailyLimit(targetPkg, 45)
            assertEquals(45, repo.apps.value.first { it.packageName == targetPkg }.dailyLimitMinutes)

            repo.applyShieldPreset(ShieldPreset.SCHOOL)
            assertEquals(ShieldPreset.SCHOOL, repo.activeShieldPreset.value)
            assertEquals(ShieldPreset.SCHOOL.id, repo.focusProgress.value.activeShieldPresetId)

            repo.applyShieldPreset(ShieldPreset.CUSTOM)
            assertEquals(ShieldPreset.CUSTOM, repo.activeShieldPreset.value)
            assertEquals(45, repo.apps.value.first { it.packageName == targetPkg }.dailyLimitMinutes)
        }
    }

    @Test
    fun testTemptationsResistedAndShieldSyncPayloads() {
        val app = RuntimeEnvironment.getApplication()
        val repo = OpalRepository.getInstance(app)
        val now = System.currentTimeMillis()

        val dummyApp = AppItem(
            packageName = "com.example.video",
            appName = "TubeStream",
            category = AppCategory.ENTERTAINMENT,
            usageMinutesToday = 12,
            dailyLimitMinutes = 30,
            isBlocked = true,
            isDistracting = true
        )
        repo.simulateLaunchApp(dummyApp)
        assertEquals(1, repo.focusProgress.value.shieldsTriggeredToday)

        repo.recordTemptationResisted(appName = dummyApp.appName, nowMillis = now)
        assertEquals(1, repo.focusProgress.value.temptationsResistedToday)
        assertEquals(1, repo.focusProgress.value.lifetimeTemptationsResisted)
        assertEquals(ShieldPolicyRules.TEMPTATION_RESIST_BONUS_POINTS, repo.focusProgress.value.careerPoints)

        // Verify Widget Snapshot carries Shield telemetry and rolls over daily counters cleanly
        val widgetSnap = FlowstateWidgetStateStore.buildSnapshot(
            session = FocusSession(),
            progress = repo.focusProgress.value,
            stats = DailyScreenTimeStats(),
            focusHistory = emptyList(),
            apps = listOf(dummyApp),
            snoozedApps = mapOf("com.example.other" to now + 120_000L),
            nowMillis = now
        )
        assertEquals(1, widgetSnap.shieldedAppsCount)
        assertEquals(1, widgetSnap.temptationsResistedToday)
        assertEquals(1, widgetSnap.activeBreakCount)

        val reparsedWidget = FlowstateWidgetSnapshot.fromJson(widgetSnap.toJson(), nowMillis = now)
        assertNotNull(reparsedWidget)
        assertEquals(1, reparsedWidget!!.shieldedAppsCount)
        assertEquals(1, reparsedWidget.temptationsResistedToday)
        assertEquals(1, reparsedWidget.activeBreakCount)

        val nextDayWidget = FlowstateWidgetSnapshot.fromJson(
            widgetSnap.toJson(),
            nowMillis = now + 2 * 24 * 60 * 60 * 1000L
        )
        assertNotNull(nextDayWidget)
        assertEquals(1, nextDayWidget!!.shieldedAppsCount)
        assertEquals(0, nextDayWidget.temptationsResistedToday)
        assertEquals(0, nextDayWidget.activeBreakCount)

        // Verify Watch Sync JSON includes Shield status fields
        val syncJson = WearablePhoneSyncManager.buildSnapshotJson(
            session = FocusSession(),
            progress = FocusProgressState(
                careerPoints = 15,
                temptationsResistedToday = 3,
                dailyResetDateKey = currentLocalDateKey(now)
            ),
            stats = DailyScreenTimeStats(),
            focusHistory = emptyList(),
            weeklyGoal = WeeklyScreenTimeGoal(),
            dailyScreenTimeHistory = emptyList(),
            distractingUsageHistory = emptyList(),
            apps = listOf(dummyApp),
            snoozedApps = mapOf("com.example.other" to now + 180_000L),
            nowMillis = now
        )
        val obj = JSONObject(syncJson)
        assertEquals(1, obj.getInt("shieldedAppsCount"))
        assertEquals(3, obj.getInt("temptationsResistedToday"))
        assertEquals(1, obj.getInt("activeBreakCount"))
    }
}

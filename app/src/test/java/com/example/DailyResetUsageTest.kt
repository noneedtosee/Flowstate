package com.example

import android.app.usage.UsageEvents
import com.example.data.OpalRepository
import com.example.engine.AppBlockerEngine
import com.example.model.AppCategory
import com.example.model.AppItem
import com.example.model.DEFAULT_DAILY_BREAK_PASSES
import com.example.service.UsageEventRecord
import com.example.service.UsageStatBucketRecord
import com.example.service.UsageStatsHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
class DailyResetUsageTest {

    @Before
    fun setUp() {
        OpalRepository.resetForTests()
    }

    @Test
    fun `midnight rollover zeros usage, unlocks limit-exceeded apps, and preserves manual shields`() {
        val context = RuntimeEnvironment.getApplication()
        val repo = OpalRepository.getInstance(context)

        val zone = ZoneId.systemDefault()
        val dayOneNight = ZonedDateTime.now(zone)
            .withHour(23)
            .withMinute(50)
            .withSecond(0)
            .withNano(0)
        val dayOneMillis = dayOneNight.toInstant().toEpochMilli()
        val nextDayMidnightPlusOneSec = dayOneNight
            .plusDays(1)
            .withHour(0)
            .withMinute(0)
            .withSecond(1)
            .withNano(0)
            .toInstant()
            .toEpochMilli()

        val limitedOnlyApp = AppItem(
            packageName = "com.example.limitedyesterday",
            appName = "ReelScroll",
            category = AppCategory.SOCIAL,
            usageMinutesToday = 30,
            dailyLimitMinutes = 30,
            isBlocked = false,
            isDistracting = true
        )
        val manualShieldApp = AppItem(
            packageName = "com.example.manualshield",
            appName = "TubeBox",
            category = AppCategory.ENTERTAINMENT,
            usageMinutesToday = 15,
            dailyLimitMinutes = 30,
            isBlocked = true,
            isDistracting = true
        )

        repo.seedAppsForTests(listOf(limitedOnlyApp, manualShieldApp), nowMillis = dayOneMillis)
        repo.grantTemporaryUnlockDuration(
            packageName = manualShieldApp.packageName,
            durationMillis = 60_000L,
            reason = "Quick Check",
            loggedMinutes = 1,
            fromInAppSimulation = true
        )
        repo.relockAppNow(manualShieldApp.packageName, nowMillis = dayOneMillis)

        // Confirm day 1 blocks the limit-exceeded app and reflects 45m total stats
        assertEquals(45, repo.stats.value.totalScreenTimeMinutes)
        val dayOneDecision = repo.evaluateExternalAppLaunch(limitedOnlyApp, nowMillis = dayOneMillis)
        assertTrue("Expected yesterday's limit-exceeded app to block on day 1", dayOneDecision.shouldBlock)
        assertNotNull(repo.activeBlockDecision.value)

        // Simulate launching with stale cached AppItem right after 12:00 AM local midnight
        val dayTwoDecision = repo.evaluateExternalAppLaunch(limitedOnlyApp, nowMillis = nextDayMidnightPlusOneSec)
        assertFalse(
            "Expected app blocked only by yesterday's limit to unlock automatically after 12:00 AM",
            dayTwoDecision.shouldBlock
        )

        // Verify all usage counters zeroed, stale time-limit block cleared, stats reset, passes restored
        val refreshedLimited = repo.getAppByPackage(limitedOnlyApp.packageName, nextDayMidnightPlusOneSec)!!
        val refreshedManual = repo.getAppByPackage(manualShieldApp.packageName, nextDayMidnightPlusOneSec)!!
        assertEquals(0, refreshedLimited.usageMinutesToday)
        assertFalse(refreshedLimited.isLimitExceeded)
        assertFalse(refreshedLimited.isBlocked)

        assertEquals(0, refreshedManual.usageMinutesToday)
        assertFalse(refreshedManual.isLimitExceeded)
        assertTrue("Manual shield must remain enabled after daily reset", refreshedManual.isBlocked)

        assertEquals(0, repo.stats.value.totalScreenTimeMinutes)
        assertEquals(DEFAULT_DAILY_BREAK_PASSES, repo.focusProgress.value.emergencySnoozePasses)
        assertTrue(repo.appDailyUnlockCounts.value.isEmpty())
        assertTrue(repo.appUnlockCooldowns.value.isEmpty())
        assertNull(repo.activeBlockDecision.value)
        assertFalse(repo.isTimeLimitReblock.value)

        // Launching manually shielded app after midnight still blocks
        val manualDayTwoDecision = repo.evaluateExternalAppLaunch(
            refreshedManual,
            nowMillis = nextDayMidnightPlusOneSec + 5_000L
        )
        assertTrue("Manually shielded app should still block after daily reset", manualDayTwoDecision.shouldBlock)
    }

    @Test
    fun `midnight rollover preserves manual shield overlay if manual shield was active at midnight`() {
        val context = RuntimeEnvironment.getApplication()
        val repo = OpalRepository.getInstance(context)

        val zone = ZoneId.systemDefault()
        val dayOneMillis = ZonedDateTime.now(zone)
            .withHour(23)
            .withMinute(55)
            .toInstant()
            .toEpochMilli()
        val dayTwoMillis = ZonedDateTime.now(zone)
            .plusDays(1)
            .withHour(0)
            .withMinute(0)
            .withSecond(2)
            .toInstant()
            .toEpochMilli()

        val manualShieldApp = AppItem(
            packageName = "com.example.manualactive",
            appName = "ClipTok",
            category = AppCategory.SOCIAL,
            usageMinutesToday = 20,
            dailyLimitMinutes = 30,
            isBlocked = true,
            isDistracting = true
        )
        repo.seedAppsForTests(listOf(manualShieldApp), nowMillis = dayOneMillis)
        assertTrue(repo.evaluateExternalAppLaunch(manualShieldApp, nowMillis = dayOneMillis).shouldBlock)

        assertTrue(repo.ensureDailyRollover(dayTwoMillis))
        assertEquals(0, repo.simulatedForegroundApp.value?.usageMinutesToday)
        assertTrue(repo.activeBlockDecision.value?.shouldBlock == true)
        assertTrue(repo.getAppByPackage(manualShieldApp.packageName, dayTwoMillis)?.isBlocked == true)
    }

    @Test
    fun `usage events aggregation excludes pre-midnight activity and handles open and screen-off sessions`() {
        val zone = ZoneId.systemDefault()
        val timeZone = TimeZone.getTimeZone(zone)
        val midnightMs = ZonedDateTime.now(zone)
            .withHour(0)
            .withMinute(0)
            .withSecond(0)
            .withNano(0)
            .toInstant()
            .toEpochMilli()
        val nowMs = midnightMs + 25 * 60_000L // 00:25 AM local time

        val (dayStart, dayEnd) = UsageStatsHelper.localDayBounds(nowMs, timeZone)
        assertEquals(midnightMs, dayStart)
        assertEquals(nowMs, dayEnd)

        val pkgSocial = "com.example.social"
        val pkgVideo = "com.example.video"
        val events = listOf(
            // Pre-midnight activity (yesterday 23:30..23:59) -> must be completely excluded
            UsageEventRecord(pkgSocial, UsageEvents.Event.ACTIVITY_RESUMED, midnightMs - 30 * 60_000L),
            UsageEventRecord(pkgSocial, UsageEvents.Event.ACTIVITY_PAUSED, midnightMs - 60_000L),
            // Today multi-activity session in pkgSocial from 00:05 to 00:15 = 10 minutes
            UsageEventRecord(pkgSocial, UsageEvents.Event.ACTIVITY_RESUMED, midnightMs + 5 * 60_000L),
            UsageEventRecord(pkgSocial, UsageEvents.Event.ACTIVITY_RESUMED, midnightMs + 8 * 60_000L),
            UsageEventRecord(pkgSocial, UsageEvents.Event.ACTIVITY_PAUSED, midnightMs + 8 * 60_000L + 50L),
            UsageEventRecord(pkgSocial, UsageEvents.Event.ACTIVITY_PAUSED, midnightMs + 15 * 60_000L),
            // Open session interrupted by screen-off at 00:20 -> 2 minutes only, then live session 00:22..00:25 -> 3 minutes
            UsageEventRecord(pkgVideo, UsageEvents.Event.ACTIVITY_RESUMED, midnightMs + 18 * 60_000L),
            UsageEventRecord(pkgVideo, 16 /* SCREEN_NON_INTERACTIVE */, midnightMs + 20 * 60_000L),
            UsageEventRecord(pkgVideo, UsageEvents.Event.ACTIVITY_RESUMED, midnightMs + 22 * 60_000L)
        )

        val aggregated = UsageStatsHelper.aggregateWindowUsageFromEvents(
            events = events,
            windowStart = dayStart,
            windowEnd = dayEnd
        )
        assertTrue(aggregated.hasAnyEvents)
        assertEquals(10 * 60_000L, aggregated.durationMsByPackage[pkgSocial])
        assertEquals(2, aggregated.openCountByPackage[pkgSocial])
        assertEquals(5 * 60_000L, aggregated.durationMsByPackage[pkgVideo])
        assertEquals(2, aggregated.openCountByPackage[pkgVideo])
    }

    @Test
    fun `daily bucket fallback ignores yesterday leaked buckets and clamps today buckets`() {
        val zone = ZoneId.systemDefault()
        val midnightMs = ZonedDateTime.now(zone)
            .withHour(0)
            .withMinute(0)
            .withSecond(0)
            .withNano(0)
            .toInstant()
            .toEpochMilli()
        val nowMs = midnightMs + 10 * 60_000L // 10 minutes elapsed since midnight

        val buckets = listOf(
            // Yesterday's leaked bucket whose lastTimeStamp crossed midnight or touched dayStart
            UsageStatBucketRecord(
                packageName = "com.example.yesterdayleak",
                firstTimeStamp = midnightMs - 14 * 60 * 60_000L,
                lastTimeStamp = midnightMs + 5_000L,
                lastTimeUsed = midnightMs - 2 * 60_000L,
                totalTimeInForeground = 45 * 60_000L
            ),
            // Yesterday's bucket where firstTimeStamp started hours earlier yesterday even if lastTimeUsed == midnight
            UsageStatBucketRecord(
                packageName = "com.example.yesterdaybucket",
                firstTimeStamp = midnightMs - 6 * 60 * 60_000L,
                lastTimeStamp = midnightMs + 1_000L,
                lastTimeUsed = midnightMs + 1_000L,
                totalTimeInForeground = 90 * 60_000L
            ),
            // Genuine today bucket exceeding elapsed window -> clamped cleanly to 10 minutes
            UsageStatBucketRecord(
                packageName = "com.example.todayvalid",
                firstTimeStamp = midnightMs,
                lastTimeStamp = nowMs,
                lastTimeUsed = nowMs,
                totalTimeInForeground = 25 * 60_000L
            )
        )

        val filtered = UsageStatsHelper.filterDailyStatsFallback(
            stats = buckets,
            windowStart = midnightMs,
            windowEnd = nowMs
        )

        assertFalse(filtered.containsKey("com.example.yesterdayleak"))
        assertFalse(filtered.containsKey("com.example.yesterdaybucket"))
        assertEquals(10 * 60_000L, filtered["com.example.todayvalid"])
    }
}

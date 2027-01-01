package com.example

import com.example.data.OpalRepository
import com.example.model.DAY_PASS_SHORTS_RESUME_GRACE_MS
import com.example.model.DEFAULT_DAILY_SCROLL_PASSES
import com.example.model.MATH_STUDY_SOLVE_BONUS_POINTS
import com.example.model.SCROLL_PASS_MAX_MINUTES
import com.example.model.SCROLL_PASS_MIN_MINUTES
import com.example.model.ShortsResumeAction
import com.example.model.YOUTUBE_PACKAGE_NAME
import com.example.model.evaluateShortsResumeAction
import com.example.model.isYouTubeShortsPlayerSignals
import com.example.model.requiredBreakMathQuestions
import com.example.ui.OpalViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class YouTubeShortsShieldTest {

    @Test
    fun shortsDetector_matchesPlayerIdsAndIgnoresHomeShelf() {
        assertTrue(
            isYouTubeShortsPlayerSignals(
                listOf("com.google.android.youtube:id/reel_player_page_container")
            )
        )
        assertTrue(
            isYouTubeShortsPlayerSignals(
                listOf("com.google.android.youtube:id/reel_recycler")
            )
        )
        assertTrue(
            isYouTubeShortsPlayerSignals(
                viewIdResourceNames = listOf("com.google.android.youtube:id/reel_progress_bar"),
                isShortsTabSelected = true
            )
        )
        // Home feed shelf or unrelated view must NOT falsely trigger
        assertFalse(
            isYouTubeShortsPlayerSignals(
                viewIdResourceNames = listOf(
                    "com.google.android.youtube:id/results",
                    "com.google.android.youtube:id/shelf_header"
                ),
                isShortsTabSelected = false
            )
        )
        assertFalse(
            isYouTubeShortsPlayerSignals(
                viewIdResourceNames = listOf("com.google.android.youtube:id/reel_progress_bar"),
                isShortsTabSelected = false
            )
        )
    }

    @Test
    fun dayPassResumeAction_autoBacksUpToTwoTimesWithinGraceWindow() {
        val unlockAt = 10_000L
        assertEquals(
            ShortsResumeAction.AUTO_BACK,
            evaluateShortsResumeAction(unlockAt + 400L, unlockAt, autoBackAttempts = 0)
        )
        assertEquals(
            ShortsResumeAction.AUTO_BACK,
            evaluateShortsResumeAction(unlockAt + 1_200L, unlockAt, autoBackAttempts = 1)
        )
        // Exceeding max 2 auto-backs falls back cleanly to Scroll Gate
        assertEquals(
            ShortsResumeAction.SHOW_SCROLL_GATE,
            evaluateShortsResumeAction(unlockAt + 1_500L, unlockAt, autoBackAttempts = 2)
        )
        // Outside grace window shows Scroll Gate directly
        assertEquals(
            ShortsResumeAction.SHOW_SCROLL_GATE,
            evaluateShortsResumeAction(
                unlockAt + DAY_PASS_SHORTS_RESUME_GRACE_MS + 1L,
                unlockAt,
                autoBackAttempts = 0
            )
        )
    }

    @Test
    fun scrollPass_mathScalingCoversOneToTwentyMinutes() {
        assertEquals(1, requiredBreakMathQuestions(SCROLL_PASS_MIN_MINUTES))
        assertEquals(1, requiredBreakMathQuestions(3))
        assertEquals(1, requiredBreakMathQuestions(5))
        assertEquals(2, requiredBreakMathQuestions(6))
        assertEquals(2, requiredBreakMathQuestions(15))
        assertEquals(3, requiredBreakMathQuestions(16))
        assertEquals(3, requiredBreakMathQuestions(SCROLL_PASS_MAX_MINUTES))
    }

    @Test
    fun repository_defaultsOn_separateFromDayPasses_clampsDurationAndCapsAtSix() {
        val app = RuntimeEnvironment.getApplication()
        val repo = OpalRepository.getInstance(app)
        repo.setYouTubeShortsShieldEnabled(true)

        val dayPassesBefore = repo.focusProgress.value.emergencySnoozePasses
        val now = 1_760_000_000_000L
        repo.ensureDailyRollover(now)

        // Starts ON with 6 daily Scroll Passes
        assertTrue(repo.youtubeShortsState.value.isEnabled)
        assertEquals(DEFAULT_DAILY_SCROLL_PASSES, repo.youtubeShortsState.value.scrollPassesRemaining)

        // Granting Scroll Pass clamps >20 down to 20 min and does NOT consume a Day Pass
        assertTrue(repo.grantScrollPass(minutes = 45, reason = "Quick break", nowMillis = now))
        assertEquals(dayPassesBefore, repo.focusProgress.value.emergencySnoozePasses)
        assertEquals(DEFAULT_DAILY_SCROLL_PASSES - 1, repo.youtubeShortsState.value.scrollPassesRemaining)
        assertEquals(20L * 60_000L, repo.youtubeShortsState.value.unlockDurationMillis)
        assertFalse(repo.shouldBlockYouTubeShortsNow(now + 60_000L))
        assertNull(repo.onYouTubeShortsDetected(now + 60_000L))

        // Mid-scroll / later expiry re-shields Shorts immediately
        assertTrue(repo.checkExpiredScrollPass(now + 20L * 60_000L + 1L))
        assertTrue(repo.shouldBlockYouTubeShortsNow(now + 20L * 60_000L + 2L))

        // Burn remaining 5 passes; 7th attempt must fail
        repeat(DEFAULT_DAILY_SCROLL_PASSES - 1) {
            assertTrue(repo.grantScrollPass(minutes = 3, reason = "Quick break", nowMillis = now))
        }
        assertEquals(0, repo.youtubeShortsState.value.scrollPassesRemaining)
        assertFalse(repo.grantScrollPass(minutes = 3, reason = "Quick break", nowMillis = now))

        // Midnight rollover restores Scroll Passes back to 6
        val nextDay = now + 24L * 60L * 60L * 1000L
        assertTrue(repo.ensureDailyRollover(nextDay))
        assertEquals(DEFAULT_DAILY_SCROLL_PASSES, repo.youtubeShortsState.value.scrollPassesRemaining)
    }

    @Test
    fun youtubeManualOverride_pausesScrollGateUntilReblocked() {
        val app = RuntimeEnvironment.getApplication()
        val repo = OpalRepository.getInstance(app)
        repo.setYouTubeShortsShieldEnabled(true)
        val now = 1_760_100_000_000L
        repo.ensureDailyRollover(now)

        // Ensure YouTube is tracked and blocked before override
        val ytItem = com.example.model.AppItem(
            packageName = YOUTUBE_PACKAGE_NAME,
            appName = "YouTube",
            category = com.example.model.AppCategory.ENTERTAINMENT,
            usageMinutesToday = 10,
            isBlocked = true
        )
        repo.setAppDailyLimit(YOUTUBE_PACKAGE_NAME, 15)
        repo.evaluateExternalAppLaunch(ytItem)

        assertTrue(repo.shouldBlockYouTubeShortsNow(now))

        // Manual Emergency Override on YouTube pauses the Scroll Gate too
        val overridden = repo.disableShieldViaEmergencyOverride(
            packageName = YOUTUBE_PACKAGE_NAME,
            reason = "Urgent family video link",
            nowMillis = now
        )
        assertTrue(overridden)
        assertTrue(repo.isYouTubeShortsPausedByOverride())
        assertFalse(repo.shouldBlockYouTubeShortsNow(now))
        assertNull(repo.onYouTubeShortsDetected(now))

        // Re-blocking YouTube automatically resumes the Scroll Gate
        repo.setAppDailyLimit(YOUTUBE_PACKAGE_NAME, 20)
        assertFalse(repo.isYouTubeShortsPausedByOverride())
        assertTrue(repo.shouldBlockYouTubeShortsNow(now))
    }

    @Test
    fun viewModel_disablingShortsShield_requiresStudyShieldMathWithoutOverrideOrScrollPass() {
        val app = RuntimeEnvironment.getApplication()
        val repo = OpalRepository.getInstance(app)
        repo.completeOnboarding()
        repo.setYouTubeShortsShieldEnabled(true)
        val viewModel = OpalViewModel(app)

        val passesBefore = repo.youtubeShortsState.value.scrollPassesRemaining
        viewModel.requestToggleYouTubeShortsShield(false)

        val challenge = viewModel.shieldStudyChallenge.value
        assertNotNull(challenge)
        assertTrue(challenge!!.isYouTubeShortsTarget)
        assertEquals(0, challenge.emergencyOverridesRemainingToday)
        assertEquals(0, challenge.dailyBreakPassesRemaining)
        assertTrue(repo.youtubeShortsState.value.isEnabled)
        assertEquals(passesBefore, repo.youtubeShortsState.value.scrollPassesRemaining)

        // Emergency Override and Day Pass shortcuts are rejected for Shorts Shield
        assertFalse(viewModel.confirmEmergencyShieldOverride("Testing blocked override"))
        assertFalse(viewModel.useDailyBreakPassInsteadOfShieldOff(5))
        assertTrue(repo.youtubeShortsState.value.isEnabled)

        // Dismissing/canceling keeps YouTube Shorts Shield ON
        viewModel.dismissShieldStudyChallenge()
        assertNull(viewModel.shieldStudyChallenge.value)
        assertTrue(repo.youtubeShortsState.value.isEnabled)

        // Turning Shorts Shield ON when off is instant without any challenge
        repo.setYouTubeShortsShieldEnabled(false)
        viewModel.requestToggleYouTubeShortsShield(true)
        assertNull(viewModel.shieldStudyChallenge.value)
        assertTrue(repo.youtubeShortsState.value.isEnabled)
    }

    @Test
    fun viewModel_firstTimeSetup_allowsFreeToggleWithoutMathPopup() {
        val app = RuntimeEnvironment.getApplication()
        OpalRepository.resetForTests()
        // Simulate fresh install state inside SharedPreferences
        app.getSharedPreferences("apex_onboarding_prefs", android.content.Context.MODE_PRIVATE)
            .edit().clear().commit()
        app.getSharedPreferences("apex_app_shield_prefs", android.content.Context.MODE_PRIVATE)
            .edit().clear().commit()
        app.getSharedPreferences("apex_focus_progress_prefs", android.content.Context.MODE_PRIVATE)
            .edit().clear().commit()

        try {
            val repo = OpalRepository.getInstance(app)
            assertFalse(repo.onboardingState.value.hasCompletedOnboarding)
            assertTrue(repo.isOnboardingDialogOpen.value)
            assertTrue(repo.youtubeShortsState.value.isEnabled)

            // Fresh apps must start unblocked until explicitly chosen
            assertTrue(repo.apps.value.none { it.isBlocked })

            val viewModel = OpalViewModel(app)

            // Toggling Shorts Scroll Gate OFF during first-time setup never opens math check
            viewModel.requestToggleYouTubeShortsShield(false)
            assertNull(viewModel.shieldStudyChallenge.value)
            assertFalse(repo.youtubeShortsState.value.isEnabled)

            // Turning Shorts Scroll Gate back ON works instantly too
            viewModel.requestToggleYouTubeShortsShield(true)
            assertNull(viewModel.shieldStudyChallenge.value)
            assertTrue(repo.youtubeShortsState.value.isEnabled)

            // Toggling an app shield ON and back OFF during first-time setup never opens math check
            val anyApp = repo.apps.value.firstOrNull()
            if (anyApp != null) {
                viewModel.requestToggleAppBlocked(anyApp.packageName)
                assertTrue(repo.apps.value.first { it.packageName == anyApp.packageName }.isBlocked)
                viewModel.requestToggleAppBlocked(anyApp.packageName)
                assertNull(viewModel.shieldStudyChallenge.value)
                assertFalse(repo.apps.value.first { it.packageName == anyApp.packageName }.isBlocked)
            }

            // Once first-time setup completes, math check immediately protects turning Shorts OFF
            viewModel.completeOnboarding(1680)
            viewModel.requestToggleYouTubeShortsShield(false)
            assertNotNull(viewModel.shieldStudyChallenge.value)
            assertTrue(viewModel.shieldStudyChallenge.value!!.isYouTubeShortsTarget)
        } finally {
            OpalRepository.resetForTests()
        }
    }

    @Test
    fun repository_disableYouTubeShortsShieldViaMathStudy_turnsOffAndAwardsBonusPoints() {
        val app = RuntimeEnvironment.getApplication()
        val repo = OpalRepository.getInstance(app)
        repo.setYouTubeShortsShieldEnabled(true)
        val now = 1_760_200_000_000L
        repo.ensureDailyRollover(now)

        val passesBefore = repo.youtubeShortsState.value.scrollPassesRemaining
        val pointsBefore = repo.focusProgress.value.careerPoints
        val solvedBefore = repo.focusProgress.value.mathChallengesSolvedTotal

        assertTrue(repo.disableYouTubeShortsShieldViaMathStudy(questionId = "Q-TEST-1", nowMillis = now))
        assertFalse(repo.youtubeShortsState.value.isEnabled)
        assertEquals(passesBefore, repo.youtubeShortsState.value.scrollPassesRemaining)
        assertEquals(solvedBefore + 1, repo.focusProgress.value.mathChallengesSolvedTotal)
        assertEquals(pointsBefore + MATH_STUDY_SOLVE_BONUS_POINTS, repo.focusProgress.value.careerPoints)
    }
}

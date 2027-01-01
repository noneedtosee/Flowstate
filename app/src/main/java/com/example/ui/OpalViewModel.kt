package com.example.ui

import android.app.Application
import android.content.Intent
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.MathSolutionVerifier
import com.example.cloud.CloudRestorePayload
import com.example.compat.OreoCompat
import com.example.compat.SystemPermissionsStatus
import com.example.data.MathQuestionBankRepository
import com.example.data.OpalRepository
import com.example.engine.BlockDecision
import com.example.model.AppCategory
import com.example.model.AppItem
import com.example.model.AppScreenTimeDailyEntry
import com.example.model.AppUnlockReasonLog
import com.example.model.BreathPattern
import com.example.model.BreathPhase
import com.example.model.DEFAULT_DAILY_EMERGENCY_OVERRIDES
import com.example.model.DailyDeviceScreenTimeEntry
import com.example.model.DailyIntentionEntry
import com.example.model.DailyScreenTimeStats
import com.example.model.DistractingAppDailyUsage
import com.example.model.FocusIntensity
import com.example.model.FocusProgressState
import com.example.model.FocusSession
import com.example.model.FocusTimerHistoryEntry
import com.example.model.GuidedBreathState
import com.example.model.HistoryDateSortOrder
import com.example.model.IntentionMood
import com.example.model.MAX_MATH_PHOTOS_PER_SUBMISSION
import com.example.model.MathVerificationUiState
import com.example.model.OnboardingState
import com.example.model.Routine
import com.example.model.SessionMode
import com.example.model.ShieldPolicyRules
import com.example.model.ShieldPreset
import com.example.model.ShieldStudyChallengeState
import com.example.model.WeeklyScreenTimeGoal
import com.example.model.YOUTUBE_PACKAGE_NAME
import com.example.service.OpalBlockerService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val TAG = "OpalViewModel"

class OpalViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = OpalRepository.getInstance(application)

    val apps: StateFlow<List<AppItem>> = repository.apps
    val routines: StateFlow<List<Routine>> = repository.routines
    val focusSession: StateFlow<FocusSession> = repository.focusSession
    val stats: StateFlow<DailyScreenTimeStats> = repository.stats
    val focusProgress: StateFlow<FocusProgressState> = repository.focusProgress
    val activeBlockDecision: StateFlow<BlockDecision?> = repository.activeBlockDecision
    val simulatedForegroundApp: StateFlow<AppItem?> = repository.simulatedForegroundApp
    val permissionsStatus: StateFlow<SystemPermissionsStatus> = repository.permissionsStatus
    val snoozedApps: StateFlow<Map<String, Long>> = repository.snoozedApps
    val snoozedDurations: StateFlow<Map<String, Long>> = repository.snoozedDurations
    val appUnlockCooldowns: StateFlow<Map<String, Long>> = repository.appUnlockCooldowns
    val appDailyUnlockCounts: StateFlow<Map<String, Int>> = repository.appDailyUnlockCounts
    val activeShieldPreset: StateFlow<ShieldPreset> = repository.activeShieldPreset
    val isTimeLimitReblock: StateFlow<Boolean> = repository.isTimeLimitReblock
    val focusHistory: StateFlow<List<FocusTimerHistoryEntry>> = repository.focusHistory
    val historySortOrder: StateFlow<HistoryDateSortOrder> = repository.historySortOrder
    val distractingAppUsage: StateFlow<List<DistractingAppDailyUsage>> = repository.distractingAppUsageHistory
    val dailyScreenTimeHistory: StateFlow<List<DailyDeviceScreenTimeEntry>> = repository.dailyScreenTimeHistory
    val allAppDailyUsage: StateFlow<List<AppScreenTimeDailyEntry>> = repository.allAppDailyUsageHistory
    val weeklyScreenTimeGoal: StateFlow<WeeklyScreenTimeGoal> = repository.weeklyScreenTimeGoal
    val onboardingState: StateFlow<OnboardingState> = repository.onboardingState
    val isOnboardingDialogOpen: StateFlow<Boolean> = repository.isOnboardingDialogOpen
    val unlockReasonLogs: StateFlow<List<AppUnlockReasonLog>> = repository.unlockReasonLogs
    val isPowerSaveMode: StateFlow<Boolean> = repository.isPowerSaveMode
    val todayIntention: StateFlow<DailyIntentionEntry> = repository.todayIntention
    val dailyIntentionHistory: StateFlow<List<DailyIntentionEntry>> = repository.dailyIntentionHistory
    val isNonStudentMode: StateFlow<Boolean> = repository.isNonStudentMode
    val birthDateIso: StateFlow<String> = repository.birthDateIso
    val isBirthDateLocked: StateFlow<Boolean> = repository.isBirthDateLocked
    val pendingBirthdayCelebrationYear: StateFlow<Int> = repository.pendingBirthdayCelebrationYear
    val youtubeShortsState: StateFlow<com.example.model.YouTubeShortsState> = repository.youtubeShortsState

    private val mathBankRepository by lazy { MathQuestionBankRepository.getInstance(application) }
    private val mathSolutionVerifier by lazy { MathSolutionVerifier(application) }

    private val _shieldStudyChallenge = MutableStateFlow<ShieldStudyChallengeState?>(null)
    val shieldStudyChallenge: StateFlow<ShieldStudyChallengeState?> = _shieldStudyChallenge.asStateFlow()
    private var mathVerifyJob: Job? = null

    private val _breathState = MutableStateFlow(GuidedBreathState())
    val breathState: StateFlow<GuidedBreathState> = _breathState.asStateFlow()
    private var breathJob: Job? = null

    override fun onCleared() {
        super.onCleared()
        breathJob?.cancel()
        mathVerifyJob?.cancel()
    }

    fun refreshPermissions() {
        repository.refreshPermissions()
    }

    fun refreshInstalledApps() {
        repository.refreshUsageStatsAsync(force = true)
    }

    fun refreshUsageStats(force: Boolean = false) {
        repository.refreshUsageStatsAsync(force = force)
    }

    fun onScreenResumed() {
        repository.refreshPowerStates()
        repository.onForegroundAppChanged(getApplication<Application>().packageName)
        repository.checkExpiredBreaks()
        repository.checkAndTriggerBirthday()
    }

    fun setNonStudentMode(enabled: Boolean) {
        repository.setNonStudentMode(enabled)
    }

    fun saveBirthDate(isoDate: String): Boolean {
        return repository.saveBirthDate(isoDate)
    }

    fun dismissBirthdayCelebration() {
        repository.dismissBirthdayCelebration()
    }

    fun claimDailyCheckIn() {
        repository.claimDailyCheckIn()
    }

    fun setFocusIntensity(intensity: FocusIntensity) {
        repository.setFocusIntensity(intensity)
    }

    fun setDailyGoalPoints(points: Int) {
        repository.setDailyGoalPoints(points)
    }

    fun setDailyFocusGoalMinutes(minutes: Int) {
        repository.setDailyFocusGoalMinutes(minutes)
    }

    fun completeDailyGoal(bonusPoints: Int = 25) {
        repository.completeDailyGoal(bonusPoints)
    }

    fun addFocusPoints(points: Int = 15, title: String = "Completed Deep Focus Block") {
        repository.awardFocusPoints(points, title, "GOAL")
    }

    fun captureAsteroid(): Int {
        return repository.captureAsteroid()
    }

    fun equipCapturedAsteroid(asteroidId: String?) {
        repository.equipCapturedAsteroid(asteroidId)
    }

    fun startBlockerService() {
        try {
            val intent = Intent(getApplication(), OpalBlockerService::class.java)
            OreoCompat.startForegroundServiceCompat(getApplication(), intent)
        } catch (e: Exception) {
            Log.e(TAG, "Safe catch on startBlockerService", e)
        }
    }

    fun toggleAppBlocked(packageName: String) {
        repository.toggleAppBlocked(packageName)
    }

    private fun isInitialSetupActive(): Boolean {
        return repository.isOnboardingDialogOpen.value && !repository.onboardingState.value.hasCompletedOnboarding
    }

    fun requestToggleAppBlocked(packageName: String) {
        val targetApp = repository.apps.value.firstOrNull { it.packageName == packageName } ?: return
        if (!targetApp.isBlocked || isInitialSetupActive()) {
            // Turning protection ON (or toggling during first-time setup) is always instant
            repository.toggleAppBlocked(packageName)
            return
        }
        // Turning protection OFF without using a day pass triggers a random Class 10 Maths challenge
        repository.ensureDailyRollover()
        val question = mathBankRepository.drawNextRandomQuestion(
            excludeId = _shieldStudyChallenge.value?.currentQuestion?.id
        )
        val progress = repository.focusProgress.value
        _shieldStudyChallenge.value = ShieldStudyChallengeState(
            targetApp = targetApp,
            currentQuestion = question,
            attachedPhotoUris = emptyList(),
            verificationState = MathVerificationUiState.Idle,
            solvedTotalCount = mathBankRepository.getSolvedCount(),
            totalBankQuestions = mathBankRepository.getAllQuestions().size,
            emergencyOverridesRemainingToday = progress.remainingEmergencyOverridesToday,
            maxDailyEmergencyOverrides = DEFAULT_DAILY_EMERGENCY_OVERRIDES,
            dailyBreakPassesRemaining = progress.emergencySnoozePasses
        )
    }

    fun attachChallengePhotos(newUriStrings: List<String>) {
        val current = _shieldStudyChallenge.value ?: return
        if (current.verificationState is MathVerificationUiState.Analyzing) return
        val merged = (current.attachedPhotoUris + newUriStrings)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(MAX_MATH_PHOTOS_PER_SUBMISSION)
        _shieldStudyChallenge.value = current.copy(
            attachedPhotoUris = merged,
            verificationState = if (current.verificationState is MathVerificationUiState.Verified) {
                current.verificationState
            } else {
                MathVerificationUiState.Idle
            }
        )
    }

    fun removeChallengePhoto(uriString: String) {
        val current = _shieldStudyChallenge.value ?: return
        if (current.verificationState is MathVerificationUiState.Analyzing) return
        _shieldStudyChallenge.value = current.copy(
            attachedPhotoUris = current.attachedPhotoUris.filterNot { it == uriString },
            verificationState = MathVerificationUiState.Idle
        )
    }

    fun swapChallengeQuestion() {
        val current = _shieldStudyChallenge.value ?: return
        if (current.verificationState is MathVerificationUiState.Analyzing) return
        val nextQ = mathBankRepository.swapRandomQuestion(current.currentQuestion.id)
        _shieldStudyChallenge.value = current.copy(
            currentQuestion = nextQ,
            attachedPhotoUris = emptyList(),
            verificationState = MathVerificationUiState.Idle
        )
    }

    fun submitMathSolutionForVerification() {
        val current = _shieldStudyChallenge.value ?: return
        if (current.attachedPhotoUris.isEmpty() || current.verificationState is MathVerificationUiState.Analyzing) {
            return
        }
        mathVerifyJob?.cancel()
        _shieldStudyChallenge.value = current.copy(
            verificationState = MathVerificationUiState.Analyzing
        )
        mathVerifyJob = viewModelScope.launch {
            try {
                val result = mathSolutionVerifier.verifyHandwrittenSolution(
                    question = current.currentQuestion,
                    photoUriStrings = current.attachedPhotoUris
                )
                val latest = _shieldStudyChallenge.value ?: return@launch
                if (result.isVerified) {
                    if (latest.isYouTubeShortsTarget) {
                        repository.disableYouTubeShortsShieldViaMathStudy(
                            questionId = latest.currentQuestion.id
                        )
                    } else {
                        repository.disableShieldViaMathStudy(
                            packageName = latest.targetApp.packageName,
                            questionId = latest.currentQuestion.id
                        )
                    }
                    _shieldStudyChallenge.value = latest.copy(
                        verificationState = MathVerificationUiState.Verified(
                            stepsSummary = result.stepsSummary,
                            feedbackMessage = result.feedbackMessage
                        ),
                        solvedTotalCount = mathBankRepository.getSolvedCount()
                    )
                } else {
                    _shieldStudyChallenge.value = latest.copy(
                        verificationState = MathVerificationUiState.NeedsRevision(
                            feedbackMessage = result.feedbackMessage,
                            hint = result.hintForNextTry,
                            matchesQuestion = result.matchesAssignedQuestion
                        )
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Math verification timed out", e)
                val latest = _shieldStudyChallenge.value ?: return@launch
                _shieldStudyChallenge.value = latest.copy(
                    verificationState = MathVerificationUiState.Error(
                        "Verification timed out. Check your internet connection and try again."
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Math verification failed", e)
                val latest = _shieldStudyChallenge.value ?: return@launch
                _shieldStudyChallenge.value = latest.copy(
                    verificationState = MathVerificationUiState.Error(
                        e.localizedMessage ?: "Unable to verify your solution photo right now."
                    )
                )
            }
        }
    }

    fun confirmEmergencyShieldOverride(reason: String): Boolean {
        val current = _shieldStudyChallenge.value ?: return false
        if (current.isYouTubeShortsTarget) return false
        val succeeded = repository.disableShieldViaEmergencyOverride(
            packageName = current.targetApp.packageName,
            reason = reason
        )
        if (succeeded) {
            mathVerifyJob?.cancel()
            _shieldStudyChallenge.value = null
            return true
        }
        val progress = repository.focusProgress.value
        _shieldStudyChallenge.value = current.copy(
            emergencyOverridesRemainingToday = progress.remainingEmergencyOverridesToday
        )
        return false
    }

    fun confirmEmergencyOverrideFromBlocker(packageName: String, reason: String): Boolean {
        return repository.disableShieldViaEmergencyOverride(
            packageName = packageName,
            reason = reason
        )
    }

    fun useDailyBreakPassInsteadOfShieldOff(minutes: Int = 5): Boolean {
        val current = _shieldStudyChallenge.value ?: return false
        if (current.isYouTubeShortsTarget) return false
        val granted = repository.grantTemporaryUnlockDuration(
            packageName = current.targetApp.packageName,
            durationMillis = minutes.coerceIn(1, 60) * 60_000L,
            reason = "Day Pass (Kept Shield Active)",
            loggedMinutes = minutes.coerceIn(1, 60),
            fromInAppSimulation = false
        )
        if (granted) {
            mathVerifyJob?.cancel()
            _shieldStudyChallenge.value = null
        } else {
            val progress = repository.focusProgress.value
            _shieldStudyChallenge.value = current.copy(
                dailyBreakPassesRemaining = progress.emergencySnoozePasses
            )
        }
        return granted
    }

    fun dismissShieldStudyChallenge() {
        val current = _shieldStudyChallenge.value
        mathVerifyJob?.cancel()
        mathVerifyJob = null
        _shieldStudyChallenge.value = null
        if (current != null &&
            !current.isYouTubeShortsTarget &&
            current.verificationState !is MathVerificationUiState.Verified
        ) {
            repository.enforceAppShieldLocked(current.targetApp.packageName)
        }
    }

    fun setAppDailyLimit(packageName: String, limitMinutes: Int) {
        repository.setAppDailyLimit(packageName, limitMinutes)
    }

    fun applyShieldPreset(preset: ShieldPreset) {
        repository.applyShieldPreset(preset)
    }

    fun relockAppNow(packageName: String) {
        repository.relockAppNow(packageName)
    }

    fun recordTemptationResisted(appName: String? = null) {
        repository.recordTemptationResisted(
            appName = appName,
            bonusPoints = ShieldPolicyRules.TEMPTATION_RESIST_BONUS_POINTS
        )
    }

    fun getRequiredBreathingSeconds(packageName: String): Int {
        return repository.getRequiredBreathingSeconds(packageName)
    }

    fun addOrUpdateRoutine(routine: Routine) {
        repository.addOrUpdateRoutine(routine)
    }

    fun deleteRoutine(routineId: String) {
        repository.deleteRoutine(routineId)
    }

    fun toggleRoutine(routineId: String, isEnabled: Boolean) {
        repository.toggleRoutine(routineId, isEnabled)
    }

    fun updateRoutineBlockedApps(routineId: String, blockedPackages: Set<String>) {
        repository.updateRoutineBlockedApps(routineId, blockedPackages)
    }

    fun startFocusSession(
        durationMinutes: Int,
        mode: SessionMode,
        isDeepFocus: Boolean,
        isLockdownMode: Boolean = true,
        releaseLockdownOnCall: Boolean = true,
        releaseLockdownOnWhatsApp: Boolean = true
    ) {
        repository.startFocusSession(
            durationMinutes = durationMinutes,
            mode = mode,
            isDeepFocus = isDeepFocus,
            isLockdownMode = isLockdownMode,
            releaseLockdownOnCall = releaseLockdownOnCall,
            releaseLockdownOnWhatsApp = releaseLockdownOnWhatsApp
        )
        startBlockerService()
    }

    fun syncTimerTick() {
        repository.syncTimerTick()
    }

    fun reEnableLockdownMode() {
        repository.reEnableLockdownMode()
        startBlockerService()
    }

    fun acknowledgeLockdownCompletion() {
        repository.acknowledgeLockdownCompletion()
    }

    fun pauseFocusSession() {
        repository.pauseFocusSession()
    }

    fun resumeFocusSession() {
        repository.resumeFocusSession()
    }

    fun stopFocusSession() {
        repository.stopFocusSession()
    }

    fun simulateLaunchApp(app: AppItem) {
        repository.simulateLaunchApp(app)
    }

    fun dismissSimulation() {
        repository.dismissSimulation()
    }

    fun grantTemporaryBreak(
        packageName: String,
        minutes: Int = 5,
        reason: String = "Quick Check",
        fromInAppSimulation: Boolean = true
    ) {
        repository.grantTemporaryBreak(packageName, minutes, reason, fromInAppSimulation)
    }

    fun isAppSnoozed(packageName: String): Boolean {
        return repository.isAppSnoozed(packageName)
    }

    fun toggleHistorySortOrder() {
        repository.toggleHistorySortOrder()
    }

    fun setHistorySortOrder(order: HistoryDateSortOrder) {
        repository.setHistorySortOrder(order)
    }

    fun setWeeklyScreenTimeGoal(
        weeklyBudgetMinutes: Int,
        alertAt80Percent: Boolean,
        alertAt100Percent: Boolean
    ) {
        repository.setWeeklyScreenTimeGoal(weeklyBudgetMinutes, alertAt80Percent, alertAt100Percent)
    }

    fun completeOnboarding(initialWeeklyGoalMinutes: Int) {
        repository.completeOnboarding(initialWeeklyGoalMinutes)
    }

    fun reopenOnboarding() {
        repository.reopenOnboarding()
    }

    fun dismissOnboarding() {
        repository.dismissOnboarding()
    }

    fun applyCloudRestore(payload: CloudRestorePayload) {
        repository.applyCloudRestore(payload)
    }

    // --- Daily Intention & Reflection ---

    fun saveTodayIntention(
        intentionText: String,
        mood: IntentionMood,
        reflectionText: String
    ) {
        repository.saveTodayIntention(
            intentionText = intentionText,
            mood = mood,
            reflectionText = reflectionText
        )
    }

    // --- Guided Breath Reset ---

    fun selectBreathPattern(pattern: BreathPattern) {
        val wasRunning = _breathState.value.isRunning
        breathJob?.cancel()
        _breathState.value = GuidedBreathState(pattern = pattern)
        if (wasRunning) {
            startBreathReset()
        }
    }

    fun toggleBreathReset() {
        if (_breathState.value.isRunning) {
            stopBreathReset()
        } else {
            startBreathReset()
        }
    }

    fun startBreathReset() {
        breathJob?.cancel()
        val pattern = _breathState.value.pattern
        breathJob = viewModelScope.launch {
            var cycles = _breathState.value.completedCycles
            val stepMs = 50L
            while (isActive) {
                val phases = buildList {
                    add(BreathPhase.INHALE to pattern.inhaleSeconds)
                    if (pattern.holdInSeconds > 0) add(BreathPhase.HOLD to pattern.holdInSeconds)
                    add(BreathPhase.EXHALE to pattern.exhaleSeconds)
                    if (pattern.holdOutSeconds > 0) add(BreathPhase.REST to pattern.holdOutSeconds)
                }
                for ((phase, seconds) in phases) {
                    val totalMs = (seconds * 1000L).coerceAtLeast(1000L)
                    var elapsedMs = 0L
                    while (isActive && elapsedMs < totalMs) {
                        val progress = (elapsedMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
                        val remaining = (((totalMs - elapsedMs) + 999L) / 1000L).toInt().coerceAtLeast(1)
                        _breathState.value = _breathState.value.copy(
                            pattern = pattern,
                            isRunning = true,
                            phase = phase,
                            phaseRemainingSeconds = remaining,
                            phaseProgress = progress,
                            completedCycles = cycles
                        )
                        delay(stepMs)
                        elapsedMs += stepMs
                    }
                }
                cycles += 1
            }
        }
    }

    fun stopBreathReset() {
        breathJob?.cancel()
        breathJob = null
        val current = _breathState.value
        _breathState.value = current.copy(
            isRunning = false,
            phase = BreathPhase.READY,
            phaseRemainingSeconds = 0,
            phaseProgress = 0f
        )
    }

    fun setYouTubeShortsShieldEnabled(enabled: Boolean) {
        repository.setYouTubeShortsShieldEnabled(enabled)
    }

    fun requestToggleYouTubeShortsShield(enabled: Boolean) {
        if (enabled || isInitialSetupActive()) {
            // Turning Shorts Shield ON (or toggling during first-time setup) is always instant
            repository.setYouTubeShortsShieldEnabled(enabled)
            return
        }
        if (!repository.youtubeShortsState.value.isEnabled) return
        repository.ensureDailyRollover()
        val question = mathBankRepository.drawNextRandomQuestion(
            excludeId = _shieldStudyChallenge.value?.currentQuestion?.id
        )
        val shortsTarget = AppItem(
            packageName = YOUTUBE_PACKAGE_NAME,
            appName = "YouTube Shorts Shield",
            category = AppCategory.ENTERTAINMENT,
            isBlocked = true,
            isDistracting = true
        )
        _shieldStudyChallenge.value = ShieldStudyChallengeState(
            targetApp = shortsTarget,
            currentQuestion = question,
            attachedPhotoUris = emptyList(),
            verificationState = MathVerificationUiState.Idle,
            solvedTotalCount = mathBankRepository.getSolvedCount(),
            totalBankQuestions = mathBankRepository.getAllQuestions().size,
            emergencyOverridesRemainingToday = 0,
            maxDailyEmergencyOverrides = DEFAULT_DAILY_EMERGENCY_OVERRIDES,
            dailyBreakPassesRemaining = 0,
            isYouTubeShortsTarget = true
        )
    }
}

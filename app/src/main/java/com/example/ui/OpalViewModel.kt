package com.example.ui

import android.app.Application
import android.content.Intent
import android.util.Log
import androidx.annotation.VisibleForTesting
import androidx.lifecycle.AndroidViewModel
import com.example.cloud.CloudRestorePayload
import com.example.compat.OreoCompat
import com.example.compat.SystemPermissionsStatus
import com.example.data.OpalRepository
import com.example.engine.BlockDecision
import com.example.model.AppItem
import com.example.model.AppScreenTimeDailyEntry
import com.example.model.AppUnlockReasonLog
import com.example.model.DailyDeviceScreenTimeEntry
import com.example.model.DailyScreenTimeStats
import com.example.model.DistractingAppDailyUsage
import com.example.model.FocusIntensity
import com.example.model.FocusProgressState
import com.example.model.FocusSession
import com.example.model.FocusTimerHistoryEntry
import com.example.model.HistoryDateSortOrder
import com.example.model.OnboardingState
import com.example.model.Routine
import com.example.model.SessionMode
import com.example.model.ShieldPolicyRules
import com.example.model.ShieldPreset
import com.example.model.WeeklyScreenTimeGoal
import com.example.service.OpalBlockerService
import kotlinx.coroutines.flow.StateFlow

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
}

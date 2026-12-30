package com.example.data

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.telephony.TelephonyManager
import android.view.inputmethod.InputMethodManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.cloud.CloudRestorePayload
import com.example.compat.OreoCompat
import com.example.compat.SystemPermissionsStatus
import com.example.engine.AppBlockerEngine
import com.example.engine.BlockDecision
import com.example.model.ASTEROID_CAPTURE_BASE_POINTS
import com.example.model.ASTEROID_CAPTURE_MIN_SCORE
import com.example.model.ASTEROID_CAPTURE_OVERDRIVE_BONUS_POINTS
import com.example.model.ASTEROID_OVERDRIVE_MIN_SCORE
import com.example.model.AppCategory
import com.example.model.AppItem
import com.example.model.AppScreenTimeDailyEntry
import com.example.model.AppUnlockReasonLog
import com.example.model.CapturedAsteroidGem
import com.example.model.DEFAULT_DAILY_BREAK_PASSES
import com.example.model.DEFAULT_DAILY_EMERGENCY_OVERRIDES
import com.example.model.DailyDeviceScreenTimeEntry
import com.example.model.DailyIntentionEntry
import com.example.model.DailyScreenTimeStats
import com.example.model.DistractingAppDailyUsage
import com.example.model.FocusIntensity
import com.example.model.FocusPointEvent
import com.example.model.FocusProgressState
import com.example.model.FocusSession
import com.example.model.FocusTier
import com.example.model.FocusTimerHistoryEntry
import com.example.model.HistoryDateSortOrder
import com.example.model.IntentionMood
import com.example.model.MATH_STUDY_SOLVE_BONUS_POINTS
import com.example.model.OnboardingState
import com.example.model.Routine
import com.example.model.RoutineCategory
import com.example.model.RoutineDifficulty
import com.example.model.SPECIMEN_MAX_POINTS
import com.example.model.SessionMode
import com.example.model.ShieldPolicyRules
import com.example.model.ShieldPreset
import com.example.model.WeeklyBudgetAlertThreshold
import com.example.model.WeeklyScreenTimeGoal
import com.example.model.computeFocusDurationStreak
import com.example.model.computeWeeklyBudgetProgress
import com.example.model.currentLocalDateKey
import com.example.model.defaultMilestones
import com.example.model.formatSummaryMinutes
import com.example.model.BIRTHDAY_BONUS_POINTS
import com.example.model.DEFAULT_DAILY_SCROLL_PASSES
import com.example.model.SCROLL_PASS_MAX_MINUTES
import com.example.model.SCROLL_PASS_MIN_MINUTES
import com.example.model.ShortsResumeAction
import com.example.model.YOUTUBE_PACKAGE_NAME
import com.example.model.YouTubeShortsState
import com.example.model.evaluateShortsResumeAction
import com.example.model.isBirthdayToday
import com.example.model.parseBirthDateIso
import com.example.service.BirthdayNotificationHelper
import com.example.service.OpalBlockerService
import com.example.service.UsageStatsHelper
import com.example.service.WhatsAppNotificationListenerService
import com.example.wearsync.WearablePhoneSyncManager
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

class OpalRepository private constructor(private val context: Context) {

    companion object {
        @Volatile
        private var INSTANCE: OpalRepository? = null

        fun getInstance(context: Context): OpalRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: OpalRepository(context.applicationContext).also { INSTANCE = it }
            }
        }

        internal fun peekInstanceForSync(): OpalRepository? = INSTANCE

        @androidx.annotation.VisibleForTesting
        internal fun resetForTests() {
            com.example.wearsync.WearablePhoneSyncManager.cancelPendingForTests()
            INSTANCE?.scanGeneration?.incrementAndGet()
            INSTANCE?.tickerJob?.cancel()
            INSTANCE?.breakWatchdogJob?.cancel()
            INSTANCE?.bgRefreshJob?.cancel()
            INSTANCE?.isUsageScanInFlight?.set(false)
            INSTANCE?.unlockExpiryJobs?.values?.forEach { it.cancel() }
            INSTANCE?.unlockExpiryJobs?.clear()
            INSTANCE?.breakFromInAppSource?.clear()
            INSTANCE?.unlockedShieldBypassPackages?.clear()
            INSTANCE?.cachedImePackages = emptySet()
            INSTANCE?.lastImeRefreshElapsedMs = 0L
            INSTANCE = null
        }

        fun isCallOngoingOrRinging(telephonyCallState: Int, audioMode: Int): Boolean {
            val isTelephonyCall = telephonyCallState == TelephonyManager.CALL_STATE_RINGING ||
                telephonyCallState == TelephonyManager.CALL_STATE_OFFHOOK
            val isAudioCall = audioMode == AudioManager.MODE_RINGTONE ||
                audioMode == AudioManager.MODE_IN_CALL
            return isTelephonyCall || isAudioCall
        }

        fun isWhatsAppNotificationPackage(packageName: String?): Boolean {
            if (packageName.isNullOrBlank()) return false
            return packageName == "com.whatsapp" ||
                packageName == "com.whatsapp.w4b" ||
                packageName.startsWith("com.whatsapp.")
        }

        const val CHATGPT_PACKAGE = "com.openai.chatgpt"
    }

    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null
    private var breakWatchdogJob: Job? = null
    private var bgRefreshJob: Job? = null
    private val isUsageScanInFlight = AtomicBoolean(false)
    private val scanGeneration = AtomicLong(0L)

    private val usageStatsHelper = UsageStatsHelper(context)
    private val userConfiguredLimits = mutableMapOf<String, Int>()
    private val userBlockedOverrides = mutableMapOf<String, Boolean>()

    private val _apps = MutableStateFlow<List<AppItem>>(emptyList())
    val apps: StateFlow<List<AppItem>> = _apps.asStateFlow()
    @Volatile
    private var appsByPackage: Map<String, AppItem> = emptyMap()

    private val _routines = MutableStateFlow<List<Routine>>(createDefaultRoutines())
    val routines: StateFlow<List<Routine>> = _routines.asStateFlow()

    private val _focusSession = MutableStateFlow(FocusSession())
    val focusSession: StateFlow<FocusSession> = _focusSession.asStateFlow()

    private val _stats = MutableStateFlow(DailyScreenTimeStats())
    val stats: StateFlow<DailyScreenTimeStats> = _stats.asStateFlow()

    private val _focusProgress = MutableStateFlow(FocusProgressState())
    val focusProgress: StateFlow<FocusProgressState> = _focusProgress.asStateFlow()

    private val _isNonStudentMode = MutableStateFlow(false)
    val isNonStudentMode: StateFlow<Boolean> = _isNonStudentMode.asStateFlow()

    private val _birthDateIso = MutableStateFlow("")
    val birthDateIso: StateFlow<String> = _birthDateIso.asStateFlow()

    private val _isBirthDateLocked = MutableStateFlow(false)
    val isBirthDateLocked: StateFlow<Boolean> = _isBirthDateLocked.asStateFlow()

    private val _pendingBirthdayCelebrationYear = MutableStateFlow(0)
    val pendingBirthdayCelebrationYear: StateFlow<Int> = _pendingBirthdayCelebrationYear.asStateFlow()

    private val _youtubeShortsState = MutableStateFlow(YouTubeShortsState())
    val youtubeShortsState: StateFlow<YouTubeShortsState> = _youtubeShortsState.asStateFlow()

    private val _launchShortsGateEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val launchShortsGateEvent: SharedFlow<Unit> = _launchShortsGateEvent.asSharedFlow()

    private val _exitShortsBackEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val exitShortsBackEvent: SharedFlow<Unit> = _exitShortsBackEvent.asSharedFlow()

    private val _activeBlockDecision = MutableStateFlow<BlockDecision?>(null)
    val activeBlockDecision: StateFlow<BlockDecision?> = _activeBlockDecision.asStateFlow()

    private val _simulatedForegroundApp = MutableStateFlow<AppItem?>(null)
    val simulatedForegroundApp: StateFlow<AppItem?> = _simulatedForegroundApp.asStateFlow()

    private val _permissionsStatus = MutableStateFlow(OreoCompat.checkAllPermissions(context))
    val permissionsStatus: StateFlow<SystemPermissionsStatus> = _permissionsStatus.asStateFlow()

    private val _snoozedApps = MutableStateFlow<Map<String, Long>>(emptyMap())
    val snoozedApps: StateFlow<Map<String, Long>> = _snoozedApps.asStateFlow()

    private val _snoozedDurations = MutableStateFlow<Map<String, Long>>(emptyMap())
    val snoozedDurations: StateFlow<Map<String, Long>> = _snoozedDurations.asStateFlow()

    private val _appUnlockCooldowns = MutableStateFlow<Map<String, Long>>(emptyMap())
    val appUnlockCooldowns: StateFlow<Map<String, Long>> = _appUnlockCooldowns.asStateFlow()

    private val _appDailyUnlockCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val appDailyUnlockCounts: StateFlow<Map<String, Int>> = _appDailyUnlockCounts.asStateFlow()

    private val _activeShieldPreset = MutableStateFlow(ShieldPreset.CUSTOM)
    val activeShieldPreset: StateFlow<ShieldPreset> = _activeShieldPreset.asStateFlow()

    private val _isTimeLimitReblock = MutableStateFlow(false)
    val isTimeLimitReblock: StateFlow<Boolean> = _isTimeLimitReblock.asStateFlow()

    private val _currentForegroundPackage = MutableStateFlow<String?>(null)
    val currentForegroundPackage: StateFlow<String?> = _currentForegroundPackage.asStateFlow()

    private val _launchExternalBlockerEvent = MutableSharedFlow<AppItem>(extraBufferCapacity = 8)
    val launchExternalBlockerEvent: SharedFlow<AppItem> = _launchExternalBlockerEvent.asSharedFlow()

    private val _focusHistory = MutableStateFlow<List<FocusTimerHistoryEntry>>(emptyList())
    val focusHistory: StateFlow<List<FocusTimerHistoryEntry>> = _focusHistory.asStateFlow()

    private val _ingestedWatchSessionIds = MutableStateFlow<Set<String>>(emptySet())
    val ingestedWatchSessionIds: StateFlow<Set<String>> = _ingestedWatchSessionIds.asStateFlow()

    private val _historySortOrder = MutableStateFlow(HistoryDateSortOrder.NEWEST_FIRST)
    val historySortOrder: StateFlow<HistoryDateSortOrder> = _historySortOrder.asStateFlow()

    private val _distractingAppUsageHistory = MutableStateFlow<List<DistractingAppDailyUsage>>(emptyList())
    val distractingAppUsageHistory: StateFlow<List<DistractingAppDailyUsage>> = _distractingAppUsageHistory.asStateFlow()

    private val _dailyScreenTimeHistory = MutableStateFlow<List<DailyDeviceScreenTimeEntry>>(emptyList())
    val dailyScreenTimeHistory: StateFlow<List<DailyDeviceScreenTimeEntry>> = _dailyScreenTimeHistory.asStateFlow()

    private val _allAppDailyUsageHistory = MutableStateFlow<List<AppScreenTimeDailyEntry>>(emptyList())
    val allAppDailyUsageHistory: StateFlow<List<AppScreenTimeDailyEntry>> = _allAppDailyUsageHistory.asStateFlow()

    private val _weeklyScreenTimeGoal = MutableStateFlow(WeeklyScreenTimeGoal())
    val weeklyScreenTimeGoal: StateFlow<WeeklyScreenTimeGoal> = _weeklyScreenTimeGoal.asStateFlow()

    private val _onboardingState = MutableStateFlow(OnboardingState())
    val onboardingState: StateFlow<OnboardingState> = _onboardingState.asStateFlow()

    private val _isOnboardingDialogOpen = MutableStateFlow(false)
    val isOnboardingDialogOpen: StateFlow<Boolean> = _isOnboardingDialogOpen.asStateFlow()

    private val _unlockReasonLogs = MutableStateFlow<List<AppUnlockReasonLog>>(emptyList())
    val unlockReasonLogs: StateFlow<List<AppUnlockReasonLog>> = _unlockReasonLogs.asStateFlow()

    private val _dailyIntentionHistory = MutableStateFlow<List<DailyIntentionEntry>>(emptyList())
    val dailyIntentionHistory: StateFlow<List<DailyIntentionEntry>> = _dailyIntentionHistory.asStateFlow()

    private val _todayIntention = MutableStateFlow(DailyIntentionEntry())
    val todayIntention: StateFlow<DailyIntentionEntry> = _todayIntention.asStateFlow()

    private val lastAppOpenEventMillis = mutableMapOf<String, Long>()
    private val lastShieldTriggerEventMillis = mutableMapOf<String, Long>()
    private val unlockExpiryJobs = mutableMapOf<String, Job>()
    private val breakFromInAppSource = mutableMapOf<String, Boolean>()
    private val knownBlockedApps = mutableMapOf<String, AppItem>()
    private val customBlockedBaseline = mutableMapOf<String, Boolean>()
    private val customLimitBaseline = mutableMapOf<String, Int>()
    private val daily80LimitAlertedKeys = mutableSetOf<String>()
    private val unlockedShieldBypassPackages = CopyOnWriteArraySet<String>()
    private var hasUserCustomizedRoutines = false

    @Volatile
    private var cachedImePackages: Set<String> = emptySet()
    @Volatile
    private var lastImeRefreshElapsedMs: Long = 0L

    private val _isScreenInteractive = MutableStateFlow(queryDeviceInteractive())
    val isScreenInteractive: StateFlow<Boolean> = _isScreenInteractive.asStateFlow()

    private val _isPowerSaveMode = MutableStateFlow(queryDevicePowerSaveMode())
    val isPowerSaveMode: StateFlow<Boolean> = _isPowerSaveMode.asStateFlow()

    @Volatile
    private var lastUsageRefreshElapsedMs: Long = 0L
    private var lastCallPollMillis: Long = 0L
    private var lastWhatsAppPollMillis: Long = 0L
    @Volatile
    private var studyPassGraceUntilElapsedMs: Long = 0L
    @Volatile
    private var hasEnteredLockdownStudyApp: Boolean = false
    private var cachedRolloverDateKey: String = ""
    private var cachedRolloverDayStartMs: Long = 0L
    private var cachedRolloverDayEndMs: Long = 0L
    @Volatile
    private var youtubeDayPassUnlockedAtMs: Long = 0L
    @Volatile
    private var youtubeResumeAutoBackCount: Int = 0
    @Volatile
    private var isCurrentlyOnYouTubeShorts: Boolean = false

    init {
        OreoCompat.createNotificationChannels(context)
        loadAppShieldOverridesFromPrefs()
        loadRoutinesFromPrefs()
        loadFocusProgressFromPrefs()
        loadYouTubeShortsStateFromPrefs()
        loadBreakStateFromPrefs()
        loadFocusHistoryFromPrefs()
        loadIngestedWatchIdsFromPrefs()
        ensureDailyRollover()
        syncBreakExpiryWatchdog()
        syncStreakFromFocusHistory()
        loadDistractingUsageFromPrefs()
        loadDailyScreenTimeFromPrefs()
        loadAllAppDailyUsageFromPrefs()
        loadWeeklyGoalFromPrefs()
        loadOnboardingFromPrefs()
        loadUnlockReasonsFromPrefs()
        loadDailyIntentionsFromPrefs()
        refreshPermissions()
        _isOnboardingDialogOpen.value = !_onboardingState.value.hasCompletedOnboarding
        if (_birthDateIso.value.isNotBlank()) {
            BirthdayNotificationHelper.scheduleDailyCheck(context)
            checkAndTriggerBirthday()
        }
        refreshUsageStatsAsync(force = true)
    }

    private fun queryDeviceInteractive(): Boolean {
        return try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.isInteractive ?: true
        } catch (_: Exception) {
            true
        }
    }

    private fun queryDevicePowerSaveMode(): Boolean {
        return try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.isPowerSaveMode ?: false
        } catch (_: Exception) {
            false
        }
    }

    fun getAppByPackage(
        packageName: String,
        nowMillis: Long = System.currentTimeMillis()
    ): AppItem? {
        ensureDailyRollover(nowMillis)
        return appsByPackage[packageName] ?: _apps.value.firstOrNull { it.packageName == packageName }
    }

    internal fun seedAppsForTests(
        appList: List<AppItem>,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        scanGeneration.incrementAndGet()
        bgRefreshJob?.cancel()
        isUsageScanInFlight.set(false)
        ensureDailyRollover(nowMillis)
        appsByPackage = appList.associateBy { it.packageName }
        _apps.value = appList
        knownBlockedApps.clear()
        for (item in appList) {
            if (item.isBlocked || item.isLimitExceeded || item.isDistracting) {
                knownBlockedApps[item.packageName] = item
            }
        }
        recalculateDailyStats(appList, nowMillis)
    }

    fun setScreenInteractive(interactive: Boolean, nowMillis: Long = System.currentTimeMillis()) {
        val changed = _isScreenInteractive.value != interactive
        _isScreenInteractive.value = interactive
        if (!interactive) {
            // Pause coroutine ticker completely while screen is off to save Android 8 CPU/battery
            tickerJob?.cancel()
            tickerJob = null
        } else {
            syncTimerTick(nowMillis)
            checkExpiredBreaks(nowMillis)
            syncBreakExpiryWatchdog()
            val current = _focusSession.value
            if (current.isRunning && !current.isPaused && (changed || tickerJob == null || tickerJob?.isActive != true)) {
                startTicker()
            }
        }
    }

    fun setPowerSaveMode(enabled: Boolean) {
        _isPowerSaveMode.value = enabled
    }

    fun refreshPowerStates() {
        _isPowerSaveMode.value = queryDevicePowerSaveMode()
        setScreenInteractive(queryDeviceInteractive())
    }

    fun refreshPermissions() {
        _permissionsStatus.value = OreoCompat.checkAllPermissions(context)
    }

    fun loadInstalledAndCuratedApps() {
        loadInstalledApps()
    }

    fun loadInstalledApps() {
        scanGeneration.incrementAndGet()
        bgRefreshJob?.cancel()
        isUsageScanInFlight.set(false)
        refreshPermissions()
        val installedAppsList = scanInstalledAppsList()
        applyScannedAppsList(installedAppsList)
    }

    private fun scanInstalledAppsList(): List<AppItem> {
        val systemUsage = usageStatsHelper.getUsageStatsForToday()
        val pm = context.packageManager
        val discoveredAppsByPkg = linkedMapOf<String, ApplicationInfo>()

        // 1. Discover all user-launchable apps currently installed on the device
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(
                    launcherIntent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(launcherIntent, PackageManager.MATCH_ALL)
            }
        } catch (_: Exception) {
            try {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(launcherIntent, 0)
            } catch (_: Exception) {
                emptyList()
            }
        }

        for (info in resolveInfos) {
            val appInfo = info.activityInfo?.applicationInfo ?: continue
            val pkg = appInfo.packageName ?: continue
            if (pkg == context.packageName) continue
            if (!discoveredAppsByPkg.containsKey(pkg)) {
                discoveredAppsByPkg[pkg] = appInfo
            }
        }

        // 2. Supplement with any installed user apps or updated preinstalled apps with a launch intent
        val installedPackages = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledApplications(
                    PackageManager.ApplicationInfoFlags.of(PackageManager.GET_META_DATA.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledApplications(PackageManager.GET_META_DATA)
            }
        } catch (_: Exception) {
            emptyList()
        }

        for (appInfo in installedPackages) {
            val pkg = appInfo.packageName ?: continue
            if (pkg == context.packageName || discoveredAppsByPkg.containsKey(pkg)) continue
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isUpdatedSystem = (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            if (!isSystem || isUpdatedSystem) {
                discoveredAppsByPkg[pkg] = appInfo
            }
        }

        val installedAppsList = mutableListOf<AppItem>()
        for ((pkg, appInfo) in discoveredAppsByPkg) {
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            if (isCoreSystemPackage(pkg)) continue

            val appName = try {
                pm.getApplicationLabel(appInfo).toString().trim()
            } catch (_: Exception) {
                pkg
            }.ifEmpty { pkg }

            val usageMs = systemUsage[pkg] ?: 0L
            val usageMins = (usageMs / 60_000L).toInt().coerceAtLeast(0)
            val category = classifyInstalledApp(pkg, appInfo)
            val isDistracting = category == AppCategory.SOCIAL ||
                category == AppCategory.ENTERTAINMENT ||
                category == AppCategory.GAMES

            installedAppsList.add(
                AppItem(
                    packageName = pkg,
                    appName = appName,
                    category = category,
                    usageMinutesToday = usageMins,
                    dailyLimitMinutes = userConfiguredLimits[pkg] ?: if (isDistracting) 30 else 60,
                    isBlocked = userBlockedOverrides[pkg] ?: isDistracting,
                    isDistracting = isDistracting,
                    isSystemApp = isSystem
                )
            )
        }

        installedAppsList.sortWith(
            compareByDescending<AppItem> { it.usageMinutesToday }
                .thenBy { it.appName.lowercase(Locale.getDefault()) }
        )
        return installedAppsList
    }

    private fun applyScannedAppsList(installedAppsList: List<AppItem>) {
        appsByPackage = installedAppsList.associateBy { it.packageName }
        _apps.value = installedAppsList
        lastUsageRefreshElapsedMs = SystemClock.elapsedRealtime()
        syncDefaultRoutinePackagesWithInstalled(installedAppsList)
        recalculateDailyStats(installedAppsList)
        refreshMultiDayDistractingUsage(installedAppsList)
        evaluateAppDailyLimit80PercentAlerts(installedAppsList)
    }

    private fun isCoreSystemPackage(pkg: String): Boolean {
        return pkg == "android" ||
            pkg == "com.android.systemui" ||
            pkg == "com.android.settings" ||
            pkg == "com.android.phone" ||
            pkg == "com.android.server.telecom" ||
            pkg == "com.google.android.packageinstaller" ||
            pkg == "com.android.packageinstaller"
    }

    private fun classifyInstalledApp(pkg: String, appInfo: ApplicationInfo): AppCategory {
        val lowerPkg = pkg.lowercase(Locale.getDefault())

        // Explicit package-name hints first for popular messaging/social/video/work apps
        when {
            lowerPkg.contains("instagram") ||
                lowerPkg.contains("tiktok") ||
                lowerPkg.contains("musically") ||
                lowerPkg.contains("zhiliaoapp") ||
                lowerPkg.contains("twitter") ||
                lowerPkg == "com.x.android" ||
                lowerPkg.contains("facebook") ||
                lowerPkg.contains("snapchat") ||
                lowerPkg.contains("reddit") ||
                lowerPkg.contains("threads") ||
                lowerPkg.contains("pinterest") ||
                lowerPkg.contains("discord") ||
                lowerPkg.contains("linkedin") ||
                lowerPkg.contains("sharechat") ||
                lowerPkg.contains("moj") -> return AppCategory.SOCIAL

            lowerPkg.contains("youtube") ||
                lowerPkg.contains("netflix") ||
                lowerPkg.contains("primevideo") ||
                lowerPkg.contains("disney") ||
                lowerPkg.contains("hotstar") ||
                lowerPkg.contains("spotify") ||
                lowerPkg.contains("twitch") ||
                lowerPkg.contains("jio") && lowerPkg.contains("cinema") ||
                lowerPkg.contains("mxplayer") ||
                lowerPkg.contains("vlc") ||
                lowerPkg.contains("hulu") -> return AppCategory.ENTERTAINMENT

            lowerPkg.contains("whatsapp") ||
                lowerPkg.contains("telegram") ||
                lowerPkg.contains("signal") ||
                lowerPkg.contains("messenger") -> return AppCategory.UTILITY

            lowerPkg.contains("slack") ||
                lowerPkg.contains("teams") ||
                lowerPkg.contains("gmail") ||
                lowerPkg.contains("outlook") ||
                lowerPkg.contains("docs") ||
                lowerPkg.contains("sheets") ||
                lowerPkg.contains("drive") ||
                lowerPkg.contains("notion") ||
                lowerPkg.contains("calendar") ||
                lowerPkg.contains("todoist") ||
                lowerPkg.contains("zoom") ||
                lowerPkg.contains("meet") -> return AppCategory.PRODUCTIVITY

            lowerPkg.contains("game") ||
                lowerPkg.contains("pubg") ||
                lowerPkg.contains("bgmi") ||
                lowerPkg.contains("roblox") ||
                lowerPkg.contains("minecraft") ||
                lowerPkg.contains("supercell") ||
                lowerPkg.contains("freefire") ||
                lowerPkg.contains("king.candycrush") -> return AppCategory.GAMES
        }

        // Fall back to Android 8.0+ ApplicationInfo.category declared in the app manifest
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            @Suppress("DEPRECATION")
            val isLegacyGame = (appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0
            if (isLegacyGame) return AppCategory.GAMES

            when (appInfo.category) {
                ApplicationInfo.CATEGORY_SOCIAL -> return AppCategory.SOCIAL
                ApplicationInfo.CATEGORY_VIDEO,
                ApplicationInfo.CATEGORY_AUDIO,
                ApplicationInfo.CATEGORY_NEWS -> return AppCategory.ENTERTAINMENT
                ApplicationInfo.CATEGORY_GAME -> return AppCategory.GAMES
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> return AppCategory.PRODUCTIVITY
            }
        }

        return AppCategory.UTILITY
    }

    private fun syncDefaultRoutinePackagesWithInstalled(appList: List<AppItem>) {
        if (hasUserCustomizedRoutines) return
        val installedPkgs = appList.map { it.packageName }.toSet()
        val installedDistractingPkgs = appList.filter { it.isDistracting }.map { it.packageName }.toSet()
        _routines.value = _routines.value.map { routine ->
            if (routine.id in setOf("R1", "R2", "R3")) {
                val validExisting = routine.blockedAppPackageNames.intersect(installedPkgs)
                routine.copy(
                    blockedAppPackageNames = if (validExisting.isNotEmpty()) validExisting else installedDistractingPkgs
                )
            } else {
                routine
            }
        }
    }

    private fun refreshMultiDayDistractingUsage(appList: List<AppItem>) {
        val trackedByPkg = appList.filter { it.isDistracting || it.isBlocked }.associateBy { it.packageName }
        val systemEntries = usageStatsHelper.getMultiDayDistractingUsage(trackedByPkg, days = 7)
        val existingByKey = _distractingAppUsageHistory.value.associateBy { "${it.dateKey}_${it.packageName}" }
        val systemKeys = systemEntries.map { "${it.dateKey}_${it.packageName}" }.toSet()

        val mergedSystemEntries = systemEntries.map { sys ->
            val key = "${sys.dateKey}_${sys.packageName}"
            val local = existingByKey[key]
            if (local != null) {
                sys.copy(
                    openCount = maxOf(sys.openCount, local.openCount),
                    usageSeconds = maxOf(sys.usageSeconds, local.usageSeconds),
                    timestampMillis = maxOf(sys.timestampMillis, local.timestampMillis)
                )
            } else {
                sys
            }
        }

        // Keep manually recorded / accessibility-detected entries for packages/dates not already in system stats
        val nonSystemEntries = _distractingAppUsageHistory.value.filter { entry ->
            !entry.id.startsWith("SYS_") && "${entry.dateKey}_${entry.packageName}" !in systemKeys
        }

        val merged = mergedSystemEntries + nonSystemEntries
        if (merged != _distractingAppUsageHistory.value) {
            _distractingAppUsageHistory.value = merged
            saveDistractingUsageToPrefs(merged)
        }

        val allByPkg = appList.associateBy { it.packageName }
        val allAppEntries = usageStatsHelper.getMultiDayAllAppUsage(allByPkg, days = 14)
        mergeAllAppDailyUsageEntries(allAppEntries)

        val allTrackedPkgs = allByPkg.keys
        val dailyTotals = usageStatsHelper.getMultiDayTotalScreenTime(allTrackedPkgs, days = 14)
        mergeDailyScreenTimeEntries(dailyTotals, appList.sumOf { it.usageMinutesToday })
    }

    fun refreshUsageStats() {
        ensureDailyRollover()
        loadInstalledApps()
    }

    fun onSystemDateOrTimeChanged(nowMillis: Long = System.currentTimeMillis()) {
        ensureDailyRollover(nowMillis)
        refreshUsageStatsAsync(force = true)
    }

    fun refreshUsageStatsAsync(force: Boolean = false, minCooldownMs: Long = 60_000L) {
        val rolledOver = ensureDailyRollover()
        val elapsed = SystemClock.elapsedRealtime()
        if (!force && !rolledOver && lastUsageRefreshElapsedMs > 0L && (elapsed - lastUsageRefreshElapsedMs) < minCooldownMs) {
            return
        }
        if (!isUsageScanInFlight.compareAndSet(false, true)) return

        bgRefreshJob?.cancel()
        val targetGen = scanGeneration.incrementAndGet()
        bgRefreshJob = repositoryScope.launch {
            try {
                val scanned = withContext(Dispatchers.IO) {
                    scanInstalledAppsList()
                }
                if (!isActive || scanGeneration.get() != targetGen) return@launch
                ensureDailyRollover()
                refreshPermissions()
                val scannedByPkg = scanned.associateBy { it.packageName }
                appsByPackage = scannedByPkg
                _apps.value = scanned
                lastUsageRefreshElapsedMs = SystemClock.elapsedRealtime()
                syncDefaultRoutinePackagesWithInstalled(scanned)
                recalculateDailyStats(scanned)
                reevaluateActiveForegroundApp()

                val trackedByPkg = scanned.filter { it.isDistracting || it.isBlocked }.associateBy { it.packageName }
                val allTrackedPkgs = scannedByPkg.keys
                val (systemEntries, allAppEntries, dailyTotals) = withContext(Dispatchers.IO) {
                    Triple(
                        usageStatsHelper.getMultiDayDistractingUsage(trackedByPkg, days = 7),
                        usageStatsHelper.getMultiDayAllAppUsage(scannedByPkg, days = 14),
                        usageStatsHelper.getMultiDayTotalScreenTime(allTrackedPkgs, days = 14)
                    )
                }
                if (!isActive || scanGeneration.get() != targetGen) return@launch
                mergeSystemMultiDayEntries(systemEntries)
                mergeAllAppDailyUsageEntries(allAppEntries)
                mergeDailyScreenTimeEntries(dailyTotals, scanned.sumOf { it.usageMinutesToday })
                evaluateAppDailyLimit80PercentAlerts(scanned)
                WearablePhoneSyncManager.scheduleSync(context)
            } finally {
                if (scanGeneration.get() == targetGen) {
                    isUsageScanInFlight.set(false)
                }
            }
        }
    }

    private fun mergeDailyScreenTimeEntries(
        systemEntries: List<DailyDeviceScreenTimeEntry>,
        todayMinutesBaseline: Int,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val mergedByKey = linkedMapOf<String, DailyDeviceScreenTimeEntry>()
        for (existing in _dailyScreenTimeHistory.value) {
            if (existing.dateKey.isNotBlank()) {
                mergedByKey[existing.dateKey] = existing
            }
        }
        for (incoming in systemEntries) {
            if (incoming.dateKey.isBlank()) continue
            val prev = mergedByKey[incoming.dateKey]
            mergedByKey[incoming.dateKey] = if (prev != null) {
                incoming.copy(
                    totalScreenTimeSeconds = maxOf(prev.totalScreenTimeSeconds, incoming.totalScreenTimeSeconds),
                    timestampMillis = maxOf(prev.timestampMillis, incoming.timestampMillis)
                )
            } else {
                incoming
            }
        }
        val todayKey = currentLocalDateKey(nowMillis)
        val todayBaselineSecs = (todayMinutesBaseline * 60).coerceAtLeast(0)
        if (todayBaselineSecs > 0) {
            val prevToday = mergedByKey[todayKey]
            mergedByKey[todayKey] = DailyDeviceScreenTimeEntry(
                dateKey = todayKey,
                timestampMillis = prevToday?.timestampMillis ?: nowMillis,
                totalScreenTimeSeconds = maxOf(prevToday?.totalScreenTimeSeconds ?: 0, todayBaselineSecs)
            )
        }

        val updated = mergedByKey.values
            .sortedByDescending { it.dateKey }
            .take(90)
        if (updated != _dailyScreenTimeHistory.value) {
            _dailyScreenTimeHistory.value = updated
            saveDailyScreenTimeToPrefs(updated)
        }
        evaluateWeeklyScreenTimeBudgetAlert(nowMillis)
    }

    private fun mergeSystemMultiDayEntries(systemEntries: List<DistractingAppDailyUsage>) {
        val existingByKey = _distractingAppUsageHistory.value.associateBy { "${it.dateKey}_${it.packageName}" }
        val systemKeys = systemEntries.map { "${it.dateKey}_${it.packageName}" }.toSet()

        val mergedSystemEntries = systemEntries.map { sys ->
            val key = "${sys.dateKey}_${sys.packageName}"
            val local = existingByKey[key]
            if (local != null) {
                sys.copy(
                    openCount = maxOf(sys.openCount, local.openCount),
                    usageSeconds = maxOf(sys.usageSeconds, local.usageSeconds),
                    timestampMillis = maxOf(sys.timestampMillis, local.timestampMillis)
                )
            } else {
                sys
            }
        }

        val nonSystemEntries = _distractingAppUsageHistory.value.filter { entry ->
            !entry.id.startsWith("SYS_") && "${entry.dateKey}_${entry.packageName}" !in systemKeys
        }

        val merged = mergedSystemEntries + nonSystemEntries
        if (merged != _distractingAppUsageHistory.value) {
            _distractingAppUsageHistory.value = merged
            saveDistractingUsageToPrefs(merged)
        }
    }

    private fun recalculateDailyStats(
        appList: List<AppItem>,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val totalMins = appList.sumOf { it.usageMinutesToday }
        val distractingMins = appList.filter { it.isDistracting || it.isBlocked }.sumOf { it.usageMinutesToday }
        val productiveMins = appList.filter { !it.isDistracting && !it.isBlocked }.sumOf { it.usageMinutesToday }

        val rawScore = if (totalMins == 0) {
            95
        } else {
            100 - ((distractingMins.toFloat() / 240f) * 60).toInt() + ((productiveMins.toFloat() / 120f) * 15).toInt()
        }
        val calculatedFocusScore = rawScore.coerceIn(20, 99)
        val calculatedSavedTime = (240 - distractingMins).coerceAtLeast(0)

        _stats.value = DailyScreenTimeStats(
            totalScreenTimeMinutes = totalMins,
            savedTimeMinutes = calculatedSavedTime,
            focusScore = calculatedFocusScore,
            pickupsToday = if (totalMins > 0) (totalMins / 4).coerceAtLeast(1) else 0
        )
        WearablePhoneSyncManager.scheduleSync(context)
    }

    fun isAppUnlockBypassed(packageName: String): Boolean {
        return packageName in unlockedShieldBypassPackages
    }

    fun toggleAppBlocked(packageName: String) {
        val current = _apps.value
        val updated = current.map {
            if (it.packageName == packageName) {
                val newBlocked = !it.isBlocked
                userBlockedOverrides[packageName] = newBlocked
                if (newBlocked) {
                    unlockedShieldBypassPackages.remove(packageName)
                }
                val next = it.copy(isBlocked = newBlocked)
                knownBlockedApps[packageName] = next
                next
            } else it
        }
        _apps.value = updated
        appsByPackage = updated.associateBy { it.packageName }
        markManualCustomOverrides()
        saveAppShieldOverridesToPrefs()
        recalculateDailyStats(updated)
        refreshMultiDayDistractingUsage(updated)
        evaluateAppDailyLimit80PercentAlerts(updated)
    }

    fun enforceAppShieldLocked(packageName: String) {
        if (packageName.isBlank()) return
        unlockedShieldBypassPackages.remove(packageName)
        userBlockedOverrides[packageName] = true
        val updated = _apps.value.map {
            if (it.packageName == packageName) {
                val locked = it.copy(isBlocked = true)
                knownBlockedApps[packageName] = locked
                locked
            } else it
        }
        _apps.value = updated
        appsByPackage = updated.associateBy { it.packageName }
        knownBlockedApps[packageName]?.let { existing ->
            if (!existing.isBlocked) {
                knownBlockedApps[packageName] = existing.copy(isBlocked = true)
            }
        }
        markManualCustomOverrides()
        saveAppShieldOverridesToPrefs()
        recalculateDailyStats(updated)
    }

    private fun applyFullFreeUnlock(
        packageName: String,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        unlockedShieldBypassPackages.add(packageName)
        userBlockedOverrides[packageName] = false
        userConfiguredLimits[packageName] = 0

        val updated = _apps.value.map {
            if (it.packageName == packageName) {
                val unlocked = it.copy(isBlocked = false, dailyLimitMinutes = 0)
                knownBlockedApps[packageName] = unlocked
                unlocked
            } else it
        }
        _apps.value = updated
        appsByPackage = updated.associateBy { it.packageName }
        knownBlockedApps[packageName]?.let { existing ->
            knownBlockedApps[packageName] = existing.copy(isBlocked = false, dailyLimitMinutes = 0)
        }

        // Clear any lingering timed Day Pass break or post-break cooldown for this app
        unlockExpiryJobs.remove(packageName)?.cancel()
        breakFromInAppSource.remove(packageName)
        val updatedSnoozes = _snoozedApps.value.toMutableMap()
        val snoozesChanged = updatedSnoozes.remove(packageName) != null
        if (snoozesChanged) {
            _snoozedApps.value = updatedSnoozes
        }
        val updatedDurations = _snoozedDurations.value.toMutableMap()
        val durationsChanged = updatedDurations.remove(packageName) != null
        if (durationsChanged) {
            _snoozedDurations.value = updatedDurations
        }
        val updatedCooldowns = _appUnlockCooldowns.value.toMutableMap()
        val cooldownsChanged = updatedCooldowns.remove(packageName) != null
        if (cooldownsChanged) {
            _appUnlockCooldowns.value = updatedCooldowns
        }
        if (snoozesChanged || durationsChanged || cooldownsChanged) {
            saveBreakStateToPrefs(nowMillis)
            syncBreakExpiryWatchdog()
        }

        markManualCustomOverrides()
        saveAppShieldOverridesToPrefs()
        recalculateDailyStats(updated, nowMillis)
        refreshMultiDayDistractingUsage(updated)
        evaluateAppDailyLimit80PercentAlerts(updated, nowMillis)
        dismissSimulation()
        WearablePhoneSyncManager.scheduleSync(context)
    }

    fun disableShieldViaMathStudy(
        packageName: String,
        questionId: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (packageName.isBlank()) return false
        val targetApp = _apps.value.firstOrNull { it.packageName == packageName }
            ?: knownBlockedApps[packageName]
            ?: _simulatedForegroundApp.value?.takeIf { it.packageName == packageName }
            ?: return false
        ensureDailyRollover(nowMillis)

        applyFullFreeUnlock(targetApp.packageName, nowMillis)
        if (questionId.isNotBlank()) {
            MathQuestionBankRepository.getInstance(context).markQuestionSolved(questionId)
        }
        val cleanQuestionId = questionId.trim().ifEmpty { "MATH" }
        recordUnlockReasonLog(
            packageName = packageName,
            reason = "Solved Class 10 Maths ($cleanQuestionId)",
            durationMinutes = 0,
            nowMillis = nowMillis
        )
        val currentProgress = _focusProgress.value
        val updatedProgress = currentProgress.copy(
            mathChallengesSolvedTotal = currentProgress.mathChallengesSolvedTotal + 1
        )
        _focusProgress.value = updatedProgress
        saveFocusProgressToPrefs(updatedProgress, nowMillis)

        awardFocusPoints(
            points = MATH_STUDY_SOLVE_BONUS_POINTS,
            reason = "Maths Study Shield Solved ($cleanQuestionId)",
            category = "STUDY",
            nowMillis = nowMillis
        )
        return true
    }

    fun disableShieldViaEmergencyOverride(
        packageName: String,
        reason: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (packageName.isBlank()) return false
        val cleanReason = reason.trim()
        if (cleanReason.length < 4) return false
        val targetApp = _apps.value.firstOrNull { it.packageName == packageName }
            ?: knownBlockedApps[packageName]
            ?: _simulatedForegroundApp.value?.takeIf { it.packageName == packageName }
            ?: return false

        ensureDailyRollover(nowMillis)
        val currentProgress = _focusProgress.value
        if (currentProgress.remainingEmergencyOverridesToday <= 0) {
            return false
        }

        val updatedProgress = currentProgress.copy(
            emergencyOverridesUsedToday = (currentProgress.emergencyOverridesUsedToday + 1)
                .coerceAtMost(DEFAULT_DAILY_EMERGENCY_OVERRIDES)
        )
        _focusProgress.value = updatedProgress
        saveFocusProgressToPrefs(updatedProgress, nowMillis)

        recordUnlockReasonLog(
            packageName = packageName,
            reason = "Emergency Override: $cleanReason",
            durationMinutes = 0,
            nowMillis = nowMillis
        )
        applyFullFreeUnlock(targetApp.packageName, nowMillis)
        return true
    }

    fun setAppDailyLimit(packageName: String, limitMinutes: Int) {
        val clamped = limitMinutes.coerceIn(0, 480)
        userConfiguredLimits[packageName] = clamped
        if (clamped > 0) {
            unlockedShieldBypassPackages.remove(packageName)
        }
        val updated = _apps.value.map {
            if (it.packageName == packageName) it.copy(dailyLimitMinutes = clamped) else it
        }
        _apps.value = updated
        appsByPackage = updated.associateBy { it.packageName }
        markManualCustomOverrides()
        saveAppShieldOverridesToPrefs()
        evaluateAppDailyLimit80PercentAlerts(updated)
        WearablePhoneSyncManager.scheduleSync(context)
    }

    fun applyShieldPreset(preset: ShieldPreset) {
        val prevPreset = _activeShieldPreset.value
        if (prevPreset == ShieldPreset.CUSTOM && preset != ShieldPreset.CUSTOM) {
            customBlockedBaseline.clear()
            customBlockedBaseline.putAll(userBlockedOverrides)
            customLimitBaseline.clear()
            customLimitBaseline.putAll(userConfiguredLimits)
        }

        if (preset == ShieldPreset.CUSTOM) {
            userBlockedOverrides.clear()
            userBlockedOverrides.putAll(customBlockedBaseline)
            userConfiguredLimits.clear()
            userConfiguredLimits.putAll(customLimitBaseline)

            val restoredApps = _apps.value.map { app ->
                val defaultBlocked = app.isDistracting
                val defaultLimit = if (app.isDistracting) 30 else 60
                // Never allow preset switching to silently unshield an already-protected app
                val nextBlocked = app.isBlocked || (userBlockedOverrides[app.packageName] ?: defaultBlocked)
                userBlockedOverrides[app.packageName] = nextBlocked
                if (nextBlocked) {
                    unlockedShieldBypassPackages.remove(app.packageName)
                }
                app.copy(
                    isBlocked = nextBlocked,
                    dailyLimitMinutes = userConfiguredLimits[app.packageName] ?: defaultLimit
                )
            }
            _activeShieldPreset.value = ShieldPreset.CUSTOM
            _apps.value = restoredApps
            appsByPackage = restoredApps.associateBy { it.packageName }
            _focusProgress.value = _focusProgress.value.copy(activeShieldPresetId = ShieldPreset.CUSTOM.id)
            saveAppShieldOverridesToPrefs()
            saveFocusProgressToPrefs(_focusProgress.value)
            recalculateDailyStats(restoredApps)
            evaluateAppDailyLimit80PercentAlerts(restoredApps)
            WearablePhoneSyncManager.scheduleSync(context, debounceMs = 0L)
            return
        }

        val updatedApps = _apps.value.map { app ->
            // Never allow preset switching to silently unshield an already-protected app
            val shouldBlock = app.isBlocked ||
                app.category in preset.blockedCategories ||
                (customBlockedBaseline[app.packageName] == true)
            if (shouldBlock) {
                unlockedShieldBypassPackages.remove(app.packageName)
            }
            val newLimit = if (app.category in preset.blockedCategories) {
                preset.distractingLimitMinutes
            } else {
                customLimitBaseline[app.packageName] ?: app.dailyLimitMinutes
            }
            userBlockedOverrides[app.packageName] = shouldBlock
            userConfiguredLimits[app.packageName] = newLimit
            app.copy(isBlocked = shouldBlock, dailyLimitMinutes = newLimit)
        }
        _activeShieldPreset.value = preset
        _apps.value = updatedApps
        appsByPackage = updatedApps.associateBy { it.packageName }
        _focusProgress.value = _focusProgress.value.copy(activeShieldPresetId = preset.id)
        saveAppShieldOverridesToPrefs()
        saveFocusProgressToPrefs(_focusProgress.value)
        recalculateDailyStats(updatedApps)
        evaluateAppDailyLimit80PercentAlerts(updatedApps)
        WearablePhoneSyncManager.scheduleSync(context, debounceMs = 0L)
    }

    private fun markManualCustomOverrides() {
        if (_activeShieldPreset.value != ShieldPreset.CUSTOM) {
            _activeShieldPreset.value = ShieldPreset.CUSTOM
            _focusProgress.value = _focusProgress.value.copy(activeShieldPresetId = ShieldPreset.CUSTOM.id)
            saveFocusProgressToPrefs(_focusProgress.value)
        }
        customBlockedBaseline.clear()
        customBlockedBaseline.putAll(userBlockedOverrides)
        customLimitBaseline.clear()
        customLimitBaseline.putAll(userConfiguredLimits)
    }

    fun evaluateAppDailyLimit80PercentAlerts(
        appList: List<AppItem> = _apps.value,
        nowMillis: Long = System.currentTimeMillis()
    ): List<String> {
        val todayKey = currentLocalDateKey(nowMillis)
        val approachingApps = appList.filter { app ->
            (app.isBlocked || app.isDistracting) &&
                app.dailyLimitMinutes > 0 &&
                !app.isLimitExceeded &&
                app.limitProgress >= ShieldPolicyRules.DAILY_LIMIT_WARNING_RATIO
        }
        if (approachingApps.isEmpty()) return emptyList()

        val hasNotifPerm = OreoCompat.checkAllPermissions(context).hasNotificationPermission
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val triggeredPackages = mutableListOf<String>()

        for (app in approachingApps) {
            val key = "${todayKey}|${app.packageName}"
            if (key in daily80LimitAlertedKeys) continue
            daily80LimitAlertedKeys.add(key)
            triggeredPackages.add(app.packageName)

            if (hasNotifPerm && notificationManager != null) {
                val minsLeft = (app.dailyLimitMinutes - app.usageMinutesToday).coerceAtLeast(1)
                val openShieldIntent = Intent(context, com.example.MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra(
                        com.example.widget.FlowstateWidgetNavigation.EXTRA_WIDGET_TAB,
                        com.example.widget.FlowstateWidgetNavigation.TAB_SHIELD
                    )
                }
                val contentIntent = android.app.PendingIntent.getActivity(
                    context,
                    4200 + (app.packageName.hashCode() and 0xFF),
                    openShieldIntent,
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
                )
                val notification = NotificationCompat.Builder(context, OreoCompat.CHANNEL_ALERTS)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle("80% Daily Limit • ${app.appName}")
                    .setContentText(
                        "${app.usageMinutesToday} of ${app.dailyLimitMinutes}m used today (${minsLeft}m left before App Shield locks)."
                    )
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setContentIntent(contentIntent)
                    .setAutoCancel(true)
                    .build()
                try {
                    notificationManager.notify(4200 + (app.packageName.hashCode() and 0xFF), notification)
                } catch (_: Exception) {
                }
            }
        }
        if (triggeredPackages.isNotEmpty()) {
            saveAppShieldOverridesToPrefs()
        }
        return triggeredPackages
    }

    private fun loadAppShieldOverridesFromPrefs() {
        try {
            val prefs = context.getSharedPreferences("apex_app_shield_prefs", Context.MODE_PRIVATE)
            val blockedJson = prefs.getString("blocked_overrides_json", null)
            if (blockedJson != null) {
                val obj = JSONObject(blockedJson)
                obj.keys().forEach { pkg ->
                    userBlockedOverrides[pkg] = obj.optBoolean(pkg, false)
                }
            }
            val limitsJson = prefs.getString("limit_overrides_json", null)
            if (limitsJson != null) {
                val obj = JSONObject(limitsJson)
                obj.keys().forEach { pkg ->
                    userConfiguredLimits[pkg] = obj.optInt(pkg, 30)
                }
            }
            val baseBlockedJson = prefs.getString("custom_blocked_baseline_json", null)
            if (baseBlockedJson != null) {
                val obj = JSONObject(baseBlockedJson)
                obj.keys().forEach { pkg ->
                    customBlockedBaseline[pkg] = obj.optBoolean(pkg, false)
                }
            }
            val baseLimitsJson = prefs.getString("custom_limit_baseline_json", null)
            if (baseLimitsJson != null) {
                val obj = JSONObject(baseLimitsJson)
                obj.keys().forEach { pkg ->
                    customLimitBaseline[pkg] = obj.optInt(pkg, 30)
                }
            }
            val presetId = prefs.getString("active_shield_preset_id", ShieldPreset.CUSTOM.id)
            _activeShieldPreset.value = ShieldPreset.fromId(presetId)

            val alertsRaw = prefs.getString("daily_80_alerts_json", null)
            val todayPrefix = "${currentLocalDateKey()}|"
            if (alertsRaw != null) {
                val arr = JSONArray(alertsRaw)
                for (i in 0 until arr.length()) {
                    val key = arr.optString(i, "")
                    if (key.startsWith(todayPrefix)) {
                        daily80LimitAlertedKeys.add(key)
                    }
                }
            }
            unlockedShieldBypassPackages.clear()
            val bypassRaw = prefs.getString("unlocked_bypass_json", null)
            if (bypassRaw != null) {
                val arr = JSONArray(bypassRaw)
                for (i in 0 until arr.length()) {
                    val pkg = arr.optString(i, "").trim()
                    if (pkg.isNotEmpty()) {
                        unlockedShieldBypassPackages.add(pkg)
                    }
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun saveAppShieldOverridesToPrefs() {
        try {
            val blockedObj = JSONObject().apply {
                userBlockedOverrides.forEach { (pkg, blocked) -> put(pkg, blocked) }
            }
            val limitsObj = JSONObject().apply {
                userConfiguredLimits.forEach { (pkg, mins) -> put(pkg, mins) }
            }
            val baseBlockedObj = JSONObject().apply {
                customBlockedBaseline.forEach { (pkg, blocked) -> put(pkg, blocked) }
            }
            val baseLimitsObj = JSONObject().apply {
                customLimitBaseline.forEach { (pkg, mins) -> put(pkg, mins) }
            }
            val todayPrefix = "${currentLocalDateKey()}|"
            val alertsArr = JSONArray().apply {
                daily80LimitAlertedKeys.filter { it.startsWith(todayPrefix) }.forEach { put(it) }
            }
            val bypassArr = JSONArray().apply {
                unlockedShieldBypassPackages.forEach { put(it) }
            }
            context.getSharedPreferences("apex_app_shield_prefs", Context.MODE_PRIVATE)
                .edit()
                .putString("blocked_overrides_json", blockedObj.toString())
                .putString("limit_overrides_json", limitsObj.toString())
                .putString("custom_blocked_baseline_json", baseBlockedObj.toString())
                .putString("custom_limit_baseline_json", baseLimitsObj.toString())
                .putString("active_shield_preset_id", _activeShieldPreset.value.id)
                .putString("daily_80_alerts_json", alertsArr.toString())
                .putString("unlocked_bypass_json", bypassArr.toString())
                .apply()
        } catch (_: Exception) {
        }
    }

    fun addOrUpdateRoutine(routine: Routine) {
        hasUserCustomizedRoutines = true
        val list = _routines.value.toMutableList()
        val idx = list.indexOfFirst { it.id == routine.id }
        if (idx >= 0) list[idx] = routine else list.add(routine)
        _routines.value = list
        saveRoutinesToPrefs(list)
    }

    fun deleteRoutine(routineId: String) {
        hasUserCustomizedRoutines = true
        val updated = _routines.value.filter { it.id != routineId }
        _routines.value = updated
        saveRoutinesToPrefs(updated)
    }

    fun toggleRoutine(routineId: String, isEnabled: Boolean) {
        hasUserCustomizedRoutines = true
        val updated = _routines.value.map {
            if (it.id == routineId) it.copy(isEnabled = isEnabled) else it
        }
        _routines.value = updated
        saveRoutinesToPrefs(updated)
    }

    fun updateRoutineBlockedApps(routineId: String, blockedPackages: Set<String>) {
        hasUserCustomizedRoutines = true
        val updated = _routines.value.map {
            if (it.id == routineId) it.copy(blockedAppPackageNames = blockedPackages) else it
        }
        _routines.value = updated
        saveRoutinesToPrefs(updated)
    }

    private fun loadRoutinesFromPrefs() {
        try {
            val prefs = context.getSharedPreferences("apex_routines_prefs", Context.MODE_PRIVATE)
            val raw = prefs.getString("routines_json", null) ?: return
            hasUserCustomizedRoutines = true
            val arr = JSONArray(raw)
            val parsed = mutableListOf<Routine>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val daysArr = obj.optJSONArray("daysOfWeek")
                val days = if (daysArr != null) {
                    buildSet {
                        for (d in 0 until daysArr.length()) {
                            add(daysArr.optInt(d))
                        }
                    }.ifEmpty { setOf(1, 2, 3, 4, 5, 6, 7) }
                } else {
                    setOf(1, 2, 3, 4, 5, 6, 7)
                }
                val appsArr = obj.optJSONArray("blockedAppPackageNames")
                val blockedPkgs = buildSet {
                    if (appsArr != null) {
                        for (a in 0 until appsArr.length()) {
                            val pkg = appsArr.optString(a, "")
                            if (pkg.isNotEmpty()) add(pkg)
                        }
                    }
                }
                val catName = obj.optString("category", RoutineCategory.DEEP_WORK.name)
                val cat = RoutineCategory.values().firstOrNull { it.name == catName } ?: RoutineCategory.DEEP_WORK
                val diffName = obj.optString("difficulty", RoutineDifficulty.BALANCED.name)
                val diff = RoutineDifficulty.values().firstOrNull { it.name == diffName } ?: RoutineDifficulty.BALANCED
                parsed.add(
                    Routine(
                        id = obj.optString("id", "R_$i"),
                        name = obj.optString("name", "Focus Block"),
                        category = cat,
                        difficulty = diff,
                        isEnabled = obj.optBoolean("isEnabled", true),
                        startHour = obj.optInt("startHour", 9).coerceIn(0, 23),
                        startMinute = obj.optInt("startMinute", 0).coerceIn(0, 59),
                        endHour = obj.optInt("endHour", 17).coerceIn(0, 23),
                        endMinute = obj.optInt("endMinute", 0).coerceIn(0, 59),
                        daysOfWeek = days,
                        blockedAppPackageNames = blockedPkgs
                    )
                )
            }
            _routines.value = parsed
        } catch (_: Exception) {
        }
    }

    private fun saveRoutinesToPrefs(routines: List<Routine>) {
        try {
            val arr = JSONArray()
            for (routine in routines) {
                arr.put(
                    JSONObject().apply {
                        put("id", routine.id)
                        put("name", routine.name)
                        put("category", routine.category.name)
                        put("difficulty", routine.difficulty.name)
                        put("isEnabled", routine.isEnabled)
                        put("startHour", routine.startHour)
                        put("startMinute", routine.startMinute)
                        put("endHour", routine.endHour)
                        put("endMinute", routine.endMinute)
                        put("daysOfWeek", JSONArray().apply {
                            routine.daysOfWeek.sorted().forEach { put(it) }
                        })
                        put("blockedAppPackageNames", JSONArray().apply {
                            routine.blockedAppPackageNames.sorted().forEach { put(it) }
                        })
                    }
                )
            }
            context.getSharedPreferences("apex_routines_prefs", Context.MODE_PRIVATE)
                .edit()
                .putString("routines_json", arr.toString())
                .apply()
        } catch (_: Exception) {
        }
    }

    fun startFocusSession(
        durationMinutes: Int,
        mode: SessionMode,
        isDeepFocus: Boolean,
        isLockdownMode: Boolean = true,
        releaseLockdownOnCall: Boolean = true,
        releaseLockdownOnWhatsApp: Boolean = true
    ) {
        ensureDailyRollover()
        val now = System.currentTimeMillis()
        val totalSecs = (durationMinutes * 60).coerceAtLeast(10)
        val endTime = now + totalSecs * 1000L
        lastCallPollMillis = 0L
        lastWhatsAppPollMillis = 0L
        _isScreenInteractive.value = queryDeviceInteractive()
        _isPowerSaveMode.value = queryDevicePowerSaveMode()
        if (isLockdownMode && releaseLockdownOnWhatsApp) {
            WhatsAppNotificationListenerService.requestRebindCompat(context)
        }

        _focusSession.value = FocusSession(
            isRunning = true,
            isPaused = false,
            mode = mode,
            durationMinutes = durationMinutes,
            totalSeconds = totalSecs,
            remainingSeconds = totalSecs,
            isDeepFocus = isDeepFocus,
            isLockdownMode = isLockdownMode,
            releaseLockdownOnCall = releaseLockdownOnCall,
            lockdownReleasedForCall = false,
            releaseLockdownOnWhatsApp = releaseLockdownOnWhatsApp,
            lockdownReleasedForWhatsApp = false,
            lockdownStudyPackage = null,
            isLockdownCompleted = false,
            startedAtMillis = now,
            stintEndTimeMillis = endTime,
            lastEarnedPoints = 0,
            distractionsBlockedCount = 0,
            sessionName = "${mode.title} Session",
            emergencySnoozePassesRemaining = _focusProgress.value.emergencySnoozePasses
        )
        startTicker()
        WearablePhoneSyncManager.scheduleSync(context, debounceMs = 0L)
    }

    private fun startTicker() {
        tickerJob?.cancel()
        val current = _focusSession.value
        if (!current.isRunning || current.isPaused || !_isScreenInteractive.value) {
            tickerJob = null
            return
        }
        tickerJob = repositoryScope.launch {
            while (isActive) {
                val activeSession = _focusSession.value
                if (!activeSession.isRunning || activeSession.isPaused || !_isScreenInteractive.value) {
                    break
                }
                val now = System.currentTimeMillis()
                val millisLeft = activeSession.stintEndTimeMillis - now
                val nextDelayMs = if (millisLeft <= 0L) {
                    0L
                } else {
                    val remainderMs = millisLeft % 1000L
                    val wallAligned = if (remainderMs == 0L) 1000L else remainderMs.coerceIn(250L, 1000L)
                    if (_isPowerSaveMode.value) maxOf(wallAligned, 1000L) else wallAligned
                }
                if (nextDelayMs > 0L) {
                    delay(nextDelayMs)
                }
                if (!isActive || !_isScreenInteractive.value) {
                    break
                }
                syncTimerTick()
            }
        }
    }

    fun syncTimerTick(nowMillis: Long = System.currentTimeMillis()) {
        ensureDailyRollover(nowMillis)
        checkExpiredBreaks(nowMillis)
        var current = _focusSession.value
        if (!current.isRunning) return

        // Throttle fallback call polling to every 4s (OS PhoneStateListener / broadcasts push instantly)
        if (current.isLockdownMode && current.releaseLockdownOnCall &&
            (lastCallPollMillis == 0L || (nowMillis - lastCallPollMillis) >= 4000L || nowMillis < lastCallPollMillis)
        ) {
            lastCallPollMillis = nowMillis
            if (isDeviceInCall()) {
                releaseLockdownForIncomingCall()
                current = _focusSession.value
            }
        }

        // Throttle fallback WhatsApp poll to every 4s (NotificationListener pushes immediately on post)
        if (current.isLockdownMode &&
            current.releaseLockdownOnWhatsApp &&
            (lastWhatsAppPollMillis == 0L || (nowMillis - lastWhatsAppPollMillis) >= 4000L || nowMillis < lastWhatsAppPollMillis)
        ) {
            lastWhatsAppPollMillis = nowMillis
            if (WhatsAppNotificationListenerService.hasRecentWhatsAppNotificationSince(current.startedAtMillis)) {
                releaseLockdownForWhatsAppNotification()
                current = _focusSession.value
            }
        }

        if (current.isPaused) return

        val millisLeft = current.stintEndTimeMillis - nowMillis
        val secsLeft = ((millisLeft + 999L) / 1000L).toInt().coerceAtLeast(0)
        if (secsLeft <= 0) {
            completeFocusStintNaturally(current)
            tickerJob?.cancel()
            tickerJob = null
        } else if (secsLeft != current.remainingSeconds) {
            _focusSession.value = current.copy(remainingSeconds = secsLeft)
        }
    }

    private fun isDeviceInCall(): Boolean {
        return try {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val audioMode = audioManager?.mode ?: AudioManager.MODE_NORMAL
            val hasPhonePerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_PHONE_STATE
            ) == PackageManager.PERMISSION_GRANTED
            val callState = if (hasPhonePerm) {
                val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
                @Suppress("DEPRECATION")
                tm?.callState ?: TelephonyManager.CALL_STATE_IDLE
            } else {
                TelephonyManager.CALL_STATE_IDLE
            }
            isCallOngoingOrRinging(callState, audioMode)
        } catch (_: Exception) {
            false
        }
    }

    fun releaseLockdownForIncomingCall() {
        val current = _focusSession.value
        if (current.isRunning && current.isLockdownMode && current.releaseLockdownOnCall) {
            _focusSession.value = current.copy(
                isLockdownMode = false,
                lockdownReleasedForCall = true,
                isLockdownCompleted = false
            )
        }
    }

    fun releaseLockdownForWhatsAppNotification() {
        val current = _focusSession.value
        if (current.isRunning && current.isLockdownMode && current.releaseLockdownOnWhatsApp) {
            _focusSession.value = current.copy(
                isLockdownMode = false,
                lockdownReleasedForWhatsApp = true,
                isLockdownCompleted = false
            )
        }
    }

    fun grantLockdownStudyAccess(
        targetPackage: String = CHATGPT_PACKAGE,
        nowElapsedMs: Long = android.os.SystemClock.elapsedRealtime()
    ) {
        val current = _focusSession.value
        if (current.isRunning && current.isLockdownMode) {
            hasEnteredLockdownStudyApp = false
            studyPassGraceUntilElapsedMs = nowElapsedMs + 2500L
            _focusSession.value = current.copy(lockdownStudyPackage = targetPackage)
        }
    }

    fun clearLockdownStudyAccess() {
        hasEnteredLockdownStudyApp = false
        studyPassGraceUntilElapsedMs = 0L
        val current = _focusSession.value
        if (current.lockdownStudyPackage != null) {
            _focusSession.value = current.copy(lockdownStudyPackage = null)
        }
    }

    fun shouldAllowPackageInLockdown(
        pkg: String,
        isWindowStateChange: Boolean,
        nowElapsedMs: Long = android.os.SystemClock.elapsedRealtime()
    ): Boolean {
        val session = _focusSession.value
        val allowedPkg = session.lockdownStudyPackage ?: return false
        if (pkg == allowedPkg) {
            hasEnteredLockdownStudyApp = true
            return true
        }
        // Wait briefly during initial launch transition if user hasn't entered ChatGPT yet
        if (!hasEnteredLockdownStudyApp && nowElapsedMs < studyPassGraceUntilElapsedMs) {
            return true
        }
        // Once ChatGPT was entered (or launch grace elapsed), any foreground switch away locks back
        if (isWindowStateChange || hasEnteredLockdownStudyApp || nowElapsedMs >= studyPassGraceUntilElapsedMs) {
            clearLockdownStudyAccess()
        }
        return false
    }

    fun reEnableLockdownMode() {
        hasEnteredLockdownStudyApp = false
        studyPassGraceUntilElapsedMs = 0L
        val current = _focusSession.value
        if (current.isRunning && !current.isLockdownMode) {
            _focusSession.value = current.copy(
                isLockdownMode = true,
                lockdownReleasedForCall = false,
                lockdownReleasedForWhatsApp = false,
                lockdownStudyPackage = null
            )
        } else if (current.lockdownStudyPackage != null) {
            _focusSession.value = current.copy(lockdownStudyPackage = null)
        }
    }

    private fun completeFocusStintNaturally(session: FocusSession) {
        hasEnteredLockdownStudyApp = false
        studyPassGraceUntilElapsedMs = 0L
        val multiplier = _focusProgress.value.currentIntensity.focusMultiplier
        val pts = (session.durationMinutes * 1.5f * multiplier).toInt().coerceAtLeast(15)
        awardFocusPoints(pts, "Focus Session Completed (${session.durationMinutes} min)", "SESSION")
        val now = System.currentTimeMillis()
        recordFocusHistoryEntry(
            FocusTimerHistoryEntry(
                id = "FH_${now}_${_focusHistory.value.size + 1}",
                startedAtMillis = if (session.startedAtMillis > 0L) session.startedAtMillis else (now - session.totalSeconds * 1000L),
                endedAtMillis = now,
                intendedDurationSeconds = session.totalSeconds,
                actualDurationSeconds = session.totalSeconds,
                modeTitle = session.mode.title,
                isLockdownMode = session.isLockdownMode,
                completedNaturally = true,
                earnedPoints = pts
            )
        )
        _focusSession.value = session.copy(
            isRunning = false,
            isPaused = false,
            remainingSeconds = 0,
            lockdownStudyPackage = null,
            isLockdownCompleted = session.isLockdownMode,
            lastEarnedPoints = pts
        )
        WearablePhoneSyncManager.scheduleSync(context, debounceMs = 0L)
    }

    fun acknowledgeLockdownCompletion() {
        hasEnteredLockdownStudyApp = false
        studyPassGraceUntilElapsedMs = 0L
        val current = _focusSession.value
        if (current.isLockdownCompleted || !current.isRunning) {
            _focusSession.value = FocusSession(emergencySnoozePassesRemaining = _focusProgress.value.emergencySnoozePasses)
            WearablePhoneSyncManager.scheduleSync(context)
        }
    }

    fun pauseFocusSession() {
        tickerJob?.cancel()
        tickerJob = null
        val s = _focusSession.value
        if (s.isRunning && !s.isPaused) {
            val millisLeft = s.stintEndTimeMillis - System.currentTimeMillis()
            val secsLeft = ((millisLeft + 999L) / 1000L).toInt().coerceAtLeast(0)
            _focusSession.value = s.copy(isPaused = true, remainingSeconds = secsLeft)
            WearablePhoneSyncManager.scheduleSync(context, debounceMs = 0L)
        }
    }

    fun resumeFocusSession() {
        val s = _focusSession.value
        if (s.isRunning && s.isPaused) {
            val newEnd = System.currentTimeMillis() + s.remainingSeconds * 1000L
            lastCallPollMillis = 0L
            lastWhatsAppPollMillis = 0L
            _focusSession.value = s.copy(isPaused = false, stintEndTimeMillis = newEnd)
            _isScreenInteractive.value = queryDeviceInteractive()
            startTicker()
            WearablePhoneSyncManager.scheduleSync(context, debounceMs = 0L)
        }
    }

    fun stopFocusSession() {
        hasEnteredLockdownStudyApp = false
        studyPassGraceUntilElapsedMs = 0L
        tickerJob?.cancel()
        tickerJob = null
        val s = _focusSession.value
        if (s.isRunning) {
            val now = System.currentTimeMillis()
            val liveRemainingSecs = if (s.isPaused) {
                s.remainingSeconds
            } else {
                val millisLeft = (s.stintEndTimeMillis - now).coerceAtLeast(0L)
                (millisLeft / 1000L).toInt().coerceIn(0, s.totalSeconds)
            }
            val elapsedByRemaining = (s.totalSeconds - liveRemainingSecs).coerceIn(0, s.totalSeconds)
            val elapsedByClock = if (s.startedAtMillis > 0L) {
                ((now - s.startedAtMillis) / 1000L).toInt().coerceIn(0, s.totalSeconds)
            } else {
                0
            }
            val actualSeconds = maxOf(elapsedByRemaining, elapsedByClock)
            val completedMinutes = actualSeconds / 60
            var earnedPts = 0
            if (completedMinutes >= 1) {
                earnedPts = (completedMinutes * 1.5f * _focusProgress.value.currentIntensity.focusMultiplier).toInt().coerceAtLeast(5)
                awardFocusPoints(earnedPts, "Focus Session ($completedMinutes min)", "SESSION")
            }
            recordFocusHistoryEntry(
                FocusTimerHistoryEntry(
                    id = "FH_${now}_${_focusHistory.value.size + 1}",
                    startedAtMillis = if (s.startedAtMillis > 0L) s.startedAtMillis else now,
                    endedAtMillis = now,
                    intendedDurationSeconds = s.totalSeconds,
                    actualDurationSeconds = actualSeconds,
                    modeTitle = s.mode.title,
                    isLockdownMode = s.isLockdownMode || s.lockdownReleasedForCall || s.lockdownReleasedForWhatsApp,
                    completedNaturally = false,
                    earnedPoints = earnedPts
                )
            )
        }
        _focusSession.value = FocusSession(
            emergencySnoozePassesRemaining = _focusProgress.value.emergencySnoozePasses
        )
        WearablePhoneSyncManager.scheduleSync(context, debounceMs = 0L)
    }

    fun toggleHistorySortOrder() {
        _historySortOrder.value = when (_historySortOrder.value) {
            HistoryDateSortOrder.NEWEST_FIRST -> HistoryDateSortOrder.OLDEST_FIRST
            HistoryDateSortOrder.OLDEST_FIRST -> HistoryDateSortOrder.NEWEST_FIRST
        }
    }

    fun setHistorySortOrder(order: HistoryDateSortOrder) {
        _historySortOrder.value = order
    }

    fun recordFocusHistoryEntry(entry: FocusTimerHistoryEntry) {
        val updated = _focusHistory.value + entry
        _focusHistory.value = updated
        saveFocusHistoryToPrefs(updated)
        syncStreakFromFocusHistory()
    }

    fun clearFocusHistory() {
        _focusHistory.value = emptyList()
        saveFocusHistoryToPrefs(emptyList())
        syncStreakFromFocusHistory()
    }

    private fun loadFocusHistoryFromPrefs() {
        try {
            val prefs = context.getSharedPreferences("apex_focus_history_prefs", Context.MODE_PRIVATE)
            val raw = prefs.getString("history_json", null) ?: return
            val arr = JSONArray(raw)
            val parsed = mutableListOf<FocusTimerHistoryEntry>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                parsed.add(
                    FocusTimerHistoryEntry(
                        id = obj.optString("id", "FH_$i"),
                        startedAtMillis = obj.optLong("startedAtMillis", 0L),
                        endedAtMillis = obj.optLong("endedAtMillis", 0L),
                        intendedDurationSeconds = obj.optInt("intendedDurationSeconds", 0),
                        actualDurationSeconds = obj.optInt("actualDurationSeconds", 0),
                        modeTitle = obj.optString("modeTitle", "Deep Work"),
                        isLockdownMode = obj.optBoolean("isLockdownMode", false),
                        completedNaturally = obj.optBoolean("completedNaturally", false),
                        earnedPoints = obj.optInt("earnedPoints", 0)
                    )
                )
            }
            _focusHistory.value = parsed
        } catch (_: Exception) {
        }
    }

    private fun saveFocusHistoryToPrefs(entries: List<FocusTimerHistoryEntry>) {
        try {
            val arr = JSONArray()
            for (entry in entries) {
                arr.put(
                    JSONObject().apply {
                        put("id", entry.id)
                        put("startedAtMillis", entry.startedAtMillis)
                        put("endedAtMillis", entry.endedAtMillis)
                        put("intendedDurationSeconds", entry.intendedDurationSeconds)
                        put("actualDurationSeconds", entry.actualDurationSeconds)
                        put("modeTitle", entry.modeTitle)
                        put("isLockdownMode", entry.isLockdownMode)
                        put("completedNaturally", entry.completedNaturally)
                        put("earnedPoints", entry.earnedPoints)
                    }
                )
            }
            context.getSharedPreferences("apex_focus_history_prefs", Context.MODE_PRIVATE)
                .edit()
                .putString("history_json", arr.toString())
                .apply()
        } catch (_: Exception) {
        }
    }

    private fun loadIngestedWatchIdsFromPrefs() {
        try {
            val prefs = context.getSharedPreferences("apex_focus_history_prefs", Context.MODE_PRIVATE)
            val raw = prefs.getString("ingested_watch_ids_json", null) ?: return
            val arr = JSONArray(raw)
            val parsed = mutableSetOf<String>()
            for (i in 0 until arr.length()) {
                val sid = arr.optString(i, "").trim()
                if (sid.isNotEmpty()) parsed.add(sid)
            }
            _ingestedWatchSessionIds.value = parsed
        } catch (_: Exception) {
        }
    }

    private fun saveIngestedWatchIdsToPrefs(ids: Set<String>) {
        try {
            val arr = JSONArray()
            ids.toList().takeLast(200).forEach { arr.put(it) }
            context.getSharedPreferences("apex_focus_history_prefs", Context.MODE_PRIVATE)
                .edit()
                .putString("ingested_watch_ids_json", arr.toString())
                .apply()
        } catch (_: Exception) {
        }
    }

    fun ingestWatchSyncPayload(
        rawPayloadJson: String,
        nowMillis: Long = System.currentTimeMillis()
    ): List<String> {
        val obj = try {
            JSONObject(rawPayloadJson)
        } catch (_: Throwable) {
            return _ingestedWatchSessionIds.value.toList()
        }

        ensureDailyRollover(nowMillis)
        val incomingArr = obj.optJSONArray("completedSessions")
        val existingHistory = _focusHistory.value
        val existingIds = _ingestedWatchSessionIds.value.toMutableSet()
        val newEntries = mutableListOf<FocusTimerHistoryEntry>()

        if (incomingArr != null) {
            for (i in 0 until incomingArr.length()) {
                val item = incomingArr.optJSONObject(i) ?: continue
                val id = item.optString("id", "").trim()
                val ended = item.optLong("endedAtMillis", 0L)
                val startedRaw = item.optLong("startedAtMillis", 0L)
                if (id.isEmpty() || ended <= 0L) continue
                val started = if (startedRaw > 0L) startedRaw else ended

                val alreadyKnownId = id in existingIds || existingHistory.any { it.id == id }
                if (alreadyKnownId) {
                    existingIds.add(id)
                    continue
                }

                val overlapsExisting = (existingHistory + newEntries).any { existing ->
                    kotlin.math.abs(existing.startedAtMillis - started) <= 20_000L &&
                        kotlin.math.abs(existing.endedAtMillis - ended) <= 20_000L
                }
                if (overlapsExisting) {
                    existingIds.add(id)
                    continue
                }

                val intendedSecs = item.optInt("intendedDurationSeconds", 1500).coerceAtLeast(1)
                val actualSecs = item.optInt("actualDurationSeconds", 0).coerceAtLeast(0)
                val rawMode = item.optString("modeTitle", "Pomodoro").ifBlank { "Pomodoro" }
                val modeTitle = if (rawMode.contains("Watch", ignoreCase = true)) {
                    rawMode
                } else {
                    "$rawMode (Watch)"
                }
                val isLockdown = item.optBoolean("isLockdownMode", true)
                val completedNaturally = item.optBoolean("completedNaturally", true)
                val earnedPoints = item.optInt("earnedPoints", 0).coerceAtLeast(0)

                val entry = FocusTimerHistoryEntry(
                    id = id,
                    startedAtMillis = started,
                    endedAtMillis = ended,
                    intendedDurationSeconds = intendedSecs,
                    actualDurationSeconds = actualSecs,
                    modeTitle = modeTitle,
                    isLockdownMode = isLockdown,
                    completedNaturally = completedNaturally,
                    earnedPoints = earnedPoints
                )
                newEntries.add(entry)
                existingIds.add(id)

                if (earnedPoints > 0) {
                    val mins = (actualSecs / 60).coerceAtLeast(1)
                    val isSessionToday = currentLocalDateKey(ended) == currentLocalDateKey(nowMillis)
                    if (isSessionToday) {
                        awardFocusPoints(
                            points = earnedPoints,
                            reason = "Watch $rawMode ($mins min)",
                            category = "SESSION",
                            nowMillis = nowMillis
                        )
                    } else {
                        val cur = _focusProgress.value
                        val newCareer = (cur.careerPoints + earnedPoints).coerceAtLeast(0)
                        val evt = FocusPointEvent(
                            id = "EVT_${ended}_${id}",
                            timestamp = ended,
                            pointsDelta = earnedPoints,
                            reason = "Watch $rawMode ($mins min)",
                            category = "SESSION"
                        )
                        val updatedProg = cur.copy(
                            careerPoints = newCareer,
                            milestones = cur.milestones.map { m ->
                                val unlocked = when (m.id) {
                                    "M1" -> true
                                    "M3" -> m.isUnlocked || newCareer >= 250
                                    "M4" -> m.isUnlocked || newCareer >= 1500
                                    else -> m.isUnlocked
                                }
                                m.copy(isUnlocked = unlocked)
                            },
                            recentPointEvents = (listOf(evt) + cur.recentPointEvents).take(10)
                        )
                        _focusProgress.value = updatedProg
                        saveFocusProgressToPrefs(updatedProg, nowMillis)
                    }
                }
            }
        }

        if (newEntries.isNotEmpty()) {
            val mergedHistory = (_focusHistory.value + newEntries)
                .distinctBy { it.id }
                .sortedBy { it.startedAtMillis }
            _focusHistory.value = mergedHistory
            saveFocusHistoryToPrefs(mergedHistory)
            syncStreakFromFocusHistory(nowMillis)
        }

        val watchCheckInTs = obj.optLong("lastCheckInTimestamp", 0L)
        if (watchCheckInTs > 0L) {
            val checkInKey = currentLocalDateKey(watchCheckInTs)
            val todayKey = currentLocalDateKey(nowMillis)
            if (checkInKey == todayKey && !_focusProgress.value.hasClaimedDailyCheckInToday(nowMillis)) {
                awardFocusPoints(30, "Watch Daily Check-In Completed", "STREAK", watchCheckInTs)
                val updatedProgress = _focusProgress.value.copy(
                    lastCheckInTimestamp = watchCheckInTs,
                    dailyResetDateKey = todayKey
                )
                _focusProgress.value = updatedProgress
                saveFocusProgressToPrefs(updatedProgress, nowMillis)
            }
        }

        _ingestedWatchSessionIds.value = existingIds
        saveIngestedWatchIdsToPrefs(existingIds)
        WearablePhoneSyncManager.scheduleSync(context, debounceMs = 0L)
        return existingIds.toList()
    }

    fun recordDistractingAppOpen(
        packageName: String,
        appName: String,
        categoryLabel: String,
        usageSecondsDelta: Int = 0,
        eventTimeMillis: Long = System.currentTimeMillis()
    ) {
        val prevEvent = lastAppOpenEventMillis[packageName] ?: 0L
        if (usageSecondsDelta == 0 && (eventTimeMillis - prevEvent) in 0L..2500L) {
            return
        }
        lastAppOpenEventMillis[packageName] = eventTimeMillis

        val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(eventTimeMillis))
        val current = _distractingAppUsageHistory.value.toMutableList()
        val idx = current.indexOfFirst { it.dateKey == dateKey && it.packageName == packageName }
        if (idx >= 0) {
            val existing = current[idx]
            current[idx] = existing.copy(
                openCount = existing.openCount + 1,
                usageSeconds = existing.usageSeconds + usageSecondsDelta.coerceAtLeast(0),
                timestampMillis = maxOf(existing.timestampMillis, eventTimeMillis)
            )
        } else {
            current.add(
                DistractingAppDailyUsage(
                    id = "OPEN_${dateKey}_$packageName",
                    dateKey = dateKey,
                    timestampMillis = eventTimeMillis,
                    packageName = packageName,
                    appName = appName,
                    categoryLabel = categoryLabel,
                    openCount = 1,
                    usageSeconds = usageSecondsDelta.coerceAtLeast(0)
                )
            )
        }
        _distractingAppUsageHistory.value = current
        saveDistractingUsageToPrefs(current)
    }

    fun upsertDistractingAppUsage(entry: DistractingAppDailyUsage) {
        val current = _distractingAppUsageHistory.value.toMutableList()
        val idx = current.indexOfFirst { it.dateKey == entry.dateKey && it.packageName == entry.packageName }
        if (idx >= 0) {
            current[idx] = entry
        } else {
            current.add(entry)
        }
        _distractingAppUsageHistory.value = current
        saveDistractingUsageToPrefs(current)
    }

    fun clearDistractingAppUsage() {
        lastAppOpenEventMillis.clear()
        _distractingAppUsageHistory.value = emptyList()
        saveDistractingUsageToPrefs(emptyList())
    }

    fun upsertDailyScreenTime(entry: DailyDeviceScreenTimeEntry) {
        mergeDailyScreenTimeEntries(listOf(entry), 0)
    }

    fun clearDailyScreenTimeHistory() {
        _dailyScreenTimeHistory.value = emptyList()
        saveDailyScreenTimeToPrefs(emptyList())
    }

    fun upsertAllAppDailyUsage(entry: AppScreenTimeDailyEntry) {
        mergeAllAppDailyUsageEntries(listOf(entry))
    }

    fun clearAllAppDailyUsage() {
        _allAppDailyUsageHistory.value = emptyList()
        saveAllAppDailyUsageToPrefs(emptyList())
    }

    private fun mergeAllAppDailyUsageEntries(incomingEntries: List<AppScreenTimeDailyEntry>) {
        if (incomingEntries.isEmpty()) return
        val mergedByKey = linkedMapOf<Pair<String, String>, AppScreenTimeDailyEntry>()
        for (existing in _allAppDailyUsageHistory.value) {
            if (existing.dateKey.isNotBlank() && existing.packageName.isNotBlank()) {
                mergedByKey[existing.dateKey to existing.packageName] = existing
            }
        }
        for (incoming in incomingEntries) {
            if (incoming.dateKey.isBlank() || incoming.packageName.isBlank()) continue
            val key = incoming.dateKey to incoming.packageName
            val prev = mergedByKey[key]
            mergedByKey[key] = if (prev != null) {
                incoming.copy(
                    usageSeconds = maxOf(prev.usageSeconds, incoming.usageSeconds.coerceAtLeast(0)),
                    openCount = maxOf(prev.openCount, incoming.openCount.coerceAtLeast(0)),
                    timestampMillis = maxOf(prev.timestampMillis, incoming.timestampMillis)
                )
            } else {
                incoming
            }
        }

        val cutoffDateKey = java.time.LocalDate.now().minusDays(90L).toString()
        val updated = mergedByKey.values
            .filter { it.dateKey >= cutoffDateKey }
            .sortedWith(
                compareByDescending<AppScreenTimeDailyEntry> { it.dateKey }
                    .thenByDescending { it.usageSeconds }
            )
        if (updated != _allAppDailyUsageHistory.value) {
            _allAppDailyUsageHistory.value = updated
            saveAllAppDailyUsageToPrefs(updated)
        }
    }

    private fun loadAllAppDailyUsageFromPrefs() {
        try {
            val prefs = context.getSharedPreferences("apex_all_app_usage_prefs", Context.MODE_PRIVATE)
            val raw = prefs.getString("all_app_usage_json", null) ?: return
            val arr = JSONArray(raw)
            val parsed = mutableListOf<AppScreenTimeDailyEntry>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val dateKey = obj.optString("dateKey", "")
                val pkg = obj.optString("packageName", "")
                if (dateKey.isNotEmpty() && pkg.isNotEmpty()) {
                    val catName = obj.optString("category", AppCategory.UTILITY.name)
                    val category = AppCategory.values().firstOrNull { it.name == catName }
                        ?: AppCategory.UTILITY
                    parsed.add(
                        AppScreenTimeDailyEntry(
                            dateKey = dateKey,
                            timestampMillis = obj.optLong("timestampMillis", 0L),
                            packageName = pkg,
                            appName = obj.optString("appName", pkg),
                            category = category,
                            usageSeconds = obj.optInt("usageSeconds", 0).coerceAtLeast(0),
                            openCount = obj.optInt("openCount", 0).coerceAtLeast(0)
                        )
                    )
                }
            }
            _allAppDailyUsageHistory.value = parsed
        } catch (_: Exception) {
        }
    }

    private fun saveAllAppDailyUsageToPrefs(entries: List<AppScreenTimeDailyEntry>) {
        try {
            val arr = JSONArray()
            for (entry in entries.take(1500)) {
                arr.put(
                    JSONObject().apply {
                        put("dateKey", entry.dateKey)
                        put("timestampMillis", entry.timestampMillis)
                        put("packageName", entry.packageName)
                        put("appName", entry.appName)
                        put("category", entry.category.name)
                        put("usageSeconds", entry.usageSeconds)
                        put("openCount", entry.openCount)
                    }
                )
            }
            context.getSharedPreferences("apex_all_app_usage_prefs", Context.MODE_PRIVATE)
                .edit()
                .putString("all_app_usage_json", arr.toString())
                .apply()
        } catch (_: Exception) {
        }
    }

    fun setWeeklyScreenTimeGoal(
        weeklyBudgetMinutes: Int,
        alertAt80Percent: Boolean = _weeklyScreenTimeGoal.value.alertAt80Percent,
        alertAt100Percent: Boolean = _weeklyScreenTimeGoal.value.alertAt100Percent
    ) {
        val current = _weeklyScreenTimeGoal.value
        val updated = current.copy(
            weeklyBudgetMinutes = weeklyBudgetMinutes.coerceIn(60, 10080),
            alertAt80Percent = alertAt80Percent,
            alertAt100Percent = alertAt100Percent
        )
        _weeklyScreenTimeGoal.value = updated
        saveWeeklyGoalToPrefs(updated)
        evaluateWeeklyScreenTimeBudgetAlert()
        WearablePhoneSyncManager.scheduleSync(context)
    }

    fun evaluateWeeklyScreenTimeBudgetAlert(
        nowMillis: Long = System.currentTimeMillis()
    ): WeeklyBudgetAlertThreshold {
        val goal = _weeklyScreenTimeGoal.value
        val progress = computeWeeklyBudgetProgress(
            dailyScreenTimeEntries = _dailyScreenTimeHistory.value,
            distractingUsage = _distractingAppUsageHistory.value,
            todayTotalScreenTimeMinutes = _stats.value.totalScreenTimeMinutes,
            goal = goal,
            nowMillis = nowMillis
        )
        val weekKey = progress.weekStartKey
        val notifStatus = OreoCompat.checkAllPermissions(context)
        if (!notifStatus.hasNotificationPermission) {
            return WeeklyBudgetAlertThreshold.NONE
        }

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return WeeklyBudgetAlertThreshold.NONE

        return when {
            progress.thresholdReached == WeeklyBudgetAlertThreshold.EXCEEDED_100 &&
                goal.alertAt100Percent &&
                goal.lastAlerted100WeekKey != weekKey -> {
                val updated = goal.copy(
                    lastAlerted100WeekKey = weekKey,
                    lastAlerted80WeekKey = if (goal.lastAlerted80WeekKey.isBlank()) weekKey else goal.lastAlerted80WeekKey
                )
                _weeklyScreenTimeGoal.value = updated
                saveWeeklyGoalToPrefs(updated)

                val notification = NotificationCompat.Builder(context, OreoCompat.CHANNEL_ALERTS)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle("Weekly Screen Time Budget Reached")
                    .setContentText(
                        "You have reached ${formatSummaryMinutes(progress.usedSeconds)} of your ${formatSummaryMinutes(progress.budgetSeconds)} weekly goal."
                    )
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)
                    .build()
                try {
                    notificationManager.notify(4109, notification)
                } catch (_: Exception) {
                }
                WeeklyBudgetAlertThreshold.EXCEEDED_100
            }

            progress.thresholdReached == WeeklyBudgetAlertThreshold.APPROACHING_80 &&
                goal.alertAt80Percent &&
                goal.lastAlerted80WeekKey != weekKey -> {
                val updated = goal.copy(lastAlerted80WeekKey = weekKey)
                _weeklyScreenTimeGoal.value = updated
                saveWeeklyGoalToPrefs(updated)

                val notification = NotificationCompat.Builder(context, OreoCompat.CHANNEL_ALERTS)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle("80% of Weekly Screen Time Used")
                    .setContentText(
                        "${formatSummaryMinutes(progress.remainingSeconds)} left in this week's ${formatSummaryMinutes(progress.budgetSeconds)} screen time budget."
                    )
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)
                    .build()
                try {
                    notificationManager.notify(4108, notification)
                } catch (_: Exception) {
                }
                WeeklyBudgetAlertThreshold.APPROACHING_80
            }

            else -> WeeklyBudgetAlertThreshold.NONE
        }
    }

    private fun loadWeeklyGoalFromPrefs() {
        try {
            val prefs = context.getSharedPreferences("apex_weekly_goal_prefs", Context.MODE_PRIVATE)
            _weeklyScreenTimeGoal.value = WeeklyScreenTimeGoal(
                weeklyBudgetMinutes = prefs.getInt("weeklyBudgetMinutes", 1680).coerceIn(60, 10080),
                alertAt80Percent = prefs.getBoolean("alertAt80Percent", true),
                alertAt100Percent = prefs.getBoolean("alertAt100Percent", true),
                lastAlerted80WeekKey = prefs.getString("lastAlerted80WeekKey", "") ?: "",
                lastAlerted100WeekKey = prefs.getString("lastAlerted100WeekKey", "") ?: ""
            )
        } catch (_: Exception) {
        }
    }

    private fun saveWeeklyGoalToPrefs(goal: WeeklyScreenTimeGoal) {
        try {
            context.getSharedPreferences("apex_weekly_goal_prefs", Context.MODE_PRIVATE)
                .edit()
                .putInt("weeklyBudgetMinutes", goal.safeBudgetMinutes)
                .putBoolean("alertAt80Percent", goal.alertAt80Percent)
                .putBoolean("alertAt100Percent", goal.alertAt100Percent)
                .putString("lastAlerted80WeekKey", goal.lastAlerted80WeekKey)
                .putString("lastAlerted100WeekKey", goal.lastAlerted100WeekKey)
                .apply()
        } catch (_: Exception) {
        }
    }

    fun completeOnboarding(initialWeeklyGoalMinutes: Int = _weeklyScreenTimeGoal.value.safeBudgetMinutes) {
        val safeMinutes = initialWeeklyGoalMinutes.coerceIn(60, 10080)
        val updatedState = OnboardingState(
            hasCompletedOnboarding = true,
            initialWeeklyGoalMinutes = safeMinutes
        )
        _onboardingState.value = updatedState
        _isOnboardingDialogOpen.value = false
        saveOnboardingToPrefs(updatedState)
        setWeeklyScreenTimeGoal(weeklyBudgetMinutes = safeMinutes)
    }

    fun reopenOnboarding() {
        refreshPermissions()
        _isOnboardingDialogOpen.value = true
    }

    fun dismissOnboarding() {
        completeOnboarding(_weeklyScreenTimeGoal.value.safeBudgetMinutes)
    }

    private fun loadOnboardingFromPrefs() {
        try {
            val prefs = context.getSharedPreferences("apex_onboarding_prefs", Context.MODE_PRIVATE)
            _onboardingState.value = OnboardingState(
                hasCompletedOnboarding = prefs.getBoolean("hasCompletedOnboarding", false),
                initialWeeklyGoalMinutes = prefs.getInt("initialWeeklyGoalMinutes", 1680).coerceIn(60, 10080)
            )
        } catch (_: Exception) {
        }
    }

    private fun saveOnboardingToPrefs(state: OnboardingState) {
        try {
            context.getSharedPreferences("apex_onboarding_prefs", Context.MODE_PRIVATE)
                .edit()
                .putBoolean("hasCompletedOnboarding", state.hasCompletedOnboarding)
                .putInt("initialWeeklyGoalMinutes", state.initialWeeklyGoalMinutes)
                .commit()
        } catch (_: Exception) {
        }
    }

    fun applyCloudRestore(payload: CloudRestorePayload) {
        val profile = payload.profile
        if (profile != null) {
            setWeeklyScreenTimeGoal(
                weeklyBudgetMinutes = profile.weeklyBudgetMinutes,
                alertAt80Percent = profile.alertAt80Percent,
                alertAt100Percent = profile.alertAt100Percent
            )
            setDailyFocusGoalMinutes(profile.dailyFocusGoalMinutes)
            val currentProgress = _focusProgress.value
            val restoredCareer = maxOf(currentProgress.careerPoints, profile.careerPoints.coerceAtLeast(0))
            val restoredStreak = maxOf(currentProgress.consecutiveDayStreak, profile.currentStreakDays.coerceAtLeast(0))
            if (restoredCareer != currentProgress.careerPoints || restoredStreak != currentProgress.consecutiveDayStreak) {
                val updatedProgress = currentProgress.copy(
                    careerPoints = restoredCareer,
                    consecutiveDayStreak = restoredStreak
                )
                _focusProgress.value = updatedProgress
                saveFocusProgressToPrefs(updatedProgress)
            }
        }
        if (payload.dailyEntries.isNotEmpty()) {
            mergeDailyScreenTimeEntries(payload.dailyEntries, _stats.value.totalScreenTimeMinutes)
        }
        if (payload.routines.isNotEmpty()) {
            hasUserCustomizedRoutines = true
            val existingById = _routines.value.associateBy { it.id }.toMutableMap()
            for (restored in payload.routines) {
                existingById[restored.id] = restored
            }
            val mergedRoutines = existingById.values.toList()
            _routines.value = mergedRoutines
            saveRoutinesToPrefs(mergedRoutines)
        }
        if (payload.focusSessions.isNotEmpty()) {
            val existingHistory = _focusHistory.value
            val updatedIngested = _ingestedWatchSessionIds.value.toMutableSet()
            val addedEntries = mutableListOf<FocusTimerHistoryEntry>()
            for (restored in payload.focusSessions) {
                val idMatch = existingHistory.any { it.id == restored.id } || restored.id in updatedIngested
                val timeOverlap = (existingHistory + addedEntries).any { existing ->
                    kotlin.math.abs(existing.startedAtMillis - restored.startedAtMillis) <= 20_000L &&
                        kotlin.math.abs(existing.endedAtMillis - restored.endedAtMillis) <= 20_000L
                }
                if (restored.modeTitle.contains("Watch", ignoreCase = true) || restored.id.startsWith("WFH_")) {
                    updatedIngested.add(restored.id)
                }
                if (!idMatch && !timeOverlap) {
                    addedEntries.add(restored)
                }
            }
            if (addedEntries.isNotEmpty()) {
                val mergedHistory = (existingHistory + addedEntries)
                    .distinctBy { it.id }
                    .sortedBy { it.startedAtMillis }
                _focusHistory.value = mergedHistory
                saveFocusHistoryToPrefs(mergedHistory)
            }
            if (updatedIngested != _ingestedWatchSessionIds.value) {
                _ingestedWatchSessionIds.value = updatedIngested
                saveIngestedWatchIdsToPrefs(updatedIngested)
            }
            syncStreakFromFocusHistory()
        }
        WearablePhoneSyncManager.scheduleSync(context, debounceMs = 0L)
    }

    private fun loadDailyScreenTimeFromPrefs() {
        try {
            val prefs = context.getSharedPreferences("apex_daily_screentime_prefs", Context.MODE_PRIVATE)
            val raw = prefs.getString("daily_screentime_json", null) ?: return
            val arr = JSONArray(raw)
            val parsed = mutableListOf<DailyDeviceScreenTimeEntry>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val dateKey = obj.optString("dateKey", "")
                if (dateKey.isNotEmpty()) {
                    parsed.add(
                        DailyDeviceScreenTimeEntry(
                            dateKey = dateKey,
                            timestampMillis = obj.optLong("timestampMillis", 0L),
                            totalScreenTimeSeconds = obj.optInt("totalScreenTimeSeconds", 0).coerceAtLeast(0)
                        )
                    )
                }
            }
            _dailyScreenTimeHistory.value = parsed
        } catch (_: Exception) {
        }
    }

    private fun saveDailyScreenTimeToPrefs(entries: List<DailyDeviceScreenTimeEntry>) {
        try {
            val arr = JSONArray()
            for (entry in entries.take(90)) {
                arr.put(
                    JSONObject().apply {
                        put("dateKey", entry.dateKey)
                        put("timestampMillis", entry.timestampMillis)
                        put("totalScreenTimeSeconds", entry.totalScreenTimeSeconds)
                    }
                )
            }
            context.getSharedPreferences("apex_daily_screentime_prefs", Context.MODE_PRIVATE)
                .edit()
                .putString("daily_screentime_json", arr.toString())
                .apply()
        } catch (_: Exception) {
        }
    }

    private fun loadDistractingUsageFromPrefs() {
        try {
            val prefs = context.getSharedPreferences("apex_app_usage_history_prefs", Context.MODE_PRIVATE)
            val raw = prefs.getString("usage_json", null) ?: return
            val arr = JSONArray(raw)
            val parsed = mutableListOf<DistractingAppDailyUsage>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                parsed.add(
                    DistractingAppDailyUsage(
                        id = obj.optString("id", "OPEN_$i"),
                        dateKey = obj.optString("dateKey", ""),
                        timestampMillis = obj.optLong("timestampMillis", 0L),
                        packageName = obj.optString("packageName", ""),
                        appName = obj.optString("appName", ""),
                        categoryLabel = obj.optString("categoryLabel", "Social"),
                        openCount = obj.optInt("openCount", 0),
                        usageSeconds = obj.optInt("usageSeconds", 0)
                    )
                )
            }
            _distractingAppUsageHistory.value = parsed
        } catch (_: Exception) {
        }
    }

    private fun saveDistractingUsageToPrefs(entries: List<DistractingAppDailyUsage>) {
        try {
            val arr = JSONArray()
            for (entry in entries) {
                arr.put(
                    JSONObject().apply {
                        put("id", entry.id)
                        put("dateKey", entry.dateKey)
                        put("timestampMillis", entry.timestampMillis)
                        put("packageName", entry.packageName)
                        put("appName", entry.appName)
                        put("categoryLabel", entry.categoryLabel)
                        put("openCount", entry.openCount)
                        put("usageSeconds", entry.usageSeconds)
                    }
                )
            }
            context.getSharedPreferences("apex_app_usage_history_prefs", Context.MODE_PRIVATE)
                .edit()
                .putString("usage_json", arr.toString())
                .apply()
        } catch (_: Exception) {
        }
    }

    private fun getEnabledImePackages(): Set<String> {
        val elapsed = SystemClock.elapsedRealtime()
        if (lastImeRefreshElapsedMs > 0L && (elapsed - lastImeRefreshElapsedMs) < 30_000L) {
            return cachedImePackages
        }
        val pkgs = try {
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.enabledInputMethodList
                ?.mapNotNull { it.packageName }
                ?.toSet()
                ?: emptySet()
        } catch (_: Exception) {
            emptySet()
        }
        cachedImePackages = pkgs
        lastImeRefreshElapsedMs = elapsed
        return pkgs
    }

    fun isTransientOverlayOrImePackage(pkg: String?): Boolean {
        if (pkg.isNullOrBlank()) return true
        if (pkg == context.packageName) return true
        if (pkg == "android" || pkg == "com.android.systemui") return true
        if (pkg.contains("permissioncontroller", ignoreCase = true) ||
            pkg == "com.android.packageinstaller" ||
            pkg == "com.google.android.packageinstaller"
        ) {
            return true
        }
        if (pkg in getEnabledImePackages()) return true
        return false
    }

    fun onForegroundAppChanged(packageName: String?) {
        if (packageName != null &&
            packageName != context.packageName &&
            isTransientOverlayOrImePackage(packageName)
        ) {
            return
        }
        if (_currentForegroundPackage.value != packageName) {
            _currentForegroundPackage.value = packageName
        }
        checkExpiredBreaks()
    }

    fun reevaluateActiveForegroundApp(nowMillis: Long = System.currentTimeMillis()) {
        checkExpiredBreaks(nowMillis)
        val trackedForeground = _currentForegroundPackage.value
            ?.takeUnless { isTransientOverlayOrImePackage(it) && it != context.packageName }
        val fgPkg = trackedForeground ?: usageStatsHelper.getCurrentForegroundPackage()
            ?.takeUnless { isTransientOverlayOrImePackage(it) }
        if (fgPkg.isNullOrBlank() || fgPkg == context.packageName) return

        val app = appsByPackage[fgPkg] ?: knownBlockedApps[fgPkg] ?: return
        val isSnoozed = isAppSnoozed(fgPkg, nowMillis)
        val decision = AppBlockerEngine.evaluate(
            app = app,
            session = _focusSession.value,
            routines = _routines.value,
            isSnoozed = isSnoozed,
            isUnlockBypassed = isAppUnlockBypassed(fgPkg)
        )
        if (decision.shouldBlock) {
            val alreadyBlockingSameApp = _activeBlockDecision.value?.shouldBlock == true &&
                _simulatedForegroundApp.value?.packageName == fgPkg
            if (!alreadyBlockingSameApp) {
                recordShieldTriggered(fgPkg, nowMillis)
                _isTimeLimitReblock.value = app.isLimitExceeded
                _simulatedForegroundApp.value = app
                _activeBlockDecision.value = decision
                _launchExternalBlockerEvent.tryEmit(app)
            }
        }
    }

    fun syncBlockerActivityTarget(
        targetPackage: String?,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        checkExpiredBreaks(nowMillis)
        val pkg = targetPackage?.takeIf { it.isNotBlank() }
            ?: _simulatedForegroundApp.value?.packageName
            ?: return
        val app = appsByPackage[pkg]
            ?: _apps.value.firstOrNull { it.packageName == pkg }
            ?: knownBlockedApps[pkg]
            ?: _simulatedForegroundApp.value?.takeIf { it.packageName == pkg }
            ?: return
        val decision = AppBlockerEngine.evaluate(
            app = app,
            session = _focusSession.value,
            routines = _routines.value,
            isSnoozed = isAppSnoozed(pkg, nowMillis),
            isUnlockBypassed = isAppUnlockBypassed(pkg)
        )
        if (!decision.shouldBlock) {
            dismissSimulation()
            return
        }
        _isTimeLimitReblock.value = app.isLimitExceeded
        _simulatedForegroundApp.value = app
        _activeBlockDecision.value = decision
    }

    fun evaluateExternalAppLaunch(
        app: AppItem,
        nowMillis: Long = System.currentTimeMillis()
    ): BlockDecision {
        val rolledOver = ensureDailyRollover(nowMillis)
        checkExpiredBreaks(nowMillis)
        val resolvedApp = if (rolledOver) {
            getAppByPackage(app.packageName, nowMillis) ?: app.copy(usageMinutesToday = 0)
        } else {
            appsByPackage[app.packageName] ?: app
        }
        onForegroundAppChanged(resolvedApp.packageName)
        knownBlockedApps[resolvedApp.packageName] = resolvedApp
        val isSnoozed = isAppSnoozed(resolvedApp.packageName, nowMillis)
        val isBypassed = isAppUnlockBypassed(resolvedApp.packageName)
        if (resolvedApp.isDistracting && !isSnoozed && !isBypassed) {
            recordDistractingAppOpen(
                packageName = resolvedApp.packageName,
                appName = resolvedApp.appName,
                categoryLabel = resolvedApp.category.displayName,
                eventTimeMillis = nowMillis
            )
        }
        val decision = AppBlockerEngine.evaluate(
            app = resolvedApp,
            session = _focusSession.value,
            routines = _routines.value,
            isSnoozed = isSnoozed,
            isUnlockBypassed = isBypassed
        )
        if (decision.shouldBlock) {
            recordShieldTriggered(resolvedApp.packageName, nowMillis)
            _isTimeLimitReblock.value = resolvedApp.isLimitExceeded
            _simulatedForegroundApp.value = resolvedApp
            _activeBlockDecision.value = decision
        }
        return decision
    }

    fun simulateLaunchApp(
        app: AppItem,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val rolledOver = ensureDailyRollover(nowMillis)
        val resolvedApp = if (rolledOver) {
            getAppByPackage(app.packageName, nowMillis) ?: app.copy(usageMinutesToday = 0)
        } else {
            appsByPackage[app.packageName] ?: app
        }
        knownBlockedApps[resolvedApp.packageName] = resolvedApp
        val isBypassed = isAppUnlockBypassed(resolvedApp.packageName)
        if (resolvedApp.isDistracting && !isBypassed) {
            recordDistractingAppOpen(
                packageName = resolvedApp.packageName,
                appName = resolvedApp.appName,
                categoryLabel = resolvedApp.category.displayName,
                eventTimeMillis = nowMillis
            )
        }
        _isTimeLimitReblock.value = false
        _simulatedForegroundApp.value = resolvedApp
        val isSnoozed = isAppSnoozed(resolvedApp.packageName, nowMillis)
        val decision = AppBlockerEngine.evaluate(
            app = resolvedApp,
            session = _focusSession.value,
            routines = _routines.value,
            isSnoozed = isSnoozed,
            isUnlockBypassed = isBypassed
        )
        if (decision.shouldBlock) {
            recordShieldTriggered(resolvedApp.packageName, nowMillis)
        }
        _activeBlockDecision.value = decision
    }

    fun dismissSimulation() {
        _isTimeLimitReblock.value = false
        _simulatedForegroundApp.value = null
        _activeBlockDecision.value = null
    }

    fun getRequiredBreathingSeconds(packageName: String): Int {
        val unlocksToday = _appDailyUnlockCounts.value[packageName] ?: 0
        return ShieldPolicyRules.requiredBreathingSecondsForApp(unlocksToday)
    }

    fun getCooldownRemainingMillis(
        packageName: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val cooldownUntil = _appUnlockCooldowns.value[packageName] ?: return 0L
        val remaining = (cooldownUntil - nowMillis).coerceAtLeast(0L)
        if (remaining == 0L) {
            val map = _appUnlockCooldowns.value.toMutableMap()
            if (map.remove(packageName) != null) {
                _appUnlockCooldowns.value = map
            }
        }
        return remaining
    }

    fun recordShieldTriggered(
        packageName: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        ensureDailyRollover(nowMillis)
        val key = packageName ?: "__global__"
        val prev = lastShieldTriggerEventMillis[key] ?: 0L
        if ((nowMillis - prev) in 0L..2_500L) return
        lastShieldTriggerEventMillis[key] = nowMillis

        val updated = _focusProgress.value.copy(
            shieldsTriggeredToday = _focusProgress.value.shieldsTriggeredToday + 1
        )
        _focusProgress.value = updated
        saveFocusProgressToPrefs(updated, nowMillis)
    }

    fun recordTemptationResisted(
        appName: String? = null,
        bonusPoints: Int = ShieldPolicyRules.TEMPTATION_RESIST_BONUS_POINTS,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        ensureDailyRollover(nowMillis)
        val cur = _focusProgress.value
        val updatedCounts = cur.copy(
            temptationsResistedToday = cur.temptationsResistedToday + 1,
            lifetimeTemptationsResisted = cur.lifetimeTemptationsResisted + 1
        )
        _focusProgress.value = updatedCounts
        val label = if (!appName.isNullOrBlank()) {
            "Resisted $appName via App Shield"
        } else {
            "Stayed Focused Through App Shield"
        }
        awardFocusPoints(bonusPoints, label, "SHIELD", nowMillis)
    }

    fun grantTemporaryBreak(
        packageName: String,
        minutes: Int = 5,
        reason: String = "Quick Check",
        fromInAppSimulation: Boolean = false
    ) {
        val clampedMins = minutes.coerceIn(1, 180)
        val durationMillis = clampedMins * 60_000L
        grantTemporaryUnlockDuration(
            packageName = packageName,
            durationMillis = durationMillis,
            reason = reason,
            loggedMinutes = clampedMins,
            fromInAppSimulation = fromInAppSimulation
        )
    }

    fun grantTemporaryUnlockDuration(
        packageName: String,
        durationMillis: Long,
        reason: String = "Quick Check",
        loggedMinutes: Int = ((durationMillis / 60_000L).toInt()).coerceAtLeast(1),
        fromInAppSimulation: Boolean = false
    ): Boolean {
        if (packageName.isBlank()) {
            dismissSimulation()
            return false
        }
        val now = System.currentTimeMillis()
        ensureDailyRollover(now)

        val curPasses = _focusProgress.value.emergencySnoozePasses
        if (curPasses <= 0) {
            return false
        }
        if (getCooldownRemainingMillis(packageName, now) > 0L) {
            return false
        }

        val cleanReason = reason.trim().ifEmpty { "Quick Check" }
        recordUnlockReasonLog(
            packageName = packageName,
            reason = cleanReason,
            durationMinutes = loggedMinutes.coerceAtLeast(1)
        )

        val safeDuration = durationMillis.coerceAtLeast(1L)
        val expireTime = now + safeDuration
        val map = _snoozedApps.value.toMutableMap()
        map[packageName] = expireTime
        _snoozedApps.value = map

        val durations = _snoozedDurations.value.toMutableMap()
        durations[packageName] = safeDuration
        _snoozedDurations.value = durations

        breakFromInAppSource[packageName] = fromInAppSimulation
        if (packageName == YOUTUBE_PACKAGE_NAME) {
            youtubeDayPassUnlockedAtMs = now
            youtubeResumeAutoBackCount = 0
        }

        val unlockCounts = _appDailyUnlockCounts.value.toMutableMap()
        unlockCounts[packageName] = (unlockCounts[packageName] ?: 0) + 1
        _appDailyUnlockCounts.value = unlockCounts

        val nextPasses = (curPasses - 1).coerceAtLeast(0)
        val updatedProgress = _focusProgress.value.copy(
            emergencySnoozePasses = nextPasses
        )
        _focusProgress.value = updatedProgress
        saveFocusProgressToPrefs(updatedProgress, now)
        saveBreakStateToPrefs(now)
        _focusSession.value = _focusSession.value.copy(
            emergencySnoozePassesRemaining = nextPasses
        )
        dismissSimulation()

        try {
            OreoCompat.startForegroundServiceCompat(
                context,
                Intent(context, OpalBlockerService::class.java)
            )
        } catch (_: Exception) {
        }

        unlockExpiryJobs.remove(packageName)?.cancel()
        syncBreakExpiryWatchdog()
        WearablePhoneSyncManager.scheduleSync(context)
        return true
    }

    fun relockAppNow(
        packageName: String,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        unlockedShieldBypassPackages.remove(packageName)
        unlockExpiryJobs.remove(packageName)?.cancel()
        breakFromInAppSource.remove(packageName)
        val updatedMap = _snoozedApps.value.toMutableMap()
        val removed = updatedMap.remove(packageName) != null
        _snoozedApps.value = updatedMap

        val updatedDurations = _snoozedDurations.value.toMutableMap()
        if (updatedDurations.remove(packageName) != null) {
            _snoozedDurations.value = updatedDurations
        }

        if (removed && (_appDailyUnlockCounts.value[packageName] ?: 0) > 0) {
            val cooldowns = _appUnlockCooldowns.value.toMutableMap()
            cooldowns[packageName] = nowMillis + ShieldPolicyRules.POST_BREAK_COOLDOWN_MS
            _appUnlockCooldowns.value = cooldowns
        }
        saveAppShieldOverridesToPrefs()
        saveBreakStateToPrefs(nowMillis)
        syncBreakExpiryWatchdog()
        WearablePhoneSyncManager.scheduleSync(context)
    }

    private fun recordUnlockReasonLog(
        packageName: String,
        reason: String,
        durationMinutes: Int,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val now = nowMillis
        val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(now))
        val appName = _apps.value.firstOrNull { it.packageName == packageName }?.appName
            ?: knownBlockedApps[packageName]?.appName
            ?: packageName.substringAfterLast('.').replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
            }
        val entry = AppUnlockReasonLog(
            id = "URLOG_${now}_${_unlockReasonLogs.value.size + 1}",
            timestampMillis = now,
            dateKey = dateKey,
            packageName = packageName,
            appName = appName,
            reason = reason,
            durationMinutes = durationMinutes
        )
        val updated = listOf(entry) + _unlockReasonLogs.value
        _unlockReasonLogs.value = updated
        saveUnlockReasonsToPrefs(updated)
    }

    fun clearUnlockReasonLogs() {
        _unlockReasonLogs.value = emptyList()
        saveUnlockReasonsToPrefs(emptyList())
    }

    private fun loadUnlockReasonsFromPrefs() {
        try {
            val prefs = context.getSharedPreferences("apex_unlock_reasons_prefs", Context.MODE_PRIVATE)
            val raw = prefs.getString("unlock_reasons_json", null) ?: return
            val arr = JSONArray(raw)
            val parsed = mutableListOf<AppUnlockReasonLog>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                parsed.add(
                    AppUnlockReasonLog(
                        id = obj.optString("id", "URLOG_$i"),
                        timestampMillis = obj.optLong("timestampMillis", 0L),
                        dateKey = obj.optString("dateKey", ""),
                        packageName = obj.optString("packageName", ""),
                        appName = obj.optString("appName", ""),
                        reason = obj.optString("reason", "Quick Check"),
                        durationMinutes = obj.optInt("durationMinutes", 5).coerceAtLeast(1)
                    )
                )
            }
            _unlockReasonLogs.value = parsed
        } catch (_: Exception) {
        }
    }

    private fun saveUnlockReasonsToPrefs(entries: List<AppUnlockReasonLog>) {
        try {
            val arr = JSONArray()
            for (entry in entries.take(300)) {
                arr.put(
                    JSONObject().apply {
                        put("id", entry.id)
                        put("timestampMillis", entry.timestampMillis)
                        put("dateKey", entry.dateKey)
                        put("packageName", entry.packageName)
                        put("appName", entry.appName)
                        put("reason", entry.reason)
                        put("durationMinutes", entry.durationMinutes)
                    }
                )
            }
            context.getSharedPreferences("apex_unlock_reasons_prefs", Context.MODE_PRIVATE)
                .edit()
                .putString("unlock_reasons_json", arr.toString())
                .apply()
        } catch (_: Exception) {
        }
    }

    private fun syncBreakExpiryWatchdog() {
        breakWatchdogJob?.cancel()
        val nowCheck = System.currentTimeMillis()
        if (_snoozedApps.value.isEmpty() && !_youtubeShortsState.value.isUnlockedAt(nowCheck)) {
            breakWatchdogJob = null
            return
        }
        breakWatchdogJob = repositoryScope.launch {
            while (isActive) {
                val active = _snoozedApps.value
                val shortsState = _youtubeShortsState.value
                val now = System.currentTimeMillis()
                val nextAppExpiry = active.values.minOrNull()
                val nextShortsExpiry = shortsState.unlockExpiryMillis.takeIf { it > 0L }
                val nextExpiry = listOfNotNull(nextAppExpiry, nextShortsExpiry).minOrNull() ?: break
                val remainingMs = nextExpiry - now
                if (remainingMs <= 0L) {
                    checkExpiredBreaks(now)
                } else {
                    val stepMs = if (remainingMs <= 1_500L) remainingMs else minOf(remainingMs, 1_000L)
                    delay(stepMs.coerceAtLeast(1L))
                    checkExpiredBreaks(System.currentTimeMillis())
                }
            }
        }
    }

    fun checkExpiredBreaks(nowMillis: Long = System.currentTimeMillis()): List<String> {
        val shortsExpired = checkExpiredScrollPass(nowMillis)
        val currentSnoozes = _snoozedApps.value
        val expiredPackages = if (currentSnoozes.isEmpty()) {
            emptyList()
        } else {
            currentSnoozes.entries
                .filter { (_, expiry) -> nowMillis >= expiry }
                .map { it.key }
        }
        for (pkg in expiredPackages) {
            val fromInApp = breakFromInAppSource[pkg] ?: false
            handleUnlockExpired(pkg, fromInApp, nowMillis)
        }
        if (shortsExpired || expiredPackages.isNotEmpty()) {
            if (_snoozedApps.value.isEmpty() && !_youtubeShortsState.value.isUnlockedAt(nowMillis)) {
                breakWatchdogJob?.cancel()
                breakWatchdogJob = null
            }
        }
        return expiredPackages
    }

    private fun handleUnlockExpired(
        packageName: String,
        fromInAppSimulation: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        unlockExpiryJobs.remove(packageName)?.cancel()
        breakFromInAppSource.remove(packageName)

        val updatedMap = _snoozedApps.value.toMutableMap()
        updatedMap.remove(packageName)
        _snoozedApps.value = updatedMap

        val updatedDurations = _snoozedDurations.value.toMutableMap()
        if (updatedDurations.remove(packageName) != null) {
            _snoozedDurations.value = updatedDurations
        }

        val cooldowns = _appUnlockCooldowns.value.toMutableMap()
        cooldowns[packageName] = nowMillis + ShieldPolicyRules.POST_BREAK_COOLDOWN_MS
        _appUnlockCooldowns.value = cooldowns
        saveBreakStateToPrefs(nowMillis)
        WearablePhoneSyncManager.scheduleSync(context)

        val targetApp = _apps.value.firstOrNull { it.packageName == packageName }
            ?: knownBlockedApps[packageName]
            ?: return

        val decision = AppBlockerEngine.evaluate(
            app = targetApp,
            session = _focusSession.value,
            routines = _routines.value,
            isSnoozed = false,
            isUnlockBypassed = isAppUnlockBypassed(packageName)
        )
        if (!decision.shouldBlock) return

        val trackedForeground = _currentForegroundPackage.value
            ?.takeUnless { isTransientOverlayOrImePackage(it) && it != context.packageName }
        val usageForeground = usageStatsHelper.getCurrentForegroundPackage()
            ?.takeUnless { isTransientOverlayOrImePackage(it) }
        val effectiveForegroundPkg = trackedForeground ?: usageForeground
        val isUserInTargetApp = effectiveForegroundPkg == packageName

        val reblockDecision = decision.copy(
            reason = "Unlock time expired — ${decision.reason}"
        )

        if (fromInAppSimulation || isUserInTargetApp || effectiveForegroundPkg == null) {
            recordShieldTriggered(packageName, nowMillis)
            _isTimeLimitReblock.value = true
            _simulatedForegroundApp.value = targetApp
            _activeBlockDecision.value = reblockDecision
            if (!fromInAppSimulation || isUserInTargetApp) {
                _launchExternalBlockerEvent.tryEmit(targetApp)
            }
        }
    }

    fun isAppSnoozed(
        packageName: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val expiry = _snoozedApps.value[packageName] ?: return false
        if (nowMillis < expiry) {
            return true
        }
        val map = _snoozedApps.value.toMutableMap()
        if (map.remove(packageName) != null) {
            _snoozedApps.value = map
            breakFromInAppSource.remove(packageName)
            val durations = _snoozedDurations.value.toMutableMap()
            if (durations.remove(packageName) != null) {
                _snoozedDurations.value = durations
            }
            val cooldowns = _appUnlockCooldowns.value.toMutableMap()
            cooldowns[packageName] = nowMillis + ShieldPolicyRules.POST_BREAK_COOLDOWN_MS
            _appUnlockCooldowns.value = cooldowns
            saveBreakStateToPrefs(nowMillis)
        }
        return false
    }

    private fun saveBreakStateToPrefs(nowMillis: Long = System.currentTimeMillis()) {
        try {
            val todayKey = currentLocalDateKey(nowMillis)
            val snoozedObj = JSONObject().apply {
                _snoozedApps.value.forEach { (pkg, exp) ->
                    if (exp > nowMillis) put(pkg, exp)
                }
            }
            val durationsObj = JSONObject().apply {
                _snoozedDurations.value.forEach { (pkg, dur) ->
                    if (_snoozedApps.value.containsKey(pkg)) put(pkg, dur)
                }
            }
            val inAppObj = JSONObject().apply {
                breakFromInAppSource.forEach { (pkg, inApp) ->
                    if (_snoozedApps.value.containsKey(pkg)) put(pkg, inApp)
                }
            }
            val cooldownsObj = JSONObject().apply {
                _appUnlockCooldowns.value.forEach { (pkg, until) ->
                    if (until > nowMillis) put(pkg, until)
                }
            }
            val countsObj = JSONObject().apply {
                _appDailyUnlockCounts.value.forEach { (pkg, count) ->
                    if (count > 0) put(pkg, count)
                }
            }
            context.getSharedPreferences("apex_break_state_prefs", Context.MODE_PRIVATE)
                .edit()
                .putString("snoozed_apps_json", snoozedObj.toString())
                .putString("snoozed_durations_json", durationsObj.toString())
                .putString("snoozed_in_app_json", inAppObj.toString())
                .putString("cooldowns_json", cooldownsObj.toString())
                .putString("daily_unlock_counts_json", countsObj.toString())
                .putString("daily_unlock_counts_date", todayKey)
                .apply()
        } catch (_: Exception) {
        }
    }

    private fun loadBreakStateFromPrefs(nowMillis: Long = System.currentTimeMillis()) {
        try {
            val prefs = context.getSharedPreferences("apex_break_state_prefs", Context.MODE_PRIVATE)
            val todayKey = currentLocalDateKey(nowMillis)
            val storedCountsDate = prefs.getString("daily_unlock_counts_date", null)

            val parsedCounts = mutableMapOf<String, Int>()
            if (storedCountsDate == todayKey) {
                prefs.getString("daily_unlock_counts_json", null)?.let { raw ->
                    val obj = JSONObject(raw)
                    obj.keys().forEach { pkg ->
                        val c = obj.optInt(pkg, 0)
                        if (c > 0) parsedCounts[pkg] = c
                    }
                }
            }
            _appDailyUnlockCounts.value = parsedCounts

            val parsedCooldowns = mutableMapOf<String, Long>()
            prefs.getString("cooldowns_json", null)?.let { raw ->
                val obj = JSONObject(raw)
                obj.keys().forEach { pkg ->
                    val until = obj.optLong(pkg, 0L)
                    if (until > nowMillis) parsedCooldowns[pkg] = until
                }
            }

            val rawDurations = mutableMapOf<String, Long>()
            prefs.getString("snoozed_durations_json", null)?.let { raw ->
                val obj = JSONObject(raw)
                obj.keys().forEach { pkg ->
                    val dur = obj.optLong(pkg, 0L)
                    if (dur > 0L) rawDurations[pkg] = dur
                }
            }

            val rawInApp = mutableMapOf<String, Boolean>()
            prefs.getString("snoozed_in_app_json", null)?.let { raw ->
                val obj = JSONObject(raw)
                obj.keys().forEach { pkg ->
                    rawInApp[pkg] = obj.optBoolean(pkg, false)
                }
            }

            val activeSnoozes = mutableMapOf<String, Long>()
            val activeDurations = mutableMapOf<String, Long>()
            breakFromInAppSource.clear()
            var expiredOnColdLoad = false

            prefs.getString("snoozed_apps_json", null)?.let { raw ->
                val obj = JSONObject(raw)
                obj.keys().forEach { pkg ->
                    val expiry = obj.optLong(pkg, 0L)
                    if (expiry > nowMillis) {
                        activeSnoozes[pkg] = expiry
                        rawDurations[pkg]?.let { activeDurations[pkg] = it }
                        breakFromInAppSource[pkg] = rawInApp[pkg] ?: false
                    } else if (expiry > 0L) {
                        expiredOnColdLoad = true
                        val cooldownUntil = expiry + ShieldPolicyRules.POST_BREAK_COOLDOWN_MS
                        if (cooldownUntil > nowMillis) {
                            parsedCooldowns[pkg] = maxOf(parsedCooldowns[pkg] ?: 0L, cooldownUntil)
                        }
                    }
                }
            }

            _snoozedApps.value = activeSnoozes
            _snoozedDurations.value = activeDurations
            _appUnlockCooldowns.value = parsedCooldowns
            if (expiredOnColdLoad) {
                saveBreakStateToPrefs(nowMillis)
            }
        } catch (_: Exception) {
        }
    }

    fun setFocusIntensity(intensity: FocusIntensity) {
        val updated = _focusProgress.value.copy(currentIntensity = intensity)
        _focusProgress.value = updated
        saveFocusProgressToPrefs(updated)
    }

    fun setDailyGoalPoints(points: Int) {
        val updated = _focusProgress.value.copy(dailyGoalPoints = points)
        _focusProgress.value = updated
        saveFocusProgressToPrefs(updated)
    }

    fun setDailyFocusGoalMinutes(minutes: Int) {
        val safeMinutes = minutes.coerceIn(5, 360)
        val updated = _focusProgress.value.copy(dailyFocusGoalMinutes = safeMinutes)
        _focusProgress.value = updated
        saveFocusProgressToPrefs(updated)
        syncStreakFromFocusHistory()
        WearablePhoneSyncManager.scheduleSync(context)
    }

    fun syncStreakFromFocusHistory(nowMillis: Long = System.currentTimeMillis()) {
        val summary = computeFocusDurationStreak(
            focusEntries = _focusHistory.value,
            dailyGoalMinutes = _focusProgress.value.dailyFocusGoalMinutes,
            nowMillis = nowMillis
        )
        if (_focusProgress.value.consecutiveDayStreak != summary.currentStreakDays) {
            val updated = _focusProgress.value.copy(
                consecutiveDayStreak = summary.currentStreakDays
            )
            _focusProgress.value = updated
            saveFocusProgressToPrefs(updated)
        }
    }

    fun completeDailyGoal(bonusPoints: Int = 25) {
        awardFocusPoints(bonusPoints, "Daily Clarity Goal Achieved", "GOAL")
    }

    fun ensureDailyRollover(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val todayKey = if (cachedRolloverDateKey.isNotEmpty() &&
            nowMillis in cachedRolloverDayStartMs until cachedRolloverDayEndMs
        ) {
            cachedRolloverDateKey
        } else {
            val cal = java.util.Calendar.getInstance().apply {
                timeInMillis = nowMillis
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            val computedKey = currentLocalDateKey(nowMillis)
            cachedRolloverDayStartMs = cal.timeInMillis
            cal.add(java.util.Calendar.DAY_OF_YEAR, 1)
            cachedRolloverDayEndMs = cal.timeInMillis
            cachedRolloverDateKey = computedKey
            computedKey
        }
        val current = _focusProgress.value
        if (current.dailyResetDateKey == todayKey) {
            return false
        }
        val updatedCheckIn = if (current.hasClaimedDailyCheckInToday(nowMillis)) {
            current.lastCheckInTimestamp
        } else {
            0L
        }
        val updated = current.copy(
            pointsEarnedToday = 0,
            emergencySnoozePasses = DEFAULT_DAILY_BREAK_PASSES,
            lastCheckInTimestamp = updatedCheckIn,
            dailyResetDateKey = todayKey,
            temptationsResistedToday = 0,
            shieldsTriggeredToday = 0,
            emergencyOverridesUsedToday = 0
        )
        _focusProgress.value = updated
        val currentShorts = _youtubeShortsState.value
        if (currentShorts.lastResetDateKey != todayKey ||
            currentShorts.scrollPassesRemaining != DEFAULT_DAILY_SCROLL_PASSES
        ) {
            val resetShorts = currentShorts.copy(
                scrollPassesRemaining = DEFAULT_DAILY_SCROLL_PASSES,
                lastResetDateKey = todayKey
            )
            _youtubeShortsState.value = resetShorts
            saveYouTubeShortsStateToPrefs(resetShorts)
        }
        _appDailyUnlockCounts.value = emptyMap()
        _appUnlockCooldowns.value = emptyMap()
        lastShieldTriggerEventMillis.clear()
        daily80LimitAlertedKeys.removeAll { !it.startsWith("$todayKey|") }
        lastUsageRefreshElapsedMs = 0L

        val activeSnoozes = _snoozedApps.value.filterValues { it > nowMillis }
        if (activeSnoozes.size != _snoozedApps.value.size) {
            _snoozedApps.value = activeSnoozes
            _snoozedDurations.value = _snoozedDurations.value.filterKeys { it in activeSnoozes }
            breakFromInAppSource.keys.retainAll(activeSnoozes.keys)
        }

        // Reset daily screen time per app to 0 while keeping manual isBlocked shields and limits intact
        val currentApps = _apps.value
        val resetApps = if (currentApps.any { it.usageMinutesToday != 0 }) {
            currentApps.map { app ->
                if (app.usageMinutesToday != 0) app.copy(usageMinutesToday = 0) else app
            }
        } else {
            currentApps
        }
        if (resetApps !== currentApps) {
            _apps.value = resetApps
        }
        if (appsByPackage.isNotEmpty()) {
            val updatedByPkg = LinkedHashMap<String, AppItem>(appsByPackage.size)
            for ((pkg, item) in appsByPackage) {
                updatedByPkg[pkg] = if (item.usageMinutesToday != 0) item.copy(usageMinutesToday = 0) else item
            }
            appsByPackage = updatedByPkg
        }
        if (knownBlockedApps.isNotEmpty()) {
            for ((pkg, item) in knownBlockedApps.entries) {
                if (item.usageMinutesToday != 0) {
                    knownBlockedApps[pkg] = item.copy(usageMinutesToday = 0)
                }
            }
        }

        val activeApp = _simulatedForegroundApp.value
        val activeDecision = _activeBlockDecision.value
        if (activeApp != null && activeDecision != null && activeDecision.shouldBlock) {
            val resetTarget = appsByPackage[activeApp.packageName]
                ?: knownBlockedApps[activeApp.packageName]
                ?: activeApp.copy(usageMinutesToday = 0)
            val reEvaluated = AppBlockerEngine.evaluate(
                app = resetTarget,
                session = _focusSession.value,
                routines = _routines.value,
                isSnoozed = activeSnoozes[resetTarget.packageName]?.let { nowMillis < it } == true,
                isUnlockBypassed = isAppUnlockBypassed(resetTarget.packageName)
            )
            if (reEvaluated.shouldBlock) {
                _simulatedForegroundApp.value = resetTarget
                _activeBlockDecision.value = reEvaluated
            } else {
                _isTimeLimitReblock.value = false
                _simulatedForegroundApp.value = null
                _activeBlockDecision.value = null
            }
        }

        _focusSession.value = _focusSession.value.copy(
            emergencySnoozePassesRemaining = DEFAULT_DAILY_BREAK_PASSES
        )
        recalculateDailyStats(resetApps, nowMillis)
        saveFocusProgressToPrefs(updated, nowMillis)
        saveAppShieldOverridesToPrefs()
        saveBreakStateToPrefs(nowMillis)
        syncStreakFromFocusHistory(nowMillis)
        syncTodayIntentionForDate(todayKey)
        return true
    }

    fun claimDailyCheckIn(nowMillis: Long = System.currentTimeMillis()) {
        ensureDailyRollover(nowMillis)
        val current = _focusProgress.value
        if (current.hasClaimedDailyCheckInToday(nowMillis)) {
            return
        }
        awardFocusPoints(30, "Daily Focus Check-In Completed", "STREAK", nowMillis)
        val updated = _focusProgress.value.copy(
            lastCheckInTimestamp = nowMillis,
            dailyResetDateKey = currentLocalDateKey(nowMillis)
        )
        _focusProgress.value = updated
        saveFocusProgressToPrefs(updated, nowMillis)
        WearablePhoneSyncManager.scheduleSync(context, debounceMs = 0L)
    }

    fun captureAsteroid(
        focusScore: Int = _stats.value.focusScore,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        ensureDailyRollover(nowMillis)
        val clampedScore = focusScore.coerceIn(20, 99)
        if (clampedScore < ASTEROID_CAPTURE_MIN_SCORE) {
            return 0
        }
        val current = _focusProgress.value
        if (current.hasCapturedAsteroidToday(nowMillis)) {
            return 0
        }
        val isOverdrive = clampedScore >= ASTEROID_OVERDRIVE_MIN_SCORE
        val rewardPoints = ASTEROID_CAPTURE_BASE_POINTS +
            if (isOverdrive) ASTEROID_CAPTURE_OVERDRIVE_BONUS_POINTS else 0
        val dateKey = currentLocalDateKey(nowMillis)
        val capturedSpecimen = CapturedAsteroidGem(
            id = "AST_${dateKey}_$nowMillis",
            tier = current.currentTier,
            capturedDateKey = dateKey,
            capturedAtMillis = nowMillis,
            capturedFocusScore = clampedScore,
            specimenPoints = if (isOverdrive) 15 else 0
        )
        val updatedState = current.copy(
            lastAsteroidCaptureDateKey = dateKey,
            capturedAsteroids = listOf(capturedSpecimen) + current.capturedAsteroids,
            dailyResetDateKey = dateKey
        )
        _focusProgress.value = updatedState
        saveFocusProgressToPrefs(updatedState, nowMillis)

        val reason = if (isOverdrive) {
            "Overdrive Asteroid Vaulted (${clampedScore}/100)"
        } else {
            "Space Asteroid Vaulted (${clampedScore}/100)"
        }
        awardFocusPoints(rewardPoints, reason, "ASTEROID", nowMillis)
        return rewardPoints
    }

    fun equipCapturedAsteroid(
        asteroidId: String?,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val current = _focusProgress.value
        val validTargetId = asteroidId?.takeIf { target ->
            current.capturedAsteroids.any { it.id == target }
        }
        if (current.equippedAsteroidId == validTargetId) {
            return
        }
        val updated = current.copy(equippedAsteroidId = validTargetId)
        _focusProgress.value = updated
        saveFocusProgressToPrefs(updated, nowMillis)
        WearablePhoneSyncManager.scheduleSync(context, debounceMs = 0L)
    }

    fun awardFocusPoints(
        points: Int,
        reason: String,
        category: String,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        ensureDailyRollover(nowMillis)
        val current = _focusProgress.value
        val newEvent = FocusPointEvent(
            id = "EVT_$nowMillis",
            timestamp = nowMillis,
            pointsDelta = points,
            reason = reason,
            category = category
        )
        val newCareer = (current.careerPoints + points).coerceAtLeast(0)
        val newToday = (current.pointsEarnedToday + points).coerceAtLeast(0)
        val updatedMilestones = current.milestones.map { m ->
            val unlocked = when (m.id) {
                "M1" -> m.isUnlocked || category == "SESSION"
                "M2" -> m.isUnlocked || newToday >= current.dailyGoalPoints
                "M3" -> m.isUnlocked || newCareer >= 250
                "M4" -> m.isUnlocked || newCareer >= 1500
                else -> m.isUnlocked
            }
            m.copy(isUnlocked = unlocked)
        }
        val activeEquippedId = current.equippedAsteroidId
        val updatedAsteroids = if (activeEquippedId != null && points > 0) {
            current.capturedAsteroids.map { asteroid ->
                if (asteroid.id == activeEquippedId) {
                    asteroid.copy(
                        specimenPoints = (asteroid.specimenPoints + points).coerceIn(0, SPECIMEN_MAX_POINTS)
                    )
                } else {
                    asteroid
                }
            }
        } else {
            current.capturedAsteroids
        }
        val updated = current.copy(
            careerPoints = newCareer,
            pointsEarnedToday = newToday,
            milestones = updatedMilestones,
            recentPointEvents = listOf(newEvent) + current.recentPointEvents.take(9),
            dailyResetDateKey = currentLocalDateKey(nowMillis),
            capturedAsteroids = updatedAsteroids
        )
        _focusProgress.value = updated
        saveFocusProgressToPrefs(updated, nowMillis)
        WearablePhoneSyncManager.scheduleSync(context)
    }

    private fun loadFocusProgressFromPrefs(nowMillis: Long = System.currentTimeMillis()) {
        try {
            val prefs = context.getSharedPreferences("apex_focus_progress_prefs", Context.MODE_PRIVATE)
            val todayKey = currentLocalDateKey(nowMillis)
            _isNonStudentMode.value = prefs.getBoolean("isNonStudentMode", false)
            _birthDateIso.value = prefs.getString("birthDateIso", "") ?: ""
            _isBirthDateLocked.value = prefs.getBoolean("isBirthDateLocked", false)
            _pendingBirthdayCelebrationYear.value = prefs.getInt("pendingBirthdayCelebrationYear", 0)
            val birthdayBonus = prefs.getInt("birthdayBonusPoints", 0).coerceAtLeast(0)
            val lastBdayYear = prefs.getInt("lastBirthdayRewardYear", 0).coerceAtLeast(0)
            if (!prefs.contains("careerPoints") && !prefs.contains("capturedAsteroids")) {
                _focusProgress.value = FocusProgressState(
                    dailyResetDateKey = todayKey,
                    birthdayBonusPoints = birthdayBonus,
                    lastBirthdayRewardYear = lastBdayYear
                )
                return
            }
            val storedTodayKey = prefs.getString("dailyResetDateKey", null)
                ?: prefs.getString("pointsTodayDateKey", todayKey)
                ?: todayKey
            val isSameDay = storedTodayKey == todayKey
            val todayPoints = if (isSameDay) prefs.getInt("pointsEarnedToday", 0) else 0
            val career = prefs.getInt("careerPoints", 0)
            val dailyGoal = prefs.getInt("dailyGoalPoints", 100)
            val dailyFocusGoalMins = prefs.getInt("dailyFocusGoalMinutes", 30).coerceIn(5, 360)
            val streak = prefs.getInt("consecutiveDayStreak", 0)
            val rawLastCheckIn = prefs.getLong("lastCheckInTimestamp", 0L)
            val lastCheckIn = if (isSameDay) rawLastCheckIn else 0L
            val snoozePasses = if (isSameDay) {
                prefs.getInt("emergencySnoozePasses", DEFAULT_DAILY_BREAK_PASSES).coerceIn(0, DEFAULT_DAILY_BREAK_PASSES)
            } else {
                DEFAULT_DAILY_BREAK_PASSES
            }
            val resistedToday = if (isSameDay) prefs.getInt("temptationsResistedToday", 0).coerceAtLeast(0) else 0
            val lifetimeResisted = prefs.getInt("lifetimeTemptationsResisted", 0).coerceAtLeast(resistedToday)
            val shieldsToday = if (isSameDay) prefs.getInt("shieldsTriggeredToday", 0).coerceAtLeast(0) else 0
            val emergencyOverridesToday = if (isSameDay) {
                prefs.getInt("emergencyOverridesUsedToday", 0).coerceIn(0, DEFAULT_DAILY_EMERGENCY_OVERRIDES)
            } else {
                0
            }
            val mathSolvedTotal = prefs.getInt("mathChallengesSolvedTotal", 0).coerceAtLeast(0)
            val presetId = prefs.getString("activeShieldPresetId", _activeShieldPreset.value.id)
                ?: _activeShieldPreset.value.id
            _activeShieldPreset.value = ShieldPreset.fromId(presetId)
            val intensityName = prefs.getString("currentIntensity", FocusIntensity.STANDARD.name)
            val intensity = FocusIntensity.values().firstOrNull { it.name == intensityName }
                ?: FocusIntensity.STANDARD

            val eventsRaw = prefs.getString("recentPointEvents", null)
            val parsedEvents = mutableListOf<FocusPointEvent>()
            if (eventsRaw != null) {
                val arr = JSONArray(eventsRaw)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    parsedEvents.add(
                        FocusPointEvent(
                            id = obj.optString("id", "EVT_$i"),
                            timestamp = obj.optLong("timestamp", 0L),
                            pointsDelta = obj.optInt("pointsDelta", 0),
                            reason = obj.optString("reason", ""),
                            category = obj.optString("category", "GOAL")
                        )
                    )
                }
            }

            val asteroidsRaw = prefs.getString("capturedAsteroids", null)
            val parsedAsteroids = mutableListOf<CapturedAsteroidGem>()
            if (asteroidsRaw != null) {
                val arr = JSONArray(asteroidsRaw)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val tierName = obj.optString("tier", FocusTier.INITIATE.name)
                    val tier = FocusTier.values().firstOrNull { it.name == tierName } ?: FocusTier.INITIATE
                    parsedAsteroids.add(
                        CapturedAsteroidGem(
                            id = obj.optString("id", "AST_$i"),
                            tier = tier,
                            capturedDateKey = obj.optString("capturedDateKey", todayKey),
                            capturedAtMillis = obj.optLong("capturedAtMillis", 0L),
                            capturedFocusScore = obj.optInt("capturedFocusScore", ASTEROID_CAPTURE_MIN_SCORE),
                            specimenPoints = obj.optInt("specimenPoints", 0).coerceIn(0, SPECIMEN_MAX_POINTS)
                        )
                    )
                }
            }
            val lastCaptureDateKey = prefs.getString("lastAsteroidCaptureDateKey", "") ?: ""
            val rawEquippedId = prefs.getString("equippedAsteroidId", null)
            val equippedId = rawEquippedId?.takeIf { id -> parsedAsteroids.any { it.id == id } }

            val loadedState = FocusProgressState(
                careerPoints = career,
                pointsEarnedToday = todayPoints,
                dailyGoalPoints = dailyGoal,
                dailyFocusGoalMinutes = dailyFocusGoalMins,
                consecutiveDayStreak = streak,
                currentIntensity = intensity,
                milestones = defaultMilestones.map { m ->
                    val unlocked = when (m.id) {
                        "M1" -> parsedEvents.any { it.category == "SESSION" }
                        "M2" -> todayPoints >= dailyGoal
                        "M3" -> career >= 250
                        "M4" -> career >= 1500
                        else -> false
                    }
                    m.copy(isUnlocked = unlocked)
                },
                recentPointEvents = parsedEvents,
                lastCheckInTimestamp = lastCheckIn,
                emergencySnoozePasses = snoozePasses,
                dailyResetDateKey = todayKey,
                temptationsResistedToday = resistedToday,
                lifetimeTemptationsResisted = lifetimeResisted,
                shieldsTriggeredToday = shieldsToday,
                activeShieldPresetId = _activeShieldPreset.value.id,
                lastAsteroidCaptureDateKey = lastCaptureDateKey,
                capturedAsteroids = parsedAsteroids,
                equippedAsteroidId = equippedId,
                emergencyOverridesUsedToday = emergencyOverridesToday,
                mathChallengesSolvedTotal = mathSolvedTotal,
                birthdayBonusPoints = birthdayBonus,
                lastBirthdayRewardYear = lastBdayYear
            )
            _focusProgress.value = loadedState
            _focusSession.value = _focusSession.value.copy(
                emergencySnoozePassesRemaining = snoozePasses
            )
            if (!isSameDay) {
                saveFocusProgressToPrefs(loadedState, nowMillis)
            }
        } catch (_: Exception) {
        }
    }

    private fun saveFocusProgressToPrefs(
        state: FocusProgressState,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        try {
            val todayKey = state.dailyResetDateKey.ifBlank { currentLocalDateKey(nowMillis) }
            val eventsArr = JSONArray()
            for (evt in state.recentPointEvents) {
                eventsArr.put(
                    JSONObject().apply {
                        put("id", evt.id)
                        put("timestamp", evt.timestamp)
                        put("pointsDelta", evt.pointsDelta)
                        put("reason", evt.reason)
                        put("category", evt.category)
                    }
                )
            }
            val asteroidsArr = JSONArray()
            for (asteroid in state.capturedAsteroids) {
                asteroidsArr.put(
                    JSONObject().apply {
                        put("id", asteroid.id)
                        put("tier", asteroid.tier.name)
                        put("capturedDateKey", asteroid.capturedDateKey)
                        put("capturedAtMillis", asteroid.capturedAtMillis)
                        put("capturedFocusScore", asteroid.capturedFocusScore)
                        put("specimenPoints", asteroid.specimenPoints)
                    }
                )
            }
            val editor = context.getSharedPreferences("apex_focus_progress_prefs", Context.MODE_PRIVATE)
                .edit()
                .putInt("careerPoints", state.careerPoints)
                .putInt("pointsEarnedToday", state.pointsEarnedToday)
                .putString("pointsTodayDateKey", todayKey)
                .putString("dailyResetDateKey", todayKey)
                .putInt("dailyGoalPoints", state.dailyGoalPoints)
                .putInt("dailyFocusGoalMinutes", state.dailyFocusGoalMinutes)
                .putInt("consecutiveDayStreak", state.consecutiveDayStreak)
                .putLong("lastCheckInTimestamp", state.lastCheckInTimestamp)
                .putInt("emergencySnoozePasses", state.emergencySnoozePasses)
                .putInt("temptationsResistedToday", state.temptationsResistedToday)
                .putInt("lifetimeTemptationsResisted", state.lifetimeTemptationsResisted)
                .putInt("shieldsTriggeredToday", state.shieldsTriggeredToday)
                .putString("activeShieldPresetId", state.activeShieldPresetId)
                .putString("currentIntensity", state.currentIntensity.name)
                .putString("recentPointEvents", eventsArr.toString())
                .putString("lastAsteroidCaptureDateKey", state.lastAsteroidCaptureDateKey)
                .putString("capturedAsteroids", asteroidsArr.toString())
                .putInt("emergencyOverridesUsedToday", state.emergencyOverridesUsedToday)
                .putInt("mathChallengesSolvedTotal", state.mathChallengesSolvedTotal)
                .putInt("birthdayBonusPoints", state.birthdayBonusPoints)
                .putInt("lastBirthdayRewardYear", state.lastBirthdayRewardYear)
            if (state.equippedAsteroidId != null) {
                editor.putString("equippedAsteroidId", state.equippedAsteroidId)
            } else {
                editor.remove("equippedAsteroidId")
            }
            editor.apply()
        } catch (_: Exception) {
        }
    }

    fun setNonStudentMode(enabled: Boolean) {
        _isNonStudentMode.value = enabled
        try {
            context.getSharedPreferences("apex_focus_progress_prefs", Context.MODE_PRIVATE)
                .edit()
                .putBoolean("isNonStudentMode", enabled)
                .apply()
        } catch (_: Exception) {
        }
    }

    fun saveBirthDate(
        isoDate: String,
        today: LocalDate = LocalDate.now()
    ): Boolean {
        val parsed = parseBirthDateIso(isoDate, today) ?: return false
        if (_isBirthDateLocked.value) return false
        val normalized = parsed.toString()
        _birthDateIso.value = normalized
        _isBirthDateLocked.value = true
        try {
            context.getSharedPreferences("apex_focus_progress_prefs", Context.MODE_PRIVATE)
                .edit()
                .putString("birthDateIso", normalized)
                .putBoolean("isBirthDateLocked", true)
                .apply()
        } catch (_: Exception) {
        }
        BirthdayNotificationHelper.scheduleDailyCheck(context)
        checkAndTriggerBirthday(today = today, sendNotificationIfMatched = true)
        return true
    }

    /**
     * Checks once per calendar year whether today is the user's birthday (leap-year safe).
     * Awards +1,000 pts into [FocusProgressState.birthdayBonusPoints] ONLY — never touches
     * [FocusProgressState.careerPoints], so birthday gifts NEVER unlock gems or advance gem levels.
     */
    fun checkAndTriggerBirthday(
        today: LocalDate = LocalDate.now(),
        sendNotificationIfMatched: Boolean = true
    ): Boolean {
        val dob = _birthDateIso.value
        if (dob.isBlank() || !isBirthdayToday(dob, today)) return false

        val prefs = context.getSharedPreferences("apex_focus_progress_prefs", Context.MODE_PRIVATE)
        val current = _focusProgress.value
        var rewardedNow = false

        if (current.lastBirthdayRewardYear < today.year) {
            val updated = current.copy(
                birthdayBonusPoints = current.birthdayBonusPoints + BIRTHDAY_BONUS_POINTS,
                lastBirthdayRewardYear = today.year
            )
            _focusProgress.value = updated
            saveFocusProgressToPrefs(updated)
            _pendingBirthdayCelebrationYear.value = today.year
            try {
                prefs.edit()
                    .putInt("pendingBirthdayCelebrationYear", today.year)
                    .apply()
            } catch (_: Exception) {
            }
            rewardedNow = true
        }

        val lastNotifiedYear = prefs.getInt("lastBirthdayNotificationYear", 0)
        if (sendNotificationIfMatched && lastNotifiedYear < today.year) {
            val posted = BirthdayNotificationHelper.postBirthdayNotification(context)
            if (posted || rewardedNow) {
                try {
                    prefs.edit()
                        .putInt("lastBirthdayNotificationYear", today.year)
                        .apply()
                } catch (_: Exception) {
                }
            }
        }
        return rewardedNow
    }

    fun dismissBirthdayCelebration() {
        _pendingBirthdayCelebrationYear.value = 0
        try {
            context.getSharedPreferences("apex_focus_progress_prefs", Context.MODE_PRIVATE)
                .edit()
                .putInt("pendingBirthdayCelebrationYear", 0)
                .apply()
        } catch (_: Exception) {
        }
    }

    private fun loadYouTubeShortsStateFromPrefs(nowMillis: Long = System.currentTimeMillis()) {
        try {
            val prefs = context.getSharedPreferences("apex_focus_progress_prefs", Context.MODE_PRIVATE)
            val todayKey = currentLocalDateKey(nowMillis)
            val enabled = prefs.getBoolean("yt_shorts_shield_enabled", true)
            val storedDateKey = prefs.getString("yt_shorts_reset_date_key", todayKey) ?: todayKey
            val passes = if (storedDateKey == todayKey) {
                prefs.getInt("yt_shorts_scroll_passes_remaining", DEFAULT_DAILY_SCROLL_PASSES)
                    .coerceIn(0, DEFAULT_DAILY_SCROLL_PASSES)
            } else {
                DEFAULT_DAILY_SCROLL_PASSES
            }
            val rawExpiry = prefs.getLong("yt_shorts_unlock_expiry_ms", 0L)
            val rawDuration = prefs.getLong("yt_shorts_unlock_duration_ms", 0L)
            val stillUnlocked = rawExpiry > nowMillis
            val loaded = YouTubeShortsState(
                isEnabled = enabled,
                scrollPassesRemaining = passes,
                unlockExpiryMillis = if (stillUnlocked) rawExpiry else 0L,
                unlockDurationMillis = if (stillUnlocked) rawDuration else 0L,
                lastResetDateKey = todayKey
            )
            _youtubeShortsState.value = loaded
            if (storedDateKey != todayKey || (!stillUnlocked && rawExpiry > 0L)) {
                saveYouTubeShortsStateToPrefs(loaded)
            }
        } catch (_: Exception) {
        }
    }

    private fun saveYouTubeShortsStateToPrefs(state: YouTubeShortsState) {
        try {
            context.getSharedPreferences("apex_focus_progress_prefs", Context.MODE_PRIVATE)
                .edit()
                .putBoolean("yt_shorts_shield_enabled", state.isEnabled)
                .putInt("yt_shorts_scroll_passes_remaining", state.scrollPassesRemaining)
                .putLong("yt_shorts_unlock_expiry_ms", state.unlockExpiryMillis)
                .putLong("yt_shorts_unlock_duration_ms", state.unlockDurationMillis)
                .putString("yt_shorts_reset_date_key", state.lastResetDateKey)
                .apply()
        } catch (_: Exception) {
        }
    }

    fun setYouTubeShortsShieldEnabled(enabled: Boolean) {
        val updated = _youtubeShortsState.value.copy(isEnabled = enabled)
        _youtubeShortsState.value = updated
        saveYouTubeShortsStateToPrefs(updated)
    }

    fun disableYouTubeShortsShieldViaMathStudy(
        questionId: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        ensureDailyRollover(nowMillis)
        setYouTubeShortsShieldEnabled(false)
        if (questionId.isNotBlank()) {
            MathQuestionBankRepository.getInstance(context).markQuestionSolved(questionId)
        }
        val cleanQuestionId = questionId.trim().ifEmpty { "MATH" }
        recordUnlockReasonLog(
            packageName = YOUTUBE_PACKAGE_NAME,
            reason = "Solved Class 10 Maths for Shorts Shield ($cleanQuestionId)",
            durationMinutes = 0,
            nowMillis = nowMillis
        )
        val currentProgress = _focusProgress.value
        val updatedProgress = currentProgress.copy(
            mathChallengesSolvedTotal = currentProgress.mathChallengesSolvedTotal + 1
        )
        _focusProgress.value = updatedProgress
        saveFocusProgressToPrefs(updatedProgress, nowMillis)

        awardFocusPoints(
            points = MATH_STUDY_SOLVE_BONUS_POINTS,
            reason = "Maths Study Shield Solved ($cleanQuestionId)",
            category = "STUDY",
            nowMillis = nowMillis
        )
        return true
    }

    fun isYouTubeShortsPausedByOverride(): Boolean {
        return isAppUnlockBypassed(YOUTUBE_PACKAGE_NAME)
    }

    fun shouldBlockYouTubeShortsNow(nowMillis: Long = System.currentTimeMillis()): Boolean {
        ensureDailyRollover(nowMillis)
        val state = _youtubeShortsState.value
        if (!state.isEnabled) return false
        if (isYouTubeShortsPausedByOverride()) return false
        if (state.isUnlockedAt(nowMillis)) return false
        return true
    }

    fun grantScrollPass(
        minutes: Int,
        reason: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        ensureDailyRollover(nowMillis)
        val current = _youtubeShortsState.value
        if (current.scrollPassesRemaining <= 0) return false
        val clampedMinutes = minutes.coerceIn(SCROLL_PASS_MIN_MINUTES, SCROLL_PASS_MAX_MINUTES)
        val durationMillis = clampedMinutes * 60_000L
        val updated = current.copy(
            scrollPassesRemaining = (current.scrollPassesRemaining - 1).coerceAtLeast(0),
            unlockExpiryMillis = nowMillis + durationMillis,
            unlockDurationMillis = durationMillis,
            lastResetDateKey = currentLocalDateKey(nowMillis)
        )
        _youtubeShortsState.value = updated
        saveYouTubeShortsStateToPrefs(updated)
        youtubeDayPassUnlockedAtMs = 0L
        youtubeResumeAutoBackCount = 0
        recordUnlockReasonLog(
            packageName = YOUTUBE_PACKAGE_NAME,
            reason = "Scroll Pass: ${reason.trim().ifEmpty { "Quick break" }}",
            durationMinutes = clampedMinutes,
            nowMillis = nowMillis
        )
        syncBreakExpiryWatchdog()
        try {
            OreoCompat.startForegroundServiceCompat(
                context,
                Intent(context, OpalBlockerService::class.java)
            )
        } catch (_: Exception) {
        }
        return true
    }

    fun checkExpiredScrollPass(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val current = _youtubeShortsState.value
        if (current.unlockExpiryMillis <= 0L || nowMillis < current.unlockExpiryMillis) {
            return false
        }
        val expiredState = current.copy(
            unlockExpiryMillis = 0L,
            unlockDurationMillis = 0L
        )
        _youtubeShortsState.value = expiredState
        saveYouTubeShortsStateToPrefs(expiredState)
        if (isCurrentlyOnYouTubeShorts &&
            expiredState.isEnabled &&
            !isYouTubeShortsPausedByOverride()
        ) {
            _launchShortsGateEvent.tryEmit(Unit)
        }
        return true
    }

    fun onYouTubeShortsDetected(nowMillis: Long = System.currentTimeMillis()): ShortsResumeAction? {
        isCurrentlyOnYouTubeShorts = true
        checkExpiredScrollPass(nowMillis)
        if (!shouldBlockYouTubeShortsNow(nowMillis)) {
            return null
        }
        val action = evaluateShortsResumeAction(
            nowMillis = nowMillis,
            dayPassUnlockAtMillis = youtubeDayPassUnlockedAtMs,
            autoBackAttempts = youtubeResumeAutoBackCount
        )
        if (action == ShortsResumeAction.AUTO_BACK) {
            youtubeResumeAutoBackCount += 1
        }
        return action
    }

    fun onYouTubeShortsLeft() {
        isCurrentlyOnYouTubeShorts = false
    }

    fun clearYouTubeShortsSessionTracking() {
        isCurrentlyOnYouTubeShorts = false
        youtubeDayPassUnlockedAtMs = 0L
        youtubeResumeAutoBackCount = 0
    }

    fun recordShortsResisted() {
        isCurrentlyOnYouTubeShorts = false
        recordTemptationResisted(appName = "YouTube Shorts")
    }

    fun requestYouTubeShortsExitBack() {
        isCurrentlyOnYouTubeShorts = false
        _exitShortsBackEvent.tryEmit(Unit)
    }

    private fun createDefaultRoutines(): List<Routine> {
        return listOf(
            Routine(
                id = "R1",
                name = "Morning Deep Work Block",
                category = RoutineCategory.DEEP_WORK,
                difficulty = RoutineDifficulty.STRICT,
                isEnabled = true,
                startHour = 9,
                startMinute = 0,
                endHour = 12,
                endMinute = 0,
                daysOfWeek = setOf(1, 2, 3, 4, 5),
                blockedAppPackageNames = emptySet()
            ),
            Routine(
                id = "R2",
                name = "Bedtime Curfew Lock",
                category = RoutineCategory.BEDTIME,
                difficulty = RoutineDifficulty.BALANCED,
                isEnabled = true,
                startHour = 22,
                startMinute = 30,
                endHour = 7,
                endMinute = 0,
                daysOfWeek = setOf(1, 2, 3, 4, 5, 6, 7),
                blockedAppPackageNames = emptySet()
            ),
            Routine(
                id = "R3",
                name = "Weekend Social Detox",
                category = RoutineCategory.WEEKEND_DETOX,
                difficulty = RoutineDifficulty.BALANCED,
                isEnabled = false,
                startHour = 14,
                startMinute = 0,
                endHour = 18,
                endMinute = 0,
                daysOfWeek = setOf(6, 7),
                blockedAppPackageNames = emptySet()
            )
        )
    }

    fun saveTodayIntention(
        intentionText: String,
        mood: IntentionMood,
        reflectionText: String,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val todayKey = currentLocalDateKey(nowMillis)
        val entry = DailyIntentionEntry(
            dateKey = todayKey,
            intentionText = intentionText.trim(),
            mood = mood,
            reflectionText = reflectionText.trim(),
            updatedAtMillis = nowMillis
        )
        _todayIntention.value = entry
        val updatedHistory = (_dailyIntentionHistory.value.filter { it.dateKey != todayKey } + entry)
            .sortedByDescending { it.dateKey }
            .take(90)
        _dailyIntentionHistory.value = updatedHistory
        saveDailyIntentionsToPrefs(updatedHistory)
    }

    private fun syncTodayIntentionForDate(todayKey: String) {
        val match = _dailyIntentionHistory.value.firstOrNull { it.dateKey == todayKey }
        _todayIntention.value = match ?: DailyIntentionEntry(dateKey = todayKey)
    }

    private fun loadDailyIntentionsFromPrefs(nowMillis: Long = System.currentTimeMillis()) {
        val todayKey = currentLocalDateKey(nowMillis)
        try {
            val prefs = context.getSharedPreferences("apex_intentions_prefs", Context.MODE_PRIVATE)
            val raw = prefs.getString("intentions_json", null)
            if (raw != null) {
                val arr = JSONArray(raw)
                val parsed = mutableListOf<DailyIntentionEntry>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val dateKey = obj.optString("dateKey", "")
                    if (dateKey.isBlank()) continue
                    val moodName = obj.optString("mood", IntentionMood.CALM.name)
                    val mood = IntentionMood.values().firstOrNull { it.name == moodName }
                        ?: IntentionMood.CALM
                    parsed.add(
                        DailyIntentionEntry(
                            dateKey = dateKey,
                            intentionText = obj.optString("intentionText", ""),
                            mood = mood,
                            reflectionText = obj.optString("reflectionText", ""),
                            updatedAtMillis = obj.optLong("updatedAtMillis", 0L)
                        )
                    )
                }
                val sorted = parsed.sortedByDescending { it.dateKey }.take(90)
                _dailyIntentionHistory.value = sorted
            }
        } catch (_: Exception) {
        }
        syncTodayIntentionForDate(todayKey)
    }

    private fun saveDailyIntentionsToPrefs(entries: List<DailyIntentionEntry>) {
        try {
            val arr = JSONArray()
            for (entry in entries.take(90)) {
                arr.put(
                    JSONObject().apply {
                        put("dateKey", entry.dateKey)
                        put("intentionText", entry.intentionText)
                        put("mood", entry.mood.name)
                        put("reflectionText", entry.reflectionText)
                        put("updatedAtMillis", entry.updatedAtMillis)
                    }
                )
            }
            context.getSharedPreferences("apex_intentions_prefs", Context.MODE_PRIVATE)
                .edit()
                .putString("intentions_json", arr.toString())
                .apply()
        } catch (_: Exception) {
        }
    }
}

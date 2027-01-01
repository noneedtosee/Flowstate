package com.example.ui

import android.content.Intent
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DEFAULT_DAILY_BREAK_PASSES
import com.example.model.DEFAULT_DAILY_EMERGENCY_OVERRIDES
import com.example.ui.components.ApexBottomNavBar
import com.example.ui.components.ApexNavDestination
import com.example.ui.components.ApexSideNavRail
import com.example.ui.components.BirthdayCelebrationDialog
import com.example.ui.components.BirthdayDateSheetDialog
import com.example.ui.components.CloudSyncDialog
import com.example.ui.components.MathOptOutConfirmDialog
import com.example.ui.components.FlowstateBreathingBrandLogo
import com.example.ui.components.GuidedOnboardingDialog
import com.example.ui.components.LiveSessionMiniPill
import com.example.ui.components.OpalAuroraBackdrop
import com.example.ui.components.OpalBreathingShieldDialog
import com.example.ui.components.OpalPrimaryTab
import com.example.ui.components.SettingsAndSyncDialog
import com.example.ui.components.StudyShieldChallengeDialog
import com.example.ui.components.WatchSyncDialog
import com.example.ui.components.opalSpringClickable
import com.example.ui.lockdown.LockdownActivity
import com.example.ui.tabs.BlocksTab
import com.example.ui.tabs.DashboardTab
import com.example.ui.tabs.StatsTab
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.OpalActiveBorderBrush
import com.example.ui.theme.OpalSpecularBorderBrush
import com.example.ui.theme.OpalViolet
import com.example.ui.theme.PrecisionMono
import com.example.wearsync.LocalWatchSyncServer
import com.example.widget.FlowstateWidgetNavigation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun MainScreen(
    viewModel: OpalViewModel,
    modifier: Modifier = Modifier,
    requestedWidgetTab: String? = null,
    onConsumeWidgetTab: () -> Unit = {}
) {
    var currentTab by remember { mutableStateOf(ApexNavDestination.DASHBOARD) }
    var lastBlocksDestination by remember { mutableStateOf(ApexNavDestination.SHIELD) }

    fun navigateTo(destination: ApexNavDestination) {
        if (OpalPrimaryTab.fromDestination(destination) == OpalPrimaryTab.BLOCKS) {
            lastBlocksDestination = destination
        }
        currentTab = destination
    }

    LaunchedEffect(requestedWidgetTab) {
        when (requestedWidgetTab) {
            "focus_timer" -> navigateTo(ApexNavDestination.FOCUS_TIMER)
            "stats" -> navigateTo(ApexNavDestination.STATS)
            "dashboard" -> navigateTo(ApexNavDestination.DASHBOARD)
            FlowstateWidgetNavigation.TAB_SHIELD -> navigateTo(ApexNavDestination.SHIELD)
        }
        if (requestedWidgetTab != null) {
            onConsumeWidgetTab()
        }
    }

    val focusSession by viewModel.focusSession.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val focusProgress by viewModel.focusProgress.collectAsState()
    val apps by viewModel.apps.collectAsState()
    val routines by viewModel.routines.collectAsState()
    val permissionsStatus by viewModel.permissionsStatus.collectAsState()
    val activeBlockDecision by viewModel.activeBlockDecision.collectAsState()
    val simulatedForegroundApp by viewModel.simulatedForegroundApp.collectAsState()
    val focusHistory by viewModel.focusHistory.collectAsState()
    val historySortOrder by viewModel.historySortOrder.collectAsState()
    val distractingAppUsage by viewModel.distractingAppUsage.collectAsState()
    val dailyScreenTimeHistory by viewModel.dailyScreenTimeHistory.collectAsState()
    val allAppDailyUsage by viewModel.allAppDailyUsage.collectAsState()
    val weeklyScreenTimeGoal by viewModel.weeklyScreenTimeGoal.collectAsState()
    val isOnboardingDialogOpen by viewModel.isOnboardingDialogOpen.collectAsState()
    val onboardingState by viewModel.onboardingState.collectAsState()
    val unlockReasonLogs by viewModel.unlockReasonLogs.collectAsState()
    val isTimeLimitReblock by viewModel.isTimeLimitReblock.collectAsState()
    val isPowerSaveMode by viewModel.isPowerSaveMode.collectAsState()
    val snoozedApps by viewModel.snoozedApps.collectAsState()
    val snoozedDurations by viewModel.snoozedDurations.collectAsState()
    val appUnlockCooldowns by viewModel.appUnlockCooldowns.collectAsState()
    val appDailyUnlockCounts by viewModel.appDailyUnlockCounts.collectAsState()
    val activeShieldPreset by viewModel.activeShieldPreset.collectAsState()
    val watchBridgeState by LocalWatchSyncServer.state.collectAsState()
    val todayIntention by viewModel.todayIntention.collectAsState()
    val breathState by viewModel.breathState.collectAsState()
    val shieldStudyChallenge by viewModel.shieldStudyChallenge.collectAsState()
    val isNonStudentMode by viewModel.isNonStudentMode.collectAsState()
    val birthDateIso by viewModel.birthDateIso.collectAsState()
    val isBirthDateLocked by viewModel.isBirthDateLocked.collectAsState()
    val pendingBirthdayCelebrationYear by viewModel.pendingBirthdayCelebrationYear.collectAsState()
    val youtubeShortsState by viewModel.youtubeShortsState.collectAsState()
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showCloudSyncDialog by remember { mutableStateOf(false) }
    var showWatchSyncDialog by remember { mutableStateOf(false) }
    var showBirthdayPickerDialog by remember { mutableStateOf(false) }
    var showMathOptOutDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            LocalWatchSyncServer.ensureInitialized(context)
        }
    }

    fun openLockdownScreen() {
        try {
            val intent = Intent(context, LockdownActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.w("MainScreen", "Unable to start LockdownActivity", e)
        }
    }

    LaunchedEffect(
        focusSession.isRunning,
        focusSession.isLockdownMode,
        focusSession.isLockdownCompleted
    ) {
        if ((focusSession.isRunning && focusSession.isLockdownMode) || focusSession.isLockdownCompleted) {
            openLockdownScreen()
        }
    }

    BackHandler(enabled = currentTab != ApexNavDestination.DASHBOARD) {
        currentTab = ApexNavDestination.DASHBOARD
    }

    val showOnboardingOverlay = isOnboardingDialogOpen && activeBlockDecision?.shouldBlock != true

    if (showOnboardingOverlay) {
        GuidedOnboardingDialog(
            permissionsStatus = permissionsStatus,
            initialWeeklyBudgetMinutes = weeklyScreenTimeGoal.safeBudgetMinutes,
            onRefreshPermissions = { viewModel.refreshPermissions() },
            onCompleteOnboarding = { selectedMinutes ->
                viewModel.completeOnboarding(selectedMinutes)
            },
            onSkipOnboarding = {
                viewModel.dismissOnboarding()
            },
            apps = apps,
            onToggleAppBlocked = { pkg ->
                if (onboardingState.hasCompletedOnboarding) {
                    viewModel.requestToggleAppBlocked(pkg)
                } else {
                    viewModel.toggleAppBlocked(pkg)
                }
            },
            youtubeShortsState = youtubeShortsState,
            onToggleYouTubeShortsShield = { enabled ->
                if (onboardingState.hasCompletedOnboarding) {
                    viewModel.requestToggleYouTubeShortsShield(enabled)
                } else {
                    viewModel.setYouTubeShortsShieldEnabled(enabled)
                }
            },
            birthDateIso = birthDateIso,
            isBirthDateLocked = isBirthDateLocked,
            onOpenBirthdayPicker = { showBirthdayPickerDialog = true },
            isInitialSetup = !onboardingState.hasCompletedOnboarding,
            modifier = modifier
        )
    } else {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .background(MonoPureBlack)
        ) {
            val useSideRail = maxWidth >= 720.dp

        OpalAuroraBackdrop(
            isSessionActive = focusSession.isRunning,
            isPowerSaveMode = isPowerSaveMode
        )

        Row(modifier = Modifier.fillMaxSize()) {
            if (useSideRail) {
                ApexSideNavRail(
                    currentDestination = currentTab,
                    lastBlocksDestination = lastBlocksDestination,
                    onNavigate = { navigateTo(it) }
                )
            }

            Scaffold(
                bottomBar = {
                    val showMiniPill = focusSession.isRunning &&
                        currentTab != ApexNavDestination.DASHBOARD &&
                        currentTab != ApexNavDestination.FOCUS_TIMER
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val activeGem = remember(focusProgress) { focusProgress.activeFocusGem() }
                        LiveSessionMiniPill(
                            visible = showMiniPill,
                            focusSession = focusSession,
                            isPowerSaveMode = isPowerSaveMode,
                            gemTier = activeGem.tier,
                            gemGrowthLevel = activeGem.growthLevel,
                            onOpenFocusTab = { navigateTo(ApexNavDestination.FOCUS_TIMER) },
                            onTogglePause = {
                                if (focusSession.isPaused) {
                                    viewModel.resumeFocusSession()
                                } else {
                                    viewModel.pauseFocusSession()
                                }
                            },
                            modifier = if (useSideRail) {
                                Modifier
                                    .navigationBarsPadding()
                                    .padding(bottom = 12.dp)
                            } else {
                                Modifier
                            }
                        )
                        if (!useSideRail) {
                            ApexBottomNavBar(
                                currentDestination = currentTab,
                                lastBlocksDestination = lastBlocksDestination,
                                onNavigate = { navigateTo(it) }
                            )
                        }
                    }
                },
                containerColor = Color.Transparent,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("main_scaffold")
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Borderless Floating Opal Top Header — Centered Breathing Brand + Minimal Side Controls
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        // Left Action Slot: Live Focus Countdown Pill or Interactive Shield Count Chip
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.align(Alignment.CenterStart)
                        ) {
                            if (focusSession.isRunning && currentTab != ApexNavDestination.DASHBOARD) {
                                Surface(
                                    color = MonoSurfaceElevated.copy(alpha = 0.80f),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(0.9.dp, OpalActiveBorderBrush),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .opalSpringClickable(shape = RoundedCornerShape(14.dp)) {
                                            navigateTo(ApexNavDestination.FOCUS_TIMER)
                                        }
                                        .testTag("header_active_session_chip")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = "Active Focus Session",
                                            tint = AccentTeal,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = focusSession.formattedRemaining,
                                            color = MonoPureWhite,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = PrecisionMono,
                                            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
                                        )
                                    }
                                }
                            } else {
                                val blockedCount = apps.count { it.isBlocked }
                                Surface(
                                    color = MonoSurfaceElevated.copy(alpha = 0.72f),
                                    shape = CircleShape,
                                    border = BorderStroke(0.55.dp, OpalSpecularBorderBrush),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .opalSpringClickable(shape = CircleShape) {
                                            navigateTo(ApexNavDestination.SHIELD)
                                        }
                                        .testTag("header_shield_status_chip")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.5.dp)
                                                .clip(CircleShape)
                                                .background(if (blockedCount > 0) AccentTeal else OpalViolet)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "$blockedCount",
                                            color = MonoPureWhite,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = PrecisionMono,
                                            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
                                        )
                                    }
                                }
                            }
                        }

                        // Dead-Center Breathing Flowstate Brand Lockup
                        FlowstateBreathingBrandLogo(
                            isSessionActive = focusSession.isRunning,
                            isPowerSaveMode = isPowerSaveMode,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .testTag("header_brand_title")
                        )

                        // Right Action Slot: Clean Translucent Settings & Sync Icon Button
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .minimumInteractiveComponentSize()
                                .opalSpringClickable(shape = CircleShape) {
                                    showSettingsDialog = true
                                }
                                .testTag("open_settings_sheet_button")
                        ) {
                            Surface(
                                color = MonoSurfaceElevated.copy(alpha = 0.60f),
                                shape = CircleShape,
                                border = BorderStroke(
                                    width = 0.65.dp,
                                    brush = if (!permissionsStatus.isFullyConfigured || watchBridgeState.isRunning) {
                                        OpalActiveBorderBrush
                                    } else {
                                        OpalSpecularBorderBrush
                                    }
                                )
                            ) {
                                Box(modifier = Modifier.padding(9.dp)) {
                                    Icon(
                                        imageVector = Icons.Default.Tune,
                                        contentDescription = "Settings and Sync",
                                        tint = MonoPureWhite,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    if (!permissionsStatus.isFullyConfigured) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .align(Alignment.TopEnd)
                                                .clip(CircleShape)
                                                .background(AccentAmber)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Centered Scrollable Tab Content with directional spring + scale transitions
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        val primaryTab = OpalPrimaryTab.fromDestination(currentTab)
                        AnimatedContent(
                            targetState = primaryTab,
                            transitionSpec = {
                                val forward = targetState.ordinal >= initialState.ordinal
                                (slideInHorizontally(
                                    animationSpec = spring(
                                        dampingRatio = 0.85f,
                                        stiffness = Spring.StiffnessMediumLow
                                    ),
                                    initialOffsetX = { fullWidth ->
                                        if (forward) (fullWidth * 0.08f).toInt() else -(fullWidth * 0.08f).toInt()
                                    }
                                ) + fadeIn(animationSpec = tween(220)) + scaleIn(
                                    initialScale = 0.97f,
                                    animationSpec = tween(220)
                                )) togetherWith (slideOutHorizontally(
                                    animationSpec = tween(160),
                                    targetOffsetX = { fullWidth ->
                                        if (forward) -(fullWidth * 0.06f).toInt() else (fullWidth * 0.06f).toInt()
                                    }
                                ) + fadeOut(animationSpec = tween(140)))
                            },
                            label = "main_tab_transition",
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 640.dp)
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) { activePrimaryTab ->
                            when (activePrimaryTab) {
                                OpalPrimaryTab.HOME -> {
                                    DashboardTab(
                                        stats = stats,
                                        focusSession = focusSession,
                                        focusProgress = focusProgress,
                                        apps = apps,
                                        todayIntention = todayIntention,
                                        onSaveTodayIntention = { intention, mood, reflection ->
                                            viewModel.saveTodayIntention(intention, mood, reflection)
                                        },
                                        onOpenAppShield = { navigateTo(ApexNavDestination.SHIELD) },
                                        focusHistory = focusHistory,
                                        snoozedApps = snoozedApps,
                                        onToggleAppBlocked = { viewModel.requestToggleAppBlocked(it) },
                                        onSetAppDailyLimit = { pkg, mins -> viewModel.setAppDailyLimit(pkg, mins) },
                                        onRelockAppNow = { viewModel.relockAppNow(it) },
                                        onOpenProfileTab = { navigateTo(ApexNavDestination.STATS) },
                                        onCaptureAsteroid = { viewModel.captureAsteroid() },
                                        dailyBudgetMinutes = (weeklyScreenTimeGoal.safeBudgetMinutes / 7).coerceAtLeast(30),
                                        isPowerSaveMode = isPowerSaveMode
                                    )
                                }

                                OpalPrimaryTab.BLOCKS -> {
                                    BlocksTab(
                                        activeDestination = currentTab,
                                        onSelectDestination = { navigateTo(it) },
                                        apps = apps,
                                        routines = routines,
                                        focusSession = focusSession,
                                        focusProgress = focusProgress,
                                        permissionsStatus = permissionsStatus,
                                        activeShieldPreset = activeShieldPreset,
                                        snoozedApps = snoozedApps,
                                        snoozedDurations = snoozedDurations,
                                        appUnlockCooldowns = appUnlockCooldowns,
                                        appDailyUnlockCounts = appDailyUnlockCounts,
                                        todayIntention = todayIntention,
                                        breathState = breathState,
                                        isPowerSaveMode = isPowerSaveMode,
                                        onToggleAppBlocked = { viewModel.requestToggleAppBlocked(it) },
                                        onRefreshUsage = {
                                            viewModel.refreshPermissions()
                                            viewModel.refreshUsageStats(force = true)
                                        },
                                        onApplyShieldPreset = { viewModel.applyShieldPreset(it) },
                                        onSetAppDailyLimit = { pkg, mins -> viewModel.setAppDailyLimit(pkg, mins) },
                                        onRelockAppNow = { viewModel.relockAppNow(it) },
                                        onToggleRoutine = { id, enabled -> viewModel.toggleRoutine(id, enabled) },
                                        onDeleteRoutine = { id -> viewModel.deleteRoutine(id) },
                                        onAddRoutine = { routine -> viewModel.addOrUpdateRoutine(routine) },
                                        onRefreshApps = { viewModel.refreshInstalledApps() },
                                        onStartSession = { dur, mode, strict, lockdown, releaseOnCall, releaseOnWhatsApp ->
                                            viewModel.startFocusSession(
                                                durationMinutes = dur,
                                                mode = mode,
                                                isDeepFocus = strict,
                                                isLockdownMode = lockdown,
                                                releaseLockdownOnCall = releaseOnCall,
                                                releaseLockdownOnWhatsApp = releaseOnWhatsApp
                                            )
                                        },
                                        onPauseSession = { viewModel.pauseFocusSession() },
                                        onResumeSession = { viewModel.resumeFocusSession() },
                                        onStopSession = { viewModel.stopFocusSession() },
                                        onSetFocusIntensity = { viewModel.setFocusIntensity(it) },
                                        onEnterLockdown = { openLockdownScreen() },
                                        onReEnableLockdown = {
                                            viewModel.reEnableLockdownMode()
                                            openLockdownScreen()
                                        },
                                        onRefreshPermissions = { viewModel.refreshPermissions() },
                                        onSelectBreathPattern = { viewModel.selectBreathPattern(it) },
                                        onToggleBreathReset = { viewModel.toggleBreathReset() },
                                        youtubeShortsState = youtubeShortsState,
                                        onToggleYouTubeShortsShield = { viewModel.requestToggleYouTubeShortsShield(it) }
                                    )
                                }

                                OpalPrimaryTab.PROFILE -> {
                                    StatsTab(
                                        stats = stats,
                                        distractingUsage = distractingAppUsage,
                                        focusHistory = focusHistory,
                                        unlockReasonLogs = unlockReasonLogs,
                                        dailyScreenTime = dailyScreenTimeHistory,
                                        apps = apps,
                                        allAppDailyUsage = allAppDailyUsage,
                                        weeklyScreenTimeGoal = weeklyScreenTimeGoal,
                                        dailyFocusGoalMinutes = focusProgress.dailyFocusGoalMinutes,
                                        temptationsResistedToday = focusProgress.temptationsResistedToday,
                                        lifetimeTemptationsResisted = focusProgress.lifetimeTemptationsResisted,
                                        sortOrder = historySortOrder,
                                        permissionsStatus = permissionsStatus,
                                        onToggleSortOrder = { viewModel.toggleHistorySortOrder() },
                                        onRefreshUsage = {
                                            viewModel.refreshPermissions()
                                            viewModel.refreshUsageStats(force = true)
                                        },
                                        onUpdateWeeklyGoal = { budgetMins, alert80, alert100 ->
                                            viewModel.setWeeklyScreenTimeGoal(budgetMins, alert80, alert100)
                                        },
                                        onToggleAppBlocked = { pkg -> viewModel.requestToggleAppBlocked(pkg) },
                                        focusProgress = focusProgress,
                                        isWatchSyncRunning = watchBridgeState.isRunning,
                                        isPowerSaveMode = isPowerSaveMode,
                                        onEquipCapturedAsteroid = { asteroidId ->
                                            viewModel.equipCapturedAsteroid(asteroidId)
                                        },
                                        onOpenCloudSync = { showCloudSyncDialog = true },
                                        onOpenWatchSync = { showWatchSyncDialog = true },
                                        onOpenSetupGuide = { viewModel.reopenOnboarding() }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }

    // Unified Settings & Sync Sheet
    if (showSettingsDialog) {
        SettingsAndSyncDialog(
            permissionsStatus = permissionsStatus,
            isWatchSyncRunning = watchBridgeState.isRunning,
            dailyFocusGoalMinutes = focusProgress.dailyFocusGoalMinutes,
            birthDateIso = birthDateIso,
            isBirthDateLocked = isBirthDateLocked,
            isNonStudentMode = isNonStudentMode,
            onSetDailyFocusGoalMinutes = { viewModel.setDailyFocusGoalMinutes(it) },
            onOpenBirthdayPicker = { showBirthdayPickerDialog = true },
            onRequestDisableMath = { showMathOptOutDialog = true },
            onEnableMath = { viewModel.setNonStudentMode(false) },
            onOpenSetupGuide = { viewModel.reopenOnboarding() },
            onOpenWatchSync = { showWatchSyncDialog = true },
            onOpenCloudSync = { showCloudSyncDialog = true },
            onDismiss = { showSettingsDialog = false }
        )
    }

    // Universal Birthday Date Picker (every user gets annual notification + +1,000 bonus pts)
    if (showBirthdayPickerDialog) {
        BirthdayDateSheetDialog(
            onSaveBirthDate = { iso -> viewModel.saveBirthDate(iso) },
            onDismiss = { showBirthdayPickerDialog = false }
        )
    }

    // 3-Step Confirmation to Disable Math Solving (no DOB age gate)
    if (showMathOptOutDialog) {
        MathOptOutConfirmDialog(
            onConfirmDisableMath = {
                viewModel.setNonStudentMode(true)
                showMathOptOutDialog = false
            },
            onDismiss = { showMathOptOutDialog = false }
        )
    }

    // Annual In-App Happy Birthday Celebration Card
    if (pendingBirthdayCelebrationYear > 0) {
        BirthdayCelebrationDialog(
            year = pendingBirthdayCelebrationYear,
            totalPoints = focusProgress.displayTotalPoints,
            birthdayBonusPoints = focusProgress.birthdayBonusPoints,
            onDismiss = { viewModel.dismissBirthdayCelebration() }
        )
    }

    // Optional Hybrid Cloud Sync & Google Sign-In Dialog
    if (showCloudSyncDialog) {
        CloudSyncDialog(
            weeklyGoal = weeklyScreenTimeGoal,
            focusProgress = focusProgress,
            dailyScreenTime = dailyScreenTimeHistory,
            distractingUsage = distractingAppUsage,
            focusHistory = focusHistory,
            routines = routines,
            onApplyRestore = { payload -> viewModel.applyCloudRestore(payload) },
            onDismiss = { showCloudSyncDialog = false }
        )
    }

    // Direct Watch Wi-Fi Bridge for Unpaired Fossil Gen 6
    if (showWatchSyncDialog) {
        WatchSyncDialog(
            onDismiss = { showWatchSyncDialog = false }
        )
    }

    // Class 10 CBSE Maths Verification & Emergency Override Dialog when turning a shield OFF (never during first-time setup)
    if (!(isOnboardingDialogOpen && !onboardingState.hasCompletedOnboarding)) {
        shieldStudyChallenge?.let { activeChallenge ->
            StudyShieldChallengeDialog(
                challenge = activeChallenge,
                isPowerSaveMode = isPowerSaveMode,
                onAttachPhotos = { uris -> viewModel.attachChallengePhotos(uris) },
                onRemovePhoto = { uri -> viewModel.removeChallengePhoto(uri) },
                onSwapQuestion = { viewModel.swapChallengeQuestion() },
                onSubmitSolution = { viewModel.submitMathSolutionForVerification() },
                onUseDayPassInstead = { viewModel.useDailyBreakPassInsteadOfShieldOff() },
                onEmergencyOverride = { reason -> viewModel.confirmEmergencyShieldOverride(reason) },
                onDismiss = { viewModel.dismissShieldStudyChallenge() }
            )
        }
    }

    // Full-Screen App Blocker Dialog
    if (activeBlockDecision?.shouldBlock == true) {
        val pkg = simulatedForegroundApp?.packageName.orEmpty()
        val nowMs = System.currentTimeMillis()
        val cooldownMillis = ((appUnlockCooldowns[pkg] ?: 0L) - nowMs).coerceAtLeast(0L)
        val blockerGem = remember(focusProgress) { focusProgress.activeFocusGem() }
        OpalBreathingShieldDialog(
            blockedApp = simulatedForegroundApp,
            reason = activeBlockDecision?.reason ?: "Focus curfew in effect",
            isStrictLock = activeBlockDecision?.isStrictLock ?: false,
            snoozePassesRemaining = focusProgress.emergencySnoozePasses,
            isTimeLimitExpired = isTimeLimitReblock,
            requiredBreathingSeconds = viewModel.getRequiredBreathingSeconds(pkg),
            cooldownRemainingMillis = cooldownMillis,
            totalDailyPasses = DEFAULT_DAILY_BREAK_PASSES,
            gemTier = blockerGem.tier,
            gemGrowthLevel = blockerGem.growthLevel,
            isPowerSaveMode = isPowerSaveMode,
            emergencyOverridesRemainingToday = focusProgress.remainingEmergencyOverridesToday,
            maxDailyEmergencyOverrides = DEFAULT_DAILY_EMERGENCY_OVERRIDES,
            isNonStudentMode = isNonStudentMode,
            onOpenMathOptOut = { showMathOptOutDialog = true },
            onStayFocused = {
                viewModel.recordTemptationResisted(simulatedForegroundApp?.appName)
                viewModel.dismissSimulation()
            },
            onTakeBreak = { mins, unlockReason ->
                viewModel.grantTemporaryBreak(pkg, mins, unlockReason, fromInAppSimulation = true)
            },
            onEmergencyOverride = { emergencyReason ->
                viewModel.confirmEmergencyOverrideFromBlocker(pkg, emergencyReason)
            }
        )
    }
}

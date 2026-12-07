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
import com.example.model.SessionMode
import com.example.ui.components.ApexBottomNavBar
import com.example.ui.components.ApexNavDestination
import com.example.ui.components.ApexSideNavRail
import com.example.ui.components.CloudSyncDialog
import com.example.ui.components.FlowstateBreathingBrandLogo
import com.example.ui.components.GuidedOnboardingDialog
import com.example.ui.components.OpalAuroraBackdrop
import com.example.ui.components.OpalBreathingShieldDialog
import com.example.ui.components.OpalGlassSurface
import com.example.ui.components.SettingsAndSyncDialog
import com.example.ui.components.WatchSyncDialog
import com.example.ui.components.opalSpringClickable
import com.example.ui.lockdown.LockdownActivity
import com.example.ui.tabs.DashboardTab
import com.example.ui.tabs.RoutinesTab
import com.example.ui.tabs.ShieldTab
import com.example.ui.tabs.StatsTab
import com.example.ui.tabs.TimerTab
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.OpalActiveBorderBrush
import com.example.ui.theme.OpalSpecularBorderBrush
import com.example.ui.theme.OpalViolet
import com.example.ui.theme.PrecisionMono
import com.example.wearsync.LocalWatchSyncServer
import com.example.widget.FlowstateWidgetNavigation

@Composable
fun MainScreen(
    viewModel: OpalViewModel,
    modifier: Modifier = Modifier,
    requestedWidgetTab: String? = null,
    onConsumeWidgetTab: () -> Unit = {}
) {
    var currentTab by remember { mutableStateOf(ApexNavDestination.DASHBOARD) }

    LaunchedEffect(requestedWidgetTab) {
        when (requestedWidgetTab) {
            "focus_timer" -> currentTab = ApexNavDestination.FOCUS_TIMER
            "stats" -> currentTab = ApexNavDestination.STATS
            "dashboard" -> currentTab = ApexNavDestination.DASHBOARD
            FlowstateWidgetNavigation.TAB_SHIELD -> currentTab = ApexNavDestination.SHIELD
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
    val unlockReasonLogs by viewModel.unlockReasonLogs.collectAsState()
    val isTimeLimitReblock by viewModel.isTimeLimitReblock.collectAsState()
    val isPowerSaveMode by viewModel.isPowerSaveMode.collectAsState()
    val snoozedApps by viewModel.snoozedApps.collectAsState()
    val appUnlockCooldowns by viewModel.appUnlockCooldowns.collectAsState()
    val appDailyUnlockCounts by viewModel.appDailyUnlockCounts.collectAsState()
    val activeShieldPreset by viewModel.activeShieldPreset.collectAsState()
    val watchBridgeState by LocalWatchSyncServer.state.collectAsState()
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showCloudSyncDialog by remember { mutableStateOf(false) }
    var showWatchSyncDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        LocalWatchSyncServer.ensureInitialized(context)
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
                    onNavigate = { currentTab = it }
                )
            }

            Scaffold(
                bottomBar = {
                    if (!useSideRail) {
                        ApexBottomNavBar(
                            currentDestination = currentTab,
                            onNavigate = { currentTab = it }
                        )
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
                        .padding(innerPadding)
                        .statusBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Floating Opal Smoked-Glass Top Header — Centered Breathing Brand + Minimal Side Controls
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        OpalGlassSurface(
                            shape = RoundedCornerShape(22.dp),
                            highlighted = focusSession.isRunning,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                // Left Action Slot: Minimal Live Status Beacon or Active Countdown
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.align(Alignment.CenterStart)
                                ) {
                                    if (focusSession.isRunning) {
                                        Surface(
                                            color = MonoSurfaceElevated,
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(0.9.dp, OpalActiveBorderBrush)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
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
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Black,
                                                    fontFamily = PrecisionMono
                                                )
                                            }
                                        }
                                    } else {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.radialGradient(
                                                        listOf(
                                                            AccentTeal.copy(alpha = 0.22f),
                                                            OpalViolet.copy(alpha = 0.10f),
                                                            MonoSurfaceElevated
                                                        )
                                                    )
                                                )
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(AccentTeal)
                                            )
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

                                // Right Action Slot: Single Clean Settings & Sync Button
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .minimumInteractiveComponentSize()
                                        .opalSpringClickable(shape = RoundedCornerShape(12.dp)) {
                                            showSettingsDialog = true
                                        }
                                        .testTag("open_settings_sheet_button")
                                ) {
                                    Surface(
                                        color = MonoSurfaceElevated,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            width = 0.8.dp,
                                            brush = if (!permissionsStatus.isFullyConfigured || watchBridgeState.isRunning) {
                                                OpalActiveBorderBrush
                                            } else {
                                                OpalSpecularBorderBrush
                                            }
                                        )
                                    ) {
                                        Box(modifier = Modifier.padding(8.dp)) {
                                            Icon(
                                                imageVector = Icons.Default.Tune,
                                                contentDescription = "Settings and Sync",
                                                tint = MonoPureWhite,
                                                modifier = Modifier.size(16.dp)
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
                        }
                    }

                    // Centered Scrollable Tab Content with directional spring + scale transitions
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        AnimatedContent(
                            targetState = currentTab,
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
                        ) { activeTab ->
                            when (activeTab) {
                                ApexNavDestination.DASHBOARD -> {
                                    DashboardTab(
                                        stats = stats,
                                        focusSession = focusSession,
                                        focusProgress = focusProgress,
                                        apps = apps,
                                        onStartQuickSession = {
                                            if (!focusSession.isRunning) {
                                                viewModel.startFocusSession(
                                                    durationMinutes = 25,
                                                    mode = SessionMode.DEEP_WORK,
                                                    isDeepFocus = true,
                                                    isLockdownMode = true
                                                )
                                            } else {
                                                openLockdownScreen()
                                            }
                                            currentTab = ApexNavDestination.FOCUS_TIMER
                                        },
                                        onOpenAppShield = { currentTab = ApexNavDestination.SHIELD },
                                        focusHistory = focusHistory,
                                        isPowerSaveMode = isPowerSaveMode
                                    )
                                }

                                ApexNavDestination.FOCUS_TIMER -> {
                                    TimerTab(
                                        focusSession = focusSession,
                                        focusProgress = focusProgress,
                                        permissionsStatus = permissionsStatus,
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
                                        isPowerSaveMode = isPowerSaveMode
                                    )
                                }

                                ApexNavDestination.STATS -> {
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
                                        onToggleAppBlocked = { pkg -> viewModel.toggleAppBlocked(pkg) }
                                    )
                                }

                                ApexNavDestination.ROUTINES -> {
                                    RoutinesTab(
                                        routines = routines,
                                        apps = apps,
                                        onToggleRoutine = { id, enabled -> viewModel.toggleRoutine(id, enabled) },
                                        onDeleteRoutine = { id -> viewModel.deleteRoutine(id) },
                                        onAddRoutine = { routine -> viewModel.addOrUpdateRoutine(routine) },
                                        onRefreshApps = { viewModel.refreshInstalledApps() }
                                    )
                                }

                                ApexNavDestination.SHIELD -> {
                                    ShieldTab(
                                        apps = apps,
                                        focusProgress = focusProgress,
                                        permissionsStatus = permissionsStatus,
                                        onToggleAppBlocked = { viewModel.toggleAppBlocked(it) },
                                        onRefreshUsage = {
                                            viewModel.refreshPermissions()
                                            viewModel.refreshUsageStats(force = true)
                                        },
                                        activeShieldPreset = activeShieldPreset,
                                        snoozedApps = snoozedApps,
                                        appUnlockCooldowns = appUnlockCooldowns,
                                        appDailyUnlockCounts = appDailyUnlockCounts,
                                        onApplyShieldPreset = { viewModel.applyShieldPreset(it) },
                                        onSetAppDailyLimit = { pkg, mins -> viewModel.setAppDailyLimit(pkg, mins) },
                                        onRelockAppNow = { viewModel.relockAppNow(it) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Full-Screen Guided First-Launch Onboarding & Setup Wizard
    if (isOnboardingDialogOpen && activeBlockDecision?.shouldBlock != true) {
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
            onToggleAppBlocked = { pkg -> viewModel.toggleAppBlocked(pkg) }
        )
    }

    // Unified Settings & Sync Sheet
    if (showSettingsDialog) {
        SettingsAndSyncDialog(
            permissionsStatus = permissionsStatus,
            isWatchSyncRunning = watchBridgeState.isRunning,
            dailyFocusGoalMinutes = focusProgress.dailyFocusGoalMinutes,
            onSetDailyFocusGoalMinutes = { viewModel.setDailyFocusGoalMinutes(it) },
            onOpenSetupGuide = { viewModel.reopenOnboarding() },
            onOpenWatchSync = { showWatchSyncDialog = true },
            onOpenCloudSync = { showCloudSyncDialog = true },
            onDismiss = { showSettingsDialog = false }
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

    // Full-Screen App Blocker Dialog
    if (activeBlockDecision?.shouldBlock == true) {
        val pkg = simulatedForegroundApp?.packageName.orEmpty()
        val nowMs = System.currentTimeMillis()
        val cooldownMillis = ((appUnlockCooldowns[pkg] ?: 0L) - nowMs).coerceAtLeast(0L)
        OpalBreathingShieldDialog(
            blockedApp = simulatedForegroundApp,
            reason = activeBlockDecision?.reason ?: "Focus curfew in effect",
            isStrictLock = activeBlockDecision?.isStrictLock ?: false,
            snoozePassesRemaining = focusProgress.emergencySnoozePasses,
            isTimeLimitExpired = isTimeLimitReblock,
            requiredBreathingSeconds = viewModel.getRequiredBreathingSeconds(pkg),
            cooldownRemainingMillis = cooldownMillis,
            totalDailyPasses = DEFAULT_DAILY_BREAK_PASSES,
            isPowerSaveMode = isPowerSaveMode,
            onStayFocused = {
                viewModel.recordTemptationResisted(simulatedForegroundApp?.appName)
                viewModel.dismissSimulation()
            },
            onTakeBreak = { mins, unlockReason ->
                viewModel.grantTemporaryBreak(pkg, mins, unlockReason, fromInAppSimulation = true)
            }
        )
    }
}

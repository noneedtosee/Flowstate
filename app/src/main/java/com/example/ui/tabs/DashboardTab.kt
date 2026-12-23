package com.example.ui.tabs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppItem
import com.example.model.DailyIntentionEntry
import com.example.model.DailyScreenTimeStats
import com.example.model.FocusProgressState
import com.example.model.FocusSession
import com.example.model.FocusTimerHistoryEntry
import com.example.model.IntentionMood
import com.example.model.computeFocusDurationStreak
import com.example.ui.components.AppDailyLimitEditorSheet
import com.example.ui.components.AppPackageIcon
import com.example.ui.components.DailyIntentionReflectionCard
import com.example.ui.components.HomeAppQuickActionSheet
import com.example.ui.components.OpalGlassSurface
import com.example.ui.components.OpalHeroDialSection
import com.example.ui.components.OpalStaggeredReveal
import com.example.ui.components.opalSpringClickable
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberSoft
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentCoralSoft
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.BrandDisplay
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoOffWhite
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurfaceHighlight
import com.example.ui.theme.OpalPrismLinearBrush
import com.example.ui.theme.PrecisionMono

@Composable
fun DashboardTab(
    stats: DailyScreenTimeStats,
    focusSession: FocusSession,
    focusProgress: FocusProgressState,
    apps: List<AppItem>,
    todayIntention: DailyIntentionEntry,
    onSaveTodayIntention: (String, IntentionMood, String) -> Unit,
    onOpenAppShield: () -> Unit,
    focusHistory: List<FocusTimerHistoryEntry> = emptyList(),
    snoozedApps: Map<String, Long> = emptyMap(),
    onToggleAppBlocked: (String) -> Unit = {},
    onSetAppDailyLimit: (String, Int) -> Unit = { _, _ -> },
    onRelockAppNow: (String) -> Unit = {},
    onOpenProfileTab: () -> Unit = {},
    onCaptureAsteroid: () -> Int = { 0 },
    dailyBudgetMinutes: Int = 240,
    isPowerSaveMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var quickActionAppPackage by remember { mutableStateOf<String?>(null) }
    var limitEditorAppPackage by remember { mutableStateOf<String?>(null) }

    val liveElapsedSeconds = if (focusSession.isRunning) {
        (focusSession.totalSeconds - focusSession.remainingSeconds).coerceAtLeast(0)
    } else {
        0
    }
    val streakSummary = remember(
        focusHistory,
        focusProgress.dailyFocusGoalMinutes,
        liveElapsedSeconds
    ) {
        computeFocusDurationStreak(
            focusEntries = focusHistory,
            dailyGoalMinutes = focusProgress.dailyFocusGoalMinutes,
            liveElapsedTodaySeconds = liveElapsedSeconds
        )
    }

    val topAppMaxMinutes = remember(apps) {
        (apps.take(4).maxOfOrNull { it.usageMinutesToday } ?: 1).coerceAtLeast(1)
    }
    val shieldedAppsCount = remember(apps) { apps.count { it.isBlocked } }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_tab"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Borderless Opal Home Hero floating over Cosmic Aurora Starfield
        OpalStaggeredReveal(index = 0) {
            OpalHeroDialSection(
                stats = stats,
                focusSession = focusSession,
                focusProgress = focusProgress,
                dailyBudgetMinutes = dailyBudgetMinutes,
                streakDays = streakSummary.currentStreakDays,
                shieldedAppsCount = shieldedAppsCount,
                onOpenProfileTab = onOpenProfileTab,
                onOpenAppShield = onOpenAppShield,
                onCaptureAsteroid = onCaptureAsteroid,
                isPowerSaveMode = isPowerSaveMode
            )
        }

        // 2. Collapsible Daily Anchor (Intention & Reflection)
        OpalStaggeredReveal(index = 1) {
            DailyIntentionReflectionCard(
                entry = todayIntention,
                onSaveEntry = onSaveTodayIntention
            )
        }

        // 3. Interactive Today's Screen Time & Most Used Apps Card
        OpalStaggeredReveal(index = 2) {
            OpalGlassSurface(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_top_apps_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "TODAY'S TIMELINE",
                                color = AccentTeal,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = PrecisionMono,
                                letterSpacing = 1.0.sp
                            )
                            Text(
                                text = "Most Used Apps",
                                color = MonoPureWhite,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = BrandDisplay
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .opalSpringClickable(shape = RoundedCornerShape(10.dp)) {
                                        onOpenProfileTab()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                    .testTag("dashboard_view_profile_timeline_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BarChart,
                                    contentDescription = "View Timeline",
                                    tint = MonoSilver,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Timeline",
                                    color = MonoSilver,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = EditorialSans
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .opalSpringClickable(shape = RoundedCornerShape(10.dp)) {
                                        onOpenAppShield()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                    .testTag("dashboard_manage_shield_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Security,
                                    contentDescription = "Manage Shield",
                                    tint = AccentTeal,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Shield",
                                    color = AccentTeal,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = EditorialSans
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (apps.isEmpty()) {
                        Text(
                            text = "No apps synced yet. Open Blocks to configure Shield.",
                            color = MonoMuted,
                            fontSize = 12.sp,
                            fontFamily = EditorialSans,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        val nowMillis = System.currentTimeMillis()
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            apps.take(4).forEach { app ->
                                val snoozeUntil = snoozedApps[app.packageName]
                                val isOnBreak = snoozeUntil != null && snoozeUntil > nowMillis
                                val minsRemaining = if (isOnBreak) {
                                    (((snoozeUntil!! - nowMillis) + 59_999L) / 60_000L).coerceAtLeast(1L)
                                } else {
                                    0L
                                }
                                val isNearLimit = app.dailyLimitMinutes > 0 &&
                                    !app.isLimitExceeded &&
                                    app.usageMinutesToday >= (app.dailyLimitMinutes * 0.8f)

                                val usageRatio = if (app.dailyLimitMinutes > 0) {
                                    (app.usageMinutesToday.toFloat() / app.dailyLimitMinutes.toFloat())
                                        .coerceIn(0.06f, 1f)
                                } else {
                                    (app.usageMinutesToday.toFloat() / topAppMaxMinutes.toFloat())
                                        .coerceIn(0.06f, 1f)
                                }

                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .opalSpringClickable(shape = RoundedCornerShape(14.dp)) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            quickActionAppPackage = app.packageName
                                        }
                                        .padding(horizontal = 4.dp, vertical = 6.dp)
                                        .testTag("home_top_app_row_${app.packageName}")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            AppPackageIcon(
                                                packageName = app.packageName,
                                                appName = app.appName,
                                                size = 36.dp,
                                                cornerRadius = 11.dp,
                                                badgeColor = when {
                                                    isOnBreak -> AccentAmber
                                                    app.isLimitExceeded -> AccentCoral
                                                    else -> AccentTeal
                                                },
                                                showStatusDot = app.isBlocked || isOnBreak
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = app.appName,
                                                        color = MonoOffWhite,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontFamily = EditorialSans,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    val statusChip = when {
                                                        isOnBreak -> Triple("BREAK ${minsRemaining}M", AccentAmber, AccentAmberSoft)
                                                        app.isLimitExceeded -> Triple("OVER LIMIT", AccentCoral, AccentCoralSoft)
                                                        app.isBlocked -> Triple("SHIELDED", AccentTeal, AccentTealSoft)
                                                        else -> null
                                                    }
                                                    if (statusChip != null) {
                                                        Surface(
                                                            color = statusChip.third,
                                                            shape = RoundedCornerShape(6.dp),
                                                            border = BorderStroke(0.55.dp, statusChip.second.copy(alpha = 0.45f))
                                                        ) {
                                                            Text(
                                                                text = statusChip.first,
                                                                color = statusChip.second,
                                                                fontSize = 8.sp,
                                                                fontWeight = FontWeight.Black,
                                                                fontFamily = PrecisionMono,
                                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                val subLabel = if (app.dailyLimitMinutes > 0) {
                                                    "${app.category.displayName} • ${app.dailyLimitMinutes}m limit"
                                                } else {
                                                    "${app.category.displayName} • Tap for Shield & Limit"
                                                }
                                                Text(
                                                    text = subLabel,
                                                    color = MonoMuted,
                                                    fontSize = 10.sp,
                                                    fontFamily = EditorialSans,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = if (app.dailyLimitMinutes > 0) {
                                                    "${app.usageMinutesToday}/${app.dailyLimitMinutes}m"
                                                } else {
                                                    "${app.usageMinutesToday} min"
                                                },
                                                color = when {
                                                    app.isLimitExceeded -> AccentCoral
                                                    isNearLimit -> AccentAmber
                                                    else -> MonoSilver
                                                },
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = PrecisionMono,
                                                style = TextStyle(fontFeatureSettings = "tnum")
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                contentDescription = "Manage ${app.appName}",
                                                tint = MonoMuted,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(MonoSurfaceHighlight)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(usageRatio)
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(
                                                    when {
                                                        app.isLimitExceeded -> Brush.horizontalGradient(listOf(AccentCoral, AccentCoral))
                                                        isOnBreak || isNearLimit -> Brush.horizontalGradient(listOf(AccentAmber, AccentAmber))
                                                        else -> OpalPrismLinearBrush
                                                    }
                                                )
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

    // Quick Action Sheet for Tapped Most Used App
    val selectedQuickActionApp = quickActionAppPackage?.let { pkg ->
        apps.firstOrNull { it.packageName == pkg }
    }
    if (selectedQuickActionApp != null) {
        HomeAppQuickActionSheet(
            app = selectedQuickActionApp,
            snoozedUntilMillis = snoozedApps[selectedQuickActionApp.packageName],
            onToggleBlocked = { onToggleAppBlocked(selectedQuickActionApp.packageName) },
            onEditDailyLimit = {
                val pkg = selectedQuickActionApp.packageName
                quickActionAppPackage = null
                limitEditorAppPackage = pkg
            },
            onRelockNow = { onRelockAppNow(selectedQuickActionApp.packageName) },
            onOpenBlocksTab = onOpenAppShield,
            onDismiss = { quickActionAppPackage = null }
        )
    }

    // Shared Daily Allowance Limit Editor Launched Directly from Home
    val selectedLimitEditorApp = limitEditorAppPackage?.let { pkg ->
        apps.firstOrNull { it.packageName == pkg }
    }
    if (selectedLimitEditorApp != null) {
        AppDailyLimitEditorSheet(
            app = selectedLimitEditorApp,
            onSaveLimit = { newMinutes ->
                onSetAppDailyLimit(selectedLimitEditorApp.packageName, newMinutes)
                limitEditorAppPackage = null
            },
            onDismiss = { limitEditorAppPackage = null }
        )
    }
}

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AmbientSoundscapeState
import com.example.model.AppItem
import com.example.model.BreathPattern
import com.example.model.DailyIntentionEntry
import com.example.model.DailyScreenTimeStats
import com.example.model.FocusProgressState
import com.example.model.FocusSession
import com.example.model.FocusTimerHistoryEntry
import com.example.model.GuidedBreathState
import com.example.model.IntentionMood
import com.example.model.computeFocusDurationStreak
import com.example.ui.components.AppPackageIcon
import com.example.ui.components.DailyIntentionReflectionCard
import com.example.ui.components.OpalGlassSurface
import com.example.ui.components.OpalHeroDialSection
import com.example.ui.components.OpalStaggeredReveal
import com.example.ui.components.opalSpringClickable
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoDim
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoOffWhite
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.MonoSurfaceHighlight
import com.example.ui.theme.OpalMint
import com.example.ui.theme.OpalPrismLinearBrush
import com.example.ui.theme.PrecisionMono

@Composable
fun DashboardTab(
    stats: DailyScreenTimeStats,
    focusSession: FocusSession,
    focusProgress: FocusProgressState,
    apps: List<AppItem>,
    todayIntention: DailyIntentionEntry,
    breathState: GuidedBreathState,
    soundscapeState: AmbientSoundscapeState,
    onSaveTodayIntention: (String, IntentionMood, String) -> Unit,
    onSelectBreathPattern: (BreathPattern) -> Unit,
    onToggleBreathReset: () -> Unit,
    onCycleSoundscapeTrack: () -> Unit,
    onToggleSoundscapePlay: () -> Unit,
    onOpenFocusTab: () -> Unit,
    onOpenAppShield: () -> Unit,
    focusHistory: List<FocusTimerHistoryEntry> = emptyList(),
    onOpenQuickStartSheet: () -> Unit = onOpenFocusTab,
    onOpenProfileTab: () -> Unit = {},
    isPowerSaveMode: Boolean = false,
    modifier: Modifier = Modifier
) {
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

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_tab"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Opal Home Hero (3D Focus Gem + Pedestal, Score Ring, Screen Time / Time Saved, Start CTA)
        OpalStaggeredReveal(index = 0) {
            OpalHeroDialSection(
                stats = stats,
                focusSession = focusSession,
                focusProgress = focusProgress,
                todayIntention = todayIntention,
                breathState = breathState,
                soundscapeState = soundscapeState,
                onSelectBreathPattern = onSelectBreathPattern,
                onToggleBreathReset = onToggleBreathReset,
                onCycleSoundscapeTrack = onCycleSoundscapeTrack,
                onToggleSoundscapePlay = onToggleSoundscapePlay,
                onOpenFocusTab = onOpenFocusTab,
                streakDays = streakSummary.currentStreakDays,
                onOpenQuickStartSheet = onOpenQuickStartSheet,
                isPowerSaveMode = isPowerSaveMode
            )
        }

        // 2. Active Session / Shield Presence Strip
        OpalStaggeredReveal(index = 1) {
            OpalGlassSurface(
                shape = RoundedCornerShape(18.dp),
                highlighted = focusSession.isRunning,
                modifier = Modifier
                    .fillMaxWidth()
                    .opalSpringClickable(shape = RoundedCornerShape(18.dp)) {
                        if (focusSession.isRunning) onOpenFocusTab() else onOpenAppShield()
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (focusSession.isRunning) OpalMint else AccentTeal)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (focusSession.isRunning) {
                                    "Active Session • ${focusSession.formattedRemaining}"
                                } else {
                                    "${apps.count { it.isBlocked }} Apps Shielded"
                                },
                                color = MonoPureWhite,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = EditorialSans
                            )
                            Text(
                                text = if (focusSession.isRunning) {
                                    "${focusSession.mode.title} • Tap to manage"
                                } else {
                                    "${focusProgress.emergencySnoozePasses} daily break passes left"
                                },
                                color = MonoMuted,
                                fontSize = 11.sp,
                                fontFamily = EditorialSans
                            )
                        }
                    }

                    Surface(
                        color = AccentTealSoft,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.65.dp, AccentTeal.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = if (focusSession.isRunning) "Open" else "Blocks",
                            color = AccentTeal,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = EditorialSans,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // 3. Today's Intention & Reflection Card
        OpalStaggeredReveal(index = 2) {
            DailyIntentionReflectionCard(
                entry = todayIntention,
                onSaveEntry = onSaveTodayIntention
            )
        }

        // 4. Today's Screen Time & Top Distractions Card
        OpalStaggeredReveal(index = 3) {
            OpalGlassSurface(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_top_apps_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "TODAY'S TIMELINE",
                                color = MonoMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PrecisionMono,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = "Most Used Apps",
                                color = MonoPureWhite,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = EditorialSans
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
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            apps.take(4).forEach { app ->
                                val usageRatio = (app.usageMinutesToday.toFloat() / topAppMaxMinutes.toFloat())
                                    .coerceIn(0.06f, 1f)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                                size = 34.dp,
                                                cornerRadius = 11.dp,
                                                badgeColor = if (app.isLimitExceeded) AccentCoral else AccentTeal,
                                                showStatusDot = app.isBlocked
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = app.appName,
                                                    color = MonoOffWhite,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontFamily = EditorialSans,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                val subLabel = when {
                                                    app.isLimitExceeded -> "Daily limit reached"
                                                    app.isBlocked -> "Shielded • ${app.category.displayName}"
                                                    else -> app.category.displayName
                                                }
                                                Text(
                                                    text = subLabel,
                                                    color = if (app.isLimitExceeded) AccentCoral else MonoMuted,
                                                    fontSize = 10.sp,
                                                    fontFamily = EditorialSans,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        Text(
                                            text = "${app.usageMinutesToday} min",
                                            color = if (app.isLimitExceeded) AccentCoral else MonoSilver,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = PrecisionMono,
                                            style = TextStyle(fontFeatureSettings = "tnum")
                                        )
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
                                                    if (app.isLimitExceeded) {
                                                        Brush.horizontalGradient(listOf(AccentCoral, AccentCoral))
                                                    } else {
                                                        OpalPrismLinearBrush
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
}

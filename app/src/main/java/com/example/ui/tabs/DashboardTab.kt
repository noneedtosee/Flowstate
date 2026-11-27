package com.example.ui.tabs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PhonelinkLock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppItem
import com.example.model.DailyScreenTimeStats
import com.example.model.FocusProgressState
import com.example.model.FocusSession
import com.example.model.FocusTimerHistoryEntry
import com.example.model.computeFocusDurationStreak
import com.example.model.formatSummaryMinutes
import com.example.model.summarizeFocusHistory
import com.example.ui.components.DailyFocusGoalCard
import com.example.ui.components.FocusStreakCard
import com.example.ui.components.OpalHeroDialSection
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoBorderHairline
import com.example.ui.theme.MonoBorderStrong
import com.example.ui.theme.MonoDim
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoOffWhite
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurface
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.MonoSurfaceHighlight
import com.example.ui.theme.PrecisionMono

@Composable
fun DashboardTab(
    stats: DailyScreenTimeStats,
    focusSession: FocusSession,
    focusProgress: FocusProgressState,
    apps: List<AppItem>,
    onStartQuickSession: () -> Unit,
    onClaimDailyCheckIn: () -> Unit,
    onOpenAppShield: () -> Unit,
    onOpenStats: () -> Unit = {},
    focusHistory: List<FocusTimerHistoryEntry> = emptyList(),
    onOpenFocusTimer: () -> Unit = {},
    onSetDailyFocusGoalMinutes: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val historySummary = remember(focusHistory) {
        summarizeFocusHistory(focusHistory)
    }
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
        // 1. Calm Live Status Strip
        Surface(
            color = MonoSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(
                0.8.dp,
                if (focusSession.isRunning) AccentTeal.copy(alpha = 0.55f) else MonoBorderHairline
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (focusSession.isRunning) AccentTeal else MonoSilver)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (focusSession.isRunning) "Focus Session Active" else "Shield Armed",
                        color = MonoPureWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = EditorialSans
                    )
                }

                Surface(
                    color = if (streakSummary.currentStreakDays > 0) AccentTealSoft else MonoSurfaceElevated,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "${streakSummary.currentStreakDays} DAY STREAK",
                        color = if (streakSummary.currentStreakDays > 0) AccentTeal else MonoSilver,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PrecisionMono,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // 2. Hero Focus Dial Section (Above the Fold)
        OpalHeroDialSection(
            stats = stats,
            focusSession = focusSession,
            focusProgress = focusProgress,
            onStartQuickSession = onStartQuickSession
        )

        // 3. Quick Phone Lockdown + Daily Check-In / Quick Actions
        Surface(
            color = MonoSurfaceElevated,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(
                width = 0.8.dp,
                color = if (focusSession.isRunning) AccentTeal else MonoBorderStrong
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dashboard_lockdown_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (focusSession.isRunning) AccentTealSoft else MonoSurface)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhonelinkLock,
                            contentDescription = "Phone Lockdown",
                            tint = if (focusSession.isRunning) AccentTeal else MonoPureWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (focusSession.isRunning) {
                                "Lockdown Active • ${focusSession.formattedRemaining}"
                            } else {
                                "Phone Lockdown"
                            },
                            color = MonoPureWhite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = EditorialSans
                        )
                        Text(
                            text = "Auto-unlocks on incoming call & WhatsApp",
                            color = MonoMuted,
                            fontSize = 11.sp,
                            fontFamily = EditorialSans
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Button(
                    onClick = onStartQuickSession,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (focusSession.isRunning) AccentTeal else MonoPureWhite,
                        contentColor = MonoPureBlack
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("dashboard_start_lockdown_button")
                ) {
                    Text(
                        text = if (focusSession.isRunning) "VIEW LOCK" else "LOCK 25M",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono
                    )
                }
            }
        }

        // Daily Focus Check-In Action (when unclaimed) or Quick Navigation Shortcuts
        if (!focusProgress.hasClaimedDailyCheckInToday()) {
            Surface(
                color = AccentTealSoft,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(0.8.dp, AccentTeal.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onClaimDailyCheckIn() }
                    .testTag("dashboard_daily_checkin_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Daily Check-In",
                            tint = AccentTeal,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Claim Daily Focus Check-In",
                                color = MonoPureWhite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = EditorialSans
                            )
                            Text(
                                text = "Earn +30 bonus points toward today's clarity goal",
                                color = MonoSilver,
                                fontSize = 11.sp,
                                fontFamily = EditorialSans
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        color = AccentTeal,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "+30 PTS",
                            color = MonoPureBlack,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // 4. Focus Streak Counter Card
        FocusStreakCard(
            streakSummary = streakSummary,
            onSetDailyFocusGoalMinutes = onSetDailyFocusGoalMinutes,
            onOpenFocusTimer = onOpenFocusTimer
        )

        // 5. Daily Focus Goal Progress Card
        DailyFocusGoalCard(focusProgress = focusProgress)

        // 6. Focus Log Quick Entry
        Surface(
            color = MonoSurface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(0.8.dp, MonoBorderHairline),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(16.dp))
                .clickable { onOpenStats() }
                .testTag("dashboard_focus_history_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = "Focus Timer Usage Summary",
                        tint = AccentTeal,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Focus Log • ${historySummary.totalUses} ${if (historySummary.totalUses == 1) "session" else "sessions"}",
                            color = MonoPureWhite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = EditorialSans
                        )
                        Text(
                            text = "Focused ${formatSummaryMinutes(historySummary.totalActualSeconds)} / ${formatSummaryMinutes(historySummary.totalIntendedSeconds)} intended",
                            color = MonoMuted,
                            fontSize = 11.sp,
                            fontFamily = EditorialSans
                        )
                    }
                }

                Text(
                    text = "Stats ›",
                    color = AccentTeal,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = EditorialSans
                )
            }
        }

        // 7. Installed Apps Usage Glance
        Surface(
            color = MonoSurface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(0.8.dp, MonoBorderHairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Most Used Apps Today",
                        color = MonoPureWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = EditorialSans
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenAppShield() }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = "Manage Shield",
                            tint = AccentTeal,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Manage Shield",
                            color = AccentTeal,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = EditorialSans
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (apps.isEmpty()) {
                    Text(
                        text = "No apps synced yet. Open Shield to scan installed apps.",
                        color = MonoMuted,
                        fontSize = 12.sp,
                        fontFamily = EditorialSans,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        apps.take(4).forEach { app ->
                            val usageRatio = (app.usageMinutesToday.toFloat() / topAppMaxMinutes.toFloat())
                                .coerceIn(0.06f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(if (app.isBlocked) AccentTeal else MonoDim)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = app.appName,
                                            color = MonoOffWhite,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = EditorialSans
                                        )
                                    }

                                    Text(
                                        text = "${app.usageMinutesToday} min",
                                        color = if (app.isLimitExceeded) AccentCoral else MonoSilver,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = PrecisionMono
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { usageRatio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(1.5.dp)),
                                    color = if (app.isLimitExceeded) AccentCoral else AccentTeal.copy(alpha = 0.8f),
                                    trackColor = MonoSurfaceHighlight
                                )
                            }
                        }
                    }
                }
            }
        }

        // 8. Focus Milestones
        Surface(
            color = MonoSurface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(0.8.dp, MonoBorderHairline),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dashboard_milestones_card")
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Focus Milestones",
                        color = MonoPureWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = EditorialSans
                    )
                    Surface(
                        color = MonoSurfaceElevated,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = focusProgress.currentTier.tierName.uppercase(),
                            color = AccentTeal,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    focusProgress.milestones.forEach { milestone ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = milestone.title,
                                tint = if (milestone.isUnlocked) AccentTeal else MonoDim,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = milestone.title,
                                    color = if (milestone.isUnlocked) MonoPureWhite else MonoSilver,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = EditorialSans
                                )
                                Text(
                                    text = milestone.description,
                                    color = MonoMuted,
                                    fontSize = 11.sp,
                                    fontFamily = EditorialSans
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppItem
import com.example.model.DailyScreenTimeStats
import com.example.model.FocusProgressState
import com.example.model.FocusSession
import com.example.model.FocusTimerHistoryEntry
import com.example.model.computeFocusDurationStreak
import com.example.ui.components.OpalGlassSurface
import com.example.ui.components.OpalHeroDialSection
import com.example.ui.components.OpalStaggeredReveal
import com.example.ui.components.opalSpringClickable
import com.example.ui.components.rememberAnimatedIntCount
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
    onStartQuickSession: () -> Unit,
    onOpenAppShield: () -> Unit,
    focusHistory: List<FocusTimerHistoryEntry> = emptyList(),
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
    val animatedStreakDays = rememberAnimatedIntCount(
        target = streakSummary.currentStreakDays,
        label = "dashboard_streak_pill"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_tab"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Calm Live Status Strip
        OpalStaggeredReveal(index = 0) {
            OpalGlassSurface(
                shape = RoundedCornerShape(16.dp),
                highlighted = focusSession.isRunning,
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
                                .background(if (focusSession.isRunning) OpalMint else AccentTeal)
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
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            0.6.dp,
                            if (streakSummary.currentStreakDays > 0) AccentTeal.copy(alpha = 0.45f) else MonoDim
                        )
                    ) {
                        Text(
                            text = if (streakSummary.currentStreakDays > 0) {
                                "$animatedStreakDays day streak"
                            } else {
                                "Ready to focus"
                            },
                            color = if (streakSummary.currentStreakDays > 0) AccentTeal else MonoSilver,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = EditorialSans,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // 2. Hero Focus Gem Centerpiece + Primary Session CTA
        OpalStaggeredReveal(index = 1) {
            OpalHeroDialSection(
                stats = stats,
                focusSession = focusSession,
                focusProgress = focusProgress,
                onStartQuickSession = onStartQuickSession,
                isPowerSaveMode = isPowerSaveMode
            )
        }

        // 3. Most Used Apps Today
        OpalStaggeredReveal(index = 2) {
            OpalGlassSurface(
                shape = RoundedCornerShape(20.dp),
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

package com.example.ui.tabs

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.compat.OreoCompat
import com.example.compat.SystemPermissionsStatus
import com.example.model.AppItem
import com.example.model.AppScreenTimeDailyEntry
import com.example.model.AppUnlockReasonLog
import com.example.model.DailyDeviceScreenTimeEntry
import com.example.model.DailyScreenTimeStats
import com.example.model.DistractingAppDailyUsage
import com.example.model.FocusProgressState
import com.example.model.FocusTier
import com.example.model.FocusTimerHistoryEntry
import com.example.model.HistoryDateSortOrder
import com.example.model.SelectedDayStats
import com.example.model.WeeklyScreenTimeGoal
import com.example.model.buildCalendarMonthGrid
import com.example.model.computeFocusDurationStreak
import com.example.model.computeScreenTimeAverages
import com.example.model.filterStatsForDate
import com.example.model.formatSummaryMinutes
import com.example.model.summarizeUnlockReasonCounts
import com.example.model.todayDateKey
import com.example.ui.components.AppPackageIcon
import com.example.ui.components.FocusTimerHistorySection
import com.example.ui.components.OpalBorderlessHeroHeader
import com.example.ui.components.OpalFocusGemVisual
import com.example.ui.components.OpalGlassSurface
import com.example.ui.components.OpalSegmentItem
import com.example.ui.components.OpalSlidingSegmentedBar
import com.example.ui.components.OpalStaggeredReveal
import com.example.ui.components.PerAppScreenTimeBreakdownCard
import com.example.ui.components.StatsCalendarCard
import com.example.ui.components.WeeklyFocusBarChartCard
import com.example.ui.components.WeeklyScreenTimeBarChartCard
import com.example.ui.components.WeeklyScreenTimeGoalCard
import com.example.ui.components.gemPaletteFor
import com.example.ui.components.opalSpringClickable
import com.example.ui.components.rememberAnimatedIntCount
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberSoft
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.BrandDisplay
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoBorderHairline
import com.example.ui.theme.MonoBorderStrong
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.MonoSurfaceHighlight
import com.example.ui.theme.OpalGlassCardElevated
import com.example.ui.theme.OpalMint
import com.example.ui.theme.OpalPrismLinearBrush
import com.example.ui.theme.OpalSpecularBorderBrush
import com.example.ui.theme.PrecisionMono
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class StatsSectionFilter(val label: String) {
    OVERVIEW("Overview"),
    APPS("Apps"),
    FOCUS("Focus"),
    LOGS("Logs")
}

@Composable
fun StatsTab(
    stats: DailyScreenTimeStats,
    distractingUsage: List<DistractingAppDailyUsage>,
    focusHistory: List<FocusTimerHistoryEntry>,
    unlockReasonLogs: List<AppUnlockReasonLog> = emptyList(),
    dailyScreenTime: List<DailyDeviceScreenTimeEntry> = emptyList(),
    apps: List<AppItem> = emptyList(),
    allAppDailyUsage: List<AppScreenTimeDailyEntry> = emptyList(),
    weeklyScreenTimeGoal: WeeklyScreenTimeGoal = WeeklyScreenTimeGoal(),
    dailyFocusGoalMinutes: Int = 30,
    temptationsResistedToday: Int = 0,
    lifetimeTemptationsResisted: Int = 0,
    sortOrder: HistoryDateSortOrder,
    permissionsStatus: SystemPermissionsStatus,
    onToggleSortOrder: () -> Unit,
    onRefreshUsage: () -> Unit,
    onUpdateWeeklyGoal: (Int, Boolean, Boolean) -> Unit = { _, _, _ -> },
    onToggleAppBlocked: (String) -> Unit = {},
    focusProgress: FocusProgressState = FocusProgressState(),
    isWatchSyncRunning: Boolean = false,
    isPowerSaveMode: Boolean = false,
    onOpenCloudSync: () -> Unit = {},
    onOpenWatchSync: () -> Unit = {},
    onOpenSetupGuide: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(StatsSectionFilter.OVERVIEW) }
    val todayKey = remember { todayDateKey() }
    var selectedDateKey by remember { mutableStateOf(todayKey) }
    var calendarMonthOffset by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    val streakSummary = remember(focusHistory, dailyFocusGoalMinutes) {
        computeFocusDurationStreak(
            focusEntries = focusHistory,
            dailyGoalMinutes = dailyFocusGoalMinutes
        )
    }
    val animatedResisted = rememberAnimatedIntCount(temptationsResistedToday, "stats_resisted_today")
    val animatedShieldedCount = rememberAnimatedIntCount(apps.count { it.isBlocked }, "stats_shielded_count")

    val averages = remember(distractingUsage, focusHistory, stats.totalScreenTimeMinutes, dailyScreenTime) {
        computeScreenTimeAverages(
            appUsageEntries = distractingUsage,
            focusEntries = focusHistory,
            todayTotalScreenTimeMinutes = stats.totalScreenTimeMinutes,
            dailyScreenTimeEntries = dailyScreenTime
        )
    }

    val calendarMonth = remember(calendarMonthOffset, focusHistory, distractingUsage, unlockReasonLogs, dailyScreenTime) {
        buildCalendarMonthGrid(
            monthOffset = calendarMonthOffset,
            focusEntries = focusHistory,
            distractingUsage = distractingUsage,
            unlockReasonLogs = unlockReasonLogs,
            dailyScreenTime = dailyScreenTime
        )
    }

    val selectedDayStats = remember(
        selectedDateKey,
        focusHistory,
        distractingUsage,
        unlockReasonLogs,
        sortOrder,
        dailyScreenTime,
        stats.totalScreenTimeMinutes
    ) {
        filterStatsForDate(
            dateKey = selectedDateKey,
            focusEntries = focusHistory,
            distractingUsage = distractingUsage,
            unlockReasonLogs = unlockReasonLogs,
            sortOrder = sortOrder,
            dailyScreenTime = dailyScreenTime,
            todayTotalScreenTimeMinutes = stats.totalScreenTimeMinutes
        )
    }

    val dayReasonCounts = remember(selectedDayStats.unlockReasons) {
        summarizeUnlockReasonCounts(selectedDayStats.unlockReasons)
    }

    val reasonsByPkgForSelectedDate = remember(selectedDayStats.unlockReasons) {
        selectedDayStats.unlockReasons.groupBy { it.packageName }
    }

    val selectCalendarDate: (String) -> Unit = { clickedKey ->
        selectedDateKey = clickedKey
        val currentToday = java.time.LocalDate.parse(todayKey)
        val clickedDate = try {
            java.time.LocalDate.parse(clickedKey)
        } catch (_: Exception) {
            currentToday
        }
        val monthDiff = ((clickedDate.year - currentToday.year) * 12) +
            (clickedDate.monthValue - currentToday.monthValue)
        calendarMonthOffset = monthDiff.coerceAtMost(0)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_tab"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Borderless Profile Identity Hero + Milestone Gem Shelf + Bento KPI Grid
        val gemEvolution = remember(focusProgress.careerPoints) { focusProgress.gemEvolution() }
        val activeGemPalette = remember(gemEvolution.tier) { gemPaletteFor(gemEvolution.tier) }
        var inspectedGemTier by remember(gemEvolution.tier) { mutableStateOf(gemEvolution.tier) }

        OpalStaggeredReveal(index = 0) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("opal_profile_hero_card"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        OpalFocusGemVisual(
                            isSessionActive = true,
                            isPowerSaveMode = isPowerSaveMode,
                            size = 72.dp,
                            showPedestal = true,
                            tier = gemEvolution.tier,
                            growthLevel = gemEvolution.growthLevel,
                            isUnlocked = true
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${gemEvolution.tier.gemName.uppercase()} • LV ${gemEvolution.growthLevel}/${gemEvolution.maxGrowthLevel}",
                                color = activeGemPalette.primary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = PrecisionMono,
                                letterSpacing = 1.0.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = gemEvolution.tier.tierName,
                                color = MonoPureWhite,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = BrandDisplay,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${focusProgress.careerPoints} pts • ${focusProgress.focusPercentileLabel}",
                                color = MonoSilver,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = PrecisionMono,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        color = if (streakSummary.currentStreakDays > 0) AccentTealSoft else MonoSurfaceElevated,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            0.55.dp,
                            if (streakSummary.currentStreakDays > 0) AccentTeal.copy(alpha = 0.45f) else MonoBorderHairline
                        )
                    ) {
                        Text(
                            text = "${streakSummary.currentStreakDays}d streak",
                            color = if (streakSummary.currentStreakDays > 0) AccentTeal else MonoSilver,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                        )
                    }
                }

                // Horizontal Milestone Gem Shelf (All 5 Mineral Tiers with 5-level progression)
                OpalGlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    elevated = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_milestone_gem_shelf")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "MILESTONE GEM SHELF",
                                color = MonoSilver,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = PrecisionMono,
                                letterSpacing = 0.9.sp
                            )
                            Text(
                                text = when {
                                    gemEvolution.isMaxedOut -> "ALL 5 GEMS MASTERED"
                                    gemEvolution.nextGemTier != null -> "${gemEvolution.pointsToNextGem} PTS TO ${gemEvolution.nextGemTier.gemName.uppercase()}"
                                    else -> "CROWN GEM UNLOCKED"
                                },
                                color = activeGemPalette.primary,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PrecisionMono,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FocusTier.values().forEach { tier ->
                                val tierUnlocked = focusProgress.careerPoints >= tier.thresholdPoints
                                val isCurrentTier = tier == gemEvolution.tier
                                val isInspected = tier == inspectedGemTier
                                val tierPalette = gemPaletteFor(tier)
                                val displayLevel = when {
                                    isCurrentTier -> gemEvolution.growthLevel
                                    tierUnlocked -> 5
                                    else -> 1
                                }

                                OpalGlassSurface(
                                    shape = RoundedCornerShape(16.dp),
                                    elevated = isCurrentTier || isInspected,
                                    highlighted = isInspected,
                                    borderColor = when {
                                        isInspected -> tierPalette.primary
                                        isCurrentTier -> tierPalette.primary.copy(alpha = 0.55f)
                                        else -> null
                                    },
                                    modifier = Modifier
                                        .width(98.dp)
                                        .opalSpringClickable(shape = RoundedCornerShape(16.dp)) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            inspectedGemTier = tier
                                        }
                                        .testTag("profile_gem_tile_${tier.name.lowercase()}")
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        OpalFocusGemVisual(
                                            isSessionActive = isCurrentTier,
                                            isPowerSaveMode = isPowerSaveMode,
                                            size = 44.dp,
                                            showPedestal = false,
                                            tier = tier,
                                            growthLevel = displayLevel,
                                            isUnlocked = tierUnlocked,
                                            showOrbitalHalo = isCurrentTier
                                        )
                                        Text(
                                            text = tier.gemName.substringBefore(" "),
                                            color = if (tierUnlocked) MonoPureWhite else MonoMuted,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = EditorialSans,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.5.dp)) {
                                            for (lvl in 1..5) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(width = 7.dp, height = 3.5.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            when {
                                                                !tierUnlocked -> MonoSurfaceHighlight
                                                                lvl <= displayLevel -> tierPalette.primary
                                                                else -> MonoSurfaceHighlight
                                                            }
                                                        )
                                                )
                                            }
                                        }
                                        Text(
                                            text = when {
                                                isCurrentTier -> "LV ${gemEvolution.growthLevel}/5"
                                                tierUnlocked -> "UNLOCKED"
                                                else -> "${tier.thresholdPoints} PTS"
                                            },
                                            color = when {
                                                isCurrentTier -> tierPalette.primary
                                                tierUnlocked -> OpalMint
                                                else -> MonoMuted
                                            },
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Black,
                                            fontFamily = PrecisionMono,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        // Compact Tap-to-Inspect Mineral Detail Strip
                        val inspectedPalette = gemPaletteFor(inspectedGemTier)
                        val isInspectedUnlocked = focusProgress.careerPoints >= inspectedGemTier.thresholdPoints
                        val isInspectedCurrent = inspectedGemTier == gemEvolution.tier
                        val inspectedProgressRatio = when {
                            isInspectedCurrent -> gemEvolution.tierProgress
                            isInspectedUnlocked -> 1f
                            else -> (focusProgress.careerPoints.toFloat() / inspectedGemTier.thresholdPoints.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${inspectedGemTier.gemName} • ${inspectedGemTier.gemSubtitle}",
                                    color = MonoPureWhite,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = EditorialSans,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = when {
                                        isInspectedCurrent && gemEvolution.isMaxedOut -> "Mastered (Lv 5/5)"
                                        isInspectedCurrent -> "${gemEvolution.pointsToNextLevel} pts to Lv ${(gemEvolution.growthLevel + 1).coerceAtMost(5)}"
                                        isInspectedUnlocked -> "5/5 Complete"
                                        else -> "${(inspectedGemTier.thresholdPoints - focusProgress.careerPoints).coerceAtLeast(1)} pts to unlock"
                                    },
                                    color = if (isInspectedUnlocked) inspectedPalette.primary else MonoSilver,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = PrecisionMono,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(MonoSurfaceHighlight)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(inspectedProgressRatio.coerceIn(0.03f, 1f))
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isInspectedUnlocked) {
                                                Brush.horizontalGradient(
                                                    listOf(inspectedPalette.primary, inspectedPalette.refraction)
                                                )
                                            } else {
                                                OpalPrismLinearBrush
                                            }
                                        )
                                )
                            }
                        }
                    }
                }

                // 3-tile Bento KPI Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OpalGlassSurface(
                        shape = RoundedCornerShape(16.dp),
                        elevated = true,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp)) {
                            Text(
                                text = "Saved Today",
                                color = MonoSilver,
                                fontSize = 10.sp,
                                fontFamily = EditorialSans,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stats.savedTimeFormatted,
                                color = OpalMint,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = PrecisionMono,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    OpalGlassSurface(
                        shape = RoundedCornerShape(16.dp),
                        elevated = true,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp)) {
                            Text(
                                text = "Resisted",
                                color = MonoSilver,
                                fontSize = 10.sp,
                                fontFamily = EditorialSans,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "$lifetimeTemptationsResisted total",
                                color = MonoPureWhite,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = PrecisionMono,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    OpalGlassSurface(
                        shape = RoundedCornerShape(16.dp),
                        elevated = true,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp)) {
                            Text(
                                text = "Shielded",
                                color = MonoSilver,
                                fontSize = 10.sp,
                                fontFamily = EditorialSans,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "$animatedShieldedCount apps",
                                color = AccentTeal,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = PrecisionMono,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Ecosystem Actions Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OpalGlassSurface(
                        shape = RoundedCornerShape(15.dp),
                        elevated = false,
                        modifier = Modifier
                            .weight(1f)
                            .opalSpringClickable(shape = RoundedCornerShape(15.dp)) {
                                onOpenCloudSync()
                            }
                            .testTag("profile_cloud_sync_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudSync,
                                contentDescription = "Cloud Backup",
                                tint = AccentTeal,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(7.dp))
                            Text(
                                text = "Cloud Sync",
                                color = MonoPureWhite,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = EditorialSans
                            )
                        }
                    }

                    OpalGlassSurface(
                        shape = RoundedCornerShape(15.dp),
                        elevated = false,
                        highlighted = isWatchSyncRunning,
                        modifier = Modifier
                            .weight(1f)
                            .opalSpringClickable(shape = RoundedCornerShape(15.dp)) {
                                onOpenWatchSync()
                            }
                            .testTag("profile_watch_sync_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Watch,
                                contentDescription = "Watch Sync",
                                tint = if (isWatchSyncRunning) OpalMint else MonoSilver,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(7.dp))
                            Text(
                                text = if (isWatchSyncRunning) "Watch Live" else "Watch Sync",
                                color = MonoPureWhite,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = EditorialSans
                            )
                        }
                    }
                }

                if (!permissionsStatus.isFullyConfigured) {
                    Surface(
                        color = AccentAmberSoft,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(0.65.dp, AccentAmber.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .opalSpringClickable(shape = RoundedCornerShape(14.dp)) {
                                onOpenSetupGuide()
                            }
                            .testTag("profile_setup_guide_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = "Setup Guide",
                                tint = AccentAmber,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Complete Android permissions to enable full blocking",
                                color = AccentAmber,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = EditorialSans
                            )
                        }
                    }
                }
            }
        }

        // Borderless Insights Header + Sort & Refresh Controls
        OpalStaggeredReveal(index = 0) {
            OpalBorderlessHeroHeader(
                eyebrow = "INSIGHTS",
                title = "Screen Time & Timeline",
                trailing = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .opalSpringClickable(shape = RoundedCornerShape(11.dp)) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleSortOrder()
                                }
                                .testTag("stats_date_sort_toggle")
                        ) {
                            OpalGlassSurface(
                                shape = RoundedCornerShape(11.dp),
                                elevated = true
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SwapVert,
                                        contentDescription = "Sort date wise",
                                        tint = MonoPureWhite,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = sortOrder.label,
                                        color = MonoPureWhite,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = PrecisionMono
                                    )
                                }
                            }
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .opalSpringClickable(shape = RoundedCornerShape(11.dp)) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onRefreshUsage()
                                }
                                .testTag("stats_refresh_usage_button")
                        ) {
                            OpalGlassSurface(
                                shape = RoundedCornerShape(11.dp),
                                elevated = true
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Refresh usage stats",
                                    tint = AccentTeal,
                                    modifier = Modifier
                                        .padding(7.dp)
                                        .size(15.dp)
                                )
                            }
                        }
                    }
                }
            )
        }

        // Top Sub-Tab Switcher with smooth sliding glass indicator: Overview / Apps / Focus / Logs
        OpalStaggeredReveal(index = 1) {
            val filters = StatsSectionFilter.values()
            val filterSegments = filters.map { filter ->
                OpalSegmentItem(
                    label = filter.label,
                    testTag = "stats_filter_${filter.name.lowercase()}",
                    badgeDotColor = if (filter == StatsSectionFilter.LOGS && selectedDayStats.unlockReasons.isNotEmpty()) {
                        AccentAmber
                    } else {
                        null
                    },
                    badgeText = if (filter == StatsSectionFilter.LOGS && selectedDayStats.unlockReasons.isNotEmpty()) {
                        "${selectedDayStats.unlockReasons.size}"
                    } else {
                        null
                    }
                )
            }
            OpalSlidingSegmentedBar(
                items = filterSegments,
                selectedIndex = selectedFilter.ordinal,
                onSelect = { index ->
                    selectedFilter = filters[index]
                },
                itemHeight = 42.dp
            )
        }

        // Active Date Context Strip when user picked a past day on a chart or calendar
        if (selectedDateKey != todayKey) {
            Surface(
                color = AccentTealSoft,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.8.dp, AccentTeal.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .opalSpringClickable(shape = RoundedCornerShape(12.dp)) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        calendarMonthOffset = 0
                        selectedDateKey = todayKey
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Viewing ${selectedDayStats.displayDate}",
                        color = AccentTeal,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = EditorialSans
                    )
                    Text(
                        text = "Back to Today",
                        color = MonoPureWhite,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = EditorialSans
                    )
                }
            }
        }

        // System Usage Access Permission Banner when missing
        if (!permissionsStatus.hasUsageStatsPermission &&
            (selectedFilter == StatsSectionFilter.OVERVIEW || selectedFilter == StatsSectionFilter.APPS)
        ) {
            Surface(
                color = AccentAmberSoft,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(0.8.dp, AccentAmber.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stats_usage_permission_banner")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = "Usage Access Needed",
                            tint = AccentAmber,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Enable Usage Access for App Counts",
                            color = AccentAmber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = EditorialSans
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Grant Usage Stats permission so Android can report exact daily open counts and foreground screen time across your apps.",
                        color = MonoPureWhite,
                        fontSize = 12.sp,
                        fontFamily = EditorialSans,
                        lineHeight = 17.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            try {
                                context.startActivity(OreoCompat.getUsageAccessSettingsIntent())
                            } catch (_: Exception) {
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentAmber,
                            contentColor = MonoPureBlack
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("grant_usage_access_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Grant Usage Access",
                            tint = MonoPureBlack,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Grant Usage Access",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = EditorialSans
                        )
                    }
                }
            }
        }

        AnimatedContent(
            targetState = selectedFilter,
            transitionSpec = {
                (fadeIn(animationSpec = tween(200)) + scaleIn(
                    initialScale = 0.98f,
                    animationSpec = tween(200)
                )) togetherWith fadeOut(animationSpec = tween(130))
            },
            label = "stats_sub_tab_transition"
        ) { activeFilter ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (activeFilter) {
                    StatsSectionFilter.OVERVIEW -> {
                        // Compact Screen Time & Focus Overview Card
                        OpalGlassSurface(
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("avg_screen_time_card")
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        OpalFocusGemVisual(
                                            isSessionActive = false,
                                            size = 28.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Screen Time Summary",
                                            color = MonoPureWhite,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = BrandDisplay
                                        )
                                    }

                                    Text(
                                        text = "${averages.totalTrackedDays.coerceAtLeast(1)}d tracked",
                                        color = MonoSilver,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = PrecisionMono
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StatGridTile(
                                        label = "Today",
                                        value = formatSummaryMinutes(averages.todayTotalScreenTimeSeconds),
                                        subLabel = "total screen time",
                                        accent = AccentTeal,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("stats_today_total_screen_time")
                                    )
                                    StatGridTile(
                                        label = "This Week",
                                        value = formatSummaryMinutes(averages.thisWeekTotalScreenTimeSeconds),
                                        subLabel = "7-day cumulative",
                                        accent = MonoPureWhite,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("stats_week_total_screen_time")
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StatGridTile(
                                        label = "Daily Average",
                                        value = formatSummaryMinutes(averages.avgDailyScreenTimeSeconds),
                                        subLabel = String.format(Locale.getDefault(), "%.1f opens/day", averages.avgDailyOpens),
                                        accent = MonoPureWhite,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatGridTile(
                                        label = "Resisted Today",
                                        value = "$animatedResisted",
                                        subLabel = "$lifetimeTemptationsResisted all-time",
                                        accent = AccentTeal,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("stats_temptations_resisted_tile")
                                    )
                                }
                            }
                        }

                        WeeklyScreenTimeGoalCard(
                            goal = weeklyScreenTimeGoal,
                            dailyScreenTime = dailyScreenTime,
                            distractingUsage = distractingUsage,
                            todayTotalScreenTimeMinutes = stats.totalScreenTimeMinutes,
                            onUpdateGoal = onUpdateWeeklyGoal
                        )

                        WeeklyScreenTimeBarChartCard(
                            dailyScreenTime = dailyScreenTime,
                            distractingUsage = distractingUsage,
                            todayTotalScreenTimeMinutes = stats.totalScreenTimeMinutes,
                            onSelectDateKey = selectCalendarDate
                        )
                    }

                    StatsSectionFilter.APPS -> {
                        PerAppScreenTimeBreakdownCard(
                            allAppDailyUsage = allAppDailyUsage,
                            apps = apps,
                            selectedDateKey = selectedDateKey,
                            onToggleAppBlocked = onToggleAppBlocked,
                            distractingAppsForSelectedDate = selectedDayStats.distractingApps,
                            unlockReasonsByPkg = reasonsByPkgForSelectedDate,
                            totalOpensForSelectedDate = selectedDayStats.totalAppOpens
                        )
                    }

                    StatsSectionFilter.FOCUS -> {
                        WeeklyFocusBarChartCard(
                            focusHistory = focusHistory,
                            dailyGoalMinutes = dailyFocusGoalMinutes,
                            onSelectDateKey = selectCalendarDate
                        )

                        FocusTimerHistorySection(
                            entries = selectedDayStats.focusEntries,
                            sortOrder = sortOrder,
                            onToggleSortOrder = onToggleSortOrder,
                            selectedDateLabel = selectedDayStats.displayDate
                        )
                    }

                    StatsSectionFilter.LOGS -> {
                        StatsCalendarCard(
                            calendarMonth = calendarMonth,
                            selectedDateKey = selectedDateKey,
                            selectedDayStats = selectedDayStats,
                            isSelectedDateToday = selectedDateKey == todayKey,
                            onSelectDate = { selectedDateKey = it },
                            onPreviousMonth = { calendarMonthOffset -= 1 },
                            onNextMonth = { if (calendarMonthOffset < 0) calendarMonthOffset += 1 },
                            onJumpToToday = {
                                calendarMonthOffset = 0
                                selectedDateKey = todayKey
                            },
                            isCollapsible = true,
                            initiallyExpanded = false
                        )

                        UnlockReasonsLogCard(
                            selectedDayStats = selectedDayStats,
                            reasonCounts = dayReasonCounts,
                            isCollapsible = true,
                            initiallyExpanded = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatGridTile(
    label: String,
    value: String,
    subLabel: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(OpalGlassCardElevated)
            .border(0.65.dp, OpalSpecularBorderBrush, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            color = MonoSilver,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = EditorialSans
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            color = accent,
            fontSize = 15.sp,
            fontWeight = FontWeight.Black,
            fontFamily = PrecisionMono,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = subLabel,
            color = MonoSilver,
            fontSize = 10.sp,
            fontFamily = EditorialSans
        )
    }
}

@Composable
private fun UnlockReasonsLogCard(
    selectedDayStats: SelectedDayStats,
    reasonCounts: List<Pair<String, Int>>,
    isCollapsible: Boolean = true,
    initiallyExpanded: Boolean = false
) {
    val haptics = LocalHapticFeedback.current
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    var isExpanded by remember(isCollapsible) {
        mutableStateOf(if (isCollapsible) initiallyExpanded else true)
    }

    OpalGlassSurface(
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("unlock_reasons_log_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isCollapsible) {
                            Modifier.clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isExpanded = !isExpanded
                            }
                        } else {
                            Modifier
                        }
                    ),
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
                            .size(32.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(AccentAmberSoft)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LockOpen,
                            contentDescription = "Unlock Reasons Log",
                            tint = AccentAmber,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "App Unlock Reasons",
                            color = MonoMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = EditorialSans
                        )
                        Text(
                            text = selectedDayStats.displayDate,
                            color = MonoPureWhite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = EditorialSans
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${selectedDayStats.unlockReasons.size} ${if (selectedDayStats.unlockReasons.size == 1) "unlock" else "unlocks"}",
                        color = MonoSilver,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = EditorialSans
                    )
                    if (isCollapsible) {
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isExpanded = !isExpanded
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(36.dp)
                                .testTag("unlock_reasons_expand_toggle")
                        ) {
                            Icon(
                                imageVector = if (isExpanded) {
                                    Icons.Default.KeyboardArrowUp
                                } else {
                                    Icons.Default.KeyboardArrowDown
                                },
                                contentDescription = if (isExpanded) "Collapse unlock logs" else "Expand unlock logs",
                                tint = AccentAmber,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            if (reasonCounts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    reasonCounts.forEach { (reason, count) ->
                        Surface(
                            color = MonoSurfaceElevated,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(0.6.dp, MonoBorderStrong)
                        ) {
                            Text(
                                text = "$reason ×$count",
                                color = MonoPureWhite,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PrecisionMono,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = !isCollapsible || isExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(12.dp))

                    if (selectedDayStats.unlockReasons.isEmpty()) {
                        Surface(
                            color = MonoSurfaceElevated,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.6.dp, MonoBorderHairline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("unlock_reasons_empty_state")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 20.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = "No unlock reasons logged on this date",
                                    tint = MonoMuted,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "No unlock reasons on this date",
                                    color = MonoSilver,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = EditorialSans
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "No blocked apps were unlocked on ${selectedDayStats.displayDate}. Expand the calendar above to inspect earlier days.",
                                    color = MonoMuted,
                                    fontSize = 12.sp,
                                    fontFamily = EditorialSans,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 17.sp
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            selectedDayStats.unlockReasons.forEach { entry ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MonoSurfaceElevated)
                                        .border(0.6.dp, MonoBorderHairline, RoundedCornerShape(14.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        AppPackageIcon(
                                            packageName = entry.packageName,
                                            appName = entry.appName,
                                            size = 34.dp,
                                            cornerRadius = 10.dp,
                                            badgeColor = AccentAmber
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.appName,
                                                color = MonoPureWhite,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = EditorialSans,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = entry.reason,
                                                color = MonoSilver,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                fontFamily = EditorialSans,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Column(horizontalAlignment = Alignment.End) {
                                        Surface(
                                            color = AccentAmberSoft,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "${entry.durationMinutes} min",
                                                color = AccentAmber,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = PrecisionMono,
                                                style = TextStyle(fontFeatureSettings = "tnum"),
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = timeFormatter.format(Date(entry.timestampMillis)),
                                            color = MonoMuted,
                                            fontSize = 10.sp,
                                            fontFamily = PrecisionMono,
                                            style = TextStyle(fontFeatureSettings = "tnum")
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

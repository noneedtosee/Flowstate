package com.example.ui.tabs

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.compat.SystemPermissionsStatus
import com.example.model.AmbientSoundscapeState
import com.example.model.AppItem
import com.example.model.BreathPattern
import com.example.model.DailyIntentionEntry
import com.example.model.FocusIntensity
import com.example.model.FocusProgressState
import com.example.model.FocusSession
import com.example.model.GuidedBreathState
import com.example.model.Routine
import com.example.model.SessionMode
import com.example.model.ShieldPreset
import com.example.model.SoundscapeTrack
import com.example.ui.components.ApexNavDestination
import com.example.ui.components.OpalGlassSurface
import com.example.ui.components.opalSpringClickable
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.OpalActiveBorderBrush
import com.example.ui.theme.OpalGlassCardElevated

private enum class BlocksSection(
    val label: String,
    val destination: ApexNavDestination,
    val testTag: String
) {
    SHIELD("Shield & Apps", ApexNavDestination.SHIELD, "blocks_segment_shield"),
    SCHEDULES("Schedules", ApexNavDestination.ROUTINES, "blocks_segment_schedules"),
    TIMER("Focus Timer", ApexNavDestination.FOCUS_TIMER, "blocks_segment_timer");

    companion object {
        fun fromDestination(destination: ApexNavDestination): BlocksSection = when (destination) {
            ApexNavDestination.ROUTINES -> SCHEDULES
            ApexNavDestination.FOCUS_TIMER -> TIMER
            else -> SHIELD
        }
    }
}

@Composable
fun BlocksTab(
    activeDestination: ApexNavDestination,
    onSelectDestination: (ApexNavDestination) -> Unit,
    apps: List<AppItem>,
    routines: List<Routine>,
    focusSession: FocusSession,
    focusProgress: FocusProgressState,
    permissionsStatus: SystemPermissionsStatus,
    activeShieldPreset: ShieldPreset,
    snoozedApps: Map<String, Long>,
    snoozedDurations: Map<String, Long> = emptyMap(),
    appUnlockCooldowns: Map<String, Long>,
    appDailyUnlockCounts: Map<String, Int>,
    todayIntention: DailyIntentionEntry,
    breathState: GuidedBreathState,
    soundscapeState: AmbientSoundscapeState,
    isPowerSaveMode: Boolean,
    onToggleAppBlocked: (String) -> Unit,
    onRefreshUsage: () -> Unit,
    onApplyShieldPreset: (ShieldPreset) -> Unit,
    onSetAppDailyLimit: (String, Int) -> Unit,
    onRelockAppNow: (String) -> Unit,
    onToggleRoutine: (String, Boolean) -> Unit,
    onDeleteRoutine: (String) -> Unit,
    onAddRoutine: (Routine) -> Unit,
    onRefreshApps: () -> Unit,
    onStartSession: (Int, SessionMode, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onPauseSession: () -> Unit,
    onResumeSession: () -> Unit,
    onStopSession: () -> Unit,
    onSetFocusIntensity: (FocusIntensity) -> Unit,
    onEnterLockdown: () -> Unit,
    onReEnableLockdown: () -> Unit,
    onRefreshPermissions: () -> Unit,
    onSelectBreathPattern: (BreathPattern) -> Unit,
    onToggleBreathReset: () -> Unit,
    onSelectSoundscapeTrack: (SoundscapeTrack) -> Unit,
    onToggleSoundscapePlay: () -> Unit,
    onSetSoundscapeVolume: (Float) -> Unit,
    onToggleSoundscapeSync: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val activeSection = BlocksSection.fromDestination(activeDestination)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("blocks_tab"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Opal Segmented Frosted Pill Bar: Shield & Apps | Schedules | Focus Timer
        OpalGlassSurface(
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("blocks_segmented_bar")
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp)
            ) {
                val sections = BlocksSection.values()
                val tabWidth = maxWidth / sections.size
                val indicatorOffset by animateDpAsState(
                    targetValue = tabWidth * activeSection.ordinal,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "blocks_segment_offset"
                )

                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(tabWidth)
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(OpalGlassCardElevated)
                        .border(0.85.dp, OpalActiveBorderBrush, RoundedCornerShape(14.dp))
                )

                Row(modifier = Modifier.fillMaxWidth()) {
                    sections.forEach { section ->
                        val isSelected = section == activeSection
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .opalSpringClickable(shape = RoundedCornerShape(14.dp)) {
                                    if (!isSelected) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onSelectDestination(section.destination)
                                }
                                .padding(horizontal = 4.dp)
                                .testTag(section.testTag)
                        ) {
                            Text(
                                text = section.label,
                                color = if (isSelected) MonoPureWhite else MonoMuted,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontFamily = EditorialSans,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        AnimatedContent(
            targetState = activeSection,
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
                ) + fadeIn(animationSpec = tween(200))) togetherWith (slideOutHorizontally(
                    animationSpec = tween(150),
                    targetOffsetX = { fullWidth ->
                        if (forward) -(fullWidth * 0.06f).toInt() else (fullWidth * 0.06f).toInt()
                    }
                ) + fadeOut(animationSpec = tween(130)))
            },
            label = "blocks_subtab_transition"
        ) { section ->
            when (section) {
                BlocksSection.SHIELD -> {
                    ShieldTab(
                        apps = apps,
                        focusProgress = focusProgress,
                        permissionsStatus = permissionsStatus,
                        onToggleAppBlocked = onToggleAppBlocked,
                        onRefreshUsage = onRefreshUsage,
                        activeShieldPreset = activeShieldPreset,
                        snoozedApps = snoozedApps,
                        snoozedDurations = snoozedDurations,
                        appUnlockCooldowns = appUnlockCooldowns,
                        appDailyUnlockCounts = appDailyUnlockCounts,
                        onApplyShieldPreset = onApplyShieldPreset,
                        onSetAppDailyLimit = onSetAppDailyLimit,
                        onRelockAppNow = onRelockAppNow
                    )
                }

                BlocksSection.SCHEDULES -> {
                    RoutinesTab(
                        routines = routines,
                        apps = apps,
                        onToggleRoutine = onToggleRoutine,
                        onDeleteRoutine = onDeleteRoutine,
                        onAddRoutine = onAddRoutine,
                        onRefreshApps = onRefreshApps
                    )
                }

                BlocksSection.TIMER -> {
                    TimerTab(
                        focusSession = focusSession,
                        focusProgress = focusProgress,
                        permissionsStatus = permissionsStatus,
                        onStartSession = onStartSession,
                        onPauseSession = onPauseSession,
                        onResumeSession = onResumeSession,
                        onStopSession = onStopSession,
                        onSetFocusIntensity = onSetFocusIntensity,
                        onEnterLockdown = onEnterLockdown,
                        onReEnableLockdown = onReEnableLockdown,
                        onRefreshPermissions = onRefreshPermissions,
                        todayIntention = todayIntention,
                        breathState = breathState,
                        soundscapeState = soundscapeState,
                        onSelectBreathPattern = onSelectBreathPattern,
                        onToggleBreathReset = onToggleBreathReset,
                        onSelectSoundscapeTrack = onSelectSoundscapeTrack,
                        onToggleSoundscapePlay = onToggleSoundscapePlay,
                        onSetSoundscapeVolume = onSetSoundscapeVolume,
                        onToggleSoundscapeSync = onToggleSoundscapeSync,
                        isPowerSaveMode = isPowerSaveMode
                    )
                }
            }
        }
    }
}

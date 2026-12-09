package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AmbientSoundscapeState
import com.example.model.BreathPattern
import com.example.model.GuidedBreathState
import com.example.model.SessionMode
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoBorderHairline
import com.example.ui.theme.MonoBorderStrong
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.MonoSurfaceHighlight
import com.example.ui.theme.OpalActiveBorderBrush
import com.example.ui.theme.OpalDockGlass
import com.example.ui.theme.OpalGlassCardElevated
import com.example.ui.theme.OpalSpecularBorderBrush
import com.example.ui.theme.PrecisionMono

@Composable
fun QuickFocusSessionSheet(
    breathState: GuidedBreathState,
    soundscapeState: AmbientSoundscapeState,
    onSelectBreathPattern: (BreathPattern) -> Unit,
    onToggleBreathReset: () -> Unit,
    onCycleSoundscapeTrack: () -> Unit,
    onToggleSoundscapePlay: () -> Unit,
    onStartSession: (durationMinutes: Int, mode: SessionMode, strictLock: Boolean) -> Unit,
    onOpenFullTimer: () -> Unit,
    onDismiss: () -> Unit,
    isPowerSaveMode: Boolean = false
) {
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    var selectedMinutes by remember { mutableIntStateOf(25) }
    var selectedMode by remember { mutableStateOf(SessionMode.DEEP_WORK) }
    var strictLock by remember { mutableStateOf(true) }
    val durations = listOf(15, 25, 45, 60)
    val projectedEndText = remember(selectedMinutes) {
        formatEndTimeClock(System.currentTimeMillis() + selectedMinutes * 60_000L, context)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            contentAlignment = Alignment.BottomCenter,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .navigationBarsPadding()
        ) {
            Surface(
                color = OpalDockGlass,
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(0.9.dp, OpalSpecularBorderBrush),
                shadowElevation = 24.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .testTag("quick_focus_session_sheet")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OpalSheetDragHandle()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OpalFocusGemVisual(
                                isSessionActive = true,
                                isPowerSaveMode = isPowerSaveMode,
                                size = 38.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Start Focus Session",
                                    color = MonoPureWhite,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = EditorialSans
                                )
                                Text(
                                    text = "${selectedMinutes}m • Ends $projectedEndText",
                                    color = AccentTeal,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = PrecisionMono,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close quick start",
                                tint = MonoSilver
                            )
                        }
                    }

                    // Mode Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(SessionMode.DEEP_WORK, SessionMode.POMODORO).forEach { mode ->
                            val isSelected = selectedMode == mode
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .opalSpringClickable(shape = RoundedCornerShape(14.dp)) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedMode = mode
                                    }
                                    .background(
                                        color = if (isSelected) AccentTealSoft else OpalGlassCardElevated,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .border(
                                        width = if (isSelected) 0.9.dp else 0.7.dp,
                                        brush = if (isSelected) OpalActiveBorderBrush else OpalSpecularBorderBrush,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                            ) {
                                Text(
                                    text = mode.title,
                                    color = if (isSelected) AccentTeal else MonoSilver,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    fontFamily = EditorialSans
                                )
                            }
                        }
                    }

                    // Precision Duration Chips + -1m / +1m Steppers
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val canMinus = selectedMinutes > 5
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .width(48.dp)
                                .height(46.dp)
                                .opalSpringClickable(
                                    enabled = canMinus,
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedMinutes = (selectedMinutes - 1).coerceAtLeast(5)
                                }
                                .background(OpalGlassCardElevated, RoundedCornerShape(14.dp))
                                .border(0.75.dp, MonoBorderHairline, RoundedCornerShape(14.dp))
                                .testTag("quick_minus_1m_button")
                        ) {
                            Text(
                                text = "-1m",
                                color = if (canMinus) AccentTeal else MonoMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PrecisionMono
                            )
                        }

                        durations.forEach { mins ->
                            val isSelected = selectedMinutes == mins
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .opalSpringClickable(shape = RoundedCornerShape(14.dp)) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedMinutes = mins
                                    }
                                    .background(
                                        color = if (isSelected) MonoPureWhite else OpalGlassCardElevated,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .border(
                                        width = 0.75.dp,
                                        color = if (isSelected) MonoPureWhite else MonoBorderHairline,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                            ) {
                                Text(
                                    text = "${mins}m",
                                    color = if (isSelected) MonoPureBlack else MonoSilver,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = PrecisionMono
                                )
                            }
                        }

                        val canPlus = selectedMinutes < 120
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .width(48.dp)
                                .height(46.dp)
                                .opalSpringClickable(
                                    enabled = canPlus,
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedMinutes = (selectedMinutes + 1).coerceAtMost(120)
                                }
                                .background(OpalGlassCardElevated, RoundedCornerShape(14.dp))
                                .border(0.75.dp, MonoBorderHairline, RoundedCornerShape(14.dp))
                                .testTag("quick_plus_1m_button")
                        ) {
                            Text(
                                text = "+1m",
                                color = if (canPlus) AccentTeal else MonoMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PrecisionMono
                            )
                        }
                    }

                    // Strict Lock Toggle
                    OpalGlassSurface(
                        shape = RoundedCornerShape(16.dp),
                        elevated = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Strict Curfew",
                                    tint = if (strictLock) AccentTeal else MonoMuted,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Deep Focus Curfew",
                                        color = MonoPureWhite,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = EditorialSans
                                    )
                                    Text(
                                        text = if (strictLock) "No Snooze breaks during session" else "Allow mindful break passes",
                                        color = MonoMuted,
                                        fontSize = 11.sp,
                                        fontFamily = EditorialSans
                                    )
                                }
                            }
                            Switch(
                                checked = strictLock,
                                onCheckedChange = { strictLock = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MonoPureBlack,
                                    checkedTrackColor = AccentTeal,
                                    uncheckedThumbColor = MonoSilver,
                                    uncheckedTrackColor = MonoSurfaceHighlight,
                                    uncheckedBorderColor = MonoBorderStrong
                                )
                            )
                        }
                    }

                    // Mindful Quick Toggles: Guided Breath Reset & Ambient Soundscape
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OpalGlassSurface(
                            shape = RoundedCornerShape(14.dp),
                            elevated = true,
                            highlighted = breathState.isRunning,
                            modifier = Modifier
                                .weight(1f)
                                .opalSpringClickable(shape = RoundedCornerShape(14.dp)) {
                                    if (!breathState.isRunning) {
                                        onSelectBreathPattern(breathState.pattern)
                                    }
                                    onToggleBreathReset()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Air,
                                    contentDescription = "Guided Breath Reset",
                                    tint = if (breathState.isRunning) AccentTeal else MonoSilver,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(7.dp))
                                Column {
                                    Text(
                                        text = if (breathState.isRunning) "Breathing..." else "Breath Reset",
                                        color = MonoPureWhite,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = EditorialSans
                                    )
                                    Text(
                                        text = breathState.pattern.title,
                                        color = MonoMuted,
                                        fontSize = 10.sp,
                                        fontFamily = EditorialSans
                                    )
                                }
                            }
                        }

                        OpalGlassSurface(
                            shape = RoundedCornerShape(14.dp),
                            elevated = true,
                            highlighted = soundscapeState.isPlaying,
                            modifier = Modifier
                                .weight(1f)
                                .opalSpringClickable(shape = RoundedCornerShape(14.dp)) {
                                    if (soundscapeState.isPlaying) {
                                        onCycleSoundscapeTrack()
                                    } else {
                                        onToggleSoundscapePlay()
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GraphicEq,
                                    contentDescription = "Ambient Soundscape",
                                    tint = if (soundscapeState.isPlaying) AccentTeal else MonoSilver,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(7.dp))
                                Column {
                                    Text(
                                        text = if (soundscapeState.isPlaying) "Playing" else "Soundscape",
                                        color = MonoPureWhite,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = EditorialSans
                                    )
                                    Text(
                                        text = soundscapeState.selectedTrack.title,
                                        color = MonoMuted,
                                        fontSize = 10.sp,
                                        fontFamily = EditorialSans
                                    )
                                }
                            }
                        }
                    }

                    // Primary Start Session + Full Timer Link
                    OpalPrimaryPillButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onStartSession(selectedMinutes, selectedMode, strictLock)
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_start_confirm_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Start Session",
                            tint = MonoPureBlack,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Start ${selectedMinutes}m Session",
                            color = MonoPureBlack,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = EditorialSans
                        )
                    }

                    OpalSecondaryPillButton(
                        onClick = {
                            onDismiss()
                            onOpenFullTimer()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_start_open_advanced_timer")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Open Full Timer & Lockdown Setup",
                            tint = MonoSilver,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Full Dial, Lockdown & Audio Controls",
                            color = MonoSilver,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = EditorialSans
                        )
                    }
                }
            }
        }
    }
}

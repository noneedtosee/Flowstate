package com.example.wear.ui.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.CircularProgressIndicator
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.Text
import com.example.wear.model.WatchUiState
import com.example.wear.ui.components.WatchBreathingBrandLockup
import com.example.wear.ui.theme.WatchAmber
import com.example.wear.ui.theme.WatchCoral
import com.example.wear.ui.theme.WatchIceBlue
import com.example.wear.ui.theme.WatchIceBlueSoft
import com.example.wear.ui.theme.WatchOledBlack
import com.example.wear.ui.theme.WatchPureWhite
import com.example.wear.ui.theme.WatchSilver
import com.example.wear.ui.theme.WatchSurfaceElevated

@Composable
fun FocusDialWatchPage(
    uiState: WatchUiState,
    onStartFocus: (Int) -> Unit,
    onPauseFocus: () -> Unit,
    onResumeFocus: () -> Unit,
    onStopFocus: () -> Unit
) {
    val snapshot = uiState.snapshot
    val ringProgress = if (snapshot.isRunning) snapshot.sessionProgress else snapshot.dailyFocusGoalProgress
    val ringColor = when {
        snapshot.isRunning && snapshot.isPaused -> WatchAmber
        snapshot.isRunning -> WatchIceBlue
        snapshot.isDailyGoalMet -> WatchIceBlue
        else -> WatchIceBlue.copy(alpha = 0.85f)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(WatchOledBlack)
    ) {
        CircularProgressIndicator(
            progress = ringProgress,
            modifier = Modifier
                .fillMaxSize()
                .padding(2.dp),
            indicatorColor = ringColor,
            trackColor = WatchIceBlueSoft.copy(alpha = 0.45f),
            strokeWidth = 4.5.dp
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            WatchBreathingBrandLockup(isActive = snapshot.isRunning)

            Spacer(modifier = Modifier.height(6.dp))

            if (snapshot.isRunning) {
                Text(
                    text = if (snapshot.isPaused) "PAUSED" else snapshot.modeTitle.uppercase(),
                    color = if (snapshot.isPaused) WatchAmber else WatchIceBlue,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    maxLines = 1
                )

                Text(
                    text = snapshot.formattedRemaining,
                    color = WatchPureWhite,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp,
                    maxLines = 1,
                    modifier = Modifier.testTag("watch_timer_text")
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { if (snapshot.isPaused) onResumeFocus() else onPauseFocus() },
                        colors = ButtonDefaults.buttonColors(
                            backgroundColor = if (snapshot.isPaused) WatchIceBlue else WatchSurfaceElevated,
                            contentColor = if (snapshot.isPaused) WatchOledBlack else WatchPureWhite
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("watch_pause_resume_button")
                    ) {
                        Icon(
                            imageVector = if (snapshot.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = if (snapshot.isPaused) "Resume focus session" else "Pause focus session",
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Button(
                        onClick = onStopFocus,
                        colors = ButtonDefaults.buttonColors(
                            backgroundColor = WatchCoral.copy(alpha = 0.22f),
                            contentColor = WatchCoral
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("watch_stop_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = "Stop focus session",
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            } else {
                Text(
                    text = if (snapshot.isDailyGoalMet) {
                        "GOAL MET • ${snapshot.todayFocusedMinutes}m"
                    } else {
                        "TODAY ${snapshot.todayFocusedMinutes}/${snapshot.dailyFocusGoalMinutes}m"
                    },
                    color = WatchSilver,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "${snapshot.streakDays}d Streak • ${snapshot.careerPoints} PTS",
                    color = WatchIceBlue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DurationQuickStartButton(
                        minutes = 15,
                        highlighted = false,
                        testTag = "watch_start_15m",
                        onClick = { onStartFocus(15) }
                    )
                    DurationQuickStartButton(
                        minutes = 25,
                        highlighted = true,
                        testTag = "watch_start_25m",
                        onClick = { onStartFocus(25) }
                    )
                    DurationQuickStartButton(
                        minutes = 45,
                        highlighted = false,
                        testTag = "watch_start_45m",
                        onClick = { onStartFocus(45) }
                    )
                }

                val footerText = uiState.statusMessage ?: if (uiState.unsyncedSessionCount > 0) {
                    val count = uiState.unsyncedSessionCount
                    if (count == 1) "1 session queued for phone" else "$count sessions queued for phone"
                } else {
                    null
                }
                footerText?.let { msg ->
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = msg,
                        color = WatchIceBlue,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DurationQuickStartButton(
    minutes: Int,
    highlighted: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            backgroundColor = if (highlighted) WatchIceBlue else WatchSurfaceElevated,
            contentColor = if (highlighted) WatchOledBlack else WatchPureWhite
        ),
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag)
    ) {
        Text(
            text = "${minutes}m",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

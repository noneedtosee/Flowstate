package com.example.wear.ui.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.ScalingLazyListAnchorType
import androidx.wear.compose.foundation.lazy.ScalingLazyListState
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material.Card
import androidx.wear.compose.material.CardDefaults
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.CircularProgressIndicator
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.ListHeader
import androidx.wear.compose.material.Text
import com.example.wear.model.WatchSnapshot
import com.example.wear.model.WatchUiState
import com.example.wear.model.formatWatchHoursMinutes
import com.example.wear.ui.theme.WatchAmber
import com.example.wear.ui.theme.WatchBorder
import com.example.wear.ui.theme.WatchCoral
import com.example.wear.ui.theme.WatchIceBlue
import com.example.wear.ui.theme.WatchIceBlueSoft
import com.example.wear.ui.theme.WatchMuted
import com.example.wear.ui.theme.WatchOledBlack
import com.example.wear.ui.theme.WatchPureWhite
import com.example.wear.ui.theme.WatchSilver
import com.example.wear.ui.theme.WatchSurface
import com.example.wear.ui.theme.WatchSurfaceElevated
import kotlinx.coroutines.launch

@Composable
fun ProgressWatchPage(
    isCurrentPage: Boolean,
    listState: ScalingLazyListState,
    uiState: WatchUiState,
    onClaimCheckIn: () -> Unit
) {
    val snapshot = uiState.snapshot
    val recentSessions = remember(uiState.watchSessions) {
        uiState.watchSessions.asReversed().take(5)
    }
    val focusRequester = remember { FocusRequester() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(isCurrentPage) {
        if (isCurrentPage) {
            try {
                focusRequester.requestFocus()
            } catch (_: Exception) {
            }
        }
    }

    ScalingLazyColumn(
        state = listState,
        anchorType = ScalingLazyListAnchorType.ItemStart,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxSize()
            .onRotaryScrollEvent { event ->
                scope.launch { listState.scrollBy(event.verticalScrollPixels) }
                true
            }
            .focusRequester(focusRequester)
            .focusable()
    ) {
        item {
            ListHeader {
                Text(
                    text = "DAILY PROGRESS",
                    color = WatchIceBlue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }

        item {
            WatchMetricCard(
                title = "Focus Goal",
                primaryValue = "${snapshot.todayFocusedMinutes}m / ${snapshot.dailyFocusGoalMinutes}m",
                subtitle = if (snapshot.isDailyGoalMet) {
                    "Daily target completed"
                } else {
                    "${snapshot.remainingGoalMinutesToday}m left today"
                },
                accentColor = WatchIceBlue,
                trailingProgress = snapshot.dailyFocusGoalProgress
            )
        }

        item {
            WatchMetricCard(
                title = "Streak & Score",
                primaryValue = "${snapshot.streakDays} Days",
                subtitle = "Best ${snapshot.bestStreakDays}d • Score ${snapshot.focusScore}/100",
                accentColor = if (snapshot.streakDays > 0) WatchAmber else WatchSilver,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = "Focus streak",
                        tint = WatchAmber,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )
        }

        item {
            WatchMetricCard(
                title = snapshot.tierName,
                primaryValue = "${snapshot.careerPoints} PTS",
                subtitle = "+${snapshot.pointsEarnedToday} earned today",
                accentColor = WatchIceBlue,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = "Focus points",
                        tint = WatchIceBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )
        }

        item {
            Chip(
                onClick = onClaimCheckIn,
                enabled = !snapshot.hasClaimedDailyCheckInToday,
                label = {
                    Text(
                        text = if (snapshot.hasClaimedDailyCheckInToday) "Checked In Today" else "Check-In +30 PTS",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Daily check-in",
                        modifier = Modifier.size(18.dp)
                    )
                },
                colors = ChipDefaults.chipColors(
                    backgroundColor = if (snapshot.hasClaimedDailyCheckInToday) WatchSurface else WatchIceBlue,
                    contentColor = if (snapshot.hasClaimedDailyCheckInToday) WatchSilver else WatchOledBlack,
                    disabledBackgroundColor = WatchSurface,
                    disabledContentColor = WatchSilver
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("watch_checkin_chip")
            )
        }

        if (recentSessions.isNotEmpty()) {
            item {
                ListHeader {
                    Text(
                        text = "WATCH SESSIONS (${uiState.watchSessions.size})",
                        color = WatchIceBlue,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }
            }
            items(recentSessions, key = { it.id }) { session ->
                val isSynced = session.id in uiState.syncedSessionIds
                val mins = (session.actualDurationSeconds / 60).coerceAtLeast(1)
                WatchMetricCard(
                    title = if (isSynced) "SYNCED TO PHONE" else "SAVED ON WATCH",
                    primaryValue = "${session.modeTitle} • ${mins}m",
                    subtitle = "+${session.earnedPoints} PTS • ${if (session.completedNaturally) "Completed" else "Stopped"}",
                    accentColor = if (isSynced) WatchIceBlue else WatchAmber
                )
            }
        }
    }
}

@Composable
fun ScreenTimeWatchPage(
    isCurrentPage: Boolean,
    listState: ScalingLazyListState,
    snapshot: WatchSnapshot
) {
    val focusRequester = remember { FocusRequester() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(isCurrentPage) {
        if (isCurrentPage) {
            try {
                focusRequester.requestFocus()
            } catch (_: Exception) {
            }
        }
    }

    val budgetAccent = when {
        snapshot.weeklyPercentageUsed >= 100 -> WatchCoral
        snapshot.weeklyPercentageUsed >= 80 -> WatchAmber
        else -> WatchIceBlue
    }

    ScalingLazyColumn(
        state = listState,
        anchorType = ScalingLazyListAnchorType.ItemStart,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxSize()
            .onRotaryScrollEvent { event ->
                scope.launch { listState.scrollBy(event.verticalScrollPixels) }
                true
            }
            .focusRequester(focusRequester)
            .focusable()
    ) {
        item {
            ListHeader {
                Text(
                    text = "SCREEN TIME",
                    color = WatchIceBlue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }

        item {
            WatchMetricCard(
                title = "Phone Today",
                primaryValue = snapshot.formattedTodayScreenTime,
                subtitle = "Saved ${snapshot.formattedSavedTime}",
                accentColor = WatchIceBlue
            )
        }

        item {
            WatchMetricCard(
                title = "Weekly Budget",
                primaryValue = "${snapshot.weeklyPercentageUsed}%",
                subtitle = "${snapshot.formattedWeeklyUsed} / ${snapshot.formattedWeeklyBudget}",
                accentColor = budgetAccent,
                trailingProgress = (snapshot.weeklyPercentageUsed / 100f).coerceIn(0f, 1f)
            )
        }

        item {
            WatchMetricCard(
                title = "App Shield",
                primaryValue = "${snapshot.shieldedAppsCount} Shielded",
                subtitle = if (snapshot.activeBreakCount > 0) {
                    "${snapshot.activeBreakCount} break active • ${snapshot.temptationsResistedToday} resisted"
                } else {
                    "${snapshot.temptationsResistedToday} temptations resisted"
                },
                accentColor = if (snapshot.activeBreakCount > 0) WatchAmber else WatchIceBlue
            )
        }

        if (snapshot.topApps.isEmpty()) {
            item {
                Card(
                    onClick = {},
                    backgroundPainter = CardDefaults.cardBackgroundPainter(
                        startBackgroundColor = WatchSurface,
                        endBackgroundColor = WatchSurface
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Pair your phone to mirror distracting app limits on Fossil Gen 6.",
                        color = WatchMuted,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Start
                    )
                }
            }
        } else {
            items(snapshot.topApps) { app ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(WatchSurface)
                        .border(1.dp, WatchBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.name,
                            color = WatchPureWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (app.isBlocked) "Shielded" else "Tracked",
                            color = if (app.isBlocked) WatchIceBlue else WatchMuted,
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = formatWatchHoursMinutes(app.minutes),
                        color = WatchSilver,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun SyncWatchPage(
    isCurrentPage: Boolean,
    listState: ScalingLazyListState,
    uiState: WatchUiState,
    onSyncNow: () -> Unit,
    onSignInGoogleCloud: (android.content.Context) -> Unit,
    onSyncGoogleCloudNow: () -> Unit,
    onSignOutGoogleCloud: () -> Unit,
    onOpenDirectPair: () -> Unit,
    onUnlinkDirectPhone: () -> Unit
) {
    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(isCurrentPage) {
        if (isCurrentPage) {
            try {
                focusRequester.requestFocus()
            } catch (_: Exception) {
            }
        }
    }

    val syncAgeText = if (uiState.lastSyncedAtMillis <= 0L) {
        "Standalone watch storage active"
    } else {
        val elapsedMin = ((System.currentTimeMillis() - uiState.lastSyncedAtMillis).coerceAtLeast(0L) / 60_000L).toInt()
        if (elapsedMin < 1) "Synced just now" else "Synced ${elapsedMin}m ago"
    }

    ScalingLazyColumn(
        state = listState,
        anchorType = ScalingLazyListAnchorType.ItemStart,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxSize()
            .onRotaryScrollEvent { event ->
                scope.launch { listState.scrollBy(event.verticalScrollPixels) }
                true
            }
            .focusRequester(focusRequester)
            .focusable()
    ) {
        item {
            ListHeader {
                Text(
                    text = "FOSSIL GEN 6",
                    color = WatchIceBlue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }

        val linkTitle = when {
            uiState.isCloudConnected -> "Google Cloud"
            uiState.hasDirectWifiLink -> "Wi-Fi Linked"
            uiState.connectedPhoneName != null -> "Phone Linked"
            else -> "Standalone Mode"
        }
        val linkValue = when {
            uiState.isCloudConnected -> uiState.cloudUserEmail ?: "Signed In"
            uiState.hasDirectWifiLink -> uiState.directPhoneName ?: uiState.directPhoneHost ?: "Wi-Fi Phone"
            uiState.connectedPhoneName != null -> uiState.connectedPhoneName
            else -> "Watch Independent"
        }

        item {
            WatchMetricCard(
                title = linkTitle,
                primaryValue = linkValue,
                subtitle = syncAgeText,
                accentColor = if (uiState.isPhoneConnected) WatchIceBlue else WatchAmber,
                leadingIcon = {
                    Icon(
                        imageVector = when {
                            uiState.isCloudConnected -> Icons.Rounded.CloudDone
                            uiState.hasDirectWifiLink -> Icons.Rounded.Wifi
                            uiState.connectedPhoneName != null -> Icons.Rounded.PhoneAndroid
                            else -> Icons.Rounded.Watch
                        },
                        contentDescription = "Connection status",
                        tint = if (uiState.isPhoneConnected) WatchIceBlue else WatchAmber,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )
        }

        item {
            Chip(
                onClick = onSyncNow,
                label = {
                    Text(
                        text = if (uiState.isSyncing || uiState.isCloudSyncing) "Syncing..." else "Sync Now",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                },
                secondaryLabel = if (uiState.unsyncedSessionCount > 0) {
                    {
                        val count = uiState.unsyncedSessionCount
                        Text(
                            text = if (count == 1) "1 school session ready" else "$count school sessions ready",
                            fontSize = 9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    null
                },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Sync,
                        contentDescription = "Sync now",
                        modifier = Modifier.size(18.dp)
                    )
                },
                colors = ChipDefaults.chipColors(
                    backgroundColor = WatchIceBlue,
                    contentColor = WatchOledBlack
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("watch_sync_button")
            )
        }

        if (!uiState.isCloudConnected) {
            item {
                Chip(
                    onClick = { onSignInGoogleCloud(context) },
                    enabled = !uiState.isCloudSyncing,
                    label = {
                        Text(
                            text = if (uiState.isCloudSyncing) "Signing In..." else "Google Cloud Sign-In",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.CloudQueue,
                            contentDescription = "Sign in with Google Cloud",
                            modifier = Modifier.size(17.dp)
                        )
                    },
                    colors = ChipDefaults.chipColors(
                        backgroundColor = WatchSurfaceElevated,
                        contentColor = WatchPureWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("watch_google_signin_button")
                )
            }
        } else {
            item {
                Chip(
                    onClick = onSyncGoogleCloudNow,
                    enabled = !uiState.isCloudSyncing,
                    label = {
                        Text(
                            text = if (uiState.isCloudSyncing) "Syncing Cloud..." else "Cloud Sync Now",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    },
                    secondaryLabel = {
                        Text(
                            text = uiState.cloudUserEmail ?: "",
                            fontSize = 9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.CloudDone,
                            contentDescription = "Sync with Google Cloud",
                            modifier = Modifier.size(17.dp)
                        )
                    },
                    colors = ChipDefaults.chipColors(
                        backgroundColor = WatchSurfaceElevated,
                        contentColor = WatchPureWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("watch_cloud_sync_now_button")
                )
            }
            item {
                Chip(
                    onClick = onSignOutGoogleCloud,
                    label = {
                        Text(
                            text = "Sign Out Google",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Logout,
                            contentDescription = "Sign out Google Cloud",
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = ChipDefaults.chipColors(
                        backgroundColor = WatchSurface,
                        contentColor = WatchSilver
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            Chip(
                onClick = onOpenDirectPair,
                label = {
                    Text(
                        text = if (uiState.hasDirectWifiLink) "Change Wi-Fi Phone" else "Link Unpaired Phone",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Wifi,
                        contentDescription = "Link unpaired phone over Wi-Fi",
                        modifier = Modifier.size(17.dp)
                    )
                },
                colors = ChipDefaults.chipColors(
                    backgroundColor = WatchSurfaceElevated,
                    contentColor = WatchPureWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("watch_pair_wifi_button")
            )
        }

        if (uiState.hasDirectWifiLink) {
            item {
                Chip(
                    onClick = onUnlinkDirectPhone,
                    label = {
                        Text(
                            text = "Unlink Wi-Fi Phone",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.LinkOff,
                            contentDescription = "Unlink Wi-Fi phone",
                            modifier = Modifier.size(17.dp)
                        )
                    },
                    colors = ChipDefaults.chipColors(
                        backgroundColor = WatchSurface,
                        contentColor = WatchSilver
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun WatchMetricCard(
    title: String,
    primaryValue: String,
    subtitle: String,
    accentColor: Color,
    trailingProgress: Float? = null,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(WatchSurface)
            .border(1.dp, WatchBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            if (leadingIcon != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(WatchSurfaceElevated)
                ) {
                    leadingIcon()
                }
                Spacer(modifier = Modifier.width(8.dp))
            }
            Column {
                Text(
                    text = title.uppercase(),
                    color = WatchMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = primaryValue,
                    color = WatchPureWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = accentColor,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailingProgress != null) {
            Spacer(modifier = Modifier.width(8.dp))
            CircularProgressIndicator(
                progress = trailingProgress,
                modifier = Modifier.size(26.dp),
                indicatorColor = accentColor,
                trackColor = WatchIceBlueSoft,
                strokeWidth = 3.5.dp
            )
        }
    }
}

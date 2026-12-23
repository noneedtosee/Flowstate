package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.BrandDisplay
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoBorderStrong
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoVoid
import com.example.ui.theme.OpalGlassCardElevated
import com.example.ui.theme.PrecisionMono
import com.example.wearsync.LocalWatchSyncServer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchSyncDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val bridgeState by LocalWatchSyncServer.state.collectAsState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        LocalWatchSyncServer.ensureInitialized(context)
        if (!bridgeState.isRunning) {
            LocalWatchSyncServer.start(context)
        } else {
            LocalWatchSyncServer.refreshNetworkAddresses()
        }
    }

    BackHandler(onBack = onDismiss)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MonoVoid,
        contentColor = MonoPureWhite,
        scrimColor = MonoPureBlack.copy(alpha = 0.72f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { OpalSheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
                .testTag("watch_sync_dialog"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(AccentTealSoft)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Watch,
                                contentDescription = "Fossil Gen 6 Wi-Fi Sync",
                                tint = AccentTeal,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Watch Wi-Fi Bridge",
                                color = MonoPureWhite,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = BrandDisplay
                            )
                            Text(
                                text = "Sync unpaired Fossil Gen 6 over Wi-Fi",
                                color = MonoSilver,
                                fontSize = 12.sp,
                                fontFamily = EditorialSans
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("close_watch_sync_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Watch Sync",
                            tint = MonoSilver
                        )
                    }
                }

                // Active Switch Card
                OpalGlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    highlighted = bridgeState.isRunning,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (bridgeState.isRunning) "Bridge Listening" else "Bridge Paused",
                                color = if (bridgeState.isRunning) AccentTeal else MonoPureWhite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (bridgeState.isRunning) {
                                    "Ready on port ${bridgeState.port}"
                                } else {
                                    bridgeState.errorMessage ?: "Turn on so your watch can sync directly"
                                },
                                color = MonoSilver,
                                fontSize = 12.sp
                            )
                        }
                        Switch(
                            checked = bridgeState.isRunning,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    LocalWatchSyncServer.start(context)
                                } else {
                                    LocalWatchSyncServer.stop(context)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MonoPureBlack,
                                checkedTrackColor = AccentTeal,
                                uncheckedThumbColor = MonoSilver,
                                uncheckedTrackColor = OpalGlassCardElevated,
                                uncheckedBorderColor = MonoBorderStrong
                            ),
                            modifier = Modifier.testTag("watch_bridge_toggle")
                        )
                    }
                }

                // Pairing PIN + IP Display Card
                OpalGlassSurface(
                    elevated = true,
                    highlighted = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Watch Pairing Code",
                                    color = MonoMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = EditorialSans
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = bridgeState.pairingPin.toCharArray().joinToString(" "),
                                    color = AccentTeal,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = PrecisionMono,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    modifier = Modifier.testTag("watch_pairing_pin")
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    LocalWatchSyncServer.regeneratePin(context)
                                },
                                border = BorderStroke(0.65.dp, MonoBorderStrong),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "New Pairing Code",
                                    tint = MonoSilver,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "New PIN",
                                    color = MonoPureWhite,
                                    fontSize = 12.sp,
                                    fontFamily = EditorialSans
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MonoVoid)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Wifi,
                                    contentDescription = "Phone IP Address",
                                    tint = AccentTeal,
                                    modifier = Modifier.size(16.dp)
                                )
                                Column {
                                    Text(
                                        text = "Phone IP (if asked by watch)",
                                        color = MonoMuted,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = EditorialSans
                                    )
                                    val ipDisplay = if (bridgeState.hostAddresses.isEmpty()) {
                                        "Connect Wi-Fi or Hotspot"
                                    } else {
                                        "${bridgeState.hostAddresses.first()} : ${bridgeState.port}"
                                    }
                                    Text(
                                        text = ipDisplay,
                                        color = MonoPureWhite,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = PrecisionMono,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                }
                            }

                            IconButton(
                                onClick = { LocalWatchSyncServer.refreshNetworkAddresses() },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Refresh Phone IP",
                                    tint = MonoSilver,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        if (bridgeState.lastSyncAtMillis > 0L) {
                            val minsAgo = ((System.currentTimeMillis() - bridgeState.lastSyncAtMillis).coerceAtLeast(0L) / 60_000L).toInt()
                            val ageLabel = if (minsAgo < 1) "just now" else "${minsAgo}m ago"
                            Text(
                                text = "Last watch sync: $ageLabel (${bridgeState.lastWatchIp ?: "Wi-Fi"})",
                                color = AccentTeal,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Clear Step-by-Step Guide
                OpalGlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Text(
                            text = "How to link without the paired phone",
                            color = MonoMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = EditorialSans
                        )
                        Text(
                            text = "1. Put this phone and your Fossil Gen 6 on the same Wi-Fi (or connect your watch to this phone's Mobile Hotspot).",
                            color = MonoSilver,
                            fontSize = 12.sp,
                            fontFamily = EditorialSans
                        )
                        Text(
                            text = "2. On your watch, open Flowstate, swipe right to the Sync screen, and tap Link Unpaired Phone.",
                            color = MonoSilver,
                            fontSize = 12.sp,
                            fontFamily = EditorialSans
                        )
                        Text(
                            text = "3. Tap this phone when found (or type the IP above once) and enter the 4-digit PIN.",
                            color = MonoSilver,
                            fontSize = 12.sp,
                            fontFamily = EditorialSans
                        )
                    }
                }

                OpalPrimaryPillButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        text = "Done",
                        color = MonoPureBlack,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = EditorialSans
                    )
                }
            }
    }
}

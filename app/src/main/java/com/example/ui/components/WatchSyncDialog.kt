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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoBorderHairline
import com.example.ui.theme.MonoBorderStrong
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurface
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.PrecisionMono
import com.example.wearsync.LocalWatchSyncServer

@Composable
fun WatchSyncDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bridgeState by LocalWatchSyncServer.state.collectAsState()

    LaunchedEffect(Unit) {
        LocalWatchSyncServer.ensureInitialized(context)
        if (!bridgeState.isRunning) {
            LocalWatchSyncServer.start(context)
        } else {
            LocalWatchSyncServer.refreshNetworkAddresses()
        }
    }

    BackHandler(onBack = onDismiss)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MonoPureBlack,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, MonoBorderStrong),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 520.dp)
                .testTag("watch_sync_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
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
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = EditorialSans
                            )
                            Text(
                                text = "Sync unpaired Fossil Gen 6 over Wi-Fi",
                                color = MonoMuted,
                                fontSize = 12.sp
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
                Surface(
                    color = MonoSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MonoBorderHairline),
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
                                checkedTrackColor = AccentTeal
                            ),
                            modifier = Modifier.testTag("watch_bridge_toggle")
                        )
                    }
                }

                // Pairing PIN + IP Display Card
                Surface(
                    color = MonoSurfaceElevated,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, AccentTeal.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(
                                    text = "WATCH PAIRING CODE",
                                    color = MonoMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = bridgeState.pairingPin.toCharArray().joinToString(" "),
                                    color = AccentTeal,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = PrecisionMono,
                                    modifier = Modifier.testTag("watch_pairing_pin")
                                )
                            }

                            OutlinedButton(
                                onClick = { LocalWatchSyncServer.regeneratePin(context) },
                                border = BorderStroke(1.dp, MonoBorderStrong),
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
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MonoSurface)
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
                                        text = "PHONE IP (IF ASKED BY WATCH)",
                                        color = MonoMuted,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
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
                                        fontFamily = PrecisionMono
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
                Surface(
                    color = MonoSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MonoBorderHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Text(
                            text = "HOW TO LINK WITHOUT THE PAIRED PHONE",
                            color = MonoMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp
                        )
                        Text(
                            text = "1. Put this phone and your Fossil Gen 6 on the same Wi-Fi (or connect your watch to this phone's Mobile Hotspot).",
                            color = MonoSilver,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "2. On your watch, open Flowstate, swipe right to the Sync screen, and tap Link Unpaired Phone.",
                            color = MonoSilver,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "3. Tap this phone when found (or type the IP above once) and enter the 4-digit PIN.",
                            color = MonoSilver,
                            fontSize = 12.sp
                        )
                    }
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentTeal,
                        contentColor = MonoPureBlack
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        text = "Done",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

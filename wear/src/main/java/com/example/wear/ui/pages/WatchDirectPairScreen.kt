package com.example.wear.ui.pages

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.ScalingLazyListAnchorType
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.ListHeader
import androidx.wear.compose.material.Text
import com.example.wear.model.WatchUiState
import com.example.wear.ui.theme.WatchBorder
import com.example.wear.ui.theme.WatchCoral
import com.example.wear.ui.theme.WatchIceBlue
import com.example.wear.ui.theme.WatchMuted
import com.example.wear.ui.theme.WatchOledBlack
import com.example.wear.ui.theme.WatchPureWhite
import com.example.wear.ui.theme.WatchSilver
import com.example.wear.ui.theme.WatchSurface
import com.example.wear.ui.theme.WatchSurfaceElevated

private enum class PairStep {
    DISCOVER,
    MANUAL_IP,
    ENTER_PIN
}

@Composable
fun WatchDirectPairScreen(
    uiState: WatchUiState,
    onDiscoverPhones: () -> Unit,
    onPairPhone: (host: String, port: Int, pin: String, name: String?) -> Unit,
    onClearError: () -> Unit,
    onClose: () -> Unit
) {
    var step by remember { mutableStateOf(PairStep.DISCOVER) }
    var selectedHost by remember { mutableStateOf(uiState.directPhoneHost ?: "192.168.") }
    var selectedPort by remember { mutableStateOf(uiState.directPhonePort.takeIf { it > 0 } ?: 8765) }
    var selectedPhoneName by remember { mutableStateOf<String?>(uiState.directPhoneName) }
    var enteredPin by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        onDiscoverPhones()
    }

    BackHandler {
        when (step) {
            PairStep.ENTER_PIN -> {
                onClearError()
                step = PairStep.DISCOVER
            }
            PairStep.MANUAL_IP -> {
                onClearError()
                step = PairStep.DISCOVER
            }
            PairStep.DISCOVER -> onClose()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WatchOledBlack)
    ) {
        when (step) {
            PairStep.DISCOVER -> {
                val listState = rememberScalingLazyListState()
                ScalingLazyColumn(
                    state = listState,
                    anchorType = ScalingLazyListAnchorType.ItemStart,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        ListHeader {
                            Text(
                                text = "LINK PHONE OVER WI-FI",
                                color = WatchIceBlue,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    if (uiState.isDiscoveringPhones) {
                        item {
                            Text(
                                text = "Scanning same Wi-Fi...",
                                color = WatchSilver,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            )
                        }
                    }

                    if (uiState.discoveredPhones.isEmpty() && !uiState.isDiscoveringPhones) {
                        item {
                            Text(
                                text = "Open Watch Sync on your Flowstate phone, then tap Scan or Enter IP.",
                                color = WatchMuted,
                                fontSize = 10.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    } else {
                        items(uiState.discoveredPhones) { phone ->
                            Chip(
                                onClick = {
                                    selectedHost = phone.host
                                    selectedPort = phone.port
                                    selectedPhoneName = phone.name
                                    enteredPin = ""
                                    onClearError()
                                    step = PairStep.ENTER_PIN
                                },
                                label = {
                                    Text(
                                        text = phone.name,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                secondaryLabel = {
                                    Text(
                                        text = phone.host,
                                        fontSize = 10.sp,
                                        maxLines = 1
                                    )
                                },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Rounded.PhoneAndroid,
                                        contentDescription = "Discovered phone",
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                colors = ChipDefaults.chipColors(
                                    backgroundColor = WatchIceBlue,
                                    contentColor = WatchOledBlack
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    item {
                        Chip(
                            onClick = onDiscoverPhones,
                            enabled = !uiState.isDiscoveringPhones,
                            label = {
                                Text(
                                    text = if (uiState.isDiscoveringPhones) "Scanning..." else "Scan Again",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Scan again",
                                    modifier = Modifier.size(17.dp)
                                )
                            },
                            colors = ChipDefaults.chipColors(
                                backgroundColor = WatchSurfaceElevated,
                                contentColor = WatchPureWhite
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        Chip(
                            onClick = {
                                onClearError()
                                if (selectedHost.isBlank()) selectedHost = "192.168."
                                step = PairStep.MANUAL_IP
                            },
                            label = {
                                Text(
                                    text = "Enter IP Manually",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.Dialpad,
                                    contentDescription = "Enter IP manually",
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

                    item {
                        Chip(
                            onClick = onClose,
                            label = {
                                Text(
                                    text = "Back",
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = ChipDefaults.chipColors(
                                backgroundColor = WatchSurface,
                                contentColor = WatchMuted
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            PairStep.MANUAL_IP -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                ) {
                    Text(
                        text = "PHONE IP ADDRESS",
                        color = WatchIceBlue,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = selectedHost.ifBlank { "192.168." },
                        color = WatchPureWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(WatchSurface)
                            .border(1.dp, WatchBorder, RoundedCornerShape(10.dp))
                            .padding(vertical = 6.dp, horizontal = 8.dp),
                        textAlign = TextAlign.Center
                    )

                    WatchNumericKeypad(
                        showDot = true,
                        onDigit = { digit ->
                            if (selectedHost.length < 15) selectedHost += digit
                        },
                        onBackspace = {
                            if (selectedHost.isNotEmpty()) selectedHost = selectedHost.dropLast(1)
                        }
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        KeypadActionButton(
                            label = "Back",
                            isPrimary = false,
                            onClick = { step = PairStep.DISCOVER },
                            modifier = Modifier.weight(1f)
                        )
                        KeypadActionButton(
                            label = "Next",
                            isPrimary = true,
                            onClick = {
                                selectedPort = 8765
                                selectedPhoneName = null
                                enteredPin = ""
                                onClearError()
                                step = PairStep.ENTER_PIN
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            PairStep.ENTER_PIN -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                ) {
                    Text(
                        text = "ENTER 4-DIGIT PIN",
                        color = WatchIceBlue,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    val displayPin = enteredPin.padEnd(4, '•').toCharArray().joinToString(" ")
                    Text(
                        text = displayPin,
                        color = WatchPureWhite,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(WatchSurface)
                            .border(1.dp, WatchIceBlue.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .padding(vertical = 5.dp)
                            .testTag("watch_pin_display")
                    )

                    if (uiState.pairingError != null) {
                        Text(
                            text = uiState.pairingError,
                            color = WatchCoral,
                            fontSize = 10.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }

                    WatchNumericKeypad(
                        showDot = false,
                        onDigit = { digit ->
                            onClearError()
                            if (enteredPin.length < 4 && digit != ".") {
                                enteredPin += digit
                            }
                        },
                        onBackspace = {
                            onClearError()
                            if (enteredPin.isNotEmpty()) {
                                enteredPin = enteredPin.dropLast(1)
                            }
                        }
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        KeypadActionButton(
                            label = "Back",
                            isPrimary = false,
                            onClick = {
                                onClearError()
                                step = PairStep.DISCOVER
                            },
                            modifier = Modifier.weight(1f)
                        )
                        KeypadActionButton(
                            label = if (uiState.isSyncing) "..." else "Pair",
                            isPrimary = true,
                            enabled = enteredPin.length == 4 && !uiState.isSyncing,
                            onClick = {
                                onPairPhone(selectedHost, selectedPort, enteredPin, selectedPhoneName)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WatchNumericKeypad(
    showDot: Boolean,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf(if (showDot) "." else "", "0", "⌫")
    )
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        rows.forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                row.forEach { key ->
                    if (key.isEmpty()) {
                        Spacer(modifier = Modifier.weight(1f))
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(WatchSurfaceElevated)
                                .border(1.dp, WatchBorder, RoundedCornerShape(8.dp))
                                .clickable {
                                    if (key == "⌫") onBackspace() else onDigit(key)
                                }
                        ) {
                            Text(
                                text = key,
                                color = WatchPureWhite,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeypadActionButton(
    label: String,
    isPrimary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val bg = when {
        !enabled -> WatchSurface
        isPrimary -> WatchIceBlue
        else -> WatchSurfaceElevated
    }
    val fg = when {
        !enabled -> WatchMuted
        isPrimary -> WatchOledBlack
        else -> WatchPureWhite
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, if (isPrimary && enabled) WatchIceBlue else WatchBorder, RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

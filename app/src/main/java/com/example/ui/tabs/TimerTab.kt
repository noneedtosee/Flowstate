package com.example.ui.tabs

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhonelinkLock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.compat.OreoCompat
import com.example.compat.SystemPermissionsStatus
import com.example.model.FocusIntensity
import com.example.model.FocusProgressState
import com.example.model.FocusSession
import com.example.model.SessionMode
import com.example.ui.components.OpalTimerDial
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberSoft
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
import com.example.ui.theme.MonoSurfaceHighlight
import com.example.ui.theme.PrecisionMono

@Composable
fun TimerTab(
    focusSession: FocusSession,
    focusProgress: FocusProgressState,
    permissionsStatus: SystemPermissionsStatus,
    onStartSession: (Int, SessionMode, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onPauseSession: () -> Unit,
    onResumeSession: () -> Unit,
    onStopSession: () -> Unit,
    onSetFocusIntensity: (FocusIntensity) -> Unit,
    onEnterLockdown: () -> Unit = {},
    onReEnableLockdown: () -> Unit = {},
    onRefreshPermissions: () -> Unit = {},
    isPowerSaveMode: Boolean = false,
    dialSize: Int = 220,
    modifier: Modifier = Modifier
) {
    var selectedMinutes by remember { mutableIntStateOf(25) }
    var selectedMode by remember { mutableStateOf(SessionMode.DEEP_WORK) }
    var isDeepFocus by remember { mutableStateOf(true) }
    var isLockdownMode by remember { mutableStateOf(true) }
    var releaseLockdownOnCall by remember { mutableStateOf(true) }
    var releaseLockdownOnWhatsApp by remember { mutableStateOf(true) }
    val context = LocalContext.current

    val phonePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onRefreshPermissions()
    }

    val presetDurations = listOf(1, 15, 25, 45, 60)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("timer_tab"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Session Status Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "FOCUS SESSION // CHRONOGRAPH",
                    color = MonoMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PrecisionMono,
                    letterSpacing = 1.1.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (focusSession.isRunning) "Focus Session Active" else "Select Intensity & Duration",
                    color = MonoPureWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = EditorialSans
                )
            }

            Surface(
                color = when {
                    focusSession.isPaused -> AccentAmberSoft
                    focusSession.isRunning -> AccentTealSoft
                    else -> MonoSurfaceElevated
                },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    0.8.dp,
                    when {
                        focusSession.isPaused -> AccentAmber.copy(alpha = 0.65f)
                        focusSession.isRunning -> AccentTeal.copy(alpha = 0.65f)
                        else -> MonoBorderHairline
                    }
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    focusSession.isPaused -> AccentAmber
                                    focusSession.isRunning -> AccentTeal
                                    else -> MonoSilver
                                }
                            )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            focusSession.isPaused -> "PAUSED"
                            focusSession.isRunning -> "ACTIVE"
                            else -> "READY"
                        },
                        color = when {
                            focusSession.isPaused -> AccentAmber
                            focusSession.isRunning -> AccentTeal
                            else -> MonoSilver
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PrecisionMono
                    )
                }
            }
        }

        // Central Chronograph Dial
        Surface(
            color = MonoSurface,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(
                width = if (focusSession.isRunning) 1.1.dp else 0.8.dp,
                color = when {
                    focusSession.isPaused -> AccentAmber.copy(alpha = 0.65f)
                    focusSession.isRunning -> AccentTeal.copy(alpha = 0.65f)
                    else -> MonoBorderHairline
                }
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp, horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                OpalTimerDial(
                    session = focusSession,
                    size = dialSize,
                    previewMinutes = selectedMinutes
                )

                if (focusSession.isRunning) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MonoSurfaceElevated)
                            .border(0.6.dp, MonoBorderHairline, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "DEPTH: ${focusProgress.currentIntensity.displayName.uppercase()}",
                            color = AccentTeal,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono
                        )
                        Text(
                            text = "MODE: ${focusSession.mode.title.uppercase()}",
                            color = MonoSilver,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono
                        )
                        Text(
                            text = if (focusSession.isDeepFocus) "STRICT LOCK" else "BALANCED",
                            color = MonoPureWhite,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (isPowerSaveMode) {
                            "BATTERY SAVER ACTIVE • LOW-WAKE ECO CLOCK"
                        } else {
                            "ECO CLOCK ACTIVE • PAUSES TICKER ON SCREEN OFF"
                        },
                        color = MonoMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PrecisionMono,
                        letterSpacing = 0.6.sp,
                        modifier = Modifier.testTag("eco_clock_status")
                    )
                }
            }
        }

        // Strategy & Configuration Card when idle
        if (!focusSession.isRunning) {
            Surface(
                color = MonoSurface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(0.8.dp, MonoBorderHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Focus Mode Selector
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "SESSION MODE",
                            color = MonoMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        val modeRows = remember { SessionMode.values().toList().chunked(2) }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            modeRows.forEach { rowModes ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    rowModes.forEach { mode ->
                                        val isSelected = selectedMode == mode
                                        Surface(
                                            color = if (isSelected) AccentTealSoft else MonoSurfaceElevated,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(
                                                0.9.dp,
                                                if (isSelected) AccentTeal else MonoBorderHairline
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .clickable { selectedMode = mode }
                                                .testTag("session_mode_${mode.name.lowercase()}")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center,
                                                modifier = Modifier.padding(horizontal = 10.dp)
                                            ) {
                                                Text(
                                                    text = mode.title,
                                                    color = if (isSelected) AccentTeal else MonoPureWhite,
                                                    fontSize = 12.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                    fontFamily = EditorialSans
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MonoBorderHairline, thickness = 0.6.dp)

                    // Focus Intensity Selector
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "FOCUS INTENSITY",
                            color = MonoMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FocusIntensity.values().forEach { intensity ->
                                val isSelected = focusProgress.currentIntensity == intensity
                                Surface(
                                    color = if (isSelected) AccentTeal else MonoSurfaceElevated,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        0.8.dp,
                                        if (isSelected) AccentTeal else MonoBorderHairline
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clickable { onSetFocusIntensity(intensity) }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = intensity.displayName,
                                            color = if (isSelected) MonoPureBlack else MonoPureWhite,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = EditorialSans
                                        )
                                        Text(
                                            text = intensity.code,
                                            color = if (isSelected) MonoPureBlack.copy(alpha = 0.72f) else MonoMuted,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = PrecisionMono
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MonoBorderHairline, thickness = 0.6.dp)

                    // Duration Presets
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "SESSION DURATION",
                            color = MonoMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            presetDurations.forEach { minutes ->
                                val isSelected = selectedMinutes == minutes
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) MonoPureWhite else MonoSurfaceElevated)
                                        .border(
                                            0.8.dp,
                                            if (isSelected) MonoPureWhite else MonoBorderHairline,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { selectedMinutes = minutes },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${minutes}m",
                                        color = if (isSelected) MonoPureBlack else MonoSilver,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
                                        fontFamily = PrecisionMono
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Phone Lockdown Mode Toggle
            Surface(
                color = MonoSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    0.8.dp,
                    if (isLockdownMode) AccentTeal.copy(alpha = 0.45f) else MonoBorderHairline
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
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
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isLockdownMode) AccentTealSoft else MonoSurfaceElevated)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhonelinkLock,
                                contentDescription = "Phone Lockdown Mode",
                                tint = if (isLockdownMode) AccentTeal else MonoMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Phone Lockdown Mode",
                                color = MonoPureWhite,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = EditorialSans
                            )
                            Text(
                                text = if (isLockdownMode) {
                                    "Locks phone until 00:00; shows remaining time on screen wake"
                                } else {
                                    "Standard session shield without full-screen device lock"
                                },
                                color = MonoMuted,
                                fontSize = 11.sp,
                                fontFamily = EditorialSans,
                                lineHeight = 15.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Switch(
                        checked = isLockdownMode,
                        onCheckedChange = { isLockdownMode = it },
                        modifier = Modifier.testTag("lockdown_mode_switch"),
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

            AnimatedVisibility(
                visible = isLockdownMode,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Unlock on Incoming Call Toggle
                    Surface(
                        color = MonoSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            0.8.dp,
                            if (releaseLockdownOnCall) MonoBorderStrong else MonoBorderHairline
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Call,
                                        contentDescription = "Unlock on Incoming Call",
                                        tint = if (releaseLockdownOnCall) AccentTeal else MonoMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "Unlock on Incoming Call",
                                            color = MonoPureWhite,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = EditorialSans
                                        )
                                        Text(
                                            text = if (releaseLockdownOnCall) {
                                                "Pauses lockdown when a call arrives; focus timer keeps running"
                                            } else {
                                                "Stay locked down even when receiving phone calls"
                                            },
                                            color = MonoMuted,
                                            fontSize = 11.sp,
                                            fontFamily = EditorialSans,
                                            lineHeight = 15.sp
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Switch(
                                    checked = releaseLockdownOnCall,
                                    onCheckedChange = { checked ->
                                        releaseLockdownOnCall = checked
                                        if (checked && !permissionsStatus.hasPhoneStatePermission) {
                                            phonePermissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
                                        }
                                    },
                                    modifier = Modifier.testTag("unlock_on_call_switch"),
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = MonoPureBlack,
                                        checkedTrackColor = AccentTeal,
                                        uncheckedThumbColor = MonoSilver,
                                        uncheckedTrackColor = MonoSurfaceHighlight,
                                        uncheckedBorderColor = MonoBorderStrong
                                    )
                                )
                            }

                            if (releaseLockdownOnCall && !permissionsStatus.hasPhoneStatePermission) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    color = AccentAmberSoft,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(0.6.dp, AccentAmber.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            phonePermissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
                                        }
                                        .testTag("grant_phone_state_button")
                                ) {
                                    Text(
                                        text = "TAP TO GRANT CALL DETECTION PERMISSION (OR AUDIO FALLBACK ACTIVE)",
                                        color = AccentAmber,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = PrecisionMono,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Unlock on WhatsApp Notification Toggle
                    Surface(
                        color = MonoSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            0.8.dp,
                            if (releaseLockdownOnWhatsApp) MonoBorderStrong else MonoBorderHairline
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.NotificationsActive,
                                        contentDescription = "Unlock on WhatsApp notification",
                                        tint = if (releaseLockdownOnWhatsApp) AccentTeal else MonoMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "Unlock on WhatsApp Message",
                                            color = MonoPureWhite,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = EditorialSans
                                        )
                                        Text(
                                            text = if (releaseLockdownOnWhatsApp) {
                                                "Releases lockdown when a WhatsApp notification arrives"
                                            } else {
                                                "Ignore WhatsApp notifications while locked down"
                                            },
                                            color = MonoMuted,
                                            fontSize = 11.sp,
                                            fontFamily = EditorialSans,
                                            lineHeight = 15.sp
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Switch(
                                    checked = releaseLockdownOnWhatsApp,
                                    onCheckedChange = { checked ->
                                        releaseLockdownOnWhatsApp = checked
                                        if (checked && !permissionsStatus.hasNotificationListenerPermission) {
                                            try {
                                                context.startActivity(OreoCompat.getNotificationListenerSettingsIntent())
                                            } catch (_: Exception) {
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("unlock_on_whatsapp_switch"),
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = MonoPureBlack,
                                        checkedTrackColor = AccentTeal,
                                        uncheckedThumbColor = MonoSilver,
                                        uncheckedTrackColor = MonoSurfaceHighlight,
                                        uncheckedBorderColor = MonoBorderStrong
                                    )
                                )
                            }

                            if (releaseLockdownOnWhatsApp && !permissionsStatus.hasNotificationListenerPermission) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    color = AccentAmberSoft,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(0.6.dp, AccentAmber.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            try {
                                                context.startActivity(OreoCompat.getNotificationListenerSettingsIntent())
                                            } catch (_: Exception) {
                                            }
                                        }
                                        .testTag("grant_notification_listener_button")
                                ) {
                                    Text(
                                        text = "TAP TO ENABLE NOTIFICATION ACCESS FOR WHATSAPP AUTO-UNLOCK",
                                        color = AccentAmber,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = PrecisionMono,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Strict Curfew Toggle
            Surface(
                color = MonoSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(0.8.dp, MonoBorderHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Strict Lock",
                            tint = if (isDeepFocus) AccentTeal else MonoMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Strict Curfew Lock",
                                color = MonoPureWhite,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = EditorialSans
                            )
                            Text(
                                text = if (isDeepFocus) {
                                    "Zero emergency exit until 00:00"
                                } else {
                                    "Balanced mode; 3s hold emergency exit"
                                },
                                color = MonoMuted,
                                fontSize = 11.sp,
                                fontFamily = EditorialSans,
                                lineHeight = 15.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Switch(
                        checked = isDeepFocus,
                        onCheckedChange = { isDeepFocus = it },
                        modifier = Modifier.testTag("strict_curfew_switch"),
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

            // Primary Start CTA
            Button(
                onClick = {
                    onStartSession(
                        selectedMinutes,
                        selectedMode,
                        isDeepFocus,
                        isLockdownMode,
                        releaseLockdownOnCall,
                        releaseLockdownOnWhatsApp
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentTeal,
                    contentColor = MonoPureBlack
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("start_focus_session_button")
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Start",
                    tint = MonoPureBlack,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isLockdownMode) {
                        "LOCK PHONE & START (${selectedMinutes} MIN)"
                    } else {
                        "START FOCUS SESSION (${selectedMinutes} MIN)"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = PrecisionMono
                )
            }
        } else {
            // In-Session Controls (Pause / Resume / End)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (focusSession.isPaused) {
                    Button(
                        onClick = onResumeSession,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentTeal,
                            contentColor = MonoPureBlack
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("resume_session_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Resume",
                            tint = MonoPureBlack,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "RESUME",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono
                        )
                    }
                } else {
                    Button(
                        onClick = onPauseSession,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MonoSurfaceElevated,
                            contentColor = MonoPureWhite
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_session_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Pause,
                            contentDescription = "Pause",
                            tint = MonoPureWhite,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "PAUSE",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono
                        )
                    }
                }

                OutlinedButton(
                    onClick = onStopSession,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MonoPureWhite
                    ),
                    border = BorderStroke(1.dp, MonoBorderStrong),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("stop_session_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Stop,
                        contentDescription = "End Session",
                        tint = MonoPureWhite,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "END SESSION",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono
                    )
                }
            }

            if (focusSession.lockdownReleasedForCall || focusSession.lockdownReleasedForWhatsApp) {
                val isWhatsApp = focusSession.lockdownReleasedForWhatsApp
                Surface(
                    color = AccentAmberSoft,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.8.dp, AccentAmber.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(
                            if (isWhatsApp) "lockdown_released_whatsapp_banner"
                            else "lockdown_released_call_banner"
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isWhatsApp) Icons.Default.NotificationsActive else Icons.Default.Call,
                            contentDescription = if (isWhatsApp) "Lockdown Released for WhatsApp" else "Lockdown Released for Call",
                            tint = AccentAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isWhatsApp) {
                                    "LOCKDOWN TURNED OFF FOR WHATSAPP"
                                } else {
                                    "LOCKDOWN TURNED OFF FOR CALL"
                                },
                                color = AccentAmber,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = PrecisionMono
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isWhatsApp) {
                                    "Phone is unlocked so you can check your WhatsApp notification. Focus timer stays active."
                                } else {
                                    "Phone is unlocked so you can check other apps while on your call. Focus timer stays active."
                                },
                                color = MonoPureWhite,
                                fontSize = 11.sp,
                                fontFamily = EditorialSans,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }

                Button(
                    onClick = onReEnableLockdown,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentTeal,
                        contentColor = MonoPureBlack
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("reenter_lockdown_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.PhonelinkLock,
                        contentDescription = "Re-enable Phone Lockdown",
                        tint = MonoPureBlack,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "RE-ENABLE PHONE LOCKDOWN",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono
                    )
                }
            } else if (focusSession.isLockdownMode) {
                Button(
                    onClick = onEnterLockdown,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentTeal,
                        contentColor = MonoPureBlack
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("reenter_lockdown_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.PhonelinkLock,
                        contentDescription = "Enter Phone Lockdown",
                        tint = MonoPureBlack,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ENTER PHONE LOCKDOWN",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono
                    )
                }
            }
        }
    }
}

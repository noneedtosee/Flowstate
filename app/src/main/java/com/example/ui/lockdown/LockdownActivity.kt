package com.example.ui.lockdown

import android.app.ActivityManager
import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.compat.OreoCompat
import com.example.data.OpalRepository
import com.example.model.FocusProgressState
import com.example.model.FocusSession
import com.example.ui.components.OpalTimerDial
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberSoft
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.ApexFocusTheme
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoBorderHairline
import com.example.ui.theme.MonoBorderStrong
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurface
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.MonoVoid
import com.example.ui.theme.PrecisionMono
import kotlinx.coroutines.delay

class LockdownActivity : ComponentActivity() {

    private lateinit var repository: OpalRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockScreenBehavior()

        repository = OpalRepository.getInstance(applicationContext)

        setContent {
            ApexFocusTheme {
                val session by repository.focusSession.collectAsState()
                val focusProgress by repository.focusProgress.collectAsState()

                // Timer updates arrive from OpalRepository's screen-aware 1Hz ticker (no duplicate polling loop).

                LaunchedEffect(session.isRunning, session.isLockdownMode, session.isLockdownCompleted) {
                    when {
                        session.isRunning && session.isLockdownMode -> {
                            hideSystemBars()
                            enterLockTaskSafely()
                        }
                        session.isLockdownCompleted -> {
                            exitLockTaskSafely()
                            showSystemBars()
                        }
                        else -> {
                            exitLockTaskSafely()
                            finish()
                        }
                    }
                }

                // Prevent back navigation while device lockdown is active
                BackHandler(enabled = session.isRunning && session.isLockdownMode) { }

                if (session.isLockdownCompleted) {
                    LockdownCompletedScreen(
                        session = session,
                        focusProgress = focusProgress,
                        onUnlockDevice = {
                            exitLockTaskSafely()
                            requestDismissKeyguardIfNeeded()
                            repository.acknowledgeLockdownCompletion()
                            finish()
                        }
                    )
                } else {
                    LockdownActiveScreen(
                        session = session,
                        focusProgress = focusProgress,
                        onEmergencyExit = {
                            exitLockTaskSafely()
                            repository.stopFocusSession()
                            finish()
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        repository.refreshPowerStates()
        val session = repository.focusSession.value
        if ((!session.isRunning || !session.isLockdownMode) && !session.isLockdownCompleted) {
            exitLockTaskSafely()
            finish()
            return
        }
        if (session.isRunning && session.isLockdownMode && !session.isLockdownCompleted) {
            hideSystemBars()
            enterLockTaskSafely()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            val session = repository.focusSession.value
            if (session.isRunning && session.isLockdownMode && !session.isLockdownCompleted) {
                hideSystemBars()
            }
        }
    }

    private fun configureLockScreenBehavior() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
    }

    private fun hideSystemBars() {
        try {
            WindowCompat.setDecorFitsSystemWindows(window, false)
            val controller = WindowInsetsControllerCompat(window, window.decorView)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } catch (e: Exception) {
            Log.w("LockdownActivity", "Unable to hide system bars", e)
        }
    }

    private fun showSystemBars() {
        try {
            val controller = WindowInsetsControllerCompat(window, window.decorView)
            controller.show(WindowInsetsCompat.Type.systemBars())
        } catch (e: Exception) {
            Log.w("LockdownActivity", "Unable to show system bars", e)
        }
    }

    private fun enterLockTaskSafely() {
        try {
            val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            if (am == null || am.lockTaskModeState == ActivityManager.LOCK_TASK_MODE_NONE) {
                startLockTask()
            }
        } catch (e: Exception) {
            Log.w("LockdownActivity", "startLockTask unavailable or declined", e)
        }
    }

    private fun exitLockTaskSafely() {
        try {
            val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            if (am == null || am.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE) {
                stopLockTask()
            }
        } catch (e: Exception) {
            Log.w("LockdownActivity", "stopLockTask skipped", e)
        }
    }

    private fun requestDismissKeyguardIfNeeded() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                if (km?.isKeyguardLocked == true) {
                    km.requestDismissKeyguard(this, null)
                }
            }
        } catch (e: Exception) {
            Log.w("LockdownActivity", "requestDismissKeyguard skipped", e)
        }
    }
}

@Composable
private fun LockdownActiveScreen(
    session: FocusSession,
    focusProgress: FocusProgressState,
    onEmergencyExit: () -> Unit
) {
    var isHoldingExit by remember { mutableStateOf(false) }
    var holdProgress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isHoldingExit) {
        if (isHoldingExit) {
            val start = System.currentTimeMillis()
            val holdDurationMs = 3000L
            while (isHoldingExit) {
                val elapsed = System.currentTimeMillis() - start
                val fraction = (elapsed.toFloat() / holdDurationMs.toFloat()).coerceIn(0f, 1f)
                holdProgress = fraction
                if (fraction >= 1f) {
                    onEmergencyExit()
                    break
                }
                delay(30L)
            }
        } else {
            holdProgress = 0f
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MonoPureBlack,
                        MonoVoid,
                        MonoPureBlack
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp)
            .testTag("lockdown_active_screen")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Lock Status Pill
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    color = AccentTealSoft,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, AccentTeal.copy(alpha = 0.65f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(AccentTeal)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Phone Locked",
                            tint = AccentTeal,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "DEVICE LOCKDOWN ACTIVE // REMAINING TIME",
                            color = AccentTeal,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono,
                            letterSpacing = 0.9.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = session.sessionName,
                    color = MonoPureWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = EditorialSans,
                    textAlign = TextAlign.Center
                )
            }

            // Center Dial & Telemetry
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                OpalTimerDial(
                    session = session,
                    size = 240
                )

                Surface(
                    color = MonoSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(0.8.dp, MonoBorderHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
                    ) {
                        Text(
                            text = "${session.formattedRemaining} UNTIL DEVICE UNLOCKS",
                            color = AccentTeal,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.testTag("lockdown_remaining_label")
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Unlocks automatically when focus session completes. Turning your screen off and on displays this live countdown.",
                            color = MonoSilver,
                            fontSize = 12.sp,
                            fontFamily = EditorialSans,
                            textAlign = TextAlign.Center,
                            lineHeight = 17.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            LockdownMetaPill(
                                label = "INTENSITY",
                                value = focusProgress.currentIntensity.displayName.uppercase(),
                                accent = AccentTeal
                            )
                            LockdownMetaPill(
                                label = "MODE",
                                value = session.mode.title.uppercase(),
                                accent = MonoSilver
                            )
                            LockdownMetaPill(
                                label = "CURFEW",
                                value = if (session.isDeepFocus) "STRICT" else "BALANCED",
                                accent = MonoPureWhite
                            )
                        }

                        if (session.releaseLockdownOnCall || session.releaseLockdownOnWhatsApp) {
                            val context = LocalContext.current
                            val permStatus = remember(session.isRunning) { OreoCompat.checkAllPermissions(context) }
                            val whatsAppReady = permStatus.hasNotificationListenerPermission || permStatus.isAccessibilityEnabled
                            val badgeLabel = when {
                                session.releaseLockdownOnCall && session.releaseLockdownOnWhatsApp && whatsAppReady ->
                                    "AUTO-UNLOCKS ON CALL & WHATSAPP"
                                session.releaseLockdownOnCall && session.releaseLockdownOnWhatsApp ->
                                    "CALL UNLOCK ON • ENABLE NOTIF ACCESS FOR WHATSAPP"
                                session.releaseLockdownOnCall ->
                                    "AUTO-UNLOCKS ON INCOMING CALL"
                                whatsAppReady ->
                                    "AUTO-UNLOCKS ON WHATSAPP"
                                else ->
                                    "ENABLE NOTIF ACCESS FOR WHATSAPP UNLOCK"
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(AccentAmberSoft)
                                    .border(0.6.dp, AccentAmber.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Call,
                                    contentDescription = badgeLabel,
                                    tint = AccentAmber,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = badgeLabel,
                                    color = AccentAmber,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = PrecisionMono
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Lock Enforcement Section
            if (session.isDeepFocus) {
                Surface(
                    color = MonoSurfaceElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.8.dp, AccentTeal.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lockdown_strict_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = "Strict Lock",
                            tint = AccentTeal,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "STRICT CURFEW ENGAGED — UNLOCKS AT 00:00",
                            color = MonoPureWhite,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
            } else {
                // Deliberate 3-second hold-to-exit for Balanced Lockdown
                val borderColor by animateColorAsState(
                    targetValue = if (isHoldingExit) AccentAmber else MonoBorderHairline,
                    label = "hold_border"
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MonoSurface)
                        .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    isHoldingExit = true
                                    tryAwaitRelease()
                                    isHoldingExit = false
                                }
                            )
                        }
                        .testTag("lockdown_emergency_exit_button"),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(holdProgress)
                            .background(AccentAmber.copy(alpha = 0.3f))
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.LockOpen,
                            contentDescription = "Hold for Emergency Exit",
                            tint = if (isHoldingExit) AccentAmber else MonoSilver,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isHoldingExit) {
                                "HOLDING TO UNLOCK... ${(holdProgress * 100).toInt()}%"
                            } else {
                                "HOLD 3s FOR EMERGENCY UNLOCK"
                            },
                            color = if (isHoldingExit) AccentAmber else MonoSilver,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LockdownCompletedScreen(
    session: FocusSession,
    focusProgress: FocusProgressState,
    onUnlockDevice: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MonoPureBlack,
                        MonoVoid,
                        MonoPureBlack
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 28.dp)
            .testTag("lockdown_completed_screen")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                color = AccentTealSoft,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, AccentTeal)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Session Complete",
                        tint = AccentTeal,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "SESSION COMPLETE // DEVICE UNLOCKED",
                        color = AccentTeal,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono,
                        letterSpacing = 0.9.sp
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(112.dp)
                        .clip(CircleShape)
                        .background(AccentTealSoft)
                        .border(2.dp, AccentTeal, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.LockOpen,
                        contentDescription = "Phone Unlocked",
                        tint = AccentTeal,
                        modifier = Modifier.size(48.dp)
                    )
                }

                Text(
                    text = "Session Complete",
                    color = MonoPureWhite,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = EditorialSans
                )

                Text(
                    text = "PHONE UNLOCKED",
                    color = AccentTeal,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PrecisionMono,
                    letterSpacing = 2.sp
                )

                Surface(
                    color = MonoSurface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, AccentTeal.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Text(
                            text = "+${session.lastEarnedPoints} FOCUS PTS",
                            color = AccentTeal,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${session.durationMinutes} min ${session.mode.title} • ${focusProgress.currentIntensity.displayName} (${focusProgress.currentIntensity.code})",
                            color = MonoSilver,
                            fontSize = 12.sp,
                            fontFamily = EditorialSans,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Lifetime Total: ${focusProgress.careerPoints} PTS",
                            color = MonoPureWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono
                        )
                    }
                }
            }

            Button(
                onClick = onUnlockDevice,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentTeal,
                    contentColor = MonoPureBlack
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("lockdown_unlock_button")
            ) {
                Icon(
                    imageVector = Icons.Default.LockOpen,
                    contentDescription = "Unlock Device",
                    tint = MonoPureBlack,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "UNLOCK DEVICE & RETURN HOME",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = PrecisionMono
                )
            }
        }
    }
}

@Composable
private fun LockdownMetaPill(
    label: String,
    value: String,
    accent: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            color = MonoMuted,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = PrecisionMono
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            color = accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            fontFamily = PrecisionMono
        )
    }
}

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
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.compat.OreoCompat
import com.example.data.OpalRepository
import com.example.model.AmbientSoundscapeState
import com.example.model.FocusProgressState
import com.example.model.FocusSession
import com.example.ui.components.OpalAuroraBackdrop
import com.example.ui.components.OpalFocusGemVisual
import com.example.ui.components.OpalGlassSurface
import com.example.ui.components.OpalPrimaryPillButton
import com.example.ui.components.formatEndTimeClock
import com.example.ui.components.opalSpringClickable
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberSoft
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.ApexFocusTheme
import com.example.ui.theme.BrandDisplay
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoBorderHairline
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.OpalActiveBorderBrush
import com.example.ui.theme.OpalGlassCardElevated
import com.example.ui.theme.OpalMint
import com.example.ui.theme.OpalPrismLinearBrush
import com.example.ui.theme.OpalSpecularBorderBrush
import com.example.ui.theme.OpalViolet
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
                val soundscapeState by repository.soundscapeState.collectAsState()
                val isPowerSaveMode by repository.isPowerSaveMode.collectAsState()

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
                        isPowerSaveMode = isPowerSaveMode,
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
                        soundscapeState = soundscapeState,
                        isPowerSaveMode = isPowerSaveMode,
                        onToggleSoundscape = { repository.toggleSoundscapePlayback() },
                        onCycleSoundscapeTrack = { repository.cycleSoundscapeTrack() },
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
    soundscapeState: AmbientSoundscapeState,
    isPowerSaveMode: Boolean,
    onToggleSoundscape: () -> Unit,
    onCycleSoundscapeTrack: () -> Unit,
    onEmergencyExit: () -> Unit
) {
    val gemEvolution = remember(focusProgress.careerPoints) { focusProgress.gemEvolution() }
    var isHoldingExit by remember { mutableStateOf(false) }
    var holdProgress by remember { mutableFloatStateOf(0f) }
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current

    val unlockTargetMillis = remember(session.stintEndTimeMillis, session.remainingSeconds) {
        if (session.stintEndTimeMillis > 0L) {
            session.stintEndTimeMillis
        } else {
            System.currentTimeMillis() + session.remainingSeconds.coerceAtLeast(0) * 1000L
        }
    }
    val unlockClockText = remember(unlockTargetMillis / 60_000L, session.remainingSeconds) {
        formatEndTimeClock(unlockTargetMillis, context)
    }

    LaunchedEffect(isHoldingExit) {
        if (isHoldingExit) {
            val start = System.currentTimeMillis()
            val holdDurationMs = 3000L
            while (isHoldingExit) {
                val elapsed = System.currentTimeMillis() - start
                val fraction = (elapsed.toFloat() / holdDurationMs.toFloat()).coerceIn(0f, 1f)
                holdProgress = fraction
                if (fraction >= 1f) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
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
            .testTag("lockdown_active_screen")
    ) {
        OpalAuroraBackdrop(
            isSessionActive = true,
            isPowerSaveMode = isPowerSaveMode
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Minimal Sanctuary Beacon Pill
            OpalGlassSurface(
                elevated = true,
                highlighted = true,
                shape = RoundedCornerShape(24.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(AccentTeal)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Lockdown Active",
                        tint = AccentTeal,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Lockdown Active • ${session.mode.title}",
                        color = MonoPureWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = EditorialSans
                    )
                }
            }

            // Centered Floating 3D Gem + Tabular Countdown + Exact Unlock Clock
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(176.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val ringStroke = 3.2.dp.toPx()
                        val sweep = (1f - session.progress).coerceIn(0f, 1f) * 360f
                        drawCircle(
                            color = MonoBorderHairline.copy(alpha = 0.65f),
                            style = Stroke(width = ringStroke)
                        )
                        if (sweep > 0.5f) {
                            drawArc(
                                brush = Brush.sweepGradient(
                                    0.0f to AccentTeal,
                                    0.5f to OpalViolet,
                                    1.0f to AccentTeal
                                ),
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                style = Stroke(width = ringStroke, cap = StrokeCap.Round)
                            )
                        }
                    }

                    OpalFocusGemVisual(
                        isSessionActive = true,
                        isPowerSaveMode = isPowerSaveMode,
                        size = 122.dp,
                        showPedestal = true,
                        tier = gemEvolution.tier,
                        growthLevel = gemEvolution.growthLevel
                    )
                }

                Text(
                    text = session.formattedRemaining,
                    color = MonoPureWhite,
                    fontSize = 56.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = PrecisionMono,
                    letterSpacing = 2.sp,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    modifier = Modifier.testTag("lockdown_remaining_label")
                )

                Surface(
                    color = OpalGlassCardElevated,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(0.65.dp, OpalSpecularBorderBrush),
                    modifier = Modifier.testTag("lockdown_unlock_time_pill")
                ) {
                    Text(
                        text = "Unlocks at $unlockClockText",
                        color = AccentTeal,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PrecisionMono,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                    )
                }

                // Slim session completion hairline
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.58f)
                        .height(3.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(MonoSurfaceElevated)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(session.progress.coerceIn(0.03f, 1f))
                            .background(OpalPrismLinearBrush)
                    )
                }

                if (session.releaseLockdownOnCall || session.releaseLockdownOnWhatsApp) {
                    val permStatus = remember(session.isRunning) { OreoCompat.checkAllPermissions(context) }
                    val whatsAppReady = permStatus.hasNotificationListenerPermission || permStatus.isAccessibilityEnabled
                    val badgeLabel = when {
                        session.releaseLockdownOnCall && session.releaseLockdownOnWhatsApp && whatsAppReady ->
                            "CALL & WHATSAPP UNLOCK ARMED"
                        session.releaseLockdownOnCall ->
                            "CALL AUTO-UNLOCK ARMED"
                        whatsAppReady ->
                            "WHATSAPP UNLOCK ARMED"
                        else ->
                            "ENABLE NOTIF ACCESS FOR WHATSAPP"
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(AccentAmberSoft)
                            .border(0.65.dp, AccentAmber.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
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

            // Bottom Sanctuary Dock: Shared Soundscape Play/Pause Pill + 3s Hold-to-Exit / Strict Seal
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                OpalGlassSurface(
                    elevated = true,
                    highlighted = soundscapeState.isPlaying,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .opalSpringClickable(shape = RoundedCornerShape(12.dp)) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleSoundscape()
                                }
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                                .testTag("lockdown_soundscape_toggle")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (soundscapeState.isPlaying) AccentTealSoft else MonoSurfaceElevated)
                                    .border(
                                        width = 0.65.dp,
                                        brush = if (soundscapeState.isPlaying) OpalActiveBorderBrush else OpalSpecularBorderBrush,
                                        shape = CircleShape
                                    )
                            ) {
                                Icon(
                                    imageVector = if (soundscapeState.isPlaying) {
                                        Icons.Default.Pause
                                    } else {
                                        Icons.Default.PlayArrow
                                    },
                                    contentDescription = if (soundscapeState.isPlaying) {
                                        "Pause Soundscape"
                                    } else {
                                        "Play Soundscape"
                                    },
                                    tint = if (soundscapeState.isPlaying) AccentTeal else MonoPureWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column {
                                Text(
                                    text = soundscapeState.selectedTrack.title,
                                    color = MonoPureWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = EditorialSans
                                )
                                Text(
                                    text = if (soundscapeState.isPlaying) "Soundscape Playing" else "Tap to play ambient sound",
                                    color = if (soundscapeState.isPlaying) AccentTeal else MonoSilver,
                                    fontSize = 11.sp,
                                    fontFamily = EditorialSans
                                )
                            }
                        }

                        Surface(
                            color = if (soundscapeState.isPlaying) AccentTealSoft else MonoSurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                0.65.dp,
                                if (soundscapeState.isPlaying) OpalActiveBorderBrush else OpalSpecularBorderBrush
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .opalSpringClickable(shape = RoundedCornerShape(12.dp)) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCycleSoundscapeTrack()
                                }
                                .testTag("lockdown_soundscape_next")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GraphicEq,
                                    contentDescription = "Cycle Soundscape Track",
                                    tint = if (soundscapeState.isPlaying) AccentTeal else MonoSilver,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = soundscapeState.selectedTrack.badge,
                                    color = if (soundscapeState.isPlaying) AccentTeal else MonoSilver,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = PrecisionMono
                                )
                            }
                        }
                    }
                }

                if (session.isDeepFocus) {
                    OpalGlassSurface(
                        elevated = true,
                        highlighted = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lockdown_strict_banner")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = "Strict Lock",
                                tint = AccentTeal,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "STRICT CURFEW • UNLOCKS AT $unlockClockText",
                                color = MonoPureWhite,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = PrecisionMono,
                                letterSpacing = 0.8.sp,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                } else {
                    val borderColor by animateColorAsState(
                        targetValue = if (isHoldingExit) AccentAmber else MonoBorderHairline,
                        label = "hold_border"
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(OpalGlassCardElevated)
                            .border(if (isHoldingExit) 0.95.dp else 0.65.dp, borderColor, RoundedCornerShape(18.dp))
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
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            AccentAmber.copy(alpha = 0.25f),
                                            AccentAmber.copy(alpha = 0.45f)
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.LockOpen,
                                contentDescription = "Hold 3s to Exit Lockdown",
                                tint = if (isHoldingExit) AccentAmber else MonoSilver,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isHoldingExit) {
                                    "HOLDING TO UNLOCK... ${(holdProgress * 100).toInt()}%"
                                } else {
                                    "HOLD 3s TO EXIT LOCKDOWN"
                                },
                                color = if (isHoldingExit) AccentAmber else MonoSilver,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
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

@Composable
private fun LockdownCompletedScreen(
    session: FocusSession,
    focusProgress: FocusProgressState,
    isPowerSaveMode: Boolean,
    onUnlockDevice: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("lockdown_completed_screen")
    ) {
        OpalAuroraBackdrop(
            isSessionActive = true,
            isPowerSaveMode = isPowerSaveMode
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            OpalGlassSurface(
                elevated = true,
                highlighted = true,
                shape = RoundedCornerShape(22.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Session Complete",
                        tint = OpalMint,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Session Complete • Phone Unlocked",
                        color = MonoPureWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = EditorialSans
                    )
                }
            }

            val completedGem = remember(focusProgress.careerPoints) { focusProgress.gemEvolution() }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OpalFocusGemVisual(
                    isSessionActive = true,
                    isPowerSaveMode = isPowerSaveMode,
                    size = 136.dp,
                    showPedestal = true,
                    tier = completedGem.tier,
                    growthLevel = completedGem.growthLevel
                )

                Text(
                    text = "Session Complete",
                    color = MonoPureWhite,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = BrandDisplay
                )

                Text(
                    text = "PHONE UNLOCKED",
                    color = OpalMint,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PrecisionMono,
                    letterSpacing = 2.sp
                )

                OpalGlassSurface(
                    elevated = true,
                    highlighted = true,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Text(
                            text = "${session.durationMinutes} min focused",
                            color = AccentTeal,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${session.mode.title} • ${focusProgress.currentIntensity.displayName} Depth",
                            color = MonoSilver,
                            fontSize = 13.sp,
                            fontFamily = EditorialSans,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            OpalPrimaryPillButton(
                onClick = onUnlockDevice,
                shape = RoundedCornerShape(18.dp),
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
                    text = "Unlock Device & Return Home",
                    color = MonoPureBlack,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = EditorialSans
                )
            }
        }
    }
}

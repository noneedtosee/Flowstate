package com.example.ui.lockdown

import android.app.ActivityManager
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.audio.ExternalMediaControllerBridge
import com.example.audio.ExternalMediaState
import com.example.compat.OreoCompat
import com.example.data.OpalRepository
import com.example.model.FocusProgressState
import com.example.model.FocusSession
import com.example.service.WhatsAppNotificationListenerService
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
import kotlinx.coroutines.launch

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
                        isPowerSaveMode = isPowerSaveMode,
                        onOpenChatGpt = { launchInstalledChatGptSafely() },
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

    private fun launchInstalledChatGptSafely(): Boolean {
        val launchIntent = try {
            packageManager.getLaunchIntentForPackage(OpalRepository.CHATGPT_PACKAGE)
        } catch (_: Exception) {
            null
        } ?: return false

        return try {
            repository.grantLockdownStudyAccess(OpalRepository.CHATGPT_PACKAGE)
            exitLockTaskSafely()
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(launchIntent)
            true
        } catch (e: Exception) {
            Log.w("LockdownActivity", "Unable to launch ChatGPT app", e)
            repository.clearLockdownStudyAccess()
            enterLockTaskSafely()
            false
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
            repository.clearLockdownStudyAccess()
            WhatsAppNotificationListenerService.requestRebindCompat(applicationContext)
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
    isPowerSaveMode: Boolean,
    onOpenChatGpt: () -> Boolean,
    onEmergencyExit: () -> Unit
) {
    val activeGem = remember(focusProgress) { focusProgress.activeFocusGem() }
    var isHoldingExit by remember { mutableStateOf(false) }
    var holdProgress by remember { mutableFloatStateOf(0f) }
    var chatGptNotInstalledBanner by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val mediaFlow = remember(context) { ExternalMediaControllerBridge.observeMediaState(context) }
    val observedMediaState by mediaFlow.collectAsState(
        initial = ExternalMediaControllerBridge.readCurrentMediaState(context)
    )
    var actionOverrideState by remember { mutableStateOf<ExternalMediaState?>(null) }
    LaunchedEffect(observedMediaState) {
        actionOverrideState = null
    }
    val externalMediaState = actionOverrideState ?: observedMediaState

    var asyncAlbumArt by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(externalMediaState.albumArtUri, externalMediaState.albumArt) {
        asyncAlbumArt = if (externalMediaState.albumArt == null && externalMediaState.albumArtUri.isNotBlank()) {
            ExternalMediaControllerBridge.loadArtworkBitmapFromUri(context, externalMediaState.albumArtUri)
        } else {
            null
        }
    }
    val displayAlbumArt = externalMediaState.albumArt ?: asyncAlbumArt

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                WhatsAppNotificationListenerService.requestRebindCompat(context)
                actionOverrideState = ExternalMediaControllerBridge.readCurrentMediaState(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(chatGptNotInstalledBanner) {
        if (chatGptNotInstalledBanner) {
            delay(3500L)
            chatGptNotInstalledBanner = false
        }
    }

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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("lockdown_active_screen")
    ) {
        val isCompactHeight = maxHeight < 680.dp
        val dialBoxSize = if (isCompactHeight) 118.dp else 138.dp
        val gemVisualSize = if (isCompactHeight) 86.dp else 102.dp
        val timerFontSize = if (isCompactHeight) 42.sp else 48.sp

        OpalAuroraBackdrop(
            isSessionActive = true,
            isPowerSaveMode = isPowerSaveMode
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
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
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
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
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = EditorialSans
                    )
                }
            }

            // Centered Floating 3D Gem + Tabular Countdown + Exact Unlock Clock
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(dialBoxSize)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val ringStroke = 3.0.dp.toPx()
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
                        size = gemVisualSize,
                        showPedestal = false,
                        tier = activeGem.tier,
                        growthLevel = activeGem.growthLevel
                    )
                }

                Text(
                    text = session.formattedRemaining,
                    color = MonoPureWhite,
                    fontSize = timerFontSize,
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

            // Bottom Sanctuary Dock: My Music (Album Art + 5-Button Transport) + Open ChatGPT + Hold-to-Exit / Strict Seal
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                fun triggerMediaRefresh() {
                    scope.launch {
                        delay(180L)
                        actionOverrideState = ExternalMediaControllerBridge.readCurrentMediaState(context)
                    }
                }

                // Dedicated My Music Control Card: 52dp Album Cover + Track Metadata + 5-Button Transport
                OpalGlassSurface(
                    elevated = true,
                    highlighted = externalMediaState.isPlaying,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lockdown_music_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 52dp Rounded-Square Album Cover (with fallback vinyl/music icon)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (externalMediaState.isPlaying) {
                                            OpalViolet.copy(alpha = 0.22f)
                                        } else {
                                            MonoSurfaceElevated
                                        }
                                    )
                                    .border(
                                        width = 0.75.dp,
                                        brush = if (externalMediaState.isPlaying) {
                                            OpalPrismLinearBrush
                                        } else {
                                            OpalSpecularBorderBrush
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .testTag("lockdown_music_album_art")
                            ) {
                                if (displayAlbumArt != null) {
                                    Image(
                                        bitmap = displayAlbumArt,
                                        contentDescription = "Album Cover",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = "Album Cover Placeholder",
                                        tint = if (externalMediaState.isPlaying) OpalViolet else MonoSilver,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = externalMediaState.displayTitle,
                                        color = MonoPureWhite,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = EditorialSans,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (!externalMediaState.hasNotificationAccess) {
                                        Surface(
                                            color = MonoSurfaceElevated,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(0.55.dp, OpalSpecularBorderBrush),
                                            modifier = Modifier
                                                .opalSpringClickable(shape = RoundedCornerShape(8.dp)) {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    try {
                                                        context.startActivity(
                                                            OreoCompat.getNotificationListenerSettingsIntent()
                                                        )
                                                    } catch (_: Exception) {
                                                    }
                                                }
                                                .testTag("lockdown_music_access_pill")
                                        ) {
                                            Text(
                                                text = "TRACK INFO",
                                                color = AccentTeal,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = PrecisionMono,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = externalMediaState.displaySubtitle,
                                    color = if (externalMediaState.isPlaying) AccentTeal else MonoSilver,
                                    fontSize = 11.sp,
                                    fontFamily = EditorialSans,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // 5-Button Transport Bar: Previous | -10s Rewind | Play/Pause | +10s Forward | Next
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .opalSpringClickable(shape = CircleShape) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        actionOverrideState = ExternalMediaControllerBridge.skipToPrevious(context)
                                        triggerMediaRefresh()
                                    }
                                    .testTag("lockdown_music_prev")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipPrevious,
                                    contentDescription = "Previous Track",
                                    tint = MonoPureWhite,
                                    modifier = Modifier.size(21.dp)
                                )
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .opalSpringClickable(shape = CircleShape) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        actionOverrideState = ExternalMediaControllerBridge.rewind10Seconds(context)
                                        triggerMediaRefresh()
                                    }
                                    .testTag("lockdown_music_rewind_10")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Replay10,
                                    contentDescription = "Rewind 10 Seconds",
                                    tint = MonoPureWhite,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .background(
                                        if (externalMediaState.isPlaying) {
                                            AccentTealSoft
                                        } else {
                                            MonoSurfaceElevated
                                        }
                                    )
                                    .border(
                                        width = 0.75.dp,
                                        brush = if (externalMediaState.isPlaying) {
                                            OpalActiveBorderBrush
                                        } else {
                                            OpalSpecularBorderBrush
                                        },
                                        shape = CircleShape
                                    )
                                    .opalSpringClickable(shape = CircleShape) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        actionOverrideState = ExternalMediaControllerBridge.togglePlayPause(context)
                                        triggerMediaRefresh()
                                    }
                                    .testTag("lockdown_music_play_pause")
                            ) {
                                Icon(
                                    imageVector = if (externalMediaState.isPlaying) {
                                        Icons.Default.Pause
                                    } else {
                                        Icons.Default.PlayArrow
                                    },
                                    contentDescription = if (externalMediaState.isPlaying) {
                                        "Pause Music"
                                    } else {
                                        "Play Music"
                                    },
                                    tint = if (externalMediaState.isPlaying) AccentTeal else MonoPureWhite,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .opalSpringClickable(shape = CircleShape) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        actionOverrideState = ExternalMediaControllerBridge.forward10Seconds(context)
                                        triggerMediaRefresh()
                                    }
                                    .testTag("lockdown_music_forward_10")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Forward10,
                                    contentDescription = "Forward 10 Seconds",
                                    tint = MonoPureWhite,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .opalSpringClickable(shape = CircleShape) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        actionOverrideState = ExternalMediaControllerBridge.skipToNext(context)
                                        triggerMediaRefresh()
                                    }
                                    .testTag("lockdown_music_next")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = "Next Track",
                                    tint = MonoPureWhite,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }

                // Dedicated ChatGPT Study Launcher (Installed App Only)
                OpalGlassSurface(
                    elevated = true,
                    highlighted = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .opalSpringClickable(shape = RoundedCornerShape(16.dp)) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val launched = onOpenChatGpt()
                            if (!launched) {
                                chatGptNotInstalledBanner = true
                            }
                        }
                        .testTag("lockdown_open_chatgpt_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(AccentTealSoft)
                                    .border(0.65.dp, OpalActiveBorderBrush, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "Open ChatGPT",
                                    tint = OpalMint,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Open ChatGPT",
                                    color = MonoPureWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = EditorialSans
                                )
                                Text(
                                    text = "Study reference • Other apps stay locked",
                                    color = MonoSilver,
                                    fontSize = 10.sp,
                                    fontFamily = EditorialSans,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            color = MonoSurfaceElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.55.dp, OpalActiveBorderBrush)
                        ) {
                            Text(
                                text = "STUDY PASS",
                                color = OpalMint,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = PrecisionMono,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = chatGptNotInstalledBanner) {
                    Text(
                        text = "ChatGPT app is not installed on this device.",
                        color = AccentAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = EditorialSans,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lockdown_chatgpt_missing_banner")
                    )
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

            val completedGem = remember(focusProgress) { focusProgress.activeFocusGem() }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OpalFocusGemVisual(
                    isSessionActive = true,
                    isPowerSaveMode = isPowerSaveMode,
                    size = 136.dp,
                    showPedestal = false,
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

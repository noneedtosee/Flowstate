package com.example.ui.blocker

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.data.OpalRepository
import com.example.model.DEFAULT_DAILY_BREAK_PASSES
import com.example.model.DEFAULT_DAILY_EMERGENCY_OVERRIDES
import com.example.model.DEFAULT_DAILY_SCROLL_PASSES
import com.example.ui.components.FullScreenAppBlockerContent
import com.example.ui.components.MathOptOutConfirmDialog
import com.example.ui.components.YouTubeShortsScrollGateScreen
import com.example.ui.theme.ApexFocusTheme

class AppBlockerActivity : ComponentActivity() {

    private lateinit var repository: OpalRepository
    private var currentMode by mutableStateOf(MODE_APP_BLOCK)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        repository = OpalRepository.getInstance(applicationContext)
        currentMode = intent?.getStringExtra(EXTRA_MODE) ?: MODE_APP_BLOCK
        if (currentMode != MODE_YOUTUBE_SHORTS) {
            repository.syncBlockerActivityTarget(intent?.getStringExtra(EXTRA_BLOCKED_PACKAGE))
        }

        setContent {
            ApexFocusTheme {
                val blockedApp by repository.simulatedForegroundApp.collectAsState()
                val decision by repository.activeBlockDecision.collectAsState()
                val focusProgress by repository.focusProgress.collectAsState()
                val isTimeLimitReblock by repository.isTimeLimitReblock.collectAsState()
                val isPowerSaveMode by repository.isPowerSaveMode.collectAsState()
                val isNonStudentMode by repository.isNonStudentMode.collectAsState()
                val shortsState by repository.youtubeShortsState.collectAsState()
                var showMathOptOutDialog by remember { mutableStateOf(false) }

                if (currentMode == MODE_YOUTUBE_SHORTS) {
                    BackHandler(enabled = true) {
                        exitShortsToYouTube()
                    }
                    YouTubeShortsScrollGateScreen(
                        scrollPassesRemaining = shortsState.scrollPassesRemaining,
                        totalDailyScrollPasses = DEFAULT_DAILY_SCROLL_PASSES,
                        onBackToYouTube = { exitShortsToYouTube() },
                        onUnlockScrollPass = { mins, reason ->
                            val unlocked = repository.grantScrollPass(
                                minutes = mins,
                                reason = reason
                            )
                            if (unlocked) {
                                finish()
                            }
                        }
                    )
                } else {
                    LaunchedEffect(decision?.shouldBlock) {
                        if (decision?.shouldBlock != true) {
                            finish()
                        }
                    }

                    BackHandler(enabled = true) {
                        exitToHomeScreen()
                    }

                    if (decision?.shouldBlock == true) {
                        val pkg = blockedApp?.packageName.orEmpty()
                        val requiredSeconds = repository.getRequiredBreathingSeconds(pkg)
                        val cooldownMillis = repository.getCooldownRemainingMillis(pkg)
                        FullScreenAppBlockerContent(
                            blockedApp = blockedApp,
                            reason = decision?.reason ?: "App is blocked by your Flowstate shield",
                            isStrictLock = decision?.isStrictLock ?: false,
                            snoozePassesRemaining = focusProgress.emergencySnoozePasses,
                            isTimeLimitExpired = isTimeLimitReblock,
                            requiredBreathingSeconds = requiredSeconds,
                            cooldownRemainingMillis = cooldownMillis,
                            totalDailyPasses = DEFAULT_DAILY_BREAK_PASSES,
                            isPowerSaveMode = isPowerSaveMode,
                            emergencyOverridesRemainingToday = focusProgress.remainingEmergencyOverridesToday,
                            maxDailyEmergencyOverrides = DEFAULT_DAILY_EMERGENCY_OVERRIDES,
                            isNonStudentMode = isNonStudentMode,
                            onOpenMathOptOut = { showMathOptOutDialog = true },
                            onStayFocused = {
                                repository.recordTemptationResisted(appName = blockedApp?.appName)
                                exitToHomeScreen()
                            },
                            onUnlockForMinutes = { mins, unlockReason ->
                                repository.grantTemporaryBreak(
                                    packageName = pkg,
                                    minutes = mins,
                                    reason = unlockReason,
                                    fromInAppSimulation = false
                                )
                                finish()
                            },
                            onEmergencyOverride = { emergencyReason ->
                                val unlocked = repository.disableShieldViaEmergencyOverride(
                                    packageName = pkg,
                                    reason = emergencyReason
                                )
                                if (unlocked) {
                                    finish()
                                }
                                unlocked
                            }
                        )
                    }

                    if (showMathOptOutDialog) {
                        MathOptOutConfirmDialog(
                            onConfirmDisableMath = {
                                repository.setNonStudentMode(true)
                                showMathOptOutDialog = false
                            },
                            onDismiss = { showMathOptOutDialog = false }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        currentMode = intent.getStringExtra(EXTRA_MODE) ?: MODE_APP_BLOCK
        if (::repository.isInitialized) {
            repository.refreshPowerStates()
            if (currentMode != MODE_YOUTUBE_SHORTS) {
                repository.syncBlockerActivityTarget(intent.getStringExtra(EXTRA_BLOCKED_PACKAGE))
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::repository.isInitialized) {
            repository.refreshPowerStates()
            if (currentMode != MODE_YOUTUBE_SHORTS) {
                repository.syncBlockerActivityTarget(intent?.getStringExtra(EXTRA_BLOCKED_PACKAGE))
            }
        }
    }

    private fun exitShortsToYouTube() {
        repository.recordShortsResisted()
        repository.requestYouTubeShortsExitBack()
        finish()
    }

    private fun exitToHomeScreen() {
        repository.dismissSimulation()
        repository.onForegroundAppChanged(null)
        try {
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(homeIntent)
        } catch (_: Exception) {
        }
        finish()
    }

    companion object {
        const val EXTRA_BLOCKED_PACKAGE = "extra_blocked_package"
        const val EXTRA_MODE = "extra_mode"
        const val MODE_APP_BLOCK = "mode_app_block"
        const val MODE_YOUTUBE_SHORTS = "mode_youtube_shorts"
    }
}

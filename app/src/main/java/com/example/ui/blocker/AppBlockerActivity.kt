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
import com.example.data.OpalRepository
import com.example.ui.components.FullScreenAppBlockerContent
import com.example.ui.theme.ApexFocusTheme

class AppBlockerActivity : ComponentActivity() {

    private lateinit var repository: OpalRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        repository = OpalRepository.getInstance(applicationContext)

        setContent {
            ApexFocusTheme {
                val blockedApp by repository.simulatedForegroundApp.collectAsState()
                val decision by repository.activeBlockDecision.collectAsState()
                val focusProgress by repository.focusProgress.collectAsState()
                val isTimeLimitReblock by repository.isTimeLimitReblock.collectAsState()

                LaunchedEffect(decision?.shouldBlock) {
                    if (decision?.shouldBlock != true) {
                        finish()
                    }
                }

                BackHandler(enabled = true) {
                    exitToHomeScreen()
                }

                if (decision?.shouldBlock == true) {
                    FullScreenAppBlockerContent(
                        blockedApp = blockedApp,
                        reason = decision?.reason ?: "App is blocked by your Flowstate shield",
                        isStrictLock = decision?.isStrictLock ?: false,
                        snoozePassesRemaining = focusProgress.emergencySnoozePasses,
                        isTimeLimitExpired = isTimeLimitReblock,
                        onStayFocused = {
                            repository.awardFocusPoints(15, "Stayed Focused Through App Shield", "GOAL")
                            exitToHomeScreen()
                        },
                        onUnlockForMinutes = { mins, unlockReason ->
                            val pkg = blockedApp?.packageName ?: ""
                            repository.grantTemporaryBreak(
                                packageName = pkg,
                                minutes = mins,
                                reason = unlockReason,
                                fromInAppSimulation = false
                            )
                            finish()
                        }
                    )
                }
            }
        }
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
}

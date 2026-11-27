package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.compat.SystemPermissionsStatus
import com.example.model.AppItem
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoBorderStrong
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurfaceHighlight
import com.example.ui.theme.PrecisionMono

@Composable
fun GuidedOnboardingDialog(
    permissionsStatus: SystemPermissionsStatus,
    initialWeeklyBudgetMinutes: Int,
    onRefreshPermissions: () -> Unit,
    onCompleteOnboarding: (weeklyBudgetMinutes: Int) -> Unit,
    onSkipOnboarding: () -> Unit,
    apps: List<AppItem> = emptyList(),
    onToggleAppBlocked: (String) -> Unit = {}
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var stepIndex by remember { mutableIntStateOf(0) }
    var selectedWeeklyMinutes by remember { mutableIntStateOf(initialWeeklyBudgetMinutes) }
    var authStatusMessage by remember { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onRefreshPermissions()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    BackHandler {
        if (stepIndex > 0) {
            stepIndex -= 1
        } else {
            onSkipOnboarding()
        }
    }

    val totalSteps = 4
    val stepTitles = listOf("WELCOME", "PERMISSIONS", "APP SHIELD", "GOAL & BACKUP")

    Dialog(
        onDismissRequest = onSkipOnboarding,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            color = MonoPureBlack,
            modifier = Modifier
                .fillMaxSize()
                .testTag("guided_onboarding_dialog")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                AccentTealSoft.copy(alpha = 0.24f),
                                MonoPureBlack,
                                MonoPureBlack
                            )
                        )
                    )
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top Bar: Step Eyebrow, Dots & Skip
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "STEP ${stepIndex + 1} OF $totalSteps • ${stepTitles[stepIndex]}",
                                    color = AccentTeal,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = PrecisionMono,
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    repeat(totalSteps) { idx ->
                                        Box(
                                            modifier = Modifier
                                                .width(if (idx == stepIndex) 22.dp else 8.dp)
                                                .height(6.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        idx == stepIndex -> AccentTeal
                                                        idx < stepIndex -> MonoPureWhite
                                                        else -> MonoSurfaceHighlight
                                                    }
                                                )
                                        )
                                    }
                                }
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSkipOnboarding() }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("onboarding_skip_button")
                            ) {
                                Text(
                                    text = "Skip",
                                    color = MonoSilver,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = EditorialSans
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { (stepIndex + 1).toFloat() / totalSteps.toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = AccentTeal,
                            trackColor = MonoSurfaceHighlight
                        )
                    }

                    // Center Stage: Each step manages its own scroll safely
                    AnimatedContent(
                        targetState = stepIndex,
                        transitionSpec = {
                            fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                        },
                        label = "onboarding_step_content",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = 14.dp)
                    ) { currentStep ->
                        when (currentStep) {
                            0 -> OnboardingWelcomeStep()
                            1 -> OnboardingPermissionsStep(
                                permissionsStatus = permissionsStatus,
                                onRequestNotifications = { perm ->
                                    notificationPermissionLauncher.launch(perm)
                                }
                            )
                            2 -> OnboardingAppPickerStep(
                                apps = apps,
                                onToggleAppBlocked = onToggleAppBlocked
                            )
                            else -> OnboardingGoalBackupStep(
                                selectedWeeklyMinutes = selectedWeeklyMinutes,
                                onSelectWeeklyMinutes = { selectedWeeklyMinutes = it },
                                blockedCount = apps.count { it.isBlocked },
                                authStatusMessage = authStatusMessage,
                                onAuthStatusMessage = { authStatusMessage = it }
                            )
                        }
                    }

                    // Pinned Bottom Step Navigation Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (stepIndex > 0) {
                            OutlinedButton(
                                onClick = { stepIndex -= 1 },
                                border = BorderStroke(1.dp, MonoBorderStrong),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("onboarding_back_button")
                            ) {
                                Text(
                                    text = "Back",
                                    color = MonoSilver,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = EditorialSans
                                )
                            }
                        }

                        Button(
                            onClick = {
                                if (stepIndex < totalSteps - 1) {
                                    stepIndex += 1
                                } else {
                                    onCompleteOnboarding(selectedWeeklyMinutes)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (stepIndex == totalSteps - 1) AccentTeal else MonoPureWhite,
                                contentColor = MonoPureBlack
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(if (stepIndex > 0) 1.6f else 1f)
                                .height(50.dp)
                                .testTag("onboarding_next_or_finish_button")
                        ) {
                            Text(
                                text = when (stepIndex) {
                                    0 -> "Get Started"
                                    totalSteps - 1 -> "Finish & Start"
                                    else -> "Continue"
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = EditorialSans
                            )
                        }
                    }
                }
            }
        }
    }
}

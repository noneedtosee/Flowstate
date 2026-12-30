package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.compat.SystemPermissionsStatus
import com.example.model.AppItem
import com.example.model.YouTubeShortsState
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoBorderStrong
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.OpalGlassCardElevated
import com.example.ui.theme.PrecisionMono

@Composable
fun GuidedOnboardingDialog(
    permissionsStatus: SystemPermissionsStatus,
    initialWeeklyBudgetMinutes: Int,
    onRefreshPermissions: () -> Unit,
    onCompleteOnboarding: (weeklyBudgetMinutes: Int) -> Unit,
    onSkipOnboarding: () -> Unit,
    apps: List<AppItem> = emptyList(),
    onToggleAppBlocked: (String) -> Unit = {},
    youtubeShortsState: YouTubeShortsState = YouTubeShortsState(),
    onToggleYouTubeShortsShield: (Boolean) -> Unit = {},
    birthDateIso: String = "",
    isBirthDateLocked: Boolean = false,
    onOpenBirthdayPicker: () -> Unit = {},
    isInitialSetup: Boolean = true,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var stepIndex by remember { mutableIntStateOf(0) }
    var selectedWeeklyMinutes by remember { mutableIntStateOf(initialWeeklyBudgetMinutes) }
    var authStatusMessage by remember { mutableStateOf<String?>(null) }

    val runtimePermissionLauncher = rememberLauncherForActivityResult(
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

    val totalSteps = 5
    val stepTitles = listOf("WELCOME", "HOW IT WORKS", "PERMISSIONS", "APP SHIELD", "GOAL & SETUP")

    Surface(
        color = MonoPureBlack,
        modifier = modifier
            .fillMaxSize()
            .testTag("guided_onboarding_dialog")
    ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                OpalAuroraBackdrop(isSessionActive = true)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .widthIn(max = 600.dp)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top Bar: Step Eyebrow, Dots & Skip
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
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
                                        val dotWidth by animateDpAsState(
                                            targetValue = if (idx == stepIndex) 24.dp else 8.dp,
                                            animationSpec = spring(
                                                dampingRatio = 0.78f,
                                                stiffness = Spring.StiffnessMedium
                                            ),
                                            label = "onboarding_dot_width_$idx"
                                        )
                                        Box(
                                            modifier = Modifier
                                                .width(dotWidth)
                                                .height(6.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        idx == stepIndex -> MonoPureWhite
                                                        idx < stepIndex -> AccentTeal
                                                        else -> OpalGlassCardElevated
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
                                    .clip(RoundedCornerShape(12.dp))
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
                            color = MonoPureWhite,
                            trackColor = OpalGlassCardElevated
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
                            1 -> OnboardingHowItWorksStep()
                            2 -> OnboardingPermissionsStep(
                                permissionsStatus = permissionsStatus,
                                onRequestRuntimePermission = { perm ->
                                    runtimePermissionLauncher.launch(perm)
                                }
                            )
                            3 -> OnboardingAppPickerStep(
                                apps = apps,
                                youtubeShortsState = youtubeShortsState,
                                onToggleYouTubeShortsShield = onToggleYouTubeShortsShield,
                                onToggleAppBlocked = onToggleAppBlocked,
                                isInitialSetup = isInitialSetup
                            )
                            else -> OnboardingGoalBackupStep(
                                selectedWeeklyMinutes = selectedWeeklyMinutes,
                                onSelectWeeklyMinutes = { selectedWeeklyMinutes = it },
                                blockedCount = apps.count { it.isBlocked },
                                isYouTubeShortsEnabled = youtubeShortsState.isEnabled,
                                birthDateIso = birthDateIso,
                                isBirthDateLocked = isBirthDateLocked,
                                onOpenBirthdayPicker = onOpenBirthdayPicker,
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
                                border = BorderStroke(0.65.dp, MonoBorderStrong),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = OpalGlassCardElevated,
                                    contentColor = MonoSilver
                                ),
                                shape = RoundedCornerShape(16.dp),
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

                        OpalPrimaryPillButton(
                            onClick = {
                                if (stepIndex < totalSteps - 1) {
                                    stepIndex += 1
                                } else {
                                    onCompleteOnboarding(selectedWeeklyMinutes)
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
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
                                color = MonoPureBlack,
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

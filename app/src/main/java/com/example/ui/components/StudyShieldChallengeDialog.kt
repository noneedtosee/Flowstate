package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.ai.MathSolutionVerifier
import com.example.model.EMERGENCY_OVERRIDE_PRESET_REASONS
import com.example.model.MATH_STUDY_SOLVE_BONUS_POINTS
import com.example.model.MAX_MATH_PHOTOS_PER_SUBMISSION
import com.example.model.MathVerificationUiState
import com.example.model.ShieldStudyChallengeState
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberSoft
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentCoralSoft
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.BrandDisplay
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoBorderHairline
import com.example.ui.theme.MonoDim
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.MonoSurfaceHighlight
import com.example.ui.theme.OpalActiveBorderBrush
import com.example.ui.theme.OpalGlassCardElevated
import com.example.ui.theme.OpalMint
import com.example.ui.theme.OpalSpecularBorderBrush
import com.example.ui.theme.OpalViolet
import com.example.ui.theme.PrecisionMono
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

private const val EMERGENCY_HOLD_DURATION_MS = 3000L
private const val EMERGENCY_HOLD_TICK_MS = 30L

@Composable
fun StudyShieldChallengeDialog(
    challenge: ShieldStudyChallengeState,
    isPowerSaveMode: Boolean,
    onAttachPhotos: (List<String>) -> Unit,
    onRemovePhoto: (String) -> Unit,
    onSwapQuestion: () -> Unit,
    onSubmitSolution: () -> Unit,
    onUseDayPassInstead: () -> Unit,
    onEmergencyOverride: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = {
            if (challenge.verificationState !is MathVerificationUiState.Analyzing) {
                onDismiss()
            }
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = challenge.verificationState !is MathVerificationUiState.Analyzing,
            dismissOnClickOutside = false
        )
    ) {
        StudyShieldChallengeContent(
            challenge = challenge,
            isPowerSaveMode = isPowerSaveMode,
            onAttachPhotos = onAttachPhotos,
            onRemovePhoto = onRemovePhoto,
            onSwapQuestion = onSwapQuestion,
            onSubmitSolution = onSubmitSolution,
            onUseDayPassInstead = onUseDayPassInstead,
            onEmergencyOverride = onEmergencyOverride,
            onDismiss = onDismiss
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudyShieldChallengeContent(
    challenge: ShieldStudyChallengeState,
    isPowerSaveMode: Boolean,
    onAttachPhotos: (List<String>) -> Unit,
    onRemovePhoto: (String) -> Unit,
    onSwapQuestion: () -> Unit,
    onSubmitSolution: () -> Unit,
    onUseDayPassInstead: () -> Unit,
    onEmergencyOverride: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val isAnalyzing = challenge.verificationState is MathVerificationUiState.Analyzing
    val isVerified = challenge.verificationState is MathVerificationUiState.Verified
    val question = challenge.currentQuestion

    BackHandler(enabled = !isAnalyzing) {
        onDismiss()
    }

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var cameraPermissionDenied by remember { mutableStateOf(false) }

    var showEmergencyDrawer by remember(challenge.targetApp.packageName) { mutableStateOf(false) }
    var selectedEmergencyChip by remember(challenge.targetApp.packageName) { mutableStateOf<String?>(null) }
    var emergencyReasonText by remember(challenge.targetApp.packageName) { mutableStateOf("") }
    var emergencyOverrideError by remember(challenge.targetApp.packageName) { mutableStateOf<String?>(null) }
    var isHoldingEmergency by remember { mutableStateOf(false) }
    var emergencyHoldProgress by remember { mutableFloatStateOf(0f) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { saved ->
        val captured = pendingCameraUri
        pendingCameraUri = null
        if (saved && captured != null) {
            cameraPermissionDenied = false
            onAttachPhotos(listOf(captured.toString()))
        }
    }

    fun launchCameraCapture() {
        val outputUri = createMathWorkPhotoUri(context)
        if (outputUri != null) {
            pendingCameraUri = outputUri
            takePictureLauncher.launch(outputUri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraPermissionDenied = false
            launchCameraCapture()
        } else {
            cameraPermissionDenied = true
        }
    }

    val pickGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(MAX_MATH_PHOTOS_PER_SUBMISSION)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onAttachPhotos(uris.map { it.toString() })
        }
    }

    val trimmedEmergencyReason = emergencyReasonText.trim()
    val hasValidEmergencyReason = trimmedEmergencyReason.length >= 4
    val canUseEmergencyOverride = challenge.emergencyOverridesRemainingToday > 0 &&
        hasValidEmergencyReason &&
        !isAnalyzing &&
        !isVerified

    LaunchedEffect(isHoldingEmergency, canUseEmergencyOverride) {
        if (!isHoldingEmergency || !canUseEmergencyOverride) {
            emergencyHoldProgress = 0f
            return@LaunchedEffect
        }
        var elapsed = 0L
        while (isHoldingEmergency && elapsed < EMERGENCY_HOLD_DURATION_MS) {
            delay(EMERGENCY_HOLD_TICK_MS)
            elapsed += EMERGENCY_HOLD_TICK_MS
            emergencyHoldProgress = (elapsed.toFloat() / EMERGENCY_HOLD_DURATION_MS.toFloat())
                .coerceIn(0f, 1f)
        }
        if (isHoldingEmergency && emergencyHoldProgress >= 1f) {
            isHoldingEmergency = false
            emergencyHoldProgress = 0f
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            val unlocked = onEmergencyOverride(trimmedEmergencyReason)
            if (!unlocked) {
                emergencyOverrideError = "Unable to apply emergency override. Check your daily cap or reason."
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MonoPureBlack)
            .testTag("study_shield_challenge_dialog")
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header Row: Target App + Close Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        AppPackageIcon(
                            packageName = challenge.targetApp.packageName,
                            appName = challenge.targetApp.appName,
                            size = 42.dp,
                            cornerRadius = 12.dp,
                            badgeColor = if (isVerified) OpalMint else AccentTeal,
                            showStatusDot = true
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "STUDY SHIELD CHECKPOINT",
                                color = AccentTeal,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = PrecisionMono,
                                letterSpacing = 1.1.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Unlock ${challenge.targetApp.appName}",
                                color = MonoPureWhite,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = BrandDisplay,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        color = MonoSurfaceElevated.copy(alpha = 0.80f),
                        shape = CircleShape,
                        border = BorderStroke(0.65.dp, OpalSpecularBorderBrush),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .opalSpringClickable(
                                enabled = !isAnalyzing,
                                shape = CircleShape
                            ) {
                                onDismiss()
                            }
                            .testTag("study_challenge_close_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Keep Shield Active",
                                tint = if (isAnalyzing) MonoMuted else MonoPureWhite,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Keep Shielded",
                                color = if (isAnalyzing) MonoMuted else MonoPureWhite,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = EditorialSans
                            )
                        }
                    }
                }

                // Question Metadata & Solved Progress Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = AccentTealSoft,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.65.dp, AccentTeal.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("study_question_id_badge")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.School,
                                contentDescription = null,
                                tint = AccentTeal,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${question.id} • ${question.chapter}",
                                color = AccentTeal,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PrecisionMono,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        color = OpalGlassCardElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.65.dp, OpalSpecularBorderBrush)
                    ) {
                        Text(
                            text = "${challenge.solvedTotalCount} / ${challenge.totalBankQuestions} SOLVED",
                            color = MonoSilver,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }

                // Assigned Question Card
                OpalGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    elevated = true,
                    highlighted = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${question.bankName} • Q${question.originalNumber}",
                                color = MonoMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = PrecisionMono,
                                modifier = Modifier.weight(1f)
                            )

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 38.dp)
                                    .opalSpringClickable(
                                        enabled = !isAnalyzing && !isVerified,
                                        shape = RoundedCornerShape(11.dp)
                                    ) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSwapQuestion()
                                    }
                                    .background(OpalGlassCardElevated, RoundedCornerShape(11.dp))
                                    .border(0.65.dp, OpalSpecularBorderBrush, RoundedCornerShape(11.dp))
                                    .padding(horizontal = 11.dp, vertical = 7.dp)
                                    .testTag("study_swap_question_button")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Swap Question",
                                        tint = if (!isAnalyzing && !isVerified) AccentTeal else MonoMuted,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "Swap Question",
                                        color = if (!isAnalyzing && !isVerified) MonoPureWhite else MonoMuted,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = EditorialSans
                                    )
                                }
                            }
                        }

                        Text(
                            text = question.questionText,
                            color = MonoPureWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = EditorialSans,
                            lineHeight = 24.sp,
                            modifier = Modifier.testTag("study_question_text")
                        )

                        if (challenge.dailyBreakPassesRemaining > 0 && !isVerified) {
                            HorizontalDivider(thickness = 0.6.dp, color = MonoBorderHairline)
                            OpalSecondaryPillButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onUseDayPassInstead()
                                },
                                enabled = !isAnalyzing,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("study_use_day_pass_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.HourglassBottom,
                                    contentDescription = "Use Day Pass Instead",
                                    tint = OpalViolet,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(7.dp))
                                Text(
                                    text = "Use 1 Day Pass for 5m Break (${challenge.dailyBreakPassesRemaining} left)",
                                    color = MonoSilver,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = EditorialSans
                                )
                            }
                        }
                    }
                }

                // Handwritten Photo Upload & Verification Card
                OpalGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    elevated = true,
                    borderColor = when (challenge.verificationState) {
                        is MathVerificationUiState.Verified -> OpalMint
                        is MathVerificationUiState.NeedsRevision -> AccentAmber
                        is MathVerificationUiState.Error -> AccentCoral
                        else -> null
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "Upload Your Handwritten Solution",
                                color = MonoPureWhite,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = BrandDisplay
                            )
                            Text(
                                text = "Show your step-by-step working on paper (any valid Class 10 method is accepted), then attach up to $MAX_MATH_PHOTOS_PER_SUBMISSION clear photos.",
                                color = MonoSilver,
                                fontSize = 12.sp,
                                fontFamily = EditorialSans,
                                lineHeight = 17.sp
                            )
                        }

                        if (!isVerified) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OpalSecondaryPillButton(
                                    onClick = {
                                        if (challenge.attachedPhotoUris.size >= MAX_MATH_PHOTOS_PER_SUBMISSION) {
                                            return@OpalSecondaryPillButton
                                        }
                                        val hasCameraPerm = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.CAMERA
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasCameraPerm) {
                                            launchCameraCapture()
                                        } else {
                                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                        }
                                    },
                                    enabled = !isAnalyzing && challenge.attachedPhotoUris.size < MAX_MATH_PHOTOS_PER_SUBMISSION,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("study_take_photo_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CameraAlt,
                                        contentDescription = "Take Photo",
                                        tint = AccentTeal,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Take Photo",
                                        color = MonoPureWhite,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = EditorialSans
                                    )
                                }

                                OpalSecondaryPillButton(
                                    onClick = {
                                        if (challenge.attachedPhotoUris.size >= MAX_MATH_PHOTOS_PER_SUBMISSION) {
                                            return@OpalSecondaryPillButton
                                        }
                                        pickGalleryLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    enabled = !isAnalyzing && challenge.attachedPhotoUris.size < MAX_MATH_PHOTOS_PER_SUBMISSION,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("study_pick_gallery_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoLibrary,
                                        contentDescription = "Pick From Gallery",
                                        tint = OpalViolet,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Gallery (${challenge.attachedPhotoUris.size}/$MAX_MATH_PHOTOS_PER_SUBMISSION)",
                                        color = MonoPureWhite,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = EditorialSans
                                    )
                                }
                            }
                        }

                        if (cameraPermissionDenied) {
                            Surface(
                                color = AccentAmberSoft,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.65.dp, AccentAmber.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Camera access was denied. You can still upload your solved paper via Gallery or grant Camera permission in Settings.",
                                    color = AccentAmber,
                                    fontSize = 11.sp,
                                    fontFamily = EditorialSans,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                )
                            }
                        }

                        if (challenge.attachedPhotoUris.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                challenge.attachedPhotoUris.forEachIndexed { index, uriString ->
                                    SolutionPhotoThumbnail(
                                        uriString = uriString,
                                        index = index,
                                        canRemove = !isAnalyzing && !isVerified,
                                        onRemove = { onRemovePhoto(uriString) }
                                    )
                                }
                            }
                        }

                        when (val state = challenge.verificationState) {
                            is MathVerificationUiState.Idle -> Unit

                            is MathVerificationUiState.Analyzing -> {
                                Surface(
                                    color = AccentTealSoft,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(0.7.dp, AccentTeal.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("study_analyzing_banner")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(12.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            color = AccentTeal,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "Cross-referencing your handwritten steps against the CBSE worked solution...",
                                            color = MonoPureWhite,
                                            fontSize = 12.sp,
                                            fontFamily = EditorialSans
                                        )
                                    }
                                }
                            }

                            is MathVerificationUiState.NeedsRevision -> {
                                Surface(
                                    color = AccentAmberSoft,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(0.75.dp, AccentAmber.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("study_needs_revision_banner")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = if (state.matchesQuestion) {
                                                "Steps Need Revision"
                                            } else {
                                                "Photo Does Not Match Assigned Question"
                                            },
                                            color = AccentAmber,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = EditorialSans
                                        )
                                        Text(
                                            text = state.feedbackMessage,
                                            color = MonoPureWhite,
                                            fontSize = 12.sp,
                                            fontFamily = EditorialSans,
                                            lineHeight = 17.sp
                                        )
                                        if (state.hint.isNotBlank()) {
                                            Text(
                                                text = "CBSE Hint: ${state.hint}",
                                                color = MonoSilver,
                                                fontSize = 11.sp,
                                                fontFamily = EditorialSans,
                                                lineHeight = 16.sp
                                            )
                                        }
                                    }
                                }
                            }

                            is MathVerificationUiState.Error -> {
                                Surface(
                                    color = AccentCoralSoft,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(0.75.dp, AccentCoral.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("study_error_banner")
                                ) {
                                    Text(
                                        text = state.message,
                                        color = AccentCoral,
                                        fontSize = 12.sp,
                                        fontFamily = EditorialSans,
                                        lineHeight = 17.sp,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            is MathVerificationUiState.Verified -> {
                                Surface(
                                    color = AccentTealSoft,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(0.85.dp, OpalMint.copy(alpha = 0.70f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("study_verified_banner")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(13.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "Verified",
                                                tint = OpalMint,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(7.dp))
                                            Text(
                                                text = "Solution Verified • +$MATH_STUDY_SOLVE_BONUS_POINTS Focus Points",
                                                color = OpalMint,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = EditorialSans
                                            )
                                        }
                                        if (state.stepsSummary.isNotBlank()) {
                                            Text(
                                                text = state.stepsSummary,
                                                color = MonoPureWhite,
                                                fontSize = 12.sp,
                                                fontFamily = EditorialSans,
                                                lineHeight = 17.sp
                                            )
                                        }
                                        Text(
                                            text = "${challenge.targetApp.appName} shield is now OFF with no daily time limit. ${state.feedbackMessage}",
                                            color = MonoSilver,
                                            fontSize = 11.sp,
                                            fontFamily = EditorialSans,
                                            lineHeight = 16.sp
                                        )
                                    }
                                }
                            }
                        }

                        if (isVerified) {
                            OpalPrimaryPillButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onDismiss()
                                },
                                usePrismAura = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("study_verified_done_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Done",
                                    tint = MonoPureBlack,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Done • Open ${challenge.targetApp.appName}",
                                    color = MonoPureBlack,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = EditorialSans
                                )
                            }
                        } else {
                            val canSubmit = challenge.attachedPhotoUris.isNotEmpty() && !isAnalyzing
                            OpalPrimaryPillButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSubmitSolution()
                                },
                                enabled = canSubmit,
                                usePrismAura = canSubmit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("study_verify_solution_button")
                            ) {
                                Text(
                                    text = if (isAnalyzing) {
                                        "Verifying Solution..."
                                    } else {
                                        "Verify My Solution"
                                    },
                                    color = if (canSubmit) MonoPureBlack else MonoMuted,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = EditorialSans
                                )
                            }
                        }
                    }
                }

                // Collapsible Manual Emergency Override Drawer
                if (!isVerified) {
                    OpalSecondaryPillButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showEmergencyDrawer = !showEmergencyDrawer
                        },
                        enabled = !isAnalyzing,
                        highlighted = showEmergencyDrawer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("study_emergency_toggle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Emergency Override",
                            tint = AccentCoral,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            text = "Manual Emergency Override (${challenge.emergencyOverridesRemainingToday}/${challenge.maxDailyEmergencyOverrides} left today)",
                            color = if (challenge.emergencyOverridesRemainingToday > 0) MonoSilver else AccentCoral,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = EditorialSans,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (showEmergencyDrawer) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Toggle Emergency Override",
                            tint = MonoSilver,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    AnimatedVisibility(
                        visible = showEmergencyDrawer,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        OpalGlassSurface(
                            shape = RoundedCornerShape(20.dp),
                            elevated = true,
                            borderColor = AccentCoral,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (challenge.emergencyOverridesRemainingToday > 0) {
                                    Text(
                                        text = "Reserve overrides for genuine emergencies (no Day Pass needed, removes daily time limit). Enter a short reason (min 4 chars) and hold for 3 seconds.",
                                        color = MonoSilver,
                                        fontSize = 12.sp,
                                        fontFamily = EditorialSans,
                                        lineHeight = 17.sp
                                    )

                                    val emergencyOptions = remember { EMERGENCY_OVERRIDE_PRESET_REASONS + "Other" }
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        verticalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        emergencyOptions.forEachIndexed { idx, option ->
                                            val isSelected = selectedEmergencyChip == option
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .heightIn(min = 38.dp)
                                                    .opalSpringClickable(
                                                        enabled = !isAnalyzing,
                                                        shape = RoundedCornerShape(10.dp)
                                                    ) {
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        selectedEmergencyChip = option
                                                        emergencyOverrideError = null
                                                        if (option != "Other") {
                                                            emergencyReasonText = option
                                                        } else if (emergencyReasonText in EMERGENCY_OVERRIDE_PRESET_REASONS) {
                                                            emergencyReasonText = ""
                                                        }
                                                    }
                                                    .background(
                                                        color = if (isSelected) AccentCoralSoft else OpalGlassCardElevated,
                                                        shape = RoundedCornerShape(10.dp)
                                                    )
                                                    .border(
                                                        width = if (isSelected) 0.85.dp else 0.65.dp,
                                                        brush = if (isSelected) {
                                                            Brush.linearGradient(listOf(AccentCoral, AccentAmber))
                                                        } else {
                                                            OpalSpecularBorderBrush
                                                        },
                                                        shape = RoundedCornerShape(10.dp)
                                                    )
                                                    .padding(horizontal = 11.dp, vertical = 7.dp)
                                                    .testTag("study_emergency_reason_chip_$idx")
                                            ) {
                                                Text(
                                                    text = option,
                                                    color = if (isSelected) MonoPureWhite else MonoSilver,
                                                    fontSize = 11.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    fontFamily = EditorialSans
                                                )
                                            }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = emergencyReasonText,
                                        onValueChange = {
                                            emergencyReasonText = it
                                            emergencyOverrideError = null
                                        },
                                        singleLine = true,
                                        enabled = !isAnalyzing,
                                        placeholder = {
                                            Text(
                                                text = "Emergency reason (min 4 characters)...",
                                                color = MonoDim,
                                                fontSize = 12.sp,
                                                fontFamily = EditorialSans
                                            )
                                        },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = AccentCoral,
                                            unfocusedBorderColor = MonoBorderHairline,
                                            focusedTextColor = MonoPureWhite,
                                            unfocusedTextColor = MonoPureWhite,
                                            cursorColor = AccentCoral
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("study_emergency_reason_input")
                                    )

                                    if (!emergencyOverrideError.isNullOrBlank()) {
                                        Text(
                                            text = emergencyOverrideError.orEmpty(),
                                            color = AccentCoral,
                                            fontSize = 11.sp,
                                            fontFamily = EditorialSans
                                        )
                                    }

                                    val holdSecondsLeft = (((1f - emergencyHoldProgress) * 3f) + 0.99f)
                                        .toInt()
                                        .coerceIn(1, 3)

                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(
                                                if (canUseEmergencyOverride) AccentCoralSoft else MonoSurfaceHighlight
                                            )
                                            .border(
                                                width = 0.85.dp,
                                                color = if (canUseEmergencyOverride) {
                                                    AccentCoral.copy(alpha = 0.65f)
                                                } else {
                                                    MonoBorderHairline
                                                },
                                                shape = RoundedCornerShape(16.dp)
                                            )
                                            .semantics {
                                                contentDescription = "Hold 3 seconds to confirm emergency override"
                                            }
                                            .pointerInput(canUseEmergencyOverride) {
                                                if (!canUseEmergencyOverride) return@pointerInput
                                                detectTapGestures(
                                                    onPress = {
                                                        isHoldingEmergency = true
                                                        try {
                                                            tryAwaitRelease()
                                                        } finally {
                                                            isHoldingEmergency = false
                                                        }
                                                    }
                                                )
                                            }
                                            .testTag("study_emergency_hold_button")
                                    ) {
                                        if (emergencyHoldProgress > 0f) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.CenterStart)
                                                    .fillMaxHeight()
                                                    .fillMaxWidth(emergencyHoldProgress.coerceIn(0f, 1f))
                                                    .background(
                                                        Brush.horizontalGradient(
                                                            listOf(AccentCoral, AccentAmber)
                                                        )
                                                    )
                                            )
                                        }
                                        Text(
                                            text = when {
                                                !hasValidEmergencyReason -> "Enter a short reason (4+ chars) to unlock"
                                                isHoldingEmergency -> "Keep Holding (${holdSecondsLeft}s)..."
                                                else -> "Hold 3s to Emergency Unlock"
                                            },
                                            color = if (canUseEmergencyOverride) MonoPureWhite else MonoMuted,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = EditorialSans
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "Daily emergency override limit reached (0 / ${challenge.maxDailyEmergencyOverrides} left). Solve a Class 10 Maths question or keep ${challenge.targetApp.appName} shielded until midnight.",
                                        color = AccentCoral,
                                        fontSize = 12.sp,
                                        fontFamily = EditorialSans,
                                        lineHeight = 18.sp,
                                        modifier = Modifier.testTag("study_emergency_limit_reached_text")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SolutionPhotoThumbnail(
    uriString: String,
    index: Int,
    canRemove: Boolean,
    onRemove: () -> Unit
) {
    val context = LocalContext.current
    val previewBitmap by produceState<ImageBitmap?>(initialValue = null, uriString) {
        value = withContext(Dispatchers.IO) {
            MathSolutionVerifier.decodeAndScaleBitmap(context, uriString, maxEdgePx = 256)?.asImageBitmap()
        }
    }

    Box(
        modifier = Modifier
            .size(92.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MonoSurfaceElevated)
            .border(0.75.dp, OpalActiveBorderBrush, RoundedCornerShape(14.dp))
            .testTag("study_photo_preview_$index")
    ) {
        if (previewBitmap != null) {
            Image(
                bitmap = previewBitmap!!,
                contentDescription = "Uploaded math solution photo ${index + 1}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Text(
                    text = "Photo ${index + 1}",
                    color = MonoSilver,
                    fontSize = 11.sp,
                    fontFamily = PrecisionMono
                )
            }
        }

        if (canRemove) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .minimumInteractiveComponentSize()
                    .opalSpringClickable(shape = CircleShape) {
                        onRemove()
                    }
                    .testTag("study_remove_photo_$index")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(MonoPureBlack.copy(alpha = 0.85f))
                        .border(0.7.dp, MonoPureWhite.copy(alpha = 0.55f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Remove photo ${index + 1}",
                        tint = MonoPureWhite,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

private fun createMathWorkPhotoUri(context: Context): Uri? {
    return try {
        val dir = File(context.cacheDir, "math_work").apply { mkdirs() }
        val file = File.createTempFile("sol_${System.currentTimeMillis()}_", ".jpg", dir)
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    } catch (_: Exception) {
        null
    }
}

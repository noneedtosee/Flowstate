package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.example.cloud.CloudBackupRepository
import com.example.cloud.CloudRestorePayload
import com.example.model.DailyDeviceScreenTimeEntry
import com.example.model.DistractingAppDailyUsage
import com.example.model.FocusProgressState
import com.example.model.FocusTimerHistoryEntry
import com.example.model.Routine
import com.example.model.WeeklyScreenTimeGoal
import com.example.model.formatSummaryMinutes
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberSoft
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.BrandDisplay
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoBorderHairline
import com.example.ui.theme.MonoBorderStrong
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoOffWhite
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurface
import com.example.ui.theme.MonoVoid
import com.example.ui.theme.OpalActiveBorderBrush
import com.example.ui.theme.OpalGlassCardElevated
import com.example.ui.theme.OpalMint
import com.example.ui.theme.PrecisionMono
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale

private const val AUTH_TAG = "Auth"

fun currentFirebaseUserOrNull(context: Context): FirebaseUser? {
    return try {
        if (FirebaseApp.getApps(context).isEmpty()) return null
        FirebaseAuth.getInstance().currentUser
    } catch (_: Exception) {
        null
    }
}

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Suppress("DEPRECATION")
private fun readAppSigningSha1OrNull(context: Context): String? {
    return try {
        val packageManager = context.packageManager
        val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = packageManager.getPackageInfo(
                context.packageName,
                PackageManager.GET_SIGNING_CERTIFICATES
            )
            info.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
        } else {
            val info = packageManager.getPackageInfo(
                context.packageName,
                PackageManager.GET_SIGNATURES
            )
            info.signatures?.firstOrNull()?.toByteArray()
        }
        if (certBytes == null) return null
        val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
        digest.joinToString(":") { "%02X".format(it) }
    } catch (_: Exception) {
        null
    }
}

private fun formatSignInDiagnostic(context: Context, prefix: String, detail: String?): String {
    val sha1 = readAppSigningSha1OrNull(context)
    val detailText = detail?.trim().takeUnless { it.isNullOrBlank() }
    val shaLine = if (sha1 != null) "\nApp SHA-1: $sha1" else ""
    return buildString {
        append(prefix)
        if (detailText != null) {
            append(": ")
            append(detailText)
        }
        if (shaLine.isNotEmpty()) {
            append(shaLine)
        }
    }
}

suspend fun performGoogleSignIn(context: Context): Result<FirebaseUser> {
    return try {
        val activity = context.findActivity()
            ?: return Result.failure(
                IllegalStateException("Unable to launch Google Sign-In without an active screen. Please try again from the app.")
            )
        if (FirebaseApp.getApps(activity).isEmpty()) {
            FirebaseApp.initializeApp(activity)
        }
        val webClientIdRes = activity.resources.getIdentifier(
            "default_web_client_id",
            "string",
            activity.packageName
        )
        val webClientId = if (webClientIdRes != 0) activity.getString(webClientIdRes).trim() else ""
        if (webClientId.isEmpty() || FirebaseApp.getApps(activity).isEmpty()) {
            return Result.failure(
                IllegalStateException("Google Sign-In isn't configured in this GitHub APK yet. Add GOOGLE_SERVICES_JSON or FIREBASE_API_KEY in GitHub → Settings → Secrets and variables → Actions (Repository secrets), re-run the workflow, confirm the Summary shows \"Google Sign-In & Firebase: ENABLED\", and install the new APK.")
            )
        }

        val googleIdOption = GetSignInWithGoogleOption.Builder(webClientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        val credentialManager = CredentialManager.create(activity)
        val result = credentialManager.getCredential(
            request = request,
            context = activity
        )
        val credential = result.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCredential = GoogleAuthProvider.getCredential(
                googleIdTokenCredential.idToken,
                null
            )
            val authResult = try {
                FirebaseAuth.getInstance()
                    .signInWithCredential(firebaseCredential)
                    .await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AUTH_TAG, "Firebase signInWithCredential failed", e)
                return Result.failure(
                    IllegalStateException(
                        formatSignInDiagnostic(
                            activity,
                            "Google picked your account, but Firebase sign-in failed",
                            e.localizedMessage ?: e.javaClass.simpleName
                        ),
                        e
                    )
                )
            }
            val signedInUser = authResult.user
                ?: return Result.failure(IllegalStateException("Signed-in Google user unavailable."))
            Result.success(signedInUser)
        } else {
            Result.failure(
                IllegalStateException(
                    formatSignInDiagnostic(
                        activity,
                        "Unsupported credential type returned",
                        credential.type
                    )
                )
            )
        }
    } catch (e: GetCredentialCancellationException) {
        Log.w(AUTH_TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
        Result.failure(e)
    } catch (e: GetCredentialException) {
        Log.e(AUTH_TAG, "Credential Manager error during Google sign-in", e)
        Result.failure(e)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(AUTH_TAG, "Unexpected error during Google sign-in", e)
        Result.failure(e)
    }
}

suspend fun signOutWithCredentialClear(context: Context) {
    withContext(NonCancellable) {
        try {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
            Log.w(AUTH_TAG, "Unable to clear Credential Manager state", e)
        }
        try {
            if (FirebaseApp.getApps(context).isNotEmpty()) {
                FirebaseAuth.getInstance().signOut()
            }
        } catch (e: Exception) {
            Log.w(AUTH_TAG, "Unable to sign out of Firebase Auth", e)
        }
    }
}

@Composable
fun GoogleSignInButton(
    onSignedIn: (FirebaseUser) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Sign in with Google"
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }

    Button(
        onClick = {
            if (isLoading) return@Button
            scope.launch {
                isLoading = true
                val result = performGoogleSignIn(context)
                isLoading = false
                result.onSuccess { user ->
                    onSignedIn(user)
                }.onFailure { err ->
                    val message = when (err) {
                        is GetCredentialCancellationException -> {
                            formatSignInDiagnostic(
                                context,
                                "Google Sign-In closed before completing (if it closed right after picking your account, check that this APK's SHA-1 matches Firebase OAuth)",
                                err.message
                            )
                        }
                        is GetCredentialException -> {
                            formatSignInDiagnostic(
                                context,
                                "Google Sign-In failed (${err.type})",
                                err.message ?: err.localizedMessage
                            )
                        }
                        else -> {
                            err.localizedMessage ?: "Unable to sign in with Google on this device."
                        }
                    }
                    onError(message)
                }
            }
        },
        enabled = !isLoading,
        colors = ButtonDefaults.buttonColors(
            containerColor = MonoPureWhite,
            contentColor = MonoPureBlack
        ),
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("google_sign_in_button")
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = MonoPureBlack,
                strokeWidth = 2.dp,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Signing in...",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = EditorialSans,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        } else {
            Icon(
                imageVector = Icons.Default.VerifiedUser,
                contentDescription = "Sign in with Google",
                tint = MonoPureBlack,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = EditorialSans,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloudSyncDialog(
    weeklyGoal: WeeklyScreenTimeGoal,
    focusProgress: FocusProgressState,
    dailyScreenTime: List<DailyDeviceScreenTimeEntry>,
    distractingUsage: List<DistractingAppDailyUsage>,
    focusHistory: List<FocusTimerHistoryEntry>,
    routines: List<Routine>,
    onApplyRestore: (CloudRestorePayload) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val cloudRepo = remember(context) { CloudBackupRepository.createOrNull(context) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var currentUser by remember { mutableStateOf(currentFirebaseUserOrNull(context)) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isWorking by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        val auth = try {
            if (FirebaseApp.getApps(context).isNotEmpty()) FirebaseAuth.getInstance() else null
        } catch (_: Exception) {
            null
        }
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth?.addAuthStateListener(listener)
        onDispose {
            auth?.removeAuthStateListener(listener)
        }
    }

    BackHandler(onBack = onDismiss)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MonoVoid,
        contentColor = MonoPureWhite,
        scrimColor = MonoPureBlack.copy(alpha = 0.72f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { OpalSheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
                .testTag("cloud_sync_dialog"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (currentUser != null) AccentTealSoft else OpalGlassCardElevated)
                    ) {
                        Icon(
                            imageVector = if (currentUser != null) Icons.Default.CloudDone else Icons.Default.CloudOff,
                            contentDescription = "Cloud Backup Status",
                            tint = if (currentUser != null) AccentTeal else MonoSilver,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "CLOUD SYNC",
                            color = AccentTeal,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono,
                            letterSpacing = 1.1.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (currentUser != null) "Cloud Backup Connected" else "Local-Only Mode Active",
                            color = MonoPureWhite,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = BrandDisplay
                        )
                    }
                }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("cloud_sync_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close cloud sync",
                            tint = MonoSilver
                        )
                    }
                }

                if (currentUser == null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(OpalGlassCardElevated)
                            .border(0.65.dp, MonoBorderHairline, RoundedCornerShape(16.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "On-device first, cloud optional",
                            color = AccentTeal,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = EditorialSans
                        )
                        Text(
                            text = "All screen time telemetry, focus streaks, and routines stay stored locally with zero background network drain. Sign in with Google only when you want encrypted cloud backup & restore across devices.",
                            color = MonoSilver,
                            fontSize = 13.sp,
                            fontFamily = EditorialSans,
                            lineHeight = 18.sp
                        )
                    }

                    GoogleSignInButton(
                        onSignedIn = { user ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentUser = user
                            statusMessage = "Signed in as ${user.email ?: user.displayName ?: "Google User"}."
                        },
                        onError = { message ->
                            statusMessage = message
                        }
                    )

                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(0.65.dp, MonoBorderStrong),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = OpalGlassCardElevated,
                            contentColor = MonoOffWhite
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("cloud_sync_continue_offline")
                    ) {
                        Text(
                            text = "Continue Local-Only",
                            color = MonoOffWhite,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = EditorialSans
                        )
                    }
                } else {
                    val activeUser = currentUser!!
                    key(activeUser.uid) {
                        val cloudProfileFlow = remember(activeUser.uid, cloudRepo) {
                            cloudRepo?.observeCloudProfile(activeUser.uid)
                        }
                        val cloudProfile by (cloudProfileFlow?.collectAsState(initial = null)
                            ?: remember { mutableStateOf(null) })

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(OpalGlassCardElevated)
                                .border(0.85.dp, OpalActiveBorderBrush, RoundedCornerShape(16.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = activeUser.displayName ?: "Flowstate Account",
                                color = MonoPureWhite,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = EditorialSans
                            )
                            Text(
                                text = activeUser.email ?: activeUser.uid,
                                color = MonoMuted,
                                fontSize = 11.sp,
                                fontFamily = PrecisionMono
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            val updatedTime = cloudProfile?.updatedAt?.toDate()?.let { date ->
                                SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(date)
                            } ?: "Not backed up yet"

                            Text(
                                text = "Last backup: $updatedTime",
                                color = AccentTeal,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = PrecisionMono,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                            if (cloudProfile != null) {
                                Text(
                                    text = "Cloud goal: ${formatSummaryMinutes((cloudProfile?.weeklyBudgetMinutes ?: 1680) * 60)}/wk",
                                    color = MonoSilver,
                                    fontSize = 11.sp,
                                    fontFamily = PrecisionMono,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }
                        }

                        Button(
                            onClick = {
                                if (!isWorking && cloudRepo != null) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    scope.launch {
                                        isWorking = true
                                        statusMessage = "Backing up settings, routines, and daily history..."
                                        val result = cloudRepo.backupUserSnapshot(
                                            weeklyGoal = weeklyGoal,
                                            focusProgress = focusProgress,
                                            dailyScreenTime = dailyScreenTime,
                                            distractingUsage = distractingUsage,
                                            focusHistory = focusHistory,
                                            routines = routines
                                        )
                                        isWorking = false
                                        result.onSuccess { count ->
                                            statusMessage = "Backed up $count snapshot records to Firestore."
                                        }.onFailure { err ->
                                            statusMessage = "Backup failed: ${err.localizedMessage ?: "Try again later"}"
                                        }
                                    }
                                }
                            },
                            enabled = !isWorking && cloudRepo != null,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MonoPureWhite,
                                contentColor = MonoPureBlack
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("cloud_backup_now_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudUpload,
                                contentDescription = "Back up to cloud",
                                tint = MonoPureBlack,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isWorking) "Syncing..." else "Back up to Cloud",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = EditorialSans
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                if (!isWorking && cloudRepo != null) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    scope.launch {
                                        isWorking = true
                                        statusMessage = "Restoring cloud snapshot..."
                                        val result = cloudRepo.restoreUserSnapshot()
                                        isWorking = false
                                        result.onSuccess { payload ->
                                            onApplyRestore(payload)
                                            statusMessage = "Restored ${payload.dailyEntries.size} daily logs, ${payload.focusSessions.size} sessions, and ${payload.routines.size} routines."
                                        }.onFailure { err ->
                                            statusMessage = "Restore failed: ${err.localizedMessage ?: "Try again later"}"
                                        }
                                    }
                                }
                            },
                            enabled = !isWorking && cloudRepo != null,
                            border = BorderStroke(0.65.dp, MonoBorderStrong),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = OpalGlassCardElevated,
                                contentColor = MonoPureWhite
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("cloud_restore_now_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudDownload,
                                contentDescription = "Restore from cloud",
                                tint = MonoPureWhite,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Restore from Cloud",
                                color = MonoPureWhite,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = EditorialSans
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                if (!isWorking) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    scope.launch {
                                        isWorking = true
                                        signOutWithCredentialClear(context)
                                        currentUser = null
                                        isWorking = false
                                        statusMessage = "Signed out. Switched back to Local-Only mode."
                                    }
                                }
                            },
                            enabled = !isWorking,
                            border = BorderStroke(0.65.dp, MonoBorderHairline),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("cloud_sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Sign out of cloud backup",
                                tint = MonoSilver,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Sign Out (Keep Local Data)",
                                color = MonoSilver,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = EditorialSans
                            )
                        }
                    }
                }

                if (!statusMessage.isNullOrBlank()) {
                    SignInDiagnosticBanner(
                        message = statusMessage.orEmpty(),
                        messageTestTag = "cloud_sync_status_message"
                    )
                }
            }
    }
}

private fun formatSha1IntoTwoRows(sha1: String): String {
    val bytes = sha1.trim().split(":").filter { it.isNotBlank() }
    return if (bytes.size == 20) {
        "${bytes.take(10).joinToString(":")}\n${bytes.drop(10).joinToString(":")}"
    } else {
        sha1.trim()
    }
}

@Suppress("DEPRECATION")
@Composable
fun SignInDiagnosticBanner(
    message: String,
    modifier: Modifier = Modifier,
    messageTestTag: String? = null
) {
    val clipboard = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current
    var copiedSha1 by remember(message) { mutableStateOf(false) }

    val shaMarker = "App SHA-1:"
    val shaIndex = message.indexOf(shaMarker)
    val mainMessage = remember(message) {
        if (shaIndex >= 0) message.substring(0, shaIndex).trim() else message.trim()
    }
    val rawSha1 = remember(message) {
        if (shaIndex >= 0) {
            message.substring(shaIndex + shaMarker.length).trim().lineSequence().firstOrNull()?.trim().orEmpty()
        } else {
            ""
        }
    }

    LaunchedEffect(copiedSha1) {
        if (copiedSha1) {
            delay(2000L)
            copiedSha1 = false
        }
    }

    val isSuccessMsg = mainMessage.startsWith("Connected ", ignoreCase = true) ||
        mainMessage.startsWith("Signed in as ", ignoreCase = true) ||
        mainMessage.startsWith("Backed up", ignoreCase = true) ||
        mainMessage.startsWith("Restored", ignoreCase = true)
    val bannerColor = if (isSuccessMsg) AccentTealSoft else AccentAmberSoft.copy(alpha = 0.72f)
    val borderColor = if (isSuccessMsg) AccentTeal.copy(alpha = 0.45f) else AccentAmber.copy(alpha = 0.45f)
    val textTint = if (isSuccessMsg) AccentTeal else MonoOffWhite

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(bannerColor)
            .border(0.75.dp, borderColor, RoundedCornerShape(13.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = mainMessage,
            color = textTint,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            fontFamily = EditorialSans,
            modifier = if (messageTestTag != null) Modifier.testTag(messageTestTag) else Modifier
        )

        if (rawSha1.isNotBlank()) {
            val formattedSha1 = remember(rawSha1) { formatSha1IntoTwoRows(rawSha1) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MonoSurface)
                    .border(0.65.dp, MonoBorderHairline, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "APP SHA-1",
                        color = MonoMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono,
                        letterSpacing = 0.8.sp
                    )

                    Surface(
                        color = if (copiedSha1) AccentTealSoft else OpalGlassCardElevated,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            0.7.dp,
                            if (copiedSha1) AccentTeal.copy(alpha = 0.6f) else MonoBorderStrong
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .opalSpringClickable(shape = RoundedCornerShape(8.dp)) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                clipboard.setText(AnnotatedString(rawSha1))
                                copiedSha1 = true
                            }
                            .testTag("copy_sha1_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = if (copiedSha1) Icons.Default.Check else Icons.Default.ContentCopy,
                                contentDescription = if (copiedSha1) "SHA-1 copied" else "Copy App SHA-1",
                                tint = if (copiedSha1) OpalMint else MonoPureWhite,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (copiedSha1) "Copied" else "Copy SHA-1",
                                color = if (copiedSha1) OpalMint else MonoPureWhite,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = EditorialSans
                            )
                        }
                    }
                }

                Text(
                    text = formattedSha1,
                    color = MonoPureWhite,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = PrecisionMono,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    modifier = Modifier.testTag("app_sha1_fingerprint_text")
                )
            }
        }
    }
}

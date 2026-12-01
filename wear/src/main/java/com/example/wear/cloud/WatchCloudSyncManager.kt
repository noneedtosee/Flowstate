package com.example.wear.cloud

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.wear.model.WatchFocusSessionRecord
import com.example.wear.model.WatchSnapshot
import com.example.wear.model.currentWatchDateKey
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class WatchCloudSyncOutcome(
    val mergedSnapshot: WatchSnapshot,
    val syncedSessionIds: Set<String>
)

object WatchCloudSyncManager {

    private const val TAG = "WatchCloudSync"

    fun isCloudConfigured(context: Context): Boolean {
        val webClientId = resolveStringResource(context, "default_web_client_id")
        val dbId = resolveStringResource(context, "firestore_database_id")
        return webClientId.isNotEmpty() && dbId.isNotEmpty()
    }

    fun currentUserOrNull(context: Context): FirebaseUser? {
        return try {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            if (FirebaseApp.getApps(context).isEmpty()) return null
            FirebaseAuth.getInstance().currentUser
        } catch (_: Throwable) {
            null
        }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    suspend fun signInWithGoogle(activityContext: Context): Result<FirebaseUser> {
        return try {
            val hostContext = activityContext.findActivity() ?: activityContext
            if (FirebaseApp.getApps(hostContext).isEmpty()) {
                FirebaseApp.initializeApp(hostContext)
            }
            val webClientId = resolveStringResource(hostContext, "default_web_client_id")
            if (webClientId.isEmpty() || FirebaseApp.getApps(hostContext).isEmpty()) {
                return Result.failure(
                    IllegalStateException("Google Cloud config missing. Add GOOGLE_SERVICES_JSON secret on GitHub.")
                )
            }

            val googleIdOption = GetSignInWithGoogleOption.Builder(webClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val credentialManager = CredentialManager.create(hostContext)
            val result = credentialManager.getCredential(
                request = request,
                context = hostContext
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
                val authResult = FirebaseAuth.getInstance()
                    .signInWithCredential(firebaseCredential)
                    .await()
                val signedInUser = authResult.user
                    ?: return Result.failure(IllegalStateException("Signed-in user unavailable."))
                Result.success(signedInUser)
            } else {
                Result.failure(IllegalStateException("Unsupported credential type returned."))
            }
        } catch (e: GetCredentialCancellationException) {
            Result.failure(e)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.w(TAG, "Google Sign-In failed on watch", e)
            Result.failure(e)
        }
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            try {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            } catch (_: Throwable) {
            }
            try {
                if (FirebaseApp.getApps(context).isNotEmpty()) {
                    FirebaseAuth.getInstance().signOut()
                }
            } catch (_: Throwable) {
            }
        }
    }

    suspend fun syncWithCloud(
        context: Context,
        localSnapshot: WatchSnapshot,
        localSessions: List<WatchFocusSessionRecord> = localSnapshot.completedSessions,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<WatchCloudSyncOutcome> = withContext(Dispatchers.IO) {
        try {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            val dbId = resolveStringResource(context, "firestore_database_id")
            if (dbId.isEmpty() || FirebaseApp.getApps(context).isEmpty()) {
                return@withContext Result.failure(
                    IllegalStateException("Cloud Sync unavailable without google-services.json")
                )
            }

            val auth = FirebaseAuth.getInstance()
            val user = auth.currentUser
                ?: return@withContext Result.failure(IllegalStateException("Sign in with Google first"))
            val uid = user.uid

            val firestore = FirebaseFirestore.getInstance(dbId)
            val userRef = firestore.collection("users").document(uid)
            val todayKey = currentWatchDateKey(nowMillis)
            val dailyRef = userRef.collection("daily_screen_time").document(todayKey)
            val sessionsColl = userRef.collection("focus_sessions")

            val profileSnap = userRef.get().await()
            val dailySnap = dailyRef.get().await()
            val sessionsSnap = sessionsColl.get().await()

            val remoteSessionIds = sessionsSnap.documents.map { it.id }.toSet()
            val remoteSessions = sessionsSnap.documents.mapNotNull { doc ->
                val ended = doc.getLong("endedAtMillis") ?: return@mapNotNull null
                val started = doc.getLong("startedAtMillis") ?: ended
                WatchFocusSessionRecord(
                    id = doc.id,
                    startedAtMillis = started,
                    endedAtMillis = ended,
                    intendedDurationSeconds = (doc.getLong("intendedDurationSeconds")?.toInt() ?: 1500).coerceAtLeast(1),
                    actualDurationSeconds = (doc.getLong("actualDurationSeconds")?.toInt() ?: 0).coerceAtLeast(0),
                    modeTitle = doc.getString("modeTitle")?.ifBlank { "Pomodoro" } ?: "Pomodoro",
                    isLockdownMode = doc.getBoolean("lockdownMode") ?: true,
                    completedNaturally = doc.getBoolean("completedNaturally") ?: true,
                    earnedPoints = (doc.getLong("earnedPoints")?.toInt() ?: 0).coerceAtLeast(0)
                )
            }

            val newLocalSessions = localSessions
                .filter { sanitizeDocId(it.id) !in remoteSessionIds }
                .takeLast(50)
            val newLocalPoints = newLocalSessions.sumOf { it.earnedPoints.coerceAtLeast(0) }

            val remoteWeeklyBudget = (profileSnap.getLong("weeklyBudgetMinutes")?.toInt()
                ?: localSnapshot.weeklyBudgetMinutes).coerceIn(60, 10080)
            val remoteAlert80 = profileSnap.getBoolean("alertAt80Percent") ?: true
            val remoteAlert100 = profileSnap.getBoolean("alertAt100Percent") ?: true
            val remoteDailyGoal = (profileSnap.getLong("dailyFocusGoalMinutes")?.toInt()
                ?: localSnapshot.dailyFocusGoalMinutes).coerceIn(5, 360)
            val remoteCareerPoints = (profileSnap.getLong("careerPoints")?.toInt() ?: 0).coerceIn(0, 10_000_000)
            val remoteStreakDays = (profileSnap.getLong("currentStreakDays")?.toInt() ?: 0).coerceIn(0, 36_500)

            val remoteScreenTimeSecs = (dailySnap.getLong("totalScreenTimeSeconds")?.toInt() ?: 0).coerceIn(0, 172_800)
            val remoteFocusActualSecs = (dailySnap.getLong("focusActualSeconds")?.toInt() ?: 0).coerceIn(0, 172_800)
            val remoteFocusIntendedSecs = (dailySnap.getLong("focusIntendedSeconds")?.toInt() ?: 0).coerceIn(0, 172_800)
            val remoteAppOpens = (dailySnap.getLong("totalAppOpens")?.toInt() ?: 0).coerceIn(0, 50_000)

            val mergedTodayFromSessions = (remoteSessions + newLocalSessions)
                .distinctBy { sanitizeDocId(it.id) }
                .filter { it.dateKey == todayKey }
                .sumOf { it.actualDurationSeconds.coerceAtLeast(0) }

            val mergedCareerPoints = maxOf(
                localSnapshot.careerPoints,
                remoteCareerPoints + newLocalPoints
            ).coerceIn(0, 10_000_000)
            val mergedStreakDays = maxOf(remoteStreakDays, localSnapshot.streakDays).coerceIn(0, 36_500)
            val mergedFocusedSecs = maxOf(
                remoteFocusActualSecs,
                localSnapshot.todayFocusedSeconds,
                mergedTodayFromSessions
            ).coerceIn(0, 172_800)
            val mergedIntendedSecs = maxOf(remoteFocusIntendedSecs, mergedFocusedSecs).coerceIn(0, 172_800)
            val mergedScreenTimeSecs = maxOf(remoteScreenTimeSecs, localSnapshot.todayScreenTimeMinutes * 60)
                .coerceIn(0, 172_800)

            val deviceLabel = listOfNotNull(
                Build.MANUFACTURER?.takeIf { it.isNotBlank() },
                Build.MODEL?.takeIf { it.isNotBlank() }
            ).joinToString(" ").ifBlank { "Fossil Gen 6" }.take(120)

            val batch = firestore.batch()
            if (profileSnap.exists()) {
                val updateMap = hashMapOf<String, Any>(
                    "weeklyBudgetMinutes" to remoteWeeklyBudget,
                    "alertAt80Percent" to remoteAlert80,
                    "alertAt100Percent" to remoteAlert100,
                    "dailyFocusGoalMinutes" to remoteDailyGoal.coerceIn(5, 720),
                    "careerPoints" to mergedCareerPoints,
                    "currentStreakDays" to mergedStreakDays,
                    "lastSyncedDevice" to deviceLabel,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                user.displayName?.takeIf { it.isNotBlank() }?.let {
                    updateMap["displayName"] = it.take(120)
                }
                user.email?.takeIf { it.isNotBlank() }?.let {
                    updateMap["email"] = it.take(200)
                }
                batch.update(userRef, updateMap)
            } else {
                val createMap = hashMapOf<String, Any>(
                    "userId" to uid,
                    "weeklyBudgetMinutes" to remoteWeeklyBudget,
                    "alertAt80Percent" to remoteAlert80,
                    "alertAt100Percent" to remoteAlert100,
                    "dailyFocusGoalMinutes" to remoteDailyGoal.coerceIn(5, 720),
                    "careerPoints" to mergedCareerPoints,
                    "currentStreakDays" to mergedStreakDays,
                    "lastSyncedDevice" to deviceLabel,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                user.displayName?.takeIf { it.isNotBlank() }?.let {
                    createMap["displayName"] = it.take(120)
                }
                user.email?.takeIf { it.isNotBlank() }?.let {
                    createMap["email"] = it.take(200)
                }
                batch.set(userRef, createMap)
            }

            if (dailySnap.exists()) {
                batch.update(
                    dailyRef,
                    mapOf(
                        "totalScreenTimeSeconds" to mergedScreenTimeSecs,
                        "focusActualSeconds" to mergedFocusedSecs,
                        "focusIntendedSeconds" to mergedIntendedSecs,
                        "totalAppOpens" to remoteAppOpens,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    dailyRef,
                    mapOf(
                        "userId" to uid,
                        "dateKey" to todayKey,
                        "totalScreenTimeSeconds" to mergedScreenTimeSecs,
                        "focusActualSeconds" to mergedFocusedSecs,
                        "focusIntendedSeconds" to mergedIntendedSecs,
                        "totalAppOpens" to remoteAppOpens,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val uploadedIds = mutableSetOf<String>()
            for (session in newLocalSessions) {
                val docId = sanitizeDocId(session.id)
                val formattedMode = if (session.modeTitle.contains("Watch", ignoreCase = true)) {
                    session.modeTitle
                } else {
                    "${session.modeTitle} (Watch)"
                }.take(60)
                val docRef = sessionsColl.document(docId)
                batch.set(
                    docRef,
                    mapOf(
                        "userId" to uid,
                        "startedAtMillis" to session.startedAtMillis.coerceAtLeast(0L),
                        "endedAtMillis" to session.endedAtMillis.coerceAtLeast(0L),
                        "intendedDurationSeconds" to session.intendedDurationSeconds.coerceIn(1, 86_400),
                        "actualDurationSeconds" to session.actualDurationSeconds.coerceIn(0, 86_400),
                        "modeTitle" to formattedMode,
                        "lockdownMode" to session.isLockdownMode,
                        "completedNaturally" to session.completedNaturally,
                        "earnedPoints" to session.earnedPoints.coerceIn(0, 100_000),
                        "sourceDevice" to "Watch",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                uploadedIds.add(session.id)
                uploadedIds.add(docId)
            }

            batch.commit().await()

            val allSyncedIds = (remoteSessionIds + uploadedIds + localSessions.map { it.id }).toSet()
            val mergedSessions = (remoteSessions + localSessions)
                .distinctBy { it.id }
                .sortedBy { it.startedAtMillis }
                .takeLast(60)

            val mergedSnapshot = localSnapshot.copy(
                updatedAtMillis = nowMillis,
                dateKey = todayKey,
                careerPoints = mergedCareerPoints,
                streakDays = mergedStreakDays,
                bestStreakDays = maxOf(localSnapshot.bestStreakDays, mergedStreakDays),
                dailyFocusGoalMinutes = remoteDailyGoal,
                weeklyBudgetMinutes = remoteWeeklyBudget,
                todayFocusedSeconds = mergedFocusedSecs,
                todayScreenTimeMinutes = mergedScreenTimeSecs / 60,
                completedSessions = mergedSessions
            )
            Result.success(
                WatchCloudSyncOutcome(
                    mergedSnapshot = mergedSnapshot,
                    syncedSessionIds = allSyncedIds
                )
            )
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.w(TAG, "Cloud sync failed on watch", e)
            Result.failure(e)
        }
    }

    private fun sanitizeDocId(rawId: String): String {
        val cleaned = rawId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        return cleaned.ifEmpty { "WFH_${System.currentTimeMillis()}" }
    }

    private fun resolveStringResource(context: Context, name: String): String {
        return try {
            val resId = context.resources.getIdentifier(name, "string", context.packageName)
            if (resId != 0) context.getString(resId).trim() else ""
        } catch (_: Throwable) {
            ""
        }
    }
}

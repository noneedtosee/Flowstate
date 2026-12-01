package com.example.cloud

import android.content.Context
import android.os.Build
import com.example.model.DailyDeviceScreenTimeEntry
import com.example.model.DistractingAppDailyUsage
import com.example.model.FocusProgressState
import com.example.model.FocusTimerHistoryEntry
import com.example.model.Routine
import com.example.model.WeeklyScreenTimeGoal
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CloudBackupRepository(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Google Sign-In is required for cloud backup.")
    }

    fun observeCloudProfile(userId: String): Flow<UserCloudProfile?> {
        val path = "users/$userId"
        return firestore.collection("users")
            .document(userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(
                    UserCloudProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { cause ->
                val unwrapped = (cause as? CancellationException)
                    ?: (cause.cause as? CancellationException)
                if (unwrapped != null) throw unwrapped
                handleFirestoreError(cause, OperationType.GET, path, auth)
                emit(null)
            }
    }

    suspend fun backupUserSnapshot(
        weeklyGoal: WeeklyScreenTimeGoal,
        focusProgress: FocusProgressState,
        dailyScreenTime: List<DailyDeviceScreenTimeEntry>,
        distractingUsage: List<DistractingAppDailyUsage>,
        focusHistory: List<FocusTimerHistoryEntry>,
        routines: List<Routine>
    ): Result<Int> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        val path = "users/$uid"
        return try {
            val user = auth.currentUser
            val deviceName = listOfNotNull(
                Build.MANUFACTURER?.takeIf { it.isNotBlank() },
                Build.MODEL?.takeIf { it.isNotBlank() }
            ).joinToString(" ").ifBlank { "Android Device" }.take(120)

            val profileDoc = UserCloudProfile(
                userId = uid,
                displayName = user?.displayName,
                email = user?.email,
                weeklyBudgetMinutes = weeklyGoal.safeBudgetMinutes,
                alertAt80Percent = weeklyGoal.alertAt80Percent,
                alertAt100Percent = weeklyGoal.alertAt100Percent,
                dailyFocusGoalMinutes = focusProgress.dailyFocusGoalMinutes,
                careerPoints = focusProgress.careerPoints,
                currentStreakDays = focusProgress.consecutiveDayStreak,
                lastSyncedDevice = deviceName
            )

            val userRef = firestore.collection("users").document(uid)
            val dailyColl = userRef.collection("daily_screen_time")
            val routinesColl = userRef.collection("routines")
            val sessionsColl = userRef.collection("focus_sessions")

            val profileSnap = userRef.get().await()
            val profileExists = profileSnap.exists()
            val existingDailyIds = dailyColl.get().await().documents.map { it.id }.toSet()
            val existingRoutineIds = routinesColl.get().await().documents.map { it.id }.toSet()
            val existingSessionIds = sessionsColl.get().await().documents.map { it.id }.toSet()

            val remoteCareer = (profileSnap.getLong("careerPoints")?.toInt() ?: 0).coerceAtLeast(0)
            val remoteStreak = (profileSnap.getLong("currentStreakDays")?.toInt() ?: 0).coerceAtLeast(0)
            val mergedProfileDoc = profileDoc.copy(
                careerPoints = maxOf(focusProgress.careerPoints, remoteCareer),
                currentStreakDays = maxOf(focusProgress.consecutiveDayStreak, remoteStreak)
            )

            val opensByDate = distractingUsage.groupBy { it.dateKey }
                .mapValues { (_, list) -> list.sumOf { it.openCount.coerceAtLeast(0) } }
            val focusActualByDate = focusHistory.groupBy { it.dateKey }
                .mapValues { (_, list) -> list.sumOf { it.actualDurationSeconds.coerceAtLeast(0) } }
            val focusIntendedByDate = focusHistory.groupBy { it.dateKey }
                .mapValues { (_, list) -> list.sumOf { it.intendedDurationSeconds.coerceAtLeast(0) } }

            val validDaily = dailyScreenTime
                .filter { DailyScreenTimeCloudDoc.DATE_KEY_REGEX.matches(it.dateKey) }
                .sortedByDescending { it.dateKey }
                .take(30)

            val validRoutines = routines.take(50)
            val validSessions = focusHistory.takeLast(50)

            val batch = firestore.batch()
            if (profileExists) {
                batch.update(userRef, mergedProfileDoc.toUpdateMap())
            } else {
                batch.set(userRef, mergedProfileDoc.toCreateMap(uid))
            }

            var docWriteCount = 1

            for (entry in validDaily) {
                val dailyDoc = DailyScreenTimeCloudDoc(
                    userId = uid,
                    dateKey = entry.dateKey,
                    totalScreenTimeSeconds = entry.totalScreenTimeSeconds.coerceIn(0, 172_800),
                    focusActualSeconds = (focusActualByDate[entry.dateKey] ?: 0).coerceIn(0, 172_800),
                    focusIntendedSeconds = (focusIntendedByDate[entry.dateKey] ?: 0).coerceIn(0, 172_800),
                    totalAppOpens = (opensByDate[entry.dateKey] ?: 0).coerceIn(0, 50_000)
                )
                val docRef = dailyColl.document(entry.dateKey)
                if (entry.dateKey in existingDailyIds) {
                    batch.update(docRef, dailyDoc.toUpdateMap())
                } else {
                    batch.set(docRef, dailyDoc.toCreateMap(uid))
                }
                docWriteCount++
            }

            for (routine in validRoutines) {
                val cloudRoutine = RoutineCloudDoc.fromLocal(routine, uid)
                val docRef = routinesColl.document(cloudRoutine.id)
                if (cloudRoutine.id in existingRoutineIds) {
                    batch.update(docRef, cloudRoutine.toUpdateMap())
                } else {
                    batch.set(docRef, cloudRoutine.toCreateMap(uid))
                }
                docWriteCount++
            }

            for (session in validSessions) {
                val cloudSession = FocusSessionCloudDoc.fromLocal(session, uid)
                val docRef = sessionsColl.document(cloudSession.id)
                if (cloudSession.id in existingSessionIds) {
                    batch.update(docRef, cloudSession.toUpdateMap())
                } else {
                    batch.set(docRef, cloudSession.toCreateMap(uid))
                }
                docWriteCount++
            }

            batch.commit().await()
            Result.success(docWriteCount)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.WRITE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun restoreUserSnapshot(): Result<CloudRestorePayload> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        val path = "users/$uid"
        return try {
            val userRef = firestore.collection("users").document(uid)
            val profileSnap = userRef.get().await()
            val profile = profileSnap.toObject(
                UserCloudProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )

            val dailySnaps = userRef.collection("daily_screen_time").get().await()
            val dailyEntries = dailySnaps.documents.mapNotNull { doc ->
                doc.toObject(
                    DailyScreenTimeCloudDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )?.toLocalEntry()
            }

            val routineSnaps = userRef.collection("routines").get().await()
            val routines = routineSnaps.documents.mapNotNull { doc ->
                doc.toObject(
                    RoutineCloudDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )?.toLocalRoutine()
            }

            val sessionSnaps = userRef.collection("focus_sessions").get().await()
            val focusSessions = sessionSnaps.documents.mapNotNull { doc ->
                doc.toObject(
                    FocusSessionCloudDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )?.toLocalEntry()
            }

            Result.success(
                CloudRestorePayload(
                    profile = profile,
                    dailyEntries = dailyEntries,
                    routines = routines,
                    focusSessions = focusSessions
                )
            )
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.GET, path, auth)
            Result.failure(e)
        }
    }

    companion object {
        fun createOrNull(context: Context): CloudBackupRepository? {
            return try {
                if (FirebaseApp.getApps(context).isEmpty()) {
                    FirebaseApp.initializeApp(context)
                }
                val dbIdRes = context.resources.getIdentifier(
                    "firestore_database_id",
                    "string",
                    context.packageName
                )
                val dbId = if (dbIdRes != 0) context.getString(dbIdRes).trim() else ""
                if (dbId.isEmpty()) return null
                val firestore = FirebaseFirestore.getInstance(dbId)
                val auth = FirebaseAuth.getInstance()
                CloudBackupRepository(firestore, auth)
            } catch (_: Exception) {
                null
            }
        }
    }
}

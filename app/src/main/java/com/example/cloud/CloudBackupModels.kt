package com.example.cloud

import androidx.annotation.Keep
import com.example.model.DailyDeviceScreenTimeEntry
import com.example.model.Routine
import com.example.model.RoutineCategory
import com.example.model.RoutineDifficulty
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class UserCloudProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String? = null,
    val email: String? = null,
    val weeklyBudgetMinutes: Int = 1680,
    val alertAt80Percent: Boolean = true,
    val alertAt100Percent: Boolean = true,
    val dailyFocusGoalMinutes: Int = 30,
    val careerPoints: Int = 0,
    val currentStreakDays: Int = 0,
    val lastSyncedDevice: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(authenticatedUid: String): Map<String, Any> = mapOf(
        "userId" to authenticatedUid,
        "displayName" to displayName?.trim()?.take(120)?.takeIf { it.isNotEmpty() },
        "email" to email?.trim()?.take(200)?.takeIf { it.isNotEmpty() },
        "weeklyBudgetMinutes" to weeklyBudgetMinutes.coerceIn(60, 10080),
        "alertAt80Percent" to alertAt80Percent,
        "alertAt100Percent" to alertAt100Percent,
        "dailyFocusGoalMinutes" to dailyFocusGoalMinutes.coerceIn(5, 720),
        "careerPoints" to careerPoints.coerceIn(0, 10_000_000),
        "currentStreakDays" to currentStreakDays.coerceIn(0, 36_500),
        "lastSyncedDevice" to lastSyncedDevice?.trim()?.take(120)?.takeIf { it.isNotEmpty() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "displayName" to displayName?.trim()?.take(120)?.takeIf { it.isNotEmpty() },
        "email" to email?.trim()?.take(200)?.takeIf { it.isNotEmpty() },
        "weeklyBudgetMinutes" to weeklyBudgetMinutes.coerceIn(60, 10080),
        "alertAt80Percent" to alertAt80Percent,
        "alertAt100Percent" to alertAt100Percent,
        "dailyFocusGoalMinutes" to dailyFocusGoalMinutes.coerceIn(5, 720),
        "careerPoints" to careerPoints.coerceIn(0, 10_000_000),
        "currentStreakDays" to currentStreakDays.coerceIn(0, 36_500),
        "lastSyncedDevice" to lastSyncedDevice?.trim()?.take(120)?.takeIf { it.isNotEmpty() },
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class DailyScreenTimeCloudDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val totalScreenTimeSeconds: Int = 0,
    val focusActualSeconds: Int = 0,
    val focusIntendedSeconds: Int = 0,
    val totalAppOpens: Int = 0,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(authenticatedUid: String): Map<String, Any> = mapOf(
        "userId" to authenticatedUid,
        "dateKey" to dateKey,
        "totalScreenTimeSeconds" to totalScreenTimeSeconds.coerceIn(0, 172_800),
        "focusActualSeconds" to focusActualSeconds.coerceIn(0, 172_800),
        "focusIntendedSeconds" to focusIntendedSeconds.coerceIn(0, 172_800),
        "totalAppOpens" to totalAppOpens.coerceIn(0, 50_000),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "totalScreenTimeSeconds" to totalScreenTimeSeconds.coerceIn(0, 172_800),
        "focusActualSeconds" to focusActualSeconds.coerceIn(0, 172_800),
        "focusIntendedSeconds" to focusIntendedSeconds.coerceIn(0, 172_800),
        "totalAppOpens" to totalAppOpens.coerceIn(0, 50_000),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toLocalEntry(): DailyDeviceScreenTimeEntry? {
        if (!DATE_KEY_REGEX.matches(dateKey)) return null
        val timestamp = try {
            java.time.LocalDate.parse(dateKey)
                .atStartOfDay(java.time.ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        } catch (_: Exception) {
            System.currentTimeMillis()
        }
        return DailyDeviceScreenTimeEntry(
            dateKey = dateKey,
            timestampMillis = timestamp,
            totalScreenTimeSeconds = totalScreenTimeSeconds.coerceAtLeast(0)
        )
    }

    companion object {
        val DATE_KEY_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
    }
}

@Keep
@IgnoreExtraProperties
data class RoutineCloudDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = RoutineCategory.DEEP_WORK.name,
    val difficulty: String = RoutineDifficulty.BALANCED.name,
    val enabled: Boolean = true,
    val startHour: Int = 9,
    val startMinute: Int = 0,
    val endHour: Int = 17,
    val endMinute: Int = 0,
    val daysOfWeek: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7),
    val blockedAppPackages: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(authenticatedUid: String): Map<String, Any> = mapOf(
        "userId" to authenticatedUid,
        "name" to name.trim().ifEmpty { "Focus Block" }.take(80),
        "category" to category.take(40),
        "difficulty" to difficulty.take(30),
        "enabled" to enabled,
        "startHour" to startHour.coerceIn(0, 23),
        "startMinute" to startMinute.coerceIn(0, 59),
        "endHour" to endHour.coerceIn(0, 23),
        "endMinute" to endMinute.coerceIn(0, 59),
        "daysOfWeek" to daysOfWeek.filter { it in 1..7 }.distinct().sorted().take(7),
        "blockedAppPackages" to blockedAppPackages.filter { it.isNotBlank() }.distinct().sorted().take(150),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "name" to name.trim().ifEmpty { "Focus Block" }.take(80),
        "category" to category.take(40),
        "difficulty" to difficulty.take(30),
        "enabled" to enabled,
        "startHour" to startHour.coerceIn(0, 23),
        "startMinute" to startMinute.coerceIn(0, 59),
        "endHour" to endHour.coerceIn(0, 23),
        "endMinute" to endMinute.coerceIn(0, 59),
        "daysOfWeek" to daysOfWeek.filter { it in 1..7 }.distinct().sorted().take(7),
        "blockedAppPackages" to blockedAppPackages.filter { it.isNotBlank() }.distinct().sorted().take(150),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toLocalRoutine(): Routine {
        val parsedCat = RoutineCategory.values().firstOrNull { it.name == category }
            ?: RoutineCategory.DEEP_WORK
        val parsedDiff = RoutineDifficulty.values().firstOrNull { it.name == difficulty }
            ?: RoutineDifficulty.BALANCED
        val parsedDays = daysOfWeek.filter { it in 1..7 }.toSet()
            .ifEmpty { setOf(1, 2, 3, 4, 5, 6, 7) }
        return Routine(
            id = id.ifBlank { "R_${System.currentTimeMillis()}" },
            name = name.ifBlank { "Focus Block" },
            category = parsedCat,
            difficulty = parsedDiff,
            isEnabled = enabled,
            startHour = startHour.coerceIn(0, 23),
            startMinute = startMinute.coerceIn(0, 59),
            endHour = endHour.coerceIn(0, 23),
            endMinute = endMinute.coerceIn(0, 59),
            daysOfWeek = parsedDays,
            blockedAppPackageNames = blockedAppPackages.toSet()
        )
    }

    companion object {
        fun sanitizeId(rawId: String): String {
            val cleaned = rawId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
            return cleaned.ifEmpty { "R_DEFAULT" }
        }

        fun fromLocal(routine: Routine, userId: String): RoutineCloudDoc {
            return RoutineCloudDoc(
                id = sanitizeId(routine.id),
                userId = userId,
                name = routine.name.trim().ifEmpty { "Focus Block" }.take(80),
                category = routine.category.name,
                difficulty = routine.difficulty.name,
                enabled = routine.isEnabled,
                startHour = routine.startHour.coerceIn(0, 23),
                startMinute = routine.startMinute.coerceIn(0, 59),
                endHour = routine.endHour.coerceIn(0, 23),
                endMinute = routine.endMinute.coerceIn(0, 59),
                daysOfWeek = routine.daysOfWeek.filter { it in 1..7 }.sorted().take(7),
                blockedAppPackages = routine.blockedAppPackageNames.sorted().take(150)
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class FocusSessionCloudDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val startedAtMillis: Long = 0L,
    val endedAtMillis: Long = 0L,
    val intendedDurationSeconds: Int = 1500,
    val actualDurationSeconds: Int = 0,
    val modeTitle: String = "Pomodoro",
    val lockdownMode: Boolean = true,
    val completedNaturally: Boolean = true,
    val earnedPoints: Int = 0,
    val sourceDevice: String = "Phone",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(authenticatedUid: String): Map<String, Any> = mapOf(
        "userId" to authenticatedUid,
        "startedAtMillis" to startedAtMillis.coerceAtLeast(0L),
        "endedAtMillis" to endedAtMillis.coerceAtLeast(0L),
        "intendedDurationSeconds" to intendedDurationSeconds.coerceIn(1, 86_400),
        "actualDurationSeconds" to actualDurationSeconds.coerceIn(0, 86_400),
        "modeTitle" to modeTitle.trim().ifEmpty { "Pomodoro" }.take(60),
        "lockdownMode" to lockdownMode,
        "completedNaturally" to completedNaturally,
        "earnedPoints" to earnedPoints.coerceIn(0, 100_000),
        "sourceDevice" to sourceDevice.trim().ifEmpty { "Phone" }.take(60),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "startedAtMillis" to startedAtMillis.coerceAtLeast(0L),
        "endedAtMillis" to endedAtMillis.coerceAtLeast(0L),
        "intendedDurationSeconds" to intendedDurationSeconds.coerceIn(1, 86_400),
        "actualDurationSeconds" to actualDurationSeconds.coerceIn(0, 86_400),
        "modeTitle" to modeTitle.trim().ifEmpty { "Pomodoro" }.take(60),
        "lockdownMode" to lockdownMode,
        "completedNaturally" to completedNaturally,
        "earnedPoints" to earnedPoints.coerceIn(0, 100_000),
        "sourceDevice" to sourceDevice.trim().ifEmpty { "Phone" }.take(60),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toLocalEntry(): com.example.model.FocusTimerHistoryEntry? {
        if (endedAtMillis <= 0L) return null
        val resolvedStart = if (startedAtMillis > 0L) startedAtMillis else endedAtMillis
        val resolvedMode = if (sourceDevice.equals("Watch", ignoreCase = true) &&
            !modeTitle.contains("Watch", ignoreCase = true)
        ) {
            "$modeTitle (Watch)"
        } else {
            modeTitle.ifBlank { "Pomodoro" }
        }
        return com.example.model.FocusTimerHistoryEntry(
            id = id.ifBlank { "CFH_${endedAtMillis}" },
            startedAtMillis = resolvedStart,
            endedAtMillis = endedAtMillis,
            intendedDurationSeconds = intendedDurationSeconds.coerceAtLeast(1),
            actualDurationSeconds = actualDurationSeconds.coerceAtLeast(0),
            modeTitle = resolvedMode,
            isLockdownMode = lockdownMode,
            completedNaturally = completedNaturally,
            earnedPoints = earnedPoints.coerceAtLeast(0)
        )
    }

    companion object {
        fun sanitizeId(rawId: String): String {
            val cleaned = rawId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
            return cleaned.ifEmpty { "FH_${System.currentTimeMillis()}" }
        }

        fun fromLocal(entry: com.example.model.FocusTimerHistoryEntry, userId: String): FocusSessionCloudDoc {
            val isWatch = entry.modeTitle.contains("Watch", ignoreCase = true) || entry.id.startsWith("WFH_")
            return FocusSessionCloudDoc(
                id = sanitizeId(entry.id),
                userId = userId,
                startedAtMillis = entry.startedAtMillis.coerceAtLeast(0L),
                endedAtMillis = entry.endedAtMillis.coerceAtLeast(0L),
                intendedDurationSeconds = entry.intendedDurationSeconds.coerceIn(1, 86_400),
                actualDurationSeconds = entry.actualDurationSeconds.coerceIn(0, 86_400),
                modeTitle = entry.modeTitle.trim().ifEmpty { "Pomodoro" }.take(60),
                lockdownMode = entry.isLockdownMode,
                completedNaturally = entry.completedNaturally,
                earnedPoints = entry.earnedPoints.coerceIn(0, 100_000),
                sourceDevice = if (isWatch) "Watch" else "Phone"
            )
        }
    }
}

data class CloudRestorePayload(
    val profile: UserCloudProfile?,
    val dailyEntries: List<DailyDeviceScreenTimeEntry>,
    val routines: List<Routine>,
    val focusSessions: List<com.example.model.FocusTimerHistoryEntry> = emptyList()
)

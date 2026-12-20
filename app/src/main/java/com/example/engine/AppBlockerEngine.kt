package com.example.engine

import com.example.model.AppItem
import com.example.model.FocusSession
import com.example.model.Routine
import java.util.Calendar

data class BlockDecision(
    val shouldBlock: Boolean,
    val reason: String,
    val sourceRoutineName: String? = null,
    val isStrictLock: Boolean = false
)

object RoutineScheduleEvaluator {
    fun isRoutineActiveNow(routine: Routine, calendar: Calendar = Calendar.getInstance()): Boolean {
        if (!routine.isEnabled) return false

        // Calendar.DAY_OF_WEEK: Sunday=1, Monday=2 ... Saturday=7
        val rawDay = calendar.get(Calendar.DAY_OF_WEEK)
        val isoDay = if (rawDay == Calendar.SUNDAY) 7 else rawDay - 1
        if (!routine.daysOfWeek.contains(isoDay)) return false

        val currentHour = calendar.get(Calendar.HOUR_OF_DAY)
        val currentMinute = calendar.get(Calendar.MINUTE)
        val currentTotalMinutes = currentHour * 60 + currentMinute

        val startTotalMinutes = routine.startHour * 60 + routine.startMinute
        val endTotalMinutes = routine.endHour * 60 + routine.endMinute

        return if (startTotalMinutes <= endTotalMinutes) {
            currentTotalMinutes in startTotalMinutes..endTotalMinutes
        } else {
            // Overnight window (e.g. 22:00 - 06:00)
            currentTotalMinutes >= startTotalMinutes || currentTotalMinutes <= endTotalMinutes
        }
    }
}

object AppBlockerEngine {
    fun evaluate(
        app: AppItem,
        session: FocusSession,
        routines: List<Routine>,
        isSnoozed: Boolean,
        isUnlockBypassed: Boolean = false
    ): BlockDecision {
        if (isUnlockBypassed && !app.isBlocked) {
            return BlockDecision(shouldBlock = false, reason = "Unlocked via study or emergency override")
        }

        if (isSnoozed) {
            return BlockDecision(shouldBlock = false, reason = "App is temporarily snoozed")
        }

        if (session.isRunning) {
            if (app.isDistracting || app.isBlocked) {
                return BlockDecision(
                    shouldBlock = true,
                    reason = "Active focus session in progress",
                    isStrictLock = session.isDeepFocus
                )
            }
        }

        for (routine in routines) {
            if (RoutineScheduleEvaluator.isRoutineActiveNow(routine)) {
                if (routine.blockedAppPackageNames.contains(app.packageName)) {
                    return BlockDecision(
                        shouldBlock = true,
                        reason = "Scheduled focus block: ${routine.name}",
                        sourceRoutineName = routine.name,
                        isStrictLock = routine.difficulty.strictLock
                    )
                }
            }
        }

        if (app.isLimitExceeded) {
            return BlockDecision(
                shouldBlock = true,
                reason = "Daily limit of ${app.dailyLimitMinutes}m exceeded",
                isStrictLock = false
            )
        }

        if (app.isBlocked) {
            return BlockDecision(
                shouldBlock = true,
                reason = "Blocked by your App Shield rules",
                isStrictLock = false
            )
        }

        return BlockDecision(shouldBlock = false, reason = "Allowed")
    }
}

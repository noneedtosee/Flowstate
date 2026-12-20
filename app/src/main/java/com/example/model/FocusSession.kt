package com.example.model

enum class SessionMode(val title: String, val description: String) {
    POMODORO("Pomodoro", "25 minutes of high focus followed by 5 minutes rest."),
    DEEP_WORK("Deep Work", "Extended 45-60 min uninterrupted focus session."),
    QUICK_RESET("Quick Reset", "15 minutes to break doom-scrolling habits."),
    CUSTOM("Custom", "Tailored distraction-free block.")
}

data class FocusSession(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val mode: SessionMode = SessionMode.DEEP_WORK,
    val durationMinutes: Int = 25,
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val isDeepFocus: Boolean = true,
    val isLockdownMode: Boolean = true,
    val releaseLockdownOnCall: Boolean = true,
    val lockdownReleasedForCall: Boolean = false,
    val releaseLockdownOnWhatsApp: Boolean = true,
    val lockdownReleasedForWhatsApp: Boolean = false,
    val lockdownStudyPackage: String? = null,
    val isLockdownCompleted: Boolean = false,
    val startedAtMillis: Long = 0L,
    val stintEndTimeMillis: Long = 0L,
    val lastEarnedPoints: Int = 0,
    val distractionsBlockedCount: Int = 0,
    val sessionName: String = "Deep Work Session",
    val emergencySnoozePassesRemaining: Int = DEFAULT_DAILY_BREAK_PASSES
) {
    val progress: Float
        get() = if (totalSeconds <= 0) 0f
        else ((totalSeconds - remainingSeconds).toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)

    val formattedRemaining: String
        get() {
            val safeSeconds = remainingSeconds.coerceAtLeast(0)
            val mins = safeSeconds / 60
            val secs = safeSeconds % 60
            return String.format("%02d:%02d", mins, secs)
        }
}

package com.example.model

enum class ShieldPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val distractingLimitMinutes: Int,
    val blockedCategories: Set<AppCategory>
) {
    CUSTOM(
        id = "CUSTOM",
        title = "Custom",
        subtitle = "Your personal app toggles & limits",
        distractingLimitMinutes = 30,
        blockedCategories = emptySet()
    ),
    STUDY(
        id = "STUDY",
        title = "Study",
        subtitle = "Blocks Social, Video & Games (15m limit)",
        distractingLimitMinutes = 15,
        blockedCategories = setOf(AppCategory.SOCIAL, AppCategory.ENTERTAINMENT, AppCategory.GAMES)
    ),
    SCHOOL(
        id = "SCHOOL",
        title = "School Mode",
        subtitle = "Strict school-hours shield (10m limit)",
        distractingLimitMinutes = 10,
        blockedCategories = setOf(AppCategory.SOCIAL, AppCategory.ENTERTAINMENT, AppCategory.GAMES)
    ),
    SOCIAL_DETOX(
        id = "SOCIAL_DETOX",
        title = "Social Detox",
        subtitle = "Shields Social & Feeds (20m limit)",
        distractingLimitMinutes = 20,
        blockedCategories = setOf(AppCategory.SOCIAL, AppCategory.ENTERTAINMENT)
    );

    companion object {
        fun fromId(rawId: String?): ShieldPreset {
            return values().firstOrNull { it.id == rawId } ?: CUSTOM
        }
    }
}

object ShieldPolicyRules {
    const val BASE_BREATHING_SECONDS = 15
    const val REPEAT_PAUSE_STEP_SECONDS = 10
    const val MAX_BREATHING_SECONDS = 45
    const val POST_BREAK_COOLDOWN_MS = 120_000L
    const val TEMPTATION_RESIST_BONUS_POINTS = 15
    const val DAILY_LIMIT_WARNING_RATIO = 0.80f

    fun requiredBreathingSecondsForApp(unlocksTodayForApp: Int): Int {
        val safeCount = unlocksTodayForApp.coerceAtLeast(0)
        return (BASE_BREATHING_SECONDS + safeCount * REPEAT_PAUSE_STEP_SECONDS)
            .coerceAtMost(MAX_BREATHING_SECONDS)
    }

    fun formatRemainingClock(remainingMillis: Long): String {
        val totalSeconds = ((remainingMillis.coerceAtLeast(0L) + 999L) / 1000L).toInt()
        val mins = totalSeconds / 60
        val secs = totalSeconds % 60
        return String.format(java.util.Locale.getDefault(), "%02d:%02d", mins, secs)
    }
}

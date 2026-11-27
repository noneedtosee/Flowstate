package com.example.model

enum class RoutineCategory(val displayName: String) {
    DEEP_WORK("Deep Work"),
    BEDTIME("Sleep & Rest"),
    MORNING_FOCUS("Morning Focus"),
    WEEKEND_DETOX("Social Detox")
}

enum class RoutineDifficulty(val displayName: String, val strictLock: Boolean) {
    BALANCED("Balanced", false),
    STRICT("Strict Lock", true)
}

data class Routine(
    val id: String,
    val name: String,
    val category: RoutineCategory,
    val difficulty: RoutineDifficulty = RoutineDifficulty.BALANCED,
    val isEnabled: Boolean = true,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val daysOfWeek: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7), // 1 = Monday ... 7 = Sunday
    val blockedAppPackageNames: Set<String> = emptySet(),
    val isCurrentlyActive: Boolean = false
) {
    val formattedTimeRange: String
        get() {
            val startFormatted = String.format("%02d:%02d", startHour, startMinute)
            val endFormatted = String.format("%02d:%02d", endHour, endMinute)
            return "$startFormatted - $endFormatted"
        }
}

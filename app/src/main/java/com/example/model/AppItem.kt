package com.example.model

enum class AppCategory(val displayName: String) {
    SOCIAL("Social"),
    ENTERTAINMENT("Entertainment"),
    GAMES("Games"),
    PRODUCTIVITY("Productivity"),
    UTILITY("Utility")
}

data class AppItem(
    val packageName: String,
    val appName: String,
    val category: AppCategory = AppCategory.SOCIAL,
    val usageMinutesToday: Int = 0,
    val dailyLimitMinutes: Int = 30,
    val isBlocked: Boolean = false,
    val isDistracting: Boolean = true,
    val isSystemApp: Boolean = false,
    val iconResId: Int? = null
) {
    val usageHoursFraction: Float
        get() = usageMinutesToday / 60f

    val isLimitExceeded: Boolean
        get() = dailyLimitMinutes > 0 && usageMinutesToday >= dailyLimitMinutes

    val isApproachingLimit: Boolean
        get() = dailyLimitMinutes > 0 && !isLimitExceeded && limitProgress >= 0.80f

    val limitProgress: Float
        get() = if (dailyLimitMinutes <= 0) 0f
        else (usageMinutesToday.toFloat() / dailyLimitMinutes.toFloat()).coerceIn(0f, 1f)
}

data class DailyScreenTimeStats(
    val totalScreenTimeMinutes: Int = 135,
    val savedTimeMinutes: Int = 225,
    val focusScore: Int = 88,
    val pickupsToday: Int = 42,
    val firstPickupTime: String = "07:15 AM"
) {
    val totalScreenTimeFormatted: String
        get() = "${totalScreenTimeMinutes / 60}h ${totalScreenTimeMinutes % 60}m"

    val savedTimeFormatted: String
        get() = "+${savedTimeMinutes / 60}h ${savedTimeMinutes % 60}m"
}

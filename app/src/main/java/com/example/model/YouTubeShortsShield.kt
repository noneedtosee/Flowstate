package com.example.model

const val YOUTUBE_PACKAGE_NAME = "com.google.android.youtube"
const val DEFAULT_DAILY_SCROLL_PASSES = 6
const val SCROLL_PASS_MIN_MINUTES = 1
const val SCROLL_PASS_MAX_MINUTES = 20
const val DEFAULT_SCROLL_PASS_MINUTES = 3
val SCROLL_PASS_PRESET_MINUTES = listOf(1, 3, 5, 10, 15, 20)

const val DAY_PASS_SHORTS_RESUME_GRACE_MS = 2_500L
const val DAY_PASS_SHORTS_MAX_AUTO_BACKS = 2

val SCROLL_GATE_PRESET_REASONS = listOf(
    "Checking a specific link",
    "Quick break",
    "Educational clip",
    "Other"
)

/**
 * Full-screen YouTube Shorts player resource IDs (suffixes matched after ":id/").
 * Deliberately excludes home-feed Shorts shelf containers so normal browsing
 * never triggers false Scroll Gate popups.
 */
val YOUTUBE_SHORTS_PLAYER_VIEW_IDS = setOf(
    "reel_recycler",
    "reel_player_page_container",
    "reel_player_overlay",
    "reel_player_view",
    "shorts_player_container",
    "reel_watch_fragment_root",
    "reel_playback_view"
)

/**
 * Secondary player-only markers paired with a selected "Shorts" tab check,
 * keeping detection resilient if YouTube renames the primary root ID.
 */
val YOUTUBE_SHORTS_SECONDARY_MARKER_IDS = setOf(
    "reel_progress_bar",
    "reel_player_underlay",
    "reel_time_bar",
    "reel_dyn_share_button",
    "reel_player_header"
)

enum class ShortsResumeAction {
    AUTO_BACK,
    SHOW_SCROLL_GATE
}

data class YouTubeShortsState(
    /** Blocked by default when the app is downloaded. */
    val isEnabled: Boolean = true,
    val scrollPassesRemaining: Int = DEFAULT_DAILY_SCROLL_PASSES,
    val unlockExpiryMillis: Long = 0L,
    val unlockDurationMillis: Long = 0L,
    val lastResetDateKey: String = currentLocalDateKey()
) {
    fun isUnlockedAt(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return unlockExpiryMillis > nowMillis
    }

    fun remainingUnlockMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        return (unlockExpiryMillis - nowMillis).coerceAtLeast(0L)
    }
}

/**
 * Pure, unit-testable detector for whether inspected YouTube accessibility signals
 * represent the actual full-screen Shorts player (not a Shorts shelf on the Home feed).
 */
fun isYouTubeShortsPlayerSignals(
    viewIdResourceNames: Collection<String>,
    isShortsTabSelected: Boolean = false
): Boolean {
    if (viewIdResourceNames.isEmpty()) return false
    var hasSecondaryMarker = false
    for (rawId in viewIdResourceNames) {
        val normalized = rawId.substringAfter(":id/", rawId).lowercase()
        if (normalized in YOUTUBE_SHORTS_PLAYER_VIEW_IDS) {
            return true
        }
        if (normalized in YOUTUBE_SHORTS_SECONDARY_MARKER_IDS ||
            normalized.startsWith("reel_player_")
        ) {
            hasSecondaryMarker = true
        }
    }
    return isShortsTabSelected && hasSecondaryMarker
}

/**
 * Decides whether a detected YouTube Short immediately after a YouTube Day Pass unlock
 * should trigger loop-proof auto-back (Option 1) or display the Scroll Gate.
 */
fun evaluateShortsResumeAction(
    nowMillis: Long,
    dayPassUnlockAtMillis: Long,
    autoBackAttempts: Int
): ShortsResumeAction {
    val withinGraceWindow = dayPassUnlockAtMillis > 0L &&
        nowMillis >= dayPassUnlockAtMillis &&
        (nowMillis - dayPassUnlockAtMillis) <= DAY_PASS_SHORTS_RESUME_GRACE_MS
    return if (withinGraceWindow && autoBackAttempts < DAY_PASS_SHORTS_MAX_AUTO_BACKS) {
        ShortsResumeAction.AUTO_BACK
    } else {
        ShortsResumeAction.SHOW_SCROLL_GATE
    }
}

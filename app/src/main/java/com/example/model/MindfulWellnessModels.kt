package com.example.model

enum class IntentionMood(
    val displayName: String,
    val shortCode: String
) {
    LOCKED_IN("Locked In", "FOCUS"),
    CALM("Calm", "STEADY"),
    SCATTERED("Scattered", "RESET"),
    RECHARGED("Recharged", "FRESH")
}

data class DailyIntentionEntry(
    val dateKey: String = currentLocalDateKey(),
    val intentionText: String = "",
    val mood: IntentionMood = IntentionMood.CALM,
    val reflectionText: String = "",
    val updatedAtMillis: Long = 0L
) {
    val hasIntention: Boolean
        get() = intentionText.isNotBlank()

    val hasReflection: Boolean
        get() = reflectionText.isNotBlank()
}

enum class BreathPattern(
    val title: String,
    val subtitle: String,
    val cadenceLabel: String,
    val inhaleSeconds: Int,
    val holdInSeconds: Int,
    val exhaleSeconds: Int,
    val holdOutSeconds: Int
) {
    BOX_4_4_4_4(
        title = "Box 4-4-4-4",
        subtitle = "Steady focus",
        cadenceLabel = "4s • 4s • 4s • 4s",
        inhaleSeconds = 4,
        holdInSeconds = 4,
        exhaleSeconds = 4,
        holdOutSeconds = 4
    ),
    CALM_4_7_8(
        title = "Calm 4-7-8",
        subtitle = "Nervous reset",
        cadenceLabel = "4s • 7s • 8s",
        inhaleSeconds = 4,
        holdInSeconds = 7,
        exhaleSeconds = 8,
        holdOutSeconds = 0
    );

    val cycleTotalSeconds: Int
        get() = inhaleSeconds + holdInSeconds + exhaleSeconds + holdOutSeconds
}

enum class BreathPhase(val label: String, val guidance: String) {
    READY("Ready", "Tap orb to begin"),
    INHALE("Inhale", "Draw air in slowly"),
    HOLD("Hold", "Soften your shoulders"),
    EXHALE("Exhale", "Release tension smoothly"),
    REST("Hold Empty", "Rest before next cycle")
}

data class GuidedBreathState(
    val pattern: BreathPattern = BreathPattern.BOX_4_4_4_4,
    val isRunning: Boolean = false,
    val phase: BreathPhase = BreathPhase.READY,
    val phaseRemainingSeconds: Int = 0,
    val phaseProgress: Float = 0f,
    val completedCycles: Int = 0
)

enum class SoundscapeTrack(
    val title: String,
    val subtitle: String,
    val badge: String
) {
    MIDNIGHT_RAIN("Midnight Rain", "Soft filtered rainfall", "RAIN"),
    VELVET_BROWN("Velvet Brown", "Deep low-end masking", "BROWN"),
    ALPINE_BREEZE("Alpine Breeze", "Drifting mountain air", "WIND"),
    OBSIDIAN_DRONE("Obsidian Drone", "Warm harmonic chord", "DRONE")
}

data class AmbientSoundscapeState(
    val selectedTrack: SoundscapeTrack = SoundscapeTrack.MIDNIGHT_RAIN,
    val isPlaying: Boolean = false,
    val volume: Float = 0.55f,
    val syncWithFocusSession: Boolean = true
)

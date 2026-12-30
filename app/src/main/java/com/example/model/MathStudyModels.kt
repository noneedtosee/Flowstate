package com.example.model

data class MathPracticeQuestion(
    val id: String,
    val bankName: String,
    val chapter: String,
    val originalNumber: Int,
    val questionText: String,
    val pdfProcess: String,
    val expectedAnswer: String
)

data class MathVerificationResult(
    val isVerified: Boolean,
    val matchesAssignedQuestion: Boolean,
    val stepsSummary: String,
    val feedbackMessage: String,
    val hintForNextTry: String = ""
)

sealed interface MathVerificationUiState {
    data object Idle : MathVerificationUiState
    data object Analyzing : MathVerificationUiState
    data class Verified(
        val stepsSummary: String,
        val feedbackMessage: String
    ) : MathVerificationUiState
    data class NeedsRevision(
        val feedbackMessage: String,
        val hint: String,
        val matchesQuestion: Boolean
    ) : MathVerificationUiState
    data class Error(val message: String) : MathVerificationUiState
}

data class ShieldStudyChallengeState(
    val targetApp: AppItem,
    val currentQuestion: MathPracticeQuestion,
    val attachedPhotoUris: List<String> = emptyList(),
    val verificationState: MathVerificationUiState = MathVerificationUiState.Idle,
    val solvedTotalCount: Int = 0,
    val totalBankQuestions: Int = 200,
    val emergencyOverridesRemainingToday: Int = DEFAULT_DAILY_EMERGENCY_OVERRIDES,
    val maxDailyEmergencyOverrides: Int = DEFAULT_DAILY_EMERGENCY_OVERRIDES,
    val dailyBreakPassesRemaining: Int = DEFAULT_DAILY_BREAK_PASSES,
    val isYouTubeShortsTarget: Boolean = false
)

const val DEFAULT_DAILY_EMERGENCY_OVERRIDES = 5
const val MATH_STUDY_SOLVE_BONUS_POINTS = 20
const val MAX_MATH_PHOTOS_PER_SUBMISSION = 3

val EMERGENCY_OVERRIDE_PRESET_REASONS = listOf(
    "Urgent OTP / Banking",
    "Family / Medical Emergency",
    "Important School / Exam Notice",
    "Critical Work / Transit"
)

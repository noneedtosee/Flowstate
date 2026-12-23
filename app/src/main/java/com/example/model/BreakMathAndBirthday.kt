package com.example.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Calendar
import java.util.Locale
import kotlin.random.Random

const val BIRTHDAY_BONUS_POINTS = 1000
private const val MIN_BIRTH_YEAR = 1900

data class BreakMathQuestion(
    val id: String,
    val prompt: String,
    val answer: Int,
    val difficultyLabel: String
)

/**
 * Duration-scaled math question count for Day Pass timed breaks:
 * - Short breaks (1..5 min): 1 quick question
 * - Medium breaks (6..15 min): 2 questions
 * - Long breaks (16+ min): 3 questions
 */
fun requiredBreakMathQuestions(minutes: Int): Int = when {
    minutes <= 5 -> 1
    minutes <= 15 -> 2
    else -> 3
}

/**
 * Generates deterministic, offline mental-math questions scaled to break duration.
 * Never depends on network or camera AI so timed breaks work reliably everywhere.
 */
fun generateBreakMathQuestion(
    minutes: Int,
    questionIndex: Int = 0,
    excludePrompt: String? = null,
    random: Random = Random.Default
): BreakMathQuestion {
    var attempts = 0
    while (attempts < 12) {
        val candidate = buildBreakMathCandidate(minutes, questionIndex, random)
        if (excludePrompt == null || candidate.prompt != excludePrompt || attempts == 11) {
            return candidate
        }
        attempts++
    }
    return buildBreakMathCandidate(minutes, questionIndex, random)
}

private fun buildBreakMathCandidate(
    minutes: Int,
    questionIndex: Int,
    random: Random
): BreakMathQuestion {
    val tier = when {
        minutes <= 5 -> 0
        minutes <= 15 -> 1
        else -> 2
    }
    val id = "BM_${tier}_${questionIndex}_${random.nextInt(10000, 99999)}"
    return when (tier) {
        0 -> {
            // Quick single-step arithmetic
            when (random.nextInt(3)) {
                0 -> {
                    val a = random.nextInt(12, 49)
                    val b = random.nextInt(11, 39)
                    BreakMathQuestion(id, "$a + $b = ?", a + b, "Quick")
                }
                1 -> {
                    val a = random.nextInt(35, 89)
                    val b = random.nextInt(12, a - 10)
                    BreakMathQuestion(id, "$a − $b = ?", a - b, "Quick")
                }
                else -> {
                    val a = random.nextInt(4, 13)
                    val b = random.nextInt(3, 10)
                    BreakMathQuestion(id, "$a × $b = ?", a * b, "Quick")
                }
            }
        }
        1 -> {
            // Medium two-digit / multiplication
            when (random.nextInt(3)) {
                0 -> {
                    val a = random.nextInt(11, 20)
                    val b = random.nextInt(4, 9)
                    BreakMathQuestion(id, "$a × $b = ?", a * b, "Medium")
                }
                1 -> {
                    val a = random.nextInt(48, 125)
                    val b = random.nextInt(24, 79)
                    BreakMathQuestion(id, "$a + $b = ?", a + b, "Medium")
                }
                else -> {
                    val a = random.nextInt(95, 190)
                    val b = random.nextInt(28, 85)
                    BreakMathQuestion(id, "$a − $b = ?", a - b, "Medium")
                }
            }
        }
        else -> {
            // Longer break: gentle two-step order-of-operations
            when (random.nextInt(3)) {
                0 -> {
                    val a = random.nextInt(6, 15)
                    val b = random.nextInt(4, 9)
                    val c = random.nextInt(5, 21)
                    BreakMathQuestion(id, "$a × $b + $c = ?", a * b + c, "Focus")
                }
                1 -> {
                    val a = random.nextInt(12, 22)
                    val b = random.nextInt(5, 9)
                    val c = random.nextInt(7, 25)
                    BreakMathQuestion(id, "$a × $b − $c = ?", a * b - c, "Focus")
                }
                else -> {
                    val a = random.nextInt(4, 12)
                    val b = random.nextInt(12, 29)
                    val c = random.nextInt(8, 25)
                    BreakMathQuestion(id, "($b + $c) × $a = ?", (b + c) * a, "Focus")
                }
            }
        }
    }
}

/**
 * Parses and validates an ISO birth date (`YYYY-MM-DD`). Rejects future dates and years < 1900.
 */
fun parseBirthDateIso(
    iso: String,
    today: LocalDate = LocalDate.now()
): LocalDate? {
    val trimmed = iso.trim()
    if (trimmed.isEmpty()) return null
    return try {
        val parsed = LocalDate.parse(trimmed, DateTimeFormatter.ISO_LOCAL_DATE)
        if (parsed.year < MIN_BIRTH_YEAR || parsed.isAfter(today)) null else parsed
    } catch (_: DateTimeParseException) {
        null
    }
}

fun epochMillisToBirthDateIso(utcMillis: Long): String {
    return Instant.ofEpochMilli(utcMillis)
        .atZone(ZoneId.of("UTC"))
        .toLocalDate()
        .format(DateTimeFormatter.ISO_LOCAL_DATE)
}

fun formatBirthDateDisplay(iso: String): String {
    val date = parseBirthDateIso(iso) ?: return "Not set"
    return date.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))
}

/**
 * Leap-year safe birthday check: Feb 29 birthdays celebrate on Feb 28 in non-leap years.
 */
fun isBirthdayToday(
    birthDateIso: String,
    today: LocalDate = LocalDate.now()
): Boolean {
    val birthDate = parseBirthDateIso(birthDateIso, today) ?: return false
    val targetMonth = birthDate.monthValue
    val targetDay = if (targetMonth == 2 && birthDate.dayOfMonth == 29 && !today.isLeapYear) {
        28
    } else {
        birthDate.dayOfMonth
    }
    return today.monthValue == targetMonth && today.dayOfMonth == targetDay
}

fun nextBirthdayCheckTriggerMillis(nowMillis: Long = System.currentTimeMillis()): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 9)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        if (timeInMillis <= nowMillis) {
            add(Calendar.DAY_OF_YEAR, 1)
        }
    }
    return cal.timeInMillis
}

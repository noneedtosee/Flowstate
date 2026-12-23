package com.example

import android.app.Application
import android.content.Context
import com.example.data.OpalRepository
import com.example.model.BIRTHDAY_BONUS_POINTS
import com.example.model.FocusTier
import com.example.model.generateBreakMathQuestion
import com.example.model.isBirthdayToday
import com.example.model.parseBirthDateIso
import com.example.model.requiredBreakMathQuestions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDate
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class BreakMathAndBirthdayTest {

    @Test
    fun durationScaling_matchesShortMediumLongTiers() {
        assertEquals(1, requiredBreakMathQuestions(1))
        assertEquals(1, requiredBreakMathQuestions(5))
        assertEquals(2, requiredBreakMathQuestions(6))
        assertEquals(2, requiredBreakMathQuestions(15))
        assertEquals(3, requiredBreakMathQuestions(16))
        assertEquals(3, requiredBreakMathQuestions(30))
        assertEquals(3, requiredBreakMathQuestions(60))
    }

    @Test
    fun generatedMathQuestions_haveAccurateAnswersAcrossAllTiers() {
        val rng = Random(42)
        listOf(2, 10, 30).forEach { minutes ->
            repeat(20) { idx ->
                val q = generateBreakMathQuestion(minutes, questionIndex = idx, random = rng)
                assertTrue("Prompt should end with = ?", q.prompt.endsWith("= ?"))
                val expected = evaluatePrompt(q.prompt)
                assertEquals("Prompt '${q.prompt}' mismatch", expected, q.answer)
            }
        }
    }

    @Test
    fun birthDateValidation_andLeapYearRules() {
        val today = LocalDate.of(2026, 6, 15)
        assertNull(parseBirthDateIso("2027-01-01", today))
        assertNull(parseBirthDateIso("1899-12-31", today))
        assertNull(parseBirthDateIso("invalid", today))
        assertNotNull(parseBirthDateIso("2012-06-15", today))

        assertTrue(isBirthdayToday("2000-02-29", LocalDate.of(2027, 2, 28)))
        assertFalse(isBirthdayToday("2000-02-29", LocalDate.of(2027, 3, 1)))
        assertTrue(isBirthdayToday("2000-02-29", LocalDate.of(2028, 2, 29)))
        assertFalse(isBirthdayToday("2000-02-29", LocalDate.of(2028, 2, 28)))
    }

    @Test
    fun birthdayBonus_neverUnlocksGem_whileEarnedPointsDoUnlockGem() {
        val app = RuntimeEnvironment.getApplication()
        app.getSharedPreferences("apex_focus_progress_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        val repo = OpalRepository.getInstance(app)

        val threshold = FocusTier.PRACTITIONER.thresholdPoints
        val cur = repo.focusProgress.value
        val deltaToEdge = (threshold - 1) - cur.careerPoints
        if (deltaToEdge > 0) {
            repo.awardFocusPoints(deltaToEdge, "Prep", "SESSION")
        }
        assertEquals(threshold - 1, repo.focusProgress.value.careerPoints)
        assertEquals(FocusTier.INITIATE, repo.focusProgress.value.currentTier)

        val today = LocalDate.of(2026, 6, 15)
        val saved = repo.saveBirthDate("2010-06-15", today = today)
        assertTrue("Any valid DOB (including student age) should save cleanly", saved)
        assertTrue("DOB should lock after saving", repo.isBirthDateLocked.value)

        // Birthday gift granted ONCE (+1,000), strictly isolated from careerPoints & gems
        val afterBday = repo.focusProgress.value
        assertEquals(BIRTHDAY_BONUS_POINTS, afterBday.birthdayBonusPoints)
        assertEquals(threshold - 1, afterBday.careerPoints)
        assertEquals(threshold - 1 + BIRTHDAY_BONUS_POINTS, afterBday.displayTotalPoints)
        assertEquals(FocusTier.INITIATE, afterBday.currentTier)
        assertEquals(today.year, repo.pendingBirthdayCelebrationYear.value)

        // Duplicate check in same year must NOT grant another +1,000
        assertFalse(repo.checkAndTriggerBirthday(today = today, sendNotificationIfMatched = false))
        assertEquals(BIRTHDAY_BONUS_POINTS, repo.focusProgress.value.birthdayBonusPoints)

        // Points earned through normal focus DO unlock the next gem tier immediately
        repo.awardFocusPoints(1, "Focus Block", "SESSION")
        assertEquals(threshold, repo.focusProgress.value.careerPoints)
        assertEquals(FocusTier.PRACTITIONER, repo.focusProgress.value.currentTier)

        // Dismiss celebration resets pending year cleanly
        repo.dismissBirthdayCelebration()
        assertEquals(0, repo.pendingBirthdayCelebrationYear.value)
    }

    @Test
    fun nonStudentMode_togglesAndPersistsIndependentlyOfDob() {
        val app = RuntimeEnvironment.getApplication()
        val repo = OpalRepository.getInstance(app)
        repo.setNonStudentMode(false)
        assertFalse(repo.isNonStudentMode.value)
        repo.setNonStudentMode(true)
        assertTrue(repo.isNonStudentMode.value)
        // Changing math mode must not clear or unlock the birthday bonus pool
        assertEquals(repo.focusProgress.value.currentTier, FocusTier.values().lastOrNull {
            repo.focusProgress.value.careerPoints >= it.thresholdPoints
        } ?: FocusTier.INITIATE)
        repo.setNonStudentMode(false)
        assertFalse(repo.isNonStudentMode.value)
    }

    private fun evaluatePrompt(prompt: String): Int {
        val expr = prompt.removeSuffix(" = ?").replace('−', '-').replace('×', '*')
        val parenRegex = Regex("""\((\d+)\s*\+\s*(\d+)\)\s*\*\s*(\d+)""")
        parenRegex.matchEntire(expr)?.let {
            val (a, b, c) = it.destructured
            return (a.toInt() + b.toInt()) * c.toInt()
        }
        val mulAddRegex = Regex("""(\d+)\s*\*\s*(\d+)\s*([+-])\s*(\d+)""")
        mulAddRegex.matchEntire(expr)?.let {
            val (a, b, op, c) = it.destructured
            val prod = a.toInt() * b.toInt()
            return if (op == "+") prod + c.toInt() else prod - c.toInt()
        }
        val simpleRegex = Regex("""(\d+)\s*([+\-*])\s*(\d+)""")
        simpleRegex.matchEntire(expr)?.let {
            val (a, op, b) = it.destructured
            return when (op) {
                "+" -> a.toInt() + b.toInt()
                "-" -> a.toInt() - b.toInt()
                else -> a.toInt() * b.toInt()
            }
        }
        throw AssertionError("Unhandled math prompt format: $prompt")
    }
}

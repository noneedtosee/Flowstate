package com.example.data

import android.content.Context
import com.example.model.MathPracticeQuestion
import org.json.JSONArray
import java.util.Collections

class MathQuestionBankRepository private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val lock = Any()

    val questions: List<MathPracticeQuestion> by lazy {
        val rawJson = appContext.assets.open(ASSET_FILENAME).bufferedReader().use { it.readText() }
        parseQuestionsFromJson(rawJson)
    }

    private val questionsById: Map<String, MathPracticeQuestion> by lazy {
        questions.associateBy { it.id }
    }

    fun getAllQuestions(): List<MathPracticeQuestion> = questions

    fun getQuestionById(id: String): MathPracticeQuestion? = questionsById[id]

    fun getSolvedQuestionIds(): Set<String> = synchronized(lock) {
        prefs.getStringSet(KEY_SOLVED_IDS, emptySet()).orEmpty().toSet()
    }

    fun getSolvedCount(): Int = getSolvedQuestionIds().size

    fun markQuestionSolved(questionId: String) {
        synchronized(lock) {
            val updated = prefs.getStringSet(KEY_SOLVED_IDS, emptySet()).orEmpty().toMutableSet()
            updated.add(questionId)
            prefs.edit().putStringSet(KEY_SOLVED_IDS, updated).commit()
        }
    }

    fun drawNextRandomQuestion(excludeId: String? = null): MathPracticeQuestion {
        synchronized(lock) {
            val all = questions
            require(all.isNotEmpty()) { "Math question bank is empty." }

            val queue = loadDeckQueueLocked().toMutableList()
            if (queue.isEmpty()) {
                queue.addAll(buildFreshShuffledIds(all, excludeId))
            }

            // Pick the first ID in the shuffled queue that exists and isn't the excluded ID
            var pickIndex = queue.indexOfFirst { it != excludeId && questionsById.containsKey(it) }
            if (pickIndex == -1) {
                queue.clear()
                queue.addAll(buildFreshShuffledIds(all, excludeId))
                pickIndex = 0
            }

            val chosenId = queue.removeAt(pickIndex)
            saveDeckQueueLocked(queue)
            return questionsById[chosenId] ?: all.first()
        }
    }

    fun swapRandomQuestion(currentQuestionId: String): MathPracticeQuestion {
        synchronized(lock) {
            val all = questions
            require(all.isNotEmpty()) { "Math question bank is empty." }

            val queue = loadDeckQueueLocked().toMutableList()
            if (queue.isEmpty()) {
                queue.addAll(buildFreshShuffledIds(all, excludeId = currentQuestionId))
            }
            var pickIndex = queue.indexOfFirst { it != currentQuestionId && questionsById.containsKey(it) }
            if (pickIndex == -1) {
                queue.clear()
                queue.addAll(buildFreshShuffledIds(all, excludeId = currentQuestionId))
                pickIndex = queue.indexOfFirst { it != currentQuestionId }.coerceAtLeast(0)
            }
            val nextId = queue.removeAt(pickIndex)
            // Return skipped question near the end of the current deck so it still rotates fairly
            if (currentQuestionId !in queue && questionsById.containsKey(currentQuestionId)) {
                queue.add(currentQuestionId)
            }
            saveDeckQueueLocked(queue)
            return questionsById[nextId] ?: all.first()
        }
    }

    fun remainingInCurrentCycle(): Int = synchronized(lock) {
        loadDeckQueueLocked().size
    }

    fun resetForTests() {
        synchronized(lock) {
            prefs.edit().clear().commit()
        }
    }

    private fun loadDeckQueueLocked(): List<String> {
        val raw = prefs.getString(KEY_SHUFFLED_QUEUE, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split(',').map { it.trim() }.filter { it.isNotEmpty() && questionsById.containsKey(it) }
    }

    private fun saveDeckQueueLocked(queue: List<String>) {
        prefs.edit().putString(KEY_SHUFFLED_QUEUE, queue.joinToString(",")).commit()
    }

    private fun buildFreshShuffledIds(
        all: List<MathPracticeQuestion>,
        excludeId: String?
    ): List<String> {
        val ids = all.map { it.id }.toMutableList()
        Collections.shuffle(ids)
        if (excludeId != null && ids.size > 1 && ids.first() == excludeId) {
            val swapIdx = 1 + (ids.size / 2).coerceAtMost(ids.lastIndex - 1)
            Collections.swap(ids, 0, swapIdx)
        }
        return ids
    }

    companion object {
        private const val ASSET_FILENAME = "cbse_class10_maths_200.json"
        private const val PREFS_NAME = "math_question_bank_prefs"
        private const val KEY_SHUFFLED_QUEUE = "shuffled_question_queue_v1"
        private const val KEY_SOLVED_IDS = "solved_question_ids_v1"

        @Volatile
        private var INSTANCE: MathQuestionBankRepository? = null

        fun getInstance(context: Context): MathQuestionBankRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: MathQuestionBankRepository(context.applicationContext).also {
                    INSTANCE = it
                }
            }
        }

        fun resetInstanceForTests(context: Context) {
            INSTANCE?.resetForTests()
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
            INSTANCE = null
        }

        fun parseQuestionsFromJson(rawJson: String): List<MathPracticeQuestion> {
            val array = JSONArray(rawJson)
            val result = ArrayList<MathPracticeQuestion>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                result.add(
                    MathPracticeQuestion(
                        id = obj.getString("id"),
                        bankName = obj.getString("bankName"),
                        chapter = obj.getString("chapter"),
                        originalNumber = obj.getInt("originalNumber"),
                        questionText = obj.getString("questionText"),
                        pdfProcess = obj.getString("pdfProcess"),
                        expectedAnswer = obj.getString("expectedAnswer")
                    )
                )
            }
            return result
        }
    }
}

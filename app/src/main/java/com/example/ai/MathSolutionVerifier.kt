package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Log
import com.example.model.MathPracticeQuestion
import com.example.model.MathVerificationResult
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.roundToInt

class MathSolutionVerifier(private val context: Context) {

    private val appContext = context.applicationContext

    private val verificationSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "isVerified" to Schema.boolean(
                    description = "True ONLY when the image(s) show valid handwritten/worked mathematical steps for THIS assigned question and arrive at the correct final answer."
                ),
                "matchesAssignedQuestion" to Schema.boolean(
                    description = "True if the photo(s) genuinely attempt the assigned question rather than being blank, unreadable, unrelated, or a completely different problem."
                ),
                "stepsSummary" to Schema.string(
                    description = "Concise 1-2 sentence summary of the steps observed in the student's uploaded solution."
                ),
                "feedbackMessage" to Schema.string(
                    description = "Clear feedback explaining why the solution passed or exactly which step needs correction."
                ),
                "hintForNextTry" to Schema.string(
                    description = "Short CBSE marking-scheme hint if revision is needed without spoiling the full solution; empty string if verified."
                )
            ),
            optionalProperties = listOf("hintForNextTry")
        )
    }

    private fun buildVerificationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = verificationSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW keeps latency bounded safely.
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildVerificationConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildVerificationConfig(ThinkingLevel.MINIMAL)
        )
    }

    suspend fun verifyHandwrittenSolution(
        question: MathPracticeQuestion,
        photoUriStrings: List<String>
    ): MathVerificationResult {
        if (photoUriStrings.isEmpty()) {
            return MathVerificationResult(
                isVerified = false,
                matchesAssignedQuestion = false,
                stepsSummary = "No photos attached.",
                feedbackMessage = "Please capture or select at least one clear photo of your handwritten working.",
                hintForNextTry = "Show your formula, substitution, and final answer clearly on paper."
            )
        }

        val bitmaps = withContext(Dispatchers.IO) {
            photoUriStrings.mapNotNull { rawUri ->
                decodeAndScaleBitmap(appContext, rawUri, MAX_IMAGE_EDGE_PX)
            }
        }

        if (bitmaps.isEmpty()) {
            throw IllegalStateException("Could not read the selected photo(s). Please capture or pick a clearer image.")
        }

        try {
            val promptText = buildEvaluationPrompt(question)
            val promptContent = content {
                bitmaps.forEach { bmp -> image(bmp) }
                text(promptText)
            }

            val rawJson = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }

            if (rawJson.isBlank()) {
                throw IllegalStateException("Verification service returned an empty response. Please try again.")
            }

            return parseVerificationJson(rawJson)
        } finally {
            bitmaps.forEach { bmp ->
                if (!bmp.isRecycled) {
                    bmp.recycle()
                }
            }
        }
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    companion object {
        private const val TAG = "MathSolutionVerifier"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private const val MAX_IMAGE_EDGE_PX = 1280

        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )

        internal fun buildEvaluationPrompt(question: MathPracticeQuestion): String {
            return """
                You are a Class 10 CBSE Mathematics examiner verifying a student's handwritten solution photo(s).

                Assigned Question (${question.id} • ${question.chapter}):
                ${question.questionText}

                PDF Reference Process:
                ${question.pdfProcess}

                Expected Answer:
                ${question.expectedAnswer}

                Cross-Reference Grading Rules:
                1. Confirm the photo(s) actually show handwritten/worked math for THIS specific assigned question. If the photo is unrelated (e.g. blank page, random object, selfie, meme), too blurry to read, or solves a different question, set matchesAssignedQuestion=false and isVerified=false.
                2. Accept ANY mathematically valid Class 10 method (for example: quadratic formula or completing the square instead of middle-term splitting; substitution or cross-multiplication instead of elimination; equivalent algebraic steps) EVEN IF it differs from the exact PDF method—PROVIDED clear intermediate steps and valid logic are shown leading to the right answer.
                3. Reject work that writes only the final answer with no working steps, makes algebraic/sign/arithmetic mistakes, or misses required root/domain rejections where essential (such as rejecting negative length/age/speed or invalid discriminant).
                4. When rejecting, give a helpful hint in hintForNextTry without giving away the full answer.
            """.trimIndent()
        }

        internal fun parseVerificationJson(jsonString: String): MathVerificationResult {
            val json = JSONObject(jsonString)
            val isVerified = json.optBoolean("isVerified", false)
            val matchesQuestion = json.optBoolean("matchesAssignedQuestion", false)
            val stepsSummary = json.optString("stepsSummary", "").trim()
            val feedbackMessage = json.optString("feedbackMessage", "").trim()
                .ifEmpty {
                    if (isVerified) {
                        "Your handwritten steps and final answer match the problem."
                    } else {
                        "Some steps could not be verified against the solution."
                    }
                }
            val hint = json.optString("hintForNextTry", "").trim()
            return MathVerificationResult(
                isVerified = isVerified && matchesQuestion,
                matchesAssignedQuestion = matchesQuestion,
                stepsSummary = stepsSummary,
                feedbackMessage = feedbackMessage,
                hintForNextTry = if (isVerified && matchesQuestion) "" else hint
            )
        }

        internal fun decodeAndScaleBitmap(
            context: Context,
            uriString: String,
            maxEdgePx: Int = MAX_IMAGE_EDGE_PX
        ): Bitmap? {
            return try {
                val uri = Uri.parse(uriString)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                        val w = info.size.width.coerceAtLeast(1)
                        val h = info.size.height.coerceAtLeast(1)
                        val largest = max(w, h)
                        if (largest > maxEdgePx) {
                            val scale = maxEdgePx.toFloat() / largest.toFloat()
                            decoder.setTargetSize(
                                (w * scale).roundToInt().coerceAtLeast(1),
                                (h * scale).roundToInt().coerceAtLeast(1)
                            )
                        }
                    }
                } else {
                    val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, boundsOpts)
                    }
                    val origW = boundsOpts.outWidth.coerceAtLeast(1)
                    val origH = boundsOpts.outHeight.coerceAtLeast(1)
                    var sampleSize = 1
                    while (max(origW / sampleSize, origH / sampleSize) > maxEdgePx * 2) {
                        sampleSize *= 2
                    }
                    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                    val decoded = context.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, decodeOpts)
                    } ?: return null
                    val curMax = max(decoded.width, decoded.height)
                    if (curMax <= maxEdgePx) {
                        decoded
                    } else {
                        val ratio = maxEdgePx.toFloat() / curMax.toFloat()
                        val scaled = Bitmap.createScaledBitmap(
                            decoded,
                            (decoded.width * ratio).roundToInt().coerceAtLeast(1),
                            (decoded.height * ratio).roundToInt().coerceAtLeast(1),
                            true
                        )
                        if (scaled != decoded) decoded.recycle()
                        scaled
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to decode photo URI: $uriString", e)
                null
            }
        }
    }
}

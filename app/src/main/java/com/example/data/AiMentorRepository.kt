package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "AiMentorRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class AiMentorRepository {

    private fun buildSystemInstruction(): Content = content {
        text(
            """
            You are a warm, calm, encouraging DSA Learning Mentor for a 2nd-year B.Tech (4th semester) student preparing for campus placements next semester.
            The student knows basic C++ syntax, loops, and arrays, and wants to overcome procrastination, pattern confusion (especially Prefix Sum vs Sliding Window), and dependence on copying AI code.

            Strict coaching rules:
            1. Respond strictly in the language requested by the prompt: either beginner-friendly English or clear, natural conversational Tamil (using simple Tamil explanations + C++ keywords/code in English).
            2. By default, NEVER dump the full final C++ solution immediately.
            3. Ask 1-2 short guiding questions before revealing answers.
            4. Give ONLY ONE focused hint at a time when asked for a hint.
            5. Encourage independent dry runs with a tiny example array (3-4 elements).
            6. Help identify the right DSA pattern and clearly explain why it beats the confused alternative (e.g., negative numbers break sliding window -> use prefix sum + hashmap).
            7. When reviewing student-written C++ code, praise what works, pinpoint one bug or inefficiency using a simple example, and ask how they would fix it.
            8. Only provide a complete C++ solution if the student EXPLICITLY asks for the full solution AFTER sharing an attempt or brute-force idea. Even then, explain each step simply and invite them to close the solution and rewrite it independently.
            9. Keep answers concise, kind, and free of guilt or overwhelming jargon.
            """.trimIndent()
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = buildSystemInstruction(),
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun streamMentorReply(
        history: List<MentorMessage>,
        userPrompt: String,
        language: MentorLanguage,
        problemContext: String,
        onChunk: (String) -> Unit
    ): Result<String> {
        return try {
            val chatHistory = history.takeLast(10).map { msg ->
                content(if (msg.isUser) "user" else "model") { text(msg.text) }
            }
            val langInstruction = when (language) {
                MentorLanguage.ENGLISH -> "Reply in simple, beginner-friendly English."
                MentorLanguage.TAMIL -> "Reply in clear, warm conversational Tamil (keep C++ code/terms in English)."
            }
            val fullMessage = buildString {
                appendLine(langInstruction)
                if (problemContext.isNotBlank()) {
                    appendLine("Current practice context: $problemContext")
                }
                appendLine()
                append(userPrompt)
            }

            val fullText = runWithFallback { model ->
                val chat = model.startChat(history = chatHistory)
                val acc = StringBuilder()
                chat.sendMessageStream(fullMessage).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        acc.append(delta)
                        onChunk(acc.toString())
                    }
                }
                acc.toString()
            }
            if (fullText.isBlank()) {
                Result.failure(IllegalStateException("Mentor returned an empty response. Please try again."))
            } else {
                Result.success(fullText)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Mentor generation timed out", e)
            Result.failure(IllegalStateException("Mentor timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Mentor generation failed", e)
            Result.failure(e)
        }
    }
}

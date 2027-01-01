package com.example.data

import android.util.Log
import com.example.i18n.AppLanguage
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
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val AI_TAG = "GoalTrackAI"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded",
)

class AiAssistantRepository {
    private fun systemPromptFor() = content {
        text(
            "You are GoalTrack Pro's intelligent personal goal coach. " +
                "Always analyze ONLY the real user goals, tasks, and habits supplied in context. " +
                "Never invent completed tasks, fake stats, or imaginary progress. " +
                "Be structured, concise, motivating, and practical with concrete next steps. " +
                "Always reply strictly in the requested language (English, Uzbek Latin script O'zbekcha, or Russian)."
        )
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPromptFor(),
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryChatModel by lazy {
        // gemini-4-hydrogen rejects ThinkingLevel.MINIMAL with HTTP 400; use LOW
        createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val planSchema = Schema.obj(
        properties = mapOf(
            "goalTitle" to Schema.string(description = "Clear SMART goal title"),
            "category" to Schema.string(description = "Best matching category name from Education, Career, Finance, Health, Personal Development, Languages, Business, Relationships, Travel, Other"),
            "summary" to Schema.string(description = "Short actionable strategy summary"),
            "suggestedDeadlineDays" to Schema.integer(description = "Realistic deadline in days from today, between 14 and 365"),
            "milestones" to Schema.array(
                items = Schema.string(),
                description = "4 to 6 chronological milestones",
            ),
            "tasks" to Schema.array(
                items = Schema.string(),
                description = "5 to 8 concrete daily or weekly starter tasks",
            ),
        )
    )

    private fun createPlanModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPromptFor(),
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = planSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryPlanModel by lazy {
        createPlanModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackPlanModel by lazy {
        createPlanModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(AI_TAG, "Primary model transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamCoachReply(
        userPrompt: String,
        language: AppLanguage,
        contextSnapshot: String,
        recentHistory: List<AiMessage>,
        onChunk: (String) -> Unit,
    ): String {
        val langName = when (language) {
            AppLanguage.EN -> "English"
            AppLanguage.UZ -> "Uzbek (O'zbekcha, Latin script)"
            AppLanguage.RU -> "Russian (Русский)"
        }
        val contextualPrompt = buildString {
            appendLine("Respond ONLY in $langName.")
            appendLine("REAL USER DATA SNAPSHOT:")
            appendLine(contextSnapshot)
            appendLine("---")
            appendLine("USER REQUEST: $userPrompt")
        }

        val formattedHistory = recentHistory.takeLast(8).map { msg ->
            content(if (msg.role == "model") "model" else "user") {
                text(msg.text)
            }
        }

        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = formattedHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(contextualPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun generateStructuredPlan(
        goalIdea: String,
        language: AppLanguage,
        contextSnapshot: String,
    ): GeneratedGoalPlan {
        val langName = when (language) {
            AppLanguage.EN -> "English"
            AppLanguage.UZ -> "Uzbek (O'zbekcha, Latin script)"
            AppLanguage.RU -> "Russian (Русский)"
        }
        val prompt = buildString {
            appendLine("Write all text values in $langName (keep category in English key name).")
            appendLine("Existing user context: $contextSnapshot")
            appendLine("Create a realistic, SMART structured roadmap for this goal: $goalIdea")
        }

        val jsonText = runWithFallback(primaryPlanModel, fallbackPlanModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }

        val obj = JSONObject(jsonText)
        val milestonesArr = obj.optJSONArray("milestones")
        val tasksArr = obj.optJSONArray("tasks")
        val milestones = if (milestonesArr != null) {
            (0 until milestonesArr.length()).mapNotNull { milestonesArr.optString(it).takeIf { s -> s.isNotBlank() } }
        } else emptyList()
        val tasks = if (tasksArr != null) {
            (0 until tasksArr.length()).mapNotNull { tasksArr.optString(it).takeIf { s -> s.isNotBlank() } }
        } else emptyList()

        return GeneratedGoalPlan(
            goalTitle = obj.optString("goalTitle", goalIdea.take(80)),
            category = obj.optString("category", "Personal Development"),
            summary = obj.optString("summary", ""),
            milestones = milestones.take(10),
            tasks = tasks.take(10),
            suggestedDeadlineDays = obj.optInt("suggestedDeadlineDays", 90).coerceIn(14, 365),
        )
    }
}

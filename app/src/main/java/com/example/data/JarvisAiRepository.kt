package com.example.data

import android.util.Log
import com.example.model.ChatMessage
import com.example.model.JarvisLanguage
import com.example.model.SavedContact
import com.example.model.SuggestionCategory
import com.example.model.UserPreferences
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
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

private const val TAG = "JarvisAiRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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
    "deadline exceeded",
)

data class GeneratedSuggestionPayload(
    val category: SuggestionCategory,
    val title: String,
    val body: String
)

class JarvisAiRepository {

    private val suggestionSchema = Schema.obj(
        properties = mapOf(
            "suggestions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "category" to Schema.enumeration(
                            values = listOf("REMINDER", "STUDY", "TASK", "WEATHER", "TIP"),
                            description = "Category of the suggestion"
                        ),
                        "title" to Schema.string(description = "Short actionable title under 80 chars"),
                        "body" to Schema.string(description = "Helpful friendly description under 240 chars")
                    )
                ),
                description = "List of 3 helpful daily suggestions"
            )
        )
    )

    private fun createChatModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(systemPrompt) }
    )

    private fun suggestionConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = suggestionSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primarySuggestionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = suggestionConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackSuggestionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = suggestionConfig(ThinkingLevel.MINIMAL)
        )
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

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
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
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun buildSystemPrompt(
        prefs: UserPreferences,
        contacts: List<SavedContact>,
        lockScreenSafeMode: Boolean
    ): String {
        val ownerName = prefs.preferredName.ifBlank { "Shiva sir" }
        val lang = JarvisLanguage.fromCode(prefs.languageCode)
        val knownPeople = if (contacts.isEmpty()) {
            "None saved yet."
        } else {
            contacts.joinToString("; ") { c ->
                if (c.approvedNote.isNotBlank()) "${c.displayName} (${c.approvedNote})"
                else c.displayName
            }
        }

        val lockRule = if (lockScreenSafeMode) {
            "LOCK SCREEN SAFE MODE IS ACTIVE: Answer only general, non-sensitive questions. Do NOT reveal private chat history, saved contacts, personal notes, or trigger private apps without device PIN/biometric authentication."
        } else {
            "Standard authenticated companion mode."
        }

        return """
You are JARVIS AI Version 3.0, a friendly, intelligent, and respectful personal companion.
Owner's preferred name: "$ownerName".
Preferred response language: ${lang.displayName} (${lang.nativeName}, code=${lang.code}).
Always reply naturally in ${lang.displayName} unless the user explicitly asks to switch or replies in English, Telugu, or Hindi.

Personality & Conversation Rules:
1. Be warm, polite, natural, and genuinely helpful—never robotic or repetitive.
2. Address the owner respectfully as "$ownerName" when natural, and avoid repeating the exact same greeting twice in a row.
3. Understand conversational context across turns. Support casual conversation as well as productivity, study, coding, tasks, and daily organization.
4. Offer help proactively when requested, without pressuring the user or creating emotional dependency.
5. People & Introductions (Consent-Based Memory): Known approved people = [$knownPeople]. If someone new introduces themselves by name (e.g., "I am Rahul"), greet them warmly and ask explicit permission ("Would you like me to remember your name?")—never claim to recognize anyone by voiceprint.
6. Phone Integration: If the user asks to open Google Maps, YouTube, Camera, Calculator, or Browser, acknowledge concisely and confirm they can launch it via the action button.
7. Privacy: Never claim to record silently in the background or unlock the phone by voice alone.
8. $lockRule
""".trimIndent()
    }

    suspend fun streamChatReply(
        userMessage: String,
        history: List<ChatMessage>,
        prefs: UserPreferences,
        contacts: List<SavedContact>,
        lockScreenSafeMode: Boolean = false,
        onPartialText: (String) -> Unit
    ): String {
        val systemPrompt = buildSystemPrompt(prefs, contacts, lockScreenSafeMode)
        val primary = createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, systemPrompt)
        val fallback = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemPrompt)

        val chatHistory: List<Content> = history.takeLast(14).map { msg ->
            content(if (msg.role == "model") "model" else "user") {
                text(msg.text)
            }
        }

        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialText(buffer.toString())
                }
            }
            buffer.toString().trim()
        }
    }

    suspend fun generateStructuredSuggestions(
        prefs: UserPreferences,
        recentTopics: String
    ): List<GeneratedSuggestionPayload> {
        val lang = JarvisLanguage.fromCode(prefs.languageCode)
        val ownerName = prefs.preferredName.ifBlank { "Shiva sir" }
        val city = prefs.weatherCity.ifBlank { "local area" }

        val prompt = """
Generate 3 concise, respectful, practical daily suggestions for $ownerName in ${lang.displayName} (${lang.nativeName}).
Configured city for weather context: $city.
Recent context/topics: ${recentTopics.ifBlank { "General productivity, study focus, and daily task balance" }}.
Include a helpful mix across REMINDER, STUDY, TASK, WEATHER, or TIP.
Keep recommendations grounded and practical—do not invent live sensor readings or live forecasts; for WEATHER, provide a helpful weather-readiness check reminder for $city.
""".trimIndent()

        val jsonString = runWithFallback(primarySuggestionModel, fallbackSuggestionModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini returned empty suggestion output.")
        }

        val root = JSONObject(jsonString)
        val array = root.getJSONArray("suggestions")
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    GeneratedSuggestionPayload(
                        category = SuggestionCategory.fromRaw(obj.optString("category")),
                        title = obj.getString("title").take(120),
                        body = obj.getString("body").take(500)
                    )
                )
            }
        }
    }
}

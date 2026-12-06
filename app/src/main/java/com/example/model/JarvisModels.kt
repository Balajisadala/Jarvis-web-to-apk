package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class JarvisLanguage(
    val code: String,
    val displayName: String,
    val nativeName: String,
    val localeTag: String
) {
    ENGLISH("en", "English", "English", "en-IN"),
    TELUGU("te", "Telugu", "తెలుగు", "te-IN"),
    HINDI("hi", "Hindi", "हिन्दी", "hi-IN");

    companion object {
        fun fromCode(raw: String?): JarvisLanguage =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: ENGLISH
    }
}

enum class SuggestionFrequency(val label: String) {
    LOW("Low (1-2/day)"),
    BALANCED("Balanced (3-4/day)"),
    FREQUENT("Frequent (Hourly check-in)");

    companion object {
        fun fromRaw(raw: String?): SuggestionFrequency =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BALANCED
    }
}

enum class SuggestionCategory(val label: String) {
    REMINDER("Daily Reminder"),
    STUDY("Study Tip"),
    TASK("Task Reminder"),
    WEATHER("Weather Update"),
    TIP("Daily Recommendation");

    companion object {
        fun fromRaw(raw: String?): SuggestionCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: TIP
    }
}

enum class VoiceSourceType(val label: String) {
    UPLOADED("Uploaded Audio"),
    RECORDED("Authorized Recording");

    companion object {
        fun fromRaw(raw: String?): VoiceSourceType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: RECORDED
    }
}

@Keep
@IgnoreExtraProperties
data class UserPreferences(
    @DocumentId val id: String = "",
    val userId: String = "",
    val preferredName: String = "Shiva sir",
    val languageCode: String = JarvisLanguage.ENGLISH.code,
    val greetingEnabled: Boolean = true,
    val friendlyModeEnabled: Boolean = true,
    val backgroundShortcutEnabled: Boolean = true,
    val lockScreenCompanionEnabled: Boolean = true,
    val lockScreenHidePrivate: Boolean = true,
    val requireBiometricForSensitive: Boolean = true,
    val suggestionsEnabled: Boolean = true,
    val suggestionFrequency: String = SuggestionFrequency.BALANCED.name,
    val quietHoursEnabled: Boolean = true,
    val quietStartHour: Long = 22L,
    val quietEndHour: Long = 7L,
    val dndRespectEnabled: Boolean = true,
    val weatherCity: String = "Hyderabad",
    val ttsVoiceName: String = "",
    val ttsSpeed: Double = 1.0,
    val ttsPitch: Double = 1.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    val languageCode: String = JarvisLanguage.ENGLISH.code,
    val sessionTag: String = "friendly",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedContact(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val approvedNote: String = "",
    val consentGranted: Boolean = false,
    val preferredLanguage: String = JarvisLanguage.ENGLISH.code,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SmartSuggestion(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = SuggestionCategory.TIP.name,
    val title: String = "",
    val body: String = "",
    val contextTag: String = "daily",
    val completed: Boolean = false,
    val dismissed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VoiceProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "",
    val languageCode: String = JarvisLanguage.ENGLISH.code,
    val sourceType: String = VoiceSourceType.RECORDED.name,
    val consentConfirmed: Boolean = false,
    val localFileName: String = "",
    val durationMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class JarvisModule(
    val route: String,
    val number: Int,
    val title: String,
    val subtitle: String
) {
    ASSISTANT("module_assistant", 1, "Personal AI Assistant", "Tap-to-Talk, Gemini AI & Core"),
    BACKGROUND("module_background", 2, "Background Mode", "Foreground Service & Shortcut"),
    LOCK_SCREEN("module_lock_screen", 3, "Lock Screen Companion", "Safe Commands & Biometric Gate"),
    OWNER_GREETING("module_owner_greeting", 4, "Owner Greeting", "Shiva sir & Multilingual Prefs"),
    FRIENDLY_CHAT("module_friendly_chat", 5, "Friendly Chat", "Natural Personality & Context"),
    SMART_SUGGESTIONS("module_smart_suggestions", 6, "Smart Suggestions", "Reminders, Study & Quiet Hours"),
    PEOPLE_MEMORY("module_people_memory", 7, "People & Introductions", "Consent-Based Name Memory"),
    PHONE_APPS("module_phone_apps", 8, "Phone Apps", "Maps, YouTube, Camera & Share"),
    VOICE_STUDIO("module_voice_studio", 9, "Voice Studio", "TTS Voices, Speed, Pitch & Audio"),
    SMART_NOTIFICATIONS("module_smart_notifications", 10, "Smart Notifications", "Channels, DND & Lock Privacy"),
    CHAT_HISTORY("module_chat_history", 11, "Chat History", "Cloud-Synced Conversation Log"),
    PRIVACY_SETTINGS("module_privacy_settings", 12, "Privacy & Settings", "Consent, OS Limits & Controls")
}

object NavRoutes {
    const val DASHBOARD = "jarvis_dashboard"
}

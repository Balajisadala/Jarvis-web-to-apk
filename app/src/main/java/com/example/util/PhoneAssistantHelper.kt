package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import com.example.model.JarvisLanguage

enum class SupportedPhoneApp(
    val displayName: String,
    val description: String,
    val requiresConfirmation: Boolean
) {
    GOOGLE_MAPS("Google Maps", "Navigation & places search", false),
    YOUTUBE("YouTube", "Video search & playback", false),
    CAMERA("Camera", "Capture photo or video", true),
    CALCULATOR("Calculator", "Quick calculations", false),
    BROWSER("Browser", "Open web search or URL", false)
}

data class AppLaunchResult(
    val launched: Boolean,
    val message: String
)

object PhoneAssistantHelper {

    fun buildOwnerGreeting(
        preferredName: String,
        language: JarvisLanguage,
        lastGreetingUsed: String? = null
    ): String {
        val owner = preferredName.trim().ifBlank { "Shiva sir" }
        val candidates = when (language) {
            JarvisLanguage.ENGLISH -> listOf(
                "Hello $owner. How can I help you?",
                "Good to see you, $owner. What would you like to focus on?",
                "Welcome back, $owner. How is your day going?"
            )
            JarvisLanguage.TELUGU -> listOf(
                "నమస్కారం $owner. నేను మీకు ఎలా సహాయం చేయగలను?",
                "స్వాగతం $owner! ఈరోజు మీకు ఏ సహాయం కావాలి?",
                "హలో $owner, మీ రోజు ఎలా గడుస్తోంది?"
            )
            JarvisLanguage.HINDI -> listOf(
                "नमस्ते $owner। मैं आपकी क्या मदद कर सकता हूँ?",
                "स्वागत है $owner! आज मैं आपकी किस काम में मदद करूँ?",
                "हैलो $owner, आपका दिन कैसा चल रहा है?"
            )
        }
        return candidates.firstOrNull { it != lastGreetingUsed } ?: candidates.first()
    }

    fun detectIntroductionName(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        val patterns = listOf(
            Regex("""(?i)\b(?:hello\s+jarvis[,!\s]+)?(?:hi\s+jarvis[,!\s]+)?(?:i\s+am|i'm|my\s+name\s+is|this\s+is)\s+([A-Za-z][A-Za-z\s]{1,30})"""),
            Regex("""(?:నా\s+పేరు|నేను)\s+([^\s,.!?]{2,30})"""),
            Regex("""(?:मेरा\s+नाम|मैं)\s+([^\s,.!?]{2,30})""")
        )
        for (regex in patterns) {
            val match = regex.find(trimmed)
            val rawName = match?.groupValues?.getOrNull(1)?.trim()
            if (!rawName.isNullOrBlank()) {
                val cleaned = rawName
                    .split(Regex("""\s+"""))
                    .take(2)
                    .joinToString(" ")
                    .trimEnd('.', ',', '!', '?')
                val words = cleaned.lowercase().split(" ")
                val nonNameWords = setOf(
                    "jarvis", "fine", "good", "great", "okay", "ok", "here",
                    "ready", "working", "busy", "sorry", "tired", "happy", "today", "well", "doing"
                )
                if (words.none { it in nonNameWords }) {
                    return cleaned
                }
            }
        }
        return null
    }

    fun detectPhoneAppIntent(input: String): SupportedPhoneApp? {
        val lower = input.lowercase()
        val hasOpenVerb = listOf("open", "launch", "start", "తెరువు", "खोलो", "खोलें").any { it in lower }
        if (!hasOpenVerb) return null
        return when {
            "map" in lower || "navigation" in lower || "directions" in lower -> SupportedPhoneApp.GOOGLE_MAPS
            "youtube" in lower -> SupportedPhoneApp.YOUTUBE
            "camera" in lower || "photo" in lower -> SupportedPhoneApp.CAMERA
            "calculator" in lower || "calc" in lower -> SupportedPhoneApp.CALCULATOR
            "browser" in lower || "chrome" in lower || "website" in lower -> SupportedPhoneApp.BROWSER
            else -> null
        }
    }

    fun buildLaunchIntent(app: SupportedPhoneApp, query: String = ""): Intent {
        val cleanQuery = query.trim()
        return when (app) {
            SupportedPhoneApp.GOOGLE_MAPS -> {
                val uri = if (cleanQuery.isNotEmpty()) {
                    Uri.parse("geo:0,0?q=${Uri.encode(cleanQuery)}")
                } else {
                    Uri.parse("geo:0,0?q=")
                }
                Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            SupportedPhoneApp.YOUTUBE -> {
                val url = if (cleanQuery.isNotEmpty()) {
                    "https://www.youtube.com/results?search_query=${Uri.encode(cleanQuery)}"
                } else {
                    "https://www.youtube.com"
                }
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            SupportedPhoneApp.CAMERA -> {
                Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            SupportedPhoneApp.CALCULATOR -> {
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            SupportedPhoneApp.BROWSER -> {
                val url = if (cleanQuery.startsWith("http://") || cleanQuery.startsWith("https://")) {
                    cleanQuery
                } else if (cleanQuery.isNotEmpty()) {
                    "https://www.google.com/search?q=${Uri.encode(cleanQuery)}"
                } else {
                    "https://www.google.com"
                }
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
        }
    }

    fun launchSupportedApp(context: Context, app: SupportedPhoneApp, query: String = ""): AppLaunchResult {
        val intent = buildLaunchIntent(app, query)
        return try {
            val resolved = intent.resolveActivity(context.packageManager)
            if (resolved != null) {
                context.startActivity(intent)
                AppLaunchResult(true, "Opened ${app.displayName}.")
            } else {
                // Fallback for Maps / Calculator / Camera on minimal emulator images
                val fallbackIntent = when (app) {
                    SupportedPhoneApp.GOOGLE_MAPS -> Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://maps.google.com/?q=${Uri.encode(query)}")
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    SupportedPhoneApp.CAMERA -> Intent(MediaStore.ACTION_IMAGE_CAPTURE)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    else -> null
                }
                if (fallbackIntent != null && fallbackIntent.resolveActivity(context.packageManager) != null) {
                    context.startActivity(fallbackIntent)
                    AppLaunchResult(true, "Opened ${app.displayName} via compatible system handler.")
                } else {
                    AppLaunchResult(
                        false,
                        "${app.displayName} is not installed or has no compatible handler on this Android device."
                    )
                }
            }
        } catch (_: ActivityNotFoundException) {
            AppLaunchResult(false, "${app.displayName} could not be opened on this device.")
        } catch (e: Exception) {
            AppLaunchResult(false, e.localizedMessage ?: "Failed to open ${app.displayName}.")
        }
    }
}

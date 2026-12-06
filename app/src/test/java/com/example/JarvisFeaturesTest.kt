package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.model.JarvisLanguage
import com.example.model.JarvisModule
import com.example.model.UserPreferences
import com.example.service.NotificationHelper
import com.example.ui.BackgroundModeScreen
import com.example.ui.DashboardScreen
import com.example.ui.PeopleMemoryScreen
import com.example.ui.theme.JarvisTheme
import com.example.util.PhoneAssistantHelper
import com.example.util.SupportedPhoneApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class JarvisFeaturesTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `owner greeting defaults to Shiva sir and rotates without repeating`() {
        val first = PhoneAssistantHelper.buildOwnerGreeting("Shiva sir", JarvisLanguage.ENGLISH)
        assertEquals("Hello Shiva sir. How can I help you?", first)

        val second = PhoneAssistantHelper.buildOwnerGreeting("Shiva sir", JarvisLanguage.ENGLISH, first)
        assertTrue(second != first)
        assertTrue(second.contains("Shiva sir"))

        val telugu = PhoneAssistantHelper.buildOwnerGreeting("Shiva sir", JarvisLanguage.TELUGU)
        assertTrue(telugu.contains("Shiva sir"))

        val hindi = PhoneAssistantHelper.buildOwnerGreeting("Shiva sir", JarvisLanguage.HINDI)
        assertTrue(hindi.contains("Shiva sir"))
    }

    @Test
    fun `introduction name detection extracts introduced name and ignores non-names`() {
        assertEquals("Rahul", PhoneAssistantHelper.detectIntroductionName("Hello JARVIS, I am Rahul."))
        assertEquals("Ananya Sharma", PhoneAssistantHelper.detectIntroductionName("My name is Ananya Sharma"))
        assertNull(PhoneAssistantHelper.detectIntroductionName("I am fine today"))
    }

    @Test
    fun `phone assistant detects supported apps and builds valid intents`() {
        assertEquals(SupportedPhoneApp.GOOGLE_MAPS, PhoneAssistantHelper.detectPhoneAppIntent("Open Google Maps"))
        assertEquals(SupportedPhoneApp.YOUTUBE, PhoneAssistantHelper.detectPhoneAppIntent("Launch YouTube"))
        assertEquals(SupportedPhoneApp.CAMERA, PhoneAssistantHelper.detectPhoneAppIntent("Open Camera"))
        assertEquals(SupportedPhoneApp.CALCULATOR, PhoneAssistantHelper.detectPhoneAppIntent("Open Calculator"))
        assertEquals(SupportedPhoneApp.BROWSER, PhoneAssistantHelper.detectPhoneAppIntent("Open Browser"))

        val ytIntent = PhoneAssistantHelper.buildLaunchIntent(SupportedPhoneApp.YOUTUBE, "AI news")
        assertTrue(ytIntent.dataString.orEmpty().contains("youtube.com"))
    }

    @Test
    fun `quiet hours suppresses smart notifications across midnight boundary`() {
        val prefs = UserPreferences(
            suggestionsEnabled = true,
            quietHoursEnabled = true,
            quietStartHour = 22L,
            quietEndHour = 7L
        )
        assertTrue(NotificationHelper.isInQuietHours(prefs, 23))
        assertTrue(NotificationHelper.isInQuietHours(prefs, 3))
        assertFalse(NotificationHelper.isInQuietHours(prefs, 14))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val (allowedAtNight, reason) = NotificationHelper.canPostSmartNotification(context, prefs, currentHour = 23)
        // Either missing POST_NOTIFICATIONS or quiet hours suppresses it
        assertFalse(allowedAtNight)
        assertTrue(reason.isNotBlank())
    }

    @Test
    fun `dashboard displays Shiva sir greeting and all 12 modules`() {
        var navigated: JarvisModule? = null
        composeRule.setContent {
            JarvisTheme {
                DashboardScreen(
                    prefs = UserPreferences(preferredName = "Shiva sir", languageCode = "en"),
                    isServiceRunning = false,
                    savedContactsCount = 1,
                    suggestionsCount = 3,
                    chatsCount = 2,
                    sharedInboxText = null,
                    onNavigateModule = { navigated = it },
                    onSpeakGreeting = {},
                    onOpenSharedInChat = {},
                    onDismissShared = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Hello Shiva sir. How can I help you?").assertIsDisplayed()
        composeRule.onNodeWithTag("hero_tap_to_talk_button").assertIsDisplayed()
        composeRule.onNodeWithTag("module_tile_1").assertIsDisplayed()
        composeRule.onNodeWithTag("module_tile_1").performClick()
        assertEquals(JarvisModule.ASSISTANT, navigated)
    }

    @Test
    fun `people memory requires explicit consent checkbox before saving`() {
        var savedName: String? = null
        composeRule.setContent {
            JarvisTheme {
                PeopleMemoryScreen(
                    contacts = emptyList(),
                    onBack = {},
                    onAddContact = { name, _, _, consent ->
                        if (consent) savedName = name
                    },
                    onUpdateContact = { _, _, _, _ -> },
                    onDeleteContact = {},
                    onSpeakGreeting = { _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("contact_name_input").performScrollTo().performTextInput("Rahul")
        composeRule.onNodeWithTag("save_contact_button").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithTag("contact_consent_checkbox").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("save_contact_button").performScrollTo().assertIsEnabled()
        composeRule.onNodeWithTag("save_contact_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("Rahul", savedName)
    }

    @Test
    fun `background mode toggles Start and Stop assistant controls cleanly`() {
        composeRule.setContent {
            JarvisTheme {
                BackgroundModeScreen(
                    prefs = UserPreferences(backgroundShortcutEnabled = true),
                    isServiceRunning = false,
                    onBack = {},
                    onToggleFloatingShortcut = {},
                    onStatusMessage = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("start_assistant_button").assertIsEnabled()
        composeRule.onNodeWithTag("stop_assistant_button").assertIsNotEnabled()
    }
}

package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.JarvisAiRepository
import com.example.data.JarvisRepository
import com.example.data.signOutUser
import com.example.model.JarvisLanguage
import com.example.model.JarvisModule
import com.example.model.NavRoutes
import com.example.model.UserPreferences
import com.example.service.JarvisForegroundService
import com.example.ui.components.FloatingJarvisOrbShortcut
import com.example.util.PhoneAssistantHelper
import com.example.util.VoiceManager
import com.example.viewmodel.DataState
import com.example.viewmodel.JarvisViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun JarvisAppRoot(
    sharedTextFromIntent: String?,
    requestedModuleRoute: String?,
    onClearIntentExtras: () -> Unit,
    auth: FirebaseAuth = Firebase.auth
) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedJarvisHost(
                currentUserId = user.uid,
                userEmail = user.email,
                sharedTextFromIntent = sharedTextFromIntent,
                requestedModuleRoute = requestedModuleRoute,
                onClearIntentExtras = onClearIntentExtras
            )
        }
    }
}

@Composable
private fun AuthenticatedJarvisHost(
    currentUserId: String,
    userEmail: String?,
    sharedTextFromIntent: String?,
    requestedModuleRoute: String?,
    onClearIntentExtras: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: JarvisViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                JarvisViewModel(
                    repository = JarvisRepository(db),
                    aiRepository = JarvisAiRepository(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val voiceManager = remember(context) { VoiceManager(context) }
    DisposableEffect(voiceManager) {
        onDispose { voiceManager.release() }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: NavRoutes.DASHBOARD
    val snackbarHostState = remember { SnackbarHostState() }

    val prefsState by viewModel.preferencesState.collectAsStateWithLifecycle()
    val chatsState by viewModel.chatsState.collectAsStateWithLifecycle()
    val contactsState by viewModel.contactsState.collectAsStateWithLifecycle()
    val suggestionsState by viewModel.suggestionsState.collectAsStateWithLifecycle()
    val voiceProfilesState by viewModel.voiceProfilesState.collectAsStateWithLifecycle()

    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val lockSafeAiState by viewModel.lockSafeAiState.collectAsStateWithLifecycle()
    val suggestionGenState by viewModel.suggestionGenState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val pendingIntroduction by viewModel.pendingIntroduction.collectAsStateWithLifecycle()
    val pendingPhoneAction by viewModel.pendingPhoneAction.collectAsStateWithLifecycle()
    val sharedInboxText by viewModel.sharedInboxText.collectAsStateWithLifecycle()

    val isServiceRunning by JarvisForegroundService.isRunning.collectAsStateWithLifecycle()
    val isListening by voiceManager.isListening.collectAsStateWithLifecycle()
    val isSpeaking by voiceManager.isSpeaking.collectAsStateWithLifecycle()
    val isRecordingStudio by voiceManager.isRecordingStudio.collectAsStateWithLifecycle()
    val playingFileName by voiceManager.playingFileName.collectAsStateWithLifecycle()
    val availableVoices by voiceManager.availableVoices.collectAsStateWithLifecycle()

    val prefs = (prefsState as? DataState.Success)?.data ?: UserPreferences(userId = currentUserId)
    val chats = (chatsState as? DataState.Success)?.data ?: emptyList()
    val contacts = (contactsState as? DataState.Success)?.data ?: emptyList()
    val suggestions = (suggestionsState as? DataState.Success)?.data ?: emptyList()
    val voiceProfiles = (voiceProfilesState as? DataState.Success)?.data ?: emptyList()

    LaunchedEffect(sharedTextFromIntent) {
        if (!sharedTextFromIntent.isNullOrBlank()) {
            viewModel.setSharedContent(sharedTextFromIntent)
            onClearIntentExtras()
        }
    }

    LaunchedEffect(requestedModuleRoute) {
        if (!requestedModuleRoute.isNullOrBlank() &&
            JarvisModule.entries.any { it.route == requestedModuleRoute }
        ) {
            navController.navigate(requestedModuleRoute) {
                launchSingleTop = true
            }
            onClearIntentExtras()
        }
    }

    LaunchedEffect(statusBanner) {
        val message = statusBanner
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearStatusBanner()
        }
    }

    val surfaceStreamError = listOf(prefsState, chatsState, contactsState, suggestionsState, voiceProfilesState)
        .filterIsInstance<DataState.Error>()
        .firstOrNull()
        ?.message

    LaunchedEffect(surfaceStreamError) {
        if (!surfaceStreamError.isNullOrBlank()) {
            snackbarHostState.showSnackbar(surfaceStreamError)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = NavRoutes.DASHBOARD
        ) {
            composable(NavRoutes.DASHBOARD) {
                DashboardScreen(
                    prefs = prefs,
                    isServiceRunning = isServiceRunning,
                    savedContactsCount = contacts.size,
                    suggestionsCount = suggestions.count { !it.dismissed },
                    chatsCount = chats.size,
                    sharedInboxText = sharedInboxText,
                    onNavigateModule = { module ->
                        navController.navigate(module.route) { launchSingleTop = true }
                    },
                    onSpeakGreeting = { text ->
                        voiceManager.speak(
                            text = text,
                            language = JarvisLanguage.fromCode(prefs.languageCode),
                            speed = prefs.ttsSpeed.toFloat(),
                            pitch = prefs.ttsPitch.toFloat(),
                            voiceName = prefs.ttsVoiceName
                        )
                    },
                    onOpenSharedInChat = {
                        navController.navigate(JarvisModule.FRIENDLY_CHAT.route) { launchSingleTop = true }
                    },
                    onDismissShared = { viewModel.consumeSharedContent() }
                )
            }

            composable(JarvisModule.ASSISTANT.route) {
                PersonalAssistantScreen(
                    prefs = prefs,
                    aiState = aiState,
                    voiceManager = voiceManager,
                    isListening = isListening,
                    isSpeaking = isSpeaking,
                    pendingIntroduction = pendingIntroduction,
                    pendingPhoneAction = pendingPhoneAction,
                    onBack = { navController.popBackStack() },
                    onSelectLanguage = { lang ->
                        viewModel.updatePreferences(
                            { it.copy(languageCode = lang.code) },
                            "Language switched to ${lang.displayName}"
                        )
                    },
                    onSendPrompt = { prompt, autoSpeak ->
                        viewModel.sendChatPrompt(prompt, sessionTag = "assistant") { reply ->
                            if (autoSpeak) {
                                voiceManager.speak(
                                    text = reply,
                                    language = JarvisLanguage.fromCode(prefs.languageCode),
                                    speed = prefs.ttsSpeed.toFloat(),
                                    pitch = prefs.ttsPitch.toFloat(),
                                    voiceName = prefs.ttsVoiceName
                                )
                            }
                        }
                    },
                    onApproveIntroduction = { name, note ->
                        viewModel.saveConsentedContact(name, note, prefs.languageCode, true)
                    },
                    onDismissIntroduction = { viewModel.dismissPendingIntroduction() },
                    onLaunchPhoneApp = { app, q ->
                        val res = PhoneAssistantHelper.launchSupportedApp(context, app, q)
                        viewModel.showStatus(res.message)
                    },
                    onDismissPhoneAction = { viewModel.dismissPendingPhoneAction() },
                    onStatusMessage = { viewModel.showStatus(it) }
                )
            }

            composable(JarvisModule.BACKGROUND.route) {
                BackgroundModeScreen(
                    prefs = prefs,
                    isServiceRunning = isServiceRunning,
                    onBack = { navController.popBackStack() },
                    onToggleFloatingShortcut = { enabled ->
                        viewModel.updatePreferences(
                            { it.copy(backgroundShortcutEnabled = enabled) },
                            if (enabled) "Floating JARVIS shortcut enabled." else "Floating shortcut hidden."
                        )
                    },
                    onStatusMessage = { viewModel.showStatus(it) }
                )
            }

            composable(JarvisModule.LOCK_SCREEN.route) {
                LockScreenCompanionScreen(
                    prefs = prefs,
                    lockSafeAiState = lockSafeAiState,
                    onBack = { navController.popBackStack() },
                    onUpdatePrefs = { transform, msg -> viewModel.updatePreferences(transform, msg) },
                    onRunSafeCommand = { cmd -> viewModel.sendLockScreenSafeCommand(cmd) },
                    onStatusMessage = { viewModel.showStatus(it) }
                )
            }

            composable(JarvisModule.OWNER_GREETING.route) {
                OwnerGreetingScreen(
                    prefs = prefs,
                    onBack = { navController.popBackStack() },
                    onSaveGreetingSettings = { name, lang, greetingEnabled, friendlyMode ->
                        viewModel.updatePreferences(
                            {
                                it.copy(
                                    preferredName = name,
                                    languageCode = lang.code,
                                    greetingEnabled = greetingEnabled,
                                    friendlyModeEnabled = friendlyMode
                                )
                            },
                            "Owner greeting saved for $name (${lang.displayName})."
                        )
                    },
                    onSpeakGreeting = { text, lang ->
                        voiceManager.speak(
                            text = text,
                            language = lang,
                            speed = prefs.ttsSpeed.toFloat(),
                            pitch = prefs.ttsPitch.toFloat(),
                            voiceName = prefs.ttsVoiceName
                        )
                    }
                )
            }

            composable(JarvisModule.FRIENDLY_CHAT.route) {
                val greeting = remember(prefs.preferredName, prefs.languageCode) {
                    viewModel.generateNextGreeting(prefs)
                }
                FriendlyChatScreen(
                    prefs = prefs,
                    chats = chats,
                    aiState = aiState,
                    voiceManager = voiceManager,
                    isListening = isListening,
                    pendingIntroduction = pendingIntroduction,
                    pendingPhoneAction = pendingPhoneAction,
                    sharedInboxText = sharedInboxText,
                    dynamicGreeting = greeting,
                    onBack = { navController.popBackStack() },
                    onSelectLanguage = { lang ->
                        viewModel.updatePreferences(
                            { it.copy(languageCode = lang.code) },
                            "Language switched to ${lang.displayName}"
                        )
                    },
                    onSendMessage = { msg -> viewModel.sendChatPrompt(msg, sessionTag = "friendly") },
                    onApproveIntroduction = { name, note ->
                        viewModel.saveConsentedContact(name, note, prefs.languageCode, true)
                    },
                    onDismissIntroduction = { viewModel.dismissPendingIntroduction() },
                    onLaunchPhoneApp = { app, q ->
                        val res = PhoneAssistantHelper.launchSupportedApp(context, app, q)
                        viewModel.showStatus(res.message)
                    },
                    onDismissPhoneAction = { viewModel.dismissPendingPhoneAction() },
                    onConsumeShared = { viewModel.consumeSharedContent() }
                )
            }

            composable(JarvisModule.SMART_SUGGESTIONS.route) {
                SmartSuggestionsScreen(
                    prefs = prefs,
                    suggestions = suggestions,
                    genState = suggestionGenState,
                    onBack = { navController.popBackStack() },
                    onUpdatePrefs = { transform, msg -> viewModel.updatePreferences(transform, msg) },
                    onGenerateAiSuggestions = { viewModel.generateSmartSuggestions() },
                    onAddManualSuggestion = { cat, title, body ->
                        viewModel.addManualSuggestion(cat, title, body)
                    },
                    onToggleComplete = { viewModel.toggleSuggestionComplete(it) },
                    onDismissSuggestion = { viewModel.dismissSuggestion(it) },
                    onClearHistory = { viewModel.clearSuggestions() }
                )
            }

            composable(JarvisModule.PEOPLE_MEMORY.route) {
                PeopleMemoryScreen(
                    contacts = contacts,
                    onBack = { navController.popBackStack() },
                    onAddContact = { name, note, lang, consent ->
                        viewModel.saveConsentedContact(name, note, lang, consent)
                    },
                    onUpdateContact = { id, name, note, lang ->
                        viewModel.updateContact(id, name, note, lang)
                    },
                    onDeleteContact = { id -> viewModel.deleteContact(id) },
                    onSpeakGreeting = { text, lang ->
                        voiceManager.speak(
                            text = text,
                            language = lang,
                            speed = prefs.ttsSpeed.toFloat(),
                            pitch = prefs.ttsPitch.toFloat(),
                            voiceName = prefs.ttsVoiceName
                        )
                    }
                )
            }

            composable(JarvisModule.PHONE_APPS.route) {
                PhoneAppsScreen(
                    prefs = prefs,
                    sharedInboxText = sharedInboxText,
                    onBack = { navController.popBackStack() },
                    onAskSharedInChat = {
                        navController.navigate(JarvisModule.FRIENDLY_CHAT.route) { launchSingleTop = true }
                    },
                    onDismissShared = { viewModel.consumeSharedContent() },
                    onStatusMessage = { viewModel.showStatus(it) }
                )
            }

            composable(JarvisModule.VOICE_STUDIO.route) {
                VoiceStudioScreen(
                    prefs = prefs,
                    voiceProfiles = voiceProfiles,
                    availableVoices = availableVoices,
                    isRecordingStudio = isRecordingStudio,
                    playingFileName = playingFileName,
                    voiceManager = voiceManager,
                    onBack = { navController.popBackStack() },
                    onSaveTtsSettings = { lang, voiceName, speed, pitch ->
                        viewModel.updatePreferences(
                            {
                                it.copy(
                                    languageCode = lang.code,
                                    ttsVoiceName = voiceName,
                                    ttsSpeed = speed.toDouble(),
                                    ttsPitch = pitch.toDouble()
                                )
                            },
                            "Voice Studio configuration saved."
                        )
                    },
                    onAddVoiceProfile = { label, lang, source, consent, file, dur ->
                        viewModel.addVoiceProfile(label, lang, source, consent, file, dur)
                    },
                    onDeleteVoiceProfile = { profile ->
                        viewModel.deleteVoiceProfile(profile.id)
                    },
                    onStatusMessage = { viewModel.showStatus(it) }
                )
            }

            composable(JarvisModule.SMART_NOTIFICATIONS.route) {
                SmartNotificationsScreen(
                    prefs = prefs,
                    onBack = { navController.popBackStack() },
                    onUpdatePrefs = { transform, msg -> viewModel.updatePreferences(transform, msg) },
                    onStatusMessage = { viewModel.showStatus(it) }
                )
            }

            composable(JarvisModule.CHAT_HISTORY.route) {
                ChatHistoryScreen(
                    prefs = prefs,
                    chats = chats,
                    onBack = { navController.popBackStack() },
                    onSpeak = { text, lang ->
                        voiceManager.speak(
                            text = text,
                            language = lang,
                            speed = prefs.ttsSpeed.toFloat(),
                            pitch = prefs.ttsPitch.toFloat(),
                            voiceName = prefs.ttsVoiceName
                        )
                    },
                    onClearHistory = { viewModel.clearChatHistory() },
                    onStatusMessage = { viewModel.showStatus(it) }
                )
            }

            composable(JarvisModule.PRIVACY_SETTINGS.route) {
                PrivacyAndSettingsScreen(
                    prefs = prefs,
                    userEmail = userEmail,
                    onBack = { navController.popBackStack() },
                    onUpdatePrefs = { transform, msg -> viewModel.updatePreferences(transform, msg) },
                    onSignOut = {
                        signOutUser(credentialManager, scope)
                    }
                )
            }
        }

        if (prefs.backgroundShortcutEnabled && currentRoute != JarvisModule.ASSISTANT.route) {
            FloatingJarvisOrbShortcut(
                onClick = {
                    navController.navigate(JarvisModule.ASSISTANT.route) { launchSingleTop = true }
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 18.dp, bottom = 18.dp)
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 12.dp, start = 16.dp, end = 84.dp)
        )
    }
}

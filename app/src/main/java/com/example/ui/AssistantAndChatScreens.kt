package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Launch
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.model.ChatMessage
import com.example.model.JarvisLanguage
import com.example.model.UserPreferences
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.JarvisArcCoreOrb
import com.example.ui.components.JarvisHudBackground
import com.example.ui.components.JarvisHudCard
import com.example.ui.components.JarvisModuleTopBar
import com.example.ui.components.LanguageSelectorRow
import com.example.ui.theme.BorderGlow
import com.example.ui.theme.DeepCyanDim
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.SurfaceHud
import com.example.ui.theme.SurfaceHudElevated
import com.example.ui.theme.VoidNavy
import com.example.util.BiometricAuthHelper
import com.example.util.PhoneAssistantHelper
import com.example.util.SupportedPhoneApp
import com.example.util.VoiceManager
import com.example.viewmodel.PendingIntroduction
import com.example.viewmodel.PendingPhoneAction
import com.example.viewmodel.StreamUiState
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalAssistantScreen(
    prefs: UserPreferences,
    aiState: StreamUiState,
    voiceManager: VoiceManager,
    isListening: Boolean,
    isSpeaking: Boolean,
    pendingIntroduction: PendingIntroduction?,
    pendingPhoneAction: PendingPhoneAction?,
    onBack: () -> Unit,
    onSelectLanguage: (JarvisLanguage) -> Unit,
    onSendPrompt: (String, Boolean) -> Unit,
    onApproveIntroduction: (String, String) -> Unit,
    onDismissIntroduction: () -> Unit,
    onLaunchPhoneApp: (SupportedPhoneApp, String) -> Unit,
    onDismissPhoneAction: () -> Unit,
    onStatusMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val language = JarvisLanguage.fromCode(prefs.languageCode)
    var inputText by remember { mutableStateOf("") }
    var autoSpeak by remember { mutableStateOf(true) }
    var micNotice by remember { mutableStateOf<String?>(null) }

    val startVoiceAction = {
        if (isListening) {
            voiceManager.stopTapToTalk()
        } else {
            if (isSpeaking) voiceManager.stopSpeaking()
            voiceManager.startTapToTalk(
                language = language,
                onResult = { spoken ->
                    micNotice = null
                    inputText = spoken
                    onSendPrompt(spoken, autoSpeak)
                },
                onError = { err -> micNotice = err }
            )
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceAction()
        } else {
            micNotice = "Microphone permission is needed only when you tap the mic to talk."
        }
    }

    // Stop microphone immediately if user leaves this screen
    DisposableEffect(Unit) {
        onDispose {
            voiceManager.stopTapToTalk()
        }
    }

    val onTapMic = {
        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasMic) {
            startVoiceAction()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    JarvisHudBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                JarvisModuleTopBar(
                    title = "Personal AI Assistant",
                    subtitle = "Gemini AI • Tap-to-Talk • TTS",
                    onBack = onBack,
                    language = language
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .navigationBarsPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    LanguageSelectorRow(selected = language, onSelect = onSelectLanguage)

                    JarvisHudCard(highlighted = true) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            JarvisArcCoreOrb(
                                isListening = isListening,
                                isSpeaking = isSpeaking,
                                onTapToTalk = onTapMic
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Auto-speak replies (TTS)",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isSpeaking) {
                                        IconButton(
                                            onClick = { voiceManager.stopSpeaking() },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                Icons.Filled.VolumeOff,
                                                contentDescription = "Stop speaking",
                                                tint = ElectricCyan
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = autoSpeak,
                                        onCheckedChange = { autoSpeak = it }
                                    )
                                }
                            }
                        }
                    }

                    micNotice?.let { notice ->
                        Surface(
                            color = SurfaceHudElevated,
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = notice,
                                style = MaterialTheme.typography.bodySmall,
                                color = ElectricCyan,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (pendingIntroduction != null) {
                        IntroductionConsentBanner(
                            detectedName = pendingIntroduction.detectedName,
                            onApprove = { note ->
                                onApproveIntroduction(pendingIntroduction.detectedName, note)
                            },
                            onDismiss = onDismissIntroduction
                        )
                    }

                    if (pendingPhoneAction != null) {
                        PhoneActionBanner(
                            action = pendingPhoneAction,
                            onLaunch = {
                                onLaunchPhoneApp(pendingPhoneAction.app, pendingPhoneAction.query)
                                onDismissPhoneAction()
                            },
                            onDismiss = onDismissPhoneAction
                        )
                    }

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        label = { Text("Ask ${prefs.preferredName.ifBlank { "Shiva sir" }}'s JARVIS (${language.nativeName})") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("assistant_prompt_input"),
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    if (inputText.isNotBlank()) {
                                        val q = inputText
                                        inputText = ""
                                        onSendPrompt(q, autoSpeak)
                                    }
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("assistant_send_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send prompt",
                                    tint = ElectricCyan
                                )
                            }
                        }
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val quickPrompts = listOf(
                            "Hello JARVIS",
                            "Help me organize today's tasks",
                            "Give me a 20-minute study plan",
                            "Open Google Maps"
                        )
                        quickPrompts.forEach { sample ->
                            AssistChip(
                                onClick = {
                                    inputText = ""
                                    onSendPrompt(sample, autoSpeak)
                                },
                                label = { Text(sample, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }

                    AiResponseCard(
                        aiState = aiState,
                        onSpeak = { text ->
                            voiceManager.speak(
                                text = text,
                                language = language,
                                speed = prefs.ttsSpeed.toFloat(),
                                pitch = prefs.ttsPitch.toFloat(),
                                voiceName = prefs.ttsVoiceName
                            )
                        },
                        onCopyNotice = onStatusMessage
                    )
                }
            }
        }
    }
}

@Composable
fun FriendlyChatScreen(
    prefs: UserPreferences,
    chats: List<ChatMessage>,
    aiState: StreamUiState,
    voiceManager: VoiceManager,
    isListening: Boolean,
    pendingIntroduction: PendingIntroduction?,
    pendingPhoneAction: PendingPhoneAction?,
    sharedInboxText: String?,
    dynamicGreeting: String,
    onBack: () -> Unit,
    onSelectLanguage: (JarvisLanguage) -> Unit,
    onSendMessage: (String) -> Unit,
    onApproveIntroduction: (String, String) -> Unit,
    onDismissIntroduction: () -> Unit,
    onLaunchPhoneApp: (SupportedPhoneApp, String) -> Unit,
    onDismissPhoneAction: () -> Unit,
    onConsumeShared: () -> Unit
) {
    val context = LocalContext.current
    val language = JarvisLanguage.fromCode(prefs.languageCode)
    var messageInput by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(sharedInboxText) {
        if (!sharedInboxText.isNullOrBlank()) {
            messageInput = "Please help me with this shared content:\n$sharedInboxText"
            onConsumeShared()
        }
    }

    LaunchedEffect(chats.size) {
        if (chats.isNotEmpty()) {
            listState.animateScrollToItem(chats.size - 1)
        }
    }

    DisposableEffect(Unit) {
        onDispose { voiceManager.stopTapToTalk() }
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceManager.startTapToTalk(
                language = language,
                onResult = { spoken -> messageInput = spoken },
                onError = {}
            )
        }
    }

    JarvisHudBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                JarvisModuleTopBar(
                    title = "Friendly Chat",
                    subtitle = "Natural Companion • Context Aware",
                    onBack = onBack,
                    language = language
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxSize()
                ) {
                    LanguageSelectorRow(
                        selected = language,
                        onSelect = onSelectLanguage,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    if (pendingIntroduction != null) {
                        IntroductionConsentBanner(
                            detectedName = pendingIntroduction.detectedName,
                            onApprove = { note ->
                                onApproveIntroduction(pendingIntroduction.detectedName, note)
                            },
                            onDismiss = onDismissIntroduction
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    if (pendingPhoneAction != null) {
                        PhoneActionBanner(
                            action = pendingPhoneAction,
                            onLaunch = {
                                onLaunchPhoneApp(pendingPhoneAction.app, pendingPhoneAction.query)
                                onDismissPhoneAction()
                            },
                            onDismiss = onDismissPhoneAction
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        item {
                            JarvisHudCard(highlighted = true) {
                                Text(
                                    text = dynamicGreeting,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ElectricCyan
                                )
                                Text(
                                    text = "Friendly conversation mode is active in ${language.displayName}. Say \"Hello JARVIS, I am Rahul\" to test consent-based introductions.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        items(chats, key = { it.id.ifBlank { "${it.role}_${it.text.hashCode()}" } }) { msg ->
                            ChatBubbleItem(
                                message = msg,
                                onSpeak = {
                                    voiceManager.speak(
                                        text = msg.text,
                                        language = JarvisLanguage.fromCode(msg.languageCode),
                                        speed = prefs.ttsSpeed.toFloat(),
                                        pitch = prefs.ttsPitch.toFloat(),
                                        voiceName = prefs.ttsVoiceName
                                    )
                                }
                            )
                        }

                        when (aiState) {
                            StreamUiState.Loading -> item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(8.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("JARVIS is thinking…", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            is StreamUiState.Streaming -> item {
                                ChatBubbleItem(
                                    message = ChatMessage(role = "model", text = aiState.text),
                                    onSpeak = {}
                                )
                            }
                            is StreamUiState.Error -> item {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = aiState.message,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                            else -> {}
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = {
                                if (isListening) {
                                    voiceManager.stopTapToTalk()
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        voiceManager.startTapToTalk(
                                            language = language,
                                            onResult = { spoken -> messageInput = spoken },
                                            onError = {}
                                        )
                                    } else {
                                        micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("chat_mic_button")
                        ) {
                            Icon(
                                imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                                contentDescription = if (isListening) "Stop listening" else "Tap to talk",
                                tint = ElectricCyan
                            )
                        }

                        OutlinedTextField(
                            value = messageInput,
                            onValueChange = { messageInput = it },
                            placeholder = { Text("Message JARVIS…") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("friendly_chat_input"),
                            maxLines = 4
                        )

                        IconButton(
                            onClick = {
                                if (messageInput.isNotBlank()) {
                                    val msg = messageInput
                                    messageInput = ""
                                    onSendMessage(msg)
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("friendly_chat_send")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send message",
                                tint = ElectricCyan
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatHistoryScreen(
    prefs: UserPreferences,
    chats: List<ChatMessage>,
    onBack: () -> Unit,
    onSpeak: (String, JarvisLanguage) -> Unit,
    onClearHistory: () -> Unit,
    onStatusMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedLangFilter by remember { mutableStateOf<String?>(null) }
    var showConfirmClear by remember { mutableStateOf(false) }

    val filtered = remember(chats, searchQuery, selectedLangFilter) {
        chats.filter { msg ->
            val langMatch = selectedLangFilter == null || msg.languageCode == selectedLangFilter
            val queryMatch = searchQuery.isBlank() || msg.text.contains(searchQuery, ignoreCase = true)
            langMatch && queryMatch
        }.reversed()
    }

    if (showConfirmClear) {
        ConfirmationDialog(
            title = "Clear Chat History?",
            body = "This removes all saved cloud conversations with JARVIS for your account.",
            confirmLabel = "Clear All",
            onConfirm = {
                showConfirmClear = false
                if (prefs.requireBiometricForSensitive && context is FragmentActivity) {
                    BiometricAuthHelper.authenticateForSensitiveAction(
                        activity = context,
                        title = "Verify Identity",
                        subtitle = "Authenticate with PIN, fingerprint, or face before clearing chat history.",
                        onAuthenticated = onClearHistory,
                        onError = onStatusMessage
                    )
                } else {
                    onClearHistory()
                }
            },
            onDismiss = { showConfirmClear = false }
        )
    }

    JarvisHudBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                JarvisModuleTopBar(
                    title = "Chat History",
                    subtitle = "${chats.size} Cloud-Synced Messages",
                    onBack = onBack
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .navigationBarsPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Search conversation logs") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = selectedLangFilter == null,
                                onClick = { selectedLangFilter = null },
                                label = { Text("All") }
                            )
                            JarvisLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = selectedLangFilter == lang.code,
                                    onClick = { selectedLangFilter = lang.code },
                                    label = { Text(lang.code.uppercase()) }
                                )
                            }
                        }
                        if (chats.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { showConfirmClear = true },
                                modifier = Modifier.testTag("clear_history_button")
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Clear")
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        JarvisHudCard {
                            Text(
                                text = "No matching chat records yet. Start talking in Personal Assistant or Friendly Chat!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filtered, key = { it.id.ifBlank { it.text.hashCode().toString() } }) { msg ->
                                ChatBubbleItem(
                                    message = msg,
                                    onSpeak = { onSpeak(msg.text, JarvisLanguage.fromCode(msg.languageCode)) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleItem(
    message: ChatMessage,
    onSpeak: () -> Unit
) {
    val isModel = message.role == "model"
    val timeFormat = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
    val timeText = message.createdAt?.toDate()?.let { timeFormat.format(it) } ?: "Just now"

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isModel) Arrangement.Start else Arrangement.End
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isModel) SurfaceHudElevated else DeepCyanDim,
            border = BorderStroke(1.dp, if (isModel) ElectricCyan.copy(alpha = 0.45f) else BorderGlow),
            modifier = Modifier.fillMaxWidth(0.9f)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isModel) "JARVIS • $timeText" else "YOU • $timeText",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isModel) ElectricCyan else Color.White.copy(alpha = 0.85f)
                    )
                    if (isModel) {
                        IconButton(
                            onClick = onSpeak,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Filled.VolumeUp,
                                contentDescription = "Speak reply",
                                tint = ElectricCyan,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun AiResponseCard(
    aiState: StreamUiState,
    onSpeak: (String) -> Unit,
    onCopyNotice: (String) -> Unit
) {
    when (aiState) {
        StreamUiState.Idle -> {
            JarvisHudCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = ElectricCyan)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Ready for voice or text command", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    text = "Tap the glowing core orb to speak in English, Telugu, or Hindi, or type a request above.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        StreamUiState.Loading -> {
            JarvisHudCard(highlighted = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Processing with Gemini AI…", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        is StreamUiState.Streaming -> {
            JarvisHudCard(highlighted = true) {
                Text("JARVIS", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                Text(aiState.text, style = MaterialTheme.typography.bodyLarge)
            }
        }
        is StreamUiState.Success -> {
            JarvisHudCard(highlighted = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("JARVIS", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                    IconButton(onClick = { onSpeak(aiState.text) }) {
                        Icon(Icons.Filled.VolumeUp, contentDescription = "Speak reply", tint = ElectricCyan)
                    }
                }
                Text(aiState.text, style = MaterialTheme.typography.bodyLarge)
            }
        }
        is StreamUiState.Error -> {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = aiState.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }
}

@Composable
private fun IntroductionConsentBanner(
    detectedName: String,
    onApprove: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var note by remember { mutableStateOf("") }
    JarvisHudCard(highlighted = true) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = ElectricCyan)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Nice to meet you, $detectedName!",
                style = MaterialTheme.typography.titleMedium,
                color = ElectricCyan
            )
        }
        Text(
            text = "Would you like JARVIS to remember $detectedName? Only their name and your approved note are saved (never voiceprints or audio).",
            style = MaterialTheme.typography.bodySmall
        )
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Optional approved note (e.g., Colleague)") },
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onApprove(note) },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidNavy),
                modifier = Modifier.testTag("approve_intro_consent_button")
            ) {
                Text("Yes, Remember")
            }
            OutlinedButton(onClick = onDismiss) {
                Text("No Thanks")
            }
        }
    }
}

@Composable
private fun PhoneActionBanner(
    action: PendingPhoneAction,
    onLaunch: () -> Unit,
    onDismiss: () -> Unit
) {
    JarvisHudCard(highlighted = true) {
        Text(
            text = "Confirm Phone Action: ${action.app.displayName}",
            style = MaterialTheme.typography.titleMedium,
            color = ElectricCyan
        )
        Text(
            text = "Tap Launch to open ${action.app.displayName} (${action.app.description}).",
            style = MaterialTheme.typography.bodySmall
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onLaunch,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidNavy)
            ) {
                Icon(Icons.Filled.Launch, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Launch ${action.app.displayName}")
            }
            OutlinedButton(onClick = onDismiss) {
                Text("Dismiss")
            }
        }
    }
}

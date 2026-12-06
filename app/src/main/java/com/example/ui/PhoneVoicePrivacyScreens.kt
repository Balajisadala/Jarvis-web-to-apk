package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Launch
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.example.model.JarvisLanguage
import com.example.model.UserPreferences
import com.example.model.VoiceProfile
import com.example.model.VoiceSourceType
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.HudBadgePill
import com.example.ui.components.JarvisHudBackground
import com.example.ui.components.JarvisHudCard
import com.example.ui.components.JarvisModuleTopBar
import com.example.ui.components.LanguageSelectorRow
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.VoidNavy
import com.example.util.BiometricAuthHelper
import com.example.util.PhoneAssistantHelper
import com.example.util.SupportedPhoneApp
import com.example.util.TtsVoiceOption
import com.example.util.VoiceManager

@Composable
fun PhoneAppsScreen(
    prefs: UserPreferences,
    sharedInboxText: String?,
    onBack: () -> Unit,
    onAskSharedInChat: () -> Unit,
    onDismissShared: () -> Unit,
    onStatusMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var queryText by remember { mutableStateOf("") }
    var pendingConfirmApp by remember { mutableStateOf<SupportedPhoneApp?>(null) }

    if (pendingConfirmApp != null) {
        val targetApp = pendingConfirmApp!!
        ConfirmationDialog(
            title = "Open ${targetApp.displayName}?",
            body = "Confirm launching ${targetApp.displayName}. JARVIS will not access private app data.",
            confirmLabel = "Open ${targetApp.displayName}",
            onConfirm = {
                pendingConfirmApp = null
                val launch = {
                    val res = PhoneAssistantHelper.launchSupportedApp(context, targetApp, queryText)
                    onStatusMessage(res.message)
                }
                if (prefs.requireBiometricForSensitive && context is FragmentActivity) {
                    BiometricAuthHelper.authenticateForSensitiveAction(
                        activity = context,
                        title = "Confirm Sensitive App Launch",
                        subtitle = "Verify PIN, fingerprint, or face to open ${targetApp.displayName}.",
                        onAuthenticated = launch,
                        onError = onStatusMessage
                    )
                } else {
                    launch()
                }
            },
            onDismiss = { pendingConfirmApp = null }
        )
    }

    JarvisHudBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                JarvisModuleTopBar(
                    title = "Phone Apps",
                    subtitle = "Maps • YouTube • Camera • Browser • Share",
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
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!sharedInboxText.isNullOrBlank()) {
                        JarvisHudCard(highlighted = true) {
                            Text("Shared Content from Another App", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                            Text(sharedInboxText, style = MaterialTheme.typography.bodyMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onAskSharedInChat,
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidNavy)
                                ) {
                                    Text("Analyze in Friendly Chat")
                                }
                                OutlinedButton(onClick = onDismissShared) { Text("Clear") }
                            }
                        }
                    }

                    JarvisHudCard {
                        OutlinedTextField(
                            value = queryText,
                            onValueChange = { queryText = it },
                            label = { Text("Optional search / destination / URL") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("phone_app_query_input")
                        )
                    }

                    SupportedPhoneApp.entries.forEach { app ->
                        JarvisHudCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Apps, contentDescription = null, tint = ElectricCyan)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(app.displayName, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            app.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Button(
                                    onClick = {
                                        if (app.requiresConfirmation) {
                                            pendingConfirmApp = app
                                        } else {
                                            val res = PhoneAssistantHelper.launchSupportedApp(context, app, queryText)
                                            onStatusMessage(res.message)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidNavy),
                                    modifier = Modifier.testTag("launch_${app.name.lowercase()}")
                                ) {
                                    Icon(Icons.Filled.Launch, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Open")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceStudioScreen(
    prefs: UserPreferences,
    voiceProfiles: List<VoiceProfile>,
    availableVoices: List<TtsVoiceOption>,
    isRecordingStudio: Boolean,
    playingFileName: String?,
    voiceManager: VoiceManager,
    onBack: () -> Unit,
    onSaveTtsSettings: (JarvisLanguage, String, Float, Float) -> Unit,
    onAddVoiceProfile: (String, String, VoiceSourceType, Boolean, String, Long) -> Unit,
    onDeleteVoiceProfile: (VoiceProfile) -> Unit,
    onStatusMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedLang by remember(prefs.languageCode) { mutableStateOf(JarvisLanguage.fromCode(prefs.languageCode)) }
    var selectedVoiceName by remember(prefs.ttsVoiceName) { mutableStateOf(prefs.ttsVoiceName) }
    var speed by remember(prefs.ttsSpeed) { mutableFloatStateOf(prefs.ttsSpeed.toFloat()) }
    var pitch by remember(prefs.ttsPitch) { mutableFloatStateOf(prefs.ttsPitch.toFloat()) }
    var voiceDropdownExpanded by remember { mutableStateOf(false) }

    var clipLabel by remember { mutableStateOf("") }
    var consentConfirmed by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<VoiceProfile?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            if (isRecordingStudio) {
                voiceManager.stopStudioRecording(discard = true)
            }
            voiceManager.stopPreviewPlayback()
        }
    }

    val recordMicLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceManager.startStudioRecording()
                .onSuccess { onStatusMessage("Recording authorized sample… Tap Stop to save.") }
                .onFailure { onStatusMessage(it.localizedMessage ?: "Failed to start recording.") }
        } else {
            onStatusMessage("Microphone permission is needed to record an authorized voice sample.")
        }
    }

    val uploadAudioLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            voiceManager.importAudioFromUri(uri)
                .onSuccess { (fileName, durationMs) ->
                    val label = clipLabel.trim().ifBlank { "Uploaded Voice Sample" }
                    onAddVoiceProfile(
                        label,
                        selectedLang.code,
                        VoiceSourceType.UPLOADED,
                        true,
                        fileName,
                        durationMs
                    )
                    clipLabel = ""
                }
                .onFailure { onStatusMessage(it.localizedMessage ?: "Audio upload failed.") }
        }
    }

    if (deleteCandidate != null) {
        val target = deleteCandidate!!
        ConfirmationDialog(
            title = "Delete Audio Sample?",
            body = "Removes '${target.label}' from both local device storage and your cloud index.",
            confirmLabel = "Delete Audio",
            onConfirm = {
                deleteCandidate = null
                voiceManager.deleteLocalAudioFile(target.localFileName)
                onDeleteVoiceProfile(target)
            },
            onDismiss = { deleteCandidate = null }
        )
    }

    JarvisHudBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                JarvisModuleTopBar(
                    title = "Voice Studio",
                    subtitle = "TTS Voices • Speed • Pitch • Authorized Audio",
                    onBack = onBack,
                    language = selectedLang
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
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    JarvisHudCard(highlighted = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = ElectricCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Built-In TTS Voice & Calibration", style = MaterialTheme.typography.titleMedium)
                        }

                        LanguageSelectorRow(selected = selectedLang, onSelect = { selectedLang = it })

                        ExposedDropdownMenuBox(
                            expanded = voiceDropdownExpanded,
                            onExpandedChange = { voiceDropdownExpanded = it }
                        ) {
                            val selectedLabel = availableVoices
                                .firstOrNull { it.name == selectedVoiceName }
                                ?.displayLabel
                                ?: "System Default (${selectedLang.displayName})"
                            OutlinedTextField(
                                value = selectedLabel,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Built-in TTS Voice") },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = voiceDropdownExpanded)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(
                                expanded = voiceDropdownExpanded,
                                onDismissRequest = { voiceDropdownExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("System Default (${selectedLang.displayName})") },
                                    onClick = {
                                        selectedVoiceName = ""
                                        voiceDropdownExpanded = false
                                    }
                                )
                                availableVoices.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option.displayLabel) },
                                        onClick = {
                                            selectedVoiceName = option.name
                                            voiceDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Text("Speaking Speed: ${String.format("%.2fx", speed)}", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = speed,
                            onValueChange = { speed = it },
                            valueRange = 0.5f..2.0f
                        )

                        Text("Voice Pitch: ${String.format("%.2fx", pitch)}", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = pitch,
                            onValueChange = { pitch = it },
                            valueRange = 0.5f..2.0f
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    val sample = PhoneAssistantHelper.buildOwnerGreeting(
                                        prefs.preferredName.ifBlank { "Shiva sir" },
                                        selectedLang
                                    )
                                    voiceManager.speak(sample, selectedLang, speed, pitch, selectedVoiceName)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tts_preview_button")
                            ) {
                                Icon(Icons.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Preview TTS")
                            }

                            Button(
                                onClick = { onSaveTtsSettings(selectedLang, selectedVoiceName, speed, pitch) },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidNavy),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("save_tts_button")
                            ) {
                                Text("Save Voice Config")
                            }
                        }
                    }

                    JarvisHudCard {
                        Text("Authorized Voice Recording & Audio Upload", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Never clone or record another person's voice without their explicit consent. Uploaded/recorded clips stay privately on your device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedTextField(
                            value = clipLabel,
                            onValueChange = { clipLabel = it },
                            label = { Text("Voice Clip Label (e.g., My Custom Greeting)") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = consentConfirmed,
                                onCheckedChange = { consentConfirmed = it },
                                modifier = Modifier.testTag("voice_consent_checkbox")
                            )
                            Text(
                                text = "I confirm this is my own voice or I have explicit owner authorization.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    if (isRecordingStudio) {
                                        val saved = voiceManager.stopStudioRecording(discard = false)
                                        if (saved != null) {
                                            val label = clipLabel.trim().ifBlank { "Authorized Recording" }
                                            onAddVoiceProfile(
                                                label,
                                                selectedLang.code,
                                                VoiceSourceType.RECORDED,
                                                true,
                                                saved.first,
                                                saved.second
                                            )
                                            clipLabel = ""
                                        }
                                    } else if (consentConfirmed) {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            voiceManager.startStudioRecording()
                                        } else {
                                            recordMicLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                },
                                enabled = isRecordingStudio || consentConfirmed,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isRecordingStudio) CrimsonAlert else ElectricCyan,
                                    contentColor = if (isRecordingStudio) Color.White else VoidNavy
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("studio_record_button")
                            ) {
                                Icon(
                                    if (isRecordingStudio) Icons.Filled.Stop else Icons.Filled.Mic,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isRecordingStudio) "Stop & Save" else "Record")
                            }

                            OutlinedButton(
                                onClick = { uploadAudioLauncher.launch(arrayOf("audio/*")) },
                                enabled = consentConfirmed && !isRecordingStudio,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("studio_upload_button")
                            ) {
                                Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Upload Audio")
                            }
                        }
                    }

                    Text(
                        text = "SAVED AUTHORIZED AUDIO (${voiceProfiles.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan
                    )

                    if (voiceProfiles.isEmpty()) {
                        JarvisHudCard {
                            Text(
                                text = "No audio samples saved yet. Confirm authorization above to record or upload a clip.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        voiceProfiles.forEach { profile ->
                            val isPlaying = playingFileName == profile.localFileName
                            JarvisHudCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(profile.label, style = MaterialTheme.typography.titleMedium)
                                        HudBadgePill(
                                            label = "${profile.sourceType} • ${profile.durationMs / 1000}s",
                                            active = isPlaying
                                        )
                                    }
                                    Row {
                                        IconButton(
                                            onClick = {
                                                voiceManager.togglePreviewPlayback(profile.localFileName, onStatusMessage)
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                                contentDescription = if (isPlaying) "Stop preview" else "Play preview",
                                                tint = if (isPlaying) EmeraldSafe else ElectricCyan
                                            )
                                        }
                                        IconButton(
                                            onClick = { deleteCandidate = profile },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete audio", tint = CrimsonAlert)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PrivacyAndSettingsScreen(
    prefs: UserPreferences,
    userEmail: String?,
    onBack: () -> Unit,
    onUpdatePrefs: ((UserPreferences) -> UserPreferences, String) -> Unit,
    onSignOut: () -> Unit
) {
    JarvisHudBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                JarvisModuleTopBar(
                    title = "Privacy & Settings",
                    subtitle = "Security Guarantees & OS Controls",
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
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    JarvisHudCard(highlighted = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = ElectricCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("JARVIS 3.0 Security Architecture", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "• No voice-only phone unlocking.\n" +
                                "• No hidden microphone activation or continuous recording.\n" +
                                "• No unauthorized voice identification or voiceprint cloning.\n" +
                                "• No access to passwords or private third-party app data.\n" +
                                "• No Android background restriction bypasses.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    JarvisHudCard {
                        Text("Feature Controls", style = MaterialTheme.typography.titleMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Require PIN / Biometric for sensitive actions", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = prefs.requireBiometricForSensitive,
                                onCheckedChange = { req ->
                                    onUpdatePrefs(
                                        { it.copy(requireBiometricForSensitive = req) },
                                        "Biometric protection updated."
                                    )
                                }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Enable Floating JARVIS Shortcut", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = prefs.backgroundShortcutEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdatePrefs(
                                        { it.copy(backgroundShortcutEnabled = enabled) },
                                        "Shortcut preference updated."
                                    )
                                }
                            )
                        }
                    }

                    JarvisHudCard {
                        Text("Manual Android OS Settings & Limitations", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                        Text(
                            text = "• Lock Screen Notifications: Enable 'Show sensitive content only when unlocked' in Android Settings > Notifications.\n" +
                                "• Biometric/PIN Auth: Configure a screen lock in Android Settings > Security & Privacy.\n" +
                                "• Background Restrictions: Android battery optimization may pause background services on idle devices; users control Start/Stop manually in Background Mode.\n" +
                                "• Offline Speech/TTS: Telugu/Hindi offline voice packs can be downloaded in Android Settings > System > Languages & input > Speech.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    JarvisHudCard {
                        Text("Account", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Signed in as: ${userEmail ?: "Google Account"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sign_out_button")
                        ) {
                            Icon(Icons.Filled.Logout, contentDescription = null, tint = CrimsonAlert, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sign Out", color = CrimsonAlert)
                        }
                    }
                }
            }
        }
    }
}

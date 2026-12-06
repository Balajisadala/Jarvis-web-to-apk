package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.fragment.app.FragmentActivity
import com.example.model.UserPreferences
import com.example.service.JarvisForegroundService
import com.example.service.NotificationHelper
import com.example.ui.components.HudBadgePill
import com.example.ui.components.JarvisHudBackground
import com.example.ui.components.JarvisHudCard
import com.example.ui.components.JarvisModuleTopBar
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.VoidNavy
import com.example.util.BiometricAuthHelper
import com.example.viewmodel.StreamUiState

@Composable
fun BackgroundModeScreen(
    prefs: UserPreferences,
    isServiceRunning: Boolean,
    onBack: () -> Unit,
    onToggleFloatingShortcut: (Boolean) -> Unit,
    onStatusMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            JarvisForegroundService.start(context)
            onStatusMessage("JARVIS Background Assistant started with persistent notification.")
        } else {
            // Foreground service can still start, though Android hides notification if denied
            JarvisForegroundService.start(context)
            onStatusMessage("Service started. Enable Notifications in Android Settings to view the persistent bar.")
        }
    }

    JarvisHudBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                JarvisModuleTopBar(
                    title = "Background Mode",
                    subtitle = "User-Controlled Foreground Service",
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
                    JarvisHudCard(highlighted = isServiceRunning) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.Layers,
                                    contentDescription = null,
                                    tint = if (isServiceRunning) EmeraldSafe else ElectricCyan
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isServiceRunning) "Assistant Service Active" else "Assistant Service Stopped",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            HudBadgePill(
                                label = if (isServiceRunning) "RUNNING" else "OFF",
                                active = isServiceRunning
                            )
                        }
                        Text(
                            text = "Shows a persistent notification so JARVIS stays ready when you switch apps. Never records secretly or listens in the background.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !NotificationHelper.hasNotificationPermission(context)
                                    ) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        JarvisForegroundService.start(context)
                                        onStatusMessage("JARVIS Background Assistant started.")
                                    }
                                },
                                enabled = !isServiceRunning,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricCyan,
                                    contentColor = VoidNavy
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("start_assistant_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Start Assistant")
                            }

                            OutlinedButton(
                                onClick = {
                                    JarvisForegroundService.stop(context)
                                    onStatusMessage("JARVIS Background Assistant stopped.")
                                },
                                enabled = isServiceRunning,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("stop_assistant_button")
                            ) {
                                Icon(
                                    Icons.Filled.Stop,
                                    contentDescription = null,
                                    tint = CrimsonAlert,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Stop Assistant")
                            }
                        }
                    }

                    JarvisHudCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Floating JARVIS Shortcut",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Displays an in-app quick-launch JARVIS orb button across modules for instant voice or chat access.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prefs.backgroundShortcutEnabled,
                                onCheckedChange = onToggleFloatingShortcut,
                                modifier = Modifier.testTag("floating_shortcut_switch")
                            )
                        }
                    }

                    JarvisHudCard {
                        Text(
                            text = "Android Microphone & Background Safeguards",
                            style = MaterialTheme.typography.titleMedium,
                            color = ElectricCyan
                        )
                        Text(
                            text = "• Microphone is never opened by the background service.\n" +
                                "• Speech recognition activates only when you explicitly tap the Talk orb or Mic button, and stops immediately when you cancel or leave.\n" +
                                "• Foreground service uses Android's standard dataSync notification channel without bypassing OS battery optimizations.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LockScreenCompanionScreen(
    prefs: UserPreferences,
    lockSafeAiState: StreamUiState,
    onBack: () -> Unit,
    onUpdatePrefs: ((UserPreferences) -> UserPreferences, String) -> Unit,
    onRunSafeCommand: (String) -> Unit,
    onStatusMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val securityStatus = remember(context) { BiometricAuthHelper.inspectSecurityStatus(context) }
    var safeCommandInput by remember { mutableStateOf("") }
    var sensitiveUnlocked by remember { mutableStateOf(false) }

    JarvisHudBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                JarvisModuleTopBar(
                    title = "Lock Screen Companion",
                    subtitle = "Safe Commands • Biometric Gate",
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = ElectricCyan)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Device Security Status", style = MaterialTheme.typography.titleMedium)
                            }
                            HudBadgePill(
                                label = if (securityStatus.isDeviceSecure) "PIN/BIOMETRIC SET" else "NO SCREEN LOCK",
                                active = securityStatus.isDeviceSecure
                            )
                        }
                        Text(
                            text = "• Never attempts to bypass the Android lock screen.\n" +
                                "• Never unlocks the phone via voice recognition alone.\n" +
                                "• Private chat content and personal contacts stay hidden on the lock screen.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Enable Lock Screen Companion", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = prefs.lockScreenCompanionEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdatePrefs(
                                        { it.copy(lockScreenCompanionEnabled = enabled) },
                                        if (enabled) "Lock Screen Companion enabled." else "Lock Screen Companion disabled."
                                    )
                                }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Hide private chat content on lock screen", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = prefs.lockScreenHidePrivate,
                                onCheckedChange = { hide ->
                                    onUpdatePrefs(
                                        { it.copy(lockScreenHidePrivate = hide) },
                                        if (hide) "Private notifications redacted on lock screen." else "Lock screen redaction relaxed."
                                    )
                                }
                            )
                        }

                        Button(
                            onClick = {
                                val (_, msg) = NotificationHelper.postLockScreenCompanionNotification(context, prefs)
                                onStatusMessage(msg)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidNavy),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Publish Lock-Screen Safe Notification")
                        }
                    }

                    JarvisHudCard {
                        Text(
                            text = "Non-Sensitive Safe Command Sandbox",
                            style = MaterialTheme.typography.titleMedium,
                            color = ElectricCyan
                        )
                        Text(
                            text = "Runs Gemini without private chat history or saved contacts—safe for quick general questions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "Give a 1-line motivational focus tip",
                                "Convert 25 km to miles",
                                "What is a quick breathing exercise?"
                            ).forEach { cmd ->
                                AssistChip(
                                    onClick = { onRunSafeCommand(cmd) },
                                    label = { Text(cmd, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = safeCommandInput,
                            onValueChange = { safeCommandInput = it },
                            label = { Text("Try a non-sensitive command") },
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        if (safeCommandInput.isNotBlank()) {
                                            val cmd = safeCommandInput
                                            safeCommandInput = ""
                                            onRunSafeCommand(cmd)
                                        }
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send safe command", tint = ElectricCyan)
                                }
                            }
                        )
                        when (lockSafeAiState) {
                            StreamUiState.Loading -> CircularProgressIndicator(modifier = Modifier.size(20.dp))
                            is StreamUiState.Streaming -> Text(lockSafeAiState.text, style = MaterialTheme.typography.bodyMedium)
                            is StreamUiState.Success -> Text(lockSafeAiState.text, style = MaterialTheme.typography.bodyMedium)
                            is StreamUiState.Error -> Text(lockSafeAiState.message, color = CrimsonAlert, style = MaterialTheme.typography.bodySmall)
                            StreamUiState.Idle -> {}
                        }
                    }

                    JarvisHudCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Fingerprint, contentDescription = null, tint = ElectricCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Biometric / PIN Gate for Sensitive Actions", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = if (sensitiveUnlocked) {
                                "Verified! Sensitive actions are temporarily unlocked for this session."
                            } else {
                                "Android PIN, fingerprint, or face authentication is required before accessing private actions."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (sensitiveUnlocked) EmeraldSafe else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = {
                                val activity = context as? FragmentActivity
                                if (activity != null) {
                                    BiometricAuthHelper.authenticateForSensitiveAction(
                                        activity = activity,
                                        title = "JARVIS Sensitive Action Auth",
                                        subtitle = "Verify with Android PIN, fingerprint, or face.",
                                        onAuthenticated = {
                                            sensitiveUnlocked = true
                                            onStatusMessage("Biometric/PIN verification succeeded.")
                                        },
                                        onError = { err -> onStatusMessage(err) }
                                    )
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidNavy),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("verify_biometric_button")
                        ) {
                            Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Verify with PIN / Fingerprint / Face")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SmartNotificationsScreen(
    prefs: UserPreferences,
    onBack: () -> Unit,
    onUpdatePrefs: ((UserPreferences) -> UserPreferences, String) -> Unit,
    onStatusMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var testTitle by remember { mutableStateOf("Daily Focus Check-In") }
    var testBody by remember { mutableStateOf("Hello ${prefs.preferredName.ifBlank { "Shiva sir" }}, ready for your next 25-minute block?") }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val (_, msg) = NotificationHelper.postSmartSuggestionNotification(context, testTitle, testBody, prefs)
            onStatusMessage(msg)
        } else {
            onStatusMessage("POST_NOTIFICATIONS permission denied.")
        }
    }

    JarvisHudBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                JarvisModuleTopBar(
                    title = "Smart Notifications",
                    subtitle = "Lock Privacy • Quiet Hours • DND",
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
                            Icon(Icons.Filled.VisibilityOff, contentDescription = null, tint = ElectricCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Lock Screen Redaction Preview", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = if (prefs.lockScreenHidePrivate) {
                                "On Lock Screen: \"JARVIS Notification — Unlock device to view your personal suggestion.\""
                            } else {
                                "On Lock Screen: Full suggestion text is shown publicly."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = ElectricCyan
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Hide private details on lock screen", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = prefs.lockScreenHidePrivate,
                                onCheckedChange = { hide ->
                                    onUpdatePrefs(
                                        { it.copy(lockScreenHidePrivate = hide) },
                                        "Lock screen notification privacy updated."
                                    )
                                }
                            )
                        }
                    }

                    JarvisHudCard {
                        Text("Send User-Approved Smart Notification", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = testTitle,
                            onValueChange = { testTitle = it },
                            label = { Text("Notification Title") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = testBody,
                            onValueChange = { testBody = it },
                            label = { Text("Private Body (Hidden on Lock Screen)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !NotificationHelper.hasNotificationPermission(context)
                                ) {
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    val (_, msg) = NotificationHelper.postSmartSuggestionNotification(
                                        context,
                                        testTitle,
                                        testBody,
                                        prefs
                                    )
                                    onStatusMessage(msg)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidNavy),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("send_smart_notification_button")
                        ) {
                            Text("Send Smart Notification Now")
                        }
                    }
                }
            }
        }
    }
}

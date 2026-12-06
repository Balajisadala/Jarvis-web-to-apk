package com.example.ui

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.JarvisLanguage
import com.example.model.SavedContact
import com.example.model.SmartSuggestion
import com.example.model.SuggestionCategory
import com.example.model.SuggestionFrequency
import com.example.model.UserPreferences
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
import com.example.util.PhoneAssistantHelper
import com.example.viewmodel.StreamUiState

@Composable
fun OwnerGreetingScreen(
    prefs: UserPreferences,
    onBack: () -> Unit,
    onSaveGreetingSettings: (String, JarvisLanguage, Boolean, Boolean) -> Unit,
    onSpeakGreeting: (String, JarvisLanguage) -> Unit
) {
    var ownerName by remember(prefs.preferredName) { mutableStateOf(prefs.preferredName.ifBlank { "Shiva sir" }) }
    var selectedLang by remember(prefs.languageCode) { mutableStateOf(JarvisLanguage.fromCode(prefs.languageCode)) }
    var greetingEnabled by remember(prefs.greetingEnabled) { mutableStateOf(prefs.greetingEnabled) }
    var friendlyMode by remember(prefs.friendlyModeEnabled) { mutableStateOf(prefs.friendlyModeEnabled) }

    val previewGreeting = PhoneAssistantHelper.buildOwnerGreeting(ownerName, selectedLang)

    JarvisHudBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                JarvisModuleTopBar(
                    title = "Owner Greeting",
                    subtitle = "Preferred Name & Multilingual Style",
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
                            Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = ElectricCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Live Greeting Preview", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = previewGreeting,
                            style = MaterialTheme.typography.headlineSmall,
                            color = ElectricCyan
                        )
                        OutlinedButton(
                            onClick = { onSpeakGreeting(previewGreeting, selectedLang) },
                            modifier = Modifier.testTag("test_owner_greeting_speak")
                        ) {
                            Icon(Icons.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Speak Greeting")
                        }
                    }

                    JarvisHudCard {
                        OutlinedTextField(
                            value = ownerName,
                            onValueChange = { ownerName = it },
                            label = { Text("Preferred Owner Name") },
                            supportingText = { Text("Default: Shiva sir") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("owner_name_input")
                        )

                        Text("Response Language", style = MaterialTheme.typography.titleSmall)
                        LanguageSelectorRow(
                            selected = selectedLang,
                            onSelect = { selectedLang = it }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Show personalized greeting on launch", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = greetingEnabled, onCheckedChange = { greetingEnabled = it })
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Friendly natural conversation mode", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = friendlyMode, onCheckedChange = { friendlyMode = it })
                        }

                        Button(
                            onClick = {
                                onSaveGreetingSettings(
                                    ownerName.trim().ifBlank { "Shiva sir" },
                                    selectedLang,
                                    greetingEnabled,
                                    friendlyMode
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidNavy),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_owner_greeting_button")
                        ) {
                            Text("Save Greeting Preferences")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartSuggestionsScreen(
    prefs: UserPreferences,
    suggestions: List<SmartSuggestion>,
    genState: StreamUiState,
    onBack: () -> Unit,
    onUpdatePrefs: ((UserPreferences) -> UserPreferences, String) -> Unit,
    onGenerateAiSuggestions: () -> Unit,
    onAddManualSuggestion: (SuggestionCategory, String, String) -> Unit,
    onToggleComplete: (SmartSuggestion) -> Unit,
    onDismissSuggestion: (SmartSuggestion) -> Unit,
    onClearHistory: () -> Unit
) {
    var weatherCity by remember(prefs.weatherCity) { mutableStateOf(prefs.weatherCity) }
    var startHour by remember(prefs.quietStartHour) { mutableFloatStateOf(prefs.quietStartHour.toFloat()) }
    var endHour by remember(prefs.quietEndHour) { mutableFloatStateOf(prefs.quietEndHour.toFloat()) }
    var customTitle by remember { mutableStateOf("") }
    var customBody by remember { mutableStateOf("") }
    var customCategory by remember { mutableStateOf(SuggestionCategory.REMINDER) }
    var showConfirmClear by remember { mutableStateOf(false) }

    if (showConfirmClear) {
        ConfirmationDialog(
            title = "Clear Suggestion History?",
            body = "Deletes all stored reminders, study tips, and daily recommendations.",
            confirmLabel = "Clear All",
            onConfirm = {
                showConfirmClear = false
                onClearHistory()
            },
            onDismiss = { showConfirmClear = false }
        )
    }

    val activeSuggestions = remember(suggestions) { suggestions.filter { !it.dismissed } }

    JarvisHudBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                JarvisModuleTopBar(
                    title = "Smart Suggestions",
                    subtitle = "Reminders • Study • Quiet Hours • DND",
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
                            Text("Enable Proactive Suggestions", style = MaterialTheme.typography.titleMedium)
                            Switch(
                                checked = prefs.suggestionsEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdatePrefs(
                                        { it.copy(suggestionsEnabled = enabled) },
                                        if (enabled) "Smart Suggestions enabled." else "Smart Suggestions paused."
                                    )
                                }
                            )
                        }

                        Text("Notification Frequency", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SuggestionFrequency.entries.forEach { freq ->
                                FilterChip(
                                    selected = prefs.suggestionFrequency == freq.name,
                                    onClick = {
                                        onUpdatePrefs(
                                            { it.copy(suggestionFrequency = freq.name) },
                                            "Frequency set to ${freq.label}"
                                        )
                                    },
                                    label = { Text(freq.name) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Quiet Hours (${startHour.toInt()}:00 – ${endHour.toInt()}:00)", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = prefs.quietHoursEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdatePrefs({ it.copy(quietHoursEnabled = enabled) }, "Quiet Hours updated.")
                                }
                            )
                        }

                        if (prefs.quietHoursEnabled) {
                            Text("Start Hour: ${startHour.toInt()}:00", style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = startHour,
                                onValueChange = { startHour = it },
                                onValueChangeFinished = {
                                    onUpdatePrefs({ it.copy(quietStartHour = startHour.toLong()) }, "Quiet start hour saved.")
                                },
                                valueRange = 0f..23f,
                                steps = 22
                            )
                            Text("End Hour: ${endHour.toInt()}:00", style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = endHour,
                                onValueChange = { endHour = it },
                                onValueChangeFinished = {
                                    onUpdatePrefs({ it.copy(quietEndHour = endHour.toLong()) }, "Quiet end hour saved.")
                                },
                                valueRange = 0f..23f,
                                steps = 22
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Respect Android Do Not Disturb", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = prefs.dndRespectEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdatePrefs({ it.copy(dndRespectEnabled = enabled) }, "DND setting saved.")
                                }
                            )
                        }

                        OutlinedTextField(
                            value = weatherCity,
                            onValueChange = { weatherCity = it },
                            label = { Text("Configured City for Weather Context") },
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                OutlinedButton(onClick = {
                                    onUpdatePrefs({ it.copy(weatherCity = weatherCity.trim()) }, "City updated.")
                                }) {
                                    Text("Save")
                                }
                            }
                        )

                        Button(
                            onClick = onGenerateAiSuggestions,
                            enabled = prefs.suggestionsEnabled && genState !is StreamUiState.Loading,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidNavy),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("generate_suggestions_button")
                        ) {
                            if (genState is StreamUiState.Loading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = VoidNavy, strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Generating…")
                            } else {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Generate Personalized Suggestions")
                            }
                        }

                        if (genState is StreamUiState.Error) {
                            Text(genState.message, color = CrimsonAlert, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    JarvisHudCard {
                        Text("Add Custom Reminder / Task", style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SuggestionCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = customCategory == cat,
                                    onClick = { customCategory = cat },
                                    label = { Text(cat.name) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = customTitle,
                            onValueChange = { customTitle = it },
                            label = { Text("Title") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = customBody,
                            onValueChange = { customBody = it },
                            label = { Text("Details") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (customTitle.isNotBlank() && customBody.isNotBlank()) {
                                    onAddManualSuggestion(customCategory, customTitle, customBody)
                                    customTitle = ""
                                    customBody = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidNavy),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Reminder")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ACTIVE SUGGESTIONS (${activeSuggestions.size})", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                        if (suggestions.isNotEmpty()) {
                            OutlinedButton(onClick = { showConfirmClear = true }) {
                                Text("Clear History")
                            }
                        }
                    }

                    if (activeSuggestions.isEmpty()) {
                        JarvisHudCard {
                            Text(
                                text = "No active suggestions yet. Generate personalized tips with Gemini AI or add a reminder above.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        activeSuggestions.forEach { item ->
                            JarvisHudCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    HudBadgePill(label = item.category, active = !item.completed)
                                    Row {
                                        IconButton(
                                            onClick = { onToggleComplete(item) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                Icons.Filled.CheckCircle,
                                                contentDescription = "Mark completed",
                                                tint = if (item.completed) EmeraldSafe else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDismissSuggestion(item) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                Icons.Filled.DeleteOutline,
                                                contentDescription = "Dismiss suggestion",
                                                tint = CrimsonAlert
                                            )
                                        }
                                    }
                                }
                                Text(item.title, style = MaterialTheme.typography.titleMedium)
                                Text(item.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PeopleMemoryScreen(
    contacts: List<SavedContact>,
    onBack: () -> Unit,
    onAddContact: (String, String, String, Boolean) -> Unit,
    onUpdateContact: (String, String, String, String) -> Unit,
    onDeleteContact: (String) -> Unit,
    onSpeakGreeting: (String, JarvisLanguage) -> Unit
) {
    var nameInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }
    var langInput by remember { mutableStateOf(JarvisLanguage.ENGLISH) }
    var consentChecked by remember { mutableStateOf(false) }

    var editingContact by remember { mutableStateOf<SavedContact?>(null) }
    var uncertainContact by remember { mutableStateOf<SavedContact?>(null) }

    if (editingContact != null) {
        val target = editingContact!!
        var editName by remember(target.id) { mutableStateOf(target.displayName) }
        var editNote by remember(target.id) { mutableStateOf(target.approvedNote) }
        var editLang by remember(target.id) { mutableStateOf(JarvisLanguage.fromCode(target.preferredLanguage)) }

        AlertDialog(
            onDismissRequest = { editingContact = null },
            title = { Text("Edit Saved Person") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editNote,
                        onValueChange = { editNote = it },
                        label = { Text("Approved Note") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    LanguageSelectorRow(selected = editLang, onSelect = { editLang = it })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (editName.isNotBlank()) {
                        onUpdateContact(target.id, editName, editNote, editLang.code)
                        editingContact = null
                    }
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { editingContact = null }) { Text("Cancel") }
            }
        )
    }

    if (uncertainContact != null) {
        val person = uncertainContact!!
        AlertDialog(
            onDismissRequest = { uncertainContact = null },
            title = { Text("Confirm Speaker Identity") },
            text = {
                Text(
                    "JARVIS does not use voiceprints or secret audio recognition. Are you speaking with ${person.displayName}?"
                )
            },
            confirmButton = {
                Button(onClick = {
                    uncertainContact = null
                    onSpeakGreeting(
                        "Hello ${person.displayName}! Welcome back.",
                        JarvisLanguage.fromCode(person.preferredLanguage)
                    )
                }) {
                    Text("Yes, Greet ${person.displayName}")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { uncertainContact = null }) { Text("Not Sure") }
            }
        )
    }

    JarvisHudBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                JarvisModuleTopBar(
                    title = "People & Introductions",
                    subtitle = "Consent-Based Name Memory",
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
                            Icon(Icons.Filled.People, contentDescription = null, tint = ElectricCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Privacy Guarantee", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "• Asks explicit permission before saving any name.\n" +
                                "• Stores only the name and user-approved notes.\n" +
                                "• Never creates biometric voiceprints or stores other people's audio.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    JarvisHudCard {
                        Text("Introduce & Remember a Person", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = { Text("Person's Name (e.g., Rahul)") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("contact_name_input")
                        )
                        OutlinedTextField(
                            value = noteInput,
                            onValueChange = { noteInput = it },
                            label = { Text("Approved Note (optional)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        LanguageSelectorRow(selected = langInput, onSelect = { langInput = it })

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = consentChecked,
                                onCheckedChange = { consentChecked = it },
                                modifier = Modifier.testTag("contact_consent_checkbox")
                            )
                            Text(
                                text = "Person gave explicit permission to remember their name",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Button(
                            onClick = {
                                if (nameInput.isNotBlank() && consentChecked) {
                                    onAddContact(nameInput, noteInput, langInput.code, true)
                                    nameInput = ""
                                    noteInput = ""
                                    consentChecked = false
                                }
                            },
                            enabled = nameInput.isNotBlank() && consentChecked,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidNavy),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_contact_button")
                        ) {
                            Text("Save with Consent")
                        }
                    }

                    Text(
                        text = "SAVED PEOPLE (${contacts.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan
                    )

                    if (contacts.isEmpty()) {
                        JarvisHudCard {
                            Text(
                                text = "No saved introductions yet. Introduce someone here or in Friendly Chat.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        contacts.forEach { contact ->
                            JarvisHudCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(contact.displayName, style = MaterialTheme.typography.titleMedium)
                                        if (contact.approvedNote.isNotBlank()) {
                                            Text(
                                                contact.approvedNote,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        HudBadgePill(
                                            label = "Consented • ${JarvisLanguage.fromCode(contact.preferredLanguage).displayName}",
                                            active = true
                                        )
                                    }
                                    Row {
                                        IconButton(
                                            onClick = { uncertainContact = contact },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                Icons.Filled.HelpOutline,
                                                contentDescription = "Confirm speaker & greet",
                                                tint = ElectricCyan
                                            )
                                        }
                                        IconButton(
                                            onClick = { editingContact = contact },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Edit contact", tint = ElectricCyan)
                                        }
                                        IconButton(
                                            onClick = { onDeleteContact(contact.id) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete contact", tint = CrimsonAlert)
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

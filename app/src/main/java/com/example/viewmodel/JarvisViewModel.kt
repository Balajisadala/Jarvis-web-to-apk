package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.JarvisAiRepository
import com.example.data.JarvisRepository
import com.example.model.ChatMessage
import com.example.model.JarvisLanguage
import com.example.model.SavedContact
import com.example.model.SmartSuggestion
import com.example.model.SuggestionCategory
import com.example.model.UserPreferences
import com.example.model.VoiceProfile
import com.example.model.VoiceSourceType
import com.example.util.PhoneAssistantHelper
import com.example.util.SupportedPhoneApp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "JarvisViewModel"
private const val STOP_TIMEOUT_MS = 5000L

sealed interface StreamUiState {
    data object Idle : StreamUiState
    data object Loading : StreamUiState
    data class Streaming(val text: String) : StreamUiState
    data class Success(val text: String) : StreamUiState
    data class Error(val message: String) : StreamUiState
}

sealed interface DataState<out T> {
    data object Loading : DataState<Nothing>
    data class Success<T>(val data: T) : DataState<T>
    data class Error(val message: String) : DataState<Nothing>
}

data class PendingIntroduction(
    val detectedName: String,
    val sourceMessage: String
)

data class PendingPhoneAction(
    val app: SupportedPhoneApp,
    val query: String = ""
)

class JarvisViewModel(
    private val repository: JarvisRepository,
    private val aiRepository: JarvisAiRepository,
    val currentUserId: String
) : ViewModel() {

    val preferencesState: StateFlow<DataState<UserPreferences>> =
        repository.observePreferences(currentUserId)
            .map<UserPreferences, DataState<UserPreferences>> { DataState.Success(it) }
            .catch { error -> emit(handleStreamError(error, "preferences")) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = DataState.Loading
            )

    val chatsState: StateFlow<DataState<List<ChatMessage>>> =
        repository.observeChats(currentUserId)
            .map<List<ChatMessage>, DataState<List<ChatMessage>>> { DataState.Success(it) }
            .catch { error -> emit(handleStreamError(error, "chats")) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = DataState.Loading
            )

    val contactsState: StateFlow<DataState<List<SavedContact>>> =
        repository.observeContacts(currentUserId)
            .map<List<SavedContact>, DataState<List<SavedContact>>> { DataState.Success(it) }
            .catch { error -> emit(handleStreamError(error, "contacts")) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = DataState.Loading
            )

    val suggestionsState: StateFlow<DataState<List<SmartSuggestion>>> =
        repository.observeSuggestions(currentUserId)
            .map<List<SmartSuggestion>, DataState<List<SmartSuggestion>>> { DataState.Success(it) }
            .catch { error -> emit(handleStreamError(error, "suggestions")) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = DataState.Loading
            )

    val voiceProfilesState: StateFlow<DataState<List<VoiceProfile>>> =
        repository.observeVoiceProfiles(currentUserId)
            .map<List<VoiceProfile>, DataState<List<VoiceProfile>>> { DataState.Success(it) }
            .catch { error -> emit(handleStreamError(error, "voice profiles")) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = DataState.Loading
            )

    private val _aiState = MutableStateFlow<StreamUiState>(StreamUiState.Idle)
    val aiState: StateFlow<StreamUiState> = _aiState.asStateFlow()

    private val _lockSafeAiState = MutableStateFlow<StreamUiState>(StreamUiState.Idle)
    val lockSafeAiState: StateFlow<StreamUiState> = _lockSafeAiState.asStateFlow()

    private val _suggestionGenState = MutableStateFlow<StreamUiState>(StreamUiState.Idle)
    val suggestionGenState: StateFlow<StreamUiState> = _suggestionGenState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _pendingIntroduction = MutableStateFlow<PendingIntroduction?>(null)
    val pendingIntroduction: StateFlow<PendingIntroduction?> = _pendingIntroduction.asStateFlow()

    private val _pendingPhoneAction = MutableStateFlow<PendingPhoneAction?>(null)
    val pendingPhoneAction: StateFlow<PendingPhoneAction?> = _pendingPhoneAction.asStateFlow()

    private val _sharedInboxText = MutableStateFlow<String?>(null)
    val sharedInboxText: StateFlow<String?> = _sharedInboxText.asStateFlow()

    private val _lastGreeting = MutableStateFlow<String?>(null)
    val lastGreeting: StateFlow<String?> = _lastGreeting.asStateFlow()

    private fun <T> handleStreamError(error: Throwable, label: String): DataState<T> {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $label", rootError)
        return DataState.Error(rootError.message ?: "Failed to load $label")
    }

    fun currentPreferences(): UserPreferences =
        (preferencesState.value as? DataState.Success)?.data ?: UserPreferences(userId = currentUserId)

    fun currentChats(): List<ChatMessage> =
        (chatsState.value as? DataState.Success)?.data ?: emptyList()

    fun currentContacts(): List<SavedContact> =
        (contactsState.value as? DataState.Success)?.data ?: emptyList()

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun showStatus(message: String) {
        _statusBanner.value = message
    }

    fun setSharedContent(sharedText: String?) {
        if (!sharedText.isNullOrBlank()) {
            _sharedInboxText.value = sharedText.trim()
        }
    }

    fun consumeSharedContent() {
        _sharedInboxText.value = null
    }

    fun dismissPendingIntroduction() {
        _pendingIntroduction.value = null
    }

    fun dismissPendingPhoneAction() {
        _pendingPhoneAction.value = null
    }

    fun generateNextGreeting(prefs: UserPreferences): String {
        val lang = JarvisLanguage.fromCode(prefs.languageCode)
        val greeting = PhoneAssistantHelper.buildOwnerGreeting(
            preferredName = prefs.preferredName,
            language = lang,
            lastGreetingUsed = _lastGreeting.value
        )
        _lastGreeting.value = greeting
        return greeting
    }

    fun updatePreferences(transform: (UserPreferences) -> UserPreferences, confirmationMessage: String? = null) {
        viewModelScope.launch {
            val updated = transform(currentPreferences()).copy(userId = currentUserId)
            val result = repository.savePreferences(currentUserId, updated)
            result.onSuccess {
                if (!confirmationMessage.isNullOrBlank()) {
                    _statusBanner.value = confirmationMessage
                }
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to save preferences."
            }
        }
    }

    fun sendChatPrompt(
        prompt: String,
        sessionTag: String = "friendly",
        onCompletedReply: ((String) -> Unit)? = null
    ) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) return

        val prefs = currentPreferences()
        val contacts = currentContacts()
        val history = currentChats()

        // Check for consent-based introduction pattern
        val detectedName = PhoneAssistantHelper.detectIntroductionName(cleanPrompt)
        if (detectedName != null && contacts.none { it.displayName.equals(detectedName, ignoreCase = true) }) {
            _pendingIntroduction.value = PendingIntroduction(
                detectedName = detectedName,
                sourceMessage = cleanPrompt
            )
        }

        // Check for phone app intent
        val detectedApp = PhoneAssistantHelper.detectPhoneAppIntent(cleanPrompt)
        if (detectedApp != null) {
            _pendingPhoneAction.value = PendingPhoneAction(app = detectedApp, query = "")
        }

        viewModelScope.launch {
            _aiState.value = StreamUiState.Loading
            repository.addChatMessage(
                userId = currentUserId,
                role = "user",
                text = cleanPrompt,
                languageCode = prefs.languageCode,
                sessionTag = sessionTag
            )

            try {
                val reply = aiRepository.streamChatReply(
                    userMessage = cleanPrompt,
                    history = history,
                    prefs = prefs,
                    contacts = contacts,
                    lockScreenSafeMode = false
                ) { partial ->
                    _aiState.value = StreamUiState.Streaming(partial)
                }

                if (reply.isNotBlank()) {
                    _aiState.value = StreamUiState.Success(reply)
                    repository.addChatMessage(
                        userId = currentUserId,
                        role = "model",
                        text = reply,
                        languageCode = prefs.languageCode,
                        sessionTag = sessionTag
                    )
                    onCompletedReply?.invoke(reply)
                } else {
                    _aiState.value = StreamUiState.Error("JARVIS returned an empty response. Please try again.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI chat timed out", e)
                _aiState.value = StreamUiState.Error("Response timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI chat failed", e)
                _aiState.value = StreamUiState.Error(e.localizedMessage ?: "Unable to reach Gemini AI.")
            }
        }
    }

    fun sendLockScreenSafeCommand(command: String) {
        val clean = command.trim()
        if (clean.isEmpty()) return
        val prefs = currentPreferences()

        viewModelScope.launch {
            _lockSafeAiState.value = StreamUiState.Loading
            try {
                val reply = aiRepository.streamChatReply(
                    userMessage = clean,
                    history = emptyList(), // Never pass private chat history in lock-screen safe mode
                    prefs = prefs,
                    contacts = emptyList(), // Never leak personal contacts in lock-screen safe mode
                    lockScreenSafeMode = true
                ) { partial ->
                    _lockSafeAiState.value = StreamUiState.Streaming(partial)
                }
                if (reply.isNotBlank()) {
                    _lockSafeAiState.value = StreamUiState.Success(reply)
                } else {
                    _lockSafeAiState.value = StreamUiState.Error("No response generated.")
                }
            } catch (e: TimeoutCancellationException) {
                _lockSafeAiState.value = StreamUiState.Error("Request timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _lockSafeAiState.value = StreamUiState.Error(e.localizedMessage ?: "Lock screen command failed.")
            }
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            repository.clearChatHistory(currentUserId)
                .onSuccess { _statusBanner.value = "Chat history cleared." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to clear chat history." }
        }
    }

    // --- People & Introductions (Consent-Based Name Memory) ---

    fun saveConsentedContact(
        displayName: String,
        approvedNote: String,
        preferredLanguage: String,
        consentGranted: Boolean
    ) {
        if (!consentGranted) {
            _statusBanner.value = "Consent not granted. Name was not saved."
            return
        }
        viewModelScope.launch {
            repository.addContact(
                userId = currentUserId,
                displayName = displayName,
                approvedNote = approvedNote,
                preferredLanguage = preferredLanguage,
                consentGranted = true
            ).onSuccess {
                _pendingIntroduction.value = null
                _statusBanner.value = "Hello $displayName! Saved with consent."
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Unable to save contact."
            }
        }
    }

    fun updateContact(
        contactId: String,
        displayName: String,
        approvedNote: String,
        preferredLanguage: String
    ) {
        viewModelScope.launch {
            repository.updateContact(
                userId = currentUserId,
                contactId = contactId,
                displayName = displayName,
                approvedNote = approvedNote,
                preferredLanguage = preferredLanguage
            ).onSuccess {
                _statusBanner.value = "Updated $displayName."
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to update contact."
            }
        }
    }

    fun deleteContact(contactId: String) {
        viewModelScope.launch {
            repository.deleteContact(currentUserId, contactId)
                .onSuccess { _statusBanner.value = "Removed person from memory." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to delete contact." }
        }
    }

    // --- Smart Suggestion Engine ---

    fun generateSmartSuggestions() {
        val prefs = currentPreferences()
        val recentTopics = currentChats().takeLast(6).joinToString(" | ") { it.text.take(80) }
        viewModelScope.launch {
            _suggestionGenState.value = StreamUiState.Loading
            try {
                val items = aiRepository.generateStructuredSuggestions(prefs, recentTopics)
                items.forEach { item ->
                    repository.addSuggestion(
                        userId = currentUserId,
                        category = item.category,
                        title = item.title,
                        body = item.body,
                        contextTag = prefs.weatherCity.ifBlank { "daily" }
                    )
                }
                _suggestionGenState.value = StreamUiState.Success("Generated ${items.size} personalized suggestions.")
                _statusBanner.value = "Added ${items.size} new smart suggestions."
            } catch (e: TimeoutCancellationException) {
                _suggestionGenState.value = StreamUiState.Error("Suggestion generation timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Smart suggestion generation failed", e)
                _suggestionGenState.value = StreamUiState.Error(e.localizedMessage ?: "Failed to generate suggestions.")
            }
        }
    }

    fun addManualSuggestion(category: SuggestionCategory, title: String, body: String) {
        viewModelScope.launch {
            repository.addSuggestion(
                userId = currentUserId,
                category = category,
                title = title,
                body = body,
                contextTag = "manual"
            ).onSuccess {
                _statusBanner.value = "Suggestion saved."
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to save suggestion."
            }
        }
    }

    fun toggleSuggestionComplete(suggestion: SmartSuggestion) {
        viewModelScope.launch {
            repository.updateSuggestionStatus(
                userId = currentUserId,
                suggestionId = suggestion.id,
                completed = !suggestion.completed,
                dismissed = suggestion.dismissed
            )
        }
    }

    fun dismissSuggestion(suggestion: SmartSuggestion) {
        viewModelScope.launch {
            repository.updateSuggestionStatus(
                userId = currentUserId,
                suggestionId = suggestion.id,
                completed = suggestion.completed,
                dismissed = true
            )
        }
    }

    fun clearSuggestions() {
        viewModelScope.launch {
            repository.clearSuggestions(currentUserId)
                .onSuccess { _statusBanner.value = "Suggestion history cleared." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to clear suggestions." }
        }
    }

    // --- Voice Studio ---

    fun addVoiceProfile(
        label: String,
        languageCode: String,
        sourceType: VoiceSourceType,
        consentConfirmed: Boolean,
        localFileName: String,
        durationMs: Long
    ) {
        viewModelScope.launch {
            repository.addVoiceProfile(
                userId = currentUserId,
                label = label,
                languageCode = languageCode,
                sourceType = sourceType,
                consentConfirmed = consentConfirmed,
                localFileName = localFileName,
                durationMs = durationMs
            ).onSuccess {
                _statusBanner.value = "Saved voice profile '$label'."
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to save voice profile."
            }
        }
    }

    fun deleteVoiceProfile(voiceId: String) {
        viewModelScope.launch {
            repository.deleteVoiceProfile(currentUserId, voiceId)
                .onSuccess { _statusBanner.value = "Voice audio deleted from device & cloud index." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to delete voice profile." }
        }
    }
}

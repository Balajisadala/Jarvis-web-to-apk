package com.example.data

import android.content.Context
import com.example.R
import com.example.model.ChatMessage
import com.example.model.JarvisLanguage
import com.example.model.SavedContact
import com.example.model.SmartSuggestion
import com.example.model.SuggestionCategory
import com.example.model.SuggestionFrequency
import com.example.model.UserPreferences
import com.example.model.VoiceProfile
import com.example.model.VoiceSourceType
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class JarvisRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireAuthorizedUser(expectedUid: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing cloud data.")
        check(uid == expectedUid) { "Active account changed; refusing cross-user operation." }
        return uid
    }

    // --- Preferences (users/{uid}/preferences/main) ---

    fun observePreferences(userId: String): Flow<UserPreferences> = flow {
        val docRef = db.collection("users").document(userId)
            .collection("preferences").document("main")
        emitAll(
            docRef.snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            UserPreferences::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: UserPreferences(userId = userId)
                    } else {
                        UserPreferences(userId = userId)
                    }
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, docRef.path, userId)
                    throw error
                }
        )
    }

    suspend fun savePreferences(userId: String, prefs: UserPreferences): Result<Unit> {
        val path = "users/$userId/preferences/main"
        return try {
            requireAuthorizedUser(userId)
            val cleanName = prefs.preferredName.trim().ifBlank { "Shiva sir" }.take(50)
            val lang = JarvisLanguage.fromCode(prefs.languageCode).code
            val freq = SuggestionFrequency.fromRaw(prefs.suggestionFrequency).name
            val startHour = prefs.quietStartHour.coerceIn(0L, 23L)
            val endHour = prefs.quietEndHour.coerceIn(0L, 23L)
            val city = prefs.weatherCity.trim().take(80)
            val voice = prefs.ttsVoiceName.trim().take(120)
            val speed = prefs.ttsSpeed.coerceIn(0.5, 2.0)
            val pitch = prefs.ttsPitch.coerceIn(0.5, 2.0)

            val docRef = db.collection("users").document(userId)
                .collection("preferences").document("main")
            val exists = docRef.get().await().exists()

            if (!exists) {
                val createPayload = mapOf(
                    "userId" to userId,
                    "preferredName" to cleanName,
                    "languageCode" to lang,
                    "greetingEnabled" to prefs.greetingEnabled,
                    "friendlyModeEnabled" to prefs.friendlyModeEnabled,
                    "backgroundShortcutEnabled" to prefs.backgroundShortcutEnabled,
                    "lockScreenCompanionEnabled" to prefs.lockScreenCompanionEnabled,
                    "lockScreenHidePrivate" to prefs.lockScreenHidePrivate,
                    "requireBiometricForSensitive" to prefs.requireBiometricForSensitive,
                    "suggestionsEnabled" to prefs.suggestionsEnabled,
                    "suggestionFrequency" to freq,
                    "quietHoursEnabled" to prefs.quietHoursEnabled,
                    "quietStartHour" to startHour,
                    "quietEndHour" to endHour,
                    "dndRespectEnabled" to prefs.dndRespectEnabled,
                    "weatherCity" to city,
                    "ttsVoiceName" to voice,
                    "ttsSpeed" to speed,
                    "ttsPitch" to pitch,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mapOf(
                    "preferredName" to cleanName,
                    "languageCode" to lang,
                    "greetingEnabled" to prefs.greetingEnabled,
                    "friendlyModeEnabled" to prefs.friendlyModeEnabled,
                    "backgroundShortcutEnabled" to prefs.backgroundShortcutEnabled,
                    "lockScreenCompanionEnabled" to prefs.lockScreenCompanionEnabled,
                    "lockScreenHidePrivate" to prefs.lockScreenHidePrivate,
                    "requireBiometricForSensitive" to prefs.requireBiometricForSensitive,
                    "suggestionsEnabled" to prefs.suggestionsEnabled,
                    "suggestionFrequency" to freq,
                    "quietHoursEnabled" to prefs.quietHoursEnabled,
                    "quietStartHour" to startHour,
                    "quietEndHour" to endHour,
                    "dndRespectEnabled" to prefs.dndRespectEnabled,
                    "weatherCity" to city,
                    "ttsVoiceName" to voice,
                    "ttsSpeed" to speed,
                    "ttsPitch" to pitch,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Chat History (users/{uid}/chats/{messageId}) ---

    fun observeChats(userId: String): Flow<List<ChatMessage>> = flow {
        val path = "users/$userId/chats"
        emitAll(
            db.collection("users").document(userId).collection("chats")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun addChatMessage(
        userId: String,
        role: String,
        text: String,
        languageCode: String,
        sessionTag: String = "friendly"
    ): Result<Unit> {
        val path = "users/$userId/chats"
        return try {
            requireAuthorizedUser(userId)
            val safeRole = if (role == "model") "model" else "user"
            val safeText = text.trim().take(8000)
            require(safeText.isNotEmpty()) { "Message text cannot be empty." }
            val safeLang = JarvisLanguage.fromCode(languageCode).code
            val safeTag = sessionTag.trim().take(60)
            val docRef = db.collection("users").document(userId).collection("chats").document()
            docRef.set(
                mapOf(
                    "userId" to userId,
                    "role" to safeRole,
                    "text" to safeText,
                    "languageCode" to safeLang,
                    "sessionTag" to safeTag,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearChatHistory(userId: String): Result<Unit> {
        val path = "users/$userId/chats"
        return try {
            requireAuthorizedUser(userId)
            val docs = db.collection("users").document(userId).collection("chats").get().await()
            docs.documents.chunked(400).forEach { batchDocs ->
                val batch = db.batch()
                batchDocs.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- People & Introductions (users/{uid}/contacts/{contactId}) ---

    fun observeContacts(userId: String): Flow<List<SavedContact>> = flow {
        val path = "users/$userId/contacts"
        emitAll(
            db.collection("users").document(userId).collection("contacts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedContact::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun addContact(
        userId: String,
        displayName: String,
        approvedNote: String,
        preferredLanguage: String,
        consentGranted: Boolean
    ): Result<Unit> {
        val path = "users/$userId/contacts"
        return try {
            requireAuthorizedUser(userId)
            require(consentGranted) { "Explicit consent is required before saving someone's name." }
            val cleanName = displayName.trim().take(60)
            require(cleanName.isNotEmpty()) { "Name cannot be empty." }
            val cleanNote = approvedNote.trim().take(300)
            val safeLang = JarvisLanguage.fromCode(preferredLanguage).code
            val docRef = db.collection("users").document(userId).collection("contacts").document()
            docRef.set(
                mapOf(
                    "userId" to userId,
                    "displayName" to cleanName,
                    "approvedNote" to cleanNote,
                    "consentGranted" to true,
                    "preferredLanguage" to safeLang,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateContact(
        userId: String,
        contactId: String,
        displayName: String,
        approvedNote: String,
        preferredLanguage: String
    ): Result<Unit> {
        val path = "users/$userId/contacts/$contactId"
        return try {
            requireAuthorizedUser(userId)
            require(contactId.isNotBlank()) { "Contact ID required." }
            val cleanName = displayName.trim().take(60)
            require(cleanName.isNotEmpty()) { "Name cannot be empty." }
            val cleanNote = approvedNote.trim().take(300)
            val safeLang = JarvisLanguage.fromCode(preferredLanguage).code
            db.collection("users").document(userId).collection("contacts").document(contactId)
                .update(
                    mapOf(
                        "displayName" to cleanName,
                        "approvedNote" to cleanNote,
                        "preferredLanguage" to safeLang,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteContact(userId: String, contactId: String): Result<Unit> {
        val path = "users/$userId/contacts/$contactId"
        return try {
            requireAuthorizedUser(userId)
            require(contactId.isNotBlank()) { "Contact ID required." }
            db.collection("users").document(userId).collection("contacts").document(contactId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Smart Suggestions (users/{uid}/suggestions/{suggestionId}) ---

    fun observeSuggestions(userId: String): Flow<List<SmartSuggestion>> = flow {
        val path = "users/$userId/suggestions"
        emitAll(
            db.collection("users").document(userId).collection("suggestions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SmartSuggestion::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun addSuggestion(
        userId: String,
        category: SuggestionCategory,
        title: String,
        body: String,
        contextTag: String = "daily"
    ): Result<Unit> {
        val path = "users/$userId/suggestions"
        return try {
            requireAuthorizedUser(userId)
            val cleanTitle = title.trim().take(120)
            val cleanBody = body.trim().take(500)
            require(cleanTitle.isNotEmpty() && cleanBody.isNotEmpty()) {
                "Suggestion title and details cannot be empty."
            }
            val docRef = db.collection("users").document(userId).collection("suggestions").document()
            docRef.set(
                mapOf(
                    "userId" to userId,
                    "category" to category.name,
                    "title" to cleanTitle,
                    "body" to cleanBody,
                    "contextTag" to contextTag.trim().take(80),
                    "completed" to false,
                    "dismissed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSuggestionStatus(
        userId: String,
        suggestionId: String,
        completed: Boolean,
        dismissed: Boolean
    ): Result<Unit> {
        val path = "users/$userId/suggestions/$suggestionId"
        return try {
            requireAuthorizedUser(userId)
            require(suggestionId.isNotBlank()) { "Suggestion ID required." }
            db.collection("users").document(userId).collection("suggestions").document(suggestionId)
                .update(
                    mapOf(
                        "completed" to completed,
                        "dismissed" to dismissed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearSuggestions(userId: String): Result<Unit> {
        val path = "users/$userId/suggestions"
        return try {
            requireAuthorizedUser(userId)
            val docs = db.collection("users").document(userId).collection("suggestions").get().await()
            docs.documents.chunked(400).forEach { batchDocs ->
                val batch = db.batch()
                batchDocs.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Voice Studio Profiles (users/{uid}/voiceProfiles/{voiceId}) ---

    fun observeVoiceProfiles(userId: String): Flow<List<VoiceProfile>> = flow {
        val path = "users/$userId/voiceProfiles"
        emitAll(
            db.collection("users").document(userId).collection("voiceProfiles")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        VoiceProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun addVoiceProfile(
        userId: String,
        label: String,
        languageCode: String,
        sourceType: VoiceSourceType,
        consentConfirmed: Boolean,
        localFileName: String,
        durationMs: Long
    ): Result<Unit> {
        val path = "users/$userId/voiceProfiles"
        return try {
            requireAuthorizedUser(userId)
            require(consentConfirmed) { "Explicit authorization is required before saving voice audio." }
            val cleanLabel = label.trim().take(80)
            val cleanFile = localFileName.trim().take(160)
            require(cleanLabel.isNotEmpty() && cleanFile.isNotEmpty()) {
                "Voice label and local file name are required."
            }
            val safeLang = JarvisLanguage.fromCode(languageCode).code
            val safeDuration = durationMs.coerceIn(0L, 600_000L)
            val docRef = db.collection("users").document(userId).collection("voiceProfiles").document()
            docRef.set(
                mapOf(
                    "userId" to userId,
                    "label" to cleanLabel,
                    "languageCode" to safeLang,
                    "sourceType" to sourceType.name,
                    "consentConfirmed" to true,
                    "localFileName" to cleanFile,
                    "durationMs" to safeDuration,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteVoiceProfile(userId: String, voiceId: String): Result<Unit> {
        val path = "users/$userId/voiceProfiles/$voiceId"
        return try {
            requireAuthorizedUser(userId)
            require(voiceId.isNotBlank()) { "Voice ID required." }
            db.collection("users").document(userId).collection("voiceProfiles").document(voiceId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun logStreamError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}

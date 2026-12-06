package com.example.util

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.util.Log
import com.example.model.JarvisLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.Locale

private const val TAG = "VoiceManager"

data class TtsVoiceOption(
    val name: String,
    val displayLabel: String,
    val localeTag: String
)

class VoiceManager(private val context: Context) {

    private val appContext = context.applicationContext
    private val voiceDir: File by lazy {
        File(appContext.filesDir, "voice_studio").apply { mkdirs() }
    }

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var speechRecognizer: SpeechRecognizer? = null
    private var mediaRecorder: MediaRecorder? = null
    private var mediaPlayer: MediaPlayer? = null
    private var activeRecordingFile: File? = null
    private var recordingStartMs: Long = 0L

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isRecordingStudio = MutableStateFlow(false)
    val isRecordingStudio: StateFlow<Boolean> = _isRecordingStudio.asStateFlow()

    private val _playingFileName = MutableStateFlow<String?>(null)
    val playingFileName: StateFlow<String?> = _playingFileName.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<TtsVoiceOption>>(emptyList())
    val availableVoices: StateFlow<List<TtsVoiceOption>> = _availableVoices.asStateFlow()

    init {
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    ttsReady = true
                    refreshTtsVoices()
                } else {
                    Log.w(TAG, "TextToSpeech init returned status=$status")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "TextToSpeech unavailable", e)
        }
    }

    fun refreshTtsVoices() {
        val engine = tts ?: return
        val voices = try {
            engine.voices.orEmpty()
        } catch (_: Exception) {
            emptySet<Voice>()
        }
        val filtered = voices
            .filter { voice ->
                val lang = voice.locale.language.lowercase()
                lang in setOf("en", "te", "hi")
            }
            .sortedBy { "${it.locale.displayLanguage} ${it.name}" }
            .take(30)
            .map { voice ->
                val tag = voice.locale.toLanguageTag()
                val shortName = voice.name.substringAfterLast('#').take(24)
                TtsVoiceOption(
                    name = voice.name,
                    displayLabel = "${voice.locale.displayLanguage} (${voice.locale.country}) • $shortName",
                    localeTag = tag
                )
            }
        _availableVoices.value = filtered
    }

    fun speak(
        text: String,
        language: JarvisLanguage,
        speed: Float = 1.0f,
        pitch: Float = 1.0f,
        voiceName: String = ""
    ) {
        val engine = tts ?: return
        if (!ttsReady || text.isBlank()) return

        val locale = Locale.forLanguageTag(language.localeTag)
        engine.language = locale
        engine.setSpeechRate(speed.coerceIn(0.5f, 2.0f))
        engine.setPitch(pitch.coerceIn(0.5f, 2.0f))

        if (voiceName.isNotBlank()) {
            try {
                val match = engine.voices?.firstOrNull { it.name == voiceName }
                if (match != null) {
                    engine.voice = match
                }
            } catch (_: Exception) {
            }
        }

        _isSpeaking.value = true
        engine.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _isSpeaking.value = true
            }

            override fun onDone(utteranceId: String?) {
                _isSpeaking.value = false
            }

            @Deprecated("Deprecated in API 21")
            override fun onError(utteranceId: String?) {
                _isSpeaking.value = false
            }
        })
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis_tts_${System.currentTimeMillis()}")
    }

    fun stopSpeaking() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        _isSpeaking.value = false
    }

    fun startTapToTalk(
        language: JarvisLanguage,
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        stopTapToTalk()
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            onError("Speech recognition service is not available on this device.")
            return
        }

        val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
        speechRecognizer = recognizer
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _isListening.value = true
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                _isListening.value = false
            }

            override fun onError(error: Int) {
                _isListening.value = false
                val msg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech network unavailable."
                    SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Tap mic and try again."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected."
                    else -> "Voice recognition stopped (code $error)."
                }
                onError(msg)
            }

            override fun onResults(results: Bundle?) {
                _isListening.value = false
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val top = matches?.firstOrNull().orEmpty().trim()
                if (top.isNotEmpty()) {
                    onResult(top)
                } else {
                    onError("No speech recognized.")
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.localeTag)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        _isListening.value = true
        recognizer.startListening(intent)
    }

    fun stopTapToTalk() {
        _isListening.value = false
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
    }

    // --- Voice Studio: Authorized Recording, Audio Upload, Preview & Deletion ---

    fun startStudioRecording(): Result<String> {
        stopStudioRecording(discard = true)
        return try {
            val fileName = "jarvis_voice_${System.currentTimeMillis()}.m4a"
            val outFile = File(voiceDir, fileName)
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(appContext)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128_000)
                setAudioSamplingRate(44_100)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            mediaRecorder = recorder
            activeRecordingFile = outFile
            recordingStartMs = System.currentTimeMillis()
            _isRecordingStudio.value = true
            Result.success(fileName)
        } catch (e: Exception) {
            Log.e(TAG, "Studio recording start failed", e)
            _isRecordingStudio.value = false
            Result.failure(e)
        }
    }

    fun stopStudioRecording(discard: Boolean = false): Pair<String, Long>? {
        val recorder = mediaRecorder
        val file = activeRecordingFile
        val duration = (System.currentTimeMillis() - recordingStartMs).coerceAtLeast(0L)
        mediaRecorder = null
        activeRecordingFile = null
        _isRecordingStudio.value = false

        try {
            recorder?.stop()
        } catch (_: Exception) {
        }
        try {
            recorder?.release()
        } catch (_: Exception) {
        }

        if (discard || file == null || !file.exists()) {
            file?.delete()
            return null
        }
        return file.name to duration
    }

    fun importAudioFromUri(uri: Uri): Result<Pair<String, Long>> {
        return try {
            val fileName = "jarvis_upload_${System.currentTimeMillis()}.m4a"
            val destFile = File(voiceDir, fileName)
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return Result.failure(IllegalStateException("Unable to read selected audio file."))

            var duration = 0L
            val player = MediaPlayer()
            try {
                player.setDataSource(destFile.absolutePath)
                player.prepare()
                duration = player.duration.toLong().coerceAtLeast(0L)
            } catch (_: Exception) {
            } finally {
                player.release()
            }
            Result.success(fileName to duration)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun togglePreviewPlayback(localFileName: String, onError: (String) -> Unit) {
        if (_playingFileName.value == localFileName) {
            stopPreviewPlayback()
            return
        }
        stopPreviewPlayback()
        val file = File(voiceDir, localFileName)
        if (!file.exists()) {
            onError("Local audio file not found on this device.")
            return
        }
        try {
            val player = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    _playingFileName.value = null
                    release()
                    mediaPlayer = null
                }
                prepare()
                start()
            }
            mediaPlayer = player
            _playingFileName.value = localFileName
        } catch (e: Exception) {
            _playingFileName.value = null
            onError(e.localizedMessage ?: "Failed to play audio preview.")
        }
    }

    fun stopPreviewPlayback() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        _playingFileName.value = null
    }

    fun deleteLocalAudioFile(localFileName: String): Boolean {
        if (_playingFileName.value == localFileName) {
            stopPreviewPlayback()
        }
        val file = File(voiceDir, localFileName)
        return if (file.exists()) file.delete() else true
    }

    fun release() {
        stopTapToTalk()
        stopSpeaking()
        stopStudioRecording(discard = true)
        stopPreviewPlayback()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
    }
}

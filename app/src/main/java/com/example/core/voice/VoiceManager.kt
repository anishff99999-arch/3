package com.example.core.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.model.AppSettings
import com.example.data.model.VoiceOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

class VoiceManager(private val context: Context) : TextToSpeech.OnInitListener {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var ttsReady = false
    private var onFinalTranscript: ((String) -> Unit)? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _audioLevel = MutableStateFlow(0f)
    val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

    private val _voiceStatus = MutableStateFlow("Ready")
    val voiceStatus: StateFlow<String> = _voiceStatus.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<VoiceOption>>(emptyList())
    val availableVoices: StateFlow<List<VoiceOption>> = _availableVoices.asStateFlow()

    private val _isSpeechAvailable = MutableStateFlow(false)
    val isSpeechAvailable: StateFlow<Boolean> = _isSpeechAvailable.asStateFlow()

    init {
        try {
            _isSpeechAvailable.value = SpeechRecognizer.isRecognitionAvailable(context)
        } catch (e: Exception) {
            Log.w(TAG, "Speech recognition check failed", e)
            _isSpeechAvailable.value = false
        }
        try {
            tts = TextToSpeech(context.applicationContext, this)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize TextToSpeech", e)
            _voiceStatus.value = "TTS unavailable"
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = true
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    mainHandler.post {
                        _isSpeaking.value = true
                        _audioLevel.value = 0.65f
                        _voiceStatus.value = "Speaking..."
                    }
                }

                override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                    val pulse = 0.35f + (((start + frame) % 7) / 10f)
                    mainHandler.post { _audioLevel.value = pulse.coerceIn(0.25f, 1f) }
                }

                override fun onDone(utteranceId: String?) {
                    mainHandler.post {
                        _isSpeaking.value = false
                        _audioLevel.value = 0f
                        _voiceStatus.value = "Ready"
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    mainHandler.post {
                        _isSpeaking.value = false
                        _audioLevel.value = 0f
                        _voiceStatus.value = "Ready"
                    }
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    mainHandler.post {
                        _isSpeaking.value = false
                        _audioLevel.value = 0f
                        _voiceStatus.value = "Speech output error ($errorCode)"
                    }
                }
            })
            refreshVoices()
        } else {
            ttsReady = false
            _voiceStatus.value = "TTS engine failed to start"
        }
    }

    private fun refreshVoices() {
        val engine = tts ?: return
        try {
            val all = engine.voices.orEmpty()
                .filter { v ->
                    val lang = v.locale.language.lowercase()
                    lang == "hi" || lang == "en"
                }
                .sortedWith(
                    compareByDescending<android.speech.tts.Voice> {
                        it.locale.language.equals("hi", true) || it.locale.country.equals("IN", true)
                    }.thenByDescending { v ->
                        val n = v.name.lowercase()
                        n.contains("female") || n.contains("sfg") || n.contains("hie") || n.contains("natural")
                    }
                )
                .take(24)
                .map { v ->
                    val tag = v.locale.toLanguageTag()
                    val shortName = v.name.replace("en-in-", "IN ").replace("hi-in-", "HI ").replace("-language", "").take(26)
                    VoiceOption(
                        name = v.name,
                        localeTag = tag,
                        displayLabel = "$shortName ($tag)"
                    )
                }
            _availableVoices.value = all
        } catch (e: Exception) {
            Log.w(TAG, "Unable to enumerate TTS voices", e)
        }
    }

    fun speak(text: String, settings: AppSettings) {
        val cleanText = text
            .replace(Regex("```[\\s\\S]*?```"), " Code block ready on screen. ")
            .replace(Regex("[*_#`>~]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(3000)

        if (cleanText.isBlank()) return
        val engine = tts
        if (!ttsReady || engine == null) {
            _voiceStatus.value = "Voice engine is initializing..."
            return
        }

        try {
            engine.setSpeechRate(settings.voiceSpeed.coerceIn(0.5f, 2.0f))
            engine.setPitch(settings.voicePitch.coerceIn(0.6f, 1.6f))

            val preferredVoice = if (settings.voiceName.isNotBlank()) {
                engine.voices?.firstOrNull { it.name == settings.voiceName }
            } else {
                val targetLang = if (cleanText.any { it in '\u0900'..'\u097F' }) "hi" else settings.languageMode.ttsLocaleTag.substringBefore("-")
                engine.voices?.firstOrNull { v ->
                    v.locale.language.equals(targetLang, ignoreCase = true) &&
                        !v.isNetworkConnectionRequired &&
                        (v.name.lowercase().contains("female") || v.locale.country.equals("IN", true))
                } ?: engine.voices?.firstOrNull { v ->
                    v.locale.language.equals(targetLang, ignoreCase = true)
                }
            }

            if (preferredVoice != null) {
                engine.voice = preferredVoice
            } else {
                val locale = Locale.forLanguageTag(settings.languageMode.ttsLocaleTag)
                engine.language = locale
            }

            val id = UUID.randomUUID().toString()
            _isSpeaking.value = true
            _audioLevel.value = 0.55f
            engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, id)
        } catch (e: Exception) {
            Log.e(TAG, "TTS speak failed", e)
            _isSpeaking.value = false
            _audioLevel.value = 0f
            _voiceStatus.value = "Could not speak text"
        }
    }

    fun stopSpeaking() {
        try {
            tts?.stop()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to stop TTS", e)
        }
        _isSpeaking.value = false
        _audioLevel.value = 0f
        if (!_isListening.value) {
            _voiceStatus.value = "Ready"
        }
    }

    fun startListening(localeTag: String, onResult: (String) -> Unit) {
        stopSpeaking()
        onFinalTranscript = onResult

        mainHandler.post {
            try {
                if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                    _voiceStatus.value = "Speech recognition service not available on this device"
                    _isListening.value = false
                    return@post
                }

                if (speechRecognizer == null) {
                    speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                        setRecognitionListener(object : RecognitionListener {
                            override fun onReadyForSpeech(params: Bundle?) {
                                _isListening.value = true
                                _partialTranscript.value = ""
                                _voiceStatus.value = "Listening..."
                            }

                            override fun onBeginningOfSpeech() {
                                _isListening.value = true
                                _voiceStatus.value = "Hearing you..."
                            }

                            override fun onRmsChanged(rmsdB: Float) {
                                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.05f, 1f)
                                _audioLevel.value = normalized
                            }

                            override fun onBufferReceived(buffer: ByteArray?) = Unit

                            override fun onEndOfSpeech() {
                                _audioLevel.value = 0.15f
                                _voiceStatus.value = "Processing voice..."
                            }

                            override fun onError(error: Int) {
                                _isListening.value = false
                                _audioLevel.value = 0f
                                _voiceStatus.value = when (error) {
                                    SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required"
                                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network error during voice capture"
                                    SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that — tap mic to retry"
                                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected"
                                    else -> "Voice ready (code $error)"
                                }
                            }

                            override fun onResults(results: Bundle?) {
                                _isListening.value = false
                                _audioLevel.value = 0f
                                val text = results
                                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                    ?.firstOrNull()
                                    .orEmpty()
                                    .trim()
                                _partialTranscript.value = text
                                if (text.isNotBlank()) {
                                    _voiceStatus.value = "Heard: ${text.take(40)}"
                                    onFinalTranscript?.invoke(text)
                                } else {
                                    _voiceStatus.value = "Ready"
                                }
                            }

                            override fun onPartialResults(partialResults: Bundle?) {
                                val text = partialResults
                                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                    ?.firstOrNull()
                                    .orEmpty()
                                if (text.isNotBlank()) {
                                    _partialTranscript.value = text
                                }
                            }

                            override fun onEvent(eventType: Int, params: Bundle?) = Unit
                        })
                    }
                }

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                _isListening.value = true
                _voiceStatus.value = "Listening ($localeTag)..."
                speechRecognizer?.startListening(intent)
            } catch (e: Exception) {
                Log.e(TAG, "SpeechRecognizer start failed", e)
                _isListening.value = false
                _audioLevel.value = 0f
                _voiceStatus.value = "Voice capture unavailable"
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
                speechRecognizer?.cancel()
            } catch (e: Exception) {
                Log.w(TAG, "Failed stopping SpeechRecognizer", e)
            }
            _isListening.value = false
            _audioLevel.value = 0f
            _voiceStatus.value = "Ready"
        }
    }

    fun release() {
        try {
            speechRecognizer?.destroy()
            speechRecognizer = null
        } catch (_: Exception) {
        }
        try {
            tts?.stop()
            tts?.shutdown()
            tts = null
        } catch (_: Exception) {
        }
        ttsReady = false
    }

    companion object {
        private const val TAG = "VoiceManager"
    }
}

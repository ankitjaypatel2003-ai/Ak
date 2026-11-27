package com.example.device

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.JarvisLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val TAG = "JarvisTtsManager"

class JarvisTtsManager(private val context: Context) {

    private var tts: TextToSpeech? = null
    private var isInitialized = false

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _speakingMessageId = MutableStateFlow<Long?>(null)
    val speakingMessageId: StateFlow<Long?> = _speakingMessageId.asStateFlow()

    private val _hindiVoiceAvailable = MutableStateFlow(true)
    val hindiVoiceAvailable: StateFlow<Boolean> = _hindiVoiceAvailable.asStateFlow()

    private var currentLanguage: JarvisLanguage = JarvisLanguage.HINDI
    private var currentRate: Float = 1.0f
    private var currentPitch: Float = 0.95f

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                isInitialized = true
                attachProgressListener()
                applyVoiceConfig(currentLanguage, currentRate, currentPitch)
                checkHindiAvailability()
                Log.d(TAG, "TextToSpeech initialized successfully.")
            } else {
                Log.e(TAG, "TextToSpeech initialization failed with status: $status")
            }
        }
    }

    private fun attachProgressListener() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _isSpeaking.value = true
            }

            override fun onDone(utteranceId: String?) {
                _isSpeaking.value = false
                _speakingMessageId.value = null
            }

            @Deprecated("Deprecated in Android API")
            override fun onError(utteranceId: String?) {
                _isSpeaking.value = false
                _speakingMessageId.value = null
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                Log.e(TAG, "TTS playback error: $errorCode")
                _isSpeaking.value = false
                _speakingMessageId.value = null
            }
        })
    }

    private fun checkHindiAvailability() {
        val engine = tts ?: return
        val availability = engine.isLanguageAvailable(JarvisLanguage.HINDI.locale)
        _hindiVoiceAvailable.value =
            availability >= TextToSpeech.LANG_AVAILABLE
    }

    fun applyVoiceConfig(language: JarvisLanguage, rate: Float, pitch: Float) {
        currentLanguage = language
        currentRate = rate.coerceIn(0.65f, 1.5f)
        currentPitch = pitch.coerceIn(0.7f, 1.3f)

        if (!isInitialized) return
        val engine = tts ?: return
        engine.setSpeechRate(currentRate)
        engine.setPitch(currentPitch)

        val primaryResult = engine.setLanguage(language.locale)
        if (primaryResult == TextToSpeech.LANG_MISSING_DATA ||
            primaryResult == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            if (language == JarvisLanguage.HINDI) {
                _hindiVoiceAvailable.value = false
                // Fallback to Indian English so speech still works smoothly
                engine.setLanguage(Locale.forLanguageTag("en-IN"))
            } else {
                engine.setLanguage(Locale.US)
            }
        } else if (language == JarvisLanguage.HINDI) {
            _hindiVoiceAvailable.value = true
        }
    }

    fun speak(
        text: String,
        language: JarvisLanguage,
        rate: Float,
        pitch: Float,
        messageId: Long? = null
    ) {
        if (!isInitialized) return
        val cleaned = sanitizeForSpeech(text)
        if (cleaned.isBlank()) return

        // Detect Devanagari script so mixed Hindi replies always use Hindi voice automatically
        val hasDevanagari = cleaned.any { it in '\u0900'..'\u097F' }
        val targetLang = if (hasDevanagari) JarvisLanguage.HINDI else language
        applyVoiceConfig(targetLang, rate, pitch)

        val utteranceId = UUID.randomUUID().toString()
        _speakingMessageId.value = messageId
        _isSpeaking.value = true

        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
        }
        val result = tts?.speak(cleaned, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        if (result != TextToSpeech.SUCCESS) {
            _isSpeaking.value = false
            _speakingMessageId.value = null
        }
    }

    fun stop() {
        tts?.stop()
        _isSpeaking.value = false
        _speakingMessageId.value = null
    }

    fun openTtsSettings(): Boolean {
        return try {
            val intent = Intent("com.android.settings.TTS_SETTINGS").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            try {
                val installIntent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(installIntent)
                true
            } catch (ex: Exception) {
                Log.w(TAG, "Unable to open TTS settings", ex)
                false
            }
        }
    }

    fun shutdown() {
        stop()
        tts?.shutdown()
        tts = null
        isInitialized = false
    }

    private fun sanitizeForSpeech(raw: String): String {
        return raw
            .replace(Regex("[*#_`~>]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}

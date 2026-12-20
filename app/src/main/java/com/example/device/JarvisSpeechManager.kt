package com.example.device

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import com.example.data.JarvisLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "JarvisSpeechManager"

class JarvisSpeechManager(
    private val context: Context,
    private val onFinalResult: (String) -> Unit,
    private val onErrorMessage: (String) -> Unit,
    private val onRequestFallbackIntent: (Intent) -> Unit = {}
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var lastPartialText: String = ""

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    fun isRecognitionAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(context)

    fun buildRecognizerIntent(language: JarvisLanguage): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.localeTag)
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS,
                1600L
            )
            putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS,
                1400L
            )
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                if (language == JarvisLanguage.HINDI) {
                    "JARVIS सुन रहा है... हिन्दी या अंग्रेज़ी में बोलें"
                } else {
                    "JARVIS is listening..."
                }
            )
        }
    }

    fun startListening(language: JarvisLanguage) {
        runOnMain {
            if (!isRecognitionAvailable()) {
                val fallbackIntent = buildRecognizerIntent(language)
                if (fallbackIntent.resolveActivity(context.packageManager) != null) {
                    onRequestFallbackIntent(fallbackIntent)
                } else {
                    val msg = if (language == JarvisLanguage.HINDI) {
                        "इस डिवाइस पर स्पीच रिकग्निशन सेवा उपलब्ध नहीं है।"
                    } else {
                        "Speech recognition service is not available on this device."
                    }
                    onErrorMessage(msg)
                }
                return@runOnMain
            }

            cancelAndDestroyInternal()
            lastPartialText = ""

            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer = recognizer

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _isListening.value = true
                    _partialText.value = ""
                    lastPartialText = ""
                }

                override fun onBeginningOfSpeech() {
                    _isListening.value = true
                }

                override fun onRmsChanged(rmsdB: Float) {
                    // Normalize dB (-2..10 typical) into 0f..1f for Arc Reactor visualizer
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                    _rmsLevel.value = normalized
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    _rmsLevel.value = 0f
                }

                override fun onError(error: Int) {
                    Log.w(TAG, "SpeechRecognizer error code: $error")
                    val salvaged = lastPartialText.trim()
                    _isListening.value = false
                    _rmsLevel.value = 0f
                    _partialText.value = ""
                    lastPartialText = ""

                    // Deliver partial Hindi/English transcript if speech ended abruptly with NO_MATCH
                    if (salvaged.isNotEmpty() &&
                        (error == SpeechRecognizer.ERROR_NO_MATCH ||
                            error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
                    ) {
                        onFinalResult(salvaged)
                        return
                    }

                    if (error == SpeechRecognizer.ERROR_CLIENT) return

                    val message = mapSpeechError(error, language)
                    onErrorMessage(message)
                }

                override fun onResults(results: Bundle?) {
                    _isListening.value = false
                    _rmsLevel.value = 0f
                    val matches =
                        results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val spoken = matches?.firstOrNull()?.trim().orEmpty()
                        .ifBlank { lastPartialText.trim() }
                    _partialText.value = ""
                    lastPartialText = ""
                    if (spoken.isNotEmpty()) {
                        onFinalResult(spoken)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (partial.isNotEmpty()) {
                        lastPartialText = partial
                        _partialText.value = partial
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            try {
                _isListening.value = true
                recognizer.startListening(buildRecognizerIntent(language))
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start listening", e)
                _isListening.value = false
                val fallbackIntent = buildRecognizerIntent(language)
                if (fallbackIntent.resolveActivity(context.packageManager) != null) {
                    onRequestFallbackIntent(fallbackIntent)
                } else {
                    onErrorMessage(e.localizedMessage ?: "Microphone failed to start.")
                }
            }
        }
    }

    /**
     * Gracefully ends recording so Android can finish transcribing and invoke onResults
     * instead of discarding the user's Hindi/English utterance.
     */
    fun finishListening() {
        runOnMain {
            val recognizer = speechRecognizer
            if (recognizer != null && _isListening.value) {
                try {
                    _isListening.value = false
                    _rmsLevel.value = 0f
                    recognizer.stopListening()
                } catch (e: Exception) {
                    Log.w(TAG, "Error finishing SpeechRecognizer", e)
                    cancelAndDestroyInternal()
                }
            } else {
                cancelAndDestroyInternal()
            }
        }
    }

    fun stopListening() {
        runOnMain {
            cancelAndDestroyInternal()
        }
    }

    private fun cancelAndDestroyInternal() {
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping SpeechRecognizer", e)
        } finally {
            speechRecognizer = null
            _isListening.value = false
            _rmsLevel.value = 0f
            _partialText.value = ""
            lastPartialText = ""
        }
    }

    fun destroy() {
        stopListening()
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private fun mapSpeechError(error: Int, language: JarvisLanguage): String {
        val hi = language == JarvisLanguage.HINDI
        return when (error) {
            SpeechRecognizer.ERROR_AUDIO ->
                if (hi) "माइक्रोफ़ोन ऑडियो कैप्चर करने में समस्या हुई।" else "Audio recording error."
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                if (hi) "माइक्रोफ़ोन अनुमति आवश्यक है।" else "Microphone permission is required."
            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                if (hi) "स्पीच रिकग्निशन के लिए इंटरनेट कनेक्शन जाँचें।" else "Network error during voice recognition."
            SpeechRecognizer.ERROR_NO_MATCH ->
                if (hi) "आवाज़ स्पष्ट नहीं सुनाई दी, कृपया दोबारा बोलें।" else "Didn't catch that. Please try speaking again."
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                if (hi) "कोई आवाज़ नहीं सुनाई दी। माइक दबाकर फिर बोलें।" else "No speech detected. Tap the mic to try again."
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                if (hi) "स्पीच इंजन व्यस्त है, कृपया एक क्षण बाद प्रयास करें।" else "Voice recognizer is busy. Please try again."
            else ->
                if (hi) "वॉइस इनपुट में त्रुटि (कोड $error)।" else "Voice input error (code $error)."
        }
    }
}

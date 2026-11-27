package com.example.device

import android.content.Context
import android.content.Intent
import android.os.Bundle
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
    private val onErrorMessage: (String) -> Unit
) {
    private var speechRecognizer: SpeechRecognizer? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    fun isRecognitionAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(context)

    fun startListening(language: JarvisLanguage) {
        if (!isRecognitionAvailable()) {
            val msg = if (language == JarvisLanguage.HINDI) {
                "इस डिवाइस पर स्पीच रिकग्निशन सेवा उपलब्ध नहीं है।"
            } else {
                "Speech recognition service is not available on this device."
            }
            onErrorMessage(msg)
            return
        }

        stopListening()

        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        speechRecognizer = recognizer

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _isListening.value = true
                _partialText.value = ""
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
                _isListening.value = false
                _rmsLevel.value = 0f
                _partialText.value = ""

                if (error == SpeechRecognizer.ERROR_CLIENT) return

                val message = mapSpeechError(error, language)
                onErrorMessage(message)
            }

            override fun onResults(results: Bundle?) {
                _isListening.value = false
                _rmsLevel.value = 0f
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val spoken = matches?.firstOrNull()?.trim().orEmpty()
                _partialText.value = ""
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
                    _partialText.value = partial
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1600L)
        }

        try {
            _isListening.value = true
            recognizer.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start listening", e)
            _isListening.value = false
            onErrorMessage(e.localizedMessage ?: "Microphone failed to start.")
        }
    }

    fun stopListening() {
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
        }
    }

    fun destroy() {
        stopListening()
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

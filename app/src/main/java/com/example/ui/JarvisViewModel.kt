package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.JarvisAiRepository
import com.example.data.ChatMessageEntity
import com.example.data.ChatRepository
import com.example.data.JarvisDatabase
import com.example.data.JarvisLanguage
import com.example.data.JarvisPreferencesRepository
import com.example.data.JarvisSettings
import com.example.device.JarvisSpeechManager
import com.example.device.JarvisTtsManager
import com.example.device.QuickActionLauncher
import com.example.device.QuickAppAction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "JarvisViewModel"

enum class JarvisCoreState {
    STANDBY,
    LISTENING,
    THINKING,
    SPEAKING,
    ERROR
}

data class JarvisUiState(
    val messages: List<ChatMessageEntity> = emptyList(),
    val settings: JarvisSettings = JarvisSettings(),
    val inputText: String = "",
    val streamingReply: String? = null,
    val isGenerating: Boolean = false,
    val isListening: Boolean = false,
    val partialSpeechText: String = "",
    val micRmsLevel: Float = 0f,
    val isSpeaking: Boolean = false,
    val speakingMessageId: Long? = null,
    val hindiVoiceAvailable: Boolean = true,
    val errorMessage: String? = null,
    val lastFailedPrompt: String? = null,
    val showSettings: Boolean = false
) {
    val coreState: JarvisCoreState
        get() = when {
            isListening -> JarvisCoreState.LISTENING
            isGenerating -> JarvisCoreState.THINKING
            isSpeaking -> JarvisCoreState.SPEAKING
            errorMessage != null -> JarvisCoreState.ERROR
            else -> JarvisCoreState.STANDBY
        }
}

private data class InternalSessionState(
    val inputText: String = "",
    val streamingReply: String? = null,
    val isGenerating: Boolean = false,
    val errorMessage: String? = null,
    val lastFailedPrompt: String? = null,
    val showSettings: Boolean = false
)

class JarvisViewModel(application: Application) : AndroidViewModel(application) {

    private val chatRepository = ChatRepository(
        JarvisDatabase.getInstance(application).chatMessageDao()
    )
    private val preferencesRepository = JarvisPreferencesRepository(application)
    private val aiRepository = JarvisAiRepository()
    private val ttsManager = JarvisTtsManager(application)
    private val quickActionLauncher = QuickActionLauncher(application)

    private val speechManager = JarvisSpeechManager(
        context = application,
        onFinalResult = { spokenText ->
            sendUserMessage(spokenText)
        },
        onErrorMessage = { msg ->
            _sessionState.update { it.copy(errorMessage = msg) }
        }
    )

    private val _sessionState = MutableStateFlow(InternalSessionState())
    private var activeGenerationJob: Job? = null

    private val speechCombined = combine(
        speechManager.isListening,
        speechManager.partialText,
        speechManager.rmsLevel
    ) { listening, partial, rms -> Triple(listening, partial, rms) }

    private val ttsCombined = combine(
        ttsManager.isSpeaking,
        ttsManager.speakingMessageId,
        ttsManager.hindiVoiceAvailable
    ) { speaking, msgId, hiAvail -> Triple(speaking, msgId, hiAvail) }

    val uiState: StateFlow<JarvisUiState> = combine(
        chatRepository.messages,
        preferencesRepository.settingsFlow,
        _sessionState,
        speechCombined,
        ttsCombined
    ) { messages, settings, session, speech, tts ->
        JarvisUiState(
            messages = messages,
            settings = settings,
            inputText = session.inputText,
            streamingReply = session.streamingReply,
            isGenerating = session.isGenerating,
            isListening = speech.first,
            partialSpeechText = speech.second,
            micRmsLevel = speech.third,
            isSpeaking = tts.first,
            speakingMessageId = tts.second,
            hindiVoiceAvailable = tts.third,
            errorMessage = session.errorMessage,
            lastFailedPrompt = session.lastFailedPrompt,
            showSettings = session.showSettings
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = JarvisUiState()
    )

    init {
        // Keep TTS voice aligned with stored preferences
        viewModelScope.launch {
            preferencesRepository.settingsFlow.collect { settings ->
                ttsManager.applyVoiceConfig(
                    language = settings.language,
                    rate = settings.speechRate,
                    pitch = settings.speechPitch
                )
            }
        }
    }

    fun onInputTextChanged(text: String) {
        _sessionState.update { it.copy(inputText = text, errorMessage = null) }
    }

    fun openSettings() {
        _sessionState.update { it.copy(showSettings = true) }
    }

    fun closeSettings() {
        _sessionState.update { it.copy(showSettings = false) }
    }

    fun dismissError() {
        _sessionState.update { it.copy(errorMessage = null, lastFailedPrompt = null) }
    }

    fun setLanguage(language: JarvisLanguage) {
        viewModelScope.launch {
            preferencesRepository.setLanguage(language)
        }
    }

    fun toggleLanguage() {
        val next = if (uiState.value.settings.language == JarvisLanguage.HINDI) {
            JarvisLanguage.ENGLISH
        } else {
            JarvisLanguage.HINDI
        }
        setLanguage(next)
    }

    fun setAutoSpeak(enabled: Boolean) {
        if (!enabled) ttsManager.stop()
        viewModelScope.launch {
            preferencesRepository.setAutoSpeak(enabled)
        }
    }

    fun setSpeechRate(rate: Float) {
        viewModelScope.launch {
            preferencesRepository.setSpeechRate(rate)
        }
    }

    fun setSpeechPitch(pitch: Float) {
        viewModelScope.launch {
            preferencesRepository.setSpeechPitch(pitch)
        }
    }

    fun setHonorific(honorific: String) {
        viewModelScope.launch {
            preferencesRepository.setHonorific(honorific)
        }
    }

    fun clearHistory() {
        ttsManager.stop()
        activeGenerationJob?.cancel()
        viewModelScope.launch {
            chatRepository.clearHistory()
            _sessionState.update {
                it.copy(
                    streamingReply = null,
                    isGenerating = false,
                    errorMessage = null,
                    lastFailedPrompt = null
                )
            }
        }
    }

    fun startVoiceListening() {
        ttsManager.stop()
        _sessionState.update { it.copy(errorMessage = null) }
        speechManager.startListening(uiState.value.settings.language)
    }

    fun stopVoiceListening() {
        speechManager.stopListening()
    }

    fun stopSpeaking() {
        ttsManager.stop()
    }

    fun speakMessage(message: ChatMessageEntity) {
        val currentState = uiState.value
        if (currentState.isSpeaking && currentState.speakingMessageId == message.id) {
            ttsManager.stop()
            return
        }
        val msgLanguage = JarvisLanguage.fromCode(message.languageCode)
        ttsManager.speak(
            text = message.content,
            language = msgLanguage,
            rate = currentState.settings.speechRate,
            pitch = currentState.settings.speechPitch,
            messageId = message.id
        )
    }

    fun openDeviceTtsSettings() {
        ttsManager.openTtsSettings()
    }

    fun executeQuickAction(action: QuickAppAction) {
        val currentSettings = uiState.value.settings
        ttsManager.stop()
        viewModelScope.launch {
            val outcome = quickActionLauncher.launchQuickAction(
                action = action,
                language = currentSettings.language,
                honorific = currentSettings.effectiveHonorific
            )
            val savedId = chatRepository.saveMessage(
                role = "assistant",
                content = outcome.replyText,
                language = currentSettings.language,
                actionLabel = outcome.actionBadge
            )
            if (currentSettings.autoSpeak) {
                ttsManager.speak(
                    text = outcome.replyText,
                    language = currentSettings.language,
                    rate = currentSettings.speechRate,
                    pitch = currentSettings.speechPitch,
                    messageId = savedId
                )
            }
        }
    }

    fun retryLastFailedPrompt() {
        val prompt = _sessionState.value.lastFailedPrompt ?: return
        _sessionState.update { it.copy(errorMessage = null, lastFailedPrompt = null) }
        requestGeminiReply(prompt, saveUserTurn = false)
    }

    fun sendCurrentInput() {
        val text = _sessionState.value.inputText.trim()
        if (text.isEmpty()) return
        _sessionState.update { it.copy(inputText = "") }
        sendUserMessage(text)
    }

    fun sendUserMessage(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty()) return

        ttsManager.stop()
        speechManager.stopListening()

        val currentSettings = uiState.value.settings
        val directOutcome = quickActionLauncher.tryHandleDirectCommand(
            rawInput = prompt,
            language = currentSettings.language,
            honorific = currentSettings.effectiveHonorific
        )

        if (directOutcome != null) {
            viewModelScope.launch {
                chatRepository.saveMessage(
                    role = "user",
                    content = prompt,
                    language = currentSettings.language
                )
                val assistantId = chatRepository.saveMessage(
                    role = "assistant",
                    content = directOutcome.replyText,
                    language = currentSettings.language,
                    actionLabel = directOutcome.actionBadge
                )
                if (currentSettings.autoSpeak) {
                    ttsManager.speak(
                        text = directOutcome.replyText,
                        language = currentSettings.language,
                        rate = currentSettings.speechRate,
                        pitch = currentSettings.speechPitch,
                        messageId = assistantId
                    )
                }
            }
            return
        }

        requestGeminiReply(prompt, saveUserTurn = true)
    }

    private fun requestGeminiReply(prompt: String, saveUserTurn: Boolean) {
        activeGenerationJob?.cancel()
        val snapshotSettings = uiState.value.settings
        val priorMessages = uiState.value.messages

        activeGenerationJob = viewModelScope.launch {
            if (saveUserTurn) {
                chatRepository.saveMessage(
                    role = "user",
                    content = prompt,
                    language = snapshotSettings.language
                )
            }

            _sessionState.update {
                it.copy(
                    isGenerating = true,
                    streamingReply = "",
                    errorMessage = null,
                    lastFailedPrompt = null
                )
            }

            try {
                val reply = aiRepository.streamReply(
                    prompt = prompt,
                    recentMessages = priorMessages,
                    language = snapshotSettings.language,
                    honorific = snapshotSettings.effectiveHonorific,
                    onChunk = { partial ->
                        _sessionState.update { it.copy(streamingReply = partial) }
                    }
                )

                val savedId = chatRepository.saveMessage(
                    role = "assistant",
                    content = reply,
                    language = snapshotSettings.language
                )

                _sessionState.update {
                    it.copy(
                        isGenerating = false,
                        streamingReply = null
                    )
                }

                if (snapshotSettings.autoSpeak) {
                    ttsManager.speak(
                        text = reply,
                        language = snapshotSettings.language,
                        rate = snapshotSettings.speechRate,
                        pitch = snapshotSettings.speechPitch,
                        messageId = savedId
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini request timed out", e)
                val msg = if (snapshotSettings.language == JarvisLanguage.HINDI) {
                    "उत्तर मिलने में समय सीमा समाप्त हो गई। कृपया इंटरनेट जाँचें और पुनः प्रयास करें।"
                } else {
                    "Response timed out after 60 seconds. Please check your connection and try again."
                }
                _sessionState.update {
                    it.copy(
                        isGenerating = false,
                        streamingReply = null,
                        errorMessage = msg,
                        lastFailedPrompt = prompt
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini request failed", e)
                val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: run {
                    if (snapshotSettings.language == JarvisLanguage.HINDI) {
                        "Gemini AI से जुड़ने में त्रुटि हुई। कृपया पुनः प्रयास करें।"
                    } else {
                        "Failed to reach Gemini AI. Please try again."
                    }
                }
                _sessionState.update {
                    it.copy(
                        isGenerating = false,
                        streamingReply = null,
                        errorMessage = msg,
                        lastFailedPrompt = prompt
                    )
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        speechManager.destroy()
        ttsManager.shutdown()
    }
}

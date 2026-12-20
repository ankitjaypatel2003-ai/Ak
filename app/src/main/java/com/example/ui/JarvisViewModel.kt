package com.example.ui

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.JarvisAiRepository
import com.example.ai.PhotoAspectOption
import com.example.ai.QuotaErrorMapper
import com.example.ai.ReelScene
import com.example.ai.ReelStoryboard
import com.example.ai.ResearchResult
import com.example.ai.WebSource
import com.example.data.AssistantTaskEntity
import com.example.data.ChatMessageEntity
import com.example.data.ChatProvider
import com.example.data.ChatRepository
import com.example.data.ImageProvider
import com.example.data.JarvisDatabase
import com.example.data.JarvisLanguage
import com.example.data.JarvisPreferencesRepository
import com.example.data.MemoryRepository
import com.example.data.ResearchHistoryEntity
import com.example.data.ResearchRepository
import com.example.data.SecureKeyStore
import com.example.data.StoredApiKeys
import com.example.data.TaskRepository
import com.example.data.VideoProvider
import com.example.data.decodeResearchSources
import com.example.device.DirectCommandResult
import com.example.device.JarvisSpeechManager
import com.example.device.JarvisTtsManager
import com.example.device.QuickActionLauncher
import com.example.device.QuickAppAction
import com.example.firebase.FirebaseBootstrap
import com.example.media.MediaExportManager
import com.example.media.ReelMotionStyle
import com.example.media.ReelVisualTheme
import com.example.media.VideoAspectOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "JarvisViewModel"

private data class SessionData(
    val activeTab: JarvisTab = JarvisTab.CHAT,
    val inputText: String = "",
    val streamingReply: String? = null,
    val isGenerating: Boolean = false,
    val errorMessage: String? = null,
    val isQuotaError: Boolean = false,
    val lastFailedPrompt: String? = null,
    val showSettings: Boolean = false,
    val showAgentsHub: Boolean = false,
    val museBusy: Boolean = false,
    val museStatus: String? = null,
    val wabiBusy: Boolean = false,
    val wabiStatus: String? = null,
    val fallbackSpeechIntent: Intent? = null,
    val studio: StudioState = StudioState(),
    val researchQuery: String = "",
    val researchState: ResearchUiState = ResearchUiState.Idle,
    val isParsingTask: Boolean = false,
    val statusToast: String? = null,
    val storedKeys: StoredApiKeys = StoredApiKeys(),
    val pendingSuperAgentRoute: Pair<String, String>? = null
)

class JarvisViewModel(application: Application) : AndroidViewModel(application) {

    private val db = JarvisDatabase.getInstance(application)
    private val chatRepository = ChatRepository(db.chatMessageDao())
    private val memoryRepository = MemoryRepository(db.memoryNoteDao())
    private val taskRepository = TaskRepository(db.assistantTaskDao())
    private val researchRepository = ResearchRepository(db.researchHistoryDao())
    private val preferencesRepository = JarvisPreferencesRepository(application)
    private val secureKeyStore = SecureKeyStore(application)

    private val aiRepository = JarvisAiRepository()
    private val quickActionLauncher = QuickActionLauncher(application)
    private val mediaExportManager = MediaExportManager(application)

    private val _session = MutableStateFlow(
        SessionData(storedKeys = secureKeyStore.loadKeys())
    )
    private var activeGenerationJob: Job? = null
    private var consecutiveVoiceErrors = 0

    private val ttsManager = JarvisTtsManager(
        context = application,
        onUtteranceCompleted = {
            handleContinuousLoopAfterSpeech()
        }
    )

    private val speechManager = JarvisSpeechManager(
        context = application,
        onFinalResult = { spokenText ->
            consecutiveVoiceErrors = 0
            sendUserMessage(spokenText)
        },
        onErrorMessage = { msg ->
            consecutiveVoiceErrors++
            _session.update { it.copy(errorMessage = msg) }
            // Safety valve: stop continuous loop after 2 consecutive errors so mic never loops infinitely
            if (consecutiveVoiceErrors >= 2 && uiState.value.settings.continuousVoice) {
                viewModelScope.launch { preferencesRepository.setContinuousVoice(false) }
                consecutiveVoiceErrors = 0
            }
        },
        onRequestFallbackIntent = { intent ->
            _session.update { it.copy(fallbackSpeechIntent = intent) }
        }
    )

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

    private val roomCombined = combine(
        chatRepository.messages,
        memoryRepository.notes,
        taskRepository.tasks,
        researchRepository.history
    ) { messages, memories, tasks, research ->
        RoomBundle(messages, memories, tasks, research)
    }

    private data class RoomBundle(
        val messages: List<ChatMessageEntity>,
        val memories: List<com.example.data.MemoryNoteEntity>,
        val tasks: List<AssistantTaskEntity>,
        val research: List<ResearchHistoryEntity>
    )

    val uiState: StateFlow<JarvisUiState> = combine(
        roomCombined,
        preferencesRepository.settingsFlow,
        _session,
        speechCombined,
        ttsCombined
    ) { room, settings, session, speech, tts ->
        JarvisUiState(
            activeTab = session.activeTab,
            messages = room.messages,
            memories = room.memories,
            tasks = room.tasks,
            researchHistory = room.research,
            settings = settings,
            storedKeys = session.storedKeys,
            inputText = session.inputText,
            streamingReply = session.streamingReply,
            isGenerating = session.isGenerating,
            isListening = speech.first,
            partialSpeechText = speech.second,
            micRmsLevel = speech.third,
            isSpeaking = tts.first,
            speakingMessageId = tts.second,
            hindiVoiceAvailable = tts.third,
            speechServiceAvailable = speechManager.isRecognitionAvailable(),
            errorMessage = session.errorMessage,
            isQuotaError = session.isQuotaError,
            lastFailedPrompt = session.lastFailedPrompt,
            showSettings = session.showSettings,
            showAgentsHub = session.showAgentsHub,
            museBusy = session.museBusy,
            museStatus = session.museStatus,
            wabiBusy = session.wabiBusy,
            wabiStatus = session.wabiStatus,
            fallbackSpeechIntent = session.fallbackSpeechIntent,
            studio = session.studio,
            researchQuery = session.researchQuery,
            researchState = session.researchState,
            isParsingTask = session.isParsingTask,
            statusToast = session.statusToast,
            pendingSuperAgentRoute = session.pendingSuperAgentRoute
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = JarvisUiState()
    )

    init {
        viewModelScope.launch {
            preferencesRepository.settingsFlow.collect { settings ->
                ttsManager.applyVoiceConfig(settings.language, settings.speechRate, settings.speechPitch)
                if (FirebaseBootstrap.isEnabledByUser() != settings.firebaseOptionalEnabled) {
                    FirebaseBootstrap.setOptionalEnabled(getApplication(), settings.firebaseOptionalEnabled)
                }
            }
        }
    }

    private fun handleContinuousLoopAfterSpeech() {
        val state = uiState.value
        if (!state.settings.continuousVoice || state.activeTab != JarvisTab.CHAT || state.showSettings) {
            return
        }
        val hasMic = ContextCompat.checkSelfPermission(
            getApplication(),
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic) return

        viewModelScope.launch {
            delay(450L)
            val latest = uiState.value
            if (latest.settings.continuousVoice && !latest.isSpeaking && !latest.isGenerating && !latest.isListening) {
                speechManager.startListening(latest.settings.language)
            }
        }
    }

    fun selectTab(tab: JarvisTab) {
        if (tab != JarvisTab.CHAT) {
            speechManager.stopListening()
        }
        _session.update { it.copy(activeTab = tab) }
    }

    fun consumeStatusToast() {
        _session.update { it.copy(statusToast = null) }
    }

    fun onInputTextChanged(text: String) {
        _session.update { it.copy(inputText = text, errorMessage = null) }
    }

    fun openSettings() = _session.update { it.copy(showSettings = true, showAgentsHub = false) }
    fun closeSettings() = _session.update { it.copy(showSettings = false) }
    fun openAgentsHub() = _session.update {
        it.copy(showAgentsHub = true, showSettings = false, museStatus = null, wabiStatus = null)
    }
    fun closeAgentsHub() = _session.update { it.copy(showAgentsHub = false) }
    fun consumeSuperAgentRoute() = _session.update { it.copy(pendingSuperAgentRoute = null) }
    fun dismissError() = _session.update { it.copy(errorMessage = null, isQuotaError = false, lastFailedPrompt = null) }

    fun saveMuseAgentConfig(
        apiKey: String,
        modelId: String,
        activateAsChat: Boolean,
        toastText: String
    ) {
        val currentKeys = _session.value.storedKeys
        val updatedKeys = currentKeys.copy(museApiKey = apiKey.trim())
        secureKeyStore.saveKeys(updatedKeys)
        _session.update { it.copy(storedKeys = secureKeyStore.loadKeys(), statusToast = toastText) }
        viewModelScope.launch {
            preferencesRepository.setMuseModel(modelId)
            if (activateAsChat) {
                preferencesRepository.setChatProvider(ChatProvider.MUSE_AI_AGENT)
            }
        }
    }

    fun testMuseAgent(apiKey: String, modelId: String) {
        val lang = uiState.value.settings.language
        val keyToUse = apiKey.trim().ifBlank { _session.value.storedKeys.museApiKey }
        _session.update { it.copy(museBusy = true, museStatus = null) }
        viewModelScope.launch {
            try {
                val reply = aiRepository.testMuseConnection(keyToUse, modelId)
                _session.update { it.copy(museBusy = false, museStatus = "OK: $reply") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = QuotaErrorMapper.formatFriendlyMessage(e, "Muse AI Agent", lang)
                _session.update { it.copy(museBusy = false, museStatus = "ERR: $msg") }
            }
        }
    }

    fun saveWabiAgentConfig(
        apiKey: String,
        phoneNumberId: String,
        defaultRecipient: String,
        toastText: String
    ) {
        val currentKeys = _session.value.storedKeys
        val updatedKeys = currentKeys.copy(wabiApiKey = apiKey.trim())
        secureKeyStore.saveKeys(updatedKeys)
        _session.update { it.copy(storedKeys = secureKeyStore.loadKeys(), statusToast = toastText) }
        viewModelScope.launch {
            preferencesRepository.setWabiConfig(phoneNumberId, defaultRecipient)
        }
    }

    fun sendWabiQuickMessage(
        apiKey: String,
        phoneNumberId: String,
        recipient: String,
        messageText: String
    ) {
        val lang = uiState.value.settings.language
        val keyToUse = apiKey.trim().ifBlank { _session.value.storedKeys.wabiApiKey }
        _session.update { it.copy(wabiBusy = true, wabiStatus = null) }
        viewModelScope.launch {
            try {
                aiRepository.sendWabiAgentMessage(keyToUse, phoneNumberId, recipient, messageText)
                val okMsg = if (lang == JarvisLanguage.HINDI) {
                    "OK: Wabi AI से संदेश सफलतापूर्वक भेजा गया।"
                } else {
                    "OK: Message dispatched via Wabi AI."
                }
                _session.update { it.copy(wabiBusy = false, wabiStatus = okMsg) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = QuotaErrorMapper.formatFriendlyMessage(e, "Wabi AI", lang)
                _session.update { it.copy(wabiBusy = false, wabiStatus = "ERR: $msg") }
            }
        }
    }

    fun setLanguage(language: JarvisLanguage) {
        viewModelScope.launch { preferencesRepository.setLanguage(language) }
    }

    fun toggleLanguage() {
        val next = if (uiState.value.settings.language == JarvisLanguage.HINDI) {
            JarvisLanguage.ENGLISH
        } else JarvisLanguage.HINDI
        setLanguage(next)
    }

    fun setAutoSpeak(enabled: Boolean) {
        if (!enabled) ttsManager.stop()
        viewModelScope.launch { preferencesRepository.setAutoSpeak(enabled) }
    }

    fun setContinuousVoice(enabled: Boolean) {
        consecutiveVoiceErrors = 0
        viewModelScope.launch {
            preferencesRepository.setContinuousVoice(enabled)
            if (enabled) {
                preferencesRepository.setAutoSpeak(true)
            } else {
                speechManager.stopListening()
            }
        }
    }

    fun setSpeechRate(rate: Float) {
        viewModelScope.launch { preferencesRepository.setSpeechRate(rate) }
    }

    fun setSpeechPitch(pitch: Float) {
        viewModelScope.launch { preferencesRepository.setSpeechPitch(pitch) }
    }

    fun setHonorific(honorific: String) {
        viewModelScope.launch { preferencesRepository.setHonorific(honorific) }
    }

    fun setChatProvider(provider: ChatProvider) {
        viewModelScope.launch { preferencesRepository.setChatProvider(provider) }
    }

    fun setImageProvider(provider: ImageProvider) {
        viewModelScope.launch { preferencesRepository.setImageProvider(provider) }
    }

    fun setVideoProvider(provider: VideoProvider) {
        viewModelScope.launch { preferencesRepository.setVideoProvider(provider) }
    }

    fun setFirebaseOptionalEnabled(enabled: Boolean) {
        FirebaseBootstrap.setOptionalEnabled(getApplication(), enabled)
        viewModelScope.launch { preferencesRepository.setFirebaseOptionalEnabled(enabled) }
    }

    fun saveProviderKeysAndModels(
        keys: StoredApiKeys,
        geminiModel: String,
        groqModel: String,
        openRouterModel: String,
        hfImageModel: String,
        toastText: String
    ) {
        secureKeyStore.saveKeys(keys)
        val refreshed = secureKeyStore.loadKeys()
        _session.update { it.copy(storedKeys = refreshed, statusToast = toastText) }
        viewModelScope.launch {
            preferencesRepository.setModelNames(geminiModel, groqModel, openRouterModel, hfImageModel)
        }
    }

    fun clearAllProviderKeys(toastText: String) {
        secureKeyStore.clearAllKeys()
        _session.update { it.copy(storedKeys = StoredApiKeys(), statusToast = toastText) }
    }

    fun clearHistory() {
        ttsManager.stop()
        activeGenerationJob?.cancel()
        viewModelScope.launch {
            chatRepository.clearHistory()
            _session.update {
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
        consecutiveVoiceErrors = 0
        _session.update { it.copy(errorMessage = null) }
        speechManager.startListening(uiState.value.settings.language)
    }

    fun stopVoiceListening() {
        speechManager.finishListening()
    }

    fun consumeFallbackSpeechIntent() = _session.update { it.copy(fallbackSpeechIntent = null) }
    fun stopSpeaking() = ttsManager.stop()

    fun speakMessage(message: ChatMessageEntity) {
        val currentState = uiState.value
        if (currentState.isSpeaking && currentState.speakingMessageId == message.id) {
            ttsManager.stop()
            return
        }
        ttsManager.speak(
            text = message.content,
            language = JarvisLanguage.fromCode(message.languageCode),
            rate = currentState.settings.speechRate,
            pitch = currentState.settings.speechPitch,
            messageId = message.id
        )
    }

    fun speakPlainText(text: String) {
        val s = uiState.value.settings
        ttsManager.speak(text, s.language, s.speechRate, s.speechPitch, messageId = null)
    }

    fun openDeviceTtsSettings() {
        ttsManager.openTtsSettings()
    }

    fun openAppSettings() {
        quickActionLauncher.openAppSettings()
    }

    fun openExternalUrl(url: String) {
        quickActionLauncher.openUrl(url)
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
                    outcome.replyText,
                    currentSettings.language,
                    currentSettings.speechRate,
                    currentSettings.speechPitch,
                    savedId
                )
            }
        }
    }

    fun retryLastFailedPrompt() {
        val prompt = _session.value.lastFailedPrompt ?: return
        _session.update { it.copy(errorMessage = null, lastFailedPrompt = null) }
        requestGeminiReply(prompt, saveUserTurn = false)
    }

    fun sendCurrentInput() {
        val text = _session.value.inputText.trim()
        if (text.isEmpty()) return
        _session.update { it.copy(inputText = "") }
        sendUserMessage(text)
    }

    fun sendUserMessage(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty()) return

        ttsManager.stop()
        speechManager.stopListening()

        val currentSettings = uiState.value.settings
        val directResult = quickActionLauncher.tryHandleDirectCommand(
            rawInput = prompt,
            language = currentSettings.language,
            honorific = currentSettings.effectiveHonorific
        )

        if (directResult != null) {
            viewModelScope.launch {
                chatRepository.saveMessage("user", prompt, currentSettings.language)
                when (directResult) {
                    is DirectCommandResult.SaveMemory ->
                        memoryRepository.addNote(directResult.memoryText, "FACT")
                    is DirectCommandResult.CreateTask ->
                        taskRepository.addTask(
                            title = directResult.title,
                            scheduleText = directResult.scheduleText,
                            hour = directResult.hour,
                            minute = directResult.minute,
                            category = directResult.category
                        )
                    is DirectCommandResult.AppLaunched -> Unit
                    is DirectCommandResult.OpenSuperAgent -> {
                        when (directResult.moduleKey) {
                            "STUDIO_PHOTO" -> _session.update { s ->
                                s.copy(activeTab = JarvisTab.STUDIO, studio = s.studio.copy(selectedSubTab = 0))
                            }
                            "STUDIO_VIDEO" -> _session.update { s ->
                                s.copy(activeTab = JarvisTab.STUDIO, studio = s.studio.copy(selectedSubTab = 1))
                            }
                            "ACCOUNTS_WABI" -> _session.update {
                                it.copy(activeTab = JarvisTab.HUB_360, pendingSuperAgentRoute = "ACCOUNTS" to directResult.prefill)
                            }
                            else -> _session.update {
                                it.copy(activeTab = JarvisTab.HUB_360, pendingSuperAgentRoute = directResult.moduleKey to directResult.prefill)
                            }
                        }
                    }
                }
                val assistantId = chatRepository.saveMessage(
                    role = "assistant",
                    content = directResult.replyText,
                    language = currentSettings.language,
                    actionLabel = directResult.actionBadge
                )
                if (currentSettings.autoSpeak) {
                    ttsManager.speak(
                        directResult.replyText,
                        currentSettings.language,
                        currentSettings.speechRate,
                        currentSettings.speechPitch,
                        assistantId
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
        val providerSettings = uiState.value.providerSettings
        val priorMessages = uiState.value.messages
        val memories = uiState.value.memories

        activeGenerationJob = viewModelScope.launch {
            if (saveUserTurn) {
                chatRepository.saveMessage("user", prompt, snapshotSettings.language)
            }
            _session.update {
                it.copy(
                    isGenerating = true,
                    streamingReply = "",
                    errorMessage = null,
                    isQuotaError = false,
                    lastFailedPrompt = null
                )
            }
            try {
                val reply = aiRepository.streamReply(
                    prompt = prompt,
                    recentMessages = priorMessages,
                    memories = memories,
                    language = snapshotSettings.language,
                    honorific = snapshotSettings.effectiveHonorific,
                    providerSettings = providerSettings,
                    onChunk = { partial ->
                        _session.update { it.copy(streamingReply = partial) }
                    }
                )
                val savedId = chatRepository.saveMessage("assistant", reply, snapshotSettings.language)
                _session.update { it.copy(isGenerating = false, streamingReply = null) }
                if (snapshotSettings.autoSpeak) {
                    ttsManager.speak(
                        reply,
                        snapshotSettings.language,
                        snapshotSettings.speechRate,
                        snapshotSettings.speechPitch,
                        savedId
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI chat request timed out", e)
                val msg = QuotaErrorMapper.formatFriendlyMessage(
                    e, providerSettings.chatProvider.titleEn, snapshotSettings.language
                )
                _session.update {
                    it.copy(
                        isGenerating = false,
                        streamingReply = null,
                        errorMessage = msg,
                        isQuotaError = false,
                        lastFailedPrompt = prompt
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI chat request failed", e)
                val msg = QuotaErrorMapper.formatFriendlyMessage(
                    e, providerSettings.chatProvider.titleEn, snapshotSettings.language
                )
                val isQuota = QuotaErrorMapper.isQuotaOrBillingError(e)
                _session.update {
                    it.copy(
                        isGenerating = false,
                        streamingReply = null,
                        errorMessage = msg,
                        isQuotaError = isQuota,
                        lastFailedPrompt = prompt
                    )
                }
            }
        }
    }

    // ---- Studio: AI Photo Generation & Editing ----
    fun selectStudioSubTab(index: Int) {
        _session.update { it.copy(studio = it.studio.copy(selectedSubTab = index)) }
    }

    fun onPhotoPromptChange(text: String) {
        _session.update { it.copy(studio = it.studio.copy(photoPrompt = text)) }
    }

    fun selectPhotoAspect(aspect: PhotoAspectOption) {
        _session.update { it.copy(studio = it.studio.copy(photoAspect = aspect)) }
    }

    fun attachReferencePhoto(uri: Uri) {
        viewModelScope.launch {
            val bitmap = mediaExportManager.loadBitmapFromUri(uri)
            if (bitmap != null) {
                _session.update { it.copy(studio = it.studio.copy(referenceBitmap = bitmap)) }
            }
        }
    }

    fun clearReferencePhoto() {
        _session.update { it.copy(studio = it.studio.copy(referenceBitmap = null)) }
    }

    fun generatePhoto() {
        val current = _session.value.studio
        val prompt = current.photoPrompt.trim()
        if (prompt.isEmpty()) return
        val providerSettings = uiState.value.providerSettings
        val language = uiState.value.settings.language

        _session.update { it.copy(studio = it.studio.copy(photoState = PhotoGenState.Loading)) }
        viewModelScope.launch {
            try {
                val bitmap = aiRepository.generatePhoto(
                    prompt = prompt,
                    aspectOption = current.photoAspect,
                    providerSettings = providerSettings,
                    sourceBitmap = current.referenceBitmap
                )
                _session.update {
                    it.copy(studio = it.studio.copy(photoState = PhotoGenState.Success(bitmap)))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Photo generation failed", e)
                val msg = QuotaErrorMapper.formatFriendlyMessage(
                    e, providerSettings.imageProvider.titleEn, language
                )
                _session.update {
                    it.copy(
                        studio = it.studio.copy(
                            photoState = PhotoGenState.Error(
                                message = msg,
                                isQuotaError = QuotaErrorMapper.isQuotaOrBillingError(e)
                            )
                        )
                    )
                }
            }
        }
    }

    fun saveGeneratedPhoto(successToast: String, failToast: String) {
        val photoState = _session.value.studio.photoState as? PhotoGenState.Success ?: return
        viewModelScope.launch {
            val uri = mediaExportManager.saveBitmapToGallery(photoState.bitmap)
            if (uri != null) {
                _session.update {
                    it.copy(
                        studio = it.studio.copy(photoState = photoState.copy(savedUri = uri)),
                        statusToast = successToast
                    )
                }
            } else {
                _session.update { it.copy(statusToast = failToast) }
            }
        }
    }

    fun shareGeneratedPhoto(failToast: String) {
        val photoState = _session.value.studio.photoState as? PhotoGenState.Success ?: return
        viewModelScope.launch {
            val uri = photoState.savedUri ?: mediaExportManager.saveBitmapToGallery(photoState.bitmap)
            if (uri != null) {
                _session.update {
                    it.copy(studio = it.studio.copy(photoState = photoState.copy(savedUri = uri)))
                }
                mediaExportManager.shareImage(uri)
            } else {
                _session.update { it.copy(statusToast = failToast) }
            }
        }
    }

    fun sendPhotoToReelStudio(toastText: String) {
        val photoState = _session.value.studio.photoState as? PhotoGenState.Success ?: return
        _session.update {
            val updated = (it.studio.reelPhotos + photoState.bitmap).takeLast(8)
            it.copy(
                studio = it.studio.copy(
                    reelPhotos = updated,
                    selectedSubTab = 1
                ),
                statusToast = toastText
            )
        }
    }

    // ---- Studio: Local Video Editor & MP4 Exporter ----
    fun onReelTopicChange(text: String) {
        _session.update { it.copy(studio = it.studio.copy(reelTopic = text)) }
    }

    fun addVideoPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val loaded = uris.take(6).mapNotNull { mediaExportManager.loadBitmapFromUri(it) }
            if (loaded.isNotEmpty()) {
                _session.update {
                    val combined = (it.studio.reelPhotos + loaded).take(8)
                    it.copy(studio = it.studio.copy(reelPhotos = combined))
                }
            }
        }
    }

    fun removeVideoPhotoAt(index: Int) {
        _session.update {
            val current = it.studio.reelPhotos
            if (index !in current.indices) return@update it
            val updated = current.toMutableList().apply { removeAt(index) }
            it.copy(studio = it.studio.copy(reelPhotos = updated))
        }
    }

    fun clearReelBackground() {
        _session.update { it.copy(studio = it.studio.copy(reelPhotos = emptyList())) }
    }

    fun setVideoTheme(theme: ReelVisualTheme) {
        _session.update {
            it.copy(studio = it.studio.copy(videoEditConfig = it.studio.videoEditConfig.copy(theme = theme)))
        }
    }

    fun setVideoMotion(motion: ReelMotionStyle) {
        _session.update {
            it.copy(studio = it.studio.copy(videoEditConfig = it.studio.videoEditConfig.copy(motionStyle = motion)))
        }
    }

    fun setVideoAspect(aspect: VideoAspectOption) {
        _session.update {
            it.copy(studio = it.studio.copy(videoEditConfig = it.studio.videoEditConfig.copy(aspect = aspect)))
        }
    }

    fun setVideoFps(fps: Int) {
        val safeFps = if (fps >= 24) 24 else 15
        _session.update {
            it.copy(studio = it.studio.copy(videoEditConfig = it.studio.videoEditConfig.copy(fps = safeFps)))
        }
    }

    fun startOfflineVideoStoryboard() {
        val topic = _session.value.studio.reelTopic.trim()
        val hi = uiState.value.settings.language == JarvisLanguage.HINDI
        val title = topic.ifBlank { if (hi) "मेरा JARVIS वीडियो" else "My JARVIS Video" }
        val storyboard = ReelStoryboard(
            title = title,
            hook = if (hi) "यह खास झलक देखें" else "Watch this highlight reel",
            hashtags = listOf("#JARVIS", "#Shorts", "#Reels"),
            musicMood = "Futuristic Synth",
            scenes = listOf(
                ReelScene(1, 3, if (hi) "शुरुआत: $title" else "Intro: $title", title, "Opening frame"),
                ReelScene(2, 3, if (hi) "मुख्य झलक यहाँ लिखें" else "Highlight moment here", "", "Mid shot"),
                ReelScene(3, 3, if (hi) "देखने के लिए धन्यवाद!" else "Thanks for watching!", "", "Outro card")
            )
        )
        _session.update {
            it.copy(studio = it.studio.copy(reelState = ReelGenState.ScriptReady(storyboard)))
        }
    }

    fun updateSceneCaption(index: Int, newCaption: String) {
        updateCurrentStoryboard { sb ->
            if (index !in sb.scenes.indices) return@updateCurrentStoryboard sb
            val updated = sb.scenes.toMutableList()
            updated[index] = updated[index].copy(caption = newCaption.take(80))
            sb.copy(scenes = updated)
        }
    }

    fun updateSceneDuration(index: Int, newDurationSec: Int) {
        updateCurrentStoryboard { sb ->
            if (index !in sb.scenes.indices) return@updateCurrentStoryboard sb
            val updated = sb.scenes.toMutableList()
            updated[index] = updated[index].copy(durationSec = newDurationSec.coerceIn(2, 6))
            sb.copy(scenes = updated)
        }
    }

    fun addEmptyScene() {
        updateCurrentStoryboard { sb ->
            if (sb.scenes.size >= 8) return@updateCurrentStoryboard sb
            val hi = uiState.value.settings.language == JarvisLanguage.HINDI
            val nextNum = sb.scenes.size + 1
            val added = ReelScene(
                sceneNumber = nextNum,
                durationSec = 3,
                caption = if (hi) "नया सीन $nextNum" else "New Scene $nextNum",
                voiceover = "",
                visualDirection = ""
            )
            sb.copy(scenes = sb.scenes + added)
        }
    }

    fun deleteScene(index: Int) {
        updateCurrentStoryboard { sb ->
            if (sb.scenes.size <= 1 || index !in sb.scenes.indices) return@updateCurrentStoryboard sb
            val updated = sb.scenes.toMutableList().apply { removeAt(index) }
                .mapIndexed { idx, scene -> scene.copy(sceneNumber = idx + 1) }
            sb.copy(scenes = updated)
        }
    }

    fun moveScene(index: Int, delta: Int) {
        updateCurrentStoryboard { sb ->
            val target = index + delta
            if (index !in sb.scenes.indices || target !in sb.scenes.indices) return@updateCurrentStoryboard sb
            val updated = sb.scenes.toMutableList()
            val item = updated.removeAt(index)
            updated.add(target, item)
            sb.copy(scenes = updated.mapIndexed { idx, s -> s.copy(sceneNumber = idx + 1) })
        }
    }

    private fun updateCurrentStoryboard(transform: (ReelStoryboard) -> ReelStoryboard) {
        _session.update { session ->
            val newReelState = when (val st = session.studio.reelState) {
                is ReelGenState.ScriptReady -> ReelGenState.ScriptReady(transform(st.storyboard))
                is ReelGenState.Exported -> ReelGenState.ScriptReady(transform(st.storyboard))
                else -> st
            }
            session.copy(studio = session.studio.copy(reelState = newReelState))
        }
    }

    fun generateReelScript() {
        val topic = _session.value.studio.reelTopic.trim()
        if (topic.isEmpty()) return
        val language = uiState.value.settings.language
        val providerSettings = uiState.value.providerSettings

        _session.update { it.copy(studio = it.studio.copy(reelState = ReelGenState.LoadingScript)) }
        viewModelScope.launch {
            try {
                val storyboard = aiRepository.generateReelStoryboard(topic, language, providerSettings)
                _session.update {
                    it.copy(studio = it.studio.copy(reelState = ReelGenState.ScriptReady(storyboard)))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Reel script generation failed", e)
                val msg = QuotaErrorMapper.formatFriendlyMessage(
                    e, providerSettings.chatProvider.titleEn, language
                )
                _session.update {
                    it.copy(
                        studio = it.studio.copy(
                            reelState = ReelGenState.Error(msg, QuotaErrorMapper.isQuotaOrBillingError(e))
                        )
                    )
                }
            }
        }
    }

    fun exportCurrentReel() {
        val storyboard: ReelStoryboard = when (val st = _session.value.studio.reelState) {
            is ReelGenState.ScriptReady -> st.storyboard
            is ReelGenState.Exported -> st.storyboard
            else -> return
        }
        val photos = _session.value.studio.reelPhotos
        val editConfig = _session.value.studio.videoEditConfig
        _session.update {
            it.copy(studio = it.studio.copy(reelState = ReelGenState.Exporting(storyboard, 0.02f)))
        }
        viewModelScope.launch {
            try {
                val uri = mediaExportManager.exportReelToMp4(storyboard, photos, editConfig) { p ->
                    _session.update {
                        it.copy(studio = it.studio.copy(reelState = ReelGenState.Exporting(storyboard, p)))
                    }
                }
                _session.update {
                    it.copy(
                        studio = it.studio.copy(reelState = ReelGenState.Exported(storyboard, uri)),
                        statusToast = if (uiState.value.settings.language == JarvisLanguage.HINDI) {
                            "MP4 वीडियो Movies/JARVIS में सेव हो गया"
                        } else {
                            "MP4 Video saved to Movies/JARVIS"
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "MP4 export failed", e)
                _session.update {
                    it.copy(
                        studio = it.studio.copy(
                            reelState = ReelGenState.Error(e.localizedMessage ?: "MP4 rendering failed on this device.")
                        )
                    )
                }
            }
        }
    }

    fun playExportedReel() {
        val exported = _session.value.studio.reelState as? ReelGenState.Exported ?: return
        mediaExportManager.playVideo(exported.videoUri)
    }

    fun shareExportedReel() {
        val exported = _session.value.studio.reelState as? ReelGenState.Exported ?: return
        val caption = buildString {
            append(exported.storyboard.title)
            if (exported.storyboard.hashtags.isNotEmpty()) {
                append("\n")
                append(exported.storyboard.hashtags.joinToString(" "))
            }
        }
        mediaExportManager.shareVideo(exported.videoUri, caption)
    }

    fun speakReelScript() {
        val storyboard: ReelStoryboard = when (val st = _session.value.studio.reelState) {
            is ReelGenState.ScriptReady -> st.storyboard
            is ReelGenState.Exported -> st.storyboard
            else -> return
        }
        val script = buildString {
            append(storyboard.hook).append(". ")
            storyboard.scenes.forEach { append(it.voiceover.ifBlank { it.caption }).append(". ") }
        }
        speakPlainText(script)
    }

    // ---- Web Research ----
    fun onResearchQueryChange(text: String) {
        _session.update { it.copy(researchQuery = text) }
    }

    fun runWebResearch(overrideQuery: String? = null) {
        val query = (overrideQuery ?: _session.value.researchQuery).trim()
        if (query.isEmpty()) return
        val language = uiState.value.settings.language
        val providerSettings = uiState.value.providerSettings

        _session.update {
            it.copy(
                researchQuery = query,
                researchState = ResearchUiState.Loading
            )
        }
        viewModelScope.launch {
            try {
                val result = aiRepository.researchWeb(query, language, providerSettings)
                researchRepository.saveResearch(
                    query = query,
                    summary = result.summary,
                    sources = result.sources.map { it.title to it.uri }
                )
                _session.update {
                    it.copy(researchState = ResearchUiState.Success(query, result))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Web research failed", e)
                val msg = QuotaErrorMapper.formatFriendlyMessage(
                    e, providerSettings.chatProvider.titleEn, language
                )
                _session.update {
                    it.copy(researchState = ResearchUiState.Error(msg))
                }
            }
        }
    }

    fun openResearchHistoryItem(entry: ResearchHistoryEntity) {
        val decoded = decodeResearchSources(entry.sourcesEncoded).map { (title, uri) ->
            WebSource(title = title, uri = uri, domain = Uri.parse(uri).host.orEmpty())
        }
        _session.update {
            it.copy(
                researchQuery = entry.query,
                researchState = ResearchUiState.Success(
                    query = entry.query,
                    result = ResearchResult(entry.summary, decoded, emptyList())
                )
            )
        }
    }

    fun sendResearchToChat() {
        val st = _session.value.researchState as? ResearchUiState.Success ?: return
        val lang = uiState.value.settings.language
        viewModelScope.launch {
            chatRepository.saveMessage("user", st.query, lang)
            chatRepository.saveMessage("assistant", st.result.summary, lang, "WEB RESEARCH")
            _session.update { it.copy(activeTab = JarvisTab.CHAT) }
        }
    }

    fun openGoogleSearch(query: String) {
        quickActionLauncher.openGoogleSearch(query)
    }

    // ---- Tasks, Routines & Memory ----
    fun addManualTask(title: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        val parsedTime = quickActionLauncher.parseAlarmTime(trimmed)
        viewModelScope.launch {
            taskRepository.addTask(
                title = trimmed,
                scheduleText = parsedTime?.let { (h, m) -> String.format("%02d:%02d", h, m) }.orEmpty(),
                hour = parsedTime?.first,
                minute = parsedTime?.second,
                category = "TASK"
            )
        }
    }

    fun addAiParsedTask(input: String) {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return
        val lang = uiState.value.settings.language
        val providerSettings = uiState.value.providerSettings
        _session.update { it.copy(isParsingTask = true) }
        viewModelScope.launch {
            try {
                val parsed = aiRepository.parseTaskFromText(trimmed, lang, providerSettings)
                taskRepository.addTask(
                    title = parsed.title,
                    scheduleText = parsed.scheduleText,
                    hour = parsed.hour,
                    minute = parsed.minute,
                    category = parsed.category
                )
                if (parsed.category == "ALARM" && parsed.hour != null) {
                    quickActionLauncher.setAlarm(parsed.hour, parsed.minute ?: 0, parsed.title)
                }
            } catch (e: Exception) {
                Log.w(TAG, "AI parse fallback to plain task", e)
                taskRepository.addTask(trimmed)
            } finally {
                _session.update { it.copy(isParsingTask = false) }
            }
        }
    }

    fun toggleTaskDone(task: AssistantTaskEntity) {
        viewModelScope.launch { taskRepository.toggleCompleted(task.id, !task.isCompleted) }
    }

    fun deleteTask(id: Long) {
        viewModelScope.launch { taskRepository.deleteTask(id) }
    }

    fun clearCompletedTasks() {
        viewModelScope.launch { taskRepository.clearCompleted() }
    }

    fun triggerAlarmForTask(task: AssistantTaskEntity) {
        quickActionLauncher.setAlarm(task.hour ?: 7, task.minute ?: 0, task.title)
    }

    fun triggerCalendarForTask(task: AssistantTaskEntity) {
        quickActionLauncher.openCalendarInsert(task.title)
    }

    fun runMorningBriefing() {
        val lang = uiState.value.settings.language
        val prompt = if (lang == JarvisLanguage.HINDI) {
            "मेरी आज की मॉर्निंग ब्रीफ़िंग दो — तारीख के हिसाब से सकारात्मक शुरुआत, 3 स्मार्ट प्राथमिकताएँ और एक ऊर्जावान विचार।"
        } else {
            "Give me a crisp morning briefing with 3 smart priorities for today and one motivating line."
        }
        _session.update { it.copy(activeTab = JarvisTab.CHAT) }
        requestGeminiReply(prompt, saveUserTurn = true)
    }

    fun startFocusTimer() {
        quickActionLauncher.setTimer(25 * 60, "JARVIS Focus 25m")
    }

    fun setMorningAlarm() {
        quickActionLauncher.setAlarm(7, 0, "JARVIS Morning Alarm")
    }

    fun addMemory(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch { memoryRepository.addNote(trimmed, "FACT") }
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch { memoryRepository.deleteNote(id) }
    }

    fun exportCurrentReelSrt() {
        val board = when (val rst = _session.value.studio.reelState) {
            is ReelGenState.ScriptReady -> rst.storyboard
            is ReelGenState.Exporting -> rst.storyboard
            is ReelGenState.Exported -> rst.storyboard
            else -> return
        }
        viewModelScope.launch {
            try {
                com.example.superagent.DocumentExportHelper.exportSrtSubtitles(
                    context = getApplication(),
                    title = board.title,
                    scenes = board.scenes
                )
                val msg = if (uiState.value.settings.language == JarvisLanguage.HINDI) {
                    "सबटाइटल (.SRT) Downloads/JARVIS में सेव हुए"
                } else {
                    "Subtitles (.SRT) saved to Downloads/JARVIS"
                }
                _session.update { it.copy(statusToast = msg) }
            } catch (e: Exception) {
                _session.update { it.copy(statusToast = "SRT export failed: ${e.message}") }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        speechManager.destroy()
        ttsManager.shutdown()
    }
}

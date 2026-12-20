package com.example.ui

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import com.example.ai.PhotoAspectOption
import com.example.ai.ReelStoryboard
import com.example.ai.ResearchResult
import com.example.data.AssistantTaskEntity
import com.example.data.ChatMessageEntity
import com.example.data.JarvisSettings
import com.example.data.MemoryNoteEntity
import com.example.data.ProviderSettings
import com.example.data.ResearchHistoryEntity
import com.example.data.StoredApiKeys
import com.example.media.VideoEditConfig

enum class JarvisTab {
    CHAT,
    STUDIO,
    HUB_360,
    RESEARCH,
    TASKS
}

enum class JarvisCoreState {
    STANDBY,
    LISTENING,
    THINKING,
    SPEAKING,
    ERROR
}

sealed interface PhotoGenState {
    data object Idle : PhotoGenState
    data object Loading : PhotoGenState
    data class Success(val bitmap: Bitmap, val savedUri: Uri? = null) : PhotoGenState
    data class Error(val message: String, val isQuotaError: Boolean = false) : PhotoGenState
}

sealed interface ReelGenState {
    data object Idle : ReelGenState
    data object LoadingScript : ReelGenState
    data class ScriptReady(val storyboard: ReelStoryboard) : ReelGenState
    data class Exporting(val storyboard: ReelStoryboard, val progress: Float) : ReelGenState
    data class Exported(val storyboard: ReelStoryboard, val videoUri: Uri) : ReelGenState
    data class Error(val message: String, val isQuotaError: Boolean = false) : ReelGenState
}

sealed interface ResearchUiState {
    data object Idle : ResearchUiState
    data object Loading : ResearchUiState
    data class Success(val query: String, val result: ResearchResult) : ResearchUiState
    data class Error(val message: String) : ResearchUiState
}

data class StudioState(
    val selectedSubTab: Int = 0, // 0 = AI Photo, 1 = Local Video Editor
    val photoPrompt: String = "",
    val photoAspect: PhotoAspectOption = PhotoAspectOption.SQUARE,
    val referenceBitmap: Bitmap? = null,
    val photoState: PhotoGenState = PhotoGenState.Idle,
    val reelTopic: String = "",
    val reelPhotos: List<Bitmap> = emptyList(),
    val videoEditConfig: VideoEditConfig = VideoEditConfig(),
    val reelState: ReelGenState = ReelGenState.Idle
)

data class JarvisUiState(
    val activeTab: JarvisTab = JarvisTab.CHAT,
    val messages: List<ChatMessageEntity> = emptyList(),
    val memories: List<MemoryNoteEntity> = emptyList(),
    val tasks: List<AssistantTaskEntity> = emptyList(),
    val researchHistory: List<ResearchHistoryEntity> = emptyList(),
    val settings: JarvisSettings = JarvisSettings(),
    val storedKeys: StoredApiKeys = StoredApiKeys(),
    val inputText: String = "",
    val streamingReply: String? = null,
    val isGenerating: Boolean = false,
    val isListening: Boolean = false,
    val partialSpeechText: String = "",
    val micRmsLevel: Float = 0f,
    val isSpeaking: Boolean = false,
    val speakingMessageId: Long? = null,
    val hindiVoiceAvailable: Boolean = true,
    val speechServiceAvailable: Boolean = true,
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
    val pendingSuperAgentRoute: Pair<String, String>? = null
) {
    val providerSettings: ProviderSettings
        get() = ProviderSettings(
            chatProvider = settings.chatProvider,
            imageProvider = settings.imageProvider,
            videoProvider = settings.videoProvider,
            museModel = settings.museModel,
            geminiModel = settings.geminiModel,
            groqModel = settings.groqModel,
            openRouterModel = settings.openRouterModel,
            hfImageModel = settings.hfImageModel,
            wabiPhoneNumberId = settings.wabiPhoneNumberId,
            wabiDefaultRecipient = settings.wabiDefaultRecipient,
            museApiKey = storedKeys.museApiKey,
            wabiApiKey = storedKeys.wabiApiKey,
            geminiApiKey = storedKeys.geminiApiKey,
            groqApiKey = storedKeys.groqApiKey,
            openRouterApiKey = storedKeys.openRouterApiKey,
            huggingFaceToken = storedKeys.huggingFaceToken
        )

    val coreState: JarvisCoreState
        get() = when {
            isListening -> JarvisCoreState.LISTENING
            isGenerating -> JarvisCoreState.THINKING
            isSpeaking -> JarvisCoreState.SPEAKING
            errorMessage != null -> JarvisCoreState.ERROR
            else -> JarvisCoreState.STANDBY
        }
}

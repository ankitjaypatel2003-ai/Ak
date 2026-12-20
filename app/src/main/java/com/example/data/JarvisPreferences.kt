package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.jarvisDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "jarvis_preferences"
)

data class JarvisSettings(
    val language: JarvisLanguage = JarvisLanguage.HINDI,
    val autoSpeak: Boolean = true,
    val continuousVoice: Boolean = false,
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 0.95f,
    val customHonorific: String = "",
    val chatProvider: ChatProvider = ChatProvider.FIREBASE_FREE,
    val imageProvider: ImageProvider = ImageProvider.POLLINATIONS_FREE,
    val videoProvider: VideoProvider = VideoProvider.LOCAL_ON_DEVICE_FREE,
    val museModel: String = ChatProvider.MUSE_AI_AGENT.defaultModel,
    val geminiModel: String = ChatProvider.GEMINI_REST_KEY.defaultModel,
    val groqModel: String = ChatProvider.GROQ_FREE.defaultModel,
    val openRouterModel: String = ChatProvider.OPENROUTER_FREE.defaultModel,
    val hfImageModel: String = ImageProvider.HUGGING_FACE_FREE.defaultModel,
    val wabiPhoneNumberId: String = "",
    val wabiDefaultRecipient: String = "",
    val firebaseOptionalEnabled: Boolean = true
) {
    val effectiveHonorific: String
        get() = customHonorific.trim().ifBlank { language.defaultHonorific }
}

class JarvisPreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val CONTINUOUS_VOICE = booleanPreferencesKey("continuous_voice")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val SPEECH_PITCH = floatPreferencesKey("speech_pitch")
        val HONORIFIC = stringPreferencesKey("honorific")
        val CHAT_PROVIDER = stringPreferencesKey("chat_provider")
        val IMAGE_PROVIDER = stringPreferencesKey("image_provider")
        val VIDEO_PROVIDER = stringPreferencesKey("video_provider")
        val MUSE_MODEL = stringPreferencesKey("muse_model")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val GROQ_MODEL = stringPreferencesKey("groq_model")
        val OPENROUTER_MODEL = stringPreferencesKey("openrouter_model")
        val HF_IMAGE_MODEL = stringPreferencesKey("hf_image_model")
        val WABI_PHONE_ID = stringPreferencesKey("wabi_phone_number_id")
        val WABI_RECIPIENT = stringPreferencesKey("wabi_default_recipient")
        val FIREBASE_OPTIONAL_ENABLED = booleanPreferencesKey("firebase_optional_enabled")
    }

    val settingsFlow: Flow<JarvisSettings> = context.jarvisDataStore.data.map { prefs ->
        JarvisSettings(
            language = JarvisLanguage.fromCode(prefs[Keys.LANGUAGE]),
            autoSpeak = prefs[Keys.AUTO_SPEAK] ?: true,
            continuousVoice = prefs[Keys.CONTINUOUS_VOICE] ?: false,
            speechRate = (prefs[Keys.SPEECH_RATE] ?: 1.0f).coerceIn(0.65f, 1.5f),
            speechPitch = (prefs[Keys.SPEECH_PITCH] ?: 0.95f).coerceIn(0.7f, 1.3f),
            customHonorific = prefs[Keys.HONORIFIC] ?: "",
            chatProvider = ChatProvider.fromId(prefs[Keys.CHAT_PROVIDER]),
            imageProvider = ImageProvider.fromId(prefs[Keys.IMAGE_PROVIDER]),
            videoProvider = VideoProvider.fromId(prefs[Keys.VIDEO_PROVIDER]),
            museModel = prefs[Keys.MUSE_MODEL]?.takeIf(String::isNotBlank)
                ?: ChatProvider.MUSE_AI_AGENT.defaultModel,
            geminiModel = prefs[Keys.GEMINI_MODEL]?.takeIf(String::isNotBlank)
                ?: ChatProvider.GEMINI_REST_KEY.defaultModel,
            groqModel = prefs[Keys.GROQ_MODEL]?.takeIf(String::isNotBlank)
                ?: ChatProvider.GROQ_FREE.defaultModel,
            openRouterModel = prefs[Keys.OPENROUTER_MODEL]?.takeIf(String::isNotBlank)
                ?: ChatProvider.OPENROUTER_FREE.defaultModel,
            hfImageModel = prefs[Keys.HF_IMAGE_MODEL]?.takeIf(String::isNotBlank)
                ?: ImageProvider.HUGGING_FACE_FREE.defaultModel,
            wabiPhoneNumberId = prefs[Keys.WABI_PHONE_ID] ?: "",
            wabiDefaultRecipient = prefs[Keys.WABI_RECIPIENT] ?: "",
            firebaseOptionalEnabled = prefs[Keys.FIREBASE_OPTIONAL_ENABLED] ?: true
        )
    }

    suspend fun setLanguage(language: JarvisLanguage) {
        context.jarvisDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setContinuousVoice(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.CONTINUOUS_VOICE] = enabled }
    }

    suspend fun setSpeechRate(rate: Float) {
        context.jarvisDataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.65f, 1.5f) }
    }

    suspend fun setSpeechPitch(pitch: Float) {
        context.jarvisDataStore.edit { it[Keys.SPEECH_PITCH] = pitch.coerceIn(0.7f, 1.3f) }
    }

    suspend fun setHonorific(honorific: String) {
        context.jarvisDataStore.edit { it[Keys.HONORIFIC] = honorific.take(24) }
    }

    suspend fun setChatProvider(provider: ChatProvider) {
        context.jarvisDataStore.edit { it[Keys.CHAT_PROVIDER] = provider.id }
    }

    suspend fun setImageProvider(provider: ImageProvider) {
        context.jarvisDataStore.edit { it[Keys.IMAGE_PROVIDER] = provider.id }
    }

    suspend fun setVideoProvider(provider: VideoProvider) {
        context.jarvisDataStore.edit { it[Keys.VIDEO_PROVIDER] = provider.id }
    }

    suspend fun setMuseModel(model: String) {
        context.jarvisDataStore.edit {
            it[Keys.MUSE_MODEL] = model.trim().ifBlank { ChatProvider.MUSE_AI_AGENT.defaultModel }
        }
    }

    suspend fun setWabiConfig(phoneNumberId: String, defaultRecipient: String) {
        context.jarvisDataStore.edit {
            it[Keys.WABI_PHONE_ID] = phoneNumberId.trim()
            it[Keys.WABI_RECIPIENT] = defaultRecipient.trim()
        }
    }

    suspend fun setModelNames(
        geminiModel: String,
        groqModel: String,
        openRouterModel: String,
        hfImageModel: String
    ) {
        context.jarvisDataStore.edit {
            it[Keys.GEMINI_MODEL] = geminiModel.trim().ifBlank { ChatProvider.GEMINI_REST_KEY.defaultModel }
            it[Keys.GROQ_MODEL] = groqModel.trim().ifBlank { ChatProvider.GROQ_FREE.defaultModel }
            it[Keys.OPENROUTER_MODEL] = openRouterModel.trim().ifBlank { ChatProvider.OPENROUTER_FREE.defaultModel }
            it[Keys.HF_IMAGE_MODEL] = hfImageModel.trim().ifBlank { ImageProvider.HUGGING_FACE_FREE.defaultModel }
        }
    }

    suspend fun setFirebaseOptionalEnabled(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.FIREBASE_OPTIONAL_ENABLED] = enabled }
    }
}

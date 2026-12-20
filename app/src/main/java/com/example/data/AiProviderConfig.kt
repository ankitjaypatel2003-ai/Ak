package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val KEYSTORE_TAG = "SecureKeyStore"
private const val ANDROID_KEYSTORE = "AndroidKeyStore"
private const val KEY_ALIAS = "jarvis_provider_aes_key"
private const val PREFS_NAME = "jarvis_provider_keys"
private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
private const val GCM_TAG_BITS = 128

enum class ChatProvider(
    val id: String,
    val titleEn: String,
    val titleHi: String,
    val badgeEn: String,
    val badgeHi: String,
    val requiresKey: Boolean,
    val defaultModel: String
) {
    FIREBASE_FREE(
        id = "firebase_free",
        titleEn = "Gemini Free (No Key)",
        titleHi = "Gemini फ़्री (बिना Key)",
        badgeEn = "FREE • NO CARD",
        badgeHi = "फ़्री • बिना कार्ड",
        requiresKey = false,
        defaultModel = "gemini-3.8-flash"
    ),
    MUSE_AI_AGENT(
        id = "muse_ai",
        titleEn = "Muse AI Agent (Meta)",
        titleHi = "Muse AI एजेंट (Meta)",
        badgeEn = "AGENT API KEY",
        badgeHi = "एजेंट API Key",
        requiresKey = true,
        defaultModel = "muse-spark-1.3"
    ),
    GEMINI_REST_KEY(
        id = "gemini_rest",
        titleEn = "Google AI Studio Key",
        titleHi = "Google AI Studio Key",
        badgeEn = "FREE TIER KEY",
        badgeHi = "फ़्री टियर Key",
        requiresKey = true,
        defaultModel = "gemini-2.5-flash"
    ),
    GROQ_FREE(
        id = "groq_free",
        titleEn = "Groq (Llama 3.3)",
        titleHi = "Groq (Llama 3.3)",
        badgeEn = "FREE KEY • FAST",
        badgeHi = "फ़्री Key • तेज़",
        requiresKey = true,
        defaultModel = "llama-3.3-70b-versatile"
    ),
    OPENROUTER_FREE(
        id = "openrouter_free",
        titleEn = "OpenRouter Free Models",
        titleHi = "OpenRouter फ़्री मॉडल",
        badgeEn = "FREE KEY",
        badgeHi = "फ़्री Key",
        requiresKey = true,
        defaultModel = "meta-llama/llama-3.3-70b-instruct:free"
    );

    companion object {
        fun fromId(id: String?): ChatProvider =
            entries.firstOrNull { it.id == id } ?: FIREBASE_FREE
    }
}

enum class ImageProvider(
    val id: String,
    val titleEn: String,
    val titleHi: String,
    val badgeEn: String,
    val badgeHi: String,
    val requiresKey: Boolean,
    val requiresBlaze: Boolean,
    val supportsEditBitmap: Boolean,
    val defaultModel: String
) {
    POLLINATIONS_FREE(
        id = "pollinations_free",
        titleEn = "Pollinations Flux",
        titleHi = "Pollinations Flux",
        badgeEn = "FREE • NO KEY",
        badgeHi = "फ़्री • बिना Key",
        requiresKey = false,
        requiresBlaze = false,
        supportsEditBitmap = false,
        defaultModel = "flux"
    ),
    HUGGING_FACE_FREE(
        id = "hf_free",
        titleEn = "Hugging Face (Open-Source)",
        titleHi = "Hugging Face (ओपन-सोर्स)",
        badgeEn = "FREE TOKEN",
        badgeHi = "फ़्री टोकन",
        requiresKey = true,
        requiresBlaze = false,
        supportsEditBitmap = false,
        defaultModel = "black-forest-labs/FLUX.1-schnell"
    ),
    FIREBASE_BLAZE_OPTIONAL(
        id = "firebase_blaze",
        titleEn = "Gemini Nano Banana 2.1",
        titleHi = "Gemini Nano Banana 2.1",
        badgeEn = "OPTIONAL • BLAZE",
        badgeHi = "वैकल्पिक • BLAZE",
        requiresKey = false,
        requiresBlaze = true,
        supportsEditBitmap = true,
        defaultModel = "gemini-nano-banana-2.1"
    );

    companion object {
        fun fromId(id: String?): ImageProvider =
            entries.firstOrNull { it.id == id } ?: POLLINATIONS_FREE
    }
}

enum class VideoProvider(
    val id: String,
    val titleEn: String,
    val titleHi: String,
    val badgeEn: String,
    val badgeHi: String
) {
    LOCAL_ON_DEVICE_FREE(
        id = "local_mp4_free",
        titleEn = "On-Device MP4 Editor",
        titleHi = "फ़ोन पर MP4 एडिटर",
        badgeEn = "100% FREE • OFFLINE",
        badgeHi = "100% फ़्री • ऑफ़लाइन"
    ),
    HF_OPEN_SOURCE_SPACES(
        id = "hf_spaces_free",
        titleEn = "Open-Source HF Spaces",
        titleHi = "ओपन-सोर्स HF Spaces",
        badgeEn = "FREE QUEUE • WEB",
        badgeHi = "फ़्री क्यू • वेब"
    );

    companion object {
        fun fromId(id: String?): VideoProvider =
            entries.firstOrNull { it.id == id } ?: LOCAL_ON_DEVICE_FREE
    }
}

data class OpenSourceVideoSpace(
    val name: String,
    val modeLabel: String,
    val descriptionEn: String,
    val descriptionHi: String,
    val url: String
)

val OPEN_SOURCE_VIDEO_SPACES: List<OpenSourceVideoSpace> = listOf(
    OpenSourceVideoSpace(
        name = "Wan 2.1 (Alibaba Open-Source)",
        modeLabel = "Text / Image → Video",
        descriptionEn = "Open-weight video generator on Hugging Face Spaces (free shared GPU queue).",
        descriptionHi = "ओपन-सोर्स वीडियो जनरेटर (Hugging Face पर फ़्री शेयर GPU क्यू)।",
        url = "https://huggingface.co/spaces/Wan-AI/Wan2.1"
    ),
    OpenSourceVideoSpace(
        name = "LTX-Video Fast",
        modeLabel = "Image → Video",
        descriptionEn = "Fast open-source diffusion video model for short animated clips.",
        descriptionHi = "शॉर्ट एनीमेटेड क्लिप्स के लिए तेज़ ओपन-सोर्स वीडियो मॉडल।",
        url = "https://huggingface.co/spaces/Lightricks/ltx-video-distilled"
    ),
    OpenSourceVideoSpace(
        name = "CogVideoX-5B",
        modeLabel = "Text → Video",
        descriptionEn = "Community open-source text-to-video demo with zero credit card needed.",
        descriptionHi = "बिना क्रेडिट कार्ड के कम्युनिटी ओपन-सोर्स टेक्स्ट-टू-वीडियो डेमो।",
        url = "https://huggingface.co/spaces/THUDM/CogVideoX-5B-Space"
    )
)

data class ProviderSettings(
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
    // Loaded from encrypted local SharedPreferences (never hardcoded, never logged)
    val museApiKey: String = "",
    val wabiApiKey: String = "",
    val geminiApiKey: String = "",
    val groqApiKey: String = "",
    val openRouterApiKey: String = "",
    val huggingFaceToken: String = ""
) {
    val isMuseConnected: Boolean get() = museApiKey.isNotBlank()
    val isWabiConnected: Boolean get() = wabiApiKey.isNotBlank() && wabiPhoneNumberId.isNotBlank()

    fun hasActiveChatKey(): Boolean = when (chatProvider) {
        ChatProvider.FIREBASE_FREE -> true
        ChatProvider.MUSE_AI_AGENT -> museApiKey.isNotBlank()
        ChatProvider.GEMINI_REST_KEY -> geminiApiKey.isNotBlank()
        ChatProvider.GROQ_FREE -> groqApiKey.isNotBlank()
        ChatProvider.OPENROUTER_FREE -> openRouterApiKey.isNotBlank()
    }

    fun hasActiveImageKey(): Boolean = when (imageProvider) {
        ImageProvider.POLLINATIONS_FREE -> true
        ImageProvider.HUGGING_FACE_FREE -> huggingFaceToken.isNotBlank()
        ImageProvider.FIREBASE_BLAZE_OPTIONAL -> true
    }

    fun activeChatBadge(hi: Boolean): String =
        if (hi) chatProvider.badgeHi else chatProvider.badgeEn

    fun activeImageBadge(hi: Boolean): String =
        if (hi) imageProvider.badgeHi else imageProvider.badgeEn

    val savedKeyCount: Int
        get() = listOf(museApiKey, wabiApiKey, geminiApiKey, groqApiKey, openRouterApiKey, huggingFaceToken)
            .count { it.isNotBlank() }
}

/**
 * Encrypts optional user-supplied API keys using Android Keystore AES-256-GCM
 * before persisting in MODE_PRIVATE SharedPreferences (excluded from Auto Backup).
 * Never logs key material.
 */
class SecureKeyStore(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        const val KEY_MUSE = "enc_muse_key"
        const val KEY_WABI = "enc_wabi_key"
        const val KEY_GEMINI = "enc_gemini_key"
        const val KEY_GROQ = "enc_groq_key"
        const val KEY_OPENROUTER = "enc_openrouter_key"
        const val KEY_HUGGINGFACE = "enc_hf_token"
    }

    fun loadKeys(): StoredApiKeys = StoredApiKeys(
        museApiKey = readSecret(KEY_MUSE),
        wabiApiKey = readSecret(KEY_WABI),
        geminiApiKey = readSecret(KEY_GEMINI),
        groqApiKey = readSecret(KEY_GROQ),
        openRouterApiKey = readSecret(KEY_OPENROUTER),
        huggingFaceToken = readSecret(KEY_HUGGINGFACE)
    )

    fun saveKeys(keys: StoredApiKeys) {
        val editor = prefs.edit()
        writeSecret(editor, KEY_MUSE, keys.museApiKey.trim())
        writeSecret(editor, KEY_WABI, keys.wabiApiKey.trim())
        writeSecret(editor, KEY_GEMINI, keys.geminiApiKey.trim())
        writeSecret(editor, KEY_GROQ, keys.groqApiKey.trim())
        writeSecret(editor, KEY_OPENROUTER, keys.openRouterApiKey.trim())
        writeSecret(editor, KEY_HUGGINGFACE, keys.huggingFaceToken.trim())
        editor.apply()
    }

    fun clearAllKeys() {
        prefs.edit().clear().apply()
    }

    private fun getOrCreateKey(): SecretKey? = try {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) {
            existing.secretKey
        } else {
            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            generator.init(spec)
            generator.generateKey()
        }
    } catch (e: Exception) {
        Log.w(KEYSTORE_TAG, "AndroidKeyStore unavailable on this environment")
        null
    }

    private fun writeSecret(editor: SharedPreferences.Editor, prefKey: String, plaintext: String) {
        if (plaintext.isBlank()) {
            editor.remove(prefKey)
            return
        }
        val secretKey = getOrCreateKey() ?: return
        try {
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(1 + iv.size + cipherBytes.size)
            combined[0] = iv.size.toByte()
            System.arraycopy(iv, 0, combined, 1, iv.size)
            System.arraycopy(cipherBytes, 0, combined, 1 + iv.size, cipherBytes.size)
            val encoded = Base64.encodeToString(combined, Base64.NO_WRAP)
            editor.putString(prefKey, encoded)
        } catch (e: Exception) {
            Log.e(KEYSTORE_TAG, "Failed encrypting provider key entry")
        }
    }

    private fun readSecret(prefKey: String): String {
        val encoded = prefs.getString(prefKey, null) ?: return ""
        val secretKey = getOrCreateKey() ?: return ""
        return try {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            val ivLen = combined[0].toInt() and 0xFF
            if (ivLen <= 0 || ivLen >= combined.size) return ""
            val iv = combined.copyOfRange(1, 1 + ivLen)
            val cipherBytes = combined.copyOfRange(1 + ivLen, combined.size)
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.w(KEYSTORE_TAG, "Could not decrypt stored provider key entry")
            ""
        }
    }
}

data class StoredApiKeys(
    val museApiKey: String = "",
    val wabiApiKey: String = "",
    val geminiApiKey: String = "",
    val groqApiKey: String = "",
    val openRouterApiKey: String = "",
    val huggingFaceToken: String = ""
)

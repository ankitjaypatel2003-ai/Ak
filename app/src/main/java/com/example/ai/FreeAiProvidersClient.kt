package com.example.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.example.data.JarvisLanguage
import com.example.firebase.FirebaseNotConfiguredException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit
import kotlin.math.abs

private const val FREE_AI_TAG = "FreeAiProviders"
private const val MAX_IMAGE_BYTES = 12 * 1024 * 1024 // 12 MB safety cap
private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

const val MUSE_CHAT_ENDPOINT = "https://api.meta.ai/v1/chat/completions"
const val WABI_SEND_MESSAGE_ENDPOINT = "https://getwabi.dev/api/v1/send_message"
const val GROQ_CHAT_ENDPOINT = "https://api.groq.com/openai/v1/chat/completions"
const val OPENROUTER_CHAT_ENDPOINT = "https://openrouter.ai/api/v1/chat/completions"
const val HF_INFERENCE_BASE = "https://router.huggingface.co/hf-inference/models/"
const val GEMINI_REST_BASE = "https://generativelanguage.googleapis.com/v1beta/models/"

class ProviderQuotaException(
    val httpCode: Int?,
    val isBillingRequired: Boolean,
    val providerLabel: String,
    override val message: String
) : IOException(message)

object QuotaErrorMapper {

    fun isQuotaOrBillingError(throwable: Throwable?): Boolean {
        if (throwable == null) return false
        if (throwable is ProviderQuotaException) return true
        val raw = "${throwable::class.simpleName.orEmpty()} ${throwable.message.orEmpty()}".lowercase()
        return raw.contains("429") ||
            raw.contains("402") ||
            raw.contains("quota") ||
            raw.contains("rate limit") ||
            raw.contains("rate_limit") ||
            raw.contains("resource_exhausted") ||
            raw.contains("too many requests") ||
            raw.contains("blaze") ||
            raw.contains("billing") ||
            raw.contains("credit") ||
            raw.contains("insufficient_quota")
    }

    fun formatFriendlyMessage(
        throwable: Throwable,
        providerLabel: String,
        language: JarvisLanguage
    ): String {
        val hi = language == JarvisLanguage.HINDI
        if (throwable is FirebaseNotConfiguredException) {
            return if (hi) {
                "वैकल्पिक Firebase कनेक्ट नहीं है। ऑफ़लाइन टूल्स, Pollinations फोटो और MP4 एडिटर जारी हैं — फ्री चैट के लिए Settings → AI Providers में Gemini REST Key, Groq, OpenRouter या Muse AI जोड़ें।"
            } else {
                "Optional Firebase is not configured. Offline tools, Pollinations photos & MP4 Editor keep working — add a free Gemini REST Key, Groq, OpenRouter, or Muse AI in Settings → AI Providers."
            }
        }
        if (throwable is ProviderQuotaException) {
            return when {
                throwable.isBillingRequired -> if (hi) {
                    "$providerLabel के लिए पेड/Blaze प्लान ज़रूरी है। Settings में Pollinations (फ़्री, बिना Key) या Hugging Face फ़्री टोकन चुनें।"
                } else {
                    "$providerLabel requires a paid/Blaze billing plan. Switch to Pollinations (Free, No Key) or Hugging Face free token in Settings."
                }
                throwable.httpCode == 429 || throwable.httpCode == 402 -> if (hi) {
                    "$providerLabel की फ़्री कोटा / रेट लिमिट अभी समाप्त हो गई है। कुछ देर बाद प्रयास करें या Settings से दूसरा फ़्री प्रोवाइडर चुनें।"
                } else {
                    "$providerLabel free quota or rate limit is exhausted right now. Wait a moment or switch to another free provider in Settings."
                }
                throwable.httpCode == 401 || throwable.httpCode == 403 -> if (hi) {
                    "$providerLabel API Key / टोकन अमान्य है या अनुमति नहीं है। Settings में अपनी फ़्री Key जाँचें।"
                } else {
                    "$providerLabel rejected the API key or token. Please check your free key in Provider Settings."
                }
                throwable.httpCode == 503 -> if (hi) {
                    "$providerLabel का फ़्री मॉडल अभी लोड/व्यस्त है। 20–30 सेकंड बाद फिर से प्रयास करें।"
                } else {
                    "$providerLabel free model is warming up or busy right now. Please retry in 20–30 seconds."
                }
                else -> throwable.message
            }
        }

        val raw = "${throwable::class.simpleName.orEmpty()} ${throwable.message.orEmpty()}"
        val lower = raw.lowercase()
        return when {
            lower.contains("firebaseapp is not initialized") || lower.contains("default firebaseapp") -> if (hi) {
                "Default FirebaseApp इनिशियलाइज़ नहीं है। जाँचें कि app/google-services.json का package_name 'com.aistudio.jarvis.kvnxqr' से मेल खाता है और रीबिल्ड करें — या Settings में दूसरा फ़्री AI प्रोवाइडर चुनें।"
            } else {
                "Default FirebaseApp is not initialized. Verify app/google-services.json matches package 'com.aistudio.jarvis.kvnxqr' and rebuild — or switch to Groq, OpenRouter, Gemini REST Key, or Muse AI in Settings."
            }
            lower.contains("blaze") || lower.contains("billing") || lower.contains("paid") -> if (hi) {
                "$providerLabel के लिए पेड/Blaze बिलिंग आवश्यक है। फ़्री विकल्प के लिए Settings में Pollinations या Groq/OpenRouter चुनें।"
            } else {
                "$providerLabel requires paid/Blaze billing. Switch to Pollinations (no key) or a free-tier provider in Settings."
            }
            lower.contains("quota") || lower.contains("resource_exhausted") || lower.contains("429") || lower.contains("rate limit") -> if (hi) {
                "$providerLabel की फ़्री लिमिट/कोटा पूरा हो गया है। कृपया थोड़ा इंतज़ार करें या Settings से दूसरा फ़्री प्रोवाइडर चुनें।"
            } else {
                "$providerLabel free quota exhausted. Please wait briefly or switch to another free provider in Settings."
            }
            lower.contains("api key") || lower.contains("401") || lower.contains("invalid_api_key") -> if (hi) {
                "$providerLabel के लिए सही फ़्री API Key दर्ज करें (Settings → AI प्रोवाइडर्स)।"
            } else {
                "Please enter a valid free API key for $providerLabel in Settings → AI Providers."
            }
            throwable is SocketTimeoutException || lower.contains("timeout") -> if (hi) {
                "$providerLabel से उत्तर आने में समय सीमा समाप्त हो गई। इंटरनेट कनेक्शन जाँचकर पुनः प्रयास करें।"
            } else {
                "$providerLabel timed out. Please check your internet connection and retry."
            }
            else -> throwable.localizedMessage?.take(180)
                ?: if (hi) "$providerLabel से जुड़ने में समस्या हुई।" else "Could not reach $providerLabel."
        }
    }
}

class FreeAiProvidersClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(65, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    /**
     * Builds a safe HTTPS Pollinations.ai free image generation URL.
     * No API key or credit card required.
     */
    fun buildPollinationsUrl(
        prompt: String,
        aspectOption: PhotoAspectOption,
        seed: Int,
        model: String = "flux"
    ): String {
        val (w, h) = when (aspectOption) {
            PhotoAspectOption.SQUARE -> 768 to 768
            PhotoAspectOption.REEL -> 576 to 1024
            PhotoAspectOption.WIDE -> 1024 to 576
        }
        val cleanPrompt = prompt.trim().take(600)
        val encodedPrompt = URLEncoder.encode(cleanPrompt, StandardCharsets.UTF_8.name())
            .replace("+", "%20")
        val safeSeed = abs(seed % 1_000_000)
        val safeModel = URLEncoder.encode(model.trim().ifBlank { "flux" }, StandardCharsets.UTF_8.name())
        return "https://image.pollinations.ai/prompt/$encodedPrompt?width=$w&height=$h&nologo=true&seed=$safeSeed&model=$safeModel"
    }

    suspend fun generatePollinationsImage(
        prompt: String,
        aspectOption: PhotoAspectOption,
        seed: Int = (System.currentTimeMillis() and 0xFFFFF).toInt()
    ): Bitmap = withContext(Dispatchers.IO) {
        val url = buildPollinationsUrl(prompt, aspectOption, seed)
        val request = Request.Builder()
            .url(url)
            .header("Accept", "image/*")
            .header("User-Agent", "JARVIS-Android/1.0")
            .get()
            .build()

        executeImageRequest(request, "Pollinations Free")
    }

    suspend fun generateHuggingFaceImage(
        prompt: String,
        hfToken: String,
        modelId: String
    ): Bitmap = withContext(Dispatchers.IO) {
        val cleanToken = hfToken.trim()
        if (cleanToken.isEmpty()) {
            throw ProviderQuotaException(
                httpCode = 401,
                isBillingRequired = false,
                providerLabel = "Hugging Face",
                message = "Hugging Face free token is missing. Add it in Settings → AI Providers."
            )
        }
        val cleanModel = sanitizeModelPath(modelId, "black-forest-labs/FLUX.1-schnell")
        val endpoint = "$HF_INFERENCE_BASE$cleanModel"
        val bodyJson = JSONObject().apply {
            put("inputs", prompt.trim().take(600))
        }.toString()

        val request = Request.Builder()
            .url(endpoint)
            .header("Authorization", "Bearer $cleanToken")
            .header("Accept", "image/png,image/jpeg,application/json")
            .post(bodyJson.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        executeImageRequest(request, "Hugging Face Free")
    }

    suspend fun generateGeminiRest(
        prompt: String,
        systemInstruction: String,
        apiKey: String,
        modelId: String,
        historyPairs: List<Pair<String, String>>,
        forceJson: Boolean = false
    ): String = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            throw ProviderQuotaException(
                httpCode = 401,
                isBillingRequired = false,
                providerLabel = "Google AI Studio",
                message = "Google AI Studio free API key is missing. Add it in Settings → AI Providers."
            )
        }
        val cleanModel = sanitizeModelSegment(modelId, "gemini-2.5-flash")
        val endpoint = "$GEMINI_REST_BASE$cleanModel:generateContent"

        val contents = JSONArray()
        for ((role, text) in historyPairs.takeLast(10)) {
            if (text.isBlank()) continue
            val mappedRole = if (role == "user") "user" else "model"
            contents.put(
                JSONObject().apply {
                    put("role", mappedRole)
                    put("parts", JSONArray().put(JSONObject().put("text", text)))
                }
            )
        }
        contents.put(
            JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().put(JSONObject().put("text", prompt)))
            }
        )

        val payload = JSONObject().apply {
            if (systemInstruction.isNotBlank()) {
                put(
                    "system_instruction",
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", systemInstruction))
                    )
                )
            }
            put("contents", contents)
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", if (forceJson) 0.35 else 0.7)
                    put("maxOutputTokens", 900)
                    if (forceJson) {
                        put("responseMimeType", "application/json")
                    }
                }
            )
        }

        val request = Request.Builder()
            .url(endpoint)
            // Header auth prevents API keys from ever appearing in URLs or server access logs
            .header("x-goog-api-key", cleanKey)
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        val responseText = executeJsonRequest(request, "Google AI Studio")
        val root = JSONObject(responseText)
        val candidates = root.optJSONArray("candidates")
        val first = candidates?.optJSONObject(0)
        val parts = first?.optJSONObject("content")?.optJSONArray("parts")
        val text = parts?.optJSONObject(0)?.optString("text").orEmpty().trim()
        if (text.isBlank()) {
            throw IOException("Google AI Studio returned an empty reply.")
        }
        text
    }

    suspend fun generateOpenAiCompatibleChat(
        endpointUrl: String,
        providerLabel: String,
        apiKey: String,
        modelId: String,
        systemInstruction: String,
        prompt: String,
        historyPairs: List<Pair<String, String>>,
        forceJson: Boolean = false
    ): String = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            throw ProviderQuotaException(
                httpCode = 401,
                isBillingRequired = false,
                providerLabel = providerLabel,
                message = "$providerLabel free API key is missing. Add it in Settings → AI Providers."
            )
        }
        require(endpointUrl.startsWith("https://")) { "Endpoint must use HTTPS." }

        val messages = JSONArray()
        if (systemInstruction.isNotBlank()) {
            messages.put(JSONObject().put("role", "system").put("content", systemInstruction))
        }
        for ((role, text) in historyPairs.takeLast(10)) {
            if (text.isBlank()) continue
            val mapped = if (role == "user") "user" else "assistant"
            messages.put(JSONObject().put("role", mapped).put("content", text))
        }
        messages.put(JSONObject().put("role", "user").put("content", prompt))

        val payload = JSONObject().apply {
            put("model", modelId.trim())
            put("messages", messages)
            // Reasoning models like Meta's Muse Spark may reject unsupported sampling args
            if (endpointUrl != MUSE_CHAT_ENDPOINT) {
                put("temperature", if (forceJson) 0.3 else 0.7)
            }
            put("max_tokens", 850)
        }

        val requestBuilder = Request.Builder()
            .url(endpointUrl)
            .header("Authorization", "Bearer $cleanKey")
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))

        if (endpointUrl == OPENROUTER_CHAT_ENDPOINT) {
            requestBuilder.header("X-Title", "JARVIS Android")
        }

        val responseText = executeJsonRequest(requestBuilder.build(), providerLabel)
        val root = JSONObject(responseText)
        val choices = root.optJSONArray("choices")
        val content = choices?.optJSONObject(0)
            ?.optJSONObject("message")
            ?.optString("content")
            .orEmpty()
            .trim()
        if (content.isBlank()) {
            throw IOException("$providerLabel returned an empty reply.")
        }
        content
    }

    /**
     * Dispatches a real free-form text message through the Wabi AI Agent REST API
     * (https://getwabi.dev/api/v1/send_message) using Bearer authentication.
     */
    suspend fun sendWabiMessage(
        apiKey: String,
        phoneNumberId: String,
        recipientPhone: String,
        messageBody: String
    ): String = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val cleanPhoneId = phoneNumberId.trim()
        val cleanRecipient = recipientPhone.trim().replace(Regex("[^0-9+]"), "")
        val cleanBody = messageBody.trim()

        if (cleanKey.isEmpty()) {
            throw ProviderQuotaException(
                httpCode = 401,
                isBillingRequired = false,
                providerLabel = "Wabi AI",
                message = "Wabi API key (wabi_...) is missing. Add it in Agents Hub."
            )
        }
        if (cleanPhoneId.isEmpty() || cleanRecipient.isEmpty() || cleanBody.isEmpty()) {
            throw IOException("Phone Number ID, recipient number, and message text are required for Wabi.")
        }

        val payload = JSONObject().apply {
            put("phone_number_id", cleanPhoneId)
            put("to", cleanRecipient)
            put("type", "text")
            put("text", JSONObject().put("body", cleanBody))
        }

        val request = Request.Builder()
            .url(WABI_SEND_MESSAGE_ENDPOINT)
            .header("Authorization", "Bearer $cleanKey")
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        executeJsonRequest(request, "Wabi AI")
    }

    private fun executeImageRequest(request: Request, providerLabel: String): Bitmap {
        try {
            client.newCall(request).execute().use { response ->
                val contentType = response.header("Content-Type").orEmpty().lowercase()
                if (!response.isSuccessful) {
                    val errBody = response.body?.string()?.take(300).orEmpty()
                    throw mapHttpError(response.code, providerLabel, errBody)
                }
                if (contentType.contains("application/json") || contentType.contains("text/html")) {
                    val msgBody = response.body?.string()?.take(240).orEmpty()
                    throw ProviderQuotaException(
                        httpCode = if (msgBody.contains("limit", true)) 429 else 503,
                        isBillingRequired = false,
                        providerLabel = providerLabel,
                        message = "$providerLabel returned a busy/error message instead of an image. Try again shortly."
                    )
                }
                val bytes = response.body?.bytes()
                    ?: throw IOException("$providerLabel returned an empty image body.")
                if (bytes.isEmpty() || bytes.size > MAX_IMAGE_BYTES) {
                    throw IOException("$providerLabel returned an invalid image size (${bytes.size} bytes).")
                }
                return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    ?: throw IOException("Could not decode image returned by $providerLabel.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: ProviderQuotaException) {
            throw e
        } catch (e: Exception) {
            Log.e(FREE_AI_TAG, "$providerLabel image request failed: ${e::class.simpleName}")
            throw e
        }
    }

    private fun executeJsonRequest(request: Request, providerLabel: String): String {
        try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw mapHttpError(response.code, providerLabel, body.take(300))
                }
                return body
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: ProviderQuotaException) {
            throw e
        } catch (e: Exception) {
            Log.e(FREE_AI_TAG, "$providerLabel chat request failed: ${e::class.simpleName}")
            throw e
        }
    }

    private fun mapHttpError(code: Int, providerLabel: String, bodySnippet: String): ProviderQuotaException {
        val lower = bodySnippet.lowercase()
        val isBilling = code == 402 || lower.contains("billing") || lower.contains("insufficient credit")
        val concise = when (code) {
            429 -> "$providerLabel rate limit or free daily quota reached (HTTP 429)."
            402 -> "$providerLabel free credits exhausted (HTTP 402)."
            401, 403 -> "$providerLabel rejected API key or token (HTTP $code)."
            503 -> "$providerLabel model is loading or temporarily busy (HTTP 503)."
            else -> "$providerLabel returned HTTP $code."
        }
        return ProviderQuotaException(
            httpCode = code,
            isBillingRequired = isBilling,
            providerLabel = providerLabel,
            message = concise
        )
    }

    private fun sanitizeModelSegment(raw: String, fallback: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9._-]"), "")
        return cleaned.ifBlank { fallback }
    }

    private fun sanitizeModelPath(raw: String, fallback: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9._/-]"), "").trim('/')
        return cleaned.ifBlank { fallback }
    }
}

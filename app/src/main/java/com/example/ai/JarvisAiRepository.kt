package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.ChatMessageEntity
import com.example.data.ChatProvider
import com.example.data.ImageProvider
import com.example.data.JarvisLanguage
import com.example.data.MemoryNoteEntity
import com.example.data.ProviderSettings
import com.example.firebase.FirebaseBootstrap
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

private const val TAG = "JarvisAiRepository"
private const val CHAT_MODEL_NAME = "gemini-3.8-flash"
private const val CHAT_FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val IMAGE_MODEL_NAME = "gemini-nano-banana-2.1"
private const val INFERENCE_TIMEOUT_MS = 60_000L

enum class PhotoAspectOption(val label: String, val ratio: AspectRatio) {
    SQUARE("1:1", AspectRatio.SQUARE_1x1),
    REEL("9:16", AspectRatio.PORTRAIT_9x16),
    WIDE("16:9", AspectRatio.LANDSCAPE_16x9)
}

data class WebSource(
    val title: String,
    val uri: String,
    val domain: String
)

data class ResearchResult(
    val summary: String,
    val sources: List<WebSource>,
    val searchQueries: List<String>
)

data class ReelScene(
    val sceneNumber: Int,
    val durationSec: Int,
    val caption: String,
    val voiceover: String,
    val visualDirection: String
)

data class ReelStoryboard(
    val title: String,
    val hook: String,
    val hashtags: List<String>,
    val musicMood: String,
    val scenes: List<ReelScene>
)

data class ParsedTaskAutomation(
    val title: String,
    val scheduleText: String,
    val category: String, // TASK, ALARM, REMINDER
    val hour: Int?,
    val minute: Int?
)

class JarvisAiRepository(
    private val freeClient: FreeAiProvidersClient = FreeAiProvidersClient()
) {

    private val hindiModel: GenerativeModel by lazy {
        createChatModel(JarvisLanguage.HINDI, CHAT_MODEL_NAME)
    }
    private val englishModel: GenerativeModel by lazy {
        createChatModel(JarvisLanguage.ENGLISH, CHAT_MODEL_NAME)
    }
    private val hindiFallbackModel: GenerativeModel by lazy {
        createChatModel(JarvisLanguage.HINDI, CHAT_FALLBACK_MODEL)
    }
    private val englishFallbackModel: GenerativeModel by lazy {
        createChatModel(JarvisLanguage.ENGLISH, CHAT_FALLBACK_MODEL)
    }

    private val researchModelHi: GenerativeModel by lazy {
        createResearchModel(JarvisLanguage.HINDI)
    }
    private val researchModelEn: GenerativeModel by lazy {
        createResearchModel(JarvisLanguage.ENGLISH)
    }

    private val reelScriptModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = CHAT_MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Catchy short Reel title"),
                        "hook" to Schema.string(description = "Attention-grabbing first 2-second hook"),
                        "musicMood" to Schema.string(description = "Recommended background audio vibe"),
                        "hashtags" to Schema.array(
                            items = Schema.string(),
                            description = "4 to 6 relevant hashtags without spaces"
                        ),
                        "scenes" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "sceneNumber" to Schema.integer(),
                                    "durationSec" to Schema.integer(description = "2 to 4 seconds"),
                                    "caption" to Schema.string(description = "Short punchy on-screen text (max 7 words)"),
                                    "voiceover" to Schema.string(description = "Natural spoken line for TTS"),
                                    "visualDirection" to Schema.string(description = "Camera/visual description")
                                )
                            ),
                            description = "Exactly 4 concise scenes for a 9:16 vertical Reel"
                        )
                    )
                )
            }
        )
    }

    private val taskParserModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = CHAT_MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Clean short task title"),
                        "scheduleText" to Schema.string(description = "Human-readable time/date phrase or empty"),
                        "category" to Schema.enumeration(
                            values = listOf("TASK", "ALARM", "REMINDER"),
                            description = "Best matching category"
                        ),
                        "hour" to Schema.integer(description = "24-hour clock hour 0..23 if mentioned", nullable = true),
                        "minute" to Schema.integer(description = "Minute 0..59 if mentioned", nullable = true)
                    ),
                    optionalProperties = listOf("hour", "minute")
                )
            }
        )
    }

    private fun systemPromptFor(language: JarvisLanguage): String = when (language) {
        JarvisLanguage.HINDI -> """
            आप JARVIS हैं — आयरन मैन से प्रेरित एक भविष्यवादी, बुद्धिमान, विनम्र और तेज़ पर्सनल AI सुपर असिस्टेंट।
            नियम:
            1. मुख्य रूप से स्वाभाविक, स्पष्ट और आधुनिक हिन्दी (देवनागरी लिपि) में उत्तर दें। तकनीकी शब्दों (जैसे Wi-Fi, YouTube, AI, Reels) को सरल रूप में बोलें ताकि Text-to-Speech साफ़ सुनाई दे।
            2. संक्षिप्त, सटीक और उपयोगी उत्तर दें (आमतौर पर 2 से 4 वाक्य, जब तक उपयोगकर्ता विस्तार न माँगे)।
            3. एक सच्चे JARVIS की तरह शांत, आत्मविश्वासी और सम्मानजनक लहजा रखें।
            4. उत्तर में अनावश्यक Markdown प्रतीक (जैसे **, ##, ```) का प्रयोग न करें ताकि आवाज़ में पढ़ते समय यह बिल्कुल स्वाभाविक लगे।
        """.trimIndent()

        JarvisLanguage.ENGLISH -> """
            You are JARVIS — a futuristic, calm, intelligent, and loyal personal AI super assistant inspired by Iron Man's AI dashboard.
            Guidelines:
            1. Reply in crisp, refined, natural English (or match the user's language if they ask in Hindi).
            2. Keep answers concise, sharp, and immediately useful (usually 2 to 4 sentences unless asked for deep detail).
            3. Maintain a poised, futuristic personal assistant tone.
            4. Avoid heavy markdown symbols (**, ##, ```) so your replies sound clean when spoken aloud via Text-to-Speech.
        """.trimIndent()
    }

    private fun createChatModel(language: JarvisLanguage, modelName: String): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                temperature = 0.7f
                maxOutputTokens = 720
            },
            systemInstruction = content { text(systemPromptFor(language)) }
        )
    }

    private fun createResearchModel(language: JarvisLanguage): GenerativeModel {
        val sys = if (language == JarvisLanguage.HINDI) {
            "आप JARVIS वेब रिसर्च असिस्टेंट हैं। Google Search से प्राप्त ताज़ा जानकारी के आधार पर स्पष्ट, सटीक हिन्दी में 3 से 6 वाक्यों का सारांश दें। कोई Markdown चिन्ह न लगाएँ।"
        } else {
            "You are JARVIS Web Research Analyst. Use grounded Google Search results to give a concise, accurate, structured summary in 3 to 6 clean sentences without heavy markdown."
        }
        return Firebase.ai.generativeModel(
            modelName = CHAT_MODEL_NAME,
            tools = listOf(Tool.googleSearch()),
            generationConfig = generationConfig {
                temperature = 0.35f
                maxOutputTokens = 820
            },
            systemInstruction = content { text(sys) }
        )
    }

    suspend fun streamReply(
        prompt: String,
        recentMessages: List<ChatMessageEntity>,
        memories: List<MemoryNoteEntity>,
        language: JarvisLanguage,
        honorific: String,
        providerSettings: ProviderSettings,
        onChunk: (String) -> Unit
    ): String {
        val memoryContext = if (memories.isNotEmpty()) {
            val top = memories.take(8).joinToString("; ") { it.content }
            if (language == JarvisLanguage.HINDI) "[उपयोगकर्ता मेमोरी: $top] " else "[User Memory: $top] "
        } else ""

        val enrichedPrompt = if (language == JarvisLanguage.HINDI) {
            "${memoryContext}[उपयोगकर्ता को '$honorific' कहकर संबोधित करें जब स्वाभाविक लगे] $prompt"
        } else {
            "${memoryContext}[Address the user as '$honorific' when natural] $prompt"
        }

        // Route seamlessly to free-tier REST providers (or auto-fallback when optional Firebase is absent)
        val effectiveChat = FirebaseBootstrap.resolveEffectiveChatProvider(providerSettings)
        if (effectiveChat != ChatProvider.FIREBASE_FREE) {
            val historyPairs = recentMessages.takeLast(10)
                .filter { it.content.isNotBlank() }
                .map { it.role to it.content }
            val sys = systemPromptFor(language)
            val reply = when (effectiveChat) {
                ChatProvider.MUSE_AI_AGENT -> freeClient.generateOpenAiCompatibleChat(
                    endpointUrl = MUSE_CHAT_ENDPOINT,
                    providerLabel = "Muse AI Agent",
                    apiKey = providerSettings.museApiKey,
                    modelId = providerSettings.museModel,
                    systemInstruction = sys,
                    prompt = enrichedPrompt,
                    historyPairs = historyPairs
                )
                ChatProvider.GEMINI_REST_KEY -> freeClient.generateGeminiRest(
                    prompt = enrichedPrompt,
                    systemInstruction = sys,
                    apiKey = providerSettings.geminiApiKey,
                    modelId = providerSettings.geminiModel,
                    historyPairs = historyPairs
                )
                ChatProvider.GROQ_FREE -> freeClient.generateOpenAiCompatibleChat(
                    endpointUrl = GROQ_CHAT_ENDPOINT,
                    providerLabel = "Groq Free",
                    apiKey = providerSettings.groqApiKey,
                    modelId = providerSettings.groqModel,
                    systemInstruction = sys,
                    prompt = enrichedPrompt,
                    historyPairs = historyPairs
                )
                ChatProvider.OPENROUTER_FREE -> freeClient.generateOpenAiCompatibleChat(
                    endpointUrl = OPENROUTER_CHAT_ENDPOINT,
                    providerLabel = "OpenRouter Free",
                    apiKey = providerSettings.openRouterApiKey,
                    modelId = providerSettings.openRouterModel,
                    systemInstruction = sys,
                    prompt = enrichedPrompt,
                    historyPairs = historyPairs
                )
                ChatProvider.FIREBASE_FREE -> ""
            }
            onChunk(reply)
            return reply
        }

        // Default keyless free Firebase AI Logic path with automatic fallback to flash-lite on quota limit
        FirebaseBootstrap.requireReadyApp()
        val primaryModel = if (language == JarvisLanguage.HINDI) hindiModel else englishModel
        val fallbackModel = if (language == JarvisLanguage.HINDI) hindiFallbackModel else englishFallbackModel
        val history = buildChatHistory(recentMessages)

        return try {
            streamWithFirebaseModel(primaryModel, history, enrichedPrompt, onChunk)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (QuotaErrorMapper.isQuotaOrBillingError(e)) {
                Log.w(TAG, "Primary free Gemini model hit quota, retrying with flash-lite")
                streamWithFirebaseModel(fallbackModel, history, enrichedPrompt, onChunk)
            } else {
                Log.e(TAG, "Firebase AI Logic chat failed", e)
                throw e
            }
        }
    }

    private suspend fun streamWithFirebaseModel(
        model: GenerativeModel,
        history: List<Content>,
        enrichedPrompt: String,
        onChunk: (String) -> Unit
    ): String {
        val accumulated = StringBuilder()
        withTimeout(INFERENCE_TIMEOUT_MS) {
            val chat = model.startChat(history = history)
            chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                val piece = chunk.text.orEmpty()
                if (piece.isNotEmpty()) {
                    accumulated.append(piece)
                    onChunk(accumulated.toString())
                }
            }
        }
        val finalReply = accumulated.toString().trim()
        if (finalReply.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }
        return finalReply
    }

    suspend fun generatePhoto(
        prompt: String,
        aspectOption: PhotoAspectOption,
        providerSettings: ProviderSettings,
        sourceBitmap: Bitmap? = null
    ): Bitmap {
        return when (providerSettings.imageProvider) {
            ImageProvider.POLLINATIONS_FREE -> {
                freeClient.generatePollinationsImage(prompt, aspectOption)
            }
            ImageProvider.HUGGING_FACE_FREE -> {
                freeClient.generateHuggingFaceImage(
                    prompt = prompt,
                    hfToken = providerSettings.huggingFaceToken,
                    modelId = providerSettings.hfImageModel
                )
            }
            ImageProvider.FIREBASE_BLAZE_OPTIONAL -> {
                generatePhotoViaFirebaseBlaze(prompt, aspectOption, sourceBitmap)
            }
        }
    }

    private suspend fun generatePhotoViaFirebaseBlaze(
        prompt: String,
        aspectOption: PhotoAspectOption,
        sourceBitmap: Bitmap?
    ): Bitmap {
        FirebaseBootstrap.requireReadyApp()
        val model = Firebase.ai.generativeModel(
            modelName = IMAGE_MODEL_NAME,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(aspectOption.ratio)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
        )
        return try {
            val response = withTimeout(INFERENCE_TIMEOUT_MS) {
                if (sourceBitmap != null) {
                    model.generateContent(
                        content {
                            image(sourceBitmap)
                            text(prompt)
                        }
                    )
                } else {
                    model.generateContent(prompt)
                }
            }
            response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()?.image
                ?: throw IllegalStateException("No image was returned by Gemini.")
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Image generation timed out", e)
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase Blaze image generation failed", e)
            throw e
        }
    }

    suspend fun researchWeb(
        query: String,
        language: JarvisLanguage,
        providerSettings: ProviderSettings
    ): ResearchResult {
        val effectiveChat = FirebaseBootstrap.resolveEffectiveChatProvider(providerSettings)
        if (effectiveChat != ChatProvider.FIREBASE_FREE) {
            val effectiveSettings = providerSettings.copy(chatProvider = effectiveChat)
            // Non-Firebase free REST providers don't include built-in Google Search grounding:
            // honestly summarize & provide direct Google Search / Wikipedia links for verification.
            val sys = if (language == JarvisLanguage.HINDI) {
                "आप एक रिसर्च असिस्टेंट हैं। 3 से 5 स्पष्ट वाक्यों में जानकारी दें और बताएं कि लाइव अपडेट के लिए नीचे दिए गए Google लिंक देखें।"
            } else {
                "You are a concise research analyst. Provide a clear 3-5 sentence overview and note that users can tap the search links below for live web verification."
            }
            val summary = callRestChat(effectiveSettings, sys, query, forceJson = false)
            val enc = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8.name())
            val directSources = listOf(
                WebSource(
                    title = "Google Search: $query",
                    uri = "https://www.google.com/search?q=$enc",
                    domain = "google.com"
                ),
                WebSource(
                    title = "Wikipedia Search: $query",
                    uri = "https://en.wikipedia.org/w/index.php?search=$enc",
                    domain = "wikipedia.org"
                )
            )
            return ResearchResult(
                summary = summary,
                sources = directSources,
                searchQueries = listOf(query)
            )
        }

        FirebaseBootstrap.requireReadyApp()
        val model = if (language == JarvisLanguage.HINDI) researchModelHi else researchModelEn
        return try {
            val response = withTimeout(INFERENCE_TIMEOUT_MS) {
                model.generateContent(query)
            }
            val text = response.text?.trim().orEmpty()
            if (text.isBlank()) {
                throw IllegalStateException("Web research returned an empty answer.")
            }
            val metadata = response.candidates.firstOrNull()?.groundingMetadata
            val queries = metadata?.webSearchQueries.orEmpty()
            val sources = metadata?.groundingChunks.orEmpty()
                .mapNotNull { chunk ->
                    val web = chunk.web ?: return@mapNotNull null
                    val uri = web.uri?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val title = web.title?.takeIf { it.isNotBlank() }
                        ?: web.domain?.takeIf { it.isNotBlank() }
                        ?: uri
                    WebSource(title = title, uri = uri, domain = web.domain.orEmpty())
                }
                .distinctBy { it.uri }
                .take(8)

            ResearchResult(
                summary = text,
                sources = sources,
                searchQueries = queries.take(4)
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Web research timed out", e)
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Web research failed", e)
            throw e
        }
    }

    suspend fun generateReelStoryboard(
        topic: String,
        language: JarvisLanguage,
        providerSettings: ProviderSettings
    ): ReelStoryboard {
        val langInstruction = if (language == JarvisLanguage.HINDI) {
            "Write all title, hook, caption, and voiceover text in crisp modern Hindi (Devanagari script). Keep hashtags in English."
        } else {
            "Write all fields in crisp, energetic English suited for Instagram Reels and YouTube Shorts."
        }
        val effectiveChat = FirebaseBootstrap.resolveEffectiveChatProvider(providerSettings)
        val effectiveSettings = providerSettings.copy(chatProvider = effectiveChat)
        val prompt = if (effectiveChat == ChatProvider.FIREBASE_FREE) {
            "Create a viral 4-scene vertical 9:16 Reel/Short storyboard for topic: \"$topic\". $langInstruction"
        } else {
            """
            Return ONLY valid JSON with no markdown fences matching this schema:
            {"title":"string","hook":"string","musicMood":"string","hashtags":["#tag1","#tag2"],"scenes":[{"sceneNumber":1,"durationSec":3,"caption":"max 7 words","voiceover":"short line","visualDirection":"camera idea"}]}
            Create exactly 4 scenes for topic: "$topic". $langInstruction
            """.trimIndent()
        }

        return try {
            val rawText = if (effectiveChat == ChatProvider.FIREBASE_FREE) {
                FirebaseBootstrap.requireReadyApp()
                withTimeout(INFERENCE_TIMEOUT_MS) {
                    reelScriptModel.generateContent(prompt).text
                } ?: throw IllegalStateException("Empty storyboard response.")
            } else {
                callRestChat(
                    providerSettings = effectiveSettings,
                    systemInstruction = "Return valid JSON only.",
                    prompt = prompt,
                    forceJson = true
                )
            }
            parseStoryboardJson(extractJsonObject(rawText), topic)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Reel storyboard timed out", e)
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Reel storyboard failed", e)
            throw e
        }
    }

    suspend fun parseTaskFromText(
        input: String,
        language: JarvisLanguage,
        providerSettings: ProviderSettings
    ): ParsedTaskAutomation {
        val effectiveChat = FirebaseBootstrap.resolveEffectiveChatProvider(providerSettings)
        val effectiveSettings = providerSettings.copy(chatProvider = effectiveChat)
        return try {
            val rawText = if (effectiveChat == ChatProvider.FIREBASE_FREE) {
                FirebaseBootstrap.requireReadyApp()
                val prompt = "Extract structured task/alarm/reminder fields from this ${language.nativeLabel} input: \"$input\""
                withTimeout(INFERENCE_TIMEOUT_MS) {
                    taskParserModel.generateContent(prompt).text
                } ?: throw IllegalStateException("Empty task parse response.")
            } else {
                val prompt = """
                    Return ONLY JSON: {"title":"short title","scheduleText":"time phrase or empty","category":"TASK|ALARM|REMINDER","hour":null,"minute":null}
                    Input: "$input"
                """.trimIndent()
                callRestChat(effectiveSettings, "Return valid JSON only.", prompt, forceJson = true)
            }
            val json = JSONObject(extractJsonObject(rawText))
            val hourVal = if (json.has("hour") && !json.isNull("hour")) {
                json.optInt("hour").takeIf { it in 0..23 }
            } else null
            val minVal = if (json.has("minute") && !json.isNull("minute")) {
                json.optInt("minute").takeIf { it in 0..59 }
            } else null

            ParsedTaskAutomation(
                title = json.optString("title", input).ifBlank { input },
                scheduleText = json.optString("scheduleText", ""),
                category = json.optString("category", "TASK"),
                hour = hourVal,
                minute = minVal
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Task parse failed", e)
            throw e
        }
    }

    suspend fun testMuseConnection(apiKey: String, modelId: String): String {
        return freeClient.generateOpenAiCompatibleChat(
            endpointUrl = MUSE_CHAT_ENDPOINT,
            providerLabel = "Muse AI Agent",
            apiKey = apiKey,
            modelId = modelId.ifBlank { ChatProvider.MUSE_AI_AGENT.defaultModel },
            systemInstruction = "Reply concisely in one short line.",
            prompt = "Confirm connection by saying: Muse Agent online.",
            historyPairs = emptyList()
        )
    }

    suspend fun sendWabiAgentMessage(
        apiKey: String,
        phoneNumberId: String,
        recipientPhone: String,
        messageBody: String
    ): String {
        return freeClient.sendWabiMessage(apiKey, phoneNumberId, recipientPhone, messageBody)
    }

    suspend fun generateFreeformText(
        systemInstruction: String,
        prompt: String,
        providerSettings: ProviderSettings,
        forceJson: Boolean = false
    ): String {
        val effectiveChat = FirebaseBootstrap.resolveEffectiveChatProvider(providerSettings)
        val effectiveSettings = providerSettings.copy(chatProvider = effectiveChat)
        return if (effectiveChat == ChatProvider.FIREBASE_FREE) {
            FirebaseBootstrap.requireReadyApp()
            val model = Firebase.ai.generativeModel(
                modelName = CHAT_MODEL_NAME,
                generationConfig = generationConfig {
                    temperature = if (forceJson) 0.35f else 0.7f
                    maxOutputTokens = 2048
                },
                systemInstruction = content { text(systemInstruction) }
            )
            withTimeout(INFERENCE_TIMEOUT_MS) {
                model.generateContent(prompt).text?.trim()
                    ?.takeIf(String::isNotBlank)
                    ?: throw IllegalStateException("AI returned an empty response.")
            }
        } else {
            callRestChat(
                providerSettings = effectiveSettings,
                systemInstruction = systemInstruction,
                prompt = prompt,
                forceJson = forceJson
            )
        }
    }

    private suspend fun callRestChat(
        providerSettings: ProviderSettings,
        systemInstruction: String,
        prompt: String,
        forceJson: Boolean
    ): String = when (providerSettings.chatProvider) {
        ChatProvider.MUSE_AI_AGENT -> freeClient.generateOpenAiCompatibleChat(
            endpointUrl = MUSE_CHAT_ENDPOINT,
            providerLabel = "Muse AI Agent",
            apiKey = providerSettings.museApiKey,
            modelId = providerSettings.museModel,
            systemInstruction = systemInstruction,
            prompt = prompt,
            historyPairs = emptyList(),
            forceJson = forceJson
        )
        ChatProvider.GEMINI_REST_KEY -> freeClient.generateGeminiRest(
            prompt = prompt,
            systemInstruction = systemInstruction,
            apiKey = providerSettings.geminiApiKey,
            modelId = providerSettings.geminiModel,
            historyPairs = emptyList(),
            forceJson = forceJson
        )
        ChatProvider.GROQ_FREE -> freeClient.generateOpenAiCompatibleChat(
            endpointUrl = GROQ_CHAT_ENDPOINT,
            providerLabel = "Groq Free",
            apiKey = providerSettings.groqApiKey,
            modelId = providerSettings.groqModel,
            systemInstruction = systemInstruction,
            prompt = prompt,
            historyPairs = emptyList(),
            forceJson = forceJson
        )
        ChatProvider.OPENROUTER_FREE -> freeClient.generateOpenAiCompatibleChat(
            endpointUrl = OPENROUTER_CHAT_ENDPOINT,
            providerLabel = "OpenRouter Free",
            apiKey = providerSettings.openRouterApiKey,
            modelId = providerSettings.openRouterModel,
            systemInstruction = systemInstruction,
            prompt = prompt,
            historyPairs = emptyList(),
            forceJson = forceJson
        )
        ChatProvider.FIREBASE_FREE -> throw IllegalStateException("Expected REST provider")
    }

    private fun parseStoryboardJson(jsonText: String, fallbackTopic: String): ReelStoryboard {
        val json = JSONObject(jsonText)
        val tagsArr = json.optJSONArray("hashtags")
        val tags = if (tagsArr != null) {
            (0 until tagsArr.length()).mapNotNull { tagsArr.optString(it).takeIf(String::isNotBlank) }
        } else emptyList()

        val scenesArr = json.getJSONArray("scenes")
        val scenes = (0 until scenesArr.length()).map { idx ->
            val obj = scenesArr.getJSONObject(idx)
            ReelScene(
                sceneNumber = obj.optInt("sceneNumber", idx + 1),
                durationSec = obj.optInt("durationSec", 3).coerceIn(2, 6),
                caption = obj.optString("caption", ""),
                voiceover = obj.optString("voiceover", ""),
                visualDirection = obj.optString("visualDirection", "")
            )
        }
        return ReelStoryboard(
            title = json.optString("title", fallbackTopic),
            hook = json.optString("hook", ""),
            hashtags = tags,
            musicMood = json.optString("musicMood", "Electronic Futuristic"),
            scenes = scenes
        )
    }

    private fun extractJsonObject(raw: String): String {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        return if (start >= 0 && end > start) raw.substring(start, end + 1) else raw
    }

    private fun buildChatHistory(messages: List<ChatMessageEntity>): List<Content> {
        val sanitized = mutableListOf<Content>()
        var lastRole: String? = null
        val tail = messages.takeLast(12)

        for (msg in tail) {
            val geminiRole = if (msg.role == "user") "user" else "model"
            if (msg.content.isBlank()) continue
            if (sanitized.isEmpty() && geminiRole != "user") continue
            if (geminiRole == lastRole) continue
            sanitized.add(content(geminiRole) { text(msg.content) })
            lastRole = geminiRole
        }
        if (sanitized.isNotEmpty() && lastRole == "user") {
            sanitized.removeAt(sanitized.lastIndex)
        }
        return sanitized
    }
}

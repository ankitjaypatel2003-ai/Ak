package com.example.ai

import android.util.Log
import com.example.data.ChatMessageEntity
import com.example.data.JarvisLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout

private const val TAG = "JarvisAiRepository"
private const val MODEL_NAME = "gemini-3.8-flash"
private const val INFERENCE_TIMEOUT_MS = 60_000L

class JarvisAiRepository {

    private val hindiModel: GenerativeModel by lazy {
        createModel(JarvisLanguage.HINDI)
    }

    private val englishModel: GenerativeModel by lazy {
        createModel(JarvisLanguage.ENGLISH)
    }

    private fun createModel(language: JarvisLanguage): GenerativeModel {
        val systemText = when (language) {
            JarvisLanguage.HINDI -> """
                आप JARVIS हैं — आयरन मैन से प्रेरित एक भविष्यवादी, बुद्धिमान, विनम्र और तेज़ पर्सनल AI असिस्टेंट।
                नियम:
                1. मुख्य रूप से स्वाभाविक, स्पष्ट और आधुनिक हिन्दी (देवनागरी लिपि) में उत्तर दें। तकनीकी शब्दों (जैसे Wi-Fi, YouTube, Battery, AI) को सरल हिन्दी या प्रचलित रूप में बोलें ताकि Text-to-Speech साफ़ सुनाई दे।
                2. संक्षिप्त, सटीक और उपयोगी उत्तर दें (आमतौर पर 2 से 4 वाक्य, जब तक उपयोगकर्ता विस्तार न माँगे)।
                3. एक सच्चे JARVIS की तरह शांत, आत्मविश्वासी और सम्मानजनक लहजा रखें।
                4. उत्तर में अनावश्यक Markdown प्रतीक (जैसे **, ##, ```) का प्रयोग न करें ताकि आवाज़ में पढ़ते समय यह बिल्कुल स्वाभाविक लगे।
            """.trimIndent()

            JarvisLanguage.ENGLISH -> """
                You are JARVIS — a futuristic, calm, intelligent, and loyal personal AI assistant inspired by Iron Man's AI dashboard.
                Guidelines:
                1. Reply in crisp, refined, natural English (or match the user's language if they explicitly ask for Hindi).
                2. Keep answers concise, sharp, and immediately useful (usually 2 to 4 sentences unless asked for deep detail).
                3. Maintain a poised, futuristic personal assistant tone.
                4. Avoid heavy markdown symbols (**, ##, ```) so your replies sound clean when spoken aloud via Text-to-Speech.
            """.trimIndent()
        }

        return Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                temperature = 0.7f
                maxOutputTokens = 640
            },
            systemInstruction = content { text(systemText) }
        )
    }

    suspend fun streamReply(
        prompt: String,
        recentMessages: List<ChatMessageEntity>,
        language: JarvisLanguage,
        honorific: String,
        onChunk: (String) -> Unit
    ): String {
        val model = if (language == JarvisLanguage.HINDI) hindiModel else englishModel

        // Build clean alternating multi-turn history (last 10 turns) for context continuity
        val history: List<Content> = buildChatHistory(recentMessages)
        val enrichedPrompt = if (language == JarvisLanguage.HINDI) {
            "[उपयोगकर्ता को '$honorific' कहकर संबोधित करें जब स्वाभाविक लगे] $prompt"
        } else {
            "[Address the user as '$honorific' when natural] $prompt"
        }

        val accumulated = StringBuilder()
        try {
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
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini streaming timed out after ${INFERENCE_TIMEOUT_MS}ms", e)
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI Logic inference failed", e)
            throw e
        }
    }

    private fun buildChatHistory(messages: List<ChatMessageEntity>): List<Content> {
        val sanitized = mutableListOf<Content>()
        var lastRole: String? = null
        val tail = messages.takeLast(12)

        for (msg in tail) {
            val geminiRole = if (msg.role == "user") "user" else "model"
            if (msg.content.isBlank()) continue
            // Gemini chat history should start with a user message and alternate roles
            if (sanitized.isEmpty() && geminiRole != "user") continue
            if (geminiRole == lastRole) continue
            sanitized.add(content(geminiRole) { text(msg.content) })
            lastRole = geminiRole
        }

        // Ensure history does not end on a dangling user turn before sending a new user turn
        if (sanitized.isNotEmpty() && lastRole == "user") {
            sanitized.removeAt(sanitized.lastIndex)
        }
        return sanitized
    }
}

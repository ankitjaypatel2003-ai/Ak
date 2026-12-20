package com.example.ui.superagent

import com.example.data.ChatProvider

enum class SuperAgentModule(
    val key: String,
    val titleEn: String,
    val titleHi: String,
    val subtitleEn: String,
    val subtitleHi: String,
    val badgeEn: String,
    val badgeHi: String
) {
    HUB("HUB", "AI 360 Hub", "AI 360 हब", "All Super Agent Modules", "सभी सुपर एजेंट टूल्स", "360", "360"),
    SOCIAL(
        "SOCIAL",
        "Social Studio",
        "सोशल स्टूडियो",
        "FB • IG • YouTube • Calendar",
        "FB • IG • YouTube • कैलेंडर",
        "SHARE+AI",
        "शेयर+AI"
    ),
    WRITING(
        "WRITING",
        "Writing Studio",
        "राइटिंग स्टूडियो",
        "Articles • PDF • DOCX Export",
        "लेख • PDF • DOCX एक्सपोर्ट",
        "FREE",
        "फ़्री"
    ),
    WEBSITE(
        "WEBSITE",
        "Website Builder",
        "वेबसाइट बिल्डर",
        "HTML/CSS/JS • Preview • ZIP",
        "HTML/CSS/JS • प्रीव्यू • ZIP",
        "FREE",
        "फ़्री"
    ),
    TRAVEL(
        "TRAVEL",
        "Train / IRCTC",
        "ट्रेन / IRCTC",
        "Search • PNR • Booking Log",
        "खोज • PNR • बुकिंग लॉग",
        "PORTAL",
        "पोर्टल"
    ),
    FOOD(
        "FOOD",
        "Food Ordering",
        "फ़ूड ऑर्डरिंग",
        "Swiggy • Zomato • Cart Plan",
        "Swiggy • Zomato • कार्ट प्लान",
        "PORTAL",
        "पोर्टल"
    ),
    MUSIC(
        "MUSIC",
        "Music Player",
        "म्यूज़िक प्लेयर",
        "Play • Volume • Playlists",
        "प्ले • वॉल्यूम • प्लेलिस्ट",
        "DEVICE",
        "डिवाइस"
    ),
    AUTOMATION(
        "AUTOMATION",
        "Automation",
        "ऑटोमेशन इंजन",
        "Queue • Approvals • Logs",
        "क्यू • मंज़ूरी • लॉग",
        "LOCAL",
        "लोकल"
    ),
    ACCOUNTS(
        "ACCOUNTS",
        "Accounts",
        "अकाउंट्स सेंटर",
        "OAuth & App Connections",
        "OAuth व ऐप कनेक्शन",
        "SECURE",
        "सुरक्षित"
    ),
    MODELS(
        "MODELS",
        "AI Modes",
        "AI मोड्स व यूज़ेज",
        "Online • Open-Source • Local",
        "ऑनलाइन • ओपन-सोर्स • लोकल",
        "TRACKED",
        "ट्रैक्ड"
    );

    companion object {
        fun fromKey(key: String?): SuperAgentModule =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: HUB
    }
}

enum class AiModeCategory(
    val code: String,
    val titleEn: String,
    val titleHi: String,
    val descEn: String,
    val descHi: String
) {
    ONLINE(
        "ONLINE",
        "Online AI",
        "ऑनलाइन AI",
        "Gemini Free Tier, Gemini REST Key, Muse AI Agent",
        "Gemini फ़्री टियर, Gemini REST Key, Muse AI एजेंट"
    ),
    OPEN_SOURCE(
        "OPEN_SOURCE",
        "Open-Source AI",
        "ओपन-सोर्स AI",
        "Groq Llama, OpenRouter Free, Pollinations Flux, Hugging Face",
        "Groq Llama, OpenRouter फ़्री, Pollinations Flux, Hugging Face"
    ),
    LOCAL(
        "LOCAL",
        "Local / Offline AI",
        "लोकल / ऑफ़लाइन AI",
        "On-device MP4 Editor, PDF/DOCX/SRT Export, Voice Router, Room Memory",
        "ऑन-डिवाइस MP4 एडिटर, PDF/DOCX/SRT एक्सपोर्ट, वॉइस राउटर, Room मेमोरी"
    )
}

fun classifyAiMode(provider: ChatProvider): AiModeCategory = when (provider) {
    ChatProvider.GROQ_FREE, ChatProvider.OPENROUTER_FREE -> AiModeCategory.OPEN_SOURCE
    ChatProvider.FIREBASE_FREE, ChatProvider.GEMINI_REST_KEY, ChatProvider.MUSE_AI_AGENT -> AiModeCategory.ONLINE
}

data class PendingConfirmationAction(
    val title: String,
    val summary: String,
    val confirmLabel: String,
    val isDestructive: Boolean = false,
    val onConfirm: () -> Unit
)

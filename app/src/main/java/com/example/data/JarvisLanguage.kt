package com.example.data

import java.util.Locale

enum class JarvisLanguage(
    val code: String,
    val localeTag: String,
    val locale: Locale,
    val nativeLabel: String,
    val shortBadge: String,
    val defaultHonorific: String
) {
    HINDI(
        code = "hi",
        localeTag = "hi-IN",
        locale = Locale.forLanguageTag("hi-IN"),
        nativeLabel = "हिन्दी (Hindi)",
        shortBadge = "हिन्दी",
        defaultHonorific = "सर"
    ),
    ENGLISH(
        code = "en",
        localeTag = "en-IN",
        locale = Locale.forLanguageTag("en-IN"),
        nativeLabel = "English",
        shortBadge = "ENG",
        defaultHonorific = "Sir"
    );

    companion object {
        fun fromCode(code: String?): JarvisLanguage =
            entries.firstOrNull { it.code == code } ?: HINDI
    }
}

data class JarvisStrings(
    val statusStandby: String,
    val statusListening: String,
    val statusThinking: String,
    val statusSpeaking: String,
    val statusError: String,
    val tapOrbHint: String,
    val listeningHint: String,
    val inputPlaceholder: String,
    val quickActionsTitle: String,
    val conversationTitle: String,
    val welcomeTitle: String,
    val welcomeSubtitle: String,
    val quickPrompts: List<String>,
    val settingsTitle: String,
    val languageSection: String,
    val voiceSection: String,
    val autoSpeakLabel: String,
    val autoSpeakDesc: String,
    val speechSpeedLabel: String,
    val speechPitchLabel: String,
    val honorificLabel: String,
    val ttsVoiceCheckButton: String,
    val ttsHindiMissingHint: String,
    val clearHistoryButton: String,
    val clearHistoryConfirmTitle: String,
    val clearHistoryConfirmBody: String,
    val confirmClear: String,
    val cancel: String,
    val micPermissionNeeded: String,
    val stopSpeaking: String,
    val retry: String,
    val copiedToast: String,
    val guideSectionTitle: String,
    val guideItems: List<String>,
    val noMicRecognizerError: String
)

fun stringsFor(language: JarvisLanguage): JarvisStrings = when (language) {
    JarvisLanguage.HINDI -> JarvisStrings(
        statusStandby = "ऑनलाइन • GEMINI AI",
        statusListening = "सुन रहा हूँ...",
        statusThinking = "विश्लेषण जारी...",
        statusSpeaking = "बोल रहा हूँ...",
        statusError = "सिस्टम अलर्ट",
        tapOrbHint = "बोलने के लिए कोर या माइक दबाएँ",
        listeningHint = "हिन्दी या अंग्रेज़ी में बोलें...",
        inputPlaceholder = "JARVIS से कुछ भी पूछें या कमांड दें...",
        quickActionsTitle = "क्विक एक्शन",
        conversationTitle = "संवाद लॉग",
        welcomeTitle = "नमस्ते सर, मैं JARVIS हूँ",
        welcomeSubtitle = "माइक दबाकर हिन्दी में बात करें, कुछ लिखें, या नीचे से कोई ऐप खोलें।",
        quickPrompts = listOf(
            "आज के लिए एक स्मार्ट प्लान बनाओ",
            "YouTube खोलो",
            "Google पर भारत का मौसम खोजो",
            "कोई रोचक विज्ञान तथ्य बताओ"
        ),
        settingsTitle = "JARVIS सिस्टम सेटिंग्स",
        languageSection = "भाषा (Language)",
        voiceSection = "आवाज़ और स्पीच (Voice & TTS)",
        autoSpeakLabel = "उत्तर अपने-आप बोलें",
        autoSpeakDesc = "JARVIS हर जवाब हिन्दी/अंग्रेज़ी आवाज़ में सुनाएगा",
        speechSpeedLabel = "बोलने की गति",
        speechPitchLabel = "आवाज़ का टोन (Pitch)",
        honorificLabel = "आपको कैसे बुलाएँ (उदा. सर / बॉस)",
        ttsVoiceCheckButton = "फ़ोन की हिन्दी TTS आवाज़ सेटिंग खोलें",
        ttsHindiMissingHint = "यदि हिन्दी आवाज़ न सुनाई दे, तो फ़ोन की TTS सेटिंग से Hindi voice डाउनलोड करें।",
        clearHistoryButton = "चैट इतिहास साफ़ करें",
        clearHistoryConfirmTitle = "संवाद इतिहास हटाएँ?",
        clearHistoryConfirmBody = "सभी सेव किए गए संदेश स्थायी रूप से हट जाएंगे।",
        confirmClear = "हटाएँ",
        cancel = "रद्द करें",
        micPermissionNeeded = "आवाज़ से बात करने के लिए माइक्रोफ़ोन की अनुमति आवश्यक है।",
        stopSpeaking = "रोकें",
        retry = "पुनः प्रयास",
        copiedToast = "क्लिपबोर्ड में कॉपी किया गया",
        guideSectionTitle = "वॉइस कमांड गाइड",
        guideItems = listOf(
            "\"YouTube खोलो\" या \"YouTube पर गाने चलाओ\"",
            "\"Google पर ताज़ा समाचार खोजो\"",
            "\"WhatsApp / Camera / Maps / Settings खोलो\"",
            "कोई भी सवाल हिन्दी या अंग्रेज़ी में पूछें"
        ),
        noMicRecognizerError = "इस डिवाइस पर स्पीच रिकग्निशन सेवा उपलब्ध नहीं है।"
    )

    JarvisLanguage.ENGLISH -> JarvisStrings(
        statusStandby = "ONLINE • GEMINI AI",
        statusListening = "LISTENING...",
        statusThinking = "PROCESSING...",
        statusSpeaking = "SPEAKING...",
        statusError = "SYSTEM ALERT",
        tapOrbHint = "Tap core or mic to speak",
        listeningHint = "Speak in English or Hindi...",
        inputPlaceholder = "Ask JARVIS anything or give a command...",
        quickActionsTitle = "QUICK ACTIONS",
        conversationTitle = "NEURAL LOG",
        welcomeTitle = "Good day, Sir. JARVIS Online.",
        welcomeSubtitle = "Tap the glowing core to speak, type a command, or launch a phone app below.",
        quickPrompts = listOf(
            "Plan my day efficiently",
            "Open YouTube",
            "Search weather on Google",
            "Tell me a fascinating tech fact"
        ),
        settingsTitle = "JARVIS SYSTEM SETTINGS",
        languageSection = "Language",
        voiceSection = "Voice & Text-to-Speech",
        autoSpeakLabel = "Auto-Speak Replies",
        autoSpeakDesc = "JARVIS speaks every response aloud",
        speechSpeedLabel = "Voice Speed",
        speechPitchLabel = "Voice Pitch",
        honorificLabel = "How should JARVIS address you?",
        ttsVoiceCheckButton = "Open Device TTS Voice Settings",
        ttsHindiMissingHint = "If Hindi voice audio is unavailable, download Hindi speech data in Android TTS settings.",
        clearHistoryButton = "Clear Conversation History",
        clearHistoryConfirmTitle = "Clear Neural Log?",
        clearHistoryConfirmBody = "All saved conversation messages will be permanently erased.",
        confirmClear = "Clear",
        cancel = "Cancel",
        micPermissionNeeded = "Microphone permission is required for voice commands.",
        stopSpeaking = "Stop",
        retry = "Retry",
        copiedToast = "Copied to clipboard",
        guideSectionTitle = "Voice Command Guide",
        guideItems = listOf(
            "\"Open YouTube\" or \"Play lofi music on YouTube\"",
            "\"Search latest tech news on Google\"",
            "\"Open WhatsApp / Camera / Maps / Settings\"",
            "Ask any question in Hindi or English"
        ),
        noMicRecognizerError = "Speech recognition service is not available on this device."
    )
}

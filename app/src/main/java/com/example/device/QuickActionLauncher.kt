package com.example.device

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import com.example.data.JarvisLanguage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "QuickActionLauncher"

enum class QuickAppAction(
    val id: String,
    val labelEn: String,
    val labelHi: String
) {
    YOUTUBE("youtube", "YouTube", "यूट्यूब"),
    GOOGLE("google", "Google", "गूगल"),
    MAPS("maps", "Maps", "मैप्स"),
    WHATSAPP("whatsapp", "WhatsApp", "व्हाट्सऐप"),
    CAMERA("camera", "Camera", "कैमरा"),
    PHONE("phone", "Phone", "फ़ोन"),
    ALARMS("alarms", "Clock", "अलार्म"),
    SETTINGS("settings", "Settings", "सेटिंग्स");

    fun displayLabel(language: JarvisLanguage): String =
        if (language == JarvisLanguage.HINDI) labelHi else labelEn
}

data class LocalCommandOutcome(
    val replyText: String,
    val actionBadge: String
)

class QuickActionLauncher(private val context: Context) {

    fun launchQuickAction(action: QuickAppAction, language: JarvisLanguage, honorific: String): LocalCommandOutcome {
        val launched = when (action) {
            QuickAppAction.YOUTUBE -> openPackageOrUrl("com.google.android.youtube", "https://m.youtube.com")
            QuickAppAction.GOOGLE -> openPackageOrUrl("com.google.android.googlequicksearchbox", "https://www.google.com")
            QuickAppAction.MAPS -> openGeoOrUrl("geo:0,0?q=", "https://maps.google.com")
            QuickAppAction.WHATSAPP -> openPackageOrUrl("com.whatsapp", "https://web.whatsapp.com")
            QuickAppAction.CAMERA -> openIntentSafe(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
            QuickAppAction.PHONE -> openIntentSafe(Intent(Intent.ACTION_DIAL))
            QuickAppAction.ALARMS -> openIntentSafe(Intent(AlarmClock.ACTION_SHOW_ALARMS))
            QuickAppAction.SETTINGS -> openIntentSafe(Intent(Settings.ACTION_SETTINGS))
        }

        val name = action.displayLabel(language)
        val reply = if (launched) {
            if (language == JarvisLanguage.HINDI) {
                "जी $honorific, $name खोल रहा हूँ।"
            } else {
                "Right away, $honorific. Launching ${action.labelEn}."
            }
        } else {
            if (language == JarvisLanguage.HINDI) {
                "क्षमा करें $honorific, इस डिवाइस पर $name उपलब्ध नहीं हो सका।"
            } else {
                "Apologies, $honorific. I could not locate ${action.labelEn} on this device."
            }
        }
        return LocalCommandOutcome(
            replyText = reply,
            actionBadge = action.labelEn.uppercase(Locale.US)
        )
    }

    /**
     * Checks if user text/voice is a direct device app-launch, search, or time command.
     * Returns null when the prompt should be sent to Gemini AI.
     */
    fun tryHandleDirectCommand(
        rawInput: String,
        language: JarvisLanguage,
        honorific: String
    ): LocalCommandOutcome? {
        val text = rawInput.trim()
        val lower = text.lowercase(Locale.ROOT)

        val wantsLaunch = lower.contains("open ") ||
            lower.contains("launch ") ||
            lower.contains("start ") ||
            text.contains("खोलो") ||
            text.contains("खोलें") ||
            text.contains("खोल दो") ||
            text.contains("चलाओ") ||
            text.contains("चालू करो")

        val wantsSearch = lower.contains("search ") ||
            text.contains("खोजो") ||
            text.contains("सर्च करो") ||
            text.contains("ढूंढो") ||
            text.contains("ढूँढो")

        // 1. YouTube search / play query (e.g., "YouTube पर Arijit Singh चलाओ" or "play music on YouTube")
        if ((lower.contains("youtube") || text.contains("यूट्यूब")) &&
            (wantsSearch || lower.contains("play ") || text.contains("चलाओ") || text.contains("पर "))
        ) {
            val query = extractQuery(
                raw = text,
                removeTerms = listOf(
                    "youtube", "यूट्यूब", "open", "play", "search", "on", "for",
                    "खोलो", "चलाओ", "खोजो", "सर्च करो", "पर", "में", "से"
                )
            )
            if (query.isNotBlank()) {
                openYouTubeSearch(query)
                val reply = if (language == JarvisLanguage.HINDI) {
                    "जी $honorific, YouTube पर \"$query\" खोज रहा हूँ।"
                } else {
                    "Searching YouTube for \"$query\", $honorific."
                }
                return LocalCommandOutcome(reply, "YOUTUBE SEARCH")
            }
        }

        // 2. Google Search query (e.g., "Google पर मौसम खोजो" or "Search weather on Google")
        if ((lower.contains("google") || text.contains("गूगल")) && wantsSearch) {
            val query = extractQuery(
                raw = text,
                removeTerms = listOf(
                    "google", "गूगल", "search", "find", "on", "for",
                    "खोजो", "सर्च करो", "ढूंढो", "ढूँढो", "पर", "में"
                )
            )
            if (query.isNotBlank()) {
                openGoogleSearch(query)
                val reply = if (language == JarvisLanguage.HINDI) {
                    "जी $honorific, Google पर \"$query\" खोज रहा हूँ।"
                } else {
                    "Searching Google for \"$query\", $honorific."
                }
                return LocalCommandOutcome(reply, "GOOGLE SEARCH")
            }
        }

        // 3. Direct App Opening commands
        if (wantsLaunch) {
            when {
                lower.contains("youtube") || text.contains("यूट्यूब") ->
                    return launchQuickAction(QuickAppAction.YOUTUBE, language, honorific)
                lower.contains("google") || text.contains("गूगल") ->
                    return launchQuickAction(QuickAppAction.GOOGLE, language, honorific)
                lower.contains("map") || text.contains("मैप") || text.contains("नक्शा") ->
                    return launchQuickAction(QuickAppAction.MAPS, language, honorific)
                lower.contains("whatsapp") || text.contains("व्हाट्सऐप") || text.contains("व्हाट्सएप") ->
                    return launchQuickAction(QuickAppAction.WHATSAPP, language, honorific)
                lower.contains("camera") || text.contains("कैमरा") ->
                    return launchQuickAction(QuickAppAction.CAMERA, language, honorific)
                lower.contains("phone") || lower.contains("dialer") || text.contains("फ़ोन") || text.contains("कॉल") ->
                    return launchQuickAction(QuickAppAction.PHONE, language, honorific)
                lower.contains("alarm") || lower.contains("clock") || text.contains("अलार्म") || text.contains("घड़ी") ->
                    return launchQuickAction(QuickAppAction.ALARMS, language, honorific)
                lower.contains("setting") || text.contains("सेटिंग") ->
                    return launchQuickAction(QuickAppAction.SETTINGS, language, honorific)
                lower.contains("spotify") || text.contains("स्पॉटिफ़ाई") -> {
                    val ok = openPackageOrUrl("com.spotify.music", "https://open.spotify.com")
                    val reply = if (ok) {
                        if (language == JarvisLanguage.HINDI) "जी $honorific, Spotify खोल रहा हूँ।"
                        else "Launching Spotify, $honorific."
                    } else {
                        if (language == JarvisLanguage.HINDI) "Spotify नहीं मिल सका $honorific।"
                        else "Unable to launch Spotify, $honorific."
                    }
                    return LocalCommandOutcome(reply, "SPOTIFY")
                }
                lower.contains("calculator") || text.contains("कैलकुलेटर") -> {
                    val ok = openPackageOrUrl("com.google.android.calculator", "https://www.google.com/search?q=calculator")
                    val reply = if (ok) {
                        if (language == JarvisLanguage.HINDI) "जी $honorific, कैलकुलेटर खोल रहा हूँ।"
                        else "Opening Calculator, $honorific."
                    } else {
                        if (language == JarvisLanguage.HINDI) "कैलकुलेटर उपलब्ध नहीं है $honorific।"
                        else "Calculator is unavailable, $honorific."
                    }
                    return LocalCommandOutcome(reply, "CALCULATOR")
                }
            }
        }

        // 4. Instant offline-safe local time check
        val asksTime = lower == "what time is it" ||
            lower == "time" ||
            lower.contains("current time") ||
            text.contains("कितने बजे") ||
            text.contains("समय क्या") ||
            text.contains("टाइम क्या")
        if (asksTime) {
            val locale = language.locale
            val formattedTime = SimpleDateFormat("hh:mm a", locale).format(Date())
            val formattedDate = SimpleDateFormat("EEEE, d MMMM", locale).format(Date())
            val reply = if (language == JarvisLanguage.HINDI) {
                "जी $honorific, अभी समय $formattedTime है और आज $formattedDate है।"
            } else {
                "It is currently $formattedTime on $formattedDate, $honorific."
            }
            return LocalCommandOutcome(reply, "SYSTEM CLOCK")
        }

        return null
    }

    private fun openYouTubeSearch(query: String): Boolean {
        val encoded = Uri.encode(query)
        val url = "https://www.youtube.com/results?search_query=$encoded"
        val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            setPackage("com.google.android.youtube")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (openIntentSafe(appIntent)) true else openUrl(url)
    }

    private fun openGoogleSearch(query: String): Boolean {
        val encoded = Uri.encode(query)
        return openUrl("https://www.google.com/search?q=$encoded")
    }

    private fun openPackageOrUrl(packageName: String, fallbackUrl: String): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (openIntentSafe(launchIntent)) return true
        }
        return openUrl(fallbackUrl)
    }

    private fun openGeoOrUrl(geoUri: String, fallbackUrl: String): Boolean {
        val geoIntent = Intent(Intent.ACTION_VIEW, Uri.parse(geoUri)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (openIntentSafe(geoIntent)) true else openUrl(fallbackUrl)
    }

    private fun openUrl(url: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return openIntentSafe(intent)
    }

    private fun openIntentSafe(intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "No activity found for intent: $intent", e)
            false
        } catch (e: Exception) {
            Log.e(TAG, "Failed to launch intent: $intent", e)
            false
        }
    }

    private fun extractQuery(raw: String, removeTerms: List<String>): String {
        var result = raw
        for (term in removeTerms) {
            result = result.replace(Regex("(?i)\\b${Regex.escape(term)}\\b"), " ")
            result = result.replace(term, " ", ignoreCase = true)
        }
        return result.replace(Regex("\\s+"), " ").trim()
    }
}

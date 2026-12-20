package com.example.device

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.CalendarContract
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
    GALLERY("gallery", "Gallery", "गैलरी"),
    MUSIC("music", "Music", "म्यूज़िक"),
    FILES("files", "Files", "फ़ाइलें"),
    PHONE("phone", "Phone", "फ़ोन"),
    ALARMS("alarms", "Clock", "अलार्म"),
    CALENDAR("calendar", "Calendar", "कैलेंडर"),
    SETTINGS("settings", "Settings", "सेटिंग्स");

    fun displayLabel(language: JarvisLanguage): String =
        if (language == JarvisLanguage.HINDI) labelHi else labelEn
}

sealed interface DirectCommandResult {
    val replyText: String
    val actionBadge: String

    data class AppLaunched(
        override val replyText: String,
        override val actionBadge: String
    ) : DirectCommandResult

    data class SaveMemory(
        val memoryText: String,
        override val replyText: String,
        override val actionBadge: String = "MEMORY SAVED"
    ) : DirectCommandResult

    data class CreateTask(
        val title: String,
        val scheduleText: String,
        val hour: Int?,
        val minute: Int?,
        val category: String,
        override val replyText: String,
        override val actionBadge: String = "TASK ADDED"
    ) : DirectCommandResult

    data class OpenSuperAgent(
        val moduleKey: String, // SOCIAL, WRITING, WEBSITE, TRAVEL, FOOD, MUSIC, ACCOUNTS, AUTOMATION, MODELS, STUDIO_PHOTO, STUDIO_VIDEO
        val prefill: String = "",
        override val replyText: String,
        override val actionBadge: String
    ) : DirectCommandResult
}

class QuickActionLauncher(private val context: Context) {

    fun launchQuickAction(
        action: QuickAppAction,
        language: JarvisLanguage,
        honorific: String
    ): DirectCommandResult.AppLaunched {
        val launched = when (action) {
            QuickAppAction.YOUTUBE -> openPackageOrUrl("com.google.android.youtube", "https://m.youtube.com")
            QuickAppAction.GOOGLE -> openPackageOrUrl("com.google.android.googlequicksearchbox", "https://www.google.com")
            QuickAppAction.MAPS -> openGeoOrUrl("geo:0,0?q=", "https://maps.google.com")
            QuickAppAction.WHATSAPP -> openPackageOrUrl("com.whatsapp", "https://web.whatsapp.com")
            QuickAppAction.CAMERA -> openIntentSafe(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
            QuickAppAction.GALLERY -> openIntentSafe(
                Intent(Intent.ACTION_VIEW).apply { type = "image/*" }
            ) || openPackageOrUrl("com.google.android.apps.photos", "https://photos.google.com")
            QuickAppAction.MUSIC -> runCatching {
                openIntentSafe(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC))
            }.getOrDefault(false) || openPackageOrUrl("com.spotify.music", "https://music.youtube.com")
            QuickAppAction.FILES -> openIntentSafe(
                Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                }
            ) || openIntentSafe(Intent(android.app.DownloadManager.ACTION_VIEW_DOWNLOADS))
            QuickAppAction.PHONE -> openIntentSafe(Intent(Intent.ACTION_DIAL))
            QuickAppAction.ALARMS -> openIntentSafe(Intent(AlarmClock.ACTION_SHOW_ALARMS))
            QuickAppAction.CALENDAR -> openCalendarInsert("")
            QuickAppAction.SETTINGS -> openIntentSafe(Intent(Settings.ACTION_SETTINGS))
        }

        val name = action.displayLabel(language)
        val reply = if (launched) {
            if (language == JarvisLanguage.HINDI) "जी $honorific, $name खोल रहा हूँ।"
            else "Right away, $honorific. Launching ${action.labelEn}."
        } else {
            if (language == JarvisLanguage.HINDI) "क्षमा करें $honorific, इस डिवाइस पर $name उपलब्ध नहीं हो सका।"
            else "Apologies, $honorific. I could not locate ${action.labelEn} on this device."
        }
        return DirectCommandResult.AppLaunched(
            replyText = reply,
            actionBadge = action.labelEn.uppercase(Locale.US)
        )
    }

    fun setAlarm(hour: Int, minute: Int, message: String = "JARVIS Alarm"): Boolean {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
            putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
            putExtra(AlarmClock.EXTRA_MESSAGE, message)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        return openIntentSafe(intent)
    }

    fun setTimer(seconds: Int, message: String = "JARVIS Focus Timer"): Boolean {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds.coerceAtLeast(10))
            putExtra(AlarmClock.EXTRA_MESSAGE, message)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        return openIntentSafe(intent)
    }

    fun openCalendarInsert(title: String): Boolean {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            if (title.isNotBlank()) putExtra(CalendarContract.Events.TITLE, title)
        }
        return openIntentSafe(intent)
    }

    fun openUrl(url: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return openIntentSafe(intent)
    }

    fun openGoogleSearch(query: String): Boolean {
        val encoded = Uri.encode(query)
        return openUrl("https://www.google.com/search?q=$encoded")
    }

    fun openAppSettings(): Boolean {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
        return openIntentSafe(intent)
    }

    /**
     * Routes direct Hindi/English voice & text commands:
     * - Memory saving ("remember that...", "याद रखो...")
     * - Alarms & Timers ("set alarm for 7 am", "सुबह 7 बजे का अलार्म लगाओ", "timer 10 min")
     * - Task reminders ("remind me to...", "याद दिलाओ...")
     * - App shortcuts & searches (YouTube, Google, Maps, WhatsApp, Camera, Phone, Calendar, Settings, Spotify, Calculator)
     * - Local clock check
     */
    fun tryHandleDirectCommand(
        rawInput: String,
        language: JarvisLanguage,
        honorific: String
    ): DirectCommandResult? {
        val text = rawInput.trim()
        val lower = text.lowercase(Locale.ROOT)
        val hi = language == JarvisLanguage.HINDI

        // 1. Personal Memory Saving
        val memoryPrefix = extractAfterPrefix(
            text = text,
            prefixes = listOf(
                "remember that ", "remember ", "save to memory ", "note that ",
                "याद रखो कि ", "याद रखो ", "याद रखें कि ", "याद रखें ", "मेमोरी में सेव करो "
            )
        )
        if (memoryPrefix != null && memoryPrefix.length >= 3) {
            val reply = if (hi) {
                "जी $honorific, मैंने याद रख लिया: \"$memoryPrefix\"।"
            } else {
                "Noted and stored in my memory, $honorific: \"$memoryPrefix\"."
            }
            return DirectCommandResult.SaveMemory(memoryText = memoryPrefix, replyText = reply)
        }

        // 2. Timer automation (e.g., "set timer for 10 minutes", "5 मिनट का टाइमर लगाओ")
        if (lower.contains("timer") || text.contains("टाइमर")) {
            val minutes = Regex("(\\d+)").find(text)?.groupValues?.getOrNull(1)?.toIntOrNull()
            if (minutes != null && minutes in 1..180) {
                setTimer(minutes * 60, "JARVIS Timer")
                val reply = if (hi) {
                    "जी $honorific, $minutes मिनट का टाइमर सेट कर रहा हूँ।"
                } else {
                    "Setting a $minutes-minute timer, $honorific."
                }
                return DirectCommandResult.AppLaunched(reply, "TIMER ${minutes}M")
            }
        }

        // 3. Alarm automation (e.g., "set alarm for 7:30 am", "सुबह 7 बजे का अलार्म लगाओ")
        if (lower.contains("alarm") || text.contains("अलार्म")) {
            val parsedTime = parseAlarmTime(text)
            if (parsedTime != null) {
                val (hour, minute) = parsedTime
                setAlarm(hour, minute, "JARVIS Alarm")
                val formatted = String.format(Locale.US, "%02d:%02d", hour, minute)
                val reply = if (hi) {
                    "जी $honorific, $formatted का अलार्म सेट कर रहा हूँ।"
                } else {
                    "Setting an alarm for $formatted, $honorific."
                }
                return DirectCommandResult.CreateTask(
                    title = if (hi) "अलार्म ($formatted)" else "Alarm ($formatted)",
                    scheduleText = formatted,
                    hour = hour,
                    minute = minute,
                    category = "ALARM",
                    replyText = reply,
                    actionBadge = "ALARM $formatted"
                )
            }
        }

        // 4. Personal Task / Reminder automation
        val reminderBody = extractAfterPrefix(
            text = text,
            prefixes = listOf(
                "remind me to ", "remind me ", "add task ", "create task ",
                "टास्क जोड़ो ", "याद दिलाओ कि ", "मुझे याद दिलाओ "
            )
        ) ?: if (text.contains("याद दिलाओ") || text.contains("याद दिलाना")) {
            text.replace("याद दिलाओ", "").replace("याद दिलाना", "").replace("मुझे", "").trim()
        } else null

        if (!reminderBody.isNullOrBlank() && reminderBody.length >= 2) {
            val parsedTime = parseAlarmTime(reminderBody)
            val schedule = parsedTime?.let { (h, m) -> String.format(Locale.US, "%02d:%02d", h, m) }.orEmpty()
            val reply = if (hi) {
                "जी $honorific, टास्क जोड़ दिया गया: \"$reminderBody\"।"
            } else {
                "Added to your tasks, $honorific: \"$reminderBody\"."
            }
            return DirectCommandResult.CreateTask(
                title = reminderBody,
                scheduleText = schedule,
                hour = parsedTime?.first,
                minute = parsedTime?.second,
                category = "REMINDER",
                replyText = reply
            )
        }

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

        // 5. YouTube search / play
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
                val reply = if (hi) "जी $honorific, YouTube पर \"$query\" खोज रहा हूँ।"
                else "Searching YouTube for \"$query\", $honorific."
                return DirectCommandResult.AppLaunched(reply, "YOUTUBE SEARCH")
            }
        }

        // 6. Google Search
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
                val reply = if (hi) "जी $honorific, Google पर \"$query\" खोज रहा हूँ।"
                else "Searching Google for \"$query\", $honorific."
                return DirectCommandResult.AppLaunched(reply, "GOOGLE SEARCH")
            }
        }

        // 7. Direct App Opening commands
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
                lower.contains("calendar") || text.contains("कैलेंडर") ->
                    return launchQuickAction(QuickAppAction.CALENDAR, language, honorific)
                lower.contains("setting") || text.contains("सेटिंग") ->
                    return launchQuickAction(QuickAppAction.SETTINGS, language, honorific)
                lower.contains("spotify") || text.contains("स्पॉटिफ़ाई") -> {
                    val ok = openPackageOrUrl("com.spotify.music", "https://open.spotify.com")
                    val reply = if (ok) {
                        if (hi) "जी $honorific, Spotify खोल रहा हूँ।" else "Launching Spotify, $honorific."
                    } else {
                        if (hi) "Spotify नहीं मिल सका $honorific।" else "Unable to launch Spotify, $honorific."
                    }
                    return DirectCommandResult.AppLaunched(reply, "SPOTIFY")
                }
                lower.contains("calculator") || text.contains("कैलकुलेटर") -> {
                    val ok = openPackageOrUrl("com.google.android.calculator", "https://www.google.com/search?q=calculator")
                    val reply = if (ok) {
                        if (hi) "जी $honorific, कैलकुलेटर खोल रहा हूँ।" else "Opening Calculator, $honorific."
                    } else {
                        if (hi) "कैलकुलेटर उपलब्ध नहीं है $honorific।" else "Calculator is unavailable, $honorific."
                    }
                    return DirectCommandResult.AppLaunched(reply, "CALCULATOR")
                }
            }
        }

        // 7b. Super Agent AI 360 Voice Commands (Hindi & English)
        val openIg = (lower.contains("instagram") || text.contains("इंस्टाग्राम")) &&
            (wantsLaunch || lower.contains("reel") || text.contains("रील"))
        if (openIg && !(lower.contains("create") || text.contains("बनाओ") || text.contains("बनाएं"))) {
            val ok = openPackageOrUrl("com.instagram.android", "https://www.instagram.com/")
            val reply = if (hi) {
                if (ok) "जी $honorific, Instagram खोल रहा हूँ।" else "Instagram ऐप नहीं मिल सका $honorific।"
            } else {
                if (ok) "Opening Instagram, $honorific." else "Could not open Instagram, $honorific."
            }
            return DirectCommandResult.AppLaunched(reply, "INSTAGRAM")
        }

        val superRoute = matchSuperAgentCommand(text, lower, hi, honorific)
        if (superRoute != null) return superRoute

        // 8. Instant offline local time check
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
            val reply = if (hi) {
                "जी $honorific, अभी समय $formattedTime है और आज $formattedDate है।"
            } else {
                "It is currently $formattedTime on $formattedDate, $honorific."
            }
            return DirectCommandResult.AppLaunched(reply, "SYSTEM CLOCK")
        }

        return null
    }

    internal fun matchSuperAgentCommand(
        text: String,
        lower: String,
        hi: Boolean,
        honorific: String
    ): DirectCommandResult.OpenSuperAgent? {
        return when {
            lower.contains("create a reel") || lower.contains("make a reel") || lower.contains("create reel") ||
                text.contains("रील बनाओ") || text.contains("रील बना") || text.contains("वीडियो बनाओ") -> {
                DirectCommandResult.OpenSuperAgent(
                    moduleKey = "STUDIO_VIDEO",
                    prefill = text,
                    replyText = if (hi) "जी $honorific, AI वीडियो व रील स्टूडियो खोल रहा हूँ।" else "Opening AI Video & Reels Studio, $honorific.",
                    actionBadge = "VIDEO STUDIO"
                )
            }
            lower.contains("generate a photo") || lower.contains("create a photo") || lower.contains("make a photo") ||
                text.contains("फोटो बनाओ") || text.contains("फ़ोटो बनाओ") || text.contains("इमेज बनाओ") -> {
                DirectCommandResult.OpenSuperAgent(
                    moduleKey = "STUDIO_PHOTO",
                    prefill = text,
                    replyText = if (hi) "जी $honorific, AI फोटो जनरेटर खोल रहा हूँ।" else "Opening AI Photo Generator, $honorific.",
                    actionBadge = "AI PHOTO"
                )
            }
            lower.contains("post my approved") || lower.contains("publish video") || lower.contains("post video") ||
                lower.contains("schedule post") || text.contains("वीडियो पोस्ट") || text.contains("पोस्ट करो") ||
                text.contains("सोशल मीडिया") -> {
                DirectCommandResult.OpenSuperAgent(
                    moduleKey = "SOCIAL",
                    prefill = text,
                    replyText = if (hi) "जी $honorific, सोशल मीडिया हब खोल रहा हूँ। पब्लिश करने से पहले आपकी मंज़ूरी ली जाएगी।" else "Opening Social Media Hub, $honorific. I will ask your confirmation before publishing.",
                    actionBadge = "SOCIAL HUB"
                )
            }
            lower.contains("book a train") || lower.contains("train ticket") || lower.contains("pnr status") ||
                lower.contains("irctc") || text.contains("ट्रेन टिकट") || text.contains("ट्रेन बुक") || text.contains("पीएनआर") -> {
                DirectCommandResult.OpenSuperAgent(
                    moduleKey = "TRAVEL",
                    prefill = text,
                    replyText = if (hi) "जी $honorific, ट्रैवल व IRCTC असिस्टेंट खोल रहा हूँ। बिना पुष्टि कोई बुकिंग नहीं होगी।" else "Opening Train & IRCTC Assistant, $honorific. No booking or payment runs without your confirmation.",
                    actionBadge = "TRAVEL / IRCTC"
                )
            }
            lower.contains("order food") || lower.contains("food delivery") || lower.contains("swiggy") ||
                lower.contains("zomato") || text.contains("खाना ऑर्डर") || text.contains("फूड ऑर्डर") || text.contains("भोजन मंगाओ") -> {
                DirectCommandResult.OpenSuperAgent(
                    moduleKey = "FOOD",
                    prefill = text,
                    replyText = if (hi) "जी $honorific, फूड ऑर्डरिंग असिस्टेंट खोल रहा हूँ।" else "Opening Food Ordering Assistant, $honorific.",
                    actionBadge = "FOOD ORDER"
                )
            }
            lower.contains("play a song") || lower.contains("play song") || lower.contains("play music") ||
                text.contains("गाना चलाओ") || text.contains("सॉन्ग चलाओ") || text.contains("म्यूजिक चलाओ") -> {
                val query = extractQuery(
                    text,
                    listOf("play", "a", "song", "music", "गाना", "गीत", "सॉन्ग", "म्यूजिक", "चलाओ", "बजाओ")
                )
                DirectCommandResult.OpenSuperAgent(
                    moduleKey = "MUSIC",
                    prefill = query,
                    replyText = if (hi) "जी $honorific, म्यूज़िक प्लेयर कंट्रोल खोल रहा हूँ।" else "Opening Music Player controls, $honorific.",
                    actionBadge = "MUSIC PLAYER"
                )
            }
            lower.contains("send a whatsapp") || lower.contains("whatsapp message") ||
                text.contains("व्हाट्सऐप मैसेज") || text.contains("व्हाट्सएप मैसेज") -> {
                DirectCommandResult.OpenSuperAgent(
                    moduleKey = "ACCOUNTS_WABI",
                    prefill = text,
                    replyText = if (hi) "जी $honorific, WhatsApp / Wabi AI मैसेज हब खोल रहा हूँ। भेजने से पहले पुष्टि ली जाएगी।" else "Opening WhatsApp / Wabi AI Hub, $honorific. I will ask before sending.",
                    actionBadge = "WHATSAPP HUB"
                )
            }
            lower.contains("translate a video") || lower.contains("translate video") ||
                text.contains("वीडियो ट्रांसलेट") || text.contains("वीडियो अनुवाद") -> {
                DirectCommandResult.OpenSuperAgent(
                    moduleKey = "STUDIO_VIDEO",
                    prefill = "TRANSLATE",
                    replyText = if (hi) "जी $honorific, सबटाइटल और वीडियो ट्रांसलेशन स्टूडियो खोल रहा हूँ।" else "Opening Subtitle & Translation Studio, $honorific.",
                    actionBadge = "SUBTITLES"
                )
            }
            lower.contains("create a website") || lower.contains("build a website") || lower.contains("make a website") ||
                text.contains("वेबसाइट बनाओ") || text.contains("वेबसाइट बना") -> {
                DirectCommandResult.OpenSuperAgent(
                    moduleKey = "WEBSITE",
                    prefill = text,
                    replyText = if (hi) "जी $honorific, AI वेबसाइट बिल्डर खोल रहा हूँ।" else "Opening AI Website Builder, $honorific.",
                    actionBadge = "WEB BUILDER"
                )
            }
            lower.contains("write an article") || lower.contains("write article") || lower.contains("write a blog") ||
                lower.contains("write an email") || text.contains("लेख लिखो") || text.contains("आर्टिकल लिखो") ||
                text.contains("स्क्रिप्ट लिखो") -> {
                DirectCommandResult.OpenSuperAgent(
                    moduleKey = "WRITING",
                    prefill = text,
                    replyText = if (hi) "जी $honorific, AI राइटिंग स्टूडियो खोल रहा हूँ (PDF/DOCX एक्सपोर्ट तैयार)।" else "Opening AI Writing Studio with PDF & DOCX export, $honorific.",
                    actionBadge = "WRITING STUDIO"
                )
            }
            else -> null
        }
    }

    internal fun parseAlarmTime(text: String): Pair<Int, Int>? {
        val lower = text.lowercase(Locale.ROOT)
        val match = Regex("(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?").find(lower) ?: return null
        var hour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: 0
        val mer = match.groupValues[3]

        if (hour !in 0..23 || minute !in 0..59) return null

        val isPm = mer == "pm" || text.contains("शाम") || text.contains("रात") || text.contains("दोपहर")
        val isAm = mer == "am" || text.contains("सुबह")

        if (isPm && hour in 1..11) hour += 12
        if (isAm && hour == 12) hour = 0
        return hour to minute
    }

    private fun extractAfterPrefix(text: String, prefixes: List<String>): String? {
        val trimmed = text.trim()
        for (prefix in prefixes) {
            if (trimmed.startsWith(prefix, ignoreCase = true)) {
                return trimmed.substring(prefix.length).trim().takeIf { it.isNotBlank() }
            }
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

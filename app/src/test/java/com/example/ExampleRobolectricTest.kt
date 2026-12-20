package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ai.FreeAiProvidersClient
import com.example.ai.MUSE_CHAT_ENDPOINT
import com.example.ai.PhotoAspectOption
import com.example.ai.ProviderQuotaException
import com.example.ai.QuotaErrorMapper
import com.example.ai.WABI_SEND_MESSAGE_ENDPOINT
import com.example.data.ChatProvider
import com.example.data.ImageProvider
import com.example.data.JarvisLanguage
import com.example.data.OPEN_SOURCE_VIDEO_SPACES
import com.example.data.ProviderSettings
import com.example.data.VideoProvider
import com.example.data.decodeResearchSources
import com.example.data.stringsFor
import com.example.device.DirectCommandResult
import com.example.device.QuickActionLauncher
import com.example.media.VideoAspectOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches JARVIS`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("JARVIS", context.getString(R.string.app_name))
    }

    @Test
    fun `hindi and english string bundles are populated`() {
        val hi = stringsFor(JarvisLanguage.HINDI)
        val en = stringsFor(JarvisLanguage.ENGLISH)
        assertTrue(hi.quickPrompts.isNotEmpty())
        assertTrue(en.quickPrompts.isNotEmpty())
        assertEquals("HUD", en.tabChat)
        assertEquals("चैट", hi.tabChat)
        assertTrue(hi.providersSection.isNotBlank())
        assertTrue(en.videoEditorTitle.isNotBlank())
    }

    @Test
    fun `command router detects memory saving in English and Hindi`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val launcher = QuickActionLauncher(context)

        val enResult = launcher.tryHandleDirectCommand(
            "Remember that my name is Ankit",
            JarvisLanguage.ENGLISH,
            "Sir"
        )
        assertTrue(enResult is DirectCommandResult.SaveMemory)
        assertEquals("my name is Ankit", (enResult as DirectCommandResult.SaveMemory).memoryText)

        val hiResult = launcher.tryHandleDirectCommand(
            "याद रखो कि मुझे कॉफ़ी पसंद है",
            JarvisLanguage.HINDI,
            "सर"
        )
        assertTrue(hiResult is DirectCommandResult.SaveMemory)
        assertEquals("मुझे कॉफ़ी पसंद है", (hiResult as DirectCommandResult.SaveMemory).memoryText)
    }

    @Test
    fun `command router parses reminder tasks and alarms`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val launcher = QuickActionLauncher(context)

        val task = launcher.tryHandleDirectCommand(
            "Remind me to call Rahul at 6:30 pm",
            JarvisLanguage.ENGLISH,
            "Sir"
        )
        assertTrue(task is DirectCommandResult.CreateTask)
        val created = task as DirectCommandResult.CreateTask
        assertEquals(18, created.hour)
        assertEquals(30, created.minute)

        val normalChat = launcher.tryHandleDirectCommand(
            "Explain quantum computing simply",
            JarvisLanguage.ENGLISH,
            "Sir"
        )
        assertNull(normalChat)
    }

    @Test
    fun `alarm parser supports Hindi morning and evening words`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val launcher = QuickActionLauncher(context)

        val morning = launcher.parseAlarmTime("सुबह 7 बजे का अलार्म")
        assertNotNull(morning)
        assertEquals(7 to 0, morning)

        val evening = launcher.parseAlarmTime("शाम 6:15")
        assertNotNull(evening)
        assertEquals(18 to 15, evening)
    }

    @Test
    fun `research source decoder parses encoded links cleanly`() {
        val encoded = "ISRO News|https://www.isro.gov.in\nAndroid Docs|https://developer.android.com"
        val parsed = decodeResearchSources(encoded)
        assertEquals(2, parsed.size)
        assertEquals("ISRO News", parsed[0].first)
        assertEquals("https://developer.android.com", parsed[1].second)
    }

    @Test
    fun `default providers require no api key or blaze billing`() {
        val defaults = ProviderSettings()
        assertEquals(ChatProvider.FIREBASE_FREE, defaults.chatProvider)
        assertEquals(ImageProvider.POLLINATIONS_FREE, defaults.imageProvider)
        assertEquals(VideoProvider.LOCAL_ON_DEVICE_FREE, defaults.videoProvider)
        assertFalse(defaults.chatProvider.requiresKey)
        assertFalse(defaults.imageProvider.requiresKey)
        assertFalse(defaults.imageProvider.requiresBlaze)
        assertTrue(defaults.hasActiveChatKey())
        assertTrue(defaults.hasActiveImageKey())
    }

    @Test
    fun `quota error mapper handles 429, billing, auth and 503 in Hindi and English`() {
        val quotaEx = ProviderQuotaException(429, false, "Groq Free", "limit hit")
        assertTrue(QuotaErrorMapper.isQuotaOrBillingError(quotaEx))
        val en429 = QuotaErrorMapper.formatFriendlyMessage(quotaEx, "Groq Free", JarvisLanguage.ENGLISH)
        val hi429 = QuotaErrorMapper.formatFriendlyMessage(quotaEx, "Groq Free", JarvisLanguage.HINDI)
        assertTrue(en429.contains("quota", ignoreCase = true))
        assertTrue(hi429.contains("कोटा") || hi429.contains("लिमिट"))

        val billingEx = ProviderQuotaException(402, true, "Nano Banana", "Blaze required")
        assertTrue(QuotaErrorMapper.isQuotaOrBillingError(billingEx))
        assertTrue(
            QuotaErrorMapper.formatFriendlyMessage(billingEx, "Nano Banana", JarvisLanguage.ENGLISH)
                .contains("Pollinations", ignoreCase = true)
        )

        val authEx = ProviderQuotaException(401, false, "Hugging Face", "unauthorized")
        assertTrue(
            QuotaErrorMapper.formatFriendlyMessage(authEx, "Hugging Face", JarvisLanguage.ENGLISH)
                .contains("key", ignoreCase = true)
        )

        val busyEx = ProviderQuotaException(503, false, "Hugging Face", "loading")
        assertTrue(
            QuotaErrorMapper.formatFriendlyMessage(busyEx, "Hugging Face", JarvisLanguage.HINDI)
                .contains("सेकंड")
        )

        val genericQuota = RuntimeException("RESOURCE_EXHAUSTED: daily quota reached")
        assertTrue(QuotaErrorMapper.isQuotaOrBillingError(genericQuota))
    }

    @Test
    fun `pollinations URL builder encodes prompt and respects aspect ratios`() {
        val client = FreeAiProvidersClient()
        val reelUrl = client.buildPollinationsUrl("futuristic iron man suit", PhotoAspectOption.REEL, 42)
        assertTrue(reelUrl.startsWith("https://image.pollinations.ai/prompt/"))
        assertTrue(reelUrl.contains("futuristic%20iron%20man%20suit"))
        assertTrue(reelUrl.contains("width=576&height=1024"))
        assertTrue(reelUrl.contains("nologo=true"))
        assertTrue(reelUrl.contains("seed=42"))

        val wideUrl = client.buildPollinationsUrl("cyberpunk city", PhotoAspectOption.WIDE, 7)
        assertTrue(wideUrl.contains("width=1024&height=576"))
    }

    @Test
    fun `video aspect dimensions are even for H264 codec compatibility`() {
        VideoAspectOption.entries.forEach { aspect ->
            assertEquals("${aspect.name} width must be even", 0, aspect.width % 2)
            assertEquals("${aspect.name} height must be even", 0, aspect.height % 2)
            assertTrue(aspect.width >= 360)
            assertTrue(aspect.height >= 360)
        }
    }

    @Test
    fun `open source video spaces all use https huggingface links`() {
        assertTrue(OPEN_SOURCE_VIDEO_SPACES.isNotEmpty())
        OPEN_SOURCE_VIDEO_SPACES.forEach { space ->
            assertTrue(space.url.startsWith("https://huggingface.co/spaces/"))
        }
    }

    @Test
    fun `muse ai agent provider metadata and lookup work correctly`() {
        assertEquals(ChatProvider.MUSE_AI_AGENT, ChatProvider.fromId("muse_ai"))
        assertEquals("muse-spark-1.3", ChatProvider.MUSE_AI_AGENT.defaultModel)
        assertTrue(ChatProvider.MUSE_AI_AGENT.requiresKey)
        assertTrue(MUSE_CHAT_ENDPOINT.startsWith("https://api.meta.ai/"))
        assertTrue(WABI_SEND_MESSAGE_ENDPOINT.startsWith("https://getwabi.dev/"))
    }

    @Test
    fun `muse and wabi connection flags and saved key counts are accurate`() {
        val disconnected = ProviderSettings()
        assertFalse(disconnected.isMuseConnected)
        assertFalse(disconnected.isWabiConnected)
        assertEquals(0, disconnected.savedKeyCount)

        val museOnly = ProviderSettings(
            chatProvider = ChatProvider.MUSE_AI_AGENT,
            museApiKey = "test-muse-key"
        )
        assertTrue(museOnly.isMuseConnected)
        assertTrue(museOnly.hasActiveChatKey())
        assertFalse(museOnly.isWabiConnected)
        assertEquals(1, museOnly.savedKeyCount)

        val wabiMissingPhoneId = ProviderSettings(wabiApiKey = "wabi_test_key")
        assertFalse(wabiMissingPhoneId.isWabiConnected)
        assertEquals(1, wabiMissingPhoneId.savedKeyCount)

        val wabiConnected = ProviderSettings(
            museApiKey = "test-muse-key",
            wabiApiKey = "wabi_test_key",
            wabiPhoneNumberId = "1234567890"
        )
        assertTrue(wabiConnected.isMuseConnected)
        assertTrue(wabiConnected.isWabiConnected)
        assertEquals(2, wabiConnected.savedKeyCount)
    }

    @Test
    fun `liquid glass glyph system and quick actions include all required entries`() {
        val glyphs = com.example.ui.components.LiquidGlassGlyph.entries
        assertTrue(glyphs.contains(com.example.ui.components.LiquidGlassGlyph.HOME))
        assertTrue(glyphs.contains(com.example.ui.components.LiquidGlassGlyph.AI_CHAT))
        assertTrue(glyphs.contains(com.example.ui.components.LiquidGlassGlyph.VOICE_ASSISTANT))
        assertTrue(glyphs.contains(com.example.ui.components.LiquidGlassGlyph.MICROPHONE))
        assertTrue(glyphs.contains(com.example.ui.components.LiquidGlassGlyph.CAMERA))
        assertTrue(glyphs.contains(com.example.ui.components.LiquidGlassGlyph.GALLERY))
        assertTrue(glyphs.contains(com.example.ui.components.LiquidGlassGlyph.IMAGE_GENERATOR))
        assertTrue(glyphs.contains(com.example.ui.components.LiquidGlassGlyph.VIDEO_GENERATOR))
        assertTrue(glyphs.contains(com.example.ui.components.LiquidGlassGlyph.MUSIC))
        assertTrue(glyphs.contains(com.example.ui.components.LiquidGlassGlyph.FILES))
        assertTrue(glyphs.contains(com.example.ui.components.LiquidGlassGlyph.INTERNET_SEARCH))
        assertTrue(glyphs.contains(com.example.ui.components.LiquidGlassGlyph.SETTINGS))
        assertTrue(glyphs.contains(com.example.ui.components.LiquidGlassGlyph.PROFILE))
        assertTrue(glyphs.contains(com.example.ui.components.LiquidGlassGlyph.NOTIFICATIONS))
        assertTrue(glyphs.contains(com.example.ui.components.LiquidGlassGlyph.HISTORY))
        assertTrue(glyphs.contains(com.example.ui.components.LiquidGlassGlyph.MODEL_SELECTOR))
        assertTrue(glyphs.contains(com.example.ui.components.LiquidGlassGlyph.LOCAL_AI))
        assertTrue(glyphs.contains(com.example.ui.components.LiquidGlassGlyph.ONLINE_AI))
        assertTrue(glyphs.contains(com.example.ui.components.LiquidGlassGlyph.PRIVACY))
        assertTrue(glyphs.contains(com.example.ui.components.LiquidGlassGlyph.SECURITY))
        assertTrue(glyphs.contains(com.example.ui.components.LiquidGlassGlyph.BLUETOOTH))
        assertTrue(glyphs.contains(com.example.ui.components.LiquidGlassGlyph.WIFI))
        assertTrue(glyphs.contains(com.example.ui.components.LiquidGlassGlyph.BATTERY))
        assertTrue(glyphs.contains(com.example.ui.components.LiquidGlassGlyph.DOWNLOAD))
        assertTrue(glyphs.contains(com.example.ui.components.LiquidGlassGlyph.UPLOAD))
        assertTrue(glyphs.contains(com.example.ui.components.LiquidGlassGlyph.SEND))
        assertTrue(glyphs.contains(com.example.ui.components.LiquidGlassGlyph.ATTACHMENTS))

        val actions = com.example.device.QuickAppAction.entries
        assertTrue(actions.contains(com.example.device.QuickAppAction.GALLERY))
        assertTrue(actions.contains(com.example.device.QuickAppAction.MUSIC))
        assertTrue(actions.contains(com.example.device.QuickAppAction.FILES))
    }

    @Test
    fun `docx export produces valid OOXML zip archive with escaped XML`() {
        val bytes = com.example.superagent.DocumentExportHelper.buildDocxBytes(
            title = "AI & Future <2026>",
            body = "First line.\nSecond <escaped> line & more."
        )
        assertTrue(bytes.size > 200)
        // ZIP magic bytes PK\x03\x04
        assertEquals(0x50.toByte(), bytes[0])
        assertEquals(0x4B.toByte(), bytes[1])

        val entries = mutableMapOf<String, String>()
        java.util.zip.ZipInputStream(java.io.ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                entry = zis.nextEntry
            }
        }
        assertTrue(entries.containsKey("[Content_Types].xml"))
        assertTrue(entries.containsKey("_rels/.rels"))
        assertTrue(entries.containsKey("word/document.xml"))
        val docXml = entries["word/document.xml"].orEmpty()
        assertTrue(docXml.contains("AI &amp; Future &lt;2026&gt;"))
        assertTrue(docXml.contains("Second &lt;escaped&gt; line &amp; more."))
    }

    @Test
    fun `srt subtitle builder generates sequential timestamps`() {
        val scenes = listOf(
            com.example.ai.ReelScene(1, 3, "Intro", "नमस्ते दोस्तों", "wide"),
            com.example.ai.ReelScene(2, 4, "Tip 1", "AI का स्मार्ट उपयोग", "close")
        )
        val srt = com.example.superagent.DocumentExportHelper.buildSrtContent(scenes)
        assertTrue(srt.contains("00:00:00,000 --> 00:00:03,000"))
        assertTrue(srt.contains("00:00:03,000 --> 00:00:07,000"))
        assertTrue(srt.contains("नमस्ते दोस्तों"))
        assertTrue(srt.contains("AI का स्मार्ट उपयोग"))
    }

    @Test
    fun `website html bundler and zip export include all assets`() {
        val bundled = com.example.superagent.DocumentExportHelper.buildBundledHtml(
            projectName = "Demo Site",
            html = "<h1>Hello</h1>",
            css = "h1{color:cyan;}",
            js = "console.log('ok');"
        )
        assertTrue(bundled.contains("<!DOCTYPE html>"))
        assertTrue(bundled.contains("h1{color:cyan;}"))
        assertTrue(bundled.contains("console.log('ok');"))

        val zipBytes = com.example.superagent.DocumentExportHelper.buildWebsiteZipBytes(
            projectName = "Demo Site",
            html = "<h1>Hello</h1>",
            css = "body{}",
            js = ""
        )
        val names = mutableSetOf<String>()
        java.util.zip.ZipInputStream(java.io.ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                names.add(entry.name)
                entry = zis.nextEntry
            }
        }
        assertTrue(names.contains("index.html"))
        assertTrue(names.contains("styles.css"))
        assertTrue(names.contains("script.js"))
        assertTrue(names.contains("README.md"))
    }

    @Test
    fun `super agent voice commands route Hindi and English intents accurately`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val launcher = QuickActionLauncher(context)

        val cases = listOf(
            "Create a Reel about AI" to "STUDIO_VIDEO",
            "रील बनाओ टेक पर" to "STUDIO_VIDEO",
            "Book a train ticket to Delhi" to "TRAVEL",
            "ट्रेन टिकट बुक करो" to "TRAVEL",
            "Order food biryani" to "FOOD",
            "खाना ऑर्डर करो" to "FOOD",
            "Create a website for bakery" to "WEBSITE",
            "वेबसाइट बनाओ" to "WEBSITE",
            "Write an article on EV cars" to "WRITING",
            "लेख लिखो AI पर" to "WRITING",
            "Post my approved video" to "SOCIAL",
            "Play a song Arijit Singh" to "MUSIC",
            "Send a WhatsApp message" to "ACCOUNTS_WABI",
            "Translate a video to Hindi" to "STUDIO_VIDEO"
        )
        cases.forEach { (cmd, expectedKey) ->
            val res = launcher.tryHandleDirectCommand(cmd, JarvisLanguage.HINDI, "सर")
            assertTrue("Expected OpenSuperAgent for '$cmd', got $res", res is DirectCommandResult.OpenSuperAgent)
            assertEquals(expectedKey, (res as DirectCommandResult.OpenSuperAgent).moduleKey)
        }
    }

    @Test
    fun `super agent account seed covers all 8 services and classifies AI modes`() {
        val accounts = com.example.superagent.defaultAccountSeed()
        val keys = accounts.map { it.serviceKey }.toSet()
        assertEquals(8, accounts.size)
        assertTrue(keys.containsAll(setOf("google", "facebook", "instagram", "youtube", "whatsapp", "music", "travel", "food")))

        assertEquals(
            com.example.ui.superagent.AiModeCategory.ONLINE,
            com.example.ui.superagent.classifyAiMode(ChatProvider.FIREBASE_FREE)
        )
        assertEquals(
            com.example.ui.superagent.AiModeCategory.OPEN_SOURCE,
            com.example.ui.superagent.classifyAiMode(ChatProvider.GROQ_FREE)
        )
        assertEquals(
            com.example.ui.superagent.AiModeCategory.OPEN_SOURCE,
            com.example.ui.superagent.classifyAiMode(ChatProvider.OPENROUTER_FREE)
        )

        val pack = com.example.superagent.SuperAgentAiPrompts.parseSocialPack("not json", "Fallback Topic")
        assertEquals("Fallback Topic", pack.title)
        assertTrue(pack.hashtags.isNotBlank())
    }

    @Test
    fun `firebase config resources match google services json and bootstrap never crashes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val inspected = com.example.firebase.FirebaseBootstrap.inspectConfigResources(context)
        assertTrue("Expected google_app_id resource", inspected.hasGoogleAppId)
        assertTrue("Expected google_api_key resource", inspected.hasGoogleApiKey)
        assertTrue("Expected project_id resource", inspected.hasProjectId)
        assertEquals("gen-lang-client-0026510301", inspected.projectId)
        assertTrue("Expected recaptcha_site_key resource", inspected.hasRecaptchaSiteKey)

        val report = com.example.firebase.FirebaseBootstrap.initializeSafely(context, null)
        assertTrue(
            "Expected READY/NOT_CONFIGURED/FAILED, got ${report.state}",
            report.state != com.example.firebase.FirebaseInitState.INITIALIZING
        )
    }

    @Test
    fun `missing google services json runs gracefully in optional mode and falls back to free rest providers`() {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val hiddenKeys = setOf(
            "google_app_id",
            "google_api_key",
            "project_id",
            "google_storage_bucket",
            "recaptcha_site_key"
        )
        @Suppress("DEPRECATION")
        val noFirebaseResources = object : android.content.res.Resources(
            base.resources.assets,
            base.resources.displayMetrics,
            base.resources.configuration
        ) {
            override fun getIdentifier(name: String?, defType: String?, defPackage: String?): Int {
                return if (name in hiddenKeys) 0 else super.getIdentifier(name, defType, defPackage)
            }
        }
        val noConfigCtx = object : android.content.ContextWrapper(base) {
            override fun getResources(): android.content.res.Resources = noFirebaseResources
            override fun getApplicationContext(): Context = this
        }

        try {
            // Ensure toggle is enabled first so we actually test missing-config handling
            com.example.firebase.FirebaseBootstrap.setOptionalEnabled(noConfigCtx, true)
            val report = com.example.firebase.FirebaseBootstrap.initializeSafely(noConfigCtx, null)
            assertEquals(com.example.firebase.FirebaseInitState.NOT_CONFIGURED, report.state)
            assertFalse(report.hasCoreResources)
            assertFalse(report.isReady)
            assertNull("Missing optional config must not surface an error banner detail", report.errorDetail)

            // Guarded call must throw calm typed FirebaseNotConfiguredException instead of raw crash
            var caughtOptional: com.example.firebase.FirebaseNotConfiguredException? = null
            try {
                com.example.firebase.FirebaseBootstrap.requireReadyApp()
            } catch (e: com.example.firebase.FirebaseNotConfiguredException) {
                caughtOptional = e
            }
            assertNotNull(caughtOptional)
            assertTrue(caughtOptional!!.message.contains("optional", ignoreCase = true))

            // Seamless free fallback ordering when Firebase is absent
            assertEquals(
                ChatProvider.GEMINI_REST_KEY,
                com.example.firebase.FirebaseBootstrap.resolveEffectiveChatProvider(
                    ProviderSettings(chatProvider = ChatProvider.FIREBASE_FREE, geminiApiKey = "AIzaTest")
                )
            )
            assertEquals(
                ChatProvider.GROQ_FREE,
                com.example.firebase.FirebaseBootstrap.resolveEffectiveChatProvider(
                    ProviderSettings(chatProvider = ChatProvider.FIREBASE_FREE, groqApiKey = "gsk_test")
                )
            )
            assertEquals(
                ChatProvider.OPENROUTER_FREE,
                com.example.firebase.FirebaseBootstrap.resolveEffectiveChatProvider(
                    ProviderSettings(chatProvider = ChatProvider.FIREBASE_FREE, openRouterApiKey = "sk-or-test")
                )
            )
            assertEquals(
                ChatProvider.MUSE_AI_AGENT,
                com.example.firebase.FirebaseBootstrap.resolveEffectiveChatProvider(
                    ProviderSettings(chatProvider = ChatProvider.FIREBASE_FREE, museApiKey = "muse_test")
                )
            )
            assertEquals(
                ChatProvider.FIREBASE_FREE,
                com.example.firebase.FirebaseBootstrap.resolveEffectiveChatProvider(
                    ProviderSettings(chatProvider = ChatProvider.FIREBASE_FREE)
                )
            )

            // User toggle OFF switches cleanly to DISABLED_BY_USER with zero errorDetail
            val disabled = com.example.firebase.FirebaseBootstrap.setOptionalEnabled(noConfigCtx, false)
            assertEquals(com.example.firebase.FirebaseInitState.DISABLED_BY_USER, disabled.state)
            assertNull(disabled.errorDetail)
        } finally {
            // Restore clean singleton state for other tests
            com.example.firebase.FirebaseBootstrap.setOptionalEnabled(base, true)
        }
    }

    @Test
    fun `quota error mapper clearly explains optional firebase mode in Hindi and English`() {
        val rawEx = IllegalStateException("Default FirebaseApp is not initialized in this process com.aistudio.jarvis.kvnxqr.")
        val enMsg = QuotaErrorMapper.formatFriendlyMessage(rawEx, "Gemini Free", JarvisLanguage.ENGLISH)
        val hiMsg = QuotaErrorMapper.formatFriendlyMessage(rawEx, "Gemini Free", JarvisLanguage.HINDI)
        assertTrue(enMsg.contains("google-services.json", ignoreCase = true))
        assertTrue(enMsg.contains("com.aistudio.jarvis.kvnxqr"))
        assertTrue(hiMsg.contains("google-services.json"))

        val typedEx = com.example.firebase.FirebaseNotConfiguredException(
            "Optional mode",
            com.example.firebase.FirebaseHealthReport(state = com.example.firebase.FirebaseInitState.NOT_CONFIGURED)
        )
        val typedEn = QuotaErrorMapper.formatFriendlyMessage(typedEx, "Gemini Free", JarvisLanguage.ENGLISH)
        assertTrue(typedEn.contains("Optional Firebase", ignoreCase = true))
        assertTrue(typedEn.contains("Groq", ignoreCase = true))
    }
}

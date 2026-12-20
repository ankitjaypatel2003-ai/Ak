package com.example.superagent

import com.example.data.JarvisLanguage
import org.json.JSONObject

data class GeneratedSocialPack(
    val title: String,
    val hook: String,
    val caption: String,
    val hashtags: String,
    val calendarIdeas: String
)

data class GeneratedWebsiteBundle(
    val name: String,
    val html: String,
    val css: String,
    val js: String
)

/**
 * Pure prompt builders and defensive response parsers for AI 360 Super Agent modules.
 */
object SuperAgentAiPrompts {

    fun socialPackPrompt(platform: String, topic: String, language: JarvisLanguage): String {
        val lang = if (language == JarvisLanguage.HINDI) {
            "Write title, hook, caption, and 5-day calendar ideas in crisp modern Hindi (Devanagari). Keep hashtags in English."
        } else {
            "Write all fields in crisp, high-retention English tailored for $platform."
        }
        return """
            Return ONLY valid JSON with no markdown fences:
            {"title":"short title","hook":"2-second opening hook","caption":"engaging post caption + CTA","hashtags":"#tag1 #tag2 #tag3 #tag4 #tag5","calendarIdeas":"Day 1: ...\nDay 2: ...\nDay 3: ...\nDay 4: ...\nDay 5: ..."}
            Platform: $platform
            Topic: "$topic"
            $lang
        """.trimIndent()
    }

    fun parseSocialPack(raw: String, fallbackTopic: String): GeneratedSocialPack {
        return try {
            val jsonText = extractJsonBlock(raw)
            val obj = JSONObject(jsonText)
            GeneratedSocialPack(
                title = obj.optString("title", fallbackTopic).ifBlank { fallbackTopic },
                hook = obj.optString("hook", ""),
                caption = obj.optString("caption", raw.trim()),
                hashtags = obj.optString("hashtags", "#AI #Creator #Reels"),
                calendarIdeas = obj.optString("calendarIdeas", "")
            )
        } catch (_: Exception) {
            GeneratedSocialPack(
                title = fallbackTopic,
                hook = "",
                caption = raw.trim(),
                hashtags = "#Creator #Content #AI360",
                calendarIdeas = ""
            )
        }
    }

    fun writingPrompt(docType: String, topic: String, tone: String, language: JarvisLanguage): String {
        val lang = if (language == JarvisLanguage.HINDI) {
            "Write in natural, polished Hindi (Devanagari script)."
        } else {
            "Write in polished, clear, engaging English."
        }
        val formatGuide = when (docType.uppercase()) {
            "ARTICLE" -> "Write a well-structured article with a headline, introduction, 3 subheadings, and conclusion."
            "BLOG" -> "Write an SEO-friendly blog post with hook, bullet takeaways, and call-to-action."
            "SCRIPT" -> "Write a ready-to-record video script with Hook, Body sections, Visual cues, and Outro CTA."
            "EMAIL" -> "Write a professional email with Subject line, greeting, concise body, and sign-off."
            "SEO" -> "Generate SEO Title, Meta Description, Focus Keywords, and 5 content FAQ ideas."
            "YOUTUBE_DESC" -> "Generate a YouTube Title, Description with timestamps placeholder, CTA, and 8 hashtags."
            else -> "Write crisp, ready-to-use copy."
        }
        return "$formatGuide\nTone: $tone\nTopic: \"$topic\"\n$lang\nDo not wrap output in code fences."
    }

    fun websiteBuilderPrompt(prompt: String): String = """
        Build a modern, mobile-first, responsive website based on this request: "$prompt".
        Return ONLY valid JSON with no markdown fences matching:
        {"name":"Site Name","html":"<main>...</main>","css":"body{...}","js":"// minimal interactive JS"}
        Rules:
        - Use clean semantic HTML inside body (no external CDN images required; use CSS gradients/SVG).
        - Make CSS responsive (works on 360px phones and desktops), sleek modern palette.
        - Keep JS safe, dependency-free, and focused on UI interactions (menu toggle, smooth scroll, modal, form validation feedback).
    """.trimIndent()

    fun parseWebsiteBundle(raw: String, fallbackName: String): GeneratedWebsiteBundle {
        return try {
            val obj = JSONObject(extractJsonBlock(raw))
            val name = obj.optString("name", fallbackName).ifBlank { fallbackName }
            val html = obj.optString("html", "").trim()
            val css = obj.optString("css", "").trim()
            val js = obj.optString("js", "").trim()
            if (html.isNotBlank()) {
                GeneratedWebsiteBundle(name, html, css, js)
            } else {
                fallbackWebsiteBundle(fallbackName, raw)
            }
        } catch (_: Exception) {
            fallbackWebsiteBundle(fallbackName, raw)
        }
    }

    fun fallbackWebsiteBundle(name: String, rawOrPrompt: String): GeneratedWebsiteBundle {
        val html = """
            <header class="hero">
              <div class="badge">JARVIS AI 360</div>
              <h1>${DocumentExportHelper.escapeXml(name)}</h1>
              <p>${DocumentExportHelper.escapeXml(rawOrPrompt.take(240))}</p>
              <button id="ctaBtn">Explore Now</button>
            </header>
            <section class="grid">
              <article class="card"><h3>Fast &amp; Responsive</h3><p>Mobile-first layout crafted for Android &amp; Desktop.</p></article>
              <article class="card"><h3>Clean Source</h3><p>Exported directly as HTML, CSS, and JS files.</p></article>
              <article class="card"><h3>Ready to Deploy</h3><p>Host free on Netlify Drop, Vercel, or GitHub Pages.</p></article>
            </section>
            <p id="status" class="status"></p>
        """.trimIndent()
        val css = """
            * { box-sizing: border-box; margin: 0; padding: 0; }
            body { font-family: system-ui, sans-serif; background: #050b18; color: #e6f8ff; padding: 24px 16px; }
            .hero { max-width: 720px; margin: 0 auto 24px; padding: 28px 20px; border-radius: 20px; background: linear-gradient(135deg, #0c1f3d, #1a1040); border: 1px solid #22d3ee55; text-align: center; }
            .badge { display: inline-block; padding: 4px 12px; border-radius: 99px; font-size: 12px; color: #22d3ee; background: #22d3ee22; margin-bottom: 12px; }
            h1 { font-size: 28px; margin-bottom: 10px; }
            p { color: #b7d2eb; line-height: 1.5; margin-bottom: 16px; }
            button { background: #00e5ff; color: #040914; border: none; border-radius: 12px; padding: 12px 24px; font-weight: 700; cursor: pointer; }
            .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 12px; max-width: 720px; margin: 0 auto; }
            .card { background: #0c1a30; border: 1px solid #8b5cf644; border-radius: 16px; padding: 18px; }
            .card h3 { color: #80f4ff; margin-bottom: 6px; }
            .status { text-align: center; color: #00f5d4; margin-top: 16px; min-height: 22px; }
        """.trimIndent()
        val js = """
            const btn = document.getElementById('ctaBtn');
            const status = document.getElementById('status');
            if (btn && status) {
              btn.addEventListener('click', () => {
                status.textContent = 'Website interaction verified!';
              });
            }
        """.trimIndent()
        return GeneratedWebsiteBundle(name, html, css, js)
    }

    fun smartReplyPrompt(contextMessage: String, language: JarvisLanguage): String {
        val lang = if (language == JarvisLanguage.HINDI) "in Hindi (Devanagari)" else "in English"
        return "Write 3 concise, polite, ready-to-send WhatsApp reply options $lang for this message (numbered 1, 2, 3):\n\"$contextMessage\""
    }

    fun translateSubtitleLinesPrompt(captions: List<String>, targetLanguage: String): String {
        val joined = captions.mapIndexed { i, line -> "${i + 1}. $line" }.joinToString("\n")
        return "Translate each subtitle line naturally into $targetLanguage while keeping it short for video captions. Keep numbering 1., 2., etc.:\n$joined"
    }

    private fun extractJsonBlock(raw: String): String {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        return if (start >= 0 && end > start) raw.substring(start, end + 1) else raw
    }
}

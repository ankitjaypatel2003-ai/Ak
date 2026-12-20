package com.example.superagent

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.ai.ReelScene
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Pure, dependency-free exporters for PDF, OOXML Word (.docx), HTML/ZIP websites, and .srt subtitles.
 * Saves cleanly to Downloads/JARVIS via MediaStore (API 29+) with zero broad storage permissions.
 */
object DocumentExportHelper {

    suspend fun exportPdf(
        context: Context,
        title: String,
        body: String
    ): Uri = withContext(Dispatchers.IO) {
        val safeName = sanitizeFileName(title, "jarvis_document")
        val bytes = buildPdfBytes(title, body)
        saveBytesToDownloads(context, "$safeName.pdf", "application/pdf", bytes)
    }

    suspend fun exportDocx(
        context: Context,
        title: String,
        body: String
    ): Uri = withContext(Dispatchers.IO) {
        val safeName = sanitizeFileName(title, "jarvis_document")
        val bytes = buildDocxBytes(title, body)
        saveBytesToDownloads(
            context,
            "$safeName.docx",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            bytes
        )
    }

    suspend fun exportSingleHtmlWebsite(
        context: Context,
        projectName: String,
        html: String,
        css: String,
        js: String
    ): Uri = withContext(Dispatchers.IO) {
        val safeName = sanitizeFileName(projectName, "jarvis_website")
        val bundled = buildBundledHtml(projectName, html, css, js)
        saveBytesToDownloads(
            context,
            "$safeName.html",
            "text/html",
            bundled.toByteArray(StandardCharsets.UTF_8)
        )
    }

    suspend fun exportWebsiteZip(
        context: Context,
        projectName: String,
        html: String,
        css: String,
        js: String
    ): Uri = withContext(Dispatchers.IO) {
        val safeName = sanitizeFileName(projectName, "jarvis_website")
        val bytes = buildWebsiteZipBytes(projectName, html, css, js)
        saveBytesToDownloads(context, "$safeName.zip", "application/zip", bytes)
    }

    suspend fun exportSrtSubtitles(
        context: Context,
        title: String,
        scenes: List<ReelScene>
    ): Uri = withContext(Dispatchers.IO) {
        val safeName = sanitizeFileName(title, "jarvis_subtitles")
        val srt = buildSrtContent(scenes)
        saveBytesToDownloads(context, "$safeName.srt", "application/x-subrip", srt.toByteArray(StandardCharsets.UTF_8))
    }

    fun shareDocumentUri(context: Context, uri: Uri, mimeType: String, title: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Share $title").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun sharePlainText(context: Context, title: String, text: String, targetPackage: String? = null): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, text)
                if (!targetPackage.isNullOrBlank()) {
                    setPackage(targetPackage)
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val finalIntent = if (targetPackage.isNullOrBlank()) {
                Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            } else intent
            context.startActivity(finalIntent)
            true
        } catch (_: Exception) {
            if (!targetPackage.isNullOrBlank()) {
                sharePlainText(context, title, text, targetPackage = null)
            } else {
                false
            }
        }
    }

    private fun saveBytesToDownloads(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): Uri {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/JARVIS")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Could not create MediaStore entry for $fileName")
            resolver.openOutputStream(uri)?.use { it.write(bytes) }
                ?: throw IllegalStateException("Could not write bytes to $uri")
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            return uri
        } else {
            val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "JARVIS")
            if (!dir.exists()) dir.mkdirs()
            val outFile = File(dir, fileName)
            FileOutputStream(outFile).use { it.write(bytes) }
            return Uri.fromFile(outFile)
        }
    }

    private fun buildPdfBytes(title: String, body: String): ByteArray {
        val pageWidth = 595 // A4 pt
        val pageHeight = 842
        val margin = 44
        val contentWidth = pageWidth - margin * 2

        val document = PdfDocument()
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0A1F38")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D2A3A")
            textSize = 12f
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6B7C93")
            textSize = 9f
        }

        val fullLayout = StaticLayout.Builder
            .obtain(body, 0, body.length, bodyPaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(4f, 1.15f)
            .build()

        var pageNumber = 1
        var lineIndex = 0
        val totalLines = fullLayout.lineCount.coerceAtLeast(1)

        while (lineIndex < totalLines) {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            val page = document.startPage(pageInfo)
            val canvas: Canvas = page.canvas
            var y = margin.toFloat()

            if (pageNumber == 1) {
                val titleLayout = StaticLayout.Builder
                    .obtain(title, 0, title.length, TextPaint(titlePaint), contentWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .build()
                canvas.save()
                canvas.translate(margin.toFloat(), y)
                titleLayout.draw(canvas)
                canvas.restore()
                y += titleLayout.height + 16f
                canvas.drawLine(margin.toFloat(), y - 6f, (pageWidth - margin).toFloat(), y - 6f, footerPaint)
            }

            val bottomLimit = (pageHeight - margin - 24).toFloat()
            val availableHeight = bottomLimit - y
            var drawnHeight = 0f

            while (lineIndex < totalLines) {
                val lineTop = fullLayout.getLineTop(lineIndex)
                val lineBottom = fullLayout.getLineBottom(lineIndex)
                val lineH = (lineBottom - lineTop).toFloat().coerceAtLeast(14f)
                if (drawnHeight > 0f && drawnHeight + lineH > availableHeight) break

                val start = fullLayout.getLineStart(lineIndex)
                val end = fullLayout.getLineEnd(lineIndex)
                val lineText = body.substring(start, end).trimEnd('\n')
                canvas.drawText(lineText, margin.toFloat(), y + drawnHeight + bodyPaint.textSize, bodyPaint)
                drawnHeight += lineH
                lineIndex++
            }

            canvas.drawText(
                "Generated by JARVIS AI 360 • Page $pageNumber",
                margin.toFloat(),
                (pageHeight - 20).toFloat(),
                footerPaint
            )
            document.finishPage(page)
            pageNumber++
        }

        val out = ByteArrayOutputStream()
        document.writeTo(out)
        document.close()
        return out.toByteArray()
    }

    /**
     * Generates a valid minimal OOXML Word (.docx) archive with zero external dependencies.
     */
    fun buildDocxBytes(title: String, body: String): ByteArray {
        val contentTypesXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
              <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
              <Default Extension="xml" ContentType="application/xml"/>
              <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
            </Types>
        """.trimIndent()

        val rootRelsXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
              <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
            </Relationships>
        """.trimIndent()

        val paragraphsXml = buildString {
            append("<w:p><w:pPr><w:jc w:val=\"left\"/></w:pPr><w:r><w:rPr><w:b/><w:sz w:val=\"32\"/></w:rPr><w:t>")
            append(escapeXml(title))
            append("</w:t></w:r></w:p>")
            body.lines().forEach { line ->
                if (line.isBlank()) {
                    append("<w:p/>")
                } else {
                    append("<w:p><w:r><w:rPr><w:sz w:val=\"22\"/></w:rPr><w:t xml:space=\"preserve\">")
                    append(escapeXml(line))
                    append("</w:t></w:r></w:p>")
                }
            }
        }

        val documentXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:body>
                $paragraphsXml
                <w:sectPr/>
              </w:body>
            </w:document>
        """.trimIndent()

        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zos ->
            writeZipText(zos, "[Content_Types].xml", contentTypesXml)
            writeZipText(zos, "_rels/.rels", rootRelsXml)
            writeZipText(zos, "word/document.xml", documentXml)
        }
        return out.toByteArray()
    }

    fun buildBundledHtml(projectName: String, html: String, css: String, js: String): String {
        val trimmedHtml = html.trim()
        val hasFullDoc = trimmedHtml.contains("<html", ignoreCase = true)
        return if (hasFullDoc) {
            var doc = trimmedHtml
            if (css.isNotBlank() && !doc.contains(css.take(24))) {
                val styleBlock = "<style>\n$css\n</style>\n"
                doc = if (doc.contains("</head>", ignoreCase = true)) {
                    doc.replaceFirst(Regex("</head>", RegexOption.IGNORE_CASE), "$styleBlock</head>")
                } else {
                    "$styleBlock$doc"
                }
            }
            if (js.isNotBlank() && !doc.contains(js.take(24))) {
                val scriptBlock = "<script>\n$js\n</script>\n"
                doc = if (doc.contains("</body>", ignoreCase = true)) {
                    doc.replaceFirst(Regex("</body>", RegexOption.IGNORE_CASE), "$scriptBlock</body>")
                } else {
                    "$doc\n$scriptBlock"
                }
            }
            doc
        } else {
            """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8">
              <meta name="viewport" content="width=device-width, initial-scale=1.0">
              <title>${escapeXml(projectName)}</title>
              <style>
            $css
              </style>
            </head>
            <body>
            $trimmedHtml
              <script>
            $js
              </script>
            </body>
            </html>
            """.trimIndent()
        }
    }

    fun buildWebsiteZipBytes(projectName: String, html: String, css: String, js: String): ByteArray {
        val indexHtml = """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8">
              <meta name="viewport" content="width=device-width, initial-scale=1.0">
              <title>${escapeXml(projectName)}</title>
              <link rel="stylesheet" href="styles.css">
            </head>
            <body>
            ${html.trim()}
              <script src="script.js"></script>
            </body>
            </html>
        """.trimIndent()

        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zos ->
            writeZipText(zos, "index.html", indexHtml)
            writeZipText(zos, "styles.css", css)
            writeZipText(zos, "script.js", js)
            writeZipText(
                zos,
                "README.md",
                "# $projectName\n\nGenerated by JARVIS AI 360 Website Builder.\n\nDeploy free on Netlify Drop, Vercel, or GitHub Pages.\n"
            )
        }
        return out.toByteArray()
    }

    fun buildSrtContent(scenes: List<ReelScene>): String {
        var cursorSec = 0
        return buildString {
            scenes.forEachIndexed { idx, scene ->
                val startSec = cursorSec
                val endSec = cursorSec + scene.durationSec.coerceAtLeast(1)
                cursorSec = endSec
                val text = scene.voiceover.ifBlank { scene.caption }.trim()
                append(idx + 1).append('\n')
                append("${formatSrtTime(startSec)} --> ${formatSrtTime(endSec)}\n")
                append(text.ifBlank { "Scene ${idx + 1}" }).append("\n\n")
            }
        }
    }

    private fun formatSrtTime(totalSeconds: Int): String {
        val h = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        val s = totalSeconds % 60
        return String.format(Locale.US, "%02d:%02d:%02d,000", h, m, s)
    }

    private fun writeZipText(zos: ZipOutputStream, entryName: String, content: String) {
        val entry = ZipEntry(entryName)
        zos.putNextEntry(entry)
        zos.write(content.toByteArray(StandardCharsets.UTF_8))
        zos.closeEntry()
    }

    fun escapeXml(input: String): String = buildString(input.length + 16) {
        input.forEach { ch ->
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> append(ch)
            }
        }
    }

    fun sanitizeFileName(raw: String, fallback: String): String {
        val cleaned = raw.trim()
            .replace(Regex("[^a-zA-Z0-9\\u0900-\\u097F_-]+"), "_")
            .trim('_')
            .take(40)
        return cleaned.ifBlank { fallback }
    }
}

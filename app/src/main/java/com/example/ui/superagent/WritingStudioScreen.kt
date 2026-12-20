package com.example.ui.superagent

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.JarvisLanguage
import com.example.data.ProviderSettings
import com.example.ui.components.LiquidGlassGlyph
import com.example.ui.components.LiquidGlassIcon
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassTone
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.DimHudLine
import com.example.ui.theme.GlassViolet
import com.example.ui.theme.HudSurface
import com.example.ui.theme.HudSurfaceElevated
import com.example.ui.theme.ListeningEmerald
import com.example.ui.theme.ObsidianVoid

private val WRITING_TYPES = listOf(
    "ARTICLE" to "Article",
    "BLOG" to "Blog",
    "SCRIPT" to "Script",
    "EMAIL" to "Email",
    "SEO" to "SEO",
    "YOUTUBE_DESC" to "YT Desc"
)

@Composable
fun WritingStudioScreen(
    state: SuperAgentUiState,
    superVm: SuperAgentViewModel,
    language: JarvisLanguage,
    providerSettings: ProviderSettings,
    onSpeakText: (String) -> Unit
) {
    val isHindi = language == JarvisLanguage.HINDI
    var docType by remember { mutableStateOf("ARTICLE") }
    var topic by remember { mutableStateOf(state.pendingRoutePrefill) }
    var tone by remember { mutableStateOf("Professional") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Type selector
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(WRITING_TYPES) { (code, label) ->
                SuperAgentChip(
                    label = label,
                    selected = docType == code,
                    accent = ArcCyan,
                    onClick = { docType = code }
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = HudSurface.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    placeholder = { Text(if (isHindi) "लेख / ब्लॉग / स्क्रिप्ट का विषय..." else "Topic for article, blog, script, or email...") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ArcCyan, unfocusedBorderColor = DimHudLine),
                    modifier = Modifier.fillMaxWidth().testTag("writing_topic_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Professional", "Viral", "Simple").forEach { t ->
                        SuperAgentChip(label = t, selected = tone == t, accent = GlassViolet, onClick = { tone = t }, modifier = Modifier.weight(1f))
                    }
                }
                Button(
                    onClick = { superVm.generateWriting(docType, topic, tone, language, providerSettings) },
                    enabled = topic.isNotBlank() && !state.isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("writing_generate_button")
                ) {
                    LiquidGlassIcon(LiquidGlassGlyph.EDIT_NOTE, null, size = 18.dp, tone = LiquidGlassTone.ICE, showLens = false)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isHindi) "AI से लिखवाएँ" else "Generate with AI")
                }
            }
        }

        // Editor + Export Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = HudSurface,
            border = BorderStroke(1.dp, GlassViolet.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (isHindi) "एडिटर व एक्सपोर्ट (PDF / DOCX)" else "Editor & Export (PDF / DOCX)", style = MaterialTheme.typography.titleSmall, color = ArcCyan, modifier = Modifier.weight(1f))
                    LiquidGlassIconButton(
                        glyph = LiquidGlassGlyph.VOLUME_UP,
                        contentDescription = "Read draft aloud",
                        onClick = { if (state.activeDraftBody.isNotBlank()) onSpeakText(state.activeDraftBody) },
                        lensSize = 36.dp,
                        tone = LiquidGlassTone.CYAN
                    )
                }
                OutlinedTextField(
                    value = state.activeDraftTitle,
                    onValueChange = { superVm.updateDraft(it, state.activeDraftBody) },
                    label = { Text(if (isHindi) "शीर्षक" else "Title") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ArcCyan, unfocusedBorderColor = DimHudLine),
                    modifier = Modifier.fillMaxWidth().testTag("writing_title_input")
                )
                OutlinedTextField(
                    value = state.activeDraftBody,
                    onValueChange = { superVm.updateDraft(state.activeDraftTitle, it) },
                    label = { Text(if (isHindi) "कंटेंट" else "Document content") },
                    minLines = 6,
                    maxLines = 14,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ArcCyan, unfocusedBorderColor = DimHudLine),
                    modifier = Modifier.fillMaxWidth().testTag("writing_body_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { superVm.exportDraftPdf(shareAfter = false) },
                        enabled = state.activeDraftBody.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = GlassViolet, contentColor = ObsidianVoid),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("export_pdf_button")
                    ) { Text("PDF", maxLines = 1) }
                    Button(
                        onClick = { superVm.exportDraftDocx(shareAfter = false) },
                        enabled = state.activeDraftBody.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = ListeningEmerald, contentColor = ObsidianVoid),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("export_docx_button")
                    ) { Text("DOCX", maxLines = 1) }
                    OutlinedButton(
                        onClick = superVm::shareDraftText,
                        enabled = state.activeDraftBody.isNotBlank(),
                        border = BorderStroke(1.dp, ArcCyan),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("writing_share_button")
                    ) { Text(if (isHindi) "शेयर" else "Share", color = ArcCyan, maxLines = 1) }
                }
                OutlinedButton(
                    onClick = { superVm.saveCurrentDraft(docType, language) },
                    enabled = state.activeDraftBody.isNotBlank(),
                    border = BorderStroke(1.dp, DimHudLine),
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                ) { Text(if (isHindi) "लाइब्रेरी में सेव करें" else "Save Copy to Library", color = MaterialTheme.colorScheme.onSurface) }
            }
        }

        // Saved Library
        Text(if (isHindi) "सेव किए गए डॉक्यूमेंट्स" else "Saved Library", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        state.writingDocs.forEach { doc ->
            Surface(
                onClick = { superVm.loadWritingDoc(doc) },
                shape = RoundedCornerShape(12.dp),
                color = HudSurfaceElevated,
                border = BorderStroke(1.dp, DimHudLine),
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidGlassIcon(LiquidGlassGlyph.FILES, null, size = 24.dp, tone = LiquidGlassTone.CYAN, showLens = false)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(doc.title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                        Text("${doc.docType} • ${doc.languageCode.uppercase()}", style = MaterialTheme.typography.labelSmall, color = ArcCyan)
                    }
                    LiquidGlassIconButton(
                        glyph = LiquidGlassGlyph.DELETE,
                        contentDescription = "Delete document",
                        onClick = {
                            superVm.requestConfirmation(
                                PendingConfirmationAction(
                                    title = if (isHindi) "डॉक्यूमेंट हटाएँ?" else "Delete Document?",
                                    summary = doc.title,
                                    confirmLabel = if (isHindi) "हटाएँ" else "Delete",
                                    isDestructive = true,
                                    onConfirm = { superVm.deleteWritingDoc(doc) }
                                )
                            )
                        },
                        lensSize = 32.dp,
                        tone = LiquidGlassTone.CORAL
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

package com.example.ui.superagent

import android.annotation.SuppressLint
import android.webkit.WebView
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.ProviderSettings
import com.example.superagent.DocumentExportHelper
import com.example.ui.components.LiquidGlassGlyph
import com.example.ui.components.LiquidGlassIcon
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassTone
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.DimHudLine
import com.example.ui.theme.GlassViolet
import com.example.ui.theme.HudSurface
import com.example.ui.theme.HudSurfaceElevated
import com.example.ui.theme.ListeningEmerald
import com.example.ui.theme.ObsidianVoid

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebsiteBuilderScreen(
    state: SuperAgentUiState,
    superVm: SuperAgentViewModel,
    isHindi: Boolean,
    providerSettings: ProviderSettings
) {
    var prompt by remember { mutableStateOf(state.pendingRoutePrefill) }
    var activeTab by remember { mutableIntStateOf(0) } // 0=Preview, 1=HTML, 2=CSS, 3=JS
    var enablePreviewJs by remember { mutableStateOf(false) }

    val project = state.activeWebProject

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = HudSurface.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    placeholder = {
                        Text(if (isHindi) "वेबसाइट का विवरण (उदा. Portfolio या Café site)..." else "Describe your site (e.g., creator portfolio, café landing page)...")
                    },
                    minLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ArcCyan, unfocusedBorderColor = DimHudLine),
                    modifier = Modifier.fillMaxWidth().testTag("website_prompt_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { superVm.generateWebsite(prompt, providerSettings) },
                        enabled = prompt.isNotBlank() && !state.isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = ObsidianVoid),
                        modifier = Modifier.weight(1.4f).height(48.dp).testTag("website_generate_button")
                    ) {
                        LiquidGlassIcon(LiquidGlassGlyph.ONLINE_AI, null, size = 18.dp, tone = LiquidGlassTone.ICE, showLens = false)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isHindi) "AI से बनाएँ" else "Generate Site", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { superVm.createStarterWebsite(prompt.ifBlank { "My AI Site" }) },
                        border = BorderStroke(1.dp, GlassViolet),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("website_starter_button")
                    ) {
                        Text(if (isHindi) "टेम्पलेट" else "Starter", color = GlassViolet, maxLines = 1)
                    }
                }
            }
        }

        if (project != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("Preview", "HTML", "CSS", "JS").forEachIndexed { idx, label ->
                    SuperAgentChip(
                        label = label,
                        selected = activeTab == idx,
                        accent = if (idx == 0) ListeningEmerald else ArcCyan,
                        onClick = { activeTab = idx },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (activeTab == 0) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = HudSurface,
                    border = BorderStroke(1.dp, ListeningEmerald.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (isHindi) "सैंडबॉक्स्ड लाइव प्रीव्यू" else "Sandboxed Live Preview",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ListeningEmerald
                                )
                                Text(
                                    if (enablePreviewJs) "JS ON (local only, file access blocked)"
                                    else "JS OFF by default for safety",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (enablePreviewJs) AlertCoral else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = enablePreviewJs, onCheckedChange = { enablePreviewJs = it })
                        }

                        val bundledHtml = remember(project.name, project.html, project.css, project.js) {
                            DocumentExportHelper.buildBundledHtml(project.name, project.html, project.css, project.js)
                        }
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.allowFileAccess = false
                                    settings.allowContentAccess = false
                                    settings.javaScriptEnabled = enablePreviewJs
                                    settings.loadWithOverviewMode = true
                                    settings.useWideViewPort = true
                                    loadDataWithBaseURL(null, bundledHtml, "text/html", "UTF-8", null)
                                }
                            },
                            update = { wv ->
                                wv.settings.allowFileAccess = false
                                wv.settings.allowContentAccess = false
                                wv.settings.javaScriptEnabled = enablePreviewJs
                                wv.loadDataWithBaseURL(null, bundledHtml, "text/html", "UTF-8", null)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(300.dp)
                        )
                    }
                }
            } else {
                val (label, value) = when (activeTab) {
                    1 -> "HTML" to project.html
                    2 -> "CSS" to project.css
                    else -> "JS" to project.js
                }
                OutlinedTextField(
                    value = value,
                    onValueChange = { next ->
                        when (activeTab) {
                            1 -> superVm.updateActiveWebsite(next, project.css, project.js)
                            2 -> superVm.updateActiveWebsite(project.html, next, project.js)
                            else -> superVm.updateActiveWebsite(project.html, project.css, next)
                        }
                    },
                    label = { Text("$label Source") },
                    minLines = 10,
                    maxLines = 18,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ArcCyan, unfocusedBorderColor = DimHudLine),
                    modifier = Modifier.fillMaxWidth().testTag("web_code_editor_${label.lowercase()}")
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = superVm::exportWebsiteHtml,
                    colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = ObsidianVoid),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("web_export_html")
                ) { Text(".HTML", maxLines = 1) }
                Button(
                    onClick = superVm::exportWebsiteZip,
                    colors = ButtonDefaults.buttonColors(containerColor = GlassViolet, contentColor = ObsidianVoid),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("web_export_zip")
                ) { Text(".ZIP", maxLines = 1) }
                OutlinedButton(
                    onClick = superVm::saveActiveWebsite,
                    border = BorderStroke(1.dp, ListeningEmerald),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                ) { Text(if (isHindi) "सेव" else "Save", color = ListeningEmerald, maxLines = 1) }
            }

            // Free Deploy links
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("Netlify" to "https://app.netlify.com/drop", "Vercel" to "https://vercel.com/new", "GitHub" to "https://pages.github.com/").forEach { (name, url) ->
                    OutlinedButton(
                        onClick = { superVm.intents.openOfficialPortal(url) },
                        border = BorderStroke(1.dp, DimHudLine),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                    ) { Text(name, style = MaterialTheme.typography.labelSmall, color = ArcCyan, maxLines = 1) }
                }
            }
        }

        // Saved projects list
        if (state.webProjects.isNotEmpty()) {
            Text(if (isHindi) "सेव प्रोजेक्ट्स" else "Saved Websites", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            state.webProjects.forEach { wp ->
                Surface(
                    onClick = { superVm.selectWebProject(wp) },
                    shape = RoundedCornerShape(12.dp),
                    color = HudSurfaceElevated,
                    border = BorderStroke(1.dp, if (project?.id == wp.id) ArcCyan else DimHudLine),
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiquidGlassIcon(LiquidGlassGlyph.ONLINE_AI, null, size = 24.dp, tone = LiquidGlassTone.CYAN, showLens = false)
                        Text(wp.name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f), maxLines = 1)
                        LiquidGlassIconButton(
                            glyph = LiquidGlassGlyph.DELETE,
                            contentDescription = "Delete website",
                            onClick = {
                                superVm.requestConfirmation(
                                    PendingConfirmationAction(
                                        title = if (isHindi) "वेबसाइट हटाएँ?" else "Delete Website?",
                                        summary = wp.name,
                                        confirmLabel = if (isHindi) "हटाएँ" else "Delete",
                                        isDestructive = true,
                                        onConfirm = { superVm.deleteWebProject(wp) }
                                    )
                                )
                            },
                            lensSize = 32.dp,
                            tone = LiquidGlassTone.CORAL
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

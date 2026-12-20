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
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.DimHudLine
import com.example.ui.theme.GlassViolet
import com.example.ui.theme.HudSurface
import com.example.ui.theme.HudSurfaceElevated
import com.example.ui.theme.ListeningEmerald
import com.example.ui.theme.ObsidianVoid

@Composable
fun SocialAutomationScreen(
    state: SuperAgentUiState,
    superVm: SuperAgentViewModel,
    language: JarvisLanguage,
    providerSettings: ProviderSettings
) {
    val isHindi = language == JarvisLanguage.HINDI
    var selectedPlatform by remember { mutableStateOf("INSTAGRAM") }
    var topic by remember { mutableStateOf(state.pendingRoutePrefill) }
    var scheduleText by remember { mutableStateOf("Tomorrow 7:00 PM") }

    val draftCount = state.socialPosts.count { it.status == "DRAFT" }
    val approvedCount = state.socialPosts.count { it.status == "APPROVED" || it.status == "SCHEDULED" }
    val publishedCount = state.socialPosts.count { it.status == "PUBLISHED" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Honest API / OAuth notice (no fake analytics!)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = HudSurface.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, GlassViolet.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                LiquidGlassIcon(LiquidGlassGlyph.INFO, null, size = 24.dp, tone = LiquidGlassTone.VIOLET)
                Text(
                    text = if (isHindi) {
                        "AI हुक, कैप्शन, हैशटैग और कंटेंट कैलेंडर तुरंत फ़्री बनते हैं। डायरेक्ट ऑटो-पब्लिशिंग और लाइव व्यूज़/सब्सक्राइबर एनालिटिक्स के लिए Meta Graph / YouTube OAuth बैकएंड आवश्यक है — अभी सुरक्षित शेयर शीट से पोस्ट तैयार होती है।"
                    } else {
                        "AI hooks, captions, hashtags & content calendars run free right now. Direct unattended auto-posting & live views/subscribers require Meta Graph / YouTube Data OAuth backend review — publishing currently uses your official app Share Sheet after approval."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Honest local posting stats (real DB counts only)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SocialStatBox(if (isHindi) "ड्राफ़्ट" else "Drafts", draftCount, ArcCyan, Modifier.weight(1f))
            SocialStatBox(if (isHindi) "मंज़ूर/शेड्यूल" else "Approved", approvedCount, GlassViolet, Modifier.weight(1f))
            SocialStatBox(if (isHindi) "शेयर हुए" else "Shared", publishedCount, ListeningEmerald, Modifier.weight(1f))
        }

        // Quick official app launchers
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { superVm.intents.openInstagram() },
                border = BorderStroke(1.dp, GlassViolet.copy(alpha = 0.6f)),
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("social_open_ig")
            ) { Text("Instagram", color = GlassViolet, maxLines = 1) }
            OutlinedButton(
                onClick = { superVm.intents.openFacebookPages() },
                border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.6f)),
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("social_open_fb")
            ) { Text("FB Pages", color = ArcCyan, maxLines = 1) }
            OutlinedButton(
                onClick = { superVm.intents.openYouTubeStudio() },
                border = BorderStroke(1.dp, AlertCoral.copy(alpha = 0.6f)),
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("social_open_yt")
            ) { Text("YT Studio", color = AlertCoral, maxLines = 1) }
        }

        // Generator card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = HudSurface.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (isHindi) "पोस्ट, रील कैप्शन व कैलेंडर बनाएँ" else "Generate Post Pack & 5-Day Calendar",
                    style = MaterialTheme.typography.titleSmall,
                    color = ArcCyan
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("INSTAGRAM", "YOUTUBE", "FACEBOOK").forEach { plat ->
                        SuperAgentChip(
                            label = plat.lowercase().replaceFirstChar { it.uppercase() },
                            selected = selectedPlatform == plat,
                            accent = when (plat) {
                                "INSTAGRAM" -> GlassViolet
                                "YOUTUBE" -> AlertCoral
                                else -> ArcCyan
                            },
                            onClick = { selectedPlatform = plat },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    placeholder = { Text(if (isHindi) "विषय (उदा. 5 AI टूल्स 2026)..." else "Topic (e.g., 5 AI productivity tips)...") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ArcCyan, unfocusedBorderColor = DimHudLine),
                    modifier = Modifier.fillMaxWidth().testTag("social_topic_input")
                )
                Button(
                    onClick = { superVm.generateSocialPack(selectedPlatform, topic, language, providerSettings) },
                    enabled = topic.isNotBlank() && !state.isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("social_generate_button")
                ) {
                    LiquidGlassIcon(LiquidGlassGlyph.HUB, null, size = 18.dp, tone = LiquidGlassTone.ICE, showLens = false)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isHindi) "हुक + कैप्शन + हैशटैग बनाएँ" else "Generate Hook, Caption & Calendar")
                }
            }
        }

        if (state.socialCalendarIdeas.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = HudSurfaceElevated,
                border = BorderStroke(1.dp, ListeningEmerald.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (isHindi) "5-दिन का कंटेंट कैलेंडर" else "5-Day Content Calendar Ideas", style = MaterialTheme.typography.labelLarge, color = ListeningEmerald)
                    Text(state.socialCalendarIdeas, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        Text(if (isHindi) "पोस्ट क्यू व इतिहास" else "Approval Queue & Posting History", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)

        if (state.socialPosts.isEmpty()) {
            Text(
                if (isHindi) "अभी कोई पोस्ट ड्राफ़्ट नहीं है।" else "No drafts yet. Generate your first social pack above.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            state.socialPosts.forEach { post ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = HudSurface,
                    border = BorderStroke(1.dp, if (post.status == "PUBLISHED") ListeningEmerald.copy(alpha = 0.5f) else DimHudLine),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("${post.platform} • ${post.status}", style = MaterialTheme.typography.labelSmall, color = ArcCyan, modifier = Modifier.weight(1f))
                            LiquidGlassIconButton(
                                glyph = LiquidGlassGlyph.DELETE,
                                contentDescription = "Delete post",
                                onClick = {
                                    superVm.requestConfirmation(
                                        PendingConfirmationAction(
                                            title = if (isHindi) "ड्राफ़्ट हटाएँ?" else "Delete Post Draft?",
                                            summary = post.title,
                                            confirmLabel = if (isHindi) "हटाएँ" else "Delete",
                                            isDestructive = true,
                                            onConfirm = { superVm.deleteSocialPost(post) }
                                        )
                                    )
                                },
                                lensSize = 32.dp,
                                tone = LiquidGlassTone.CORAL
                            )
                        }
                        Text(post.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        if (post.hook.isNotBlank()) {
                            Text("Hook: ${post.hook}", style = MaterialTheme.typography.bodySmall, color = GlassViolet)
                        }
                        Text(post.caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (post.hashtags.isNotBlank()) {
                            Text(post.hashtags, style = MaterialTheme.typography.labelSmall, color = ListeningEmerald)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            if (post.status == "DRAFT") {
                                OutlinedButton(
                                    onClick = { superVm.approveSocialPost(post) },
                                    border = BorderStroke(1.dp, ListeningEmerald),
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                                ) { Text(if (isHindi) "मंज़ूर" else "Approve", color = ListeningEmerald, maxLines = 1) }
                            }
                            OutlinedButton(
                                onClick = { superVm.scheduleSocialPost(post, scheduleText) },
                                border = BorderStroke(1.dp, GlassViolet),
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                            ) { Text(if (isHindi) "शेड्यूल" else "Schedule", color = GlassViolet, maxLines = 1) }
                            Button(
                                onClick = {
                                    superVm.requestConfirmation(
                                        PendingConfirmationAction(
                                            title = if (isHindi) "पब्लिश पुष्टि (${post.platform})" else "Confirm Share/Publish (${post.platform})",
                                            summary = "Ready to open ${post.platform} Share Sheet for \"${post.title}\". Nothing posts silently.",
                                            confirmLabel = if (isHindi) "शेयर खोलें" else "Open Share",
                                            onConfirm = { superVm.publishSocialPostWithShare(post) }
                                        )
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = ObsidianVoid),
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                            ) { Text(if (isHindi) "पोस्ट" else "Publish", maxLines = 1) }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun SocialStatBox(label: String, count: Int, accent: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = HudSurfaceElevated,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(count.toString(), style = MaterialTheme.typography.titleMedium, color = accent)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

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
fun AccountsCenterScreen(
    state: SuperAgentUiState,
    superVm: SuperAgentViewModel,
    language: JarvisLanguage,
    providerSettings: ProviderSettings,
    onOpenAgentsHub: () -> Unit
) {
    val isHindi = language == JarvisLanguage.HINDI
    var incomingMessage by remember { mutableStateOf("") }
    var waPhone by remember { mutableStateOf(providerSettings.wabiDefaultRecipient) }
    var waDraft by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = HudSurface.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, ListeningEmerald.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LiquidGlassIcon(LiquidGlassGlyph.PRIVACY, null, size = 24.dp, tone = LiquidGlassTone.EMERALD)
                Text(
                    text = if (isHindi) {
                        "शून्य पासवर्ड नीति: यह ऐप कभी पासवर्ड, OTP या प्राइवेट WhatsApp चैट नहीं पढ़ता या सेव करता। केवल आधिकारिक OAuth / पोर्टल / Keystore API Keys समर्थित हैं।"
                    } else {
                        "Zero-Password Policy: JARVIS never collects passwords, OTPs, or secretly reads private messages. Connections use official portals, share intents, or encrypted Keystore API keys."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Official WhatsApp Share + Smart Reply Assistant
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = HudSurface,
            border = BorderStroke(1.dp, ListeningEmerald.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassIcon(LiquidGlassGlyph.WABI_CHAT, null, size = 26.dp, tone = LiquidGlassTone.EMERALD)
                    Text(if (isHindi) "WhatsApp स्मार्ट रिप्लाई व सुरक्षित सेंड" else "WhatsApp Smart Reply & Safe Send", style = MaterialTheme.typography.titleSmall, color = ListeningEmerald)
                }
                OutlinedTextField(
                    value = incomingMessage,
                    onValueChange = { incomingMessage = it },
                    label = { Text(if (isHindi) "प्राप्त मैसेज पेस्ट करें (रिप्लाई सुझाव के लिए)" else "Paste message for smart reply ideas") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ListeningEmerald, unfocusedBorderColor = DimHudLine),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { superVm.generateSmartReplies(incomingMessage, language, providerSettings) },
                    enabled = incomingMessage.isNotBlank() && !state.isBusy,
                    border = BorderStroke(1.dp, ListeningEmerald),
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                ) { Text(if (isHindi) "3 स्मार्ट रिप्लाई बनाएँ" else "Generate 3 Smart Replies", color = ListeningEmerald) }

                if (state.smartRepliesText.isNotBlank()) {
                    Text(state.smartRepliesText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                }

                OutlinedTextField(
                    value = waPhone,
                    onValueChange = { waPhone = it },
                    label = { Text(if (isHindi) "फ़ोन (देश कोड सहित, वैकल्पिक)" else "Phone with country code (optional)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ArcCyan, unfocusedBorderColor = DimHudLine),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = waDraft,
                    onValueChange = { waDraft = it },
                    label = { Text(if (isHindi) "मैसेज ड्राफ़्ट" else "Message draft") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ArcCyan, unfocusedBorderColor = DimHudLine),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            superVm.requestConfirmation(
                                PendingConfirmationAction(
                                    title = if (isHindi) "WhatsApp भेजने की पुष्टि" else "Confirm WhatsApp Dispatch",
                                    summary = "Open official WhatsApp link for ${waPhone.ifBlank { "contact picker" }} with: \"$waDraft\"",
                                    confirmLabel = if (isHindi) "WhatsApp खोलें" else "Open WhatsApp",
                                    onConfirm = { superVm.intents.prepareWhatsAppShare(waPhone, waDraft) }
                                )
                            )
                        },
                        enabled = waDraft.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = ListeningEmerald, contentColor = ObsidianVoid),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("whatsapp_safe_send")
                    ) { Text(if (isHindi) "WhatsApp खोलें" else "Send via WA", maxLines = 1) }

                    OutlinedButton(
                        onClick = onOpenAgentsHub,
                        border = BorderStroke(1.dp, GlassViolet),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Wabi / Muse", color = GlassViolet, maxLines = 1) }
                }
            }
        }

        // All Account Cards
        Text(if (isHindi) "कनेक्टेड सेवाएँ" else "Connected Services & OAuth Status", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        state.accounts.forEach { acc ->
            val accent = if (acc.isConnected) ListeningEmerald else ArcCyan
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = HudSurfaceElevated,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidGlassIcon(
                        glyph = when (acc.serviceKey) {
                            "whatsapp" -> LiquidGlassGlyph.WABI_CHAT
                            "music" -> LiquidGlassGlyph.MUSIC
                            "travel" -> LiquidGlassGlyph.MAP
                            "food" -> LiquidGlassGlyph.TIPS
                            "youtube" -> LiquidGlassGlyph.PLAY
                            else -> LiquidGlassGlyph.PROFILE
                        },
                        contentDescription = acc.displayName,
                        size = 32.dp,
                        tone = if (acc.isConnected) LiquidGlassTone.EMERALD else LiquidGlassTone.CYAN
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(acc.displayName, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                        Text(acc.statusNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accent.copy(alpha = 0.14f),
                        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = if (acc.isConnected) "READY" else acc.authMode.substringBefore("_"),
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
fun AiModelsUsageScreen(
    state: SuperAgentUiState,
    superVm: SuperAgentViewModel,
    isHindi: Boolean,
    providerSettings: ProviderSettings,
    onOpenSettings: () -> Unit
) {
    val activeMode = classifyAiMode(providerSettings.chatProvider)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AiModeCategory.entries.forEach { mode ->
            val count = when (mode) {
                AiModeCategory.ONLINE -> state.onlineCount
                AiModeCategory.OPEN_SOURCE -> state.openSourceCount
                AiModeCategory.LOCAL -> state.localCount
            }
            val isActive = activeMode == mode || mode == AiModeCategory.LOCAL
            val accent = when (mode) {
                AiModeCategory.ONLINE -> ArcCyan
                AiModeCategory.OPEN_SOURCE -> GlassViolet
                AiModeCategory.LOCAL -> ListeningEmerald
            }
            Surface(
                onClick = onOpenSettings,
                shape = RoundedCornerShape(16.dp),
                color = HudSurface,
                border = BorderStroke(if (isActive) 1.5.dp else 1.dp, accent.copy(alpha = if (isActive) 0.7f else 0.35f)),
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LiquidGlassIcon(
                        glyph = when (mode) {
                            AiModeCategory.ONLINE -> LiquidGlassGlyph.ONLINE_AI
                            AiModeCategory.OPEN_SOURCE -> LiquidGlassGlyph.MODEL_SELECTOR
                            AiModeCategory.LOCAL -> LiquidGlassGlyph.LOCAL_AI
                        },
                        contentDescription = mode.titleEn,
                        size = 38.dp,
                        tone = if (mode == AiModeCategory.ONLINE) LiquidGlassTone.CYAN else if (mode == AiModeCategory.OPEN_SOURCE) LiquidGlassTone.VIOLET else LiquidGlassTone.EMERALD,
                        isSelected = isActive
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (isHindi) mode.titleHi else mode.titleEn, style = MaterialTheme.typography.titleSmall, color = accent)
                        Text(if (isHindi) mode.descHi else mode.descEn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("$count", style = MaterialTheme.typography.titleMedium, color = accent)
                        Text(if (isHindi) "रन" else "runs", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        Button(
            onClick = onOpenSettings,
            colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = ObsidianVoid),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("models_open_settings_button")
        ) { Text(if (isHindi) "मॉडल व API Keys बदलें" else "Switch Model / Configure Keys") }

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (isHindi) "रीसेंट यूज़ेज लॉग (${state.usageLogs.size})" else "Recent Usage Logs (${state.usageLogs.size})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (state.usageLogs.isNotEmpty()) {
                OutlinedButton(
                    onClick = superVm::clearUsageLogs,
                    border = BorderStroke(1.dp, AlertCoral.copy(alpha = 0.5f)),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) { Text("Clear", color = AlertCoral) }
            }
        }

        state.usageLogs.take(20).forEach { log ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = HudSurfaceElevated,
                border = BorderStroke(1.dp, DimHudLine),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${log.feature} • ${log.provider}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                    Text(log.mode, style = MaterialTheme.typography.labelSmall, color = ArcCyan)
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

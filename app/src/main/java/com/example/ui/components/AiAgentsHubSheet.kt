package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChatProvider
import com.example.data.JarvisLanguage
import com.example.data.JarvisSettings
import com.example.data.StoredApiKeys
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.DimHudLine
import com.example.ui.theme.HudSurface
import com.example.ui.theme.HudSurfaceElevated
import com.example.ui.theme.ListeningEmerald
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PlasmaBlue

@Composable
fun AiAgentsHubSheet(
    settings: JarvisSettings,
    storedKeys: StoredApiKeys,
    museBusy: Boolean,
    museStatus: String?,
    wabiBusy: Boolean,
    wabiStatus: String?,
    onSaveMuse: (apiKey: String, modelId: String, activateAsChat: Boolean) -> Unit,
    onTestMuse: (apiKey: String, modelId: String) -> Unit,
    onSaveWabi: (apiKey: String, phoneNumberId: String, defaultRecipient: String) -> Unit,
    onSendWabiMessage: (apiKey: String, phoneId: String, recipient: String, text: String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenFullSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)
    val hi = settings.language == JarvisLanguage.HINDI

    var museKey by remember { mutableStateOf(storedKeys.museApiKey) }
    var museModel by remember { mutableStateOf(settings.museModel) }
    var showMuseKey by remember { mutableStateOf(false) }

    var wabiKey by remember { mutableStateOf(storedKeys.wabiApiKey) }
    var wabiPhoneId by remember { mutableStateOf(settings.wabiPhoneNumberId) }
    var wabiRecipient by remember { mutableStateOf(settings.wabiDefaultRecipient) }
    var wabiMessage by remember { mutableStateOf(if (hi) "नमस्ते! यह संदेश JARVIS से भेजा गया है।" else "Hello! Sent from JARVIS AI Hub.") }
    var showWabiKey by remember { mutableStateOf(false) }

    LaunchedEffect(storedKeys) {
        museKey = storedKeys.museApiKey
        wabiKey = storedKeys.wabiApiKey
    }
    LaunchedEffect(settings.museModel, settings.wabiPhoneNumberId, settings.wabiDefaultRecipient) {
        museModel = settings.museModel
        wabiPhoneId = settings.wabiPhoneNumberId
        wabiRecipient = settings.wabiDefaultRecipient
    }

    val isMuseActive = settings.chatProvider == ChatProvider.MUSE_AI_AGENT
    val museConnected = storedKeys.museApiKey.isNotBlank()
    val wabiConnected = storedKeys.wabiApiKey.isNotBlank() && settings.wabiPhoneNumberId.isNotBlank()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .testTag("ai_agents_hub_sheet")
    ) {
        JarvisHudBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassIconButton(
                    glyph = LiquidGlassGlyph.BACK,
                    contentDescription = stringResource(R.string.cd_close_agents),
                    onClick = onClose,
                    lensSize = 38.dp,
                    tone = LiquidGlassTone.CYAN,
                    modifier = Modifier.testTag("close_agents_hub_button")
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (hi) "AI एजेंट कनेक्टर हब" else "AI AGENTS HUB",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Muse AI • Wabi AI • Free Providers",
                        style = MaterialTheme.typography.labelSmall,
                        color = ArcCyan
                    )
                }
                LiquidGlassIconButton(
                    glyph = LiquidGlassGlyph.SETTINGS,
                    contentDescription = "Settings",
                    onClick = onOpenFullSettings,
                    lensSize = 38.dp,
                    tone = LiquidGlassTone.VIOLET,
                    modifier = Modifier.testTag("agents_open_settings_button")
                )
            }

            HorizontalDivider(color = DimHudLine.copy(alpha = 0.6f))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Security banner
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = HudSurfaceElevated.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, ListeningEmerald.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidGlassIcon(glyph = LiquidGlassGlyph.PRIVACY, contentDescription = null, size = 30.dp, tone = LiquidGlassTone.EMERALD)
                        Text(
                            text = if (hi) {
                                "सभी API Keys Android Keystore AES-256 से एन्क्रिप्ट होकर केवल आपके फ़ोन में रहती हैं। बेसिक फ़्री फीचर्स के लिए इनकी ज़रूरत नहीं है।"
                            } else {
                                "API keys are encrypted on-device with Android Keystore AES-256 and excluded from backups. Optional — free Gemini & Pollinations work without them."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // 1. MUSE AI AGENT CARD (Meta Model API)
                AgentConnectorCard(
                    title = "Muse AI Agent (Meta)",
                    subtitle = if (hi) {
                        "Endpoint: api.meta.ai/v1/chat/completions • मॉडल: muse-spark-1.3"
                    } else {
                        "Meta Model API • api.meta.ai/v1/chat/completions"
                    },
                    accent = ArcCyan,
                    glyph = LiquidGlassGlyph.ONLINE_AI,
                    tone = LiquidGlassTone.CYAN,
                    statusLabel = when {
                        isMuseActive && museConnected -> if (hi) "सक्रिय" else "ACTIVE"
                        museConnected -> if (hi) "कनेक्टेड" else "CONNECTED"
                        else -> if (hi) "डिस्कनेक्टेड" else "NOT CONNECTED"
                    },
                    isConnected = museConnected
                ) {
                    OutlinedTextField(
                        value = museKey,
                        onValueChange = { museKey = it },
                        label = { Text("Meta Model API Key (MODEL_API_KEY)") },
                        singleLine = true,
                        visualTransformation = if (showMuseKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            LiquidGlassIconButton(
                                glyph = if (showMuseKey) LiquidGlassGlyph.EYE_OFF else LiquidGlassGlyph.EYE,
                                contentDescription = stringResource(R.string.cd_toggle_secret),
                                onClick = { showMuseKey = !showMuseKey },
                                lensSize = 32.dp,
                                tone = LiquidGlassTone.CYAN
                            )
                        },
                        colors = agentFieldColors(ArcCyan),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("muse_api_key_input")
                    )

                    OutlinedTextField(
                        value = museModel,
                        onValueChange = { museModel = it },
                        label = { Text("Muse Model ID") },
                        placeholder = { Text("muse-spark-1.3") },
                        singleLine = true,
                        colors = agentFieldColors(PlasmaBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("muse_model_input")
                    )

                    museStatus?.let { status ->
                        StatusResultBanner(status)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onSaveMuse(museKey, museModel, true) },
                            colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = ObsidianVoid),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("muse_connect_button")
                        ) {
                            LiquidGlassIcon(glyph = LiquidGlassGlyph.BOLT, contentDescription = null, size = 20.dp, tone = LiquidGlassTone.ICE, showLens = false)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (hi) "कनेक्ट व सक्रिय करें" else "Save & Use Muse", maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = { onTestMuse(museKey, museModel) },
                            enabled = !museBusy,
                            border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("muse_test_button")
                        ) {
                            if (museBusy) {
                                CircularProgressIndicator(color = ArcCyan, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Text(if (hi) "टेस्ट" else "Test", color = ArcCyan)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onOpenUrl("https://muse.ai") },
                            border = BorderStroke(1.dp, DimHudLine),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                        ) {
                            Text("Open muse.ai", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelMedium)
                            Spacer(modifier = Modifier.width(4.dp))
                            LiquidGlassIcon(glyph = LiquidGlassGlyph.EXTERNAL, contentDescription = null, size = 18.dp, tone = LiquidGlassTone.CYAN, showLens = false)
                        }
                        OutlinedButton(
                            onClick = { onOpenUrl("https://api.meta.ai") },
                            border = BorderStroke(1.dp, DimHudLine),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                        ) {
                            Text("Meta API Key", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelMedium)
                            Spacer(modifier = Modifier.width(4.dp))
                            LiquidGlassIcon(glyph = LiquidGlassGlyph.EXTERNAL, contentDescription = null, size = 18.dp, tone = LiquidGlassTone.VIOLET, showLens = false)
                        }
                    }
                }

                // 2. WABI AI AGENT CARD (getwabi.dev Messaging/Inbox Agent)
                AgentConnectorCard(
                    title = "Wabi AI Agent (getwabi.dev)",
                    subtitle = if (hi) {
                        "WhatsApp / इनबॉक्स एजेंट API • getwabi.dev/api/v1/send_message"
                    } else {
                        "Messaging & Inbox AI Agent • getwabi.dev/api/v1/send_message"
                    },
                    accent = ListeningEmerald,
                    glyph = LiquidGlassGlyph.WABI_CHAT,
                    tone = LiquidGlassTone.EMERALD,
                    statusLabel = if (wabiConnected) {
                        if (hi) "कनेक्टेड" else "CONNECTED"
                    } else {
                        if (hi) "डिस्कनेक्टेड" else "NOT CONNECTED"
                    },
                    isConnected = wabiConnected
                ) {
                    OutlinedTextField(
                        value = wabiKey,
                        onValueChange = { wabiKey = it },
                        label = { Text("Wabi API Key (wabi_...)") },
                        singleLine = true,
                        visualTransformation = if (showWabiKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            LiquidGlassIconButton(
                                glyph = if (showWabiKey) LiquidGlassGlyph.EYE_OFF else LiquidGlassGlyph.EYE,
                                contentDescription = stringResource(R.string.cd_toggle_secret),
                                onClick = { showWabiKey = !showWabiKey },
                                lensSize = 32.dp,
                                tone = LiquidGlassTone.EMERALD
                            )
                        },
                        colors = agentFieldColors(ListeningEmerald),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wabi_api_key_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = wabiPhoneId,
                            onValueChange = { wabiPhoneId = it },
                            label = { Text("Phone Number ID") },
                            singleLine = true,
                            colors = agentFieldColors(ListeningEmerald),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wabi_phone_id_input")
                        )
                        OutlinedTextField(
                            value = wabiRecipient,
                            onValueChange = { wabiRecipient = it },
                            label = { Text(if (hi) "प्राप्तकर्ता नंबर" else "Recipient No.") },
                            placeholder = { Text("9198...") },
                            singleLine = true,
                            colors = agentFieldColors(ListeningEmerald),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wabi_recipient_input")
                        )
                    }

                    OutlinedTextField(
                        value = wabiMessage,
                        onValueChange = { wabiMessage = it },
                        label = { Text(if (hi) "त्वरित Wabi संदेश" else "Quick Wabi Message") },
                        maxLines = 3,
                        colors = agentFieldColors(ListeningEmerald),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wabi_message_input")
                    )

                    wabiStatus?.let { status ->
                        StatusResultBanner(status)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onSaveWabi(wabiKey, wabiPhoneId, wabiRecipient) },
                            border = BorderStroke(1.dp, ListeningEmerald.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("wabi_save_button")
                        ) {
                            Text(if (hi) "सेव करें" else "Save Wabi", color = ListeningEmerald, maxLines = 1)
                        }

                        Button(
                            onClick = { onSendWabiMessage(wabiKey, wabiPhoneId, wabiRecipient, wabiMessage) },
                            enabled = !wabiBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = ListeningEmerald, contentColor = ObsidianVoid),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("wabi_send_button")
                        ) {
                            if (wabiBusy) {
                                CircularProgressIndicator(color = ObsidianVoid, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                LiquidGlassIcon(glyph = LiquidGlassGlyph.SEND, contentDescription = null, size = 18.dp, tone = LiquidGlassTone.ICE, showLens = false)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (hi) "भेजें" else "Send Msg", maxLines = 1)
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { onOpenUrl("https://getwabi.dev") },
                        border = BorderStroke(1.dp, DimHudLine),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                    ) {
                        LiquidGlassIcon(glyph = LiquidGlassGlyph.HUB, contentDescription = null, size = 20.dp, tone = LiquidGlassTone.EMERALD, showLens = false)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open getwabi.dev Dashboard / Docs", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelMedium)
                        Spacer(modifier = Modifier.width(4.dp))
                        LiquidGlassIcon(glyph = LiquidGlassGlyph.EXTERNAL, contentDescription = null, size = 18.dp, tone = LiquidGlassTone.EMERALD, showLens = false)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun AgentConnectorCard(
    title: String,
    subtitle: String,
    accent: Color,
    glyph: LiquidGlassGlyph,
    tone: LiquidGlassTone,
    statusLabel: String,
    isConnected: Boolean,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = HudSurface.copy(alpha = 0.88f),
        border = BorderStroke(1.2.dp, accent.copy(alpha = if (isConnected) 0.7f else 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiquidGlassIcon(
                    glyph = glyph,
                    contentDescription = title,
                    size = 42.dp,
                    tone = tone,
                    isSelected = isConnected,
                    floating = isConnected
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isConnected) ListeningEmerald.copy(alpha = 0.18f) else HudSurfaceElevated,
                    border = BorderStroke(1.dp, if (isConnected) ListeningEmerald else DimHudLine)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (isConnected) ListeningEmerald else AlertCoral)
                        )
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isConnected) ListeningEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            content()
        }
    }
}

@Composable
private fun StatusResultBanner(status: String) {
    val isOk = status.startsWith("OK:")
    val tint = if (isOk) ListeningEmerald else AlertCoral
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isOk) {
                LiquidGlassIcon(glyph = LiquidGlassGlyph.CHECK, contentDescription = null, size = 20.dp, tone = LiquidGlassTone.EMERALD, showLens = false)
            }
            Text(
                text = status.removePrefix("OK:").removePrefix("ERR:").trim(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun agentFieldColors(accent: Color) = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = accent,
    unfocusedBorderColor = DimHudLine,
    focusedLabelColor = accent,
    cursorColor = accent
)

package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChatProvider
import com.example.data.ImageProvider
import com.example.data.JarvisLanguage
import com.example.data.JarvisSettings
import com.example.data.JarvisStrings
import com.example.data.StoredApiKeys
import com.example.data.VideoProvider
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.DimHudLine
import com.example.ui.theme.HudSurface
import com.example.ui.theme.HudSurfaceElevated
import com.example.ui.theme.HudSurfaceHighlight
import com.example.ui.theme.ListeningEmerald
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PlasmaBlue

@Composable
fun ProviderSettingsCard(
    settings: JarvisSettings,
    storedKeys: StoredApiKeys,
    strings: JarvisStrings,
    onSelectChatProvider: (ChatProvider) -> Unit,
    onSelectImageProvider: (ImageProvider) -> Unit,
    onSelectVideoProvider: (VideoProvider) -> Unit,
    onSaveKeysAndModels: (StoredApiKeys, String, String, String, String) -> Unit,
    onClearKeys: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenAgentsHub: (() -> Unit)? = null
) {
    val hi = settings.language == JarvisLanguage.HINDI

    var geminiKey by remember { mutableStateOf(storedKeys.geminiApiKey) }
    var groqKey by remember { mutableStateOf(storedKeys.groqApiKey) }
    var openRouterKey by remember { mutableStateOf(storedKeys.openRouterApiKey) }
    var hfToken by remember { mutableStateOf(storedKeys.huggingFaceToken) }

    var geminiModel by remember { mutableStateOf(settings.geminiModel) }
    var groqModel by remember { mutableStateOf(settings.groqModel) }
    var openRouterModel by remember { mutableStateOf(settings.openRouterModel) }
    var hfImageModel by remember { mutableStateOf(settings.hfImageModel) }

    LaunchedEffect(storedKeys) {
        geminiKey = storedKeys.geminiApiKey
        groqKey = storedKeys.groqApiKey
        openRouterKey = storedKeys.openRouterApiKey
        hfToken = storedKeys.huggingFaceToken
    }
    LaunchedEffect(settings.geminiModel, settings.groqModel, settings.openRouterModel, settings.hfImageModel) {
        geminiModel = settings.geminiModel
        groqModel = settings.groqModel
        openRouterModel = settings.openRouterModel
        hfImageModel = settings.hfImageModel
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = HudSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.3f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("provider_settings_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassIcon(glyph = LiquidGlassGlyph.MODEL_SELECTOR, contentDescription = null, size = 30.dp, tone = LiquidGlassTone.CYAN)
                Text(strings.providersSection, style = MaterialTheme.typography.titleMedium, color = ArcCyan)
            }

            Text(
                text = strings.providersSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (onOpenAgentsHub != null) {
                val connectedAgents = listOf(
                    storedKeys.museApiKey.isNotBlank(),
                    storedKeys.wabiApiKey.isNotBlank() && settings.wabiPhoneNumberId.isNotBlank()
                ).count { it }
                Surface(
                    onClick = onOpenAgentsHub,
                    shape = RoundedCornerShape(14.dp),
                    color = HudSurfaceHighlight,
                    border = BorderStroke(
                        1.dp,
                        if (connectedAgents > 0) ListeningEmerald.copy(alpha = 0.7f) else ArcCyan.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("settings_open_agents_hub_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LiquidGlassIcon(
                            glyph = LiquidGlassGlyph.HUB,
                            contentDescription = stringResource(R.string.cd_agents_hub),
                            size = 32.dp,
                            tone = if (connectedAgents > 0) LiquidGlassTone.EMERALD else LiquidGlassTone.VIOLET,
                            isSelected = connectedAgents > 0
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (hi) "AI एजेंट कनेक्टर हब खोलें" else "Open AI Agents Hub",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (hi) "Muse AI (Meta) और Wabi AI (getwabi.dev) जोड़ें"
                                else "Connect Muse AI (Meta) & Wabi AI (getwabi.dev)",
                                style = MaterialTheme.typography.labelSmall,
                                color = ArcCyan
                            )
                        }
                        if (connectedAgents > 0) {
                            Text(
                                text = "$connectedAgents ON",
                                style = MaterialTheme.typography.labelSmall,
                                color = ListeningEmerald
                            )
                        }
                    }
                }
            }

            // 1. Chat Provider selector
            SectionMiniLabel(if (hi) "चैट / रिसर्च / स्क्रिप्ट प्रोवाइडर" else "Chat, Research & Script Provider")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ChatProvider.entries.forEach { provider ->
                    ProviderOptionRow(
                        title = if (hi) provider.titleHi else provider.titleEn,
                        badge = if (hi) provider.badgeHi else provider.badgeEn,
                        selected = settings.chatProvider == provider,
                        isPaidWarning = false,
                        testTag = "chat_provider_${provider.id}",
                        onClick = { onSelectChatProvider(provider) }
                    )
                }
            }

            // 2. Image Provider selector
            SectionMiniLabel(if (hi) "AI फोटो प्रोवाइडर" else "AI Image Provider")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ImageProvider.entries.forEach { provider ->
                    ProviderOptionRow(
                        title = if (hi) provider.titleHi else provider.titleEn,
                        badge = if (hi) provider.badgeHi else provider.badgeEn,
                        selected = settings.imageProvider == provider,
                        isPaidWarning = provider.requiresBlaze,
                        testTag = "image_provider_${provider.id}",
                        onClick = { onSelectImageProvider(provider) }
                    )
                }
            }

            // 3. Video Mode selector
            SectionMiniLabel(if (hi) "वीडियो मोड" else "Video Creation Mode")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                VideoProvider.entries.forEach { provider ->
                    ProviderOptionRow(
                        title = if (hi) provider.titleHi else provider.titleEn,
                        badge = if (hi) provider.badgeHi else provider.badgeEn,
                        selected = settings.videoProvider == provider,
                        isPaidWarning = false,
                        testTag = "video_provider_${provider.id}",
                        onClick = { onSelectVideoProvider(provider) }
                    )
                }
            }

            // 4. Optional Free-Tier API Keys (Encrypted Locally)
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LiquidGlassIcon(glyph = LiquidGlassGlyph.KEY, contentDescription = null, size = 24.dp, tone = LiquidGlassTone.EMERALD)
                Text(
                    text = if (hi) "वैकल्पिक फ़्री API Keys (केवल जरूरत पड़ने पर)" else "Optional Free API Keys (Only if switching)",
                    style = MaterialTheme.typography.labelLarge,
                    color = ListeningEmerald
                )
            }

            if (settings.chatProvider == ChatProvider.GEMINI_REST_KEY || geminiKey.isNotBlank()) {
                SecretKeyField(
                    label = "Google AI Studio Free Key",
                    value = geminiKey,
                    onValueChange = { geminiKey = it },
                    testTag = "key_input_gemini"
                )
                ModelField(
                    label = "Gemini Model ID",
                    value = geminiModel,
                    onValueChange = { geminiModel = it },
                    testTag = "model_input_gemini"
                )
            }

            if (settings.chatProvider == ChatProvider.GROQ_FREE || groqKey.isNotBlank()) {
                SecretKeyField(
                    label = "Groq Free API Key",
                    value = groqKey,
                    onValueChange = { groqKey = it },
                    testTag = "key_input_groq"
                )
                ModelField(
                    label = "Groq Model ID",
                    value = groqModel,
                    onValueChange = { groqModel = it },
                    testTag = "model_input_groq"
                )
            }

            if (settings.chatProvider == ChatProvider.OPENROUTER_FREE || openRouterKey.isNotBlank()) {
                SecretKeyField(
                    label = "OpenRouter Free API Key",
                    value = openRouterKey,
                    onValueChange = { openRouterKey = it },
                    testTag = "key_input_openrouter"
                )
                ModelField(
                    label = "OpenRouter Free Model ID",
                    value = openRouterModel,
                    onValueChange = { openRouterModel = it },
                    testTag = "model_input_openrouter"
                )
            }

            if (settings.imageProvider == ImageProvider.HUGGING_FACE_FREE || hfToken.isNotBlank()) {
                SecretKeyField(
                    label = "Hugging Face Free Token",
                    value = hfToken,
                    onValueChange = { hfToken = it },
                    testTag = "key_input_hf"
                )
                ModelField(
                    label = "HF Image Model",
                    value = hfImageModel,
                    onValueChange = { hfImageModel = it },
                    testTag = "model_input_hf"
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        onSaveKeysAndModels(
                            StoredApiKeys(
                                museApiKey = storedKeys.museApiKey,
                                wabiApiKey = storedKeys.wabiApiKey,
                                geminiApiKey = geminiKey,
                                groqApiKey = groqKey,
                                openRouterApiKey = openRouterKey,
                                huggingFaceToken = hfToken
                            ),
                            geminiModel,
                            groqModel,
                            openRouterModel,
                            hfImageModel
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArcCyan,
                        contentColor = ObsidianVoid
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_provider_keys_button")
                ) {
                    Text(strings.saveKeysBtn, maxLines = 1)
                }

                if (storedKeys.museApiKey.isNotBlank() ||
                    storedKeys.wabiApiKey.isNotBlank() ||
                    storedKeys.geminiApiKey.isNotBlank() ||
                    storedKeys.groqApiKey.isNotBlank() ||
                    storedKeys.openRouterApiKey.isNotBlank() ||
                    storedKeys.huggingFaceToken.isNotBlank()
                ) {
                    OutlinedButton(
                        onClick = onClearKeys,
                        border = BorderStroke(1.dp, AlertCoral.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("clear_provider_keys_button")
                    ) {
                        Text(strings.clearKeysBtn, color = AlertCoral, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionMiniLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = PlasmaBlue
    )
}

@Composable
private fun ProviderOptionRow(
    title: String,
    badge: String,
    selected: Boolean,
    isPaidWarning: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val badgeColor = when {
        isPaidWarning -> AlertCoral
        selected -> ListeningEmerald
        else -> PlasmaBlue
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) HudSurfaceHighlight else HudSurfaceElevated,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) ArcCyan else DimHudLine
        ),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (selected) {
                LiquidGlassIcon(glyph = LiquidGlassGlyph.CHECK, contentDescription = null, size = 22.dp, tone = LiquidGlassTone.CYAN, showLens = false)
            }
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) ArcCyan else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                color = badgeColor
            )
        }
    }
}

@Composable
private fun SecretKeyField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    testTag: String
) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            LiquidGlassIconButton(
                glyph = if (visible) LiquidGlassGlyph.EYE_OFF else LiquidGlassGlyph.EYE,
                contentDescription = stringResource(R.string.cd_toggle_secret),
                onClick = { visible = !visible },
                lensSize = 32.dp,
                tone = LiquidGlassTone.CYAN
            )
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ArcCyan,
            unfocusedBorderColor = DimHudLine,
            focusedLabelColor = ArcCyan,
            cursorColor = ArcCyan
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
private fun ModelField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    testTag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = PlasmaBlue,
            unfocusedBorderColor = DimHudLine,
            focusedLabelColor = PlasmaBlue,
            cursorColor = ArcCyan
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

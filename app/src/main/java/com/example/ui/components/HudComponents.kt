package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChatMessageEntity
import com.example.data.JarvisLanguage
import com.example.data.JarvisStrings
import com.example.device.QuickAppAction
import com.example.ui.JarvisCoreState
import com.example.ui.JarvisTab
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.DeepHudNavy
import com.example.ui.theme.DimHudLine
import com.example.ui.theme.GlassElectricBlue
import com.example.ui.theme.GlassFrostedBase
import com.example.ui.theme.GlassPurple
import com.example.ui.theme.GlassSpecular
import com.example.ui.theme.GlassViolet
import com.example.ui.theme.HudSurface
import com.example.ui.theme.HudSurfaceElevated
import com.example.ui.theme.HudSurfaceHighlight
import com.example.ui.theme.ListeningEmerald
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PlasmaBlue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun JarvisHudBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        // Deep liquid space-navy gradient base
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    DeepHudNavy,
                    ObsidianVoid,
                    Color(0xFF040613)
                )
            )
        )

        // Cyan refractive glass nebula top-center
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    ArcCyan.copy(alpha = 0.14f),
                    GlassElectricBlue.copy(alpha = 0.06f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.35f, size.height * 0.12f),
                radius = size.width * 0.85f
            ),
            radius = size.width * 0.85f,
            center = Offset(size.width * 0.35f, size.height * 0.12f)
        )

        // Purple / violet ambient glass orb mid-right (iOS 26 refraction feel)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    GlassViolet.copy(alpha = 0.14f),
                    GlassPurple.copy(alpha = 0.05f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.85f, size.height * 0.48f),
                radius = size.width * 0.72f
            ),
            radius = size.width * 0.72f,
            center = Offset(size.width * 0.85f, size.height * 0.48f)
        )

        // Soft electric blue-violet pool behind bottom nav
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    GlassElectricBlue.copy(alpha = 0.10f),
                    GlassViolet.copy(alpha = 0.06f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.5f, size.height * 0.96f),
                radius = size.width * 0.8f
            ),
            radius = size.width * 0.8f,
            center = Offset(size.width * 0.5f, size.height * 0.96f)
        )

        // Subtle horizontal tactical scanline glow
        val scanStep = 14.dp.toPx()
        var sy = 0f
        while (sy < size.height) {
            drawLine(
                color = ArcCyan.copy(alpha = 0.014f),
                start = Offset(0f, sy),
                end = Offset(size.width, sy),
                strokeWidth = 1f
            )
            sy += scanStep
        }

        // Ultra-delicate futuristic HUD grid lines
        val step = 56.dp.toPx()
        var x = 0f
        while (x < size.width) {
            drawLine(
                color = GlassElectricBlue.copy(alpha = 0.036f),
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 1f
            )
            x += step
        }
        var y = 0f
        while (y < size.height) {
            drawLine(
                color = GlassViolet.copy(alpha = 0.028f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f
            )
            y += step
        }

        // Corner MK-VII Liquid Glass framing strokes
        val frameLen = 28.dp.toPx()
        val pad = 10.dp.toPx()
        val accentStroke = 2.dp.toPx()
        val frameBrush = Brush.linearGradient(listOf(ArcCyan.copy(alpha = 0.52f), GlassViolet.copy(alpha = 0.42f)))
        drawLine(frameBrush, Offset(pad, pad), Offset(pad + frameLen, pad), accentStroke)
        drawLine(frameBrush, Offset(pad, pad), Offset(pad, pad + frameLen), accentStroke)
        drawLine(frameBrush, Offset(size.width - pad, pad), Offset(size.width - pad - frameLen, pad), accentStroke)
        drawLine(frameBrush, Offset(size.width - pad, pad), Offset(size.width - pad, pad + frameLen), accentStroke)
    }
}

@Composable
fun JarvisTopTelemetryBar(
    coreState: JarvisCoreState,
    language: JarvisLanguage,
    autoSpeak: Boolean,
    strings: JarvisStrings,
    onToggleLanguage: () -> Unit,
    onToggleAutoSpeak: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    connectedAgentsCount: Int = 0,
    onOpenAgents: (() -> Unit)? = null
) {
    val statusColor = when (coreState) {
        JarvisCoreState.LISTENING -> ListeningEmerald
        JarvisCoreState.THINKING -> GlassViolet
        JarvisCoreState.SPEAKING -> ArcCyan
        JarvisCoreState.ERROR -> AlertCoral
        JarvisCoreState.STANDBY -> ArcCyan
    }

    val statusText = when (coreState) {
        JarvisCoreState.LISTENING -> strings.statusListening
        JarvisCoreState.THINKING -> strings.statusThinking
        JarvisCoreState.SPEAKING -> strings.statusSpeaking
        JarvisCoreState.ERROR -> strings.statusError
        JarvisCoreState.STANDBY -> strings.statusStandby
    }

    val blinkTransition = rememberInfiniteTransition(label = "status_dot")
    val dotAlpha by blinkTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_alpha"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(statusColor.copy(alpha = dotAlpha))
                )
                Text(
                    text = "J.A.R.V.I.S.",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = GlassViolet.copy(alpha = 0.16f),
                    border = BorderStroke(
                        1.dp,
                        Brush.linearGradient(listOf(ArcCyan.copy(alpha = 0.7f), GlassViolet.copy(alpha = 0.7f)))
                    )
                ) {
                    Text(
                        text = "MK-VII",
                        style = MaterialTheme.typography.labelSmall,
                        color = ArcCyan,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                color = statusColor.copy(alpha = 0.92f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (onOpenAgents != null) {
                Box(modifier = Modifier.size(48.dp)) {
                    LiquidGlassIconButton(
                        glyph = LiquidGlassGlyph.HUB,
                        contentDescription = stringResource(R.string.cd_agents_hub),
                        onClick = onOpenAgents,
                        lensSize = 40.dp,
                        tone = if (connectedAgentsCount > 0) LiquidGlassTone.EMERALD else LiquidGlassTone.VIOLET,
                        isSelected = connectedAgentsCount > 0,
                        modifier = Modifier.testTag("top_agents_hub_button")
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(5.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (connectedAgentsCount > 0) ListeningEmerald else GlassViolet)
                    )
                }
            }

            // Frosted Glass Language Toggle Pill
            Surface(
                onClick = onToggleLanguage,
                shape = RoundedCornerShape(12.dp),
                color = GlassFrostedBase.copy(alpha = 0.42f),
                border = BorderStroke(
                    1.dp,
                    Brush.linearGradient(listOf(GlassSpecular.copy(alpha = 0.45f), ArcCyan.copy(alpha = 0.55f), GlassViolet.copy(alpha = 0.45f)))
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("language_toggle_chip")
            ) {
                Text(
                    text = language.shortBadge,
                    style = MaterialTheme.typography.labelMedium,
                    color = ArcCyan,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp)
                )
            }

            LiquidGlassIconButton(
                glyph = if (autoSpeak) LiquidGlassGlyph.VOLUME_UP else LiquidGlassGlyph.VOLUME_OFF,
                contentDescription = stringResource(R.string.cd_tts_toggle),
                onClick = onToggleAutoSpeak,
                lensSize = 40.dp,
                tone = if (autoSpeak) LiquidGlassTone.CYAN else LiquidGlassTone.ICE,
                isSelected = autoSpeak,
                modifier = Modifier.testTag("tts_toggle_button")
            )

            LiquidGlassIconButton(
                glyph = LiquidGlassGlyph.SETTINGS,
                contentDescription = stringResource(R.string.cd_settings_button),
                onClick = onOpenSettings,
                lensSize = 40.dp,
                tone = LiquidGlassTone.HYBRID,
                modifier = Modifier.testTag("settings_button")
            )
        }
    }
}

@Composable
fun QuickActionsDock(
    language: JarvisLanguage,
    onActionClick: (QuickAppAction) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(QuickAppAction.entries, key = { it.id }) { action ->
            QuickActionHudChip(
                action = action,
                label = action.displayLabel(language),
                glyph = glyphForQuickAction(action),
                tone = toneForQuickAction(action),
                onClick = { onActionClick(action) }
            )
        }
    }
}

@Composable
private fun QuickActionHudChip(
    action: QuickAppAction,
    label: String,
    glyph: LiquidGlassGlyph,
    tone: LiquidGlassTone,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = GlassFrostedBase.copy(alpha = 0.36f),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(
                    GlassSpecular.copy(alpha = 0.30f),
                    ArcCyan.copy(alpha = 0.36f),
                    GlassViolet.copy(alpha = 0.28f)
                )
            )
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("quick_action_${action.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiquidGlassIcon(
                glyph = glyph,
                contentDescription = label,
                size = 30.dp,
                tone = tone,
                showLens = true
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

private fun glyphForQuickAction(action: QuickAppAction): LiquidGlassGlyph = when (action) {
    QuickAppAction.YOUTUBE -> LiquidGlassGlyph.PLAY
    QuickAppAction.GOOGLE -> LiquidGlassGlyph.INTERNET_SEARCH
    QuickAppAction.MAPS -> LiquidGlassGlyph.MAP
    QuickAppAction.WHATSAPP -> LiquidGlassGlyph.WABI_CHAT
    QuickAppAction.CAMERA -> LiquidGlassGlyph.CAMERA
    QuickAppAction.GALLERY -> LiquidGlassGlyph.GALLERY
    QuickAppAction.MUSIC -> LiquidGlassGlyph.MUSIC
    QuickAppAction.FILES -> LiquidGlassGlyph.FILES
    QuickAppAction.PHONE -> LiquidGlassGlyph.PHONE
    QuickAppAction.ALARMS -> LiquidGlassGlyph.ALARM
    QuickAppAction.CALENDAR -> LiquidGlassGlyph.CALENDAR
    QuickAppAction.SETTINGS -> LiquidGlassGlyph.SETTINGS
}

private fun toneForQuickAction(action: QuickAppAction): LiquidGlassTone = when (action) {
    QuickAppAction.YOUTUBE -> LiquidGlassTone.CORAL
    QuickAppAction.GOOGLE -> LiquidGlassTone.CYAN
    QuickAppAction.MAPS -> LiquidGlassTone.EMERALD
    QuickAppAction.WHATSAPP -> LiquidGlassTone.EMERALD
    QuickAppAction.CAMERA -> LiquidGlassTone.HYBRID
    QuickAppAction.GALLERY -> LiquidGlassTone.VIOLET
    QuickAppAction.MUSIC -> LiquidGlassTone.VIOLET
    QuickAppAction.FILES -> LiquidGlassTone.CYAN
    QuickAppAction.PHONE -> LiquidGlassTone.EMERALD
    QuickAppAction.ALARMS -> LiquidGlassTone.HYBRID
    QuickAppAction.CALENDAR -> LiquidGlassTone.VIOLET
    QuickAppAction.SETTINGS -> LiquidGlassTone.ICE
}

@Composable
fun ChatMessageBubble(
    message: ChatMessageEntity,
    isSpeakingThis: Boolean,
    onSpeakToggle: () -> Unit,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isUser = message.role == "user"
    val timeText = SimpleDateFormat("hh:mm a", Locale.getDefault())
        .format(Date(message.timestamp))

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (isUser) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 6.dp,
                    bottomStart = 18.dp,
                    bottomEnd = 18.dp
                ),
                color = HudSurfaceHighlight.copy(alpha = 0.72f),
                border = BorderStroke(
                    1.dp,
                    Brush.linearGradient(listOf(ArcCyan.copy(alpha = 0.45f), GlassViolet.copy(alpha = 0.50f)))
                ),
                modifier = Modifier
                    .widthIn(max = 310.dp)
                    .testTag("user_message_card")
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(
                    topStart = 6.dp,
                    topEnd = 18.dp,
                    bottomStart = 18.dp,
                    bottomEnd = 18.dp
                ),
                color = GlassFrostedBase.copy(alpha = 0.52f),
                border = BorderStroke(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        if (isSpeakingThis) listOf(ListeningEmerald, ArcCyan, GlassViolet)
                        else listOf(GlassSpecular.copy(alpha = 0.25f), ArcCyan.copy(alpha = 0.35f), GlassViolet.copy(alpha = 0.28f))
                    )
                ),
                modifier = Modifier
                    .widthIn(max = 330.dp)
                    .testTag("jarvis_message_card")
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(52.dp)
                            .padding(top = 12.dp)
                            .background(
                                Brush.verticalGradient(listOf(ArcCyan, GlassViolet)),
                                RoundedCornerShape(2.dp)
                            )
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 12.dp, end = 10.dp, top = 10.dp, bottom = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                LiquidGlassIcon(
                                    glyph = LiquidGlassGlyph.AI_CHAT,
                                    contentDescription = null,
                                    size = 20.dp,
                                    tone = LiquidGlassTone.HYBRID,
                                    showLens = false,
                                    isSelected = isSpeakingThis
                                )
                                Text(
                                    text = "JARVIS",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ArcCyan,
                                    fontWeight = FontWeight.Bold
                                )
                                if (!message.actionLabel.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = ArcCyan.copy(alpha = 0.14f),
                                        border = BorderStroke(0.8.dp, ArcCyan.copy(alpha = 0.45f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            LiquidGlassIcon(
                                                glyph = LiquidGlassGlyph.BOLT,
                                                contentDescription = null,
                                                size = 12.dp,
                                                tone = LiquidGlassTone.CYAN,
                                                showLens = false
                                            )
                                            Text(
                                                text = message.actionLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ArcCyan
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = timeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = message.content,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LiquidGlassIconButton(
                                glyph = if (isSpeakingThis) LiquidGlassGlyph.STOP else LiquidGlassGlyph.VOLUME_UP,
                                contentDescription = if (isSpeakingThis) {
                                    stringResource(R.string.cd_stop_speaking)
                                } else {
                                    stringResource(R.string.cd_speak_message)
                                },
                                onClick = onSpeakToggle,
                                lensSize = 32.dp,
                                tone = if (isSpeakingThis) LiquidGlassTone.EMERALD else LiquidGlassTone.CYAN,
                                isListening = isSpeakingThis,
                                modifier = Modifier.testTag("speak_message_${message.id}")
                            )
                            LiquidGlassIconButton(
                                glyph = LiquidGlassGlyph.COPY,
                                contentDescription = stringResource(R.string.cd_copy_message),
                                onClick = onCopy,
                                lensSize = 32.dp,
                                tone = LiquidGlassTone.VIOLET,
                                modifier = Modifier.testTag("copy_message_${message.id}")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StreamingJarvisBubble(
    streamingText: String,
    thinkingLabel: String,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "stream_cursor")
    val cursorAlpha by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(480), RepeatMode.Reverse),
        label = "cursor_alpha"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 6.dp,
                topEnd = 18.dp,
                bottomStart = 18.dp,
                bottomEnd = 18.dp
            ),
            color = GlassFrostedBase.copy(alpha = 0.56f),
            border = BorderStroke(
                1.dp,
                Brush.linearGradient(listOf(ArcCyan.copy(alpha = 0.7f), GlassViolet.copy(alpha = 0.7f)))
            ),
            modifier = Modifier
                .widthIn(max = 330.dp)
                .testTag("streaming_jarvis_card")
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidGlassIcon(
                        glyph = LiquidGlassGlyph.IMAGE_GENERATOR,
                        contentDescription = null,
                        size = 24.dp,
                        tone = LiquidGlassTone.VIOLET,
                        isProcessing = true
                    )
                    Text(
                        text = "JARVIS • $thinkingLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = PlasmaBlue
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (streamingText.isBlank()) "▌" else "$streamingText ▌",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(
                        alpha = if (streamingText.isBlank()) cursorAlpha else 1f
                    )
                )
            }
        }
    }
}

@Composable
fun ErrorAlertBanner(
    message: String,
    canRetry: Boolean,
    retryLabel: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    switchProviderLabel: String? = null,
    onSwitchProvider: (() -> Unit)? = null
) {
    AnimatedVisibility(visible = message.isNotBlank(), modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.82f),
            border = BorderStroke(1.dp, AlertCoral.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("error_alert_banner")
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidGlassIcon(
                        glyph = LiquidGlassGlyph.WARNING,
                        contentDescription = null,
                        size = 30.dp,
                        tone = LiquidGlassTone.CORAL
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    if (switchProviderLabel != null && onSwitchProvider != null) {
                        TextButton(
                            onClick = onSwitchProvider,
                            modifier = Modifier.testTag("error_switch_provider_button")
                        ) {
                            Text(text = switchProviderLabel, color = ListeningEmerald)
                        }
                    }
                    if (canRetry) {
                        TextButton(
                            onClick = onRetry,
                            modifier = Modifier.testTag("retry_ai_button")
                        ) {
                            LiquidGlassIcon(
                                glyph = LiquidGlassGlyph.REFRESH,
                                contentDescription = retryLabel,
                                size = 18.dp,
                                tone = LiquidGlassTone.CYAN,
                                showLens = false
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = retryLabel, color = ArcCyan)
                        }
                    } else {
                        TextButton(onClick = onDismiss) {
                            Text(text = "OK", color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Floating iOS 26 inspired Liquid Glass Bottom Navigation Bar.
 * Uses transparent frosted layers, chromatic specular border, glowing selected icons,
 * gentle floating motion, and safe navigationBarsPadding().
 */
@Composable
fun JarvisBottomNavBar(
    activeTab: JarvisTab,
    strings: JarvisStrings,
    onSelectTab: (JarvisTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = GlassFrostedBase.copy(alpha = 0.56f),
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        GlassSpecular.copy(alpha = 0.42f),
                        ArcCyan.copy(alpha = 0.38f),
                        GlassElectricBlue.copy(alpha = 0.25f),
                        GlassViolet.copy(alpha = 0.42f)
                    )
                )
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidNavTabItem(
                    label = strings.tabChat,
                    cd = stringResource(R.string.cd_tab_chat),
                    glyph = LiquidGlassGlyph.HOME,
                    selected = activeTab == JarvisTab.CHAT,
                    tone = LiquidGlassTone.CYAN,
                    testTag = "nav_tab_chat",
                    onClick = { onSelectTab(JarvisTab.CHAT) },
                    modifier = Modifier.weight(1f)
                )
                LiquidNavTabItem(
                    label = strings.tabStudio,
                    cd = stringResource(R.string.cd_tab_studio),
                    glyph = LiquidGlassGlyph.IMAGE_GENERATOR,
                    selected = activeTab == JarvisTab.STUDIO,
                    tone = LiquidGlassTone.VIOLET,
                    testTag = "nav_tab_studio",
                    onClick = { onSelectTab(JarvisTab.STUDIO) },
                    modifier = Modifier.weight(1f)
                )
                LiquidNavTabItem(
                    label = strings.tabHub360,
                    cd = stringResource(R.string.cd_tab_hub_360),
                    glyph = LiquidGlassGlyph.HUB,
                    selected = activeTab == JarvisTab.HUB_360,
                    tone = LiquidGlassTone.HYBRID,
                    testTag = "nav_tab_hub_360",
                    onClick = { onSelectTab(JarvisTab.HUB_360) },
                    modifier = Modifier.weight(1f)
                )
                LiquidNavTabItem(
                    label = strings.tabResearch,
                    cd = stringResource(R.string.cd_tab_research),
                    glyph = LiquidGlassGlyph.INTERNET_SEARCH,
                    selected = activeTab == JarvisTab.RESEARCH,
                    tone = LiquidGlassTone.CYAN,
                    testTag = "nav_tab_research",
                    onClick = { onSelectTab(JarvisTab.RESEARCH) },
                    modifier = Modifier.weight(1f)
                )
                LiquidNavTabItem(
                    label = strings.tabTasks,
                    cd = stringResource(R.string.cd_tab_tasks),
                    glyph = LiquidGlassGlyph.TASKS,
                    selected = activeTab == JarvisTab.TASKS,
                    tone = LiquidGlassTone.EMERALD,
                    testTag = "nav_tab_tasks",
                    onClick = { onSelectTab(JarvisTab.TASKS) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun LiquidNavTabItem(
    label: String,
    cd: String,
    glyph: LiquidGlassGlyph,
    selected: Boolean,
    tone: LiquidGlassTone,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = if (tone == LiquidGlassTone.VIOLET) GlassPurple else ArcCyan
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(22.dp))
            .background(
                if (selected) {
                    Brush.verticalGradient(
                        listOf(
                            activeColor.copy(alpha = 0.22f),
                            GlassViolet.copy(alpha = 0.14f)
                        )
                    )
                } else {
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                }
            )
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            LiquidGlassIcon(
                glyph = glyph,
                contentDescription = cd,
                size = if (selected) 32.dp else 28.dp,
                tone = tone,
                showLens = true,
                isSelected = selected,
                floating = selected
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

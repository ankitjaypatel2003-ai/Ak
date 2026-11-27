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
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccessAlarm
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsApplications
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.DeepHudNavy
import com.example.ui.theme.DimHudLine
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
        // Deep space-navy gradient base
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    DeepHudNavy,
                    ObsidianVoid,
                    Color(0xFF030710)
                )
            )
        )

        // Subtle cyan ambient horizon glow at top
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    ArcCyan.copy(alpha = 0.10f),
                    PlasmaBlue.copy(alpha = 0.04f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.5f, size.height * 0.14f),
                radius = size.width * 0.82f
            ),
            radius = size.width * 0.82f,
            center = Offset(size.width * 0.5f, size.height * 0.14f)
        )

        // Ultra-delicate futuristic HUD grid lines
        val step = 52.dp.toPx()
        var x = 0f
        while (x < size.width) {
            drawLine(
                color = ArcCyan.copy(alpha = 0.032f),
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 1f
            )
            x += step
        }
        var y = 0f
        while (y < size.height) {
            drawLine(
                color = ArcCyan.copy(alpha = 0.028f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f
            )
            y += step
        }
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
    modifier: Modifier = Modifier
) {
    val statusColor = when (coreState) {
        JarvisCoreState.LISTENING -> ListeningEmerald
        JarvisCoreState.THINKING -> PlasmaBlue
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
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(statusColor.copy(alpha = dotAlpha))
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "J.A.R.V.I.S.",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                color = statusColor.copy(alpha = 0.9f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Instant Hindi / English HUD pill
            Surface(
                onClick = onToggleLanguage,
                shape = RoundedCornerShape(10.dp),
                color = HudSurfaceElevated,
                border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.45f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("language_toggle_chip")
            ) {
                Text(
                    text = language.shortBadge,
                    style = MaterialTheme.typography.labelLarge,
                    color = ArcCyan,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            // TTS auto-speak toggle
            IconButton(
                onClick = onToggleAutoSpeak,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(HudSurface)
                    .border(
                        width = 1.dp,
                        color = if (autoSpeak) ArcCyan.copy(alpha = 0.35f) else DimHudLine,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .testTag("tts_toggle_button")
            ) {
                Icon(
                    imageVector = if (autoSpeak) {
                        Icons.AutoMirrored.Rounded.VolumeUp
                    } else {
                        Icons.AutoMirrored.Rounded.VolumeOff
                    },
                    contentDescription = stringResource(R.string.cd_tts_toggle),
                    tint = if (autoSpeak) ArcCyan else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Settings button
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(HudSurface)
                    .border(1.dp, DimHudLine, RoundedCornerShape(12.dp))
                    .testTag("settings_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.cd_settings_button),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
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
                icon = iconForQuickAction(action),
                onClick = { onActionClick(action) }
            )
        }
    }
}

@Composable
private fun QuickActionHudChip(
    action: QuickAppAction,
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = HudSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.28f)),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("quick_action_${action.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = ArcCyan,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

private fun iconForQuickAction(action: QuickAppAction): ImageVector = when (action) {
    QuickAppAction.YOUTUBE -> Icons.Rounded.PlayArrow
    QuickAppAction.GOOGLE -> Icons.Rounded.Public
    QuickAppAction.MAPS -> Icons.Rounded.Map
    QuickAppAction.WHATSAPP -> Icons.AutoMirrored.Rounded.Chat
    QuickAppAction.CAMERA -> Icons.Rounded.PhotoCamera
    QuickAppAction.PHONE -> Icons.Rounded.Call
    QuickAppAction.ALARMS -> Icons.Rounded.AccessAlarm
    QuickAppAction.SETTINGS -> Icons.Rounded.SettingsApplications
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
                color = HudSurfaceHighlight,
                border = BorderStroke(1.dp, PlasmaBlue.copy(alpha = 0.45f)),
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
                color = HudSurface.copy(alpha = 0.94f),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSpeakingThis) ArcCyan else ArcCyan.copy(alpha = 0.28f)
                ),
                modifier = Modifier
                    .widthIn(max = 330.dp)
                    .testTag("jarvis_message_card")
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    // Glowing cyan HUD left accent rail
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(52.dp)
                            .padding(top = 12.dp)
                            .background(ArcCyan, RoundedCornerShape(2.dp))
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 6.dp)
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
                                            Icon(
                                                imageVector = Icons.Rounded.Bolt,
                                                contentDescription = null,
                                                tint = ArcCyan,
                                                modifier = Modifier.size(11.dp)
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

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onSpeakToggle)
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                    .testTag("speak_message_${message.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isSpeakingThis) {
                                        Icons.Rounded.StopCircle
                                    } else {
                                        Icons.AutoMirrored.Rounded.VolumeUp
                                    },
                                    contentDescription = if (isSpeakingThis) {
                                        stringResource(R.string.cd_stop_speaking)
                                    } else {
                                        stringResource(R.string.cd_speak_message)
                                    },
                                    tint = if (isSpeakingThis) ListeningEmerald else ArcCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onCopy)
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                    .testTag("copy_message_${message.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy_message),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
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
            color = HudSurface.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, PlasmaBlue.copy(alpha = 0.65f)),
            modifier = Modifier
                .widthIn(max = 330.dp)
                .testTag("streaming_jarvis_card")
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Text(
                    text = "JARVIS • $thinkingLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = PlasmaBlue
                )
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
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(visible = message.isNotBlank(), modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            border = BorderStroke(1.dp, AlertCoral.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("error_alert_banner")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = AlertCoral,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f)
                )
                if (canRetry) {
                    TextButton(
                        onClick = onRetry,
                        modifier = Modifier.testTag("retry_ai_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = retryLabel,
                            tint = ArcCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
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

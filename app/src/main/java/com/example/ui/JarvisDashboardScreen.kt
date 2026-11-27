package com.example.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.JarvisStrings
import com.example.data.stringsFor
import com.example.ui.components.ArcReactorCore
import com.example.ui.components.ChatMessageBubble
import com.example.ui.components.ErrorAlertBanner
import com.example.ui.components.JarvisHudBackdrop
import com.example.ui.components.JarvisSettingsScreen
import com.example.ui.components.JarvisTopTelemetryBar
import com.example.ui.components.QuickActionsDock
import com.example.ui.components.StreamingJarvisBubble
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.DeepHudNavy
import com.example.ui.theme.DimHudLine
import com.example.ui.theme.ElectricAzure
import com.example.ui.theme.HudSurface
import com.example.ui.theme.HudSurfaceElevated
import com.example.ui.theme.ListeningEmerald
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PlasmaBlue

@Composable
fun JarvisDashboardScreen(
    viewModel: JarvisViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val strings = stringsFor(uiState.settings.language)
    val listState = rememberLazyListState()

    val isKeyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startVoiceListening()
        } else {
            Toast.makeText(context, strings.micPermissionNeeded, Toast.LENGTH_LONG).show()
        }
    }

    fun triggerVoiceToggle() {
        when {
            uiState.isListening -> viewModel.stopVoiceListening()
            uiState.isSpeaking -> viewModel.stopSpeaking()
            else -> {
                val hasPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (hasPermission) {
                    viewModel.startVoiceListening()
                } else {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        }
    }

    // Auto-scroll chat feed when new messages or streaming chunks arrive
    val totalChatItems = uiState.messages.size + if (uiState.streamingReply != null) 1 else 0
    LaunchedEffect(totalChatItems, uiState.streamingReply?.length) {
        if (totalChatItems > 0) {
            listState.animateScrollToItem(totalChatItems - 1)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        JarvisHudBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
        ) {
            // 1. Top Iron-Man HUD Telemetry Header
            JarvisTopTelemetryBar(
                coreState = uiState.coreState,
                language = uiState.settings.language,
                autoSpeak = uiState.settings.autoSpeak,
                strings = strings,
                onToggleLanguage = viewModel::toggleLanguage,
                onToggleAutoSpeak = { viewModel.setAutoSpeak(!uiState.settings.autoSpeak) },
                onOpenSettings = viewModel::openSettings
            )

            HorizontalDivider(color = DimHudLine.copy(alpha = 0.55f))

            // 2. Dynamic Arc Reactor Core Area (Full hero when empty, compact when chatting/typing)
            val useCompactCore = uiState.messages.isNotEmpty() || isKeyboardVisible
            ArcReactorHudHeader(
                uiState = uiState,
                strings = strings,
                isCompact = useCompactCore,
                onTapCore = ::triggerVoiceToggle,
                onStopSpeaking = viewModel::stopSpeaking
            )

            // 3. Quick Phone Actions HUD Dock (YouTube, Google, Maps, WhatsApp, Camera, Phone, Clock, Settings)
            if (!isKeyboardVisible) {
                QuickActionsDock(
                    language = uiState.settings.language,
                    onActionClick = viewModel::executeQuickAction,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            // 4. Transparent Error Banner (surfaces authentic Firebase/Mic errors with Retry)
            uiState.errorMessage?.let { err ->
                ErrorAlertBanner(
                    message = err,
                    canRetry = uiState.lastFailedPrompt != null,
                    retryLabel = strings.retry,
                    onRetry = viewModel::retryLastFailedPrompt,
                    onDismiss = viewModel::dismissError
                )
            }

            // 5. Chat Interface & Conversation History
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (uiState.messages.isEmpty() && uiState.streamingReply == null) {
                    EmptyJarvisWelcomePanel(
                        strings = strings,
                        onSelectPrompt = viewModel::sendUserMessage,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("chat_history_list"),
                        contentPadding = PaddingValues(top = 6.dp, bottom = 14.dp)
                    ) {
                        items(uiState.messages, key = { it.id }) { msg ->
                            ChatMessageBubble(
                                message = msg,
                                isSpeakingThis = uiState.isSpeaking && uiState.speakingMessageId == msg.id,
                                onSpeakToggle = { viewModel.speakMessage(msg) },
                                onCopy = {
                                    copyToClipboard(context, msg.content)
                                    Toast.makeText(context, strings.copiedToast, Toast.LENGTH_SHORT)
                                        .show()
                                }
                            )
                        }

                        uiState.streamingReply?.let { liveText ->
                            item(key = "jarvis_streaming_item") {
                                StreamingJarvisBubble(
                                    streamingText = liveText,
                                    thinkingLabel = strings.statusThinking
                                )
                            }
                        }
                    }
                }
            }

            // 6. Bottom Command Console (Text Input + Send + Glowing Mic Button)
            JarvisCommandBar(
                inputText = uiState.inputText,
                isListening = uiState.isListening,
                isGenerating = uiState.isGenerating,
                placeholder = strings.inputPlaceholder,
                onInputChanged = viewModel::onInputTextChanged,
                onSend = viewModel::sendCurrentInput,
                onMicToggle = ::triggerVoiceToggle
            )
        }

        // 7. Full-Screen Settings Overlay
        AnimatedVisibility(
            visible = uiState.showSettings,
            enter = fadeIn() + slideInVertically { it / 6 },
            exit = fadeOut() + slideOutVertically { it / 6 }
        ) {
            JarvisSettingsScreen(
                settings = uiState.settings,
                strings = strings,
                hindiVoiceAvailable = uiState.hindiVoiceAvailable,
                onSelectLanguage = viewModel::setLanguage,
                onAutoSpeakChange = viewModel::setAutoSpeak,
                onSpeechRateChange = viewModel::setSpeechRate,
                onSpeechPitchChange = viewModel::setSpeechPitch,
                onHonorificChange = viewModel::setHonorific,
                onOpenTtsSettings = viewModel::openDeviceTtsSettings,
                onClearHistory = viewModel::clearHistory,
                onClose = viewModel::closeSettings
            )
        }
    }
}

@Composable
private fun ArcReactorHudHeader(
    uiState: JarvisUiState,
    strings: JarvisStrings,
    isCompact: Boolean,
    onTapCore: () -> Unit,
    onStopSpeaking: () -> Unit
) {
    val caption = when {
        uiState.isListening && uiState.partialSpeechText.isNotBlank() ->
            "\"${uiState.partialSpeechText}\""
        uiState.isListening -> strings.listeningHint
        uiState.isSpeaking -> strings.statusSpeaking
        uiState.isGenerating -> strings.statusThinking
        else -> strings.tapOrbHint
    }

    if (isCompact) {
        Surface(
            color = DeepHudNavy.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.2f)),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ArcReactorCore(
                    coreState = uiState.coreState,
                    rmsLevel = uiState.micRmsLevel,
                    isCompact = true,
                    onTapCore = onTapCore
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (uiState.coreState) {
                            JarvisCoreState.LISTENING -> strings.statusListening
                            JarvisCoreState.THINKING -> strings.statusThinking
                            JarvisCoreState.SPEAKING -> strings.statusSpeaking
                            else -> strings.conversationTitle
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (uiState.isListening) ListeningEmerald else ArcCyan
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (uiState.isSpeaking) {
                    Surface(
                        onClick = onStopSpeaking,
                        shape = RoundedCornerShape(10.dp),
                        color = HudSurfaceElevated,
                        border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("stop_tts_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.StopCircle,
                                contentDescription = stringResource(R.string.cd_stop_speaking),
                                tint = ArcCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = strings.stopSpeaking,
                                style = MaterialTheme.typography.labelMedium,
                                color = ArcCyan
                            )
                        }
                    }
                }
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 4.dp, start = 16.dp, end = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ArcReactorCore(
                coreState = uiState.coreState,
                rmsLevel = uiState.micRmsLevel,
                isCompact = false,
                onTapCore = onTapCore
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = caption,
                style = MaterialTheme.typography.bodyMedium,
                color = if (uiState.isListening) ListeningEmerald else ArcCyan,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }
    }
}

@Composable
private fun EmptyJarvisWelcomePanel(
    strings: JarvisStrings,
    onSelectPrompt: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = strings.welcomeTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = strings.welcomeSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(18.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 4.dp)
        ) {
            items(strings.quickPrompts) { suggestion ->
                Surface(
                    onClick = { onSelectPrompt(suggestion) },
                    shape = RoundedCornerShape(14.dp),
                    color = HudSurfaceElevated.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, PlasmaBlue.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("suggestion_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = ArcCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun JarvisCommandBar(
    inputText: String,
    isListening: Boolean,
    isGenerating: Boolean,
    placeholder: String,
    onInputChanged: (String) -> Unit,
    onSend: () -> Unit,
    onMicToggle: () -> Unit
) {
    Surface(
        color = DeepHudNavy.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, DimHudLine.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = onInputChanged,
                placeholder = {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                maxLines = 3,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = HudSurface,
                    unfocusedContainerColor = HudSurface,
                    focusedBorderColor = ArcCyan,
                    unfocusedBorderColor = DimHudLine,
                    cursorColor = ArcCyan,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend() }),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input_field")
            )

            if (inputText.isNotBlank()) {
                IconButton(
                    onClick = onSend,
                    enabled = !isGenerating,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(ArcCyan, ElectricAzure)
                            )
                        )
                        .testTag("send_message_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.cd_send_button),
                        tint = ObsidianVoid
                    )
                }
            }

            // Dedicated glowing Microphone button for instant Hindi/English voice input
            IconButton(
                onClick = onMicToggle,
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(
                        brush = Brush.radialGradient(
                            colors = if (isListening) {
                                listOf(ListeningEmerald, ElectricAzure)
                            } else {
                                listOf(ArcCyan, ElectricAzure)
                            }
                        )
                    )
                    .border(
                        width = 1.5.dp,
                        color = if (isListening) ListeningEmerald else ArcCyan,
                        shape = CircleShape
                    )
                    .testTag("mic_voice_button")
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = stringResource(R.string.cd_mic_button),
                    tint = ObsidianVoid,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("JARVIS Reply", text))
}

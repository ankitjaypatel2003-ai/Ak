package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.superagent.SuperAgentHubScreen
import com.example.ui.superagent.SuperAgentModule
import com.example.ui.superagent.SuperAgentViewModel
import com.example.data.JarvisLanguage
import com.example.data.JarvisStrings
import com.example.data.stringsFor
import com.example.device.QuickAppAction
import com.example.ui.components.AiAgentsHubSheet
import com.example.ui.components.ArcReactorCore
import com.example.ui.components.ChatMessageBubble
import com.example.ui.components.ErrorAlertBanner
import com.example.ui.components.FirebaseUnavailableBanner
import com.example.firebase.FirebaseBootstrap
import com.example.firebase.FirebaseInitState
import com.example.data.ChatProvider
import com.example.ui.components.JarvisBottomNavBar
import com.example.ui.components.JarvisHudBackdrop
import com.example.ui.components.JarvisSettingsScreen
import com.example.ui.components.JarvisTopTelemetryBar
import com.example.ui.components.LiquidGlassGlyph
import com.example.ui.components.LiquidGlassIcon
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassTone
import com.example.ui.components.QuickActionsDock
import com.example.ui.components.ResearchScreen
import com.example.ui.components.StreamingJarvisBubble
import com.example.ui.components.StudioScreen
import com.example.ui.components.TasksMemoryScreen
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.DeepHudNavy
import com.example.ui.theme.DimHudLine
import com.example.ui.theme.ElectricAzure
import com.example.ui.theme.GlassFrostedBase
import com.example.ui.theme.GlassSpecular
import com.example.ui.theme.GlassViolet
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
    val superAgentViewModel: SuperAgentViewModel = viewModel()
    val superState by superAgentViewModel.uiState.collectAsStateWithLifecycle()
    val firebaseReport by FirebaseBootstrap.health.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val strings = stringsFor(uiState.settings.language)
    val listState = rememberLazyListState()

    LaunchedEffect(uiState.pendingSuperAgentRoute) {
        val route = uiState.pendingSuperAgentRoute ?: return@LaunchedEffect
        viewModel.consumeSuperAgentRoute()
        superAgentViewModel.openModule(SuperAgentModule.fromKey(route.first), route.second)
    }

    val isKeyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    val hasMicPermission = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startVoiceListening()
        } else {
            Toast.makeText(context, strings.micPermissionNeeded, Toast.LENGTH_LONG).show()
        }
    }

    val fallbackSpeechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()?.trim().orEmpty()
            if (spoken.isNotEmpty()) {
                viewModel.sendUserMessage(spoken)
            }
        }
    }

    LaunchedEffect(uiState.fallbackSpeechIntent) {
        val intent = uiState.fallbackSpeechIntent ?: return@LaunchedEffect
        viewModel.consumeFallbackSpeechIntent()
        try {
            fallbackSpeechLauncher.launch(intent)
        } catch (e: Exception) {
            Toast.makeText(context, strings.noMicRecognizerError, Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(uiState.statusToast) {
        val msg = uiState.statusToast ?: return@LaunchedEffect
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        viewModel.consumeStatusToast()
    }

    fun triggerVoiceToggle() {
        when {
            uiState.isListening -> viewModel.stopVoiceListening()
            uiState.isSpeaking -> viewModel.stopSpeaking()
            else -> {
                if (hasMicPermission) {
                    viewModel.startVoiceListening()
                } else {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        }
    }

    fun toggleContinuousMode() {
        val next = !uiState.settings.continuousVoice
        viewModel.setContinuousVoice(next)
        if (next && !uiState.isListening && !uiState.isSpeaking && !uiState.isGenerating) {
            if (hasMicPermission) {
                viewModel.startVoiceListening()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val totalChatItems = uiState.messages.size + if (uiState.streamingReply != null) 1 else 0
    LaunchedEffect(totalChatItems, uiState.streamingReply?.length, uiState.activeTab) {
        if (uiState.activeTab == JarvisTab.CHAT && totalChatItems > 0) {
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
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
        ) {
            // 1. Shared Top Telemetry Header
            val connectedCount = listOf(
                uiState.providerSettings.isMuseConnected,
                uiState.providerSettings.isWabiConnected
            ).count { it }
            JarvisTopTelemetryBar(
                coreState = uiState.coreState,
                language = uiState.settings.language,
                autoSpeak = uiState.settings.autoSpeak,
                strings = strings,
                onToggleLanguage = viewModel::toggleLanguage,
                onToggleAutoSpeak = { viewModel.setAutoSpeak(!uiState.settings.autoSpeak) },
                onOpenSettings = viewModel::openSettings,
                connectedAgentsCount = connectedCount,
                onOpenAgents = viewModel::openAgentsHub
            )

            // Live MK-VII Provider & Agents Strip (Muse AI + Wabi AI always visible!)
            if (!isKeyboardVisible) {
                LiveAgentTelemetryStrip(
                    uiState = uiState,
                    onOpenAgents = viewModel::openAgentsHub,
                    onOpenSettings = viewModel::openSettings
                )
            }

            HorizontalDivider(color = DimHudLine.copy(alpha = 0.55f))

            if (!firebaseReport.isReady &&
                firebaseReport.state != FirebaseInitState.INITIALIZING &&
                uiState.settings.chatProvider == ChatProvider.FIREBASE_FREE
            ) {
                FirebaseUnavailableBanner(
                    report = firebaseReport,
                    isHindi = uiState.settings.language == JarvisLanguage.HINDI,
                    onRetry = { FirebaseBootstrap.initializeSafely(context) },
                    onSwitchProvider = viewModel::openSettings
                )
            }

            // 2. Active Tab Content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (uiState.activeTab) {
                    JarvisTab.CHAT -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            val useCompactCore = uiState.messages.isNotEmpty() || isKeyboardVisible
                            ArcReactorHudHeader(
                                uiState = uiState,
                                strings = strings,
                                isCompact = useCompactCore,
                                onTapCore = ::triggerVoiceToggle,
                                onStopSpeaking = viewModel::stopSpeaking,
                                onToggleContinuous = ::toggleContinuousMode
                            )

                            if (!isKeyboardVisible) {
                                QuickActionsDock(
                                    language = uiState.settings.language,
                                    onActionClick = viewModel::executeQuickAction,
                                    modifier = Modifier.padding(vertical = 6.dp)
                                )
                            }

                            uiState.errorMessage?.let { err ->
                                ErrorAlertBanner(
                                    message = err,
                                    canRetry = uiState.lastFailedPrompt != null,
                                    retryLabel = strings.retry,
                                    onRetry = viewModel::retryLastFailedPrompt,
                                    onDismiss = viewModel::dismissError,
                                    switchProviderLabel = if (uiState.isQuotaError) strings.switchProviderBtn else null,
                                    onSwitchProvider = if (uiState.isQuotaError) viewModel::openSettings else null
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                if (uiState.messages.isEmpty() && uiState.streamingReply == null) {
                                    EmptyJarvisWelcomePanel(
                                        strings = strings,
                                        isHindi = uiState.settings.language == JarvisLanguage.HINDI,
                                        museConnected = uiState.providerSettings.isMuseConnected,
                                        wabiConnected = uiState.providerSettings.isWabiConnected,
                                        onSelectPrompt = viewModel::sendUserMessage,
                                        onOpenAgents = viewModel::openAgentsHub,
                                        onOpenStudio = { viewModel.selectTab(JarvisTab.STUDIO) },
                                        onStartVoice = ::triggerVoiceToggle,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    LazyColumn(
                                        state = listState,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("chat_history_list"),
                                        contentPadding = PaddingValues(top = 6.dp, bottom = 10.dp)
                                    ) {
                                        items(uiState.messages, key = { it.id }) { msg ->
                                            ChatMessageBubble(
                                                message = msg,
                                                isSpeakingThis = uiState.isSpeaking && uiState.speakingMessageId == msg.id,
                                                onSpeakToggle = { viewModel.speakMessage(msg) },
                                                onCopy = {
                                                    copyToClipboard(context, msg.content)
                                                    Toast.makeText(context, strings.copiedToast, Toast.LENGTH_SHORT).show()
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

                            JarvisCommandBar(
                                inputText = uiState.inputText,
                                isListening = uiState.isListening,
                                isGenerating = uiState.isGenerating,
                                placeholder = strings.inputPlaceholder,
                                onInputChanged = viewModel::onInputTextChanged,
                                onSend = viewModel::sendCurrentInput,
                                onMicToggle = ::triggerVoiceToggle,
                                onAttachMedia = { viewModel.selectTab(JarvisTab.STUDIO) }
                            )
                        }
                    }

                    JarvisTab.STUDIO -> {
                        StudioScreen(
                            studio = uiState.studio,
                            activeImageProvider = uiState.settings.imageProvider,
                            isHindi = uiState.settings.language == com.example.data.JarvisLanguage.HINDI,
                            strings = strings,
                            onSelectSubTab = viewModel::selectStudioSubTab,
                            onPhotoPromptChange = viewModel::onPhotoPromptChange,
                            onSelectAspect = viewModel::selectPhotoAspect,
                            onPickReferencePhoto = viewModel::attachReferencePhoto,
                            onClearReferencePhoto = viewModel::clearReferencePhoto,
                            onGeneratePhoto = viewModel::generatePhoto,
                            onSavePhoto = {
                                viewModel.saveGeneratedPhoto(strings.savedGalleryToast, strings.saveFailedToast)
                            },
                            onSharePhoto = { viewModel.shareGeneratedPhoto(strings.saveFailedToast) },
                            onUsePhotoInReel = { viewModel.sendPhotoToReelStudio(strings.sentToReelToast) },
                            onReelTopicChange = viewModel::onReelTopicChange,
                            onAddVideoPhotos = viewModel::addVideoPhotos,
                            onRemoveVideoPhotoAt = viewModel::removeVideoPhotoAt,
                            onClearReelBackground = viewModel::clearReelBackground,
                            onSelectVideoTheme = viewModel::setVideoTheme,
                            onSelectVideoMotion = viewModel::setVideoMotion,
                            onSelectVideoAspect = viewModel::setVideoAspect,
                            onSelectVideoFps = viewModel::setVideoFps,
                            onStartOfflineStoryboard = viewModel::startOfflineVideoStoryboard,
                            onGenerateReelScript = viewModel::generateReelScript,
                            onUpdateSceneCaption = viewModel::updateSceneCaption,
                            onUpdateSceneDuration = viewModel::updateSceneDuration,
                            onAddScene = viewModel::addEmptyScene,
                            onDeleteScene = viewModel::deleteScene,
                            onMoveScene = viewModel::moveScene,
                            onExportReel = viewModel::exportCurrentReel,
                            onPlayReel = viewModel::playExportedReel,
                            onShareReel = viewModel::shareExportedReel,
                            onSpeakReelScript = viewModel::speakReelScript,
                            onOpenProviderSettings = viewModel::openSettings,
                            onOpenExternalUrl = viewModel::openExternalUrl,
                            onExportSrt = viewModel::exportCurrentReelSrt
                        )
                    }

                    JarvisTab.HUB_360 -> {
                        SuperAgentHubScreen(
                            state = superState,
                            superVm = superAgentViewModel,
                            language = uiState.settings.language,
                            providerSettings = uiState.providerSettings,
                            onOpenAgentsHub = viewModel::openAgentsHub,
                            onOpenSettings = viewModel::openSettings,
                            onOpenStudioVideo = {
                                viewModel.selectStudioSubTab(1)
                                viewModel.selectTab(JarvisTab.STUDIO)
                            },
                            onSpeakText = viewModel::speakPlainText
                        )
                    }

                    JarvisTab.RESEARCH -> {
                        ResearchScreen(
                            query = uiState.researchQuery,
                            language = uiState.settings.language,
                            researchState = uiState.researchState,
                            history = uiState.researchHistory,
                            strings = strings,
                            onQueryChange = viewModel::onResearchQueryChange,
                            onSearch = viewModel::runWebResearch,
                            onOpenUrl = viewModel::openExternalUrl,
                            onOpenGoogle = viewModel::openGoogleSearch,
                            onSpeakSummary = viewModel::speakPlainText,
                            onSendToChat = viewModel::sendResearchToChat,
                            onOpenHistory = viewModel::openResearchHistoryItem
                        )
                    }

                    JarvisTab.TASKS -> {
                        TasksMemoryScreen(
                            tasks = uiState.tasks,
                            memories = uiState.memories,
                            isParsingTask = uiState.isParsingTask,
                            strings = strings,
                            onAddManualTask = viewModel::addManualTask,
                            onAddAiTask = viewModel::addAiParsedTask,
                            onToggleTask = viewModel::toggleTaskDone,
                            onDeleteTask = viewModel::deleteTask,
                            onClearCompleted = viewModel::clearCompletedTasks,
                            onTriggerAlarmForTask = viewModel::triggerAlarmForTask,
                            onTriggerCalendarForTask = viewModel::triggerCalendarForTask,
                            onMorningBriefing = viewModel::runMorningBriefing,
                            onStartFocusTimer = viewModel::startFocusTimer,
                            onSetMorningAlarm = viewModel::setMorningAlarm,
                            onOpenCalendar = { viewModel.executeQuickAction(QuickAppAction.CALENDAR) },
                            onAddMemory = viewModel::addMemory,
                            onDeleteMemory = viewModel::deleteMemory
                        )
                    }
                }
            }

            // 3. Persistent Bottom HUD Navigation Bar (auto-hidden when soft keyboard is up)
            if (!isKeyboardVisible) {
                JarvisBottomNavBar(
                    activeTab = uiState.activeTab,
                    strings = strings,
                    onSelectTab = viewModel::selectTab
                )
            }
        }

        // 4. Full-Screen Settings & System Status Overlay
        AnimatedVisibility(
            visible = uiState.showSettings,
            enter = fadeIn() + slideInVertically { it / 6 },
            exit = fadeOut() + slideOutVertically { it / 6 }
        ) {
            JarvisSettingsScreen(
                settings = uiState.settings,
                storedKeys = uiState.storedKeys,
                strings = strings,
                hindiVoiceAvailable = uiState.hindiVoiceAvailable,
                micPermissionGranted = hasMicPermission,
                speechServiceAvailable = uiState.speechServiceAvailable,
                onSelectLanguage = viewModel::setLanguage,
                onSelectChatProvider = viewModel::setChatProvider,
                onSelectImageProvider = viewModel::setImageProvider,
                onSelectVideoProvider = viewModel::setVideoProvider,
                onSaveKeysAndModels = { keys, gModel, grModel, orModel, hfModel ->
                    viewModel.saveProviderKeysAndModels(
                        keys = keys,
                        geminiModel = gModel,
                        groqModel = grModel,
                        openRouterModel = orModel,
                        hfImageModel = hfModel,
                        toastText = strings.keysSavedToast
                    )
                },
                onClearKeys = { viewModel.clearAllProviderKeys(strings.keysClearedToast) },
                onAutoSpeakChange = viewModel::setAutoSpeak,
                onContinuousVoiceChange = viewModel::setContinuousVoice,
                onSpeechRateChange = viewModel::setSpeechRate,
                onSpeechPitchChange = viewModel::setSpeechPitch,
                onHonorificChange = viewModel::setHonorific,
                onOpenTtsSettings = viewModel::openDeviceTtsSettings,
                onOpenAppSettings = viewModel::openAppSettings,
                onClearHistory = viewModel::clearHistory,
                onClose = viewModel::closeSettings,
                onOpenAgentsHub = {
                    viewModel.closeSettings()
                    viewModel.openAgentsHub()
                }
            )
        }

        // 5. Full-Screen AI Agents Connector Hub (Muse AI & Wabi AI)
        AnimatedVisibility(
            visible = uiState.showAgentsHub,
            enter = fadeIn() + slideInVertically { it / 6 },
            exit = fadeOut() + slideOutVertically { it / 6 }
        ) {
            AiAgentsHubSheet(
                settings = uiState.settings,
                storedKeys = uiState.storedKeys,
                museBusy = uiState.museBusy,
                museStatus = uiState.museStatus,
                wabiBusy = uiState.wabiBusy,
                wabiStatus = uiState.wabiStatus,
                onSaveMuse = { key, model, activate ->
                    viewModel.saveMuseAgentConfig(
                        apiKey = key,
                        modelId = model,
                        activateAsChat = activate,
                        toastText = if (uiState.settings.language == JarvisLanguage.HINDI) {
                            "Muse AI एजेंट सुरक्षित सेव हुआ"
                        } else {
                            "Muse AI Agent saved & activated"
                        }
                    )
                },
                onTestMuse = viewModel::testMuseAgent,
                onSaveWabi = { key, phoneId, recipient ->
                    viewModel.saveWabiAgentConfig(
                        apiKey = key,
                        phoneNumberId = phoneId,
                        defaultRecipient = recipient,
                        toastText = if (uiState.settings.language == JarvisLanguage.HINDI) {
                            "Wabi AI सेटिंग्स सुरक्षित सेव हुईं"
                        } else {
                            "Wabi AI config saved securely"
                        }
                    )
                },
                onSendWabiMessage = viewModel::sendWabiQuickMessage,
                onOpenUrl = viewModel::openExternalUrl,
                onOpenFullSettings = viewModel::openSettings,
                onClose = viewModel::closeAgentsHub
            )
        }
    }
}

@Composable
private fun LiveAgentTelemetryStrip(
    uiState: JarvisUiState,
    onOpenAgents: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val hi = uiState.settings.language == JarvisLanguage.HINDI
    val museOn = uiState.providerSettings.isMuseConnected
    val wabiOn = uiState.providerSettings.isWabiConnected

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            TelemetryMiniPill(
                label = "AI: ${if (hi) uiState.settings.chatProvider.titleHi else uiState.settings.chatProvider.titleEn}",
                dotColor = ArcCyan,
                testTag = "strip_chat_provider",
                onClick = onOpenSettings
            )
        }
        item {
            TelemetryMiniPill(
                label = if (museOn) "Muse AI • ON" else if (hi) "Muse AI जोड़ें" else "Connect Muse AI",
                dotColor = if (museOn) ListeningEmerald else AlertCoral,
                testTag = "strip_muse_agent",
                onClick = onOpenAgents
            )
        }
        item {
            TelemetryMiniPill(
                label = if (wabiOn) "Wabi AI • ON" else if (hi) "Wabi AI जोड़ें" else "Connect Wabi AI",
                dotColor = if (wabiOn) ListeningEmerald else PlasmaBlue,
                testTag = "strip_wabi_agent",
                onClick = onOpenAgents
            )
        }
        item {
            TelemetryMiniPill(
                label = if (hi) "इमेज: फ़्री Flux" else "Img: Free Flux",
                dotColor = ListeningEmerald,
                testTag = "strip_image_provider",
                onClick = onOpenSettings
            )
        }
    }
}

@Composable
private fun TelemetryMiniPill(
    label: String,
    dotColor: androidx.compose.ui.graphics.Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = HudSurface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.4f)),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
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
    onStopSpeaking: () -> Unit,
    onToggleContinuous: () -> Unit
) {
    val caption = when {
        uiState.isListening && uiState.partialSpeechText.isNotBlank() ->
            "\"${uiState.partialSpeechText}\""
        uiState.isListening -> strings.listeningHint
        uiState.isSpeaking -> strings.statusSpeaking
        uiState.isGenerating -> strings.statusThinking
        uiState.settings.continuousVoice -> strings.continuousHint
        else -> strings.tapOrbHint
    }

    if (isCompact) {
        Surface(
            color = DeepHudNavy.copy(alpha = 0.72f),
            border = BorderStroke(
                1.dp,
                if (uiState.settings.continuousVoice) ListeningEmerald.copy(alpha = 0.45f)
                else ArcCyan.copy(alpha = 0.2f)
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ArcReactorCore(
                    coreState = uiState.coreState,
                    rmsLevel = uiState.micRmsLevel,
                    isCompact = true,
                    onTapCore = onTapCore
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            uiState.isListening -> strings.statusListening
                            uiState.isGenerating -> strings.statusThinking
                            uiState.isSpeaking -> strings.statusSpeaking
                            uiState.settings.continuousVoice -> strings.statusHandsFree
                            else -> strings.conversationTitle
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (uiState.isListening || uiState.settings.continuousVoice) ListeningEmerald else ArcCyan
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.bodySmall,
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
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LiquidGlassIcon(
                                glyph = LiquidGlassGlyph.STOP,
                                contentDescription = stringResource(R.string.cd_stop_speaking),
                                size = 20.dp,
                                tone = LiquidGlassTone.CORAL,
                                showLens = false
                            )
                            Text(strings.stopSpeaking, style = MaterialTheme.typography.labelMedium, color = ArcCyan)
                        }
                    }
                } else {
                    ContinuousVoiceChip(
                        active = uiState.settings.continuousVoice,
                        label = strings.continuousLabel,
                        onClick = onToggleContinuous
                    )
                }
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 2.dp, start = 16.dp, end = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ArcReactorCore(
                coreState = uiState.coreState,
                rmsLevel = uiState.micRmsLevel,
                isCompact = false,
                onTapCore = onTapCore
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (uiState.isListening || uiState.settings.continuousVoice) ListeningEmerald else ArcCyan,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                ContinuousVoiceChip(
                    active = uiState.settings.continuousVoice,
                    label = strings.continuousLabel,
                    onClick = onToggleContinuous
                )
            }
        }
    }
}

@Composable
private fun ContinuousVoiceChip(
    active: Boolean,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (active) ListeningEmerald.copy(alpha = 0.16f) else HudSurfaceElevated,
        border = BorderStroke(
            width = 1.dp,
            color = if (active) ListeningEmerald else DimHudLine
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("continuous_voice_chip")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LiquidGlassIcon(
                glyph = LiquidGlassGlyph.VOICE_ASSISTANT,
                contentDescription = stringResource(R.string.cd_continuous_mode),
                size = 20.dp,
                tone = if (active) LiquidGlassTone.EMERALD else LiquidGlassTone.ICE,
                showLens = false,
                isListening = active
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) ListeningEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun EmptyJarvisWelcomePanel(
    strings: JarvisStrings,
    isHindi: Boolean,
    museConnected: Boolean,
    wabiConnected: Boolean,
    onSelectPrompt: (String) -> Unit,
    onOpenAgents: () -> Unit,
    onOpenStudio: () -> Unit,
    onStartVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = strings.welcomeTitle,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))

        // Tactical 2x2 Liquid Glass Bento Command Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BentoHudTile(
                title = "Muse AI",
                subtitle = if (museConnected) (if (isHindi) "कनेक्टेड" else "Connected") else (if (isHindi) "कनेक्ट करें" else "Tap to connect"),
                glyph = LiquidGlassGlyph.ONLINE_AI,
                tone = LiquidGlassTone.CYAN,
                accent = ArcCyan,
                isActive = museConnected,
                testTag = "bento_muse_ai",
                onClick = onOpenAgents,
                modifier = Modifier.weight(1f)
            )
            BentoHudTile(
                title = "Wabi AI",
                subtitle = if (wabiConnected) (if (isHindi) "कनेक्टेड" else "Connected") else (if (isHindi) "कनेक्ट करें" else "Tap to connect"),
                glyph = LiquidGlassGlyph.WABI_CHAT,
                tone = LiquidGlassTone.EMERALD,
                accent = ListeningEmerald,
                isActive = wabiConnected,
                testTag = "bento_wabi_ai",
                onClick = onOpenAgents,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BentoHudTile(
                title = if (isHindi) "फ़्री स्टूडियो" else "Free Studio",
                subtitle = if (isHindi) "फ़ोटो + MP4 एडिटर" else "Photo + MP4 Editor",
                glyph = LiquidGlassGlyph.VIDEO_GENERATOR,
                tone = LiquidGlassTone.VIOLET,
                accent = GlassViolet,
                isActive = false,
                testTag = "bento_studio",
                onClick = onOpenStudio,
                modifier = Modifier.weight(1f)
            )
            BentoHudTile(
                title = if (isHindi) "बोलें" else "Voice HUD",
                subtitle = if (isHindi) "हिन्दी / English" else "Hindi / English",
                glyph = LiquidGlassGlyph.MICROPHONE,
                tone = LiquidGlassTone.HYBRID,
                accent = ArcCyan,
                isActive = false,
                testTag = "bento_voice",
                onClick = onStartVoice,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(strings.quickPrompts) { suggestion ->
                Surface(
                    onClick = { onSelectPrompt(suggestion) },
                    shape = RoundedCornerShape(14.dp),
                    color = GlassFrostedBase.copy(alpha = 0.44f),
                    border = BorderStroke(
                        1.dp,
                        Brush.linearGradient(listOf(ArcCyan.copy(alpha = 0.35f), GlassViolet.copy(alpha = 0.35f)))
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("suggestion_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LiquidGlassIcon(
                            glyph = LiquidGlassGlyph.HUB,
                            contentDescription = null,
                            size = 18.dp,
                            tone = LiquidGlassTone.CYAN,
                            showLens = false
                        )
                        Text(suggestion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}

@Composable
private fun BentoHudTile(
    title: String,
    subtitle: String,
    glyph: LiquidGlassGlyph,
    tone: LiquidGlassTone,
    accent: androidx.compose.ui.graphics.Color,
    isActive: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = GlassFrostedBase.copy(alpha = 0.44f),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(
                    GlassSpecular.copy(alpha = 0.34f),
                    accent.copy(alpha = if (isActive) 0.72f else 0.42f),
                    GlassViolet.copy(alpha = 0.30f)
                )
            )
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(accent.copy(alpha = 0.14f), GlassViolet.copy(alpha = 0.05f))
                    )
                )
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LiquidGlassIcon(
                glyph = glyph,
                contentDescription = title,
                size = 38.dp,
                tone = tone,
                showLens = true,
                isSelected = isActive,
                floating = isActive
            )
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    onMicToggle: () -> Unit,
    onAttachMedia: () -> Unit
) {
    Surface(
        color = GlassFrostedBase.copy(alpha = 0.56f),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(listOf(GlassSpecular.copy(alpha = 0.25f), ArcCyan.copy(alpha = 0.35f), GlassViolet.copy(alpha = 0.32f)))
        ),
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LiquidGlassIconButton(
                glyph = LiquidGlassGlyph.ATTACHMENTS,
                contentDescription = stringResource(R.string.cd_pick_photo),
                onClick = onAttachMedia,
                lensSize = 38.dp,
                tone = LiquidGlassTone.VIOLET,
                isCircle = true,
                modifier = Modifier.testTag("chat_attach_button")
            )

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
                    focusedContainerColor = HudSurface.copy(alpha = 0.72f),
                    unfocusedContainerColor = HudSurface.copy(alpha = 0.52f),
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
                LiquidGlassIconButton(
                    glyph = LiquidGlassGlyph.SEND,
                    contentDescription = stringResource(R.string.cd_send_button),
                    onClick = onSend,
                    enabled = !isGenerating,
                    lensSize = 42.dp,
                    tone = LiquidGlassTone.CYAN,
                    isCircle = true,
                    isSelected = !isGenerating,
                    isProcessing = isGenerating,
                    modifier = Modifier.testTag("send_message_button")
                )
            }

            LiquidGlassIconButton(
                glyph = if (isListening) LiquidGlassGlyph.STOP else LiquidGlassGlyph.MICROPHONE,
                contentDescription = stringResource(R.string.cd_mic_button),
                onClick = onMicToggle,
                lensSize = 44.dp,
                tone = if (isListening) LiquidGlassTone.EMERALD else LiquidGlassTone.HYBRID,
                isCircle = true,
                isSelected = isListening,
                isListening = isListening,
                modifier = Modifier.testTag("mic_voice_button")
            )
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("JARVIS Reply", text))
}

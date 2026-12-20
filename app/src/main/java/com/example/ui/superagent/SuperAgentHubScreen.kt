package com.example.ui.superagent

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.ui.theme.GlassFrostedBase
import com.example.ui.theme.GlassSpecular
import com.example.ui.theme.GlassViolet
import com.example.ui.theme.HudSurface
import com.example.ui.theme.HudSurfaceElevated
import com.example.ui.theme.ListeningEmerald
import com.example.ui.theme.ObsidianVoid

@Composable
fun SuperAgentHubScreen(
    state: SuperAgentUiState,
    superVm: SuperAgentViewModel,
    language: JarvisLanguage,
    providerSettings: ProviderSettings,
    onOpenAgentsHub: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStudioVideo: () -> Unit,
    onSpeakText: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isHindi = language == JarvisLanguage.HINDI

    LaunchedEffect(providerSettings.isMuseConnected, providerSettings.isWabiConnected) {
        superVm.syncLiveAccountStatuses(
            museConnected = providerSettings.isMuseConnected,
            wabiConnected = providerSettings.isWabiConnected
        )
    }

    if (state.activeModule != SuperAgentModule.HUB) {
        BackHandler { superVm.backToHub() }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (state.activeModule != SuperAgentModule.HUB) {
                SuperAgentModuleHeader(
                    module = state.activeModule,
                    isHindi = isHindi,
                    onBack = superVm::backToHub
                )
            }

            if (state.isBusy || state.latestStatus != null || state.latestError != null) {
                LiquidGlassStatusBanner(
                    isBusy = state.isBusy,
                    busyLabel = state.busyLabel,
                    status = state.latestStatus,
                    error = state.latestError,
                    onDismiss = superVm::clearMessages
                )
            }

            when (state.activeModule) {
                SuperAgentModule.HUB -> HubOverviewGrid(
                    state = state,
                    isHindi = isHindi,
                    onSelectModule = { superVm.openModule(it) },
                    onOpenStudioVideo = onOpenStudioVideo
                )
                SuperAgentModule.SOCIAL -> SocialAutomationScreen(
                    state = state,
                    superVm = superVm,
                    language = language,
                    providerSettings = providerSettings
                )
                SuperAgentModule.WRITING -> WritingStudioScreen(
                    state = state,
                    superVm = superVm,
                    language = language,
                    providerSettings = providerSettings,
                    onSpeakText = onSpeakText
                )
                SuperAgentModule.WEBSITE -> WebsiteBuilderScreen(
                    state = state,
                    superVm = superVm,
                    isHindi = isHindi,
                    providerSettings = providerSettings
                )
                SuperAgentModule.TRAVEL -> TravelBookingScreen(
                    state = state,
                    superVm = superVm,
                    isHindi = isHindi
                )
                SuperAgentModule.FOOD -> FoodOrderingScreen(
                    state = state,
                    superVm = superVm,
                    isHindi = isHindi
                )
                SuperAgentModule.MUSIC -> MusicPlayerScreen(
                    state = state,
                    superVm = superVm,
                    isHindi = isHindi
                )
                SuperAgentModule.AUTOMATION -> AutomationEngineScreen(
                    state = state,
                    superVm = superVm,
                    isHindi = isHindi
                )
                SuperAgentModule.ACCOUNTS -> AccountsCenterScreen(
                    state = state,
                    superVm = superVm,
                    language = language,
                    providerSettings = providerSettings,
                    onOpenAgentsHub = onOpenAgentsHub
                )
                SuperAgentModule.MODELS -> AiModelsUsageScreen(
                    state = state,
                    superVm = superVm,
                    isHindi = isHindi,
                    providerSettings = providerSettings,
                    onOpenSettings = onOpenSettings
                )
            }
        }

        state.pendingConfirmation?.let { pending ->
            ConfirmationGateDialog(
                action = pending,
                isHindi = isHindi,
                onConfirm = superVm::confirmPendingAction,
                onDismiss = superVm::dismissConfirmation
            )
        }
    }
}

@Composable
private fun HubOverviewGrid(
    state: SuperAgentUiState,
    isHindi: Boolean,
    onSelectModule: (SuperAgentModule) -> Unit,
    onOpenStudioVideo: () -> Unit
) {
    val modules = SuperAgentModule.entries.filter { it != SuperAgentModule.HUB }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Hero glass banner
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = GlassFrostedBase.copy(alpha = 0.56f),
            border = BorderStroke(
                1.dp,
                Brush.linearGradient(listOf(GlassSpecular.copy(alpha = 0.35f), ArcCyan.copy(alpha = 0.55f), GlassViolet.copy(alpha = 0.55f)))
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .background(Brush.horizontalGradient(listOf(ArcCyan.copy(alpha = 0.14f), GlassViolet.copy(alpha = 0.14f))))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LiquidGlassIcon(
                    glyph = LiquidGlassGlyph.HUB,
                    contentDescription = "AI 360 Super Agent",
                    size = 44.dp,
                    tone = LiquidGlassTone.HYBRID,
                    isSelected = true,
                    floating = true
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isHindi) "MY PERSONAL AI 360" else "MY PERSONAL AI 360",
                        style = MaterialTheme.typography.titleMedium,
                        color = ArcCyan,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isHindi) {
                            "सोशल • राइटिंग • वेबसाइट • ट्रेन • फ़ूड • म्यूज़िक • ऑटोमेशन"
                        } else {
                            "Social • Writing • Web • Travel • Food • Music • Automation"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                }
                Surface(
                    onClick = onOpenStudioVideo,
                    shape = RoundedCornerShape(12.dp),
                    color = GlassViolet.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, GlassViolet.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("hub_shortcut_video_studio")
                ) {
                    Text(
                        text = if (isHindi) "वीडियो" else "Video",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Honest live count row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MiniStatPill(if (isHindi) "पोस्ट" else "Posts", state.socialPosts.size, ArcCyan, Modifier.weight(1f))
            MiniStatPill(if (isHindi) "लेख" else "Docs", state.writingDocs.size, GlassViolet, Modifier.weight(1f))
            MiniStatPill(if (isHindi) "साइट्स" else "Sites", state.webProjects.size, ListeningEmerald, Modifier.weight(1f))
            MiniStatPill(if (isHindi) "जॉब्स" else "Jobs", state.automationJobs.size, ArcCyan, Modifier.weight(1f))
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("super_agent_hub_grid"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            items(modules, key = { it.key }) { mod ->
                HubModuleCard(
                    module = mod,
                    isHindi = isHindi,
                    onClick = { onSelectModule(mod) }
                )
            }
        }
    }
}

@Composable
private fun MiniStatPill(label: String, count: Int, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = HudSurface.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(count.toString(), style = MaterialTheme.typography.titleSmall, color = accent, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun HubModuleCard(
    module: SuperAgentModule,
    isHindi: Boolean,
    onClick: () -> Unit
) {
    val (glyph, tone, accent) = when (module) {
        SuperAgentModule.SOCIAL -> Triple(LiquidGlassGlyph.SHARE, LiquidGlassTone.VIOLET, GlassViolet)
        SuperAgentModule.WRITING -> Triple(LiquidGlassGlyph.EDIT_NOTE, LiquidGlassTone.CYAN, ArcCyan)
        SuperAgentModule.WEBSITE -> Triple(LiquidGlassGlyph.ONLINE_AI, LiquidGlassTone.HYBRID, ArcCyan)
        SuperAgentModule.TRAVEL -> Triple(LiquidGlassGlyph.MAP, LiquidGlassTone.EMERALD, ListeningEmerald)
        SuperAgentModule.FOOD -> Triple(LiquidGlassGlyph.TIPS, LiquidGlassTone.CORAL, AlertCoral)
        SuperAgentModule.MUSIC -> Triple(LiquidGlassGlyph.MUSIC, LiquidGlassTone.VIOLET, GlassViolet)
        SuperAgentModule.AUTOMATION -> Triple(LiquidGlassGlyph.BOLT, LiquidGlassTone.CYAN, ArcCyan)
        SuperAgentModule.ACCOUNTS -> Triple(LiquidGlassGlyph.SECURITY, LiquidGlassTone.EMERALD, ListeningEmerald)
        SuperAgentModule.MODELS -> Triple(LiquidGlassGlyph.MODEL_SELECTOR, LiquidGlassTone.HYBRID, GlassViolet)
        SuperAgentModule.HUB -> Triple(LiquidGlassGlyph.HUB, LiquidGlassTone.CYAN, ArcCyan)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = GlassFrostedBase.copy(alpha = 0.48f),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(listOf(GlassSpecular.copy(alpha = 0.28f), accent.copy(alpha = 0.50f), GlassViolet.copy(alpha = 0.28f)))
        ),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("hub_card_${module.key.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.12f), Color.Transparent)))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassIcon(glyph = glyph, contentDescription = module.titleEn, size = 38.dp, tone = tone, showLens = true)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.16f),
                    border = BorderStroke(0.8.dp, accent.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = if (isHindi) module.badgeHi else module.badgeEn,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = if (isHindi) module.titleHi else module.titleEn,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (isHindi) module.subtitleHi else module.subtitleEn,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun SuperAgentModuleHeader(
    module: SuperAgentModule,
    isHindi: Boolean,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LiquidGlassIconButton(
            glyph = LiquidGlassGlyph.BACK,
            contentDescription = if (isHindi) "वापस 360 हब" else "Back to AI 360 Hub",
            onClick = onBack,
            lensSize = 40.dp,
            tone = LiquidGlassTone.CYAN,
            modifier = Modifier.testTag("super_agent_back_button")
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isHindi) module.titleHi else module.titleEn,
                style = MaterialTheme.typography.titleMedium,
                color = ArcCyan,
                maxLines = 1
            )
            Text(
                text = if (isHindi) module.subtitleHi else module.subtitleEn,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun LiquidGlassStatusBanner(
    isBusy: Boolean,
    busyLabel: String,
    status: String?,
    error: String?,
    onDismiss: () -> Unit
) {
    val accent = when {
        error != null -> AlertCoral
        isBusy -> ArcCyan
        else -> ListeningEmerald
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = HudSurfaceElevated.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isBusy) {
                CircularProgressIndicator(color = ArcCyan, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
            } else {
                LiquidGlassIcon(
                    glyph = if (error != null) LiquidGlassGlyph.WARNING else LiquidGlassGlyph.CHECK,
                    contentDescription = null,
                    size = 20.dp,
                    tone = if (error != null) LiquidGlassTone.CORAL else LiquidGlassTone.EMERALD,
                    showLens = false
                )
            }
            Text(
                text = error ?: if (isBusy) busyLabel else status.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = accent,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!isBusy) {
                TextButton(onClick = onDismiss) { Text("OK", color = accent) }
            }
        }
    }
}

@Composable
internal fun SuperAgentChip(
    label: String,
    selected: Boolean,
    accent: Color = ArcCyan,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accent.copy(alpha = 0.18f) else HudSurfaceElevated,
        border = BorderStroke(1.dp, if (selected) accent else DimHudLine),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ConfirmationGateDialog(
    action: PendingConfirmationAction,
    isHindi: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HudSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassIcon(
                    glyph = if (action.isDestructive) LiquidGlassGlyph.WARNING else LiquidGlassGlyph.SECURITY,
                    contentDescription = null,
                    size = 26.dp,
                    tone = if (action.isDestructive) LiquidGlassTone.CORAL else LiquidGlassTone.EMERALD
                )
                Text(action.title, color = if (action.isDestructive) AlertCoral else ArcCyan)
            }
        },
        text = {
            Text(action.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (action.isDestructive) AlertCoral else ListeningEmerald,
                    contentColor = ObsidianVoid
                ),
                modifier = Modifier.testTag("confirmation_gate_confirm")
            ) {
                Text(action.confirmLabel)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, DimHudLine),
                modifier = Modifier.testTag("confirmation_gate_cancel")
            ) {
                Text(if (isHindi) "रद्द करें" else "Cancel", color = MaterialTheme.colorScheme.onSurface)
            }
        }
    )
}

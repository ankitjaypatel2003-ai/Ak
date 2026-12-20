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
import androidx.compose.material3.Switch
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
fun MusicPlayerScreen(
    state: SuperAgentUiState,
    superVm: SuperAgentViewModel,
    isHindi: Boolean
) {
    var songQuery by remember { mutableStateOf(state.pendingRoutePrefill) }
    var playlistName by remember { mutableStateOf("") }
    var playlistNotes by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Real AudioManager volume controls
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = HudSurface,
            border = BorderStroke(1.dp, GlassViolet.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassIcon(LiquidGlassGlyph.MUSIC, null, size = 28.dp, tone = LiquidGlassTone.VIOLET)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (isHindi) "मीडिया वॉल्यूम कंट्रोल" else "Real Device Volume Control", style = MaterialTheme.typography.titleSmall, color = ArcCyan)
                        Text("${state.mediaVolumePercent}%", style = MaterialTheme.typography.labelLarge, color = ListeningEmerald)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { superVm.adjustVolume(-1) },
                        border = BorderStroke(1.dp, ArcCyan),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("music_vol_down")
                    ) { Text("Vol -", color = ArcCyan) }
                    OutlinedButton(
                        onClick = superVm::toggleMute,
                        border = BorderStroke(1.dp, AlertCoral),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("music_mute")
                    ) { Text(if (isHindi) "म्यूट" else "Mute", color = AlertCoral) }
                    OutlinedButton(
                        onClick = { superVm.adjustVolume(1) },
                        border = BorderStroke(1.dp, ListeningEmerald),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("music_vol_up")
                    ) { Text("Vol +", color = ListeningEmerald) }
                }
            }
        }

        // Song Search & Play Intent
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = HudSurface,
            border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = songQuery,
                    onValueChange = { songQuery = it },
                    label = { Text(if (isHindi) "गाना / आर्टिस्ट / मूड" else "Song, artist, or mood") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ArcCyan, unfocusedBorderColor = DimHudLine),
                    modifier = Modifier.fillMaxWidth().testTag("music_query_input")
                )
                Button(
                    onClick = { superVm.playMusicQuery(songQuery) },
                    colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("music_play_button")
                ) {
                    LiquidGlassIcon(LiquidGlassGlyph.PLAY, null, size = 20.dp, tone = LiquidGlassTone.ICE, showLens = false)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isHindi) "म्यूज़िक ऐप में चलाएँ" else "Search & Play on Device")
                }
            }
        }

        // Local Playlist Manager
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = HudSurface,
            border = BorderStroke(1.dp, DimHudLine),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (isHindi) "नई लोकल प्लेलिस्ट बनाएँ" else "Create Saved Playlist Shortcut", style = MaterialTheme.typography.titleSmall, color = GlassViolet)
                OutlinedTextField(
                    value = playlistName,
                    onValueChange = { playlistName = it },
                    label = { Text(if (isHindi) "प्लेलिस्ट नाम" else "Playlist Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GlassViolet, unfocusedBorderColor = DimHudLine),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = playlistNotes,
                    onValueChange = { playlistNotes = it },
                    label = { Text(if (isHindi) "मूड / ट्रैक नोट्स" else "Notes / favorite tracks") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GlassViolet, unfocusedBorderColor = DimHudLine),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        superVm.addPlaylist(playlistName, songQuery.ifBlank { playlistName }, playlistNotes)
                        playlistName = ""
                        playlistNotes = ""
                    },
                    enabled = playlistName.isNotBlank(),
                    border = BorderStroke(1.dp, GlassViolet),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text(if (isHindi) "प्लेलिस्ट सेव करें" else "Save Playlist", color = GlassViolet) }
            }
        }

        state.musicPlaylists.forEach { pl ->
            Surface(
                onClick = { superVm.playMusicQuery(pl.query) },
                shape = RoundedCornerShape(12.dp),
                color = HudSurfaceElevated,
                border = BorderStroke(1.dp, DimHudLine),
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidGlassIcon(LiquidGlassGlyph.PLAY, null, size = 24.dp, tone = LiquidGlassTone.VIOLET, showLens = false)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(pl.name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                        Text(pl.trackNotes.ifBlank { pl.query }, style = MaterialTheme.typography.labelSmall, color = ArcCyan)
                    }
                    LiquidGlassIconButton(
                        glyph = LiquidGlassGlyph.DELETE,
                        contentDescription = "Delete playlist",
                        onClick = { superVm.deletePlaylist(pl) },
                        lensSize = 32.dp,
                        tone = LiquidGlassTone.CORAL
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
fun AutomationEngineScreen(
    state: SuperAgentUiState,
    superVm: SuperAgentViewModel,
    isHindi: Boolean
) {
    var title by remember { mutableStateOf("") }
    var schedule by remember { mutableStateOf("Daily 8:00 PM") }
    var actionType by remember { mutableStateOf("SOCIAL_POST") }
    var recurring by remember { mutableStateOf(true) }
    var requiresApproval by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = HudSurface,
            border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (isHindi) "नया ऑटोमेशन नियम जोड़ें" else "Add Automation Job", style = MaterialTheme.typography.titleSmall, color = ArcCyan)
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isHindi) "जॉब नाम" else "Job Title") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ArcCyan, unfocusedBorderColor = DimHudLine),
                    modifier = Modifier.fillMaxWidth().testTag("automation_title_input")
                )
                OutlinedTextField(
                    value = schedule,
                    onValueChange = { schedule = it },
                    label = { Text(if (isHindi) "शेड्यूल (उदा. Daily 8 PM)" else "Schedule Label") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ArcCyan, unfocusedBorderColor = DimHudLine),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("SOCIAL_POST", "WRITING_BACKUP", "TRAVEL_CHECK").forEach { type ->
                        SuperAgentChip(
                            label = type.substringBefore("_"),
                            selected = actionType == type,
                            accent = GlassViolet,
                            onClick = { actionType = type },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(if (isHindi) "दोहराएँ (Recurring)" else "Recurring", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    Switch(checked = recurring, onCheckedChange = { recurring = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(if (isHindi) "रन से पहले पुष्टि ज़रूरी" else "Require Approval Before Run", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = ListeningEmerald)
                    Switch(checked = requiresApproval, onCheckedChange = { requiresApproval = it })
                }
                Button(
                    onClick = {
                        superVm.addAutomationJob(title, actionType, schedule, recurring, requiresApproval)
                        title = ""
                    },
                    enabled = title.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = ObsidianVoid),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("automation_add_button")
                ) { Text(if (isHindi) "क्यू में जोड़ें" else "Add to Queue") }
            }
        }

        Text(if (isHindi) "इतिहास व मंज़ूरी नियंत्रण" else "Jobs Queue & Execution History", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        state.automationJobs.forEach { job ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = HudSurfaceElevated,
                border = BorderStroke(1.dp, if (job.status == "SUCCESS") ListeningEmerald.copy(alpha = 0.5f) else DimHudLine),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(job.title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                            Text("${job.actionType} • ${job.scheduleLabel} • ${job.status}", style = MaterialTheme.typography.labelSmall, color = ArcCyan)
                        }
                        LiquidGlassIconButton(
                            glyph = LiquidGlassGlyph.DELETE,
                            contentDescription = "Delete job",
                            onClick = { superVm.deleteAutomationJob(job) },
                            lensSize = 32.dp,
                            tone = LiquidGlassTone.CORAL
                        )
                    }
                    if (job.lastRunLog.isNotBlank()) {
                        Text(job.lastRunLog, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                if (job.requiresApproval) {
                                    superVm.requestConfirmation(
                                        PendingConfirmationAction(
                                            title = if (isHindi) "ऑटोमेशन रन करें?" else "Confirm Automation Run",
                                            summary = "${job.title} (${job.actionType})",
                                            confirmLabel = if (isHindi) "रन करें" else "Run Now",
                                            onConfirm = { superVm.executeAutomationJob(job) }
                                        )
                                    )
                                } else {
                                    superVm.executeAutomationJob(job)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ListeningEmerald, contentColor = ObsidianVoid),
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) { Text(if (isHindi) "रन" else "Run", maxLines = 1) }
                        OutlinedButton(
                            onClick = { superVm.retryAutomationJob(job) },
                            border = BorderStroke(1.dp, ArcCyan),
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) { Text("Retry (${job.retryCount})", color = ArcCyan, maxLines = 1) }
                        OutlinedButton(
                            onClick = { superVm.toggleJobApproval(job) },
                            border = BorderStroke(1.dp, GlassViolet),
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) { Text(if (job.requiresApproval) "Gate ON" else "Auto", color = GlassViolet, maxLines = 1) }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

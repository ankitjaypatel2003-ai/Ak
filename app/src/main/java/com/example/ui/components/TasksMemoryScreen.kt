package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AssistantTaskEntity
import com.example.data.JarvisStrings
import com.example.data.MemoryNoteEntity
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
fun TasksMemoryScreen(
    tasks: List<AssistantTaskEntity>,
    memories: List<MemoryNoteEntity>,
    isParsingTask: Boolean,
    strings: JarvisStrings,
    onAddManualTask: (String) -> Unit,
    onAddAiTask: (String) -> Unit,
    onToggleTask: (AssistantTaskEntity) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onClearCompleted: () -> Unit,
    onTriggerAlarmForTask: (AssistantTaskEntity) -> Unit,
    onTriggerCalendarForTask: (AssistantTaskEntity) -> Unit,
    onMorningBriefing: () -> Unit,
    onStartFocusTimer: () -> Unit,
    onSetMorningAlarm: () -> Unit,
    onOpenCalendar: () -> Unit,
    onAddMemory: (String) -> Unit,
    onDeleteMemory: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var subTab by remember { mutableIntStateOf(0) }
    var taskDraft by remember { mutableStateOf("") }
    var memoryDraft by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Sub-tab switcher: Tasks & Routines vs Memory Bank
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SubPill(
                label = "${strings.tasksSubTab} (${tasks.count { !it.isCompleted }})",
                glyph = LiquidGlassGlyph.TASKS,
                tone = LiquidGlassTone.EMERALD,
                selected = subTab == 0,
                testTag = "tasks_subtab_tasks",
                onClick = { subTab = 0 },
                modifier = Modifier.weight(1f)
            )
            SubPill(
                label = "${strings.memorySubTab} (${memories.size})",
                glyph = LiquidGlassGlyph.MEMORY,
                tone = LiquidGlassTone.VIOLET,
                selected = subTab == 1,
                testTag = "tasks_subtab_memory",
                onClick = { subTab = 1 },
                modifier = Modifier.weight(1f)
            )
        }

        if (subTab == 0) {
            // One-Tap Personal Routines
            Text(
                text = strings.routinesTitle,
                style = MaterialTheme.typography.labelLarge,
                color = ArcCyan
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                item {
                    RoutineChip(
                        label = strings.routineMorningTitle,
                        glyph = LiquidGlassGlyph.SUN,
                        tone = LiquidGlassTone.ICE,
                        testTag = "routine_morning_briefing",
                        onClick = onMorningBriefing
                    )
                }
                item {
                    RoutineChip(
                        label = strings.routineFocusTitle,
                        glyph = LiquidGlassGlyph.TIMER,
                        tone = LiquidGlassTone.VIOLET,
                        testTag = "routine_focus_timer",
                        onClick = onStartFocusTimer
                    )
                }
                item {
                    RoutineChip(
                        label = strings.routineAlarmTitle,
                        glyph = LiquidGlassGlyph.ALARM,
                        tone = LiquidGlassTone.CYAN,
                        testTag = "routine_morning_alarm",
                        onClick = onSetMorningAlarm
                    )
                }
                item {
                    RoutineChip(
                        label = strings.routineCalendarTitle,
                        glyph = LiquidGlassGlyph.CALENDAR,
                        tone = LiquidGlassTone.EMERALD,
                        testTag = "routine_calendar_event",
                        onClick = onOpenCalendar
                    )
                }
            }

            // Task Creation Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = HudSurface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = taskDraft,
                        onValueChange = { taskDraft = it },
                        placeholder = { Text(strings.taskInputHint) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ArcCyan,
                            unfocusedBorderColor = DimHudLine,
                            cursorColor = ArcCyan
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("task_input_field")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (taskDraft.isNotBlank()) {
                                    onAddManualTask(taskDraft)
                                    taskDraft = ""
                                }
                            },
                            border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("task_add_manual_button")
                        ) {
                            Text(strings.taskAddBtn, color = ArcCyan)
                        }
                        Button(
                            onClick = {
                                if (taskDraft.isNotBlank()) {
                                    onAddAiTask(taskDraft)
                                    taskDraft = ""
                                }
                            },
                            enabled = taskDraft.isNotBlank() && !isParsingTask,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ArcCyan,
                                contentColor = ObsidianVoid
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("task_add_ai_button")
                        ) {
                            if (isParsingTask) {
                                CircularProgressIndicator(color = ObsidianVoid, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                LiquidGlassIcon(glyph = LiquidGlassGlyph.IMAGE_GENERATOR, contentDescription = null, size = 18.dp, tone = LiquidGlassTone.ICE, showLens = false)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.taskAiAddBtn)
                            }
                        }
                    }
                }
            }

            if (tasks.any { it.isCompleted }) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onClearCompleted) {
                        Text(strings.clearCompletedBtn, color = AlertCoral)
                    }
                }
            }

            if (tasks.isEmpty()) {
                Text(
                    text = strings.tasksEmptyHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 18.dp)
                )
            } else {
                tasks.forEach { task ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = HudSurface.copy(alpha = if (task.isCompleted) 0.55f else 0.94f),
                        border = BorderStroke(
                            1.dp,
                            if (task.isCompleted) DimHudLine else ArcCyan.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("task_item_${task.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LiquidGlassIconButton(
                                glyph = if (task.isCompleted) LiquidGlassGlyph.CHECKBOX else LiquidGlassGlyph.CHECKBOX_EMPTY,
                                contentDescription = "Toggle task",
                                onClick = { onToggleTask(task) },
                                lensSize = 32.dp,
                                tone = if (task.isCompleted) LiquidGlassTone.EMERALD else LiquidGlassTone.CYAN,
                                isSelected = task.isCompleted
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                )
                                val meta = listOf(task.category, task.scheduleText)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" • ")
                                if (meta.isNotBlank()) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PlasmaBlue
                                    )
                                }
                            }
                            LiquidGlassIconButton(
                                glyph = LiquidGlassGlyph.ALARM,
                                contentDescription = "Set alarm",
                                onClick = { onTriggerAlarmForTask(task) },
                                lensSize = 32.dp,
                                tone = LiquidGlassTone.CYAN
                            )
                            LiquidGlassIconButton(
                                glyph = LiquidGlassGlyph.CALENDAR,
                                contentDescription = "Add to calendar",
                                onClick = { onTriggerCalendarForTask(task) },
                                lensSize = 32.dp,
                                tone = LiquidGlassTone.VIOLET
                            )
                            LiquidGlassIconButton(
                                glyph = LiquidGlassGlyph.DELETE,
                                contentDescription = stringResource(R.string.cd_delete_item),
                                onClick = { onDeleteTask(task.id) },
                                lensSize = 32.dp,
                                tone = LiquidGlassTone.CORAL
                            )
                        }
                    }
                }
            }
        } else {
            // --- Persistent Memory Bank ---
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = HudSurface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = memoryDraft,
                        onValueChange = { memoryDraft = it },
                        placeholder = { Text(strings.memoryInputHint) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ArcCyan,
                            unfocusedBorderColor = DimHudLine,
                            cursorColor = ArcCyan
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("memory_input_field")
                    )
                    Button(
                        onClick = {
                            if (memoryDraft.isNotBlank()) {
                                onAddMemory(memoryDraft)
                                memoryDraft = ""
                            }
                        },
                        enabled = memoryDraft.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ArcCyan,
                            contentColor = ObsidianVoid
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("memory_add_button")
                    ) {
                        LiquidGlassIcon(glyph = LiquidGlassGlyph.MEMORY, contentDescription = null, size = 20.dp, tone = LiquidGlassTone.ICE, showLens = false)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.memoryAddBtn)
                    }
                }
            }

            if (memories.isEmpty()) {
                Text(
                    text = strings.memoryEmptyHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 18.dp)
                )
            } else {
                memories.forEach { note ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = HudSurfaceElevated,
                        border = BorderStroke(1.dp, PlasmaBlue.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("memory_item_${note.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LiquidGlassIcon(glyph = LiquidGlassGlyph.MEMORY, contentDescription = null, size = 30.dp, tone = LiquidGlassTone.VIOLET)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = note.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            LiquidGlassIconButton(
                                glyph = LiquidGlassGlyph.DELETE,
                                contentDescription = stringResource(R.string.cd_delete_item),
                                onClick = { onDeleteMemory(note.id) },
                                lensSize = 32.dp,
                                tone = LiquidGlassTone.CORAL
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun SubPill(
    label: String,
    glyph: LiquidGlassGlyph,
    tone: LiquidGlassTone,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) HudSurfaceHighlight.copy(alpha = 0.72f) else HudSurface.copy(alpha = 0.62f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) ArcCyan else DimHudLine
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            LiquidGlassIcon(
                glyph = glyph,
                contentDescription = null,
                size = 28.dp,
                tone = tone,
                showLens = true,
                isSelected = selected,
                floating = selected
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) ArcCyan else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RoutineChip(
    label: String,
    glyph: LiquidGlassGlyph,
    tone: LiquidGlassTone,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = HudSurfaceElevated.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.4f)),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiquidGlassIcon(glyph = glyph, contentDescription = null, size = 28.dp, tone = tone)
            Text(label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

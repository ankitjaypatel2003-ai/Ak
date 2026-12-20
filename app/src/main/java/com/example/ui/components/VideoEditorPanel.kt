package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.ReelStoryboard
import com.example.data.JarvisStrings
import com.example.data.OPEN_SOURCE_VIDEO_SPACES
import com.example.media.ReelMotionStyle
import com.example.media.ReelVisualTheme
import com.example.media.VideoAspectOption
import com.example.media.VideoEditConfig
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
fun VideoPhotoStrip(
    photos: List<Bitmap>,
    isHindi: Boolean,
    onRemoveAt: (Int) -> Unit,
    onClearAll: () -> Unit
) {
    if (photos.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isHindi) "${photos.size} फ़ोटो जुड़े (Image→Video)" else "${photos.size} photo(s) attached (Img→Vid)",
                style = MaterialTheme.typography.labelMedium,
                color = ListeningEmerald
            )
            OutlinedButton(
                onClick = onClearAll,
                border = BorderStroke(1.dp, AlertCoral.copy(alpha = 0.45f)),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(if (isHindi) "सभी हटाएँ" else "Clear", color = AlertCoral, style = MaterialTheme.typography.labelSmall)
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(photos) { idx, bmp ->
                Box(modifier = Modifier.size(68.dp)) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Selected video photo ${idx + 1}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .clip(RoundedCornerShape(10.dp))
                    )
                    LiquidGlassIconButton(
                        glyph = LiquidGlassGlyph.CLOSE,
                        contentDescription = "Remove photo",
                        onClick = { onRemoveAt(idx) },
                        lensSize = 26.dp,
                        tone = LiquidGlassTone.CORAL,
                        isCircle = true,
                        modifier = Modifier.align(Alignment.TopEnd)
                    )
                }
            }
        }
    }
}

@Composable
fun VideoEditorSettingsCard(
    config: VideoEditConfig,
    strings: JarvisStrings,
    isHindi: Boolean,
    onSelectTheme: (ReelVisualTheme) -> Unit,
    onSelectMotion: (ReelMotionStyle) -> Unit,
    onSelectAspect: (VideoAspectOption) -> Unit,
    onSelectFps: (Int) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = HudSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, PlasmaBlue.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("video_editor_controls")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassIcon(glyph = LiquidGlassGlyph.TUNE, contentDescription = null, size = 26.dp, tone = LiquidGlassTone.VIOLET)
                Text(strings.videoEditorTitle, style = MaterialTheme.typography.titleSmall, color = ArcCyan)
            }

            // Aspect ratio
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                VideoAspectOption.entries.forEach { aspect ->
                    val selected = config.aspect == aspect
                    EditorChoiceChip(
                        label = aspect.label,
                        selected = selected,
                        accent = ArcCyan,
                        testTag = "video_aspect_${aspect.name.lowercase()}",
                        onClick = { onSelectAspect(aspect) },
                        modifier = Modifier.weight(1f)
                    )
                }
                listOf(15, 24).forEach { fps ->
                    EditorChoiceChip(
                        label = "${fps}fps",
                        selected = config.fps == fps,
                        accent = ListeningEmerald,
                        testTag = "video_fps_$fps",
                        onClick = { onSelectFps(fps) },
                        modifier = Modifier.weight(0.9f)
                    )
                }
            }

            // Color Theme
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(ReelVisualTheme.entries) { _, theme ->
                    val accent = Color(android.graphics.Color.parseColor(theme.accentHex))
                    EditorChoiceChip(
                        label = if (isHindi) theme.labelHi else theme.labelEn,
                        selected = config.theme == theme,
                        accent = accent,
                        testTag = "video_theme_${theme.name.lowercase()}",
                        onClick = { onSelectTheme(theme) }
                    )
                }
            }

            // Motion Style
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ReelMotionStyle.entries.forEach { motion ->
                    EditorChoiceChip(
                        label = if (isHindi) motion.labelHi else motion.labelEn,
                        selected = config.motionStyle == motion,
                        accent = PlasmaBlue,
                        testTag = "video_motion_${motion.name.lowercase()}",
                        onClick = { onSelectMotion(motion) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorChoiceChip(
    label: String,
    selected: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accent.copy(alpha = 0.16f) else HudSurfaceElevated,
        border = BorderStroke(1.dp, if (selected) accent else DimHudLine),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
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
fun EditableReelStoryboardCard(
    storyboard: ReelStoryboard,
    strings: JarvisStrings,
    exportProgress: Float?,
    isExported: Boolean,
    isHindi: Boolean,
    onUpdateCaption: (Int, String) -> Unit,
    onUpdateDuration: (Int, Int) -> Unit,
    onAddScene: () -> Unit,
    onDeleteScene: (Int) -> Unit,
    onMoveScene: (Int, Int) -> Unit,
    onExport: () -> Unit,
    onPlay: () -> Unit,
    onShare: () -> Unit,
    onSpeak: () -> Unit,
    onExportSrt: (() -> Unit)? = null
) {
    val totalSec = storyboard.scenes.sumOf { it.durationSec }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = HudSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, if (isExported) ListeningEmerald else ArcCyan.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reel_storyboard_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(storyboard.title, style = MaterialTheme.typography.titleMedium, color = ArcCyan)
                    Text(
                        text = if (isHindi) "${storyboard.scenes.size} सीन • कुल ${totalSec}s" else "${storyboard.scenes.size} scenes • ${totalSec}s total",
                        style = MaterialTheme.typography.labelSmall,
                        color = PlasmaBlue
                    )
                }
                LiquidGlassIconButton(
                    glyph = LiquidGlassGlyph.VOLUME_UP,
                    contentDescription = strings.reelSpeakScriptBtn,
                    onClick = onSpeak,
                    lensSize = 36.dp,
                    tone = LiquidGlassTone.CYAN,
                    modifier = Modifier.testTag("reel_speak_script_button")
                )
            }

            storyboard.scenes.forEachIndexed { idx, scene ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = HudSurfaceElevated,
                    border = BorderStroke(1.dp, DimHudLine),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SCENE ${idx + 1} • ${scene.durationSec}s",
                                style = MaterialTheme.typography.labelSmall,
                                color = PlasmaBlue,
                                modifier = Modifier.weight(1f)
                            )
                            LiquidGlassIconButton(
                                glyph = LiquidGlassGlyph.ARROW_UP,
                                contentDescription = stringResource(R.string.cd_move_scene_up),
                                onClick = { onMoveScene(idx, -1) },
                                enabled = idx > 0,
                                lensSize = 32.dp,
                                tone = LiquidGlassTone.CYAN
                            )
                            LiquidGlassIconButton(
                                glyph = LiquidGlassGlyph.ARROW_DOWN,
                                contentDescription = stringResource(R.string.cd_move_scene_down),
                                onClick = { onMoveScene(idx, 1) },
                                enabled = idx < storyboard.scenes.lastIndex,
                                lensSize = 32.dp,
                                tone = LiquidGlassTone.CYAN
                            )
                            if (storyboard.scenes.size > 1) {
                                LiquidGlassIconButton(
                                    glyph = LiquidGlassGlyph.DELETE,
                                    contentDescription = stringResource(R.string.cd_delete_item),
                                    onClick = { onDeleteScene(idx) },
                                    lensSize = 32.dp,
                                    tone = LiquidGlassTone.CORAL
                                )
                            }
                        }

                        OutlinedTextField(
                            value = scene.caption,
                            onValueChange = { onUpdateCaption(idx, it) },
                            label = { Text(if (isHindi) "स्क्रीन टेक्स्ट" else "On-screen caption") },
                            maxLines = 2,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ArcCyan,
                                unfocusedBorderColor = DimHudLine,
                                cursorColor = ArcCyan
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("scene_caption_input_$idx")
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isHindi) "अवधि" else "Duration",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = scene.durationSec.toFloat(),
                                onValueChange = { onUpdateDuration(idx, it.toInt()) },
                                valueRange = 2f..6f,
                                steps = 3,
                                colors = SliderDefaults.colors(
                                    thumbColor = ArcCyan,
                                    activeTrackColor = ArcCyan,
                                    inactiveTrackColor = DimHudLine
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Text("${scene.durationSec}s", style = MaterialTheme.typography.labelMedium, color = ArcCyan)
                        }
                    }
                }
            }

            if (storyboard.scenes.size < 8) {
                OutlinedButton(
                    onClick = onAddScene,
                    border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("add_video_scene_button")
                ) {
                    LiquidGlassIcon(glyph = LiquidGlassGlyph.ADD, contentDescription = stringResource(R.string.cd_add_scene), size = 20.dp, tone = LiquidGlassTone.CYAN, showLens = false)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.videoAddSceneBtn, color = ArcCyan)
                }
            }

            if (exportProgress != null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${strings.reelExporting} ${(exportProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = ArcCyan
                    )
                    LinearProgressIndicator(
                        progress = { exportProgress.coerceIn(0f, 1f) },
                        color = ArcCyan,
                        trackColor = DimHudLine,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                Button(
                    onClick = onExport,
                    colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("reel_export_mp4_button")
                ) {
                    LiquidGlassIcon(glyph = LiquidGlassGlyph.DOWNLOAD, contentDescription = null, size = 20.dp, tone = LiquidGlassTone.ICE, showLens = false)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.reelExportBtn)
                }
            }

            if (onExportSrt != null) {
                OutlinedButton(
                    onClick = onExportSrt,
                    border = BorderStroke(1.dp, PlasmaBlue.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("reel_export_srt_button")
                ) {
                    LiquidGlassIcon(glyph = LiquidGlassGlyph.TRANSLATE, contentDescription = null, size = 20.dp, tone = LiquidGlassTone.VIOLET, showLens = false)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isHindi) "सबटाइटल (.SRT) एक्सपोर्ट करें" else "Export Subtitles (.SRT)", color = PlasmaBlue)
                }
                Text(
                    text = if (isHindi) {
                        "नोट: .SRT सबटाइटल व 9:16/16:9/1:1 MP4 एक्सपोर्ट 100% लोकल हैं। मल्टी-स्पीकर वॉइस क्लोनिंग/डबिंग और बैकग्राउंड ऑडियो सेपरेशन के लिए क्लाउड/डेस्कटॉप ML बैकएंड आवश्यक है।"
                    } else {
                        "Note: .SRT subtitles & 9:16/16:9/1:1 MP4 render locally for free. Multi-speaker voice cloning, dubbing & meme/BGM stem separation require a cloud/desktop ML backend."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isExported) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassIcon(glyph = LiquidGlassGlyph.CHECK, contentDescription = null, size = 22.dp, tone = LiquidGlassTone.EMERALD)
                    Text(
                        text = "MP4 ready in Movies/JARVIS",
                        style = MaterialTheme.typography.bodySmall,
                        color = ListeningEmerald
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onPlay,
                        border = BorderStroke(1.dp, ListeningEmerald),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("reel_play_button")
                    ) {
                        LiquidGlassIcon(glyph = LiquidGlassGlyph.PLAY, contentDescription = null, size = 20.dp, tone = LiquidGlassTone.EMERALD, showLens = false)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.reelPlayBtn, color = ListeningEmerald)
                    }
                    OutlinedButton(
                        onClick = onShare,
                        border = BorderStroke(1.dp, ArcCyan),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("reel_share_button")
                    ) {
                        LiquidGlassIcon(glyph = LiquidGlassGlyph.SHARE, contentDescription = null, size = 20.dp, tone = LiquidGlassTone.VIOLET, showLens = false)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.reelShareBtn, color = ArcCyan)
                    }
                }
            }
        }
    }
}

@Composable
fun OpenSourceVideoSpacesCard(
    strings: JarvisStrings,
    isHindi: Boolean,
    onOpenUrl: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = HudSurface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, DimHudLine),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("open_source_video_spaces_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(strings.openSourceSpacesTitle, style = MaterialTheme.typography.titleSmall, color = PlasmaBlue)
            Text(strings.openSourceSpacesNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            OPEN_SOURCE_VIDEO_SPACES.forEach { space ->
                Surface(
                    onClick = { onOpenUrl(space.url) },
                    shape = RoundedCornerShape(12.dp),
                    color = HudSurfaceElevated,
                    border = BorderStroke(1.dp, PlasmaBlue.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(space.name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                text = "${space.modeLabel} • ${if (isHindi) space.descriptionHi else space.descriptionEn}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LiquidGlassIcon(
                            glyph = LiquidGlassGlyph.EXTERNAL,
                            contentDescription = stringResource(R.string.cd_open_source),
                            size = 24.dp,
                            tone = LiquidGlassTone.CYAN
                        )
                    }
                }
            }
        }
    }
}

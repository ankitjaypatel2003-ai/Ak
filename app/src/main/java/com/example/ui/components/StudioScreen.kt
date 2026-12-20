package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.PhotoAspectOption
import com.example.data.ImageProvider
import com.example.data.JarvisStrings
import com.example.media.ReelMotionStyle
import com.example.media.ReelVisualTheme
import com.example.media.VideoAspectOption
import com.example.ui.PhotoGenState
import com.example.ui.ReelGenState
import com.example.ui.StudioState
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
fun StudioScreen(
    studio: StudioState,
    activeImageProvider: ImageProvider,
    isHindi: Boolean,
    strings: JarvisStrings,
    onSelectSubTab: (Int) -> Unit,
    onPhotoPromptChange: (String) -> Unit,
    onSelectAspect: (PhotoAspectOption) -> Unit,
    onPickReferencePhoto: (Uri) -> Unit,
    onClearReferencePhoto: () -> Unit,
    onGeneratePhoto: () -> Unit,
    onSavePhoto: () -> Unit,
    onSharePhoto: () -> Unit,
    onUsePhotoInReel: () -> Unit,
    onReelTopicChange: (String) -> Unit,
    onAddVideoPhotos: (List<Uri>) -> Unit,
    onRemoveVideoPhotoAt: (Int) -> Unit,
    onClearReelBackground: () -> Unit,
    onSelectVideoTheme: (ReelVisualTheme) -> Unit,
    onSelectVideoMotion: (ReelMotionStyle) -> Unit,
    onSelectVideoAspect: (VideoAspectOption) -> Unit,
    onSelectVideoFps: (Int) -> Unit,
    onStartOfflineStoryboard: () -> Unit,
    onGenerateReelScript: () -> Unit,
    onUpdateSceneCaption: (Int, String) -> Unit,
    onUpdateSceneDuration: (Int, Int) -> Unit,
    onAddScene: () -> Unit,
    onDeleteScene: (Int) -> Unit,
    onMoveScene: (Int, Int) -> Unit,
    onExportReel: () -> Unit,
    onPlayReel: () -> Unit,
    onShareReel: () -> Unit,
    onSpeakReelScript: () -> Unit,
    onOpenProviderSettings: () -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
    onExportSrt: (() -> Unit)? = null
) {
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickReferencePhoto(uri)
    }

    val multiPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(6)
    ) { uris ->
        if (uris.isNotEmpty()) onAddVideoPhotos(uris)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Segmented Photo / Video Editor selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StudioSubTabPill(
                label = strings.studioPhotoTab,
                glyph = LiquidGlassGlyph.IMAGE_GENERATOR,
                tone = LiquidGlassTone.VIOLET,
                selected = studio.selectedSubTab == 0,
                testTag = "studio_tab_photo",
                onClick = { onSelectSubTab(0) },
                modifier = Modifier.weight(1f)
            )
            StudioSubTabPill(
                label = strings.studioReelTab,
                glyph = LiquidGlassGlyph.VIDEO_GENERATOR,
                tone = LiquidGlassTone.CYAN,
                selected = studio.selectedSubTab == 1,
                testTag = "studio_tab_reel",
                onClick = { onSelectSubTab(1) },
                modifier = Modifier.weight(1f)
            )
        }

        if (studio.selectedSubTab == 0) {
            // Active free image provider pill
            Surface(
                onClick = onOpenProviderSettings,
                shape = RoundedCornerShape(12.dp),
                color = HudSurfaceElevated,
                border = BorderStroke(
                    1.dp,
                    if (activeImageProvider.requiresBlaze) AlertCoral.copy(alpha = 0.5f)
                    else ListeningEmerald.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("studio_active_image_provider_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isHindi) activeImageProvider.titleHi else activeImageProvider.titleEn,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (isHindi) activeImageProvider.badgeHi else activeImageProvider.badgeEn,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (activeImageProvider.requiresBlaze) AlertCoral else ListeningEmerald
                    )
                    LiquidGlassIcon(
                        glyph = LiquidGlassGlyph.MODEL_SELECTOR,
                        contentDescription = strings.switchProviderBtn,
                        size = 24.dp,
                        tone = LiquidGlassTone.CYAN,
                        showLens = true
                    )
                }
            }

            // AI Photo Generator Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = HudSurface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = studio.photoPrompt,
                        onValueChange = onPhotoPromptChange,
                        placeholder = { Text(strings.photoPromptHint) },
                        minLines = 2,
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ArcCyan,
                            unfocusedBorderColor = DimHudLine,
                            cursorColor = ArcCyan
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("photo_prompt_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PhotoAspectOption.entries.forEach { option ->
                            val selected = studio.photoAspect == option
                            Surface(
                                onClick = { onSelectAspect(option) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) HudSurfaceHighlight else HudSurfaceElevated,
                                border = BorderStroke(1.dp, if (selected) ArcCyan else DimHudLine),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .weight(1f)
                                    .testTag("photo_aspect_${option.name.lowercase()}")
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = option.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) ArcCyan else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    if (studio.referenceBitmap != null && activeImageProvider.supportsEditBitmap) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(HudSurfaceElevated)
                                .padding(8.dp)
                        ) {
                            Image(
                                bitmap = studio.referenceBitmap.asImageBitmap(),
                                contentDescription = stringResource(R.string.cd_pick_photo),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Text(
                                text = if (isHindi) "एडिट मोड सक्रिय" else "Edit mode active",
                                style = MaterialTheme.typography.bodySmall,
                                color = ArcCyan,
                                modifier = Modifier.weight(1f)
                            )
                            LiquidGlassIconButton(
                                glyph = LiquidGlassGlyph.CLOSE,
                                contentDescription = "Remove photo",
                                onClick = onClearReferencePhoto,
                                lensSize = 32.dp,
                                tone = LiquidGlassTone.CORAL
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (activeImageProvider.supportsEditBitmap) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                border = BorderStroke(1.dp, DimHudLine),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("photo_pick_button")
                            ) {
                                LiquidGlassIcon(
                                    glyph = LiquidGlassGlyph.GALLERY,
                                    contentDescription = stringResource(R.string.cd_pick_photo),
                                    size = 22.dp,
                                    tone = LiquidGlassTone.VIOLET,
                                    showLens = false
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.photoPickEditBtn, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }

                        Button(
                            onClick = onGeneratePhoto,
                            enabled = studio.photoPrompt.isNotBlank() && studio.photoState !is PhotoGenState.Loading,
                            colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = ObsidianVoid),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("photo_generate_button")
                        ) {
                            LiquidGlassIcon(
                                glyph = LiquidGlassGlyph.IMAGE_GENERATOR,
                                contentDescription = null,
                                size = 20.dp,
                                tone = LiquidGlassTone.ICE,
                                showLens = false,
                                isProcessing = studio.photoState is PhotoGenState.Loading
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.photoGenerateBtn)
                        }
                    }
                }
            }

            when (val st = studio.photoState) {
                is PhotoGenState.Idle -> StudioInfoNote(text = strings.photoBillingNote)
                is PhotoGenState.Loading -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = HudSurface,
                        border = BorderStroke(1.dp, PlasmaBlue.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .testTag("photo_loading_card")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = ArcCyan)
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(strings.photoGenerating, style = MaterialTheme.typography.bodyMedium, color = ArcCyan)
                        }
                    }
                }
                is PhotoGenState.Error -> StudioErrorCard(
                    message = st.message,
                    note = strings.photoBillingNote,
                    switchLabel = strings.switchProviderBtn,
                    onSwitchProvider = onOpenProviderSettings
                )
                is PhotoGenState.Success -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = HudSurface,
                        border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("photo_result_card")
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Image(
                                bitmap = st.bitmap.asImageBitmap(),
                                contentDescription = "Generated AI Photo",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(
                                        when (studio.photoAspect) {
                                            PhotoAspectOption.REEL -> 9f / 16f
                                            PhotoAspectOption.WIDE -> 16f / 9f
                                            PhotoAspectOption.SQUARE -> 1f
                                        }
                                    )
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onSavePhoto,
                                    border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("photo_save_button")
                                ) {
                                    LiquidGlassIcon(
                                        glyph = LiquidGlassGlyph.DOWNLOAD,
                                        contentDescription = stringResource(R.string.cd_save_media),
                                        size = 20.dp,
                                        tone = LiquidGlassTone.CYAN,
                                        showLens = false
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.photoSaveBtn, color = ArcCyan, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = onSharePhoto,
                                    border = BorderStroke(1.dp, DimHudLine),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("photo_share_button")
                                ) {
                                    LiquidGlassIcon(
                                        glyph = LiquidGlassGlyph.SHARE,
                                        contentDescription = stringResource(R.string.cd_share_media),
                                        size = 20.dp,
                                        tone = LiquidGlassTone.VIOLET,
                                        showLens = false
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.photoShareBtn, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = onUsePhotoInReel,
                                colors = ButtonDefaults.buttonColors(containerColor = HudSurfaceHighlight, contentColor = ArcCyan),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("photo_use_in_reel_button")
                            ) {
                                LiquidGlassIcon(
                                    glyph = LiquidGlassGlyph.VIDEO_GENERATOR,
                                    contentDescription = null,
                                    size = 20.dp,
                                    tone = LiquidGlassTone.HYBRID,
                                    showLens = false
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.photoUseInReelBtn)
                            }
                        }
                    }
                }
            }
        } else {
            // --- Local Video Editor (Image-to-Video + Text-to-Video MP4 Export, 100% Free & Offline!) ---
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = HudSurface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = studio.reelTopic,
                        onValueChange = onReelTopicChange,
                        placeholder = { Text(strings.reelTopicHint) },
                        singleLine = false,
                        maxLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ArcCyan,
                            unfocusedBorderColor = DimHudLine,
                            cursorColor = ArcCyan
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reel_topic_input")
                    )

                    VideoPhotoStrip(
                        photos = studio.reelPhotos,
                        isHindi = isHindi,
                        onRemoveAt = onRemoveVideoPhotoAt,
                        onClearAll = onClearReelBackground
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                multiPhotoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            border = BorderStroke(1.dp, ListeningEmerald.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("video_pick_multiple_photos_button")
                        ) {
                            LiquidGlassIcon(
                                glyph = LiquidGlassGlyph.GALLERY,
                                contentDescription = stringResource(R.string.cd_pick_multiple_photos),
                                size = 20.dp,
                                tone = LiquidGlassTone.EMERALD,
                                showLens = false
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.videoPickPhotosBtn, color = ListeningEmerald, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                        }

                        OutlinedButton(
                            onClick = onStartOfflineStoryboard,
                            border = BorderStroke(1.dp, PlasmaBlue.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("video_start_offline_button")
                        ) {
                            LiquidGlassIcon(
                                glyph = LiquidGlassGlyph.EDIT_NOTE,
                                contentDescription = null,
                                size = 20.dp,
                                tone = LiquidGlassTone.CYAN,
                                showLens = false
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.videoStartOfflineBtn, color = PlasmaBlue, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    Button(
                        onClick = onGenerateReelScript,
                        enabled = studio.reelTopic.isNotBlank() &&
                            studio.reelState !is ReelGenState.LoadingScript &&
                            studio.reelState !is ReelGenState.Exporting,
                        colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = ObsidianVoid),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reel_generate_script_button")
                    ) {
                        LiquidGlassIcon(
                            glyph = LiquidGlassGlyph.VIDEO_GENERATOR,
                            contentDescription = null,
                            size = 20.dp,
                            tone = LiquidGlassTone.ICE,
                            showLens = false,
                            isProcessing = studio.reelState is ReelGenState.LoadingScript
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.reelGenerateBtn)
                    }
                }
            }

            VideoEditorSettingsCard(
                config = studio.videoEditConfig,
                strings = strings,
                isHindi = isHindi,
                onSelectTheme = onSelectVideoTheme,
                onSelectMotion = onSelectVideoMotion,
                onSelectAspect = onSelectVideoAspect,
                onSelectFps = onSelectVideoFps
            )

            when (val rst = studio.reelState) {
                is ReelGenState.Idle -> StudioInfoNote(text = strings.reelFreeNote)
                is ReelGenState.LoadingScript -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = HudSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = ArcCyan, modifier = Modifier.size(24.dp))
                            Text(strings.reelGenerating, color = ArcCyan)
                        }
                    }
                }
                is ReelGenState.Error -> StudioErrorCard(
                    message = rst.message,
                    note = strings.reelFreeNote,
                    switchLabel = strings.switchProviderBtn,
                    onSwitchProvider = onOpenProviderSettings
                )
                is ReelGenState.ScriptReady -> EditableReelStoryboardCard(
                    storyboard = rst.storyboard,
                    strings = strings,
                    exportProgress = null,
                    isExported = false,
                    isHindi = isHindi,
                    onUpdateCaption = onUpdateSceneCaption,
                    onUpdateDuration = onUpdateSceneDuration,
                    onAddScene = onAddScene,
                    onDeleteScene = onDeleteScene,
                    onMoveScene = onMoveScene,
                    onExport = onExportReel,
                    onPlay = onPlayReel,
                    onShare = onShareReel,
                    onSpeak = onSpeakReelScript,
                    onExportSrt = onExportSrt
                )
                is ReelGenState.Exporting -> EditableReelStoryboardCard(
                    storyboard = rst.storyboard,
                    strings = strings,
                    exportProgress = rst.progress,
                    isExported = false,
                    isHindi = isHindi,
                    onUpdateCaption = onUpdateSceneCaption,
                    onUpdateDuration = onUpdateSceneDuration,
                    onAddScene = onAddScene,
                    onDeleteScene = onDeleteScene,
                    onMoveScene = onMoveScene,
                    onExport = onExportReel,
                    onPlay = onPlayReel,
                    onShare = onShareReel,
                    onSpeak = onSpeakReelScript,
                    onExportSrt = onExportSrt
                )
                is ReelGenState.Exported -> EditableReelStoryboardCard(
                    storyboard = rst.storyboard,
                    strings = strings,
                    exportProgress = null,
                    isExported = true,
                    isHindi = isHindi,
                    onUpdateCaption = onUpdateSceneCaption,
                    onUpdateDuration = onUpdateSceneDuration,
                    onAddScene = onAddScene,
                    onDeleteScene = onDeleteScene,
                    onMoveScene = onMoveScene,
                    onExport = onExportReel,
                    onPlay = onPlayReel,
                    onShare = onShareReel,
                    onSpeak = onSpeakReelScript,
                    onExportSrt = onExportSrt
                )
            }

            OpenSourceVideoSpacesCard(
                strings = strings,
                isHindi = isHindi,
                onOpenUrl = onOpenExternalUrl
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun StudioSubTabPill(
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
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) ArcCyan else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StudioInfoNote(text: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = HudSurface.copy(alpha = 0.68f),
        border = BorderStroke(1.dp, DimHudLine),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            LiquidGlassIcon(glyph = LiquidGlassGlyph.INFO, contentDescription = null, size = 26.dp, tone = LiquidGlassTone.CYAN)
            Text(text = text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun StudioErrorCard(
    message: String,
    note: String,
    switchLabel: String,
    onSwitchProvider: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, AlertCoral.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("studio_error_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassIcon(glyph = LiquidGlassGlyph.WARNING, contentDescription = null, size = 28.dp, tone = LiquidGlassTone.CORAL)
                Text(text = message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer)
            }
            Text(text = note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f))
            TextButton(
                onClick = onSwitchProvider,
                modifier = Modifier.testTag("studio_switch_provider_button")
            ) {
                Text(switchLabel, color = ArcCyan)
            }
        }
    }
}

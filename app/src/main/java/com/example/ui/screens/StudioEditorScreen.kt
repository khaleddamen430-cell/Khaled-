package com.example.ui.screens

import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.net.Uri
import android.os.Build
import android.view.TextureView
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.example.R
import com.example.model.AspectRatioPreset
import com.example.model.ColorGrade
import com.example.model.EditorTool
import com.example.model.ExportConfig
import com.example.model.ExportFrameRate
import com.example.model.ExportResolution
import com.example.model.ExportState
import com.example.model.FilterPreset
import com.example.model.TextFontStyle
import com.example.model.TextOverlay
import com.example.model.TimeFormatter
import com.example.model.VideoClip
import com.example.model.VideoProject
import com.example.ui.components.ExportSheet
import com.example.ui.components.TimelineView
import com.example.ui.components.ToolInspectorPanel
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.TajawalFontFamily
import com.example.ui.theme.TimecodeFontFamily
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(UnstableApi::class)
@Composable
fun StudioEditorScreen(
    project: VideoProject,
    selectedClipId: String?,
    selectedTextId: String?,
    activeTool: EditorTool,
    playheadMs: Long,
    isPlaying: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    showExportSheet: Boolean,
    exportConfig: ExportConfig,
    exportState: ExportState,
    onBack: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onOpenExport: () -> Unit,
    onCloseExport: () -> Unit,
    onSelectExportResolution: (ExportResolution) -> Unit,
    onSelectExportFrameRate: (ExportFrameRate) -> Unit,
    onStartExport: () -> Unit,
    onCancelExport: () -> Unit,
    onShareExportedFile: (String) -> Unit,
    onSelectTool: (EditorTool) -> Unit,
    onSelectClip: (String) -> Unit,
    onSelectText: (String?) -> Unit,
    onSeek: (Long) -> Unit,
    onTogglePlay: () -> Unit,
    onSetPlaying: (Boolean) -> Unit,
    onSplit: () -> Unit,
    onAddClip: () -> Unit,
    onDuplicateClip: () -> Unit,
    onDeleteClip: () -> Unit,
    onMoveClip: (Int) -> Unit,
    onTrimClipStart: () -> Unit,
    onTrimClip: (clipId: String, newStartMs: Long, newEndMs: Long) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onFilterPreset: (FilterPreset) -> Unit,
    onColorAdjust: (brightness: Float?, contrast: Float?, saturation: Float?) -> Unit,
    onResetColor: () -> Unit,
    onAddText: (String) -> Unit,
    onUpdateText: ((TextOverlay) -> TextOverlay) -> Unit,
    onDeleteText: () -> Unit,
    onClipVolumeChange: (Float) -> Unit,
    onToggleClipMute: () -> Unit,
    onImportAudio: () -> Unit,
    onRemoveAudio: () -> Unit,
    onAudioVolumeChange: (Float) -> Unit,
    onToggleAudioMute: () -> Unit,
    onAspectRatio: (AspectRatioPreset) -> Unit,
    onRotateClip: () -> Unit,
    onFlipClip: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val selectedClip = project.clips.firstOrNull { it.id == selectedClipId } ?: project.clips.firstOrNull()
    val selectedText = project.textOverlays.firstOrNull { it.id == selectedTextId }

    val videoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_OFF
            playWhenReady = false
        }
    }

    val audioPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ALL
            playWhenReady = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            videoPlayer.release()
            audioPlayer.release()
        }
    }

    // Sync clip playlist into ExoPlayer whenever clip IDs/URIs/trim ranges change
    val playlistKey = remember(project.clips) {
        project.clips.joinToString("|") { "${it.id}:${it.uriString}:${it.trimStartMs}:${it.trimEndMs}" }
    }
    LaunchedEffect(playlistKey) {
        val items = project.clips.map { clip ->
            MediaItem.Builder()
                .setMediaId(clip.id)
                .setUri(Uri.parse(clip.uriString))
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.trimStartMs.coerceAtLeast(0L))
                        .setEndPositionMs(clip.trimEndMs.coerceAtLeast(clip.trimStartMs + 250L))
                        .build()
                )
                .build()
        }
        videoPlayer.setMediaItems(items, false)
        videoPlayer.prepare()
    }

    // Sync background music player
    LaunchedEffect(project.audioTrackUri) {
        if (project.audioTrackUri != null) {
            audioPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(project.audioTrackUri)))
            audioPlayer.prepare()
        } else {
            audioPlayer.stop()
            audioPlayer.clearMediaItems()
        }
    }

    // Sync volume & speed for current clip and audio track
    val currentClipAtHead = remember(project.clips, playheadMs) {
        findClipAtPlayhead(project.clips, playheadMs)
    }
    LaunchedEffect(currentClipAtHead.clip?.speed, currentClipAtHead.clip?.volume, currentClipAtHead.clip?.isMuted) {
        val clip = currentClipAtHead.clip ?: return@LaunchedEffect
        videoPlayer.playbackParameters = PlaybackParameters(clip.speed.coerceIn(0.25f, 4f))
        videoPlayer.volume = if (clip.isMuted) 0f else clip.volume.coerceIn(0f, 1.5f)
    }
    LaunchedEffect(project.audioVolume, project.isAudioMuted) {
        audioPlayer.volume = if (project.isAudioMuted) 0f else project.audioVolume.coerceIn(0f, 1.5f)
    }

    // Sync Play/Pause
    LaunchedEffect(isPlaying, project.audioTrackUri) {
        if (isPlaying) {
            videoPlayer.play()
            if (project.audioTrackUri != null) audioPlayer.play()
        } else {
            videoPlayer.pause()
            audioPlayer.pause()
        }
    }

    // Update playhead smoothly while playing
    val latestClips by rememberUpdatedState(project.clips)
    val latestTotal by rememberUpdatedState(project.totalDurationMs)
    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            val idx = videoPlayer.currentMediaItemIndex
            if (idx in latestClips.indices) {
                val priorMs = latestClips.take(idx).sumOf { it.effectiveDurationMs }
                val activeClip = latestClips[idx]
                val localSourcePos = videoPlayer.currentPosition.coerceAtLeast(0L)
                val localEffective = (localSourcePos / activeClip.speed.coerceIn(0.25f, 4f)).toLong()
                val combined = (priorMs + localEffective).coerceIn(0L, latestTotal)
                onSeek(combined)
                if (videoPlayer.playbackState == Player.STATE_ENDED || combined >= latestTotal - 40L) {
                    onSetPlaying(false)
                    audioPlayer.pause()
                }
            }
            delay(50L)
        }
    }

    // Seek player when user drags timeline (while paused)
    val handleUserSeek: (Long) -> Unit = { targetMs ->
        onSeek(targetMs)
        val match = findClipAtPlayhead(project.clips, targetMs)
        val clip = match.clip
        if (clip != null) {
            val localSourceMs = (match.localEffectiveMs * clip.speed).toLong().coerceIn(0L, clip.trimmedSourceDurationMs)
            videoPlayer.seekTo(match.clipIndex, localSourceMs)
            if (project.audioTrackUri != null) {
                audioPlayer.seekTo(targetMs.coerceAtLeast(0L))
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        val isWideStudio = maxWidth >= 700.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Top Studio Bar
            StudioTopBar(
                title = project.title,
                canUndo = canUndo,
                canRedo = canRedo,
                onBack = onBack,
                onUndo = onUndo,
                onRedo = onRedo,
                onExport = onOpenExport,
            )

            if (isWideStudio) {
                // Tablet / Foldable canonical split workspace
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        VideoPreviewMonitor(
                            videoPlayer = videoPlayer,
                            project = project,
                            activeClip = currentClipAtHead.clip,
                            selectedTextId = selectedTextId,
                            playheadMs = playheadMs,
                            onSelectText = onSelectText,
                            onUpdateText = onUpdateText,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        )
                        PlaybackTransportBar(
                            playheadMs = playheadMs,
                            totalDurationMs = project.totalDurationMs,
                            isPlaying = isPlaying,
                            onTogglePlay = onTogglePlay,
                            onRestart = { handleUserSeek(0L) },
                            onSplit = onSplit,
                        )
                    }
                    ToolInspectorPanel(
                        activeTool = activeTool,
                        project = project,
                        selectedClip = selectedClip,
                        selectedText = selectedText,
                        onSplit = onSplit,
                        onAddClip = onAddClip,
                        onDuplicateClip = onDuplicateClip,
                        onDeleteClip = onDeleteClip,
                        onMoveClip = onMoveClip,
                        onSpeedChange = onSpeedChange,
                        onFilterPreset = onFilterPreset,
                        onColorAdjust = onColorAdjust,
                        onResetColor = onResetColor,
                        onAddText = onAddText,
                        onUpdateText = onUpdateText,
                        onDeleteText = onDeleteText,
                        onSelectText = { onSelectText(it) },
                        onClipVolumeChange = onClipVolumeChange,
                        onToggleClipMute = onToggleClipMute,
                        onImportAudio = onImportAudio,
                        onRemoveAudio = onRemoveAudio,
                        onAudioVolumeChange = onAudioVolumeChange,
                        onToggleAudioMute = onToggleAudioMute,
                        onAspectRatio = onAspectRatio,
                        onRotateClip = onRotateClip,
                        onFlipClip = onFlipClip,
                        modifier = Modifier
                            .weight(0.9f)
                            .fillMaxHeight(),
                    )
                }
            } else {
                // Compact phone vertical studio layout
                VideoPreviewMonitor(
                    videoPlayer = videoPlayer,
                    project = project,
                    activeClip = currentClipAtHead.clip,
                    selectedTextId = selectedTextId,
                    playheadMs = playheadMs,
                    onSelectText = onSelectText,
                    onUpdateText = onUpdateText,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                )

                PlaybackTransportBar(
                    playheadMs = playheadMs,
                    totalDurationMs = project.totalDurationMs,
                    isPlaying = isPlaying,
                    onTogglePlay = onTogglePlay,
                    onRestart = { handleUserSeek(0L) },
                    onSplit = onSplit,
                )

                TimelineView(
                    project = project,
                    selectedClipId = selectedClip?.id,
                    selectedTextId = selectedTextId,
                    playheadMs = playheadMs,
                    isPlaying = isPlaying,
                    onSeek = handleUserSeek,
                    onSelectClip = onSelectClip,
                    onSelectText = { onSelectText(it) },
                    onAddClipClick = onAddClip,
                    onTrimClipStart = onTrimClipStart,
                    onTrimClip = onTrimClip,
                    modifier = Modifier
                        .height(148.dp)
                        .padding(vertical = 4.dp),
                )

                ToolInspectorPanel(
                    activeTool = activeTool,
                    project = project,
                    selectedClip = selectedClip,
                    selectedText = selectedText,
                    onSplit = onSplit,
                    onAddClip = onAddClip,
                    onDuplicateClip = onDuplicateClip,
                    onDeleteClip = onDeleteClip,
                    onMoveClip = onMoveClip,
                    onSpeedChange = onSpeedChange,
                    onFilterPreset = onFilterPreset,
                    onColorAdjust = onColorAdjust,
                    onResetColor = onResetColor,
                    onAddText = onAddText,
                    onUpdateText = onUpdateText,
                    onDeleteText = onDeleteText,
                    onSelectText = { onSelectText(it) },
                    onClipVolumeChange = onClipVolumeChange,
                    onToggleClipMute = onToggleClipMute,
                    onImportAudio = onImportAudio,
                    onRemoveAudio = onRemoveAudio,
                    onAudioVolumeChange = onAudioVolumeChange,
                    onToggleAudioMute = onToggleAudioMute,
                    onAspectRatio = onAspectRatio,
                    onRotateClip = onRotateClip,
                    onFlipClip = onFlipClip,
                    modifier = Modifier.height(176.dp),
                )
            }

            if (isWideStudio) {
                TimelineView(
                    project = project,
                    selectedClipId = selectedClip?.id,
                    selectedTextId = selectedTextId,
                    playheadMs = playheadMs,
                    isPlaying = isPlaying,
                    onSeek = handleUserSeek,
                    onSelectClip = onSelectClip,
                    onSelectText = { onSelectText(it) },
                    onAddClipClick = onAddClip,
                    onTrimClipStart = onTrimClipStart,
                    onTrimClip = onTrimClip,
                    modifier = Modifier
                        .height(136.dp)
                        .padding(vertical = 4.dp),
                )
            }

            // Bottom Studio Tool Dock
            EditorToolDock(
                activeTool = activeTool,
                onSelectTool = onSelectTool,
            )
        }
    }

    if (showExportSheet) {
        ExportSheet(
            project = project,
            config = exportConfig,
            exportState = exportState,
            onSelectResolution = onSelectExportResolution,
            onSelectFrameRate = onSelectExportFrameRate,
            onStartExport = onStartExport,
            onCancelExport = onCancelExport,
            onShareFile = onShareExportedFile,
            onDismiss = onCloseExport,
        )
    }
}

@Composable
private fun StudioTopBar(
    title: String,
    canUndo: Boolean,
    canRedo: Boolean,
    onBack: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onExport: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .background(ObsidianSurface)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_button")) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                tint = Color.White,
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        IconButton(
            onClick = onUndo,
            enabled = canUndo,
            modifier = Modifier.testTag("editor_undo_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Undo,
                contentDescription = stringResource(R.string.cd_undo),
                tint = if (canUndo) Color.White else ObsidianOutline,
            )
        }
        IconButton(
            onClick = onRedo,
            enabled = canRedo,
            modifier = Modifier.testTag("editor_redo_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Redo,
                contentDescription = stringResource(R.string.cd_redo),
                tint = if (canRedo) Color.White else ObsidianOutline,
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Button(
            onClick = onExport,
            colors = ButtonDefaults.buttonColors(
                containerColor = CyanAccent,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            modifier = Modifier.testTag("editor_export_button"),
        ) {
            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.export), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun VideoPreviewMonitor(
    videoPlayer: ExoPlayer,
    project: VideoProject,
    activeClip: VideoClip?,
    selectedTextId: String?,
    playheadMs: Long,
    onSelectText: (String?) -> Unit,
    onUpdateText: ((TextOverlay) -> TextOverlay) -> Unit,
    modifier: Modifier = Modifier,
) {
    val grade = project.colorGrade
    val ratio = project.aspectRatio.widthRatio / project.aspectRatio.heightRatio

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF05070C))
            .border(1.dp, ObsidianOutline, RoundedCornerShape(18.dp))
            .clickable { onSelectText(null) },
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .aspectRatio(ratio)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.Black),
        ) {
            val monitorW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val monitorH = constraints.maxHeight.toFloat().coerceAtLeast(1f)

            AndroidView(
                factory = { ctx ->
                    TextureView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        videoPlayer.setVideoTextureView(this)
                    }
                },
                update = { textureView ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        textureView.setRenderEffect(buildColorRenderEffect(grade))
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationZ = (activeClip?.rotationDegrees ?: 0).toFloat()
                        scaleX = if (activeClip?.isFlippedH == true) -1f else 1f
                    },
            )

            // Live Draggable Text Overlays synced to playhead range
            project.textOverlays
                .filter { playheadMs in it.startMs..it.endMs }
                .forEach { overlay ->
                    val isSelected = overlay.id == selectedTextId
                    val baseBiasY = overlay.position.verticalBias + overlay.normalizedOffsetY
                    val offsetX = (overlay.normalizedOffsetX * (monitorW * 0.45f)).roundToInt()
                    val offsetY = (baseBiasY * (monitorH * 0.42f)).roundToInt()

                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset { IntOffset(offsetX, offsetY) }
                            .pointerInput(overlay.id) {
                                detectDragGestures(
                                    onDragStart = { onSelectText(overlay.id) },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        val dxNorm = dragAmount.x / (monitorW * 0.45f)
                                        val dyNorm = dragAmount.y / (monitorH * 0.42f)
                                        onUpdateText {
                                            it.copy(
                                                normalizedOffsetX = (it.normalizedOffsetX + dxNorm).coerceIn(-0.85f, 0.85f),
                                                normalizedOffsetY = (it.normalizedOffsetY + dyNorm).coerceIn(-0.85f, 0.85f),
                                            )
                                        }
                                    },
                                )
                            }
                            .clickable { onSelectText(overlay.id) }
                            .border(
                                width = if (isSelected) 1.5.dp else 0.dp,
                                color = if (isSelected) CyanAccent else Color.Transparent,
                                shape = RoundedCornerShape(10.dp),
                            )
                            .background(
                                color = if (overlay.hasBackgroundPill) Color(0xAA0A0E17) else Color.Transparent,
                                shape = RoundedCornerShape(10.dp),
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = overlay.text,
                            color = Color(overlay.colorArgb),
                            fontSize = (overlay.fontSizeSp * 0.72f).coerceIn(12f, 32f).sp,
                            fontFamily = when (overlay.fontStyle) {
                                TextFontStyle.BOLD -> CairoFontFamily
                                TextFontStyle.CLEAN -> TajawalFontFamily
                                TextFontStyle.MONO -> TimecodeFontFamily
                            },
                            fontWeight = if (overlay.fontStyle == TextFontStyle.BOLD) FontWeight.Bold else FontWeight.Medium,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
        }
    }
}

@Composable
private fun PlaybackTransportBar(
    playheadMs: Long,
    totalDurationMs: Long,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onRestart: () -> Unit,
    onSplit: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = TimeFormatter.formatMs(playheadMs),
                fontFamily = TimecodeFontFamily,
                style = MaterialTheme.typography.titleSmall,
                color = CyanAccent,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "/ ${TimeFormatter.formatMs(totalDurationMs)}",
                fontFamily = TimecodeFontFamily,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(onClick = onRestart) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = "العودة للبداية", tint = Color.White)
            }
            Surface(
                shape = CircleShape,
                color = CyanAccent,
                modifier = Modifier
                    .size(48.dp)
                    .clickable(onClick = onTogglePlay)
                    .testTag("transport_play_pause_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_pause),
                        tint = ObsidianBg,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            IconButton(onClick = onSplit, modifier = Modifier.testTag("transport_split_button")) {
                Icon(
                    imageVector = Icons.Filled.ContentCut,
                    contentDescription = stringResource(R.string.cd_split),
                    tint = CoralAccent,
                )
            }
        }
    }
}

@Composable
private fun EditorToolDock(
    activeTool: EditorTool,
    onSelectTool: (EditorTool) -> Unit,
) {
    Surface(
        color = ObsidianBg,
        border = BorderStroke(1.dp, ObsidianOutline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            EditorTool.entries.forEach { tool ->
                val selected = tool == activeTool
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) CyanContainer else Color.Transparent,
                    modifier = Modifier
                        .clickable { onSelectTool(tool) }
                        .testTag("dock_tool_${tool.name.lowercase()}"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = toolIcon(tool),
                            contentDescription = tool.labelAr,
                            tint = if (selected) CyanAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = tool.labelAr,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) CyanAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

private fun toolIcon(tool: EditorTool): ImageVector = when (tool) {
    EditorTool.CLIPS -> Icons.Filled.ContentCut
    EditorTool.SPEED -> Icons.Filled.Speed
    EditorTool.FILTER -> Icons.Filled.AutoFixHigh
    EditorTool.TEXT -> Icons.Filled.TextFields
    EditorTool.AUDIO -> Icons.Filled.MusicNote
    EditorTool.CANVAS -> Icons.Filled.AspectRatio
}

private data class ClipPlayheadMatch(
    val clipIndex: Int,
    val clip: VideoClip?,
    val localEffectiveMs: Long,
)

private fun findClipAtPlayhead(clips: List<VideoClip>, playheadMs: Long): ClipPlayheadMatch {
    if (clips.isEmpty()) return ClipPlayheadMatch(0, null, 0L)
    var cursor = 0L
    clips.forEachIndexed { index, clip ->
        val end = cursor + clip.effectiveDurationMs
        if (playheadMs <= end || index == clips.lastIndex) {
            return ClipPlayheadMatch(index, clip, (playheadMs - cursor).coerceIn(0L, clip.effectiveDurationMs))
        }
        cursor = end
    }
    return ClipPlayheadMatch(0, clips.first(), 0L)
}

private fun buildColorRenderEffect(grade: ColorGrade): RenderEffect? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || grade.isNeutral) return null
    val preset = grade.preset
    val sat = grade.effectiveSaturation
    val contrast = 1f + grade.effectiveContrast
    val brightness = grade.effectiveBrightness * 140f

    val cm = android.graphics.ColorMatrix().apply { setSaturation(sat) }
    val arr = cm.array
    val rScale = preset.redGain * contrast
    val gScale = preset.greenGain * contrast
    val bScale = preset.blueGain * contrast
    val offset = (128f * (1f - contrast)) + brightness

    arr[0] *= rScale; arr[1] *= rScale; arr[2] *= rScale; arr[4] = offset
    arr[5] *= gScale; arr[6] *= gScale; arr[7] *= gScale; arr[9] = offset
    arr[10] *= bScale; arr[11] *= bScale; arr[12] *= bScale; arr[14] = offset

    return RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(cm))
}

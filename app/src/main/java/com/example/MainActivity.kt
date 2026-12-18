package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppDestination
import com.example.ui.EditorViewModel
import com.example.ui.screens.HomeHubScreen
import com.example.ui.screens.StudioEditorScreen
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.KaderTheme
import com.example.ui.theme.ObsidianSurfaceHigh
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                KaderTheme {
                    KaderApp()
                }
            }
        }
    }
}

@Composable
private fun KaderApp(viewModel: EditorViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()

    // Zero-permission Android Photo Picker for creating a new project
    val newProjectPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 12),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                viewModel.createProjectFromMediaUris(uris, uiState.pendingTemplate)
            } else {
                viewModel.prepareTemplate(null)
            }
        },
    )

    // Zero-permission Android Photo Picker for adding more clips to the timeline
    val appendClipPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                viewModel.appendClipsFromUris(uris)
            }
        },
    )

    // Zero-permission SAF picker for background music/audio
    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.setAudioTrackFromUri(uri)
            }
        },
    )

    // Auto-dismiss status toast
    LaunchedEffect(uiState.statusMessage) {
        if (uiState.statusMessage != null) {
            delay(2_400L)
            viewModel.clearStatusMessage()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (uiState.destination) {
            AppDestination.Home -> {
                HomeHubScreen(
                    activeTab = uiState.activeHomeTab,
                    projects = projects,
                    templates = viewModel.templates,
                    isImporting = uiState.isImportingMedia,
                    onTabSelected = viewModel::selectHomeTab,
                    onNewProjectClick = {
                        viewModel.prepareTemplate(null)
                        newProjectPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    onTemplateClick = { template ->
                        viewModel.prepareTemplate(template)
                        newProjectPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    onOpenProject = viewModel::openProject,
                    onRenameProject = viewModel::renameProject,
                    onDuplicateProject = viewModel::duplicateProject,
                    onDeleteProject = viewModel::deleteProject,
                )
            }
            AppDestination.Editor -> {
                val activeProject = uiState.activeProject
                if (activeProject != null) {
                    StudioEditorScreen(
                        project = activeProject,
                        selectedClipId = uiState.selectedClipId,
                        selectedTextId = uiState.selectedTextId,
                        activeTool = uiState.activeTool,
                        playheadMs = uiState.playheadMs,
                        isPlaying = uiState.isPlaying,
                        canUndo = uiState.canUndo,
                        canRedo = uiState.canRedo,
                        showExportSheet = uiState.showExportSheet,
                        exportConfig = uiState.exportConfig,
                        exportState = uiState.exportState,
                        onBack = viewModel::navigateHome,
                        onUndo = viewModel::undo,
                        onRedo = viewModel::redo,
                        onOpenExport = viewModel::openExportSheet,
                        onCloseExport = viewModel::closeExportSheet,
                        onSelectExportResolution = viewModel::selectExportResolution,
                        onSelectExportFrameRate = viewModel::selectExportFrameRate,
                        onStartExport = viewModel::startExport,
                        onCancelExport = viewModel::cancelExport,
                        onShareExportedFile = viewModel::shareExportedVideo,
                        onSelectTool = viewModel::selectTool,
                        onSelectClip = viewModel::selectClip,
                        onSelectText = viewModel::selectTextOverlay,
                        onSeek = viewModel::updatePlayhead,
                        onTogglePlay = viewModel::togglePlaying,
                        onSetPlaying = viewModel::setPlaying,
                        onSplit = viewModel::splitAtPlayhead,
                        onAddClip = {
                            appendClipPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        onDuplicateClip = viewModel::duplicateSelectedClip,
                        onDeleteClip = viewModel::deleteSelectedClip,
                        onMoveClip = viewModel::moveSelectedClip,
                        onTrimClipStart = viewModel::recordUndoSnapshot,
                        onTrimClip = viewModel::trimClip,
                        onSpeedChange = viewModel::updateSelectedClipSpeed,
                        onFilterPreset = viewModel::updateFilterPreset,
                        onColorAdjust = { b, c, s -> viewModel.updateColorAdjustments(b, c, s) },
                        onResetColor = viewModel::resetColorGrade,
                        onAddText = viewModel::addTextOverlay,
                        onUpdateText = viewModel::updateSelectedText,
                        onDeleteText = viewModel::deleteSelectedText,
                        onClipVolumeChange = viewModel::updateSelectedClipVolume,
                        onToggleClipMute = viewModel::toggleSelectedClipMute,
                        onImportAudio = { audioPicker.launch(arrayOf("audio/*")) },
                        onRemoveAudio = viewModel::removeAudioTrack,
                        onAudioVolumeChange = viewModel::updateAudioVolume,
                        onToggleAudioMute = viewModel::toggleAudioMuted,
                        onAspectRatio = viewModel::updateAspectRatio,
                        onRotateClip = viewModel::rotateSelectedClip,
                        onFlipClip = viewModel::flipSelectedClipHorizontal,
                    )
                } else {
                    LaunchedEffect(Unit) { viewModel.navigateHome() }
                }
            }
        }

        // Sleek transient feedback pill
        AnimatedVisibility(
            visible = uiState.statusMessage != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 86.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = ObsidianSurfaceHigh,
                shadowElevation = 6.dp,
            ) {
                Text(
                    text = uiState.statusMessage.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    color = CyanAccent,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                )
            }
        }
    }
}

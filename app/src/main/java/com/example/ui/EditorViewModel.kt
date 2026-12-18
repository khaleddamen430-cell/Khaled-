package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.KaderDatabase
import com.example.data.ProjectRepository
import com.example.media.MediaInspector
import com.example.media.VideoExporter
import com.example.model.AspectRatioPreset
import com.example.model.ColorGrade
import com.example.model.EditorTool
import com.example.model.ExportConfig
import com.example.model.ExportFrameRate
import com.example.model.ExportResolution
import com.example.model.ExportState
import com.example.model.FilterPreset
import com.example.model.HomeTab
import com.example.model.StudioTemplate
import com.example.model.TextFontStyle
import com.example.model.TextOverlay
import com.example.model.TextPositionPreset
import com.example.model.VideoClip
import com.example.model.VideoProject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface AppDestination {
    data object Home : AppDestination
    data object Editor : AppDestination
}

data class EditorUiState(
    val destination: AppDestination = AppDestination.Home,
    val activeHomeTab: HomeTab = HomeTab.PROJECTS,
    val activeProject: VideoProject? = null,
    val selectedClipId: String? = null,
    val selectedTextId: String? = null,
    val activeTool: EditorTool = EditorTool.CLIPS,
    val playheadMs: Long = 0L,
    val isPlaying: Boolean = false,
    val isImportingMedia: Boolean = false,
    val showExportSheet: Boolean = false,
    val exportConfig: ExportConfig = ExportConfig(),
    val exportState: ExportState = ExportState.Idle,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val statusMessage: String? = null,
    val pendingTemplate: StudioTemplate? = null,
)

class EditorViewModel(application: Application) : AndroidViewModel(application) {

    private val database = KaderDatabase.getInstance(application)
    private val repository = ProjectRepository(database.projectDao())
    private val exporter = VideoExporter(application)

    val projects: StateFlow<List<VideoProject>> = repository.allProjects.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val templates: List<StudioTemplate> = listOf(
        StudioTemplate(
            id = "tpl_desert_cinema",
            titleAr = "سينما الغروب 4K",
            subtitleAr = "ألوان كهرمانية دافئة • نسبة يوتيوب",
            aspectRatio = AspectRatioPreset.LANDSCAPE_16_9,
            filterPreset = FilterPreset.TEAL_AMBER,
            speed = 1.0f,
            sampleText = "رحلة لا تُنسى",
            textColorArgb = 0xFFFFFFFFL,
            previewDrawableRes = R.drawable.img_project_demo_one,
            tagAr = "16:9",
        ),
        StudioTemplate(
            id = "tpl_night_reel",
            titleAr = "ريلز ليلي حاد",
            subtitleAr = "تباين بارد وسرعة ديناميكية",
            aspectRatio = AspectRatioPreset.PORTRAIT_9_16,
            filterPreset = FilterPreset.COOL,
            speed = 1.25f,
            sampleText = "أضواء المدينة",
            textColorArgb = 0xFF00E5FFL,
            previewDrawableRes = R.drawable.img_project_demo_two,
            tagAr = "9:16",
        ),
        StudioTemplate(
            id = "tpl_slowmo_product",
            titleAr = "عرض منتج بطيء",
            subtitleAr = "حركة بطيئة 0.5x • تدرج سينمائي",
            aspectRatio = AspectRatioPreset.SQUARE_1_1,
            filterPreset = FilterPreset.CINEMA,
            speed = 0.5f,
            sampleText = "التفاصيل تصنع الفرق",
            textColorArgb = 0xFFFFB300L,
            previewDrawableRes = R.drawable.img_project_demo_three,
            tagAr = "1:1",
        ),
    )

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private val undoStack = ArrayDeque<VideoProject>()
    private val redoStack = ArrayDeque<VideoProject>()

    fun selectHomeTab(tab: HomeTab) {
        _uiState.update { it.copy(activeHomeTab = tab) }
    }

    fun prepareTemplate(template: StudioTemplate?) {
        _uiState.update { it.copy(pendingTemplate = template) }
    }

    fun createProjectFromMediaUris(uris: List<Uri>, template: StudioTemplate? = null) {
        if (uris.isEmpty()) return
        val app = getApplication<Application>()
        viewModelScope.launch {
            _uiState.update { it.copy(isImportingMedia = true) }
            val importedClips = uris.map { uri ->
                persistReadPermissionIfPossible(app, uri)
                val baseClip = MediaInspector.inspectVideo(app, uri)
                if (template != null) baseClip.copy(speed = template.speed) else baseClip
            }

            val firstClip = importedClips.first()
            val inferredAspect = template?.aspectRatio ?: when {
                firstClip.width > firstClip.height -> AspectRatioPreset.LANDSCAPE_16_9
                firstClip.width == firstClip.height -> AspectRatioPreset.SQUARE_1_1
                else -> AspectRatioPreset.PORTRAIT_9_16
            }

            val overlays = if (template != null) {
                listOf(
                    TextOverlay(
                        text = template.sampleText,
                        startMs = 0L,
                        endMs = importedClips.sumOf { it.effectiveDurationMs }.coerceAtMost(4_000L).coerceAtLeast(1_000L),
                        colorArgb = template.textColorArgb,
                        position = TextPositionPreset.CENTER,
                    )
                )
            } else {
                emptyList()
            }

            val project = VideoProject(
                title = template?.titleAr ?: "مشروع ${projects.value.size + 1}",
                aspectRatio = inferredAspect,
                clips = importedClips,
                textOverlays = overlays,
                colorGrade = ColorGrade(preset = template?.filterPreset ?: FilterPreset.ORIGINAL),
                coverThumbnailPath = firstClip.thumbnailPaths.firstOrNull(),
            )

            repository.saveProject(project)
            undoStack.clear()
            redoStack.clear()
            _uiState.update {
                it.copy(
                    destination = AppDestination.Editor,
                    activeProject = project,
                    selectedClipId = firstClip.id,
                    selectedTextId = overlays.firstOrNull()?.id,
                    activeTool = EditorTool.CLIPS,
                    playheadMs = 0L,
                    isPlaying = false,
                    isImportingMedia = false,
                    canUndo = false,
                    canRedo = false,
                    pendingTemplate = null,
                    exportState = ExportState.Idle,
                    statusMessage = "تم استيراد ${importedClips.size} مقطع بنجاح",
                )
            }
        }
    }

    fun appendClipsFromUris(uris: List<Uri>) {
        val current = _uiState.value.activeProject ?: return
        if (uris.isEmpty()) return
        val app = getApplication<Application>()
        viewModelScope.launch {
            _uiState.update { it.copy(isImportingMedia = true) }
            val added = uris.map { uri ->
                persistReadPermissionIfPossible(app, uri)
                MediaInspector.inspectVideo(app, uri)
            }
            pushUndo(current)
            val updated = current.copy(clips = current.clips + added)
            commitProject(updated, selectedClipId = added.first().id)
            _uiState.update {
                it.copy(
                    isImportingMedia = false,
                    statusMessage = "تمت إضافة ${added.size} مقطع إلى الخط الزمني",
                )
            }
        }
    }

    fun setAudioTrackFromUri(uri: Uri) {
        val current = _uiState.value.activeProject ?: return
        val app = getApplication<Application>()
        viewModelScope.launch {
            persistReadPermissionIfPossible(app, uri)
            val title = MediaInspector.queryAudioTitle(app, uri)
            pushUndo(current)
            val updated = current.copy(
                audioTrackUri = uri.toString(),
                audioTrackTitle = title,
                isAudioMuted = false,
            )
            commitProject(updated)
            _uiState.update { it.copy(statusMessage = "تمت إضافة المسار الصوتي: $title") }
        }
    }

    fun removeAudioTrack() {
        updateProjectWithUndo { it.copy(audioTrackUri = null, audioTrackTitle = null) }
    }

    fun updateAudioVolume(volume: Float) {
        updateProjectDirect { it.copy(audioVolume = volume.coerceIn(0f, 1.5f)) }
    }

    fun toggleAudioMuted() {
        updateProjectWithUndo { it.copy(isAudioMuted = !it.isAudioMuted) }
    }

    fun openProject(project: VideoProject) {
        undoStack.clear()
        redoStack.clear()
        _uiState.update {
            it.copy(
                destination = AppDestination.Editor,
                activeProject = project,
                selectedClipId = project.clips.firstOrNull()?.id,
                selectedTextId = project.textOverlays.firstOrNull()?.id,
                activeTool = EditorTool.CLIPS,
                playheadMs = 0L,
                isPlaying = false,
                canUndo = false,
                canRedo = false,
                exportState = ExportState.Idle,
            )
        }
    }

    fun navigateHome() {
        val current = _uiState.value.activeProject
        if (current != null) {
            viewModelScope.launch { repository.saveProject(current) }
        }
        exporter.cancel()
        _uiState.update {
            it.copy(
                destination = AppDestination.Home,
                isPlaying = false,
                showExportSheet = false,
                exportState = ExportState.Idle,
            )
        }
    }

    fun renameProject(projectId: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val target = projects.value.firstOrNull { it.id == projectId } ?: return@launch
            val updated = target.copy(title = clean)
            repository.saveProject(updated)
            if (_uiState.value.activeProject?.id == projectId) {
                _uiState.update { it.copy(activeProject = updated) }
            }
        }
    }

    fun duplicateProject(project: VideoProject) {
        viewModelScope.launch {
            val copy = project.copy(
                id = UUID.randomUUID().toString(),
                title = "${project.title} (نسخة)",
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
            )
            repository.saveProject(copy)
            _uiState.update { it.copy(statusMessage = "تم نسخ المشروع") }
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
            _uiState.update { it.copy(statusMessage = "تم حذف المشروع") }
        }
    }

    fun selectTool(tool: EditorTool) {
        _uiState.update { it.copy(activeTool = tool) }
    }

    fun selectClip(clipId: String) {
        _uiState.update { it.copy(selectedClipId = clipId, activeTool = EditorTool.CLIPS) }
    }

    fun selectTextOverlay(textId: String?) {
        _uiState.update { it.copy(selectedTextId = textId) }
    }

    fun updatePlayhead(ms: Long) {
        val total = _uiState.value.activeProject?.totalDurationMs ?: 0L
        val clamped = ms.coerceIn(0L, total.coerceAtLeast(0L))
        _uiState.update { it.copy(playheadMs = clamped) }
    }

    fun setPlaying(playing: Boolean) {
        _uiState.update { it.copy(isPlaying = playing) }
    }

    fun togglePlaying() {
        _uiState.update { state ->
            val total = state.activeProject?.totalDurationMs ?: 0L
            val nextHead = if (!state.isPlaying && state.playheadMs >= total - 150L) 0L else state.playheadMs
            state.copy(isPlaying = !state.isPlaying, playheadMs = nextHead)
        }
    }

    fun splitAtPlayhead() {
        val project = _uiState.value.activeProject ?: return
        val head = _uiState.value.playheadMs
        var cursor = 0L
        val idx = project.clips.indexOfFirst { clip ->
            val end = cursor + clip.effectiveDurationMs
            val inside = head > cursor + 250L && head < end - 250L
            if (!inside) cursor = end
            inside
        }
        if (idx < 0) {
            _uiState.update { it.copy(statusMessage = "ضع المؤشر داخل المقطع لتقسيمه") }
            return
        }

        val clip = project.clips[idx]
        val localEffectiveMs = head - cursor
        val localSourceDelta = (localEffectiveMs * clip.speed).toLong()
        val splitPointSourceMs = (clip.trimStartMs + localSourceDelta)
            .coerceIn(clip.trimStartMs + 250L, clip.trimEndMs - 250L)

        val firstPart = clip.copy(trimEndMs = splitPointSourceMs)
        val secondPart = clip.copy(
            id = UUID.randomUUID().toString(),
            trimStartMs = splitPointSourceMs,
        )

        pushUndo(project)
        val newClips = project.clips.toMutableList().apply {
            removeAt(idx)
            add(idx, firstPart)
            add(idx + 1, secondPart)
        }
        commitProject(project.copy(clips = newClips), selectedClipId = secondPart.id)
        _uiState.update { it.copy(statusMessage = "تم تقسيم المقطع بنجاح") }
    }

    fun duplicateSelectedClip() {
        val project = _uiState.value.activeProject ?: return
        val selId = _uiState.value.selectedClipId ?: return
        val idx = project.clips.indexOfFirst { it.id == selId }
        if (idx < 0) return
        val copy = project.clips[idx].copy(id = UUID.randomUUID().toString())
        pushUndo(project)
        val newClips = project.clips.toMutableList().apply { add(idx + 1, copy) }
        commitProject(project.copy(clips = newClips), selectedClipId = copy.id)
        _uiState.update { it.copy(statusMessage = "تم تكرار المقطع") }
    }

    fun deleteSelectedClip() {
        val project = _uiState.value.activeProject ?: return
        if (project.clips.size <= 1) {
            _uiState.update { it.copy(statusMessage = "يجب الإبقاء على مقطع واحد على الأقل") }
            return
        }
        val selId = _uiState.value.selectedClipId ?: return
        pushUndo(project)
        val newClips = project.clips.filterNot { it.id == selId }
        commitProject(project.copy(clips = newClips), selectedClipId = newClips.firstOrNull()?.id)
        _uiState.update { it.copy(statusMessage = "تم حذف المقطع", playheadMs = 0L) }
    }

    fun moveSelectedClip(direction: Int) {
        val project = _uiState.value.activeProject ?: return
        val selId = _uiState.value.selectedClipId ?: return
        val idx = project.clips.indexOfFirst { it.id == selId }
        val target = idx + direction
        if (idx < 0 || target !in project.clips.indices) return
        pushUndo(project)
        val list = project.clips.toMutableList()
        val item = list.removeAt(idx)
        list.add(target, item)
        commitProject(project.copy(clips = list), selectedClipId = item.id)
    }

    fun trimClip(clipId: String, newTrimStartMs: Long, newTrimEndMs: Long) {
        updateProjectDirect { project ->
            project.copy(
                clips = project.clips.map { clip ->
                    if (clip.id == clipId) {
                        val clampedStart = newTrimStartMs.coerceIn(0L, clip.sourceDurationMs - 300L)
                        val clampedEnd = newTrimEndMs.coerceIn(clampedStart + 300L, clip.sourceDurationMs)
                        clip.copy(trimStartMs = clampedStart, trimEndMs = clampedEnd)
                    } else clip
                }
            )
        }
    }

    fun recordUndoSnapshot() {
        _uiState.value.activeProject?.let { pushUndo(it) }
    }

    fun updateSelectedClipSpeed(speed: Float) {
        val selId = _uiState.value.selectedClipId ?: return
        updateProjectWithUndo { project ->
            project.copy(
                clips = project.clips.map {
                    if (it.id == selId) it.copy(speed = speed.coerceIn(0.25f, 4.0f)) else it
                }
            )
        }
    }

    fun updateSelectedClipVolume(volume: Float) {
        val selId = _uiState.value.selectedClipId ?: return
        updateProjectDirect { project ->
            project.copy(
                clips = project.clips.map {
                    if (it.id == selId) it.copy(volume = volume.coerceIn(0f, 2f), isMuted = volume <= 0.01f) else it
                }
            )
        }
    }

    fun toggleSelectedClipMute() {
        val selId = _uiState.value.selectedClipId ?: return
        updateProjectWithUndo { project ->
            project.copy(
                clips = project.clips.map {
                    if (it.id == selId) it.copy(isMuted = !it.isMuted) else it
                }
            )
        }
    }

    fun rotateSelectedClip() {
        val selId = _uiState.value.selectedClipId ?: return
        updateProjectWithUndo { project ->
            project.copy(
                clips = project.clips.map {
                    if (it.id == selId) it.copy(rotationDegrees = (it.rotationDegrees + 90) % 360) else it
                }
            )
        }
    }

    fun flipSelectedClipHorizontal() {
        val selId = _uiState.value.selectedClipId ?: return
        updateProjectWithUndo { project ->
            project.copy(
                clips = project.clips.map {
                    if (it.id == selId) it.copy(isFlippedH = !it.isFlippedH) else it
                }
            )
        }
    }

    fun updateAspectRatio(preset: AspectRatioPreset) {
        updateProjectWithUndo { it.copy(aspectRatio = preset) }
    }

    fun updateFilterPreset(preset: FilterPreset) {
        updateProjectWithUndo { it.copy(colorGrade = it.colorGrade.copy(preset = preset)) }
    }

    fun updateColorAdjustments(brightness: Float? = null, contrast: Float? = null, saturation: Float? = null) {
        updateProjectDirect { project ->
            val g = project.colorGrade
            project.copy(
                colorGrade = g.copy(
                    brightness = brightness ?: g.brightness,
                    contrast = contrast ?: g.contrast,
                    saturation = saturation ?: g.saturation,
                )
            )
        }
    }

    fun resetColorGrade() {
        updateProjectWithUndo { it.copy(colorGrade = ColorGrade()) }
    }

    fun addTextOverlay(text: String) {
        val project = _uiState.value.activeProject ?: return
        val clean = text.trim()
        if (clean.isEmpty()) return
        val start = _uiState.value.playheadMs.coerceIn(0L, (project.totalDurationMs - 500L).coerceAtLeast(0L))
        val end = (start + 4_000L).coerceAtMost(project.totalDurationMs.coerceAtLeast(start + 1_000L))
        val overlay = TextOverlay(text = clean, startMs = start, endMs = end)
        pushUndo(project)
        commitProject(
            project.copy(textOverlays = project.textOverlays + overlay),
            selectedTextId = overlay.id,
        )
        _uiState.update { it.copy(statusMessage = "تمت إضافة النص") }
    }

    fun updateSelectedText(transform: (TextOverlay) -> TextOverlay) {
        val id = _uiState.value.selectedTextId ?: return
        updateProjectDirect { project ->
            project.copy(
                textOverlays = project.textOverlays.map { if (it.id == id) transform(it) else it }
            )
        }
    }

    fun deleteSelectedText() {
        val id = _uiState.value.selectedTextId ?: return
        updateProjectWithUndo { project ->
            val nextList = project.textOverlays.filterNot { it.id == id }
            _uiState.update { it.copy(selectedTextId = nextList.firstOrNull()?.id) }
            project.copy(textOverlays = nextList)
        }
    }

    fun undo() {
        val current = _uiState.value.activeProject ?: return
        if (undoStack.isEmpty()) return
        redoStack.addLast(current)
        val previous = undoStack.removeLast()
        commitProject(previous, updateUndoFlags = true)
    }

    fun redo() {
        val current = _uiState.value.activeProject ?: return
        if (redoStack.isEmpty()) return
        undoStack.addLast(current)
        val restored = redoStack.removeLast()
        commitProject(restored, updateUndoFlags = true)
    }

    fun openExportSheet() {
        _uiState.update { it.copy(showExportSheet = true, isPlaying = false, exportState = ExportState.Idle) }
    }

    fun closeExportSheet() {
        exporter.cancel()
        _uiState.update { it.copy(showExportSheet = false, exportState = ExportState.Idle) }
    }

    fun selectExportResolution(resolution: ExportResolution) {
        _uiState.update { it.copy(exportConfig = it.exportConfig.copy(resolution = resolution)) }
    }

    fun selectExportFrameRate(frameRate: ExportFrameRate) {
        _uiState.update { it.copy(exportConfig = it.exportConfig.copy(frameRate = frameRate)) }
    }

    fun startExport() {
        val project = _uiState.value.activeProject ?: return
        val config = _uiState.value.exportConfig
        exporter.startExport(project, config) { state ->
            _uiState.update { it.copy(exportState = state) }
        }
    }

    fun cancelExport() {
        exporter.cancel()
        _uiState.update { it.copy(exportState = ExportState.Idle, statusMessage = "تم إلغاء التصدير") }
    }

    fun shareExportedVideo(filePath: String) {
        val title = _uiState.value.activeProject?.title ?: "فيديو من كادر"
        exporter.shareExportedFile(filePath, title)
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun pushUndo(snapshot: VideoProject) {
        if (undoStack.size >= 30) undoStack.removeFirst()
        undoStack.addLast(snapshot)
        redoStack.clear()
    }

    private fun updateProjectWithUndo(transform: (VideoProject) -> VideoProject) {
        val current = _uiState.value.activeProject ?: return
        pushUndo(current)
        commitProject(transform(current))
    }

    private fun updateProjectDirect(transform: (VideoProject) -> VideoProject) {
        val current = _uiState.value.activeProject ?: return
        commitProject(transform(current))
    }

    private fun commitProject(
        updated: VideoProject,
        selectedClipId: String? = _uiState.value.selectedClipId,
        selectedTextId: String? = _uiState.value.selectedTextId,
        updateUndoFlags: Boolean = true,
    ) {
        val normalizedClipId = if (updated.clips.any { it.id == selectedClipId }) selectedClipId else updated.clips.firstOrNull()?.id
        val normalizedTextId = if (updated.textOverlays.any { it.id == selectedTextId }) selectedTextId else updated.textOverlays.firstOrNull()?.id
        val withTime = updated.copy(updatedAt = System.currentTimeMillis())

        _uiState.update {
            it.copy(
                activeProject = withTime,
                selectedClipId = normalizedClipId,
                selectedTextId = normalizedTextId,
                canUndo = if (updateUndoFlags) undoStack.isNotEmpty() else it.canUndo,
                canRedo = if (updateUndoFlags) redoStack.isNotEmpty() else it.canRedo,
            )
        }
        viewModelScope.launch { repository.saveProject(withTime) }
    }

    private fun persistReadPermissionIfPossible(app: Application, uri: Uri) {
        runCatching {
            app.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
    }

    override fun onCleared() {
        exporter.cancel()
        super.onCleared()
    }
}

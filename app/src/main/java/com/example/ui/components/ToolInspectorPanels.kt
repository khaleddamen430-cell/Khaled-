package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AspectRatioPreset
import com.example.model.EditorTool
import com.example.model.FilterPreset
import com.example.model.SpeedPresets
import com.example.model.TextColorPalette
import com.example.model.TextFontStyle
import com.example.model.TextOverlay
import com.example.model.TextPositionPreset
import com.example.model.TimeFormatter
import com.example.model.VideoClip
import com.example.model.VideoProject
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.TimecodeFontFamily

@Composable
fun ToolInspectorPanel(
    activeTool: EditorTool,
    project: VideoProject,
    selectedClip: VideoClip?,
    selectedText: TextOverlay?,
    onSplit: () -> Unit,
    onAddClip: () -> Unit,
    onDuplicateClip: () -> Unit,
    onDeleteClip: () -> Unit,
    onMoveClip: (Int) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onFilterPreset: (FilterPreset) -> Unit,
    onColorAdjust: (brightness: Float?, contrast: Float?, saturation: Float?) -> Unit,
    onResetColor: () -> Unit,
    onAddText: (String) -> Unit,
    onUpdateText: ((TextOverlay) -> TextOverlay) -> Unit,
    onDeleteText: () -> Unit,
    onSelectText: (String) -> Unit,
    onClipVolumeChange: (Float) -> Unit,
    onToggleClipMute: () -> Unit,
    onImportAudio: () -> Unit,
    onRemoveAudio: () -> Unit,
    onAudioVolumeChange: (Float) -> Unit,
    onToggleAudioMute: () -> Unit,
    onAspectRatio: (AspectRatioPreset) -> Unit,
    onRotateClip: () -> Unit,
    onFlipClip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        border = BorderStroke(1.dp, ObsidianOutline),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (activeTool) {
                EditorTool.CLIPS -> ClipsInspector(
                    selectedClip = selectedClip,
                    clipCount = project.clips.size,
                    onSplit = onSplit,
                    onAddClip = onAddClip,
                    onDuplicateClip = onDuplicateClip,
                    onDeleteClip = onDeleteClip,
                    onMoveClip = onMoveClip,
                )
                EditorTool.SPEED -> SpeedInspector(
                    selectedClip = selectedClip,
                    onSpeedChange = onSpeedChange,
                )
                EditorTool.FILTER -> ColorGradingInspector(
                    project = project,
                    onFilterPreset = onFilterPreset,
                    onColorAdjust = onColorAdjust,
                    onResetColor = onResetColor,
                )
                EditorTool.TEXT -> TextOverlayInspector(
                    overlays = project.textOverlays,
                    selectedText = selectedText,
                    totalDurationMs = project.totalDurationMs,
                    onAddText = onAddText,
                    onUpdateText = onUpdateText,
                    onDeleteText = onDeleteText,
                    onSelectText = onSelectText,
                )
                EditorTool.AUDIO -> AudioInspector(
                    project = project,
                    selectedClip = selectedClip,
                    onClipVolumeChange = onClipVolumeChange,
                    onToggleClipMute = onToggleClipMute,
                    onImportAudio = onImportAudio,
                    onRemoveAudio = onRemoveAudio,
                    onAudioVolumeChange = onAudioVolumeChange,
                    onToggleAudioMute = onToggleAudioMute,
                )
                EditorTool.CANVAS -> CanvasInspector(
                    project = project,
                    selectedClip = selectedClip,
                    onAspectRatio = onAspectRatio,
                    onRotateClip = onRotateClip,
                    onFlipClip = onFlipClip,
                )
            }
        }
    }
}

@Composable
private fun ClipsInspector(
    selectedClip: VideoClip?,
    clipCount: Int,
    onSplit: () -> Unit,
    onAddClip: () -> Unit,
    onDuplicateClip: () -> Unit,
    onDeleteClip: () -> Unit,
    onMoveClip: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = selectedClip?.displayName ?: "اختر مقطعاً للتعديل",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (selectedClip != null) {
            Text(
                text = "${TimeFormatter.formatMs(selectedClip.effectiveDurationMs)} • ${selectedClip.width}×${selectedClip.height}",
                fontFamily = TimecodeFontFamily,
                style = MaterialTheme.typography.labelSmall,
                color = CyanAccent,
            )
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        InspectorActionButton(Icons.Filled.ContentCut, "تقسيم", CyanAccent, "tool_action_split", onSplit)
        InspectorActionButton(Icons.Filled.Add, "إضافة", CyanAccent, "tool_action_add_clip", onAddClip)
        InspectorActionButton(Icons.Filled.ContentCopy, "تكرار", MaterialTheme.colorScheme.onSurface, "tool_action_duplicate", onDuplicateClip)
        InspectorActionButton(Icons.AutoMirrored.Filled.ArrowForward, "يمين", MaterialTheme.colorScheme.onSurface, "tool_action_move_prev") { onMoveClip(-1) }
        InspectorActionButton(Icons.AutoMirrored.Filled.ArrowBack, "يسار", MaterialTheme.colorScheme.onSurface, "tool_action_move_next") { onMoveClip(1) }
        if (clipCount > 1) {
            InspectorActionButton(Icons.Filled.Delete, "حذف", CoralAccent, "tool_action_delete_clip", onDeleteClip)
        }
    }
}

@Composable
private fun InspectorActionButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ObsidianSurfaceHigh,
        border = BorderStroke(1.dp, ObsidianOutline),
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = tint)
        }
    }
}

@Composable
private fun SpeedInspector(
    selectedClip: VideoClip?,
    onSpeedChange: (Float) -> Unit,
) {
    val speed = selectedClip?.speed ?: 1.0f
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("سرعة المقطع", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        Surface(shape = RoundedCornerShape(8.dp), color = CyanContainer) {
            Text(
                text = String.format(java.util.Locale.US, "%.2fx", speed),
                fontFamily = TimecodeFontFamily,
                style = MaterialTheme.typography.labelLarge,
                color = CyanAccent,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            )
        }
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(SpeedPresets) { preset ->
            val active = kotlin.math.abs(speed - preset) < 0.03f
            FilterChip(
                selected = active,
                onClick = { onSpeedChange(preset) },
                label = {
                    Text(
                        text = "${preset}x",
                        fontFamily = TimecodeFontFamily,
                        style = MaterialTheme.typography.labelMedium,
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = CyanContainer,
                    selectedLabelColor = CyanAccent,
                ),
            )
        }
    }
    Slider(
        value = speed,
        onValueChange = { onSpeedChange((it * 20).toInt() / 20f) },
        valueRange = 0.25f..4.0f,
        colors = SliderDefaults.colors(
            thumbColor = CyanAccent,
            activeTrackColor = CyanAccent,
            inactiveTrackColor = ObsidianOutline,
        ),
        modifier = Modifier.testTag("speed_slider"),
    )
    if (selectedClip != null) {
        Text(
            text = "المدة بعد التعديل: ${TimeFormatter.formatMs(selectedClip.effectiveDurationMs)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ColorGradingInspector(
    project: VideoProject,
    onFilterPreset: (FilterPreset) -> Unit,
    onColorAdjust: (brightness: Float?, contrast: Float?, saturation: Float?) -> Unit,
    onResetColor: () -> Unit,
) {
    val grade = project.colorGrade
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("الفلاتر وتصحيح الألوان", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        TextButton(onClick = onResetColor, contentPadding = PaddingValues(horizontal = 8.dp)) {
            Icon(Icons.Filled.Refresh, contentDescription = null, tint = AmberAccent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("إعادة ضبط", color = AmberAccent, style = MaterialTheme.typography.labelMedium)
        }
    }

    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(FilterPreset.entries) { preset ->
            val selected = grade.preset == preset
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selected) CyanContainer else ObsidianSurfaceHigh,
                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) CyanAccent else ObsidianOutline),
                modifier = Modifier
                    .clickable { onFilterPreset(preset) }
                    .testTag("filter_chip_${preset.id}"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 36.dp, height = 16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                Color(
                                    red = (0.5f * preset.redGain + preset.brightnessOffset).coerceIn(0f, 1f),
                                    green = (0.5f * preset.greenGain + preset.brightnessOffset).coerceIn(0f, 1f),
                                    blue = (0.55f * preset.blueGain + preset.brightnessOffset).coerceIn(0f, 1f),
                                )
                            )
                    )
                    Text(
                        text = preset.labelAr,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) CyanAccent else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }

    LabeledSlider("السطوع", grade.brightness, -0.5f..0.5f) { onColorAdjust(it, null, null) }
    LabeledSlider("التباين", grade.contrast, -0.4f..0.5f) { onColorAdjust(null, it, null) }
    LabeledSlider("التشبع", grade.saturation, -1.0f..1.0f) { onColorAdjust(null, null, it) }
}

@Composable
private fun TextOverlayInspector(
    overlays: List<TextOverlay>,
    selectedText: TextOverlay?,
    totalDurationMs: Long,
    onAddText: (String) -> Unit,
    onUpdateText: ((TextOverlay) -> TextOverlay) -> Unit,
    onDeleteText: () -> Unit,
    onSelectText: (String) -> Unit,
) {
    var draft by remember { mutableStateOf("") }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            placeholder = { Text("اكتب عنواناً يظهر على الفيديو...") },
            singleLine = true,
            modifier = Modifier
                .weight(1f)
                .testTag("add_text_input"),
        )
        Button(
            onClick = {
                if (draft.trim().isNotEmpty()) {
                    onAddText(draft)
                    draft = ""
                }
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = CyanAccent,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("add_text_button"),
        ) {
            Icon(Icons.Filled.Add, contentDescription = "إضافة نص", modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("إضافة")
        }
    }

    if (overlays.isNotEmpty()) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(overlays, key = { it.id }) { item ->
                val isSelected = item.id == selectedText?.id
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectText(item.id) },
                    leadingIcon = { Icon(Icons.Filled.TextFields, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(item.text, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }
    }

    if (selectedText != null) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("تنسيق النص المحدد", style = MaterialTheme.typography.titleSmall, color = CyanAccent)
            TextButton(onClick = onDeleteText) {
                Icon(Icons.Filled.Delete, contentDescription = null, tint = CoralAccent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("حذف النص", color = CoralAccent, style = MaterialTheme.typography.labelMedium)
            }
        }

        // Color swatches
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("اللون:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextColorPalette.forEach { color ->
                val argb = color.toArgb().toLong() and 0xFFFFFFFFL
                val isSelected = (selectedText.colorArgb and 0xFFFFFFFFL) == argb
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable { onUpdateText { it.copy(colorArgb = argb) } },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(if (isSelected) 3.dp else 1.dp, if (isSelected) CyanAccent else ObsidianOutline, CircleShape)
                    )
                }
            }
        }

        // Position & Font Style
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextPositionPreset.entries.forEach { pos ->
                FilterChip(
                    selected = selectedText.position == pos,
                    onClick = { onUpdateText { it.copy(position = pos, normalizedOffsetY = 0f) } },
                    label = { Text(pos.labelAr, style = MaterialTheme.typography.labelMedium) },
                )
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("خلفية", style = MaterialTheme.typography.bodySmall)
                Switch(
                    checked = selectedText.hasBackgroundPill,
                    onCheckedChange = { checked -> onUpdateText { it.copy(hasBackgroundPill = checked) } },
                    colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = CyanAccent),
                )
            }
        }

        // Font styles
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextFontStyle.entries.forEach { style ->
                FilterChip(
                    selected = selectedText.fontStyle == style,
                    onClick = { onUpdateText { it.copy(fontStyle = style) } },
                    label = { Text(style.labelAr, style = MaterialTheme.typography.labelMedium) },
                )
            }
        }

        LabeledSlider("حجم الخط", selectedText.fontSizeSp, 16f..42f, displayPercent = false) { sz ->
            onUpdateText { it.copy(fontSizeSp = sz) }
        }
        if (totalDurationMs > 1_000L) {
            LabeledSlider("وقت الظهور (ثانية)", selectedText.startMs / 1000f, 0f..(totalDurationMs / 1000f), displayPercent = false) { s ->
                val newStart = (s * 1000f).toLong()
                onUpdateText { it.copy(startMs = newStart, endMs = it.endMs.coerceAtLeast(newStart + 500L)) }
            }
        }
    }
}

@Composable
private fun AudioInspector(
    project: VideoProject,
    selectedClip: VideoClip?,
    onClipVolumeChange: (Float) -> Unit,
    onToggleClipMute: () -> Unit,
    onImportAudio: () -> Unit,
    onRemoveAudio: () -> Unit,
    onAudioVolumeChange: (Float) -> Unit,
    onToggleAudioMute: () -> Unit,
) {
    // Original clip audio
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("صوت الفيديو الأصلي", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        OutlinedButton(onClick = onToggleClipMute, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
            Icon(
                imageVector = if (selectedClip?.isMuted == true) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = null,
                tint = if (selectedClip?.isMuted == true) CoralAccent else CyanAccent,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(if (selectedClip?.isMuted == true) "مكتوم" else "مفعل", style = MaterialTheme.typography.labelMedium)
        }
    }
    LabeledSlider("مستوى الصوت", if (selectedClip?.isMuted == true) 0f else (selectedClip?.volume ?: 1f), 0f..1.5f) {
        onClipVolumeChange(it)
    }

    // Background Music Track
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (project.audioTrackUri != null) AmberContainer.copy(alpha = 0.65f) else ObsidianSurfaceHigh,
        border = BorderStroke(1.dp, if (project.audioTrackUri != null) AmberAccent.copy(alpha = 0.5f) else ObsidianOutline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.LibraryMusic, contentDescription = null, tint = AmberAccent)
                    Text(
                        text = project.audioTrackTitle ?: "إضافة موسيقى أو صوت من جهازك",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (project.audioTrackUri == null) {
                    Button(
                        onClick = onImportAudio,
                        colors = ButtonDefaults.buttonColors(containerColor = AmberAccent, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("import_audio_button"),
                    ) {
                        Text("اختيار", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Row {
                        TextButton(onClick = onToggleAudioMute) {
                            Text(if (project.isAudioMuted) "تشغيل" else "كتم", color = AmberAccent)
                        }
                        TextButton(onClick = onRemoveAudio) {
                            Text("حذف", color = CoralAccent)
                        }
                    }
                }
            }
            if (project.audioTrackUri != null) {
                LabeledSlider("مستوى الموسيقى", if (project.isAudioMuted) 0f else project.audioVolume, 0f..1.5f) {
                    onAudioVolumeChange(it)
                }
            }
        }
    }
}

@Composable
private fun CanvasInspector(
    project: VideoProject,
    selectedClip: VideoClip?,
    onAspectRatio: (AspectRatioPreset) -> Unit,
    onRotateClip: () -> Unit,
    onFlipClip: () -> Unit,
) {
    Text("نسبة أبعاد الفيديو", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AspectRatioPreset.entries.forEach { preset ->
            val selected = project.aspectRatio == preset
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selected) CyanContainer else ObsidianSurfaceHigh,
                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) CyanAccent else ObsidianOutline),
                modifier = Modifier
                    .weight(1f)
                    .clickable { onAspectRatio(preset) }
                    .testTag("aspect_ratio_${preset.id}"),
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = preset.label,
                        fontFamily = TimecodeFontFamily,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) CyanAccent else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = preset.subtitle.substringBefore(" /"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedButton(
            onClick = onRotateClip,
            modifier = Modifier
                .weight(1f)
                .testTag("rotate_clip_button"),
        ) {
            Icon(Icons.Filled.RotateRight, contentDescription = null, tint = CyanAccent)
            Spacer(Modifier.width(6.dp))
            Text("تدوير 90° (${selectedClip?.rotationDegrees ?: 0}°)")
        }
        OutlinedButton(
            onClick = onFlipClip,
            modifier = Modifier
                .weight(1f)
                .testTag("flip_clip_button"),
        ) {
            Icon(Icons.Filled.Flip, contentDescription = null, tint = AmberAccent)
            Spacer(Modifier.width(6.dp))
            Text(if (selectedClip?.isFlippedH == true) "معكوس" else "قلب أفقي")
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    displayPercent: Boolean = true,
    onValueChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = if (displayPercent) "${(value * 100).toInt()}%" else String.format(java.util.Locale.US, "%.1f", value),
                fontFamily = TimecodeFontFamily,
                style = MaterialTheme.typography.labelSmall,
                color = CyanAccent,
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = CyanAccent,
                activeTrackColor = CyanAccent,
                inactiveTrackColor = ObsidianOutline,
            ),
            modifier = Modifier.height(30.dp),
        )
    }
}

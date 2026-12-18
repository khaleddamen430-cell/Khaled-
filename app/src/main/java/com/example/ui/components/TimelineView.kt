package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.TimeFormatter
import com.example.model.VideoClip
import com.example.model.VideoProject
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.TimecodeFontFamily
import kotlinx.coroutines.flow.distinctUntilChanged
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

private const val DP_PER_SECOND = 64f

@Composable
fun TimelineView(
    project: VideoProject,
    selectedClipId: String?,
    selectedTextId: String?,
    playheadMs: Long,
    isPlaying: Boolean,
    onSeek: (Long) -> Unit,
    onSelectClip: (String) -> Unit,
    onSelectText: (String) -> Unit,
    onAddClipClick: () -> Unit,
    onTrimClipStart: () -> Unit,
    onTrimClip: (clipId: String, newStartMs: Long, newEndMs: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val totalMs = project.totalDurationMs.coerceAtLeast(1_000L)
    val density = LocalDensity.current
    val pxPerSecond = with(density) { DP_PER_SECOND.dp.toPx() }
    val pxPerMs = pxPerSecond / 1000f
    val scrollState = rememberScrollState()

    // Sync scroll position when playback advances
    LaunchedEffect(playheadMs, isPlaying) {
        if (isPlaying) {
            val targetPx = (playheadMs * pxPerMs).roundToInt()
            scrollState.scrollTo(targetPx.coerceIn(0, scrollState.maxValue))
        }
    }

    // Update playhead when user manually scrolls timeline
    LaunchedEffect(scrollState, isPlaying, totalMs) {
        snapshotFlow { scrollState.value to scrollState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { (px, scrolling) ->
                if (!isPlaying && scrolling) {
                    val ms = (px / pxPerMs).toLong().coerceIn(0L, totalMs)
                    onSeek(ms)
                }
            }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(ObsidianBg)
    ) {
        val halfViewport = maxWidth / 2
        val totalTimelineWidth: Dp = ((totalMs / 1000f) * DP_PER_SECOND).dp.coerceAtLeast(120.dp)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
                .padding(horizontal = halfViewport)
        ) {
            Column(
                modifier = Modifier.width(totalTimelineWidth + 68.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Time Ruler
                TimeRulerRow(
                    totalMs = totalMs,
                    width = totalTimelineWidth,
                )

                // Video Clips Track
                Row(
                    modifier = Modifier.height(58.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    project.clips.forEach { clip ->
                        val isSelected = clip.id == selectedClipId
                        val clipWidthDp = ((clip.effectiveDurationMs / 1000f) * DP_PER_SECOND).dp.coerceAtLeast(52.dp)
                        TimelineVideoClipItem(
                            clip = clip,
                            width = clipWidthDp,
                            isSelected = isSelected,
                            onClick = { onSelectClip(clip.id) },
                            onTrimDragStart = onTrimClipStart,
                            onTrimStartDeltaPx = { deltaPx ->
                                val deltaSourceMs = ((deltaPx / pxPerMs) * clip.speed).toLong()
                                onTrimClip(clip.id, clip.trimStartMs + deltaSourceMs, clip.trimEndMs)
                            },
                            onTrimEndDeltaPx = { deltaPx ->
                                val deltaSourceMs = ((deltaPx / pxPerMs) * clip.speed).toLong()
                                onTrimClip(clip.id, clip.trimStartMs, clip.trimEndMs + deltaSourceMs)
                            },
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                    }

                    // Inline add clip button at end of track
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianSurfaceHigh,
                        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .size(width = 48.dp, height = 48.dp)
                            .clickable(onClick = onAddClipClick)
                            .testTag("timeline_add_clip_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "إضافة مقطع",
                                tint = CyanAccent,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }

                // Text Overlay Track
                if (project.textOverlays.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .width(totalTimelineWidth)
                            .height(26.dp),
                    ) {
                        project.textOverlays.forEach { overlay ->
                            val offsetDp = ((overlay.startMs / 1000f) * DP_PER_SECOND).dp
                            val durMs = (overlay.endMs - overlay.startMs).coerceAtLeast(500L)
                            val widthDp = ((durMs / 1000f) * DP_PER_SECOND).dp.coerceAtLeast(48.dp)
                            val selected = overlay.id == selectedTextId
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (selected) CyanContainer else ObsidianSurfaceHigh,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) CyanAccent else CyanAccent.copy(alpha = 0.4f),
                                ),
                                modifier = Modifier
                                    .padding(start = offsetDp)
                                    .width(widthDp)
                                    .fillMaxHeight()
                                    .clickable { onSelectText(overlay.id) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.TextFields,
                                        contentDescription = null,
                                        tint = CyanAccent,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = overlay.text,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                // Audio Track Bar
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (project.audioTrackUri != null) AmberContainer else ObsidianSurface,
                    border = BorderStroke(
                        1.dp,
                        if (project.audioTrackUri != null) AmberAccent.copy(alpha = 0.6f) else ObsidianOutline,
                    ),
                    modifier = Modifier
                        .width(totalTimelineWidth)
                        .height(30.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (project.audioTrackUri != null) {
                            WaveformBarCanvas(
                                color = AmberAccent.copy(alpha = if (project.isAudioMuted) 0.25f else 0.72f),
                                modifier = Modifier.fillMaxSize(),
                            )
                            Row(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MusicNote,
                                    contentDescription = null,
                                    tint = AmberAccent,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = project.audioTrackTitle ?: "مسار صوتي",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MusicNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "مسار الصوت (يمكنك إضافة موسيقى من أداة الصوت)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Fixed Center Playhead Line
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxHeight()
                .width(16.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(CyanAccent)
            )
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .width(2.5.dp)
                    .fillMaxHeight()
                    .background(CyanAccent)
            )
        }
    }
}

@Composable
private fun TimeRulerRow(totalMs: Long, width: Dp) {
    val totalSeconds = (totalMs / 1000f).roundToInt().coerceAtLeast(1)
    Box(
        modifier = Modifier
            .width(width)
            .height(22.dp),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stepPx = size.width / totalSeconds.toFloat()
            for (s in 0..totalSeconds) {
                val x = s * stepPx
                val isMajor = s % 2 == 0
                drawLine(
                    color = if (isMajor) Color(0xFF6B7894) else Color(0xFF2A3650),
                    start = Offset(x, if (isMajor) 10f else 14f),
                    end = Offset(x, size.height),
                    strokeWidth = if (isMajor) 2f else 1f,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val stepSec = when {
                totalSeconds <= 10 -> 2
                totalSeconds <= 30 -> 5
                else -> 10
            }
            val ticks = remember(totalSeconds, stepSec) {
                (0..totalSeconds step stepSec).toList()
            }
            ticks.forEach { sec ->
                Text(
                    text = TimeFormatter.formatCompact(sec * 1000L),
                    fontFamily = TimecodeFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun TimelineVideoClipItem(
    clip: VideoClip,
    width: Dp,
    isSelected: Boolean,
    onClick: () -> Unit,
    onTrimDragStart: () -> Unit,
    onTrimStartDeltaPx: (Float) -> Unit,
    onTrimEndDeltaPx: (Float) -> Unit,
) {
    Box(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .clip(RoundedCornerShape(10.dp))
            .background(ObsidianSurfaceHigh)
            .border(
                width = if (isSelected) 2.5.dp else 1.dp,
                color = if (isSelected) CyanAccent else ObsidianOutline,
                shape = RoundedCornerShape(10.dp),
            )
            .clickable(onClick = onClick)
            .testTag("timeline_clip_${clip.id}"),
    ) {
        // Filmstrip thumbnails
        val thumbs = clip.thumbnailPaths.filter { File(it).exists() }
        if (thumbs.isNotEmpty()) {
            Row(modifier = Modifier.fillMaxSize()) {
                thumbs.forEach { path ->
                    AsyncImage(
                        model = File(path),
                        contentDescription = clip.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CyanContainer.copy(alpha = 0.35f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Videocam,
                    contentDescription = null,
                    tint = CyanAccent.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        // Clip duration & speed badge
        Surface(
            shape = RoundedCornerShape(5.dp),
            color = ObsidianBg.copy(alpha = 0.78f),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 12.dp, bottom = 4.dp),
        ) {
            Text(
                text = buildString {
                    append(TimeFormatter.formatMs(clip.effectiveDurationMs))
                    if (clip.speed != 1.0f) append(" • ${clip.speed}x")
                },
                fontFamily = TimecodeFontFamily,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
            )
        }

        // Interactive Trim Handles when selected
        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(12.dp)
                    .fillMaxHeight()
                    .background(CyanAccent)
                    .pointerInput(clip.id) {
                        detectHorizontalDragGestures(
                            onDragStart = { onTrimDragStart() },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                onTrimStartDeltaPx(dragAmount)
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(ObsidianBg)
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(12.dp)
                    .fillMaxHeight()
                    .background(CyanAccent)
                    .pointerInput(clip.id) {
                        detectHorizontalDragGestures(
                            onDragStart = { onTrimDragStart() },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                onTrimEndDeltaPx(dragAmount)
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(ObsidianBg)
                )
            }
        }
    }
}

@Composable
private fun WaveformBarCanvas(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val barWidth = 4f
        val gap = 5f
        val count = (size.width / (barWidth + gap)).toInt()
        val midY = size.height / 2f
        for (i in 0 until count) {
            val wave = abs(sin(i * 0.42f) * 0.65f + sin(i * 0.13f) * 0.35f)
            val h = (wave * size.height * 0.72f).coerceAtLeast(4f)
            val x = i * (barWidth + gap)
            drawLine(
                color = color,
                start = Offset(x, midY - h / 2f),
                end = Offset(x, midY + h / 2f),
                strokeWidth = barWidth,
            )
        }
    }
}

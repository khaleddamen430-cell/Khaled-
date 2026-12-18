package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.AspectRatioPreset
import com.example.model.ColorGrade
import com.example.model.FilterPreset
import com.example.model.VideoProject

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val aspectRatioId: String,
    val clipsJson: String,
    val textOverlaysJson: String,
    val audioTrackUri: String?,
    val audioTrackTitle: String?,
    val audioVolume: Float,
    val isAudioMuted: Boolean,
    val filterPresetId: String,
    val brightness: Float,
    val contrast: Float,
    val saturation: Float,
    val createdAt: Long,
    val updatedAt: Long,
    val coverThumbnailPath: String?,
) {
    fun toDomain(): VideoProject = VideoProject(
        id = id,
        title = title,
        aspectRatio = AspectRatioPreset.fromId(aspectRatioId),
        clips = VideoProject.parseClips(clipsJson),
        textOverlays = VideoProject.parseTextOverlays(textOverlaysJson),
        audioTrackUri = audioTrackUri,
        audioTrackTitle = audioTrackTitle,
        audioVolume = audioVolume,
        isAudioMuted = isAudioMuted,
        colorGrade = ColorGrade(
            preset = FilterPreset.fromId(filterPresetId),
            brightness = brightness,
            contrast = contrast,
            saturation = saturation,
        ),
        createdAt = createdAt,
        updatedAt = updatedAt,
        coverThumbnailPath = coverThumbnailPath,
    )

    companion object {
        fun fromDomain(project: VideoProject): ProjectEntity = ProjectEntity(
            id = project.id,
            title = project.title,
            aspectRatioId = project.aspectRatio.id,
            clipsJson = project.clipsJson(),
            textOverlaysJson = project.textOverlaysJson(),
            audioTrackUri = project.audioTrackUri,
            audioTrackTitle = project.audioTrackTitle,
            audioVolume = project.audioVolume,
            isAudioMuted = project.isAudioMuted,
            filterPresetId = project.colorGrade.preset.id,
            brightness = project.colorGrade.brightness,
            contrast = project.colorGrade.contrast,
            saturation = project.colorGrade.saturation,
            createdAt = project.createdAt,
            updatedAt = project.updatedAt,
            coverThumbnailPath = project.coverThumbnailPath ?: project.clips.firstOrNull()?.thumbnailPaths?.firstOrNull(),
        )
    }
}

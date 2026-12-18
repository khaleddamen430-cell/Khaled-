package com.example.model

import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

enum class AspectRatioPreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val widthRatio: Float,
    val heightRatio: Float,
) {
    PORTRAIT_9_16("9:16", "9:16", "ريلز / تيك توك", 9f, 16f),
    LANDSCAPE_16_9("16:9", "16:9", "يوتيوب / سينما", 16f, 9f),
    SQUARE_1_1("1:1", "1:1", "إنستغرام", 1f, 1f),
    FEED_4_5("4:5", "4:5", "منشور", 4f, 5f);

    companion object {
        fun fromId(id: String): AspectRatioPreset = entries.firstOrNull { it.id == id } ?: PORTRAIT_9_16
    }
}

enum class FilterPreset(
    val id: String,
    val labelAr: String,
    val redGain: Float = 1f,
    val greenGain: Float = 1f,
    val blueGain: Float = 1f,
    val brightnessOffset: Float = 0f,
    val contrastDelta: Float = 0f,
    val saturationDelta: Float = 0f,
    val isGrayscale: Boolean = false,
) {
    ORIGINAL("original", "أصلي"),
    CINEMA("cinema", "سينمائي", redGain = 1.06f, greenGain = 1.0f, blueGain = 0.90f, contrastDelta = 0.14f, saturationDelta = -0.10f),
    TEAL_AMBER("teal_amber", "كهرماني", redGain = 1.12f, greenGain = 1.02f, blueGain = 0.85f, contrastDelta = 0.12f, saturationDelta = 0.15f),
    COOL("cool", "بارد", redGain = 0.88f, greenGain = 1.0f, blueGain = 1.14f, contrastDelta = 0.08f, saturationDelta = 0.05f),
    WARM("warm", "دافئ", redGain = 1.14f, greenGain = 1.04f, blueGain = 0.86f, brightnessOffset = 0.03f, saturationDelta = 0.12f),
    MONO("mono", "أبيض وأسود", contrastDelta = 0.18f, saturationDelta = -1f, isGrayscale = true),
    VINTAGE("vintage", "عتيق", redGain = 1.08f, greenGain = 0.98f, blueGain = 0.82f, brightnessOffset = 0.04f, contrastDelta = -0.08f, saturationDelta = -0.22f),
    VIVID("vivid", "حيوي", redGain = 1.04f, greenGain = 1.04f, blueGain = 1.04f, contrastDelta = 0.16f, saturationDelta = 0.35f);

    companion object {
        fun fromId(id: String): FilterPreset = entries.firstOrNull { it.id == id } ?: ORIGINAL
    }
}

enum class TextPositionPreset(val id: String, val labelAr: String, val verticalBias: Float) {
    TOP("top", "أعلى", -0.68f),
    CENTER("center", "وسط", 0f),
    BOTTOM("bottom", "أسفل", 0.65f);

    companion object {
        fun fromId(id: String): TextPositionPreset = entries.firstOrNull { it.id == id } ?: BOTTOM
    }
}

enum class TextFontStyle(val id: String, val labelAr: String) {
    BOLD("bold", "عريض"),
    CLEAN("clean", "ناعم"),
    MONO("mono", "رقمي");

    companion object {
        fun fromId(id: String): TextFontStyle = entries.firstOrNull { it.id == id } ?: BOLD
    }
}

enum class ExportResolution(val id: String, val label: String, val shortEdge: Int, val bitrateBps: Int) {
    HD_720("720p", "720p HD", 720, 6_000_000),
    FHD_1080("1080p", "1080p Full HD", 1080, 12_000_000),
    UHD_4K("4k", "4K UHD", 2160, 28_000_000),
}

enum class ExportFrameRate(val fps: Int, val label: String) {
    FPS_24(24, "24 fps"),
    FPS_30(30, "30 fps"),
    FPS_60(60, "60 fps"),
}

enum class EditorTool(val labelAr: String) {
    CLIPS("المقاطع"),
    SPEED("السرعة"),
    FILTER("الألوان"),
    TEXT("النص"),
    AUDIO("الصوت"),
    CANVAS("الأبعاد"),
}

enum class HomeTab(val labelAr: String) {
    PROJECTS("مشاريعي"),
    TEMPLATES("القوالب"),
    ABOUT("حول"),
}

data class VideoClip(
    val id: String = UUID.randomUUID().toString(),
    val uriString: String,
    val displayName: String,
    val sourceDurationMs: Long,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = sourceDurationMs,
    val speed: Float = 1.0f,
    val volume: Float = 1.0f,
    val isMuted: Boolean = false,
    val rotationDegrees: Int = 0,
    val isFlippedH: Boolean = false,
    val width: Int = 1080,
    val height: Int = 1920,
    val thumbnailPaths: List<String> = emptyList(),
) {
    val trimmedSourceDurationMs: Long
        get() = (trimEndMs - trimStartMs).coerceAtLeast(300L)

    val effectiveDurationMs: Long
        get() = (trimmedSourceDurationMs / speed.coerceIn(0.25f, 4f)).toLong().coerceAtLeast(250L)

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("uriString", uriString)
        put("displayName", displayName)
        put("sourceDurationMs", sourceDurationMs)
        put("trimStartMs", trimStartMs)
        put("trimEndMs", trimEndMs)
        put("speed", speed.toDouble())
        put("volume", volume.toDouble())
        put("isMuted", isMuted)
        put("rotationDegrees", rotationDegrees)
        put("isFlippedH", isFlippedH)
        put("width", width)
        put("height", height)
        put("thumbnailPaths", JSONArray(thumbnailPaths))
    }

    companion object {
        fun fromJson(obj: JSONObject): VideoClip {
            val thumbs = mutableListOf<String>()
            val thumbArr = obj.optJSONArray("thumbnailPaths")
            if (thumbArr != null) {
                for (i in 0 until thumbArr.length()) {
                    thumbs.add(thumbArr.optString(i))
                }
            }
            val srcDur = obj.optLong("sourceDurationMs", 5000L).coerceAtLeast(300L)
            return VideoClip(
                id = obj.optString("id", UUID.randomUUID().toString()),
                uriString = obj.optString("uriString"),
                displayName = obj.optString("displayName", "مقطع"),
                sourceDurationMs = srcDur,
                trimStartMs = obj.optLong("trimStartMs", 0L).coerceIn(0L, srcDur - 200L),
                trimEndMs = obj.optLong("trimEndMs", srcDur).coerceIn(200L, srcDur),
                speed = obj.optDouble("speed", 1.0).toFloat().coerceIn(0.25f, 4f),
                volume = obj.optDouble("volume", 1.0).toFloat().coerceIn(0f, 2f),
                isMuted = obj.optBoolean("isMuted", false),
                rotationDegrees = obj.optInt("rotationDegrees", 0),
                isFlippedH = obj.optBoolean("isFlippedH", false),
                width = obj.optInt("width", 1080),
                height = obj.optInt("height", 1920),
                thumbnailPaths = thumbs,
            )
        }
    }
}

data class TextOverlay(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val startMs: Long = 0L,
    val endMs: Long = 4000L,
    val colorArgb: Long = 0xFFFFFFFFL,
    val hasBackgroundPill: Boolean = true,
    val fontSizeSp: Float = 24f,
    val fontStyle: TextFontStyle = TextFontStyle.BOLD,
    val position: TextPositionPreset = TextPositionPreset.BOTTOM,
    val normalizedOffsetX: Float = 0f,
    val normalizedOffsetY: Float = 0f,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("text", text)
        put("startMs", startMs)
        put("endMs", endMs)
        put("colorArgb", colorArgb)
        put("hasBackgroundPill", hasBackgroundPill)
        put("fontSizeSp", fontSizeSp.toDouble())
        put("fontStyle", fontStyle.id)
        put("position", position.id)
        put("normalizedOffsetX", normalizedOffsetX.toDouble())
        put("normalizedOffsetY", normalizedOffsetY.toDouble())
    }

    companion object {
        fun fromJson(obj: JSONObject): TextOverlay = TextOverlay(
            id = obj.optString("id", UUID.randomUUID().toString()),
            text = obj.optString("text", "عنوان جديد"),
            startMs = obj.optLong("startMs", 0L).coerceAtLeast(0L),
            endMs = obj.optLong("endMs", 4000L).coerceAtLeast(500L),
            colorArgb = obj.optLong("colorArgb", 0xFFFFFFFFL),
            hasBackgroundPill = obj.optBoolean("hasBackgroundPill", true),
            fontSizeSp = obj.optDouble("fontSizeSp", 24.0).toFloat().coerceIn(14f, 48f),
            fontStyle = TextFontStyle.fromId(obj.optString("fontStyle", "bold")),
            position = TextPositionPreset.fromId(obj.optString("position", "bottom")),
            normalizedOffsetX = obj.optDouble("normalizedOffsetX", 0.0).toFloat(),
            normalizedOffsetY = obj.optDouble("normalizedOffsetY", 0.0).toFloat(),
        )
    }
}

data class ColorGrade(
    val preset: FilterPreset = FilterPreset.ORIGINAL,
    val brightness: Float = 0f, // -0.5 to 0.5
    val contrast: Float = 0f,   // -0.5 to 0.5
    val saturation: Float = 0f, // -1.0 to 1.0
) {
    val effectiveBrightness: Float
        get() = (preset.brightnessOffset + brightness).coerceIn(-0.8f, 0.8f)

    val effectiveContrast: Float
        get() = (preset.contrastDelta + contrast).coerceIn(-0.6f, 0.8f)

    val effectiveSaturation: Float
        get() = if (preset.isGrayscale) 0f else (1f + preset.saturationDelta + saturation).coerceIn(0f, 2f)

    val isNeutral: Boolean
        get() = preset == FilterPreset.ORIGINAL && brightness == 0f && contrast == 0f && saturation == 0f
}

data class VideoProject(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "مشروع بدون عنوان",
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.PORTRAIT_9_16,
    val clips: List<VideoClip> = emptyList(),
    val textOverlays: List<TextOverlay> = emptyList(),
    val audioTrackUri: String? = null,
    val audioTrackTitle: String? = null,
    val audioVolume: Float = 0.7f,
    val isAudioMuted: Boolean = false,
    val colorGrade: ColorGrade = ColorGrade(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val coverThumbnailPath: String? = null,
) {
    val totalDurationMs: Long
        get() = clips.sumOf { it.effectiveDurationMs }

    fun clipsJson(): String = JSONArray().apply {
        clips.forEach { put(it.toJson()) }
    }.toString()

    fun textOverlaysJson(): String = JSONArray().apply {
        textOverlays.forEach { put(it.toJson()) }
    }.toString()

    companion object {
        fun parseClips(json: String): List<VideoClip> = runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { i -> VideoClip.fromJson(arr.getJSONObject(i)) }
        }.getOrDefault(emptyList())

        fun parseTextOverlays(json: String): List<TextOverlay> = runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { i -> TextOverlay.fromJson(arr.getJSONObject(i)) }
        }.getOrDefault(emptyList())
    }
}

data class StudioTemplate(
    val id: String,
    val titleAr: String,
    val subtitleAr: String,
    val aspectRatio: AspectRatioPreset,
    val filterPreset: FilterPreset,
    val speed: Float,
    val sampleText: String,
    val textColorArgb: Long,
    val previewDrawableRes: Int,
    val tagAr: String,
)

data class ExportConfig(
    val resolution: ExportResolution = ExportResolution.FHD_1080,
    val frameRate: ExportFrameRate = ExportFrameRate.FPS_30,
)

sealed interface ExportState {
    data object Idle : ExportState
    data class Running(val progressPercent: Int, val stageLabel: String) : ExportState
    data class Completed(
        val filePath: String,
        val galleryUriString: String?,
        val fileSizeBytes: Long,
        val durationMs: Long,
        val resolutionLabel: String,
    ) : ExportState
    data class Failed(val messageAr: String) : ExportState
}

val TextColorPalette = listOf(
    Color(0xFFFFFFFF),
    Color(0xFF00E5FF),
    Color(0xFFFFB300),
    Color(0xFFFF4D6D),
    Color(0xFF00E676),
    Color(0xFFFFEA00),
    Color(0xFF111723),
)

val SpeedPresets = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.5f, 2.0f, 3.0f, 4.0f)

object TimeFormatter {
    fun formatMs(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val totalSeconds = safe / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        val tenths = (safe % 1000L) / 100L
        return String.format(Locale.US, "%02d:%02d.%d", minutes, seconds, tenths)
    }

    fun formatCompact(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val totalSeconds = safe / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 MB"
        val mb = bytes / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f MB", mb)
    }
}

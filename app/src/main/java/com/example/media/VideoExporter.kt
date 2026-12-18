package com.example.media

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.annotation.OptIn
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.Brightness
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbMatrix
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.effect.TextureOverlay
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.example.R
import com.example.model.AspectRatioPreset
import com.example.model.ExportConfig
import com.example.model.ExportState
import com.example.model.TextFontStyle
import com.example.model.TextOverlay
import com.example.model.VideoProject
import java.io.File
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(UnstableApi::class)
class VideoExporter(private val context: Context) {

    private var activeTransformer: Transformer? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var progressRunnable: Runnable? = null

    fun startExport(
        project: VideoProject,
        config: ExportConfig,
        onStateChanged: (ExportState) -> Unit,
    ) {
        cancel()
        if (project.clips.isEmpty()) {
            onStateChanged(ExportState.Failed("أضف مقطع فيديو واحداً على الأقل قبل التصدير."))
            return
        }

        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outputFile = File(exportsDir, "Kader_${stamp}.mp4")

        val (targetWidth, targetHeight) = resolveOutputDimensions(project.aspectRatio, config.resolution.shortEdge)
        val totalDurationMs = project.totalDurationMs

        val editedItems = project.clips.map { clip ->
            val clipping = MediaItem.ClippingConfiguration.Builder()
                .setStartPositionMs(clip.trimStartMs.coerceAtLeast(0L))
                .setEndPositionMs(clip.trimEndMs.coerceAtLeast(clip.trimStartMs + 250L))
                .build()

            val mediaItem = MediaItem.Builder()
                .setUri(Uri.parse(clip.uriString))
                .setClippingConfiguration(clipping)
                .build()

            val videoEffects = mutableListOf<Effect>()

            // Aspect ratio & resolution scaling (100% free, no watermark)
            videoEffects.add(
                Presentation.createForWidthAndHeight(
                    targetWidth,
                    targetHeight,
                    Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP,
                )
            )

            // Rotation & Horizontal Flip
            if (clip.rotationDegrees != 0 || clip.isFlippedH) {
                videoEffects.add(
                    ScaleAndRotateTransformation.Builder()
                        .setRotationDegrees((-clip.rotationDegrees).toFloat())
                        .setScale(if (clip.isFlippedH) -1f else 1f, 1f)
                        .build()
                )
            }

            // Color grading & filter matrix
            if (!project.colorGrade.isNeutral) {
                val matrix4x4 = ColorMatrixHelper.toGlMatrix4x4(project.colorGrade)
                videoEffects.add(RgbMatrix { _, _ -> matrix4x4 })
                if (project.colorGrade.effectiveBrightness != 0f) {
                    videoEffects.add(Brightness(project.colorGrade.effectiveBrightness.coerceIn(-0.8f, 0.8f)))
                }
            }

            // Arabic RTL Text Overlays rendered as crisp BitmapOverlays
            if (project.textOverlays.isNotEmpty()) {
                val overlays = project.textOverlays.mapNotNull { overlay ->
                    createTextBitmapOverlay(overlay, targetWidth, targetHeight)
                }
                if (overlays.isNotEmpty()) {
                    videoEffects.add(OverlayEffect(overlays))
                }
            }

            val audioProcessors = mutableListOf<androidx.media3.common.audio.AudioProcessor>()
            val speedEffects = if (clip.speed != 1.0f) {
                val targetSpeed = clip.speed.coerceIn(0.25f, 4.0f)
                val speedProvider = object : androidx.media3.common.audio.SpeedProvider {
                    override fun getSpeed(timeUs: Long): Float = targetSpeed
                    override fun getNextSpeedChangeTimeUs(timeUs: Long): Long = androidx.media3.common.C.TIME_UNSET
                }
                Effects.createExperimentalSpeedChangingEffect(speedProvider)
            } else null

            val finalAudio = if (speedEffects != null) audioProcessors + speedEffects.first else audioProcessors
            val finalVideo = if (speedEffects != null) videoEffects + speedEffects.second else videoEffects

            EditedMediaItem.Builder(mediaItem)
                .setRemoveAudio(clip.isMuted || clip.volume <= 0.01f)
                .setEffects(Effects(finalAudio, finalVideo))
                .build()
        }

        val videoSequence = EditedMediaItemSequence.Builder(editedItems).build()
        val composition = Composition.Builder(listOf(videoSequence)).build()

        onStateChanged(ExportState.Running(progressPercent = 2, stageLabel = "جاري تجهيز المقاطع..."))

        val transformer = Transformer.Builder(context)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    stopPolling()
                    activeTransformer = null
                    val galleryUri = saveMp4ToGallery(outputFile, project.title)
                    val fileSize = outputFile.length().coerceAtLeast(exportResult.fileSizeBytes.coerceAtLeast(0L))
                    onStateChanged(
                        ExportState.Completed(
                            filePath = outputFile.absolutePath,
                            galleryUriString = galleryUri?.toString(),
                            fileSizeBytes = fileSize,
                            durationMs = if (exportResult.durationMs > 0L) exportResult.durationMs else totalDurationMs,
                            resolutionLabel = "${targetWidth}×${targetHeight} • ${config.frameRate.label}",
                        )
                    )
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException,
                ) {
                    stopPolling()
                    activeTransformer = null
                    val detail = exportException.localizedMessage ?: "خطأ في الترميز"
                    onStateChanged(
                        ExportState.Failed("تعذر التصدير بهذه الإعدادات ($detail). جرّب التصدير بدقة 720p HD.")
                    )
                }
            })
            .build()

        activeTransformer = transformer

        try {
            transformer.start(composition, outputFile.absolutePath)
            startPolling(transformer, onStateChanged)
        } catch (e: Exception) {
            activeTransformer = null
            onStateChanged(
                ExportState.Failed("تعذر بدء التصدير: ${e.localizedMessage ?: "تحقق من صلاحية ملف الفيديو."}")
            )
        }
    }

    private fun startPolling(
        transformer: Transformer,
        onStateChanged: (ExportState) -> Unit,
    ) {
        val progressHolder = ProgressHolder()
        val runnable = object : Runnable {
            override fun run() {
                val active = activeTransformer ?: return
                val state = active.getProgress(progressHolder)
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    val pct = progressHolder.progress.coerceIn(1, 99)
                    val stage = when {
                        pct < 35 -> "معالجة الإطارات والألوان..."
                        pct < 75 -> "دمج المقاطع والنصوص..."
                        else -> "الحفظ النهائي بدون علامة مائية..."
                    }
                    onStateChanged(ExportState.Running(pct, stage))
                }
                if (state != Transformer.PROGRESS_STATE_NOT_STARTED) {
                    mainHandler.postDelayed(this, 300L)
                }
            }
        }
        progressRunnable = runnable
        mainHandler.postDelayed(runnable, 250L)
    }

    private fun stopPolling() {
        progressRunnable?.let { mainHandler.removeCallbacks(it) }
        progressRunnable = null
    }

    fun cancel() {
        stopPolling()
        activeTransformer?.let { runCatching { it.cancel() } }
        activeTransformer = null
    }

    private fun resolveOutputDimensions(aspectRatio: AspectRatioPreset, shortEdge: Int): Pair<Int, Int> {
        val evenShort = (shortEdge / 2) * 2
        val (rawW, rawH) = when (aspectRatio) {
            AspectRatioPreset.PORTRAIT_9_16 -> evenShort to ((evenShort * 16f / 9f).toInt())
            AspectRatioPreset.LANDSCAPE_16_9 -> ((evenShort * 16f / 9f).toInt()) to evenShort
            AspectRatioPreset.SQUARE_1_1 -> evenShort to evenShort
            AspectRatioPreset.FEED_4_5 -> evenShort to ((evenShort * 5f / 4f).toInt())
        }
        return ((rawW / 2) * 2) to ((rawH / 2) * 2)
    }

    private fun createTextBitmapOverlay(
        overlay: TextOverlay,
        videoWidth: Int,
        videoHeight: Int,
    ): TextureOverlay? {
        if (overlay.text.isBlank()) return null
        val fontRes = when (overlay.fontStyle) {
            TextFontStyle.BOLD -> R.font.cairo
            TextFontStyle.CLEAN -> R.font.tajawal
            TextFontStyle.MONO -> R.font.jetbrains_mono
        }
        val typeface = ResourcesCompat.getFont(context, fontRes) ?: Typeface.DEFAULT_BOLD
        val scaleFactor = videoWidth / 390f
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = overlay.colorArgb.toInt()
            textSize = (overlay.fontSizeSp * scaleFactor).coerceIn(22f, 140f)
            this.typeface = Typeface.create(typeface, if (overlay.fontStyle == TextFontStyle.BOLD) Typeface.BOLD else Typeface.NORMAL)
        }

        val maxTextWidth = (videoWidth * 0.82f).toInt().coerceAtLeast(100)
        val layout = StaticLayout.Builder.obtain(overlay.text, 0, overlay.text.length, textPaint, maxTextWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(4f * scaleFactor, 1f)
            .setIncludePad(true)
            .build()

        var contentW = 0f
        for (i in 0 until layout.lineCount) {
            contentW = maxOf(contentW, layout.getLineWidth(i))
        }
        val padH = 22f * scaleFactor
        val padV = 12f * scaleFactor
        val bmpW = (contentW + padH * 2f).toInt().coerceIn(64, videoWidth)
        val bmpH = (layout.height + padV * 2f).toInt().coerceIn(48, videoHeight / 2)

        val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        if (overlay.hasBackgroundPill) {
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(175, 10, 14, 23)
            }
            val radius = 16f * scaleFactor
            canvas.drawRoundRect(RectF(0f, 0f, bmpW.toFloat(), bmpH.toFloat()), radius, radius, pillPaint)
        } else {
            textPaint.setShadowLayer(6f * scaleFactor, 0f, 2f * scaleFactor, Color.argb(180, 0, 0, 0))
        }

        canvas.save()
        canvas.translate((bmpW - maxTextWidth) / 2f, padV)
        layout.draw(canvas)
        canvas.restore()

        val ndcY = -(overlay.position.verticalBias + overlay.normalizedOffsetY).coerceIn(-0.85f, 0.85f)
        val ndcX = overlay.normalizedOffsetX.coerceIn(-0.8f, 0.8f)

        val settings = StaticOverlaySettings.Builder()
            .setBackgroundFrameAnchor(ndcX, ndcY)
            .build()

        return BitmapOverlay.createStaticBitmapOverlay(bitmap, settings)
    }

    private fun saveMp4ToGallery(sourceFile: File, title: String): Uri? = runCatching {
        val cleanTitle = title.replace(Regex("[\\\\/:*?\"<>|]"), "_").take(36).ifBlank { "KaderVideo" }
        val fileName = "${cleanTitle}_${System.currentTimeMillis()}.mp4"
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/Kader")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        resolver.openOutputStream(uri)?.use { out ->
            FileInputStream(sourceFile).use { input ->
                input.copyTo(out)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        uri
    }.getOrNull()

    fun shareExportedFile(filePath: String, title: String) {
        val file = File(filePath)
        if (!file.exists()) return
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, contentUri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة الفيديو").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }
}

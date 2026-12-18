package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.VideoClip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object MediaInspector {

    suspend fun inspectVideo(context: Context, uri: Uri): VideoClip = withContext(Dispatchers.IO) {
        val displayName = queryDisplayName(context, uri) ?: "مقطع فيديو"
        val retriever = MediaMetadataRetriever()
        var durationMs = 5_000L
        var width = 1080
        var height = 1920
        val thumbPaths = mutableListOf<String>()

        try {
            retriever.setDataSource(context, uri)
            durationMs = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceAtLeast(300L) ?: 5_000L

            val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 1080
            val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 1920
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            if (rotation == 90 || rotation == 270) {
                width = rawH
                height = rawW
            } else {
                width = rawW
                height = rawH
            }

            // Extract up to 6 filmstrip thumbnails cached locally in filesDir
            val cacheDir = File(context.filesDir, "thumbnails").apply { mkdirs() }
            val clipKey = UUID.randomUUID().toString().take(8)
            val count = when {
                durationMs < 2_000L -> 2
                durationMs < 6_000L -> 4
                else -> 6
            }
            for (i in 0 until count) {
                val timeUs = (durationMs * 1000L * i / count.coerceAtLeast(1)).coerceAtLeast(0L)
                val frame = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                if (frame != null) {
                    val scaled = scaleBitmapDown(frame, maxHeight = 140)
                    val outFile = File(cacheDir, "thumb_${clipKey}_$i.jpg")
                    FileOutputStream(outFile).use { fos ->
                        scaled.compress(Bitmap.CompressFormat.JPEG, 78, fos)
                    }
                    thumbPaths.add(outFile.absolutePath)
                    if (scaled !== frame) scaled.recycle()
                    frame.recycle()
                }
            }
        } catch (_: Exception) {
            // Fall back safely to defaults when metadata extraction is restricted on emulator/URI
        } finally {
            runCatching { retriever.release() }
        }

        VideoClip(
            uriString = uri.toString(),
            displayName = displayName,
            sourceDurationMs = durationMs,
            trimStartMs = 0L,
            trimEndMs = durationMs,
            width = width,
            height = height,
            thumbnailPaths = thumbPaths,
        )
    }

    suspend fun queryAudioTitle(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        queryDisplayName(context, uri) ?: "مقطع صوتي"
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else null
        }
    }.getOrNull()

    private fun scaleBitmapDown(source: Bitmap, maxHeight: Int): Bitmap {
        if (source.height <= maxHeight) return source
        val ratio = maxHeight.toFloat() / source.height.toFloat()
        val targetW = (source.width * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, maxHeight, true)
    }
}

package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Base64
import com.example.model.OrbitConstants
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import kotlin.math.max

sealed interface VideoPickResult {
    data class Ready(
        val localFileUri: String,
        val thumbData: String,
        val durationMs: Long
    ) : VideoPickResult

    data class TooLarge(
        val sizeMb: Int,
        val thumbData: String,
        val durationMs: Long
    ) : VideoPickResult

    data object Failed : VideoPickResult
}

/**
 * Copies a picked video clip into app-private local storage (up to 25 MB) and extracts
 * duration + a compact JPEG poster frame for fast inline playback in local-only mode.
 */
suspend fun processPickedVideo(
    context: Context,
    uri: Uri
): VideoPickResult = withContext(Dispatchers.IO) {
    val retriever = MediaMetadataRetriever()
    var durationMs = 0L
    var thumbData = ""
    try {
        retriever.setDataSource(context, uri)
        durationMs = retriever
            .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            ?.toLongOrNull() ?: 0L

        val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        if (frame != null) {
            thumbData = encodeThumbnail(frame)
            frame.recycle()
        }
    } catch (_: Exception) {
    } finally {
        try {
            retriever.release()
        } catch (_: Exception) {
        }
    }

    try {
        val dir = File(context.filesDir, "chatbot_videos").apply { mkdirs() }
        val targetFile = File(dir, "vid_${UUID.randomUUID()}.mp4")
        var total = 0L
        val copied = context.contentResolver.openInputStream(uri)?.use { input ->
            targetFile.outputStream().use { output ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > OrbitConstants.MAX_LOCAL_VIDEO_FILE_BYTES) {
                        return@withContext VideoPickResult.TooLarge(
                            sizeMb = ((total / (1024 * 1024)) + 1).toInt(),
                            thumbData = thumbData,
                            durationMs = durationMs
                        ).also {
                            targetFile.delete()
                        }
                    }
                    output.write(buffer, 0, read)
                }
            }
            true
        } ?: false

        if (!copied || total == 0L) {
            targetFile.delete()
            return@withContext VideoPickResult.Failed
        }

        VideoPickResult.Ready(
            localFileUri = Uri.fromFile(targetFile).toString(),
            thumbData = thumbData,
            durationMs = durationMs
        )
    } catch (_: Exception) {
        VideoPickResult.Failed
    }
}

private fun encodeThumbnail(bitmap: Bitmap, maxEdgePx: Int = 360): String {
    val scale = (maxEdgePx.toFloat() / max(bitmap.width, bitmap.height).toFloat()).coerceAtMost(1f)
    val scaled = if (scale < 1f) {
        Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true
        )
    } else {
        bitmap
    }
    var quality = 62
    var result = ""
    while (quality >= 25) {
        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        val candidate = "data:image/jpeg;base64," + Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        if (candidate.length <= OrbitConstants.MAX_VIDEO_THUMB_CHARS) {
            result = candidate
            break
        }
        quality -= 15
    }
    if (scaled !== bitmap) scaled.recycle()
    return result
}

suspend fun writeVideoDataToTempFile(context: Context, key: String, videoData: String): File? =
    withContext(Dispatchers.IO) {
        if (!videoData.startsWith("data:video")) return@withContext null
        val commaIdx = videoData.indexOf(',')
        if (commaIdx < 0 || commaIdx + 1 >= videoData.length) return@withContext null
        try {
            val safeKey = key.replace(Regex("[^a-zA-Z0-9_]"), "_").take(40)
            val file = File(context.cacheDir, "chatbot_vid_$safeKey.mp4")
            if (!file.exists()) {
                val bytes = Base64.decode(videoData.substring(commaIdx + 1), Base64.DEFAULT)
                file.writeBytes(bytes)
            }
            file
        } catch (_: Exception) {
            null
        }
    }

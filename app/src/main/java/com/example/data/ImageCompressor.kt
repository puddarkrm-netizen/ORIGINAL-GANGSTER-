package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.model.OrbitConstants
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

/**
 * Compresses a photo selected via the zero-permission Android Photo Picker into a compact
 * JPEG data URI safe for Firestore documents (strictly bounded below 240,000 chars).
 */
suspend fun compressUriToDataUri(
    context: Context,
    uri: Uri,
    maxEdgePx: Int = 600,
    initialQuality: Int = 68
): String? = withContext(Dispatchers.IO) {
    try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: return@withContext null

        val largest = max(bounds.outWidth, bounds.outHeight)
        var sampleSize = 1
        while (largest / sampleSize > maxEdgePx * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@withContext null

        val scale = (maxEdgePx.toFloat() / max(decoded.width, decoded.height).toFloat()).coerceAtMost(1f)
        val scaled = if (scale < 1f) {
            val w = (decoded.width * scale).toInt().coerceAtLeast(1)
            val h = (decoded.height * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(decoded, w, h, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        var quality = initialQuality
        var dataUri: String? = null
        while (quality >= 24) {
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            val encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            val candidate = "data:image/jpeg;base64,$encoded"
            if (candidate.length <= OrbitConstants.MAX_IMAGE_DATA_CHARS) {
                dataUri = candidate
                break
            }
            quality -= 12
        }
        scaled.recycle()
        dataUri
    } catch (_: Exception) {
        null
    }
}

/**
 * Decodes a compact `data:image/jpeg;base64,...` string into a Bitmap on demand, or returns null
 * if the string is a regular HTTPS URL (which Coil can load directly).
 */
fun decodeDataUriToBitmap(data: String): Bitmap? {
    if (!data.startsWith("data:image")) return null
    val commaIdx = data.indexOf(',')
    if (commaIdx < 0 || commaIdx + 1 >= data.length) return null
    return try {
        val bytes = Base64.decode(data.substring(commaIdx + 1), Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (_: Exception) {
        null
    }
}

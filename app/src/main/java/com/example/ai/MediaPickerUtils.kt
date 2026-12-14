package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

private const val MAX_INLINE_BYTES = 18 * 1024 * 1024
private const val MAX_IMAGE_DIM = 1280
private const val MAX_LISTING_PHOTO_DIM = 480
private const val MAX_LISTING_PHOTO_BYTES = 95 * 1024

data class LoadedDocumentBytes(
    val bytes: ByteArray,
    val mimeType: String,
    val displayName: String
)

object MediaPickerUtils {
    suspend fun loadScaledBitmap(context: Context, uri: Uri): Result<Bitmap> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: throw IllegalArgumentException("Could not open selected image.")

            val maxSide = max(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (maxSide / sampleSize > MAX_IMAGE_DIM) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: throw IllegalArgumentException("Unable to decode selected image.")

            bitmap
        }
    }

    /**
     * Scales a user-picked photo to <= 480px and compresses it to a compact JPEG Base64 data URI
     * bounded below 95 KB raw (~130 KB Base64) so multiple photos stay safely within Firestore rules.
     */
    suspend fun encodeCompressedPhotoDataUri(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: throw IllegalArgumentException("Could not open selected photo.")

            val maxSide = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            var sampleSize = 1
            while (maxSide / sampleSize > MAX_LISTING_PHOTO_DIM * 2) {
                sampleSize *= 2
            }

            val decoded = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, BitmapFactory.Options().apply { inSampleSize = sampleSize })
            } ?: throw IllegalArgumentException("Unable to decode selected photo.")

            val scale = MAX_LISTING_PHOTO_DIM.toFloat() / max(decoded.width, decoded.height).coerceAtLeast(1).toFloat()
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).roundToInt().coerceAtLeast(1),
                    (decoded.height * scale).roundToInt().coerceAtLeast(1),
                    true
                )
            } else {
                decoded
            }

            var quality = 78
            var jpegBytes: ByteArray
            do {
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                jpegBytes = out.toByteArray()
                quality -= 12
            } while (jpegBytes.size > MAX_LISTING_PHOTO_BYTES && quality >= 30)

            if (scaled !== decoded) {
                scaled.recycle()
            }
            decoded.recycle()

            val encoded = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
            "data:image/jpeg;base64,$encoded"
        }
    }

    /**
     * Converts stored photo reference ("data:image/...;base64,..." or URL) into a Coil-friendly model.
     */
    fun decodeDisplayModel(photoRef: String): Any {
        if (photoRef.startsWith("data:image", ignoreCase = true)) {
            val commaIdx = photoRef.indexOf(',')
            if (commaIdx != -1 && commaIdx + 1 < photoRef.length) {
                return runCatching {
                    Base64.decode(photoRef.substring(commaIdx + 1), Base64.DEFAULT)
                }.getOrDefault(photoRef)
            }
        }
        return photoRef
    }

    suspend fun loadInlineBytes(
        context: Context,
        uri: Uri,
        fallbackMimeType: String
    ): Result<LoadedDocumentBytes> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri)?.takeIf { it.isNotBlank() } ?: fallbackMimeType
            val out = ByteArrayOutputStream()
            resolver.openInputStream(uri)?.use { input ->
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    total += read
                    if (total > MAX_INLINE_BYTES) {
                        throw IllegalArgumentException("Selected file exceeds the 18 MB limit.")
                    }
                    out.write(buffer, 0, read)
                }
            } ?: throw IllegalArgumentException("Could not open selected file.")

            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "selected_file"
            LoadedDocumentBytes(
                bytes = out.toByteArray(),
                mimeType = mimeType,
                displayName = name
            )
        }
    }
}

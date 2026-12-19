package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.Base64
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

private const val MAX_INLINE_BYTES = 18 * 1024 * 1024
private const val MAX_AI_VISION_DIM = 896
private const val MAX_COVER_THUMB_DIM = 380
private const val MAX_COVER_THUMB_BYTES = 32 * 1024
private const val MAX_GALLERY_PHOTO_DIM = 720
private const val MAX_GALLERY_PHOTO_BYTES = 65 * 1024

data class LoadedDocumentBytes(
    val bytes: ByteArray,
    val mimeType: String,
    val displayName: String
)

object MediaPickerUtils {

    private fun webpFormat(): Bitmap.CompressFormat =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }

    private fun readExifRotationDegrees(context: Context, uri: Uri): Int {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                when (ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } ?: 0
        }.getOrDefault(0)
    }

    private fun rotateBitmapIfNeeded(bitmap: Bitmap, degrees: Int): Bitmap {
        if (degrees == 0) return bitmap
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated !== bitmap) {
            bitmap.recycle()
        }
        return rotated
    }

    suspend fun loadScaledBitmap(context: Context, uri: Uri): Result<Bitmap> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val rotation = readExifRotationDegrees(context, uri)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: throw IllegalArgumentException("Could not open selected image.")

            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                throw IllegalArgumentException("Selected file is not a valid image.")
            }
            val maxSide = max(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (maxSide / sampleSize > MAX_AI_VISION_DIM) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: throw IllegalArgumentException("Unable to decode selected image.")

            val oriented = rotateBitmapIfNeeded(decoded, rotation)
            val scale = MAX_AI_VISION_DIM.toFloat() / max(oriented.width, oriented.height).coerceAtLeast(1).toFloat()
            if (scale < 1f) {
                val scaled = Bitmap.createScaledBitmap(
                    oriented,
                    (oriented.width * scale).roundToInt().coerceAtLeast(1),
                    (oriented.height * scale).roundToInt().coerceAtLeast(1),
                    true
                )
                if (scaled !== oriented) oriented.recycle()
                scaled
            } else {
                oriented
            }
        }.onFailure { if (it is CancellationException) throw it }
    }

    /**
     * Scales & normalizes EXIF orientation (stripping GPS/EXIF metadata on re-encode) into a compact WebP data URI.
     * - Cover thumbnail: <= 380px, <= 32 KB raw (~43 KB Base64) for ultra-fast Discover feed reads.
     * - Gallery photo: <= 720px, <= 65 KB raw (~87 KB Base64) for crisp detail pager views.
     */
    suspend fun encodeCompressedPhotoDataUri(
        context: Context,
        uri: Uri,
        isCoverThumbnail: Boolean = false
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val maxDim = if (isCoverThumbnail) MAX_COVER_THUMB_DIM else MAX_GALLERY_PHOTO_DIM
            val maxBytes = if (isCoverThumbnail) MAX_COVER_THUMB_BYTES else MAX_GALLERY_PHOTO_BYTES

            val resolver = context.contentResolver
            val rotation = readExifRotationDegrees(context, uri)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: throw IllegalArgumentException("Could not open selected photo.")

            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                throw IllegalArgumentException("Selected file is not a valid photo.")
            }
            val maxSide = max(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (maxSide / sampleSize > maxDim * 2) {
                sampleSize *= 2
            }

            val decoded = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, BitmapFactory.Options().apply { inSampleSize = sampleSize })
            } ?: throw IllegalArgumentException("Unable to decode selected photo.")

            val oriented = rotateBitmapIfNeeded(decoded, rotation)
            try {
                encodeBitmapToWebpDataUri(oriented, maxDim = maxDim, maxBytes = maxBytes)
            } finally {
                if (!oriented.isRecycled) {
                    oriented.recycle()
                }
            }
        }.onFailure { if (it is CancellationException) throw it }
    }

    suspend fun encodeCoverThumbnailDataUri(context: Context, uri: Uri): Result<String> =
        encodeCompressedPhotoDataUri(context, uri, isCoverThumbnail = true)

    fun encodeBitmapToWebpDataUri(
        source: Bitmap,
        maxDim: Int = MAX_COVER_THUMB_DIM,
        maxBytes: Int = MAX_COVER_THUMB_BYTES
    ): String {
        val scale = maxDim.toFloat() / max(source.width, source.height).coerceAtLeast(1).toFloat()
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                source,
                (source.width * scale).roundToInt().coerceAtLeast(1),
                (source.height * scale).roundToInt().coerceAtLeast(1),
                true
            )
        } else {
            source
        }

        return try {
            var quality = 78
            var encodedBytes: ByteArray
            val format = webpFormat()
            do {
                val out = ByteArrayOutputStream()
                scaled.compress(format, quality, out)
                encodedBytes = out.toByteArray()
                quality -= 10
            } while (encodedBytes.size > maxBytes && quality >= 28)

            val encoded = Base64.encodeToString(encodedBytes, Base64.NO_WRAP)
            "data:image/webp;base64,$encoded"
        } finally {
            if (scaled !== source && !scaled.isRecycled) {
                scaled.recycle()
            }
        }
    }

    suspend fun decodeBitmapFromDataUri(photoRef: String): Bitmap? = withContext(Dispatchers.IO) {
        if (!photoRef.startsWith("data:image", ignoreCase = true)) return@withContext null
        val commaIdx = photoRef.indexOf(',')
        if (commaIdx == -1 || commaIdx + 1 >= photoRef.length) return@withContext null
        runCatching {
            val bytes = Base64.decode(photoRef.substring(commaIdx + 1), Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    /**
     * Returns the stable photo reference string directly so Coil's async Base64DataUriFetcher
     * decodes off the main thread and caches by SHA-256 digest without allocating ByteArrays on recomposition.
     */
    fun decodeDisplayModel(photoRef: String): Any = photoRef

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
        }.onFailure { if (it is CancellationException) throw it }
    }
}

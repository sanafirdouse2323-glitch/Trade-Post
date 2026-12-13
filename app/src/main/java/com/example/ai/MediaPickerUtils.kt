package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

private const val MAX_INLINE_BYTES = 18 * 1024 * 1024
private const val MAX_IMAGE_DIM = 1280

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

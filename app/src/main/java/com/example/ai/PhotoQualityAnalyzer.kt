package com.example.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.example.model.OnDevicePhotoReport
import com.example.model.PhotoQualityIssue
import com.example.model.PhotoQualitySeverity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Deterministic, on-device photo quality & duplicate detection for marketplace drafts.
 * Pure pixel-math helpers accept normalized arrays so they can be covered directly by JVM unit tests.
 */
object PhotoQualityAnalyzer {

    const val MIN_RECOMMENDED_DIM = 240
    const val BLUR_LAPLACIAN_VARIANCE_THRESHOLD = 35.0
    const val DARK_LUMA_THRESHOLD = 38.0
    const val OVEREXPOSED_LUMA_THRESHOLD = 238.0
    const val DHASH_NEAR_DUPLICATE_MAX_DISTANCE = 6

    fun computeMeanBrightness(luma: FloatArray): Double {
        if (luma.isEmpty()) return 0.0
        var sum = 0.0
        for (v in luma) {
            sum += v
        }
        return sum / luma.size.toDouble()
    }

    /**
     * Computes variance of the 3x3 discrete Laplacian across interior pixels of a grayscale buffer.
     * Lower variance indicates blurry / flat / out-of-focus photos.
     */
    fun computeLaplacianSharpness(luma: FloatArray, width: Int, height: Int): Double {
        if (width < 3 || height < 3 || luma.size < width * height) return 0.0
        var sum = 0.0
        var sumSq = 0.0
        var count = 0
        for (y in 1 until (height - 1)) {
            val rowOffset = y * width
            for (x in 1 until (width - 1)) {
                val center = luma[rowOffset + x]
                val lap = (
                    luma[rowOffset - width + x] +
                        luma[rowOffset + width + x] +
                        luma[rowOffset + x - 1] +
                        luma[rowOffset + x + 1] -
                        4f * center
                    ).toDouble()
                sum += lap
                sumSq += lap * lap
                count++
            }
        }
        if (count == 0) return 0.0
        val mean = sum / count.toDouble()
        return ((sumSq / count.toDouble()) - (mean * mean)).coerceAtLeast(0.0)
    }

    /**
     * Computes a 64-bit difference hash (dHash) from a 9x8 grayscale sample.
     */
    fun computeDHash(gray9x8: FloatArray): Long {
        if (gray9x8.size < 72) return 0L
        var hash = 0L
        var bit = 0
        for (y in 0 until 8) {
            val row = y * 9
            for (x in 0 until 8) {
                if (gray9x8[row + x] > gray9x8[row + x + 1]) {
                    hash = hash or (1L shl bit)
                }
                bit++
            }
        }
        return hash
    }

    fun hammingDistance(a: Long, b: Long): Int = java.lang.Long.bitCount(a xor b)

    fun computeSha256(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    internal fun evaluateMetricsForSlot(
        slotIndex: Int,
        width: Int,
        height: Int,
        sharpnessScore: Double,
        meanBrightness: Double,
        sha256: String,
        dHash: Long,
        seenDraftSha256s: Map<String, Int>,
        seenDraftDHashes: List<Pair<Int, Long>>,
        existingCatalogSha256s: Set<String>,
        existingCatalogDHashes: List<Long>
    ): OnDevicePhotoReport {
        val issues = mutableListOf<PhotoQualityIssue>()
        if (width > 0 && height > 0 && min(width, height) < MIN_RECOMMENDED_DIM) {
            issues += PhotoQualityIssue(
                slotIndex = slotIndex,
                code = "LOW_RESOLUTION",
                message = "Photo ${slotIndex + 1} has low resolution (${width}x$height). Retake closer in good lighting.",
                severity = PhotoQualitySeverity.WARNING
            )
        }
        if (sharpnessScore.isFinite() && sharpnessScore < BLUR_LAPLACIAN_VARIANCE_THRESHOLD) {
            issues += PhotoQualityIssue(
                slotIndex = slotIndex,
                code = "BLURRY",
                message = "Photo ${slotIndex + 1} looks blurry or soft. Hold steady or tap to focus.",
                severity = PhotoQualitySeverity.WARNING
            )
        }
        if (meanBrightness.isFinite() && meanBrightness < DARK_LUMA_THRESHOLD) {
            issues += PhotoQualityIssue(
                slotIndex = slotIndex,
                code = "LOW_LIGHT",
                message = "Photo ${slotIndex + 1} is very dark. Shoot in brighter natural light so buyers can inspect details.",
                severity = PhotoQualitySeverity.WARNING
            )
        } else if (meanBrightness.isFinite() && meanBrightness > OVEREXPOSED_LUMA_THRESHOLD) {
            issues += PhotoQualityIssue(
                slotIndex = slotIndex,
                code = "OVEREXPOSED",
                message = "Photo ${slotIndex + 1} is overexposed / washed out.",
                severity = PhotoQualitySeverity.WARNING
            )
        }

        val dupDraftSlot = seenDraftSha256s[sha256]
        if (dupDraftSlot != null) {
            issues += PhotoQualityIssue(
                slotIndex = slotIndex,
                code = "EXACT_DUPLICATE",
                message = "Photo ${slotIndex + 1} is an exact duplicate of Photo ${dupDraftSlot + 1}. Upload a different angle instead.",
                severity = PhotoQualitySeverity.CRITICAL
            )
        } else {
            val nearDupSlot = seenDraftDHashes.firstOrNull { (_, otherHash) ->
                hammingDistance(dHash, otherHash) <= DHASH_NEAR_DUPLICATE_MAX_DISTANCE
            }?.first
            if (nearDupSlot != null) {
                issues += PhotoQualityIssue(
                    slotIndex = slotIndex,
                    code = "NEAR_DUPLICATE",
                    message = "Photo ${slotIndex + 1} looks nearly identical to Photo ${nearDupSlot + 1}. Add a distinct angle or serial/detail shot.",
                    severity = PhotoQualitySeverity.WARNING
                )
            }
        }

        val matchesExisting = (sha256.isNotBlank() && sha256 in existingCatalogSha256s) ||
            existingCatalogDHashes.any { hammingDistance(dHash, it) <= DHASH_NEAR_DUPLICATE_MAX_DISTANCE }
        if (matchesExisting) {
            issues += PhotoQualityIssue(
                slotIndex = slotIndex,
                code = "EXISTING_LISTING_DUPLICATE",
                message = "Photo ${slotIndex + 1} matches a photo already used in another active listing.",
                severity = PhotoQualitySeverity.WARNING
            )
        }

        return OnDevicePhotoReport(
            slotIndex = slotIndex,
            width = width,
            height = height,
            sharpnessScore = sharpnessScore,
            meanBrightness = meanBrightness,
            sha256 = sha256,
            dHash = dHash,
            issues = issues
        )
    }

    suspend fun analyzeListingPhotos(
        photoRefs: List<String>,
        existingListingPhotoRefs: List<String> = emptyList()
    ): List<OnDevicePhotoReport> = withContext(Dispatchers.Default) {
        val existingSha = mutableSetOf<String>()
        val existingDHashes = mutableListOf<Long>()
        existingListingPhotoRefs.take(40).forEach { ref ->
            decodeRefForHashOnly(ref)?.let { (sha, dHash) ->
                if (sha.isNotBlank()) existingSha += sha
                if (dHash != 0L) existingDHashes += dHash
            }
        }

        val reports = mutableListOf<OnDevicePhotoReport>()
        val seenSha = mutableMapOf<String, Int>()
        val seenDHashes = mutableListOf<Pair<Int, Long>>()

        photoRefs.forEachIndexed { idx, ref ->
            val decoded = decodeRefWithBytes(ref)
            if (decoded == null) {
                reports += OnDevicePhotoReport(
                    slotIndex = idx,
                    width = 0,
                    height = 0,
                    sharpnessScore = 0.0,
                    meanBrightness = 0.0,
                    sha256 = "",
                    dHash = 0L,
                    issues = emptyList()
                )
                return@forEachIndexed
            }
            val (bytes, bitmap) = decoded
            try {
                val sha = computeSha256(bytes)
                val luma = extractAnalysisLuma(bitmap)
                val sharpness = computeLaplacianSharpness(luma.luma, luma.width, luma.height)
                val meanBright = computeMeanBrightness(luma.luma)
                val dHash = computeDHash(extract9x8Luma(bitmap))
                val report = evaluateMetricsForSlot(
                    slotIndex = idx,
                    width = bitmap.width,
                    height = bitmap.height,
                    sharpnessScore = sharpness,
                    meanBrightness = meanBright,
                    sha256 = sha,
                    dHash = dHash,
                    seenDraftSha256s = seenSha,
                    seenDraftDHashes = seenDHashes,
                    existingCatalogSha256s = existingSha,
                    existingCatalogDHashes = existingDHashes
                )
                reports += report
                if (sha.isNotBlank() && sha !in seenSha) {
                    seenSha[sha] = idx
                }
                seenDHashes += (idx to dHash)
            } finally {
                if (!bitmap.isRecycled) bitmap.recycle()
            }
        }
        reports
    }

    private data class LumaGrid(val width: Int, val height: Int, val luma: FloatArray)

    private fun extractAnalysisLuma(bitmap: Bitmap): LumaGrid {
        val targetMax = 160
        val scale = targetMax.toFloat() / maxOf(bitmap.width, bitmap.height).coerceAtLeast(1).toFloat()
        val sampleBmp = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).roundToInt().coerceAtLeast(8),
                (bitmap.height * scale).roundToInt().coerceAtLeast(8),
                true
            )
        } else {
            bitmap
        }
        return try {
            val w = sampleBmp.width
            val h = sampleBmp.height
            val pixels = IntArray(w * h)
            sampleBmp.getPixels(pixels, 0, w, 0, 0, w, h)
            val luma = FloatArray(w * h) { i ->
                val c = pixels[i]
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF
                0.299f * r + 0.587f * g + 0.114f * b
            }
            LumaGrid(w, h, luma)
        } finally {
            if (sampleBmp !== bitmap && !sampleBmp.isRecycled) {
                sampleBmp.recycle()
            }
        }
    }

    private fun extract9x8Luma(bitmap: Bitmap): FloatArray {
        val scaled = Bitmap.createScaledBitmap(bitmap, 9, 8, true)
        return try {
            val pixels = IntArray(72)
            scaled.getPixels(pixels, 0, 9, 0, 0, 9, 8)
            FloatArray(72) { i ->
                val c = pixels[i]
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF
                0.299f * r + 0.587f * g + 0.114f * b
            }
        } finally {
            if (scaled !== bitmap && !scaled.isRecycled) {
                scaled.recycle()
            }
        }
    }

    private fun decodeRefForHashOnly(ref: String): Pair<String, Long>? {
        val decoded = decodeRefWithBytes(ref) ?: return null
        val (bytes, bmp) = decoded
        return try {
            computeSha256(bytes) to computeDHash(extract9x8Luma(bmp))
        } finally {
            if (!bmp.isRecycled) bmp.recycle()
        }
    }

    private const val MAX_ANALYSIS_DATA_URI_CHARS = 6 * 1024 * 1024
    private const val MAX_ANALYSIS_DECODE_DIM = 512

    private fun decodeRefWithBytes(ref: String): Pair<ByteArray, Bitmap>? {
        if (!ref.startsWith("data:image", ignoreCase = true)) return null
        if (ref.length > MAX_ANALYSIS_DATA_URI_CHARS) return null
        val commaIdx = ref.indexOf(',')
        if (commaIdx == -1 || commaIdx + 1 >= ref.length) return null
        return runCatching {
            val bytes = Base64.decode(ref.substring(commaIdx + 1), Base64.DEFAULT)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sampleSize = 1
            val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
            while (maxSide / sampleSize > MAX_ANALYSIS_DECODE_DIM * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return null
            bytes to bmp
        }.getOrNull()
    }
}

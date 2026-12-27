package com.example.ai

import android.content.ComponentCallbacks2
import android.content.Context
import android.util.Base64
import coil.Coil
import coil.ImageLoader
import coil.decode.DataSource
import coil.decode.ImageSource
import coil.disk.DiskCache
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.fetch.SourceResult
import coil.key.Keyer
import coil.memory.MemoryCache
import coil.request.Options
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.Buffer
import java.io.File
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Configures a singleton Coil ImageLoader that decodes Base64 data URIs (`data:image/...;base64,...`)
 * asynchronously off the main thread and caches them stably by content digest.
 */
object TradePostImageLoader {
    private val initialized = AtomicBoolean(false)

    fun ensureInitialized(context: Context) {
        if (!initialized.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        val loader = ImageLoader.Builder(appContext)
            .components {
                add(Base64DataUriKeyer())
                add(Base64DataUriFetcher.Factory())
            }
            .memoryCache {
                MemoryCache.Builder(appContext)
                    .maxSizePercent(0.18)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(appContext.cacheDir.resolve("coil_media_cache"))
                    .maxSizeBytes(24L * 1024L * 1024L)
                    .build()
            }
            .crossfade(120)
            .build()
        Coil.setImageLoader(loader)
    }

    /** Releases Coil in-memory bitmaps under OS memory pressure without evicting disk cache. */
    fun trimMemory(context: Context, level: Int) {
        if (!initialized.get()) return
        val appContext = context.applicationContext
        val memoryCache = runCatching { Coil.imageLoader(appContext).memoryCache }.getOrNull() ?: return
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> memoryCache.clear()
            level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> memoryCache.trimMemory(level)
        }
    }

    private const val DISK_CACHE_DIR_NAME = "coil_media_cache"

    suspend fun estimateCacheSizeBytes(context: Context): Long = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val diskBytes = directorySizeBytes(File(appContext.cacheDir, DISK_CACHE_DIR_NAME))
        val memoryBytes = runCatching { Coil.imageLoader(appContext).memoryCache?.size?.toLong() ?: 0L }
            .getOrDefault(0L)
        diskBytes + memoryBytes
    }

    @OptIn(coil.annotation.ExperimentalCoilApi::class)
    suspend fun clearCaches(context: Context): Long = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val before = estimateCacheSizeBytes(appContext)
        runCatching {
            val loader = Coil.imageLoader(appContext)
            loader.memoryCache?.clear()
            loader.diskCache?.clear()
        }
        runCatching {
            val dir = File(appContext.cacheDir, DISK_CACHE_DIR_NAME)
            if (dir.exists()) {
                dir.listFiles()?.forEach { child ->
                    runCatching { child.deleteRecursively() }
                }
            }
        }
        val after = directorySizeBytes(File(appContext.cacheDir, DISK_CACHE_DIR_NAME))
        (before - after).coerceAtLeast(0L)
    }

    fun formatByteSize(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe < 1024L -> "$safe B"
            safe < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", safe / 1024.0)
            else -> String.format(Locale.US, "%.2f MB", safe / (1024.0 * 1024.0))
        }
    }

    private fun directorySizeBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        var total = 0L
        dir.walkTopDown().forEach { file ->
            if (file.isFile) {
                total += runCatching { file.length() }.getOrDefault(0L)
            }
        }
        return total
    }
}

private class Base64DataUriKeyer : Keyer<String> {
    override fun key(data: String, options: Options): String? {
        if (!data.startsWith("data:image", ignoreCase = true)) return null
        // O(1) zero-allocation 64-bit FNV-1a fingerprint sampled across head, middle, and tail
        // so Coil never allocates megabytes or runs SHA-256 on the main thread during scroll.
        val len = data.length
        var hash = -0x340d631b7bdddcdbL
        val prime = 0x100000001b3L
        val headEnd = minOf(len, 64)
        for (i in 0 until headEnd) {
            hash = (hash xor data[i].code.toLong()) * prime
        }
        val stride = maxOf(1, len / 64)
        var i = headEnd
        while (i < len) {
            hash = (hash xor data[i].code.toLong()) * prime
            i += stride
        }
        val tailStart = maxOf(0, len - 32)
        for (j in tailStart until len) {
            hash = (hash xor data[j].code.toLong()) * prime
        }
        return "duri_${len}_${java.lang.Long.toUnsignedString(hash, 16)}"
    }
}

private class Base64DataUriFetcher(
    private val dataUri: String,
    private val options: Options
) : Fetcher {

    override suspend fun fetch(): FetchResult {
        require(dataUri.length <= MAX_DATA_URI_CHARS) {
            "Image data URI exceeds maximum supported size"
        }
        val headerEnd = dataUri.indexOf(',')
        require(headerEnd != -1 && headerEnd + 1 < dataUri.length) {
            "Malformed image data URI"
        }
        val header = dataUri.substring(5, headerEnd) // after "data:"
        val mimeType = header.substringBefore(';').lowercase(Locale.US).ifBlank { "image/webp" }
        require(mimeType.startsWith("image/") && mimeType != "image/svg+xml") {
            "Unsupported inline image MIME type: $mimeType"
        }
        val encoded = dataUri.substring(headerEnd + 1)
        val decodedBytes = Base64.decode(encoded, Base64.DEFAULT)

        val buffer = Buffer().write(decodedBytes)
        return SourceResult(
            source = ImageSource(buffer, options.context),
            mimeType = mimeType,
            dataSource = DataSource.MEMORY
        )
    }

    private companion object {
        const val MAX_DATA_URI_CHARS = 6 * 1024 * 1024
    }

    class Factory : Fetcher.Factory<String> {
        override fun create(
            data: String,
            options: Options,
            imageLoader: ImageLoader
        ): Fetcher? {
            return if (data.startsWith("data:image", ignoreCase = true)) {
                Base64DataUriFetcher(data, options)
            } else {
                null
            }
        }
    }
}

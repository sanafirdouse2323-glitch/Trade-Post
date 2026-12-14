package com.example.ai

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
import okio.Buffer
import java.security.MessageDigest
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
                    .maxSizePercent(0.22)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(appContext.cacheDir.resolve("coil_media_cache"))
                    .maxSizeBytes(32L * 1024L * 1024L)
                    .build()
            }
            .crossfade(true)
            .build()
        Coil.setImageLoader(loader)
    }
}

private class Base64DataUriKeyer : Keyer<String> {
    override fun key(data: String, options: Options): String? {
        if (!data.startsWith("data:image", ignoreCase = true)) return null
        val digest = MessageDigest.getInstance("SHA-256").digest(data.toByteArray(Charsets.UTF_8))
        return buildString(digest.size * 2 + 10) {
            append("duri_")
            for (b in digest) {
                append(((b.toInt() ushr 4) and 0xF).toString(16))
                append((b.toInt() and 0xF).toString(16))
            }
        }
    }
}

private class Base64DataUriFetcher(
    private val dataUri: String,
    private val options: Options
) : Fetcher {

    override suspend fun fetch(): FetchResult {
        val headerEnd = dataUri.indexOf(',')
        require(headerEnd != -1 && headerEnd + 1 < dataUri.length) {
            "Malformed image data URI"
        }
        val header = dataUri.substring(5, headerEnd) // after "data:"
        val mimeType = header.substringBefore(';').ifBlank { "image/webp" }
        val encoded = dataUri.substring(headerEnd + 1)
        val decodedBytes = Base64.decode(encoded, Base64.DEFAULT)

        val buffer = Buffer().write(decodedBytes)
        return SourceResult(
            source = ImageSource(buffer, options.context),
            mimeType = mimeType,
            dataSource = DataSource.MEMORY
        )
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

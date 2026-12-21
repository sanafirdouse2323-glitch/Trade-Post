package com.example.util

import java.net.URI

/**
 * Strictly validates incoming deep links and QR URLs for LocalTrust listings.
 * Supports:
 * - https://localtrust.app/l/{listingIdOrSlug}
 * - https://www.localtrust.app/l/{listingIdOrSlug}
 * - localtrust://l/{listingIdOrSlug}
 * - https://localtrust.app/b/{businessIdOrSlug}
 * - https://www.localtrust.app/b/{businessIdOrSlug}
 * - localtrust://b/{businessIdOrSlug}
 */
object ListingDeepLinkParser {
    private const val MAX_KEY_LENGTH = 128
    private val ALLOWED_HTTPS_HOSTS = setOf("localtrust.app", "www.localtrust.app")
    private val SAFE_KEY_REGEX = Regex("^[A-Za-z0-9_-]{1,$MAX_KEY_LENGTH}$")

    fun parseListingKey(rawUri: String?): String? =
        parsePathKey(rawUri = rawUri, httpsPrefix = "/l/", customHost = "l")

    fun parseBusinessSlug(rawUri: String?): String? =
        parsePathKey(rawUri = rawUri, httpsPrefix = "/b/", customHost = "b")

    private fun parsePathKey(
        rawUri: String?,
        httpsPrefix: String,
        customHost: String
    ): String? {
        val trimmed = rawUri?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.length > 512) return null

        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        val host = uri.host?.lowercase().orEmpty()
        val path = uri.path.orEmpty()

        val rawCandidate = when (scheme) {
            "https" -> {
                if (host !in ALLOWED_HTTPS_HOSTS) return null
                extractAfterPrefix(path, httpsPrefix)
            }
            "localtrust" -> {
                if (host != customHost) return null
                path.trimStart('/').substringBefore('/')
            }
            else -> return null
        } ?: return null

        val clean = rawCandidate.trim()
        return clean.takeIf { SAFE_KEY_REGEX.matches(it) }
    }

    private fun extractAfterPrefix(path: String, prefix: String): String? {
        if (!path.startsWith(prefix)) return null
        val rest = path.removePrefix(prefix)
        if (rest.isEmpty() || rest.contains("..")) return null
        return rest.substringBefore('/')
    }
}

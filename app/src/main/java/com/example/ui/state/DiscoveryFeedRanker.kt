package com.example.ui.state

import com.example.model.Listing

internal const val RECENT_LISTING_WINDOW_MILLIS: Long = 7L * 24L * 60L * 60L * 1000L

/**
 * Returns listings posted in the trailing seven-day window, newest first.
 * Missing and future timestamps are excluded because they cannot be reliably classified as recent.
 */
internal fun filterRecentListings(
    listings: List<Listing>,
    nowMillis: Long,
    windowMillis: Long = RECENT_LISTING_WINDOW_MILLIS
): List<Listing> {
    require(windowMillis > 0L) { "Recent listing window must be positive" }
    val cutoffMillis = (nowMillis - windowMillis).coerceAtLeast(0L)
    return listings
        .filter { listing ->
            val postedAtMillis = listing.createdAt?.toDate()?.time
            postedAtMillis != null && postedAtMillis in cutoffMillis..nowMillis
        }
        .sortedWith(
            compareByDescending<Listing> { it.createdAt?.toDate()?.time ?: Long.MIN_VALUE }
                .thenBy { it.id }
        )
}

/**
 * Sorts by recorded lifetime inquiry count, then recency for ties.
 * This is a client-side ranking of the supplied page set, not a verified global popularity score.
 */
internal fun rankPopularListings(listings: List<Listing>): List<Listing> =
    listings.sortedWith(
        compareByDescending<Listing> { it.inquiriesCount.coerceAtLeast(0L) }
            .thenByDescending { it.createdAt?.toDate()?.time ?: Long.MIN_VALUE }
            .thenBy { it.id }
    )

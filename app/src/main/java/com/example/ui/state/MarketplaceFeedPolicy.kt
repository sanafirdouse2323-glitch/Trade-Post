package com.example.ui.state

import com.example.model.Listing

/**
 * Deterministic feed ordering/filtering rules shared by Discover and unit tests.
 */
internal object MarketplaceFeedPolicy {
    const val RECENT_WINDOW_MILLIS: Long = 7L * 24L * 60L * 60L * 1000L

    fun recentListings(
        listings: List<Listing>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<Listing> {
        val cutoffMillis = nowMillis - RECENT_WINDOW_MILLIS
        return listings
            .filter { listing ->
                val timestamp = listing.createdAt ?: return@filter false
                val createdAtMillis = timestamp.seconds * 1000L + timestamp.nanoseconds / 1_000_000L
                createdAtMillis in cutoffMillis..nowMillis
            }
            .sortedByDescending { listing ->
                listing.createdAt?.let { it.seconds * 1000L + it.nanoseconds / 1_000_000L } ?: 0L
            }
    }

    /**
     * Popular is based on first-time buyer conversations only. Paid promotion is
     * deliberately not a ranking signal; featured placement remains separate.
     */
    fun popularListings(listings: List<Listing>): List<Listing> =
        listings.sortedWith(
            compareByDescending<Listing> { it.verifiedInquiryCount }
                .thenByDescending { it.createdAt?.seconds ?: 0L }
        )
}

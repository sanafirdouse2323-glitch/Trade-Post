package com.example.ui.state

import com.example.model.Listing

/**
 * Ranks the current feed by recent inquiry momentum.
 *
 * This is an interim client-side ranking based on the existing inquiriesCount field.
 * It intentionally does not use paid promotion. A trusted server-side engagement
 * aggregate should replace this heuristic before it is treated as an abuse-resistant
 * popularity signal at marketplace scale.
 */
internal fun rankTrendingListings(
    listings: List<Listing>,
    nowMillis: Long = System.currentTimeMillis()
): List<Listing> {
    const val MILLIS_PER_HOUR = 60L * 60L * 1000L
    const val UNKNOWN_AGE_HOURS = 30L * 24L

    fun momentumScore(listing: Listing): Double {
        val postedAtMillis = listing.createdAt?.seconds?.times(1000L)
        val ageHours = postedAtMillis?.let { posted ->
            ((nowMillis - posted).coerceAtLeast(0L) / MILLIS_PER_HOUR).toDouble()
        } ?: UNKNOWN_AGE_HOURS.toDouble()

        return listing.inquiriesCount.coerceAtLeast(0L).toDouble() /
            (1.0 + ageHours / 24.0)
    }

    return listings.sortedWith(
        compareByDescending<Listing> { momentumScore(it) }
            .thenByDescending { it.createdAt?.seconds ?: 0L }
            .thenBy { it.id }
    )
}

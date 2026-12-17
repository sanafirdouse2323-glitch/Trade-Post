package com.example.ui.state

import com.example.model.Listing

/**
 * Ranks the current feed by age-adjusted cumulative inquiry count.
 *
 * This is an interim client-side estimate based on the existing cumulative inquiriesCount field; it does not know when individual inquiries occurred.
 * It intentionally does not use paid promotion. A trusted server-side engagement
 * aggregate should replace this heuristic before it is treated as a time-sensitive or abuse-resistant
 * popularity signal at marketplace scale.
 */
internal fun rankTrendingListings(
    listings: List<Listing>,
    nowMillis: Long = System.currentTimeMillis()
): List<Listing> {
    val millisPerHour = 60L * 60L * 1000L
    val unknownAgeHours = 30L * 24L

    fun momentumScore(listing: Listing): Double {
        val postedAtMillis = listing.createdAt?.seconds?.times(1000L)
        val ageHours = postedAtMillis?.let { posted ->
            ((nowMillis - posted).coerceAtLeast(0L) / millisPerHour).toDouble()
        } ?: unknownAgeHours.toDouble()

        return listing.inquiriesCount.coerceAtLeast(0L).toDouble() /
            (1.0 + ageHours / 24.0)
    }

    return listings.sortedWith(
        compareByDescending<Listing> { momentumScore(it) }
            .thenByDescending { it.createdAt?.seconds ?: 0L }
            .thenBy { it.id }
    )
}

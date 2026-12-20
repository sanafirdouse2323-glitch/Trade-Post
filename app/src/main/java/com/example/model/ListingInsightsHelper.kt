package com.example.model

data class ListingInsightSnapshot(
    val listingId: String,
    val inquiriesCount: Long,
    val isExpired: Boolean,
    val isExpiringSoon: Boolean,
    val hoursUntilExpiry: Long?,
    val isStale: Boolean,
    val hintText: String
)

/**
 * Pure helper deriving expiry nudges, staleness checks, and actionable per-listing insights
 * from existing Listing fields without duplicating backend analytics.
 */
object ListingInsightsHelper {
    const val EXPIRING_SOON_WINDOW_HOURS = 48L
    const val STALE_AGE_DAYS = 21L
    private const val HOUR_MILLIS = 3_600_000L
    private const val DAY_MILLIS = 86_400_000L

    fun analyze(listing: Listing, nowMillis: Long = System.currentTimeMillis()): ListingInsightSnapshot {
        val status = listing.effectiveStatusEnum(nowMillis)
        val expiryMillis = listing.expiresAt?.let { it.seconds * 1000L + it.nanoseconds / 1_000_000L }
        val hoursLeft = expiryMillis?.let { ((it - nowMillis) / HOUR_MILLIS) }
        val isExpired = status == ListingStatus.EXPIRED || (hoursLeft != null && hoursLeft <= 0L && status == ListingStatus.ACTIVE)
        val isExpiringSoon = status == ListingStatus.ACTIVE && hoursLeft != null && hoursLeft in 1L..EXPIRING_SOON_WINDOW_HOURS

        val createdMillis = listing.createdAt?.let { it.seconds * 1000L + it.nanoseconds / 1_000_000L }
        val ageDays = createdMillis?.let { ((nowMillis - it) / DAY_MILLIS).coerceAtLeast(0L) } ?: 0L
        val isStale = status == ListingStatus.ACTIVE && ageDays >= STALE_AGE_DAYS && listing.inquiriesCount <= 0L

        val hint = when {
            status == ListingStatus.SOLD -> "Sold — duplicate anytime to relist similar items."
            status == ListingStatus.RESERVED -> "Reserved — confirm pickup with your 4-digit PIN."
            isExpired -> "Expired — renew for 30 days to put it back in Discover."
            isExpiringSoon -> "Expiring in ${hoursLeft}h — renew now or drop price 10%."
            isStale -> "No inquiries after ${ageDays}d — try a fresh photo or lower price."
            listing.inquiriesCount >= 3L -> "High interest (${listing.inquiriesCount} inquiries) — reply fast to close."
            listing.inquiriesCount > 0L -> "${listing.inquiriesCount} inquiry received — keep pickup windows updated."
            status == ListingStatus.PAUSED -> "Paused — resume whenever you're ready for local buyers."
            else -> "Live in Discover — clear photos & pickup spot boost replies."
        }

        return ListingInsightSnapshot(
            listingId = listing.id,
            inquiriesCount = listing.inquiriesCount.coerceAtLeast(0L),
            isExpired = isExpired,
            isExpiringSoon = isExpiringSoon,
            hoursUntilExpiry = hoursLeft?.takeIf { it > 0L },
            isStale = isStale,
            hintText = hint
        )
    }
}

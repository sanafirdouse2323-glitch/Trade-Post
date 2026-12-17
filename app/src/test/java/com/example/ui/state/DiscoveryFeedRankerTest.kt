package com.example.ui.state

import com.example.model.Listing
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Test

class DiscoveryFeedRankerTest {
    @Test
    fun recentFeedIncludesOnlyListingsWithinSevenDaysAndExcludesUnknownOrFutureDates() {
        val nowMillis = 1_800_000_000_000L
        val nowSeconds = nowMillis / 1_000L
        val recent = Listing(
            id = "recent",
            createdAt = Timestamp(nowSeconds - 2L * 24L * 60L * 60L, 0)
        )
        val oldestIncluded = Listing(
            id = "seven_days",
            createdAt = Timestamp(nowSeconds - 7L * 24L * 60L * 60L, 0)
        )
        val tooOld = Listing(
            id = "old",
            createdAt = Timestamp(nowSeconds - 8L * 24L * 60L * 60L, 0)
        )
        val unknownDate = Listing(id = "unknown")
        val futureDate = Listing(
            id = "future",
            createdAt = Timestamp(nowSeconds + 60L, 0)
        )

        val result = filterRecentListings(
            listOf(tooOld, unknownDate, oldestIncluded, futureDate, recent),
            nowMillis
        )

        assertEquals(listOf("recent", "seven_days"), result.map { it.id })
    }

    @Test
    fun popularFeedUsesInquiryCountThenRecencyAndNeverPromotion() {
        val nowMillis = 1_800_000_000_000L
        val nowSeconds = nowMillis / 1_000L
        val olderPopular = Listing(
            id = "older_popular",
            inquiriesCount = 12L,
            promoted = false,
            createdAt = Timestamp(nowSeconds - 86_400L, 0)
        )
        val newerTie = Listing(
            id = "newer_tie",
            inquiriesCount = 12L,
            promoted = false,
            createdAt = Timestamp(nowSeconds, 0)
        )
        val paidButLowInterest = Listing(
            id = "paid_low_interest",
            inquiriesCount = 1L,
            promoted = true,
            createdAt = Timestamp(nowSeconds, 0)
        )

        val result = rankPopularListings(
            listOf(olderPopular, paidButLowInterest, newerTie)
        )

        assertEquals(
            listOf("newer_tie", "older_popular", "paid_low_interest"),
            result.map { it.id }
        )
    }

    @Test
    fun popularFeedTreatsNegativeInquiryCountsAsZero() {
        val result = rankPopularListings(
            listOf(
                Listing(id = "negative", inquiriesCount = -1L),
                Listing(id = "zero", inquiriesCount = 0L)
            )
        )

        assertEquals(listOf("negative", "zero"), result.map { it.id })
    }
}

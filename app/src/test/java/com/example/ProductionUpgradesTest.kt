package com.example

import com.example.model.Conversation
import com.example.model.EscrowOrder
import com.example.model.EscrowStatus
import com.example.model.InAppNotificationBuilder
import com.example.model.Listing
import com.example.model.ListingInsightsHelper
import com.example.model.ListingStatus
import com.example.model.NotificationKind
import com.example.model.ProfileReview
import com.example.model.ReviewSentiment
import com.example.model.VerificationRequest
import com.example.model.computeEffectiveRatingSummary
import com.example.ui.theme.ThemeMode
import com.example.util.ListingDeepLinkParser
import com.example.util.MeetupScheduleHelper
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class ProductionUpgradesTest {

    @Test
    fun deepLinkParser_acceptsValidUrlsAndRejectsUnsafeOnes() {
        assertEquals("abc_123-XYZ", ListingDeepLinkParser.parseListingKey("https://localtrust.app/l/abc_123-XYZ"))
        assertEquals("wooden-desk-berlin", ListingDeepLinkParser.parseListingKey("https://www.localtrust.app/l/wooden-desk-berlin?ref=qr"))
        assertEquals("listing_42", ListingDeepLinkParser.parseListingKey("localtrust://l/listing_42"))

        // Reject untrusted hosts, invalid schemes, path traversal, empty, and oversized keys
        assertNull(ListingDeepLinkParser.parseListingKey("https://evil.example.com/l/abc123"))
        assertNull(ListingDeepLinkParser.parseListingKey("http://localtrust.app/l/abc123"))
        assertNull(ListingDeepLinkParser.parseListingKey("javascript://localtrust.app/l/abc123"))
        assertNull(ListingDeepLinkParser.parseListingKey("https://localtrust.app/l/../../secret"))
        assertNull(ListingDeepLinkParser.parseListingKey("https://localtrust.app/l/"))
        assertNull(ListingDeepLinkParser.parseListingKey("https://localtrust.app/l/${"a".repeat(129)}"))
    }

    @Test
    fun deepLinkParser_businessSlugAcceptsValidUrlsAndRejectsUnsafeOnes() {
        assertEquals("green-bakery", ListingDeepLinkParser.parseBusinessSlug("https://localtrust.app/b/green-bakery"))
        assertEquals("studio_99", ListingDeepLinkParser.parseBusinessSlug("https://www.localtrust.app/b/studio_99?src=qr"))
        assertEquals("bike-shop", ListingDeepLinkParser.parseBusinessSlug("localtrust://b/bike-shop"))

        // Cross-prefix and unsafe rejections
        assertNull(ListingDeepLinkParser.parseBusinessSlug("https://localtrust.app/l/green-bakery"))
        assertNull(ListingDeepLinkParser.parseListingKey("https://localtrust.app/b/green-bakery"))
        assertNull(ListingDeepLinkParser.parseBusinessSlug("https://evil.example.com/b/green-bakery"))
        assertNull(ListingDeepLinkParser.parseBusinessSlug("http://localtrust.app/b/green-bakery"))
        assertNull(ListingDeepLinkParser.parseBusinessSlug("https://localtrust.app/b/../../admin"))
        assertNull(ListingDeepLinkParser.parseBusinessSlug("https://localtrust.app/b/"))
        assertNull(ListingDeepLinkParser.parseBusinessSlug("https://localtrust.app/b/${"b".repeat(129)}"))
    }

    @Test
    fun meetupScheduleHelper_generatesFutureSlotsAndCheckInTemplates() {
        val now = 1_760_000_000_000L
        val slots = MeetupScheduleHelper.suggestedSlots(now)
        assertEquals(4, slots.size)
        slots.forEach { slot ->
            assertTrue(slot.label.isNotBlank())
            assertTrue(slot.endMillis > slot.startMillis)
        }

        val onWay = MeetupScheduleHelper.checkInMessage(MeetupScheduleHelper.CheckInKind.ON_MY_WAY, "Central Library")
        val arrived = MeetupScheduleHelper.checkInMessage(MeetupScheduleHelper.CheckInKind.ARRIVED, "   ")
        assertTrue(onWay.contains("Central Library"))
        assertTrue(arrived.contains("the Safe Zone"))
    }

    @Test
    fun listingInsightsHelper_detectsExpiringExpiredStaleAndHighInterest() {
        val now = 1_760_000_000_000L
        val ts = { millis: Long -> Timestamp(Date(millis)) }

        val expiringSoon = Listing(
            id = "exp_soon",
            status = ListingStatus.ACTIVE.name,
            createdAt = ts(now - 5L * 86_400_000L),
            expiresAt = ts(now + 18L * 3_600_000L)
        )
        val expSnap = ListingInsightsHelper.analyze(expiringSoon, now)
        assertTrue(expSnap.isExpiringSoon)
        assertFalse(expSnap.isExpired)
        assertEquals(18L, expSnap.hoursUntilExpiry)

        val stale = Listing(
            id = "stale_1",
            status = ListingStatus.ACTIVE.name,
            createdAt = ts(now - 25L * 86_400_000L),
            inquiriesCount = 0L
        )
        val staleSnap = ListingInsightsHelper.analyze(stale, now)
        assertTrue(staleSnap.isStale)
        assertTrue(staleSnap.hintText.contains("No inquiries"))

        val hot = Listing(
            id = "hot_1",
            status = ListingStatus.ACTIVE.name,
            createdAt = ts(now - 2L * 86_400_000L),
            inquiriesCount = 4L
        )
        val hotSnap = ListingInsightsHelper.analyze(hot, now)
        assertFalse(hotSnap.isStale)
        assertTrue(hotSnap.hintText.contains("High interest"))
    }

    @Test
    fun notificationBuilder_aggregatesLiveEventsAndCountsUnread() {
        val now = 1_760_000_000_000L
        val ts = { millis: Long -> Timestamp(Date(millis)) }

        val conv = Conversation(
            id = "c1",
            buyerId = "me",
            sellerId = "s1",
            listingTitle = "Bike",
            buyerUnreadCount = 2,
            updatedAt = ts(now - 60_000L)
        )
        val disputed = EscrowOrder(
            id = "o1",
            listingId = "l_disp",
            listingTitle = "Camera",
            status = EscrowStatus.DISPUTED.name,
            updatedAt = ts(now - 120_000L)
        )
        val expiring = Listing(
            id = "l_exp",
            title = "Desk Lamp",
            status = ListingStatus.ACTIVE.name,
            expiresAt = ts(now + 24L * 3_600_000L)
        )
        val dropped = Listing(
            id = "l_drop",
            title = "Espresso Machine",
            price = 180.0,
            previousPrice = 220.0,
            countryCode = "US",
            status = ListingStatus.ACTIVE.name,
            updatedAt = ts(now - 300_000L)
        )
        val followedNew = Listing(
            id = "l_fol",
            sellerId = "seller_fav",
            sellerName = "Maya",
            title = "Bookshelf",
            price = 60.0,
            countryCode = "US",
            status = ListingStatus.ACTIVE.name,
            createdAt = ts(now - 2L * 86_400_000L)
        )
        val verif = VerificationRequest(
            id = "v1",
            status = "APPROVED",
            decisionNote = "All set",
            updatedAt = ts(now - 400_000L)
        )

        val feed = InAppNotificationBuilder.build(
            currentUserId = "me",
            conversations = listOf(conv),
            escrowOrders = listOf(disputed),
            myListings = listOf(expiring),
            activeListings = listOf(dropped, followedNew),
            savedListingIds = setOf("l_drop"),
            followedSellerIds = setOf("seller_fav"),
            verificationRequests = listOf(verif),
            nowMillis = now
        )

        val kinds = feed.map { it.kind }.toSet()
        assertTrue(NotificationKind.MESSAGE in kinds)
        assertTrue(NotificationKind.DISPUTE in kinds)
        assertTrue(NotificationKind.EXPIRING_LISTING in kinds)
        assertTrue(NotificationKind.PRICE_DROP in kinds)
        assertTrue(NotificationKind.FOLLOWED_SELLER in kinds)
        assertTrue(NotificationKind.VERIFICATION in kinds)

        assertEquals(feed.size, InAppNotificationBuilder.unreadCount(feed, lastSeenMillis = 0L))
        assertTrue(InAppNotificationBuilder.unreadCount(feed, lastSeenMillis = now - 200_000L) in 2..3)
    }

    @Test
    fun themeMode_fromStoredFallsBackSafelyToSystem() {
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromStored("light"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromStored("DARK"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStored("unknown"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStored(null))
    }

    @Test
    fun computeEffectiveRatingSummary_prefersLiveReviewsAndPreservesLargerStoredAggregates() {
        val liveReviews = listOf(
            ProfileReview(id = "r1", rating = 5, sentiment = ReviewSentiment.POSITIVE.name),
            ProfileReview(id = "r2", rating = 4, sentiment = ReviewSentiment.POSITIVE.name),
            ProfileReview(id = "r3", rating = 2, sentiment = ReviewSentiment.NEGATIVE.name)
        )
        val fromLive = computeEffectiveRatingSummary(
            storedRating = 0.0,
            storedReviewCount = 0,
            storedPositiveCount = 0,
            storedNegativeCount = 0,
            liveReviews = liveReviews
        )
        assertEquals(3, fromLive.reviewCount)
        assertEquals(11.0 / 3.0, fromLive.ratingAverage, 0.001)
        assertEquals(2, fromLive.positiveCount)
        assertEquals(1, fromLive.negativeCount)

        // Falls back to stored aggregates when live stream is capped below storedReviewCount
        val preserved = computeEffectiveRatingSummary(
            storedRating = 4.6,
            storedReviewCount = 120,
            storedPositiveCount = 112,
            storedNegativeCount = 8,
            liveReviews = liveReviews
        )
        assertEquals(120, preserved.reviewCount)
        assertEquals(4.6, preserved.ratingAverage, 0.001)
        assertEquals(112, preserved.positiveCount)
        assertEquals(8, preserved.negativeCount)

        // Falls back when no live reviews are observed
        val empty = computeEffectiveRatingSummary(
            storedRating = 4.2,
            storedReviewCount = 5,
            storedPositiveCount = 4,
            storedNegativeCount = 1,
            liveReviews = emptyList()
        )
        assertEquals(5, empty.reviewCount)
        assertEquals(4.2, empty.ratingAverage, 0.001)
    }

    @Test
    fun escrowOrder_effectiveRequiresPinMatchesPrivateAndLegacyOrders() {
        assertFalse(EscrowOrder(id = "o1", handoffPin = "", handoffPinRequired = false).effectiveRequiresPin)
        assertTrue(EscrowOrder(id = "o2", handoffPin = "", handoffPinRequired = true).effectiveRequiresPin)
        assertTrue(EscrowOrder(id = "o3", handoffPin = "4829", handoffPinRequired = false).effectiveRequiresPin)
    }
}

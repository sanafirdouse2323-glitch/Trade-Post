package com.example

import com.example.model.Conversation
import com.example.model.EscrowOrder
import com.example.model.EscrowStatus
import com.example.model.InAppNotificationBuilder
import com.example.model.Listing
import com.example.model.ListingInsightsHelper
import com.example.model.ListingStatus
import com.example.model.NotificationKind
import com.example.model.VerificationRequest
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
}

package com.example

import com.example.ai.TradePostImageLoader
import com.example.model.CardDensity
import com.example.model.Conversation
import com.example.model.DiscoverLayoutMode
import com.example.model.DistanceUnit
import com.example.model.EscrowOrder
import com.example.model.EscrowStatus
import com.example.model.InAppNotificationBuilder
import com.example.model.Listing
import com.example.model.NotificationKind
import com.example.model.NotificationPrefs
import com.example.model.VerificationRequest
import com.example.ui.state.DiscoverFilterState
import com.example.ui.state.SortOption
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsAndUxTest {

    @Test
    fun quietHours_overnightWrap_worksCorrectly() {
        val prefs = NotificationPrefs(
            quietHoursEnabled = true,
            quietStartHour = 22,
            quietEndHour = 8
        )
        assertTrue(prefs.isWithinQuietHours(22))
        assertTrue(prefs.isWithinQuietHours(23))
        assertTrue(prefs.isWithinQuietHours(0))
        assertTrue(prefs.isWithinQuietHours(7))
        assertFalse(prefs.isWithinQuietHours(8))
        assertFalse(prefs.isWithinQuietHours(12))
        assertFalse(prefs.isWithinQuietHours(21))
        assertEquals("22:00–08:00", prefs.quietHoursLabel)
    }

    @Test
    fun quietHours_daytimeAndDisabledAndEqualBounds() {
        val daytime = NotificationPrefs(
            quietHoursEnabled = true,
            quietStartHour = 13,
            quietEndHour = 15
        )
        assertFalse(daytime.isWithinQuietHours(12))
        assertTrue(daytime.isWithinQuietHours(13))
        assertTrue(daytime.isWithinQuietHours(14))
        assertFalse(daytime.isWithinQuietHours(15))

        val disabled = daytime.copy(quietHoursEnabled = false)
        assertFalse(disabled.isWithinQuietHours(13))

        val equal = NotificationPrefs(
            quietHoursEnabled = true,
            quietStartHour = 10,
            quietEndHour = 10
        )
        assertFalse(equal.isWithinQuietHours(10))
    }

    @Test
    fun notificationPrefs_allowsKindMatchesEachTopic() {
        val allOff = NotificationPrefs(
            messagesEnabled = false,
            offersEnabled = false,
            priceDropsEnabled = false,
            followedSellersEnabled = false,
            meetupRemindersEnabled = false,
            listingExpiryEnabled = false
        )
        assertFalse(allOff.allowsKind(NotificationKind.MESSAGE))
        assertFalse(allOff.allowsKind(NotificationKind.OFFER))
        assertFalse(allOff.allowsKind(NotificationKind.ORDER_UPDATE))
        assertFalse(allOff.allowsKind(NotificationKind.DISPUTE))
        assertFalse(allOff.allowsKind(NotificationKind.PRICE_DROP))
        assertFalse(allOff.allowsKind(NotificationKind.FOLLOWED_SELLER))
        assertFalse(allOff.allowsKind(NotificationKind.EXPIRING_LISTING))
        assertTrue(allOff.allowsKind(NotificationKind.VERIFICATION))
        assertEquals(0, allOff.enabledTopicsCount)

        val defaultPrefs = NotificationPrefs()
        NotificationKind.entries.forEach { kind ->
            assertTrue("Default prefs should allow $kind", defaultPrefs.allowsKind(kind))
        }
        assertEquals(6, defaultPrefs.enabledTopicsCount)
    }

    @Test
    fun notificationBuilder_filtersOutMutedTopics() {
        val nowMs = 1_760_000_000_000L
        val nowTs = Timestamp(nowMs / 1000L, 0)
        val expiringTs = Timestamp((nowMs + 12L * 3_600_000L) / 1000L, 0)

        val conversations = listOf(
            Conversation(
                id = "c1",
                listingId = "l1",
                listingTitle = "Road Bike",
                buyerId = "me",
                sellerId = "s1",
                buyerUnreadCount = 2,
                updatedAt = nowTs
            ),
            Conversation(
                id = "c2",
                listingId = "l2",
                listingTitle = "Acoustic Guitar",
                buyerId = "b2",
                sellerId = "me",
                sellerUnreadCount = 1,
                offerAmount = 140.0,
                updatedAt = nowTs
            )
        )
        val orders = listOf(
            EscrowOrder(
                id = "o1",
                listingId = "l1",
                listingTitle = "Road Bike",
                buyerId = "me",
                sellerId = "s1",
                status = EscrowStatus.MEETUP_SCHEDULED.name,
                updatedAt = nowTs
            )
        )
        val myListings = listOf(
            Listing(
                id = "my1",
                title = "Desk Lamp",
                sellerId = "me",
                expiresAt = expiringTs,
                createdAt = nowTs
            )
        )
        val activeListings = listOf(
            Listing(
                id = "drop1",
                title = "Vintage Chair",
                sellerId = "s1",
                price = 45.0,
                previousPrice = 60.0,
                createdAt = nowTs,
                updatedAt = nowTs
            ),
            Listing(
                id = "f1",
                title = "Espresso Grinder",
                sellerId = "s_followed",
                sellerName = "Bean Shop",
                price = 90.0,
                createdAt = nowTs
            )
        )
        val verifs = listOf(
            VerificationRequest(id = "v1", status = "PENDING_REVIEW", updatedAt = nowTs)
        )

        val allItems = InAppNotificationBuilder.build(
            currentUserId = "me",
            conversations = conversations,
            escrowOrders = orders,
            myListings = myListings,
            activeListings = activeListings,
            savedListingIds = setOf("drop1"),
            followedSellerIds = setOf("s_followed"),
            verificationRequests = verifs,
            nowMillis = nowMs,
            prefs = NotificationPrefs()
        )
        val allKinds = allItems.map { it.kind }.toSet()
        assertTrue(NotificationKind.MESSAGE in allKinds)
        assertTrue(NotificationKind.OFFER in allKinds)
        assertTrue(NotificationKind.ORDER_UPDATE in allKinds)
        assertTrue(NotificationKind.EXPIRING_LISTING in allKinds)
        assertTrue(NotificationKind.PRICE_DROP in allKinds)
        assertTrue(NotificationKind.FOLLOWED_SELLER in allKinds)
        assertTrue(NotificationKind.VERIFICATION in allKinds)

        val filtered = InAppNotificationBuilder.build(
            currentUserId = "me",
            conversations = conversations,
            escrowOrders = orders,
            myListings = myListings,
            activeListings = activeListings,
            savedListingIds = setOf("drop1"),
            followedSellerIds = setOf("s_followed"),
            verificationRequests = verifs,
            nowMillis = nowMs,
            prefs = NotificationPrefs(
                messagesEnabled = false,
                offersEnabled = false,
                priceDropsEnabled = false,
                followedSellersEnabled = false
            )
        )
        val filteredKinds = filtered.map { it.kind }.toSet()
        assertFalse(NotificationKind.MESSAGE in filteredKinds)
        assertFalse(NotificationKind.OFFER in filteredKinds)
        assertFalse(NotificationKind.PRICE_DROP in filteredKinds)
        assertFalse(NotificationKind.FOLLOWED_SELLER in filteredKinds)
        assertTrue(NotificationKind.ORDER_UPDATE in filteredKinds)
        assertTrue(NotificationKind.EXPIRING_LISTING in filteredKinds)
        assertTrue(NotificationKind.VERIFICATION in filteredKinds)
    }

    @Test
    fun distanceUnit_overridesAndFromStored() {
        assertEquals(DistanceUnit.AUTO, DistanceUnit.fromStored(null))
        assertEquals(DistanceUnit.AUTO, DistanceUnit.fromStored("unknown"))
        assertEquals(DistanceUnit.KM, DistanceUnit.fromStored("km"))
        assertEquals(DistanceUnit.MI, DistanceUnit.fromStored("MI"))

        assertTrue(DistanceUnit.KM.usesKilometers("US"))
        assertFalse(DistanceUnit.MI.usesKilometers("DE"))
        assertFalse(DistanceUnit.AUTO.usesKilometers("US"))
        assertTrue(DistanceUnit.AUTO.usesKilometers("DE"))
    }

    @Test
    fun cardDensity_layoutMode_andCacheByteFormatter() {
        assertEquals(CardDensity.COZY, CardDensity.fromStored(null))
        assertEquals(CardDensity.COZY, CardDensity.fromStored("invalid"))
        assertEquals(CardDensity.COMPACT, CardDensity.fromStored("compact"))

        assertEquals(DiscoverLayoutMode.LIST, DiscoverLayoutMode.fromStored(null))
        assertEquals(DiscoverLayoutMode.GRID, DiscoverLayoutMode.fromStored("GRID"))

        assertEquals("0 B", TradePostImageLoader.formatByteSize(0L))
        assertEquals("512 B", TradePostImageLoader.formatByteSize(512L))
        assertEquals("2.0 KB", TradePostImageLoader.formatByteSize(2048L))
        assertEquals("1.50 MB", TradePostImageLoader.formatByteSize((1.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun filterStateSnapshot_roundTripEquality() {
        val original = DiscoverFilterState(
            query = "bike",
            maxPrice = 250.0,
            onlyBusinessSellers = true,
            onlySaved = false,
            sortOption = SortOption.PRICE_LOW,
            maxDistanceKm = 15.0,
            selectedCountryCode = "US",
            selectedCity = "Austin"
        )
        val restored = original.copy()
        assertEquals(original, restored)
        assertEquals("bike", restored.query)
        assertEquals(SortOption.PRICE_LOW, restored.sortOption)
        assertEquals(15.0, restored.maxDistanceKm)
    }
}

package com.example

import com.example.ai.AiCapabilitiesJsonParser
import com.example.ai.DeepResearchFocus
import com.example.ai.GroundingSource
import com.example.ai.ListingDescriptionTone
import com.example.ai.PhotoQualityAnalyzer
import com.example.ai.SearchAgentMode
import com.example.ai.SortScoreMode
import com.example.ai.TradePostAiService
import com.example.data.MarketplaceDataSource
import com.example.data.sanitizeListingInput
import com.example.ui.state.AiTaskState
import com.example.ui.state.AiViewModel
import com.example.location.LocationHelper
import com.example.model.AccountType
import com.example.model.BlockedUser
import com.example.model.BoostGuaranteePolicy
import com.example.model.BusinessPage
import com.example.model.CarryabilityEstimator
import com.example.model.CarryabilityTier
import com.example.model.CategoryInspectionChecklist
import com.example.model.ChatMessage
import com.example.model.CheckoutReceipt
import com.example.model.ComparablePriceCalculator
import com.example.model.Conversation
import com.example.model.CrossBorderSeverity
import com.example.model.EscrowOrder
import com.example.model.ComplianceJurisdiction
import com.example.model.EscrowStatus
import com.example.model.OriginConfidence
import com.example.model.EuComplianceContent
import com.example.model.EuPolicySection
import com.example.model.RegionalComplianceRegistry
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.model.ListingComment
import com.example.model.ListingStatus
import com.example.model.CategorySelection
import com.example.model.LocationPrivacyHelper
import com.example.model.MarketplaceCategories
import com.example.model.MarketplaceRegions
import com.example.model.ModerationRiskLevel
import com.example.model.MonetizationPlan
import com.example.model.PremiumPaymentMode
import com.example.model.PriceType
import com.example.model.ProfileReview
import com.example.model.PromotionTier
import com.example.model.ReportReason
import com.example.model.ReportTargetType
import com.example.model.ReviewReasonTag
import com.example.model.ReviewRole
import com.example.model.ReviewSentiment
import com.example.model.SafetyReport
import com.example.model.SavedListing
import com.example.model.ScamSafetyDetector
import com.example.model.SellerProfile
import com.example.model.VerificationMethodOption
import com.example.model.VerificationRequest
import com.example.model.formatDistanceMiles
import com.example.model.formatEditablePrice
import com.example.model.formatLastSeen
import com.example.model.formatListingPrice
import com.example.model.haversineDistanceKm
import com.example.model.sanitizeDecimalInput
import com.example.model.toSeoSlug
import com.example.ui.state.MarketplaceFeedPolicy
import com.example.ui.state.MarketplaceViewModel
import com.example.ui.state.SortOption
import com.example.ui.state.UiState
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.math.roundToInt

@OptIn(ExperimentalCoroutinesApi::class)
class ExampleUnitTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setupDispatcher() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDownDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun recentFeed_includesOnlyListingsWithinTheRollingSevenDayWindow() {
        val nowMillis = 1_700_000_000_000L
        val cutoffSeconds = (nowMillis - MarketplaceFeedPolicy.RECENT_WINDOW_MILLIS) / 1000L
        val nowSeconds = nowMillis / 1000L
        val listings = listOf(
            Listing(id = "today", createdAt = Timestamp(nowSeconds, 0)),
            Listing(id = "at_cutoff", createdAt = Timestamp(cutoffSeconds, 0)),
            Listing(id = "too_old", createdAt = Timestamp(cutoffSeconds - 1, 0)),
            Listing(id = "future", createdAt = Timestamp(nowSeconds + 1, 0)),
            Listing(id = "missing_timestamp")
        )

        val result = MarketplaceFeedPolicy.recentListings(listings, nowMillis)

        assertEquals(listOf("today", "at_cutoff"), result.map { it.id })
    }

    @Test
    fun effectiveListingStatus_expiresActiveAndPausedListingsAtTheExpiryBoundary() {
        val nowMillis = 1_700_000_000_000L
        val nowSeconds = nowMillis / 1_000L

        val expiredActive = Listing(
            id = "expired_active",
            status = ListingStatus.ACTIVE.name,
            expiresAt = Timestamp(nowSeconds, 0)
        )
        val expiredPaused = Listing(
            id = "expired_paused",
            status = ListingStatus.PAUSED.name,
            expiresAt = Timestamp(nowSeconds - 60L, 0)
        )
        val unexpiredActive = Listing(
            id = "unexpired_active",
            status = ListingStatus.ACTIVE.name,
            expiresAt = Timestamp(nowSeconds + 60L, 0)
        )
        val activeWithoutExpiry = Listing(
            id = "active_without_expiry",
            status = ListingStatus.ACTIVE.name
        )
        val reservedPastExpiry = Listing(
            id = "reserved_past_expiry",
            status = ListingStatus.RESERVED.name,
            expiresAt = Timestamp(nowSeconds - 60L, 0)
        )

        assertEquals(ListingStatus.EXPIRED, expiredActive.effectiveStatusEnum(nowMillis))
        assertEquals(ListingStatus.EXPIRED, expiredPaused.effectiveStatusEnum(nowMillis))
        assertEquals(ListingStatus.ACTIVE, unexpiredActive.effectiveStatusEnum(nowMillis))
        assertEquals(ListingStatus.ACTIVE, activeWithoutExpiry.effectiveStatusEnum(nowMillis))
        assertEquals(ListingStatus.RESERVED, reservedPastExpiry.effectiveStatusEnum(nowMillis))
    }

    @Test
    fun popularFeed_usesFirstInquiryCountThenDateButNeverPaidPromotion() {
        val olderPromoted = Listing(
            id = "older_promoted",
            verifiedInquiryCount = 5,
            promoted = true,
            createdAt = Timestamp(1_699_999_000L, 0)
        )
        val newerOrganic = Listing(
            id = "newer_organic",
            verifiedInquiryCount = 5,
            promoted = false,
            createdAt = Timestamp(1_699_999_500L, 0)
        )
        val mostContacted = Listing(
            id = "most_contacted",
            verifiedInquiryCount = 9,
            promoted = false,
            createdAt = Timestamp(1_699_998_000L, 0)
        )

        val result = MarketplaceFeedPolicy.popularListings(
            listOf(olderPromoted, mostContacted, newerOrganic)
        )

        assertEquals(
            listOf("most_contacted", "newer_organic", "older_promoted"),
            result.map { it.id }
        )
    }

    @Test
    fun sanitizeDecimalInput_keepsSingleDotAndTwoDecimals() {
        assertEquals("12.34", sanitizeDecimalInput("12.3456"))
        assertEquals("12.3", sanitizeDecimalInput("12..3"))
        assertEquals("0.5", sanitizeDecimalInput(".5"))
    }

    @Test
    fun formatEditablePrice_preservesDecimalsWithoutRounding() {
        assertEquals("45", formatEditablePrice(45.0))
        assertEquals("12.5", formatEditablePrice(12.5))
        assertEquals("", formatEditablePrice(0.0))
    }

    @Test
    fun formatListingPrice_formatsAllPriceTypes() {
        assertEquals("$45", formatListingPrice(45.0, PriceType.FIXED))
        assertEquals("$45/hr", formatListingPrice(45.0, PriceType.HOURLY))
        assertEquals("$45 OBO", formatListingPrice(45.0, PriceType.NEGOTIABLE))
        assertEquals("Free", formatListingPrice(0.0, PriceType.FREE))
    }

    @Test
    fun toSeoSlug_producesValidSlug() {
        assertEquals("mid-century-oak-desk", toSeoSlug("Mid-Century Oak Desk!"))
        assertEquals("listing-item", toSeoSlug("!!"))
    }

    @Test
    fun sanitizeListingInput_trimsValidatesAndComputesSlug() {
        val clean = sanitizeListingInput(
            title = "  Vintage Espresso Grinder  ",
            description = "Works smoothly, freshly cleaned burrs.",
            price = 125.0,
            priceType = PriceType.NEGOTIABLE,
            locationName = "Maple District",
            attributes = mapOf("condition" to "Like New", "" to "ignored"),
            tags = listOf("coffee", "  ", "kitchen")
        )
        assertEquals("Vintage Espresso Grinder", clean.title)
        assertEquals("vintage-espresso-grinder", clean.seoSlug)
        assertEquals(mapOf("condition" to "Like New"), clean.attributes)
        assertEquals(listOf("coffee", "kitchen"), clean.tags)
    }

    @Test
    fun sanitizeListingInput_rejectsShortTitle() {
        assertThrows(IllegalArgumentException::class.java) {
            sanitizeListingInput(
                title = "ab",
                description = "Valid description text",
                price = 10.0,
                priceType = PriceType.FIXED,
                locationName = "Downtown",
                attributes = emptyMap(),
                tags = emptyList()
            )
        }
    }

    @Test
    fun haversineAndDistanceFormatting_computeExpectedDistances() {
        val zeroKm = haversineDistanceKm(37.7749, -122.4194, 37.7749, -122.4194)
        assertEquals(0.0, zeroKm, 0.001)
        assertEquals("Nearby (<0.2 mi)", formatDistanceMiles(0.1))

        val approxKm = haversineDistanceKm(37.7749, -122.4194, 37.8049, -122.4194)
        assertTrue(approxKm in 3.0..3.6)
        assertEquals("2.1 mi away", formatDistanceMiles(approxKm))
    }

    @Test
    fun formatLastSeen_handlesOnlineMinutesHoursDays() {
        val now = 1_700_000_000_000L
        assertEquals("Online now", formatLastSeen(Timestamp((now - 30_000L) / 1000L, 0), now))
        assertEquals("Last seen 15m ago", formatLastSeen(Timestamp((now - 15 * 60_000L) / 1000L, 0), now))
        assertEquals("Last seen 4h ago", formatLastSeen(Timestamp((now - 4 * 3_600_000L) / 1000L, 0), now))
        assertEquals("Last seen 3d ago", formatLastSeen(Timestamp((now - 3 * 86_400_000L) / 1000L, 0), now))
    }

    @Test
    fun formatPresenceStatus_showsOnlineOfflineAndHiddenStates() {
        val now = 1_700_000_000_000L
        val online = com.example.model.formatPresenceStatus(Timestamp((now - 60_000L) / 1000L, 0), true, now)
        assertEquals(com.example.model.PresenceState.ONLINE, online.state)
        assertEquals("Online now", online.label)

        val recent = com.example.model.formatPresenceStatus(Timestamp((now - 15 * 60_000L) / 1000L, 0), true, now)
        assertEquals(com.example.model.PresenceState.OFFLINE, recent.state)
        assertEquals("Offline · Last seen 15m ago", recent.label)

        val old = com.example.model.formatPresenceStatus(Timestamp((now - 40L * 86_400_000L) / 1000L, 0), true, now)
        assertEquals(com.example.model.PresenceState.OFFLINE, old.state)
        assertEquals("Offline · Over 30d ago", old.label)

        val missing = com.example.model.formatPresenceStatus(null, true, now)
        assertEquals(com.example.model.PresenceState.OFFLINE, missing.state)
        assertEquals("Offline", missing.label)

        val hidden = com.example.model.formatPresenceStatus(Timestamp(now / 1000L, 0), false, now)
        assertEquals(com.example.model.PresenceState.HIDDEN, hidden.state)
        assertEquals("Active status hidden", hidden.label)
    }

    @Test
    fun businessRegistrationHelper_validatesYearAndCountryHints() {
        assertTrue(com.example.model.BusinessRegistrationHelper.isValidEstablishedYear("", 2026))
        assertTrue(com.example.model.BusinessRegistrationHelper.isValidEstablishedYear("2018", 2026))
        assertFalse(com.example.model.BusinessRegistrationHelper.isValidEstablishedYear("1799", 2026))
        assertFalse(com.example.model.BusinessRegistrationHelper.isValidEstablishedYear("2030", 2026))
        assertFalse(com.example.model.BusinessRegistrationHelper.isValidEstablishedYear("18", 2026))
        assertTrue(com.example.model.BusinessRegistrationHelper.registrationHintForCountry("DE").contains("Handelsregister"))
        assertTrue(com.example.model.BusinessRegistrationHelper.registrationHintForCountry("GB").contains("Companies House"))
        assertTrue(com.example.model.BusinessRegistrationHelper.registrationHintForCountry("US").contains("EIN"))
        assertTrue(com.example.model.BusinessRegistrationHelper.registrationHintForCountry("MY").contains("SSM"))

        val page = BusinessPage(
            id = "b1",
            ownerId = "u1",
            businessName = "Test Studio",
            yearEstablished = "2018",
            registrationNumber = "HRB 999",
            businessAddress = "42 Main St"
        )
        assertEquals("Est. 2018", page.establishedLabel)
        assertTrue(page.hasRegistrationDetails)
        assertEquals("42 Main St", page.displayPickupAddress)
    }

    @Test
    fun promotionTier_exposesOneTimePricing() {
        assertEquals(0.0, PromotionTier.NONE.oneTimePriceUsd, 0.001)
        assertEquals("Free", PromotionTier.NONE.oneTimePriceLabel)
        assertEquals(4.99, PromotionTier.SPOTLIGHT.oneTimePriceUsd, 0.001)
        assertEquals("$4.99 once", PromotionTier.SPOTLIGHT.oneTimePriceLabel)
        assertEquals(9.99, PromotionTier.FEATURED_TOP.oneTimePriceUsd, 0.001)
        assertEquals("$9.99 once", PromotionTier.FEATURED_TOP.oneTimePriceLabel)
    }

    @Test
    fun viewModel_endToEndMarketplaceFlows_workReliably() = runTest(testDispatcher) {
        val repo = FakeMarketplaceDataSource()
        val vm = MarketplaceViewModel(repo, "local_member", "Local Neighbor", computeDispatcher = testDispatcher, searchDebounceMs = 0L)

        // Keep active collectors running so StateFlows evaluate immediately
        val collectors = listOf(
            backgroundScope.launch { vm.filteredListingsState.collect {} },
            backgroundScope.launch { vm.myListingsState.collect {} },
            backgroundScope.launch { vm.savedListingsState.collect {} },
            backgroundScope.launch { vm.mySellerProfile.collect {} },
            backgroundScope.launch { vm.myBusinessPage.collect {} },
            backgroundScope.launch { vm.viewedProfileReviewsState.collect {} },
            backgroundScope.launch { vm.conversationsState.collect {} },
            backgroundScope.launch { vm.activeConversationState.collect {} },
            backgroundScope.launch { vm.activeMessagesState.collect {} },
            backgroundScope.launch { vm.verificationRequestsState.collect {} },
            backgroundScope.launch { vm.checkoutReceiptsState.collect {} },
            backgroundScope.launch { vm.escrowOrdersState.collect {} },
            backgroundScope.launch { vm.blockedUsersState.collect {} }
        )

        // 1. Seed starter catalog & search/category filtering
        vm.seedStarterCatalog()
        val initialFeed = (vm.filteredListingsState.value as UiState.Success).data
        assertEquals(3, initialFeed.size)

        vm.updateSearchQuery("Oak")
        val searched = (vm.filteredListingsState.value as UiState.Success).data
        assertEquals(1, searched.size)
        assertEquals("Oak Desk", searched.first().title)

        vm.clearAllFilters()
        assertEquals(3, (vm.filteredListingsState.value as UiState.Success).data.size)

        // 2. GPS nearby sort + distance radius filter
        vm.setGpsLocation(37.7749, -122.4194, "Downtown")
        val nearestSorted = (vm.filteredListingsState.value as UiState.Success).data
        assertEquals(SortOption.NEAREST_GPS, vm.filterState.value.sortOption)
        assertEquals("Oak Desk", nearestSorted.first().title)

        vm.updateFilterOptions(null, false, false, SortOption.NEAREST_GPS, maxDistanceKm = 5.0)
        val within5km = (vm.filteredListingsState.value as UiState.Success).data
        assertEquals(2, within5km.size) // excludes 25km far listing
        vm.clearGpsLocation()
        assertEquals(3, (vm.filteredListingsState.value as UiState.Success).data.size)

        // 3. Create listing with Plan Credit & One-Time Paid Premium
        val startingCredits = vm.mySellerProfile.value?.promoCredits ?: 0L
        assertEquals(3L, startingCredits)

        var createdCreditId = ""
        vm.createListing(
            title = "Brass Kettle",
            description = "Clean kettle ready for pickup",
            category = ListingCategory.PRODUCTS,
            price = 40.0,
            priceType = PriceType.FIXED,
            locationName = "Downtown",
            attributes = mapOf("condition" to "Good"),
            tags = listOf("kitchen"),
            promotionTier = PromotionTier.SPOTLIGHT,
            payOneTime = false,
            latitude = 37.775,
            longitude = -122.419
        ) { createdCreditId = it }

        assertTrue(createdCreditId.isNotBlank())
        assertEquals(2L, vm.mySellerProfile.value?.promoCredits)
        val creditListing = (vm.myListingsState.value as UiState.Success).data.first { it.id == createdCreditId }
        assertEquals(PremiumPaymentMode.PLAN_CREDIT, creditListing.premiumPaymentModeEnum)

        var createdPaidId = ""
        vm.createListing(
            title = "Ceramic Vase",
            description = "Handcrafted local ceramic vase",
            category = ListingCategory.PRODUCTS,
            price = 75.0,
            priceType = PriceType.NEGOTIABLE,
            locationName = "Midtown",
            attributes = emptyMap(),
            tags = listOf("decor"),
            promotionTier = PromotionTier.FEATURED_TOP,
            payOneTime = true,
            latitude = 37.78,
            longitude = -122.41
        ) { createdPaidId = it }

        assertEquals(2L, vm.mySellerProfile.value?.promoCredits) // untouched for one-time payment request
        val paidListing = (vm.myListingsState.value as UiState.Success).data.first { it.id == createdPaidId }
        assertEquals(PremiumPaymentMode.NONE, paidListing.premiumPaymentModeEnum)
        assertEquals(PromotionTier.NONE, paidListing.promotionTierEnum)
        assertFalse(paidListing.promoted)
        val pendingBoostReceipt = (vm.checkoutReceiptsState.value as UiState.Success).data.last()
        assertEquals("PENDING_PAYMENT_VERIFICATION", pendingBoostReceipt.status)

        // 4. Paid plan request logs pending billing intent without self-upgrading; Business page creation works
        vm.selectMonetizationPlan(MonetizationPlan.PRO_BUSINESS)
        assertEquals(MonetizationPlan.FREE, vm.mySellerProfile.value?.planEnum)
        assertEquals(2L, vm.mySellerProfile.value?.promoCredits)
        val pendingPlanReceipt = (vm.checkoutReceiptsState.value as UiState.Success).data.last()
        assertEquals("PENDING_PAYMENT_VERIFICATION", pendingPlanReceipt.status)

        vm.saveBusinessPage(
            businessName = "Craft Corner",
            tagline = "Local wood & ceramics",
            description = "Quality neighborhood goods",
            categoryFocus = ListingCategory.PRODUCTS,
            neighborhood = "Downtown",
            hoursText = "Mon-Sat 9-5",
            websiteOrHandle = "craftcorner.local",
            serviceTags = listOf("handmade"),
            active = true,
            latitude = 37.7749,
            longitude = -122.4194
        )
        assertEquals(AccountType.BUSINESS, vm.mySellerProfile.value?.accountTypeEnum)
        assertEquals("Craft Corner", vm.myBusinessPage.value?.businessName)

        // 5. Server-locked Verification Request (never self-verifies profile directly)
        vm.submitVerificationRequest(VerificationMethodOption.BUSINESS_REGISTRY, "HRB 991234", "DE")
        assertFalse(vm.mySellerProfile.value?.verified == true)
        val verReqs = (vm.verificationRequestsState.value as UiState.Success).data
        assertEquals(1, verReqs.size)
        assertEquals("PENDING_REVIEW", verReqs.first().status)

        // 6. Transaction-backed Reviews require RELEASED Safe-Meetup orders
        val externalListing = repo.observeActiveListings().first().first { it.sellerId == "other_seller" }
        var orderId1 = ""
        vm.createEscrowOrder(externalListing, "Downtown Police Lobby") { orderId1 = it }
        assertTrue(orderId1.isNotBlank())

        // Cannot skip DELIVERED_CONFIRMED -> RELEASED
        val earlyOrder = (vm.escrowOrdersState.value as UiState.Success).data.first { it.id == orderId1 }
        vm.advanceEscrowOrder(earlyOrder, EscrowStatus.RELEASED)
        assertEquals(EscrowStatus.ESCROW_HELD, (vm.escrowOrdersState.value as UiState.Success).data.first { it.id == orderId1 }.statusEnum)

        // Cannot submit review before order reaches RELEASED
        vm.loadSellerAndBusiness("other_seller", null)
        vm.submitProfileReview("other_seller", orderId1, 5, ReviewSentiment.POSITIVE, "Too early review")
        assertEquals(0, (vm.viewedProfileReviewsState.value as UiState.Success).data.size)

        // Advance sequentially: ESCROW_HELD -> MEETUP_SCHEDULED -> DELIVERED_CONFIRMED -> RELEASED
        vm.advanceEscrowOrder(earlyOrder, EscrowStatus.MEETUP_SCHEDULED)
        val scheduledOrder = (vm.escrowOrdersState.value as UiState.Success).data.first { it.id == orderId1 }
        repo.forceOrderStatusForTest(scheduledOrder.id, EscrowStatus.DELIVERED_CONFIRMED)
        val deliveredOrder = (vm.escrowOrdersState.value as UiState.Success).data.first { it.id == orderId1 }
        vm.advanceEscrowOrder(deliveredOrder, EscrowStatus.RELEASED)
        assertEquals(EscrowStatus.RELEASED, (vm.escrowOrdersState.value as UiState.Success).data.first { it.id == orderId1 }.statusEnum)

        vm.submitProfileReview("other_seller", orderId1, 5, ReviewSentiment.POSITIVE, "Prompt meetup and great item!")
        // Second review on same order is blocked; a second completed order enables a second review
        vm.submitProfileReview("other_seller", orderId1, 1, ReviewSentiment.NEGATIVE, "Duplicate order review!")
        var orderId2 = ""
        vm.createEscrowOrder(externalListing, "Downtown Police Lobby") { orderId2 = it }
        repo.forceOrderStatusForTest(orderId2, EscrowStatus.DELIVERED_CONFIRMED)
        vm.advanceEscrowOrder(
            (vm.escrowOrdersState.value as UiState.Success).data.first { it.id == orderId2 },
            EscrowStatus.RELEASED
        )
        vm.submitProfileReview("other_seller", orderId2, 2, ReviewSentiment.NEGATIVE, "Was late to pickup window.")

        val reviews = (vm.viewedProfileReviewsState.value as UiState.Success).data
        assertEquals(2, reviews.size)

        // 7. Bookmarks & Messaging & Sold/Delete
        vm.toggleSaveListing(externalListing)
        assertTrue(externalListing.id in vm.savedListingIds.value)

        var convId = ""
        vm.startInquiry(externalListing, "Still available?", 100.0) { convId = it }
        assertTrue(convId.isNotBlank())
        vm.setActiveConversation(convId)
        val activeConv = (vm.activeConversationState.value as UiState.Success).data
        assertNotNull(activeConv)
        assertEquals(convId, activeConv?.id)
        val conv = (vm.conversationsState.value as UiState.Success).data.first { it.id == convId }
        vm.sendMessage(conv, "Can pick up at 5pm", null)
        assertEquals(2, (vm.activeMessagesState.value as UiState.Success).data.size)
        assertEquals(
            "Can pick up at 5pm",
            (vm.activeConversationState.value as UiState.Success).data?.lastMessageText
        )

        vm.markListingSold(createdCreditId)
        assertEquals(
            ListingStatus.SOLD,
            (vm.myListingsState.value as UiState.Success).data.first { it.id == createdCreditId }.statusEnum
        )
        vm.deleteListing(createdPaidId)
        assertNull((vm.myListingsState.value as UiState.Success).data.firstOrNull { it.id == createdPaidId })

        collectors.forEach { it.cancel() }
    }

    @Test
    fun viewModel_isBusy_recoversToFalseOnFailureAndException() = runTest(testDispatcher) {
        val repo = FakeMarketplaceDataSource().apply {
            throwOnCreateListing = true
            failStartInquiry = true
            throwOnReview = true
        }
        val vm = MarketplaceViewModel(repo, "local_member", "Local Neighbor", computeDispatcher = testDispatcher, searchDebounceMs = 0L)

        vm.createListing(
            title = "Test Item",
            description = "Valid description",
            category = ListingCategory.PRODUCTS,
            price = 25.0,
            priceType = PriceType.FIXED,
            locationName = "Downtown",
            attributes = emptyMap(),
            tags = emptyList(),
            promotionTier = PromotionTier.NONE
        ) {}
        assertFalse(vm.isBusy.value)

        val listing = Listing(id = "ext_1", sellerId = "other_seller", title = "Oak Desk")
        vm.startInquiry(listing, "Interested", null) {}
        assertFalse(vm.isBusy.value)
        assertEquals("Inquiry blocked", vm.statusBanner.value)

        vm.submitProfileReview("other_seller", "ord_test", 5, ReviewSentiment.POSITIVE, "Nice")
        assertFalse(vm.isBusy.value)
    }

    @Test
    fun locationPrivacyHelper_roundsToTwoDecimalsForNeighborhoodPrivacy() {
        val obfuscated = LocationPrivacyHelper.obfuscateToNeighborhood(52.538842, 13.424417)!!
        assertEquals(52.54, obfuscated.first, 0.0001)
        assertEquals(13.42, obfuscated.second, 0.0001)
        assertNull(LocationPrivacyHelper.obfuscateToNeighborhood(95.0, 10.0))
        assertNull(LocationPrivacyHelper.obfuscateToNeighborhood(10.0, 185.0))
        assertNull(LocationPrivacyHelper.roundCoordinate(Double.NaN))
        assertNull(LocationPrivacyHelper.roundCoordinate(Double.POSITIVE_INFINITY))
    }

    @Test
    fun viewModel_clearActiveConversation_onlyClearsMatchingId() = runTest(testDispatcher) {
        val repo = FakeMarketplaceDataSource()
        val vm = MarketplaceViewModel(repo, "local_member", "Local Neighbor", computeDispatcher = testDispatcher, searchDebounceMs = 0L)
        val convCollector = backgroundScope.launch { vm.activeConversationState.collect {} }

        val listing1 = Listing(id = "ext_1", sellerId = "other_seller", sellerName = "Other Neighbor", title = "Oak Desk")
        val listing2 = Listing(id = "ext_2", sellerId = "other_seller", sellerName = "Other Neighbor", title = "Bike Repair")
        var convId1 = ""
        var convId2 = ""
        vm.startInquiry(listing1, "First?", null) { convId1 = it }
        vm.startInquiry(listing2, "Second?", null) { convId2 = it }

        vm.setActiveConversation(convId2)
        assertEquals(convId2, (vm.activeConversationState.value as UiState.Success).data?.id)

        vm.clearActiveConversation(convId1)
        assertEquals(convId2, (vm.activeConversationState.value as UiState.Success).data?.id)

        vm.clearActiveConversation(convId2)
        assertNull((vm.activeConversationState.value as UiState.Success).data)
        convCollector.cancel()
    }

    @Test
    fun viewModel_sendMessage_invokesOnSuccessOnlyWhenSendSucceeds() = runTest(testDispatcher) {
        val repo = FakeMarketplaceDataSource()
        val vm = MarketplaceViewModel(repo, "local_member", "Local Neighbor", computeDispatcher = testDispatcher, searchDebounceMs = 0L)
        val conv = Conversation(id = "c1", listingId = "ext_1", sellerId = "other_seller", buyerId = "local_member")

        repo.failSendMessage = true
        var callbackCalls = 0
        vm.sendMessage(conv, "Hello", null) { callbackCalls++ }
        assertEquals(0, callbackCalls)
        assertEquals("Send failed", vm.statusBanner.value)

        repo.failSendMessage = false
        vm.sendMessage(conv, "Hello again", 95.0) { callbackCalls++ }
        assertEquals(1, callbackCalls)
    }

    @Test
    fun viewModel_regionalFiltering_filtersByCountryStateCityAndLocality() = runTest(testDispatcher) {
        val repo = FakeMarketplaceDataSource()
        val vm = MarketplaceViewModel(repo, "local_member", "Local Neighbor", computeDispatcher = testDispatcher, searchDebounceMs = 0L)
        val collector = backgroundScope.launch { vm.filteredListingsState.collect {} }

        var deId = ""
        vm.createListing(
            title = "Berlin Espresso Bar",
            description = "Pro coffee grinder in Mitte",
            category = ListingCategory.PRODUCTS,
            price = 220.0,
            priceType = PriceType.FIXED,
            locationName = "Mitte, Berlin",
            attributes = emptyMap(),
            tags = listOf("coffee"),
            promotionTier = PromotionTier.NONE,
            countryCode = "DE",
            countryName = "Germany",
            state = "Berlin",
            city = "Berlin",
            locality = "Mitte",
            currencyCode = "EUR"
        ) { deId = it }

        var myId = ""
        vm.createListing(
            title = "KL Ceramic Desk",
            description = "Handcrafted desk in Bangsar",
            category = ListingCategory.PRODUCTS,
            price = 680.0,
            priceType = PriceType.FIXED,
            locationName = "Bangsar, Kuala Lumpur",
            attributes = emptyMap(),
            tags = listOf("desk"),
            promotionTier = PromotionTier.NONE,
            countryCode = "MY",
            countryName = "Malaysia",
            state = "Kuala Lumpur",
            city = "Kuala Lumpur",
            locality = "Bangsar",
            currencyCode = "MYR"
        ) { myId = it }

        vm.selectCountry("DE")
        val deFeed = (vm.filteredListingsState.value as UiState.Success).data
        assertEquals(listOf(deId), deFeed.map { it.id })

        vm.selectCountry("MY")
        vm.selectState("Kuala Lumpur")
        vm.selectCity("Kuala Lumpur")
        vm.selectLocality("Bangsar")
        val myFeed = (vm.filteredListingsState.value as UiState.Success).data
        assertEquals(listOf(myId), myFeed.map { it.id })

        vm.clearLocationFilter()
        val allFeed = (vm.filteredListingsState.value as UiState.Success).data
        assertEquals(5, allFeed.size)
        collector.cancel()
    }

    @Test
    fun marketplaceRegions_coverAllStatesCitiesVillagesAndCurrencyInference() {
        assertEquals(16, MarketplaceRegions.statesFor("DE").size)
        assertEquals(4, MarketplaceRegions.statesFor("GB").size)
        assertEquals(16, MarketplaceRegions.statesFor("MY").size)
        assertEquals(21, MarketplaceRegions.statesFor("SE").size)
        assertEquals(15, MarketplaceRegions.statesFor("NO").size)
        assertEquals(12, MarketplaceRegions.statesFor("FI").size)

        // Spot-check village/locality coverage across featured countries
        assertTrue(
            MarketplaceRegions.localitiesFor("DE", "Bavaria", "Garmisch-Partenkirchen")
                .any { it.contains("Mittenwald") }
        )
        assertTrue(
            MarketplaceRegions.localitiesFor("MY", "Selangor", "Kuala Selangor & Sekinchan")
                .any { it.contains("Sekinchan") }
        )
        assertTrue(
            MarketplaceRegions.localitiesFor("NO", "Vestland", "Voss & Sognefjord Villages")
                .any { it.contains("Flåm") }
        )
        assertTrue(
            MarketplaceRegions.localitiesFor("SE", "Norrbotten", "Luleå & Lapland Villages")
                .any { it.contains("Abisko") }
        )
        assertTrue(
            MarketplaceRegions.localitiesFor("FI", "Uusimaa", "Porvoo & Fiskars Villages")
                .any { it.contains("Fiskars") }
        )
        assertTrue(
            MarketplaceRegions.localitiesFor("GB", "Scotland", "Inverness & Highlands")
                .any { it.contains("Portree") }
        )

        // Currency inference for chat offers
        assertEquals("EUR", MarketplaceRegions.inferCurrencyCode(null, "€420", null))
        assertEquals("GBP", MarketplaceRegions.inferCurrencyCode(null, "£190 OBO", null))
        assertEquals("MYR", MarketplaceRegions.inferCurrencyCode(null, "RM 650", null))
        assertEquals("NOK", MarketplaceRegions.inferCurrencyCode(null, "950 kr", "NO"))
        assertEquals("MYR", MarketplaceRegions.inferCurrencyCode("myr", "$10", "US"))
    }

    @Test
    fun marketplaceCategories_haveZeroDuplicates_andRespectFirestoreLimits() {
        val topCategories = MarketplaceCategories.categories
        assertEquals(12, topCategories.size)
        assertEquals(
            listOf(
                "Autos",
                "Property",
                "Electronics",
                "Home & Personal Items",
                "Leisure / Sports / Hobbies",
                "Jobs & Services",
                "Business to Business",
                "Pets",
                "Travel",
                "Community",
                "Boats",
                "Everything Else"
            ),
            topCategories.map { it.name }
        )

        // Zero duplicate top-level IDs or names
        assertEquals(topCategories.size, topCategories.map { it.id.lowercase() }.distinct().size)
        assertEquals(topCategories.size, topCategories.map { it.name.lowercase() }.distinct().size)

        topCategories.forEach { l1 ->
            assertTrue("${l1.name} must have at least one Level 2 category", l1.level2.isNotEmpty())
            val l2Names = l1.level2.map { it.name.lowercase() }
            assertEquals("Duplicate L2 under ${l1.name}", l2Names.size, l2Names.distinct().size)

            l1.level2.forEach { l2 ->
                val l3Names = l2.level3.map { it.name.lowercase() }
                assertEquals(
                    "Duplicate L3 under ${l1.name} > ${l2.name}",
                    l3Names.size,
                    l3Names.distinct().size
                )

                l2.level3.forEach { l3 ->
                    val l4Names = l3.level4.map { it.lowercase() }
                    assertEquals(
                        "Duplicate L4 under ${l1.name} > ${l2.name} > ${l3.name}",
                        l4Names.size,
                        l4Names.distinct().size
                    )

                    val deepestSelection = CategorySelection(
                        level1 = l1.name,
                        level2 = l2.name,
                        level3 = l3.name,
                        level4 = l3.level4.firstOrNull().orEmpty()
                    )
                    val mergedAttrs = MarketplaceCategories.applyToAttributes(
                        attributes = mapOf("condition" to "Good", "brand" to "Original", "color" to "Black"),
                        selection = deepestSelection
                    )
                    assertTrue(mergedAttrs.size <= 10)
                    mergedAttrs.forEach { (k, v) ->
                        assertTrue("Key too long: $k", k.length in 1..40)
                        assertTrue("Value too long: $v", v.length in 1..100)
                    }
                }
            }
        }

        // Verify sanitization preserves all 4 category keys even if caller passes 20 extra attributes
        val crowdedAttributes = (1..20).associate { "extra_$it" to "val_$it" }
        val propertySelection = CategorySelection(
            level1 = "Property",
            level2 = "Properties for Sale",
            level3 = "Houses",
            level4 = "Terrace / Link House"
        )
        val mergedWithCrowded = MarketplaceCategories.applyToAttributes(crowdedAttributes, propertySelection)
        val sanitized = sanitizeListingInput(
            title = "Double Storey Terrace House",
            description = "Freehold corner unit near park and transit.",
            price = 680000.0,
            priceType = PriceType.NEGOTIABLE,
            locationName = "Subang Jaya",
            attributes = mergedWithCrowded,
            tags = listOf("house", "terrace")
        )
        assertEquals(MarketplaceCategories.MAX_LISTING_ATTRIBUTES, sanitized.attributes.size)
        assertEquals("Property", sanitized.attributes[MarketplaceCategories.ATTR_CAT_L1])
        assertEquals("Properties for Sale", sanitized.attributes[MarketplaceCategories.ATTR_CAT_L2])
        assertEquals("Houses", sanitized.attributes[MarketplaceCategories.ATTR_CAT_L3])
        assertEquals("Terrace / Link House", sanitized.attributes[MarketplaceCategories.ATTR_CAT_L4])

        val dummyListing = Listing(
            id = "prop_1",
            category = propertySelection.resolvedListingCategory.name,
            attributes = sanitized.attributes
        )
        assertEquals(ListingCategory.HOUSING, propertySelection.resolvedListingCategory)
        assertEquals(
            "Property › Properties for Sale › Houses › Terrace / Link House",
            dummyListing.categoryBreadcrumb
        )
        assertFalse(dummyListing.displayAttributes.keys.any { it in MarketplaceCategories.CATEGORY_ATTR_KEYS })

        // Verify exact spelling check & unique search hits
        val instrumentHits = MarketplaceCategories.searchPaths("Music Instruments")
        assertTrue(instrumentHits.any { it.level1 == "Leisure / Sports / Hobbies" && it.level2 == "Music Instruments" })
        val condoHits = MarketplaceCategories.searchPaths("Condominium")
        assertEquals(2, condoHits.count { it.level4 == "Condominium" }) // Properties for Sale + Properties for Rent
    }

    @Test
    fun viewModel_cascadingCategoryFiltering_filtersThroughAllFourLevels() = runTest(testDispatcher) {
        val repo = FakeMarketplaceDataSource()
        val vm = MarketplaceViewModel(repo, "local_member", "Local Neighbor", computeDispatcher = testDispatcher, searchDebounceMs = 0L)
        val collector = backgroundScope.launch { vm.filteredListingsState.collect {} }

        val terraceSel = CategorySelection(
            level1 = "Property",
            level2 = "Properties for Sale",
            level3 = "Houses",
            level4 = "Terrace / Link House"
        )
        val condoSel = CategorySelection(
            level1 = "Property",
            level2 = "Properties for Sale",
            level3 = "Apartments",
            level4 = "Condominium"
        )
        val sedanSel = CategorySelection(
            level1 = "Autos",
            level2 = "Cars",
            level3 = "Sedan"
        )

        var terraceId = ""
        vm.createListing(
            title = "Corner Link Home",
            description = "Bright 4-bedroom house with garden.",
            category = terraceSel.resolvedListingCategory,
            price = 520000.0,
            priceType = PriceType.NEGOTIABLE,
            locationName = "Petaling Jaya",
            attributes = MarketplaceCategories.applyToAttributes(mapOf("tenure" to "Freehold"), terraceSel),
            tags = emptyList(),
            promotionTier = PromotionTier.NONE
        ) { terraceId = it }

        var condoId = ""
        vm.createListing(
            title = "Skyline Condo",
            description = "High floor 2-bedroom unit near LRT.",
            category = condoSel.resolvedListingCategory,
            price = 410000.0,
            priceType = PriceType.FIXED,
            locationName = "Bangsar",
            attributes = MarketplaceCategories.applyToAttributes(emptyMap(), condoSel),
            tags = emptyList(),
            promotionTier = PromotionTier.NONE
        ) { condoId = it }

        var sedanId = ""
        vm.createListing(
            title = "City Hybrid Sedan",
            description = "Single owner, full service record.",
            category = sedanSel.resolvedListingCategory,
            price = 58000.0,
            priceType = PriceType.NEGOTIABLE,
            locationName = "Cheras",
            attributes = MarketplaceCategories.applyToAttributes(emptyMap(), sedanSel),
            tags = emptyList(),
            promotionTier = PromotionTier.NONE
        ) { sedanId = it }

        assertTrue(terraceId.isNotBlank() && condoId.isNotBlank() && sedanId.isNotBlank())

        // Filter L1 -> Property
        vm.selectCategoryL1("Property")
        var filtered = (vm.filteredListingsState.value as UiState.Success).data
        assertEquals(setOf(terraceId, condoId), filtered.map { it.id }.toSet())

        // Filter L2 -> Properties for Sale
        vm.selectCategoryL2("Properties for Sale")
        filtered = (vm.filteredListingsState.value as UiState.Success).data
        assertEquals(setOf(terraceId, condoId), filtered.map { it.id }.toSet())

        // Filter L3 -> Houses
        vm.selectCategoryL3("Houses")
        filtered = (vm.filteredListingsState.value as UiState.Success).data
        assertEquals(listOf(terraceId), filtered.map { it.id })

        // Filter L4 -> Terrace / Link House
        vm.selectCategoryL4("Terrace / Link House")
        filtered = (vm.filteredListingsState.value as UiState.Success).data
        assertEquals(listOf(terraceId), filtered.map { it.id })

        // Jump via selectCategoryPath to Autos > Cars > Sedan
        vm.selectCategoryPath("Autos", "Cars", "Sedan", null)
        filtered = (vm.filteredListingsState.value as UiState.Success).data
        assertEquals(listOf(sedanId), filtered.map { it.id })
        assertEquals(ListingCategory.VEHICLES, vm.filterState.value.selectedCategory)

        // Clear category hierarchy & search by Level 4 breadcrumb keyword ("Terrace")
        vm.clearCategoryHierarchy()
        vm.updateSearchQuery("Terrace")
        filtered = (vm.filteredListingsState.value as UiState.Success).data
        assertEquals(listOf(terraceId), filtered.map { it.id })

        collector.cancel()
    }

    @Test
    fun scamSafetyDetector_catchesObfuscatedContactAndLinks() {
        val spacedChat = "Msg me on w h a t s a p p +49 170 5550199"
        val telegramChat = "Add me on t e l e g r a m for escrow link bit . ly / pay99"
        val cleanChat = "Can we meet tomorrow at 3pm near Alexanderplatz Police Station?"

        assertTrue(ScamSafetyDetector.detectWarnings(spacedChat).isNotEmpty())
        assertTrue(ScamSafetyDetector.detectWarnings(telegramChat).isNotEmpty())
        assertTrue(ScamSafetyDetector.detectWarnings(cleanChat).isEmpty())
    }

    @Test
    fun categoryInspectionChecklist_returnsSpecificGuidancePerCategory() {
        val electronics = CategoryInspectionChecklist.checklistFor(ListingCategory.PRODUCTS, "Electronics")
        val vehicles = CategoryInspectionChecklist.checklistFor(ListingCategory.VEHICLES, "Autos")
        val housing = CategoryInspectionChecklist.checklistFor(ListingCategory.HOUSING, "Property")

        assertTrue(electronics.any { it.contains("IMEI") || it.contains("battery") })
        assertTrue(vehicles.any { it.contains("VIN") })
        assertTrue(housing.any { it.contains("landlord") || it.contains("property") })
    }

    @Test
    fun viewModel_paginationAndReservedVisibility_loadsMoreListingsAndShowsReserved() = runTest(testDispatcher) {
        val repo = FakeMarketplaceDataSource().apply {
            addBulkListingsForTest(count = 28)
        }
        val vm = MarketplaceViewModel(repo, "local_member", "Local Neighbor", computeDispatcher = testDispatcher, searchDebounceMs = 0L)
        val collector = backgroundScope.launch { vm.filteredListingsState.collect {} }
        val moreCollector = backgroundScope.launch { vm.hasMoreListings.collect {} }

        val firstPage = (vm.filteredListingsState.value as UiState.Success).data
        assertEquals(25, firstPage.size)
        assertTrue(vm.hasMoreListings.value)

        vm.loadMoreListings()
        val secondPage = (vm.filteredListingsState.value as UiState.Success).data
        assertEquals(32, secondPage.size) // 3 initial + 28 bulk + 1 reserved = 32
        assertTrue(secondPage.any { it.statusEnum == ListingStatus.RESERVED })
        assertFalse(vm.hasMoreListings.value)

        collector.cancel()
        moreCollector.cancel()
    }

    @Test
    fun locationHelper_formatApproximateCoordsHint_neverExposesExactDecimals() {
        val hint = LocationHelper.formatApproximateCoordsHint(52.538842, 13.424417)
        assertTrue(hint.contains("52.54"))
        assertTrue(hint.contains("13.42"))
        assertFalse(hint.contains("52.538"))
        assertFalse(hint.contains("13.424"))
    }

    @Test
    fun viewModel_setGpsLocation_sanitizesRawCoordinateLabels_andDeleteAccountResetsState() = runTest(testDispatcher) {
        val repo = FakeMarketplaceDataSource()
        val vm = MarketplaceViewModel(repo, "local_member", "Local Neighbor", computeDispatcher = testDispatcher, searchDebounceMs = 0L)

        vm.setGpsLocation(52.538842, 13.424417, "GPS (52.539, 13.424)")
        assertEquals("Nearby area (~1.1 km)", vm.filterState.value.gpsLocationLabel)

        vm.setGpsLocation(52.538842, 13.424417, "Kreuzberg, Berlin")
        assertEquals("Kreuzberg, Berlin", vm.filterState.value.gpsLocationLabel)

        var deletedCallback = 0
        vm.deleteAccountAndData(isCloudAccount = false, onSuccess = { deletedCallback++ })
        assertTrue(repo.deleteMyAccountCalled)
        assertEquals(1, deletedCallback)
        assertFalse(vm.isBusy.value)
        assertNotNull(vm.statusBanner.value)
    }

    @Test
    fun comparablePriceCalculator_enforcesMinimumFiveComparablesAndNonGuaranteeDisclaimer() {
        val samplePrices = listOf(100.0, 120.0, 150.0, 200.0)
        val tooFew = samplePrices.mapIndexed { idx, p ->
            Listing(
                id = "c_$idx",
                category = ListingCategory.PRODUCTS.name,
                currencyCode = "USD",
                price = p,
                priceType = PriceType.FIXED.name,
                status = ListingStatus.ACTIVE.name
            )
        }
        val insufficient = ComparablePriceCalculator.calculate(
            allListings = tooFew,
            category = ListingCategory.PRODUCTS,
            currencyCode = "USD"
        )
        assertFalse(insufficient.isReliable)
        assertEquals(4, insufficient.sampleCount)
        assertNull(insufficient.lowPrice)
        assertNull(insufficient.medianPrice)
        assertNull(insufficient.highPrice)
        assertTrue(insufficient.disclaimer.contains("not enough comparable", ignoreCase = true))

        val enoughListings = tooFew + listOf(
            Listing(
                id = "c_5",
                category = ListingCategory.PRODUCTS.name,
                currencyCode = "USD",
                price = 250.0,
                priceType = PriceType.FIXED.name,
                status = ListingStatus.ACTIVE.name
            ),
            Listing(
                id = "c_free_ignored",
                category = ListingCategory.PRODUCTS.name,
                currencyCode = "USD",
                price = 0.0,
                priceType = PriceType.FREE.name,
                status = ListingStatus.ACTIVE.name
            ),
            Listing(
                id = "c_self_excluded",
                category = ListingCategory.PRODUCTS.name,
                currencyCode = "USD",
                price = 9999.0,
                priceType = PriceType.FIXED.name,
                status = ListingStatus.ACTIVE.name
            )
        )
        val reliable = ComparablePriceCalculator.calculate(
            allListings = enoughListings,
            category = ListingCategory.PRODUCTS,
            currencyCode = "USD",
            excludeListingId = "c_self_excluded"
        )
        assertTrue(reliable.isReliable)
        assertEquals(5, reliable.sampleCount)
        assertEquals(120.0, reliable.lowPrice!!, 0.01)
        assertEquals(150.0, reliable.medianPrice!!, 0.01)
        assertEquals(200.0, reliable.highPrice!!, 0.01)
        assertTrue(reliable.disclaimer.contains("not a guaranteed", ignoreCase = true))
    }

    @Test
    fun photoQualityAnalyzer_computesSharpnessBrightnessDHashAndDuplicates() {
        val w = 160
        val h = 160
        val blurryLuma = FloatArray(w * h) { 110f }
        assertTrue(PhotoQualityAnalyzer.computeLaplacianSharpness(blurryLuma, w, h) < 1.0)

        val sharpLuma = FloatArray(w * h) { idx ->
            val x = idx % w
            val y = idx / w
            if ((x / 4 + y / 4) % 2 == 0) 20f else 220f
        }
        assertTrue(PhotoQualityAnalyzer.computeLaplacianSharpness(sharpLuma, w, h) > 25.0)
        assertEquals(120.0, PhotoQualityAnalyzer.computeMeanBrightness(sharpLuma), 2.0)

        val grayGradientA = FloatArray(72) { idx -> ((idx % 9) * 28).toFloat() }
        val grayGradientB = FloatArray(72) { idx -> (255 - (idx % 9) * 28).toFloat() }
        val dHashA = PhotoQualityAnalyzer.computeDHash(grayGradientA)
        val dHashB = PhotoQualityAnalyzer.computeDHash(grayGradientB)
        assertEquals(0, PhotoQualityAnalyzer.hammingDistance(dHashA, dHashA))
        assertTrue(PhotoQualityAnalyzer.hammingDistance(dHashA, dHashB) > 0)

        val blurryReport = PhotoQualityAnalyzer.evaluateMetricsForSlot(
            slotIndex = 0,
            width = 180,
            height = 140,
            sharpnessScore = 8.0,
            meanBrightness = 25.0,
            sha256 = "abc",
            dHash = 123L,
            seenDraftSha256s = mapOf("abc" to 1),
            seenDraftDHashes = emptyList(),
            existingCatalogSha256s = emptySet(),
            existingCatalogDHashes = emptyList()
        )
        assertTrue(blurryReport.isBlurry)
        assertTrue(blurryReport.isDuplicate)
        assertTrue(blurryReport.issues.any { it.code == "LOW_RESOLUTION" })
        assertTrue(blurryReport.issues.any { it.code == "LOW_LIGHT" })

        val cleanReport = PhotoQualityAnalyzer.evaluateMetricsForSlot(
            slotIndex = 0,
            width = 1200,
            height = 900,
            sharpnessScore = 140.0,
            meanBrightness = 128.0,
            sha256 = "unique",
            dHash = 999L,
            seenDraftSha256s = emptyMap(),
            seenDraftDHashes = emptyList(),
            existingCatalogSha256s = emptySet(),
            existingCatalogDHashes = emptyList()
        )
        assertFalse(cleanReport.hasIssues)
    }

    @Test
    fun tradePostAiService_offlineModeration_queuesHighRiskPendingWithoutAutoBan() {
        val suspicious = TradePostAiService.evaluatePublishModerationOffline(
            title = "iPhone 15 Pro wire transfer only",
            description = "Message me on w h a t s a p p and pay gift card bit.ly/fastpay",
            price = 250.0,
            existingListings = emptyList(),
            editingListingId = null
        )
        assertEquals(ModerationRiskLevel.HIGH_RISK, suspicious.riskLevel)
        assertEquals(ListingStatus.PENDING, suspicious.recommendedStatus)
        assertTrue(suspicious.requiresHumanReview)
        assertTrue(suspicious.reasons.isNotEmpty())

        val safe = TradePostAiService.evaluatePublishModerationOffline(
            title = "Solid Pine Bookshelf",
            description = "Clean 4-shelf wooden bookcase, ready for daytime lobby pickup.",
            price = 65.0,
            existingListings = emptyList(),
            editingListingId = null
        )
        assertEquals(ModerationRiskLevel.SAFE, safe.riskLevel)
        assertEquals(ListingStatus.ACTIVE, safe.recommendedStatus)
        assertFalse(safe.requiresHumanReview)
    }

    @Test
    fun viewModel_moderatedPendingAutoReport_andSingleReviewReply_workCorrectly() = runTest(testDispatcher) {
        val repo = FakeMarketplaceDataSource()
        val vm = MarketplaceViewModel(repo, "local_member", "Local Neighbor", computeDispatcher = testDispatcher, searchDebounceMs = 0L)
        val myAdsCollector = backgroundScope.launch { vm.myListingsState.collect {} }
        val reviewsCollector = backgroundScope.launch { vm.myProfileReviewsState.collect {} }

        var pendingId = ""
        vm.createListing(
            title = "Flagged Item",
            description = "Testing automatic moderation queue",
            category = ListingCategory.PRODUCTS,
            price = 100.0,
            priceType = PriceType.FIXED,
            locationName = "Downtown",
            attributes = emptyMap(),
            tags = emptyList(),
            promotionTier = PromotionTier.NONE,
            initialStatus = ListingStatus.PENDING,
            moderationFlagDetails = "Off-platform link detected",
            moderationReportReason = ReportReason.MISLEADING
        ) { pendingId = it }

        val created = (vm.myListingsState.value as UiState.Success).data.first { it.id == pendingId }
        assertEquals(ListingStatus.PENDING, created.statusEnum)
        assertEquals(1, repo.submittedSafetyReports.size)
        assertEquals("OPEN", repo.submittedSafetyReports.first().status)

        repo.addCompletedReviewForSelf(
            ProfileReview(
                id = "rev_1",
                targetUserId = "local_member",
                reviewerId = "buyer_1",
                reviewerName = "Buyer One",
                orderId = "ord_99",
                rating = 2,
                sentiment = ReviewSentiment.NEGATIVE.name,
                reasonTag = ReviewReasonTag.LATE_NO_SHOW.name,
                comment = "Arrived 20 minutes late to meetup."
            )
        )
        vm.replyToProfileReview("local_member", "rev_1", "Sorry about transit delay, thanks for meeting.")
        val firstRev = (vm.myProfileReviewsState.value as UiState.Success).data.first { it.id == "rev_1" }
        assertEquals("Sorry about transit delay, thanks for meeting.", firstRev.sellerReply)

        vm.replyToProfileReview("local_member", "rev_1", "Second attempt should fail")
        assertEquals("Seller reply already posted for this review", vm.statusBanner.value)

        myAdsCollector.cancel()
        reviewsCollector.cancel()
    }

    @Test
    fun viewModel_jumpToCategoryPath_preservesRegionGpsAndSort_whileClearingTransientFilters() = runTest(testDispatcher) {
        val repo = FakeMarketplaceDataSource()
        val vm = MarketplaceViewModel(repo, "local_member", "Local Neighbor", computeDispatcher = testDispatcher, searchDebounceMs = 0L)

        vm.selectCountry("DE")
        vm.selectCity("Berlin")
        vm.setGpsLocation(52.52, 13.405, "Mitte")
        vm.updateFilterOptions(
            maxPrice = 500.0,
            onlyBusinessSellers = true,
            onlySaved = true,
            sortOption = SortOption.PRICE_LOW,
            maxDistanceKm = 15.0,
            minPrice = 10.0,
            conditionFilter = "Good",
            postedWithin = com.example.ui.state.PostedWithin.LAST_24H
        )
        vm.updateSearchQuery("espresso")
        vm.toggleAttributeFilter("Brand", "Bosch")

        vm.jumpToCategoryPath("Property", "Properties for Sale", "Houses", "Terrace / Link House")

        val state = vm.filterState.value
        assertEquals("Property", state.selectedCategoryL1)
        assertEquals("Properties for Sale", state.selectedCategoryL2)
        assertEquals("Houses", state.selectedCategoryL3)
        assertEquals("Terrace / Link House", state.selectedCategoryL4)
        assertEquals("", state.query)
        assertTrue(state.attributeFilters.isEmpty())
        assertEquals(null, state.minPrice)
        assertEquals(null, state.maxPrice)
        assertEquals(false, state.onlySaved)
        assertEquals(false, state.onlyBusinessSellers)
        // Region, GPS, distance, and sort stay intact
        assertEquals("DE", state.selectedCountryCode)
        assertEquals("Berlin", state.selectedCity)
        assertEquals(52.52, state.userLatitude!!, 0.0001)
        assertEquals(13.405, state.userLongitude!!, 0.0001)
        assertEquals(15.0, state.maxDistanceKm!!, 0.0001)
        assertEquals(SortOption.PRICE_LOW, state.sortOption)
    }

    @Test
    fun aiCapabilitiesJsonParser_parsesDeepResearchPlanAndDeduplicatesSources() {
        val planRaw = """
            ```json
            {
              "researchObjective": "Compare commuter bike resale prices",
              "subQuestions": [
                "Average used Brompton resale price 2025",
                "Common frame wear checks on folding bikes",
                "Best safe exchange practices for high-value bikes",
                "Extra fourth question ignored"
              ]
            }
            ```
        """.trimIndent()
        val subQuestions = AiCapabilitiesJsonParser.parseSubQuestions(planRaw, "Fallback question")
        assertEquals(3, subQuestions.size)
        assertEquals("Average used Brompton resale price 2025", subQuestions.first())

        val fallback = AiCapabilitiesJsonParser.parseSubQuestions("not-json", "Original topic")
        assertEquals(listOf("Original topic"), fallback)

        val reportJson = """
            {
              "executiveSummary": "Resale values remain strong for well-maintained hinges.",
              "sections": [
                {
                  "heading": "Resale Benchmarks",
                  "summary": "6-speed models hold 65-75% value",
                  "details": "Clean listings sell fastest with service records.",
                  "confidenceNote": "High source agreement"
                }
              ],
              "keyTakeaways": ["Inspect rear triangle hinge", "Verify frame serial number"],
              "limitations": "Local inventory fluctuates seasonally.",
              "followUpQuestions": ["What serial ranges need recall checks?"]
            }
        """.trimIndent()
        val sources = listOf(
            GroundingSource("Bike Guide", "https://example.com/bike", isMaps = false),
            GroundingSource("Bike Guide Duplicate", "https://example.com/bike", isMaps = false),
            GroundingSource("Forum Thread", "https://example.com/forum", isMaps = false)
        )
        val report = AiCapabilitiesJsonParser.parseDeepResearchReport(
            rawJson = reportJson,
            topic = "Brompton resale",
            focusArea = DeepResearchFocus.MARKET_CONSUMER.label,
            investigatedSubQuestions = subQuestions,
            sources = sources
        )
        assertEquals("Resale values remain strong for well-maintained hinges.", report.executiveSummary)
        assertEquals(1, report.sections.size)
        assertEquals(2, report.keyTakeaways.size)
        assertEquals(2, report.sources.size)
    }

    @Test
    fun deepResearch_planGapAndMarkdownExportWorkCorrectly() {
        val planJson = """
            {
              "researchObjective": "Compare durability, battery replacement cost, and resale value.",
              "subQuestions": [
                "Angle 1",
                "Angle 2",
                "Angle 3",
                "Angle 4",
                "Angle 5",
                "Angle 6"
              ]
            }
        """.trimIndent()
        val deepPlan = AiCapabilitiesJsonParser.parseResearchPlan(
            rawJson = planJson,
            question = "Used e-scooter comparison",
            focus = DeepResearchFocus.MARKET_CONSUMER,
            depth = com.example.ai.DeepResearchDepth.DEEP
        )
        assertEquals(5, deepPlan.subQuestions.size)
        assertEquals("Compare durability, battery replacement cost, and resale value.", deepPlan.researchObjective)

        val stdPlan = AiCapabilitiesJsonParser.parseResearchPlan(
            rawJson = planJson,
            question = "Used e-scooter comparison",
            focus = DeepResearchFocus.MARKET_CONSUMER,
            depth = com.example.ai.DeepResearchDepth.STANDARD
        )
        assertEquals(3, stdPlan.subQuestions.size)

        val gapJson = """
            {
              "followUpSearchQueries": [
                "hi",
                "Battery cycle warranty terms in 2026",
                "Battery cycle warranty terms in 2026",
                "Average replacement motor price EUR",
                "Third query should be dropped"
              ]
            }
        """.trimIndent()
        val gaps = AiCapabilitiesJsonParser.parseGapFollowUpQuestions(gapJson, maxQueries = 2)
        assertEquals(
            listOf("Battery cycle warranty terms in 2026", "Average replacement motor price EUR"),
            gaps
        )

        val report = com.example.ai.DeepResearchReport(
            topic = "Used e-scooters",
            focusArea = "Market & Value",
            executiveSummary = "Focus on battery health cycles.",
            investigatedSubQuestions = listOf("Q1", "Q2"),
            sections = listOf(
                com.example.ai.ResearchReportSection("Battery", "Degrades after 500 cycles", "Check voltage sag.", "Strong consensus")
            ),
            keyTakeaways = listOf("Check charger wattage"),
            limitations = "Varies by climate.",
            followUpQuestions = emptyList(),
            sources = listOf(
                GroundingSource("Safe Source", "https://example.com/scooter", isMaps = false),
                GroundingSource("Bad Scheme", "javascript:alert(1)", isMaps = false)
            ),
            depthLabel = com.example.ai.DeepResearchDepth.DEEP.label,
            passesExecuted = 2
        )
        val md = report.toShareableMarkdown()
        assertTrue(md.contains("Deep (2-Pass) (2-pass)"))
        assertTrue(md.contains("[Safe Source](https://example.com/scooter)"))
        assertTrue(!md.contains("javascript:"))

        val vm = AiViewModel()
        vm.planDeepResearch("   ", DeepResearchFocus.GENERAL, com.example.ai.DeepResearchDepth.DEEP)
        assertTrue(vm.deepResearchPlanState.value is AiTaskState.Error)
        vm.cancelDeepResearch()
        assertEquals(AiTaskState.Idle, vm.deepResearchState.value)
    }

    @Test
    fun aiCapabilitiesJsonParser_clampsScoresAndParsesSortScoreDecision() {
        val raw = """
            {
              "overallDecision": "PASS",
              "primaryCategory": "Consumer Electronics",
              "score": 115,
              "confidenceScore": -4,
              "summary": "Listing satisfies all local pickup and pricing guidelines.",
              "ruleChecks": [
                {
                  "rule": "Clear asking price",
                  "status": "PASS",
                  "confidenceScore": 98,
                  "evidence": "States USD 185 firm"
                },
                {
                  "rule": "Unknown check",
                  "status": "WEIRD_VALUE",
                  "confidenceScore": 250,
                  "evidence": "Needs photo verification"
                }
              ],
              "sortedItems": [
                {
                  "itemLabel": "Sony WH-1000XM4",
                  "assignedCategory": "Audio & Headphones",
                  "score": 92,
                  "confidenceScore": 95,
                  "rationale": "Exact model and condition match"
                }
              ],
              "recommendations": ["Add serial sticker photo"]
            }
        """.trimIndent()

        val parsed = AiCapabilitiesJsonParser.parseSortScoreDecision(raw, SortScoreMode.CHECK_RULES)
        assertEquals("PASS", parsed.overallDecision)
        assertEquals(100, parsed.score)
        assertEquals(0, parsed.confidenceScore)
        assertEquals(2, parsed.ruleChecks.size)
        assertEquals("PASS", parsed.ruleChecks[0].status)
        assertEquals("UNCLEAR", parsed.ruleChecks[1].status)
        assertEquals(100, parsed.ruleChecks[1].confidenceScore)
        assertEquals(1, parsed.sortedItems.size)
        assertEquals("Audio & Headphones", parsed.sortedItems[0].assignedCategory)
        assertEquals(listOf("Add serial sticker photo"), parsed.recommendations)
    }

    @Test
    fun aiViewModel_newCapabilitiesValidateEmptyInputs() {
        val vm = AiViewModel()
        vm.runAutonomousDeepResearch("   ", DeepResearchFocus.GENERAL)
        assertEquals(
            AiTaskState.Error("Enter a complex question or topic to investigate."),
            vm.deepResearchState.value
        )

        vm.sendSearchAgentMessage("", SearchAgentMode.FACT_CHECK)
        assertEquals(
            AiTaskState.Error("Enter a current event, news topic, or claim to fact-check."),
            vm.searchAgentState.value
        )

        vm.runSortScoreDecide(SortScoreMode.GRADE_SUBMISSION, "  ", "Rubric", null)
        assertEquals(
            AiTaskState.Error("Enter text or attach a photo to evaluate."),
            vm.sortScoreDecideState.value
        )

        vm.estimateItemFairMarketPrice(
            title = "   ",
            description = "  ",
            category = ListingCategory.PRODUCTS,
            claimedCondition = "Good",
            locationLabel = "Downtown",
            countryName = "United States",
            currencyCode = "USD",
            currencySymbol = "$",
            photoBitmaps = emptyList()
        )
        assertEquals(
            AiTaskState.Error("Add a title, description, or photo to estimate a fair price."),
            vm.itemValuationState.value
        )
    }

    @Test
    fun aiCapabilitiesParser_parsesAndNormalizesItemValuationEstimate() {
        val fencedJson = """
            ```json
            {
              "identifiedItem": "Breville Bambino Plus Espresso Machine",
              "detectedCondition": "Like New",
              "quickSalePrice": 410.555,
              "fairMarketPrice": 350.0,
              "topConditionPrice": 330.0,
              "newRetailBenchmark": 499.95,
              "confidenceScore": 145,
              "conditionImpact": "Clean drip tray and intact steam wand boost local resale demand.",
              "pricingFactors": [
                "Includes original portafilter and tamper",
                "High neighborhood demand for compact espresso gear",
                "   "
              ],
              "marketSummary": "Fair local price sits between quick-sale and mint boxed listings."
            }
            ```
        """.trimIndent()

        val parsed = AiCapabilitiesJsonParser.parseItemValuationEstimate(
            rawJson = fencedJson,
            fallbackItemLabel = "Espresso Machine",
            currencyCode = "USD",
            currencySymbol = "$",
            sources = listOf(
                GroundingSource("Refurbished guide", "https://example.com/a", isMaps = false),
                GroundingSource("Duplicate", "https://example.com/a", isMaps = false),
                GroundingSource("Local resale tracker", "https://example.com/b", isMaps = false)
            )
        )

        assertEquals("Breville Bambino Plus Espresso Machine", parsed.identifiedItem)
        assertEquals("Like New", parsed.detectedCondition)
        assertEquals("USD", parsed.currencyCode)
        assertEquals("$", parsed.currencySymbol)
        // Normalizes ordering so quickSalePrice <= fairMarketPrice <= topConditionPrice
        assertEquals(350.0, parsed.fairMarketPrice, 0.001)
        assertEquals(350.0, parsed.quickSalePrice, 0.001)
        assertEquals(350.0, parsed.topConditionPrice, 0.001)
        assertEquals(499.95, parsed.newRetailBenchmark!!, 0.001)
        assertEquals(100, parsed.confidenceScore)
        assertEquals(2, parsed.pricingFactors.size)
        assertEquals(2, parsed.sources.size)

        val orderedJson = """
            {
              "identifiedItem": "",
              "detectedCondition": "",
              "quickSalePrice": 115.236,
              "fairMarketPrice": 140.0,
              "topConditionPrice": 165.4,
              "newRetailBenchmark": 0,
              "confidenceScore": 84,
              "conditionImpact": "Minor bezel scuff lowers top-end ask.",
              "pricingFactors": ["Working battery"],
              "marketSummary": "Competitive range for fast local pickup."
            }
        """.trimIndent()
        val ordered = AiCapabilitiesJsonParser.parseItemValuationEstimate(
            rawJson = orderedJson,
            fallbackItemLabel = "Oak Sideboard",
            currencyCode = "EUR",
            currencySymbol = "€"
        )
        assertEquals("Oak Sideboard", ordered.identifiedItem)
        assertEquals("Good", ordered.detectedCondition)
        assertEquals(115.24, ordered.quickSalePrice, 0.001)
        assertEquals(140.0, ordered.fairMarketPrice, 0.001)
        assertEquals(165.4, ordered.topConditionPrice, 0.001)
        assertNull(ordered.newRetailBenchmark)
        assertEquals(84, ordered.confidenceScore)
    }

    @Test
    fun carryabilityEstimator_estimatesTransportTiersAndDimensions() {
        val (sofaTier, sofaDims) = CarryabilityEstimator.estimate(
            category = ListingCategory.PRODUCTS,
            title = "Mid-century Linen Sofa",
            description = "Clean 3-seater couch"
        )
        assertEquals(CarryabilityTier.SUV_OR_VAN, sofaTier)
        assertTrue(sofaDims.contains("210"))

        val (bikeTier, bikeDims) = CarryabilityEstimator.estimate(
            category = ListingCategory.PRODUCTS,
            title = "Commuter Gravel Bike",
            description = "54cm aluminum frame"
        )
        assertEquals(CarryabilityTier.CAR_TRUNK, bikeTier)
        assertTrue(bikeDims.contains("170"))

        val (phoneTier, phoneDims) = CarryabilityEstimator.estimate(
            category = ListingCategory.PRODUCTS,
            title = "iPhone 15 Pro",
            description = "256GB Unlocked"
        )
        assertEquals(CarryabilityTier.BACKPACK, phoneTier)
        assertTrue(phoneDims.isNotBlank())

        val (serviceTier, serviceDims) = CarryabilityEstimator.estimate(
            category = ListingCategory.SERVICES,
            title = "Sofa Upholstery Cleaning",
            dimensionsHint = "On-site"
        )
        assertEquals(CarryabilityTier.NONE, serviceTier)
        assertEquals("On-site", serviceDims)
    }

    @Test
    fun boostGuaranteePolicy_andClaimRefund_refundsZeroInquiryExpiredBoostOnce() = runTest(testDispatcher) {
        val nowMs = 1_800_000_000_000L
        val pastTs = Timestamp((nowMs - 60_000L) / 1000L, 0)
        val futureTs = Timestamp((nowMs + 3600_000L) / 1000L, 0)

        val eligibleListing = Listing(
            id = "b1",
            status = ListingStatus.ACTIVE.name,
            boostGuaranteeCredits = 2L,
            boostGuaranteeExpiresAt = pastTs,
            verifiedInquiryCount = 0L,
            boostGuaranteeRefunded = false
        )
        assertTrue(BoostGuaranteePolicy.isEligibleForRefund(eligibleListing, nowMs))
        assertFalse(BoostGuaranteePolicy.isEligibleForRefund(eligibleListing.copy(verifiedInquiryCount = 1L), nowMs))
        assertFalse(BoostGuaranteePolicy.isEligibleForRefund(eligibleListing.copy(boostGuaranteeExpiresAt = futureTs), nowMs))
        assertFalse(BoostGuaranteePolicy.isEligibleForRefund(eligibleListing.copy(boostGuaranteeRefunded = true), nowMs))
        assertFalse(BoostGuaranteePolicy.isEligibleForRefund(eligibleListing.copy(status = ListingStatus.SOLD.name), nowMs))

        val repo = FakeMarketplaceDataSource()
        val vm = MarketplaceViewModel(repo, "local_member", "Local Neighbor", computeDispatcher = testDispatcher, searchDebounceMs = 0L)
        val profileCollector = backgroundScope.launch { vm.mySellerProfile.collect {} }
        val listingsCollector = backgroundScope.launch { vm.myListingsState.collect {} }

        var createdId = ""
        vm.createListing(
            title = "Vintage Espresso Grinder",
            description = "Clean burr grinder for espresso setups.",
            category = ListingCategory.PRODUCTS,
            price = 190.0,
            priceType = PriceType.FIXED,
            locationName = "Oakridge",
            attributes = emptyMap(),
            tags = emptyList(),
            promotionTier = PromotionTier.SPOTLIGHT
        ) { createdId = it }

        assertTrue(createdId.isNotBlank())
        val creditsAfterBoost = vm.mySellerProfile.value!!.promoCredits
        assertEquals(2L, creditsAfterBoost) // 3 initial - 1 Spotlight credit

        repo.expireBoostWindowForTest(createdId)
        vm.claimBoostGuaranteeRefund(createdId)

        assertEquals(3L, vm.mySellerProfile.value!!.promoCredits)
        val updatedListing = (vm.myListingsState.value as UiState.Success).data.first { it.id == createdId }
        assertTrue(updatedListing.boostGuaranteeRefunded)
        assertFalse(updatedListing.promoted)

        profileCollector.cancel()
        listingsCollector.cancel()
    }

    @Test
    fun viewModel_extractedSpecsCarryabilityAndGarageSaleFilters_workEndToEnd() = runTest(testDispatcher) {
        val repo = FakeMarketplaceDataSource()
        val vm = MarketplaceViewModel(repo, "local_member", "Local Neighbor", computeDispatcher = testDispatcher, searchDebounceMs = 0L)
        val filteredCollector = backgroundScope.launch { vm.filteredListingsState.collect {} }
        val specsCollector = backgroundScope.launch { vm.availableExtractedSpecChips.collect {} }
        val garageCollector = backgroundScope.launch { vm.availableGarageSales.collect {} }

        var phoneId = ""
        vm.createListing(
            title = "Pixel 9 Pro",
            description = "Mint unlocked phone with box.",
            category = ListingCategory.PRODUCTS,
            price = 650.0,
            priceType = PriceType.FIXED,
            locationName = "Oakridge",
            attributes = mapOf("Storage" to "256GB", "Carrier" to "Unlocked"),
            tags = listOf("phone"),
            promotionTier = PromotionTier.NONE,
            carryability = CarryabilityTier.BACKPACK,
            estimatedDimensions = "~16 x 8 x 2 cm",
            garageSaleTag = "Maple Street Moving Sale",
            garageSaleWindow = "Sat-Sun 9am-4pm"
        ) { phoneId = it }

        var tableId = ""
        vm.createListing(
            title = "Solid Walnut Table",
            description = "Seats six, heavy hardwood top.",
            category = ListingCategory.PRODUCTS,
            price = 320.0,
            priceType = PriceType.NEGOTIABLE,
            locationName = "Oakridge",
            attributes = mapOf("Material" to "Walnut"),
            tags = listOf("furniture"),
            promotionTier = PromotionTier.NONE,
            carryability = CarryabilityTier.SUV_OR_VAN,
            estimatedDimensions = "~180 x 90 x 75 cm"
        ) { tableId = it }

        val specChips = vm.availableExtractedSpecChips.value.toMap()
        assertTrue(specChips["Storage"]?.contains("256GB") == true)
        assertEquals(listOf("Maple Street Moving Sale" to 1), vm.availableGarageSales.value)

        vm.toggleAttributeFilter("Storage", "256GB")
        assertEquals(listOf(phoneId), (vm.filteredListingsState.value as UiState.Success).data.map { it.id })

        vm.clearAllFilters()
        vm.selectCarryabilityFilter(CarryabilityTier.SUV_OR_VAN)
        assertEquals(listOf(tableId), (vm.filteredListingsState.value as UiState.Success).data.map { it.id })

        vm.clearAllFilters()
        vm.toggleGarageSaleFilter(tag = "Maple Street Moving Sale", onlyGarageSale = true)
        assertEquals(listOf(phoneId), (vm.filteredListingsState.value as UiState.Success).data.map { it.id })

        filteredCollector.cancel()
        specsCollector.cancel()
        garageCollector.cancel()
    }

    @Test
    fun viewModel_inventoryQuantityAndSellOneOrMarkSold_decrementsThenMarksSold() = runTest(testDispatcher) {
        val repo = FakeMarketplaceDataSource()
        val vm = MarketplaceViewModel(repo, "local_member", "Local Neighbor", computeDispatcher = testDispatcher, searchDebounceMs = 0L)
        val listingsCollector = backgroundScope.launch { vm.myListingsState.collect {} }

        var skuId = ""
        vm.createListing(
            title = "Refurbished U-Lock Bundle",
            description = "Shop stock steel bike locks.",
            category = ListingCategory.PRODUCTS,
            price = 35.0,
            priceType = PriceType.FIXED,
            locationName = "Downtown",
            attributes = emptyMap(),
            tags = emptyList(),
            promotionTier = PromotionTier.NONE,
            availableCount = 2
        ) { skuId = it }

        vm.updateListingQuantity(skuId, 3)
        var item = (vm.myListingsState.value as UiState.Success).data.first { it.id == skuId }
        assertEquals(3, item.availableCount)

        vm.sellOneOrMarkSold(skuId)
        item = (vm.myListingsState.value as UiState.Success).data.first { it.id == skuId }
        assertEquals(2, item.availableCount)
        assertEquals(ListingStatus.ACTIVE, item.statusEnum)

        vm.sellOneOrMarkSold(skuId)
        item = (vm.myListingsState.value as UiState.Success).data.first { it.id == skuId }
        assertEquals(1, item.availableCount)
        assertEquals(ListingStatus.ACTIVE, item.statusEnum)

        vm.sellOneOrMarkSold(skuId)
        item = (vm.myListingsState.value as UiState.Success).data.first { it.id == skuId }
        assertEquals(ListingStatus.SOLD, item.statusEnum)

        listingsCollector.cancel()
    }

    @Test
    fun viewModel_quoteInquiryAndReply_preservePhotoUrl() = runTest(testDispatcher) {
        val repo = FakeMarketplaceDataSource()
        val vm = MarketplaceViewModel(repo, "local_member", "Local Neighbor", computeDispatcher = testDispatcher, searchDebounceMs = 0L)
        val targetListing = (repo.observeActiveListings().first()).first { it.id == "ext_2" }

        var convId = ""
        val samplePhoto = "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQ=="
        vm.startInquiry(
            listing = targetListing,
            initialMessage = "Need tune-up for rear derailleur.",
            offerAmount = null,
            photoUrl = samplePhoto
        ) { convId = it }

        assertTrue(convId.isNotBlank())
        val conv = repo.observeConversation(convId).first()!!
        val initialMessages = repo.observeMessages(convId).first()
        assertEquals(1, initialMessages.size)
        assertEquals(samplePhoto, initialMessages.first().photoUrl)

        vm.sendMessage(
            conversation = conv,
            text = "Itemized Quote: Cable replacement $35 + Derailleur alignment $25",
            offerPrice = 60.0,
            photoUrl = samplePhoto
        )
        val updatedMessages = repo.observeMessages(convId).first()
        assertEquals(2, updatedMessages.size)
        assertEquals(60.0, updatedMessages.last().offerPrice!!, 0.001)
        assertEquals(samplePhoto, updatedMessages.last().photoUrl)
    }

    @Test
    fun aiCapabilitiesJsonParser_parsesListingDescriptionDraftAndValuationSanitization() {
        val rawDraft = """
            ```json
            {
              "headline": "MacBook Air M2 16GB Midnight",
              "description": "Carefully owned MacBook Air M2 with 16GB RAM and 512GB SSD. Battery health sits at 96% with zero screen dead pixels.",
              "sellingPoints": ["16GB unified memory", "512GB fast SSD", "Original MagSafe 3 charger included"],
              "detectedCondition": "Like New",
              "extractedSpecs": [
                {"key": "chip", "value": "Apple M2"},
                {"key": "ram", "value": "16GB"}
              ],
              "suggestedTags": ["macbook", "laptop", "m2", "apple", "portable", "ultrabook", "extra-ignored"]
            }
            ```
        """.trimIndent()
        val parsed = AiCapabilitiesJsonParser.parseListingDescriptionDraft(
            rawJson = rawDraft,
            fallbackTitle = "MacBook",
            tone = ListingDescriptionTone.SPEC_FOCUSED,
            supportsCondition = true
        )
        assertEquals(ListingDescriptionTone.SPEC_FOCUSED, parsed.tone)
        assertEquals("MacBook Air M2 16GB Midnight", parsed.headline)
        assertTrue(parsed.description.contains("96%"))
        assertEquals(3, parsed.sellingPoints.size)
        assertEquals("Like New", parsed.detectedCondition)
        assertEquals(2, parsed.extractedSpecs.size)
        assertEquals("Apple M2", parsed.extractedSpecs["chip"])
        assertEquals(6, parsed.suggestedTags.size)

        val rawValuation = """
            {
              "identifiedItem": "Espresso Burr Grinder",
              "detectedCondition": "Good",
              "quickSalePrice": 180.0,
              "fairMarketPrice": 150.0,
              "topConditionPrice": 160.0,
              "marketSummary": "Active local grinders sit between 140 and 210.",
              "pricingFactors": ["Stepless adjustment", "Box included"],
              "confidenceScore": 140
            }
        """.trimIndent()
        val valuation = AiCapabilitiesJsonParser.parseItemValuationEstimate(
            rawJson = rawValuation,
            fallbackItemLabel = "Grinder",
            currencyCode = "EUR",
            currencySymbol = "€"
        )
        assertEquals("EUR", valuation.currencyCode)
        assertEquals("€", valuation.currencySymbol)
        assertTrue(valuation.quickSalePrice <= valuation.fairMarketPrice)
        assertTrue(valuation.fairMarketPrice <= valuation.topConditionPrice)
        assertEquals(100, valuation.confidenceScore)
        assertTrue(valuation.marketSummary.contains("140"))
    }

    @Test
    fun comparablePriceCalculator_ignoresExpiredActiveListings() {
        val nowSeconds = System.currentTimeMillis() / 1_000L
        val valid = (1..5).map { idx ->
            Listing(
                id = "valid_$idx",
                category = ListingCategory.PRODUCTS.name,
                currencyCode = "USD",
                price = 100.0 + idx * 10.0,
                priceType = PriceType.FIXED.name,
                status = ListingStatus.ACTIVE.name,
                expiresAt = Timestamp(nowSeconds + 3600L, 0)
            )
        }
        val expiredButRawActive = Listing(
            id = "expired_outlier",
            category = ListingCategory.PRODUCTS.name,
            currencyCode = "USD",
            price = 9999.0,
            priceType = PriceType.FIXED.name,
            status = ListingStatus.ACTIVE.name,
            expiresAt = Timestamp(nowSeconds - 3600L, 0)
        )
        val guidance = ComparablePriceCalculator.calculate(
            allListings = valid + expiredButRawActive,
            category = ListingCategory.PRODUCTS,
            currencyCode = "USD"
        )
        assertTrue(guidance.isReliable)
        assertEquals(5, guidance.sampleCount)
        assertEquals(130.0, guidance.medianPrice!!, 0.01)
    }

    @Test
    fun viewModel_paginationCache_syncsMutationsAndClearsOnDelete() = runTest(testDispatcher) {
        val repo = FakeMarketplaceDataSource().apply {
            addBulkListingsForTest(count = 26)
        }
        val vm = MarketplaceViewModel(repo, "local_member", "Local Neighbor", computeDispatcher = testDispatcher, searchDebounceMs = 0L)
        val activeCollector = backgroundScope.launch { vm.activeListingsState.collect {} }
        val myCollector = backgroundScope.launch { vm.myListingsState.collect {} }

        vm.loadMoreListings()
        val page2Id = "bulk_26"
        assertTrue((vm.activeListingsState.value as UiState.Success).data.any { it.id == page2Id })

        vm.toggleListingStatus(page2Id, ListingStatus.SOLD)
        assertFalse((vm.activeListingsState.value as UiState.Success).data.any { it.id == page2Id })

        val stillActivePage2Id = "bulk_25"
        vm.deleteListing(stillActivePage2Id)
        assertFalse((vm.activeListingsState.value as UiState.Success).data.any { it.id == stillActivePage2Id })

        vm.deleteAccountAndData(isCloudAccount = false)
        assertTrue(repo.deleteMyAccountCalled)

        activeCollector.cancel()
        myCollector.cancel()
    }

    @Test
    fun euComplianceModels_coverRequiredSectionsAndLemonSqueezyDisclosures() {
        assertTrue(EuComplianceContent.imprintClauses.isNotEmpty())
        assertTrue(EuComplianceContent.privacyGdprClauses.size >= 5)
        assertTrue(EuComplianceContent.termsClauses.size >= 5)
        assertTrue(EuComplianceContent.dsaClauses.size >= 5)
        assertTrue(EuComplianceContent.consumerDac7GpsrClauses.size >= 5)
        assertTrue(EuComplianceContent.lemonSqueezyClauses.size >= 5)
        assertTrue(EuComplianceContent.lemonSqueezySecrets.any { it.keyName.contains("WEBHOOK_SECRET") })
        assertTrue(EuComplianceContent.lemonSqueezySecrets.any { it.keyName.contains("API_KEY") })
        assertTrue(EuComplianceContent.launchChecklist.size >= 6)

        assertEquals(EuPolicySection.PAYMENTS_LEMON_SQUEEZY, EuPolicySection.fromRouteArg("payments_lemon_squeezy"))
        assertEquals(EuPolicySection.COOKIES, EuPolicySection.fromRouteArg("cookies"))
        assertEquals(EuPolicySection.OVERVIEW, EuPolicySection.fromRouteArg("unknown_section"))
    }

    @Test
    fun regionalComplianceRegistry_coversAllAppCountriesAndCookieRules() {
        assertEquals(ComplianceJurisdiction.EU_EEA, ComplianceJurisdiction.fromCountryCode("DE"))
        assertEquals(ComplianceJurisdiction.EU_EEA, ComplianceJurisdiction.fromCountryCode("FR"))
        assertEquals(ComplianceJurisdiction.EU_EEA, ComplianceJurisdiction.fromCountryCode("NO"))
        assertEquals(ComplianceJurisdiction.UK, ComplianceJurisdiction.fromCountryCode("GB"))
        assertEquals(ComplianceJurisdiction.US, ComplianceJurisdiction.fromCountryCode("US"))
        assertEquals(ComplianceJurisdiction.CANADA, ComplianceJurisdiction.fromCountryCode("CA"))
        assertEquals(ComplianceJurisdiction.AUSTRALIA, ComplianceJurisdiction.fromCountryCode("AU"))
        assertEquals(ComplianceJurisdiction.SWITZERLAND, ComplianceJurisdiction.fromCountryCode("CH"))
        assertEquals(ComplianceJurisdiction.SINGAPORE, ComplianceJurisdiction.fromCountryCode("SG"))
        assertEquals(ComplianceJurisdiction.MALAYSIA, ComplianceJurisdiction.fromCountryCode("MY"))
        assertEquals(ComplianceJurisdiction.INDIA, ComplianceJurisdiction.fromCountryCode("IN"))
        assertEquals(ComplianceJurisdiction.GLOBAL, ComplianceJurisdiction.fromCountryCode("ZZ"))

        assertTrue(ComplianceJurisdiction.US.hasDoNotSellOptOut)
        assertFalse(ComplianceJurisdiction.EU_EEA.hasDoNotSellOptOut)

        ComplianceJurisdiction.entries.forEach { jur ->
            val bundle = RegionalComplianceRegistry.bundleFor(jur)
            assertTrue("Missing imprint for $jur", bundle.imprintClauses.isNotEmpty())
            assertTrue("Missing privacy for $jur", bundle.privacyClauses.isNotEmpty())
            assertTrue("Missing cookies for $jur", bundle.cookieClauses.isNotEmpty())
            assertTrue("Missing terms for $jur", bundle.termsClauses.isNotEmpty())
            assertTrue("Missing safety for $jur", bundle.safetyClauses.isNotEmpty())
            assertTrue("Missing consumer/tax for $jur", bundle.consumerTaxClauses.isNotEmpty())
            assertTrue("Missing billing for $jur", bundle.billingClauses.isNotEmpty())
            assertTrue("Missing checklist for $jur", bundle.checklist.isNotEmpty())
        }

        assertNotNull(ComplianceJurisdiction.countrySpecificHighlight("DE"))
        assertNotNull(ComplianceJurisdiction.countrySpecificHighlight("US"))
        assertNotNull(ComplianceJurisdiction.countrySpecificHighlight("GB"))
        assertNotNull(ComplianceJurisdiction.countrySpecificHighlight("IN"))
    }

    @Test
    fun crossBorderHelper_assessesMatchMismatchAccountHomeAndVerifiedBusiness() {
        val matching = Listing(
            id = "cb_match",
            countryCode = "GB",
            postedFromCountryCode = "GB",
            sellerHomeCountryCode = "GB",
            originConfidence = OriginConfidence.SIM_NETWORK.name
        )
        assertEquals(CrossBorderSeverity.NONE, matching.assessCrossBorder().severity)
        assertFalse(matching.assessCrossBorder().shouldWarnBuyer)

        val mismatch = Listing(
            id = "cb_warn",
            countryCode = "DE",
            postedFromCountryCode = "GB",
            sellerHomeCountryCode = "GB",
            originConfidence = OriginConfidence.GPS.name
        )
        val warn = mismatch.assessCrossBorder()
        assertEquals(CrossBorderSeverity.WARNING, warn.severity)
        assertTrue(warn.shouldWarnBuyer)
        assertTrue(warn.bannerBody.contains("Germany"))
        assertTrue(warn.bannerBody.contains("United Kingdom"))
        assertTrue(warn.bannerBody.contains("Location signal"))
        assertFalse(warn.bannerBody.contains("52."))

        val homeOnlyMismatch = Listing(
            id = "cb_notice",
            countryCode = "DE",
            postedFromCountryCode = "DE",
            sellerHomeCountryCode = "GB",
            originConfidence = OriginConfidence.SIM_NETWORK.name
        )
        val notice = homeOnlyMismatch.assessCrossBorder()
        assertEquals(CrossBorderSeverity.NOTICE, notice.severity)
        assertTrue(notice.shouldWarnBuyer)

        val verifiedLocalBiz = BusinessPage(
            id = "biz_de",
            ownerId = "s1",
            countryCode = "DE",
            businessAddress = "10 Friedrichstr., Berlin",
            verified = true
        )
        val softenedWarn = mismatch.assessCrossBorder(verifiedLocalBiz)
        assertEquals(CrossBorderSeverity.NOTICE, softenedWarn.severity)
        assertTrue(softenedWarn.isVerifiedLocalBusiness)
        assertEquals(CrossBorderSeverity.NONE, homeOnlyMismatch.assessCrossBorder(verifiedLocalBiz).severity)
    }

    @Test
    fun viewModel_coldLaunchAnchorsToDetectedCountryAndAllowsAllCountriesSwitch() = runTest(testDispatcher) {
        val repo = FakeMarketplaceDataSource()
        val vm = MarketplaceViewModel(
            repository = repo,
            currentUserId = "local_member",
            currentUserDisplayName = "Local Neighbor",
            computeDispatcher = testDispatcher,
            searchDebounceMs = 0L,
            deviceCountryDetector = {
                com.example.location.DetectedCountryResult(
                    countryCode = "GB",
                    confidence = OriginConfidence.SIM_NETWORK
                )
            }
        )
        assertEquals("GB", vm.detectedCountryCode.value)
        assertEquals("GB", vm.filterState.value.selectedCountryCode)

        vm.clearLocationFilter()
        assertNull(vm.filterState.value.selectedCountryCode)

        vm.resetToDetectedCountry()
        assertEquals("GB", vm.filterState.value.selectedCountryCode)
    }

    @Test
    fun viewModel_createListing_silentlyCapturesOriginWithoutWarningSeller() = runTest(testDispatcher) {
        val repo = FakeMarketplaceDataSource()
        val vm = MarketplaceViewModel(
            repository = repo,
            currentUserId = "local_member",
            currentUserDisplayName = "Local Neighbor",
            computeDispatcher = testDispatcher,
            searchDebounceMs = 0L,
            deviceCountryDetector = {
                com.example.location.DetectedCountryResult(
                    countryCode = "GB",
                    confidence = OriginConfidence.SIM_NETWORK
                )
            }
        )
        val myAdsCollector = backgroundScope.launch { vm.myListingsState.collect {} }

        var createdId = ""
        vm.createListing(
            title = "Berlin Commuter Bike",
            description = "Listing posted while physically in UK.",
            category = ListingCategory.VEHICLES,
            price = 350.0,
            priceType = PriceType.FIXED,
            locationName = "Mitte, Berlin",
            attributes = emptyMap(),
            tags = emptyList(),
            promotionTier = PromotionTier.NONE,
            countryCode = "DE",
            countryName = "Germany",
            currencyCode = "EUR"
        ) { createdId = it }

        val created = (vm.myListingsState.value as UiState.Success).data.first { it.id == createdId }
        assertEquals("DE", created.countryCode)
        assertEquals("GB", created.postedFromCountryCode)
        assertEquals(OriginConfidence.SIM_NETWORK.name, created.originConfidence)

        val banner = vm.statusBanner.value.orEmpty()
        assertFalse(banner.contains("warning", ignoreCase = true))
        assertFalse(banner.contains("different country", ignoreCase = true))
        assertFalse(banner.contains("cross-border", ignoreCase = true))
        assertFalse(banner.contains("buyer", ignoreCase = true))

        myAdsCollector.cancel()
    }
}

private class FakeMarketplaceDataSource : MarketplaceDataSource {
    var throwOnCreateListing = false
    var failStartInquiry = false
    var throwOnReview = false
    var failSendMessage = false
    var deleteMyAccountCalled = false
    private val uid = "local_member"
    private val sellers = MutableStateFlow(
        listOf(
            SellerProfile(
                id = "other_seller",
                userId = "other_seller",
                displayName = "Other Neighbor",
                neighborhood = "Oakridge",
                verified = false,
                latitude = 37.7752,
                longitude = -122.4190
            )
        )
    )
    private val businesses = MutableStateFlow<List<BusinessPage>>(emptyList())
    private val listings = MutableStateFlow(
        listOf(
            Listing(
                id = "ext_1",
                sellerId = "other_seller",
                sellerName = "Other Neighbor",
                title = "Oak Desk",
                description = "Solid oak desk nearby",
                category = ListingCategory.PRODUCTS.name,
                price = 120.0,
                priceType = PriceType.FIXED.name,
                locationName = "Oakridge",
                status = ListingStatus.ACTIVE.name,
                latitude = 37.7752,
                longitude = -122.4190
            ),
            Listing(
                id = "ext_2",
                sellerId = "other_seller",
                sellerName = "Other Neighbor",
                title = "Bike Repair",
                description = "Tune up nearby",
                category = ListingCategory.SERVICES.name,
                price = 50.0,
                priceType = PriceType.HOURLY.name,
                locationName = "Downtown",
                status = ListingStatus.ACTIVE.name,
                latitude = 37.785,
                longitude = -122.42
            ),
            Listing(
                id = "ext_far",
                sellerId = "other_seller",
                sellerName = "Other Neighbor",
                title = "Far Kayak",
                description = "Kayak 25km away",
                category = ListingCategory.VEHICLES.name,
                price = 300.0,
                priceType = PriceType.FIXED.name,
                locationName = "Far Bay",
                status = ListingStatus.ACTIVE.name,
                latitude = 37.98,
                longitude = -122.55
            )
        )
    )
    private val reviews = MutableStateFlow<List<ProfileReview>>(emptyList())
    private val comments = MutableStateFlow<List<ListingComment>>(emptyList())
    private val saved = MutableStateFlow<List<SavedListing>>(emptyList())
    private val conversations = MutableStateFlow<List<Conversation>>(emptyList())
    private val messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    private val blockedUsers = MutableStateFlow<List<BlockedUser>>(emptyList())
    private val verificationRequests = MutableStateFlow<List<VerificationRequest>>(emptyList())
    private val checkoutReceipts = MutableStateFlow<List<CheckoutReceipt>>(emptyList())
    private val escrowOrders = MutableStateFlow<List<EscrowOrder>>(emptyList())
    val submittedSafetyReports = mutableListOf<SafetyReport>()
    private var idSeq = 1

    override fun observeActiveListings(): Flow<List<Listing>> =
        listings.map { list ->
            list.filter { it.statusEnum == ListingStatus.ACTIVE || it.statusEnum == ListingStatus.RESERVED }
        }

    fun addBulkListingsForTest(count: Int) {
        val extra = (1..count).map { idx ->
            Listing(
                id = "bulk_$idx",
                sellerId = "other_seller",
                sellerName = "Other Neighbor",
                title = "Bulk Item $idx",
                description = "Community test item $idx",
                category = ListingCategory.PRODUCTS.name,
                price = 25.0 + idx,
                locationName = "Mitte",
                status = ListingStatus.ACTIVE.name
            )
        } + Listing(
            id = "bulk_reserved",
            sellerId = "other_seller",
            sellerName = "Other Neighbor",
            title = "Reserved Espresso Grinder",
            description = "Held pending safe meetup",
            category = ListingCategory.PRODUCTS.name,
            price = 180.0,
            locationName = "Mitte",
            status = ListingStatus.RESERVED.name
        )
        listings.update { it + extra }
    }

    override fun observeMyListings(sellerId: String): Flow<List<Listing>> =
        listings.map { list -> list.filter { it.sellerId == sellerId } }

    override fun observeSavedListings(userId: String): Flow<List<SavedListing>> =
        saved.map { list -> list.filter { it.userId == userId } }

    override fun observeActiveBusinesses(): Flow<List<BusinessPage>> =
        businesses.map { list -> list.filter { it.active } }

    override fun observeAllSellers(): Flow<List<SellerProfile>> = sellers

    override fun observeSellerProfile(userId: String): Flow<SellerProfile?> =
        sellers.map { list -> list.firstOrNull { it.userId == userId } }

    override fun observeBusinessPage(businessId: String): Flow<BusinessPage?> =
        businesses.map { list -> list.firstOrNull { it.id == businessId } }

    override fun observeProfileReviews(targetUserId: String): Flow<List<ProfileReview>> =
        reviews.map { list -> list.filter { it.targetUserId == targetUserId } }

    override fun observeListingComments(listingId: String): Flow<List<ListingComment>> =
        comments.map { list -> list.filter { it.listingId == listingId } }

    override fun observeConversations(userId: String): Flow<List<Conversation>> =
        conversations.map { list -> list.filter { userId in it.participantUids } }

    override fun observeConversation(conversationId: String): Flow<Conversation?> =
        conversations.map { list -> list.firstOrNull { it.id == conversationId } }

    override fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        messages.map { list -> list.filter { it.conversationId == conversationId } }

    override fun observeBlockedUsers(userId: String): Flow<List<BlockedUser>> =
        blockedUsers.map { list -> list.filter { it.userId == userId } }

    override fun observeVerificationRequests(userId: String): Flow<List<VerificationRequest>> =
        verificationRequests.map { list -> list.filter { it.userId == userId } }

    override fun observeCheckoutReceipts(userId: String): Flow<List<CheckoutReceipt>> =
        checkoutReceipts.map { list -> list.filter { it.userId == userId } }

    override fun observeEscrowOrders(userId: String): Flow<List<EscrowOrder>> =
        escrowOrders.map { list -> list.filter { userId in it.participantUids } }

    override suspend fun getSellerProfileOnce(userId: String): Result<SellerProfile?> =
        Result.success(sellers.value.firstOrNull { it.userId == userId })

    override suspend fun getBusinessPageOnce(businessId: String): Result<BusinessPage?> =
        Result.success(businesses.value.firstOrNull { it.id == businessId })

    override suspend fun ensureSellerProfile(defaultDisplayName: String): Result<Unit> {
        if (sellers.value.none { it.userId == uid }) {
            sellers.update {
                it + SellerProfile(
                    id = uid,
                    userId = uid,
                    displayName = defaultDisplayName,
                    promoCredits = 3L
                )
            }
        }
        return Result.success(Unit)
    }

    override suspend fun touchLastSeen(): Result<Unit> = Result.success(Unit)

    override suspend fun updateSellerProfile(
        displayName: String,
        bio: String,
        neighborhood: String,
        responseRate: String,
        latitude: Double?,
        longitude: Double?,
        countryCode: String,
        countryName: String,
        state: String,
        city: String,
        locality: String,
        showLastSeen: Boolean
    ): Result<Unit> {
        sellers.update { list ->
            list.map {
                if (it.userId == uid) it.copy(
                    displayName = displayName,
                    bio = bio,
                    neighborhood = neighborhood,
                    responseRate = responseRate,
                    countryCode = countryCode,
                    countryName = countryName,
                    state = state,
                    city = city,
                    locality = locality
                )
                else it
            }
        }
        return Result.success(Unit)
    }

    override suspend fun submitVerificationRequest(
        method: VerificationMethodOption,
        submittedNote: String,
        countryCode: String
    ): Result<Unit> {
        verificationRequests.update {
            it + VerificationRequest(
                id = "ver_${idSeq++}",
                userId = uid,
                requestedMethod = method.name,
                submittedNote = submittedNote,
                countryCode = countryCode,
                status = "PENDING_REVIEW"
            )
        }
        return Result.success(Unit)
    }

    override suspend fun saveBusinessPage(
        businessName: String,
        tagline: String,
        description: String,
        categoryFocus: ListingCategory,
        neighborhood: String,
        hoursText: String,
        websiteOrHandle: String,
        serviceTags: List<String>,
        active: Boolean,
        currentPlan: MonetizationPlan,
        latitude: Double?,
        longitude: Double?,
        countryCode: String,
        countryName: String,
        state: String,
        city: String,
        locality: String,
        bannerUrl: String,
        logoUrl: String,
        returnPolicy: String,
        invoiceAvailable: Boolean,
        registrationDetails: com.example.model.BusinessRegistrationDetails
    ): Result<Unit> {
        val page = BusinessPage(
            id = uid,
            ownerId = uid,
            businessName = businessName,
            tagline = tagline,
            description = description,
            categoryFocus = categoryFocus.name,
            neighborhood = neighborhood,
            countryCode = countryCode,
            countryName = countryName,
            state = state,
            city = city,
            locality = locality,
            hoursText = hoursText,
            returnPolicy = returnPolicy,
            invoiceAvailable = invoiceAvailable,
            registrationNumber = registrationDetails.registrationNumber,
            yearEstablished = registrationDetails.yearEstablished,
            legalEntityType = registrationDetails.legalEntityType,
            vatOrTaxId = registrationDetails.vatOrTaxId,
            businessAddress = registrationDetails.businessAddress,
            websiteOrHandle = websiteOrHandle,
            seoSlug = toSeoSlug(businessName),
            serviceTags = serviceTags,
            bannerUrl = bannerUrl,
            logoUrl = logoUrl,
            active = active,
            planTier = currentPlan.name,
            latitude = latitude,
            longitude = longitude
        )
        businesses.update { list -> list.filterNot { it.id == uid } + page }
        sellers.update { list ->
            list.map {
                if (it.userId == uid) it.copy(accountType = if (active) AccountType.BUSINESS.name else AccountType.PERSONAL.name)
                else it
            }
        }
        return Result.success(Unit)
    }

    override suspend fun createListing(
        sellerProfile: SellerProfile,
        businessPage: BusinessPage?,
        title: String,
        description: String,
        category: ListingCategory,
        price: Double,
        priceType: PriceType,
        locationName: String,
        attributes: Map<String, String>,
        tags: List<String>,
        promotionTier: PromotionTier,
        payOneTime: Boolean,
        latitude: Double?,
        longitude: Double?,
        countryCode: String,
        countryName: String,
        state: String,
        city: String,
        locality: String,
        currencyCode: String,
        photoUrls: List<String>,
        safeZoneName: String,
        buyerProtectionEnabled: Boolean,
        condition: String,
        expiresAt: Timestamp?,
        initialStatus: ListingStatus,
        carryability: CarryabilityTier,
        estimatedDimensions: String,
        garageSaleTag: String,
        garageSaleWindow: String,
        availableCount: Int,
        postedFromCountryCode: String,
        sellerHomeCountryCode: String,
        originConfidence: String
    ): Result<String> {
        if (throwOnCreateListing) throw IllegalStateException("Unexpected DB error")
        val newId = "item_${idSeq++}"
        val boostedTier = if (promotionTier != PromotionTier.NONE && !payOneTime) promotionTier else PromotionTier.NONE
        val mode = if (boostedTier != PromotionTier.NONE) PremiumPaymentMode.PLAN_CREDIT else PremiumPaymentMode.NONE
        val obfuscatedCoords = LocationPrivacyHelper.obfuscateToNeighborhood(latitude, longitude)
        listings.update {
            it + Listing(
                id = newId,
                sellerId = uid,
                sellerName = sellerProfile.displayName,
                title = title,
                description = description,
                category = category.name,
                price = price,
                priceType = priceType.name,
                currencyCode = currencyCode.ifBlank { "USD" },
                locationName = locationName,
                countryCode = countryCode,
                countryName = countryName,
                state = state,
                city = city,
                locality = locality,
                attributes = attributes,
                tags = tags,
                photoUrls = photoUrls,
                safeZoneName = safeZoneName,
                buyerProtectionEnabled = buyerProtectionEnabled,
                condition = condition,
                expiresAt = expiresAt,
                carryability = carryability.name,
                estimatedDimensions = estimatedDimensions,
                garageSaleTag = garageSaleTag,
                garageSaleWindow = garageSaleWindow,
                availableCount = availableCount.coerceAtLeast(1),
                status = initialStatus.name,
                promotionTier = boostedTier.name,
                promoted = boostedTier != PromotionTier.NONE,
                premiumPaymentMode = mode.name,
                oneTimePaidAmount = 0.0,
                boostGuaranteeCredits = if (mode == PremiumPaymentMode.PLAN_CREDIT) boostedTier.creditCost else 0L,
                boostGuaranteeExpiresAt = if (mode == PremiumPaymentMode.PLAN_CREDIT) BoostGuaranteePolicy.guaranteeExpiryFrom() else null,
                boostGuaranteeRefunded = false,
                latitude = obfuscatedCoords?.first,
                longitude = obfuscatedCoords?.second,
                postedFromCountryCode = postedFromCountryCode,
                sellerHomeCountryCode = sellerHomeCountryCode.ifBlank { sellerProfile.countryCode },
                originConfidence = originConfidence
            )
        }
        if (promotionTier != PromotionTier.NONE && payOneTime) {
            checkoutReceipts.update {
                it + CheckoutReceipt(
                    id = "rcpt_${idSeq++}",
                    userId = uid,
                    itemType = "ONE_TIME_BOOST",
                    itemLabel = "${promotionTier.label} Boost Request ($title)",
                    amount = promotionTier.localizedOneTimeAmount(currencyCode, countryCode),
                    currencyCode = currencyCode.ifBlank { "USD" },
                    formattedTotal = promotionTier.localizedOneTimePriceLabel(currencyCode, countryCode),
                    paymentMethodLabel = "Pending Billing Verification",
                    status = "PENDING_PAYMENT_VERIFICATION"
                )
            }
        }
        if (mode == PremiumPaymentMode.PLAN_CREDIT) {
            sellers.update { list ->
                list.map {
                    if (it.userId == uid) it.copy(promoCredits = (it.promoCredits - boostedTier.creditCost).coerceAtLeast(0L))
                    else it
                }
            }
        }
        return Result.success(newId)
    }

    override suspend fun updateListing(
        listingId: String,
        title: String,
        description: String,
        category: ListingCategory,
        price: Double,
        priceType: PriceType,
        locationName: String,
        attributes: Map<String, String>,
        tags: List<String>,
        status: ListingStatus,
        latitude: Double?,
        longitude: Double?,
        countryCode: String,
        countryName: String,
        state: String,
        city: String,
        locality: String,
        currencyCode: String,
        photoUrls: List<String>,
        safeZoneName: String,
        buyerProtectionEnabled: Boolean,
        condition: String,
        expiresAt: Timestamp?,
        carryability: CarryabilityTier,
        estimatedDimensions: String,
        garageSaleTag: String,
        garageSaleWindow: String,
        availableCount: Int
    ): Result<Unit> = Result.success(Unit)

    override suspend fun toggleListingStatus(listingId: String, nextStatus: ListingStatus): Result<Unit> {
        listings.update { list ->
            list.map { if (it.id == listingId) it.copy(status = nextStatus.name) else it }
        }
        return Result.success(Unit)
    }

    override suspend fun promoteListing(
        listingId: String,
        tier: PromotionTier,
        sellerProfile: SellerProfile,
        payOneTime: Boolean,
        currencyCode: String,
        countryCode: String,
        paymentMethodLabel: String
    ): Result<Unit> = Result.success(Unit)

    override suspend fun markListingSold(listingId: String): Result<Unit> =
        toggleListingStatus(listingId, ListingStatus.SOLD)

    override suspend fun updateListingQuantity(listingId: String, availableCount: Int): Result<Unit> {
        val clamped = availableCount.coerceIn(1, 9999)
        listings.update { list ->
            list.map { if (it.id == listingId) it.copy(availableCount = clamped) else it }
        }
        return Result.success(Unit)
    }

    override suspend fun sellOneOrMarkSold(listingId: String): Result<Int> {
        val target = listings.value.firstOrNull { it.id == listingId }
            ?: return Result.failure(IllegalArgumentException("Listing not found"))
        val current = target.availableCount.coerceAtLeast(1)
        val remaining = if (current > 1) current - 1 else 0
        listings.update { list ->
            list.map {
                if (it.id == listingId) {
                    if (remaining > 0) it.copy(availableCount = remaining)
                    else it.copy(availableCount = 0, status = ListingStatus.SOLD.name)
                } else it
            }
        }
        return Result.success(remaining)
    }

    fun expireBoostWindowForTest(listingId: String) {
        val expiredTs = Timestamp((System.currentTimeMillis() - 60_000L) / 1000L, 0)
        listings.update { list ->
            list.map {
                if (it.id == listingId) it.copy(boostGuaranteeExpiresAt = expiredTs) else it
            }
        }
    }

    override suspend fun deleteListing(listingId: String): Result<Unit> {
        listings.update { list -> list.filterNot { it.id == listingId } }
        return Result.success(Unit)
    }

    override suspend fun selectMonetizationPlan(
        plan: MonetizationPlan,
        currentCredits: Long,
        hasBusinessPage: Boolean,
        currencyCode: String,
        countryCode: String,
        paymentMethodLabel: String
    ): Result<Unit> {
        if (plan.monthlyPriceUsd <= 0.0) {
            sellers.update { list ->
                list.map {
                    if (it.userId == uid) it.copy(monetizationPlan = plan.name)
                    else it
                }
            }
            return Result.success(Unit)
        }
        checkoutReceipts.update {
            it + CheckoutReceipt(
                id = "rcpt_${idSeq++}",
                userId = uid,
                itemLabel = plan.label,
                amount = plan.localizedMonthlyAmount(currencyCode, countryCode),
                currencyCode = currencyCode,
                formattedTotal = plan.localizedMonthlyLabel(currencyCode, countryCode),
                paymentMethodLabel = paymentMethodLabel,
                status = "PENDING_PAYMENT_VERIFICATION"
            )
        }
        return Result.success(Unit)
    }

    override suspend fun submitProfileReview(
        targetUserId: String,
        orderId: String,
        reviewerName: String,
        rating: Int,
        sentiment: ReviewSentiment,
        comment: String,
        listingTitle: String,
        reasonTag: String,
        reviewRole: ReviewRole
    ): Result<Unit> {
        if (throwOnReview) throw IllegalStateException("Unexpected review failure")
        val order = escrowOrders.value.firstOrNull { it.id == orderId }
            ?: return Result.failure(IllegalArgumentException("Completed order required"))
        if (order.buyerId != uid || order.sellerId != targetUserId || order.statusEnum != EscrowStatus.RELEASED) {
            return Result.failure(IllegalStateException("Order must be completed before reviewing"))
        }
        val reviewId = "${orderId}_$uid"
        if (reviews.value.any { it.id == reviewId }) {
            return Result.failure(IllegalStateException("Already reviewed this order"))
        }
        val rev = ProfileReview(
            id = reviewId,
            targetUserId = targetUserId,
            reviewerId = uid,
            reviewerName = reviewerName,
            orderId = orderId,
            rating = rating,
            sentiment = sentiment.name,
            reasonTag = reasonTag,
            comment = comment,
            listingTitle = listingTitle
        )
        reviews.update { it + rev }
        return Result.success(Unit)
    }

    fun addCompletedReviewForSelf(review: ProfileReview) {
        reviews.update { it + review }
    }

    override suspend fun replyToProfileReview(
        targetUserId: String,
        reviewId: String,
        replyText: String
    ): Result<Unit> {
        val clean = replyText.trim()
        if (clean.length < 2) return Result.failure(IllegalArgumentException("Reply too short"))
        val existing = reviews.value.firstOrNull { it.id == reviewId && it.targetUserId == uid }
            ?: return Result.failure(IllegalStateException("Review not found"))
        if (existing.sellerReply.isNotBlank()) {
            return Result.failure(IllegalStateException("Seller reply already posted for this review"))
        }
        reviews.update { list ->
            list.map {
                if (it.id == reviewId) it.copy(sellerReply = clean) else it
            }
        }
        return Result.success(Unit)
    }

    override suspend fun toggleSaveListing(listing: Listing, currentlySaved: Boolean): Result<Unit> {
        saved.update { list ->
            if (currentlySaved) list.filterNot { it.listingId == listing.id }
            else list + SavedListing(id = listing.id, userId = uid, listingId = listing.id, title = listing.title)
        }
        return Result.success(Unit)
    }

    override suspend fun claimBoostGuaranteeRefund(listingId: String): Result<Long> {
        val target = listings.value.firstOrNull { it.id == listingId }
            ?: return Result.failure(IllegalArgumentException("Listing not found"))
        if (!BoostGuaranteePolicy.isEligibleForRefund(target)) {
            return Result.failure(IllegalStateException("Not eligible for Inquiry Guarantee refund"))
        }
        val refund = BoostGuaranteePolicy.refundCreditsFor(target.boostGuaranteeCredits)
        listings.update { list ->
            list.map {
                if (it.id == listingId) {
                    it.copy(
                        boostGuaranteeRefunded = true,
                        promoted = false,
                        promotionTier = PromotionTier.NONE.name,
                        premiumPaymentMode = PremiumPaymentMode.NONE.name
                    )
                } else it
            }
        }
        sellers.update { list ->
            list.map {
                if (it.userId == uid) it.copy(promoCredits = it.promoCredits + refund) else it
            }
        }
        return Result.success(refund)
    }

    override suspend fun startOrSendInitialInquiry(
        listing: Listing,
        buyerName: String,
        initialMessage: String,
        offerAmount: Double?,
        photoUrl: String
    ): Result<String> {
        if (failStartInquiry) return Result.failure(IllegalStateException("Inquiry blocked"))
        val convId = "${listing.id}_$uid"
        val conv = Conversation(
            id = convId,
            listingId = listing.id,
            listingTitle = listing.title,
            sellerId = listing.sellerId,
            sellerName = listing.sellerName,
            buyerId = uid,
            buyerName = buyerName,
            participantUids = listOf(uid, listing.sellerId),
            lastMessageText = initialMessage,
            lastSenderId = uid,
            offerAmount = offerAmount
        )
        conversations.update { it.filterNot { c -> c.id == convId } + conv }
        messages.update {
            it + ChatMessage(
                id = "msg_${idSeq++}",
                conversationId = convId,
                senderId = uid,
                senderName = buyerName,
                text = initialMessage,
                offerPrice = offerAmount,
                photoUrl = photoUrl
            )
        }
        return Result.success(convId)
    }

    override suspend fun sendMessage(
        conversation: Conversation,
        senderName: String,
        text: String,
        offerPrice: Double?,
        photoUrl: String
    ): Result<Unit> {
        if (failSendMessage) return Result.failure(IllegalStateException("Send failed"))
        messages.update {
            it + ChatMessage(
                id = "msg_${idSeq++}",
                conversationId = conversation.id,
                senderId = uid,
                senderName = senderName,
                text = text,
                offerPrice = offerPrice,
                photoUrl = photoUrl
            )
        }
        conversations.update { list ->
            list.map {
                if (it.id == conversation.id) {
                    it.copy(
                        lastMessageText = text,
                        lastSenderId = uid,
                        offerAmount = offerPrice ?: it.offerAmount
                    )
                } else it
            }
        }
        return Result.success(Unit)
    }

    override suspend fun postListingComment(
        listingId: String,
        authorName: String,
        text: String,
        commentKind: String,
        rating: Int?
    ): Result<Unit> {
        comments.update {
            it + ListingComment(
                id = "cmt_${idSeq++}",
                listingId = listingId,
                authorId = uid,
                authorName = authorName,
                text = text,
                commentKind = commentKind,
                rating = rating
            )
        }
        return Result.success(Unit)
    }

    override suspend fun submitSafetyReport(
        targetType: ReportTargetType,
        targetId: String,
        targetLabel: String,
        reason: ReportReason,
        details: String
    ): Result<Unit> {
        submittedSafetyReports += SafetyReport(
            id = "rep_${idSeq++}",
            reporterId = uid,
            targetType = targetType.name,
            targetId = targetId,
            targetLabel = targetLabel,
            reason = reason.name,
            details = details,
            status = "OPEN"
        )
        return Result.success(Unit)
    }

    override suspend fun blockUser(blockedUserId: String, blockedName: String, reason: String): Result<Unit> {
        blockedUsers.update {
            it.filterNot { b -> b.blockedUserId == blockedUserId } +
                BlockedUser(id = blockedUserId, userId = uid, blockedUserId = blockedUserId, blockedName = blockedName, reason = reason)
        }
        return Result.success(Unit)
    }

    override suspend fun unblockUser(blockedUserId: String): Result<Unit> {
        blockedUsers.update { it.filterNot { b -> b.blockedUserId == blockedUserId } }
        return Result.success(Unit)
    }

    override suspend fun createEscrowOrder(listing: Listing, buyerName: String, safeZoneName: String): Result<String> {
        val id = "esc_${idSeq++}"
        escrowOrders.update {
            it + EscrowOrder(
                id = id,
                listingId = listing.id,
                listingTitle = listing.title,
                buyerId = uid,
                buyerName = buyerName,
                sellerId = listing.sellerId,
                sellerName = listing.sellerName,
                participantUids = listOf(uid, listing.sellerId),
                amount = listing.price,
                currencyCode = listing.effectiveCurrencyCode,
                formattedAmount = listing.formattedPrice,
                safeZoneName = safeZoneName,
                status = EscrowStatus.ESCROW_HELD.name
            )
        }
        return Result.success(id)
    }

    fun forceOrderStatusForTest(orderId: String, status: EscrowStatus) {
        escrowOrders.update { list ->
            list.map { if (it.id == orderId) it.copy(status = status.name) else it }
        }
    }

    override suspend fun advanceEscrowOrder(
        order: EscrowOrder,
        nextStatus: EscrowStatus,
        safeZoneName: String?,
        enteredPin: String?,
        disputeReason: String
    ): Result<Unit> {
        if (nextStatus == EscrowStatus.RELEASED && order.statusEnum != EscrowStatus.DELIVERED_CONFIRMED) {
            return Result.failure(IllegalStateException("Handover must be confirmed before completion"))
        }
        escrowOrders.update { list ->
            list.map {
                if (it.id == order.id) it.copy(status = nextStatus.name, safeZoneName = safeZoneName ?: it.safeZoneName)
                else it
            }
        }
        return Result.success(Unit)
    }

    override suspend fun seedStarterCatalog(sellerProfile: SellerProfile, businessPage: BusinessPage?): Result<Int> =
        Result.success(3)

    override suspend fun deleteMyAccount(): Result<Unit> {
        deleteMyAccountCalled = true
        return Result.success(Unit)
    }
}

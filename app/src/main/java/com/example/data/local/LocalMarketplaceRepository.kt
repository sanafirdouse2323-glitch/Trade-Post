package com.example.data.local

import com.example.data.MarketplaceDataSource
import com.example.data.sanitizeListingInput
import com.example.model.AccountType
import com.example.model.BusinessPage
import com.example.model.ChatMessage
import com.example.model.Conversation
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.model.ListingStatus
import com.example.model.MonetizationPlan
import com.example.model.PremiumPaymentMode
import com.example.model.PriceType
import com.example.model.ProfileReview
import com.example.model.PromotionTier
import com.example.model.ReviewSentiment
import com.example.model.SavedListing
import com.example.model.SellerProfile
import com.example.model.toSeoSlug
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.roundToInt

class LocalMarketplaceRepository(
    private val dao: TradePostDao,
    private val localUserId: String = LOCAL_GUEST_UID
) : MarketplaceDataSource {

    companion object {
        const val LOCAL_GUEST_UID = "local_member"
    }

    override fun observeActiveListings(): Flow<List<Listing>> =
        dao.observeActiveListings().map { rows -> rows.map { it.toModel() } }

    override fun observeMyListings(sellerId: String): Flow<List<Listing>> =
        dao.observeMyListings(sellerId).map { rows -> rows.map { it.toModel() } }

    override fun observeSavedListings(userId: String): Flow<List<SavedListing>> =
        dao.observeSavedListings(userId).map { rows -> rows.map { it.toModel() } }

    override fun observeActiveBusinesses(): Flow<List<BusinessPage>> =
        dao.observeActiveBusinesses().map { rows -> rows.map { it.toModel() } }

    override fun observeAllSellers(): Flow<List<SellerProfile>> =
        dao.observeAllSellers().map { rows -> rows.map { it.toModel() } }

    override fun observeSellerProfile(userId: String): Flow<SellerProfile?> =
        dao.observeSellerProfile(userId).map { it?.toModel() }

    override fun observeBusinessPage(businessId: String): Flow<BusinessPage?> =
        dao.observeBusinessPage(businessId).map { it?.toModel() }

    override fun observeProfileReviews(targetUserId: String): Flow<List<ProfileReview>> =
        dao.observeReviewsForUser(targetUserId).map { rows -> rows.map { it.toModel() } }

    override fun observeConversations(userId: String): Flow<List<Conversation>> =
        dao.observeAllConversations().map { rows ->
            rows.filter { userId in it.participantUids }.map { it.toModel() }
        }

    override fun observeConversation(conversationId: String): Flow<Conversation?> =
        dao.observeConversationById(conversationId).map { entity ->
            entity?.takeIf { localUserId in it.participantUids }?.toModel()
        }

    override fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        dao.observeMessages(conversationId).map { rows -> rows.map { it.toModel() } }

    override suspend fun getSellerProfileOnce(userId: String): Result<SellerProfile?> =
        withContext(Dispatchers.IO) {
            runCatching { dao.getSellerProfile(userId)?.toModel() }
        }

    override suspend fun getBusinessPageOnce(businessId: String): Result<BusinessPage?> =
        withContext(Dispatchers.IO) {
            runCatching { dao.getBusinessPage(businessId)?.toModel() }
        }

    override suspend fun ensureSellerProfile(defaultDisplayName: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val now = System.currentTimeMillis()
                if (dao.getSellerProfile(localUserId) == null) {
                    val safeName = defaultDisplayName.trim().take(60).ifBlank { "Local Neighbor" }
                    val cleanName = if (safeName.length < 2) "Neighbor $safeName" else safeName
                    dao.upsertSellerProfile(
                        SellerProfileEntity(
                            userId = localUserId,
                            displayName = cleanName,
                            bio = "Active local buyer & seller on TradePost.",
                            neighborhood = "Downtown District",
                            accountType = AccountType.PERSONAL.name,
                            monetizationPlan = MonetizationPlan.FREE.name,
                            promoCredits = 3L,
                            responseRate = "Usually replies in < 1 hr",
                            verified = false,
                            verificationMethod = "Unverified Account",
                            ratingAverage = 5.0,
                            reviewCount = 1,
                            positiveCount = 1,
                            negativeCount = 0,
                            latitude = 37.7749,
                            longitude = -122.4194,
                            lastSeenAtMillis = now,
                            createdAtMillis = now,
                            updatedAtMillis = now
                        )
                    )
                    dao.insertReview(
                        ProfileReviewEntity(
                            id = "rev_local_welcome",
                            targetUserId = localUserId,
                            reviewerId = "community_artisan",
                            reviewerName = "Artisan Woodworks Studio",
                            rating = 5,
                            sentiment = ReviewSentiment.POSITIVE.name,
                            comment = "Smooth local meetup and prompt communication.",
                            listingTitle = "Community Exchange",
                            createdAtMillis = now - 3_600_000L
                        )
                    )
                }
                if (dao.countListings() == 0) {
                    seedCommunityMarketplace(now)
                }
            }
        }

    override suspend fun touchLastSeen(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val now = System.currentTimeMillis()
            val profile = dao.getSellerProfile(localUserId) ?: return@runCatching
            dao.upsertSellerProfile(profile.copy(lastSeenAtMillis = now))
            dao.getBusinessPage(localUserId)?.let { biz ->
                dao.upsertBusinessPage(biz.copy(lastSeenAtMillis = now))
            }
            Unit
        }
    }

    private suspend fun seedCommunityMarketplace(baseNow: Long) {
        val artisanLastSeen = baseNow - 4L * 60_000L // 4m ago
        val electricLastSeen = baseNow - 35L * 60_000L // 35m ago
        val cyclesLastSeen = baseNow - 3L * 3_600_000L // 3h ago

        val communitySellers = listOf(
            SellerProfileEntity(
                userId = "community_artisan",
                displayName = "Artisan Woodworks Studio",
                bio = "Handcrafted hardwood furniture & custom studio workbenches built locally.",
                neighborhood = "Maple District",
                accountType = AccountType.BUSINESS.name,
                monetizationPlan = MonetizationPlan.PRO_BUSINESS.name,
                promoCredits = 5L,
                responseRate = "Replies in ~20 min",
                verified = true,
                verificationMethod = "Verified Workshop & ID",
                ratingAverage = 4.7,
                reviewCount = 3,
                positiveCount = 3,
                negativeCount = 0,
                latitude = 37.7765,
                longitude = -122.4172,
                lastSeenAtMillis = artisanLastSeen,
                createdAtMillis = baseNow - 5_000_000L,
                updatedAtMillis = artisanLastSeen
            ),
            SellerProfileEntity(
                userId = "community_electric",
                displayName = "Metro Spark Electrical",
                bio = "Licensed residential electricians serving the metro area for 9+ years.",
                neighborhood = "Downtown District",
                accountType = AccountType.BUSINESS.name,
                monetizationPlan = MonetizationPlan.LOCAL_PARTNER.name,
                promoCredits = 10L,
                responseRate = "Replies in < 1 hr",
                verified = true,
                verificationMethod = "State Electrical License Verified",
                ratingAverage = 4.3,
                reviewCount = 3,
                positiveCount = 2,
                negativeCount = 1,
                latitude = 37.7812,
                longitude = -122.4110,
                lastSeenAtMillis = electricLastSeen,
                createdAtMillis = baseNow - 4_000_000L,
                updatedAtMillis = electricLastSeen
            ),
            SellerProfileEntity(
                userId = "community_cycles",
                displayName = "Sam Rivera",
                bio = "Commuter cyclist upgrading to a touring setup.",
                neighborhood = "Riverside",
                accountType = AccountType.PERSONAL.name,
                monetizationPlan = MonetizationPlan.FREE.name,
                promoCredits = 2L,
                responseRate = "Usually replies same day",
                verified = false,
                verificationMethod = "Unverified Account",
                ratingAverage = 3.5,
                reviewCount = 2,
                positiveCount = 1,
                negativeCount = 1,
                latitude = 37.7689,
                longitude = -122.4290,
                lastSeenAtMillis = cyclesLastSeen,
                createdAtMillis = baseNow - 3_000_000L,
                updatedAtMillis = cyclesLastSeen
            )
        )
        dao.upsertSellerProfiles(communitySellers)

        val communityBusinesses = listOf(
            BusinessPageEntity(
                id = "community_artisan",
                ownerId = "community_artisan",
                businessName = "Artisan Woodworks Studio",
                tagline = "Heirloom joinery & custom studio tables",
                description = "Small-batch furniture workshop crafting white oak desks, shelving, and refinished mid-century pieces.",
                categoryFocus = ListingCategory.PRODUCTS.name,
                neighborhood = "Maple District",
                hoursText = "Tue–Sat · 9am – 5pm",
                websiteOrHandle = "@artisanwoodworks.local",
                seoSlug = "artisan-woodworks-studio",
                serviceTags = listOf("custom-oak", "furniture", "local-pickup"),
                active = true,
                planTier = MonetizationPlan.PRO_BUSINESS.name,
                verified = true,
                ratingAverage = 4.7,
                reviewCount = 3,
                positiveCount = 3,
                negativeCount = 0,
                latitude = 37.7765,
                longitude = -122.4172,
                lastSeenAtMillis = artisanLastSeen,
                createdAtMillis = baseNow - 5_000_000L,
                updatedAtMillis = artisanLastSeen
            ),
            BusinessPageEntity(
                id = "community_electric",
                ownerId = "community_electric",
                businessName = "Metro Spark Electrical",
                tagline = "Smart lighting, panels & EV prep",
                description = "Same-week licensed residential electrical upgrades, ceiling fixtures, and EV charger installation.",
                categoryFocus = ListingCategory.SERVICES.name,
                neighborhood = "Downtown District",
                hoursText = "Mon–Sat · 8am – 6pm",
                websiteOrHandle = "metrospark.local",
                seoSlug = "metro-spark-electrical",
                serviceTags = listOf("licensed", "smart-home", "ev-charger"),
                active = true,
                planTier = MonetizationPlan.LOCAL_PARTNER.name,
                verified = true,
                ratingAverage = 4.3,
                reviewCount = 3,
                positiveCount = 2,
                negativeCount = 1,
                latitude = 37.7812,
                longitude = -122.4110,
                lastSeenAtMillis = electricLastSeen,
                createdAtMillis = baseNow - 4_000_000L,
                updatedAtMillis = electricLastSeen
            )
        )
        dao.upsertBusinesses(communityBusinesses)

        val seedReviews = listOf(
            ProfileReviewEntity(
                id = "rev_art_1",
                targetUserId = "community_artisan",
                reviewerId = "buyer_maya",
                reviewerName = "Maya Patel",
                rating = 5,
                sentiment = ReviewSentiment.POSITIVE.name,
                comment = "Joinery on the solid oak workbench is rock solid. Verified workshop pickup was effortless.",
                listingTitle = "Mid-Century Solid Oak Workbench",
                createdAtMillis = baseNow - 86_400_000L
            ),
            ProfileReviewEntity(
                id = "rev_art_2",
                targetUserId = "community_artisan",
                reviewerId = "buyer_owen",
                reviewerName = "Owen Brooks",
                rating = 5,
                sentiment = ReviewSentiment.POSITIVE.name,
                comment = "Even helped load the bench into my van. Great communicator!",
                listingTitle = "Custom White Oak Shelf",
                createdAtMillis = baseNow - 172_800_000L
            ),
            ProfileReviewEntity(
                id = "rev_art_3",
                targetUserId = "community_artisan",
                reviewerId = "buyer_lin",
                reviewerName = "Lin Chen",
                rating = 4,
                sentiment = ReviewSentiment.POSITIVE.name,
                comment = "Fair price and spotless finish. Highly recommend.",
                listingTitle = "Studio Desk",
                createdAtMillis = baseNow - 259_200_000L
            ),
            ProfileReviewEntity(
                id = "rev_elec_1",
                targetUserId = "community_electric",
                reviewerId = "buyer_nora",
                reviewerName = "Nora Diaz",
                rating = 5,
                sentiment = ReviewSentiment.POSITIVE.name,
                comment = "Installed four smart dimmers in under 90 minutes and cleaned up completely.",
                listingTitle = "Smart Lighting Install",
                createdAtMillis = baseNow - 43_200_000L
            ),
            ProfileReviewEntity(
                id = "rev_elec_2",
                targetUserId = "community_electric",
                reviewerId = "buyer_eli",
                reviewerName = "Eli Vance",
                rating = 5,
                sentiment = ReviewSentiment.POSITIVE.name,
                comment = "Transparent quote and verified license paperwork ready upfront.",
                listingTitle = "EV Charger Prep",
                createdAtMillis = baseNow - 129_600_000L
            ),
            ProfileReviewEntity(
                id = "rev_elec_3",
                targetUserId = "community_electric",
                reviewerId = "buyer_tara",
                reviewerName = "Tara Kim",
                rating = 3,
                sentiment = ReviewSentiment.NEGATIVE.name,
                comment = "Work quality was good, but arrived 40 minutes late due to traffic without texting early.",
                listingTitle = "Ceiling Fixture Install",
                createdAtMillis = baseNow - 216_000_000L
            ),
            ProfileReviewEntity(
                id = "rev_cyc_1",
                targetUserId = "community_cycles",
                reviewerId = "buyer_jay",
                reviewerName = "Jay Morales",
                rating = 5,
                sentiment = ReviewSentiment.POSITIVE.name,
                comment = "Bike matched the description well and battery health looked solid on test ride.",
                listingTitle = "Commuter Bike Rack",
                createdAtMillis = baseNow - 64_800_000L
            ),
            ProfileReviewEntity(
                id = "rev_cyc_2",
                targetUserId = "community_cycles",
                reviewerId = "buyer_casey",
                reviewerName = "Casey Wu",
                rating = 2,
                sentiment = ReviewSentiment.NEGATIVE.name,
                comment = "Slow to reply after scheduling pickup, though item worked once we finally met.",
                listingTitle = "Garden Studio Sublet Inquiry",
                createdAtMillis = baseNow - 190_000_000L
            )
        )
        dao.insertReviews(seedReviews)

        val initialListings = listOf(
            ListingEntity(
                id = "sample_oak_bench",
                sellerId = "community_artisan",
                sellerName = "Artisan Woodworks Studio",
                sellerAccountType = AccountType.BUSINESS.name,
                businessId = "community_artisan",
                title = "Mid-Century Solid Oak Workbench",
                description = "Hand-finished solid white oak studio table with mortise joinery. Ideal for home workshops or studio desks.",
                category = ListingCategory.PRODUCTS.name,
                price = 420.0,
                priceType = PriceType.NEGOTIABLE.name,
                locationName = "Maple District",
                attributes = mapOf("condition" to "Like New", "brand" to "Artisan Woodworks", "delivery" to "Both"),
                tags = listOf("oak", "workbench", "furniture", "woodworking"),
                seoSlug = "mid-century-solid-oak-workbench",
                promotionTier = PromotionTier.FEATURED_TOP.name,
                promoted = true,
                premiumPaymentMode = PremiumPaymentMode.PLAN_CREDIT.name,
                oneTimePaidAmount = 0.0,
                status = ListingStatus.ACTIVE.name,
                inquiriesCount = 2L,
                latitude = 37.7765,
                longitude = -122.4172,
                sellerVerified = true,
                sellerRating = 4.7,
                sellerReviewCount = 3,
                sellerLastSeenAtMillis = artisanLastSeen,
                createdAtMillis = baseNow - 10_000L,
                updatedAtMillis = baseNow - 10_000L
            ),
            ListingEntity(
                id = "sample_electrical",
                sellerId = "community_electric",
                sellerName = "Metro Spark Electrical",
                sellerAccountType = AccountType.BUSINESS.name,
                businessId = "community_electric",
                title = "Licensed Home Electrical & Smart Lighting Install",
                description = "Same-week residential dimmer upgrades, EV charger prep, and ceiling fixture installations across the metro.",
                category = ListingCategory.SERVICES.name,
                price = 95.0,
                priceType = PriceType.HOURLY.name,
                locationName = "Downtown District",
                attributes = mapOf("pricingModel" to "Hourly", "availability" to "Weekdays", "experience" to "9+ yrs licensed"),
                tags = listOf("electrician", "lighting", "home-repair"),
                seoSlug = "licensed-home-electrical-smart-lighting-install",
                promotionTier = PromotionTier.SPOTLIGHT.name,
                promoted = true,
                premiumPaymentMode = PremiumPaymentMode.ONE_TIME_PAID.name,
                oneTimePaidAmount = 4.99,
                status = ListingStatus.ACTIVE.name,
                inquiriesCount = 1L,
                latitude = 37.7812,
                longitude = -122.4110,
                sellerVerified = true,
                sellerRating = 4.3,
                sellerReviewCount = 3,
                sellerLastSeenAtMillis = electricLastSeen,
                createdAtMillis = baseNow - 20_000L,
                updatedAtMillis = baseNow - 20_000L
            ),
            ListingEntity(
                id = "sample_ebike",
                sellerId = "community_cycles",
                sellerName = "Sam Rivera",
                sellerAccountType = AccountType.PERSONAL.name,
                businessId = null,
                title = "2023 Commuter Cargo E-Bike · Low Miles",
                description = "Bosch mid-drive electric cargo bike with front basket, hydraulic disc brakes, and dual battery rack.",
                category = ListingCategory.VEHICLES.name,
                price = 1650.0,
                priceType = PriceType.FIXED.name,
                locationName = "Riverside",
                attributes = mapOf("fuelType" to "Electric", "year" to "2023", "mileage" to "310 mi"),
                tags = listOf("ebike", "cargo-bike", "commuter"),
                seoSlug = "2023-commuter-cargo-e-bike-low-miles",
                promotionTier = PromotionTier.NONE.name,
                promoted = false,
                premiumPaymentMode = PremiumPaymentMode.NONE.name,
                oneTimePaidAmount = 0.0,
                status = ListingStatus.ACTIVE.name,
                inquiriesCount = 0L,
                latitude = 37.7689,
                longitude = -122.4290,
                sellerVerified = false,
                sellerRating = 3.5,
                sellerReviewCount = 2,
                sellerLastSeenAtMillis = cyclesLastSeen,
                createdAtMillis = baseNow - 30_000L,
                updatedAtMillis = baseNow - 30_000L
            ),
            ListingEntity(
                id = "sample_studio_loft",
                sellerId = "community_cycles",
                sellerName = "Sam Rivera",
                sellerAccountType = AccountType.PERSONAL.name,
                businessId = null,
                title = "Sunlit Garden Studio Loft · Quiet Courtyard",
                description = "Bright detached backyard studio with kitchenette, high ceilings, skylight, and private patio entrance.",
                category = ListingCategory.HOUSING.name,
                price = 1480.0,
                priceType = PriceType.FIXED.name,
                locationName = "Northside Heights",
                attributes = mapOf("bedrooms" to "Studio", "leaseTerm" to "1 Year", "furnished" to "Partial"),
                tags = listOf("studio", "rental", "courtyard"),
                seoSlug = "sunlit-garden-studio-loft-quiet-courtyard",
                promotionTier = PromotionTier.NONE.name,
                promoted = false,
                premiumPaymentMode = PremiumPaymentMode.NONE.name,
                oneTimePaidAmount = 0.0,
                status = ListingStatus.ACTIVE.name,
                inquiriesCount = 0L,
                latitude = 37.7914,
                longitude = -122.4085,
                sellerVerified = false,
                sellerRating = 3.5,
                sellerReviewCount = 2,
                sellerLastSeenAtMillis = cyclesLastSeen,
                createdAtMillis = baseNow - 40_000L,
                updatedAtMillis = baseNow - 40_000L
            ),
            ListingEntity(
                id = "sample_plant_swap",
                sellerId = "community_artisan",
                sellerName = "Artisan Woodworks Studio",
                sellerAccountType = AccountType.BUSINESS.name,
                businessId = "community_artisan",
                title = "Saturday Neighborhood Seed & Plant Swap",
                description = "Bring cuttings, pots, or garden tools to swap with neighbors at the Maple District pavilion. Free coffee!",
                category = ListingCategory.COMMUNITY.name,
                price = 0.0,
                priceType = PriceType.FREE.name,
                locationName = "Maple District",
                attributes = mapOf("eventType" to "Free Swap", "rsvpMode" to "Open to All", "schedule" to "Sat 9:30 AM · Maple Pavilion"),
                tags = listOf("gardening", "community", "free-swap"),
                seoSlug = "saturday-neighborhood-seed-plant-swap",
                promotionTier = PromotionTier.NONE.name,
                promoted = false,
                premiumPaymentMode = PremiumPaymentMode.NONE.name,
                oneTimePaidAmount = 0.0,
                status = ListingStatus.ACTIVE.name,
                inquiriesCount = 0L,
                latitude = 37.7751,
                longitude = -122.4150,
                sellerVerified = true,
                sellerRating = 4.7,
                sellerReviewCount = 3,
                sellerLastSeenAtMillis = artisanLastSeen,
                createdAtMillis = baseNow - 50_000L,
                updatedAtMillis = baseNow - 50_000L
            )
        )
        dao.upsertListings(initialListings)
    }

    private suspend fun getOrCreateLocalProfile(fallbackName: String = "Local Neighbor"): SellerProfileEntity {
        val existing = dao.getSellerProfile(localUserId)
        if (existing != null) return existing
        val now = System.currentTimeMillis()
        val cleanName = fallbackName.trim().take(60).ifBlank { "Local Neighbor" }
        val created = SellerProfileEntity(
            userId = localUserId,
            displayName = if (cleanName.length < 2) "Neighbor" else cleanName,
            bio = "Active local buyer & seller on TradePost.",
            neighborhood = "Downtown District",
            accountType = AccountType.PERSONAL.name,
            monetizationPlan = MonetizationPlan.FREE.name,
            promoCredits = 3L,
            responseRate = "Usually replies in < 1 hr",
            verified = false,
            verificationMethod = "Unverified Account",
            ratingAverage = 5.0,
            reviewCount = 1,
            positiveCount = 1,
            negativeCount = 0,
            latitude = 37.7749,
            longitude = -122.4194,
            lastSeenAtMillis = now,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        dao.upsertSellerProfile(created)
        return created
    }

    override suspend fun updateSellerProfile(
        displayName: String,
        bio: String,
        neighborhood: String,
        responseRate: String,
        latitude: Double?,
        longitude: Double?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanName = displayName.trim().take(60)
            require(cleanName.length >= 2) { "Display name must be at least 2 characters" }
            val cleanHood = neighborhood.trim().take(80)
            require(cleanHood.isNotEmpty()) { "Neighborhood is required" }

            val now = System.currentTimeMillis()
            val current = getOrCreateLocalProfile(cleanName)
            val updatedProfile = current.copy(
                displayName = cleanName,
                bio = bio.trim().take(300),
                neighborhood = cleanHood,
                responseRate = responseRate.trim().take(50).ifBlank { "Usually replies quickly" },
                latitude = latitude ?: current.latitude,
                longitude = longitude ?: current.longitude,
                lastSeenAtMillis = now,
                updatedAtMillis = now
            )
            dao.upsertSellerProfile(updatedProfile)

            val activeBiz = dao.getBusinessPage(localUserId)?.takeIf {
                updatedProfile.accountType == AccountType.BUSINESS.name && it.active
            }
            if (activeBiz == null) {
                val ownListings = dao.getListingsBySeller(localUserId)
                if (ownListings.isNotEmpty()) {
                    dao.upsertListings(
                        ownListings.map {
                            it.copy(
                                sellerName = cleanName,
                                sellerLastSeenAtMillis = now
                            )
                        }
                    )
                }
            }
        }
    }

    override suspend fun setSellerVerification(
        verified: Boolean,
        verificationMethod: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val now = System.currentTimeMillis()
            val cleanMethod = verificationMethod.trim().take(80)
                .ifBlank { if (verified) "Verified Neighborhood ID" else "Unverified Account" }
            val current = getOrCreateLocalProfile()
            dao.upsertSellerProfile(
                current.copy(
                    verified = verified,
                    verificationMethod = cleanMethod,
                    lastSeenAtMillis = now,
                    updatedAtMillis = now
                )
            )
            dao.getBusinessPage(localUserId)?.let { biz ->
                dao.upsertBusinessPage(
                    biz.copy(
                        verified = verified,
                        lastSeenAtMillis = now,
                        updatedAtMillis = now
                    )
                )
            }
            val ownListings = dao.getListingsBySeller(localUserId)
            if (ownListings.isNotEmpty()) {
                dao.upsertListings(
                    ownListings.map {
                        it.copy(
                            sellerVerified = verified,
                            sellerLastSeenAtMillis = now,
                            updatedAtMillis = now
                        )
                    }
                )
            }
        }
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
        longitude: Double?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanName = businessName.trim().take(80)
            require(cleanName.length >= 2) { "Business name must be at least 2 characters" }
            val cleanHood = neighborhood.trim().take(80)
            require(cleanHood.isNotEmpty()) { "Neighborhood is required" }
            val cleanTags = serviceTags.map { it.trim().take(40) }.filter { it.isNotEmpty() }.take(8)
            val now = System.currentTimeMillis()
            val existing = dao.getBusinessPage(localUserId)
            val profile = getOrCreateLocalProfile(cleanName)

            dao.upsertBusinessPage(
                BusinessPageEntity(
                    id = localUserId,
                    ownerId = localUserId,
                    businessName = cleanName,
                    tagline = tagline.trim().take(120),
                    description = description.trim().take(600),
                    categoryFocus = categoryFocus.name,
                    neighborhood = cleanHood,
                    hoursText = hoursText.trim().take(80),
                    websiteOrHandle = websiteOrHandle.trim().take(120),
                    seoSlug = toSeoSlug(cleanName),
                    serviceTags = cleanTags,
                    active = active,
                    planTier = currentPlan.name,
                    verified = profile.verified,
                    ratingAverage = profile.ratingAverage,
                    reviewCount = profile.reviewCount,
                    positiveCount = profile.positiveCount,
                    negativeCount = profile.negativeCount,
                    latitude = latitude ?: existing?.latitude ?: profile.latitude,
                    longitude = longitude ?: existing?.longitude ?: profile.longitude,
                    lastSeenAtMillis = now,
                    createdAtMillis = existing?.createdAtMillis ?: now,
                    updatedAtMillis = now
                )
            )

            dao.upsertSellerProfile(
                profile.copy(
                    accountType = if (active) AccountType.BUSINESS.name else AccountType.PERSONAL.name,
                    latitude = latitude ?: profile.latitude,
                    longitude = longitude ?: profile.longitude,
                    lastSeenAtMillis = now,
                    updatedAtMillis = now
                )
            )

            val ownListings = dao.getListingsBySeller(localUserId)
            if (ownListings.isNotEmpty()) {
                val nextSellerName = if (active) cleanName else profile.displayName
                val nextAccountType = if (active) AccountType.BUSINESS.name else AccountType.PERSONAL.name
                val nextBizId = if (active) localUserId else null
                dao.upsertListings(
                    ownListings.map {
                        it.copy(
                            sellerName = nextSellerName,
                            sellerAccountType = nextAccountType,
                            businessId = nextBizId,
                            sellerLastSeenAtMillis = now
                        )
                    }
                )
            }
        }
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
        longitude: Double?
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = sanitizeListingInput(title, description, price, priceType, locationName, attributes, tags)
            val profile = getOrCreateLocalProfile(sellerProfile.displayName)
            val activeBiz = businessPage?.takeIf {
                profile.accountType == AccountType.BUSINESS.name && it.active
            }
            val sellerName = (activeBiz?.businessName ?: profile.displayName).trim().take(60).ifBlank { "Local Neighbor" }

            val effectiveTier: PromotionTier
            val paymentMode: PremiumPaymentMode
            val oneTimeAmount: Double
            when {
                promotionTier == PromotionTier.NONE -> {
                    effectiveTier = PromotionTier.NONE
                    paymentMode = PremiumPaymentMode.NONE
                    oneTimeAmount = 0.0
                }
                payOneTime -> {
                    effectiveTier = promotionTier
                    paymentMode = PremiumPaymentMode.ONE_TIME_PAID
                    oneTimeAmount = promotionTier.oneTimePriceUsd
                }
                profile.promoCredits >= promotionTier.creditCost -> {
                    effectiveTier = promotionTier
                    paymentMode = PremiumPaymentMode.PLAN_CREDIT
                    oneTimeAmount = 0.0
                }
                else -> {
                    error("Not enough plan boost credits. Use One-Time Extra upgrade or upgrade your plan.")
                }
            }

            val now = System.currentTimeMillis()
            val newId = "local_${UUID.randomUUID().toString().take(12)}"
            dao.upsertListing(
                ListingEntity(
                    id = newId,
                    sellerId = localUserId,
                    sellerName = sellerName,
                    sellerAccountType = if (activeBiz != null) AccountType.BUSINESS.name else AccountType.PERSONAL.name,
                    businessId = if (activeBiz != null) localUserId else null,
                    title = clean.title,
                    description = clean.description,
                    category = category.name,
                    price = clean.price,
                    priceType = priceType.name,
                    locationName = clean.locationName,
                    attributes = clean.attributes,
                    tags = clean.tags,
                    seoSlug = clean.seoSlug,
                    promotionTier = effectiveTier.name,
                    promoted = effectiveTier != PromotionTier.NONE,
                    premiumPaymentMode = paymentMode.name,
                    oneTimePaidAmount = oneTimeAmount,
                    status = ListingStatus.ACTIVE.name,
                    inquiriesCount = 0L,
                    latitude = latitude ?: profile.latitude,
                    longitude = longitude ?: profile.longitude,
                    sellerVerified = profile.verified,
                    sellerRating = profile.ratingAverage,
                    sellerReviewCount = profile.reviewCount,
                    sellerLastSeenAtMillis = now,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )

            dao.upsertSellerProfile(
                profile.copy(
                    promoCredits = if (paymentMode == PremiumPaymentMode.PLAN_CREDIT) {
                        (profile.promoCredits - effectiveTier.creditCost).coerceAtLeast(0L)
                    } else {
                        profile.promoCredits
                    },
                    lastSeenAtMillis = now,
                    updatedAtMillis = now
                )
            )
            newId
        }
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
        longitude: Double?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val existing = dao.getListingById(listingId) ?: error("Listing not found")
            val clean = sanitizeListingInput(title, description, price, priceType, locationName, attributes, tags)
            val now = System.currentTimeMillis()
            dao.upsertListing(
                existing.copy(
                    title = clean.title,
                    description = clean.description,
                    category = category.name,
                    price = clean.price,
                    priceType = priceType.name,
                    locationName = clean.locationName,
                    attributes = clean.attributes,
                    tags = clean.tags,
                    seoSlug = clean.seoSlug,
                    status = status.name,
                    latitude = latitude ?: existing.latitude,
                    longitude = longitude ?: existing.longitude,
                    sellerLastSeenAtMillis = now,
                    updatedAtMillis = now
                )
            )
        }
    }

    override suspend fun promoteListing(
        listingId: String,
        tier: PromotionTier,
        sellerProfile: SellerProfile,
        payOneTime: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(tier != PromotionTier.NONE) { "Select a promotion tier" }
            val profile = getOrCreateLocalProfile(sellerProfile.displayName)
            if (!payOneTime) {
                require(profile.promoCredits >= tier.creditCost) {
                    "Not enough plan boost credits. Choose Pay One-Time Extra or switch plans."
                }
            }
            val existing = dao.getListingById(listingId) ?: error("Listing not found")
            val now = System.currentTimeMillis()
            val mode = if (payOneTime) PremiumPaymentMode.ONE_TIME_PAID else PremiumPaymentMode.PLAN_CREDIT
            val paid = if (payOneTime) tier.oneTimePriceUsd else 0.0
            dao.upsertListing(
                existing.copy(
                    promotionTier = tier.name,
                    promoted = true,
                    premiumPaymentMode = mode.name,
                    oneTimePaidAmount = paid,
                    updatedAtMillis = now
                )
            )
            dao.upsertSellerProfile(
                profile.copy(
                    promoCredits = if (!payOneTime) (profile.promoCredits - tier.creditCost).coerceAtLeast(0L) else profile.promoCredits,
                    lastSeenAtMillis = now,
                    updatedAtMillis = now
                )
            )
        }
    }

    override suspend fun markListingSold(listingId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val existing = dao.getListingById(listingId) ?: error("Listing not found")
            dao.upsertListing(
                existing.copy(
                    status = ListingStatus.SOLD.name,
                    promoted = false,
                    promotionTier = PromotionTier.NONE.name,
                    premiumPaymentMode = PremiumPaymentMode.NONE.name,
                    oneTimePaidAmount = 0.0,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    override suspend fun deleteListing(listingId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            dao.deleteListingById(listingId)
            dao.deleteSavedListing(localUserId, listingId)
        }
    }

    override suspend fun selectMonetizationPlan(
        plan: MonetizationPlan,
        currentCredits: Long,
        hasBusinessPage: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val profile = getOrCreateLocalProfile()
            val now = System.currentTimeMillis()
            val newCredits = (profile.promoCredits + plan.bonusCredits).coerceAtMost(1000L)
            dao.upsertSellerProfile(
                profile.copy(
                    monetizationPlan = plan.name,
                    promoCredits = newCredits,
                    lastSeenAtMillis = now,
                    updatedAtMillis = now
                )
            )
            if (hasBusinessPage) {
                dao.getBusinessPage(localUserId)?.let { biz ->
                    dao.upsertBusinessPage(
                        biz.copy(
                            planTier = plan.name,
                            lastSeenAtMillis = now,
                            updatedAtMillis = now
                        )
                    )
                }
            }
        }
    }

    override suspend fun submitProfileReview(
        targetUserId: String,
        reviewerName: String,
        rating: Int,
        sentiment: ReviewSentiment,
        comment: String,
        listingTitle: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(targetUserId != localUserId) { "You cannot review your own profile." }
            val cleanComment = comment.trim().take(400)
            require(cleanComment.length >= 3) { "Review comment must be at least 3 characters" }
            val clampedRating = rating.coerceIn(1, 5)
            val cleanReviewer = reviewerName.trim().take(60).ifBlank { "Local Buyer" }
            val now = System.currentTimeMillis()

            dao.insertReview(
                ProfileReviewEntity(
                    id = "rev_${UUID.randomUUID().toString().take(12)}",
                    targetUserId = targetUserId,
                    reviewerId = localUserId,
                    reviewerName = cleanReviewer,
                    rating = clampedRating,
                    sentiment = sentiment.name,
                    comment = cleanComment,
                    listingTitle = listingTitle.trim().take(100),
                    createdAtMillis = now
                )
            )

            val allReviews = dao.getReviewsForUserOnce(targetUserId)
            val totalCount = allReviews.size
            val posCount = allReviews.count { it.sentiment == ReviewSentiment.POSITIVE.name }
            val negCount = allReviews.count { it.sentiment == ReviewSentiment.NEGATIVE.name }
            val avg = if (totalCount > 0) {
                ((allReviews.sumOf { it.rating }.toDouble() / totalCount) * 10.0).roundToInt() / 10.0
            } else 0.0

            dao.getSellerProfile(targetUserId)?.let { targetSeller ->
                dao.upsertSellerProfile(
                    targetSeller.copy(
                        ratingAverage = avg,
                        reviewCount = totalCount,
                        positiveCount = posCount,
                        negativeCount = negCount,
                        updatedAtMillis = now
                    )
                )
            }

            dao.getBusinessPage(targetUserId)?.let { targetBiz ->
                dao.upsertBusinessPage(
                    targetBiz.copy(
                        ratingAverage = avg,
                        reviewCount = totalCount,
                        positiveCount = posCount,
                        negativeCount = negCount,
                        updatedAtMillis = now
                    )
                )
            }

            val targetListings = dao.getListingsBySeller(targetUserId)
            if (targetListings.isNotEmpty()) {
                dao.upsertListings(
                    targetListings.map {
                        it.copy(
                            sellerRating = avg,
                            sellerReviewCount = totalCount
                        )
                    }
                )
            }
        }
    }

    override suspend fun toggleSaveListing(listing: Listing, currentlySaved: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (currentlySaved) {
                    dao.deleteSavedListing(localUserId, listing.id)
                } else {
                    dao.upsertSavedListing(
                        SavedListingEntity(
                            listingId = listing.id,
                            userId = localUserId,
                            title = listing.title.take(100),
                            price = listing.price,
                            priceType = listing.priceType,
                            category = listing.category,
                            sellerName = listing.sellerName.take(60),
                            locationName = listing.locationName.take(80),
                            savedAtMillis = System.currentTimeMillis()
                        )
                    )
                }
            }
        }

    override suspend fun startOrSendInitialInquiry(
        listing: Listing,
        buyerName: String,
        initialMessage: String,
        offerAmount: Double?
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(listing.sellerId != localUserId) { "Cannot message yourself on your own listing." }
            val cleanText = initialMessage.trim().take(500)
            require(cleanText.isNotEmpty()) { "Message cannot be empty" }
            val cleanBuyerName = buyerName.trim().take(60).ifBlank { "Local Buyer" }
            val cleanOffer = offerAmount?.takeIf { it >= 0.0 }?.coerceAtMost(10_000_000.0)
            val convId = "${listing.id}_$localUserId"
            val now = System.currentTimeMillis()
            val participants = listOf(localUserId, listing.sellerId)
            val existingConv = dao.getConversationById(convId)

            dao.upsertConversation(
                ConversationEntity(
                    id = convId,
                    listingId = listing.id,
                    listingTitle = listing.title.take(100),
                    listingPriceLabel = listing.formattedPrice.take(40),
                    listingCategory = listing.category,
                    sellerId = listing.sellerId,
                    sellerName = listing.sellerName.take(60),
                    buyerId = localUserId,
                    buyerName = cleanBuyerName,
                    participantUids = participants,
                    lastMessageText = cleanText,
                    lastSenderId = localUserId,
                    offerAmount = cleanOffer ?: existingConv?.offerAmount,
                    createdAtMillis = existingConv?.createdAtMillis ?: now,
                    updatedAtMillis = now
                )
            )

            dao.insertMessage(
                ChatMessageEntity(
                    id = "msg_${UUID.randomUUID().toString().take(12)}",
                    conversationId = convId,
                    senderId = localUserId,
                    senderName = cleanBuyerName,
                    text = cleanText,
                    offerPrice = cleanOffer,
                    participantUids = participants,
                    createdAtMillis = now
                )
            )
            convId
        }
    }

    override suspend fun sendMessage(
        conversation: Conversation,
        senderName: String,
        text: String,
        offerPrice: Double?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanText = text.trim().take(500)
            require(cleanText.isNotEmpty()) { "Message cannot be empty" }
            val cleanSender = senderName.trim().take(60).ifBlank { "Member" }
            val cleanOffer = offerPrice?.takeIf { it >= 0.0 }?.coerceAtMost(10_000_000.0)
            val now = System.currentTimeMillis()
            val existingConv = dao.getConversationById(conversation.id)

            dao.insertMessage(
                ChatMessageEntity(
                    id = "msg_${UUID.randomUUID().toString().take(12)}",
                    conversationId = conversation.id,
                    senderId = localUserId,
                    senderName = cleanSender,
                    text = cleanText,
                    offerPrice = cleanOffer,
                    participantUids = conversation.participantUids,
                    createdAtMillis = now
                )
            )

            if (existingConv != null) {
                dao.upsertConversation(
                    existingConv.copy(
                        lastMessageText = cleanText,
                        lastSenderId = localUserId,
                        offerAmount = cleanOffer ?: existingConv.offerAmount,
                        updatedAtMillis = now
                    )
                )
            }
        }
    }

    override suspend fun seedStarterCatalog(
        sellerProfile: SellerProfile,
        businessPage: BusinessPage?
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val profile = getOrCreateLocalProfile(sellerProfile.displayName)
            val activeBiz = businessPage?.takeIf {
                profile.accountType == AccountType.BUSINESS.name && it.active
            }
            val sellerName = (activeBiz?.businessName ?: profile.displayName).trim().take(60).ifBlank { "Local Neighbor" }
            val now = System.currentTimeMillis()
            val starterItems = listOf(
                Triple("Artisan Espresso Machine · Brass", ListingCategory.PRODUCTS, 340.0) to PriceType.NEGOTIABLE,
                Triple("Local Garden Design & Seasonal Pruning", ListingCategory.SERVICES, 65.0) to PriceType.HOURLY,
                Triple("2020 Folding City Commuter Bike", ListingCategory.VEHICLES, 380.0) to PriceType.FIXED,
                Triple("Bright Garden Guest Studio · Month-to-Month", ListingCategory.HOUSING, 1250.0) to PriceType.FIXED,
                Triple("Weekend Tool Library & Repair Meetup", ListingCategory.COMMUNITY, 0.0) to PriceType.FREE
            )
            val entities = starterItems.mapIndexed { idx, (triple, priceType) ->
                val (title, cat, price) = triple
                ListingEntity(
                    id = "local_seed_${now}_$idx",
                    sellerId = localUserId,
                    sellerName = sellerName,
                    sellerAccountType = if (activeBiz != null) AccountType.BUSINESS.name else AccountType.PERSONAL.name,
                    businessId = if (activeBiz != null) localUserId else null,
                    title = title,
                    description = "Ready for local neighborhood pickup or scheduling in ${profile.neighborhood}.",
                    category = cat.name,
                    price = price,
                    priceType = priceType.name,
                    locationName = profile.neighborhood.ifBlank { "Downtown District" },
                    attributes = emptyMap(),
                    tags = listOf(cat.shortLabel.lowercase(), "local"),
                    seoSlug = toSeoSlug(title),
                    promotionTier = PromotionTier.NONE.name,
                    promoted = false,
                    premiumPaymentMode = PremiumPaymentMode.NONE.name,
                    oneTimePaidAmount = 0.0,
                    status = ListingStatus.ACTIVE.name,
                    inquiriesCount = 0L,
                    latitude = profile.latitude,
                    longitude = profile.longitude,
                    sellerVerified = profile.verified,
                    sellerRating = profile.ratingAverage,
                    sellerReviewCount = profile.reviewCount,
                    sellerLastSeenAtMillis = now,
                    createdAtMillis = now + idx,
                    updatedAtMillis = now + idx
                )
            }
            dao.upsertListings(entities)
            entities.size
        }
    }
}

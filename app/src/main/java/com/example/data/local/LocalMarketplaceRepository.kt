package com.example.data.local

import com.example.data.ListingsPageResult
import com.example.data.MarketplaceDataSource
import com.example.data.sanitizeListingInput
import com.example.model.AccountType
import com.example.model.BlockedUser
import com.example.model.BoostGuaranteePolicy
import com.example.model.BusinessPage
import com.example.model.BusinessRegistrationDetails
import com.example.model.BusinessRegistrationHelper
import com.example.model.CarryabilityTier
import com.example.model.CategorySelection
import com.example.model.ChatMessage
import com.example.model.CheckoutItemType
import com.example.model.CheckoutReceipt
import com.example.model.Conversation
import com.example.model.EscrowOrder
import com.example.model.EscrowStatus
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.model.ListingComment
import com.example.model.ListingStatus
import com.example.model.LocationPrivacyHelper
import com.example.model.MarketplaceCategories
import com.example.model.MarketplaceRegions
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
import com.example.model.SavedListing
import com.example.model.SellerProfile
import com.example.model.VerificationMethodOption
import com.example.model.VerificationRequest
import com.example.model.toSeoSlug
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.Locale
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

    override fun observeActiveListingsPaged(limit: Int): Flow<List<Listing>> =
        dao.observeActiveListingsPaged(limit.coerceIn(10, 200)).map { rows -> rows.map { it.toModel() } }

    override suspend fun fetchActiveListingsPage(
        pageSize: Int,
        afterCursor: String?
    ): Result<ListingsPageResult> = withContext(Dispatchers.IO) {
        runCatching {
            val bounded = pageSize.coerceIn(1, 50)
            val all = dao.getActiveListingsPage(limit = 300, offset = 0).map { it.toModel() }
            val slice = if (afterCursor.isNullOrBlank()) {
                all
            } else {
                val idx = all.indexOfFirst { it.id == afterCursor }
                if (idx >= 0) all.drop(idx + 1) else emptyList()
            }
            val items = slice.take(bounded)
            ListingsPageResult(
                items = items,
                hasMore = slice.size > bounded,
                nextCursor = items.lastOrNull()?.id
            )
        }
    }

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

    override fun observeListingComments(listingId: String): Flow<List<ListingComment>> =
        dao.observeListingComments(listingId).map { rows -> rows.map { it.toModel() } }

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

    override fun observeBlockedUsers(userId: String): Flow<List<BlockedUser>> =
        dao.observeBlockedUsers(userId).map { rows -> rows.map { it.toModel() } }

    override fun observeVerificationRequests(userId: String): Flow<List<VerificationRequest>> =
        dao.observeVerificationRequests(userId).map { rows -> rows.map { it.toModel() } }

    override fun observeCheckoutReceipts(userId: String): Flow<List<com.example.model.CheckoutReceipt>> =
        dao.observeCheckoutReceipts(userId).map { rows -> rows.map { it.toModel() } }

    override fun observeEscrowOrders(userId: String): Flow<List<EscrowOrder>> =
        dao.observeAllEscrowOrders().map { rows ->
            rows.filter { userId in it.participantUids }.map { it.toModel() }
        }

    override fun observeAllDisputedOrders(): Flow<List<EscrowOrder>> =
        dao.observeAllEscrowOrders().map { rows ->
            rows.filter { it.status == EscrowStatus.DISPUTED.name }.map { it.toModel() }
        }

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
                    val defaultCountry = MarketplaceRegions.defaultCountry()
                    val defaultState = defaultCountry.states.firstOrNull()?.name.orEmpty()
                    dao.upsertSellerProfile(
                        SellerProfileEntity(
                            userId = localUserId,
                            displayName = cleanName,
                            bio = "Active local buyer & seller on LocalTrust.",
                            neighborhood = "${defaultCountry.defaultCity}, ${defaultCountry.name}",
                            countryCode = defaultCountry.code,
                            countryName = defaultCountry.name,
                            state = defaultState,
                            city = defaultCountry.defaultCity,
                            locality = "",
                            accountType = AccountType.PERSONAL.name,
                            monetizationPlan = MonetizationPlan.FREE.name,
                            promoCredits = 3L,
                            responseRate = "Usually replies in < 1 hr",
                            verified = false,
                            verificationMethod = "Unverified Account",
                            ratingAverage = 0.0,
                            reviewCount = 0,
                            positiveCount = 0,
                            negativeCount = 0,
                            latitude = null,
                            longitude = null,
                            lastSeenAtMillis = now,
                            createdAtMillis = now,
                            updatedAtMillis = now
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
            if (!profile.showLastSeen) return@runCatching
            dao.upsertSellerProfile(profile.copy(lastSeenAtMillis = now))
            dao.getBusinessPage(localUserId)?.let { biz ->
                dao.upsertBusinessPage(biz.copy(lastSeenAtMillis = now))
            }
            Unit
        }
    }

    private suspend fun seedCommunityMarketplace(baseNow: Long) {
        val artisanLastSeen = baseNow - 4L * 60_000L
        val electricLastSeen = baseNow - 35L * 60_000L
        val cyclesLastSeen = baseNow - 2L * 3_600_000L
        val myLastSeen = baseNow - 18L * 60_000L
        val nordicLastSeen = baseNow - 45L * 60_000L

        val communitySellers = listOf(
            SellerProfileEntity(
                userId = "community_artisan",
                displayName = "Berliner Holzwerk Studio",
                bio = "Handcrafted solid oak furniture & studio workbenches built in Kreuzberg.",
                neighborhood = "Kreuzberg, Berlin",
                countryCode = "DE",
                countryName = "Germany",
                state = "Berlin",
                city = "Berlin",
                locality = "Kreuzberg",
                accountType = AccountType.BUSINESS.name,
                monetizationPlan = MonetizationPlan.PRO_BUSINESS.name,
                promoCredits = 5L,
                responseRate = "Replies in ~20 min",
                verified = true,
                verificationMethod = "Verified Workshop & EU VAT ID",
                ratingAverage = 4.7,
                reviewCount = 3,
                positiveCount = 3,
                negativeCount = 0,
                latitude = 52.4986,
                longitude = 13.4034,
                lastSeenAtMillis = artisanLastSeen,
                createdAtMillis = baseNow - 5_000_000L,
                updatedAtMillis = artisanLastSeen
            ),
            SellerProfileEntity(
                userId = "community_uk_cycles",
                displayName = "Camden Cycle & Fix",
                bio = "Refurbished folding commuters, Bosch e-bikes, and precision bike servicing in London.",
                neighborhood = "Shoreditch, London",
                countryCode = "GB",
                countryName = "United Kingdom",
                state = "England",
                city = "London",
                locality = "Shoreditch",
                accountType = AccountType.BUSINESS.name,
                monetizationPlan = MonetizationPlan.LOCAL_PARTNER.name,
                promoCredits = 10L,
                responseRate = "Replies in < 1 hr",
                verified = true,
                verificationMethod = "UK Companies House Verified",
                ratingAverage = 4.5,
                reviewCount = 2,
                positiveCount = 2,
                negativeCount = 0,
                latitude = 51.5246,
                longitude = -0.0780,
                lastSeenAtMillis = electricLastSeen,
                createdAtMillis = baseNow - 4_000_000L,
                updatedAtMillis = electricLastSeen
            ),
            SellerProfileEntity(
                userId = "community_my_home",
                displayName = "Bangsar Living & Tech",
                bio = "Quality teak homeware, inverter aircond servicing, and Klang Valley rentals.",
                neighborhood = "Bangsar, Kuala Lumpur",
                countryCode = "MY",
                countryName = "Malaysia",
                state = "Kuala Lumpur",
                city = "Kuala Lumpur",
                locality = "Bangsar",
                accountType = AccountType.BUSINESS.name,
                monetizationPlan = MonetizationPlan.PRO_BUSINESS.name,
                promoCredits = 6L,
                responseRate = "Replies in ~15 min",
                verified = true,
                verificationMethod = "SSM Registered Malaysia",
                ratingAverage = 5.0,
                reviewCount = 2,
                positiveCount = 2,
                negativeCount = 0,
                latitude = 3.1286,
                longitude = 101.6710,
                lastSeenAtMillis = myLastSeen,
                createdAtMillis = baseNow - 3_500_000L,
                updatedAtMillis = myLastSeen
            ),
            SellerProfileEntity(
                userId = "community_se_studio",
                displayName = "Södermalm Design Studio",
                bio = "Scandinavian birch furniture, ergonomic desks, and local Stockholm swaps.",
                neighborhood = "Södermalm, Stockholm",
                countryCode = "SE",
                countryName = "Sweden",
                state = "Stockholm County",
                city = "Stockholm",
                locality = "Södermalm",
                accountType = AccountType.BUSINESS.name,
                monetizationPlan = MonetizationPlan.PRO_BUSINESS.name,
                promoCredits = 5L,
                responseRate = "Replies in < 1 hr",
                verified = true,
                verificationMethod = "Swedish BankID & Org.nr Verified",
                ratingAverage = 5.0,
                reviewCount = 1,
                positiveCount = 1,
                negativeCount = 0,
                latitude = 59.3171,
                longitude = 18.0686,
                lastSeenAtMillis = nordicLastSeen,
                createdAtMillis = baseNow - 3_200_000L,
                updatedAtMillis = nordicLastSeen
            ),
            SellerProfileEntity(
                userId = "community_no_spark",
                displayName = "Oslo Fjord & Spark",
                bio = "EV home chargers, outdoor touring gear, and Nordic sports equipment.",
                neighborhood = "Grünerløkka, Oslo",
                countryCode = "NO",
                countryName = "Norway",
                state = "Oslo",
                city = "Oslo",
                locality = "Grünerløkka",
                accountType = AccountType.BUSINESS.name,
                monetizationPlan = MonetizationPlan.LOCAL_PARTNER.name,
                promoCredits = 8L,
                responseRate = "Replies same day",
                verified = true,
                verificationMethod = "Brønnøysund Verified",
                ratingAverage = 5.0,
                reviewCount = 1,
                positiveCount = 1,
                negativeCount = 0,
                latitude = 59.9225,
                longitude = 10.7586,
                lastSeenAtMillis = cyclesLastSeen,
                createdAtMillis = baseNow - 3_100_000L,
                updatedAtMillis = cyclesLastSeen
            ),
            SellerProfileEntity(
                userId = "community_fi_nordic",
                displayName = "Kallio Sauna & Craft",
                bio = "Finnish birch design pieces, sauna electrical care, and Helsinki commuter bikes.",
                neighborhood = "Kallio, Helsinki",
                countryCode = "FI",
                countryName = "Finland",
                state = "Uusimaa",
                city = "Helsinki",
                locality = "Kallio",
                accountType = AccountType.BUSINESS.name,
                monetizationPlan = MonetizationPlan.PRO_BUSINESS.name,
                promoCredits = 5L,
                responseRate = "Replies in ~30 min",
                verified = true,
                verificationMethod = "YTJ Finland Business ID",
                ratingAverage = 5.0,
                reviewCount = 1,
                positiveCount = 1,
                negativeCount = 0,
                latitude = 60.1841,
                longitude = 24.9503,
                lastSeenAtMillis = nordicLastSeen,
                createdAtMillis = baseNow - 2_900_000L,
                updatedAtMillis = nordicLastSeen
            ),
            SellerProfileEntity(
                userId = "community_cycles",
                displayName = "Samira Lindqvist",
                bio = "Neighborhood cyclist and EU/Nordic traveler sharing bikes and flat sublets.",
                neighborhood = "Schwabing, Munich",
                countryCode = "DE",
                countryName = "Germany",
                state = "Bavaria",
                city = "Munich",
                locality = "Schwabing",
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
                latitude = 48.1610,
                longitude = 11.5860,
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
                businessName = "Berliner Holzwerk Studio",
                tagline = "Heirloom joinery & custom studio tables in Berlin",
                description = "Small-batch furniture workshop crafting white oak desks, shelving, and refinished pieces.",
                categoryFocus = ListingCategory.PRODUCTS.name,
                neighborhood = "Kreuzberg, Berlin",
                countryCode = "DE",
                countryName = "Germany",
                state = "Berlin",
                city = "Berlin",
                locality = "Kreuzberg",
                hoursText = "Tue–Sat · 9am – 6pm",
                returnPolicy = "14-day workshop return policy",
                invoiceAvailable = true,
                registrationNumber = "HRB 214890 B",
                yearEstablished = "2018",
                legalEntityType = "LLC / Ltd. / GmbH",
                vatOrTaxId = "DE318492011",
                businessAddress = "Oranienstraße 142, 10969 Berlin",
                websiteOrHandle = "@berlinerholzwerk.de",
                seoSlug = "berliner-holzwerk-studio",
                serviceTags = listOf("custom-oak", "furniture", "berlin-pickup"),
                active = true,
                planTier = MonetizationPlan.PRO_BUSINESS.name,
                verified = true,
                ratingAverage = 4.7,
                reviewCount = 3,
                positiveCount = 3,
                negativeCount = 0,
                latitude = 52.4986,
                longitude = 13.4034,
                lastSeenAtMillis = artisanLastSeen,
                createdAtMillis = baseNow - 5_000_000L,
                updatedAtMillis = artisanLastSeen
            ),
            BusinessPageEntity(
                id = "community_uk_cycles",
                ownerId = "community_uk_cycles",
                businessName = "Camden Cycle & Fix",
                tagline = "Folding bikes, e-bike tune-ups & commuter gear",
                description = "Same-day commuter bicycle tune-ups and certified pre-owned folding bikes across London.",
                categoryFocus = ListingCategory.VEHICLES.name,
                neighborhood = "Shoreditch, London",
                countryCode = "GB",
                countryName = "United Kingdom",
                state = "England",
                city = "London",
                locality = "Shoreditch",
                hoursText = "Mon–Sat · 8:30am – 6pm",
                returnPolicy = "30-day warranty on certified bikes",
                invoiceAvailable = true,
                registrationNumber = "11984320",
                yearEstablished = "2016",
                legalEntityType = "LLC / Ltd. / GmbH",
                vatOrTaxId = "GB294810221",
                businessAddress = "48 Redchurch St, Shoreditch, London E2 7DP",
                websiteOrHandle = "camdencyclefix.co.uk",
                seoSlug = "camden-cycle-fix",
                serviceTags = listOf("brompton", "ebike-service", "london"),
                active = true,
                planTier = MonetizationPlan.LOCAL_PARTNER.name,
                verified = true,
                ratingAverage = 4.5,
                reviewCount = 2,
                positiveCount = 2,
                negativeCount = 0,
                latitude = 51.5246,
                longitude = -0.0780,
                lastSeenAtMillis = electricLastSeen,
                createdAtMillis = baseNow - 4_000_000L,
                updatedAtMillis = electricLastSeen
            ),
            BusinessPageEntity(
                id = "community_my_home",
                ownerId = "community_my_home",
                businessName = "Bangsar Living & Tech",
                tagline = "Teak furnishings & same-day aircond service in KL & PJ",
                description = "Trusted Klang Valley home specialists for aircond chemical wash, inverter diagnostics, and curated teak pieces.",
                categoryFocus = ListingCategory.SERVICES.name,
                neighborhood = "Bangsar, Kuala Lumpur",
                countryCode = "MY",
                countryName = "Malaysia",
                state = "Kuala Lumpur",
                city = "Kuala Lumpur",
                locality = "Bangsar",
                hoursText = "Daily · 9am – 7pm",
                returnPolicy = "30-day service workmanship guarantee",
                invoiceAvailable = true,
                registrationNumber = "201901028412",
                yearEstablished = "2019",
                legalEntityType = "Retail Store",
                vatOrTaxId = "W10-2401-32001894",
                businessAddress = "18 Jalan Telawi 3, Bangsar, 59100 KL",
                websiteOrHandle = "@bangsarliving.my",
                seoSlug = "bangsar-living-tech",
                serviceTags = listOf("aircond-service", "teak", "klang-valley"),
                active = true,
                planTier = MonetizationPlan.PRO_BUSINESS.name,
                verified = true,
                ratingAverage = 5.0,
                reviewCount = 2,
                positiveCount = 2,
                negativeCount = 0,
                latitude = 3.1286,
                longitude = 101.6710,
                lastSeenAtMillis = myLastSeen,
                createdAtMillis = baseNow - 3_500_000L,
                updatedAtMillis = myLastSeen
            ),
            BusinessPageEntity(
                id = "community_se_studio",
                ownerId = "community_se_studio",
                businessName = "Södermalm Design Studio",
                tagline = "Nordic birch desks & architectural lighting",
                description = "Restored Scandinavian furniture and minimalist studio desks in central Stockholm.",
                categoryFocus = ListingCategory.PRODUCTS.name,
                neighborhood = "Södermalm, Stockholm",
                countryCode = "SE",
                countryName = "Sweden",
                state = "Stockholm County",
                city = "Stockholm",
                locality = "Södermalm",
                hoursText = "Tue–Sat · 10am – 6pm",
                returnPolicy = "14-day showroom exchange policy",
                invoiceAvailable = true,
                registrationNumber = "559124-8821",
                yearEstablished = "2017",
                legalEntityType = "LLC / Ltd. / GmbH",
                vatOrTaxId = "SE559124882101",
                businessAddress = "Hornsgatan 64, 118 21 Stockholm",
                websiteOrHandle = "sodermalmdesign.se",
                seoSlug = "sodermalm-design-studio",
                serviceTags = listOf("nordic-design", "birch", "stockholm"),
                active = true,
                planTier = MonetizationPlan.PRO_BUSINESS.name,
                verified = true,
                ratingAverage = 5.0,
                reviewCount = 1,
                positiveCount = 1,
                negativeCount = 0,
                latitude = 59.3171,
                longitude = 18.0686,
                lastSeenAtMillis = nordicLastSeen,
                createdAtMillis = baseNow - 3_200_000L,
                updatedAtMillis = nordicLastSeen
            ),
            BusinessPageEntity(
                id = "community_no_spark",
                ownerId = "community_no_spark",
                businessName = "Oslo Fjord & Spark",
                tagline = "Certified EV wallbox installs & touring equipment",
                description = "Licensed Norwegian electricians for smart home EV chargers plus curated outdoor kayak gear.",
                categoryFocus = ListingCategory.SERVICES.name,
                neighborhood = "Grünerløkka, Oslo",
                countryCode = "NO",
                countryName = "Norway",
                state = "Oslo",
                city = "Oslo",
                locality = "Grünerløkka",
                hoursText = "Mon–Fri · 8am – 5pm",
                returnPolicy = "5-year installation warranty",
                invoiceAvailable = true,
                registrationNumber = "921458732",
                yearEstablished = "2020",
                legalEntityType = "Service Business",
                vatOrTaxId = "NO921458732MVA",
                businessAddress = "Thorvald Meyers gate 33, 0555 Oslo",
                websiteOrHandle = "oslofjordspark.no",
                seoSlug = "oslo-fjord-spark",
                serviceTags = listOf("ev-charger", "licensed", "oslo"),
                active = true,
                planTier = MonetizationPlan.LOCAL_PARTNER.name,
                verified = true,
                ratingAverage = 5.0,
                reviewCount = 1,
                positiveCount = 1,
                negativeCount = 0,
                latitude = 59.9225,
                longitude = 10.7586,
                lastSeenAtMillis = cyclesLastSeen,
                createdAtMillis = baseNow - 3_100_000L,
                updatedAtMillis = cyclesLastSeen
            ),
            BusinessPageEntity(
                id = "community_fi_nordic",
                ownerId = "community_fi_nordic",
                businessName = "Kallio Sauna & Craft",
                tagline = "Finnish birch seating & sauna stove specialists",
                description = "Custom sauna bench joinery, stove maintenance, and classic Finnish furniture in Helsinki.",
                categoryFocus = ListingCategory.SERVICES.name,
                neighborhood = "Kallio, Helsinki",
                countryCode = "FI",
                countryName = "Finland",
                state = "Uusimaa",
                city = "Helsinki",
                locality = "Kallio",
                hoursText = "Mon–Sat · 9am – 5pm",
                returnPolicy = "14-day return on unused items",
                invoiceAvailable = true,
                registrationNumber = "2841920-4",
                yearEstablished = "2015",
                legalEntityType = "LLC / Ltd. / GmbH",
                vatOrTaxId = "FI28419204",
                businessAddress = "Fleminginkatu 11, 00530 Helsinki",
                websiteOrHandle = "kalliosauna.fi",
                seoSlug = "kallio-sauna-craft",
                serviceTags = listOf("sauna", "birch", "helsinki"),
                active = true,
                planTier = MonetizationPlan.PRO_BUSINESS.name,
                verified = true,
                ratingAverage = 5.0,
                reviewCount = 1,
                positiveCount = 1,
                negativeCount = 0,
                latitude = 60.1841,
                longitude = 24.9503,
                lastSeenAtMillis = nordicLastSeen,
                createdAtMillis = baseNow - 2_900_000L,
                updatedAtMillis = nordicLastSeen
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
                id = "rev_uk_1",
                targetUserId = "community_uk_cycles",
                reviewerId = "buyer_nora",
                reviewerName = "Nora Diaz",
                rating = 5,
                sentiment = ReviewSentiment.POSITIVE.name,
                comment = "Brompton hinge service and brake tune-up done same day in Shoreditch.",
                listingTitle = "Brompton Folding Bike Service",
                createdAtMillis = baseNow - 43_200_000L
            ),
            ProfileReviewEntity(
                id = "rev_uk_2",
                targetUserId = "community_uk_cycles",
                reviewerId = "buyer_eli",
                reviewerName = "Eli Vance",
                rating = 4,
                sentiment = ReviewSentiment.POSITIVE.name,
                comment = "Clean Bosch commuter build and helpful test-ride checklist at pickup.",
                listingTitle = "Refurbished Bosch E-Bike",
                createdAtMillis = baseNow - 129_600_000L
            ),
            ProfileReviewEntity(
                id = "rev_my_1",
                targetUserId = "community_my_home",
                reviewerId = "buyer_hana",
                reviewerName = "Hana Rahman",
                rating = 5,
                sentiment = ReviewSentiment.POSITIVE.name,
                comment = "Teak console arrived oiled and spotless. Punctual Bangsar meetup.",
                listingTitle = "Solid Teak Entryway Console",
                createdAtMillis = baseNow - 52_000_000L
            ),
            ProfileReviewEntity(
                id = "rev_my_2",
                targetUserId = "community_my_home",
                reviewerId = "buyer_amir",
                reviewerName = "Amir Tan",
                rating = 5,
                sentiment = ReviewSentiment.POSITIVE.name,
                comment = "Inverter aircond chemical wash was thorough with zero mess left behind.",
                listingTitle = "Inverter Aircond Service",
                createdAtMillis = baseNow - 140_000_000L
            ),
            ProfileReviewEntity(
                id = "rev_se_1",
                targetUserId = "community_se_studio",
                reviewerId = "buyer_freja",
                reviewerName = "Freja Holm",
                rating = 5,
                sentiment = ReviewSentiment.POSITIVE.name,
                comment = "Gorgeous restored birch desk and super transparent pickup instructions.",
                listingTitle = "Scandinavian Birch Writing Desk",
                createdAtMillis = baseNow - 72_000_000L
            ),
            ProfileReviewEntity(
                id = "rev_no_1",
                targetUserId = "community_no_spark",
                reviewerId = "buyer_jonas",
                reviewerName = "Jonas Berg",
                rating = 5,
                sentiment = ReviewSentiment.POSITIVE.name,
                comment = "Transparent quote and verified electrical paperwork ready upfront for EV wallbox.",
                listingTitle = "Smart Home EV Charger Install",
                createdAtMillis = baseNow - 95_000_000L
            ),
            ProfileReviewEntity(
                id = "rev_fi_1",
                targetUserId = "community_fi_nordic",
                reviewerId = "buyer_aino",
                reviewerName = "Aino Laine",
                rating = 5,
                sentiment = ReviewSentiment.POSITIVE.name,
                comment = "Flawless birch sauna bench joinery and fast pickup in Kallio.",
                listingTitle = "Custom Sauna Birch Bench",
                createdAtMillis = baseNow - 110_000_000L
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
            // GERMANY (DE)
            ListingEntity(
                id = "de_oak_workbench",
                sellerId = "community_artisan",
                sellerName = "Berliner Holzwerk Studio",
                sellerAccountType = AccountType.BUSINESS.name,
                businessId = "community_artisan",
                title = "Solid Oak Studio Workbench · Kreuzberg",
                description = "Hand-finished solid European white oak table with mortise joinery. Ideal for studio desks or home workshops.",
                category = ListingCategory.PRODUCTS.name,
                price = 420.0,
                priceType = PriceType.NEGOTIABLE.name,
                currencyCode = "EUR",
                locationName = "Kreuzberg, Berlin",
                countryCode = "DE",
                countryName = "Germany",
                state = "Berlin",
                city = "Berlin",
                locality = "Kreuzberg",
                attributes = mapOf("condition" to "Like New", "brand" to "Berliner Holzwerk", "material" to "Solid White Oak", "delivery" to "Both"),
                tags = listOf("oak", "workbench", "berlin", "furniture"),
                seoSlug = "solid-oak-studio-workbench-kreuzberg",
                promotionTier = PromotionTier.FEATURED_TOP.name,
                promoted = true,
                premiumPaymentMode = PremiumPaymentMode.PLAN_CREDIT.name,
                oneTimePaidAmount = 0.0,
                status = ListingStatus.ACTIVE.name,
                inquiriesCount = 2L,
                verifiedInquiryCount = 2L,
                carryability = CarryabilityTier.SUV_OR_VAN.name,
                estimatedDimensions = "160 x 80 x 76 cm",
                garageSaleTag = "Kreuzberg Workshop Sale",
                garageSaleWindow = "Sat–Sun · 10am–5pm",
                availableCount = 3,
                latitude = 52.4986,
                longitude = 13.4034,
                sellerVerified = true,
                sellerRating = 4.7,
                sellerReviewCount = 3,
                sellerLastSeenAtMillis = artisanLastSeen,
                createdAtMillis = baseNow - 10_000L,
                updatedAtMillis = baseNow - 10_000L
            ),
            ListingEntity(
                id = "de_kreuzberg_stools",
                sellerId = "community_artisan",
                sellerName = "Berliner Holzwerk Studio",
                sellerAccountType = AccountType.BUSINESS.name,
                businessId = "community_artisan",
                title = "Solid Oak Studio Stool (Workshop Stock)",
                description = "Stackable mortise-and-tenon oak shop stools finished in matte hardwax oil. 6 units ready for pickup.",
                category = ListingCategory.PRODUCTS.name,
                price = 75.0,
                priceType = PriceType.FIXED.name,
                currencyCode = "EUR",
                locationName = "Kreuzberg, Berlin",
                countryCode = "DE",
                countryName = "Germany",
                state = "Berlin",
                city = "Berlin",
                locality = "Kreuzberg",
                attributes = mapOf("condition" to "New", "brand" to "Berliner Holzwerk", "material" to "Solid White Oak", "delivery" to "Local Pickup"),
                tags = listOf("oak", "stool", "kreuzberg", "garage-sale"),
                seoSlug = "solid-oak-studio-stool-kreuzberg",
                promotionTier = PromotionTier.NONE.name,
                promoted = false,
                premiumPaymentMode = PremiumPaymentMode.NONE.name,
                oneTimePaidAmount = 0.0,
                status = ListingStatus.ACTIVE.name,
                inquiriesCount = 1L,
                verifiedInquiryCount = 1L,
                carryability = CarryabilityTier.CAR_TRUNK.name,
                estimatedDimensions = "38 x 38 x 46 cm",
                garageSaleTag = "Kreuzberg Workshop Sale",
                garageSaleWindow = "Sat–Sun · 10am–5pm",
                availableCount = 6,
                latitude = 52.4991,
                longitude = 13.4042,
                sellerVerified = true,
                sellerRating = 4.7,
                sellerReviewCount = 3,
                sellerLastSeenAtMillis = artisanLastSeen,
                createdAtMillis = baseNow - 11_000L,
                updatedAtMillis = baseNow - 11_000L
            ),
            ListingEntity(
                id = "de_kreuzberg_shelf",
                sellerId = "community_artisan",
                sellerName = "Berliner Holzwerk Studio",
                sellerAccountType = AccountType.BUSINESS.name,
                businessId = "community_artisan",
                title = "Kiln-Dried Walnut Floating Wall Shelf",
                description = "90cm live-edge European walnut shelf with concealed steel wall brackets. Great bundle add-on.",
                category = ListingCategory.PRODUCTS.name,
                price = 64.0,
                priceType = PriceType.NEGOTIABLE.name,
                currencyCode = "EUR",
                locationName = "Kreuzberg, Berlin",
                countryCode = "DE",
                countryName = "Germany",
                state = "Berlin",
                city = "Berlin",
                locality = "Kreuzberg",
                attributes = mapOf("condition" to "New", "brand" to "Berliner Holzwerk", "material" to "Walnut", "delivery" to "Both"),
                tags = listOf("walnut", "shelf", "kreuzberg", "garage-sale"),
                seoSlug = "kiln-dried-walnut-floating-wall-shelf",
                promotionTier = PromotionTier.NONE.name,
                promoted = false,
                premiumPaymentMode = PremiumPaymentMode.NONE.name,
                oneTimePaidAmount = 0.0,
                status = ListingStatus.ACTIVE.name,
                inquiriesCount = 0L,
                carryability = CarryabilityTier.CAR_TRUNK.name,
                estimatedDimensions = "90 x 24 x 4 cm",
                garageSaleTag = "Kreuzberg Workshop Sale",
                garageSaleWindow = "Sat–Sun · 10am–5pm",
                availableCount = 4,
                latitude = 52.4980,
                longitude = 13.4029,
                sellerVerified = true,
                sellerRating = 4.7,
                sellerReviewCount = 3,
                sellerLastSeenAtMillis = artisanLastSeen,
                createdAtMillis = baseNow - 12_000L,
                updatedAtMillis = baseNow - 12_000L
            ),
            ListingEntity(
                id = "de_kreuzberg_chisels",
                sellerId = "community_artisan",
                sellerName = "Berliner Holzwerk Studio",
                sellerAccountType = AccountType.BUSINESS.name,
                businessId = "community_artisan",
                title = "Japanese Smoothing Plane & 4-Chisel Roll",
                description = "Tuned 50mm Kannna plane plus waxed canvas chisel roll from our Kreuzberg studio bench clearance.",
                category = ListingCategory.PRODUCTS.name,
                price = 115.0,
                priceType = PriceType.FIXED.name,
                currencyCode = "EUR",
                locationName = "Kreuzberg, Berlin",
                countryCode = "DE",
                countryName = "Germany",
                state = "Berlin",
                city = "Berlin",
                locality = "Kreuzberg",
                attributes = mapOf("condition" to "Like New", "brand" to "Kakuri", "material" to "Blue Steel", "delivery" to "Both"),
                tags = listOf("tools", "chisel", "kreuzberg", "garage-sale"),
                seoSlug = "japanese-smoothing-plane-4-chisel-roll",
                promotionTier = PromotionTier.NONE.name,
                promoted = false,
                premiumPaymentMode = PremiumPaymentMode.NONE.name,
                oneTimePaidAmount = 0.0,
                status = ListingStatus.ACTIVE.name,
                inquiriesCount = 1L,
                verifiedInquiryCount = 1L,
                carryability = CarryabilityTier.BACKPACK.name,
                estimatedDimensions = "28 x 12 x 8 cm",
                garageSaleTag = "Kreuzberg Workshop Sale",
                garageSaleWindow = "Sat–Sun · 10am–5pm",
                availableCount = 1,
                latitude = 52.4994,
                longitude = 13.4038,
                sellerVerified = true,
                sellerRating = 4.7,
                sellerReviewCount = 3,
                sellerLastSeenAtMillis = artisanLastSeen,
                createdAtMillis = baseNow - 13_000L,
                updatedAtMillis = baseNow - 13_000L
            ),
            ListingEntity(
                id = "de_kreuzberg_clamps",
                sellerId = "community_artisan",
                sellerName = "Berliner Holzwerk Studio",
                sellerAccountType = AccountType.BUSINESS.name,
                businessId = "community_artisan",
                title = "Bessey Parallel Clamp Pair (800mm)",
                description = "Two lightly used 800mm parallel jaw clamps ready for weekend cabinetry pickup in Kreuzberg.",
                category = ListingCategory.PRODUCTS.name,
                price = 88.0,
                priceType = PriceType.FIXED.name,
                currencyCode = "EUR",
                locationName = "Kreuzberg, Berlin",
                countryCode = "DE",
                countryName = "Germany",
                state = "Berlin",
                city = "Berlin",
                locality = "Kreuzberg",
                attributes = mapOf("condition" to "Good", "brand" to "Bessey", "material" to "Hardened Steel", "delivery" to "Local Pickup"),
                tags = listOf("clamps", "woodworking", "kreuzberg", "garage-sale"),
                seoSlug = "bessey-parallel-clamp-pair-800mm",
                promotionTier = PromotionTier.NONE.name,
                promoted = false,
                premiumPaymentMode = PremiumPaymentMode.NONE.name,
                oneTimePaidAmount = 0.0,
                status = ListingStatus.ACTIVE.name,
                inquiriesCount = 0L,
                carryability = CarryabilityTier.CAR_TRUNK.name,
                estimatedDimensions = "96 x 18 x 6 cm",
                garageSaleTag = "Kreuzberg Workshop Sale",
                garageSaleWindow = "Sat–Sun · 10am–5pm",
                availableCount = 2,
                latitude = 52.4988,
                longitude = 13.4030,
                sellerVerified = true,
                sellerRating = 4.7,
                sellerReviewCount = 3,
                sellerLastSeenAtMillis = artisanLastSeen,
                createdAtMillis = baseNow - 14_000L,
                updatedAtMillis = baseNow - 14_000L
            ),
            ListingEntity(
                id = "de_munich_ebike",
                sellerId = "community_cycles",
                sellerName = "Samira Lindqvist",
                sellerAccountType = AccountType.PERSONAL.name,
                businessId = null,
                title = "Bosch Cargo E-Bike · Schwabing Munich",
                description = "Low-kilometre Bosch mid-drive electric cargo bike with child canopy, hydraulic disc brakes, and dual battery rack.",
                category = ListingCategory.VEHICLES.name,
                price = 1650.0,
                priceType = PriceType.FIXED.name,
                currencyCode = "EUR",
                locationName = "Schwabing, Munich",
                countryCode = "DE",
                countryName = "Germany",
                state = "Bavaria",
                city = "Munich",
                locality = "Schwabing",
                attributes = mapOf("fuelType" to "Electric", "year" to "2023", "mileage" to "480 km"),
                tags = listOf("ebike", "cargo-bike", "munich"),
                seoSlug = "bosch-cargo-e-bike-schwabing-munich",
                promotionTier = PromotionTier.NONE.name,
                promoted = false,
                premiumPaymentMode = PremiumPaymentMode.NONE.name,
                oneTimePaidAmount = 0.0,
                status = ListingStatus.ACTIVE.name,
                inquiriesCount = 0L,
                carryability = CarryabilityTier.SUV_OR_VAN.name,
                estimatedDimensions = "210 x 65 x 110 cm",
                latitude = 48.1610,
                longitude = 11.5860,
                sellerVerified = false,
                sellerRating = 3.5,
                sellerReviewCount = 2,
                sellerLastSeenAtMillis = cyclesLastSeen,
                createdAtMillis = baseNow - 15_000L,
                updatedAtMillis = baseNow - 15_000L
            ),
            ListingEntity(
                id = "de_hamburg_altbau",
                sellerId = "community_artisan",
                sellerName = "Berliner Holzwerk Studio",
                sellerAccountType = AccountType.BUSINESS.name,
                businessId = "community_artisan",
                title = "Bright Altbau Studio Sublet · Eimsbüttel",
                description = "Quiet furnished studio apartment near Osterstraße U-Bahn with high ceilings, oak floors, and balcony.",
                category = ListingCategory.HOUSING.name,
                price = 1150.0,
                priceType = PriceType.FIXED.name,
                currencyCode = "EUR",
                locationName = "Eimsbüttel, Hamburg",
                countryCode = "DE",
                countryName = "Germany",
                state = "Hamburg",
                city = "Hamburg",
                locality = "Eimsbüttel",
                attributes = mapOf("bedrooms" to "Studio", "leaseTerm" to "6 Months", "furnished" to "Yes"),
                tags = listOf("altbau", "hamburg", "studio"),
                seoSlug = "bright-altbau-studio-sublet-eimsbuttel",
                promotionTier = PromotionTier.NONE.name,
                promoted = false,
                premiumPaymentMode = PremiumPaymentMode.NONE.name,
                oneTimePaidAmount = 0.0,
                status = ListingStatus.ACTIVE.name,
                inquiriesCount = 0L,
                latitude = 53.5761,
                longitude = 9.9567,
                sellerVerified = true,
                sellerRating = 4.7,
                sellerReviewCount = 3,
                sellerLastSeenAtMillis = artisanLastSeen,
                createdAtMillis = baseNow - 20_000L,
                updatedAtMillis = baseNow - 20_000L
            ),
            // UNITED KINGDOM (GB)
            ListingEntity(
                id = "uk_brompton_london",
                sellerId = "community_uk_cycles",
                sellerName = "Camden Cycle & Fix",
                sellerAccountType = AccountType.BUSINESS.name,
                businessId = "community_uk_cycles",
                title = "Brompton C Line 6-Speed Folding Bike",
                description = "Serviced folding commuter bike in Racing Green with Brooks saddle, luggage block, and hub dynamo lights.",
                category = ListingCategory.VEHICLES.name,
                price = 880.0,
                priceType = PriceType.NEGOTIABLE.name,
                currencyCode = "GBP",
                locationName = "Shoreditch, London",
                countryCode = "GB",
                countryName = "United Kingdom",
                state = "England",
                city = "London",
                locality = "Shoreditch",
                attributes = mapOf("fuelType" to "Manual Bike", "year" to "2023", "mileage" to "190 mi"),
                tags = listOf("brompton", "folding-bike", "london"),
                seoSlug = "brompton-c-line-6-speed-folding-bike",
                promotionTier = PromotionTier.SPOTLIGHT.name,
                promoted = true,
                premiumPaymentMode = PremiumPaymentMode.PLAN_CREDIT.name,
                oneTimePaidAmount = 0.0,
                status = ListingStatus.ACTIVE.name,
                inquiriesCount = 1L,
                verifiedInquiryCount = 1L,
                carryability = CarryabilityTier.CAR_TRUNK.name,
                estimatedDimensions = "60 x 58 x 27 cm",
                latitude = 51.5246,
                longitude = -0.0780,
                sellerVerified = true,
                sellerRating = 4.5,
                sellerReviewCount = 2,
                sellerLastSeenAtMillis = electricLastSeen,
                createdAtMillis = baseNow - 25_000L,
                updatedAtMillis = baseNow - 25_000L
            ),
            ListingEntity(
                id = "uk_manchester_tuneup",
                sellerId = "community_uk_cycles",
                sellerName = "Camden Cycle & Fix",
                sellerAccountType = AccountType.BUSINESS.name,
                businessId = "community_uk_cycles",
                title = "Mobile E-Bike & Commuter Servicing",
                description = "Full brake bleed, drivetrain clean, and Bosch/Shimano diagnostics at your doorstep in Manchester.",
                category = ListingCategory.SERVICES.name,
                price = 55.0,
                priceType = PriceType.HOURLY.name,
                currencyCode = "GBP",
                locationName = "Northern Quarter, Manchester",
                countryCode = "GB",
                countryName = "United Kingdom",
                state = "England",
                city = "Manchester",
                locality = "Northern Quarter",
                attributes = mapOf("pricingModel" to "Hourly", "availability" to "Weekends", "experience" to "Cytech Level 3"),
                tags = listOf("bike-repair", "manchester", "commuter"),
                seoSlug = "mobile-ebike-commuter-servicing",
                promotionTier = PromotionTier.NONE.name,
                promoted = false,
                premiumPaymentMode = PremiumPaymentMode.NONE.name,
                oneTimePaidAmount = 0.0,
                status = ListingStatus.ACTIVE.name,
                inquiriesCount = 0L,
                latitude = 53.4839,
                longitude = -2.2356,
                sellerVerified = true,
                sellerRating = 4.5,
                sellerReviewCount = 2,
                sellerLastSeenAtMillis = electricLastSeen,
                createdAtMillis = baseNow - 30_000L,
                updatedAtMillis = baseNow - 30_000L
            ),
            ListingEntity(
                id = "uk_edinburgh_flat",
                sellerId = "community_cycles",
                sellerName = "Samira Lindqvist",
                sellerAccountType = AccountType.PERSONAL.name,
                businessId = null,
                title = "Stockbridge 1-Bed Garden Flat · Edinburgh",
                description = "Stone tenement garden flat steps from Water of Leith walkway with wood stove and private courtyard.",
                category = ListingCategory.HOUSING.name,
                price = 990.0,
                priceType = PriceType.FIXED.name,
                currencyCode = "GBP",
                locationName = "Stockbridge, Edinburgh",
                countryCode = "GB",
                countryName = "United Kingdom",
                state = "Scotland",
                city = "Edinburgh",
                locality = "Stockbridge",
                attributes = mapOf("bedrooms" to "1 Bed", "leaseTerm" to "1 Year", "furnished" to "Yes"),
                tags = listOf("edinburgh", "stockbridge", "flat"),
                seoSlug = "stockbridge-1-bed-garden-flat-edinburgh",
                promotionTier = PromotionTier.NONE.name,
                promoted = false,
                premiumPaymentMode = PremiumPaymentMode.NONE.name,
                oneTimePaidAmount = 0.0,
                status = ListingStatus.ACTIVE.name,
                inquiriesCount = 0L,
                latitude = 55.9585,
                longitude = -3.2089,
                sellerVerified = false,
                sellerRating = 3.5,
                sellerReviewCount = 2,
                sellerLastSeenAtMillis = cyclesLastSeen,
                createdAtMillis = baseNow - 35_000L,
                updatedAtMillis = baseNow - 35_000L
            ),
            // MALAYSIA (MY)
            ListingEntity(
                id = "my_bangsar_teak",
                sellerId = "community_my_home",
                sellerName = "Bangsar Living & Tech",
                sellerAccountType = AccountType.BUSINESS.name,
                businessId = "community_my_home",
                title = "Solid Burmese Teak 6-Seater Dining Table",
                description = "Restored heritage teak dining table with matte beeswax finish. Pickup in Bangsar or Klang Valley delivery.",
                category = ListingCategory.PRODUCTS.name,
                price = 1850.0,
                priceType = PriceType.NEGOTIABLE.name,
                currencyCode = "MYR",
                locationName = "Bangsar, Kuala Lumpur",
                countryCode = "MY",
                countryName = "Malaysia",
                state = "Kuala Lumpur",
                city = "Kuala Lumpur",
                locality = "Bangsar",
                attributes = mapOf("condition" to "Like New", "brand" to "Bangsar Living", "delivery" to "Both"),
                tags = listOf("teak", "dining-table", "bangsar", "kl"),
                seoSlug = "solid-burmese-teak-6-seater-dining-table",
                promotionTier = PromotionTier.FEATURED_TOP.name,
                promoted = true,
                premiumPaymentMode = PremiumPaymentMode.PLAN_CREDIT.name,
                oneTimePaidAmount = 0.0,
                status = ListingStatus.ACTIVE.name,
                inquiriesCount = 1L,
                latitude = 3.1286,
                longitude = 101.6710,
                sellerVerified = true,
                sellerRating = 4.8,
                sellerReviewCount = 2,
                sellerLastSeenAtMillis = myLastSeen,
                createdAtMillis = baseNow - 40_000L,
                updatedAtMillis = baseNow - 40_000L
            ),
            ListingEntity(
                id = "my_pj_aircond",
                sellerId = "community_my_home",
                sellerName = "Bangsar Living & Tech",
                sellerAccountType = AccountType.BUSINESS.name,
                businessId = "community_my_home",
                title = "Inverter Aircond Chemical Wash & Gas Top-Up",
                description = "Clean full-dismantle chemical servicing for 1.0–2.5HP split units across Petaling Jaya & Subang.",
                category = ListingCategory.SERVICES.name,
                price = 120.0,
                priceType = PriceType.FIXED.name,
                currencyCode = "MYR",
                locationName = "SS2, Petaling Jaya",
                countryCode = "MY",
                countryName = "Malaysia",
                state = "Selangor",
                city = "Petaling Jaya",
                locality = "SS2",
                attributes = mapOf("pricingModel" to "Fixed Quote", "availability" to "Flexible", "experience" to "10+ yrs Klang Valley"),
                tags = listOf("aircond", "pj", "ss2", "home-service"),
                seoSlug = "inverter-aircond-chemical-wash-gas-top-up",
                promotionTier = PromotionTier.NONE.name,
                promoted = false,
                premiumPaymentMode = PremiumPaymentMode.NONE.name,
                oneTimePaidAmount = 0.0,
                status = ListingStatus.ACTIVE.name,
                inquiriesCount = 0L,
                latitude = 3.1173,
                longitude = 101.6227,
                sellerVerified = true,
                sellerRating = 4.8,
                sellerReviewCount = 2,
                sellerLastSeenAtMillis = myLastSeen,
                createdAtMillis = baseNow - 45_000L,
                updatedAtMillis = baseNow - 45_000L
            ),
            ListingEntity(
                id = "my_penang_ride",
                sellerId = "community_my_home",
                sellerName = "Bangsar Living & Tech",
                sellerAccountType = AccountType.BUSINESS.name,
                businessId = "community_my_home",
                title = "Penang Sunday Coastal Cycling & Kopi Meetup",
                description = "Friendly 22km coastal morning ride from Tanjung Bungah followed by kopi & gear swap.",
                category = ListingCategory.COMMUNITY.name,
                price = 0.0,
                priceType = PriceType.FREE.name,
                currencyCode = "MYR",
                locationName = "Tanjung Bungah, George Town",
                countryCode = "MY",
                countryName = "Malaysia",
                state = "Penang",
                city = "George Town",
                locality = "Tanjung Bungah",
                attributes = mapOf("eventType" to "Meetup", "rsvpMode" to "Open to All", "schedule" to "Sun 7:00 AM · Floating Mosque"),
                tags = listOf("penang", "cycling", "community"),
                seoSlug = "penang-sunday-coastal-cycling-kopi-meetup",
                promotionTier = PromotionTier.NONE.name,
                promoted = false,
                premiumPaymentMode = PremiumPaymentMode.NONE.name,
                oneTimePaidAmount = 0.0,
                status = ListingStatus.ACTIVE.name,
                inquiriesCount = 0L,
                latitude = 5.4646,
                longitude = 100.2856,
                sellerVerified = true,
                sellerRating = 4.8,
                sellerReviewCount = 2,
                sellerLastSeenAtMillis = myLastSeen,
                createdAtMillis = baseNow - 50_000L,
                updatedAtMillis = baseNow - 50_000L
            ),
            // SWEDEN (SE)
            ListingEntity(
                id = "se_stockholm_desk",
                sellerId = "community_se_studio",
                sellerName = "Södermalm Design Studio",
                sellerAccountType = AccountType.BUSINESS.name,
                businessId = "community_se_studio",
                title = "Nordic Birch Sit-Stand Studio Desk",
                description = "Solid Scandinavian birch tabletop with quiet dual-motor Swedish frame. Ready for pickup near Mariatorget.",
                category = ListingCategory.PRODUCTS.name,
                price = 3400.0,
                priceType = PriceType.NEGOTIABLE.name,
                currencyCode = "SEK",
                locationName = "Södermalm, Stockholm",
                countryCode = "SE",
                countryName = "Sweden",
                state = "Stockholm County",
                city = "Stockholm",
                locality = "Södermalm",
                attributes = mapOf("condition" to "Like New", "brand" to "Södermalm Design", "delivery" to "Local Pickup"),
                tags = listOf("stockholm", "birch", "standing-desk"),
                seoSlug = "nordic-birch-sit-stand-studio-desk",
                promotionTier = PromotionTier.SPOTLIGHT.name,
                promoted = true,
                premiumPaymentMode = PremiumPaymentMode.PLAN_CREDIT.name,
                oneTimePaidAmount = 0.0,
                status = ListingStatus.ACTIVE.name,
                inquiriesCount = 1L,
                latitude = 59.3171,
                longitude = 18.0686,
                sellerVerified = true,
                sellerRating = 4.9,
                sellerReviewCount = 1,
                sellerLastSeenAtMillis = nordicLastSeen,
                createdAtMillis = baseNow - 55_000L,
                updatedAtMillis = baseNow - 55_000L
            ),
            ListingEntity(
                id = "se_malmo_loft",
                sellerId = "community_se_studio",
                sellerName = "Södermalm Design Studio",
                sellerAccountType = AccountType.BUSINESS.name,
                businessId = "community_se_studio",
                title = "Sea-View 2-Room Loft · Västra Hamnen",
                description = "Bright coastal apartment near Turning Torso with glazed balcony, bike storage, and fast fiber.",
                category = ListingCategory.HOUSING.name,
                price = 11500.0,
                priceType = PriceType.FIXED.name,
                currencyCode = "SEK",
                locationName = "Västra Hamnen, Malmö",
                countryCode = "SE",
                countryName = "Sweden",
                state = "Skåne",
                city = "Malmö",
                locality = "Västra Hamnen",
                attributes = mapOf("bedrooms" to "2 Bed", "leaseTerm" to "1 Year", "furnished" to "Partial"),
                tags = listOf("malmo", "vastra-hamnen", "apartment"),
                seoSlug = "sea-view-2-room-loft-vastra-hamnen",
                promotionTier = PromotionTier.NONE.name,
                promoted = false,
                premiumPaymentMode = PremiumPaymentMode.NONE.name,
                oneTimePaidAmount = 0.0,
                status = ListingStatus.ACTIVE.name,
                inquiriesCount = 0L,
                latitude = 55.6133,
                longitude = 12.9765,
                sellerVerified = true,
                sellerRating = 4.9,
                sellerReviewCount = 1,
                sellerLastSeenAtMillis = nordicLastSeen,
                createdAtMillis = baseNow - 60_000L,
                updatedAtMillis = baseNow - 60_000L
            ),
            // NORWAY (NO)
            ListingEntity(
                id = "no_oslo_kayak",
                sellerId = "community_no_spark",
                sellerName = "Oslo Fjord & Spark",
                sellerAccountType = AccountType.BUSINESS.name,
                businessId = "community_no_spark",
                title = "Fjord Touring Sea Kayak + Carbon Paddle",
                description = "Stable composite sea kayak with rudder, spray skirt, and Thule roof cradles for Oslofjorden trips.",
                category = ListingCategory.PRODUCTS.name,
                price = 6800.0,
                priceType = PriceType.NEGOTIABLE.name,
                currencyCode = "NOK",
                locationName = "Grünerløkka, Oslo",
                countryCode = "NO",
                countryName = "Norway",
                state = "Oslo",
                city = "Oslo",
                locality = "Grünerløkka",
                attributes = mapOf("condition" to "Good", "brand" to "Norse Fjord", "delivery" to "Local Pickup"),
                tags = listOf("kayak", "oslo", "fjord"),
                seoSlug = "fjord-touring-sea-kayak-carbon-paddle",
                promotionTier = PromotionTier.NONE.name,
                promoted = false,
                premiumPaymentMode = PremiumPaymentMode.NONE.name,
                oneTimePaidAmount = 0.0,
                status = ListingStatus.ACTIVE.name,
                inquiriesCount = 0L,
                latitude = 59.9225,
                longitude = 10.7586,
                sellerVerified = true,
                sellerRating = 4.6,
                sellerReviewCount = 1,
                sellerLastSeenAtMillis = cyclesLastSeen,
                createdAtMillis = baseNow - 65_000L,
                updatedAtMillis = baseNow - 65_000L
            ),
            ListingEntity(
                id = "no_bergen_ev",
                sellerId = "community_no_spark",
                sellerName = "Oslo Fjord & Spark",
                sellerAccountType = AccountType.BUSINESS.name,
                businessId = "community_no_spark",
                title = "Certified Easee / Zaptec EV Wallbox Install",
                description = "DSB-approved home EV charger installation and load balancing across Bergen and Vestland.",
                category = ListingCategory.SERVICES.name,
                price = 950.0,
                priceType = PriceType.HOURLY.name,
                currencyCode = "NOK",
                locationName = "Bryggen, Bergen",
                countryCode = "NO",
                countryName = "Norway",
                state = "Vestland",
                city = "Bergen",
                locality = "Bryggen",
                attributes = mapOf("pricingModel" to "Hourly", "availability" to "Weekdays", "experience" to "12 yrs DSB certified"),
                tags = listOf("ev-charger", "bergen", "electrician"),
                seoSlug = "certified-easee-zaptec-ev-wallbox-install",
                promotionTier = PromotionTier.SPOTLIGHT.name,
                promoted = true,
                premiumPaymentMode = PremiumPaymentMode.ONE_TIME_PAID.name,
                oneTimePaidAmount = 4.99,
                status = ListingStatus.ACTIVE.name,
                inquiriesCount = 0L,
                latitude = 60.3971,
                longitude = 5.3245,
                sellerVerified = true,
                sellerRating = 4.6,
                sellerReviewCount = 1,
                sellerLastSeenAtMillis = cyclesLastSeen,
                createdAtMillis = baseNow - 70_000L,
                updatedAtMillis = baseNow - 70_000L
            ),
            // FINLAND (FI)
            ListingEntity(
                id = "fi_helsinki_chair",
                sellerId = "community_fi_nordic",
                sellerName = "Kallio Sauna & Craft",
                sellerAccountType = AccountType.BUSINESS.name,
                businessId = "community_fi_nordic",
                title = "Classic Finnish Birch Lounge Armchair",
                description = "Cantilevered bent-birch lounge chair with fresh linen webbing, crafted in Uusimaa.",
                category = ListingCategory.PRODUCTS.name,
                price = 390.0,
                priceType = PriceType.FIXED.name,
                currencyCode = "EUR",
                locationName = "Kallio, Helsinki",
                countryCode = "FI",
                countryName = "Finland",
                state = "Uusimaa",
                city = "Helsinki",
                locality = "Kallio",
                attributes = mapOf("condition" to "Like New", "brand" to "Finnish Birch", "delivery" to "Both"),
                tags = listOf("helsinki", "birch", "chair"),
                seoSlug = "classic-finnish-birch-lounge-armchair",
                promotionTier = PromotionTier.NONE.name,
                promoted = false,
                premiumPaymentMode = PremiumPaymentMode.NONE.name,
                oneTimePaidAmount = 0.0,
                status = ListingStatus.ACTIVE.name,
                inquiriesCount = 0L,
                latitude = 60.1841,
                longitude = 24.9503,
                sellerVerified = true,
                sellerRating = 5.0,
                sellerReviewCount = 1,
                sellerLastSeenAtMillis = nordicLastSeen,
                createdAtMillis = baseNow - 75_000L,
                updatedAtMillis = baseNow - 75_000L
            ),
            ListingEntity(
                id = "fi_tampere_sauna",
                sellerId = "community_fi_nordic",
                sellerName = "Kallio Sauna & Craft",
                sellerAccountType = AccountType.BUSINESS.name,
                businessId = "community_fi_nordic",
                title = "Electric Sauna Stove & Bench Refurbishment",
                description = "Harvia / IKI heater element replacement, fresh olivine stones, and alder sauna bench sanding in Tampere.",
                category = ListingCategory.SERVICES.name,
                price = 80.0,
                priceType = PriceType.HOURLY.name,
                currencyCode = "EUR",
                locationName = "Tammela, Tampere",
                countryCode = "FI",
                countryName = "Finland",
                state = "Pirkanmaa",
                city = "Tampere",
                locality = "Tammela",
                attributes = mapOf("pricingModel" to "Hourly", "availability" to "Flexible", "experience" to "Tukes certified"),
                tags = listOf("sauna", "tampere", "finland"),
                seoSlug = "electric-sauna-stove-bench-refurbishment",
                promotionTier = PromotionTier.NONE.name,
                promoted = false,
                premiumPaymentMode = PremiumPaymentMode.NONE.name,
                oneTimePaidAmount = 0.0,
                status = ListingStatus.ACTIVE.name,
                inquiriesCount = 0L,
                latitude = 61.5008,
                longitude = 23.7810,
                sellerVerified = true,
                sellerRating = 5.0,
                sellerReviewCount = 1,
                sellerLastSeenAtMillis = nordicLastSeen,
                createdAtMillis = baseNow - 80_000L,
                updatedAtMillis = baseNow - 80_000L
            ),
            // OTHER EU (Netherlands, France, Denmark)
            ListingEntity(
                id = "nl_amsterdam_bakfiets",
                sellerId = "community_artisan",
                sellerName = "Berliner Holzwerk Studio",
                sellerAccountType = AccountType.BUSINESS.name,
                businessId = "community_artisan",
                title = "Urban Arrow Family Cargo Bike · Jordaan",
                description = "Well-maintained Dutch family bakfiets with rain cover and ABUS frame lock in Amsterdam.",
                category = ListingCategory.VEHICLES.name,
                price = 1390.0,
                priceType = PriceType.NEGOTIABLE.name,
                currencyCode = "EUR",
                locationName = "Jordaan, Amsterdam",
                countryCode = "NL",
                countryName = "Netherlands",
                state = "North Holland",
                city = "Amsterdam",
                locality = "Jordaan",
                attributes = mapOf("fuelType" to "Electric", "year" to "2022", "mileage" to "1,100 km"),
                tags = listOf("bakfiets", "amsterdam", "netherlands"),
                seoSlug = "urban-arrow-family-cargo-bike-jordaan",
                promotionTier = PromotionTier.NONE.name,
                promoted = false,
                premiumPaymentMode = PremiumPaymentMode.NONE.name,
                oneTimePaidAmount = 0.0,
                status = ListingStatus.ACTIVE.name,
                inquiriesCount = 0L,
                latitude = 52.3752,
                longitude = 4.8839,
                sellerVerified = true,
                sellerRating = 4.7,
                sellerReviewCount = 3,
                sellerLastSeenAtMillis = artisanLastSeen,
                createdAtMillis = baseNow - 85_000L,
                updatedAtMillis = baseNow - 85_000L
            ),
            ListingEntity(
                id = "fr_paris_espresso",
                sellerId = "community_cycles",
                sellerName = "Samira Lindqvist",
                sellerAccountType = AccountType.PERSONAL.name,
                businessId = null,
                title = "La Pavoni Lever Espresso Machine · Le Marais",
                description = "Classic Italian brass & chrome manual espresso lever maker with bottomless portafilter.",
                category = ListingCategory.PRODUCTS.name,
                price = 340.0,
                priceType = PriceType.FIXED.name,
                currencyCode = "EUR",
                locationName = "Le Marais, Paris",
                countryCode = "FR",
                countryName = "France",
                state = "Île-de-France",
                city = "Paris",
                locality = "Le Marais",
                attributes = mapOf("condition" to "Good", "brand" to "La Pavoni", "delivery" to "Local Pickup"),
                tags = listOf("espresso", "paris", "coffee"),
                seoSlug = "la-pavoni-lever-espresso-machine-le-marais",
                promotionTier = PromotionTier.NONE.name,
                promoted = false,
                premiumPaymentMode = PremiumPaymentMode.NONE.name,
                oneTimePaidAmount = 0.0,
                status = ListingStatus.ACTIVE.name,
                inquiriesCount = 0L,
                carryability = CarryabilityTier.BACKPACK.name,
                estimatedDimensions = "30 x 22 x 35 cm",
                latitude = 48.8592,
                longitude = 2.3622,
                sellerVerified = false,
                sellerRating = 3.5,
                sellerReviewCount = 2,
                sellerLastSeenAtMillis = cyclesLastSeen,
                createdAtMillis = baseNow - 90_000L,
                updatedAtMillis = baseNow - 90_000L
            ),
            ListingEntity(
                id = "dk_copenhagen_swap",
                sellerId = "community_se_studio",
                sellerName = "Södermalm Design Studio",
                sellerAccountType = AccountType.BUSINESS.name,
                businessId = "community_se_studio",
                title = "Vesterbro Ceramics & Houseplant Swap",
                description = "Bring handmade mugs, stoneware, or cuttings to our Sunday courtyard table in Vesterbro.",
                category = ListingCategory.COMMUNITY.name,
                price = 0.0,
                priceType = PriceType.FREE.name,
                currencyCode = "DKK",
                locationName = "Vesterbro, Copenhagen",
                countryCode = "DK",
                countryName = "Denmark",
                state = "Capital Region",
                city = "Copenhagen",
                locality = "Vesterbro",
                attributes = mapOf("eventType" to "Free Swap", "rsvpMode" to "Open to All", "schedule" to "Sun 11:00 · Sønder Boulevard"),
                tags = listOf("copenhagen", "ceramics", "swap"),
                seoSlug = "vesterbro-ceramics-houseplant-swap",
                promotionTier = PromotionTier.NONE.name,
                promoted = false,
                premiumPaymentMode = PremiumPaymentMode.NONE.name,
                oneTimePaidAmount = 0.0,
                status = ListingStatus.ACTIVE.name,
                inquiriesCount = 0L,
                latitude = 55.6673,
                longitude = 12.5503,
                sellerVerified = true,
                sellerRating = 4.9,
                sellerReviewCount = 1,
                sellerLastSeenAtMillis = nordicLastSeen,
                createdAtMillis = baseNow - 95_000L,
                updatedAtMillis = baseNow - 95_000L
            )
        )
        dao.upsertListings(initialListings)
    }

    private suspend fun getOrCreateLocalProfile(fallbackName: String = "Local Neighbor"): SellerProfileEntity {
        val existing = dao.getSellerProfile(localUserId)
        if (existing != null) return existing
        val now = System.currentTimeMillis()
        val cleanName = fallbackName.trim().take(60).ifBlank { "Local Neighbor" }
        val defaultCountry = MarketplaceRegions.defaultCountry()
        val defaultState = defaultCountry.states.firstOrNull()?.name.orEmpty()
        val created = SellerProfileEntity(
            userId = localUserId,
            displayName = if (cleanName.length < 2) "Neighbor" else cleanName,
            bio = "Active local buyer & seller on LocalTrust.",
            neighborhood = "${defaultCountry.defaultCity}, ${defaultCountry.name}",
            countryCode = defaultCountry.code,
            countryName = defaultCountry.name,
            state = defaultState,
            city = defaultCountry.defaultCity,
            locality = "",
            accountType = AccountType.PERSONAL.name,
            monetizationPlan = MonetizationPlan.FREE.name,
            promoCredits = 3L,
            responseRate = "Usually replies in < 1 hr",
            verified = false,
            verificationMethod = "Unverified Account",
            ratingAverage = 0.0,
            reviewCount = 0,
            positiveCount = 0,
            negativeCount = 0,
            latitude = null,
            longitude = null,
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
        longitude: Double?,
        countryCode: String,
        countryName: String,
        state: String,
        city: String,
        locality: String,
        showLastSeen: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanName = displayName.trim().take(60)
            require(cleanName.length >= 2) { "Display name must be at least 2 characters" }
            val cleanHood = neighborhood.trim().take(80)
            require(cleanHood.isNotEmpty()) { "Locality / Neighborhood is required" }

            val now = System.currentTimeMillis()
            val current = getOrCreateLocalProfile(cleanName)
            val resolvedCountry = MarketplaceRegions.findCountry(countryCode)
            val obfuscated = LocationPrivacyHelper.obfuscateToNeighborhood(latitude, longitude, localUserId)
            val updatedProfile = current.copy(
                displayName = cleanName,
                bio = bio.trim().take(300),
                neighborhood = cleanHood,
                countryCode = countryCode.trim().uppercase().take(8).ifBlank { current.countryCode },
                countryName = countryName.trim().take(60).ifBlank { resolvedCountry?.name ?: current.countryName },
                state = state.trim().take(80).ifBlank { if (countryCode.isNotBlank()) "" else current.state },
                city = city.trim().take(80).ifBlank { if (countryCode.isNotBlank()) "" else current.city },
                locality = locality.trim().take(80).ifBlank { if (countryCode.isNotBlank()) cleanHood else current.locality },
                responseRate = responseRate.trim().take(50).ifBlank { "Usually replies quickly" },
                latitude = obfuscated?.first ?: current.latitude,
                longitude = obfuscated?.second ?: current.longitude,
                showLastSeen = showLastSeen,
                lastSeenAtMillis = if (showLastSeen) now else 0L,
                updatedAtMillis = now
            )
            dao.upsertSellerProfile(updatedProfile)

            val activeBiz = dao.getBusinessPage(localUserId)?.takeIf {
                updatedProfile.accountType == AccountType.BUSINESS.name && it.active
            }
            val ownListings = dao.getListingsBySeller(localUserId)
            if (ownListings.isNotEmpty()) {
                dao.upsertListings(
                    ownListings.map {
                        it.copy(
                            sellerName = if (activeBiz == null) cleanName else it.sellerName,
                            sellerShowLastSeen = showLastSeen,
                            sellerLastSeenAtMillis = if (showLastSeen) now else 0L
                        )
                    }
                )
            }
        }
    }

    override suspend fun submitVerificationRequest(
        method: VerificationMethodOption,
        submittedNote: String,
        countryCode: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanNote = submittedNote.trim().take(300)
            require(cleanNote.length >= 5) { "Please describe your verification details (min 5 characters)." }
            getOrCreateLocalProfile()
            dao.insertVerificationRequest(
                VerificationRequestEntity(
                    id = "ver_${UUID.randomUUID().toString().take(12)}",
                    userId = localUserId,
                    requestedMethod = method.name,
                    submittedNote = cleanNote,
                    countryCode = countryCode.trim().uppercase().take(8).ifBlank { MarketplaceRegions.defaultCountryCode() },
                    status = "PENDING_REVIEW",
                    createdAtMillis = System.currentTimeMillis()
                )
            )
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
        registrationDetails: BusinessRegistrationDetails
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanName = businessName.trim().take(80)
            require(cleanName.length >= 2) { "Business name must be at least 2 characters" }
            val cleanHood = neighborhood.trim().take(80)
            require(cleanHood.isNotEmpty()) { "Location / Locality is required" }
            val cleanTags = serviceTags.map { it.trim().take(40) }.filter { it.isNotEmpty() }.take(8)
            val cleanBanner = bannerUrl.trim().take(140_000)
            val cleanLogo = logoUrl.trim().take(140_000)
            val cleanReturnPolicy = returnPolicy.trim().take(240)
            val cleanRegNumber = registrationDetails.registrationNumber.trim().take(64)
            val cleanYearEstablished = registrationDetails.yearEstablished.trim().take(8)
            require(BusinessRegistrationHelper.isValidEstablishedYear(cleanYearEstablished)) {
                "Enter a valid 4-digit year established"
            }
            val cleanEntityType = registrationDetails.legalEntityType.trim().take(60)
            val cleanVatId = registrationDetails.vatOrTaxId.trim().take(64)
            val cleanBizAddress = registrationDetails.businessAddress.trim().take(160)
            val now = System.currentTimeMillis()
            val existing = dao.getBusinessPage(localUserId)
            val profile = getOrCreateLocalProfile(cleanName)
            val showLastSeen = profile.showLastSeen
            val resolvedCountryCode = countryCode.trim().uppercase().take(8)
                .ifBlank { existing?.countryCode.orEmpty().ifBlank { profile.countryCode } }
            val resolvedCountryName = countryName.trim().take(60)
                .ifBlank { MarketplaceRegions.findCountry(resolvedCountryCode)?.name ?: existing?.countryName.orEmpty().ifBlank { profile.countryName } }
            val resolvedState = state.trim().take(80).ifBlank { if (countryCode.isNotBlank()) "" else existing?.state ?: profile.state }
            val resolvedCity = city.trim().take(80).ifBlank { if (countryCode.isNotBlank()) "" else existing?.city ?: profile.city }
            val resolvedLocality = locality.trim().take(80).ifBlank { if (countryCode.isNotBlank()) cleanHood else existing?.locality ?: profile.locality }
            val obfuscated = LocationPrivacyHelper.obfuscateToNeighborhood(latitude, longitude, localUserId)

            dao.upsertBusinessPage(
                BusinessPageEntity(
                    id = localUserId,
                    ownerId = localUserId,
                    businessName = cleanName,
                    tagline = tagline.trim().take(120),
                    description = description.trim().take(600),
                    categoryFocus = categoryFocus.name,
                    neighborhood = cleanHood,
                    countryCode = resolvedCountryCode,
                    countryName = resolvedCountryName,
                    state = resolvedState,
                    city = resolvedCity,
                    locality = resolvedLocality,
                    hoursText = hoursText.trim().take(80),
                    returnPolicy = cleanReturnPolicy,
                    invoiceAvailable = invoiceAvailable,
                    registrationNumber = cleanRegNumber,
                    yearEstablished = cleanYearEstablished,
                    legalEntityType = cleanEntityType,
                    vatOrTaxId = cleanVatId,
                    businessAddress = cleanBizAddress,
                    websiteOrHandle = websiteOrHandle.trim().take(120),
                    seoSlug = toSeoSlug(cleanName),
                    serviceTags = cleanTags,
                    bannerUrl = cleanBanner,
                    logoUrl = cleanLogo,
                    active = active,
                    planTier = existing?.planTier ?: profile.monetizationPlan,
                    verified = existing?.verified ?: false,
                    ratingAverage = profile.ratingAverage,
                    reviewCount = profile.reviewCount,
                    positiveCount = profile.positiveCount,
                    negativeCount = profile.negativeCount,
                    latitude = obfuscated?.first ?: existing?.latitude ?: profile.latitude,
                    longitude = obfuscated?.second ?: existing?.longitude ?: profile.longitude,
                    lastSeenAtMillis = if (showLastSeen) now else 0L,
                    createdAtMillis = existing?.createdAtMillis ?: now,
                    updatedAtMillis = now
                )
            )

            dao.upsertSellerProfile(
                profile.copy(
                    accountType = if (active) AccountType.BUSINESS.name else AccountType.PERSONAL.name,
                    latitude = obfuscated?.first ?: profile.latitude,
                    longitude = obfuscated?.second ?: profile.longitude,
                    lastSeenAtMillis = if (showLastSeen) now else 0L,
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
                            sellerShowLastSeen = showLastSeen,
                            sellerLastSeenAtMillis = if (showLastSeen) now else 0L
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
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = sanitizeListingInput(title, description, price, priceType, locationName, attributes, tags)
            val cleanPhotos = photoUrls.map { it.trim() }.filter { it.isNotEmpty() }.take(5)
            val cleanCondition = condition.trim().take(40)
                .ifBlank { clean.attributes["condition"].orEmpty().trim().take(40) }
            val cleanDimensions = estimatedDimensions.trim().take(60)
            val cleanGarageTag = garageSaleTag.trim().take(60)
            val cleanGarageWindow = garageSaleWindow.trim().take(60)
            val cleanAvailableCount = availableCount.coerceIn(1, 9999)
            val profile = getOrCreateLocalProfile(sellerProfile.displayName)
            val activeBiz = businessPage?.takeIf {
                profile.accountType == AccountType.BUSINESS.name && it.active
            }
            val sellerName = (activeBiz?.businessName ?: profile.displayName).trim().take(60).ifBlank { "Local Neighbor" }

            val resolvedCountryCode = countryCode.trim().uppercase().take(8).ifBlank { profile.countryCode }
            val resolvedCountryName = countryName.trim().take(60)
                .ifBlank { MarketplaceRegions.findCountry(resolvedCountryCode)?.name ?: profile.countryName }
            val resolvedCurrency = currencyCode.trim().uppercase().take(8)
                .ifBlank { MarketplaceRegions.currencyCodeForCountry(resolvedCountryCode) }
            val resolvedState = state.trim().take(80).ifBlank { if (countryCode.isNotBlank()) "" else profile.state }
            val resolvedCity = city.trim().take(80).ifBlank { if (countryCode.isNotBlank()) "" else profile.city }
            val resolvedLocality = locality.trim().take(80).ifBlank { if (countryCode.isNotBlank()) clean.locationName else profile.locality }

            val effectiveTier: PromotionTier
            val paymentMode: PremiumPaymentMode
            var pendingBoostAmount = 0.0
            when {
                promotionTier == PromotionTier.NONE -> {
                    effectiveTier = PromotionTier.NONE
                    paymentMode = PremiumPaymentMode.NONE
                }
                payOneTime -> {
                    effectiveTier = PromotionTier.NONE
                    paymentMode = PremiumPaymentMode.NONE
                    pendingBoostAmount = promotionTier.localizedOneTimeAmount(resolvedCurrency, resolvedCountryCode)
                }
                profile.promoCredits >= promotionTier.creditCost -> {
                    effectiveTier = promotionTier
                    paymentMode = PremiumPaymentMode.PLAN_CREDIT
                }
                else -> {
                    val localLabel = promotionTier.localizedOneTimePriceLabel(resolvedCurrency, resolvedCountryCode)
                    error("Not enough plan boost credits. Choose Pay One-Time ($localLabel) or request a plan upgrade.")
                }
            }

            val newId = "local_${UUID.randomUUID().toString().take(12)}"
            val obfuscated = LocationPrivacyHelper.obfuscateToNeighborhood(latitude, longitude, newId)
            val now = System.currentTimeMillis()
            val resolvedExpiresAtMillis = expiresAt?.let { it.seconds * 1000L }
                ?: (now + 30L * 24L * 3600L * 1000L)
            val showLastSeen = profile.showLastSeen
            val createdListing = ListingEntity(
                    id = newId,
                    sellerId = localUserId,
                    sellerName = sellerName,
                    sellerAccountType = if (activeBiz != null) AccountType.BUSINESS.name else AccountType.PERSONAL.name,
                    businessId = if (activeBiz != null) localUserId else null,
                    title = clean.title,
                    description = clean.description,
                    category = category.name,
                    condition = cleanCondition,
                    price = clean.price,
                    priceType = priceType.name,
                    currencyCode = resolvedCurrency,
                    locationName = clean.locationName,
                    countryCode = resolvedCountryCode,
                    countryName = resolvedCountryName,
                    state = resolvedState,
                    city = resolvedCity,
                    locality = resolvedLocality,
                    attributes = clean.attributes,
                    tags = clean.tags,
                    photoUrls = cleanPhotos.take(1),
                    safeZoneName = safeZoneName.trim().take(120),
                    buyerProtectionEnabled = buyerProtectionEnabled,
                    seoSlug = clean.seoSlug,
                    promotionTier = effectiveTier.name,
                    promoted = effectiveTier != PromotionTier.NONE,
                    premiumPaymentMode = paymentMode.name,
                    oneTimePaidAmount = 0.0,
                    status = if (initialStatus == ListingStatus.PENDING) ListingStatus.PENDING.name else ListingStatus.ACTIVE.name,
                    inquiriesCount = 0L,
                    verifiedInquiryCount = 0L,
                    latitude = obfuscated?.first ?: profile.latitude,
                    longitude = obfuscated?.second ?: profile.longitude,
                    sellerVerified = false,
                    sellerRating = profile.ratingAverage,
                    sellerReviewCount = profile.reviewCount,
                    sellerShowLastSeen = showLastSeen,
                    sellerLastSeenAtMillis = if (showLastSeen) now else 0L,
                    expiresAtMillis = resolvedExpiresAtMillis,
                    carryability = carryability.name,
                    estimatedDimensions = cleanDimensions,
                    garageSaleTag = cleanGarageTag,
                    garageSaleWindow = cleanGarageWindow,
                    availableCount = cleanAvailableCount,
                    boostGuaranteeCredits = if (paymentMode == PremiumPaymentMode.PLAN_CREDIT) effectiveTier.creditCost else 0L,
                    boostGuaranteeExpiresAtMillis = if (paymentMode == PremiumPaymentMode.PLAN_CREDIT) now + BoostGuaranteePolicy.GUARANTEE_WINDOW_MILLIS else null,
                    boostGuaranteeRefunded = false,
                    postedFromCountryCode = postedFromCountryCode.trim().uppercase(Locale.US).take(8),
                    sellerHomeCountryCode = sellerHomeCountryCode.trim().uppercase(Locale.US).take(8)
                        .ifBlank { profile.countryCode.trim().uppercase(Locale.US).take(8) },
                    originConfidence = originConfidence.trim().uppercase(Locale.US)
                        .takeIf { it in setOf("GPS", "SIM_NETWORK", "LOCALE", "UNVERIFIED") }
                        .orEmpty(),
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            dao.upsertListingWithGallery(
                createdListing,
                cleanPhotos.takeIf { it.isNotEmpty() }?.let {
                    ListingMediaEntity(
                        listingId = newId,
                        photoUrls = it,
                        updatedAtMillis = now
                    )
                }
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
            if (payOneTime && pendingBoostAmount > 0.0) {
                dao.insertCheckoutReceipt(
                    CheckoutReceiptEntity(
                        id = "chk_${UUID.randomUUID().toString().take(12)}",
                        userId = localUserId,
                        itemType = CheckoutItemType.PROMO_BOOST.name,
                        itemLabel = "${promotionTier.label} (${clean.title.take(48)})",
                        listingId = newId,
                        amount = pendingBoostAmount,
                        currencyCode = resolvedCurrency,
                        formattedTotal = MarketplaceRegions.formatCurrencyAmount(pendingBoostAmount, resolvedCurrency, resolvedCountryCode),
                        paymentMethodLabel = CheckoutReceipt.PENDING_BILLING_LABEL,
                        status = "PENDING_PAYMENT_VERIFICATION",
                        createdAtMillis = now
                    )
                )
            }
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
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val existing = dao.getListingById(listingId) ?: error("Listing not found")
            require(existing.status !in listOf(ListingStatus.RESERVED.name, ListingStatus.SOLD.name)) {
                "Reserved or sold listings cannot be edited."
            }
            val clean = sanitizeListingInput(title, description, price, priceType, locationName, attributes, tags)
            val cleanPhotos = photoUrls.map { it.trim() }.filter { it.isNotEmpty() }.take(5)
            val cleanCondition = condition.trim().take(40)
                .ifBlank { clean.attributes["condition"].orEmpty().trim().take(40) }
                .ifBlank { existing.condition }
            val resolvedCountryCode = countryCode.trim().uppercase().take(8).ifBlank { existing.countryCode }
            val resolvedCountryName = countryName.trim().take(60)
                .ifBlank { MarketplaceRegions.findCountry(resolvedCountryCode)?.name ?: existing.countryName }
            val resolvedCurrency = currencyCode.trim().uppercase().take(8)
                .ifBlank {
                    if (countryCode.isNotBlank()) MarketplaceRegions.currencyCodeForCountry(resolvedCountryCode)
                    else existing.currencyCode
                }
            val obfuscated = LocationPrivacyHelper.obfuscateToNeighborhood(latitude, longitude, listingId)
            val profile = dao.getSellerProfile(localUserId)
            val showLastSeen = profile?.showLastSeen ?: true
            val now = System.currentTimeMillis()
            val updatedListing = existing.copy(
                    title = clean.title,
                    description = clean.description,
                    category = category.name,
                    condition = cleanCondition,
                    price = clean.price,
                    priceType = priceType.name,
                    currencyCode = resolvedCurrency,
                    locationName = clean.locationName,
                    countryCode = resolvedCountryCode,
                    countryName = resolvedCountryName,
                    state = state.trim().take(80).ifBlank { if (countryCode.isNotBlank()) "" else existing.state },
                    city = city.trim().take(80).ifBlank { if (countryCode.isNotBlank()) "" else existing.city },
                    locality = locality.trim().take(80).ifBlank { if (countryCode.isNotBlank()) clean.locationName else existing.locality },
                    attributes = clean.attributes,
                    tags = clean.tags,
                    photoUrls = cleanPhotos.take(1),
                    safeZoneName = safeZoneName.trim().take(120),
                    buyerProtectionEnabled = buyerProtectionEnabled,
                    seoSlug = clean.seoSlug,
                    status = status.name,
                    latitude = obfuscated?.first ?: existing.latitude,
                    longitude = obfuscated?.second ?: existing.longitude,
                    expiresAtMillis = expiresAt?.let { it.seconds * 1000L } ?: existing.expiresAtMillis,
                    carryability = carryability.name,
                    estimatedDimensions = estimatedDimensions.trim().take(60),
                    garageSaleTag = garageSaleTag.trim().take(60),
                    garageSaleWindow = garageSaleWindow.trim().take(60),
                    availableCount = availableCount.coerceIn(1, 9999),
                    sellerShowLastSeen = showLastSeen,
                    sellerLastSeenAtMillis = if (showLastSeen) now else 0L,
                    updatedAtMillis = now
                )
            dao.upsertListingWithGallery(
                updatedListing,
                cleanPhotos.takeIf { it.isNotEmpty() }?.let {
                    ListingMediaEntity(
                        listingId = listingId,
                        photoUrls = it,
                        updatedAtMillis = now
                    )
                }
            )
        }
    }

    override suspend fun toggleListingStatus(listingId: String, nextStatus: ListingStatus): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val existing = dao.getListingById(listingId) ?: error("Listing not found")
                val currentStatus = existing.toModel().effectiveStatusEnum()
                require(currentStatus != ListingStatus.SOLD) { "Sold listings cannot be reactivated." }
                require(
                    (currentStatus != ListingStatus.RESERVED || nextStatus == ListingStatus.ACTIVE) &&
                        (nextStatus != ListingStatus.RESERVED || currentStatus == ListingStatus.ACTIVE)
                ) { "This reservation status change is not allowed." }
                require(
                    nextStatus == ListingStatus.SOLD || currentStatus != ListingStatus.EXPIRED
                ) { "This listing has expired. Edit it and set a new expiry before reactivating it." }
                val isSold = nextStatus == ListingStatus.SOLD
                dao.upsertListing(
                    existing.copy(
                        status = nextStatus.name,
                        promoted = if (isSold) false else existing.promoted,
                        promotionTier = if (isSold) PromotionTier.NONE.name else existing.promotionTier,
                        premiumPaymentMode = if (isSold) PremiumPaymentMode.NONE.name else existing.premiumPaymentMode,
                        oneTimePaidAmount = if (isSold) 0.0 else existing.oneTimePaidAmount,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }
        }

    override suspend fun setAwayMode(pauseAll: Boolean): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val fromStatus = if (pauseAll) ListingStatus.ACTIVE else ListingStatus.PAUSED
            val toStatus = if (pauseAll) ListingStatus.PAUSED else ListingStatus.ACTIVE
            val own = dao.getListingsBySeller(localUserId).filter {
                it.status == fromStatus.name && it.toModel().effectiveStatusEnum() == fromStatus
            }
            val now = System.currentTimeMillis()
            if (own.isNotEmpty()) {
                dao.upsertListings(own.map { it.copy(status = toStatus.name, updatedAtMillis = now) })
            }
            own.size
        }
    }

    override suspend fun updateListingPrice(listingId: String, newPrice: Double): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val existing = dao.getListingById(listingId) ?: error("Listing not found")
                val currentStatus = existing.toModel().effectiveStatusEnum()
                require(currentStatus !in listOf(ListingStatus.RESERVED, ListingStatus.SOLD, ListingStatus.EXPIRED)) {
                    "Reserved, sold or expired listings cannot have their price changed."
                }
                val cleanPrice = newPrice.coerceIn(0.0, 10_000_000.0)
                val nextPrev = when {
                    cleanPrice < existing.price && existing.price > 0.0 -> existing.price
                    cleanPrice > existing.price && (existing.previousPrice == null || cleanPrice >= existing.previousPrice) -> null
                    else -> existing.previousPrice
                }
                dao.upsertListing(
                    existing.copy(
                        price = cleanPrice,
                        previousPrice = nextPrev,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }
        }

    override suspend fun getListingGalleryPhotos(listingId: String): Result<List<String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val media = dao.getListingMedia(listingId)?.photoUrls.orEmpty()
                if (media.isNotEmpty()) media
                else dao.getListingById(listingId)?.photoUrls.orEmpty()
            }
        }

    override suspend fun promoteListing(
        listingId: String,
        tier: PromotionTier,
        sellerProfile: SellerProfile,
        payOneTime: Boolean,
        currencyCode: String,
        countryCode: String,
        paymentMethodLabel: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(tier != PromotionTier.NONE) { "Select a promotion tier" }
            val profile = getOrCreateLocalProfile(sellerProfile.displayName)
            val resolvedCountry = countryCode.trim().uppercase().ifBlank {
                profile.countryCode.ifBlank { MarketplaceRegions.defaultCountryCode() }
            }
            val resolvedCurrency = currencyCode.trim().uppercase().ifBlank {
                MarketplaceRegions.currencyCodeForCountry(resolvedCountry)
            }
            val now = System.currentTimeMillis()
            val existing = dao.getListingById(listingId) ?: error("Listing not found")
            require(
                existing.toModel().effectiveStatusEnum() in listOf(ListingStatus.ACTIVE, ListingStatus.PAUSED)
            ) { "Only non-expired active or paused listings can be promoted." }

            if (payOneTime) {
                val paid = tier.localizedOneTimeAmount(resolvedCurrency, resolvedCountry)
                dao.insertCheckoutReceipt(
                    CheckoutReceiptEntity(
                        id = "chk_${UUID.randomUUID().toString().take(12)}",
                        userId = localUserId,
                        itemType = CheckoutItemType.PROMO_BOOST.name,
                        itemLabel = tier.label,
                        listingId = listingId,
                        amount = paid,
                        currencyCode = resolvedCurrency,
                        formattedTotal = MarketplaceRegions.formatCurrencyAmount(paid, resolvedCurrency, resolvedCountry),
                        paymentMethodLabel = paymentMethodLabel.ifBlank { CheckoutReceipt.PENDING_BILLING_LABEL },
                        status = "PENDING_PAYMENT_VERIFICATION",
                        createdAtMillis = now
                    )
                )
                return@runCatching
            }

            require(profile.promoCredits >= tier.creditCost) {
                "Not enough plan boost credits. Choose Pay One-Time (${tier.localizedOneTimePriceLabel(resolvedCurrency, resolvedCountry)}) or request a plan upgrade."
            }
            dao.upsertListing(
                existing.copy(
                    promotionTier = tier.name,
                    promoted = true,
                    premiumPaymentMode = PremiumPaymentMode.PLAN_CREDIT.name,
                    oneTimePaidAmount = 0.0,
                    boostGuaranteeCredits = tier.creditCost,
                    boostGuaranteeExpiresAtMillis = now + BoostGuaranteePolicy.GUARANTEE_WINDOW_MILLIS,
                    boostGuaranteeRefunded = false,
                    updatedAtMillis = now
                )
            )
            dao.upsertSellerProfile(
                profile.copy(
                    promoCredits = (profile.promoCredits - tier.creditCost).coerceAtLeast(0L),
                    lastSeenAtMillis = now,
                    updatedAtMillis = now
                )
            )
        }
    }

    override suspend fun updateListingQuantity(listingId: String, availableCount: Int): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val existing = dao.getListingById(listingId) ?: error("Listing not found")
                val cleanCount = availableCount.coerceIn(0, 9999)
                val now = System.currentTimeMillis()
                if (cleanCount == 0) {
                    dao.upsertListing(
                        existing.copy(
                            availableCount = 0,
                            status = ListingStatus.SOLD.name,
                            promoted = false,
                            promotionTier = PromotionTier.NONE.name,
                            premiumPaymentMode = PremiumPaymentMode.NONE.name,
                            oneTimePaidAmount = 0.0,
                            updatedAtMillis = now
                        )
                    )
                } else {
                    val nextStatus = if (existing.status == ListingStatus.SOLD.name) {
                        ListingStatus.ACTIVE.name
                    } else {
                        existing.status
                    }
                    dao.upsertListing(
                        existing.copy(
                            availableCount = cleanCount,
                            status = nextStatus,
                            updatedAtMillis = now
                        )
                    )
                }
            }
        }

    override suspend fun sellOneOrMarkSold(listingId: String): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val existing = dao.getListingById(listingId) ?: error("Listing not found")
                require(
                    existing.status != ListingStatus.SOLD.name &&
                        existing.status != ListingStatus.RESERVED.name &&
                        existing.status != ListingStatus.EXPIRED.name
                ) {
                    "Expired, reserved, or already sold listings cannot deduct stock."
                }
                val expiresAtMillis = existing.expiresAtMillis
                require(expiresAtMillis == null || expiresAtMillis > System.currentTimeMillis()) {
                    "Expired listings must be renewed before deducting stock."
                }
                val currentQty = existing.availableCount.coerceAtLeast(1)
                val now = System.currentTimeMillis()
                if (currentQty > 1) {
                    val remaining = currentQty - 1
                    dao.upsertListing(
                        existing.copy(
                            availableCount = remaining,
                            status = existing.status,
                            updatedAtMillis = now
                        )
                    )
                    remaining
                } else {
                    dao.upsertListing(
                        existing.copy(
                            availableCount = 0,
                            status = ListingStatus.SOLD.name,
                            promoted = false,
                            promotionTier = PromotionTier.NONE.name,
                            premiumPaymentMode = PremiumPaymentMode.NONE.name,
                            oneTimePaidAmount = 0.0,
                            updatedAtMillis = now
                        )
                    )
                    0
                }
            }
        }

    override suspend fun claimBoostGuaranteeRefund(listingId: String): Result<Long> =
        withContext(Dispatchers.IO) {
            runCatching {
                val existing = dao.getListingById(listingId) ?: error("Listing not found")
                val model = existing.toModel()
                val now = System.currentTimeMillis()
                require(model.isEligibleForGuaranteeRefund(now)) {
                    "This listing is not yet eligible for an Inquiry Guarantee credit refund."
                }
                val refundCredits = BoostGuaranteePolicy.refundCreditsFor(existing.boostGuaranteeCredits)
                require(refundCredits > 0L) { "No guaranteed credit refund available." }
                val profile = getOrCreateLocalProfile()
                dao.upsertListing(
                    existing.copy(
                        boostGuaranteeRefunded = true,
                        promoted = false,
                        promotionTier = PromotionTier.NONE.name,
                        premiumPaymentMode = PremiumPaymentMode.NONE.name,
                        oneTimePaidAmount = 0.0,
                        updatedAtMillis = now
                    )
                )
                dao.upsertSellerProfile(
                    profile.copy(
                        promoCredits = (profile.promoCredits + refundCredits).coerceAtMost(1000L),
                        lastGuaranteeRefundListingId = listingId,
                        updatedAtMillis = now
                    )
                )
                refundCredits
            }
        }

    override suspend fun markListingSold(listingId: String): Result<Unit> =
        toggleListingStatus(listingId, ListingStatus.SOLD)

    override suspend fun deleteListing(listingId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val activeOrderCount = dao.countActiveEscrowOrdersForListing(listingId)
            require(activeOrderCount == 0) {
                "Cannot delete listing while a Safe-Meetup order is active or disputed."
            }
            dao.deleteListingWithRelatedData(listingId)
        }
    }

    override suspend fun selectMonetizationPlan(
        plan: MonetizationPlan,
        currentCredits: Long,
        hasBusinessPage: Boolean,
        currencyCode: String,
        countryCode: String,
        paymentMethodLabel: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val profile = getOrCreateLocalProfile()
            val now = System.currentTimeMillis()
            val resolvedCountry = countryCode.trim().uppercase().ifBlank {
                profile.countryCode.ifBlank { MarketplaceRegions.defaultCountryCode() }
            }
            val resolvedCurrency = currencyCode.trim().uppercase().ifBlank {
                MarketplaceRegions.currencyCodeForCountry(resolvedCountry)
            }
            val localizedAmount = plan.localizedMonthlyAmount(resolvedCurrency, resolvedCountry)

            if (plan == MonetizationPlan.FREE || localizedAmount <= 0.0) {
                dao.upsertSellerProfile(
                    profile.copy(
                        lastSeenAtMillis = now,
                        updatedAtMillis = now
                    )
                )
                return@runCatching
            }

            dao.insertCheckoutReceipt(
                CheckoutReceiptEntity(
                    id = "chk_${UUID.randomUUID().toString().take(12)}",
                    userId = localUserId,
                    itemType = CheckoutItemType.PLAN_UPGRADE.name,
                    itemLabel = "${plan.label} Monthly Plan",
                    listingId = null,
                    amount = localizedAmount,
                    currencyCode = resolvedCurrency,
                    formattedTotal = plan.localizedMonthlyLabel(resolvedCurrency, resolvedCountry),
                    paymentMethodLabel = paymentMethodLabel.ifBlank { CheckoutReceipt.PENDING_BILLING_LABEL },
                    status = "PENDING_PAYMENT_VERIFICATION",
                    createdAtMillis = now
                )
            )
        }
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
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(targetUserId != localUserId) { "You cannot review your own profile." }
            val cleanOrderId = orderId.trim()
            require(cleanOrderId.isNotBlank()) {
                "Complete a safe-meetup order before submitting a review."
            }
            val orderEntity = dao.getEscrowOrderById(cleanOrderId)
                ?: error("Completed order not found for this review.")
            require(orderEntity.status == EscrowStatus.RELEASED.name) {
                "You can review this member after confirming meetup completion."
            }
            if (reviewRole == ReviewRole.BUYER_REVIEW) {
                require(orderEntity.sellerId == localUserId && orderEntity.buyerId == targetUserId) {
                    "Only the seller of a completed order can review this buyer."
                }
            } else {
                require(orderEntity.buyerId == localUserId && orderEntity.sellerId == targetUserId) {
                    "Only the buyer of a completed order can review this seller."
                }
            }
            val cleanComment = comment.trim().take(400)
            require(cleanComment.length >= 3) { "Review comment must be at least 3 characters" }
            val cleanReasonTag = ReviewReasonTag.fromRaw(reasonTag)?.name.orEmpty()
            if (sentiment == ReviewSentiment.NEGATIVE) {
                require(cleanReasonTag.isNotEmpty()) { "Select a reason tag when leaving a negative review." }
            }
            val clampedRating = rating.coerceIn(1, 5)
            val cleanReviewer = reviewerName.trim().take(60).ifBlank { "Local Neighbor" }
            val now = System.currentTimeMillis()

            dao.insertReview(
                ProfileReviewEntity(
                    id = "${cleanOrderId}_$localUserId",
                    targetUserId = targetUserId,
                    reviewerId = localUserId,
                    reviewerName = cleanReviewer,
                    orderId = cleanOrderId,
                    reviewRole = reviewRole.name,
                    rating = clampedRating,
                    sentiment = sentiment.name,
                    comment = cleanComment,
                    listingTitle = listingTitle.trim().take(100).ifBlank { orderEntity.listingTitle },
                    reasonTag = cleanReasonTag,
                    createdAtMillis = now
                )
            )
        }
    }

    override suspend fun replyToProfileReview(
        targetUserId: String,
        reviewId: String,
        replyText: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(targetUserId == localUserId) { "Only the reviewed seller can post a public reply." }
            val cleanReply = replyText.trim().take(300)
            require(cleanReply.length >= 2) { "Reply must be at least 2 characters." }
            val existing = dao.getReviewById(reviewId) ?: error("Review not found.")
            require(existing.sellerReply.isBlank()) {
                "You have already posted a public reply to this review."
            }
            dao.insertReview(
                existing.copy(
                    sellerReply = cleanReply,
                    sellerReplyAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    override suspend fun postListingComment(
        listingId: String,
        authorName: String,
        text: String,
        commentKind: String,
        rating: Int?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanText = text.trim().take(400)
            require(cleanText.length >= 2) { "Comment must be at least 2 characters." }
            val normalizedKind = if (commentKind == "REVIEW") "REVIEW" else "QUESTION"
            if (normalizedKind == "REVIEW") {
                val orderEntity = dao.getEscrowOrderById("${listingId}_$localUserId")
                require(
                    orderEntity != null &&
                        orderEntity.buyerId == localUserId &&
                        orderEntity.status == EscrowStatus.RELEASED.name
                ) {
                    "Complete a Safe-Meetup order on this item before leaving a verified review."
                }
            }
            dao.insertListingComment(
                ListingCommentEntity(
                    id = "cmt_${UUID.randomUUID().toString().take(12)}",
                    listingId = listingId,
                    authorId = localUserId,
                    authorName = authorName.trim().take(60).ifBlank { "Local Neighbor" },
                    text = cleanText,
                    commentKind = normalizedKind,
                    rating = if (normalizedKind == "REVIEW") rating?.coerceIn(1, 5) else null,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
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
                            currencyCode = listing.effectiveCurrencyCode,
                            category = listing.category,
                            sellerName = listing.sellerName.take(60),
                            locationName = listing.locationName.take(80),
                            countryCode = listing.countryCode,
                            countryName = listing.countryName,
                            state = listing.state,
                            city = listing.city,
                            locality = listing.locality,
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
        offerAmount: Double?,
        photoUrl: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(listing.sellerId != localUserId) { "Cannot message yourself on your own listing." }
            val cleanText = initialMessage.trim().take(500)
            require(cleanText.isNotEmpty()) { "Message cannot be empty" }
            val cleanBuyerName = buyerName.trim().take(60).ifBlank { "Local Buyer" }
            val cleanOffer = offerAmount?.takeIf { it >= 0.0 }?.coerceAtMost(10_000_000.0)
            val cleanPhotoUrl = photoUrl.trim()
                .takeIf { it.isNotEmpty() && it.length <= 140_000 }
                .orEmpty()
            val convId = "${listing.id}_$localUserId"
            val now = System.currentTimeMillis()
            val participants = listOf(localUserId, listing.sellerId)
            val storedListing = dao.getListingById(listing.id) ?: error("Listing no longer exists.")
            require(storedListing.toModel().effectiveStatusEnum() == ListingStatus.ACTIVE) {
                "This listing is not accepting new inquiries."
            }

            val conversation = ConversationEntity(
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
                    offerAmount = cleanOffer,
                    buyerUnreadCount = 0,
                    sellerUnreadCount = 1,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )

            val message = ChatMessageEntity(
                    id = "msg_${UUID.randomUUID().toString().take(12)}",
                    conversationId = convId,
                    senderId = localUserId,
                    senderName = cleanBuyerName,
                    text = cleanText,
                    offerPrice = cleanOffer,
                    photoUrl = cleanPhotoUrl,
                    participantUids = participants,
                    createdAtMillis = now
                )
            dao.saveInquiryAndCount(conversation, message, listing.id, now)
            convId
        }
    }

    override suspend fun sendMessage(
        conversation: Conversation,
        senderName: String,
        text: String,
        offerPrice: Double?,
        photoUrl: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanText = text.trim().take(500)
            require(cleanText.isNotEmpty()) { "Message cannot be empty" }
            val cleanSender = senderName.trim().take(60).ifBlank { "Member" }
            val cleanOffer = offerPrice?.takeIf { it >= 0.0 }?.coerceAtMost(10_000_000.0)
            val cleanPhotoUrl = photoUrl.trim()
                .takeIf { it.isNotEmpty() && it.length <= 140_000 }
                .orEmpty()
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
                    photoUrl = cleanPhotoUrl,
                    participantUids = conversation.participantUids,
                    createdAtMillis = now
                )
            )

            if (existingConv != null) {
                val isBuyerSending = localUserId == existingConv.buyerId
                dao.upsertConversation(
                    existingConv.copy(
                        lastMessageText = cleanText,
                        lastSenderId = localUserId,
                        offerAmount = cleanOffer ?: existingConv.offerAmount,
                        buyerUnreadCount = if (isBuyerSending) 0 else existingConv.buyerUnreadCount + 1,
                        sellerUnreadCount = if (isBuyerSending) existingConv.sellerUnreadCount + 1 else 0,
                        updatedAtMillis = now
                    )
                )
            }
        }
    }

    override suspend fun markConversationRead(conversation: Conversation): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (localUserId == conversation.buyerId) {
                    dao.clearBuyerUnread(conversation.id)
                } else if (localUserId == conversation.sellerId) {
                    dao.clearSellerUnread(conversation.id)
                }
            }
        }

    override suspend fun submitSafetyReport(
        targetType: ReportTargetType,
        targetId: String,
        targetLabel: String,
        reason: ReportReason,
        details: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanDetails = details.trim().take(500)
            require(cleanDetails.length >= 5) { "Please provide at least 5 characters of details." }
            dao.insertSafetyReport(
                SafetyReportEntity(
                    id = "rpt_${UUID.randomUUID().toString().take(12)}",
                    reporterId = localUserId,
                    targetType = targetType.name,
                    targetId = targetId.trim().take(120),
                    targetLabel = targetLabel.trim().take(120),
                    reason = reason.name,
                    details = cleanDetails,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    override suspend fun blockUser(
        blockedUserId: String,
        blockedName: String,
        reason: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(blockedUserId.isNotBlank() && blockedUserId != localUserId) { "Cannot block yourself." }
            dao.upsertBlockedUser(
                BlockedUserEntity(
                    blockedUserId = blockedUserId,
                    userId = localUserId,
                    blockedName = blockedName.trim().take(60).ifBlank { "User" },
                    reason = reason.trim().take(200),
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    override suspend fun unblockUser(blockedUserId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            dao.deleteBlockedUser(localUserId, blockedUserId)
        }
    }

    override suspend fun createEscrowOrder(
        listing: Listing,
        buyerName: String,
        safeZoneName: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(listing.sellerId != localUserId) { "Sellers cannot start buyer protection on their own listing." }
            val liveListing = dao.getListingById(listing.id) ?: error("Listing no longer exists.")
            require(liveListing.toModel().effectiveStatusEnum() == ListingStatus.ACTIVE) {
                "This listing is unavailable or has expired."
            }
            require(liveListing.buyerProtectionEnabled) {
                "Safe-Meetup Order Tracker is disabled by the seller for this listing."
            }
            val orderId = "${listing.id}_$localUserId"
            val existingOrder = dao.getEscrowOrderById(orderId)
            if (existingOrder != null && existingOrder.status != EscrowStatus.CANCELLED.name) {
                error("You already have an active meetup order for this listing.")
            }
            val now = System.currentTimeMillis()
            val resolvedZone = safeZoneName.trim().take(120)
                .ifBlank { liveListing.safeZoneName.ifBlank { liveListing.locationName } }
                .ifBlank { "Public Safe Zone" }
            val formattedAmount = MarketplaceRegions.formatCurrencyAmount(
                liveListing.price,
                liveListing.currencyCode,
                liveListing.countryCode
            ).take(40)
            val generatedPin = String.format(
                java.util.Locale.US,
                "%04d",
                java.security.SecureRandom().nextInt(10000)
            )

            dao.upsertEscrowOrder(
                EscrowOrderEntity(
                    id = orderId,
                    listingId = liveListing.id,
                    listingTitle = liveListing.title.take(100),
                    buyerId = localUserId,
                    buyerName = buyerName.trim().take(60).ifBlank { "Local Buyer" },
                    sellerId = liveListing.sellerId,
                    sellerName = liveListing.sellerName.trim().take(60).ifBlank { "Local Seller" },
                    participantUids = listOf(localUserId, liveListing.sellerId),
                    amount = liveListing.price.coerceAtLeast(0.0),
                    currencyCode = liveListing.currencyCode,
                    formattedAmount = formattedAmount,
                    safeZoneName = resolvedZone,
                    handoffPin = generatedPin,
                    disputeReason = "",
                    disputeResolutionNote = "",
                    status = EscrowStatus.ESCROW_HELD.name,
                    createdAtMillis = existingOrder?.createdAtMillis ?: now,
                    updatedAtMillis = now
                )
            )
            if (liveListing.availableCount <= 1) {
                dao.upsertListing(
                    liveListing.copy(
                        status = ListingStatus.RESERVED.name,
                        updatedAtMillis = now
                    )
                )
            }
            orderId
        }
    }

    override suspend fun advanceEscrowOrder(
        order: EscrowOrder,
        nextStatus: EscrowStatus,
        safeZoneName: String?,
        enteredPin: String?,
        disputeReason: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val existing = dao.getEscrowOrderById(order.id) ?: error("Meetup order not found")
            require(localUserId in existing.participantUids) { "Only order participants can update meetup status." }
            val currentStatus = com.example.model.safeEnum(existing.status, EscrowStatus.ESCROW_HELD)
            when (nextStatus) {
                EscrowStatus.RELEASED -> {
                    require(localUserId == existing.buyerId) { "Only the buyer can confirm meetup completion." }
                    require(currentStatus == EscrowStatus.DELIVERED_CONFIRMED) {
                        "Seller must confirm item handover before completion."
                    }
                }
                EscrowStatus.DELIVERED_CONFIRMED -> {
                    require(localUserId == existing.sellerId) { "Only the seller can mark handover complete." }
                    require(currentStatus in listOf(EscrowStatus.ESCROW_HELD, EscrowStatus.MEETUP_SCHEDULED)) {
                        "Invalid transition to handover confirmation."
                    }
                    if (existing.handoffPin.isNotBlank()) {
                        require(enteredPin?.trim() == existing.handoffPin.trim()) {
                            "Enter the buyer's 4-digit Handoff PIN to confirm physical handover."
                        }
                    }
                }
                EscrowStatus.MEETUP_SCHEDULED -> {
                    require(currentStatus in listOf(EscrowStatus.ESCROW_HELD, EscrowStatus.MEETUP_SCHEDULED)) {
                        "Meetup can only be scheduled from a reserved order."
                    }
                }
                EscrowStatus.CANCELLED -> {
                    require(currentStatus in listOf(EscrowStatus.ESCROW_HELD, EscrowStatus.MEETUP_SCHEDULED)) {
                        "Only open reserved/scheduled orders can be cancelled."
                    }
                }
                EscrowStatus.DISPUTED -> {
                    require(currentStatus in listOf(EscrowStatus.ESCROW_HELD, EscrowStatus.MEETUP_SCHEDULED, EscrowStatus.DELIVERED_CONFIRMED)) {
                        "Order is already finalized."
                    }
                }
                EscrowStatus.ESCROW_HELD -> Unit
            }
            val now = System.currentTimeMillis()
            val cleanDisputeReason = if (nextStatus == EscrowStatus.DISPUTED && disputeReason.isNotBlank()) {
                disputeReason.trim().take(300)
            } else {
                existing.disputeReason
            }
            dao.upsertEscrowOrder(
                existing.copy(
                    status = nextStatus.name,
                    safeZoneName = safeZoneName?.trim()?.take(120)?.ifBlank { existing.safeZoneName } ?: existing.safeZoneName,
                    disputeReason = cleanDisputeReason,
                    updatedAtMillis = now
                )
            )
            val listing = dao.getListingById(existing.listingId)
            if (listing != null) {
                if (nextStatus == EscrowStatus.MEETUP_SCHEDULED &&
                    listing.status == ListingStatus.ACTIVE.name &&
                    listing.availableCount <= 1
                ) {
                    dao.upsertListing(
                        listing.copy(
                            status = ListingStatus.RESERVED.name,
                            updatedAtMillis = now
                        )
                    )
                } else if (nextStatus == EscrowStatus.RELEASED &&
                    listing.status in listOf(ListingStatus.ACTIVE.name, ListingStatus.RESERVED.name)
                ) {
                    if (listing.availableCount > 1) {
                        dao.upsertListing(
                            listing.copy(
                                availableCount = listing.availableCount - 1,
                                status = ListingStatus.ACTIVE.name,
                                updatedAtMillis = now
                            )
                        )
                    } else {
                        dao.upsertListing(
                            listing.copy(
                                availableCount = 0,
                                status = ListingStatus.SOLD.name,
                                promoted = false,
                                promotionTier = PromotionTier.NONE.name,
                                premiumPaymentMode = PremiumPaymentMode.NONE.name,
                                oneTimePaidAmount = 0.0,
                                updatedAtMillis = now
                            )
                        )
                    }
                } else if (nextStatus == EscrowStatus.CANCELLED &&
                    listing.status == ListingStatus.RESERVED.name
                ) {
                    dao.upsertListing(
                        listing.copy(
                            status = ListingStatus.ACTIVE.name,
                            updatedAtMillis = now
                        )
                    )
                }
            }
        }
    }

    override suspend fun resolveDisputedOrder(
        order: EscrowOrder,
        nextStatus: EscrowStatus,
        resolutionNote: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(nextStatus == EscrowStatus.RELEASED || nextStatus == EscrowStatus.CANCELLED) {
                "Disputed orders can only be resolved to Completed or Cancelled."
            }
            val existing = dao.getEscrowOrderById(order.id) ?: error("Disputed order not found.")
            require(existing.status == EscrowStatus.DISPUTED.name) {
                "Order is no longer disputed."
            }
            val now = System.currentTimeMillis()
            dao.upsertEscrowOrder(
                existing.copy(
                    status = nextStatus.name,
                    disputeResolutionNote = resolutionNote.trim().take(400),
                    updatedAtMillis = now
                )
            )
            val listing = dao.getListingById(existing.listingId)
            if (listing != null) {
                if (nextStatus == EscrowStatus.RELEASED &&
                    listing.status in listOf(ListingStatus.ACTIVE.name, ListingStatus.RESERVED.name)
                ) {
                    if (listing.availableCount > 1) {
                        dao.upsertListing(
                            listing.copy(
                                availableCount = listing.availableCount - 1,
                                status = ListingStatus.ACTIVE.name,
                                updatedAtMillis = now
                            )
                        )
                    } else {
                        dao.upsertListing(
                            listing.copy(
                                availableCount = 0,
                                status = ListingStatus.SOLD.name,
                                promoted = false,
                                promotionTier = PromotionTier.NONE.name,
                                premiumPaymentMode = PremiumPaymentMode.NONE.name,
                                oneTimePaidAmount = 0.0,
                                updatedAtMillis = now
                            )
                        )
                    }
                } else if (nextStatus == EscrowStatus.CANCELLED &&
                    listing.status == ListingStatus.RESERVED.name
                ) {
                    dao.upsertListing(
                        listing.copy(
                            status = ListingStatus.ACTIVE.name,
                            updatedAtMillis = now
                        )
                    )
                }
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

            data class RegionalSeed(
                val title: String,
                val cat: ListingCategory,
                val catSelection: CategorySelection,
                val price: Double,
                val priceType: PriceType,
                val countryCode: String,
                val state: String,
                val city: String,
                val locality: String,
                val lat: Double,
                val lon: Double
            )

            val starterItems = listOf(
                RegionalSeed(
                    "Artisan Espresso Machine · Brass",
                    ListingCategory.PRODUCTS,
                    CategorySelection("Home & Personal Items", "Home Appliances & Kitchen", "Kitchen Appliances & Cookware"),
                    340.0, PriceType.NEGOTIABLE, "DE", "Berlin", "Berlin", "Prenzlauer Berg", 52.5388, 13.4244
                ),
                RegionalSeed(
                    "Local Garden Design & Seasonal Pruning",
                    ListingCategory.SERVICES,
                    CategorySelection("Jobs & Services", "Services", "Renovation & Designs"),
                    65.0, PriceType.HOURLY, "GB", "England", "London", "Camden", 51.5390, -0.1426
                ),
                RegionalSeed(
                    "2022 Folding City Commuter Bike",
                    ListingCategory.VEHICLES,
                    CategorySelection("Leisure / Sports / Hobbies", "Sports & Outdoors", "Cycling"),
                    1450.0, PriceType.FIXED, "MY", "Kuala Lumpur", "Kuala Lumpur", "Mont Kiara", 3.1698, 101.6512
                ),
                RegionalSeed(
                    "Bright Nordic Guest Studio · Södermalm",
                    ListingCategory.HOUSING,
                    CategorySelection("Property", "Properties for Rent", "Apartments", "Studio"),
                    9800.0, PriceType.FIXED, "SE", "Stockholm County", "Stockholm", "Södermalm", 59.3171, 18.0686
                ),
                RegionalSeed(
                    "Weekend Tool Library & Sauna Meetup",
                    ListingCategory.COMMUNITY,
                    CategorySelection("Everything Else", "Items for Swap"),
                    0.0, PriceType.FREE, "FI", "Uusimaa", "Helsinki", "Punavuori", 60.1613, 24.9389
                ),
                RegionalSeed(
                    "Oslo Fjord Roof Box & Ski Rack",
                    ListingCategory.PRODUCTS,
                    CategorySelection("Autos", "Car Accessories & Parts", "Interior & Exterior"),
                    2400.0, PriceType.NEGOTIABLE, "NO", "Oslo", "Oslo", "Frogner", 59.9178, 10.7061
                )
            )
            val entities = starterItems.mapIndexed { idx, spec ->
                val country = MarketplaceRegions.findCountry(spec.countryCode)
                val obfuscated = LocationPrivacyHelper.obfuscateToNeighborhood(spec.lat, spec.lon)
                ListingEntity(
                    id = "local_seed_${now}_$idx",
                    sellerId = localUserId,
                    sellerName = sellerName,
                    sellerAccountType = if (activeBiz != null) AccountType.BUSINESS.name else AccountType.PERSONAL.name,
                    businessId = if (activeBiz != null) localUserId else null,
                    title = spec.title,
                    description = "Ready for local pickup or scheduling in ${spec.locality}, ${spec.city} (${country?.name ?: spec.countryCode}).",
                    category = spec.cat.name,
                    price = spec.price,
                    priceType = spec.priceType.name,
                    currencyCode = country?.currencyCode ?: "EUR",
                    locationName = "${spec.locality}, ${spec.city}",
                    countryCode = spec.countryCode,
                    countryName = country?.name ?: spec.countryCode,
                    state = spec.state,
                    city = spec.city,
                    locality = spec.locality,
                    attributes = MarketplaceCategories.applyToAttributes(emptyMap(), spec.catSelection),
                    tags = listOf(spec.cat.shortLabel.lowercase(), spec.city.lowercase(), "local"),
                    seoSlug = toSeoSlug(spec.title),
                    promotionTier = PromotionTier.NONE.name,
                    promoted = false,
                    premiumPaymentMode = PremiumPaymentMode.NONE.name,
                    oneTimePaidAmount = 0.0,
                    status = ListingStatus.ACTIVE.name,
                    inquiriesCount = 0L,
                    latitude = obfuscated?.first,
                    longitude = obfuscated?.second,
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

    override suspend fun deleteMyAccount(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            dao.deleteListingMediaForSeller(localUserId)
            dao.deleteListingsBySeller(localUserId)
            dao.deleteCommentsByAuthor(localUserId)
            dao.deleteReviewsByReviewer(localUserId)
            dao.deleteAllSavedForUser(localUserId)
            dao.deleteAllBlockedForUser(localUserId)
            dao.deleteCheckoutsForUser(localUserId)
            dao.deleteBusinessPageById(localUserId)
            dao.deleteSellerProfileById(localUserId)
        }
    }
}

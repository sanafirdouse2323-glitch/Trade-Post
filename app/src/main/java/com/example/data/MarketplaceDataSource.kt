package com.example.data

import com.example.model.AdCampaignDraft
import com.example.model.AdvertisingCampaign
import com.example.model.BlockedUser
import com.example.model.BusinessPage
import com.example.model.BusinessRegistrationDetails
import com.example.model.CarryabilityTier
import com.example.model.ChatMessage
import com.example.model.CheckoutReceipt
import com.example.model.Conversation
import com.example.model.EscrowOrder
import com.example.model.EscrowStatus
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.model.ListingComment
import com.example.model.ListingStatus
import com.example.model.MarketplaceCategories
import com.example.model.MonetizationPlan
import com.example.model.PriceType
import com.example.model.ProfileReview
import com.example.model.PromotionTier
import com.example.model.ReportReason
import com.example.model.ReportTargetType
import com.example.model.ReviewRole
import com.example.model.ReviewSentiment
import com.example.model.SafetyReport
import com.example.model.SavedListing
import com.example.model.SellerProfile
import com.example.model.VerificationMethodOption
import com.example.model.VerificationRequest
import com.example.model.toSeoSlug
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

data class ListingsPageResult(
    val items: List<Listing>,
    val hasMore: Boolean,
    val nextCursor: String?
)

interface MarketplaceDataSource {
    fun observeActiveListings(): Flow<List<Listing>>
    fun observeActiveListingsPaged(limit: Int): Flow<List<Listing>> =
        observeActiveListings().map { it.take(limit) }
    suspend fun fetchActiveListingsPage(
        pageSize: Int,
        afterCursor: String? = null
    ): Result<ListingsPageResult> = runCatching {
        val all = observeActiveListings().first()
        val slice = if (afterCursor.isNullOrBlank()) {
            all
        } else {
            val idx = all.indexOfFirst { it.id == afterCursor }
            if (idx >= 0) all.drop(idx + 1) else emptyList()
        }
        val items = slice.take(pageSize)
        ListingsPageResult(
            items = items,
            hasMore = slice.size > pageSize,
            nextCursor = items.lastOrNull()?.id
        )
    }
    fun observeMyListings(sellerId: String): Flow<List<Listing>>
    fun observeSavedListings(userId: String): Flow<List<SavedListing>>
    fun observeActiveBusinesses(): Flow<List<BusinessPage>>
    fun observeAllSellers(): Flow<List<SellerProfile>>
    fun observeSellerProfile(userId: String): Flow<SellerProfile?>
    fun observeBusinessPage(businessId: String): Flow<BusinessPage?>
    fun observeProfileReviews(targetUserId: String): Flow<List<ProfileReview>>
    fun observeListingComments(listingId: String): Flow<List<ListingComment>>
    fun observeConversations(userId: String): Flow<List<Conversation>>
    fun observeConversation(conversationId: String): Flow<Conversation?>
    fun observeMessages(conversationId: String): Flow<List<ChatMessage>>
    fun observeBlockedUsers(userId: String): Flow<List<BlockedUser>>
    fun observeVerificationRequests(userId: String): Flow<List<VerificationRequest>>
    fun observeCheckoutReceipts(userId: String): Flow<List<CheckoutReceipt>>
    fun observeEscrowOrders(userId: String): Flow<List<EscrowOrder>>
    fun observeIsAdmin(): Flow<Boolean> = flowOf(false)
    fun observeMyAdvertisingCampaigns(userId: String): Flow<List<AdvertisingCampaign>> = flowOf(emptyList())
    fun observeLiveAdvertisingCampaigns(): Flow<List<AdvertisingCampaign>> = flowOf(emptyList())
    fun observeAllAdvertisingCampaigns(): Flow<List<AdvertisingCampaign>> = flowOf(emptyList())
    fun observeAllSafetyReports(): Flow<List<SafetyReport>> = flowOf(emptyList())
    fun observeAllVerificationRequests(): Flow<List<VerificationRequest>> = flowOf(emptyList())
    fun observeAllDisputedOrders(): Flow<List<EscrowOrder>> = flowOf(emptyList())

    suspend fun submitAdvertisingCampaign(draft: AdCampaignDraft): Result<String> =
        Result.failure(UnsupportedOperationException("Cloud advertising is unavailable in local guest mode."))

    suspend fun quoteAdvertisingCampaign(campaignId: String, amount: Double, currencyCode: String, adminNotes: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("Administrator privileges required."))

    suspend fun verifyAdvertisingCampaignPayment(campaignId: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("Administrator privileges required."))

    suspend fun publishAdvertisingCampaign(campaignId: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("Administrator privileges required."))

    suspend fun pauseAdvertisingCampaign(campaignId: String, adminNotes: String = ""): Result<Unit> =
        Result.failure(UnsupportedOperationException("Administrator privileges required."))

    suspend fun resumeAdvertisingCampaign(campaignId: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("Administrator privileges required."))

    suspend fun completeAdvertisingCampaign(campaignId: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("Administrator privileges required."))

    suspend fun rejectAdvertisingCampaign(campaignId: String, adminNotes: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("Administrator privileges required."))

    suspend fun getSellerProfileOnce(userId: String): Result<SellerProfile?>
    suspend fun getBusinessPageOnce(businessId: String): Result<BusinessPage?>

    suspend fun ensureSellerProfile(defaultDisplayName: String): Result<Unit>
    suspend fun touchLastSeen(): Result<Unit>
    suspend fun updateSellerProfile(
        displayName: String,
        bio: String,
        neighborhood: String,
        responseRate: String,
        latitude: Double? = null,
        longitude: Double? = null,
        countryCode: String = "",
        countryName: String = "",
        state: String = "",
        city: String = "",
        locality: String = "",
        showLastSeen: Boolean = true
    ): Result<Unit>

    suspend fun submitVerificationRequest(
        method: VerificationMethodOption,
        submittedNote: String,
        countryCode: String
    ): Result<Unit>

    suspend fun saveBusinessPage(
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
        latitude: Double? = null,
        longitude: Double? = null,
        countryCode: String = "",
        countryName: String = "",
        state: String = "",
        city: String = "",
        locality: String = "",
        bannerUrl: String = "",
        logoUrl: String = "",
        returnPolicy: String = "",
        invoiceAvailable: Boolean = false,
        registrationDetails: BusinessRegistrationDetails = BusinessRegistrationDetails()
    ): Result<Unit>

    suspend fun createListing(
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
        payOneTime: Boolean = false,
        latitude: Double? = null,
        longitude: Double? = null,
        countryCode: String = "",
        countryName: String = "",
        state: String = "",
        city: String = "",
        locality: String = "",
        currencyCode: String = "",
        photoUrls: List<String> = emptyList(),
        safeZoneName: String = "",
        buyerProtectionEnabled: Boolean = true,
        condition: String = "",
        expiresAt: Timestamp? = null,
        initialStatus: ListingStatus = ListingStatus.ACTIVE,
        carryability: CarryabilityTier = CarryabilityTier.NONE,
        estimatedDimensions: String = "",
        garageSaleTag: String = "",
        garageSaleWindow: String = "",
        availableCount: Int = 1,
        postedFromCountryCode: String = "",
        sellerHomeCountryCode: String = "",
        originConfidence: String = ""
    ): Result<String>

    suspend fun updateListing(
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
        latitude: Double? = null,
        longitude: Double? = null,
        countryCode: String = "",
        countryName: String = "",
        state: String = "",
        city: String = "",
        locality: String = "",
        currencyCode: String = "",
        photoUrls: List<String> = emptyList(),
        safeZoneName: String = "",
        buyerProtectionEnabled: Boolean = true,
        condition: String = "",
        expiresAt: Timestamp? = null,
        carryability: CarryabilityTier = CarryabilityTier.NONE,
        estimatedDimensions: String = "",
        garageSaleTag: String = "",
        garageSaleWindow: String = "",
        availableCount: Int = 1
    ): Result<Unit>

    suspend fun toggleListingStatus(listingId: String, nextStatus: ListingStatus): Result<Unit>
    suspend fun setAwayMode(pauseAll: Boolean): Result<Int> = Result.success(0)
    suspend fun updateListingPrice(listingId: String, newPrice: Double): Result<Unit> = Result.success(Unit)
    suspend fun updateListingQuantity(listingId: String, availableCount: Int): Result<Unit> = Result.success(Unit)
    suspend fun sellOneOrMarkSold(listingId: String): Result<Int> = markListingSold(listingId).map { 0 }
    suspend fun claimBoostGuaranteeRefund(listingId: String): Result<Long> = Result.success(0L)
    suspend fun getListingGalleryPhotos(listingId: String): Result<List<String>> = Result.success(emptyList())

    suspend fun promoteListing(
        listingId: String,
        tier: PromotionTier,
        sellerProfile: SellerProfile,
        payOneTime: Boolean = false,
        currencyCode: String = "",
        countryCode: String = "",
        paymentMethodLabel: String = CheckoutReceipt.PENDING_BILLING_LABEL
    ): Result<Unit>

    suspend fun markListingSold(listingId: String): Result<Unit>
    suspend fun deleteListing(listingId: String): Result<Unit>

    suspend fun selectMonetizationPlan(
        plan: MonetizationPlan,
        currentCredits: Long,
        hasBusinessPage: Boolean,
        currencyCode: String = "",
        countryCode: String = "",
        paymentMethodLabel: String = CheckoutReceipt.PENDING_BILLING_LABEL
    ): Result<Unit>

    suspend fun submitProfileReview(
        targetUserId: String,
        orderId: String,
        reviewerName: String,
        rating: Int,
        sentiment: ReviewSentiment,
        comment: String,
        listingTitle: String = "",
        reasonTag: String = "",
        reviewRole: ReviewRole = ReviewRole.SELLER_REVIEW
    ): Result<Unit>

    suspend fun replyToProfileReview(
        targetUserId: String,
        reviewId: String,
        replyText: String
    ): Result<Unit> = Result.success(Unit)

    suspend fun postListingComment(
        listingId: String,
        authorName: String,
        text: String,
        commentKind: String = "QUESTION",
        rating: Int? = null
    ): Result<Unit>

    suspend fun toggleSaveListing(listing: Listing, currentlySaved: Boolean): Result<Unit>

    suspend fun startOrSendInitialInquiry(
        listing: Listing,
        buyerName: String,
        initialMessage: String,
        offerAmount: Double?,
        photoUrl: String = ""
    ): Result<String>

    suspend fun sendMessage(
        conversation: Conversation,
        senderName: String,
        text: String,
        offerPrice: Double?,
        photoUrl: String = ""
    ): Result<Unit>

    suspend fun markConversationRead(conversation: Conversation): Result<Unit> = Result.success(Unit)

    suspend fun submitSafetyReport(
        targetType: ReportTargetType,
        targetId: String,
        targetLabel: String,
        reason: ReportReason,
        details: String
    ): Result<Unit>

    suspend fun blockUser(
        blockedUserId: String,
        blockedName: String,
        reason: String = ""
    ): Result<Unit>

    suspend fun unblockUser(blockedUserId: String): Result<Unit>

    suspend fun createEscrowOrder(
        listing: Listing,
        buyerName: String,
        safeZoneName: String
    ): Result<String>

    suspend fun advanceEscrowOrder(
        order: EscrowOrder,
        nextStatus: EscrowStatus,
        safeZoneName: String? = null,
        enteredPin: String? = null,
        disputeReason: String = ""
    ): Result<Unit>

    suspend fun resolveDisputedOrder(
        order: EscrowOrder,
        nextStatus: EscrowStatus,
        resolutionNote: String
    ): Result<Unit> = Result.failure(UnsupportedOperationException("Moderator privileges required."))

    suspend fun reviewSafetyReport(
        reportId: String,
        nextStatus: String,
        resolutionNote: String
    ): Result<Unit> = Result.failure(UnsupportedOperationException("Moderator privileges required."))

    suspend fun moderateListingStatus(
        listingId: String,
        nextStatus: ListingStatus,
        reportId: String? = null,
        resolutionNote: String = ""
    ): Result<Unit> = Result.failure(UnsupportedOperationException("Moderator privileges required."))

    suspend fun reviewVerificationRequest(
        request: VerificationRequest,
        approve: Boolean,
        decisionNote: String
    ): Result<Unit> = Result.failure(UnsupportedOperationException("Moderator privileges required."))

    suspend fun seedStarterCatalog(
        sellerProfile: SellerProfile,
        businessPage: BusinessPage?
    ): Result<Int>

    suspend fun deleteMyAccount(): Result<Unit> = Result.success(Unit)
}

internal data class SanitizedListingFields(
    val title: String,
    val description: String,
    val locationName: String,
    val price: Double,
    val attributes: Map<String, String>,
    val tags: List<String>,
    val seoSlug: String
)

internal fun sanitizeListingInput(
    title: String,
    description: String,
    price: Double,
    priceType: PriceType,
    locationName: String,
    attributes: Map<String, String>,
    tags: List<String>
): SanitizedListingFields {
    val cleanTitle = title.trim().take(100)
    require(cleanTitle.length >= 3) { "Title must be at least 3 characters" }
    val cleanDesc = description.trim().take(1000)
    require(cleanDesc.length >= 5) { "Description must be at least 5 characters" }
    val cleanLoc = locationName.trim().take(80)
    require(cleanLoc.length >= 2) { "Location must be at least 2 characters" }
    val cleanPrice = if (priceType == PriceType.FREE) {
        0.0
    } else {
        require(price.isFinite() && price >= 0.0) { "Please enter a valid price" }
        price.coerceIn(0.0, 10_000_000.0)
    }
    val validAttributes = attributes
        .entries
        .mapNotNull { (k, v) ->
            val ck = k.trim()
            val cv = v.trim()
            if (ck.isNotEmpty() && ck.length <= 40 && cv.isNotEmpty() && cv.length <= 100) ck to cv else null
        }
    val cleanAttributes = (
        validAttributes.filter { (k, _) -> k in MarketplaceCategories.CATEGORY_ATTR_KEYS } +
            validAttributes.filterNot { (k, _) -> k in MarketplaceCategories.CATEGORY_ATTR_KEYS }
        )
        .take(MarketplaceCategories.MAX_LISTING_ATTRIBUTES)
        .toMap()
    val cleanTags = tags.map { it.trim().take(40) }.filter { it.isNotEmpty() }.take(8)
    return SanitizedListingFields(
        title = cleanTitle,
        description = cleanDesc,
        locationName = cleanLoc,
        price = cleanPrice,
        attributes = cleanAttributes,
        tags = cleanTags,
        seoSlug = toSeoSlug(cleanTitle)
    )
}

private val SAFE_RASTER_DATA_IMAGE_REGEX =
    Regex("^data:image/(jpeg|jpg|png|webp);base64,[A-Za-z0-9+/=]+$")

internal const val MAX_INLINE_IMAGE_URL_LEN = 140_000

internal fun isSafeImageUrl(url: String): Boolean {
    val trimmed = url.trim()
    if (trimmed.isEmpty() || trimmed.length > MAX_INLINE_IMAGE_URL_LEN) return false
    if (trimmed.any { it.isWhitespace() }) return false
    return trimmed.startsWith("https://", ignoreCase = true) ||
        SAFE_RASTER_DATA_IMAGE_REGEX.matches(trimmed)
}

internal fun sanitizeImageUrl(url: String): String {
    val trimmed = url.trim()
    return if (isSafeImageUrl(trimmed)) trimmed else ""
}

internal fun sanitizeImageUrls(urls: List<String>, maxCount: Int = 5): List<String> =
    urls.map { it.trim() }
        .filter { isSafeImageUrl(it) }
        .take(maxCount)

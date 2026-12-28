package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.model.BlockedUser
import com.example.model.BoostGuaranteePolicy
import com.example.model.BusinessPage
import com.example.model.ChatMessage
import com.example.model.CheckoutReceipt
import com.example.model.Conversation
import com.example.model.EscrowOrder
import com.example.model.Listing
import com.example.model.ListingStatus
import com.example.model.ListingComment
import com.example.model.PremiumPaymentMode
import com.example.model.ProfileReview
import com.example.model.PromotionTier
import com.example.model.SafetyReport
import com.example.model.SavedListing
import com.example.model.SellerProfile
import com.example.model.VerificationRequest
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

class RoomTypeConverters {
    @TypeConverter
    fun fromStringList(list: List<String>): String = JSONArray(list).toString()

    @TypeConverter
    fun toStringList(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx -> arr.optString(idx) }.filter { it.isNotEmpty() }
        }.getOrDefault(emptyList())
    }

    @TypeConverter
    fun fromStringMap(map: Map<String, String>): String = JSONObject(map).toString()

    @TypeConverter
    fun toStringMap(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    put(key, obj.optString(key))
                }
            }
        }.getOrDefault(emptyMap())
    }
}

private fun Long.toTimestamp(): Timestamp {
    val rawSeconds = Math.floorDiv(this, 1000L)
    val minSeconds = -62135596800L
    val maxSeconds = 253402300799L
    val seconds = rawSeconds.coerceIn(minSeconds, maxSeconds)
    val nanos = if (seconds == rawSeconds) {
        (Math.floorMod(this, 1000L) * 1_000_000L).toInt()
    } else {
        0
    }
    return Timestamp(seconds, nanos)
}

@Entity(tableName = "seller_profiles")
data class SellerProfileEntity(
    @PrimaryKey val userId: String,
    val displayName: String,
    val bio: String,
    val neighborhood: String,
    val countryCode: String = "",
    val countryName: String = "",
    val state: String = "",
    val city: String = "",
    val locality: String = "",
    val accountType: String,
    val monetizationPlan: String,
    val promoCredits: Long,
    val responseRate: String,
    val verified: Boolean = false,
    val verificationMethod: String = "Unverified Account",
    val ratingAverage: Double = 0.0,
    val reviewCount: Int = 0,
    val positiveCount: Int = 0,
    val negativeCount: Int = 0,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val showLastSeen: Boolean = true,
    val lastGuaranteeRefundListingId: String = "",
    val lastSeenAtMillis: Long = 0L,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toModel(): SellerProfile = SellerProfile(
        id = userId,
        userId = userId,
        displayName = displayName,
        bio = bio,
        neighborhood = neighborhood,
        countryCode = countryCode,
        countryName = countryName,
        state = state,
        city = city,
        locality = locality,
        accountType = accountType,
        monetizationPlan = monetizationPlan,
        promoCredits = promoCredits,
        responseRate = responseRate,
        verified = verified,
        verificationMethod = verificationMethod,
        ratingAverage = ratingAverage,
        reviewCount = reviewCount,
        positiveCount = positiveCount,
        negativeCount = negativeCount,
        latitude = latitude,
        longitude = longitude,
        showLastSeen = showLastSeen,
        lastGuaranteeRefundListingId = lastGuaranteeRefundListingId,
        lastSeenAt = (if (lastSeenAtMillis > 0L) lastSeenAtMillis else updatedAtMillis).toTimestamp(),
        createdAt = createdAtMillis.toTimestamp(),
        updatedAt = updatedAtMillis.toTimestamp()
    )
}

@Entity(
    tableName = "business_pages",
    indices = [Index(value = ["active", "updatedAtMillis"], name = "idx_business_pages_active_updated")]
)
data class BusinessPageEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val businessName: String,
    val tagline: String,
    val description: String,
    val categoryFocus: String,
    val neighborhood: String,
    val countryCode: String = "",
    val countryName: String = "",
    val state: String = "",
    val city: String = "",
    val locality: String = "",
    val hoursText: String,
    val returnPolicy: String = "",
    val invoiceAvailable: Boolean = false,
    val registrationNumber: String = "",
    val yearEstablished: String = "",
    val legalEntityType: String = "",
    val vatOrTaxId: String = "",
    val businessAddress: String = "",
    val websiteOrHandle: String,
    val seoSlug: String,
    val serviceTags: List<String>,
    val bannerUrl: String = "",
    val logoUrl: String = "",
    val active: Boolean,
    val planTier: String,
    val verified: Boolean = false,
    val ratingAverage: Double = 0.0,
    val reviewCount: Int = 0,
    val positiveCount: Int = 0,
    val negativeCount: Int = 0,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val lastSeenAtMillis: Long = 0L,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toModel(): BusinessPage = BusinessPage(
        id = id,
        ownerId = ownerId,
        businessName = businessName,
        tagline = tagline,
        description = description,
        categoryFocus = categoryFocus,
        neighborhood = neighborhood,
        countryCode = countryCode,
        countryName = countryName,
        state = state,
        city = city,
        locality = locality,
        hoursText = hoursText,
        returnPolicy = returnPolicy,
        invoiceAvailable = invoiceAvailable,
        registrationNumber = registrationNumber,
        yearEstablished = yearEstablished,
        legalEntityType = legalEntityType,
        vatOrTaxId = vatOrTaxId,
        businessAddress = businessAddress,
        websiteOrHandle = websiteOrHandle,
        seoSlug = seoSlug,
        serviceTags = serviceTags,
        bannerUrl = bannerUrl,
        logoUrl = logoUrl,
        active = active,
        planTier = planTier,
        verified = verified,
        ratingAverage = ratingAverage,
        reviewCount = reviewCount,
        positiveCount = positiveCount,
        negativeCount = negativeCount,
        latitude = latitude,
        longitude = longitude,
        lastSeenAt = (if (lastSeenAtMillis > 0L) lastSeenAtMillis else updatedAtMillis).toTimestamp(),
        createdAt = createdAtMillis.toTimestamp(),
        updatedAt = updatedAtMillis.toTimestamp()
    )
}

@Entity(
    tableName = "listings",
    indices = [
        Index(value = ["sellerId"], name = "idx_listings_seller_id"),
        Index(value = ["status", "createdAtMillis"], name = "idx_listings_status_created")
    ]
)
data class ListingEntity(
    @PrimaryKey val id: String,
    val sellerId: String,
    val sellerName: String,
    val sellerAccountType: String,
    val businessId: String?,
    val title: String,
    val description: String,
    val category: String,
    val condition: String = "",
    val price: Double,
    val previousPrice: Double? = null,
    val priceType: String,
    val currencyCode: String = "EUR",
    val locationName: String,
    val countryCode: String = "",
    val countryName: String = "",
    val state: String = "",
    val city: String = "",
    val locality: String = "",
    val attributes: Map<String, String>,
    val tags: List<String>,
    val photoUrls: List<String> = emptyList(),
    val safeZoneName: String = "",
    val buyerProtectionEnabled: Boolean = true,
    val seoSlug: String,
    val promotionTier: String,
    val promoted: Boolean,
    val premiumPaymentMode: String = "NONE",
    val oneTimePaidAmount: Double = 0.0,
    val status: String,
    val inquiriesCount: Long,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val sellerVerified: Boolean = false,
    val sellerRating: Double = 0.0,
    val sellerReviewCount: Int = 0,
    val sellerShowLastSeen: Boolean = true,
    val sellerLastSeenAtMillis: Long = 0L,
    val expiresAtMillis: Long? = null,
    val verifiedInquiryCount: Long = 0L,
    val carryability: String = "NONE",
    val estimatedDimensions: String = "",
    val garageSaleTag: String = "",
    val garageSaleWindow: String = "",
    val availableCount: Int = 1,
    val boostGuaranteeCredits: Long = 0L,
    val boostGuaranteeExpiresAtMillis: Long? = null,
    val boostGuaranteeRefunded: Boolean = false,
    val postedFromCountryCode: String = "",
    val sellerHomeCountryCode: String = "",
    val originConfidence: String = "",
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toModel(): Listing = Listing(
        id = id,
        sellerId = sellerId,
        sellerName = sellerName,
        sellerAccountType = sellerAccountType,
        businessId = businessId,
        title = title,
        description = description,
        category = category,
        condition = condition,
        price = price,
        previousPrice = previousPrice,
        priceType = priceType,
        currencyCode = currencyCode,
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
        seoSlug = seoSlug,
        promotionTier = promotionTier,
        promoted = promoted,
        premiumPaymentMode = premiumPaymentMode,
        oneTimePaidAmount = oneTimePaidAmount,
        status = status,
        inquiriesCount = inquiriesCount,
        verifiedInquiryCount = verifiedInquiryCount,
        latitude = latitude,
        longitude = longitude,
        sellerVerified = sellerVerified,
        sellerRating = sellerRating,
        sellerReviewCount = sellerReviewCount,
        sellerShowLastSeen = sellerShowLastSeen,
        sellerLastSeenAt = if (sellerLastSeenAtMillis > 0L) sellerLastSeenAtMillis.toTimestamp() else null,
        expiresAt = expiresAtMillis?.takeIf { it > 0L }?.toTimestamp(),
        carryability = carryability,
        estimatedDimensions = estimatedDimensions,
        garageSaleTag = garageSaleTag,
        garageSaleWindow = garageSaleWindow,
        availableCount = availableCount,
        boostGuaranteeCredits = boostGuaranteeCredits,
        boostGuaranteeExpiresAt = boostGuaranteeExpiresAtMillis?.takeIf { it > 0L }?.toTimestamp(),
        boostGuaranteeRefunded = boostGuaranteeRefunded,
        postedFromCountryCode = postedFromCountryCode,
        sellerHomeCountryCode = sellerHomeCountryCode,
        originConfidence = originConfidence,
        createdAt = createdAtMillis.toTimestamp(),
        updatedAt = updatedAtMillis.toTimestamp()
    )
}

@Entity(tableName = "listing_media")
data class ListingMediaEntity(
    @PrimaryKey val listingId: String,
    val photoUrls: List<String> = emptyList(),
    val updatedAtMillis: Long = 0L
)

@Entity(
    tableName = "listing_comments",
    indices = [Index(value = ["listingId", "createdAtMillis"], name = "idx_listing_comments_listing_created")]
)
data class ListingCommentEntity(
    @PrimaryKey val id: String,
    val listingId: String,
    val authorId: String,
    val authorName: String,
    val text: String,
    val commentKind: String = "QUESTION",
    val rating: Int? = null,
    val createdAtMillis: Long
) {
    fun toModel(): ListingComment = ListingComment(
        id = id,
        listingId = listingId,
        authorId = authorId,
        authorName = authorName,
        text = text,
        commentKind = commentKind,
        rating = rating,
        createdAt = createdAtMillis.toTimestamp()
    )
}

@Entity(
    tableName = "profile_reviews",
    indices = [Index(value = ["targetUserId", "createdAtMillis"], name = "idx_profile_reviews_target_created")]
)
data class ProfileReviewEntity(
    @PrimaryKey val id: String,
    val targetUserId: String,
    val reviewerId: String,
    val reviewerName: String,
    val orderId: String = "",
    val reviewRole: String = "SELLER_REVIEW",
    val rating: Int,
    val sentiment: String,
    val reasonTag: String = "",
    val comment: String,
    val listingTitle: String,
    val sellerReply: String = "",
    val sellerReplyAtMillis: Long = 0L,
    val createdAtMillis: Long
) {
    fun toModel(): ProfileReview = ProfileReview(
        id = id,
        targetUserId = targetUserId,
        reviewerId = reviewerId,
        reviewerName = reviewerName,
        orderId = orderId,
        reviewRole = reviewRole,
        rating = rating,
        sentiment = sentiment,
        reasonTag = reasonTag,
        comment = comment,
        listingTitle = listingTitle,
        sellerReply = sellerReply,
        sellerReplyAt = if (sellerReplyAtMillis > 0L) sellerReplyAtMillis.toTimestamp() else null,
        createdAt = createdAtMillis.toTimestamp()
    )
}

@Entity(
    tableName = "saved_listings",
    indices = [Index(value = ["userId", "savedAtMillis"], name = "idx_saved_listings_user_saved")]
)
data class SavedListingEntity(
    @PrimaryKey val listingId: String,
    val userId: String,
    val title: String,
    val price: Double,
    val priceType: String,
    val currencyCode: String = "EUR",
    val category: String,
    val sellerName: String,
    val locationName: String,
    val countryCode: String = "",
    val countryName: String = "",
    val state: String = "",
    val city: String = "",
    val locality: String = "",
    val savedAtMillis: Long
) {
    fun toModel(): SavedListing = SavedListing(
        id = listingId,
        userId = userId,
        listingId = listingId,
        title = title,
        price = price,
        priceType = priceType,
        currencyCode = currencyCode,
        category = category,
        sellerName = sellerName,
        locationName = locationName,
        countryCode = countryCode,
        countryName = countryName,
        state = state,
        city = city,
        locality = locality,
        savedAt = savedAtMillis.toTimestamp()
    )
}

@Entity(
    tableName = "conversations",
    indices = [Index(value = ["updatedAtMillis"], name = "idx_conversations_updated_at")]
)
data class ConversationEntity(
    @PrimaryKey val id: String,
    val listingId: String,
    val listingTitle: String,
    val listingPriceLabel: String,
    val listingCategory: String,
    val sellerId: String,
    val sellerName: String,
    val buyerId: String,
    val buyerName: String,
    val participantUids: List<String>,
    val lastMessageText: String,
    val lastSenderId: String,
    val offerAmount: Double?,
    val buyerUnreadCount: Int = 0,
    val sellerUnreadCount: Int = 0,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toModel(): Conversation = Conversation(
        id = id,
        listingId = listingId,
        listingTitle = listingTitle,
        listingPriceLabel = listingPriceLabel,
        listingCategory = listingCategory,
        sellerId = sellerId,
        sellerName = sellerName,
        buyerId = buyerId,
        buyerName = buyerName,
        participantUids = participantUids,
        lastMessageText = lastMessageText,
        lastSenderId = lastSenderId,
        offerAmount = offerAmount,
        buyerUnreadCount = buyerUnreadCount,
        sellerUnreadCount = sellerUnreadCount,
        createdAt = createdAtMillis.toTimestamp(),
        updatedAt = updatedAtMillis.toTimestamp()
    )
}

@Entity(
    tableName = "chat_messages",
    indices = [Index(value = ["conversationId", "createdAtMillis"], name = "idx_chat_messages_conv_created")]
)
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val senderId: String,
    val senderName: String,
    val text: String,
    val offerPrice: Double?,
    val photoUrl: String = "",
    val participantUids: List<String>,
    val createdAtMillis: Long
) {
    fun toModel(): ChatMessage = ChatMessage(
        id = id,
        conversationId = conversationId,
        senderId = senderId,
        senderName = senderName,
        text = text,
        offerPrice = offerPrice,
        photoUrl = photoUrl,
        participantUids = participantUids,
        createdAt = createdAtMillis.toTimestamp()
    )
}

@Entity(
    tableName = "safety_reports",
    indices = [
        Index(value = ["status"], name = "idx_safety_reports_status"),
        Index(value = ["createdAtMillis"], name = "idx_safety_reports_created_at")
    ]
)
data class SafetyReportEntity(
    @PrimaryKey val id: String,
    val reporterId: String,
    val targetType: String,
    val targetId: String,
    val targetLabel: String,
    val reason: String,
    val details: String,
    val status: String = "OPEN",
    val reviewedBy: String = "",
    val resolutionNote: String = "",
    val updatedAtMillis: Long = 0L,
    val createdAtMillis: Long
) {
    fun toModel(): SafetyReport = SafetyReport(
        id = id,
        reporterId = reporterId,
        targetType = targetType,
        targetId = targetId,
        targetLabel = targetLabel,
        reason = reason,
        details = details,
        status = status,
        reviewedBy = reviewedBy,
        resolutionNote = resolutionNote,
        updatedAt = if (updatedAtMillis > 0L) updatedAtMillis.toTimestamp() else null,
        createdAt = createdAtMillis.toTimestamp()
    )
}

@Entity(
    tableName = "blocked_users",
    indices = [Index(value = ["userId"], name = "idx_blocked_users_user_id")]
)
data class BlockedUserEntity(
    @PrimaryKey val blockedUserId: String,
    val userId: String,
    val blockedName: String,
    val reason: String,
    val createdAtMillis: Long
) {
    fun toModel(): BlockedUser = BlockedUser(
        id = blockedUserId,
        userId = userId,
        blockedUserId = blockedUserId,
        blockedName = blockedName,
        reason = reason,
        createdAt = createdAtMillis.toTimestamp()
    )
}

@Entity(
    tableName = "verification_requests",
    indices = [Index(value = ["userId"], name = "idx_verification_requests_user_id")]
)
data class VerificationRequestEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val requestedMethod: String,
    val submittedNote: String,
    val countryCode: String,
    val status: String = "PENDING_REVIEW",
    val reviewedBy: String = "",
    val decisionNote: String = "",
    val updatedAtMillis: Long = 0L,
    val createdAtMillis: Long
) {
    fun toModel(): VerificationRequest = VerificationRequest(
        id = id,
        userId = userId,
        requestedMethod = requestedMethod,
        submittedNote = submittedNote,
        countryCode = countryCode,
        status = status,
        reviewedBy = reviewedBy,
        decisionNote = decisionNote,
        updatedAt = if (updatedAtMillis > 0L) updatedAtMillis.toTimestamp() else null,
        createdAt = createdAtMillis.toTimestamp()
    )
}

@Entity(
    tableName = "checkout_receipts",
    indices = [Index(value = ["userId", "createdAtMillis"], name = "idx_checkout_receipts_user_created")]
)
data class CheckoutReceiptEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val itemType: String,
    val itemLabel: String,
    val listingId: String? = null,
    val amount: Double,
    val currencyCode: String,
    val formattedTotal: String,
    val paymentMethodLabel: String,
    val status: String = "PENDING_PAYMENT_VERIFICATION",
    val createdAtMillis: Long
) {
    fun toModel(): CheckoutReceipt = CheckoutReceipt(
        id = id,
        userId = userId,
        itemType = itemType,
        itemLabel = itemLabel,
        listingId = listingId,
        amount = amount,
        currencyCode = currencyCode,
        formattedTotal = formattedTotal,
        paymentMethodLabel = paymentMethodLabel,
        status = status,
        createdAt = createdAtMillis.toTimestamp()
    )
}

@Entity(
    tableName = "escrow_orders",
    indices = [Index(value = ["listingId", "status"], name = "idx_escrow_orders_listing_status")]
)
data class EscrowOrderEntity(
    @PrimaryKey val id: String,
    val listingId: String,
    val listingTitle: String,
    val buyerId: String,
    val buyerName: String,
    val sellerId: String,
    val sellerName: String,
    val participantUids: List<String>,
    val amount: Double,
    val currencyCode: String,
    val formattedAmount: String,
    val safeZoneName: String,
    val status: String,
    val handoffPin: String = "",
    val disputeReason: String = "",
    val disputeResolutionNote: String = "",
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toModel(): EscrowOrder = EscrowOrder(
        id = id,
        listingId = listingId,
        listingTitle = listingTitle,
        buyerId = buyerId,
        buyerName = buyerName,
        sellerId = sellerId,
        sellerName = sellerName,
        participantUids = participantUids,
        amount = amount,
        currencyCode = currencyCode,
        formattedAmount = formattedAmount,
        safeZoneName = safeZoneName,
        status = status,
        handoffPin = handoffPin,
        disputeReason = disputeReason,
        disputeResolutionNote = disputeResolutionNote,
        createdAt = createdAtMillis.toTimestamp(),
        updatedAt = updatedAtMillis.toTimestamp()
    )
}

@Dao
interface TradePostDao {
    @Query("SELECT * FROM listings WHERE status IN ('ACTIVE', 'RESERVED') ORDER BY createdAtMillis DESC")
    fun observeActiveListings(): Flow<List<ListingEntity>>

    @Query("SELECT * FROM listings WHERE status IN ('ACTIVE', 'RESERVED') ORDER BY createdAtMillis DESC LIMIT :limit")
    fun observeActiveListingsPaged(limit: Int): Flow<List<ListingEntity>>

    @Query("SELECT * FROM listings WHERE status IN ('ACTIVE', 'RESERVED') ORDER BY createdAtMillis DESC LIMIT :limit OFFSET :offset")
    suspend fun getActiveListingsPage(limit: Int, offset: Int): List<ListingEntity>

    @Query("SELECT * FROM listings WHERE sellerId = :sellerId ORDER BY createdAtMillis DESC")
    fun observeMyListings(sellerId: String): Flow<List<ListingEntity>>

    @Query("SELECT * FROM listings WHERE sellerId = :sellerId")
    suspend fun getListingsBySeller(sellerId: String): List<ListingEntity>

    @Query("SELECT * FROM listings WHERE id = :listingId LIMIT 1")
    suspend fun getListingById(listingId: String): ListingEntity?

    @Query("SELECT COUNT(*) FROM listings")
    suspend fun countListings(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertListing(listing: ListingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertListings(listings: List<ListingEntity>)

    @Transaction
    suspend fun upsertListingWithGallery(listing: ListingEntity, gallery: ListingMediaEntity?) {
        upsertListing(listing)
        if (gallery == null) {
            deleteListingMedia(listing.id)
        } else {
            upsertListingMedia(gallery)
        }
    }

    @Query("UPDATE listings SET verifiedInquiryCount = verifiedInquiryCount + 1, updatedAtMillis = :updatedAtMillis WHERE id = :listingId")
    suspend fun incrementVerifiedInquiryCount(listingId: String, updatedAtMillis: Long): Int

    @Transaction
    suspend fun saveInquiryAndCount(
        conversation: ConversationEntity,
        message: ChatMessageEntity,
        listingId: String,
        updatedAtMillis: Long
    ): Boolean {
        val listing = getListingById(listingId) ?: error("Listing no longer exists.")
        check(
            listing.status == ListingStatus.ACTIVE.name &&
                (listing.expiresAtMillis == null || listing.expiresAtMillis > updatedAtMillis)
        ) { "This listing is not accepting new inquiries." }
        val existing = getConversationById(conversation.id)
        upsertConversation(
            conversation.copy(
                offerAmount = conversation.offerAmount ?: existing?.offerAmount,
                sellerUnreadCount = (existing?.sellerUnreadCount ?: 0) + 1,
                createdAtMillis = existing?.createdAtMillis ?: conversation.createdAtMillis
            )
        )
        insertMessage(message)
        if (existing != null) return false
        check(incrementVerifiedInquiryCount(listingId, updatedAtMillis) == 1) {
            "Listing no longer exists."
        }
        return true
    }

    @Query("DELETE FROM listings WHERE id = :listingId")
    suspend fun deleteListingById(listingId: String)

    @Transaction
    suspend fun deleteListingWithRelatedData(listingId: String) {
        deleteListingMedia(listingId)
        deleteCommentsForListing(listingId)
        deleteSavedListingsByListingId(listingId)
        deleteListingById(listingId)
    }

    @Transaction
    suspend fun promoteListingWithCredits(
        listingId: String,
        sellerId: String,
        tierName: String,
        creditCost: Long,
        guaranteeExpiresAtMillis: Long,
        now: Long,
        insufficientCreditsMessage: String
    ) {
        val existing = getListingById(listingId) ?: error("Listing not found")
        require(
            existing.toModel().effectiveStatusEnum() in listOf(ListingStatus.ACTIVE, ListingStatus.PAUSED)
        ) { "Only non-expired active or paused listings can be promoted." }
        val profile = getSellerProfile(sellerId) ?: error("Seller profile not found")
        require(profile.promoCredits >= creditCost) { insufficientCreditsMessage }
        upsertListing(
            existing.copy(
                promotionTier = tierName,
                promoted = true,
                premiumPaymentMode = PremiumPaymentMode.PLAN_CREDIT.name,
                oneTimePaidAmount = 0.0,
                boostGuaranteeCredits = creditCost,
                boostGuaranteeExpiresAtMillis = guaranteeExpiresAtMillis,
                boostGuaranteeRefunded = false,
                updatedAtMillis = now
            )
        )
        upsertSellerProfile(
            profile.copy(
                promoCredits = (profile.promoCredits - creditCost).coerceAtLeast(0L),
                lastSeenAtMillis = now,
                updatedAtMillis = now
            )
        )
    }

    @Transaction
    suspend fun refundBoostGuaranteeWithCredits(
        listingId: String,
        sellerId: String,
        now: Long
    ): Long {
        val existing = getListingById(listingId) ?: error("Listing not found")
        val model = existing.toModel()
        require(model.isEligibleForGuaranteeRefund(now)) {
            "This listing is not yet eligible for an Inquiry Guarantee credit refund."
        }
        val refundCredits = BoostGuaranteePolicy.refundCreditsFor(existing.boostGuaranteeCredits)
        require(refundCredits > 0L) { "No guaranteed credit refund available." }
        val profile = getSellerProfile(sellerId) ?: error("Seller profile not found")
        upsertListing(
            existing.copy(
                boostGuaranteeRefunded = true,
                promoted = false,
                promotionTier = PromotionTier.NONE.name,
                premiumPaymentMode = PremiumPaymentMode.NONE.name,
                oneTimePaidAmount = 0.0,
                updatedAtMillis = now
            )
        )
        upsertSellerProfile(
            profile.copy(
                promoCredits = (profile.promoCredits + refundCredits).coerceAtMost(1000L),
                lastGuaranteeRefundListingId = listingId,
                updatedAtMillis = now
            )
        )
        return refundCredits
    }

    @Query("SELECT * FROM listing_media WHERE listingId = :listingId LIMIT 1")
    suspend fun getListingMedia(listingId: String): ListingMediaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertListingMedia(media: ListingMediaEntity)

    @Query("DELETE FROM listing_media WHERE listingId = :listingId")
    suspend fun deleteListingMedia(listingId: String)

    @Query("SELECT * FROM listing_comments WHERE listingId = :listingId ORDER BY createdAtMillis DESC")
    fun observeListingComments(listingId: String): Flow<List<ListingCommentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertListingComment(comment: ListingCommentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertListingComments(comments: List<ListingCommentEntity>)

    @Query("DELETE FROM listing_comments WHERE listingId = :listingId")
    suspend fun deleteCommentsForListing(listingId: String)

    @Query("SELECT * FROM saved_listings WHERE userId = :userId ORDER BY savedAtMillis DESC")
    fun observeSavedListings(userId: String): Flow<List<SavedListingEntity>>

    @Query("SELECT * FROM saved_listings WHERE userId = :userId ORDER BY savedAtMillis DESC")
    suspend fun getSavedListingsOnce(userId: String): List<SavedListingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedListing(saved: SavedListingEntity)

    @Query("DELETE FROM saved_listings WHERE userId = :userId AND listingId = :listingId")
    suspend fun deleteSavedListing(userId: String, listingId: String)

    @Query("DELETE FROM saved_listings WHERE listingId = :listingId")
    suspend fun deleteSavedListingsByListingId(listingId: String)

    @Query("SELECT * FROM business_pages WHERE active = 1 ORDER BY updatedAtMillis DESC")
    fun observeActiveBusinesses(): Flow<List<BusinessPageEntity>>

    @Query("SELECT * FROM business_pages WHERE id = :businessId LIMIT 1")
    fun observeBusinessPage(businessId: String): Flow<BusinessPageEntity?>

    @Query("SELECT * FROM business_pages WHERE id = :businessId LIMIT 1")
    suspend fun getBusinessPage(businessId: String): BusinessPageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBusinessPage(business: BusinessPageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBusinesses(businesses: List<BusinessPageEntity>)

    @Query("SELECT * FROM seller_profiles")
    fun observeAllSellers(): Flow<List<SellerProfileEntity>>

    @Query("SELECT * FROM seller_profiles WHERE userId = :userId LIMIT 1")
    fun observeSellerProfile(userId: String): Flow<SellerProfileEntity?>

    @Query("SELECT * FROM seller_profiles WHERE userId = :userId LIMIT 1")
    suspend fun getSellerProfile(userId: String): SellerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSellerProfile(profile: SellerProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSellerProfiles(profiles: List<SellerProfileEntity>)

    @Query("SELECT * FROM profile_reviews WHERE targetUserId = :targetUserId ORDER BY createdAtMillis DESC")
    fun observeReviewsForUser(targetUserId: String): Flow<List<ProfileReviewEntity>>

    @Query("SELECT * FROM profile_reviews WHERE targetUserId = :targetUserId ORDER BY createdAtMillis DESC")
    suspend fun getReviewsForUserOnce(targetUserId: String): List<ProfileReviewEntity>

    @Query("SELECT * FROM profile_reviews WHERE id = :reviewId LIMIT 1")
    suspend fun getReviewById(reviewId: String): ProfileReviewEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReview(review: ProfileReviewEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReviews(reviews: List<ProfileReviewEntity>)

    @Query("SELECT * FROM conversations ORDER BY updatedAtMillis DESC")
    fun observeAllConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :conversationId LIMIT 1")
    fun observeConversationById(conversationId: String): Flow<ConversationEntity?>

    @Query("SELECT * FROM conversations WHERE id = :conversationId LIMIT 1")
    suspend fun getConversationById(conversationId: String): ConversationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversation(conversation: ConversationEntity)

    @Query("UPDATE conversations SET buyerUnreadCount = 0 WHERE id = :conversationId")
    suspend fun clearBuyerUnread(conversationId: String)

    @Query("UPDATE conversations SET sellerUnreadCount = 0 WHERE id = :conversationId")
    suspend fun clearSellerUnread(conversationId: String)

    @Query("SELECT * FROM chat_messages WHERE conversationId = :conversationId ORDER BY createdAtMillis ASC")
    fun observeMessages(conversationId: String): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity)

    @Query("SELECT * FROM safety_reports ORDER BY createdAtMillis DESC")
    fun observeAllSafetyReports(): Flow<List<SafetyReportEntity>>

    @Query("SELECT * FROM safety_reports WHERE id = :reportId LIMIT 1")
    suspend fun getSafetyReportById(reportId: String): SafetyReportEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSafetyReport(report: SafetyReportEntity)

    @Query("SELECT * FROM blocked_users WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeBlockedUsers(userId: String): Flow<List<BlockedUserEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBlockedUser(blocked: BlockedUserEntity)

    @Query("DELETE FROM blocked_users WHERE userId = :userId AND blockedUserId = :blockedUserId")
    suspend fun deleteBlockedUser(userId: String, blockedUserId: String)

    @Query("SELECT * FROM verification_requests WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeVerificationRequests(userId: String): Flow<List<VerificationRequestEntity>>

    @Query("SELECT * FROM verification_requests ORDER BY createdAtMillis DESC")
    fun observeAllVerificationRequests(): Flow<List<VerificationRequestEntity>>

    @Query("SELECT * FROM verification_requests WHERE id = :requestId LIMIT 1")
    suspend fun getVerificationRequestById(requestId: String): VerificationRequestEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVerificationRequest(request: VerificationRequestEntity)

    @Query("SELECT * FROM checkout_receipts WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeCheckoutReceipts(userId: String): Flow<List<CheckoutReceiptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCheckoutReceipt(receipt: CheckoutReceiptEntity)

    @Query("SELECT * FROM escrow_orders ORDER BY updatedAtMillis DESC")
    fun observeAllEscrowOrders(): Flow<List<EscrowOrderEntity>>

    @Query("SELECT * FROM escrow_orders WHERE id = :orderId LIMIT 1")
    suspend fun getEscrowOrderById(orderId: String): EscrowOrderEntity?

    @Query("SELECT COUNT(*) FROM escrow_orders WHERE listingId = :listingId AND status IN ('ESCROW_HELD', 'MEETUP_SCHEDULED', 'DELIVERED_CONFIRMED', 'DISPUTED')")
    suspend fun countActiveEscrowOrdersForListing(listingId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEscrowOrder(order: EscrowOrderEntity)

    @Query("DELETE FROM listing_media WHERE listingId IN (SELECT id FROM listings WHERE sellerId = :sellerId)")
    suspend fun deleteListingMediaForSeller(sellerId: String)

    @Query("DELETE FROM listings WHERE sellerId = :sellerId")
    suspend fun deleteListingsBySeller(sellerId: String)

    @Query("DELETE FROM listing_comments WHERE authorId = :authorId")
    suspend fun deleteCommentsByAuthor(authorId: String)

    @Query("DELETE FROM profile_reviews WHERE reviewerId = :reviewerId")
    suspend fun deleteReviewsByReviewer(reviewerId: String)

    @Query("DELETE FROM saved_listings WHERE userId = :userId")
    suspend fun deleteAllSavedForUser(userId: String)

    @Query("DELETE FROM blocked_users WHERE userId = :userId")
    suspend fun deleteAllBlockedForUser(userId: String)

    @Query("DELETE FROM checkout_receipts WHERE userId = :userId")
    suspend fun deleteCheckoutsForUser(userId: String)

    @Query("DELETE FROM business_pages WHERE id = :businessId")
    suspend fun deleteBusinessPageById(businessId: String)

    @Query("DELETE FROM seller_profiles WHERE userId = :userId")
    suspend fun deleteSellerProfileById(userId: String)
}

@Database(
    entities = [
        SellerProfileEntity::class,
        BusinessPageEntity::class,
        ListingEntity::class,
        ListingMediaEntity::class,
        ListingCommentEntity::class,
        ProfileReviewEntity::class,
        SavedListingEntity::class,
        ConversationEntity::class,
        ChatMessageEntity::class,
        SafetyReportEntity::class,
        BlockedUserEntity::class,
        VerificationRequestEntity::class,
        CheckoutReceiptEntity::class,
        EscrowOrderEntity::class
    ],
    version = 16,
    exportSchema = false
)
@TypeConverters(RoomTypeConverters::class)
abstract class TradePostDatabase : RoomDatabase() {
    abstract fun dao(): TradePostDao

    companion object {
        @Volatile
        private var INSTANCE: TradePostDatabase? = null

        private fun addColumnIfMissing(
            db: SupportSQLiteDatabase,
            table: String,
            column: String,
            definition: String
        ) {
            db.query("PRAGMA table_info(`$table`)").use { cursor ->
                val nameIdx = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    if (nameIdx >= 0 && cursor.getString(nameIdx) == column) return
                }
            }
            db.execSQL("ALTER TABLE `$table` ADD COLUMN `$column` $definition")
        }

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "seller_profiles", "countryCode", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "seller_profiles", "countryName", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "seller_profiles", "state", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "seller_profiles", "city", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "seller_profiles", "locality", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "business_pages", "countryCode", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "business_pages", "countryName", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "business_pages", "state", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "business_pages", "city", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "business_pages", "locality", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "listings", "currencyCode", "TEXT NOT NULL DEFAULT 'EUR'")
                addColumnIfMissing(db, "listings", "countryCode", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "listings", "countryName", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "listings", "state", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "listings", "city", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "listings", "locality", "TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "listings", "photoUrls", "TEXT NOT NULL DEFAULT '[]'")
                addColumnIfMissing(db, "listings", "safeZoneName", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "listings", "buyerProtectionEnabled", "INTEGER NOT NULL DEFAULT 1")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `listing_comments` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `listingId` TEXT NOT NULL,
                        `authorId` TEXT NOT NULL,
                        `authorName` TEXT NOT NULL,
                        `text` TEXT NOT NULL,
                        `commentKind` TEXT NOT NULL DEFAULT 'QUESTION',
                        `rating` INTEGER,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "saved_listings", "currencyCode", "TEXT NOT NULL DEFAULT 'EUR'")
                addColumnIfMissing(db, "saved_listings", "countryCode", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "saved_listings", "countryName", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "saved_listings", "state", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "saved_listings", "city", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "saved_listings", "locality", "TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `checkout_receipts` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `userId` TEXT NOT NULL,
                        `itemType` TEXT NOT NULL,
                        `itemLabel` TEXT NOT NULL,
                        `listingId` TEXT,
                        `amount` REAL NOT NULL,
                        `currencyCode` TEXT NOT NULL,
                        `formattedTotal` TEXT NOT NULL,
                        `paymentMethodLabel` TEXT NOT NULL,
                        `status` TEXT NOT NULL DEFAULT 'PENDING_PAYMENT_VERIFICATION',
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `escrow_orders` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `listingId` TEXT NOT NULL,
                        `listingTitle` TEXT NOT NULL,
                        `buyerId` TEXT NOT NULL,
                        `buyerName` TEXT NOT NULL,
                        `sellerId` TEXT NOT NULL,
                        `sellerName` TEXT NOT NULL,
                        `participantUids` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `currencyCode` TEXT NOT NULL,
                        `formattedAmount` TEXT NOT NULL,
                        `safeZoneName` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "profile_reviews", "orderId", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "safety_reports", "reviewedBy", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "safety_reports", "resolutionNote", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "safety_reports", "updatedAtMillis", "INTEGER NOT NULL DEFAULT 0")
                addColumnIfMissing(db, "verification_requests", "reviewedBy", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "verification_requests", "decisionNote", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "verification_requests", "updatedAtMillis", "INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_5_6: Migration = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "business_pages", "bannerUrl", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "business_pages", "logoUrl", "TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `listing_media` (
                        `listingId` TEXT NOT NULL PRIMARY KEY,
                        `photoUrls` TEXT NOT NULL DEFAULT '[]',
                        `updatedAtMillis` INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_6_7: Migration = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "listings", "condition", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "listings", "expiresAtMillis", "INTEGER")
                addColumnIfMissing(db, "conversations", "buyerUnreadCount", "INTEGER NOT NULL DEFAULT 0")
                addColumnIfMissing(db, "conversations", "sellerUnreadCount", "INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_7_8: Migration = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "profile_reviews", "reasonTag", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "profile_reviews", "sellerReply", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "profile_reviews", "sellerReplyAtMillis", "INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_8_9: Migration = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "seller_profiles", "showLastSeen", "INTEGER NOT NULL DEFAULT 1")
                addColumnIfMissing(db, "business_pages", "returnPolicy", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "business_pages", "invoiceAvailable", "INTEGER NOT NULL DEFAULT 0")
                addColumnIfMissing(db, "listings", "previousPrice", "REAL")
                addColumnIfMissing(db, "listings", "sellerShowLastSeen", "INTEGER NOT NULL DEFAULT 1")
                addColumnIfMissing(db, "profile_reviews", "reviewRole", "TEXT NOT NULL DEFAULT 'SELLER_REVIEW'")
                addColumnIfMissing(db, "escrow_orders", "handoffPin", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "escrow_orders", "disputeReason", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "escrow_orders", "disputeResolutionNote", "TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_9_10: Migration = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "listings", "verifiedInquiryCount", "INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_10_11: Migration = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "seller_profiles", "lastGuaranteeRefundListingId", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "listings", "carryability", "TEXT NOT NULL DEFAULT 'NONE'")
                addColumnIfMissing(db, "listings", "estimatedDimensions", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "listings", "garageSaleTag", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "listings", "garageSaleWindow", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "listings", "availableCount", "INTEGER NOT NULL DEFAULT 1")
                addColumnIfMissing(db, "listings", "boostGuaranteeCredits", "INTEGER NOT NULL DEFAULT 0")
                addColumnIfMissing(db, "listings", "boostGuaranteeExpiresAtMillis", "INTEGER")
                addColumnIfMissing(db, "listings", "boostGuaranteeRefunded", "INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_11_12: Migration = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "chat_messages", "photoUrl", "TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_12_13: Migration = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "business_pages", "registrationNumber", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "business_pages", "yearEstablished", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "business_pages", "legalEntityType", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "business_pages", "vatOrTaxId", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "business_pages", "businessAddress", "TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_13_14: Migration = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "listings", "postedFromCountryCode", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "listings", "sellerHomeCountryCode", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "listings", "originConfidence", "TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_14_15: Migration = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_business_pages_active_updated` ON `business_pages` (`active`, `updatedAtMillis`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_listings_seller_id` ON `listings` (`sellerId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_listings_status_created` ON `listings` (`status`, `createdAtMillis`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_listing_comments_listing_created` ON `listing_comments` (`listingId`, `createdAtMillis`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_profile_reviews_target_created` ON `profile_reviews` (`targetUserId`, `createdAtMillis`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_saved_listings_user_saved` ON `saved_listings` (`userId`, `savedAtMillis`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_chat_messages_conv_created` ON `chat_messages` (`conversationId`, `createdAtMillis`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_blocked_users_user_id` ON `blocked_users` (`userId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_verification_requests_user_id` ON `verification_requests` (`userId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_checkout_receipts_user_created` ON `checkout_receipts` (`userId`, `createdAtMillis`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_escrow_orders_listing_status` ON `escrow_orders` (`listingId`, `status`)")
            }
        }

        val MIGRATION_15_16: Migration = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_conversations_updated_at` ON `conversations` (`updatedAtMillis`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_safety_reports_status` ON `safety_reports` (`status`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_safety_reports_created_at` ON `safety_reports` (`createdAtMillis`)")
            }
        }

        val ALL_MIGRATIONS: Array<Migration> = arrayOf(
            MIGRATION_1_2,
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_6,
            MIGRATION_6_7,
            MIGRATION_7_8,
            MIGRATION_8_9,
            MIGRATION_9_10,
            MIGRATION_10_11,
            MIGRATION_11_12,
            MIGRATION_12_13,
            MIGRATION_13_14,
            MIGRATION_14_15,
            MIGRATION_15_16
        )

        fun getInstance(context: Context): TradePostDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TradePostDatabase::class.java,
                    "tradepost_local.db"
                )
                    .addMigrations(*ALL_MIGRATIONS)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

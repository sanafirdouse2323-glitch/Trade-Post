package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.model.BlockedUser
import com.example.model.BusinessPage
import com.example.model.ChatMessage
import com.example.model.CheckoutReceipt
import com.example.model.Conversation
import com.example.model.EscrowOrder
import com.example.model.Listing
import com.example.model.ListingComment
import com.example.model.ProfileReview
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

private fun Long.toTimestamp(): Timestamp =
    Timestamp(this / 1000L, ((this % 1000L) * 1_000_000L).toInt())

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
        lastSeenAt = (if (lastSeenAtMillis > 0L) lastSeenAtMillis else updatedAtMillis).toTimestamp(),
        createdAt = createdAtMillis.toTimestamp(),
        updatedAt = updatedAtMillis.toTimestamp()
    )
}

@Entity(tableName = "business_pages")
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
    val websiteOrHandle: String,
    val seoSlug: String,
    val serviceTags: List<String>,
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
        websiteOrHandle = websiteOrHandle,
        seoSlug = seoSlug,
        serviceTags = serviceTags,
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

@Entity(tableName = "listings")
data class ListingEntity(
    @PrimaryKey val id: String,
    val sellerId: String,
    val sellerName: String,
    val sellerAccountType: String,
    val businessId: String?,
    val title: String,
    val description: String,
    val category: String,
    val price: Double,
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
    val sellerLastSeenAtMillis: Long = 0L,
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
        price = price,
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
        latitude = latitude,
        longitude = longitude,
        sellerVerified = sellerVerified,
        sellerRating = sellerRating,
        sellerReviewCount = sellerReviewCount,
        sellerLastSeenAt = if (sellerLastSeenAtMillis > 0L) sellerLastSeenAtMillis.toTimestamp() else null,
        createdAt = createdAtMillis.toTimestamp(),
        updatedAt = updatedAtMillis.toTimestamp()
    )
}

@Entity(tableName = "listing_comments")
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

@Entity(tableName = "profile_reviews")
data class ProfileReviewEntity(
    @PrimaryKey val id: String,
    val targetUserId: String,
    val reviewerId: String,
    val reviewerName: String,
    val rating: Int,
    val sentiment: String,
    val comment: String,
    val listingTitle: String,
    val createdAtMillis: Long
) {
    fun toModel(): ProfileReview = ProfileReview(
        id = id,
        targetUserId = targetUserId,
        reviewerId = reviewerId,
        reviewerName = reviewerName,
        rating = rating,
        sentiment = sentiment,
        comment = comment,
        listingTitle = listingTitle,
        createdAt = createdAtMillis.toTimestamp()
    )
}

@Entity(tableName = "saved_listings")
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

@Entity(tableName = "conversations")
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
        createdAt = createdAtMillis.toTimestamp(),
        updatedAt = updatedAtMillis.toTimestamp()
    )
}

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val senderId: String,
    val senderName: String,
    val text: String,
    val offerPrice: Double?,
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
        participantUids = participantUids,
        createdAt = createdAtMillis.toTimestamp()
    )
}

@Entity(tableName = "safety_reports")
data class SafetyReportEntity(
    @PrimaryKey val id: String,
    val reporterId: String,
    val targetType: String,
    val targetId: String,
    val targetLabel: String,
    val reason: String,
    val details: String,
    val status: String = "OPEN",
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
        createdAt = createdAtMillis.toTimestamp()
    )
}

@Entity(tableName = "blocked_users")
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

@Entity(tableName = "verification_requests")
data class VerificationRequestEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val requestedMethod: String,
    val submittedNote: String,
    val countryCode: String,
    val status: String = "PENDING_REVIEW",
    val createdAtMillis: Long
) {
    fun toModel(): VerificationRequest = VerificationRequest(
        id = id,
        userId = userId,
        requestedMethod = requestedMethod,
        submittedNote = submittedNote,
        countryCode = countryCode,
        status = status,
        createdAt = createdAtMillis.toTimestamp()
    )
}

@Entity(tableName = "checkout_receipts")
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
    val status: String = "COMPLETED",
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

@Entity(tableName = "escrow_orders")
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
        createdAt = createdAtMillis.toTimestamp(),
        updatedAt = updatedAtMillis.toTimestamp()
    )
}

@Dao
interface TradePostDao {
    @Query("SELECT * FROM listings WHERE status = 'ACTIVE' ORDER BY createdAtMillis DESC")
    fun observeActiveListings(): Flow<List<ListingEntity>>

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

    @Query("DELETE FROM listings WHERE id = :listingId")
    suspend fun deleteListingById(listingId: String)

    @Query("SELECT * FROM listing_comments WHERE listingId = :listingId ORDER BY createdAtMillis DESC")
    fun observeListingComments(listingId: String): Flow<List<ListingCommentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertListingComment(comment: ListingCommentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertListingComments(comments: List<ListingCommentEntity>)

    @Query("SELECT * FROM saved_listings WHERE userId = :userId ORDER BY savedAtMillis DESC")
    fun observeSavedListings(userId: String): Flow<List<SavedListingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedListing(saved: SavedListingEntity)

    @Query("DELETE FROM saved_listings WHERE userId = :userId AND listingId = :listingId")
    suspend fun deleteSavedListing(userId: String, listingId: String)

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

    @Query("SELECT * FROM chat_messages WHERE conversationId = :conversationId ORDER BY createdAtMillis ASC")
    fun observeMessages(conversationId: String): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity)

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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEscrowOrder(order: EscrowOrderEntity)
}

@Database(
    entities = [
        SellerProfileEntity::class,
        BusinessPageEntity::class,
        ListingEntity::class,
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
    version = 4,
    exportSchema = false
)
@TypeConverters(RoomTypeConverters::class)
abstract class TradePostDatabase : RoomDatabase() {
    abstract fun dao(): TradePostDao

    companion object {
        @Volatile
        private var INSTANCE: TradePostDatabase? = null

        fun getInstance(context: Context): TradePostDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TradePostDatabase::class.java,
                    "tradepost_local.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

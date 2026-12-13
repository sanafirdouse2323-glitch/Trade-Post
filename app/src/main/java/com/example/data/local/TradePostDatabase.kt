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
import com.example.model.BusinessPage
import com.example.model.ChatMessage
import com.example.model.Conversation
import com.example.model.Listing
import com.example.model.ProfileReview
import com.example.model.SavedListing
import com.example.model.SellerProfile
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
    val currencyCode: String = "USD",
    val locationName: String,
    val countryCode: String = "",
    val countryName: String = "",
    val state: String = "",
    val city: String = "",
    val locality: String = "",
    val attributes: Map<String, String>,
    val tags: List<String>,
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
    val currencyCode: String = "USD",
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
}

@Database(
    entities = [
        SellerProfileEntity::class,
        BusinessPageEntity::class,
        ListingEntity::class,
        ProfileReviewEntity::class,
        SavedListingEntity::class,
        ConversationEntity::class,
        ChatMessageEntity::class
    ],
    version = 3,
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

package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.data.local.LocalMarketplaceRepository
import com.example.data.local.TradePostDao
import com.example.model.GuestSyncSummary
import com.example.model.ListingCategory
import com.example.model.PriceType
import com.example.model.PromotionTier
import com.example.model.SellerProfile
import com.example.model.safeEnum
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class GuestSyncResult(
    val syncedProfile: Boolean = false,
    val syncedListingsCount: Int = 0,
    val syncedSavedCount: Int = 0
) {
    val totalSynced: Int
        get() = (if (syncedProfile) 1 else 0) + syncedListingsCount + syncedSavedCount
}

class GuestToCloudMigrator(
    private val dao: TradePostDao,
    private val prefs: SharedPreferences
) {
    constructor(context: Context, dao: TradePostDao) : this(
        dao = dao,
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    )

    companion object {
        const val PREFS_NAME = "guest_sync_prefs"
        private const val DEFAULT_GUEST_NAME = "Local Neighbor"
        private const val DEFAULT_GUEST_BIO = "Active local buyer & seller on LocalTrust."
        private const val DEFAULT_GUEST_HOOD = "Local Area"
    }

    private fun profileSyncedKey(uid: String) = "profile_synced_$uid"
    private fun listingSyncedKey(uid: String, localId: String) = "listing_${uid}_$localId"
    private fun savedSyncedKey(uid: String, listingId: String) = "saved_${uid}_$listingId"

    suspend fun getPendingSummary(cloudUserId: String): GuestSyncSummary = withContext(Dispatchers.IO) {
        if (cloudUserId.isBlank() || cloudUserId == LocalMarketplaceRepository.LOCAL_GUEST_UID) {
            return@withContext GuestSyncSummary()
        }
        val localProfile = dao.getSellerProfile(LocalMarketplaceRepository.LOCAL_GUEST_UID)
        val profileCustomized = localProfile != null && !prefs.getBoolean(profileSyncedKey(cloudUserId), false) && (
            localProfile.displayName != DEFAULT_GUEST_NAME ||
                localProfile.bio != DEFAULT_GUEST_BIO ||
                (localProfile.neighborhood != DEFAULT_GUEST_HOOD &&
                    localProfile.neighborhood != "Mitte, Berlin" &&
                    localProfile.neighborhood.isNotBlank()) ||
                localProfile.countryCode.isNotBlank() ||
                localProfile.state.isNotBlank() ||
                localProfile.city.isNotBlank() ||
                localProfile.locality.isNotBlank() ||
                !localProfile.showLastSeen
            )

        val userCreatedListings = dao.getListingsBySeller(LocalMarketplaceRepository.LOCAL_GUEST_UID)
            .filter { !it.id.startsWith("local_seed_") }
            .filter { prefs.getString(listingSyncedKey(cloudUserId, it.id), null).isNullOrBlank() }

        val guestSaved = dao.getSavedListingsOnce(LocalMarketplaceRepository.LOCAL_GUEST_UID)
            .filter { !prefs.getBoolean(savedSyncedKey(cloudUserId, it.listingId), false) }

        GuestSyncSummary(
            profileEdited = profileCustomized,
            localListingsCount = userCreatedListings.size,
            localSavedCount = guestSaved.size
        )
    }

    suspend fun migrateGuestData(
        cloudUserId: String,
        target: MarketplaceDataSource
    ): Result<GuestSyncResult> = withContext(Dispatchers.IO) {
        runCatching {
            require(cloudUserId.isNotBlank() && cloudUserId != LocalMarketplaceRepository.LOCAL_GUEST_UID) {
                "Sign in with Google to sync guest data to your cloud account."
            }

            var syncedProfile = false
            var syncedListingsCount = 0
            var syncedSavedCount = 0

            val localProfileEntity = dao.getSellerProfile(LocalMarketplaceRepository.LOCAL_GUEST_UID)
            if (localProfileEntity != null && !prefs.getBoolean(profileSyncedKey(cloudUserId), false)) {
                val customized = localProfileEntity.displayName != DEFAULT_GUEST_NAME ||
                    localProfileEntity.bio != DEFAULT_GUEST_BIO ||
                    (localProfileEntity.neighborhood != DEFAULT_GUEST_HOOD &&
                        localProfileEntity.neighborhood != "Mitte, Berlin" &&
                        localProfileEntity.neighborhood.isNotBlank()) ||
                    localProfileEntity.countryCode.isNotBlank() ||
                    localProfileEntity.state.isNotBlank() ||
                    localProfileEntity.city.isNotBlank() ||
                    localProfileEntity.locality.isNotBlank() ||
                    !localProfileEntity.showLastSeen
                if (customized) {
                    val res = target.updateSellerProfile(
                        displayName = localProfileEntity.displayName,
                        bio = localProfileEntity.bio,
                        neighborhood = localProfileEntity.neighborhood,
                        responseRate = localProfileEntity.responseRate,
                        latitude = localProfileEntity.latitude,
                        longitude = localProfileEntity.longitude,
                        countryCode = localProfileEntity.countryCode,
                        countryName = localProfileEntity.countryName,
                        state = localProfileEntity.state,
                        city = localProfileEntity.city,
                        locality = localProfileEntity.locality,
                        showLastSeen = localProfileEntity.showLastSeen
                    )
                    if (res.isSuccess) {
                        prefs.edit().putBoolean(profileSyncedKey(cloudUserId), true).apply()
                        syncedProfile = true
                    }
                } else {
                    prefs.edit().putBoolean(profileSyncedKey(cloudUserId), true).apply()
                }
            }

            val cloudProfile = target.getSellerProfileOnce(cloudUserId).getOrNull()
                ?: SellerProfile(
                    userId = cloudUserId,
                    displayName = localProfileEntity?.displayName?.ifBlank { DEFAULT_GUEST_NAME } ?: DEFAULT_GUEST_NAME,
                    promoCredits = 3L
                )

            val guestListings = dao.getListingsBySeller(LocalMarketplaceRepository.LOCAL_GUEST_UID)
                .filter { !it.id.startsWith("local_seed_") }
            for (entity in guestListings) {
                val key = listingSyncedKey(cloudUserId, entity.id)
                if (!prefs.getString(key, null).isNullOrBlank()) continue
                val fullPhotoUrls = sanitizeImageUrls(
                    dao.getListingMedia(entity.id)?.photoUrls
                        ?.filter { it.isNotBlank() }
                        .orEmpty()
                        .ifEmpty { entity.photoUrls }
                )
                val res = target.createListing(
                    sellerProfile = cloudProfile,
                    businessPage = null,
                    title = entity.title,
                    description = entity.description,
                    category = safeEnum(entity.category, ListingCategory.PRODUCTS),
                    price = entity.price,
                    priceType = safeEnum(entity.priceType, PriceType.FIXED),
                    locationName = entity.locationName,
                    attributes = entity.attributes,
                    tags = entity.tags,
                    promotionTier = PromotionTier.NONE,
                    payOneTime = false,
                    latitude = entity.latitude,
                    longitude = entity.longitude,
                    countryCode = entity.countryCode,
                    countryName = entity.countryName,
                    state = entity.state,
                    city = entity.city,
                    locality = entity.locality,
                    currencyCode = entity.currencyCode,
                    photoUrls = fullPhotoUrls,
                    safeZoneName = entity.safeZoneName,
                    buyerProtectionEnabled = entity.buyerProtectionEnabled,
                    condition = entity.condition,
                    carryability = safeEnum(entity.carryability, com.example.model.CarryabilityTier.NONE),
                    estimatedDimensions = entity.estimatedDimensions,
                    garageSaleTag = entity.garageSaleTag,
                    garageSaleWindow = entity.garageSaleWindow,
                    availableCount = entity.availableCount.coerceAtLeast(1),
                    postedFromCountryCode = entity.postedFromCountryCode,
                    sellerHomeCountryCode = entity.sellerHomeCountryCode,
                    originConfidence = entity.originConfidence
                )
                res.onSuccess { newCloudId ->
                    prefs.edit().putString(key, newCloudId).apply()
                    syncedListingsCount++
                }
            }

            val guestSaved = dao.getSavedListingsOnce(LocalMarketplaceRepository.LOCAL_GUEST_UID)
            for (savedEntity in guestSaved) {
                val savedKey = savedSyncedKey(cloudUserId, savedEntity.listingId)
                if (prefs.getBoolean(savedKey, false)) continue
                val mappedListingId = prefs.getString(listingSyncedKey(cloudUserId, savedEntity.listingId), null)
                    ?: savedEntity.listingId
                if (mappedListingId.startsWith("local_") && mappedListingId == savedEntity.listingId) {
                    // Unmigrated local-only item without a cloud counterpart
                    continue
                }
                val listingStub = dao.getListingById(savedEntity.listingId)?.toModel()?.copy(id = mappedListingId)
                    ?: savedEntity.toModel().let { s ->
                        com.example.model.Listing(
                            id = mappedListingId,
                            title = s.title,
                            price = s.price,
                            priceType = s.priceType,
                            currencyCode = s.currencyCode,
                            category = s.category,
                            sellerName = s.sellerName,
                            locationName = s.locationName,
                            countryCode = s.countryCode,
                            countryName = s.countryName,
                            state = s.state,
                            city = s.city,
                            locality = s.locality
                        )
                    }
                val res = target.toggleSaveListing(listingStub, currentlySaved = false)
                res.onSuccess {
                    prefs.edit().putBoolean(savedKey, true).apply()
                    syncedSavedCount++
                }
            }

            GuestSyncResult(
                syncedProfile = syncedProfile,
                syncedListingsCount = syncedListingsCount,
                syncedSavedCount = syncedSavedCount
            )
        }.onFailure { err ->
            if (err is CancellationException) throw err
        }
    }
}

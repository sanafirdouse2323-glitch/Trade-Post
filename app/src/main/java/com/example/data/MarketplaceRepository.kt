package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AccountType
import com.example.model.BusinessPage
import com.example.model.ChatMessage
import com.example.model.Conversation
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.model.ListingStatus
import com.example.model.MarketplaceRegions
import com.example.model.MonetizationPlan
import com.example.model.PremiumPaymentMode
import com.example.model.PriceType
import com.example.model.ProfileReview
import com.example.model.PromotionTier
import com.example.model.ReviewSentiment
import com.example.model.SavedListing
import com.example.model.SellerProfile
import com.example.model.toSeoSlug
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToInt

class MarketplaceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : MarketplaceDataSource {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> Flow<T>.wrapStreamErrors(
        uid: String,
        operationType: OperationType,
        path: String
    ): Flow<T> = this.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    // --- Real-time Streams ---

    override fun observeActiveListings(): Flow<List<Listing>> = flow {
        val uid = requireUserId()
        val path = "listings"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", ListingStatus.ACTIVE.name)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Listing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .wrapStreamErrors(uid, OperationType.LIST, path)
        )
    }

    override fun observeMyListings(sellerId: String): Flow<List<Listing>> = flow {
        val uid = requireUserId()
        check(uid == sellerId) { "Refusing cross-user private listings stream." }
        val path = "listings"
        emitAll(
            db.collection(path)
                .whereEqualTo("sellerId", sellerId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Listing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .wrapStreamErrors(uid, OperationType.LIST, path)
        )
    }

    override fun observeSavedListings(userId: String): Flow<List<SavedListing>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user saved listings stream." }
        val path = "users/$userId/saved"
        emitAll(
            db.collection("users").document(userId).collection("saved")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .wrapStreamErrors(uid, OperationType.LIST, path)
        )
    }

    override fun observeActiveBusinesses(): Flow<List<BusinessPage>> = flow {
        val uid = requireUserId()
        val path = "businesses"
        emitAll(
            db.collection(path)
                .whereEqualTo("active", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BusinessPage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .wrapStreamErrors(uid, OperationType.LIST, path)
        )
    }

    override fun observeAllSellers(): Flow<List<SellerProfile>> = flow {
        val uid = requireUserId()
        val path = "sellers"
        emitAll(
            db.collection(path)
                .whereIn("accountType", listOf(AccountType.PERSONAL.name, AccountType.BUSINESS.name))
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SellerProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .wrapStreamErrors(uid, OperationType.LIST, path)
        )
    }

    override fun observeSellerProfile(userId: String): Flow<SellerProfile?> = flow {
        val uid = requireUserId()
        if (userId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "sellers/$userId"
        emitAll(
            db.collection("sellers").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            SellerProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .wrapStreamErrors(uid, OperationType.GET, path)
        )
    }

    override fun observeBusinessPage(businessId: String): Flow<BusinessPage?> = flow {
        val uid = requireUserId()
        if (businessId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "businesses/$businessId"
        emitAll(
            db.collection("businesses").document(businessId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            BusinessPage::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .wrapStreamErrors(uid, OperationType.GET, path)
        )
    }

    override fun observeProfileReviews(targetUserId: String): Flow<List<ProfileReview>> = flow {
        val uid = requireUserId()
        if (targetUserId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "sellers/$targetUserId/reviews"
        emitAll(
            db.collection("sellers").document(targetUserId).collection("reviews")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ProfileReview::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .wrapStreamErrors(uid, OperationType.LIST, path)
        )
    }

    override fun observeConversations(userId: String): Flow<List<Conversation>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user conversation stream." }
        val path = "conversations"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Conversation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .wrapStreamErrors(uid, OperationType.LIST, path)
        )
    }

    override fun observeConversation(conversationId: String): Flow<Conversation?> = flow {
        val uid = requireUserId()
        require(conversationId.isNotBlank()) { "Conversation ID cannot be blank" }
        val path = "conversations/$conversationId"
        emitAll(
            db.collection("conversations").document(conversationId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            Conversation::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .wrapStreamErrors(uid, OperationType.GET, path)
        )
    }

    override fun observeMessages(conversationId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        require(conversationId.isNotBlank()) { "Conversation ID cannot be blank" }
        val path = "conversations/$conversationId/messages"
        emitAll(
            db.collection("conversations").document(conversationId).collection("messages")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<ChatMessage>(
                            { it.createdAt?.seconds ?: Long.MAX_VALUE },
                            { it.createdAt?.nanoseconds ?: Int.MAX_VALUE },
                            { it.id }
                        )
                    )
                }
                .wrapStreamErrors(uid, OperationType.LIST, path)
        )
    }

    override suspend fun getSellerProfileOnce(userId: String): Result<SellerProfile?> {
        val path = "sellers/$userId"
        return try {
            requireUserId()
            require(userId.isNotBlank()) { "Seller ID required" }
            val snap = db.collection("sellers").document(userId).get().await()
            val profile = if (snap.exists()) {
                snap.toObject(SellerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    override suspend fun getBusinessPageOnce(businessId: String): Result<BusinessPage?> {
        val path = "businesses/$businessId"
        return try {
            requireUserId()
            require(businessId.isNotBlank()) { "Business ID required" }
            val snap = db.collection("businesses").document(businessId).get().await()
            val page = if (snap.exists()) {
                snap.toObject(BusinessPage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null
            Result.success(page)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    private data class ResolvedSellerIdentity(
        val sellerName: String,
        val sellerAccountType: String,
        val businessId: String?
    )

    private fun resolveSellerIdentity(
        uid: String,
        sellerProfile: SellerProfile,
        businessPage: BusinessPage?
    ): ResolvedSellerIdentity {
        val activeBiz = businessPage?.takeIf {
            sellerProfile.accountTypeEnum == AccountType.BUSINESS && it.active
        }
        val rawName = activeBiz?.businessName ?: sellerProfile.displayName.ifBlank { "Local Neighbor" }
        val safeName = rawName.trim().take(60).let { if (it.length < 2) "Neighbor" else it }
        return ResolvedSellerIdentity(
            sellerName = safeName,
            sellerAccountType = if (activeBiz != null) AccountType.BUSINESS.name else AccountType.PERSONAL.name,
            businessId = if (activeBiz != null) uid else null
        )
    }

    private suspend fun ensureSellerDocExists(uid: String, defaultDisplayName: String) {
        val docRef = db.collection("sellers").document(uid)
        val snap = docRef.get().await()
        if (!snap.exists()) {
            val safeName = defaultDisplayName.trim().take(60).ifBlank { "Local Neighbor" }
            val cleanName = if (safeName.length < 2) "Neighbor $safeName" else safeName
            val payload = mapOf(
                "userId" to uid,
                "displayName" to cleanName,
                "bio" to "Active buyer & seller on TradePost.",
                "neighborhood" to "Mitte, Berlin",
                "countryCode" to "DE",
                "countryName" to "Germany",
                "state" to "Berlin",
                "city" to "Berlin",
                "locality" to "Mitte",
                "accountType" to AccountType.PERSONAL.name,
                "monetizationPlan" to MonetizationPlan.FREE.name,
                "promoCredits" to 3L,
                "responseRate" to "Usually replies in < 1 hr",
                "verified" to false,
                "verificationMethod" to "Unverified Account",
                "ratingAverage" to 0.0,
                "reviewCount" to 0L,
                "positiveCount" to 0L,
                "negativeCount" to 0L,
                "lastSeenAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
        }
    }

    // --- Seller & Business Mutations ---

    override suspend fun ensureSellerProfile(defaultDisplayName: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "sellers/$uid"
        return try {
            ensureSellerDocExists(uid, defaultDisplayName)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun touchLastSeen(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val path = "sellers/$uid"
        return try {
            val sellerRef = db.collection("sellers").document(uid)
            val snap = sellerRef.get().await()
            if (snap.exists()) {
                sellerRef.update(
                    mapOf(
                        "lastSeenAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val bizRef = db.collection("businesses").document(uid)
            val bizSnap = bizRef.get().await()
            if (bizSnap.exists()) {
                bizRef.update(
                    mapOf(
                        "lastSeenAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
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
        locality: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "sellers/$uid"
        return try {
            val cleanName = displayName.trim().take(60)
            require(cleanName.length >= 2) { "Display name must be at least 2 characters" }
            val cleanNeighborhood = neighborhood.trim().take(80)
            require(cleanNeighborhood.isNotEmpty()) { "Locality / Neighborhood is required" }

            ensureSellerDocExists(uid, cleanName)
            val updates = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "bio" to bio.trim().take(300),
                "neighborhood" to cleanNeighborhood,
                "responseRate" to responseRate.trim().take(50).ifBlank { "Usually replies quickly" },
                "lastSeenAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val cleanCountryCode = countryCode.trim().uppercase().take(8)
            val resolvedCountryName = countryName.trim().take(60)
                .ifBlank { MarketplaceRegions.findCountry(cleanCountryCode)?.name.orEmpty() }
            if (cleanCountryCode.isNotEmpty()) updates["countryCode"] = cleanCountryCode
            if (resolvedCountryName.isNotEmpty()) updates["countryName"] = resolvedCountryName
            if (state.isNotBlank()) updates["state"] = state.trim().take(80)
            if (city.isNotBlank()) updates["city"] = city.trim().take(80)
            if (locality.isNotBlank()) updates["locality"] = locality.trim().take(80)
            if (latitude != null && longitude != null) {
                updates["latitude"] = latitude.coerceIn(-90.0, 90.0)
                updates["longitude"] = longitude.coerceIn(-180.0, 180.0)
            }
            db.collection("sellers").document(uid).update(updates).await()
            val sellerSnap = db.collection("sellers").document(uid).get().await()
            val bizSnap = db.collection("businesses").document(uid).get().await()
            val isActiveBiz = sellerSnap.getString("accountType") == AccountType.BUSINESS.name &&
                (bizSnap.exists() && bizSnap.getBoolean("active") == true)
            if (!isActiveBiz) {
                val ownListings = db.collection("listings").whereEqualTo("sellerId", uid).get().await()
                val nonSold = ownListings.documents.filter { it.getString("status") != ListingStatus.SOLD.name }
                if (nonSold.isNotEmpty()) {
                    val batch = db.batch()
                    nonSold.forEach { doc ->
                        batch.update(
                            doc.reference,
                            mapOf(
                                "sellerName" to cleanName,
                                "sellerLastSeenAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun setSellerVerification(
        verified: Boolean,
        verificationMethod: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "sellers/$uid"
        return try {
            ensureSellerDocExists(uid, "Local Neighbor")
            val cleanMethod = verificationMethod.trim().take(80).ifBlank {
                if (verified) "Phone & Local ID Checked" else "Unverified Account"
            }
            val sellerRef = db.collection("sellers").document(uid)
            val bizRef = db.collection("businesses").document(uid)
            val bizExists = bizRef.get().await().exists()
            val ownListings = db.collection("listings")
                .whereEqualTo("sellerId", uid)
                .get()
                .await()

            val batch = db.batch()
            batch.update(
                sellerRef,
                mapOf(
                    "verified" to verified,
                    "verificationMethod" to cleanMethod,
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (bizExists) {
                batch.update(
                    bizRef,
                    mapOf(
                        "verified" to verified,
                        "lastSeenAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            for (doc in ownListings.documents) {
                if (doc.getString("status") != ListingStatus.SOLD.name) {
                    batch.update(
                        doc.reference,
                        mapOf(
                            "sellerVerified" to verified,
                            "sellerLastSeenAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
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
        locality: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "businesses/$uid"
        return try {
            val cleanName = businessName.trim().take(80)
            require(cleanName.length >= 2) { "Business name must be at least 2 characters" }
            val cleanNeighborhood = neighborhood.trim().take(80)
            require(cleanNeighborhood.isNotEmpty()) { "Location / Locality is required" }
            val cleanTags = serviceTags.map { it.trim().take(40) }.filter { it.isNotEmpty() }.take(8)
            val slug = toSeoSlug(cleanName)

            ensureSellerDocExists(uid, cleanName)
            val sellerSnap = db.collection("sellers").document(uid).get().await()
            val sellerVerified = sellerSnap.getBoolean("verified") ?: false
            val sellerRating = sellerSnap.getDouble("ratingAverage") ?: 0.0
            val sellerReviewCount = sellerSnap.getLong("reviewCount") ?: 0L
            val sellerPositive = sellerSnap.getLong("positiveCount") ?: 0L
            val sellerNegative = sellerSnap.getLong("negativeCount") ?: 0L

            val cleanCountryCode = countryCode.trim().uppercase().take(8)
                .ifBlank { sellerSnap.getString("countryCode").orEmpty() }
            val resolvedCountryName = countryName.trim().take(60)
                .ifBlank { MarketplaceRegions.findCountry(cleanCountryCode)?.name ?: sellerSnap.getString("countryName").orEmpty() }
            val cleanState = state.trim().take(80).ifBlank { if (countryCode.isNotBlank()) "" else sellerSnap.getString("state").orEmpty() }
            val cleanCity = city.trim().take(80).ifBlank { if (countryCode.isNotBlank()) "" else sellerSnap.getString("city").orEmpty() }
            val cleanLocality = locality.trim().take(80).ifBlank { if (countryCode.isNotBlank()) cleanNeighborhood else sellerSnap.getString("locality").orEmpty() }

            val docRef = db.collection("businesses").document(uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "businessName" to cleanName,
                    "tagline" to tagline.trim().take(120),
                    "description" to description.trim().take(600),
                    "categoryFocus" to categoryFocus.name,
                    "neighborhood" to cleanNeighborhood,
                    "hoursText" to hoursText.trim().take(80),
                    "websiteOrHandle" to websiteOrHandle.trim().take(120),
                    "seoSlug" to slug,
                    "serviceTags" to cleanTags,
                    "active" to active,
                    "planTier" to currentPlan.name,
                    "verified" to sellerVerified,
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanCountryCode.isNotEmpty()) updates["countryCode"] = cleanCountryCode
                if (resolvedCountryName.isNotEmpty()) updates["countryName"] = resolvedCountryName
                if (cleanState.isNotEmpty()) updates["state"] = cleanState
                if (cleanCity.isNotEmpty()) updates["city"] = cleanCity
                if (cleanLocality.isNotEmpty()) updates["locality"] = cleanLocality
                if (latitude != null && longitude != null) {
                    updates["latitude"] = latitude.coerceIn(-90.0, 90.0)
                    updates["longitude"] = longitude.coerceIn(-180.0, 180.0)
                }
                docRef.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "ownerId" to uid,
                    "businessName" to cleanName,
                    "tagline" to tagline.trim().take(120),
                    "description" to description.trim().take(600),
                    "categoryFocus" to categoryFocus.name,
                    "neighborhood" to cleanNeighborhood,
                    "hoursText" to hoursText.trim().take(80),
                    "websiteOrHandle" to websiteOrHandle.trim().take(120),
                    "seoSlug" to slug,
                    "serviceTags" to cleanTags,
                    "active" to active,
                    "planTier" to currentPlan.name,
                    "verified" to sellerVerified,
                    "ratingAverage" to sellerRating,
                    "reviewCount" to sellerReviewCount,
                    "positiveCount" to sellerPositive,
                    "negativeCount" to sellerNegative,
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanCountryCode.isNotEmpty()) payload["countryCode"] = cleanCountryCode
                if (resolvedCountryName.isNotEmpty()) payload["countryName"] = resolvedCountryName
                if (cleanState.isNotEmpty()) payload["state"] = cleanState
                if (cleanCity.isNotEmpty()) payload["city"] = cleanCity
                if (cleanLocality.isNotEmpty()) payload["locality"] = cleanLocality
                if (latitude != null && longitude != null) {
                    payload["latitude"] = latitude.coerceIn(-90.0, 90.0)
                    payload["longitude"] = longitude.coerceIn(-180.0, 180.0)
                }
                docRef.set(payload).await()
            }

            // Sync accountType & GPS to seller doc when storefront is saved
            val sellerRef = db.collection("sellers").document(uid)
            val sellerUpdates = mutableMapOf<String, Any>(
                "accountType" to if (active) AccountType.BUSINESS.name else AccountType.PERSONAL.name,
                "lastSeenAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (latitude != null && longitude != null) {
                sellerUpdates["latitude"] = latitude.coerceIn(-90.0, 90.0)
                sellerUpdates["longitude"] = longitude.coerceIn(-180.0, 180.0)
            }
            sellerRef.update(sellerUpdates).await()

            val ownListings = db.collection("listings").whereEqualTo("sellerId", uid).get().await()
            val nonSold = ownListings.documents.filter { it.getString("status") != ListingStatus.SOLD.name }
            if (nonSold.isNotEmpty()) {
                val fallbackPersonalName = (sellerSnap.getString("displayName") ?: "Local Neighbor").trim().take(60)
                val nextSellerName = if (active) cleanName.take(60) else fallbackPersonalName.ifBlank { "Local Neighbor" }
                val nextAccountType = if (active) AccountType.BUSINESS.name else AccountType.PERSONAL.name
                val listingSync = mutableMapOf<String, Any>(
                    "sellerName" to nextSellerName,
                    "sellerAccountType" to nextAccountType,
                    "businessId" to if (active) uid else FieldValue.delete(),
                    "sellerLastSeenAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val batch = db.batch()
                nonSold.forEach { doc -> batch.update(doc.reference, listingSync) }
                batch.commit().await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Listing CRUD & Monetization ---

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
        currencyCode: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("listings").document()
        val path = docRef.path
        return try {
            val clean = sanitizeListingInput(
                title = title,
                description = description,
                price = price,
                priceType = priceType,
                locationName = locationName,
                attributes = attributes,
                tags = tags
            )
            val identity = resolveSellerIdentity(uid, sellerProfile, businessPage)
            val wantsPremium = promotionTier != PromotionTier.NONE
            val effectiveTier: PromotionTier
            val paymentMode: PremiumPaymentMode
            val oneTimeAmount: Double
            var creditsToDeduct = 0L

            if (!wantsPremium) {
                effectiveTier = PromotionTier.NONE
                paymentMode = PremiumPaymentMode.NONE
                oneTimeAmount = 0.0
            } else if (payOneTime) {
                effectiveTier = promotionTier
                paymentMode = PremiumPaymentMode.ONE_TIME_PAID
                oneTimeAmount = promotionTier.oneTimePriceUsd
            } else if (sellerProfile.promoCredits >= promotionTier.creditCost) {
                effectiveTier = promotionTier
                paymentMode = PremiumPaymentMode.PLAN_CREDIT
                oneTimeAmount = 0.0
                creditsToDeduct = promotionTier.creditCost
            } else {
                throw IllegalArgumentException("Not enough plan boost credits. Choose Pay One-Time (${promotionTier.oneTimePriceLabel}) or upgrade your plan.")
            }

            ensureSellerDocExists(uid, identity.sellerName)

            val resolvedLat = latitude ?: sellerProfile.latitude
            val resolvedLon = longitude ?: sellerProfile.longitude
            val resolvedCountryCode = countryCode.trim().uppercase().take(8).ifBlank { sellerProfile.countryCode }
            val resolvedCountryName = countryName.trim().take(60)
                .ifBlank { MarketplaceRegions.findCountry(resolvedCountryCode)?.name ?: sellerProfile.countryName }
            val resolvedCurrency = currencyCode.trim().uppercase().take(8)
                .ifBlank { MarketplaceRegions.currencyCodeForCountry(resolvedCountryCode) }
            val resolvedState = state.trim().take(80).ifBlank { if (countryCode.isNotBlank()) "" else sellerProfile.state }
            val resolvedCity = city.trim().take(80).ifBlank { if (countryCode.isNotBlank()) "" else sellerProfile.city }
            val resolvedLocality = locality.trim().take(80).ifBlank { if (countryCode.isNotBlank()) clean.locationName else sellerProfile.locality }

            val payload = mutableMapOf<String, Any>(
                "sellerId" to uid,
                "sellerName" to identity.sellerName,
                "sellerAccountType" to identity.sellerAccountType,
                "title" to clean.title,
                "description" to clean.description,
                "category" to category.name,
                "price" to clean.price,
                "priceType" to priceType.name,
                "currencyCode" to resolvedCurrency,
                "locationName" to clean.locationName,
                "attributes" to clean.attributes,
                "tags" to clean.tags,
                "seoSlug" to clean.seoSlug,
                "promotionTier" to effectiveTier.name,
                "promoted" to (effectiveTier != PromotionTier.NONE),
                "premiumPaymentMode" to paymentMode.name,
                "oneTimePaidAmount" to oneTimeAmount,
                "status" to ListingStatus.ACTIVE.name,
                "inquiriesCount" to 0L,
                "sellerVerified" to sellerProfile.verified,
                "sellerRating" to sellerProfile.ratingAverage,
                "sellerReviewCount" to sellerProfile.reviewCount.toLong(),
                "sellerLastSeenAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (resolvedCountryCode.isNotEmpty()) payload["countryCode"] = resolvedCountryCode
            if (resolvedCountryName.isNotEmpty()) payload["countryName"] = resolvedCountryName
            if (resolvedState.isNotEmpty()) payload["state"] = resolvedState
            if (resolvedCity.isNotEmpty()) payload["city"] = resolvedCity
            if (resolvedLocality.isNotEmpty()) payload["locality"] = resolvedLocality
            if (identity.businessId != null) {
                payload["businessId"] = identity.businessId
            }
            if (resolvedLat != null && resolvedLon != null) {
                payload["latitude"] = resolvedLat.coerceIn(-90.0, 90.0)
                payload["longitude"] = resolvedLon.coerceIn(-180.0, 180.0)
            }

            val batch = db.batch()
            batch.set(docRef, payload)
            val sellerUpdates = mutableMapOf<String, Any>(
                "lastSeenAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (creditsToDeduct > 0L) {
                sellerUpdates["promoCredits"] = (sellerProfile.promoCredits - creditsToDeduct).coerceAtLeast(0L)
            }
            batch.update(db.collection("sellers").document(uid), sellerUpdates)
            batch.commit().await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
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
        currencyCode: String
    ): Result<Unit> {
        val path = "listings/$listingId"
        return try {
            requireUserId()
            require(listingId.isNotBlank()) { "Listing ID required" }
            val clean = sanitizeListingInput(
                title = title,
                description = description,
                price = price,
                priceType = priceType,
                locationName = locationName,
                attributes = attributes,
                tags = tags
            )

            val updates = mutableMapOf<String, Any>(
                "title" to clean.title,
                "description" to clean.description,
                "category" to category.name,
                "price" to clean.price,
                "priceType" to priceType.name,
                "locationName" to clean.locationName,
                "attributes" to clean.attributes,
                "tags" to clean.tags,
                "seoSlug" to clean.seoSlug,
                "status" to status.name,
                "sellerLastSeenAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val cleanCountryCode = countryCode.trim().uppercase().take(8)
            val resolvedCountryName = countryName.trim().take(60)
                .ifBlank { MarketplaceRegions.findCountry(cleanCountryCode)?.name.orEmpty() }
            val resolvedCurrency = currencyCode.trim().uppercase().take(8)
                .ifBlank { if (cleanCountryCode.isNotEmpty()) MarketplaceRegions.currencyCodeForCountry(cleanCountryCode) else "" }
            if (resolvedCurrency.isNotEmpty()) updates["currencyCode"] = resolvedCurrency
            if (cleanCountryCode.isNotEmpty()) updates["countryCode"] = cleanCountryCode
            if (resolvedCountryName.isNotEmpty()) updates["countryName"] = resolvedCountryName
            if (state.isNotBlank()) updates["state"] = state.trim().take(80)
            if (city.isNotBlank()) updates["city"] = city.trim().take(80)
            if (locality.isNotBlank()) updates["locality"] = locality.trim().take(80)
            if (latitude != null && longitude != null) {
                updates["latitude"] = latitude.coerceIn(-90.0, 90.0)
                updates["longitude"] = longitude.coerceIn(-180.0, 180.0)
            }
            db.collection("listings").document(listingId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun promoteListing(
        listingId: String,
        tier: PromotionTier,
        sellerProfile: SellerProfile,
        payOneTime: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "listings/$listingId"
        return try {
            require(tier != PromotionTier.NONE) { "Select a promotion tier" }
            if (!payOneTime) {
                require(sellerProfile.promoCredits >= tier.creditCost) {
                    "Not enough plan boost credits. Choose Pay One-Time (${tier.oneTimePriceLabel}) or upgrade your plan."
                }
            }
            ensureSellerDocExists(uid, sellerProfile.displayName)
            val paymentMode = if (payOneTime) PremiumPaymentMode.ONE_TIME_PAID else PremiumPaymentMode.PLAN_CREDIT
            val oneTimeAmount = if (payOneTime) tier.oneTimePriceUsd else 0.0

            val batch = db.batch()
            batch.update(
                db.collection("listings").document(listingId),
                mapOf(
                    "promotionTier" to tier.name,
                    "promoted" to true,
                    "premiumPaymentMode" to paymentMode.name,
                    "oneTimePaidAmount" to oneTimeAmount,
                    "sellerLastSeenAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val sellerUpdates = mutableMapOf<String, Any>(
                "lastSeenAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!payOneTime) {
                sellerUpdates["promoCredits"] = (sellerProfile.promoCredits - tier.creditCost).coerceAtLeast(0L)
            }
            batch.update(db.collection("sellers").document(uid), sellerUpdates)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun markListingSold(listingId: String): Result<Unit> {
        val path = "listings/$listingId"
        return try {
            requireUserId()
            db.collection("listings").document(listingId)
                .update(
                    mapOf(
                        "status" to ListingStatus.SOLD.name,
                        "promoted" to false,
                        "promotionTier" to PromotionTier.NONE.name,
                        "premiumPaymentMode" to PremiumPaymentMode.NONE.name,
                        "oneTimePaidAmount" to 0.0,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteListing(listingId: String): Result<Unit> {
        val path = "listings/$listingId"
        return try {
            requireUserId()
            db.collection("listings").document(listingId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun selectMonetizationPlan(
        plan: MonetizationPlan,
        currentCredits: Long,
        hasBusinessPage: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "sellers/$uid"
        return try {
            ensureSellerDocExists(uid, "Local Neighbor")
            val newCredits = (currentCredits + plan.bonusCredits).coerceAtMost(1000L)
            val batch = db.batch()
            batch.update(
                db.collection("sellers").document(uid),
                mapOf(
                    "monetizationPlan" to plan.name,
                    "promoCredits" to newCredits,
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (hasBusinessPage) {
                batch.update(
                    db.collection("businesses").document(uid),
                    mapOf(
                        "planTier" to plan.name,
                        "lastSeenAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun submitProfileReview(
        targetUserId: String,
        reviewerName: String,
        rating: Int,
        sentiment: ReviewSentiment,
        comment: String,
        listingTitle: String
    ): Result<Unit> {
        val reviewerId = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "sellers/$targetUserId/reviews"
        return try {
            require(targetUserId.isNotBlank() && targetUserId != reviewerId) {
                "You cannot review your own profile."
            }
            val cleanComment = comment.trim().take(400)
            require(cleanComment.length >= 3) { "Review comment must be at least 3 characters." }
            val cleanRating = rating.coerceIn(1, 5)
            val cleanReviewer = reviewerName.trim().take(60).ifBlank { "Verified Neighbor" }
            val cleanListingTitle = listingTitle.trim().take(100)

            val reviewRef = db.collection("sellers").document(targetUserId)
                .collection("reviews").document()
            val payload = mutableMapOf<String, Any>(
                "targetUserId" to targetUserId,
                "reviewerId" to reviewerId,
                "reviewerName" to cleanReviewer,
                "rating" to cleanRating,
                "sentiment" to sentiment.name,
                "comment" to cleanComment,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (cleanListingTitle.isNotEmpty()) {
                payload["listingTitle"] = cleanListingTitle
            }
            reviewRef.set(payload).await()

            // Recompute rating metrics for target seller & business page
            val allSnap = db.collection("sellers").document(targetUserId)
                .collection("reviews").get().await()
            val allReviews = allSnap.toObjects(ProfileReview::class.java)
            val total = allReviews.size
            val pos = allReviews.count { it.sentimentEnum == ReviewSentiment.POSITIVE }
            val neg = allReviews.count { it.sentimentEnum == ReviewSentiment.NEGATIVE }
            val avg = if (total == 0) 0.0 else ((allReviews.sumOf { it.rating }.toDouble() / total) * 10.0).roundToInt() / 10.0

            val sellerUpdates = mapOf(
                "ratingAverage" to avg,
                "reviewCount" to total.toLong(),
                "positiveCount" to pos.toLong(),
                "negativeCount" to neg.toLong(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val targetSellerRef = db.collection("sellers").document(targetUserId)
            if (targetSellerRef.get().await().exists()) {
                targetSellerRef.update(sellerUpdates).await()
            }
            val bizRef = db.collection("businesses").document(targetUserId)
            try {
                if (bizRef.get().await().exists()) {
                    bizRef.update(sellerUpdates).await()
                }
            } catch (_: Exception) {
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun toggleSaveListing(listing: Listing, currentlySaved: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/saved/${listing.id}"
        return try {
            val ref = db.collection("users").document(uid).collection("saved").document(listing.id)
            if (currentlySaved) {
                ref.delete().await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "listingId" to listing.id,
                    "title" to listing.title.take(100),
                    "price" to listing.price,
                    "priceType" to listing.priceType,
                    "currencyCode" to listing.effectiveCurrencyCode,
                    "category" to listing.category,
                    "sellerName" to listing.sellerName.take(60),
                    "locationName" to listing.locationName.take(80),
                    "savedAt" to FieldValue.serverTimestamp()
                )
                if (listing.countryCode.isNotBlank()) payload["countryCode"] = listing.countryCode.take(8)
                if (listing.countryName.isNotBlank()) payload["countryName"] = listing.countryName.take(60)
                if (listing.state.isNotBlank()) payload["state"] = listing.state.take(80)
                if (listing.city.isNotBlank()) payload["city"] = listing.city.take(80)
                if (listing.locality.isNotBlank()) payload["locality"] = listing.locality.take(80)
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Buyer-Seller Instant Messaging ---

    override suspend fun startOrSendInitialInquiry(
        listing: Listing,
        buyerName: String,
        initialMessage: String,
        offerAmount: Double?
    ): Result<String> {
        val buyerId = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val conversationId = "${listing.id}_$buyerId"
        val convPath = "conversations/$conversationId"
        return try {
            require(listing.sellerId != buyerId) { "Cannot message yourself on your own listing." }
            val cleanText = initialMessage.trim().take(500)
            require(cleanText.isNotEmpty()) { "Message cannot be empty" }
            val cleanBuyerName = buyerName.trim().take(60).ifBlank { "Local Buyer" }
            val participants = listOf(buyerId, listing.sellerId)

            val cleanOffer = offerAmount?.takeIf { it >= 0.0 }?.coerceAtMost(10_000_000.0)
            val convRef = db.collection("conversations").document(conversationId)
            val existingConv = convRef.get().await()
            val isNewConversation = !existingConv.exists()

            if (isNewConversation) {
                val convPayload = mutableMapOf<String, Any>(
                    "listingId" to listing.id,
                    "listingTitle" to listing.title.take(100),
                    "listingPriceLabel" to listing.formattedPrice.take(40),
                    "listingCategory" to listing.category,
                    "sellerId" to listing.sellerId,
                    "sellerName" to listing.sellerName.take(60),
                    "buyerId" to buyerId,
                    "buyerName" to cleanBuyerName,
                    "participantUids" to participants,
                    "lastMessageText" to cleanText,
                    "lastSenderId" to buyerId,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanOffer != null) {
                    convPayload["offerAmount"] = cleanOffer
                }
                convRef.set(convPayload).await()
            } else {
                val convUpdates = mutableMapOf<String, Any>(
                    "lastMessageText" to cleanText,
                    "lastSenderId" to buyerId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanOffer != null) {
                    convUpdates["offerAmount"] = cleanOffer
                }
                convRef.update(convUpdates).await()
            }

            val msgRef = convRef.collection("messages").document()
            val msgPayload = mutableMapOf<String, Any>(
                "conversationId" to conversationId,
                "senderId" to buyerId,
                "senderName" to cleanBuyerName,
                "text" to cleanText,
                "participantUids" to participants,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (cleanOffer != null) {
                msgPayload["offerPrice"] = cleanOffer
            }
            msgRef.set(msgPayload).await()

            if (isNewConversation) {
                try {
                    db.collection("listings").document(listing.id)
                        .update(
                            mapOf(
                                "inquiriesCount" to FieldValue.increment(1L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                } catch (_: Exception) {
                }
            }

            Result.success(conversationId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, convPath)
            Result.failure(e)
        }
    }

    override suspend fun sendMessage(
        conversation: Conversation,
        senderName: String,
        text: String,
        offerPrice: Double?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "conversations/${conversation.id}/messages"
        return try {
            val cleanText = text.trim().take(500)
            require(cleanText.isNotEmpty()) { "Message cannot be empty" }
            val cleanSender = senderName.trim().take(60).ifBlank { "Member" }
            val cleanOffer = offerPrice?.takeIf { it >= 0.0 }?.coerceAtMost(10_000_000.0)
            val convRef = db.collection("conversations").document(conversation.id)
            val msgRef = convRef.collection("messages").document()

            val msgPayload = mutableMapOf<String, Any>(
                "conversationId" to conversation.id,
                "senderId" to uid,
                "senderName" to cleanSender,
                "text" to cleanText,
                "participantUids" to conversation.participantUids,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (cleanOffer != null) {
                msgPayload["offerPrice"] = cleanOffer
            }

            val convUpdates = mutableMapOf<String, Any>(
                "lastMessageText" to cleanText,
                "lastSenderId" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanOffer != null) {
                convUpdates["offerAmount"] = cleanOffer
            }

            val batch = db.batch()
            batch.set(msgRef, msgPayload)
            batch.update(convRef, convUpdates)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Optional Starter Pack ---

    override suspend fun seedStarterCatalog(
        sellerProfile: SellerProfile,
        businessPage: BusinessPage?
    ): Result<Int> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "listings"
        return try {
            val identity = resolveSellerIdentity(uid, sellerProfile, businessPage)

            data class SeedSpec(
                val title: String,
                val desc: String,
                val cat: ListingCategory,
                val price: Double,
                val priceType: PriceType,
                val attrs: Map<String, String>,
                val tags: List<String>,
                val promoted: Boolean,
                val tier: PromotionTier,
                val paymentMode: PremiumPaymentMode,
                val oneTimePaid: Double,
                val countryCode: String,
                val state: String,
                val city: String,
                val locality: String,
                val lat: Double,
                val lon: Double
            )

            val specs = listOf(
                SeedSpec(
                    "Solid Oak Studio Workbench · Kreuzberg",
                    "Hand-finished solid European white oak table with mortise joinery. Ideal for home workshops or studio desks.",
                    ListingCategory.PRODUCTS,
                    420.0,
                    PriceType.NEGOTIABLE,
                    mapOf("condition" to "Like New", "brand" to "Berliner Holzwerk", "delivery" to "Both"),
                    listOf("oak", "workbench", "berlin", "furniture"),
                    true,
                    PromotionTier.FEATURED_TOP,
                    PremiumPaymentMode.PLAN_CREDIT,
                    0.0,
                    "DE", "Berlin", "Berlin", "Kreuzberg", 52.4986, 13.4034
                ),
                SeedSpec(
                    "Brompton C Line Folding Bike · Shoreditch",
                    "Serviced 6-speed folding commuter bicycle in Racing Green with Brooks saddle and dynamo lights.",
                    ListingCategory.VEHICLES,
                    880.0,
                    PriceType.NEGOTIABLE,
                    mapOf("fuelType" to "Manual Bike", "year" to "2023", "mileage" to "190 mi"),
                    listOf("brompton", "london", "commuter"),
                    true,
                    PromotionTier.SPOTLIGHT,
                    PremiumPaymentMode.ONE_TIME_PAID,
                    4.99,
                    "GB", "England", "London", "Shoreditch", 51.5246, -0.0780
                ),
                SeedSpec(
                    "Inverter Aircond Chemical Wash · SS2 PJ",
                    "Full dismantle chemical wash and diagnostics for 1.0–2.5HP split units across Petaling Jaya & KL.",
                    ListingCategory.SERVICES,
                    120.0,
                    PriceType.FIXED,
                    mapOf("pricingModel" to "Fixed Quote", "availability" to "Flexible", "experience" to "10+ yrs Klang Valley"),
                    listOf("aircond", "pj", "malaysia"),
                    false,
                    PromotionTier.NONE,
                    PremiumPaymentMode.NONE,
                    0.0,
                    "MY", "Selangor", "Petaling Jaya", "SS2", 3.1173, 101.6227
                ),
                SeedSpec(
                    "Nordic Birch Sit-Stand Desk · Södermalm",
                    "Scandinavian birch desktop with quiet dual-motor Swedish frame ready for pickup in Stockholm.",
                    ListingCategory.PRODUCTS,
                    3400.0,
                    PriceType.NEGOTIABLE,
                    mapOf("condition" to "Like New", "brand" to "Nordic Craft", "delivery" to "Local Pickup"),
                    listOf("stockholm", "birch", "desk"),
                    false,
                    PromotionTier.NONE,
                    PremiumPaymentMode.NONE,
                    0.0,
                    "SE", "Stockholm County", "Stockholm", "Södermalm", 59.3171, 18.0686
                ),
                SeedSpec(
                    "Certified EV Wallbox Install · Grünerløkka",
                    "DSB-certified home EV charger installation and load balancing in Oslo and nearby municipalities.",
                    ListingCategory.SERVICES,
                    950.0,
                    PriceType.HOURLY,
                    mapOf("pricingModel" to "Hourly", "availability" to "Weekdays", "experience" to "12 yrs certified"),
                    listOf("ev-charger", "oslo", "norway"),
                    false,
                    PromotionTier.NONE,
                    PremiumPaymentMode.NONE,
                    0.0,
                    "NO", "Oslo", "Oslo", "Grünerløkka", 59.9225, 10.7586
                ),
                SeedSpec(
                    "Finnish Birch Lounge Chair · Kallio",
                    "Classic bent-birch lounge armchair with linen webbing in Helsinki.",
                    ListingCategory.PRODUCTS,
                    390.0,
                    PriceType.FIXED,
                    mapOf("condition" to "Like New", "brand" to "Finnish Birch", "delivery" to "Both"),
                    listOf("helsinki", "finland", "chair"),
                    false,
                    PromotionTier.NONE,
                    PremiumPaymentMode.NONE,
                    0.0,
                    "FI", "Uusimaa", "Helsinki", "Kallio", 60.1841, 24.9503
                )
            )

            val batch = db.batch()
            for (spec in specs) {
                val docRef = db.collection("listings").document()
                val country = MarketplaceRegions.findCountry(spec.countryCode)
                val payload = mutableMapOf<String, Any>(
                    "sellerId" to uid,
                    "sellerName" to identity.sellerName,
                    "sellerAccountType" to identity.sellerAccountType,
                    "title" to spec.title,
                    "description" to spec.desc,
                    "category" to spec.cat.name,
                    "price" to spec.price,
                    "priceType" to spec.priceType.name,
                    "currencyCode" to (country?.currencyCode ?: "EUR"),
                    "locationName" to "${spec.locality}, ${spec.city}",
                    "countryCode" to spec.countryCode,
                    "countryName" to (country?.name ?: spec.countryCode),
                    "state" to spec.state,
                    "city" to spec.city,
                    "locality" to spec.locality,
                    "attributes" to spec.attrs,
                    "tags" to spec.tags,
                    "seoSlug" to toSeoSlug(spec.title),
                    "promotionTier" to spec.tier.name,
                    "promoted" to spec.promoted,
                    "premiumPaymentMode" to spec.paymentMode.name,
                    "oneTimePaidAmount" to spec.oneTimePaid,
                    "status" to ListingStatus.ACTIVE.name,
                    "inquiriesCount" to 0L,
                    "latitude" to spec.lat,
                    "longitude" to spec.lon,
                    "sellerVerified" to sellerProfile.verified,
                    "sellerRating" to sellerProfile.ratingAverage,
                    "sellerReviewCount" to sellerProfile.reviewCount.toLong(),
                    "sellerLastSeenAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (identity.businessId != null) {
                    payload["businessId"] = identity.businessId
                }
                batch.set(docRef, payload)
            }
            batch.commit().await()
            Result.success(specs.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}


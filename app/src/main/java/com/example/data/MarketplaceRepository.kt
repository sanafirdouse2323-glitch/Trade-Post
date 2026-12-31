package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.model.AccountType
import com.example.model.AdCampaignDraft
import com.example.model.AdCampaignStatus
import com.example.model.AdPaymentStatus
import com.example.model.AdvertisingCampaign
import com.example.model.BlockedUser
import com.example.model.BoostGuaranteePolicy
import com.example.model.BusinessPage
import com.example.model.BusinessRegistrationDetails
import com.example.model.BusinessRegistrationHelper
import com.example.model.CarryabilityEstimator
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
import com.example.model.SafetyReport
import com.example.model.SavedListing
import com.example.model.SellerProfile
import com.example.model.VerificationMethodOption
import com.example.model.VerificationRequest
import com.example.model.toSeoSlug
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.LinkedHashMap
import java.util.Locale

private const val MAX_LISTING_SNAPSHOT_CACHE = 400

class MarketplaceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : MarketplaceDataSource {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val listingSnapshotCache = object : LinkedHashMap<String, DocumentSnapshot>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, DocumentSnapshot>?): Boolean =
            size > MAX_LISTING_SNAPSHOT_CACHE
    }

    private fun cacheListingSnapshot(doc: DocumentSnapshot) {
        synchronized(listingSnapshotCache) {
            listingSnapshotCache[doc.id] = doc
        }
    }

    private fun getCachedListingSnapshot(id: String): DocumentSnapshot? =
        synchronized(listingSnapshotCache) { listingSnapshotCache[id] }

    private fun removeCachedListingSnapshot(id: String) {
        synchronized(listingSnapshotCache) { listingSnapshotCache.remove(id) }
    }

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

    override fun observeActiveListings(): Flow<List<Listing>> =
        observeActiveListingsPaged(limit = 50)

    override fun observeActiveListingsPaged(limit: Int): Flow<List<Listing>> = flow {
        val uid = requireUserId()
        val path = "listings"
        val boundedLimit = limit.coerceIn(10, 200).toLong()
        emitAll(
            db.collection(path)
                .whereIn("status", listOf(ListingStatus.ACTIVE.name, ListingStatus.RESERVED.name))
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(boundedLimit)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.forEach { doc -> cacheListingSnapshot(doc) }
                    snapshot.toObjects(
                        Listing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .wrapStreamErrors(uid, OperationType.LIST, path)
        )
    }

    override suspend fun fetchActiveListingsPage(
        pageSize: Int,
        afterCursor: String?
    ): Result<ListingsPageResult> {
        val path = "listings"
        return try {
            requireUserId()
            val bounded = pageSize.coerceIn(1, 50)
            var query = db.collection(path)
                .whereIn("status", listOf(ListingStatus.ACTIVE.name, ListingStatus.RESERVED.name))
                .orderBy("createdAt", Query.Direction.DESCENDING)
            if (!afterCursor.isNullOrBlank()) {
                val cursorDoc = getCachedListingSnapshot(afterCursor)
                    ?: db.collection(path).document(afterCursor).get().await()
                if (cursorDoc.exists()) {
                    query = query.startAfter(cursorDoc)
                }
            }
            val snap = query.limit(bounded.toLong() + 1L).get().await()
            snap.documents.forEach { doc -> cacheListingSnapshot(doc) }
            val all = snap.toObjects(
                Listing::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val items = all.take(bounded)
            Result.success(
                ListingsPageResult(
                    items = items,
                    hasMore = all.size > bounded,
                    nextCursor = items.lastOrNull()?.id
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    override fun observeMyListings(sellerId: String): Flow<List<Listing>> = flow {
        val uid = requireUserId()
        check(uid == sellerId) { "Refusing cross-user private listings stream." }
        val path = "listings"
        emitAll(
            db.collection(path)
                .whereEqualTo("sellerId", sellerId)
                .limit(100L)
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
                .limit(100L)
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
                .limit(100L)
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
                .limit(100L)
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
                .limit(100L)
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

    override fun observeListingComments(listingId: String): Flow<List<ListingComment>> = flow {
        val uid = requireUserId()
        if (listingId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "listings/$listingId/comments"
        emitAll(
            db.collection("listings").document(listingId).collection("comments")
                .limit(100L)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ListingComment::class.java,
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
                .limit(50L)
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
                .limit(200L)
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

    override fun observeBlockedUsers(userId: String): Flow<List<BlockedUser>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user blocked list stream." }
        val path = "users/$userId/blocked"
        emitAll(
            db.collection("users").document(userId).collection("blocked")
                .limit(100L)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BlockedUser::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .wrapStreamErrors(uid, OperationType.LIST, path)
        )
    }

    override fun observeVerificationRequests(userId: String): Flow<List<VerificationRequest>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user verification requests stream." }
        val path = "verificationRequests"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .limit(50L)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        VerificationRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .wrapStreamErrors(uid, OperationType.LIST, path)
        )
    }

    override fun observeCheckoutReceipts(userId: String): Flow<List<CheckoutReceipt>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user checkouts stream." }
        val path = "users/$userId/checkouts"
        emitAll(
            db.collection("users").document(userId).collection("checkouts")
                .limit(50L)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CheckoutReceipt::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .wrapStreamErrors(uid, OperationType.LIST, path)
        )
    }

    override fun observeEscrowOrders(userId: String): Flow<List<EscrowOrder>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user escrow orders stream." }
        val path = "orders"
        val ordersFlow = db.collection(path)
            .whereArrayContains("participantUids", userId)
            .limit(50L)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    EscrowOrder::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
            }
            .wrapStreamErrors(uid, OperationType.LIST, path)
        val buyerPinsFlow = db.collection("users").document(userId).collection("privatePins")
            .limit(50L)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    val pin = doc.getString("pin")?.trim().orEmpty()
                    if (pin.isNotEmpty()) doc.id to pin else null
                }.toMap()
            }
            .catch { emit(emptyMap()) }
        emitAll(
            combine(ordersFlow, buyerPinsFlow) { orders, buyerPins ->
                orders.map { order ->
                    val privatePin = if (order.buyerId == userId) buyerPins[order.id] else null
                    if (!privatePin.isNullOrBlank()) {
                        order.copy(handoffPin = privatePin, handoffPinRequired = true)
                    } else {
                        order
                    }
                }
            }
        )
    }

    override fun observeIsAdmin(): Flow<Boolean> = flow {
        val uid = requireUserId()
        val path = "admins/$uid"
        emitAll(
            db.collection("admins").document(uid)
                .snapshots()
                .map { snap -> snap.exists() }
                .catch { emit(false) }
        )
    }

    override fun observeMyAdvertisingCampaigns(userId: String): Flow<List<AdvertisingCampaign>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user advertising campaigns stream." }
        val path = "adCampaigns"
        emitAll(
            db.collection(path)
                .whereEqualTo("advertiserId", uid)
                .limit(50L)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AdvertisingCampaign::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .wrapStreamErrors(uid, OperationType.LIST, path)
        )
    }

    override fun observeLiveAdvertisingCampaigns(): Flow<List<AdvertisingCampaign>> = flow {
        // Verified LIVE campaigns are intentionally readable without sign-in so
        // guest-mode users can see marketplace advertising without cloud account sync.
        val uid = auth.currentUser?.uid.orEmpty()
        val path = "adCampaigns"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", AdCampaignStatus.LIVE.name)
                .whereEqualTo("paymentStatus", AdPaymentStatus.VERIFIED.name)
                .limit(100L)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AdvertisingCampaign::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .wrapStreamErrors(uid, OperationType.LIST, path)
        )
    }

    override fun observeAllAdvertisingCampaigns(): Flow<List<AdvertisingCampaign>> = flow {
        val uid = requireUserId()
        val path = "adCampaigns"
        emitAll(
            db.collection(path)
                .limit(100L)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AdvertisingCampaign::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .wrapStreamErrors(uid, OperationType.LIST, path)
        )
    }

    override suspend fun submitAdvertisingCampaign(draft: AdCampaignDraft): Result<String> {
        return try {
            val uid = requireUserId()
            val cleanBusiness = draft.businessName.trim().take(80)
            val cleanHeadline = draft.headline.trim().take(80)
            val cleanDescription = draft.description.trim().take(300)
            val cleanImage = draft.imageUrl.trim()
            val isDataImage = cleanImage.startsWith("data:image/webp;base64,") ||
                cleanImage.startsWith("data:image/jpeg;base64,") ||
                cleanImage.startsWith("data:image/png;base64,")
            val cleanDestination = draft.destinationUrl.trim().take(2048)
            val validPlacements = draft.placements.distinct().filter { value ->
                com.example.model.AdPlacement.entries.any { it.name == value }
            }
            val validCategories = MarketplaceCategories.categories.map { it.id }.toSet()
            val categoryTargets = draft.categoryTargets.distinct().filter { it in validCategories }.take(8)
            require(cleanBusiness.length >= 2) { "Business name is required." }
            require(cleanHeadline.length >= 4) { "Headline must contain at least 4 characters." }
            require(cleanDescription.length >= 5) { "Description must contain at least 5 characters." }
            require(
                (cleanImage.startsWith("https://") && !cleanImage.contains(" ") && cleanImage.length in 9..2048) ||
                    (isDataImage && !cleanImage.contains(" ") && cleanImage.length in 30..140_000)
            ) {
                "Upload a banner photo under 100 KB or enter a valid HTTPS image URL."
            }
            require(cleanDestination.startsWith("https://") && !cleanDestination.contains(" ") && cleanDestination.length in 9..2048) {
                "Destination must be a valid HTTPS URL."
            }
            require(validPlacements.isNotEmpty()) { "Select at least one advertising placement." }
            require(validPlacements.size <= 4) { "Too many placements selected." }
            require(
                validPlacements.none {
                    it == com.example.model.AdPlacement.CATEGORY_BANNER.name ||
                        it == com.example.model.AdPlacement.CATEGORY_FEED.name
                } || categoryTargets.isNotEmpty()
            ) { "Select at least one category for category advertising." }
            require(draft.requestedDurationDays in listOf(1, 7, 30)) { "Choose a supported campaign duration." }

            val doc = db.collection("adCampaigns").document()
            val sellerName = auth.currentUser?.displayName?.trim().orEmpty().take(60).ifBlank { cleanBusiness }
            doc.set(
                mapOf(
                    "advertiserId" to uid,
                    "advertiserName" to sellerName,
                    "businessName" to cleanBusiness,
                    "headline" to cleanHeadline,
                    "description" to cleanDescription,
                    "imageUrl" to cleanImage,
                    "destinationUrl" to cleanDestination,
                    "placements" to validPlacements,
                    "categoryTargets" to categoryTargets,
                    "countryCode" to draft.countryCode.trim().uppercase().take(8),
                    "state" to draft.state.trim().take(80),
                    "city" to draft.city.trim().take(80),
                    "locality" to draft.locality.trim().take(80),
                    "requestedDurationDays" to draft.requestedDurationDays,
                    "quotedPrice" to 0.0,
                    "currencyCode" to "",
                    "paymentStatus" to AdPaymentStatus.UNQUOTED.name,
                    "status" to AdCampaignStatus.SUBMITTED.name,
                    "adminNotes" to "",
                    "reviewedBy" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(doc.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun requireAdvertisingAdmin(): String {
        val uid = requireUserId()
        val adminDoc = db.collection("admins").document(uid).get().await()
        check(adminDoc.exists()) { "Administrator privileges required." }
        return uid
    }

    override suspend fun quoteAdvertisingCampaign(
        campaignId: String,
        amount: Double,
        currencyCode: String,
        adminNotes: String
    ): Result<Unit> = try {
        val uid = requireAdvertisingAdmin()
        require(campaignId.isNotBlank()) { "Campaign id is required." }
        require(amount.isFinite() && amount > 0.0 && amount <= 1_000_000.0) { "Enter a valid campaign quote." }
        val currency = currencyCode.trim().uppercase()
        require(currency.length in 3..8) { "Enter a valid currency code." }
        val doc = db.collection("adCampaigns").document(campaignId)
        val snapshot = doc.get().await()
        require(snapshot.exists() && snapshot.getString("status") == AdCampaignStatus.SUBMITTED.name) {
            "Only newly submitted campaigns can be quoted."
        }
        doc.update(
            mapOf(
                "status" to AdCampaignStatus.PAYMENT_PENDING.name,
                "paymentStatus" to AdPaymentStatus.AWAITING_MANUAL_CONFIRMATION.name,
                "quotedPrice" to amount,
                "currencyCode" to currency,
                "adminNotes" to adminNotes.trim().take(400),
                "reviewedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun verifyAdvertisingCampaignPayment(campaignId: String): Result<Unit> = try {
        val uid = requireAdvertisingAdmin()
        val doc = db.collection("adCampaigns").document(campaignId)
        val snapshot = doc.get().await()
        require(snapshot.exists() &&
            snapshot.getString("status") == AdCampaignStatus.PAYMENT_PENDING.name &&
            snapshot.getString("paymentStatus") == AdPaymentStatus.AWAITING_MANUAL_CONFIRMATION.name &&
            (snapshot.getDouble("quotedPrice") ?: 0.0) > 0.0
        ) { "Campaign is not awaiting payment verification." }
        doc.update(
            mapOf(
                "paymentStatus" to AdPaymentStatus.VERIFIED.name,
                "reviewedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun publishAdvertisingCampaign(campaignId: String): Result<Unit> = try {
        val uid = requireAdvertisingAdmin()
        val doc = db.collection("adCampaigns").document(campaignId)
        val snapshot = doc.get().await()
        require(snapshot.exists() &&
            snapshot.getString("status") == AdCampaignStatus.PAYMENT_PENDING.name &&
            snapshot.getString("paymentStatus") == AdPaymentStatus.VERIFIED.name &&
            (snapshot.getDouble("quotedPrice") ?: 0.0) > 0.0
        ) { "Verify payment before publishing this campaign." }
        val days = (snapshot.getLong("requestedDurationDays") ?: 7L).toInt().coerceIn(1, 30)
        val end = Timestamp(Date(System.currentTimeMillis() + days.toLong() * 24L * 60L * 60L * 1000L))
        doc.update(
            mapOf(
                "status" to AdCampaignStatus.LIVE.name,
                // Remove the private payment instructions/admin note before the document becomes publicly readable.
                "adminNotes" to "",
                "startAt" to FieldValue.serverTimestamp(),
                "endAt" to end,
                "reviewedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun pauseAdvertisingCampaign(campaignId: String, adminNotes: String): Result<Unit> = try {
        val uid = requireAdvertisingAdmin()
        val doc = db.collection("adCampaigns").document(campaignId)
        val snapshot = doc.get().await()
        require(snapshot.exists() && snapshot.getString("status") == AdCampaignStatus.LIVE.name) {
            "Only live campaigns can be paused."
        }
        doc.update(
            mapOf(
                "status" to AdCampaignStatus.PAUSED.name,
                "adminNotes" to adminNotes.trim().take(400),
                "reviewedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun resumeAdvertisingCampaign(campaignId: String): Result<Unit> = try {
        val uid = requireAdvertisingAdmin()
        val doc = db.collection("adCampaigns").document(campaignId)
        val snapshot = doc.get().await()
        val endAt = snapshot.getTimestamp("endAt")
        require(
            snapshot.exists() &&
                snapshot.getString("status") == AdCampaignStatus.PAUSED.name &&
                snapshot.getString("paymentStatus") == AdPaymentStatus.VERIFIED.name &&
                (snapshot.getDouble("quotedPrice") ?: 0.0) > 0.0 &&
                endAt != null && endAt.toDate().time > System.currentTimeMillis()
        ) { "Only verified paused campaigns with remaining run time can be resumed." }
        doc.update(
            mapOf(
                "status" to AdCampaignStatus.LIVE.name,
                // Clear internal pause notes before returning campaign to public visibility.
                "adminNotes" to "",
                "reviewedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun completeAdvertisingCampaign(campaignId: String): Result<Unit> = try {
        val uid = requireAdvertisingAdmin()
        val doc = db.collection("adCampaigns").document(campaignId)
        val snapshot = doc.get().await()
        val endAt = snapshot.getTimestamp("endAt")
        require(
            snapshot.exists() &&
                snapshot.getString("status") in listOf(AdCampaignStatus.LIVE.name, AdCampaignStatus.PAUSED.name) &&
                endAt != null && endAt.toDate().time <= System.currentTimeMillis()
        ) { "Only ended live or paused campaigns can be marked completed." }
        doc.update(
            mapOf(
                "status" to AdCampaignStatus.COMPLETED.name,
                "reviewedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun rejectAdvertisingCampaign(campaignId: String, adminNotes: String): Result<Unit> = try {
        val uid = requireAdvertisingAdmin()
        val doc = db.collection("adCampaigns").document(campaignId)
        val snapshot = doc.get().await()
        require(snapshot.exists() &&
            snapshot.getString("status") in listOf(AdCampaignStatus.SUBMITTED.name, AdCampaignStatus.PAYMENT_PENDING.name)
        ) { "This campaign can no longer be rejected." }
        doc.update(
            mapOf(
                "status" to AdCampaignStatus.REJECTED.name,
                "adminNotes" to adminNotes.trim().take(400),
                "reviewedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override fun observeAllSafetyReports(): Flow<List<SafetyReport>> = flow {
        val uid = requireUserId()
        val path = "reports"
        emitAll(
            db.collection(path)
                .limit(100L)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SafetyReport::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { emit(emptyList()) }
        )
    }

    override fun observeAllVerificationRequests(): Flow<List<VerificationRequest>> = flow {
        val uid = requireUserId()
        val path = "verificationRequests"
        emitAll(
            db.collection(path)
                .limit(100L)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        VerificationRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { emit(emptyList()) }
        )
    }

    override fun observeAllDisputedOrders(): Flow<List<EscrowOrder>> = flow {
        requireUserId()
        val path = "orders"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", EscrowStatus.DISPUTED.name)
                .limit(100L)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        EscrowOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .catch { emit(emptyList()) }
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
            val defaultCountry = MarketplaceRegions.defaultCountry()
            val defaultState = defaultCountry.states.firstOrNull()?.name.orEmpty()
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "displayName" to cleanName,
                "bio" to "Active buyer & seller on LocalTrust.",
                "neighborhood" to "${defaultCountry.defaultCity}, ${defaultCountry.name}",
                "countryCode" to defaultCountry.code,
                "countryName" to defaultCountry.name,
                "city" to defaultCountry.defaultCity,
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
            if (defaultState.isNotEmpty()) {
                payload["state"] = defaultState
            }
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
            val showLastSeen = snap.getBoolean("showLastSeen") ?: true
            if (snap.exists() && showLastSeen) {
                sellerRef.update(
                    mapOf(
                        "lastSeenAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val bizRef = db.collection("businesses").document(uid)
            val bizSnap = bizRef.get().await()
            if (bizSnap.exists() && showLastSeen) {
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

    private suspend fun savePrivateExactLocation(
        uid: String,
        latitude: Double?,
        longitude: Double?
    ) {
        if (!LocationPrivacyHelper.isValidCoordinate(latitude, longitude)) return
        val lat = latitude ?: return
        val lon = longitude ?: return
        runCatching {
            db.collection("users").document(uid).collection("private").document("location")
                .set(
                    mapOf(
                        "userId" to uid,
                        "latitude" to lat.coerceIn(-90.0, 90.0),
                        "longitude" to lon.coerceIn(-180.0, 180.0),
                        "accuracyLabel" to "Exact GPS (owner-private only)",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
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
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "sellers/$uid"
        return try {
            val cleanName = displayName.trim().take(60)
            require(cleanName.length >= 2) { "Display name must be at least 2 characters" }
            val cleanNeighborhood = neighborhood.trim().take(80)
            require(cleanNeighborhood.isNotEmpty()) { "Locality / Neighborhood is required" }

            ensureSellerDocExists(uid, cleanName)
            val sellerRef = db.collection("sellers").document(uid)
            val previousSellerSnap = sellerRef.get().await()
            val prevDisplayName = previousSellerSnap.getString("displayName").orEmpty().trim()
            val prevShowLastSeen = previousSellerSnap.getBoolean("showLastSeen") ?: true
            val prevAccountType = previousSellerSnap.getString("accountType").orEmpty()

            val updates = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "bio" to bio.trim().take(300),
                "neighborhood" to cleanNeighborhood,
                "responseRate" to responseRate.trim().take(50).ifBlank { "Usually replies quickly" },
                "showLastSeen" to showLastSeen,
                "lastSeenAt" to if (showLastSeen) FieldValue.serverTimestamp() else FieldValue.delete(),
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
            LocationPrivacyHelper.obfuscateToNeighborhood(latitude, longitude, uid)?.let { (pubLat, pubLon) ->
                updates["latitude"] = pubLat
                updates["longitude"] = pubLon
            }
            sellerRef.update(updates).await()
            savePrivateExactLocation(uid, latitude, longitude)

            val isActiveBiz = if (prevAccountType == AccountType.BUSINESS.name) {
                val bizSnap = db.collection("businesses").document(uid).get().await()
                bizSnap.exists() && bizSnap.getBoolean("active") == true
            } else {
                false
            }
            val displayNameChanged = !isActiveBiz && prevDisplayName != cleanName
            val showLastSeenChanged = prevShowLastSeen != showLastSeen
            if (displayNameChanged || showLastSeenChanged) {
                val ownListings = db.collection("listings").whereEqualTo("sellerId", uid).get().await()
                val nonSold = ownListings.documents.filter { it.getString("status") != ListingStatus.SOLD.name }
                if (nonSold.isNotEmpty()) {
                    for (chunk in nonSold.chunked(400)) {
                        val batch = db.batch()
                        chunk.forEach { doc ->
                            val syncMap = mutableMapOf<String, Any>(
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                            if (showLastSeenChanged) {
                                syncMap["sellerShowLastSeen"] = showLastSeen
                                syncMap["sellerLastSeenAt"] = if (showLastSeen) {
                                    FieldValue.serverTimestamp()
                                } else {
                                    FieldValue.delete()
                                }
                            }
                            if (displayNameChanged) {
                                syncMap["sellerName"] = cleanName
                            }
                            batch.update(doc.reference, syncMap)
                        }
                        batch.commit().await()
                    }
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

    override suspend fun submitVerificationRequest(
        method: VerificationMethodOption,
        submittedNote: String,
        countryCode: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("verificationRequests").document()
        val path = docRef.path
        return try {
            val cleanNote = submittedNote.trim().take(300)
            require(cleanNote.length >= 5) { "Please describe your verification details (min 5 characters)." }
            ensureSellerDocExists(uid, "Local Neighbor")
            val payload = mapOf(
                "userId" to uid,
                "requestedMethod" to method.name,
                "submittedNote" to cleanNote,
                "countryCode" to countryCode.trim().uppercase().take(8).ifBlank { MarketplaceRegions.defaultCountryCode() },
                "status" to "PENDING_REVIEW",
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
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
        locality: String,
        bannerUrl: String,
        logoUrl: String,
        returnPolicy: String,
        invoiceAvailable: Boolean,
        registrationDetails: BusinessRegistrationDetails
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "businesses/$uid"
        return try {
            val cleanName = businessName.trim().take(80)
            require(cleanName.length >= 2) { "Business name must be at least 2 characters" }
            val cleanNeighborhood = neighborhood.trim().take(80)
            require(cleanNeighborhood.isNotEmpty()) { "Location / Locality is required" }
            val cleanTags = serviceTags.map { it.trim().take(40) }.filter { it.isNotEmpty() }.take(8)
            val cleanBanner = sanitizeImageUrl(bannerUrl)
            val cleanLogo = sanitizeImageUrl(logoUrl)
            val cleanReturnPolicy = returnPolicy.trim().take(240)
            val cleanRegNumber = registrationDetails.registrationNumber.trim().take(64)
            val cleanYearEstablished = registrationDetails.yearEstablished.trim().take(8)
            require(BusinessRegistrationHelper.isValidEstablishedYear(cleanYearEstablished)) {
                "Enter a valid 4-digit year established"
            }
            val cleanEntityType = registrationDetails.legalEntityType.trim().take(60)
            val cleanVatId = registrationDetails.vatOrTaxId.trim().take(64)
            val cleanBizAddress = registrationDetails.businessAddress.trim().take(160)
            val slug = toSeoSlug(cleanName)

            ensureSellerDocExists(uid, cleanName)
            val sellerSnap = db.collection("sellers").document(uid).get().await()
            val serverPlanTier = sellerSnap.getString("monetizationPlan") ?: MonetizationPlan.FREE.name
            val sellerShowLastSeen = sellerSnap.getBoolean("showLastSeen") ?: true

            val cleanCountryCode = countryCode.trim().uppercase().take(8)
                .ifBlank { sellerSnap.getString("countryCode").orEmpty() }
            val resolvedCountryName = countryName.trim().take(60)
                .ifBlank { MarketplaceRegions.findCountry(cleanCountryCode)?.name ?: sellerSnap.getString("countryName").orEmpty() }
            val cleanState = state.trim().take(80).ifBlank { if (countryCode.isNotBlank()) "" else sellerSnap.getString("state").orEmpty() }
            val cleanCity = city.trim().take(80).ifBlank { if (countryCode.isNotBlank()) "" else sellerSnap.getString("city").orEmpty() }
            val cleanLocality = locality.trim().take(80).ifBlank { if (countryCode.isNotBlank()) cleanNeighborhood else sellerSnap.getString("locality").orEmpty() }
            val obfuscatedCoords = LocationPrivacyHelper.obfuscateToNeighborhood(latitude, longitude, uid)

            val docRef = db.collection("businesses").document(uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                // Server-locked verified, planTier, and rating aggregates: omit on client update
                val updates = mutableMapOf<String, Any>(
                    "businessName" to cleanName,
                    "tagline" to tagline.trim().take(120),
                    "description" to description.trim().take(600),
                    "categoryFocus" to categoryFocus.name,
                    "neighborhood" to cleanNeighborhood,
                    "hoursText" to hoursText.trim().take(80),
                    "returnPolicy" to cleanReturnPolicy,
                    "invoiceAvailable" to invoiceAvailable,
                    "registrationNumber" to cleanRegNumber,
                    "yearEstablished" to cleanYearEstablished,
                    "legalEntityType" to cleanEntityType,
                    "vatOrTaxId" to cleanVatId,
                    "businessAddress" to cleanBizAddress,
                    "websiteOrHandle" to websiteOrHandle.trim().take(120),
                    "seoSlug" to slug,
                    "serviceTags" to cleanTags,
                    "bannerUrl" to cleanBanner,
                    "logoUrl" to cleanLogo,
                    "active" to active,
                    "lastSeenAt" to if (sellerShowLastSeen) FieldValue.serverTimestamp() else FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanCountryCode.isNotEmpty()) updates["countryCode"] = cleanCountryCode
                if (resolvedCountryName.isNotEmpty()) updates["countryName"] = resolvedCountryName
                if (cleanState.isNotEmpty()) updates["state"] = cleanState
                if (cleanCity.isNotEmpty()) updates["city"] = cleanCity
                if (cleanLocality.isNotEmpty()) updates["locality"] = cleanLocality
                if (obfuscatedCoords != null) {
                    updates["latitude"] = obfuscatedCoords.first
                    updates["longitude"] = obfuscatedCoords.second
                }
                docRef.update(updates).await()
            } else {
                // Server-locked verified & ratings: always initialize defaults on client create
                val payload = mutableMapOf<String, Any>(
                    "ownerId" to uid,
                    "businessName" to cleanName,
                    "tagline" to tagline.trim().take(120),
                    "description" to description.trim().take(600),
                    "categoryFocus" to categoryFocus.name,
                    "neighborhood" to cleanNeighborhood,
                    "hoursText" to hoursText.trim().take(80),
                    "returnPolicy" to cleanReturnPolicy,
                    "invoiceAvailable" to invoiceAvailable,
                    "registrationNumber" to cleanRegNumber,
                    "yearEstablished" to cleanYearEstablished,
                    "legalEntityType" to cleanEntityType,
                    "vatOrTaxId" to cleanVatId,
                    "businessAddress" to cleanBizAddress,
                    "websiteOrHandle" to websiteOrHandle.trim().take(120),
                    "seoSlug" to slug,
                    "serviceTags" to cleanTags,
                    "bannerUrl" to cleanBanner,
                    "logoUrl" to cleanLogo,
                    "active" to active,
                    "planTier" to serverPlanTier,
                    "verified" to false,
                    "ratingAverage" to 0.0,
                    "reviewCount" to 0L,
                    "positiveCount" to 0L,
                    "negativeCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (sellerShowLastSeen) payload["lastSeenAt"] = FieldValue.serverTimestamp()
                if (cleanCountryCode.isNotEmpty()) payload["countryCode"] = cleanCountryCode
                if (resolvedCountryName.isNotEmpty()) payload["countryName"] = resolvedCountryName
                if (cleanState.isNotEmpty()) payload["state"] = cleanState
                if (cleanCity.isNotEmpty()) payload["city"] = cleanCity
                if (cleanLocality.isNotEmpty()) payload["locality"] = cleanLocality
                if (obfuscatedCoords != null) {
                    payload["latitude"] = obfuscatedCoords.first
                    payload["longitude"] = obfuscatedCoords.second
                }
                docRef.set(payload).await()
            }

            val sellerRef = db.collection("sellers").document(uid)
            val sellerUpdates = mutableMapOf<String, Any>(
                "accountType" to if (active) AccountType.BUSINESS.name else AccountType.PERSONAL.name,
                "lastSeenAt" to if (sellerShowLastSeen) FieldValue.serverTimestamp() else FieldValue.delete(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (obfuscatedCoords != null) {
                sellerUpdates["latitude"] = obfuscatedCoords.first
                sellerUpdates["longitude"] = obfuscatedCoords.second
            }
            sellerRef.update(sellerUpdates).await()
            savePrivateExactLocation(uid, latitude, longitude)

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
                    "sellerShowLastSeen" to sellerShowLastSeen,
                    "sellerLastSeenAt" to if (sellerShowLastSeen) FieldValue.serverTimestamp() else FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                for (chunk in nonSold.chunked(400)) {
                    val batch = db.batch()
                    chunk.forEach { doc -> batch.update(doc.reference, listingSync) }
                    batch.commit().await()
                }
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
            val cleanPhotos = sanitizeImageUrls(photoUrls)
            val cleanSafeZone = safeZoneName.trim().take(120)
            val cleanCondition = condition.trim().take(40)
                .ifBlank { clean.attributes["condition"].orEmpty().trim().take(40) }
            val cleanQty = availableCount.coerceIn(1, 9999)
            val cleanGarageTag = garageSaleTag.trim().take(60)
            val cleanGarageWindow = garageSaleWindow.trim().take(60)
            val (resolvedCarry, resolvedDims) = if (carryability != CarryabilityTier.NONE || estimatedDimensions.isNotBlank()) {
                carryability to estimatedDimensions.trim().take(60)
            } else {
                CarryabilityEstimator.estimate(
                    category = category,
                    title = clean.title,
                    description = clean.description,
                    dimensionsHint = estimatedDimensions
                )
            }
            val resolvedExpiresAt = expiresAt ?: Timestamp(Date(System.currentTimeMillis() + 30L * 24L * 3600L * 1000L))
            val identity = resolveSellerIdentity(uid, sellerProfile, businessPage)

            ensureSellerDocExists(uid, identity.sellerName)

            val resolvedLat = latitude ?: sellerProfile.latitude
            val resolvedLon = longitude ?: sellerProfile.longitude
            val obfuscatedCoords = LocationPrivacyHelper.obfuscateToNeighborhood(resolvedLat, resolvedLon, docRef.id)
            val showLastSeen = sellerProfile.showLastSeen
            val resolvedCountryCode = countryCode.trim().uppercase().take(8)
                .ifBlank { sellerProfile.countryCode.ifBlank { MarketplaceRegions.defaultCountryCode() } }
            val resolvedCountryName = countryName.trim().take(60)
                .ifBlank { MarketplaceRegions.findCountry(resolvedCountryCode)?.name ?: sellerProfile.countryName }
            val resolvedCurrency = currencyCode.trim().uppercase().take(8)
                .ifBlank { MarketplaceRegions.currencyCodeForCountry(resolvedCountryCode) }
            val resolvedState = state.trim().take(80).ifBlank { if (countryCode.isNotBlank()) "" else sellerProfile.state }
            val resolvedCity = city.trim().take(80).ifBlank { if (countryCode.isNotBlank()) "" else sellerProfile.city }
            val resolvedLocality = locality.trim().take(80).ifBlank { if (countryCode.isNotBlank()) clean.locationName else sellerProfile.locality }

            val wantsPremium = promotionTier != PromotionTier.NONE
            val isPendingModeration = initialStatus == ListingStatus.PENDING
            val effectiveTier: PromotionTier
            val paymentMode: PremiumPaymentMode
            var pendingBoostAmount = 0.0
            var creditsToDeduct = 0L

            if (isPendingModeration || !wantsPremium) {
                effectiveTier = PromotionTier.NONE
                paymentMode = PremiumPaymentMode.NONE
            } else if (payOneTime) {
                // Paid boost creates a PENDING_PAYMENT_VERIFICATION intent; boost unlocks only after backend payment verification.
                effectiveTier = PromotionTier.NONE
                paymentMode = PremiumPaymentMode.NONE
                pendingBoostAmount = promotionTier.localizedOneTimeAmount(resolvedCurrency, resolvedCountryCode)
            } else if (sellerProfile.promoCredits >= promotionTier.creditCost) {
                effectiveTier = promotionTier
                paymentMode = PremiumPaymentMode.PLAN_CREDIT
                creditsToDeduct = promotionTier.creditCost
            } else {
                val localLabel = promotionTier.localizedOneTimePriceLabel(resolvedCurrency, resolvedCountryCode)
                throw IllegalArgumentException("Not enough plan boost credits. Choose Pay One-Time ($localLabel) or upgrade your plan.")
            }

            // Server-locked sellerVerified & reputation fields: always defaults on client create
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
                "photoUrls" to cleanPhotos.take(1),
                "safeZoneName" to cleanSafeZone,
                "buyerProtectionEnabled" to buyerProtectionEnabled,
                "seoSlug" to clean.seoSlug,
                "promotionTier" to effectiveTier.name,
                "promoted" to (effectiveTier != PromotionTier.NONE),
                "premiumPaymentMode" to paymentMode.name,
                "oneTimePaidAmount" to 0.0,
                "status" to if (initialStatus == ListingStatus.PENDING) ListingStatus.PENDING.name else ListingStatus.ACTIVE.name,
                "availableCount" to cleanQty,
                "inquiriesCount" to 0L,
                "verifiedInquiryCount" to 0L,
                "sellerVerified" to false,
                "sellerRating" to 0.0,
                "sellerReviewCount" to 0L,
                "sellerShowLastSeen" to showLastSeen,
                "expiresAt" to resolvedExpiresAt,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (resolvedCarry != CarryabilityTier.NONE) payload["carryability"] = resolvedCarry.name
            if (resolvedDims.isNotEmpty()) payload["estimatedDimensions"] = resolvedDims
            if (cleanGarageTag.isNotEmpty()) payload["garageSaleTag"] = cleanGarageTag
            if (cleanGarageWindow.isNotEmpty()) payload["garageSaleWindow"] = cleanGarageWindow
            if (paymentMode == PremiumPaymentMode.PLAN_CREDIT && creditsToDeduct > 0L) {
                payload["boostGuaranteeCredits"] = creditsToDeduct
                payload["boostGuaranteeExpiresAt"] = BoostGuaranteePolicy.guaranteeExpiryFrom()
                payload["boostGuaranteeRefunded"] = false
            }
            if (showLastSeen) payload["sellerLastSeenAt"] = FieldValue.serverTimestamp()
            if (cleanCondition.isNotEmpty()) payload["condition"] = cleanCondition
            if (resolvedCountryCode.isNotEmpty()) payload["countryCode"] = resolvedCountryCode
            if (resolvedCountryName.isNotEmpty()) payload["countryName"] = resolvedCountryName
            if (resolvedState.isNotEmpty()) payload["state"] = resolvedState
            if (resolvedCity.isNotEmpty()) payload["city"] = resolvedCity
            if (resolvedLocality.isNotEmpty()) payload["locality"] = resolvedLocality
            if (identity.businessId != null) {
                payload["businessId"] = identity.businessId
            }
            if (obfuscatedCoords != null) {
                payload["latitude"] = obfuscatedCoords.first
                payload["longitude"] = obfuscatedCoords.second
            }
            val cleanPostedFrom = postedFromCountryCode.trim().uppercase(Locale.US).take(8)
            val cleanSellerHome = sellerHomeCountryCode.trim().uppercase(Locale.US).take(8)
                .ifBlank { sellerProfile.countryCode.trim().uppercase(Locale.US).take(8) }
            val cleanConfidence = originConfidence.trim().uppercase(Locale.US)
                .takeIf { it in setOf("GPS", "SIM_NETWORK", "LOCALE", "UNVERIFIED") }
                .orEmpty()
            if (cleanPostedFrom.isNotEmpty()) payload["postedFromCountryCode"] = cleanPostedFrom
            if (cleanSellerHome.isNotEmpty()) payload["sellerHomeCountryCode"] = cleanSellerHome
            if (cleanConfidence.isNotEmpty()) payload["originConfidence"] = cleanConfidence

            val sellerRef = db.collection("sellers").document(uid)
            val galleryRef = docRef.collection("media").document("gallery")
            val galleryPayload = mapOf(
                "listingId" to docRef.id,
                "photoUrls" to cleanPhotos,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (creditsToDeduct > 0L) {
                db.runTransaction { tx ->
                    val freshSellerSnap = tx.get(sellerRef)
                    require(freshSellerSnap.exists()) { "Seller profile not found." }
                    val freshCredits = (freshSellerSnap.getLong("promoCredits") ?: 0L).coerceAtLeast(0L)
                    require(freshCredits >= creditsToDeduct) {
                        val localLabel = promotionTier.localizedOneTimePriceLabel(resolvedCurrency, resolvedCountryCode)
                        "Not enough plan boost credits. Choose Pay One-Time ($localLabel) or upgrade your plan."
                    }
                    tx.set(docRef, payload)
                    tx.set(galleryRef, galleryPayload)
                    tx.update(
                        sellerRef,
                        mapOf(
                            "promoCredits" to (freshCredits - creditsToDeduct).coerceAtLeast(0L),
                            "lastSeenAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }.await()
            } else {
                val batch = db.batch()
                batch.set(docRef, payload)
                batch.set(galleryRef, galleryPayload)
                batch.update(
                    sellerRef,
                    mapOf(
                        "lastSeenAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (payOneTime && pendingBoostAmount > 0.0) {
                    val receiptRef = db.collection("users").document(uid).collection("checkouts").document()
                    batch.set(
                        receiptRef,
                        mapOf(
                            "userId" to uid,
                            "itemType" to CheckoutItemType.PROMO_BOOST.name,
                            "itemLabel" to "${promotionTier.label} (${clean.title.take(48)})",
                            "listingId" to docRef.id,
                            "amount" to pendingBoostAmount,
                            "currencyCode" to resolvedCurrency,
                            "formattedTotal" to MarketplaceRegions.formatCurrencyAmount(pendingBoostAmount, resolvedCurrency, resolvedCountryCode),
                            "paymentMethodLabel" to CheckoutReceipt.PENDING_BILLING_LABEL,
                            "status" to "PENDING_PAYMENT_VERIFICATION",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            savePrivateExactLocation(uid, latitude, longitude)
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
            val cleanPhotos = sanitizeImageUrls(photoUrls)
            val cleanCondition = condition.trim().take(40)
                .ifBlank { clean.attributes["condition"].orEmpty().trim().take(40) }
            val cleanQty = availableCount.coerceIn(1, 9999)
            val cleanDims = estimatedDimensions.trim().take(60)
            val cleanGarageTag = garageSaleTag.trim().take(60)
            val cleanGarageWindow = garageSaleWindow.trim().take(60)

            val uid = auth.currentUser?.uid
            val showLastSeen = uid?.let {
                runCatching { db.collection("sellers").document(it).get().await().getBoolean("showLastSeen") }
                    .onFailure { err ->
                        if (err is CancellationException) throw err
                        Log.w("MarketplaceRepository", "Failed to read showLastSeen for listing update", err)
                    }
                    .getOrNull()
            } ?: true

            val updates = mutableMapOf<String, Any>(
                "title" to clean.title,
                "description" to clean.description,
                "category" to category.name,
                "price" to clean.price,
                "priceType" to priceType.name,
                "locationName" to clean.locationName,
                "attributes" to clean.attributes,
                "tags" to clean.tags,
                "photoUrls" to cleanPhotos.take(1),
                "safeZoneName" to safeZoneName.trim().take(120),
                "buyerProtectionEnabled" to buyerProtectionEnabled,
                "seoSlug" to clean.seoSlug,
                "status" to status.name,
                "carryability" to carryability.name,
                "estimatedDimensions" to cleanDims,
                "garageSaleTag" to cleanGarageTag,
                "garageSaleWindow" to cleanGarageWindow,
                "availableCount" to cleanQty,
                "sellerShowLastSeen" to showLastSeen,
                "sellerLastSeenAt" to if (showLastSeen) FieldValue.serverTimestamp() else FieldValue.delete(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            updates["condition"] = if (cleanCondition.isNotEmpty()) cleanCondition else FieldValue.delete()
            if (expiresAt != null) updates["expiresAt"] = expiresAt
            val cleanCountryCode = countryCode.trim().uppercase().take(8)
            val resolvedCountryName = countryName.trim().take(60)
                .ifBlank { MarketplaceRegions.findCountry(cleanCountryCode)?.name.orEmpty() }
            val resolvedCurrency = currencyCode.trim().uppercase().take(8)
                .ifBlank { if (cleanCountryCode.isNotEmpty()) MarketplaceRegions.currencyCodeForCountry(cleanCountryCode) else "" }
            if (resolvedCurrency.isNotEmpty()) updates["currencyCode"] = resolvedCurrency
            if (cleanCountryCode.isNotEmpty()) updates["countryCode"] = cleanCountryCode
            if (resolvedCountryName.isNotEmpty()) updates["countryName"] = resolvedCountryName
            updates["state"] = if (state.isNotBlank()) state.trim().take(80) else FieldValue.delete()
            updates["city"] = if (city.isNotBlank()) city.trim().take(80) else FieldValue.delete()
            updates["locality"] = if (locality.isNotBlank()) locality.trim().take(80) else FieldValue.delete()
            LocationPrivacyHelper.obfuscateToNeighborhood(latitude, longitude, listingId)?.let { (pubLat, pubLon) ->
                updates["latitude"] = pubLat
                updates["longitude"] = pubLon
            }
            val listingRef = db.collection("listings").document(listingId)
            val mediaRef = listingRef.collection("media").document("gallery")
            val batch = db.batch()
            batch.update(listingRef, updates)
            batch.set(
                mediaRef,
                mapOf(
                    "listingId" to listingId,
                    "photoUrls" to cleanPhotos,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun toggleListingStatus(listingId: String, nextStatus: ListingStatus): Result<Unit> {
        val path = "listings/$listingId"
        return try {
            requireUserId()
            require(listingId.isNotBlank()) { "Listing ID required" }
            val listingSnapshot = db.collection("listings").document(listingId).get().await()
            require(listingSnapshot.exists()) { "Listing not found." }
            val currentStatus = listingSnapshot.getString("status") ?: ListingStatus.ACTIVE.name
            require(currentStatus != ListingStatus.SOLD.name) { "Sold listings cannot be reactivated." }
            require(currentStatus != ListingStatus.EXPIRED.name || nextStatus == ListingStatus.SOLD) {
                "Expired listings must be renewed before they can be reactivated."
            }
            require(
                (currentStatus != ListingStatus.RESERVED.name || nextStatus == ListingStatus.ACTIVE) &&
                    (nextStatus != ListingStatus.RESERVED || currentStatus == ListingStatus.ACTIVE.name)
            ) { "This reservation status change is not allowed." }
            val updates = mutableMapOf<String, Any>(
                "status" to nextStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (nextStatus == ListingStatus.SOLD) {
                updates["promoted"] = false
                updates["promotionTier"] = PromotionTier.NONE.name
                updates["premiumPaymentMode"] = PremiumPaymentMode.NONE.name
                updates["oneTimePaidAmount"] = 0.0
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

    override suspend fun setAwayMode(pauseAll: Boolean): Result<Int> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "listings"
        return try {
            val fromStatus = if (pauseAll) ListingStatus.ACTIVE.name else ListingStatus.PAUSED.name
            val toStatus = if (pauseAll) ListingStatus.PAUSED.name else ListingStatus.ACTIVE.name
            val snap = db.collection("listings")
                .whereEqualTo("sellerId", uid)
                .get()
                .await()
            val nowMillis = System.currentTimeMillis()
            val targets = snap.documents.filter { doc ->
                if (doc.getString("status") != fromStatus) {
                    false
                } else {
                    val expiresAt = doc.getTimestamp("expiresAt")
                    expiresAt == null || expiresAt.toDate().time > nowMillis
                }
            }
            for (chunk in targets.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { doc ->
                    batch.update(
                        doc.reference,
                        mapOf(
                            "status" to toStatus,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(targets.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateListingPrice(listingId: String, newPrice: Double): Result<Unit> {
        val path = "listings/$listingId"
        return try {
            requireUserId()
            require(listingId.isNotBlank()) { "Listing ID required" }
            require(newPrice.isFinite() && newPrice >= 0.0) { "Please enter a valid price." }
            val cleanPrice = newPrice.coerceIn(0.0, 10_000_000.0)
            val docRef = db.collection("listings").document(listingId)
            val existingSnap = docRef.get().await()
            val currentStatus = existingSnap.getString("status") ?: ListingStatus.ACTIVE.name
            val expiresAt = existingSnap.getTimestamp("expiresAt")
            require(currentStatus !in listOf(
                ListingStatus.RESERVED.name,
                ListingStatus.SOLD.name,
                ListingStatus.EXPIRED.name
            )) {
                "Reserved, sold or expired listings cannot have their price changed."
            }
            require(
                currentStatus !in listOf(ListingStatus.ACTIVE.name, ListingStatus.PAUSED.name) ||
                    expiresAt == null ||
                    expiresAt.toDate().time > System.currentTimeMillis()
            ) { "This listing has expired. Set a new expiry before changing its price." }
            val oldPrice = existingSnap.getDouble("price")
            val oldPrev = existingSnap.getDouble("previousPrice")
            val updates = mutableMapOf<String, Any>(
                "price" to cleanPrice,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (oldPrice != null && cleanPrice < oldPrice && oldPrice > 0.0) {
                updates["previousPrice"] = oldPrice
            } else if (oldPrice != null && cleanPrice > oldPrice && (oldPrev == null || cleanPrice >= oldPrev)) {
                updates["previousPrice"] = FieldValue.delete()
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateListingQuantity(listingId: String, availableCount: Int): Result<Unit> {
        val path = "listings/$listingId"
        return try {
            requireUserId()
            require(listingId.isNotBlank()) { "Listing ID required" }
            val cleanQty = availableCount.coerceIn(1, 9999)
            val docRef = db.collection("listings").document(listingId)
            val snap = docRef.get().await()
            require(snap.exists()) { "Listing not found." }
            val currentStatus = snap.getString("status") ?: ListingStatus.ACTIVE.name
            require(
                currentStatus !in listOf(
                    ListingStatus.RESERVED.name,
                    ListingStatus.SOLD.name,
                    ListingStatus.EXPIRED.name
                )
            ) {
                "Stock quantity cannot be edited while reserved, sold, or expired."
            }
            val currentExpiresAt = snap.getTimestamp("expiresAt")
            require(currentExpiresAt == null || currentExpiresAt.toDate().time > System.currentTimeMillis()) {
                "This listing has expired. Renew it before editing stock quantity."
            }
            docRef.update(
                mapOf(
                    "availableCount" to cleanQty,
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

    override suspend fun sellOneOrMarkSold(listingId: String): Result<Int> {
        val path = "listings/$listingId"
        return try {
            requireUserId()
            require(listingId.isNotBlank()) { "Listing ID required" }
            val docRef = db.collection("listings").document(listingId)
            val remaining = db.runTransaction { tx ->
                val snap = tx.get(docRef)
                require(snap.exists()) { "Listing not found." }
                val currentStatus = snap.getString("status") ?: ListingStatus.ACTIVE.name
                require(
                    currentStatus != ListingStatus.SOLD.name &&
                        currentStatus != ListingStatus.RESERVED.name &&
                        currentStatus != ListingStatus.EXPIRED.name
                ) {
                    "Expired, reserved, or already sold listings cannot deduct stock."
                }
                val currentExpiresAt = snap.getTimestamp("expiresAt")
                require(currentExpiresAt == null || currentExpiresAt.toDate().time > System.currentTimeMillis()) {
                    "Expired listings must be renewed before deducting stock."
                }
                val currentQty = (snap.getLong("availableCount") ?: 1L).toInt().coerceAtLeast(1)
                if (currentQty > 1) {
                    val nextQty = currentQty - 1
                    tx.update(
                        docRef,
                        mapOf(
                            "availableCount" to nextQty,
                            "status" to currentStatus,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    nextQty
                } else {
                    tx.update(
                        docRef,
                        mapOf(
                            "availableCount" to 0,
                            "status" to ListingStatus.SOLD.name,
                            "promoted" to false,
                            "promotionTier" to PromotionTier.NONE.name,
                            "premiumPaymentMode" to PremiumPaymentMode.NONE.name,
                            "oneTimePaidAmount" to 0.0,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    0
                }
            }.await()
            Result.success(remaining)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun claimBoostGuaranteeRefund(listingId: String): Result<Long> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "listings/$listingId"
        return try {
            require(listingId.isNotBlank()) { "Listing ID required" }
            val listingRef = db.collection("listings").document(listingId)
            val sellerRef = db.collection("sellers").document(uid)
            val refundedCredits = db.runTransaction { tx ->
                val listingSnap = tx.get(listingRef)
                val sellerSnap = tx.get(sellerRef)
                require(listingSnap.exists()) { "Listing not found." }
                require(sellerSnap.exists()) { "Seller profile not found." }
                require(listingSnap.getString("sellerId") == uid) {
                    "Only the listing owner can claim an Inquiry Guarantee credit."
                }
                require(listingSnap.getString("status") != ListingStatus.SOLD.name) {
                    "Sold listings are not eligible for a boost refund."
                }
                val creditsSpent = listingSnap.getLong("boostGuaranteeCredits") ?: 0L
                val alreadyRefunded = listingSnap.getBoolean("boostGuaranteeRefunded") ?: false
                val verifiedInquiries = listingSnap.getLong("verifiedInquiryCount") ?: 0L
                val guaranteeExp = listingSnap.getTimestamp("boostGuaranteeExpiresAt")
                    ?: listingSnap.getTimestamp("expiresAt")
                require(creditsSpent in 1L..2L) { "This listing has no active credit boost guarantee." }
                require(!alreadyRefunded) { "Inquiry Guarantee credit already claimed for this listing." }
                require(verifiedInquiries == 0L) { "Listing already received verified inquiries." }
                require(guaranteeExp != null && guaranteeExp.toDate().time <= System.currentTimeMillis()) {
                    "The 7-day Inquiry Guarantee window is still active."
                }
                val refund = BoostGuaranteePolicy.refundCreditsFor(creditsSpent)
                val currentCredits = (sellerSnap.getLong("promoCredits") ?: 0L).coerceAtLeast(0L)
                tx.update(
                    listingRef,
                    mapOf(
                        "boostGuaranteeRefunded" to true,
                        "promoted" to false,
                        "promotionTier" to PromotionTier.NONE.name,
                        "premiumPaymentMode" to PremiumPaymentMode.NONE.name,
                        "oneTimePaidAmount" to 0.0,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    sellerRef,
                    mapOf(
                        "promoCredits" to (currentCredits + refund).coerceAtMost(1000L),
                        "lastGuaranteeRefundListingId" to listingId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                refund
            }.await()
            Result.success(refundedCredits)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun getListingGalleryPhotos(listingId: String): Result<List<String>> {
        val path = "listings/$listingId/media/gallery"
        return try {
            requireUserId()
            if (listingId.isBlank()) return Result.success(emptyList())
            val snap = db.collection("listings").document(listingId)
                .collection("media").document("gallery")
                .get().await()
            val photos = if (snap.exists()) {
                (snap.get("photoUrls") as? List<*>)
                    ?.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotEmpty() } }
                    .orEmpty()
            } else {
                emptyList()
            }
            Result.success(photos)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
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
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "listings/$listingId"
        return try {
            require(tier != PromotionTier.NONE) { "Select a promotion tier" }
            val listingSnap = db.collection("listings").document(listingId).get().await()
            require(listingSnap.exists()) { "Listing not found." }
            require(listingSnap.getString("sellerId") == uid) {
                "Only the listing owner can promote this listing."
            }
            val listingStatus = listingSnap.getString("status") ?: ListingStatus.ACTIVE.name
            val listingExpiresAt = listingSnap.getTimestamp("expiresAt")
            require(
                listingStatus in listOf(ListingStatus.ACTIVE.name, ListingStatus.PAUSED.name) &&
                    (listingExpiresAt == null || listingExpiresAt.toDate().time > System.currentTimeMillis())
            ) { "Only non-expired active or paused listings can be promoted." }
            val resolvedCountry = countryCode.trim().uppercase().ifBlank {
                sellerProfile.countryCode.ifBlank { MarketplaceRegions.defaultCountryCode() }
            }
            val resolvedCurrency = currencyCode.trim().uppercase().ifBlank { sellerProfile.effectiveCurrencyCode }
            ensureSellerDocExists(uid, sellerProfile.displayName)

            if (payOneTime) {
                val oneTimeAmount = tier.localizedOneTimeAmount(resolvedCurrency, resolvedCountry)
                val receiptRef = db.collection("users").document(uid).collection("checkouts").document()
                receiptRef.set(
                    mapOf(
                        "userId" to uid,
                        "itemType" to CheckoutItemType.PROMO_BOOST.name,
                        "itemLabel" to tier.label,
                        "listingId" to listingId,
                        "amount" to oneTimeAmount,
                        "currencyCode" to resolvedCurrency,
                        "formattedTotal" to MarketplaceRegions.formatCurrencyAmount(oneTimeAmount, resolvedCurrency, resolvedCountry),
                        "paymentMethodLabel" to paymentMethodLabel.trim().take(60).ifBlank { CheckoutReceipt.PENDING_BILLING_LABEL },
                        "status" to "PENDING_PAYMENT_VERIFICATION",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                return Result.success(Unit)
            }

            val listingRef = db.collection("listings").document(listingId)
            val sellerRef = db.collection("sellers").document(uid)
            db.runTransaction { tx ->
                val freshListingSnap = tx.get(listingRef)
                val freshSellerSnap = tx.get(sellerRef)
                require(freshListingSnap.exists()) { "Listing not found." }
                require(freshListingSnap.getString("sellerId") == uid) {
                    "Only the listing owner can promote this listing."
                }
                require(freshSellerSnap.exists()) { "Seller profile not found." }
                val freshStatus = freshListingSnap.getString("status") ?: ListingStatus.ACTIVE.name
                val freshExpiresAt = freshListingSnap.getTimestamp("expiresAt")
                require(
                    freshStatus in listOf(ListingStatus.ACTIVE.name, ListingStatus.PAUSED.name) &&
                        (freshExpiresAt == null || freshExpiresAt.toDate().time > System.currentTimeMillis())
                ) { "Only non-expired active or paused listings can be promoted." }
                val freshCredits = (freshSellerSnap.getLong("promoCredits") ?: 0L).coerceAtLeast(0L)
                require(freshCredits >= tier.creditCost) {
                    "Not enough plan boost credits. Choose Pay One-Time (${tier.localizedOneTimePriceLabel(resolvedCurrency, resolvedCountry)}) or request a plan upgrade."
                }
                tx.update(
                    listingRef,
                    mapOf(
                        "promotionTier" to tier.name,
                        "promoted" to true,
                        "premiumPaymentMode" to PremiumPaymentMode.PLAN_CREDIT.name,
                        "oneTimePaidAmount" to 0.0,
                        "boostGuaranteeCredits" to tier.creditCost,
                        "boostGuaranteeExpiresAt" to BoostGuaranteePolicy.guaranteeExpiryFrom(),
                        "boostGuaranteeRefunded" to false,
                        "sellerLastSeenAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    sellerRef,
                    mapOf(
                        "promoCredits" to (freshCredits - tier.creditCost).coerceAtLeast(0L),
                        "lastSeenAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun markListingSold(listingId: String): Result<Unit> =
        toggleListingStatus(listingId, ListingStatus.SOLD)

    override suspend fun deleteListing(listingId: String): Result<Unit> {
        val path = "listings/$listingId"
        return try {
            val uid = requireUserId()
            val activeStatuses = setOf(
                EscrowStatus.ESCROW_HELD.name,
                EscrowStatus.MEETUP_SCHEDULED.name,
                EscrowStatus.DELIVERED_CONFIRMED.name,
                EscrowStatus.DISPUTED.name
            )
            val ordersSnap = db.collection("orders")
                .whereArrayContains("participantUids", uid)
                .get()
                .await()
            val hasActiveOrder = ordersSnap.documents.any { doc ->
                doc.getString("listingId") == listingId &&
                    doc.getString("status") in activeStatuses
            }
            require(!hasActiveOrder) {
                "Cannot delete listing while a Safe-Meetup order is active or disputed."
            }

            val listingRef = db.collection("listings").document(listingId)
            // Keep gallery cleanup and parent deletion atomic so a failed media delete
            // cannot be silently reported as a successful listing deletion.
            runCatching {
                val commentsSnap = listingRef.collection("comments").get().await()
                commentsSnap.documents.forEach { doc ->
                    runCatching { doc.reference.delete().await() }
                        .onFailure { err ->
                            if (err is CancellationException) throw err
                            Log.w("MarketplaceRepository", "Failed to delete comment ${doc.id} for listing $listingId", err)
                        }
                }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                Log.w("MarketplaceRepository", "Failed to query comments during deleteListing($listingId)", err)
            }
            runCatching {
                db.collection("users").document(uid).collection("saved").document(listingId).delete().await()
            }.onFailure { err ->
                if (err is CancellationException) throw err
                Log.w("MarketplaceRepository", "Failed to remove saved entry during deleteListing($listingId)", err)
            }
            val deleteBatch = db.batch()
            deleteBatch.delete(listingRef.collection("media").document("gallery"))
            deleteBatch.delete(listingRef)
            deleteBatch.commit().await()
            removeCachedListingSnapshot(listingId)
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
        hasBusinessPage: Boolean,
        currencyCode: String,
        countryCode: String,
        paymentMethodLabel: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/checkouts"
        return try {
            ensureSellerDocExists(uid, "Local Neighbor")
            val resolvedCountry = countryCode.trim().uppercase().ifBlank { MarketplaceRegions.defaultCountryCode() }
            val resolvedCurrency = currencyCode.trim().uppercase().ifBlank {
                MarketplaceRegions.currencyCodeForCountry(resolvedCountry)
            }
            val localizedAmount = plan.localizedMonthlyAmount(resolvedCurrency, resolvedCountry)

            if (plan == MonetizationPlan.FREE || localizedAmount <= 0.0) {
                db.collection("sellers").document(uid).update(
                    mapOf(
                        "lastSeenAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                return Result.success(Unit)
            }

            // Paid subscription tiers must be verified server-side before planTier or credits unlock.
            val receiptRef = db.collection("users").document(uid).collection("checkouts").document()
            receiptRef.set(
                mapOf(
                    "userId" to uid,
                    "itemType" to CheckoutItemType.PLAN_UPGRADE.name,
                    "itemLabel" to "${plan.label} Monthly Plan",
                    "amount" to localizedAmount,
                    "currencyCode" to resolvedCurrency,
                    "formattedTotal" to plan.localizedMonthlyLabel(resolvedCurrency, resolvedCountry),
                    "paymentMethodLabel" to paymentMethodLabel.trim().take(60).ifBlank { CheckoutReceipt.PENDING_BILLING_LABEL },
                    "status" to "PENDING_PAYMENT_VERIFICATION",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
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
    ): Result<Unit> {
        val reviewerId = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanOrderId = orderId.trim()
        val path = "sellers/$targetUserId/reviews"
        return try {
            require(targetUserId.isNotBlank() && targetUserId != reviewerId) {
                "You cannot review your own profile."
            }
            require(cleanOrderId.isNotBlank()) {
                "Complete a safe-meetup order before submitting a review."
            }
            val orderSnap = db.collection("orders").document(cleanOrderId).get().await()
            require(orderSnap.exists()) { "Verified order not found." }
            require(orderSnap.getString("status") == EscrowStatus.RELEASED.name) {
                "You can review this member after confirming meetup completion."
            }
            if (reviewRole == ReviewRole.BUYER_REVIEW) {
                require(orderSnap.getString("sellerId") == reviewerId && orderSnap.getString("buyerId") == targetUserId) {
                    "Only the seller of a completed order can review this buyer."
                }
            } else {
                require(orderSnap.getString("buyerId") == reviewerId && orderSnap.getString("sellerId") == targetUserId) {
                    "Only the buyer of a completed order can review this seller."
                }
            }

            val cleanComment = comment.trim().take(400)
            require(cleanComment.length >= 3) { "Review comment must be at least 3 characters." }
            val cleanRating = rating.coerceIn(1, 5)
            val cleanReviewer = reviewerName.trim().take(60).ifBlank { "Verified Neighbor" }
            val cleanListingTitle = listingTitle.trim().take(100)
                .ifBlank { orderSnap.getString("listingTitle").orEmpty().take(100) }
            val cleanReasonTag = ReviewReasonTag.fromRaw(reasonTag)?.name.orEmpty()
            if (sentiment == ReviewSentiment.NEGATIVE) {
                require(cleanReasonTag.isNotEmpty()) { "Select a reason tag when leaving a negative review." }
            }

            val reviewDocId = "${cleanOrderId}_$reviewerId"
            val reviewRef = db.collection("sellers").document(targetUserId)
                .collection("reviews").document(reviewDocId)
            val payload = mutableMapOf<String, Any>(
                "targetUserId" to targetUserId,
                "reviewerId" to reviewerId,
                "reviewerName" to cleanReviewer,
                "orderId" to cleanOrderId,
                "reviewRole" to reviewRole.name,
                "rating" to cleanRating,
                "sentiment" to sentiment.name,
                "comment" to cleanComment,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (cleanListingTitle.isNotEmpty()) {
                payload["listingTitle"] = cleanListingTitle
            }
            if (cleanReasonTag.isNotEmpty()) {
                payload["reasonTag"] = cleanReasonTag
            }
            reviewRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun replyToProfileReview(
        targetUserId: String,
        reviewId: String,
        replyText: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "sellers/$targetUserId/reviews/$reviewId"
        return try {
            require(uid == targetUserId) { "Only the reviewed seller can post a public reply." }
            val cleanReply = replyText.trim().take(300)
            require(cleanReply.length >= 2) { "Reply must be at least 2 characters." }
            val ref = db.collection("sellers").document(targetUserId)
                .collection("reviews").document(reviewId)
            val existing = ref.get().await()
            require(existing.exists()) { "Review not found." }
            require(existing.getString("sellerReply").isNullOrBlank()) {
                "You have already posted a public reply to this review."
            }
            ref.update(
                mapOf(
                    "sellerReply" to cleanReply,
                    "sellerReplyAt" to FieldValue.serverTimestamp()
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

    override suspend fun postListingComment(
        listingId: String,
        authorName: String,
        text: String,
        commentKind: String,
        rating: Int?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("listings").document(listingId).collection("comments").document()
        val path = docRef.path
        return try {
            require(listingId.isNotBlank()) { "Listing ID required" }
            val cleanText = text.trim().take(400)
            require(cleanText.length >= 2) { "Comment must be at least 2 characters." }
            val cleanAuthor = authorName.trim().take(60).ifBlank { "Local Neighbor" }
            val normalizedKind = if (commentKind == "REVIEW") "REVIEW" else "QUESTION"
            if (normalizedKind == "REVIEW") {
                val orderSnap = db.collection("orders").document("${listingId}_$uid").get().await()
                require(
                    orderSnap.exists() &&
                        orderSnap.getString("buyerId") == uid &&
                        orderSnap.getString("status") == EscrowStatus.RELEASED.name
                ) {
                    "Complete a Safe-Meetup order on this item before leaving a verified review."
                }
            }
            val payload = mutableMapOf<String, Any>(
                "listingId" to listingId,
                "authorId" to uid,
                "authorName" to cleanAuthor,
                "text" to cleanText,
                "commentKind" to normalizedKind,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (normalizedKind == "REVIEW" && rating != null && rating in 1..5) {
                payload["rating"] = rating.toLong()
            }
            docRef.set(payload).await()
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
        offerAmount: Double?,
        photoUrl: String
    ): Result<String> {
        val buyerId = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val conversationId = "${listing.id}_$buyerId"
        val convPath = "conversations/$conversationId"
        return try {
            require(listing.sellerId != buyerId) { "Cannot message yourself on your own listing." }
            require(listing.effectiveStatusEnum() == ListingStatus.ACTIVE) {
                "This listing is not accepting new inquiries."
            }
            val cleanText = initialMessage.trim().take(500)
            require(cleanText.isNotEmpty()) { "Message cannot be empty" }
            val cleanBuyerName = buyerName.trim().take(60).ifBlank { "Local Buyer" }
            val participants = listOf(buyerId, listing.sellerId)
            val cleanPhotoUrl = sanitizeImageUrl(photoUrl).takeIf { it.isNotEmpty() }

            val cleanOffer = offerAmount?.takeIf { it >= 0.0 }?.coerceAtMost(10_000_000.0)
            val convRef = db.collection("conversations").document(conversationId)
            val existingConv = convRef.get().await()
            val isNewConversation = !existingConv.exists()

            val messagesRef = convRef.collection("messages")
            val msgRef = if (isNewConversation) {
                messagesRef.document("initial")
            } else {
                messagesRef.document()
            }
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
            if (cleanPhotoUrl != null) {
                msgPayload["photoUrl"] = cleanPhotoUrl
            }

            val batch = db.batch()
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
                    "buyerUnreadCount" to 0L,
                    "sellerUnreadCount" to 1L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanOffer != null) {
                    convPayload["offerAmount"] = cleanOffer
                }
                batch.set(convRef, convPayload)
            } else {
                val convUpdates = mutableMapOf<String, Any>(
                    "lastMessageText" to cleanText,
                    "lastSenderId" to buyerId,
                    "buyerUnreadCount" to 0L,
                    "sellerUnreadCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanOffer != null) {
                    convUpdates["offerAmount"] = cleanOffer
                }
                batch.update(convRef, convUpdates)
            }
            batch.set(msgRef, msgPayload)
            if (isNewConversation && listing.effectiveStatusEnum() == ListingStatus.ACTIVE) {
                // Count a first-time buyer inquiry atomically with the new conversation
                // and its first message. Firestore rules verify the matching conversation
                // is created in this same batch and that this buyer has not started one before.
                batch.update(
                    db.collection("listings").document(listing.id),
                    mapOf(
                        "verifiedInquiryCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()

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
        offerPrice: Double?,
        photoUrl: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "conversations/${conversation.id}/messages"
        return try {
            val cleanText = text.trim().take(500)
            require(cleanText.isNotEmpty()) { "Message cannot be empty" }
            val cleanSender = senderName.trim().take(60).ifBlank { "Member" }
            val cleanOffer = offerPrice?.takeIf { it.isFinite() && it >= 0.0 }?.coerceAtMost(10_000_000.0)
            val cleanPhotoUrl = sanitizeImageUrl(photoUrl).takeIf { it.isNotEmpty() }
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
            if (cleanPhotoUrl != null) {
                msgPayload["photoUrl"] = cleanPhotoUrl
            }

            val convUpdates = mutableMapOf<String, Any>(
                "lastMessageText" to cleanText,
                "lastSenderId" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (uid == conversation.buyerId) {
                convUpdates["buyerUnreadCount"] = 0L
                convUpdates["sellerUnreadCount"] = FieldValue.increment(1L)
            } else {
                convUpdates["sellerUnreadCount"] = 0L
                convUpdates["buyerUnreadCount"] = FieldValue.increment(1L)
            }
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

    override suspend fun markConversationRead(conversation: Conversation): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        if (conversation.unreadCountFor(uid) <= 0) return Result.success(Unit)
        val path = "conversations/${conversation.id}"
        return try {
            val field = if (uid == conversation.buyerId) "buyerUnreadCount" else "sellerUnreadCount"
            db.collection("conversations").document(conversation.id)
                .update(mapOf(field to 0L))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Trust, Safety & Escrow ---

    override suspend fun submitSafetyReport(
        targetType: ReportTargetType,
        targetId: String,
        targetLabel: String,
        reason: ReportReason,
        details: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("reports").document()
        val path = docRef.path
        return try {
            require(targetId.isNotBlank()) { "Target ID required" }
            val cleanDetails = details.trim().take(500)
            require(cleanDetails.length >= 5) { "Please provide at least 5 characters of details." }
            val payload = mapOf(
                "reporterId" to uid,
                "targetType" to targetType.name,
                "targetId" to targetId.trim().take(120),
                "targetLabel" to targetLabel.trim().take(120),
                "reason" to reason.name,
                "details" to cleanDetails,
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun blockUser(
        blockedUserId: String,
        blockedName: String,
        reason: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/blocked/$blockedUserId"
        return try {
            require(blockedUserId.isNotBlank() && blockedUserId != uid) { "Cannot block your own account." }
            val payload = mapOf(
                "userId" to uid,
                "blockedUserId" to blockedUserId,
                "blockedName" to blockedName.trim().take(60).ifBlank { "User" },
                "reason" to reason.trim().take(200),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("blocked").document(blockedUserId)
                .set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun unblockUser(blockedUserId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/blocked/$blockedUserId"
        return try {
            db.collection("users").document(uid).collection("blocked").document(blockedUserId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun createEscrowOrder(
        listing: Listing,
        buyerName: String,
        safeZoneName: String
    ): Result<String> {
        val buyerId = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val orderId = "${listing.id}_$buyerId"
        val path = "orders/$orderId"
        return try {
            require(listing.sellerId != buyerId) { "Sellers cannot start buyer protection on their own listing." }
            val cleanBuyerName = buyerName.trim().take(60).ifBlank { "Local Buyer" }
            val fallbackZone = safeZoneName.trim().take(120)
                .ifBlank { listing.safeZoneName.ifBlank { listing.formattedLocation } }
                .take(120)
                .ifBlank { "Public Safe Zone" }
            val listingRef = db.collection("listings").document(listing.id)
            val orderRef = db.collection("orders").document(orderId)
            val pinRef = db.collection("users").document(buyerId).collection("privatePins").document(orderId)

            db.runTransaction { tx ->
                val listingSnap = tx.get(listingRef)
                require(listingSnap.exists()) { "Listing no longer exists." }
                val currentStatus = listingSnap.getString("status") ?: ListingStatus.ACTIVE.name
                require(currentStatus == ListingStatus.ACTIVE.name) {
                    "This listing is already reserved or sold."
                }
                val currentExpiresAt = listingSnap.getTimestamp("expiresAt")
                require(currentExpiresAt == null || currentExpiresAt.toDate().time > System.currentTimeMillis()) {
                    "This listing has expired and is no longer accepting new reservations."
                }
                val buyerProtection = listingSnap.getBoolean("buyerProtectionEnabled") ?: true
                require(buyerProtection) {
                    "Safe-Meetup Order Tracker is disabled by the seller for this listing."
                }
                val serverSellerId = listingSnap.getString("sellerId") ?: listing.sellerId
                require(serverSellerId != buyerId) {
                    "Sellers cannot start buyer protection on their own listing."
                }

                val orderSnap = tx.get(orderRef)
                val existingOrderStatus = if (orderSnap.exists()) orderSnap.getString("status") else null
                if (orderSnap.exists() && existingOrderStatus != EscrowStatus.CANCELLED.name) {
                    error("You already have an active meetup order for this listing.")
                }

                val serverPrice = (listingSnap.getDouble("price") ?: listing.price).coerceAtLeast(0.0)
                val serverCurrency = listingSnap.getString("currencyCode")?.takeIf { it.isNotBlank() }
                    ?: listing.effectiveCurrencyCode
                val serverCountryCode = listingSnap.getString("countryCode")?.takeIf { it.isNotBlank() }
                    ?: listing.countryCode
                val serverTitle = listingSnap.getString("title")?.takeIf { it.isNotBlank() }
                    ?: listing.title
                val serverSellerName = listingSnap.getString("sellerName")?.takeIf { it.isNotBlank() }
                    ?: listing.sellerName
                val resolvedZone = safeZoneName.trim().take(120)
                    .ifBlank { listingSnap.getString("safeZoneName")?.takeIf { it.isNotBlank() } ?: fallbackZone }
                    .take(120)
                    .ifBlank { "Public Safe Zone" }
                val formattedAmount = MarketplaceRegions
                    .formatCurrencyAmount(serverPrice, serverCurrency, serverCountryCode)
                    .take(40)
                val generatedPin = String.format(
                    java.util.Locale.US,
                    "%04d",
                    java.security.SecureRandom().nextInt(10000)
                )

                tx.set(
                    pinRef,
                    mapOf(
                        "buyerId" to buyerId,
                        "orderId" to orderId,
                        "pin" to generatedPin,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (orderSnap.exists()) {
                    tx.update(
                        orderRef,
                        mapOf(
                            "listingTitle" to serverTitle.take(100),
                            "buyerName" to cleanBuyerName,
                            "sellerName" to serverSellerName.trim().take(60).ifBlank { "Local Seller" },
                            "amount" to serverPrice,
                            "formattedAmount" to formattedAmount,
                            "safeZoneName" to resolvedZone,
                            "handoffPin" to FieldValue.delete(),
                            "handoffPinRequired" to true,
                            "status" to EscrowStatus.ESCROW_HELD.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        orderRef,
                        mapOf(
                            "listingId" to listing.id,
                            "listingTitle" to serverTitle.take(100),
                            "buyerId" to buyerId,
                            "buyerName" to cleanBuyerName,
                            "sellerId" to serverSellerId,
                            "sellerName" to serverSellerName.trim().take(60).ifBlank { "Local Seller" },
                            "participantUids" to listOf(buyerId, serverSellerId),
                            "amount" to serverPrice,
                            "currencyCode" to serverCurrency,
                            "formattedAmount" to formattedAmount,
                            "safeZoneName" to resolvedZone,
                            "handoffPinRequired" to true,
                            "status" to EscrowStatus.ESCROW_HELD.name,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                val availableQty = (listingSnap.getLong("availableCount") ?: 1L).toInt().coerceAtLeast(1)
                if (availableQty <= 1) {
                    tx.update(
                        listingRef,
                        mapOf(
                            "status" to ListingStatus.RESERVED.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(orderId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun advanceEscrowOrder(
        order: EscrowOrder,
        nextStatus: EscrowStatus,
        safeZoneName: String?,
        enteredPin: String?,
        disputeReason: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "orders/${order.id}"
        return try {
            val orderRef = db.collection("orders").document(order.id)
            val listingRef = db.collection("listings").document(order.listingId)
            db.runTransaction { tx ->
                val orderSnap = tx.get(orderRef)
                require(orderSnap.exists()) { "Meetup order not found." }
                val listingSnap = tx.get(listingRef)

                val buyerId = orderSnap.getString("buyerId").orEmpty()
                val sellerId = orderSnap.getString("sellerId").orEmpty()
                val participants = (orderSnap.get("participantUids") as? List<*>)
                    ?.mapNotNull { it as? String }
                    .orEmpty()
                require(uid in participants) { "Only order participants can update meetup status." }

                val currentStatus = com.example.model.safeEnum(
                    orderSnap.getString("status"),
                    EscrowStatus.ESCROW_HELD
                )
                var verifiedPinToSend: String? = null
                when (nextStatus) {
                    EscrowStatus.RELEASED -> {
                        require(uid == buyerId) { "Only the buyer can mark a meetup order complete." }
                        require(currentStatus == EscrowStatus.DELIVERED_CONFIRMED) {
                            "Seller must confirm item handover before the buyer marks the meetup complete."
                        }
                    }
                    EscrowStatus.DELIVERED_CONFIRMED -> {
                        require(uid == sellerId) { "Only the seller can mark handover complete." }
                        require(currentStatus in listOf(EscrowStatus.ESCROW_HELD, EscrowStatus.MEETUP_SCHEDULED)) {
                            "Invalid transition to handover confirmation."
                        }
                        val pinRequired = orderSnap.getBoolean("handoffPinRequired") ?: false
                        val legacyPin = orderSnap.getString("handoffPin").orEmpty().trim()
                        if (pinRequired || legacyPin.isNotEmpty()) {
                            val cleanPin = enteredPin?.trim().orEmpty()
                            require(cleanPin.matches(Regex("^[0-9]{4,6}$"))) {
                                "Enter the buyer's 4-digit Handoff PIN to confirm physical handover."
                            }
                            if (legacyPin.isNotEmpty()) {
                                require(cleanPin == legacyPin) {
                                    "Enter the buyer's 4-digit Handoff PIN to confirm physical handover."
                                }
                            }
                            verifiedPinToSend = cleanPin
                        }
                    }
                    EscrowStatus.MEETUP_SCHEDULED -> {
                        require(currentStatus in listOf(EscrowStatus.ESCROW_HELD, EscrowStatus.MEETUP_SCHEDULED)) {
                            "Meetup can only be scheduled from a reserved order."
                        }
                    }
                    EscrowStatus.CANCELLED -> {
                        require(currentStatus in listOf(EscrowStatus.ESCROW_HELD, EscrowStatus.MEETUP_SCHEDULED)) {
                            "Only open reserved/scheduled orders can be cancelled directly."
                        }
                    }
                    EscrowStatus.DISPUTED -> {
                        require(currentStatus in listOf(EscrowStatus.ESCROW_HELD, EscrowStatus.MEETUP_SCHEDULED, EscrowStatus.DELIVERED_CONFIRMED)) {
                            "Order is already finalized."
                        }
                    }
                    EscrowStatus.ESCROW_HELD -> Unit
                }

                val orderUpdates = mutableMapOf<String, Any>(
                    "status" to nextStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!safeZoneName.isNullOrBlank()) {
                    orderUpdates["safeZoneName"] = safeZoneName.trim().take(120)
                }
                if (!verifiedPinToSend.isNullOrBlank()) {
                    orderUpdates["verifiedHandoffPin"] = verifiedPinToSend
                }
                val cleanDisputeReason = disputeReason.trim().take(300)
                if (nextStatus == EscrowStatus.DISPUTED && cleanDisputeReason.isNotEmpty()) {
                    orderUpdates["disputeReason"] = cleanDisputeReason
                }
                tx.update(orderRef, orderUpdates)

                if (listingSnap.exists()) {
                    val listingStatus = listingSnap.getString("status")
                    val currentQty = (listingSnap.getLong("availableCount") ?: 1L).toInt().coerceAtLeast(1)
                    if (nextStatus == EscrowStatus.MEETUP_SCHEDULED &&
                        listingStatus == ListingStatus.ACTIVE.name &&
                        currentQty <= 1
                    ) {
                        tx.update(
                            listingRef,
                            mapOf(
                                "status" to ListingStatus.RESERVED.name,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else if (nextStatus == EscrowStatus.RELEASED &&
                        listingStatus in listOf(ListingStatus.ACTIVE.name, ListingStatus.RESERVED.name)
                    ) {
                        if (currentQty > 1) {
                            tx.update(
                                listingRef,
                                mapOf(
                                    "availableCount" to (currentQty - 1),
                                    "status" to ListingStatus.ACTIVE.name,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        } else {
                            tx.update(
                                listingRef,
                                mapOf(
                                    "availableCount" to 0,
                                    "status" to ListingStatus.SOLD.name,
                                    "promoted" to false,
                                    "promotionTier" to PromotionTier.NONE.name,
                                    "premiumPaymentMode" to PremiumPaymentMode.NONE.name,
                                    "oneTimePaidAmount" to 0.0,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    } else if (nextStatus == EscrowStatus.CANCELLED &&
                        listingStatus == ListingStatus.RESERVED.name
                    ) {
                        tx.update(
                            listingRef,
                            mapOf(
                                "status" to ListingStatus.ACTIVE.name,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (nextStatus == EscrowStatus.DELIVERED_CONFIRMED &&
                !enteredPin.isNullOrBlank() &&
                e is FirebaseFirestoreException &&
                e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
            ) {
                return Result.failure(
                    IllegalArgumentException("Could not verify Handoff PIN. Ask the buyer to confirm their 4-digit PIN and try again.")
                )
            }
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun resolveDisputedOrder(
        order: EscrowOrder,
        nextStatus: EscrowStatus,
        resolutionNote: String
    ): Result<Unit> {
        requireUserId()
        val path = "orders/${order.id}"
        return try {
            require(nextStatus == EscrowStatus.RELEASED || nextStatus == EscrowStatus.CANCELLED) {
                "Disputed orders can only be resolved to Completed or Cancelled."
            }
            val cleanNote = resolutionNote.trim().take(400)
            val orderRef = db.collection("orders").document(order.id)
            val listingRef = db.collection("listings").document(order.listingId)
            db.runTransaction { tx ->
                val orderSnap = tx.get(orderRef)
                require(orderSnap.exists()) { "Disputed order not found." }
                require(orderSnap.getString("status") == EscrowStatus.DISPUTED.name) {
                    "Order is no longer disputed."
                }
                val listingSnap = tx.get(listingRef)
                val orderUpdates = mutableMapOf<String, Any>(
                    "status" to nextStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanNote.isNotEmpty()) {
                    orderUpdates["disputeResolutionNote"] = cleanNote
                }
                tx.update(orderRef, orderUpdates)
                if (listingSnap.exists()) {
                    val listingStatus = listingSnap.getString("status")
                    val currentQty = (listingSnap.getLong("availableCount") ?: 1L).toInt().coerceAtLeast(1)
                    if (nextStatus == EscrowStatus.RELEASED &&
                        listingStatus in listOf(ListingStatus.ACTIVE.name, ListingStatus.RESERVED.name)
                    ) {
                        if (currentQty > 1) {
                            tx.update(
                                listingRef,
                                mapOf(
                                    "availableCount" to (currentQty - 1),
                                    "status" to ListingStatus.ACTIVE.name,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        } else {
                            tx.update(
                                listingRef,
                                mapOf(
                                    "availableCount" to 0,
                                    "status" to ListingStatus.SOLD.name,
                                    "promoted" to false,
                                    "promotionTier" to PromotionTier.NONE.name,
                                    "premiumPaymentMode" to PremiumPaymentMode.NONE.name,
                                    "oneTimePaidAmount" to 0.0,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    } else if (nextStatus == EscrowStatus.CANCELLED &&
                        listingStatus == ListingStatus.RESERVED.name
                    ) {
                        tx.update(
                            listingRef,
                            mapOf(
                                "status" to ListingStatus.ACTIVE.name,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Authorized Moderator Actions ---

    override suspend fun reviewSafetyReport(
        reportId: String,
        nextStatus: String,
        resolutionNote: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "reports/$reportId"
        return try {
            require(nextStatus in listOf("UNDER_REVIEW", "RESOLVED", "DISMISSED")) {
                "Invalid report moderation status."
            }
            db.collection("reports").document(reportId).update(
                mapOf(
                    "status" to nextStatus,
                    "reviewedBy" to uid,
                    "resolutionNote" to resolutionNote.trim().take(400),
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

    override suspend fun moderateListingStatus(
        listingId: String,
        nextStatus: ListingStatus,
        reportId: String?,
        resolutionNote: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "listings/$listingId"
        return try {
            require(listingId.isNotBlank()) { "Listing ID required" }
            val listingRef = db.collection("listings").document(listingId)
            val updates = mutableMapOf<String, Any>(
                "status" to nextStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (nextStatus != ListingStatus.ACTIVE && nextStatus != ListingStatus.RESERVED) {
                updates["promoted"] = false
                updates["promotionTier"] = PromotionTier.NONE.name
                updates["premiumPaymentMode"] = PremiumPaymentMode.NONE.name
                updates["oneTimePaidAmount"] = 0.0
            }
            val batch = db.batch()
            batch.update(listingRef, updates)
            if (!reportId.isNullOrBlank()) {
                batch.update(
                    db.collection("reports").document(reportId),
                    mapOf(
                        "status" to "RESOLVED",
                        "reviewedBy" to uid,
                        "resolutionNote" to resolutionNote.trim().take(400)
                            .ifBlank { "Listing status updated to ${nextStatus.label} by moderator." },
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

    override suspend fun reviewVerificationRequest(
        request: VerificationRequest,
        approve: Boolean,
        decisionNote: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "verificationRequests/${request.id}"
        return try {
            val nextStatus = if (approve) "APPROVED" else "REJECTED"
            val sellerRef = db.collection("sellers").document(request.userId)
            val bizRef = db.collection("businesses").document(request.userId)
            val sellerSnap = sellerRef.get().await()
            val bizSnap = bizRef.get().await()

            val batch = db.batch()
            batch.update(
                db.collection("verificationRequests").document(request.id),
                mapOf(
                    "status" to nextStatus,
                    "reviewedBy" to uid,
                    "decisionNote" to decisionNote.trim().take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (approve && sellerSnap.exists()) {
                val methodLabel = when (request.requestedMethod) {
                    VerificationMethodOption.STUDENT_EMAIL.name -> "Verified Student Email"
                    VerificationMethodOption.BUSINESS_REGISTRY.name -> "Verified Business Registry"
                    VerificationMethodOption.COMMUNITY_VOUCH.name -> "Local Partner Audit"
                    else -> "Moderator ID Check"
                }
                batch.update(
                    sellerRef,
                    mapOf(
                        "verified" to true,
                        "verificationMethod" to methodLabel,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (bizSnap.exists()) {
                    batch.update(
                        bizRef,
                        mapOf(
                            "verified" to true,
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
                val countryCode: String,
                val state: String,
                val city: String,
                val locality: String,
                val safeZoneName: String,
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
                    MarketplaceCategories.applyToAttributes(
                        mapOf("condition" to "Like New", "brand" to "Berliner Holzwerk", "delivery" to "Both"),
                        CategorySelection("Home & Personal Items", "Furniture & Decoration", "Dining Tables & Chairs")
                    ),
                    listOf("oak", "workbench", "berlin", "furniture"),
                    "DE", "Berlin", "Berlin", "Kreuzberg", "Alexanderplatz Police Post", 52.4986, 13.4034
                ),
                SeedSpec(
                    "Brompton C Line Folding Bike · Shoreditch",
                    "Serviced 6-speed folding commuter bicycle in Racing Green with Brooks saddle and dynamo lights.",
                    ListingCategory.VEHICLES,
                    880.0,
                    PriceType.NEGOTIABLE,
                    MarketplaceCategories.applyToAttributes(
                        mapOf("fuelType" to "Manual Bike", "year" to "2023", "mileage" to "190 mi"),
                        CategorySelection("Leisure / Sports / Hobbies", "Sports & Outdoors", "Cycling")
                    ),
                    listOf("brompton", "london", "commuter"),
                    "GB", "England", "London", "Shoreditch", "King's Cross St Pancras Atrium", 51.5246, -0.0780
                ),
                SeedSpec(
                    "Inverter Aircond Chemical Wash · SS2 PJ",
                    "Full dismantle chemical wash and diagnostics for 1.0–2.5HP split units across Petaling Jaya & KL.",
                    ListingCategory.SERVICES,
                    120.0,
                    PriceType.FIXED,
                    MarketplaceCategories.applyToAttributes(
                        mapOf("pricingModel" to "Fixed Quote", "availability" to "Flexible", "experience" to "10+ yrs Klang Valley"),
                        CategorySelection("Jobs & Services", "Services", "Air Conditioning")
                    ),
                    listOf("aircond", "pj", "malaysia"),
                    "MY", "Selangor", "Petaling Jaya", "SS2", "KL Sentral Transit Concourse", 3.1173, 101.6227
                ),
                SeedSpec(
                    "Nordic Birch Sit-Stand Desk · Södermalm",
                    "Scandinavian birch desktop with quiet dual-motor Swedish frame ready for pickup in Stockholm.",
                    ListingCategory.PRODUCTS,
                    3400.0,
                    PriceType.NEGOTIABLE,
                    MarketplaceCategories.applyToAttributes(
                        mapOf("condition" to "Like New", "brand" to "Nordic Craft", "delivery" to "Local Pickup"),
                        CategorySelection("Home & Personal Items", "Furniture & Decoration", "Dining Tables & Chairs")
                    ),
                    listOf("stockholm", "birch", "desk"),
                    "SE", "Stockholm County", "Stockholm", "Södermalm", "Stockholm Central Station Safe Point", 59.3171, 18.0686
                ),
                SeedSpec(
                    "Certified EV Wallbox Install · Grünerløkka",
                    "DSB-certified home EV charger installation and load balancing in Oslo and nearby municipalities.",
                    ListingCategory.SERVICES,
                    950.0,
                    PriceType.HOURLY,
                    MarketplaceCategories.applyToAttributes(
                        mapOf("pricingModel" to "Hourly", "availability" to "Weekdays", "experience" to "12 yrs certified"),
                        CategorySelection("Jobs & Services", "Services", "Electrical & Plumbing / Repair")
                    ),
                    listOf("ev-charger", "oslo", "norway"),
                    "NO", "Oslo", "Oslo", "Grünerløkka", "Oslo Sentralstasjon Hall", 59.9225, 10.7586
                ),
                SeedSpec(
                    "Finnish Birch Lounge Chair · Kallio",
                    "Classic bent-birch lounge armchair with linen webbing in Helsinki.",
                    ListingCategory.PRODUCTS,
                    390.0,
                    PriceType.FIXED,
                    MarketplaceCategories.applyToAttributes(
                        mapOf("condition" to "Like New", "brand" to "Finnish Birch", "delivery" to "Both"),
                        CategorySelection("Home & Personal Items", "Furniture & Decoration", "Sofas & Living Room")
                    ),
                    listOf("helsinki", "finland", "chair"),
                    "FI", "Uusimaa", "Helsinki", "Kallio", "Helsinki Central Library Oodi", 60.1841, 24.9503
                )
            )

            val batch = db.batch()
            for (spec in specs) {
                val docRef = db.collection("listings").document()
                val country = MarketplaceRegions.findCountry(spec.countryCode)
                val currency = country?.currencyCode ?: "EUR"
                val obfuscated = LocationPrivacyHelper.obfuscateToNeighborhood(spec.lat, spec.lon)
                // Server-locked sellerVerified, ratings & paid boosts
                val payload = mutableMapOf<String, Any>(
                    "sellerId" to uid,
                    "sellerName" to identity.sellerName,
                    "sellerAccountType" to identity.sellerAccountType,
                    "title" to spec.title,
                    "description" to spec.desc,
                    "category" to spec.cat.name,
                    "price" to spec.price,
                    "priceType" to spec.priceType.name,
                    "currencyCode" to currency,
                    "locationName" to "${spec.locality}, ${spec.city}",
                    "countryCode" to spec.countryCode,
                    "countryName" to (country?.name ?: spec.countryCode),
                    "state" to spec.state,
                    "city" to spec.city,
                    "locality" to spec.locality,
                    "attributes" to spec.attrs,
                    "tags" to spec.tags,
                    "photoUrls" to emptyList<String>(),
                    "safeZoneName" to spec.safeZoneName,
                    "buyerProtectionEnabled" to true,
                    "seoSlug" to toSeoSlug(spec.title),
                    "promotionTier" to PromotionTier.NONE.name,
                    "promoted" to false,
                    "premiumPaymentMode" to PremiumPaymentMode.NONE.name,
                    "oneTimePaidAmount" to 0.0,
                    "status" to ListingStatus.ACTIVE.name,
                    "inquiriesCount" to 0L,
                    "verifiedInquiryCount" to 0L,
                    "sellerVerified" to false,
                    "sellerRating" to 0.0,
                    "sellerReviewCount" to 0L,
                    "sellerLastSeenAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (obfuscated != null) {
                    payload["latitude"] = obfuscated.first
                    payload["longitude"] = obfuscated.second
                }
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

    override suspend fun deleteMyAccount(): Result<Unit> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = currentUser.uid
        val path = "sellers/$uid"
        return try {
            val mediaRefs = mutableListOf<com.google.firebase.firestore.DocumentReference>()
            val otherRefs = mutableListOf<com.google.firebase.firestore.DocumentReference>()

            val ownListings = db.collection("listings").whereEqualTo("sellerId", uid).get().await()
            val hasReservedListing = ownListings.documents.any {
                it.getString("status") == ListingStatus.RESERVED.name
            }
            if (hasReservedListing) {
                return Result.failure(
                    IllegalStateException("Please complete or release active reserved listings before deleting your account.")
                )
            }
            val ordersSnap = db.collection("orders")
                .whereArrayContains("participantUids", uid)
                .get()
                .await()
            val activeOrderStatuses = setOf(
                EscrowStatus.ESCROW_HELD.name,
                EscrowStatus.MEETUP_SCHEDULED.name,
                EscrowStatus.DELIVERED_CONFIRMED.name,
                EscrowStatus.DISPUTED.name
            )
            if (ordersSnap.documents.any { it.getString("status") in activeOrderStatuses }) {
                return Result.failure(
                    IllegalStateException("Please complete, cancel, or resolve active meetup orders before deleting your account.")
                )
            }
            for (doc in ownListings.documents) {
                val galleryRef = doc.reference.collection("media").document("gallery")
                val hasGallery = runCatching { galleryRef.get().await().exists() }
                    .onFailure { err ->
                        if (err is CancellationException) throw err
                        Log.w("MarketplaceRepository", "Failed to check gallery doc for listing ${doc.id} during account deletion", err)
                    }
                    .getOrDefault(false)
                if (hasGallery) {
                    mediaRefs += galleryRef
                }
                runCatching {
                    doc.reference.collection("comments").get().await().documents.forEach { cDoc ->
                        if (cDoc.getString("authorId") == uid) {
                            mediaRefs += cDoc.reference
                        }
                    }
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    Log.w("MarketplaceRepository", "Failed to scan listing comments for ${doc.id} during account deletion", err)
                }
                otherRefs += doc.reference
            }

            // Best-effort cleanup of user-authored comments & reviews across other docs
            runCatching {
                db.collectionGroup("comments").whereEqualTo("authorId", uid).get().await()
                    .documents.forEach { otherRefs += it.reference }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                Log.w("MarketplaceRepository", "Failed to clean up authored comments during account deletion", err)
            }
            runCatching {
                db.collectionGroup("reviews").whereEqualTo("reviewerId", uid).get().await()
                    .documents.forEach { otherRefs += it.reference }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                Log.w("MarketplaceRepository", "Failed to clean up authored reviews during account deletion", err)
            }

            listOf("saved", "blocked", "private", "privatePins").forEach { subCol ->
                val snap = db.collection("users").document(uid).collection(subCol).get().await()
                snap.documents.forEach { otherRefs += it.reference }
            }
            // Only pending checkout intents are user-deletable; settled billing records remain immutable.
            val checkoutsSnap = db.collection("users").document(uid).collection("checkouts").get().await()
            checkoutsSnap.documents.forEach { checkoutDoc ->
                if (checkoutDoc.getString("status") == "PENDING_PAYMENT_VERIFICATION") {
                    otherRefs += checkoutDoc.reference
                }
            }

            // Clean up advertiser-deletable draft/rejected ad requests (rules restrict live/paid records).
            runCatching {
                db.collection("adCampaigns").whereEqualTo("advertiserId", uid).get().await()
                    .documents.forEach { adDoc ->
                        if (adDoc.getString("status") in listOf(AdCampaignStatus.SUBMITTED.name, AdCampaignStatus.REJECTED.name)) {
                            otherRefs += adDoc.reference
                        }
                    }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                Log.w("MarketplaceRepository", "Failed to clean up draft/rejected ad campaigns during account deletion", err)
            }

            val bizRef = db.collection("businesses").document(uid)
            if (bizRef.get().await().exists()) {
                otherRefs += bizRef
            }
            val sellerRef = db.collection("sellers").document(uid)
            if (sellerRef.get().await().exists()) {
                otherRefs += sellerRef
            }

            val distinctMediaRefs = mediaRefs.distinctBy { it.path }
            val mediaPaths = distinctMediaRefs.mapTo(HashSet()) { it.path }
            for (chunk in distinctMediaRefs.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
            val remainingOtherRefs = otherRefs.distinctBy { it.path }.filterNot { it.path in mediaPaths }
            for (chunk in remainingOtherRefs.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }

            currentUser.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}

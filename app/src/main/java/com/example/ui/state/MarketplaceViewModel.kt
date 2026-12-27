package com.example.ui.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GuestToCloudMigrator
import com.example.data.MarketplaceDataSource
import com.example.data.local.EuConsentPrefs
import com.example.data.local.ListingDraft
import com.example.data.local.UserPreferencesStore
import com.example.location.DetectedCountryResult
import com.example.model.ComplianceJurisdiction
import com.example.model.EuComplianceContent
import org.json.JSONArray
import org.json.JSONObject
import com.example.model.AccountType
import com.example.model.AdCampaignDraft
import com.example.model.AdvertisingCampaign
import com.example.model.BlockedUser
import com.example.model.BoostGuaranteePolicy
import com.example.model.BusinessPage
import com.example.model.BusinessRegistrationDetails
import com.example.model.CardDensity
import com.example.model.CarryabilityTier
import com.example.model.CategorySelection
import com.example.model.ChatMessage
import com.example.model.CheckoutReceipt
import com.example.model.ComparablePriceCalculator
import com.example.model.ComparablePriceGuidance
import com.example.model.Conversation
import com.example.model.DiscoverLayoutMode
import com.example.model.DistanceUnit
import com.example.model.EscrowOrder
import com.example.model.EscrowStatus
import com.example.model.ExchangeMode
import com.example.model.GuestSyncSummary
import com.example.model.HomeCategoryShortcut
import com.example.model.InAppNotificationBuilder
import com.example.model.InAppNotificationItem
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.model.ListingComment
import com.example.model.ListingStatus
import com.example.model.MarketplaceCategories
import com.example.model.MarketplaceRegions
import com.example.model.MonetizationPlan
import com.example.model.NotificationPrefs
import com.example.model.PremiumPaymentMode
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
import com.example.model.haversineDistanceKm
import com.example.ui.theme.ThemeMode
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import java.util.Date
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class SortOption(val label: String) {
    FEATURED_FIRST("Featured & Newest"),
    NEWEST("Newest First"),
    NEAREST_GPS("Nearest (GPS)"),
    PRICE_LOW("Price: Low to High"),
    PRICE_HIGH("Price: High to Low")
}

enum class PostedWithin(val label: String, val maxAgeMillis: Long?) {
    ANY("Any Time", null),
    LAST_24H("Last 24h", 86_400_000L),
    LAST_7D("Last 7d", 7L * 86_400_000L),
    LAST_30D("Last 30d", 30L * 86_400_000L)
}

data class DiscoverFilterState(
    val query: String = "",
    val selectedCategory: ListingCategory? = null,
    val selectedCategoryL1: String? = null,
    val selectedCategoryL2: String? = null,
    val selectedCategoryL3: String? = null,
    val selectedCategoryL4: String? = null,
    val attributeFilters: Map<String, String> = emptyMap(),
    val minPrice: Double? = null,
    val maxPrice: Double? = null,
    val conditionFilter: String? = null,
    val postedWithin: PostedWithin = PostedWithin.ANY,
    val onlyBusinessSellers: Boolean = false,
    val onlySaved: Boolean = false,
    val carryabilityFilter: CarryabilityTier? = null,
    val onlyGarageSale: Boolean = false,
    val garageSaleTagFilter: String? = null,
    val onlyWanted: Boolean = false,
    val exchangeModeFilter: ExchangeMode? = null,
    val campusFilter: String? = null,
    val sortOption: SortOption = SortOption.FEATURED_FIRST,
    val userLatitude: Double? = null,
    val userLongitude: Double? = null,
    val gpsLocationLabel: String? = null,
    val maxDistanceKm: Double? = null,
    val selectedCountryCode: String? = null,
    val selectedState: String? = null,
    val selectedCity: String? = null,
    val selectedLocality: String? = null
) {
    val hasLocationFilter: Boolean
        get() = !selectedCountryCode.isNullOrBlank() ||
            !selectedState.isNullOrBlank() ||
            !selectedCity.isNullOrBlank() ||
            !selectedLocality.isNullOrBlank()

    val hasCategoryHierarchyFilter: Boolean
        get() = !selectedCategoryL1.isNullOrBlank() ||
            !selectedCategoryL2.isNullOrBlank() ||
            !selectedCategoryL3.isNullOrBlank() ||
            !selectedCategoryL4.isNullOrBlank()
}

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class MarketplaceViewModel(
    private val repository: MarketplaceDataSource,
    val currentUserId: String,
    private val currentUserDisplayName: String,
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val guestMigrator: GuestToCloudMigrator? = null,
    private val preferencesStore: UserPreferencesStore? = null,
    private val searchDebounceMs: Long = 200L,
    private val publicAdvertisingRepository: MarketplaceDataSource? = null,
    private val deviceCountryDetector: (suspend () -> DetectedCountryResult?)? = null
) : ViewModel() {

    private companion object {
        const val TAG = "MarketplaceVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
        const val INITIAL_PAGE_LIMIT = 25
        const val PAGE_INCREMENT = 25
        const val MAX_PAGE_LIMIT = 200
    }

    private fun Throwable.unwrapFirestoreOrRethrow(): Throwable {
        val firestoreError = generateSequence(this) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && this is CancellationException) throw this
        return firestoreError ?: this
    }

    private fun <T> Flow<T>.asUiState(errorMessage: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val rootError = error.unwrapFirestoreOrRethrow()
                Log.w(TAG, errorMessage, rootError)
                emit(UiState.Error(rootError.message ?: errorMessage))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val myListingsState: StateFlow<UiState<List<Listing>>> =
        repository.observeMyListings(currentUserId).asUiState("Failed to load your listings")

    private val _cursorExtraListings = MutableStateFlow<List<Listing>>(emptyList())
    private val _nextCursor = MutableStateFlow<String?>(null)
    private val _cursorHasMore = MutableStateFlow<Boolean?>(null)
    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()

    private fun syncCursorExtraListing(listingId: String, transform: (Listing) -> Listing?) {
        _cursorExtraListings.update { list ->
            if (list.isEmpty()) return@update list
            list.mapNotNull { item ->
                if (item.id == listingId) transform(item) else item
            }
        }
    }

    fun clearPaginationCache() {
        _cursorExtraListings.value = emptyList()
        _nextCursor.value = null
        _cursorHasMore.value = null
    }

    private val liveFirstPageState: StateFlow<UiState<List<Listing>>> =
        repository.observeActiveListingsPaged(INITIAL_PAGE_LIMIT + 1)
            .asUiState("Failed to load marketplace listings")

    val activeListingsState: StateFlow<UiState<List<Listing>>> =
        combine(liveFirstPageState, _cursorExtraListings, myListingsState) { liveUi, extra, myUi ->
            when (liveUi) {
                is UiState.Loading -> UiState.Loading
                is UiState.Error -> liveUi
                is UiState.Success -> {
                    val firstPage = liveUi.data.take(INITIAL_PAGE_LIMIT)
                    if (extra.isEmpty()) {
                        UiState.Success(firstPage)
                    } else {
                        val firstIds = firstPage.mapTo(HashSet(firstPage.size)) { it.id }
                        val myById = (myUi as? UiState.Success)?.data?.associateBy { it.id }.orEmpty()
                        val syncedExtra = extra.mapNotNull { item ->
                            if (item.id in firstIds) return@mapNotNull null
                            val ownUpdated = myById[item.id]
                            if (ownUpdated != null) {
                                ownUpdated.takeIf {
                                    it.effectiveStatusEnum() in setOf(ListingStatus.ACTIVE, ListingStatus.RESERVED)
                                }
                            } else {
                                item.takeIf {
                                    it.effectiveStatusEnum() in setOf(ListingStatus.ACTIVE, ListingStatus.RESERVED)
                                }
                            }
                        }
                        UiState.Success(firstPage + syncedExtra)
                    }
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val hasMoreListings: StateFlow<Boolean> =
        combine(liveFirstPageState, _cursorHasMore) { liveUi, cursorMore ->
            when (liveUi) {
                is UiState.Success -> cursorMore ?: (liveUi.data.size > INITIAL_PAGE_LIMIT)
                else -> false
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    fun loadMoreListings() {
        if (_isLoadingMore.value || _cursorHasMore.value == false) return
        val firstPage = (liveFirstPageState.value as? UiState.Success)?.data?.take(INITIAL_PAGE_LIMIT).orEmpty()
        val cursor = _nextCursor.value ?: firstPage.lastOrNull()?.id
        viewModelScope.launch {
            _isLoadingMore.value = true
            try {
                val res = repository.fetchActiveListingsPage(PAGE_INCREMENT, cursor)
                res.onSuccess { page ->
                    if (page.items.isNotEmpty()) {
                        _cursorExtraListings.update { existing ->
                            val seen = existing.mapTo(HashSet(existing.size)) { it.id }
                            existing + page.items.filter { seen.add(it.id) }
                        }
                    }
                    _nextCursor.value = page.nextCursor
                    _cursorHasMore.value = page.hasMore
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to load more listings"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Failed to load more listings"
            } finally {
                _isLoadingMore.value = false
            }
        }
    }

    val savedListingsState: StateFlow<UiState<List<SavedListing>>> =
        repository.observeSavedListings(currentUserId).asUiState("Failed to load saved listings")

    val blockedUsersState: StateFlow<UiState<List<BlockedUser>>> =
        repository.observeBlockedUsers(currentUserId).asUiState("Failed to load blocked users")

    val blockedUserIds: StateFlow<Set<String>> = blockedUsersState.map { state ->
        if (state is UiState.Success) state.data.map { it.blockedUserId }.toSet() else emptySet()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    private val rawBusinessesState: StateFlow<UiState<List<BusinessPage>>> =
        repository.observeActiveBusinesses().asUiState("Failed to load local businesses")

    val activeBusinessesState: StateFlow<UiState<List<BusinessPage>>> =
        combine(rawBusinessesState, blockedUserIds) { state, blockedIds ->
            when (state) {
                is UiState.Success -> UiState.Success(state.data.filterNot { it.ownerId in blockedIds })
                else -> state
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val verificationRequestsState: StateFlow<UiState<List<VerificationRequest>>> =
        repository.observeVerificationRequests(currentUserId).asUiState("Failed to load verification requests")

    val checkoutReceiptsState: StateFlow<UiState<List<CheckoutReceipt>>> =
        repository.observeCheckoutReceipts(currentUserId).asUiState("Failed to load checkout receipts")

    val escrowOrdersState: StateFlow<UiState<List<EscrowOrder>>> =
        repository.observeEscrowOrders(currentUserId).asUiState("Failed to load meetup orders")

    val eligibleReviewOrdersBySeller: StateFlow<Map<String, List<EscrowOrder>>> =
        escrowOrdersState.map { state ->
            if (state is UiState.Success) {
                state.data
                    .filter { it.statusEnum == EscrowStatus.RELEASED && it.buyerId == currentUserId && it.sellerId.isNotBlank() }
                    .groupBy { it.sellerId }
            } else {
                emptyMap()
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyMap())

    val eligibleBuyerOrdersToRateAsSeller: StateFlow<Map<String, List<EscrowOrder>>> =
        escrowOrdersState.map { state ->
            if (state is UiState.Success) {
                state.data
                    .filter { it.statusEnum == EscrowStatus.RELEASED && it.sellerId == currentUserId && it.buyerId.isNotBlank() }
                    .groupBy { it.buyerId }
            } else {
                emptyMap()
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyMap())

    val isAdmin: StateFlow<Boolean> =
        repository.observeIsAdmin()
            .catch { error ->
                Log.w(TAG, "Admin check failed", error.unwrapFirestoreOrRethrow())
                emit(false)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    val myAdvertisingCampaignsState: StateFlow<UiState<List<AdvertisingCampaign>>> =
        repository.observeMyAdvertisingCampaigns(currentUserId).asUiState("Failed to load your advertising campaigns")

    val liveAdvertisingCampaignsState: StateFlow<UiState<List<AdvertisingCampaign>>> =
        (publicAdvertisingRepository ?: repository)
            .observeLiveAdvertisingCampaigns()
            .asUiState("Failed to load sponsored advertisements")

    val adminAdvertisingCampaignsState: StateFlow<UiState<List<AdvertisingCampaign>>> =
        isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else repository.observeAllAdvertisingCampaigns()
                .map<List<AdvertisingCampaign>, UiState<List<AdvertisingCampaign>>> { UiState.Success(it) }
                .catch { error ->
                    val rootError = error.unwrapFirestoreOrRethrow()
                    Log.w(TAG, "Error observing advertising campaign queue", rootError)
                    emit(UiState.Error(rootError.message ?: "Failed to load advertising campaigns"))
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    val moderationReportsState: StateFlow<UiState<List<SafetyReport>>> =
        isAdmin.flatMapLatest { admin ->
            if (!admin) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeAllSafetyReports()
                    .map<List<SafetyReport>, UiState<List<SafetyReport>>> { UiState.Success(it) }
                    .catch { error ->
                        val rootError = error.unwrapFirestoreOrRethrow()
                        Log.w(TAG, "Error observing moderation reports", rootError)
                        emit(UiState.Error(rootError.message ?: "Failed to load safety reports"))
                    }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    val moderationVerificationRequestsState: StateFlow<UiState<List<VerificationRequest>>> =
        isAdmin.flatMapLatest { admin ->
            if (!admin) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeAllVerificationRequests()
                    .map<List<VerificationRequest>, UiState<List<VerificationRequest>>> { UiState.Success(it) }
                    .catch { error ->
                        val rootError = error.unwrapFirestoreOrRethrow()
                        Log.w(TAG, "Error observing verification queue", rootError)
                        emit(UiState.Error(rootError.message ?: "Failed to load verification requests"))
                    }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    val moderationDisputedOrdersState: StateFlow<UiState<List<EscrowOrder>>> =
        isAdmin.flatMapLatest { admin ->
            if (!admin) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeAllDisputedOrders()
                    .map<List<EscrowOrder>, UiState<List<EscrowOrder>>> { UiState.Success(it) }
                    .catch { error ->
                        val rootError = error.unwrapFirestoreOrRethrow()
                        Log.w(TAG, "Error observing disputed orders", rootError)
                        emit(UiState.Error(rootError.message ?: "Failed to load disputed orders"))
                    }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    private val _extraSellersCache = MutableStateFlow<Map<String, SellerProfile>>(emptyMap())

    val allSellersMap: StateFlow<Map<String, SellerProfile>> =
        combine(
            repository.observeAllSellers()
                .map { sellers -> sellers.associateBy { it.userId.ifBlank { it.id } } }
                .catch { error ->
                    Log.w(TAG, "Error observing all sellers", error.unwrapFirestoreOrRethrow())
                    emit(emptyMap())
                },
            _extraSellersCache
        ) { base, extra ->
            if (extra.isEmpty()) base else base + extra
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyMap())

    val mySellerProfile: StateFlow<SellerProfile?> =
        repository.observeSellerProfile(currentUserId)
            .catch { error -> Log.w(TAG, "Error observing seller profile", error.unwrapFirestoreOrRethrow()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val myBusinessPage: StateFlow<BusinessPage?> =
        repository.observeBusinessPage(currentUserId)
            .catch { error -> Log.w(TAG, "Error observing business page", error.unwrapFirestoreOrRethrow()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val myProfileReviewsState: StateFlow<UiState<List<ProfileReview>>> =
        repository.observeProfileReviews(currentUserId).asUiState("Failed to load your profile reviews")

    private val _viewedSellerId = MutableStateFlow<String?>(null)
    val viewedSellerId: StateFlow<String?> = _viewedSellerId.asStateFlow()
    val viewedProfileReviewsState: StateFlow<UiState<List<ProfileReview>>> =
        _viewedSellerId.flatMapLatest { sellerId ->
            if (sellerId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeProfileReviews(sellerId)
                    .map<List<ProfileReview>, UiState<List<ProfileReview>>> { UiState.Success(it) }
                    .catch { error ->
                        val rootError = error.unwrapFirestoreOrRethrow()
                        Log.w(TAG, "Error observing seller reviews", rootError)
                        emit(UiState.Error(rootError.message ?: "Failed to load reviews"))
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _viewedListingId = MutableStateFlow<String?>(null)
    val viewedListingCommentsState: StateFlow<UiState<List<ListingComment>>> =
        _viewedListingId.flatMapLatest { listingId ->
            if (listingId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeListingComments(listingId)
                    .map<List<ListingComment>, UiState<List<ListingComment>>> { UiState.Success(it) }
                    .catch { error ->
                        val rootError = error.unwrapFirestoreOrRethrow()
                        Log.w(TAG, "Error observing listing comments", rootError)
                        emit(UiState.Error(rootError.message ?: "Failed to load comments"))
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val conversationsState: StateFlow<UiState<List<Conversation>>> =
        repository.observeConversations(currentUserId)
            .map { list -> list.sortedByDescending { it.updatedAt ?: Timestamp(0, 0) } }
            .asUiState("Failed to load conversations")

    val totalUnreadMessagesCount: StateFlow<Int> =
        conversationsState.map { state ->
            if (state is UiState.Success) {
                state.data.sumOf { it.unreadCountFor(currentUserId).coerceAtLeast(0) }
            } else {
                0
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), 0)

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationState: StateFlow<UiState<Conversation?>> =
        _activeConversationId.flatMapLatest { convId ->
            if (convId.isNullOrBlank()) {
                flowOf(UiState.Success(null))
            } else {
                repository.observeConversation(convId)
                    .map<Conversation?, UiState<Conversation?>> { UiState.Success(it) }
                    .catch { error ->
                        val rootError = error.unwrapFirestoreOrRethrow()
                        Log.w(TAG, "Error observing active conversation", rootError)
                        emit(UiState.Error(rootError.message ?: "Failed to load conversation"))
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val activeMessagesState: StateFlow<UiState<List<ChatMessage>>> =
        _activeConversationId.flatMapLatest { convId ->
            if (convId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeMessages(convId)
                    .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                    .catch { error ->
                        val rootError = error.unwrapFirestoreOrRethrow()
                        Log.w(TAG, "Error observing messages", rootError)
                        emit(UiState.Error(rootError.message ?: "Failed to load messages"))
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _isSendingMessage = MutableStateFlow(false)
    val isSendingMessage: StateFlow<Boolean> = _isSendingMessage.asStateFlow()

    private val _filterState = MutableStateFlow(DiscoverFilterState())
    val filterState: StateFlow<DiscoverFilterState> = _filterState.asStateFlow()

    private val _debouncedQuery = MutableStateFlow("")

    private val sharedPrefsFlow = preferencesStore?.preferencesFlow?.shareIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        replay = 1
    )

    val savedSearches: StateFlow<List<String>> =
        (sharedPrefsFlow?.map { it.savedSearches }?.distinctUntilChanged() ?: flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val customQuickReplies: StateFlow<List<String>> =
        (sharedPrefsFlow?.map { it.customQuickReplies }?.distinctUntilChanged() ?: flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val recentlyViewedIds: StateFlow<List<String>> =
        (sharedPrefsFlow?.map { it.recentlyViewedIds }?.distinctUntilChanged() ?: flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val savedListingDraft: StateFlow<ListingDraft?> =
        (sharedPrefsFlow?.map { it.listingDraft }?.distinctUntilChanged() ?: flowOf(null))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val euConsentPrefs: StateFlow<EuConsentPrefs> =
        (sharedPrefsFlow?.map { it.euConsent }?.distinctUntilChanged() ?: flowOf(EuConsentPrefs()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), EuConsentPrefs())

    val followedSellerIds: StateFlow<Set<String>> =
        (sharedPrefsFlow?.map { it.followedSellerIds }?.distinctUntilChanged() ?: flowOf(emptySet()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val hasSeenOnboarding: StateFlow<Boolean?> =
        (sharedPrefsFlow?.map<_, Boolean?> { it.hasSeenOnboarding }?.distinctUntilChanged() ?: flowOf(true))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val themeMode: StateFlow<ThemeMode> =
        (sharedPrefsFlow?.map { ThemeMode.fromStored(it.themeModeName) }?.distinctUntilChanged() ?: flowOf(ThemeMode.SYSTEM))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ThemeMode.SYSTEM)

    val reducedMotion: StateFlow<Boolean> =
        (sharedPrefsFlow?.map { it.reducedMotion }?.distinctUntilChanged() ?: flowOf(false))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    val lastSeenNotificationsAtMillis: StateFlow<Long> =
        (sharedPrefsFlow?.map { it.lastSeenNotificationsAtMillis }?.distinctUntilChanged() ?: flowOf(0L))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), 0L)

    val dynamicColorEnabled: StateFlow<Boolean> =
        (sharedPrefsFlow?.map { it.dynamicColorEnabled }?.distinctUntilChanged() ?: flowOf(false))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    val hapticsEnabled: StateFlow<Boolean> =
        (sharedPrefsFlow?.map { it.hapticsEnabled }?.distinctUntilChanged() ?: flowOf(true))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), true)

    val discoverLayoutMode: StateFlow<DiscoverLayoutMode> =
        (sharedPrefsFlow?.map { DiscoverLayoutMode.fromStored(it.discoverLayoutModeName) }?.distinctUntilChanged()
            ?: flowOf(DiscoverLayoutMode.LIST))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), DiscoverLayoutMode.LIST)

    val cardDensity: StateFlow<CardDensity> =
        (sharedPrefsFlow?.map { CardDensity.fromStored(it.cardDensityName) }?.distinctUntilChanged()
            ?: flowOf(CardDensity.COZY))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), CardDensity.COZY)

    val distanceUnit: StateFlow<DistanceUnit> =
        (sharedPrefsFlow?.map { DistanceUnit.fromStored(it.distanceUnitName) }?.distinctUntilChanged()
            ?: flowOf(DistanceUnit.AUTO))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), DistanceUnit.AUTO)

    val defaultSortOption: StateFlow<SortOption> =
        (sharedPrefsFlow?.map { prefs ->
            SortOption.entries.firstOrNull { it.name.equals(prefs.defaultSortOptionName, ignoreCase = true) }
                ?: SortOption.FEATURED_FIRST
        }?.distinctUntilChanged() ?: flowOf(SortOption.FEATURED_FIRST))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), SortOption.FEATURED_FIRST)

    val defaultRadiusKm: StateFlow<Long> =
        (sharedPrefsFlow?.map { it.defaultRadiusKm }?.distinctUntilChanged() ?: flowOf(0L))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), 0L)

    val dataSaverEnabled: StateFlow<Boolean> =
        (sharedPrefsFlow?.map { it.dataSaverEnabled }?.distinctUntilChanged() ?: flowOf(false))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    val notificationPrefs: StateFlow<NotificationPrefs> =
        (sharedPrefsFlow?.map { it.notifications }?.distinctUntilChanged() ?: flowOf(NotificationPrefs()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), NotificationPrefs())

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    val savedListingIds: StateFlow<Set<String>> = savedListingsState.map { state ->
        if (state is UiState.Success) state.data.map { it.listingId }.toSet() else emptySet()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val followedSellerListings: StateFlow<List<Listing>> =
        combine(followedSellerIds, activeListingsState, blockedUserIds) { followed, listingsUi, blocked ->
            if (listingsUi !is UiState.Success || followed.isEmpty()) {
                emptyList()
            } else {
                val nowMs = System.currentTimeMillis()
                listingsUi.data
                    .filter {
                        it.sellerId in followed &&
                            it.sellerId != currentUserId &&
                            it.sellerId !in blocked &&
                            it.effectiveStatusEnum(nowMs) == ListingStatus.ACTIVE
                    }
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .take(12)
            }
        }.flowOn(computeDispatcher)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val inAppNotifications: StateFlow<List<InAppNotificationItem>> =
        combine(
            combine(conversationsState, escrowOrdersState, myListingsState) { convs, orders, mine ->
                Triple(
                    (convs as? UiState.Success)?.data.orEmpty(),
                    (orders as? UiState.Success)?.data.orEmpty(),
                    (mine as? UiState.Success)?.data.orEmpty()
                )
            },
            combine(activeListingsState, savedListingIds, followedSellerIds) { active, saved, followed ->
                Triple(
                    (active as? UiState.Success)?.data.orEmpty(),
                    saved,
                    followed
                )
            },
            combine(verificationRequestsState, notificationPrefs) { verifs, notifPrefs ->
                (verifs as? UiState.Success)?.data.orEmpty() to notifPrefs
            }
        ) { first, second, third ->
            InAppNotificationBuilder.build(
                currentUserId = currentUserId,
                conversations = first.first,
                escrowOrders = first.second,
                myListings = first.third,
                activeListings = second.first,
                savedListingIds = second.second,
                followedSellerIds = second.third,
                verificationRequests = third.first,
                prefs = third.second
            )
        }.flowOn(computeDispatcher)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val unreadNotificationsCount: StateFlow<Int> =
        combine(inAppNotifications, lastSeenNotificationsAtMillis) { items, lastSeen ->
            InAppNotificationBuilder.unreadCount(items, lastSeen)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), 0)

    val recentlyViewedListings: StateFlow<List<Listing>> =
        combine(recentlyViewedIds, activeListingsState, blockedUserIds) { ids, listingsUi, blocked ->
            if (listingsUi !is UiState.Success || ids.isEmpty()) {
                emptyList()
            } else {
                val byId = listingsUi.data.associateBy { it.id }
                ids.mapNotNull { id ->
                    byId[id]?.takeIf {
                        it.sellerId !in blocked && it.effectiveStatusEnum() != ListingStatus.EXPIRED
                    }
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val availableExtractedSpecChips: StateFlow<List<Pair<String, List<String>>>> =
        combine(activeListingsState, _filterState, blockedUserIds) { listingsUi, filter, blocked ->
            if (listingsUi !is UiState.Success) {
                emptyList()
            } else {
                val ignoredKeys = setOf("cat_l1", "cat_l2", "cat_l3", "cat_l4", "condition", "delivery", "pricingmodel", "visualaicheck")
                val nowMs = System.currentTimeMillis()
                val scoped = listingsUi.data.filter { item ->
                    item.sellerId !in blocked &&
                        item.effectiveStatusEnum(nowMs) != ListingStatus.EXPIRED &&
                        (filter.selectedCategory == null || item.categoryEnum == filter.selectedCategory) &&
                        (filter.selectedCategoryL1.isNullOrBlank() ||
                            item.categorySelection.isEmpty ||
                            MarketplaceCategories.matchesHierarchy(
                                selection = item.categorySelection,
                                level1 = filter.selectedCategoryL1,
                                level2 = filter.selectedCategoryL2,
                                level3 = filter.selectedCategoryL3,
                                level4 = filter.selectedCategoryL4
                            ))
                }
                val buckets = linkedMapOf<String, LinkedHashMap<String, Int>>()
                for (item in scoped) {
                    item.attributes.forEach { (rawKey, rawVal) ->
                        val key = rawKey.trim()
                        val value = rawVal.trim()
                        if (key.isNotEmpty() && value.isNotEmpty() && key.lowercase() !in ignoredKeys) {
                            val counts = buckets.getOrPut(key) { linkedMapOf() }
                            counts[value] = (counts[value] ?: 0) + 1
                        }
                    }
                }
                buckets.entries
                    .sortedByDescending { entry -> entry.value.values.sum() }
                    .take(6)
                    .map { (key, valueCounts) ->
                        val topValues = valueCounts.entries
                            .sortedByDescending { it.value }
                            .take(5)
                            .map { it.key }
                        key to topValues
                    }
            }
        }.flowOn(computeDispatcher)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val availableGarageSales: StateFlow<List<Pair<String, Int>>> =
        combine(activeListingsState, blockedUserIds) { listingsUi, blocked ->
            if (listingsUi !is UiState.Success) {
                emptyList()
            } else {
                val nowMs = System.currentTimeMillis()
                listingsUi.data
                    .filter {
                        it.sellerId !in blocked &&
                            it.effectiveStatusEnum(nowMs) == ListingStatus.ACTIVE &&
                            it.hasGarageSale
                    }
                    .groupBy { it.garageSaleTag.trim() }
                    .entries
                    .sortedByDescending { it.value.size }
                    .map { it.key to it.value.size }
            }
        }.flowOn(computeDispatcher)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val availableCampuses: StateFlow<List<Pair<String, Int>>> =
        combine(activeListingsState, blockedUserIds) { listingsUi, blocked ->
            if (listingsUi !is UiState.Success) {
                emptyList()
            } else {
                val nowMs = System.currentTimeMillis()
                listingsUi.data
                    .filter {
                        it.sellerId !in blocked &&
                            it.effectiveStatusEnum(nowMs) == ListingStatus.ACTIVE &&
                            it.campusTag.isNotBlank()
                    }
                    .groupBy { it.campusTag.trim() }
                    .entries
                    .sortedByDescending { it.value.size }
                    .map { it.key to it.value.size }
            }
        }.flowOn(computeDispatcher)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val filteredListingsState: StateFlow<UiState<List<Listing>>> =
        combine(
            activeListingsState,
            _filterState.map { it.copy(query = "") }.distinctUntilChanged(),
            _debouncedQuery,
            savedListingIds,
            blockedUserIds
        ) { listingsUi, filter, debouncedQuery, savedIds, blockedIds ->
            when (listingsUi) {
                is UiState.Loading -> UiState.Loading
                is UiState.Error -> listingsUi
                is UiState.Success -> {
                    val q = debouncedQuery.trim().lowercase()
                    val uLat = filter.userLatitude
                    val uLon = filter.userLongitude
                    val maxDistKm = filter.maxDistanceKm

                    fun distanceFor(item: Listing): Double? {
                        if (uLat == null || uLon == null) return null
                        val iLat = item.latitude ?: return null
                        val iLon = item.longitude ?: return null
                        return haversineDistanceKm(uLat, uLon, iLat, iLon)
                    }

                    val selCountry = filter.selectedCountryCode?.trim()?.takeIf { it.isNotEmpty() }
                    val selCountryObj = MarketplaceRegions.findCountry(selCountry)
                    val selState = filter.selectedState?.trim()?.takeIf { it.isNotEmpty() }
                    val selCity = filter.selectedCity?.trim()?.takeIf { it.isNotEmpty() }
                    val selLocality = filter.selectedLocality?.trim()?.takeIf { it.isNotEmpty() }

                    val selCatL1 = filter.selectedCategoryL1?.trim()?.takeIf { it.isNotEmpty() }
                    val selCatL2 = filter.selectedCategoryL2?.trim()?.takeIf { it.isNotEmpty() }
                    val selCatL3 = filter.selectedCategoryL3?.trim()?.takeIf { it.isNotEmpty() }
                    val selCatL4 = filter.selectedCategoryL4?.trim()?.takeIf { it.isNotEmpty() }

                    val nowMillis = System.currentTimeMillis()
                    val cleanCondition = filter.conditionFilter?.trim()?.takeIf { it.isNotEmpty() }
                    val maxAgeMs = filter.postedWithin.maxAgeMillis

                    val filtered = listingsUi.data.filter { item ->
                        if (item.sellerId in blockedIds) return@filter false
                        if (item.effectiveStatusEnum(nowMillis) == ListingStatus.EXPIRED) return@filter false
                        val matchesLegacyCategory = filter.selectedCategory == null ||
                            item.categoryEnum == filter.selectedCategory
                        val itemCatSelection = item.categorySelection
                        val matchesCategoryHierarchy = if (selCatL1 == null) {
                            true
                        } else if (!itemCatSelection.isEmpty) {
                            MarketplaceCategories.matchesHierarchy(
                                selection = itemCatSelection,
                                level1 = selCatL1,
                                level2 = selCatL2,
                                level3 = selCatL3,
                                level4 = selCatL4
                            )
                        } else {
                            // Graceful fallback for older listings saved without cat_l* attributes
                            val targetLegacy = MarketplaceCategories.resolveListingCategory(selCatL1, selCatL2, selCatL3)
                            val fallbackMatch = item.categoryEnum == targetLegacy
                            if (!fallbackMatch) {
                                false
                            } else {
                                val textBlob = "${item.title} ${item.description} ${item.tags.joinToString(" ")}".lowercase()
                                val l2Ok = selCatL2 == null || selCatL2.lowercase().split(" ", "/").any {
                                    it.length >= 4 && textBlob.contains(it)
                                }
                                val l3Ok = selCatL3 == null || selCatL3.lowercase().split(" ", "/").any {
                                    it.length >= 4 && textBlob.contains(it)
                                }
                                l2Ok && l3Ok
                            }
                        }
                        val matchesCategory = matchesLegacyCategory && matchesCategoryHierarchy
                        val matchesCountry = selCountry == null ||
                            item.countryCode.equals(selCountry, ignoreCase = true) ||
                            (selCountryObj != null && (
                                item.countryName.equals(selCountryObj.name, ignoreCase = true) ||
                                    item.locationName.contains(selCountryObj.name, ignoreCase = true)
                                ))
                        val matchesState = selState == null ||
                            item.state.equals(selState, ignoreCase = true) ||
                            item.locationName.contains(selState, ignoreCase = true)
                        val matchesCity = selCity == null ||
                            item.city.equals(selCity, ignoreCase = true) ||
                            item.locationName.contains(selCity, ignoreCase = true)
                        val matchesLocality = selLocality == null ||
                            item.locality.equals(selLocality, ignoreCase = true) ||
                            item.locationName.contains(selLocality, ignoreCase = true)

                        val matchesQuery = q.isEmpty() ||
                            item.title.lowercase().contains(q) ||
                            item.description.lowercase().contains(q) ||
                            item.categoryBreadcrumb.lowercase().contains(q) ||
                            item.locationName.lowercase().contains(q) ||
                            item.countryName.lowercase().contains(q) ||
                            item.countryCode.lowercase().contains(q) ||
                            item.state.lowercase().contains(q) ||
                            item.city.lowercase().contains(q) ||
                            item.locality.lowercase().contains(q) ||
                            item.sellerName.lowercase().contains(q) ||
                            item.safeZoneName.lowercase().contains(q) ||
                            item.effectiveCondition.lowercase().contains(q) ||
                            item.tags.any { it.lowercase().contains(q) } ||
                            item.attributes.values.any { it.lowercase().contains(q) }
                        val matchesAttrs = filter.attributeFilters.all { (key, expected) ->
                            if (expected.isBlank()) true
                            else item.attributes[key]?.equals(expected, ignoreCase = true) == true
                        }
                        val matchesCondition = cleanCondition == null ||
                            item.effectiveCondition.equals(cleanCondition, ignoreCase = true)
                        val matchesMinPrice = filter.minPrice == null || item.price >= filter.minPrice
                        val matchesMaxPrice = filter.maxPrice == null || item.price <= filter.maxPrice
                        val matchesPostedWithin = if (maxAgeMs == null) {
                            true
                        } else {
                            val ts = item.createdAt ?: item.updatedAt
                            if (ts == null) true
                            else {
                                val createdMs = ts.seconds * 1000L + ts.nanoseconds / 1_000_000L
                                (nowMillis - createdMs) <= maxAgeMs
                            }
                        }
                        val matchesBiz = !filter.onlyBusinessSellers ||
                            item.sellerAccountTypeEnum == AccountType.BUSINESS
                        val matchesSaved = !filter.onlySaved || item.id in savedIds
                        val matchesCarryability = filter.carryabilityFilter == null ||
                            item.carryabilityEnum == filter.carryabilityFilter
                        val matchesGarageSale = (!filter.onlyGarageSale || item.hasGarageSale) &&
                            (filter.garageSaleTagFilter.isNullOrBlank() ||
                                item.garageSaleTag.equals(filter.garageSaleTagFilter, ignoreCase = true))
                        val matchesWanted = !filter.onlyWanted || item.isWantedPost
                        val matchesExchangeMode = filter.exchangeModeFilter == null ||
                            item.exchangeModeEnum == filter.exchangeModeFilter
                        val matchesCampus = filter.campusFilter.isNullOrBlank() ||
                            item.campusTag.equals(filter.campusFilter, ignoreCase = true)
                        val matchesDist = if (maxDistKm != null && uLat != null && uLon != null) {
                            val d = distanceFor(item)
                            d != null && d <= maxDistKm
                        } else true

                        matchesCategory && matchesCountry && matchesState && matchesCity &&
                            matchesLocality && matchesQuery && matchesAttrs && matchesCondition &&
                            matchesMinPrice && matchesMaxPrice && matchesPostedWithin &&
                            matchesBiz && matchesSaved && matchesCarryability &&
                            matchesGarageSale && matchesWanted && matchesExchangeMode &&
                            matchesCampus && matchesDist
                    }

                    val sorted = when (filter.sortOption) {
                        SortOption.FEATURED_FIRST -> filtered.sortedWith(
                            compareByDescending<Listing> {
                                when (it.promotionTierEnum) {
                                    PromotionTier.FEATURED_TOP -> 2
                                    PromotionTier.SPOTLIGHT -> 1
                                    PromotionTier.NONE -> 0
                                }
                            }.thenByDescending { it.createdAt?.seconds ?: 0L }
                        )
                        SortOption.NEWEST -> filtered.sortedByDescending {
                            it.createdAt?.let { ts -> ts.seconds * 1000L + ts.nanoseconds / 1_000_000L } ?: 0L
                        }
                        SortOption.NEAREST_GPS -> filtered.sortedWith(
                            compareBy<Listing> { distanceFor(it) ?: Double.MAX_VALUE }
                                .thenByDescending { it.promoted }
                        )
                        SortOption.PRICE_LOW -> filtered.sortedBy { it.price }
                        SortOption.PRICE_HIGH -> filtered.sortedByDescending { it.price }
                    }
                    UiState.Success(sorted)
                }
            }
        }
            .flowOn(computeDispatcher)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    private val _viewedSellerProfile = MutableStateFlow<SellerProfile?>(null)
    val viewedSellerProfile: StateFlow<SellerProfile?> = _viewedSellerProfile.asStateFlow()

    private val _viewedBusinessPage = MutableStateFlow<BusinessPage?>(null)
    val viewedBusinessPage: StateFlow<BusinessPage?> = _viewedBusinessPage.asStateFlow()

    private val _viewedListingGalleryPhotos = MutableStateFlow<List<String>>(emptyList())
    val viewedListingGalleryPhotos: StateFlow<List<String>> = _viewedListingGalleryPhotos.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _guestSyncSummary = MutableStateFlow(GuestSyncSummary())
    val guestSyncSummary: StateFlow<GuestSyncSummary> = _guestSyncSummary.asStateFlow()

    private val _detectedCountryCode = MutableStateFlow<String?>(null)
    val detectedCountryCode: StateFlow<String?> = _detectedCountryCode.asStateFlow()

    private var lastDetectedOrigin: DetectedCountryResult? = null
    private var userChangedCountryThisSession = false
    private var regionInitializedFromPrefs = false
    private val attemptedGuaranteeRefundIds = mutableSetOf<String>()

    init {
        if (searchDebounceMs > 0L) {
            viewModelScope.launch {
                _filterState
                    .map { it.query }
                    .distinctUntilChanged()
                    .debounce { q -> if (q.isEmpty()) 0L else searchDebounceMs }
                    .collect { _debouncedQuery.value = it }
            }
        }
        if (deviceCountryDetector != null) {
            viewModelScope.launch {
                val detected = runCatching { deviceCountryDetector.invoke() }.getOrNull()
                if (detected != null) {
                    lastDetectedOrigin = detected
                    _detectedCountryCode.value = detected.countryCode
                    if (!userChangedCountryThisSession) {
                        regionInitializedFromPrefs = true
                        _filterState.update { current ->
                            if (current.selectedCountryCode.equals(detected.countryCode, ignoreCase = true)) {
                                current
                            } else {
                                current.copy(
                                    selectedCountryCode = detected.countryCode,
                                    selectedState = null,
                                    selectedCity = null,
                                    selectedLocality = null
                                )
                            }
                        }
                    }
                } else {
                    applySavedRegionFallback()
                }
            }
        } else {
            viewModelScope.launch {
                applySavedRegionFallback()
            }
        }
        viewModelScope.launch {
            repository.ensureSellerProfile(currentUserDisplayName)
            repository.touchLastSeen()
            refreshGuestSyncSummary()
        }
        viewModelScope.launch {
            myListingsState.collect { state ->
                if (state is UiState.Success) {
                    val nowMs = System.currentTimeMillis()
                    val eligible = state.data.filter { listing ->
                        listing.id.isNotBlank() &&
                            listing.id !in attemptedGuaranteeRefundIds &&
                            BoostGuaranteePolicy.isEligibleForRefund(listing, nowMs)
                    }
                    eligible.forEach { listing ->
                        attemptedGuaranteeRefundIds.add(listing.id)
                        repository.claimBoostGuaranteeRefund(listing.id)
                            .onSuccess { refunded ->
                                if (refunded > 0L) {
                                    _statusBanner.value =
                                        "Inquiry Guarantee: +$refunded credit auto-refunded for \"${listing.title}\" (0 verified inquiries during boost window)."
                                }
                            }
                    }
                }
            }
        }
    }

    private suspend fun applySavedRegionFallback() {
        val prefsSource = sharedPrefsFlow ?: preferencesStore?.preferencesFlow ?: return
        val prefs = runCatching { prefsSource.first() }.getOrNull() ?: return
        if (!regionInitializedFromPrefs && !userChangedCountryThisSession && !_filterState.value.hasLocationFilter) {
            regionInitializedFromPrefs = true
            val r = prefs.region
            val defaultSort = SortOption.entries.firstOrNull {
                it.name.equals(prefs.defaultSortOptionName, ignoreCase = true)
            } ?: SortOption.FEATURED_FIRST
            val defaultDist = prefs.defaultRadiusKm.takeIf { it > 0L }?.toDouble()
            if (!r.countryCode.isNullOrBlank() || !r.state.isNullOrBlank() ||
                !r.city.isNullOrBlank() || !r.locality.isNullOrBlank() ||
                defaultSort != SortOption.FEATURED_FIRST || defaultDist != null
            ) {
                _filterState.update {
                    it.copy(
                        selectedCountryCode = r.countryCode,
                        selectedState = r.state,
                        selectedCity = r.city,
                        selectedLocality = r.locality,
                        sortOption = if (it.sortOption == SortOption.FEATURED_FIRST) defaultSort else it.sortOption,
                        maxDistanceKm = it.maxDistanceKm ?: if (it.userLatitude != null) defaultDist else null
                    )
                }
            }
        }
    }

    private suspend fun resolveSilentOriginForPublish(): DetectedCountryResult? {
        val fresh = deviceCountryDetector?.let { runCatching { it.invoke() }.getOrNull() }
        if (fresh != null) {
            lastDetectedOrigin = fresh
            _detectedCountryCode.value = fresh.countryCode
            return fresh
        }
        return lastDetectedOrigin
    }

    private fun persistRegionSelection(state: DiscoverFilterState) {
        val store = preferencesStore ?: return
        viewModelScope.launch {
            runCatching {
                store.saveRegionFilter(
                    countryCode = state.selectedCountryCode,
                    state = state.selectedState,
                    city = state.selectedCity,
                    locality = state.selectedLocality
                )
            }
        }
    }

    fun saveCurrentSearch(query: String = _filterState.value.query) {
        val clean = query.trim().take(60)
        if (clean.length < 2) return
        val store = preferencesStore ?: return
        viewModelScope.launch {
            runCatching { store.saveSearchQuery(clean) }
                .onSuccess { _statusBanner.value = "Saved search \"$clean\"" }
        }
    }

    fun removeSavedSearch(query: String) {
        val store = preferencesStore ?: return
        viewModelScope.launch {
            runCatching { store.removeSavedSearch(query) }
        }
    }

    fun addCustomQuickReply(text: String) {
        val clean = text.trim().take(120)
        if (clean.length < 3) return
        val store = preferencesStore ?: return
        viewModelScope.launch {
            runCatching { store.addCustomQuickReply(clean) }
                .onSuccess { _statusBanner.value = "Quick reply template saved" }
        }
    }

    fun removeCustomQuickReply(text: String) {
        val store = preferencesStore ?: return
        viewModelScope.launch {
            runCatching { store.removeCustomQuickReply(text) }
        }
    }

    fun recordRecentlyViewed(listingId: String) {
        val store = preferencesStore ?: return
        viewModelScope.launch {
            runCatching { store.recordRecentlyViewed(listingId) }
        }
    }

    fun saveListingDraft(draft: ListingDraft) {
        val store = preferencesStore ?: return
        viewModelScope.launch {
            runCatching { store.saveListingDraft(draft) }
        }
    }

    fun clearListingDraft() {
        val store = preferencesStore ?: return
        viewModelScope.launch {
            runCatching { store.clearListingDraft() }
        }
    }

    fun updateEuConsentPrefs(
        analyticsEnabled: Boolean,
        personalizedRecommendationsEnabled: Boolean,
        marketingCookiesEnabled: Boolean = euConsentPrefs.value.marketingCookiesEnabled,
        doNotSellOrShareOptOut: Boolean = euConsentPrefs.value.doNotSellOrShareOptOut
    ) {
        val store = preferencesStore ?: return
        viewModelScope.launch {
            runCatching {
                store.saveEuConsentPrefs(
                    analyticsEnabled = analyticsEnabled,
                    personalizedRecommendationsEnabled = personalizedRecommendationsEnabled,
                    marketingCookiesEnabled = marketingCookiesEnabled,
                    doNotSellOrShareOptOut = doNotSellOrShareOptOut
                )
            }.onSuccess {
                _statusBanner.value = "Privacy & cookie preferences saved"
            }
        }
    }

    fun updateComplianceCountryOverride(countryCode: String) {
        val store = preferencesStore ?: return
        viewModelScope.launch {
            runCatching { store.saveComplianceCountryOverride(countryCode) }
        }
    }

    fun acknowledgeEuPolicies(jurisdictionName: String = "") {
        val store = preferencesStore ?: return
        val resolvedJurisdiction = jurisdictionName.ifBlank {
            val activeCode = euConsentPrefs.value.selectedComplianceCountry.ifBlank {
                filterState.value.selectedCountryCode
                    ?: mySellerProfile.value?.countryCode.orEmpty().ifBlank { MarketplaceRegions.defaultCountryCode() }
            }
            ComplianceJurisdiction.fromCountryCode(activeCode).name
        }
        viewModelScope.launch {
            runCatching { store.acknowledgeEuPolicies(jurisdiction = resolvedJurisdiction) }
                .onSuccess {
                    _statusBanner.value = "Acknowledged policies (${EuComplianceContent.POLICY_VERSION})"
                }
        }
    }

    fun buildUserDataExportJson(): String {
        val profile = mySellerProfile.value
        val myListings = (myListingsState.value as? UiState.Success)?.data.orEmpty()
        val savedIds = savedListingIds.value.sorted()
        val consent = euConsentPrefs.value
        val activeCountryCode = consent.selectedComplianceCountry.ifBlank {
            filterState.value.selectedCountryCode
                ?: profile?.countryCode.orEmpty().ifBlank { MarketplaceRegions.defaultCountryCode() }
        }
        val activeJurisdiction = ComplianceJurisdiction.fromCountryCode(activeCountryCode)
        val root = JSONObject().apply {
            put("exportVersion", "1.1")
            put("app", EuComplianceContent.BRAND_NAME)
            put("policyVersion", EuComplianceContent.POLICY_VERSION)
            put("activeCountryCode", activeCountryCode)
            put("activeJurisdiction", activeJurisdiction.name)
            put("exportedAtMillis", System.currentTimeMillis())
            put("userId", currentUserId)
            put(
                "profile",
                if (profile != null) {
                    JSONObject().apply {
                        put("displayName", profile.displayName)
                        put("accountType", profile.accountType)
                        put("bio", profile.bio)
                        put("countryCode", profile.countryCode)
                        put("state", profile.state)
                        put("city", profile.city)
                        put("locality", profile.locality)
                        put("activePlan", profile.monetizationPlan)
                        put("verified", profile.verified)
                    }
                } else JSONObject.NULL
            )
            put(
                "myListings",
                JSONArray().apply {
                    myListings.forEach { item ->
                        put(
                            JSONObject().apply {
                                put("id", item.id)
                                put("title", item.title)
                                put("category", item.category)
                                put("price", item.price)
                                put("currencyCode", item.effectiveCurrencyCode)
                                put("status", item.status)
                                put("locationName", item.locationName)
                            }
                        )
                    }
                }
            )
            put("savedListingIds", JSONArray(savedIds))
            put("savedSearches", JSONArray(savedSearches.value))
            put("customQuickReplies", JSONArray(customQuickReplies.value))
            put(
                "privacyAndCookiePreferences",
                JSONObject().apply {
                    put("analyticsEnabled", consent.analyticsEnabled)
                    put("marketingCookiesEnabled", consent.marketingCookiesEnabled)
                    put("personalizedRecommendationsEnabled", consent.personalizedRecommendationsEnabled)
                    put("doNotSellOrShareOptOut", consent.doNotSellOrShareOptOut)
                    put("acknowledgedPolicyVersion", consent.acknowledgedPolicyVersion)
                    put("acknowledgedJurisdiction", consent.acknowledgedJurisdiction)
                    put("acknowledgedAtMillis", consent.acknowledgedAtMillis)
                }
            )
            put(
                "euConsentPreferences",
                JSONObject().apply {
                    put("analyticsEnabled", consent.analyticsEnabled)
                    put("marketingCookiesEnabled", consent.marketingCookiesEnabled)
                    put("personalizedRecommendationsEnabled", consent.personalizedRecommendationsEnabled)
                    put("doNotSellOrShareOptOut", consent.doNotSellOrShareOptOut)
                    put("acknowledgedPolicyVersion", consent.acknowledgedPolicyVersion)
                    put("acknowledgedAtMillis", consent.acknowledgedAtMillis)
                }
            )
        }
        return root.toString(2)
    }

    fun applyHomeShortcut(shortcut: HomeCategoryShortcut) {
        selectCategoryPath(shortcut.level1, shortcut.level2, null, null)
    }

    fun markConversationRead(conversation: Conversation) {
        if (conversation.unreadCountFor(currentUserId) <= 0) return
        viewModelScope.launch {
            runCatching { repository.markConversationRead(conversation) }
                .onFailure { Log.w(TAG, "Failed to mark conversation read", it) }
        }
    }

    fun refreshGuestSyncSummary() {
        val migrator = guestMigrator ?: return
        viewModelScope.launch {
            _guestSyncSummary.value = runCatching {
                migrator.getPendingSummary(currentUserId)
            }.getOrDefault(GuestSyncSummary())
        }
    }

    fun syncGuestDataToCloud() {
        val migrator = guestMigrator ?: return
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = migrator.migrateGuestData(currentUserId, repository)
                res.onSuccess { result ->
                    _guestSyncSummary.value = migrator.getPendingSummary(currentUserId)
                    _statusBanner.value = if (result.totalSynced > 0) {
                        buildString {
                            append("Synced guest data to your cloud account: ")
                            val parts = mutableListOf<String>()
                            if (result.syncedProfile) parts += "profile"
                            if (result.syncedListingsCount > 0) parts += "${result.syncedListingsCount} listing(s)"
                            if (result.syncedSavedCount > 0) parts += "${result.syncedSavedCount} saved item(s)"
                            append(parts.joinToString(", "))
                        }
                    } else {
                        "Your local guest data is already synced."
                    }
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Could not sync guest data"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Could not sync guest data"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun showStatusMessage(message: String) {
        _statusBanner.value = message
    }

    fun toggleFollowSeller(sellerId: String, sellerName: String = "") {
        val cleanId = sellerId.trim()
        if (cleanId.isEmpty() || cleanId == currentUserId) return
        val store = preferencesStore ?: return
        viewModelScope.launch {
            val nowFollowing = store.toggleFollowSeller(cleanId)
            val label = sellerName.trim().ifBlank { "seller" }
            _statusBanner.value = if (nowFollowing) {
                "Following $label — new listings will appear in Discover."
            } else {
                "Unfollowed $label."
            }
        }
    }

    fun completeOnboarding() {
        val store = preferencesStore ?: return
        viewModelScope.launch {
            store.setHasSeenOnboarding(true)
        }
    }

    fun replayOnboarding() {
        val store = preferencesStore ?: return
        viewModelScope.launch {
            store.setHasSeenOnboarding(false)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        val store = preferencesStore ?: return
        viewModelScope.launch {
            store.saveThemeMode(mode.name)
        }
    }

    fun setReducedMotion(enabled: Boolean) {
        val store = preferencesStore ?: return
        viewModelScope.launch {
            store.saveReducedMotion(enabled)
        }
    }

    fun markNotificationsSeen() {
        val store = preferencesStore ?: return
        viewModelScope.launch {
            store.saveLastSeenNotificationsAt(System.currentTimeMillis())
        }
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        val store = preferencesStore ?: return
        viewModelScope.launch { store.saveDynamicColorEnabled(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        val store = preferencesStore ?: return
        viewModelScope.launch { store.saveHapticsEnabled(enabled) }
    }

    fun setDiscoverLayoutMode(mode: DiscoverLayoutMode) {
        val store = preferencesStore ?: return
        viewModelScope.launch { store.saveDiscoverLayoutMode(mode.name) }
    }

    fun setCardDensity(density: CardDensity) {
        val store = preferencesStore ?: return
        viewModelScope.launch { store.saveCardDensity(density.name) }
    }

    fun setDistanceUnit(unit: DistanceUnit) {
        val store = preferencesStore ?: return
        viewModelScope.launch { store.saveDistanceUnit(unit.name) }
    }

    fun setDefaultSortOption(sort: SortOption) {
        val store = preferencesStore ?: return
        viewModelScope.launch {
            store.saveDefaultSortOption(sort.name)
            _filterState.update { it.copy(sortOption = sort) }
        }
    }

    fun setDefaultRadiusKm(radiusKm: Long) {
        val safe = radiusKm.coerceIn(0L, 80L)
        val store = preferencesStore ?: return
        viewModelScope.launch {
            store.saveDefaultRadiusKm(safe)
            _filterState.update { current ->
                if (current.userLatitude != null && current.userLongitude != null) {
                    current.copy(maxDistanceKm = safe.takeIf { it > 0L }?.toDouble())
                } else {
                    current
                }
            }
        }
    }

    fun setDataSaverEnabled(enabled: Boolean) {
        val store = preferencesStore ?: return
        viewModelScope.launch { store.saveDataSaverEnabled(enabled) }
    }

    fun updateNotificationPrefs(transform: (NotificationPrefs) -> NotificationPrefs) {
        val store = preferencesStore ?: return
        val next = transform(notificationPrefs.value)
        viewModelScope.launch { store.saveNotificationPrefs(next) }
    }

    fun refreshMarketplaceData() {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                runCatching { repository.touchLastSeen() }
                refreshGuestSyncSummary()
                kotlinx.coroutines.delay(450L)
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun renewListing(listing: Listing, extraDays: Int = 30) {
        if (_isBusy.value || listing.id.isBlank()) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                // Fetch the full media/gallery doc first so renewing never overwrites photos 2..5
                // with just the listing document's cover thumbnail.
                val galleryRes = repository.getListingGalleryPhotos(listing.id)
                if (galleryRes.isFailure) {
                    _statusBanner.value = "Could not load existing photos to renew safely. Please try again."
                    return@launch
                }
                val preservedPhotos = galleryRes.getOrNull().orEmpty().ifEmpty { listing.photoUrls }
                val nextExpiry = Timestamp(Date(System.currentTimeMillis() + extraDays * 86_400_000L))
                val res = repository.updateListing(
                    listingId = listing.id,
                    title = listing.title,
                    description = listing.description,
                    category = listing.categoryEnum,
                    price = listing.price,
                    priceType = listing.priceTypeEnum,
                    locationName = listing.locationName,
                    attributes = listing.attributes,
                    tags = listing.tags,
                    status = ListingStatus.ACTIVE,
                    latitude = listing.latitude,
                    longitude = listing.longitude,
                    countryCode = listing.countryCode,
                    countryName = listing.countryName,
                    state = listing.state,
                    city = listing.city,
                    locality = listing.locality,
                    currencyCode = listing.currencyCode,
                    photoUrls = preservedPhotos,
                    safeZoneName = listing.safeZoneName,
                    buyerProtectionEnabled = listing.buyerProtectionEnabled,
                    condition = listing.effectiveCondition,
                    expiresAt = nextExpiry,
                    carryability = listing.carryabilityEnum,
                    estimatedDimensions = listing.estimatedDimensions,
                    garageSaleTag = listing.garageSaleTag,
                    garageSaleWindow = listing.garageSaleWindow,
                    availableCount = listing.effectiveAvailableCount
                )
                res.onSuccess {
                    _statusBanner.value = "Renewed \"${listing.title}\" for $extraDays days!"
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to renew listing"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Failed to renew listing"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun sendMeetupCheckIn(
        listing: Listing,
        orderBuyerId: String,
        orderSellerId: String,
        message: String
    ) {
        val cleanMsg = message.trim()
        if (cleanMsg.isEmpty()) return
        val existing = (conversationsState.value as? UiState.Success)?.data.orEmpty()
            .firstOrNull {
                it.listingId == listing.id &&
                    it.buyerId == orderBuyerId &&
                    it.sellerId == orderSellerId
            }
        if (existing != null) {
            sendMessage(
                conversation = existing,
                text = cleanMsg,
                offerPrice = null,
                onSuccess = {
                    _statusBanner.value = "Meetup update sent in chat."
                }
            )
        } else if (currentUserId != listing.sellerId) {
            startInquiry(
                listing = listing,
                initialMessage = cleanMsg,
                offerAmount = null,
                onConversationReady = {
                    _statusBanner.value = "Meetup update sent in chat."
                }
            )
        } else {
            _statusBanner.value = "Open Messages to coordinate meetup updates with the buyer."
        }
    }

    fun updateSearchQuery(query: String) {
        _filterState.update { it.copy(query = query) }
        if (searchDebounceMs <= 0L) {
            _debouncedQuery.value = query
        }
    }

    fun selectCategory(category: ListingCategory?) {
        _filterState.update { state ->
            val currentHierarchyLegacy = state.selectedCategoryL1?.let {
                MarketplaceCategories.resolveListingCategory(
                    it,
                    state.selectedCategoryL2,
                    state.selectedCategoryL3
                )
            }
            val keepHierarchy = category != null && currentHierarchyLegacy == category
            state.copy(
                selectedCategory = category,
                selectedCategoryL1 = if (keepHierarchy) state.selectedCategoryL1 else null,
                selectedCategoryL2 = if (keepHierarchy) state.selectedCategoryL2 else null,
                selectedCategoryL3 = if (keepHierarchy) state.selectedCategoryL3 else null,
                selectedCategoryL4 = if (keepHierarchy) state.selectedCategoryL4 else null,
                attributeFilters = emptyMap()
            )
        }
    }

    fun selectCategoryL1(level1Name: String?) {
        val resolvedL1 = MarketplaceCategories.findLevel1(level1Name)
        if (resolvedL1 == null) {
            clearCategoryHierarchy()
            return
        }
        _filterState.update { state ->
            val changed = !state.selectedCategoryL1.equals(resolvedL1.name, ignoreCase = true)
            state.copy(
                selectedCategory = resolvedL1.legacyCategory,
                selectedCategoryL1 = resolvedL1.name,
                selectedCategoryL2 = if (changed) null else state.selectedCategoryL2,
                selectedCategoryL3 = if (changed) null else state.selectedCategoryL3,
                selectedCategoryL4 = if (changed) null else state.selectedCategoryL4,
                attributeFilters = if (changed) emptyMap() else state.attributeFilters
            )
        }
    }

    fun selectCategoryL2(level2Name: String?) {
        val clean2 = level2Name?.trim()?.takeIf { it.isNotEmpty() }
        _filterState.update { state ->
            val l1Name = state.selectedCategoryL1 ?: return@update state
            val resolved2 = if (clean2 != null) MarketplaceCategories.findLevel2(l1Name, clean2)?.name else null
            val changed = !state.selectedCategoryL2.equals(resolved2, ignoreCase = true)
            val resolvedLegacy = MarketplaceCategories.resolveListingCategory(l1Name, resolved2, null)
            state.copy(
                selectedCategory = resolvedLegacy,
                selectedCategoryL2 = resolved2,
                selectedCategoryL3 = if (changed) null else state.selectedCategoryL3,
                selectedCategoryL4 = if (changed) null else state.selectedCategoryL4,
                attributeFilters = if (state.selectedCategory != resolvedLegacy) emptyMap() else state.attributeFilters
            )
        }
    }

    fun selectCategoryL3(level3Name: String?) {
        val clean3 = level3Name?.trim()?.takeIf { it.isNotEmpty() }
        _filterState.update { state ->
            val l1Name = state.selectedCategoryL1 ?: return@update state
            val l2Name = state.selectedCategoryL2 ?: return@update state
            val resolved3 = if (clean3 != null) MarketplaceCategories.findLevel3(l1Name, l2Name, clean3)?.name else null
            val changed = !state.selectedCategoryL3.equals(resolved3, ignoreCase = true)
            val resolvedLegacy = MarketplaceCategories.resolveListingCategory(l1Name, l2Name, resolved3)
            state.copy(
                selectedCategory = resolvedLegacy,
                selectedCategoryL3 = resolved3,
                selectedCategoryL4 = if (changed) null else state.selectedCategoryL4,
                attributeFilters = if (state.selectedCategory != resolvedLegacy) emptyMap() else state.attributeFilters
            )
        }
    }

    fun selectCategoryL4(level4Name: String?) {
        val clean4 = level4Name?.trim()?.takeIf { it.isNotEmpty() }
        _filterState.update { state ->
            val l1Name = state.selectedCategoryL1 ?: return@update state
            val l2Name = state.selectedCategoryL2 ?: return@update state
            val l3Name = state.selectedCategoryL3 ?: return@update state
            val resolved4 = if (clean4 != null) {
                MarketplaceCategories.level4For(l1Name, l2Name, l3Name)
                    .firstOrNull { it.equals(clean4, ignoreCase = true) }
            } else null
            state.copy(selectedCategoryL4 = resolved4)
        }
    }

    fun selectCategoryPath(
        level1: String?,
        level2: String?,
        level3: String?,
        level4: String?
    ) {
        val normalized = MarketplaceCategories.normalizeSelection(
            level1 = level1,
            level2 = level2,
            level3 = level3,
            level4 = level4,
            countryCode = _filterState.value.selectedCountryCode
        )
        if (normalized.isEmpty) {
            clearCategoryHierarchy()
            return
        }
        _filterState.update { state ->
            val resolvedLegacy = normalized.resolvedListingCategory
            state.copy(
                selectedCategory = resolvedLegacy,
                selectedCategoryL1 = normalized.level1,
                selectedCategoryL2 = normalized.level2.takeIf { it.isNotBlank() },
                selectedCategoryL3 = normalized.level3.takeIf { it.isNotBlank() },
                selectedCategoryL4 = normalized.level4.takeIf { it.isNotBlank() },
                attributeFilters = if (state.selectedCategory != resolvedLegacy) emptyMap() else state.attributeFilters
            )
        }
    }

    /**
     * Jumps from a listing's category breadcrumb into Discover while resetting transient
     * search/facet filters and preserving the user's saved region, GPS location, and sort.
     */
    fun jumpToCategoryPath(
        level1: String?,
        level2: String?,
        level3: String?,
        level4: String?
    ) {
        val normalized = MarketplaceCategories.normalizeSelection(
            level1 = level1,
            level2 = level2,
            level3 = level3,
            level4 = level4,
            countryCode = _filterState.value.selectedCountryCode
        )
        if (normalized.isEmpty) {
            clearCategoryHierarchy()
            return
        }
        _filterState.update { state ->
            DiscoverFilterState(
                selectedCategory = normalized.resolvedListingCategory,
                selectedCategoryL1 = normalized.level1,
                selectedCategoryL2 = normalized.level2.takeIf { it.isNotBlank() },
                selectedCategoryL3 = normalized.level3.takeIf { it.isNotBlank() },
                selectedCategoryL4 = normalized.level4.takeIf { it.isNotBlank() },
                sortOption = state.sortOption,
                userLatitude = state.userLatitude,
                userLongitude = state.userLongitude,
                gpsLocationLabel = state.gpsLocationLabel,
                maxDistanceKm = state.maxDistanceKm,
                selectedCountryCode = state.selectedCountryCode,
                selectedState = state.selectedState,
                selectedCity = state.selectedCity,
                selectedLocality = state.selectedLocality
            )
        }
        _debouncedQuery.value = ""
    }

    fun clearCategoryHierarchy() {
        _filterState.update {
            it.copy(
                selectedCategory = null,
                selectedCategoryL1 = null,
                selectedCategoryL2 = null,
                selectedCategoryL3 = null,
                selectedCategoryL4 = null,
                attributeFilters = emptyMap()
            )
        }
    }

    fun toggleAttributeFilter(key: String, value: String) {
        _filterState.update { state ->
            val next = state.attributeFilters.toMutableMap()
            if (next[key] == value) {
                next.remove(key)
            } else {
                next[key] = value
            }
            state.copy(attributeFilters = next)
        }
    }

    fun updateFilterOptions(
        maxPrice: Double?,
        onlyBusinessSellers: Boolean,
        onlySaved: Boolean,
        sortOption: SortOption,
        maxDistanceKm: Double? = _filterState.value.maxDistanceKm,
        minPrice: Double? = _filterState.value.minPrice,
        conditionFilter: String? = _filterState.value.conditionFilter,
        postedWithin: PostedWithin = _filterState.value.postedWithin
    ) {
        _filterState.update {
            it.copy(
                minPrice = minPrice,
                maxPrice = maxPrice,
                conditionFilter = conditionFilter?.trim()?.takeIf { c -> c.isNotEmpty() },
                postedWithin = postedWithin,
                onlyBusinessSellers = onlyBusinessSellers,
                onlySaved = onlySaved,
                sortOption = sortOption,
                maxDistanceKm = maxDistanceKm
            )
        }
    }

    fun selectCarryabilityFilter(tier: CarryabilityTier?) {
        _filterState.update { state ->
            val next = if (state.carryabilityFilter == tier) null else tier
            state.copy(carryabilityFilter = next)
        }
    }

    fun toggleGarageSaleFilter(tag: String? = null, onlyGarageSale: Boolean? = null) {
        val cleanTag = tag?.trim()?.takeIf { it.isNotEmpty() }
        _filterState.update { state ->
            if (cleanTag != null) {
                val same = state.garageSaleTagFilter.equals(cleanTag, ignoreCase = true)
                state.copy(
                    onlyGarageSale = !same,
                    garageSaleTagFilter = if (same) null else cleanTag
                )
            } else {
                val nextOnly = onlyGarageSale ?: !state.onlyGarageSale
                state.copy(
                    onlyGarageSale = nextOnly,
                    garageSaleTagFilter = if (nextOnly) state.garageSaleTagFilter else null
                )
            }
        }
    }

    fun clearGarageSaleFilter() {
        _filterState.update { it.copy(onlyGarageSale = false, garageSaleTagFilter = null) }
    }

    fun toggleWantedFilter(onlyWanted: Boolean? = null) {
        _filterState.update { state ->
            state.copy(onlyWanted = onlyWanted ?: !state.onlyWanted)
        }
    }

    fun selectExchangeModeFilter(mode: ExchangeMode?) {
        _filterState.update { state ->
            val next = if (mode != null && state.exchangeModeFilter == mode) null else mode
            state.copy(exchangeModeFilter = next)
        }
    }

    fun selectCampusFilter(campus: String?) {
        val clean = campus?.trim()?.takeIf { it.isNotEmpty() }
        _filterState.update { state ->
            val next = if (clean != null && state.campusFilter.equals(clean, ignoreCase = true)) null else clean
            state.copy(campusFilter = next)
        }
    }

    fun toggleBudgetUnder20Filter() {
        _filterState.update { state ->
            val nextMax = if (state.maxPrice == 20.0) null else 20.0
            state.copy(maxPrice = nextMax)
        }
    }

    fun setGpsLocation(latitude: Double, longitude: Double, label: String) {
        val trimmed = label.trim()
        val looksLikeRawCoords = trimmed.startsWith("GPS (", ignoreCase = true) ||
            Regex("""-?\d{1,3}\.\d+\s*,\s*-?\d{1,3}\.\d+""").containsMatchIn(trimmed)
        val cleanLabel = if (trimmed.isBlank() || looksLikeRawCoords) {
            "Nearby area (~1.1 km)"
        } else {
            trimmed
        }
        val preferredRadiusKm = defaultRadiusKm.value.takeIf { it > 0L }?.toDouble()
        _filterState.update {
            it.copy(
                userLatitude = latitude,
                userLongitude = longitude,
                gpsLocationLabel = cleanLabel,
                maxDistanceKm = it.maxDistanceKm ?: preferredRadiusKm,
                sortOption = SortOption.NEAREST_GPS
            )
        }
        _statusBanner.value = "Area active: $cleanLabel"
    }

    fun clearGpsLocation() {
        val fallbackSort = defaultSortOption.value.takeIf { it != SortOption.NEAREST_GPS }
            ?: SortOption.FEATURED_FIRST
        _filterState.update {
            it.copy(
                userLatitude = null,
                userLongitude = null,
                gpsLocationLabel = null,
                maxDistanceKm = null,
                sortOption = if (it.sortOption == SortOption.NEAREST_GPS) fallbackSort else it.sortOption
            )
        }
    }

    fun selectCountry(countryCode: String?) {
        val clean = countryCode?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
        regionInitializedFromPrefs = true
        userChangedCountryThisSession = true
        _filterState.update { state ->
            val changed = !state.selectedCountryCode.equals(clean, ignoreCase = true)
            val normalizedCat = if (changed && !state.selectedCategoryL1.isNullOrBlank()) {
                MarketplaceCategories.normalizeSelection(
                    level1 = state.selectedCategoryL1,
                    level2 = state.selectedCategoryL2,
                    level3 = state.selectedCategoryL3,
                    level4 = state.selectedCategoryL4,
                    countryCode = clean
                )
            } else {
                null
            }
            state.copy(
                selectedCountryCode = clean,
                selectedState = if (changed) null else state.selectedState,
                selectedCity = if (changed) null else state.selectedCity,
                selectedLocality = if (changed) null else state.selectedLocality,
                selectedCategoryL1 = if (normalizedCat != null) normalizedCat.level1.takeIf { it.isNotBlank() } else state.selectedCategoryL1,
                selectedCategoryL2 = if (normalizedCat != null) normalizedCat.level2.takeIf { it.isNotBlank() } else state.selectedCategoryL2,
                selectedCategoryL3 = if (normalizedCat != null) normalizedCat.level3.takeIf { it.isNotBlank() } else state.selectedCategoryL3,
                selectedCategoryL4 = if (normalizedCat != null) normalizedCat.level4.takeIf { it.isNotBlank() } else state.selectedCategoryL4
            )
        }
        persistRegionSelection(_filterState.value)
    }

    fun resetToDetectedCountry() {
        val code = _detectedCountryCode.value ?: return
        selectCountry(code)
    }

    fun selectState(stateName: String?) {
        val clean = stateName?.trim()?.takeIf { it.isNotEmpty() }
        regionInitializedFromPrefs = true
        userChangedCountryThisSession = true
        _filterState.update { current ->
            val changed = !current.selectedState.equals(clean, ignoreCase = true)
            current.copy(
                selectedState = clean,
                selectedCity = if (changed) null else current.selectedCity,
                selectedLocality = if (changed) null else current.selectedLocality
            )
        }
        persistRegionSelection(_filterState.value)
    }

    fun selectCity(cityName: String?) {
        val clean = cityName?.trim()?.takeIf { it.isNotEmpty() }
        regionInitializedFromPrefs = true
        userChangedCountryThisSession = true
        _filterState.update { current ->
            val changed = !current.selectedCity.equals(clean, ignoreCase = true)
            current.copy(
                selectedCity = clean,
                selectedLocality = if (changed) null else current.selectedLocality
            )
        }
        persistRegionSelection(_filterState.value)
    }

    fun selectLocality(localityName: String?) {
        val clean = localityName?.trim()?.takeIf { it.isNotEmpty() }
        regionInitializedFromPrefs = true
        userChangedCountryThisSession = true
        _filterState.update { it.copy(selectedLocality = clean) }
        persistRegionSelection(_filterState.value)
    }

    fun selectRegion(
        countryCode: String?,
        stateName: String?,
        cityName: String?,
        localityName: String?
    ) {
        val cleanCountry = countryCode?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
        val cleanState = stateName?.trim()?.takeIf { it.isNotEmpty() }
        val cleanCity = cityName?.trim()?.takeIf { it.isNotEmpty() }
        val cleanLocality = localityName?.trim()?.takeIf { it.isNotEmpty() }
        regionInitializedFromPrefs = true
        userChangedCountryThisSession = true
        _filterState.update { state ->
            val changed = !state.selectedCountryCode.equals(cleanCountry, ignoreCase = true)
            val normalizedCat = if (changed && !state.selectedCategoryL1.isNullOrBlank()) {
                MarketplaceCategories.normalizeSelection(
                    level1 = state.selectedCategoryL1,
                    level2 = state.selectedCategoryL2,
                    level3 = state.selectedCategoryL3,
                    level4 = state.selectedCategoryL4,
                    countryCode = cleanCountry
                )
            } else {
                null
            }
            state.copy(
                selectedCountryCode = cleanCountry,
                selectedState = cleanState,
                selectedCity = cleanCity,
                selectedLocality = cleanLocality,
                selectedCategoryL1 = if (normalizedCat != null) normalizedCat.level1.takeIf { it.isNotBlank() } else state.selectedCategoryL1,
                selectedCategoryL2 = if (normalizedCat != null) normalizedCat.level2.takeIf { it.isNotBlank() } else state.selectedCategoryL2,
                selectedCategoryL3 = if (normalizedCat != null) normalizedCat.level3.takeIf { it.isNotBlank() } else state.selectedCategoryL3,
                selectedCategoryL4 = if (normalizedCat != null) normalizedCat.level4.takeIf { it.isNotBlank() } else state.selectedCategoryL4
            )
        }
        persistRegionSelection(_filterState.value)
    }

    fun clearLocationFilter() {
        regionInitializedFromPrefs = true
        userChangedCountryThisSession = true
        _filterState.update {
            it.copy(
                selectedCountryCode = null,
                selectedState = null,
                selectedCity = null,
                selectedLocality = null
            )
        }
        persistRegionSelection(_filterState.value)
    }

    fun clearAllFilters() {
        regionInitializedFromPrefs = true
        userChangedCountryThisSession = true
        val preferredSort = defaultSortOption.value.takeIf { it != SortOption.NEAREST_GPS }
            ?: SortOption.FEATURED_FIRST
        _filterState.value = DiscoverFilterState(sortOption = preferredSort)
        _debouncedQuery.value = ""
        persistRegionSelection(_filterState.value)
    }

    fun restoreFilterState(snapshot: DiscoverFilterState) {
        regionInitializedFromPrefs = true
        userChangedCountryThisSession = true
        _filterState.value = snapshot
        _debouncedQuery.value = snapshot.query
        persistRegionSelection(snapshot)
    }

    fun setActiveConversation(conversationId: String?) {
        _activeConversationId.value = conversationId
    }

    fun clearActiveConversation(conversationId: String) {
        if (_activeConversationId.value == conversationId) {
            _activeConversationId.value = null
        }
    }

    fun loadListingComments(listingId: String?, fallbackPhotos: List<String> = emptyList()) {
        _viewedListingId.value = listingId
        if (listingId.isNullOrBlank()) {
            _viewedListingGalleryPhotos.value = emptyList()
            return
        }
        _viewedListingGalleryPhotos.value = fallbackPhotos
        viewModelScope.launch {
            val gallery = repository.getListingGalleryPhotos(listingId).getOrNull().orEmpty()
            if (_viewedListingId.value == listingId && gallery.isNotEmpty()) {
                _viewedListingGalleryPhotos.value = gallery
            }
        }
    }

    fun loadSellerAndBusiness(sellerId: String, businessId: String?) {
        _viewedSellerId.value = sellerId
        val knownActiveBiz = (activeBusinessesState.value as? UiState.Success)
            ?.data
            ?.firstOrNull { it.ownerId == sellerId || (businessId != null && it.id == businessId) }
        _viewedSellerProfile.value = allSellersMap.value[sellerId]
        _viewedBusinessPage.value = knownActiveBiz
        viewModelScope.launch {
            val fetchedSeller = repository.getSellerProfileOnce(sellerId).getOrNull()
                ?: allSellersMap.value[sellerId]
            val fetchedBiz = knownActiveBiz
                ?: if (businessId != null) repository.getBusinessPageOnce(businessId).getOrNull() else null
            if (fetchedSeller != null) {
                _extraSellersCache.update { cache ->
                    val next = cache.toMutableMap()
                    if (next.size >= 100 && sellerId !in next) {
                        next.keys.firstOrNull()?.let { next.remove(it) }
                    }
                    next[sellerId] = fetchedSeller
                    next
                }
            }
            if (_viewedSellerId.value == sellerId) {
                _viewedSellerProfile.value = fetchedSeller
                _viewedBusinessPage.value = fetchedBiz
            }
        }
    }

    fun toggleSaveListing(listing: Listing) {
        val isSaved = listing.id in savedListingIds.value
        viewModelScope.launch {
            val res = repository.toggleSaveListing(listing, isSaved)
            res.onFailure { _statusBanner.value = it.localizedMessage ?: "Unable to update saved status" }
        }
    }

    fun computeComparablePriceGuidance(
        category: ListingCategory,
        currencyCode: String,
        level2Category: String = "",
        condition: String = "",
        excludeListingId: String? = null
    ): ComparablePriceGuidance {
        val pool = (activeListingsState.value as? UiState.Success)?.data.orEmpty()
        return ComparablePriceCalculator.calculate(
            allListings = pool,
            category = category,
            currencyCode = currencyCode,
            level2Category = level2Category,
            condition = condition,
            excludeListingId = excludeListingId
        )
    }

    fun createListing(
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
        moderationFlagDetails: String? = null,
        moderationReportReason: ReportReason = ReportReason.MISLEADING,
        onSuccess: (String) -> Unit
    ) {
        if (_isBusy.value) return
        val profile = mySellerProfile.value ?: SellerProfile(
            userId = currentUserId,
            displayName = currentUserDisplayName.ifBlank { "Local Neighbor" }
        )
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val silentOrigin = resolveSilentOriginForPublish()
                val result = repository.createListing(
                    sellerProfile = profile,
                    businessPage = myBusinessPage.value,
                    title = title,
                    description = description,
                    category = category,
                    price = price,
                    priceType = priceType,
                    locationName = locationName,
                    attributes = attributes,
                    tags = tags,
                    promotionTier = promotionTier,
                    payOneTime = payOneTime,
                    latitude = latitude,
                    longitude = longitude,
                    countryCode = countryCode,
                    countryName = countryName,
                    state = state,
                    city = city,
                    locality = locality,
                    currencyCode = currencyCode,
                    photoUrls = photoUrls,
                    safeZoneName = safeZoneName,
                    buyerProtectionEnabled = buyerProtectionEnabled,
                    condition = condition,
                    expiresAt = expiresAt,
                    initialStatus = initialStatus,
                    carryability = carryability,
                    estimatedDimensions = estimatedDimensions,
                    garageSaleTag = garageSaleTag,
                    garageSaleWindow = garageSaleWindow,
                    availableCount = availableCount,
                    postedFromCountryCode = silentOrigin?.countryCode.orEmpty(),
                    sellerHomeCountryCode = profile.countryCode,
                    originConfidence = silentOrigin?.confidence?.name.orEmpty()
                )
                result.onSuccess { newId ->
                    val resolvedCountry = countryCode.ifBlank {
                        profile.countryCode.ifBlank { MarketplaceRegions.defaultCountryCode() }
                    }
                    val resolvedCurrency = currencyCode.ifBlank { MarketplaceRegions.currencyCodeForCountry(resolvedCountry) }
                    if (!moderationFlagDetails.isNullOrBlank()) {
                        runCatching {
                            repository.submitSafetyReport(
                                targetType = ReportTargetType.LISTING,
                                targetId = newId,
                                targetLabel = title.trim().take(120),
                                reason = moderationReportReason,
                                details = moderationFlagDetails.trim().take(500)
                            )
                        }
                    }
                    runCatching { preferencesStore?.clearListingDraft() }
                    _statusBanner.value = when {
                        initialStatus == ListingStatus.PENDING ->
                            "Listing saved as Pending and queued for human safety review."
                        promotionTier != PromotionTier.NONE && payOneTime ->
                            "Listing published! Paid ${promotionTier.badgeText} (${promotionTier.localizedOneTimePriceLabel(resolvedCurrency, resolvedCountry)}) logged as Pending Payment Verification."
                        promotionTier != PromotionTier.NONE ->
                            "Published as ${promotionTier.badgeText} using plan credits!"
                        else -> "Listing published to marketplace!"
                    }
                    onSuccess(newId)
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to publish listing"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Failed to publish listing"
            } finally {
                _isBusy.value = false
            }
        }
    }

    data class BatchListingDraftSpec(
        val title: String,
        val description: String,
        val category: ListingCategory,
        val condition: String,
        val price: Double,
        val photoUrls: List<String>,
        val attributes: Map<String, String>,
        val tags: List<String>,
        val carryability: CarryabilityTier,
        val estimatedDimensions: String,
        val garageSaleTag: String,
        val garageSaleWindow: String
    )

    suspend fun createBatchListings(
        items: List<BatchListingDraftSpec>,
        locationName: String,
        latitude: Double?,
        longitude: Double?,
        countryCode: String,
        countryName: String,
        state: String,
        city: String,
        locality: String,
        currencyCode: String,
        safeZoneName: String,
        buyerProtectionEnabled: Boolean
    ): Result<Int> {
        if (items.isEmpty()) return Result.failure(IllegalArgumentException("Select at least 1 draft to publish."))
        val profile = mySellerProfile.value ?: SellerProfile(
            userId = currentUserId,
            displayName = currentUserDisplayName.ifBlank { "Local Neighbor" }
        )
        _isBusy.value = true
        var published = 0
        return try {
            val silentOrigin = resolveSilentOriginForPublish()
            for (item in items) {
                val categorySelection = CategorySelection.defaultFor(item.category)
                val combinedAttrs = MarketplaceCategories.applyToAttributes(
                    attributes = item.attributes.toMutableMap().apply {
                        if (item.condition.isNotBlank()) put("condition", item.condition)
                    },
                    selection = categorySelection
                )
                val priceType = if (item.price <= 0.0) PriceType.FREE else PriceType.NEGOTIABLE
                val res = repository.createListing(
                    sellerProfile = profile,
                    businessPage = myBusinessPage.value,
                    title = item.title,
                    description = item.description,
                    category = item.category,
                    price = item.price,
                    priceType = priceType,
                    locationName = locationName,
                    attributes = combinedAttrs,
                    tags = item.tags,
                    promotionTier = PromotionTier.NONE,
                    payOneTime = false,
                    latitude = latitude,
                    longitude = longitude,
                    countryCode = countryCode,
                    countryName = countryName,
                    state = state,
                    city = city,
                    locality = locality,
                    currencyCode = currencyCode,
                    photoUrls = item.photoUrls,
                    safeZoneName = safeZoneName,
                    buyerProtectionEnabled = buyerProtectionEnabled,
                    condition = item.condition,
                    carryability = item.carryability,
                    estimatedDimensions = item.estimatedDimensions,
                    garageSaleTag = item.garageSaleTag,
                    garageSaleWindow = item.garageSaleWindow,
                    availableCount = 1,
                    postedFromCountryCode = silentOrigin?.countryCode.orEmpty(),
                    sellerHomeCountryCode = profile.countryCode,
                    originConfidence = silentOrigin?.confidence?.name.orEmpty()
                )
                if (res.isFailure) {
                    val err = res.exceptionOrNull() ?: IllegalStateException("Failed to publish ${item.title}")
                    _statusBanner.value = "Published $published/${items.size} before error: ${err.localizedMessage}"
                    return Result.failure(err)
                }
                published++
            }
            runCatching { preferencesStore?.clearListingDraft() }
            _statusBanner.value = "Published $published listing(s) from Snap & Split!"
            Result.success(published)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _statusBanner.value = e.localizedMessage ?: "Failed to publish batch"
            Result.failure(e)
        } finally {
            _isBusy.value = false
        }
    }

    fun updateListing(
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
        availableCount: Int = 1,
        moderationFlagDetails: String? = null,
        moderationReportReason: ReportReason = ReportReason.MISLEADING,
        onSuccess: () -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.updateListing(
                    listingId = listingId,
                    title = title,
                    description = description,
                    category = category,
                    price = price,
                    priceType = priceType,
                    locationName = locationName,
                    attributes = attributes,
                    tags = tags,
                    status = status,
                    latitude = latitude,
                    longitude = longitude,
                    countryCode = countryCode,
                    countryName = countryName,
                    state = state,
                    city = city,
                    locality = locality,
                    currencyCode = currencyCode,
                    photoUrls = photoUrls,
                    safeZoneName = safeZoneName,
                    buyerProtectionEnabled = buyerProtectionEnabled,
                    condition = condition,
                    expiresAt = expiresAt,
                    carryability = carryability,
                    estimatedDimensions = estimatedDimensions,
                    garageSaleTag = garageSaleTag,
                    garageSaleWindow = garageSaleWindow,
                    availableCount = availableCount
                )
                res.onSuccess {
                    if (!moderationFlagDetails.isNullOrBlank()) {
                        runCatching {
                            repository.submitSafetyReport(
                                targetType = ReportTargetType.LISTING,
                                targetId = listingId,
                                targetLabel = title.trim().take(120),
                                reason = moderationReportReason,
                                details = moderationFlagDetails.trim().take(500)
                            )
                        }
                    }
                    _statusBanner.value = if (status == ListingStatus.PENDING) {
                        "Listing updated as Pending for human safety review."
                    } else {
                        "Listing updated"
                    }
                    onSuccess()
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to update listing"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Failed to update listing"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun toggleListingStatus(listingId: String, nextStatus: ListingStatus) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.toggleListingStatus(listingId, nextStatus)
                res.onSuccess {
                    syncCursorExtraListing(listingId) { item ->
                        if (nextStatus in setOf(ListingStatus.ACTIVE, ListingStatus.RESERVED)) {
                            item.copy(status = nextStatus.name)
                        } else {
                            null
                        }
                    }
                    _statusBanner.value = "Listing set to ${nextStatus.label}"
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Could not update status"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Could not update status"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun toggleAwayMode(pauseAll: Boolean) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.setAwayMode(pauseAll)
                res.onSuccess { count ->
                    if (pauseAll) {
                        _cursorExtraListings.update { list ->
                            list.filter { it.sellerId != currentUserId || it.statusEnum != ListingStatus.ACTIVE }
                        }
                    }
                    _statusBanner.value = if (pauseAll) {
                        if (count > 0) "Away Mode enabled: paused $count active listing(s)."
                        else "Away Mode checked: no active listings to pause."
                    } else {
                        if (count > 0) "Welcome back! Reactivated $count paused listing(s)."
                        else "No paused listings to reactivate."
                    }
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Could not update Away Mode"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Could not update Away Mode"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun updateListingPrice(listingId: String, newPrice: Double, bannerMessage: String = "Price updated") {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.updateListingPrice(listingId, newPrice)
                res.onSuccess {
                    syncCursorExtraListing(listingId) { item ->
                        val prev = item.price
                        val dropped = if (prev > 0.0 && newPrice < prev) prev else item.previousPrice
                        item.copy(price = newPrice, previousPrice = dropped)
                    }
                    _statusBanner.value = bannerMessage
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Could not update price"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Could not update price"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun promoteListing(
        listingId: String,
        tier: PromotionTier,
        payOneTime: Boolean = false,
        currencyCode: String = "",
        countryCode: String = "",
        paymentMethodLabel: String = CheckoutReceipt.PENDING_BILLING_LABEL
    ) {
        if (_isBusy.value) return
        val profile = mySellerProfile.value ?: SellerProfile(
            userId = currentUserId,
            displayName = currentUserDisplayName.ifBlank { "Local Neighbor" },
            promoCredits = 0L
        )
        val resolvedCountry = countryCode.ifBlank {
            profile.countryCode.ifBlank { MarketplaceRegions.defaultCountryCode() }
        }
        val resolvedCurrency = currencyCode.ifBlank { profile.effectiveCurrencyCode }
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.promoteListing(
                    listingId = listingId,
                    tier = tier,
                    sellerProfile = profile,
                    payOneTime = payOneTime,
                    currencyCode = resolvedCurrency,
                    countryCode = resolvedCountry,
                    paymentMethodLabel = paymentMethodLabel
                )
                res.onSuccess {
                    if (!payOneTime) {
                        syncCursorExtraListing(listingId) { item ->
                            item.copy(
                                promoted = true,
                                promotionTier = tier.name,
                                premiumPaymentMode = PremiumPaymentMode.PLAN_CREDIT.name
                            )
                        }
                    }
                    _statusBanner.value = if (payOneTime) {
                        "One-time ${tier.badgeText} boost (${tier.localizedOneTimePriceLabel(resolvedCurrency, resolvedCountry)}) logged as Pending Payment Verification."
                    } else {
                        "Listing boosted with ${tier.badgeText} plan credit!"
                    }
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Could not promote listing"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Could not promote listing"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun submitAdvertisingCampaign(draft: AdCampaignDraft, onSuccess: () -> Unit = {}) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.submitAdvertisingCampaign(draft).onSuccess {
                    _statusBanner.value = "Advertising request submitted for review."
                    onSuccess()
                }.onFailure { error ->
                    _statusBanner.value = error.localizedMessage ?: "Could not submit advertising request."
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _statusBanner.value = error.localizedMessage ?: "Could not submit advertising request."
            } finally {
                _isBusy.value = false
            }
        }
    }

    private fun runAdvertisingAdminAction(successMessage: String, operation: suspend () -> Result<Unit>) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                operation().onSuccess {
                    _statusBanner.value = successMessage
                }.onFailure { error ->
                    _statusBanner.value = error.localizedMessage ?: "Advertising campaign update failed."
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _statusBanner.value = error.localizedMessage ?: "Advertising campaign update failed."
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun quoteAdvertisingCampaign(campaignId: String, amount: Double, currencyCode: String, adminNotes: String) =
        runAdvertisingAdminAction("Campaign quote sent to advertiser.") {
            repository.quoteAdvertisingCampaign(campaignId, amount, currencyCode, adminNotes)
        }

    fun verifyAdvertisingCampaignPayment(campaignId: String) =
        runAdvertisingAdminAction("Campaign payment marked as verified.") {
            repository.verifyAdvertisingCampaignPayment(campaignId)
        }

    fun publishAdvertisingCampaign(campaignId: String) =
        runAdvertisingAdminAction("Advertising campaign published.") {
            repository.publishAdvertisingCampaign(campaignId)
        }

    fun pauseAdvertisingCampaign(campaignId: String, adminNotes: String = "") =
        runAdvertisingAdminAction("Advertising campaign paused.") {
            repository.pauseAdvertisingCampaign(campaignId, adminNotes)
        }

    fun resumeAdvertisingCampaign(campaignId: String) =
        runAdvertisingAdminAction("Advertising campaign resumed live.") {
            repository.resumeAdvertisingCampaign(campaignId)
        }

    fun completeAdvertisingCampaign(campaignId: String) =
        runAdvertisingAdminAction("Advertising campaign marked completed.") {
            repository.completeAdvertisingCampaign(campaignId)
        }

    fun rejectAdvertisingCampaign(campaignId: String, adminNotes: String) =
        runAdvertisingAdminAction("Advertising campaign rejected.") {
            repository.rejectAdvertisingCampaign(campaignId, adminNotes)
        }

    fun markListingSold(listingId: String) {
        toggleListingStatus(listingId, ListingStatus.SOLD)
    }

    fun updateListingQuantity(listingId: String, availableCount: Int) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.updateListingQuantity(listingId, availableCount).onSuccess {
                    syncCursorExtraListing(listingId) { it.copy(availableCount = availableCount.coerceIn(1, 9999)) }
                    _statusBanner.value = "Stock updated to ${availableCount.coerceIn(1, 9999)} available"
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Could not update stock quantity"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Could not update stock quantity"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun sellOneOrMarkSold(listingId: String) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.sellOneOrMarkSold(listingId).onSuccess { remaining ->
                    syncCursorExtraListing(listingId) { item ->
                        if (remaining > 0) item.copy(availableCount = remaining) else null
                    }
                    _statusBanner.value = if (remaining > 0) {
                        "Marked 1 sold — $remaining unit(s) still available"
                    } else {
                        "Last unit sold — listing marked Sold"
                    }
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Could not record unit sale"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Could not record unit sale"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun claimBoostGuaranteeRefund(listingId: String, onSuccess: () -> Unit = {}) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.claimBoostGuaranteeRefund(listingId).onSuccess { refunded ->
                    syncCursorExtraListing(listingId) { item ->
                        item.copy(
                            promoted = false,
                            promotionTier = PromotionTier.NONE.name,
                            boostGuaranteeRefunded = true
                        )
                    }
                    _statusBanner.value = "Inquiry Guarantee: +$refunded promo credit refunded to your account!"
                    onSuccess()
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Not eligible for Inquiry Guarantee refund"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Not eligible for Inquiry Guarantee refund"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun deleteListing(listingId: String, onSuccess: () -> Unit = {}) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.deleteListing(listingId)
                res.onSuccess {
                    syncCursorExtraListing(listingId) { null }
                    _statusBanner.value = "Listing removed"
                    onSuccess()
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to delete listing"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Failed to delete listing"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun updateSellerProfile(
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
        showLastSeen: Boolean = mySellerProfile.value?.showLastSeen ?: true,
        onSuccess: () -> Unit = {}
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.updateSellerProfile(
                    displayName = displayName,
                    bio = bio,
                    neighborhood = neighborhood,
                    responseRate = responseRate,
                    latitude = latitude,
                    longitude = longitude,
                    countryCode = countryCode,
                    countryName = countryName,
                    state = state,
                    city = city,
                    locality = locality,
                    showLastSeen = showLastSeen
                )
                res.onSuccess {
                    _statusBanner.value = "Seller profile updated"
                    onSuccess()
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to update profile"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Failed to update profile"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun submitVerificationRequest(
        method: VerificationMethodOption,
        submittedNote: String,
        countryCode: String = mySellerProfile.value?.countryCode?.ifBlank { null }
            ?: MarketplaceRegions.defaultCountryCode(),
        onSuccess: () -> Unit = {}
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.submitVerificationRequest(method, submittedNote, countryCode)
                res.onSuccess {
                    _statusBanner.value = "Verification submitted for independent review (Pending)"
                    onSuccess()
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to submit verification request"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Failed to submit verification request"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun refreshLastSeen() {
        viewModelScope.launch {
            runCatching { repository.touchLastSeen() }
        }
    }

    fun saveBusinessPage(
        businessName: String,
        tagline: String,
        description: String,
        categoryFocus: ListingCategory,
        neighborhood: String,
        hoursText: String,
        websiteOrHandle: String,
        serviceTags: List<String>,
        active: Boolean,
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
        registrationDetails: BusinessRegistrationDetails = BusinessRegistrationDetails(),
        onSuccess: () -> Unit = {}
    ) {
        if (_isBusy.value) return
        val plan = mySellerProfile.value?.planEnum ?: MonetizationPlan.PRO_BUSINESS
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.saveBusinessPage(
                    businessName = businessName,
                    tagline = tagline,
                    description = description,
                    categoryFocus = categoryFocus,
                    neighborhood = neighborhood,
                    hoursText = hoursText,
                    websiteOrHandle = websiteOrHandle,
                    serviceTags = serviceTags,
                    active = active,
                    currentPlan = plan,
                    latitude = latitude,
                    longitude = longitude,
                    countryCode = countryCode,
                    countryName = countryName,
                    state = state,
                    city = city,
                    locality = locality,
                    bannerUrl = bannerUrl,
                    logoUrl = logoUrl,
                    returnPolicy = returnPolicy,
                    invoiceAvailable = invoiceAvailable,
                    registrationDetails = registrationDetails
                )
                res.onSuccess {
                    _statusBanner.value = "Business Page published!"
                    onSuccess()
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to save Business Page"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Failed to save Business Page"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun selectMonetizationPlan(
        plan: MonetizationPlan,
        currencyCode: String = mySellerProfile.value?.effectiveCurrencyCode
            ?: MarketplaceRegions.defaultCountry().currencyCode,
        countryCode: String = mySellerProfile.value?.countryCode?.ifBlank { null }
            ?: MarketplaceRegions.defaultCountryCode(),
        paymentMethodLabel: String = CheckoutReceipt.PENDING_BILLING_LABEL,
        onSuccess: () -> Unit = {}
    ) {
        if (_isBusy.value) return
        val currentCredits = mySellerProfile.value?.promoCredits ?: 0L
        val hasBiz = myBusinessPage.value != null
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.selectMonetizationPlan(
                    plan = plan,
                    currentCredits = currentCredits,
                    hasBusinessPage = hasBiz,
                    currencyCode = currencyCode,
                    countryCode = countryCode,
                    paymentMethodLabel = paymentMethodLabel
                )
                res.onSuccess {
                    _statusBanner.value = if (plan.monthlyPriceUsd > 0.0) {
                        "${plan.label} (${plan.localizedMonthlyLabel(currencyCode, countryCode)}) logged as Pending Payment Verification. Entitlements activate after billing confirmation."
                    } else {
                        "Plan updated to ${plan.label}"
                    }
                    onSuccess()
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Could not update plan"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Could not update plan"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun submitProfileReview(
        targetUserId: String,
        orderId: String,
        rating: Int,
        sentiment: ReviewSentiment,
        comment: String,
        listingTitle: String = "",
        reasonTag: String = "",
        reviewRole: ReviewRole = ReviewRole.SELLER_REVIEW,
        onSuccess: () -> Unit = {}
    ) {
        if (_isBusy.value) return
        val reviewerName = mySellerProfile.value?.displayName?.ifBlank { currentUserDisplayName }
            ?: currentUserDisplayName.ifBlank { "Local Neighbor" }
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.submitProfileReview(
                    targetUserId = targetUserId,
                    orderId = orderId,
                    reviewerName = reviewerName,
                    rating = rating,
                    sentiment = sentiment,
                    comment = comment,
                    listingTitle = listingTitle,
                    reasonTag = reasonTag,
                    reviewRole = reviewRole
                )
                res.onSuccess {
                    loadSellerAndBusiness(targetUserId, _viewedBusinessPage.value?.id)
                    _statusBanner.value = "Verified ${sentiment.label} review submitted!"
                    onSuccess()
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Could not submit review"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Could not submit review"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun replyToProfileReview(
        targetUserId: String,
        reviewId: String,
        replyText: String,
        onSuccess: () -> Unit = {}
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.replyToProfileReview(targetUserId, reviewId, replyText)
                res.onSuccess {
                    loadSellerAndBusiness(targetUserId, _viewedBusinessPage.value?.id)
                    _statusBanner.value = "Public reply posted"
                    onSuccess()
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Could not post reply"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Could not post reply"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun reviewSafetyReport(
        reportId: String,
        nextStatus: String,
        resolutionNote: String
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.reviewSafetyReport(reportId, nextStatus, resolutionNote)
                res.onSuccess {
                    _statusBanner.value = "Report marked as $nextStatus"
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to update safety report"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Failed to update safety report"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun moderateReportedListing(
        listingId: String,
        nextStatus: ListingStatus,
        reportId: String? = null,
        resolutionNote: String = ""
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.moderateListingStatus(
                    listingId = listingId,
                    nextStatus = nextStatus,
                    reportId = reportId,
                    resolutionNote = resolutionNote
                )
                res.onSuccess {
                    _statusBanner.value = "Listing moderated: ${nextStatus.label}"
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to moderate listing"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Failed to moderate listing"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun reviewVerificationRequest(
        request: VerificationRequest,
        approve: Boolean,
        decisionNote: String
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.reviewVerificationRequest(request, approve, decisionNote)
                res.onSuccess {
                    _statusBanner.value = if (approve) {
                        "Verification approved for ${request.userId.take(10)}"
                    } else {
                        "Verification request rejected"
                    }
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to process verification request"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Failed to process verification request"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun postListingComment(
        listingId: String,
        text: String,
        commentKind: String = "QUESTION",
        rating: Int? = null,
        onSuccess: () -> Unit = {}
    ) {
        if (_isBusy.value) return
        val authorName = mySellerProfile.value?.displayName?.ifBlank { currentUserDisplayName }
            ?: currentUserDisplayName.ifBlank { "Local Neighbor" }
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.postListingComment(
                    listingId = listingId,
                    authorName = authorName,
                    text = text,
                    commentKind = commentKind,
                    rating = rating
                )
                res.onSuccess {
                    _statusBanner.value = if (commentKind == "REVIEW") "Product review posted" else "Question posted"
                    onSuccess()
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Could not post comment"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Could not post comment"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun submitSafetyReport(
        targetType: ReportTargetType,
        targetId: String,
        targetLabel: String,
        reason: ReportReason,
        details: String,
        onSuccess: () -> Unit = {}
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.submitSafetyReport(targetType, targetId, targetLabel, reason, details)
                res.onSuccess {
                    _statusBanner.value = "Safety report logged for review"
                    onSuccess()
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to submit safety report"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Failed to submit safety report"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun blockUser(
        blockedUserId: String,
        blockedName: String,
        reason: String = "",
        onSuccess: () -> Unit = {}
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.blockUser(blockedUserId, blockedName, reason)
                res.onSuccess {
                    _statusBanner.value = "$blockedName blocked and hidden from feed"
                    onSuccess()
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to block user"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Failed to block user"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun unblockUser(blockedUserId: String) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.unblockUser(blockedUserId)
                res.onSuccess {
                    _statusBanner.value = "User unblocked"
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to unblock user"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Failed to unblock user"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun createEscrowOrder(
        listing: Listing,
        safeZoneName: String,
        onSuccess: (String) -> Unit = {}
    ) {
        if (_isBusy.value) return
        val buyerName = mySellerProfile.value?.displayName?.ifBlank { currentUserDisplayName }
            ?: currentUserDisplayName.ifBlank { "Local Buyer" }
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.createEscrowOrder(listing, buyerName, safeZoneName)
                res.onSuccess { orderId ->
                    _statusBanner.value = "Safe-Meetup order created for ${listing.title.take(36)} (Pay on pickup)"
                    onSuccess(orderId)
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Could not create Safe-Meetup order"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Could not create Safe-Meetup order"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun advanceEscrowOrder(
        order: EscrowOrder,
        nextStatus: EscrowStatus,
        safeZoneName: String? = null,
        enteredPin: String? = null,
        disputeReason: String = ""
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.advanceEscrowOrder(
                    order = order,
                    nextStatus = nextStatus,
                    safeZoneName = safeZoneName,
                    enteredPin = enteredPin,
                    disputeReason = disputeReason
                )
                res.onSuccess {
                    if (nextStatus == EscrowStatus.DISPUTED && disputeReason.isNotBlank()) {
                        runCatching {
                            repository.submitSafetyReport(
                                targetType = ReportTargetType.LISTING,
                                targetId = order.listingId,
                                targetLabel = order.listingTitle.take(120),
                                reason = ReportReason.MISLEADING,
                                details = "Order ${order.id} disputed: ${disputeReason.trim()}".take(500)
                            )
                        }
                    }
                    _statusBanner.value = "Meetup order updated: ${nextStatus.label}"
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Could not update meetup order"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Could not update meetup order"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun resolveDisputedOrder(
        order: EscrowOrder,
        nextStatus: EscrowStatus,
        resolutionNote: String
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.resolveDisputedOrder(order, nextStatus, resolutionNote)
                res.onSuccess {
                    _statusBanner.value = "Dispute resolved as ${nextStatus.label}"
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to resolve disputed order"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Failed to resolve disputed order"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun seedStarterCatalog() {
        if (_isBusy.value) return
        val profile = mySellerProfile.value ?: SellerProfile(
            userId = currentUserId,
            displayName = currentUserDisplayName.ifBlank { "Local Neighbor" }
        )
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.seedStarterCatalog(profile, myBusinessPage.value)
                res.onSuccess { count ->
                    _statusBanner.value = "Added $count starter listings across all categories!"
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to add starter listings"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Failed to add starter listings"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun startInquiry(
        listing: Listing,
        initialMessage: String,
        offerAmount: Double?,
        photoUrl: String = "",
        onConversationReady: (String) -> Unit
    ) {
        if (_isBusy.value) return
        val buyerName = mySellerProfile.value?.displayName?.ifBlank { currentUserDisplayName }
            ?: currentUserDisplayName.ifBlank { "Local Buyer" }
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.startOrSendInitialInquiry(
                    listing = listing,
                    buyerName = buyerName,
                    initialMessage = initialMessage,
                    offerAmount = offerAmount,
                    photoUrl = photoUrl
                )
                res.onSuccess { convId ->
                    onConversationReady(convId)
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Could not start conversation"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Could not start conversation"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun sendMessage(
        conversation: Conversation,
        text: String,
        offerPrice: Double?,
        photoUrl: String = "",
        onSuccess: () -> Unit = {}
    ) {
        if (_isSendingMessage.value) return
        val senderName = mySellerProfile.value?.displayName?.ifBlank { currentUserDisplayName }
            ?: currentUserDisplayName.ifBlank { "Member" }
        viewModelScope.launch {
            _isSendingMessage.value = true
            try {
                val res = repository.sendMessage(conversation, senderName, text, offerPrice, photoUrl)
                res.onSuccess {
                    onSuccess()
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to send message"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Failed to send message"
            } finally {
                _isSendingMessage.value = false
            }
        }
    }

    fun deleteAccountAndData(
        isCloudAccount: Boolean,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.deleteMyAccount()
                res.onSuccess {
                    runCatching { preferencesStore?.clearAll() }
                    clearPaginationCache()
                    clearAllFilters()
                    refreshGuestSyncSummary()
                    _statusBanner.value = if (isCloudAccount) {
                        "Your LocalTrust cloud account and personal profile data have been deleted."
                    } else {
                        "Your local profile, saved ads, and guest listings have been removed."
                    }
                    onSuccess()
                }.onFailure { err ->
                    val msg = err.localizedMessage ?: "Failed to delete account data"
                    _statusBanner.value = msg
                    onError(msg)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Failed to delete account data"
                _statusBanner.value = msg
                onError(msg)
            } finally {
                _isBusy.value = false
            }
        }
    }
}

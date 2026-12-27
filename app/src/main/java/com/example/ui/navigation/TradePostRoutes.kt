package com.example.ui.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.EuPolicySection
import com.example.ui.screens.AdminConsoleTab
import com.example.ui.screens.AiStudioTab
import com.example.ui.screens.BusinessDirectoryScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.MessagesInboxScreen
import com.example.ui.state.MarketplaceViewModel
import com.example.ui.state.UiState

internal object TradePostDestinations {
    const val DISCOVER = "discover"
    const val BUSINESSES = "businesses"
    const val MESSAGES = "messages"
    const val STUDIO = "studio"
    const val LISTING_DETAIL = "listing/{listingId}"
    const val POST_LISTING = "post?editId={editId}&duplicateId={duplicateId}"
    const val STOREFRONT = "storefront/{sellerId}?bizId={bizId}"
    const val CHAT = "chat/{conversationId}"
    const val AI_STUDIO = "ai_studio?tab={tab}&query={query}"
    const val EU_COMPLIANCE = "eu_compliance?section={section}"
    const val ADMIN_CONSOLE = "admin_console?tab={tab}"
    const val SETTINGS = "settings"

    fun listingDetail(id: String) = "listing/${Uri.encode(id)}"

    fun postListing(editId: String? = null, duplicateId: String? = null): String {
        val params = buildList {
            if (editId != null) add("editId=${Uri.encode(editId)}")
            if (duplicateId != null) add("duplicateId=${Uri.encode(duplicateId)}")
        }
        return if (params.isEmpty()) "post" else "post?${params.joinToString("&")}"
    }

    fun storefront(sellerId: String, bizId: String? = null) =
        if (bizId != null) "storefront/${Uri.encode(sellerId)}?bizId=${Uri.encode(bizId)}"
        else "storefront/${Uri.encode(sellerId)}"

    fun chat(conversationId: String) = "chat/${Uri.encode(conversationId)}"

    fun aiStudio(tab: AiStudioTab = AiStudioTab.CHAT, query: String = "") =
        "ai_studio?tab=${Uri.encode(tab.name)}&query=${Uri.encode(query)}"

    fun euCompliance(section: EuPolicySection = EuPolicySection.OVERVIEW) =
        "eu_compliance?section=${Uri.encode(section.name)}"

    fun adminConsole(tab: AdminConsoleTab = AdminConsoleTab.REPORTS) =
        "admin_console?tab=${Uri.encode(tab.name)}"
}

@Composable
internal fun DiscoverRoute(
    viewModel: MarketplaceViewModel,
    currentUserId: String,
    unreadNotificationsCount: Int = 0,
    onOpenNotifications: () -> Unit = {},
    onShowUndoSnackbar: (message: String, actionLabel: String, onUndo: () -> Unit) -> Unit = { _, _, _ -> },
    onFabExpandedChange: (Boolean) -> Unit = {},
    onOpenAdvertise: () -> Unit = {},
    onCompareModeActiveChange: (Boolean) -> Unit = {},
    onNavigateSingleTop: (String) -> Unit
) {
    val filteredListingsState by viewModel.filteredListingsState.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val savedIds by viewModel.savedListingIds.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val allSellersMap by viewModel.allSellersMap.collectAsStateWithLifecycle()
    val savedSearches by viewModel.savedSearches.collectAsStateWithLifecycle()
    val hasMoreListings by viewModel.hasMoreListings.collectAsStateWithLifecycle()
    val isLoadingMore by viewModel.isLoadingMore.collectAsStateWithLifecycle()
    val advertisingState by viewModel.liveAdvertisingCampaignsState.collectAsStateWithLifecycle()
    val advertisingCampaigns = (advertisingState as? UiState.Success)?.data.orEmpty()
    val viewerProfile by viewModel.mySellerProfile.collectAsStateWithLifecycle()
    val availableExtractedSpecChips by viewModel.availableExtractedSpecChips.collectAsStateWithLifecycle()
    val availableGarageSales by viewModel.availableGarageSales.collectAsStateWithLifecycle()
    val availableCampuses by viewModel.availableCampuses.collectAsStateWithLifecycle()
    val followedSellerListings by viewModel.followedSellerListings.collectAsStateWithLifecycle()
    val activeListingsState by viewModel.activeListingsState.collectAsStateWithLifecycle()
    val allActiveListings = remember(activeListingsState) {
        (activeListingsState as? UiState.Success)?.data.orEmpty()
    }
    val detectedCountryCode by viewModel.detectedCountryCode.collectAsStateWithLifecycle()
    val activeBusinessesState by viewModel.activeBusinessesState.collectAsStateWithLifecycle()
    val businessesByOwnerId = remember(activeBusinessesState) {
        (activeBusinessesState as? UiState.Success)?.data.orEmpty().associateBy { it.ownerId }
    }
    val discoverLayoutMode by viewModel.discoverLayoutMode.collectAsStateWithLifecycle()
    val distanceUnit by viewModel.distanceUnit.collectAsStateWithLifecycle()
    val dataSaverEnabled by viewModel.dataSaverEnabled.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()

    DiscoverScreen(
        listingsState = filteredListingsState,
        allActiveListings = allActiveListings,
        advertisingCampaigns = advertisingCampaigns,
        viewerProfile = viewerProfile,
        filterState = filterState,
        savedIds = savedIds,
        currentUserId = currentUserId,
        isBusy = isBusy,
        onSearchChange = viewModel::updateSearchQuery,
        onSelectCategory = viewModel::selectCategory,
        onToggleAttribute = viewModel::toggleAttributeFilter,
        onApplyFilterOptions = viewModel::updateFilterOptions,
        onClearFilters = {
            val previous = viewModel.filterState.value
            viewModel.clearAllFilters()
            onShowUndoSnackbar("Filters cleared", "Undo") {
                viewModel.restoreFilterState(previous)
            }
        },
        onListingClick = { listing ->
            onNavigateSingleTop(TradePostDestinations.listingDetail(listing.id))
        },
        onToggleSave = viewModel::toggleSaveListing,
        onPostListingClick = { onNavigateSingleTop(TradePostDestinations.postListing()) },
        onSeedStarterClick = viewModel::seedStarterCatalog,
        sellersById = allSellersMap,
        onGpsResolved = viewModel::setGpsLocation,
        onClearGps = viewModel::clearGpsLocation,
        onGpsError = viewModel::showStatusMessage,
        onOpenAiStudio = { tab, q ->
            onNavigateSingleTop(TradePostDestinations.aiStudio(tab, q))
        },
        onSelectCountry = viewModel::selectCountry,
        onSelectState = viewModel::selectState,
        onSelectCity = viewModel::selectCity,
        onSelectLocality = viewModel::selectLocality,
        onSelectRegion = viewModel::selectRegion,
        onClearLocation = viewModel::clearLocationFilter,
        onSelectCategoryL1 = viewModel::selectCategoryL1,
        onSelectCategoryL2 = viewModel::selectCategoryL2,
        onSelectCategoryL3 = viewModel::selectCategoryL3,
        onSelectCategoryL4 = viewModel::selectCategoryL4,
        onSelectCategoryPath = viewModel::selectCategoryPath,
        onClearCategoryHierarchy = viewModel::clearCategoryHierarchy,
        savedSearches = savedSearches,
        hasMoreListings = hasMoreListings,
        onLoadMore = viewModel::loadMoreListings,
        onSaveSearch = viewModel::saveCurrentSearch,
        onRemoveSavedSearch = { term ->
            viewModel.removeSavedSearch(term)
            onShowUndoSnackbar("Removed \"$term\"", "Undo") {
                viewModel.saveCurrentSearch(term)
            }
        },
        onHomeShortcutClick = viewModel::applyHomeShortcut,
        onApplyExtraFilterOptions = { minPrice, condition, postedWithin ->
            val current = viewModel.filterState.value
            viewModel.updateFilterOptions(
                maxPrice = current.maxPrice,
                onlyBusinessSellers = current.onlyBusinessSellers,
                onlySaved = current.onlySaved,
                sortOption = current.sortOption,
                maxDistanceKm = current.maxDistanceKm,
                minPrice = minPrice,
                conditionFilter = condition,
                postedWithin = postedWithin
            )
        },
        isLoadingMore = isLoadingMore,
        availableExtractedSpecChips = availableExtractedSpecChips,
        availableGarageSales = availableGarageSales,
        availableCampuses = availableCampuses,
        onSelectCarryability = viewModel::selectCarryabilityFilter,
        onToggleGarageSale = viewModel::toggleGarageSaleFilter,
        onToggleWanted = viewModel::toggleWantedFilter,
        onSelectExchangeMode = viewModel::selectExchangeModeFilter,
        onSelectCampus = viewModel::selectCampusFilter,
        onToggleBudgetUnder20 = viewModel::toggleBudgetUnder20Filter,
        onOpenEuCompliance = { section ->
            onNavigateSingleTop(TradePostDestinations.euCompliance(section))
        },
        detectedCountryCode = detectedCountryCode,
        onResetToDetectedCountry = viewModel::resetToDetectedCountry,
        businessesByOwnerId = businessesByOwnerId,
        followedSellerListings = followedSellerListings,
        unreadNotificationsCount = unreadNotificationsCount,
        onOpenNotifications = onOpenNotifications,
        onOpenSettings = { onNavigateSingleTop(TradePostDestinations.SETTINGS) },
        layoutMode = discoverLayoutMode,
        onChangeLayoutMode = viewModel::setDiscoverLayoutMode,
        distanceUnit = distanceUnit,
        dataSaverEnabled = dataSaverEnabled,
        isRefreshing = isRefreshing,
        onRefresh = viewModel::refreshMarketplaceData,
        onFabExpandedChange = onFabExpandedChange,
        isAdmin = isAdmin,
        onOpenAdminAds = {
            onNavigateSingleTop(TradePostDestinations.adminConsole(AdminConsoleTab.ADS))
        },
        onOpenAdvertise = onOpenAdvertise,
        onCompareModeActiveChange = onCompareModeActiveChange
    )
}

@Composable
internal fun BusinessDirectoryRoute(
    viewModel: MarketplaceViewModel,
    onNavigateSingleTop: (String) -> Unit,
    onOpenStudioBusinessSetup: () -> Unit
) {
    val activeBusinessesState by viewModel.activeBusinessesState.collectAsStateWithLifecycle()
    val activeListingsState by viewModel.activeListingsState.collectAsStateWithLifecycle()
    val myBusinessPage by viewModel.myBusinessPage.collectAsStateWithLifecycle()
    val allSellersMap by viewModel.allSellersMap.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val detectedCountryCode by viewModel.detectedCountryCode.collectAsStateWithLifecycle()
    val distanceUnit by viewModel.distanceUnit.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

    val allActive = remember(activeListingsState) {
        (activeListingsState as? UiState.Success)?.data.orEmpty()
    }
    BusinessDirectoryScreen(
        businessesState = activeBusinessesState,
        allActiveListings = allActive,
        hasOwnBusinessPage = myBusinessPage != null,
        onBusinessClick = { biz ->
            onNavigateSingleTop(TradePostDestinations.storefront(biz.ownerId, biz.id))
        },
        onSetupBusinessClick = onOpenStudioBusinessSetup,
        sellersById = allSellersMap,
        userLatitude = filterState.userLatitude,
        userLongitude = filterState.userLongitude,
        filterState = filterState,
        onSelectCountry = viewModel::selectCountry,
        onSelectState = viewModel::selectState,
        onSelectCity = viewModel::selectCity,
        onSelectLocality = viewModel::selectLocality,
        onSelectRegion = viewModel::selectRegion,
        onClearLocation = viewModel::clearLocationFilter,
        detectedCountryCode = detectedCountryCode,
        onResetToDetectedCountry = viewModel::resetToDetectedCountry,
        distanceUnit = distanceUnit,
        isRefreshing = isRefreshing,
        onRefresh = viewModel::refreshMarketplaceData
    )
}

@Composable
internal fun MessagesRoute(
    viewModel: MarketplaceViewModel,
    currentUserId: String,
    isCloudSignedIn: Boolean,
    isSigningInToCloud: Boolean,
    cloudAuthError: String?,
    onSignInWithGoogleClick: () -> Unit,
    onNavigateSingleTop: (String) -> Unit,
    onNavigateDiscover: () -> Unit,
    onSelectConversation: ((String) -> Unit)? = null
) {
    val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val activeListingsState by viewModel.activeListingsState.collectAsStateWithLifecycle()
    val myListingsState by viewModel.myListingsState.collectAsStateWithLifecycle()
    val allSellersMap by viewModel.allSellersMap.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

    val allActive = (activeListingsState as? UiState.Success)?.data.orEmpty()
    val myList = (myListingsState as? UiState.Success)?.data.orEmpty()
    val listingsById = remember(allActive, myList) {
        (allActive + myList).associateBy { it.id }
    }

    MessagesInboxScreen(
        conversationsState = conversationsState,
        currentUserId = currentUserId,
        onConversationClick = { conv ->
            if (onSelectConversation != null) {
                onSelectConversation(conv.id)
            } else {
                onNavigateSingleTop(TradePostDestinations.chat(conv.id))
            }
        },
        sellersById = allSellersMap,
        availableListings = allActive,
        listingsById = listingsById,
        isCloudSignedIn = isCloudSignedIn,
        isSigningInToCloud = isSigningInToCloud,
        cloudAuthError = cloudAuthError,
        onSignInWithGoogleClick = onSignInWithGoogleClick,
        onStartListingChat = { listing, msg, offer ->
            viewModel.startInquiry(listing, msg, offer) { convId ->
                if (onSelectConversation != null) {
                    onSelectConversation(convId)
                } else {
                    onNavigateSingleTop(TradePostDestinations.chat(convId))
                }
            }
        },
        onBrowseDiscoverClick = onNavigateDiscover,
        isRefreshing = isRefreshing,
        onRefresh = viewModel::refreshMarketplaceData
    )
}

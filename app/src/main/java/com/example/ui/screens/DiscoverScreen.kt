package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.location.LocationHelper
import com.example.location.MapsLauncher
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import com.example.model.AdPlacement
import com.example.model.AdvertisingCampaign
import com.example.model.BusinessPage
import com.example.model.CarryabilityTier
import com.example.model.LocationPrivacyHelper
import com.example.model.CategoryAttributeRegistry
import com.example.model.CategorySelection
import com.example.model.ComplianceJurisdiction
import com.example.model.DiscoverLayoutMode
import com.example.model.DistanceUnit
import com.example.model.EuPolicySection
import com.example.model.ExchangeMode
import com.example.model.HomeCategoryShortcut
import com.example.model.LISTING_CONDITION_OPTIONS
import com.example.model.Listing
import com.example.model.ListingStatus
import com.example.model.ListingCategory
import com.example.model.MarketplaceCategories
import com.example.model.MarketplaceRegions
import com.example.model.SellerProfile
import com.example.model.haversineDistanceKm
import com.example.model.sanitizeDecimalInput
import com.example.ui.components.CategoryFilterBar
import com.example.ui.components.ListingCard
import com.example.ui.components.ListingCardSkeleton
import com.example.ui.components.ListingCompareSheet
import com.example.ui.components.ListingGridCard
import com.example.ui.components.PromotedSpotlightCard
import com.example.ui.components.RegionFilterBar
import com.example.ui.components.rememberAppHaptics
import com.example.ui.state.DiscoverFilterState
import com.example.ui.state.MarketplaceFeedPolicy
import com.example.ui.state.PostedWithin
import com.example.ui.theme.LocalAiAccentColors
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.MediaScrimPill
import com.example.ui.state.SortOption
import com.example.ui.state.UiState
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class HomeFeedTab(val label: String) {
    ALL("All"),
    RECENT("Recent"),
    NEARBY("Nearby"),
    POPULAR("Popular")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DiscoverScreen(
    listingsState: UiState<List<Listing>>,
    filterState: DiscoverFilterState,
    savedIds: Set<String>,
    currentUserId: String,
    isBusy: Boolean,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (ListingCategory?) -> Unit,
    onToggleAttribute: (String, String) -> Unit,
    onApplyFilterOptions: (Double?, Boolean, Boolean, SortOption, Double?) -> Unit,
    onClearFilters: () -> Unit,
    onListingClick: (Listing) -> Unit,
    onToggleSave: (Listing) -> Unit,
    onPostListingClick: () -> Unit,
    onSeedStarterClick: () -> Unit,
    modifier: Modifier = Modifier,
    sellersById: Map<String, SellerProfile> = emptyMap(),
    onGpsResolved: (Double, Double, String) -> Unit = { _, _, _ -> },
    onClearGps: () -> Unit = {},
    onGpsError: (String) -> Unit = {},
    onOpenAiStudio: (AiStudioTab, String) -> Unit = { _, _ -> },
    onSelectCountry: (String?) -> Unit = {},
    onSelectState: (String?) -> Unit = {},
    onSelectCity: (String?) -> Unit = {},
    onSelectLocality: (String?) -> Unit = {},
    onSelectRegion: ((String?, String?, String?, String?) -> Unit)? = null,
    onClearLocation: () -> Unit = {},
    onSelectCategoryL1: (String?) -> Unit = {},
    onSelectCategoryL2: (String?) -> Unit = {},
    onSelectCategoryL3: (String?) -> Unit = {},
    onSelectCategoryL4: (String?) -> Unit = {},
    onSelectCategoryPath: (String?, String?, String?, String?) -> Unit = { _, _, _, _ -> },
    onClearCategoryHierarchy: () -> Unit = { onSelectCategory(null) },
    savedSearches: List<String> = emptyList(),
    hasMoreListings: Boolean = false,
    onLoadMore: () -> Unit = {},
    onSaveSearch: (String) -> Unit = {},
    onRemoveSavedSearch: (String) -> Unit = {},
    onHomeShortcutClick: (HomeCategoryShortcut) -> Unit = { shortcut ->
        onSelectCategoryPath(shortcut.level1, shortcut.level2, null, null)
    },
    onApplyExtraFilterOptions: (minPrice: Double?, condition: String?, postedWithin: PostedWithin) -> Unit = { _, _, _ -> },
    isLoadingMore: Boolean = false,
    allActiveListings: List<Listing> = emptyList(),
    advertisingCampaigns: List<AdvertisingCampaign> = emptyList(),
    viewerProfile: SellerProfile? = null,
    availableExtractedSpecChips: List<Pair<String, List<String>>> = emptyList(),
    availableGarageSales: List<Pair<String, Int>> = emptyList(),
    availableCampuses: List<Pair<String, Int>> = emptyList(),
    onSelectCarryability: (CarryabilityTier?) -> Unit = {},
    onToggleGarageSale: (tag: String?, onlyGarageSale: Boolean?) -> Unit = { _, _ -> },
    onToggleWanted: (Boolean?) -> Unit = {},
    onSelectExchangeMode: (ExchangeMode?) -> Unit = {},
    onSelectCampus: (String?) -> Unit = {},
    onToggleBudgetUnder20: () -> Unit = {},
    onOpenEuCompliance: (EuPolicySection) -> Unit = {},
    detectedCountryCode: String? = null,
    onResetToDetectedCountry: (() -> Unit)? = null,
    businessesByOwnerId: Map<String, BusinessPage> = emptyMap(),
    followedSellerListings: List<Listing> = emptyList(),
    unreadNotificationsCount: Int = 0,
    onOpenNotifications: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    layoutMode: DiscoverLayoutMode = DiscoverLayoutMode.LIST,
    onChangeLayoutMode: (DiscoverLayoutMode) -> Unit = {},
    distanceUnit: DistanceUnit = DistanceUnit.AUTO,
    dataSaverEnabled: Boolean = false,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onFabExpandedChange: (Boolean) -> Unit = {},
    isAdmin: Boolean = false,
    onOpenAdminAds: () -> Unit = {},
    onOpenAdvertise: () -> Unit = {},
    onCompareModeActiveChange: (Boolean) -> Unit = {}
) {
    var showFilterSheet by remember { mutableStateOf(false) }
    var isLocatingGps by remember { mutableStateOf(false) }
    var emptyAdSlotDismissed by rememberSaveable { mutableStateOf(false) }
    var activeFeedTab by rememberSaveable { mutableStateOf(HomeFeedTab.ALL) }
    var compareModeActive by rememberSaveable { mutableStateOf(false) }
    var selectedCompareIds by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    var showCompareSheet by remember { mutableStateOf(false) }
    LaunchedEffect(compareModeActive) {
        onCompareModeActiveChange(compareModeActive)
    }
    val aiColors = LocalAiAccentColors.current
    fun toggleCompareSelection(listingId: String) {
        selectedCompareIds = when {
            listingId in selectedCompareIds -> selectedCompareIds - listingId
            selectedCompareIds.size >= 3 -> selectedCompareIds.drop(1) + listingId
            else -> selectedCompareIds + listingId
        }
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberAppHaptics()
    val feedListState = rememberLazyListState()
    val shouldExpandFab by remember {
        derivedStateOf {
            feedListState.firstVisibleItemIndex == 0 && feedListState.firstVisibleItemScrollOffset < 80
        }
    }
    LaunchedEffect(shouldExpandFab) {
        onFabExpandedChange(shouldExpandFab)
    }

    val activeListingsSearchIndex = remember(allActiveListings) {
        allActiveListings.map { item ->
            buildString {
                append(item.title.lowercase())
                append('\n')
                append(item.description.lowercase())
                append('\n')
                append(item.locationName.lowercase())
                append('\n')
                append(item.categoryBreadcrumb.lowercase())
                if (item.tags.isNotEmpty()) {
                    append('\n')
                    append(item.tags.joinToString(" ") { it.lowercase() })
                }
            }
        }
    }

    val currentlyLiveCampaigns = remember(advertisingCampaigns) {
        advertisingCampaigns.filter { it.isCurrentlyLive() }
    }
    val selectedCategoryId = remember(filterState.selectedCategoryL1, filterState.selectedCategory) {
        val selected = filterState.selectedCategoryL1.orEmpty()
        MarketplaceCategories.categories.firstOrNull {
            it.id.equals(selected, ignoreCase = true) || it.name.equals(selected, ignoreCase = true)
        }?.id ?: filterState.selectedCategory?.let { legacy ->
            MarketplaceCategories.categories.firstOrNull { it.legacyCategory == legacy }?.id
        }
    }
    fun campaignMatchesArea(campaign: AdvertisingCampaign): Boolean {
        val country = filterState.selectedCountryCode
            ?: viewerProfile?.countryCode?.takeIf { it.isNotBlank() }
            ?: MarketplaceRegions.defaultCountryCode()
        val state = filterState.selectedState ?: viewerProfile?.state
        val city = filterState.selectedCity ?: viewerProfile?.city
        val locality = filterState.selectedLocality ?: viewerProfile?.locality
        if (campaign.countryCode.isNotBlank() && !campaign.countryCode.equals(country, ignoreCase = true)) return false
        if (campaign.state.isNotBlank() &&
            (state.isNullOrBlank() || !campaign.state.equals(state, ignoreCase = true))
        ) return false
        if (campaign.city.isNotBlank() &&
            (city.isNullOrBlank() || !campaign.city.equals(city, ignoreCase = true))
        ) return false
        if (campaign.locality.isNotBlank() &&
            (locality.isNullOrBlank() || !campaign.locality.equals(locality, ignoreCase = true))
        ) return false
        return true
    }
    val homepageHeroCampaign = remember(currentlyLiveCampaigns, filterState, viewerProfile) {
        currentlyLiveCampaigns.firstOrNull {
            AdPlacement.HOMEPAGE_HERO.name in it.placements && campaignMatchesArea(it)
        }
    }
    val homepageSponsoredCampaign = remember(currentlyLiveCampaigns, filterState, viewerProfile) {
        currentlyLiveCampaigns.firstOrNull {
            AdPlacement.HOMEPAGE_SPONSORED.name in it.placements && campaignMatchesArea(it)
        }
    }
    val categoryBannerCampaign = remember(currentlyLiveCampaigns, filterState, selectedCategoryId, viewerProfile) {
        if (selectedCategoryId.isNullOrBlank()) null else currentlyLiveCampaigns.firstOrNull {
            AdPlacement.CATEGORY_BANNER.name in it.placements &&
                selectedCategoryId in it.categoryTargets && campaignMatchesArea(it)
        }
    }
    val categoryFeedCampaign = remember(currentlyLiveCampaigns, filterState, selectedCategoryId, viewerProfile) {
        if (selectedCategoryId.isNullOrBlank()) null else currentlyLiveCampaigns.firstOrNull {
            AdPlacement.CATEGORY_FEED.name in it.placements &&
                selectedCategoryId in it.categoryTargets && campaignMatchesArea(it)
        }
    }
    fun openAdvertisingDestination(campaign: AdvertisingCampaign) {
        MapsLauncher.openUrl(context, campaign.destinationUrl) { err ->
            onGpsError(err)
        }
    }

    fun fetchGpsNow() {
        if (isLocatingGps) return
        scope.launch {
            isLocatingGps = true
            try {
                val res = LocationHelper.fetchCurrentLocation(context)
                res.onSuccess { loc ->
                    val label = loc.neighborhoodLabel.ifBlank { "Nearby area (~1.1 km)" }
                    onGpsResolved(loc.latitude, loc.longitude, label)
                }.onFailure { err ->
                    onGpsError(err.localizedMessage ?: "Unable to read GPS location")
                }
            } finally {
                isLocatingGps = false
            }
        }
    }

    val gpsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms.values.any { it } || LocationHelper.hasLocationPermission(context)
        if (granted) {
            fetchGpsNow()
        } else {
            onGpsError("Location permission denied. Enable GPS permission to sort nearby ads.")
        }
    }

    fun triggerGpsLookup() {
        if (LocationHelper.hasLocationPermission(context)) {
            fetchGpsNow()
        } else {
            gpsPermissionLauncher.launch(LocationHelper.LOCATION_PERMISSIONS)
        }
    }

    val hasGps = filterState.userLatitude != null && filterState.userLongitude != null
    val activeFilterCount = remember(filterState) {
        (if (filterState.minPrice != null) 1 else 0) +
            (if (filterState.maxPrice != null) 1 else 0) +
            (if (!filterState.conditionFilter.isNullOrBlank()) 1 else 0) +
            (if (filterState.postedWithin != PostedWithin.ANY) 1 else 0) +
            (if (filterState.onlyBusinessSellers) 1 else 0) +
            (if (filterState.onlySaved) 1 else 0) +
            (if (filterState.maxDistanceKm != null) 1 else 0) +
            (if (filterState.carryabilityFilter != null) 1 else 0) +
            (if (filterState.onlyGarageSale || !filterState.garageSaleTagFilter.isNullOrBlank()) 1 else 0) +
            (if (filterState.onlyWanted) 1 else 0) +
            (if (filterState.exchangeModeFilter != null) 1 else 0) +
            (if (!filterState.campusFilter.isNullOrBlank()) 1 else 0) +
            filterState.attributeFilters.size +
            (if (filterState.sortOption != SortOption.FEATURED_FIRST) 1 else 0)
    }

    fun distanceLabelFor(item: Listing): String? = LocationHelper.computeDistanceLabel(
        fromLat = filterState.userLatitude,
        fromLon = filterState.userLongitude,
        toLat = item.latitude,
        toLon = item.longitude,
        countryCode = item.countryCode.ifBlank { filterState.selectedCountryCode },
        unitOverride = distanceUnit
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Clean 2-Control Top Bar + Search & Badged Filter Row
        val locationPillLabel = remember(
            hasGps,
            filterState.gpsLocationLabel,
            filterState.selectedCity
        ) {
            when {
                hasGps -> filterState.gpsLocationLabel?.takeIf { it.isNotBlank() } ?: "GPS On"
                !filterState.selectedCity.isNullOrBlank() -> filterState.selectedCity
                else -> "Near me"
            }
        }
        val reducedMotion = LocalReducedMotion.current
        val isHeaderScrolled by remember(feedListState) {
            derivedStateOf { feedListState.canScrollBackward }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "LocalTrust",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("discover_notifications_button")
                    ) {
                        if (unreadNotificationsCount > 0) {
                            BadgedBox(
                                badge = {
                                    Badge {
                                        Text(
                                            text = unreadNotificationsCount.coerceAtMost(99).toString(),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Notifications,
                                    contentDescription = "Notifications ($unreadNotificationsCount unread)",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = "Notifications",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("discover_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "App settings",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        color = if (hasGps) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        onClick = {
                            if (hasGps) onClearGps() else if (!isLocatingGps) triggerGpsLookup()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 40.dp)
                            .testTag("gps_nearby_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            if (isLocatingGps) {
                                CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.MyLocation,
                                    contentDescription = if (hasGps) "Clear GPS location" else "Find listings near me",
                                    tint = if (hasGps) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = locationPillLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (hasGps) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 112.dp)
                            )
                            if (hasGps) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear GPS",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = filterState.query,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(
                            text = "Search bikes, services, studios...",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (filterState.query.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear search"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("search_input")
                )

                val filterBtnBg by animateColorAsState(
                    targetValue = if (activeFilterCount > 0) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    animationSpec = tween(if (reducedMotion) 0 else 180),
                    label = "discover_filter_btn_bg"
                )
                val filterBtnTint by animateColorAsState(
                    targetValue = if (activeFilterCount > 0) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    animationSpec = tween(if (reducedMotion) 0 else 180),
                    label = "discover_filter_btn_tint"
                )
                BadgedBox(
                    badge = {
                        if (activeFilterCount > 0) {
                            Badge(
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = MaterialTheme.colorScheme.onTertiary,
                                modifier = Modifier.testTag("active_filters_badge")
                            ) {
                                Text(activeFilterCount.toString())
                            }
                        }
                    }
                ) {
                    Surface(
                        color = filterBtnBg,
                        shape = RoundedCornerShape(16.dp),
                        onClick = {
                            haptics.tick()
                            showFilterSheet = true
                        },
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("open_filters_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.FilterList,
                                contentDescription = if (activeFilterCount > 0) {
                                    "Filter listings, $activeFilterCount active"
                                } else {
                                    "Filter listings"
                                },
                                tint = filterBtnTint
                            )
                        }
                    }
                }
            }

            val trimmedQuery = filterState.query.trim()
            val canSaveCurrentQuery = trimmedQuery.length >= 2 &&
                savedSearches.none { it.equals(trimmedQuery, ignoreCase = true) }
            val showAskAiQueryChip = trimmedQuery.length >= 6 || trimmedQuery.contains(" ")
            if (canSaveCurrentQuery || showAskAiQueryChip || savedSearches.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showAskAiQueryChip) {
                        item(key = "ask_ai_query_chip") {
                            Surface(
                                color = aiColors.container,
                                shape = RoundedCornerShape(10.dp),
                                onClick = {
                                    haptics.tick()
                                    onOpenAiStudio(AiStudioTab.MATCH_GROUND, trimmedQuery)
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .border(1.dp, aiColors.accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                    .testTag("ask_ai_query_chip")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = aiColors.accent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Ask AI",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = aiColors.onContainer,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                    if (canSaveCurrentQuery) {
                        item(key = "save_query_chip") {
                            SuggestionChip(
                                onClick = { onSaveSearch(trimmedQuery) },
                                icon = {
                                    Icon(
                                        Icons.Filled.BookmarkAdd,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("Save \"$trimmedQuery\"", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("save_search_chip")
                            )
                        }
                    }
                    items(savedSearches, key = { "saved_$it" }) { term ->
                        val isSelected = trimmedQuery.equals(term, ignoreCase = true)
                        val matchCount = remember(term, activeListingsSearchIndex) {
                            if (activeListingsSearchIndex.isEmpty()) -1
                            else {
                                val q = term.trim().lowercase()
                                activeListingsSearchIndex.count { it.contains(q) }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { onSearchChange(term) }
                                        .padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 7.dp)
                                        .testTag("saved_search_chip_${term.lowercase()}")
                                ) {
                                    Text(
                                        text = if (matchCount >= 0) "$term · $matchCount" else term,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { onRemoveSavedSearch(term) }
                                        .padding(start = 4.dp, end = 10.dp, top = 7.dp, bottom = 7.dp)
                                        .testTag("remove_saved_search_${term.lowercase()}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Remove saved search $term",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

        }

        AnimatedVisibility(visible = isHeaderScrolled) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
            )
        }

        val rawSuccessListings = (listingsState as? UiState.Success)?.data
        val marketplaceListings = remember(rawSuccessListings) {
            rawSuccessListings?.filter {
                it.effectiveStatusEnum() in listOf(ListingStatus.ACTIVE, ListingStatus.RESERVED)
            }.orEmpty()
        }
        val promoted = remember(marketplaceListings) {
            marketplaceListings.filter { it.promoted }
        }
        val displayedListings = remember(
            marketplaceListings,
            activeFeedTab,
            filterState.userLatitude,
            filterState.userLongitude,
            filterState.selectedCity
        ) {
            when (activeFeedTab) {
                HomeFeedTab.ALL -> marketplaceListings
                HomeFeedTab.RECENT -> MarketplaceFeedPolicy.recentListings(marketplaceListings)
                HomeFeedTab.NEARBY -> {
                    val uLat = filterState.userLatitude
                    val uLon = filterState.userLongitude
                    if (LocationPrivacyHelper.isValidCoordinate(uLat, uLon) && uLat != null && uLon != null) {
                        val (withCoords, withoutCoords) = marketplaceListings.partition {
                            LocationPrivacyHelper.isValidCoordinate(it.latitude, it.longitude)
                        }
                        val sorted = withCoords.sortedBy { listing ->
                            val lat = listing.latitude ?: return@sortedBy Double.MAX_VALUE
                            val lon = listing.longitude ?: return@sortedBy Double.MAX_VALUE
                            haversineDistanceKm(uLat, uLon, lat, lon)
                        }
                        sorted + withoutCoords
                    } else if (!filterState.selectedCity.isNullOrBlank()) {
                        marketplaceListings.sortedByDescending {
                            it.city.equals(filterState.selectedCity, ignoreCase = true) ||
                                it.locationName.contains(filterState.selectedCity, ignoreCase = true)
                        }
                    } else {
                        marketplaceListings
                    }
                }
                HomeFeedTab.POPULAR -> MarketplaceFeedPolicy.popularListings(marketplaceListings)
            }
        }
        val displayedGridRows = remember(displayedListings) { displayedListings.chunked(2) }

        // Unified LazyColumn feed wrapped in PullToRefreshBox keeps index 0 = DiscoverFilterBars
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                haptics.tick()
                onRefresh()
            },
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                state = feedListState,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = 10.dp,
                    end = 16.dp,
                    bottom = if (compareModeActive) 118.dp else 92.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("discover_listings_list")
            ) {
            item(key = "discover_filter_bars", contentType = "filter_bars") {
                DiscoverFilterBars(
                    filterState = filterState,
                    onSelectCountry = onSelectCountry,
                    onSelectState = onSelectState,
                    onSelectCity = onSelectCity,
                    onSelectLocality = onSelectLocality,
                    onSelectRegion = onSelectRegion,
                    onClearLocation = onClearLocation,
                    onSelectCategoryL1 = onSelectCategoryL1,
                    onSelectCategoryL2 = onSelectCategoryL2,
                    onSelectCategoryL3 = onSelectCategoryL3,
                    onSelectCategoryL4 = onSelectCategoryL4,
                    onSelectCategoryPath = onSelectCategoryPath,
                    onClearCategoryHierarchy = onClearCategoryHierarchy,
                    onHomeShortcutClick = onHomeShortcutClick,
                    onToggleAttribute = onToggleAttribute,
                    availableExtractedSpecChips = availableExtractedSpecChips,
                    availableGarageSales = availableGarageSales,
                    availableCampuses = availableCampuses,
                    onSelectCarryability = onSelectCarryability,
                    onToggleGarageSale = onToggleGarageSale,
                    onToggleWanted = onToggleWanted,
                    onSelectExchangeMode = onSelectExchangeMode,
                    onSelectCampus = onSelectCampus,
                    onToggleBudgetUnder20 = onToggleBudgetUnder20,
                    detectedCountryCode = detectedCountryCode,
                    onResetToDetectedCountry = onResetToDetectedCountry,
                    horizontalPadding = 0.dp
                )
            }

            if (selectedCategoryId != null) {
                categoryBannerCampaign?.let { campaign ->
                    item(key = "category_ad_banner_" + campaign.id) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (isAdmin) {
                                SponsoredAdHeaderBar(
                                    isAdmin = true,
                                    caption = "Active ad",
                                    onOpenAdminAds = onOpenAdminAds,
                                    onOpenAdvertise = onOpenAdvertise
                                )
                            }
                            AdvertisingCampaignBanner(
                                campaign = campaign,
                                onWhyThisAdClick = { onOpenEuCompliance(EuPolicySection.DSA_CENTER) },
                                onClick = { openAdvertisingDestination(campaign) }
                            )
                        }
                    }
                }
            } else {
                val hasLiveHomepageAd = homepageHeroCampaign != null || homepageSponsoredCampaign != null
                if (hasLiveHomepageAd) {
                    item(key = "homepage_ad_header") {
                        SponsoredAdHeaderBar(
                            isAdmin = isAdmin,
                            caption = "Active ad",
                            onOpenAdminAds = onOpenAdminAds,
                            onOpenAdvertise = onOpenAdvertise
                        )
                    }
                    homepageHeroCampaign?.let { campaign ->
                        item(key = "homepage_hero_ad_" + campaign.id) {
                            AdvertisingCampaignBanner(
                                campaign = campaign,
                                onWhyThisAdClick = { onOpenEuCompliance(EuPolicySection.DSA_CENTER) },
                                onClick = { openAdvertisingDestination(campaign) }
                            )
                        }
                    }
                    homepageSponsoredCampaign?.let { campaign ->
                        item(key = "homepage_sponsored_ad_" + campaign.id) {
                            AdvertisingCampaignBanner(
                                campaign = campaign,
                                compact = true,
                                onWhyThisAdClick = { onOpenEuCompliance(EuPolicySection.DSA_CENTER) },
                                onClick = { openAdvertisingDestination(campaign) }
                            )
                        }
                    }
                } else if (activeFilterCount == 0 && filterState.query.isBlank()) {
                    item(key = "homepage_empty_ad_slot") {
                        androidx.compose.animation.AnimatedVisibility(visible = !emptyAdSlotDismissed) {
                            EmptySponsoredAdSlot(
                                isAdmin = isAdmin,
                                onOpenAdminAds = onOpenAdminAds,
                                onOpenAdvertise = onOpenAdvertise,
                                onDismiss = { emptyAdSlotDismissed = true }
                            )
                        }
                    }
                }
            }

            when (listingsState) {
                is UiState.Loading -> {
                    items(3, key = { "discover_skeleton_$it" }) {
                        ListingCardSkeleton()
                    }
                }

                is UiState.Error -> {
                    item(key = "discover_error") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = listingsState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    if (marketplaceListings.isEmpty()) {
                        item(key = "empty_discover_state", contentType = "empty_state") {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                EmptyDiscoverState(
                                    hasActiveFilters = filterState.query.isNotBlank() ||
                                        filterState.selectedCategory != null ||
                                        filterState.hasCategoryHierarchyFilter ||
                                        filterState.hasLocationFilter ||
                                        activeFilterCount > 0,
                                    hasRegionFilter = filterState.hasLocationFilter,
                                    isBusy = isBusy,
                                    onWidenRegion = onClearLocation,
                                    onClearFilters = onClearFilters,
                                    onPostListingClick = onPostListingClick,
                                    onSeedStarterClick = onSeedStarterClick
                                )
                                if (hasMoreListings) {
                                    OutlinedButton(
                                        onClick = onLoadMore,
                                        enabled = !isLoadingMore,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("load_more_listings_button_empty")
                                    ) {
                                        if (isLoadingMore) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp
                                            )
                                            Spacer(Modifier.width(8.dp))
                                        }
                                        Text(if (isLoadingMore) "Loading more..." else "Load more results")
                                    }
                                }
                            }
                        }
                    } else {
                        val hasNarrowingFilter = filterState.minPrice != null ||
                            filterState.maxPrice != null ||
                            !filterState.conditionFilter.isNullOrBlank() ||
                            filterState.postedWithin != PostedWithin.ANY ||
                            filterState.onlyBusinessSellers ||
                            filterState.onlySaved ||
                            filterState.maxDistanceKm != null ||
                            filterState.carryabilityFilter != null ||
                            filterState.onlyGarageSale ||
                            !filterState.garageSaleTagFilter.isNullOrBlank() ||
                            filterState.onlyWanted ||
                            filterState.exchangeModeFilter != null ||
                            !filterState.campusFilter.isNullOrBlank() ||
                            filterState.attributeFilters.isNotEmpty()
                        val showFeaturedStrip = filterState.query.isBlank() &&
                            filterState.selectedCategory == null &&
                            !filterState.hasCategoryHierarchyFilter &&
                            !hasNarrowingFilter &&
                            promoted.isNotEmpty() &&
                            activeFeedTab == HomeFeedTab.ALL

                        if (showFeaturedStrip) {
                            item(key = "home_featured_strip") {
                                DiscoveryRailSection(
                                    title = "Featured",
                                    icon = Icons.Filled.Star,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    items = promoted,
                                    sellersById = sellersById,
                                    businessesByOwnerId = businessesByOwnerId,
                                    currentUserId = currentUserId,
                                    distanceProvider = ::distanceLabelFor,
                                    onListingClick = onListingClick
                                )
                            }
                        }

                        if (followedSellerListings.isNotEmpty() &&
                            filterState.query.isBlank() &&
                            !hasNarrowingFilter &&
                            activeFeedTab == HomeFeedTab.ALL
                        ) {
                            item(key = "home_following_strip") {
                                DiscoveryRailSection(
                                    title = "From Sellers You Follow",
                                    icon = Icons.Filled.Storefront,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    items = followedSellerListings,
                                    sellersById = sellersById,
                                    businessesByOwnerId = businessesByOwnerId,
                                    currentUserId = currentUserId,
                                    distanceProvider = ::distanceLabelFor,
                                    onListingClick = onListingClick
                                )
                            }
                        }

                        item(key = "home_feed_tabs") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SingleChoiceSegmentedButtonRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("home_feed_segmented_row")
                                ) {
                                    HomeFeedTab.entries.forEachIndexed { index, tab ->
                                        SegmentedButton(
                                            selected = activeFeedTab == tab,
                                            onClick = {
                                                if (activeFeedTab != tab) haptics.tick()
                                                activeFeedTab = tab
                                            },
                                            shape = SegmentedButtonDefaults.itemShape(
                                                index = index,
                                                count = HomeFeedTab.entries.size
                                            ),
                                            modifier = Modifier.testTag("feed_tab_${tab.name.lowercase()}")
                                        ) {
                                            Text(
                                                text = tab.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                if (activeFeedTab == HomeFeedTab.NEARBY && !hasGps) {
                                    Surface(
                                        onClick = { if (!isLocatingGps) triggerGpsLookup() },
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .testTag("nearby_tab_gps_prompt")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.MyLocation,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "Enable GPS for exact nearby distance",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                            }
                                            Text(
                                                text = if (isLocatingGps) "Locating..." else "Turn on",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "discover_count_row") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${displayedListings.size} local ${if (displayedListings.size == 1) "listing" else "listings"}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (activeFilterCount > 0 || filterState.selectedCategory != null || filterState.hasCategoryHierarchyFilter || filterState.query.isNotEmpty() || filterState.hasLocationFilter) {
                                        TextButton(
                                            onClick = {
                                                haptics.tick()
                                                onClearFilters()
                                            }
                                        ) {
                                            Text("Reset filters")
                                        }
                                    }
                                    if (displayedListings.size >= 2) {
                                        val compareBg by animateColorAsState(
                                            targetValue = if (compareModeActive) {
                                                aiColors.container
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerLow
                                            },
                                            animationSpec = tween(if (reducedMotion) 0 else 180),
                                            label = "compare_chip_bg"
                                        )
                                        Surface(
                                            color = compareBg,
                                            shape = RoundedCornerShape(50),
                                            onClick = {
                                                haptics.tick()
                                                if (compareModeActive) {
                                                    compareModeActive = false
                                                    selectedCompareIds = emptyList()
                                                } else {
                                                    compareModeActive = true
                                                }
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("toggle_compare_mode_button")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                                                    contentDescription = if (compareModeActive) "Exit compare mode" else "Compare listings",
                                                    tint = if (compareModeActive) aiColors.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = if (compareModeActive) "Done" else "Compare",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (compareModeActive) aiColors.onContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontWeight = if (compareModeActive) FontWeight.Bold else FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            haptics.tick()
                                            val next = if (layoutMode == DiscoverLayoutMode.LIST) {
                                                DiscoverLayoutMode.GRID
                                            } else {
                                                DiscoverLayoutMode.LIST
                                            }
                                            onChangeLayoutMode(next)
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("discover_layout_toggle_button")
                                    ) {
                                        Icon(
                                            imageVector = if (layoutMode == DiscoverLayoutMode.LIST) {
                                                Icons.Filled.GridView
                                            } else {
                                                Icons.Filled.ViewAgenda
                                            },
                                            contentDescription = if (layoutMode == DiscoverLayoutMode.LIST) {
                                                "Switch to grid view"
                                            } else {
                                                "Switch to list view"
                                            },
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        if (displayedListings.isEmpty()) {
                            item(key = "empty_feed_results") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 24.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = when (activeFeedTab) {
                                            HomeFeedTab.RECENT -> "No recent listings. Check All for older listings."
                                            HomeFeedTab.POPULAR -> "No listings are available to rank yet."
                                            HomeFeedTab.NEARBY -> "No nearby listings are available yet."
                                            HomeFeedTab.ALL -> "No listings match this feed."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("recent_feed_empty_state")
                                    )
                                    if (hasMoreListings) {
                                        OutlinedButton(
                                            onClick = onLoadMore,
                                            enabled = !isLoadingMore,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("load_more_listings_button_empty_feed")
                                        ) {
                                            if (isLoadingMore) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(16.dp),
                                                    strokeWidth = 2.dp
                                                )
                                                Spacer(Modifier.width(8.dp))
                                            }
                                            Text(if (isLoadingMore) "Loading more..." else "Load more listings")
                                        }
                                    }
                                }
                            }
                        } else if (layoutMode == DiscoverLayoutMode.GRID) {
                            itemsIndexed(
                                items = displayedGridRows,
                                key = { _, pair -> "grid_row_${pair.joinToString("_") { it.id }}" },
                                contentType = { _, _ -> "listing_grid_row" }
                            ) { rowIndex, pair ->
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        pair.forEach { listing ->
                                            val itemDistance = remember(
                                                filterState.userLatitude,
                                                filterState.userLongitude,
                                                filterState.selectedCountryCode,
                                                distanceUnit,
                                                listing.id,
                                                listing.latitude,
                                                listing.longitude
                                            ) { distanceLabelFor(listing) }
                                            ListingGridCard(
                                                listing = listing,
                                                isSaved = listing.id in savedIds,
                                                isOwnListing = listing.sellerId == currentUserId,
                                                sellerProfile = sellersById[listing.sellerId],
                                                distanceLabel = itemDistance,
                                                dataSaverEnabled = dataSaverEnabled,
                                                compareModeActive = compareModeActive,
                                                isSelectedForCompare = listing.id in selectedCompareIds,
                                                onToggleCompare = { toggleCompareSelection(listing.id) },
                                                onClick = { onListingClick(listing) },
                                                onToggleSave = { onToggleSave(listing) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("listing_card_" + listing.id)
                                            )
                                        }
                                        if (pair.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                    if (categoryFeedCampaign != null &&
                                        (rowIndex == 1 || (rowIndex == displayedGridRows.lastIndex && displayedGridRows.size < 2))
                                    ) {
                                        AdvertisingCampaignBanner(
                                            campaign = categoryFeedCampaign,
                                            compact = true,
                                            onWhyThisAdClick = { onOpenEuCompliance(EuPolicySection.DSA_CENTER) },
                                            onClick = { openAdvertisingDestination(categoryFeedCampaign) }
                                        )
                                    }
                                }
                            }
                        } else {
                            itemsIndexed(
                                items = displayedListings,
                                key = { _, listing -> listing.id },
                                contentType = { _, _ -> "listing_card" }
                            ) { index, listing ->
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    val itemDistance = remember(
                                        filterState.userLatitude,
                                        filterState.userLongitude,
                                        filterState.selectedCountryCode,
                                        distanceUnit,
                                        listing.id,
                                        listing.latitude,
                                        listing.longitude
                                    ) { distanceLabelFor(listing) }
                                    ListingCard(
                                        listing = listing,
                                        isSaved = listing.id in savedIds,
                                        isOwnListing = listing.sellerId == currentUserId,
                                        sellerProfile = sellersById[listing.sellerId],
                                        distanceLabel = itemDistance,
                                        businessPage = businessesByOwnerId[listing.sellerId],
                                        dataSaverEnabled = dataSaverEnabled,
                                        compareModeActive = compareModeActive,
                                        isSelectedForCompare = listing.id in selectedCompareIds,
                                        onToggleCompare = { toggleCompareSelection(listing.id) },
                                        onClick = { onListingClick(listing) },
                                        onToggleSave = { onToggleSave(listing) },
                                        modifier = Modifier.testTag("listing_card_" + listing.id)
                                    )
                                    if (categoryFeedCampaign != null &&
                                        (index == 3 || (index == displayedListings.lastIndex && displayedListings.size < 4))
                                    ) {
                                        AdvertisingCampaignBanner(
                                            campaign = categoryFeedCampaign,
                                            compact = true,
                                            onWhyThisAdClick = { onOpenEuCompliance(EuPolicySection.DSA_CENTER) },
                                            onClick = { openAdvertisingDestination(categoryFeedCampaign) }
                                        )
                                    }
                                }
                            }
                        }

                        if (hasMoreListings && displayedListings.isNotEmpty()) {
                            item(key = "load_more_footer", contentType = "load_more") {
                                OutlinedButton(
                                    onClick = onLoadMore,
                                    enabled = !isLoadingMore,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .padding(top = 4.dp)
                                        .testTag("load_more_listings_button")
                                ) {
                                    if (isLoadingMore) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    Text(
                                        text = if (isLoadingMore) "Loading more..." else "Load More Listings",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "eu_legal_footer", contentType = "legal_footer") {
                val activeCountryCode = filterState.selectedCountryCode
                    ?: viewerProfile?.countryCode?.ifBlank { null }
                    ?: MarketplaceRegions.defaultCountryCode()
                val jur = remember(activeCountryCode) {
                    ComplianceJurisdiction.fromCountryCode(activeCountryCode)
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "${jur.flagEmoji} ${jur.displayName} rules · Recent feed is chronological. Ads are labeled.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.Center,
                            verticalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            TextButton(
                                onClick = { onOpenEuCompliance(EuPolicySection.PRIVACY_GDPR) },
                                modifier = Modifier.testTag("footer_eu_privacy_button")
                            ) { Text(jur.privacyShortLink, style = MaterialTheme.typography.labelSmall) }
                            TextButton(
                                onClick = { onOpenEuCompliance(EuPolicySection.COOKIES) },
                                modifier = Modifier.testTag("footer_eu_cookies_button")
                            ) { Text("Cookies", style = MaterialTheme.typography.labelSmall) }
                            TextButton(
                                onClick = { onOpenEuCompliance(EuPolicySection.DSA_CENTER) },
                                modifier = Modifier.testTag("footer_eu_dsa_button")
                            ) { Text(jur.safetyShortLink, style = MaterialTheme.typography.labelSmall) }
                            TextButton(
                                onClick = { onOpenEuCompliance(EuPolicySection.PAYMENTS_LEMON_SQUEEZY) },
                                modifier = Modifier.testTag("footer_eu_billing_button")
                            ) { Text(jur.billingShortLink, style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                }
            }
        }
        }
        if (compareModeActive) {
            val selectedCount = selectedCompareIds.size
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                shadowElevation = 6.dp,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .fillMaxWidth()
                    .border(1.dp, aiColors.accent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                    .testTag("compare_floating_bar")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                        contentDescription = null,
                        tint = aiColors.accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = when {
                            selectedCount == 0 -> "Select 2–3 to compare"
                            selectedCount == 1 -> "Pick 1 more (max 3)"
                            else -> "$selectedCount selected"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    if (selectedCount > 0) {
                        TextButton(
                            onClick = { selectedCompareIds = emptyList() },
                            modifier = Modifier.testTag("compare_clear_button")
                        ) {
                            Text("Clear")
                        }
                    }
                    Button(
                        onClick = { showCompareSheet = true },
                        enabled = selectedCount >= 2,
                        modifier = Modifier.testTag("open_compare_sheet_button")
                    ) {
                        Text(if (selectedCount >= 2) "Compare ($selectedCount)" else "Compare")
                    }
                }
            }
        }
        }
    }

    if (showFilterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var minPriceText by remember(showFilterSheet) {
            mutableStateOf(filterState.minPrice?.let(::formatEditablePriceFilter).orEmpty())
        }
        var maxPriceText by remember(showFilterSheet) {
            mutableStateOf(filterState.maxPrice?.let(::formatEditablePriceFilter).orEmpty())
        }
        var selectedCondition by remember(showFilterSheet) {
            mutableStateOf(filterState.conditionFilter)
        }
        var selectedPostedWithin by remember(showFilterSheet) {
            mutableStateOf(filterState.postedWithin)
        }
        var enableDistanceRadius by remember(showFilterSheet) {
            mutableStateOf(filterState.maxDistanceKm != null)
        }
        val usesKm = distanceUnit.usesKilometers(filterState.selectedCountryCode)
        val distanceUnitLabel = if (usesKm) "km" else "mi"
        val currencySymbol = MarketplaceRegions.currencySymbolFor(null, filterState.selectedCountryCode)
        var maxDistanceUnitInput by remember(showFilterSheet, usesKm) {
            mutableFloatStateOf(
                filterState.maxDistanceKm?.let { km ->
                    (if (usesKm) km else km * 0.621371).toFloat().coerceIn(1f, 80f)
                } ?: 15f
            )
        }
        var bizOnly by remember(showFilterSheet) { mutableStateOf(filterState.onlyBusinessSellers) }
        var savedOnly by remember(showFilterSheet) { mutableStateOf(filterState.onlySaved) }
        var sortOpt by remember(showFilterSheet) { mutableStateOf(filterState.sortOption) }

        LaunchedEffect(hasGps) {
            if (hasGps && sortOpt == SortOption.FEATURED_FIRST && filterState.sortOption == SortOption.NEAREST_GPS) {
                sortOpt = SortOption.NEAREST_GPS
            }
        }

        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Marketplace Filters",
                    style = MaterialTheme.typography.headlineSmall
                )

                Text(
                    text = "Sort order",
                    style = MaterialTheme.typography.titleSmall
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SortOption.entries.forEach { option ->
                        FilterChip(
                            selected = sortOpt == option,
                            onClick = {
                                if (option == SortOption.NEAREST_GPS && !hasGps) {
                                    triggerGpsLookup()
                                }
                                sortOpt = option
                            },
                            label = { Text(option.label) }
                        )
                    }
                }

                // GPS Distance Radius Filter
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (enableDistanceRadius) {
                                    "Within ${maxDistanceUnitInput.roundToInt()} $distanceUnitLabel (GPS)"
                                } else {
                                    "GPS Distance Filter"
                                },
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (hasGps) {
                                    "Using GPS: ${filterState.gpsLocationLabel}"
                                } else {
                                    "Enable GPS to measure distance from you"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!hasGps) {
                            OutlinedButton(
                                onClick = { triggerGpsLookup() },
                                enabled = !isLocatingGps
                            ) {
                                if (isLocatingGps) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isLocatingGps) "Locating..." else "Use GPS")
                            }
                        } else {
                            Switch(checked = enableDistanceRadius, onCheckedChange = { enableDistanceRadius = it })
                        }
                    }
                    if (hasGps && enableDistanceRadius) {
                        Slider(
                            value = maxDistanceUnitInput,
                            onValueChange = { maxDistanceUnitInput = it },
                            valueRange = 1f..80f
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text("Business Profiles only", style = MaterialTheme.typography.bodyLarge)
                    }
                    Switch(checked = bizOnly, onCheckedChange = { bizOnly = it })
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Saved bookmarks only", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = savedOnly, onCheckedChange = { savedOnly = it })
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Price Range ($currencySymbol)",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = minPriceText,
                            onValueChange = { minPriceText = sanitizeDecimalInput(it) },
                            label = { Text("Min ($currencySymbol)") },
                            placeholder = { Text("0") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("filter_min_price_input")
                        )
                        OutlinedTextField(
                            value = maxPriceText,
                            onValueChange = { maxPriceText = sanitizeDecimalInput(it) },
                            label = { Text("Max ($currencySymbol)") },
                            placeholder = { Text("Any") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("filter_max_price_input")
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Item Condition",
                        style = MaterialTheme.typography.titleSmall
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = selectedCondition == null,
                            onClick = { selectedCondition = null },
                            label = { Text("Any") }
                        )
                        LISTING_CONDITION_OPTIONS.forEach { cond ->
                            FilterChip(
                                selected = selectedCondition == cond,
                                onClick = { selectedCondition = if (selectedCondition == cond) null else cond },
                                label = { Text(cond) }
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Date Posted",
                        style = MaterialTheme.typography.titleSmall
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PostedWithin.entries.forEach { window ->
                            FilterChip(
                                selected = selectedPostedWithin == window,
                                onClick = { selectedPostedWithin = window },
                                label = { Text(window.label) }
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            haptics.tick()
                            onClearFilters()
                            showFilterSheet = false
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Reset")
                    }
                    Button(
                        onClick = {
                            haptics.tick()
                            val distKm = if (hasGps && enableDistanceRadius) {
                                if (usesKm) maxDistanceUnitInput.toDouble()
                                else maxDistanceUnitInput.toDouble() * 1.60934
                            } else null
                            val rawMin = minPriceText.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
                            val rawMax = maxPriceText.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
                            val parsedMin = if (rawMin != null && rawMax != null && rawMin > rawMax) rawMax else rawMin
                            val parsedMax = if (rawMin != null && rawMax != null && rawMin > rawMax) rawMin else rawMax
                            onApplyFilterOptions(
                                parsedMax,
                                bizOnly,
                                savedOnly,
                                sortOpt,
                                distKm
                            )
                            onApplyExtraFilterOptions(
                                parsedMin,
                                selectedCondition,
                                selectedPostedWithin
                            )
                            showFilterSheet = false
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("apply_filters_button")
                    ) {
                        Text("Apply Filters")
                    }
                }
            }
        }
    }

    if (showCompareSheet) {
        val currentList = (listingsState as? UiState.Success)?.data.orEmpty()
        val selectedListings = remember(selectedCompareIds, currentList, allActiveListings) {
            val pool = (allActiveListings + currentList).associateBy { it.id }
            selectedCompareIds.mapNotNull { pool[it] }
        }
        if (selectedListings.size >= 2) {
            ListingCompareSheet(
                listings = selectedListings,
                sellersById = sellersById,
                distanceProvider = { distanceLabelFor(it) },
                onOpenListing = { listing ->
                    showCompareSheet = false
                    onListingClick(listing)
                },
                onRemoveListing = { listing ->
                    selectedCompareIds = selectedCompareIds - listing.id
                },
                onDismiss = { showCompareSheet = false }
            )
        } else {
            showCompareSheet = false
        }
    }
}

@Composable
private fun DiscoveryRailSection(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    items: List<Listing>,
    sellersById: Map<String, SellerProfile>,
    businessesByOwnerId: Map<String, BusinessPage> = emptyMap(),
    currentUserId: String = "",
    distanceProvider: (Listing) -> String?,
    onListingClick: (Listing) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(items, key = { "${title}_${it.id}" }) { item ->
                val dist = remember(item.id, item.latitude, item.longitude) { distanceProvider(item) }
                PromotedSpotlightCard(
                    listing = item,
                    sellerProfile = sellersById[item.sellerId],
                    distanceLabel = dist,
                    isOwnListing = item.sellerId == currentUserId,
                    businessPage = businessesByOwnerId[item.sellerId],
                    onClick = { onListingClick(item) }
                )
            }
        }
    }
}

@Composable
private fun DiscoverFilterBars(
    filterState: DiscoverFilterState,
    onSelectCountry: (String?) -> Unit,
    onSelectState: (String?) -> Unit,
    onSelectCity: (String?) -> Unit,
    onSelectLocality: (String?) -> Unit,
    onSelectRegion: ((String?, String?, String?, String?) -> Unit)? = null,
    onClearLocation: () -> Unit,
    onSelectCategoryL1: (String?) -> Unit,
    onSelectCategoryL2: (String?) -> Unit,
    onSelectCategoryL3: (String?) -> Unit,
    onSelectCategoryL4: (String?) -> Unit,
    onSelectCategoryPath: (String?, String?, String?, String?) -> Unit,
    onClearCategoryHierarchy: () -> Unit,
    onHomeShortcutClick: (HomeCategoryShortcut) -> Unit,
    onToggleAttribute: (String, String) -> Unit,
    availableExtractedSpecChips: List<Pair<String, List<String>>> = emptyList(),
    availableGarageSales: List<Pair<String, Int>> = emptyList(),
    availableCampuses: List<Pair<String, Int>> = emptyList(),
    onSelectCarryability: (CarryabilityTier?) -> Unit = {},
    onToggleGarageSale: (String?, Boolean?) -> Unit = { _, _ -> },
    onToggleWanted: (Boolean?) -> Unit = {},
    onSelectExchangeMode: (ExchangeMode?) -> Unit = {},
    onSelectCampus: (String?) -> Unit = {},
    onToggleBudgetUnder20: () -> Unit = {},
    detectedCountryCode: String? = null,
    onResetToDetectedCountry: (() -> Unit)? = null,
    horizontalPadding: androidx.compose.ui.unit.Dp = 16.dp
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
    ) {
        RegionFilterBar(
            selectedCountryCode = filterState.selectedCountryCode,
            selectedState = filterState.selectedState,
            selectedCity = filterState.selectedCity,
            selectedLocality = filterState.selectedLocality,
            onSelectCountry = onSelectCountry,
            onSelectState = onSelectState,
            onSelectCity = onSelectCity,
            onSelectLocality = onSelectLocality,
            onSelectRegion = onSelectRegion,
            onClearLocation = onClearLocation,
            detectedCountryCode = detectedCountryCode,
            onResetToDetectedCountry = onResetToDetectedCountry
        )

        Spacer(modifier = Modifier.height(6.dp))

        CategoryFilterBar(
            selectedL1 = filterState.selectedCategoryL1,
            selectedL2 = filterState.selectedCategoryL2,
            selectedL3 = filterState.selectedCategoryL3,
            selectedL4 = filterState.selectedCategoryL4,
            onSelectL1 = onSelectCategoryL1,
            onSelectL2 = onSelectCategoryL2,
            onSelectL3 = onSelectCategoryL3,
            onSelectL4 = onSelectCategoryL4,
            onSelectPath = onSelectCategoryPath,
            onClearCategory = onClearCategoryHierarchy,
            onHomeShortcutClick = onHomeShortcutClick,
            countryCode = filterState.selectedCountryCode.orEmpty()
        )

        val activeQuickChipCount = (if (filterState.onlyGarageSale || !filterState.garageSaleTagFilter.isNullOrBlank()) 1 else 0) +
            (if (filterState.maxPrice == 20.0) 1 else 0) +
            (if (filterState.onlyWanted) 1 else 0) +
            (if (filterState.exchangeModeFilter != null) 1 else 0) +
            (if (!filterState.campusFilter.isNullOrBlank()) 1 else 0) +
            (if (filterState.carryabilityFilter != null) 1 else 0)
        var showQuickFilterChips by rememberSaveable { mutableStateOf(false) }
        val expandQuickChips = showQuickFilterChips || activeQuickChipCount > 0
        val reducedMotionQuick = LocalReducedMotion.current
        val hapticsQuick = rememberAppHaptics()
        val quickChevronRotation by animateFloatAsState(
            targetValue = if (expandQuickChips) 180f else 0f,
            animationSpec = tween(if (reducedMotionQuick) 0 else 180),
            label = "quick_filters_chevron"
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp)
        ) {
            FilterChip(
                selected = expandQuickChips,
                onClick = {
                    hapticsQuick.tick()
                    showQuickFilterChips = !showQuickFilterChips
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        modifier = Modifier
                            .size(16.dp)
                            .rotate(quickChevronRotation)
                    )
                },
                label = {
                    Text(
                        text = if (activeQuickChipCount > 0) "Quick filters ($activeQuickChipCount)" else "Quick filters",
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                shape = RoundedCornerShape(50),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = expandQuickChips,
                    borderColor = Color.Transparent,
                    selectedBorderColor = Color.Transparent
                ),
                modifier = Modifier.testTag("toggle_quick_filters_chip")
            )
        }

        // Collapsible Pickup Size (Carryability) & Weekend Neighborhood Sales Quick Filter Strip
        AnimatedVisibility(visible = expandQuickChips) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
                .testTag("discover_transport_sales_row")
        ) {
            item(key = "garage_sale_all_chip") {
                val active = filterState.onlyGarageSale && filterState.garageSaleTagFilter.isNullOrBlank()
                FilterChip(
                    selected = active,
                    onClick = { onToggleGarageSale(null, null) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Storefront,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("Weekend Sales", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                    ),
                    modifier = Modifier.testTag("filter_garage_sales_all")
                )
            }
            item(key = "student_budget_under_20_chip") {
                val symbol = MarketplaceRegions.currencySymbolFor(null, filterState.selectedCountryCode)
                val active = filterState.maxPrice == 20.0
                FilterChip(
                    selected = active,
                    onClick = onToggleBudgetUnder20,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.LocalOffer,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = { Text("Free / ≤${symbol}20", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("filter_budget_under_20")
                )
            }
            item(key = "student_wanted_iso_chip") {
                FilterChip(
                    selected = filterState.onlyWanted,
                    onClick = { onToggleWanted(null) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Campaign,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = { Text("Wanted / ISO", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    modifier = Modifier.testTag("filter_wanted_iso")
                )
            }
            items(listOf(ExchangeMode.SWAP, ExchangeMode.LOAN), key = { "exchange_${it.name}" }) { mode ->
                val active = filterState.exchangeModeFilter == mode
                FilterChip(
                    selected = active,
                    onClick = { onSelectExchangeMode(mode) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.SwapHoriz,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = {
                        Text(
                            text = if (mode == ExchangeMode.SWAP) "Swap" else "Loan",
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("filter_exchange_${mode.name.lowercase()}")
                )
            }
            items(availableCampuses, key = { "campus_${it.first}" }) { (campus, count) ->
                val active = filterState.campusFilter.equals(campus, ignoreCase = true)
                FilterChip(
                    selected = active,
                    onClick = { onSelectCampus(campus) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.School,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = {
                        Text(
                            text = "$campus ($count)",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    modifier = Modifier.testTag("filter_campus_${campus.lowercase().replace(' ', '_')}")
                )
            }
            items(availableGarageSales, key = { "gs_${it.first}" }) { (saleTag, count) ->
                val active = filterState.garageSaleTagFilter.equals(saleTag, ignoreCase = true)
                FilterChip(
                    selected = active,
                    onClick = { onToggleGarageSale(saleTag, null) },
                    label = {
                        Text(
                            text = "$saleTag ($count)",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                    ),
                    modifier = Modifier.testTag("filter_garage_sale_${saleTag.lowercase().replace(' ', '_')}")
                )
            }
            items(
                listOf(CarryabilityTier.BACKPACK, CarryabilityTier.CAR_TRUNK, CarryabilityTier.SUV_OR_VAN),
                key = { "carry_${it.name}" }
            ) { tier ->
                val active = filterState.carryabilityFilter == tier
                FilterChip(
                    selected = active,
                    onClick = { onSelectCarryability(tier) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.LocalShipping,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = { Text(tier.shortLabel, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    modifier = Modifier.testTag("filter_carryability_${tier.name.lowercase()}")
                )
            }
        }
        }

        val category = filterState.selectedCategory
        val activeCatSelection = remember(
            filterState.selectedCategoryL1,
            filterState.selectedCategoryL2,
            filterState.selectedCategoryL3,
            filterState.selectedCategoryL4
        ) {
            CategorySelection(
                level1 = filterState.selectedCategoryL1.orEmpty(),
                level2 = filterState.selectedCategoryL2.orEmpty(),
                level3 = filterState.selectedCategoryL3.orEmpty(),
                level4 = filterState.selectedCategoryL4.orEmpty()
            )
        }
        val categoryChipFields = remember(category, activeCatSelection, filterState.selectedCountryCode) {
            if (category == null && activeCatSelection.isEmpty) {
                emptyList()
            } else {
                CategoryAttributeRegistry.fieldsFor(
                    selection = activeCatSelection,
                    countryCode = filterState.selectedCountryCode,
                    fallbackCategory = category
                ).filter { it.options.isNotEmpty() }
            }
        }
        val categoryChipKeys = remember(categoryChipFields) {
            categoryChipFields.map { it.key.lowercase() }.toSet()
        }
        val extractedSpecChipsFiltered = remember(availableExtractedSpecChips, categoryChipKeys) {
            availableExtractedSpecChips.filter { (key, values) ->
                key.lowercase() !in categoryChipKeys && values.isNotEmpty()
            }
        }
        val activeCategorySpecTitle = remember(
            category,
            filterState.selectedCategoryL1,
            filterState.selectedCategoryL2,
            filterState.selectedCountryCode
        ) {
            when {
                !filterState.selectedCategoryL2.isNullOrBlank() ->
                    MarketplaceCategories.displayNameForLevel2(
                        filterState.selectedCategoryL1,
                        filterState.selectedCategoryL2,
                        filterState.selectedCountryCode
                    )
                !filterState.selectedCategoryL1.isNullOrBlank() ->
                    MarketplaceCategories.displayNameForLevel1(
                        filterState.selectedCategoryL1,
                        filterState.selectedCountryCode
                    )
                category != null -> category.label
                else -> null
            }
        }

        AnimatedVisibility(
            visible = categoryChipFields.isNotEmpty() ||
                extractedSpecChipsFiltered.isNotEmpty() ||
                filterState.attributeFilters.isNotEmpty()
        ) {
            Column(modifier = Modifier.padding(top = 6.dp)) {
                Text(
                    text = if (activeCategorySpecTitle != null) "$activeCategorySpecTitle specs & attributes" else "Filter by AI-extracted specs",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("discover_spec_chips_row")
                ) {
                    val emittedKeys = mutableSetOf<String>()
                    // Show any active spec filters first so they remain visible & clearable
                    filterState.attributeFilters.entries.forEach { (key, value) ->
                        emittedKeys.add("${key.lowercase()}|${value.lowercase()}")
                        item(key = "active_spec_${key}_$value") {
                            val labelPrefix = CategoryAttributeRegistry.fieldLabelFor(
                                key = key,
                                selection = activeCatSelection,
                                listingCategory = category ?: ListingCategory.PRODUCTS,
                                countryCode = filterState.selectedCountryCode
                            )
                            FilterChip(
                                selected = true,
                                onClick = { onToggleAttribute(key, value) },
                                label = { Text("$labelPrefix: $value", style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.testTag("spec_chip_${key.lowercase()}_${value.lowercase()}")
                            )
                        }
                    }
                    categoryChipFields.forEach { field ->
                        items(field.options, key = { "cat_${field.key}_$it" }) { option ->
                            val sig = "${field.key.lowercase()}|${option.lowercase()}"
                            if (sig !in emittedKeys) {
                                FilterChip(
                                    selected = false,
                                    onClick = { onToggleAttribute(field.key, option) },
                                    label = { Text("${field.label}: $option", style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    ),
                                    modifier = Modifier.testTag("spec_chip_${field.key.lowercase()}_${option.lowercase()}")
                                )
                            }
                        }
                    }
                    extractedSpecChipsFiltered.forEach { (specKey, values) ->
                        val specLabel = CategoryAttributeRegistry.fieldLabelFor(
                            key = specKey,
                            selection = activeCatSelection,
                            listingCategory = category ?: ListingCategory.PRODUCTS,
                            countryCode = filterState.selectedCountryCode
                        )
                        items(values, key = { "ext_${specKey}_$it" }) { specVal ->
                            val sig = "${specKey.lowercase()}|${specVal.lowercase()}"
                            if (sig !in emittedKeys) {
                                FilterChip(
                                    selected = false,
                                    onClick = { onToggleAttribute(specKey, specVal) },
                                    label = { Text("$specLabel: $specVal", style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    ),
                                    modifier = Modifier.testTag("spec_chip_${specKey.lowercase()}_${specVal.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyDiscoverState(
    hasActiveFilters: Boolean,
    hasRegionFilter: Boolean,
    isBusy: Boolean,
    onWidenRegion: () -> Unit,
    onClearFilters: () -> Unit,
    onPostListingClick: () -> Unit,
    onSeedStarterClick: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(22.dp))
        ) {
            AsyncImage(
                model = R.drawable.img_hero_marketplace,
                contentDescription = "Neighborhood market",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, MediaScrimPill),
                            startY = 80f
                        )
                    )
            )
            Text(
                text = if (hasActiveFilters) "No listings match those filters" else "Your local square is ready",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp)
            )
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(22.dp),
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (hasActiveFilters) {
                        "Try widening your selected region or clearing category, radius, or search filters to see more listings."
                    } else {
                        "Post your first product, service, rental, or community notice—or add a starter pack of 5 mixed-category listings to explore search & custom filters immediately."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (hasActiveFilters) {
                    if (hasRegionFilter) {
                        OutlinedButton(
                            onClick = onWidenRegion,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("empty_widen_region_button")
                        ) {
                            Text("Search All Countries")
                        }
                    }
                    Button(
                        onClick = onClearFilters,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("empty_clear_filters_button")
                    ) {
                        Text("Clear Search & Filters")
                    }
                } else {
                    Button(
                        onClick = onPostListingClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("empty_post_listing_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Post First Listing")
                    }
                    OutlinedButton(
                        onClick = onSeedStarterClick,
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("seed_starter_listings_button")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isBusy) "Adding Listings..." else "Add 5 Starter Marketplace Listings")
                    }
                }
            }
        }
    }
}

internal fun formatEditablePriceFilter(value: Double): String {
    if (!value.isFinite() || value < 0.0) return ""
    return if (value % 1.0 == 0.0 && value <= 1e15) {
        value.toLong().toString()
    } else {
        value.toString()
    }
}

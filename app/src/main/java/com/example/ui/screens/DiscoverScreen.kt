package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.model.MarketplaceRegions
import com.example.model.SellerProfile
import com.example.model.formatDistance
import com.example.model.haversineDistanceKm
import com.example.ui.components.CategoryFilterBar
import com.example.ui.components.ListingCard
import com.example.ui.components.PromotedSpotlightCard
import com.example.ui.components.RegionFilterBar
import com.example.ui.state.DiscoverFilterState
import com.example.ui.state.SortOption
import com.example.ui.state.UiState
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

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
    onRemoveSavedSearch: (String) -> Unit = {}
) {
    var showFilterSheet by remember { mutableStateOf(false) }
    var isLocatingGps by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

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
    val activeFilterCount = (if (filterState.maxPrice != null) 1 else 0) +
        (if (filterState.onlyBusinessSellers) 1 else 0) +
        (if (filterState.onlySaved) 1 else 0) +
        (if (filterState.maxDistanceKm != null) 1 else 0) +
        filterState.attributeFilters.size +
        (if (filterState.sortOption != SortOption.FEATURED_FIRST) 1 else 0)

    fun distanceLabelFor(item: Listing): String? {
        val uLat = filterState.userLatitude ?: return null
        val uLon = filterState.userLongitude ?: return null
        val iLat = item.latitude ?: return null
        val iLon = item.longitude ?: return null
        val usesKm = MarketplaceRegions.usesKilometers(
            item.countryCode.ifBlank { filterState.selectedCountryCode }
        )
        return formatDistance(haversineDistanceKm(uLat, uLon, iLat, iLon), usesKm)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Search & Brand Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "LocalTrust",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Verified local classifieds, safe meetups & AI",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        onClick = { onOpenAiStudio(AiStudioTab.CHAT, filterState.query) },
                        modifier = Modifier.testTag("header_ai_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "Open AI Studio",
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "AI",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }

                    Surface(
                        color = if (hasGps) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        onClick = {
                            if (hasGps) onClearGps() else if (!isLocatingGps) triggerGpsLookup()
                        },
                        modifier = Modifier.testTag("gps_nearby_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            if (isLocatingGps) {
                                CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.MyLocation,
                                    contentDescription = "Use GPS nearby",
                                    tint = if (hasGps) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = if (hasGps) (filterState.gpsLocationLabel ?: "GPS On") else "GPS",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (hasGps) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 90.dp)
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

                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        onClick = onPostListingClick,
                        modifier = Modifier.testTag("header_post_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Post listing",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Post Ad",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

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
                            text = "Search bikes, plumbers, studios, tags...",
                            style = MaterialTheme.typography.bodyMedium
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
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.background,
                        unfocusedContainerColor = MaterialTheme.colorScheme.background
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("search_input")
                )

                Surface(
                    color = if (activeFilterCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    onClick = { showFilterSheet = true },
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("open_filters_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.FilterList,
                            contentDescription = "Filter listings",
                            tint = if (activeFilterCount > 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            val trimmedQuery = filterState.query.trim()
            val canSaveCurrentQuery = trimmedQuery.length >= 2 &&
                savedSearches.none { it.equals(trimmedQuery, ignoreCase = true) }
            if (canSaveCurrentQuery || savedSearches.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            },
                            border = androidx.compose.foundation.BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            )
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .clickable { onSearchChange(term) }
                                        .padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 7.dp)
                                        .testTag("saved_search_chip_${term.lowercase()}")
                                ) {
                                    Text(
                                        text = term,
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

        // Main Feed Content
        when (listingsState) {
            is UiState.Loading -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    DiscoverFilterBars(
                        filterState = filterState,
                        onSelectCountry = onSelectCountry,
                        onSelectState = onSelectState,
                        onSelectCity = onSelectCity,
                        onSelectLocality = onSelectLocality,
                        onClearLocation = onClearLocation,
                        onSelectCategoryL1 = onSelectCategoryL1,
                        onSelectCategoryL2 = onSelectCategoryL2,
                        onSelectCategoryL3 = onSelectCategoryL3,
                        onSelectCategoryL4 = onSelectCategoryL4,
                        onSelectCategoryPath = onSelectCategoryPath,
                        onClearCategoryHierarchy = onClearCategoryHierarchy,
                        onToggleAttribute = onToggleAttribute
                    )
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }

            is UiState.Error -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    DiscoverFilterBars(
                        filterState = filterState,
                        onSelectCountry = onSelectCountry,
                        onSelectState = onSelectState,
                        onSelectCity = onSelectCity,
                        onSelectLocality = onSelectLocality,
                        onClearLocation = onClearLocation,
                        onSelectCategoryL1 = onSelectCategoryL1,
                        onSelectCategoryL2 = onSelectCategoryL2,
                        onSelectCategoryL3 = onSelectCategoryL3,
                        onSelectCategoryL4 = onSelectCategoryL4,
                        onSelectCategoryPath = onSelectCategoryPath,
                        onClearCategoryHierarchy = onClearCategoryHierarchy,
                        onToggleAttribute = onToggleAttribute
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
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
                val listings = listingsState.data
                val promoted = listings.filter { it.promoted }

                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, top = 10.dp, end = 16.dp, bottom = 92.dp),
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
                            onClearLocation = onClearLocation,
                            onSelectCategoryL1 = onSelectCategoryL1,
                            onSelectCategoryL2 = onSelectCategoryL2,
                            onSelectCategoryL3 = onSelectCategoryL3,
                            onSelectCategoryL4 = onSelectCategoryL4,
                            onSelectCategoryPath = onSelectCategoryPath,
                            onClearCategoryHierarchy = onClearCategoryHierarchy,
                            onToggleAttribute = onToggleAttribute,
                            horizontalPadding = 0.dp
                        )
                    }

                    if (listings.isEmpty()) {
                        item(key = "empty_discover_state", contentType = "empty_state") {
                            EmptyDiscoverState(
                                hasActiveFilters = filterState.query.isNotBlank() ||
                                    filterState.selectedCategory != null ||
                                    filterState.hasCategoryHierarchyFilter ||
                                    filterState.hasLocationFilter ||
                                    activeFilterCount > 0,
                                isBusy = isBusy,
                                onClearFilters = onClearFilters,
                                onPostListingClick = onPostListingClick,
                                onSeedStarterClick = onSeedStarterClick
                            )
                        }
                    } else {
                        val hasNarrowingFilter = filterState.maxPrice != null ||
                            filterState.onlyBusinessSellers ||
                            filterState.onlySaved ||
                            filterState.maxDistanceKm != null ||
                            filterState.attributeFilters.isNotEmpty()
                        if (promoted.isNotEmpty() &&
                            filterState.query.isBlank() &&
                            filterState.selectedCategory == null &&
                            !filterState.hasCategoryHierarchyFilter &&
                            !hasNarrowingFilter
                        ) {
                            item {
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Star,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Premium & Featured Listings",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        items(promoted, key = { "promo_${it.id}" }) { item ->
                                            PromotedSpotlightCard(
                                                listing = item,
                                                sellerProfile = sellersById[item.sellerId],
                                                distanceLabel = distanceLabelFor(item),
                                                onClick = { onListingClick(item) }
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                            }
                        }

                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${listings.size} local ${if (listings.size == 1) "listing" else "listings"}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (filterState.query.isNotBlank()) {
                                        TextButton(
                                            onClick = { onOpenAiStudio(AiStudioTab.MATCH_GROUND, filterState.query) }
                                        ) {
                                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("AI Match")
                                        }
                                    }
                                    if (activeFilterCount > 0 || filterState.selectedCategory != null || filterState.hasCategoryHierarchyFilter || filterState.query.isNotEmpty() || filterState.hasLocationFilter) {
                                        TextButton(onClick = onClearFilters) {
                                            Text("Reset filters")
                                        }
                                    }
                                }
                            }
                        }

                        items(
                            items = listings,
                            key = { it.id },
                            contentType = { "listing_card" }
                        ) { listing ->
                            ListingCard(
                                listing = listing,
                                isSaved = listing.id in savedIds,
                                isOwnListing = listing.sellerId == currentUserId,
                                sellerProfile = sellersById[listing.sellerId],
                                distanceLabel = distanceLabelFor(listing),
                                onClick = { onListingClick(listing) },
                                onToggleSave = { onToggleSave(listing) },
                                modifier = Modifier.testTag("listing_card_${listing.id}")
                            )
                        }

                        if (hasMoreListings) {
                            item(key = "load_more_footer", contentType = "load_more") {
                                OutlinedButton(
                                    onClick = onLoadMore,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp)
                                        .testTag("load_more_listings_button")
                                ) {
                                    Text("Load More Listings", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var maxPriceInput by remember(showFilterSheet) {
            mutableFloatStateOf(filterState.maxPrice?.toFloat() ?: 5000f)
        }
        var enableMaxPrice by remember(showFilterSheet) {
            mutableStateOf(filterState.maxPrice != null)
        }
        var enableDistanceRadius by remember(showFilterSheet) {
            mutableStateOf(filterState.maxDistanceKm != null)
        }
        val usesKm = MarketplaceRegions.usesKilometers(filterState.selectedCountryCode)
        val distanceUnit = if (usesKm) "km" else "mi"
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
                                    "Within ${maxDistanceUnitInput.roundToInt()} $distanceUnit (GPS)"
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

                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (enableMaxPrice) "Max price: $currencySymbol${maxPriceInput.roundToInt()}" else "Any price",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Switch(checked = enableMaxPrice, onCheckedChange = { enableMaxPrice = it })
                    }
                    if (enableMaxPrice) {
                        Slider(
                            value = maxPriceInput,
                            onValueChange = { maxPriceInput = it },
                            valueRange = 25f..5000f
                        )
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
                            onClearFilters()
                            showFilterSheet = false
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Reset")
                    }
                    Button(
                        onClick = {
                            val distKm = if (hasGps && enableDistanceRadius) {
                                if (usesKm) maxDistanceUnitInput.toDouble()
                                else maxDistanceUnitInput.toDouble() * 1.60934
                            } else null
                            onApplyFilterOptions(
                                if (enableMaxPrice) maxPriceInput.toDouble() else null,
                                bizOnly,
                                savedOnly,
                                sortOpt,
                                distKm
                            )
                            showFilterSheet = false
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Apply Filters")
                    }
                }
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
    onClearLocation: () -> Unit,
    onSelectCategoryL1: (String?) -> Unit,
    onSelectCategoryL2: (String?) -> Unit,
    onSelectCategoryL3: (String?) -> Unit,
    onSelectCategoryL4: (String?) -> Unit,
    onSelectCategoryPath: (String?, String?, String?, String?) -> Unit,
    onClearCategoryHierarchy: () -> Unit,
    onToggleAttribute: (String, String) -> Unit,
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
            onClearLocation = onClearLocation
        )

        Spacer(modifier = Modifier.height(10.dp))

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
            onClearCategory = onClearCategoryHierarchy
        )

        AnimatedVisibility(visible = filterState.selectedCategory != null) {
            val category = filterState.selectedCategory
            if (category != null) {
                val chipFields = category.customFields.filter { it.options.isNotEmpty() }
                if (chipFields.isNotEmpty()) {
                    Column(modifier = Modifier.padding(top = 6.dp)) {
                        Text(
                            text = "${category.label} attributes",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            chipFields.forEach { field ->
                                items(field.options) { option ->
                                    val isActive = filterState.attributeFilters[field.key] == option
                                    FilterChip(
                                        selected = isActive,
                                        onClick = { onToggleAttribute(field.key, option) },
                                        label = { Text("${field.label}: $option", style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    )
                                }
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
    isBusy: Boolean,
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
                .height(132.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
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
                            listOf(Color.Transparent, Color(0xB81C1917)),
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
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (hasActiveFilters) {
                        "Try clearing a category attribute filter, GPS radius, or search keyword to see more neighborhood listings."
                    } else {
                        "Post your first product, service, rental, or community notice—or add a starter pack of 5 mixed-category listings to explore search & custom filters immediately."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (hasActiveFilters) {
                    Button(
                        onClick = onClearFilters,
                        modifier = Modifier.fillMaxWidth()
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

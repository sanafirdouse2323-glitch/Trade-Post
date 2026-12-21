package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.MediaPickerUtils
import com.example.location.LocationHelper
import com.example.model.BusinessPage
import com.example.model.DistanceUnit
import com.example.model.Listing
import com.example.model.MarketplaceRegions
import com.example.model.SellerProfile
import com.example.ui.components.BusinessBadge
import com.example.ui.components.DistancePill
import com.example.ui.components.LastSeenLabel
import com.example.ui.components.RatingBadge
import com.example.ui.components.RegionFilterBar
import com.example.ui.components.VerificationBadge
import com.example.ui.components.categoryIcon
import com.example.ui.components.rememberAppHaptics
import com.example.ui.state.DiscoverFilterState
import com.example.ui.state.UiState
import com.example.ui.theme.MediaScrimStrong

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun BusinessDirectoryScreen(
    businessesState: UiState<List<BusinessPage>>,
    allActiveListings: List<Listing>,
    hasOwnBusinessPage: Boolean,
    onBusinessClick: (BusinessPage) -> Unit,
    onSetupBusinessClick: () -> Unit,
    modifier: Modifier = Modifier,
    sellersById: Map<String, SellerProfile> = emptyMap(),
    userLatitude: Double? = null,
    userLongitude: Double? = null,
    filterState: DiscoverFilterState = DiscoverFilterState(),
    onSelectCountry: (String?) -> Unit = {},
    onSelectState: (String?) -> Unit = {},
    onSelectCity: (String?) -> Unit = {},
    onSelectLocality: (String?) -> Unit = {},
    onSelectRegion: ((String?, String?, String?, String?) -> Unit)? = null,
    onClearLocation: () -> Unit = {},
    detectedCountryCode: String? = null,
    onResetToDetectedCountry: (() -> Unit)? = null,
    distanceUnit: DistanceUnit = DistanceUnit.AUTO,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {}
) {
    val haptics = rememberAppHaptics()
    var search by remember { mutableStateOf("") }

    val listingCountsBySeller = remember(allActiveListings) {
        allActiveListings.groupingBy { it.sellerId }.eachCount()
    }

    val filteredBusinesses = remember(businessesState, filterState, search) {
        val raw = (businessesState as? UiState.Success)?.data.orEmpty()
        val selCountry = filterState.selectedCountryCode?.trim()?.takeIf { it.isNotEmpty() }
        val selCountryObj = MarketplaceRegions.findCountry(selCountry)
        val selState = filterState.selectedState?.trim()?.takeIf { it.isNotEmpty() }
        val selCity = filterState.selectedCity?.trim()?.takeIf { it.isNotEmpty() }
        val selLocality = filterState.selectedLocality?.trim()?.takeIf { it.isNotEmpty() }
        val q = search.trim().lowercase()

        raw.filter { biz ->
            val matchesCountry = selCountry == null ||
                biz.countryCode.equals(selCountry, ignoreCase = true) ||
                (selCountryObj != null && (
                    biz.countryName.equals(selCountryObj.name, ignoreCase = true) ||
                        biz.neighborhood.contains(selCountryObj.name, ignoreCase = true)
                    ))
            val matchesState = selState == null ||
                biz.state.equals(selState, ignoreCase = true) ||
                biz.neighborhood.contains(selState, ignoreCase = true)
            val matchesCity = selCity == null ||
                biz.city.equals(selCity, ignoreCase = true) ||
                biz.neighborhood.contains(selCity, ignoreCase = true)
            val matchesLocality = selLocality == null ||
                biz.locality.equals(selLocality, ignoreCase = true) ||
                biz.neighborhood.contains(selLocality, ignoreCase = true)

            val matchesSearch = q.isEmpty() ||
                biz.businessName.lowercase().contains(q) ||
                biz.tagline.lowercase().contains(q) ||
                biz.neighborhood.lowercase().contains(q) ||
                biz.countryName.lowercase().contains(q) ||
                biz.state.lowercase().contains(q) ||
                biz.city.lowercase().contains(q) ||
                biz.locality.lowercase().contains(q) ||
                biz.serviceTags.any { it.lowercase().contains(q) }

            matchesCountry && matchesState && matchesCity && matchesLocality && matchesSearch
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .statusBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Local Businesses", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "Dedicated company pages, ratings & credibility",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    onClick = onSetupBusinessClick,
                    modifier = Modifier.testTag("launch_business_page_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            Icons.Filled.Storefront,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (hasOwnBusinessPage) "My Page" else "Create Page",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search studios, contractors, shops...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.background,
                    unfocusedContainerColor = MaterialTheme.colorScheme.background
                ),
                modifier = Modifier.fillMaxWidth()
            )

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
        }

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                haptics.tick()
                onRefresh()
            },
            modifier = Modifier.fillMaxSize()
        ) {
            when (businessesState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                is UiState.Error -> Box(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(businessesState.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    val hasAnyBusinesses = businessesState.data.isNotEmpty()
                    val hasActiveDirFilter = search.isNotBlank() || filterState.hasLocationFilter
                    if (filteredBusinesses.isEmpty()) {
                        if (hasAnyBusinesses && hasActiveDirFilter) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Text(
                                        text = "No matching businesses found",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Try adjusting your search or clearing the region filter.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    androidx.compose.material3.OutlinedButton(
                                        onClick = {
                                            search = ""
                                            onClearLocation()
                                        },
                                        modifier = Modifier.testTag("biz_directory_clear_filters")
                                    ) {
                                        Text("Clear Filters")
                                    }
                                }
                            }
                        } else {
                            BusinessDirectoryEmptyState(
                                hasOwnBusinessPage = hasOwnBusinessPage,
                                onSetupBusinessClick = onSetupBusinessClick
                            )
                        }
                    } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredBusinesses, key = { it.id }) { biz ->
                            val seller = sellersById[biz.ownerId]
                            val effectiveVerified = seller?.verified ?: biz.verified
                            val effectiveRating = seller?.ratingAverage ?: biz.ratingAverage
                            val effectiveReviewCount = seller?.reviewCount ?: biz.reviewCount
                            val effectivePos = seller?.positiveCount ?: biz.positiveCount
                            val effectiveNeg = seller?.negativeCount ?: biz.negativeCount
                            val effectiveLastSeen = seller?.effectiveLastSeen ?: biz.effectiveLastSeen
                            val effectiveShowLastSeen = seller?.showLastSeen ?: true
                            val bizLat = seller?.latitude ?: biz.latitude
                            val bizLon = seller?.longitude ?: biz.longitude
                            val distanceLabel = remember(
                                userLatitude,
                                userLongitude,
                                bizLat,
                                bizLon,
                                biz.countryCode,
                                filterState.selectedCountryCode,
                                distanceUnit
                            ) {
                                LocationHelper.computeDistanceLabel(
                                    fromLat = userLatitude,
                                    fromLon = userLongitude,
                                    toLat = bizLat,
                                    toLon = bizLon,
                                    countryCode = biz.countryCode.ifBlank { filterState.selectedCountryCode },
                                    unitOverride = distanceUnit
                                )
                            }
                            val activeCount = listingCountsBySeller[biz.ownerId] ?: 0

                            BusinessDirectoryCard(
                                biz = biz,
                                effectiveVerified = effectiveVerified,
                                effectiveRating = effectiveRating,
                                effectiveReviewCount = effectiveReviewCount,
                                effectivePos = effectivePos,
                                effectiveNeg = effectiveNeg,
                                effectiveLastSeen = effectiveLastSeen,
                                effectiveShowLastSeen = effectiveShowLastSeen,
                                distanceLabel = distanceLabel,
                                activeCount = activeCount,
                                onClick = { onBusinessClick(biz) }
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
private fun BusinessDirectoryEmptyState(
    hasOwnBusinessPage: Boolean,
    onSetupBusinessClick: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_business_banner,
                    contentDescription = "Local workshop storefront",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, MediaScrimStrong),
                                startY = 80f
                            )
                        )
                )
                Text(
                    text = "Give your local business a dedicated storefront",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                )
            }
        }
        item {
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
                        text = "Professional sellers can publish a company page with hours, specialty tags, shareable storefront link, verified credibility, and community reviews.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onSetupBusinessClick,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Storefront, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (hasOwnBusinessPage) "Manage My Business Page" else "Launch Business Page")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BusinessDirectoryCard(
    biz: BusinessPage,
    effectiveVerified: Boolean,
    effectiveRating: Double,
    effectiveReviewCount: Int,
    effectivePos: Int,
    effectiveNeg: Int,
    effectiveLastSeen: com.google.firebase.Timestamp?,
    effectiveShowLastSeen: Boolean = true,
    distanceLabel: String?,
    activeCount: Int,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    if (biz.logoUrl.isNotBlank()) {
                        AsyncImage(
                            model = MediaPickerUtils.decodeDisplayModel(biz.logoUrl),
                            contentDescription = "${biz.businessName} logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = categoryIcon(biz.categoryEnum),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = biz.businessName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (biz.tagline.isNotBlank()) {
                        Text(
                            text = biz.tagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BusinessBadge()
                VerificationBadge(verified = effectiveVerified, compact = true)
                RatingBadge(
                    ratingAverage = effectiveRating,
                    reviewCount = effectiveReviewCount,
                    positiveCount = effectivePos,
                    negativeCount = effectiveNeg,
                    compact = false
                )
                if (biz.establishedLabel.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = biz.establishedLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (distanceLabel != null) {
                    DistancePill(distanceLabel = distanceLabel)
                }
            }

            if (biz.serviceTags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    biz.serviceTags.take(4).forEach { tag ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                LastSeenLabel(
                    timestamp = effectiveLastSeen,
                    showLastSeen = effectiveShowLastSeen
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            Icons.Filled.LocationOn,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            biz.shortLocation,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "$activeCount ${if (activeCount == 1) "ad" else "ads"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

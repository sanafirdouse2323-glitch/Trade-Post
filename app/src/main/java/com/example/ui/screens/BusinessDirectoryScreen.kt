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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.MediaPickerUtils
import com.example.location.MapsLauncher
import com.example.model.AccountType
import com.example.ui.state.AiTaskState
import com.example.model.BusinessPage
import com.example.model.EscrowOrder
import com.example.model.EscrowStatus
import com.example.model.Listing
import com.example.model.ListingStatus
import com.example.model.MarketplaceRegions
import com.example.model.ProfileReview
import com.example.model.ReviewSentiment
import com.example.model.SellerProfile
import com.example.model.formatDistance
import com.example.model.formatLastSeen
import com.example.model.haversineDistanceKm
import com.example.model.toSeoSlug
import com.example.ui.components.BusinessBadge
import com.example.ui.components.DistancePill
import com.example.ui.components.LastSeenLabel
import com.example.ui.components.ListingCard
import com.example.ui.components.RatingBadge
import com.example.ui.components.RegionFilterBar
import com.example.ui.components.SeoPreviewCard
import com.example.ui.components.VerificationBadge
import com.example.ui.components.categoryIcon
import com.example.util.SvgStudioUtils
import java.util.Calendar
import com.example.ui.state.DiscoverFilterState
import com.example.ui.state.UiState
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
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
    onClearLocation: () -> Unit = {}
) {
    var search by remember { mutableStateOf("") }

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
                onClearLocation = onClearLocation
            )
        }

        when (businessesState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is UiState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(businessesState.message, color = MaterialTheme.colorScheme.error)
            }
            is UiState.Success -> {
                val selCountry = filterState.selectedCountryCode?.trim()?.takeIf { it.isNotEmpty() }
                val selCountryObj = MarketplaceRegions.findCountry(selCountry)
                val selState = filterState.selectedState?.trim()?.takeIf { it.isNotEmpty() }
                val selCity = filterState.selectedCity?.trim()?.takeIf { it.isNotEmpty() }
                val selLocality = filterState.selectedLocality?.trim()?.takeIf { it.isNotEmpty() }

                val filtered = businessesState.data.filter { biz ->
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

                    val q = search.trim().lowercase()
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

                if (filtered.isEmpty()) {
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
                                                listOf(Color.Transparent, Color(0xBD1C1917)),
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
                                        text = "Professional sellers can publish a company page with hours, specialty tags, SEO storefront link, verified credibility, and community reviews.",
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
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { biz ->
                            val seller = sellersById[biz.ownerId]
                            val effectiveVerified = seller?.verified ?: biz.verified
                            val effectiveRating = seller?.ratingAverage ?: biz.ratingAverage
                            val effectiveReviewCount = seller?.reviewCount ?: biz.reviewCount
                            val effectivePos = seller?.positiveCount ?: biz.positiveCount
                            val effectiveNeg = seller?.negativeCount ?: biz.negativeCount
                            val effectiveLastSeen = seller?.effectiveLastSeen ?: biz.effectiveLastSeen
                            val bizLat = seller?.latitude ?: biz.latitude
                            val bizLon = seller?.longitude ?: biz.longitude
                            val distanceLabel = if (userLatitude != null && userLongitude != null && bizLat != null && bizLon != null) {
                                formatDistance(
                                    haversineDistanceKm(userLatitude, userLongitude, bizLat, bizLon),
                                    MarketplaceRegions.usesKilometers(biz.countryCode.ifBlank { filterState.selectedCountryCode })
                                )
                            } else null

                            val activeCount = allActiveListings.count { it.sellerId == biz.ownerId }
                            Surface(
                                onClick = { onBusinessClick(biz) },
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
                                        LastSeenLabel(timestamp = effectiveLastSeen)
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
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BusinessStorefrontScreen(
    businessPage: BusinessPage?,
    sellerNameFallback: String,
    sellerNeighborhoodFallback: String,
    sellerBioFallback: String,
    sellerListings: List<Listing>,
    savedIds: Set<String>,
    currentUserId: String,
    onBack: () -> Unit,
    onListingClick: (Listing) -> Unit,
    onToggleSave: (Listing) -> Unit,
    sellerProfile: SellerProfile? = null,
    reviewsState: UiState<List<ProfileReview>> = UiState.Success(emptyList()),
    isBusy: Boolean = false,
    distanceLabel: String? = null,
    eligibleOrders: List<EscrowOrder> = emptyList(),
    onSubmitReview: (orderId: String, rating: Int, sentiment: ReviewSentiment, comment: String) -> Unit = { _, _, _, _ -> },
    sellerTrustState: AiTaskState<String> = AiTaskState.Idle,
    onRequestAiTrustSummary: (
        sellerName: String,
        accountTypeLabel: String,
        verified: Boolean,
        positiveCount: Int,
        negativeCount: Int,
        comments: List<String>
    ) -> Unit = { _, _, _, _, _, _ -> }
) {
    val context = LocalContext.current
    var reviewFilter by remember { mutableStateOf<ReviewSentiment?>(null) }
    var showReviewDialog by remember { mutableStateOf(false) }

    val targetSellerId = sellerProfile?.userId?.ifBlank { sellerProfile.id }
        ?: businessPage?.ownerId
        ?: sellerListings.firstOrNull()?.sellerId
        ?: ""
    val isBusinessAccount = businessPage != null || sellerProfile?.accountTypeEnum == AccountType.BUSINESS
    val effectiveVerified = sellerProfile?.verified ?: businessPage?.verified ?: sellerListings.firstOrNull()?.sellerVerified ?: false
    val verificationNote = sellerProfile?.verificationMethod?.takeIf { it.isNotBlank() }
        ?: if (effectiveVerified) "Identity & Contact Verified" else "Unverified Account"
    val effectiveRating = sellerProfile?.ratingAverage ?: businessPage?.ratingAverage ?: sellerListings.firstOrNull()?.sellerRating ?: 0.0
    val effectiveReviewCount = sellerProfile?.reviewCount ?: businessPage?.reviewCount ?: sellerListings.firstOrNull()?.sellerReviewCount ?: 0
    val effectivePositive = sellerProfile?.positiveCount ?: businessPage?.positiveCount ?: 0
    val effectiveNegative = sellerProfile?.negativeCount ?: businessPage?.negativeCount ?: 0
    val effectiveLastSeen = sellerProfile?.effectiveLastSeen ?: businessPage?.effectiveLastSeen ?: sellerListings.firstOrNull()?.sellerLastSeenAt
    val effectiveNeighborhood = businessPage?.formattedLocation ?: sellerProfile?.formattedLocation ?: sellerNeighborhoodFallback
    val effectiveDisplayTitle = businessPage?.businessName ?: sellerProfile?.displayName ?: sellerNameFallback
    val canReview = targetSellerId.isNotBlank() && targetSellerId != currentUserId
    val liveReviews = (reviewsState as? UiState.Success)?.data.orEmpty()
    val eligibleReviewOrder = remember(eligibleOrders, liveReviews, currentUserId) {
        eligibleOrders.firstOrNull { order ->
            order.statusEnum == EscrowStatus.RELEASED &&
                order.buyerId == currentUserId &&
                liveReviews.none { it.orderId == order.id && it.reviewerId == currentUserId }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = effectiveDisplayTitle,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(178.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
                ) {
                    val heroModel: Any = businessPage?.bannerUrl?.takeIf { it.isNotBlank() }?.let {
                        MediaPickerUtils.decodeDisplayModel(it)
                    } ?: if (isBusinessAccount) R.drawable.img_business_banner else R.drawable.img_hero_marketplace
                    AsyncImage(
                        model = heroModel,
                        contentDescription = "Storefront banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color(0xD91C1917)),
                                    startY = 40f
                                )
                            )
                    )
                    val bizLogo = businessPage?.logoUrl?.takeIf { it.isNotBlank() }
                    if (bizLogo != null) {
                        AsyncImage(
                            model = MediaPickerUtils.decodeDisplayModel(bizLogo),
                            contentDescription = "${effectiveDisplayTitle} logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(14.dp)
                                .size(52.dp)
                                .clip(CircleShape)
                                .border(2.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                        )
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isBusinessAccount) {
                                BusinessBadge()
                            } else {
                                Surface(
                                    color = Color.White.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Person,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "INDIVIDUAL SELLER",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            VerificationBadge(verified = effectiveVerified, compact = true)
                            if (distanceLabel != null) {
                                DistancePill(distanceLabel = distanceLabel)
                            }
                        }
                        Text(
                            text = effectiveDisplayTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        val subtitle = businessPage?.tagline?.takeIf { it.isNotBlank() }
                            ?: "$effectiveNeighborhood · ${formatLastSeen(effectiveLastSeen)}"
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE7DFD3)
                        )
                    }
                }
            }

            // Credibility, Bio, Last Seen & Location Card
            item {
                Surface(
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
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            VerificationBadge(verified = effectiveVerified, compact = false)
                            LastSeenLabel(timestamp = effectiveLastSeen)
                        }
                        Text(
                            text = if (effectiveVerified) {
                                "Credibility: Verified ($verificationNote)"
                            } else {
                                "Credibility: Unverified profile — inspect items in person at safe public spots"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (effectiveVerified) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        val about = businessPage?.description?.ifBlank { sellerBioFallback }
                            ?: sellerProfile?.bio?.ifBlank { sellerBioFallback }
                            ?: sellerBioFallback
                        if (about.isNotBlank()) {
                            Text(about, style = MaterialTheme.typography.bodyMedium)
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(effectiveNeighborhood, style = MaterialTheme.typography.labelMedium)
                            }
                            if (distanceLabel != null) {
                                DistancePill(distanceLabel = distanceLabel)
                            }
                            if (businessPage != null && businessPage.hoursText.isNotBlank()) {
                                val openNow = remember(businessPage.hoursText) {
                                    isOpenNowStatus(businessPage.hoursText)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.AccessTime,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(businessPage.hoursText, style = MaterialTheme.typography.labelMedium)
                                    if (openNow != null) {
                                        Surface(
                                            color = if (openNow) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier.testTag("storefront_open_status_badge")
                                        ) {
                                            Text(
                                                text = if (openNow) "Open Now" else "Closed",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (openNow) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (businessPage != null && businessPage.websiteOrHandle.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Public,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                                Text(
                                    businessPage.websiteOrHandle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        if (businessPage != null && businessPage.serviceTags.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                businessPage.serviceTags.forEach { tag ->
                                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(8.dp)) {
                                        Text(
                                            tag,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        val targetLat = sellerProfile?.latitude ?: businessPage?.latitude ?: sellerListings.firstOrNull()?.latitude
                        val targetLon = sellerProfile?.longitude ?: businessPage?.longitude ?: sellerListings.firstOrNull()?.longitude
                        var flyerError by remember { mutableStateOf<String?>(null) }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    MapsLauncher.openLocationInGoogleMaps(
                                        context = context,
                                        latitude = targetLat,
                                        longitude = targetLon,
                                        label = "$effectiveDisplayTitle $effectiveNeighborhood"
                                    )
                                }
                            ) {
                                Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open in Google Maps")
                            }
                            if (businessPage != null) {
                                OutlinedButton(
                                    onClick = {
                                        val doc = SvgStudioUtils.parseSvg(
                                            SvgStudioUtils.defaultTemplateSvg(
                                                title = effectiveDisplayTitle,
                                                subtitle = businessPage.tagline.ifBlank { effectiveNeighborhood },
                                                priceLabel = "${sellerListings.size} Active Deals",
                                                locationLabel = effectiveNeighborhood
                                            )
                                        )
                                        val qrUrl = "https://localtrust.app/b/${businessPage.seoSlug.ifBlank { toSeoSlug(effectiveDisplayTitle) }}"
                                        SvgStudioUtils.renderFlyerWithQrToPngUri(
                                            context = context,
                                            parsedSvg = doc,
                                            qrUrl = qrUrl,
                                            fileNamePrefix = businessPage.seoSlug.ifBlank { "storefront_flyer" }
                                        ).onSuccess { uri ->
                                            flyerError = null
                                            SvgStudioUtils.shareFlyerPng(context, uri, effectiveDisplayTitle) { err ->
                                                flyerError = err
                                            }
                                        }.onFailure { err ->
                                            flyerError = err.localizedMessage ?: "Unable to share storefront flyer."
                                        }
                                    },
                                    modifier = Modifier.testTag("storefront_share_flyer_button")
                                ) {
                                    Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Share Storefront Flyer")
                                }
                            }
                        }
                        if (!flyerError.isNullOrBlank()) {
                            Text(
                                text = flyerError.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            // Ratings & Positive/Negative Breakdown Card
            item {
                val reviewsList = (reviewsState as? UiState.Success)?.data.orEmpty()
                val shownCount = if (reviewsList.isNotEmpty()) reviewsList.size else effectiveReviewCount
                val shownAvg = if (reviewsList.isNotEmpty()) {
                    reviewsList.map { it.rating }.average()
                } else effectiveRating
                val shownPos = if (reviewsList.isNotEmpty()) {
                    reviewsList.count { it.sentimentEnum == ReviewSentiment.POSITIVE }
                } else effectivePositive
                val shownNeg = if (reviewsList.isNotEmpty()) {
                    reviewsList.count { it.sentimentEnum == ReviewSentiment.NEGATIVE }
                } else effectiveNegative
                val positiveRatio = if (shownCount > 0) (shownPos.toFloat() / shownCount.toFloat()).coerceIn(0f, 1f) else 0f

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onRequestAiTrustSummary(
                                    effectiveDisplayTitle,
                                    if (isBusinessAccount) "Business Profile" else "Individual Seller",
                                    effectiveVerified,
                                    shownPos,
                                    shownNeg,
                                    reviewsList.map { "${it.rating}/5 (${it.sentimentEnum.label}): ${it.comment}" }
                                )
                            },
                            enabled = sellerTrustState !is AiTaskState.Loading
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (sellerTrustState is AiTaskState.Loading) "Summarizing credibility..." else "AI Credibility Summary")
                        }
                        when (sellerTrustState) {
                            is AiTaskState.Success -> Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = sellerTrustState.data,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                            is AiTaskState.Error -> Text(
                                text = sellerTrustState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                            else -> Unit
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.tertiaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (shownCount > 0) String.format(Locale.US, "%.1f", shownAvg) else "—",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Star,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (shownCount > 0) {
                                                "$shownCount ${if (shownCount == 1) "review" else "reviews"}"
                                            } else {
                                                "No reviews yet"
                                            },
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                    Text(
                                        text = if (shownCount > 0) {
                                            "${(positiveRatio * 100f).roundToInt()}% positive feedback"
                                        } else {
                                            "Be the first neighbor to rate this profile"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (canReview) {
                                OutlinedButton(
                                    onClick = { showReviewDialog = true },
                                    enabled = !isBusy,
                                    modifier = Modifier.testTag("open_review_dialog_button")
                                ) {
                                    Icon(Icons.Filled.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Rate")
                                }
                            }
                        }

                        // Positive vs Negative visual ratio bar
                        if (shownCount > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.25f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(positiveRatio)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(50))
                                        .background(MaterialTheme.colorScheme.secondary)
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.ThumbUp,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "$shownPos Positive",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.ThumbDown,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "$shownNeg Negative",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (businessPage != null) {
                item {
                    SeoPreviewCard(
                        slugPrefix = "b",
                        slug = businessPage.seoSlug,
                        title = "${businessPage.businessName} · ${businessPage.neighborhood}",
                        tags = businessPage.serviceTags
                    )
                }
            }

            val featuredCatalog = sellerListings
                .filter { it.promoted || it.statusEnum == ListingStatus.ACTIVE }
                .take(5)
            if (featuredCatalog.isNotEmpty()) {
                item {
                    HorizontalListingsShowcaseRow(
                        title = "Featured Showcase",
                        listings = featuredCatalog,
                        onListingClick = onListingClick
                    )
                }
            }

            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Active Catalog (${sellerListings.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            items(sellerListings, key = { it.id }) { listing ->
                ListingCard(
                    listing = listing,
                    isSaved = listing.id in savedIds,
                    isOwnListing = listing.sellerId == currentUserId,
                    onClick = { onListingClick(listing) },
                    onToggleSave = { onToggleSave(listing) },
                    sellerProfile = sellerProfile,
                    distanceLabel = distanceLabel
                )
            }

            // Reviews Section
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Reviews & Feedback",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            when (reviewsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Text(
                            text = reviewsState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                is UiState.Success -> {
                    val allReviews = reviewsState.data
                    val posCount = allReviews.count { it.sentimentEnum == ReviewSentiment.POSITIVE }
                    val negCount = allReviews.count { it.sentimentEnum == ReviewSentiment.NEGATIVE }

                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = reviewFilter == null,
                                onClick = { reviewFilter = null },
                                label = { Text("All (${allReviews.size})") }
                            )
                            FilterChip(
                                selected = reviewFilter == ReviewSentiment.POSITIVE,
                                onClick = {
                                    reviewFilter = if (reviewFilter == ReviewSentiment.POSITIVE) null else ReviewSentiment.POSITIVE
                                },
                                leadingIcon = {
                                    Icon(Icons.Filled.ThumbUp, contentDescription = null, modifier = Modifier.size(14.dp))
                                },
                                label = { Text("Positive ($posCount)") }
                            )
                            FilterChip(
                                selected = reviewFilter == ReviewSentiment.NEGATIVE,
                                onClick = {
                                    reviewFilter = if (reviewFilter == ReviewSentiment.NEGATIVE) null else ReviewSentiment.NEGATIVE
                                },
                                leadingIcon = {
                                    Icon(Icons.Filled.ThumbDown, contentDescription = null, modifier = Modifier.size(14.dp))
                                },
                                label = { Text("Negative ($negCount)") }
                            )
                        }
                    }

                    val shownReviews = allReviews.filter { r ->
                        reviewFilter == null || r.sentimentEnum == reviewFilter
                    }

                    if (shownReviews.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                            ) {
                                Text(
                                    text = if (allReviews.isEmpty()) {
                                        "No written reviews yet for this profile."
                                    } else {
                                        "No ${reviewFilter?.label?.lowercase().orEmpty()} reviews matching this filter."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(shownReviews, key = { it.id }) { review ->
                            ProfileReviewCard(review = review)
                        }
                    }
                }
            }
        }
    }

    if (showReviewDialog) {
        val targetOrder = eligibleReviewOrder
        if (targetOrder == null) {
            AlertDialog(
                onDismissRequest = { showReviewDialog = false },
                title = { Text("Verified Transaction Required") },
                text = {
                    Text(
                        text = "To protect marketplace trust, profile reviews require a completed Safe-Meetup order with $effectiveDisplayTitle (where you confirmed pickup & completion). Each completed order supports one verified review.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                confirmButton = {
                    TextButton(onClick = { showReviewDialog = false }) { Text("Got it") }
                }
            )
        } else {
            var rating by remember { mutableIntStateOf(5) }
            var sentiment by remember { mutableStateOf(ReviewSentiment.POSITIVE) }
            var comment by remember { mutableStateOf("") }
            var showError by remember { mutableStateOf(false) }

            val commentInvalid = comment.trim().length < 4

            AlertDialog(
                onDismissRequest = { showReviewDialog = false },
                title = { Text("Review $effectiveDisplayTitle") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Verified order: \"${targetOrder.listingTitle}\" (${targetOrder.formattedAmount})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            for (star in 1..5) {
                                IconButton(
                                    onClick = {
                                        rating = star
                                        sentiment = if (star >= 3) ReviewSentiment.POSITIVE else ReviewSentiment.NEGATIVE
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (star <= rating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                        contentDescription = "$star stars",
                                        tint = if (star <= rating) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = sentiment == ReviewSentiment.POSITIVE,
                                onClick = { sentiment = ReviewSentiment.POSITIVE },
                                leadingIcon = {
                                    Icon(Icons.Filled.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text("Positive") },
                                modifier = Modifier.testTag("review_positive_chip")
                            )
                            FilterChip(
                                selected = sentiment == ReviewSentiment.NEGATIVE,
                                onClick = { sentiment = ReviewSentiment.NEGATIVE },
                                leadingIcon = {
                                    Icon(Icons.Filled.ThumbDown, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text("Negative") },
                                modifier = Modifier.testTag("review_negative_chip")
                            )
                        }
                        OutlinedTextField(
                            value = comment,
                            onValueChange = { if (it.length <= 400) comment = it },
                            label = { Text("Your experience") },
                            placeholder = { Text("Punctuality, item condition, communication...") },
                            isError = showError && commentInvalid,
                            supportingText = if (showError && commentInvalid) {
                                { Text("Please write at least 4 characters") }
                            } else null,
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("review_comment_input")
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (commentInvalid) {
                                showError = true
                            } else {
                                showReviewDialog = false
                                onSubmitReview(targetOrder.id, rating, sentiment, comment.trim())
                            }
                        },
                        modifier = Modifier.testTag("submit_review_button")
                    ) {
                        Text("Submit Verified Review")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showReviewDialog = false }) { Text("Cancel") }
                }
            )
        }
    }
}

@Composable
fun ProfileReviewCard(
    review: ProfileReview,
    modifier: Modifier = Modifier
) {
    val isPositive = review.sentimentEnum == ReviewSentiment.POSITIVE
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = review.reviewerName.ifBlank { "Community Member" },
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        color = if (isPositive) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = if (isPositive) Icons.Filled.ThumbUp else Icons.Filled.ThumbDown,
                                contentDescription = null,
                                tint = if (isPositive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = review.sentimentEnum.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isPositive) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    repeat(review.rating.coerceIn(1, 5)) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
            Text(
                text = review.comment,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (review.listingTitle.isNotBlank()) {
                    Text(
                        text = "Re: ${review.listingTitle}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                Text(
                    text = formatLastSeen(review.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun isOpenNowStatus(hoursText: String): Boolean? {
    val clean = hoursText.trim().lowercase(Locale.ROOT)
    if (clean.isEmpty()) return null
    if (clean.contains("24/7") || clean.contains("24 hours") || clean.contains("open 24")) {
        return true
    }
    if (clean.contains("closed today") || clean.contains("temporarily closed")) {
        return false
    }
    val match = Regex("(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?\\s*[-–—to]+\\s*(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?")
        .find(clean) ?: return null

    fun toMinutes(hourRaw: Int, minRaw: Int, amPm: String?, defaultPmIfSmall: Boolean = false): Int? {
        if (hourRaw !in 0..24 || minRaw !in 0..59) return null
        val h24 = when (amPm) {
            "am" -> if (hourRaw == 12) 0 else hourRaw
            "pm" -> if (hourRaw == 12) 12 else (hourRaw + 12).coerceAtMost(24)
            else -> if (defaultPmIfSmall && hourRaw in 1..11) hourRaw + 12 else hourRaw
        }
        return h24 * 60 + minRaw
    }

    val startHour = match.groupValues[1].toIntOrNull() ?: return null
    val startMin = match.groupValues[2].toIntOrNull() ?: 0
    val startMeridiem = match.groupValues[3].takeIf { it.isNotBlank() }
    val endHour = match.groupValues[4].toIntOrNull() ?: return null
    val endMin = match.groupValues[5].toIntOrNull() ?: 0
    val endMeridiem = match.groupValues[6].takeIf { it.isNotBlank() }

    val startTotal = toMinutes(startHour, startMin, startMeridiem) ?: return null
    val endTotal = toMinutes(
        endHour,
        endMin,
        endMeridiem,
        defaultPmIfSmall = endMeridiem == null && startMeridiem == null && endHour <= startHour && endHour in 1..11
    ) ?: return null

    val now = Calendar.getInstance()
    val currentMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
    return if (endTotal >= startTotal) {
        currentMinutes in startTotal until endTotal
    } else {
        currentMinutes >= startTotal || currentMinutes < endTotal
    }
}

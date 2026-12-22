package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalOffer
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.MediaPickerUtils
import com.example.location.MapsLauncher
import com.example.model.AccountType
import com.example.model.BusinessHoursHelper
import com.example.model.BusinessPage
import com.example.model.EscrowOrder
import com.example.model.EscrowStatus
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.model.ListingStatus
import com.example.model.MarketplaceRegions
import com.example.model.ProfileReview
import com.example.model.ReviewReasonTag
import com.example.model.ReviewRole
import com.example.model.ReviewSentiment
import com.example.model.SellerProfile
import com.example.model.formatEditablePrice
import com.example.model.formatLastSeen
import com.example.model.formatMemberSince
import com.example.model.formatPresenceStatus
import com.example.model.sanitizeDecimalInput
import com.example.model.toSeoSlug
import com.example.ui.components.BusinessBadge
import com.example.ui.components.DistancePill
import com.example.ui.components.LastSeenLabel
import com.example.ui.components.ListingCard
import com.example.ui.components.VerificationBadge
import com.example.ui.theme.MediaScrimDeep
import com.example.ui.theme.MediaTextMuted
import com.example.ui.state.AiTaskState
import com.example.ui.state.UiState
import com.example.util.SvgStudioUtils
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

private data class StorefrontReviewMetrics(
    val shownCount: Int,
    val shownAvg: Double,
    val shownPos: Int,
    val shownNeg: Int,
    val positiveRatio: Float
)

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
    onSubmitReviewWithReason: ((orderId: String, rating: Int, sentiment: ReviewSentiment, comment: String, reasonTag: String) -> Unit)? = null,
    sellerTrustState: AiTaskState<String> = AiTaskState.Idle,
    onRequestAiTrustSummary: (
        sellerName: String,
        accountTypeLabel: String,
        verified: Boolean,
        positiveCount: Int,
        negativeCount: Int,
        comments: List<String>
    ) -> Unit = { _, _, _, _, _, _ -> },
    completedHandoffsCount: Int = 0,
    onSendBundleInquiry: ((anchorListing: Listing, message: String, offerAmount: Double) -> Unit)? = null,
    isFollowing: Boolean = false,
    onToggleFollow: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var reviewFilter by remember { mutableStateOf<ReviewSentiment?>(null) }
    var showReviewDialog by remember { mutableStateOf(false) }
    var showBundleDialog by remember { mutableStateOf(false) }
    var catalogQuery by rememberSaveable { mutableStateOf("") }
    var catalogCategoryFilter by remember { mutableStateOf<ListingCategory?>(null) }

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
    val effectiveShowLastSeen = sellerProfile?.showLastSeen ?: true
    val effectiveLastSeen = sellerProfile?.effectiveLastSeen ?: businessPage?.effectiveLastSeen ?: sellerListings.firstOrNull()?.sellerLastSeenAt
    val effectiveMemberSince = formatMemberSince(sellerProfile?.createdAt ?: businessPage?.createdAt ?: sellerListings.firstOrNull()?.createdAt)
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
    val featuredCatalog = remember(sellerListings) {
        sellerListings.filter { it.effectiveStatusEnum() == ListingStatus.ACTIVE }.take(5)
    }
    val reviewMetrics = remember(liveReviews, effectiveReviewCount, effectiveRating, effectivePositive, effectiveNegative) {
        val summary = com.example.model.computeEffectiveRatingSummary(
            storedRating = effectiveRating,
            storedReviewCount = effectiveReviewCount,
            storedPositiveCount = effectivePositive,
            storedNegativeCount = effectiveNegative,
            liveReviews = liveReviews
        )
        val ratio = if (summary.reviewCount > 0) (summary.positiveCount.toFloat() / summary.reviewCount.toFloat()).coerceIn(0f, 1f) else 0f
        StorefrontReviewMetrics(summary.reviewCount, summary.ratingAverage, summary.positiveCount, summary.negativeCount, ratio)
    }
    val (allPosCount, allNegCount) = remember(liveReviews) {
        val pos = liveReviews.count { it.sentimentEnum == ReviewSentiment.POSITIVE }
        pos to (liveReviews.size - pos)
    }
    val shownReviews = remember(liveReviews, reviewFilter) {
        if (reviewFilter == null) liveReviews else liveReviews.filter { it.sentimentEnum == reviewFilter }
    }
    val availableCategories = remember(sellerListings) {
        sellerListings.map { it.categoryEnum }.distinct()
    }
    val filteredCatalog = remember(sellerListings, catalogQuery, catalogCategoryFilter) {
        val q = catalogQuery.trim().lowercase(Locale.US)
        sellerListings.filter { item ->
            val matchesCategory = catalogCategoryFilter == null || item.categoryEnum == catalogCategoryFilter
            val matchesQuery = q.isEmpty() ||
                item.title.lowercase(Locale.US).contains(q) ||
                item.description.lowercase(Locale.US).contains(q) ||
                item.categoryBreadcrumb.lowercase(Locale.US).contains(q)
            matchesCategory && matchesQuery
        }
    }
    val bundleEligibleListings = remember(sellerListings) {
        sellerListings.filter {
            it.effectiveStatusEnum() == ListingStatus.ACTIVE && it.categoryEnum != ListingCategory.SERVICES
        }
    }
    val canBundleFromStorefront = currentUserId != targetSellerId &&
        bundleEligibleListings.size >= 2 &&
        onSendBundleInquiry != null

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
                actions = {
                    if (canReview && onToggleFollow != null) {
                        TextButton(
                            onClick = onToggleFollow,
                            modifier = Modifier.testTag("storefront_follow_button")
                        ) {
                            Text(
                                text = if (isFollowing) "Following" else "Follow",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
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
                StorefrontHeroBanner(
                    businessPage = businessPage,
                    isBusinessAccount = isBusinessAccount,
                    effectiveVerified = effectiveVerified,
                    distanceLabel = distanceLabel,
                    effectiveDisplayTitle = effectiveDisplayTitle,
                    effectiveNeighborhood = effectiveNeighborhood,
                    effectiveLastSeen = effectiveLastSeen,
                    showLastSeen = effectiveShowLastSeen
                )
            }

            item {
                val targetLat = sellerProfile?.latitude ?: businessPage?.latitude ?: sellerListings.firstOrNull()?.latitude
                val targetLon = sellerProfile?.longitude ?: businessPage?.longitude ?: sellerListings.firstOrNull()?.longitude
                val about = businessPage?.description?.ifBlank { sellerBioFallback }
                    ?: sellerProfile?.bio?.ifBlank { sellerBioFallback }
                    ?: sellerBioFallback
                StorefrontCredibilityCard(
                    businessPage = businessPage,
                    effectiveVerified = effectiveVerified,
                    verificationNote = verificationNote,
                    effectiveLastSeen = effectiveLastSeen,
                    showLastSeen = effectiveShowLastSeen,
                    memberSinceLabel = effectiveMemberSince,
                    completedHandoffsCount = completedHandoffsCount,
                    about = about,
                    effectiveNeighborhood = effectiveNeighborhood,
                    distanceLabel = distanceLabel,
                    effectiveDisplayTitle = effectiveDisplayTitle,
                    activeDealsCount = sellerListings.size,
                    onOpenMaps = {
                        MapsLauncher.openLocationInGoogleMaps(
                            context = context,
                            latitude = targetLat,
                            longitude = targetLon,
                            label = "$effectiveDisplayTitle $effectiveNeighborhood"
                        )
                    }
                )
            }

            item {
                StorefrontRatingsCard(
                    metrics = reviewMetrics,
                    canReview = canReview,
                    isBusy = isBusy,
                    sellerTrustState = sellerTrustState,
                    onRequestAiTrust = {
                        onRequestAiTrustSummary(
                            effectiveDisplayTitle,
                            if (isBusinessAccount) "Business Profile" else "Individual Seller",
                            effectiveVerified,
                            reviewMetrics.shownPos,
                            reviewMetrics.shownNeg,
                            liveReviews.map { "${it.rating}/5 (${it.sentimentEnum.label}): ${it.comment}" }
                        )
                    },
                    onOpenReviewDialog = { showReviewDialog = true }
                )
            }

            if (featuredCatalog.isNotEmpty()) {
                item {
                    HorizontalListingsShowcaseRow(
                        title = "Featured Showcase",
                        listings = featuredCatalog,
                        onListingClick = onListingClick
                    )
                }
            }

            if (canBundleFromStorefront) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                            .testTag("storefront_bundle_card")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Storefront,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Multi-Item Pickup Bundle",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Pick 2–3 items from $effectiveDisplayTitle for one discounted meetup offer.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            Button(
                                onClick = { showBundleDialog = true },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("storefront_bundle_button")
                            ) {
                                Icon(Icons.Filled.LocalOffer, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Bundle")
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Active Catalog (${filteredCatalog.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    if (sellerListings.size > 1) {
                        OutlinedTextField(
                            value = catalogQuery,
                            onValueChange = { catalogQuery = it },
                            placeholder = { Text("Search within storefront...", style = MaterialTheme.typography.bodySmall) },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search catalog") },
                            trailingIcon = {
                                if (catalogQuery.isNotEmpty()) {
                                    IconButton(onClick = { catalogQuery = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear catalog search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("storefront_catalog_search_input")
                        )
                    }
                    if (availableCategories.size > 1) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = catalogCategoryFilter == null,
                                onClick = { catalogCategoryFilter = null },
                                label = { Text("All (${sellerListings.size})") }
                            )
                            availableCategories.forEach { cat ->
                                FilterChip(
                                    selected = catalogCategoryFilter == cat,
                                    onClick = {
                                        catalogCategoryFilter = if (catalogCategoryFilter == cat) null else cat
                                    },
                                    label = { Text(cat.shortLabel) }
                                )
                            }
                        }
                    }
                }
            }

            items(filteredCatalog, key = { it.id }) { listing ->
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

            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text("Reviews & Feedback", style = MaterialTheme.typography.titleMedium)
            }

            when (reviewsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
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
                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = reviewFilter == null,
                                onClick = { reviewFilter = null },
                                label = { Text("All (${liveReviews.size})") }
                            )
                            FilterChip(
                                selected = reviewFilter == ReviewSentiment.POSITIVE,
                                onClick = {
                                    reviewFilter = if (reviewFilter == ReviewSentiment.POSITIVE) null else ReviewSentiment.POSITIVE
                                },
                                leadingIcon = { Icon(Icons.Filled.ThumbUp, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                label = { Text("Positive ($allPosCount)") }
                            )
                            FilterChip(
                                selected = reviewFilter == ReviewSentiment.NEGATIVE,
                                onClick = {
                                    reviewFilter = if (reviewFilter == ReviewSentiment.NEGATIVE) null else ReviewSentiment.NEGATIVE
                                },
                                leadingIcon = { Icon(Icons.Filled.ThumbDown, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                label = { Text("Negative ($allNegCount)") }
                            )
                        }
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
                                    text = if (liveReviews.isEmpty()) {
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
        StorefrontReviewDialog(
            targetOrder = eligibleReviewOrder,
            effectiveDisplayTitle = effectiveDisplayTitle,
            onDismiss = { showReviewDialog = false },
            onSubmit = { orderId, rating, sentiment, comment, reasonTag ->
                showReviewDialog = false
                val withReason = onSubmitReviewWithReason
                if (withReason != null) {
                    withReason(orderId, rating, sentiment, comment, reasonTag)
                } else {
                    onSubmitReview(orderId, rating, sentiment, comment)
                }
            }
        )
    }

    if (showBundleDialog && canBundleFromStorefront) {
        StorefrontBundleOfferDialog(
            sellerDisplayName = effectiveDisplayTitle,
            candidates = bundleEligibleListings,
            onDismiss = { showBundleDialog = false },
            onSendBundle = { anchor, msg, offerAmount ->
                showBundleDialog = false
                onSendBundleInquiry(anchor, msg, offerAmount)
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StorefrontHeroBanner(
    businessPage: BusinessPage?,
    isBusinessAccount: Boolean,
    effectiveVerified: Boolean,
    distanceLabel: String?,
    effectiveDisplayTitle: String,
    effectiveNeighborhood: String,
    effectiveLastSeen: Timestamp?,
    showLastSeen: Boolean = true
) {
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
                .background(Brush.verticalGradient(listOf(Color.Transparent, MediaScrimDeep), startY = 40f))
        )
        val bizLogo = businessPage?.logoUrl?.takeIf { it.isNotBlank() }
        if (bizLogo != null) {
            AsyncImage(
                model = MediaPickerUtils.decodeDisplayModel(bizLogo),
                contentDescription = "$effectiveDisplayTitle logo",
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
                            Icon(Icons.Filled.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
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
                if (businessPage?.establishedLabel?.isNotBlank() == true) {
                    Surface(
                        color = Color.White.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = businessPage.establishedLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (distanceLabel != null) {
                    DistancePill(distanceLabel = distanceLabel)
                }
            }
            Text(text = effectiveDisplayTitle, style = MaterialTheme.typography.headlineSmall, color = Color.White)
            val presence = remember(effectiveLastSeen, showLastSeen) {
                formatPresenceStatus(effectiveLastSeen, showLastSeen)
            }
            val heroSub = businessPage?.tagline?.takeIf { it.isNotBlank() }?.let {
                "$it · ${presence.label}"
            } ?: "$effectiveNeighborhood · ${presence.label}"
            Text(text = heroSub, style = MaterialTheme.typography.bodySmall, color = MediaTextMuted)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StorefrontCredibilityCard(
    businessPage: BusinessPage?,
    effectiveVerified: Boolean,
    verificationNote: String,
    effectiveLastSeen: Timestamp?,
    showLastSeen: Boolean,
    memberSinceLabel: String,
    completedHandoffsCount: Int,
    about: String,
    effectiveNeighborhood: String,
    distanceLabel: String?,
    effectiveDisplayTitle: String,
    activeDealsCount: Int,
    onOpenMaps: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var flyerError by remember { mutableStateOf<String?>(null) }
    var isRenderingFlyer by remember { mutableStateOf(false) }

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
                LastSeenLabel(timestamp = effectiveLastSeen, showLastSeen = showLastSeen)
            }
            Text(
                text = "$memberSinceLabel · $completedHandoffsCount completed ${if (completedHandoffsCount == 1) "handoff" else "handoffs"}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("storefront_trust_history_line")
            )
            Text(
                text = when {
                    effectiveVerified -> "Credibility: Verified ($verificationNote)"
                    businessPage != null -> "Credibility: Commercial seller — verify registration number and receipt at store pickup"
                    else -> "Credibility: Unverified profile — inspect items in person at safe public spots"
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (effectiveVerified) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
            )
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
                        imageVector = if (businessPage != null) Icons.Filled.Storefront else Icons.Filled.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = businessPage?.displayPickupAddress ?: effectiveNeighborhood,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                if (distanceLabel != null) {
                    DistancePill(distanceLabel = distanceLabel)
                }
                if (businessPage != null && businessPage.hoursText.isNotBlank()) {
                    val openStatus = remember(businessPage.hoursText) {
                        BusinessHoursHelper.computeOpenStatus(businessPage.hoursText)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                        Text(businessPage.hoursText, style = MaterialTheme.typography.labelMedium)
                        if (openStatus != null) {
                            val isOpen = openStatus == "Open now"
                            Surface(
                                color = if (isOpen) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.testTag("storefront_open_status_badge")
                            ) {
                                Text(
                                    text = openStatus,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isOpen) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
            if (businessPage != null && businessPage.hasRegistrationDetails) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("storefront_registration_card")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Business Registration & Transparency",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (businessPage.legalEntityType.isNotBlank() || businessPage.establishedLabel.isNotBlank()) {
                            Text(
                                text = listOfNotNull(
                                    businessPage.legalEntityType.takeIf { it.isNotBlank() },
                                    businessPage.establishedLabel.takeIf { it.isNotBlank() }
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (businessPage.registrationNumber.isNotBlank()) {
                            Text(
                                text = "Registration No.: ${businessPage.registrationNumber}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (businessPage.vatOrTaxId.isNotBlank()) {
                            Text(
                                text = "VAT / GST / Tax ID: ${businessPage.vatOrTaxId}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (businessPage.businessAddress.isNotBlank()) {
                            Text(
                                text = "Registered / Store Address: ${businessPage.businessAddress}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            if (businessPage != null && (businessPage.invoiceAvailable || businessPage.returnPolicy.isNotBlank())) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (businessPage.invoiceAvailable) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("storefront_invoice_badge")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.secondary)
                                Text(
                                    text = "GST / Tax Invoice Available",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    if (businessPage.returnPolicy.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("storefront_return_policy_badge")
                        ) {
                            Text(
                                text = "Policy: ${businessPage.returnPolicy}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
            if (businessPage != null && businessPage.websiteOrHandle.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.tertiary)
                    Text(businessPage.websiteOrHandle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
            if (businessPage != null && businessPage.serviceTags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    businessPage.serviceTags.forEach { tag ->
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(8.dp)) {
                            Text(tag, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = onOpenMaps) {
                    Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open in Google Maps")
                }
                if (businessPage != null) {
                    OutlinedButton(
                        enabled = !isRenderingFlyer,
                        onClick = {
                            if (isRenderingFlyer) return@OutlinedButton
                            isRenderingFlyer = true
                            scope.launch {
                                try {
                                    val slugPrefix = businessPage.seoSlug.ifBlank { "storefront_flyer" }
                                    val qrUrl = "https://localtrust.app/b/${businessPage.seoSlug.ifBlank { toSeoSlug(effectiveDisplayTitle) }}"
                                    val renderResult = withContext(Dispatchers.Default) {
                                        val doc = SvgStudioUtils.parseSvg(
                                            SvgStudioUtils.defaultTemplateSvg(
                                                title = effectiveDisplayTitle,
                                                subtitle = businessPage.tagline.ifBlank { effectiveNeighborhood },
                                                priceLabel = "$activeDealsCount Active Deals",
                                                locationLabel = effectiveNeighborhood
                                            )
                                        )
                                        SvgStudioUtils.renderFlyerWithQrToPngUri(
                                            context = context,
                                            parsedSvg = doc,
                                            qrUrl = qrUrl,
                                            fileNamePrefix = slugPrefix
                                        )
                                    }
                                    renderResult.onSuccess { uri ->
                                        flyerError = null
                                        SvgStudioUtils.shareFlyerPng(context, uri, effectiveDisplayTitle) { err ->
                                            flyerError = err
                                        }
                                    }.onFailure { err ->
                                        flyerError = err.localizedMessage ?: "Unable to share storefront flyer."
                                    }
                                } finally {
                                    isRenderingFlyer = false
                                }
                            }
                        },
                        modifier = Modifier.testTag("storefront_share_flyer_button")
                    ) {
                        if (isRenderingFlyer) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isRenderingFlyer) "Preparing..." else "Share Storefront Flyer")
                    }
                }
            }
            if (!flyerError.isNullOrBlank()) {
                Text(text = flyerError.orEmpty(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun StorefrontRatingsCard(
    metrics: StorefrontReviewMetrics,
    canReview: Boolean,
    isBusy: Boolean,
    sellerTrustState: AiTaskState<String>,
    onRequestAiTrust: () -> Unit,
    onOpenReviewDialog: () -> Unit
) {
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
                onClick = onRequestAiTrust,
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
                is AiTaskState.Error -> Text(sellerTrustState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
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
                            text = if (metrics.shownCount > 0) String.format(Locale.US, "%.1f", metrics.shownAvg) else "—",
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
                            Icon(Icons.Filled.Star, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (metrics.shownCount > 0) {
                                    "${metrics.shownCount} ${if (metrics.shownCount == 1) "review" else "reviews"}"
                                } else {
                                    "No reviews yet"
                                },
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        Text(
                            text = if (metrics.shownCount > 0) {
                                "${(metrics.positiveRatio * 100f).roundToInt()}% positive feedback"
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
                        onClick = onOpenReviewDialog,
                        enabled = !isBusy,
                        modifier = Modifier.testTag("open_review_dialog_button")
                    ) {
                        Icon(Icons.Filled.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Rate")
                    }
                }
            }

            if (metrics.shownCount > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.25f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(metrics.positiveRatio)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.secondary)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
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
                        Icon(Icons.Filled.ThumbUp, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                        Text("${metrics.shownPos} Positive", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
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
                        Icon(Icons.Filled.ThumbDown, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                        Text("${metrics.shownNeg} Negative", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StorefrontReviewDialog(
    targetOrder: EscrowOrder?,
    effectiveDisplayTitle: String,
    onDismiss: () -> Unit,
    onSubmit: (orderId: String, rating: Int, sentiment: ReviewSentiment, comment: String, reasonTag: String) -> Unit
) {
    if (targetOrder == null) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Verified Transaction Required") },
            text = {
                Text(
                    text = "To protect marketplace trust, profile reviews require a completed Safe-Meetup order with $effectiveDisplayTitle (where you confirmed pickup & completion). Each completed order supports one verified review.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = onDismiss) { Text("Got it") }
            }
        )
    } else {
        var rating by remember { mutableIntStateOf(5) }
        var sentiment by remember { mutableStateOf(ReviewSentiment.POSITIVE) }
        var selectedReasonTag by remember { mutableStateOf<ReviewReasonTag?>(null) }
        var comment by remember { mutableStateOf("") }
        var showError by remember { mutableStateOf(false) }
        val commentInvalid = comment.trim().length < 4
        val reasonMissing = sentiment == ReviewSentiment.NEGATIVE && selectedReasonTag == null

        AlertDialog(
            onDismissRequest = onDismiss,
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
                            leadingIcon = { Icon(Icons.Filled.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Positive") },
                            modifier = Modifier.testTag("review_positive_chip")
                        )
                        FilterChip(
                            selected = sentiment == ReviewSentiment.NEGATIVE,
                            onClick = { sentiment = ReviewSentiment.NEGATIVE },
                            leadingIcon = { Icon(Icons.Filled.ThumbDown, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Negative") },
                            modifier = Modifier.testTag("review_negative_chip")
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (sentiment == ReviewSentiment.NEGATIVE) {
                                "Reason tag (required for negative feedback)"
                            } else {
                                "Reason tag (optional)"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (showError && reasonMissing) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ReviewReasonTag.tagsFor(sentiment).forEach { tag ->
                                FilterChip(
                                    selected = selectedReasonTag == tag,
                                    onClick = {
                                        selectedReasonTag = if (selectedReasonTag == tag) null else tag
                                    },
                                    label = { Text(tag.label, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("review_reason_${tag.name.lowercase()}")
                                )
                            }
                        }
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
                        if (commentInvalid || reasonMissing) showError = true
                        else onSubmit(
                            targetOrder.id,
                            rating,
                            sentiment,
                            comment.trim(),
                            selectedReasonTag?.name.orEmpty()
                        )
                    },
                    modifier = Modifier.testTag("submit_review_button")
                ) {
                    Text("Submit Verified Review")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileReviewCard(
    review: ProfileReview,
    modifier: Modifier = Modifier,
    canPostReply: Boolean = false,
    isBusy: Boolean = false,
    onPostSellerReply: (String) -> Unit = {}
) {
    val isPositive = review.sentimentEnum == ReviewSentiment.POSITIVE
    val parsedReason = remember(review.reasonTag) { ReviewReasonTag.fromRaw(review.reasonTag) }
    var showReplyComposer by remember(review.id) { mutableStateOf(false) }
    var replyText by remember(review.id) { mutableStateOf("") }
    var replyError by remember(review.id) { mutableStateOf(false) }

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
                        color = if (isPositive) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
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
                        Icon(Icons.Filled.Star, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(14.dp))
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = review.reviewRoleEnum.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (parsedReason != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "Reason: ${parsedReason.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Text(text = review.comment, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)

            if (review.sellerReply.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Seller reply",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = review.sellerReply,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            } else if (canPostReply) {
                if (!showReplyComposer) {
                    TextButton(
                        onClick = { showReplyComposer = true },
                        modifier = Modifier.testTag("open_seller_reply_${review.id}")
                    ) {
                        Text("Post 1 Public Reply")
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = replyText,
                            onValueChange = { if (it.length <= 400) replyText = it },
                            label = { Text("Public seller reply (one-time)") },
                            placeholder = { Text("Clarify politely or share outcome...") },
                            isError = replyError && replyText.trim().length < 2,
                            supportingText = if (replyError && replyText.trim().length < 2) {
                                { Text("Enter at least 2 characters") }
                            } else null,
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("seller_reply_input_${review.id}")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val clean = replyText.trim()
                                    if (clean.length < 2) {
                                        replyError = true
                                    } else {
                                        showReplyComposer = false
                                        onPostSellerReply(clean)
                                    }
                                },
                                enabled = !isBusy,
                                modifier = Modifier.testTag("submit_seller_reply_${review.id}")
                            ) {
                                Text("Publish Reply")
                            }
                            TextButton(
                                onClick = {
                                    showReplyComposer = false
                                    replyError = false
                                }
                            ) {
                                Text("Cancel")
                            }
                        }
                    }
                }
            }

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

@Composable
private fun StorefrontBundleOfferDialog(
    sellerDisplayName: String,
    candidates: List<Listing>,
    onDismiss: () -> Unit,
    onSendBundle: (anchorListing: Listing, message: String, offerAmount: Double) -> Unit
) {
    val selectedIds = remember(candidates) {
        mutableStateListOf<String>().apply {
            candidates.take(2).forEach { add(it.id) }
        }
    }
    val selectedItems = candidates.filter { it.id in selectedIds }
    val firstItem = selectedItems.firstOrNull() ?: candidates.firstOrNull() ?: return
    val combinedTotal = selectedItems.sumOf { it.price.coerceAtLeast(0.0) }
    val offerCurrencyCode = MarketplaceRegions.inferCurrencyCode(
        listingCurrencyCode = firstItem.effectiveCurrencyCode,
        priceLabel = firstItem.formattedPrice,
        countryCode = firstItem.countryCode
    )
    val offerCurrencySymbol = MarketplaceRegions.currencySymbolFor(
        currencyCode = offerCurrencyCode,
        countryCode = firstItem.countryCode
    )
    var offerText by remember(selectedItems.size, combinedTotal) {
        mutableStateOf(
            if (combinedTotal > 0.0) formatEditablePrice(combinedTotal * 0.90) else ""
        )
    }
    var note by remember { mutableStateOf("I'd like to bundle these items for a single pickup.") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bundle 2–3 Items & Save") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Select 2–3 active items from $sellerDisplayName:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                candidates.take(10).forEach { item ->
                    val checked = item.id in selectedIds
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable {
                                if (checked) {
                                    selectedIds.remove(item.id)
                                } else if (selectedIds.size < 3) {
                                    selectedIds.add(item.id)
                                }
                            }
                            .padding(vertical = 2.dp)
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { want ->
                                if (!want) selectedIds.remove(item.id)
                                else if (selectedIds.size < 3 && item.id !in selectedIds) {
                                    selectedIds.add(item.id)
                                }
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(item.formattedPrice, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                val formattedCombined = MarketplaceRegions.formatCurrencyAmount(
                    amount = combinedTotal,
                    currencyCode = offerCurrencyCode,
                    countryCode = firstItem.countryCode
                )
                Text(
                    text = "${selectedItems.size} selected · Total $formattedCombined (10% bundle suggestion)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = offerText,
                    onValueChange = { offerText = sanitizeDecimalInput(it) },
                    label = { Text("Bundle Pickup Offer ($offerCurrencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("storefront_bundle_offer_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 240) note = it },
                    label = { Text("Pickup note") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val offer = offerText.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 } ?: (combinedTotal * 0.90)
                    val lines = selectedItems.joinToString("\n") { "• ${it.title} (${it.formattedPrice})" }
                    val message = buildString {
                        append("Storefront Bundle Pickup Offer (${selectedItems.size} items):\n")
                        append(lines)
                        if (note.isNotBlank()) {
                            append("\nNote: ${note.trim()}")
                        }
                    }.take(750)
                    onSendBundle(firstItem, message, offer)
                },
                enabled = selectedItems.size in 2..3 && (offerText.toDoubleOrNull()?.let { it.isFinite() && it > 0.0 } == true),
                modifier = Modifier.testTag("confirm_storefront_bundle_button")
            ) {
                Text("Send Bundle Offer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}


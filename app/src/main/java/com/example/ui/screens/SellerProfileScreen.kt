package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ai.MediaPickerUtils
import com.example.location.LocationHelper
import com.example.location.MapsLauncher
import com.example.model.AccountType
import com.example.model.BlockedUser
import com.example.model.BusinessPage
import com.example.model.CheckoutReceipt
import com.example.model.EscrowOrder
import com.example.model.EscrowStatus
import com.example.model.GuestSyncSummary
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.model.ListingStatus
import com.example.model.LocationPrivacyHelper
import com.example.model.MarketplaceRegions
import com.example.model.MonetizationPlan
import com.example.model.ProfileReview
import com.example.model.PromotionTier
import com.example.model.ReviewSentiment
import com.example.model.SafetyReport
import com.example.model.SavedListing
import com.example.model.SellerProfile
import com.example.model.VerificationMethodOption
import com.example.model.VerificationRequest
import com.example.model.toSeoSlug
import com.example.ui.components.BusinessBadge
import com.example.ui.components.LastSeenLabel
import com.example.ui.components.ListingCard
import com.example.ui.components.RatingBadge
import com.example.ui.components.RegionFormSelector
import com.example.ui.components.RegionSelection
import com.example.ui.components.SeoPreviewCard
import com.example.ui.components.VerificationBadge
import com.example.ui.state.UiState
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SellerStudioScreen(
    sellerProfile: SellerProfile?,
    businessPage: BusinessPage?,
    myListingsState: UiState<List<Listing>>,
    savedListingsState: UiState<List<SavedListing>>,
    currentUserId: String,
    isCloudSignedIn: Boolean,
    isSigningInToCloud: Boolean,
    cloudAuthError: String?,
    isBusy: Boolean,
    openBusinessEditorInitially: Boolean,
    onClearBusinessEditorTrigger: () -> Unit,
    onPostListingClick: () -> Unit,
    onListingClick: (Listing) -> Unit,
    onSavedListingClick: (String) -> Unit,
    onUpdateSellerProfile: (String, String, String, String, Double?, Double?, RegionSelection) -> Unit,
    onSaveBusinessPage: (String, String, String, ListingCategory, String, String, String, List<String>, Boolean, Double?, Double?, RegionSelection) -> Unit,
    onSelectPlan: (MonetizationPlan) -> Unit,
    onSeedStarterCatalog: () -> Unit,
    onSignInWithGoogleClick: () -> Unit,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier,
    profileReviewsState: UiState<List<ProfileReview>> = UiState.Success(emptyList()),
    verificationRequestsState: UiState<List<VerificationRequest>> = UiState.Success(emptyList()),
    checkoutReceiptsState: UiState<List<CheckoutReceipt>> = UiState.Success(emptyList()),
    escrowOrdersState: UiState<List<EscrowOrder>> = UiState.Success(emptyList()),
    blockedUsersState: UiState<List<BlockedUser>> = UiState.Success(emptyList()),
    onSubmitVerificationRequest: (VerificationMethodOption, String, String) -> Unit = { _, _, _ -> },
    onCheckoutPlan: (MonetizationPlan, String, String, String) -> Unit = { plan, _, _, _ -> onSelectPlan(plan) },
    onToggleListingStatus: (String, ListingStatus) -> Unit = { _, _ -> },
    onEditListing: (Listing) -> Unit = {},
    onPromoteListing: (Listing, PromotionTier, Boolean, String) -> Unit = { _, _, _, _ -> },
    onDeleteListing: (String) -> Unit = {},
    onAdvanceEscrow: (EscrowOrder, EscrowStatus) -> Unit = { _, _ -> },
    onUnblockUser: (String) -> Unit = {},
    isAdmin: Boolean = false,
    moderationReportsState: UiState<List<SafetyReport>> = UiState.Success(emptyList()),
    moderationVerificationRequestsState: UiState<List<VerificationRequest>> = UiState.Success(emptyList()),
    onReviewSafetyReport: (reportId: String, nextStatus: String, note: String) -> Unit = { _, _, _ -> },
    onReviewVerificationRequest: (request: VerificationRequest, approve: Boolean, note: String) -> Unit = { _, _, _ -> },
    guestSyncSummary: GuestSyncSummary = GuestSyncSummary(),
    onSyncGuestData: () -> Unit = {},
    onDropListingPrice: (Listing) -> Unit = {},
    onDuplicateListing: (Listing) -> Unit = {},
    onSaveBusinessPageFull: ((String, String, String, ListingCategory, String, String, String, List<String>, Boolean, Double?, Double?, RegionSelection, String, String) -> Unit)? = null,
    onDeleteAccountClick: () -> Unit = {}
) {
    val studioContext = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showBusinessEditorDialog by remember { mutableStateOf(false) }
    var showVerificationDialog by remember { mutableStateOf(false) }
    var showPrivacyNoticeDialog by remember { mutableStateOf(false) }
    var showDeleteAccountConfirm by remember { mutableStateOf(false) }
    var pendingPlanCheckout by remember { mutableStateOf<MonetizationPlan?>(null) }
    var pendingBoostListing by remember { mutableStateOf<Listing?>(null) }
    var pendingDeleteListing by remember { mutableStateOf<Listing?>(null) }
    var reviewFilter by remember { mutableStateOf<ReviewSentiment?>(null) }

    LaunchedEffect(openBusinessEditorInitially) {
        if (openBusinessEditorInitially) {
            selectedTab = 3
            showBusinessEditorDialog = true
            onClearBusinessEditorTrigger()
        }
    }

    val profile = sellerProfile ?: SellerProfile(userId = currentUserId, displayName = "Local Seller")
    val activeCountry = profile.countryCode.ifBlank { "DE" }
    val activeCurrency = profile.effectiveCurrencyCode
    val hasActiveBusiness = profile.accountTypeEnum == AccountType.BUSINESS && businessPage?.active == true
    val tabs = listOf("My Ads", "Saved", "Reviews", "Plans & Biz")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Seller Studio Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = profile.displayName.firstOrNull()?.uppercase() ?: "S",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val activeBiz = businessPage?.takeIf {
                                    profile.accountTypeEnum == AccountType.BUSINESS && it.active
                                }
                                Text(
                                    text = activeBiz?.businessName ?: profile.displayName,
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (activeBiz != null) {
                                    BusinessBadge()
                                }
                            }
                            Text(
                                text = "${profile.formattedLocation} · ${profile.planEnum.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row {
                        IconButton(
                            onClick = { showEditProfileDialog = true },
                            modifier = Modifier.testTag("edit_profile_button")
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit seller profile")
                        }
                        if (isCloudSignedIn) {
                            IconButton(
                                onClick = onSignOutClick,
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign out of cloud sync")
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Credibility, Rating & Last Seen Row
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { showVerificationDialog = true }
                            .testTag("studio_verification_badge")
                    ) {
                        VerificationBadge(verified = profile.verified, compact = false)
                    }
                    val studioReviews = (profileReviewsState as? UiState.Success)?.data.orEmpty()
                    val studioReviewCount = if (studioReviews.isNotEmpty()) studioReviews.size else profile.reviewCount
                    val studioRatingAvg = if (studioReviews.isNotEmpty()) studioReviews.map { it.rating }.average() else profile.ratingAverage
                    val studioPositive = if (studioReviews.isNotEmpty()) studioReviews.count { it.sentimentEnum == ReviewSentiment.POSITIVE } else profile.positiveCount
                    val studioNegative = if (studioReviews.isNotEmpty()) studioReviews.count { it.sentimentEnum == ReviewSentiment.NEGATIVE } else profile.negativeCount
                    RatingBadge(
                        ratingAverage = studioRatingAvg,
                        reviewCount = studioReviewCount,
                        positiveCount = studioPositive,
                        negativeCount = studioNegative,
                        compact = false
                    )
                    LastSeenLabel(
                        timestamp = profile.effectiveLastSeen,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Quick Stats Strip
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val activeCount = (myListingsState as? UiState.Success)?.data
                        ?.count { it.statusEnum == ListingStatus.ACTIVE } ?: 0
                    val savedCount = (savedListingsState as? UiState.Success)?.data?.size ?: 0
                    StatPill("Active Ads", activeCount.toString(), Modifier.weight(1f))
                    StatPill("Saved", savedCount.toString(), Modifier.weight(1f))
                    StatPill("Boost Credits", "${profile.promoCredits} cr", Modifier.weight(1f))
                }
            }
        }

        SecondaryScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            edgePadding = 12.dp
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title, style = MaterialTheme.typography.labelLarge) }
                )
            }
        }

        when (selectedTab) {
            0 -> {
                val myItems = (myListingsState as? UiState.Success)?.data.orEmpty()
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = onPostListingClick,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Post Ad")
                            }
                            OutlinedButton(
                                onClick = onSeedStarterCatalog,
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add 5 Samples")
                            }
                        }
                    }

                    if (myItems.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                            ) {
                                Text(
                                    text = "You haven't posted any listings yet. Tap Post Ad to create a classified or add sample listings to test boosts and messaging.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        }
                    } else {
                        items(myItems, key = { it.id }) { item ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ListingCard(
                                    listing = item,
                                    isSaved = false,
                                    isOwnListing = true,
                                    onClick = { onListingClick(item) },
                                    onToggleSave = {},
                                    sellerProfile = profile
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Status: ${item.statusEnum.label} · ${item.inquiriesCount} inquiries",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = item.promotionTierEnum.badgeText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (item.statusEnum != ListingStatus.SOLD) {
                                                val nextStatus = if (item.statusEnum == ListingStatus.ACTIVE) {
                                                    ListingStatus.PAUSED
                                                } else {
                                                    ListingStatus.ACTIVE
                                                }
                                                OutlinedButton(
                                                    onClick = { onToggleListingStatus(item.id, nextStatus) },
                                                    enabled = !isBusy,
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (item.statusEnum == ListingStatus.ACTIVE) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(if (item.statusEnum == ListingStatus.ACTIVE) "Pause" else "Resume", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = { onEditListing(item) },
                                                enabled = !isBusy,
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Edit", style = MaterialTheme.typography.labelSmall)
                                            }
                                            if (item.statusEnum == ListingStatus.ACTIVE || item.statusEnum == ListingStatus.RESERVED) {
                                                val isReserved = item.statusEnum == ListingStatus.RESERVED
                                                OutlinedButton(
                                                    onClick = {
                                                        onToggleListingStatus(
                                                            item.id,
                                                            if (isReserved) ListingStatus.ACTIVE else ListingStatus.RESERVED
                                                        )
                                                    },
                                                    enabled = !isBusy,
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                    modifier = Modifier.testTag("studio_reserve_button_${item.id}")
                                                ) {
                                                    Icon(Icons.Filled.Bookmark, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(if (isReserved) "Release" else "Reserve", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                            if (item.price > 0.0 && item.statusEnum != ListingStatus.SOLD) {
                                                OutlinedButton(
                                                    onClick = { onDropListingPrice(item) },
                                                    enabled = !isBusy,
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                    modifier = Modifier.testTag("studio_price_drop_button_${item.id}")
                                                ) {
                                                    Icon(Icons.AutoMirrored.Filled.TrendingDown, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Drop -10%", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = { onDuplicateListing(item) },
                                                enabled = !isBusy,
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                modifier = Modifier.testTag("studio_duplicate_button_${item.id}")
                                            ) {
                                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Duplicate", style = MaterialTheme.typography.labelSmall)
                                            }
                                            if (item.statusEnum != ListingStatus.SOLD) {
                                                OutlinedButton(
                                                    onClick = { pendingBoostListing = item },
                                                    enabled = !isBusy,
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                                ) {
                                                    Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Boost", style = MaterialTheme.typography.labelSmall)
                                                }
                                                OutlinedButton(
                                                    onClick = { onToggleListingStatus(item.id, ListingStatus.SOLD) },
                                                    enabled = !isBusy,
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                                ) {
                                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Mark Sold", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = { pendingDeleteListing = item },
                                                enabled = !isBusy,
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Delete", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                val savedItems = (savedListingsState as? UiState.Success)?.data.orEmpty()
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (savedItems.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                            ) {
                                Text(
                                    text = "Bookmark any listing on the Discover feed to keep track of items and services here.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        }
                    } else {
                        items(savedItems, key = { it.id }) { saved ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(18.dp),
                                onClick = { onSavedListingClick(saved.listingId) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(saved.title, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "${saved.sellerName} · ${saved.shortLocation}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = saved.formattedPrice,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                val myReviews = (profileReviewsState as? UiState.Success)?.data.orEmpty()
                val posCount = myReviews.count { it.sentimentEnum == ReviewSentiment.POSITIVE }
                val negCount = myReviews.count { it.sentimentEnum == ReviewSentiment.NEGATIVE }

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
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
                                    Column {
                                        Text("Profile Reputation & Credibility", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = if (profile.verified) {
                                                "Verified: ${profile.verificationMethod}"
                                            } else {
                                                "Not independently verified — submit an official review request"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OutlinedButton(onClick = { showVerificationDialog = true }) {
                                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (profile.verified) "Verified" else "Request Audit")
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
                                            modifier = Modifier.padding(12.dp)
                                        ) {
                                            Icon(Icons.Filled.ThumbUp, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = "$posCount Positive",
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
                                            modifier = Modifier.padding(12.dp)
                                        ) {
                                            Icon(Icons.Filled.ThumbDown, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = "$negCount Negative",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = reviewFilter == null,
                                onClick = { reviewFilter = null },
                                label = { Text("All (${myReviews.size})") }
                            )
                            FilterChip(
                                selected = reviewFilter == ReviewSentiment.POSITIVE,
                                onClick = {
                                    reviewFilter = if (reviewFilter == ReviewSentiment.POSITIVE) null else ReviewSentiment.POSITIVE
                                },
                                leadingIcon = { Icon(Icons.Filled.ThumbUp, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                label = { Text("Positive ($posCount)") }
                            )
                            FilterChip(
                                selected = reviewFilter == ReviewSentiment.NEGATIVE,
                                onClick = {
                                    reviewFilter = if (reviewFilter == ReviewSentiment.NEGATIVE) null else ReviewSentiment.NEGATIVE
                                },
                                leadingIcon = { Icon(Icons.Filled.ThumbDown, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                label = { Text("Negative ($negCount)") }
                            )
                        }
                    }

                    val filteredReviews = myReviews.filter { r ->
                        reviewFilter == null || r.sentimentEnum == reviewFilter
                    }

                    if (filteredReviews.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                            ) {
                                Text(
                                    text = if (myReviews.isEmpty()) {
                                        "No buyer or community reviews yet. Complete meetups and ask buyers to leave feedback on your profile."
                                    } else {
                                        "No reviews match the selected sentiment filter."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        }
                    } else {
                        items(filteredReviews, key = { it.id }) { review ->
                            ProfileReviewCard(review = review)
                        }
                    }
                }
            }

            3 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Server-Locked Independent Verification Card
                    item {
                        val requests = (verificationRequestsState as? UiState.Success)?.data.orEmpty()
                        val latestRequest = requests.firstOrNull()
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                        Text("Independent Verification", style = MaterialTheme.typography.titleMedium)
                                    }
                                    VerificationBadge(verified = profile.verified, compact = false)
                                }
                                Text(
                                    text = if (profile.verified) {
                                        "Independently approved (${profile.verificationMethod}). Verified status cannot be forged or toggled by sellers."
                                    } else {
                                        "Verification badges are server-locked and can only be granted after independent ID, Business Registry, or Local Partner audit."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (latestRequest != null) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "Latest Submission: ${latestRequest.status.replace('_', ' ')}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Method: ${latestRequest.requestedMethod} (${latestRequest.countryCode})",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { showVerificationDialog = true },
                                        enabled = !profile.verified,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("manage_verification_button")
                                    ) {
                                        Text(if (profile.verified) "Verified on File" else "Request Verification Audit")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            MapsLauncher.openLocationInGoogleMaps(
                                                context = studioContext,
                                                latitude = profile.latitude,
                                                longitude = profile.longitude,
                                                label = profile.formattedLocation
                                            )
                                        }
                                    ) {
                                        Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("My Map")
                                    }
                                }
                            }
                        }
                    }

                    // Business Page Studio Card
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Text("Business Profile & Company Page", style = MaterialTheme.typography.titleMedium)
                                }
                                if (businessPage != null) {
                                    Text(
                                        text = "${businessPage.businessName} · ${if (businessPage.active) "Public in Directory" else "Hidden"}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    SeoPreviewCard(
                                        slugPrefix = "b",
                                        slug = businessPage.seoSlug,
                                        title = businessPage.businessName,
                                        tags = businessPage.serviceTags
                                    )
                                } else {
                                    Text(
                                        text = "Upgrade from an individual seller profile to a dedicated company storefront with operating hours, GPS area, and SEO URL.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = { showBusinessEditorDialog = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("open_business_editor_button")
                                ) {
                                    Text(if (businessPage != null) "Edit Business Page" else "Create Business Page")
                                }
                            }
                        }
                    }

                    // Localized Monetization Plans & In-App Checkout
                    item {
                        val spotlightFee = PromotionTier.SPOTLIGHT.localizedOneTimePriceLabel(activeCurrency, activeCountry)
                        val featuredFee = PromotionTier.FEATURED_TOP.localizedOneTimePriceLabel(activeCurrency, activeCountry)
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Filled.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                        Text("Plans & Localized Checkout ($activeCurrency)", style = MaterialTheme.typography.titleMedium)
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = "${profile.promoCredits} cr",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Active Plan: ${profile.planEnum.label} · ${profile.promoCredits} Boost Credits. Pay-once boosts in $activeCurrency: $spotlightFee (Spotlight) / $featuredFee (Featured Top).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }

                                MonetizationPlan.entries.forEach { plan ->
                                    val isCurrent = profile.planEnum == plan
                                    val localizedMonthly = plan.localizedMonthlyLabel(activeCurrency, activeCountry)
                                    Surface(
                                        color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(14.dp),
                                        onClick = {
                                            if (!isCurrent && !isBusy) {
                                                if (plan.monthlyPriceUsd <= 0.0) {
                                                    onCheckoutPlan(plan, activeCurrency, activeCountry, "Free Tier")
                                                } else {
                                                    pendingPlanCheckout = plan
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(
                                                width = if (isCurrent) 1.5.dp else 1.dp,
                                                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(plan.label, style = MaterialTheme.typography.titleSmall)
                                                    if (isCurrent) {
                                                        Icon(Icons.Filled.Verified, contentDescription = "Active", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                                    }
                                                }
                                                Text(
                                                    text = plan.perks,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = localizedMonthly,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Safe-Meetup Orders Tracker
                    val escrowList = (escrowOrdersState as? UiState.Success)?.data.orEmpty()
                    if (escrowList.isNotEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                            ) {
                                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Filled.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                        Text("Safe-Meetup Orders (${escrowList.size})", style = MaterialTheme.typography.titleMedium)
                                    }
                                    escrowList.take(5).forEach { order ->
                                        val isBuyer = order.buyerId == currentUserId
                                        val isSeller = order.sellerId == currentUserId
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                                    Text(order.listingTitle, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                                    Text(order.formattedAmount, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                                }
                                                Text(
                                                    text = "${order.statusEnum.label} · Meetup: ${order.safeZoneName}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    if (order.safeZoneName.isNotBlank()) {
                                                        OutlinedButton(
                                                            onClick = {
                                                                MapsLauncher.openDirectionsInGoogleMaps(
                                                                    context = studioContext,
                                                                    latitude = null,
                                                                    longitude = null,
                                                                    destinationLabel = order.safeZoneName
                                                                )
                                                            },
                                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                                        ) {
                                                            Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(14.dp))
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text("Directions", style = MaterialTheme.typography.labelSmall)
                                                        }
                                                    }
                                                    if (order.statusEnum == EscrowStatus.ESCROW_HELD) {
                                                        OutlinedButton(
                                                            onClick = { onAdvanceEscrow(order, EscrowStatus.MEETUP_SCHEDULED) },
                                                            enabled = !isBusy
                                                        ) {
                                                            Text("Schedule Meetup", style = MaterialTheme.typography.labelSmall)
                                                        }
                                                    }
                                                    if (isSeller && (order.statusEnum == EscrowStatus.ESCROW_HELD || order.statusEnum == EscrowStatus.MEETUP_SCHEDULED)) {
                                                        Button(
                                                            onClick = { onAdvanceEscrow(order, EscrowStatus.DELIVERED_CONFIRMED) },
                                                            enabled = !isBusy
                                                        ) {
                                                            Text("Mark Handed Over", style = MaterialTheme.typography.labelSmall)
                                                        }
                                                    }
                                                    if (isBuyer && order.statusEnum == EscrowStatus.DELIVERED_CONFIRMED) {
                                                        Button(
                                                            onClick = { onAdvanceEscrow(order, EscrowStatus.RELEASED) },
                                                            enabled = !isBusy
                                                        ) {
                                                            Text("Confirm Pickup & Complete", style = MaterialTheme.typography.labelSmall)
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

                    // Billing Verification Requests & Receipts History
                    val receipts = (checkoutReceiptsState as? UiState.Success)?.data.orEmpty()
                    if (receipts.isNotEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                            ) {
                                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text("Billing Verification Requests (${receipts.size})", style = MaterialTheme.typography.titleMedium)
                                    }
                                    receipts.take(5).forEach { r ->
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(r.itemLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                                Text(
                                                    "${r.paymentMethodLabel} · ${r.status.replace('_', ' ')}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(r.formattedTotal, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Authorized Moderator Queue (Visible strictly for server-verified admins)
                    if (isAdmin) {
                        item {
                            val modReports = (moderationReportsState as? UiState.Success)?.data.orEmpty()
                                .filter { it.status == "SUBMITTED" || it.status == "UNDER_REVIEW" }
                            val modVerifs = (moderationVerificationRequestsState as? UiState.Success)?.data.orEmpty()
                                .filter { it.status == "PENDING_REVIEW" }
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.5.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(20.dp))
                                    .testTag("admin_moderation_queue_card")
                            ) {
                                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                        Text(
                                            text = "Moderator Queue (${modReports.size} reports · ${modVerifs.size} verifications)",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                    if (modReports.isEmpty() && modVerifs.isEmpty()) {
                                        Text(
                                            text = "All pending safety reports and verification audits have been reviewed.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    modVerifs.take(4).forEach { req ->
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(
                                                    text = "Verification: ${req.requestedMethod} (${req.countryCode})",
                                                    style = MaterialTheme.typography.titleSmall
                                                )
                                                Text(
                                                    text = "User: ${req.userId.take(14)} · Note: ${req.submittedNote.ifBlank { "No note" }}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Button(
                                                        onClick = { onReviewVerificationRequest(req, true, "Approved by moderator") },
                                                        enabled = !isBusy
                                                    ) {
                                                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("Approve", style = MaterialTheme.typography.labelSmall)
                                                    }
                                                    OutlinedButton(
                                                        onClick = { onReviewVerificationRequest(req, false, "Rejected — insufficient documentation") },
                                                        enabled = !isBusy
                                                    ) {
                                                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("Reject", style = MaterialTheme.typography.labelSmall)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    modReports.take(4).forEach { report ->
                                        Surface(
                                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(
                                                    text = "Report (${report.targetType}): ${report.targetLabel}",
                                                    style = MaterialTheme.typography.titleSmall
                                                )
                                                Text(
                                                    text = "Reason: ${report.reason} · ${report.details.ifBlank { "No details" }}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Button(
                                                        onClick = { onReviewSafetyReport(report.id, "RESOLVED", "Reviewed & actioned by moderator") },
                                                        enabled = !isBusy
                                                    ) {
                                                        Text("Resolve", style = MaterialTheme.typography.labelSmall)
                                                    }
                                                    OutlinedButton(
                                                        onClick = { onReviewSafetyReport(report.id, "DISMISSED", "No policy violation found") },
                                                        enabled = !isBusy
                                                    ) {
                                                        Text("Dismiss", style = MaterialTheme.typography.labelSmall)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Blocked Users Management
                    val blockedList = (blockedUsersState as? UiState.Success)?.data.orEmpty()
                    if (blockedList.isNotEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                            ) {
                                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Filled.Block, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                        Text("Blocked Accounts (${blockedList.size})", style = MaterialTheme.typography.titleMedium)
                                    }
                                    blockedList.forEach { blocked ->
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(blocked.blockedName, style = MaterialTheme.typography.bodyMedium)
                                                if (blocked.reason.isNotBlank()) {
                                                    Text(blocked.reason, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                            TextButton(onClick = { onUnblockUser(blocked.blockedUserId) }, enabled = !isBusy) {
                                                Text("Unblock")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Optional Cloud Sync Card
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isCloudSignedIn) Icons.Filled.CloudDone else Icons.Filled.CloudQueue,
                                        contentDescription = null,
                                        tint = if (isCloudSignedIn) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = if (isCloudSignedIn) "Cloud Sync Connected" else "Cloud Sync (Optional)",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Text(
                                    text = if (isCloudSignedIn) {
                                        "Your listings, reviews, messages, and Business Page are synced with your Google account."
                                    } else {
                                        "No sign-in is required to post ads, search, rate profiles, or message locally. Sign in with Google only if you want multi-device cloud sync."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                cloudAuthError?.let { err ->
                                    Text(
                                        text = err,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                if (isCloudSignedIn && guestSyncSummary.hasPendingData) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "Local Guest Data Found (${guestSyncSummary.totalPendingItems} item(s))",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Import your offline listings, saved bookmarks, and profile edits into your Google cloud account.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Button(
                                                onClick = onSyncGuestData,
                                                enabled = !isBusy,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("sync_guest_data_button")
                                            ) {
                                                Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Sync Guest Data to Cloud")
                                            }
                                        }
                                    }
                                }
                                if (isCloudSignedIn) {
                                    OutlinedButton(
                                        onClick = onSignOutClick,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Switch to Local Mode (Sign Out)")
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { if (!isSigningInToCloud) onSignInWithGoogleClick() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("optional_google_sign_in_button")
                                    ) {
                                        if (isSigningInToCloud) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Connecting...")
                                        } else {
                                            Text("Sign in with Google (Optional)")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Privacy, AI & Account Controls Card
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Shield,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Privacy, AI & Account Controls",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Text(
                                    text = "Public listings round GPS coordinates to ~1.1 km, Gemini AI only processes content you submit, and you can delete your profile and ads at any time.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = { showPrivacyNoticeDialog = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("privacy_notice_button")
                                ) {
                                    Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Privacy & AI Notice")
                                }
                                OutlinedButton(
                                    onClick = { showDeleteAccountConfirm = true },
                                    enabled = !isBusy,
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("delete_account_button")
                                ) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        if (isCloudSignedIn) "Delete Account & Data" else "Clear Local Profile & Ads"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showVerificationDialog) {
        var selectedOption by remember(showVerificationDialog) { mutableStateOf(VerificationMethodOption.ID_DOCUMENT) }
        var submissionNote by remember(showVerificationDialog) { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showVerificationDialog = false },
            title = { Text("Request Independent Verification") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Self-verification is disabled to protect buyers. Submit a verification audit request; a badge is only granted after independent server-side review.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("Verification Method", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VerificationMethodOption.entries.forEach { method ->
                            FilterChip(
                                selected = selectedOption == method,
                                onClick = { selectedOption = method },
                                label = { Text(method.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Text(
                        text = selectedOption.description,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    OutlinedTextField(
                        value = submissionNote,
                        onValueChange = { if (it.length <= 240) submissionNote = it },
                        label = { Text("Business Registry / Reference Note") },
                        placeholder = { Text("e.g. HRB 123456 Berlin or storefront details") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showVerificationDialog = false
                        onSubmitVerificationRequest(selectedOption, submissionNote, activeCountry)
                    },
                    modifier = Modifier.testTag("submit_verification_request_button")
                ) {
                    Text("Submit for Review")
                }
            },
            dismissButton = {
                TextButton(onClick = { showVerificationDialog = false }) { Text("Cancel") }
            }
        )
    }

    pendingPlanCheckout?.let { plan ->
        val paymentMethods = listOf("Google Pay", "Credit / Debit Card", "SEPA / Local Bank")
        var selectedPaymentMethod by remember(plan) { mutableStateOf(paymentMethods.first()) }
        val localFee = plan.localizedMonthlyLabel(activeCurrency, activeCountry)
        AlertDialog(
            onDismissRequest = { pendingPlanCheckout = null },
            title = { Text("Request Plan Upgrade") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${plan.label} · $localFee ($activeCurrency)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${plan.perks}. Status: Pending Payment Verification — no live card charge occurs in-app; entitlements activate after billing confirmation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("Preferred Payment Method", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        paymentMethods.forEach { method ->
                            FilterChip(
                                selected = selectedPaymentMethod == method,
                                onClick = { selectedPaymentMethod = method },
                                label = { Text(method, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingPlanCheckout = null
                        onCheckoutPlan(plan, activeCurrency, activeCountry, selectedPaymentMethod)
                    },
                    modifier = Modifier.testTag("confirm_plan_checkout_button")
                ) {
                    Icon(Icons.Filled.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Request Plan ($localFee)")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingPlanCheckout = null }) { Text("Cancel") }
            }
        )
    }

    pendingBoostListing?.let { target ->
        val itemCurrency = target.effectiveCurrencyCode
        val itemCountry = target.countryCode.ifBlank { activeCountry }
        AlertDialog(
            onDismissRequest = { pendingBoostListing = null },
            title = { Text("Boost \"${target.title}\"") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Available credits: ${profile.promoCredits} cr · Local currency: $itemCurrency",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    listOf(PromotionTier.SPOTLIGHT, PromotionTier.FEATURED_TOP).forEach { tier ->
                        val hasCredits = profile.promoCredits >= tier.creditCost
                        val fee = tier.localizedOneTimePriceLabel(itemCurrency, itemCountry)
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(tier.label, style = MaterialTheme.typography.titleSmall)
                                Text(tier.localizedSummary(itemCurrency, itemCountry), style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            pendingBoostListing = null
                                            onPromoteListing(target, tier, false, "Plan Credits")
                                        },
                                        enabled = hasCredits,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Use ${tier.creditCost} cr")
                                    }
                                    Button(
                                        onClick = {
                                            pendingBoostListing = null
                                            onPromoteListing(target, tier, true, "Google Pay · LocalTrust Checkout")
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(fee)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { pendingBoostListing = null }) { Text("Close") }
            }
        )
    }

    pendingDeleteListing?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteListing = null },
            title = { Text("Delete Listing?") },
            text = { Text("Remove \"${target.title}\" permanently from LocalTrust?") },
            confirmButton = {
                Button(onClick = {
                    pendingDeleteListing = null
                    onDeleteListing(target.id)
                }) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteListing = null }) { Text("Cancel") }
            }
        )
    }

    if (showEditProfileDialog) {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()

        var displayName by remember(showEditProfileDialog) { mutableStateOf(profile.displayName) }
        var bio by remember(showEditProfileDialog) { mutableStateOf(profile.bio) }
        var profRegion by remember(showEditProfileDialog) {
            mutableStateOf(
                RegionSelection.fromFields(
                    countryCode = profile.countryCode,
                    countryName = profile.countryName,
                    state = profile.state,
                    city = profile.city,
                    locality = profile.locality,
                    fallbackLocationName = profile.neighborhood
                )
            )
        }
        var neighborhood by remember(showEditProfileDialog) { mutableStateOf(profile.neighborhood) }
        var responseRate by remember(showEditProfileDialog) { mutableStateOf(profile.responseRate) }
        var profLat by remember(showEditProfileDialog) { mutableStateOf(profile.latitude) }
        var profLon by remember(showEditProfileDialog) { mutableStateOf(profile.longitude) }
        var locatingProfileGps by remember { mutableStateOf(false) }
        var gpsProfileHint by remember { mutableStateOf<String?>(null) }
        var showProfileErrors by remember { mutableStateOf(false) }

        fun captureProfileGps() {
            if (locatingProfileGps) return
            scope.launch {
                locatingProfileGps = true
                gpsProfileHint = null
                try {
                    val res = LocationHelper.fetchCurrentLocation(context)
                    res.onSuccess { loc ->
                        profLat = loc.latitude
                        profLon = loc.longitude
                        if (loc.neighborhoodLabel.isNotBlank()) {
                            neighborhood = loc.neighborhoodLabel
                        }
                        val gpsCountry = MarketplaceRegions.findCountry(loc.countryCode)
                        if (gpsCountry != null || !loc.cityName.isNullOrBlank() || !loc.stateName.isNullOrBlank()) {
                            profRegion = RegionSelection.fromFields(
                                countryCode = loc.countryCode ?: profRegion.countryCode,
                                countryName = gpsCountry?.name ?: profRegion.countryName,
                                state = loc.stateName ?: profRegion.state,
                                city = loc.cityName ?: profRegion.city,
                                locality = loc.localityName ?: profRegion.locality,
                                fallbackLocationName = loc.neighborhoodLabel.ifBlank { neighborhood },
                                fallbackCountryCode = profRegion.countryCode
                            )
                        }
                        gpsProfileHint = if (loc.neighborhoodLabel.isNotBlank()) {
                            "Area locked: ${loc.neighborhoodLabel}"
                        } else {
                            LocationHelper.formatApproximateCoordsHint(loc.latitude, loc.longitude)
                        }
                    }.onFailure { err ->
                        gpsProfileHint = err.localizedMessage ?: "Unable to read GPS"
                    }
                } finally {
                    locatingProfileGps = false
                }
            }
        }

        val profileGpsLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestMultiplePermissions()
        ) { perms ->
            if (perms.values.any { it } || LocationHelper.hasLocationPermission(context)) {
                captureProfileGps()
            } else {
                gpsProfileHint = "Location permission denied"
            }
        }

        val nameInvalid = displayName.trim().length < 2
        val hoodInvalid = neighborhood.trim().isEmpty()

        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = { Text("Edit Seller Profile") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .heightIn(max = 440.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { if (it.length <= 60) displayName = it },
                        label = { Text("Display Name") },
                        isError = showProfileErrors && nameInvalid,
                        supportingText = if (showProfileErrors && nameInvalid) {
                            { Text("Enter at least 2 characters") }
                        } else null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    RegionFormSelector(
                        selection = profRegion,
                        onSelectionChange = { next ->
                            profRegion = next
                            if (next.locationName.isNotBlank()) {
                                neighborhood = next.locationName
                            }
                        }
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = neighborhood,
                            onValueChange = { if (it.length <= 80) neighborhood = it },
                            label = { Text("Locality / Neighborhood") },
                            isError = showProfileErrors && hoodInvalid,
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                if (LocationHelper.hasLocationPermission(context)) {
                                    captureProfileGps()
                                } else {
                                    profileGpsLauncher.launch(LocationHelper.LOCATION_PERMISSIONS)
                                }
                            },
                            enabled = !locatingProfileGps,
                            modifier = Modifier.testTag("profile_use_gps_button")
                        ) {
                            Icon(Icons.Filled.MyLocation, contentDescription = "Use GPS", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (locatingProfileGps) "..." else "GPS")
                        }
                    }
                    if (gpsProfileHint != null || (profLat != null && profLon != null)) {
                        val publicLat = LocationPrivacyHelper.roundCoordinate(profLat)
                        val publicLon = LocationPrivacyHelper.roundCoordinate(profLon)
                        Text(
                            text = gpsProfileHint ?: "Public area rounded to ~1.1 km (${String.format(Locale.US, "%.2f", publicLat)}, ${String.format(Locale.US, "%.2f", publicLon)}); exact GPS kept private",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { if (it.length <= 300) bio = it },
                        label = { Text("Seller Bio") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = responseRate,
                        onValueChange = { if (it.length <= 50) responseRate = it },
                        label = { Text("Response Speed") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = if (hasActiveBusiness) {
                            "Business Profile is currently active via your Business Page."
                        } else {
                            "Want a company storefront? Create a Business Page under Plans & Biz."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (nameInvalid || hoodInvalid) {
                            showProfileErrors = true
                        } else {
                            showEditProfileDialog = false
                            onUpdateSellerProfile(displayName, bio, neighborhood, responseRate, profLat, profLon, profRegion)
                        }
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showBusinessEditorDialog) {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()

        var bizName by remember(showBusinessEditorDialog) { mutableStateOf(businessPage?.businessName ?: "") }
        var tagline by remember(showBusinessEditorDialog) { mutableStateOf(businessPage?.tagline ?: "") }
        var desc by remember(showBusinessEditorDialog) { mutableStateOf(businessPage?.description ?: "") }
        var catFocus by remember(showBusinessEditorDialog) {
            mutableStateOf(businessPage?.categoryEnum ?: ListingCategory.SERVICES)
        }
        var bizRegion by remember(showBusinessEditorDialog) {
            mutableStateOf(
                RegionSelection.fromFields(
                    countryCode = businessPage?.countryCode?.ifBlank { profile.countryCode } ?: profile.countryCode,
                    countryName = businessPage?.countryName?.ifBlank { profile.countryName } ?: profile.countryName,
                    state = businessPage?.state?.ifBlank { profile.state } ?: profile.state,
                    city = businessPage?.city?.ifBlank { profile.city } ?: profile.city,
                    locality = businessPage?.locality?.ifBlank { profile.locality } ?: profile.locality,
                    fallbackLocationName = businessPage?.neighborhood ?: profile.neighborhood
                )
            )
        }
        var bizNeighborhood by remember(showBusinessEditorDialog) {
            mutableStateOf(businessPage?.neighborhood ?: profile.neighborhood)
        }
        var bizLat by remember(showBusinessEditorDialog) {
            mutableStateOf(businessPage?.latitude ?: profile.latitude)
        }
        var bizLon by remember(showBusinessEditorDialog) {
            mutableStateOf(businessPage?.longitude ?: profile.longitude)
        }
        var locatingBizGps by remember { mutableStateOf(false) }
        var bizGpsHint by remember { mutableStateOf<String?>(null) }

        fun captureBizGps() {
            if (locatingBizGps) return
            scope.launch {
                locatingBizGps = true
                bizGpsHint = null
                try {
                    val res = LocationHelper.fetchCurrentLocation(context)
                    res.onSuccess { loc ->
                        bizLat = loc.latitude
                        bizLon = loc.longitude
                        if (loc.neighborhoodLabel.isNotBlank()) {
                            bizNeighborhood = loc.neighborhoodLabel
                        }
                        val gpsCountry = MarketplaceRegions.findCountry(loc.countryCode)
                        if (gpsCountry != null || !loc.cityName.isNullOrBlank() || !loc.stateName.isNullOrBlank()) {
                            bizRegion = RegionSelection.fromFields(
                                countryCode = loc.countryCode ?: bizRegion.countryCode,
                                countryName = gpsCountry?.name ?: bizRegion.countryName,
                                state = loc.stateName ?: bizRegion.state,
                                city = loc.cityName ?: bizRegion.city,
                                locality = loc.localityName ?: bizRegion.locality,
                                fallbackLocationName = loc.neighborhoodLabel.ifBlank { bizNeighborhood },
                                fallbackCountryCode = bizRegion.countryCode
                            )
                        }
                        bizGpsHint = if (loc.neighborhoodLabel.isNotBlank()) {
                            "Area locked: ${loc.neighborhoodLabel}"
                        } else {
                            LocationHelper.formatApproximateCoordsHint(loc.latitude, loc.longitude)
                        }
                    }.onFailure { err ->
                        bizGpsHint = err.localizedMessage ?: "Unable to read GPS"
                    }
                } finally {
                    locatingBizGps = false
                }
            }
        }

        val bizGpsLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestMultiplePermissions()
        ) { perms ->
            if (perms.values.any { it } || LocationHelper.hasLocationPermission(context)) {
                captureBizGps()
            } else {
                bizGpsHint = "Location permission denied"
            }
        }

        var hours by remember(showBusinessEditorDialog) {
            mutableStateOf(businessPage?.hoursText ?: "Mon–Sat · 9am – 6pm")
        }
        var handle by remember(showBusinessEditorDialog) {
            mutableStateOf(businessPage?.websiteOrHandle ?: "")
        }
        var tagsInput by remember(showBusinessEditorDialog) {
            mutableStateOf(businessPage?.serviceTags?.joinToString(", ") ?: "local-pro, fast-quote")
        }
        var isActive by remember(showBusinessEditorDialog) { mutableStateOf(businessPage?.active ?: true) }
        var bannerUrl by remember(showBusinessEditorDialog) { mutableStateOf(businessPage?.bannerUrl ?: "") }
        var logoUrl by remember(showBusinessEditorDialog) { mutableStateOf(businessPage?.logoUrl ?: "") }
        var bizMediaError by remember { mutableStateOf<String?>(null) }
        var showBizErrors by remember { mutableStateOf(false) }

        val bannerPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    MediaPickerUtils.encodeCompressedPhotoDataUri(context, uri)
                        .onSuccess {
                            bannerUrl = it
                            bizMediaError = null
                        }
                        .onFailure { bizMediaError = it.localizedMessage ?: "Unable to load banner photo" }
                }
            }
        }
        val logoPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    MediaPickerUtils.encodeCoverThumbnailDataUri(context, uri)
                        .onSuccess {
                            logoUrl = it
                            bizMediaError = null
                        }
                        .onFailure { bizMediaError = it.localizedMessage ?: "Unable to load logo photo" }
                }
            }
        }

        val bizNameInvalid = bizName.trim().length < 2
        val bizHoodInvalid = bizNeighborhood.trim().isEmpty()

        AlertDialog(
            onDismissRequest = { showBusinessEditorDialog = false },
            title = { Text(if (businessPage != null) "Edit Business Page" else "Launch Business Page") },
            text = {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.heightIn(max = 420.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = bizName,
                            onValueChange = { if (it.length <= 80) bizName = it },
                            label = { Text("Company / Studio Name") },
                            isError = showBizErrors && bizNameInvalid,
                            supportingText = if (showBizErrors && bizNameInvalid) {
                                { Text("Enter at least 2 characters") }
                            } else null,
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("biz_name_input")
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = tagline,
                            onValueChange = { tagline = it },
                            label = { Text("Short Tagline") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = desc,
                            onValueChange = { desc = it },
                            label = { Text("About Your Business") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ListingCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = catFocus == cat,
                                    onClick = { catFocus = cat },
                                    label = { Text(cat.shortLabel) }
                                )
                            }
                        }
                    }
                    item {
                        RegionFormSelector(
                            selection = bizRegion,
                            onSelectionChange = { next ->
                                bizRegion = next
                                if (next.locationName.isNotBlank()) {
                                    bizNeighborhood = next.locationName
                                }
                            }
                        )
                    }
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = bizNeighborhood,
                                onValueChange = { bizNeighborhood = it },
                                label = { Text("Service Area / Locality") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = {
                                    if (LocationHelper.hasLocationPermission(context)) {
                                        captureBizGps()
                                    } else {
                                        bizGpsLauncher.launch(LocationHelper.LOCATION_PERMISSIONS)
                                    }
                                },
                                enabled = !locatingBizGps
                            ) {
                                Icon(Icons.Filled.MyLocation, contentDescription = "Use GPS", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (locatingBizGps) "..." else "GPS")
                            }
                        }
                        if (bizGpsHint != null || (bizLat != null && bizLon != null)) {
                            Spacer(modifier = Modifier.height(4.dp))
                            val publicBizLat = LocationPrivacyHelper.roundCoordinate(bizLat)
                            val publicBizLon = LocationPrivacyHelper.roundCoordinate(bizLon)
                            Text(
                                text = bizGpsHint ?: "Public service pin rounded to ~1.1 km (${String.format(Locale.US, "%.2f", publicBizLat)}, ${String.format(Locale.US, "%.2f", publicBizLon)}); exact GPS kept private",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = hours,
                            onValueChange = { hours = it },
                            label = { Text("Operating Hours") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = handle,
                            onValueChange = { handle = it },
                            label = { Text("Website or Social Handle") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = tagsInput,
                            onValueChange = { tagsInput = it },
                            label = { Text("Specialty Tags (comma-separated)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Show in Business Directory", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = isActive, onCheckedChange = { isActive = it })
                        }
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Storefront Branding (Banner & Logo)", style = MaterialTheme.typography.labelMedium)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        bannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("biz_pick_banner_button")
                                ) {
                                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (bannerUrl.isBlank()) "Banner" else "Change Banner", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = {
                                        logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("biz_pick_logo_button")
                                ) {
                                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (logoUrl.isBlank()) "Logo" else "Change Logo", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            if (bannerUrl.isNotBlank() || logoUrl.isNotBlank()) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (logoUrl.isNotBlank()) {
                                        Box(modifier = Modifier.size(44.dp)) {
                                            AsyncImage(
                                                model = MediaPickerUtils.decodeDisplayModel(logoUrl),
                                                contentDescription = "Business logo preview",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(CircleShape)
                                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                            )
                                        }
                                    }
                                    if (bannerUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = MediaPickerUtils.decodeDisplayModel(bannerUrl),
                                            contentDescription = "Business banner preview",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            bannerUrl = ""
                                            logoUrl = ""
                                        }
                                    ) {
                                        Text("Clear", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            if (!bizMediaError.isNullOrBlank()) {
                                Text(
                                    text = bizMediaError.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                    item {
                        Text(
                            text = "SEO Link: https://localtrust.app/b/${toSeoSlug(bizName.ifBlank { "my-studio" })}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (bizNameInvalid || bizHoodInvalid) {
                            showBizErrors = true
                        } else {
                            val tags = tagsInput.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(8)
                            showBusinessEditorDialog = false
                            if (onSaveBusinessPageFull != null) {
                                onSaveBusinessPageFull(
                                    bizName,
                                    tagline,
                                    desc,
                                    catFocus,
                                    bizNeighborhood,
                                    hours,
                                    handle,
                                    tags,
                                    isActive,
                                    bizLat,
                                    bizLon,
                                    bizRegion,
                                    bannerUrl,
                                    logoUrl
                                )
                            } else {
                                onSaveBusinessPage(
                                    bizName,
                                    tagline,
                                    desc,
                                    catFocus,
                                    bizNeighborhood,
                                    hours,
                                    handle,
                                    tags,
                                    isActive,
                                    bizLat,
                                    bizLon,
                                    bizRegion
                                )
                            }
                        }
                    },
                    modifier = Modifier.testTag("save_business_page_button")
                ) {
                    Text("Publish")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBusinessEditorDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showPrivacyNoticeDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyNoticeDialog = false },
            title = { Text("Privacy & AI Disclosure") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "• Location Privacy: Public listings, seller profiles, and business storefronts round GPS coordinates to ~1.1 km (2 decimal places). Any exact GPS coordinates are stored only in your private user record.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "• Gemini AI Features: When you use AI Auto-Fill, AI Assistant, Flyer Studio, or Voice/Chat Translation, only the prompt, photo, PDF, or audio clip you submit is sent to Google Gemini via Firebase AI Logic. Do not submit sensitive ID documents, bank numbers, or passwords.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "• Local vs Cloud Storage: Guest mode stores data on your device in Room. Signing in with Google syncs your profile, ads, and messages to Cloud Firestore.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "• Account Deletion: Deleting your account removes your seller profile, business page, active listings, media, saved bookmarks, blocked list, private GPS record, and checkout requests. Completed meetup order records and safety reports are retained for counterparty integrity.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showPrivacyNoticeDialog = false },
                    modifier = Modifier.testTag("close_privacy_notice_button")
                ) {
                    Text("Got it")
                }
            }
        )
    }

    if (showDeleteAccountConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountConfirm = false },
            title = {
                Text(if (isCloudSignedIn) "Delete LocalTrust Account?" else "Clear Local Data?")
            },
            text = {
                Text(
                    text = if (isCloudSignedIn) {
                        "This permanently deletes your Google-linked LocalTrust profile, business page, listings, saved items, private location record, and checkout requests. Google may ask you to confirm your sign-in before deletion."
                    } else {
                        "This permanently deletes your local guest profile, business page, ads, saved items, and checkout requests stored on this device."
                    },
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAccountConfirm = false
                        onDeleteAccountClick()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_account_button")
                ) {
                    Text(if (isCloudSignedIn) "Delete Account" else "Clear Data")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StatPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

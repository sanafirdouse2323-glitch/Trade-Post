package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SwapHoriz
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
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ai.MediaPickerUtils
import com.example.model.AccountType
import com.example.model.ComplianceJurisdiction
import com.example.model.EuPolicySection
import com.example.model.RegionalComplianceRegistry
import com.example.model.BoostGuaranteePolicy
import com.example.model.CategoryAttributeRegistry
import com.example.model.EscrowOrder
import com.example.model.EscrowStatus
import com.example.model.ExchangeMode
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.model.ListingComment
import com.example.model.ListingStatus
import com.example.model.MarketplaceCategories
import com.example.model.MarketplaceRegions
import com.example.model.MonetizationPlan
import com.example.model.PromotionTier
import com.example.model.ReportReason
import com.example.model.ScamSafetyDetector
import com.example.model.SellerProfile
import com.example.model.formatAccountAge
import com.example.model.formatEditablePrice
import com.example.model.formatMemberSince
import com.example.model.sanitizeDecimalInput
import com.example.ui.components.BusinessBadge
import com.example.ui.components.BuyerProtectionBadge
import com.example.ui.components.CategoryBadge
import com.example.ui.components.CrossBorderWarningBanner
import com.example.ui.components.DistancePill
import com.example.ui.components.LastSeenLabel
import com.example.ui.components.PromotionBadge
import com.example.ui.components.RatingBadge
import com.example.ui.components.SafeZonePill
import com.example.ui.components.VerificationBadge
import com.example.ui.state.UiState
import com.example.util.QrCodeImage
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ListingDetailScreen(
    listing: Listing,
    isSaved: Boolean,
    isOwnListing: Boolean,
    availablePromoCredits: Long,
    isBusy: Boolean,
    onBack: () -> Unit,
    onToggleSave: () -> Unit,
    onViewSeller: (sellerId: String, businessId: String?) -> Unit,
    onSendInquiry: (message: String, offerAmount: Double?) -> Unit,
    onEditListing: () -> Unit,
    onPromoteListing: (PromotionTier, Boolean) -> Unit,
    onMarkSold: () -> Unit,
    onDeleteListing: () -> Unit,
    sellerProfile: SellerProfile? = null,
    activePlan: MonetizationPlan = MonetizationPlan.FREE,
    distanceLabel: String? = null,
    existingConversationId: String? = null,
    onOpenExistingChat: (String) -> Unit = {},
    isCloudSignedIn: Boolean = false,
    isSigningInToCloud: Boolean = false,
    onSignInWithGoogleClick: () -> Unit = {},
    currentUserId: String = "",
    otherSellerListings: List<Listing> = emptyList(),
    relatedListings: List<Listing> = emptyList(),
    commentsState: UiState<List<ListingComment>> = UiState.Success(emptyList()),
    escrowOrder: EscrowOrder? = null,
    onSelectCategoryJump: (ListingCategory?) -> Unit = {},
    onSearchJump: (String) -> Unit = {},
    onListingClick: (Listing) -> Unit = {},
    onPostComment: (text: String, kind: String, rating: Int?) -> Unit = { _, _, _ -> },
    onSubmitReport: (reason: ReportReason, details: String) -> Unit = { _, _ -> },
    onBlockSeller: (reason: String) -> Unit = {},
    onRequestEscrow: (safeZoneName: String) -> Unit = {},
    onAdvanceEscrow: (order: EscrowOrder, nextStatus: EscrowStatus) -> Unit = { _, _ -> },
    galleryPhotos: List<String> = emptyList(),
    onAskAiValuation: () -> Unit = {},
    onAskAiMeetup: () -> Unit = {},
    onAdvanceEscrowWithDetails: ((order: EscrowOrder, nextStatus: EscrowStatus, enteredPin: String?, disputeReason: String) -> Unit)? = null,
    onSendInquiryWithPhoto: ((message: String, offerAmount: Double?, photoUrl: String) -> Unit)? = null,
    onDuplicateListing: (() -> Unit)? = null,
    onSellOneUnit: (() -> Unit)? = null,
    onClaimBoostGuarantee: (() -> Unit)? = null,
    onSpecChipClick: ((key: String, value: String) -> Unit)? = null,
    onGarageSaleTagClick: ((String) -> Unit)? = null,
    onOpenEuCompliance: (EuPolicySection) -> Unit = {},
    businessPage: com.example.model.BusinessPage? = null,
    isFollowingSeller: Boolean = false,
    onToggleFollowSeller: (() -> Unit)? = null,
    onSendMeetupCheckIn: ((order: EscrowOrder, message: String) -> Unit)? = null,
    onRenewListing: (() -> Unit)? = null,
    sellerReviews: List<com.example.model.ProfileReview> = emptyList(),
    onCategoryPathJump: ((l1: String, l2: String?, l3: String?, l4: String?) -> Unit)? = null
) {
    var showInquiryDialog by remember { mutableStateOf(false) }
    var includeOfferInitially by remember { mutableStateOf(false) }
    var showBundleDialog by remember { mutableStateOf(false) }
    var showPromoteDialog by remember { mutableStateOf(false) }
    var pendingOneTimeTier by remember { mutableStateOf<PromotionTier?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showEnlargedQrDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showBlockDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listingStatus = listing.effectiveStatusEnum()
    val bundleCandidates = remember(otherSellerListings) {
        otherSellerListings.filter {
            it.effectiveStatusEnum() == ListingStatus.ACTIVE && it.categoryEnum != ListingCategory.SERVICES
        }
    }
    val canShowBundle = !isOwnListing &&
        listing.categoryEnum != ListingCategory.SERVICES &&
        listingStatus == ListingStatus.ACTIVE &&
        bundleCandidates.isNotEmpty()
    val effectiveVerified = sellerProfile?.verified ?: listing.sellerVerified
    val effectiveRatingSummary = remember(
        sellerProfile?.ratingAverage,
        sellerProfile?.reviewCount,
        sellerProfile?.positiveCount,
        sellerProfile?.negativeCount,
        listing.sellerRating,
        listing.sellerReviewCount,
        sellerReviews
    ) {
        com.example.model.computeEffectiveRatingSummary(
            storedRating = sellerProfile?.ratingAverage ?: listing.sellerRating,
            storedReviewCount = sellerProfile?.reviewCount ?: listing.sellerReviewCount,
            storedPositiveCount = sellerProfile?.positiveCount ?: 0,
            storedNegativeCount = sellerProfile?.negativeCount ?: 0,
            liveReviews = sellerReviews
        )
    }
    val effectiveRating = effectiveRatingSummary.ratingAverage
    val effectiveReviewCount = effectiveRatingSummary.reviewCount
    val effectivePositive = effectiveRatingSummary.positiveCount
    val effectiveNegative = effectiveRatingSummary.negativeCount
    val effectiveLastSeen = sellerProfile?.effectiveLastSeen ?: listing.sellerLastSeenAt ?: listing.updatedAt
    val isBusinessSeller = listing.sellerAccountTypeEnum == AccountType.BUSINESS || businessPage != null
    val memberSinceLabel = formatMemberSince(sellerProfile?.createdAt ?: listing.createdAt)
    val accountAgeLabel = formatAccountAge(sellerProfile?.createdAt ?: listing.createdAt)
    val scamWarnings = remember(listing.title, listing.description) {
        ScamSafetyDetector.detectWarnings("${listing.title}\n${listing.description}")
    }
    val recommendedSafeZones = remember(listing.countryCode, listing.city, listing.locationName, listing.latitude, listing.longitude) {
        MarketplaceRegions.safeMeetupZonesFor(
            countryCode = listing.countryCode,
            cityName = listing.city,
            fallbackNeighborhood = listing.locationName,
            fallbackLat = listing.latitude,
            fallbackLon = listing.longitude
        )
    }
    val defaultSafeZone = listing.safeZoneName.ifBlank {
        recommendedSafeZones.firstOrNull()?.name ?: listing.formattedLocation
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(listing.categoryEnum.label, style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val shareUrl = "https://localtrust.app/l/${listing.seoSlug.ifBlank { listing.id }}"
                            val shareText = "${listing.title} · ${listing.formattedPrice} (${listing.formattedLocation})\n$shareUrl"
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, listing.title)
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            runCatching {
                                val chooser = Intent.createChooser(intent, "Share Listing").apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(chooser)
                            }.onFailure {
                                Toast.makeText(
                                    context,
                                    "No sharing app is available on this device.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        modifier = Modifier.testTag("share_listing_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share listing"
                        )
                    }
                    if (!isOwnListing) {
                        IconButton(
                            onClick = onToggleSave,
                            modifier = Modifier.testTag("detail_favourite_button")
                        ) {
                            Icon(
                                imageVector = if (isSaved) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = if (isSaved) "Remove from saved" else "Save listing",
                                tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isOwnListing) {
                        if (listingStatus == ListingStatus.RESERVED) {
                            Text(
                                "Reserved — editing, price changes and promotion are unavailable until the reservation is resolved.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                        } else if (listingStatus == ListingStatus.EXPIRED) {
                            OutlinedButton(
                                onClick = onEditListing,
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Edit")
                            }
                            if (onRenewListing != null) {
                                Button(
                                    onClick = onRenewListing,
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .testTag("detail_relist_button")
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Relist (30d)")
                                }
                            } else {
                                Text(
                                    "Expired — edit to relist.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else if (listingStatus != ListingStatus.SOLD) {
                            OutlinedButton(
                                onClick = { showPromoteDialog = true },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .weight(1.1f)
                                    .testTag("promote_listing_button")
                            ) {
                                Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (listing.promoted) "Upgrade Boost" else "Boost")
                            }
                            OutlinedButton(
                                onClick = onEditListing,
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Edit")
                            }
                            Button(
                                onClick = onMarkSold,
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Sold")
                            }
                        } else {
                            Button(
                                onClick = { showDeleteConfirm = true },
                                enabled = !isBusy,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Remove Sold Listing")
                            }
                        }
                    } else if (listingStatus == ListingStatus.RESERVED) {
                        if (existingConversationId != null) {
                            Button(
                                onClick = { onOpenExistingChat(existingConversationId) },
                                enabled = !isBusy,
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Open Existing Chat")
                            }
                        } else {
                            Text(
                                "Reserved — this listing is not accepting new offers or inquiries.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                            )
                        }
                    } else if (listingStatus != ListingStatus.ACTIVE) {
                        if (existingConversationId != null) {
                            Button(
                                onClick = { onOpenExistingChat(existingConversationId) },
                                enabled = !isBusy,
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Open Existing Chat")
                            }
                        } else {
                            Text(
                                "${listingStatus.label} — this listing is not accepting new offers or inquiries.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                            )
                        }
                    } else if (listing.categoryEnum == ListingCategory.SERVICES) {
                        if (existingConversationId != null) {
                            OutlinedButton(
                                onClick = { onOpenExistingChat(existingConversationId) },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("message_seller_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Chat")
                            }
                        }
                        Button(
                            onClick = {
                                includeOfferInitially = false
                                showInquiryDialog = true
                            },
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .testTag("request_quote_button")
                        ) {
                            Icon(Icons.Filled.RequestQuote, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Request Quote")
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                includeOfferInitially = true
                                showInquiryDialog = true
                            },
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("make_offer_button")
                        ) {
                            Icon(Icons.Filled.LocalOffer, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Make Offer")
                        }
                        Button(
                            onClick = {
                                if (existingConversationId != null) {
                                    onOpenExistingChat(existingConversationId)
                                } else {
                                    includeOfferInitially = false
                                    showInquiryDialog = true
                                }
                            },
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .testTag("message_seller_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (existingConversationId != null) "Open Chat" else "Message Seller")
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Product Photo Gallery with HorizontalPager & Fullscreen Zoom
            ListingPhotoGalleryCard(
                listing = listing,
                galleryPhotos = galleryPhotos,
                onRequestPhotosInChat = {
                    if (existingConversationId != null) {
                        onOpenExistingChat(existingConversationId)
                    } else if (!isOwnListing && listingStatus == ListingStatus.ACTIVE) {
                        includeOfferInitially = false
                        showInquiryDialog = true
                    }
                }
            )

            // Scam alert banner (if risky patterns in description)
            ScamWarningBanner(warnings = scamWarnings)

            // Cross-border buyer notice (STRICTLY hidden from the listing's own seller)
            if (!isOwnListing) {
                val crossBorder = remember(listing, businessPage) {
                    listing.assessCrossBorder(businessPage)
                }
                if (crossBorder.shouldWarnBuyer) {
                    CrossBorderWarningBanner(
                        assessment = crossBorder,
                        modifier = Modifier.testTag("detail_cross_border_banner")
                    )
                }
            }

            // 3. Title, Localized Price, Favourite Button & Description
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CategoryBadge(
                            category = listing.categoryEnum,
                            compact = false,
                            labelOverride = listing.categorySelection.level1.takeIf { it.isNotBlank() }
                        )
                        PromotionBadge(listing.promotionTierEnum, listing.premiumPaymentModeEnum)
                        if (listing.buyerProtectionEnabled) {
                            BuyerProtectionBadge(compact = false)
                        }
                        if (listing.safeZoneName.isNotBlank()) {
                            SafeZonePill(zoneName = listing.safeZoneName, compact = false)
                        }
                        if (distanceLabel != null) {
                            DistancePill(distanceLabel = distanceLabel)
                        }
                        if (listing.effectiveCondition.isNotBlank()) {
                            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(50)) {
                                Text(
                                    text = listing.effectiveCondition,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (listing.visualAiCheckNote.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.testTag("detail_visual_ai_note_pill")
                            ) {
                                Text(
                                    text = listing.visualAiCheckNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (listing.hasCarryabilityBadge) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.testTag("detail_carryability_pill")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LocalShipping,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    val dimSuffix = listing.estimatedDimensions.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
                                    Text(
                                        text = "${listing.carryabilityEnum.shortLabel}$dimSuffix",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (listing.effectiveAvailableCount > 1) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.testTag("detail_stock_pill")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Inventory2,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "${listing.effectiveAvailableCount} in stock",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        if (listing.hasGarageSale) {
                            val saleModifier = if (onGarageSaleTagClick != null) {
                                Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { onGarageSaleTagClick(listing.garageSaleTag) }
                            } else {
                                Modifier
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(50),
                                modifier = saleModifier.testTag("detail_garage_sale_pill")
                            ) {
                                val windowSuffix = listing.garageSaleWindow.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
                                Text(
                                    text = "${listing.garageSaleTag}$windowSuffix",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (listing.isWantedPost) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.testTag("detail_wanted_pill")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Campaign,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "WANTED / ISO",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        val detailExchangeMode = listing.exchangeModeEnum
                        if (detailExchangeMode == ExchangeMode.SWAP || detailExchangeMode == ExchangeMode.LOAN) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.testTag("detail_exchange_mode_pill")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SwapHoriz,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (detailExchangeMode == ExchangeMode.SWAP) "Swap / Trade" else "Short-Term Loan",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        if (listing.campusTag.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.testTag("detail_campus_pill")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.School,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = listing.campusTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (listing.pickupByLabel.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.testTag("detail_pickup_by_pill")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Pick up by ${listing.pickupByLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (listingStatus != ListingStatus.ACTIVE) {
                            Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(50)) {
                                Text(
                                    text = listingStatus.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (!listing.categorySelection.isEmpty) {
                        com.example.ui.components.CategoryBreadcrumbTrail(
                            selection = listing.categorySelection,
                            countryCode = listing.countryCode,
                            onSegmentClick = { l1, l2, l3, l4 ->
                                if (onCategoryPathJump != null) {
                                    onCategoryPathJump(l1, l2, l3, l4)
                                } else {
                                    onSelectCategoryJump(listing.categoryEnum)
                                }
                            }
                        )
                    }

                    Text(
                        text = listing.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = listing.formattedPrice,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                if (listing.hasPriceDrop && listing.previousPrice != null) {
                                    Text(
                                        text = MarketplaceRegions.formatCurrencyAmount(
                                            amount = listing.previousPrice,
                                            currencyCode = listing.effectiveCurrencyCode,
                                            countryCode = listing.countryCode
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        textDecoration = TextDecoration.LineThrough,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.testTag("detail_price_drop_badge")
                                    ) {
                                        Text(
                                            text = "PRICE DROP -${listing.priceDropPercent}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                                Text(
                                    text = "${listing.formattedLocation} · Posted ${listing.formattedPostedDate}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isOwnListing) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("seller_inquiry_insight")
                                ) {
                                    val inquiryText = "${listing.verifiedInquiryCount} neighbor ${if (listing.verifiedInquiryCount == 1L) "inquiry" else "inquiries"}"
                                    val hintText = if (listing.verifiedInquiryCount == 0L) {
                                        "$inquiryText · Tip: Add brighter photos or drop price 10% to boost interest"
                                    } else {
                                        "$inquiryText received so far"
                                    }
                                    Text(
                                        text = hintText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = listing.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Own-Listing Inventory, Template & Result-Backed Boost Guarantee Controls
            if (isOwnListing) {
                if (onSellOneUnit != null || onDuplicateListing != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                            .testTag("detail_inventory_controls_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Inventory & Template Actions",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (listingStatus == ListingStatus.SOLD) {
                                    "Status: Sold · Duplicate this item to relist quickly."
                                } else {
                                    "Available stock: ${listing.effectiveAvailableCount} unit(s)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (listingStatus == ListingStatus.ACTIVE && listing.effectiveAvailableCount > 1 && onSellOneUnit != null) {
                                    OutlinedButton(
                                        onClick = onSellOneUnit,
                                        enabled = !isBusy,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("detail_sell_one_button")
                                    ) {
                                        Icon(Icons.Filled.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("-1 Sold (${listing.effectiveAvailableCount} left)")
                                    }
                                }
                                if (onDuplicateListing != null) {
                                    OutlinedButton(
                                        onClick = onDuplicateListing,
                                        enabled = !isBusy,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("detail_duplicate_listing_button")
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Duplicate as Template")
                                    }
                                }
                            }
                        }
                    }
                }

                if (listing.boostGuaranteeCredits > 0L) {
                    val refundEligible = BoostGuaranteePolicy.isEligibleForRefund(listing)
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                            .testTag("detail_boost_guarantee_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Inquiry Guarantee Credits (${listing.boostGuaranteeCredits} cr)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = when {
                                    listing.boostGuaranteeRefunded ->
                                        "+1 promo credit has already been refunded toward your next post."
                                    refundEligible ->
                                        "7-day guarantee window ended with 0 verified inquiries. Claim your +1 promo credit refund now."
                                    listing.verifiedInquiryCount > 0L ->
                                        "Guarantee fulfilled: ${listing.verifiedInquiryCount} verified neighbor ${if (listing.verifiedInquiryCount == 1L) "inquiry" else "inquiries"} received."
                                    else ->
                                        "Protected for ${BoostGuaranteePolicy.GUARANTEE_WINDOW_DAYS} days: if you receive 0 verified inquiries, +1 promo credit automatically refunds toward your next post."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            if (refundEligible && onClaimBoostGuarantee != null) {
                                Button(
                                    onClick = onClaimBoostGuarantee,
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("detail_claim_guarantee_button")
                                ) {
                                    Text("Claim +1 Refund Credit")
                                }
                            }
                        }
                    }
                }
            }

            // Buyer Multi-Item Bundle & Save Banner
            if (canShowBundle) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                        .testTag("detail_bundle_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (listing.hasGarageSale) {
                                    "${listing.garageSaleTag} · Bundle & Save"
                                } else {
                                    "Bundle 2–3 Items from ${listing.sellerName}"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "${bundleCandidates.size} other active item(s) available from this seller. Combine into a single discounted pickup offer.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Button(
                            onClick = { showBundleDialog = true },
                            enabled = !isBusy,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("open_bundle_offer_button")
                        ) {
                            Icon(Icons.Filled.LocalOffer, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Bundle 2–3 Items & Save")
                        }
                    }
                }
            }

            // Category-Specific Custom Attributes & AI-Extracted Specs Grid
            if (listing.displayAttributes.isNotEmpty()) {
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
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            val localizedSectionTitle = MarketplaceCategories.displayNameForLevel1(
                                listing.categorySelection.level1,
                                listing.countryCode.takeIf { it.isNotBlank() }
                            ).ifBlank { listing.categoryEnum.shortLabel }
                            Text(
                                text = "$localizedSectionTitle Specifications",
                                style = MaterialTheme.typography.titleMedium
                            )
                            if (onSpecChipClick != null) {
                                Text(
                                    text = "Tap any spec chip to filter Discover",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listing.displayAttributes.forEach { (key, value) ->
                                val label = CategoryAttributeRegistry.fieldLabelFor(
                                    key = key,
                                    selection = listing.categorySelection,
                                    listingCategory = listing.categoryEnum,
                                    countryCode = listing.countryCode
                                )
                                val chipModifier = if (onSpecChipClick != null) {
                                    Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSpecChipClick(key, value) }
                                } else {
                                    Modifier
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = chipModifier.testTag("detail_spec_chip_$key")
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                        Text(
                                            text = label.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = value,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Seller Name, Profile, Registration Info & Honest Verification Notice
            Surface(
                onClick = { onViewSeller(listing.sellerId, listing.businessId) },
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                    .testTag("view_seller_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            if (listing.sellerAccountTypeEnum == AccountType.BUSINESS) {
                                Icon(
                                    Icons.Filled.Storefront,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            } else {
                                Text(
                                    text = listing.sellerName.firstOrNull()?.uppercase() ?: "S",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = listing.sellerName,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "$memberSinceLabel ($accountAgeLabel) · ${sellerProfile?.responseRate ?: "Active member"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (listing.sellerAccountTypeEnum == AccountType.BUSINESS) {
                                    BusinessBadge()
                                }
                                VerificationBadge(verified = effectiveVerified, compact = true)
                                RatingBadge(
                                    ratingAverage = effectiveRating,
                                    reviewCount = effectiveReviewCount,
                                    positiveCount = effectivePositive,
                                    negativeCount = effectiveNegative,
                                    compact = false
                                )
                            }
                        }
                    }

                    Text(
                        text = when {
                            effectiveVerified -> "Verification: ${sellerProfile?.verificationMethod?.ifBlank { "Independent Trust Check" } ?: "Independent Trust Check"}"
                            isBusinessSeller -> "Verification: Commercial seller — verify registration number and receipt at store pickup"
                            else -> "Verification: Not independently verified — meet at a public Safe Zone and inspect before paying"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (effectiveVerified) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        LastSeenLabel(
                            timestamp = effectiveLastSeen,
                            showLastSeen = sellerProfile?.showLastSeen ?: listing.sellerShowLastSeen
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!isOwnListing && onToggleFollowSeller != null) {
                                FilterChip(
                                    selected = isFollowingSeller,
                                    onClick = onToggleFollowSeller,
                                    label = {
                                        Text(
                                            text = if (isFollowingSeller) "Following" else "Follow",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    modifier = Modifier.testTag("detail_follow_seller_button")
                                )
                            }
                            Text(
                                text = if (listing.sellerAccountTypeEnum == AccountType.BUSINESS) {
                                    "Visit Business Page ->"
                                } else {
                                    "View Seller Profile ->"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // 5. Buyer Protection & Escrow Status
            EscrowProtectionCard(
                listing = listing,
                escrowOrder = escrowOrder,
                currentUserId = currentUserId,
                isOwnListing = isOwnListing,
                defaultSafeZone = defaultSafeZone,
                isBusy = isBusy,
                onRequestEscrow = onRequestEscrow,
                onAdvanceEscrow = onAdvanceEscrow,
                onAdvanceEscrowWithDetails = onAdvanceEscrowWithDetails,
                onSendMeetupCheckIn = onSendMeetupCheckIn
            )

            // 6. Seller Location, Safe-Exchange Zone or Store Address & Google Maps Directions
            ListingLocationAndSafeZoneCard(
                listing = listing,
                recommendedZones = recommendedSafeZones,
                businessPage = businessPage
            )

            if (listing.categoryEnum == ListingCategory.HOUSING) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("housing_deposit_safety_notice")
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Student Sublet & Deposit Safety",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = "Never pay a holding deposit, key fee, or wire transfer before touring the room in person.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            // 7. Scannable Listing QR Code
            ListingQrCodeCard(
                listing = listing,
                onEnlargeQr = { showEnlargedQrDialog = true }
            )

            // 9. Comments, Q&A & Product Reviews
            val canLeaveVerifiedReview = escrowOrder?.statusEnum == EscrowStatus.RELEASED &&
                escrowOrder.buyerId == currentUserId &&
                !isOwnListing
            ListingCommentsSection(
                commentsState = commentsState,
                isBusy = isBusy,
                canLeaveVerifiedReview = canLeaveVerifiedReview,
                onPostComment = onPostComment
            )

            // 10. Other Listings from Same Seller
            HorizontalListingsShowcaseRow(
                title = "More from ${listing.sellerName}",
                listings = otherSellerListings,
                onListingClick = onListingClick
            )

            // 11. Related Listings
            HorizontalListingsShowcaseRow(
                title = "Related ${listing.categoryEnum.label}",
                listings = relatedListings,
                onListingClick = onListingClick
            )

            // 12. Safety Guidance, Report Listing & Block Seller
            val listingJurisdiction = remember(listing.countryCode) {
                ComplianceJurisdiction.fromCountryCode(listing.countryCode)
            }
            val listingBundle = remember(listingJurisdiction) {
                RegionalComplianceRegistry.bundleFor(listingJurisdiction)
            }
            SafetyAndReportCard(
                isOwnListing = isOwnListing,
                sellerName = listing.sellerName,
                onOpenReportDialog = { showReportDialog = true },
                onOpenBlockDialog = { showBlockDialog = true },
                onOpenEuCompliance = { onOpenEuCompliance(EuPolicySection.CONSUMER_DAC7_GPSR) },
                regionalConsumerHint = listingBundle.shortConsumerHint,
                regionalLinkLabel = "${listingJurisdiction.flagEmoji} ${listingJurisdiction.shortLabel} Consumer Rights, Cookies & Reporting",
                isBusinessSeller = isBusinessSeller
            )

            if (isOwnListing) {
                TextButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Delete Listing", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (showEnlargedQrDialog) {
        val qrUrl = "https://localtrust.app/l/${listing.seoSlug.ifBlank { listing.id }}"
        AlertDialog(
            onDismissRequest = { showEnlargedQrDialog = false },
            title = { Text("Scan Listing QR Code") },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    QrCodeImage(
                        content = qrUrl,
                        modifier = Modifier
                            .size(220.dp)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    )
                    Text(
                        text = "${listing.title} · ${listing.formattedPrice}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = qrUrl,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showEnlargedQrDialog = false }) { Text("Done") }
            }
        )
    }

    if (showReportDialog) {
        var selectedReason by remember { mutableStateOf(ReportReason.SCAM_PHISHING) }
        var details by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("Report Listing") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Help keep LocalTrust safe. Choose what seems suspicious about \"${listing.title}\":",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ReportReason.entries.forEach { reason ->
                            FilterChip(
                                selected = selectedReason == reason,
                                onClick = { selectedReason = reason },
                                label = { Text(reason.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = details,
                        onValueChange = { if (it.length <= 350) details = it },
                        label = { Text("Additional details (optional)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showReportDialog = false
                        onSubmitReport(selectedReason, details)
                    },
                    modifier = Modifier.testTag("confirm_report_listing_button")
                ) {
                    Text("Submit Report")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showBlockDialog) {
        var blockReason by remember { mutableStateOf("Suspicious activity or unwanted contact") }
        AlertDialog(
            onDismissRequest = { showBlockDialog = false },
            title = { Text("Block ${listing.sellerName}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Blocking hides all listings and business storefronts from ${listing.sellerName}. You can unblock later in Seller Studio.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = blockReason,
                        onValueChange = { if (it.length <= 180) blockReason = it },
                        label = { Text("Reason (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBlockDialog = false
                        onBlockSeller(blockReason)
                    },
                    modifier = Modifier.testTag("confirm_block_seller_button")
                ) {
                    Text("Block Seller")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBlockDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showInquiryDialog) {
        val isServiceQuote = listing.categoryEnum == ListingCategory.SERVICES && !includeOfferInitially
        val offerCurrencyCode = MarketplaceRegions.inferCurrencyCode(
            listingCurrencyCode = listing.effectiveCurrencyCode,
            priceLabel = listing.formattedPrice,
            countryCode = listing.countryCode
        )
        val offerCurrencySymbol = MarketplaceRegions.currencySymbolFor(
            currencyCode = offerCurrencyCode,
            countryCode = listing.countryCode
        )
        var msg by remember(includeOfferInitially, isServiceQuote) {
            mutableStateOf(
                when {
                    isServiceQuote -> ""
                    includeOfferInitially -> "Hi! Would you consider an offer on \"${listing.title}\"?"
                    else -> "Hi! Is \"${listing.title}\" still available?"
                }
            )
        }
        var preferredDate by remember(isServiceQuote) { mutableStateOf("") }
        var quotePhotoDataUri by remember(isServiceQuote) { mutableStateOf("") }
        var quotePhotoError by remember(isServiceQuote) { mutableStateOf<String?>(null) }
        var offerText by remember(includeOfferInitially) {
            mutableStateOf(
                if (includeOfferInitially && listing.price > 0) formatEditablePrice(listing.price * 0.9) else ""
            )
        }
        var showInquiryError by remember { mutableStateOf(false) }

        val quotePhotoLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    MediaPickerUtils.encodeCompressedPhotoDataUri(
                        context = context,
                        uri = uri,
                        isCoverThumbnail = true
                    ).onSuccess { encoded ->
                        quotePhotoDataUri = encoded
                        quotePhotoError = null
                    }.onFailure { err ->
                        quotePhotoError = err.localizedMessage ?: "Could not load selected photo."
                    }
                }
            }
        }

        AlertDialog(
            onDismissRequest = { showInquiryDialog = false },
            title = {
                Text(
                    when {
                        isServiceQuote -> "Request a Service Quote"
                        includeOfferInitially -> "Send an Offer"
                        else -> "Message ${listing.sellerName}"
                    }
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "${listing.title} · ${listing.formattedPrice}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = listing.formattedLocation,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        color = if (isCloudSignedIn) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = if (isCloudSignedIn) Icons.Filled.CloudDone else Icons.Filled.CloudQueue,
                                contentDescription = null,
                                tint = if (isCloudSignedIn) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isCloudSignedIn) {
                                    "Live Firebase Firestore chat active"
                                } else {
                                    "Local preview · Sign in for live chat"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.weight(1f)
                            )
                            if (!isCloudSignedIn) {
                                TextButton(
                                    onClick = onSignInWithGoogleClick,
                                    enabled = !isSigningInToCloud
                                ) {
                                    if (isSigningInToCloud) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                    } else {
                                        Text("Sign in", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }

                    if (isServiceQuote) {
                        OutlinedTextField(
                            value = msg,
                            onValueChange = {
                                if (it.length <= 420) {
                                    msg = it
                                    if (it.isNotBlank()) showInquiryError = false
                                }
                            },
                            label = { Text("Describe Your Job") },
                            placeholder = { Text("Scope, room/item details, materials needed...") },
                            isError = showInquiryError && msg.isBlank(),
                            supportingText = if (showInquiryError && msg.isBlank()) {
                                { Text("Describe your job to request an itemized quote") }
                            } else null,
                            minLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quote_job_description_input")
                        )

                        OutlinedTextField(
                            value = preferredDate,
                            onValueChange = { if (it.length <= 80) preferredDate = it },
                            label = { Text("Preferred Date / Time Window") },
                            placeholder = { Text("e.g. Sat morning, Oct 18 afternoon") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quote_preferred_date_input")
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf("This Weekend", "Weekday Morning", "Flexible").forEach { slot ->
                                SuggestionChip(
                                    onClick = { preferredDate = slot },
                                    label = { Text(slot, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    quotePhotoLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("quote_attach_photo_button")
                            ) {
                                Icon(Icons.Filled.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (quotePhotoDataUri.isBlank()) "Attach Photo" else "Change Photo")
                            }
                            if (quotePhotoDataUri.isNotBlank()) {
                                IconButton(
                                    onClick = { quotePhotoDataUri = "" },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove job photo")
                                }
                            }
                        }

                        if (quotePhotoDataUri.isNotBlank()) {
                            AsyncImage(
                                model = MediaPickerUtils.decodeDisplayModel(quotePhotoDataUri),
                                contentDescription = "Attached job photo preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                                    .testTag("quote_photo_preview")
                            )
                        }
                        quotePhotoError?.let { err ->
                            Text(err, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                        }
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                "Is this still available?",
                                "Can we meet today?",
                                "Best price for pickup?"
                            ).forEach { template ->
                                SuggestionChip(
                                    onClick = {
                                        msg = template
                                        showInquiryError = false
                                    },
                                    label = { Text(template, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = msg,
                            onValueChange = {
                                if (it.length <= 500) {
                                    msg = it
                                    if (it.isNotBlank()) showInquiryError = false
                                }
                            },
                            label = { Text("Message") },
                            isError = showInquiryError && msg.isBlank(),
                            supportingText = if (showInquiryError && msg.isBlank()) {
                                { Text("Enter a message to send") }
                            } else null,
                            minLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("inquiry_message_input")
                        )

                        if (listing.price > 0) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(0.90 to "-10%", 0.85 to "-15%").forEach { (factor, pctLabel) ->
                                    val suggested = listing.price * factor
                                    val formatted = MarketplaceRegions.formatCurrencyAmount(
                                        amount = suggested,
                                        currencyCode = offerCurrencyCode,
                                        countryCode = listing.countryCode
                                    )
                                    SuggestionChip(
                                        onClick = { offerText = formatEditablePrice(suggested) },
                                        label = { Text("Offer $formatted ($pctLabel)", style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = offerText,
                            onValueChange = { offerText = sanitizeDecimalInput(it) },
                            label = { Text("Optional Offer ($offerCurrencySymbol)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (msg.isBlank()) {
                            showInquiryError = true
                        } else if (isServiceQuote) {
                            val dateLine = preferredDate.trim().ifBlank { "Flexible" }
                            val composedQuoteRequest = buildString {
                                append("Quote Request for \"${listing.title}\"")
                                append("\nJob details: ${msg.trim()}")
                                append("\nPreferred date: $dateLine")
                            }.take(750)
                            showInquiryDialog = false
                            val withPhoto = onSendInquiryWithPhoto
                            if (withPhoto != null) {
                                withPhoto(composedQuoteRequest, null, quotePhotoDataUri)
                            } else {
                                onSendInquiry(composedQuoteRequest, null)
                            }
                        } else {
                            val offer = offerText.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
                            showInquiryDialog = false
                            onSendInquiry(msg.trim(), offer)
                        }
                    },
                    modifier = Modifier.testTag("confirm_send_inquiry_button")
                ) {
                    Text(if (isServiceQuote) "Send Quote Request" else "Send")
                }
            },
            dismissButton = {
                TextButton(onClick = { showInquiryDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showBundleDialog && canShowBundle) {
        val selectedIds = remember(listing.id, bundleCandidates) {
            mutableStateListOf<String>().apply {
                bundleCandidates.firstOrNull()?.let { add(it.id) }
            }
        }
        val selectedBundleItems = listOf(listing) + bundleCandidates.filter { it.id in selectedIds }
        val combinedTotal = selectedBundleItems.sumOf { it.price.coerceAtLeast(0.0) }
        val offerCurrencyCode = MarketplaceRegions.inferCurrencyCode(
            listingCurrencyCode = listing.effectiveCurrencyCode,
            priceLabel = listing.formattedPrice,
            countryCode = listing.countryCode
        )
        val offerCurrencySymbol = MarketplaceRegions.currencySymbolFor(
            currencyCode = offerCurrencyCode,
            countryCode = listing.countryCode
        )
        var bundleOfferText by remember(selectedBundleItems.size, combinedTotal) {
            mutableStateOf(
                if (combinedTotal > 0.0) formatEditablePrice(combinedTotal * 0.90) else ""
            )
        }
        var bundleNote by remember { mutableStateOf("I can pick up all selected items together at one meetup.") }

        AlertDialog(
            onDismissRequest = { showBundleDialog = false },
            title = { Text("Bundle 2–3 Items & Save") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "Included: ${listing.title} (${listing.formattedPrice})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Pick 1–2 more items from ${listing.sellerName}:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    bundleCandidates.take(8).forEach { candidate ->
                        val checked = candidate.id in selectedIds
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    if (checked) {
                                        selectedIds.remove(candidate.id)
                                    } else if (selectedIds.size < 2) {
                                        selectedIds.add(candidate.id)
                                    }
                                }
                                .padding(vertical = 2.dp)
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { want ->
                                    if (!want) selectedIds.remove(candidate.id)
                                    else if (selectedIds.size < 2 && candidate.id !in selectedIds) {
                                        selectedIds.add(candidate.id)
                                    }
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(candidate.title, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(candidate.formattedPrice, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    val formattedCombined = MarketplaceRegions.formatCurrencyAmount(
                        amount = combinedTotal,
                        currencyCode = offerCurrencyCode,
                        countryCode = listing.countryCode
                    )
                    Text(
                        text = "${selectedBundleItems.size} items total: $formattedCombined (suggested 10% bundle discount)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = bundleOfferText,
                        onValueChange = { bundleOfferText = sanitizeDecimalInput(it) },
                        label = { Text("Bundle Pickup Offer ($offerCurrencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bundle_offer_price_input")
                    )
                    OutlinedTextField(
                        value = bundleNote,
                        onValueChange = { if (it.length <= 240) bundleNote = it },
                        label = { Text("Pickup note") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val offer = bundleOfferText.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
                        val itemLines = selectedBundleItems.joinToString("\n") { "• ${it.title} (${it.formattedPrice})" }
                        val message = buildString {
                            append("Multi-Item Bundle Pickup Offer (${selectedBundleItems.size} items):\n")
                            append(itemLines)
                            if (bundleNote.isNotBlank()) {
                                append("\nNote: ${bundleNote.trim()}")
                            }
                        }.take(750)
                        showBundleDialog = false
                        onSendInquiry(message, offer)
                    },
                    enabled = selectedBundleItems.size >= 2,
                    modifier = Modifier.testTag("confirm_bundle_offer_button")
                ) {
                    Text("Send Bundle Offer")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBundleDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showPromoteDialog) {
        val activeCurrency = listing.effectiveCurrencyCode
        val activeCountry = listing.countryCode
        AlertDialog(
            onDismissRequest = { showPromoteDialog = false },
            title = { Text("Boost This Listing") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Active plan: ${activePlan.label} · Credits: $availablePromoCredits cr",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Boost using plan credits OR pay once in $activeCurrency.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    listOf(PromotionTier.SPOTLIGHT, PromotionTier.FEATURED_TOP).forEach { tier ->
                        val hasCredits = availablePromoCredits >= tier.creditCost
                        val isCurrentOrHigher = when (listing.promotionTierEnum) {
                            PromotionTier.FEATURED_TOP -> true
                            PromotionTier.SPOTLIGHT -> tier == PromotionTier.SPOTLIGHT
                            PromotionTier.NONE -> false
                        }
                        val localPriceLabel = tier.localizedOneTimePriceLabel(activeCurrency, activeCountry)
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            if (tier == PromotionTier.FEATURED_TOP) Icons.Filled.Star else Icons.Filled.Bolt,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(tier.label, style = MaterialTheme.typography.titleSmall)
                                    }
                                    if (listing.promotionTierEnum == tier) {
                                        Text(
                                            text = "ACTIVE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Text(
                                    text = tier.localizedSummary(activeCurrency, activeCountry),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            showPromoteDialog = false
                                            onPromoteListing(tier, false)
                                        },
                                        enabled = hasCredits && !isCurrentOrHigher,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            when {
                                                isCurrentOrHigher -> "Covered"
                                                hasCredits -> "Use ${tier.creditCost} cr"
                                                else -> "Need ${tier.creditCost} cr"
                                            }
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            showPromoteDialog = false
                                            pendingOneTimeTier = tier
                                        },
                                        enabled = !isCurrentOrHigher,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.Payment, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (isCurrentOrHigher) "Active" else localPriceLabel)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPromoteDialog = false }) { Text("Close") }
            }
        )
    }

    pendingOneTimeTier?.let { oneTimeTier ->
        val localFee = oneTimeTier.localizedOneTimePriceLabel(listing.effectiveCurrencyCode, listing.countryCode)
        AlertDialog(
            onDismissRequest = { pendingOneTimeTier = null },
            title = { Text("Request Paid Boost") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Item: \"${listing.title}\"", style = MaterialTheme.typography.titleSmall)
                    Text("Tier: ${oneTimeTier.label}", style = MaterialTheme.typography.bodySmall)
                    Text("Quoted fee: $localFee (${listing.effectiveCurrencyCode})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text("Status: Pending Payment Verification — no live card billing occurs in-app; boosts activate after billing confirmation.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingOneTimeTier = null
                        onPromoteListing(oneTimeTier, true)
                    },
                    modifier = Modifier.testTag("confirm_one_time_boost_button")
                ) {
                    Text("Request Boost ($localFee)")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingOneTimeTier = null }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Listing?") },
            text = { Text("This permanently removes \"${listing.title}\" from the marketplace.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteListing()
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

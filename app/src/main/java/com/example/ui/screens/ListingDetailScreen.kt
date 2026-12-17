package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AccountType
import com.example.model.EscrowOrder
import com.example.model.EscrowStatus
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.model.ListingComment
import com.example.model.ListingStatus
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
import com.example.ui.components.DistancePill
import com.example.ui.components.LastSeenLabel
import com.example.ui.components.PromotionBadge
import com.example.ui.components.RatingBadge
import com.example.ui.components.SafeZonePill
import com.example.ui.components.VerificationBadge
import com.example.ui.state.UiState
import com.example.util.QrCodeImage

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
    onAdvanceEscrowWithDetails: ((order: EscrowOrder, nextStatus: EscrowStatus, enteredPin: String?, disputeReason: String) -> Unit)? = null
) {
    var showInquiryDialog by remember { mutableStateOf(false) }
    var includeOfferInitially by remember { mutableStateOf(false) }
    var showPromoteDialog by remember { mutableStateOf(false) }
    var pendingOneTimeTier by remember { mutableStateOf<PromotionTier?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showEnlargedQrDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showBlockDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val listingStatus = listing.effectiveStatusEnum()
    val effectiveVerified = sellerProfile?.verified ?: listing.sellerVerified
    val effectiveRating = sellerProfile?.ratingAverage ?: listing.sellerRating
    val effectiveReviewCount = sellerProfile?.reviewCount ?: listing.sellerReviewCount
    val effectivePositive = sellerProfile?.positiveCount ?: 0
    val effectiveNegative = sellerProfile?.negativeCount ?: 0
    val effectiveLastSeen = sellerProfile?.effectiveLastSeen ?: listing.sellerLastSeenAt ?: listing.updatedAt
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
                                context.startActivity(Intent.createChooser(intent, "Share Listing"))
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
                                contentDescription = if (isSaved) "Remove from favourites" else "Add to favourites",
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
                            Text(
                                "Expired — edit this listing and set a new expiry to relist it.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = onEditListing,
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Edit")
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
                                Text(if (listing.promoted) "Upgrade" else "Premium")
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
                                "Reserved — this advertisement is not accepting new offers or inquiries.",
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
                        Text(
                            text = listing.categoryBreadcrumb,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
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

                        if (!isOwnListing) {
                            OutlinedButton(
                                onClick = onToggleSave,
                                modifier = Modifier.testTag("inline_favourite_button")
                            ) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = null,
                                    tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isSaved) "Saved" else "Favourite")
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

            // Category-Specific Custom Attributes Grid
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
                        Text(
                            text = "${listing.categorySelection.level1.ifBlank { listing.categoryEnum.shortLabel }} Specifications",
                            style = MaterialTheme.typography.titleMedium
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listing.displayAttributes.forEach { (key, value) ->
                                val label = listing.categoryEnum.customFields.firstOrNull { it.key == key }?.label ?: key
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(12.dp)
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
                        text = if (effectiveVerified) {
                            "Verification: ${sellerProfile?.verificationMethod?.ifBlank { "Independent Trust Check" } ?: "Independent Trust Check"}"
                        } else {
                            "Verification: Not independently verified — meet at a public Safe Zone and inspect before paying"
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
                onAdvanceEscrowWithDetails = onAdvanceEscrowWithDetails
            )

            // 6. Seller Location, Safe-Exchange Zone & Google Maps Directions
            ListingLocationAndSafeZoneCard(
                listing = listing,
                recommendedZones = recommendedSafeZones
            )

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
            SafetyAndReportCard(
                isOwnListing = isOwnListing,
                sellerName = listing.sellerName,
                onOpenReportDialog = { showReportDialog = true },
                onOpenBlockDialog = { showBlockDialog = true }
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
        val offerCurrencyCode = MarketplaceRegions.inferCurrencyCode(
            listingCurrencyCode = listing.effectiveCurrencyCode,
            priceLabel = listing.formattedPrice,
            countryCode = listing.countryCode
        )
        val offerCurrencySymbol = MarketplaceRegions.currencySymbolFor(
            currencyCode = offerCurrencyCode,
            countryCode = listing.countryCode
        )
        var msg by remember(includeOfferInitially) {
            mutableStateOf(
                if (includeOfferInitially) "Hi! Would you consider an offer on \"${listing.title}\"?"
                else "Hi! Is \"${listing.title}\" still available?"
            )
        }
        var offerText by remember(includeOfferInitially) {
            mutableStateOf(
                if (includeOfferInitially && listing.price > 0) formatEditablePrice(listing.price * 0.9) else ""
            )
        }
        var showInquiryError by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showInquiryDialog = false },
            title = { Text(if (includeOfferInitially) "Send an Offer" else "Message ${listing.sellerName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (msg.isBlank()) {
                            showInquiryError = true
                        } else {
                            val offer = offerText.toDoubleOrNull()?.takeIf { it > 0.0 }
                            showInquiryDialog = false
                            onSendInquiry(msg.trim(), offer)
                        }
                    },
                    modifier = Modifier.testTag("confirm_send_inquiry_button")
                ) {
                    Text("Send")
                }
            },
            dismissButton = {
                TextButton(onClick = { showInquiryDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showPromoteDialog) {
        val activeCurrency = listing.effectiveCurrencyCode
        val activeCountry = listing.countryCode
        AlertDialog(
            onDismissRequest = { showPromoteDialog = false },
            title = { Text("Upgrade to Premium Listing") },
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

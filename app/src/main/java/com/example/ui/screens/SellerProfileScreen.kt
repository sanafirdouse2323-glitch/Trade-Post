package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AccountType
import com.example.model.AdCampaignDraft
import com.example.model.AdvertisingCampaign
import com.example.model.BlockedUser
import com.example.model.BusinessPage
import com.example.model.BusinessRegistrationDetails
import com.example.model.CheckoutReceipt
import com.example.model.EscrowOrder
import com.example.model.EscrowStatus
import com.example.model.EuPolicySection
import com.example.model.GuestSyncSummary
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.model.ListingStatus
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
import com.example.ui.components.BusinessBadge
import com.example.ui.components.LastSeenLabel
import com.example.ui.components.RatingBadge
import com.example.ui.components.RegionSelection
import com.example.ui.components.VerificationBadge
import com.example.ui.components.rememberAppHaptics
import com.example.ui.state.UiState
import com.example.ui.theme.ThemeMode

private data class StudioRatingSnapshot(
    val reviewCount: Int,
    val ratingAverage: Double,
    val positiveCount: Int,
    val negativeCount: Int
)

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
    onDeleteAccountClick: () -> Unit = {},
    recentlyViewedListings: List<Listing> = emptyList(),
    onModerateReportedListing: (listingId: String, nextStatus: ListingStatus, reportId: String, note: String) -> Unit = { _, _, _, _ -> },
    onReplyToReview: (reviewId: String, replyText: String) -> Unit = { _, _ -> },
    onToggleAwayMode: (Boolean) -> Unit = {},
    onUpdateSellerProfileWithPrivacy: ((String, String, String, String, Double?, Double?, RegionSelection, Boolean) -> Unit)? = null,
    onSaveBusinessPageWithPolicy: ((String, String, String, ListingCategory, String, String, String, List<String>, Boolean, Double?, Double?, RegionSelection, String, String, String, Boolean) -> Unit)? = null,
    eligibleBuyerOrdersToRateAsSeller: Map<String, List<EscrowOrder>> = emptyMap(),
    onRateBuyer: (buyerId: String, orderId: String, rating: Int, sentiment: ReviewSentiment, comment: String, reasonTag: String, onSuccess: () -> Unit) -> Unit = { _, _, _, _, _, _, _ -> },
    moderationDisputedOrdersState: UiState<List<EscrowOrder>> = UiState.Success(emptyList()),
    onResolveDisputedOrder: (EscrowOrder, EscrowStatus, String) -> Unit = { _, _, _ -> },
    onAdvanceEscrowWithDetails: ((EscrowOrder, EscrowStatus, String?, String) -> Unit)? = null,
    myAdvertisingCampaignsState: UiState<List<AdvertisingCampaign>> = UiState.Success(emptyList()),
    adminAdvertisingCampaignsState: UiState<List<AdvertisingCampaign>> = UiState.Success(emptyList()),
    onSubmitAdvertisingCampaign: (AdCampaignDraft, () -> Unit) -> Unit = { _, _ -> },
    onQuoteAdvertisingCampaign: (String, Double, String, String) -> Unit = { _, _, _, _ -> },
    onVerifyAdvertisingCampaignPayment: (String) -> Unit = {},
    onPublishAdvertisingCampaign: (String) -> Unit = {},
    onPauseAdvertisingCampaign: (String) -> Unit = {},
    onRejectAdvertisingCampaign: (String, String) -> Unit = { _, _ -> },
    onUpdateListingQuantity: (Listing, Int) -> Unit = { _, _ -> },
    onSellOneUnit: (Listing) -> Unit = {},
    onClaimBoostGuarantee: (Listing) -> Unit = {},
    onOpenEuCompliance: (EuPolicySection) -> Unit = {},
    onSaveBusinessPageWithDetails: ((String, String, String, ListingCategory, String, String, String, List<String>, Boolean, Double?, Double?, RegionSelection, String, String, String, Boolean, BusinessRegistrationDetails) -> Unit)? = null,
    onRenewListing: (Listing) -> Unit = {},
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    reducedMotion: Boolean = false,
    onSelectThemeMode: (ThemeMode) -> Unit = {},
    onToggleReducedMotion: (Boolean) -> Unit = {},
    onReplayTour: () -> Unit = {},
    onOpenAdminConsole: (AdminConsoleTab) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    initialTab: Int = -1,
    onConsumeInitialTab: () -> Unit = {},
    settingsSummary: String = "",
    onUnsaveListing: (SavedListing) -> Unit = {}
) {
    val haptics = rememberAppHaptics()
    var selectedTab by remember { mutableIntStateOf(initialTab.takeIf { it in 0..3 } ?: 0) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showBusinessEditorDialog by remember { mutableStateOf(false) }
    var showVerificationDialog by remember { mutableStateOf(false) }
    var showPrivacyNoticeDialog by remember { mutableStateOf(false) }
    var showDeleteAccountConfirm by remember { mutableStateOf(false) }
    var pendingPlanCheckout by remember { mutableStateOf<MonetizationPlan?>(null) }
    var pendingBoostListing by remember { mutableStateOf<Listing?>(null) }
    var pendingDeleteListing by remember { mutableStateOf<Listing?>(null) }
    var reviewFilter by remember { mutableStateOf<ReviewSentiment?>(null) }

    LaunchedEffect(initialTab) {
        if (initialTab in 0..3) {
            selectedTab = initialTab
            onConsumeInitialTab()
        }
    }

    LaunchedEffect(openBusinessEditorInitially) {
        if (openBusinessEditorInitially) {
            selectedTab = 3
            showBusinessEditorDialog = true
            onClearBusinessEditorTrigger()
        }
    }

    val profile = sellerProfile ?: SellerProfile(userId = currentUserId, displayName = "Local Seller")
    val activeCountry = profile.countryCode.ifBlank { MarketplaceRegions.defaultCountryCode() }
    val activeCurrency = profile.effectiveCurrencyCode
    val activeBiz = businessPage?.takeIf {
        profile.accountTypeEnum == AccountType.BUSINESS && it.active
    }
    val hasActiveBusiness = activeBiz != null
    val tabs = remember { listOf("My Listings", "Saved", "Reviews", "Plans & Biz") }

    val studioRatingSnapshot = remember(profileReviewsState, profile) {
        val studioReviews = (profileReviewsState as? UiState.Success)?.data.orEmpty()
        val summary = com.example.model.computeEffectiveRatingSummary(
            storedRating = profile.ratingAverage,
            storedReviewCount = profile.reviewCount,
            storedPositiveCount = profile.positiveCount,
            storedNegativeCount = profile.negativeCount,
            liveReviews = studioReviews
        )
        StudioRatingSnapshot(
            reviewCount = summary.reviewCount,
            ratingAverage = summary.ratingAverage,
            positiveCount = summary.positiveCount,
            negativeCount = summary.negativeCount
        )
    }

    val activeCount = remember(myListingsState) {
        (myListingsState as? UiState.Success)?.data?.count { it.effectiveStatusEnum() == ListingStatus.ACTIVE } ?: 0
    }
    val savedCount = remember(savedListingsState) {
        (savedListingsState as? UiState.Success)?.data?.size ?: 0
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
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
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("studio_settings_button")
                        ) {
                            Icon(Icons.Filled.Settings, contentDescription = "App settings")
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

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable { showVerificationDialog = true }
                            .testTag("studio_verification_badge"),
                        contentAlignment = Alignment.Center
                    ) {
                        VerificationBadge(verified = profile.verified, compact = false)
                    }
                    RatingBadge(
                        ratingAverage = studioRatingSnapshot.ratingAverage,
                        reviewCount = studioRatingSnapshot.reviewCount,
                        positiveCount = studioRatingSnapshot.positiveCount,
                        negativeCount = studioRatingSnapshot.negativeCount,
                        compact = false
                    )
                    LastSeenLabel(
                        timestamp = profile.effectiveLastSeen,
                        showLastSeen = profile.showLastSeen
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    StatPill(
                        label = "Active",
                        value = activeCount.toString(),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (selectedTab != 0) haptics.tick()
                            selectedTab = 0
                        }
                    )
                    StatPill(
                        label = "Saved",
                        value = savedCount.toString(),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (selectedTab != 1) haptics.tick()
                            selectedTab = 1
                        }
                    )
                    StatPill(
                        label = "Boost Credits",
                        value = "${profile.promoCredits} cr",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (selectedTab != 3) haptics.tick()
                            selectedTab = 3
                        }
                    )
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
                    onClick = {
                        if (selectedTab != index) haptics.tick()
                        selectedTab = index
                    },
                    text = { Text(title, style = MaterialTheme.typography.labelLarge) }
                )
            }
        }

        when (selectedTab) {
            0 -> SellerStudioMyAdsTab(
                myListingsState = myListingsState,
                profile = profile,
                isBusy = isBusy,
                onPostListingClick = onPostListingClick,
                onSeedStarterCatalog = onSeedStarterCatalog,
                onListingClick = onListingClick,
                onEditListing = onEditListing,
                onToggleListingStatus = onToggleListingStatus,
                onDropListingPrice = onDropListingPrice,
                onDuplicateListing = onDuplicateListing,
                onBoostClick = { pendingBoostListing = it },
                onDeleteClick = { pendingDeleteListing = it },
                onToggleAwayMode = onToggleAwayMode,
                onUpdateQuantity = onUpdateListingQuantity,
                onSellOneUnit = onSellOneUnit,
                onClaimBoostGuarantee = onClaimBoostGuarantee,
                onRenewListing = onRenewListing
            )

            1 -> SellerStudioSavedTab(
                savedListingsState = savedListingsState,
                onSavedListingClick = onSavedListingClick,
                recentlyViewedListings = recentlyViewedListings,
                onRecentListingClick = onListingClick,
                onUnsaveListing = onUnsaveListing
            )

            2 -> SellerStudioReviewsTab(
                profile = profile,
                profileReviewsState = profileReviewsState,
                reviewFilter = reviewFilter,
                onSelectReviewFilter = { reviewFilter = it },
                onOpenVerificationDialog = { showVerificationDialog = true },
                isBusy = isBusy,
                onReplyToReview = onReplyToReview,
                eligibleBuyerOrdersToRateAsSeller = eligibleBuyerOrdersToRateAsSeller,
                onRateBuyer = onRateBuyer
            )

            3 -> SellerStudioBizPlanTab(
                profile = profile,
                businessPage = businessPage,
                currentUserId = currentUserId,
                activeCountry = activeCountry,
                activeCurrency = activeCurrency,
                isCloudSignedIn = isCloudSignedIn,
                isSigningInToCloud = isSigningInToCloud,
                cloudAuthError = cloudAuthError,
                isBusy = isBusy,
                isAdmin = isAdmin,
                guestSyncSummary = guestSyncSummary,
                verificationRequestsState = verificationRequestsState,
                checkoutReceiptsState = checkoutReceiptsState,
                escrowOrdersState = escrowOrdersState,
                blockedUsersState = blockedUsersState,
                moderationReportsState = moderationReportsState,
                moderationVerificationRequestsState = moderationVerificationRequestsState,
                onOpenVerificationDialog = { showVerificationDialog = true },
                onOpenBusinessEditor = { showBusinessEditorDialog = true },
                onRequestPlanCheckout = { pendingPlanCheckout = it },
                onCheckoutPlanFree = { plan -> onCheckoutPlan(plan, activeCurrency, activeCountry, "Free Tier") },
                onAdvanceEscrow = onAdvanceEscrow,
                onReviewSafetyReport = onReviewSafetyReport,
                onReviewVerificationRequest = onReviewVerificationRequest,
                onUnblockUser = onUnblockUser,
                onSyncGuestData = onSyncGuestData,
                onSignInWithGoogleClick = onSignInWithGoogleClick,
                onSignOutClick = onSignOutClick,
                onOpenPrivacyNotice = { showPrivacyNoticeDialog = true },
                onOpenDeleteAccountConfirm = { showDeleteAccountConfirm = true },
                onModerateReportedListing = onModerateReportedListing,
                moderationDisputedOrdersState = moderationDisputedOrdersState,
                onResolveDisputedOrder = onResolveDisputedOrder,
                onAdvanceEscrowWithDetails = onAdvanceEscrowWithDetails,
                myAdvertisingCampaignsState = myAdvertisingCampaignsState,
                adminAdvertisingCampaignsState = adminAdvertisingCampaignsState,
                onSubmitAdvertisingCampaign = onSubmitAdvertisingCampaign,
                onQuoteAdvertisingCampaign = onQuoteAdvertisingCampaign,
                onVerifyAdvertisingCampaignPayment = onVerifyAdvertisingCampaignPayment,
                onPublishAdvertisingCampaign = onPublishAdvertisingCampaign,
                onPauseAdvertisingCampaign = onPauseAdvertisingCampaign,
                onRejectAdvertisingCampaign = onRejectAdvertisingCampaign,
                onOpenEuCompliance = onOpenEuCompliance,
                themeMode = themeMode,
                reducedMotion = reducedMotion,
                onSelectThemeMode = onSelectThemeMode,
                onToggleReducedMotion = onToggleReducedMotion,
                onReplayTour = onReplayTour,
                onOpenAdminConsole = onOpenAdminConsole,
                settingsSummary = settingsSummary,
                onOpenSettings = onOpenSettings
            )
        }
    }

    if (showVerificationDialog) {
        VerificationRequestDialog(
            activeCountry = activeCountry,
            onDismiss = { showVerificationDialog = false },
            onSubmit = { method, note, country ->
                showVerificationDialog = false
                onSubmitVerificationRequest(method, note, country)
            }
        )
    }

    pendingPlanCheckout?.let { plan ->
        PlanUpgradeCheckoutDialog(
            plan = plan,
            activeCurrency = activeCurrency,
            activeCountry = activeCountry,
            onDismiss = { pendingPlanCheckout = null },
            onConfirm = { chosenPlan, currency, country, method ->
                pendingPlanCheckout = null
                onCheckoutPlan(chosenPlan, currency, country, method)
            }
        )
    }

    pendingBoostListing?.let { target ->
        BoostListingDialog(
            target = target,
            profile = profile,
            activeCountry = activeCountry,
            onDismiss = { pendingBoostListing = null },
            onPromoteListing = { item, tier, payOneTime, label ->
                pendingBoostListing = null
                onPromoteListing(item, tier, payOneTime, label)
            }
        )
    }

    pendingDeleteListing?.let { target ->
        DeleteListingConfirmDialog(
            target = target,
            onDismiss = { pendingDeleteListing = null },
            onConfirm = {
                pendingDeleteListing = null
                onDeleteListing(target.id)
            }
        )
    }

    if (showEditProfileDialog) {
        EditSellerProfileDialog(
            profile = profile,
            hasActiveBusiness = hasActiveBusiness,
            onDismiss = { showEditProfileDialog = false },
            onSave = { name, bio, hood, rate, lat, lon, region ->
                showEditProfileDialog = false
                onUpdateSellerProfile(name, bio, hood, rate, lat, lon, region)
            },
            onSaveWithPrivacy = onUpdateSellerProfileWithPrivacy?.let { handler ->
                { name, bio, hood, rate, lat, lon, region, showLastSeen ->
                    showEditProfileDialog = false
                    handler(name, bio, hood, rate, lat, lon, region, showLastSeen)
                }
            }
        )
    }

    if (showBusinessEditorDialog) {
        BusinessPageEditorDialog(
            profile = profile,
            businessPage = businessPage,
            onDismiss = { showBusinessEditorDialog = false },
            onSaveBusinessPage = { name, tag, desc, cat, hood, hours, handle, tags, active, lat, lon, region ->
                showBusinessEditorDialog = false
                onSaveBusinessPage(name, tag, desc, cat, hood, hours, handle, tags, active, lat, lon, region)
            },
            onSaveBusinessPageFull = onSaveBusinessPageFull?.let { handler ->
                { name, tag, desc, cat, hood, hours, handle, tags, active, lat, lon, region, banner, logo ->
                    showBusinessEditorDialog = false
                    handler(name, tag, desc, cat, hood, hours, handle, tags, active, lat, lon, region, banner, logo)
                }
            },
            onSaveBusinessPageWithPolicy = onSaveBusinessPageWithPolicy?.let { handler ->
                { name, tag, desc, cat, hood, hours, handle, tags, active, lat, lon, region, banner, logo, returnPolicy, invoiceAvailable ->
                    showBusinessEditorDialog = false
                    handler(name, tag, desc, cat, hood, hours, handle, tags, active, lat, lon, region, banner, logo, returnPolicy, invoiceAvailable)
                }
            },
            onSaveBusinessPageWithDetails = onSaveBusinessPageWithDetails?.let { handler ->
                { name, tag, desc, cat, hood, hours, handle, tags, active, lat, lon, region, banner, logo, returnPolicy, invoiceAvailable, regDetails ->
                    showBusinessEditorDialog = false
                    handler(name, tag, desc, cat, hood, hours, handle, tags, active, lat, lon, region, banner, logo, returnPolicy, invoiceAvailable, regDetails)
                }
            }
        )
    }

    if (showPrivacyNoticeDialog) {
        PrivacyNoticeDialog(onDismiss = { showPrivacyNoticeDialog = false })
    }

    if (showDeleteAccountConfirm) {
        DeleteAccountConfirmDialog(
            isCloudSignedIn = isCloudSignedIn,
            onDismiss = { showDeleteAccountConfirm = false },
            onConfirm = {
                showDeleteAccountConfirm = false
                onDeleteAccountClick()
            }
        )
    }
}

@Composable
private fun StatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        modifier = if (onClick != null) {
            modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick)
        } else {
            modifier
        }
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

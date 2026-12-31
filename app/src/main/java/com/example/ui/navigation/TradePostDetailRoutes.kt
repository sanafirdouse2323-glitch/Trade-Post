package com.example.ui.navigation

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.clearCredentialStateSafely
import com.example.auth.reauthenticateWithGoogle
import com.example.auth.signOut
import com.example.location.LocationHelper
import com.example.model.EscrowStatus
import com.example.model.EuPolicySection
import com.example.model.ListingCategory
import com.example.model.ListingStatus
import com.example.model.MarketplaceRegions
import com.example.model.MonetizationPlan
import com.example.model.ReportTargetType
import com.example.ui.components.RegionSelection
import com.example.ui.screens.AdminConsoleScreen
import com.example.ui.screens.AdminConsoleTab
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AiStudioTab
import com.example.ui.screens.BusinessStorefrontScreen
import com.example.ui.screens.ChatThreadScreen
import com.example.ui.screens.EuComplianceScreen
import com.example.ui.screens.ListingDetailScreen
import com.example.ui.screens.PostListingScreen
import com.example.ui.screens.SellerStudioScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.state.AiViewModel
import com.example.ui.state.MarketplaceViewModel
import com.example.ui.state.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
internal fun SellerStudioRoute(
    viewModel: MarketplaceViewModel,
    currentUserId: String,
    isCloudSignedIn: Boolean,
    isSigningInToCloud: Boolean,
    cloudAuthError: String?,
    openBusinessEditorTrigger: Boolean,
    onClearBusinessEditorTrigger: () -> Unit,
    credentialManager: CredentialManager,
    context: Context,
    scope: CoroutineScope,
    onSignInWithGoogleClick: () -> Unit,
    onNavigateSingleTop: (String) -> Unit,
    onPopToDiscover: () -> Unit,
    initialTab: Int = -1,
    onConsumeInitialTab: () -> Unit = {},
    onShowUndoSnackbar: (message: String, actionLabel: String, onUndo: () -> Unit) -> Unit = { _, _, _ -> }
) {
    val mySellerProfile by viewModel.mySellerProfile.collectAsStateWithLifecycle()
    val myBusinessPage by viewModel.myBusinessPage.collectAsStateWithLifecycle()
    val myListingsState by viewModel.myListingsState.collectAsStateWithLifecycle()
    val savedListingsState by viewModel.savedListingsState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val myProfileReviewsState by viewModel.myProfileReviewsState.collectAsStateWithLifecycle()
    val verificationRequestsState by viewModel.verificationRequestsState.collectAsStateWithLifecycle()
    val checkoutReceiptsState by viewModel.checkoutReceiptsState.collectAsStateWithLifecycle()
    val escrowOrdersState by viewModel.escrowOrdersState.collectAsStateWithLifecycle()
    val eligibleBuyerOrdersToRateAsSeller by viewModel.eligibleBuyerOrdersToRateAsSeller.collectAsStateWithLifecycle()
    val blockedUsersState by viewModel.blockedUsersState.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val moderationReportsState by viewModel.moderationReportsState.collectAsStateWithLifecycle()
    val moderationVerificationRequestsState by viewModel.moderationVerificationRequestsState.collectAsStateWithLifecycle()
    val guestSyncSummary by viewModel.guestSyncSummary.collectAsStateWithLifecycle()
    val recentlyViewedListings by viewModel.recentlyViewedListings.collectAsStateWithLifecycle()
    val myAdvertisingCampaignsState by viewModel.myAdvertisingCampaignsState.collectAsStateWithLifecycle()
    val adminAdvertisingCampaignsState by viewModel.adminAdvertisingCampaignsState.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val reducedMotion by viewModel.reducedMotion.collectAsStateWithLifecycle()
    val dynamicColorEnabled by viewModel.dynamicColorEnabled.collectAsStateWithLifecycle()
    val hapticsEnabled by viewModel.hapticsEnabled.collectAsStateWithLifecycle()
    val discoverLayoutMode by viewModel.discoverLayoutMode.collectAsStateWithLifecycle()
    val activeListingsState by viewModel.activeListingsState.collectAsStateWithLifecycle()

    SellerStudioScreen(
        sellerProfile = mySellerProfile,
        businessPage = myBusinessPage,
        myListingsState = myListingsState,
        savedListingsState = savedListingsState,
        currentUserId = currentUserId,
        isCloudSignedIn = isCloudSignedIn,
        isSigningInToCloud = isSigningInToCloud,
        cloudAuthError = cloudAuthError,
        isBusy = isBusy,
        openBusinessEditorInitially = openBusinessEditorTrigger,
        onClearBusinessEditorTrigger = onClearBusinessEditorTrigger,
        onPostListingClick = { onNavigateSingleTop(TradePostDestinations.postListing()) },
        onListingClick = { listing ->
            onNavigateSingleTop(TradePostDestinations.listingDetail(listing.id))
        },
        onSavedListingClick = { listingId ->
            onNavigateSingleTop(TradePostDestinations.listingDetail(listingId))
        },
        onUpdateSellerProfile = { name, bio, hood, speed, lat, lon, region ->
            viewModel.updateSellerProfile(
                displayName = name,
                bio = bio,
                neighborhood = hood,
                responseRate = speed,
                latitude = lat,
                longitude = lon,
                countryCode = region.countryCode,
                countryName = region.countryName,
                state = region.state,
                city = region.city,
                locality = region.locality
            )
        },
        onSaveBusinessPage = { bizName, tag, desc, cat, hood, hrs, handle, tags, active, lat, lon, region ->
            viewModel.saveBusinessPage(
                businessName = bizName,
                tagline = tag,
                description = desc,
                categoryFocus = cat,
                neighborhood = hood,
                hoursText = hrs,
                websiteOrHandle = handle,
                serviceTags = tags,
                active = active,
                latitude = lat,
                longitude = lon,
                countryCode = region.countryCode,
                countryName = region.countryName,
                state = region.state,
                city = region.city,
                locality = region.locality
            )
        },
        onSelectPlan = { plan -> viewModel.selectMonetizationPlan(plan) },
        onSeedStarterCatalog = viewModel::seedStarterCatalog,
        onSignInWithGoogleClick = onSignInWithGoogleClick,
        onSignOutClick = { signOut(credentialManager, scope) },
        profileReviewsState = myProfileReviewsState,
        verificationRequestsState = verificationRequestsState,
        checkoutReceiptsState = checkoutReceiptsState,
        escrowOrdersState = escrowOrdersState,
        eligibleBuyerOrdersToRateAsSeller = eligibleBuyerOrdersToRateAsSeller,
        onRateBuyer = { buyerId, orderId, rating, sentiment, comment, reasonTag, onSuccess ->
            val orderTitle = (escrowOrdersState as? UiState.Success)?.data
                ?.firstOrNull { it.id == orderId }?.listingTitle.orEmpty()
            viewModel.submitProfileReview(
                targetUserId = buyerId,
                orderId = orderId,
                rating = rating,
                sentiment = sentiment,
                comment = comment,
                listingTitle = orderTitle,
                reasonTag = reasonTag,
                reviewRole = com.example.model.ReviewRole.BUYER_REVIEW,
                onSuccess = onSuccess
            )
        },
        blockedUsersState = blockedUsersState,
        onSubmitVerificationRequest = { method, note, countryCode ->
            viewModel.submitVerificationRequest(method, note, countryCode)
        },
        onCheckoutPlan = { plan, currencyCode, countryCode, paymentMethodLabel ->
            viewModel.selectMonetizationPlan(
                plan = plan,
                currencyCode = currencyCode,
                countryCode = countryCode,
                paymentMethodLabel = paymentMethodLabel
            )
        },
        onToggleListingStatus = viewModel::toggleListingStatus,
        onEditListing = { listing ->
            onNavigateSingleTop(TradePostDestinations.postListing(listing.id))
        },
        onPromoteListing = { listing, tier, payOneTime, paymentLabel ->
            viewModel.promoteListing(
                listingId = listing.id,
                tier = tier,
                payOneTime = payOneTime,
                currencyCode = listing.effectiveCurrencyCode,
                countryCode = listing.countryCode,
                paymentMethodLabel = paymentLabel
            )
        },
        onDeleteListing = { listingId -> viewModel.deleteListing(listingId) },
        onAdvanceEscrow = { order, nextStatus -> viewModel.advanceEscrowOrder(order, nextStatus) },
        onUnblockUser = viewModel::unblockUser,
        isAdmin = isAdmin,
        moderationReportsState = moderationReportsState,
        moderationVerificationRequestsState = moderationVerificationRequestsState,
        onReviewSafetyReport = viewModel::reviewSafetyReport,
        onReviewVerificationRequest = viewModel::reviewVerificationRequest,
        guestSyncSummary = guestSyncSummary,
        onSyncGuestData = viewModel::syncGuestDataToCloud,
        onDropListingPrice = { item ->
            val dropped = kotlin.math.round(item.price * 0.90 * 100.0) / 100.0
            viewModel.updateListingPrice(
                listingId = item.id,
                newPrice = dropped,
                bannerMessage = "Dropped price 10% for ${item.title.take(28)}"
            )
        },
        onDuplicateListing = { item ->
            onNavigateSingleTop(TradePostDestinations.postListing(duplicateId = item.id))
        },
        onSaveBusinessPageFull = { bizName, tag, desc, cat, hood, hrs, handle, tags, active, lat, lon, region, bannerUrl, logoUrl ->
            viewModel.saveBusinessPage(
                businessName = bizName,
                tagline = tag,
                description = desc,
                categoryFocus = cat,
                neighborhood = hood,
                hoursText = hrs,
                websiteOrHandle = handle,
                serviceTags = tags,
                active = active,
                latitude = lat,
                longitude = lon,
                countryCode = region.countryCode,
                countryName = region.countryName,
                state = region.state,
                city = region.city,
                locality = region.locality,
                bannerUrl = bannerUrl,
                logoUrl = logoUrl
            )
        },
        onDeleteAccountClick = {
            if (isCloudSignedIn) {
                scope.launch {
                    val user = Firebase.auth.currentUser
                    val ageMs = System.currentTimeMillis() - (user?.metadata?.lastSignInTimestamp ?: 0L)
                    if (ageMs !in 0L..240_000L) {
                        val reauth = reauthenticateWithGoogle(context, credentialManager)
                        if (reauth.isFailure) {
                            viewModel.showStatusMessage(
                                reauth.exceptionOrNull()?.localizedMessage
                                    ?: "Please verify your Google sign-in before deleting your account."
                            )
                            return@launch
                        }
                    }
                    viewModel.deleteAccountAndData(
                        isCloudAccount = true,
                        onSuccess = {
                            scope.launch {
                                clearCredentialStateSafely(credentialManager)
                                onPopToDiscover()
                            }
                        }
                    )
                }
            } else {
                viewModel.deleteAccountAndData(
                    isCloudAccount = false,
                    onSuccess = onPopToDiscover
                )
            }
        },
        recentlyViewedListings = recentlyViewedListings,
        myAdvertisingCampaignsState = myAdvertisingCampaignsState,
        adminAdvertisingCampaignsState = adminAdvertisingCampaignsState,
        onSubmitAdvertisingCampaign = viewModel::submitAdvertisingCampaign,
        onQuoteAdvertisingCampaign = viewModel::quoteAdvertisingCampaign,
        onVerifyAdvertisingCampaignPayment = viewModel::verifyAdvertisingCampaignPayment,
        onPublishAdvertisingCampaign = viewModel::publishAdvertisingCampaign,
        onPauseAdvertisingCampaign = { id -> viewModel.pauseAdvertisingCampaign(id) },
        onRejectAdvertisingCampaign = viewModel::rejectAdvertisingCampaign,
        onModerateReportedListing = viewModel::moderateReportedListing,
        onReplyToReview = { reviewId, replyText ->
            viewModel.replyToProfileReview(currentUserId, reviewId, replyText)
        },
        onUpdateListingQuantity = { item, qty ->
            viewModel.updateListingQuantity(item.id, qty)
        },
        onSellOneUnit = { item ->
            viewModel.sellOneOrMarkSold(item.id)
        },
        onClaimBoostGuarantee = { item ->
            viewModel.claimBoostGuaranteeRefund(item.id)
        },
        onOpenEuCompliance = { section ->
            onNavigateSingleTop(TradePostDestinations.euCompliance(section))
        },
        onSaveBusinessPageWithDetails = { bizName, tag, desc, cat, hood, hrs, handle, tags, active, lat, lon, region, bannerUrl, logoUrl, returnPolicy, invoiceAvailable, regDetails ->
            viewModel.saveBusinessPage(
                businessName = bizName,
                tagline = tag,
                description = desc,
                categoryFocus = cat,
                neighborhood = hood,
                hoursText = hrs,
                websiteOrHandle = handle,
                serviceTags = tags,
                active = active,
                latitude = lat,
                longitude = lon,
                countryCode = region.countryCode,
                countryName = region.countryName,
                state = region.state,
                city = region.city,
                locality = region.locality,
                bannerUrl = bannerUrl,
                logoUrl = logoUrl,
                returnPolicy = returnPolicy,
                invoiceAvailable = invoiceAvailable,
                registrationDetails = regDetails
            )
        },
        onRenewListing = { viewModel.renewListing(it) },
        themeMode = themeMode,
        reducedMotion = reducedMotion,
        onSelectThemeMode = viewModel::setThemeMode,
        onToggleReducedMotion = viewModel::setReducedMotion,
        onReplayTour = viewModel::replayOnboarding,
        onOpenAdminConsole = { tab ->
            onNavigateSingleTop(TradePostDestinations.adminConsole(tab))
        },
        onOpenSettings = {
            onNavigateSingleTop(TradePostDestinations.SETTINGS)
        },
        initialTab = initialTab,
        onConsumeInitialTab = onConsumeInitialTab,
        settingsSummary = listOfNotNull(
            themeMode.label,
            if (dynamicColorEnabled) "Material You" else null,
            if (hapticsEnabled) "Haptics" else "Silent",
            discoverLayoutMode.label
        ).joinToString(" · "),
        onUnsaveListing = { saved ->
            val targetListing = (activeListingsState as? UiState.Success)?.data
                ?.firstOrNull { it.id == saved.listingId }
                ?: com.example.model.Listing(
                    id = saved.listingId,
                    title = saved.title,
                    price = saved.price,
                    currencyCode = saved.currencyCode,
                    countryCode = saved.countryCode,
                    locationName = saved.shortLocation,
                    sellerName = saved.sellerName
                )
            viewModel.toggleSaveListing(targetListing)
            onShowUndoSnackbar("Removed \"${saved.title.take(24)}\" from Saved", "Undo") {
                viewModel.toggleSaveListing(targetListing)
            }
        }
    )
}

@Composable
internal fun ListingDetailRoute(
    listingId: String,
    viewModel: MarketplaceViewModel,
    currentUserId: String,
    isCloudSignedIn: Boolean,
    isSigningInToCloud: Boolean,
    previousRoute: String?,
    onSignInWithGoogleClick: () -> Unit,
    onBack: () -> Unit,
    onNavigateSingleTop: (String) -> Unit,
    onJumpToCategory: (ListingCategory?) -> Unit,
    onJumpToSearch: (String) -> Unit
) {
    val activeListingsState by viewModel.activeListingsState.collectAsStateWithLifecycle()
    val myListingsState by viewModel.myListingsState.collectAsStateWithLifecycle()
    val savedIds by viewModel.savedListingIds.collectAsStateWithLifecycle()
    val mySellerProfile by viewModel.mySellerProfile.collectAsStateWithLifecycle()
    val allSellersMap by viewModel.allSellersMap.collectAsStateWithLifecycle()
    val activeBusinessesState by viewModel.activeBusinessesState.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val blockedIds by viewModel.blockedUserIds.collectAsStateWithLifecycle()
    val escrowOrdersState by viewModel.escrowOrdersState.collectAsStateWithLifecycle()
    val viewedListingCommentsState by viewModel.viewedListingCommentsState.collectAsStateWithLifecycle()
    val viewedListingGalleryPhotos by viewModel.viewedListingGalleryPhotos.collectAsStateWithLifecycle()
    val viewedSellerId by viewModel.viewedSellerId.collectAsStateWithLifecycle()
    val viewedProfileReviewsState by viewModel.viewedProfileReviewsState.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val followedSellerIds by viewModel.followedSellerIds.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val activeList = (activeListingsState as? UiState.Success)?.data.orEmpty()
    val myList = (myListingsState as? UiState.Success)?.data.orEmpty()
    val listing = activeList.firstOrNull { it.id == listingId } ?: myList.firstOrNull { it.id == listingId }

    LaunchedEffect(listingId) {
        viewModel.recordRecentlyViewed(listingId)
    }

    LaunchedEffect(listingId, listing?.photoUrls) {
        viewModel.loadListingComments(listingId, listing?.photoUrls.orEmpty())
    }

    LaunchedEffect(listing?.sellerId, listing?.businessId) {
        val sellerIdToLoad = listing?.sellerId
        if (!sellerIdToLoad.isNullOrBlank()) {
            viewModel.loadSellerAndBusiness(sellerIdToLoad, listing.businessId)
        }
    }

    if (listing == null) {
        val isLoading = activeListingsState is UiState.Loading || myListingsState is UiState.Loading
        FallbackTopBarScreen(
            title = "Listing",
            message = if (isLoading) "Loading listing..." else "This listing is sold, paused, or no longer available.",
            isLoading = isLoading,
            onBack = onBack
        )
        return
    }

    val sellerProf = allSellersMap[listing.sellerId]
    val sellerReviewsForDetail = remember(viewedSellerId, viewedProfileReviewsState, listing.sellerId) {
        if (viewedSellerId == listing.sellerId) {
            (viewedProfileReviewsState as? UiState.Success)?.data.orEmpty()
        } else {
            emptyList()
        }
    }
    val sellerBusinessPage = remember(activeBusinessesState, listing.businessId, listing.sellerId) {
        val list = (activeBusinessesState as? UiState.Success)?.data.orEmpty()
        list.firstOrNull { !listing.businessId.isNullOrBlank() && it.id == listing.businessId }
            ?: list.firstOrNull { it.ownerId == listing.sellerId }
    }
    val existingConvId = (conversationsState as? UiState.Success)?.data
        ?.firstOrNull { it.listingId == listing.id && it.buyerId == currentUserId }
        ?.id
    val otherSellerListings = remember(activeList, listing) {
        activeList.filter {
            it.id != listing.id &&
                it.sellerId == listing.sellerId &&
                it.effectiveStatusEnum() in listOf(ListingStatus.ACTIVE, ListingStatus.RESERVED)
        }
    }
    val relatedListings = remember(activeList, listing, blockedIds) {
        activeList.filter {
            it.id != listing.id &&
                it.sellerId !in blockedIds &&
                it.effectiveStatusEnum() in listOf(ListingStatus.ACTIVE, ListingStatus.RESERVED) &&
                (it.categoryEnum == listing.categoryEnum || it.countryCode == listing.countryCode)
        }.take(6)
    }
    val activeEscrow = remember(escrowOrdersState, listing.id, currentUserId) {
        (escrowOrdersState as? UiState.Success)?.data
            ?.filter {
                it.listingId == listing.id &&
                    (it.buyerId == currentUserId || it.sellerId == currentUserId)
            }
            ?.sortedByDescending { if (it.statusEnum != EscrowStatus.CANCELLED) 1 else 0 }
            ?.firstOrNull()
    }
    val distanceLabel = remember(
        filterState.userLatitude,
        filterState.userLongitude,
        filterState.selectedCountryCode,
        listing.latitude,
        listing.longitude,
        listing.countryCode
    ) {
        LocationHelper.computeDistanceLabel(
            fromLat = filterState.userLatitude,
            fromLon = filterState.userLongitude,
            toLat = listing.latitude,
            toLon = listing.longitude,
            countryCode = listing.countryCode.ifBlank { filterState.selectedCountryCode }
        )
    }

    ListingDetailScreen(
        listing = listing,
        isSaved = listing.id in savedIds,
        isOwnListing = listing.sellerId == currentUserId,
        availablePromoCredits = mySellerProfile?.promoCredits ?: 0L,
        isBusy = isBusy,
        onBack = onBack,
        onToggleSave = { viewModel.toggleSaveListing(listing) },
        onViewSeller = { sellerId, bizId ->
            onNavigateSingleTop(TradePostDestinations.storefront(sellerId, bizId))
        },
        onSendInquiry = { message, offer ->
            viewModel.startInquiry(listing, message, offer) { convId ->
                onNavigateSingleTop(TradePostDestinations.chat(convId))
            }
        },
        onEditListing = { onNavigateSingleTop(TradePostDestinations.postListing(listing.id)) },
        onPromoteListing = { tier, payOneTime ->
            viewModel.promoteListing(
                listingId = listing.id,
                tier = tier,
                payOneTime = payOneTime,
                currencyCode = listing.effectiveCurrencyCode,
                countryCode = listing.countryCode
            )
        },
        onMarkSold = { viewModel.markListingSold(listing.id) },
        onDeleteListing = { viewModel.deleteListing(listing.id, onSuccess = onBack) },
        onRenewListing = { viewModel.renewListing(listing) },
        sellerProfile = sellerProf,
        sellerReviews = sellerReviewsForDetail,
        activePlan = mySellerProfile?.planEnum ?: MonetizationPlan.FREE,
        distanceLabel = distanceLabel,
        existingConversationId = existingConvId,
        onOpenExistingChat = { convId ->
            if (previousRoute == TradePostDestinations.CHAT) {
                onBack()
            } else {
                onNavigateSingleTop(TradePostDestinations.chat(convId))
            }
        },
        isCloudSignedIn = isCloudSignedIn,
        isSigningInToCloud = isSigningInToCloud,
        onSignInWithGoogleClick = onSignInWithGoogleClick,
        currentUserId = currentUserId,
        otherSellerListings = otherSellerListings,
        relatedListings = relatedListings,
        commentsState = viewedListingCommentsState,
        escrowOrder = activeEscrow,
        onSelectCategoryJump = { category ->
            viewModel.selectCategory(category)
            onJumpToCategory(category)
        },
        onCategoryPathJump = { l1, l2, l3, l4 ->
            viewModel.jumpToCategoryPath(l1, l2, l3, l4)
            onJumpToCategory(listing.categoryEnum)
        },
        onSearchJump = { query ->
            viewModel.updateSearchQuery(query)
            onJumpToSearch(query)
        },
        onListingClick = { target ->
            onNavigateSingleTop(TradePostDestinations.listingDetail(target.id))
        },
        onPostComment = { text, kind, rating ->
            viewModel.postListingComment(listing.id, text, kind, rating)
        },
        onSubmitReport = { reason, details ->
            viewModel.submitSafetyReport(
                targetType = ReportTargetType.LISTING,
                targetId = listing.id,
                targetLabel = listing.title,
                reason = reason,
                details = details
            )
        },
        onBlockSeller = { reason ->
            viewModel.blockUser(listing.sellerId, listing.sellerName, reason, onSuccess = onBack)
        },
        onRequestEscrow = { safeZone -> viewModel.createEscrowOrder(listing, safeZone) },
        onAdvanceEscrow = { order, nextStatus -> viewModel.advanceEscrowOrder(order, nextStatus) },
        galleryPhotos = viewedListingGalleryPhotos,
        onSendInquiryWithPhoto = { message, offer, photoUrl ->
            viewModel.startInquiry(listing, message, offer, photoUrl) { convId ->
                onNavigateSingleTop(TradePostDestinations.chat(convId))
            }
        },
        onDuplicateListing = {
            onNavigateSingleTop(TradePostDestinations.postListing(duplicateId = listing.id))
        },
        onSellOneUnit = {
            viewModel.sellOneOrMarkSold(listing.id)
        },
        onClaimBoostGuarantee = {
            viewModel.claimBoostGuaranteeRefund(listing.id)
        },
        onSpecChipClick = { key, value ->
            viewModel.clearAllFilters()
            if (!listing.categorySelection.isEmpty) {
                viewModel.selectCategoryPath(
                    listing.categorySelection.level1,
                    listing.categorySelection.level2,
                    listing.categorySelection.level3,
                    listing.categorySelection.level4
                )
            } else {
                viewModel.selectCategory(listing.categoryEnum)
            }
            viewModel.toggleAttributeFilter(key, value)
            onJumpToCategory(listing.categoryEnum)
        },
        onGarageSaleTagClick = { tag ->
            viewModel.clearAllFilters()
            viewModel.toggleGarageSaleFilter(tag = tag, onlyGarageSale = true)
            onJumpToCategory(null)
        },
        onOpenEuCompliance = { section ->
            onNavigateSingleTop(TradePostDestinations.euCompliance(section))
        },
        businessPage = sellerBusinessPage,
        isFollowingSeller = listing.sellerId in followedSellerIds,
        onToggleFollowSeller = {
            viewModel.toggleFollowSeller(listing.sellerId, listing.sellerName)
        },
        onSendMeetupCheckIn = { order, message ->
            viewModel.sendMeetupCheckIn(
                listing = listing,
                orderBuyerId = order.buyerId,
                orderSellerId = order.sellerId,
                message = message
            )
        }
    )
}

@Composable
internal fun PostListingRoute(
    editId: String?,
    duplicateId: String?,
    viewModel: MarketplaceViewModel,
    aiViewModel: AiViewModel,
    onBack: () -> Unit,
    initialSharedPhotoUris: List<String> = emptyList(),
    onConsumeSharedPhotos: () -> Unit = {}
) {
    LaunchedEffect(editId, duplicateId) {
        aiViewModel.clearListingAnalysis()
        aiViewModel.clearVisualCondition()
        aiViewModel.clearListingSafetyCheck()
        aiViewModel.clearPhotoAssistance()
        aiViewModel.clearItemValuation()
        aiViewModel.clearListingDescription()
        aiViewModel.clearSnapSplit()
    }
    DisposableEffect(Unit) {
        onDispose {
            aiViewModel.clearListingAnalysis()
            aiViewModel.clearVisualCondition()
            aiViewModel.clearListingSafetyCheck()
            aiViewModel.clearPhotoAssistance()
            aiViewModel.clearItemValuation()
            aiViewModel.clearListingDescription()
            aiViewModel.clearSnapSplit()
        }
    }

    val activeListingsState by viewModel.activeListingsState.collectAsStateWithLifecycle()
    val myListingsState by viewModel.myListingsState.collectAsStateWithLifecycle()
    val mySellerProfile by viewModel.mySellerProfile.collectAsStateWithLifecycle()
    val myBusinessPage by viewModel.myBusinessPage.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val savedListingDraft by viewModel.savedListingDraft.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val aiListingAnalysisState by aiViewModel.listingAnalysisState.collectAsStateWithLifecycle()
    val visualConditionState by aiViewModel.visualConditionState.collectAsStateWithLifecycle()
    val listingSafetyState by aiViewModel.listingSafetyState.collectAsStateWithLifecycle()
    val onDevicePhotoReports by aiViewModel.onDevicePhotoReportsState.collectAsStateWithLifecycle()
    val photoAssistanceState by aiViewModel.photoAssistanceState.collectAsStateWithLifecycle()
    val itemValuationState by aiViewModel.itemValuationState.collectAsStateWithLifecycle()
    val listingDescriptionState by aiViewModel.listingDescriptionState.collectAsStateWithLifecycle()
    val snapSplitState by aiViewModel.snapSplitState.collectAsStateWithLifecycle()

    val allActive = remember(activeListingsState) {
        (activeListingsState as? UiState.Success)?.data.orEmpty().filter {
            it.effectiveStatusEnum() in listOf(ListingStatus.ACTIVE, ListingStatus.RESERVED)
        }
    }
    val myList = (myListingsState as? UiState.Success)?.data.orEmpty()
    val existing = if (editId != null) myList.firstOrNull { it.id == editId } else null
    val duplicateFrom = if (existing == null && duplicateId != null) myList.firstOrNull { it.id == duplicateId } else null
    val sourceRegionListing = existing ?: duplicateFrom
    val otherSellerPhotoRefs = remember(myList, existing?.id) {
        myList.filter { it.id != existing?.id }.flatMap { it.photoUrls }
    }
    val existingGarageSaleTags = remember(myList, existing?.id) {
        myList.filter {
            it.id != existing?.id &&
                it.hasGarageSale &&
                it.effectiveStatusEnum() in listOf(ListingStatus.ACTIVE, ListingStatus.RESERVED)
        }.groupingBy { it.garageSaleTag.trim() }.eachCount()
    }

    val defaultRegion = remember(
        sourceRegionListing,
        mySellerProfile,
        filterState.selectedCountryCode,
        filterState.selectedState,
        filterState.selectedCity,
        filterState.selectedLocality
    ) {
        if (sourceRegionListing != null) {
            RegionSelection.fromFields(
                countryCode = sourceRegionListing.countryCode,
                countryName = sourceRegionListing.countryName,
                state = sourceRegionListing.state,
                city = sourceRegionListing.city,
                locality = sourceRegionListing.locality,
                fallbackLocationName = sourceRegionListing.locationName
            )
        } else {
            RegionSelection.fromFields(
                countryCode = filterState.selectedCountryCode ?: mySellerProfile?.countryCode,
                countryName = mySellerProfile?.countryName,
                state = filterState.selectedState ?: mySellerProfile?.state,
                city = filterState.selectedCity ?: mySellerProfile?.city,
                locality = filterState.selectedLocality ?: mySellerProfile?.locality,
                fallbackLocationName = mySellerProfile?.neighborhood,
                fallbackCountryCode = filterState.selectedCountryCode ?: MarketplaceRegions.defaultCountryCode()
            )
        }
    }

    PostListingScreen(
        existingListing = existing,
        duplicateFrom = duplicateFrom,
        defaultNeighborhood = mySellerProfile?.neighborhood ?: defaultRegion.locationName,
        availablePromoCredits = mySellerProfile?.promoCredits ?: 0L,
        isBusy = isBusy,
        isBusinessAccount = mySellerProfile?.accountTypeEnum == com.example.model.AccountType.BUSINESS || (myBusinessPage?.active == true),
        businessAddress = myBusinessPage?.businessAddress.orEmpty(),
        businessHours = myBusinessPage?.hoursText.orEmpty(),
        onBack = onBack,
        onPublishNew = { title, desc, cat, price, pt, loc, attrs, tags, tier, payOneTime, lat, lon, region, photoUrls, safeZone, buyerProt ->
            viewModel.createListing(
                title = title,
                description = desc,
                category = cat,
                price = price,
                priceType = pt,
                locationName = loc,
                attributes = attrs,
                tags = tags,
                promotionTier = tier,
                payOneTime = payOneTime,
                latitude = lat,
                longitude = lon,
                countryCode = region.countryCode,
                countryName = region.countryName,
                state = region.state,
                city = region.city,
                locality = region.locality,
                currencyCode = MarketplaceRegions.currencyCodeForCountry(region.countryCode),
                photoUrls = photoUrls,
                safeZoneName = safeZone,
                buyerProtectionEnabled = buyerProt,
                onSuccess = { onBack() }
            )
        },
        onUpdateExisting = { id, title, desc, cat, price, pt, loc, attrs, tags, st, lat, lon, region, photoUrls, safeZone, buyerProt ->
            viewModel.updateListing(
                listingId = id,
                title = title,
                description = desc,
                category = cat,
                price = price,
                priceType = pt,
                locationName = loc,
                attributes = attrs,
                tags = tags,
                status = st,
                latitude = lat,
                longitude = lon,
                countryCode = region.countryCode,
                countryName = region.countryName,
                state = region.state,
                city = region.city,
                locality = region.locality,
                currencyCode = MarketplaceRegions.currencyCodeForCountry(region.countryCode),
                photoUrls = photoUrls,
                safeZoneName = safeZone,
                buyerProtectionEnabled = buyerProt,
                onSuccess = onBack
            )
        },
        defaultRegion = defaultRegion,
        activePlan = mySellerProfile?.planEnum ?: MonetizationPlan.FREE,
        aiAnalysisState = aiListingAnalysisState,
        onAiAnalyzeListing = { t, d, c, p, currCode, currSymbol, countryName, bmp, doc ->
            aiViewModel.analyzeForListingForm(
                title = t,
                description = d,
                category = c,
                priceText = p,
                currencyCode = currCode,
                currencySymbol = currSymbol,
                countryName = countryName,
                photoBitmap = bmp,
                docBytes = doc?.bytes,
                docMimeType = doc?.mimeType
            )
        },
        onAiAnalyzeListingWithSelection = { t, d, c, sel, cc, p, currCode, currSymbol, countryName, bmp, doc ->
            aiViewModel.analyzeForListingForm(
                title = t,
                description = d,
                category = c,
                priceText = p,
                currencyCode = currCode,
                currencySymbol = currSymbol,
                countryName = countryName,
                photoBitmap = bmp,
                docBytes = doc?.bytes,
                docMimeType = doc?.mimeType,
                categorySelection = sel,
                countryCode = cc
            )
        },
        onClearAiAnalysis = aiViewModel::clearListingAnalysis,
        initialDraft = savedListingDraft,
        onSaveDraft = viewModel::saveListingDraft,
        onClearDraft = viewModel::clearListingDraft,
        listingSafetyState = listingSafetyState,
        onCheckSafetyAndDuplicates = { title, desc, cat, price, currCode, editingId ->
            aiViewModel.runDuplicateAndSafetyCheck(
                title = title,
                description = desc,
                category = cat,
                price = price,
                currencyCode = currCode,
                existingListings = allActive,
                editingListingId = editingId
            )
        },
        onClearSafetyCheck = aiViewModel::clearListingSafetyCheck,
        visualConditionState = visualConditionState,
        onInspectPhotoCondition = { bitmaps, photoKey, cond, t, d, note ->
            aiViewModel.inspectPhotoCondition(
                photoBitmaps = bitmaps,
                photoKey = photoKey,
                selectedCondition = cond,
                title = t,
                description = d,
                sellerOverrideNote = note
            )
        },
        onClearVisualCondition = aiViewModel::clearVisualCondition,
        onCheckSafetyAndDuplicatesWithPhoto = { title, desc, cat, price, currCode, editingId, cond, bmp, note ->
            aiViewModel.runDuplicateAndSafetyCheck(
                title = title,
                description = desc,
                category = cat,
                price = price,
                currencyCode = currCode,
                existingListings = allActive,
                editingListingId = editingId,
                selectedCondition = cond,
                photoBitmap = bmp,
                sellerOverrideNote = note
            )
        },
        onSubmitNewWithMeta = { title, desc, cat, price, pt, loc, attrs, tags, tier, payOneTime, lat, lon, region, photoUrls, safeZone, buyerProt, condition, expiresAt ->
            viewModel.createListing(
                title = title,
                description = desc,
                category = cat,
                price = price,
                priceType = pt,
                locationName = loc,
                attributes = attrs,
                tags = tags,
                promotionTier = tier,
                payOneTime = payOneTime,
                latitude = lat,
                longitude = lon,
                countryCode = region.countryCode,
                countryName = region.countryName,
                state = region.state,
                city = region.city,
                locality = region.locality,
                currencyCode = MarketplaceRegions.currencyCodeForCountry(region.countryCode),
                photoUrls = photoUrls,
                safeZoneName = safeZone,
                buyerProtectionEnabled = buyerProt,
                condition = condition,
                expiresAt = expiresAt,
                onSuccess = { onBack() }
            )
        },
        onSubmitExistingWithMeta = { id, title, desc, cat, price, pt, loc, attrs, tags, st, lat, lon, region, photoUrls, safeZone, buyerProt, condition, expiresAt ->
            viewModel.updateListing(
                listingId = id,
                title = title,
                description = desc,
                category = cat,
                price = price,
                priceType = pt,
                locationName = loc,
                attributes = attrs,
                tags = tags,
                status = st,
                latitude = lat,
                longitude = lon,
                countryCode = region.countryCode,
                countryName = region.countryName,
                state = region.state,
                city = region.city,
                locality = region.locality,
                currencyCode = MarketplaceRegions.currencyCodeForCountry(region.countryCode),
                photoUrls = photoUrls,
                safeZoneName = safeZone,
                buyerProtectionEnabled = buyerProt,
                condition = condition,
                expiresAt = expiresAt,
                onSuccess = onBack
            )
        },
        onDevicePhotoReports = onDevicePhotoReports,
        photoAssistanceState = photoAssistanceState,
        onRunOnDevicePhotoChecks = { refs ->
            aiViewModel.runOnDevicePhotoChecks(refs, otherSellerPhotoRefs)
        },
        onAnalyzeListingPhotos = { refs, cat, titleVal ->
            aiViewModel.analyzeListingPhotosWithAi(refs, otherSellerPhotoRefs, cat, titleVal)
        },
        onClearPhotoAssistance = aiViewModel::clearPhotoAssistance,
        comparablePriceGuidanceFor = { cat, curr, l2, cond, exId ->
            viewModel.computeComparablePriceGuidance(cat, curr, l2, cond, exId)
        },
        onEvaluatePublishModeration = { t, d, cat, priceVal, curr, edId, cond, bmp, ovNote, unconfirmedMismatch ->
            aiViewModel.evaluatePublishModeration(
                title = t,
                description = d,
                category = cat,
                price = priceVal,
                currencyCode = curr,
                existingListings = allActive,
                editingListingId = edId,
                selectedCondition = cond,
                photoBitmap = bmp,
                sellerOverrideNote = ovNote,
                unconfirmedVisualMismatch = unconfirmedMismatch
            )
        },
        onSubmitModeratedNew = { title, desc, cat, price, pt, loc, attrs, tags, tier, payOneTime, lat, lon, region, photoUrls, safeZone, buyerProt, condition, expiresAt, initialStatus, flagDetails, flagReason ->
            viewModel.createListing(
                title = title,
                description = desc,
                category = cat,
                price = price,
                priceType = pt,
                locationName = loc,
                attributes = attrs,
                tags = tags,
                promotionTier = tier,
                payOneTime = payOneTime,
                latitude = lat,
                longitude = lon,
                countryCode = region.countryCode,
                countryName = region.countryName,
                state = region.state,
                city = region.city,
                locality = region.locality,
                currencyCode = MarketplaceRegions.currencyCodeForCountry(region.countryCode),
                photoUrls = photoUrls,
                safeZoneName = safeZone,
                buyerProtectionEnabled = buyerProt,
                condition = condition,
                expiresAt = expiresAt,
                initialStatus = initialStatus,
                moderationFlagDetails = flagDetails,
                moderationReportReason = flagReason,
                onSuccess = { onBack() }
            )
        },
        onSubmitModeratedExisting = { id, title, desc, cat, price, pt, loc, attrs, tags, st, lat, lon, region, photoUrls, safeZone, buyerProt, condition, expiresAt, flagDetails, flagReason ->
            viewModel.updateListing(
                listingId = id,
                title = title,
                description = desc,
                category = cat,
                price = price,
                priceType = pt,
                locationName = loc,
                attributes = attrs,
                tags = tags,
                status = st,
                latitude = lat,
                longitude = lon,
                countryCode = region.countryCode,
                countryName = region.countryName,
                state = region.state,
                city = region.city,
                locality = region.locality,
                currencyCode = MarketplaceRegions.currencyCodeForCountry(region.countryCode),
                photoUrls = photoUrls,
                safeZoneName = safeZone,
                buyerProtectionEnabled = buyerProt,
                condition = condition,
                expiresAt = expiresAt,
                moderationFlagDetails = flagDetails,
                moderationReportReason = flagReason,
                onSuccess = onBack
            )
        },
        itemValuationState = itemValuationState,
        onEstimateItemFairPrice = aiViewModel::estimateItemFairMarketPrice,
        onClearItemValuation = aiViewModel::clearItemValuation,
        snapSplitState = snapSplitState,
        onRunSnapAndSplit = aiViewModel::runSnapAndSplit,
        onClearSnapSplit = aiViewModel::clearSnapSplit,
        onBatchPublishSnapSplit = { requests, loc, lat, lon, region, safeZone, buyerProt ->
            val currency = MarketplaceRegions.currencyCodeForCountry(region.countryCode)
            val specs = requests.map { req ->
                MarketplaceViewModel.BatchListingDraftSpec(
                    title = req.title,
                    description = req.description,
                    category = req.category,
                    condition = req.condition,
                    price = req.price,
                    photoUrls = req.photoUrls,
                    attributes = req.extractedSpecs,
                    tags = req.tags,
                    carryability = req.carryability,
                    estimatedDimensions = req.estimatedDimensions,
                    garageSaleTag = req.garageSaleTag,
                    garageSaleWindow = req.garageSaleWindow
                )
            }
            val result = viewModel.createBatchListings(
                items = specs,
                locationName = loc,
                latitude = lat,
                longitude = lon,
                countryCode = region.countryCode,
                countryName = region.countryName,
                state = region.state,
                city = region.city,
                locality = region.locality,
                currencyCode = currency,
                safeZoneName = safeZone,
                buyerProtectionEnabled = buyerProt
            )
            if (result.isSuccess) {
                onBack()
            }
            result
        },
        onSubmitModeratedNewWithExtras = { title, desc, cat, price, pt, loc, attrs, tags, tier, payOneTime, lat, lon, region, photoUrls, safeZone, buyerProt, condition, expiresAt, initialStatus, flagDetails, flagReason, extras ->
            viewModel.createListing(
                title = title,
                description = desc,
                category = cat,
                price = price,
                priceType = pt,
                locationName = loc,
                attributes = attrs,
                tags = tags,
                promotionTier = tier,
                payOneTime = payOneTime,
                latitude = lat,
                longitude = lon,
                countryCode = region.countryCode,
                countryName = region.countryName,
                state = region.state,
                city = region.city,
                locality = region.locality,
                currencyCode = MarketplaceRegions.currencyCodeForCountry(region.countryCode),
                photoUrls = photoUrls,
                safeZoneName = safeZone,
                buyerProtectionEnabled = buyerProt,
                condition = condition,
                expiresAt = expiresAt,
                initialStatus = initialStatus,
                carryability = extras.carryability,
                estimatedDimensions = extras.estimatedDimensions,
                garageSaleTag = extras.garageSaleTag,
                garageSaleWindow = extras.garageSaleWindow,
                availableCount = extras.availableCount,
                moderationFlagDetails = flagDetails,
                moderationReportReason = flagReason,
                onSuccess = { onBack() }
            )
        },
        onSubmitModeratedExistingWithExtras = { id, title, desc, cat, price, pt, loc, attrs, tags, st, lat, lon, region, photoUrls, safeZone, buyerProt, condition, expiresAt, flagDetails, flagReason, extras ->
            viewModel.updateListing(
                listingId = id,
                title = title,
                description = desc,
                category = cat,
                price = price,
                priceType = pt,
                locationName = loc,
                attributes = attrs,
                tags = tags,
                status = st,
                latitude = lat,
                longitude = lon,
                countryCode = region.countryCode,
                countryName = region.countryName,
                state = region.state,
                city = region.city,
                locality = region.locality,
                currencyCode = MarketplaceRegions.currencyCodeForCountry(region.countryCode),
                photoUrls = photoUrls,
                safeZoneName = safeZone,
                buyerProtectionEnabled = buyerProt,
                condition = condition,
                expiresAt = expiresAt,
                carryability = extras.carryability,
                estimatedDimensions = extras.estimatedDimensions,
                garageSaleTag = extras.garageSaleTag,
                garageSaleWindow = extras.garageSaleWindow,
                availableCount = extras.availableCount,
                moderationFlagDetails = flagDetails,
                moderationReportReason = flagReason,
                onSuccess = onBack
            )
        },
        existingGarageSaleTags = existingGarageSaleTags,
        listingDescriptionState = listingDescriptionState,
        onGenerateListingDescription = aiViewModel::generateListingDescriptionFromRefs,
        onClearListingDescription = aiViewModel::clearListingDescription,
        onEstimateItemFairPriceFromRefs = aiViewModel::estimateItemFairMarketPriceFromRefs,
        onInspectPhotoConditionFromRefs = aiViewModel::inspectPhotoConditionFromRefs,
        onAnalyzeCoverPhotoFromRef = { photoRef, t, d, c, sel, cc, p, currCode, currSymbol, countryName ->
            aiViewModel.analyzeCoverPhotoForListingForm(
                photoRef = photoRef,
                title = t,
                description = d,
                category = c,
                priceText = p,
                currencyCode = currCode,
                currencySymbol = currSymbol,
                countryName = countryName,
                categorySelection = sel,
                countryCode = cc
            )
        },
        onCheckSafetyAndDuplicatesFromRef = { photoRef, t, d, cat, price, currCode, editingId, cond, note ->
            aiViewModel.runDuplicateAndSafetyCheckFromRef(
                photoRef = photoRef,
                title = t,
                description = d,
                category = cat,
                price = price,
                currencyCode = currCode,
                existingListings = allActive,
                editingListingId = editingId,
                selectedCondition = cond,
                sellerOverrideNote = note
            )
        },
        onEvaluatePublishModerationFromRef = { photoRef, t, d, cat, priceVal, curr, edId, cond, ovNote, unconfirmedMismatch ->
            aiViewModel.evaluatePublishModerationFromRef(
                photoRef = photoRef,
                title = t,
                description = d,
                category = cat,
                price = priceVal,
                currencyCode = curr,
                existingListings = allActive,
                editingListingId = edId,
                selectedCondition = cond,
                sellerOverrideNote = ovNote,
                unconfirmedVisualMismatch = unconfirmedMismatch
            )
        },
        onRunSnapAndSplitFromRefs = aiViewModel::runSnapAndSplitFromRefs,
        initialSharedPhotoUris = initialSharedPhotoUris,
        onConsumeSharedPhotos = onConsumeSharedPhotos
    )
}

@Composable
internal fun StorefrontRoute(
    sellerId: String,
    bizId: String?,
    viewModel: MarketplaceViewModel,
    aiViewModel: AiViewModel,
    currentUserId: String,
    onBack: () -> Unit,
    onNavigateSingleTop: (String) -> Unit
) {
    LaunchedEffect(sellerId, bizId) {
        viewModel.loadSellerAndBusiness(sellerId, bizId)
        aiViewModel.clearSellerTrustSummary()
    }

    val activeListingsState by viewModel.activeListingsState.collectAsStateWithLifecycle()
    val activeBusinessesState by viewModel.activeBusinessesState.collectAsStateWithLifecycle()
    val allSellersMap by viewModel.allSellersMap.collectAsStateWithLifecycle()
    val viewedSellerProfile by viewModel.viewedSellerProfile.collectAsStateWithLifecycle()
    val viewedBusinessPage by viewModel.viewedBusinessPage.collectAsStateWithLifecycle()
    val viewedProfileReviewsState by viewModel.viewedProfileReviewsState.collectAsStateWithLifecycle()
    val savedIds by viewModel.savedListingIds.collectAsStateWithLifecycle()
    val followedSellerIds by viewModel.followedSellerIds.collectAsStateWithLifecycle()
    val eligibleReviewOrdersBySeller by viewModel.eligibleReviewOrdersBySeller.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val aiSellerTrustState by aiViewModel.sellerTrustState.collectAsStateWithLifecycle()

    val allActive = (activeListingsState as? UiState.Success)?.data.orEmpty().filter {
        it.effectiveStatusEnum() in listOf(ListingStatus.ACTIVE, ListingStatus.RESERVED)
    }
    val sellerListings = remember(allActive, sellerId) {
        allActive.filter { it.sellerId == sellerId }
    }
    val allBusinesses = (activeBusinessesState as? UiState.Success)?.data.orEmpty()
    val matchedBiz = viewedBusinessPage?.takeIf { it.ownerId == sellerId }
        ?: allBusinesses.firstOrNull { it.ownerId == sellerId }
    val matchedSeller = allSellersMap[sellerId] ?: viewedSellerProfile?.takeIf { it.userId == sellerId }
    val targetLat = matchedSeller?.latitude ?: matchedBiz?.latitude ?: sellerListings.firstOrNull()?.latitude
    val targetLon = matchedSeller?.longitude ?: matchedBiz?.longitude ?: sellerListings.firstOrNull()?.longitude
    val distanceLabel = remember(
        filterState.userLatitude,
        filterState.userLongitude,
        filterState.selectedCountryCode,
        targetLat,
        targetLon,
        matchedSeller?.countryCode,
        matchedBiz?.countryCode
    ) {
        LocationHelper.computeDistanceLabel(
            fromLat = filterState.userLatitude,
            fromLon = filterState.userLongitude,
            toLat = targetLat,
            toLon = targetLon,
            countryCode = matchedSeller?.countryCode ?: matchedBiz?.countryCode ?: filterState.selectedCountryCode
        )
    }

    BusinessStorefrontScreen(
        businessPage = matchedBiz,
        sellerNameFallback = matchedSeller?.displayName
            ?: sellerListings.firstOrNull()?.sellerName
            ?: "Local Seller",
        sellerNeighborhoodFallback = matchedSeller?.formattedLocation
            ?: sellerListings.firstOrNull()?.formattedLocation
            ?: "Neighborhood",
        sellerBioFallback = matchedSeller?.bio ?: "Active local marketplace member.",
        sellerListings = sellerListings,
        savedIds = savedIds,
        currentUserId = currentUserId,
        onBack = onBack,
        onListingClick = { listing ->
            onNavigateSingleTop(TradePostDestinations.listingDetail(listing.id))
        },
        onToggleSave = viewModel::toggleSaveListing,
        sellerProfile = matchedSeller,
        reviewsState = viewedProfileReviewsState,
        isBusy = isBusy,
        distanceLabel = distanceLabel,
        eligibleOrders = eligibleReviewOrdersBySeller[sellerId].orEmpty(),
        onSubmitReview = { orderId, rating, sentiment, comment ->
            viewModel.submitProfileReview(
                targetUserId = sellerId,
                orderId = orderId,
                rating = rating,
                sentiment = sentiment,
                comment = comment
            )
        },
        onSubmitReviewWithReason = { orderId, rating, sentiment, comment, reasonTag ->
            viewModel.submitProfileReview(
                targetUserId = sellerId,
                orderId = orderId,
                rating = rating,
                sentiment = sentiment,
                comment = comment,
                reasonTag = reasonTag
            )
        },
        sellerTrustState = aiSellerTrustState,
        onRequestAiTrustSummary = { sName, accType, verified, pos, neg, comments ->
            aiViewModel.summarizeSellerTrust(
                sellerName = sName,
                accountTypeLabel = accType,
                verified = verified,
                positiveCount = pos,
                negativeCount = neg,
                reviewComments = comments
            )
        },
        onSendBundleInquiry = { anchorListing, message, offerAmount ->
            viewModel.startInquiry(anchorListing, message, offerAmount) { convId ->
                onNavigateSingleTop(TradePostDestinations.chat(convId))
            }
        },
        isFollowing = sellerId in followedSellerIds,
        onToggleFollow = {
            val sellerLabel = matchedBiz?.businessName ?: matchedSeller?.displayName ?: "Seller"
            viewModel.toggleFollowSeller(sellerId, sellerLabel)
        }
    )
}

@Composable
internal fun ChatRoute(
    conversationId: String,
    viewModel: MarketplaceViewModel,
    aiViewModel: AiViewModel,
    currentUserId: String,
    isCloudSignedIn: Boolean,
    isSigningInToCloud: Boolean,
    onSignInWithGoogleClick: () -> Unit,
    onBack: () -> Unit,
    onNavigateSingleTop: (String) -> Unit
) {
    DisposableEffect(conversationId) {
        viewModel.setActiveConversation(conversationId)
        onDispose { viewModel.clearActiveConversation(conversationId) }
    }

    val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val activeConversationState by viewModel.activeConversationState.collectAsStateWithLifecycle()
    val activeMessagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()
    val isSendingMessage by viewModel.isSendingMessage.collectAsStateWithLifecycle()
    val activeListingsState by viewModel.activeListingsState.collectAsStateWithLifecycle()
    val myListingsState by viewModel.myListingsState.collectAsStateWithLifecycle()
    val allSellersMap by viewModel.allSellersMap.collectAsStateWithLifecycle()
    val escrowOrdersState by viewModel.escrowOrdersState.collectAsStateWithLifecycle()
    val aiTranslateState by aiViewModel.translateState.collectAsStateWithLifecycle()
    val aiTranslatedMessages by aiViewModel.translatedMessages.collectAsStateWithLifecycle()
    val aiTranslatingMessageIds by aiViewModel.translatingMessageIds.collectAsStateWithLifecycle()

    val convs = (conversationsState as? UiState.Success)?.data.orEmpty()
    val directConversation = (activeConversationState as? UiState.Success)?.data?.takeIf { it.id == conversationId }
    val conversation = directConversation ?: convs.firstOrNull { it.id == conversationId }

    if (conversation == null) {
        val activeError = (activeConversationState as? UiState.Error)?.message
        val isLoading = activeConversationState is UiState.Loading ||
            (activeError == null && conversationsState is UiState.Loading)
        FallbackTopBarScreen(
            title = "Messages",
            message = activeError ?: if (isLoading) "Loading conversation..." else "Conversation not found.",
            isLoading = isLoading,
            onBack = {
                viewModel.clearActiveConversation(conversationId)
                onBack()
            }
        )
        return
    }

    LaunchedEffect(conversation.id, conversation.lastMessageText, conversation.unreadCountFor(currentUserId)) {
        viewModel.markConversationRead(conversation)
    }

    val counterpartId = if (conversation.buyerId == currentUserId) conversation.sellerId else conversation.buyerId
    val counterpartName = if (conversation.buyerId == currentUserId) conversation.sellerName else conversation.buyerName
    val activeList = (activeListingsState as? UiState.Success)?.data.orEmpty()
    val myList = (myListingsState as? UiState.Success)?.data.orEmpty()
    val matchedListing = remember(activeList, myList, conversation.listingId) {
        activeList.firstOrNull { it.id == conversation.listingId }
            ?: myList.firstOrNull { it.id == conversation.listingId }
    }
    val activeEscrow = remember(escrowOrdersState, conversation.listingId, currentUserId) {
        (escrowOrdersState as? UiState.Success)?.data
            ?.filter {
                it.listingId == conversation.listingId &&
                    (it.buyerId == currentUserId || it.sellerId == currentUserId)
            }
            ?.sortedByDescending { if (it.statusEnum != EscrowStatus.CANCELLED) 1 else 0 }
            ?.firstOrNull()
    }

    val activeBusinessesState by viewModel.activeBusinessesState.collectAsStateWithLifecycle()
    val matchedBusinessPage = remember(activeBusinessesState, matchedListing?.businessId, conversation.sellerId) {
        val list = (activeBusinessesState as? UiState.Success)?.data.orEmpty()
        val bizId = matchedListing?.businessId
        list.firstOrNull { !bizId.isNullOrBlank() && it.id == bizId }
            ?: list.firstOrNull { it.ownerId == conversation.sellerId }
    }

    ChatThreadScreen(
        conversation = conversation,
        messagesState = activeMessagesState,
        currentUserId = currentUserId,
        onBack = {
            viewModel.clearActiveConversation(conversationId)
            onBack()
        },
        onViewListing = { listingId ->
            onNavigateSingleTop(TradePostDestinations.listingDetail(listingId))
        },
        onSendMessage = { text, offer -> viewModel.sendMessage(conversation, text, offer) },
        translateState = aiTranslateState,
        onTranslateText = { text, lang ->
            aiViewModel.transcribeOrTranslate(
                inputText = text,
                audioBytes = null,
                audioMimeType = null,
                targetLanguage = lang
            )
        },
        counterpartProfile = allSellersMap[counterpartId],
        listing = matchedListing,
        businessPage = matchedBusinessPage,
        isCloudSignedIn = isCloudSignedIn,
        isSending = isSendingMessage,
        onSendWithResult = { text, offer, onSent ->
            viewModel.sendMessage(conversation, text, offer, onSuccess = onSent)
        },
        onClearTranslateState = aiViewModel::clearTranslateState,
        onViewSellerProfile = { sellerId, bizId ->
            onNavigateSingleTop(TradePostDestinations.storefront(sellerId, bizId))
        },
        isSigningInToCloud = isSigningInToCloud,
        onSignInWithGoogleClick = onSignInWithGoogleClick,
        activeEscrowOrder = activeEscrow,
        onTranslateAudio = { bytes, mime, lang ->
            aiViewModel.transcribeOrTranslate(
                inputText = "",
                audioBytes = bytes,
                audioMimeType = mime,
                targetLanguage = lang
            )
        },
        onAdvanceEscrow = { order, next -> viewModel.advanceEscrowOrder(order, next) },
        onReportChat = { reason, details ->
            viewModel.submitSafetyReport(
                targetType = ReportTargetType.MESSAGE,
                targetId = conversation.id,
                targetLabel = conversation.listingTitle,
                reason = reason,
                details = details
            )
        },
        onBlockUser = { reason ->
            viewModel.blockUser(counterpartId, counterpartName, reason) {
                viewModel.clearActiveConversation(conversationId)
                onBack()
            }
        },
        translatedMessages = aiTranslatedMessages,
        translatingMessageIds = aiTranslatingMessageIds,
        onTranslateMessageBubble = aiViewModel::translateMessageBubble,
        onUpdateListingStatus = if (matchedListing != null) {
            { nextStatus -> viewModel.toggleListingStatus(matchedListing.id, nextStatus) }
        } else null,
        onSendWithPhotoResult = { text, offer, photoUrl, onSent ->
            viewModel.sendMessage(conversation, text, offer, photoUrl, onSuccess = onSent)
        }
    )
}

@Composable
internal fun AiStudioRoute(
    initialTab: AiStudioTab,
    initialQuery: String,
    viewModel: MarketplaceViewModel,
    aiViewModel: AiViewModel,
    onBack: () -> Unit,
    onNavigateSingleTop: (String) -> Unit
) {
    val activeListingsState by viewModel.activeListingsState.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val mySellerProfile by viewModel.mySellerProfile.collectAsStateWithLifecycle()
    val aiChatMessages by aiViewModel.chatMessages.collectAsStateWithLifecycle()
    val aiChatState by aiViewModel.chatState.collectAsStateWithLifecycle()
    val aiSmartMatchState by aiViewModel.smartMatchState.collectAsStateWithLifecycle()
    val aiGroundedState by aiViewModel.groundedState.collectAsStateWithLifecycle()
    val aiDocAnalysisState by aiViewModel.docAnalysisState.collectAsStateWithLifecycle()
    val aiTranslateState by aiViewModel.translateState.collectAsStateWithLifecycle()
    val aiImageGenState by aiViewModel.imageGenState.collectAsStateWithLifecycle()
    val aiValuationState by aiViewModel.valuationState.collectAsStateWithLifecycle()
    val aiMeetupAgentState by aiViewModel.meetupAgentState.collectAsStateWithLifecycle()
    val aiSvgFlyerState by aiViewModel.svgFlyerState.collectAsStateWithLifecycle()
    val deepResearchState by aiViewModel.deepResearchState.collectAsStateWithLifecycle()
    val deepResearchProgress by aiViewModel.deepResearchProgress.collectAsStateWithLifecycle()
    val deepResearchDetailedProgress by aiViewModel.deepResearchDetailedProgress.collectAsStateWithLifecycle()
    val deepResearchPlanState by aiViewModel.deepResearchPlanState.collectAsStateWithLifecycle()
    val searchAgentMessages by aiViewModel.searchAgentMessages.collectAsStateWithLifecycle()
    val searchAgentState by aiViewModel.searchAgentState.collectAsStateWithLifecycle()
    val sortScoreDecideState by aiViewModel.sortScoreDecideState.collectAsStateWithLifecycle()
    val itemValuationState by aiViewModel.itemValuationState.collectAsStateWithLifecycle()

    val allActive = remember(activeListingsState) {
        (activeListingsState as? UiState.Success)?.data.orEmpty().filter {
            it.effectiveStatusEnum() in listOf(ListingStatus.ACTIVE, ListingStatus.RESERVED)
        }
    }
    val activeCountryCode = filterState.selectedCountryCode
        ?: mySellerProfile?.countryCode?.ifBlank { null }
        ?: MarketplaceRegions.defaultCountryCode()
    val activeCountry = MarketplaceRegions.findCountry(activeCountryCode)
    val activeCountryName = activeCountry?.name ?: MarketplaceRegions.defaultCountry().name
    val activeCurrencyCode = activeCountry?.currencyCode
        ?: MarketplaceRegions.currencyCodeForCountry(activeCountryCode)
    val activeCurrencySymbol = MarketplaceRegions.currencySymbolFor(activeCurrencyCode, activeCountryCode)

    AiAssistantScreen(
        activeListings = allActive,
        userLatitude = filterState.userLatitude,
        userLongitude = filterState.userLongitude,
        chatMessages = aiChatMessages,
        chatState = aiChatState,
        smartMatchState = aiSmartMatchState,
        groundedState = aiGroundedState,
        docAnalysisState = aiDocAnalysisState,
        translateState = aiTranslateState,
        imageGenState = aiImageGenState,
        initialTab = initialTab,
        initialQuery = initialQuery,
        onBack = onBack,
        onListingClick = { listing ->
            onNavigateSingleTop(TradePostDestinations.listingDetail(listing.id))
        },
        onSendChat = { msg -> aiViewModel.sendChatMessage(msg, allActive) },
        onClearChat = aiViewModel::clearChat,
        onRunSmartMatch = { q -> aiViewModel.runSmartMatch(q, allActive) },
        onRunGroundedQuery = { q, useMaps ->
            aiViewModel.runGroundedSearchOrMaps(
                query = q,
                useMapsGrounding = useMaps,
                latitude = filterState.userLatitude,
                longitude = filterState.userLongitude
            )
        },
        onAnalyzeDocOrPhoto = { prompt, bmp, doc ->
            aiViewModel.analyzeDocumentOrPhoto(
                prompt = prompt,
                photoBitmap = bmp,
                docBytes = doc?.bytes,
                docMimeType = doc?.mimeType
            )
        },
        onTranscribeOrTranslate = { text, audio, lang ->
            aiViewModel.transcribeOrTranslate(
                inputText = text,
                audioBytes = audio?.bytes,
                audioMimeType = audio?.mimeType,
                targetLanguage = lang
            )
        },
        onGenerateImage = { prompt, refBmp -> aiViewModel.generateOrEditImage(prompt, refBmp) },
        onClearGeneratedImage = aiViewModel::clearGeneratedImage,
        activeCountryName = activeCountryName,
        activeCurrencyCode = activeCurrencyCode,
        activeCurrencySymbol = activeCurrencySymbol,
        valuationState = aiValuationState,
        meetupAgentState = aiMeetupAgentState,
        svgFlyerState = aiSvgFlyerState,
        onRunDeepValuation = { itemQuery, countryName, currencyCode, currencySymbol ->
            aiViewModel.runDeepValuationResearch(
                itemQuery = itemQuery,
                countryName = countryName,
                currencyCode = currencyCode,
                currencySymbol = currencySymbol
            )
        },
        onRunMeetupAgent = { locationLabel, categoryName ->
            aiViewModel.findSafeMeetupAndRoute(
                locationLabel = locationLabel,
                categoryName = categoryName,
                latitude = filterState.userLatitude,
                longitude = filterState.userLongitude
            )
        },
        onGenerateSvgFlyer = aiViewModel::generateEditableSvgFlyer,
        onUpdateSvgLayer = { id, newText, newFill -> aiViewModel.updateSvgLayer(id, newText, newFill) },
        deepResearchState = deepResearchState,
        deepResearchProgress = deepResearchProgress,
        deepResearchDetailedProgress = deepResearchDetailedProgress,
        deepResearchPlanState = deepResearchPlanState,
        onPlanDeepResearch = aiViewModel::planDeepResearch,
        onUpdateResearchPlanAngles = aiViewModel::updateResearchPlanAngles,
        onClearResearchPlan = aiViewModel::clearResearchPlan,
        onRunDeepResearch = aiViewModel::runAutonomousDeepResearch,
        onCancelDeepResearch = aiViewModel::cancelDeepResearch,
        onClearDeepResearch = aiViewModel::clearDeepResearch,
        searchAgentMessages = searchAgentMessages,
        searchAgentState = searchAgentState,
        onSendSearchAgentQuery = aiViewModel::sendSearchAgentMessage,
        onClearSearchAgent = aiViewModel::clearSearchAgent,
        sortScoreDecideState = sortScoreDecideState,
        onRunSortScoreDecide = aiViewModel::runSortScoreDecide,
        onClearSortScoreDecide = aiViewModel::clearSortScoreDecide,
        activeCountryCode = activeCountryCode,
        itemValuationState = itemValuationState,
        onRunItemValuation = { itemTitle, itemDesc, itemCat, itemCond, bmp ->
            aiViewModel.estimateItemFairMarketPrice(
                title = itemTitle,
                description = itemDesc,
                category = itemCat,
                claimedCondition = itemCond,
                locationLabel = activeCountryName,
                countryName = activeCountryName,
                currencyCode = activeCurrencyCode,
                currencySymbol = activeCurrencySymbol,
                photoBitmaps = listOfNotNull(bmp)
            )
        },
        onClearItemValuation = aiViewModel::clearItemValuation
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FallbackTopBarScreen(
    title: String,
    message: String,
    isLoading: Boolean,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator()
            } else {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
internal fun EuComplianceRoute(
    initialSection: EuPolicySection,
    context: Context,
    viewModel: MarketplaceViewModel,
    onBack: () -> Unit,
    onOpenStudioAccountControls: () -> Unit
) {
    val consentPrefs by viewModel.euConsentPrefs.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val mySellerProfile by viewModel.mySellerProfile.collectAsStateWithLifecycle()
    val activeCountryCode = filterState.selectedCountryCode
        ?: mySellerProfile?.countryCode?.ifBlank { null }
        ?: MarketplaceRegions.defaultCountryCode()

    EuComplianceScreen(
        initialSection = initialSection,
        activeCountryCode = activeCountryCode,
        consentPrefs = consentPrefs,
        onBack = onBack,
        onSelectComplianceCountry = viewModel::updateComplianceCountryOverride,
        onUpdateConsent = viewModel::updateEuConsentPrefs,
        onAcknowledgePolicies = viewModel::acknowledgeEuPolicies,
        onExportMyData = {
            val payload = viewModel.buildUserDataExportJson()
            runCatching {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/json"
                    putExtra(Intent.EXTRA_SUBJECT, "LocalTrust My Data Export")
                    putExtra(Intent.EXTRA_TEXT, payload)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Export My LocalTrust Data"))
            }.onFailure {
                viewModel.showStatusMessage("Unable to open share sheet for data export.")
            }
        },
        onOpenStudioAccountControls = onOpenStudioAccountControls
    )
}

@Composable
internal fun AdminConsoleRoute(
    initialTab: AdminConsoleTab,
    viewModel: MarketplaceViewModel,
    onBack: () -> Unit,
    onNavigateSingleTop: (String) -> Unit
) {
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val mySellerProfile by viewModel.mySellerProfile.collectAsStateWithLifecycle()
    val moderationReportsState by viewModel.moderationReportsState.collectAsStateWithLifecycle()
    val moderationVerificationRequestsState by viewModel.moderationVerificationRequestsState.collectAsStateWithLifecycle()
    val moderationDisputedOrdersState by viewModel.moderationDisputedOrdersState.collectAsStateWithLifecycle()
    val adminAdvertisingCampaignsState by viewModel.adminAdvertisingCampaignsState.collectAsStateWithLifecycle()

    val activeCountry = filterState.selectedCountryCode
        ?: mySellerProfile?.countryCode?.ifBlank { null }
        ?: MarketplaceRegions.defaultCountryCode()
    val activeCurrency = MarketplaceRegions.currencyCodeForCountry(activeCountry)

    AdminConsoleScreen(
        isAdmin = isAdmin,
        isBusy = isBusy,
        activeCurrency = activeCurrency,
        initialTab = initialTab,
        moderationReportsState = moderationReportsState,
        moderationVerificationRequestsState = moderationVerificationRequestsState,
        moderationDisputedOrdersState = moderationDisputedOrdersState,
        adminAdvertisingCampaignsState = adminAdvertisingCampaignsState,
        onBack = onBack,
        onInspectListing = { listingId ->
            onNavigateSingleTop(TradePostDestinations.listingDetail(listingId))
        },
        onReviewSafetyReport = viewModel::reviewSafetyReport,
        onModerateReportedListing = viewModel::moderateReportedListing,
        onReviewVerificationRequest = viewModel::reviewVerificationRequest,
        onResolveDisputedOrder = viewModel::resolveDisputedOrder,
        onQuoteAdvertisingCampaign = viewModel::quoteAdvertisingCampaign,
        onVerifyAdvertisingCampaignPayment = viewModel::verifyAdvertisingCampaignPayment,
        onPublishAdvertisingCampaign = viewModel::publishAdvertisingCampaign,
        onPauseAdvertisingCampaign = viewModel::pauseAdvertisingCampaign,
        onResumeAdvertisingCampaign = viewModel::resumeAdvertisingCampaign,
        onCompleteAdvertisingCampaign = viewModel::completeAdvertisingCampaign,
        onRejectAdvertisingCampaign = viewModel::rejectAdvertisingCampaign
    )
}

@Composable
internal fun SettingsRoute(
    viewModel: MarketplaceViewModel,
    isCloudSignedIn: Boolean,
    credentialManager: CredentialManager,
    context: Context,
    scope: CoroutineScope,
    onSignInWithGoogleClick: () -> Unit,
    onBack: () -> Unit,
    onNavigateSingleTop: (String) -> Unit,
    onPopToDiscover: () -> Unit,
    onOpenPhoneSignIn: (() -> Unit)? = null,
    isPhoneLinked: Boolean = false
) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val dynamicColorEnabled by viewModel.dynamicColorEnabled.collectAsStateWithLifecycle()
    val reducedMotion by viewModel.reducedMotion.collectAsStateWithLifecycle()
    val hapticsEnabled by viewModel.hapticsEnabled.collectAsStateWithLifecycle()
    val cardDensity by viewModel.cardDensity.collectAsStateWithLifecycle()
    val discoverLayoutMode by viewModel.discoverLayoutMode.collectAsStateWithLifecycle()
    val distanceUnit by viewModel.distanceUnit.collectAsStateWithLifecycle()
    val defaultSortOption by viewModel.defaultSortOption.collectAsStateWithLifecycle()
    val defaultRadiusKm by viewModel.defaultRadiusKm.collectAsStateWithLifecycle()
    val dataSaverEnabled by viewModel.dataSaverEnabled.collectAsStateWithLifecycle()
    val notificationPrefs by viewModel.notificationPrefs.collectAsStateWithLifecycle()
    val blockedUsersState by viewModel.blockedUsersState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val blockedCount = (blockedUsersState as? UiState.Success)?.data?.size ?: 0

    SettingsScreen(
        themeMode = themeMode,
        dynamicColorEnabled = dynamicColorEnabled,
        reducedMotion = reducedMotion,
        hapticsEnabled = hapticsEnabled,
        cardDensity = cardDensity,
        discoverLayoutMode = discoverLayoutMode,
        distanceUnit = distanceUnit,
        defaultSortOption = defaultSortOption,
        defaultRadiusKm = defaultRadiusKm,
        dataSaverEnabled = dataSaverEnabled,
        notificationPrefs = notificationPrefs,
        blockedUsersCount = blockedCount,
        isCloudSignedIn = isCloudSignedIn,
        isBusy = isBusy,
        onBack = onBack,
        onSelectThemeMode = viewModel::setThemeMode,
        onToggleDynamicColor = viewModel::setDynamicColorEnabled,
        onToggleReducedMotion = viewModel::setReducedMotion,
        onToggleHaptics = viewModel::setHapticsEnabled,
        onSelectCardDensity = viewModel::setCardDensity,
        onSelectDiscoverLayoutMode = viewModel::setDiscoverLayoutMode,
        onSelectDistanceUnit = viewModel::setDistanceUnit,
        onSelectDefaultSortOption = viewModel::setDefaultSortOption,
        onChangeDefaultRadiusKm = viewModel::setDefaultRadiusKm,
        onToggleDataSaver = viewModel::setDataSaverEnabled,
        onUpdateNotificationPrefs = viewModel::updateNotificationPrefs,
        onReplayTour = viewModel::replayOnboarding,
        onOpenEuCompliance = { section ->
            onNavigateSingleTop(TradePostDestinations.euCompliance(section))
        },
        onOpenPrivacyNotice = {},
        onSignInWithGoogleClick = onSignInWithGoogleClick,
        onSignOutClick = { signOut(credentialManager, scope) },
        onOpenPhoneSignIn = onOpenPhoneSignIn,
        isPhoneLinked = isPhoneLinked,
        onDeleteAccountConfirmed = {
            if (isCloudSignedIn) {
                scope.launch {
                    val user = Firebase.auth.currentUser
                    val ageMs = System.currentTimeMillis() - (user?.metadata?.lastSignInTimestamp ?: 0L)
                    if (ageMs !in 0L..240_000L) {
                        val reauth = reauthenticateWithGoogle(context, credentialManager)
                        if (reauth.isFailure) {
                            viewModel.showStatusMessage(
                                reauth.exceptionOrNull()?.localizedMessage
                                    ?: "Please verify your Google sign-in before deleting your account."
                            )
                            return@launch
                        }
                    }
                    viewModel.deleteAccountAndData(
                        isCloudAccount = true,
                        onSuccess = {
                            scope.launch {
                                clearCredentialStateSafely(credentialManager)
                                onPopToDiscover()
                            }
                        }
                    )
                }
            } else {
                viewModel.deleteAccountAndData(
                    isCloudAccount = false,
                    onSuccess = onPopToDiscover
                )
            }
        },
        onShowMessage = viewModel::showStatusMessage
    )
}

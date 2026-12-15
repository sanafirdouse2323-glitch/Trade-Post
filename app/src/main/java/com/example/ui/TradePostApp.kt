package com.example.ui

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.ai.TradePostImageLoader
import com.example.auth.clearCredentialStateSafely
import com.example.auth.onGoogleSignInClicked
import com.example.auth.reauthenticateWithGoogle
import com.example.auth.signOut
import com.example.data.GuestToCloudMigrator
import com.example.data.MarketplaceDataSource
import com.example.data.MarketplaceRepository
import com.example.data.local.LocalMarketplaceRepository
import com.example.data.local.TradePostDatabase
import com.example.data.local.UserPreferencesStore
import com.example.model.EscrowStatus
import com.example.model.MarketplaceRegions
import com.example.model.MonetizationPlan
import com.example.model.ReportTargetType
import com.example.model.formatDistance
import com.example.model.haversineDistanceKm
import com.example.ui.components.RegionSelection
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AiStudioTab
import com.example.ui.screens.BusinessDirectoryScreen
import com.example.ui.screens.BusinessStorefrontScreen
import com.example.ui.screens.ChatThreadScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.ListingDetailScreen
import com.example.ui.screens.MessagesInboxScreen
import com.example.ui.screens.PostListingScreen
import com.example.ui.screens.SellerStudioScreen
import com.example.ui.state.AiViewModel
import com.example.ui.state.MarketplaceViewModel
import com.example.ui.state.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private object Routes {
    const val DISCOVER = "discover"
    const val BUSINESSES = "businesses"
    const val MESSAGES = "messages"
    const val STUDIO = "studio"
    const val LISTING_DETAIL = "listing/{listingId}"
    const val POST_LISTING = "post?editId={editId}&duplicateId={duplicateId}"
    const val STOREFRONT = "storefront/{sellerId}?bizId={bizId}"
    const val CHAT = "chat/{conversationId}"
    const val AI_STUDIO = "ai_studio?tab={tab}&query={query}"

    fun listingDetail(id: String) = "listing/${Uri.encode(id)}"
    fun postListing(editId: String? = null, duplicateId: String? = null): String {
        val params = buildList {
            if (editId != null) add("editId=${Uri.encode(editId)}")
            if (duplicateId != null) add("duplicateId=${Uri.encode(duplicateId)}")
        }
        return if (params.isEmpty()) "post" else "post?${params.joinToString("&")}"
    }
    fun storefront(sellerId: String, bizId: String? = null) =
        if (bizId != null) "storefront/${Uri.encode(sellerId)}?bizId=${Uri.encode(bizId)}"
        else "storefront/${Uri.encode(sellerId)}"
    fun chat(conversationId: String) = "chat/${Uri.encode(conversationId)}"
    fun aiStudio(tab: AiStudioTab = AiStudioTab.CHAT, query: String = "") =
        "ai_studio?tab=${Uri.encode(tab.name)}&query=${Uri.encode(query)}"
}

private data class TopDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun TradePostApp(
    currentUserId: String,
    currentUserDisplayName: String,
    isCloudSignedIn: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    LaunchedEffect(context) {
        TradePostImageLoader.ensureInitialized(context)
    }

    val viewModel: MarketplaceViewModel = viewModel(
        key = "${currentUserId}_$isCloudSignedIn",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val dbDao = TradePostDatabase.getInstance(app).dao()
                val repo: MarketplaceDataSource = if (isCloudSignedIn) {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    MarketplaceRepository(FirebaseFirestore.getInstance(databaseId))
                } else {
                    LocalMarketplaceRepository(dbDao)
                }
                val migrator = if (isCloudSignedIn) GuestToCloudMigrator(app, dbDao) else null
                MarketplaceViewModel(
                    repository = repo,
                    currentUserId = currentUserId,
                    currentUserDisplayName = currentUserDisplayName,
                    guestMigrator = migrator,
                    preferencesStore = UserPreferencesStore(app)
                )
            }
        }
    )

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val filteredListingsState by viewModel.filteredListingsState.collectAsStateWithLifecycle()
    val activeListingsState by viewModel.activeListingsState.collectAsStateWithLifecycle()
    val myListingsState by viewModel.myListingsState.collectAsStateWithLifecycle()
    val savedListingsState by viewModel.savedListingsState.collectAsStateWithLifecycle()
    val activeBusinessesState by viewModel.activeBusinessesState.collectAsStateWithLifecycle()
    val allSellersMap by viewModel.allSellersMap.collectAsStateWithLifecycle()
    val mySellerProfile by viewModel.mySellerProfile.collectAsStateWithLifecycle()
    val myBusinessPage by viewModel.myBusinessPage.collectAsStateWithLifecycle()
    val myProfileReviewsState by viewModel.myProfileReviewsState.collectAsStateWithLifecycle()
    val viewedProfileReviewsState by viewModel.viewedProfileReviewsState.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val activeConversationState by viewModel.activeConversationState.collectAsStateWithLifecycle()
    val activeMessagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()
    val isSendingMessage by viewModel.isSendingMessage.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val savedIds by viewModel.savedListingIds.collectAsStateWithLifecycle()
    val viewedSellerProfile by viewModel.viewedSellerProfile.collectAsStateWithLifecycle()
    val viewedBusinessPage by viewModel.viewedBusinessPage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val blockedUsersState by viewModel.blockedUsersState.collectAsStateWithLifecycle()
    val blockedIds by viewModel.blockedUserIds.collectAsStateWithLifecycle()
    val verificationRequestsState by viewModel.verificationRequestsState.collectAsStateWithLifecycle()
    val checkoutReceiptsState by viewModel.checkoutReceiptsState.collectAsStateWithLifecycle()
    val escrowOrdersState by viewModel.escrowOrdersState.collectAsStateWithLifecycle()
    val eligibleReviewOrdersBySeller by viewModel.eligibleReviewOrdersBySeller.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val moderationReportsState by viewModel.moderationReportsState.collectAsStateWithLifecycle()
    val moderationVerificationRequestsState by viewModel.moderationVerificationRequestsState.collectAsStateWithLifecycle()
    val guestSyncSummary by viewModel.guestSyncSummary.collectAsStateWithLifecycle()
    val viewedListingCommentsState by viewModel.viewedListingCommentsState.collectAsStateWithLifecycle()
    val viewedListingGalleryPhotos by viewModel.viewedListingGalleryPhotos.collectAsStateWithLifecycle()
    val savedSearches by viewModel.savedSearches.collectAsStateWithLifecycle()
    val hasMoreListings by viewModel.hasMoreListings.collectAsStateWithLifecycle()

    val aiViewModel: AiViewModel = viewModel()
    val aiChatMessages by aiViewModel.chatMessages.collectAsStateWithLifecycle()
    val aiChatState by aiViewModel.chatState.collectAsStateWithLifecycle()
    val aiSmartMatchState by aiViewModel.smartMatchState.collectAsStateWithLifecycle()
    val aiGroundedState by aiViewModel.groundedState.collectAsStateWithLifecycle()
    val aiValuationState by aiViewModel.valuationState.collectAsStateWithLifecycle()
    val aiMeetupAgentState by aiViewModel.meetupAgentState.collectAsStateWithLifecycle()
    val aiListingAnalysisState by aiViewModel.listingAnalysisState.collectAsStateWithLifecycle()
    val aiDocAnalysisState by aiViewModel.docAnalysisState.collectAsStateWithLifecycle()
    val aiTranslateState by aiViewModel.translateState.collectAsStateWithLifecycle()
    val aiTranslatedMessages by aiViewModel.translatedMessages.collectAsStateWithLifecycle()
    val aiTranslatingMessageIds by aiViewModel.translatingMessageIds.collectAsStateWithLifecycle()
    val aiImageGenState by aiViewModel.imageGenState.collectAsStateWithLifecycle()
    val aiSvgFlyerState by aiViewModel.svgFlyerState.collectAsStateWithLifecycle()
    val aiSellerTrustState by aiViewModel.sellerTrustState.collectAsStateWithLifecycle()

    var openBusinessEditorTrigger by remember { mutableStateOf(false) }
    var isSigningInToCloud by remember(isCloudSignedIn) { mutableStateOf(false) }
    var cloudAuthError by remember(isCloudSignedIn) { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    fun triggerGoogleSignIn() {
        cloudAuthError = null
        isSigningInToCloud = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isSigningInToCloud = false
            },
            onAuthError = { msg ->
                isSigningInToCloud = false
                cloudAuthError = msg
            },
            scope = scope,
            onAuthCancelled = {
                isSigningInToCloud = false
            }
        )
    }

    fun computeDistanceLabel(lat: Double?, lon: Double?, countryCode: String? = null): String? {
        val uLat = filterState.userLatitude ?: return null
        val uLon = filterState.userLongitude ?: return null
        if (lat == null || lon == null) return null
        return formatDistance(
            haversineDistanceKm(uLat, uLon, lat, lon),
            MarketplaceRegions.usesKilometers(countryCode ?: filterState.selectedCountryCode)
        )
    }

    fun navigateSingleTop(route: String) {
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    val destinations = remember {
        listOf(
            TopDestination(Routes.DISCOVER, "Discover", Icons.Filled.Search, Icons.Outlined.Search),
            TopDestination(Routes.BUSINESSES, "Businesses", Icons.Filled.Storefront, Icons.Outlined.Storefront),
            TopDestination(Routes.MESSAGES, "Messages", Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat),
            TopDestination(Routes.STUDIO, "Studio", Icons.Filled.Person, Icons.Outlined.Person)
        )
    }
    val topRoutes = remember { destinations.map { it.route }.toSet() }
    val showTopChrome = currentRoute in topRoutes
    val conversationsCount = (conversationsState as? UiState.Success)?.data?.size ?: 0

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.navigationBars,
            floatingActionButton = {
                if (currentRoute == Routes.DISCOVER) {
                    FloatingActionButton(
                        onClick = { navigateSingleTop(Routes.postListing()) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_post_listing")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Post classified listing")
                    }
                }
            },
            bottomBar = {
                if (showTopChrome && !useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        navController.navigate(dest.route) {
                                            popUpTo(Routes.DISCOVER) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    DestinationIcon(
                                        dest = dest,
                                        selected = selected,
                                        badgeCount = if (dest.route == Routes.MESSAGES) conversationsCount else 0
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopChrome && useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        navController.navigate(dest.route) {
                                            popUpTo(Routes.DISCOVER) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    DestinationIcon(
                                        dest = dest,
                                        selected = selected,
                                        badgeCount = if (dest.route == Routes.MESSAGES) conversationsCount else 0
                                    )
                                },
                                label = { Text(dest.label) }
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.DISCOVER,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    composable(Routes.DISCOVER) {
                        DiscoverScreen(
                            listingsState = filteredListingsState,
                            filterState = filterState,
                            savedIds = savedIds,
                            currentUserId = currentUserId,
                            isBusy = isBusy,
                            onSearchChange = viewModel::updateSearchQuery,
                            onSelectCategory = viewModel::selectCategory,
                            onToggleAttribute = viewModel::toggleAttributeFilter,
                            onApplyFilterOptions = viewModel::updateFilterOptions,
                            onClearFilters = viewModel::clearAllFilters,
                            onListingClick = { listing ->
                                navigateSingleTop(Routes.listingDetail(listing.id))
                            },
                            onToggleSave = viewModel::toggleSaveListing,
                            onPostListingClick = { navigateSingleTop(Routes.postListing()) },
                            onSeedStarterClick = viewModel::seedStarterCatalog,
                            sellersById = allSellersMap,
                            onGpsResolved = viewModel::setGpsLocation,
                            onClearGps = viewModel::clearGpsLocation,
                            onGpsError = viewModel::showStatusMessage,
                            onOpenAiStudio = { tab, q ->
                                navigateSingleTop(Routes.aiStudio(tab, q))
                            },
                            onSelectCountry = viewModel::selectCountry,
                            onSelectState = viewModel::selectState,
                            onSelectCity = viewModel::selectCity,
                            onSelectLocality = viewModel::selectLocality,
                            onClearLocation = viewModel::clearLocationFilter,
                            onSelectCategoryL1 = viewModel::selectCategoryL1,
                            onSelectCategoryL2 = viewModel::selectCategoryL2,
                            onSelectCategoryL3 = viewModel::selectCategoryL3,
                            onSelectCategoryL4 = viewModel::selectCategoryL4,
                            onSelectCategoryPath = viewModel::selectCategoryPath,
                            onClearCategoryHierarchy = viewModel::clearCategoryHierarchy,
                            savedSearches = savedSearches,
                            hasMoreListings = hasMoreListings,
                            onLoadMore = viewModel::loadMoreListings,
                            onSaveSearch = viewModel::saveCurrentSearch,
                            onRemoveSavedSearch = viewModel::removeSavedSearch
                        )
                    }

                    composable(Routes.BUSINESSES) {
                        val allActive = (activeListingsState as? UiState.Success)?.data.orEmpty()
                        BusinessDirectoryScreen(
                            businessesState = activeBusinessesState,
                            allActiveListings = allActive,
                            hasOwnBusinessPage = myBusinessPage != null,
                            onBusinessClick = { biz ->
                                navigateSingleTop(Routes.storefront(biz.ownerId, biz.id))
                            },
                            onSetupBusinessClick = {
                                openBusinessEditorTrigger = true
                                navController.navigate(Routes.STUDIO) {
                                    popUpTo(Routes.DISCOVER) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            sellersById = allSellersMap,
                            userLatitude = filterState.userLatitude,
                            userLongitude = filterState.userLongitude,
                            filterState = filterState,
                            onSelectCountry = viewModel::selectCountry,
                            onSelectState = viewModel::selectState,
                            onSelectCity = viewModel::selectCity,
                            onSelectLocality = viewModel::selectLocality,
                            onClearLocation = viewModel::clearLocationFilter
                        )
                    }

                    composable(Routes.MESSAGES) {
                        val allActive = (activeListingsState as? UiState.Success)?.data.orEmpty()
                        val myList = (myListingsState as? UiState.Success)?.data.orEmpty()
                        val listingsById = remember(allActive, myList) {
                            (allActive + myList).associateBy { it.id }
                        }
                        MessagesInboxScreen(
                            conversationsState = conversationsState,
                            currentUserId = currentUserId,
                            onConversationClick = { conv ->
                                navigateSingleTop(Routes.chat(conv.id))
                            },
                            sellersById = allSellersMap,
                            availableListings = allActive,
                            listingsById = listingsById,
                            isCloudSignedIn = isCloudSignedIn,
                            isSigningInToCloud = isSigningInToCloud,
                            cloudAuthError = cloudAuthError,
                            onSignInWithGoogleClick = ::triggerGoogleSignIn,
                            onStartListingChat = { listing, msg, offer ->
                                viewModel.startInquiry(listing, msg, offer) { convId ->
                                    navigateSingleTop(Routes.chat(convId))
                                }
                            },
                            onBrowseDiscoverClick = {
                                navController.navigate(Routes.DISCOVER) {
                                    popUpTo(Routes.DISCOVER) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }

                    composable(Routes.STUDIO) {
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
                            onClearBusinessEditorTrigger = { openBusinessEditorTrigger = false },
                            onPostListingClick = { navigateSingleTop(Routes.postListing()) },
                            onListingClick = { listing ->
                                navigateSingleTop(Routes.listingDetail(listing.id))
                            },
                            onSavedListingClick = { listingId ->
                                navigateSingleTop(Routes.listingDetail(listingId))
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
                            onSignInWithGoogleClick = ::triggerGoogleSignIn,
                            onSignOutClick = {
                                signOut(credentialManager, scope)
                            },
                            profileReviewsState = myProfileReviewsState,
                            verificationRequestsState = verificationRequestsState,
                            checkoutReceiptsState = checkoutReceiptsState,
                            escrowOrdersState = escrowOrdersState,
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
                                navigateSingleTop(Routes.postListing(listing.id))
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
                            onDeleteListing = { listingId ->
                                viewModel.deleteListing(listingId)
                            },
                            onAdvanceEscrow = { order, nextStatus ->
                                viewModel.advanceEscrowOrder(order, nextStatus)
                            },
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
                                navigateSingleTop(Routes.postListing(duplicateId = item.id))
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
                                        if (ageMs > 240_000L) {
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
                                                    navController.popBackStack(Routes.DISCOVER, false)
                                                }
                                            }
                                        )
                                    }
                                } else {
                                    viewModel.deleteAccountAndData(
                                        isCloudAccount = false,
                                        onSuccess = {
                                            navController.popBackStack(Routes.DISCOVER, false)
                                        }
                                    )
                                }
                            }
                        )
                    }

                    composable(
                        route = Routes.LISTING_DETAIL,
                        arguments = listOf(navArgument("listingId") { type = NavType.StringType })
                    ) { entry ->
                        val listingId = entry.arguments?.getString("listingId").orEmpty()
                        val activeList = (activeListingsState as? UiState.Success)?.data.orEmpty()
                        val myList = (myListingsState as? UiState.Success)?.data.orEmpty()
                        val listing = activeList.firstOrNull { it.id == listingId }
                            ?: myList.firstOrNull { it.id == listingId }
                        LaunchedEffect(listingId, listing?.photoUrls) {
                            viewModel.loadListingComments(listingId, listing?.photoUrls.orEmpty())
                        }

                        if (listing == null) {
                            val isLoading = activeListingsState is UiState.Loading || myListingsState is UiState.Loading
                            FallbackTopBarScreen(
                                title = "Listing",
                                message = if (isLoading) "Loading listing..." else "This listing is sold, paused, or no longer available.",
                                isLoading = isLoading,
                                onBack = { navController.popBackStack() }
                            )
                        } else {
                            val sellerProf = allSellersMap[listing.sellerId]
                            val existingConvId = (conversationsState as? UiState.Success)?.data
                                ?.firstOrNull { it.listingId == listing.id && it.buyerId == currentUserId }
                                ?.id
                            val otherSellerListings = remember(activeList, listing) {
                                activeList.filter { it.sellerId == listing.sellerId && it.id != listing.id }
                            }
                            val relatedListings = remember(activeList, listing, blockedIds) {
                                activeList.filter {
                                    it.id != listing.id &&
                                        it.sellerId !in blockedIds &&
                                        (it.categoryEnum == listing.categoryEnum || it.countryCode == listing.countryCode)
                                }.take(6)
                            }
                            val activeEscrow = (escrowOrdersState as? UiState.Success)?.data
                                ?.filter {
                                    it.listingId == listing.id &&
                                        (it.buyerId == currentUserId || it.sellerId == currentUserId)
                                }
                                ?.sortedByDescending { if (it.statusEnum != EscrowStatus.CANCELLED) 1 else 0 }
                                ?.firstOrNull()
                            ListingDetailScreen(
                                listing = listing,
                                isSaved = listing.id in savedIds,
                                isOwnListing = listing.sellerId == currentUserId,
                                availablePromoCredits = mySellerProfile?.promoCredits ?: 0L,
                                isBusy = isBusy,
                                onBack = { navController.popBackStack() },
                                onToggleSave = { viewModel.toggleSaveListing(listing) },
                                onViewSeller = { sellerId, bizId ->
                                    navigateSingleTop(Routes.storefront(sellerId, bizId))
                                },
                                onSendInquiry = { message, offer ->
                                    viewModel.startInquiry(listing, message, offer) { convId ->
                                        navigateSingleTop(Routes.chat(convId))
                                    }
                                },
                                onEditListing = {
                                    navigateSingleTop(Routes.postListing(listing.id))
                                },
                                onPromoteListing = { tier, payOneTime ->
                                    viewModel.promoteListing(
                                        listingId = listing.id,
                                        tier = tier,
                                        payOneTime = payOneTime,
                                        currencyCode = listing.effectiveCurrencyCode,
                                        countryCode = listing.countryCode
                                    )
                                },
                                onMarkSold = {
                                    viewModel.markListingSold(listing.id)
                                },
                                onDeleteListing = {
                                    viewModel.deleteListing(listing.id) {
                                        navController.popBackStack()
                                    }
                                },
                                sellerProfile = sellerProf,
                                activePlan = mySellerProfile?.planEnum ?: MonetizationPlan.FREE,
                                distanceLabel = computeDistanceLabel(listing.latitude, listing.longitude, listing.countryCode),
                                existingConversationId = existingConvId,
                                onOpenExistingChat = { convId ->
                                    if (navController.previousBackStackEntry?.destination?.route == Routes.CHAT) {
                                        navController.popBackStack()
                                    } else {
                                        navigateSingleTop(Routes.chat(convId))
                                    }
                                },
                                isCloudSignedIn = isCloudSignedIn,
                                isSigningInToCloud = isSigningInToCloud,
                                onSignInWithGoogleClick = ::triggerGoogleSignIn,
                                currentUserId = currentUserId,
                                otherSellerListings = otherSellerListings,
                                relatedListings = relatedListings,
                                commentsState = viewedListingCommentsState,
                                escrowOrder = activeEscrow,
                                onSelectCategoryJump = { category ->
                                    viewModel.selectCategory(category)
                                    navController.navigate(Routes.DISCOVER) {
                                        popUpTo(Routes.DISCOVER) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onSearchJump = { query ->
                                    viewModel.updateSearchQuery(query)
                                    navController.navigate(Routes.DISCOVER) {
                                        popUpTo(Routes.DISCOVER) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onListingClick = { target ->
                                    navigateSingleTop(Routes.listingDetail(target.id))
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
                                    viewModel.blockUser(listing.sellerId, listing.sellerName, reason) {
                                        navController.popBackStack()
                                    }
                                },
                                onRequestEscrow = { safeZone ->
                                    viewModel.createEscrowOrder(listing, safeZone)
                                },
                                onAdvanceEscrow = { order, nextStatus ->
                                    viewModel.advanceEscrowOrder(order, nextStatus)
                                },
                                galleryPhotos = viewedListingGalleryPhotos,
                                onAskAiValuation = {
                                    navigateSingleTop(Routes.aiStudio(AiStudioTab.MATCH_GROUND, listing.title))
                                },
                                onAskAiMeetup = {
                                    navigateSingleTop(Routes.aiStudio(AiStudioTab.MATCH_GROUND, listing.formattedLocation))
                                }
                            )
                        }
                    }

                    composable(
                        route = Routes.POST_LISTING,
                        arguments = listOf(
                            navArgument("editId") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            },
                            navArgument("duplicateId") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            }
                        )
                    ) { entry ->
                        val editId = entry.arguments?.getString("editId")
                        val duplicateId = entry.arguments?.getString("duplicateId")
                        LaunchedEffect(editId, duplicateId) {
                            aiViewModel.clearListingAnalysis()
                        }
                        DisposableEffect(Unit) {
                            onDispose {
                                aiViewModel.clearListingAnalysis()
                            }
                        }
                        val myList = (myListingsState as? UiState.Success)?.data.orEmpty()
                        val existing = if (editId != null) myList.firstOrNull { it.id == editId } else null
                        val duplicateFrom = if (existing == null && duplicateId != null) {
                            myList.firstOrNull { it.id == duplicateId }
                        } else null
                        val sourceRegionListing = existing ?: duplicateFrom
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
                                    fallbackCountryCode = filterState.selectedCountryCode ?: "DE"
                                )
                            }
                        }

                        PostListingScreen(
                            existingListing = existing,
                            duplicateFrom = duplicateFrom,
                            defaultNeighborhood = mySellerProfile?.neighborhood ?: defaultRegion.locationName,
                            availablePromoCredits = mySellerProfile?.promoCredits ?: 0L,
                            isBusy = isBusy,
                            onBack = { navController.popBackStack() },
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
                                    buyerProtectionEnabled = buyerProt
                                ) {
                                    navController.popBackStack()
                                }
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
                                    buyerProtectionEnabled = buyerProt
                                ) {
                                    navController.popBackStack()
                                }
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
                            onClearAiAnalysis = aiViewModel::clearListingAnalysis
                        )
                    }

                    composable(
                        route = Routes.STOREFRONT,
                        arguments = listOf(
                            navArgument("sellerId") { type = NavType.StringType },
                            navArgument("bizId") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            }
                        )
                    ) { entry ->
                        val sellerId = entry.arguments?.getString("sellerId").orEmpty()
                        val bizId = entry.arguments?.getString("bizId")

                        LaunchedEffect(sellerId, bizId) {
                            viewModel.loadSellerAndBusiness(sellerId, bizId)
                            aiViewModel.clearSellerTrustSummary()
                        }

                        val allActive = (activeListingsState as? UiState.Success)?.data.orEmpty()
                        val sellerListings = allActive.filter { it.sellerId == sellerId }
                        val allBusinesses = (activeBusinessesState as? UiState.Success)?.data.orEmpty()
                        val matchedBiz = viewedBusinessPage?.takeIf { it.ownerId == sellerId }
                            ?: allBusinesses.firstOrNull { it.ownerId == sellerId }
                        val matchedSeller = allSellersMap[sellerId]
                            ?: viewedSellerProfile?.takeIf { it.userId == sellerId }
                        val targetLat = matchedSeller?.latitude ?: matchedBiz?.latitude ?: sellerListings.firstOrNull()?.latitude
                        val targetLon = matchedSeller?.longitude ?: matchedBiz?.longitude ?: sellerListings.firstOrNull()?.longitude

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
                            onBack = { navController.popBackStack() },
                            onListingClick = { listing ->
                                navigateSingleTop(Routes.listingDetail(listing.id))
                            },
                            onToggleSave = viewModel::toggleSaveListing,
                            sellerProfile = matchedSeller,
                            reviewsState = viewedProfileReviewsState,
                            isBusy = isBusy,
                            distanceLabel = computeDistanceLabel(
                                targetLat,
                                targetLon,
                                matchedSeller?.countryCode ?: matchedBiz?.countryCode
                            ),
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
                            }
                        )
                    }

                    composable(
                        route = Routes.CHAT,
                        arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
                    ) { entry ->
                        val conversationId = entry.arguments?.getString("conversationId").orEmpty()
                        DisposableEffect(conversationId) {
                            viewModel.setActiveConversation(conversationId)
                            onDispose {
                                viewModel.clearActiveConversation(conversationId)
                            }
                        }
                        val convs = (conversationsState as? UiState.Success)?.data.orEmpty()
                        val directConversation = (activeConversationState as? UiState.Success)?.data
                            ?.takeIf { it.id == conversationId }
                        val conversation = directConversation ?: convs.firstOrNull { it.id == conversationId }

                        if (conversation == null) {
                            val activeError = (activeConversationState as? UiState.Error)?.message
                            val isLoading = activeConversationState is UiState.Loading ||
                                (activeError == null && conversationsState is UiState.Loading)
                            FallbackTopBarScreen(
                                title = "Messages",
                                message = activeError
                                    ?: if (isLoading) "Loading conversation..." else "Conversation not found.",
                                isLoading = isLoading,
                                onBack = {
                                    viewModel.clearActiveConversation(conversationId)
                                    navController.popBackStack()
                                }
                            )
                        } else {
                            val counterpartId = if (conversation.buyerId == currentUserId) {
                                conversation.sellerId
                            } else {
                                conversation.buyerId
                            }
                            val activeList = (activeListingsState as? UiState.Success)?.data.orEmpty()
                            val myList = (myListingsState as? UiState.Success)?.data.orEmpty()
                            val matchedListing = activeList.firstOrNull { it.id == conversation.listingId }
                                ?: myList.firstOrNull { it.id == conversation.listingId }
                            val activeEscrow = (escrowOrdersState as? UiState.Success)?.data
                                ?.filter {
                                    it.listingId == conversation.listingId &&
                                        (it.buyerId == currentUserId || it.sellerId == currentUserId)
                                }
                                ?.sortedByDescending { if (it.statusEnum != EscrowStatus.CANCELLED) 1 else 0 }
                                ?.firstOrNull()
                            val counterpartName = if (conversation.buyerId == currentUserId) {
                                conversation.sellerName
                            } else {
                                conversation.buyerName
                            }
                            ChatThreadScreen(
                                conversation = conversation,
                                messagesState = activeMessagesState,
                                currentUserId = currentUserId,
                                onBack = {
                                    viewModel.clearActiveConversation(conversationId)
                                    navController.popBackStack()
                                },
                                onViewListing = { listingId ->
                                    navigateSingleTop(Routes.listingDetail(listingId))
                                },
                                onSendMessage = { text, offer ->
                                    viewModel.sendMessage(conversation, text, offer)
                                },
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
                                isCloudSignedIn = isCloudSignedIn,
                                isSending = isSendingMessage,
                                onSendWithResult = { text, offer, onSent ->
                                    viewModel.sendMessage(conversation, text, offer, onSuccess = onSent)
                                },
                                onClearTranslateState = aiViewModel::clearTranslateState,
                                onViewSellerProfile = { sellerId, bizId ->
                                    navigateSingleTop(Routes.storefront(sellerId, bizId))
                                },
                                isSigningInToCloud = isSigningInToCloud,
                                onSignInWithGoogleClick = ::triggerGoogleSignIn,
                                activeEscrowOrder = activeEscrow,
                                onTranslateAudio = { bytes, mime, lang ->
                                    aiViewModel.transcribeOrTranslate(
                                        inputText = "",
                                        audioBytes = bytes,
                                        audioMimeType = mime,
                                        targetLanguage = lang
                                    )
                                },
                                onAdvanceEscrow = { order, next ->
                                    viewModel.advanceEscrowOrder(order, next)
                                },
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
                                        navController.popBackStack()
                                    }
                                },
                                translatedMessages = aiTranslatedMessages,
                                translatingMessageIds = aiTranslatingMessageIds,
                                onTranslateMessageBubble = aiViewModel::translateMessageBubble,
                                onUpdateListingStatus = if (matchedListing != null) {
                                    { nextStatus -> viewModel.toggleListingStatus(matchedListing.id, nextStatus) }
                                } else null
                            )
                        }
                    }

                    composable(
                        route = Routes.AI_STUDIO,
                        arguments = listOf(
                            navArgument("tab") {
                                type = NavType.StringType
                                defaultValue = AiStudioTab.CHAT.name
                            },
                            navArgument("query") {
                                type = NavType.StringType
                                defaultValue = ""
                            }
                        )
                    ) { entry ->
                        val tabArg = entry.arguments?.getString("tab")
                        val initialTab = AiStudioTab.entries.firstOrNull { it.name == tabArg } ?: AiStudioTab.CHAT
                        val initialQuery = entry.arguments?.getString("query").orEmpty()
                        val allActive = (activeListingsState as? UiState.Success)?.data.orEmpty()
                        val activeCountryCode = filterState.selectedCountryCode
                            ?: mySellerProfile?.countryCode?.ifBlank { null }
                            ?: "DE"
                        val activeCountry = MarketplaceRegions.findCountry(activeCountryCode)
                        val activeCountryName = activeCountry?.name ?: "Germany"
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
                            onBack = { navController.popBackStack() },
                            onListingClick = { listing ->
                                navigateSingleTop(Routes.listingDetail(listing.id))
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
                            onGenerateImage = { prompt, refBmp ->
                                aiViewModel.generateOrEditImage(prompt, refBmp)
                            },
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
                            onUpdateSvgLayer = { id, newText, newFill ->
                                aiViewModel.updateSvgLayer(id, newText, newFill)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DestinationIcon(
    dest: TopDestination,
    selected: Boolean,
    badgeCount: Int
) {
    val icon = if (selected) dest.selectedIcon else dest.unselectedIcon
    if (badgeCount > 0) {
        BadgedBox(badge = { Badge { Text(badgeCount.toString()) } }) {
            Icon(icon, contentDescription = dest.label)
        }
    } else {
        Icon(icon, contentDescription = dest.label)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FallbackTopBarScreen(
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

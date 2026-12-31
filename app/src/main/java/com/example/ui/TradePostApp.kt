package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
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
import com.example.auth.onGoogleSignInClicked
import com.example.data.GuestToCloudMigrator
import com.example.data.MarketplaceDataSource
import com.example.data.MarketplaceRepository
import com.example.data.local.LocalMarketplaceRepository
import com.example.data.local.TradePostDatabase
import com.example.data.local.UserPreferencesStore
import com.example.location.LocationHelper
import com.example.location.MapsLauncher
import com.example.model.EuPolicySection
import com.example.model.ExchangeMode
import com.example.ui.components.AdvertiserShowcaseSheet
import com.example.ui.components.InAppNotificationCenterSheet
import com.example.ui.components.NearbyExplorerMapSheet
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.components.OnboardingTourDialog
import com.example.ui.components.PhoneSignInDialog
import com.example.ui.components.PromoSpotlightPopupDialog
import com.example.ui.components.StudentCampusPassSheet
import com.example.ui.components.rememberAppHaptics
import com.example.ui.navigation.AdminConsoleRoute
import com.example.ui.navigation.AiStudioRoute
import com.example.ui.navigation.BusinessDirectoryRoute
import com.example.ui.navigation.ChatRoute
import com.example.ui.navigation.DiscoverRoute
import com.example.ui.navigation.EuComplianceRoute
import com.example.ui.navigation.ListingDetailRoute
import com.example.ui.navigation.MessagesRoute
import com.example.ui.navigation.PostListingRoute
import com.example.ui.navigation.SellerStudioRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.StorefrontRoute
import com.example.ui.navigation.TradePostDestinations
import com.example.ui.screens.AdminConsoleTab
import com.example.ui.screens.AiStudioTab
import com.example.ui.state.AiViewModel
import com.example.ui.state.MarketplaceViewModel
import com.example.ui.state.UiState
import com.example.ui.theme.LocalAiAccentColors
import com.example.ui.theme.LocalReducedMotion
import com.example.util.NetworkMonitor
import com.example.widget.LocalTrustWidgetProvider
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar
import kotlinx.coroutines.launch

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
    isCloudSignedIn: Boolean,
    pendingDeepLinkListingKey: String? = null,
    onConsumeDeepLink: () -> Unit = {},
    pendingDeepLinkBusinessSlug: String? = null,
    onConsumeBusinessDeepLink: () -> Unit = {},
    pendingShortcutAction: String? = null,
    onConsumeShortcutAction: () -> Unit = {},
    pendingSharedPhotoUris: List<String> = emptyList(),
    onConsumeSharedPhotoUris: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberAppHaptics()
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
                val isFirebaseAvailable = com.google.firebase.FirebaseApp.getApps(app).isNotEmpty()
                val cloudAdvertisingRepository = if (isFirebaseAvailable) {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    MarketplaceRepository(FirebaseFirestore.getInstance(databaseId))
                } else {
                    null
                }
                val repo: MarketplaceDataSource = if (isCloudSignedIn && cloudAdvertisingRepository != null) {
                    cloudAdvertisingRepository
                } else {
                    LocalMarketplaceRepository(dbDao)
                }
                val migrator = if (isCloudSignedIn && isFirebaseAvailable) GuestToCloudMigrator(app, dbDao) else null
                MarketplaceViewModel(
                    repository = repo,
                    currentUserId = currentUserId,
                    currentUserDisplayName = currentUserDisplayName,
                    guestMigrator = migrator,
                    preferencesStore = UserPreferencesStore.getInstance(app),
                    publicAdvertisingRepository = cloudAdvertisingRepository,
                    deviceCountryDetector = { LocationHelper.detectCurrentCountry(app) }
                )
            }
        }
    )
    val aiViewModel: AiViewModel = viewModel(key = "${currentUserId}_$isCloudSignedIn")

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val totalUnreadMessagesCount by viewModel.totalUnreadMessagesCount.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val activeListingsState by viewModel.activeListingsState.collectAsStateWithLifecycle()
    val activeBusinessesState by viewModel.activeBusinessesState.collectAsStateWithLifecycle()
    val hasSeenOnboarding by viewModel.hasSeenOnboarding.collectAsStateWithLifecycle()
    val inAppNotifications by viewModel.inAppNotifications.collectAsStateWithLifecycle()
    val unreadNotificationsCount by viewModel.unreadNotificationsCount.collectAsStateWithLifecycle()
    val notificationPrefs by viewModel.notificationPrefs.collectAsStateWithLifecycle()

    val networkMonitor = remember(context) { NetworkMonitor(context) }
    val isOnline by networkMonitor.isOnline.collectAsStateWithLifecycle()
    DisposableEffect(networkMonitor) {
        networkMonitor.start()
        onDispose { networkMonitor.stop() }
    }

    var showNotificationCenter by remember { mutableStateOf(false) }
    var showGuidePopup by remember { mutableStateOf(false) }
    var showStudentPassSheet by remember { mutableStateOf(false) }
    var showAdvertiserShowcaseSheet by remember { mutableStateOf(false) }
    var showPromoAdPopup by remember { mutableStateOf(false) }
    var showPhoneSignInDialog by remember { mutableStateOf(false) }
    var showNearbyMapSheet by remember { mutableStateOf(false) }
    var forwardedSharedPhotoUris by remember { mutableStateOf<List<String>>(emptyList()) }
    var isFloatingHubExpanded by remember { mutableStateOf(false) }
    var isDiscoverCompareActive by remember { mutableStateOf(false) }
    var openBusinessEditorTrigger by remember { mutableStateOf(false) }
    var pendingStudioInitialTab by remember { mutableIntStateOf(-1) }
    var isDiscoverFabExpanded by remember { mutableStateOf(true) }
    val reducedMotion = LocalReducedMotion.current
    val aiColors = LocalAiAccentColors.current
    val mySellerProfile by viewModel.mySellerProfile.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val distanceUnit by viewModel.distanceUnit.collectAsStateWithLifecycle()
    val availableCampuses by viewModel.availableCampuses.collectAsStateWithLifecycle()
    val liveAdvertisingState by viewModel.liveAdvertisingCampaignsState.collectAsStateWithLifecycle()
    val savedListingsState by viewModel.savedListingsState.collectAsStateWithLifecycle()
    val savedListingIds by viewModel.savedListingIds.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    var selectedTabletConversationId by remember(currentUserId, isCloudSignedIn) { mutableStateOf<String?>(null) }
    var isSigningInToCloud by remember(isCloudSignedIn) { mutableStateOf(false) }
    var cloudAuthError by remember(isCloudSignedIn) { mutableStateOf<String?>(null) }

    val widgetAreaLabel = filterState.selectedCity?.takeIf { it.isNotBlank() }
        ?: mySellerProfile?.city?.takeIf { it.isNotBlank() }
        ?: ""
    val widgetDataReady = savedListingsState is UiState.Success && conversationsState is UiState.Success
    LaunchedEffect(widgetDataReady, savedListingIds.size, totalUnreadMessagesCount, widgetAreaLabel) {
        if (!widgetDataReady) return@LaunchedEffect
        LocalTrustWidgetProvider.updateSnapshot(
            context = context,
            savedCount = savedListingIds.size,
            unreadCount = totalUnreadMessagesCount,
            areaLabel = widgetAreaLabel
        )
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshLastSeen()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }
    var previousUnreadMessages by remember(currentUserId, isCloudSignedIn) { mutableIntStateOf(-1) }
    var previousUnreadOffers by remember(currentUserId, isCloudSignedIn) { mutableIntStateOf(-1) }
    LaunchedEffect(totalUnreadMessagesCount, conversationsState, currentRoute, notificationPrefs) {
        val loadedConvs = (conversationsState as? UiState.Success)?.data ?: return@LaunchedEffect
        val unreadOffers = loadedConvs.filter { it.offerAmount != null }.sumOf { it.unreadCountFor(currentUserId) }
        val unreadMessages = loadedConvs.filter { it.offerAmount == null }.sumOf { it.unreadCountFor(currentUserId) }
        if (previousUnreadMessages < 0 || previousUnreadOffers < 0) {
            previousUnreadMessages = unreadMessages
            previousUnreadOffers = unreadOffers
            return@LaunchedEffect
        }
        val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val inQuietHours = notificationPrefs.isWithinQuietHours(currentHour)
        val newOffer = unreadOffers > previousUnreadOffers && notificationPrefs.offersEnabled
        val newMessage = unreadMessages > previousUnreadMessages && notificationPrefs.messagesEnabled
        val shouldShowAlert = !inQuietHours &&
            (newOffer || newMessage) &&
            currentRoute != TradePostDestinations.MESSAGES &&
            currentRoute != TradePostDestinations.CHAT
        previousUnreadMessages = unreadMessages
        previousUnreadOffers = unreadOffers
        if (shouldShowAlert) {
            val alertText = when {
                newOffer && !newMessage -> "You have $unreadOffers unread offer(s)"
                else -> "You have $totalUnreadMessagesCount unread message(s)"
            }
            snackbarHostState.showSnackbar(alertText)
        }
    }

    fun showUndoSnackbar(message: String, actionLabel: String, onUndo: () -> Unit) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = actionLabel,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                onUndo()
            }
        }
    }

    fun triggerGoogleSignIn() {
        cloudAuthError = null
        isSigningInToCloud = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { isSigningInToCloud = false },
            onAuthError = { msg ->
                isSigningInToCloud = false
                cloudAuthError = msg
            },
            scope = scope,
            onAuthCancelled = { isSigningInToCloud = false }
        )
    }

    fun navigateSingleTop(route: String) {
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    fun navigateToTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(TradePostDestinations.DISCOVER) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    // Handle incoming QR / App Link directly to the listing detail screen
    LaunchedEffect(pendingDeepLinkListingKey, activeListingsState) {
        val rawKey = pendingDeepLinkListingKey?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        val loaded = (activeListingsState as? UiState.Success)?.data
        if (loaded == null && activeListingsState is UiState.Loading) {
            // Wait briefly for the catalog snapshot so SEO slugs resolve accurately.
            return@LaunchedEffect
        }
        val matched = loaded?.firstOrNull {
            it.id == rawKey || it.seoSlug.equals(rawKey, ignoreCase = true)
        }
        val targetId = matched?.id ?: rawKey
        navigateSingleTop(TradePostDestinations.listingDetail(targetId))
        onConsumeDeepLink()
    }

    // Handle incoming QR / App Link directly to the business storefront screen
    LaunchedEffect(pendingDeepLinkBusinessSlug, activeBusinessesState) {
        val rawSlug = pendingDeepLinkBusinessSlug?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        val loaded = (activeBusinessesState as? UiState.Success)?.data
        if (loaded == null && activeBusinessesState is UiState.Loading) {
            return@LaunchedEffect
        }
        val matched = loaded?.firstOrNull {
            it.id == rawSlug || it.seoSlug.equals(rawSlug, ignoreCase = true)
        }
        if (matched != null) {
            navigateSingleTop(TradePostDestinations.storefront(matched.ownerId, matched.id))
        } else {
            snackbarHostState.showSnackbar("Storefront not found or currently inactive.")
        }
        onConsumeBusinessDeepLink()
    }

    // Handle Android home-screen App Shortcuts (Post Ad, Messages, Saved)
    LaunchedEffect(pendingShortcutAction) {
        val action = pendingShortcutAction?.trim()?.lowercase().orEmpty()
        if (action.isEmpty()) return@LaunchedEffect
        when (action) {
            "post" -> navigateSingleTop(TradePostDestinations.postListing())
            "messages" -> navigateToTopTab(TradePostDestinations.MESSAGES)
            "saved" -> {
                pendingStudioInitialTab = 1
                navigateToTopTab(TradePostDestinations.STUDIO)
            }
        }
        onConsumeShortcutAction()
    }

    // Handle zero-permission Share-to-Sell incoming photos
    LaunchedEffect(pendingSharedPhotoUris) {
        if (pendingSharedPhotoUris.isEmpty()) return@LaunchedEffect
        forwardedSharedPhotoUris = pendingSharedPhotoUris
        onConsumeSharedPhotoUris()
        navigateSingleTop(TradePostDestinations.postListing())
    }

    val discoverLabel = stringResource(R.string.nav_discover)
    val businessesLabel = stringResource(R.string.nav_businesses)
    val messagesLabel = stringResource(R.string.nav_messages)
    val studioLabel = stringResource(R.string.nav_studio)
    val destinations = remember(discoverLabel, businessesLabel, messagesLabel, studioLabel) {
        listOf(
            TopDestination(TradePostDestinations.DISCOVER, discoverLabel, Icons.Filled.Search, Icons.Outlined.Search),
            TopDestination(TradePostDestinations.BUSINESSES, businessesLabel, Icons.Filled.Storefront, Icons.Outlined.Storefront),
            TopDestination(TradePostDestinations.MESSAGES, messagesLabel, Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat),
            TopDestination(TradePostDestinations.STUDIO, studioLabel, Icons.Filled.Person, Icons.Outlined.Person)
        )
    }
    val topRoutes = remember(destinations) { destinations.map { it.route }.toSet() }
    val showTopChrome = currentRoute in topRoutes

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp
        val useSplitPane = maxWidth >= 840.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.navigationBars,
            floatingActionButton = {
                if (currentRoute == TradePostDestinations.DISCOVER && !isDiscoverCompareActive) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AnimatedVisibility(
                            visible = isFloatingHubExpanded,
                            enter = if (reducedMotion) fadeIn(tween(0)) else fadeIn(tween(160)) + expandVertically(tween(180)),
                            exit = if (reducedMotion) fadeOut(tween(0)) else fadeOut(tween(120)) + shrinkVertically(tween(150))
                        ) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FloatingSpeedDialPill(
                                    icon = Icons.AutoMirrored.Filled.HelpOutline,
                                    label = stringResource(R.string.hub_how_it_works),
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    onClick = {
                                        haptics.tick()
                                        isFloatingHubExpanded = false
                                        showGuidePopup = true
                                    },
                                    modifier = Modifier.testTag("floating_dock_guide")
                                )
                                FloatingSpeedDialPill(
                                    icon = Icons.Filled.School,
                                    label = stringResource(R.string.hub_campus_pass),
                                    containerColor = aiColors.container,
                                    contentColor = aiColors.onContainer,
                                    onClick = {
                                        haptics.tick()
                                        isFloatingHubExpanded = false
                                        showStudentPassSheet = true
                                    },
                                    modifier = Modifier.testTag("floating_dock_campus_pass")
                                )
                                FloatingSpeedDialPill(
                                    icon = Icons.Filled.Map,
                                    label = stringResource(R.string.hub_nearby_map),
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    onClick = {
                                        haptics.tick()
                                        isFloatingHubExpanded = false
                                        showNearbyMapSheet = true
                                    },
                                    modifier = Modifier.testTag("floating_dock_nearby_map")
                                )
                                FloatingSpeedDialPill(
                                    icon = Icons.Filled.Campaign,
                                    label = stringResource(R.string.hub_sponsor_ads),
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    onClick = {
                                        haptics.tick()
                                        isFloatingHubExpanded = false
                                        showAdvertiserShowcaseSheet = true
                                    },
                                    modifier = Modifier.testTag("floating_dock_ads")
                                )
                            }
                        }

                        SmallFloatingActionButton(
                            onClick = {
                                haptics.tick()
                                isFloatingHubExpanded = !isFloatingHubExpanded
                            },
                            containerColor = if (isFloatingHubExpanded) MaterialTheme.colorScheme.surfaceContainerHighest else aiColors.container,
                            contentColor = if (isFloatingHubExpanded) MaterialTheme.colorScheme.onSurface else aiColors.onContainer,
                            modifier = Modifier.testTag("floating_hub_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isFloatingHubExpanded) Icons.Filled.Close else Icons.Filled.AutoAwesome,
                                contentDescription = if (isFloatingHubExpanded) {
                                    stringResource(R.string.hub_close_desc)
                                } else {
                                    stringResource(R.string.hub_open_desc)
                                }
                            )
                        }

                        ExtendedFloatingActionButton(
                            onClick = {
                                isFloatingHubExpanded = false
                                navigateSingleTop(TradePostDestinations.postListing())
                            },
                            expanded = isDiscoverFabExpanded && !isFloatingHubExpanded,
                            icon = { Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.fab_post_listing)) },
                            text = { Text(stringResource(R.string.fab_post_listing)) },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_post_listing")
                        )
                    }
                }
            },
            bottomBar = {
                if (showTopChrome && !useNavRail) {
                    Column {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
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
                                            haptics.tick()
                                            navigateToTopTab(dest.route)
                                        }
                                    },
                                    icon = {
                                        DestinationIcon(
                                            dest = dest,
                                            selected = selected,
                                            badgeCount = if (dest.route == TradePostDestinations.MESSAGES) totalUnreadMessagesCount else 0
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag("nav_${dest.route}")
                                )
                            }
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
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        haptics.tick()
                                        navigateToTopTab(dest.route)
                                    }
                                },
                                icon = {
                                    DestinationIcon(
                                        dest = dest,
                                        selected = selected,
                                        badgeCount = if (dest.route == TradePostDestinations.MESSAGES) totalUnreadMessagesCount else 0
                                    )
                                },
                                label = { Text(dest.label) }
                            )
                        }
                    }
                    VerticalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    if (!isOnline) {
                        OfflineStatusBanner()
                    }
                    NavHost(
                        navController = navController,
                        startDestination = TradePostDestinations.DISCOVER,
                        enterTransition = {
                            if (reducedMotion) {
                                EnterTransition.None
                            } else if (targetState.destination.route in topRoutes &&
                                initialState.destination.route in topRoutes
                            ) {
                                fadeIn(animationSpec = tween(180))
                            } else {
                                fadeIn(animationSpec = tween(220)) +
                                    slideInHorizontally(
                                        animationSpec = tween(240),
                                        initialOffsetX = { fullWidth -> fullWidth / 10 }
                                    )
                            }
                        },
                        exitTransition = {
                            if (reducedMotion) {
                                ExitTransition.None
                            } else if (targetState.destination.route in topRoutes &&
                                initialState.destination.route in topRoutes
                            ) {
                                fadeOut(animationSpec = tween(140))
                            } else {
                                fadeOut(animationSpec = tween(180)) +
                                    slideOutHorizontally(
                                        animationSpec = tween(220),
                                        targetOffsetX = { fullWidth -> -fullWidth / 16 }
                                    )
                            }
                        },
                        popEnterTransition = {
                            if (reducedMotion) {
                                EnterTransition.None
                            } else if (targetState.destination.route in topRoutes &&
                                initialState.destination.route in topRoutes
                            ) {
                                fadeIn(animationSpec = tween(180))
                            } else {
                                fadeIn(animationSpec = tween(200)) +
                                    slideInHorizontally(
                                        animationSpec = tween(220),
                                        initialOffsetX = { fullWidth -> -fullWidth / 16 }
                                    )
                            }
                        },
                        popExitTransition = {
                            if (reducedMotion) {
                                ExitTransition.None
                            } else if (targetState.destination.route in topRoutes &&
                                initialState.destination.route in topRoutes
                            ) {
                                fadeOut(animationSpec = tween(140))
                            } else {
                                fadeOut(animationSpec = tween(180)) +
                                    slideOutHorizontally(
                                        animationSpec = tween(220),
                                        targetOffsetX = { fullWidth -> fullWidth / 10 }
                                    )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 1200.dp)
                            .fillMaxSize()
                    ) {
                        composable(TradePostDestinations.DISCOVER) {
                            DiscoverRoute(
                                viewModel = viewModel,
                                currentUserId = currentUserId,
                                unreadNotificationsCount = unreadNotificationsCount,
                                onOpenNotifications = {
                                    showNotificationCenter = true
                                    viewModel.markNotificationsSeen()
                                },
                                onShowUndoSnackbar = ::showUndoSnackbar,
                                onFabExpandedChange = { isDiscoverFabExpanded = it },
                                onOpenAdvertise = {
                                    pendingStudioInitialTab = 3
                                    navigateToTopTab(TradePostDestinations.STUDIO)
                                },
                                onCompareModeActiveChange = { active ->
                                    isDiscoverCompareActive = active
                                    if (active) isFloatingHubExpanded = false
                                },
                                onNavigateSingleTop = ::navigateSingleTop
                            )
                        }

                    composable(TradePostDestinations.BUSINESSES) {
                        BusinessDirectoryRoute(
                            viewModel = viewModel,
                            onNavigateSingleTop = ::navigateSingleTop,
                            onOpenStudioBusinessSetup = {
                                openBusinessEditorTrigger = true
                                navigateToTopTab(TradePostDestinations.STUDIO)
                            }
                        )
                    }

                    composable(TradePostDestinations.MESSAGES) {
                        if (useSplitPane) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                Box(
                                    modifier = Modifier
                                        .width(380.dp)
                                        .fillMaxHeight()
                                ) {
                                    MessagesRoute(
                                        viewModel = viewModel,
                                        currentUserId = currentUserId,
                                        isCloudSignedIn = isCloudSignedIn,
                                        isSigningInToCloud = isSigningInToCloud,
                                        cloudAuthError = cloudAuthError,
                                        onSignInWithGoogleClick = ::triggerGoogleSignIn,
                                        onNavigateSingleTop = ::navigateSingleTop,
                                        onNavigateDiscover = { navigateToTopTab(TradePostDestinations.DISCOVER) },
                                        onSelectConversation = { convId -> selectedTabletConversationId = convId }
                                    )
                                }
                                VerticalDivider(
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    val activeConvId = selectedTabletConversationId
                                    if (activeConvId != null) {
                                        ChatRoute(
                                            conversationId = activeConvId,
                                            viewModel = viewModel,
                                            aiViewModel = aiViewModel,
                                            currentUserId = currentUserId,
                                            isCloudSignedIn = isCloudSignedIn,
                                            isSigningInToCloud = isSigningInToCloud,
                                            onSignInWithGoogleClick = ::triggerGoogleSignIn,
                                            onBack = { selectedTabletConversationId = null },
                                            onNavigateSingleTop = ::navigateSingleTop
                                        )
                                    } else {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.padding(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.Chat,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(44.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.messages_tablet_empty_title),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = stringResource(R.string.messages_tablet_empty_body),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            MessagesRoute(
                                viewModel = viewModel,
                                currentUserId = currentUserId,
                                isCloudSignedIn = isCloudSignedIn,
                                isSigningInToCloud = isSigningInToCloud,
                                cloudAuthError = cloudAuthError,
                                onSignInWithGoogleClick = ::triggerGoogleSignIn,
                                onNavigateSingleTop = ::navigateSingleTop,
                                onNavigateDiscover = { navigateToTopTab(TradePostDestinations.DISCOVER) }
                            )
                        }
                    }

                    composable(TradePostDestinations.STUDIO) {
                        SellerStudioRoute(
                            viewModel = viewModel,
                            currentUserId = currentUserId,
                            isCloudSignedIn = isCloudSignedIn,
                            isSigningInToCloud = isSigningInToCloud,
                            cloudAuthError = cloudAuthError,
                            openBusinessEditorTrigger = openBusinessEditorTrigger,
                            onClearBusinessEditorTrigger = { openBusinessEditorTrigger = false },
                            credentialManager = credentialManager,
                            context = context,
                            scope = scope,
                            onSignInWithGoogleClick = ::triggerGoogleSignIn,
                            onNavigateSingleTop = ::navigateSingleTop,
                            onPopToDiscover = { navController.popBackStack(TradePostDestinations.DISCOVER, false) },
                            initialTab = pendingStudioInitialTab,
                            onConsumeInitialTab = { pendingStudioInitialTab = -1 },
                            onShowUndoSnackbar = ::showUndoSnackbar
                        )
                    }

                    composable(
                        route = TradePostDestinations.LISTING_DETAIL,
                        arguments = listOf(navArgument("listingId") { type = NavType.StringType })
                    ) { entry ->
                        ListingDetailRoute(
                            listingId = entry.arguments?.getString("listingId").orEmpty(),
                            viewModel = viewModel,
                            currentUserId = currentUserId,
                            isCloudSignedIn = isCloudSignedIn,
                            isSigningInToCloud = isSigningInToCloud,
                            previousRoute = navController.previousBackStackEntry?.destination?.route,
                            onSignInWithGoogleClick = ::triggerGoogleSignIn,
                            onBack = { navController.popBackStack() },
                            onNavigateSingleTop = ::navigateSingleTop,
                            onJumpToCategory = { navigateToTopTab(TradePostDestinations.DISCOVER) },
                            onJumpToSearch = { navigateToTopTab(TradePostDestinations.DISCOVER) }
                        )
                    }

                    composable(
                        route = TradePostDestinations.POST_LISTING,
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
                        PostListingRoute(
                            editId = entry.arguments?.getString("editId"),
                            duplicateId = entry.arguments?.getString("duplicateId"),
                            viewModel = viewModel,
                            aiViewModel = aiViewModel,
                            onBack = { navController.popBackStack() },
                            initialSharedPhotoUris = forwardedSharedPhotoUris,
                            onConsumeSharedPhotos = { forwardedSharedPhotoUris = emptyList() }
                        )
                    }

                    composable(
                        route = TradePostDestinations.STOREFRONT,
                        arguments = listOf(
                            navArgument("sellerId") { type = NavType.StringType },
                            navArgument("bizId") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            }
                        )
                    ) { entry ->
                        StorefrontRoute(
                            sellerId = entry.arguments?.getString("sellerId").orEmpty(),
                            bizId = entry.arguments?.getString("bizId"),
                            viewModel = viewModel,
                            aiViewModel = aiViewModel,
                            currentUserId = currentUserId,
                            onBack = { navController.popBackStack() },
                            onNavigateSingleTop = ::navigateSingleTop
                        )
                    }

                    composable(
                        route = TradePostDestinations.CHAT,
                        arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
                    ) { entry ->
                        ChatRoute(
                            conversationId = entry.arguments?.getString("conversationId").orEmpty(),
                            viewModel = viewModel,
                            aiViewModel = aiViewModel,
                            currentUserId = currentUserId,
                            isCloudSignedIn = isCloudSignedIn,
                            isSigningInToCloud = isSigningInToCloud,
                            onSignInWithGoogleClick = ::triggerGoogleSignIn,
                            onBack = { navController.popBackStack() },
                            onNavigateSingleTop = ::navigateSingleTop
                        )
                    }

                    composable(
                        route = TradePostDestinations.AI_STUDIO,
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
                        AiStudioRoute(
                            initialTab = initialTab,
                            initialQuery = entry.arguments?.getString("query").orEmpty(),
                            viewModel = viewModel,
                            aiViewModel = aiViewModel,
                            onBack = { navController.popBackStack() },
                            onNavigateSingleTop = ::navigateSingleTop
                        )
                    }

                    composable(
                        route = TradePostDestinations.EU_COMPLIANCE,
                        arguments = listOf(
                            navArgument("section") {
                                type = NavType.StringType
                                defaultValue = EuPolicySection.OVERVIEW.name
                            }
                        )
                    ) { entry ->
                        val section = EuPolicySection.fromRouteArg(entry.arguments?.getString("section"))
                        EuComplianceRoute(
                            initialSection = section,
                            context = context,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onOpenStudioAccountControls = {
                                navigateToTopTab(TradePostDestinations.STUDIO)
                            }
                        )
                    }

                    composable(
                        route = TradePostDestinations.ADMIN_CONSOLE,
                        arguments = listOf(
                            navArgument("tab") {
                                type = NavType.StringType
                                defaultValue = AdminConsoleTab.REPORTS.name
                            }
                        )
                    ) { entry ->
                        val tab = AdminConsoleTab.fromRouteArg(entry.arguments?.getString("tab"))
                        AdminConsoleRoute(
                            initialTab = tab,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onNavigateSingleTop = ::navigateSingleTop
                        )
                    }

                    composable(TradePostDestinations.SETTINGS) {
                        SettingsRoute(
                            viewModel = viewModel,
                            isCloudSignedIn = isCloudSignedIn,
                            credentialManager = credentialManager,
                            context = context,
                            scope = scope,
                            onSignInWithGoogleClick = ::triggerGoogleSignIn,
                            onBack = { navController.popBackStack() },
                            onNavigateSingleTop = ::navigateSingleTop,
                            onPopToDiscover = { navController.popBackStack(TradePostDestinations.DISCOVER, false) },
                            onOpenPhoneSignIn = { showPhoneSignInDialog = true },
                            isPhoneLinked = isCloudSignedIn &&
                                runCatching {
                                    com.google.firebase.FirebaseApp.getApps(context).isNotEmpty() &&
                                        com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.phoneNumber?.isNotBlank() == true
                                }.getOrDefault(false)
                        )
                    }
                }
            }
        }
    }
    }

    if (hasSeenOnboarding == false || showGuidePopup) {
        OnboardingTourDialog(
            onDismiss = {
                showGuidePopup = false
                if (hasSeenOnboarding == false) viewModel.completeOnboarding()
            },
            reducedMotion = reducedMotion,
            onOpenStudentPass = { showStudentPassSheet = true },
            onOpenAdvertiserShowcase = { showAdvertiserShowcaseSheet = true },
            onOpenPromoPopup = { showPromoAdPopup = true },
            onOpenPhoneSignIn = { showPhoneSignInDialog = true }
        )
    }

    if (showStudentPassSheet) {
        StudentCampusPassSheet(
            profile = mySellerProfile,
            currentCampusFilter = filterState.campusFilter,
            availableCampuses = availableCampuses,
            isCloudSignedIn = isCloudSignedIn,
            onSelectCampus = { campus ->
                viewModel.selectCampusFilter(campus)
                navigateToTopTab(TradePostDestinations.DISCOVER)
            },
            onOpenVerification = {
                pendingStudioInitialTab = 0
                navigateToTopTab(TradePostDestinations.STUDIO)
            },
            onPostCampusListing = {
                navigateSingleTop(TradePostDestinations.postListing())
            },
            onOpenStudentDeals = {
                viewModel.toggleBudgetUnder20Filter()
                navigateToTopTab(TradePostDestinations.DISCOVER)
            },
            onOpenSwapFilter = {
                viewModel.selectExchangeModeFilter(ExchangeMode.SWAP)
                navigateToTopTab(TradePostDestinations.DISCOVER)
            },
            onDismiss = { showStudentPassSheet = false },
            onSearchCourseCode = { course ->
                viewModel.updateSearchQuery(course)
                navigateToTopTab(TradePostDestinations.DISCOVER)
            },
            onOpenNearbyMap = { showNearbyMapSheet = true },
            onOpenWantedFilter = {
                viewModel.toggleWantedFilter(true)
                navigateToTopTab(TradePostDestinations.DISCOVER)
            }
        )
    }

    if (showNearbyMapSheet) {
        val activeListings = (activeListingsState as? UiState.Success)?.data.orEmpty()
        val areaLabel = filterState.selectedCity?.takeIf { it.isNotBlank() }
            ?: mySellerProfile?.city?.takeIf { it.isNotBlank() }
            ?: "your neighborhood"
        val unitLabel = if (distanceUnit.usesKilometers(filterState.selectedCountryCode)) "km" else "mi"
        NearbyExplorerMapSheet(
            listings = activeListings,
            areaLabel = areaLabel,
            centerLat = filterState.userLatitude ?: mySellerProfile?.latitude,
            centerLon = filterState.userLongitude ?: mySellerProfile?.longitude,
            distanceUnit = unitLabel,
            onOpenListing = { listing ->
                navigateSingleTop(TradePostDestinations.listingDetail(listing.id))
            },
            onDismiss = { showNearbyMapSheet = false },
            onMessage = { msg -> viewModel.showStatusMessage(msg) }
        )
    }

    if (showAdvertiserShowcaseSheet) {
        val liveAds = (liveAdvertisingState as? UiState.Success)?.data.orEmpty()
        val activeCount = (activeListingsState as? UiState.Success)?.data?.size ?: 0
        val areaLabel = filterState.selectedCity?.takeIf { it.isNotBlank() }
            ?: mySellerProfile?.city?.takeIf { it.isNotBlank() }
            ?: "your neighborhood"
        AdvertiserShowcaseSheet(
            liveCampaigns = liveAds,
            activeAreaLabel = areaLabel,
            isAdmin = isAdmin,
            onOpenAdvertise = {
                pendingStudioInitialTab = 3
                navigateToTopTab(TradePostDestinations.STUDIO)
            },
            onOpenAdminAds = {
                navigateSingleTop(TradePostDestinations.adminConsole(AdminConsoleTab.ADS))
            },
            onOpenTransparency = {
                navigateSingleTop(TradePostDestinations.euCompliance(EuPolicySection.DSA_CENTER))
            },
            onOpenCampaign = { campaign ->
                MapsLauncher.openUrl(context, campaign.destinationUrl) { err ->
                    viewModel.showStatusMessage(err)
                }
            },
            onDismiss = { showAdvertiserShowcaseSheet = false },
            activeListingsInAreaCount = activeCount,
            onPreviewPopupAd = { showPromoAdPopup = true }
        )
    }

    if (showPromoAdPopup) {
        val liveAds = (liveAdvertisingState as? UiState.Success)?.data.orEmpty()
        val firstLiveAd = liveAds.firstOrNull { it.isCurrentlyLive() }
        val areaLabel = filterState.selectedCity?.takeIf { it.isNotBlank() }
            ?: mySellerProfile?.city?.takeIf { it.isNotBlank() }
            ?: "your neighborhood"
        PromoSpotlightPopupDialog(
            liveCampaign = firstLiveAd,
            activeAreaLabel = areaLabel,
            onDismiss = { showPromoAdPopup = false },
            onPrimaryAction = {
                if (firstLiveAd != null) {
                    MapsLauncher.openUrl(context, firstLiveAd.destinationUrl) { err ->
                        viewModel.showStatusMessage(err)
                    }
                } else {
                    showAdvertiserShowcaseSheet = true
                }
            },
            onOpenHowItWorks = { showGuidePopup = true },
            onOpenTransparency = {
                navigateSingleTop(TradePostDestinations.euCompliance(EuPolicySection.DSA_CENTER))
            }
        )
    }

    if (showPhoneSignInDialog) {
        PhoneSignInDialog(
            isAlreadySignedIn = isCloudSignedIn,
            onDismiss = { showPhoneSignInDialog = false },
            onPhoneAuthSuccess = { phone, linked ->
                cloudAuthError = null
                viewModel.showStatusMessage(
                    if (linked) "Verified phone $phone linked to your account."
                    else "Signed in with SMS ($phone)."
                )
            },
            onSwitchToGoogle = ::triggerGoogleSignIn
        )
    }

    if (showNotificationCenter) {
        val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val quietLabel = if (notificationPrefs.isWithinQuietHours(currentHour)) {
            notificationPrefs.quietHoursLabel
        } else {
            null
        }
        InAppNotificationCenterSheet(
            items = inAppNotifications,
            onDismiss = { showNotificationCenter = false },
            onItemClick = { item ->
                showNotificationCenter = false
                when {
                    !item.targetConversationId.isNullOrBlank() ->
                        navigateSingleTop(TradePostDestinations.chat(item.targetConversationId))
                    !item.targetListingId.isNullOrBlank() ->
                        navigateSingleTop(TradePostDestinations.listingDetail(item.targetListingId))
                    item.openStudioTab != null -> {
                        pendingStudioInitialTab = item.openStudioTab
                        navigateToTopTab(TradePostDestinations.STUDIO)
                    }
                }
            },
            quietHoursActiveLabel = quietLabel,
            onOpenSettings = {
                showNotificationCenter = false
                navigateSingleTop(TradePostDestinations.SETTINGS)
            }
        )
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

@Composable
private fun FloatingSpeedDialPill(
    icon: ImageVector,
    label: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = containerColor,
        shape = RoundedCornerShape(50),
        shadowElevation = 6.dp,
        tonalElevation = 4.dp,
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

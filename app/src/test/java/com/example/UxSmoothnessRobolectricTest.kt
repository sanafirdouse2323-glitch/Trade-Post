package com.example

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.model.Conversation
import com.example.model.InAppNotificationBuilder
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.model.ListingStatus
import com.example.model.NotificationKind
import com.example.model.NotificationPrefs
import com.example.model.PriceType
import com.example.ui.components.OnboardingTourDialog
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.ListingDetailScreen
import com.example.ui.screens.PostListingScreen
import com.example.ui.state.DiscoverFilterState
import com.example.ui.state.UiState
import com.example.ui.theme.TradePostTheme
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UxSmoothnessRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `quick post publishes free listing end to end and hides price input`() {
        var publishedTitle = ""
        var publishedCategory: ListingCategory? = null
        var publishedPrice = -1.0
        var publishedPriceType: PriceType? = null

        composeRule.setContent {
            TradePostTheme {
                PostListingScreen(
                    existingListing = null,
                    defaultNeighborhood = "Midtown",
                    availablePromoCredits = 0L,
                    isBusy = false,
                    onBack = {},
                    onPublishNew = { title, _, category, price, priceType, _, _, _, _, _, _, _, _, _, _, _ ->
                        publishedTitle = title
                        publishedCategory = category
                        publishedPrice = price
                        publishedPriceType = priceType
                    },
                    onUpdateExisting = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_post_card").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_post_cat_vehicles").performScrollTo().performClick()
        composeRule.onNodeWithTag("post_title_input").performScrollTo().performTextInput("Free Kids Bike")
        composeRule.onNodeWithTag("quick_post_price_type_free").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("post_price_input").assertCountEquals(0)

        composeRule.onNodeWithTag("post_description_input").performScrollTo().performTextInput("Needs a tube, pickup today")
        composeRule.onNodeWithTag("publish_listing_button").performClick()
        composeRule.waitForIdle()

        assertEquals("Free Kids Bike", publishedTitle)
        assertEquals(ListingCategory.VEHICLES, publishedCategory)
        assertEquals(0.0, publishedPrice, 0.001)
        assertEquals(PriceType.FREE, publishedPriceType)
    }

    @Test
    fun `quick post preserves draft when switching to full wizard and back`() {
        composeRule.setContent {
            TradePostTheme {
                PostListingScreen(
                    existingListing = null,
                    defaultNeighborhood = "Downtown",
                    availablePromoCredits = 0L,
                    isBusy = false,
                    onBack = {},
                    onPublishNew = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onUpdateExisting = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("post_title_input").performScrollTo().performTextInput("Walnut Coffee Table")
        composeRule.onNodeWithTag("post_price_input").performScrollTo().performTextInput("120")

        composeRule.onNodeWithTag("switch_to_full_wizard_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("quick_post_card").assertCountEquals(0)
        composeRule.onNodeWithTag("wizard_next_button").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("post_mode_quick").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("post_title_input").performScrollTo().assertTextContains("Walnut Coffee Table")
        composeRule.onNodeWithTag("post_price_input").performScrollTo().assertTextContains("120")
    }

    @Test
    fun `discover quick filters start collapsed and expand on tap`() {
        val sampleListing = Listing(
            id = "item_1",
            title = "Road Bike",
            description = "Fast commuter bike",
            category = ListingCategory.PRODUCTS.name,
            price = 200.0,
            status = ListingStatus.ACTIVE.name,
            locationName = "Downtown",
            tags = listOf("cycling"),
            createdAt = Timestamp.now()
        )
        composeRule.setContent {
            TradePostTheme {
                DiscoverScreen(
                    listingsState = UiState.Success(listOf(sampleListing)),
                    allActiveListings = listOf(sampleListing),
                    filterState = DiscoverFilterState(),
                    savedIds = emptySet(),
                    currentUserId = "local_member",
                    isBusy = false,
                    onSearchChange = {},
                    onSelectCategory = {},
                    onToggleAttribute = { _, _ -> },
                    onApplyFilterOptions = { _, _, _, _, _ -> },
                    onClearFilters = {},
                    onListingClick = {},
                    onToggleSave = {},
                    onPostListingClick = {},
                    onSeedStarterClick = {},
                    savedSearches = listOf("cycling")
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("saved_search_chip_cycling").assertTextContains("cycling · 1")
        composeRule.onAllNodesWithTag("discover_transport_sales_row").assertCountEquals(0)
        composeRule.onNodeWithTag("toggle_quick_filters_chip").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("filter_garage_sales_all").assertIsDisplayed()
    }

    @Test
    fun `discover quick filters auto expand with active count badge`() {
        composeRule.setContent {
            TradePostTheme {
                DiscoverScreen(
                    listingsState = UiState.Success(emptyList()),
                    filterState = DiscoverFilterState(onlyWanted = true),
                    savedIds = emptySet(),
                    currentUserId = "local_member",
                    isBusy = false,
                    onSearchChange = {},
                    onSelectCategory = {},
                    onToggleAttribute = { _, _ -> },
                    onApplyFilterOptions = { _, _, _, _, _ -> },
                    onClearFilters = {},
                    onListingClick = {},
                    onToggleSave = {},
                    onPostListingClick = {},
                    onSeedStarterClick = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Quick filters (1)").assertIsDisplayed()
        composeRule.onNodeWithTag("filter_wanted_iso").assertIsDisplayed()
    }

    @Test
    fun `offers notification toggle is isolated from regular messages`() {
        val nowMs = 1_760_000_000_000L
        val nowTs = Timestamp(nowMs / 1000L, 0)
        val convs = listOf(
            Conversation(
                id = "msg_1",
                listingId = "l1",
                listingTitle = "Desk Lamp",
                buyerId = "me",
                sellerId = "s1",
                buyerUnreadCount = 1,
                offerAmount = null,
                updatedAt = nowTs
            ),
            Conversation(
                id = "off_1",
                listingId = "l2",
                listingTitle = "Acoustic Guitar",
                buyerId = "b2",
                sellerId = "me",
                sellerUnreadCount = 1,
                offerAmount = 150.0,
                updatedAt = nowTs
            )
        )

        val offersOnly = InAppNotificationBuilder.build(
            currentUserId = "me",
            conversations = convs,
            escrowOrders = emptyList(),
            myListings = emptyList(),
            activeListings = emptyList(),
            savedListingIds = emptySet(),
            followedSellerIds = emptySet(),
            verificationRequests = emptyList(),
            nowMillis = nowMs,
            prefs = NotificationPrefs(messagesEnabled = false, offersEnabled = true)
        ).map { it.kind }.toSet()

        assertTrue(NotificationKind.OFFER in offersOnly)
        assertFalse(NotificationKind.MESSAGE in offersOnly)

        val messagesOnly = InAppNotificationBuilder.build(
            currentUserId = "me",
            conversations = convs,
            escrowOrders = emptyList(),
            myListings = emptyList(),
            activeListings = emptyList(),
            savedListingIds = emptySet(),
            followedSellerIds = emptySet(),
            verificationRequests = emptyList(),
            nowMillis = nowMs,
            prefs = NotificationPrefs(messagesEnabled = true, offersEnabled = false)
        ).map { it.kind }.toSet()

        assertTrue(NotificationKind.MESSAGE in messagesOnly)
        assertFalse(NotificationKind.OFFER in messagesOnly)
    }

    @Test
    fun `expired own listing shows one tap relist button and invokes callback`() {
        var relistClicks = 0
        val expiredListing = Listing(
            id = "expired_1",
            title = "Standing Desk",
            description = "Electric dual motor desk",
            category = ListingCategory.PRODUCTS.name,
            price = 250.0,
            status = ListingStatus.EXPIRED.name,
            locationName = "Midtown",
            sellerId = "me",
            createdAt = Timestamp.now()
        )
        composeRule.setContent {
            TradePostTheme {
                ListingDetailScreen(
                    listing = expiredListing,
                    isSaved = false,
                    isOwnListing = true,
                    availablePromoCredits = 0L,
                    isBusy = false,
                    onBack = {},
                    onToggleSave = {},
                    onViewSeller = { _, _ -> },
                    onSendInquiry = { _, _ -> },
                    onEditListing = {},
                    onPromoteListing = { _, _ -> },
                    onMarkSold = {},
                    onDeleteListing = {},
                    onRenewListing = { relistClicks++ }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("detail_relist_button").assertIsDisplayed().performClick()
        assertEquals(1, relistClicks)
    }

    @Test
    fun `listing detail keeps single top bar save action without duplicate inline button`() {
        val listing = Listing(
            id = "active_1",
            title = "Ceramic Vase",
            description = "Handmade stoneware vase",
            category = ListingCategory.PRODUCTS.name,
            price = 40.0,
            status = ListingStatus.ACTIVE.name,
            locationName = "West End",
            sellerId = "other_seller",
            createdAt = Timestamp.now()
        )
        composeRule.setContent {
            TradePostTheme {
                ListingDetailScreen(
                    listing = listing,
                    isSaved = false,
                    isOwnListing = false,
                    availablePromoCredits = 0L,
                    isBusy = false,
                    onBack = {},
                    onToggleSave = {},
                    onViewSeller = { _, _ -> },
                    onSendInquiry = { _, _ -> },
                    onEditListing = {},
                    onPromoteListing = { _, _ -> },
                    onMarkSold = {},
                    onDeleteListing = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("detail_favourite_button").assertIsDisplayed()
        composeRule.onAllNodesWithTag("inline_favourite_button").assertCountEquals(0)
    }

    @Test
    fun `onboarding tour covers all 6 pages with back and skip`() {
        var dismissedCount = 0
        composeRule.setContent {
            TradePostTheme {
                OnboardingTourDialog(
                    onDismiss = { dismissedCount++ },
                    reducedMotion = true
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("onboarding_tour_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_step_label").assertTextContains("1 of 6")
        composeRule.onNodeWithTag("onboarding_skip_button").assertIsDisplayed()
        composeRule.onAllNodesWithTag("onboarding_back_button").assertCountEquals(0)

        composeRule.onNodeWithTag("onboarding_next_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("onboarding_step_label").assertTextContains("2 of 6")
        composeRule.onNodeWithTag("onboarding_back_button").assertIsDisplayed()

        // Step to AI Studio & Deep Research page (page 3) and verify updated copy
        composeRule.onNodeWithTag("onboarding_next_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("onboarding_step_label").assertTextContains("3 of 6")
        composeRule.onNodeWithText("AI Studio & Deep Research").assertIsDisplayed()

        composeRule.onNodeWithTag("onboarding_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("onboarding_step_label").assertTextContains("2 of 6")

        composeRule.onNodeWithTag("onboarding_skip_button").performClick()
        assertEquals(1, dismissedCount)
    }

    @Test
    fun `discover empty ad slot gates app admin button and dismisses cleanly`() {
        var adminOpened = 0
        var advertiseOpened = 0
        composeRule.setContent {
            TradePostTheme {
                DiscoverScreen(
                    listingsState = UiState.Success(emptyList()),
                    filterState = DiscoverFilterState(),
                    savedIds = emptySet(),
                    currentUserId = "admin_user",
                    isBusy = false,
                    onSearchChange = {},
                    onSelectCategory = {},
                    onToggleAttribute = { _, _ -> },
                    onApplyFilterOptions = { _, _, _, _, _ -> },
                    onClearFilters = {},
                    onListingClick = {},
                    onToggleSave = {},
                    onPostListingClick = {},
                    onSeedStarterClick = {},
                    isAdmin = true,
                    onOpenAdminAds = { adminOpened++ },
                    onOpenAdvertise = { advertiseOpened++ }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("empty_sponsored_ad_slot").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("discover_ad_admin_button").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(1, adminOpened)

        composeRule.onNodeWithTag("empty_ad_book_button").performScrollTo().performClick()
        assertEquals(1, advertiseOpened)

        composeRule.onNodeWithTag("empty_ad_dismiss_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("empty_sponsored_ad_slot").assertCountEquals(0)
    }

    @Test
    fun `discover empty ad slot hides app admin control for regular users`() {
        composeRule.setContent {
            TradePostTheme {
                DiscoverScreen(
                    listingsState = UiState.Success(emptyList()),
                    filterState = DiscoverFilterState(),
                    savedIds = emptySet(),
                    currentUserId = "regular_user",
                    isBusy = false,
                    onSearchChange = {},
                    onSelectCategory = {},
                    onToggleAttribute = { _, _ -> },
                    onApplyFilterOptions = { _, _, _, _, _ -> },
                    onClearFilters = {},
                    onListingClick = {},
                    onToggleSave = {},
                    onPostListingClick = {},
                    onSeedStarterClick = {},
                    isAdmin = false
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("empty_sponsored_ad_slot").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithTag("discover_ad_admin_button").assertCountEquals(0)
        composeRule.onNodeWithTag("discover_ad_advertise_top_button").performScrollTo().assertIsDisplayed()
    }
}

package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.example.model.AdCampaignStatus
import com.example.model.AdPaymentStatus
import com.example.model.AdPlacement
import com.example.model.AdvertisingCampaign
import com.example.model.Listing
import com.example.model.ListingStatus
import com.example.model.PriceType
import com.example.model.SellerProfile
import com.example.ui.components.AdvertiserShowcaseSheet
import com.example.ui.components.ListingCompareSheet
import com.example.ui.components.OnboardingTourDialog
import com.example.ui.components.StudentCampusPassSheet
import com.example.ui.screens.AiStudioTab
import com.example.ui.screens.DiscoverScreen
import com.example.ui.state.DiscoverFilterState
import com.example.ui.state.UiState
import com.example.ui.theme.TradePostTheme
import com.google.firebase.Timestamp
import java.util.Date
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NewFeaturesRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `onboarding role pills jump to students and sponsors with preview actions`() {
        var studentPassOpened = 0
        var adsShowcaseOpened = 0
        var dismissed = 0

        composeRule.setContent {
            TradePostTheme {
                OnboardingTourDialog(
                    onDismiss = { dismissed++ },
                    reducedMotion = true,
                    onOpenStudentPass = { studentPassOpened++ },
                    onOpenAdvertiserShowcase = { adsShowcaseOpened++ }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("onboarding_role_students").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("onboarding_step_label").assertTextContains("4 of 6")
        composeRule.onNodeWithTag("onboarding_open_student_pass_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(1, studentPassOpened)
        assertEquals(1, dismissed)

        composeRule.onNodeWithTag("onboarding_role_sponsors").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("onboarding_step_label").assertTextContains("5 of 6")
        composeRule.onNodeWithTag("onboarding_open_ads_showcase_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(1, adsShowcaseOpened)
    }

    @Test
    fun `student campus pass shows verified student badge and filters by university`() {
        var selectedCampus: String? = null
        var verifiedClicks = 0
        var postClicks = 0
        var budgetClicks = 0
        var swapClicks = 0

        val verifiedStudent = SellerProfile(
            userId = "student_1",
            displayName = "Aisha Khan",
            city = "Boston",
            countryName = "United States",
            verified = true,
            verificationMethod = "Verified Student Email",
            ratingAverage = 4.9,
            reviewCount = 8
        )

        composeRule.setContent {
            TradePostTheme {
                StudentCampusPassSheet(
                    profile = verifiedStudent,
                    currentCampusFilter = null,
                    availableCampuses = listOf("MIT" to 4, "Harvard" to 2),
                    isCloudSignedIn = true,
                    onSelectCampus = { selectedCampus = it },
                    onOpenVerification = { verifiedClicks++ },
                    onPostCampusListing = { postClicks++ },
                    onOpenStudentDeals = { budgetClicks++ },
                    onOpenSwapFilter = { swapClicks++ },
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("campus_pass_card").assertIsDisplayed()
        composeRule.onNodeWithText("Verified Student").assertIsDisplayed()
        composeRule.onNodeWithText("Aisha Khan").assertIsDisplayed()
        composeRule.onNodeWithText("Community marketplace pass only — not an official university or government ID.").assertIsDisplayed()

        composeRule.onNodeWithTag("crest_theme_ivy").performScrollTo().performClick()
        composeRule.onNodeWithTag("campus_pass_input").performScrollTo().performTextInput("Oxford")
        composeRule.onNodeWithTag("campus_pass_apply_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("Oxford", selectedCampus)

        composeRule.onNodeWithTag("campus_shortcut_budget").performScrollTo().performClick()
        composeRule.onNodeWithTag("campus_shortcut_swap").performScrollTo().performClick()
        composeRule.onNodeWithTag("campus_verify_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("campus_post_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(1, budgetClicks)
        assertEquals(1, swapClicks)
        assertEquals(1, verifiedClicks)
        assertEquals(1, postClicks)
    }

    @Test
    fun `advertiser showcase renders live ad preview watermark and booking action`() {
        var bookClicks = 0
        var openedCampaignId: String? = null
        val now = System.currentTimeMillis()
        val liveAd = AdvertisingCampaign(
            id = "ad_live_1",
            businessName = "Quad Coffee Roasters",
            headline = "Student Espresso Deal",
            description = "20% off with Campus Pass",
            destinationUrl = "https://example.com/coffee",
            placements = listOf(AdPlacement.HOMEPAGE_HERO.name),
            status = AdCampaignStatus.LIVE.name,
            paymentStatus = AdPaymentStatus.VERIFIED.name,
            startAt = Timestamp(Date(now - 60_000L)),
            endAt = Timestamp(Date(now + 86_400_000L))
        )

        composeRule.setContent {
            TradePostTheme {
                AdvertiserShowcaseSheet(
                    liveCampaigns = listOf(liveAd),
                    activeAreaLabel = "Downtown",
                    isAdmin = false,
                    onOpenAdvertise = { bookClicks++ },
                    onOpenAdminAds = {},
                    onOpenTransparency = {},
                    onOpenCampaign = { openedCampaignId = it.id },
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Live Sponsor Campaigns (1)").assertIsDisplayed()
        composeRule.onNodeWithText("Student Espresso Deal").performScrollTo().performClick()
        assertEquals("ad_live_1", openedCampaignId)

        composeRule.onNodeWithTag("ad_preview_placement_category_banner").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("advertiser_preview_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("AD PREVIEW · NOT LIVE").assertIsDisplayed()

        composeRule.onNodeWithTag("showcase_book_ad_button").performScrollTo().performClick()
        assertEquals(1, bookClicks)
    }

    @Test
    fun `listing compare sheet highlights lowest price and opens item`() {
        var openedId: String? = null
        var removedId: String? = null
        val items = listOf(
            Listing(id = "l1", title = "Road Bike A", price = 350.0, priceType = PriceType.FIXED.name, currencyCode = "USD", countryCode = "US", status = ListingStatus.ACTIVE.name),
            Listing(id = "l2", title = "Road Bike B", price = 280.0, priceType = PriceType.FIXED.name, currencyCode = "USD", countryCode = "US", status = ListingStatus.ACTIVE.name),
            Listing(id = "l3", title = "Road Bike C", price = 410.0, priceType = PriceType.FIXED.name, currencyCode = "USD", countryCode = "US", status = ListingStatus.ACTIVE.name)
        )

        composeRule.setContent {
            TradePostTheme {
                ListingCompareSheet(
                    listings = items,
                    sellersById = emptyMap(),
                    distanceProvider = { "1.2 km" },
                    onOpenListing = { openedId = it.id },
                    onRemoveListing = { removedId = it.id },
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("listing_compare_sheet").assertIsDisplayed()
        composeRule.onNodeWithText("Lowest price").assertIsDisplayed()
        composeRule.onNodeWithTag("compare_sheet_scroll_column").performTouchInput { swipeUp() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("compare_open_l2").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals("l2", openedId)
        assertTrue(removedId == null)
    }

    @Test
    fun `discover ask ai search pill opens AI studio with query and compare toggle shows bar`() {
        var aiTab: AiStudioTab? = null
        var aiQuery = ""
        var compareState = false
        val listings = listOf(
            Listing(id = "a1", title = "Desk Lamp", price = 15.0, priceType = PriceType.FIXED.name, currencyCode = "USD", countryCode = "US", status = ListingStatus.ACTIVE.name, sellerId = "s1"),
            Listing(id = "a2", title = "Office Chair", price = 60.0, priceType = PriceType.FIXED.name, currencyCode = "USD", countryCode = "US", status = ListingStatus.ACTIVE.name, sellerId = "s2")
        )

        composeRule.setContent {
            TradePostTheme {
                DiscoverScreen(
                    listingsState = UiState.Success(listings),
                    allActiveListings = listings,
                    filterState = DiscoverFilterState(query = "cheap study lamp"),
                    savedIds = emptySet(),
                    currentUserId = "me",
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
                    onOpenAiStudio = { tab, q ->
                        aiTab = tab
                        aiQuery = q
                    },
                    onCompareModeActiveChange = { compareState = it }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("ask_ai_query_chip").assertIsDisplayed().performClick()
        assertEquals(AiStudioTab.MATCH_GROUND, aiTab)
        assertEquals("cheap study lamp", aiQuery)

        composeRule.onNodeWithTag("discover_listings_list").performScrollToKey("discover_count_row")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("toggle_compare_mode_button").performClick()
        composeRule.waitForIdle()
        assertTrue(compareState)
        composeRule.onNodeWithTag("compare_floating_bar").assertIsDisplayed()
    }
}

package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.model.Listing
import com.example.model.ListingStatus
import com.example.model.PriceType
import com.example.model.SellerProfile
import com.example.ui.components.AdvertiserShowcaseSheet
import com.example.ui.components.NearbyExplorerMapSheet
import com.example.ui.components.StudentCampusPassSheet
import com.example.ui.components.computeNearbyMapPins
import com.example.ui.components.evaluateAdCreativeReadiness
import com.example.ui.theme.TradePostTheme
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
class NearbyAndReadinessTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `computeNearbyMapPins filters by real Haversine radius and falls back cleanly without coords`() {
        val near = Listing(id = "n1", title = "Near Bike", latitude = 37.775, longitude = -122.419, status = ListingStatus.ACTIVE.name)
        val far = Listing(id = "f1", title = "Far Desk", latitude = 37.900, longitude = -122.419, status = ListingStatus.ACTIVE.name)
        val noCoords = Listing(id = "x1", title = "Campus Book", status = ListingStatus.ACTIVE.name)

        val pins2km = computeNearbyMapPins(listOf(near, far, noCoords), centerLat = 37.774, centerLon = -122.419, maxRadiusKm = 2.0)
        assertTrue(pins2km.any { it.listing.id == "n1" && !it.isApproximateFallback })
        assertFalse(pins2km.any { it.listing.id == "f1" })
        assertTrue(pins2km.any { it.listing.id == "x1" && it.isApproximateFallback })
    }

    @Test
    fun `evaluateAdCreativeReadiness enforces https link and blocks risky claims`() {
        val good = evaluateAdCreativeReadiness("Quad Roasters", "20% off espresso for students", "https://example.com/deal")
        assertTrue(good.all { it.passed })

        val bad = evaluateAdCreativeReadiness("X", "Short", "http://insecure.test")
        assertFalse(bad.all { it.passed })
        assertEquals(1, bad.count { it.passed })

        val risky = evaluateAdCreativeReadiness("Quad", "Guaranteed profit crypto giveaway", "https://example.com/deal")
        assertEquals(3, risky.count { it.passed })
        assertFalse(risky.last().passed)
    }

    @Test
    fun `nearby map sheet switches pins and opens selected listing`() {
        var openedId: String? = null
        val items = listOf(
            Listing(
                id = "m1",
                title = "Organic Chemistry Textbook",
                price = 25.0,
                priceType = PriceType.FIXED.name,
                currencyCode = "USD",
                countryCode = "US",
                safeZoneName = "Main Library Steps",
                latitude = 37.775,
                longitude = -122.418,
                status = ListingStatus.ACTIVE.name
            ),
            Listing(
                id = "m2",
                title = "Dorm Mini Fridge",
                price = 45.0,
                priceType = PriceType.FIXED.name,
                currencyCode = "USD",
                countryCode = "US",
                latitude = 37.781,
                longitude = -122.412,
                status = ListingStatus.ACTIVE.name
            )
        )

        composeRule.setContent {
            TradePostTheme {
                NearbyExplorerMapSheet(
                    listings = items,
                    areaLabel = "Campus Town",
                    centerLat = 37.774,
                    centerLon = -122.419,
                    distanceUnit = "km",
                    onOpenListing = { openedId = it.id },
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nearby_map_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("nearby_map_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("nearby_map_pin_m2").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nearby_map_open_listing_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("m2", openedId)
    }

    @Test
    fun `student campus pass course search and map shortcut fire callbacks`() {
        var searchedCourse: String? = null
        var openedMap = 0
        composeRule.setContent {
            TradePostTheme {
                StudentCampusPassSheet(
                    profile = SellerProfile(userId = "u1", displayName = "Maya"),
                    currentCampusFilter = null,
                    availableCampuses = emptyList(),
                    isCloudSignedIn = false,
                    onSelectCampus = {},
                    onOpenVerification = {},
                    onPostCampusListing = {},
                    onOpenStudentDeals = {},
                    onOpenSwapFilter = {},
                    onDismiss = {},
                    onSearchCourseCode = { searchedCourse = it },
                    onOpenNearbyMap = { openedMap++ }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("campus_course_code_input").performScrollTo().performTextInput("CS 101")
        composeRule.onNodeWithTag("campus_course_code_search_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("CS 101", searchedCourse)

        composeRule.onNodeWithTag("campus_open_map_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(1, openedMap)
    }

    @Test
    fun `advertiser showcase renders creative policy readiness card and local listing count`() {
        composeRule.setContent {
            TradePostTheme {
                AdvertiserShowcaseSheet(
                    liveCampaigns = emptyList(),
                    activeAreaLabel = "Downtown",
                    isAdmin = false,
                    onOpenAdvertise = {},
                    onOpenAdminAds = {},
                    onOpenTransparency = {},
                    onOpenCampaign = {},
                    onDismiss = {},
                    activeListingsInAreaCount = 14
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("ad_readiness_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("4/4 checks").assertIsDisplayed()
        composeRule.onNodeWithText("Active local catalog context: 14 live listings in Downtown (impressions are tracked server-side once live).").assertIsDisplayed()
    }
}

package com.example

import android.appwidget.AppWidgetManager
import android.content.res.Configuration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.ai.TradePostAiOfflineGuards
import com.example.ai.TradePostAiService
import com.example.model.CategorySelection
import com.example.model.LaunchReadinessInspector
import com.example.model.Listing
import com.example.model.ListingStatus
import com.example.model.ModerationRiskLevel
import com.example.ui.components.CategoryBreadcrumbTrail
import com.example.ui.components.CategoryFilterBar
import com.example.ui.components.GuidedCameraScannerSheet
import com.example.ui.components.StudentCampusPassSheet
import com.example.ui.components.computeNearbyMapPins
import com.example.ui.theme.TradePostTheme
import com.example.widget.LocalTrustWidgetProvider
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HardeningAndLocalizationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun offlineGuards_flagsProhibitedAndOtpScams_andMatchesServiceWrapper() {
        val mod = TradePostAiOfflineGuards.evaluatePublishModerationOffline(
            title = "Guaranteed daily profit pyramid scheme",
            description = "Easy return",
            price = 50.0,
            existingListings = emptyList()
        )
        assertEquals(ModerationRiskLevel.HIGH_RISK, mod.riskLevel)
        assertEquals(ListingStatus.PENDING, mod.recommendedStatus)
        assertEquals(
            mod,
            TradePostAiService.evaluatePublishModerationOffline(
                title = "Guaranteed daily profit pyramid scheme",
                description = "Easy return",
                price = 50.0,
                existingListings = emptyList()
            )
        )

        val fraud = TradePostAiOfflineGuards.analyzeChatFraudOffline(
            "Send me the 6-digit verification code from your SMS"
        )
        assertEquals("HIGH", fraud.riskLevel)
        assertEquals("OTP_TAKEOVER", fraud.patternCategory)

        val benign = TradePostAiOfflineGuards.analyzeChatFraudOffline(
            "Can we meet at the campus library at 3 PM?"
        )
        assertEquals("LOW", benign.riskLevel)
        assertEquals("BENIGN", benign.patternCategory)
    }

    @Test
    fun guidedCameraSheet_showsPermissionRationaleAndFallbackPicker() {
        var fallbackClicked = false
        var dismissed = false

        composeRule.setContent {
            TradePostTheme {
                GuidedCameraScannerSheet(
                    remainingSlots = 4,
                    onCapturedPhoto = { _, _ -> },
                    onFallbackToPicker = { fallbackClicked = true },
                    onDismiss = { dismissed = true }
                )
            }
        }

        composeRule.onNodeWithTag("camera_permission_rationale").assertIsDisplayed()
        composeRule.onNodeWithTag("camera_mode_isbn_or_tag").performClick()
        composeRule.onNodeWithTag("camera_fallback_picker_button").performClick()

        assertTrue(fallbackClicked)
        assertTrue(dismissed)
    }

    @Test
    fun studentCampusPassSheet_wantedShortcutTriggersCallback() {
        var wantedClicked = false

        composeRule.setContent {
            TradePostTheme {
                StudentCampusPassSheet(
                    profile = null,
                    currentCampusFilter = null,
                    availableCampuses = listOf("Oxford" to 4),
                    isCloudSignedIn = false,
                    onSelectCampus = {},
                    onOpenVerification = {},
                    onPostCampusListing = {},
                    onOpenStudentDeals = {},
                    onOpenSwapFilter = {},
                    onOpenWantedFilter = { wantedClicked = true },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("campus_shortcut_wanted")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        assertTrue(wantedClicked)
    }

    @Test
    fun localizedStrings_resolveDistinctTranslationsAcrossSixLocalesIncludingArabicRtl() {
        val baseContext = ApplicationProvider.getApplicationContext<android.content.Context>()

        fun discoverLabelFor(lang: String): String {
            val cfg = Configuration(baseContext.resources.configuration)
            cfg.setLocale(Locale.forLanguageTag(lang))
            val localized = baseContext.createConfigurationContext(cfg)
            return localized.getString(R.string.nav_discover)
        }

        val en = discoverLabelFor("en")
        val de = discoverLabelFor("de")
        val fr = discoverLabelFor("fr")
        val es = discoverLabelFor("es")
        val hi = discoverLabelFor("hi")
        val ar = discoverLabelFor("ar")

        assertEquals("Discover", en)
        assertEquals("Entdecken", de)
        assertEquals("Découvrir", fr)
        assertEquals("Explorar", es)
        assertEquals("खोजें", hi)
        assertEquals("استكشاف", ar)
        assertNotEquals(en, de)
        assertNotEquals(en, fr)
        assertNotEquals(en, es)
        assertNotEquals(en, hi)
        assertNotEquals(en, ar)
        assertEquals(6, setOf(en, de, fr, es, hi, ar).size)
    }

    @Test
    fun launchReadinessInspector_reportsSixLocalesAndLiveTodoCount() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val snapshot = LaunchReadinessInspector.inspect(ctx)
        assertEquals(listOf("en", "de", "fr", "es", "hi", "ar"), snapshot.supportedLanguageCodes)
        assertTrue(snapshot.pendingOperatorTodos > 0)
        assertEquals(LaunchReadinessInspector.pendingOperatorTodoFields().size, snapshot.pendingOperatorTodos)
        assertTrue(!snapshot.allCoreChecksReady)
    }

    @Test
    fun computeNearbyMapPins_separatesOverlappingColocatedPinsWithinBounds() {
        val colocated = (1..3).map { idx ->
            Listing(
                id = "overlap_$idx",
                title = "Bike #$idx",
                latitude = 51.5074,
                longitude = -0.1278,
                locationName = "Central Library",
                safeZoneName = "Central Library"
            )
        }
        val pins = computeNearbyMapPins(
            listings = colocated,
            centerLat = 51.5000,
            centerLon = -0.1278,
            maxRadiusKm = 10.0
        )
        assertEquals(3, pins.size)
        for (i in pins.indices) {
            val r = sqrt(pins[i].relX * pins[i].relX + pins[i].relY * pins[i].relY)
            assertTrue("Pin radius $r exceeded 0.89f", r <= 0.89f)
            for (j in i + 1 until pins.size) {
                val dx = pins[j].relX - pins[i].relX
                val dy = pins[j].relY - pins[i].relY
                val dist = sqrt(dx * dx + dy * dy)
                assertTrue("Expected pins $i and $j separated, got $dist", dist >= 0.08f)
            }
        }
    }

    @Test
    fun localTrustWidgetProvider_persistsSnapshotAndUpdatesCleanly() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        LocalTrustWidgetProvider.saveSnapshot(
            context = ctx,
            savedCount = 7,
            unreadCount = 3,
            areaLabel = "  Oxford  "
        )
        val snapshot = LocalTrustWidgetProvider.readSnapshot(ctx)
        assertEquals(7, snapshot.savedCount)
        assertEquals(3, snapshot.unreadCount)
        assertEquals("Oxford", snapshot.areaLabel)

        val remoteViews = LocalTrustWidgetProvider.buildRemoteViews(ctx, snapshot)
        assertEquals(ctx.packageName, remoteViews.`package`)
        assertEquals(R.layout.widget_localtrust, remoteViews.layoutId)

        val provider = LocalTrustWidgetProvider()
        provider.onUpdate(ctx, AppWidgetManager.getInstance(ctx), intArrayOf())

        // Calling updateSnapshot with identical values must be a safe no-op
        LocalTrustWidgetProvider.updateSnapshot(ctx, 7, 3, "Oxford")
        assertEquals(snapshot, LocalTrustWidgetProvider.readSnapshot(ctx))
    }

    @Test
    fun singletonPreferencesStore_andCurrencyDefaultsAreConsistent() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val a = com.example.data.local.UserPreferencesStore.getInstance(ctx)
        val b = com.example.data.local.UserPreferencesStore.getInstance(ctx)
        assertTrue(a === b)

        val listingEntity = com.example.data.local.ListingEntity(
            id = "l1",
            sellerId = "s1",
            sellerName = "Seller",
            sellerAccountType = "PERSONAL",
            businessId = null,
            title = "Chair",
            description = "Wood",
            category = "PRODUCTS",
            price = 10.0,
            priceType = "FIXED",
            locationName = "Berlin",
            attributes = emptyMap(),
            tags = emptyList(),
            seoSlug = "chair",
            promotionTier = "NONE",
            promoted = false,
            status = "ACTIVE",
            inquiriesCount = 0L,
            createdAtMillis = 1L,
            updatedAtMillis = 1L
        )
        val savedEntity = com.example.data.local.SavedListingEntity(
            listingId = "l1",
            userId = "u1",
            title = "Chair",
            price = 10.0,
            priceType = "FIXED",
            category = "PRODUCTS",
            sellerName = "Seller",
            locationName = "Berlin",
            savedAtMillis = 1L
        )
        assertEquals(savedEntity.currencyCode, listingEntity.currencyCode)
    }

    @Test
    fun categorySelection_segmentsReturnsOrderedNonBlankHierarchy() {
        val full = CategorySelection(
            level1 = "Property",
            level2 = "Properties for Sale",
            level3 = "Houses",
            level4 = "Terrace / Link House"
        )
        assertEquals(
            listOf("Property", "Properties for Sale", "Houses", "Terrace / Link House"),
            full.segments()
        )
        val partial = CategorySelection(level1 = "Property", level2 = "", level3 = "Houses", level4 = "")
        assertEquals(listOf("Property"), partial.segments())
        assertEquals(emptyList<String>(), CategorySelection().segments())
    }

    @Test
    fun categoryBreadcrumbTrail_displaysAllFourLevelsAndInvokesSegmentJump() {
        var clickedPath: List<String?>? = null
        val selection = CategorySelection(
            level1 = "Property",
            level2 = "Properties for Sale",
            level3 = "Houses",
            level4 = "Terrace / Link House"
        )

        composeRule.setContent {
            TradePostTheme {
                CategoryBreadcrumbTrail(
                    selection = selection,
                    onSegmentClick = { l1, l2, l3, l4 ->
                        clickedPath = listOf(l1, l2, l3, l4)
                    }
                )
            }
        }

        composeRule.onNodeWithTag("detail_category_breadcrumb_trail").assertIsDisplayed()
        composeRule.onNodeWithTag("detail_breadcrumb_l1").assertIsDisplayed()
        composeRule.onNodeWithTag("detail_breadcrumb_l2").assertIsDisplayed().performClick()
        assertEquals(listOf("Property", "Properties for Sale", null, null), clickedPath)
        composeRule.onNodeWithTag("detail_breadcrumb_l3").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("detail_breadcrumb_l4").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun categoryFilterBar_showsBreadcrumbAndQuickSubRowAndDrillsDown() {
        var selectedL2: String? = null

        composeRule.setContent {
            TradePostTheme {
                CategoryFilterBar(
                    selectedL1 = "Property",
                    selectedL2 = null,
                    selectedL3 = null,
                    selectedL4 = null,
                    onSelectL1 = {},
                    onSelectL2 = { selectedL2 = it },
                    onSelectL3 = {},
                    onSelectL4 = {},
                    onSelectPath = { _, _, _, _ -> },
                    onClearCategory = {}
                )
            }
        }

        composeRule.onNodeWithTag("active_category_breadcrumb_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("breadcrumb_segment_l1").assertIsDisplayed()
        composeRule.onNodeWithTag("category_quick_sub_row").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_sub_l2_properties_for_sale")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        assertEquals("Properties for Sale", selectedL2)
    }

    @Test
    fun categoryBreadcrumbs_enforce48dpTouchTargets_andEverySegmentClicksProperly() {
        var lastPath: List<String?>? = null
        var cleared = false
        var selectedL4: String? = null
        val density = composeRule.density.density

        fun assertMin48dpTouch(tag: String) {
            val bounds = composeRule.onNodeWithTag(tag).fetchSemanticsNode().touchBoundsInRoot
            val widthDp = bounds.width / density
            val heightDp = bounds.height / density
            assertTrue("$tag touch width ${widthDp}dp < 48dp", widthDp >= 47.5f)
            assertTrue("$tag touch height ${heightDp}dp < 48dp", heightDp >= 47.5f)
        }

        composeRule.setContent {
            TradePostTheme {
                CategoryFilterBar(
                    selectedL1 = "Property",
                    selectedL2 = "Properties for Sale",
                    selectedL3 = "Houses",
                    selectedL4 = null,
                    onSelectL1 = {},
                    onSelectL2 = {},
                    onSelectL3 = {},
                    onSelectL4 = { selectedL4 = it },
                    onSelectPath = { l1, l2, l3, l4 -> lastPath = listOf(l1, l2, l3, l4) },
                    onClearCategory = { cleared = true }
                )
            }
        }
        composeRule.waitForIdle()

        assertMin48dpTouch("breadcrumb_segment_l1")
        assertMin48dpTouch("breadcrumb_segment_l2")
        assertMin48dpTouch("breadcrumb_segment_l3")
        assertMin48dpTouch("clear_category_hierarchy_button")
        assertMin48dpTouch("quick_sub_l4_terrace_link_house")

        composeRule.onNodeWithTag("breadcrumb_segment_l2").performScrollTo().performClick()
        assertEquals(listOf("Property", "Properties for Sale", null, null), lastPath)

        composeRule.onNodeWithTag("breadcrumb_segment_l1").performScrollTo().performClick()
        assertEquals(listOf("Property", null, null, null), lastPath)

        composeRule.onNodeWithTag("quick_sub_l4_terrace_link_house").performScrollTo().performClick()
        assertEquals("Terrace / Link House", selectedL4)

        composeRule.onNodeWithTag("clear_category_hierarchy_button").performClick()
        assertTrue(cleared)
    }

    @Test
    fun categoryFilterBar_tappingCurrentDeepestSegmentOpensPickerSheet() {
        composeRule.setContent {
            TradePostTheme {
                CategoryFilterBar(
                    selectedL1 = "Property",
                    selectedL2 = null,
                    selectedL3 = null,
                    selectedL4 = null,
                    onSelectL1 = {},
                    onSelectL2 = {},
                    onSelectL3 = {},
                    onSelectL4 = {},
                    onSelectPath = { _, _, _, _ -> },
                    onClearCategory = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("breadcrumb_segment_l1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sheet_cat_l1_dropdown").assertIsDisplayed()
    }
}

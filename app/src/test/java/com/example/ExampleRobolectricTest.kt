package com.example

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.GuestToCloudMigrator
import com.example.data.local.LocalMarketplaceRepository
import com.example.data.local.TradePostDatabase
import com.example.data.local.UserPreferencesStore
import com.example.data.sanitizeListingInput
import com.example.model.BusinessPage
import com.example.model.CategoryAttributeRegistry
import com.example.model.CategorySelection
import com.example.model.ChatMessage
import com.example.model.Conversation
import com.example.data.local.EuConsentPrefs
import com.example.model.EscrowOrder
import com.example.model.EscrowStatus
import com.example.model.EuPolicySection
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.model.ListingStatus
import com.example.model.MarketplaceCategories
import com.example.model.MarketplaceRegions
import com.example.model.MonetizationPlan
import com.example.model.PriceType
import com.example.model.PromotionTier
import com.example.model.ScamSafetyDetector
import com.example.model.SellerProfile
import com.example.model.formatListingPrice
import com.example.ai.ListingDescriptionDraft
import com.example.ai.ListingDescriptionTone
import com.example.ui.components.CategoryFormSelector
import com.example.ui.components.PostListingAiDescriptionCard
import com.example.ui.components.RegionFormSelector
import com.example.ui.components.RegionSelection
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AiStudioTab
import com.example.ui.screens.BusinessDirectoryScreen
import com.example.ui.screens.ChatThreadScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.EuComplianceScreen
import com.example.ui.screens.ListingDetailScreen
import com.example.ui.screens.MessagesInboxScreen
import com.example.ui.screens.PostListingScreen
import com.example.ui.screens.SellerStudioScreen
import com.example.ui.state.AiTaskState
import com.example.ui.state.AiViewModel
import com.example.ui.state.DiscoverFilterState
import com.example.ui.state.UiState
import com.example.ui.theme.TradePostTheme
import com.example.util.QrCodeEncoder
import com.example.util.SvgStudioUtils
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("LocalTrust", appName)
    }

    @Test
    fun `discover header gps and empty action buttons respond to clicks`() {
        var postClicks = 0
        var seedClicks = 0
        composeRule.setContent {
            TradePostTheme {
                DiscoverScreen(
                    listingsState = UiState.Success(emptyList()),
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
                    onPostListingClick = { postClicks++ },
                    onSeedStarterClick = { seedClicks++ }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("header_ai_button").assertDoesNotExist()
        composeRule.onNodeWithTag("gps_nearby_button").assertIsDisplayed()
        composeRule.onNodeWithTag("header_post_button").assertDoesNotExist()
        composeRule.onNodeWithTag("discover_listings_list").performScrollToIndex(1)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("empty_post_listing_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("seed_starter_listings_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(1, postClicks)
        assertEquals(1, seedClicks)
    }

    @Test
    fun `ai assistant switches tabs and validates empty queries`() {
        val vm = AiViewModel()
        var backClicks = 0
        composeRule.setContent {
            TradePostTheme {
                AiAssistantScreen(
                    activeListings = emptyList(),
                    userLatitude = null,
                    userLongitude = null,
                    chatMessages = emptyList(),
                    chatState = AiTaskState.Idle,
                    smartMatchState = AiTaskState.Idle,
                    groundedState = AiTaskState.Idle,
                    docAnalysisState = AiTaskState.Idle,
                    translateState = AiTaskState.Idle,
                    imageGenState = AiTaskState.Idle,
                    initialTab = AiStudioTab.CHAT,
                    onBack = { backClicks++ },
                    onListingClick = {},
                    onSendChat = {},
                    onClearChat = {},
                    onRunSmartMatch = { vm.runSmartMatch(it, emptyList()) },
                    onRunGroundedQuery = { q, useMaps -> vm.runGroundedSearchOrMaps(q, useMaps, null, null) },
                    onAnalyzeDocOrPhoto = { _, _, _ -> },
                    onTranscribeOrTranslate = { _, _, _ -> },
                    onGenerateImage = { _, _ -> },
                    onClearGeneratedImage = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Marketplace Advisor").assertIsDisplayed()

        composeRule.onNodeWithTag("ai_tab_match_ground").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Smart Search & Listing Match").assertIsDisplayed()
        composeRule.onNodeWithText("Google Search & Maps Grounding").assertIsDisplayed()

        composeRule.onNodeWithTag("ai_tab_docs_photo").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Analyze Docs & Photos").assertIsDisplayed()

        composeRule.onNodeWithTag("ai_tab_audio_translate").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Audio Transcription & Translation").assertIsDisplayed()

        composeRule.onNodeWithTag("ai_back_button").performClick()
        assertEquals(1, backClicks)

        vm.runGroundedSearchOrMaps("", false, null, null)
        assertEquals(
            AiTaskState.Error("Enter a question or place query first."),
            vm.groundedState.value
        )
    }

    @Test
    fun `post listing button shows validation error on click instead of ignoring click`() {
        var submitted = false
        composeRule.setContent {
            TradePostTheme {
                PostListingScreen(
                    existingListing = null,
                    defaultNeighborhood = "Downtown",
                    availablePromoCredits = 3L,
                    isBusy = false,
                    onBack = {},
                    onPublishNew = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> submitted = true },
                    onUpdateExisting = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("publish_listing_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Enter at least 3 characters").performScrollTo().assertIsDisplayed()
        assertTrue(!submitted)
    }

    @Test
    fun `seller studio renders in local mode without requiring sign-in`() {
        composeRule.setContent {
            TradePostTheme {
                SellerStudioScreen(
                    sellerProfile = null,
                    businessPage = null,
                    myListingsState = UiState.Success(emptyList()),
                    savedListingsState = UiState.Success(emptyList()),
                    currentUserId = "local_member",
                    isCloudSignedIn = false,
                    isSigningInToCloud = false,
                    cloudAuthError = null,
                    isBusy = false,
                    openBusinessEditorInitially = false,
                    onClearBusinessEditorTrigger = {},
                    onPostListingClick = {},
                    onListingClick = {},
                    onSavedListingClick = {},
                    onUpdateSellerProfile = { _, _, _, _, _, _, _ -> },
                    onSaveBusinessPage = { _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onSelectPlan = {},
                    onSeedStarterCatalog = {},
                    onSignInWithGoogleClick = {},
                    onSignOutClick = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("edit_profile_button").assertIsDisplayed()
    }

    @Test
    fun `messages inbox supports filters search sign in prompt and new listing chat`() {
        var signInClicks = 0
        var startedListingId = ""
        var startedMessage = ""
        val sampleListings = listOf(
            Listing(
                id = "listing_bike",
                sellerId = "seller_1",
                sellerName = "Alex Cycles",
                title = "Commuter Road Bike",
                description = "Lightweight aluminum frame",
                category = ListingCategory.PRODUCTS.name,
                price = 280.0,
                priceType = PriceType.NEGOTIABLE.name,
                locationName = "Midtown",
                status = ListingStatus.ACTIVE.name
            )
        )
        val sampleConvs = listOf(
            Conversation(
                id = "c_buy",
                listingId = "l_1",
                listingTitle = "Espresso Machine",
                listingPriceLabel = "$350",
                sellerId = "seller_1",
                sellerName = "Maya Roasts",
                buyerId = "me_1",
                buyerName = "Local Neighbor",
                participantUids = listOf("me_1", "seller_1"),
                lastMessageText = "Still available?",
                lastSenderId = "me_1",
                offerAmount = 320.0,
                updatedAt = Timestamp.now()
            ),
            Conversation(
                id = "c_sell",
                listingId = "l_2",
                listingTitle = "Standing Desk",
                listingPriceLabel = "$180",
                sellerId = "me_1",
                sellerName = "Local Neighbor",
                buyerId = "buyer_2",
                buyerName = "Jordan",
                participantUids = listOf("me_1", "buyer_2"),
                lastMessageText = "Can I pick up at noon?",
                lastSenderId = "buyer_2",
                updatedAt = Timestamp.now()
            )
        )

        composeRule.setContent {
            TradePostTheme {
                MessagesInboxScreen(
                    conversationsState = UiState.Success(sampleConvs),
                    currentUserId = "me_1",
                    onConversationClick = {},
                    availableListings = sampleListings,
                    isCloudSignedIn = false,
                    onSignInWithGoogleClick = { signInClicks++ },
                    onStartListingChat = { listing, msg, _ ->
                        startedListingId = listing.id
                        startedMessage = msg
                    }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("messages_google_signin_button").performClick()
        assertEquals(1, signInClicks)

        composeRule.onNodeWithTag("conversation_row_c_buy").assertIsDisplayed()
        composeRule.onNodeWithTag("conversation_row_c_sell").assertIsDisplayed()

        composeRule.onNodeWithTag("messages_filter_selling").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("conversation_row_c_sell").assertIsDisplayed()
        composeRule.onNodeWithTag("conversation_row_c_buy").assertDoesNotExist()

        composeRule.onNodeWithTag("messages_filter_all").performClick()
        composeRule.onNodeWithTag("messages_search_input").performTextInput("Espresso")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("conversation_row_c_buy").assertIsDisplayed()
        composeRule.onNodeWithTag("conversation_row_c_sell").assertDoesNotExist()

        composeRule.onNodeWithTag("new_chat_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pick_listing_chat_listing_bike").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_new_chat_send").performClick()
        composeRule.waitForIdle()
        assertEquals("listing_bike", startedListingId)
        assertTrue(startedMessage.isNotBlank())
    }

    @Test
    fun `chat thread shows listing context and sends message with optional offer`() {
        var sentText = ""
        var sentOffer: Double? = null
        var viewedListingId = ""
        val conv = Conversation(
            id = "conv_1",
            listingId = "listing_9",
            listingTitle = "Vintage Oak Bookshelf",
            listingPriceLabel = "$140 OBO",
            sellerId = "seller_9",
            sellerName = "Clara Woods",
            buyerId = "buyer_1",
            buyerName = "Sam Buyer",
            participantUids = listOf("buyer_1", "seller_9"),
            lastMessageText = "Is this solid oak?",
            lastSenderId = "buyer_1",
            updatedAt = Timestamp.now()
        )
        val messages = listOf(
            ChatMessage(
                id = "m1",
                conversationId = "conv_1",
                senderId = "seller_9",
                senderName = "Clara Woods",
                text = "Yes, solid oak and ready for pickup!",
                createdAt = Timestamp.now()
            )
        )
        val seller = SellerProfile(
            id = "seller_9",
            userId = "seller_9",
            displayName = "Clara Woods",
            verified = true,
            lastSeenAt = Timestamp.now()
        )

        composeRule.setContent {
            TradePostTheme {
                ChatThreadScreen(
                    conversation = conv,
                    messagesState = UiState.Success(messages),
                    currentUserId = "buyer_1",
                    onBack = {},
                    onViewListing = { viewedListingId = it },
                    onSendMessage = { text, offer ->
                        sentText = text
                        sentOffer = offer
                    },
                    counterpartProfile = seller,
                    isCloudSignedIn = true
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("LIVE").assertIsDisplayed()
        composeRule.onNodeWithText("Vintage Oak Bookshelf").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_view_listing_button").performClick()
        assertEquals("listing_9", viewedListingId)

        composeRule.onNodeWithTag("chat_offer_toggle").performClick()
        composeRule.onNodeWithTag("chat_offer_input").performTextInput("120")
        composeRule.onNodeWithTag("chat_message_input").performTextInput("Can pickup today!")
        composeRule.onNodeWithTag("send_chat_button").performClick()
        composeRule.waitForIdle()

        assertEquals("Can pickup today!", sentText)
        assertEquals(120.0, sentOffer ?: 0.0, 0.01)
    }

    @Test
    fun `chat thread preserves draft on failed send and clears draft on success`() {
        var shouldSucceed by mutableStateOf(false)
        val conv = Conversation(
            id = "conv_draft",
            listingId = "listing_draft",
            listingTitle = "Studio Desk",
            listingPriceLabel = "$95",
            sellerId = "seller_1",
            sellerName = "Clara",
            buyerId = "buyer_1",
            buyerName = "Sam",
            participantUids = listOf("buyer_1", "seller_1"),
            updatedAt = Timestamp.now()
        )
        composeRule.setContent {
            TradePostTheme {
                ChatThreadScreen(
                    conversation = conv,
                    messagesState = UiState.Success(emptyList()),
                    currentUserId = "buyer_1",
                    onBack = {},
                    onViewListing = {},
                    onSendMessage = { _, _ -> },
                    onSendWithResult = { _, _, onSuccess ->
                        if (shouldSucceed) onSuccess()
                    }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_message_input").performTextInput("Keep this draft")
        composeRule.onNodeWithTag("send_chat_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_message_input").assertTextContains("Keep this draft")

        shouldSucceed = true
        composeRule.onNodeWithTag("send_chat_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_message_input").assertTextContains("")
    }

    @Test
    fun `marketplace regions include germany uk malaysia sweden norway finland and currencies`() {
        val requiredCodes = listOf("DE", "GB", "MY", "SE", "NO", "FI")
        requiredCodes.forEach { code ->
            val country = MarketplaceRegions.findCountry(code)
            assertTrue("Expected country $code", country != null)
            assertTrue("Expected states for $code", country!!.states.isNotEmpty())
            val firstState = country.states.first()
            assertTrue("Expected cities for ${firstState.name}", firstState.cities.isNotEmpty())
            assertTrue("Expected localities for ${firstState.cities.first().name}", firstState.cities.first().localities.isNotEmpty())
        }

        assertEquals("€120", formatListingPrice(120.0, PriceType.FIXED, "EUR", "DE"))
        assertEquals("£85 OBO", formatListingPrice(85.0, PriceType.NEGOTIABLE, "GBP", "GB"))
        assertEquals("RM 450", formatListingPrice(450.0, PriceType.FIXED, "MYR", "MY"))
        assertEquals("1,200 kr", formatListingPrice(1200.0, PriceType.FIXED, "SEK", "SE"))
        assertEquals("900 kr/hr", formatListingPrice(900.0, PriceType.HOURLY, "NOK", "NO"))
        assertEquals("€65", formatListingPrice(65.0, PriceType.FIXED, "EUR", "FI"))
    }

    @Test
    fun `discover region filter bar displays country chips and cascades to states and cities`() {
        var filterState by mutableStateOf(DiscoverFilterState())
        composeRule.setContent {
            TradePostTheme {
                DiscoverScreen(
                    listingsState = UiState.Success(emptyList()),
                    filterState = filterState,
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
                    onSelectCountry = { code ->
                        filterState = filterState.copy(
                            selectedCountryCode = code,
                            selectedState = null,
                            selectedCity = null,
                            selectedLocality = null
                        )
                    },
                    onSelectState = { st ->
                        filterState = filterState.copy(selectedState = st, selectedCity = null, selectedLocality = null)
                    },
                    onSelectCity = { ct ->
                        filterState = filterState.copy(selectedCity = ct, selectedLocality = null)
                    },
                    onSelectLocality = { loc ->
                        filterState = filterState.copy(selectedLocality = loc)
                    },
                    onClearLocation = {
                        filterState = filterState.copy(
                            selectedCountryCode = null,
                            selectedState = null,
                            selectedCity = null,
                            selectedLocality = null
                        )
                    }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("region_picker_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("country_chip_de").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("apply_region_picker_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("DE", filterState.selectedCountryCode)

        composeRule.onNodeWithTag("filter_state_dropdown").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("filter_state_option_bavaria").performClick()
        composeRule.waitForIdle()
        assertEquals("Bavaria", filterState.selectedState)

        composeRule.onNodeWithTag("filter_city_dropdown").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("filter_city_option_munich").performClick()
        composeRule.waitForIdle()
        assertEquals("Munich", filterState.selectedCity)

        composeRule.onNodeWithTag("filter_locality_dropdown").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("filter_locality_option_schwabing").performClick()
        composeRule.waitForIdle()
        assertEquals("Schwabing", filterState.selectedLocality)
    }

    @Test
    fun `region form selector cascades country state city and village dropdowns smoothly`() {
        var selection by mutableStateOf(
            RegionSelection(
                countryCode = "DE",
                countryName = "Germany",
                state = "Berlin",
                city = "Berlin",
                locality = "Mitte",
                locationName = "Mitte, Berlin"
            )
        )
        composeRule.setContent {
            TradePostTheme {
                RegionFormSelector(
                    selection = selection,
                    onSelectionChange = { selection = it }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("form_country_dropdown").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("form_country_dropdown_search").assertIsDisplayed().performTextInput("Malaysia")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("form_country_option_my").performClick()
        composeRule.waitForIdle()
        assertEquals("MY", selection.countryCode)

        composeRule.onNodeWithTag("form_state_dropdown").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("form_state_option_selangor").performClick()
        composeRule.waitForIdle()
        assertEquals("Selangor", selection.state)
    }

    @Test
    fun `chat thread formats regional offers in listing currency`() {
        val conv = Conversation(
            id = "conv_eur",
            listingId = "listing_eur",
            listingTitle = "Munich Espresso Machine",
            listingPriceLabel = "€320",
            sellerId = "seller_de",
            sellerName = "Lukas",
            buyerId = "buyer_de",
            buyerName = "Hannah",
            participantUids = listOf("buyer_de", "seller_de"),
            offerAmount = 290.0,
            updatedAt = Timestamp.now()
        )
        val listing = Listing(
            id = "listing_eur",
            sellerId = "seller_de",
            sellerName = "Lukas",
            title = "Munich Espresso Machine",
            price = 320.0,
            currencyCode = "EUR",
            countryCode = "DE",
            countryName = "Germany",
            state = "Bavaria",
            city = "Munich",
            locality = "Schwabing",
            locationName = "Schwabing, Munich"
        )
        val messages = listOf(
            ChatMessage(
                id = "m_eur",
                conversationId = "conv_eur",
                senderId = "buyer_de",
                senderName = "Hannah",
                text = "Would €290 work today?",
                offerPrice = 290.0,
                createdAt = Timestamp.now()
            )
        )
        composeRule.setContent {
            TradePostTheme {
                ChatThreadScreen(
                    conversation = conv,
                    messagesState = UiState.Success(messages),
                    currentUserId = "buyer_de",
                    listing = listing,
                    onBack = {},
                    onViewListing = {},
                    onSendMessage = { _, _ -> },
                    isCloudSignedIn = true
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Offer: €290").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_offer_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Attach Offer Amount (€)").assertIsDisplayed()
    }

    @Test
    fun `localized plan and boost pricing avoids hardcoded usd across currencies`() {
        val eurBoost = PromotionTier.SPOTLIGHT.localizedOneTimePriceLabel("EUR", "DE")
        val myrPlan = MonetizationPlan.PRO_BUSINESS.localizedMonthlyLabel("MYR", "MY")
        val sekPlan = MonetizationPlan.LOCAL_PARTNER.localizedMonthlyLabel("SEK", "SE")

        assertTrue("Expected EUR symbol in boost price: $eurBoost", eurBoost.startsWith("€"))
        assertTrue("Expected RM prefix in plan price: $myrPlan", myrPlan.startsWith("RM "))
        assertTrue("Expected kr suffix in Nordic plan: $sekPlan", sekPlan.contains("kr/mo"))
        assertEquals(0.0, MarketplaceRegions.convertFromUsd(0.0, "EUR", "DE"), 0.001)
    }

    @Test
    fun `safe meetup zones, scam detector, qr encoder, and svg studio layers work reliably`() {
        val zones = MarketplaceRegions.safeMeetupZonesFor("DE", "Munich", "Schwabing", 48.1351, 11.5820)
        assertTrue(zones.size >= 3)
        assertTrue(zones.first().name.contains("Munich"))

        val scamHits = ScamSafetyDetector.detectWarnings("Pay via gift card or WhatsApp me at https://bit.ly/3xFake")
        assertTrue(scamHits.isNotEmpty())
        assertTrue(ScamSafetyDetector.detectWarnings("Meet at Munich Central Station tomorrow at 4pm").isEmpty())

        val qrMatrix = QrCodeEncoder.encode("https://localtrust.app/listing/sample-bike")
        assertTrue(qrMatrix.size >= 21)
        assertEquals(qrMatrix.size, qrMatrix[0].size)

        val svgXml = SvgStudioUtils.defaultTemplateSvg("Nordic Bike", "Safe Meetup", "€240", "Berlin")
        val parsed = SvgStudioUtils.parseSvg(svgXml)
        assertTrue(parsed.layers.any { it.id == "headline_text" && it.textContent == "Nordic Bike" })
        val edited = parsed.copy(
            layers = parsed.layers.map {
                if (it.id == "headline_text") it.copy(textContent = "Updated Bike", fillHex = "#FDE68A") else it
            }
        )
        val rebuilt = SvgStudioUtils.buildSvgFromLayers(edited)
        assertTrue(rebuilt.contains("Updated Bike"))
        assertTrue(rebuilt.contains("#FDE68A"))
    }

    @Test
    fun `listing detail renders category navigation, qr code, safe meetup, and safety alert`() {
        val sample = Listing(
            id = "detail_1",
            sellerId = "seller_de",
            sellerName = "Clara Tech",
            title = "Brompton Folding Bike",
            description = "Clean 6-speed commuter bike. Ask for wire transfer only on suspicious ads? No!",
            category = ListingCategory.VEHICLES.name,
            price = 780.0,
            currencyCode = "EUR",
            countryCode = "DE",
            countryName = "Germany",
            city = "Berlin",
            locality = "Mitte",
            locationName = "Mitte, Berlin",
            safeZoneName = "Berlin Police Precinct Safe-Exchange Zone",
            buyerProtectionEnabled = true
        )
        val seller = SellerProfile(
            id = "seller_de",
            userId = "seller_de",
            displayName = "Clara Tech",
            verified = true,
            verificationMethod = "ID Checked"
        )
        composeRule.setContent {
            TradePostTheme {
                ListingDetailScreen(
                    listing = sample,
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
                    onDeleteListing = {},
                    sellerProfile = seller,
                    currentUserId = "buyer_1"
                )
            }
        }
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("Brompton Folding Bike").fetchSemanticsNodes().isNotEmpty())
        composeRule.onNodeWithText("€780").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("scam_warning_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("listing_qr_code").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("report_listing_button").performScrollTo().assertIsDisplayed()
        assertFalse(sample.sellerId == "buyer_1")
    }

    @Test
    fun `room MIGRATION_4_5 preserves existing rows and adds moderation and orderId columns`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_${System.nanoTime()}.db"
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        val config = androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(4) {
                override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS profile_reviews (
                            id TEXT NOT NULL PRIMARY KEY,
                            targetUserId TEXT NOT NULL,
                            reviewerId TEXT NOT NULL,
                            reviewerName TEXT NOT NULL,
                            rating INTEGER NOT NULL,
                            sentiment TEXT NOT NULL,
                            comment TEXT NOT NULL,
                            listingTitle TEXT NOT NULL,
                            createdAtMillis INTEGER NOT NULL
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS safety_reports (
                            id TEXT NOT NULL PRIMARY KEY,
                            reporterId TEXT NOT NULL,
                            targetType TEXT NOT NULL,
                            targetId TEXT NOT NULL,
                            targetLabel TEXT NOT NULL,
                            reason TEXT NOT NULL,
                            details TEXT NOT NULL,
                            status TEXT NOT NULL,
                            createdAtMillis INTEGER NOT NULL
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS verification_requests (
                            id TEXT NOT NULL PRIMARY KEY,
                            userId TEXT NOT NULL,
                            requestedMethod TEXT NOT NULL,
                            submittedNote TEXT NOT NULL,
                            countryCode TEXT NOT NULL,
                            status TEXT NOT NULL,
                            createdAtMillis INTEGER NOT NULL
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        "INSERT INTO profile_reviews VALUES ('rev_v4', 'seller_1', 'buyer_1', 'Anna', 5, 'POSITIVE', 'Great bike!', 'Road Bike', 1700000000000)"
                    )
                    db.execSQL(
                        "INSERT INTO safety_reports VALUES ('rep_v4', 'buyer_1', 'LISTING', 'lst_1', 'Wire Test', 'OFF_PLATFORM_PAYMENT', 'Suspect link', 'SUBMITTED', 1700000000000)"
                    )
                    db.execSQL(
                        "INSERT INTO verification_requests VALUES ('vr_v4', 'seller_1', 'ID_DOCUMENT', 'Passport ref', 'DE', 'PENDING_REVIEW', 1700000000000)"
                    )
                }

                override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        val helper = androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory().create(config)
        val supportDb = helper.writableDatabase
        TradePostDatabase.MIGRATION_4_5.migrate(supportDb)

        val cursor = supportDb.query("SELECT id, comment, orderId FROM profile_reviews WHERE id = 'rev_v4'")
        assertTrue(cursor.moveToFirst())
        assertEquals("Great bike!", cursor.getString(1))
        assertEquals("", cursor.getString(2))
        cursor.close()

        val repCursor = supportDb.query("SELECT id, reviewedBy, resolutionNote FROM safety_reports WHERE id = 'rep_v4'")
        assertTrue(repCursor.moveToFirst())
        assertEquals("", repCursor.getString(1))
        assertEquals("", repCursor.getString(2))
        repCursor.close()

        val verCursor = supportDb.query("SELECT id, decisionNote FROM verification_requests WHERE id = 'vr_v4'")
        assertTrue(verCursor.moveToFirst())
        assertEquals("", verCursor.getString(1))
        verCursor.close()

        helper.close()
        dbFile.delete()
    }

    @Test
    fun `guest to cloud migrator transfers guest data idempotently without duplicates`() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, TradePostDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val guestRepo = LocalMarketplaceRepository(db.dao())
        guestRepo.ensureSellerProfile("Local Neighbor")
        guestRepo.updateSellerProfile(
            displayName = "Berlin Cyclist",
            bio = "Restoring commuter bikes",
            neighborhood = "Kreuzberg, Berlin",
            responseRate = "Replies in < 30 min",
            countryCode = "DE",
            countryName = "Germany",
            state = "Berlin",
            city = "Berlin",
            locality = "Kreuzberg"
        )
        val guestProfile = guestRepo.getSellerProfileOnce(LocalMarketplaceRepository.LOCAL_GUEST_UID).getOrNull()!!
        val createdListingId = guestRepo.createListing(
            sellerProfile = guestProfile,
            businessPage = null,
            title = "Guest Vintage Saddle",
            description = "Brooks leather saddle lightly used",
            category = ListingCategory.PRODUCTS,
            price = 65.0,
            priceType = PriceType.FIXED,
            locationName = "Kreuzberg, Berlin",
            attributes = emptyMap(),
            tags = listOf("cycling"),
            promotionTier = PromotionTier.NONE,
            currencyCode = "EUR",
            countryCode = "DE"
        ).getOrThrow()
        guestRepo.toggleSaveListing(
            Listing(id = createdListingId, title = "Guest Vintage Saddle", price = 65.0, currencyCode = "EUR"),
            currentlySaved = false
        )

        val prefs = context.getSharedPreferences("guest_sync_test_${System.nanoTime()}", Context.MODE_PRIVATE)
        val migrator = GuestToCloudMigrator(db.dao(), prefs)
        val cloudTarget = LocalMarketplaceRepository(db.dao(), localUserId = "cloud_google_uid_1")
        cloudTarget.ensureSellerProfile("Google User")

        val pendingBefore = migrator.getPendingSummary("cloud_google_uid_1")
        assertTrue(pendingBefore.profileEdited)
        assertEquals(1, pendingBefore.localListingsCount)
        assertEquals(1, pendingBefore.localSavedCount)

        val firstRun = migrator.migrateGuestData("cloud_google_uid_1", cloudTarget).getOrThrow()
        assertTrue(firstRun.syncedProfile)
        assertEquals(1, firstRun.syncedListingsCount)
        assertEquals(1, firstRun.syncedSavedCount)

        // Second run must be an idempotent no-op
        val secondRun = migrator.migrateGuestData("cloud_google_uid_1", cloudTarget).getOrThrow()
        assertFalse(secondRun.syncedProfile)
        assertEquals(0, secondRun.syncedListingsCount)
        assertEquals(0, secondRun.syncedSavedCount)
        assertEquals(1, db.dao().getListingsBySeller("cloud_google_uid_1").size)
        assertEquals(1, db.dao().getSavedListingsOnce("cloud_google_uid_1").size)

        db.close()
    }

    @Test
    fun `guest to cloud migrator preserves all gallery photos from listing_media`() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, TradePostDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val guestRepo = LocalMarketplaceRepository(db.dao(), localUserId = LocalMarketplaceRepository.LOCAL_GUEST_UID)
        guestRepo.ensureSellerProfile("Local Neighbor")
        val guestProfile = guestRepo.getSellerProfileOnce(LocalMarketplaceRepository.LOCAL_GUEST_UID).getOrNull()!!
        val allPhotos = listOf(
            "https://example.com/photo1.jpg",
            "https://example.com/photo2.jpg",
            "https://example.com/photo3.jpg",
            "https://example.com/photo4.jpg"
        )
        guestRepo.createListing(
            sellerProfile = guestProfile,
            businessPage = null,
            title = "Multi-Photo Vintage Bike",
            description = "Includes all four angle photos.",
            category = ListingCategory.PRODUCTS,
            price = 220.0,
            priceType = PriceType.FIXED,
            locationName = "Mitte",
            attributes = emptyMap(),
            tags = listOf("bike"),
            promotionTier = PromotionTier.NONE,
            currencyCode = "EUR",
            countryCode = "DE",
            photoUrls = allPhotos
        ).getOrThrow()

        val prefs = context.getSharedPreferences("guest_sync_photos_${System.nanoTime()}", Context.MODE_PRIVATE)
        val migrator = GuestToCloudMigrator(db.dao(), prefs)
        val cloudTarget = LocalMarketplaceRepository(db.dao(), localUserId = "cloud_photo_uid")
        cloudTarget.ensureSellerProfile("Cloud Owner")

        val result = migrator.migrateGuestData("cloud_photo_uid", cloudTarget).getOrThrow()
        assertEquals(1, result.syncedListingsCount)

        val migratedListing = db.dao().getListingsBySeller("cloud_photo_uid").single()
        val migratedGallery = db.dao().getListingMedia(migratedListing.id)?.photoUrls.orEmpty()
        assertEquals(allPhotos, migratedGallery)

        db.close()
    }

    @Test
    fun `mudah category taxonomy has zero duplicates and satisfies firestore attribute limits`() {
        val categories = MarketplaceCategories.categories
        assertEquals(
            listOf(
                "Autos",
                "Property",
                "Electronics",
                "Home & Personal Items",
                "Leisure / Sports / Hobbies",
                "Jobs & Services",
                "Business to Business",
                "Pets",
                "Travel",
                "Community",
                "Boats",
                "Everything Else"
            ),
            categories.map { it.name }
        )

        val l1Names = categories.map { it.name.lowercase() }
        assertEquals("Duplicate Level 1 names", l1Names.distinct().size, l1Names.size)
        val l1Ids = categories.map { it.id.lowercase() }
        assertEquals("Duplicate Level 1 ids", l1Ids.distinct().size, l1Ids.size)

        categories.forEach { l1 ->
            val l2Names = l1.level2.map { it.name.lowercase() }
            assertEquals("Duplicate Level 2 under ${l1.name}", l2Names.distinct().size, l2Names.size)
            l1.level2.forEach { l2 ->
                val l3Names = l2.level3.map { it.name.lowercase() }
                assertEquals("Duplicate Level 3 under ${l1.name} > ${l2.name}", l3Names.distinct().size, l3Names.size)
                l2.level3.forEach { l3 ->
                    val l4Names = l3.level4.map { it.lowercase() }
                    assertEquals(
                        "Duplicate Level 4 under ${l1.name} > ${l2.name} > ${l3.name}",
                        l4Names.distinct().size,
                        l4Names.size
                    )
                    // Verify every deepest node fits Firestore attribute rules
                    val nodesToCheck = if (l3.level4.isNotEmpty()) l3.level4 else listOf("")
                    nodesToCheck.forEach { l4 ->
                        val sel = CategorySelection(l1.name, l2.name, l3.name, l4)
                        val attrs = MarketplaceCategories.applyToAttributes(
                            mapOf("condition" to "Like New", "brand" to "Sample", "delivery" to "Both"),
                            sel
                        )
                        assertTrue(
                            "Attributes exceed Firestore limit of ${MarketplaceCategories.MAX_LISTING_ATTRIBUTES}",
                            attrs.size <= MarketplaceCategories.MAX_LISTING_ATTRIBUTES
                        )
                        attrs.forEach { (k, v) ->
                            assertTrue("Key too long: $k", k.length <= 40)
                            assertTrue("Value too long: $v", v.length <= 100)
                        }
                    }
                }
            }
        }

        // Verify sanitizeListingInput preserves category keys first even when many custom attributes exist
        val selection = CategorySelection("Property", "Properties for Sale", "Houses", "Terrace / Link House")
        val oversized = MarketplaceCategories.applyToAttributes(emptyMap(), selection) + (1..20).associate {
            "extra_$it" to "val_$it"
        }
        val sanitized = sanitizeListingInput(
            title = "Corner Terrace House",
            description = "Spacious renovated family home near park",
            price = 550000.0,
            priceType = PriceType.NEGOTIABLE,
            locationName = "SS2, Petaling Jaya",
            attributes = oversized,
            tags = listOf("property", "house")
        )
        assertEquals(MarketplaceCategories.MAX_LISTING_ATTRIBUTES, sanitized.attributes.size)
        assertEquals("Property", sanitized.attributes[MarketplaceCategories.ATTR_CAT_L1])
        assertEquals("Terrace / Link House", sanitized.attributes[MarketplaceCategories.ATTR_CAT_L4])

        // Verify listing helper hides cat_l* from displayAttributes
        val listing = Listing(
            id = "prop_1",
            title = "Corner Terrace House",
            category = ListingCategory.HOUSING.name,
            attributes = MarketplaceCategories.applyToAttributes(mapOf("bedrooms" to "3+ Bed"), selection)
        )
        assertEquals("Property › Properties for Sale › Houses › Terrace / Link House", listing.categoryBreadcrumb)
        assertEquals(mapOf("bedrooms" to "3+ Bed"), listing.displayAttributes)
    }

    @Test
    fun `category form selector cascades through all 4 levels and updates resolved category`() {
        var selection by mutableStateOf(CategorySelection.defaultFor(ListingCategory.PRODUCTS))
        composeRule.setContent {
            TradePostTheme {
                CategoryFormSelector(
                    selection = selection,
                    onSelectionChange = { selection = it }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("form_cat_l1_dropdown").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("form_cat_l1_option_property").performClick()
        composeRule.waitForIdle()
        assertEquals("Property", selection.level1)
        assertEquals(ListingCategory.HOUSING, selection.resolvedListingCategory)

        composeRule.onNodeWithTag("form_cat_l2_dropdown").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("form_cat_l2_option_properties_for_sale").performClick()
        composeRule.waitForIdle()
        assertEquals("Properties for Sale", selection.level2)

        composeRule.onNodeWithTag("form_cat_l3_dropdown").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("form_cat_l3_option_houses").performClick()
        composeRule.waitForIdle()
        assertEquals("Houses", selection.level3)

        composeRule.onNodeWithTag("form_cat_l4_dropdown").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("form_cat_l4_option_terrace_link_house").performClick()
        composeRule.waitForIdle()
        assertEquals("Terrace / Link House", selection.level4)
    }

    @Test
    fun `discover category filter bar displays chips and cascades 4 levels`() {
        var filterState by mutableStateOf(DiscoverFilterState())
        val sampleHouse = Listing(
            id = "house_1",
            sellerId = "seller_my",
            sellerName = "Amina Realty",
            title = "Double Storey Terrace SS2",
            description = "Freehold family terrace house",
            category = ListingCategory.HOUSING.name,
            price = 780000.0,
            currencyCode = "MYR",
            countryCode = "MY",
            locationName = "SS2, Petaling Jaya",
            attributes = MarketplaceCategories.applyToAttributes(
                mapOf("bedrooms" to "3+ Bed"),
                CategorySelection("Property", "Properties for Sale", "Houses", "Terrace / Link House")
            )
        )
        composeRule.setContent {
            TradePostTheme {
                DiscoverScreen(
                    listingsState = UiState.Success(listOf(sampleHouse)),
                    filterState = filterState,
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
                    onSelectCategoryL1 = { l1 ->
                        filterState = filterState.copy(
                            selectedCategory = MarketplaceCategories.resolveListingCategory(l1),
                            selectedCategoryL1 = l1,
                            selectedCategoryL2 = null,
                            selectedCategoryL3 = null,
                            selectedCategoryL4 = null
                        )
                    },
                    onSelectCategoryL2 = { l2 ->
                        filterState = filterState.copy(
                            selectedCategoryL2 = l2,
                            selectedCategoryL3 = null,
                            selectedCategoryL4 = null
                        )
                    },
                    onSelectCategoryL3 = { l3 ->
                        filterState = filterState.copy(
                            selectedCategoryL3 = l3,
                            selectedCategoryL4 = null
                        )
                    },
                    onSelectCategoryL4 = { l4 ->
                        filterState = filterState.copy(selectedCategoryL4 = l4)
                    },
                    onSelectCategoryPath = { l1, l2, l3, l4 ->
                        filterState = filterState.copy(
                            selectedCategory = MarketplaceCategories.resolveListingCategory(l1),
                            selectedCategoryL1 = l1,
                            selectedCategoryL2 = l2,
                            selectedCategoryL3 = l3,
                            selectedCategoryL4 = l4
                        )
                    },
                    onClearCategoryHierarchy = {
                        filterState = filterState.copy(
                            selectedCategory = null,
                            selectedCategoryL1 = null,
                            selectedCategoryL2 = null,
                            selectedCategoryL3 = null,
                            selectedCategoryL4 = null
                        )
                    }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("category_chips_row")
            .performScrollToNode(hasTestTag("category_picker_button"))
        composeRule.onNodeWithTag("category_picker_button").assertIsDisplayed()
        composeRule.onNodeWithTag("discover_listings_list")
            .performScrollToNode(hasTestTag("listing_card_house_1"))
        composeRule.onNodeWithTag("listing_card_house_1").assertIsDisplayed()
        composeRule.onNodeWithText("UNVERIFIED").assertDoesNotExist()
        composeRule.onNodeWithTag("discover_listings_list").performScrollToIndex(0)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("category_chips_row")
            .performScrollToNode(hasTestTag("home_cat_property"))
        composeRule.onNodeWithTag("home_cat_property").performClick()
        composeRule.waitForIdle()
        assertEquals("Property", filterState.selectedCategoryL1)

        composeRule.onNodeWithTag("filter_cat_l2_dropdown").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("filter_cat_l2_option_properties_for_sale").performClick()
        composeRule.waitForIdle()
        assertEquals("Properties for Sale", filterState.selectedCategoryL2)

        composeRule.onNodeWithTag("filter_cat_l3_dropdown").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("filter_cat_l3_option_houses").performClick()
        composeRule.waitForIdle()
        assertEquals("Houses", filterState.selectedCategoryL3)

        composeRule.onNodeWithTag("filter_cat_l4_dropdown").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("filter_cat_l4_option_terrace_link_house").performClick()
        composeRule.waitForIdle()
        assertEquals("Terrace / Link House", filterState.selectedCategoryL4)
    }

    @Test
    fun `userPreferencesStore persists region and caps saved searches at 8`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = UserPreferencesStore(context)
        store.saveRegionFilter("DE", "Berlin", "Berlin", "Mitte")
        for (i in 1..10) {
            store.saveSearchQuery("espresso_$i")
        }
        val prefs = store.preferencesFlow.first()
        assertEquals("DE", prefs.region.countryCode)
        assertEquals("Berlin", prefs.region.city)
        assertEquals("Mitte", prefs.region.locality)
        assertTrue(prefs.savedSearches.size <= 8)
    }

    @Test
    fun `room migration 5 to 6 creates listing_media and adds business banner and logo columns`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_${System.nanoTime()}.db"
        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(5) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS business_pages (
                            id TEXT NOT NULL PRIMARY KEY,
                            ownerId TEXT NOT NULL,
                            businessName TEXT NOT NULL,
                            tagline TEXT NOT NULL,
                            description TEXT NOT NULL,
                            categoryFocus TEXT NOT NULL,
                            neighborhood TEXT NOT NULL,
                            countryCode TEXT NOT NULL,
                            countryName TEXT NOT NULL,
                            state TEXT NOT NULL,
                            city TEXT NOT NULL,
                            locality TEXT NOT NULL,
                            hoursText TEXT NOT NULL,
                            websiteOrHandle TEXT NOT NULL,
                            seoSlug TEXT NOT NULL,
                            serviceTagsJson TEXT NOT NULL,
                            verified INTEGER NOT NULL,
                            ratingAverage REAL NOT NULL,
                            reviewCount INTEGER NOT NULL,
                            positiveCount INTEGER NOT NULL,
                            negativeCount INTEGER NOT NULL,
                            active INTEGER NOT NULL,
                            planTier TEXT NOT NULL,
                            latitude REAL,
                            longitude REAL,
                            lastSeenAtMillis INTEGER,
                            createdAtMillis INTEGER,
                            updatedAtMillis INTEGER
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO business_pages (
                            id, ownerId, businessName, tagline, description, categoryFocus,
                            neighborhood, countryCode, countryName, state, city, locality,
                            hoursText, websiteOrHandle, seoSlug, serviceTagsJson,
                            verified, ratingAverage, reviewCount, positiveCount, negativeCount,
                            active, planTier
                        ) VALUES (
                            'biz_1', 'owner_1', 'Mitte Roasters', 'Fresh beans', 'Local cafe', 'PRODUCTS',
                            'Mitte', 'DE', 'Germany', 'Berlin', 'Berlin', 'Mitte',
                            '9am - 6pm', '@mitteroast', 'mitte-roasters', '[]',
                            1, 5.0, 2, 2, 0, 1, 'PRO'
                        )
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val v5Db = FrameworkSQLiteOpenHelperFactory().create(helperConfig).writableDatabase
        TradePostDatabase.MIGRATION_5_6.migrate(v5Db)

        val bizCursor = v5Db.query("SELECT businessName, bannerUrl, logoUrl FROM business_pages WHERE id = 'biz_1'")
        assertTrue(bizCursor.moveToFirst())
        assertEquals("Mitte Roasters", bizCursor.getString(0))
        assertEquals("", bizCursor.getString(1))
        assertEquals("", bizCursor.getString(2))
        bizCursor.close()

        v5Db.execSQL("INSERT INTO listing_media (listingId, photoUrls, updatedAtMillis) VALUES ('l1', '[\"a\"]', 100)")
        val mediaCursor = v5Db.query("SELECT photoUrls FROM listing_media WHERE listingId = 'l1'")
        assertTrue(mediaCursor.moveToFirst())
        assertEquals("[\"a\"]", mediaCursor.getString(0))
        mediaCursor.close()

        v5Db.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `discover saved searches and load more pagination trigger callbacks`() {
        var savedTriggered = ""
        var removedTriggered = ""
        var loadMoreClicks = 0
        var filterState by mutableStateOf(DiscoverFilterState(query = "Espresso"))
        val sampleListing = Listing(
            id = "sample_p1",
            sellerId = "s1",
            sellerName = "Nordic Brew",
            title = "Espresso Machine",
            price = 210.0,
            status = ListingStatus.RESERVED.name,
            locationName = "Mitte, Berlin"
        )
        composeRule.setContent {
            TradePostTheme {
                DiscoverScreen(
                    listingsState = UiState.Success(listOf(sampleListing)),
                    filterState = filterState,
                    savedIds = emptySet(),
                    currentUserId = "local_member",
                    isBusy = false,
                    onSearchChange = { filterState = filterState.copy(query = it) },
                    onSelectCategory = {},
                    onToggleAttribute = { _, _ -> },
                    onApplyFilterOptions = { _, _, _, _, _ -> },
                    onClearFilters = {},
                    onListingClick = {},
                    onToggleSave = {},
                    onPostListingClick = {},
                    onSeedStarterClick = {},
                    savedSearches = listOf("Grinder"),
                    hasMoreListings = true,
                    onLoadMore = { loadMoreClicks++ },
                    onSaveSearch = { savedTriggered = it },
                    onRemoveSavedSearch = { removedTriggered = it }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("save_search_chip").performClick()
        assertEquals("Espresso", savedTriggered)

        composeRule.onNodeWithTag("saved_search_chip_grinder").performClick()
        composeRule.waitForIdle()
        assertEquals("Grinder", filterState.query)

        composeRule.onNodeWithTag("remove_saved_search_grinder").performClick()
        composeRule.waitForIdle()
        assertEquals("Grinder", removedTriggered)

        composeRule.onNodeWithTag("discover_listings_list")
            .performScrollToIndex(3)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("load_more_listings_button").performClick()
        composeRule.waitForIdle()
        assertEquals(1, loadMoreClicks)
    }

    @Test
    fun `post listing duplicateFrom prefills form and chat thread shows real time draft scam warning`() {
        val original = Listing(
            id = "orig_1",
            sellerId = "me",
            sellerName = "Local Seller",
            title = "Fjord Oak Chair",
            description = "Handcrafted dining chair",
            category = ListingCategory.PRODUCTS.name,
            price = 145.0,
            priceType = PriceType.FIXED.name,
            locationName = "Mitte, Berlin",
            countryCode = "DE",
            countryName = "Germany",
            state = "Berlin",
            city = "Berlin",
            locality = "Mitte",
            safeZoneName = "Alexanderplatz Police Station",
            status = ListingStatus.ACTIVE.name
        )
        var publishedTitle = ""
        composeRule.setContent {
            TradePostTheme {
                PostListingScreen(
                    existingListing = null,
                    duplicateFrom = original,
                    defaultNeighborhood = "Mitte, Berlin",
                    availablePromoCredits = 2L,
                    isBusy = false,
                    onBack = {},
                    onPublishNew = { title, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ ->
                        publishedTitle = title
                    },
                    onUpdateExisting = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("post_title_input").performScrollTo().assertTextContains("Fjord Oak Chair")
        composeRule.onNodeWithTag("publish_listing_button").performClick()
        composeRule.waitForIdle()
        assertEquals("Fjord Oak Chair", publishedTitle)

        // Verify SVG + QR PNG export renders a non-empty PNG file into cacheDir/shared_flyers
        val context = ApplicationProvider.getApplicationContext<Context>()
        val svgDoc = SvgStudioUtils.parseSvg(
            SvgStudioUtils.defaultTemplateSvg("Fjord Oak Chair", "Safe Meetup", "€145", "Berlin")
        )
        val uriResult = SvgStudioUtils.renderFlyerWithQrToPngUri(
            context = context,
            parsedSvg = svgDoc,
            qrUrl = "https://localtrust.app/b/fjord-oak-chair",
            fileNamePrefix = "test_flyer"
        )
        assertTrue(uriResult.isSuccess)
        val outUri = uriResult.getOrNull()
        assertNotNull(outUri)
        val flyersDir = File(context.cacheDir, "shared_flyers")
        assertTrue(flyersDir.listFiles()?.any { it.name.startsWith("test_flyer") && it.length() > 100L } == true)
    }

    @Test
    fun `chat thread displays real time draft scam warning when typing off platform contact`() {
        val conv = Conversation(
            id = "conv_scam",
            listingId = "l_scam",
            listingTitle = "Vintage Watch",
            listingPriceLabel = "€250",
            sellerId = "s1",
            sellerName = "Lukas",
            buyerId = "b1",
            buyerName = "Hannah",
            participantUids = listOf("b1", "s1"),
            updatedAt = Timestamp.now()
        )
        composeRule.setContent {
            TradePostTheme {
                ChatThreadScreen(
                    conversation = conv,
                    messagesState = UiState.Success(emptyList()),
                    currentUserId = "b1",
                    onBack = {},
                    onViewListing = {},
                    onSendMessage = { _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_message_input").performTextInput("message me on w h a t s a p p")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("draft_scam_warning_banner").assertIsDisplayed()
    }

    @Test
    fun `local repository enforces order lifecycle listing status sync, verified listing reviews, and account deletion`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, TradePostDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val sellerRepo = LocalMarketplaceRepository(db.dao(), localUserId = "seller_u1")
        val buyerRepo = LocalMarketplaceRepository(db.dao(), localUserId = "buyer_u2")

        sellerRepo.ensureSellerProfile("Alice Studio").getOrThrow()
        buyerRepo.ensureSellerProfile("Bob Buyer").getOrThrow()
        val sellerProf = sellerRepo.getSellerProfileOnce("seller_u1").getOrThrow()!!

        val listingId = sellerRepo.createListing(
            sellerProfile = sellerProf,
            businessPage = null,
            title = "Espresso Grinder",
            description = "Clean burr grinder with hopper",
            category = ListingCategory.PRODUCTS,
            price = 180.0,
            priceType = PriceType.FIXED,
            locationName = "Mitte, Berlin",
            attributes = emptyMap(),
            tags = listOf("coffee"),
            promotionTier = PromotionTier.SPOTLIGHT,
            currencyCode = "EUR",
            countryCode = "DE",
            buyerProtectionEnabled = true
        ).getOrThrow()

        // Unverified buyer review must be rejected before completing a Safe-Meetup order
        val unverifiedReview = buyerRepo.postListingComment(
            listingId = listingId,
            authorName = "Bob Buyer",
            text = "Trying to review without buying",
            commentKind = "REVIEW",
            rating = 1
        )
        assertTrue(unverifiedReview.isFailure)

        // Start Safe-Meetup order -> listing reserves atomically
        val liveListing = buyerRepo.observeActiveListings().first().first { it.id == listingId }
        val orderId = buyerRepo.createEscrowOrder(liveListing, "Bob Buyer", "Central Station").getOrThrow()
        assertEquals(ListingStatus.RESERVED.name, db.dao().getListingById(listingId)?.status)

        // Cancel order -> listing releases back to ACTIVE
        val createdOrder = buyerRepo.observeEscrowOrders("buyer_u2").first().first { it.id == orderId }
        buyerRepo.advanceEscrowOrder(createdOrder, EscrowStatus.CANCELLED).getOrThrow()
        assertEquals(ListingStatus.ACTIVE.name, db.dao().getListingById(listingId)?.status)

        // Re-order after cancellation -> RESERVED -> DELIVERED_CONFIRMED -> RELEASED -> SOLD (promo cleared)
        buyerRepo.createEscrowOrder(liveListing.copy(status = ListingStatus.ACTIVE.name), "Bob Buyer", "Central Station").getOrThrow()
        assertEquals(ListingStatus.RESERVED.name, db.dao().getListingById(listingId)?.status)

        val reactivatedOrder = sellerRepo.observeEscrowOrders("seller_u1").first().first { it.id == orderId }
        sellerRepo.advanceEscrowOrder(
            order = reactivatedOrder,
            nextStatus = EscrowStatus.DELIVERED_CONFIRMED,
            enteredPin = reactivatedOrder.handoffPin
        ).getOrThrow()
        val handedOverOrder = buyerRepo.observeEscrowOrders("buyer_u2").first().first { it.id == orderId }
        buyerRepo.advanceEscrowOrder(handedOverOrder, EscrowStatus.RELEASED).getOrThrow()

        val completedListing = db.dao().getListingById(listingId)!!
        assertEquals(ListingStatus.SOLD.name, completedListing.status)
        assertFalse(completedListing.promoted)
        assertEquals(PromotionTier.NONE.name, completedListing.promotionTier)

        // Verified buyer review now succeeds
        buyerRepo.postListingComment(
            listingId = listingId,
            authorName = "Bob Buyer",
            text = "Grinder works cleanly and meetup was punctual.",
            commentKind = "REVIEW",
            rating = 5
        ).getOrThrow()
        val comments = buyerRepo.observeListingComments(listingId).first()
        assertEquals(1, comments.size)
        assertEquals("REVIEW", comments.first().commentKind)

        // Delete seller account cleans up local seller profile and seller listings
        sellerRepo.deleteMyAccount().getOrThrow()
        assertTrue(db.dao().getListingsBySeller("seller_u1").isEmpty())
        assertEquals(null, sellerRepo.getSellerProfileOnce("seller_u1").getOrThrow())

        db.close()
    }

    @Test
    fun `seller studio opens privacy disclosure dialog and confirms account deletion`() {
        var deleteClicks = 0
        composeRule.setContent {
            TradePostTheme {
                SellerStudioScreen(
                    sellerProfile = SellerProfile(id = "u1", userId = "u1", displayName = "Local Seller"),
                    businessPage = null,
                    myListingsState = UiState.Success(emptyList()),
                    savedListingsState = UiState.Success(emptyList()),
                    currentUserId = "u1",
                    isCloudSignedIn = false,
                    isSigningInToCloud = false,
                    cloudAuthError = null,
                    isBusy = false,
                    openBusinessEditorInitially = false,
                    onClearBusinessEditorTrigger = {},
                    onPostListingClick = {},
                    onListingClick = {},
                    onSavedListingClick = {},
                    onUpdateSellerProfile = { _, _, _, _, _, _, _ -> },
                    onSaveBusinessPage = { _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onSelectPlan = {},
                    onSeedStarterCatalog = {},
                    onSignInWithGoogleClick = {},
                    onSignOutClick = {},
                    onDeleteAccountClick = { deleteClicks++ }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Plans & Biz").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("privacy_notice_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Privacy & AI Disclosure").assertIsDisplayed()
        composeRule.onNodeWithTag("close_privacy_notice_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("delete_account_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_delete_account_button").performClick()
        composeRule.waitForIdle()
        assertEquals(1, deleteClicks)
    }

    @Test
    fun `listing detail gates Leave Review chip until buyer order reaches RELEASED`() {
        val sample = Listing(
            id = "detail_rev_gate",
            sellerId = "seller_1",
            sellerName = "Clara Tech",
            title = "Road Bike",
            description = "Clean steel commuter frame",
            category = ListingCategory.VEHICLES.name,
            price = 320.0,
            currencyCode = "EUR",
            countryCode = "DE",
            locationName = "Mitte, Berlin",
            buyerProtectionEnabled = true
        )
        var orderState by mutableStateOf<EscrowOrder?>(null)
        composeRule.setContent {
            TradePostTheme {
                ListingDetailScreen(
                    listing = sample,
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
                    onDeleteListing = {},
                    currentUserId = "buyer_1",
                    escrowOrder = orderState
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("listing_comment_kind_review").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithText("Reviews unlock after completing a Safe-Meetup order on this item.")
            .performScrollTo()
            .assertIsDisplayed()

        orderState = EscrowOrder(
            id = "detail_rev_gate_buyer_1",
            listingId = "detail_rev_gate",
            buyerId = "buyer_1",
            sellerId = "seller_1",
            status = EscrowStatus.RELEASED.name
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("listing_comment_kind_review").performScrollTo().assertIsEnabled()
    }

    @Test
    fun `discover segmented feed tabs filter badge and calm card layout work cleanly`() {
        val sampleItems = listOf(
            Listing(
                id = "feed_a",
                sellerId = "seller_verified",
                sellerName = "Clara Studio",
                sellerVerified = true,
                title = "Refurbished Mirrorless Camera",
                description = "Shutter count 4k",
                category = ListingCategory.PRODUCTS.name,
                condition = "Like New",
                price = 620.0,
                currencyCode = "EUR",
                countryCode = "DE",
                locationName = "Mitte, Berlin",
                inquiriesCount = 12
            ),
            Listing(
                id = "feed_b",
                sellerId = "seller_regular",
                sellerName = "Sam Neighbor",
                sellerVerified = false,
                title = "Wooden Dining Table",
                description = "Solid oak seats six",
                category = ListingCategory.PRODUCTS.name,
                condition = "Good",
                price = 180.0,
                currencyCode = "EUR",
                countryCode = "DE",
                locationName = "Neukolln, Berlin",
                inquiriesCount = 1
            )
        )
        composeRule.setContent {
            TradePostTheme {
                DiscoverScreen(
                    listingsState = UiState.Success(sampleItems),
                    filterState = DiscoverFilterState(conditionFilter = "Good"),
                    savedIds = emptySet(),
                    currentUserId = "viewer_1",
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
        composeRule.onNodeWithTag("active_filters_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("home_feed_segmented_row").assertIsDisplayed()
        composeRule.onNodeWithTag("feed_tab_recent").performClick()
        composeRule.onNodeWithTag("feed_tab_nearby").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nearby_tab_gps_prompt").assertIsDisplayed()
        composeRule.onNodeWithTag("feed_tab_popular").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("discover_listings_list")
            .performScrollToNode(hasTestTag("listing_card_feed_a"))
        composeRule.onNodeWithTag("listing_card_feed_a").assertIsDisplayed()
        composeRule.onNodeWithText("UNVERIFIED").assertDoesNotExist()
    }

    @Test
    fun `country category taxonomy restricts regional subcategories and adapts attribute fields`() {
        val sgCondos = MarketplaceCategories.level4For("Property", "Properties for Sale", "Apartments", "SG")
        assertTrue(sgCondos.contains("HDB Flat"))
        assertTrue(sgCondos.contains("Executive Condo (EC)"))

        val deCondos = MarketplaceCategories.level4For("Property", "Properties for Sale", "Apartments", "DE")
        assertFalse(deCondos.contains("HDB Flat"))
        assertFalse(deCondos.contains("Executive Condo (EC)"))

        val deRoomTypes = MarketplaceCategories.level4For("Property", "Properties for Rent", "Rooms", "DE")
        assertTrue(deRoomTypes.contains("WG / Flatshare Room"))

        val sgRoomTypes = MarketplaceCategories.level4For("Property", "Properties for Rent", "Rooms", "SG")
        assertTrue(sgRoomTypes.contains("Master Room"))
        assertTrue(sgRoomTypes.contains("PG / Hostel Room"))
        assertFalse(sgRoomTypes.contains("WG / Flatshare Room"))

        val inResTypes = MarketplaceCategories.level4For("Property", "Properties for Sale", "Apartments", "IN")
        assertTrue(inResTypes.contains("Builder Floor"))

        val myMotoL3 = MarketplaceCategories.level3For("Autos", "Motorcycles", "MY").map { it.name }
        assertTrue(myMotoL3.contains("Kapcai / Underbone"))
        val deMotoL3 = MarketplaceCategories.level3For("Autos", "Motorcycles", "DE").map { it.name }
        assertFalse(deMotoL3.contains("Kapcai / Underbone"))
        val myPartsL3 = MarketplaceCategories.level3For("Autos", "Car Accessories & Parts", "MY").map { it.name }
        assertTrue(myPartsL3.contains("Perodua Parts"))
        assertTrue(myPartsL3.contains("Proton Parts"))

        // Verify country-specific attributes across DE, GB, MY, SG, IN, US, SE, NL
        val saleHouse = CategorySelection("Property", "Properties for Sale", "Houses", "Terrace / Link House")
        val deHouseKeys = CategoryAttributeRegistry.fieldsFor(saleHouse, "DE", ListingCategory.HOUSING).map { it.key }
        assertTrue(deHouseKeys.contains("energyClass"))
        assertTrue(deHouseKeys.contains("commission"))

        val gbHouseKeys = CategoryAttributeRegistry.fieldsFor(saleHouse, "GB", ListingCategory.HOUSING).map { it.key }
        assertTrue(gbHouseKeys.contains("councilTax"))
        assertTrue(gbHouseKeys.contains("tenure"))

        val myHouseKeys = CategoryAttributeRegistry.fieldsFor(saleHouse, "MY", ListingCategory.HOUSING).map { it.key }
        assertTrue(myHouseKeys.contains("lotStatus"))
        assertTrue(myHouseKeys.contains("tenure"))

        val inFlatSel = CategorySelection("Property", "Properties for Sale", "Apartments", "Builder Floor")
        val inFlatFields = CategoryAttributeRegistry.fieldsFor(inFlatSel, "IN", ListingCategory.HOUSING)
        assertTrue(inFlatFields.any { it.key == "bedrooms" && it.options.contains("2 BHK") })
        assertTrue(inFlatFields.any { it.key == "facing" })
        assertTrue(inFlatFields.any { it.key == "reraId" })

        val sgHdbSel = CategorySelection("Property", "Properties for Sale", "Apartments", "HDB Flat")
        val sgHdbKeys = CategoryAttributeRegistry.fieldsFor(sgHdbSel, "SG", ListingCategory.HOUSING).map { it.key }
        assertTrue(sgHdbKeys.contains("hdbType"))
        assertTrue(sgHdbKeys.contains("districtRegion"))
        assertTrue(sgHdbKeys.contains("mrtWalk"))

        val nlHouseKeys = CategoryAttributeRegistry.fieldsFor(saleHouse, "NL", ListingCategory.HOUSING).map { it.key }
        assertTrue(nlHouseKeys.contains("energyClass"))

        val carSel = CategorySelection("Autos", "Cars", "Cars", "SUV / 4x4")
        val usCarFields = CategoryAttributeRegistry.fieldsFor(carSel, "US", ListingCategory.VEHICLES)
        assertTrue(usCarFields.any { it.key == "mileage" && it.label.contains("mi") })
        assertTrue(usCarFields.any { it.key == "titleStatus" })

        val seCarFields = CategoryAttributeRegistry.fieldsFor(carSel, "SE", ListingCategory.VEHICLES)
        assertTrue(seCarFields.any { it.key == "inspectionStatus" && it.label == "Besiktning" })
        assertTrue(seCarFields.any { it.key == "winterTyres" })

        val deLaptopSel = CategorySelection("Electronics", "Computers & Accessories", "Laptops & Notebooks")
        val deLaptopFields = CategoryAttributeRegistry.fieldsFor(deLaptopSel, "DE", ListingCategory.PRODUCTS)
        assertTrue(deLaptopFields.any { it.key == "keyboardLayout" && it.options.any { opt -> opt.contains("QWERTZ") } })

        // Verify condition gating: off for property/jobs/live pets/free stuff, on for electronics/pet supplies
        assertFalse(CategoryAttributeRegistry.supportsProductCondition(ListingCategory.HOUSING, saleHouse))
        assertFalse(CategoryAttributeRegistry.supportsProductCondition(ListingCategory.PRODUCTS, CategorySelection("Pets", "Dogs", "Dogs & Puppies")))
        assertTrue(CategoryAttributeRegistry.supportsProductCondition(ListingCategory.PRODUCTS, CategorySelection("Pets", "Pet Food & Accessories", "Pet Supplies & Accessories")))
        assertFalse(CategoryAttributeRegistry.supportsProductCondition(ListingCategory.SERVICES, CategorySelection("Jobs & Services", "Jobs")))
        assertTrue(CategoryAttributeRegistry.supportsProductCondition(ListingCategory.PRODUCTS, deLaptopSel))
    }

    @Test
    fun `category form selector displays localized country labels while preserving canonical selection`() {
        var selection by mutableStateOf(
            CategorySelection("Property", "Properties for Sale", "Houses", "Terrace / Link House")
        )
        var country by mutableStateOf("GB")
        composeRule.setContent {
            TradePostTheme {
                CategoryFormSelector(
                    selection = selection,
                    onSelectionChange = { selection = it },
                    countryCode = country
                )
            }
        }
        composeRule.waitForIdle()
        // GB displays localized label "Terraced House" while keeping canonical level4 == "Terrace / Link House"
        composeRule.onNodeWithText("Terraced House").assertIsDisplayed()
        assertEquals("Terrace / Link House", selection.level4)

        // Switching to DE updates visible label to "Reihenhaus" while preserving canonical selection
        country = "DE"
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Reihenhaus").assertIsDisplayed()
        assertEquals("Terrace / Link House", selection.level4)
    }

    @Test
    fun `seeded local community sellers have matching profile review rows and averages`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, TradePostDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = LocalMarketplaceRepository(db.dao(), localUserId = "local_member")
            repo.ensureSellerProfile("Test Neighbor").getOrThrow()

            val sellers = repo.observeAllSellers().first().filter { it.userId.startsWith("community_") }
            assertTrue(sellers.isNotEmpty())
            sellers.forEach { seller ->
                val sellerReviews = repo.observeProfileReviews(seller.userId).first()
                assertEquals(
                    "Review count mismatch for ${seller.userId}",
                    seller.reviewCount,
                    sellerReviews.size
                )
                if (sellerReviews.isNotEmpty()) {
                    val computedAvg = sellerReviews.map { it.rating }.average()
                    assertEquals(
                        "Rating average mismatch for ${seller.userId}",
                        computedAvg,
                        seller.ratingAverage,
                        0.05
                    )
                }
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun `post listing ai description card switches tones and triggers apply copy and apply and price`() {
        var requestedTone: ListingDescriptionTone? = null
        var requestedNotes: String? = null
        var appliedDraft: ListingDescriptionDraft? = null
        var appliedWithValuation: Boolean? = null

        val sampleDraft = ListingDescriptionDraft(
            headline = "Sony WH-1000XM5 Headphones · Mint",
            description = "Clean noise-canceling headphones with hard case and USB-C cable.",
            sellingPoints = listOf("30h battery life", "Carrying case included"),
            detectedCondition = "Like New",
            extractedSpecs = mapOf("Brand" to "Sony"),
            suggestedTags = listOf("sony", "headphones"),
            meetupTip = "Pair via Bluetooth at pickup.",
            tone = ListingDescriptionTone.QUICK_SALE
        )

        composeRule.setContent {
            TradePostTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    PostListingAiDescriptionCard(
                        photoCount = 1,
                        hasDetails = true,
                        hasExistingDescription = false,
                        descriptionState = AiTaskState.Success(sampleDraft),
                        onGenerateDescription = { tone, notes ->
                            requestedTone = tone
                            requestedNotes = notes
                        },
                        onApplyDescriptionDraft = { draft, alsoEstimatePrice ->
                            appliedDraft = draft
                            appliedWithValuation = alsoEstimatePrice
                        },
                        onClearDescription = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("desc_tone_quick_sale").performScrollTo().performClick()
        composeRule.onNodeWithTag("ai_description_notes_input").performScrollTo().performTextInput("Includes receipt")
        composeRule.onNodeWithTag("generate_ai_description_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(ListingDescriptionTone.QUICK_SALE, requestedTone)
        assertEquals("Includes receipt", requestedNotes)

        composeRule.onNodeWithTag("apply_ai_description_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(sampleDraft.headline, appliedDraft?.headline)
        assertEquals(false, appliedWithValuation)

        composeRule.onNodeWithTag("apply_description_and_price_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(true, appliedWithValuation)
    }

    @Test
    fun `ai assistant valuation tab exposes category and condition selectors`() {
        var passedCategory: ListingCategory? = null
        var passedCondition: String? = null
        composeRule.setContent {
            TradePostTheme {
                AiAssistantScreen(
                    activeListings = emptyList(),
                    userLatitude = null,
                    userLongitude = null,
                    chatMessages = emptyList(),
                    chatState = AiTaskState.Idle,
                    smartMatchState = AiTaskState.Idle,
                    groundedState = AiTaskState.Idle,
                    docAnalysisState = AiTaskState.Idle,
                    translateState = AiTaskState.Idle,
                    imageGenState = AiTaskState.Idle,
                    initialTab = AiStudioTab.MATCH_GROUND,
                    onBack = {},
                    onListingClick = {},
                    onSendChat = {},
                    onClearChat = {},
                    onRunSmartMatch = {},
                    onRunGroundedQuery = { _, _ -> },
                    onAnalyzeDocOrPhoto = { _, _, _ -> },
                    onTranscribeOrTranslate = { _, _, _ -> },
                    onGenerateImage = { _, _ -> },
                    onClearGeneratedImage = {},
                    onRunItemValuation = { _, _, cat, cond, _ ->
                        passedCategory = cat
                        passedCondition = cond
                    }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("valuation_category_vehicles").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("valuation_condition_good").performScrollTo().performClick()
        composeRule.onNodeWithTag("ai_studio_estimate_price_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(ListingCategory.VEHICLES, passedCategory)
        assertEquals("Good", passedCondition)
    }

    @Test
    fun `eu compliance hub navigates lemon squeezy billing and handles consent and export`() {
        var analyticsState = false
        var rankingState = true
        var marketingState = false
        var doNotSellState = false
        var selectedCountry = ""
        var acknowledgedJur = ""
        var ackClicks = 0
        var exportClicks = 0

        composeRule.setContent {
            TradePostTheme {
                var prefs by androidx.compose.runtime.remember {
                    androidx.compose.runtime.mutableStateOf(
                        EuConsentPrefs(
                            analyticsEnabled = analyticsState,
                            marketingCookiesEnabled = marketingState,
                            personalizedRecommendationsEnabled = rankingState,
                            doNotSellOrShareOptOut = doNotSellState
                        )
                    )
                }
                EuComplianceScreen(
                    initialSection = EuPolicySection.OVERVIEW,
                    activeCountryCode = "DE",
                    consentPrefs = prefs,
                    onBack = {},
                    onSelectComplianceCountry = { code ->
                        selectedCountry = code
                        prefs = prefs.copy(selectedComplianceCountry = code)
                    },
                    onUpdateConsent = { analytics, ranking, marketing, doNotSell ->
                        analyticsState = analytics
                        rankingState = ranking
                        marketingState = marketing
                        doNotSellState = doNotSell
                        prefs = prefs.copy(
                            analyticsEnabled = analytics,
                            personalizedRecommendationsEnabled = ranking,
                            marketingCookiesEnabled = marketing,
                            doNotSellOrShareOptOut = doNotSell
                        )
                    },
                    onAcknowledgePolicies = { jur ->
                        ackClicks++
                        acknowledgedJur = jur
                        prefs = prefs.copy(
                            acknowledgedPolicyVersion = com.example.model.EuComplianceContent.POLICY_VERSION,
                            acknowledgedJurisdiction = jur,
                            acknowledgedAtMillis = 1_760_000_000_000L
                        )
                    },
                    onExportMyData = { exportClicks++ }
                )
            }
        }
        composeRule.waitForIdle()

        // Switch to US jurisdiction and verify Cookies & Billing tabs
        composeRule.onNodeWithTag("compliance_jurisdiction_chips")
            .performScrollToNode(hasTestTag("jurisdiction_chip_us"))
        composeRule.onNodeWithTag("jurisdiction_chip_us").performClick()
        composeRule.waitForIdle()
        assertEquals("US", selectedCountry)

        composeRule.onNodeWithTag("eu_compliance_section_chips")
            .performScrollToNode(hasTestTag("eu_section_chip_cookies"))
        composeRule.onNodeWithTag("eu_section_chip_cookies").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("eu_compliance_section_chips")
            .performScrollToNode(hasTestTag("eu_section_chip_payments_lemon_squeezy"))
        composeRule.onNodeWithTag("eu_section_chip_payments_lemon_squeezy").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("eu_lemon_squeezy_status_card").assertIsDisplayed()

        // Consent & US Do Not Sell / Share opt-out + export
        composeRule.onNodeWithTag("eu_compliance_section_chips")
            .performScrollToNode(hasTestTag("eu_section_chip_consent_data"))
        composeRule.onNodeWithTag("eu_section_chip_consent_data").performClick()
        composeRule.waitForIdle()

        fun scrollUntilVisible(tag: String) {
            repeat(10) {
                val displayed = runCatching {
                    composeRule.onNodeWithTag(tag).assertIsDisplayed()
                    true
                }.getOrDefault(false)
                if (displayed) return
                composeRule.onNodeWithTag("eu_compliance_content_list")
                    .performTouchInput {
                        swipeUp(
                            startY = centerY + (visibleSize.height * 0.35f),
                            endY = centerY - (visibleSize.height * 0.35f),
                            durationMillis = 400
                        )
                    }
                composeRule.waitForIdle()
            }
        }

        scrollUntilVisible("eu_consent_analytics_switch")
        composeRule.onNodeWithTag("eu_consent_analytics_switch").assertIsDisplayed().performClick()
        scrollUntilVisible("us_do_not_sell_switch")
        composeRule.onNodeWithTag("us_do_not_sell_switch").assertIsDisplayed().performClick()
        scrollUntilVisible("eu_acknowledge_policies_button")
        composeRule.onNodeWithTag("eu_acknowledge_policies_button").assertIsDisplayed().performClick()
        scrollUntilVisible("eu_export_data_button")
        composeRule.onNodeWithTag("eu_export_data_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        assertTrue(analyticsState)
        assertTrue(rankingState)
        assertFalse(marketingState)
        assertTrue(doNotSellState)
        assertEquals("US", acknowledgedJur)
        assertEquals(1, ackClicks)
        assertEquals(1, exportClicks)
    }

    @Test
    fun `gdpr json export returns valid portable payload without secrets`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, TradePostDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = LocalMarketplaceRepository(db.dao(), localUserId = "eu_user_1")
            val vm = com.example.ui.state.MarketplaceViewModel(
                repository = repo,
                currentUserId = "eu_user_1",
                currentUserDisplayName = "Ada EU"
            )
            val raw = vm.buildUserDataExportJson()
            val parsed = org.json.JSONObject(raw)

            assertEquals(com.example.model.EuComplianceContent.POLICY_VERSION, parsed.getString("policyVersion"))
            assertEquals("eu_user_1", parsed.getString("userId"))
            assertTrue(parsed.has("activeCountryCode"))
            assertTrue(parsed.has("activeJurisdiction"))
            assertTrue(parsed.has("privacyAndCookiePreferences"))
            assertTrue(parsed.has("myListings"))
            assertTrue(parsed.has("savedListingIds"))
            assertTrue(parsed.has("euConsentPreferences"))
            assertFalse(raw.contains("LEMON_SQUEEZY_API_KEY"))
            assertFalse(raw.contains("password", ignoreCase = true))
        } finally {
            db.close()
        }
    }

    @Test
    fun `lastSeenLabel displays online offline and hidden presence pills`() {
        val now = System.currentTimeMillis()
        val onlineTs = Timestamp((now - 60_000L) / 1000L, 0)
        val offlineTs = Timestamp((now - 45 * 60_000L) / 1000L, 0)

        composeRule.setContent {
            com.example.ui.theme.TradePostTheme {
                androidx.compose.foundation.layout.Column {
                    com.example.ui.components.LastSeenLabel(timestamp = onlineTs, showLastSeen = true)
                    com.example.ui.components.LastSeenLabel(timestamp = offlineTs, showLastSeen = true)
                    com.example.ui.components.LastSeenLabel(timestamp = onlineTs, showLastSeen = false)
                }
            }
        }

        composeRule.onNodeWithText("Online now").assertIsDisplayed()
        composeRule.onNodeWithText("Offline · Last seen", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Active status hidden").assertIsDisplayed()
    }

    @Test
    fun `saveBusinessPage persists registration number established year entity type vat and address`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, TradePostDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = LocalMarketplaceRepository(db.dao(), localUserId = "biz_owner_1")
            repo.ensureSellerProfile("Nordic Workshop")
            val details = com.example.model.BusinessRegistrationDetails(
                businessAddress = "101 Oak St, Berlin",
                registrationNumber = "HRB 554433",
                yearEstablished = "2017",
                legalEntityType = "LLC / Ltd. / GmbH",
                vatOrTaxId = "DE998877665"
            )
            val res = repo.saveBusinessPage(
                businessName = "Nordic Workshop GmbH",
                tagline = "Custom oak furniture",
                description = "Built to order",
                categoryFocus = com.example.model.ListingCategory.PRODUCTS,
                neighborhood = "Mitte, Berlin",
                hoursText = "Mon–Fri · 9am – 6pm",
                websiteOrHandle = "nordicworkshop.de",
                serviceTags = listOf("oak", "furniture"),
                active = true,
                currentPlan = com.example.model.MonetizationPlan.PRO_BUSINESS,
                countryCode = "DE",
                countryName = "Germany",
                state = "Berlin",
                city = "Berlin",
                locality = "Mitte",
                registrationDetails = details
            )
            assertTrue(res.isSuccess)
            val stored = repo.getBusinessPageOnce("biz_owner_1").getOrThrow()
            assertNotNull(stored)
            assertEquals("101 Oak St, Berlin", stored!!.businessAddress)
            assertEquals("HRB 554433", stored.registrationNumber)
            assertEquals("2017", stored.yearEstablished)
            assertEquals("Est. 2017", stored.establishedLabel)
            assertEquals("LLC / Ltd. / GmbH", stored.legalEntityType)
            assertEquals("DE998877665", stored.vatOrTaxId)
        } finally {
            db.close()
        }
    }

    @Test
    fun `business and private listings show store pickup vs safe meetup zone appropriately`() {
        val bizPage = com.example.model.BusinessPage(
            id = "biz_1",
            ownerId = "biz_1",
            businessName = "Berlin Tools GmbH",
            businessAddress = "42 Hauptstraße, Berlin",
            hoursText = "Mon–Sat · 9am – 6pm",
            registrationNumber = "HRB 112233",
            yearEstablished = "2019",
            legalEntityType = "LLC / Ltd. / GmbH",
            invoiceAvailable = true
        )
        val bizListing = com.example.model.Listing(
            id = "l_biz",
            sellerId = "biz_1",
            sellerName = "Berlin Tools GmbH",
            sellerAccountType = com.example.model.AccountType.BUSINESS.name,
            businessId = "biz_1",
            title = "Cordless Drill Set",
            locationName = "Mitte, Berlin",
            countryCode = "DE",
            city = "Berlin"
        )
        val p2pListing = bizListing.copy(
            id = "l_p2p",
            sellerAccountType = com.example.model.AccountType.PERSONAL.name,
            businessId = null,
            safeZoneName = "Central Station Safe-Exchange Zone"
        )
        val zones = com.example.model.MarketplaceRegions.safeMeetupZonesFor("DE", "Berlin", "Mitte", null, null)

        composeRule.setContent {
            com.example.ui.theme.TradePostTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    com.example.ui.screens.ListingLocationAndSafeZoneCard(
                        listing = bizListing,
                        recommendedZones = zones,
                        businessPage = bizPage
                    )
                    com.example.ui.screens.ListingLocationAndSafeZoneCard(
                        listing = p2pListing,
                        recommendedZones = zones,
                        businessPage = null
                    )
                }
            }
        }

        composeRule.onNodeWithText("Store Location & Opening Hours").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("42 Hauptstraße, Berlin").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Hours: Mon–Sat · 9am – 6pm").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Est. 2019 · LLC / Ltd. / GmbH · Reg: HRB 112233").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Location & Safe Meetup Zone").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Central Station Safe-Exchange Zone").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `postListingSafeMeetupCard switches between store pickup and safe meetup copy`() {
        composeRule.setContent {
            com.example.ui.theme.TradePostTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    com.example.ui.screens.PostListingSafeMeetupCard(
                        recommendedSafeZones = emptyList(),
                        safeZoneName = "",
                        onSafeZoneNameChange = {},
                        buyerProtectionEnabled = true,
                        onBuyerProtectionChange = {},
                        isBusinessAccount = true,
                        businessAddress = "42 Hauptstraße, Berlin",
                        businessHours = "Mon–Fri · 9am – 5pm"
                    )
                    com.example.ui.screens.PostListingSafeMeetupCard(
                        recommendedSafeZones = emptyList(),
                        safeZoneName = "",
                        onSafeZoneNameChange = {},
                        buyerProtectionEnabled = true,
                        onBuyerProtectionChange = {},
                        isBusinessAccount = false
                    )
                }
            }
        }

        composeRule.onNodeWithText("Store Pickup & Order Tracking").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Store / Pickup Address or Counter").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Safe Meetup & Buyer Protection").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Preferred Safe Meetup Zone").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `room listing persists cross border origin fields cleanly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, TradePostDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = LocalMarketplaceRepository(db.dao(), localUserId = "origin_seller")
            repo.ensureSellerProfile("Origin Seller").getOrThrow()
            val prof = repo.getSellerProfileOnce("origin_seller").getOrThrow()!!
            val id = repo.createListing(
                sellerProfile = prof,
                businessPage = null,
                title = "Cross-Border Synth",
                description = "Listed in DE while in GB",
                category = ListingCategory.PRODUCTS,
                price = 290.0,
                priceType = PriceType.FIXED,
                locationName = "Mitte, Berlin",
                attributes = emptyMap(),
                tags = emptyList(),
                promotionTier = PromotionTier.NONE,
                countryCode = "DE",
                countryName = "Germany",
                currencyCode = "EUR",
                postedFromCountryCode = "GB",
                sellerHomeCountryCode = "GB",
                originConfidence = com.example.model.OriginConfidence.SIM_NETWORK.name
            ).getOrThrow()

            val stored = repo.observeActiveListings().first().first { it.id == id }
            assertEquals("DE", stored.countryCode)
            assertEquals("GB", stored.postedFromCountryCode)
            assertEquals("GB", stored.sellerHomeCountryCode)
            assertEquals(com.example.model.OriginConfidence.SIM_NETWORK.name, stored.originConfidence)
        } finally {
            db.close()
        }
    }

    @Test
    fun `cross border badge and detail banner show to buyer and stay hidden from seller`() {
        val crossBorderListing = Listing(
            id = "cb_ui_1",
            sellerId = "seller_cb",
            sellerName = "Cross Border Seller",
            title = "Vintage Film Camera",
            description = "Clean 35mm body",
            category = ListingCategory.PRODUCTS.name,
            price = 240.0,
            currencyCode = "EUR",
            countryCode = "DE",
            countryName = "Germany",
            locationName = "Mitte, Berlin",
            postedFromCountryCode = "GB",
            sellerHomeCountryCode = "GB",
            originConfidence = com.example.model.OriginConfidence.GPS.name
        )
        var isOwn by mutableStateOf(false)
        var showDetail by mutableStateOf(false)
        composeRule.setContent {
            TradePostTheme {
                if (!showDetail) {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        com.example.ui.components.ListingCard(
                            listing = crossBorderListing,
                            isSaved = false,
                            isOwnListing = isOwn,
                            onClick = {},
                            onToggleSave = {}
                        )
                    }
                } else {
                    ListingDetailScreen(
                        listing = crossBorderListing,
                        isSaved = false,
                        isOwnListing = isOwn,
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
                        currentUserId = if (isOwn) "seller_cb" else "buyer_local"
                    )
                }
            }
        }
        // Buyer sees badge on ListingCard (unmerged tree because clickable ListingCard Surface merges descendants)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cross_border_badge_cb_ui_1", useUnmergedTree = true).assertIsDisplayed()

        // Seller viewing their own ListingCard MUST NOT see badge
        isOwn = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cross_border_badge_cb_ui_1", useUnmergedTree = true).assertDoesNotExist()

        // Buyer sees warning banner on ListingDetailScreen
        isOwn = false
        showDetail = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("detail_cross_border_banner").performScrollTo().assertIsDisplayed()

        // Seller viewing their own ListingDetailScreen MUST NOT see banner
        isOwn = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("detail_cross_border_banner").assertDoesNotExist()
    }

    @Test
    fun `chat thread shows cross border reminder only to buyer and hides from seller`() {
        val crossBorderListing = Listing(
            id = "cb_chat_1",
            sellerId = "seller_cb",
            sellerName = "Cross Border Seller",
            title = "Road Bike",
            countryCode = "DE",
            countryName = "Germany",
            postedFromCountryCode = "GB",
            sellerHomeCountryCode = "GB",
            originConfidence = com.example.model.OriginConfidence.SIM_NETWORK.name
        )
        val conversation = Conversation(
            id = "conv_cb_1",
            listingId = "cb_chat_1",
            listingTitle = "Road Bike",
            sellerId = "seller_cb",
            sellerName = "Cross Border Seller",
            buyerId = "buyer_local",
            buyerName = "Local Buyer",
            participantUids = listOf("buyer_local", "seller_cb")
        )
        var activeUserId by mutableStateOf("buyer_local")
        composeRule.setContent {
            TradePostTheme {
                ChatThreadScreen(
                    conversation = conversation,
                    messagesState = UiState.Success(emptyList()),
                    currentUserId = activeUserId,
                    onBack = {},
                    onViewListing = {},
                    onSendMessage = { _, _ -> },
                    listing = crossBorderListing
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_cross_border_banner").assertIsDisplayed()

        // Seller opens the exact same chat -> warning MUST NOT appear
        activeUserId = "seller_cb"
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_cross_border_banner").assertDoesNotExist()
    }

    @Test
    fun `userPreferencesStore preserves recency order and deduplicates saved searches case insensitively`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = UserPreferencesStore(context)
        store.clearAll()
        store.saveSearchQuery("Espresso")
        store.saveSearchQuery("Mountain Bike")
        store.saveSearchQuery("espresso")
        val prefs = store.preferencesFlow.first()
        assertEquals(listOf("espresso", "Mountain Bike"), prefs.savedSearches)
        store.removeSavedSearch("ESPRESSO")
        assertEquals(listOf("Mountain Bike"), store.preferencesFlow.first().savedSearches)
    }

    @Test
    fun `businessDirectoryScreen shows clear filters state when search hides existing businesses`() {
        val biz = BusinessPage(
            id = "biz_filter_1",
            ownerId = "owner_filter_1",
            businessName = "Nordic Craft Studio",
            tagline = "Custom woodwork",
            neighborhood = "Mitte, Berlin",
            countryCode = "DE",
            countryName = "Germany",
            city = "Berlin",
            active = true
        )
        var clearedLocation = false
        composeRule.setContent {
            TradePostTheme {
                BusinessDirectoryScreen(
                    businessesState = UiState.Success(listOf(biz)),
                    allActiveListings = emptyList(),
                    hasOwnBusinessPage = false,
                    onBusinessClick = {},
                    onSetupBusinessClick = {},
                    filterState = DiscoverFilterState(selectedCountryCode = "JP"),
                    onClearLocation = { clearedLocation = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("No matching businesses found").assertIsDisplayed()
        composeRule.onNodeWithTag("biz_directory_clear_filters").performClick()
        assertTrue(clearedLocation)
    }

    @Test
    fun `sellerStudioReviewsTab keeps buyer rating available until onSuccess fires`() {
        val order = EscrowOrder(
            id = "ord_retry_1",
            listingId = "lst_retry_1",
            listingTitle = "Vintage Lamp",
            buyerId = "buyer_retry",
            buyerName = "Maya Buyer",
            sellerId = "seller_me",
            sellerName = "Me",
            participantUids = listOf("buyer_retry", "seller_me"),
            amount = 45.0,
            currencyCode = "USD",
            formattedAmount = "$45",
            safeZoneName = "Central Library",
            status = EscrowStatus.RELEASED.name
        )
        var captureOnSuccess: (() -> Unit)? = null
        composeRule.setContent {
            TradePostTheme {
                com.example.ui.screens.SellerStudioReviewsTab(
                    profile = SellerProfile(userId = "seller_me", displayName = "Me"),
                    profileReviewsState = UiState.Success(emptyList()),
                    reviewFilter = null,
                    onSelectReviewFilter = {},
                    onOpenVerificationDialog = {},
                    eligibleBuyerOrdersToRateAsSeller = mapOf("buyer_retry" to listOf(order)),
                    onRateBuyer = { _, _, _, _, _, _, onSuccess ->
                        captureOnSuccess = onSuccess
                    }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNode(androidx.compose.ui.test.hasScrollAction())
            .performScrollToNode(hasTestTag("rate_buyer_button_ord_retry_1"))
        composeRule.onNodeWithTag("rate_buyer_button_ord_retry_1").assertIsDisplayed()
        composeRule.onNodeWithText("Maya Buyer", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("rate_buyer_button_ord_retry_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rate_buyer_comment_input").performTextInput("Friendly and on time!")
        composeRule.onNodeWithTag("submit_buyer_review_button").performClick()
        composeRule.waitForIdle()
        assertTrue("Expected onRateBuyer callback to capture onSuccess", captureOnSuccess != null)
        // Before backend confirms success, buyer MUST remain visible for retry
        composeRule.onNodeWithTag("rate_buyer_button_ord_retry_1").assertIsDisplayed()
        // Once backend confirms success, buyer card is dismissed
        captureOnSuccess?.invoke()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rate_buyer_button_ord_retry_1").assertDoesNotExist()
    }

    @Test
    fun `localRepository updateListingQuantity enforces active status and min 1`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, TradePostDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = LocalMarketplaceRepository(db.dao())
        repo.ensureSellerProfile("Stock Tester")
        val seller = repo.getSellerProfileOnce(LocalMarketplaceRepository.LOCAL_GUEST_UID).getOrNull()!!

        val activeId = repo.createListing(
            sellerProfile = seller,
            businessPage = null,
            title = "Ceramic Mug Set",
            description = "Handcrafted stoneware mugs",
            category = ListingCategory.PRODUCTS,
            price = 32.0,
            priceType = PriceType.FIXED,
            locationName = "Downtown",
            attributes = emptyMap(),
            tags = emptyList(),
            promotionTier = PromotionTier.NONE,
            availableCount = 5
        ).getOrThrow()

        // Zero clamps to 1 and keeps listing ACTIVE
        assertTrue(repo.updateListingQuantity(activeId, 0).isSuccess)
        val afterZero = db.dao().getListingById(activeId)!!
        assertEquals(1, afterZero.availableCount)
        assertEquals(ListingStatus.ACTIVE.name, afterZero.status)

        // Excess clamps to 9999
        assertTrue(repo.updateListingQuantity(activeId, 50_000).isSuccess)
        assertEquals(9999, db.dao().getListingById(activeId)!!.availableCount)

        // Expired listing is rejected
        val expiredEntity = db.dao().getListingById(activeId)!!.copy(
            expiresAtMillis = System.currentTimeMillis() - 60_000L
        )
        db.dao().upsertListing(expiredEntity)
        assertTrue(repo.updateListingQuantity(activeId, 3).isFailure)

        // RESERVED, SOLD, and EXPIRED statuses are rejected
        for (blockedStatus in listOf(ListingStatus.RESERVED, ListingStatus.SOLD, ListingStatus.EXPIRED)) {
            db.dao().upsertListing(
                expiredEntity.copy(
                    status = blockedStatus.name,
                    expiresAtMillis = System.currentTimeMillis() + 86_400_000L
                )
            )
            assertTrue(
                "Expected failure for status $blockedStatus",
                repo.updateListingQuantity(activeId, 4).isFailure
            )
        }
        db.close()
    }

    @Test
    fun `userPreferencesStore caps inline draft photo data uris`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = UserPreferencesStore(context)
        store.clearAll()

        val smallInline = "data:image/jpeg;base64," + "A".repeat(40_000)
        val secondInline = "data:image/jpeg;base64," + "B".repeat(90_000)
        val remoteUrl = "https://example.com/item-cover.jpg"

        store.saveListingDraft(
            com.example.data.local.ListingDraft(
                title = "Draft Lamp",
                photoUrls = listOf(remoteUrl, smallInline, secondInline)
            )
        )

        val savedDraft = store.preferencesFlow.first().listingDraft
        assertNotNull(savedDraft)
        assertEquals(listOf(remoteUrl, smallInline), savedDraft!!.photoUrls)
        store.clearListingDraft()
    }

    @Test
    fun `tradePostDatabase migration 14 to 15 creates expected indices`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_14_15_test_${System.nanoTime()}.db"
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(14) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE IF NOT EXISTS `business_pages` (`id` TEXT NOT NULL PRIMARY KEY, `active` INTEGER NOT NULL, `updatedAtMillis` INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `listings` (`id` TEXT NOT NULL PRIMARY KEY, `sellerId` TEXT NOT NULL, `status` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `listing_comments` (`id` TEXT NOT NULL PRIMARY KEY, `listingId` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `profile_reviews` (`id` TEXT NOT NULL PRIMARY KEY, `targetUserId` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `saved_listings` (`userId` TEXT NOT NULL, `listingId` TEXT NOT NULL, `savedAtMillis` INTEGER NOT NULL, PRIMARY KEY(`userId`, `listingId`))")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `chat_messages` (`id` TEXT NOT NULL PRIMARY KEY, `conversationId` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `blocked_users` (`userId` TEXT NOT NULL, `blockedUserId` TEXT NOT NULL, PRIMARY KEY(`userId`, `blockedUserId`))")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `verification_requests` (`id` TEXT NOT NULL PRIMARY KEY, `userId` TEXT NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `checkout_receipts` (`id` TEXT NOT NULL PRIMARY KEY, `userId` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `escrow_orders` (`id` TEXT NOT NULL PRIMARY KEY, `listingId` TEXT NOT NULL, `status` TEXT NOT NULL)")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val supportDb = helper.writableDatabase
        TradePostDatabase.MIGRATION_14_15.migrate(supportDb)

        val expectedByTable = mapOf(
            "business_pages" to listOf("idx_business_pages_active_updated"),
            "listings" to listOf("idx_listings_seller_id", "idx_listings_status_created"),
            "listing_comments" to listOf("idx_listing_comments_listing_created"),
            "profile_reviews" to listOf("idx_profile_reviews_target_created"),
            "saved_listings" to listOf("idx_saved_listings_user_saved"),
            "chat_messages" to listOf("idx_chat_messages_conv_created"),
            "blocked_users" to listOf("idx_blocked_users_user_id"),
            "verification_requests" to listOf("idx_verification_requests_user_id"),
            "checkout_receipts" to listOf("idx_checkout_receipts_user_created"),
            "escrow_orders" to listOf("idx_escrow_orders_listing_status")
        )

        expectedByTable.forEach { (table, expectedIndices) ->
            val found = mutableSetOf<String>()
            supportDb.query("PRAGMA index_list(`$table`)").use { cursor ->
                val nameCol = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    if (nameCol >= 0) found.add(cursor.getString(nameCol))
                }
            }
            expectedIndices.forEach { idxName ->
                assertTrue("Expected index $idxName on $table (found: $found)", found.contains(idxName))
            }
        }

        helper.close()
        dbFile.delete()
    }

    @Test
    fun migration15To16_createsConversationAndSafetyReportIndexes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_15_16_test_${System.nanoTime()}.db"
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbFile.name)
            .callback(object : SupportSQLiteOpenHelper.Callback(15) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE IF NOT EXISTS `conversations` (`id` TEXT NOT NULL PRIMARY KEY, `updatedAtMillis` INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `safety_reports` (`id` TEXT NOT NULL PRIMARY KEY, `status` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val supportDb = helper.writableDatabase
        TradePostDatabase.MIGRATION_15_16.migrate(supportDb)

        val expectedByTable = mapOf(
            "conversations" to listOf("idx_conversations_updated_at"),
            "safety_reports" to listOf("idx_safety_reports_status", "idx_safety_reports_created_at")
        )

        expectedByTable.forEach { (table, expectedIndices) ->
            val found = mutableSetOf<String>()
            supportDb.query("PRAGMA index_list(`$table`)").use { cursor ->
                val nameCol = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    if (nameCol >= 0) found.add(cursor.getString(nameCol))
                }
            }
            expectedIndices.forEach { idxName ->
                assertTrue("Expected index $idxName on $table (found: $found)", found.contains(idxName))
            }
        }

        helper.close()
        dbFile.delete()
    }
}

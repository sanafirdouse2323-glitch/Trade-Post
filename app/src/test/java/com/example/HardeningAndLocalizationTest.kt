package com.example

import android.content.res.Configuration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.ai.TradePostAiOfflineGuards
import com.example.ai.TradePostAiService
import com.example.model.ListingStatus
import com.example.model.ModerationRiskLevel
import com.example.ui.components.GuidedCameraScannerSheet
import com.example.ui.components.StudentCampusPassSheet
import com.example.ui.theme.TradePostTheme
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
@Config(sdk = [34])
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
    fun localizedStrings_resolveDistinctTranslationsAcrossFiveLocales() {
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

        assertEquals("Discover", en)
        assertEquals("Entdecken", de)
        assertEquals("Découvrir", fr)
        assertEquals("Explorar", es)
        assertEquals("खोजें", hi)
        assertNotEquals(en, de)
        assertNotEquals(en, fr)
        assertNotEquals(en, es)
        assertNotEquals(en, hi)
    }
}

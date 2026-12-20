package com.example

import com.example.model.CarryabilityTier
import com.example.model.CategoryAttributeRegistry
import com.example.model.CategorySelection
import com.example.model.ExchangeMode
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.model.ListingIntent
import com.example.model.MarketplaceRegions
import com.example.model.ScamSafetyDetector
import com.example.model.StudentListingMeta
import com.example.model.VerificationMethodOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudentFeaturesTest {

    @Test
    fun studentListingMeta_respectsMaxKeysAndClearsBlankValues() {
        val attrs = mutableMapOf<String, String>()
        repeat(19) { idx -> attrs["spec_$idx"] = "val_$idx" }

        // Only 1 slot left: campusTag should fit, pickupBy should be skipped without exceeding 20
        StudentListingMeta.applyToAttributes(
            attributes = attrs,
            intent = ListingIntent.OFFER,
            exchangeMode = ExchangeMode.SALE,
            campusTag = "TU Berlin",
            pickupBy = "May 18",
            maxKeys = 20
        )
        assertEquals(20, attrs.size)
        assertEquals("TU Berlin", attrs[StudentListingMeta.ATTR_CAMPUS_TAG])
        assertFalse(attrs.containsKey(StudentListingMeta.ATTR_PICKUP_BY))

        // Clearing campusTag removes it cleanly
        StudentListingMeta.applyToAttributes(
            attributes = attrs,
            intent = ListingIntent.OFFER,
            exchangeMode = ExchangeMode.SALE,
            campusTag = "   ",
            pickupBy = "",
            maxKeys = 20
        )
        assertFalse(attrs.containsKey(StudentListingMeta.ATTR_CAMPUS_TAG))
        assertEquals(19, attrs.size)
    }

    @Test
    fun listingDisplayAttributes_hidesStudentInternalKeys() {
        val attrs = mutableMapOf("courseCode" to "CS101")
        StudentListingMeta.applyToAttributes(
            attributes = attrs,
            intent = ListingIntent.WANTED,
            exchangeMode = ExchangeMode.SWAP,
            campusTag = "UCL",
            pickupBy = "June 1"
        )
        val listing = Listing(
            id = "stu_1",
            title = "Linear Algebra Textbook",
            attributes = attrs
        )
        assertTrue(listing.isWantedPost)
        assertEquals(ExchangeMode.SWAP, listing.exchangeModeEnum)
        assertEquals("UCL", listing.campusTag)
        assertEquals("June 1", listing.pickupByLabel)

        val visible = listing.displayAttributes
        assertEquals("CS101", visible["courseCode"])
        StudentListingMeta.INTERNAL_KEYS.forEach { key ->
            assertFalse("Internal key $key should be hidden from displayAttributes", visible.containsKey(key))
        }
    }

    @Test
    fun listingFormattedPrice_handlesWantedSwapLoanAndStandardModes() {
        val wantedWithBudget = Listing(
            price = 80.0,
            countryCode = "US",
            attributes = mapOf(StudentListingMeta.ATTR_LISTING_INTENT to ListingIntent.WANTED.name)
        )
        assertEquals("Up to $80", wantedWithBudget.formattedPrice)

        val wantedNoBudget = Listing(
            price = 0.0,
            countryCode = "US",
            attributes = mapOf(StudentListingMeta.ATTR_LISTING_INTENT to ListingIntent.WANTED.name)
        )
        assertEquals("Wanted", wantedNoBudget.formattedPrice)

        val swapZero = Listing(
            price = 0.0,
            countryCode = "US",
            attributes = mapOf(StudentListingMeta.ATTR_EXCHANGE_MODE to ExchangeMode.SWAP.name)
        )
        assertEquals("Swap / Trade", swapZero.formattedPrice)

        val loanZero = Listing(
            price = 0.0,
            countryCode = "US",
            attributes = mapOf(StudentListingMeta.ATTR_EXCHANGE_MODE to ExchangeMode.LOAN.name)
        )
        assertEquals("Borrow / Loan", loanZero.formattedPrice)

        val standardSale = Listing(
            price = 45.0,
            countryCode = "US"
        )
        assertEquals("$45", standardSale.formattedPrice)
    }

    @Test
    fun categoryRegistry_includesStudentTextbookAndRoomFields() {
        val textbookKeys = CategoryAttributeRegistry.fieldsFor(
            selection = CategorySelection(level1 = "Leisure / Sports / Hobbies", level2 = "Textbooks"),
            countryCode = "US",
            fallbackCategory = ListingCategory.PRODUCTS
        ).map { it.key }.toSet()
        assertTrue("courseCode" in textbookKeys)
        assertTrue("isbn" in textbookKeys)
        assertTrue("accessCode" in textbookKeys)

        val roomKeys = CategoryAttributeRegistry.fieldsFor(
            selection = CategorySelection(level1 = "Property", level2 = "For Rent", level3 = "Rooms"),
            countryCode = "US",
            fallbackCategory = ListingCategory.HOUSING
        ).map { it.key }.toSet()
        assertTrue("campusDistance" in roomKeys)
        assertTrue("subletDates" in roomKeys)
    }

    @Test
    fun safeMeetupZones_includesStaffedCampusHub() {
        val zones = MarketplaceRegions.safeMeetupZonesFor(
            countryCode = "US",
            cityName = "Austin",
            fallbackNeighborhood = "West Campus",
            fallbackLat = 30.2849,
            fallbackLon = -97.7341
        )
        assertTrue(zones.any { it.id.startsWith("safe_campus_") })
    }

    @Test
    fun scamSafetyDetector_flagsStudentSubletDepositPhrases() {
        listOf(
            "Please send a holding deposit right now",
            "Transfer a key fee before we meet",
            "We need a deposit before viewing the apartment",
            "You must pay before touring the room"
        ).forEach { phrase ->
            val warnings = ScamSafetyDetector.detectWarnings(phrase)
            assertTrue("Expected warning for: $phrase", warnings.isNotEmpty())
        }
    }

    @Test
    fun verificationMethodAndCarryability_exposeStudentFriendlyOptions() {
        assertTrue(VerificationMethodOption.entries.contains(VerificationMethodOption.STUDENT_EMAIL))
        assertTrue(CarryabilityTier.BACKPACK.shortLabel.contains("Backpack", ignoreCase = true))
        assertTrue(CarryabilityTier.BACKPACK.shortLabel.contains("Walk", ignoreCase = true))
    }
}

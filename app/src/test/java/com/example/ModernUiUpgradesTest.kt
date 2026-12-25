package com.example

import com.example.model.CarryabilityTier
import com.example.model.Listing
import com.example.model.PriceType
import com.example.ui.screens.AiStudioGroup
import com.example.ui.screens.AiStudioTab
import com.example.ui.screens.computeListingQualityScore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModernUiUpgradesTest {

    @Test
    fun `quality score returns zero and tips for empty listing`() {
        val result = computeListingQualityScore(Listing())
        assertEquals(0, result.score)
        assertEquals("Needs polish", result.label)
        assertEquals(2, result.tips.size)
    }

    @Test
    fun `quality score returns 100 for complete trusted listing`() {
        val complete = Listing(
            title = "Trek FX 3 Disc Commuter Bike",
            description = "Lightly ridden 2024 Trek FX 3 Disc hybrid bike with rack, lights, and tuned hydraulic brakes.",
            photoUrls = listOf("https://example.com/a.jpg", "https://example.com/b.jpg"),
            price = 420.0,
            priceType = PriceType.FIXED.name,
            condition = "Like New",
            safeZoneName = "Central Library Lobby",
            carryability = CarryabilityTier.CAR_TRUNK.name,
            locationName = "Downtown"
        )
        val result = computeListingQualityScore(complete)
        assertEquals(100, result.score)
        assertEquals("Great listing", result.label)
        assertTrue(result.tips.isEmpty())
    }

    @Test
    fun `quality score credits free price and single photo`() {
        val partial = Listing(
            title = "Study Lamp",
            description = "Working desk lamp with LED bulb ready for pickup today.",
            photoUrls = listOf("https://example.com/lamp.jpg"),
            price = 0.0,
            priceType = PriceType.FREE.name,
            condition = "Good",
            locationName = "North Campus"
        )
        val result = computeListingQualityScore(partial)
        assertTrue("Expected score in 60..90, got ${result.score}", result.score in 60..90)
        assertTrue(result.tips.isNotEmpty())
    }

    @Test
    fun `ai studio groups cover all tabs cleanly`() {
        val grouped = AiStudioGroup.entries.flatMap { group ->
            AiStudioTab.entries.filter { it.group == group }
        }
        assertEquals(AiStudioTab.entries.size, grouped.size)
        assertEquals(AiStudioTab.entries.toSet(), grouped.toSet())
    }
}

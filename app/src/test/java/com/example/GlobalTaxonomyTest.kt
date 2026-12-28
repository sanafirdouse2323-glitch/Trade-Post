package com.example

import com.example.model.CategoryAttributeRegistry
import com.example.model.CategorySelection
import com.example.model.GlobalTaxonomyData
import com.example.model.ListingCategory
import com.example.model.MarketplaceCategories
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlobalTaxonomyTest {

    @Test
    fun canonicalTaxonomy_isCountryNeutral_withZeroDuplicates() {
        val forbiddenGlobalLabels = listOf("free uk classified ads", "uk holiday accommodation", "holidays in ireland", "holidays in usa")

        MarketplaceCategories.categories.forEach { l1 ->
            assertFalse("Global L1 should not be country-locked: ${l1.name}", forbiddenGlobalLabels.contains(l1.name.lowercase()))
            val l2Names = l1.level2.map { it.name.lowercase() }
            assertEquals("Duplicate L2 in ${l1.name}", l2Names.size, l2Names.distinct().size)

            l1.level2.forEach { l2 ->
                assertFalse("Global L2 should not be country-locked: ${l2.name}", forbiddenGlobalLabels.contains(l2.name.lowercase()))
                val l3Names = l2.level3.map { it.name.lowercase() }
                assertEquals("Duplicate L3 in ${l1.name} > ${l2.name}", l3Names.size, l3Names.distinct().size)

                l2.level3.forEach { l3 ->
                    val l4Names = l3.level4.map { it.lowercase() }
                    assertEquals("Duplicate L4 in ${l1.name} > ${l2.name} > ${l3.name}", l4Names.size, l4Names.distinct().size)
                }
            }
        }
    }

    @Test
    fun regionalLabels_adaptForGbDeUsWithoutLockingOtherCountries() {
        val motGb = MarketplaceCategories.displayNameForLevel4(
            "Jobs & Services", "Services", "Automotive & Motoring Services", "Vehicle Inspection & Roadworthiness", "GB"
        )
        val motDe = MarketplaceCategories.displayNameForLevel4(
            "Jobs & Services", "Services", "Automotive & Motoring Services", "Vehicle Inspection & Roadworthiness", "DE"
        )
        val motUs = MarketplaceCategories.displayNameForLevel4(
            "Jobs & Services", "Services", "Automotive & Motoring Services", "Vehicle Inspection & Roadworthiness", "US"
        )
        assertEquals("MOT Testing", motGb)
        assertEquals("TÜV / HU Inspection", motDe)
        assertEquals("Safety & Emissions Inspection", motUs)

        assertEquals(
            "Car Boot, Garage & Jumble Sales",
            MarketplaceCategories.displayNameForLevel2("Community", "Yard, Garage & Flea Markets", "GB")
        )
        assertEquals(
            "Yard, Garage & Flea Markets",
            MarketplaceCategories.displayNameForLevel2("Community", "Yard, Garage & Flea Markets", "US")
        )
        assertEquals(
            "Estate Agents",
            MarketplaceCategories.displayNameForLevel2("Property", "Real Estate Agents", "GB")
        )
        assertEquals(
            "Real Estate Agents",
            MarketplaceCategories.displayNameForLevel2("Property", "Real Estate Agents", "CA")
        )
    }

    @Test
    fun searchPaths_ranksExactMatchesFirstAndResolvesAliases() {
        val carHits = MarketplaceCategories.searchPaths("Cars")
        assertTrue(carHits.isNotEmpty())
        assertEquals("Cars", carHits.first().displayTitle)

        val motHits = MarketplaceCategories.searchPaths("mot")
        assertTrue(motHits.any { it.level4 == "Vehicle Inspection & Roadworthiness" })

        val carBootHits = MarketplaceCategories.searchPaths("car boot")
        assertTrue(carBootHits.any { it.level2 == "Yard, Garage & Flea Markets" })

        val plumberHits = MarketplaceCategories.searchPaths("plumber")
        assertTrue(plumberHits.any { it.level3 == "Trades & Construction Services" })

        val breedHits = MarketplaceCategories.searchPaths("Golden Retriever")
        assertTrue(breedHits.any { it.level1 == "Pets" && it.level2 == "Puppies & Dogs" && it.level3 == "Golden Retriever" })

        val boatHits = MarketplaceCategories.searchPaths("Kayaks")
        assertTrue(boatHits.any { it.level1 == "Boats" && it.level2 == "Canoes & Kayaks" })

        val makeHits = MarketplaceCategories.searchPaths("Tesla")
        assertTrue(makeHits.any { it.level1 == "Autos" && it.level4 == "Tesla" })

        assertTrue(GlobalTaxonomyData.carMakes.size >= 65)
        assertTrue(GlobalTaxonomyData.motorcycleMakes.size >= 40)
        assertTrue(GlobalTaxonomyData.dogBreeds.size >= 45)
        assertTrue(GlobalTaxonomyData.catBreeds.size >= 24)
        assertTrue(GlobalTaxonomyData.birdTypes.size >= 12)
    }

    @Test
    fun newCategories_exposeTailoredSpecsAndConditionRules() {
        val boatSel = CategorySelection("Boats", "Sail Boats")
        val boatKeys = CategoryAttributeRegistry.fieldsFor(boatSel, "US", boatSel.resolvedListingCategory).map { it.key }.toSet()
        assertTrue("hullLength" in boatKeys)
        assertTrue("engineType" in boatKeys)
        assertFalse(CategoryAttributeRegistry.supportsCarryability(boatSel.resolvedListingCategory, boatSel))

        val kayakSel = CategorySelection("Boats", "Canoes & Kayaks")
        assertTrue(CategoryAttributeRegistry.supportsCarryability(kayakSel.resolvedListingCategory, kayakSel))

        val lostPetSel = CategorySelection("Pets", "Missing, Lost & Found Pets")
        val lostPetKeys = CategoryAttributeRegistry.fieldsFor(lostPetSel, "GB", lostPetSel.resolvedListingCategory).map { it.key }.toSet()
        assertTrue("lastSeenDate" in lostPetKeys)
        assertTrue("rewardOffered" in lostPetKeys)
        assertFalse(CategoryAttributeRegistry.supportsProductCondition(lostPetSel.resolvedListingCategory, lostPetSel))

        val petServicesSel = CategorySelection("Pets", "Pet Services")
        assertEquals(ListingCategory.SERVICES, petServicesSel.resolvedListingCategory)
        assertFalse(CategoryAttributeRegistry.supportsProductCondition(petServicesSel.resolvedListingCategory, petServicesSel))

        val communitySel = CategorySelection("Community", "Carpool & Rideshare")
        val communityKeys = CategoryAttributeRegistry.fieldsFor(communitySel, "DE", communitySel.resolvedListingCategory).map { it.key }.toSet()
        assertTrue("route" in communityKeys)
        assertTrue("seatCount" in communityKeys)
        assertFalse(CategoryAttributeRegistry.supportsProductCondition(communitySel.resolvedListingCategory, communitySel))
        assertFalse(CategoryAttributeRegistry.supportsCarryability(communitySel.resolvedListingCategory, communitySel))

        val petSuppliesSel = CategorySelection("Pets", "Pet Food & Accessories", "Pet Supplies & Accessories")
        assertTrue(CategoryAttributeRegistry.supportsProductCondition(petSuppliesSel.resolvedListingCategory, petSuppliesSel))
    }

    @Test
    fun firestoreRules_adCampaignCategoryTargets_matchesMarketplaceCategories() {
        val candidatePaths = listOf(
            java.io.File("firestore.rules"),
            java.io.File("../firestore.rules")
        )
        val rulesFile = candidatePaths.firstOrNull { it.isFile }
        assertTrue("Expected firestore.rules to exist relative to test cwd", rulesFile != null)
        val rulesText = rulesFile!!.readText()
        val match = Regex("""categoryTargets\.hasOnly\(\[([^\]]+)\]\)""").find(rulesText)
        assertTrue("Expected categoryTargets.hasOnly([...]) rule in firestore.rules", match != null)
        val ruleIds = match!!.groupValues[1]
            .split(',')
            .map { it.trim().trim('\'', '"') }
            .filter { it.isNotEmpty() }
            .toSet()
        val appIds = MarketplaceCategories.categories.map { it.id }.toSet()
        assertEquals(
            "firestore.rules adCampaigns.categoryTargets must stay in sync with MarketplaceCategories.categories",
            appIds,
            ruleIds
        )
    }
}

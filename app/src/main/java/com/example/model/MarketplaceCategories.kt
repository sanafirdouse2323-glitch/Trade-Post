package com.example.model

import java.util.Locale

data class CategoryLevel3(
    val name: String,
    val level4: List<String> = emptyList(),
    val legacyCategoryOverride: ListingCategory? = null,
    val allowedCountries: Set<String> = emptySet(),
    val regionalLabels: Map<String, String> = emptyMap(),
    val level4AllowedCountries: Map<String, Set<String>> = emptyMap(),
    val level4RegionalLabels: Map<String, Map<String, String>> = emptyMap()
) {
    fun isAvailableIn(countryCode: String?): Boolean {
        if (allowedCountries.isEmpty()) return true
        val code = countryCode?.trim()?.uppercase(Locale.US).orEmpty()
        if (code.isBlank()) return true
        return code in allowedCountries
    }

    fun displayName(countryCode: String?): String {
        val code = countryCode?.trim()?.uppercase(Locale.US).orEmpty()
        if (code.isBlank()) return name
        return regionalLabels[code] ?: name
    }

    fun level4ForCountry(countryCode: String?): List<String> {
        val code = countryCode?.trim()?.uppercase(Locale.US).orEmpty()
        if (code.isBlank()) return level4
        return level4.filter { l4 ->
            val allowed = level4AllowedCountries[l4]
            allowed == null || allowed.isEmpty() || code in allowed
        }
    }

    fun displayLevel4Name(level4Name: String, countryCode: String?): String {
        val code = countryCode?.trim()?.uppercase(Locale.US).orEmpty()
        if (code.isBlank()) return level4Name
        return level4RegionalLabels[level4Name]?.get(code) ?: level4Name
    }
}

data class CategoryLevel2(
    val name: String,
    val level3: List<CategoryLevel3> = emptyList(),
    val legacyCategoryOverride: ListingCategory? = null,
    val allowedCountries: Set<String> = emptySet(),
    val regionalLabels: Map<String, String> = emptyMap()
) {
    fun isAvailableIn(countryCode: String?): Boolean {
        if (allowedCountries.isEmpty()) return true
        val code = countryCode?.trim()?.uppercase(Locale.US).orEmpty()
        if (code.isBlank()) return true
        return code in allowedCountries
    }

    fun displayName(countryCode: String?): String {
        val code = countryCode?.trim()?.uppercase(Locale.US).orEmpty()
        if (code.isBlank()) return name
        return regionalLabels[code] ?: name
    }
}

data class CategoryLevel1(
    val id: String,
    val name: String,
    val shortName: String,
    val legacyCategory: ListingCategory,
    val level2: List<CategoryLevel2> = emptyList(),
    val regionalLabels: Map<String, String> = emptyMap()
) {
    fun displayName(countryCode: String?): String {
        val code = countryCode?.trim()?.uppercase(Locale.US).orEmpty()
        if (code.isBlank()) return name
        return regionalLabels[code] ?: name
    }
}

data class CategorySelection(
    val level1: String = "",
    val level2: String = "",
    val level3: String = "",
    val level4: String = ""
) {
    val isEmpty: Boolean
        get() = level1.isBlank()

    val resolvedListingCategory: ListingCategory
        get() = MarketplaceCategories.resolveListingCategory(level1, level2, level3)

    fun formatBreadcrumb(separator: String = " › ", countryCode: String? = null): String =
        MarketplaceCategories.formatBreadcrumb(level1, level2, level3, level4, separator, countryCode)

    fun segments(countryCode: String? = null): List<String> = buildList {
        if (level1.isNotBlank()) add(MarketplaceCategories.displayNameForLevel1(level1, countryCode))
        if (level1.isNotBlank() && level2.isNotBlank()) add(MarketplaceCategories.displayNameForLevel2(level1, level2, countryCode))
        if (level1.isNotBlank() && level2.isNotBlank() && level3.isNotBlank()) add(MarketplaceCategories.displayNameForLevel3(level1, level2, level3, countryCode))
        if (level1.isNotBlank() && level2.isNotBlank() && level3.isNotBlank() && level4.isNotBlank()) add(MarketplaceCategories.displayNameForLevel4(level1, level2, level3, level4, countryCode))
    }

    companion object {
        fun fromAttributes(attributes: Map<String, String>): CategorySelection =
            MarketplaceCategories.fromAttributes(attributes)

        fun defaultFor(category: ListingCategory): CategorySelection =
            MarketplaceCategories.defaultSelectionFor(category)
    }
}

data class CategorySearchHit(
    val level1: String,
    val level2: String? = null,
    val level3: String? = null,
    val level4: String? = null,
    val displayTitle: String,
    val displaySubtitle: String,
    val resolvedListingCategory: ListingCategory
)

data class HomeCategoryShortcut(
    val id: String,
    val label: String,
    val level1: String,
    val level2: String? = null
)

object MarketplaceCategories {
    const val ATTR_CAT_L1 = "cat_l1"
    const val ATTR_CAT_L2 = "cat_l2"
    const val ATTR_CAT_L3 = "cat_l3"
    const val ATTR_CAT_L4 = "cat_l4"

    const val MAX_LISTING_ATTRIBUTES = 20

    val CATEGORY_ATTR_KEYS: Set<String> = setOf(ATTR_CAT_L1, ATTR_CAT_L2, ATTR_CAT_L3, ATTR_CAT_L4)

    private val EU_DACH = setOf("DE", "AT", "CH")
    private val NORDICS = setOf("SE", "NO", "DK", "FI")
    private val SEA_MY_SG = setOf("MY", "SG")

    val homeCategoryShortcuts: List<HomeCategoryShortcut> = listOf(
        HomeCategoryShortcut("electronics", "Electronics", "Electronics"),
        HomeCategoryShortcut("vehicles", "Vehicles", "Autos"),
        HomeCategoryShortcut("property", "Property", "Property"),
        HomeCategoryShortcut("furniture", "Furniture", "Home & Personal Items", "Furniture & Decoration"),
        HomeCategoryShortcut("fashion", "Fashion", "Home & Personal Items", "Women's Collection"),
        HomeCategoryShortcut("home", "Home", "Home & Personal Items", "Home Appliances & Kitchen"),
        HomeCategoryShortcut("jobs", "Jobs", "Jobs & Services", "Jobs"),
        HomeCategoryShortcut("services", "Services", "Jobs & Services", "Services"),
        HomeCategoryShortcut("pets", "Pets", "Pets"),
        HomeCategoryShortcut("boats", "Boats", "Boats"),
        HomeCategoryShortcut("community", "Community", "Community")
    )

    private val apartmentLevel4 = listOf(
        "Apartment",
        "Condominium",
        "HDB Flat",
        "Executive Condo (EC)",
        "Builder Floor",
        "Co-op Apartment",
        "Bostadsrätt / Co-op Apt",
        "Service Residence",
        "Studio",
        "Penthouse / Loft"
    )

    private val apartmentLevel4AllowedCountries: Map<String, Set<String>> = mapOf(
        "HDB Flat" to setOf("SG"),
        "Executive Condo (EC)" to setOf("SG"),
        "Builder Floor" to setOf("IN"),
        "Co-op Apartment" to setOf("US", "CA"),
        "Bostadsrätt / Co-op Apt" to NORDICS,
        "Service Residence" to SEA_MY_SG
    )

    private val apartmentLevel4RegionalLabels: Map<String, Map<String, String>> = mapOf(
        "Apartment" to mapOf(
            "GB" to "Flat / Maisonette",
            "IE" to "Flat / Apartment",
            "AU" to "Unit / Apartment",
            "DE" to "Wohnung / Apartment",
            "AT" to "Wohnung / Apartment",
            "CH" to "Wohnung / Apartment",
            "FR" to "Appartement",
            "ES" to "Piso / Apartamento",
            "PT" to "Apartamento",
            "IT" to "Appartamento",
            "NL" to "Appartement",
            "BE" to "Appartement",
            "PL" to "Mieszkanie",
            "SE" to "Lägenhet",
            "NO" to "Leilighet",
            "DK" to "Lejlighed",
            "FI" to "Kerrostaloasunto"
        ),
        "Condominium" to mapOf(
            "GB" to "Luxury / New-Build Flat",
            "IE" to "Luxury Apartment",
            "AU" to "High-Rise Apartment",
            "IN" to "High-Rise Society Flat",
            "SE" to "Ägarlägenhet",
            "NO" to "Selveierleilighet",
            "DK" to "Ejerlejlighed",
            "FI" to "Omistusasunto"
        ),
        "Bostadsrätt / Co-op Apt" to mapOf(
            "SE" to "Bostadsrätt",
            "NO" to "Borettslagsleilighet",
            "DK" to "Andelsbolig",
            "FI" to "Asunto-osakeyhtiö"
        ),
        "Studio" to mapOf(
            "IN" to "Studio / 1 RK",
            "DE" to "1-Zimmer / Studio",
            "AT" to "Garçonnière / Studio",
            "SE" to "1:a / Studio"
        )
    )

    private val houseLevel4 = listOf(
        "Terrace / Link House",
        "Semi-Detached",
        "Bungalow / Detached",
        "Townhouse",
        "Cluster Home",
        "Holiday Cabin / Cottage"
    )

    private val houseLevel4AllowedCountries: Map<String, Set<String>> = mapOf(
        "Cluster Home" to SEA_MY_SG,
        "Holiday Cabin / Cottage" to (NORDICS + EU_DACH + setOf("GB", "IE", "US", "CA", "AU", "FR", "ES", "IT", "PT", "PL"))
    )

    private val houseLevel4RegionalLabels: Map<String, Map<String, String>> = mapOf(
        "Terrace / Link House" to mapOf(
            "GB" to "Terraced House",
            "IE" to "Terraced House",
            "AU" to "Terrace / Townhome",
            "US" to "Row House / Townhome",
            "CA" to "Row House / Townhome",
            "DE" to "Reihenhaus",
            "AT" to "Reihenhaus",
            "CH" to "Reihenhaus",
            "SE" to "Radhus",
            "NO" to "Rekkehus",
            "DK" to "Rækkehus",
            "FI" to "Rivitalo",
            "NL" to "Rijtjeshuis",
            "BE" to "Rijwoning",
            "FR" to "Maison mitoyenne",
            "ES" to "Casa adosada",
            "PL" to "Szeregowiec",
            "IN" to "Row House"
        ),
        "Semi-Detached" to mapOf(
            "DE" to "Doppelhaushälfte",
            "AT" to "Doppelhaushälfte",
            "CH" to "Doppelhaushälfte",
            "US" to "Duplex / Semi-Detached",
            "CA" to "Semi-Detached / Duplex",
            "AU" to "Duplex / Semi-Detached",
            "SE" to "Parhus",
            "NO" to "Tomannsbolig",
            "DK" to "Dobbelthus",
            "FI" to "Paritalo",
            "FR" to "Maison jumelée",
            "NL" to "Twee-onder-een-kap",
            "PL" to "Bliźniak"
        ),
        "Bungalow / Detached" to mapOf(
            "US" to "Single-Family Home",
            "CA" to "Single-Family Detached",
            "GB" to "Detached / Bungalow",
            "IE" to "Detached / Bungalow",
            "AU" to "Detached House",
            "IN" to "Independent House / Villa",
            "DE" to "Einfamilienhaus",
            "AT" to "Einfamilienhaus",
            "CH" to "Einfamilienhaus",
            "SE" to "Villa / Friliggande hus",
            "NO" to "Enebolig",
            "DK" to "Villa / Parcelhus",
            "FI" to "Omakotitalo",
            "FR" to "Maison individuelle",
            "ES" to "Chalet / Casa independiente",
            "IT" to "Villa / Casa indipendente",
            "PT" to "Moradia isolada",
            "NL" to "Vrijstaand huis",
            "BE" to "Open bebouwing",
            "PL" to "Dom wolnostojący"
        ),
        "Holiday Cabin / Cottage" to mapOf(
            "SE" to "Fritidshus / Stuga",
            "NO" to "Hytte / Fritidsbolig",
            "DK" to "Sommerhus",
            "FI" to "Mökki / Vapaa-ajan asunto",
            "DE" to "Ferienhaus",
            "AT" to "Ferienhaus / Almhütte",
            "CH" to "Ferienhaus / Chalet"
        )
    )

    private val roomLevel4 = listOf(
        "Master Room",
        "Middle Room",
        "Single Room",
        "Shared Room",
        "WG / Flatshare Room",
        "PG / Hostel Room"
    )

    private val roomLevel4AllowedCountries: Map<String, Set<String>> = mapOf(
        "WG / Flatshare Room" to (EU_DACH + NORDICS + setOf("GB", "IE", "FR", "NL", "BE", "ES", "IT", "PT", "PL", "AU", "US", "CA")),
        "PG / Hostel Room" to setOf("IN", "MY", "SG")
    )

    private val roomLevel4RegionalLabels: Map<String, Map<String, String>> = mapOf(
        "Master Room" to mapOf(
            "GB" to "En-Suite Double Room",
            "IE" to "En-Suite Room",
            "DE" to "Zimmer mit eigenem Bad"
        ),
        "WG / Flatshare Room" to mapOf(
            "DE" to "WG-Zimmer",
            "AT" to "WG-Zimmer",
            "CH" to "WG-Zimmer",
            "GB" to "Flatshare / Lodger Room",
            "IE" to "House Share Room",
            "AU" to "Sharehouse Room",
            "FR" to "Chambre en colocation",
            "NL" to "Kamer / Hospita",
            "BE" to "Kot / Kamer",
            "SE" to "Inneboende / Rum"
        ),
        "PG / Hostel Room" to mapOf(
            "IN" to "PG / Paying Guest"
        )
    )

    private val commercialLevel4 = listOf(
        "Shop Lot",
        "Office Space",
        "Retail Space",
        "Factory / Warehouse",
        "Parking & Garage Space"
    )

    private val commercialLevel4RegionalLabels: Map<String, Map<String, String>> = mapOf(
        "Shop Lot" to mapOf(
            "GB" to "High Street Shop",
            "IE" to "Retail Unit",
            "US" to "Storefront Commercial",
            "CA" to "Storefront Commercial",
            "AU" to "Retail Shopfront",
            "DE" to "Ladenlokal",
            "AT" to "Geschäftslokal",
            "CH" to "Ladenfläche",
            "SG" to "HDB Shophouse / Retail"
        ),
        "Parking & Garage Space" to mapOf(
            "DE" to "Stellplatz / Garage",
            "AT" to "Stellplatz / Garage",
            "CH" to "Parkplatz / Einstellhalle",
            "GB" to "Garage / Parking Bay",
            "FR" to "Parking / Box"
        )
    )

    val categories: List<CategoryLevel1> = listOf(
        CategoryLevel1(
            id = "autos",
            name = "Autos",
            shortName = "Autos",
            legacyCategory = ListingCategory.VEHICLES,
            regionalLabels = mapOf(
                "GB" to "Motors",
                "IE" to "Motors",
                "US" to "Vehicles",
                "CA" to "Vehicles",
                "DE" to "Auto & Rad",
                "AT" to "Auto & Motor",
                "SE" to "Fordon",
                "NO" to "Bil & Motor"
            ),
            level2 = listOf(
                CategoryLevel2(
                    name = "Cars",
                    level3 = listOf(
                        CategoryLevel3(
                            "Sedan",
                            regionalLabels = mapOf(
                                "GB" to "Saloon", "IE" to "Saloon",
                                "DE" to "Limousine", "AT" to "Limousine", "CH" to "Limousine"
                            )
                        ),
                        CategoryLevel3(
                            "Hatchback",
                            regionalLabels = mapOf(
                                "DE" to "Kleinwagen / Kompakt", "AT" to "Kleinwagen / Kompakt",
                                "SE" to "Halvkombi"
                            )
                        ),
                        CategoryLevel3(
                            "SUV",
                            regionalLabels = mapOf(
                                "GB" to "SUV / 4x4", "AU" to "SUV / 4WD",
                                "DE" to "SUV / Geländewagen", "AT" to "SUV / Geländewagen"
                            )
                        ),
                        CategoryLevel3(
                            "MPV",
                            regionalLabels = mapOf(
                                "US" to "Minivan", "CA" to "Minivan",
                                "AU" to "People Mover",
                                "DE" to "Van / Kleinbus", "AT" to "Van / Kleinbus", "CH" to "Van / Kleinbus"
                            )
                        ),
                        CategoryLevel3(
                            "Pick-Up",
                            regionalLabels = mapOf(
                                "US" to "Pickup Truck", "CA" to "Pickup Truck",
                                "AU" to "Ute / Pick-Up", "GB" to "Pick-Up / Double Cab"
                            )
                        ),
                        CategoryLevel3(
                            "Wagon / Estate",
                            regionalLabels = mapOf(
                                "GB" to "Estate", "IE" to "Estate",
                                "DE" to "Kombi", "AT" to "Kombi", "CH" to "Kombi",
                                "SE" to "Kombi", "NO" to "Stasjonsvogn", "FR" to "Break",
                                "US" to "Station Wagon", "AU" to "Wagon"
                            )
                        ),
                        CategoryLevel3(
                            "Sports / Coupe / Convertible",
                            regionalLabels = mapOf(
                                "DE" to "Sportwagen / Cabrio", "AT" to "Sportwagen / Cabrio", "CH" to "Sportwagen / Cabrio"
                            )
                        ),
                        CategoryLevel3(
                            "Browse by Make / Brand",
                            level4 = GlobalTaxonomyData.carMakes
                        ),
                        CategoryLevel3("Others")
                    )
                ),
                CategoryLevel2(
                    name = "Certified Cars",
                    regionalLabels = mapOf(
                        "GB" to "Approved Used Cars",
                        "DE" to "Geprüfte Gebrauchte",
                        "SG" to "PARF / Pre-Owned Certified",
                        "US" to "Certified Pre-Owned"
                    )
                ),
                CategoryLevel2(
                    name = "Caravans, Campers & RVs",
                    regionalLabels = mapOf(
                        "DE" to "Wohnmobile & Wohnwagen",
                        "AT" to "Wohnmobile & Wohnwagen",
                        "CH" to "Wohnmobile & Camper",
                        "GB" to "Caravans & Motorhomes",
                        "IE" to "Caravans & Campers",
                        "AU" to "Caravans & Campervans",
                        "US" to "RVs, Campers & Trailers",
                        "CA" to "RVs, Campers & Trailers",
                        "SE" to "Husbil & Husvagn",
                        "NO" to "Bobil & Campingvogn",
                        "FR" to "Camping-cars & Caravanes"
                    ),
                    level3 = listOf(
                        CategoryLevel3("Motorhomes & Campervans"),
                        CategoryLevel3("Caravans & Travel Trailers")
                    )
                ),
                CategoryLevel2(
                    name = "Number Plates",
                    regionalLabels = mapOf(
                        "GB" to "Private Number Plates",
                        "AU" to "Custom Plates",
                        "US" to "Collector & Vanity Plates",
                        "CA" to "Collector Plates"
                    )
                ),
                CategoryLevel2(
                    name = "Motorcycles",
                    regionalLabels = mapOf(
                        "IN" to "Bikes & Scooters",
                        "DE" to "Motorräder & Roller",
                        "AT" to "Motorräder & Roller",
                        "CH" to "Motorräder & Roller"
                    ),
                    level3 = listOf(
                        CategoryLevel3(
                            "Kapcai / Underbone",
                            allowedCountries = setOf("MY", "SG", "IN"),
                            regionalLabels = mapOf("IN" to "Commuter & Moped Bikes")
                        ),
                        CategoryLevel3(
                            "Scooters",
                            regionalLabels = mapOf(
                                "IN" to "Scooters & Activa",
                                "DE" to "Roller / Mopeds", "AT" to "Roller / Mopeds"
                            )
                        ),
                        CategoryLevel3("Superbikes / Sport & Naked"),
                        CategoryLevel3("Cruisers & Touring"),
                        CategoryLevel3("Electric Motorcycles & Scooters"),
                        CategoryLevel3(
                            "Browse by Make / Brand",
                            level4 = GlobalTaxonomyData.motorcycleMakes
                        )
                    )
                ),
                CategoryLevel2(
                    name = "Car Accessories & Parts",
                    regionalLabels = mapOf(
                        "US" to "Auto Parts & Accessories",
                        "CA" to "Auto Parts & Accessories",
                        "GB" to "Car Parts & Accessories",
                        "DE" to "Autoteile & Reifen"
                    ),
                    level3 = listOf(
                        CategoryLevel3("Car Care & Detailing"),
                        CategoryLevel3("Interior & Exterior"),
                        CategoryLevel3("Car Electronics"),
                        CategoryLevel3("Replacement Parts & Tools"),
                        CategoryLevel3(
                            "Tyres & Wheels",
                            regionalLabels = mapOf("US" to "Tires & Wheels", "CA" to "Tires & Wheels", "DE" to "Reifen & Felgen")
                        ),
                        CategoryLevel3("Oil & Fluids"),
                        CategoryLevel3("4x4"),
                        CategoryLevel3("Performance Parts"),
                        CategoryLevel3("Roof Racks & Towing"),
                        CategoryLevel3("Perodua Parts", allowedCountries = SEA_MY_SG),
                        CategoryLevel3("Proton Parts", allowedCountries = SEA_MY_SG)
                    )
                ),
                CategoryLevel2(
                    name = "Motorcycle Accessories & Parts",
                    level3 = listOf(
                        CategoryLevel3("Parts & Components"),
                        CategoryLevel3("Riding Gear & Accessories")
                    )
                ),
                CategoryLevel2("Other Accessories & Parts"),
                CategoryLevel2(
                    name = "Commercial Vehicle & Boats",
                    level3 = listOf(
                        CategoryLevel3("Lorries & Trucks", regionalLabels = mapOf("US" to "Commercial Trucks", "CA" to "Commercial Trucks")),
                        CategoryLevel3("Vans & Pickups"),
                        CategoryLevel3("Boats & Marine")
                    )
                ),
                CategoryLevel2("Trucks & Commercial Vehicles"),
                CategoryLevel2("Trailers"),
                CategoryLevel2("Agriculture & Machinery"),
                CategoryLevel2("Other Vehicles")
            )
        ),
        CategoryLevel1(
            id = "property",
            name = "Property",
            shortName = "Property",
            legacyCategory = ListingCategory.HOUSING,
            regionalLabels = mapOf(
                "US" to "Real Estate & Rentals",
                "CA" to "Real Estate & Rentals",
                "DE" to "Immobilien",
                "AT" to "Immobilien",
                "CH" to "Immobilien",
                "FR" to "Immobilier",
                "ES" to "Inmobiliaria",
                "IT" to "Immobili",
                "NL" to "Woningen",
                "SE" to "Bostad",
                "NO" to "Eiendom",
                "PL" to "Nieruchomości"
            ),
            level2 = listOf(
                CategoryLevel2(
                    name = "Properties for Sale",
                    regionalLabels = mapOf(
                        "US" to "Homes & Land for Sale",
                        "DE" to "Kaufen (For Sale)",
                        "FR" to "Ventes immobilières"
                    ),
                    level3 = listOf(
                        CategoryLevel3(
                            name = "Apartments",
                            level4 = apartmentLevel4,
                            regionalLabels = mapOf(
                                "GB" to "Flats & Apartments",
                                "IE" to "Apartments & Flats",
                                "DE" to "Eigentumswohnungen",
                                "AT" to "Eigentumswohnungen",
                                "CH" to "Eigentumswohnungen",
                                "AU" to "Units & Apartments"
                            ),
                            level4AllowedCountries = apartmentLevel4AllowedCountries,
                            level4RegionalLabels = apartmentLevel4RegionalLabels
                        ),
                        CategoryLevel3(
                            name = "Houses",
                            level4 = houseLevel4,
                            regionalLabels = mapOf(
                                "DE" to "Häuser zum Kauf",
                                "AT" to "Häuser zum Kauf",
                                "CH" to "Häuser zum Kauf",
                                "SE" to "Villor & Radhus"
                            ),
                            level4AllowedCountries = houseLevel4AllowedCountries,
                            level4RegionalLabels = houseLevel4RegionalLabels
                        ),
                        CategoryLevel3(
                            name = "Land",
                            level4 = listOf("Residential Land", "Commercial Land", "Agricultural Land", "Industrial Land"),
                            regionalLabels = mapOf("DE" to "Grundstücke", "IN" to "Plots & Land")
                        ),
                        CategoryLevel3(
                            name = "Commercial Properties",
                            level4 = commercialLevel4,
                            regionalLabels = mapOf("DE" to "Gewerbeimmobilien"),
                            level4RegionalLabels = commercialLevel4RegionalLabels
                        )
                    )
                ),
                CategoryLevel2(
                    name = "Properties for Rent",
                    regionalLabels = mapOf(
                        "GB" to "Properties to Rent",
                        "IE" to "Properties to Rent",
                        "DE" to "Mieten (For Rent)",
                        "FR" to "Locations"
                    ),
                    level3 = listOf(
                        CategoryLevel3(
                            name = "Apartments",
                            level4 = apartmentLevel4,
                            regionalLabels = mapOf(
                                "GB" to "Flats & Apartments",
                                "DE" to "Mietwohnungen",
                                "AT" to "Mietwohnungen",
                                "CH" to "Mietwohnungen",
                                "AU" to "Units & Apartments"
                            ),
                            level4AllowedCountries = apartmentLevel4AllowedCountries,
                            level4RegionalLabels = apartmentLevel4RegionalLabels
                        ),
                        CategoryLevel3(
                            name = "Houses",
                            level4 = houseLevel4.filterNot { it == "Cluster Home" } + "Cluster Home",
                            regionalLabels = mapOf("DE" to "Häuser zur Miete"),
                            level4AllowedCountries = houseLevel4AllowedCountries,
                            level4RegionalLabels = houseLevel4RegionalLabels
                        ),
                        CategoryLevel3(
                            name = "Rooms",
                            level4 = roomLevel4,
                            regionalLabels = mapOf(
                                "DE" to "WG- & Mietzimmer",
                                "AT" to "WG- & Mietzimmer",
                                "CH" to "WG-Zimmer",
                                "IN" to "Rooms & PG",
                                "GB" to "Rooms & Flatshares"
                            ),
                            level4AllowedCountries = roomLevel4AllowedCountries,
                            level4RegionalLabels = roomLevel4RegionalLabels
                        ),
                        CategoryLevel3(
                            name = "Commercial Properties",
                            level4 = commercialLevel4,
                            regionalLabels = mapOf("DE" to "Gewerbe zur Miete"),
                            level4RegionalLabels = commercialLevel4RegionalLabels
                        )
                    )
                ),
                CategoryLevel2(
                    name = "Apartment Directory",
                    regionalLabels = mapOf(
                        "SG" to "HDB & Condo Directory",
                        "MY" to "Condo & Taman Directory",
                        "US" to "Building Directory"
                    )
                ),
                CategoryLevel2(
                    name = "New Projects",
                    regionalLabels = mapOf(
                        "IN" to "RERA New Projects",
                        "DE" to "Neubauprojekte",
                        "GB" to "New Homes & Developments"
                    )
                ),
                CategoryLevel2("Holiday Rentals"),
                CategoryLevel2("Housing Swap"),
                CategoryLevel2("Caravans & Chalets"),
                CategoryLevel2("Parking Spots"),
                CategoryLevel2("Shops for Rent or Sale"),
                CategoryLevel2("Office & Commercial Space"),
                CategoryLevel2("Businesses for Sale", legacyCategoryOverride = ListingCategory.PRODUCTS),
                CategoryLevel2(
                    name = "Real Estate Agents",
                    legacyCategoryOverride = ListingCategory.SERVICES,
                    regionalLabels = mapOf("GB" to "Estate Agents", "IE" to "Estate Agents")
                )
            )
        ),
        CategoryLevel1(
            id = "electronics",
            name = "Electronics",
            shortName = "Electronics",
            legacyCategory = ListingCategory.PRODUCTS,
            level2 = listOf(
                CategoryLevel2(
                    name = "Mobile Phones & Gadgets",
                    level3 = GlobalTaxonomyData.phonesLevel3
                ),
                CategoryLevel2(
                    name = "Accessories for Phones & Gadgets",
                    level3 = listOf(
                        CategoryLevel3("Cases & Screen Protectors"),
                        CategoryLevel3("Chargers, Cables & Power Banks"),
                        CategoryLevel3("Earbuds & Phone Audio")
                    )
                ),
                CategoryLevel2(
                    name = "TV / Audio / Video",
                    level3 = GlobalTaxonomyData.audioVideoLevel3
                ),
                CategoryLevel2(
                    name = "Computers & Accessories",
                    level3 = GlobalTaxonomyData.computersLevel3
                ),
                CategoryLevel2(
                    name = "Cameras & Photography",
                    level3 = GlobalTaxonomyData.camerasLevel3
                ),
                CategoryLevel2(
                    name = "Games & Consoles",
                    level3 = GlobalTaxonomyData.gamingLevel3
                ),
                CategoryLevel2(
                    name = "Smart Home & Security",
                    level3 = listOf(
                        CategoryLevel3("Smart Speakers & Hubs"),
                        CategoryLevel3("Security Cameras & Doorbells"),
                        CategoryLevel3("Smart Lighting & Thermostats")
                    )
                )
            )
        ),
        CategoryLevel1(
            id = "home_personal",
            name = "Home & Personal Items",
            shortName = "Home & Personal",
            legacyCategory = ListingCategory.PRODUCTS,
            level2 = listOf(
                CategoryLevel2(
                    name = "Women's Collection",
                    level3 = listOf(
                        CategoryLevel3("Apparel / Clothes", level4 = GlobalTaxonomyData.womensClothingLevel4),
                        CategoryLevel3("Bags & Wallets"),
                        CategoryLevel3("Shoes"),
                        CategoryLevel3("Watches & Fashion Accessories"),
                        CategoryLevel3("Health, Beauty & Wedding")
                    )
                ),
                CategoryLevel2(
                    name = "Men's Collection",
                    level3 = listOf(
                        CategoryLevel3("Men Apparel / Clothes"),
                        CategoryLevel3("Men Bags & Wallets"),
                        CategoryLevel3("Men Shoes"),
                        CategoryLevel3("Men Watches & Fashion Accessories"),
                        CategoryLevel3("Men Health & Beauty"),
                        CategoryLevel3("Men Wedding"),
                        CategoryLevel3("Workwear & Safety Wear")
                    )
                ),
                CategoryLevel2(
                    name = "Unisex Collection",
                    level3 = listOf(
                        CategoryLevel3("Jewellery"),
                        CategoryLevel3("Watches"),
                        CategoryLevel3("Sunglasses"),
                        CategoryLevel3("Sewing & Knitting Machines"),
                        CategoryLevel3("Wedding Clothes & Accessories")
                    )
                ),
                CategoryLevel2(
                    name = "Baby, Kids & Maternity",
                    regionalLabels = mapOf("DE" to "Familie, Kind & Baby", "GB" to "Baby & Kids"),
                    level3 = GlobalTaxonomyData.babyKidsLevel3
                ),
                CategoryLevel2(
                    name = "Bed & Bath",
                    level3 = listOf(
                        CategoryLevel3("Bedsheets & Comforters"),
                        CategoryLevel3("Pillows"),
                        CategoryLevel3("Towels & Bath Organizers")
                    )
                ),
                CategoryLevel2(
                    name = "Home Appliances & Kitchen",
                    level3 = GlobalTaxonomyData.applianceLevel3
                ),
                CategoryLevel2(
                    name = "Furniture & Decoration",
                    level3 = GlobalTaxonomyData.furnitureLevel3
                ),
                CategoryLevel2(
                    name = "Garden Items",
                    level3 = GlobalTaxonomyData.gardenLevel3
                ),
                CategoryLevel2(
                    name = "Health & Beauty",
                    level3 = GlobalTaxonomyData.healthAndBeautyLevel3
                ),
                CategoryLevel2(
                    name = "DIY Tools & Materials",
                    level3 = GlobalTaxonomyData.diyToolsLevel3
                ),
                CategoryLevel2("Office Furniture & Equipment")
            )
        ),
        CategoryLevel1(
            id = "leisure_sports_hobbies",
            name = "Leisure / Sports / Hobbies",
            shortName = "Leisure & Hobbies",
            legacyCategory = ListingCategory.PRODUCTS,
            level2 = listOf(
                CategoryLevel2(
                    name = "Textbooks",
                    regionalLabels = mapOf(
                        "IN" to "NCERT, Exam & College Books",
                        "DE" to "Schul- & Fachbücher",
                        "GB" to "Academic & Revision Books"
                    )
                ),
                CategoryLevel2(
                    name = "Sports & Outdoors",
                    level3 = GlobalTaxonomyData.sportsLevel3
                ),
                CategoryLevel2(
                    name = "Hobby & Collectibles",
                    level3 = listOf(
                        CategoryLevel3("Art & Collectibles"),
                        CategoryLevel3("Hobbies & Interests"),
                        CategoryLevel3("Trading Cards & Diecast"),
                        CategoryLevel3("Stamps, Coins & Antiques"),
                        CategoryLevel3("Memorabilia & Board Games")
                    )
                ),
                CategoryLevel2(
                    name = "Music / Movies / Books / Magazines",
                    level3 = GlobalTaxonomyData.booksMediaLevel3
                ),
                CategoryLevel2(
                    name = "Tickets & Vouchers",
                    level3 = listOf(
                        CategoryLevel3("Event & Concert Tickets"),
                        CategoryLevel3("Theme Park Passes"),
                        CategoryLevel3("Shopping & Gift Vouchers")
                    )
                ),
                CategoryLevel2(
                    name = "Music Instruments",
                    level3 = GlobalTaxonomyData.musicInstrumentsLevel3
                )
            )
        ),
        CategoryLevel1(
            id = "jobs_services",
            name = "Jobs & Services",
            shortName = "Jobs & Services",
            legacyCategory = ListingCategory.SERVICES,
            level2 = listOf(
                CategoryLevel2(
                    name = "Jobs",
                    level3 = GlobalTaxonomyData.jobsLevel3
                ),
                CategoryLevel2(
                    name = "Services",
                    level3 = GlobalTaxonomyData.servicesLevel3
                )
            )
        ),
        CategoryLevel1(
            id = "business_to_business",
            name = "Business to Business",
            shortName = "B2B",
            legacyCategory = ListingCategory.PRODUCTS,
            level2 = listOf(
                CategoryLevel2(
                    name = "Professional / Business Equipment",
                    level3 = listOf(
                        CategoryLevel3("F&B & Catering Equipment"),
                        CategoryLevel3("Containers & Cabins"),
                        CategoryLevel3("Industrial & Office Machinery"),
                        CategoryLevel3("Solar, Generators & Power")
                    )
                ),
                CategoryLevel2("Commercial Equipment"),
                CategoryLevel2(
                    name = "Business for Sale",
                    level3 = listOf(
                        CategoryLevel3("F&B / Cafe / Restaurant"),
                        CategoryLevel3("Retail & Laundry"),
                        CategoryLevel3("Tuition / Clinic / Homestay")
                    )
                ),
                CategoryLevel2(
                    name = "Business Opportunities",
                    level3 = listOf(
                        CategoryLevel3("Business Opportunities"),
                        CategoryLevel3("Franchise for Sale")
                    )
                )
            )
        ),
        CategoryLevel1(
            id = "pets",
            name = "Pets",
            shortName = "Pets",
            legacyCategory = ListingCategory.PRODUCTS,
            regionalLabels = mapOf(
                "DE" to "Haustiere & Zubehör",
                "SE" to "Husdjur",
                "FR" to "Animaux"
            ),
            level2 = listOf(
                CategoryLevel2(
                    name = "Puppies & Dogs",
                    level3 = GlobalTaxonomyData.dogBreeds.map { CategoryLevel3(it) }
                ),
                CategoryLevel2(
                    name = "Kittens & Cats",
                    level3 = GlobalTaxonomyData.catBreeds.map { CategoryLevel3(it) }
                ),
                CategoryLevel2(
                    name = "Birds",
                    level3 = GlobalTaxonomyData.birdTypes.map { CategoryLevel3(it) }
                ),
                CategoryLevel2("Rabbits & Bunnies"),
                CategoryLevel2("Horses & Ponies"),
                CategoryLevel2("Fish"),
                CategoryLevel2("Frogs & Amphibians"),
                CategoryLevel2("Reptiles"),
                CategoryLevel2("Small Furries"),
                CategoryLevel2("Exotic Pets"),
                CategoryLevel2("Livestock & Farm Animals"),
                CategoryLevel2(
                    name = "Pet Food & Accessories",
                    level3 = listOf(
                        CategoryLevel3("Pet Supplies & Accessories")
                    )
                ),
                CategoryLevel2("Pet Services", legacyCategoryOverride = ListingCategory.SERVICES),
                CategoryLevel2("Missing, Lost & Found Pets", legacyCategoryOverride = ListingCategory.COMMUNITY)
            )
        ),
        CategoryLevel1(
            id = "travel",
            name = "Travel",
            shortName = "Travel",
            legacyCategory = ListingCategory.SERVICES,
            level2 = listOf(
                CategoryLevel2(
                    name = "Accommodation & Homestays",
                    legacyCategoryOverride = ListingCategory.HOUSING,
                    regionalLabels = mapOf(
                        "DE" to "Ferienwohnungen & Unterkunft",
                        "AT" to "Ferienwohnungen & Hütten",
                        "CH" to "Ferienwohnungen & Chalets",
                        "GB" to "Holiday Lets & B&Bs",
                        "US" to "Vacation Rentals",
                        "CA" to "Vacation Rentals & Cabins",
                        "SE" to "Stugor & Semesterboende"
                    )
                ),
                CategoryLevel2(
                    name = "Domestic Holiday Accommodation",
                    legacyCategoryOverride = ListingCategory.HOUSING,
                    regionalLabels = mapOf(
                        "GB" to "UK Holiday Accommodation",
                        "US" to "Domestic Vacation Stays"
                    )
                ),
                CategoryLevel2("Hotels & Hotel Accommodation", legacyCategoryOverride = ListingCategory.HOUSING),
                CategoryLevel2("Serviced Apartments", legacyCategoryOverride = ListingCategory.HOUSING),
                CategoryLevel2("Holiday Homes", legacyCategoryOverride = ListingCategory.HOUSING),
                CategoryLevel2("Nearby Regional Getaways"),
                CategoryLevel2("Holiday Caravans & Chalets", legacyCategoryOverride = ListingCategory.HOUSING),
                CategoryLevel2("Activity Holidays"),
                CategoryLevel2("Boat Charter"),
                CategoryLevel2("Campsites & Camping"),
                CategoryLevel2("Day Trips & Coach Tours"),
                CategoryLevel2(
                    name = "Continental & Regional Stays",
                    regionalLabels = mapOf("GB" to "Europe Holiday Accommodation", "IE" to "Europe Holiday Accommodation")
                ),
                CategoryLevel2(
                    name = "Long-Haul & Overseas Holidays",
                    regionalLabels = mapOf("GB" to "Holidays in USA & Overseas")
                ),
                CategoryLevel2("House Swap Holidays", legacyCategoryOverride = ListingCategory.HOUSING),
                CategoryLevel2("Tours and Holidays"),
                CategoryLevel2("Travel Agents"),
                CategoryLevel2("Travel Companion Wanted", legacyCategoryOverride = ListingCategory.COMMUNITY),
                CategoryLevel2("Travel Services"),
                CategoryLevel2("Working Holidays")
            )
        ),
        CategoryLevel1(
            id = "community",
            name = "Community",
            shortName = "Community",
            legacyCategory = ListingCategory.COMMUNITY,
            regionalLabels = mapOf(
                "DE" to "Nachbarschaft & Community",
                "FR" to "Communauté",
                "ES" to "Comunidad",
                "SE" to "Gemenskap & Lokalt"
            ),
            level2 = GlobalTaxonomyData.communityLevel2
        ),
        CategoryLevel1(
            id = "boats",
            name = "Boats",
            shortName = "Boats",
            legacyCategory = ListingCategory.VEHICLES,
            regionalLabels = mapOf(
                "DE" to "Boote & Wassersport",
                "SE" to "Båtar & Marint",
                "NO" to "Båt & Sjø",
                "FR" to "Bateaux & Nautisme"
            ),
            level2 = GlobalTaxonomyData.boatsLevel2
        ),
        CategoryLevel1(
            id = "everything_else",
            name = "Everything Else",
            shortName = "Everything Else",
            legacyCategory = ListingCategory.COMMUNITY,
            level2 = listOf(
                CategoryLevel2("Food", legacyCategoryOverride = ListingCategory.PRODUCTS),
                CategoryLevel2(
                    name = "Items for Swap",
                    legacyCategoryOverride = ListingCategory.COMMUNITY,
                    regionalLabels = mapOf("DE" to "Tauschen (Swap)")
                ),
                CategoryLevel2(
                    name = "Free Stuff & Giveaways",
                    legacyCategoryOverride = ListingCategory.COMMUNITY,
                    regionalLabels = mapOf(
                        "DE" to "Zu verschenken (Free)",
                        "AT" to "Zu verschenken (Free)",
                        "CH" to "Gratis / Zu verschenken",
                        "GB" to "Freebies",
                        "SE" to "Bortskänkes (Free)",
                        "NO" to "Gis bort (Free)",
                        "DK" to "Gratis ting",
                        "NL" to "Gratis af te halen",
                        "FR" to "Dons / Gratuit"
                    )
                ),
                CategoryLevel2("Others", legacyCategoryOverride = ListingCategory.PRODUCTS)
            )
        )
    )

    fun findLevel1(nameOrId: String?): CategoryLevel1? {
        val clean = nameOrId?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return categories.firstOrNull {
            it.name.equals(clean, ignoreCase = true) || it.id.equals(clean, ignoreCase = true)
        }
    }

    fun level2For(level1Name: String?, countryCode: String? = null): List<CategoryLevel2> =
        findLevel1(level1Name)?.level2.orEmpty().filter { it.isAvailableIn(countryCode) }

    fun findLevel2(level1Name: String?, level2Name: String?): CategoryLevel2? {
        val clean2 = level2Name?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return findLevel1(level1Name)?.level2.orEmpty()
            .firstOrNull { it.name.equals(clean2, ignoreCase = true) }
    }

    fun level3For(level1Name: String?, level2Name: String?, countryCode: String? = null): List<CategoryLevel3> =
        findLevel2(level1Name, level2Name)?.level3.orEmpty().filter { it.isAvailableIn(countryCode) }

    fun findLevel3(level1Name: String?, level2Name: String?, level3Name: String?): CategoryLevel3? {
        val clean3 = level3Name?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return findLevel2(level1Name, level2Name)?.level3.orEmpty()
            .firstOrNull { it.name.equals(clean3, ignoreCase = true) }
    }

    fun level4For(
        level1Name: String?,
        level2Name: String?,
        level3Name: String?,
        countryCode: String? = null
    ): List<String> = findLevel3(level1Name, level2Name, level3Name)
        ?.level4ForCountry(countryCode)
        .orEmpty()

    fun displayNameForLevel1(level1Name: String?, countryCode: String?): String =
        findLevel1(level1Name)?.displayName(countryCode) ?: level1Name.orEmpty()

    fun displayNameForLevel2(level1Name: String?, level2Name: String?, countryCode: String?): String =
        findLevel2(level1Name, level2Name)?.displayName(countryCode) ?: level2Name.orEmpty()

    fun displayNameForLevel3(
        level1Name: String?,
        level2Name: String?,
        level3Name: String?,
        countryCode: String?
    ): String = findLevel3(level1Name, level2Name, level3Name)?.displayName(countryCode) ?: level3Name.orEmpty()

    fun displayNameForLevel4(
        level1Name: String?,
        level2Name: String?,
        level3Name: String?,
        level4Name: String?,
        countryCode: String?
    ): String {
        val raw = level4Name?.trim().orEmpty()
        if (raw.isEmpty()) return ""
        return findLevel3(level1Name, level2Name, level3Name)?.displayLevel4Name(raw, countryCode) ?: raw
    }

    fun resolveListingCategory(
        level1Name: String?,
        level2Name: String? = null,
        level3Name: String? = null,
        fallback: ListingCategory = ListingCategory.PRODUCTS
    ): ListingCategory {
        val l1 = findLevel1(level1Name) ?: return fallback
        val l2 = findLevel2(l1.name, level2Name)
        val l3 = findLevel3(l1.name, l2?.name, level3Name)
        return l3?.legacyCategoryOverride ?: l2?.legacyCategoryOverride ?: l1.legacyCategory
    }

    fun defaultSelectionFor(category: ListingCategory): CategorySelection {
        val l1 = when (category) {
            ListingCategory.VEHICLES -> findLevel1("Autos")
            ListingCategory.HOUSING -> findLevel1("Property")
            ListingCategory.SERVICES -> findLevel1("Jobs & Services")
            ListingCategory.COMMUNITY -> findLevel1("Community") ?: findLevel1("Everything Else")
            ListingCategory.PRODUCTS -> findLevel1("Home & Personal Items")
        } ?: categories.first()
        val l2 = l1.level2.firstOrNull {
            (it.legacyCategoryOverride ?: l1.legacyCategory) == category
        } ?: l1.level2.firstOrNull()
        val l3 = l2?.level3?.firstOrNull()
        val l4 = l3?.level4?.firstOrNull()
        return CategorySelection(
            level1 = l1.name,
            level2 = l2?.name.orEmpty(),
            level3 = l3?.name.orEmpty(),
            level4 = l4.orEmpty()
        )
    }

    fun normalizeSelection(
        level1: String?,
        level2: String?,
        level3: String?,
        level4: String?,
        countryCode: String? = null
    ): CategorySelection {
        val l1 = findLevel1(level1) ?: return CategorySelection()
        val l2 = findLevel2(l1.name, level2)?.takeIf { it.isAvailableIn(countryCode) }
        val l3 = if (l2 != null) findLevel3(l1.name, l2.name, level3)?.takeIf { it.isAvailableIn(countryCode) } else null
        val l4 = if (l3 != null && !level4.isNullOrBlank()) {
            l3.level4ForCountry(countryCode).firstOrNull { it.equals(level4.trim(), ignoreCase = true) }.orEmpty()
        } else {
            ""
        }
        return CategorySelection(
            level1 = l1.name,
            level2 = l2?.name.orEmpty(),
            level3 = l3?.name.orEmpty(),
            level4 = l4
        )
    }

    fun fromAttributes(attributes: Map<String, String>): CategorySelection {
        val raw1 = attributes[ATTR_CAT_L1]?.trim().orEmpty()
        if (raw1.isBlank()) return CategorySelection()
        return CategorySelection(
            level1 = findLevel1(raw1)?.name ?: raw1,
            level2 = attributes[ATTR_CAT_L2]?.trim().orEmpty(),
            level3 = attributes[ATTR_CAT_L3]?.trim().orEmpty(),
            level4 = attributes[ATTR_CAT_L4]?.trim().orEmpty()
        )
    }

    fun applyToAttributes(
        attributes: Map<String, String>,
        selection: CategorySelection
    ): Map<String, String> {
        val catEntries = buildList {
            if (selection.level1.isNotBlank()) add(ATTR_CAT_L1 to selection.level1.trim().take(100))
            if (selection.level2.isNotBlank()) add(ATTR_CAT_L2 to selection.level2.trim().take(100))
            if (selection.level3.isNotBlank()) add(ATTR_CAT_L3 to selection.level3.trim().take(100))
            if (selection.level4.isNotBlank()) add(ATTR_CAT_L4 to selection.level4.trim().take(100))
        }
        val otherEntries = attributes.entries
            .filter { (k, v) -> k !in CATEGORY_ATTR_KEYS && k.isNotBlank() && v.isNotBlank() }
            .map { it.key to it.value }
        return (catEntries + otherEntries).take(MAX_LISTING_ATTRIBUTES).toMap()
    }

    fun stripCategoryAttributes(attributes: Map<String, String>): Map<String, String> =
        attributes.filterKeys { it !in CATEGORY_ATTR_KEYS }

    fun formatBreadcrumb(
        level1: String?,
        level2: String? = null,
        level3: String? = null,
        level4: String? = null,
        separator: String = " › ",
        countryCode: String? = null
    ): String {
        val p1 = level1?.trim()?.takeIf { it.isNotEmpty() }?.let {
            if (countryCode.isNullOrBlank()) it else displayNameForLevel1(it, countryCode)
        }
        val p2 = level2?.trim()?.takeIf { it.isNotEmpty() }?.let {
            if (countryCode.isNullOrBlank()) it else displayNameForLevel2(level1, it, countryCode)
        }
        val p3 = level3?.trim()?.takeIf { it.isNotEmpty() }?.let {
            if (countryCode.isNullOrBlank()) it else displayNameForLevel3(level1, level2, it, countryCode)
        }
        val p4 = level4?.trim()?.takeIf { it.isNotEmpty() }?.let {
            if (countryCode.isNullOrBlank()) it else displayNameForLevel4(level1, level2, level3, it, countryCode)
        }
        return listOfNotNull(p1, p2, p3, p4).joinToString(separator)
    }

    fun matchesHierarchy(
        selection: CategorySelection,
        level1: String?,
        level2: String?,
        level3: String?,
        level4: String?
    ): Boolean {
        if (!level1.isNullOrBlank() && !selection.level1.equals(level1.trim(), ignoreCase = true)) {
            return false
        }
        if (!level2.isNullOrBlank() && !selection.level2.equals(level2.trim(), ignoreCase = true)) {
            return false
        }
        if (!level3.isNullOrBlank() && !selection.level3.equals(level3.trim(), ignoreCase = true)) {
            return false
        }
        if (!level4.isNullOrBlank() && !selection.level4.equals(level4.trim(), ignoreCase = true)) {
            return false
        }
        return true
    }

    fun searchPaths(
        query: String,
        limit: Int = 20,
        countryCode: String? = null
    ): List<CategorySearchHit> {
        val q = query.trim().lowercase(Locale.US)
        if (q.length < 2) return emptyList()

        fun scoreNode(canonical: String, display: String): Int {
            val cLow = canonical.lowercase(Locale.US)
            val dLow = display.lowercase(Locale.US)
            if (cLow == q || dLow == q) return 0
            if (cLow.startsWith(q) || dLow.startsWith(q)) return 1
            val aliases = GlobalTaxonomyData.searchAliases[canonical].orEmpty()
            if (aliases.any { it == q || it.startsWith(q) }) return 2
            if (cLow.contains(q) || dLow.contains(q)) return 3
            if (aliases.any { it.contains(q) }) return 4
            return -1
        }

        val scored = mutableListOf<Pair<Int, CategorySearchHit>>()
        val seenKeys = HashSet<String>()

        fun addHit(rank: Int, hit: CategorySearchHit) {
            val key = "${hit.level1}|${hit.level2.orEmpty()}|${hit.level3.orEmpty()}|${hit.level4.orEmpty()}"
            if (seenKeys.add(key)) {
                scored += rank to hit
            }
        }

        for (l1 in categories) {
            val l1Display = l1.displayName(countryCode)
            val l2Visible = l1.level2.filter { it.isAvailableIn(countryCode) }
            val s1 = scoreNode(l1.name, l1Display)
            if (s1 >= 0) {
                addHit(
                    s1 * 10,
                    CategorySearchHit(
                        level1 = l1.name,
                        displayTitle = l1Display,
                        displaySubtitle = "Top Category · ${l2Visible.size} subcategories",
                        resolvedListingCategory = l1.legacyCategory
                    )
                )
            }
            for (l2 in l2Visible) {
                val l2Display = l2.displayName(countryCode)
                val l2Cat = l2.legacyCategoryOverride ?: l1.legacyCategory
                val l3Visible = l2.level3.filter { it.isAvailableIn(countryCode) }
                val s2 = scoreNode(l2.name, l2Display)
                if (s2 >= 0) {
                    addHit(
                        s2 * 10 + 1,
                        CategorySearchHit(
                            level1 = l1.name,
                            level2 = l2.name,
                            displayTitle = l2Display,
                            displaySubtitle = if (l3Visible.isNotEmpty()) {
                                "$l1Display · ${l3Visible.size} subcategories"
                            } else {
                                l1Display
                            },
                            resolvedListingCategory = l2Cat
                        )
                    )
                }
                for (l3 in l3Visible) {
                    val l3Display = l3.displayName(countryCode)
                    val l3Cat = l3.legacyCategoryOverride ?: l2Cat
                    val l4Visible = l3.level4ForCountry(countryCode)
                    val s3 = scoreNode(l3.name, l3Display)
                    if (s3 >= 0) {
                        addHit(
                            s3 * 10 + 2,
                            CategorySearchHit(
                                level1 = l1.name,
                                level2 = l2.name,
                                level3 = l3.name,
                                displayTitle = l3Display,
                                displaySubtitle = "$l1Display › $l2Display" +
                                    if (l4Visible.isNotEmpty()) " · ${l4Visible.size} types" else "",
                                resolvedListingCategory = l3Cat
                            )
                        )
                    }
                    for (l4 in l4Visible) {
                        val l4Display = l3.displayLevel4Name(l4, countryCode)
                        val s4 = scoreNode(l4, l4Display)
                        if (s4 >= 0) {
                            addHit(
                                s4 * 10 + 3,
                                CategorySearchHit(
                                    level1 = l1.name,
                                    level2 = l2.name,
                                    level3 = l3.name,
                                    level4 = l4,
                                    displayTitle = l4Display,
                                    displaySubtitle = "$l1Display › $l2Display › $l3Display",
                                    resolvedListingCategory = l3Cat
                                )
                            )
                        }
                    }
                }
            }
        }
        return scored
            .sortedBy { it.first }
            .take(limit)
            .map { it.second }
    }
}

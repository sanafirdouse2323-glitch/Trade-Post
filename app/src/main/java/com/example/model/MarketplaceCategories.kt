package com.example.model

data class CategoryLevel3(
    val name: String,
    val level4: List<String> = emptyList(),
    val legacyCategoryOverride: ListingCategory? = null
)

data class CategoryLevel2(
    val name: String,
    val level3: List<CategoryLevel3> = emptyList(),
    val legacyCategoryOverride: ListingCategory? = null
)

data class CategoryLevel1(
    val id: String,
    val name: String,
    val shortName: String,
    val legacyCategory: ListingCategory,
    val level2: List<CategoryLevel2> = emptyList()
)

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

    fun formatBreadcrumb(separator: String = " › "): String =
        MarketplaceCategories.formatBreadcrumb(level1, level2, level3, level4, separator)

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

    val CATEGORY_ATTR_KEYS: Set<String> = setOf(ATTR_CAT_L1, ATTR_CAT_L2, ATTR_CAT_L3, ATTR_CAT_L4)

    val homeCategoryShortcuts: List<HomeCategoryShortcut> = listOf(
        HomeCategoryShortcut("electronics", "Electronics", "Electronics"),
        HomeCategoryShortcut("vehicles", "Vehicles", "Autos"),
        HomeCategoryShortcut("property", "Property", "Property"),
        HomeCategoryShortcut("furniture", "Furniture", "Home & Personal Items", "Furniture & Decoration"),
        HomeCategoryShortcut("fashion", "Fashion", "Home & Personal Items", "Women's Collection"),
        HomeCategoryShortcut("home", "Home", "Home & Personal Items", "Home Appliances & Kitchen"),
        HomeCategoryShortcut("jobs", "Jobs", "Jobs & Services", "Jobs"),
        HomeCategoryShortcut("services", "Services", "Jobs & Services", "Services")
    )

    val categories: List<CategoryLevel1> = listOf(
        CategoryLevel1(
            id = "autos",
            name = "Autos",
            shortName = "Autos",
            legacyCategory = ListingCategory.VEHICLES,
            level2 = listOf(
                CategoryLevel2(
                    name = "Cars",
                    level3 = listOf(
                        CategoryLevel3("Sedan"),
                        CategoryLevel3("Hatchback"),
                        CategoryLevel3("SUV"),
                        CategoryLevel3("MPV"),
                        CategoryLevel3("Pick-Up"),
                        CategoryLevel3("Sports / Coupe / Convertible"),
                        CategoryLevel3("Others")
                    )
                ),
                CategoryLevel2("Certified Cars"),
                CategoryLevel2("Number Plates"),
                CategoryLevel2(
                    name = "Motorcycles",
                    level3 = listOf(
                        CategoryLevel3("Kapcai / Underbone"),
                        CategoryLevel3("Scooters"),
                        CategoryLevel3("Superbikes / Sport & Naked"),
                        CategoryLevel3("Electric Motorcycles & Scooters")
                    )
                ),
                CategoryLevel2(
                    name = "Car Accessories & Parts",
                    level3 = listOf(
                        CategoryLevel3("Car Care & Detailing"),
                        CategoryLevel3("Interior & Exterior"),
                        CategoryLevel3("Car Electronics"),
                        CategoryLevel3("Replacement Parts & Tools"),
                        CategoryLevel3("Tyres & Wheels"),
                        CategoryLevel3("Oil & Fluids"),
                        CategoryLevel3("4x4"),
                        CategoryLevel3("Performance Parts"),
                        CategoryLevel3("Perodua Parts"),
                        CategoryLevel3("Proton Parts")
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
                        CategoryLevel3("Lorries & Trucks"),
                        CategoryLevel3("Vans & Pickups"),
                        CategoryLevel3("Boats & Marine")
                    )
                )
            )
        ),
        CategoryLevel1(
            id = "property",
            name = "Property",
            shortName = "Property",
            legacyCategory = ListingCategory.HOUSING,
            level2 = listOf(
                CategoryLevel2(
                    name = "Properties for Sale",
                    level3 = listOf(
                        CategoryLevel3(
                            name = "Apartments",
                            level4 = listOf("Apartment", "Condominium", "Service Residence", "Studio")
                        ),
                        CategoryLevel3(
                            name = "Houses",
                            level4 = listOf("Terrace / Link House", "Semi-Detached", "Bungalow / Detached", "Townhouse", "Cluster Home")
                        ),
                        CategoryLevel3(
                            name = "Land",
                            level4 = listOf("Residential Land", "Commercial Land", "Agricultural Land", "Industrial Land")
                        ),
                        CategoryLevel3(
                            name = "Commercial Properties",
                            level4 = listOf("Shop Lot", "Office Space", "Retail Space", "Factory / Warehouse")
                        )
                    )
                ),
                CategoryLevel2(
                    name = "Properties for Rent",
                    level3 = listOf(
                        CategoryLevel3(
                            name = "Apartments",
                            level4 = listOf("Apartment", "Condominium", "Service Residence", "Studio")
                        ),
                        CategoryLevel3(
                            name = "Houses",
                            level4 = listOf("Terrace / Link House", "Semi-Detached", "Bungalow / Detached", "Townhouse")
                        ),
                        CategoryLevel3(
                            name = "Rooms",
                            level4 = listOf("Master Room", "Middle Room", "Single Room", "Shared Room")
                        ),
                        CategoryLevel3(
                            name = "Commercial Properties",
                            level4 = listOf("Shop Lot", "Office Space", "Retail Space", "Factory / Warehouse")
                        )
                    )
                ),
                CategoryLevel2("Apartment Directory"),
                CategoryLevel2("New Projects")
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
                    level3 = listOf(
                        CategoryLevel3("Phones"),
                        CategoryLevel3("Tablets"),
                        CategoryLevel3("Smartwatches & Wearables"),
                        CategoryLevel3("Refurbished & Warranty Phones"),
                        CategoryLevel3("Electronics Repair / Service", legacyCategoryOverride = ListingCategory.SERVICES)
                    )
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
                    level3 = listOf(
                        CategoryLevel3("Televisions"),
                        CategoryLevel3("Home Theater & Soundbars"),
                        CategoryLevel3("Speakers, Amplifiers & Karaoke")
                    )
                ),
                CategoryLevel2(
                    name = "Computers & Accessories",
                    level3 = listOf(
                        CategoryLevel3("Laptops & Notebooks"),
                        CategoryLevel3("Desktops & PCs"),
                        CategoryLevel3("Monitors & Displays"),
                        CategoryLevel3("Printers & Scanners"),
                        CategoryLevel3("Networking & PC Components")
                    )
                ),
                CategoryLevel2(
                    name = "Cameras & Photography",
                    level3 = listOf(
                        CategoryLevel3("DSLR & Mirrorless Cameras"),
                        CategoryLevel3("Action Cameras & Drones"),
                        CategoryLevel3("Lenses, Tripods & Lighting")
                    )
                ),
                CategoryLevel2(
                    name = "Games & Consoles",
                    level3 = listOf(
                        CategoryLevel3("Gaming Consoles"),
                        CategoryLevel3("Video Games"),
                        CategoryLevel3("Controllers & Gaming Accessories")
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
                        CategoryLevel3("Apparel / Clothes"),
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
                        CategoryLevel3("Men Wedding")
                    )
                ),
                CategoryLevel2("Unisex Collection"),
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
                    level3 = listOf(
                        CategoryLevel3("Refrigerators & Washing Machines"),
                        CategoryLevel3("Air Conditioners & Fans"),
                        CategoryLevel3("Kitchen Appliances & Cookware"),
                        CategoryLevel3("Water Purifiers & Home Maintenance")
                    )
                ),
                CategoryLevel2(
                    name = "Furniture & Decoration",
                    level3 = listOf(
                        CategoryLevel3("Sofas & Living Room"),
                        CategoryLevel3("Dining Tables & Chairs"),
                        CategoryLevel3("Beds, Mattresses & Wardrobes"),
                        CategoryLevel3("Carpets, Mirrors & Interior Decor")
                    )
                ),
                CategoryLevel2(
                    name = "Garden Items",
                    level3 = listOf(
                        CategoryLevel3("Outdoor Furniture"),
                        CategoryLevel3("Plants & Pots"),
                        CategoryLevel3("Gardening Tools")
                    )
                )
            )
        ),
        CategoryLevel1(
            id = "leisure_sports_hobbies",
            name = "Leisure / Sports / Hobbies",
            shortName = "Leisure & Hobbies",
            legacyCategory = ListingCategory.PRODUCTS,
            level2 = listOf(
                CategoryLevel2("Textbooks"),
                CategoryLevel2(
                    name = "Sports & Outdoors",
                    level3 = listOf(
                        CategoryLevel3("Fitness & Gym Equipment"),
                        CategoryLevel3("Cycling"),
                        CategoryLevel3("Camping & Outdoor Gear"),
                        CategoryLevel3("Golf & Team Sports")
                    )
                ),
                CategoryLevel2(
                    name = "Hobby & Collectibles",
                    level3 = listOf(
                        CategoryLevel3("Trading Cards & Diecast"),
                        CategoryLevel3("Stamps, Coins & Antiques"),
                        CategoryLevel3("Memorabilia & Board Games")
                    )
                ),
                CategoryLevel2("Music / Movies / Books / Magazines"),
                CategoryLevel2(
                    name = "Tickets & Vouchers",
                    level3 = listOf(
                        CategoryLevel3("Event & Concert Tickets"),
                        CategoryLevel3("Theme Park Passes"),
                        CategoryLevel3("Shopping & Gift Vouchers")
                    )
                ),
                CategoryLevel2("Music Instruments")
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
                    level3 = listOf(
                        CategoryLevel3("Admin / Data Entry"),
                        CategoryLevel3("Sales & Marketing"),
                        CategoryLevel3("Transport & Delivery"),
                        CategoryLevel3("Food / Restaurants / Cafe (F&B)"),
                        CategoryLevel3("IT (Technology)"),
                        CategoryLevel3("Engineering"),
                        CategoryLevel3("Customer Service & Retail")
                    )
                ),
                CategoryLevel2(
                    name = "Services",
                    level3 = listOf(
                        CategoryLevel3("Renovation & Designs"),
                        CategoryLevel3("Electrical & Plumbing / Repair"),
                        CategoryLevel3("Air Conditioning"),
                        CategoryLevel3("Cleaning & Disinfection"),
                        CategoryLevel3("Moving & Delivery"),
                        CategoryLevel3("Tuition / Education"),
                        CategoryLevel3("Events & Others")
                    )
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
                        CategoryLevel3("Industrial & Office Machinery")
                    )
                ),
                CategoryLevel2(
                    name = "Business for Sale",
                    level3 = listOf(
                        CategoryLevel3("F&B / Cafe / Restaurant"),
                        CategoryLevel3("Retail & Laundry"),
                        CategoryLevel3("Tuition / Clinic / Homestay")
                    )
                )
            )
        ),
        CategoryLevel1(
            id = "pets",
            name = "Pets",
            shortName = "Pets",
            legacyCategory = ListingCategory.PRODUCTS,
            level2 = listOf(
                CategoryLevel2(
                    name = "All Pets",
                    level3 = listOf(
                        CategoryLevel3("Cats"),
                        CategoryLevel3("Dogs"),
                        CategoryLevel3("Birds"),
                        CategoryLevel3("Fish"),
                        CategoryLevel3("Small Mammals"),
                        CategoryLevel3("Pet Supplies & Accessories")
                    )
                )
            )
        ),
        CategoryLevel1(
            id = "travel",
            name = "Travel",
            shortName = "Travel",
            legacyCategory = ListingCategory.SERVICES,
            level2 = listOf(
                CategoryLevel2("Accommodation & Homestays", legacyCategoryOverride = ListingCategory.HOUSING),
                CategoryLevel2("Tours and Holidays")
            )
        ),
        CategoryLevel1(
            id = "everything_else",
            name = "Everything Else",
            shortName = "Everything Else",
            legacyCategory = ListingCategory.COMMUNITY,
            level2 = listOf(
                CategoryLevel2("Food", legacyCategoryOverride = ListingCategory.PRODUCTS),
                CategoryLevel2("Items for Swap", legacyCategoryOverride = ListingCategory.COMMUNITY),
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

    fun level2For(level1Name: String?): List<CategoryLevel2> =
        findLevel1(level1Name)?.level2.orEmpty()

    fun findLevel2(level1Name: String?, level2Name: String?): CategoryLevel2? {
        val clean2 = level2Name?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return level2For(level1Name).firstOrNull { it.name.equals(clean2, ignoreCase = true) }
    }

    fun level3For(level1Name: String?, level2Name: String?): List<CategoryLevel3> =
        findLevel2(level1Name, level2Name)?.level3.orEmpty()

    fun findLevel3(level1Name: String?, level2Name: String?, level3Name: String?): CategoryLevel3? {
        val clean3 = level3Name?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return level3For(level1Name, level2Name).firstOrNull { it.name.equals(clean3, ignoreCase = true) }
    }

    fun level4For(level1Name: String?, level2Name: String?, level3Name: String?): List<String> =
        findLevel3(level1Name, level2Name, level3Name)?.level4.orEmpty()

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
            ListingCategory.COMMUNITY -> findLevel1("Everything Else")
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
        level4: String?
    ): CategorySelection {
        val l1 = findLevel1(level1) ?: return CategorySelection()
        val l2 = findLevel2(l1.name, level2)
        val l3 = if (l2 != null) findLevel3(l1.name, l2.name, level3) else null
        val l4 = if (l3 != null && !level4.isNullOrBlank()) {
            l3.level4.firstOrNull { it.equals(level4.trim(), ignoreCase = true) }.orEmpty()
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
        return (catEntries + otherEntries).take(10).toMap()
    }

    fun stripCategoryAttributes(attributes: Map<String, String>): Map<String, String> =
        attributes.filterKeys { it !in CATEGORY_ATTR_KEYS }

    fun formatBreadcrumb(
        level1: String?,
        level2: String? = null,
        level3: String? = null,
        level4: String? = null,
        separator: String = " › "
    ): String = listOfNotNull(
        level1?.trim()?.takeIf { it.isNotEmpty() },
        level2?.trim()?.takeIf { it.isNotEmpty() },
        level3?.trim()?.takeIf { it.isNotEmpty() },
        level4?.trim()?.takeIf { it.isNotEmpty() }
    ).joinToString(separator)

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

    fun searchPaths(query: String, limit: Int = 18): List<CategorySearchHit> {
        val q = query.trim().lowercase()
        if (q.length < 2) return emptyList()
        val hits = mutableListOf<CategorySearchHit>()
        for (l1 in categories) {
            if (l1.name.lowercase().contains(q)) {
                hits += CategorySearchHit(
                    level1 = l1.name,
                    displayTitle = l1.name,
                    displaySubtitle = "Top Category · ${l1.level2.size} subcategories",
                    resolvedListingCategory = l1.legacyCategory
                )
            }
            for (l2 in l1.level2) {
                val l2Cat = l2.legacyCategoryOverride ?: l1.legacyCategory
                if (l2.name.lowercase().contains(q)) {
                    hits += CategorySearchHit(
                        level1 = l1.name,
                        level2 = l2.name,
                        displayTitle = l2.name,
                        displaySubtitle = if (l2.level3.isNotEmpty()) {
                            "${l1.name} · ${l2.level3.size} subcategories"
                        } else {
                            l1.name
                        },
                        resolvedListingCategory = l2Cat
                    )
                }
                for (l3 in l2.level3) {
                    val l3Cat = l3.legacyCategoryOverride ?: l2Cat
                    if (l3.name.lowercase().contains(q)) {
                        hits += CategorySearchHit(
                            level1 = l1.name,
                            level2 = l2.name,
                            level3 = l3.name,
                            displayTitle = l3.name,
                            displaySubtitle = "${l1.name} › ${l2.name}" +
                                if (l3.level4.isNotEmpty()) " · ${l3.level4.size} types" else "",
                            resolvedListingCategory = l3Cat
                        )
                    }
                    for (l4 in l3.level4) {
                        if (l4.lowercase().contains(q)) {
                            hits += CategorySearchHit(
                                level1 = l1.name,
                                level2 = l2.name,
                                level3 = l3.name,
                                level4 = l4,
                                displayTitle = l4,
                                displaySubtitle = "${l1.name} › ${l2.name} › ${l3.name}",
                                resolvedListingCategory = l3Cat
                            )
                        }
                    }
                }
            }
        }
        return hits.take(limit)
    }
}

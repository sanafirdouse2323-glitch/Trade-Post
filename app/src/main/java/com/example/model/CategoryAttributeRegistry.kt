package com.example.model

import java.util.Locale

object CategoryAttributeRegistry {

    private val DACH = setOf("DE", "AT", "CH")
    private val NORDICS = setOf("SE", "NO", "DK", "FI")
    private val COMMONWEALTH_SQFT = setOf("MY", "SG", "IN")

    fun supportsProductCondition(
        category: ListingCategory,
        selection: CategorySelection
    ): Boolean {
        val l1 = selection.level1.trim()
        val l2 = selection.level2.trim()
        val l3 = selection.level3.trim()
        if (category == ListingCategory.HOUSING ||
            category == ListingCategory.SERVICES ||
            category == ListingCategory.COMMUNITY
        ) {
            return false
        }
        if (l2.equals("Jobs", ignoreCase = true) ||
            l2.equals("Business for Sale", ignoreCase = true) ||
            l2.equals("Businesses for Sale", ignoreCase = true) ||
            l2.equals("Business Opportunities", ignoreCase = true) ||
            l2.equals("Free Stuff & Giveaways", ignoreCase = true) ||
            l2.equals("Accommodation & Homestays", ignoreCase = true) ||
            l2.equals("Domestic Holiday Accommodation", ignoreCase = true) ||
            l2.equals("Hotels & Hotel Accommodation", ignoreCase = true) ||
            l2.equals("Serviced Apartments", ignoreCase = true) ||
            l2.equals("Holiday Homes", ignoreCase = true) ||
            l2.equals("Holiday Rentals", ignoreCase = true) ||
            l2.equals("House Swap Holidays", ignoreCase = true) ||
            l2.equals("Holiday Caravans & Chalets", ignoreCase = true) ||
            l2.equals("Tours and Holidays", ignoreCase = true) ||
            l2.equals("Real Estate Agents", ignoreCase = true) ||
            l2.equals("Pet Services", ignoreCase = true) ||
            l2.equals("Missing, Lost & Found Pets", ignoreCase = true) ||
            l2.equals("Boat Chartering", ignoreCase = true) ||
            l2.equals("Housing Swap", ignoreCase = true) ||
            l2.equals("Parking Spots", ignoreCase = true)
        ) {
            return false
        }
        if (l1.equals("Property", ignoreCase = true) || l1.equals("Community", ignoreCase = true)) {
            return false
        }
        if (l1.equals("Pets", ignoreCase = true) &&
            !l2.equals("Pet Food & Accessories", ignoreCase = true) &&
            !l3.equals("Pet Supplies & Accessories", ignoreCase = true)
        ) {
            return false
        }
        return true
    }

    fun supportsCarryability(
        category: ListingCategory,
        selection: CategorySelection
    ): Boolean {
        val l1 = selection.level1.trim()
        val l2 = selection.level2.trim()
        val l3 = selection.level3.trim()
        if (category == ListingCategory.HOUSING ||
            category == ListingCategory.SERVICES ||
            category == ListingCategory.COMMUNITY
        ) {
            return false
        }
        if (l1.equals("Property", ignoreCase = true) ||
            l1.equals("Community", ignoreCase = true) ||
            l2.equals("Jobs", ignoreCase = true) ||
            l2.equals("Business for Sale", ignoreCase = true) ||
            l2.equals("Businesses for Sale", ignoreCase = true) ||
            l2.equals("Business Opportunities", ignoreCase = true) ||
            l2.equals("Tickets & Vouchers", ignoreCase = true) ||
            l2.equals("Number Plates", ignoreCase = true) ||
            l2.equals("Cars", ignoreCase = true) ||
            l2.equals("Certified Cars", ignoreCase = true) ||
            l2.equals("Caravans, Campers & RVs", ignoreCase = true) ||
            l2.equals("Commercial Vehicle & Boats", ignoreCase = true) ||
            l2.equals("Trucks & Commercial Vehicles", ignoreCase = true) ||
            l2.equals("Trailers", ignoreCase = true) ||
            l2.equals("Agriculture & Machinery", ignoreCase = true) ||
            l2.equals("Pet Services", ignoreCase = true) ||
            l2.equals("Missing, Lost & Found Pets", ignoreCase = true)
        ) {
            return false
        }
        if (l1.equals("Boats", ignoreCase = true) &&
            !l2.equals("Boat Accessories", ignoreCase = true) &&
            !l2.equals("Canoes & Kayaks", ignoreCase = true)
        ) {
            return false
        }
        if (l1.equals("Pets", ignoreCase = true) &&
            !l2.equals("Pet Food & Accessories", ignoreCase = true) &&
            !l3.equals("Pet Supplies & Accessories", ignoreCase = true)
        ) {
            return false
        }
        return true
    }

    fun fieldsFor(
        selection: CategorySelection,
        countryCode: String? = null,
        fallbackCategory: ListingCategory? = null
    ): List<CustomFieldDef> {
        val code = countryCode?.trim()?.uppercase(Locale.US).orEmpty()
        val effectiveCode = code.ifBlank { MarketplaceRegions.defaultCountryCode() }
        val l1 = selection.level1.trim()
        val l2 = selection.level2.trim()
        val l3 = selection.level3.trim()
        val l4 = selection.level4.trim()
        val resolvedCategory = if (l1.isNotBlank()) {
            selection.resolvedListingCategory
        } else {
            fallbackCategory ?: ListingCategory.PRODUCTS
        }

        if (l2.equals("Accommodation & Homestays", ignoreCase = true) ||
            l2.equals("Domestic Holiday Accommodation", ignoreCase = true) ||
            l2.equals("Hotels & Hotel Accommodation", ignoreCase = true) ||
            l2.equals("Serviced Apartments", ignoreCase = true) ||
            l2.equals("Holiday Homes", ignoreCase = true) ||
            l2.equals("Holiday Rentals", ignoreCase = true) ||
            l2.equals("Holiday Caravans & Chalets", ignoreCase = true) ||
            l2.equals("House Swap Holidays", ignoreCase = true)
        ) {
            return travelAccommodationFields(effectiveCode)
        }
        if (l2.equals("Tours and Holidays", ignoreCase = true) ||
            l2.equals("Day Trips & Coach Tours", ignoreCase = true) ||
            l2.equals("Activity Holidays", ignoreCase = true)
        ) {
            return tourFields()
        }
        if (l2.equals("Jobs", ignoreCase = true)) {
            return jobFields(effectiveCode)
        }
        if (l2.equals("Services", ignoreCase = true) ||
            l2.equals("Pet Services", ignoreCase = true) ||
            l2.equals("Real Estate Agents", ignoreCase = true) ||
            l2.equals("Boat Chartering", ignoreCase = true) ||
            l3.equals("Electronics Repair / Service", ignoreCase = true)
        ) {
            return serviceFields(l3.ifBlank { l2 }, effectiveCode)
        }

        return when {
            l1.equals("Boats", ignoreCase = true) ->
                boatFields(l2)
            l1.equals("Community", ignoreCase = true) ->
                communityFields(l2)
            l1.equals("Property", ignoreCase = true) || resolvedCategory == ListingCategory.HOUSING ->
                propertyFields(l2, l3, l4, effectiveCode)
            l1.equals("Autos", ignoreCase = true) || resolvedCategory == ListingCategory.VEHICLES ->
                autoFields(l2, l3, effectiveCode)
            l1.equals("Electronics", ignoreCase = true) ->
                electronicsFields(l2, l3, effectiveCode)
            l1.equals("Home & Personal Items", ignoreCase = true) ->
                homeAndPersonalFields(l2, l3, effectiveCode)
            l1.equals("Leisure / Sports / Hobbies", ignoreCase = true) ->
                leisureFields(l2, l3, effectiveCode)
            l1.equals("Business to Business", ignoreCase = true) ->
                b2bFields(l2)
            l1.equals("Pets", ignoreCase = true) ->
                petFields(l2, l3)
            l1.equals("Everything Else", ignoreCase = true) || resolvedCategory == ListingCategory.COMMUNITY ->
                everythingElseFields(l2, resolvedCategory)
            else -> listOf(
                CustomFieldDef("condition", "Condition", listOf("New", "Like New", "Good", "Fair")),
                CustomFieldDef("brand", "Brand / Maker", placeholder = "e.g. Fender, IKEA, Handmade"),
                CustomFieldDef("delivery", "Fulfillment", listOf("Local Pickup", "Local Delivery", "Both"))
            )
        }
    }

    fun fieldLabelFor(
        key: String,
        selection: CategorySelection,
        listingCategory: ListingCategory,
        countryCode: String? = null
    ): String {
        val fields = fieldsFor(selection, countryCode, listingCategory)
        fields.firstOrNull { it.key.equals(key, ignoreCase = true) }?.let { return it.label }
        listingCategory.customFields.firstOrNull { it.key.equals(key, ignoreCase = true) }?.let { return it.label }
        return when (key.lowercase(Locale.US)) {
            "jobtype" -> "Job Type"
            "workmode" -> "Work Mode"
            "salaryperiod" -> "Pay Period"
            "energyclass" -> MarketplaceRegions.energyCertificateLabel(countryCode) ?: "Energy Rating"
            "area" -> "Floor Area (${MarketplaceRegions.areaUnitLabel(countryCode)})"
            "landsize" -> "Land Area (${MarketplaceRegions.landAreaUnitLabel(countryCode)})"
            "mileage" -> "Mileage (${MarketplaceRegions.distanceUnitLabel(countryCode)})"
            "lotstatus" -> "Lot Status"
            "hdbtype" -> "Flat / Property Type"
            "tuvstatus" -> "TÜV / HU"
            "motstatus" -> "MOT Status"
            "coeleft" -> "COE Remaining"
            "titlestatus" -> "Title Status"
            "regostatus" -> "Rego Status"
            "puspakomstatus" -> "Puspakom / Ownership"
            else -> key
                .replace('_', ' ')
                .replace(Regex("([a-z])([A-Z])"), "$1 $2")
                .split(' ')
                .filter { it.isNotBlank() }
                .joinToString(" ") { word ->
                    word.replaceFirstChar { ch ->
                        if (ch.isLowerCase()) ch.titlecase(Locale.US) else ch.toString()
                    }
                }
        }
    }

    private fun propertyFields(
        l2: String,
        l3: String,
        l4: String,
        code: String
    ): List<CustomFieldDef> {
        val areaUnit = MarketplaceRegions.areaUnitLabel(code)
        val landUnit = MarketplaceRegions.landAreaUnitLabel(code)
        val isRent = l2.contains("Rent", ignoreCase = true) || l3.equals("Rooms", ignoreCase = true)
        val isSale = l2.contains("Sale", ignoreCase = true) || l2.equals("New Projects", ignoreCase = true)

        if (l3.equals("Land", ignoreCase = true)) {
            val base = mutableListOf(
                CustomFieldDef(
                    key = "landSize",
                    label = "Land Size ($landUnit)",
                    placeholder = when (landUnit) {
                        "sq ft" -> "e.g. 5,400 sq ft"
                        "acres" -> "e.g. 0.5 acres"
                        else -> "e.g. 650 m²"
                    }
                ),
                CustomFieldDef("zoning", "Zoning / Category", listOf("Residential", "Commercial", "Agricultural", "Industrial"))
            )
            when (code) {
                "MY" -> {
                    base += CustomFieldDef("tenure", "Tenure", listOf("Freehold", "Leasehold"))
                    base += CustomFieldDef("lotStatus", "Lot Status", listOf("Bumi Lot", "Non-Bumi Lot", "Malay Reserve"))
                    base += CustomFieldDef("titleType", "Title Status", listOf("Individual Title", "Master Title", "Converted"))
                }
                "SG" -> {
                    base += CustomFieldDef("tenure", "Tenure", listOf("Freehold", "999-Year", "99-Year"))
                }
                "IN" -> {
                    base += CustomFieldDef("tenure", "Ownership", listOf("Freehold", "Leasehold", "Co-op / GPA"))
                    base += CustomFieldDef("facing", "Plot Facing", listOf("East", "North", "North-East", "West", "South"))
                    base += CustomFieldDef("approvals", "Approvals", listOf("RERA Approved", "DTCP / Local Authority", "Agricultural Patta"))
                }
                "GB", "IE", "AU" -> {
                    base += CustomFieldDef("tenure", "Tenure", listOf("Freehold", "Leasehold"))
                    base += CustomFieldDef("planning", "Planning Status", listOf("Planning Granted", "Outline Permission", "Subject to Approval"))
                }
                else -> {
                    base += CustomFieldDef("utilities", "Utilities / Access", listOf("Water & Power", "Road Access Only", "Off-Grid / Rural"))
                }
            }
            return base
        }

        if (l3.equals("Rooms", ignoreCase = true)) {
            val base = mutableListOf(
                CustomFieldDef("area", "Room Size ($areaUnit)", placeholder = if (areaUnit == "sq ft") "e.g. 160 sq ft" else "e.g. 16 m²"),
                CustomFieldDef(
                    key = "furnished",
                    label = "Furnishing",
                    options = if (code in DACH) {
                        listOf("Möbliert", "Teilmöbliert", "Unmöbliert")
                    } else {
                        listOf("Fully Furnished", "Partly Furnished", "Unfurnished")
                    }
                ),
                CustomFieldDef("leaseTerm", "Stay Duration", listOf("Month-to-Month", "3–6 Months", "12 Months", "Student Term"))
            )
            when (code) {
                "DE", "AT", "CH" -> {
                    base += CustomFieldDef("wgSize", "WG / Flatshare", listOf("2er WG", "3er WG", "4+ WG", "Single Studio"))
                    base += CustomFieldDef("anmeldung", "Anmeldung / Permit", listOf("Possible", "Short-Term Only"))
                    base += CustomFieldDef("billsIncluded", "Warmmiete / Nebenkosten", listOf("All-Inclusive", "+ Utilities"))
                }
                "IN" -> {
                    base += CustomFieldDef("sharingType", "Occupancy", listOf("Private Single", "Twin Sharing", "Triple Sharing"))
                    base += CustomFieldDef("meals", "Meals / Tiffin", listOf("All Meals Inc.", "Breakfast Only", "No Meals"))
                    base += CustomFieldDef("tenantPref", "Preference", listOf("Working Prof.", "Students", "Female Only", "Male Only", "Any"))
                }
                "MY", "SG" -> {
                    base += CustomFieldDef("utilities", "Utilities & Wi-Fi", listOf("Included", "Included (Excl. A/C)", "Shared"))
                    base += CustomFieldDef("cooking", "Cooking", listOf("Light Cooking", "Full Cooking", "No Cooking"))
                    base += CustomFieldDef("tenantPref", "Tenant Preference", listOf("Any", "Female", "Male", "Couple"))
                }
                else -> {
                    base += CustomFieldDef("bathroom", "Bathroom", listOf("En-Suite", "Shared Bath"))
                    base += CustomFieldDef("billsIncluded", "Bills / Utilities", listOf("All Bills Included", "Partly Included", "Excluded"))
                    base += CustomFieldDef("petsAllowed", "House Rules", listOf("Non-Smoking", "Pets OK", "Quiet / Prof."))
                }
            }
            base += CustomFieldDef("campusDistance", "To Campus", listOf("Walk (<10m)", "Bike / Bus (10–20m)", "Transit (20m+)"))
            base += CustomFieldDef("subletDates", "Sublet / Move-In Dates", placeholder = "e.g. May 15 – Aug 20")
            return base
        }

        if (l3.equals("Commercial Properties", ignoreCase = true)) {
            if (l4.equals("Parking & Garage Space", ignoreCase = true)) {
                return listOf(
                    CustomFieldDef("spaceType", "Space Type", listOf("Indoor Garage", "Underground Bay", "Covered Lot", "EV Charger Spot")),
                    CustomFieldDef("access", "Access", listOf("24/7 Keyfob", "Gated Security", "Daytime Only")),
                    CustomFieldDef(
                        key = "leaseTerm",
                        label = if (isSale) "Ownership" else "Rental Term",
                        options = if (isSale) listOf("Freehold", "Long Lease", "Strata Title") else listOf("Monthly", "6 Months", "1 Year+")
                    )
                )
            }
            val base = mutableListOf(
                CustomFieldDef("area", "Floor Area ($areaUnit)", placeholder = if (areaUnit == "sq ft") "e.g. 1,800 sq ft" else "e.g. 165 m²"),
                CustomFieldDef("fitOut", "Fit-Out", listOf("Bare / Shell", "Partly Fitted", "Fully Fitted")),
                CustomFieldDef("parking", "Parking Bays", listOf("1–2 Bays", "3–5 Bays", "Loading Bay", "Public Nearby"))
            )
            if (isSale) {
                base += CustomFieldDef("tenure", "Tenure", listOf("Freehold", "Leasehold"))
            } else {
                base += CustomFieldDef("leaseTerm", "Lease Term", listOf("1 Year", "2–3 Years", "5+ Years", "Flexible"))
            }
            MarketplaceRegions.energyCertificateLabel(code)?.let { certLabel ->
                base += CustomFieldDef("energyClass", certLabel, listOf("A–B", "C–D", "E–G"))
            }
            return base
        }

        // Residential Apartments / Houses / Apartment Directory / New Projects
        val fields = mutableListOf<CustomFieldDef>()
        fields += CustomFieldDef(
            key = "bedrooms",
            label = MarketplaceRegions.roomCountHint(code),
            options = when (code) {
                "IN" -> listOf("1 RK / Studio", "1 BHK", "2 BHK", "3 BHK", "4+ BHK")
                "DE", "AT", "CH" -> listOf("1–1.5 Zi.", "2–2.5 Zi.", "3–3.5 Zi.", "4+ Zi.")
                "SE", "NO", "DK" -> listOf("1 Rum", "2 Rum", "3 Rum", "4+ Rum")
                else -> listOf("Studio", "1 Bed", "2 Bed", "3 Bed", "4+ Bed")
            }
        )
        if (!l2.equals("Apartment Directory", ignoreCase = true)) {
            fields += CustomFieldDef("bathrooms", "Bathrooms", listOf("1", "2", "3", "4+"))
        }
        fields += CustomFieldDef(
            key = "area",
            label = when (code) {
                "DE", "AT", "CH" -> "Wohnfläche (m²)"
                "SE" -> "Boarea (m²)"
                else -> "Floor Area ($areaUnit)"
            },
            placeholder = if (areaUnit == "sq ft") "e.g. 1,150 sq ft" else "e.g. 82 m²"
        )

        if (!l2.equals("Apartment Directory", ignoreCase = true)) {
            fields += CustomFieldDef(
                key = "furnished",
                label = "Furnishing",
                options = if (code in DACH) {
                    listOf("Unmöbliert", "Einbauküche (EBK)", "Teilmöbliert", "Möbliert")
                } else {
                    listOf("Unfurnished", "Partly Furnished", "Fully Furnished")
                }
            )
        }

        when (code) {
            "DE", "AT" -> {
                fields += CustomFieldDef("energyClass", "Energieausweis", listOf("A+ / A", "B", "C", "D", "E–F", "G–H"))
                fields += CustomFieldDef("heatingType", "Heating", listOf("Wärmepumpe", "Fernwärme", "Gas", "Fußbodenheizung"))
                if (isRent) {
                    fields += CustomFieldDef("warmRent", "Warmmiete / Nebenkosten", placeholder = "e.g. +240 EUR NK")
                    fields += CustomFieldDef("deposit", "Kaution", listOf("2 Kaltmieten", "3 Kaltmieten", "No Deposit"))
                } else {
                    fields += CustomFieldDef("commission", "Provision", listOf("Provisionsfrei", "With Broker Fee"))
                    fields += CustomFieldDef("yearBuilt", "Baujahr", placeholder = "e.g. 2016")
                }
            }
            "CH" -> {
                fields += CustomFieldDef("energyClass", "GEAK Rating", listOf("A", "B", "C", "D", "E–G"))
                fields += CustomFieldDef("heatingType", "Heating", listOf("Wärmepumpe", "Fernwärme", "Gas / Öl"))
                if (isRent) {
                    fields += CustomFieldDef("nebenkosten", "Nebenkosten (CHF/mo)", placeholder = "e.g. CHF 220")
                } else {
                    fields += CustomFieldDef("tenure", "Ownership", listOf("Stockwerkeigentum", "Alleineigentum", "Baurecht"))
                }
            }
            "GB" -> {
                fields += CustomFieldDef("energyClass", "EPC Rating", listOf("A", "B", "C", "D", "E–G"))
                fields += CustomFieldDef("councilTax", "Council Tax Band", listOf("Band A–B", "Band C–D", "Band E–F", "Band G–H"))
                if (isSale) {
                    fields += CustomFieldDef("tenure", "Tenure", listOf("Freehold", "Leasehold", "Share of Freehold"))
                    fields += CustomFieldDef("chainStatus", "Chain", listOf("Chain-Free", "In Chain"))
                } else {
                    fields += CustomFieldDef("leaseTerm", "Tenancy Term", listOf("AST 6 Months", "AST 12 Months", "Long Let"))
                    fields += CustomFieldDef("petsAllowed", "Pets", listOf("Pets Considered", "No Pets"))
                }
            }
            "IE" -> {
                fields += CustomFieldDef("energyClass", "BER Rating", listOf("A1–A3", "B1–B3", "C1–C3", "D1–G"))
                fields += if (isSale) {
                    CustomFieldDef("tenure", "Tenure", listOf("Freehold", "Leasehold"))
                } else {
                    CustomFieldDef("leaseTerm", "Lease Term", listOf("1 Year+", "6 Months", "Academic Year"))
                }
            }
            "FR" -> {
                fields += CustomFieldDef("energyClass", "DPE Rating", listOf("A", "B", "C", "D", "E", "F–G"))
                fields += CustomFieldDef("gesClass", "GES Emission", listOf("A–B", "C–D", "E–G"))
                if (isRent) {
                    fields += CustomFieldDef("leaseTerm", "Bail / Charges", listOf("Charges Comprises", "Hors Charges", "Bail Mobilité"))
                }
            }
            "NL", "BE" -> {
                fields += CustomFieldDef("energyClass", if (code == "NL") "Energielabel" else "EPC / PEB", listOf("A++++–A", "B", "C", "D", "E–G"))
                fields += CustomFieldDef("outdoor", "Outdoor", listOf("Balcony / Terrace", "Garden", "None"))
                if (isRent) {
                    fields += CustomFieldDef("serviceCosts", "Service Costs (€/mo)", placeholder = "e.g. €95/mo")
                }
            }
            "ES", "PT" -> {
                fields += CustomFieldDef("energyClass", if (code == "ES") "Certificado Energético" else "CEE Rating", listOf("A", "B", "C", "D", "E–G"))
                fields += CustomFieldDef("climate", "A/C & Lift", listOf("A/C + Lift", "Lift Only", "A/C Only", "Walk-Up"))
            }
            "IT" -> {
                fields += CustomFieldDef("energyClass", "APE Class", listOf("A4–A1", "B", "C", "D", "E–G"))
                fields += CustomFieldDef("heating", "Heating", listOf("Autonomo", "Centralizzato"))
                if (isRent) {
                    fields += CustomFieldDef("leaseTerm", "Contratto", listOf("4+4 Libero", "3+2 Concordato", "Transitorio"))
                }
            }
            "PL" -> {
                fields += CustomFieldDef("energyClass", "EPC Class", listOf("A+–A", "B", "C", "D–G"))
                fields += CustomFieldDef("czynsz", "Czynsz Fee (PLN/mo)", placeholder = "e.g. 650 zł")
                if (isSale) {
                    fields += CustomFieldDef("marketType", "Market", listOf("Rynek Pierwotny (New)", "Rynek Wtórny (Resale)"))
                }
            }
            "SE", "NO", "DK", "FI" -> {
                fields += CustomFieldDef(
                    key = "housingForm",
                    label = "Housing Form",
                    options = when (code) {
                        "SE" -> listOf("Bostadsrätt", "Äganderätt / Villa", "Hyresrätt")
                        "NO" -> listOf("Selveier", "Borettslag", "Leie")
                        "DK" -> listOf("Ejerbolig", "Andelsbolig", "Lejebolig")
                        else -> listOf("Omistus (Asunto-oy)", "Vuokra", "Asumisoikeus")
                    }
                )
                fields += CustomFieldDef(
                    key = "monthlyFee",
                    label = when (code) {
                        "SE" -> "Avgift (kr/mo)"
                        "NO" -> "Felleskostnad (kr/mo)"
                        "DK" -> "Ejerudgift (kr/mo)"
                        else -> "Hoitovastike (€/mo)"
                    },
                    placeholder = "e.g. 3,800"
                )
                fields += CustomFieldDef("energyClass", "Energy Class", listOf("A–B", "C", "D–G"))
            }
            "US" -> {
                fields += CustomFieldDef("hvac", "HVAC / Cooling", listOf("Central A/C", "Heat Pump", "Window / Radiant"))
                fields += CustomFieldDef("parking", "Garage / Parking", listOf("2+ Car Garage", "1 Car Garage", "Dedicated Spot", "Street"))
                if (isSale) {
                    fields += CustomFieldDef("hoaFee", "HOA Fee (USD/mo)", placeholder = "e.g. $250/mo")
                    if (l3.equals("Houses", ignoreCase = true)) {
                        fields += CustomFieldDef("landSize", "Lot Size (acres/sq ft)", placeholder = "e.g. 0.25 acres")
                    }
                } else {
                    fields += CustomFieldDef("leaseTerm", "Lease Term", listOf("12 Months", "6 Months", "Month-to-Month"))
                    fields += CustomFieldDef("petsAllowed", "Pets", listOf("Cats & Dogs OK", "Cats Only", "No Pets"))
                }
            }
            "CA" -> {
                fields += CustomFieldDef("parking", "Parking / Garage", listOf("Garage", "Underground", "Driveway", "Street"))
                if (isSale) {
                    fields += CustomFieldDef("hoaFee", "Strata / Condo Fee (CA$/mo)", placeholder = "e.g. CA$420")
                    fields += CustomFieldDef("basement", "Basement", listOf("Finished", "Unfinished", "Walk-Out", "None"))
                } else {
                    fields += CustomFieldDef("leaseTerm", "Lease Term", listOf("1 Year", "6 Months", "Month-to-Month"))
                    fields += CustomFieldDef("utilitiesInc", "Utilities", listOf("All Included", "Heat/Water Inc.", "Excluded"))
                }
            }
            "AU" -> {
                fields += CustomFieldDef("carSpaces", "Car Spaces", listOf("1 Space", "2 Spaces", "3+ Spaces", "None"))
                if (isSale) {
                    fields += CustomFieldDef("strataFee", "Strata / Body Corp (A$/qtr)", placeholder = "e.g. A$950/qtr")
                    if (l3.equals("Houses", ignoreCase = true)) {
                        fields += CustomFieldDef("landSize", "Land Size (m²)", placeholder = "e.g. 580 m²")
                    }
                } else {
                    fields += CustomFieldDef("leaseTerm", "Lease Term", listOf("12 Months", "6 Months", "Flexible"))
                    fields += CustomFieldDef("petsAllowed", "Pets", listOf("Pets Considered", "No Pets"))
                }
            }
            "MY" -> {
                fields += CustomFieldDef("parking", "Parking Bays", listOf("1 Bay", "2 Bays", "3+ Bays", "Porch"))
                if (isSale) {
                    fields += CustomFieldDef("tenure", "Tenure", listOf("Freehold", "Leasehold"))
                    fields += CustomFieldDef("lotStatus", "Lot Status", listOf("Bumi Lot", "Non-Bumi Lot", "Malay Reserve"))
                } else {
                    fields += CustomFieldDef("leaseTerm", "Tenancy Term", listOf("1 Year", "2+ Years", "Short-Term"))
                }
                if (l3.equals("Houses", ignoreCase = true)) {
                    fields += CustomFieldDef("landSize", "Land Area (sq ft)", placeholder = "e.g. 22x75 / 1,650 sq ft")
                }
            }
            "SG" -> {
                fields += CustomFieldDef("hdbType", "Flat / Condo Size", listOf("3-Room HDB", "4-Room HDB", "5-Room / Exec", "Private Condo", "Landed"))
                fields += CustomFieldDef("districtRegion", "Region", listOf("CCR (Central)", "RCR (City Fringe)", "OCR (Suburban)"))
                fields += CustomFieldDef("mrtWalk", "MRT Access", listOf("< 5 min walk", "5–10 min walk", "Feeder Bus"))
                if (isSale) {
                    fields += CustomFieldDef("tenure", "Lease Tenure", listOf("99-Year", "999-Year", "Freehold"))
                } else {
                    fields += CustomFieldDef("leaseTerm", "Lease Term", listOf("1 Year", "2 Years", "Short-Term"))
                }
            }
            "IN" -> {
                fields += CustomFieldDef("possession", "Possession", listOf("Ready to Move", "Under Construction"))
                fields += CustomFieldDef("facing", "Facing (Vastu)", listOf("East", "North", "North-East", "West", "South"))
                fields += CustomFieldDef("parking", "Parking", listOf("Covered Car", "Open Car", "Two-Wheeler Only"))
                if (isSale) {
                    fields += CustomFieldDef("reraId", "RERA / Approval ID", placeholder = "e.g. PRM/KA/RERA/...")
                } else {
                    fields += CustomFieldDef("tenantPref", "Preferred Tenant", listOf("Family", "Bachelors / Students", "Company Lease", "Any"))
                }
            }
        }
        return fields
    }

    private fun travelAccommodationFields(code: String): List<CustomFieldDef> {
        val areaUnit = MarketplaceRegions.areaUnitLabel(code)
        return listOf(
            CustomFieldDef("propertyType", "Stay Type", listOf("Homestay / Villa", "Entire Apartment", "Cabin / Chalet", "Private Suite")),
            CustomFieldDef("guests", "Max Guests", listOf("1–2 Guests", "3–4 Guests", "5–8 Guests", "8+ Group")),
            CustomFieldDef("stayRate", "Booking Unit", listOf("Per Night", "Weekend Package", "Weekly Stay")),
            CustomFieldDef("area", "Approx. Size ($areaUnit)", placeholder = if (areaUnit == "sq ft") "e.g. 900 sq ft" else "e.g. 85 m²"),
            CustomFieldDef("amenities", "Amenities", listOf("Wi-Fi & Kitchen", "Pool / Garden", "Parking Inc.", "Pet-Friendly"))
        )
    }

    private fun tourFields(): List<CustomFieldDef> = listOf(
        CustomFieldDef("duration", "Duration", listOf("Day Trip", "2–3 Days", "4–7 Days", "Custom Group")),
        CustomFieldDef("included", "Package Scope", listOf("Hotel + Transport", "Guided Tour Only", "Full All-In Package")),
        CustomFieldDef("destination", "Destination", placeholder = "e.g. Langkawi, Alps, Amalfi Coast")
    )

    private fun autoFields(l2: String, l3: String, code: String): List<CustomFieldDef> {
        val distUnit = MarketplaceRegions.distanceUnitLabel(code)
        if (l2.equals("Number Plates", ignoreCase = true)) {
            return listOf(
                CustomFieldDef("plateStyle", "Plate Type", listOf("Single / Two-Digit", "Custom Name / Word", "Vintage / Dateless", "Standard State")),
                CustomFieldDef("transferReady", "Transfer Status", listOf("Retention Cert Ready", "Vehicle-Attached", "DMV / JPJ Ready")),
                CustomFieldDef("plateRegion", "Issuing State / Prefix", placeholder = "e.g. CA, B, V, 24-Plate")
            )
        }
        if (l2.equals("Car Accessories & Parts", ignoreCase = true)) {
            if (l3.equals("Tyres & Wheels", ignoreCase = true)) {
                val seasonOpts = if (code in DACH || code in NORDICS || code in setOf("CA", "PL")) {
                    listOf("Winter / Studded", "Summer", "All-Season")
                } else {
                    listOf("All-Season / Highway", "Performance Summer", "All-Terrain 4x4")
                }
                return listOf(
                    CustomFieldDef("tyreSize", "Tyre / Rim Size", placeholder = "e.g. 225/45 R17"),
                    CustomFieldDef("setCount", "Quantity", listOf("Set of 4", "Pair (2)", "Single / Spare")),
                    CustomFieldDef("seasonType", "Season / Tread", seasonOpts),
                    CustomFieldDef("treadDepth", "Tread Remaining", listOf("New (100%)", "80%+", "50–75%", "< 50%"))
                )
            }
            return listOf(
                CustomFieldDef("compatibleMake", "Fits Make / Model", placeholder = "e.g. VW Golf Mk7, Perodua Myvi"),
                CustomFieldDef("partOrigin", "Part Origin", listOf("OEM Genuine", "Aftermarket", "Halfcut / Salvage")),
                CustomFieldDef("delivery", "Fulfillment", listOf("Local Pickup", "Local Delivery", "Both"))
            )
        }
        if (l2.equals("Motorcycle Accessories & Parts", ignoreCase = true) ||
            l2.equals("Other Accessories & Parts", ignoreCase = true)
        ) {
            return listOf(
                CustomFieldDef("compatibleBike", "Compatible Bike / Fit", placeholder = "e.g. Yamaha Y15ZR, Universal"),
                CustomFieldDef("gearSize", "Size", listOf("XS / S", "M", "L", "XL / 2XL", "Universal")),
                CustomFieldDef("safetyCert", "Certification", listOf("ECE 22.06", "DOT / Snell", "CE Armor", "Standard"))
            )
        }
        if (l3.equals("Boats & Marine", ignoreCase = true)) {
            return listOf(
                CustomFieldDef("year", "Model Year", placeholder = "e.g. 2020"),
                CustomFieldDef("hullLength", "Hull Length", placeholder = "e.g. 21 ft / 6.4 m"),
                CustomFieldDef("engineHours", "Engine Hours", placeholder = "e.g. 240 hrs"),
                CustomFieldDef("trailerIncluded", "Trailer / Berth", listOf("Trailer Included", "Marina Berth Opt.", "Boat Only"))
            )
        }

        val isMoto = l2.equals("Motorcycles", ignoreCase = true)
        val isRv = l2.equals("Caravans, Campers & RVs", ignoreCase = true)
        val makePlaceholder = when (code) {
            "DE", "AT", "CH" -> if (isMoto) "e.g. BMW R1250GS, Vespa" else "e.g. VW Golf 8, BMW 320d"
            "GB", "IE" -> if (isMoto) "e.g. Triumph Street, Yamaha" else "e.g. Ford Fiesta, VW Polo"
            "MY" -> if (isMoto) "e.g. Yamaha Y15ZR, Honda RS150" else "e.g. Perodua Myvi, Honda City"
            "SG" -> if (isMoto) "e.g. Yamaha NMAX, Honda CB400" else "e.g. Toyota Corolla Altis, BYD Atto 3"
            "IN" -> if (isMoto) "e.g. Royal Enfield Classic 350, Activa" else "e.g. Maruti Swift, Hyundai Creta"
            "SE", "NO", "DK", "FI" -> "e.g. Volvo XC60, VW ID.4, Tesla Model Y"
            "AU" -> "e.g. Toyota Hilux, Mazda CX-5"
            else -> if (isMoto) "e.g. Honda Rebel 500, Kawasaki" else "e.g. Toyota Camry, Honda CR-V"
        }

        val fields = mutableListOf(
            CustomFieldDef("brand", "Make & Model", placeholder = makePlaceholder),
            CustomFieldDef("year", "Year", placeholder = "e.g. 2021"),
            CustomFieldDef(
                key = "mileage",
                label = "Mileage ($distUnit)",
                placeholder = if (distUnit == "mi") "e.g. 28,400 mi" else "e.g. 42,000 km"
            ),
            CustomFieldDef(
                key = "fuelType",
                label = "Fuel / Power",
                options = if (isMoto) {
                    listOf("Petrol", "Electric", "Moped / 2-Stroke")
                } else {
                    listOf("Petrol / Gas", "Diesel", "Hybrid / PHEV", "Electric (EV)")
                }
            )
        )
        if (isMoto) {
            fields += CustomFieldDef("engineCc", "Engine CC", listOf("≤ 150cc", "151–250cc", "251–650cc", "650cc+", "Electric"))
        } else if (isRv) {
            fields += CustomFieldDef("berths", "Sleeping Berths", listOf("2 Berth", "3–4 Berth", "5+ Berth"))
            fields += CustomFieldDef("transmission", "Type / Gearbox", listOf("Motorhome Auto", "Motorhome Manual", "Towable Caravan"))
        } else {
            fields += CustomFieldDef("transmission", "Transmission", listOf("Automatic", "Manual", "Single-Speed EV"))
        }

        when (code) {
            "DE", "AT" -> {
                fields += CustomFieldDef("tuvStatus", "TÜV / HU", listOf("Fresh (24 mo)", "Valid > 12 mo", "Due Soon", "Expired"))
                fields += CustomFieldDef("euroEmission", "Emissions Class", listOf("Euro 6 / EV", "Euro 5", "Euro 4 (Green)", "Oldtimer (H)"))
            }
            "CH" -> {
                fields += CustomFieldDef("mfkStatus", "MFK Inspection", listOf("Fresh MFK", "Valid MFK", "Needs MFK"))
            }
            "GB" -> {
                fields += CustomFieldDef("motStatus", "MOT Status", listOf("12 Months MOT", "6+ Months MOT", "Short / Needs MOT"))
                fields += CustomFieldDef("ulezCompliant", "ULEZ / CAZ", listOf("ULEZ Compliant", "EV / Zero Tax", "Non-ULEZ"))
            }
            "IE" -> {
                fields += CustomFieldDef("nctStatus", "NCT Status", listOf("Valid > 1 yr", "< 1 yr", "NCT Due"))
            }
            "FR" -> {
                fields += CustomFieldDef("critAir", "Crit'Air", listOf("Crit'Air 0 (EV)", "Crit'Air 1", "Crit'Air 2", "Crit'Air 3+"))
                fields += CustomFieldDef("inspectionStatus", "Contrôle Technique", listOf("CT < 6 Months", "CT Needed"))
            }
            "NL" -> {
                fields += CustomFieldDef("inspectionStatus", "APK Inspection", listOf("Fresh APK", "Valid APK", "Needs APK"))
                fields += CustomFieldDef("napVerified", "NAP Mileage", listOf("NAP Verified", "Standard Logbook"))
                fields += CustomFieldDef("euroEmission", "Euro Norm", listOf("Zero Emission", "Euro 6", "Euro 5"))
            }
            "BE" -> {
                fields += CustomFieldDef("inspectionStatus", "Car-Pass & Keuring", listOf("Car-Pass + Keuring Ready", "Needs Keuring"))
                fields += CustomFieldDef("euroEmission", "LEZ Euro Norm", listOf("Zero Emission", "Euro 6", "Euro 5"))
            }
            "ES" -> {
                fields += CustomFieldDef("inspectionStatus", "ITV Status", listOf("ITV En Vigor", "Due Soon", "Expired"))
                fields += CustomFieldDef("dgtBadge", "Etiqueta DGT", listOf("CERO (EV)", "ECO (Hybrid)", "Etiqueta C", "Etiqueta B"))
            }
            "IT" -> {
                fields += CustomFieldDef("inspectionStatus", "Revisione", listOf("Valida / Recente", "Da Fare"))
                fields += CustomFieldDef("euroEmission", "Classe Ambientale", listOf("EV / Zero", "Euro 6", "Euro 5", "Euro 4"))
                fields += CustomFieldDef("neopatentati", "Neopatentati", listOf("OK Neopatentati", "Standard"))
            }
            "PT" -> {
                fields += CustomFieldDef("inspectionStatus", "Inspeção (IPO)", listOf("IPO Válida", "Próxima / Expirada"))
                fields += CustomFieldDef("euroEmission", "Emission Class", listOf("Zero / EV", "Euro 6", "Euro 5"))
            }
            "PL" -> {
                fields += CustomFieldDef("inspectionStatus", "Przegląd & OC", listOf("Aktualny PT + OC", "Wkrótce / Brak"))
                fields += CustomFieldDef("historyReport", "Stan / History", listOf("Bezwypadkowy (Accident-Free)", "Salon Polska", "Imported"))
            }
            "SE", "NO", "FI", "DK" -> {
                fields += CustomFieldDef(
                    key = "inspectionStatus",
                    label = MarketplaceRegions.vehicleInspectionLabel(code),
                    options = listOf("Approved / Recent", "Due Soon")
                )
                fields += CustomFieldDef("winterTyres", "Tyres & Drive", listOf("Winter + Summer Sets", "Studded Winter Inc.", "AWD / 4WD"))
            }
            "US", "CA" -> {
                fields += CustomFieldDef("titleStatus", "Title Status", listOf("Clean Title", "Rebuilt", "Lien Payoff", "Salvage"))
                fields += CustomFieldDef("drivetrain", "Drivetrain", listOf("AWD / 4WD", "FWD", "RWD"))
            }
            "AU" -> {
                fields += CustomFieldDef("regoStatus", "Rego Status", listOf("6+ Months Rego", "1–6 Months Rego", "Unregistered"))
                fields += CustomFieldDef("roadworthy", "RWC / Pink Slip", listOf("Included", "Sold As-Is"))
            }
            "MY" -> {
                fields += CustomFieldDef("puspakomStatus", "Puspakom / Origin", listOf("Direct Owner", "B5 Puspakom Ready", "Recond Unreg"))
                if (!isMoto) {
                    fields += CustomFieldDef("engineCc", "Engine CC", placeholder = "e.g. 1500 cc")
                }
            }
            "SG" -> {
                fields += CustomFieldDef("coeLeft", "COE Remaining", placeholder = "e.g. 6 yrs 4 mo (2032)")
                fields += CustomFieldDef("vehicleScheme", "Scheme", listOf("PARF Car", "COE Car", "OPC / Off-Peak"))
                fields += CustomFieldDef("owners", "Transfer Count", listOf("1 Owner", "2 Owners", "3+ Owners"))
            }
            "IN" -> {
                fields += CustomFieldDef("ownerSerial", "Ownership", listOf("1st Owner", "2nd Owner", "3rd+ Owner"))
                fields += CustomFieldDef("rtoCity", "RTO / Registration", placeholder = "e.g. KA-01 Bengaluru, MH-02")
                fields += CustomFieldDef("insurance", "Insurance", listOf("Comprehensive Valid", "Third-Party", "Expired"))
            }
        }
        return fields
    }

    private fun electronicsFields(l2: String, l3: String, code: String): List<CustomFieldDef> {
        return when {
            l2.equals("Mobile Phones & Gadgets", ignoreCase = true) -> listOf(
                CustomFieldDef("brand", "Brand & Model", placeholder = "e.g. iPhone 15 Pro, Galaxy S24"),
                CustomFieldDef("storage", "Storage", listOf("64GB", "128GB", "256GB", "512GB", "1TB+")),
                CustomFieldDef("networkLock", "Carrier / Lock", listOf("Unlocked", "Dual SIM / eSIM", "Wi-Fi Only", "Carrier Locked")),
                CustomFieldDef("batteryHealth", "Battery Health", listOf("95–100%", "85–94%", "80–84%", "< 80%")),
                CustomFieldDef("delivery", "Fulfillment", listOf("Local Pickup", "Local Delivery", "Both"))
            )
            l2.equals("Computers & Accessories", ignoreCase = true) -> {
                val kbOptions = when {
                    code in DACH -> listOf("QWERTZ (DE/CH)", "QWERTY (US/Intl)")
                    code in setOf("FR", "BE") -> listOf("AZERTY", "QWERTY")
                    code in NORDICS -> listOf("Nordic ISO", "US ANSI")
                    code in setOf("GB", "IE") -> listOf("UK ISO", "US ANSI")
                    else -> listOf("US QWERTY", "UK ISO", "Localized")
                }
                listOf(
                    CustomFieldDef("brand", "Brand / Spec", placeholder = "e.g. MacBook Air M3, ThinkPad T14"),
                    CustomFieldDef("ram", "Memory (RAM)", listOf("8GB", "16GB", "32GB", "64GB+")),
                    CustomFieldDef("storage", "SSD / Storage", listOf("256GB", "512GB", "1TB", "2TB+")),
                    CustomFieldDef("keyboardLayout", "Keyboard Layout", kbOptions),
                    CustomFieldDef("delivery", "Fulfillment", listOf("Local Pickup", "Local Delivery", "Both"))
                )
            }
            l2.equals("TV / Audio / Video", ignoreCase = true) -> listOf(
                CustomFieldDef("brand", "Brand", placeholder = "e.g. LG OLED, Sonos, Denon"),
                CustomFieldDef("screenSize", "Size / Type", listOf("43\" or Smaller", "50–55\"", "65\"", "75\"+", "Audio Only")),
                CustomFieldDef("resolution", "Spec / Output", listOf("4K OLED / QLED", "Full HD", "Hi-Fi / Atmos")),
                CustomFieldDef("delivery", "Fulfillment", listOf("Local Pickup", "Local Delivery", "Both"))
            )
            l2.equals("Cameras & Photography", ignoreCase = true) -> listOf(
                CustomFieldDef("brand", "Brand & Model", placeholder = "e.g. Sony A7 IV, Fujifilm X-T5"),
                CustomFieldDef("mount", "Lens Mount", listOf("Sony E", "Canon RF/EF", "Nikon Z/F", "Fuji X", "Micro 4/3")),
                CustomFieldDef("shutterCount", "Shutter Count", placeholder = "e.g. 6,400 actuations"),
                CustomFieldDef("delivery", "Fulfillment", listOf("Local Pickup", "Local Delivery", "Both"))
            )
            l2.equals("Games & Consoles", ignoreCase = true) -> listOf(
                CustomFieldDef("platform", "Platform", listOf("PS5 / PS4", "Nintendo Switch", "Xbox Series", "PC / Handheld")),
                CustomFieldDef("edition", "Format / Box", listOf("Boxed w/ Accessories", "Disc / Cartridge", "Digital / Console Only")),
                CustomFieldDef("delivery", "Fulfillment", listOf("Local Pickup", "Local Delivery", "Both"))
            )
            l2.equals("Smart Home & Security", ignoreCase = true) -> listOf(
                CustomFieldDef("brand", "Brand", placeholder = "e.g. Ubiquiti, Aqara, Ring, Hue"),
                CustomFieldDef("ecosystem", "Ecosystem", listOf("Apple HomeKit", "Google Home", "Alexa", "Matter / Zigbee")),
                CustomFieldDef("delivery", "Fulfillment", listOf("Local Pickup", "Local Delivery", "Both"))
            )
            else -> listOf(
                CustomFieldDef("brand", "Brand", placeholder = "e.g. Anker, Apple, Sony"),
                CustomFieldDef("connector", "Interface", listOf("USB-C", "MagSafe / Qi2", "Lightning", "Bluetooth")),
                CustomFieldDef("delivery", "Fulfillment", listOf("Local Pickup", "Local Delivery", "Both"))
            )
        }
    }

    private fun homeAndPersonalFields(l2: String, l3: String, code: String): List<CustomFieldDef> {
        val isShoe = l3.contains("Shoe", ignoreCase = true)
        val isApparel = l3.contains("Apparel", ignoreCase = true) || l2.equals("Unisex Collection", ignoreCase = true)
        val isFashionAccessory = l3.contains("Bags", ignoreCase = true) ||
            l3.contains("Watches", ignoreCase = true) ||
            l3.contains("Health", ignoreCase = true) ||
            l3.contains("Wedding", ignoreCase = true)
        val isBaby = l2.equals("Baby, Kids & Maternity", ignoreCase = true)
        val isAppliance = l2.equals("Home Appliances & Kitchen", ignoreCase = true)

        return when {
            isShoe -> {
                val sizeLabel = when (code) {
                    "GB", "IE" -> "Shoe Size (UK)"
                    "US", "CA", "AU" -> "Shoe Size (US / AU)"
                    else -> "Shoe Size (EU)"
                }
                listOf(
                    CustomFieldDef("brand", "Brand", placeholder = "e.g. Nike, New Balance, Birkenstock"),
                    CustomFieldDef("size", sizeLabel, placeholder = when (code) {
                        "GB", "IE" -> "e.g. UK 8.5"
                        "US", "CA", "AU" -> "e.g. US 10"
                        else -> "e.g. EU 42"
                    }),
                    CustomFieldDef("authenticity", "Box / Receipt", listOf("Original Box Inc.", "Receipt Included", "Shoes Only")),
                    CustomFieldDef("delivery", "Fulfillment", listOf("Local Pickup", "Local Delivery", "Both"))
                )
            }
            isApparel -> listOf(
                CustomFieldDef("brand", "Brand", placeholder = "e.g. Uniqlo, Zara, Patagonia"),
                CustomFieldDef("size", "Apparel Size", listOf("XS / EU 34", "S / EU 36", "M / EU 38–40", "L / EU 42", "XL+")),
                CustomFieldDef("material", "Fabric / Material", listOf("100% Cotton", "Linen / Wool", "Denim", "Leather / Silk")),
                CustomFieldDef("delivery", "Fulfillment", listOf("Local Pickup", "Local Delivery", "Both"))
            )
            isFashionAccessory -> listOf(
                CustomFieldDef("brand", "Brand / Designer", placeholder = "e.g. Coach, Seiko, Dyson"),
                CustomFieldDef("authenticity", "Packaging / Proof", listOf("Box & Receipt", "Dust Bag / Tags", "No Packaging")),
                CustomFieldDef("delivery", "Fulfillment", listOf("Local Pickup", "Local Delivery", "Both"))
            )
            isBaby -> listOf(
                CustomFieldDef("brand", "Brand", placeholder = "e.g. Bugaboo, Stokke, Cybex"),
                CustomFieldDef("ageGroup", "Age Stage", listOf("0–6 Months", "6–24 Months", "2–5 Years", "6+ Years", "Maternity")),
                CustomFieldDef(
                    key = "safetyCert",
                    label = "Safety Standard",
                    options = when (code) {
                        "US", "CA" -> listOf("ASTM / JPMA", "CPSC Compliant", "Isofix / LATCH")
                        "MY", "SG" -> listOf("SIRIM / Safety Mark", "ECE R129 / Isofix", "Standard")
                        else -> listOf("CE / ECE R129", "Isofix Ready", "TÜV / GS Tested")
                    }
                ),
                CustomFieldDef("delivery", "Fulfillment", listOf("Local Pickup", "Local Delivery", "Both"))
            )
            isAppliance -> listOf(
                CustomFieldDef("brand", "Brand & Model", placeholder = "e.g. Bosch, Panasonic, KitchenAid"),
                CustomFieldDef(
                    key = "voltagePlug",
                    label = "Plug / Voltage",
                    options = when (code) {
                        "US", "CA" -> listOf("120V Type A/B", "240V Dryer/Range", "USB / Battery")
                        "GB", "IE", "MY", "SG" -> listOf("230V UK 3-Pin", "Hardwired", "Dual Voltage")
                        "AU" -> listOf("240V AU/NZ Plug", "Hardwired", "Battery")
                        else -> listOf("230V EU Schuko", "400V 3-Phase", "Battery")
                    }
                ),
                CustomFieldDef("energyRating", "Energy Efficiency", listOf("A+++ / 5-Tick", "4-Star / Inverter", "Standard")),
                CustomFieldDef("delivery", "Fulfillment", listOf("Local Pickup", "Local Delivery", "Both"))
            )
            else -> listOf(
                CustomFieldDef("brand", "Brand / Maker", placeholder = "e.g. IKEA, BoConcept, Solid Oak"),
                CustomFieldDef("material", "Material", listOf("Solid Wood", "Engineered Wood", "Metal / Glass", "Fabric / Leather")),
                CustomFieldDef("dimensions", "Dimensions (L × W × H)", placeholder = "e.g. 160 × 80 × 75 cm"),
                CustomFieldDef("delivery", "Fulfillment", listOf("Local Pickup", "Local Delivery", "Both"))
            )
        }
    }

    private fun leisureFields(l2: String, l3: String, code: String): List<CustomFieldDef> {
        return when {
            l3.equals("Cycling", ignoreCase = true) -> listOf(
                CustomFieldDef("bikeType", "Bike Type", listOf("Road / Gravel", "Mountain (MTB)", "E-Bike / Pedelec", "City / Folding", "Kids")),
                CustomFieldDef("brand", "Brand & Model", placeholder = "e.g. Canyon, Trek, Brompton"),
                CustomFieldDef("frameSize", "Frame Size", listOf("XS / S", "M (54cm)", "L (56–58cm)", "XL / 29er")),
                CustomFieldDef("delivery", "Fulfillment", listOf("Local Pickup", "Local Delivery", "Both"))
            )
            l2.equals("Textbooks", ignoreCase = true) -> listOf(
                CustomFieldDef(
                    key = "curriculum",
                    label = "Curriculum / Level",
                    options = when (code) {
                        "IN" -> listOf("CBSE / NCERT", "ICSE / ISC", "JEE / NEET / UPSC", "University")
                        "GB", "IE" -> listOf("GCSE / Junior", "A-Level / Leaving Cert", "University")
                        "DE", "AT", "CH" -> listOf("Gymnasium / Abitur", "Studium / Uni", "Berufsschule")
                        "MY" -> listOf("SPM / PT3", "STPM / Matrik", "IGCSE / IB", "University")
                        "SG" -> listOf("PSLE", "O/N-Level", "A-Level / IB", "Poly / Uni")
                        else -> listOf("K-12 / High School", "AP / SAT / IB", "College / Prof.")
                    }
                ),
                CustomFieldDef("editionYear", "Edition / Subject", placeholder = "e.g. 2024 4th Ed. Organic Chem"),
                CustomFieldDef("courseCode", "Course Code", placeholder = "e.g. CS 101 / BIO 202"),
                CustomFieldDef("isbn", "ISBN (Optional)", placeholder = "e.g. 978-0-13-468599-1"),
                CustomFieldDef("annotations", "Markings", listOf("Clean / No Notes", "Light Pencil", "Highlighted")),
                CustomFieldDef("accessCode", "Online Access Code", listOf("Unused Code", "Code Used", "No Code Needed"))
            )
            l2.equals("Tickets & Vouchers", ignoreCase = true) -> listOf(
                CustomFieldDef("ticketFormat", "Format", listOf("Mobile Transfer", "E-Ticket PDF", "Physical Pass")),
                CustomFieldDef("seatCount", "Quantity", listOf("1 Ticket", "Pair (2)", "3–4 Together", "Gift Credit")),
                CustomFieldDef("eventDate", "Event / Expiry Date", placeholder = "e.g. 18 Jul · Sec 104")
            )
            l2.equals("Hobby & Collectibles", ignoreCase = true) -> listOf(
                CustomFieldDef("brand", "Series / Maker", placeholder = "e.g. Pokémon, Lego, Hot Wheels"),
                CustomFieldDef("graded", "Condition / Grade", listOf("Factory Sealed", "PSA / BGS Graded", "Mint Raw", "Used / Complete")),
                CustomFieldDef("delivery", "Fulfillment", listOf("Local Pickup", "Local Delivery", "Both"))
            )
            l2.equals("Music Instruments", ignoreCase = true) -> listOf(
                CustomFieldDef("brand", "Brand & Model", placeholder = "e.g. Fender Strat, Yamaha P-125"),
                CustomFieldDef("instrumentType", "Type", listOf("Guitar / Bass", "Piano / Synth", "Drums / Wind", "Studio / DJ")),
                CustomFieldDef("caseIncluded", "Case / Extras", listOf("Hard Case Inc.", "Gig Bag / Stand", "Instrument Only"))
            )
            else -> listOf(
                CustomFieldDef("brand", "Brand / Maker", placeholder = "e.g. Salomon, Technogym, Canon"),
                CustomFieldDef("size", "Size / Spec", placeholder = "e.g. 20kg set, 4-person tent"),
                CustomFieldDef("delivery", "Fulfillment", listOf("Local Pickup", "Local Delivery", "Both"))
            )
        }
    }

    private fun jobFields(code: String): List<CustomFieldDef> {
        val workAuth = when (code) {
            "US" -> "W-2 / 1099 / Temp"
            "DE", "AT", "CH" -> "Vollzeit / Teilzeit / Minijob"
            "GB" -> "PAYE / Contract / Apprent."
            else -> "Full-Time / Contract"
        }
        return listOf(
            CustomFieldDef("jobType", "Job Type", listOf("Full-Time", "Part-Time", "Contract", "Shift / Freelance")),
            CustomFieldDef("workMode", "Work Mode", listOf("On-Site", "Hybrid", "Remote")),
            CustomFieldDef("salaryPeriod", "Compensation ($workAuth)", listOf("Monthly Salary", "Hourly Wage", "Annual Package", "Commission")),
            CustomFieldDef("experience", "Experience Needed", listOf("Entry / No Exp", "1–3 Years", "3–5+ Years", "License Req."))
        )
    }

    private fun serviceFields(l3: String, code: String): List<CustomFieldDef> {
        val fields = mutableListOf(
            CustomFieldDef("pricingModel", "Rate Model", listOf("Hourly", "Fixed Quote", "Per Session", "Free Assessment")),
            CustomFieldDef("availability", "Availability", listOf("Weekdays", "Weekends", "Evenings / 24h", "Flexible")),
            CustomFieldDef("experience", "Credentials", placeholder = if (code in DACH) "e.g. Meisterbetrieb, 8+ yrs" else "e.g. 6+ yrs licensed & insured")
        )
        if (l3.contains("Moving", ignoreCase = true) || l3.contains("Renovation", ignoreCase = true)) {
            fields += CustomFieldDef("serviceArea", "Coverage", listOf("City-Wide", "Regional / Intercity", "Same-Day Callout"))
        } else {
            fields += CustomFieldDef("warrantyWork", "Guarantee", listOf("Service Warranty", "Parts Extra", "Insured Pro"))
        }
        return fields
    }

    private fun b2bFields(l2: String): List<CustomFieldDef> {
        if (l2.equals("Business for Sale", ignoreCase = true)) {
            return listOf(
                CustomFieldDef("askingBasis", "Sale Scope", listOf("Turnkey (Full Biz)", "Equipment & Lease", "Franchise / Brand")),
                CustomFieldDef("leaseLeft", "Premise Lease", listOf("Renewable 2+ yrs", "Month-to-Month", "Property Included")),
                CustomFieldDef("monthlyRevenue", "Monthly Revenue Range", placeholder = "e.g. 18,000/mo avg"),
                CustomFieldDef("staffIncluded", "Staff / Licenses", listOf("Licenses & Staff Inc.", "Owner-Operated", "Training Provided"))
            )
        }
        return listOf(
            CustomFieldDef("brand", "Manufacturer / Model", placeholder = "e.g. Rational, Caterpillar, Hobart"),
            CustomFieldDef("powerSpec", "Power / Spec", listOf("Single Phase 230V", "3-Phase Industrial", "Diesel / Gas", "Manual")),
            CustomFieldDef("invoiceTax", "Billing / Warranty", listOf("Tax / VAT Invoice", "Warranty Included", "As-Is Commercial"))
        )
    }

    private fun boatFields(l2: String): List<CustomFieldDef> {
        if (l2.equals("Boat Accessories", ignoreCase = true) || l2.equals("Marine Engines", ignoreCase = true)) {
            return listOf(
                CustomFieldDef("brand", "Brand / Model", placeholder = "e.g. Yamaha, Mercury, Garmin"),
                CustomFieldDef("condition", "Condition", listOf("New", "Like New", "Good", "For Parts")),
                CustomFieldDef("delivery", "Fulfillment", listOf("Local Pickup", "Local Delivery", "Both"))
            )
        }
        return listOf(
            CustomFieldDef("year", "Model Year", placeholder = "e.g. 2019"),
            CustomFieldDef("hullLength", "Length", placeholder = "e.g. 24 ft / 7.3 m"),
            CustomFieldDef("engineType", "Propulsion", listOf("Outboard", "Inboard", "Sail / Wind", "Electric / Manual")),
            CustomFieldDef("trailerIncluded", "Trailer / Mooring", listOf("Trailer Included", "Mooring Opt.", "Vessel Only"))
        )
    }

    private fun communityFields(l2: String): List<CustomFieldDef> {
        return when {
            l2.equals("Lost and Found", ignoreCase = true) -> listOf(
                CustomFieldDef("postType", "Status", listOf("Lost Item", "Found Item")),
                CustomFieldDef("eventDate", "Date Lost / Found", placeholder = "e.g. Oct 12"),
                CustomFieldDef("distinctiveMarks", "Details / Marks", placeholder = "e.g. Blue leather strap")
            )
            l2.equals("Carpool & Rideshare", ignoreCase = true) -> listOf(
                CustomFieldDef("route", "Route", placeholder = "e.g. Downtown to Airport"),
                CustomFieldDef("schedule", "Frequency", listOf("One-Time Trip", "Daily Commute", "Weekends")),
                CustomFieldDef("seatCount", "Seats Available", listOf("1 Seat", "2 Seats", "3+ Seats"))
            )
            l2.equals("Events", ignoreCase = true) ||
                l2.equals("Yard, Garage & Flea Markets", ignoreCase = true) ||
                l2.equals("Classes & Workshops", ignoreCase = true) -> listOf(
                CustomFieldDef("eventDate", "Date & Time", placeholder = "e.g. Sat 10 AM – 3 PM"),
                CustomFieldDef("entryFee", "Entry", listOf("Free Entry", "Paid Ticket", "Donation / Tip")),
                CustomFieldDef("schedule", "Repeat", listOf("One-Time", "Weekly", "Monthly"))
            )
            else -> listOf(
                CustomFieldDef("schedule", "When / Availability", listOf("Flexible", "Weekends", "Evenings", "Ongoing")),
                CustomFieldDef("entryFee", "Cost", listOf("Free / Volunteer", "Shared Costs", "Paid"))
            )
        }
    }

    private fun petFields(l2: String, l3: String): List<CustomFieldDef> {
        if (l2.equals("Missing, Lost & Found Pets", ignoreCase = true)) {
            return listOf(
                CustomFieldDef("petSpecies", "Pet Type", listOf("Dog", "Cat", "Bird", "Other Pet")),
                CustomFieldDef("lastSeenDate", "Date Last Seen", placeholder = "e.g. Yesterday evening"),
                CustomFieldDef("distinctiveMarks", "Collar / Markings", placeholder = "e.g. Red collar, white paws"),
                CustomFieldDef("rewardOffered", "Reward", listOf("Reward Offered", "None / Just Help"))
            )
        }
        if (l2.equals("Pet Food & Accessories", ignoreCase = true) ||
            l3.equals("Pet Supplies & Accessories", ignoreCase = true)
        ) {
            return listOf(
                CustomFieldDef("petSpecies", "Suitable For", listOf("Dog", "Cat", "Bird / Fish", "Small Animal")),
                CustomFieldDef("brand", "Brand", placeholder = "e.g. Royal Canin, Fluval, Kong"),
                CustomFieldDef("delivery", "Fulfillment", listOf("Local Pickup", "Local Delivery", "Both"))
            )
        }
        return listOf(
            CustomFieldDef("breed", "Breed / Variety", placeholder = "e.g. British Shorthair, Golden Retriever"),
            CustomFieldDef("age", "Age", placeholder = "e.g. 4 months / 2 years"),
            CustomFieldDef("vaccinated", "Health / Shots", listOf("Vaccinated & Dewormed", "Vet Checked", "Needs Boosters")),
            CustomFieldDef("microchipped", "ID / Registration", listOf("Microchipped", "Pedigree / Papers", "Rehoming Pet"))
        )
    }

    private fun everythingElseFields(l2: String, resolvedCategory: ListingCategory): List<CustomFieldDef> {
        if (l2.equals("Food", ignoreCase = true)) {
            return listOf(
                CustomFieldDef("dietary", "Dietary / Style", listOf("Homemade / Baked", "Halal", "Vegetarian / Vegan", "Organic Produce")),
                CustomFieldDef("freshness", "Preparation", listOf("Made to Order", "Same-Day Fresh", "Sealed Jar / Pack")),
                CustomFieldDef("delivery", "Fulfillment", listOf("Local Pickup", "Local Delivery", "Both"))
            )
        }
        if (l2.equals("Free Stuff & Giveaways", ignoreCase = true)) {
            return listOf(
                CustomFieldDef("pickupWindow", "Pickup Window", listOf("Today / ASAP", "Evenings", "Weekends", "Lobby / Porch Pickup")),
                CustomFieldDef("carryHint", "Transport Needed", listOf("Hand Carry", "Car Trunk", "2 People / Van")),
                CustomFieldDef("bundleRule", "Claim Rule", listOf("First-Come Served", "Take All Together", "Message to Hold"))
            )
        }
        if (l2.equals("Items for Swap", ignoreCase = true) || resolvedCategory == ListingCategory.COMMUNITY) {
            return listOf(
                CustomFieldDef("lookingFor", "Swap Preference", placeholder = "e.g. Board games, camera lens, plants"),
                CustomFieldDef("swapRule", "Trade Style", listOf("1-for-1 Swap", "Bundle + Top-Up", "Open to Offers"))
            )
        }
        return listOf(
            CustomFieldDef("brand", "Brand / Detail", placeholder = "e.g. Vintage, Custom"),
            CustomFieldDef("delivery", "Fulfillment", listOf("Local Pickup", "Local Delivery", "Both"))
        )
    }
}

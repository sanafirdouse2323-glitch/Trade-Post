package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class CustomFieldDef(
    val key: String,
    val label: String,
    val options: List<String> = emptyList(),
    val placeholder: String = ""
)

enum class ListingCategory(
    val label: String,
    val shortLabel: String,
    val customFields: List<CustomFieldDef>
) {
    PRODUCTS(
        label = "Products",
        shortLabel = "Products",
        customFields = listOf(
            CustomFieldDef("condition", "Condition", listOf("New", "Like New", "Good", "Fair")),
            CustomFieldDef("brand", "Brand / Maker", placeholder = "e.g. Fender, IKEA, Handmade"),
            CustomFieldDef("delivery", "Fulfillment", listOf("Local Pickup", "Local Delivery", "Both"))
        )
    ),
    SERVICES(
        label = "Services",
        shortLabel = "Services",
        customFields = listOf(
            CustomFieldDef("pricingModel", "Rate Model", listOf("Hourly", "Fixed Quote", "Per Session")),
            CustomFieldDef("availability", "Availability", listOf("Weekdays", "Weekends", "Flexible")),
            CustomFieldDef("experience", "Experience", placeholder = "e.g. 6+ yrs licensed")
        )
    ),
    VEHICLES(
        label = "Vehicles & Bikes",
        shortLabel = "Vehicles",
        customFields = listOf(
            CustomFieldDef("fuelType", "Drive / Power", listOf("Gas", "Hybrid", "Electric", "Manual Bike")),
            CustomFieldDef("year", "Model Year", placeholder = "e.g. 2021"),
            CustomFieldDef("mileage", "Mileage / Usage", placeholder = "e.g. 42,000 km")
        )
    ),
    HOUSING(
        label = "Housing & Spaces",
        shortLabel = "Housing",
        customFields = listOf(
            CustomFieldDef("bedrooms", "Bedrooms / Layout", listOf("Studio", "1 Bed", "2 Bed", "3+ Bed", "Shared")),
            CustomFieldDef("area", "Floor Area", placeholder = "e.g. 75 m²"),
            CustomFieldDef("leaseTerm", "Lease Term", listOf("Monthly", "6 Months", "1 Year", "Short-term")),
            CustomFieldDef("furnished", "Furnished", listOf("Yes", "No", "Partial"))
        )
    ),
    COMMUNITY(
        label = "Community & Events",
        shortLabel = "Community",
        customFields = listOf(
            CustomFieldDef("eventType", "Post Type", listOf("Meetup", "Free Swap", "Volunteer", "Notice")),
            CustomFieldDef("rsvpMode", "Access", listOf("Open to All", "RSVP Needed")),
            CustomFieldDef("schedule", "Date / Schedule", placeholder = "e.g. Sat 10am · Town Square")
        )
    );

    fun regionalCustomFields(
        countryCode: String? = null,
        level1Category: String = "",
        level2Category: String = "",
        level3Category: String = "",
        level4Category: String = ""
    ): List<CustomFieldDef> = CategoryAttributeRegistry.fieldsFor(
        selection = CategorySelection(
            level1 = level1Category,
            level2 = level2Category,
            level3 = level3Category,
            level4 = level4Category
        ),
        countryCode = countryCode,
        fallbackCategory = this
    )
}

val LISTING_CONDITION_OPTIONS: List<String> = listOf("New", "Like New", "Good", "Fair", "For Parts")

enum class PriceType(val label: String) {
    FIXED("Fixed Price"),
    NEGOTIABLE("Negotiable"),
    HOURLY("Per Hour"),
    FREE("Free / Trade")
}

enum class ListingStatus(val label: String) {
    ACTIVE("Active"),
    PENDING("Pending Review"),
    RESERVED("Reserved · Pending Pickup"),
    PAUSED("Paused"),
    SOLD("Sold"),
    EXPIRED("Expired")
}

enum class PromotionTier(
    val label: String,
    val badgeText: String,
    val creditCost: Long,
    val oneTimePriceUsd: Double,
    val summary: String
) {
    NONE("Standard", "Standard", 0L, 0.0, "Appears chronologically in category search"),
    SPOTLIGHT("Spotlight Boost", "Spotlight", 1L, 4.99, "Highlighted badge + higher search rank"),
    FEATURED_TOP("Featured Boost", "Featured", 2L, 9.99, "Pinned in Featured Carousel + top search rank");

    val oneTimePriceLabel: String
        get() = localizedOneTimePriceLabel("USD", "")

    fun localizedOneTimeAmount(currencyCode: String?, countryCode: String? = null): Double =
        MarketplaceRegions.convertFromUsd(oneTimePriceUsd, currencyCode, countryCode)

    fun localizedOneTimePriceLabel(currencyCode: String?, countryCode: String? = null): String {
        if (oneTimePriceUsd <= 0.0) return "Free"
        return "${MarketplaceRegions.formatConvertedUsdPrice(oneTimePriceUsd, currencyCode, countryCode)} once"
    }

    fun localizedSummary(currencyCode: String?, countryCode: String? = null): String {
        if (this == NONE) return summary
        val priceText = localizedOneTimePriceLabel(currencyCode, countryCode)
        val unit = if (creditCost == 1L) "credit" else "credits"
        return "$summary ($creditCost plan $unit or $priceText)"
    }
}

enum class PremiumPaymentMode(val label: String) {
    NONE("Standard"),
    PLAN_CREDIT("Plan Credit"),
    ONE_TIME_PAID("One-Time Paid")
}

enum class CarryabilityTier(
    val label: String,
    val shortLabel: String,
    val description: String
) {
    NONE("Not specified", "Any size", "Standard pickup or non-physical listing"),
    BACKPACK("Backpack / Walk-Friendly", "Walk / Backpack", "Fits in a backpack, tote, or easy walk/bus hand-carry"),
    CAR_TRUNK("Car Trunk", "Car Trunk", "Fits in a standard sedan trunk or back seat"),
    SUV_OR_VAN("SUV / Van Required", "SUV / Van", "Bulky item — bring an SUV, hatchback, van, or helper")
}

object CarryabilityEstimator {
    private val vanKeywords = listOf(
        "sofa", "couch", "sectional", "mattress", "bed frame", "headboard", "wardrobe",
        "dresser", "dining table", "coffee table", "bookcase", "bookshelf", "shelving",
        "fridge", "refrigerator", "freezer", "washer", "washing machine", "dryer",
        "dishwasher", "oven", "stove", "treadmill", "elliptical", "piano", "organ",
        "gazebo", "roof box", "ski rack", "kayak", "canoe", "patio set", "desk",
        "futon", "recliner", "cabinet", "sideboard", "chest of drawers"
    )
    private val trunkKeywords = listOf(
        "bike", "bicycle", "e-bike", "ebike", "scooter", "stroller", "microwave",
        "espresso", "coffee maker", "air fryer", "toaster", "blender", "mixer",
        "monitor", "tv", "television", "chair", "stool", "nightstand", "lamp",
        "guitar", "amp", "amplifier", "keyboard stand", "vacuum", "lawnmower",
        "golf", "toolbox", "crate", "luggage", "suitcase", "turntable", "speaker",
        "printer", "sewing machine", "baby crib"
    )
    private val backpackKeywords = listOf(
        "phone", "iphone", "pixel", "samsung", "galaxy", "laptop", "macbook",
        "ipad", "tablet", "kindle", "camera", "lens", "gopro", "headphone",
        "airpods", "earbuds", "watch", "smartwatch", "book", "novel", "vinyl",
        "switch", "controller", "console", "mouse", "mechanical keyboard", "ssd",
        "router", "jacket", "coat", "shoes", "sneakers", "boots", "dress",
        "handbag", "backpack", "drill", "wrench", "charger", "jewelry", "glasses"
    )

    fun estimate(
        category: ListingCategory,
        title: String,
        description: String = "",
        dimensionsHint: String = ""
    ): Pair<CarryabilityTier, String> {
        val text = "${title.trim()} ${description.trim()}".lowercase(Locale.US)
        val cleanDims = dimensionsHint.trim().take(60)
        if (category == ListingCategory.SERVICES || category == ListingCategory.HOUSING) {
            return CarryabilityTier.NONE to cleanDims
        }
        val matchedVan = vanKeywords.firstOrNull { text.contains(it) }
        if (matchedVan != null) {
            val defaultDim = when {
                matchedVan in listOf("sofa", "couch", "sectional") -> "~210 × 90 × 85 cm"
                matchedVan in listOf("mattress", "bed frame") -> "~200 × 150 × 30 cm"
                matchedVan in listOf("fridge", "refrigerator", "wardrobe") -> "~180 × 70 × 65 cm"
                matchedVan in listOf("washer", "washing machine", "dryer", "dishwasher") -> "~85 × 60 × 60 cm"
                matchedVan in listOf("dining table", "desk") -> "~140 × 80 × 75 cm"
                else -> "~130 × 70 × 70 cm"
            }
            return CarryabilityTier.SUV_OR_VAN to cleanDims.ifBlank { defaultDim }
        }
        val matchedTrunk = trunkKeywords.firstOrNull { text.contains(it) }
        if (matchedTrunk != null) {
            val defaultDim = when {
                matchedTrunk in listOf("bike", "bicycle", "e-bike", "ebike") -> "~170 × 100 × 45 cm"
                matchedTrunk in listOf("tv", "television", "monitor") -> "~95 × 60 × 18 cm"
                matchedTrunk in listOf("chair", "stool", "nightstand") -> "~60 × 55 × 80 cm"
                else -> "~55 × 45 × 35 cm"
            }
            return CarryabilityTier.CAR_TRUNK to cleanDims.ifBlank { defaultDim }
        }
        val matchedBackpack = backpackKeywords.firstOrNull { text.contains(it) }
        if (matchedBackpack != null) {
            return CarryabilityTier.BACKPACK to cleanDims.ifBlank { "~30 × 20 × 12 cm" }
        }
        return when (category) {
            ListingCategory.PRODUCTS -> CarryabilityTier.CAR_TRUNK to cleanDims
            ListingCategory.VEHICLES -> if (text.contains("car") || text.contains("suv") || text.contains("truck") || text.contains("motorcycle")) {
                CarryabilityTier.NONE to cleanDims
            } else {
                CarryabilityTier.CAR_TRUNK to cleanDims
            }
            ListingCategory.COMMUNITY -> CarryabilityTier.BACKPACK to cleanDims
            ListingCategory.SERVICES, ListingCategory.HOUSING -> CarryabilityTier.NONE to cleanDims
        }
    }
}

object BoostGuaranteePolicy {
    const val GUARANTEE_WINDOW_DAYS: Long = 7L
    const val GUARANTEE_WINDOW_MILLIS: Long = GUARANTEE_WINDOW_DAYS * 24L * 3600L * 1000L

    fun guaranteeExpiryFrom(nowMillis: Long = System.currentTimeMillis()): Timestamp {
        val targetMillis = nowMillis + GUARANTEE_WINDOW_MILLIS
        return Timestamp(targetMillis / 1000L, ((targetMillis % 1000L) * 1_000_000L).toInt())
    }

    fun refundCreditsFor(boostCreditsSpent: Long): Long =
        if (boostCreditsSpent > 0L) 1L else 0L

    fun isEligibleForRefund(listing: Listing, nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (listing.boostGuaranteeCredits <= 0L) return false
        if (listing.boostGuaranteeRefunded) return false
        if (listing.verifiedInquiryCount > 0L) return false
        if (listing.statusEnum == ListingStatus.SOLD) return false
        val windowEnd = listing.boostGuaranteeExpiresAtMillis ?: listing.expiresAtMillis ?: return false
        return windowEnd <= nowMillis
    }
}

enum class AccountType(val label: String) {
    PERSONAL("Personal Seller"),
    BUSINESS("Business Profile")
}

enum class MonetizationPlan(
    val label: String,
    val monthlyPriceUsd: Double,
    val bonusCredits: Long,
    val perks: String
) {
    FREE("Neighborhood Free", 0.0, 0L, "Unlimited local listings + optional one-time Boost upgrades"),
    PRO_BUSINESS("Pro Storefront", 19.0, 5L, "Business Page, SEO URL + 5 Boost Credits included"),
    LOCAL_PARTNER("Local Partner", 49.0, 15L, "Featured Directory placement + 15 Boost Credits included");

    val monthlyLabel: String
        get() = localizedMonthlyLabel("USD", "")

    fun localizedMonthlyAmount(currencyCode: String?, countryCode: String? = null): Double =
        MarketplaceRegions.convertFromUsd(monthlyPriceUsd, currencyCode, countryCode)

    fun localizedMonthlyLabel(currencyCode: String?, countryCode: String? = null): String {
        val formatted = if (monthlyPriceUsd <= 0.0) {
            MarketplaceRegions.formatCurrencyAmount(0.0, currencyCode, countryCode)
        } else {
            MarketplaceRegions.formatConvertedUsdPrice(monthlyPriceUsd, currencyCode, countryCode)
        }
        return "$formatted/mo"
    }
}

enum class ReviewSentiment(val label: String) {
    POSITIVE("Positive"),
    NEGATIVE("Negative")
}

enum class ReviewRole(val label: String) {
    SELLER_REVIEW("Seller Review"),
    BUYER_REVIEW("Buyer Review")
}

enum class ReviewReasonTag(
    val label: String,
    val isNegative: Boolean,
    val supportsSeller: Boolean = true,
    val supportsBuyer: Boolean = false
) {
    ON_TIME("Punctual Meetup", false, true, true),
    ACCURATE_DESCRIPTION("Item As Described", false, true, false),
    GREAT_COMMUNICATION("Great Communication", false, true, true),
    SMOOTH_PICKUP("Smooth Pickup", false, true, true),
    SHOWED_ON_TIME("Showed Up On Time", false, false, true),
    FAIR_NEGOTIATION("Fair Negotiation", false, false, true),
    LATE_NO_SHOW("Late or No-Show", true, true, true),
    ITEM_NOT_AS_DESCRIBED("Not As Described", true, true, false),
    POOR_COMMUNICATION("Unresponsive / Rude", true, true, true),
    LAST_MINUTE_HAGGLE("Last-Minute Price Change", true, false, true),
    SAFETY_CONCERN("Unsafe / Off-Platform", true, true, true);

    companion object {
        fun tagsFor(
            sentiment: ReviewSentiment,
            role: ReviewRole = ReviewRole.SELLER_REVIEW
        ): List<ReviewReasonTag> = entries.filter {
            it.isNegative == (sentiment == ReviewSentiment.NEGATIVE) &&
                if (role == ReviewRole.BUYER_REVIEW) it.supportsBuyer else it.supportsSeller
        }

        fun fromRaw(raw: String?): ReviewReasonTag? =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
    }
}

enum class ReportTargetType(val label: String) {
    LISTING("Listing"),
    SELLER("Seller"),
    MESSAGE("Message")
}

enum class ReportReason(val label: String) {
    SCAM_PHISHING("Scam / Phishing Link"),
    OFF_PLATFORM_PAYMENT("Off-Platform / Gift Card Request"),
    COUNTERFEIT("Counterfeit or Misrepresented"),
    PROHIBITED_ITEM("Prohibited or Unsafe Item"),
    HARASSMENT("Harassment or Abusive Chat"),
    MISLEADING("Misleading Price or Location")
}

enum class VerificationMethodOption(val label: String, val description: String) {
    ID_DOCUMENT("Government ID Check", "Reviewed against regional ID criteria by trust reviewers."),
    STUDENT_EMAIL("Student / University Email", "Moderator review of school/university email (.edu, .ac.uk, etc.) for campus trust badge."),
    BUSINESS_REGISTRY("Business Registry Number", "Verify commercial registration (e.g. HRB, Companies House, SSM, Org.nr)."),
    COMMUNITY_VOUCH("Local Partner Audit", "Manual storefront & neighborhood residency verification.")
}

enum class ListingIntent(val label: String, val badgeLabel: String) {
    OFFER("For Sale / Offer", ""),
    WANTED("Wanted / ISO", "WANTED")
}

enum class ExchangeMode(val label: String, val shortLabel: String) {
    SALE("Sale", ""),
    SWAP("Swap / Trade", "SWAP"),
    LOAN("Short-Term Loan", "LOAN"),
    FREE("Free Giveaway", "FREE")
}

object StudentListingMeta {
    const val ATTR_LISTING_INTENT = "listingIntent"
    const val ATTR_EXCHANGE_MODE = "exchangeMode"
    const val ATTR_CAMPUS_TAG = "campusTag"
    const val ATTR_PICKUP_BY = "pickupBy"

    val INTERNAL_KEYS = setOf(
        ATTR_LISTING_INTENT,
        ATTR_EXCHANGE_MODE,
        ATTR_CAMPUS_TAG,
        ATTR_PICKUP_BY
    )

    fun applyToAttributes(
        attributes: MutableMap<String, String>,
        intent: ListingIntent,
        exchangeMode: ExchangeMode,
        campusTag: String,
        pickupBy: String,
        maxKeys: Int = 20
    ) {
        if (intent == ListingIntent.WANTED) {
            attributes[ATTR_LISTING_INTENT] = ListingIntent.WANTED.name
        } else {
            attributes.remove(ATTR_LISTING_INTENT)
        }
        if (exchangeMode != ExchangeMode.SALE) {
            attributes[ATTR_EXCHANGE_MODE] = exchangeMode.name
        } else {
            attributes.remove(ATTR_EXCHANGE_MODE)
        }
        val cleanCampus = campusTag.trim().take(48)
        if (cleanCampus.isNotEmpty() && (ATTR_CAMPUS_TAG in attributes || attributes.size < maxKeys)) {
            attributes[ATTR_CAMPUS_TAG] = cleanCampus
        } else {
            attributes.remove(ATTR_CAMPUS_TAG)
        }
        val cleanPickup = pickupBy.trim().take(32)
        if (cleanPickup.isNotEmpty() && (ATTR_PICKUP_BY in attributes || attributes.size < maxKeys)) {
            attributes[ATTR_PICKUP_BY] = cleanPickup
        } else {
            attributes.remove(ATTR_PICKUP_BY)
        }
    }
}

enum class CheckoutItemType(val label: String) {
    PLAN_UPGRADE("Subscription Tier"),
    PROMO_BOOST("Listing Promotion")
}

enum class EscrowStatus(val label: String, val stepIndex: Int) {
    ESCROW_HELD("Safe Meetup Reserved", 0),
    MEETUP_SCHEDULED("Meetup Scheduled", 1),
    DELIVERED_CONFIRMED("Handover Marked Complete", 2),
    RELEASED("Buyer Confirmed · Completed", 3),
    DISPUTED("Dispute Flagged", 2),
    CANCELLED("Cancelled", 0)
}

object LocationPrivacyHelper {
    private const val PRECISION_FACTOR = 100.0 // ~1.11 km neighborhood precision

    fun isValidCoordinate(lat: Double?, lon: Double?): Boolean {
        if (lat == null || lon == null) return false
        return !lat.isNaN() && !lon.isNaN() && lat in -90.0..90.0 && lon in -180.0..180.0
    }

    fun roundCoordinate(value: Double?): Double? {
        if (value == null || !value.isFinite()) return null
        return kotlin.math.round(value * PRECISION_FACTOR) / PRECISION_FACTOR
    }

    fun obfuscateToNeighborhood(
        lat: Double?,
        lon: Double?,
        saltId: String = ""
    ): Pair<Double, Double>? {
        if (!isValidCoordinate(lat, lon)) return null
        val roundedLat = roundCoordinate(lat) ?: return null
        val roundedLon = roundCoordinate(lon) ?: return null
        if (saltId.isBlank()) {
            return roundedLat.coerceIn(-90.0, 90.0) to roundedLon.coerceIn(-180.0, 180.0)
        }
        val hash1 = saltId.fold(1125899906842597L) { acc, ch -> acc * 31L + ch.code }
        val hash2 = hash1 * 6364136223846793005L + 1442695040888963407L
        val latNorm = (((hash1 ushr 16) and 0xFFFFL).toDouble() / 65535.0) * 2.0 - 1.0
        val lonNorm = (((hash2 ushr 16) and 0xFFFFL).toDouble() / 65535.0) * 2.0 - 1.0
        val jitterLat = kotlin.math.round((roundedLat + latNorm * 0.0022) * 10000.0) / 10000.0
        val jitterLon = kotlin.math.round((roundedLon + lonNorm * 0.0022) * 10000.0) / 10000.0
        return jitterLat.coerceIn(-90.0, 90.0) to jitterLon.coerceIn(-180.0, 180.0)
    }
}

object BusinessHoursHelper {
    private val hoursRangeRegex = Regex(
        """(\d{1,2})(?::(\d{2}))?\s*(am|pm)?\s*[–\-—]+\s*(\d{1,2})(?::(\d{2}))?\s*(am|pm)?""",
        RegexOption.IGNORE_CASE
    )

    fun computeOpenStatus(
        hoursText: String,
        cal: java.util.Calendar = java.util.Calendar.getInstance()
    ): String? {
        val clean = hoursText.trim()
        if (clean.isBlank()) return null
        if (clean.contains("24/7", ignoreCase = true) || clean.contains("24 hours", ignoreCase = true)) {
            return "Open now"
        }
        if (clean.contains("by appointment", ignoreCase = true)) return null

        val dayIndex = when (cal.get(java.util.Calendar.DAY_OF_WEEK)) {
            java.util.Calendar.MONDAY -> 0
            java.util.Calendar.TUESDAY -> 1
            java.util.Calendar.WEDNESDAY -> 2
            java.util.Calendar.THURSDAY -> 3
            java.util.Calendar.FRIDAY -> 4
            java.util.Calendar.SATURDAY -> 5
            else -> 6
        }

        val lower = clean.lowercase(Locale.US)
        val dayOpen = when {
            lower.contains("daily") || lower.contains("every day") || lower.contains("mon–sun") || lower.contains("mon-sun") -> true
            lower.contains("mon–sat") || lower.contains("mon-sat") -> dayIndex in 0..5
            lower.contains("mon–fri") || lower.contains("mon-fri") || lower.contains("weekdays") -> dayIndex in 0..4
            lower.contains("sat–sun") || lower.contains("sat-sun") || lower.contains("weekends") -> dayIndex in 5..6
            else -> true
        }
        if (!dayOpen) return "Closed"

        val match = hoursRangeRegex.find(lower) ?: return null
        val startHour = match.groupValues[1].toIntOrNull() ?: return null
        val startMin = match.groupValues[2].toIntOrNull() ?: 0
        val startAmPm = match.groupValues[3]
        val endHour = match.groupValues[4].toIntOrNull() ?: return null
        val endMin = match.groupValues[5].toIntOrNull() ?: 0
        val endAmPm = match.groupValues[6]

        val startTotal = parseMinutes(startHour, startMin, startAmPm, defaultPmIfSmall = false)
        val endTotal = parseMinutes(endHour, endMin, endAmPm, defaultPmIfSmall = startAmPm.equals("am", ignoreCase = true))
        val nowTotal = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
        val isOpen = when {
            endTotal > startTotal -> nowTotal in startTotal until endTotal
            endTotal < startTotal -> nowTotal >= startTotal || nowTotal < endTotal
            else -> true
        }
        return if (isOpen) "Open now" else "Closed"
    }

    private fun parseMinutes(hour: Int, minute: Int, ampm: String, defaultPmIfSmall: Boolean): Int {
        var h = hour.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        when (ampm.lowercase(Locale.US)) {
            "am" -> if (h == 12) h = 0
            "pm" -> if (h < 12) h += 12
            "" -> if (defaultPmIfSmall && h in 1..11) h += 12
        }
        return h * 60 + m
    }
}

data class GuestSyncSummary(
    val profileEdited: Boolean = false,
    val localListingsCount: Int = 0,
    val localSavedCount: Int = 0
) {
    val totalPendingItems: Int
        get() = (if (profileEdited) 1 else 0) + localListingsCount + localSavedCount
    val hasPendingData: Boolean
        get() = totalPendingItems > 0
}

data class SafeMeetupZone(
    val id: String,
    val name: String,
    val zoneType: String,
    val areaLabel: String,
    val safetyNote: String,
    val latitude: Double,
    val longitude: Double
)

object ScamSafetyDetector {
    private val highRiskPatterns = listOf(
        "wire transfer" to "Asks for irreversible bank wire transfer",
        "western union" to "Mentions Western Union money transfer",
        "moneygram" to "Mentions MoneyGram transfer",
        "gift card" to "Asks for payment via gift cards",
        "itunes card" to "Asks for gift card codes",
        "steam card" to "Asks for gift card codes",
        "google play card" to "Asks for gift card codes",
        "crypto" to "Requests cryptocurrency off-platform",
        "bitcoin" to "Requests cryptocurrency off-platform",
        "usdt" to "Requests cryptocurrency off-platform",
        "seed phrase" to "Requests crypto wallet recovery phrase",
        "whatsapp" to "Tries to move conversation off LocalTrust to WhatsApp",
        "wa.me" to "Tries to move conversation off LocalTrust via WhatsApp link",
        "telegram" to "Tries to move conversation off LocalTrust to Telegram",
        "t.me/" to "Tries to move conversation off LocalTrust via Telegram link",
        "verification code" to "Asks for a 2FA/OTP verification code",
        "otp" to "Asks for a one-time passcode",
        "pay a deposit first" to "Requests upfront deposit before inspection",
        "deposit first" to "Requests upfront deposit before inspection",
        "holding deposit" to "Requests a holding deposit before an in-person tour/inspection",
        "key fee" to "Requests an upfront key fee before viewing a room",
        "deposit before viewing" to "Asks for a deposit before viewing the room or item",
        "deposit to hold" to "Asks for a deposit to hold an item before inspection",
        "pay before touring" to "Asks for payment before an in-person housing tour",
        "advance fee" to "Requests advance fee",
        "bit.ly" to "Contains shortened external URL",
        "tinyurl" to "Contains shortened external URL"
    )

    private val spacedLettersRegex = Regex("""(?<=\b[a-z])\s+(?=[a-z]\b)""")

    private fun normalizeObfuscation(raw: String): String {
        return raw.lowercase(Locale.US)
            .replace('@', 'a')
            .replace('0', 'o')
            .replace('1', 'i')
            .replace('3', 'e')
            .replace('$', 's')
            .replace(spacedLettersRegex, "")
    }

    private val externalUrlRegex = Regex(
        """(?:https?://[^\s<>"]+|(?:bit\.ly|tinyurl\.com|t\.me|wa\.me)/[^\s<>"]+)""",
        RegexOption.IGNORE_CASE
    )
    private val otpCueRegex = Regex(
        """\b(otp|one[\s\-]?time\s*(?:passcode|code|pin)|verification\s*code|2fa\s*code|security\s*code|6[\s\-]?digit\s*code)\b""",
        RegexOption.IGNORE_CASE
    )
    private val softFraudCueRegex = Regex(
        """\b(courier|shipping\s*label|prepaid\s*label|fedex|dhl|cashapp|venmo|zelle|paypal\s*friends|escrow\s*link|verify\s*your\s*card|bank\s*login)\b""",
        RegexOption.IGNORE_CASE
    )

    private fun isAllowlistedHost(url: String): Boolean {
        val candidate = url.trim()
        val withScheme = if (candidate.contains("://")) candidate else "https://$candidate"
        val parsed = runCatching { java.net.URI(withScheme) }.getOrNull() ?: return false
        val scheme = parsed.scheme?.lowercase(Locale.US)
        if (scheme != "http" && scheme != "https") return false
        val host = parsed.host?.lowercase(Locale.US)?.trimEnd('.') ?: return false
        if (!parsed.rawUserInfo.isNullOrEmpty()) return false
        val path = parsed.rawPath.orEmpty().lowercase(Locale.US)
        return host == "localtrust.app" ||
            host == "www.localtrust.app" ||
            host == "maps.google.com" ||
            ((host == "google.com" || host == "www.google.com") &&
                (path == "/maps" || path.startsWith("/maps/")))
    }

    fun extractExternalUrls(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        return externalUrlRegex.findAll(text)
            .map { it.value.trimEnd('.', ',', ';', ')', ']') }
            .filter { !isAllowlistedHost(it) }
            .distinct()
            .toList()
    }

    fun containsExternalUrl(text: String): Boolean = extractExternalUrls(text).isNotEmpty()

    fun containsOtpRequest(text: String): Boolean {
        if (text.isBlank()) return false
        val normalized = normalizeObfuscation(text)
        return otpCueRegex.containsMatchIn(text) || otpCueRegex.containsMatchIn(normalized)
    }

    fun hasSoftFraudCues(text: String): Boolean {
        if (text.isBlank()) return false
        return detectWarnings(text).isNotEmpty() ||
            containsOtpRequest(text) ||
            softFraudCueRegex.containsMatchIn(text) ||
            softFraudCueRegex.containsMatchIn(normalizeObfuscation(text))
    }

    fun defangExternalUrls(text: String): String {
        if (text.isBlank()) return text
        return externalUrlRegex.replace(text) { match ->
            val raw = match.value
            if (isAllowlistedHost(raw)) {
                raw
            } else {
                val cleaned = raw
                    .removePrefix("https://")
                    .removePrefix("http://")
                val host = cleaned.substringBefore('/').substringBefore('?').take(40).ifBlank { "external-site" }
                "[External link blocked: $host]"
            }
        }
    }

    fun detectWarnings(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        val lower = text.lowercase(Locale.US)
        val normalized = normalizeObfuscation(text)
        val hits = mutableListOf<String>()
        for ((pattern, warning) in highRiskPatterns) {
            if ((pattern in lower || pattern in normalized) && warning !in hits) {
                hits += warning
            }
        }
        val spacedShortLink = Regex("""\b(bit\s*\.\s*ly|t\s*\.\s*me|wa\s*\.\s*me|tinyurl\s*\.\s*com)\b""", RegexOption.IGNORE_CASE)
        if (spacedShortLink.containsMatchIn(lower)) {
            val msg = "Contains obfuscated external messaging or shortened link"
            if (msg !in hits) hits += msg
        }
        val ibanOrCryptoRegex = Regex("""\b(bc1[a-z0-9]{20,}|0x[a-f0-9]{32,}|T[A-Za-z0-9]{33})\b""")
        if (ibanOrCryptoRegex.containsMatchIn(text)) {
            val msg = "Contains cryptocurrency wallet address — never pay off-platform"
            if (msg !in hits) hits += msg
        }
        val urlMatches = Regex("""https?://[^\s]+""", RegexOption.IGNORE_CASE).findAll(text)
        for (match in urlMatches) {
            val url = match.value.lowercase(Locale.US)
            if (!isAllowlistedHost(url)) {
                val msg = "Contains external web link — never enter payment or login details off-app"
                if (msg !in hits) hits += msg
            }
        }
        return hits
    }
}

data class ChatFraudAnalysis(
    val riskLevel: String = "LOW",
    val patternCategory: String = "BENIGN",
    val explanation: String = "",
    val recommendedAction: String = ""
)

data class VisualConditionAssessment(
    val detectedCondition: String,
    val looksBrandNew: Boolean,
    val confidence: String = "MEDIUM",
    val evidence: String = "",
    val inspectedPhotoKey: String = ""
)

data class ConditionMismatchReport(
    val hasMismatch: Boolean,
    val claimedLabel: String = "",
    val visualDetectedCondition: String = "",
    val visualEvidence: String = "",
    val wordingFlags: List<String> = emptyList(),
    val isHighRisk: Boolean = false
)

object ConditionWordingAudit {
    const val ATTR_VISUAL_AI_CHECK = "visualAiCheck"

    private val conditionRank = mapOf(
        "New" to 4,
        "Like New" to 3,
        "Good" to 2,
        "Fair" to 1,
        "For Parts" to 0
    )

    private val brandNewClaimRegex = Regex(
        """\b(brand[\s\-]?new|bnib|nib|factory[\s\-]?sealed|still[\s\-]?sealed|unopened|never[\s\-]?used|never[\s\-]?worn|unused|mint[\s\-]?condition|new[\s\-]?with[\s\-]?tags|nwt|sealed[\s\-]?box|10\s*/\s*10\s*new)\b""",
        RegexOption.IGNORE_CASE
    )

    private val negatedNewContextRegex = Regex(
        """\b(not\s+(?:brand\s+)?new|used|second[\s\-]?hand|pre[\s\-]?owned|like[\s\-]?new|near[\s\-]?new|as\s+good\s+as\s+new|bought\s+new)\b""",
        RegexOption.IGNORE_CASE
    )

    fun normalizeConditionLabel(raw: String?): String {
        val cleaned = raw.orEmpty().trim()
        return LISTING_CONDITION_OPTIONS.firstOrNull { it.equals(cleaned, ignoreCase = true) } ?: ""
    }

    fun extractBrandNewWordingClaims(title: String, description: String): List<String> {
        val combined = "$title\n$description".trim()
        if (combined.isBlank()) return emptyList()
        val results = mutableListOf<String>()
        for (match in brandNewClaimRegex.findAll(combined)) {
            val start = (match.range.first - 18).coerceAtLeast(0)
            val end = (match.range.last + 18).coerceAtMost(combined.length)
            val window = combined.substring(start, end)
            if (!negatedNewContextRegex.containsMatchIn(window)) {
                val phrase = match.value.trim()
                if (results.none { it.equals(phrase, ignoreCase = true) }) {
                    results += phrase
                }
            }
        }
        return results
    }

    fun evaluate(
        selectedCondition: String,
        title: String,
        description: String,
        visualAssessment: VisualConditionAssessment?
    ): ConditionMismatchReport {
        if (visualAssessment == null) return ConditionMismatchReport(hasMismatch = false)
        val visualCondition = normalizeConditionLabel(visualAssessment.detectedCondition)
        if (visualCondition.isBlank()) return ConditionMismatchReport(hasMismatch = false)

        val claimedCondition = normalizeConditionLabel(selectedCondition)
        val wordingClaims = extractBrandNewWordingClaims(title, description)
        val visualRank = conditionRank[visualCondition] ?: 2
        val claimedRank = conditionRank[claimedCondition]

        val selectedNewMismatch = claimedCondition == "New" &&
            (!visualAssessment.looksBrandNew || visualCondition != "New")
        val overstatedConditionMismatch = claimedRank != null &&
            (claimedRank - visualRank >= 2)
        val wordingMismatch = wordingClaims.isNotEmpty() &&
            (!visualAssessment.looksBrandNew || visualCondition != "New")

        if (!selectedNewMismatch && !overstatedConditionMismatch && !wordingMismatch) {
            return ConditionMismatchReport(hasMismatch = false)
        }

        val claimsList = buildList {
            if (selectedNewMismatch || overstatedConditionMismatch) {
                add("Condition set to \"$claimedCondition\"")
            }
            if (wordingMismatch) {
                add("Wording says ${wordingClaims.joinToString(", ") { "\"$it\"" }}")
            }
        }
        val rankGap = ((claimedRank ?: if (wordingMismatch) 4 else visualRank) - visualRank).coerceAtLeast(1)

        return ConditionMismatchReport(
            hasMismatch = true,
            claimedLabel = claimsList.joinToString(" & "),
            visualDetectedCondition = visualCondition,
            visualEvidence = visualAssessment.evidence.ifBlank {
                "Photo shows signs consistent with \"$visualCondition\" condition rather than brand new."
            },
            wordingFlags = wordingClaims,
            isHighRisk = rankGap >= 2
        )
    }

    fun formatPersistedAuditNote(
        visualCondition: String,
        selectedCondition: String,
        sellerOverrideNote: String = ""
    ): String {
        val base = buildString {
            append("Visual AI: $visualCondition")
            if (selectedCondition.isNotBlank() && !selectedCondition.equals(visualCondition, ignoreCase = true)) {
                append(" · Seller stated $selectedCondition")
            }
            val cleanNote = sellerOverrideNote.trim().replace("\n", " ")
            if (cleanNote.isNotBlank()) {
                append(" ($cleanNote)")
            }
        }
        return base.take(100)
    }
}

object CategoryInspectionChecklist {
    fun checklistFor(category: ListingCategory, level1Category: String = ""): List<String> {
        return when {
            level1Category.equals("Electronics", ignoreCase = true) -> listOf(
                "Power on device & test screen, speakers, Wi-Fi, and charging port",
                "Verify battery health & confirm no activation/iCloud/FRP lock",
                "Match serial number / IMEI with original receipt if provided"
            )
            category == ListingCategory.VEHICLES -> listOf(
                "Match VIN or frame serial number against registration papers",
                "Test brakes, tires, lights, and cold-start engine/motor",
                "Complete meetup & test ride only in daylight at Safe Zone"
            )
            category == ListingCategory.HOUSING -> listOf(
                "Inspect property in person before paying any reservation deposit",
                "Verify landlord/agent ID and written lease/utility terms",
                "Confirm key handover & inventory list before signing"
            )
            category == ListingCategory.SERVICES -> listOf(
                "Confirm exact scope, hourly vs fixed total, and parts cost in chat",
                "Check portfolio photos, licenses, or business registry badge",
                "Release Safe-Meetup milestone only after agreed work inspection"
            )
            category == ListingCategory.COMMUNITY -> listOf(
                "Confirm exact public meetup landmark and arrival window in chat",
                "Inspect free/swap items cleanly before parting ways",
                "Keep all coordination inside LocalTrust messages"
            )
            else -> listOf(
                "Inspect physical condition, joints/seams, and included accessories",
                "Test mechanical or powered parts together before confirming handover",
                "Complete handover scan & Safe-Meetup confirmation on the spot"
            )
        }
    }
}

inline fun <reified T : Enum<T>> safeEnum(raw: String?, default: T): T =
    enumValues<T>().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: default

fun toSeoSlug(input: String): String {
    val cleaned = input.lowercase(Locale.US)
        .replace(Regex("[^a-z0-9]+"), "-")
        .trim('-')
    return if (cleaned.length >= 2) cleaned.take(80) else "listing-item"
}

fun sanitizeDecimalInput(raw: String): String {
    var seenDot = false
    var decimalsAfterDot = 0
    val sb = StringBuilder()
    for (ch in raw) {
        when {
            ch.isDigit() -> {
                if (!seenDot || decimalsAfterDot < 2) {
                    sb.append(ch)
                    if (seenDot) decimalsAfterDot++
                }
            }
            ch == '.' && !seenDot -> {
                seenDot = true
                if (sb.isEmpty()) sb.append('0')
                sb.append('.')
            }
        }
    }
    return sb.take(12).toString()
}

fun formatEditablePrice(price: Double): String {
    if (price <= 0.0) return ""
    return if (price % 1.0 == 0.0) {
        price.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", price).trimEnd('0').trimEnd('.')
    }
}

fun formatListingPrice(
    price: Double,
    priceType: PriceType,
    currencyCode: String = "USD",
    countryCode: String = ""
): String {
    if (priceType == PriceType.FREE || price <= 0.0) {
        return "Free"
    }
    val resolvedCurrency = currencyCode.ifBlank {
        MarketplaceRegions.currencyCodeForCountry(countryCode)
    }
    val formatted = MarketplaceRegions.formatCurrencyAmount(price, resolvedCurrency, countryCode)
    return when (priceType) {
        PriceType.HOURLY -> "$formatted/hr"
        PriceType.NEGOTIABLE -> "$formatted OBO"
        PriceType.FIXED -> formatted
        PriceType.FREE -> "Free"
    }
}

enum class PresenceState { ONLINE, OFFLINE, HIDDEN }

data class PresenceStatus(
    val state: PresenceState,
    val label: String
)

private fun Timestamp.toEpochMillis(): Long = seconds * 1000L + nanoseconds / 1_000_000L

internal fun resolveEffectiveCurrencyCode(currencyCode: String, countryCode: String): String {
    return if (countryCode.isNotBlank() && (currencyCode.isBlank() || currencyCode == "USD")) {
        MarketplaceRegions.currencyCodeForCountry(countryCode)
    } else {
        currencyCode.ifBlank { MarketplaceRegions.defaultCountry().currencyCode }
    }
}

fun formatLastSeen(timestamp: Timestamp?, nowMillis: Long = System.currentTimeMillis()): String {
    val tsMillis = timestamp?.toEpochMillis() ?: return "Recently active"
    val diffMs = (nowMillis - tsMillis).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    val hours = diffMs / 3_600_000L
    val days = diffMs / 86_400_000L
    return when {
        mins < 2L -> "Online now"
        mins < 60L -> "Last seen ${mins}m ago"
        hours < 24L -> "Last seen ${hours}h ago"
        days < 30L -> "Last seen ${days}d ago"
        else -> "Active last month"
    }
}

fun formatPresenceStatus(
    timestamp: Timestamp?,
    showLastSeen: Boolean = true,
    nowMillis: Long = System.currentTimeMillis()
): PresenceStatus {
    if (!showLastSeen) {
        return PresenceStatus(PresenceState.HIDDEN, "Active status hidden")
    }
    val tsMillis = timestamp?.toEpochMillis()
        ?: return PresenceStatus(PresenceState.OFFLINE, "Offline")
    val diffMs = (nowMillis - tsMillis).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    val hours = diffMs / 3_600_000L
    val days = diffMs / 86_400_000L
    return when {
        mins < 5L -> PresenceStatus(PresenceState.ONLINE, "Online now")
        mins < 60L -> PresenceStatus(PresenceState.OFFLINE, "Offline · Last seen ${mins}m ago")
        hours < 24L -> PresenceStatus(PresenceState.OFFLINE, "Offline · Last seen ${hours}h ago")
        days < 30L -> PresenceStatus(PresenceState.OFFLINE, "Offline · Last seen ${days}d ago")
        else -> PresenceStatus(PresenceState.OFFLINE, "Offline · Over 30d ago")
    }
}

data class BusinessRegistrationDetails(
    val businessAddress: String = "",
    val registrationNumber: String = "",
    val yearEstablished: String = "",
    val legalEntityType: String = "",
    val vatOrTaxId: String = ""
)

object BusinessRegistrationHelper {
    val LEGAL_ENTITY_OPTIONS: List<String> = listOf(
        "Sole Proprietor",
        "LLC / Ltd. / GmbH",
        "Partnership",
        "Retail Store",
        "Service Business",
        "Corporation"
    )

    fun registrationHintForCountry(countryCode: String?): String = when (countryCode?.trim()?.uppercase(Locale.US)) {
        "DE" -> "Handelsregister / Gewerbe (e.g. HRB 123456)"
        "GB" -> "Companies House No. (e.g. 12345678)"
        "US" -> "EIN or State Business Reg. No."
        "NL" -> "KvK Number (8 digits)"
        "SE" -> "Organisationsnummer (e.g. 556000-0000)"
        "NO" -> "Brønnøysund Org.nr (9 digits)"
        "FI" -> "YTJ Business ID / Y-tunnus"
        "DK" -> "CVR Number (8 digits)"
        "FR" -> "SIREN / SIRET Number"
        "ES" -> "CIF / NIF Business ID"
        "IT" -> "REA / Codice Fiscale"
        "AT" -> "Firmenbuchnummer (FN)"
        "PL" -> "KRS / NIP / REGON"
        "BE" -> "BCE / KBO Enterprise No."
        "IE" -> "CRO Number"
        "PT" -> "NIPC Company Number"
        "CH" -> "UID (e.g. CHE-123.456.789)"
        "CA" -> "CRA Business Number (BN)"
        "AU" -> "ABN / ACN Number"
        "SG" -> "ACRA UEN (e.g. 201912345A)"
        "MY" -> "SSM Reg. No. (e.g. 202301012345)"
        "IN" -> "CIN / Udyam / Shop Reg. No."
        else -> "Company / Commercial Reg. No."
    }

    fun isValidEstablishedYear(
        raw: String,
        currentYear: Int = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
    ): Boolean {
        val clean = raw.trim()
        if (clean.isEmpty()) return true
        val yr = clean.toIntOrNull() ?: return false
        return clean.length == 4 && yr in 1800..currentYear
    }
}

fun formatMemberSince(timestamp: Timestamp?): String {
    val millis = timestamp?.let { it.seconds * 1000L } ?: return "New member"
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = millis }
    val month = cal.getDisplayName(java.util.Calendar.MONTH, java.util.Calendar.SHORT, Locale.US) ?: "Jan"
    val year = cal.get(java.util.Calendar.YEAR)
    return "Joined $month $year"
}

fun formatAccountAge(timestamp: Timestamp?, nowMillis: Long = System.currentTimeMillis()): String {
    val millis = timestamp?.let { it.seconds * 1000L } ?: return "New account"
    val diffDays = ((nowMillis - millis).coerceAtLeast(0L) / 86_400_000L).toInt()
    val ageLabel = when {
        diffDays < 1 -> "Joined today"
        diffDays < 30 -> "$diffDays day${if (diffDays == 1) "" else "s"} on LocalTrust"
        diffDays < 365 -> {
            val months = (diffDays / 30).coerceAtLeast(1)
            "$months mo${if (months == 1) "" else "s"} on LocalTrust"
        }
        else -> {
            val years = diffDays / 365
            "$years yr${if (years == 1) "" else "s"} on LocalTrust"
        }
    }
    return "$ageLabel · ${formatMemberSince(timestamp)}"
}

fun formatPostedDate(timestamp: Timestamp?, nowMillis: Long = System.currentTimeMillis()): String {
    val tsMillis = timestamp?.toEpochMillis() ?: return "Listed recently"
    val diffMs = (nowMillis - tsMillis).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    val hours = diffMs / 3_600_000L
    val days = diffMs / 86_400_000L
    return when {
        mins < 2L -> "Just now"
        mins < 60L -> "${mins}m ago"
        hours < 24L -> "${hours}h ago"
        days < 7L -> "${days}d ago"
        else -> {
            val cal = java.util.Calendar.getInstance().apply { timeInMillis = tsMillis }
            val month = cal.getDisplayName(java.util.Calendar.MONTH, java.util.Calendar.SHORT, Locale.US) ?: ""
            val day = cal.get(java.util.Calendar.DAY_OF_MONTH)
            if (month.isNotBlank()) "$month $day" else "${days}d ago"
        }
    }
}

fun haversineDistanceKm(
    lat1: Double,
    lon1: Double,
    lat2: Double,
    lon2: Double
): Double {
    val earthRadiusKm = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLon / 2) * sin(dLon / 2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return earthRadiusKm * c
}

fun formatDistance(km: Double, usesKilometers: Boolean = true): String {
    return if (usesKilometers) {
        when {
            km < 0.3 -> "Nearby (<0.3 km)"
            km < 10.0 -> "${String.format(Locale.US, "%.1f", km)} km away"
            else -> "${km.toInt()} km away"
        }
    } else {
        formatDistanceMiles(km)
    }
}

fun formatDistanceMiles(km: Double): String {
    val miles = km * 0.621371
    return when {
        miles < 0.2 -> "Nearby (<0.2 mi)"
        miles < 10.0 -> "${String.format(Locale.US, "%.1f", miles)} mi away"
        else -> "${miles.toInt()} mi away"
    }
}

@Keep
@IgnoreExtraProperties
data class SellerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val bio: String = "",
    val neighborhood: String = "Local Area",
    val countryCode: String = "",
    val countryName: String = "",
    val state: String = "",
    val city: String = "",
    val locality: String = "",
    val accountType: String = AccountType.PERSONAL.name,
    val monetizationPlan: String = MonetizationPlan.FREE.name,
    val promoCredits: Long = 3L,
    val responseRate: String = "Usually replies quickly",
    val verified: Boolean = false,
    val verificationMethod: String = "Unverified Account",
    val ratingAverage: Double = 0.0,
    val reviewCount: Int = 0,
    val positiveCount: Int = 0,
    val negativeCount: Int = 0,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val showLastSeen: Boolean = true,
    val lastGuaranteeRefundListingId: String = "",
    @ServerTimestamp val lastSeenAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val accountTypeEnum: AccountType get() = safeEnum(accountType, AccountType.PERSONAL)
    val planEnum: MonetizationPlan get() = safeEnum(monetizationPlan, MonetizationPlan.FREE)
    val effectiveLastSeen: Timestamp? get() = lastSeenAt ?: updatedAt ?: createdAt
    val effectiveCurrencyCode: String
        get() = MarketplaceRegions.currencyCodeForCountry(countryCode.ifBlank { MarketplaceRegions.defaultCountryCode() })
    val formattedLocation: String
        get() = MarketplaceRegions.formatLocationLine(
            countryCode = countryCode,
            countryName = countryName,
            state = state,
            city = city,
            locality = locality,
            fallbackLocation = neighborhood
        )
}

@Keep
@IgnoreExtraProperties
data class BusinessPage(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val businessName: String = "",
    val tagline: String = "",
    val description: String = "",
    val categoryFocus: String = ListingCategory.SERVICES.name,
    val neighborhood: String = "Local Area",
    val countryCode: String = "",
    val countryName: String = "",
    val state: String = "",
    val city: String = "",
    val locality: String = "",
    val hoursText: String = "Mon–Sat · 9am – 6pm",
    val returnPolicy: String = "",
    val invoiceAvailable: Boolean = false,
    val registrationNumber: String = "",
    val yearEstablished: String = "",
    val legalEntityType: String = "",
    val vatOrTaxId: String = "",
    val businessAddress: String = "",
    val websiteOrHandle: String = "",
    val seoSlug: String = "",
    val serviceTags: List<String> = emptyList(),
    val bannerUrl: String = "",
    val logoUrl: String = "",
    val active: Boolean = true,
    val planTier: String = MonetizationPlan.PRO_BUSINESS.name,
    val verified: Boolean = false,
    val ratingAverage: Double = 0.0,
    val reviewCount: Int = 0,
    val positiveCount: Int = 0,
    val negativeCount: Int = 0,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @ServerTimestamp val lastSeenAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: ListingCategory get() = safeEnum(categoryFocus, ListingCategory.SERVICES)
    val planEnum: MonetizationPlan get() = safeEnum(planTier, MonetizationPlan.PRO_BUSINESS)
    val effectiveLastSeen: Timestamp? get() = lastSeenAt ?: updatedAt ?: createdAt
    val establishedLabel: String
        get() = yearEstablished.trim().takeIf {
            it.length == 4 && BusinessRegistrationHelper.isValidEstablishedYear(it)
        }?.let { "Est. $it" }.orEmpty()
    val hasRegistrationDetails: Boolean
        get() = registrationNumber.isNotBlank() ||
            yearEstablished.isNotBlank() ||
            legalEntityType.isNotBlank() ||
            vatOrTaxId.isNotBlank() ||
            businessAddress.isNotBlank()
    val displayPickupAddress: String
        get() = businessAddress.trim().ifBlank { formattedLocation }
    val formattedLocation: String
        get() = MarketplaceRegions.formatLocationLine(
            countryCode = countryCode,
            countryName = countryName,
            state = state,
            city = city,
            locality = locality,
            fallbackLocation = neighborhood
        )
    val shortLocation: String
        get() = MarketplaceRegions.formatShortLocation(
            countryCode = countryCode,
            countryName = countryName,
            city = city,
            locality = locality,
            fallbackLocation = neighborhood
        )
}

@Keep
@IgnoreExtraProperties
data class Listing(
    @DocumentId val id: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val sellerAccountType: String = AccountType.PERSONAL.name,
    val businessId: String? = null,
    val title: String = "",
    val description: String = "",
    val category: String = ListingCategory.PRODUCTS.name,
    val condition: String = "",
    val price: Double = 0.0,
    val previousPrice: Double? = null,
    val priceType: String = PriceType.FIXED.name,
    val currencyCode: String = MarketplaceRegions.defaultCountry().currencyCode,
    val locationName: String = "",
    val countryCode: String = "",
    val countryName: String = "",
    val state: String = "",
    val city: String = "",
    val locality: String = "",
    val attributes: Map<String, String> = emptyMap(),
    val tags: List<String> = emptyList(),
    val photoUrls: List<String> = emptyList(),
    val safeZoneName: String = "",
    val buyerProtectionEnabled: Boolean = true,
    val seoSlug: String = "",
    val promotionTier: String = PromotionTier.NONE.name,
    val promoted: Boolean = false,
    val premiumPaymentMode: String = PremiumPaymentMode.NONE.name,
    val oneTimePaidAmount: Double = 0.0,
    val status: String = ListingStatus.ACTIVE.name,
    // Legacy inquiry counter retained for old documents; do not use it for popularity ranking.
    val inquiriesCount: Long = 0L,
    // Incremented only atomically with creation of a buyer's first conversation for this listing.
    val verifiedInquiryCount: Long = 0L,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val sellerVerified: Boolean = false,
    val sellerRating: Double = 0.0,
    val sellerReviewCount: Int = 0,
    val sellerShowLastSeen: Boolean = true,
    val sellerLastSeenAt: Timestamp? = null,
    val expiresAt: Timestamp? = null,
    val carryability: String = CarryabilityTier.NONE.name,
    val estimatedDimensions: String = "",
    val garageSaleTag: String = "",
    val garageSaleWindow: String = "",
    val availableCount: Int = 1,
    val boostGuaranteeCredits: Long = 0L,
    val boostGuaranteeExpiresAt: Timestamp? = null,
    val boostGuaranteeRefunded: Boolean = false,
    val postedFromCountryCode: String = "",
    val sellerHomeCountryCode: String = "",
    val originConfidence: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val hasPriceDrop: Boolean
        get() = previousPrice != null &&
            previousPrice.isFinite() &&
            price.isFinite() &&
            previousPrice > price &&
            price > 0.0 &&
            priceTypeEnum != PriceType.FREE
    val priceDropPercent: Int
        get() {
            val prev = previousPrice ?: return 0
            if (!hasPriceDrop || prev <= 0.0) return 0
            return (((prev - price) / prev) * 100.0).toInt().coerceIn(1, 99)
        }
    val categoryEnum: ListingCategory get() = safeEnum(category, ListingCategory.PRODUCTS)
    val categorySelection: CategorySelection get() = MarketplaceCategories.fromAttributes(attributes)
    val categoryBreadcrumb: String
        get() = categorySelection.formatBreadcrumb().ifBlank { categoryEnum.label }
    val displayAttributes: Map<String, String>
        get() = MarketplaceCategories.stripCategoryAttributes(attributes)
            .filterKeys { it != ConditionWordingAudit.ATTR_VISUAL_AI_CHECK && it !in StudentListingMeta.INTERNAL_KEYS }
    val visualAiCheckNote: String
        get() = attributes[ConditionWordingAudit.ATTR_VISUAL_AI_CHECK].orEmpty()
    val effectiveCondition: String
        get() = condition.ifBlank { attributes["condition"].orEmpty() }
    val priceTypeEnum: PriceType get() = safeEnum(priceType, PriceType.FIXED)
    val promotionTierEnum: PromotionTier get() = safeEnum(promotionTier, PromotionTier.NONE)
    val premiumPaymentModeEnum: PremiumPaymentMode get() = safeEnum(premiumPaymentMode, PremiumPaymentMode.NONE)
    val statusEnum: ListingStatus get() = safeEnum(status, ListingStatus.ACTIVE)
    val carryabilityEnum: CarryabilityTier get() = safeEnum(carryability, CarryabilityTier.NONE)
    val hasCarryabilityBadge: Boolean get() = carryabilityEnum != CarryabilityTier.NONE
    val hasGarageSale: Boolean get() = garageSaleTag.isNotBlank()
    val effectiveAvailableCount: Int
        get() = if (statusEnum == ListingStatus.SOLD) 0 else availableCount.coerceAtLeast(1)
    val expiresAtMillis: Long?
        get() = expiresAt?.toEpochMillis()
    val boostGuaranteeExpiresAtMillis: Long?
        get() = boostGuaranteeExpiresAt?.toEpochMillis()
    val isGuaranteedCreditBoostActive: Boolean
        get() = promoted && boostGuaranteeCredits > 0L && !boostGuaranteeRefunded
    fun isEligibleForGuaranteeRefund(nowMillis: Long = System.currentTimeMillis()): Boolean =
        BoostGuaranteePolicy.isEligibleForRefund(this, nowMillis)
    fun effectiveStatusEnum(nowMillis: Long = System.currentTimeMillis()): ListingStatus {
        val base = statusEnum
        val expMs = expiresAt?.toEpochMillis()
        return if (
            (base == ListingStatus.ACTIVE || base == ListingStatus.PAUSED) &&
            expMs != null &&
            expMs <= nowMillis
        ) {
            ListingStatus.EXPIRED
        } else {
            base
        }
    }
    val sellerAccountTypeEnum: AccountType get() = safeEnum(sellerAccountType, AccountType.PERSONAL)
    val effectiveCurrencyCode: String
        get() = resolveEffectiveCurrencyCode(currencyCode, countryCode)
    val listingIntentEnum: ListingIntent
        get() = safeEnum(attributes[StudentListingMeta.ATTR_LISTING_INTENT].orEmpty(), ListingIntent.OFFER)
    val isWantedPost: Boolean get() = listingIntentEnum == ListingIntent.WANTED
    val exchangeModeEnum: ExchangeMode
        get() = when {
            priceTypeEnum == PriceType.FREE -> ExchangeMode.FREE
            else -> safeEnum(attributes[StudentListingMeta.ATTR_EXCHANGE_MODE].orEmpty(), ExchangeMode.SALE)
        }
    val campusTag: String get() = attributes[StudentListingMeta.ATTR_CAMPUS_TAG].orEmpty().trim()
    val pickupByLabel: String get() = attributes[StudentListingMeta.ATTR_PICKUP_BY].orEmpty().trim()
    val formattedPrice: String get() {
        val base = formatListingPrice(price, priceTypeEnum, effectiveCurrencyCode, countryCode)
        return when {
            isWantedPost && price > 0.0 -> "Up to $base"
            isWantedPost -> "Wanted"
            exchangeModeEnum == ExchangeMode.SWAP && price <= 0.0 -> "Swap / Trade"
            exchangeModeEnum == ExchangeMode.LOAN && price <= 0.0 -> "Borrow / Loan"
            else -> base
        }
    }
    val formattedPostedDate: String get() = formatPostedDate(createdAt)
    val formattedLocation: String
        get() = MarketplaceRegions.formatLocationLine(
            countryCode = countryCode,
            countryName = countryName,
            state = state,
            city = city,
            locality = locality,
            fallbackLocation = locationName
        )
    val shortLocation: String
        get() = MarketplaceRegions.formatShortLocation(
            countryCode = countryCode,
            countryName = countryName,
            city = city,
            locality = locality,
            fallbackLocation = locationName
        )

    fun assessCrossBorder(businessPage: BusinessPage? = null): CrossBorderAssessment =
        CrossBorderHelper.assess(this, businessPage)
}

enum class OriginConfidence {
    GPS,
    SIM_NETWORK,
    LOCALE,
    UNVERIFIED;

    val buyerLabel: String
        get() = when (this) {
            GPS -> "Location signal"
            SIM_NETWORK -> "Regional network signal"
            LOCALE -> "Device region signal"
            UNVERIFIED -> "Account region"
        }
}

enum class CrossBorderSeverity {
    NONE,
    NOTICE,
    WARNING
}

data class CrossBorderAssessment(
    val severity: CrossBorderSeverity,
    val listingCountryCode: String = "",
    val sellerCountryCode: String = "",
    val confidence: OriginConfidence = OriginConfidence.UNVERIFIED,
    val isVerifiedLocalBusiness: Boolean = false
) {
    val shouldWarnBuyer: Boolean get() = severity != CrossBorderSeverity.NONE

    val listingCountryName: String
        get() = MarketplaceRegions.findCountry(listingCountryCode)?.name
            ?: listingCountryCode.ifBlank { "this country" }

    val sellerCountryName: String
        get() = MarketplaceRegions.findCountry(sellerCountryCode)?.name
            ?: sellerCountryCode.ifBlank { "another country" }

    val badgeText: String
        get() = when {
            severity == CrossBorderSeverity.NONE -> ""
            isVerifiedLocalBusiness -> "Cross-border HQ"
            severity == CrossBorderSeverity.WARNING -> {
                val shortCode = sellerCountryCode.ifBlank { "" }
                if (shortCode.isNotBlank()) "Posted from $shortCode" else "Different country"
            }
            else -> "Cross-border seller"
        }

    val bannerTitle: String
        get() = when {
            isVerifiedLocalBusiness -> "Headquartered outside $listingCountryName"
            severity == CrossBorderSeverity.WARNING -> "Cross-border listing notice"
            else -> "Seller account registered in $sellerCountryName"
        }

    val bannerBody: String
        get() = when {
            isVerifiedLocalBusiness ->
                "Listed in $listingCountryName by a verified business with a registered local address. Origin signal indicates $sellerCountryName."
            severity == CrossBorderSeverity.WARNING ->
                "Listed in $listingCountryName · Seller appears to be in $sellerCountryName (${confidence.buyerLabel})."
            else ->
                "Listed in $listingCountryName · Seller profile is registered in $sellerCountryName."
        }
}

object CrossBorderHelper {
    fun assess(listing: Listing, businessPage: BusinessPage? = null): CrossBorderAssessment {
        val listingCC = listing.countryCode.trim().uppercase(Locale.US)
        if (listingCC.isEmpty()) return CrossBorderAssessment(CrossBorderSeverity.NONE)

        val postedCC = listing.postedFromCountryCode.trim().uppercase(Locale.US)
        val sellerHomeCC = listing.sellerHomeCountryCode.trim().uppercase(Locale.US)
        val confidence = safeEnum(listing.originConfidence, OriginConfidence.UNVERIFIED)

        val isVerifiedLocalBiz = businessPage != null &&
            businessPage.verified &&
            businessPage.businessAddress.isNotBlank() &&
            businessPage.countryCode.equals(listingCC, ignoreCase = true)

        return when {
            postedCC.isNotEmpty() && postedCC != listingCC -> CrossBorderAssessment(
                severity = if (isVerifiedLocalBiz) CrossBorderSeverity.NOTICE else CrossBorderSeverity.WARNING,
                listingCountryCode = listingCC,
                sellerCountryCode = postedCC,
                confidence = if (confidence == OriginConfidence.UNVERIFIED) OriginConfidence.LOCALE else confidence,
                isVerifiedLocalBusiness = isVerifiedLocalBiz
            )
            sellerHomeCC.isNotEmpty() && sellerHomeCC != listingCC -> CrossBorderAssessment(
                severity = if (isVerifiedLocalBiz) CrossBorderSeverity.NONE else CrossBorderSeverity.NOTICE,
                listingCountryCode = listingCC,
                sellerCountryCode = sellerHomeCC,
                confidence = OriginConfidence.UNVERIFIED,
                isVerifiedLocalBusiness = isVerifiedLocalBiz
            )
            else -> CrossBorderAssessment(CrossBorderSeverity.NONE)
        }
    }
}

@Keep
@IgnoreExtraProperties
data class ListingComment(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val text: String = "",
    val commentKind: String = "QUESTION",
    val rating: Int? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProfileReview(
    @DocumentId val id: String = "",
    val targetUserId: String = "",
    val reviewerId: String = "",
    val reviewerName: String = "",
    val orderId: String = "",
    val reviewRole: String = ReviewRole.SELLER_REVIEW.name,
    val rating: Int = 5,
    val sentiment: String = ReviewSentiment.POSITIVE.name,
    val reasonTag: String = "",
    val comment: String = "",
    val listingTitle: String = "",
    val sellerReply: String = "",
    val sellerReplyAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val reviewRoleEnum: ReviewRole get() = safeEnum(reviewRole, ReviewRole.SELLER_REVIEW)
    val sentimentEnum: ReviewSentiment get() = safeEnum(sentiment, ReviewSentiment.POSITIVE)
    val reasonTagEnum: ReviewReasonTag? get() = ReviewReasonTag.fromRaw(reasonTag)
    val hasSellerReply: Boolean get() = sellerReply.isNotBlank()
}

data class EffectiveRatingSummary(
    val ratingAverage: Double,
    val reviewCount: Int,
    val positiveCount: Int,
    val negativeCount: Int
)

/**
 * Prefers live observed review documents whenever they are available and at least as fresh as
 * the stored aggregate counters (so Cloud mode shows real ratings without weakening Firestore
 * rules that prevent clients from editing aggregate fields on sellers/businesses/listings).
 * Falls back to stored aggregates when reviews are empty or truncated below the stored count.
 */
fun computeEffectiveRatingSummary(
    storedRating: Double,
    storedReviewCount: Int,
    storedPositiveCount: Int,
    storedNegativeCount: Int,
    liveReviews: List<ProfileReview>
): EffectiveRatingSummary {
    if (liveReviews.isNotEmpty() && liveReviews.size >= storedReviewCount) {
        val pos = liveReviews.count { it.sentimentEnum == ReviewSentiment.POSITIVE }
        val neg = liveReviews.count { it.sentimentEnum == ReviewSentiment.NEGATIVE }
        return EffectiveRatingSummary(
            ratingAverage = liveReviews.map { it.rating }.average(),
            reviewCount = liveReviews.size,
            positiveCount = pos,
            negativeCount = neg
        )
    }
    return EffectiveRatingSummary(
        ratingAverage = storedRating,
        reviewCount = storedReviewCount,
        positiveCount = storedPositiveCount,
        negativeCount = storedNegativeCount
    )
}

data class ComparablePriceGuidance(
    val sampleCount: Int,
    val minComparablesNeeded: Int = ComparablePriceCalculator.MIN_COMPARABLES,
    val isReliable: Boolean,
    val currencyCode: String,
    val scopeLabel: String,
    val lowPrice: Double? = null,
    val medianPrice: Double? = null,
    val highPrice: Double? = null,
    val disclaimer: String
)

object ComparablePriceCalculator {
    const val MIN_COMPARABLES: Int = 5

    fun calculate(
        allListings: List<Listing>,
        category: ListingCategory,
        currencyCode: String,
        level2Category: String = "",
        condition: String = "",
        excludeListingId: String? = null
    ): ComparablePriceGuidance {
        val targetCurrency = currencyCode.trim().uppercase(Locale.US).ifBlank { "USD" }
        val baseMatches = allListings.filter { item ->
            item.id != excludeListingId &&
                (item.effectiveStatusEnum() == ListingStatus.ACTIVE || item.effectiveStatusEnum() == ListingStatus.RESERVED) &&
                item.categoryEnum == category &&
                item.effectiveCurrencyCode.equals(targetCurrency, ignoreCase = true) &&
                item.priceTypeEnum != PriceType.FREE &&
                item.price > 0.0
        }

        val cleanL2 = level2Category.trim()
        val l2Matches = if (cleanL2.isNotBlank()) {
            baseMatches.filter {
                it.categorySelection.level2.equals(cleanL2, ignoreCase = true)
            }
        } else {
            emptyList()
        }

        val cleanCond = condition.trim()
        val condMatches = if (cleanCond.isNotBlank() && l2Matches.size >= MIN_COMPARABLES) {
            l2Matches.filter { it.effectiveCondition.equals(cleanCond, ignoreCase = true) }
        } else {
            emptyList()
        }

        val (selectedPool, scopeLabel) = when {
            condMatches.size >= MIN_COMPARABLES -> condMatches to "$cleanL2 ($cleanCond)"
            l2Matches.size >= MIN_COMPARABLES -> l2Matches to cleanL2
            else -> baseMatches to category.label
        }

        val sortedPrices = selectedPool.map { it.price }.sorted()
        if (sortedPrices.size < MIN_COMPARABLES) {
            return ComparablePriceGuidance(
                sampleCount = sortedPrices.size,
                minComparablesNeeded = MIN_COMPARABLES,
                isReliable = false,
                currencyCode = targetCurrency,
                scopeLabel = scopeLabel,
                disclaimer = "Not enough comparable listings yet (${sortedPrices.size} of $MIN_COMPARABLES needed in $targetCurrency). Set a price based on condition and local demand."
            )
        }

        val p25 = percentile(sortedPrices, 0.25)
        val median = percentile(sortedPrices, 0.50)
        val p75 = percentile(sortedPrices, 0.75)
        return ComparablePriceGuidance(
            sampleCount = sortedPrices.size,
            minComparablesNeeded = MIN_COMPARABLES,
            isReliable = true,
            currencyCode = targetCurrency,
            scopeLabel = scopeLabel,
            lowPrice = p25,
            medianPrice = median,
            highPrice = p75,
            disclaimer = "Indicative range based on ${sortedPrices.size} local listings in $scopeLabel — not a guaranteed market price."
        )
    }

    internal fun percentile(sorted: List<Double>, p: Double): Double {
        if (sorted.isEmpty()) return 0.0
        if (sorted.size == 1) return sorted.first()
        val clamped = if (p.isFinite()) p.coerceIn(0.0, 1.0) else 0.0
        val index = clamped * (sorted.size - 1)
        val lower = kotlin.math.floor(index).toInt()
        val upper = kotlin.math.ceil(index).toInt()
        if (lower == upper) return sorted[lower]
        val fraction = index - lower
        return sorted[lower] + (sorted[upper] - sorted[lower]) * fraction
    }
}

enum class PhotoQualitySeverity {
    OK,
    WARNING,
    CRITICAL
}

data class PhotoQualityIssue(
    val slotIndex: Int,
    val code: String,
    val message: String,
    val severity: PhotoQualitySeverity
)

data class OnDevicePhotoReport(
    val slotIndex: Int,
    val width: Int,
    val height: Int,
    val sharpnessScore: Double,
    val meanBrightness: Double,
    val sha256: String,
    val dHash: Long,
    val issues: List<PhotoQualityIssue>
) {
    val hasIssues: Boolean get() = issues.isNotEmpty()
    val isBlurry: Boolean get() = issues.any { it.code == "BLURRY" }
    val isDuplicate: Boolean get() = issues.any { it.code == "EXACT_DUPLICATE" || it.code == "NEAR_DUPLICATE" || it.code == "EXISTING_LISTING_DUPLICATE" }
}

data class AiPhotoGuidanceItem(
    val slotIndex: Int,
    val clarity: String,
    val isSuitable: Boolean,
    val suggestion: String
)

data class AiPhotoAssistanceResult(
    val overallSummary: String,
    val isClean: Boolean,
    val hasWatermarkOrStockRisk: Boolean = false,
    val prohibitedSignal: String = "",
    val itemNotes: List<AiPhotoGuidanceItem> = emptyList(),
    val recommendedTips: List<String> = emptyList()
)

enum class ModerationRiskLevel {
    SAFE,
    CAUTION,
    HIGH_RISK
}

data class ModerationTriageOutcome(
    val riskLevel: ModerationRiskLevel,
    val reasons: List<String> = emptyList(),
    val recommendedStatus: ListingStatus = ListingStatus.ACTIVE,
    val summary: String = ""
) {
    val requiresHumanReview: Boolean get() = recommendedStatus == ListingStatus.PENDING
}

@Keep
@IgnoreExtraProperties
data class SavedListing(
    @DocumentId val id: String = "",
    val userId: String = "",
    val listingId: String = "",
    val title: String = "",
    val price: Double = 0.0,
    val priceType: String = PriceType.FIXED.name,
    val currencyCode: String = MarketplaceRegions.defaultCountry().currencyCode,
    val category: String = ListingCategory.PRODUCTS.name,
    val sellerName: String = "",
    val locationName: String = "",
    val countryCode: String = "",
    val countryName: String = "",
    val state: String = "",
    val city: String = "",
    val locality: String = "",
    @ServerTimestamp val savedAt: Timestamp? = null
) {
    val categoryEnum: ListingCategory get() = safeEnum(category, ListingCategory.PRODUCTS)
    val priceTypeEnum: PriceType get() = safeEnum(priceType, PriceType.FIXED)
    val effectiveCurrencyCode: String
        get() = resolveEffectiveCurrencyCode(currencyCode, countryCode)
    val formattedPrice: String get() = formatListingPrice(price, priceTypeEnum, effectiveCurrencyCode, countryCode)
    val shortLocation: String
        get() = MarketplaceRegions.formatShortLocation(
            countryCode = countryCode,
            countryName = countryName,
            city = city,
            locality = locality,
            fallbackLocation = locationName
        )
}

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val listingTitle: String = "",
    val listingPriceLabel: String = "",
    val listingCategory: String = ListingCategory.PRODUCTS.name,
    val sellerId: String = "",
    val sellerName: String = "",
    val buyerId: String = "",
    val buyerName: String = "",
    val participantUids: List<String> = emptyList(),
    val lastMessageText: String = "",
    val lastSenderId: String = "",
    val offerAmount: Double? = null,
    val buyerUnreadCount: Int = 0,
    val sellerUnreadCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: ListingCategory get() = safeEnum(listingCategory, ListingCategory.PRODUCTS)

    fun unreadCountFor(uid: String): Int = when (uid) {
        buyerId -> buyerUnreadCount
        sellerId -> sellerUnreadCount
        else -> 0
    }
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val offerPrice: Double? = null,
    val photoUrl: String = "",
    val participantUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SafetyReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = ReportTargetType.LISTING.name,
    val targetId: String = "",
    val targetLabel: String = "",
    val reason: String = ReportReason.SCAM_PHISHING.name,
    val details: String = "",
    val status: String = "OPEN",
    val reviewedBy: String = "",
    val resolutionNote: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BlockedUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val blockedUserId: String = "",
    val blockedName: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VerificationRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val requestedMethod: String = VerificationMethodOption.ID_DOCUMENT.name,
    val submittedNote: String = "",
    val countryCode: String = "",
    val status: String = "PENDING_REVIEW",
    val reviewedBy: String = "",
    val decisionNote: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CheckoutReceipt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemType: String = CheckoutItemType.PLAN_UPGRADE.name,
    val itemLabel: String = "",
    val listingId: String? = null,
    val amount: Double = 0.0,
    val currencyCode: String = MarketplaceRegions.defaultCountry().currencyCode,
    val formattedTotal: String = "",
    val paymentMethodLabel: String = "",
    val status: String = "PENDING_PAYMENT_VERIFICATION",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    companion object {
        // Must stay <= 60 chars to satisfy firestore.rules checkout paymentMethodLabel validation.
        const val PENDING_BILLING_LABEL = "Pending Verification · Lemon Squeezy (Planned)"
    }
}

@Keep
@IgnoreExtraProperties
data class EscrowOrder(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val listingTitle: String = "",
    val buyerId: String = "",
    val buyerName: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val participantUids: List<String> = emptyList(),
    val amount: Double = 0.0,
    val currencyCode: String = MarketplaceRegions.defaultCountry().currencyCode,
    val formattedAmount: String = "",
    val safeZoneName: String = "",
    val status: String = EscrowStatus.ESCROW_HELD.name,
    val handoffPin: String = "",
    val handoffPinRequired: Boolean = false,
    val disputeReason: String = "",
    val disputeResolutionNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: EscrowStatus get() = safeEnum(status, EscrowStatus.ESCROW_HELD)
    val effectiveRequiresPin: Boolean get() = handoffPinRequired || handoffPin.isNotBlank()
}

package com.example.model

import java.util.Locale

enum class DistanceUnit(val label: String, val shortLabel: String) {
    AUTO("Auto (region)", "auto"),
    KM("Kilometers", "km"),
    MI("Miles", "mi");

    fun usesKilometers(countryCode: String?): Boolean = when (this) {
        AUTO -> MarketplaceRegions.usesKilometers(countryCode)
        KM -> true
        MI -> false
    }

    companion object {
        fun fromStored(raw: String?): DistanceUnit =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: AUTO
    }
}

enum class CardDensity(val label: String) {
    COZY("Cozy"),
    COMPACT("Compact");

    companion object {
        fun fromStored(raw: String?): CardDensity =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: COZY
    }
}

enum class DiscoverLayoutMode(val label: String) {
    LIST("List"),
    GRID("Grid");

    companion object {
        fun fromStored(raw: String?): DiscoverLayoutMode =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: LIST
    }
}

data class NotificationPrefs(
    val messagesEnabled: Boolean = true,
    val offersEnabled: Boolean = true,
    val priceDropsEnabled: Boolean = true,
    val followedSellersEnabled: Boolean = true,
    val meetupRemindersEnabled: Boolean = true,
    val listingExpiryEnabled: Boolean = true,
    val quietHoursEnabled: Boolean = false,
    val quietStartHour: Int = 22,
    val quietEndHour: Int = 8
) {
    fun allowsKind(kind: NotificationKind): Boolean = when (kind) {
        NotificationKind.MESSAGE -> messagesEnabled
        NotificationKind.OFFER -> offersEnabled
        NotificationKind.ORDER_UPDATE, NotificationKind.DISPUTE -> meetupRemindersEnabled
        NotificationKind.PRICE_DROP -> priceDropsEnabled
        NotificationKind.FOLLOWED_SELLER -> followedSellersEnabled
        NotificationKind.EXPIRING_LISTING -> listingExpiryEnabled
        NotificationKind.VERIFICATION -> true
    }

    fun isWithinQuietHours(hourOfDay: Int): Boolean {
        if (!quietHoursEnabled) return false
        val h = ((hourOfDay % 24) + 24) % 24
        val start = ((quietStartHour % 24) + 24) % 24
        val end = ((quietEndHour % 24) + 24) % 24
        if (start == end) return false
        return if (start < end) {
            h in start until end
        } else {
            h >= start || h < end
        }
    }

    val quietHoursLabel: String
        get() = String.format(Locale.US, "%02d:00–%02d:00", quietStartHour.coerceIn(0, 23), quietEndHour.coerceIn(0, 23))

    val enabledTopicsCount: Int
        get() = listOf(
            messagesEnabled,
            offersEnabled,
            priceDropsEnabled,
            followedSellersEnabled,
            meetupRemindersEnabled,
            listingExpiryEnabled
        ).count { it }
}

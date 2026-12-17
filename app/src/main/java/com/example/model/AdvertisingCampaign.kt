package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AdPlacement(val label: String) {
    HOMEPAGE_HERO("Homepage hero banner"),
    HOMEPAGE_SPONSORED("Homepage sponsored section"),
    CATEGORY_BANNER("Category banner"),
    CATEGORY_FEED("Sponsored category feed")
}

enum class AdCampaignStatus(val label: String) {
    SUBMITTED("Submitted for review"),
    PAYMENT_PENDING("Awaiting payment"),
    LIVE("Live"),
    PAUSED("Paused"),
    REJECTED("Rejected"),
    COMPLETED("Completed")
}

enum class AdPaymentStatus(val label: String) {
    UNQUOTED("Not quoted"),
    AWAITING_MANUAL_CONFIRMATION("Awaiting payment verification"),
    VERIFIED("Payment verified"),
    REJECTED("Payment rejected"),
    REFUNDED("Refunded")
}

data class AdCampaignDraft(
    val businessName: String,
    val headline: String,
    val description: String,
    val imageUrl: String,
    val destinationUrl: String,
    val placements: List<String>,
    val categoryTargets: List<String>,
    val countryCode: String,
    val state: String,
    val city: String,
    val locality: String,
    val requestedDurationDays: Int
)

@Keep
@IgnoreExtraProperties
data class AdvertisingCampaign(
    @DocumentId val id: String = "",
    val advertiserId: String = "",
    val advertiserName: String = "",
    val businessName: String = "",
    val headline: String = "",
    val description: String = "",
    val imageUrl: String = "",
    val destinationUrl: String = "",
    val placements: List<String> = emptyList(),
    val categoryTargets: List<String> = emptyList(),
    val countryCode: String = "",
    val state: String = "",
    val city: String = "",
    val locality: String = "",
    val requestedDurationDays: Int = 7,
    val quotedPrice: Double = 0.0,
    val currencyCode: String = "",
    val paymentStatus: String = AdPaymentStatus.UNQUOTED.name,
    val status: String = AdCampaignStatus.SUBMITTED.name,
    val adminNotes: String = "",
    val reviewedBy: String = "",
    val startAt: Timestamp? = null,
    val endAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: AdCampaignStatus
        get() = AdCampaignStatus.entries.firstOrNull { it.name == status } ?: AdCampaignStatus.SUBMITTED

    val paymentStatusEnum: AdPaymentStatus
        get() = AdPaymentStatus.entries.firstOrNull { it.name == paymentStatus } ?: AdPaymentStatus.UNQUOTED

    val placementLabels: String
        get() = placements.mapNotNull { value ->
            AdPlacement.entries.firstOrNull { it.name == value }?.label
        }.joinToString(" · ").ifBlank { "Unspecified placement" }

    fun isCurrentlyLive(nowMillis: Long = System.currentTimeMillis()): Boolean =
        status == AdCampaignStatus.LIVE.name &&
            paymentStatus == AdPaymentStatus.VERIFIED.name &&
            startAt?.toDate()?.time?.let { it <= nowMillis } == true &&
            endAt?.toDate()?.time?.let { it > nowMillis } == true
}

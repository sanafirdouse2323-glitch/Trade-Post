package com.example.ui.screens

import com.example.model.AdCampaignStatus
import com.example.model.AdPaymentStatus
import com.example.model.AdvertisingCampaign
import com.example.model.EscrowOrder
import com.example.model.EscrowStatus
import com.example.model.ListingStatus
import com.example.model.SafetyReport
import com.example.model.VerificationRequest
import com.google.firebase.Timestamp
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Locale

enum class AdminConsoleTab(val label: String) {
    REPORTS("Reports"),
    VERIFICATIONS("Verifications"),
    DISPUTES("Disputes"),
    ADS("Ads");

    companion object {
        fun fromRouteArg(raw: String?): AdminConsoleTab =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: REPORTS
    }
}

enum class AdminReportStatusFilter(val label: String) {
    PENDING("Pending"),
    RESOLVED("Resolved"),
    DISMISSED("Dismissed"),
    ALL("All")
}

enum class AdminReportTargetFilter(val label: String) {
    ALL("All Types"),
    LISTING("Listings"),
    OTHER("Users / Chats")
}

enum class AdminVerificationStatusFilter(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
    ALL("All")
}

enum class AdminDisputeStatusFilter(val label: String) {
    DISPUTED("Disputed"),
    RESOLVED("Resolved"),
    ALL("All")
}

enum class AdminAdFilter(val label: String) {
    NEEDS_QUOTE("Needs Quote"),
    AWAITING_PAYMENT("Awaiting Payment"),
    LIVE("Live"),
    ALL("Past / All")
}

data class AdminKpiSummary(
    val pendingReports: Int = 0,
    val pendingVerifications: Int = 0,
    val openDisputes: Int = 0,
    val adRequests: Int = 0,
    val liveAds: Int = 0
) {
    val totalPending: Int
        get() = pendingReports + pendingVerifications + openDisputes + adRequests
}

internal object AdminTemplates {
    val reportPause = listOf(
        "Paused pending seller verification",
        "Potential policy issue — awaiting clarification",
        "Requested clearer photos and pricing details"
    )
    val reportExpire = listOf(
        "Removed for prohibited or unsafe item",
        "Confirmed scam or off-platform phishing",
        "Counterfeit or severely misrepresented listing"
    )
    val reportRestore = listOf(
        "Reviewed and confirmed compliant with guidelines",
        "Seller updated listing to meet policies"
    )
    val reportResolve = listOf(
        "Reviewed & actioned by moderator",
        "Warned user and logged account note",
        "Duplicate report — already resolved"
    )
    val reportDismiss = listOf(
        "No policy violation found",
        "Insufficient evidence to action",
        "Listing already removed by seller"
    )

    val verificationApprove = listOf(
        "Approved by moderator — documentation verified",
        "University / business email verified"
    )
    val verificationReject = listOf(
        "Rejected — insufficient documentation",
        "Image or document details unreadable",
        "Submitted details do not match profile"
    )

    val disputeComplete = listOf(
        "Resolved in favor of completion after review",
        "Confirmed meetup handoff completed as agreed"
    )
    val disputeCancel = listOf(
        "Order cancelled after moderator dispute review",
        "Item not as described or meetup failed"
    )

    val adQuotePresets = listOf("50", "100", "250", "500")
    val adNoteTemplates = listOf(
        "Please pay via approved invoice link and reply with reference.",
        "Campaign approved for quote. Placement reserves once verified.",
        "Please provide high-contrast https:// banner artwork before launch."
    )
    val adPauseTemplates = listOf(
        "Paused at advertiser request",
        "Paused to update artwork or landing URL"
    )
    val adRejectTemplates = listOf(
        "Rejected — creative does not meet ad policy",
        "Rejected — destination URL failed safety review",
        "Rejected — unavailable placement dates"
    )
}

internal sealed interface AdminActionDialogState {
    data class ReportModeration(
        val report: SafetyReport,
        val title: String,
        val subtitle: String,
        val confirmLabel: String,
        val isDestructive: Boolean,
        val templates: List<String>,
        val listingStatus: ListingStatus? = null,
        val reportNextStatus: String = "RESOLVED"
    ) : AdminActionDialogState

    data class VerificationDecision(
        val request: VerificationRequest,
        val approve: Boolean
    ) : AdminActionDialogState

    data class DisputeResolution(
        val order: EscrowOrder,
        val nextStatus: EscrowStatus
    ) : AdminActionDialogState

    data class AdPause(
        val campaign: AdvertisingCampaign
    ) : AdminActionDialogState

    data class AdReject(
        val campaign: AdvertisingCampaign
    ) : AdminActionDialogState
}

fun isPendingSafetyReport(report: SafetyReport): Boolean =
    report.status in setOf("OPEN", "SUBMITTED", "UNDER_REVIEW")

fun isPendingVerification(request: VerificationRequest): Boolean =
    request.status == "PENDING_REVIEW"

fun isActionableAdRequest(campaign: AdvertisingCampaign): Boolean =
    campaign.status == AdCampaignStatus.SUBMITTED.name ||
        campaign.status == AdCampaignStatus.PAYMENT_PENDING.name

fun isSafeHttpsUrl(rawUrl: String): Boolean {
    val trimmed = rawUrl.trim()
    if (trimmed.isEmpty() || !trimmed.startsWith("https://", ignoreCase = true)) return false
    return runCatching {
        val uri = URI(trimmed)
        uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()
    }.getOrDefault(false)
}

fun isSafeAdImageRef(rawRef: String): Boolean {
    val trimmed = rawRef.trim()
    if (trimmed.isEmpty() || trimmed.contains(' ')) return false
    if (trimmed.startsWith("https://") && isSafeHttpsUrl(trimmed) && trimmed.length in 9..2048) {
        return true
    }
    val validPrefix = trimmed.startsWith("data:image/webp;base64,") ||
        trimmed.startsWith("data:image/jpeg;base64,") ||
        trimmed.startsWith("data:image/png;base64,")
    return validPrefix && trimmed.length in 30..140_000
}

private val adminTimestampFormatter = ThreadLocal<Pair<Locale, SimpleDateFormat>>()

fun formatAdminTimestamp(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return ""
    val locale = Locale.getDefault()
    val cached = adminTimestampFormatter.get()
    val formatter = if (cached != null && cached.first == locale) {
        cached.second
    } else {
        SimpleDateFormat("dd MMM yyyy, HH:mm", locale).also {
            adminTimestampFormatter.set(locale to it)
        }
    }
    return formatter.format(date)
}

fun formatAdminWaitingAge(
    timestamp: Timestamp?,
    nowMillis: Long = System.currentTimeMillis()
): String {
    val createdMillis = timestamp?.toDate()?.time ?: return ""
    val diffMillis = (nowMillis - createdMillis).coerceAtLeast(0L)
    val minutes = diffMillis / 60_000L
    val hours = minutes / 60L
    val days = hours / 24L
    return when {
        days >= 1L -> "Waiting ${days}d"
        hours >= 1L -> "Waiting ${hours}h"
        minutes >= 1L -> "Waiting ${minutes}m"
        else -> "Just submitted"
    }
}

fun computeAdminKpiSummary(
    reports: List<SafetyReport>,
    verifications: List<VerificationRequest>,
    orders: List<EscrowOrder>,
    campaigns: List<AdvertisingCampaign>
): AdminKpiSummary = AdminKpiSummary(
    pendingReports = reports.count(::isPendingSafetyReport),
    pendingVerifications = verifications.count(::isPendingVerification),
    openDisputes = orders.count { it.statusEnum == EscrowStatus.DISPUTED },
    adRequests = campaigns.count(::isActionableAdRequest),
    liveAds = campaigns.count { it.status == AdCampaignStatus.LIVE.name }
)

fun filterAdminReports(
    reports: List<SafetyReport>,
    statusFilter: AdminReportStatusFilter,
    targetFilter: AdminReportTargetFilter,
    query: String
): List<SafetyReport> {
    val q = query.trim().lowercase(Locale.ROOT)
    return reports.filter { report ->
        val statusMatch = when (statusFilter) {
            AdminReportStatusFilter.PENDING -> isPendingSafetyReport(report)
            AdminReportStatusFilter.RESOLVED -> report.status.equals("RESOLVED", ignoreCase = true)
            AdminReportStatusFilter.DISMISSED -> report.status.equals("DISMISSED", ignoreCase = true)
            AdminReportStatusFilter.ALL -> true
        }
        val targetMatch = when (targetFilter) {
            AdminReportTargetFilter.ALL -> true
            AdminReportTargetFilter.LISTING -> report.targetType.equals("LISTING", ignoreCase = true)
            AdminReportTargetFilter.OTHER -> !report.targetType.equals("LISTING", ignoreCase = true)
        }
        val queryMatch = q.isEmpty() || listOf(
            report.targetLabel,
            report.targetId,
            report.targetType,
            report.reason,
            report.details,
            report.reporterId,
            report.resolutionNote
        ).any { it.lowercase(Locale.ROOT).contains(q) }
        statusMatch && targetMatch && queryMatch
    }.sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
}

fun filterAdminVerifications(
    requests: List<VerificationRequest>,
    statusFilter: AdminVerificationStatusFilter,
    query: String
): List<VerificationRequest> {
    val q = query.trim().lowercase(Locale.ROOT)
    return requests.filter { req ->
        val statusMatch = when (statusFilter) {
            AdminVerificationStatusFilter.PENDING -> isPendingVerification(req)
            AdminVerificationStatusFilter.APPROVED -> req.status.contains("APPROV", ignoreCase = true)
            AdminVerificationStatusFilter.REJECTED -> req.status.contains("REJECT", ignoreCase = true)
            AdminVerificationStatusFilter.ALL -> true
        }
        val queryMatch = q.isEmpty() || listOf(
            req.userId,
            req.requestedMethod,
            req.countryCode,
            req.submittedNote,
            req.decisionNote,
            req.status
        ).any { it.lowercase(Locale.ROOT).contains(q) }
        statusMatch && queryMatch
    }.sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
}

fun filterAdminDisputes(
    orders: List<EscrowOrder>,
    statusFilter: AdminDisputeStatusFilter,
    query: String
): List<EscrowOrder> {
    val q = query.trim().lowercase(Locale.ROOT)
    return orders.filter { order ->
        val statusMatch = when (statusFilter) {
            AdminDisputeStatusFilter.DISPUTED -> order.statusEnum == EscrowStatus.DISPUTED
            AdminDisputeStatusFilter.RESOLVED -> order.statusEnum != EscrowStatus.DISPUTED
            AdminDisputeStatusFilter.ALL -> true
        }
        val queryMatch = q.isEmpty() || listOf(
            order.listingTitle,
            order.buyerName,
            order.sellerName,
            order.disputeReason,
            order.disputeResolutionNote,
            order.safeZoneName,
            order.id
        ).any { it.lowercase(Locale.ROOT).contains(q) }
        statusMatch && queryMatch
    }.sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
}

fun filterAdminCampaigns(
    campaigns: List<AdvertisingCampaign>,
    filter: AdminAdFilter,
    query: String
): List<AdvertisingCampaign> {
    val q = query.trim().lowercase(Locale.ROOT)
    return campaigns.filter { campaign ->
        val statusMatch = when (filter) {
            AdminAdFilter.NEEDS_QUOTE -> campaign.status == AdCampaignStatus.SUBMITTED.name
            AdminAdFilter.AWAITING_PAYMENT -> campaign.status == AdCampaignStatus.PAYMENT_PENDING.name ||
                campaign.paymentStatus == AdPaymentStatus.AWAITING_MANUAL_CONFIRMATION.name
            AdminAdFilter.LIVE -> campaign.status == AdCampaignStatus.LIVE.name
            AdminAdFilter.ALL -> true
        }
        val queryMatch = q.isEmpty() || listOf(
            campaign.headline,
            campaign.businessName,
            campaign.advertiserName,
            campaign.placementLabels,
            campaign.categoryTargets.joinToString(" "),
            campaign.countryCode,
            campaign.city,
            campaign.adminNotes
        ).any { it.lowercase(Locale.ROOT).contains(q) }
        statusMatch && queryMatch
    }.sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
}

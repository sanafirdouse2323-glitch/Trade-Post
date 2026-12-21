package com.example

import com.example.model.AdCampaignStatus
import com.example.model.AdPaymentStatus
import com.example.model.AdvertisingCampaign
import com.example.model.EscrowOrder
import com.example.model.EscrowStatus
import com.example.model.SafetyReport
import com.example.model.VerificationRequest
import com.example.ui.screens.AdminAdFilter
import com.example.ui.screens.AdminConsoleTab
import com.example.ui.screens.AdminDisputeStatusFilter
import com.example.ui.screens.AdminReportStatusFilter
import com.example.ui.screens.AdminReportTargetFilter
import com.example.ui.screens.AdminVerificationStatusFilter
import com.example.ui.screens.computeAdminKpiSummary
import com.example.ui.screens.filterAdminCampaigns
import com.example.ui.screens.filterAdminDisputes
import com.example.ui.screens.filterAdminReports
import com.example.ui.screens.filterAdminVerifications
import com.example.ui.screens.formatAdminWaitingAge
import com.example.ui.screens.isSafeAdImageRef
import com.example.ui.screens.isSafeHttpsUrl
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminConsoleTest {

    @Test
    fun kpiSummaryCountsOnlyPendingAndLiveItems() {
        val reports = listOf(
            SafetyReport(id = "r1", status = "OPEN"),
            SafetyReport(id = "r2", status = "UNDER_REVIEW"),
            SafetyReport(id = "r3", status = "RESOLVED")
        )
        val verifs = listOf(
            VerificationRequest(id = "v1", status = "PENDING_REVIEW"),
            VerificationRequest(id = "v2", status = "APPROVED")
        )
        val orders = listOf(
            EscrowOrder(id = "o1", status = EscrowStatus.DISPUTED.name),
            EscrowOrder(id = "o2", status = EscrowStatus.RELEASED.name)
        )
        val ads = listOf(
            AdvertisingCampaign(id = "a1", status = AdCampaignStatus.SUBMITTED.name),
            AdvertisingCampaign(id = "a2", status = AdCampaignStatus.PAYMENT_PENDING.name),
            AdvertisingCampaign(id = "a3", status = AdCampaignStatus.LIVE.name),
            AdvertisingCampaign(id = "a4", status = AdCampaignStatus.REJECTED.name)
        )

        val summary = computeAdminKpiSummary(reports, verifs, orders, ads)
        assertEquals(2, summary.pendingReports)
        assertEquals(1, summary.pendingVerifications)
        assertEquals(1, summary.openDisputes)
        assertEquals(2, summary.adRequests)
        assertEquals(1, summary.liveAds)
        assertEquals(6, summary.totalPending)
    }

    @Test
    fun filterReportsSupportsStatusTargetAndSearchWithoutCaps() {
        val manyReports = (1..10).map { idx ->
            SafetyReport(
                id = "r$idx",
                targetType = if (idx % 2 == 0) "LISTING" else "SELLER",
                targetLabel = if (idx == 10) "Vintage Camera" else "Item $idx",
                status = if (idx <= 8) "OPEN" else "DISMISSED"
            )
        }
        val allPending = filterAdminReports(
            manyReports,
            AdminReportStatusFilter.PENDING,
            AdminReportTargetFilter.ALL,
            ""
        )
        assertEquals(8, allPending.size)

        val listingOnly = filterAdminReports(
            manyReports,
            AdminReportStatusFilter.ALL,
            AdminReportTargetFilter.LISTING,
            "camera"
        )
        assertEquals(listOf("r10"), listingOnly.map { it.id })
    }

    @Test
    fun filterVerificationsAndDisputesMatchStatusAndQuery() {
        val verifs = listOf(
            VerificationRequest(id = "v1", userId = "alice", countryCode = "UK", status = "PENDING_REVIEW"),
            VerificationRequest(id = "v2", userId = "bob", countryCode = "DE", status = "APPROVED"),
            VerificationRequest(id = "v3", userId = "carol", countryCode = "US", status = "REJECTED")
        )
        assertEquals(
            listOf("v1"),
            filterAdminVerifications(verifs, AdminVerificationStatusFilter.PENDING, "uk").map { it.id }
        )
        assertEquals(
            listOf("v2"),
            filterAdminVerifications(verifs, AdminVerificationStatusFilter.APPROVED, "").map { it.id }
        )

        val orders = listOf(
            EscrowOrder(id = "o1", listingTitle = "Road Bike", buyerName = "Sam", status = EscrowStatus.DISPUTED.name),
            EscrowOrder(id = "o2", listingTitle = "Desk Lamp", buyerName = "Lee", status = EscrowStatus.RELEASED.name)
        )
        assertEquals(
            listOf("o1"),
            filterAdminDisputes(orders, AdminDisputeStatusFilter.DISPUTED, "bike").map { it.id }
        )
        assertEquals(
            listOf("o2"),
            filterAdminDisputes(orders, AdminDisputeStatusFilter.RESOLVED, "").map { it.id }
        )
    }

    @Test
    fun filterCampaignsSeparatesStagesAndHttpsGuardRejectsUnsafeUrls() {
        val campaigns = listOf(
            AdvertisingCampaign(id = "a1", headline = "Bakery Promo", status = AdCampaignStatus.SUBMITTED.name),
            AdvertisingCampaign(
                id = "a2",
                headline = "Coffee Deal",
                status = AdCampaignStatus.PAYMENT_PENDING.name,
                paymentStatus = AdPaymentStatus.AWAITING_MANUAL_CONFIRMATION.name
            ),
            AdvertisingCampaign(id = "a3", headline = "Bike Tuneup", status = AdCampaignStatus.LIVE.name)
        )
        assertEquals(listOf("a1"), filterAdminCampaigns(campaigns, AdminAdFilter.NEEDS_QUOTE, "bakery").map { it.id })
        assertEquals(listOf("a2"), filterAdminCampaigns(campaigns, AdminAdFilter.AWAITING_PAYMENT, "").map { it.id })
        assertEquals(listOf("a3"), filterAdminCampaigns(campaigns, AdminAdFilter.LIVE, "").map { it.id })

        assertTrue(isSafeHttpsUrl("https://example.com/banner.webp"))
        assertFalse(isSafeHttpsUrl("http://example.com/banner.webp"))
        assertFalse(isSafeHttpsUrl("javascript:alert(1)"))
        assertFalse(isSafeHttpsUrl("https://"))
        assertFalse(isSafeHttpsUrl(""))
        assertEquals(AdminConsoleTab.ADS, AdminConsoleTab.fromRouteArg("ads"))
        assertEquals(AdminConsoleTab.REPORTS, AdminConsoleTab.fromRouteArg("unknown"))
    }

    @Test
    fun formatAdminWaitingAgeFormatsNullSecondsMinutesHoursAndDays() {
        val nowMs = 1_760_000_000_000L
        assertEquals("", formatAdminWaitingAge(null, nowMs))
        assertEquals("Just submitted", formatAdminWaitingAge(Timestamp((nowMs - 20_000L) / 1000L, 0), nowMs))
        assertEquals("Waiting 15m", formatAdminWaitingAge(Timestamp((nowMs - 15 * 60_000L) / 1000L, 0), nowMs))
        assertEquals("Waiting 5h", formatAdminWaitingAge(Timestamp((nowMs - 5 * 3_600_000L) / 1000L, 0), nowMs))
        assertEquals("Waiting 3d", formatAdminWaitingAge(Timestamp((nowMs - 3 * 86_400_000L) / 1000L, 0), nowMs))
    }

    @Test
    fun isSafeAdImageRefMatchesHttpsAndDataUriRules() {
        val validWebp = "data:image/webp;base64," + "A".repeat(20)
        val validJpeg = "data:image/jpeg;base64," + "B".repeat(20)
        val validPng = "data:image/png;base64," + "C".repeat(20)
        val maxDataUri = "data:image/webp;base64," + "A".repeat(140_000 - "data:image/webp;base64,".length)
        val tooLongDataUri = "data:image/webp;base64," + "A".repeat(140_001 - "data:image/webp;base64,".length)

        assertTrue(isSafeAdImageRef("https://cdn.example.com/ad.webp"))
        assertTrue(isSafeAdImageRef(validWebp))
        assertTrue(isSafeAdImageRef(validJpeg))
        assertTrue(isSafeAdImageRef(validPng))
        assertTrue(isSafeAdImageRef(maxDataUri))

        assertFalse(isSafeAdImageRef(""))
        assertFalse(isSafeAdImageRef("http://cdn.example.com/ad.webp"))
        assertFalse(isSafeAdImageRef("HTTPS://cdn.example.com/ad.webp"))
        assertFalse(isSafeAdImageRef("https://cdn.example.com/ad banner.webp"))
        assertFalse(isSafeAdImageRef("https://"))
        assertFalse(isSafeAdImageRef("data:image/svg+xml;base64," + "A".repeat(20)))
        assertFalse(isSafeAdImageRef("data:image/webp;base64,short"))
        assertFalse(isSafeAdImageRef("data:image/webp;base64," + "A".repeat(20) + " B"))
        assertFalse(isSafeAdImageRef(tooLongDataUri))
    }
}

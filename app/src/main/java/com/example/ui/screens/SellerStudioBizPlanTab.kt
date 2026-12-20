package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.location.MapsLauncher
import com.example.model.AdCampaignDraft
import com.example.model.AdvertisingCampaign
import com.example.model.BlockedUser
import com.example.model.BusinessPage
import com.example.model.CheckoutReceipt
import com.example.model.EscrowOrder
import com.example.model.EscrowStatus
import com.example.model.EuPolicySection
import com.example.model.GuestSyncSummary
import com.example.model.ListingCategory
import com.example.model.ListingStatus
import com.example.model.MonetizationPlan
import com.example.model.PromotionTier
import com.example.model.SafetyReport
import com.example.model.SellerProfile
import com.example.model.VerificationRequest
import com.example.ui.components.AppearanceSettingsCard
import com.example.ui.components.SeoPreviewCard
import com.example.ui.components.VerificationBadge
import com.example.ui.state.UiState
import com.example.ui.theme.ThemeMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SellerStudioBizPlanTab(
    profile: SellerProfile,
    businessPage: BusinessPage?,
    currentUserId: String,
    activeCountry: String,
    activeCurrency: String,
    isCloudSignedIn: Boolean,
    isSigningInToCloud: Boolean,
    cloudAuthError: String?,
    isBusy: Boolean,
    isAdmin: Boolean,
    guestSyncSummary: GuestSyncSummary,
    verificationRequestsState: UiState<List<VerificationRequest>>,
    checkoutReceiptsState: UiState<List<CheckoutReceipt>>,
    escrowOrdersState: UiState<List<EscrowOrder>>,
    blockedUsersState: UiState<List<BlockedUser>>,
    moderationReportsState: UiState<List<SafetyReport>>,
    moderationVerificationRequestsState: UiState<List<VerificationRequest>>,
    onOpenVerificationDialog: () -> Unit,
    onOpenBusinessEditor: () -> Unit,
    onRequestPlanCheckout: (MonetizationPlan) -> Unit,
    onCheckoutPlanFree: (MonetizationPlan) -> Unit,
    onAdvanceEscrow: (EscrowOrder, EscrowStatus) -> Unit,
    onReviewSafetyReport: (String, String, String) -> Unit,
    onReviewVerificationRequest: (VerificationRequest, Boolean, String) -> Unit,
    onUnblockUser: (String) -> Unit,
    onSyncGuestData: () -> Unit,
    onSignInWithGoogleClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onOpenPrivacyNotice: () -> Unit,
    onOpenDeleteAccountConfirm: () -> Unit,
    onModerateReportedListing: (listingId: String, nextStatus: ListingStatus, reportId: String, note: String) -> Unit = { _, _, _, _ -> },
    moderationDisputedOrdersState: UiState<List<EscrowOrder>> = UiState.Success(emptyList()),
    onResolveDisputedOrder: (EscrowOrder, EscrowStatus, String) -> Unit = { _, _, _ -> },
    onAdvanceEscrowWithDetails: ((EscrowOrder, EscrowStatus, String?, String) -> Unit)? = null,
    myAdvertisingCampaignsState: UiState<List<AdvertisingCampaign>> = UiState.Success(emptyList()),
    adminAdvertisingCampaignsState: UiState<List<AdvertisingCampaign>> = UiState.Success(emptyList()),
    onSubmitAdvertisingCampaign: (AdCampaignDraft) -> Unit = {},
    onQuoteAdvertisingCampaign: (String, Double, String, String) -> Unit = { _, _, _, _ -> },
    onVerifyAdvertisingCampaignPayment: (String) -> Unit = {},
    onPublishAdvertisingCampaign: (String) -> Unit = {},
    onPauseAdvertisingCampaign: (String) -> Unit = {},
    onRejectAdvertisingCampaign: (String, String) -> Unit = { _, _ -> },
    onOpenEuCompliance: (EuPolicySection) -> Unit = {},
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    reducedMotion: Boolean = false,
    onSelectThemeMode: (ThemeMode) -> Unit = {},
    onToggleReducedMotion: (Boolean) -> Unit = {},
    onReplayTour: () -> Unit = {}
) {
    val studioContext = LocalContext.current
    var pinRevealOrder by remember { mutableStateOf<EscrowOrder?>(null) }
    var sellerPinEntryOrder by remember { mutableStateOf<EscrowOrder?>(null) }
    var preReleaseOrder by remember { mutableStateOf<EscrowOrder?>(null) }
    var pendingDisputeResolution by remember { mutableStateOf<Pair<EscrowOrder, EscrowStatus>?>(null) }

    fun advanceOrder(order: EscrowOrder, nextStatus: EscrowStatus, enteredPin: String? = null) {
        val detailed = onAdvanceEscrowWithDetails
        if (detailed != null) {
            detailed(order, nextStatus, enteredPin, "")
        } else {
            onAdvanceEscrow(order, nextStatus)
        }
    }

    val requests = (verificationRequestsState as? UiState.Success)?.data.orEmpty()
    val latestRequest = requests.firstOrNull()
    val escrowList = (escrowOrdersState as? UiState.Success)?.data.orEmpty()
    val receipts = (checkoutReceiptsState as? UiState.Success)?.data.orEmpty()
    val blockedList = (blockedUsersState as? UiState.Success)?.data.orEmpty()
    val modReports = remember(moderationReportsState) {
        (moderationReportsState as? UiState.Success)?.data.orEmpty()
            .filter { it.status == "OPEN" || it.status == "SUBMITTED" || it.status == "UNDER_REVIEW" }
    }
    val modVerifs = remember(moderationVerificationRequestsState) {
        (moderationVerificationRequestsState as? UiState.Success)?.data.orEmpty()
            .filter { it.status == "PENDING_REVIEW" }
    }
    val disputedOrders = remember(moderationDisputedOrdersState) {
        (moderationDisputedOrdersState as? UiState.Success)?.data.orEmpty()
            .filter { it.statusEnum == EscrowStatus.DISPUTED }
    }

    // Use verticalScroll Column so static account & privacy controls remain composed and reachable via performScrollTo()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Independent Verification Card
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text("Independent Verification", style = MaterialTheme.typography.titleMedium)
                    }
                    VerificationBadge(verified = profile.verified, compact = false)
                }
                Text(
                    text = if (profile.verified) {
                        "Independently approved (${profile.verificationMethod}). Verified status is managed by trust review."
                    } else {
                        "Verification badges require an independent ID, Business Registry, or Local Partner audit."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (latestRequest != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Latest Submission: ${latestRequest.status.replace('_', ' ')}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Method: ${latestRequest.requestedMethod} (${latestRequest.countryCode})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onOpenVerificationDialog,
                        enabled = !profile.verified,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("manage_verification_button")
                    ) {
                        Text(if (profile.verified) "Verified on File" else "Request Verification Audit")
                    }
                    OutlinedButton(
                        onClick = {
                            MapsLauncher.openLocationInGoogleMaps(
                                context = studioContext,
                                latitude = profile.latitude,
                                longitude = profile.longitude,
                                label = profile.formattedLocation
                            )
                        }
                    ) {
                        Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("My Map")
                    }
                }
            }
        }

        // Business Page Studio Card
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Text("Business Profile & Company Page", style = MaterialTheme.typography.titleMedium)
                }
                if (businessPage != null) {
                    Text(
                        text = buildString {
                            append(businessPage.businessName)
                            if (businessPage.establishedLabel.isNotBlank()) append(" · ${businessPage.establishedLabel}")
                            append(" · ${if (businessPage.active) "Public in Directory" else "Hidden"}")
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    if (businessPage.hasRegistrationDetails) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (businessPage.legalEntityType.isNotBlank() || businessPage.registrationNumber.isNotBlank()) {
                                val meta = listOfNotNull(
                                    businessPage.legalEntityType.takeIf { it.isNotBlank() },
                                    businessPage.registrationNumber.takeIf { it.isNotBlank() }?.let { "Reg: $it" }
                                ).joinToString(" · ")
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (businessPage.vatOrTaxId.isNotBlank()) {
                                Text(
                                    text = "VAT / Tax ID: ${businessPage.vatOrTaxId}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (businessPage.businessAddress.isNotBlank()) {
                                Text(
                                    text = "Store: ${businessPage.businessAddress}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "Add your store address, business registration no., and year established to build buyer trust.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SeoPreviewCard(
                        slugPrefix = "b",
                        slug = businessPage.seoSlug,
                        title = businessPage.businessName,
                        tags = businessPage.serviceTags
                    )
                } else {
                    Text(
                        text = "Upgrade to a dedicated company storefront with operating hours, service area, and shareable link.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onOpenBusinessEditor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_business_editor_button")
                ) {
                    Text(if (businessPage != null) "Edit Business Page" else "Create Business Page")
                }
            }
        }

        // Localized Monetization Plans
        val spotlightFee = PromotionTier.SPOTLIGHT.localizedOneTimePriceLabel(activeCurrency, activeCountry)
        val featuredFee = PromotionTier.FEATURED_TOP.localizedOneTimePriceLabel(activeCurrency, activeCountry)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Text("Plans & Boost Credits ($activeCurrency)", style = MaterialTheme.typography.titleMedium)
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "${profile.promoCredits} cr",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Active Plan: ${profile.planEnum.label} · ${profile.promoCredits} Boost Credits. Pay-once boosts in $activeCurrency: $spotlightFee (Spotlight) / $featuredFee (Featured Top).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                MonetizationPlan.entries.forEach { plan ->
                    val isCurrent = profile.planEnum == plan
                    val localizedMonthly = plan.localizedMonthlyLabel(activeCurrency, activeCountry)
                    Surface(
                        color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(14.dp),
                        onClick = {
                            if (!isCurrent && !isBusy) {
                                if (plan.monthlyPriceUsd <= 0.0) onCheckoutPlanFree(plan)
                                else onRequestPlanCheckout(plan)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (isCurrent) 1.5.dp else 1.dp,
                                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(14.dp)
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(plan.label, style = MaterialTheme.typography.titleSmall)
                                    if (isCurrent) {
                                        Icon(Icons.Filled.Verified, contentDescription = "Active", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Text(
                                    text = plan.perks,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = localizedMonthly,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        SellerStudioAdvertisingSection(
            profile = profile,
            activeCurrency = activeCurrency,
            activeCountry = activeCountry,
            isCloudSignedIn = isCloudSignedIn,
            isAdmin = isAdmin,
            isBusy = isBusy,
            myCampaignsState = myAdvertisingCampaignsState,
            adminCampaignsState = adminAdvertisingCampaignsState,
            onSubmit = onSubmitAdvertisingCampaign,
            onQuote = onQuoteAdvertisingCampaign,
            onVerifyPayment = onVerifyAdvertisingCampaignPayment,
            onPublish = onPublishAdvertisingCampaign,
            onPause = onPauseAdvertisingCampaign,
            onReject = onRejectAdvertisingCampaign
        )

        // Safe-Meetup Orders Tracker
        if (escrowList.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text("Safe-Meetup Orders (${escrowList.size})", style = MaterialTheme.typography.titleMedium)
                    }
                    escrowList.take(5).forEach { order ->
                        val isBuyer = order.buyerId == currentUserId
                        val isSeller = order.sellerId == currentUserId
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(order.listingTitle, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    Text(order.formattedAmount, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    text = "${order.statusEnum.label} · Meetup: ${order.safeZoneName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (order.disputeReason.isNotBlank()) {
                                    Text(
                                        text = "Dispute: ${order.disputeReason}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                if (isBuyer && order.statusEnum != EscrowStatus.RELEASED && order.statusEnum != EscrowStatus.CANCELLED && order.handoffPin.isNotBlank()) {
                                    TextButton(
                                        onClick = { pinRevealOrder = order },
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                        modifier = Modifier.testTag("studio_reveal_pin_${order.id}")
                                    ) {
                                        Text("Reveal Handoff PIN (••••)", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (order.safeZoneName.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = {
                                                MapsLauncher.openDirectionsInGoogleMaps(
                                                    context = studioContext,
                                                    latitude = null,
                                                    longitude = null,
                                                    destinationLabel = order.safeZoneName
                                                )
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Directions", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    if (order.statusEnum == EscrowStatus.ESCROW_HELD) {
                                        OutlinedButton(
                                            onClick = { advanceOrder(order, EscrowStatus.MEETUP_SCHEDULED) },
                                            enabled = !isBusy
                                        ) {
                                            Text("Schedule Meetup", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    if (isSeller && (order.statusEnum == EscrowStatus.ESCROW_HELD || order.statusEnum == EscrowStatus.MEETUP_SCHEDULED)) {
                                        Button(
                                            onClick = {
                                                if (order.handoffPin.isNotBlank()) {
                                                    sellerPinEntryOrder = order
                                                } else {
                                                    advanceOrder(order, EscrowStatus.DELIVERED_CONFIRMED)
                                                }
                                            },
                                            enabled = !isBusy
                                        ) {
                                            Text("Mark Handed Over", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    if (isBuyer && order.statusEnum == EscrowStatus.DELIVERED_CONFIRMED) {
                                        Button(
                                            onClick = { preReleaseOrder = order },
                                            enabled = !isBusy
                                        ) {
                                            Text("Confirm Pickup & Complete", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Billing Verification Requests
        if (receipts.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Billing Verification Requests (${receipts.size})", style = MaterialTheme.typography.titleMedium)
                    }
                    receipts.take(5).forEach { r ->
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(r.itemLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    "${r.paymentMethodLabel} · ${r.status.replace('_', ' ')}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(r.formattedTotal, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Moderator Queue (Admin only)
        if (isAdmin) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(20.dp))
                    .testTag("admin_moderation_queue_card")
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text(
                            text = "Moderator Queue (${modReports.size} reports · ${modVerifs.size} verifications · ${disputedOrders.size} disputes)",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    if (modReports.isEmpty() && modVerifs.isEmpty() && disputedOrders.isEmpty()) {
                        Text(
                            text = "All pending safety reports, verification audits, and order disputes have been reviewed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (disputedOrders.isNotEmpty()) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.testTag("admin_disputed_orders_section")
                        ) {
                            Text(
                                text = "Disputed Orders (${disputedOrders.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold
                            )
                            disputedOrders.take(6).forEach { disputed ->
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text(disputed.listingTitle, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                            Text(disputed.formattedAmount, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        }
                                        Text(
                                            text = "Buyer: ${disputed.buyerName} · Seller: ${disputed.sellerName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (disputed.disputeReason.isNotBlank()) {
                                            Text(
                                                text = "Reason: ${disputed.disputeReason}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { pendingDisputeResolution = disputed to EscrowStatus.RELEASED },
                                                enabled = !isBusy
                                            ) {
                                                Text("Complete Order", style = MaterialTheme.typography.labelSmall)
                                            }
                                            OutlinedButton(
                                                onClick = { pendingDisputeResolution = disputed to EscrowStatus.CANCELLED },
                                                enabled = !isBusy
                                            ) {
                                                Text("Cancel Order", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    modVerifs.take(4).forEach { req ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Verification: ${req.requestedMethod} (${req.countryCode})",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "User: ${req.userId.take(14)} · Note: ${req.submittedNote.ifBlank { "No note" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onReviewVerificationRequest(req, true, "Approved by moderator") },
                                        enabled = !isBusy
                                    ) {
                                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Approve", style = MaterialTheme.typography.labelSmall)
                                    }
                                    OutlinedButton(
                                        onClick = { onReviewVerificationRequest(req, false, "Rejected — insufficient documentation") },
                                        enabled = !isBusy
                                    ) {
                                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Reject", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                    modReports.take(4).forEach { report ->
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Report (${report.targetType}): ${report.targetLabel}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Reason: ${report.reason} · ${report.details.ifBlank { "No details" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (report.targetType == "LISTING" && report.targetId.isNotBlank()) {
                                        Button(
                                            onClick = {
                                                onModerateReportedListing(
                                                    report.targetId,
                                                    ListingStatus.PAUSED,
                                                    report.id,
                                                    "Paused by moderator for review"
                                                )
                                            },
                                            enabled = !isBusy
                                        ) {
                                            Text("Pause Ad", style = MaterialTheme.typography.labelSmall)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                onModerateReportedListing(
                                                    report.targetId,
                                                    ListingStatus.EXPIRED,
                                                    report.id,
                                                    "Expired/removed by moderator"
                                                )
                                            },
                                            enabled = !isBusy
                                        ) {
                                            Text("Expire Ad", style = MaterialTheme.typography.labelSmall)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                onModerateReportedListing(
                                                    report.targetId,
                                                    ListingStatus.ACTIVE,
                                                    report.id,
                                                    "Restored active after review"
                                                )
                                            },
                                            enabled = !isBusy
                                        ) {
                                            Text("Restore Active", style = MaterialTheme.typography.labelSmall)
                                        }
                                    } else {
                                        Button(
                                            onClick = { onReviewSafetyReport(report.id, "RESOLVED", "Reviewed & actioned by moderator") },
                                            enabled = !isBusy
                                        ) {
                                            Text("Resolve", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { onReviewSafetyReport(report.id, "DISMISSED", "No policy violation found") },
                                        enabled = !isBusy
                                    ) {
                                        Text("Dismiss", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Blocked Accounts
        if (blockedList.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Block, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Text("Blocked Accounts (${blockedList.size})", style = MaterialTheme.typography.titleMedium)
                    }
                    blockedList.forEach { blocked ->
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(blocked.blockedName, style = MaterialTheme.typography.bodyMedium)
                                if (blocked.reason.isNotBlank()) {
                                    Text(blocked.reason, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            TextButton(onClick = { onUnblockUser(blocked.blockedUserId) }, enabled = !isBusy) {
                                Text("Unblock")
                            }
                        }
                    }
                }
            }
        }

        // Optional Cloud Sync Card
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isCloudSignedIn) Icons.Filled.CloudDone else Icons.Filled.CloudQueue,
                        contentDescription = null,
                        tint = if (isCloudSignedIn) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (isCloudSignedIn) "Cloud Sync Connected" else "Cloud Sync (Optional)",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Text(
                    text = if (isCloudSignedIn) {
                        "Your listings, reviews, messages, and Business Page are synced with your Google account."
                    } else {
                        "No sign-in is required to post ads, search, rate profiles, or message locally. Sign in with Google only if you want multi-device cloud sync."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                cloudAuthError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (isCloudSignedIn && guestSyncSummary.hasPendingData) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Local Guest Data Found (${guestSyncSummary.totalPendingItems} item(s))",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Import your offline listings, saved bookmarks, and profile edits into your Google cloud account.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onSyncGuestData,
                                enabled = !isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sync_guest_data_button")
                            ) {
                                Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sync Guest Data to Cloud")
                            }
                        }
                    }
                }
                if (isCloudSignedIn) {
                    OutlinedButton(
                        onClick = onSignOutClick,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Switch to Local Mode (Sign Out)")
                    }
                } else {
                    OutlinedButton(
                        onClick = { if (!isSigningInToCloud) onSignInWithGoogleClick() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("optional_google_sign_in_button")
                    ) {
                        if (isSigningInToCloud) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Connecting...")
                        } else {
                            Text("Sign in with Google (Optional)")
                        }
                    }
                }
            }
        }

        AppearanceSettingsCard(
            themeMode = themeMode,
            reducedMotion = reducedMotion,
            onSelectThemeMode = onSelectThemeMode,
            onToggleReducedMotion = onToggleReducedMotion,
            onReplayTour = onReplayTour
        )

        // Privacy, AI & Account Controls Card
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Privacy, AI & Account Controls",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Text(
                    text = "Public listings round GPS coordinates to ~1.1 km, Gemini AI only processes content you submit, and you can delete your profile and ads at any time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onOpenPrivacyNotice,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("privacy_notice_button")
                ) {
                    Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Privacy & AI Notice")
                }
                OutlinedButton(
                    onClick = { onOpenEuCompliance(EuPolicySection.OVERVIEW) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("open_eu_compliance_hub_button")
                ) {
                    Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Policies, Cookies & Legal Hub")
                }
                OutlinedButton(
                    onClick = { onOpenEuCompliance(EuPolicySection.PAYMENTS_LEMON_SQUEEZY) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("open_eu_lemon_squeezy_button")
                ) {
                    Icon(Icons.Filled.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Payments & Lemon Squeezy Policy")
                }
                OutlinedButton(
                    onClick = onOpenDeleteAccountConfirm,
                    enabled = !isBusy,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("delete_account_button")
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (isCloudSignedIn) "Delete Account & Data" else "Clear Local Profile & Ads"
                    )
                }
            }
        }
    }

    pinRevealOrder?.let { order ->
        HandoffPinRevealDialog(
            pin = order.handoffPin,
            listingTitle = order.listingTitle,
            onDismiss = { pinRevealOrder = null }
        )
    }

    sellerPinEntryOrder?.let { order ->
        HandoffPinEntryDialog(
            listingTitle = order.listingTitle,
            onDismiss = { sellerPinEntryOrder = null },
            onConfirm = { pin ->
                sellerPinEntryOrder = null
                advanceOrder(order, EscrowStatus.DELIVERED_CONFIRMED, enteredPin = pin)
            }
        )
    }

    preReleaseOrder?.let { order ->
        PreReleaseChecklistDialog(
            category = ListingCategory.PRODUCTS,
            level1Category = "",
            listingTitle = order.listingTitle,
            onDismiss = { preReleaseOrder = null },
            onConfirm = {
                preReleaseOrder = null
                advanceOrder(order, EscrowStatus.RELEASED)
            }
        )
    }

    pendingDisputeResolution?.let { (order, targetStatus) ->
        var note by remember(order.id, targetStatus) {
            mutableStateOf(
                if (targetStatus == EscrowStatus.RELEASED) "Resolved in favor of completion after review"
                else "Order cancelled after moderator dispute review"
            )
        }
        AlertDialog(
            onDismissRequest = { pendingDisputeResolution = null },
            title = {
                Text(if (targetStatus == EscrowStatus.RELEASED) "Complete Disputed Order?" else "Cancel Disputed Order?")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${order.listingTitle} (${order.formattedAmount})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { if (it.length <= 240) note = it },
                        label = { Text("Moderator Resolution Note") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDisputeResolution = null
                        onResolveDisputedOrder(order, targetStatus, note.trim())
                    },
                    enabled = note.trim().isNotEmpty(),
                    modifier = Modifier.testTag("confirm_resolve_dispute_button")
                ) {
                    Text("Confirm Resolution")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDisputeResolution = null }) { Text("Back") }
            }
        )
    }
}

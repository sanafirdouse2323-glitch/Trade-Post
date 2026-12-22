package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.AdCampaignStatus
import com.example.model.AdPaymentStatus
import com.example.model.AdvertisingCampaign
import com.example.model.EscrowOrder
import com.example.model.EscrowStatus
import com.example.model.ListingStatus
import com.example.model.MarketplaceRegions
import com.example.model.SafetyReport
import com.example.model.VerificationRequest

@Composable
internal fun AdminStatusPill(
    label: String,
    highlightError: Boolean = false,
    highlightPositive: Boolean = false
) {
    val bg = when {
        highlightError -> MaterialTheme.colorScheme.errorContainer
        highlightPositive -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val fg = when {
        highlightError -> MaterialTheme.colorScheme.onErrorContainer
        highlightPositive -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(color = bg, shape = RoundedCornerShape(50)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
internal fun AdminHistoryNoteRow(
    note: String,
    timestamp: String
) {
    if (note.isBlank() && timestamp.isBlank()) return
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Filled.History,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (note.isNotBlank()) {
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (timestamp.isNotBlank()) {
                    Text(
                        text = "Updated $timestamp",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AdminReportCard(
    report: SafetyReport,
    isBusy: Boolean,
    onInspectListing: (String) -> Unit,
    onRequestAction: (AdminActionDialogState.ReportModeration) -> Unit
) {
    val isPending = isPendingSafetyReport(report)
    val isListingTarget = report.targetType.equals("LISTING", ignoreCase = true) && report.targetId.isNotBlank()
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (isPending) MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(18.dp)
            )
            .testTag("admin_report_card_${report.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Report,
                        contentDescription = null,
                        tint = if (isPending) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = report.targetLabel.ifBlank { report.targetType },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                AdminStatusPill(
                    label = report.status.replace('_', ' '),
                    highlightError = isPending,
                    highlightPositive = report.status.equals("RESOLVED", ignoreCase = true)
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${report.targetType} · ${report.reason.replace('_', ' ')}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isPending) {
                    val waitLabel = formatAdminWaitingAge(report.createdAt)
                    if (waitLabel.isNotBlank()) {
                        AdminStatusPill(label = waitLabel)
                    }
                }
            }
            Text(
                text = report.details.ifBlank { "No extra details submitted by reporter." },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (isListingTarget) {
                OutlinedButton(
                    onClick = { onInspectListing(report.targetId) },
                    modifier = Modifier.testTag("admin_inspect_report_listing_${report.id}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Inspect reported listing",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Inspect Listing")
                }
            }
            if (!isPending || report.resolutionNote.isNotBlank()) {
                AdminHistoryNoteRow(
                    note = report.resolutionNote,
                    timestamp = formatAdminTimestamp(report.updatedAt ?: report.createdAt)
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isListingTarget) {
                    Button(
                        onClick = {
                            onRequestAction(
                                AdminActionDialogState.ReportModeration(
                                    report = report,
                                    title = "Pause Reported Listing?",
                                    subtitle = report.targetLabel.ifBlank { report.targetId },
                                    confirmLabel = "Pause Listing",
                                    isDestructive = false,
                                    templates = AdminTemplates.reportPause,
                                    listingStatus = ListingStatus.PAUSED
                                )
                            )
                        },
                        enabled = !isBusy
                    ) { Text("Pause Listing") }
                    OutlinedButton(
                        onClick = {
                            onRequestAction(
                                AdminActionDialogState.ReportModeration(
                                    report = report,
                                    title = "Expire / Remove Listing?",
                                    subtitle = report.targetLabel.ifBlank { report.targetId },
                                    confirmLabel = "Expire Listing",
                                    isDestructive = true,
                                    templates = AdminTemplates.reportExpire,
                                    listingStatus = ListingStatus.EXPIRED
                                )
                            )
                        },
                        enabled = !isBusy
                    ) { Text("Expire Listing", color = MaterialTheme.colorScheme.error) }
                    OutlinedButton(
                        onClick = {
                            onRequestAction(
                                AdminActionDialogState.ReportModeration(
                                    report = report,
                                    title = "Restore Listing Active?",
                                    subtitle = report.targetLabel.ifBlank { report.targetId },
                                    confirmLabel = "Restore Active",
                                    isDestructive = false,
                                    templates = AdminTemplates.reportRestore,
                                    listingStatus = ListingStatus.ACTIVE
                                )
                            )
                        },
                        enabled = !isBusy
                    ) { Text("Restore") }
                } else {
                    Button(
                        onClick = {
                            onRequestAction(
                                AdminActionDialogState.ReportModeration(
                                    report = report,
                                    title = "Resolve Safety Report?",
                                    subtitle = report.targetLabel.ifBlank { report.targetType },
                                    confirmLabel = "Mark Resolved",
                                    isDestructive = false,
                                    templates = AdminTemplates.reportResolve,
                                    listingStatus = null,
                                    reportNextStatus = "RESOLVED"
                                )
                            )
                        },
                        enabled = !isBusy
                    ) { Text("Resolve") }
                }
                OutlinedButton(
                    onClick = {
                        onRequestAction(
                            AdminActionDialogState.ReportModeration(
                                report = report,
                                title = "Dismiss Safety Report?",
                                subtitle = report.targetLabel.ifBlank { report.targetType },
                                confirmLabel = "Dismiss Report",
                                isDestructive = false,
                                templates = AdminTemplates.reportDismiss,
                                listingStatus = null,
                                reportNextStatus = "DISMISSED"
                            )
                        )
                    },
                    enabled = !isBusy
                ) { Text("Dismiss") }
            }
        }
    }
}

@Composable
internal fun AdminVerificationCard(
    request: VerificationRequest,
    isBusy: Boolean,
    onRequestDecision: (AdminActionDialogState.VerificationDecision) -> Unit
) {
    val isPending = isPendingVerification(request)
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .testTag("admin_verification_card_${request.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = request.requestedMethod.replace('_', ' '),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                AdminStatusPill(
                    label = request.status.replace('_', ' '),
                    highlightError = request.status.contains("REJECT", ignoreCase = true),
                    highlightPositive = request.status.contains("APPROV", ignoreCase = true)
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Country: ${request.countryCode.ifBlank { "Global" }} · User: ${request.userId.take(18)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isPending) {
                    val waitLabel = formatAdminWaitingAge(request.createdAt)
                    if (waitLabel.isNotBlank()) {
                        AdminStatusPill(label = waitLabel)
                    }
                }
            }
            Text(
                text = request.submittedNote.ifBlank { "No applicant note provided." },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!isPending || request.decisionNote.isNotBlank()) {
                AdminHistoryNoteRow(
                    note = request.decisionNote,
                    timestamp = formatAdminTimestamp(request.updatedAt ?: request.createdAt)
                )
            }
            if (isPending) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onRequestDecision(AdminActionDialogState.VerificationDecision(request, true)) },
                        enabled = !isBusy
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Approve")
                    }
                    OutlinedButton(
                        onClick = { onRequestDecision(AdminActionDialogState.VerificationDecision(request, false)) },
                        enabled = !isBusy
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reject", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AdminDisputeCard(
    order: EscrowOrder,
    isBusy: Boolean,
    onInspectListing: (String) -> Unit,
    onRequestResolution: (AdminActionDialogState.DisputeResolution) -> Unit
) {
    val isDisputed = order.statusEnum == EscrowStatus.DISPUTED
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (isDisputed) MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(18.dp)
            )
            .testTag("admin_dispute_card_${order.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Gavel,
                        contentDescription = null,
                        tint = if (isDisputed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = order.listingTitle.ifBlank { "Order ${order.id.take(8)}" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = order.formattedAmount,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AdminStatusPill(
                    label = order.statusEnum.label,
                    highlightError = isDisputed,
                    highlightPositive = order.statusEnum == EscrowStatus.RELEASED
                )
                if (isDisputed) {
                    val waitLabel = formatAdminWaitingAge(order.updatedAt ?: order.createdAt)
                    if (waitLabel.isNotBlank()) {
                        AdminStatusPill(label = waitLabel)
                    }
                }
            }
            Text(
                text = "Buyer: ${order.buyerName.ifBlank { order.buyerId.take(10) }} · Seller: ${order.sellerName.ifBlank { order.sellerId.take(10) }}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (order.safeZoneName.isNotBlank()) {
                Text(
                    text = "Safe Zone: ${order.safeZoneName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (order.disputeReason.isNotBlank()) {
                Text(
                    text = "Reason: ${order.disputeReason}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            if (!isDisputed || order.disputeResolutionNote.isNotBlank()) {
                AdminHistoryNoteRow(
                    note = order.disputeResolutionNote,
                    timestamp = formatAdminTimestamp(order.updatedAt ?: order.createdAt)
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (order.listingId.isNotBlank()) {
                    OutlinedButton(onClick = { onInspectListing(order.listingId) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Inspect order listing",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Inspect Listing")
                    }
                }
                if (isDisputed) {
                    Button(
                        onClick = {
                            onRequestResolution(AdminActionDialogState.DisputeResolution(order, EscrowStatus.RELEASED))
                        },
                        enabled = !isBusy
                    ) { Text("Complete Order") }
                    OutlinedButton(
                        onClick = {
                            onRequestResolution(AdminActionDialogState.DisputeResolution(order, EscrowStatus.CANCELLED))
                        },
                        enabled = !isBusy
                    ) { Text("Cancel Order", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AdminCampaignCard(
    campaign: AdvertisingCampaign,
    activeCurrency: String,
    isBusy: Boolean,
    onOpenUrl: (String) -> Unit,
    onQuote: (String, Double, String, String) -> Unit,
    onVerifyPayment: (String) -> Unit,
    onPublish: (String) -> Unit,
    onRequestPause: (AdvertisingCampaign) -> Unit,
    onResume: (String) -> Unit = {},
    onComplete: (String) -> Unit = {},
    onRequestReject: (AdvertisingCampaign) -> Unit
) {
    var quoteText by remember(campaign.id, campaign.quotedPrice) {
        mutableStateOf(
            if (campaign.quotedPrice > 0.0) {
                if (campaign.quotedPrice % 1.0 == 0.0) campaign.quotedPrice.toInt().toString()
                else campaign.quotedPrice.toString()
            } else ""
        )
    }
    var adminNote by remember(campaign.id, campaign.adminNotes) { mutableStateOf(campaign.adminNotes) }
    val campaignCurrency = campaign.countryCode.takeIf { it.isNotBlank() }
        ?.let { MarketplaceRegions.currencyCodeForCountry(it) } ?: activeCurrency
    val safeImage = isSafeAdImageRef(campaign.imageUrl)
    val safeDest = isSafeHttpsUrl(campaign.destinationUrl)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .testTag("admin_ad_card_${campaign.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (safeImage) {
                AsyncImage(
                    model = campaign.imageUrl.trim(),
                    contentDescription = "Banner preview for ${campaign.businessName}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = campaign.headline,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                AdminStatusPill(
                    label = campaign.statusEnum.label,
                    highlightError = campaign.status == AdCampaignStatus.REJECTED.name,
                    highlightPositive = campaign.status == AdCampaignStatus.LIVE.name
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${campaign.businessName} · ${campaign.advertiserName} · ${campaign.requestedDurationDays}d",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isActionableAdRequest(campaign)) {
                    val waitLabel = formatAdminWaitingAge(campaign.createdAt)
                    if (waitLabel.isNotBlank()) {
                        AdminStatusPill(label = waitLabel)
                    }
                }
            }
            Text(
                text = "${campaign.placementLabels} · Payment: ${campaign.paymentStatusEnum.label}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (safeDest) {
                OutlinedButton(onClick = { onOpenUrl(campaign.destinationUrl.trim()) }) {
                    Icon(Icons.Filled.Link, contentDescription = "Open landing URL", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = campaign.destinationUrl.trim().removePrefix("https://").take(36),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (campaign.status == AdCampaignStatus.SUBMITTED.name || campaign.status == AdCampaignStatus.PAYMENT_PENDING.name) {
                Text("Quick Quote ($campaignCurrency)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminTemplates.adQuotePresets.forEach { preset ->
                        FilterChip(
                            selected = quoteText == preset,
                            onClick = { quoteText = preset },
                            label = { Text("$preset $campaignCurrency") }
                        )
                    }
                }
                OutlinedTextField(
                    value = quoteText,
                    onValueChange = { quoteText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(12) },
                    label = { Text("Quote amount ($campaignCurrency)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminTemplates.adNoteTemplates.forEach { tpl ->
                        FilterChip(
                            selected = adminNote == tpl,
                            onClick = { adminNote = tpl },
                            label = { Text(tpl.take(28) + if (tpl.length > 28) "…" else "") }
                        )
                    }
                }
                OutlinedTextField(
                    value = adminNote,
                    onValueChange = { adminNote = it.take(400) },
                    label = { Text("Payment instructions / admin note") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
            } else {
                AdminHistoryNoteRow(
                    note = campaign.adminNotes,
                    timestamp = formatAdminTimestamp(campaign.updatedAt ?: campaign.createdAt)
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (campaign.status == AdCampaignStatus.SUBMITTED.name) {
                    val parsedQuote = quoteText.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
                    Button(
                        onClick = {
                            if (parsedQuote != null) {
                                onQuote(campaign.id, parsedQuote, campaignCurrency, adminNote.trim())
                            }
                        },
                        enabled = !isBusy && parsedQuote != null
                    ) { Text("Send Quote") }
                }
                if (campaign.status == AdCampaignStatus.PAYMENT_PENDING.name &&
                    campaign.paymentStatus == AdPaymentStatus.AWAITING_MANUAL_CONFIRMATION.name
                ) {
                    Button(onClick = { onVerifyPayment(campaign.id) }, enabled = !isBusy) {
                        Text("Confirm Payment")
                    }
                }
                if (campaign.status == AdCampaignStatus.PAYMENT_PENDING.name &&
                    campaign.paymentStatus == AdPaymentStatus.VERIFIED.name
                ) {
                    Button(onClick = { onPublish(campaign.id) }, enabled = !isBusy) {
                        Text("Publish Live")
                    }
                }
                val nowMillis = System.currentTimeMillis()
                val endAtMillis = campaign.endAt?.toDate()?.time
                val hasRemainingRunTime = endAtMillis != null && endAtMillis > nowMillis
                val hasEnded = endAtMillis != null && endAtMillis <= nowMillis
                if (campaign.status == AdCampaignStatus.LIVE.name && !hasEnded) {
                    OutlinedButton(onClick = { onRequestPause(campaign) }, enabled = !isBusy) {
                        Icon(Icons.Filled.PauseCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pause")
                    }
                }
                if (campaign.status == AdCampaignStatus.PAUSED.name &&
                    campaign.paymentStatus == AdPaymentStatus.VERIFIED.name &&
                    campaign.quotedPrice > 0.0 &&
                    hasRemainingRunTime
                ) {
                    Button(
                        onClick = { onResume(campaign.id) },
                        enabled = !isBusy,
                        modifier = Modifier.testTag("admin_ad_resume_${campaign.id}")
                    ) {
                        Text("Resume Live")
                    }
                }
                if ((campaign.status == AdCampaignStatus.LIVE.name || campaign.status == AdCampaignStatus.PAUSED.name) &&
                    hasEnded
                ) {
                    OutlinedButton(
                        onClick = { onComplete(campaign.id) },
                        enabled = !isBusy,
                        modifier = Modifier.testTag("admin_ad_complete_${campaign.id}")
                    ) {
                        Text("Mark Completed")
                    }
                }
                if (campaign.status != AdCampaignStatus.LIVE.name &&
                    campaign.status != AdCampaignStatus.PAUSED.name &&
                    campaign.status != AdCampaignStatus.COMPLETED.name &&
                    campaign.status != AdCampaignStatus.REJECTED.name &&
                    campaign.paymentStatus != AdPaymentStatus.VERIFIED.name
                ) {
                    OutlinedButton(onClick = { onRequestReject(campaign) }, enabled = !isBusy) {
                        Text("Reject", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminActionConfirmDialog(
    state: AdminActionDialogState,
    onDismiss: () -> Unit,
    onConfirmReport: (SafetyReport, ListingStatus?, String, String) -> Unit,
    onConfirmVerification: (VerificationRequest, Boolean, String) -> Unit,
    onConfirmDispute: (EscrowOrder, EscrowStatus, String) -> Unit,
    onConfirmPauseAd: (AdvertisingCampaign, String) -> Unit,
    onConfirmRejectAd: (AdvertisingCampaign, String) -> Unit
) {
    val templates = when (state) {
        is AdminActionDialogState.ReportModeration -> state.templates
        is AdminActionDialogState.VerificationDecision -> if (state.approve) AdminTemplates.verificationApprove else AdminTemplates.verificationReject
        is AdminActionDialogState.DisputeResolution -> if (state.nextStatus == EscrowStatus.RELEASED) AdminTemplates.disputeComplete else AdminTemplates.disputeCancel
        is AdminActionDialogState.AdPause -> AdminTemplates.adPauseTemplates
        is AdminActionDialogState.AdReject -> AdminTemplates.adRejectTemplates
    }
    var note by remember(state) { mutableStateOf(templates.firstOrNull().orEmpty()) }
    val title = when (state) {
        is AdminActionDialogState.ReportModeration -> state.title
        is AdminActionDialogState.VerificationDecision -> if (state.approve) "Approve Verification?" else "Reject Verification?"
        is AdminActionDialogState.DisputeResolution -> if (state.nextStatus == EscrowStatus.RELEASED) "Complete Disputed Order?" else "Cancel Disputed Order?"
        is AdminActionDialogState.AdPause -> "Pause Live Campaign?"
        is AdminActionDialogState.AdReject -> "Reject Ad Request?"
    }
    val subtitle = when (state) {
        is AdminActionDialogState.ReportModeration -> state.subtitle
        is AdminActionDialogState.VerificationDecision -> "${state.request.requestedMethod.replace('_', ' ')} (${state.request.countryCode.ifBlank { "Global" }})"
        is AdminActionDialogState.DisputeResolution -> "${state.order.listingTitle} (${state.order.formattedAmount})"
        is AdminActionDialogState.AdPause -> state.campaign.headline
        is AdminActionDialogState.AdReject -> state.campaign.headline
    }
    val confirmLabel = when (state) {
        is AdminActionDialogState.ReportModeration -> state.confirmLabel
        is AdminActionDialogState.VerificationDecision -> if (state.approve) "Approve" else "Reject"
        is AdminActionDialogState.DisputeResolution -> "Confirm Resolution"
        is AdminActionDialogState.AdPause -> "Pause Campaign"
        is AdminActionDialogState.AdReject -> "Reject Campaign"
    }
    val isDestructive = when (state) {
        is AdminActionDialogState.ReportModeration -> state.isDestructive
        is AdminActionDialogState.VerificationDecision -> !state.approve
        is AdminActionDialogState.DisputeResolution -> state.nextStatus == EscrowStatus.CANCELLED
        is AdminActionDialogState.AdPause -> false
        is AdminActionDialogState.AdReject -> true
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(subtitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Text("Quick reason templates", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    templates.forEach { preset ->
                        FilterChip(
                            selected = note == preset,
                            onClick = { note = preset },
                            label = { Text(preset.take(26) + if (preset.length > 26) "…" else "") }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 280) note = it },
                    label = { Text("Moderator note") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("admin_dialog_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = note.trim()
                    when (state) {
                        is AdminActionDialogState.ReportModeration ->
                            onConfirmReport(state.report, state.listingStatus, state.reportNextStatus, clean)
                        is AdminActionDialogState.VerificationDecision ->
                            onConfirmVerification(state.request, state.approve, clean)
                        is AdminActionDialogState.DisputeResolution ->
                            onConfirmDispute(state.order, state.nextStatus, clean)
                        is AdminActionDialogState.AdPause ->
                            onConfirmPauseAd(state.campaign, clean)
                        is AdminActionDialogState.AdReject ->
                            onConfirmRejectAd(state.campaign, clean)
                    }
                },
                enabled = note.trim().isNotEmpty(),
                colors = if (isDestructive) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                else ButtonDefaults.buttonColors(),
                modifier = Modifier.testTag("admin_dialog_confirm_button")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Back") }
        }
    )
}

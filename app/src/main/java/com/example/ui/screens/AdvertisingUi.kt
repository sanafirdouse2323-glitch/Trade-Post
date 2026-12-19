package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.AdCampaignDraft
import com.example.model.AdCampaignStatus
import com.example.model.AdPaymentStatus
import com.example.model.AdPlacement
import com.example.model.AdvertisingCampaign
import com.example.model.MarketplaceCategories
import com.example.model.MarketplaceRegions
import com.example.model.SellerProfile
import com.example.ui.state.UiState

@Composable
internal fun AdvertisingCampaignBanner(
    campaign: AdvertisingCampaign,
    compact: Boolean = false,
    onWhyThisAdClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (campaign.imageUrl.isNotBlank()) {
                    AsyncImage(
                        model = campaign.imageUrl,
                        contentDescription = campaign.businessName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(if (compact) 76.dp else 112.dp, if (compact) 76.dp else 96.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(50)) {
                        Text("SPONSORED", modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.Bold)
                    }
                    Text(campaign.headline, style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(campaign.businessName, style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary)
                    if (campaign.description.isNotBlank()) {
                        Text(campaign.description, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = if (compact) 2 else 3, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Advertisement · Paid by ${campaign.businessName.ifBlank { "Advertiser" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (onWhyThisAdClick != null) {
                    TextButton(onClick = onWhyThisAdClick) {
                        Text("Why this ad?", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
internal fun SellerStudioAdvertisingSection(
    profile: SellerProfile,
    activeCurrency: String,
    activeCountry: String,
    isCloudSignedIn: Boolean,
    isAdmin: Boolean,
    isBusy: Boolean,
    myCampaignsState: UiState<List<AdvertisingCampaign>>,
    adminCampaignsState: UiState<List<AdvertisingCampaign>>,
    onSubmit: (AdCampaignDraft) -> Unit,
    onQuote: (String, Double, String, String) -> Unit,
    onVerifyPayment: (String) -> Unit,
    onPublish: (String) -> Unit,
    onPause: (String) -> Unit,
    onReject: (String, String) -> Unit
) {
    var businessName by remember(profile.userId) { mutableStateOf(profile.displayName) }
    var headline by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var imageUrl by rememberSaveable { mutableStateOf("") }
    var destinationUrl by rememberSaveable { mutableStateOf("") }
    var selectedPlacements by remember { mutableStateOf(setOf(AdPlacement.HOMEPAGE_HERO.name)) }
    var selectedCategories by remember { mutableStateOf(emptySet<String>()) }
    var durationDays by rememberSaveable { mutableIntStateOf(7) }
    val categories = remember { MarketplaceCategories.categories }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Advertise on LocalTrust", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Book a separate paid advertisement for the homepage or relevant classified categories. Advertisements do not become ordinary listings and are labelled Sponsored (DSA / FTC / OSA ad transparency).",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        if (!isCloudSignedIn) {
            Text("Connect your Google account to submit and manage advertising campaigns.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        } else {
            OutlinedTextField(value = businessName, onValueChange = { businessName = it.take(80) },
                label = { Text("Business / advertiser name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = headline, onValueChange = { headline = it.take(80) },
                label = { Text("Advertisement headline") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = description, onValueChange = { description = it.take(300) },
                label = { Text("Short description") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            OutlinedTextField(value = imageUrl, onValueChange = { imageUrl = it.trim().take(2048) },
                label = { Text("Banner image URL (HTTPS)") },
                supportingText = { Text("Use a public HTTPS image URL. Direct in-app image upload is not part of this first version.") },
                modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = destinationUrl, onValueChange = { destinationUrl = it.trim().take(2048) },
                label = { Text("Advert destination URL (HTTPS)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)

            Text("Choose placements", style = MaterialTheme.typography.titleSmall)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AdPlacement.entries.forEach { placement ->
                    val selected = placement.name in selectedPlacements
                    FilterChip(selected = selected, onClick = {
                        selectedPlacements = if (selected) selectedPlacements - placement.name
                        else selectedPlacements + placement.name
                    }, label = { Text(placement.label) })
                }
            }

            Text("Target categories (required for category placements)", style = MaterialTheme.typography.titleSmall)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                categories.forEach { category ->
                    FilterChip(selected = category.id in selectedCategories, onClick = {
                        selectedCategories = if (category.id in selectedCategories) selectedCategories - category.id
                        else selectedCategories + category.id
                    }, label = { Text(category.name) })
                }
            }

            Text("Requested campaign duration", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 7, 30).forEach { days ->
                    FilterChip(selected = durationDays == days, onClick = { durationDays = days },
                        label = { Text(if (days == 1) "1 day" else days.toString() + " days") })
                }
            }
            Text("An administrator reviews and quotes each request. Digital ad invoices are planned to be collected via Lemon Squeezy (Merchant of Record handling local VAT / sales tax / GST invoicing) once connected; submitting this request does not charge or publish the advert.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(
                onClick = {
                    onSubmit(AdCampaignDraft(
                        businessName = businessName.trim(), headline = headline.trim(), description = description.trim(),
                        imageUrl = imageUrl.trim(), destinationUrl = destinationUrl.trim(),
                        placements = selectedPlacements.toList(), categoryTargets = selectedCategories.toList(),
                        countryCode = profile.countryCode.ifBlank { activeCountry }, state = profile.state,
                        city = profile.city, locality = profile.locality, requestedDurationDays = durationDays
                    ))
                    headline = ""; description = ""; imageUrl = ""; destinationUrl = ""
                },
                enabled = !isBusy && businessName.trim().length >= 2 && headline.trim().length >= 4 &&
                    description.trim().length >= 5 && imageUrl.trim().startsWith("https://", true) &&
                    destinationUrl.trim().startsWith("https://", true) && selectedPlacements.isNotEmpty() &&
                    (!selectedPlacements.any { it == AdPlacement.CATEGORY_BANNER.name || it == AdPlacement.CATEGORY_FEED.name } ||
                        selectedCategories.isNotEmpty()),
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (isBusy) "Submitting..." else "Submit advertising request") }
        }

        Text("My campaigns", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        when (myCampaignsState) {
            is UiState.Loading -> Text("Loading campaigns…", style = MaterialTheme.typography.bodySmall)
            is UiState.Error -> Text(myCampaignsState.message, color = MaterialTheme.colorScheme.error)
            is UiState.Success -> if (myCampaignsState.data.isEmpty()) {
                Text("You have not submitted an advertising campaign.", style = MaterialTheme.typography.bodySmall)
            } else myCampaignsState.data.forEach { campaign ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(campaign.headline, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(campaign.businessName + " · " + campaign.statusEnum.label, style = MaterialTheme.typography.bodySmall)
                        Text(campaign.placementLabels + " · " + campaign.requestedDurationDays + " day(s)", style = MaterialTheme.typography.bodySmall)
                        if (campaign.quotedPrice > 0.0) Text(
                            "Quote: " + MarketplaceRegions.formatCurrencyAmount(campaign.quotedPrice, campaign.currencyCode, campaign.countryCode.ifBlank { activeCountry }),
                            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        if (campaign.adminNotes.isNotBlank()) Text("Admin instructions: " + campaign.adminNotes, style = MaterialTheme.typography.bodySmall)
                        Text("Payment: " + campaign.paymentStatusEnum.label, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        if (isAdmin) {
            Spacer(Modifier.height(8.dp))
            Text("Admin · Advertising campaigns", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Confirm payments only after checking actual payment evidence through your approved payment channel. This version does not connect a payment gateway.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            when (adminCampaignsState) {
                is UiState.Loading -> Text("Loading admin campaign queue…", style = MaterialTheme.typography.bodySmall)
                is UiState.Error -> Text(adminCampaignsState.message, color = MaterialTheme.colorScheme.error)
                is UiState.Success -> if (adminCampaignsState.data.isEmpty()) {
                    Text("No advertising requests are waiting.", style = MaterialTheme.typography.bodySmall)
                } else adminCampaignsState.data.forEach { campaign ->
                    var quoteText by remember(campaign.id, campaign.quotedPrice) {
                        mutableStateOf(if (campaign.quotedPrice > 0.0) campaign.quotedPrice.toString() else "")
                    }
                    var adminNote by remember(campaign.id, campaign.adminNotes) { mutableStateOf(campaign.adminNotes) }
                    val campaignCurrency = campaign.countryCode.takeIf { it.isNotBlank() }
                        ?.let { MarketplaceRegions.currencyCodeForCountry(it) } ?: activeCurrency
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(campaign.headline, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(campaign.businessName + " · " + campaign.advertiserName, style = MaterialTheme.typography.bodySmall)
                            Text(campaign.placementLabels + " · " + campaign.categoryTargets.joinToString() +
                                " · " + campaign.requestedDurationDays + " day(s)", style = MaterialTheme.typography.bodySmall)
                            Text("Status: " + campaign.statusEnum.label + " · Payment: " + campaign.paymentStatusEnum.label,
                                style = MaterialTheme.typography.labelSmall)
                            OutlinedTextField(value = quoteText,
                                onValueChange = { quoteText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(12) },
                                label = { Text("Quote amount (" + campaignCurrency + ")") },
                                modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(value = adminNote, onValueChange = { adminNote = it.take(400) },
                                label = { Text("Payment instructions / admin note") },
                                modifier = Modifier.fillMaxWidth(), minLines = 2)
                            if (campaign.status == AdCampaignStatus.SUBMITTED.name) {
                                Button(onClick = {
                                    onQuote(campaign.id, quoteText.toDoubleOrNull() ?: 0.0, campaignCurrency, adminNote.trim())
                                }, enabled = !isBusy && (quoteText.toDoubleOrNull() ?: 0.0) > 0.0,
                                    modifier = Modifier.fillMaxWidth()) { Text("Send quote and payment instructions") }
                            }
                            if (campaign.status == AdCampaignStatus.PAYMENT_PENDING.name &&
                                campaign.paymentStatus == AdPaymentStatus.AWAITING_MANUAL_CONFIRMATION.name) {
                                Button(onClick = { onVerifyPayment(campaign.id) }, enabled = !isBusy,
                                    modifier = Modifier.fillMaxWidth()) { Text("Confirm payment received") }
                            }
                            if (campaign.status == AdCampaignStatus.PAYMENT_PENDING.name &&
                                campaign.paymentStatus == AdPaymentStatus.VERIFIED.name) {
                                Button(onClick = { onPublish(campaign.id) }, enabled = !isBusy,
                                    modifier = Modifier.fillMaxWidth()) { Text("Publish campaign now") }
                            }
                            if (campaign.status == AdCampaignStatus.LIVE.name) {
                                TextButton(onClick = { onPause(campaign.id) }, enabled = !isBusy) { Text("Pause campaign") }
                            }
                            if (campaign.status != AdCampaignStatus.LIVE.name &&
                                campaign.status != AdCampaignStatus.COMPLETED.name &&
                                campaign.status != AdCampaignStatus.REJECTED.name &&
                                campaign.paymentStatus != AdPaymentStatus.VERIFIED.name) {
                                TextButton(onClick = {
                                    onReject(campaign.id, adminNote.ifBlank { "Campaign rejected by admin." })
                                }, enabled = !isBusy) { Text("Reject request", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }
        }
    }
}

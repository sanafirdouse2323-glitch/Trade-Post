package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.AdPlacement
import com.example.model.AdvertisingCampaign
import com.example.ui.theme.LocalAiAccentColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdvertiserShowcaseSheet(
    liveCampaigns: List<AdvertisingCampaign>,
    activeAreaLabel: String,
    isAdmin: Boolean,
    onOpenAdvertise: () -> Unit,
    onOpenAdminAds: () -> Unit,
    onOpenTransparency: () -> Unit,
    onOpenCampaign: (AdvertisingCampaign) -> Unit,
    onDismiss: () -> Unit,
    activeListingsInAreaCount: Int = 0,
    onPreviewPopupAd: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberAppHaptics()
    val aiColors = LocalAiAccentColors.current

    var previewPlacement by rememberSaveable { mutableStateOf(AdPlacement.HOMEPAGE_HERO) }
    var sampleBrand by rememberSaveable { mutableStateOf("Corner Bookshop & Café") }
    var sampleHeadline by rememberSaveable { mutableStateOf("10% off textbooks & study coffee this week") }
    var sampleBody by rememberSaveable { mutableStateOf("Show your Campus Marketplace Pass or stop by downtown. Clearly labeled local sponsor.") }
    var sampleUrl by rememberSaveable { mutableStateOf("https://example.com") }
    val currentlyLive = remember(liveCampaigns) { liveCampaigns.filter { it.isCurrentlyLive() } }
    val readinessChecks = remember(sampleBrand, sampleHeadline, sampleUrl) {
        evaluateAdCreativeReadiness(sampleBrand, sampleHeadline, sampleUrl)
    }
    val passedChecksCount = readinessChecks.count { it.passed }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("advertiser_showcase_sheet")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(aiColors.container)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Campaign,
                            contentDescription = null,
                            tint = aiColors.accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Partner & Sponsor Ads",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "How external advertisers reach $activeAreaLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_advertiser_sheet_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Advertiser Showcase")
                }
            }

            // Why advertisers use LocalTrust
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Text(
                        text = "Built for Local & Campus Brands",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "External sponsors stay clearly separated from neighbor listings — no pop-up spam, no cross-site tracking, and transparent Sponsored labels compliant with DSA / FTC / OSA rules.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SponsorPillar(Icons.Filled.LocationOn, "Geo-Targeted", Modifier.weight(1f))
                        SponsorPillar(Icons.Filled.School, "Campus Reach", Modifier.weight(1f))
                        SponsorPillar(Icons.Filled.Shield, "DSA Transparent", Modifier.weight(1f))
                    }
                }
            }

            // Active third-party sponsored ads (real Firestore campaigns only)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (currentlyLive.isNotEmpty()) {
                        "Live Sponsor Campaigns (${currentlyLive.size})"
                    } else {
                        "Live Sponsor Campaigns"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (currentlyLive.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No paid external campaigns are live in $activeAreaLabel right now. Use the interactive preview below to see how your brand would appear.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    currentlyLive.take(3).forEach { campaign ->
                        Card(
                            onClick = { onOpenCampaign(campaign) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                if (campaign.imageUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = campaign.imageUrl,
                                        contentDescription = campaign.businessName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(50)) {
                                        Text(
                                            text = "SPONSORED",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(campaign.headline, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(campaign.businessName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

            // Interactive Ad Placement Previewer (honestly marked as preview)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Interactive Ad Placement Preview",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AdPlacement.entries.forEach { placement ->
                        FilterChip(
                            selected = previewPlacement == placement,
                            onClick = {
                                haptics.tick()
                                previewPlacement = placement
                            },
                            label = { Text(placement.label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("ad_preview_placement_${placement.name.lowercase()}")
                        )
                    }
                }

                // Live mock preview card — explicitly watermarked NOT LIVE
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    border = BorderStroke(1.2.dp, aiColors.accent.copy(alpha = 0.5f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("advertiser_preview_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(color = aiColors.container, shape = RoundedCornerShape(50)) {
                                Text(
                                    text = "AD PREVIEW · NOT LIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = aiColors.onContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = previewPlacement.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(if (previewPlacement == AdPlacement.HOMEPAGE_HERO) 72.dp else 56.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer)
                            ) {
                                Icon(
                                    imageVector = when (previewPlacement) {
                                        AdPlacement.HOMEPAGE_HERO -> Icons.Filled.Campaign
                                        AdPlacement.HOMEPAGE_SPONSORED -> Icons.Filled.Storefront
                                        AdPlacement.CATEGORY_BANNER -> Icons.Filled.Public
                                        AdPlacement.CATEGORY_FEED -> Icons.Filled.VerifiedUser
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = sampleHeadline.ifBlank { "Your ad headline appears here" },
                                    style = if (previewPlacement == AdPlacement.HOMEPAGE_HERO) {
                                        MaterialTheme.typography.titleMedium
                                    } else {
                                        MaterialTheme.typography.titleSmall
                                    },
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = sampleBrand.ifBlank { "Your Business Name" },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = sampleBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Advertisement · Paid by ${sampleBrand.ifBlank { "Advertiser" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = {
                                onDismiss()
                                onOpenTransparency()
                            }) {
                                Text("Why this ad?", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = sampleBrand,
                    onValueChange = { sampleBrand = it.take(60) },
                    label = { Text("Try your advertiser / brand name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = sampleHeadline,
                    onValueChange = { sampleHeadline = it.take(80) },
                    label = { Text("Try an offer or headline") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = sampleUrl,
                    onValueChange = { sampleUrl = it.take(160) },
                    label = { Text("Destination link (HTTPS)") },
                    placeholder = { Text("https://yourshop.com/offer") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ad_preview_url_input")
                )

                // Deterministic Ad Policy & Creative Readiness Check (zero fake impressions)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ad_readiness_card")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Creative Policy Readiness",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = if (passedChecksCount == readinessChecks.size) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                },
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "$passedChecksCount/${readinessChecks.size} checks",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (passedChecksCount == readinessChecks.size) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    },
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (activeListingsInAreaCount > 0) {
                            Text(
                                text = "Active local catalog context: $activeListingsInAreaCount live listings in $activeAreaLabel (impressions are tracked server-side once live).",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        readinessChecks.forEach { check ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (check.passed) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                                    contentDescription = null,
                                    tint = if (check.passed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = check.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (check.passed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Booking / Preview / Admin actions
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = {
                        haptics.tick()
                        onDismiss()
                        onOpenAdvertise()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("showcase_book_ad_button")
                ) {
                    Icon(Icons.Filled.Campaign, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Book Sponsored Ad")
                }
                if (onPreviewPopupAd != null) {
                    OutlinedButton(
                        onClick = {
                            haptics.tick()
                            onDismiss()
                            onPreviewPopupAd()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("showcase_preview_popup_ad_button")
                    ) {
                        Text("Preview Pop-Up Ad")
                    }
                } else if (isAdmin) {
                    OutlinedButton(
                        onClick = {
                            haptics.tick()
                            onDismiss()
                            onOpenAdminAds()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Admin Queue")
                    }
                }
            }
            if (isAdmin && onPreviewPopupAd != null) {
                OutlinedButton(
                    onClick = {
                        haptics.tick()
                        onDismiss()
                        onOpenAdminAds()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Admin Queue")
                }
            }
        }
    }
}

@Composable
private fun SponsorPillar(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

internal data class AdReadinessCheck(
    val label: String,
    val passed: Boolean
)

internal fun evaluateAdCreativeReadiness(
    brand: String,
    headline: String,
    destinationUrl: String
): List<AdReadinessCheck> {
    val cleanBrand = brand.trim()
    val cleanHeadline = headline.trim()
    val cleanUrl = destinationUrl.trim()
    val blockedTerms = listOf("guaranteed profit", "crypto giveaway", "double your money", "wire transfer", "gift card only")
    val hasBlockedTerm = blockedTerms.any {
        cleanHeadline.contains(it, ignoreCase = true) || cleanBrand.contains(it, ignoreCase = true)
    }
    val hasValidHttps = cleanUrl.startsWith("https://", ignoreCase = true) && cleanUrl.length > 10 && !cleanUrl.contains(" ")

    return listOf(
        AdReadinessCheck("Advertiser name clearly stated (≥ 2 chars)", cleanBrand.length >= 2),
        AdReadinessCheck("Clear offer headline (10–80 chars)", cleanHeadline.length in 10..80),
        AdReadinessCheck("Secure HTTPS destination link", hasValidHttps),
        AdReadinessCheck("No high-risk / prohibited ad claims", !hasBlockedTerm)
    )
}

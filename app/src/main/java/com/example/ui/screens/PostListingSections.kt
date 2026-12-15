package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ai.AiListingAnalysis
import com.example.ai.MediaPickerUtils
import com.example.model.ListingCategory
import com.example.model.ListingStatus
import com.example.model.MarketplaceRegions
import com.example.model.MonetizationPlan
import com.example.model.PromotionTier
import com.example.model.SafeMeetupZone
import com.example.model.toSeoSlug
import com.example.ui.components.RegionSelection
import com.example.ui.components.SeoPreviewCard
import com.example.ui.state.AiTaskState

@Composable
internal fun PostListingPhotosCard(
    photoUrls: List<String>,
    isEncodingPhotos: Boolean,
    photoPickerError: String?,
    isAiLoading: Boolean,
    onAddPhotosClick: () -> Unit,
    onRemovePhotoAt: (Int) -> Unit,
    onAutoFillFromFirstPhoto: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Photos (${photoUrls.size}/5)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Add up to 5 real photos — compressed cleanly with GPS EXIF stripped.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onAddPhotosClick,
                    enabled = !isEncodingPhotos && photoUrls.size < 5,
                    modifier = Modifier.testTag("post_add_photos_button")
                ) {
                    if (isEncodingPhotos) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isEncodingPhotos) "Adding..." else "Add Photos")
                }
            }

            photoPickerError?.let { err ->
                Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            if (photoUrls.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(photoUrls) { index, photoRef ->
                        Box(modifier = Modifier.size(92.dp)) {
                            AsyncImage(
                                model = MediaPickerUtils.decodeDisplayModel(photoRef),
                                contentDescription = "Listing photo ${index + 1}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                shape = CircleShape,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(24.dp)
                                    .clickable { onRemovePhotoAt(index) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Remove photo",
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = onAutoFillFromFirstPhoto,
                    enabled = !isAiLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("autofill_from_first_photo_button")
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Auto-Fill Listing from 1st Photo")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PostListingAiCopilotCard(
    activeCurrencyCode: String,
    countryCode: String,
    aiPickerError: String?,
    aiAnalysisState: AiTaskState<AiListingAnalysis>,
    onScoreDraftClick: () -> Unit,
    onAnalyzePhotoClick: () -> Unit,
    onAnalyzePdfClick: () -> Unit,
    onApplyResult: (AiListingAnalysis) -> Unit,
    onClearAiAnalysis: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text("AI Listing Co-Pilot", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Auto-fill from a photo or PDF, or score your draft & pricing. Avoid sensitive IDs or payment info.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onScoreDraftClick,
                    enabled = aiAnalysisState !is AiTaskState.Loading
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Score & Check ($activeCurrencyCode)")
                }
                OutlinedButton(
                    onClick = onAnalyzePhotoClick,
                    enabled = aiAnalysisState !is AiTaskState.Loading
                ) {
                    Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("From Photo")
                }
                OutlinedButton(
                    onClick = onAnalyzePdfClick,
                    enabled = aiAnalysisState !is AiTaskState.Loading
                ) {
                    Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("From PDF")
                }
            }

            aiPickerError?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            when (aiAnalysisState) {
                is AiTaskState.Loading -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Analyzing in $activeCurrencyCode with Gemini...", style = MaterialTheme.typography.bodySmall)
                    }
                }
                is AiTaskState.Error -> {
                    Text(aiAnalysisState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                is AiTaskState.Success -> {
                    val result = aiAnalysisState.data
                    val suggestedPriceFormatted = MarketplaceRegions.formatCurrencyAmount(
                        amount = result.suggestedPrice,
                        currencyCode = result.currencyCode.ifBlank { activeCurrencyCode },
                        countryCode = countryCode
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Quality Score: ${result.score}/100",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = result.verdict,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (result.suggestedPrice > 0.0) {
                                Text(
                                    text = "Suggested local price (${result.currencyCode.ifBlank { activeCurrencyCode }}): $suggestedPriceFormatted",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            result.tips.forEach { tip ->
                                Text("• $tip", style = MaterialTheme.typography.bodySmall)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onApplyResult(result) }) {
                                    Text("Apply Suggestions")
                                }
                                TextButton(onClick = onClearAiAnalysis) {
                                    Text("Dismiss")
                                }
                            }
                        }
                    }
                }
                else -> Unit
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PostListingSafeMeetupCard(
    recommendedSafeZones: List<SafeMeetupZone>,
    safeZoneName: String,
    onSafeZoneNameChange: (String) -> Unit,
    buyerProtectionEnabled: Boolean,
    onBuyerProtectionChange: (Boolean) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text("Safe Meetup & Buyer Protection", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = "Pick a well-lit public Safe-Exchange Zone near you or type a preferred public venue.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                recommendedSafeZones.take(3).forEach { zone ->
                    val selected = safeZoneName == zone.name
                    FilterChip(
                        selected = selected,
                        onClick = { onSafeZoneNameChange(zone.name) },
                        label = { Text("${zone.name} (${zone.zoneType})", style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
            OutlinedTextField(
                value = safeZoneName,
                onValueChange = { if (it.length <= 100) onSafeZoneNameChange(it) },
                label = { Text("Preferred Safe Meetup Zone") },
                placeholder = { Text(recommendedSafeZones.firstOrNull()?.name ?: "Central Station / Police Safe Zone") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text("Safe-Meetup Order Tracking", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Coordinate public safe-zone handover & pay-on-pickup status tracking",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = buyerProtectionEnabled,
                    onCheckedChange = onBuyerProtectionChange,
                    modifier = Modifier.testTag("post_escrow_switch")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PostListingAttributesAndSeoSection(
    category: ListingCategory,
    attributesMap: MutableMap<String, String>,
    title: String,
    tagsText: String,
    onTagsTextChange: (String) -> Unit,
    parsedTags: List<String>,
    isEditing: Boolean
) {
    var showTagsAndSeo by remember(isEditing) { mutableStateOf(tagsText.isNotBlank() || isEditing) }
    LaunchedEffect(tagsText) {
        if (tagsText.isNotBlank()) showTagsAndSeo = true
    }

    // Category-Specific Custom Fields
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "4. ${category.shortLabel} Details",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Attributes help neighbors filter your listing accurately.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            category.customFields.forEach { field ->
                if (field.options.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(field.label, style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            field.options.forEach { opt ->
                                val selected = attributesMap[field.key] == opt
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        if (selected) attributesMap.remove(field.key)
                                        else attributesMap[field.key] = opt
                                    },
                                    label = { Text(opt) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = attributesMap[field.key] ?: "",
                        onValueChange = { value ->
                            if (value.length <= 100) {
                                if (value.isBlank()) attributesMap.remove(field.key)
                                else attributesMap[field.key] = value
                            }
                        },
                        label = { Text(field.label) },
                        placeholder = { Text(field.placeholder) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showTagsAndSeo = !showTagsAndSeo }
                    .padding(vertical = 6.dp)
            ) {
                Text(
                    text = "Optional: Search Tags & Link Preview",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = if (showTagsAndSeo) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (showTagsAndSeo) "Hide search tags and link preview" else "Show search tags and link preview",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            AnimatedVisibility(visible = showTagsAndSeo) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = tagsText,
                        onValueChange = onTagsTextChange,
                        label = { Text("Search keywords (comma-separated)") },
                        placeholder = { Text("e.g. solid-oak, local-pickup, studio") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    SeoPreviewCard(
                        slugPrefix = "l",
                        slug = toSeoSlug(title.ifBlank { "your-listing-title" }),
                        title = title,
                        tags = parsedTags
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PostListingPlacementAndStatusSection(
    isEditing: Boolean,
    activePlan: MonetizationPlan,
    availablePromoCredits: Long,
    activeCurrencyCode: String,
    regionSelection: RegionSelection,
    selectedTier: PromotionTier,
    effectivePayOneTime: Boolean,
    onSelectTier: (PromotionTier, Boolean) -> Unit,
    onSelectPayOneTime: (Boolean) -> Unit,
    status: ListingStatus,
    onSelectStatus: (ListingStatus) -> Unit
) {
    if (!isEditing) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("5. Boost Visibility (Optional)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Plan: ${activePlan.label} · Use credits or pay once",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "$availablePromoCredits cr",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                PromotionTier.entries.forEach { tier ->
                    val hasCredits = availablePromoCredits >= tier.creditCost
                    val isSelected = selectedTier == tier
                    Surface(
                        color = if (isSelected) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(14.dp),
                        onClick = {
                            onSelectTier(tier, tier != PromotionTier.NONE && !hasCredits)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(14.dp)
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (tier != PromotionTier.NONE) {
                                        Icon(
                                            imageVector = if (tier == PromotionTier.FEATURED_TOP) Icons.Filled.Star else Icons.Filled.Bolt,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(tier.label, style = MaterialTheme.typography.titleSmall)
                                }
                                Text(
                                    text = tier.localizedSummary(activeCurrencyCode, regionSelection.countryCode),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (tier == PromotionTier.NONE) "Free" else "${tier.creditCost} cr",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (tier != PromotionTier.NONE) {
                                    Text(
                                        text = "or ${tier.localizedOneTimePriceLabel(activeCurrencyCode, regionSelection.countryCode)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                        }
                    }
                }

                if (selectedTier != PromotionTier.NONE) {
                    val hasCredits = availablePromoCredits >= selectedTier.creditCost
                    val localizedTierFee = selectedTier.localizedOneTimePriceLabel(activeCurrencyCode, regionSelection.countryCode)
                    Text(
                        text = "Payment Method for ${selectedTier.badgeText}",
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !effectivePayOneTime,
                            enabled = hasCredits,
                            onClick = { if (hasCredits) onSelectPayOneTime(false) },
                            label = {
                                Text(
                                    if (hasCredits) "Use Plan Credits (${selectedTier.creditCost} cr)"
                                    else "Plan Credits (Need ${selectedTier.creditCost} cr)"
                                )
                            }
                        )
                        FilterChip(
                            selected = effectivePayOneTime,
                            onClick = { onSelectPayOneTime(true) },
                            leadingIcon = {
                                Icon(Icons.Filled.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Pay One-Time ($localizedTierFee)") }
                        )
                    }
                }
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Listing Status", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(ListingStatus.ACTIVE, ListingStatus.RESERVED, ListingStatus.PAUSED, ListingStatus.SOLD).forEach { st ->
                    FilterChip(
                        selected = status == st,
                        onClick = { onSelectStatus(st) },
                        label = { Text(st.label) }
                    )
                }
            }
        }
    }
}

@Composable
internal fun OneTimeBoostCheckoutDialog(
    title: String,
    selectedTier: PromotionTier,
    activeCurrencyCode: String,
    countryCode: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val localizedFee = selectedTier.localizedOneTimePriceLabel(activeCurrencyCode, countryCode)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Publish & Request Paid Boost") },
        text = {
            Text(
                "Publish \"${title.trim()}\" and log a ${selectedTier.label} boost request ($localizedFee $activeCurrencyCode) as Pending Payment Verification. Paid boosts activate once billing is confirmed."
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_one_time_publish_button")
            ) {
                Text("Request Boost ($localizedFee) & Publish")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.example.model.CategorySelection
import com.example.model.ConditionMismatchReport
import com.example.model.LISTING_CONDITION_OPTIONS
import com.example.model.ListingCategory
import com.example.model.ListingStatus
import com.example.model.MarketplaceRegions
import com.example.model.MonetizationPlan
import com.example.model.PromotionTier
import com.example.model.SafeMeetupZone
import com.example.model.VisualConditionAssessment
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
    onAutoFillFromFirstPhoto: () -> Unit,
    onMovePhotoLeft: (Int) -> Unit = {},
    onMovePhotoRight: (Int) -> Unit = {},
    onSetCoverPhoto: (Int) -> Unit = {},
    visualConditionState: AiTaskState<VisualConditionAssessment> = AiTaskState.Idle,
    currentCondition: String = "",
    onInspectPhotoConditionClick: () -> Unit = {},
    onApplyDetectedCondition: (String) -> Unit = {}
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
                    Text("1. Photos (${photoUrls.size}/5)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Add up to 5 real photos, reorder them, or set a cover image (GPS EXIF stripped).",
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
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(modifier = Modifier.size(116.dp)) {
                                AsyncImage(
                                    model = MediaPickerUtils.decodeDisplayModel(photoRef),
                                    contentDescription = "Listing photo ${index + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(
                                            width = if (index == 0) 2.dp else 1.dp,
                                            color = if (index == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                )
                                Surface(
                                    color = if (index == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(4.dp)
                                        .then(
                                            if (index > 0) {
                                                Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clickable { onSetCoverPhoto(index) }
                                            } else Modifier
                                        )
                                ) {
                                    Text(
                                        text = if (index == 0) "Cover" else "Make Cover",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (index == 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(2.dp)
                                        .minimumInteractiveComponentSize()
                                        .size(26.dp)
                                        .clickable { onRemovePhotoAt(index) }
                                        .testTag("remove_photo_$index")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Remove photo ${index + 1}",
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                            if (photoUrls.size > 1) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable(enabled = index > 0) { onMovePhotoLeft(index) }
                                            .testTag("move_photo_left_$index")
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Move photo ${index + 1} left",
                                            tint = if (index > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                            modifier = Modifier.padding(6.dp).size(14.dp)
                                        )
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable(enabled = index < photoUrls.lastIndex) { onMovePhotoRight(index) }
                                            .testTag("move_photo_right_$index")
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = "Move photo ${index + 1} right",
                                            tint = if (index < photoUrls.lastIndex) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                            modifier = Modifier.padding(6.dp).size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                when (visualConditionState) {
                    is AiTaskState.Loading -> {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(10.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text(
                                    text = "Gemini Visual AI checking whether item looks New or Used...",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                    is AiTaskState.Success -> {
                        val assessment = visualConditionState.data
                        val isApplied = currentCondition.equals(assessment.detectedCondition, ignoreCase = true)
                        Surface(
                            color = if (assessment.looksBrandNew) {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                .testTag("visual_condition_result_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (assessment.looksBrandNew) {
                                            "Visual AI: Brand New (${assessment.detectedCondition})"
                                        } else {
                                            "Visual AI: ${assessment.detectedCondition} (Not Brand New)"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${assessment.confidence} conf.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (assessment.evidence.isNotBlank()) {
                                    Text(
                                        text = assessment.evidence,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (!isApplied && assessment.detectedCondition.isNotBlank()) {
                                    TextButton(
                                        onClick = { onApplyDetectedCondition(assessment.detectedCondition) },
                                        modifier = Modifier.testTag("use_visual_condition_chip")
                                    ) {
                                        Text("Set Condition to ${assessment.detectedCondition}")
                                    }
                                }
                            }
                        }
                    }
                    is AiTaskState.Error -> {
                        Text(
                            text = visualConditionState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    else -> Unit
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
                OutlinedButton(
                    onClick = onInspectPhotoConditionClick,
                    enabled = visualConditionState !is AiTaskState.Loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inspect_photo_condition_button")
                ) {
                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (visualConditionState is AiTaskState.Success) "Re-Check Photo Condition"
                        else "Determine Condition (New / Used) from Photos"
                    )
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
                            if (result.detectedCondition.isNotBlank()) {
                                Text(
                                    text = "Visual Condition: ${result.detectedCondition}" +
                                        if (result.visualConditionEvidence.isNotBlank()) " · ${result.visualConditionEvidence}" else "",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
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

@Composable
internal fun VisualConditionMismatchBanner(
    mismatch: ConditionMismatchReport,
    confirmOverride: Boolean,
    overrideNote: String,
    onApplyVisualCondition: (String) -> Unit,
    onToggleConfirmOverride: (Boolean) -> Unit,
    onOverrideNoteChange: (String) -> Unit,
    showValidationHighlight: Boolean = false
) {
    Surface(
        color = if (mismatch.isHighRisk || showValidationHighlight) {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
        } else {
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (showValidationHighlight && !confirmOverride) 1.5.dp else 1.dp,
                color = if (mismatch.isHighRisk || (showValidationHighlight && !confirmOverride)) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.tertiary
                },
                shape = RoundedCornerShape(14.dp)
            )
            .testTag("visual_condition_mismatch_banner")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null,
                    tint = if (mismatch.isHighRisk || showValidationHighlight) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.tertiary
                    },
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Visual AI Condition Mismatch",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (mismatch.claimedLabel.isNotBlank()) {
                Text(
                    text = "Your listing states: ${mismatch.claimedLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = "Photo inspection suggests \"${mismatch.visualDetectedCondition}\": ${mismatch.visualEvidence}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (mismatch.visualDetectedCondition.isNotBlank()) {
                Button(
                    onClick = { onApplyVisualCondition(mismatch.visualDetectedCondition) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("apply_visual_condition_button")
                ) {
                    Text("Switch Condition to \"${mismatch.visualDetectedCondition}\"")
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Keep my wording anyway",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Confirm item & photos accurately support your wording (buyers see a visual AI check note).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = confirmOverride,
                    onCheckedChange = onToggleConfirmOverride,
                    modifier = Modifier.testTag("confirm_condition_override_switch")
                )
            }
            AnimatedVisibility(visible = confirmOverride) {
                OutlinedTextField(
                    value = overrideNote,
                    onValueChange = { if (it.length <= 80) onOverrideNoteChange(it) },
                    label = { Text("Clarification for buyers (optional)") },
                    placeholder = { Text("e.g. Factory seal visible in 2nd photo / dust on outer sleeve") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("condition_override_note_input")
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
    isEditing: Boolean,
    countryCode: String = "",
    categorySelection: CategorySelection = CategorySelection(),
    condition: String = "",
    onConditionChange: (String) -> Unit = {},
    visualAssessment: VisualConditionAssessment? = null,
    conditionMismatch: ConditionMismatchReport = ConditionMismatchReport(hasMismatch = false),
    confirmConditionOverride: Boolean = false,
    conditionOverrideNote: String = "",
    onToggleConditionOverride: (Boolean) -> Unit = {},
    onConditionOverrideNoteChange: (String) -> Unit = {},
    onApplyVisualCondition: (String) -> Unit = { cond ->
        onConditionChange(cond)
        attributesMap["condition"] = cond
    },
    showValidationHighlight: Boolean = false
) {
    var showTagsAndSeo by remember(isEditing) { mutableStateOf(tagsText.isNotBlank() || isEditing) }
    LaunchedEffect(tagsText) {
        if (tagsText.isNotBlank()) showTagsAndSeo = true
    }

    val isJobs = categorySelection.level2.equals("Jobs", ignoreCase = true)
    val showConditionPicker = category != ListingCategory.SERVICES &&
        category != ListingCategory.COMMUNITY &&
        !isJobs
    val regionalFields = remember(category, countryCode, categorySelection.level1, categorySelection.level2) {
        category.regionalCustomFields(
            countryCode = countryCode,
            level1Category = categorySelection.level1,
            level2Category = categorySelection.level2
        ).filterNot { showConditionPicker && it.key == "condition" }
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
                text = if (isJobs) "Jobs Details" else "${categorySelection.level1.ifBlank { category.shortLabel }} Specifications",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Attributes and condition help neighbors filter your listing accurately.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (showConditionPicker) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Condition", style = MaterialTheme.typography.labelLarge)
                        if (visualAssessment != null && visualAssessment.detectedCondition.isNotBlank()) {
                            Text(
                                text = "Photo AI: ${visualAssessment.detectedCondition}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LISTING_CONDITION_OPTIONS.forEach { opt ->
                            val selected = condition.equals(opt, ignoreCase = true)
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    val next = if (selected) "" else opt
                                    onConditionChange(next)
                                    if (next.isBlank()) attributesMap.remove("condition")
                                    else attributesMap["condition"] = next
                                },
                                label = { Text(opt) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                modifier = Modifier.testTag("post_condition_${opt.lowercase().replace(' ', '_')}")
                            )
                        }
                    }
                }
            }

            if (conditionMismatch.hasMismatch) {
                VisualConditionMismatchBanner(
                    mismatch = conditionMismatch,
                    confirmOverride = confirmConditionOverride,
                    overrideNote = conditionOverrideNote,
                    onApplyVisualCondition = onApplyVisualCondition,
                    onToggleConfirmOverride = onToggleConditionOverride,
                    onOverrideNoteChange = onConditionOverrideNoteChange,
                    showValidationHighlight = showValidationHighlight
                )
            }

            regionalFields.forEach { field ->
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

package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ai.AiListingAnalysis
import com.example.ai.MediaPickerUtils
import com.example.model.AiPhotoAssistanceResult
import com.example.model.BoostGuaranteePolicy
import com.example.model.CarryabilityEstimator
import com.example.model.CarryabilityTier
import com.example.model.CategoryAttributeRegistry
import com.example.model.CategorySelection
import com.example.model.ComparablePriceGuidance
import com.example.model.ConditionMismatchReport
import com.example.model.ExchangeMode
import com.example.model.LISTING_CONDITION_OPTIONS
import com.example.model.ListingCategory
import com.example.model.ListingIntent
import com.example.model.ListingStatus
import com.example.model.MarketplaceCategories
import com.example.model.MarketplaceRegions
import com.example.model.MonetizationPlan
import com.example.model.OnDevicePhotoReport
import com.example.model.PhotoQualitySeverity
import com.example.model.PromotionTier
import com.example.model.SafeMeetupZone
import com.example.model.StudentListingMeta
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
    onApplyDetectedCondition: (String) -> Unit = {},
    onDevicePhotoReports: List<OnDevicePhotoReport> = emptyList(),
    photoAssistanceState: AiTaskState<AiPhotoAssistanceResult> = AiTaskState.Idle,
    onCheckPhotoQualityClick: () -> Unit = {},
    onScanWithCameraClick: (() -> Unit)? = null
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
                    val totalCompressedKb = photoUrls.sumOf { MediaPickerUtils.estimateDataUriBytes(it) } / 1024
                    Text(
                        text = if (photoUrls.isNotEmpty() && totalCompressedKb > 0) {
                            "Auto-compressed WebP · ~${totalCompressedKb} KB total · GPS EXIF stripped."
                        } else {
                            "Add up to 5 real photos — auto-compressed to WebP with GPS EXIF stripped."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onScanWithCameraClick != null) {
                        OutlinedButton(
                            onClick = onScanWithCameraClick,
                            enabled = !isEncodingPhotos && photoUrls.size < 5,
                            modifier = Modifier.testTag("post_camera_scan_button")
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Camera")
                        }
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
                        Text(if (isEncodingPhotos) "Adding..." else "Photos")
                    }
                }
            }

            photoPickerError?.let { err ->
                Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            if (photoUrls.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(photoUrls, key = { index, ref -> "${index}_${ref.take(40)}" }) { index, photoRef ->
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
                                IconButton(
                                    onClick = { onRemovePhotoAt(index) },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .testTag("remove_photo_$index")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
                                            .border(
                                                width = 1.dp,
                                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                                shape = CircleShape
                                            )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Remove photo ${index + 1}",
                                            tint = MaterialTheme.colorScheme.onSurface,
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

                if (onDevicePhotoReports.isNotEmpty()) {
                    val reportsWithIssues = onDevicePhotoReports.filter { it.hasIssues }
                    val hasCritical = reportsWithIssues.any { r ->
                        r.issues.any { it.severity == PhotoQualitySeverity.CRITICAL }
                    }
                    Surface(
                        color = when {
                            hasCritical -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                            reportsWithIssues.isNotEmpty() -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                            else -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("on_device_photo_checks_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = when {
                                    reportsWithIssues.isEmpty() ->
                                        "On-device photo checks: ${onDevicePhotoReports.size} photo(s) sharp, well-lit & unique"
                                    hasCritical ->
                                        "Photo alerts (${reportsWithIssues.size} photo(s) need attention)"
                                    else ->
                                        "Photo suggestions (${reportsWithIssues.size} photo(s) can be improved)"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (hasCritical) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                            reportsWithIssues.forEach { report ->
                                report.issues.forEach { issue ->
                                    Text(
                                        text = "• Photo ${report.slotIndex + 1}: ${issue.message}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (issue.severity == PhotoQualitySeverity.CRITICAL) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                when (photoAssistanceState) {
                    is AiTaskState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text("Reviewing photo framing, clarity, and suitability...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    is AiTaskState.Error -> {
                        Text(
                            text = photoAssistanceState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    is AiTaskState.Success -> {
                        val assist = photoAssistanceState.data
                        Surface(
                            color = if (assist.isClean) {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_photo_assistance_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (assist.isClean) "Photo Quality Review: Looks good" else "Photo Quality Review: Needs better photos",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                if (assist.overallSummary.isNotBlank()) {
                                    Text(assist.overallSummary, style = MaterialTheme.typography.bodySmall)
                                }
                                if (assist.hasWatermarkOrStockRisk) {
                                    Text(
                                        text = "• Watermark or stock-photo pattern detected — upload real photos of your item.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                if (assist.prohibitedSignal.isNotBlank()) {
                                    Text(
                                        text = "• Safety review note: ${assist.prohibitedSignal}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                assist.itemNotes.forEach { note ->
                                    if (!note.isSuitable || note.suggestion.isNotBlank()) {
                                        Text(
                                            text = "• Photo ${note.slotIndex + 1} (${note.clarity}): ${note.suggestion}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                                assist.recommendedTips.forEach { tip ->
                                    Text("• Tip: $tip", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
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
                    Text("Draft Title & Details from 1st Photo")
                }
                OutlinedButton(
                    onClick = onCheckPhotoQualityClick,
                    enabled = photoAssistanceState !is AiTaskState.Loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("check_photo_quality_button")
                ) {
                    Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Check Photo Quality & Duplicates (AI)")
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
    onClearAiAnalysis: () -> Unit,
    currentTitle: String = "",
    currentDescription: String = "",
    currentCategory: ListingCategory = ListingCategory.PRODUCTS,
    currentCondition: String = "",
    currentTagsText: String = "",
    onApplySelectedFields: ((title: String?, description: String?, category: ListingCategory?, tags: List<String>?, condition: String?) -> Unit)? = null,
    onApplyExtraAiFields: ((specs: Map<String, String>, carryability: CarryabilityTier, dimensions: String) -> Unit)? = null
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
                    Text("AI Listing Assistant", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Suggests a clear title, description, category, specs, carryability, and tags for you to review before publishing.",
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
                    Text("Suggest Copy from Details")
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
                        Text("Drafting suggestions with Gemini...", style = MaterialTheme.typography.bodySmall)
                    }
                }
                is AiTaskState.Error -> {
                    Text(aiAnalysisState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                is AiTaskState.Success -> {
                    val result = aiAnalysisState.data
                    var approveTitle by remember(result) { mutableStateOf(result.suggestedTitle.isNotBlank()) }
                    var approveDesc by remember(result) { mutableStateOf(result.suggestedDescription.isNotBlank()) }
                    var approveCategory by remember(result) { mutableStateOf(result.suggestedCategory != currentCategory) }
                    var approveTags by remember(result) { mutableStateOf(result.suggestedTags.isNotEmpty()) }
                    var approveCondition by remember(result) { mutableStateOf(result.detectedCondition.isNotBlank()) }
                    var approveSpecsAndSize by remember(result) {
                        mutableStateOf(
                            result.extractedSpecs.isNotEmpty() ||
                                result.suggestedCarryability != CarryabilityTier.NONE ||
                                result.estimatedDimensions.isNotBlank()
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                            .testTag("ai_copilot_diff_card")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Review & Approve Suggestions",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Clarity ${result.score}/100 · ${result.verdict}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (result.suggestedTitle.isNotBlank()) {
                                SuggestionDiffRow(
                                    fieldLabel = "Title",
                                    currentValue = currentTitle,
                                    suggestedValue = result.suggestedTitle,
                                    checked = approveTitle,
                                    onCheckedChange = { approveTitle = it },
                                    testTag = "approve_ai_title_checkbox"
                                )
                            }
                            if (result.suggestedDescription.isNotBlank()) {
                                SuggestionDiffRow(
                                    fieldLabel = "Description",
                                    currentValue = currentDescription,
                                    suggestedValue = result.suggestedDescription,
                                    checked = approveDesc,
                                    onCheckedChange = { approveDesc = it },
                                    testTag = "approve_ai_desc_checkbox"
                                )
                            }
                            if (result.suggestedCategory != currentCategory) {
                                SuggestionDiffRow(
                                    fieldLabel = "Category",
                                    currentValue = currentCategory.label,
                                    suggestedValue = result.suggestedCategory.label,
                                    checked = approveCategory,
                                    onCheckedChange = { approveCategory = it },
                                    testTag = "approve_ai_category_checkbox"
                                )
                            }
                            if (result.suggestedTags.isNotEmpty()) {
                                SuggestionDiffRow(
                                    fieldLabel = "Tags",
                                    currentValue = currentTagsText,
                                    suggestedValue = result.suggestedTags.joinToString(", "),
                                    checked = approveTags,
                                    onCheckedChange = { approveTags = it },
                                    testTag = "approve_ai_tags_checkbox"
                                )
                            }
                            if (result.detectedCondition.isNotBlank()) {
                                SuggestionDiffRow(
                                    fieldLabel = "Condition",
                                    currentValue = currentCondition,
                                    suggestedValue = result.detectedCondition,
                                    checked = approveCondition,
                                    onCheckedChange = { approveCondition = it },
                                    testTag = "approve_ai_condition_checkbox"
                                )
                            }
                            if (result.extractedSpecs.isNotEmpty() || result.suggestedCarryability != CarryabilityTier.NONE) {
                                val extraSummary = buildString {
                                    if (result.extractedSpecs.isNotEmpty()) {
                                        append(result.extractedSpecs.entries.joinToString(" · ") { "${it.key}: ${it.value}" })
                                    }
                                    if (result.suggestedCarryability != CarryabilityTier.NONE) {
                                        if (isNotEmpty()) append(" | ")
                                        append("Transport: ${result.suggestedCarryability.label}")
                                        if (result.estimatedDimensions.isNotBlank()) {
                                            append(" (${result.estimatedDimensions})")
                                        }
                                    }
                                }
                                SuggestionDiffRow(
                                    fieldLabel = "Extracted Specs & Pickup Size",
                                    currentValue = "Auto-fill structured filter chips",
                                    suggestedValue = extraSummary,
                                    checked = approveSpecsAndSize,
                                    onCheckedChange = { approveSpecsAndSize = it },
                                    testTag = "approve_ai_specs_checkbox"
                                )
                            }
                            result.tips.forEach { tip ->
                                Text("• $tip", style = MaterialTheme.typography.bodySmall)
                            }
                            HorizontalDivider()
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val anyChecked = (approveTitle && result.suggestedTitle.isNotBlank()) ||
                                    (approveDesc && result.suggestedDescription.isNotBlank()) ||
                                    (approveCategory && result.suggestedCategory != currentCategory) ||
                                    (approveTags && result.suggestedTags.isNotEmpty()) ||
                                    (approveCondition && result.detectedCondition.isNotBlank()) ||
                                    (approveSpecsAndSize && (result.extractedSpecs.isNotEmpty() || result.suggestedCarryability != CarryabilityTier.NONE))
                                Button(
                                    enabled = anyChecked,
                                    onClick = {
                                        val selectedCallback = onApplySelectedFields
                                        if (selectedCallback != null) {
                                            selectedCallback(
                                                result.suggestedTitle.takeIf { approveTitle && it.isNotBlank() },
                                                result.suggestedDescription.takeIf { approveDesc && it.isNotBlank() },
                                                result.suggestedCategory.takeIf { approveCategory },
                                                result.suggestedTags.takeIf { approveTags && it.isNotEmpty() },
                                                result.detectedCondition.takeIf { approveCondition && it.isNotBlank() }
                                            )
                                        } else {
                                            onApplyResult(result)
                                        }
                                        if (approveSpecsAndSize) {
                                            onApplyExtraAiFields?.invoke(
                                                result.extractedSpecs,
                                                result.suggestedCarryability,
                                                result.estimatedDimensions
                                            )
                                        }
                                        onClearAiAnalysis()
                                    },
                                    modifier = Modifier.testTag("apply_selected_ai_button")
                                ) {
                                    Text("Approve Selected")
                                }
                                TextButton(onClick = onClearAiAnalysis) {
                                    Text("Reject / Dismiss")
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

@Composable
private fun SuggestionDiffRow(
    fieldLabel: String,
    currentValue: String,
    suggestedValue: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = fieldLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Current: ${currentValue.ifBlank { "(empty)" }}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Suggested: $suggestedValue",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun ComparablePriceGuidanceCard(
    guidance: ComparablePriceGuidance,
    countryCode: String,
    onUseMedianPrice: (Double) -> Unit
) {
    Surface(
        color = if (guidance.isReliable) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .testTag("comparable_price_guidance_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Suggested Price Guidance (${guidance.scopeLabel})",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            if (!guidance.isReliable || guidance.medianPrice == null || guidance.lowPrice == null || guidance.highPrice == null) {
                Text(
                    text = "Not enough comparable listings yet (${guidance.sampleCount} of ${guidance.minComparablesNeeded} needed in ${guidance.currencyCode}).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val lowStr = MarketplaceRegions.formatCurrencyAmount(guidance.lowPrice, guidance.currencyCode, countryCode)
                val medStr = MarketplaceRegions.formatCurrencyAmount(guidance.medianPrice, guidance.currencyCode, countryCode)
                val highStr = MarketplaceRegions.formatCurrencyAmount(guidance.highPrice, guidance.currencyCode, countryCode)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Typical range: $lowStr – $highStr",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Median: $medStr (${guidance.sampleCount} comparable ads)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    OutlinedButton(
                        onClick = { onUseMedianPrice(guidance.medianPrice) },
                        modifier = Modifier.testTag("use_median_price_button")
                    ) {
                        Text("Use Median")
                    }
                }
            }
            Text(
                text = guidance.disclaimer,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
    onBuyerProtectionChange: (Boolean) -> Unit,
    isBusinessAccount: Boolean = false,
    businessAddress: String = "",
    businessHours: String = ""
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
                Text(
                    text = if (isBusinessAccount) "Store Pickup & Order Tracking" else "Safe Meetup & Buyer Protection",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Text(
                text = if (isBusinessAccount) {
                    "Commercial listings display your store/office address and opening hours instead of a public safe-exchange zone."
                } else {
                    "Pick a well-lit public Safe-Exchange Zone near you or type a preferred public venue."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (isBusinessAccount) {
                if (businessAddress.isNotBlank() || businessHours.isNotBlank()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (businessAddress.isNotBlank()) {
                            FilterChip(
                                selected = safeZoneName == businessAddress,
                                onClick = { onSafeZoneNameChange(businessAddress) },
                                label = { Text("Use Store Address", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        if (businessHours.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "Hours: $businessHours",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            } else {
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
            }
            OutlinedTextField(
                value = safeZoneName,
                onValueChange = { if (it.length <= 100) onSafeZoneNameChange(it) },
                label = { Text(if (isBusinessAccount) "Store / Pickup Address or Counter" else "Preferred Safe Meetup Zone") },
                placeholder = {
                    Text(
                        if (isBusinessAccount) {
                            businessAddress.ifBlank { "e.g. 42 Main St, Showroom / Pickup Desk" }
                        } else {
                            recommendedSafeZones.firstOrNull()?.name ?: "Central Station / Police Safe Zone"
                        }
                    )
                },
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
                        Text(
                            text = if (isBusinessAccount) "In-Store Pickup Order Tracking" else "Safe-Meetup Order Tracking",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = if (isBusinessAccount) {
                                "Track reservations, pickup ready updates, and receipt confirmation"
                            } else {
                                "Coordinate public safe-zone handover & pay-on-pickup status tracking"
                            },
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
            Text(
                text = "Seller Guidelines: Do not post illegal, counterfeit, weapon, or recalled items (GPSR / CPSC / OPSS). Disclose commercial Business status and applicable local safety/warranty info where required by your country's laws.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
    showValidationHighlight: Boolean = false,
    description: String = "",
    carryability: CarryabilityTier = CarryabilityTier.NONE,
    onCarryabilityChange: (CarryabilityTier) -> Unit = {},
    estimatedDimensions: String = "",
    onEstimatedDimensionsChange: (String) -> Unit = {},
    availableCount: Int = 1,
    onAvailableCountChange: (Int) -> Unit = {},
    garageSaleTag: String = "",
    onGarageSaleTagChange: (String) -> Unit = {},
    garageSaleWindow: String = "",
    onGarageSaleWindowChange: (String) -> Unit = {},
    existingGarageSaleTags: Map<String, Int> = emptyMap()
) {
    var showTagsAndSeo by remember(isEditing) { mutableStateOf(tagsText.isNotBlank() || isEditing) }
    LaunchedEffect(tagsText) {
        if (tagsText.isNotBlank()) showTagsAndSeo = true
    }

    val isJobs = categorySelection.level2.equals("Jobs", ignoreCase = true)
    val isLivePet = categorySelection.level1.equals("Pets", ignoreCase = true) &&
        !categorySelection.level3.equals("Pet Supplies & Accessories", ignoreCase = true)
    val showConditionPicker = CategoryAttributeRegistry.supportsProductCondition(category, categorySelection)
    val showCarryabilityPicker = CategoryAttributeRegistry.supportsCarryability(category, categorySelection)
    val regionalFields = remember(category, countryCode, categorySelection) {
        CategoryAttributeRegistry.fieldsFor(
            selection = categorySelection,
            countryCode = countryCode,
            fallbackCategory = category
        ).filterNot { showConditionPicker && it.key == "condition" }
    }
    val standardKeys = remember(regionalFields) {
        regionalFields.map { it.key }.toSet() + "condition"
    }
    val extraSpecs = attributesMap.entries.filter { (k, v) ->
        k !in standardKeys &&
            k !in StudentListingMeta.INTERNAL_KEYS &&
            !k.startsWith("cat_l") &&
            k != "visualAiCheck" &&
            v.isNotBlank()
    }
    var specKeyInput by remember { mutableStateOf("") }
    var specValInput by remember { mutableStateOf("") }
    var showGarageSaleFields by remember(isEditing, garageSaleTag) { mutableStateOf(garageSaleTag.isNotBlank()) }
    var studentIntent by remember(isEditing) {
        mutableStateOf(
            ListingIntent.entries.firstOrNull {
                it.name.equals(attributesMap[StudentListingMeta.ATTR_LISTING_INTENT], ignoreCase = true)
            } ?: ListingIntent.OFFER
        )
    }
    var studentExchangeMode by remember(isEditing) {
        mutableStateOf(
            ExchangeMode.entries.firstOrNull {
                it.name.equals(attributesMap[StudentListingMeta.ATTR_EXCHANGE_MODE], ignoreCase = true)
            } ?: ExchangeMode.SALE
        )
    }
    var studentCampusTag by remember(isEditing) {
        mutableStateOf(attributesMap[StudentListingMeta.ATTR_CAMPUS_TAG].orEmpty())
    }
    var studentPickupBy by remember(isEditing) {
        mutableStateOf(attributesMap[StudentListingMeta.ATTR_PICKUP_BY].orEmpty())
    }
    var showStudentOptions by remember(isEditing) {
        mutableStateOf(
            studentIntent == ListingIntent.WANTED ||
                studentExchangeMode != ExchangeMode.SALE ||
                studentCampusTag.isNotBlank() ||
                studentPickupBy.isNotBlank()
        )
    }

    val specSectionTitle = remember(category, categorySelection, countryCode, isJobs, isLivePet) {
        when {
            isJobs -> "Jobs Details"
            isLivePet -> "Pet Profile"
            category == ListingCategory.HOUSING || categorySelection.level1.equals("Property", ignoreCase = true) ->
                "Property Specifications"
            else -> {
                val l1Label = MarketplaceCategories.displayNameForLevel1(
                    categorySelection.level1,
                    countryCode.takeIf { it.isNotBlank() }
                ).ifBlank { category.shortLabel }
                "$l1Label Specifications"
            }
        }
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
                text = specSectionTitle,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Attributes, extracted specs, and pickup size help neighbors filter your listing accurately.",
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

            // Structured Spec Chips (AI-extracted or manual key:value filters)
            HorizontalDivider()
            Text("Filterable Item Specs (Storage, Dimensions, Color...)", style = MaterialTheme.typography.labelLarge)
            if (extraSpecs.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    extraSpecs.forEach { (k, v) ->
                        val chipLabel = CategoryAttributeRegistry.fieldLabelFor(k, categorySelection, category, countryCode)
                        InputChip(
                            selected = true,
                            onClick = { attributesMap.remove(k) },
                            label = { Text("$chipLabel: $v") },
                            trailingIcon = {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = "Remove spec $k",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = specKeyInput,
                    onValueChange = { if (it.length <= 24) specKeyInput = it },
                    label = { Text("Spec") },
                    placeholder = { Text("storage") },
                    singleLine = true,
                    modifier = Modifier.weight(0.42f)
                )
                OutlinedTextField(
                    value = specValInput,
                    onValueChange = { if (it.length <= 40) specValInput = it },
                    label = { Text("Value") },
                    placeholder = { Text("256GB") },
                    singleLine = true,
                    modifier = Modifier.weight(0.43f)
                )
                IconButton(
                    onClick = {
                        val k = specKeyInput.trim().lowercase().replace(' ', '_')
                        val v = specValInput.trim()
                        if (k.isNotEmpty() && v.isNotEmpty() && attributesMap.size < 16) {
                            attributesMap[k] = v
                            specKeyInput = ""
                            specValInput = ""
                        }
                    },
                    enabled = specKeyInput.isNotBlank() && specValInput.isNotBlank(),
                    modifier = Modifier.testTag("add_spec_chip_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add spec chip")
                }
            }

            if (showCarryabilityPicker) {
                HorizontalDivider()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.LocalShipping, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                        Text("Pickup Size & Dimensions", style = MaterialTheme.typography.labelLarge)
                    }
                    TextButton(
                        onClick = {
                            val (estTier, estDims) = CarryabilityEstimator.estimate(
                                category = category,
                                title = title,
                                description = description,
                                dimensionsHint = estimatedDimensions
                            )
                            onCarryabilityChange(estTier)
                            if (estimatedDimensions.isBlank() && estDims.isNotBlank()) {
                                onEstimatedDimensionsChange(estDims)
                            }
                        },
                        modifier = Modifier.testTag("auto_estimate_carryability_button")
                    ) {
                        Text("Auto-estimate")
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CarryabilityTier.entries.forEach { tier ->
                        FilterChip(
                            selected = carryability == tier,
                            onClick = { onCarryabilityChange(tier) },
                            label = { Text(tier.shortLabel) },
                            modifier = Modifier.testTag("carryability_chip_${tier.name.lowercase()}")
                        )
                    }
                }
                OutlinedTextField(
                    value = estimatedDimensions,
                    onValueChange = { if (it.length <= 60) onEstimatedDimensionsChange(it) },
                    label = { Text("Approx. Dimensions (optional)") },
                    placeholder = { Text("e.g. ~140 × 80 × 75 cm") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Stock Quantity & Multi-Unit Inventory
            HorizontalDivider()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Stock Quantity / Units Available", style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = if (availableCount > 1) "$availableCount units in stock — stays Active until last unit sells"
                        else "Single item (1 unit)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { if (availableCount > 1) onAvailableCountChange(availableCount - 1) },
                        enabled = availableCount > 1,
                        modifier = Modifier.testTag("qty_decrement_button")
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity")
                    }
                    Text(
                        text = availableCount.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    IconButton(
                        onClick = { if (availableCount < 999) onAvailableCountChange(availableCount + 1) },
                        modifier = Modifier.testTag("qty_increment_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Increase quantity")
                    }
                }
            }

            // Weekend Neighborhood Sale Linking
            HorizontalDivider()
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
                    Icon(Icons.Filled.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text("Weekend Neighborhood Sale", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "Group multiple items into one sale so buyers can bundle pickup",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = showGarageSaleFields,
                    onCheckedChange = { enabled ->
                        showGarageSaleFields = enabled
                        if (!enabled) {
                            onGarageSaleTagChange("")
                            onGarageSaleWindowChange("")
                        } else if (garageSaleTag.isBlank()) {
                            onGarageSaleTagChange("Weekend Neighborhood Sale")
                        }
                    },
                    modifier = Modifier.testTag("post_garage_sale_switch")
                )
            }
            AnimatedVisibility(visible = showGarageSaleFields) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (existingGarageSaleTags.isNotEmpty()) {
                        Text(
                            text = "Your active neighborhood sales (link 5+ for highlighted bundle):",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            existingGarageSaleTags.entries.forEach { (tag, count) ->
                                val selected = garageSaleTag.equals(tag, ignoreCase = true)
                                FilterChip(
                                    selected = selected,
                                    onClick = { onGarageSaleTagChange(tag) },
                                    label = { Text("$tag ($count)", style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Dorm Move-Out Sale", "Semester Bundle").forEach { preset ->
                            val selected = garageSaleTag.equals(preset, ignoreCase = true)
                            FilterChip(
                                selected = selected,
                                onClick = { onGarageSaleTagChange(preset) },
                                label = { Text(preset, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag(
                                    "garage_sale_preset_${preset.lowercase().replace(' ', '_').replace('-', '_')}"
                                )
                            )
                        }
                    }
                    OutlinedTextField(
                        value = garageSaleTag,
                        onValueChange = { if (it.length <= 50) onGarageSaleTagChange(it) },
                        label = { Text("Sale Event Name") },
                        placeholder = { Text("e.g. Maple Ave Garage Sale") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("post_garage_sale_tag_input")
                    )
                    val trimmedSale = garageSaleTag.trim()
                    if (trimmedSale.isNotEmpty()) {
                        val existingCount = existingGarageSaleTags.entries
                            .firstOrNull { it.key.equals(trimmedSale, ignoreCase = true) }
                            ?.value ?: 0
                        val projected = existingCount + 1
                        Text(
                            text = if (projected >= 5) {
                                "$projected+ items linked in \"$trimmedSale\" — qualifies for Weekend Neighborhood Sale Spotlight!"
                            } else {
                                "$projected item(s) in \"$trimmedSale\" (${5 - projected} more to reach 5+ Weekend Sale bundle)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (projected >= 5) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(
                        value = garageSaleWindow,
                        onValueChange = { if (it.length <= 40) onGarageSaleWindowChange(it) },
                        label = { Text("Pickup Window / Hours") },
                        placeholder = { Text("e.g. Sat–Sun 9am–2pm") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Collapsible Student, Campus & Trade Options
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showStudentOptions = !showStudentOptions }
                    .padding(vertical = 6.dp)
                    .testTag("student_options_toggle")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.School,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Optional: Student, Campus & Trade Options",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Icon(
                    imageVector = if (showStudentOptions) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (showStudentOptions) "Hide student and trade options" else "Show student and trade options",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            AnimatedVisibility(visible = showStudentOptions) {
                fun syncStudentMeta() {
                    StudentListingMeta.applyToAttributes(
                        attributes = attributesMap,
                        intent = studentIntent,
                        exchangeMode = studentExchangeMode,
                        campusTag = studentCampusTag,
                        pickupBy = studentPickupBy
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Post Type",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            ListingIntent.OFFER to "For Sale / Offer",
                            ListingIntent.WANTED to "Wanted / ISO"
                        ).forEach { (intent, label) ->
                            FilterChip(
                                selected = studentIntent == intent,
                                onClick = {
                                    studentIntent = intent
                                    syncStudentMeta()
                                },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("post_intent_${intent.name.lowercase()}")
                            )
                        }
                    }

                    Text(
                        text = "Exchange Mode",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            ExchangeMode.SALE to "Sale",
                            ExchangeMode.SWAP to "Swap / Trade",
                            ExchangeMode.LOAN to "Short-Term Loan",
                            ExchangeMode.FREE to "Free"
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = studentExchangeMode == mode,
                                onClick = {
                                    studentExchangeMode = mode
                                    syncStudentMeta()
                                },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("post_exchange_${mode.name.lowercase()}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = studentCampusTag,
                        onValueChange = {
                            if (it.length <= 48) {
                                studentCampusTag = it
                                syncStudentMeta()
                            }
                        },
                        label = { Text("Campus Hub (Optional)") },
                        placeholder = { Text("e.g. TU Berlin, UCL, UT Austin") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("post_campus_tag_input")
                    )
                    OutlinedTextField(
                        value = studentPickupBy,
                        onValueChange = {
                            if (it.length <= 32) {
                                studentPickupBy = it
                                syncStudentMeta()
                            }
                        },
                        label = { Text("Pick Up By (Optional)") },
                        placeholder = { Text("e.g. May 18") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("post_pickup_by_input")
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
                    if (!effectivePayOneTime) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${BoostGuaranteePolicy.GUARANTEE_WINDOW_DAYS}-Day Inquiry Guarantee: If a credit boost gets 0 verified inquiries in ${BoostGuaranteePolicy.GUARANTEE_WINDOW_DAYS} days, +1 plan credit is refunded.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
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

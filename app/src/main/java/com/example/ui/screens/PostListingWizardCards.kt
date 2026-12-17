package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.ListingSafetyCheckResult
import com.example.data.local.ListingDraft
import com.example.model.ConditionMismatchReport
import com.example.model.Listing
import com.example.ui.components.ListingCard
import com.example.ui.state.AiTaskState

internal val POST_LISTING_WIZARD_STEPS: List<String> = listOf(
    "Photos & AI",
    "Category",
    "Details",
    "Location",
    "Preview"
)

@Composable
internal fun PostListingStepBar(
    currentStep: Int,
    stepCompleted: List<Boolean>,
    onSelectStep: (Int) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        itemsIndexed(POST_LISTING_WIZARD_STEPS) { idx, label ->
            val selected = currentStep == idx
            val done = stepCompleted.getOrElse(idx) { false }
            Surface(
                color = when {
                    selected -> MaterialTheme.colorScheme.primary
                    done -> MaterialTheme.colorScheme.secondaryContainer
                    else -> MaterialTheme.colorScheme.surface
                },
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .border(
                        width = 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        shape = RoundedCornerShape(50)
                    )
                    .clickable { onSelectStep(idx) }
                    .testTag("wizard_step_$idx")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    if (done && !selected) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Step completed",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = "${idx + 1}. $label",
                        style = MaterialTheme.typography.labelMedium,
                        color = when {
                            selected -> MaterialTheme.colorScheme.onPrimary
                            done -> MaterialTheme.colorScheme.onSecondaryContainer
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
internal fun ListingDraftBanner(
    draft: ListingDraft,
    onResumeDraft: () -> Unit,
    onDiscardDraft: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .testTag("listing_draft_banner")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Restore, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Saved Draft Ready", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = draft.title.ifBlank { "Untitled draft" } +
                            if (draft.priceText.isNotBlank()) " · ${draft.priceText}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onResumeDraft,
                    modifier = Modifier.testTag("resume_draft_button")
                ) {
                    Text("Resume Draft")
                }
                TextButton(
                    onClick = onDiscardDraft,
                    modifier = Modifier.testTag("discard_draft_button")
                ) {
                    Text("Discard")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PostListingPreviewAndSafetyCard(
    previewListing: Listing,
    showExpirySelector: Boolean = true,
    expiryDays: Int,
    onSelectExpiryDays: (Int) -> Unit,
    safetyState: AiTaskState<ListingSafetyCheckResult>,
    onRunSafetyCheck: () -> Unit,
    onClearSafetyCheck: () -> Unit,
    conditionMismatch: ConditionMismatchReport = ConditionMismatchReport(hasMismatch = false),
    confirmConditionOverride: Boolean = false,
    conditionOverrideNote: String = "",
    onApplyVisualCondition: (String) -> Unit = {},
    onToggleConditionOverride: (Boolean) -> Unit = {},
    onConditionOverrideNoteChange: (String) -> Unit = {},
    showValidationHighlight: Boolean = false
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
                Text("5. Buyer Preview & Expiry", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Confirm how your listing card looks to neighbors before publishing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ListingCard(
                    listing = previewListing,
                    isSaved = false,
                    isOwnListing = true,
                    onClick = {},
                    onToggleSave = {}
                )

                if (showExpirySelector) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Text(if (previewListing.id == "preview") "Listing Duration" else "Renew Listing For", style = MaterialTheme.typography.labelLarge)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30 to "30 Days", 60 to "60 Days", 90 to "90 Days").forEach { (days, label) ->
                            FilterChip(
                                selected = expiryDays == days,
                                onClick = { onSelectExpiryDays(days) },
                                label = { Text(label) }
                            )
                        }
                    }
                } else {
                    Text(
                        "The current expiry date is kept when you edit this listing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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

        // Gemini AI Duplicate & Scam Risk Check
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                .testTag("post_safety_check_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Security, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Duplicate & Safety Check (Gemini AI)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Scans for duplicate active ads, scam patterns, and off-platform payment risks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedButton(
                    onClick = onRunSafetyCheck,
                    enabled = safetyState !is AiTaskState.Loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("run_safety_check_button")
                ) {
                    if (safetyState is AiTaskState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Checking safety & duplicates...")
                    } else {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Run Duplicate & Safety Check")
                    }
                }

                when (safetyState) {
                    is AiTaskState.Error -> {
                        Text(
                            text = safetyState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    is AiTaskState.Success -> {
                        val res = safetyState.data
                        val isHighOrMed = res.riskLevel.equals("HIGH", ignoreCase = true) ||
                            res.riskLevel.equals("HIGH_RISK", ignoreCase = true) ||
                            res.riskLevel.equals("MEDIUM", ignoreCase = true) ||
                            res.riskLevel.equals("CAUTION", ignoreCase = true) ||
                            res.isDuplicateLikely
                        Surface(
                            color = if (isHighOrMed) {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isHighOrMed) Icons.Filled.Warning else Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = if (isHighOrMed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Safety Risk: ${res.riskLevel}" +
                                                if (res.isDuplicateLikely) " · Possible Duplicate" else "",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    TextButton(onClick = onClearSafetyCheck) {
                                        Text("Dismiss", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                res.duplicateMatches.forEach { dup ->
                                    Text("• Similar ad: $dup", style = MaterialTheme.typography.bodySmall)
                                }
                                res.riskReasons.forEach { reason ->
                                    Text("• $reason", style = MaterialTheme.typography.bodySmall)
                                }
                                if (res.recommendation.isNotBlank()) {
                                    Text(
                                        text = res.recommendation,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                    else -> Unit
                }
            }
        }
    }
}

package com.example.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PriceCheck
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.ItemValuationEstimate
import com.example.location.MapsLauncher
import com.example.model.MarketplaceRegions
import com.example.ui.state.AiTaskState

@Composable
internal fun PostListingAiValuationCard(
    photoCount: Int,
    hasDetails: Boolean,
    currencyCode: String,
    countryCode: String,
    valuationState: AiTaskState<ItemValuationEstimate>,
    onEstimatePriceClick: () -> Unit,
    onApplySuggestedPrice: (Double) -> Unit,
    onClearValuation: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .testTag("post_ai_valuation_card")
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
                    imageVector = Icons.Filled.PriceCheck,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Fair Market Price Valuation",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (photoCount > 0) {
                            "Analyzes your description, condition, and $photoCount uploaded photo(s) for local pricing in $currencyCode."
                        } else {
                            "Analyzes your listing details for local pricing in $currencyCode (add photos in Step 1 for tighter accuracy)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = onEstimatePriceClick,
                enabled = valuationState !is AiTaskState.Loading && (hasDetails || photoCount > 0),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("estimate_fair_price_button")
            ) {
                if (valuationState is AiTaskState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Analyzing photos & local market...")
                } else {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (valuationState is AiTaskState.Success) "Re-Estimate Fair Price (AI)"
                        else "Suggest Fair Market Price (AI)"
                    )
                }
            }

            when (valuationState) {
                is AiTaskState.Error -> {
                    Text(
                        text = valuationState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                is AiTaskState.Success -> {
                    ItemValuationEstimatePanel(
                        estimate = valuationState.data,
                        countryCode = countryCode,
                        onSelectPrice = onApplySuggestedPrice,
                        onDismiss = onClearValuation
                    )
                }
                else -> Unit
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ItemValuationEstimatePanel(
    estimate: ItemValuationEstimate,
    countryCode: String,
    onSelectPrice: ((Double) -> Unit)? = null,
    onDismiss: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val quickStr = MarketplaceRegions.formatCurrencyAmount(estimate.quickSalePrice, estimate.currencyCode, countryCode)
    val fairStr = MarketplaceRegions.formatCurrencyAmount(estimate.fairMarketPrice, estimate.currencyCode, countryCode)
    val topStr = MarketplaceRegions.formatCurrencyAmount(estimate.topConditionPrice, estimate.currencyCode, countryCode)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            .testTag("ai_valuation_result_panel")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = estimate.identifiedItem,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Condition: ${estimate.detectedCondition} · ${estimate.confidenceScore}% confidence",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                if (onDismiss != null) {
                    TextButton(onClick = onDismiss) {
                        Text("Dismiss", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                PriceTierChipCard(
                    label = "Quick Sale",
                    priceLabel = quickStr,
                    highlighted = false,
                    onClick = onSelectPrice?.let { cb -> { cb(estimate.quickSalePrice) } },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("apply_quick_sale_price_button")
                )
                PriceTierChipCard(
                    label = "Fair Market",
                    priceLabel = fairStr,
                    highlighted = true,
                    onClick = onSelectPrice?.let { cb -> { cb(estimate.fairMarketPrice) } },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("apply_fair_market_price_button")
                )
                PriceTierChipCard(
                    label = "Top Value",
                    priceLabel = topStr,
                    highlighted = false,
                    onClick = onSelectPrice?.let { cb -> { cb(estimate.topConditionPrice) } },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("apply_top_value_price_button")
                )
            }

            if (onSelectPrice != null) {
                Text(
                    text = "Tap a price tier above to apply it to your listing.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            estimate.newRetailBenchmark?.let { retail ->
                val retailStr = MarketplaceRegions.formatCurrencyAmount(retail, estimate.currencyCode, countryCode)
                Text(
                    text = "Reference new retail: ~$retailStr",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = estimate.conditionImpact,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (estimate.pricingFactors.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Key Value Drivers",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    estimate.pricingFactors.forEach { factor ->
                        Text("• $factor", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Text(
                text = estimate.marketSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (estimate.sources.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = "Market References",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    estimate.sources.forEach { src ->
                        OutlinedButton(onClick = { MapsLauncher.openUrl(context, src.uri) }) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(src.title, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PriceTierChipCard(
    label: String,
    priceLabel: String,
    highlighted: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val containerColor = if (highlighted) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (highlighted) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val borderColor = if (highlighted) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            color = containerColor,
            shape = RoundedCornerShape(10.dp),
            modifier = modifier.border(1.dp, borderColor, RoundedCornerShape(10.dp))
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = contentColor)
                Text(priceLabel, style = MaterialTheme.typography.titleSmall, color = contentColor, fontWeight = FontWeight.Bold)
            }
        }
    } else {
        Surface(
            color = containerColor,
            shape = RoundedCornerShape(10.dp),
            modifier = modifier.border(1.dp, borderColor, RoundedCornerShape(10.dp))
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = contentColor)
                Text(priceLabel, style = MaterialTheme.typography.titleSmall, color = contentColor, fontWeight = FontWeight.Bold)
            }
        }
    }
}

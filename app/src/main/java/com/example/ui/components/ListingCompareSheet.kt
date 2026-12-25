package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ai.MediaPickerUtils
import com.example.model.CarryabilityTier
import com.example.model.Listing
import com.example.model.PriceType
import com.example.model.SellerProfile
import com.example.ui.theme.LocalAiAccentColors
import com.example.ui.theme.tabularNums
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListingCompareSheet(
    listings: List<Listing>,
    sellersById: Map<String, SellerProfile>,
    distanceProvider: (Listing) -> String?,
    onOpenListing: (Listing) -> Unit,
    onRemoveListing: (Listing) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val aiColors = LocalAiAccentColors.current

    val comparableCurrency = remember(listings) {
        val positive = listings.filter { it.priceTypeEnum != PriceType.FREE && it.price > 0.0 }
        val distinctCurrencies = positive.map { it.effectiveCurrencyCode }.distinct()
        if (positive.size >= 2 && distinctCurrencies.size == 1) distinctCurrencies.first() else null
    }
    val lowestPriceId = remember(listings, comparableCurrency) {
        if (comparableCurrency == null) null
        else listings
            .filter { it.priceTypeEnum != PriceType.FREE && it.price > 0.0 && it.effectiveCurrencyCode == comparableCurrency }
            .minByOrNull { it.price }
            ?.id
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("listing_compare_sheet")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .testTag("compare_sheet_scroll_column")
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
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                        contentDescription = null,
                        tint = aiColors.accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "Compare Listings",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Side-by-side details for ${listings.size} selected items",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_compare_sheet_button")
                ) {
                    Text("Done")
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max)
                    .horizontalScroll(rememberScrollState())
            ) {
                listings.forEach { listing ->
                    val seller = sellersById[listing.sellerId]
                    val isLowest = listing.id == lowestPriceId
                    val verified = seller?.verified ?: listing.sellerVerified
                    val rating = seller?.ratingAverage ?: listing.sellerRating
                    val reviews = seller?.reviewCount ?: listing.sellerReviewCount
                    val distance = distanceProvider(listing)
                    val photoModel = remember(listing.photoUrls) {
                        listing.photoUrls.firstOrNull()?.let { MediaPickerUtils.decodeDisplayModel(it) }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(16.dp),
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .width(164.dp)
                            .fillMaxHeight()
                            .border(
                                width = if (isLowest) 1.5.dp else 1.dp,
                                color = if (isLowest) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .testTag("compare_column_${listing.id}")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(92.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                if (photoModel != null) {
                                    AsyncImage(
                                        model = photoModel,
                                        contentDescription = "${listing.title} thumbnail",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(92.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = categoryIcon(listing.categoryEnum),
                                        contentDescription = null,
                                        tint = categoryTint(listing.categoryEnum),
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }

                            Text(
                                text = listing.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 2,
                                minLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.SemiBold
                            )

                            Surface(
                                color = if (isLowest) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                    Text(
                                        text = listing.formattedPrice,
                                        style = MaterialTheme.typography.titleSmall.tabularNums(),
                                        color = if (isLowest) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        },
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    if (isLowest) {
                                        Text(
                                            text = "Lowest price",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                            CompareAttrRow(
                                label = "Condition",
                                value = listing.effectiveCondition.ifBlank { "Not listed" }
                            )
                            CompareAttrRow(
                                label = "Location",
                                value = buildString {
                                    append(listing.shortLocation.ifBlank { "Local" })
                                    if (!distance.isNullOrBlank()) append(" · $distance")
                                }
                            )
                            CompareAttrRow(
                                label = "Carry Size",
                                value = if (listing.carryabilityEnum != CarryabilityTier.NONE) {
                                    listing.carryabilityEnum.shortLabel
                                } else "Standard"
                            )
                            CompareAttrRow(
                                label = "Meetup Zone",
                                value = listing.safeZoneName.ifBlank { "Arrange in chat" }
                            )
                            CompareAttrRow(
                                label = "Protection",
                                value = if (listing.buyerProtectionEnabled) "Tracker ready" else "Direct meetup"
                            )
                            CompareAttrRow(
                                label = "Exchange",
                                value = listing.exchangeModeEnum.label
                            )
                            if (listing.campusTag.isNotBlank() || listing.availableCount > 1) {
                                CompareAttrRow(
                                    label = "Extra",
                                    value = listOfNotNull(
                                        listing.campusTag.takeIf { it.isNotBlank() },
                                        if (listing.availableCount > 1) "${listing.availableCount} left" else null
                                    ).joinToString(" · ")
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Seller",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (verified) {
                                        Icon(
                                            imageVector = Icons.Filled.VerifiedUser,
                                            contentDescription = "Verified seller",
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    if (reviews > 0) {
                                        Icon(
                                            imageVector = Icons.Filled.Star,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.1f (%d)", rating, reviews),
                                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    } else {
                                        Text(
                                            text = listing.sellerName.ifBlank { "Neighbor" },
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.weight(1f))

                            Button(
                                onClick = {
                                    onOpenListing(listing)
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("compare_open_${listing.id}")
                            ) {
                                Text("Open")
                            }
                            if (listings.size > 2) {
                                TextButton(
                                    onClick = { onRemoveListing(listing) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Remove", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompareAttrRow(
    label: String,
    value: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkRemove
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.BoostGuaranteePolicy
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.model.ListingInsightsHelper
import com.example.model.ListingStatus
import com.example.model.SavedListing
import com.example.model.SellerProfile
import com.example.ui.components.ListingCard
import com.example.ui.components.rememberAppHaptics
import com.example.ui.state.UiState

private enum class MyAdsStatusFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    PENDING("Pending / Paused"),
    SOLD("Sold"),
    EXPIRED("Expired")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SellerStudioMyAdsTab(
    myListingsState: UiState<List<Listing>>,
    profile: SellerProfile,
    isBusy: Boolean,
    onPostListingClick: () -> Unit,
    onSeedStarterCatalog: () -> Unit,
    onListingClick: (Listing) -> Unit,
    onEditListing: (Listing) -> Unit,
    onToggleListingStatus: (String, ListingStatus) -> Unit,
    onDropListingPrice: (Listing) -> Unit,
    onDuplicateListing: (Listing) -> Unit,
    onBoostClick: (Listing) -> Unit,
    onDeleteClick: (Listing) -> Unit,
    onToggleAwayMode: (Boolean) -> Unit = {},
    onUpdateQuantity: (Listing, Int) -> Unit = { _, _ -> },
    onSellOneUnit: (Listing) -> Unit = {},
    onClaimBoostGuarantee: (Listing) -> Unit = {},
    onRenewListing: (Listing) -> Unit = {}
) {
    val myItems = (myListingsState as? UiState.Success)?.data.orEmpty()
    val garageSaleGroups = remember(myItems) {
        myItems.filter { it.hasGarageSale }
            .groupBy { it.garageSaleTag.trim() }
            .mapValues { it.value.size }
    }
    var statusFilter by remember { mutableStateOf(MyAdsStatusFilter.ALL) }
    val filteredItems = remember(myItems, statusFilter) {
        myItems.filter { item ->
            val st = item.effectiveStatusEnum()
            when (statusFilter) {
                MyAdsStatusFilter.ALL -> true
                MyAdsStatusFilter.ACTIVE -> st == ListingStatus.ACTIVE
                MyAdsStatusFilter.PENDING -> st == ListingStatus.PENDING || st == ListingStatus.RESERVED || st == ListingStatus.PAUSED
                MyAdsStatusFilter.SOLD -> st == ListingStatus.SOLD
                MyAdsStatusFilter.EXPIRED -> st == ListingStatus.EXPIRED
            }
        }
    }
    val filterCounts = remember(myItems) {
        mapOf(
            MyAdsStatusFilter.ALL to myItems.size,
            MyAdsStatusFilter.ACTIVE to myItems.count { it.effectiveStatusEnum() == ListingStatus.ACTIVE },
            MyAdsStatusFilter.PENDING to myItems.count {
                val st = it.effectiveStatusEnum()
                st == ListingStatus.PENDING || st == ListingStatus.RESERVED || st == ListingStatus.PAUSED
            },
            MyAdsStatusFilter.SOLD to myItems.count { it.effectiveStatusEnum() == ListingStatus.SOLD },
            MyAdsStatusFilter.EXPIRED to myItems.count { it.effectiveStatusEnum() == ListingStatus.EXPIRED }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onPostListingClick,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Post Listing")
                }
                OutlinedButton(
                    onClick = onSeedStarterCatalog,
                    enabled = !isBusy,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add 5 Samples")
                }
            }
        }

        if (myItems.isNotEmpty()) {
            val hasActive = myItems.any { it.effectiveStatusEnum() == ListingStatus.ACTIVE }
            val hasPaused = myItems.any { it.effectiveStatusEnum() == ListingStatus.PAUSED }
            if (hasActive || hasPaused) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Away Mode", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = if (hasActive) "Temporarily pause all active listings while away" else "Resume paused listings back to Discover",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = { onToggleAwayMode(hasActive) },
                                enabled = !isBusy,
                                modifier = Modifier.testTag("studio_away_mode_button")
                            ) {
                                Icon(
                                    imageVector = if (hasActive) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (hasActive) "Pause All" else "Resume Listings", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
            if (garageSaleGroups.isNotEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                            .testTag("studio_garage_sale_groups_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Weekend Neighborhood Sales",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            garageSaleGroups.forEach { (saleTag, count) ->
                                val statusNote = if (count >= 5) {
                                    "5+ items bundled"
                                } else {
                                    "${5 - count} more for 5+ Sale badge"
                                }
                                Text(
                                    text = "• $saleTag: $count item(s) · $statusNote",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (count >= 5) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MyAdsStatusFilter.entries, key = { it.name }) { filter ->
                        val count = filterCounts[filter] ?: 0
                        FilterChip(
                            selected = statusFilter == filter,
                            onClick = { statusFilter = filter },
                            label = { Text("${filter.label} ($count)") },
                            modifier = Modifier.testTag("my_ads_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }
        }

        if (myItems.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                ) {
                    Text(
                        text = "You haven't posted any listings yet. Tap Post Ad to create a classified or add sample listings to test boosts and messaging.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else if (filteredItems.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "No listings in ${statusFilter.label}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        OutlinedButton(onClick = { statusFilter = MyAdsStatusFilter.ALL }) {
                            Text("Show All (${myItems.size})")
                        }
                    }
                }
            }
        } else {
            items(filteredItems, key = { it.id }) { item ->
                SellerAdManagementItem(
                    item = item,
                    profile = profile,
                    isBusy = isBusy,
                    onListingClick = { onListingClick(item) },
                    onEditListing = { onEditListing(item) },
                    onToggleListingStatus = { nextStatus -> onToggleListingStatus(item.id, nextStatus) },
                    onDropListingPrice = { onDropListingPrice(item) },
                    onDuplicateListing = { onDuplicateListing(item) },
                    onBoostClick = { onBoostClick(item) },
                    onDeleteClick = { onDeleteClick(item) },
                    onUpdateQuantity = { nextQty -> onUpdateQuantity(item, nextQty) },
                    onSellOneUnit = { onSellOneUnit(item) },
                    onClaimBoostGuarantee = { onClaimBoostGuarantee(item) },
                    onRenewListing = { onRenewListing(item) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SellerAdManagementItem(
    item: Listing,
    profile: SellerProfile,
    isBusy: Boolean,
    onListingClick: () -> Unit,
    onEditListing: () -> Unit,
    onToggleListingStatus: (ListingStatus) -> Unit,
    onDropListingPrice: () -> Unit,
    onDuplicateListing: () -> Unit,
    onBoostClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onUpdateQuantity: (Int) -> Unit = {},
    onSellOneUnit: () -> Unit = {},
    onClaimBoostGuarantee: () -> Unit = {},
    onRenewListing: () -> Unit = {}
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val insight = remember(item) { ListingInsightsHelper.analyze(item) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ListingCard(
            listing = item,
            isSaved = false,
            isOwnListing = true,
            onClick = onListingClick,
            onToggleSave = {},
            sellerProfile = profile
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Status: ${item.effectiveStatusEnum().label} · ${item.verifiedInquiryCount} inquiries",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = item.promotionTierEnum.badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (item.effectiveStatusEnum() == ListingStatus.ACTIVE && item.categoryEnum != ListingCategory.SERVICES) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Stock: ${item.effectiveAvailableCount}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(end = 4.dp)
                            )
                            IconButton(
                                onClick = { onUpdateQuantity((item.availableCount - 1).coerceAtLeast(1)) },
                                enabled = !isBusy && item.availableCount > 1,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("stock_decrement_${item.id}")
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "Decrease stock", modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = { onUpdateQuantity((item.availableCount + 1).coerceAtMost(9999)) },
                                enabled = !isBusy && item.availableCount < 9999,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("stock_increment_${item.id}")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Increase stock", modifier = Modifier.size(16.dp))
                            }
                        }
                        if (item.effectiveAvailableCount > 1) {
                            OutlinedButton(
                                onClick = onSellOneUnit,
                                enabled = !isBusy,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("sell_one_button_${item.id}")
                            ) {
                                Text("-1 Sold", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                if (item.boostGuaranteeCredits > 0L) {
                    val refundEligible = BoostGuaranteePolicy.isEligibleForRefund(item)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_boost_guarantee_${item.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(15.dp))
                            Text(
                                text = when {
                                    item.boostGuaranteeRefunded -> "Guarantee: +1 cr refunded"
                                    refundEligible -> "Guarantee: 0 inquiries (refund ready)"
                                    else -> "Guarantee: ${item.boostGuaranteeCredits} cr backed · ${item.verifiedInquiryCount} inquiries"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (refundEligible) {
                            TextButton(
                                onClick = onClaimBoostGuarantee,
                                enabled = !isBusy,
                                modifier = Modifier.testTag("claim_guarantee_button_${item.id}")
                            ) {
                                Text("Claim +1 Credit", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_insight_row_${item.id}")
                ) {
                    Text(
                        text = insight.hintText,
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            insight.isExpired || insight.isExpiringSoon -> MaterialTheme.colorScheme.error
                            insight.isStale -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.weight(1f)
                    )
                    if (insight.isExpired || insight.isExpiringSoon || insight.isStale) {
                        TextButton(
                            onClick = onRenewListing,
                            enabled = !isBusy,
                            modifier = Modifier.testTag("studio_renew_button_${item.id}")
                        ) {
                            Text("Relist (30d)", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (item.effectiveStatusEnum() !in listOf(ListingStatus.RESERVED, ListingStatus.SOLD)) {
                        OutlinedButton(
                            onClick = onEditListing,
                            enabled = !isBusy,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Edit", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (item.effectiveStatusEnum() !in listOf(ListingStatus.SOLD, ListingStatus.RESERVED, ListingStatus.EXPIRED)) {
                        OutlinedButton(
                            onClick = onBoostClick,
                            enabled = !isBusy,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Boost", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = { onToggleListingStatus(ListingStatus.SOLD) },
                            enabled = !isBusy,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sold", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            enabled = !isBusy,
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("studio_more_actions_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "More listing actions"
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            if (item.effectiveStatusEnum() in listOf(ListingStatus.ACTIVE, ListingStatus.PAUSED)) {
                                val nextStatus = if (item.effectiveStatusEnum() == ListingStatus.ACTIVE) {
                                    ListingStatus.PAUSED
                                } else {
                                    ListingStatus.ACTIVE
                                }
                                DropdownMenuItem(
                                    text = { Text(if (item.effectiveStatusEnum() == ListingStatus.ACTIVE) "Pause Ad" else "Resume Ad") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (item.effectiveStatusEnum() == ListingStatus.ACTIVE) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onToggleListingStatus(nextStatus)
                                    }
                                )
                            }
                            if (item.effectiveStatusEnum() == ListingStatus.ACTIVE || item.effectiveStatusEnum() == ListingStatus.RESERVED) {
                                val isReserved = item.effectiveStatusEnum() == ListingStatus.RESERVED
                                DropdownMenuItem(
                                    text = { Text(if (isReserved) "Release Reservation" else "Mark Reserved") },
                                    leadingIcon = { Icon(Icons.Filled.Bookmark, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        onToggleListingStatus(
                                            if (isReserved) ListingStatus.ACTIVE else ListingStatus.RESERVED
                                        )
                                    },
                                    modifier = Modifier.testTag("studio_reserve_button_${item.id}")
                                )
                            }
                            if (item.price > 0.0 &&
                                item.effectiveStatusEnum() !in listOf(ListingStatus.SOLD, ListingStatus.RESERVED, ListingStatus.EXPIRED)
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Drop Price -10%") },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.TrendingDown, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        onDropListingPrice()
                                    },
                                    modifier = Modifier.testTag("studio_price_drop_button_${item.id}")
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Duplicate as Template") },
                                leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onDuplicateListing()
                                },
                                modifier = Modifier.testTag("studio_duplicate_button_${item.id}")
                            )
                            if (item.effectiveStatusEnum() != ListingStatus.RESERVED) {
                                DropdownMenuItem(
                                    text = { Text("Delete Ad", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onDeleteClick()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SellerStudioSavedTab(
    savedListingsState: UiState<List<SavedListing>>,
    onSavedListingClick: (String) -> Unit,
    recentlyViewedListings: List<Listing> = emptyList(),
    onRecentListingClick: (Listing) -> Unit = {},
    onUnsaveListing: (SavedListing) -> Unit = {}
) {
    val haptics = rememberAppHaptics()
    val savedItems = (savedListingsState as? UiState.Success)?.data.orEmpty()
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Saved Listings (${savedItems.size})", style = MaterialTheme.typography.titleMedium)
                if (savedItems.isNotEmpty()) {
                    Text(
                        text = "Swipe left on any saved item to remove",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (savedItems.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                ) {
                    Text(
                        text = "Bookmark any listing on the Discover feed to keep track of items and services here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(savedItems, key = { it.id }) { saved ->
                val dismissState = rememberSwipeToDismissBoxState(
                    confirmValueChange = { value ->
                        if (value == SwipeToDismissBoxValue.EndToStart) {
                            haptics.confirm()
                            onUnsaveListing(saved)
                            true
                        } else {
                            false
                        }
                    }
                )
                SwipeToDismissBox(
                    state = dismissState,
                    enableDismissFromStartToEnd = false,
                    enableDismissFromEndToStart = true,
                    backgroundContent = {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(
                                contentAlignment = Alignment.CenterEnd,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 20.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Remove",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.BookmarkRemove,
                                        contentDescription = "Remove from saved",
                                        tint = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    },
                    modifier = Modifier.testTag("saved_swipe_item_${saved.listingId}")
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        onClick = { onSavedListingClick(saved.listingId) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(saved.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${saved.sellerName} · ${saved.shortLocation}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = saved.formattedPrice,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        if (recentlyViewedListings.isNotEmpty()) {
            item {
                Text(
                    text = "Recently Viewed (${recentlyViewedListings.size})",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            items(recentlyViewedListings, key = { "recent_${it.id}" }) { recent ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    onClick = { onRecentListingClick(recent) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                        .testTag("recent_listing_${recent.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(recent.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${recent.sellerName} · ${recent.shortLocation} · ${recent.formattedPostedDate}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = recent.formattedPrice,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

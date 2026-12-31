package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.Conversation
import com.example.model.Listing
import com.example.model.ListingStatus
import com.example.model.MarketplaceRegions
import com.example.model.SellerProfile
import com.example.model.sanitizeDecimalInput
import com.example.ui.components.categoryIcon
import com.example.ui.components.categoryTint
import com.example.ui.components.rememberAppHaptics
import com.example.ui.state.UiState
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class InboxFilter(val label: String) {
    ALL("All"),
    BUYING("Buying"),
    SELLING("Selling"),
    OFFERS("Offers")
}

private val conversationDateFormatter = ThreadLocal.withInitial {
    SimpleDateFormat("MMM d", Locale.US)
}

private fun formatConversationTimestamp(
    ts: Timestamp?,
    nowMillis: Long = System.currentTimeMillis()
): String {
    val millis = ts?.let { it.seconds * 1000L + it.nanoseconds / 1_000_000L } ?: return "Just now"
    val diffMs = (nowMillis - millis).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    val hours = diffMs / 3_600_000L
    val days = diffMs / 86_400_000L
    return when {
        mins < 1L -> "Just now"
        mins < 60L -> "${mins}m"
        hours < 24L -> "${hours}h"
        days < 7L -> "${days}d"
        else -> conversationDateFormatter.get()?.format(Date(millis)).orEmpty()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessagesInboxScreen(
    conversationsState: UiState<List<Conversation>>,
    currentUserId: String,
    onConversationClick: (Conversation) -> Unit,
    modifier: Modifier = Modifier,
    sellersById: Map<String, SellerProfile> = emptyMap(),
    availableListings: List<Listing> = emptyList(),
    listingsById: Map<String, Listing> = emptyMap(),
    isCloudSignedIn: Boolean = false,
    isSigningInToCloud: Boolean = false,
    cloudAuthError: String? = null,
    onSignInWithGoogleClick: () -> Unit = {},
    onStartListingChat: (listing: Listing, message: String, offerAmount: Double?) -> Unit = { _, _, _ -> },
    onBrowseDiscoverClick: () -> Unit = {},
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {}
) {
    val haptics = rememberAppHaptics()
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(InboxFilter.ALL) }
    var showNewChatSheet by remember { mutableStateOf(false) }
    var selectedListingForChat by remember { mutableStateOf<Listing?>(null) }

    val chatableListings = remember(availableListings, currentUserId) {
        availableListings.filter { it.sellerId != currentUserId && it.effectiveStatusEnum() == ListingStatus.ACTIVE }
    }
    val loadedConversations = remember(conversationsState) {
        (conversationsState as? UiState.Success)?.data.orEmpty()
    }
    val filterCounts = remember(loadedConversations, currentUserId) {
        mapOf(
            InboxFilter.ALL to loadedConversations.size,
            InboxFilter.BUYING to loadedConversations.count { it.buyerId == currentUserId },
            InboxFilter.SELLING to loadedConversations.count { it.sellerId == currentUserId },
            InboxFilter.OFFERS to loadedConversations.count { it.offerAmount != null }
        )
    }
    val filteredConversations = remember(loadedConversations, selectedFilter, searchQuery, currentUserId) {
        val q = searchQuery.trim().lowercase()
        loadedConversations.filter { conv ->
            val roleOk = when (selectedFilter) {
                InboxFilter.ALL -> true
                InboxFilter.BUYING -> conv.buyerId == currentUserId
                InboxFilter.SELLING -> conv.sellerId == currentUserId
                InboxFilter.OFFERS -> conv.offerAmount != null
            }
            val isBuyer = conv.buyerId == currentUserId
            val counterpartName = if (isBuyer) conv.sellerName else conv.buyerName
            val queryOk = q.isEmpty() ||
                conv.listingTitle.lowercase().contains(q) ||
                counterpartName.lowercase().contains(q) ||
                conv.lastMessageText.lowercase().contains(q)
            roleOk && queryOk
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val totalUnread = remember(loadedConversations, currentUserId) {
                        loadedConversations.sumOf { it.unreadCountFor(currentUserId) }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Messages", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = if (totalUnread > 0) {
                                "$totalUnread unread · Direct buyer & seller listing chats"
                            } else {
                                "Direct buyer & seller listing chats"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (totalUnread > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (totalUnread > 0) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            if (chatableListings.isNotEmpty()) showNewChatSheet = true
                            else onBrowseDiscoverClick()
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("new_chat_button")
                    ) {
                        Icon(Icons.Filled.AddComment, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New Chat", style = MaterialTheme.typography.labelLarge)
                    }
                }

                InboxCloudSyncBanner(
                    isCloudSignedIn = isCloudSignedIn,
                    isSigningInToCloud = isSigningInToCloud,
                    cloudAuthError = cloudAuthError,
                    hasLoadedConversations = loadedConversations.isNotEmpty(),
                    onSignInWithGoogleClick = onSignInWithGoogleClick
                )

                if (loadedConversations.isNotEmpty()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search listing, seller, or message...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search chats") },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                            unfocusedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("messages_search_input")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(InboxFilter.entries, key = { it.name }) { filter ->
                            val count = filterCounts[filter] ?: 0
                            val isSelected = selectedFilter == filter
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    if (!isSelected) haptics.tick()
                                    selectedFilter = filter
                                },
                                label = { Text("${filter.label} ($count)") },
                                shape = RoundedCornerShape(50),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = Color.Transparent,
                                    selectedBorderColor = Color.Transparent
                                ),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                modifier = Modifier.testTag("messages_filter_${filter.name.lowercase()}")
                            )
                        }
                    }
                }
            }
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            }
        }

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                haptics.tick()
                onRefresh()
            },
            modifier = Modifier.fillMaxSize()
        ) {
            when (conversationsState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                is UiState.Error -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(conversationsState.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    if (loadedConversations.isEmpty()) {
                    MessagesEmptyState(
                        hasChatableListings = chatableListings.isNotEmpty(),
                        onActionClick = {
                            if (chatableListings.isNotEmpty()) showNewChatSheet = true
                            else onBrowseDiscoverClick()
                        }
                    )
                } else if (filteredConversations.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SearchOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(40.dp)
                            )
                            Text("No conversations match that filter", style = MaterialTheme.typography.titleMedium)
                            OutlinedButton(
                                onClick = {
                                    searchQuery = ""
                                    selectedFilter = InboxFilter.ALL
                                }
                            ) {
                                Text("Reset Chat Filters")
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredConversations, key = { it.id }) { conv ->
                            val isBuyer = conv.buyerId == currentUserId
                            val counterpartId = if (isBuyer) conv.sellerId else conv.buyerId
                            ConversationRowCard(
                                conv = conv,
                                currentUserId = currentUserId,
                                counterpartSeller = sellersById[counterpartId],
                                linkedListing = listingsById[conv.listingId],
                                onClick = { onConversationClick(conv) }
                            )
                        }
                    }
                }
            }
        }
    }
    }

    if (showNewChatSheet) {
        NewChatListingSheet(
            chatableListings = chatableListings,
            onDismiss = { showNewChatSheet = false },
            onSelectListing = { item ->
                showNewChatSheet = false
                selectedListingForChat = item
            }
        )
    }

    selectedListingForChat?.let { target ->
        StartListingChatDialog(
            target = target,
            onDismiss = { selectedListingForChat = null },
            onSend = { msg, offer ->
                selectedListingForChat = null
                onStartListingChat(target, msg, offer)
            }
        )
    }
}

@Composable
private fun InboxCloudSyncBanner(
    isCloudSignedIn: Boolean,
    isSigningInToCloud: Boolean,
    cloudAuthError: String?,
    hasLoadedConversations: Boolean,
    onSignInWithGoogleClick: () -> Unit
) {
    if (isCloudSignedIn) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("firestore_sync_badge")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CloudDone,
                    contentDescription = "Live Firestore sync active",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Live Firebase Firestore Sync · Instant cross-device delivery",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    } else {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudQueue,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (!hasLoadedConversations) {
                            "Local Preview · Sign in with Google for live Firestore chat"
                        } else {
                            "Local Preview · Live sync off"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = onSignInWithGoogleClick,
                        enabled = !isSigningInToCloud,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("messages_google_signin_button")
                    ) {
                        if (isSigningInToCloud) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Connecting...", style = MaterialTheme.typography.labelMedium)
                        } else {
                            Text("Sign in with Google", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                if (!cloudAuthError.isNullOrBlank()) {
                    Text(
                        text = cloudAuthError,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun MessagesEmptyState(
    hasChatableListings: Boolean,
    onActionClick: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            AsyncImage(
                model = R.drawable.img_empty_messages,
                contentDescription = "Neighborhood messaging illustration",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
            )
            Spacer(modifier = Modifier.height(18.dp))
            Text(text = "No conversations yet", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Pick any active listing to ask about condition, send an offer, or arrange a safe local meetup in real time.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onActionClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("start_chat_from_empty_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (hasChatableListings) "Message a Seller" else "Browse Listings")
            }
        }
    }
}

@Composable
private fun ConversationRowCard(
    conv: Conversation,
    currentUserId: String,
    counterpartSeller: SellerProfile?,
    linkedListing: Listing?,
    onClick: () -> Unit
) {
    val isBuyer = conv.buyerId == currentUserId
    val unreadCount = conv.unreadCountFor(currentUserId)
    val counterpartName = if (isBuyer) conv.sellerName else conv.buyerName
    val offerCurrencyCode = MarketplaceRegions.inferCurrencyCode(
        listingCurrencyCode = linkedListing?.effectiveCurrencyCode,
        priceLabel = conv.listingPriceLabel,
        countryCode = linkedListing?.countryCode
    )
    val roleLabel = if (isBuyer) "Buying" else "Selling"
    val tint = categoryTint(conv.categoryEnum)
    val previewText = if (conv.lastSenderId == currentUserId) {
        "You: ${conv.lastMessageText}"
    } else {
        conv.lastMessageText
    }

    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            .testTag("conversation_row_${conv.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(categoryIcon(conv.categoryEnum), contentDescription = null, tint = tint)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = counterpartName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (counterpartSeller?.verified == true) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = "Verified user",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Surface(
                        color = if (isBuyer) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = roleLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isBuyer) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    val linkedStatus = linkedListing?.effectiveStatusEnum()
                    if (linkedStatus == ListingStatus.SOLD || linkedStatus == ListingStatus.EXPIRED) {
                        val isSold = linkedStatus == ListingStatus.SOLD
                        Surface(
                            color = if (isSold) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (isSold) "SOLD" else "EXPIRED",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSold) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    if (unreadCount > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = CircleShape,
                            modifier = Modifier.testTag("unread_badge_${conv.id}")
                        ) {
                            Text(
                                text = unreadCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = formatConversationTimestamp(conv.updatedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = buildString {
                            append("${conv.listingTitle} · ${conv.listingPriceLabel}")
                            if (linkedListing != null && linkedListing.locationName.isNotBlank()) {
                                append(" · ${linkedListing.locationName}")
                            }
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (conv.offerAmount != null) {
                        val formattedOffer = MarketplaceRegions.formatCurrencyAmount(
                            amount = conv.offerAmount,
                            currencyCode = offerCurrencyCode,
                            countryCode = linkedListing?.countryCode
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Offer $formattedOffer",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Text(
                    text = previewText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (unreadCount > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (unreadCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewChatListingSheet(
    chatableListings: List<Listing>,
    onDismiss: () -> Unit,
    onSelectListing: (Listing) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Start Chat About a Listing", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Select an active listing to message the seller directly in real time.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.height(340.dp)
            ) {
                items(chatableListings, key = { it.id }) { item ->
                    val tint = categoryTint(item.categoryEnum)
                    Surface(
                        onClick = { onSelectListing(item) },
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pick_listing_chat_${item.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(tint.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(categoryIcon(item.categoryEnum), contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "${item.sellerName} · ${item.locationName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = item.formattedPrice,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StartListingChatDialog(
    target: Listing,
    onDismiss: () -> Unit,
    onSend: (String, Double?) -> Unit
) {
    val targetSymbol = MarketplaceRegions.currencySymbolFor(
        currencyCode = target.effectiveCurrencyCode,
        countryCode = target.countryCode
    )
    var msg by remember(target.id) { mutableStateOf("Hi! Is \"${target.title}\" still available?") }
    var offerText by remember(target.id) { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Message ${target.sellerName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${target.title} · ${target.formattedPrice} · ${target.formattedLocation}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Is this still available?", "Pickup today?").forEach { quick ->
                        SuggestionChip(
                            onClick = {
                                msg = quick
                                showError = false
                            },
                            label = { Text(quick, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = msg,
                    onValueChange = {
                        if (it.length <= 500) {
                            msg = it
                            if (it.isNotBlank()) showError = false
                        }
                    },
                    label = { Text("Message") },
                    isError = showError && msg.isBlank(),
                    supportingText = if (showError && msg.isBlank()) {
                        { Text("Enter a message to send") }
                    } else null,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = offerText,
                    onValueChange = { offerText = sanitizeDecimalInput(it) },
                    label = { Text("Optional Offer ($targetSymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (msg.isBlank()) showError = true
                    else onSend(msg.trim(), offerText.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 })
                },
                modifier = Modifier.testTag("confirm_new_chat_send")
            ) {
                Text("Start Chat")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.LiveVoiceTranslator
import com.example.location.MapsLauncher
import com.example.model.ChatMessage
import com.example.model.Conversation
import com.example.model.EscrowOrder
import com.example.model.EscrowStatus
import com.example.model.Listing
import com.example.model.ListingStatus
import com.example.model.MarketplaceRegions
import com.example.model.ReportReason
import com.example.model.ScamSafetyDetector
import com.example.model.SellerProfile
import com.example.model.formatEditablePrice
import com.example.model.formatLastSeen
import com.example.model.sanitizeDecimalInput
import com.example.ui.components.LastSeenLabel
import com.example.ui.components.categoryIcon
import com.example.ui.components.categoryTint
import com.example.ui.state.AiTaskState
import com.example.ui.state.UiState
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class InboxFilter(val label: String) {
    ALL("All"),
    BUYING("Buying"),
    SELLING("Selling"),
    OFFERS("Offers")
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
        else -> SimpleDateFormat("MMM d", Locale.US).format(Date(millis))
    }
}

private fun formatBubbleTimestamp(ts: Timestamp?): String {
    val millis = ts?.let { it.seconds * 1000L + it.nanoseconds / 1_000_000L } ?: return "Sending..."
    return SimpleDateFormat("h:mm a", Locale.US).format(Date(millis))
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    onBrowseDiscoverClick: () -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(InboxFilter.ALL) }
    var showNewChatSheet by remember { mutableStateOf(false) }
    var selectedListingForChat by remember { mutableStateOf<Listing?>(null) }

    val chatableListings = remember(availableListings, currentUserId) {
        availableListings.filter { it.sellerId != currentUserId && it.statusEnum == ListingStatus.ACTIVE }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header + Cloud Sync Indicator + Search/Filter Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            val loadedConversations = (conversationsState as? UiState.Success)?.data.orEmpty()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Messages", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "Direct buyer & seller listing chats",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            if (chatableListings.isNotEmpty()) {
                                showNewChatSheet = true
                            } else {
                                onBrowseDiscoverClick()
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("new_chat_button")
                    ) {
                        Icon(Icons.Filled.AddComment, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New Chat", style = MaterialTheme.typography.labelLarge)
                    }
                }

                // Firestore Real-Time Sync Status Banner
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
                                    text = if (loadedConversations.isEmpty()) {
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

                if (loadedConversations.isNotEmpty()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search listing, seller, or message...") },
                        leadingIcon = {
                            Icon(Icons.Filled.Search, contentDescription = "Search chats")
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.background,
                            unfocusedContainerColor = MaterialTheme.colorScheme.background
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("messages_search_input")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(InboxFilter.entries) { filter ->
                            val count = when (filter) {
                                InboxFilter.ALL -> loadedConversations.size
                                InboxFilter.BUYING -> loadedConversations.count { it.buyerId == currentUserId }
                                InboxFilter.SELLING -> loadedConversations.count { it.sellerId == currentUserId }
                                InboxFilter.OFFERS -> loadedConversations.count { it.offerAmount != null }
                            }
                            FilterChip(
                                selected = selectedFilter == filter,
                                onClick = { selectedFilter = filter },
                                label = { Text("${filter.label} ($count)") },
                                modifier = Modifier.testTag("messages_filter_${filter.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        when (conversationsState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            is UiState.Error -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(conversationsState.message, color = MaterialTheme.colorScheme.error)
            }

            is UiState.Success -> {
                val conversations = conversationsState.data
                if (conversations.isEmpty()) {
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
                            Text(
                                text = "No conversations yet",
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Pick any active listing to ask about condition, send an offer, or arrange a safe local meetup in real time.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    if (chatableListings.isNotEmpty()) {
                                        showNewChatSheet = true
                                    } else {
                                        onBrowseDiscoverClick()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("start_chat_from_empty_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (chatableListings.isNotEmpty()) "Message a Seller" else "Browse Listings")
                            }
                        }
                    }
                } else {
                    val q = searchQuery.trim().lowercase()
                    val filtered = conversations.filter { conv ->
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

                    if (filtered.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "No conversations match that filter",
                                    style = MaterialTheme.typography.titleMedium
                                )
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
                            items(filtered, key = { it.id }) { conv ->
                                val isBuyer = conv.buyerId == currentUserId
                                val counterpartId = if (isBuyer) conv.sellerId else conv.buyerId
                                val counterpartName = if (isBuyer) conv.sellerName else conv.buyerName
                                val counterpartSeller = sellersById[counterpartId]
                                val linkedListing = listingsById[conv.listingId]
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
                                    onClick = { onConversationClick(conv) },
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
                                                    color = if (isBuyer) MaterialTheme.colorScheme.primaryContainer
                                                    else MaterialTheme.colorScheme.secondaryContainer,
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = roleLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isBuyer) MaterialTheme.colorScheme.onPrimaryContainer
                                                        else MaterialTheme.colorScheme.onSecondaryContainer,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                                if (linkedListing?.statusEnum == ListingStatus.SOLD) {
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.errorContainer,
                                                        shape = RoundedCornerShape(6.dp)
                                                    ) {
                                                        Text(
                                                            text = "SOLD",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.error,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.weight(1f))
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
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewChatSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showNewChatSheet = false },
            sheetState = sheetState
        ) {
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
                            onClick = {
                                showNewChatSheet = false
                                selectedListingForChat = item
                            },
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
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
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

    selectedListingForChat?.let { target ->
        val targetSymbol = MarketplaceRegions.currencySymbolFor(
            currencyCode = target.effectiveCurrencyCode,
            countryCode = target.countryCode
        )
        var msg by remember(target.id) { mutableStateOf("Hi! Is \"${target.title}\" still available?") }
        var offerText by remember(target.id) { mutableStateOf("") }
        var showError by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { selectedListingForChat = null },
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
                        if (msg.isBlank()) {
                            showError = true
                        } else {
                            val offer = offerText.toDoubleOrNull()?.takeIf { it > 0.0 }
                            selectedListingForChat = null
                            onStartListingChat(target, msg.trim(), offer)
                        }
                    },
                    modifier = Modifier.testTag("confirm_new_chat_send")
                ) {
                    Text("Start Chat")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedListingForChat = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChatThreadScreen(
    conversation: Conversation,
    messagesState: UiState<List<ChatMessage>>,
    currentUserId: String,
    onBack: () -> Unit,
    onViewListing: (String) -> Unit,
    onSendMessage: (text: String, offerPrice: Double?) -> Unit,
    translateState: AiTaskState<String> = AiTaskState.Idle,
    onTranslateText: (text: String, targetLang: String) -> Unit = { _, _ -> },
    counterpartProfile: SellerProfile? = null,
    listing: Listing? = null,
    isCloudSignedIn: Boolean = false,
    isSending: Boolean = false,
    onSendWithResult: ((text: String, offerPrice: Double?, onSuccess: () -> Unit) -> Unit)? = null,
    onClearTranslateState: () -> Unit = {},
    onViewSellerProfile: (sellerId: String, businessId: String?) -> Unit = { _, _ -> },
    isSigningInToCloud: Boolean = false,
    onSignInWithGoogleClick: () -> Unit = {},
    activeEscrowOrder: EscrowOrder? = null,
    onTranslateAudio: (audioBytes: ByteArray, mimeType: String, targetLang: String) -> Unit = { _, _, _ -> },
    onAdvanceEscrow: (EscrowOrder, EscrowStatus) -> Unit = { _, _ -> },
    onReportChat: (ReportReason, String) -> Unit = { _, _ -> },
    onBlockUser: (String) -> Unit = {},
    translatedMessages: Map<String, String> = emptyMap(),
    translatingMessageIds: Set<String> = emptySet(),
    onTranslateMessageBubble: ((messageId: String, text: String, targetLang: String) -> Unit)? = null,
    onUpdateListingStatus: ((ListingStatus) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isBuyer = conversation.buyerId == currentUserId
    val counterpartId = if (isBuyer) conversation.sellerId else conversation.buyerId
    val counterpartName = if (isBuyer) conversation.sellerName else conversation.buyerName
    var messageText by remember(conversation.id) { mutableStateOf("") }
    var showOfferInput by remember(conversation.id) { mutableStateOf(false) }
    var offerText by remember(conversation.id) { mutableStateOf("") }
    var messageToTranslate by remember(conversation.id) { mutableStateOf<String?>(null) }
    var selectedTargetLang by remember(conversation.id) { mutableStateOf("English") }
    var showSafetyMenu by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showBlockDialog by remember { mutableStateOf(false) }
    var showVoiceTranslator by remember(conversation.id) { mutableStateOf(false) }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var voiceError by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    val voiceTranslator = remember { LiveVoiceTranslator(context) }
    DisposableEffect(Unit) {
        onDispose { voiceTranslator.release() }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceTranslator.startRecording()
                .onSuccess {
                    isRecordingVoice = true
                    voiceError = null
                }
                .onFailure { err ->
                    isRecordingVoice = false
                    voiceError = err.localizedMessage ?: "Microphone unavailable."
                }
        } else {
            isRecordingVoice = false
            voiceError = "Microphone permission is required for live voice translation."
        }
    }

    val quickReplies = if (isBuyer) {
        listOf("Is this still available?", "Can we meet today?", "What's your best price?", "Safe public meetup spot?")
    } else {
        listOf("Yes, it's available!", "Pickup works today", "I can accept that offer", "Safe public meetup works")
    }

    val resolvedCurrencyCode = remember(
        listing?.effectiveCurrencyCode,
        conversation.listingPriceLabel,
        listing?.countryCode
    ) {
        MarketplaceRegions.inferCurrencyCode(
            listingCurrencyCode = listing?.effectiveCurrencyCode,
            priceLabel = conversation.listingPriceLabel,
            countryCode = listing?.countryCode
        )
    }
    val offerCurrencySymbol = remember(resolvedCurrencyCode, listing?.countryCode) {
        MarketplaceRegions.currencySymbolFor(resolvedCurrencyCode, listing?.countryCode)
    }

    val messageList = (messagesState as? UiState.Success)?.data.orEmpty()
    val scamWarnings = remember(messageList, currentUserId) {
        messageList
            .filter { it.senderId != currentUserId }
            .flatMap { ScamSafetyDetector.detectWarnings(it.text) }
            .distinct()
    }
    val recommendedSafeZones = remember(listing?.id, listing?.countryCode, listing?.city) {
        MarketplaceRegions.safeMeetupZonesFor(
            countryCode = listing?.countryCode,
            cityName = listing?.city,
            fallbackNeighborhood = listing?.locationName ?: conversation.listingTitle,
            fallbackLat = listing?.latitude,
            fallbackLon = listing?.longitude
        )
    }
    val primarySafeZone = listing?.safeZoneName?.takeIf { it.isNotBlank() }
        ?: recommendedSafeZones.firstOrNull()?.name.orEmpty()

    LaunchedEffect(messageList.size, messageList.lastOrNull()?.id) {
        if (messageList.isNotEmpty()) {
            listState.animateScrollToItem(messageList.lastIndex)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                val bizId = if (counterpartId == listing?.sellerId) listing.businessId else null
                                onViewSellerProfile(counterpartId, bizId)
                            }
                            .padding(vertical = 4.dp, horizontal = 4.dp)
                            .testTag("chat_counterpart_profile_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = counterpartName.firstOrNull()?.uppercase() ?: "C",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = counterpartName,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (counterpartProfile?.verified == true) {
                                    Icon(
                                        imageVector = Icons.Filled.VerifiedUser,
                                        contentDescription = "Verified user",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (counterpartProfile != null) {
                                    Text(
                                        text = formatLastSeen(counterpartProfile.effectiveLastSeen),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Text(
                                        text = if (isBuyer) "Seller · Tap for profile" else "Buyer · Tap for profile",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isCloudSignedIn) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "LIVE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showVoiceTranslator = !showVoiceTranslator },
                        modifier = Modifier.testTag("chat_voice_translator_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = "Live spoken voice translator",
                            tint = if (showVoiceTranslator) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!isCloudSignedIn) {
                        TextButton(
                            onClick = onSignInWithGoogleClick,
                            enabled = !isSigningInToCloud,
                            modifier = Modifier.testTag("chat_go_live_button")
                        ) {
                            if (isSigningInToCloud) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Filled.CloudQueue, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Go Live", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    Box {
                        IconButton(
                            onClick = { showSafetyMenu = true },
                            modifier = Modifier.testTag("chat_safety_menu_button")
                        ) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Chat safety options")
                        }
                        DropdownMenu(
                            expanded = showSafetyMenu,
                            onDismissRequest = { showSafetyMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Report Conversation") },
                                leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null) },
                                onClick = {
                                    showSafetyMenu = false
                                    showReportDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Block $counterpartName") },
                                leadingIcon = { Icon(Icons.Filled.Block, contentDescription = null) },
                                onClick = {
                                    showSafetyMenu = false
                                    showBlockDialog = true
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val draftWarnings = remember(messageText) {
                        ScamSafetyDetector.detectWarnings(messageText)
                    }
                    if (draftWarnings.isNotEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("draft_scam_warning_banner")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Filled.Warning, contentDescription = "Draft warning", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Caution: ${draftWarnings.first()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (isBuyer && listing != null && listing.price > 0.0 && listing.statusEnum != ListingStatus.SOLD) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(0.90 to "-10%", 0.85 to "-15%").forEach { (factor, label) ->
                                val discounted = kotlin.math.round(listing.price * factor * 100.0) / 100.0
                                val formattedDisc = MarketplaceRegions.formatCurrencyAmount(
                                    amount = discounted,
                                    currencyCode = resolvedCurrencyCode,
                                    countryCode = listing.countryCode
                                )
                                SuggestionChip(
                                    onClick = {
                                        showOfferInput = true
                                        offerText = formatEditablePrice(discounted)
                                        if (messageText.isBlank()) {
                                            messageText = "Would you accept $formattedDisc?"
                                        }
                                    },
                                    enabled = !isSending,
                                    label = { Text("Offer $label ($formattedDisc)", style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("quick_offer_${label.filter { it.isDigit() }}")
                                )
                            }
                        }
                    } else if (!isBuyer && listing != null && listing.statusEnum != ListingStatus.SOLD) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            conversation.offerAmount?.let { activeOffer ->
                                val formattedOffer = MarketplaceRegions.formatCurrencyAmount(
                                    amount = activeOffer,
                                    currencyCode = resolvedCurrencyCode,
                                    countryCode = listing.countryCode
                                )
                                item(key = "seller_accept_offer") {
                                    SuggestionChip(
                                        onClick = {
                                            val acceptMsg = "I accept your offer of $formattedOffer! Let's meet up."
                                            if (onSendWithResult != null) {
                                                onSendWithResult(acceptMsg, activeOffer, {})
                                            } else {
                                                onSendMessage(acceptMsg, activeOffer)
                                            }
                                        },
                                        enabled = !isSending,
                                        icon = { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                        label = { Text("Accept $formattedOffer", style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                                item(key = "seller_counter_offer") {
                                    SuggestionChip(
                                        onClick = {
                                            showOfferInput = true
                                            offerText = formatEditablePrice(activeOffer)
                                            messageText = "Thanks for the offer! Could we meet at "
                                        },
                                        enabled = !isSending,
                                        label = { Text("Counter Offer", style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                            if (onUpdateListingStatus != null) {
                                if (listing.statusEnum != ListingStatus.RESERVED) {
                                    item(key = "seller_mark_reserved") {
                                        SuggestionChip(
                                            onClick = { onUpdateListingStatus(ListingStatus.RESERVED) },
                                            label = { Text("Mark Reserved", style = MaterialTheme.typography.labelSmall) },
                                            modifier = Modifier.testTag("chat_mark_reserved_chip")
                                        )
                                    }
                                }
                                item(key = "seller_mark_sold") {
                                    SuggestionChip(
                                        onClick = { onUpdateListingStatus(ListingStatus.SOLD) },
                                        label = { Text("Mark Sold", style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.testTag("chat_mark_sold_chip")
                                    )
                                }
                            }
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(quickReplies) { reply ->
                            SuggestionChip(
                                onClick = {
                                    if (onSendWithResult != null) {
                                        onSendWithResult(reply, null, {})
                                    } else {
                                        onSendMessage(reply, null)
                                    }
                                },
                                enabled = !isSending,
                                label = { Text(reply, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    AnimatedVisibility(visible = showOfferInput) {
                        OutlinedTextField(
                            value = offerText,
                            onValueChange = { offerText = sanitizeDecimalInput(it) },
                            label = { Text("Attach Offer Amount ($offerCurrencySymbol)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chat_offer_input")
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = showOfferInput,
                            onClick = { showOfferInput = !showOfferInput },
                            label = { Icon(Icons.Filled.LocalOffer, contentDescription = "Attach offer", modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.testTag("chat_offer_toggle")
                        )

                        OutlinedTextField(
                            value = messageText,
                            onValueChange = { if (it.length <= 500) messageText = it },
                            placeholder = { Text("Write a message...") },
                            singleLine = false,
                            maxLines = 3,
                            shape = RoundedCornerShape(20.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.background,
                                unfocusedContainerColor = MaterialTheme.colorScheme.background
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_message_input")
                        )

                        Surface(
                            color = if (messageText.isNotBlank() && !isSending) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            shape = CircleShape,
                            onClick = {
                                val trimmed = messageText.trim()
                                if (trimmed.isNotEmpty() && !isSending) {
                                    val offer = if (showOfferInput) offerText.toDoubleOrNull()?.takeIf { it > 0.0 } else null
                                    val clearDraft = {
                                        messageText = ""
                                        offerText = ""
                                        showOfferInput = false
                                    }
                                    if (onSendWithResult != null) {
                                        onSendWithResult(trimmed, offer, clearDraft)
                                    } else {
                                        onSendMessage(trimmed, offer)
                                        clearDraft()
                                    }
                                }
                            },
                            enabled = messageText.isNotBlank() && !isSending,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("send_chat_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isSending) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Send message",
                                        tint = if (messageText.isNotBlank()) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            // Pinned Listing Context Strip
            val tint = categoryTint(conversation.categoryEnum)
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onViewListing(conversation.listingId) }
                    .border(0.75.dp, MaterialTheme.colorScheme.outline)
                    .testTag("chat_listing_context_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tint.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(categoryIcon(conversation.categoryEnum), contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = conversation.listingTitle,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (listing?.statusEnum == ListingStatus.SOLD) {
                                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(6.dp)) {
                                    Text(
                                        text = "SOLD",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            } else if (listing?.statusEnum == ListingStatus.RESERVED) {
                                Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(6.dp)) {
                                    Text(
                                        text = "RESERVED",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = conversation.listingPriceLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            if (listing != null && listing.locationName.isNotBlank()) {
                                Text(
                                    text = "· ${listing.formattedLocation}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (conversation.offerAmount != null) {
                                val convOfferText = MarketplaceRegions.formatCurrencyAmount(
                                    amount = conversation.offerAmount,
                                    currencyCode = resolvedCurrencyCode,
                                    countryCode = listing?.countryCode
                                )
                                Text(
                                    text = "· Offer $convOfferText",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    if (listing != null) {
                        IconButton(
                            onClick = {
                                MapsLauncher.openLocationInGoogleMaps(
                                    context = context,
                                    latitude = listing.latitude,
                                    longitude = listing.longitude,
                                    label = listing.locationName
                                )
                            }
                        ) {
                            Icon(Icons.Filled.Map, contentDescription = "View area in Google Maps", tint = MaterialTheme.colorScheme.secondary)
                        }
                    }
                    TextButton(
                        onClick = { onViewListing(conversation.listingId) },
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier.testTag("chat_view_listing_button")
                    ) {
                        Text("Ad", style = MaterialTheme.typography.labelMedium)
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                    }
                }
            }

            // Live Voice Translator Panel (Speech -> Gemini Translation -> Spoken TTS)
            AnimatedVisibility(visible = showVoiceTranslator) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.75.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Push-to-Talk Voice Translator",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = {
                                    voiceTranslator.cancelRecording()
                                    isRecordingVoice = false
                                    showVoiceTranslator = false
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Close voice translator", modifier = Modifier.size(16.dp))
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("English", "German", "French", "Spanish", "Swedish", "Malay", "Arabic")) { lang ->
                                FilterChip(
                                    selected = selectedTargetLang == lang,
                                    onClick = { selectedTargetLang = lang },
                                    label = { Text(lang, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (isRecordingVoice) {
                                        isRecordingVoice = false
                                        scope.launch {
                                            voiceTranslator.stopRecordingAsM4a()
                                                .onSuccess { clip ->
                                                    voiceError = null
                                                    onTranslateAudio(clip.bytes, clip.mimeType, selectedTargetLang)
                                                }
                                                .onFailure { err ->
                                                    voiceError = err.localizedMessage
                                                }
                                        }
                                    } else {
                                        onClearTranslateState()
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            voiceTranslator.startRecording()
                                                .onSuccess {
                                                    isRecordingVoice = true
                                                    voiceError = null
                                                }
                                                .onFailure { err ->
                                                    voiceError = err.localizedMessage
                                                }
                                        } else {
                                            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("chat_voice_record_button")
                            ) {
                                Icon(
                                    imageVector = if (isRecordingVoice) Icons.Filled.Stop else Icons.Filled.Mic,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isRecordingVoice) "Stop & Translate" else "Speak to Translate")
                            }
                            if (translateState is AiTaskState.Success && translateState.data.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { voiceTranslator.speakTranslation(translateState.data, selectedTargetLang) }
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Play")
                                }
                                OutlinedButton(
                                    onClick = {
                                        messageText = translateState.data.take(480)
                                        showVoiceTranslator = false
                                    }
                                ) {
                                    Text("Use")
                                }
                            }
                        }
                        voiceError?.let { err ->
                            Text(err, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                        }
                        when (translateState) {
                            is AiTaskState.Loading -> Text("Translating voice to $selectedTargetLang...", style = MaterialTheme.typography.bodySmall)
                            is AiTaskState.Streaming -> Text(translateState.partialText, style = MaterialTheme.typography.bodySmall)
                            is AiTaskState.Success -> Text(translateState.data, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            is AiTaskState.Error -> Text(translateState.message, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                            is AiTaskState.Idle -> Unit
                        }
                    }
                }
            }

            // Real-Time Scam & Phishing Alert Banner
            if (scamWarnings.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.75.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
                        .testTag("chat_scam_alert_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Keyword & link heuristic alert — verify in person",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = scamWarnings.first(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        TextButton(onClick = { showReportDialog = true }) {
                            Text("Report", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // Safe Meetup Zone & Buyer Protection Escrow Strip
            if (activeEscrowOrder != null || primarySafeZone.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.75.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (activeEscrowOrder != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "${activeEscrowOrder.statusEnum.label} · ${activeEscrowOrder.formattedAmount}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                val nextAction = when {
                                    isBuyer && activeEscrowOrder.statusEnum == EscrowStatus.DELIVERED_CONFIRMED ->
                                        "Confirm Pickup & Complete" to EscrowStatus.RELEASED
                                    !isBuyer && activeEscrowOrder.statusEnum == EscrowStatus.ESCROW_HELD ->
                                        "Schedule Meetup" to EscrowStatus.MEETUP_SCHEDULED
                                    !isBuyer && activeEscrowOrder.statusEnum == EscrowStatus.MEETUP_SCHEDULED ->
                                        "Mark Handover" to EscrowStatus.DELIVERED_CONFIRMED
                                    else -> null
                                }
                                if (nextAction != null) {
                                    FilledTonalButton(
                                        onClick = { onAdvanceEscrow(activeEscrowOrder, nextAction.second) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(nextAction.first, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                        if (primarySafeZone.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Safe Zone: $primarySafeZone",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        val matchedZone = recommendedSafeZones.firstOrNull()
                                        MapsLauncher.openDirectionsInGoogleMaps(
                                            context = context,
                                            latitude = matchedZone?.latitude ?: listing?.latitude,
                                            longitude = matchedZone?.longitude ?: listing?.longitude,
                                            destinationLabel = primarySafeZone
                                        )
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                ) {
                                    Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Route", style = MaterialTheme.typography.labelSmall)
                                }
                                TextButton(
                                    onClick = {
                                        val spotMsg = "Let's meet at Safe Meetup Zone: $primarySafeZone"
                                        if (onSendWithResult != null) {
                                            onSendWithResult(spotMsg, null, {})
                                        } else {
                                            onSendMessage(spotMsg, null)
                                        }
                                    },
                                    enabled = !isSending,
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                ) {
                                    Text("Share Spot", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            when (messagesState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                is UiState.Error -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(messagesState.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (messagesState.data.isEmpty()) {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                                ) {
                                    Text(
                                        text = "Start chatting about \"${conversation.listingTitle}\" below.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        }

                        items(messagesState.data, key = { it.id }) { msg ->
                            val isMine = msg.senderId == currentUserId
                            val offerVal = msg.offerPrice
                            Column(
                                horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    color = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(
                                        topStart = 18.dp,
                                        topEnd = 18.dp,
                                        bottomStart = if (isMine) 18.dp else 4.dp,
                                        bottomEnd = if (isMine) 4.dp else 18.dp
                                    ),
                                    modifier = Modifier
                                        .widthIn(max = 296.dp)
                                        .then(
                                            if (!isMine) Modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                                            else Modifier
                                        )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (!isMine && msg.senderName.isNotBlank()) {
                                            Text(
                                                text = msg.senderName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        if (offerVal != null) {
                                            val formattedOfferVal = MarketplaceRegions.formatCurrencyAmount(
                                                amount = offerVal,
                                                currencyCode = resolvedCurrencyCode,
                                                countryCode = listing?.countryCode
                                            )
                                            Surface(
                                                color = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)
                                                else MaterialTheme.colorScheme.tertiaryContainer,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = "Offer: $formattedOfferVal",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onTertiaryContainer,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        val translationKey = "${msg.id}|$selectedTargetLang"
                                        val inlineTranslated = translatedMessages[translationKey]
                                        val isTranslatingThis = msg.id in translatingMessageIds
                                        Text(
                                            text = msg.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (!isMine && isTranslatingThis) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.padding(top = 4.dp)
                                            ) {
                                                CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.5.dp)
                                                Text(
                                                    text = "Translating to $selectedTargetLang...",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        } else if (!isMine && !inlineTranslated.isNullOrBlank()) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 4.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = "$selectedTargetLang translation",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.secondary,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                        Text(
                                                            text = inlineTranslated,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { voiceTranslator.speakTranslation(inlineTranslated, selectedTargetLang) },
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.AutoMirrored.Filled.VolumeUp,
                                                            contentDescription = "Speak translated message",
                                                            tint = MaterialTheme.colorScheme.secondary,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            val timeLabel = formatBubbleTimestamp(msg.createdAt)
                                            val statusSuffix = if (isMine && msg.createdAt != null && isCloudSignedIn) {
                                                " · Firestore"
                                            } else ""
                                            Text(
                                                text = "$timeLabel$statusSuffix",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (!isMine) {
                                                TextButton(
                                                    onClick = {
                                                        if (onTranslateMessageBubble != null) {
                                                            onTranslateMessageBubble(msg.id, msg.text, selectedTargetLang)
                                                            onClearTranslateState()
                                                        } else {
                                                            onClearTranslateState()
                                                            messageToTranslate = msg.text
                                                            onTranslateText(msg.text, selectedTargetLang)
                                                        }
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                                                ) {
                                                    Icon(Icons.Filled.Translate, contentDescription = null, modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.size(4.dp))
                                                    Text(
                                                        text = if (inlineTranslated.isNullOrBlank()) "Translate" else "Translated",
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // One-tap Seller negotiation reply for incoming buyer offers
                                if (!isBuyer && !isMine && offerVal != null && listing?.statusEnum != ListingStatus.SOLD) {
                                    val formattedOfferAction = MarketplaceRegions.formatCurrencyAmount(
                                        amount = offerVal,
                                        currencyCode = resolvedCurrencyCode,
                                        countryCode = listing?.countryCode
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        SuggestionChip(
                                            onClick = {
                                                val acceptMsg = "I accept your offer of $formattedOfferAction! Let's arrange pickup."
                                                if (onSendWithResult != null) {
                                                    onSendWithResult(acceptMsg, offerVal, {})
                                                } else {
                                                    onSendMessage(acceptMsg, offerVal)
                                                }
                                            },
                                            enabled = !isSending,
                                            icon = { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                            label = { Text("Accept $formattedOfferAction", style = MaterialTheme.typography.labelSmall) }
                                        )
                                        SuggestionChip(
                                            onClick = {
                                                showOfferInput = true
                                                offerText = formatEditablePrice(offerVal)
                                                messageText = "Thanks for the offer! Could we do "
                                            },
                                            enabled = !isSending,
                                            label = { Text("Counter", style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    messageToTranslate?.let { original ->
        AlertDialog(
            onDismissRequest = {
                messageToTranslate = null
                onClearTranslateState()
            },
            title = { Text("Translate Message") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(original, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("English", "German", "Spanish", "French", "Arabic", "Hindi")) { lang ->
                            FilterChip(
                                selected = selectedTargetLang == lang,
                                onClick = {
                                    selectedTargetLang = lang
                                    onTranslateText(original, lang)
                                },
                                label = { Text(lang, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    when (translateState) {
                        is AiTaskState.Loading -> CircularProgressIndicator(modifier = Modifier.size(22.dp))
                        is AiTaskState.Streaming -> Text(translateState.partialText, style = MaterialTheme.typography.bodyMedium)
                        is AiTaskState.Success -> {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(translateState.data, style = MaterialTheme.typography.bodyMedium)
                                TextButton(
                                    onClick = { voiceTranslator.speakTranslation(translateState.data, selectedTargetLang) }
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Speak Translation")
                                }
                            }
                        }
                        is AiTaskState.Error -> Text(translateState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        is AiTaskState.Idle -> Unit
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        messageToTranslate = null
                        onClearTranslateState()
                    }
                ) { Text("Close") }
            }
        )
    }

    if (showReportDialog) {
        var selectedReason by remember { mutableStateOf(ReportReason.SCAM_PHISHING) }
        var details by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("Report Conversation") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Report suspicious links, off-platform payment requests, or harassment to Trust & Safety.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ReportReason.entries.forEach { reason ->
                            FilterChip(
                                selected = selectedReason == reason,
                                onClick = { selectedReason = reason },
                                label = { Text(reason.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = details,
                        onValueChange = { if (it.length <= 300) details = it },
                        label = { Text("Details (optional)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showReportDialog = false
                        onReportChat(selectedReason, details.trim())
                    }
                ) {
                    Text("Submit Report")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showBlockDialog) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBlockDialog = false },
            title = { Text("Block $counterpartName?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Blocking hides $counterpartName's listings and storefront from your feed. You can unblock them anytime from Studio.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { if (it.length <= 160) reason = it },
                        label = { Text("Reason (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBlockDialog = false
                        onBlockUser(reason.trim())
                    }
                ) {
                    Text("Block User")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBlockDialog = false }) { Text("Cancel") }
            }
        )
    }
}

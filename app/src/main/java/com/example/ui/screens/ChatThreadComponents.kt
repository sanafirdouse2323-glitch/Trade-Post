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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ai.MediaPickerUtils
import com.example.model.ChatMessage
import com.example.model.Conversation
import com.example.model.EscrowOrder
import com.example.model.EscrowStatus
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.model.ListingStatus
import com.example.model.MarketplaceRegions
import com.example.model.ReportReason
import com.example.model.ScamSafetyDetector
import com.example.model.formatEditablePrice
import com.example.model.sanitizeDecimalInput
import com.example.ui.components.categoryIcon
import com.example.ui.components.categoryTint
import com.example.ui.state.AiTaskState
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val bubbleTimeFormatter = ThreadLocal.withInitial {
    SimpleDateFormat("h:mm a", Locale.US)
}

private fun formatBubbleTimestamp(ts: Timestamp?): String {
    val millis = ts?.let { it.seconds * 1000L + it.nanoseconds / 1_000_000L } ?: return "Sending..."
    return bubbleTimeFormatter.get()?.format(Date(millis)).orEmpty()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChatListingContextStrip(
    conversation: Conversation,
    listing: Listing?,
    resolvedCurrencyCode: String,
    onViewListing: () -> Unit,
    onOpenListingMap: () -> Unit
) {
    val tint = categoryTint(conversation.categoryEnum)
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onViewListing)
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
                    if (listing?.effectiveStatusEnum() == ListingStatus.SOLD) {
                        Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = "SOLD",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    } else if (listing?.effectiveStatusEnum() == ListingStatus.RESERVED) {
                        Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = "RESERVED",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    } else if (listing?.effectiveStatusEnum() == ListingStatus.EXPIRED) {
                        Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = "EXPIRED",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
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
                IconButton(onClick = onOpenListingMap) {
                    Icon(Icons.Filled.Map, contentDescription = "View area in Google Maps", tint = MaterialTheme.colorScheme.secondary)
                }
            }
            TextButton(
                onClick = onViewListing,
                contentPadding = PaddingValues(horizontal = 8.dp),
                modifier = Modifier.testTag("chat_view_listing_button")
            ) {
                Text("Ad", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.width(3.dp))
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun ManageQuickRepliesDialog(
    customReplies: List<String>,
    onAddReply: (String) -> Unit,
    onRemoveReply: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quick-Reply Templates") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Save frequent meetup or inquiry replies for 1-tap sending.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { if (it.length <= 100) draft = it },
                        placeholder = { Text("Add custom reply...") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("new_quick_reply_input")
                    )
                    Button(
                        onClick = {
                            val clean = draft.trim()
                            if (clean.length >= 2) {
                                onAddReply(clean)
                                draft = ""
                            }
                        },
                        enabled = draft.trim().length >= 2,
                        modifier = Modifier.testTag("add_quick_reply_button")
                    ) {
                        Text("Add")
                    }
                }
                if (customReplies.isEmpty()) {
                    Text(
                        text = "No custom templates saved yet.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    customReplies.forEach { tmpl ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(start = 10.dp, top = 4.dp, bottom = 4.dp, end = 2.dp)
                            ) {
                                Text(
                                    text = tmpl,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onRemoveReply(tmpl) },
                                    modifier = Modifier.minimumInteractiveComponentSize().size(48.dp)
                                ) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove template $tmpl", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
internal fun ChatVoiceTranslatorPanel(
    visible: Boolean,
    selectedTargetLang: String,
    isRecordingVoice: Boolean,
    voiceError: String?,
    translateState: AiTaskState<String>,
    onSelectLang: (String) -> Unit,
    onToggleRecording: () -> Unit,
    onClose: () -> Unit,
    onSpeakTranslation: (String) -> Unit,
    onUseTranslation: (String) -> Unit
) {
    AnimatedVisibility(visible = visible) {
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
                    Text("Push-to-Talk Voice Translator", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .testTag("chat_voice_close")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close voice translator", modifier = Modifier.size(18.dp))
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("English", "German", "French", "Spanish", "Swedish", "Malay", "Arabic"), key = { it }) { lang ->
                        FilterChip(
                            selected = selectedTargetLang == lang,
                            onClick = { onSelectLang(lang) },
                            label = { Text(lang, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onToggleRecording,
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
                        OutlinedButton(onClick = { onSpeakTranslation(translateState.data) }) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Play")
                        }
                        OutlinedButton(onClick = { onUseTranslation(translateState.data) }) {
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
}

@Composable
internal fun ChatSafeMeetupStrip(
    activeEscrowOrder: EscrowOrder?,
    isBuyer: Boolean,
    primarySafeZone: String,
    isSending: Boolean,
    onAdvanceEscrow: (EscrowOrder, EscrowStatus) -> Unit,
    onRouteSafeZone: () -> Unit,
    onShareSpot: () -> Unit,
    listingCategory: ListingCategory = ListingCategory.PRODUCTS,
    level1Category: String = "",
    onAdvanceEscrowWithDetails: ((EscrowOrder, EscrowStatus, String?, String) -> Unit)? = null,
    isBusinessListing: Boolean = false,
    businessHoursText: String = ""
) {
    if (activeEscrowOrder == null && primarySafeZone.isBlank()) return
    var showSellerPinEntry by remember { mutableStateOf(false) }
    var showPreReleaseChecklist by remember { mutableStateOf(false) }

    fun advanceOrder(order: EscrowOrder, nextStatus: EscrowStatus, enteredPin: String? = null) {
        val detailed = onAdvanceEscrowWithDetails
        if (detailed != null) {
            detailed(order, nextStatus, enteredPin, "")
        } else {
            onAdvanceEscrow(order, nextStatus)
        }
    }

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
                            onClick = {
                                when (nextAction.second) {
                                    EscrowStatus.DELIVERED_CONFIRMED -> {
                                        if (activeEscrowOrder.effectiveRequiresPin) {
                                            showSellerPinEntry = true
                                        } else {
                                            advanceOrder(activeEscrowOrder, EscrowStatus.DELIVERED_CONFIRMED)
                                        }
                                    }
                                    EscrowStatus.RELEASED -> showPreReleaseChecklist = true
                                    else -> advanceOrder(activeEscrowOrder, nextAction.second)
                                }
                            },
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
                        text = if (isBusinessListing) {
                            buildString {
                                append("Store: $primarySafeZone")
                                if (businessHoursText.isNotBlank()) append(" · $businessHoursText")
                            }
                        } else {
                            "Safe Zone: $primarySafeZone"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onRouteSafeZone, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)) {
                        Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Route", style = MaterialTheme.typography.labelSmall)
                    }
                    TextButton(
                        onClick = onShareSpot,
                        enabled = !isSending,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                    ) {
                        Text(if (isBusinessListing) "Share Store" else "Share Spot", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }

    if (showSellerPinEntry && activeEscrowOrder != null) {
        HandoffPinEntryDialog(
            listingTitle = activeEscrowOrder.listingTitle,
            onDismiss = { showSellerPinEntry = false },
            onConfirm = { pin ->
                showSellerPinEntry = false
                advanceOrder(activeEscrowOrder, EscrowStatus.DELIVERED_CONFIRMED, enteredPin = pin)
            }
        )
    }

    if (showPreReleaseChecklist && activeEscrowOrder != null) {
        PreReleaseChecklistDialog(
            category = listingCategory,
            level1Category = level1Category,
            listingTitle = activeEscrowOrder.listingTitle,
            onDismiss = { showPreReleaseChecklist = false },
            onConfirm = {
                showPreReleaseChecklist = false
                advanceOrder(activeEscrowOrder, EscrowStatus.RELEASED)
            }
        )
    }
}

@Composable
internal fun ChatMessageBubbleItem(
    msg: ChatMessage,
    isMine: Boolean,
    isBuyer: Boolean,
    isCloudSignedIn: Boolean,
    isSending: Boolean,
    listing: Listing?,
    resolvedCurrencyCode: String,
    selectedTargetLang: String,
    inlineTranslated: String?,
    isTranslatingThis: Boolean,
    onSpeakTranslated: (String) -> Unit,
    onTranslateBubble: () -> Unit,
    onAcceptOffer: (String, Double) -> Unit,
    onCounterOffer: (Double) -> Unit,
    counterpartUnreadCount: Int = 0,
    isLatestMine: Boolean = false,
    onAnalyzeFraud: (() -> Unit)? = null
) {
    val offerVal = msg.offerPrice
    val isServiceListing = listing?.categoryEnum == ListingCategory.SERVICES
    val hasBlockedUrl = remember(msg.text, isMine) { !isMine && ScamSafetyDetector.containsExternalUrl(msg.text) }
    val displayText = remember(msg.text, isMine) {
        if (!isMine) ScamSafetyDetector.defangExternalUrls(msg.text) else msg.text
    }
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
                        color = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (isServiceListing) "Quote: $formattedOfferVal" else "Offer: $formattedOfferVal",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onTertiaryContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (msg.photoUrl.isNotBlank()) {
                    AsyncImage(
                        model = MediaPickerUtils.decodeDisplayModel(msg.photoUrl),
                        contentDescription = "Job or item photo attached to message",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .testTag("chat_message_photo_${msg.id}")
                    )
                }
                Text(
                    text = displayText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
                if (hasBlockedUrl) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("chat_blocked_link_pill")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Icon(Icons.Filled.LinkOff, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(12.dp))
                            Text(
                                text = "External link blocked",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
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
                                onClick = { onSpeakTranslated(inlineTranslated) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(48.dp)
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
                    val statusSuffix = when {
                        !isMine || msg.createdAt == null -> ""
                        isLatestMine && counterpartUnreadCount == 0 -> " · Read"
                        isCloudSignedIn -> " · Delivered"
                        else -> " · Sent"
                    }
                    Text(
                        text = "$timeLabel$statusSuffix",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!isMine) {
                        TextButton(
                            onClick = onTranslateBubble,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                        ) {
                            Icon(Icons.Filled.Translate, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(
                                text = if (inlineTranslated.isNullOrBlank()) "Translate" else "Translated",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        if (onAnalyzeFraud != null) {
                            TextButton(
                                onClick = onAnalyzeFraud,
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                modifier = Modifier.testTag("ai_fraud_check_btn_${msg.id}")
                            ) {
                                Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("AI Check", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        if (!isBuyer && !isMine && offerVal != null &&
            listing != null &&
            listing.effectiveStatusEnum() == ListingStatus.ACTIVE
        ) {
            val formattedOfferAction = MarketplaceRegions.formatCurrencyAmount(
                amount = offerVal,
                currencyCode = resolvedCurrencyCode,
                countryCode = listing.countryCode
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SuggestionChip(
                    onClick = {
                        onAcceptOffer("I accept your offer of $formattedOfferAction! Let's arrange pickup.", offerVal)
                    },
                    enabled = !isSending,
                    icon = { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(15.dp)) },
                    label = { Text("Accept $formattedOfferAction", style = MaterialTheme.typography.labelSmall) }
                )
                SuggestionChip(
                    onClick = { onCounterOffer(offerVal) },
                    enabled = !isSending,
                    label = { Text("Counter", style = MaterialTheme.typography.labelSmall) }
                )
            }
        } else if (isBuyer && !isMine && offerVal != null && isServiceListing &&
            listing.effectiveStatusEnum() == ListingStatus.ACTIVE
        ) {
            val formattedQuoteAction = MarketplaceRegions.formatCurrencyAmount(
                amount = offerVal,
                currencyCode = resolvedCurrencyCode,
                countryCode = listing.countryCode
            )
            SuggestionChip(
                onClick = {
                    onAcceptOffer("I accept your itemized quote of $formattedQuoteAction! Let's confirm the date.", offerVal)
                },
                enabled = !isSending,
                icon = { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(15.dp)) },
                label = { Text("Accept Quote $formattedQuoteAction", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("accept_service_quote_${msg.id}")
            )
        }
    }
}

@Composable
internal fun ChatComposerBar(
    messageText: String,
    onMessageTextChange: (String) -> Unit,
    showOfferInput: Boolean,
    onToggleOfferInput: () -> Unit,
    offerText: String,
    onOfferTextChange: (String) -> Unit,
    offerCurrencySymbol: String,
    isBuyer: Boolean,
    listing: Listing?,
    conversationOfferAmount: Double?,
    resolvedCurrencyCode: String,
    quickReplies: List<String>,
    isSending: Boolean,
    onQuickOfferPrefill: (Double, String) -> Unit,
    onQuickReplySend: (String) -> Unit,
    onAcceptConversationOffer: (String, Double) -> Unit,
    onCounterConversationOffer: (Double) -> Unit,
    onUpdateListingStatus: ((ListingStatus) -> Unit)?,
    onSendClick: () -> Unit,
    customQuickReplies: List<String> = emptyList(),
    onAddCustomQuickReply: (String) -> Unit = {},
    onRemoveCustomQuickReply: (String) -> Unit = {},
    onOpenItemizedQuoteDialog: (() -> Unit)? = null,
    attachedPhotoUrl: String = "",
    onPickPhotoClick: (() -> Unit)? = null,
    onClearAttachedPhoto: (() -> Unit)? = null
) {
    var showManageTemplates by remember { mutableStateOf(false) }
    val allReplies = remember(customQuickReplies, quickReplies) {
        (customQuickReplies + quickReplies).distinct()
    }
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
            val draftWarnings = remember(messageText) { ScamSafetyDetector.detectWarnings(messageText) }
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

            if (isBuyer && listing != null && listing.price > 0.0 &&
                listing.categoryEnum != ListingCategory.SERVICES &&
                listing.effectiveStatusEnum() == ListingStatus.ACTIVE
            ) {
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
                            onClick = { onQuickOfferPrefill(discounted, formattedDisc) },
                            enabled = !isSending,
                            label = { Text("Offer $label ($formattedDisc)", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("quick_offer_${label.filter { it.isDigit() }}")
                        )
                    }
                }
            } else if (
                !isBuyer &&
                listing != null &&
                listing.effectiveStatusEnum() in listOf(
                    ListingStatus.ACTIVE,
                    ListingStatus.PAUSED,
                    ListingStatus.EXPIRED
                )
            ) {
                val effectiveListingStatus = listing.effectiveStatusEnum()
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (effectiveListingStatus == ListingStatus.ACTIVE) {
                        if (listing.categoryEnum == ListingCategory.SERVICES && onOpenItemizedQuoteDialog != null) {
                            item(key = "seller_send_itemized_quote") {
                                SuggestionChip(
                                    onClick = onOpenItemizedQuoteDialog,
                                    enabled = !isSending,
                                    icon = { Icon(Icons.Filled.RequestQuote, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                    label = { Text("Send Itemized Quote", style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("open_itemized_quote_dialog_button")
                                )
                            }
                        }
                        conversationOfferAmount?.let { activeOffer ->
                            val formattedOffer = MarketplaceRegions.formatCurrencyAmount(
                                amount = activeOffer,
                                currencyCode = resolvedCurrencyCode,
                                countryCode = listing.countryCode
                            )
                            item(key = "seller_accept_offer") {
                                SuggestionChip(
                                    onClick = {
                                        onAcceptConversationOffer("I accept your offer of $formattedOffer! Let's meet up.", activeOffer)
                                    },
                                    enabled = !isSending,
                                    icon = { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                    label = { Text("Accept $formattedOffer", style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                            item(key = "seller_counter_offer") {
                                SuggestionChip(
                                    onClick = { onCounterConversationOffer(activeOffer) },
                                    enabled = !isSending,
                                    label = { Text("Counter Offer", style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                    if (onUpdateListingStatus != null) {
                        if (effectiveListingStatus == ListingStatus.ACTIVE) {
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
                item(key = "manage_templates_chip") {
                    SuggestionChip(
                        onClick = { showManageTemplates = true },
                        icon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp)) },
                        label = { Text("Templates", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("manage_quick_replies_chip")
                    )
                }
                items(allReplies, key = { "qr_$it" }) { reply ->
                    SuggestionChip(
                        onClick = { onQuickReplySend(reply) },
                        enabled = !isSending,
                        label = { Text(reply, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            if (attachedPhotoUrl.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AsyncImage(
                        model = MediaPickerUtils.decodeDisplayModel(attachedPhotoUrl),
                        contentDescription = "Attached photo preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                            .testTag("chat_draft_photo_preview")
                    )
                    Text(
                        text = "Photo ready to send",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    if (onClearAttachedPhoto != null) {
                        IconButton(
                            onClick = onClearAttachedPhoto,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Remove attached photo")
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showOfferInput) {
                val offerLabel = if (listing?.categoryEnum == ListingCategory.SERVICES) {
                    "Attach Quote Amount ($offerCurrencySymbol)"
                } else {
                    "Attach Offer Amount ($offerCurrencySymbol)"
                }
                OutlinedTextField(
                    value = offerText,
                    onValueChange = { onOfferTextChange(sanitizeDecimalInput(it)) },
                    label = { Text(offerLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_offer_input")
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = showOfferInput,
                    onClick = onToggleOfferInput,
                    label = { Icon(Icons.Filled.LocalOffer, contentDescription = "Attach offer", modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("chat_offer_toggle")
                )
                if (onPickPhotoClick != null) {
                    IconButton(
                        onClick = onPickPhotoClick,
                        enabled = !isSending,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .testTag("chat_attach_photo_button")
                    ) {
                        Icon(
                            Icons.Filled.AddAPhoto,
                            contentDescription = "Attach photo",
                            tint = if (attachedPhotoUrl.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = messageText,
                    onValueChange = { if (it.length <= 500) onMessageTextChange(it) },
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
                    color = if ((messageText.isNotBlank() || attachedPhotoUrl.isNotBlank()) && !isSending) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    shape = CircleShape,
                    onClick = onSendClick,
                    enabled = (messageText.isNotBlank() || attachedPhotoUrl.isNotBlank()) && !isSending,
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

    if (showManageTemplates) {
        ManageQuickRepliesDialog(
            customReplies = customQuickReplies,
            onAddReply = onAddCustomQuickReply,
            onRemoveReply = onRemoveCustomQuickReply,
            onDismiss = { showManageTemplates = false }
        )
    }
}

@Composable
internal fun TranslateMessageDialog(
    original: String,
    selectedTargetLang: String,
    translateState: AiTaskState<String>,
    onSelectLang: (String) -> Unit,
    onSpeakTranslation: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Translate Message") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(original, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("English", "German", "Spanish", "French", "Arabic", "Hindi"), key = { it }) { lang ->
                        FilterChip(
                            selected = selectedTargetLang == lang,
                            onClick = { onSelectLang(lang) },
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
                            TextButton(onClick = { onSpeakTranslation(translateState.data) }) {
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
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReportConversationDialog(
    onDismiss: () -> Unit,
    onSubmit: (ReportReason, String) -> Unit
) {
    var selectedReason by remember { mutableStateOf(ReportReason.SCAM_PHISHING) }
    var details by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Report Conversation") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Report suspicious links, off-platform payment requests, or harassment to Trust & Safety.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
            Button(onClick = { onSubmit(selectedReason, details.trim()) }) {
                Text("Submit Report")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
internal fun BlockUserDialog(
    counterpartName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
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
            Button(onClick = { onConfirm(reason.trim()) }) {
                Text("Block User")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private data class QuoteLineItemDraft(
    val label: String,
    val priceText: String
)

@Composable
internal fun ItemizedQuoteDialog(
    listingTitle: String,
    currencyCode: String,
    currencySymbol: String,
    countryCode: String?,
    onDismiss: () -> Unit,
    onSendQuote: (formattedQuoteMessage: String, totalAmount: Double) -> Unit
) {
    val lineItems = remember {
        mutableStateListOf(
            QuoteLineItemDraft("Labor & Service", ""),
            QuoteLineItemDraft("Parts / Materials", "")
        )
    }
    var availabilityNote by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    val parsedValidItems = lineItems.mapNotNull { item ->
        val amount = item.priceText.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
        val cleanLabel = item.label.trim()
        if (cleanLabel.isNotBlank() && amount != null) cleanLabel to amount else null
    }
    val totalQuoteAmount = parsedValidItems.sumOf { it.second }
    val formattedTotal = MarketplaceRegions.formatCurrencyAmount(
        amount = totalQuoteAmount,
        currencyCode = currencyCode,
        countryCode = countryCode
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Send Itemized Quote") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "For \"$listingTitle\" — enter 2–4 line items to auto-total your quote.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                lineItems.forEachIndexed { idx, draft ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = draft.label,
                            onValueChange = { updated ->
                                if (updated.length <= 45) {
                                    lineItems[idx] = draft.copy(label = updated)
                                }
                            },
                            label = { Text("Item ${idx + 1}") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.4f)
                                .testTag("quote_line_label_$idx")
                        )
                        OutlinedTextField(
                            value = draft.priceText,
                            onValueChange = { updated ->
                                lineItems[idx] = draft.copy(priceText = sanitizeDecimalInput(updated))
                                showError = false
                            },
                            label = { Text(currencySymbol) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.9f)
                                .testTag("quote_line_price_$idx")
                        )
                        if (lineItems.size > 2) {
                            IconButton(
                                onClick = { lineItems.removeAt(idx) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Remove line item ${idx + 1}")
                            }
                        }
                    }
                }
                if (lineItems.size < 4) {
                    TextButton(
                        onClick = { lineItems.add(QuoteLineItemDraft("Additional Item ${lineItems.size + 1}", "")) },
                        modifier = Modifier.testTag("add_quote_line_item_button")
                    ) {
                        Text("+ Add Line Item")
                    }
                }
                OutlinedTextField(
                    value = availabilityNote,
                    onValueChange = { if (it.length <= 160) availabilityNote = it },
                    label = { Text("Schedule / Notes (optional)") },
                    placeholder = { Text("e.g. Available Sat 10am · ~2h job") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text("Quote Total", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(
                            text = formattedTotal,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (showError) {
                    Text(
                        text = "Enter at least one labeled line item with a price > 0.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (parsedValidItems.isEmpty() || totalQuoteAmount <= 0.0) {
                        showError = true
                    } else {
                        val message = buildString {
                            append("Itemized Quote for \"$listingTitle\":\n")
                            parsedValidItems.forEach { (label, amount) ->
                                val fmt = MarketplaceRegions.formatCurrencyAmount(amount, currencyCode, countryCode)
                                append("• $label: $fmt\n")
                            }
                            append("Total Quote: $formattedTotal")
                            if (availabilityNote.isNotBlank()) {
                                append("\nAvailability: ${availabilityNote.trim()}")
                            }
                        }.take(750)
                        onSendQuote(message, kotlin.math.round(totalQuoteAmount * 100.0) / 100.0)
                    }
                },
                modifier = Modifier.testTag("confirm_send_itemized_quote_button")
            ) {
                Text("Send Quote")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}


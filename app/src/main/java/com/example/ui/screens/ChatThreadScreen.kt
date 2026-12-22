package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ai.LiveVoiceTranslator
import com.example.ai.MediaPickerUtils
import com.example.location.MapsLauncher
import com.example.model.ChatFraudAnalysis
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
import com.example.model.SellerProfile
import com.example.model.formatEditablePrice
import com.example.model.formatLastSeen
import com.example.ui.components.CrossBorderWarningBanner
import com.example.ui.state.AiTaskState
import com.example.ui.state.UiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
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
    onUpdateListingStatus: ((ListingStatus) -> Unit)? = null,
    onAdvanceEscrowWithDetails: ((EscrowOrder, EscrowStatus, String?, String) -> Unit)? = null,
    chatFraudState: AiTaskState<ChatFraudAnalysis> = AiTaskState.Idle,
    onAnalyzeChatFraud: (conversationTitle: String, recentMessages: List<String>, targetMessage: String) -> Unit = { _, _, _ -> },
    onClearChatFraud: () -> Unit = {},
    customQuickReplies: List<String> = emptyList(),
    onAddCustomQuickReply: (String) -> Unit = {},
    onRemoveCustomQuickReply: (String) -> Unit = {},
    onSendWithPhotoResult: ((text: String, offerPrice: Double?, photoUrl: String, onSuccess: () -> Unit) -> Unit)? = null,
    businessPage: com.example.model.BusinessPage? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isBuyer = conversation.buyerId == currentUserId
    val counterpartId = if (isBuyer) conversation.sellerId else conversation.buyerId
    val counterpartName = if (isBuyer) conversation.sellerName else conversation.buyerName
    var messageText by remember(conversation.id) { mutableStateOf("") }
    var showOfferInput by remember(conversation.id) { mutableStateOf(false) }
    var offerText by remember(conversation.id) { mutableStateOf("") }
    var draftPhotoUrl by remember(conversation.id) { mutableStateOf("") }
    var showItemizedQuoteDialog by remember(conversation.id) { mutableStateOf(false) }
    var messageToTranslate by remember(conversation.id) { mutableStateOf<String?>(null) }
    var selectedTargetLang by remember(conversation.id) { mutableStateOf("English") }
    var showSafetyMenu by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showBlockDialog by remember { mutableStateOf(false) }
    var showVoiceTranslator by remember(conversation.id) { mutableStateOf(false) }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var voiceError by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    val chatPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                MediaPickerUtils.encodeCompressedPhotoDataUri(
                    context = context,
                    uri = uri,
                    isCoverThumbnail = true
                ).onSuccess { encoded ->
                    draftPhotoUrl = encoded
                }.onFailure { err ->
                    android.widget.Toast.makeText(
                        context,
                        err.localizedMessage ?: "Could not attach photo. Please try another image.",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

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

    val quickReplies = remember(isBuyer) {
        if (isBuyer) {
            listOf("Is this still available?", "Can we meet today?", "What's your best price?", "Safe public meetup spot?")
        } else {
            listOf("Yes, it's available!", "Pickup works today", "I can accept that offer", "Safe public meetup works")
        }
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
    val hasOtpPhishing = remember(messageList, currentUserId) {
        messageList.any { it.senderId != currentUserId && ScamSafetyDetector.containsOtpRequest(it.text) }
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
    val isBusinessListing = listing?.sellerAccountTypeEnum == com.example.model.AccountType.BUSINESS || businessPage != null
    val primarySafeZone = if (isBusinessListing) {
        businessPage?.businessAddress?.takeIf { it.isNotBlank() }
            ?: listing?.safeZoneName?.takeIf { it.isNotBlank() }
            ?: listing?.formattedLocation.orEmpty()
    } else {
        listing?.safeZoneName?.takeIf { it.isNotBlank() }
            ?: recommendedSafeZones.firstOrNull()?.name.orEmpty()
    }

    LaunchedEffect(messageList.size, messageList.lastOrNull()?.id) {
        if (messageList.isNotEmpty()) {
            listState.animateScrollToItem(1 + messageList.lastIndex)
        }
    }

    fun sendTextOrOffer(
        text: String,
        offer: Double?,
        photoUrl: String = "",
        clearAfter: Boolean = false
    ) {
        val clearDraft = {
            if (clearAfter) {
                messageText = ""
                offerText = ""
                draftPhotoUrl = ""
                showOfferInput = false
            }
        }
        val withPhoto = onSendWithPhotoResult
        if (withPhoto != null && photoUrl.isNotBlank()) {
            withPhoto(text, offer, photoUrl, clearDraft)
        } else if (onSendWithResult != null) {
            onSendWithResult(text, offer, clearDraft)
        } else {
            onSendMessage(text, offer)
            clearDraft()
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
                                    val presence = remember(counterpartProfile.effectiveLastSeen, counterpartProfile.showLastSeen) {
                                        com.example.model.formatPresenceStatus(
                                            timestamp = counterpartProfile.effectiveLastSeen,
                                            showLastSeen = counterpartProfile.showLastSeen
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when (presence.state) {
                                                    com.example.model.PresenceState.ONLINE -> MaterialTheme.colorScheme.secondary
                                                    com.example.model.PresenceState.OFFLINE -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                                    com.example.model.PresenceState.HIDDEN -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                                }
                                            )
                                    )
                                    Text(
                                        text = presence.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (presence.state == com.example.model.PresenceState.ONLINE) {
                                            MaterialTheme.colorScheme.secondary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                } else {
                                    Text(
                                        text = if (isBuyer) "Seller · Tap for profile" else "Buyer · Tap for profile",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isCloudSignedIn) {
                                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(6.dp)) {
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
                        DropdownMenu(expanded = showSafetyMenu, onDismissRequest = { showSafetyMenu = false }) {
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
            ChatComposerBar(
                messageText = messageText,
                onMessageTextChange = { messageText = it },
                showOfferInput = showOfferInput,
                onToggleOfferInput = { showOfferInput = !showOfferInput },
                offerText = offerText,
                onOfferTextChange = { offerText = it },
                offerCurrencySymbol = offerCurrencySymbol,
                isBuyer = isBuyer,
                listing = listing,
                conversationOfferAmount = conversation.offerAmount,
                resolvedCurrencyCode = resolvedCurrencyCode,
                quickReplies = quickReplies,
                isSending = isSending,
                onQuickOfferPrefill = { discounted, formattedDisc ->
                    showOfferInput = true
                    offerText = formatEditablePrice(discounted)
                    if (messageText.isBlank()) {
                        messageText = "Would you accept $formattedDisc?"
                    }
                },
                onQuickReplySend = { reply -> sendTextOrOffer(reply, null) },
                onAcceptConversationOffer = { msg, amount -> sendTextOrOffer(msg, amount) },
                onCounterConversationOffer = { activeOffer ->
                    showOfferInput = true
                    offerText = formatEditablePrice(activeOffer)
                    messageText = "Thanks for the offer! Could we meet at "
                },
                onUpdateListingStatus = onUpdateListingStatus,
                onSendClick = {
                    val trimmed = messageText.trim()
                    val hasPhoto = draftPhotoUrl.isNotBlank()
                    if ((trimmed.isNotEmpty() || hasPhoto) && !isSending) {
                        val effectiveText = trimmed.ifBlank { "Attached photo" }
                        val offer = if (showOfferInput) offerText.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 } else null
                        sendTextOrOffer(effectiveText, offer, photoUrl = draftPhotoUrl, clearAfter = true)
                    }
                },
                customQuickReplies = customQuickReplies,
                onAddCustomQuickReply = onAddCustomQuickReply,
                onRemoveCustomQuickReply = onRemoveCustomQuickReply,
                onOpenItemizedQuoteDialog = if (!isBuyer && listing?.categoryEnum == ListingCategory.SERVICES) {
                    { showItemizedQuoteDialog = true }
                } else null,
                attachedPhotoUrl = draftPhotoUrl,
                onPickPhotoClick = if (onSendWithPhotoResult != null) {
                    {
                        chatPhotoLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                } else null,
                onClearAttachedPhoto = { draftPhotoUrl = "" }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            ChatListingContextStrip(
                conversation = conversation,
                listing = listing,
                resolvedCurrencyCode = resolvedCurrencyCode,
                onViewListing = { onViewListing(conversation.listingId) },
                onOpenListingMap = {
                    if (listing != null) {
                        MapsLauncher.openLocationInGoogleMaps(
                            context = context,
                            latitude = listing.latitude,
                            longitude = listing.longitude,
                            label = listing.locationName
                        )
                    }
                }
            )

            ChatVoiceTranslatorPanel(
                visible = showVoiceTranslator,
                selectedTargetLang = selectedTargetLang,
                isRecordingVoice = isRecordingVoice,
                voiceError = voiceError,
                translateState = translateState,
                onSelectLang = { selectedTargetLang = it },
                onToggleRecording = {
                    if (isRecordingVoice) {
                        isRecordingVoice = false
                        scope.launch {
                            voiceTranslator.stopRecordingAsM4a()
                                .onSuccess { clip ->
                                    voiceError = null
                                    onTranslateAudio(clip.bytes, clip.mimeType, selectedTargetLang)
                                }
                                .onFailure { err -> voiceError = err.localizedMessage }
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
                                .onFailure { err -> voiceError = err.localizedMessage }
                        } else {
                            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                },
                onClose = {
                    voiceTranslator.cancelRecording()
                    isRecordingVoice = false
                    showVoiceTranslator = false
                },
                onSpeakTranslation = { text -> voiceTranslator.speakTranslation(text, selectedTargetLang) },
                onUseTranslation = { text ->
                    messageText = text.take(480)
                    showVoiceTranslator = false
                }
            )

            if (isBuyer && listing != null) {
                val crossBorder = remember(listing, businessPage) {
                    listing.assessCrossBorder(businessPage)
                }
                if (crossBorder.shouldWarnBuyer) {
                    CrossBorderWarningBanner(
                        assessment = crossBorder,
                        compact = true,
                        modifier = Modifier.testTag("chat_cross_border_banner")
                    )
                }
            }

            if (hasOtpPhishing) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.error)
                        .testTag("chat_otp_phishing_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Security, contentDescription = "OTP phishing shield", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "OTP & Code Theft Alert",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Never share SMS, 2FA, or banking verification codes with anyone in chat.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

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

            if (chatFraudState !is AiTaskState.Idle) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.75.dp, MaterialTheme.colorScheme.outline)
                        .testTag("chat_fraud_copilot_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        when (chatFraudState) {
                            is AiTaskState.Loading -> Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text("Analyzing message safety...", style = MaterialTheme.typography.labelMedium)
                            }
                            is AiTaskState.Error -> Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(chatFraudState.message, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f))
                                TextButton(onClick = onClearChatFraud) { Text("Dismiss", style = MaterialTheme.typography.labelSmall) }
                            }
                            is AiTaskState.Success -> {
                                val analysis = chatFraudState.data
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "AI Safety Check: ${analysis.riskLevel} · ${analysis.patternCategory}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (analysis.riskLevel.equals("HIGH", true)) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (analysis.riskLevel.equals("HIGH", true) || analysis.riskLevel.equals("MEDIUM", true)) {
                                            TextButton(onClick = { showReportDialog = true }) {
                                                Text("Report", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                        TextButton(onClick = onClearChatFraud) {
                                            Text("Dismiss", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                                if (analysis.explanation.isNotBlank()) {
                                    Text(
                                        text = analysis.explanation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                if (analysis.recommendedAction.isNotBlank()) {
                                    Text(
                                        text = "Tip: ${analysis.recommendedAction}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            else -> Unit
                        }
                    }
                }
            }

            ChatSafeMeetupStrip(
                activeEscrowOrder = activeEscrowOrder,
                isBuyer = isBuyer,
                primarySafeZone = primarySafeZone,
                isSending = isSending,
                onAdvanceEscrow = onAdvanceEscrow,
                onRouteSafeZone = {
                    val matchedZone = recommendedSafeZones.firstOrNull()
                    MapsLauncher.openDirectionsInGoogleMaps(
                        context = context,
                        latitude = matchedZone?.latitude ?: listing?.latitude,
                        longitude = matchedZone?.longitude ?: listing?.longitude,
                        destinationLabel = primarySafeZone
                    )
                },
                onShareSpot = {
                    val msg = if (isBusinessListing) {
                        val hoursSuffix = businessPage?.hoursText?.takeIf { it.isNotBlank() }?.let { " (Hours: $it)" }.orEmpty()
                        "Store pickup location: $primarySafeZone$hoursSuffix"
                    } else {
                        "Let's meet at Safe Meetup Zone: $primarySafeZone"
                    }
                    sendTextOrOffer(msg, null)
                },
                listingCategory = listing?.categoryEnum ?: ListingCategory.PRODUCTS,
                level1Category = listing?.categorySelection?.level1.orEmpty(),
                onAdvanceEscrowWithDetails = onAdvanceEscrowWithDetails,
                isBusinessListing = isBusinessListing,
                businessHoursText = businessPage?.hoursText.orEmpty()
            )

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
                    val counterpartUnread = conversation.unreadCountFor(counterpartId)
                    val latestMineId = remember(messagesState.data, currentUserId) {
                        messagesState.data.lastOrNull { it.senderId == currentUserId }?.id
                    }
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isBusinessListing) {
                                        "Business Pickup Tip: Keep chat & confirmations inside LocalTrust. Verify registration details and request an official receipt at pickup."
                                    } else {
                                        "Safe Meetup Tip: Keep chat & payments inside LocalTrust. Never pay deposits, gift cards, or wire transfers off-app."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }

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
                            val translationKey = "${msg.id}|$selectedTargetLang"
                            ChatMessageBubbleItem(
                                msg = msg,
                                isMine = isMine,
                                isBuyer = isBuyer,
                                isCloudSignedIn = isCloudSignedIn,
                                isSending = isSending,
                                listing = listing,
                                resolvedCurrencyCode = resolvedCurrencyCode,
                                selectedTargetLang = selectedTargetLang,
                                inlineTranslated = translatedMessages[translationKey],
                                isTranslatingThis = msg.id in translatingMessageIds,
                                onSpeakTranslated = { translated -> voiceTranslator.speakTranslation(translated, selectedTargetLang) },
                                onTranslateBubble = {
                                    if (onTranslateMessageBubble != null) {
                                        onTranslateMessageBubble(msg.id, msg.text, selectedTargetLang)
                                        onClearTranslateState()
                                    } else {
                                        onClearTranslateState()
                                        messageToTranslate = msg.text
                                        onTranslateText(msg.text, selectedTargetLang)
                                    }
                                },
                                onAcceptOffer = { acceptMsg, amount -> sendTextOrOffer(acceptMsg, amount) },
                                onCounterOffer = { amount ->
                                    showOfferInput = true
                                    offerText = formatEditablePrice(amount)
                                    messageText = "Thanks for the offer! Could we do "
                                },
                                counterpartUnreadCount = counterpartUnread,
                                isLatestMine = isMine && msg.id == latestMineId,
                                onAnalyzeFraud = if (!isMine) {
                                    {
                                        onAnalyzeChatFraud(
                                            conversation.listingTitle,
                                            messageList.takeLast(8).map { "${it.senderName}: ${it.text}" },
                                            msg.text
                                        )
                                    }
                                } else null
                            )
                        }
                    }
                }
            }
        }
    }

    messageToTranslate?.let { original ->
        TranslateMessageDialog(
            original = original,
            selectedTargetLang = selectedTargetLang,
            translateState = translateState,
            onSelectLang = { lang ->
                selectedTargetLang = lang
                onTranslateText(original, lang)
            },
            onSpeakTranslation = { text -> voiceTranslator.speakTranslation(text, selectedTargetLang) },
            onDismiss = {
                messageToTranslate = null
                onClearTranslateState()
            }
        )
    }

    if (showReportDialog) {
        ReportConversationDialog(
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details ->
                showReportDialog = false
                onReportChat(reason, details)
            }
        )
    }

    if (showBlockDialog) {
        BlockUserDialog(
            counterpartName = counterpartName,
            onDismiss = { showBlockDialog = false },
            onConfirm = { reason ->
                showBlockDialog = false
                onBlockUser(reason)
            }
        )
    }

    if (showItemizedQuoteDialog && listing != null && !isBuyer) {
        ItemizedQuoteDialog(
            listingTitle = listing.title,
            currencyCode = resolvedCurrencyCode,
            currencySymbol = offerCurrencySymbol,
            countryCode = listing.countryCode,
            onDismiss = { showItemizedQuoteDialog = false },
            onSendQuote = { formattedQuote, totalAmount ->
                showItemizedQuoteDialog = false
                sendTextOrOffer(formattedQuote, totalAmount)
            }
        )
    }
}

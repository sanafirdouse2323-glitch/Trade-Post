package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.ManageSearch
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.toSeoSlug
import androidx.core.content.ContextCompat
import com.example.ai.AiListingAnalysis
import com.example.ai.AiSearchMatch
import com.example.ai.DeepResearchDepth
import com.example.ai.DeepResearchFocus
import com.example.ai.DeepResearchPlan
import com.example.ai.DeepResearchProgress
import com.example.ai.DeepResearchReport
import com.example.ai.GroundedAnswer
import com.example.ai.ItemValuationEstimate
import com.example.ai.LiveVoiceTranslator
import com.example.ai.LoadedDocumentBytes
import com.example.ai.MediaPickerUtils
import com.example.ai.SearchAgentMode
import com.example.ai.SearchAgentTurn
import com.example.ai.SortScoreDecisionResult
import com.example.ai.SortScoreMode
import com.example.location.MapsLauncher
import com.example.model.CategoryAttributeRegistry
import com.example.model.CategorySelection
import com.example.model.LISTING_CONDITION_OPTIONS
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.model.MarketplaceRegions
import com.example.ui.components.ItemValuationEstimatePanel
import com.example.ui.components.rememberAppHaptics
import com.example.ui.state.AiChatBubble
import com.example.ui.state.AiTaskState
import com.example.ui.theme.LocalAiAccentColors
import com.example.ui.theme.LocalReducedMotion
import com.example.util.ParsedSvgDocument
import com.example.util.SvgPreviewCanvas
import com.example.util.SvgStudioUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AiStudioGroup(val label: String) {
    ASK_FIND("Ask & Find"),
    CREATE_PRICE("Create & Price"),
    CHECK_DECIDE("Check & Decide")
}

enum class AiStudioTab(val label: String, val group: AiStudioGroup) {
    CHAT("Advisor Chat", AiStudioGroup.ASK_FIND),
    MATCH_GROUND("Match & Ground", AiStudioGroup.ASK_FIND),
    DOCS_PHOTO("Docs & Studio", AiStudioGroup.CREATE_PRICE),
    AUDIO_TRANSLATE("Audio & Translate", AiStudioGroup.CHECK_DECIDE),
    DEEP_RESEARCH("Deep Research", AiStudioGroup.CHECK_DECIDE),
    SEARCH_AGENT("Live Search", AiStudioGroup.ASK_FIND),
    DECIDE_SCORE("Sort & Score", AiStudioGroup.CHECK_DECIDE)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAssistantScreen(
    activeListings: List<Listing>,
    userLatitude: Double?,
    userLongitude: Double?,
    chatMessages: List<AiChatBubble>,
    chatState: AiTaskState<String>,
    smartMatchState: AiTaskState<List<AiSearchMatch>>,
    groundedState: AiTaskState<GroundedAnswer>,
    docAnalysisState: AiTaskState<String>,
    translateState: AiTaskState<String>,
    imageGenState: AiTaskState<Bitmap>,
    initialTab: AiStudioTab = AiStudioTab.CHAT,
    initialQuery: String = "",
    onBack: () -> Unit,
    onListingClick: (Listing) -> Unit,
    onSendChat: (String) -> Unit,
    onClearChat: () -> Unit,
    onRunSmartMatch: (String) -> Unit,
    onRunGroundedQuery: (query: String, useMaps: Boolean) -> Unit,
    onAnalyzeDocOrPhoto: (prompt: String, bitmap: Bitmap?, doc: LoadedDocumentBytes?) -> Unit,
    onTranscribeOrTranslate: (text: String, audio: LoadedDocumentBytes?, targetLang: String) -> Unit,
    onGenerateImage: (prompt: String, refBitmap: Bitmap?) -> Unit,
    onClearGeneratedImage: () -> Unit,
    activeCountryName: String = MarketplaceRegions.defaultCountry().name,
    activeCurrencyCode: String = MarketplaceRegions.defaultCountry().currencyCode,
    activeCurrencySymbol: String = MarketplaceRegions.defaultCountry().currencySymbol,
    valuationState: AiTaskState<GroundedAnswer> = AiTaskState.Idle,
    meetupAgentState: AiTaskState<GroundedAnswer> = AiTaskState.Idle,
    svgFlyerState: AiTaskState<ParsedSvgDocument> = AiTaskState.Idle,
    onRunDeepValuation: (itemQuery: String, countryName: String, currencyCode: String, currencySymbol: String) -> Unit = { _, _, _, _ -> },
    onRunMeetupAgent: (locationLabel: String, categoryName: String) -> Unit = { _, _ -> },
    onGenerateSvgFlyer: (headline: String, subtitle: String, priceLabel: String, locationLabel: String, themeStyle: String) -> Unit = { _, _, _, _, _ -> },
    onUpdateSvgLayer: (layerId: String, newText: String?, newFillHex: String?) -> Unit = { _, _, _ -> },
    deepResearchState: AiTaskState<DeepResearchReport> = AiTaskState.Idle,
    deepResearchProgress: String = "",
    deepResearchDetailedProgress: DeepResearchProgress = DeepResearchProgress(),
    deepResearchPlanState: AiTaskState<DeepResearchPlan> = AiTaskState.Idle,
    onPlanDeepResearch: (question: String, focus: DeepResearchFocus, depth: DeepResearchDepth) -> Unit = { _, _, _ -> },
    onUpdateResearchPlanAngles: (List<String>) -> Unit = {},
    onClearResearchPlan: () -> Unit = {},
    onRunDeepResearch: (question: String, focus: DeepResearchFocus, depth: DeepResearchDepth, approvedAngles: List<String>?) -> Unit = { _, _, _, _ -> },
    onCancelDeepResearch: () -> Unit = {},
    onClearDeepResearch: () -> Unit = {},
    searchAgentMessages: List<SearchAgentTurn> = emptyList(),
    searchAgentState: AiTaskState<GroundedAnswer> = AiTaskState.Idle,
    onSendSearchAgentQuery: (query: String, mode: SearchAgentMode) -> Unit = { _, _ -> },
    onClearSearchAgent: () -> Unit = {},
    sortScoreDecideState: AiTaskState<SortScoreDecisionResult> = AiTaskState.Idle,
    onRunSortScoreDecide: (mode: SortScoreMode, inputText: String, rulesOrCategories: String, photoBitmap: Bitmap?) -> Unit = { _, _, _, _ -> },
    onClearSortScoreDecide: () -> Unit = {},
    activeCountryCode: String = MarketplaceRegions.defaultCountryCode(),
    itemValuationState: AiTaskState<ItemValuationEstimate> = AiTaskState.Idle,
    onRunItemValuation: (
        title: String,
        description: String,
        category: ListingCategory,
        condition: String,
        photoBitmap: Bitmap?
    ) -> Unit = { _, _, _, _, _ -> },
    onClearItemValuation: () -> Unit = {}
) {
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    val haptics = rememberAppHaptics()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "LocalTrust AI Studio",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                        Surface(
                            color = LocalAiAccentColors.current.container,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "Gemini",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = LocalAiAccentColors.current.onContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("ai_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (selectedTab == AiStudioTab.CHAT && chatMessages.isNotEmpty()) {
                        TextButton(onClick = onClearChat) { Text("Clear") }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .navigationBarsPadding()
        ) {
            val aiColors = LocalAiAccentColors.current
            val reducedMotion = LocalReducedMotion.current
            val activeGroup = selectedTab.group

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp)
                    ) {
                        AiStudioGroup.entries.forEach { group ->
                            val isGroupSelected = activeGroup == group
                            val segBg by animateColorAsState(
                                targetValue = if (isGroupSelected) aiColors.container else Color.Transparent,
                                animationSpec = tween(if (reducedMotion) 0 else 180),
                                label = "ai_group_bg_${group.name}"
                            )
                            val segTint by animateColorAsState(
                                targetValue = if (isGroupSelected) aiColors.onContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                animationSpec = tween(if (reducedMotion) 0 else 180),
                                label = "ai_group_tint_${group.name}"
                            )
                            val groupIcon = when (group) {
                                AiStudioGroup.ASK_FIND -> Icons.Filled.AutoAwesome
                                AiStudioGroup.CREATE_PRICE -> Icons.Filled.Image
                                AiStudioGroup.CHECK_DECIDE -> Icons.AutoMirrored.Filled.FactCheck
                            }
                            Surface(
                                color = segBg,
                                tonalElevation = if (isGroupSelected) 1.dp else 0.dp,
                                shape = RoundedCornerShape(12.dp),
                                onClick = {
                                    haptics.tick()
                                    val firstTab = AiStudioTab.entries.first { it.group == group }
                                    selectedTab = firstTab
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("ai_group_${group.name.lowercase()}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = groupIcon,
                                        contentDescription = null,
                                        tint = segTint,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = group.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = segTint,
                                        fontWeight = if (isGroupSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(AiStudioTab.entries, key = { it.name }) { tab ->
                        val isSelected = selectedTab == tab
                        val inActiveGroup = tab.group == activeGroup
                        val tabIcon = when (tab) {
                            AiStudioTab.CHAT -> Icons.AutoMirrored.Filled.Chat
                            AiStudioTab.MATCH_GROUND -> Icons.Filled.Layers
                            AiStudioTab.DOCS_PHOTO -> Icons.Filled.Description
                            AiStudioTab.AUDIO_TRANSLATE -> Icons.Filled.Translate
                            AiStudioTab.DEEP_RESEARCH -> Icons.AutoMirrored.Filled.ManageSearch
                            AiStudioTab.SEARCH_AGENT -> Icons.Filled.Public
                            AiStudioTab.DECIDE_SCORE -> Icons.AutoMirrored.Filled.Rule
                        }
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (!isSelected) haptics.tick()
                                selectedTab = tab
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = tabIcon,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = aiColors.container,
                                selectedLabelColor = aiColors.onContainer,
                                selectedLeadingIconColor = aiColors.accent,
                                containerColor = if (inActiveGroup) {
                                    aiColors.container.copy(alpha = 0.24f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                iconColor = if (inActiveGroup) aiColors.onContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                selectedBorderColor = aiColors.accent.copy(alpha = 0.6f),
                                borderColor = Color.Transparent
                            ),
                            modifier = Modifier.testTag("ai_tab_${tab.name.lowercase()}")
                        )
                    }
                }
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                )
            }

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else {
                        fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                    }
                },
                label = "ai_studio_tab_content",
                modifier = Modifier.weight(1f)
            ) { tab ->
            when (tab) {
                AiStudioTab.CHAT -> AiChatTab(
                    chatMessages = chatMessages,
                    chatState = chatState,
                    onSendChat = onSendChat
                )
                AiStudioTab.DEEP_RESEARCH -> AiDeepResearchTab(
                    deepResearchState = deepResearchState,
                    deepResearchProgress = deepResearchProgress,
                    deepResearchDetailedProgress = deepResearchDetailedProgress,
                    deepResearchPlanState = deepResearchPlanState,
                    initialQuestion = initialQuery,
                    onPlanDeepResearch = onPlanDeepResearch,
                    onUpdateResearchPlanAngles = onUpdateResearchPlanAngles,
                    onClearResearchPlan = onClearResearchPlan,
                    onRunDeepResearch = onRunDeepResearch,
                    onCancelDeepResearch = onCancelDeepResearch,
                    onClearDeepResearch = onClearDeepResearch
                )
                AiStudioTab.SEARCH_AGENT -> AiSearchAgentTab(
                    messages = searchAgentMessages,
                    searchAgentState = searchAgentState,
                    onSendQuery = onSendSearchAgentQuery,
                    onClearConversation = onClearSearchAgent
                )
                AiStudioTab.DECIDE_SCORE -> AiSortScoreDecideTab(
                    sortScoreDecideState = sortScoreDecideState,
                    onRunSortScoreDecide = onRunSortScoreDecide,
                    onClearResult = onClearSortScoreDecide
                )
                AiStudioTab.MATCH_GROUND -> AiMatchAndGroundTab(
                    activeListings = activeListings,
                    userLatitude = userLatitude,
                    userLongitude = userLongitude,
                    smartMatchState = smartMatchState,
                    groundedState = groundedState,
                    valuationState = valuationState,
                    meetupAgentState = meetupAgentState,
                    activeCountryName = activeCountryName,
                    activeCountryCode = activeCountryCode,
                    activeCurrencyCode = activeCurrencyCode,
                    activeCurrencySymbol = activeCurrencySymbol,
                    initialQuery = initialQuery,
                    onListingClick = onListingClick,
                    onRunSmartMatch = onRunSmartMatch,
                    onRunGroundedQuery = onRunGroundedQuery,
                    onRunDeepValuation = onRunDeepValuation,
                    onRunMeetupAgent = onRunMeetupAgent,
                    itemValuationState = itemValuationState,
                    onRunItemValuation = onRunItemValuation,
                    onClearItemValuation = onClearItemValuation
                )
                AiStudioTab.DOCS_PHOTO -> AiDocsAndStudioTab(
                    docAnalysisState = docAnalysisState,
                    imageGenState = imageGenState,
                    svgFlyerState = svgFlyerState,
                    activeCountryName = activeCountryName,
                    activeCurrencySymbol = activeCurrencySymbol,
                    onAnalyzeDocOrPhoto = onAnalyzeDocOrPhoto,
                    onGenerateImage = onGenerateImage,
                    onClearGeneratedImage = onClearGeneratedImage,
                    onGenerateSvgFlyer = onGenerateSvgFlyer,
                    onUpdateSvgLayer = onUpdateSvgLayer
                )
                AiStudioTab.AUDIO_TRANSLATE -> AiAudioTranslateTab(
                    translateState = translateState,
                    onTranscribeOrTranslate = onTranscribeOrTranslate
                )
            }
            }
        }
    }
}

@Composable
private fun AiChatTab(
    chatMessages: List<AiChatBubble>,
    chatState: AiTaskState<String>,
    onSendChat: (String) -> Unit
) {
    var input by remember { mutableStateOf("") }
    val isBusy = chatState is AiTaskState.Loading || chatState is AiTaskState.Streaming
    val quickPrompts = listOf(
        "Which listed items offer the best value?",
        "Write a polite offer & safe pickup checklist",
        "What should I inspect before buying a used bike?"
    )

    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            if (chatMessages.isEmpty() && chatState !is AiTaskState.Loading && chatState !is AiTaskState.Streaming) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Marketplace Advisor", style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                "Ask about active local listings, fair pricing, negotiation phrasing, or meetup safety.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            quickPrompts.forEach { sample ->
                                SuggestionChip(
                                    onClick = { onSendChat(sample) },
                                    enabled = !isBusy,
                                    label = { Text(sample, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
            }

            items(chatMessages, key = { it.id }) { bubble ->
                Row(
                    horizontalArrangement = if (bubble.isUser) Arrangement.End else Arrangement.Start,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = if (bubble.isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .widthIn(max = 310.dp)
                            .then(
                                if (!bubble.isUser) Modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                                else Modifier
                            )
                    ) {
                        Text(
                            text = bubble.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (bubble.isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            if (chatState is AiTaskState.Loading || chatState is AiTaskState.Streaming) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.widthIn(max = 310.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text(
                                text = (chatState as? AiTaskState.Streaming)?.partialText ?: "Thinking...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            if (chatState is AiTaskState.Error) {
                item {
                    Text(
                        text = chatState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(12.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Ask LocalTrust AI...") },
                    maxLines = 3,
                    modifier = Modifier.weight(1f).testTag("ai_chat_input")
                )
                IconButton(
                    onClick = {
                        val msg = input.trim()
                        if (msg.isNotEmpty() && !isBusy) {
                            input = ""
                            onSendChat(msg)
                        }
                    },
                    enabled = input.isNotBlank() && !isBusy,
                    modifier = Modifier.size(48.dp).testTag("ai_chat_send")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send to AI")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiMatchAndGroundTab(
    activeListings: List<Listing>,
    userLatitude: Double?,
    userLongitude: Double?,
    smartMatchState: AiTaskState<List<AiSearchMatch>>,
    groundedState: AiTaskState<GroundedAnswer>,
    valuationState: AiTaskState<GroundedAnswer>,
    meetupAgentState: AiTaskState<GroundedAnswer>,
    activeCountryName: String,
    activeCountryCode: String,
    activeCurrencyCode: String,
    activeCurrencySymbol: String,
    initialQuery: String,
    onListingClick: (Listing) -> Unit,
    onRunSmartMatch: (String) -> Unit,
    onRunGroundedQuery: (query: String, useMaps: Boolean) -> Unit,
    onRunDeepValuation: (itemQuery: String, countryName: String, currencyCode: String, currencySymbol: String) -> Unit,
    onRunMeetupAgent: (locationLabel: String, categoryName: String) -> Unit,
    itemValuationState: AiTaskState<ItemValuationEstimate>,
    onRunItemValuation: (
        title: String,
        description: String,
        category: ListingCategory,
        condition: String,
        photoBitmap: Bitmap?
    ) -> Unit,
    onClearItemValuation: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var matchQuery by remember(initialQuery) { mutableStateOf(initialQuery) }
    var groundQuery by remember { mutableStateOf("") }
    var useMapsGrounding by remember { mutableStateOf(false) }
    var valuationQuery by remember { mutableStateOf("") }
    var valuationDescription by remember { mutableStateOf("") }
    var valuationCategory by remember { mutableStateOf(ListingCategory.PRODUCTS) }
    var valuationCondition by remember { mutableStateOf("") }
    var valuationBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var valuationPickerError by remember { mutableStateOf<String?>(null) }
    var meetupArea by remember(activeCountryName) { mutableStateOf(activeCountryName) }
    var meetupCategory by remember { mutableStateOf("Electronics & Products") }

    val valuationPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                MediaPickerUtils.loadScaledBitmap(context, uri)
                    .onSuccess { bmp ->
                        valuationBitmap = bmp
                        valuationPickerError = null
                    }.onFailure { err ->
                        valuationPickerError = err.localizedMessage
                    }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Smart Search & Match against LocalTrust Listings
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Smart Search & Listing Match", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = matchQuery,
                    onValueChange = { matchQuery = it },
                    label = { Text("What are you looking for?") },
                    placeholder = { Text("Describe needs (e.g. commuter bike or carpenter)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("ai_smart_match_input")
                )
                Button(
                    onClick = { onRunSmartMatch(matchQuery) },
                    enabled = smartMatchState !is AiTaskState.Loading,
                    modifier = Modifier.fillMaxWidth().testTag("ai_smart_match_button")
                ) {
                    if (smartMatchState is AiTaskState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(if (smartMatchState is AiTaskState.Loading) "Matching listings..." else "Find Best Matches")
                }

                when (smartMatchState) {
                    is AiTaskState.Error -> Text(smartMatchState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    is AiTaskState.Success -> {
                        if (smartMatchState.data.isEmpty()) {
                            Text("No close matches found in active listings.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            smartMatchState.data.forEach { match ->
                                val item = activeListings.firstOrNull { it.id == match.listingId }
                                if (item != null) {
                                    Surface(
                                        onClick = { onListingClick(item) },
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(item.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                                Text("${match.matchScore}% match", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                            }
                                            Text("${item.formattedPrice} · ${item.locationName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                            Text(match.reason, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> Unit
                }
            }
        }

        // 2. Google Search & Google Maps Grounding
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Google Search & Maps Grounding", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !useMapsGrounding,
                        onClick = { useMapsGrounding = false },
                        leadingIcon = { Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Google Search") }
                    )
                    FilterChip(
                        selected = useMapsGrounding,
                        onClick = { useMapsGrounding = true },
                        leadingIcon = { Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Google Maps Places") }
                    )
                }
                OutlinedTextField(
                    value = groundQuery,
                    onValueChange = { groundQuery = it },
                    label = {
                        Text(if (useMapsGrounding) "Ask about nearby places or meetup spots" else "Check current market prices or specs")
                    },
                    placeholder = {
                        Text(
                            if (useMapsGrounding) "Safe public meetup spots or bike repair shops near me"
                            else "Fair used market price for Herman Miller Aeron chair"
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("ai_grounding_input")
                )
                if (useMapsGrounding && userLatitude != null && userLongitude != null) {
                    Text(
                        "Using your GPS coordinates for Maps grounding",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Button(
                    onClick = { onRunGroundedQuery(groundQuery, useMapsGrounding) },
                    enabled = groundedState !is AiTaskState.Loading,
                    modifier = Modifier.fillMaxWidth().testTag("ai_grounding_button")
                ) {
                    if (groundedState is AiTaskState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(if (useMapsGrounding) "Ask with Google Maps" else "Ask with Google Search")
                }

                when (groundedState) {
                    is AiTaskState.Error -> Text(groundedState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    is AiTaskState.Success -> {
                        Text(groundedState.data.text, style = MaterialTheme.typography.bodyMedium)
                        if (groundedState.data.sources.isNotEmpty()) {
                            Text("Grounded Sources", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                groundedState.data.sources.forEach { src ->
                                    OutlinedButton(onClick = { MapsLauncher.openUrl(context, src.uri) }) {
                                        Icon(
                                            if (src.isMaps) Icons.Filled.Map else Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(src.title, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                    else -> Unit
                }
            }
        }

        // 3. AI Fair Market Item Valuation (Photos + Description + Web Market Comps)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                .testTag("ai_deep_valuation_card")
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Public, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Deep Research Item Valuation", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    text = "Analyze an item name, description, and optional photo to get Quick Sale, Fair Market, and Top Value prices in $activeCurrencyCode ($activeCurrencySymbol) for $activeCountryName.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = valuationQuery,
                    onValueChange = { valuationQuery = it },
                    label = { Text("Item, model, or brand") },
                    placeholder = { Text("e.g. Sony A7 III body or Brompton folding bike") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = valuationDescription,
                    onValueChange = { valuationDescription = it },
                    label = { Text("Description & condition notes (optional)") },
                    placeholder = { Text("e.g. Shutter count 12k, original box, tiny scuff on bottom plate") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Category", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ListingCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = valuationCategory == cat,
                            onClick = {
                                valuationCategory = cat
                                if (!CategoryAttributeRegistry.supportsProductCondition(cat, CategorySelection())) {
                                    valuationCondition = ""
                                }
                            },
                            label = { Text(cat.shortLabel, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("valuation_category_${cat.name.lowercase()}")
                        )
                    }
                }
                if (CategoryAttributeRegistry.supportsProductCondition(valuationCategory, CategorySelection())) {
                    Text("Condition (optional)", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LISTING_CONDITION_OPTIONS.forEach { condOption ->
                            FilterChip(
                                selected = valuationCondition == condOption,
                                onClick = {
                                    valuationCondition = if (valuationCondition == condOption) "" else condOption
                                },
                                label = { Text(condOption, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("valuation_condition_${condOption.lowercase().replace(" ", "_")}")
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = {
                            valuationPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (valuationBitmap != null) "Change Photo" else "Attach Photo")
                    }
                    if (valuationBitmap != null) {
                        TextButton(onClick = { valuationBitmap = null }) {
                            Text("Remove Photo")
                        }
                    }
                }
                valuationBitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Item photo for valuation",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(12.dp))
                    )
                }
                valuationPickerError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = {
                        onRunItemValuation(
                            valuationQuery,
                            valuationDescription,
                            valuationCategory,
                            valuationCondition,
                            valuationBitmap
                        )
                    },
                    enabled = itemValuationState !is AiTaskState.Loading,
                    modifier = Modifier.fillMaxWidth().testTag("ai_studio_estimate_price_button")
                ) {
                    if (itemValuationState is AiTaskState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        if (itemValuationState is AiTaskState.Loading) "Estimating fair prices..."
                        else "Estimate Fair Market Prices ($activeCurrencyCode)"
                    )
                }
                when (itemValuationState) {
                    is AiTaskState.Error -> Text(itemValuationState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    is AiTaskState.Success -> {
                        ItemValuationEstimatePanel(
                            estimate = itemValuationState.data,
                            countryCode = activeCountryCode,
                            onDismiss = onClearItemValuation
                        )
                    }
                    else -> Unit
                }

                OutlinedButton(
                    onClick = { onRunDeepValuation(valuationQuery, activeCountryName, activeCurrencyCode, activeCurrencySymbol) },
                    enabled = valuationState !is AiTaskState.Loading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (valuationState is AiTaskState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(if (valuationState is AiTaskState.Loading) "Researching market..." else "Run Web Narrative Report ($activeCurrencyCode)")
                }
                when (valuationState) {
                    is AiTaskState.Error -> Text(valuationState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    is AiTaskState.Success -> {
                        Text(valuationState.data.text, style = MaterialTheme.typography.bodyMedium)
                        if (valuationState.data.sources.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                valuationState.data.sources.forEach { src ->
                                    OutlinedButton(onClick = { MapsLauncher.openUrl(context, src.uri) }) {
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(src.title, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                    else -> Unit
                }
            }
        }

        // 4. Safe Meetup & Maps Finder
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                .testTag("ai_meetup_agent_card")
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Map, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Text("Safe Meetup & Maps Finder", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    text = "Suggests public police lobbies, transit concourses, and civic libraries nearby. Verify current hours & lighting before meeting; Route opens external Google Maps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = meetupArea,
                    onValueChange = { meetupArea = it },
                    label = { Text("Neighborhood or city") },
                    placeholder = { Text("e.g. Downtown, Midtown, or Shoreditch") },
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Electronics & Products", "Vehicles & Bikes", "Services", "Furniture").forEach { cat ->
                        FilterChip(
                            selected = meetupCategory == cat,
                            onClick = { meetupCategory = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onRunMeetupAgent(meetupArea, meetupCategory) },
                        enabled = meetupAgentState !is AiTaskState.Loading,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (meetupAgentState is AiTaskState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text("Find Safe Spots")
                    }
                    OutlinedButton(
                        onClick = {
                            MapsLauncher.openDirectionsInGoogleMaps(
                                context = context,
                                latitude = userLatitude,
                                longitude = userLongitude,
                                destinationLabel = "${meetupArea.ifBlank { activeCountryName }} safe meetup"
                            )
                        }
                    ) {
                        Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Route")
                    }
                }
                when (meetupAgentState) {
                    is AiTaskState.Error -> Text(meetupAgentState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    is AiTaskState.Success -> {
                        Text(meetupAgentState.data.text, style = MaterialTheme.typography.bodyMedium)
                        if (meetupAgentState.data.sources.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                meetupAgentState.data.sources.forEach { src ->
                                    OutlinedButton(onClick = { MapsLauncher.openUrl(context, src.uri) }) {
                                        Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(src.title, style = MaterialTheme.typography.labelSmall)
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiDocsAndStudioTab(
    docAnalysisState: AiTaskState<String>,
    imageGenState: AiTaskState<Bitmap>,
    svgFlyerState: AiTaskState<ParsedSvgDocument>,
    activeCountryName: String,
    activeCurrencySymbol: String,
    onAnalyzeDocOrPhoto: (prompt: String, bitmap: Bitmap?, doc: LoadedDocumentBytes?) -> Unit,
    onGenerateImage: (prompt: String, refBitmap: Bitmap?) -> Unit,
    onClearGeneratedImage: () -> Unit,
    onGenerateSvgFlyer: (headline: String, subtitle: String, priceLabel: String, locationLabel: String, themeStyle: String) -> Unit,
    onUpdateSvgLayer: (layerId: String, newText: String?, newFillHex: String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pickedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pickedDoc by remember { mutableStateOf<LoadedDocumentBytes?>(null) }
    var pickerError by remember { mutableStateOf<String?>(null) }
    var docPrompt by remember { mutableStateOf("") }
    var imagePrompt by remember { mutableStateOf("") }
    var flyerHeadline by remember { mutableStateOf("LocalTrust Featured Deal") }
    var flyerSubtitle by remember { mutableStateOf("Safe Meetup Zone · Buyer Protection") }
    var flyerPrice by remember(activeCurrencySymbol) { mutableStateOf("${activeCurrencySymbol}180") }
    var flyerLocation by remember(activeCountryName) { mutableStateOf(activeCountryName) }
    var flyerStyle by remember { mutableStateOf("Warm Bazaar") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                MediaPickerUtils.loadScaledBitmap(context, uri)
                    .onSuccess { bmp ->
                        pickedBitmap = bmp
                        pickerError = null
                    }.onFailure { err ->
                        pickerError = err.localizedMessage
                    }
            }
        }
    }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                MediaPickerUtils.loadInlineBytes(context, uri, "application/pdf")
                    .onSuccess { doc ->
                        pickedDoc = doc
                        pickerError = null
                    }.onFailure { err ->
                        pickerError = err.localizedMessage
                    }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Document & Photo Analyzer
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Analyze Docs & Photos", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Select a PDF, spec sheet, receipt, or item photo to summarize key details and inspect value.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (pickedBitmap != null) "Photo Attached" else "Pick Photo")
                    }
                    OutlinedButton(onClick = {
                        docPicker.launch(arrayOf("application/pdf", "text/plain"))
                    }) {
                        Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(pickedDoc?.displayName ?: "Pick PDF/Doc")
                    }
                    if (pickedBitmap != null || pickedDoc != null) {
                        TextButton(onClick = {
                            pickedBitmap = null
                            pickedDoc = null
                            pickerError = null
                        }) {
                            Text("Clear Attachment")
                        }
                    }
                }
                pickedBitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Selected photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(12.dp))
                    )
                }
                pickerError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

                OutlinedTextField(
                    value = docPrompt,
                    onValueChange = { docPrompt = it },
                    label = { Text("Question (optional)") },
                    placeholder = { Text("Summarize condition, specs, or warranty terms...") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onAnalyzeDocOrPhoto(docPrompt, pickedBitmap, pickedDoc) },
                    enabled = docAnalysisState !is AiTaskState.Loading && docAnalysisState !is AiTaskState.Streaming,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Analyze with Gemini")
                }

                when (docAnalysisState) {
                    is AiTaskState.Loading -> CircularProgressIndicator(modifier = Modifier.size(22.dp))
                    is AiTaskState.Streaming -> Text(docAnalysisState.partialText, style = MaterialTheme.typography.bodyMedium)
                    is AiTaskState.Success -> Text(docAnalysisState.data, style = MaterialTheme.typography.bodyMedium)
                    is AiTaskState.Error -> Text(docAnalysisState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    is AiTaskState.Idle -> Unit
                }
            }
        }

        // Studio Image Generator (gemini-nano-banana-2.1)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("AI Showcase Image Generator", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Generate or restyle a clean product showcase banner using Gemini Nano Banana 2.1 (Blaze plan required).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = imagePrompt,
                    onValueChange = { imagePrompt = it },
                    label = { Text("Describe the image or edit") },
                    placeholder = { Text("e.g. Clean sunlit wooden table display for handmade ceramic mugs") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onGenerateImage(imagePrompt, pickedBitmap) },
                    enabled = imageGenState !is AiTaskState.Loading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (imageGenState is AiTaskState.Loading) "Generating (30–60s)..."
                        else if (pickedBitmap != null) "Edit Attached Photo"
                        else "Generate Showcase Image"
                    )
                }

                when (imageGenState) {
                    is AiTaskState.Loading -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth().padding(12.dp)
                        ) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Synthesizing image (may take 30-60s)...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    is AiTaskState.Success -> {
                        Image(
                            bitmap = imageGenState.data.asImageBitmap(),
                            contentDescription = "AI Generated Showcase",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(14.dp))
                        )
                        TextButton(onClick = onClearGeneratedImage) { Text("Clear Image") }
                    }
                    is AiTaskState.Error -> Text(imageGenState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    else -> Unit
                }
            }
        }

        // Editable Layered SVG Flyer & Banner Creator
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                .testTag("ai_svg_studio_card")
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Layers, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Editable SVG Flyer & Banner Studio", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    "Generate a clean vector banner with grouped editable text and color layers ready to share or import into Figma.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = flyerHeadline,
                    onValueChange = { flyerHeadline = it },
                    label = { Text("Headline") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = flyerSubtitle,
                    onValueChange = { flyerSubtitle = it },
                    label = { Text("Subtitle") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = flyerPrice,
                        onValueChange = { flyerPrice = it },
                        label = { Text("Price Tag") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = flyerLocation,
                        onValueChange = { flyerLocation = it },
                        label = { Text("Area") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Warm Bazaar", "Nordic Craft", "Tech Minimal").forEach { style ->
                        FilterChip(
                            selected = flyerStyle == style,
                            onClick = { flyerStyle = style },
                            label = { Text(style, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Button(
                    onClick = {
                        onGenerateSvgFlyer(flyerHeadline, flyerSubtitle, flyerPrice, flyerLocation, flyerStyle)
                    },
                    enabled = svgFlyerState !is AiTaskState.Loading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (svgFlyerState is AiTaskState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(if (svgFlyerState is AiTaskState.Loading) "Composing SVG Layers..." else "Generate Editable SVG")
                }

                when (svgFlyerState) {
                    is AiTaskState.Error -> Text(svgFlyerState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    is AiTaskState.Success -> {
                        val doc = svgFlyerState.data
                        SvgPreviewCanvas(parsedSvg = doc)
                        Text(
                            text = "Editable Layers (${doc.layers.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        val palette = listOf("#1E293B", "#0F766E", "#B45309", "#F59E0B", "#FFFFFF", "#FDE68A")
                        doc.layers.forEach { layer ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${layer.id} · ${layer.tag} (${layer.groupName})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (layer.tag == "text") {
                                        OutlinedTextField(
                                            value = layer.textContent,
                                            onValueChange = { next -> onUpdateSvgLayer(layer.id, next, null) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text("Fill:", style = MaterialTheme.typography.labelSmall)
                                        palette.forEach { hex ->
                                            val swatchColor = remember(hex) {
                                                runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Color.Gray)
                                            }
                                            Surface(
                                                onClick = { onUpdateSvgLayer(layer.id, null, hex) },
                                                color = swatchColor,
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .size(26.dp)
                                                    .border(
                                                        width = if (layer.fillHex.equals(hex, ignoreCase = true)) 2.5.dp else 1.dp,
                                                        color = if (layer.fillHex.equals(hex, ignoreCase = true)) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                                        shape = CircleShape
                                                    )
                                            ) {}
                                        }
                                    }
                                }
                            }
                        }
                        var pngShareError by remember(doc) { mutableStateOf<String?>(null) }
                        var isRenderingPngFlyer by remember(doc) { mutableStateOf(false) }
                        OutlinedButton(
                            onClick = {
                                val exported = SvgStudioUtils.buildSvgFromLayers(doc)
                                SvgStudioUtils.shareSvgSource(context, exported, flyerHeadline) { err ->
                                    pngShareError = err
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export / Share Layered SVG")
                        }
                        Button(
                            onClick = {
                                if (isRenderingPngFlyer) return@Button
                                scope.launch {
                                    isRenderingPngFlyer = true
                                    try {
                                        val qrUrl = "https://localtrust.app/b/${toSeoSlug(flyerHeadline.ifBlank { "localtrust-deal" })}"
                                        val prefix = toSeoSlug(flyerHeadline).ifBlank { "localtrust_flyer" }
                                        val result = withContext(Dispatchers.Default) {
                                            SvgStudioUtils.renderFlyerWithQrToPngUri(
                                                context = context,
                                                parsedSvg = doc,
                                                qrUrl = qrUrl,
                                                fileNamePrefix = prefix
                                            )
                                        }
                                        result.onSuccess { uri ->
                                            pngShareError = null
                                            SvgStudioUtils.shareFlyerPng(context, uri, flyerHeadline) { err ->
                                                pngShareError = err
                                            }
                                        }.onFailure { err ->
                                            pngShareError = err.localizedMessage ?: "Failed to render PNG flyer."
                                        }
                                    } finally {
                                        isRenderingPngFlyer = false
                                    }
                                }
                            },
                            enabled = !isRenderingPngFlyer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("share_flyer_png_button")
                        ) {
                            if (isRenderingPngFlyer) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Rendering PNG...")
                            } else {
                                Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share Flyer + QR PNG")
                            }
                        }
                        if (!pngShareError.isNullOrBlank()) {
                            Text(
                                text = pngShareError.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    else -> Unit
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiAudioTranslateTab(
    translateState: AiTaskState<String>,
    onTranscribeOrTranslate: (text: String, audio: LoadedDocumentBytes?, targetLang: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var inputText by remember { mutableStateOf("") }
    var pickedAudio by remember { mutableStateOf<LoadedDocumentBytes?>(null) }
    var pickerError by remember { mutableStateOf<String?>(null) }
    var targetLang by remember { mutableStateOf("Spanish") }
    var isRecordingLive by remember { mutableStateOf(false) }
    var micError by remember { mutableStateOf<String?>(null) }
    val languages = listOf("Original", "English", "German", "Spanish", "French", "Swedish", "Malay", "Arabic", "Hindi")

    val voiceTranslator = remember { LiveVoiceTranslator(context) }
    DisposableEffect(Unit) {
        onDispose { voiceTranslator.release() }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceTranslator.startRecording()
                .onSuccess {
                    isRecordingLive = true
                    micError = null
                }
                .onFailure { err ->
                    isRecordingLive = false
                    micError = err.localizedMessage
                }
        } else {
            isRecordingLive = false
            micError = "Microphone permission denied. Enable it in settings or pick an audio file below."
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                MediaPickerUtils.loadInlineBytes(context, uri, "audio/mpeg")
                    .onSuccess { audio ->
                        pickedAudio = audio
                        pickerError = null
                    }.onFailure { err ->
                        pickerError = err.localizedMessage
                    }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Push-to-Talk Spoken Mic Translator
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                .testTag("ai_live_voice_card")
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Mic, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Push-to-Talk Voice Translator", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    "Record a push-to-talk voice clip across 70+ languages and play natural spoken captions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        enabled = isRecordingLive || (translateState !is AiTaskState.Loading && translateState !is AiTaskState.Streaming),
                        onClick = {
                            if (isRecordingLive) {
                                isRecordingLive = false
                                scope.launch {
                                    voiceTranslator.stopRecordingAsM4a()
                                        .onSuccess { clip ->
                                            micError = null
                                            onTranscribeOrTranslate(
                                                "",
                                                LoadedDocumentBytes(
                                                    bytes = clip.bytes,
                                                    mimeType = clip.mimeType,
                                                    displayName = clip.fileName
                                                ),
                                                targetLang
                                            )
                                        }
                                        .onFailure { err -> micError = err.localizedMessage }
                                }
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    voiceTranslator.startRecording()
                                        .onSuccess {
                                            isRecordingLive = true
                                            micError = null
                                        }
                                        .onFailure { err -> micError = err.localizedMessage }
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        }
                    ) {
                        Icon(if (isRecordingLive) Icons.Filled.Stop else Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isRecordingLive) "Stop & Translate" else "Record Voice Clip")
                    }
                    if (translateState is AiTaskState.Success && translateState.data.isNotBlank()) {
                        OutlinedButton(onClick = { voiceTranslator.speakTranslation(translateState.data, targetLang) }) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Speak")
                        }
                    }
                }
                micError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall) }
            }
        }
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Audio Transcription & Translation", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    "Pick a voice memo/audio file to transcribe or paste a message to translate for local buyers & sellers.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(onClick = { audioPicker.launch(arrayOf("audio/*")) }) {
                    Icon(Icons.Filled.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(pickedAudio?.displayName ?: "Pick Audio File")
                }
                pickerError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    label = { Text("Message text or context") },
                    placeholder = { Text("e.g. Hola, sigue disponible la bicicleta para recoger hoy?") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Target language", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    languages.forEach { lang ->
                        FilterChip(
                            selected = targetLang == lang,
                            onClick = { targetLang = lang },
                            label = { Text(lang, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Button(
                    onClick = { onTranscribeOrTranslate(inputText, pickedAudio, targetLang) },
                    enabled = translateState !is AiTaskState.Loading && translateState !is AiTaskState.Streaming,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (pickedAudio != null) "Transcribe & Translate" else "Translate Message")
                }

                when (translateState) {
                    is AiTaskState.Loading -> CircularProgressIndicator(modifier = Modifier.size(22.dp))
                    is AiTaskState.Streaming -> Text(translateState.partialText, style = MaterialTheme.typography.bodyMedium)
                    is AiTaskState.Success -> {
                        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(12.dp)) {
                            Text(
                                text = translateState.data,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    is AiTaskState.Error -> Text(translateState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    is AiTaskState.Idle -> Unit
                }
            }
        }
    }
}

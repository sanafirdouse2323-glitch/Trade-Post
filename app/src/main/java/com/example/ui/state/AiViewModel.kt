package com.example.ui.state

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiListingAnalysis
import com.example.ai.AiSearchMatch
import com.example.ai.DeepResearchDepth
import com.example.ai.DeepResearchFocus
import com.example.ai.DeepResearchPlan
import com.example.ai.DeepResearchProgress
import com.example.ai.DeepResearchReport
import com.example.ai.GroundedAnswer
import com.example.ai.ItemValuationEstimate
import com.example.ai.ListingDescriptionDraft
import com.example.ai.ListingDescriptionTone
import com.example.ai.ListingSafetyCheckResult
import com.example.ai.MediaPickerUtils
import com.example.ai.PhotoQualityAnalyzer
import com.example.ai.SearchAgentMode
import com.example.ai.SearchAgentTurn
import com.example.ai.SnapSplitBatchResult
import com.example.ai.SortScoreDecisionResult
import com.example.ai.SortScoreMode
import com.example.ai.TradePostAiService
import com.example.model.AiPhotoAssistanceResult
import com.example.model.CategoryAttributeRegistry
import com.example.model.CategorySelection
import com.example.model.ChatFraudAnalysis
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.model.MarketplaceRegions
import com.example.model.ModerationTriageOutcome
import com.example.model.OnDevicePhotoReport
import com.example.model.VisualConditionAssessment
import com.example.util.ParsedSvgDocument
import com.example.util.SvgStudioUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "AiViewModel"
private const val CACHE_TTL_MS = 5 * 60 * 1000L
private const val MAX_CACHE_ENTRIES = 20

private data class TimedCacheEntry<T>(
    val value: T,
    val timestampMs: Long = System.currentTimeMillis()
) {
    fun isFresh(nowMs: Long = System.currentTimeMillis()): Boolean = (nowMs - timestampMs) < CACHE_TTL_MS
}

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Streaming(val partialText: String) : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

data class AiChatBubble(
    val id: String,
    val isUser: Boolean,
    val text: String
)

class AiViewModel : ViewModel() {

    private val aiService by lazy { TradePostAiService() }
    private val trustCache = object : LinkedHashMap<String, TimedCacheEntry<String>>(MAX_CACHE_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, TimedCacheEntry<String>>?) = size > MAX_CACHE_ENTRIES
    }
    private val valuationCache = object : LinkedHashMap<String, TimedCacheEntry<GroundedAnswer>>(MAX_CACHE_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, TimedCacheEntry<GroundedAnswer>>?) = size > MAX_CACHE_ENTRIES
    }

    private val _chatMessages = MutableStateFlow<List<AiChatBubble>>(emptyList())
    val chatMessages: StateFlow<List<AiChatBubble>> = _chatMessages.asStateFlow()

    private val _chatState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val chatState: StateFlow<AiTaskState<String>> = _chatState.asStateFlow()

    private val _smartMatchState = MutableStateFlow<AiTaskState<List<AiSearchMatch>>>(AiTaskState.Idle)
    val smartMatchState: StateFlow<AiTaskState<List<AiSearchMatch>>> = _smartMatchState.asStateFlow()

    private val _groundedState = MutableStateFlow<AiTaskState<GroundedAnswer>>(AiTaskState.Idle)
    val groundedState: StateFlow<AiTaskState<GroundedAnswer>> = _groundedState.asStateFlow()

    private val _valuationState = MutableStateFlow<AiTaskState<GroundedAnswer>>(AiTaskState.Idle)
    val valuationState: StateFlow<AiTaskState<GroundedAnswer>> = _valuationState.asStateFlow()

    private val _meetupAgentState = MutableStateFlow<AiTaskState<GroundedAnswer>>(AiTaskState.Idle)
    val meetupAgentState: StateFlow<AiTaskState<GroundedAnswer>> = _meetupAgentState.asStateFlow()

    private val _listingAnalysisState = MutableStateFlow<AiTaskState<AiListingAnalysis>>(AiTaskState.Idle)
    val listingAnalysisState: StateFlow<AiTaskState<AiListingAnalysis>> = _listingAnalysisState.asStateFlow()

    private val _visualConditionState = MutableStateFlow<AiTaskState<VisualConditionAssessment>>(AiTaskState.Idle)
    val visualConditionState: StateFlow<AiTaskState<VisualConditionAssessment>> = _visualConditionState.asStateFlow()

    private val _listingSafetyState = MutableStateFlow<AiTaskState<ListingSafetyCheckResult>>(AiTaskState.Idle)
    val listingSafetyState: StateFlow<AiTaskState<ListingSafetyCheckResult>> = _listingSafetyState.asStateFlow()

    private val _onDevicePhotoReportsState = MutableStateFlow<List<OnDevicePhotoReport>>(emptyList())
    val onDevicePhotoReportsState: StateFlow<List<OnDevicePhotoReport>> = _onDevicePhotoReportsState.asStateFlow()

    private val _photoAssistanceState = MutableStateFlow<AiTaskState<AiPhotoAssistanceResult>>(AiTaskState.Idle)
    val photoAssistanceState: StateFlow<AiTaskState<AiPhotoAssistanceResult>> = _photoAssistanceState.asStateFlow()

    private val _docAnalysisState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val docAnalysisState: StateFlow<AiTaskState<String>> = _docAnalysisState.asStateFlow()

    private val _translateState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val translateState: StateFlow<AiTaskState<String>> = _translateState.asStateFlow()

    private val _imageGenState = MutableStateFlow<AiTaskState<Bitmap>>(AiTaskState.Idle)
    val imageGenState: StateFlow<AiTaskState<Bitmap>> = _imageGenState.asStateFlow()

    private val _svgFlyerState = MutableStateFlow<AiTaskState<ParsedSvgDocument>>(
        AiTaskState.Success(
            SvgStudioUtils.parseSvg(
                SvgStudioUtils.defaultTemplateSvg(
                    title = "LocalTrust Featured Deal",
                    subtitle = "Safe Meetup Zone · Buyer Protection",
                    priceLabel = MarketplaceRegions.formatCurrencyAmount(120.0, MarketplaceRegions.defaultCountry().currencyCode),
                    locationLabel = MarketplaceRegions.defaultCountry().name
                )
            )
        )
    )
    val svgFlyerState: StateFlow<AiTaskState<ParsedSvgDocument>> = _svgFlyerState.asStateFlow()

    private val _sellerTrustState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val sellerTrustState: StateFlow<AiTaskState<String>> = _sellerTrustState.asStateFlow()

    private val _translatedMessages = MutableStateFlow<Map<String, String>>(emptyMap())
    val translatedMessages: StateFlow<Map<String, String>> = _translatedMessages.asStateFlow()

    private val _translatingMessageIds = MutableStateFlow<Set<String>>(emptySet())
    val translatingMessageIds: StateFlow<Set<String>> = _translatingMessageIds.asStateFlow()

    private val _chatFraudState = MutableStateFlow<AiTaskState<ChatFraudAnalysis>>(AiTaskState.Idle)
    val chatFraudState: StateFlow<AiTaskState<ChatFraudAnalysis>> = _chatFraudState.asStateFlow()

    private val _deepResearchState = MutableStateFlow<AiTaskState<DeepResearchReport>>(AiTaskState.Idle)
    val deepResearchState: StateFlow<AiTaskState<DeepResearchReport>> = _deepResearchState.asStateFlow()

    private val _deepResearchPlanState = MutableStateFlow<AiTaskState<DeepResearchPlan>>(AiTaskState.Idle)
    val deepResearchPlanState: StateFlow<AiTaskState<DeepResearchPlan>> = _deepResearchPlanState.asStateFlow()

    private val _deepResearchProgress = MutableStateFlow("")
    val deepResearchProgress: StateFlow<String> = _deepResearchProgress.asStateFlow()

    private val _deepResearchDetailedProgress = MutableStateFlow(DeepResearchProgress())
    val deepResearchDetailedProgress: StateFlow<DeepResearchProgress> = _deepResearchDetailedProgress.asStateFlow()

    private var deepResearchJob: Job? = null

    private val _searchAgentMessages = MutableStateFlow<List<SearchAgentTurn>>(emptyList())
    val searchAgentMessages: StateFlow<List<SearchAgentTurn>> = _searchAgentMessages.asStateFlow()

    private val _searchAgentState = MutableStateFlow<AiTaskState<GroundedAnswer>>(AiTaskState.Idle)
    val searchAgentState: StateFlow<AiTaskState<GroundedAnswer>> = _searchAgentState.asStateFlow()

    private val _sortScoreDecideState = MutableStateFlow<AiTaskState<SortScoreDecisionResult>>(AiTaskState.Idle)
    val sortScoreDecideState: StateFlow<AiTaskState<SortScoreDecisionResult>> = _sortScoreDecideState.asStateFlow()

    private val _itemValuationState = MutableStateFlow<AiTaskState<ItemValuationEstimate>>(AiTaskState.Idle)
    val itemValuationState: StateFlow<AiTaskState<ItemValuationEstimate>> = _itemValuationState.asStateFlow()

    private val _listingDescriptionState = MutableStateFlow<AiTaskState<ListingDescriptionDraft>>(AiTaskState.Idle)
    val listingDescriptionState: StateFlow<AiTaskState<ListingDescriptionDraft>> = _listingDescriptionState.asStateFlow()

    private val _snapSplitState = MutableStateFlow<AiTaskState<SnapSplitBatchResult>>(AiTaskState.Idle)
    val snapSplitState: StateFlow<AiTaskState<SnapSplitBatchResult>> = _snapSplitState.asStateFlow()

    fun sendChatMessage(userMessage: String, activeListings: List<Listing>) {
        val trimmed = userMessage.trim()
        if (trimmed.isEmpty()) return
        if (_chatState.value is AiTaskState.Loading || _chatState.value is AiTaskState.Streaming) return
        if (!TradePostAiService.isFirebaseAiConfigured()) {
            _chatState.value = AiTaskState.Error(aiUnavailableMessage)
            return
        }

        val priorHistory = _chatMessages.value.map { it.isUser to it.text }
        _chatMessages.update {
            it + AiChatBubble(id = "u_${System.nanoTime()}", isUser = true, text = trimmed)
        }
        val snapshot = activeListings.take(15).joinToString("\n") { item ->
            "${item.title} (${item.categoryEnum.shortLabel}, ${item.formattedPrice}, ${item.locationName}, safeZone=${item.safeZoneName.ifBlank { "Public meetup" }})"
        }

        viewModelScope.launch {
            _chatState.value = AiTaskState.Loading
            try {
                val reply = aiService.streamChatReply(
                    historyTurns = priorHistory,
                    userMessage = trimmed,
                    marketplaceSnapshot = snapshot,
                    onStreamingText = { partial ->
                        _chatState.value = AiTaskState.Streaming(partial)
                    }
                )
                _chatMessages.update {
                    it + AiChatBubble(id = "m_${System.nanoTime()}", isUser = false, text = reply)
                }
                _chatState.value = AiTaskState.Success(reply)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out after fallback", e)
                _chatState.value = AiTaskState.Error("Gemini chat timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat failed", e)
                _chatState.value = AiTaskState.Error(e.localizedMessage ?: "Chat request failed.")
            }
        }
    }

    fun clearChat() {
        _chatMessages.value = emptyList()
        _chatState.value = AiTaskState.Idle
    }

    fun runSmartMatch(query: String, listings: List<Listing>) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _smartMatchState.value = AiTaskState.Error("Enter what you are looking for first.")
            return
        }
        if (_smartMatchState.value is AiTaskState.Loading) return
        viewModelScope.launch {
            _smartMatchState.value = AiTaskState.Loading
            try {
                val matches = aiService.smartSearchAndMatch(trimmed, listings)
                _smartMatchState.value = AiTaskState.Success(matches)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Smart match timed out", e)
                _smartMatchState.value = AiTaskState.Error("Smart matching timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Smart match failed", e)
                _smartMatchState.value = AiTaskState.Error(e.localizedMessage ?: "Smart match failed.")
            }
        }
    }

    fun clearSmartMatch() {
        _smartMatchState.value = AiTaskState.Idle
    }

    fun runGroundedSearchOrMaps(
        query: String,
        useMapsGrounding: Boolean,
        latitude: Double?,
        longitude: Double?
    ) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _groundedState.value = AiTaskState.Error("Enter a question or place query first.")
            return
        }
        if (_groundedState.value is AiTaskState.Loading) return
        viewModelScope.launch {
            _groundedState.value = AiTaskState.Loading
            try {
                val result = aiService.researchWithGrounding(
                    query = trimmed,
                    useMapsGrounding = useMapsGrounding,
                    latitude = latitude,
                    longitude = longitude
                )
                _groundedState.value = AiTaskState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Grounded query timed out", e)
                _groundedState.value = AiTaskState.Error("Grounded search timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Grounded query failed", e)
                _groundedState.value = AiTaskState.Error(e.localizedMessage ?: "Grounded query failed.")
            }
        }
    }

    fun runDeepValuationResearch(
        itemQuery: String,
        countryName: String,
        currencyCode: String,
        currencySymbol: String
    ) {
        val trimmed = itemQuery.trim()
        if (trimmed.isEmpty()) {
            _valuationState.value = AiTaskState.Error("Enter an item name or model to research.")
            return
        }
        val cacheKey = "${trimmed.lowercase()}|${countryName.lowercase()}|${currencyCode.uppercase()}"
        synchronized(valuationCache) {
            val cached = valuationCache[cacheKey]
            if (cached != null && cached.isFresh()) {
                _valuationState.value = AiTaskState.Success(cached.value)
                return
            }
        }
        if (_valuationState.value is AiTaskState.Loading) return
        viewModelScope.launch {
            _valuationState.value = AiTaskState.Loading
            try {
                val report = aiService.runDeepValuationResearch(
                    itemQuery = trimmed,
                    countryName = countryName,
                    currencyCode = currencyCode,
                    currencySymbol = currencySymbol
                )
                synchronized(valuationCache) {
                    valuationCache[cacheKey] = TimedCacheEntry(report)
                }
                _valuationState.value = AiTaskState.Success(report)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Valuation research timed out", e)
                _valuationState.value = AiTaskState.Error("Market research timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Valuation research failed", e)
                _valuationState.value = AiTaskState.Error(e.localizedMessage ?: "Valuation research failed.")
            }
        }
    }

    fun findSafeMeetupAndRoute(
        locationLabel: String,
        categoryName: String,
        latitude: Double?,
        longitude: Double?
    ) {
        val trimmed = locationLabel.trim()
        if (trimmed.isEmpty()) {
            _meetupAgentState.value = AiTaskState.Error("Enter a city or neighborhood first.")
            return
        }
        if (_meetupAgentState.value is AiTaskState.Loading) return
        viewModelScope.launch {
            _meetupAgentState.value = AiTaskState.Loading
            try {
                val result = aiService.findSafeMeetupAndRoute(trimmed, categoryName, latitude, longitude)
                _meetupAgentState.value = AiTaskState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Meetup agent timed out", e)
                _meetupAgentState.value = AiTaskState.Error("Meetup route search timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Meetup agent failed", e)
                _meetupAgentState.value = AiTaskState.Error(e.localizedMessage ?: "Could not find safe meetup spots.")
            }
        }
    }

    private val aiUnavailableMessage =
        "Firebase AI Logic is not configured in this build. On-device photo, comparable price-band, and safety checks remain active."

    fun analyzeForListingForm(
        title: String,
        description: String,
        category: ListingCategory,
        priceText: String,
        currencyCode: String = MarketplaceRegions.defaultCountry().currencyCode,
        currencySymbol: String = MarketplaceRegions.defaultCountry().currencySymbol,
        countryName: String = MarketplaceRegions.defaultCountry().name,
        photoBitmap: Bitmap? = null,
        docBytes: ByteArray? = null,
        docMimeType: String? = null,
        categorySelection: CategorySelection = CategorySelection(),
        countryCode: String = ""
    ) {
        if (!TradePostAiService.isFirebaseAiConfigured()) {
            _listingAnalysisState.value = AiTaskState.Error(aiUnavailableMessage)
            return
        }
        if (_listingAnalysisState.value is AiTaskState.Loading) return
        viewModelScope.launch {
            _listingAnalysisState.value = AiTaskState.Loading
            try {
                val analysis = aiService.scoreAndAnalyzeListing(
                    title = title,
                    description = description,
                    category = category,
                    priceText = priceText,
                    currencyCode = currencyCode,
                    currencySymbol = currencySymbol,
                    countryName = countryName,
                    photoBitmap = photoBitmap,
                    docBytes = docBytes,
                    docMimeType = docMimeType,
                    categorySelection = categorySelection,
                    countryCode = countryCode
                )
                _listingAnalysisState.value = AiTaskState.Success(analysis)
                if (photoBitmap != null &&
                    analysis.detectedCondition.isNotBlank() &&
                    CategoryAttributeRegistry.supportsProductCondition(analysis.suggestedCategory, categorySelection)
                ) {
                    _visualConditionState.value = AiTaskState.Success(
                        VisualConditionAssessment(
                            detectedCondition = analysis.detectedCondition,
                            looksBrandNew = analysis.looksBrandNew ?: (analysis.detectedCondition == "New"),
                            confidence = "HIGH",
                            evidence = analysis.visualConditionEvidence.ifBlank {
                                "Visual AI assessed photo condition as ${analysis.detectedCondition}."
                            }
                        )
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Listing analysis timed out", e)
                _listingAnalysisState.value = AiTaskState.Error("Listing analysis timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Listing analysis failed", e)
                _listingAnalysisState.value = AiTaskState.Error(e.localizedMessage ?: "Listing analysis failed.")
            }
        }
    }

    fun analyzeCoverPhotoForListingForm(
        photoRef: String,
        title: String,
        description: String,
        category: ListingCategory,
        priceText: String,
        currencyCode: String = MarketplaceRegions.defaultCountry().currencyCode,
        currencySymbol: String = MarketplaceRegions.defaultCountry().currencySymbol,
        countryName: String = MarketplaceRegions.defaultCountry().name,
        categorySelection: CategorySelection = CategorySelection(),
        countryCode: String = ""
    ) {
        if (!TradePostAiService.isFirebaseAiConfigured()) {
            _listingAnalysisState.value = AiTaskState.Error(aiUnavailableMessage)
            return
        }
        if (_listingAnalysisState.value is AiTaskState.Loading) return
        viewModelScope.launch {
            _listingAnalysisState.value = AiTaskState.Loading
            var decoded: Bitmap? = null
            try {
                decoded = withContext(Dispatchers.IO) {
                    MediaPickerUtils.decodeBitmapFromDataUri(photoRef)
                }
                if (decoded == null) {
                    _listingAnalysisState.value = AiTaskState.Error("Unable to decode selected cover photo for AI analysis.")
                    return@launch
                }
                val analysis = aiService.scoreAndAnalyzeListing(
                    title = title,
                    description = description,
                    category = category,
                    priceText = priceText,
                    currencyCode = currencyCode,
                    currencySymbol = currencySymbol,
                    countryName = countryName,
                    photoBitmap = decoded,
                    categorySelection = categorySelection,
                    countryCode = countryCode
                )
                _listingAnalysisState.value = AiTaskState.Success(analysis)
                if (analysis.detectedCondition.isNotBlank() &&
                    CategoryAttributeRegistry.supportsProductCondition(analysis.suggestedCategory, categorySelection)
                ) {
                    _visualConditionState.value = AiTaskState.Success(
                        VisualConditionAssessment(
                            detectedCondition = analysis.detectedCondition,
                            looksBrandNew = analysis.looksBrandNew ?: (analysis.detectedCondition == "New"),
                            confidence = "HIGH",
                            evidence = analysis.visualConditionEvidence.ifBlank {
                                "Visual AI assessed photo condition as ${analysis.detectedCondition}."
                            }
                        )
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Listing analysis timed out", e)
                _listingAnalysisState.value = AiTaskState.Error("Listing analysis timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Listing analysis failed", e)
                _listingAnalysisState.value = AiTaskState.Error(e.localizedMessage ?: "Listing analysis failed.")
            } finally {
                decoded?.let { if (!it.isRecycled) it.recycle() }
            }
        }
    }

    fun clearListingAnalysis() {
        _listingAnalysisState.value = AiTaskState.Idle
    }

    fun inspectPhotoCondition(
        photoBitmaps: List<Bitmap>,
        photoKey: String,
        selectedCondition: String = "",
        title: String = "",
        description: String = "",
        sellerOverrideNote: String = ""
    ) {
        if (photoBitmaps.isEmpty()) {
            _visualConditionState.value = AiTaskState.Error("Add at least one photo first so Visual AI can inspect condition.")
            return
        }
        if (!TradePostAiService.isFirebaseAiConfigured()) {
            _visualConditionState.value = AiTaskState.Error(aiUnavailableMessage)
            return
        }
        if (_visualConditionState.value is AiTaskState.Loading) return
        viewModelScope.launch {
            _visualConditionState.value = AiTaskState.Loading
            try {
                val assessment = aiService.inspectPhotoConditionAndWording(
                    photoBitmaps = photoBitmaps,
                    photoKey = photoKey,
                    selectedCondition = selectedCondition,
                    title = title,
                    description = description,
                    sellerOverrideNote = sellerOverrideNote
                )
                _visualConditionState.value = AiTaskState.Success(assessment)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Visual condition check timed out", e)
                _visualConditionState.value = AiTaskState.Error("Visual condition check timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Visual condition check failed", e)
                _visualConditionState.value = AiTaskState.Error(e.localizedMessage ?: "Visual condition check failed.")
            }
        }
    }

    fun inspectPhotoConditionFromRefs(
        photoRefs: List<String>,
        photoKey: String,
        selectedCondition: String = "",
        title: String = "",
        description: String = "",
        sellerOverrideNote: String = ""
    ) {
        if (photoRefs.isEmpty()) {
            _visualConditionState.value = AiTaskState.Error("Add at least one photo first so Visual AI can inspect condition.")
            return
        }
        if (!TradePostAiService.isFirebaseAiConfigured()) {
            _visualConditionState.value = AiTaskState.Error(aiUnavailableMessage)
            return
        }
        if (_visualConditionState.value is AiTaskState.Loading) return
        viewModelScope.launch {
            _visualConditionState.value = AiTaskState.Loading
            val bitmaps = mutableListOf<Bitmap>()
            try {
                withContext(Dispatchers.IO) {
                    photoRefs.take(3).forEach { ref ->
                        MediaPickerUtils.decodeBitmapFromDataUri(ref)?.let { bitmaps += it }
                    }
                }
                if (bitmaps.isEmpty()) {
                    _visualConditionState.value = AiTaskState.Error("Unable to decode uploaded photo for visual inspection.")
                    return@launch
                }
                val assessment = aiService.inspectPhotoConditionAndWording(
                    photoBitmaps = bitmaps,
                    photoKey = photoKey,
                    selectedCondition = selectedCondition,
                    title = title,
                    description = description,
                    sellerOverrideNote = sellerOverrideNote
                )
                _visualConditionState.value = AiTaskState.Success(assessment)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Visual condition check timed out", e)
                _visualConditionState.value = AiTaskState.Error("Visual condition check timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Visual condition check failed", e)
                _visualConditionState.value = AiTaskState.Error(e.localizedMessage ?: "Visual condition check failed.")
            } finally {
                bitmaps.forEach { if (!it.isRecycled) it.recycle() }
            }
        }
    }

    fun clearVisualCondition() {
        _visualConditionState.value = AiTaskState.Idle
    }

    fun runDuplicateAndSafetyCheck(
        title: String,
        description: String,
        category: ListingCategory,
        price: Double,
        currencyCode: String,
        existingListings: List<Listing>,
        editingListingId: String? = null,
        selectedCondition: String = "",
        photoBitmap: Bitmap? = null,
        sellerOverrideNote: String = ""
    ) {
        if (title.trim().length < 3) {
            _listingSafetyState.value = AiTaskState.Error("Add a title first before checking for duplicates.")
            return
        }
        if (!TradePostAiService.isFirebaseAiConfigured()) {
            val offline = TradePostAiService.evaluatePublishModerationOffline(
                title = title,
                description = description,
                price = price,
                existingListings = existingListings,
                editingListingId = editingListingId,
                photoReports = _onDevicePhotoReportsState.value
            )
            _listingSafetyState.value = AiTaskState.Success(
                ListingSafetyCheckResult(
                    riskLevel = offline.riskLevel.name,
                    isDuplicateLikely = offline.reasons.any { it.contains("existing listing", ignoreCase = true) },
                    duplicateMatches = emptyList(),
                    riskReasons = offline.reasons,
                    recommendation = offline.summary
                )
            )
            return
        }
        if (_listingSafetyState.value is AiTaskState.Loading) return
        viewModelScope.launch {
            _listingSafetyState.value = AiTaskState.Loading
            try {
                val result = aiService.checkDuplicateAndSafetyRisk(
                    title = title,
                    description = description,
                    category = category,
                    price = price,
                    currencyCode = currencyCode,
                    existingListings = existingListings,
                    editingListingId = editingListingId,
                    selectedCondition = selectedCondition,
                    photoBitmap = photoBitmap,
                    sellerOverrideNote = sellerOverrideNote
                )
                _listingSafetyState.value = AiTaskState.Success(result)
                if (photoBitmap != null && result.visualDetectedCondition.isNotBlank()) {
                    _visualConditionState.value = AiTaskState.Success(
                        VisualConditionAssessment(
                            detectedCondition = result.visualDetectedCondition,
                            looksBrandNew = result.visualDetectedCondition == "New" && !result.visualConditionMismatch,
                            confidence = "HIGH",
                            evidence = result.visualEvidence.ifBlank {
                                "Visual AI assessed cover photo as ${result.visualDetectedCondition}."
                            }
                        )
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Listing safety check timed out", e)
                _listingSafetyState.value = AiTaskState.Error("Safety check timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Listing safety check failed", e)
                _listingSafetyState.value = AiTaskState.Error(e.localizedMessage ?: "Safety check failed.")
            }
        }
    }

    fun runDuplicateAndSafetyCheckFromRef(
        photoRef: String?,
        title: String,
        description: String,
        category: ListingCategory,
        price: Double,
        currencyCode: String,
        existingListings: List<Listing>,
        editingListingId: String? = null,
        selectedCondition: String = "",
        sellerOverrideNote: String = ""
    ) {
        if (title.trim().length < 3) {
            _listingSafetyState.value = AiTaskState.Error("Add a title first before checking for duplicates.")
            return
        }
        if (!TradePostAiService.isFirebaseAiConfigured()) {
            runDuplicateAndSafetyCheck(
                title = title,
                description = description,
                category = category,
                price = price,
                currencyCode = currencyCode,
                existingListings = existingListings,
                editingListingId = editingListingId,
                selectedCondition = selectedCondition,
                photoBitmap = null,
                sellerOverrideNote = sellerOverrideNote
            )
            return
        }
        if (_listingSafetyState.value is AiTaskState.Loading) return
        viewModelScope.launch {
            _listingSafetyState.value = AiTaskState.Loading
            var decoded: Bitmap? = null
            try {
                decoded = if (!photoRef.isNullOrBlank()) {
                    withContext(Dispatchers.IO) { MediaPickerUtils.decodeBitmapFromDataUri(photoRef) }
                } else null
                val result = aiService.checkDuplicateAndSafetyRisk(
                    title = title,
                    description = description,
                    category = category,
                    price = price,
                    currencyCode = currencyCode,
                    existingListings = existingListings,
                    editingListingId = editingListingId,
                    selectedCondition = selectedCondition,
                    photoBitmap = decoded,
                    sellerOverrideNote = sellerOverrideNote
                )
                _listingSafetyState.value = AiTaskState.Success(result)
                if (decoded != null && result.visualDetectedCondition.isNotBlank()) {
                    _visualConditionState.value = AiTaskState.Success(
                        VisualConditionAssessment(
                            detectedCondition = result.visualDetectedCondition,
                            looksBrandNew = result.visualDetectedCondition == "New" && !result.visualConditionMismatch,
                            confidence = "HIGH",
                            evidence = result.visualEvidence.ifBlank {
                                "Visual AI assessed cover photo as ${result.visualDetectedCondition}."
                            }
                        )
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Listing safety check timed out", e)
                _listingSafetyState.value = AiTaskState.Error("Safety check timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Listing safety check failed", e)
                _listingSafetyState.value = AiTaskState.Error(e.localizedMessage ?: "Safety check failed.")
            } finally {
                decoded?.let { if (!it.isRecycled) it.recycle() }
            }
        }
    }

    fun clearListingSafetyCheck() {
        _listingSafetyState.value = AiTaskState.Idle
    }

    fun runOnDevicePhotoChecks(
        photoRefs: List<String>,
        existingListingPhotoRefs: List<String> = emptyList()
    ) {
        if (photoRefs.isEmpty()) {
            _onDevicePhotoReportsState.value = emptyList()
            _photoAssistanceState.value = AiTaskState.Idle
            return
        }
        viewModelScope.launch {
            val reports = PhotoQualityAnalyzer.analyzeListingPhotos(
                photoRefs = photoRefs,
                existingListingPhotoRefs = existingListingPhotoRefs
            )
            _onDevicePhotoReportsState.value = reports
        }
    }

    fun analyzeListingPhotosWithAi(
        photoRefs: List<String>,
        existingListingPhotoRefs: List<String>,
        category: ListingCategory,
        title: String
    ) {
        if (photoRefs.isEmpty()) {
            _photoAssistanceState.value = AiTaskState.Error("Add at least one photo first.")
            return
        }
        if (_photoAssistanceState.value is AiTaskState.Loading) return
        viewModelScope.launch {
            _photoAssistanceState.value = AiTaskState.Loading
            val reports = PhotoQualityAnalyzer.analyzeListingPhotos(
                photoRefs = photoRefs,
                existingListingPhotoRefs = existingListingPhotoRefs
            )
            _onDevicePhotoReportsState.value = reports
            if (!TradePostAiService.isFirebaseAiConfigured()) {
                _photoAssistanceState.value = AiTaskState.Error(aiUnavailableMessage)
                return@launch
            }
            val bitmaps = mutableListOf<Bitmap>()
            try {
                withContext(Dispatchers.IO) {
                    photoRefs.take(5).forEach { ref ->
                        MediaPickerUtils.decodeBitmapFromDataUri(ref)?.let { bitmaps += it }
                    }
                }
                if (bitmaps.isEmpty()) {
                    _photoAssistanceState.value = AiTaskState.Error("On-device checks finished, but no photos could be decoded for AI review.")
                    return@launch
                }
                val result = aiService.assistListingPhotos(
                    photoBitmaps = bitmaps,
                    category = category,
                    title = title
                )
                _photoAssistanceState.value = AiTaskState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Photo assistance timed out", e)
                _photoAssistanceState.value = AiTaskState.Error("Photo review timed out. On-device checks are shown above.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Photo assistance failed", e)
                _photoAssistanceState.value = AiTaskState.Error(e.localizedMessage ?: "AI photo review failed.")
            } finally {
                bitmaps.forEach { bmp ->
                    if (!bmp.isRecycled) bmp.recycle()
                }
            }
        }
    }

    fun clearPhotoAssistance() {
        _photoAssistanceState.value = AiTaskState.Idle
    }

    suspend fun evaluatePublishModeration(
        title: String,
        description: String,
        category: ListingCategory,
        price: Double,
        currencyCode: String,
        existingListings: List<Listing>,
        editingListingId: String? = null,
        selectedCondition: String = "",
        photoBitmap: Bitmap? = null,
        sellerOverrideNote: String = "",
        unconfirmedVisualMismatch: Boolean = false,
        recentListingsLast24hCount: Int = 0,
        comparableMedianPrice: Double? = null
    ): ModerationTriageOutcome {
        return aiService.evaluatePublishModerationWithAi(
            title = title,
            description = description,
            category = category,
            price = price,
            currencyCode = currencyCode,
            existingListings = existingListings,
            editingListingId = editingListingId,
            selectedCondition = selectedCondition,
            photoBitmap = photoBitmap,
            photoReports = _onDevicePhotoReportsState.value,
            sellerOverrideNote = sellerOverrideNote,
            unconfirmedVisualMismatch = unconfirmedVisualMismatch,
            recentListingsLast24hCount = recentListingsLast24hCount,
            comparableMedianPrice = comparableMedianPrice
        )
    }

    suspend fun evaluatePublishModerationFromRef(
        photoRef: String?,
        title: String,
        description: String,
        category: ListingCategory,
        price: Double,
        currencyCode: String,
        existingListings: List<Listing>,
        editingListingId: String? = null,
        selectedCondition: String = "",
        sellerOverrideNote: String = "",
        unconfirmedVisualMismatch: Boolean = false,
        recentListingsLast24hCount: Int = 0,
        comparableMedianPrice: Double? = null
    ): ModerationTriageOutcome {
        var decoded: Bitmap? = null
        return try {
            decoded = if (!photoRef.isNullOrBlank()) {
                withContext(Dispatchers.IO) { MediaPickerUtils.decodeBitmapFromDataUri(photoRef) }
            } else null
            evaluatePublishModeration(
                title = title,
                description = description,
                category = category,
                price = price,
                currencyCode = currencyCode,
                existingListings = existingListings,
                editingListingId = editingListingId,
                selectedCondition = selectedCondition,
                photoBitmap = decoded,
                sellerOverrideNote = sellerOverrideNote,
                unconfirmedVisualMismatch = unconfirmedVisualMismatch,
                recentListingsLast24hCount = recentListingsLast24hCount,
                comparableMedianPrice = comparableMedianPrice
            )
        } finally {
            decoded?.let { if (!it.isRecycled) it.recycle() }
        }
    }

    fun analyzeDocumentOrPhoto(
        prompt: String,
        photoBitmap: Bitmap?,
        docBytes: ByteArray?,
        docMimeType: String?
    ) {
        if (photoBitmap == null && docBytes == null && prompt.isBlank()) {
            _docAnalysisState.value = AiTaskState.Error("Attach a PDF/document or photo, or enter a question.")
            return
        }
        if (_docAnalysisState.value is AiTaskState.Loading || _docAnalysisState.value is AiTaskState.Streaming) return
        viewModelScope.launch {
            _docAnalysisState.value = AiTaskState.Loading
            try {
                val result = aiService.analyzeDocumentOrPhoto(
                    prompt = prompt,
                    photoBitmap = photoBitmap,
                    docBytes = docBytes,
                    docMimeType = docMimeType,
                    onStreamingText = { partial ->
                        _docAnalysisState.value = AiTaskState.Streaming(partial)
                    }
                )
                _docAnalysisState.value = AiTaskState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Document analysis timed out", e)
                _docAnalysisState.value = AiTaskState.Error("Document analysis timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Document analysis failed", e)
                _docAnalysisState.value = AiTaskState.Error(e.localizedMessage ?: "Document analysis failed.")
            }
        }
    }

    fun transcribeOrTranslate(
        inputText: String,
        audioBytes: ByteArray?,
        audioMimeType: String?,
        targetLanguage: String
    ) {
        if (audioBytes == null && inputText.isBlank()) {
            _translateState.value = AiTaskState.Error("Enter text or record/select audio first.")
            return
        }
        if (_translateState.value is AiTaskState.Loading || _translateState.value is AiTaskState.Streaming) return
        viewModelScope.launch {
            _translateState.value = AiTaskState.Loading
            try {
                val result = aiService.transcribeOrTranslate(
                    inputText = inputText,
                    audioBytes = audioBytes,
                    audioMimeType = audioMimeType,
                    targetLanguage = targetLanguage,
                    onStreamingText = { partial ->
                        _translateState.value = AiTaskState.Streaming(partial)
                    }
                )
                _translateState.value = AiTaskState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Transcribe/translate timed out", e)
                _translateState.value = AiTaskState.Error("Request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Transcribe/translate failed", e)
                _translateState.value = AiTaskState.Error(e.localizedMessage ?: "Transcription or translation failed.")
            }
        }
    }

    fun clearTranslateState() {
        _translateState.value = AiTaskState.Idle
    }

    fun generateOrEditImage(promptText: String, referenceBitmap: Bitmap? = null) {
        val trimmed = promptText.trim()
        if (trimmed.isEmpty()) {
            _imageGenState.value = AiTaskState.Error("Enter an image prompt or edit instruction.")
            return
        }
        if (_imageGenState.value is AiTaskState.Loading) return
        viewModelScope.launch {
            _imageGenState.value = AiTaskState.Loading
            try {
                val bmp = aiService.generateOrEditListingImage(trimmed, referenceBitmap)
                _imageGenState.value = AiTaskState.Success(bmp)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Image generation timed out", e)
                _imageGenState.value = AiTaskState.Error("Image generation timed out after 60 seconds.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed", e)
                _imageGenState.value = AiTaskState.Error(e.localizedMessage ?: "Image generation failed.")
            }
        }
    }

    fun clearGeneratedImage() {
        _imageGenState.value = AiTaskState.Idle
    }

    fun generateEditableSvgFlyer(
        headline: String,
        subtitle: String,
        priceLabel: String,
        locationLabel: String,
        themeStyle: String
    ) {
        if (_svgFlyerState.value is AiTaskState.Loading) return
        viewModelScope.launch {
            _svgFlyerState.value = AiTaskState.Loading
            try {
                val parsed = aiService.generateEditableSvgFlyer(
                    headline = headline,
                    subtitle = subtitle,
                    priceLabel = priceLabel,
                    locationLabel = locationLabel,
                    themeStyle = themeStyle
                )
                _svgFlyerState.value = AiTaskState.Success(parsed)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "SVG flyer generation timed out", e)
                _svgFlyerState.value = AiTaskState.Error("SVG flyer generation timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "SVG flyer generation failed", e)
                _svgFlyerState.value = AiTaskState.Error(e.localizedMessage ?: "SVG generation failed.")
            }
        }
    }

    fun updateSvgLayer(
        layerId: String,
        newText: String? = null,
        newFillHex: String? = null
    ) {
        val current = (_svgFlyerState.value as? AiTaskState.Success)?.data ?: return
        val updatedLayers = current.layers.map { layer ->
            if (layer.id == layerId) {
                layer.copy(
                    textContent = newText ?: layer.textContent,
                    fillHex = newFillHex ?: layer.fillHex
                )
            } else {
                layer
            }
        }
        _svgFlyerState.value = AiTaskState.Success(current.copy(layers = updatedLayers))
    }

    fun summarizeSellerTrust(
        sellerName: String,
        accountTypeLabel: String,
        verified: Boolean,
        positiveCount: Int,
        negativeCount: Int,
        reviewComments: List<String>
    ) {
        val cacheKey = "$sellerName|$accountTypeLabel|$verified|$positiveCount|$negativeCount|${reviewComments.take(10).hashCode()}"
        synchronized(trustCache) {
            val cached = trustCache[cacheKey]
            if (cached != null && cached.isFresh()) {
                _sellerTrustState.value = AiTaskState.Success(cached.value)
                return
            }
        }
        if (!TradePostAiService.isFirebaseAiConfigured()) {
            _sellerTrustState.value = AiTaskState.Error(aiUnavailableMessage)
            return
        }
        if (_sellerTrustState.value is AiTaskState.Loading) return
        viewModelScope.launch {
            _sellerTrustState.value = AiTaskState.Loading
            try {
                val summary = aiService.summarizeSellerTrust(
                    sellerName = sellerName,
                    accountTypeLabel = accountTypeLabel,
                    verified = verified,
                    positiveCount = positiveCount,
                    negativeCount = negativeCount,
                    reviewComments = reviewComments
                )
                synchronized(trustCache) {
                    trustCache[cacheKey] = TimedCacheEntry(summary)
                }
                _sellerTrustState.value = AiTaskState.Success(summary)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Seller trust summary timed out", e)
                _sellerTrustState.value = AiTaskState.Error("Summary timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Seller trust summary failed", e)
                _sellerTrustState.value = AiTaskState.Error(e.localizedMessage ?: "Unable to summarize reviews.")
            }
        }
    }

    fun clearSellerTrustSummary() {
        _sellerTrustState.value = AiTaskState.Idle
    }

    fun translateMessageBubble(
        messageId: String,
        text: String,
        targetLanguage: String
    ) {
        if (!TradePostAiService.isFirebaseAiConfigured()) return
        val key = "$messageId|$targetLanguage"
        if (_translatedMessages.value.containsKey(key) || messageId in _translatingMessageIds.value) return
        viewModelScope.launch {
            _translatingMessageIds.update { it + messageId }
            try {
                val translated = aiService.translateSingleMessage(text, targetLanguage)
                _translatedMessages.update { it + (key to translated) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Inline message translation failed", e)
            } finally {
                _translatingMessageIds.update { it - messageId }
            }
        }
    }

    fun analyzeChatMessageFraud(
        conversationTitle: String,
        recentMessages: List<String>,
        targetMessage: String
    ) {
        if (targetMessage.isBlank()) return
        viewModelScope.launch {
            _chatFraudState.value = AiTaskState.Loading
            try {
                val analysis = aiService.analyzeChatFraud(
                    conversationTitle = conversationTitle,
                    recentMessages = recentMessages,
                    targetMessage = targetMessage
                )
                _chatFraudState.value = AiTaskState.Success(analysis)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Chat fraud analysis failed; falling back offline", e)
                _chatFraudState.value = AiTaskState.Success(
                    TradePostAiService.analyzeChatFraudOffline(targetMessage, recentMessages)
                )
            }
        }
    }

    fun clearChatFraudAnalysis() {
        _chatFraudState.value = AiTaskState.Idle
    }

    fun planDeepResearch(
        question: String,
        focus: DeepResearchFocus = DeepResearchFocus.GENERAL,
        depth: DeepResearchDepth = DeepResearchDepth.STANDARD
    ) {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) {
            _deepResearchPlanState.value = AiTaskState.Error("Enter a research question before generating a plan.")
            return
        }
        if (!TradePostAiService.isFirebaseAiConfigured()) {
            _deepResearchPlanState.value = AiTaskState.Error(aiUnavailableMessage)
            return
        }
        if (_deepResearchPlanState.value is AiTaskState.Loading || _deepResearchState.value is AiTaskState.Loading) return
        deepResearchJob?.cancel()
        deepResearchJob = viewModelScope.launch {
            _deepResearchPlanState.value = AiTaskState.Loading
            try {
                val plan = aiService.planDeepResearch(question = trimmed, focus = focus, depth = depth)
                _deepResearchPlanState.value = AiTaskState.Success(plan)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Deep research planning timed out", e)
                _deepResearchPlanState.value = AiTaskState.Error("Research planning timed out. Please try again.")
            } catch (e: CancellationException) {
                _deepResearchPlanState.value = AiTaskState.Idle
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Deep research planning failed", e)
                _deepResearchPlanState.value = AiTaskState.Error(e.localizedMessage ?: "Failed to build research plan.")
            }
        }
    }

    fun updateResearchPlanAngles(angles: List<String>) {
        val current = (_deepResearchPlanState.value as? AiTaskState.Success)?.data ?: return
        val cleaned = angles.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(current.depth.maxAngles)
        if (cleaned.isEmpty()) return
        _deepResearchPlanState.value = AiTaskState.Success(current.copy(subQuestions = cleaned))
    }

    fun clearResearchPlan() {
        if (_deepResearchPlanState.value is AiTaskState.Loading) {
            deepResearchJob?.cancel()
        }
        _deepResearchPlanState.value = AiTaskState.Idle
    }

    fun runAutonomousDeepResearch(
        question: String,
        focus: DeepResearchFocus = DeepResearchFocus.GENERAL,
        depth: DeepResearchDepth = DeepResearchDepth.STANDARD,
        approvedSubQuestions: List<String>? = null
    ) {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) {
            _deepResearchState.value = AiTaskState.Error("Enter a complex question or topic to investigate.")
            return
        }
        if (!TradePostAiService.isFirebaseAiConfigured()) {
            _deepResearchState.value = AiTaskState.Error(aiUnavailableMessage)
            return
        }
        if (_deepResearchState.value is AiTaskState.Loading) return
        deepResearchJob?.cancel()
        deepResearchJob = viewModelScope.launch {
            val initialMessage = "Starting ${depth.label.lowercase()} investigation..."
            val initialTotal = if (depth.enableGapFillPass) 5 else 3
            _deepResearchProgress.value = initialMessage
            _deepResearchDetailedProgress.value = DeepResearchProgress(
                completedSteps = 0,
                totalSteps = initialTotal,
                statusMessage = initialMessage
            )
            _deepResearchState.value = AiTaskState.Loading
            try {
                val report = aiService.runAutonomousDeepResearch(
                    question = trimmed,
                    focus = focus,
                    depth = depth,
                    approvedSubQuestions = approvedSubQuestions,
                    onProgress = { step ->
                        _deepResearchProgress.value = step
                    },
                    onDetailedProgress = { detailed ->
                        _deepResearchDetailedProgress.value = detailed
                    }
                )
                _deepResearchProgress.value = ""
                _deepResearchDetailedProgress.value = DeepResearchProgress()
                _deepResearchPlanState.value = AiTaskState.Idle
                _deepResearchState.value = AiTaskState.Success(report)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Deep research timed out", e)
                _deepResearchProgress.value = ""
                _deepResearchDetailedProgress.value = DeepResearchProgress()
                _deepResearchState.value = AiTaskState.Error("Deep research timed out. Try Standard mode or a more focused question.")
            } catch (e: CancellationException) {
                _deepResearchProgress.value = ""
                _deepResearchDetailedProgress.value = DeepResearchProgress()
                if (_deepResearchState.value is AiTaskState.Loading) {
                    _deepResearchState.value = AiTaskState.Idle
                }
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Deep research failed", e)
                _deepResearchProgress.value = ""
                _deepResearchDetailedProgress.value = DeepResearchProgress()
                _deepResearchState.value = AiTaskState.Error(e.localizedMessage ?: "Deep research failed.")
            }
        }
    }

    fun cancelDeepResearch() {
        deepResearchJob?.cancel()
        deepResearchJob = null
        _deepResearchProgress.value = ""
        _deepResearchDetailedProgress.value = DeepResearchProgress()
        if (_deepResearchState.value is AiTaskState.Loading) {
            _deepResearchState.value = AiTaskState.Idle
        }
        if (_deepResearchPlanState.value is AiTaskState.Loading) {
            _deepResearchPlanState.value = AiTaskState.Idle
        }
    }

    fun clearDeepResearch() {
        deepResearchJob?.cancel()
        deepResearchJob = null
        _deepResearchProgress.value = ""
        _deepResearchDetailedProgress.value = DeepResearchProgress()
        _deepResearchPlanState.value = AiTaskState.Idle
        _deepResearchState.value = AiTaskState.Idle
    }

    fun sendSearchAgentMessage(
        query: String,
        mode: SearchAgentMode = SearchAgentMode.CURRENT_EVENTS
    ) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _searchAgentState.value = AiTaskState.Error("Enter a current event, news topic, or claim to fact-check.")
            return
        }
        if (_searchAgentState.value is AiTaskState.Loading || _searchAgentState.value is AiTaskState.Streaming) {
            return
        }
        if (!TradePostAiService.isFirebaseAiConfigured()) {
            _searchAgentState.value = AiTaskState.Error(aiUnavailableMessage)
            return
        }
        val priorHistory = _searchAgentMessages.value
        _searchAgentMessages.update {
            it + SearchAgentTurn(
                id = "su_${System.nanoTime()}",
                isUser = true,
                text = trimmed,
                mode = mode
            )
        }
        viewModelScope.launch {
            _searchAgentState.value = AiTaskState.Loading
            try {
                val answer = aiService.askSearchGroundedAgent(
                    historyTurns = priorHistory,
                    userMessage = trimmed,
                    mode = mode,
                    onStreamingText = { partial ->
                        _searchAgentState.value = AiTaskState.Streaming(partial)
                    }
                )
                _searchAgentMessages.update {
                    it + SearchAgentTurn(
                        id = "sm_${System.nanoTime()}",
                        isUser = false,
                        text = answer.text,
                        mode = mode,
                        sources = answer.sources
                    )
                }
                _searchAgentState.value = AiTaskState.Success(answer)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Search agent timed out", e)
                _searchAgentState.value = AiTaskState.Error("Search query timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Search agent failed", e)
                _searchAgentState.value = AiTaskState.Error(e.localizedMessage ?: "Live Search query failed.")
            }
        }
    }

    fun clearSearchAgent() {
        _searchAgentMessages.value = emptyList()
        _searchAgentState.value = AiTaskState.Idle
    }

    fun runSortScoreDecide(
        mode: SortScoreMode,
        inputText: String,
        rulesOrCategories: String,
        photoBitmap: Bitmap? = null
    ) {
        if (inputText.isBlank() && photoBitmap == null) {
            _sortScoreDecideState.value = AiTaskState.Error("Enter text or attach a photo to evaluate.")
            return
        }
        if (!TradePostAiService.isFirebaseAiConfigured()) {
            _sortScoreDecideState.value = AiTaskState.Error(aiUnavailableMessage)
            return
        }
        if (_sortScoreDecideState.value is AiTaskState.Loading) return
        viewModelScope.launch {
            _sortScoreDecideState.value = AiTaskState.Loading
            try {
                val result = aiService.evaluateSortScoreDecide(
                    mode = mode,
                    inputText = inputText,
                    rulesOrCategories = rulesOrCategories,
                    photoBitmap = photoBitmap
                )
                _sortScoreDecideState.value = AiTaskState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Sort/Score/Decide timed out", e)
                _sortScoreDecideState.value = AiTaskState.Error("Evaluation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Sort/Score/Decide failed", e)
                _sortScoreDecideState.value = AiTaskState.Error(e.localizedMessage ?: "Evaluation failed.")
            }
        }
    }

    fun clearSortScoreDecide() {
        _sortScoreDecideState.value = AiTaskState.Idle
    }

    fun estimateItemFairMarketPrice(
        title: String,
        description: String,
        category: ListingCategory,
        claimedCondition: String = "",
        locationLabel: String = "",
        countryName: String = MarketplaceRegions.defaultCountry().name,
        currencyCode: String = MarketplaceRegions.defaultCountry().currencyCode,
        currencySymbol: String = MarketplaceRegions.defaultCountry().currencySymbol,
        photoBitmaps: List<Bitmap> = emptyList(),
        localComparableSummary: String = ""
    ) {
        if (title.isBlank() && description.isBlank() && photoBitmaps.isEmpty()) {
            _itemValuationState.value = AiTaskState.Error("Add a title, description, or photo to estimate a fair price.")
            return
        }
        if (!TradePostAiService.isFirebaseAiConfigured()) {
            _itemValuationState.value = AiTaskState.Error(aiUnavailableMessage)
            return
        }
        if (_itemValuationState.value is AiTaskState.Loading) return
        viewModelScope.launch {
            _itemValuationState.value = AiTaskState.Loading
            try {
                val estimate = aiService.evaluateItemFairMarketPrice(
                    title = title,
                    description = description,
                    category = category,
                    claimedCondition = claimedCondition,
                    locationLabel = locationLabel,
                    countryName = countryName,
                    currencyCode = currencyCode,
                    currencySymbol = currencySymbol,
                    photoBitmaps = photoBitmaps,
                    localComparableSummary = localComparableSummary
                )
                _itemValuationState.value = AiTaskState.Success(estimate)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Item valuation timed out", e)
                _itemValuationState.value = AiTaskState.Error("Price estimation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Item valuation failed", e)
                _itemValuationState.value = AiTaskState.Error(e.localizedMessage ?: "Price estimation failed.")
            }
        }
    }

    fun estimateItemFairMarketPriceFromRefs(
        title: String,
        description: String,
        category: ListingCategory,
        claimedCondition: String = "",
        locationLabel: String = "",
        countryName: String = MarketplaceRegions.defaultCountry().name,
        currencyCode: String = MarketplaceRegions.defaultCountry().currencyCode,
        currencySymbol: String = MarketplaceRegions.defaultCountry().currencySymbol,
        photoRefs: List<String> = emptyList(),
        localComparableSummary: String = ""
    ) {
        if (title.isBlank() && description.isBlank() && photoRefs.isEmpty()) {
            _itemValuationState.value = AiTaskState.Error("Add a title, description, or photo to estimate a fair price.")
            return
        }
        if (!TradePostAiService.isFirebaseAiConfigured()) {
            _itemValuationState.value = AiTaskState.Error(aiUnavailableMessage)
            return
        }
        if (_itemValuationState.value is AiTaskState.Loading) return
        viewModelScope.launch {
            _itemValuationState.value = AiTaskState.Loading
            val bitmaps = mutableListOf<Bitmap>()
            try {
                withContext(Dispatchers.IO) {
                    photoRefs.take(3).forEach { ref ->
                        MediaPickerUtils.decodeBitmapFromDataUri(ref)?.let { bitmaps += it }
                    }
                }
                val estimate = aiService.evaluateItemFairMarketPrice(
                    title = title,
                    description = description,
                    category = category,
                    claimedCondition = claimedCondition,
                    locationLabel = locationLabel,
                    countryName = countryName,
                    currencyCode = currencyCode,
                    currencySymbol = currencySymbol,
                    photoBitmaps = bitmaps,
                    localComparableSummary = localComparableSummary
                )
                _itemValuationState.value = AiTaskState.Success(estimate)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Item valuation timed out", e)
                _itemValuationState.value = AiTaskState.Error("Price estimation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Item valuation failed", e)
                _itemValuationState.value = AiTaskState.Error(e.localizedMessage ?: "Price estimation failed.")
            } finally {
                bitmaps.forEach { if (!it.isRecycled) it.recycle() }
            }
        }
    }

    fun clearItemValuation() {
        _itemValuationState.value = AiTaskState.Idle
    }

    fun generateListingDescriptionFromRefs(
        title: String,
        existingDescription: String,
        sellerNotes: String = "",
        category: ListingCategory,
        categorySelection: CategorySelection = CategorySelection(),
        claimedCondition: String = "",
        tone: ListingDescriptionTone = ListingDescriptionTone.BALANCED,
        countryCode: String = MarketplaceRegions.defaultCountryCode(),
        countryName: String = MarketplaceRegions.defaultCountry().name,
        currencyCode: String = MarketplaceRegions.defaultCountry().currencyCode,
        photoRefs: List<String> = emptyList()
    ) {
        if (title.isBlank() && existingDescription.isBlank() && sellerNotes.isBlank() && photoRefs.isEmpty()) {
            _listingDescriptionState.value = AiTaskState.Error("Add a photo, headline, or brief notes first.")
            return
        }
        if (!TradePostAiService.isFirebaseAiConfigured()) {
            _listingDescriptionState.value = AiTaskState.Error(aiUnavailableMessage)
            return
        }
        if (_listingDescriptionState.value is AiTaskState.Loading) return
        viewModelScope.launch {
            _listingDescriptionState.value = AiTaskState.Loading
            val bitmaps = mutableListOf<Bitmap>()
            try {
                withContext(Dispatchers.IO) {
                    photoRefs.take(3).forEach { ref ->
                        MediaPickerUtils.decodeBitmapFromDataUri(ref)?.let { bitmaps += it }
                    }
                }
                val draft = aiService.generateListingDescription(
                    title = title,
                    existingDescription = existingDescription,
                    sellerNotes = sellerNotes,
                    category = category,
                    categorySelection = categorySelection,
                    claimedCondition = claimedCondition,
                    tone = tone,
                    countryCode = countryCode,
                    countryName = countryName,
                    currencyCode = currencyCode,
                    photoBitmaps = bitmaps
                )
                _listingDescriptionState.value = AiTaskState.Success(draft)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Listing description generation timed out", e)
                _listingDescriptionState.value = AiTaskState.Error("Description generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Listing description generation failed", e)
                _listingDescriptionState.value = AiTaskState.Error(e.localizedMessage ?: "Description generation failed.")
            } finally {
                bitmaps.forEach { if (!it.isRecycled) it.recycle() }
            }
        }
    }

    fun clearListingDescription() {
        _listingDescriptionState.value = AiTaskState.Idle
    }

    fun runSnapAndSplit(
        photoBitmaps: List<Bitmap>,
        countryName: String = MarketplaceRegions.defaultCountry().name,
        currencyCode: String = MarketplaceRegions.defaultCountry().currencyCode,
        currencySymbol: String = MarketplaceRegions.defaultCountry().currencySymbol,
        locationLabel: String = ""
    ) {
        if (photoBitmaps.isEmpty()) {
            _snapSplitState.value = AiTaskState.Error("Pick up to 10 photos to group into separate drafts.")
            return
        }
        if (!TradePostAiService.isFirebaseAiConfigured()) {
            _snapSplitState.value = AiTaskState.Error(aiUnavailableMessage)
            return
        }
        if (_snapSplitState.value is AiTaskState.Loading) return
        viewModelScope.launch {
            _snapSplitState.value = AiTaskState.Loading
            try {
                val result = aiService.snapAndSplitListings(
                    photoBitmaps = photoBitmaps,
                    countryName = countryName,
                    currencyCode = currencyCode,
                    currencySymbol = currencySymbol,
                    locationLabel = locationLabel
                )
                _snapSplitState.value = AiTaskState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Snap & Split timed out", e)
                _snapSplitState.value = AiTaskState.Error("Snap & Split timed out. Try fewer photos or retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Snap & Split failed", e)
                _snapSplitState.value = AiTaskState.Error(e.localizedMessage ?: "Snap & Split could not group those photos.")
            }
        }
    }

    fun runSnapAndSplitFromRefs(
        photoRefs: List<String>,
        countryName: String = MarketplaceRegions.defaultCountry().name,
        currencyCode: String = MarketplaceRegions.defaultCountry().currencyCode,
        currencySymbol: String = MarketplaceRegions.defaultCountry().currencySymbol,
        locationLabel: String = ""
    ) {
        if (photoRefs.isEmpty()) {
            _snapSplitState.value = AiTaskState.Error("Pick up to 10 photos to group into separate drafts.")
            return
        }
        if (!TradePostAiService.isFirebaseAiConfigured()) {
            _snapSplitState.value = AiTaskState.Error(aiUnavailableMessage)
            return
        }
        if (_snapSplitState.value is AiTaskState.Loading) return
        viewModelScope.launch {
            _snapSplitState.value = AiTaskState.Loading
            val bitmaps = mutableListOf<Bitmap>()
            try {
                withContext(Dispatchers.IO) {
                    photoRefs.take(10).forEach { ref ->
                        MediaPickerUtils.decodeBitmapFromDataUri(ref)?.let { bitmaps += it }
                    }
                }
                if (bitmaps.isEmpty()) {
                    _snapSplitState.value = AiTaskState.Error("Unable to decode selected photos.")
                    return@launch
                }
                val result = aiService.snapAndSplitListings(
                    photoBitmaps = bitmaps,
                    countryName = countryName,
                    currencyCode = currencyCode,
                    currencySymbol = currencySymbol,
                    locationLabel = locationLabel
                )
                _snapSplitState.value = AiTaskState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Snap & Split timed out", e)
                _snapSplitState.value = AiTaskState.Error("Snap & Split timed out. Try fewer photos or retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Snap & Split failed", e)
                _snapSplitState.value = AiTaskState.Error(e.localizedMessage ?: "Snap & Split could not group those photos.")
            } finally {
                bitmaps.forEach { if (!it.isRecycled) it.recycle() }
            }
        }
    }

    fun clearSnapSplit() {
        _snapSplitState.value = AiTaskState.Idle
    }
}

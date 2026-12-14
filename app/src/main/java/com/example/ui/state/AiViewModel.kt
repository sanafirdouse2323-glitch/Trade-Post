package com.example.ui.state

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiListingAnalysis
import com.example.ai.AiSearchMatch
import com.example.ai.GroundedAnswer
import com.example.ai.TradePostAiService
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.util.ParsedSvgDocument
import com.example.util.SvgStudioUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
                    priceLabel = "€180",
                    locationLabel = "Mitte, Berlin"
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

    fun sendChatMessage(userMessage: String, activeListings: List<Listing>) {
        val trimmed = userMessage.trim()
        if (trimmed.isEmpty()) return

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

    fun analyzeForListingForm(
        title: String,
        description: String,
        category: ListingCategory,
        priceText: String,
        currencyCode: String = "EUR",
        currencySymbol: String = "€",
        countryName: String = "Germany",
        photoBitmap: Bitmap? = null,
        docBytes: ByteArray? = null,
        docMimeType: String? = null
    ) {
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
                    docMimeType = docMimeType
                )
                _listingAnalysisState.value = AiTaskState.Success(analysis)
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

    fun clearListingAnalysis() {
        _listingAnalysisState.value = AiTaskState.Idle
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
}

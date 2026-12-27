package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ai.AiListingAnalysis
import com.example.ai.ItemValuationEstimate
import com.example.ai.ListingDescriptionDraft
import com.example.ai.ListingDescriptionTone
import com.example.ai.ListingSafetyCheckResult
import com.example.ai.LoadedDocumentBytes
import com.example.ai.MediaPickerUtils
import com.example.ai.SnapSplitBatchResult
import com.example.data.local.ListingDraft
import com.example.location.LocationHelper
import com.example.model.AiPhotoAssistanceResult
import com.example.model.CarryabilityEstimator
import com.example.model.CarryabilityTier
import com.example.model.CategoryAttributeRegistry
import com.example.model.CategorySelection
import com.example.model.ComparablePriceGuidance
import com.example.model.ConditionMismatchReport
import com.example.model.ConditionWordingAudit
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.model.ListingStatus
import com.example.model.MarketplaceCategories
import com.example.model.MarketplaceRegions
import com.example.model.ModerationTriageOutcome
import com.example.model.MonetizationPlan
import com.example.model.OnDevicePhotoReport
import com.example.model.PriceType
import com.example.model.PromotionTier
import com.example.model.ReportReason
import com.example.model.VisualConditionAssessment
import com.example.model.formatEditablePrice
import com.example.model.sanitizeDecimalInput
import com.example.ui.components.CategoryFormSelector
import com.example.ui.components.PostListingAiDescriptionCard
import com.example.ui.components.PostListingAiValuationCard
import com.example.ui.components.RegionFormSelector
import com.example.ui.components.GuidedCameraScannerSheet
import com.example.ui.components.RegionSelection
import com.example.ui.components.rememberAppHaptics
import com.example.ui.state.AiTaskState
import com.example.ui.theme.LocalReducedMotion
import com.google.firebase.Timestamp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Date

data class PostListingExtras(
    val carryability: CarryabilityTier = CarryabilityTier.NONE,
    val estimatedDimensions: String = "",
    val garageSaleTag: String = "",
    val garageSaleWindow: String = "",
    val availableCount: Int = 1
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PostListingScreen(
    existingListing: Listing?,
    defaultNeighborhood: String,
    availablePromoCredits: Long,
    isBusy: Boolean,
    onBack: () -> Unit,
    onPublishNew: (
        title: String,
        description: String,
        category: ListingCategory,
        price: Double,
        priceType: PriceType,
        locationName: String,
        attributes: Map<String, String>,
        tags: List<String>,
        promotionTier: PromotionTier,
        payOneTime: Boolean,
        latitude: Double?,
        longitude: Double?,
        region: RegionSelection,
        photoUrls: List<String>,
        safeZoneName: String,
        buyerProtectionEnabled: Boolean
    ) -> Unit,
    onUpdateExisting: (
        listingId: String,
        title: String,
        description: String,
        category: ListingCategory,
        price: Double,
        priceType: PriceType,
        locationName: String,
        attributes: Map<String, String>,
        tags: List<String>,
        status: ListingStatus,
        latitude: Double?,
        longitude: Double?,
        region: RegionSelection,
        photoUrls: List<String>,
        safeZoneName: String,
        buyerProtectionEnabled: Boolean
    ) -> Unit,
    defaultRegion: RegionSelection = RegionSelection(),
    activePlan: MonetizationPlan = MonetizationPlan.FREE,
    aiAnalysisState: AiTaskState<AiListingAnalysis> = AiTaskState.Idle,
    onAiAnalyzeListing: (
        title: String,
        description: String,
        category: ListingCategory,
        priceText: String,
        currencyCode: String,
        currencySymbol: String,
        countryName: String,
        bitmap: Bitmap?,
        doc: LoadedDocumentBytes?
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onClearAiAnalysis: () -> Unit = {},
    duplicateFrom: Listing? = null,
    initialDraft: ListingDraft? = null,
    onSaveDraft: (ListingDraft) -> Unit = {},
    onClearDraft: () -> Unit = {},
    listingSafetyState: AiTaskState<ListingSafetyCheckResult> = AiTaskState.Idle,
    onCheckSafetyAndDuplicates: (
        title: String,
        description: String,
        category: ListingCategory,
        price: Double,
        currencyCode: String,
        editingId: String?
    ) -> Unit = { _, _, _, _, _, _ -> },
    onClearSafetyCheck: () -> Unit = {},
    onSubmitNewWithMeta: ((
        title: String,
        description: String,
        category: ListingCategory,
        price: Double,
        priceType: PriceType,
        locationName: String,
        attributes: Map<String, String>,
        tags: List<String>,
        promotionTier: PromotionTier,
        payOneTime: Boolean,
        latitude: Double?,
        longitude: Double?,
        region: RegionSelection,
        photoUrls: List<String>,
        safeZoneName: String,
        buyerProtectionEnabled: Boolean,
        condition: String,
        expiresAt: Timestamp?
    ) -> Unit)? = null,
    onSubmitExistingWithMeta: ((
        listingId: String,
        title: String,
        description: String,
        category: ListingCategory,
        price: Double,
        priceType: PriceType,
        locationName: String,
        attributes: Map<String, String>,
        tags: List<String>,
        status: ListingStatus,
        latitude: Double?,
        longitude: Double?,
        region: RegionSelection,
        photoUrls: List<String>,
        safeZoneName: String,
        buyerProtectionEnabled: Boolean,
        condition: String,
        expiresAt: Timestamp?
    ) -> Unit)? = null,
    visualConditionState: AiTaskState<VisualConditionAssessment> = AiTaskState.Idle,
    onInspectPhotoCondition: (
        bitmaps: List<Bitmap>,
        photoKey: String,
        condition: String,
        title: String,
        description: String,
        overrideNote: String
    ) -> Unit = { _, _, _, _, _, _ -> },
    onClearVisualCondition: () -> Unit = {},
    onCheckSafetyAndDuplicatesWithPhoto: ((
        title: String,
        description: String,
        category: ListingCategory,
        price: Double,
        currencyCode: String,
        editingId: String?,
        condition: String,
        bitmap: Bitmap?,
        overrideNote: String
    ) -> Unit)? = null,
    onDevicePhotoReports: List<OnDevicePhotoReport> = emptyList(),
    photoAssistanceState: AiTaskState<AiPhotoAssistanceResult> = AiTaskState.Idle,
    onRunOnDevicePhotoChecks: (List<String>) -> Unit = {},
    onAnalyzeListingPhotos: (photoRefs: List<String>, category: ListingCategory, title: String) -> Unit = { _, _, _ -> },
    onClearPhotoAssistance: () -> Unit = {},
    comparablePriceGuidanceFor: ((
        category: ListingCategory,
        currencyCode: String,
        level2: String,
        condition: String,
        excludeId: String?
    ) -> ComparablePriceGuidance)? = null,
    onEvaluatePublishModeration: (suspend (
        title: String,
        description: String,
        category: ListingCategory,
        price: Double,
        currencyCode: String,
        editingId: String?,
        condition: String,
        bitmap: Bitmap?,
        overrideNote: String,
        unconfirmedMismatch: Boolean
    ) -> ModerationTriageOutcome)? = null,
    onSubmitModeratedNew: ((
        title: String,
        description: String,
        category: ListingCategory,
        price: Double,
        priceType: PriceType,
        locationName: String,
        attributes: Map<String, String>,
        tags: List<String>,
        promotionTier: PromotionTier,
        payOneTime: Boolean,
        latitude: Double?,
        longitude: Double?,
        region: RegionSelection,
        photoUrls: List<String>,
        safeZoneName: String,
        buyerProtectionEnabled: Boolean,
        condition: String,
        expiresAt: Timestamp?,
        initialStatus: ListingStatus,
        moderationFlagDetails: String?,
        moderationReportReason: ReportReason
    ) -> Unit)? = null,
    onSubmitModeratedExisting: ((
        listingId: String,
        title: String,
        description: String,
        category: ListingCategory,
        price: Double,
        priceType: PriceType,
        locationName: String,
        attributes: Map<String, String>,
        tags: List<String>,
        status: ListingStatus,
        latitude: Double?,
        longitude: Double?,
        region: RegionSelection,
        photoUrls: List<String>,
        safeZoneName: String,
        buyerProtectionEnabled: Boolean,
        condition: String,
        expiresAt: Timestamp?,
        moderationFlagDetails: String?,
        moderationReportReason: ReportReason
    ) -> Unit)? = null,
    itemValuationState: AiTaskState<ItemValuationEstimate> = AiTaskState.Idle,
    onEstimateItemFairPrice: (
        title: String,
        description: String,
        category: ListingCategory,
        condition: String,
        locationLabel: String,
        countryName: String,
        currencyCode: String,
        currencySymbol: String,
        photoBitmaps: List<Bitmap>,
        localComparableSummary: String
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onClearItemValuation: () -> Unit = {},
    snapSplitState: AiTaskState<SnapSplitBatchResult> = AiTaskState.Idle,
    onRunSnapAndSplit: (
        photoBitmaps: List<Bitmap>,
        countryName: String,
        currencyCode: String,
        currencySymbol: String,
        locationLabel: String
    ) -> Unit = { _, _, _, _, _ -> },
    onClearSnapSplit: () -> Unit = {},
    onBatchPublishSnapSplit: (suspend (
        requests: List<SnapSplitPublishRequest>,
        locationName: String,
        latitude: Double?,
        longitude: Double?,
        region: RegionSelection,
        safeZoneName: String,
        buyerProtectionEnabled: Boolean
    ) -> Result<Int>)? = null,
    onSubmitModeratedNewWithExtras: ((
        title: String,
        description: String,
        category: ListingCategory,
        price: Double,
        priceType: PriceType,
        locationName: String,
        attributes: Map<String, String>,
        tags: List<String>,
        promotionTier: PromotionTier,
        payOneTime: Boolean,
        latitude: Double?,
        longitude: Double?,
        region: RegionSelection,
        photoUrls: List<String>,
        safeZoneName: String,
        buyerProtectionEnabled: Boolean,
        condition: String,
        expiresAt: Timestamp?,
        initialStatus: ListingStatus,
        moderationFlagDetails: String?,
        moderationReportReason: ReportReason,
        extras: PostListingExtras
    ) -> Unit)? = null,
    onSubmitModeratedExistingWithExtras: ((
        listingId: String,
        title: String,
        description: String,
        category: ListingCategory,
        price: Double,
        priceType: PriceType,
        locationName: String,
        attributes: Map<String, String>,
        tags: List<String>,
        status: ListingStatus,
        latitude: Double?,
        longitude: Double?,
        region: RegionSelection,
        photoUrls: List<String>,
        safeZoneName: String,
        buyerProtectionEnabled: Boolean,
        condition: String,
        expiresAt: Timestamp?,
        moderationFlagDetails: String?,
        moderationReportReason: ReportReason,
        extras: PostListingExtras
    ) -> Unit)? = null,
    existingGarageSaleTags: Map<String, Int> = emptyMap(),
    onAiAnalyzeListingWithSelection: ((
        title: String,
        description: String,
        category: ListingCategory,
        categorySelection: CategorySelection,
        countryCode: String,
        priceText: String,
        currencyCode: String,
        currencySymbol: String,
        countryName: String,
        bitmap: Bitmap?,
        doc: LoadedDocumentBytes?
    ) -> Unit)? = null,
    listingDescriptionState: AiTaskState<ListingDescriptionDraft> = AiTaskState.Idle,
    onGenerateListingDescription: ((
        title: String,
        existingDescription: String,
        sellerNotes: String,
        category: ListingCategory,
        categorySelection: CategorySelection,
        condition: String,
        tone: ListingDescriptionTone,
        countryCode: String,
        countryName: String,
        currencyCode: String,
        photoRefs: List<String>
    ) -> Unit)? = null,
    onClearListingDescription: () -> Unit = {},
    onEstimateItemFairPriceFromRefs: ((
        title: String,
        description: String,
        category: ListingCategory,
        condition: String,
        locationLabel: String,
        countryName: String,
        currencyCode: String,
        currencySymbol: String,
        photoRefs: List<String>,
        localComparableSummary: String
    ) -> Unit)? = null,
    onInspectPhotoConditionFromRefs: ((
        photoRefs: List<String>,
        photoKey: String,
        condition: String,
        title: String,
        description: String,
        overrideNote: String
    ) -> Unit)? = null,
    onAnalyzeCoverPhotoFromRef: ((
        photoRef: String,
        title: String,
        description: String,
        category: ListingCategory,
        categorySelection: CategorySelection,
        countryCode: String,
        priceText: String,
        currencyCode: String,
        currencySymbol: String,
        countryName: String
    ) -> Unit)? = null,
    onCheckSafetyAndDuplicatesFromRef: ((
        photoRef: String?,
        title: String,
        description: String,
        category: ListingCategory,
        price: Double,
        currencyCode: String,
        editingId: String?,
        condition: String,
        overrideNote: String
    ) -> Unit)? = null,
    onEvaluatePublishModerationFromRef: (suspend (
        photoRef: String?,
        title: String,
        description: String,
        category: ListingCategory,
        price: Double,
        currencyCode: String,
        editingId: String?,
        condition: String,
        overrideNote: String,
        unconfirmedMismatch: Boolean
    ) -> ModerationTriageOutcome)? = null,
    onRunSnapAndSplitFromRefs: ((
        photoRefs: List<String>,
        countryName: String,
        currencyCode: String,
        currencySymbol: String,
        locationLabel: String
    ) -> Unit)? = null,
    isBusinessAccount: Boolean = false,
    businessAddress: String = "",
    businessHours: String = "",
    initialSharedPhotoUris: List<String> = emptyList(),
    onConsumeSharedPhotos: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val isEditing = existingListing != null
    val seedListing = existingListing ?: duplicateFrom
    val editKey = Triple(existingListing?.id, duplicateFrom?.id, existingListing != null)
    var currentStep by remember(editKey) { mutableIntStateOf(if (seedListing != null) 2 else 0) }
    var isQuickPost by remember(editKey) { mutableStateOf(!isEditing) }
    var draftDismissed by remember(editKey) { mutableStateOf(false) }

    var title by remember(editKey) { mutableStateOf(seedListing?.title ?: "") }
    var description by remember(editKey) { mutableStateOf(seedListing?.description ?: "") }
    var category by remember(editKey) {
        mutableStateOf(seedListing?.categoryEnum ?: ListingCategory.PRODUCTS)
    }
    var categorySelection by remember(editKey) {
        mutableStateOf(
            seedListing?.categorySelection?.takeUnless { it.isEmpty }
                ?: CategorySelection.defaultFor(seedListing?.categoryEnum ?: ListingCategory.PRODUCTS)
        )
    }
    var condition by remember(editKey) {
        mutableStateOf(seedListing?.effectiveCondition.orEmpty())
    }
    var priceType by remember(editKey) {
        mutableStateOf(seedListing?.priceTypeEnum ?: PriceType.FIXED)
    }
    var priceText by remember(editKey) {
        mutableStateOf(if (seedListing != null) formatEditablePrice(seedListing.price) else "")
    }
    var regionSelection by remember(editKey) {
        mutableStateOf(
            if (seedListing != null) {
                RegionSelection.fromFields(
                    countryCode = seedListing.countryCode,
                    countryName = seedListing.countryName,
                    state = seedListing.state,
                    city = seedListing.city,
                    locality = seedListing.locality,
                    fallbackLocationName = seedListing.locationName.ifBlank { defaultNeighborhood },
                    fallbackCountryCode = defaultRegion.countryCode
                )
            } else {
                defaultRegion
            }
        )
    }
    var locationName by remember(editKey) {
        mutableStateOf(
            seedListing?.locationName?.ifBlank { regionSelection.locationName }
                ?: defaultNeighborhood.ifBlank { regionSelection.locationName }
        )
    }
    var capturedLat by remember(editKey) { mutableStateOf(seedListing?.latitude) }
    var capturedLon by remember(editKey) { mutableStateOf(seedListing?.longitude) }
    var gpsStatusMessage by remember { mutableStateOf<String?>(null) }
    var isLocatingGps by remember { mutableStateOf(false) }

    val activeCurrencyCode = remember(regionSelection.countryCode, seedListing?.currencyCode) {
        if (seedListing != null && seedListing.countryCode.equals(regionSelection.countryCode, ignoreCase = true)) {
            seedListing.effectiveCurrencyCode
        } else {
            MarketplaceRegions.currencyCodeForCountry(regionSelection.countryCode)
        }
    }
    val activeCurrencySymbol = remember(activeCurrencyCode, regionSelection.countryCode) {
        MarketplaceRegions.currencySymbolFor(activeCurrencyCode, regionSelection.countryCode)
    }
    val activeCountryName = remember(regionSelection.countryCode, regionSelection.countryName) {
        regionSelection.countryName.ifBlank {
            MarketplaceRegions.findCountry(regionSelection.countryCode)?.name
                ?: MarketplaceRegions.defaultCountry().name
        }
    }

    val photoUrls = remember(editKey) {
        mutableStateListOf<String>().apply {
            seedListing?.photoUrls?.let { addAll(it) }
        }
    }
    var isEncodingPhotos by remember { mutableStateOf(false) }
    var photoPickerError by remember { mutableStateOf<String?>(null) }
    var showGuidedCamera by remember { mutableStateOf(false) }

    val recommendedSafeZones = remember(
        regionSelection.countryCode,
        regionSelection.city,
        locationName,
        capturedLat,
        capturedLon
    ) {
        MarketplaceRegions.safeMeetupZonesFor(
            countryCode = regionSelection.countryCode,
            cityName = regionSelection.city,
            fallbackNeighborhood = locationName,
            fallbackLat = capturedLat,
            fallbackLon = capturedLon
        )
    }
    var safeZoneName by remember(editKey) {
        mutableStateOf(
            seedListing?.safeZoneName?.takeIf { it.isNotBlank() }
                ?: if (isBusinessAccount) businessAddress else ""
        )
    }
    var buyerProtectionEnabled by remember(editKey) { mutableStateOf(seedListing?.buyerProtectionEnabled ?: true) }
    var tagsText by remember(editKey) { mutableStateOf(seedListing?.tags?.joinToString(", ") ?: "") }
    var selectedTier by remember { mutableStateOf(PromotionTier.NONE) }
    var payOneTimeExtra by remember { mutableStateOf(false) }
    var showOneTimeCheckoutDialog by remember { mutableStateOf(false) }
    var expiryDays by remember(editKey) { mutableIntStateOf(30) }
    var status by remember(editKey) {
        mutableStateOf(
            existingListing?.statusEnum?.takeUnless { it == ListingStatus.EXPIRED }
                ?: ListingStatus.ACTIVE
        )
    }
    val attributesMap = remember(editKey) {
        mutableStateMapOf<String, String>().apply {
            seedListing?.displayAttributes?.let { putAll(it) }
        }
    }
    var showValidationErrors by remember { mutableStateOf(false) }
    var confirmConditionOverride by remember(editKey) { mutableStateOf(false) }
    var conditionOverrideNote by remember(editKey) { mutableStateOf("") }
    var lastAutoInspectedPhotoKey by remember(editKey) { mutableStateOf<String?>(null) }
    var isEvaluatingPublish by remember { mutableStateOf(false) }

    var showSnapSplitDialog by remember { mutableStateOf(false) }
    var carryability by remember(editKey) { mutableStateOf(seedListing?.carryabilityEnum ?: CarryabilityTier.NONE) }
    var estimatedDimensions by remember(editKey) { mutableStateOf(seedListing?.estimatedDimensions ?: "") }
    var garageSaleTag by remember(editKey) { mutableStateOf(seedListing?.garageSaleTag ?: "") }
    var garageSaleWindow by remember(editKey) { mutableStateOf(seedListing?.garageSaleWindow ?: "") }
    var availableCount by remember(editKey) {
        mutableIntStateOf(seedListing?.availableCount?.coerceIn(1, 999) ?: 1)
    }

    fun applyExtraAiFields(
        specs: Map<String, String>,
        suggestedCarryability: CarryabilityTier,
        dims: String
    ) {
        specs.forEach { (k, v) ->
            val key = k.trim()
            val valClean = v.trim()
            if (key.isNotEmpty() && valClean.isNotEmpty() && attributesMap.size < 16) {
                attributesMap[key] = valClean
            }
        }
        if (suggestedCarryability != CarryabilityTier.NONE) {
            carryability = suggestedCarryability
        }
        if (dims.isNotBlank() && estimatedDimensions.isBlank()) {
            estimatedDimensions = dims.take(60)
        }
    }

    LaunchedEffect(photoUrls.toList()) {
        onRunOnDevicePhotoChecks(photoUrls.toList())
    }

    fun triggerVisualConditionCheck(forceReInspect: Boolean = false) {
        val coverRef = photoUrls.firstOrNull() ?: return
        val key = "${photoUrls.size}:${coverRef.hashCode()}"
        if (!forceReInspect && lastAutoInspectedPhotoKey == key) return
        val fromRefs = onInspectPhotoConditionFromRefs
        if (fromRefs != null) {
            lastAutoInspectedPhotoKey = key
            fromRefs(
                photoUrls.take(3),
                key,
                condition,
                title,
                description,
                conditionOverrideNote
            )
            return
        }
        scope.launch {
            val bitmaps = photoUrls.take(3).mapNotNull { ref ->
                MediaPickerUtils.decodeBitmapFromDataUri(ref)
            }
            if (bitmaps.isNotEmpty()) {
                lastAutoInspectedPhotoKey = key
                onInspectPhotoCondition(
                    bitmaps,
                    key,
                    condition,
                    title,
                    description,
                    conditionOverrideNote
                )
            } else if (forceReInspect) {
                photoPickerError = "Unable to decode uploaded photo for visual inspection."
            }
        }
    }

    fun movePhoto(fromIndex: Int, toIndex: Int) {
        if (fromIndex in photoUrls.indices && toIndex in photoUrls.indices && fromIndex != toIndex) {
            val item = photoUrls.removeAt(fromIndex)
            photoUrls.add(toIndex, item)
        }
    }

    fun applyDraft(draft: ListingDraft) {
        title = draft.title
        description = draft.description
        condition = draft.condition
        priceText = draft.priceText
        priceType = PriceType.entries.firstOrNull { it.name == draft.priceType } ?: PriceType.FIXED
        tagsText = draft.tagsCsv
        safeZoneName = draft.safeZoneName
        buyerProtectionEnabled = draft.buyerProtectionEnabled
        if (draft.locationName.isNotBlank()) {
            locationName = draft.locationName
        }
        photoUrls.clear()
        photoUrls.addAll(draft.photoUrls)
        attributesMap.clear()
        attributesMap.putAll(draft.attributes)
        val restoredSel = CategorySelection(
            level1 = draft.level1Category,
            level2 = draft.level2Category,
            level3 = draft.level3Category,
            level4 = draft.level4Category
        )
        if (!restoredSel.isEmpty) {
            categorySelection = restoredSel
            category = restoredSel.resolvedListingCategory
        }
        currentStep = draft.currentStep.coerceIn(0, POST_LISTING_WIZARD_STEPS.lastIndex)
        draftDismissed = true
    }

    fun fetchGps() {
        if (isLocatingGps) return
        scope.launch {
            isLocatingGps = true
            gpsStatusMessage = null
            try {
                LocationHelper.fetchCurrentLocation(context).onSuccess { loc ->
                    capturedLat = loc.latitude
                    capturedLon = loc.longitude
                    if (loc.neighborhoodLabel.isNotBlank()) {
                        locationName = loc.neighborhoodLabel
                    }
                    val gpsCountry = MarketplaceRegions.findCountry(loc.countryCode)
                    if (gpsCountry != null || !loc.cityName.isNullOrBlank() || !loc.stateName.isNullOrBlank()) {
                        regionSelection = RegionSelection.fromFields(
                            countryCode = loc.countryCode ?: regionSelection.countryCode,
                            countryName = gpsCountry?.name ?: regionSelection.countryName,
                            state = loc.stateName ?: regionSelection.state,
                            city = loc.cityName ?: regionSelection.city,
                            locality = loc.localityName ?: regionSelection.locality,
                            fallbackLocationName = loc.neighborhoodLabel.ifBlank { locationName },
                            fallbackCountryCode = regionSelection.countryCode
                        )
                    }
                    gpsStatusMessage = if (loc.neighborhoodLabel.isNotBlank()) {
                        "${LocationHelper.formatApproximateCoordsHint(loc.latitude, loc.longitude)} · ${loc.neighborhoodLabel}"
                    } else {
                        "${LocationHelper.formatApproximateCoordsHint(loc.latitude, loc.longitude)} — enter neighborhood/city manually"
                    }
                }.onFailure { err ->
                    gpsStatusMessage = err.localizedMessage ?: "GPS unavailable"
                }
            } finally {
                isLocatingGps = false
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms.values.any { it } || LocationHelper.hasLocationPermission(context)) {
            fetchGps()
        } else {
            gpsStatusMessage = "Location permission denied. Enter neighborhood manually."
        }
    }

    val multiPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(5)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                isEncodingPhotos = true
                photoPickerError = null
                try {
                    for (uri in uris) {
                        if (photoUrls.size >= 5) break
                        MediaPickerUtils.encodeCompressedPhotoDataUri(context, uri)
                            .onSuccess { encoded ->
                                if (encoded !in photoUrls) photoUrls.add(encoded)
                            }.onFailure { err ->
                                photoPickerError = err.localizedMessage ?: "Could not process photo."
                            }
                    }
                } finally {
                    isEncodingPhotos = false
                }
            }
        }
    }

    LaunchedEffect(initialSharedPhotoUris) {
        if (initialSharedPhotoUris.isEmpty() || isEditing) return@LaunchedEffect
        isEncodingPhotos = true
        photoPickerError = null
        try {
            for (raw in initialSharedPhotoUris) {
                if (photoUrls.size >= 5) break
                val parsedUri = runCatching { android.net.Uri.parse(raw) }.getOrNull() ?: continue
                MediaPickerUtils.encodeCompressedPhotoDataUri(context, parsedUri)
                    .onSuccess { encoded ->
                        if (encoded !in photoUrls) photoUrls.add(encoded)
                    }.onFailure { err ->
                        photoPickerError = err.localizedMessage ?: "Could not load shared photo."
                    }
            }
        } finally {
            isEncodingPhotos = false
            onConsumeSharedPhotos()
        }
    }

    fun triggerAiAnalysis(bmp: Bitmap?, doc: LoadedDocumentBytes?) {
        val withSelection = onAiAnalyzeListingWithSelection
        if (withSelection != null) {
            withSelection(
                title,
                description,
                category,
                categorySelection,
                regionSelection.countryCode,
                priceText,
                activeCurrencyCode,
                activeCurrencySymbol,
                activeCountryName,
                bmp,
                doc
            )
        } else {
            onAiAnalyzeListing(
                title,
                description,
                category,
                priceText,
                activeCurrencyCode,
                activeCurrencySymbol,
                activeCountryName,
                bmp,
                doc
            )
        }
    }

    var aiPickerError by remember { mutableStateOf<String?>(null) }
    val aiPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                MediaPickerUtils.loadScaledBitmap(context, uri)
                    .onSuccess { bmp ->
                        aiPickerError = null
                        triggerAiAnalysis(bmp, null)
                    }.onFailure { err -> aiPickerError = err.localizedMessage }
            }
        }
    }
    val aiDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                MediaPickerUtils.loadInlineBytes(context, uri, "application/pdf")
                    .onSuccess { doc ->
                        aiPickerError = null
                        triggerAiAnalysis(null, doc)
                    }.onFailure { err -> aiPickerError = err.localizedMessage }
            }
        }
    }

    val parsedTags = remember(tagsText) {
        tagsText.split(",").map { it.trim().take(40) }.filter { it.isNotEmpty() }.take(8)
    }
    val parsedPrice = if (priceType == PriceType.FREE) 0.0 else (priceText.toDoubleOrNull()?.takeIf { it.isFinite() } ?: 0.0)
    val titleInvalid = title.trim().length < 3
    val descInvalid = description.trim().length < 5
    val locInvalid = locationName.trim().length < 2
    val priceInvalid = priceType != PriceType.FREE && (parsedPrice <= 0.0 || parsedPrice > 10_000_000.0)
    val canSubmit = !titleInvalid && !descInvalid && !locInvalid && !priceInvalid
    val effectivePayOneTime = selectedTier != PromotionTier.NONE &&
        (payOneTimeExtra || availablePromoCredits < selectedTier.creditCost)

    // Auto-save draft locally when creating a new listing
    LaunchedEffect(
        isEditing,
        duplicateFrom?.id,
        title,
        description,
        condition,
        priceText,
        priceType,
        categorySelection,
        tagsText,
        safeZoneName,
        buyerProtectionEnabled,
        currentStep,
        photoUrls.toList(),
        attributesMap.toMap(),
        locationName
    ) {
        if (!isEditing && duplicateFrom == null) {
            val draft = ListingDraft(
                title = title,
                description = description,
                level1Category = categorySelection.level1,
                level2Category = categorySelection.level2,
                level3Category = categorySelection.level3,
                level4Category = categorySelection.level4,
                condition = condition,
                priceText = priceText,
                priceType = priceType.name,
                attributes = attributesMap.toMap(),
                tagsCsv = tagsText,
                photoUrls = photoUrls.toList(),
                safeZoneName = safeZoneName,
                buyerProtectionEnabled = buyerProtectionEnabled,
                locationName = locationName,
                currentStep = currentStep
            )
            if (draft.hasContent) {
                delay(600L)
                onSaveDraft(draft)
            }
        }
    }

    val effectiveVisualAssessment = remember(visualConditionState, aiAnalysisState, listingSafetyState) {
        val fromVisual = (visualConditionState as? AiTaskState.Success)?.data
        val fromSafety = (listingSafetyState as? AiTaskState.Success)?.data
        val fromCopilot = (aiAnalysisState as? AiTaskState.Success)?.data
        when {
            fromVisual != null -> fromVisual
            fromSafety != null && fromSafety.visualDetectedCondition.isNotBlank() -> VisualConditionAssessment(
                detectedCondition = fromSafety.visualDetectedCondition,
                looksBrandNew = fromSafety.visualDetectedCondition == "New" && !fromSafety.visualConditionMismatch,
                confidence = "HIGH",
                evidence = fromSafety.visualEvidence
            )
            fromCopilot != null && fromCopilot.detectedCondition.isNotBlank() -> VisualConditionAssessment(
                detectedCondition = fromCopilot.detectedCondition,
                looksBrandNew = fromCopilot.looksBrandNew ?: (fromCopilot.detectedCondition == "New"),
                confidence = "HIGH",
                evidence = fromCopilot.visualConditionEvidence
            )
            else -> null
        }
    }

    val conditionMismatch = remember(condition, title, description, effectiveVisualAssessment, listingSafetyState) {
        val deterministic = ConditionWordingAudit.evaluate(
            selectedCondition = condition,
            title = title,
            description = description,
            visualAssessment = effectiveVisualAssessment
        )
        if (deterministic.hasMismatch) {
            deterministic
        } else {
            val safety = (listingSafetyState as? AiTaskState.Success)?.data
            val safetyCond = safety?.visualDetectedCondition.orEmpty()
            val safetyMismatchStillRelevant = safety != null &&
                safety.visualConditionMismatch &&
                safetyCond.isNotBlank() &&
                !condition.equals(safetyCond, ignoreCase = true)
            if (safetyMismatchStillRelevant) {
                ConditionMismatchReport(
                    hasMismatch = true,
                    claimedLabel = if (condition.isNotBlank()) "Condition set to \"$condition\"" else "Listing wording",
                    visualDetectedCondition = safetyCond,
                    visualEvidence = safety.visualEvidence.ifBlank {
                        "Photo inspection suggests \"$safetyCond\" condition."
                    },
                    isHighRisk = false
                )
            } else {
                ConditionMismatchReport(hasMismatch = false)
            }
        }
    }

    val hasUnconfirmedVisualMismatch = conditionMismatch.hasMismatch && !confirmConditionOverride

    // Auto-inspect uploaded cover photo condition when seller adds a new photo
    LaunchedEffect(photoUrls.firstOrNull(), isEditing) {
        val firstRef = photoUrls.firstOrNull()
        if (!isEditing && !firstRef.isNullOrBlank() && firstRef.startsWith("data:image")) {
            triggerVisualConditionCheck(forceReInspect = false)
        }
    }

    // Auto-fill empty condition from visual AI once detected on physical items
    LaunchedEffect(visualConditionState, category, categorySelection) {
        val assessment = (visualConditionState as? AiTaskState.Success)?.data
        val supportsCondition = CategoryAttributeRegistry.supportsProductCondition(category, categorySelection)
        if (supportsCondition && assessment != null && condition.isBlank() && assessment.detectedCondition.isNotBlank()) {
            condition = assessment.detectedCondition
            attributesMap["condition"] = assessment.detectedCondition
        }
    }

    // Auto-run safety check when entering Preview step if title is valid and check is idle
    LaunchedEffect(currentStep) {
        if (currentStep == 4 && !titleInvalid && listingSafetyState is AiTaskState.Idle) {
            val safetyFromRef = onCheckSafetyAndDuplicatesFromRef
            if (safetyFromRef != null) {
                safetyFromRef(
                    photoUrls.firstOrNull(),
                    title, description, category, parsedPrice, activeCurrencyCode,
                    existingListing?.id, condition, conditionOverrideNote
                )
            } else {
                val firstBmp = photoUrls.firstOrNull()?.let { MediaPickerUtils.decodeBitmapFromDataUri(it) }
                val runWithPhoto = onCheckSafetyAndDuplicatesWithPhoto
                if (runWithPhoto != null) {
                    runWithPhoto(
                        title, description, category, parsedPrice, activeCurrencyCode,
                        existingListing?.id, condition, firstBmp, conditionOverrideNote
                    )
                } else {
                    onCheckSafetyAndDuplicates(
                        title, description, category, parsedPrice, activeCurrencyCode, existingListing?.id
                    )
                }
            }
        }
    }

    fun dispatchListingSubmission(forceOneTime: Boolean, moderationOutcome: ModerationTriageOutcome?) {
        val supportsCondition = CategoryAttributeRegistry.supportsProductCondition(category, categorySelection)
        val submittedCondition = if (supportsCondition) condition else ""
        val finalAttrs = attributesMap.toMutableMap()
        if (supportsCondition && submittedCondition.isNotBlank()) {
            finalAttrs["condition"] = submittedCondition
        } else {
            finalAttrs.remove("condition")
        }
        if (supportsCondition && effectiveVisualAssessment != null && finalAttrs.size < 16) {
            val shouldRecordAudit = conditionMismatch.hasMismatch ||
                (submittedCondition.equals("New", ignoreCase = true) && effectiveVisualAssessment.looksBrandNew)
            if (shouldRecordAudit) {
                finalAttrs[ConditionWordingAudit.ATTR_VISUAL_AI_CHECK] =
                    ConditionWordingAudit.formatPersistedAuditNote(
                        visualCondition = effectiveVisualAssessment.detectedCondition,
                        selectedCondition = submittedCondition,
                        sellerOverrideNote = if (confirmConditionOverride) conditionOverrideNote else ""
                    )
            }
        }
        val combinedAttributes = MarketplaceCategories.applyToAttributes(
            attributes = finalAttrs,
            selection = categorySelection
        )
        val resolvedSafeZone = safeZoneName.ifBlank { recommendedSafeZones.firstOrNull()?.name.orEmpty() }
        val resolvedExpiry = when {
            existingListing == null -> Timestamp(Date(System.currentTimeMillis() + expiryDays * 86_400_000L))
            existingListing.effectiveStatusEnum() == ListingStatus.EXPIRED ->
                Timestamp(Date(System.currentTimeMillis() + expiryDays * 86_400_000L))
            else -> existingListing.expiresAt
                ?: Timestamp(Date(System.currentTimeMillis() + expiryDays * 86_400_000L))
        }
        val isHighRisk = moderationOutcome?.requiresHumanReview == true
        val effectiveStatus = if (isHighRisk) ListingStatus.PENDING else status
        val flagDetails = if (isHighRisk) {
            moderationOutcome.reasons.joinToString(" | ").ifBlank { moderationOutcome.summary }
        } else null
        val flagReason = if (flagDetails?.contains("prohibit", ignoreCase = true) == true ||
            flagDetails?.contains("weapon", ignoreCase = true) == true
        ) {
            ReportReason.PROHIBITED_ITEM
        } else {
            ReportReason.MISLEADING
        }

        val supportsCarry = CategoryAttributeRegistry.supportsCarryability(category, categorySelection)
        val resolvedCarryability = when {
            !supportsCarry -> CarryabilityTier.NONE
            carryability != CarryabilityTier.NONE -> carryability
            else -> CarryabilityEstimator.estimate(category, title, description, estimatedDimensions).first
        }
        val extras = PostListingExtras(
            carryability = resolvedCarryability,
            estimatedDimensions = if (supportsCarry) estimatedDimensions.trim().take(60) else "",
            garageSaleTag = garageSaleTag.trim().take(50),
            garageSaleWindow = garageSaleWindow.trim().take(40),
            availableCount = availableCount.coerceIn(1, 999)
        )

        if (existingListing != null) {
            val submitModExistingExtras = onSubmitModeratedExistingWithExtras
            val submitModExisting = onSubmitModeratedExisting
            val submitFull = onSubmitExistingWithMeta
            if (submitModExistingExtras != null) {
                submitModExistingExtras(
                    existingListing.id, title, description, category, parsedPrice, priceType,
                    locationName, combinedAttributes, parsedTags, effectiveStatus, capturedLat, capturedLon,
                    regionSelection, photoUrls.toList(), resolvedSafeZone, buyerProtectionEnabled,
                    submittedCondition, resolvedExpiry, flagDetails, flagReason, extras
                )
            } else if (submitModExisting != null) {
                submitModExisting(
                    existingListing.id, title, description, category, parsedPrice, priceType,
                    locationName, combinedAttributes, parsedTags, effectiveStatus, capturedLat, capturedLon,
                    regionSelection, photoUrls.toList(), resolvedSafeZone, buyerProtectionEnabled,
                    submittedCondition, resolvedExpiry, flagDetails, flagReason
                )
            } else if (submitFull != null) {
                submitFull(
                    existingListing.id, title, description, category, parsedPrice, priceType,
                    locationName, combinedAttributes, parsedTags, effectiveStatus, capturedLat, capturedLon,
                    regionSelection, photoUrls.toList(), resolvedSafeZone, buyerProtectionEnabled,
                    submittedCondition, resolvedExpiry
                )
            } else {
                onUpdateExisting(
                    existingListing.id, title, description, category, parsedPrice, priceType,
                    locationName, combinedAttributes, parsedTags, effectiveStatus, capturedLat, capturedLon,
                    regionSelection, photoUrls.toList(), resolvedSafeZone, buyerProtectionEnabled
                )
            }
        } else {
            onClearDraft()
            val submitModNewExtras = onSubmitModeratedNewWithExtras
            val submitModNew = onSubmitModeratedNew
            val submitNewFull = onSubmitNewWithMeta
            if (submitModNewExtras != null) {
                submitModNewExtras(
                    title, description, category, parsedPrice, priceType, locationName,
                    combinedAttributes, parsedTags, selectedTier, forceOneTime, capturedLat, capturedLon,
                    regionSelection, photoUrls.toList(), resolvedSafeZone, buyerProtectionEnabled,
                    submittedCondition, resolvedExpiry, effectiveStatus, flagDetails, flagReason, extras
                )
            } else if (submitModNew != null) {
                submitModNew(
                    title, description, category, parsedPrice, priceType, locationName,
                    combinedAttributes, parsedTags, selectedTier, forceOneTime, capturedLat, capturedLon,
                    regionSelection, photoUrls.toList(), resolvedSafeZone, buyerProtectionEnabled,
                    submittedCondition, resolvedExpiry, effectiveStatus, flagDetails, flagReason
                )
            } else if (submitNewFull != null) {
                submitNewFull(
                    title, description, category, parsedPrice, priceType, locationName,
                    combinedAttributes, parsedTags, selectedTier, forceOneTime, capturedLat, capturedLon,
                    regionSelection, photoUrls.toList(), resolvedSafeZone, buyerProtectionEnabled,
                    submittedCondition, resolvedExpiry
                )
            } else {
                onPublishNew(
                    title, description, category, parsedPrice, priceType, locationName,
                    combinedAttributes, parsedTags, selectedTier, forceOneTime, capturedLat, capturedLon,
                    regionSelection, photoUrls.toList(), resolvedSafeZone, buyerProtectionEnabled
                )
            }
        }
    }

    fun submitListing(forceOneTime: Boolean) {
        val evaluatorFromRef = onEvaluatePublishModerationFromRef
        val evaluator = onEvaluatePublishModeration
        if (evaluatorFromRef == null && evaluator == null) {
            dispatchListingSubmission(forceOneTime, null)
            return
        }
        if (isEvaluatingPublish) return
        scope.launch {
            isEvaluatingPublish = true
            try {
                val outcome = if (evaluatorFromRef != null) {
                    evaluatorFromRef(
                        photoUrls.firstOrNull(),
                        title,
                        description,
                        category,
                        parsedPrice,
                        activeCurrencyCode,
                        existingListing?.id,
                        condition,
                        conditionOverrideNote,
                        hasUnconfirmedVisualMismatch
                    )
                } else if (evaluator != null) {
                    val firstBmp = photoUrls.firstOrNull()?.let { MediaPickerUtils.decodeBitmapFromDataUri(it) }
                    evaluator.invoke(
                        title,
                        description,
                        category,
                        parsedPrice,
                        activeCurrencyCode,
                        existingListing?.id,
                        condition,
                        firstBmp,
                        conditionOverrideNote,
                        hasUnconfirmedVisualMismatch
                    )
                } else {
                    null
                }
                dispatchListingSubmission(forceOneTime, outcome)
            } finally {
                isEvaluatingPublish = false
            }
        }
    }

    val previewListing = remember(
        title, description, category, categorySelection, condition, parsedPrice, priceType,
        activeCurrencyCode, regionSelection, locationName, photoUrls.toList(), safeZoneName,
        buyerProtectionEnabled, carryability, estimatedDimensions, garageSaleTag, garageSaleWindow,
        availableCount, attributesMap.toMap()
    ) {
        val resolvedSafeZone = safeZoneName.ifBlank { recommendedSafeZones.firstOrNull()?.name.orEmpty() }
        val supportsCondPreview = CategoryAttributeRegistry.supportsProductCondition(category, categorySelection)
        val previewCond = if (supportsCondPreview) condition else ""
        val previewBaseAttrs = attributesMap.toMutableMap().apply {
            if (supportsCondPreview && previewCond.isNotBlank()) put("condition", previewCond)
            else remove("condition")
        }
        val previewAttrs = MarketplaceCategories.applyToAttributes(
            attributes = previewBaseAttrs,
            selection = categorySelection
        )
        Listing(
            id = existingListing?.id ?: "preview",
            sellerName = existingListing?.sellerName ?: "You",
            title = title.ifBlank { "Your Classified Title" },
            description = description.ifBlank { "Item details and pickup notes will appear here." },
            category = category.name,
            condition = previewCond,
            price = parsedPrice,
            priceType = priceType.name,
            currencyCode = activeCurrencyCode,
            locationName = locationName.ifBlank { regionSelection.locationName },
            countryCode = regionSelection.countryCode,
            countryName = activeCountryName,
            state = regionSelection.state,
            city = regionSelection.city,
            locality = regionSelection.locality,
            attributes = previewAttrs,
            photoUrls = photoUrls.toList(),
            safeZoneName = resolvedSafeZone,
            buyerProtectionEnabled = buyerProtectionEnabled,
            status = status.name,
            promotionTier = selectedTier.name,
            carryability = carryability.name,
            estimatedDimensions = estimatedDimensions,
            garageSaleTag = garageSaleTag,
            garageSaleWindow = garageSaleWindow,
            availableCount = availableCount,
            createdAt = existingListing?.createdAt ?: Timestamp.now()
        )
    }

    val stepCompleted = remember(
        photoUrls.size, categorySelection, titleInvalid, descInvalid, priceInvalid, locInvalid, canSubmit
    ) {
        listOf(
            photoUrls.isNotEmpty(),
            !categorySelection.isEmpty,
            !titleInvalid && !descInvalid && !priceInvalid,
            !locInvalid,
            canSubmit
        )
    }

    val autoFillFromCoverPhoto: () -> Unit = {
        val firstRef = photoUrls.firstOrNull()
        val analyzeFromRef = onAnalyzeCoverPhotoFromRef
        if (firstRef != null && analyzeFromRef != null) {
            aiPickerError = null
            analyzeFromRef(
                firstRef,
                title,
                description,
                category,
                categorySelection,
                regionSelection.countryCode,
                priceText,
                activeCurrencyCode,
                activeCurrencySymbol,
                activeCountryName
            )
        } else if (firstRef != null) {
            scope.launch {
                val bmp = MediaPickerUtils.decodeBitmapFromDataUri(firstRef)
                if (bmp != null) {
                    aiPickerError = null
                    triggerAiAnalysis(bmp, null)
                } else {
                    aiPickerError = "Unable to decode selected cover photo for AI analysis."
                }
            }
        }
    }

    val switchToFullWizardSmart: () -> Unit = {
        isQuickPost = false
        currentStep = stepCompleted.indexOfFirst { !it }.takeIf { it >= 0 } ?: 4
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditing) "Edit Listing" else "Post Listing",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
                Button(
                    onClick = {
                        if (!canSubmit) {
                            showValidationErrors = true
                            currentStep = if (titleInvalid || descInvalid || priceInvalid) 2 else 3
                        } else if (hasUnconfirmedVisualMismatch) {
                            showValidationErrors = true
                            isQuickPost = false
                            if (currentStep != 2 && currentStep != 4) {
                                currentStep = 2
                            }
                        } else if (existingListing == null && effectivePayOneTime) {
                            showOneTimeCheckoutDialog = true
                        } else {
                            submitListing(forceOneTime = false)
                        }
                    },
                    enabled = !isBusy && !isEvaluatingPublish,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp)
                        .height(52.dp)
                        .testTag("publish_listing_button")
                ) {
                    val localizedOneTime = selectedTier.localizedOneTimePriceLabel(activeCurrencyCode, regionSelection.countryCode)
                    Text(
                        text = when {
                            isEvaluatingPublish -> "Checking Safety..."
                            isBusy -> "Saving..."
                            isEditing -> "Save Changes"
                            selectedTier != PromotionTier.NONE && effectivePayOneTime ->
                                "Publish & Pay $localizedOneTime"
                            selectedTier != PromotionTier.NONE ->
                                "Publish & Boost (${selectedTier.creditCost} plan cr)"
                            else -> "Publish Listing"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!isEditing) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("post_mode_segmented_row")
                ) {
                    SegmentedButton(
                        selected = isQuickPost,
                        onClick = { isQuickPost = true },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("post_mode_quick")
                    ) {
                        Text("Quick Post")
                    }
                    SegmentedButton(
                        selected = !isQuickPost,
                        onClick = switchToFullWizardSmart,
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("post_mode_wizard")
                    ) {
                        Text("Full Wizard")
                    }
                }
            }

            if (!isEditing && !isQuickPost) {
                PostListingStepBar(
                    currentStep = currentStep,
                    stepCompleted = stepCompleted,
                    onSelectStep = { currentStep = it }
                )
            } else if (isEditing) {
                PostListingStepBar(
                    currentStep = currentStep,
                    stepCompleted = stepCompleted,
                    onSelectStep = { currentStep = it }
                )
            }

            if (!isEditing && duplicateFrom == null && !draftDismissed && initialDraft != null && initialDraft.hasContent && title.isBlank() && description.isBlank() && photoUrls.isEmpty()) {
                ListingDraftBanner(
                    draft = initialDraft,
                    onResumeDraft = { applyDraft(initialDraft) },
                    onDiscardDraft = {
                        draftDismissed = true
                        onClearDraft()
                    }
                )
            }

            if (isQuickPost && !isEditing) {
                QuickPostExpressCard(
                    photoUrls = photoUrls,
                    isEncodingPhotos = isEncodingPhotos,
                    photoPickerError = photoPickerError,
                    onAddPhotosClick = {
                        multiPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onRemovePhotoAt = { idx ->
                        if (idx in photoUrls.indices) {
                            photoUrls.removeAt(idx)
                            if (photoUrls.isEmpty()) {
                                lastAutoInspectedPhotoKey = null
                                onClearVisualCondition()
                                onClearPhotoAssistance()
                            }
                        }
                    },
                    category = category,
                    onSelectCategory = { picked ->
                        category = picked
                        categorySelection = CategorySelection.defaultFor(picked)
                    },
                    title = title,
                    onTitleChange = { title = it },
                    titleInvalid = titleInvalid,
                    description = description,
                    onDescriptionChange = { description = it },
                    descInvalid = descInvalid,
                    priceType = priceType,
                    onSelectPriceType = { priceType = it },
                    priceText = priceText,
                    onPriceTextChange = { priceText = it },
                    priceInvalid = priceInvalid,
                    currencySymbol = activeCurrencySymbol,
                    locationName = locationName,
                    onLocationNameChange = { locationName = it },
                    locInvalid = locInvalid,
                    showValidationErrors = showValidationErrors,
                    onSwitchToFullWizard = switchToFullWizardSmart,
                    isAiLoading = aiAnalysisState is AiTaskState.Loading,
                    onAutoFillFromFirstPhoto = autoFillFromCoverPhoto,
                    onScanWithCameraClick = { showGuidedCamera = true }
                )
            } else {
            val reducedMotion = LocalReducedMotion.current
            val wizardHaptics = rememberAppHaptics()
            LaunchedEffect(currentStep) {
                if (currentStep > 0) wizardHaptics.tick()
            }
            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(animationSpec = tween(0)) togetherWith fadeOut(animationSpec = tween(0))
                    } else if (targetState > initialState) {
                        (slideInHorizontally(animationSpec = tween(220)) { it / 6 } + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(animationSpec = tween(180)) { -it / 6 } + fadeOut(tween(140)))
                    } else {
                        (slideInHorizontally(animationSpec = tween(220)) { -it / 6 } + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(animationSpec = tween(180)) { it / 6 } + fadeOut(tween(140)))
                    }
                },
                label = "post_listing_wizard_step"
            ) { animatedStep ->
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            when (animatedStep) {
                0 -> {
                    if (!isEditing && onBatchPublishSnapSplit != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Moving Out? Snap & Split (2–10 Photos)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Upload multiple household photos at once; Gemini groups them by item and runs Fair Market pricing in one batch.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = { showSnapSplitDialog = true },
                                    modifier = Modifier.testTag("open_snap_split_button")
                                ) {
                                    Text("Batch")
                                }
                            }
                        }
                    }

                    PostListingPhotosCard(
                        photoUrls = photoUrls,
                        isEncodingPhotos = isEncodingPhotos,
                        photoPickerError = photoPickerError,
                        isAiLoading = aiAnalysisState is AiTaskState.Loading,
                        onAddPhotosClick = {
                            multiPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onRemovePhotoAt = { idx ->
                            if (idx in photoUrls.indices) {
                                photoUrls.removeAt(idx)
                                if (photoUrls.isEmpty()) {
                                    lastAutoInspectedPhotoKey = null
                                    onClearVisualCondition()
                                    onClearPhotoAssistance()
                                }
                            }
                        },
                        onMovePhotoLeft = { idx -> movePhoto(idx, idx - 1) },
                        onMovePhotoRight = { idx -> movePhoto(idx, idx + 1) },
                        onSetCoverPhoto = { idx -> movePhoto(idx, 0) },
                        onAutoFillFromFirstPhoto = autoFillFromCoverPhoto,
                        visualConditionState = visualConditionState,
                        currentCondition = condition,
                        onInspectPhotoConditionClick = { triggerVisualConditionCheck(forceReInspect = true) },
                        onApplyDetectedCondition = { detected ->
                            condition = detected
                            attributesMap["condition"] = detected
                            confirmConditionOverride = false
                        },
                        onDevicePhotoReports = onDevicePhotoReports,
                        photoAssistanceState = photoAssistanceState,
                        onCheckPhotoQualityClick = {
                            onAnalyzeListingPhotos(photoUrls.toList(), category, title)
                        },
                        onScanWithCameraClick = { showGuidedCamera = true }
                    )

                    PostListingAiCopilotCard(
                        activeCurrencyCode = activeCurrencyCode,
                        countryCode = regionSelection.countryCode,
                        aiPickerError = aiPickerError,
                        aiAnalysisState = aiAnalysisState,
                        onScoreDraftClick = {
                            aiPickerError = null
                            triggerAiAnalysis(null, null)
                        },
                        onAnalyzePhotoClick = {
                            aiPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onAnalyzePdfClick = {
                            aiDocLauncher.launch(arrayOf("application/pdf", "text/plain"))
                        },
                        onApplyResult = { result ->
                            if (result.suggestedTitle.isNotBlank()) title = result.suggestedTitle.take(100)
                            if (result.suggestedDescription.isNotBlank()) description = result.suggestedDescription.take(1000)
                            if (category != result.suggestedCategory) {
                                category = result.suggestedCategory
                                categorySelection = CategorySelection.defaultFor(result.suggestedCategory)
                                attributesMap.clear()
                            }
                            if (result.suggestedTags.isNotEmpty()) {
                                tagsText = result.suggestedTags.joinToString(", ")
                            }
                            if (result.detectedCondition.isNotBlank()) {
                                if (CategoryAttributeRegistry.supportsProductCondition(category, categorySelection)) {
                                    condition = result.detectedCondition
                                    attributesMap["condition"] = result.detectedCondition
                                    confirmConditionOverride = false
                                }
                            }
                            applyExtraAiFields(
                                result.extractedSpecs,
                                result.suggestedCarryability,
                                result.estimatedDimensions
                            )
                        },
                        onClearAiAnalysis = onClearAiAnalysis,
                        currentTitle = title,
                        currentDescription = description,
                        currentCategory = category,
                        currentCondition = condition,
                        currentTagsText = tagsText,
                        onApplySelectedFields = { selTitle, selDesc, selCat, selTags, selCond ->
                            if (!selTitle.isNullOrBlank()) title = selTitle.take(100)
                            if (!selDesc.isNullOrBlank()) description = selDesc.take(1000)
                            if (selCat != null && category != selCat) {
                                category = selCat
                                categorySelection = CategorySelection.defaultFor(selCat)
                                attributesMap.clear()
                            }
                            if (!selTags.isNullOrEmpty()) {
                                tagsText = selTags.joinToString(", ")
                            }
                            if (!selCond.isNullOrBlank()) {
                                if (CategoryAttributeRegistry.supportsProductCondition(category, categorySelection)) {
                                    condition = selCond
                                    attributesMap["condition"] = selCond
                                    confirmConditionOverride = false
                                }
                            }
                        },
                        onApplyExtraAiFields = ::applyExtraAiFields
                    )
                }

                1 -> {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("2. Choose Category", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Select main category, subcategory, and specific item type so buyers can filter accurately.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            CategoryFormSelector(
                                selection = categorySelection,
                                onSelectionChange = { nextSelection ->
                                    val prevSelection = categorySelection
                                    categorySelection = nextSelection
                                    val nextLegacy = nextSelection.resolvedListingCategory
                                    val prevKeys = CategoryAttributeRegistry.fieldsFor(
                                        prevSelection,
                                        regionSelection.countryCode,
                                        category
                                    ).map { it.key }.toSet()
                                    val nextKeys = CategoryAttributeRegistry.fieldsFor(
                                        nextSelection,
                                        regionSelection.countryCode,
                                        nextLegacy
                                    ).map { it.key }.toSet()
                                    if (category != nextLegacy ||
                                        !prevSelection.level1.equals(nextSelection.level1, ignoreCase = true) ||
                                        !prevSelection.level2.equals(nextSelection.level2, ignoreCase = true)
                                    ) {
                                        (prevKeys - nextKeys).forEach { attributesMap.remove(it) }
                                    }
                                    category = nextLegacy
                                    if (!CategoryAttributeRegistry.supportsProductCondition(nextLegacy, nextSelection)) {
                                        condition = ""
                                        attributesMap.remove("condition")
                                        confirmConditionOverride = false
                                    }
                                },
                                countryCode = regionSelection.countryCode
                            )
                        }
                    }
                }

                2 -> {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("3. Listing Details & Price", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(
                                value = title,
                                onValueChange = { if (it.length <= 100) title = it },
                                label = { Text("Headline (min 3 chars)") },
                                placeholder = { Text("e.g. Vintage Walnut Desk or Weekend Handyman") },
                                isError = showValidationErrors && titleInvalid,
                                supportingText = if (showValidationErrors && titleInvalid) {
                                    { Text("Enter at least 3 characters") }
                                } else null,
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("post_title_input")
                            )
                            OutlinedTextField(
                                value = description,
                                onValueChange = { if (it.length <= 1000) description = it },
                                label = { Text("Description (min 5 chars)") },
                                placeholder = { Text("Describe condition, scope, pickup or schedule details...") },
                                isError = showValidationErrors && descInvalid,
                                supportingText = if (showValidationErrors && descInvalid) {
                                    { Text("Enter at least 5 characters") }
                                } else null,
                                minLines = 3,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("post_description_input")
                            )
                            val priceGuidance = remember(
                                category,
                                activeCurrencyCode,
                                categorySelection.level2,
                                condition,
                                existingListing?.id,
                                comparablePriceGuidanceFor
                            ) {
                                comparablePriceGuidanceFor?.invoke(
                                    category,
                                    activeCurrencyCode,
                                    categorySelection.level2,
                                    condition,
                                    existingListing?.id
                                )
                            }
                            fun triggerFairPriceValuation(
                                titleOverride: String = title,
                                descOverride: String = description,
                                condOverride: String = condition
                            ) {
                                val compSummary = if (priceGuidance != null && priceGuidance.isReliable && priceGuidance.medianPrice != null) {
                                    "Median ${MarketplaceRegions.formatCurrencyAmount(priceGuidance.medianPrice, priceGuidance.currencyCode, regionSelection.countryCode)} across ${priceGuidance.sampleCount} local listings"
                                } else ""
                                val fromRefs = onEstimateItemFairPriceFromRefs
                                if (fromRefs != null) {
                                    fromRefs(
                                        titleOverride,
                                        descOverride,
                                        category,
                                        condOverride,
                                        locationName,
                                        activeCountryName,
                                        activeCurrencyCode,
                                        activeCurrencySymbol,
                                        photoUrls.take(3),
                                        compSummary
                                    )
                                } else {
                                    scope.launch {
                                        val decodedBitmaps = photoUrls.take(3).mapNotNull { ref ->
                                            MediaPickerUtils.decodeBitmapFromDataUri(ref)
                                        }
                                        onEstimateItemFairPrice(
                                            titleOverride,
                                            descOverride,
                                            category,
                                            condOverride,
                                            locationName,
                                            activeCountryName,
                                            activeCurrencyCode,
                                            activeCurrencySymbol,
                                            decodedBitmaps,
                                            compSummary
                                        )
                                    }
                                }
                            }
                            if (onGenerateListingDescription != null) {
                                PostListingAiDescriptionCard(
                                    photoCount = photoUrls.size,
                                    hasDetails = title.isNotBlank() || description.isNotBlank(),
                                    hasExistingDescription = description.isNotBlank(),
                                    descriptionState = listingDescriptionState,
                                    onGenerateDescription = { tone, notes ->
                                        onGenerateListingDescription(
                                            title,
                                            description,
                                            notes,
                                            category,
                                            categorySelection,
                                            condition,
                                            tone,
                                            regionSelection.countryCode,
                                            activeCountryName,
                                            activeCurrencyCode,
                                            photoUrls.take(3)
                                        )
                                    },
                                    onApplyDescriptionDraft = { draft, alsoEstimatePrice ->
                                        val nextTitle = if (draft.headline.isNotBlank()) draft.headline.take(100) else title
                                        val nextDesc = if (draft.description.isNotBlank()) draft.description.take(1000) else description
                                        title = nextTitle
                                        description = nextDesc
                                        if (draft.suggestedTags.isNotEmpty()) {
                                            tagsText = (parsedTags + draft.suggestedTags)
                                                .map { it.trim() }
                                                .filter { it.isNotBlank() }
                                                .distinct()
                                                .take(8)
                                                .joinToString(", ")
                                        }
                                        var nextCond = condition
                                        if (draft.detectedCondition.isNotBlank() &&
                                            CategoryAttributeRegistry.supportsProductCondition(category, categorySelection)
                                        ) {
                                            nextCond = draft.detectedCondition
                                            condition = draft.detectedCondition
                                            attributesMap["condition"] = draft.detectedCondition
                                            confirmConditionOverride = false
                                        }
                                        applyExtraAiFields(
                                            draft.extractedSpecs,
                                            CarryabilityTier.NONE,
                                            ""
                                        )
                                        if (alsoEstimatePrice) {
                                            if (priceType == PriceType.FREE) {
                                                priceType = PriceType.NEGOTIABLE
                                            }
                                            triggerFairPriceValuation(
                                                titleOverride = nextTitle,
                                                descOverride = nextDesc,
                                                condOverride = nextCond
                                            )
                                        }
                                    },
                                    onClearDescription = onClearListingDescription
                                )
                            }
                            Text(
                                text = if (category == ListingCategory.SERVICES) "Quote & Rate Format" else "Price Format",
                                style = MaterialTheme.typography.labelLarge
                            )
                            if (category == ListingCategory.SERVICES) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Services use a Request Quote flow — clients send a job description, preferred date & photo so you can reply with an itemized quote.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PriceType.entries.forEach { pt ->
                                    FilterChip(
                                        selected = priceType == pt,
                                        onClick = { priceType = pt },
                                        label = { Text(pt.label) }
                                    )
                                }
                            }
                            if (priceType != PriceType.FREE) {
                                OutlinedTextField(
                                    value = priceText,
                                    onValueChange = { priceText = sanitizeDecimalInput(it) },
                                    label = {
                                        Text(
                                            if (category == ListingCategory.SERVICES) {
                                                "Starting Rate / Estimate ($activeCurrencySymbol · $activeCurrencyCode)"
                                            } else {
                                                "Price ($activeCurrencySymbol · $activeCurrencyCode)"
                                            }
                                        )
                                    },
                                    placeholder = { Text("e.g. 45") },
                                    isError = showValidationErrors && priceInvalid,
                                    supportingText = if (showValidationErrors && priceInvalid) {
                                        { Text("Enter price > ${activeCurrencySymbol}0") }
                                    } else null,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("post_price_input")
                                )
                                if (priceGuidance != null) {
                                    ComparablePriceGuidanceCard(
                                        guidance = priceGuidance,
                                        countryCode = regionSelection.countryCode,
                                        onUseMedianPrice = { suggestedMed ->
                                            priceText = formatEditablePrice(suggestedMed)
                                        }
                                    )
                                }
                                PostListingAiValuationCard(
                                    photoCount = photoUrls.size,
                                    hasDetails = title.isNotBlank() || description.isNotBlank(),
                                    currencyCode = activeCurrencyCode,
                                    countryCode = regionSelection.countryCode,
                                    valuationState = itemValuationState,
                                    onEstimatePriceClick = { triggerFairPriceValuation() },
                                    onApplySuggestedPrice = { suggested ->
                                        priceText = formatEditablePrice(suggested)
                                    },
                                    onClearValuation = onClearItemValuation
                                )
                            }
                        }
                    }

                    PostListingAttributesAndSeoSection(
                        category = category,
                        attributesMap = attributesMap,
                        title = title,
                        tagsText = tagsText,
                        onTagsTextChange = { tagsText = it },
                        parsedTags = parsedTags,
                        isEditing = isEditing,
                        countryCode = regionSelection.countryCode,
                        categorySelection = categorySelection,
                        condition = condition,
                        onConditionChange = { condition = it },
                        visualAssessment = effectiveVisualAssessment,
                        conditionMismatch = conditionMismatch,
                        confirmConditionOverride = confirmConditionOverride,
                        conditionOverrideNote = conditionOverrideNote,
                        onToggleConditionOverride = { confirmConditionOverride = it },
                        onConditionOverrideNoteChange = { conditionOverrideNote = it },
                        onApplyVisualCondition = { detected ->
                            condition = detected
                            attributesMap["condition"] = detected
                            confirmConditionOverride = false
                        },
                        showValidationHighlight = showValidationErrors,
                        description = description,
                        carryability = carryability,
                        onCarryabilityChange = { carryability = it },
                        estimatedDimensions = estimatedDimensions,
                        onEstimatedDimensionsChange = { estimatedDimensions = it },
                        availableCount = availableCount,
                        onAvailableCountChange = { availableCount = it.coerceIn(1, 999) },
                        garageSaleTag = garageSaleTag,
                        onGarageSaleTagChange = { garageSaleTag = it },
                        garageSaleWindow = garageSaleWindow,
                        onGarageSaleWindowChange = { garageSaleWindow = it },
                        existingGarageSaleTags = existingGarageSaleTags
                    )
                }

                3 -> {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (isBusinessAccount) "4. Store Location & Pickup" else "4. Location & Safe Meetup",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (isBusinessAccount) {
                                    "Confirm your business region and store/office pickup address for buyers."
                                } else {
                                    "Choose country, state, city/town, and village or locality for local discovery."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            RegionFormSelector(
                                selection = regionSelection,
                                onSelectionChange = { next ->
                                    val countryChanged = !next.countryCode.equals(regionSelection.countryCode, ignoreCase = true)
                                    regionSelection = next
                                    if (next.locationName.isNotBlank()) {
                                        locationName = next.locationName
                                    }
                                    if (countryChanged && !categorySelection.isEmpty) {
                                        categorySelection = MarketplaceCategories.normalizeSelection(
                                            level1 = categorySelection.level1,
                                            level2 = categorySelection.level2,
                                            level3 = categorySelection.level3,
                                            level4 = categorySelection.level4,
                                            countryCode = next.countryCode
                                        )
                                    }
                                }
                            )
                            OutlinedTextField(
                                value = locationName,
                                onValueChange = { if (it.length <= 80) locationName = it },
                                label = { Text("Village / Locality / Neighborhood Label") },
                                placeholder = { Text("Type custom village or street if not listed above") },
                                isError = showValidationErrors && locInvalid,
                                supportingText = if (showValidationErrors && locInvalid) {
                                    { Text("Required") }
                                } else null,
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("post_location_input")
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (LocationHelper.hasLocationPermission(context)) fetchGps()
                                        else permissionLauncher.launch(LocationHelper.LOCATION_PERMISSIONS)
                                    },
                                    enabled = !isLocatingGps,
                                    modifier = Modifier.testTag("post_use_gps_button")
                                ) {
                                    if (isLocatingGps) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isLocatingGps) "Getting GPS..." else "Auto-Fill with GPS")
                                }
                                if (capturedLat != null && capturedLon != null) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        shape = RoundedCornerShape(50),
                                        onClick = {
                                            capturedLat = null
                                            capturedLon = null
                                            gpsStatusMessage = null
                                        }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "GPS pinned",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Icon(
                                                Icons.Filled.Close,
                                                contentDescription = "Clear GPS coordinates",
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            gpsStatusMessage?.let { msg ->
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    PostListingSafeMeetupCard(
                        recommendedSafeZones = recommendedSafeZones,
                        safeZoneName = safeZoneName,
                        onSafeZoneNameChange = { safeZoneName = it },
                        buyerProtectionEnabled = buyerProtectionEnabled,
                        onBuyerProtectionChange = { buyerProtectionEnabled = it },
                        isBusinessAccount = isBusinessAccount,
                        businessAddress = businessAddress,
                        businessHours = businessHours
                    )
                }

                4 -> {
                    PostListingPreviewAndSafetyCard(
                        previewListing = previewListing,
                        showExpirySelector = existingListing == null ||
                            existingListing.expiresAt == null ||
                            existingListing.effectiveStatusEnum() == ListingStatus.EXPIRED,
                        expiryDays = expiryDays,
                        onSelectExpiryDays = { expiryDays = it },
                        safetyState = listingSafetyState,
                        onRunSafetyCheck = {
                            val safetyFromRef = onCheckSafetyAndDuplicatesFromRef
                            if (safetyFromRef != null) {
                                safetyFromRef(
                                    photoUrls.firstOrNull(),
                                    title, description, category, parsedPrice, activeCurrencyCode,
                                    existingListing?.id, condition, conditionOverrideNote
                                )
                            } else {
                                scope.launch {
                                    val firstBmp = photoUrls.firstOrNull()?.let { MediaPickerUtils.decodeBitmapFromDataUri(it) }
                                    val runWithPhoto = onCheckSafetyAndDuplicatesWithPhoto
                                    if (runWithPhoto != null) {
                                        runWithPhoto(
                                            title, description, category, parsedPrice, activeCurrencyCode,
                                            existingListing?.id, condition, firstBmp, conditionOverrideNote
                                        )
                                    } else {
                                        onCheckSafetyAndDuplicates(
                                            title, description, category, parsedPrice, activeCurrencyCode, existingListing?.id
                                        )
                                    }
                                }
                            }
                        },
                        onClearSafetyCheck = onClearSafetyCheck,
                        conditionMismatch = conditionMismatch,
                        confirmConditionOverride = confirmConditionOverride,
                        conditionOverrideNote = conditionOverrideNote,
                        onApplyVisualCondition = { detected ->
                            condition = detected
                            attributesMap["condition"] = detected
                            confirmConditionOverride = false
                        },
                        onToggleConditionOverride = { confirmConditionOverride = it },
                        onConditionOverrideNoteChange = { conditionOverrideNote = it },
                        showValidationHighlight = showValidationErrors
                    )

                    PostListingPlacementAndStatusSection(
                        isEditing = isEditing,
                        activePlan = activePlan,
                        availablePromoCredits = availablePromoCredits,
                        activeCurrencyCode = activeCurrencyCode,
                        regionSelection = regionSelection,
                        selectedTier = selectedTier,
                        effectivePayOneTime = effectivePayOneTime,
                        onSelectTier = { tier, payOneTime ->
                            selectedTier = tier
                            payOneTimeExtra = payOneTime
                        },
                        onSelectPayOneTime = { payOneTimeExtra = it },
                        status = status,
                        onSelectStatus = { status = it }
                    )
                }
            }
            }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (currentStep > 0) {
                    OutlinedButton(
                        onClick = { currentStep = (currentStep - 1).coerceAtLeast(0) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wizard_prev_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Previous")
                    }
                }
                if (currentStep < POST_LISTING_WIZARD_STEPS.lastIndex) {
                    Button(
                        onClick = { currentStep = (currentStep + 1).coerceAtMost(POST_LISTING_WIZARD_STEPS.lastIndex) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wizard_next_button")
                    ) {
                        Text("Next: ${POST_LISTING_WIZARD_STEPS[currentStep + 1]}")
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showOneTimeCheckoutDialog) {
        OneTimeBoostCheckoutDialog(
            title = title,
            selectedTier = selectedTier,
            activeCurrencyCode = activeCurrencyCode,
            countryCode = regionSelection.countryCode,
            onDismiss = { showOneTimeCheckoutDialog = false },
            onConfirm = {
                showOneTimeCheckoutDialog = false
                submitListing(forceOneTime = true)
            }
        )
    }

    if (showSnapSplitDialog && onBatchPublishSnapSplit != null) {
        SnapSplitDeclutterDialog(
            snapSplitState = snapSplitState,
            activeCountryName = activeCountryName,
            countryCode = regionSelection.countryCode,
            activeCurrencyCode = activeCurrencyCode,
            activeCurrencySymbol = activeCurrencySymbol,
            locationLabel = locationName.ifBlank { regionSelection.locationName },
            onDismiss = { showSnapSplitDialog = false },
            onRunSnapAndSplit = onRunSnapAndSplit,
            onRunSnapAndSplitFromRefs = onRunSnapAndSplitFromRefs,
            onClearSnapSplit = onClearSnapSplit,
            onApplySingleDraftToForm = { req ->
                title = req.title
                description = req.description
                category = req.category
                categorySelection = CategorySelection.defaultFor(req.category)
                condition = req.condition
                priceType = if (req.price <= 0.0) PriceType.FREE else PriceType.NEGOTIABLE
                priceText = if (req.price > 0.0) formatEditablePrice(req.price) else ""
                photoUrls.clear()
                photoUrls.addAll(req.photoUrls.take(5))
                attributesMap.clear()
                req.extractedSpecs.forEach { (k, v) ->
                    if (attributesMap.size < 16) attributesMap[k] = v
                }
                if (req.condition.isNotBlank()) attributesMap["condition"] = req.condition
                tagsText = req.tags.joinToString(", ")
                carryability = req.carryability
                estimatedDimensions = req.estimatedDimensions
                garageSaleTag = req.garageSaleTag
                garageSaleWindow = req.garageSaleWindow
                currentStep = 2
            },
            onBatchPublishDrafts = { requests ->
                val resolvedSafeZone = safeZoneName.ifBlank { recommendedSafeZones.firstOrNull()?.name.orEmpty() }
                onBatchPublishSnapSplit(
                    requests,
                    locationName.ifBlank { regionSelection.locationName },
                    capturedLat,
                    capturedLon,
                    regionSelection,
                    resolvedSafeZone,
                    buyerProtectionEnabled
                )
            }
        )
    }

    if (showGuidedCamera) {
        GuidedCameraScannerSheet(
            remainingSlots = (5 - photoUrls.size).coerceAtLeast(0),
            onCapturedPhoto = { capturedUri, autoAnalyzeTag ->
                scope.launch {
                    isEncodingPhotos = true
                    photoPickerError = null
                    try {
                        if (photoUrls.size < 5) {
                            MediaPickerUtils.encodeCompressedPhotoDataUri(context, capturedUri)
                                .onSuccess { encoded ->
                                    if (encoded !in photoUrls) {
                                        if (autoAnalyzeTag && photoUrls.isEmpty()) {
                                            photoUrls.add(0, encoded)
                                        } else {
                                            photoUrls.add(encoded)
                                        }
                                    }
                                    if (autoAnalyzeTag) {
                                        val bmp = MediaPickerUtils.decodeBitmapFromDataUri(encoded)
                                        triggerAiAnalysis(bmp, null)
                                    }
                                }
                                .onFailure { err ->
                                    photoPickerError = err.localizedMessage ?: "Could not process captured photo."
                                }
                        }
                    } finally {
                        isEncodingPhotos = false
                        // Clean up raw camera temp file from cacheDir after WebP compression & EXIF stripping.
                        if (capturedUri.scheme == "file") {
                            capturedUri.path?.let { path ->
                                val f = java.io.File(path)
                                if (f.name.startsWith("guided_capture_") && f.exists()) {
                                    runCatching { f.delete() }
                                }
                            }
                        }
                    }
                }
            },
            onFallbackToPicker = {
                multiPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onDismiss = { showGuidedCamera = false }
        )
    }
}

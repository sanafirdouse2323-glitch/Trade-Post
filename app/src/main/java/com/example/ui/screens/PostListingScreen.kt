package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ai.AiListingAnalysis
import com.example.ai.LoadedDocumentBytes
import com.example.ai.MediaPickerUtils
import com.example.location.LocationHelper
import com.example.model.CategorySelection
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.model.ListingStatus
import com.example.model.MarketplaceCategories
import com.example.model.MarketplaceRegions
import com.example.model.MonetizationPlan
import com.example.model.PriceType
import com.example.model.PromotionTier
import com.example.model.formatEditablePrice
import com.example.model.sanitizeDecimalInput
import com.example.model.toSeoSlug
import com.example.ui.components.CategoryFormSelector
import com.example.ui.components.RegionFormSelector
import com.example.ui.components.RegionSelection
import com.example.ui.components.SeoPreviewCard
import com.example.ui.state.AiTaskState
import kotlinx.coroutines.launch
import java.util.Locale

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
    duplicateFrom: Listing? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val isEditing = existingListing != null
    val seedListing = existingListing ?: duplicateFrom
    val editKey = Triple(existingListing?.id, duplicateFrom?.id, existingListing != null)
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
            MarketplaceRegions.findCountry(regionSelection.countryCode)?.name ?: "Germany"
        }
    }

    val photoUrls = remember(editKey) {
        mutableStateListOf<String>().apply {
            seedListing?.photoUrls?.let { addAll(it) }
        }
    }
    var isEncodingPhotos by remember { mutableStateOf(false) }
    var photoPickerError by remember { mutableStateOf<String?>(null) }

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
        mutableStateOf(seedListing?.safeZoneName ?: "")
    }
    var buyerProtectionEnabled by remember(editKey) {
        mutableStateOf(seedListing?.buyerProtectionEnabled ?: true)
    }

    var tagsText by remember(editKey) {
        mutableStateOf(seedListing?.tags?.joinToString(", ") ?: "")
    }
    var selectedTier by remember { mutableStateOf(PromotionTier.NONE) }
    var payOneTimeExtra by remember { mutableStateOf(false) }
    var showOneTimeCheckoutDialog by remember { mutableStateOf(false) }
    var status by remember(editKey) {
        mutableStateOf(existingListing?.statusEnum ?: ListingStatus.ACTIVE)
    }

    val attributesMap = remember(editKey) {
        mutableStateMapOf<String, String>().apply {
            seedListing?.displayAttributes?.let { putAll(it) }
        }
    }

    var showValidationErrors by remember { mutableStateOf(false) }

    fun fetchGps() {
        if (isLocatingGps) return
        scope.launch {
            isLocatingGps = true
            gpsStatusMessage = null
            try {
                val res = LocationHelper.fetchCurrentLocation(context)
                res.onSuccess { loc ->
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
                                if (encoded !in photoUrls) {
                                    photoUrls.add(encoded)
                                }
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

    var aiPickerError by remember { mutableStateOf<String?>(null) }
    val aiPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                MediaPickerUtils.loadScaledBitmap(context, uri)
                    .onSuccess { bmp ->
                        aiPickerError = null
                        onAiAnalyzeListing(
                            title,
                            description,
                            category,
                            priceText,
                            activeCurrencyCode,
                            activeCurrencySymbol,
                            activeCountryName,
                            bmp,
                            null
                        )
                    }.onFailure { err ->
                        aiPickerError = err.localizedMessage
                    }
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
                        onAiAnalyzeListing(
                            title,
                            description,
                            category,
                            priceText,
                            activeCurrencyCode,
                            activeCurrencySymbol,
                            activeCountryName,
                            null,
                            doc
                        )
                    }.onFailure { err ->
                        aiPickerError = err.localizedMessage
                    }
            }
        }
    }

    val parsedTags = tagsText.split(",").map { it.trim().take(40) }.filter { it.isNotEmpty() }.take(8)
    val parsedPrice = if (priceType == PriceType.FREE) 0.0 else (priceText.toDoubleOrNull() ?: 0.0)
    val titleInvalid = title.trim().length < 3
    val descInvalid = description.trim().length < 5
    val locInvalid = locationName.trim().length < 2
    val priceInvalid = priceType != PriceType.FREE && parsedPrice <= 0.0
    val canSubmit = !titleInvalid && !descInvalid && !locInvalid && !priceInvalid

    val effectivePayOneTime = selectedTier != PromotionTier.NONE &&
        (payOneTimeExtra || availablePromoCredits < selectedTier.creditCost)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditing) "Edit Listing" else "Post New Classified",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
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
                            return@Button
                        }
                        val combinedAttributes = MarketplaceCategories.applyToAttributes(
                            attributes = attributesMap.toMap(),
                            selection = categorySelection
                        )
                        if (existingListing != null) {
                            onUpdateExisting(
                                existingListing.id,
                                title,
                                description,
                                category,
                                parsedPrice,
                                priceType,
                                locationName,
                                combinedAttributes,
                                parsedTags,
                                status,
                                capturedLat,
                                capturedLon,
                                regionSelection,
                                photoUrls.toList(),
                                safeZoneName.ifBlank { recommendedSafeZones.firstOrNull()?.name.orEmpty() },
                                buyerProtectionEnabled
                            )
                        } else if (effectivePayOneTime) {
                            showOneTimeCheckoutDialog = true
                        } else {
                            onPublishNew(
                                title,
                                description,
                                category,
                                parsedPrice,
                                priceType,
                                locationName,
                                combinedAttributes,
                                parsedTags,
                                selectedTier,
                                false,
                                capturedLat,
                                capturedLon,
                                regionSelection,
                                photoUrls.toList(),
                                safeZoneName.ifBlank { recommendedSafeZones.firstOrNull()?.name.orEmpty() },
                                buyerProtectionEnabled
                            )
                        }
                    },
                    enabled = !isBusy,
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
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Multi-Photo Gallery Uploader (Photo-First Flow)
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Photos (${photoUrls.size}/5)", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Add up to 5 real photos — compressed cleanly with GPS EXIF stripped.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                multiPhotoLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isEncodingPhotos && photoUrls.size < 5,
                            modifier = Modifier.testTag("post_add_photos_button")
                        ) {
                            if (isEncodingPhotos) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isEncodingPhotos) "Adding..." else "Add Photos")
                        }
                    }

                    photoPickerError?.let { err ->
                        Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }

                    if (photoUrls.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            itemsIndexed(photoUrls) { index, photoRef ->
                                Box(modifier = Modifier.size(92.dp)) {
                                    AsyncImage(
                                        model = MediaPickerUtils.decodeDisplayModel(photoRef),
                                        contentDescription = "Listing photo ${index + 1}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(24.dp)
                                            .clickable { photoUrls.removeAt(index) }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = "Remove photo",
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                scope.launch {
                                    val firstRef = photoUrls.firstOrNull() ?: return@launch
                                    val bmp = MediaPickerUtils.decodeBitmapFromDataUri(firstRef)
                                    if (bmp != null) {
                                        aiPickerError = null
                                        onAiAnalyzeListing(
                                            title,
                                            description,
                                            category,
                                            priceText,
                                            activeCurrencyCode,
                                            activeCurrencySymbol,
                                            activeCountryName,
                                            bmp,
                                            null
                                        )
                                    } else {
                                        aiPickerError = "Unable to decode selected cover photo for AI analysis."
                                    }
                                }
                            },
                            enabled = aiAnalysisState !is AiTaskState.Loading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("autofill_from_first_photo_button")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Auto-Fill Listing from 1st Photo")
                        }
                    }
                }
            }

            // AI Co-Pilot Card (Quality/Price Scorer + Photo/PDF Auto-Fill)
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("AI Listing Co-Pilot", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Auto-fill from a photo or PDF, or score your draft & pricing. Photos, PDFs, and draft text are sent to Gemini AI — avoid sensitive IDs or payment info.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = {
                                aiPickerError = null
                                onAiAnalyzeListing(
                                    title,
                                    description,
                                    category,
                                    priceText,
                                    activeCurrencyCode,
                                    activeCurrencySymbol,
                                    activeCountryName,
                                    null,
                                    null
                                )
                            },
                            enabled = aiAnalysisState !is AiTaskState.Loading
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Score & Check ($activeCurrencyCode)")
                        }
                        OutlinedButton(
                            onClick = {
                                aiPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            enabled = aiAnalysisState !is AiTaskState.Loading
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("From Photo")
                        }
                        OutlinedButton(
                            onClick = { aiDocLauncher.launch(arrayOf("application/pdf", "text/plain")) },
                            enabled = aiAnalysisState !is AiTaskState.Loading
                        ) {
                            Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("From PDF")
                        }
                    }

                    aiPickerError?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }

                    when (aiAnalysisState) {
                        is AiTaskState.Loading -> {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("Analyzing in $activeCurrencyCode with Gemini...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        is AiTaskState.Error -> {
                            Text(aiAnalysisState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        is AiTaskState.Success -> {
                            val result = aiAnalysisState.data
                            val suggestedPriceFormatted = MarketplaceRegions.formatCurrencyAmount(
                                amount = result.suggestedPrice,
                                currencyCode = result.currencyCode.ifBlank { activeCurrencyCode },
                                countryCode = regionSelection.countryCode
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Quality Score: ${result.score}/100",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = result.verdict,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.secondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (result.suggestedPrice > 0.0) {
                                        Text(
                                            text = "Suggested local price (${result.currencyCode.ifBlank { activeCurrencyCode }}): $suggestedPriceFormatted",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    result.tips.forEach { tip ->
                                        Text("• $tip", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                if (result.suggestedTitle.isNotBlank()) title = result.suggestedTitle.take(100)
                                                if (result.suggestedDescription.isNotBlank()) description = result.suggestedDescription.take(1000)
                                                if (category != result.suggestedCategory) {
                                                    category = result.suggestedCategory
                                                    categorySelection = CategorySelection.defaultFor(result.suggestedCategory)
                                                    attributesMap.clear()
                                                }
                                                if (result.suggestedPrice > 0.0) {
                                                    priceText = formatEditablePrice(result.suggestedPrice)
                                                }
                                                if (result.suggestedTags.isNotEmpty()) {
                                                    tagsText = result.suggestedTags.joinToString(", ")
                                                }
                                            }
                                        ) {
                                            Text("Apply Suggestions")
                                        }
                                        TextButton(onClick = onClearAiAnalysis) {
                                            Text("Dismiss")
                                        }
                                    }
                                }
                            }
                        }
                        else -> Unit
                    }
                }
            }

            // 1. Location & Currency (Country -> State -> City/Town -> Village/Locality Dropdowns)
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
                        text = "1. Location & Region",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Choose country, state, city/town, and village or locality before entering ad details.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    RegionFormSelector(
                        selection = regionSelection,
                        onSelectionChange = { next ->
                            regionSelection = next
                            if (next.locationName.isNotBlank()) {
                                locationName = next.locationName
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

                    // GPS Pin Row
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

            // 2. Cascading 4-Level Category Selector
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
                            categorySelection = nextSelection
                            val nextLegacy = nextSelection.resolvedListingCategory
                            if (category != nextLegacy) {
                                category = nextLegacy
                                attributesMap.clear()
                            }
                        }
                    )
                }
            }

            // 3. Core Details & Local Currency Price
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

                    Text("Price Format", style = MaterialTheme.typography.labelLarge)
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
                            label = { Text("Price ($activeCurrencySymbol · $activeCurrencyCode)") },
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
                    }
                }
            }

            // Safe Meetup Zone & Buyer Protection Escrow Settings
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text("Safe Meetup & Buyer Protection", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Pick a well-lit public Safe-Exchange Zone near you or type a preferred public venue.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        recommendedSafeZones.take(3).forEach { zone ->
                            val selected = safeZoneName == zone.name
                            FilterChip(
                                selected = selected,
                                onClick = { safeZoneName = zone.name },
                                label = { Text("${zone.name} (${zone.zoneType})", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = safeZoneName,
                        onValueChange = { if (it.length <= 100) safeZoneName = it },
                        label = { Text("Preferred Safe Meetup Zone") },
                        placeholder = { Text(recommendedSafeZones.firstOrNull()?.name ?: "Central Station / Police Safe Zone") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Safe-Meetup Order Tracking", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Coordinate public safe-zone handover & pay-on-pickup status tracking",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = buyerProtectionEnabled,
                            onCheckedChange = { buyerProtectionEnabled = it },
                            modifier = Modifier.testTag("post_escrow_switch")
                        )
                    }
                }
            }

            // Category-Specific Custom Fields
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
                        text = "4. ${category.shortLabel} Custom Fields",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Category attributes make your listing discoverable in filtered marketplace searches.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    category.customFields.forEach { field ->
                        if (field.options.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(field.label, style = MaterialTheme.typography.labelLarge)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    field.options.forEach { opt ->
                                        val selected = attributesMap[field.key] == opt
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                if (selected) attributesMap.remove(field.key)
                                                else attributesMap[field.key] = opt
                                            },
                                            label = { Text(opt) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        )
                                    }
                                }
                            }
                        } else {
                            OutlinedTextField(
                                value = attributesMap[field.key] ?: "",
                                onValueChange = { value ->
                                    if (value.length <= 100) {
                                        if (value.isBlank()) attributesMap.remove(field.key)
                                        else attributesMap[field.key] = value
                                    }
                                },
                                label = { Text(field.label) },
                                placeholder = { Text(field.placeholder) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // SEO Keywords & Slug Preview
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
                    Text("5. Search Tags & SEO Preview", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = tagsText,
                        onValueChange = { tagsText = it },
                        label = { Text("Search keywords (comma-separated)") },
                        placeholder = { Text("e.g. solid-oak, local-pickup, studio") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    SeoPreviewCard(
                        slugPrefix = "l",
                        slug = toSeoSlug(title.ifBlank { "your-listing-title" }),
                        title = title,
                        tags = parsedTags
                    )
                }
            }

            // Premium Placement (Plan Credit or One-Time Extra Payment)
            if (!isEditing) {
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("6. Premium Placement", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Active plan: ${activePlan.label} · Use plan credits or pay one-time extra",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "$availablePromoCredits cr",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        PromotionTier.entries.forEach { tier ->
                            val hasCredits = availablePromoCredits >= tier.creditCost
                            val isSelected = selectedTier == tier
                            Surface(
                                color = if (isSelected) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(14.dp),
                                onClick = {
                                    selectedTier = tier
                                    payOneTimeExtra = tier != PromotionTier.NONE && !hasCredits
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (tier != PromotionTier.NONE) {
                                                Icon(
                                                    imageVector = if (tier == PromotionTier.FEATURED_TOP) Icons.Filled.Star else Icons.Filled.Bolt,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.tertiary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Text(tier.label, style = MaterialTheme.typography.titleSmall)
                                        }
                                        Text(
                                            text = tier.localizedSummary(activeCurrencyCode, regionSelection.countryCode),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = if (tier == PromotionTier.NONE) "Free" else "${tier.creditCost} cr",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (tier != PromotionTier.NONE) {
                                            Text(
                                                text = "or ${tier.localizedOneTimePriceLabel(activeCurrencyCode, regionSelection.countryCode)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.tertiary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (selectedTier != PromotionTier.NONE) {
                            val hasCredits = availablePromoCredits >= selectedTier.creditCost
                            val localizedTierFee = selectedTier.localizedOneTimePriceLabel(activeCurrencyCode, regionSelection.countryCode)
                            Text(
                                text = "Payment Method for ${selectedTier.badgeText}",
                                style = MaterialTheme.typography.labelLarge
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = !effectivePayOneTime,
                                    enabled = hasCredits,
                                    onClick = { if (hasCredits) payOneTimeExtra = false },
                                    label = {
                                        Text(
                                            if (hasCredits) "Use Plan Credits (${selectedTier.creditCost} cr)"
                                            else "Plan Credits (Need ${selectedTier.creditCost} cr)"
                                        )
                                    }
                                )
                                FilterChip(
                                    selected = effectivePayOneTime,
                                    onClick = { payOneTimeExtra = true },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    label = { Text("Pay One-Time ($localizedTierFee)") }
                                )
                            }
                        }
                    }
                }
            } else {
                // Status Toggle when editing
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Listing Status", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(ListingStatus.ACTIVE, ListingStatus.RESERVED, ListingStatus.PAUSED, ListingStatus.SOLD).forEach { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(st.label) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showOneTimeCheckoutDialog) {
        val localizedFee = selectedTier.localizedOneTimePriceLabel(activeCurrencyCode, regionSelection.countryCode)
        AlertDialog(
            onDismissRequest = { showOneTimeCheckoutDialog = false },
            title = { Text("Publish & Request Paid Boost") },
            text = {
                Text(
                    "Publish \"${title.trim()}\" and log a ${selectedTier.label} boost request ($localizedFee $activeCurrencyCode) as Pending Payment Verification. Paid boosts activate once billing is confirmed."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showOneTimeCheckoutDialog = false
                        val combinedAttributes = MarketplaceCategories.applyToAttributes(
                            attributes = attributesMap.toMap(),
                            selection = categorySelection
                        )
                        onPublishNew(
                            title,
                            description,
                            category,
                            parsedPrice,
                            priceType,
                            locationName,
                            combinedAttributes,
                            parsedTags,
                            selectedTier,
                            true,
                            capturedLat,
                            capturedLon,
                            regionSelection,
                            photoUrls.toList(),
                            safeZoneName.ifBlank { recommendedSafeZones.firstOrNull()?.name.orEmpty() },
                            buyerProtectionEnabled
                        )
                    },
                    modifier = Modifier.testTag("confirm_one_time_publish_button")
                ) {
                    Text("Request Boost ($localizedFee) & Publish")
                }
            },
            dismissButton = {
                TextButton(onClick = { showOneTimeCheckoutDialog = false }) { Text("Cancel") }
            }
        )
    }
}

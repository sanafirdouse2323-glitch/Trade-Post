package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.ai.MediaPickerUtils
import com.example.ai.SnapSplitBatchResult
import com.example.ai.SnapSplitDraftItem
import com.example.model.CarryabilityTier
import com.example.model.ListingCategory
import com.example.model.MarketplaceRegions
import com.example.model.formatEditablePrice
import com.example.model.sanitizeDecimalInput
import com.example.ui.state.AiTaskState
import kotlinx.coroutines.launch

data class SnapSplitPublishRequest(
    val title: String,
    val description: String,
    val category: ListingCategory,
    val condition: String,
    val price: Double,
    val photoUrls: List<String>,
    val extractedSpecs: Map<String, String>,
    val tags: List<String>,
    val carryability: CarryabilityTier,
    val estimatedDimensions: String,
    val garageSaleTag: String,
    val garageSaleWindow: String
)

private data class EditableSnapDraft(
    val draftId: String,
    val selected: Boolean,
    val photoUrls: List<String>,
    val title: String,
    val description: String,
    val category: ListingCategory,
    val condition: String,
    val priceText: String,
    val quickSalePrice: Double,
    val fairMarketPrice: Double,
    val topConditionPrice: Double,
    val specs: Map<String, String>,
    val tags: List<String>,
    val carryability: CarryabilityTier,
    val estimatedDimensions: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SnapSplitDeclutterDialog(
    snapSplitState: AiTaskState<SnapSplitBatchResult>,
    activeCountryName: String,
    countryCode: String,
    activeCurrencyCode: String,
    activeCurrencySymbol: String,
    locationLabel: String,
    onDismiss: () -> Unit,
    onRunSnapAndSplit: (
        photoBitmaps: List<Bitmap>,
        countryName: String,
        currencyCode: String,
        currencySymbol: String,
        locationLabel: String
    ) -> Unit,
    onClearSnapSplit: () -> Unit,
    onApplySingleDraftToForm: (SnapSplitPublishRequest) -> Unit,
    onBatchPublishDrafts: suspend (List<SnapSplitPublishRequest>) -> Result<Int>,
    onRunSnapAndSplitFromRefs: ((
        photoRefs: List<String>,
        countryName: String,
        currencyCode: String,
        currencySymbol: String,
        locationLabel: String
    ) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val pickedPhotoDataUris = remember { mutableStateListOf<String>() }
    val pickedBitmaps = remember { mutableStateListOf<Bitmap>() }
    DisposableEffect(Unit) {
        onDispose {
            pickedBitmaps.forEach { if (!it.isRecycled) it.recycle() }
            pickedBitmaps.clear()
        }
    }
    var isEncodingPhotos by remember { mutableStateOf(false) }
    var pickerError by remember { mutableStateOf<String?>(null) }

    val editableDrafts = remember { mutableStateListOf<EditableSnapDraft>() }
    var linkAsGarageSale by remember { mutableStateOf(true) }
    var garageSaleTag by remember { mutableStateOf("Weekend Moving-Out Sale") }
    var garageSaleWindow by remember { mutableStateOf("Sat–Sun · 9am – 3pm") }
    var isPublishingBatch by remember { mutableStateOf(false) }
    var batchError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(snapSplitState) {
        val batch = (snapSplitState as? AiTaskState.Success)?.data
        if (batch != null) {
            editableDrafts.clear()
            batch.drafts.forEach { item: SnapSplitDraftItem ->
                val resolvedPhotos = item.photoIndices
                    .mapNotNull { idx -> pickedPhotoDataUris.getOrNull(idx) }
                    .distinct()
                    .ifEmpty { pickedPhotoDataUris.take(1) }
                editableDrafts.add(
                    EditableSnapDraft(
                        draftId = item.draftId,
                        selected = true,
                        photoUrls = resolvedPhotos,
                        title = item.title,
                        description = item.description,
                        category = item.category,
                        condition = item.condition,
                        priceText = formatEditablePrice(item.fairMarketPrice),
                        quickSalePrice = item.quickSalePrice,
                        fairMarketPrice = item.fairMarketPrice,
                        topConditionPrice = item.topConditionPrice,
                        specs = item.extractedSpecs,
                        tags = item.tags,
                        carryability = item.carryability,
                        estimatedDimensions = item.estimatedDimensions
                    )
                )
            }
        }
    }

    val multiDeclutterLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                isEncodingPhotos = true
                pickerError = null
                batchError = null
                val nextUris = mutableListOf<String>()
                val nextBmps = mutableListOf<Bitmap>()
                var failedCount = 0
                try {
                    val useRefs = onRunSnapAndSplitFromRefs != null
                    uris.take(10).forEachIndexed { idx, uri ->
                        if (useRefs) {
                            val dataUri = MediaPickerUtils.encodeCompressedPhotoDataUri(
                                context = context,
                                uri = uri,
                                isCoverThumbnail = idx == 0
                            ).getOrNull()
                            if (dataUri != null) {
                                nextUris.add(dataUri)
                            } else {
                                failedCount++
                            }
                        } else {
                            val bmp = MediaPickerUtils.loadScaledBitmap(context, uri).getOrNull()
                            if (bmp != null) {
                                val dataUri = runCatching {
                                    MediaPickerUtils.encodeBitmapToWebpDataUri(
                                        source = bmp,
                                        maxDim = if (idx == 0) 360 else 680,
                                        maxBytes = if (idx == 0) 26 * 1024 else 50 * 1024
                                    )
                                }.getOrNull()
                                if (dataUri != null) {
                                    nextBmps.add(bmp)
                                    nextUris.add(dataUri)
                                } else {
                                    if (!bmp.isRecycled) bmp.recycle()
                                    failedCount++
                                }
                            } else {
                                failedCount++
                            }
                        }
                    }
                    if (nextUris.isEmpty()) {
                        pickerError = "Could not load selected photos. Try JPG or PNG images."
                    } else {
                        if (failedCount > 0) {
                            pickerError = "$failedCount selected photo${if (failedCount == 1) "" else "s"} could not be loaded and ${if (failedCount == 1) "was" else "were"} skipped."
                        }
                        pickedPhotoDataUris.clear()
                        pickedPhotoDataUris.addAll(nextUris)
                        if (snapSplitState !is AiTaskState.Loading) {
                            pickedBitmaps.forEach { if (!it.isRecycled) it.recycle() }
                        }
                        pickedBitmaps.clear()
                        pickedBitmaps.addAll(nextBmps)
                        editableDrafts.clear()
                        if (onRunSnapAndSplitFromRefs != null) {
                            onRunSnapAndSplitFromRefs(
                                nextUris.toList(),
                                activeCountryName,
                                activeCurrencyCode,
                                activeCurrencySymbol,
                                locationLabel
                            )
                        } else {
                            onRunSnapAndSplit(
                                nextBmps.toList(),
                                activeCountryName,
                                activeCurrencyCode,
                                activeCurrencySymbol,
                                locationLabel
                            )
                        }
                    }
                } finally {
                    isEncodingPhotos = false
                }
            }
        }
    }

    BackHandler(enabled = !isPublishingBatch) {
        onClearSnapSplit()
        onDismiss()
    }

    Dialog(
        onDismissRequest = {
            if (!isPublishingBatch) {
                onClearSnapSplit()
                onDismiss()
            }
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.background,
            tonalElevation = 6.dp,
            modifier = Modifier
                .padding(12.dp)
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .imePadding()
                .testTag("snap_split_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = "Snap & Split Declutter",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Upload 2–10 photos · Gemini groups & prices each item",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                if (!isPublishingBatch) {
                                    onClearSnapSplit()
                                    onDismiss()
                                }
                            },
                            modifier = Modifier.testTag("close_snap_split_button")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Close Snap and Split")
                        }
                    }
                }
                HorizontalDivider()

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (pickedPhotoDataUris.isEmpty()) {
                                            "Select up to 10 household photos"
                                        } else {
                                            "${pickedPhotoDataUris.size} photos ready for AI grouping"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            multiDeclutterLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        enabled = !isEncodingPhotos && !isPublishingBatch && snapSplitState !is AiTaskState.Loading,
                                        modifier = Modifier.testTag("pick_snap_split_photos_button")
                                    ) {
                                        if (isEncodingPhotos) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        } else {
                                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (pickedPhotoDataUris.isEmpty()) "Pick Photos" else "Change Photos")
                                    }
                                }

                                if (pickedPhotoDataUris.isNotEmpty()) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        itemsIndexed(pickedPhotoDataUris, key = { idx, ref -> "${idx}_${ref.take(40)}" }) { idx, ref ->
                                            Box(modifier = Modifier.size(64.dp)) {
                                                AsyncImage(
                                                    model = MediaPickerUtils.decodeDisplayModel(ref),
                                                    contentDescription = "Selected batch photo ${idx + 1}",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                                                )
                                                Surface(
                                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                                    shape = RoundedCornerShape(6.dp),
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .padding(3.dp)
                                                ) {
                                                    Text(
                                                        text = "#${idx + 1}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (snapSplitState !is AiTaskState.Loading) {
                                        TextButton(
                                            onClick = {
                                                if (onRunSnapAndSplitFromRefs != null) {
                                                    onRunSnapAndSplitFromRefs(
                                                        pickedPhotoDataUris.toList(),
                                                        activeCountryName,
                                                        activeCurrencyCode,
                                                        activeCurrencySymbol,
                                                        locationLabel
                                                    )
                                                } else {
                                                    onRunSnapAndSplit(
                                                        pickedBitmaps.toList(),
                                                        activeCountryName,
                                                        activeCurrencyCode,
                                                        activeCurrencySymbol,
                                                        locationLabel
                                                    )
                                                }
                                            },
                                            modifier = Modifier.testTag("rerun_snap_split_button")
                                        ) {
                                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Re-run AI Grouping & Valuation")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    pickerError?.let { err ->
                        item {
                            Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }

                    when (snapSplitState) {
                        is AiTaskState.Loading -> {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.padding(16.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                        Column {
                                            Text(
                                                text = "Grouping items with Gemini...",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Detecting separate items, extracting specs, estimating carryability, and calculating Fair Market values.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        is AiTaskState.Error -> {
                            item {
                                Text(
                                    text = snapSplitState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        is AiTaskState.Success -> {
                            val summary = snapSplitState.data.summary
                            if (summary.isNotBlank()) {
                                item {
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                            }

                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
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
                                                Icon(
                                                    imageVector = Icons.Filled.Storefront,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                                Column {
                                                    Text(
                                                        text = "Link as Weekend Neighborhood Sale",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(
                                                        text = "Shoppers can browse all linked items together & make multi-item pickup bundles.",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Switch(
                                                checked = linkAsGarageSale,
                                                onCheckedChange = { linkAsGarageSale = it },
                                                modifier = Modifier.testTag("snap_split_garage_sale_switch")
                                            )
                                        }
                                        AnimatedVisibility(visible = linkAsGarageSale) {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedTextField(
                                                    value = garageSaleTag,
                                                    onValueChange = { if (it.length <= 50) garageSaleTag = it },
                                                    label = { Text("Sale Event Name") },
                                                    placeholder = { Text("e.g. Oak St Moving-Out Sale") },
                                                    singleLine = true,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                OutlinedTextField(
                                                    value = garageSaleWindow,
                                                    onValueChange = { if (it.length <= 40) garageSaleWindow = it },
                                                    label = { Text("Pickup Window") },
                                                    placeholder = { Text("e.g. Sat–Sun · 9am – 3pm") },
                                                    singleLine = true,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            itemsIndexed(editableDrafts, key = { _, d -> d.draftId }) { idx, draft ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            width = if (draft.selected) 1.5.dp else 1.dp,
                                            color = if (draft.selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .testTag("snap_split_draft_card_$idx")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Checkbox(
                                                checked = draft.selected,
                                                onCheckedChange = { checked ->
                                                    editableDrafts[idx] = draft.copy(selected = checked)
                                                },
                                                modifier = Modifier.testTag("snap_split_checkbox_$idx")
                                            )
                                            LazyRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                itemsIndexed(
                                                    items = draft.photoUrls,
                                                    key = { pIdx, ref -> "${pIdx}_${ref.length}_${ref.hashCode()}" }
                                                ) { pIdx, ref ->
                                                    AsyncImage(
                                                        model = MediaPickerUtils.decodeDisplayModel(ref),
                                                        contentDescription = "Draft ${idx + 1} photo ${pIdx + 1}",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .size(54.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                    )
                                                }
                                            }
                                            TextButton(
                                                onClick = {
                                                    val req = draft.toPublishRequest(
                                                        garageSaleTag = if (linkAsGarageSale) garageSaleTag.trim() else "",
                                                        garageSaleWindow = if (linkAsGarageSale) garageSaleWindow.trim() else ""
                                                    )
                                                    onApplySingleDraftToForm(req)
                                                    onClearSnapSplit()
                                                    onDismiss()
                                                },
                                                modifier = Modifier.testTag("snap_split_open_form_$idx")
                                            ) {
                                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Edit Full")
                                            }
                                        }

                                        OutlinedTextField(
                                            value = draft.title,
                                            onValueChange = { nextTitle ->
                                                if (nextTitle.length <= 100) {
                                                    editableDrafts[idx] = draft.copy(title = nextTitle)
                                                }
                                            },
                                            label = { Text("Item ${idx + 1} Title") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )

                                        OutlinedTextField(
                                            value = draft.priceText,
                                            onValueChange = { nextPrice ->
                                                editableDrafts[idx] = draft.copy(priceText = sanitizeDecimalInput(nextPrice))
                                            },
                                            label = { Text("Price ($activeCurrencySymbol · $activeCurrencyCode)") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )

                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf(
                                                "Quick" to draft.quickSalePrice,
                                                "Fair" to draft.fairMarketPrice,
                                                "Top" to draft.topConditionPrice
                                            ).filter { it.second > 0.0 }.forEach { (tierLabel, amt) ->
                                                val formatted = MarketplaceRegions.formatCurrencyAmount(amt, activeCurrencyCode, countryCode)
                                                val isActivePrice = draft.priceText == formatEditablePrice(amt)
                                                FilterChip(
                                                    selected = isActivePrice,
                                                    onClick = {
                                                        editableDrafts[idx] = draft.copy(priceText = formatEditablePrice(amt))
                                                    },
                                                    label = { Text("$tierLabel: $formatted", style = MaterialTheme.typography.labelSmall) }
                                                )
                                            }
                                        }

                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            ListingCategory.entries.forEach { cat ->
                                                FilterChip(
                                                    selected = draft.category == cat,
                                                    onClick = { editableDrafts[idx] = draft.copy(category = cat) },
                                                    label = { Text(cat.shortLabel, style = MaterialTheme.typography.labelSmall) }
                                                )
                                            }
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.LocalShipping,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = buildString {
                                                    append(draft.carryability.label)
                                                    if (draft.estimatedDimensions.isNotBlank()) {
                                                        append(" · ${draft.estimatedDimensions}")
                                                    }
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        if (draft.specs.isNotEmpty()) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                draft.specs.entries.take(6).forEach { (k, v) ->
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                                        shape = RoundedCornerShape(8.dp)
                                                    ) {
                                                        Text(
                                                            text = "${k.replaceFirstChar { it.uppercase() }}: $v",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "How Snap & Split works",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "1. Pick 2–10 photos from around your home or storage.",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Text(
                                            text = "2. Gemini groups angles of the same item, fills specs & transport size, and estimates Fair Market prices.",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Text(
                                            text = "3. Publish them together as individual listings — optionally linked to a Weekend Neighborhood Sale.",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                    }

                    batchError?.let { err ->
                        item {
                            Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }

                    item { Spacer(modifier = Modifier.height(8.dp)) }
                }

                // Bottom Action Bar
                val selectedRequests = editableDrafts
                    .filter { it.selected && it.title.trim().length >= 3 }
                    .map { draft ->
                        draft.toPublishRequest(
                            garageSaleTag = if (linkAsGarageSale) garageSaleTag.trim() else "",
                            garageSaleWindow = if (linkAsGarageSale) garageSaleWindow.trim() else ""
                        )
                    }

                if (editableDrafts.isNotEmpty()) {
                    HorizontalDivider()
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                if (selectedRequests.isEmpty() || isPublishingBatch) return@Button
                                scope.launch {
                                    isPublishingBatch = true
                                    batchError = null
                                    onBatchPublishDrafts(selectedRequests)
                                        .onSuccess {
                                            isPublishingBatch = false
                                            onClearSnapSplit()
                                            onDismiss()
                                        }
                                        .onFailure { err ->
                                            isPublishingBatch = false
                                            batchError = err.localizedMessage ?: "Failed to publish one or more drafts."
                                        }
                                }
                            },
                            enabled = selectedRequests.isNotEmpty() && !isPublishingBatch,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                                .height(50.dp)
                                .testTag("snap_split_publish_all_button")
                        ) {
                            if (isPublishingBatch) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Publishing ${selectedRequests.size} Listings...")
                            } else {
                                Icon(Icons.Filled.Publish, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Publish ${selectedRequests.size} Selected Listings")
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun EditableSnapDraft.toPublishRequest(
    garageSaleTag: String,
    garageSaleWindow: String
): SnapSplitPublishRequest {
    val parsedPrice = priceText.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }?.coerceAtMost(10_000_000.0)
        ?: fairMarketPrice.takeIf { it.isFinite() && it >= 0.0 }?.coerceAtMost(10_000_000.0)
        ?: 0.0
    return SnapSplitPublishRequest(
        title = title.trim().take(100),
        description = description.trim().ifBlank { "${title.trim()} in $condition condition." }.take(1000),
        category = category,
        condition = condition.ifBlank { "Good" },
        price = parsedPrice,
        photoUrls = photoUrls,
        extractedSpecs = specs,
        tags = tags,
        carryability = carryability,
        estimatedDimensions = estimatedDimensions.take(60),
        garageSaleTag = garageSaleTag.take(50),
        garageSaleWindow = garageSaleWindow.take(40)
    )
}

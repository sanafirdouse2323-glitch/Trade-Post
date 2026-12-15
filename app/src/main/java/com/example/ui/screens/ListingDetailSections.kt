package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.ai.MediaPickerUtils
import com.example.location.MapsLauncher
import com.example.model.CategoryInspectionChecklist
import com.example.model.EscrowOrder
import com.example.model.EscrowStatus
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.model.ListingComment
import com.example.model.ListingStatus
import com.example.model.MarketplaceRegions
import com.example.model.SafeMeetupZone
import com.example.model.formatEditablePrice
import com.example.model.sanitizeDecimalInput
import com.example.ui.components.BuyerProtectionBadge
import com.example.ui.components.categoryIcon
import com.example.ui.components.categoryTint
import com.example.ui.state.UiState
import com.example.util.QrCodeImage
import kotlinx.coroutines.launch

@Composable
fun ListingSearchAndCategoryBar(
    currentCategory: ListingCategory,
    onSearchJump: (String) -> Unit,
    onSelectCategoryJump: (ListingCategory?) -> Unit
) {
    var quickSearch by remember { mutableStateOf("") }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = quickSearch,
                onValueChange = { quickSearch = it },
                placeholder = { Text("Search marketplace from here...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (quickSearch.isNotBlank()) {
                        IconButton(onClick = { onSearchJump(quickSearch.trim()) }) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Run search")
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        if (quickSearch.isNotBlank()) onSearchJump(quickSearch.trim())
                    }
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("detail_search_input")
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(end = 4.dp)
            ) {
                item {
                    FilterChip(
                        selected = false,
                        onClick = { onSelectCategoryJump(null) },
                        label = { Text("All Ads", style = MaterialTheme.typography.labelSmall) }
                    )
                }
                items(ListingCategory.entries) { cat ->
                    FilterChip(
                        selected = cat == currentCategory,
                        onClick = { onSelectCategoryJump(cat) },
                        leadingIcon = {
                            Icon(categoryIcon(cat), contentDescription = null, modifier = Modifier.size(14.dp))
                        },
                        label = { Text(cat.shortLabel, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
    }
}

@Composable
fun ListingPhotoGalleryCard(
    listing: Listing,
    galleryPhotos: List<String> = emptyList(),
    onRequestPhotosInChat: () -> Unit
) {
    val photos = galleryPhotos.ifEmpty { listing.photoUrls }
    val tint = categoryTint(listing.categoryEnum)
    val scope = rememberCoroutineScope()
    var showZoomDialog by remember(listing.id) { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (photos.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(tint.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(
                            imageVector = categoryIcon(listing.categoryEnum),
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "No photos uploaded yet",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        OutlinedButton(onClick = onRequestPhotosInChat) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Request live photos in chat", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            } else {
                val pagerState = rememberPagerState(initialPage = 0, pageCount = { photos.size })
                val currentIdx = pagerState.currentPage.coerceIn(0, photos.lastIndex)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(238.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { showZoomDialog = true }
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        AsyncImage(
                            model = MediaPickerUtils.decodeDisplayModel(photos[page]),
                            contentDescription = "${listing.title} photo ${page + 1} of ${photos.size}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    if (photos.size > 1) {
                        Surface(
                            color = Color(0xA61C1917),
                            shape = CircleShape,
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(8.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    val prev = if (currentIdx == 0) photos.lastIndex else currentIdx - 1
                                    scope.launch { pagerState.animateScrollToPage(prev) }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("gallery_prev_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Previous photo",
                                    tint = Color.White
                                )
                            }
                        }

                        Surface(
                            color = Color(0xA61C1917),
                            shape = CircleShape,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(8.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    val next = if (currentIdx == photos.lastIndex) 0 else currentIdx + 1
                                    scope.launch { pagerState.animateScrollToPage(next) }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("gallery_next_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Next photo",
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    Surface(
                        color = Color(0xB81C1917),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                Icons.Filled.ZoomIn,
                                contentDescription = "Tap to zoom photo",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Zoom",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }

                    Surface(
                        color = Color(0xB81C1917),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "${currentIdx + 1} / ${photos.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                if (photos.size > 1) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(photos) { idx, photo ->
                            val isSelected = idx == currentIdx
                            AsyncImage(
                                model = MediaPickerUtils.decodeDisplayModel(photo),
                                contentDescription = "Thumbnail ${idx + 1}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        scope.launch { pagerState.animateScrollToPage(idx) }
                                    }
                            )
                        }
                    }
                }

                if (showZoomDialog) {
                    FullscreenGalleryZoomDialog(
                        photos = photos,
                        initialPage = currentIdx,
                        title = listing.title,
                        onDismiss = { showZoomDialog = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun FullscreenGalleryZoomDialog(
    photos: List<String>,
    initialPage: Int,
    title: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        var scale by remember { mutableFloatStateOf(1f) }
        var panOffset by remember { mutableStateOf(Offset.Zero) }
        val zoomPagerState = rememberPagerState(
            initialPage = initialPage.coerceIn(0, (photos.size - 1).coerceAtLeast(0)),
            pageCount = { photos.size }
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF00B0B0B))
        ) {
            HorizontalPager(
                state = zoomPagerState,
                userScrollEnabled = scale <= 1.05f,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(page) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1.2f) {
                                        scale = 1f
                                        panOffset = Offset.Zero
                                    } else {
                                        scale = 2.4f
                                    }
                                }
                            )
                        }
                        .pointerInput(page) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 4f)
                                scale = nextScale
                                panOffset = if (nextScale > 1.05f) {
                                    panOffset + pan
                                } else {
                                    Offset.Zero
                                }
                            }
                        }
                ) {
                    AsyncImage(
                        model = MediaPickerUtils.decodeDisplayModel(photos[page]),
                        contentDescription = "$title fullscreen photo ${page + 1}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = panOffset.x,
                                translationY = panOffset.y
                            )
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(16.dp)
            ) {
                Surface(color = Color(0x991C1917), shape = RoundedCornerShape(50)) {
                    Text(
                        text = "${zoomPagerState.currentPage + 1} / ${photos.size} · Pinch or double-tap to zoom",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Surface(color = Color(0x991C1917), shape = CircleShape) {
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Close fullscreen photo", tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun ScamWarningBanner(warnings: List<String>) {
    if (warnings.isEmpty()) return
    Surface(
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.error, RoundedCornerShape(16.dp))
            .testTag("scam_warning_banner")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(Icons.Filled.Warning, contentDescription = "Scam alert", tint = MaterialTheme.colorScheme.error)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Keyword & link heuristic alert",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    fontWeight = FontWeight.Bold
                )
                warnings.forEach { warning ->
                    Text(
                        text = "• $warning",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
    }
}

@Composable
fun ListingLocationAndSafeZoneCard(
    listing: Listing,
    recommendedZones: List<SafeMeetupZone>
) {
    val context = LocalContext.current
    val primaryZone = recommendedZones.firstOrNull {
        it.name.equals(listing.safeZoneName, ignoreCase = true)
    } ?: recommendedZones.firstOrNull()
    val zoneLabel = listing.safeZoneName.ifBlank { primaryZone?.name ?: listing.formattedLocation }
    val zoneLat = primaryZone?.latitude ?: listing.latitude
    val zoneLon = primaryZone?.longitude ?: listing.longitude

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Location & Safe Meetup Zone", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = listing.formattedLocation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = zoneLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (primaryZone != null) {
                        Text(
                            text = "${primaryZone.zoneType} · ${primaryZone.safetyNote}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        MapsLauncher.openLocationInGoogleMaps(
                            context = context,
                            latitude = listing.latitude ?: zoneLat,
                            longitude = listing.longitude ?: zoneLon,
                            label = listing.formattedLocation
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_in_maps_button")
                ) {
                    Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("View Area")
                }
                Button(
                    onClick = {
                        MapsLauncher.openDirectionsInGoogleMaps(
                            context = context,
                            latitude = zoneLat,
                            longitude = zoneLon,
                            destinationLabel = zoneLabel
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("directions_safe_zone_button")
                ) {
                    Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Directions")
                }
            }

            val checklist = remember(listing.categoryEnum, listing.categorySelection.level1) {
                CategoryInspectionChecklist.checklistFor(
                    category = listing.categoryEnum,
                    level1Category = listing.categorySelection.level1
                )
            }
            if (checklist.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("category_inspection_checklist")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Meetup Inspection Checklist",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        checklist.forEach { bullet ->
                            Text(
                                text = "• $bullet",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ListingQrCodeCard(
    listing: Listing,
    onEnlargeQr: () -> Unit
) {
    val qrPayload = "https://localtrust.app/l/${listing.seoSlug.ifBlank { listing.id }}"
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            QrCodeImage(
                content = qrPayload,
                modifier = Modifier
                    .size(92.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                    .clickable(onClick = onEnlargeQr)
                    .testTag("listing_qr_code")
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.QrCode2, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text("Listing QR Pass", style = MaterialTheme.typography.titleSmall)
                }
                Text(
                    text = "Scan at an in-person meetup to verify the exact listing, price, and safe-zone details.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onEnlargeQr,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Enlarge QR Code", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EscrowProtectionCard(
    listing: Listing,
    escrowOrder: EscrowOrder?,
    currentUserId: String,
    isOwnListing: Boolean,
    defaultSafeZone: String,
    isBusy: Boolean,
    onRequestEscrow: (safeZoneName: String) -> Unit,
    onAdvanceEscrow: (order: EscrowOrder, nextStatus: EscrowStatus) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Security, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Text("Safe-Meetup Order Tracker", style = MaterialTheme.typography.titleMedium)
                }
                if (listing.buyerProtectionEnabled) {
                    BuyerProtectionBadge(compact = true)
                }
            }

            if (escrowOrder == null || escrowOrder.statusEnum == EscrowStatus.CANCELLED) {
                if (escrowOrder?.statusEnum == EscrowStatus.CANCELLED) {
                    Text(
                        text = "Previous Safe-Meetup order was cancelled.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = if (listing.buyerProtectionEnabled) {
                        "Track meetup handover & pay-on-pickup confirmation at a public safe zone for \"${listing.title}\" (prototype tracker — settle directly in person)."
                    } else {
                        "Seller prefers direct cash/in-person handover at meetup. Inspect carefully in a public safe zone."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!isOwnListing && listing.buyerProtectionEnabled && listing.price > 0.0 && listing.statusEnum == ListingStatus.ACTIVE) {
                    Button(
                        onClick = { onRequestEscrow(defaultSafeZone) },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("start_escrow_button")
                    ) {
                        Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Start Safe-Meetup Order (${listing.formattedPrice} Pay on Pickup)")
                    }
                }
            } else {
                val st = escrowOrder.statusEnum
                val progress = ((st.stepIndex + 1).toFloat() / 4f).coerceIn(0f, 1f)
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = st.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = escrowOrder.formattedAmount,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp))
                        )
                        if (escrowOrder.safeZoneName.isNotBlank()) {
                            Text(
                                text = "Meetup spot: ${escrowOrder.safeZoneName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                val isBuyer = escrowOrder.buyerId == currentUserId
                val isSeller = escrowOrder.sellerId == currentUserId
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (st == EscrowStatus.ESCROW_HELD && (isBuyer || isSeller)) {
                        OutlinedButton(
                            onClick = { onAdvanceEscrow(escrowOrder, EscrowStatus.MEETUP_SCHEDULED) },
                            enabled = !isBusy
                        ) {
                            Text("Confirm Meetup")
                        }
                    }
                    if ((st == EscrowStatus.ESCROW_HELD || st == EscrowStatus.MEETUP_SCHEDULED) && isSeller) {
                        Button(
                            onClick = { onAdvanceEscrow(escrowOrder, EscrowStatus.DELIVERED_CONFIRMED) },
                            enabled = !isBusy
                        ) {
                            Text("Mark Handed Over")
                        }
                    }
                    if (isBuyer && st == EscrowStatus.DELIVERED_CONFIRMED) {
                        Button(
                            onClick = { onAdvanceEscrow(escrowOrder, EscrowStatus.RELEASED) },
                            enabled = !isBusy
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Confirm Pickup & Complete")
                        }
                    }
                    if ((isBuyer || isSeller) && (st == EscrowStatus.ESCROW_HELD || st == EscrowStatus.MEETUP_SCHEDULED)) {
                        TextButton(
                            onClick = { onAdvanceEscrow(escrowOrder, EscrowStatus.CANCELLED) },
                            enabled = !isBusy,
                            modifier = Modifier.testTag("cancel_escrow_button")
                        ) {
                            Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (isBuyer && st != EscrowStatus.RELEASED && st != EscrowStatus.CANCELLED && st != EscrowStatus.DISPUTED) {
                        TextButton(
                            onClick = { onAdvanceEscrow(escrowOrder, EscrowStatus.DISPUTED) },
                            enabled = !isBusy
                        ) {
                            Text("Dispute", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                if (isBuyer && st == EscrowStatus.MEETUP_SCHEDULED) {
                    Text(
                        text = "Meetup scheduled — once the seller marks handover at pickup, you can confirm completion and leave a verified review.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InlineSellerContactCard(
    listing: Listing,
    isBusy: Boolean,
    onSendInquiry: (message: String, offerAmount: Double?) -> Unit
) {
    val currencyCode = MarketplaceRegions.inferCurrencyCode(
        listingCurrencyCode = listing.effectiveCurrencyCode,
        priceLabel = listing.formattedPrice,
        countryCode = listing.countryCode
    )
    val symbol = MarketplaceRegions.currencySymbolFor(currencyCode, listing.countryCode)
    var msg by remember(listing.id) { mutableStateOf("") }
    var offerText by remember(listing.id) { mutableStateOf("") }
    var validationError by remember { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Contact ${listing.sellerName}", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("Is this still available?", "Can we meet at a Safe Zone?", "Any flaws or wear?").forEach { q ->
                    SuggestionChip(
                        onClick = {
                            msg = q
                            validationError = false
                        },
                        label = { Text(q, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
            OutlinedTextField(
                value = msg,
                onValueChange = {
                    if (it.length <= 500) {
                        msg = it
                        if (it.isNotBlank()) validationError = false
                    }
                },
                label = { Text("Your message to seller") },
                isError = validationError && msg.isBlank(),
                supportingText = if (validationError && msg.isBlank()) {
                    { Text("Enter a question or pickup proposal") }
                } else null,
                minLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inline_contact_message_input")
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (listing.price > 0) {
                    OutlinedTextField(
                        value = offerText,
                        onValueChange = { offerText = sanitizeDecimalInput(it) },
                        label = { Text("Offer ($symbol)") },
                        placeholder = { Text(formatEditablePrice(listing.price * 0.9)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Button(
                    onClick = {
                        if (msg.isBlank()) {
                            validationError = true
                        } else {
                            val offer = offerText.toDoubleOrNull()?.takeIf { it > 0.0 }
                            val sent = msg.trim()
                            msg = ""
                            offerText = ""
                            onSendInquiry(sent, offer)
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("inline_contact_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Send")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ListingCommentsSection(
    commentsState: UiState<List<ListingComment>>,
    isBusy: Boolean,
    canLeaveVerifiedReview: Boolean = false,
    onPostComment: (text: String, kind: String, rating: Int?) -> Unit
) {
    var commentText by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("QUESTION") }
    var rating by remember { mutableIntStateOf(5) }
    var showError by remember { mutableStateOf(false) }

    LaunchedEffect(canLeaveVerifiedReview) {
        if (!canLeaveVerifiedReview && kind == "REVIEW") {
            kind = "QUESTION"
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.RateReview, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Questions & Product Reviews", style = MaterialTheme.typography.titleMedium)
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = kind == "QUESTION",
                    onClick = { kind = "QUESTION" },
                    label = { Text("Ask Public Question") },
                    modifier = Modifier.testTag("listing_comment_kind_question")
                )
                FilterChip(
                    selected = kind == "REVIEW",
                    enabled = canLeaveVerifiedReview,
                    onClick = { if (canLeaveVerifiedReview) kind = "REVIEW" },
                    label = { Text("Leave Review") },
                    modifier = Modifier.testTag("listing_comment_kind_review")
                )
            }

            if (!canLeaveVerifiedReview) {
                Text(
                    text = "Reviews unlock after completing a Safe-Meetup order on this item.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (kind == "REVIEW" && canLeaveVerifiedReview) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Rating:", style = MaterialTheme.typography.labelMedium)
                    (1..5).forEach { star ->
                        IconButton(onClick = { rating = star }, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = if (star <= rating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = "$star stars",
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = {
                        if (it.length <= 400) {
                            commentText = it
                            if (it.isNotBlank()) showError = false
                        }
                    },
                    placeholder = {
                        Text(if (kind == "REVIEW") "Share item quality or meetup review..." else "Ask a question visible to buyers...")
                    },
                    isError = showError && commentText.isBlank(),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("listing_comment_input")
                )
                Button(
                    onClick = {
                        if (commentText.isBlank()) {
                            showError = true
                        } else {
                            val trimmed = commentText.trim()
                            commentText = ""
                            onPostComment(trimmed, kind, if (kind == "REVIEW") rating else null)
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier.testTag("listing_comment_post_button")
                ) {
                    Text("Post")
                }
            }

            when (commentsState) {
                is UiState.Loading -> CircularProgressIndicator(modifier = Modifier.size(20.dp))
                is UiState.Error -> Text(commentsState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                is UiState.Success -> {
                    val items = commentsState.data
                    if (items.isEmpty()) {
                        Text(
                            text = "No questions or reviews on this listing yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        items.take(8).forEach { c ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = c.authorName.ifBlank { "Member" },
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = if (c.commentKind == "REVIEW") "Review · ${c.rating ?: 5}★" else "Q&A",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(c.text, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SafetyAndReportCard(
    isOwnListing: Boolean,
    sellerName: String,
    onOpenReportDialog: () -> Unit,
    onOpenBlockDialog: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Safety Guidance & Trust Controls", style = MaterialTheme.typography.titleMedium)
            }
            Text("• Meet during daylight at a public Safe-Exchange Zone or transit hub.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("• Keep chat inside LocalTrust and never pay via wire transfers, gift cards, or crypto.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("• Inspect serial numbers and item condition before paying in person and completing the meetup.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (!isOwnListing) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onOpenReportDialog,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("report_listing_button")
                    ) {
                        Icon(Icons.Filled.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Report Listing")
                    }
                    OutlinedButton(
                        onClick = onOpenBlockDialog,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("block_seller_button")
                    ) {
                        Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Block ${sellerName.substringBefore(" ")}")
                    }
                }
            }
        }
    }
}

@Composable
fun HorizontalListingsShowcaseRow(
    title: String,
    listings: List<Listing>,
    onListingClick: (Listing) -> Unit
) {
    if (listings.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(listings, key = { "${title}_${it.id}" }) { item ->
                Surface(
                    onClick = { onListingClick(item) },
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .width(210.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (item.photoUrls.isNotEmpty()) {
                            AsyncImage(
                                model = MediaPickerUtils.decodeDisplayModel(item.photoUrls.first()),
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(92.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.formattedPrice,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = item.shortLocation,
                            style = MaterialTheme.typography.labelSmall,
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

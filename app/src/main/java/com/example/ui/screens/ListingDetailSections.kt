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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.location.MapsLauncher
import com.example.model.AccountType
import com.example.model.CategoryInspectionChecklist
import com.example.model.EscrowOrder
import com.example.model.EscrowStatus
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.model.ListingComment
import com.example.model.ListingStatus
import com.example.model.MarketplaceRegions
import com.example.model.SafeMeetupZone
import com.example.ui.components.BuyerProtectionBadge
import com.example.ui.components.categoryIcon
import com.example.ui.theme.MediaScrimNav
import com.example.ui.theme.MediaScrimMedium
import com.example.ui.theme.MediaScrimPill
import com.example.ui.theme.MediaScrimViewer
import androidx.compose.foundation.layout.statusBarsPadding
import com.example.ui.components.categoryTint
import com.example.ui.state.UiState
import com.example.util.MeetupScheduleHelper
import com.example.util.QrCodeImage
import kotlinx.coroutines.launch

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
                            color = MediaScrimNav,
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
                            color = MediaScrimNav,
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
                        color = MediaScrimPill,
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
                        color = MediaScrimPill,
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
                        itemsIndexed(photos, key = { idx, photo -> "${idx}_${photo.take(40)}" }) { idx, photo ->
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
        LaunchedEffect(zoomPagerState.currentPage) {
            scale = 1f
            panOffset = Offset.Zero
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MediaScrimViewer)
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
                    .statusBarsPadding()
                    .align(Alignment.TopCenter)
                    .padding(16.dp)
            ) {
                Surface(color = MediaScrimMedium, shape = RoundedCornerShape(50)) {
                    Text(
                        text = "${zoomPagerState.currentPage + 1} / ${photos.size} · Pinch or double-tap to zoom",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Surface(color = MediaScrimMedium, shape = CircleShape) {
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
    recommendedZones: List<SafeMeetupZone>,
    businessPage: com.example.model.BusinessPage? = null
) {
    val context = LocalContext.current
    val isBusinessSeller = listing.sellerAccountTypeEnum == AccountType.BUSINESS || businessPage != null
    val primaryZone = recommendedZones.firstOrNull {
        it.name.equals(listing.safeZoneName, ignoreCase = true)
    } ?: recommendedZones.firstOrNull()
    val businessAddress = businessPage?.businessAddress?.trim().orEmpty()
    val zoneLabel = if (isBusinessSeller) {
        businessAddress.ifBlank { listing.safeZoneName.ifBlank { listing.formattedLocation } }
    } else {
        listing.safeZoneName.ifBlank { primaryZone?.name ?: listing.formattedLocation }
    }
    val zoneLat = if (isBusinessSeller) {
        businessPage?.latitude ?: listing.latitude ?: primaryZone?.latitude
    } else {
        primaryZone?.latitude ?: listing.latitude
    }
    val zoneLon = if (isBusinessSeller) {
        businessPage?.longitude ?: listing.longitude ?: primaryZone?.longitude
    } else {
        primaryZone?.longitude ?: listing.longitude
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isBusinessSeller) Icons.Filled.Storefront else Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBusinessSeller) "Store Location & Opening Hours" else "Location & Safe Meetup Zone",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = listing.formattedLocation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                color = if (isBusinessSeller) {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                },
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
                        color = if (isBusinessSeller) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (isBusinessSeller) {
                        val biz = businessPage
                        if (biz != null && biz.hoursText.isNotBlank()) {
                            Text(
                                text = "Hours: ${biz.hoursText}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val regLine = listOfNotNull(
                            biz?.establishedLabel?.takeIf { it.isNotBlank() },
                            biz?.legalEntityType?.takeIf { it.isNotBlank() },
                            biz?.registrationNumber?.takeIf { it.isNotBlank() }?.let { "Reg: $it" }
                        ).joinToString(" · ")
                        if (regLine.isNotBlank()) {
                            Text(
                                text = regLine,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (biz?.invoiceAvailable == true) {
                            Text(
                                text = "Official GST / Tax Invoice available at counter",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else if (primaryZone != null) {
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
                            label = if (isBusinessSeller) zoneLabel else listing.formattedLocation
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_in_maps_button")
                ) {
                    Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isBusinessSeller) "View Store" else "View Area")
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
    onAdvanceEscrow: (order: EscrowOrder, nextStatus: EscrowStatus) -> Unit,
    onAdvanceEscrowWithDetails: ((order: EscrowOrder, nextStatus: EscrowStatus, enteredPin: String?, disputeReason: String) -> Unit)? = null,
    onSendMeetupCheckIn: ((order: EscrowOrder, message: String) -> Unit)? = null
) {
    val meetupContext = LocalContext.current
    val meetupSlots = remember { MeetupScheduleHelper.suggestedSlots() }
    var selectedSlotIndex by remember { mutableStateOf(1) }
    var showBuyerPinDialog by remember { mutableStateOf(false) }
    var showSellerPinEntry by remember { mutableStateOf(false) }
    var showPreReleaseChecklist by remember { mutableStateOf(false) }
    var showDisputeDialog by remember { mutableStateOf(false) }

    fun advanceOrder(order: EscrowOrder, nextStatus: EscrowStatus, enteredPin: String? = null, disputeReason: String = "") {
        val detailed = onAdvanceEscrowWithDetails
        if (detailed != null) {
            detailed(order, nextStatus, enteredPin, disputeReason)
        } else {
            onAdvanceEscrow(order, nextStatus)
        }
    }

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
                        "Track meetup steps & confirm pay-on-pickup handover at a public safe zone for \"${listing.title}\" (settle directly in person)."
                    } else {
                        "Seller prefers direct cash/in-person handover at meetup. Inspect carefully in a public safe zone."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!isOwnListing && listing.buyerProtectionEnabled && listing.price > 0.0 && listing.effectiveStatusEnum() == ListingStatus.ACTIVE) {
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
                val isBuyer = escrowOrder.buyerId == currentUserId
                val isSeller = escrowOrder.sellerId == currentUserId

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
                        if (isBuyer && st != EscrowStatus.RELEASED && escrowOrder.handoffPin.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Safe-Meetup Handoff PIN: ••••",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.SemiBold
                                )
                                TextButton(
                                    onClick = { showBuyerPinDialog = true },
                                    modifier = Modifier.testTag("reveal_handoff_pin_button")
                                ) {
                                    Text("Reveal PIN")
                                }
                            }
                        }
                        if (escrowOrder.disputeReason.isNotBlank()) {
                            Text(
                                text = "Dispute reason: ${escrowOrder.disputeReason}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        if (escrowOrder.disputeResolutionNote.isNotBlank()) {
                            Text(
                                text = "Resolution note: ${escrowOrder.disputeResolutionNote}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                if ((isBuyer || isSeller) && (st == EscrowStatus.ESCROW_HELD || st == EscrowStatus.MEETUP_SCHEDULED)) {
                    val chosenSlot = meetupSlots.getOrElse(selectedSlotIndex) { meetupSlots.first() }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("meetup_schedule_section")
                    ) {
                        Text(
                            text = "Schedule & Check-In",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            meetupSlots.forEachIndexed { idx, slot ->
                                FilterChip(
                                    selected = idx == selectedSlotIndex,
                                    onClick = { selectedSlotIndex = idx },
                                    label = { Text(slot.label, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("meetup_slot_${slot.id}")
                                )
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    MeetupScheduleHelper.openAddToCalendar(
                                        context = meetupContext,
                                        listingTitle = listing.title,
                                        safeZoneName = escrowOrder.safeZoneName.ifBlank { defaultSafeZone },
                                        slot = chosenSlot
                                    )
                                },
                                modifier = Modifier.testTag("add_meetup_calendar_button")
                            ) {
                                Text("Add to Calendar", style = MaterialTheme.typography.labelSmall)
                            }
                            if (onSendMeetupCheckIn != null) {
                                OutlinedButton(
                                    onClick = {
                                        onSendMeetupCheckIn(
                                            escrowOrder,
                                            MeetupScheduleHelper.checkInMessage(
                                                MeetupScheduleHelper.CheckInKind.ON_MY_WAY,
                                                escrowOrder.safeZoneName.ifBlank { defaultSafeZone }
                                            )
                                        )
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier.testTag("checkin_on_my_way_button")
                                ) {
                                    Text("On my way", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = {
                                        onSendMeetupCheckIn(
                                            escrowOrder,
                                            MeetupScheduleHelper.checkInMessage(
                                                MeetupScheduleHelper.CheckInKind.ARRIVED,
                                                escrowOrder.safeZoneName.ifBlank { defaultSafeZone }
                                            )
                                        )
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier.testTag("checkin_arrived_button")
                                ) {
                                    Text("I'm here", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (st == EscrowStatus.ESCROW_HELD && (isBuyer || isSeller)) {
                        OutlinedButton(
                            onClick = { advanceOrder(escrowOrder, EscrowStatus.MEETUP_SCHEDULED) },
                            enabled = !isBusy
                        ) {
                            Text("Confirm Meetup")
                        }
                    }
                    if ((st == EscrowStatus.ESCROW_HELD || st == EscrowStatus.MEETUP_SCHEDULED) && isSeller) {
                        Button(
                            onClick = {
                                if (escrowOrder.effectiveRequiresPin) {
                                    showSellerPinEntry = true
                                } else {
                                    advanceOrder(escrowOrder, EscrowStatus.DELIVERED_CONFIRMED)
                                }
                            },
                            enabled = !isBusy,
                            modifier = Modifier.testTag("mark_handed_over_button")
                        ) {
                            Text("Mark Handed Over")
                        }
                    }
                    if (isBuyer && st == EscrowStatus.DELIVERED_CONFIRMED) {
                        Button(
                            onClick = { showPreReleaseChecklist = true },
                            enabled = !isBusy,
                            modifier = Modifier.testTag("confirm_pickup_button")
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Confirm Pickup & Complete")
                        }
                    }
                    if ((isBuyer || isSeller) && (st == EscrowStatus.ESCROW_HELD || st == EscrowStatus.MEETUP_SCHEDULED)) {
                        TextButton(
                            onClick = { advanceOrder(escrowOrder, EscrowStatus.CANCELLED) },
                            enabled = !isBusy,
                            modifier = Modifier.testTag("cancel_escrow_button")
                        ) {
                            Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (isBuyer && st != EscrowStatus.RELEASED && st != EscrowStatus.CANCELLED && st != EscrowStatus.DISPUTED) {
                        TextButton(
                            onClick = { showDisputeDialog = true },
                            enabled = !isBusy,
                            modifier = Modifier.testTag("open_dispute_button")
                        ) {
                            Text("Dispute", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                if (isBuyer && st == EscrowStatus.MEETUP_SCHEDULED) {
                    Text(
                        text = "Meetup scheduled — share your 4-digit Handoff PIN in person so the seller can confirm handover.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showBuyerPinDialog && escrowOrder != null) {
        HandoffPinRevealDialog(
            pin = escrowOrder.handoffPin,
            listingTitle = escrowOrder.listingTitle.ifBlank { listing.title },
            onDismiss = { showBuyerPinDialog = false }
        )
    }

    if (showSellerPinEntry && escrowOrder != null) {
        HandoffPinEntryDialog(
            listingTitle = escrowOrder.listingTitle.ifBlank { listing.title },
            onDismiss = { showSellerPinEntry = false },
            onConfirm = { entered ->
                showSellerPinEntry = false
                advanceOrder(escrowOrder, EscrowStatus.DELIVERED_CONFIRMED, enteredPin = entered)
            }
        )
    }

    if (showPreReleaseChecklist && escrowOrder != null) {
        PreReleaseChecklistDialog(
            category = listing.categoryEnum,
            level1Category = listing.categorySelection.level1,
            listingTitle = escrowOrder.listingTitle.ifBlank { listing.title },
            onDismiss = { showPreReleaseChecklist = false },
            onConfirm = {
                showPreReleaseChecklist = false
                advanceOrder(escrowOrder, EscrowStatus.RELEASED)
            }
        )
    }

    if (showDisputeDialog && escrowOrder != null) {
        DisputeReasonDialog(
            listingTitle = escrowOrder.listingTitle.ifBlank { listing.title },
            onDismiss = { showDisputeDialog = false },
            onConfirm = { reason ->
                showDisputeDialog = false
                advanceOrder(escrowOrder, EscrowStatus.DISPUTED, disputeReason = reason)
            }
        )
    }
}

@Composable
internal fun HandoffPinRevealDialog(
    pin: String,
    listingTitle: String,
    onDismiss: () -> Unit
) {
    ScreenCaptureProtectionEffect()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Safe-Meetup Handoff PIN") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Share this 4-digit code only in person when inspecting \"$listingTitle\" at the Safe Zone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = pin.ifBlank { "----" },
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .padding(vertical = 14.dp)
                            .align(Alignment.CenterHorizontally)
                            .testTag("revealed_handoff_pin_text")
                    )
                }
                Text(
                    text = "Screen capture is blocked while this PIN is visible.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Hide PIN") }
        }
    )
}

@Composable
internal fun HandoffPinEntryDialog(
    listingTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Verify Buyer Handoff PIN") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Ask the buyer for the 4-digit Safe-Meetup Handoff PIN for \"$listingTitle\" to confirm handover.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(4)
                        pinInput = digits
                        if (digits.length == 4) showError = false
                    },
                    label = { Text("4-Digit Buyer PIN") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    isError = showError && pinInput.length != 4,
                    supportingText = if (showError && pinInput.length != 4) {
                        { Text("Enter the 4-digit PIN shown on the buyer's device") }
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("seller_handoff_pin_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (pinInput.length != 4) {
                        showError = true
                    } else {
                        onConfirm(pinInput)
                    }
                },
                modifier = Modifier.testTag("confirm_handoff_pin_button")
            ) {
                Text("Verify & Mark Handed Over")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
internal fun PreReleaseChecklistDialog(
    category: ListingCategory,
    level1Category: String,
    listingTitle: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val checks = remember(category, level1Category) {
        CategoryInspectionChecklist.checklistFor(category, level1Category)
    }
    var checkedIndices by remember(checks) { mutableStateOf(emptySet<Int>()) }
    val allChecked = checks.isNotEmpty() && checkedIndices.size == checks.size

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pre-Release Safety Checklist") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Confirm all ${checks.size} inspection checks for \"$listingTitle\" before marking pickup complete:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                checks.forEachIndexed { index, prompt ->
                    val checked = index in checkedIndices
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable {
                                checkedIndices = if (checked) checkedIndices - index else checkedIndices + index
                            }
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { next ->
                                checkedIndices = if (next) checkedIndices + index else checkedIndices - index
                            }
                        )
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = allChecked,
                modifier = Modifier.testTag("confirm_pre_release_checklist_button")
            ) {
                Text("All Inspected — Complete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DisputeReasonDialog(
    listingTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val presets = remember {
        listOf(
            "Item condition did not match listing",
            "Seller did not arrive at Safe Zone",
            "Missing accessories or serial mismatch",
            "Suspicious off-platform payment demand"
        )
    }
    var reason by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Open Order Dispute") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Describe what went wrong with \"$listingTitle\" so our Trust & Safety queue can review:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = reason == preset,
                            onClick = {
                                reason = preset
                                showError = false
                            },
                            label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = {
                        if (it.length <= 240) {
                            reason = it
                            if (it.trim().length >= 5) showError = false
                        }
                    },
                    label = { Text("Dispute Reason") },
                    isError = showError && reason.trim().length < 5,
                    supportingText = if (showError && reason.trim().length < 5) {
                        { Text("Enter at least 5 characters") }
                    } else null,
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dispute_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = reason.trim()
                    if (trimmed.length < 5) showError = true else onConfirm(trimmed)
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("confirm_dispute_button")
            ) {
                Text("Submit Dispute")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Rating:", style = MaterialTheme.typography.labelMedium)
                    (1..5).forEach { star ->
                        IconButton(
                            onClick = { rating = star },
                            modifier = Modifier.minimumInteractiveComponentSize().size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (star <= rating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = "$star stars",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(20.dp)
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
    onOpenBlockDialog: () -> Unit,
    onOpenEuCompliance: (() -> Unit)? = null,
    regionalConsumerHint: String = "Consumer rights depend on your country and whether the seller is Private or Business.",
    regionalLinkLabel: String = "Consumer Rights, Cookies & Safety Reporting Info",
    isBusinessSeller: Boolean = false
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
            Text(
                text = if (isBusinessSeller) {
                    "• Visit the business at its registered store address during posted opening hours."
                } else {
                    "• Meet during daylight at a public Safe-Exchange Zone or transit hub."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text("• Keep chat inside LocalTrust and never pay via wire transfers, gift cards, or crypto.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = if (isBusinessSeller) {
                    "• Request an official invoice or receipt matching the business registration details above."
                } else {
                    "• Inspect serial numbers and item condition before paying in person and completing the meetup."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text("• $regionalConsumerHint", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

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
            if (onOpenEuCompliance != null) {
                TextButton(
                    onClick = onOpenEuCompliance,
                    modifier = Modifier
                        .align(Alignment.Start)
                        .testTag("listing_eu_rights_button")
                ) {
                    Text(
                        regionalLinkLabel,
                        style = MaterialTheme.typography.labelMedium
                    )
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

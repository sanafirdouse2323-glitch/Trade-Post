package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.MediaPickerUtils
import com.example.location.MapsLauncher
import com.example.model.Listing
import com.example.ui.theme.LocalAiAccentColors
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.tabularNums
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

internal data class MapPlotPin(
    val listing: Listing,
    /** Normalized offset in [-0.88f, 0.88f] around the map center. */
    val relX: Float,
    val relY: Float,
    val distanceKm: Double?,
    val isApproximateFallback: Boolean
)

internal fun computeNearbyMapPins(
    listings: List<Listing>,
    centerLat: Double?,
    centerLon: Double?,
    maxRadiusKm: Double?
): List<MapPlotPin> {
    val active = listings.filter { it.title.isNotBlank() }
    val validCenter = centerLat != null && centerLon != null &&
        centerLat.isFinite() && centerLon.isFinite() &&
        centerLat in -90.0..90.0 && centerLon in -180.0..180.0

    val computed = active.mapNotNull { item ->
        val lat = item.latitude
        val lon = item.longitude
        val hasItemCoords = lat != null && lon != null &&
            lat.isFinite() && lon.isFinite() &&
            lat in -90.0..90.0 && lon in -180.0..180.0

        if (validCenter && hasItemCoords) {
            val dKm = haversineKm(centerLat, centerLon, lat, lon)
            if (maxRadiusKm != null && dKm > maxRadiusKm) return@mapNotNull null
            val scaleMax = (maxRadiusKm ?: 12.0).coerceAtLeast(1.0)
            val radiusNorm = (dKm / scaleMax).toFloat().coerceIn(0.10f, 0.86f)
            val dLat = lat - centerLat
            val dLon = (lon - centerLon) * cos(Math.toRadians(centerLat))
            val bearing = atan2(dLon, dLat)
            MapPlotPin(
                listing = item,
                relX = (sin(bearing) * radiusNorm).toFloat(),
                relY = (-cos(bearing) * radiusNorm).toFloat(),
                distanceKm = dKm,
                isApproximateFallback = false
            )
        } else {
            // Deterministic approximate neighborhood placement so offline/no-GPS listings remain explorable
            val hash = abs((item.id + item.shortLocation).hashCode())
            val angleRad = (hash % 360) * (PI / 180.0)
            val ringFrac = 0.22f + ((hash / 360) % 58) / 100f
            MapPlotPin(
                listing = item,
                relX = (cos(angleRad) * ringFrac).toFloat(),
                relY = (sin(angleRad) * ringFrac).toFloat(),
                distanceKm = null,
                isApproximateFallback = true
            )
        }
    }
    val capped = computed.take(48).toMutableList()
    // Deterministic 2-pass overlap repulsion so co-located pins stay individually tappable
    val minSeparation = 0.11f
    val maxPlotRadius = 0.88f
    repeat(2) {
        for (i in capped.indices) {
            for (j in i + 1 until capped.size) {
                val a = capped[i]
                val b = capped[j]
                var dx = b.relX - a.relX
                var dy = b.relY - a.relY
                val dist = hypot2(dx, dy)
                if (dist < minSeparation) {
                    if (dist < 0.001f) {
                        val angle = ((i * 53 + j * 97) % 360) * (PI / 180.0)
                        dx = cos(angle).toFloat()
                        dy = sin(angle).toFloat()
                    } else {
                        dx /= dist
                        dy /= dist
                    }
                    val push = (minSeparation - dist) * 0.55f
                    var ax = a.relX - dx * push
                    var ay = a.relY - dy * push
                    var bx = b.relX + dx * push
                    var by = b.relY + dy * push

                    val ra = hypot2(ax, ay)
                    if (ra > maxPlotRadius) {
                        ax = ax / ra * maxPlotRadius
                        ay = ay / ra * maxPlotRadius
                    }
                    val rb = hypot2(bx, by)
                    if (rb > maxPlotRadius) {
                        bx = bx / rb * maxPlotRadius
                        by = by / rb * maxPlotRadius
                    }
                    capped[i] = a.copy(relX = ax, relY = ay)
                    capped[j] = b.copy(relX = bx, relY = by)
                }
            }
        }
    }
    return capped
}

private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val earthRadiusKm = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLon / 2) * sin(dLon / 2)
    return 2 * earthRadiusKm * atan2(sqrt(a), sqrt(1 - a))
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NearbyExplorerMapSheet(
    listings: List<Listing>,
    areaLabel: String,
    centerLat: Double?,
    centerLon: Double?,
    distanceUnit: String = "km",
    onOpenListing: (Listing) -> Unit,
    onDismiss: () -> Unit,
    onMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberAppHaptics()
    val aiColors = LocalAiAccentColors.current
    val reducedMotion = LocalReducedMotion.current

    val useMiles = distanceUnit.equals("mi", ignoreCase = true)
    val radiusChoices = remember { listOf<Int?>(2, 5, 10, null) }
    var selectedRadiusKm by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedSafeZone by rememberSaveable { mutableStateOf<String?>(null) }

    val safeZones = remember(listings) {
        listings.mapNotNull { it.safeZoneName.trim().takeIf(String::isNotBlank) }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(5)
    }
    val filteredListings = remember(listings, selectedSafeZone) {
        val zone = selectedSafeZone
        if (zone.isNullOrBlank()) listings
        else listings.filter { it.safeZoneName.trim().equals(zone, ignoreCase = true) }
    }
    val pins = remember(filteredListings, centerLat, centerLon, selectedRadiusKm) {
        computeNearbyMapPins(
            listings = filteredListings,
            centerLat = centerLat,
            centerLon = centerLon,
            maxRadiusKm = selectedRadiusKm?.toDouble()
        )
    }
    var selectedPinId by rememberSaveable(pins) {
        mutableStateOf(pins.firstOrNull()?.listing?.id)
    }
    val selectedPin = remember(pins, selectedPinId) {
        pins.firstOrNull { it.listing.id == selectedPinId } ?: pins.firstOrNull()
    }
    val hasAnyRealCoords = remember(pins) { pins.any { !it.isApproximateFallback } }

    val surfaceBg = MaterialTheme.colorScheme.surfaceContainerLow
    val ringStroke = MaterialTheme.colorScheme.outlineVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("nearby_map_sheet")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Map,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.nearby_map_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${pins.size} approximate areas near ${areaLabel.ifBlank { "you" }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_nearby_map_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Nearby Map")
                }
            }

            // Radius chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                radiusChoices.forEach { km ->
                    val label = when {
                        km == null -> "All areas"
                        useMiles -> "≤ ${(km * 0.621).toInt().coerceAtLeast(1)} mi"
                        else -> "≤ $km km"
                    }
                    val tagSuffix = km?.toString() ?: "all"
                    FilterChip(
                        selected = selectedRadiusKm == km,
                        onClick = {
                            haptics.tick()
                            selectedRadiusKm = km
                        },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("nearby_map_radius_$tagSuffix")
                    )
                }
            }

            // Privacy-safe radar map canvas
            Surface(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 1.dp,
                color = surfaceBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        aiColors.container.copy(alpha = 0.28f),
                                        surfaceBg
                                    )
                                )
                            )
                            .pointerInput(pins) {
                                detectTapGestures { tap ->
                                    val center = Offset(size.width / 2f, size.height / 2f)
                                    val maxR = minOf(size.width, size.height) * 0.44f
                                    var bestId: String? = null
                                    var bestDist = 42.dp.toPx()
                                    pins.forEach { pin ->
                                        val px = center.x + pin.relX * maxR
                                        val py = center.y + pin.relY * maxR
                                        val d = hypot2(tap.x - px, tap.y - py)
                                        if (d < bestDist) {
                                            bestDist = d
                                            bestId = pin.listing.id
                                        }
                                    }
                                    if (bestId != null) {
                                        haptics.tick()
                                        selectedPinId = bestId
                                    }
                                }
                            }
                            .testTag("nearby_map_canvas")
                    ) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val maxR = minOf(size.width, size.height) * 0.44f
                        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

                        // Crosshair grid
                        drawLine(ringStroke.copy(alpha = 0.45f), Offset(0f, center.y), Offset(size.width, center.y), strokeWidth = 1.2f)
                        drawLine(ringStroke.copy(alpha = 0.45f), Offset(center.x, 0f), Offset(center.x, size.height), strokeWidth = 1.2f)

                        // Concentric privacy radius rings
                        listOf(0.33f, 0.66f, 1.0f).forEachIndexed { idx, frac ->
                            drawCircle(
                                color = if (idx == 2) primaryColor.copy(alpha = 0.35f) else ringStroke.copy(alpha = 0.65f),
                                radius = maxR * frac,
                                center = center,
                                style = Stroke(width = if (idx == 2) 2f else 1.5f, pathEffect = if (idx < 2) dash else null)
                            )
                        }

                        // Center "You" marker
                        drawCircle(color = primaryColor.copy(alpha = 0.16f), radius = 16.dp.toPx(), center = center)
                        drawCircle(color = primaryColor, radius = 6.dp.toPx(), center = center)

                        // Listing approximate-area privacy pins
                        pins.forEach { pin ->
                            val isSelected = pin.listing.id == selectedPin?.listing?.id
                            val hasSafeZone = pin.listing.safeZoneName.isNotBlank()
                            val pt = Offset(center.x + pin.relX * maxR, center.y + pin.relY * maxR)
                            val dotColor = when {
                                isSelected -> tertiaryColor
                                hasSafeZone -> secondaryColor
                                else -> primaryColor
                            }
                            drawCircle(
                                color = dotColor.copy(alpha = if (isSelected) 0.28f else 0.14f),
                                radius = if (isSelected) 22.dp.toPx() else 14.dp.toPx(),
                                center = pt
                            )
                            drawCircle(
                                color = Color.White,
                                radius = if (isSelected) 9.dp.toPx() else 6.5.dp.toPx(),
                                center = pt
                            )
                            drawCircle(
                                color = dotColor,
                                radius = if (isSelected) 6.5.dp.toPx() else 4.5.dp.toPx(),
                                center = pt
                            )
                        }
                    }

                    // Privacy notice badge
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (hasAnyRealCoords) "Exact addresses hidden" else "Approximate area preview",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Compass legend
                    Text(
                        text = "N",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 6.dp)
                    )
                }
            }

            // Legend row
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MapLegendDot(color = primaryColor, label = "Listing area")
                MapLegendDot(color = secondaryColor, label = "Safe-Meetup Zone")
                MapLegendDot(color = tertiaryColor, label = "Selected")
            }

            // Selected listing preview card
            AnimatedVisibility(
                visible = selectedPin != null,
                enter = fadeIn(tween(if (reducedMotion) 0 else 160)),
                exit = fadeOut(tween(if (reducedMotion) 0 else 120))
            ) {
                val pin = selectedPin ?: return@AnimatedVisibility
                val item = pin.listing
                val photoModel = remember(item.photoUrls) {
                    item.photoUrls.firstOrNull()?.let { MediaPickerUtils.decodeDisplayModel(it) }
                }
                val distanceLabel = pin.distanceKm?.let { km ->
                    if (useMiles) String.format(Locale.US, "%.1f mi away", km * 0.621371)
                    else String.format(Locale.US, "%.1f km away", km)
                } ?: "Neighborhood estimate"

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("nearby_map_preview_card")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                if (photoModel != null) {
                                    AsyncImage(
                                        model = photoModel,
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(64.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = categoryIcon(item.categoryEnum),
                                        contentDescription = null,
                                        tint = categoryTint(item.categoryEnum),
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Column(
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.formattedPrice,
                                    style = MaterialTheme.typography.labelLarge.tabularNums(),
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${item.shortLocation.ifBlank { "Local" }} · $distanceLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.safeZoneName.isNotBlank()) {
                                    Text(
                                        text = "Safe Zone: ${item.safeZoneName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    haptics.tick()
                                    onOpenListing(item)
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("nearby_map_open_listing_button")
                            ) {
                                Text("View Listing")
                            }
                            OutlinedButton(
                                onClick = {
                                    haptics.tick()
                                    val label = item.safeZoneName.ifBlank { item.shortLocation.ifBlank { areaLabel } }
                                    MapsLauncher.openLocationInGoogleMaps(
                                        context = context,
                                        latitude = item.latitude,
                                        longitude = item.longitude,
                                        label = label,
                                        onError = onMessage
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("nearby_map_open_external_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Maps")
                            }
                        }
                    }
                }
            }

            if (pins.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No listings match this radius. Try selecting \"All areas\" to widen the map.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Quick switch list of pins + interactive Safe-Meetup Zone filter
            if (safeZones.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Filter by Safe-Meetup Zone",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        safeZones.forEach { (zone, count) ->
                            val isSelected = selectedSafeZone.equals(zone, ignoreCase = true)
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    haptics.tick()
                                    selectedSafeZone = if (isSelected) null else zone
                                },
                                leadingIcon = {
                                    Icon(Icons.Filled.Place, contentDescription = null, modifier = Modifier.size(14.dp))
                                },
                                label = { Text("$zone ($count)", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("nearby_map_zone_${zone.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_")}")
                            )
                        }
                    }
                }
            }

            if (pins.size > 1) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Tap to Inspect Nearby Areas",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    pins.take(6).forEach { pin ->
                        val active = pin.listing.id == selectedPin?.listing?.id
                        Surface(
                            color = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    haptics.tick()
                                    selectedPinId = pin.listing.id
                                }
                                .testTag("nearby_map_pin_${pin.listing.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = pin.listing.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = pin.listing.formattedPrice,
                                    style = MaterialTheme.typography.labelMedium.tabularNums(),
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun hypot2(dx: Float, dy: Float): Float = sqrt(dx * dx + dy * dy)

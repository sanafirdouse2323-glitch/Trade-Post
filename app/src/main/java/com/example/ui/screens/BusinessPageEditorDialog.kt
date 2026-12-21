package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ai.MediaPickerUtils
import com.example.location.LocationHelper
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import com.example.model.BusinessPage
import com.example.model.BusinessRegistrationDetails
import com.example.model.BusinessRegistrationHelper
import com.example.model.ListingCategory
import com.example.model.LocationPrivacyHelper
import com.example.model.MarketplaceRegions
import com.example.model.SellerProfile
import com.example.model.toSeoSlug
import com.example.ui.components.RegionFormSelector
import com.example.ui.components.RegionSelection
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
internal fun EditSellerProfileDialog(
    profile: SellerProfile,
    hasActiveBusiness: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Double?, Double?, RegionSelection) -> Unit,
    onSaveWithPrivacy: ((String, String, String, String, Double?, Double?, RegionSelection, Boolean) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var displayName by remember { mutableStateOf(profile.displayName) }
    var bio by remember { mutableStateOf(profile.bio) }
    var profRegion by remember {
        mutableStateOf(
            RegionSelection.fromFields(
                countryCode = profile.countryCode,
                countryName = profile.countryName,
                state = profile.state,
                city = profile.city,
                locality = profile.locality,
                fallbackLocationName = profile.neighborhood
            )
        )
    }
    var neighborhood by remember { mutableStateOf(profile.neighborhood) }
    var responseRate by remember { mutableStateOf(profile.responseRate) }
    var showLastSeen by remember { mutableStateOf(profile.showLastSeen) }
    var profLat by remember { mutableStateOf(profile.latitude) }
    var profLon by remember { mutableStateOf(profile.longitude) }
    var locatingProfileGps by remember { mutableStateOf(false) }
    var gpsProfileHint by remember { mutableStateOf<String?>(null) }
    var showProfileErrors by remember { mutableStateOf(false) }

    fun captureProfileGps() {
        if (locatingProfileGps) return
        scope.launch {
            locatingProfileGps = true
            gpsProfileHint = null
            try {
                val res = LocationHelper.fetchCurrentLocation(context)
                res.onSuccess { loc ->
                    profLat = loc.latitude
                    profLon = loc.longitude
                    if (loc.neighborhoodLabel.isNotBlank()) {
                        neighborhood = loc.neighborhoodLabel
                    }
                    val gpsCountry = MarketplaceRegions.findCountry(loc.countryCode)
                    if (gpsCountry != null || !loc.cityName.isNullOrBlank() || !loc.stateName.isNullOrBlank()) {
                        profRegion = RegionSelection.fromFields(
                            countryCode = loc.countryCode ?: profRegion.countryCode,
                            countryName = gpsCountry?.name ?: profRegion.countryName,
                            state = loc.stateName ?: profRegion.state,
                            city = loc.cityName ?: profRegion.city,
                            locality = loc.localityName ?: profRegion.locality,
                            fallbackLocationName = loc.neighborhoodLabel.ifBlank { neighborhood },
                            fallbackCountryCode = profRegion.countryCode
                        )
                    }
                    gpsProfileHint = if (loc.neighborhoodLabel.isNotBlank()) {
                        "Area locked: ${loc.neighborhoodLabel}"
                    } else {
                        LocationHelper.formatApproximateCoordsHint(loc.latitude, loc.longitude)
                    }
                }.onFailure { err ->
                    gpsProfileHint = err.localizedMessage ?: "Unable to read GPS"
                }
            } finally {
                locatingProfileGps = false
            }
        }
    }

    val profileGpsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms.values.any { it } || LocationHelper.hasLocationPermission(context)) {
            captureProfileGps()
        } else {
            gpsProfileHint = "Location permission denied"
        }
    }

    val nameInvalid = displayName.trim().length < 2
    val hoodInvalid = neighborhood.trim().isEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Seller Profile") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { if (it.length <= 60) displayName = it },
                    label = { Text("Display Name") },
                    isError = showProfileErrors && nameInvalid,
                    supportingText = if (showProfileErrors && nameInvalid) {
                        { Text("Enter at least 2 characters") }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                RegionFormSelector(
                    selection = profRegion,
                    onSelectionChange = { next ->
                        profRegion = next
                        if (next.locationName.isNotBlank()) {
                            neighborhood = next.locationName
                        }
                    }
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = neighborhood,
                        onValueChange = { if (it.length <= 80) neighborhood = it },
                        label = { Text("Locality / Neighborhood") },
                        isError = showProfileErrors && hoodInvalid,
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            if (LocationHelper.hasLocationPermission(context)) {
                                captureProfileGps()
                            } else {
                                profileGpsLauncher.launch(LocationHelper.LOCATION_PERMISSIONS)
                            }
                        },
                        enabled = !locatingProfileGps,
                        modifier = Modifier.testTag("profile_use_gps_button")
                    ) {
                        Icon(Icons.Filled.MyLocation, contentDescription = "Use GPS", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (locatingProfileGps) "..." else "GPS")
                    }
                }
                if (gpsProfileHint != null || (profLat != null && profLon != null)) {
                    val publicLat = LocationPrivacyHelper.roundCoordinate(profLat)
                    val publicLon = LocationPrivacyHelper.roundCoordinate(profLon)
                    Text(
                        text = gpsProfileHint ?: "Public area rounded to ~1.1 km (${String.format(Locale.US, "%.2f", publicLat)}, ${String.format(Locale.US, "%.2f", publicLon)}); exact GPS kept private",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                OutlinedTextField(
                    value = bio,
                    onValueChange = { if (it.length <= 300) bio = it },
                    label = { Text("Seller Bio") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = responseRate,
                    onValueChange = { if (it.length <= 50) responseRate = it },
                    label = { Text("Response Speed") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Show online & last active status", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "When off, buyers see \"Active status hidden\"",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = showLastSeen,
                        onCheckedChange = { showLastSeen = it },
                        modifier = Modifier.testTag("profile_show_last_seen_switch")
                    )
                }
                Text(
                    text = if (hasActiveBusiness) {
                        "Business Profile is currently active via your Business Page."
                    } else {
                        "Want a company storefront? Create a Business Page under Plans & Biz."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (nameInvalid || hoodInvalid) {
                        showProfileErrors = true
                    } else {
                        if (onSaveWithPrivacy != null) {
                            onSaveWithPrivacy(
                                displayName,
                                bio,
                                neighborhood,
                                responseRate,
                                profLat,
                                profLon,
                                profRegion,
                                showLastSeen
                            )
                        } else {
                            onSave(displayName, bio, neighborhood, responseRate, profLat, profLon, profRegion)
                        }
                    }
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BusinessPageEditorDialog(
    profile: SellerProfile,
    businessPage: BusinessPage?,
    onDismiss: () -> Unit,
    onSaveBusinessPage: (String, String, String, ListingCategory, String, String, String, List<String>, Boolean, Double?, Double?, RegionSelection) -> Unit,
    onSaveBusinessPageFull: ((String, String, String, ListingCategory, String, String, String, List<String>, Boolean, Double?, Double?, RegionSelection, String, String) -> Unit)?,
    onSaveBusinessPageWithPolicy: ((String, String, String, ListingCategory, String, String, String, List<String>, Boolean, Double?, Double?, RegionSelection, String, String, String, Boolean) -> Unit)? = null,
    onSaveBusinessPageWithDetails: ((String, String, String, ListingCategory, String, String, String, List<String>, Boolean, Double?, Double?, RegionSelection, String, String, String, Boolean, BusinessRegistrationDetails) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var bizName by remember { mutableStateOf(businessPage?.businessName ?: "") }
    var tagline by remember { mutableStateOf(businessPage?.tagline ?: "") }
    var desc by remember { mutableStateOf(businessPage?.description ?: "") }
    var catFocus by remember { mutableStateOf(businessPage?.categoryEnum ?: ListingCategory.SERVICES) }
    var bizRegion by remember {
        mutableStateOf(
            RegionSelection.fromFields(
                countryCode = businessPage?.countryCode?.ifBlank { profile.countryCode } ?: profile.countryCode,
                countryName = businessPage?.countryName?.ifBlank { profile.countryName } ?: profile.countryName,
                state = businessPage?.state?.ifBlank { profile.state } ?: profile.state,
                city = businessPage?.city?.ifBlank { profile.city } ?: profile.city,
                locality = businessPage?.locality?.ifBlank { profile.locality } ?: profile.locality,
                fallbackLocationName = businessPage?.neighborhood ?: profile.neighborhood
            )
        )
    }
    var bizNeighborhood by remember { mutableStateOf(businessPage?.neighborhood ?: profile.neighborhood) }
    var bizLat by remember { mutableStateOf(businessPage?.latitude ?: profile.latitude) }
    var bizLon by remember { mutableStateOf(businessPage?.longitude ?: profile.longitude) }
    var locatingBizGps by remember { mutableStateOf(false) }
    var bizGpsHint by remember { mutableStateOf<String?>(null) }

    fun captureBizGps() {
        if (locatingBizGps) return
        scope.launch {
            locatingBizGps = true
            bizGpsHint = null
            try {
                val res = LocationHelper.fetchCurrentLocation(context)
                res.onSuccess { loc ->
                    bizLat = loc.latitude
                    bizLon = loc.longitude
                    if (loc.neighborhoodLabel.isNotBlank()) {
                        bizNeighborhood = loc.neighborhoodLabel
                    }
                    val gpsCountry = MarketplaceRegions.findCountry(loc.countryCode)
                    if (gpsCountry != null || !loc.cityName.isNullOrBlank() || !loc.stateName.isNullOrBlank()) {
                        bizRegion = RegionSelection.fromFields(
                            countryCode = loc.countryCode ?: bizRegion.countryCode,
                            countryName = gpsCountry?.name ?: bizRegion.countryName,
                            state = loc.stateName ?: bizRegion.state,
                            city = loc.cityName ?: bizRegion.city,
                            locality = loc.localityName ?: bizRegion.locality,
                            fallbackLocationName = loc.neighborhoodLabel.ifBlank { bizNeighborhood },
                            fallbackCountryCode = bizRegion.countryCode
                        )
                    }
                    bizGpsHint = if (loc.neighborhoodLabel.isNotBlank()) {
                        "Area locked: ${loc.neighborhoodLabel}"
                    } else {
                        LocationHelper.formatApproximateCoordsHint(loc.latitude, loc.longitude)
                    }
                }.onFailure { err ->
                    bizGpsHint = err.localizedMessage ?: "Unable to read GPS"
                }
            } finally {
                locatingBizGps = false
            }
        }
    }

    val bizGpsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms.values.any { it } || LocationHelper.hasLocationPermission(context)) {
            captureBizGps()
        } else {
            bizGpsHint = "Location permission denied"
        }
    }

    var hours by remember { mutableStateOf(businessPage?.hoursText ?: "Mon–Sat · 9am – 6pm") }
    var handle by remember { mutableStateOf(businessPage?.websiteOrHandle ?: "") }
    var tagsInput by remember { mutableStateOf(businessPage?.serviceTags?.joinToString(", ") ?: "local-pro, fast-quote") }
    var returnPolicy by remember { mutableStateOf(businessPage?.returnPolicy ?: "") }
    var invoiceAvailable by remember { mutableStateOf(businessPage?.invoiceAvailable ?: false) }
    var businessAddress by remember { mutableStateOf(businessPage?.businessAddress ?: "") }
    var registrationNumber by remember { mutableStateOf(businessPage?.registrationNumber ?: "") }
    var yearEstablished by remember { mutableStateOf(businessPage?.yearEstablished ?: "") }
    var legalEntityType by remember { mutableStateOf(businessPage?.legalEntityType ?: "") }
    var vatOrTaxId by remember { mutableStateOf(businessPage?.vatOrTaxId ?: "") }
    var isActive by remember { mutableStateOf(businessPage?.active ?: true) }
    var bannerUrl by remember { mutableStateOf(businessPage?.bannerUrl ?: "") }
    var logoUrl by remember { mutableStateOf(businessPage?.logoUrl ?: "") }
    var bizMediaError by remember { mutableStateOf<String?>(null) }
    var isEncodingBanner by remember { mutableStateOf(false) }
    var isEncodingLogo by remember { mutableStateOf(false) }
    var showBizErrors by remember { mutableStateOf(false) }

    val bannerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && !isEncodingBanner) {
            scope.launch {
                isEncodingBanner = true
                try {
                    MediaPickerUtils.encodeCompressedPhotoDataUri(context, uri)
                        .onSuccess {
                            bannerUrl = it
                            bizMediaError = null
                        }
                        .onFailure { bizMediaError = it.localizedMessage ?: "Unable to load banner photo" }
                } finally {
                    isEncodingBanner = false
                }
            }
        }
    }
    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && !isEncodingLogo) {
            scope.launch {
                isEncodingLogo = true
                try {
                    MediaPickerUtils.encodeCoverThumbnailDataUri(context, uri)
                        .onSuccess {
                            logoUrl = it
                            bizMediaError = null
                        }
                        .onFailure { bizMediaError = it.localizedMessage ?: "Unable to load logo photo" }
                } finally {
                    isEncodingLogo = false
                }
            }
        }
    }

    val bizNameInvalid = bizName.trim().length < 2
    val bizHoodInvalid = bizNeighborhood.trim().isEmpty()
    val yearEstInvalid = !BusinessRegistrationHelper.isValidEstablishedYear(yearEstablished)
    val regHint = remember(bizRegion.countryCode) {
        BusinessRegistrationHelper.registrationHintForCountry(bizRegion.countryCode)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (businessPage != null) "Edit Business Page" else "Launch Business Page") },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.heightIn(max = 420.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = bizName,
                        onValueChange = { if (it.length <= 80) bizName = it },
                        label = { Text("Company / Studio Name") },
                        isError = showBizErrors && bizNameInvalid,
                        supportingText = if (showBizErrors && bizNameInvalid) {
                            { Text("Enter at least 2 characters") }
                        } else null,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("biz_name_input")
                    )
                }
                item {
                    OutlinedTextField(
                        value = tagline,
                        onValueChange = { tagline = it },
                        label = { Text("Short Tagline") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("About Your Business") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ListingCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = catFocus == cat,
                                onClick = { catFocus = cat },
                                label = { Text(cat.shortLabel) }
                            )
                        }
                    }
                }
                item {
                    RegionFormSelector(
                        selection = bizRegion,
                        onSelectionChange = { next ->
                            bizRegion = next
                            if (next.locationName.isNotBlank()) {
                                bizNeighborhood = next.locationName
                            }
                        }
                    )
                }
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = bizNeighborhood,
                            onValueChange = { bizNeighborhood = it },
                            label = { Text("Service Area / Locality") },
                            isError = showBizErrors && bizHoodInvalid,
                            supportingText = if (showBizErrors && bizHoodInvalid) {
                                { Text("Enter a service area or tap GPS") }
                            } else null,
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("biz_neighborhood_input")
                        )
                        OutlinedButton(
                            onClick = {
                                if (LocationHelper.hasLocationPermission(context)) {
                                    captureBizGps()
                                } else {
                                    bizGpsLauncher.launch(LocationHelper.LOCATION_PERMISSIONS)
                                }
                            },
                            enabled = !locatingBizGps
                        ) {
                            Icon(Icons.Filled.MyLocation, contentDescription = "Use GPS", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (locatingBizGps) "..." else "GPS")
                        }
                    }
                    if (bizGpsHint != null || (bizLat != null && bizLon != null)) {
                        Spacer(modifier = Modifier.height(4.dp))
                        val publicBizLat = LocationPrivacyHelper.roundCoordinate(bizLat)
                        val publicBizLon = LocationPrivacyHelper.roundCoordinate(bizLon)
                        Text(
                            text = bizGpsHint ?: "Public service pin rounded to ~1.1 km (${String.format(Locale.US, "%.2f", publicBizLat)}, ${String.format(Locale.US, "%.2f", publicBizLon)}); exact GPS kept private",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = hours,
                        onValueChange = { hours = it },
                        label = { Text("Operating Hours") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = handle,
                        onValueChange = { handle = it },
                        label = { Text("Website or Social Handle") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = tagsInput,
                        onValueChange = { tagsInput = it },
                        label = { Text("Specialty Tags (comma-separated)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = businessAddress,
                        onValueChange = { if (it.length <= 160) businessAddress = it },
                        label = { Text("Store / Registered Street Address") },
                        placeholder = { Text("Buyers visit here instead of a public safe-exchange zone") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("biz_address_input")
                    )
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Business Registration & History",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Builds buyer trust and supports EU DSA / local commercial seller transparency.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            BusinessRegistrationHelper.LEGAL_ENTITY_OPTIONS.forEach { option ->
                                FilterChip(
                                    selected = legalEntityType == option,
                                    onClick = {
                                        legalEntityType = if (legalEntityType == option) "" else option
                                    },
                                    label = { Text(option, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = registrationNumber,
                                onValueChange = { if (it.length <= 64) registrationNumber = it },
                                label = { Text("Registration No.") },
                                placeholder = { Text(regHint, maxLines = 1) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1.4f)
                                    .testTag("biz_registration_number_input")
                            )
                            OutlinedTextField(
                                value = yearEstablished,
                                onValueChange = { raw ->
                                    val digits = raw.filter { it.isDigit() }.take(4)
                                    yearEstablished = digits
                                },
                                label = { Text("Est. Year") },
                                placeholder = { Text("2018") },
                                isError = showBizErrors && yearEstInvalid,
                                supportingText = if (showBizErrors && yearEstInvalid) {
                                    { Text("4-digit year") }
                                } else null,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(0.9f)
                                    .testTag("biz_year_established_input")
                            )
                        }
                        OutlinedTextField(
                            value = vatOrTaxId,
                            onValueChange = { if (it.length <= 64) vatOrTaxId = it },
                            label = { Text("VAT / GST / Tax ID (optional)") },
                            placeholder = { Text("Shown on storefront for commercial invoices") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("biz_vat_tax_id_input")
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = returnPolicy,
                        onValueChange = { if (it.length <= 240) returnPolicy = it },
                        label = { Text("Return / Exchange / Service Policy (optional)") },
                        placeholder = { Text("e.g. 7-day in-store warranty on parts") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("biz_return_policy_input")
                    )
                }
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Provide GST / Tax Invoice", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "Show official receipt/invoice badge on storefront",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = invoiceAvailable,
                            onCheckedChange = { invoiceAvailable = it },
                            modifier = Modifier.testTag("biz_invoice_switch")
                        )
                    }
                }
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Show in Business Directory", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = isActive, onCheckedChange = { isActive = it })
                    }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Storefront Branding (Banner & Logo)", style = MaterialTheme.typography.labelMedium)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = {
                                    bannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                enabled = !isEncodingBanner && !isEncodingLogo,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("biz_pick_banner_button")
                            ) {
                                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = when {
                                        isEncodingBanner -> "Saving..."
                                        bannerUrl.isBlank() -> "Banner"
                                        else -> "Change Banner"
                                    },
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                enabled = !isEncodingBanner && !isEncodingLogo,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("biz_pick_logo_button")
                            ) {
                                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = when {
                                        isEncodingLogo -> "Saving..."
                                        logoUrl.isBlank() -> "Logo"
                                        else -> "Change Logo"
                                    },
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        if (bannerUrl.isNotBlank() || logoUrl.isNotBlank()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (logoUrl.isNotBlank()) {
                                    Box(modifier = Modifier.size(44.dp)) {
                                        AsyncImage(
                                            model = MediaPickerUtils.decodeDisplayModel(logoUrl),
                                            contentDescription = "Business logo preview",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                        )
                                    }
                                }
                                if (bannerUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = MediaPickerUtils.decodeDisplayModel(bannerUrl),
                                        contentDescription = "Business banner preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        bannerUrl = ""
                                        logoUrl = ""
                                    }
                                ) {
                                    Text("Clear", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        if (!bizMediaError.isNullOrBlank()) {
                            Text(
                                text = bizMediaError.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
                item {
                    Text(
                        text = "SEO Link: https://localtrust.app/b/${toSeoSlug(bizName.ifBlank { "my-studio" })}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (bizNameInvalid || bizHoodInvalid || yearEstInvalid) {
                        showBizErrors = true
                    } else {
                        val tags = tagsInput.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(8)
                        val regDetails = BusinessRegistrationDetails(
                            businessAddress = businessAddress.trim(),
                            registrationNumber = registrationNumber.trim(),
                            yearEstablished = yearEstablished.trim(),
                            legalEntityType = legalEntityType.trim(),
                            vatOrTaxId = vatOrTaxId.trim()
                        )
                        when {
                            onSaveBusinessPageWithDetails != null -> onSaveBusinessPageWithDetails(
                                bizName,
                                tagline,
                                desc,
                                catFocus,
                                bizNeighborhood,
                                hours,
                                handle,
                                tags,
                                isActive,
                                bizLat,
                                bizLon,
                                bizRegion,
                                bannerUrl,
                                logoUrl,
                                returnPolicy.trim(),
                                invoiceAvailable,
                                regDetails
                            )
                            onSaveBusinessPageWithPolicy != null -> onSaveBusinessPageWithPolicy(
                                bizName,
                                tagline,
                                desc,
                                catFocus,
                                bizNeighborhood,
                                hours,
                                handle,
                                tags,
                                isActive,
                                bizLat,
                                bizLon,
                                bizRegion,
                                bannerUrl,
                                logoUrl,
                                returnPolicy.trim(),
                                invoiceAvailable
                            )
                            onSaveBusinessPageFull != null -> onSaveBusinessPageFull(
                                bizName,
                                tagline,
                                desc,
                                catFocus,
                                bizNeighborhood,
                                hours,
                                handle,
                                tags,
                                isActive,
                                bizLat,
                                bizLon,
                                bizRegion,
                                bannerUrl,
                                logoUrl
                            )
                            else -> onSaveBusinessPage(
                                bizName,
                                tagline,
                                desc,
                                catFocus,
                                bizNeighborhood,
                                hours,
                                handle,
                                tags,
                                isActive,
                                bizLat,
                                bizLon,
                                bizRegion
                            )
                        }
                    }
                },
                modifier = Modifier.testTag("save_business_page_button")
            ) {
                Text("Publish")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CountryRegion
import com.example.model.MarketplaceRegions

data class RegionSelection(
    val countryCode: String = MarketplaceRegions.defaultCountryCode(),
    val countryName: String = MarketplaceRegions.defaultCountry().name,
    val state: String = MarketplaceRegions.defaultCountry().states.firstOrNull()?.name.orEmpty(),
    val city: String = MarketplaceRegions.defaultCountry().defaultCity,
    val locality: String = MarketplaceRegions.defaultCountry().states.firstOrNull()
        ?.cities?.firstOrNull()?.localities?.firstOrNull().orEmpty(),
    val locationName: String = MarketplaceRegions.computeDefaultLocationName(
        locality = MarketplaceRegions.defaultCountry().states.firstOrNull()
            ?.cities?.firstOrNull()?.localities?.firstOrNull().orEmpty(),
        city = MarketplaceRegions.defaultCountry().defaultCity,
        state = MarketplaceRegions.defaultCountry().states.firstOrNull()?.name.orEmpty(),
        fallback = MarketplaceRegions.defaultCountry().name
    )
) {
    companion object {
        fun fromFields(
            countryCode: String?,
            countryName: String?,
            state: String?,
            city: String?,
            locality: String?,
            fallbackLocationName: String?,
            fallbackCountryCode: String = MarketplaceRegions.defaultCountryCode()
        ): RegionSelection {
            val resolvedCountry = MarketplaceRegions.findCountry(countryCode?.takeIf { it.isNotBlank() })
                ?: MarketplaceRegions.findCountryByNameOrCode(countryName)
                ?: MarketplaceRegions.findCountry(fallbackCountryCode)
                ?: MarketplaceRegions.defaultCountry()
            val cleanState = state?.trim().orEmpty()
            val cleanCity = city?.trim().orEmpty()
            val cleanLocality = locality?.trim().orEmpty()
            val computedName = MarketplaceRegions.computeDefaultLocationName(
                locality = cleanLocality,
                city = cleanCity,
                state = cleanState,
                fallback = fallbackLocationName?.trim().orEmpty()
            )
            return RegionSelection(
                countryCode = resolvedCountry.code,
                countryName = resolvedCountry.name,
                state = cleanState,
                city = cleanCity,
                locality = cleanLocality,
                locationName = computedName.ifBlank { resolvedCountry.name }
            )
        }
    }
}

private fun String.toTagSlug(): String =
    lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')

private data class DropdownOption<T>(
    val value: T,
    val label: String,
    val subtitle: String? = null,
    val tagSuffix: String = label.toTagSlug()
)

private data class SearchJumpResult(
    val countryCode: String,
    val countryFlag: String,
    val countryName: String,
    val state: String?,
    val city: String?,
    val locality: String?,
    val displayTitle: String,
    val displaySubtitle: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> RegionDropdownField(
    label: String,
    selectedLabel: String,
    options: List<DropdownOption<T>>,
    isOptionSelected: (T) -> Boolean,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    fieldTestTag: String = "",
    itemTagPrefix: String = "",
    enabled: Boolean = true,
    compact: Boolean = false,
    leadingIcon: @Composable (() -> Unit)? = null
) {
    var expanded by remember { mutableStateOf(false) }
    val useSearchDialog = options.size > 14

    if (useSearchDialog) {
        var menuQuery by remember(expanded) { mutableStateOf("") }
        Box(modifier = modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = selectedLabel,
                onValueChange = {},
                readOnly = true,
                enabled = enabled,
                singleLine = true,
                label = {
                    Text(
                        text = label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium
                    )
                },
                textStyle = if (compact) {
                    MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                } else {
                    MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                },
                leadingIcon = leadingIcon,
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search $label",
                        modifier = Modifier.size(18.dp)
                    )
                },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.background,
                    unfocusedContainerColor = MaterialTheme.colorScheme.background
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable(enabled = enabled) { expanded = true }
                    .then(if (fieldTestTag.isNotBlank()) Modifier.testTag(fieldTestTag) else Modifier)
            )
        }
        if (expanded && enabled) {
            val filtered = remember(options, menuQuery) {
                val q = menuQuery.trim().lowercase()
                if (q.isEmpty()) options
                else options.filter {
                    it.label.lowercase().contains(q) || (it.subtitle?.lowercase()?.contains(q) == true)
                }
            }
            AlertDialog(
                onDismissRequest = { expanded = false },
                title = { Text("Select $label") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = menuQuery,
                            onValueChange = { menuQuery = it },
                            placeholder = { Text("Search ${label.lowercase()}...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            trailingIcon = {
                                if (menuQuery.isNotEmpty()) {
                                    IconButton(onClick = { menuQuery = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear search", modifier = Modifier.size(16.dp))
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (fieldTestTag.isNotBlank()) Modifier.testTag("${fieldTestTag}_search") else Modifier)
                        )
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp)
                                .then(if (fieldTestTag.isNotBlank()) Modifier.testTag("${fieldTestTag}_list") else Modifier)
                        ) {
                            if (filtered.isEmpty()) {
                                item(key = "region_empty_match") {
                                    Text(
                                        text = "No matches for \"$menuQuery\"",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 16.dp, horizontal = 4.dp)
                                    )
                                }
                            } else {
                                items(filtered, key = { "${it.tagSuffix}_${it.label}" }) { option ->
                                    val isSelected = isOptionSelected(option.value)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clickable {
                                                expanded = false
                                                onSelect(option.value)
                                            }
                                            .padding(horizontal = 8.dp, vertical = 10.dp)
                                            .then(
                                                if (itemTagPrefix.isNotBlank()) {
                                                    Modifier.testTag("${itemTagPrefix}_${option.tagSuffix}")
                                                } else Modifier
                                            )
                                    ) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = option.label,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                            if (!option.subtitle.isNullOrBlank()) {
                                                Text(
                                                    text = option.subtitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "Selected",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { expanded = false }) { Text("Close") }
                }
            )
        }
        return
    }

    ExposedDropdownMenuBox(
        expanded = expanded && enabled,
        onExpandedChange = { if (enabled) expanded = it },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            singleLine = true,
            label = {
                Text(
                    text = label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium
                )
            },
            textStyle = if (compact) {
                MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
            } else {
                MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
            },
            leadingIcon = leadingIcon,
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded && enabled)
            },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.background,
                unfocusedContainerColor = MaterialTheme.colorScheme.background
            ),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = enabled)
                .fillMaxWidth()
                .then(if (fieldTestTag.isNotBlank()) Modifier.testTag(fieldTestTag) else Modifier)
        )

        ExposedDropdownMenu(
            expanded = expanded && enabled,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 320.dp)
        ) {
            options.forEach { option ->
                val isSelected = isOptionSelected(option.value)
                DropdownMenuItem(
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            if (!option.subtitle.isNullOrBlank()) {
                                Text(
                                    text = option.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else null,
                    onClick = {
                        expanded = false
                        onSelect(option.value)
                    },
                    modifier = if (itemTagPrefix.isNotBlank()) {
                        Modifier.testTag("${itemTagPrefix}_${option.tagSuffix}")
                    } else {
                        Modifier
                    }
                )
            }
        }
    }
}

@Composable
fun RegionFilterBar(
    selectedCountryCode: String?,
    selectedState: String?,
    selectedCity: String?,
    selectedLocality: String?,
    onSelectCountry: (String?) -> Unit,
    onSelectState: (String?) -> Unit,
    onSelectCity: (String?) -> Unit,
    onSelectLocality: (String?) -> Unit,
    onClearLocation: () -> Unit,
    modifier: Modifier = Modifier,
    detectedCountryCode: String? = null,
    onResetToDetectedCountry: (() -> Unit)? = null,
    onSelectRegion: ((countryCode: String?, state: String?, city: String?, locality: String?) -> Unit)? = null
) {
    var showRegionSheet by remember { mutableStateOf(false) }

    val activeCountry = MarketplaceRegions.findCountry(selectedCountryCode)
    val detectedCountry = remember(detectedCountryCode) {
        MarketplaceRegions.findCountry(detectedCountryCode)
    }
    val orderedCountries = remember { MarketplaceRegions.orderedCountries() }
    val states = remember(activeCountry?.code) {
        MarketplaceRegions.statesFor(activeCountry?.code)
    }
    val cities = remember(activeCountry?.code, selectedState) {
        if (activeCountry == null) emptyList()
        else MarketplaceRegions.citiesFor(activeCountry.code, selectedState)
    }
    val localities = remember(activeCountry?.code, selectedState, selectedCity) {
        if (activeCountry == null || selectedCity.isNullOrBlank()) emptyList()
        else MarketplaceRegions.localitiesFor(activeCountry.code, selectedState, selectedCity)
    }

    val summaryText = remember(activeCountry, selectedState, selectedCity, selectedLocality) {
        if (activeCountry == null) {
            "All Countries"
        } else {
            val parts = listOfNotNull(
                "${activeCountry.flagEmoji} ${activeCountry.name}",
                selectedState?.takeIf { it.isNotBlank() },
                selectedCity?.takeIf { it.isNotBlank() },
                selectedLocality?.takeIf { it.isNotBlank() }
            )
            parts.joinToString(" · ")
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Single Compact Location Selector Bar
        Surface(
            onClick = { showRegionSheet = true },
            color = if (activeCountry != null) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = if (activeCountry != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(14.dp)
                )
                .testTag("region_picker_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = if (activeCountry != null) Icons.Filled.LocationOn else Icons.Filled.Public,
                        contentDescription = "Select location",
                        tint = if (activeCountry != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (activeCountry != null) {
                        IconButton(
                            onClick = onClearLocation,
                            modifier = Modifier.testTag("clear_region_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Reset location filter",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Choose region",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(20.dp)
                    )
                }
            }
        }

        // One-tap cross-country search & snap-back to detected country
        val isAllCountries = activeCountry == null
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            FilterChip(
                selected = isAllCountries,
                onClick = {
                    if (isAllCountries) {
                        showRegionSheet = true
                    } else {
                        onClearLocation()
                    }
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Public,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = {
                    Text(
                        text = if (isAllCountries) "All Countries" else "Search All Countries",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                },
                modifier = Modifier.testTag("quick_all_countries_chip")
            )
            if (detectedCountry != null &&
                onResetToDetectedCountry != null &&
                !selectedCountryCode.equals(detectedCountry.code, ignoreCase = true)
            ) {
                FilterChip(
                    selected = false,
                    onClick = onResetToDetectedCountry,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = "My country: ${detectedCountry.flagEmoji} ${detectedCountry.code}",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("quick_my_country_chip")
                )
            }
        }

        // Smooth Cascading State -> City/Town -> Village/Locality Dropdowns when a Country is selected
        AnimatedVisibility(
            visible = activeCountry != null && states.isNotEmpty(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val stateOptions = remember(states) {
                        listOf(
                            DropdownOption<String?>(
                                value = null,
                                label = "All States (${states.size})",
                                tagSuffix = "all"
                            )
                        ) + states.map { st ->
                            DropdownOption<String?>(
                                value = st.name,
                                label = st.name,
                                subtitle = "${st.cities.size} cities & areas",
                                tagSuffix = st.name.toTagSlug()
                            )
                        }
                    }
                    RegionDropdownField(
                        label = "State / Region",
                        selectedLabel = selectedState?.takeIf { it.isNotBlank() } ?: "All States",
                        options = stateOptions,
                        isOptionSelected = { opt ->
                            if (opt == null) selectedState.isNullOrBlank()
                            else selectedState.equals(opt, ignoreCase = true)
                        },
                        onSelect = { st -> onSelectState(st) },
                        fieldTestTag = "filter_state_dropdown",
                        itemTagPrefix = "filter_state_option",
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )

                    val cityOptions = remember(cities) {
                        listOf(
                            DropdownOption<String?>(
                                value = null,
                                label = "All Cities (${cities.size})",
                                tagSuffix = "all"
                            )
                        ) + cities.map { ct ->
                            DropdownOption<String?>(
                                value = ct.name,
                                label = ct.name,
                                subtitle = "${ct.localities.size} villages & localities",
                                tagSuffix = ct.name.toTagSlug()
                            )
                        }
                    }
                    RegionDropdownField(
                        label = "City / Town",
                        selectedLabel = selectedCity?.takeIf { it.isNotBlank() } ?: "All Cities",
                        options = cityOptions,
                        isOptionSelected = { opt ->
                            if (opt == null) selectedCity.isNullOrBlank()
                            else selectedCity.equals(opt, ignoreCase = true)
                        },
                        onSelect = { ct -> onSelectCity(ct) },
                        fieldTestTag = "filter_city_dropdown",
                        itemTagPrefix = "filter_city_option",
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                AnimatedVisibility(
                    visible = !selectedCity.isNullOrBlank() && localities.isNotEmpty(),
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    val locOptions = remember(localities) {
                        listOf(
                            DropdownOption<String?>(
                                value = null,
                                label = "All Villages & Localities (${localities.size})",
                                tagSuffix = "all"
                            )
                        ) + localities.map { loc ->
                            DropdownOption<String?>(
                                value = loc,
                                label = loc,
                                tagSuffix = loc.toTagSlug()
                            )
                        }
                    }
                    RegionDropdownField(
                        label = "Village / Locality",
                        selectedLabel = selectedLocality?.takeIf { it.isNotBlank() } ?: "All Villages & Areas",
                        options = locOptions,
                        isOptionSelected = { opt ->
                            if (opt == null) selectedLocality.isNullOrBlank()
                            else selectedLocality.equals(opt, ignoreCase = true)
                        },
                        onSelect = { loc -> onSelectLocality(loc) },
                        fieldTestTag = "filter_locality_dropdown",
                        itemTagPrefix = "filter_locality_option",
                        compact = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showRegionSheet) {
        RegionPickerBottomSheet(
            selectedCountryCode = selectedCountryCode,
            selectedState = selectedState,
            selectedCity = selectedCity,
            selectedLocality = selectedLocality,
            allowAllCountries = true,
            onDismiss = { showRegionSheet = false },
            onSelectRegion = { code, stateName, cityName, localityName ->
                if (code.isNullOrBlank()) {
                    onClearLocation()
                } else if (onSelectRegion != null) {
                    onSelectRegion(
                        code,
                        stateName?.takeIf { it.isNotBlank() },
                        cityName?.takeIf { it.isNotBlank() },
                        localityName?.takeIf { it.isNotBlank() }
                    )
                } else {
                    onSelectCountry(code)
                    if (!stateName.isNullOrBlank()) onSelectState(stateName) else onSelectState(null)
                    if (!cityName.isNullOrBlank()) onSelectCity(cityName) else onSelectCity(null)
                    if (!localityName.isNullOrBlank()) onSelectLocality(localityName) else onSelectLocality(null)
                }
                showRegionSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegionPickerBottomSheet(
    selectedCountryCode: String?,
    selectedState: String?,
    selectedCity: String?,
    selectedLocality: String?,
    allowAllCountries: Boolean,
    onDismiss: () -> Unit,
    onSelectRegion: (countryCode: String?, state: String?, city: String?, locality: String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var search by remember { mutableStateOf("") }
    var draftCountryCode by remember(selectedCountryCode) { mutableStateOf(selectedCountryCode) }
    var draftState by remember(selectedState) { mutableStateOf(selectedState) }
    var draftCity by remember(selectedCity) { mutableStateOf(selectedCity) }
    var draftLocality by remember(selectedLocality) { mutableStateOf(selectedLocality) }

    val draftCountry: CountryRegion? = MarketplaceRegions.findCountry(draftCountryCode)
    val orderedCountries = remember { MarketplaceRegions.orderedCountries() }
    val states = remember(draftCountry?.code) {
        MarketplaceRegions.statesFor(draftCountry?.code)
    }
    val cities = remember(draftCountry?.code, draftState) {
        MarketplaceRegions.citiesFor(draftCountry?.code, draftState)
    }
    val localities = remember(draftCountry?.code, draftState, draftCity) {
        MarketplaceRegions.localitiesFor(draftCountry?.code, draftState, draftCity)
    }

    val q = search.trim().lowercase()
    val quickMatches = remember(q) {
        if (q.length < 2) {
            emptyList()
        } else {
            val hits = mutableListOf<SearchJumpResult>()
            for (c in orderedCountries) {
                if (c.name.lowercase().contains(q) || c.code.lowercase() == q) {
                    hits += SearchJumpResult(
                        countryCode = c.code,
                        countryFlag = c.flagEmoji,
                        countryName = c.name,
                        state = null,
                        city = null,
                        locality = null,
                        displayTitle = "${c.flagEmoji} ${c.name}",
                        displaySubtitle = "${c.states.size} states/regions · Currency ${c.currencyCode} (${c.currencySymbol})"
                    )
                }
                for (st in c.states) {
                    if (st.name.lowercase().contains(q)) {
                        hits += SearchJumpResult(
                            countryCode = c.code,
                            countryFlag = c.flagEmoji,
                            countryName = c.name,
                            state = st.name,
                            city = null,
                            locality = null,
                            displayTitle = "${c.flagEmoji} ${st.name}",
                            displaySubtitle = "State / Region in ${c.name} · ${st.cities.size} cities"
                        )
                    }
                    for (ct in st.cities) {
                        if (ct.name.lowercase().contains(q)) {
                            hits += SearchJumpResult(
                                countryCode = c.code,
                                countryFlag = c.flagEmoji,
                                countryName = c.name,
                                state = st.name,
                                city = ct.name,
                                locality = null,
                                displayTitle = "${c.flagEmoji} ${ct.name}",
                                displaySubtitle = "${st.name}, ${c.name} · ${ct.localities.size} villages & localities"
                            )
                        }
                        for (loc in ct.localities) {
                            if (loc.lowercase().contains(q)) {
                                hits += SearchJumpResult(
                                    countryCode = c.code,
                                    countryFlag = c.flagEmoji,
                                    countryName = c.name,
                                    state = st.name,
                                    city = ct.name,
                                    locality = loc,
                                    displayTitle = "${c.flagEmoji} $loc",
                                    displaySubtitle = "${ct.name}, ${st.name} · ${c.name}"
                                )
                            }
                        }
                    }
                }
                if (hits.size >= 14) break
            }
            hits.take(12)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.TravelExplore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = "Select Location",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Country, State, City/Town & Village/Locality",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Quick search any state, city, village (e.g. Bavaria, Sekinchan, Flåm)...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("region_sheet_search_input")
            )

            AnimatedVisibility(visible = quickMatches.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(
                            text = "Instant Matches",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                        quickMatches.forEachIndexed { idx, hit ->
                            Surface(
                                onClick = {
                                    draftCountryCode = hit.countryCode
                                    draftState = hit.state
                                    draftCity = hit.city
                                    draftLocality = hit.locality
                                    search = ""
                                },
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .padding(vertical = 2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Place,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = hit.displayTitle,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        Text(
                                            text = hit.displaySubtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            if (idx < quickMatches.lastIndex) {
                                Spacer(modifier = Modifier.height(2.dp))
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(end = 4.dp)
            ) {
                if (allowAllCountries) {
                    item {
                        FilterChip(
                            selected = draftCountry == null,
                            onClick = {
                                draftCountryCode = null
                                draftState = null
                                draftCity = null
                                draftLocality = null
                            },
                            label = { Text("🌍 All") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            modifier = Modifier.testTag("country_chip_all")
                        )
                    }
                }
                items(orderedCountries, key = { it.code }) { country ->
                    val selected = draftCountry?.code == country.code
                    FilterChip(
                        selected = selected,
                        onClick = {
                            draftCountryCode = country.code
                            if (!allowAllCountries) {
                                val firstSt = country.states.firstOrNull()
                                val firstCt = firstSt?.cities?.firstOrNull()
                                draftState = firstSt?.name
                                draftCity = firstCt?.name
                                draftLocality = firstCt?.localities?.firstOrNull()
                            } else {
                                draftState = null
                                draftCity = null
                                draftLocality = null
                            }
                        },
                        label = {
                            Text("${country.flagEmoji} ${if (country.code == "GB") "UK" else country.name}")
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondary,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier.testTag("country_chip_${country.code.lowercase()}")
                    )
                }
            }

            val countryOptions = remember(allowAllCountries, orderedCountries) {
                val base = if (allowAllCountries) {
                    listOf(
                        DropdownOption<String?>(
                            value = null,
                            label = "🌍 All Countries (Global)",
                            subtitle = "Browse classifieds worldwide with local currency & units",
                            tagSuffix = "all"
                        )
                    )
                } else {
                    emptyList()
                }
                base + orderedCountries.map { c ->
                    DropdownOption<String?>(
                        value = c.code,
                        label = "${c.flagEmoji} ${c.name} (${c.currencySymbol})",
                        subtitle = "${c.states.size} states / regions · ${c.currencyCode}",
                        tagSuffix = c.code.lowercase()
                    )
                }
            }

            RegionDropdownField(
                label = "1. Country & Currency",
                selectedLabel = draftCountry?.let { "${it.flagEmoji} ${it.name} (${it.currencySymbol})" }
                    ?: "🌍 All Countries",
                options = countryOptions,
                isOptionSelected = { opt ->
                    if (opt == null) draftCountry == null
                    else draftCountry?.code.equals(opt, ignoreCase = true)
                },
                onSelect = { code ->
                    if (code != draftCountryCode) {
                        draftCountryCode = code
                        if (!allowAllCountries && code != null) {
                            val resolved = MarketplaceRegions.findCountry(code)
                            val firstSt = resolved?.states?.firstOrNull()
                            val firstCt = firstSt?.cities?.firstOrNull()
                            draftState = firstSt?.name
                            draftCity = firstCt?.name
                            draftLocality = firstCt?.localities?.firstOrNull()
                        } else {
                            draftState = null
                            draftCity = null
                            draftLocality = null
                        }
                    }
                },
                fieldTestTag = "sheet_country_dropdown",
                itemTagPrefix = "sheet_country_option",
                leadingIcon = {
                    Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            )

            AnimatedVisibility(visible = draftCountry != null && states.isNotEmpty()) {
                val stateOptions = remember(allowAllCountries, states) {
                    val base = if (allowAllCountries) {
                        listOf(
                            DropdownOption<String?>(
                                value = null,
                                label = "All States (${states.size})",
                                tagSuffix = "all"
                            )
                        )
                    } else {
                        emptyList()
                    }
                    base + states.map { st ->
                        DropdownOption<String?>(
                            value = st.name,
                            label = st.name,
                            subtitle = "${st.cities.size} cities & towns",
                            tagSuffix = st.name.toTagSlug()
                        )
                    }
                }
                RegionDropdownField(
                    label = "2. State / Province (${states.size})",
                    selectedLabel = draftState?.takeIf { it.isNotBlank() } ?: "All States",
                    options = stateOptions,
                    isOptionSelected = { opt ->
                        if (opt == null) draftState.isNullOrBlank()
                        else draftState.equals(opt, ignoreCase = true)
                    },
                    onSelect = { st ->
                        draftState = st
                        if (!allowAllCountries && st != null) {
                            val firstCt = MarketplaceRegions.citiesFor(draftCountry?.code, st).firstOrNull()
                            draftCity = firstCt?.name
                            draftLocality = firstCt?.localities?.firstOrNull()
                        } else {
                            draftCity = null
                            draftLocality = null
                        }
                    },
                    fieldTestTag = "sheet_state_dropdown",
                    itemTagPrefix = "sheet_state_option"
                )
            }

            AnimatedVisibility(visible = draftCountry != null && cities.isNotEmpty()) {
                val cityOptions = remember(allowAllCountries, cities) {
                    val base = if (allowAllCountries) {
                        listOf(
                            DropdownOption<String?>(
                                value = null,
                                label = "All Cities & Towns (${cities.size})",
                                tagSuffix = "all"
                            )
                        )
                    } else {
                        emptyList()
                    }
                    base + cities.map { ct ->
                        DropdownOption<String?>(
                            value = ct.name,
                            label = ct.name,
                            subtitle = "${ct.localities.size} villages & localities",
                            tagSuffix = ct.name.toTagSlug()
                        )
                    }
                }
                RegionDropdownField(
                    label = "3. City / Town (${cities.size})",
                    selectedLabel = draftCity?.takeIf { it.isNotBlank() } ?: "All Cities & Towns",
                    options = cityOptions,
                    isOptionSelected = { opt ->
                        if (opt == null) draftCity.isNullOrBlank()
                        else draftCity.equals(opt, ignoreCase = true)
                    },
                    onSelect = { ct ->
                        draftCity = ct
                        if (ct != null && draftState.isNullOrBlank() && draftCountry != null) {
                            draftState = draftCountry.states.firstOrNull { s ->
                                s.cities.any { it.name.equals(ct, ignoreCase = true) }
                            }?.name
                        }
                        if (!allowAllCountries && ct != null) {
                            draftLocality = MarketplaceRegions.localitiesFor(
                                draftCountry?.code,
                                draftState,
                                ct
                            ).firstOrNull()
                        } else {
                            draftLocality = null
                        }
                    },
                    fieldTestTag = "sheet_city_dropdown",
                    itemTagPrefix = "sheet_city_option"
                )
            }

            AnimatedVisibility(visible = draftCountry != null && !draftCity.isNullOrBlank() && localities.isNotEmpty()) {
                val locOptions = remember(allowAllCountries, localities) {
                    val base = if (allowAllCountries) {
                        listOf(
                            DropdownOption<String?>(
                                value = null,
                                label = "All Villages & Localities (${localities.size})",
                                tagSuffix = "all"
                            )
                        )
                    } else {
                        emptyList()
                    }
                    base + localities.map { loc ->
                        DropdownOption<String?>(
                            value = loc,
                            label = loc,
                            tagSuffix = loc.toTagSlug()
                        )
                    }
                }
                RegionDropdownField(
                    label = "4. Village / Locality (${localities.size})",
                    selectedLabel = draftLocality?.takeIf { it.isNotBlank() } ?: "All Villages & Localities",
                    options = locOptions,
                    isOptionSelected = { opt ->
                        if (opt == null) draftLocality.isNullOrBlank()
                        else draftLocality.equals(opt, ignoreCase = true)
                    },
                    onSelect = { loc -> draftLocality = loc },
                    fieldTestTag = "sheet_locality_dropdown",
                    itemTagPrefix = "sheet_locality_option"
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 16.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (allowAllCountries) {
                            onSelectRegion(null, null, null, null)
                        } else {
                            onDismiss()
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (allowAllCountries) "Show All" else "Cancel")
                }
                Button(
                    onClick = {
                        onSelectRegion(draftCountryCode, draftState, draftCity, draftLocality)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("apply_region_picker_button")
                ) {
                    Text("Apply")
                }
            }
        }
    }
}

@Composable
fun RegionFormSelector(
    selection: RegionSelection,
    onSelectionChange: (RegionSelection) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSheet by remember { mutableStateOf(false) }

    val country = MarketplaceRegions.findCountry(selection.countryCode)
        ?: MarketplaceRegions.countries.first()
    val orderedCountries = remember { MarketplaceRegions.orderedCountries() }
    val states = remember(country.code) { MarketplaceRegions.statesFor(country.code) }
    val cities = remember(country.code, selection.state) {
        MarketplaceRegions.citiesFor(country.code, selection.state.takeIf { it.isNotBlank() })
    }
    val localities = remember(country.code, selection.state, selection.city) {
        MarketplaceRegions.localitiesFor(
            country.code,
            selection.state.takeIf { it.isNotBlank() },
            selection.city.takeIf { it.isNotBlank() }
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Active Summary Header + Searchable Sheet Trigger
        Surface(
            onClick = { showSheet = true },
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                .testTag("form_region_picker_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationCity,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "Selected Area · Currency ${country.currencyCode} (${country.currencySymbol})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = MarketplaceRegions.formatLocationLine(
                                countryCode = selection.countryCode,
                                countryName = selection.countryName,
                                state = selection.state,
                                city = selection.city,
                                locality = selection.locality,
                                fallbackLocation = selection.locationName
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                TextButton(onClick = { showSheet = true }) {
                    Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Search")
                }
            }
        }

        // 1. Country & Currency Cascading Dropdown
        val countryOptions = remember(orderedCountries) {
            orderedCountries.map { c ->
                DropdownOption(
                    value = c,
                    label = "${c.flagEmoji} ${c.name} (${c.currencySymbol})",
                    subtitle = "${c.states.size} states / regions · ${c.currencyCode}",
                    tagSuffix = c.code.lowercase()
                )
            }
        }
        RegionDropdownField(
            label = "1. Country",
            selectedLabel = "${country.flagEmoji} ${country.name} (${country.currencySymbol})",
            options = countryOptions,
            isOptionSelected = { it.code.equals(country.code, ignoreCase = true) },
            onSelect = { c ->
                val firstState = c.states.firstOrNull()
                val firstCity = firstState?.cities?.firstOrNull()
                val firstLoc = firstCity?.localities?.firstOrNull().orEmpty()
                val nextState = firstState?.name.orEmpty()
                val nextCity = firstCity?.name.orEmpty()
                onSelectionChange(
                    RegionSelection(
                        countryCode = c.code,
                        countryName = c.name,
                        state = nextState,
                        city = nextCity,
                        locality = firstLoc,
                        locationName = MarketplaceRegions.computeDefaultLocationName(
                            firstLoc, nextCity, nextState, c.name
                        )
                    )
                )
            },
            fieldTestTag = "form_country_dropdown",
            itemTagPrefix = "form_country_option",
            leadingIcon = {
                Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        )

        // 2. State / Province Cascading Dropdown
        if (states.isNotEmpty()) {
            val stateOptions = remember(states) {
                states.map { st ->
                    DropdownOption(
                        value = st,
                        label = st.name,
                        subtitle = "${st.cities.size} cities & towns",
                        tagSuffix = st.name.toTagSlug()
                    )
                }
            }
            RegionDropdownField(
                label = "2. State / Region (${states.size} available)",
                selectedLabel = selection.state.ifBlank { "Choose state or region" },
                options = stateOptions,
                isOptionSelected = { it.name.equals(selection.state, ignoreCase = true) },
                onSelect = { st ->
                    val firstCity = st.cities.firstOrNull()
                    val firstLoc = firstCity?.localities?.firstOrNull().orEmpty()
                    val nextCity = firstCity?.name.orEmpty()
                    onSelectionChange(
                        selection.copy(
                            countryCode = country.code,
                            countryName = country.name,
                            state = st.name,
                            city = nextCity,
                            locality = firstLoc,
                            locationName = MarketplaceRegions.computeDefaultLocationName(
                                firstLoc, nextCity, st.name, country.name
                            )
                        )
                    )
                },
                fieldTestTag = "form_state_dropdown",
                itemTagPrefix = "form_state_option"
            )
        }

        // 3. City / Town Cascading Dropdown
        if (cities.isNotEmpty()) {
            val cityOptions = remember(cities) {
                cities.map { ct ->
                    DropdownOption(
                        value = ct,
                        label = ct.name,
                        subtitle = "${ct.localities.size} villages & localities",
                        tagSuffix = ct.name.toTagSlug()
                    )
                }
            }
            RegionDropdownField(
                label = "3. City / Town (${cities.size} available)",
                selectedLabel = selection.city.ifBlank { "Choose city or town" },
                options = cityOptions,
                isOptionSelected = { it.name.equals(selection.city, ignoreCase = true) },
                onSelect = { ct ->
                    val firstLoc = ct.localities.firstOrNull().orEmpty()
                    val resolvedState = selection.state.ifBlank {
                        country.states.firstOrNull { s -> s.cities.any { it.name == ct.name } }?.name.orEmpty()
                    }
                    onSelectionChange(
                        selection.copy(
                            countryCode = country.code,
                            countryName = country.name,
                            state = resolvedState,
                            city = ct.name,
                            locality = firstLoc,
                            locationName = MarketplaceRegions.computeDefaultLocationName(
                                firstLoc, ct.name, resolvedState, country.name
                            )
                        )
                    )
                },
                fieldTestTag = "form_city_dropdown",
                itemTagPrefix = "form_city_option"
            )
        }

        // 4. Village / Locality Cascading Dropdown
        if (localities.isNotEmpty()) {
            val locOptions = remember(localities) {
                localities.map { loc ->
                    DropdownOption(
                        value = loc,
                        label = loc,
                        tagSuffix = loc.toTagSlug()
                    )
                }
            }
            RegionDropdownField(
                label = "4. Village / Locality (${localities.size} available)",
                selectedLabel = selection.locality.ifBlank { "Choose village or neighborhood" },
                options = locOptions,
                isOptionSelected = { it.equals(selection.locality, ignoreCase = true) },
                onSelect = { loc ->
                    onSelectionChange(
                        selection.copy(
                            locality = loc,
                            locationName = MarketplaceRegions.computeDefaultLocationName(
                                loc, selection.city, selection.state, country.name
                            )
                        )
                    )
                },
                fieldTestTag = "form_locality_dropdown",
                itemTagPrefix = "form_locality_option"
            )
        }
    }

    if (showSheet) {
        RegionPickerBottomSheet(
            selectedCountryCode = selection.countryCode,
            selectedState = selection.state.takeIf { it.isNotBlank() },
            selectedCity = selection.city.takeIf { it.isNotBlank() },
            selectedLocality = selection.locality.takeIf { it.isNotBlank() },
            allowAllCountries = false,
            onDismiss = { showSheet = false },
            onSelectRegion = { code, st, ct, loc ->
                val resolved = MarketplaceRegions.findCountry(code) ?: country
                val resolvedState = st.orEmpty()
                val resolvedCity = ct.orEmpty()
                val resolvedLoc = loc.orEmpty()
                onSelectionChange(
                    RegionSelection(
                        countryCode = resolved.code,
                        countryName = resolved.name,
                        state = resolvedState,
                        city = resolvedCity,
                        locality = resolvedLoc,
                        locationName = MarketplaceRegions.computeDefaultLocationName(
                            resolvedLoc, resolvedCity, resolvedState, resolved.name
                        )
                    )
                )
                showSheet = false
            }
        )
    }
}

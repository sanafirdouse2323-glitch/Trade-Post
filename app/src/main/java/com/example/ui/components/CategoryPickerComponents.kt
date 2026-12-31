package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Work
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CategoryLevel1
import com.example.model.CategorySelection
import com.example.model.HomeCategoryShortcut
import com.example.model.MarketplaceCategories

private fun String.toCatTagSlug(): String =
    lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')

fun categoryLevel1Icon(idOrName: String): ImageVector = when (idOrName.lowercase()) {
    "autos" -> Icons.Filled.DirectionsCar
    "property" -> Icons.Filled.Apartment
    "electronics" -> Icons.Filled.Devices
    "home_personal", "home & personal items" -> Icons.Filled.Home
    "leisure_sports_hobbies", "leisure / sports / hobbies" -> Icons.Filled.SportsEsports
    "jobs_services", "jobs & services" -> Icons.Filled.Work
    "business_to_business", "business to business" -> Icons.Filled.Store
    "pets" -> Icons.Filled.Pets
    "travel" -> Icons.Filled.Flight
    "community" -> Icons.Filled.Groups
    "boats" -> Icons.Filled.DirectionsBoat
    "everything_else", "everything else" -> Icons.Filled.Apps
    else -> Icons.Filled.Category
}

private data class CatDropdownOption<T>(
    val value: T,
    val label: String,
    val subtitle: String? = null,
    val tagSuffix: String = label.toCatTagSlug()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> CategoryDropdownField(
    label: String,
    selectedLabel: String,
    options: List<CatDropdownOption<T>>,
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
        androidx.compose.foundation.layout.Box(modifier = modifier.fillMaxWidth()) {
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
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable(
                        enabled = enabled,
                        role = Role.Button,
                        onClickLabel = "Open $label picker"
                    ) { expanded = true }
                    .then(if (fieldTestTag.isNotBlank()) Modifier.testTag(fieldTestTag) else Modifier)
            )
        }

        if (expanded && enabled) {
            val filteredOptions = remember(options, menuQuery) {
                val q = menuQuery.trim().lowercase()
                if (q.isEmpty()) options
                else options.filter {
                    it.label.lowercase().contains(q) ||
                        it.subtitle.orEmpty().lowercase().contains(q)
                }
            }
            AlertDialog(
                onDismissRequest = { expanded = false },
                title = {
                    Text(
                        text = "$label (${options.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = menuQuery,
                            onValueChange = { menuQuery = it },
                            placeholder = { Text("Filter options...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            trailingIcon = {
                                if (menuQuery.isNotEmpty()) {
                                    IconButton(onClick = { menuQuery = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear filter")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("${fieldTestTag}_search_input")
                        )
                        Text(
                            text = "${filteredOptions.size} matching",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp)
                        ) {
                            items(filteredOptions, key = { "${it.tagSuffix}_${it.label}" }) { option ->
                                val isSelected = isOptionSelected(option.value)
                                Surface(
                                    onClick = {
                                        expanded = false
                                        onSelect(option.value)
                                    },
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .then(
                                            if (itemTagPrefix.isNotBlank()) {
                                                Modifier.testTag("${itemTagPrefix}_${option.tagSuffix}")
                                            } else {
                                                Modifier
                                            }
                                        )
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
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
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { expanded = false }) {
                        Text("Close")
                    }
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
fun CategoryFilterBar(
    selectedL1: String?,
    selectedL2: String?,
    selectedL3: String?,
    selectedL4: String?,
    onSelectL1: (String?) -> Unit,
    onSelectL2: (String?) -> Unit,
    onSelectL3: (String?) -> Unit,
    onSelectL4: (String?) -> Unit,
    onSelectPath: (String?, String?, String?, String?) -> Unit,
    onClearCategory: () -> Unit,
    modifier: Modifier = Modifier,
    onHomeShortcutClick: (HomeCategoryShortcut) -> Unit = { shortcut ->
        onSelectPath(shortcut.level1, shortcut.level2, null, null)
    },
    countryCode: String = ""
) {
    var showCategorySheet by remember { mutableStateOf(false) }

    val activeL1 = MarketplaceCategories.findLevel1(selectedL1)
    val level2Options = remember(activeL1?.name, countryCode) {
        MarketplaceCategories.level2For(activeL1?.name, countryCode)
    }
    val level3Options = remember(activeL1?.name, selectedL2, countryCode) {
        if (activeL1 == null || selectedL2.isNullOrBlank()) emptyList()
        else MarketplaceCategories.level3For(activeL1.name, selectedL2, countryCode)
    }
    val level4Options = remember(activeL1?.name, selectedL2, selectedL3, countryCode) {
        if (activeL1 == null || selectedL2.isNullOrBlank() || selectedL3.isNullOrBlank()) emptyList()
        else MarketplaceCategories.level4For(activeL1.name, selectedL2, selectedL3, countryCode)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Single Unified 8-Category Icon Strip + All + More (Full Tree)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(end = 8.dp),
            modifier = Modifier.testTag("category_chips_row")
        ) {
            item {
                FilterChip(
                    selected = activeL1 == null,
                    onClick = { onClearCategory() },
                    label = { Text("All") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("category_l1_chip_all")
                )
            }
            items(MarketplaceCategories.homeCategoryShortcuts, key = { it.id }) { shortcut ->
                val selected = selectedL1.equals(shortcut.level1, ignoreCase = true) &&
                    (shortcut.level2 == null || selectedL2.equals(shortcut.level2, ignoreCase = true))
                FilterChip(
                    selected = selected,
                    onClick = {
                        if (selected) onClearCategory() else onHomeShortcutClick(shortcut)
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = homeShortcutIcon(shortcut.id),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(shortcut.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("home_cat_${shortcut.id}")
                )
            }
            item {
                FilterChip(
                    selected = false,
                    onClick = { showCategorySheet = true },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Apps,
                            contentDescription = "All categories",
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("More") },
                    modifier = Modifier.testTag("category_picker_button")
                )
            }
        }

        // Interactive Tappable Category › Subcategory › Sub-subcategory › Type Path Bar
        AnimatedVisibility(
            visible = activeL1 != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            val l1Display = activeL1?.let {
                MarketplaceCategories.displayNameForLevel1(it.name, countryCode)
            }.orEmpty()
            val l2Display = selectedL2?.takeIf { it.isNotBlank() }?.let {
                MarketplaceCategories.displayNameForLevel2(activeL1?.name, it, countryCode)
            }
            val l3Display = selectedL3?.takeIf { it.isNotBlank() }?.let {
                MarketplaceCategories.displayNameForLevel3(activeL1?.name, selectedL2, it, countryCode)
            }
            val l4Display = selectedL4?.takeIf { it.isNotBlank() }?.let {
                MarketplaceCategories.displayNameForLevel4(activeL1?.name, selectedL2, selectedL3, it, countryCode)
            }
            val breadcrumbScroll = rememberScrollState()
            LaunchedEffect(l1Display, l2Display, l3Display, l4Display) {
                breadcrumbScroll.animateScrollTo(breadcrumbScroll.maxValue)
            }
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.56f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("active_category_breadcrumb_bar")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(breadcrumbScroll)
                            .padding(vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = activeL1?.let { categoryLevel1Icon(it.id) } ?: Icons.Filled.Category,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .size(15.dp)
                        )
                        BreadcrumbSegmentChip(
                            label = l1Display,
                            isCurrent = l2Display == null,
                            onClick = {
                                if (l2Display == null) showCategorySheet = true
                                else onSelectPath(activeL1?.name, null, null, null)
                            },
                            testTag = "breadcrumb_segment_l1"
                        )
                        if (l2Display != null) {
                            BreadcrumbSeparator()
                            BreadcrumbSegmentChip(
                                label = l2Display,
                                isCurrent = l3Display == null,
                                onClick = {
                                    if (l3Display == null) showCategorySheet = true
                                    else onSelectPath(activeL1?.name, selectedL2, null, null)
                                },
                                testTag = "breadcrumb_segment_l2"
                            )
                        }
                        if (l3Display != null) {
                            BreadcrumbSeparator()
                            BreadcrumbSegmentChip(
                                label = l3Display,
                                isCurrent = l4Display == null,
                                onClick = {
                                    if (l4Display == null) showCategorySheet = true
                                    else onSelectPath(activeL1?.name, selectedL2, selectedL3, null)
                                },
                                testTag = "breadcrumb_segment_l3"
                            )
                        }
                        if (l4Display != null) {
                            BreadcrumbSeparator()
                            BreadcrumbSegmentChip(
                                label = l4Display,
                                isCurrent = true,
                                onClick = { showCategorySheet = true },
                                testTag = "breadcrumb_segment_l4"
                            )
                        }
                    }
                    IconButton(
                        onClick = onClearCategory,
                        modifier = Modifier.testTag("clear_category_hierarchy_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Reset category filter",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Sleek 1-Row Quick Subcategory / Sub-Subcategory Drill-Down Strip
        val nextLevelItems: List<Pair<String, String>> = remember(
            activeL1?.name,
            selectedL2,
            selectedL3,
            selectedL4,
            level2Options,
            level3Options,
            level4Options,
            countryCode
        ) {
            when {
                activeL1 == null -> emptyList()
                selectedL2.isNullOrBlank() -> level2Options.map { it.name to it.displayName(countryCode) }
                selectedL3.isNullOrBlank() -> level3Options.map { it.name to it.displayName(countryCode) }
                selectedL4.isNullOrBlank() -> {
                    val l3Node = MarketplaceCategories.findLevel3(activeL1.name, selectedL2, selectedL3)
                    level4Options.map { raw -> raw to (l3Node?.displayLevel4Name(raw, countryCode) ?: raw) }
                }
                else -> emptyList()
            }
        }
        val nextLevelTag = when {
            selectedL2.isNullOrBlank() -> "l2"
            selectedL3.isNullOrBlank() -> "l3"
            else -> "l4"
        }
        AnimatedVisibility(
            visible = nextLevelItems.isNotEmpty(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(end = 8.dp),
                modifier = Modifier.testTag("category_quick_sub_row")
            ) {
                items(nextLevelItems, key = { "${nextLevelTag}_${it.first}" }) { (rawName, displayLabel) ->
                    Surface(
                        onClick = {
                            when (nextLevelTag) {
                                "l2" -> onSelectL2(rawName)
                                "l3" -> onSelectL3(rawName)
                                else -> onSelectL4(rawName)
                            }
                        },
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.testTag("quick_sub_${nextLevelTag}_${rawName.toCatTagSlug()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = displayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }

        // Cascading Level 2 -> Level 3 -> Level 4 Dropdowns
        AnimatedVisibility(
            visible = activeL1 != null && level2Options.isNotEmpty(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val l2DropdownOptions = remember(level2Options, countryCode) {
                        listOf(
                            CatDropdownOption<String?>(
                                value = null,
                                label = "All Subcategories (${level2Options.size})",
                                tagSuffix = "all"
                            )
                        ) + level2Options.map { l2 ->
                            val l3Count = l2.level3.count { it.isAvailableIn(countryCode) }
                            CatDropdownOption<String?>(
                                value = l2.name,
                                label = l2.displayName(countryCode),
                                subtitle = if (l3Count > 0) "$l3Count subcategories" else null,
                                tagSuffix = l2.name.toCatTagSlug()
                            )
                        }
                    }
                    CategoryDropdownField(
                        label = "Subcategory",
                        selectedLabel = selectedL2?.takeIf { it.isNotBlank() }?.let {
                            MarketplaceCategories.displayNameForLevel2(activeL1?.name, it, countryCode)
                        } ?: "All Subcategories",
                        options = l2DropdownOptions,
                        isOptionSelected = { opt ->
                            if (opt == null) selectedL2.isNullOrBlank()
                            else selectedL2.equals(opt, ignoreCase = true)
                        },
                        onSelect = { onSelectL2(it) },
                        fieldTestTag = "filter_cat_l2_dropdown",
                        itemTagPrefix = "filter_cat_l2_option",
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )

                    if (level3Options.isNotEmpty()) {
                        val l3DropdownOptions = remember(level3Options, countryCode) {
                            listOf(
                                CatDropdownOption<String?>(
                                    value = null,
                                    label = "All Types (${level3Options.size})",
                                    tagSuffix = "all"
                                )
                            ) + level3Options.map { l3 ->
                                val l4Count = l3.level4ForCountry(countryCode).size
                                CatDropdownOption<String?>(
                                    value = l3.name,
                                    label = l3.displayName(countryCode),
                                    subtitle = if (l4Count > 0) "$l4Count types" else null,
                                    tagSuffix = l3.name.toCatTagSlug()
                                )
                            }
                        }
                        CategoryDropdownField(
                            label = "Sub-Subcategory",
                            selectedLabel = selectedL3?.takeIf { it.isNotBlank() }?.let {
                                MarketplaceCategories.displayNameForLevel3(activeL1?.name, selectedL2, it, countryCode)
                            } ?: "All Types",
                            options = l3DropdownOptions,
                            isOptionSelected = { opt ->
                                if (opt == null) selectedL3.isNullOrBlank()
                                else selectedL3.equals(opt, ignoreCase = true)
                            },
                            onSelect = { onSelectL3(it) },
                            fieldTestTag = "filter_cat_l3_dropdown",
                            itemTagPrefix = "filter_cat_l3_option",
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = !selectedL3.isNullOrBlank() && level4Options.isNotEmpty(),
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    val activeL3Node = remember(activeL1?.name, selectedL2, selectedL3) {
                        MarketplaceCategories.findLevel3(activeL1?.name, selectedL2, selectedL3)
                    }
                    val l4DropdownOptions = remember(level4Options, activeL3Node, countryCode) {
                        listOf(
                            CatDropdownOption<String?>(
                                value = null,
                                label = "All Specific Types (${level4Options.size})",
                                tagSuffix = "all"
                            )
                        ) + level4Options.map { l4 ->
                            CatDropdownOption<String?>(
                                value = l4,
                                label = activeL3Node?.displayLevel4Name(l4, countryCode) ?: l4,
                                tagSuffix = l4.toCatTagSlug()
                            )
                        }
                    }
                    CategoryDropdownField(
                        label = "Specific Type (Level 4)",
                        selectedLabel = selectedL4?.takeIf { it.isNotBlank() }?.let {
                            MarketplaceCategories.displayNameForLevel4(activeL1?.name, selectedL2, selectedL3, it, countryCode)
                        } ?: "All Specific Types",
                        options = l4DropdownOptions,
                        isOptionSelected = { opt ->
                            if (opt == null) selectedL4.isNullOrBlank()
                            else selectedL4.equals(opt, ignoreCase = true)
                        },
                        onSelect = { onSelectL4(it) },
                        fieldTestTag = "filter_cat_l4_dropdown",
                        itemTagPrefix = "filter_cat_l4_option",
                        compact = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showCategorySheet) {
        CategoryPickerBottomSheet(
            selectedL1 = selectedL1,
            selectedL2 = selectedL2,
            selectedL3 = selectedL3,
            selectedL4 = selectedL4,
            allowAllCategories = true,
            onDismiss = { showCategorySheet = false },
            onSelectCategory = { l1, l2, l3, l4 ->
                if (l1.isNullOrBlank()) {
                    onClearCategory()
                } else {
                    onSelectPath(l1, l2, l3, l4)
                }
                showCategorySheet = false
            },
            countryCode = countryCode
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryPickerBottomSheet(
    selectedL1: String?,
    selectedL2: String?,
    selectedL3: String?,
    selectedL4: String?,
    allowAllCategories: Boolean,
    onDismiss: () -> Unit,
    onSelectCategory: (level1: String?, level2: String?, level3: String?, level4: String?) -> Unit,
    countryCode: String = ""
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var search by remember { mutableStateOf("") }
    var draftL1 by remember(selectedL1) { mutableStateOf(selectedL1) }
    var draftL2 by remember(selectedL2) { mutableStateOf(selectedL2) }
    var draftL3 by remember(selectedL3) { mutableStateOf(selectedL3) }
    var draftL4 by remember(selectedL4) { mutableStateOf(selectedL4) }

    val activeL1: CategoryLevel1? = MarketplaceCategories.findLevel1(draftL1)
    val level2List = remember(activeL1?.name, countryCode) { MarketplaceCategories.level2For(activeL1?.name, countryCode) }
    val level3List = remember(activeL1?.name, draftL2, countryCode) {
        MarketplaceCategories.level3For(activeL1?.name, draftL2, countryCode)
    }
    val level4List = remember(activeL1?.name, draftL2, draftL3, countryCode) {
        MarketplaceCategories.level4For(activeL1?.name, draftL2, draftL3, countryCode)
    }

    val quickMatches = remember(search, countryCode) {
        MarketplaceCategories.searchPaths(search, limit = 12, countryCode = countryCode)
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
                    imageVector = Icons.Filled.Category,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = "Select Category",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Browse main categories, subcategories & specific item types",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search category, brand, breed, or trade (e.g. MOT, Toyota, Plumber)...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("category_sheet_search_input")
            )

            AnimatedVisibility(visible = search.isBlank()) {
                val quickJumps = remember {
                    listOf(
                        Triple("Cars", "Autos", "Cars"),
                        Triple("Apartments", "Property", "Properties for Rent"),
                        Triple("Phones", "Electronics", "Mobile Phones & Gadgets"),
                        Triple("Laptops", "Electronics", "Computers & Accessories"),
                        Triple("Dogs", "Pets", "Puppies & Dogs"),
                        Triple("Trades", "Jobs & Services", "Services"),
                        Triple("Jobs", "Jobs & Services", "Jobs"),
                        Triple("Boats", "Boats", null),
                        Triple("Community", "Community", null)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Quick Browse",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.testTag("category_quick_jump_row")
                    ) {
                        items(quickJumps, key = { it.first }) { (label, l1, l2) ->
                            FilterChip(
                                selected = draftL1.equals(l1, ignoreCase = true) &&
                                    (l2 == null || draftL2.equals(l2, ignoreCase = true)),
                                onClick = {
                                    if (allowAllCategories) {
                                        onSelectCategory(l1, l2, null, null)
                                    } else {
                                        draftL1 = l1
                                        draftL2 = l2
                                        draftL3 = null
                                        draftL4 = null
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = categoryLevel1Icon(l1),
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("quick_jump_${label.toCatTagSlug()}")
                            )
                        }
                    }
                }
            }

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
                            text = if (allowAllCategories) {
                                "Instant Matches · tap to filter"
                            } else {
                                "Instant Matches · tap to select"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                        quickMatches.forEachIndexed { idx, hit ->
                            Surface(
                                onClick = {
                                    if (allowAllCategories) {
                                        onSelectCategory(hit.level1, hit.level2, hit.level3, hit.level4)
                                    } else {
                                        draftL1 = hit.level1
                                        draftL2 = hit.level2
                                        draftL3 = hit.level3
                                        draftL4 = hit.level4
                                        search = ""
                                    }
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
                                        imageVector = categoryLevel1Icon(hit.level1),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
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

            val l1Options = remember(allowAllCategories, countryCode) {
                val base = if (allowAllCategories) {
                    listOf(
                        CatDropdownOption<String?>(
                            value = null,
                            label = "All Categories",
                            subtitle = "Show listings across all marketplace categories",
                            tagSuffix = "all"
                        )
                    )
                } else {
                    emptyList()
                }
                base + MarketplaceCategories.categories.map { cat ->
                    val l2Count = cat.level2.count { it.isAvailableIn(countryCode) }
                    CatDropdownOption<String?>(
                        value = cat.name,
                        label = cat.displayName(countryCode),
                        subtitle = "$l2Count subcategories",
                        tagSuffix = cat.id
                    )
                }
            }

            CategoryDropdownField(
                label = "1. Main Category",
                selectedLabel = activeL1?.displayName(countryCode) ?: "All Categories",
                options = l1Options,
                isOptionSelected = { opt ->
                    if (opt == null) activeL1 == null
                    else activeL1?.name.equals(opt, ignoreCase = true)
                },
                onSelect = { nextL1 ->
                    if (!nextL1.equals(draftL1, ignoreCase = true)) {
                        draftL1 = nextL1
                        if (!allowAllCategories && nextL1 != null) {
                            val firstL2 = MarketplaceCategories.level2For(nextL1, countryCode).firstOrNull()
                            val firstL3 = firstL2?.let {
                                MarketplaceCategories.level3For(nextL1, it.name, countryCode).firstOrNull()
                            }
                            val firstL4 = firstL3?.level4ForCountry(countryCode)?.firstOrNull()
                            draftL2 = firstL2?.name
                            draftL3 = firstL3?.name
                            draftL4 = firstL4
                        } else {
                            draftL2 = null
                            draftL3 = null
                            draftL4 = null
                        }
                    }
                },
                fieldTestTag = "sheet_cat_l1_dropdown",
                itemTagPrefix = "sheet_cat_l1_option",
                leadingIcon = {
                    Icon(
                        imageVector = activeL1?.let { categoryLevel1Icon(it.id) } ?: Icons.Filled.Category,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )

            AnimatedVisibility(visible = activeL1 != null && level2List.isNotEmpty()) {
                val l2Options = remember(allowAllCategories, level2List, countryCode) {
                    val base = if (allowAllCategories) {
                        listOf(
                            CatDropdownOption<String?>(
                                value = null,
                                label = "All Subcategories (${level2List.size})",
                                tagSuffix = "all"
                            )
                        )
                    } else {
                        emptyList()
                    }
                    base + level2List.map { l2 ->
                        val l3Count = l2.level3.count { it.isAvailableIn(countryCode) }
                        CatDropdownOption<String?>(
                            value = l2.name,
                            label = l2.displayName(countryCode),
                            subtitle = if (l3Count > 0) "$l3Count subcategories" else null,
                            tagSuffix = l2.name.toCatTagSlug()
                        )
                    }
                }
                CategoryDropdownField(
                    label = "2. Subcategory (${level2List.size})",
                    selectedLabel = draftL2?.takeIf { it.isNotBlank() }?.let {
                        MarketplaceCategories.displayNameForLevel2(activeL1?.name, it, countryCode)
                    } ?: "All Subcategories",
                    options = l2Options,
                    isOptionSelected = { opt ->
                        if (opt == null) draftL2.isNullOrBlank()
                        else draftL2.equals(opt, ignoreCase = true)
                    },
                    onSelect = { nextL2 ->
                        draftL2 = nextL2
                        if (!allowAllCategories && nextL2 != null && activeL1 != null) {
                            val firstL3 = MarketplaceCategories.level3For(activeL1.name, nextL2, countryCode).firstOrNull()
                            draftL3 = firstL3?.name
                            draftL4 = firstL3?.level4ForCountry(countryCode)?.firstOrNull()
                        } else {
                            draftL3 = null
                            draftL4 = null
                        }
                    },
                    fieldTestTag = "sheet_cat_l2_dropdown",
                    itemTagPrefix = "sheet_cat_l2_option"
                )
            }

            AnimatedVisibility(visible = activeL1 != null && !draftL2.isNullOrBlank() && level3List.isNotEmpty()) {
                val l3Options = remember(allowAllCategories, level3List, countryCode) {
                    val base = if (allowAllCategories) {
                        listOf(
                            CatDropdownOption<String?>(
                                value = null,
                                label = "All Types (${level3List.size})",
                                tagSuffix = "all"
                            )
                        )
                    } else {
                        emptyList()
                    }
                    base + level3List.map { l3 ->
                        val l4Count = l3.level4ForCountry(countryCode).size
                        CatDropdownOption<String?>(
                            value = l3.name,
                            label = l3.displayName(countryCode),
                            subtitle = if (l4Count > 0) "$l4Count property / item types" else null,
                            tagSuffix = l3.name.toCatTagSlug()
                        )
                    }
                }
                CategoryDropdownField(
                    label = "3. Sub-Subcategory (${level3List.size})",
                    selectedLabel = draftL3?.takeIf { it.isNotBlank() }?.let {
                        MarketplaceCategories.displayNameForLevel3(activeL1?.name, draftL2, it, countryCode)
                    } ?: "All Types",
                    options = l3Options,
                    isOptionSelected = { opt ->
                        if (opt == null) draftL3.isNullOrBlank()
                        else draftL3.equals(opt, ignoreCase = true)
                    },
                    onSelect = { nextL3 ->
                        draftL3 = nextL3
                        if (!allowAllCategories && nextL3 != null && activeL1 != null && draftL2 != null) {
                            draftL4 = MarketplaceCategories.level4For(activeL1.name, draftL2, nextL3, countryCode).firstOrNull()
                        } else {
                            draftL4 = null
                        }
                    },
                    fieldTestTag = "sheet_cat_l3_dropdown",
                    itemTagPrefix = "sheet_cat_l3_option"
                )
            }

            AnimatedVisibility(visible = activeL1 != null && !draftL2.isNullOrBlank() && !draftL3.isNullOrBlank() && level4List.isNotEmpty()) {
                val activeL3Node = remember(activeL1?.name, draftL2, draftL3) {
                    MarketplaceCategories.findLevel3(activeL1?.name, draftL2, draftL3)
                }
                val l4Options = remember(allowAllCategories, level4List, activeL3Node, countryCode) {
                    val base = if (allowAllCategories) {
                        listOf(
                            CatDropdownOption<String?>(
                                value = null,
                                label = "All Specific Types (${level4List.size})",
                                tagSuffix = "all"
                            )
                        )
                    } else {
                        emptyList()
                    }
                    base + level4List.map { l4 ->
                        CatDropdownOption<String?>(
                            value = l4,
                            label = activeL3Node?.displayLevel4Name(l4, countryCode) ?: l4,
                            tagSuffix = l4.toCatTagSlug()
                        )
                    }
                }
                CategoryDropdownField(
                    label = "4. Specific Type (${level4List.size})",
                    selectedLabel = draftL4?.takeIf { it.isNotBlank() }?.let {
                        MarketplaceCategories.displayNameForLevel4(activeL1?.name, draftL2, draftL3, it, countryCode)
                    } ?: "All Specific Types",
                    options = l4Options,
                    isOptionSelected = { opt ->
                        if (opt == null) draftL4.isNullOrBlank()
                        else draftL4.equals(opt, ignoreCase = true)
                    },
                    onSelect = { draftL4 = it },
                    fieldTestTag = "sheet_cat_l4_dropdown",
                    itemTagPrefix = "sheet_cat_l4_option"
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
                        if (allowAllCategories) {
                            onSelectCategory(null, null, null, null)
                        } else {
                            onDismiss()
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (allowAllCategories) "Show All" else "Cancel")
                }
                Button(
                    onClick = {
                        onSelectCategory(draftL1, draftL2, draftL3, draftL4)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("apply_category_picker_button")
                ) {
                    Text("Apply")
                }
            }
        }
    }
}

@Composable
fun CategoryFormSelector(
    selection: CategorySelection,
    onSelectionChange: (CategorySelection) -> Unit,
    modifier: Modifier = Modifier,
    countryCode: String = ""
) {
    var showSheet by remember { mutableStateOf(false) }

    val activeL1 = MarketplaceCategories.findLevel1(selection.level1)
        ?: MarketplaceCategories.categories.first()
    val level2List = remember(activeL1.name, countryCode) {
        MarketplaceCategories.level2For(activeL1.name, countryCode)
    }
    val level3List = remember(activeL1.name, selection.level2, countryCode) {
        MarketplaceCategories.level3For(activeL1.name, selection.level2.takeIf { it.isNotBlank() }, countryCode)
    }
    val level4List = remember(activeL1.name, selection.level2, selection.level3, countryCode) {
        MarketplaceCategories.level4For(
            activeL1.name,
            selection.level2.takeIf { it.isNotBlank() },
            selection.level3.takeIf { it.isNotBlank() },
            countryCode
        )
    }

    val resolvedSpecGroup = remember(selection) {
        selection.resolvedListingCategory
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            onClick = { showSheet = true },
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("form_category_picker_button")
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
                        imageVector = categoryLevel1Icon(activeL1.id),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "Category Path · Specs: ${resolvedSpecGroup.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = MarketplaceCategories.formatBreadcrumb(
                                level1 = selection.level1,
                                level2 = selection.level2,
                                level3 = selection.level3,
                                level4 = selection.level4,
                                countryCode = countryCode.takeIf { it.isNotBlank() }
                            ).ifBlank { activeL1.displayName(countryCode) },
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Search",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // 1. Main Category
        val l1Options = remember(countryCode) {
            MarketplaceCategories.categories.map { cat ->
                val l2Count = cat.level2.count { it.isAvailableIn(countryCode) }
                CatDropdownOption(
                    value = cat,
                    label = cat.displayName(countryCode),
                    subtitle = "$l2Count subcategories",
                    tagSuffix = cat.id
                )
            }
        }
        CategoryDropdownField(
            label = "1. Main Category",
            selectedLabel = activeL1.displayName(countryCode),
            options = l1Options,
            isOptionSelected = { it.id == activeL1.id },
            onSelect = { cat ->
                val firstL2 = MarketplaceCategories.level2For(cat.name, countryCode).firstOrNull()
                val firstL3 = firstL2?.let {
                    MarketplaceCategories.level3For(cat.name, it.name, countryCode).firstOrNull()
                }
                val firstL4 = firstL3?.level4ForCountry(countryCode)?.firstOrNull().orEmpty()
                onSelectionChange(
                    CategorySelection(
                        level1 = cat.name,
                        level2 = firstL2?.name.orEmpty(),
                        level3 = firstL3?.name.orEmpty(),
                        level4 = firstL4
                    )
                )
            },
            fieldTestTag = "form_cat_l1_dropdown",
            itemTagPrefix = "form_cat_l1_option",
            leadingIcon = {
                Icon(categoryLevel1Icon(activeL1.id), contentDescription = null, modifier = Modifier.size(18.dp))
            }
        )

        // 2. Subcategory
        if (level2List.isNotEmpty()) {
            val l2Options = remember(level2List, countryCode) {
                level2List.map { l2 ->
                    val l3Count = l2.level3.count { it.isAvailableIn(countryCode) }
                    CatDropdownOption(
                        value = l2,
                        label = l2.displayName(countryCode),
                        subtitle = if (l3Count > 0) "$l3Count subcategories" else null,
                        tagSuffix = l2.name.toCatTagSlug()
                    )
                }
            }
            CategoryDropdownField(
                label = "2. Subcategory (${level2List.size} available)",
                selectedLabel = selection.level2.takeIf { it.isNotBlank() }?.let {
                    MarketplaceCategories.displayNameForLevel2(activeL1.name, it, countryCode)
                } ?: "Choose subcategory",
                options = l2Options,
                isOptionSelected = { it.name.equals(selection.level2, ignoreCase = true) },
                onSelect = { l2 ->
                    val firstL3 = MarketplaceCategories.level3For(activeL1.name, l2.name, countryCode).firstOrNull()
                    val firstL4 = firstL3?.level4ForCountry(countryCode)?.firstOrNull().orEmpty()
                    onSelectionChange(
                        CategorySelection(
                            level1 = activeL1.name,
                            level2 = l2.name,
                            level3 = firstL3?.name.orEmpty(),
                            level4 = firstL4
                        )
                    )
                },
                fieldTestTag = "form_cat_l2_dropdown",
                itemTagPrefix = "form_cat_l2_option"
            )
        }

        // 3. Sub-Subcategory
        if (level3List.isNotEmpty()) {
            val l3Options = remember(level3List, countryCode) {
                level3List.map { l3 ->
                    val l4Count = l3.level4ForCountry(countryCode).size
                    CatDropdownOption(
                        value = l3,
                        label = l3.displayName(countryCode),
                        subtitle = if (l4Count > 0) "$l4Count specific types" else null,
                        tagSuffix = l3.name.toCatTagSlug()
                    )
                }
            }
            CategoryDropdownField(
                label = "3. Sub-Subcategory (${level3List.size} available)",
                selectedLabel = selection.level3.takeIf { it.isNotBlank() }?.let {
                    MarketplaceCategories.displayNameForLevel3(activeL1.name, selection.level2, it, countryCode)
                } ?: "Choose sub-subcategory",
                options = l3Options,
                isOptionSelected = { it.name.equals(selection.level3, ignoreCase = true) },
                onSelect = { l3 ->
                    val firstL4 = l3.level4ForCountry(countryCode).firstOrNull().orEmpty()
                    onSelectionChange(
                        CategorySelection(
                            level1 = activeL1.name,
                            level2 = selection.level2,
                            level3 = l3.name,
                            level4 = firstL4
                        )
                    )
                },
                fieldTestTag = "form_cat_l3_dropdown",
                itemTagPrefix = "form_cat_l3_option"
            )
        }

        // 4. Specific Type (Level 4)
        if (level4List.isNotEmpty()) {
            val activeL3Node = remember(activeL1.name, selection.level2, selection.level3) {
                MarketplaceCategories.findLevel3(activeL1.name, selection.level2, selection.level3)
            }
            val l4Options = remember(level4List, activeL3Node, countryCode) {
                level4List.map { l4 ->
                    CatDropdownOption(
                        value = l4,
                        label = activeL3Node?.displayLevel4Name(l4, countryCode) ?: l4,
                        tagSuffix = l4.toCatTagSlug()
                    )
                }
            }
            CategoryDropdownField(
                label = "4. Specific Type (${level4List.size} available)",
                selectedLabel = selection.level4.takeIf { it.isNotBlank() }?.let {
                    MarketplaceCategories.displayNameForLevel4(activeL1.name, selection.level2, selection.level3, it, countryCode)
                } ?: "Choose specific type",
                options = l4Options,
                isOptionSelected = { it.equals(selection.level4, ignoreCase = true) },
                onSelect = { l4 ->
                    onSelectionChange(selection.copy(level4 = l4))
                },
                fieldTestTag = "form_cat_l4_dropdown",
                itemTagPrefix = "form_cat_l4_option"
            )
        }
    }

    if (showSheet) {
        CategoryPickerBottomSheet(
            selectedL1 = activeL1.name,
            selectedL2 = selection.level2.takeIf { it.isNotBlank() },
            selectedL3 = selection.level3.takeIf { it.isNotBlank() },
            selectedL4 = selection.level4.takeIf { it.isNotBlank() },
            allowAllCategories = false,
            onDismiss = { showSheet = false },
            onSelectCategory = { l1, l2, l3, l4 ->
                val normalized = MarketplaceCategories.normalizeSelection(
                    level1 = l1 ?: activeL1.name,
                    level2 = l2,
                    level3 = l3,
                    level4 = l4,
                    countryCode = countryCode
                )
                onSelectionChange(normalized)
                showSheet = false
            },
            countryCode = countryCode
        )
    }
}

@Composable
internal fun BreadcrumbSeparator() {
    Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        modifier = Modifier.size(14.dp)
    )
}

@Composable
internal fun BreadcrumbSegmentChip(
    label: String,
    isCurrent: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        color = if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        else MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

/**
 * Interactive Category › Subcategory › Sub-subcategory › Specific Type breadcrumb trail.
 * Each level is individually tappable to jump straight to Discover filtered to that depth.
 */
@Composable
fun CategoryBreadcrumbTrail(
    selection: CategorySelection,
    countryCode: String = "",
    onSegmentClick: (l1: String, l2: String?, l3: String?, l4: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    if (selection.isEmpty) return
    val code = countryCode.takeIf { it.isNotBlank() }
    val l1Label = MarketplaceCategories.displayNameForLevel1(selection.level1, code)
    val l2Label = selection.level2.takeIf { it.isNotBlank() }?.let {
        MarketplaceCategories.displayNameForLevel2(selection.level1, it, code)
    }
    val l3Label = selection.level3.takeIf { it.isNotBlank() }?.let {
        MarketplaceCategories.displayNameForLevel3(selection.level1, selection.level2, it, code)
    }
    val l4Label = selection.level4.takeIf { it.isNotBlank() }?.let {
        MarketplaceCategories.displayNameForLevel4(selection.level1, selection.level2, selection.level3, it, code)
    }
    val l1Node = MarketplaceCategories.findLevel1(selection.level1)

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("detail_category_breadcrumb_trail")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = l1Node?.let { categoryLevel1Icon(it.id) } ?: Icons.Filled.Category,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(end = 4.dp)
                    .size(15.dp)
            )
            BreadcrumbSegmentChip(
                label = l1Label,
                isCurrent = l2Label == null,
                onClick = { onSegmentClick(selection.level1, null, null, null) },
                testTag = "detail_breadcrumb_l1"
            )
            if (l2Label != null) {
                BreadcrumbSeparator()
                BreadcrumbSegmentChip(
                    label = l2Label,
                    isCurrent = l3Label == null,
                    onClick = { onSegmentClick(selection.level1, selection.level2, null, null) },
                    testTag = "detail_breadcrumb_l2"
                )
            }
            if (l3Label != null) {
                BreadcrumbSeparator()
                BreadcrumbSegmentChip(
                    label = l3Label,
                    isCurrent = l4Label == null,
                    onClick = { onSegmentClick(selection.level1, selection.level2, selection.level3, null) },
                    testTag = "detail_breadcrumb_l3"
                )
            }
            if (l4Label != null) {
                BreadcrumbSeparator()
                BreadcrumbSegmentChip(
                    label = l4Label,
                    isCurrent = true,
                    onClick = { onSegmentClick(selection.level1, selection.level2, selection.level3, selection.level4) },
                    testTag = "detail_breadcrumb_l4"
                )
            }
        }
    }
}


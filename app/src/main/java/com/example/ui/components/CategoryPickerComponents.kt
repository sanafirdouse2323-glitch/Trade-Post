package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Work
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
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
    }
) {
    var showCategorySheet by remember { mutableStateOf(false) }

    val activeL1 = MarketplaceCategories.findLevel1(selectedL1)
    val level2Options = remember(activeL1?.name) {
        MarketplaceCategories.level2For(activeL1?.name)
    }
    val level3Options = remember(activeL1?.name, selectedL2) {
        if (activeL1 == null || selectedL2.isNullOrBlank()) emptyList()
        else MarketplaceCategories.level3For(activeL1.name, selectedL2)
    }
    val level4Options = remember(activeL1?.name, selectedL2, selectedL3) {
        if (activeL1 == null || selectedL2.isNullOrBlank() || selectedL3.isNullOrBlank()) emptyList()
        else MarketplaceCategories.level4For(activeL1.name, selectedL2, selectedL3)
    }

    val summaryText = remember(activeL1, selectedL2, selectedL3, selectedL4) {
        if (activeL1 == null) "" else MarketplaceCategories.formatBreadcrumb(activeL1.name, selectedL2, selectedL3, selectedL4)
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

        // Active Category Path Pill (only shown after user selects a category)
        AnimatedVisibility(
            visible = activeL1 != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                onClick = { showCategorySheet = true },
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = activeL1?.let { categoryLevel1Icon(it.id) } ?: Icons.Filled.Category,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = summaryText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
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
                    val l2DropdownOptions = remember(level2Options) {
                        listOf(
                            CatDropdownOption<String?>(
                                value = null,
                                label = "All Subcategories (${level2Options.size})",
                                tagSuffix = "all"
                            )
                        ) + level2Options.map { l2 ->
                            CatDropdownOption<String?>(
                                value = l2.name,
                                label = l2.name,
                                subtitle = if (l2.level3.isNotEmpty()) "${l2.level3.size} subcategories" else null,
                                tagSuffix = l2.name.toCatTagSlug()
                            )
                        }
                    }
                    CategoryDropdownField(
                        label = "Subcategory",
                        selectedLabel = selectedL2?.takeIf { it.isNotBlank() } ?: "All Subcategories",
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
                        val l3DropdownOptions = remember(level3Options) {
                            listOf(
                                CatDropdownOption<String?>(
                                    value = null,
                                    label = "All Types (${level3Options.size})",
                                    tagSuffix = "all"
                                )
                            ) + level3Options.map { l3 ->
                                CatDropdownOption<String?>(
                                    value = l3.name,
                                    label = l3.name,
                                    subtitle = if (l3.level4.isNotEmpty()) "${l3.level4.size} types" else null,
                                    tagSuffix = l3.name.toCatTagSlug()
                                )
                            }
                        }
                        CategoryDropdownField(
                            label = "Sub-Subcategory",
                            selectedLabel = selectedL3?.takeIf { it.isNotBlank() } ?: "All Types",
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
                    val l4DropdownOptions = remember(level4Options) {
                        listOf(
                            CatDropdownOption<String?>(
                                value = null,
                                label = "All Specific Types (${level4Options.size})",
                                tagSuffix = "all"
                            )
                        ) + level4Options.map { l4 ->
                            CatDropdownOption<String?>(
                                value = l4,
                                label = l4,
                                tagSuffix = l4.toCatTagSlug()
                            )
                        }
                    }
                    CategoryDropdownField(
                        label = "Specific Type (Level 4)",
                        selectedLabel = selectedL4?.takeIf { it.isNotBlank() } ?: "All Specific Types",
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
            }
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
    onSelectCategory: (level1: String?, level2: String?, level3: String?, level4: String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var search by remember { mutableStateOf("") }
    var draftL1 by remember(selectedL1) { mutableStateOf(selectedL1) }
    var draftL2 by remember(selectedL2) { mutableStateOf(selectedL2) }
    var draftL3 by remember(selectedL3) { mutableStateOf(selectedL3) }
    var draftL4 by remember(selectedL4) { mutableStateOf(selectedL4) }

    val activeL1: CategoryLevel1? = MarketplaceCategories.findLevel1(draftL1)
    val level2List = remember(activeL1?.name) { MarketplaceCategories.level2For(activeL1?.name) }
    val level3List = remember(activeL1?.name, draftL2) {
        MarketplaceCategories.level3For(activeL1?.name, draftL2)
    }
    val level4List = remember(activeL1?.name, draftL2, draftL3) {
        MarketplaceCategories.level4For(activeL1?.name, draftL2, draftL3)
    }

    val quickMatches = remember(search) {
        MarketplaceCategories.searchPaths(search, limit = 12)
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
                placeholder = { Text("Search category (e.g. Terraced, Kapcai, Condominium, Laptops)...") },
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
                            text = "Instant Category Matches",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                        quickMatches.forEachIndexed { idx, hit ->
                            Surface(
                                onClick = {
                                    draftL1 = hit.level1
                                    draftL2 = hit.level2
                                    draftL3 = hit.level3
                                    draftL4 = hit.level4
                                    search = ""
                                },
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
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

            val l1Options = remember(allowAllCategories) {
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
                    CatDropdownOption<String?>(
                        value = cat.name,
                        label = cat.name,
                        subtitle = "${cat.level2.size} subcategories",
                        tagSuffix = cat.id
                    )
                }
            }

            CategoryDropdownField(
                label = "1. Main Category",
                selectedLabel = activeL1?.name ?: "All Categories",
                options = l1Options,
                isOptionSelected = { opt ->
                    if (opt == null) activeL1 == null
                    else activeL1?.name.equals(opt, ignoreCase = true)
                },
                onSelect = { nextL1 ->
                    if (!nextL1.equals(draftL1, ignoreCase = true)) {
                        draftL1 = nextL1
                        if (!allowAllCategories && nextL1 != null) {
                            val firstL2 = MarketplaceCategories.level2For(nextL1).firstOrNull()
                            val firstL3 = firstL2?.level3?.firstOrNull()
                            val firstL4 = firstL3?.level4?.firstOrNull()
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
                val l2Options = remember(allowAllCategories, level2List) {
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
                        CatDropdownOption<String?>(
                            value = l2.name,
                            label = l2.name,
                            subtitle = if (l2.level3.isNotEmpty()) "${l2.level3.size} subcategories" else null,
                            tagSuffix = l2.name.toCatTagSlug()
                        )
                    }
                }
                CategoryDropdownField(
                    label = "2. Subcategory (${level2List.size})",
                    selectedLabel = draftL2?.takeIf { it.isNotBlank() } ?: "All Subcategories",
                    options = l2Options,
                    isOptionSelected = { opt ->
                        if (opt == null) draftL2.isNullOrBlank()
                        else draftL2.equals(opt, ignoreCase = true)
                    },
                    onSelect = { nextL2 ->
                        draftL2 = nextL2
                        if (!allowAllCategories && nextL2 != null && activeL1 != null) {
                            val firstL3 = MarketplaceCategories.level3For(activeL1.name, nextL2).firstOrNull()
                            draftL3 = firstL3?.name
                            draftL4 = firstL3?.level4?.firstOrNull()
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
                val l3Options = remember(allowAllCategories, level3List) {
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
                        CatDropdownOption<String?>(
                            value = l3.name,
                            label = l3.name,
                            subtitle = if (l3.level4.isNotEmpty()) "${l3.level4.size} property / item types" else null,
                            tagSuffix = l3.name.toCatTagSlug()
                        )
                    }
                }
                CategoryDropdownField(
                    label = "3. Sub-Subcategory (${level3List.size})",
                    selectedLabel = draftL3?.takeIf { it.isNotBlank() } ?: "All Types",
                    options = l3Options,
                    isOptionSelected = { opt ->
                        if (opt == null) draftL3.isNullOrBlank()
                        else draftL3.equals(opt, ignoreCase = true)
                    },
                    onSelect = { nextL3 ->
                        draftL3 = nextL3
                        if (!allowAllCategories && nextL3 != null && activeL1 != null && draftL2 != null) {
                            draftL4 = MarketplaceCategories.level4For(activeL1.name, draftL2, nextL3).firstOrNull()
                        } else {
                            draftL4 = null
                        }
                    },
                    fieldTestTag = "sheet_cat_l3_dropdown",
                    itemTagPrefix = "sheet_cat_l3_option"
                )
            }

            AnimatedVisibility(visible = activeL1 != null && !draftL2.isNullOrBlank() && !draftL3.isNullOrBlank() && level4List.isNotEmpty()) {
                val l4Options = remember(allowAllCategories, level4List) {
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
                            label = l4,
                            tagSuffix = l4.toCatTagSlug()
                        )
                    }
                }
                CategoryDropdownField(
                    label = "4. Specific Type (${level4List.size})",
                    selectedLabel = draftL4?.takeIf { it.isNotBlank() } ?: "All Specific Types",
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
    modifier: Modifier = Modifier
) {
    var showSheet by remember { mutableStateOf(false) }

    val activeL1 = MarketplaceCategories.findLevel1(selection.level1)
        ?: MarketplaceCategories.categories.first()
    val level2List = remember(activeL1.name) { MarketplaceCategories.level2For(activeL1.name) }
    val level3List = remember(activeL1.name, selection.level2) {
        MarketplaceCategories.level3For(activeL1.name, selection.level2.takeIf { it.isNotBlank() })
    }
    val level4List = remember(activeL1.name, selection.level2, selection.level3) {
        MarketplaceCategories.level4For(
            activeL1.name,
            selection.level2.takeIf { it.isNotBlank() },
            selection.level3.takeIf { it.isNotBlank() }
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
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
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
                            text = selection.formatBreadcrumb().ifBlank { activeL1.name },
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

        // 1. Main Category
        val l1Options = remember {
            MarketplaceCategories.categories.map { cat ->
                CatDropdownOption(
                    value = cat,
                    label = cat.name,
                    subtitle = "${cat.level2.size} subcategories",
                    tagSuffix = cat.id
                )
            }
        }
        CategoryDropdownField(
            label = "1. Main Category",
            selectedLabel = activeL1.name,
            options = l1Options,
            isOptionSelected = { it.id == activeL1.id },
            onSelect = { cat ->
                val firstL2 = cat.level2.firstOrNull()
                val firstL3 = firstL2?.level3?.firstOrNull()
                val firstL4 = firstL3?.level4?.firstOrNull().orEmpty()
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
            val l2Options = remember(level2List) {
                level2List.map { l2 ->
                    CatDropdownOption(
                        value = l2,
                        label = l2.name,
                        subtitle = if (l2.level3.isNotEmpty()) "${l2.level3.size} subcategories" else null,
                        tagSuffix = l2.name.toCatTagSlug()
                    )
                }
            }
            CategoryDropdownField(
                label = "2. Subcategory (${level2List.size} available)",
                selectedLabel = selection.level2.ifBlank { "Choose subcategory" },
                options = l2Options,
                isOptionSelected = { it.name.equals(selection.level2, ignoreCase = true) },
                onSelect = { l2 ->
                    val firstL3 = l2.level3.firstOrNull()
                    val firstL4 = firstL3?.level4?.firstOrNull().orEmpty()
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
            val l3Options = remember(level3List) {
                level3List.map { l3 ->
                    CatDropdownOption(
                        value = l3,
                        label = l3.name,
                        subtitle = if (l3.level4.isNotEmpty()) "${l3.level4.size} specific types" else null,
                        tagSuffix = l3.name.toCatTagSlug()
                    )
                }
            }
            CategoryDropdownField(
                label = "3. Sub-Subcategory (${level3List.size} available)",
                selectedLabel = selection.level3.ifBlank { "Choose sub-subcategory" },
                options = l3Options,
                isOptionSelected = { it.name.equals(selection.level3, ignoreCase = true) },
                onSelect = { l3 ->
                    val firstL4 = l3.level4.firstOrNull().orEmpty()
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
            val l4Options = remember(level4List) {
                level4List.map { l4 ->
                    CatDropdownOption(
                        value = l4,
                        label = l4,
                        tagSuffix = l4.toCatTagSlug()
                    )
                }
            }
            CategoryDropdownField(
                label = "4. Specific Type (${level4List.size} available)",
                selectedLabel = selection.level4.ifBlank { "Choose specific type" },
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
                    level4 = l4
                )
                onSelectionChange(normalized)
                showSheet = false
            }
        )
    }
}

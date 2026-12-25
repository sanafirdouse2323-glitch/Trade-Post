package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.ListingCategory
import com.example.model.PriceType
import com.example.model.sanitizeDecimalInput

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun QuickPostExpressCard(
    photoUrls: List<String>,
    isEncodingPhotos: Boolean,
    photoPickerError: String?,
    onAddPhotosClick: () -> Unit,
    onRemovePhotoAt: (Int) -> Unit,
    category: ListingCategory,
    onSelectCategory: (ListingCategory) -> Unit,
    title: String,
    onTitleChange: (String) -> Unit,
    titleInvalid: Boolean,
    description: String,
    onDescriptionChange: (String) -> Unit,
    descInvalid: Boolean,
    priceType: PriceType,
    onSelectPriceType: (PriceType) -> Unit,
    priceText: String,
    onPriceTextChange: (String) -> Unit,
    priceInvalid: Boolean,
    currencySymbol: String,
    locationName: String,
    onLocationNameChange: (String) -> Unit,
    locInvalid: Boolean,
    showValidationErrors: Boolean,
    onSwitchToFullWizard: () -> Unit,
    isAiLoading: Boolean = false,
    onAutoFillFromFirstPhoto: (() -> Unit)? = null,
    onScanWithCameraClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("quick_post_card")
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Quick Listing",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Photo, title, price, pickup — done in seconds.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onScanWithCameraClick != null) {
                            OutlinedButton(
                                onClick = onScanWithCameraClick,
                                enabled = !isEncodingPhotos && photoUrls.size < 5,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("quick_post_camera_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CameraAlt,
                                    contentDescription = "Open guided camera",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onAddPhotosClick,
                            enabled = !isEncodingPhotos && photoUrls.size < 5,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("quick_post_add_photo_button")
                        ) {
                            if (isEncodingPhotos) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.AddPhotoAlternate,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (photoUrls.isEmpty()) "Add Photo" else "Add (${photoUrls.size}/5)")
                        }
                    }
                }

                if (photoPickerError != null) {
                    Text(
                        text = photoPickerError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (photoUrls.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        itemsIndexed(photoUrls, key = { idx, url -> "${idx}_${url.hashCode()}" }) { idx, url ->
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        width = if (idx == 0) 2.dp else 1.dp,
                                        color = if (idx == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                            ) {
                                AsyncImage(
                                    model = url,
                                    contentDescription = if (idx == 0) "Cover photo" else "Photo ${idx + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                IconButton(
                                    onClick = { onRemovePhotoAt(idx) },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .minimumInteractiveComponentSize()
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.65f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Remove photo ${idx + 1}",
                                            tint = MaterialTheme.colorScheme.surface,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (onAutoFillFromFirstPhoto != null) {
                        OutlinedButton(
                            onClick = onAutoFillFromFirstPhoto,
                            enabled = !isAiLoading && !isEncodingPhotos,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("quick_post_autofill_button")
                        ) {
                            if (isAiLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isAiLoading) "Analyzing photo..." else "Fill details from cover photo")
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Category",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ListingCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { onSelectCategory(cat) },
                                label = { Text(cat.shortLabel) },
                                modifier = Modifier.testTag("quick_post_cat_${cat.name.lowercase()}")
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = onTitleChange,
                    label = { Text("Title") },
                    placeholder = { Text("e.g., Solid oak dining chair") },
                    singleLine = true,
                    isError = showValidationErrors && titleInvalid,
                    supportingText = if (showValidationErrors && titleInvalid) {
                        { Text("Enter at least 3 characters") }
                    } else {
                        null
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("post_title_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PriceType.entries.forEach { type ->
                            FilterChip(
                                selected = priceType == type,
                                onClick = { onSelectPriceType(type) },
                                label = { Text(type.label) },
                                modifier = Modifier.testTag("quick_post_price_type_${type.name.lowercase()}")
                            )
                        }
                    }
                    if (priceType != PriceType.FREE) {
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { onPriceTextChange(sanitizeDecimalInput(it)) },
                            label = { Text("Price ($currencySymbol)") },
                            prefix = { Text(currencySymbol) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            isError = showValidationErrors && priceInvalid,
                            supportingText = if (showValidationErrors && priceInvalid) {
                                { Text("Enter a valid price or choose Free") }
                            } else {
                                null
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("post_price_input")
                        )
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = onDescriptionChange,
                    label = { Text("Details & pickup notes") },
                    placeholder = { Text("Condition, size, and when it can be picked up...") },
                    minLines = 2,
                    maxLines = 5,
                    isError = showValidationErrors && descInvalid,
                    supportingText = if (showValidationErrors && descInvalid) {
                        { Text("Enter at least 5 characters") }
                    } else {
                        null
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("post_description_input")
                )

                OutlinedTextField(
                    value = locationName,
                    onValueChange = onLocationNameChange,
                    label = { Text("Pickup neighborhood or city") },
                    leadingIcon = { Icon(Icons.Filled.LocationOn, contentDescription = null) },
                    singleLine = true,
                    isError = showValidationErrors && locInvalid,
                    supportingText = if (showValidationErrors && locInvalid) {
                        { Text("Enter a neighborhood or city") }
                    } else {
                        null
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("post_location_input")
                )
            }
        }

        Surface(
            onClick = onSwitchToFullWizard,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("switch_to_full_wizard_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Want AI pricing, specs, safe-zone, or boost?",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Switch to Full Wizard anytime — your draft stays intact.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Open Full Wizard",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
    }
}

package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ai.MediaPickerUtils
import kotlinx.coroutines.launch
import com.example.model.AdCampaignDraft
import com.example.model.AdCampaignStatus
import com.example.model.AdPaymentStatus
import com.example.model.AdPlacement
import com.example.model.AdvertisingCampaign
import com.example.model.MarketplaceCategories
import com.example.model.MarketplaceRegions
import com.example.model.SellerProfile
import com.example.ui.state.UiState

@Composable
internal fun AdvertisingCampaignBanner(
    campaign: AdvertisingCampaign,
    compact: Boolean = false,
    onWhyThisAdClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (campaign.imageUrl.isNotBlank()) {
                    AsyncImage(
                        model = campaign.imageUrl,
                        contentDescription = campaign.businessName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(if (compact) 76.dp else 112.dp, if (compact) 76.dp else 96.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(50)) {
                        Text("SPONSORED", modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.Bold)
                    }
                    Text(campaign.headline, style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(campaign.businessName, style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary)
                    if (campaign.description.isNotBlank()) {
                        Text(campaign.description, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = if (compact) 2 else 3, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Advertisement · Paid by ${campaign.businessName.ifBlank { "Advertiser" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (onWhyThisAdClick != null) {
                    TextButton(onClick = onWhyThisAdClick) {
                        Text("Why this ad?", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
internal fun SponsoredAdHeaderBar(
    isAdmin: Boolean,
    caption: String,
    onOpenAdminAds: () -> Unit,
    onOpenAdvertise: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = "SPONSORED",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isAdmin) {
            TextButton(
                onClick = onOpenAdminAds,
                modifier = Modifier.testTag("discover_ad_admin_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AdminPanelSettings,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("App Admin", style = MaterialTheme.typography.labelMedium)
            }
        } else {
            TextButton(
                onClick = onOpenAdvertise,
                modifier = Modifier.testTag("discover_ad_advertise_top_button")
            ) {
                Text("Advertise", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
internal fun EmptySponsoredAdSlot(
    isAdmin: Boolean,
    onOpenAdminAds: () -> Unit,
    onOpenAdvertise: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("empty_sponsored_ad_slot"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                shape = RoundedCornerShape(50)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Campaign,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "AD SLOT",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
            Text(
                text = "Local sponsor space",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (isAdmin) {
                TextButton(
                    onClick = onOpenAdminAds,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("discover_ad_admin_button")
                ) {
                    Text("Admin", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                TextButton(
                    onClick = onOpenAdvertise,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("empty_ad_book_button")
                ) {
                    Text("Book", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            } else {
                TextButton(
                    onClick = onOpenAdvertise,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("discover_ad_advertise_top_button")
                ) {
                    Text("Advertise", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("empty_ad_dismiss_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Dismiss sponsored slot",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
internal fun SellerStudioAdvertisingSection(
    profile: SellerProfile,
    activeCurrency: String,
    activeCountry: String,
    isCloudSignedIn: Boolean,
    isAdmin: Boolean,
    isBusy: Boolean,
    myCampaignsState: UiState<List<AdvertisingCampaign>>,
    adminCampaignsState: UiState<List<AdvertisingCampaign>>,
    onSubmit: (AdCampaignDraft, () -> Unit) -> Unit,
    onQuote: (String, Double, String, String) -> Unit,
    onVerifyPayment: (String) -> Unit,
    onPublish: (String) -> Unit,
    onPause: (String) -> Unit,
    onReject: (String, String) -> Unit,
    onOpenAdminAds: () -> Unit = {}
) {
    var businessName by remember(profile.userId) { mutableStateOf(profile.displayName) }
    var headline by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var imageUrl by rememberSaveable { mutableStateOf("") }
    var isEncodingBanner by remember { mutableStateOf(false) }
    var bannerPickerError by remember { mutableStateOf<String?>(null) }
    var destinationUrl by rememberSaveable { mutableStateOf("") }
    var selectedPlacements by remember { mutableStateOf(setOf(AdPlacement.HOMEPAGE_HERO.name)) }
    var selectedCategories by remember { mutableStateOf(emptySet<String>()) }
    var durationDays by rememberSaveable { mutableIntStateOf(7) }
    val categories = remember { MarketplaceCategories.categories }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bannerPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isEncodingBanner = true
        bannerPickerError = null
        scope.launch {
            MediaPickerUtils.encodeCompressedPhotoDataUri(context, uri, isCoverThumbnail = false)
                .onSuccess { encoded ->
                    if (isSafeAdImageRef(encoded)) {
                        imageUrl = encoded
                    } else {
                        bannerPickerError = "Selected banner exceeds the safe upload size limit. Please choose a smaller image."
                    }
                }
                .onFailure { err ->
                    bannerPickerError = err.message ?: "Could not load selected banner image."
                }
            isEncodingBanner = false
        }
    }
    val hasValidBannerImage = isSafeAdImageRef(imageUrl)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Advertise on LocalTrust", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Book a separate paid advertisement for the homepage or relevant classified categories. Advertisements do not become ordinary listings and are labelled Sponsored (DSA / FTC / OSA ad transparency).",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        if (!isCloudSignedIn) {
            Text("Connect your Google account to submit and manage advertising campaigns.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        } else {
            OutlinedTextField(value = businessName, onValueChange = { businessName = it.take(80) },
                label = { Text("Business / advertiser name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = headline, onValueChange = { headline = it.take(80) },
                label = { Text("Advertisement headline") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = description, onValueChange = { description = it.take(300) },
                label = { Text("Short description") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            bannerPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isEncodingBanner && !isBusy,
                        modifier = Modifier.testTag("ad_upload_banner_button")
                    ) {
                        if (isEncodingBanner) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isEncodingBanner) "Optimizing..." else "Upload Banner Photo")
                    }
                    if (imageUrl.isNotBlank()) {
                        TextButton(
                            onClick = { imageUrl = ""; bannerPickerError = null },
                            modifier = Modifier.testTag("ad_clear_banner_button")
                        ) {
                            Text("Clear")
                        }
                    }
                }
                if (bannerPickerError != null) {
                    Text(
                        text = bannerPickerError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (hasValidBannerImage) {
                    AsyncImage(
                        model = imageUrl.trim(),
                        contentDescription = "Uploaded banner preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .testTag("ad_banner_preview")
                    )
                }
                val isUploadedDataUri = imageUrl.startsWith("data:image/", ignoreCase = true)
                OutlinedTextField(
                    value = if (isUploadedDataUri) "Uploaded photo attached" else imageUrl,
                    onValueChange = { if (!isUploadedDataUri) imageUrl = it.trim().take(2048) },
                    readOnly = isUploadedDataUri,
                    label = { Text("Or paste banner image URL (HTTPS)") },
                    supportingText = {
                        Text(
                            if (isUploadedDataUri) "Compressed WebP banner ready. Tap Clear to switch image."
                            else "Upload directly from your phone or paste a public HTTPS banner URL."
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
            OutlinedTextField(value = destinationUrl, onValueChange = { destinationUrl = it.trim().take(2048) },
                label = { Text("Advert destination URL (HTTPS)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)

            Text("Choose placements", style = MaterialTheme.typography.titleSmall)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AdPlacement.entries.forEach { placement ->
                    val selected = placement.name in selectedPlacements
                    FilterChip(selected = selected, onClick = {
                        selectedPlacements = if (selected) selectedPlacements - placement.name
                        else selectedPlacements + placement.name
                    }, label = { Text(placement.label) })
                }
            }

            Text("Target categories (required for category placements)", style = MaterialTheme.typography.titleSmall)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                categories.forEach { category ->
                    FilterChip(selected = category.id in selectedCategories, onClick = {
                        selectedCategories = if (category.id in selectedCategories) selectedCategories - category.id
                        else selectedCategories + category.id
                    }, label = { Text(category.name) })
                }
            }

            Text("Requested campaign duration", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 7, 30).forEach { days ->
                    FilterChip(selected = durationDays == days, onClick = { durationDays = days },
                        label = { Text(if (days == 1) "1 day" else days.toString() + " days") })
                }
            }
            Text("An administrator reviews and quotes each request. Digital ad invoices are planned to be collected via Lemon Squeezy (Merchant of Record handling local VAT / sales tax / GST invoicing) once connected; submitting this request does not charge or publish the advertisement.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(
                onClick = {
                    onSubmit(
                        AdCampaignDraft(
                            businessName = businessName.trim(), headline = headline.trim(), description = description.trim(),
                            imageUrl = imageUrl.trim(), destinationUrl = destinationUrl.trim(),
                            placements = selectedPlacements.toList(), categoryTargets = selectedCategories.toList(),
                            countryCode = profile.countryCode.ifBlank { activeCountry }, state = profile.state,
                            city = profile.city, locality = profile.locality, requestedDurationDays = durationDays
                        )
                    ) {
                        headline = ""; description = ""; imageUrl = ""; destinationUrl = ""; bannerPickerError = null
                    }
                },
                enabled = !isBusy && !isEncodingBanner && businessName.trim().length >= 2 && headline.trim().length >= 4 &&
                    description.trim().length >= 5 && hasValidBannerImage &&
                    destinationUrl.trim().startsWith("https://") && destinationUrl.trim().length in 9..2048 &&
                    isSafeHttpsUrl(destinationUrl) && selectedPlacements.isNotEmpty() &&
                    (!selectedPlacements.any { it == AdPlacement.CATEGORY_BANNER.name || it == AdPlacement.CATEGORY_FEED.name } ||
                        selectedCategories.isNotEmpty()),
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (isBusy) "Submitting..." else "Submit advertising request") }
        }

        Text("My campaigns", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        when (myCampaignsState) {
            is UiState.Loading -> Text("Loading campaigns…", style = MaterialTheme.typography.bodySmall)
            is UiState.Error -> Text(myCampaignsState.message, color = MaterialTheme.colorScheme.error)
            is UiState.Success -> if (myCampaignsState.data.isEmpty()) {
                Text("You have not submitted an advertising campaign.", style = MaterialTheme.typography.bodySmall)
            } else myCampaignsState.data.forEach { campaign ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(campaign.headline, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(campaign.businessName + " · " + campaign.statusEnum.label, style = MaterialTheme.typography.bodySmall)
                        Text(campaign.placementLabels + " · " + campaign.requestedDurationDays + " day(s)", style = MaterialTheme.typography.bodySmall)
                        if (campaign.quotedPrice > 0.0) Text(
                            "Quote: " + MarketplaceRegions.formatCurrencyAmount(campaign.quotedPrice, campaign.currencyCode, campaign.countryCode.ifBlank { activeCountry }),
                            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        if (campaign.adminNotes.isNotBlank()) Text("Admin instructions: " + campaign.adminNotes, style = MaterialTheme.typography.bodySmall)
                        Text("Payment: " + campaign.paymentStatusEnum.label, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        if (isAdmin) {
            val adminAdsList = (adminCampaignsState as? UiState.Success)?.data.orEmpty()
            val actionableCount = adminAdsList.count(::isActionableAdRequest)
            Spacer(Modifier.height(6.dp))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Admin · Advertising Queue ($actionableCount pending · ${adminAdsList.size} total)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Review artwork previews, send quotes, verify payments, and publish campaigns in the dedicated Admin Console.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onOpenAdminAds,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Manage Ad Campaigns in Admin Console")
                    }
                }
            }
        }
    }
}

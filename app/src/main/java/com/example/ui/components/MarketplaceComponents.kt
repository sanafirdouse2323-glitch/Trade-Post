package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.GppMaybe
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.input.pointer.pointerInput
import com.example.ui.theme.tabularNums
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.CategoryCommunityDark
import com.example.ui.theme.CategoryCommunityLight
import com.example.ui.theme.CategoryHousingDark
import com.example.ui.theme.CategoryHousingLight
import com.example.ui.theme.MediaScrimMedium
import com.example.ui.theme.MediaScrimPill
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ai.MediaPickerUtils
import com.example.model.AccountType
import com.example.model.BusinessPage
import com.example.model.CardDensity
import com.example.model.CarryabilityTier
import com.example.model.CategoryAttributeRegistry
import com.example.model.CrossBorderAssessment
import com.example.model.CrossBorderSeverity
import com.example.model.ExchangeMode
import com.example.model.HomeCategoryShortcut
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.model.ListingStatus
import com.example.model.MarketplaceCategories
import com.example.model.MarketplaceRegions
import com.example.model.PresenceState
import com.example.model.formatPresenceStatus
import com.example.model.PremiumPaymentMode
import com.example.model.PromotionTier
import com.example.model.SellerProfile
import com.example.model.formatLastSeen
import com.example.ui.theme.LocalCardDensity
import com.example.ui.theme.LocalReducedMotion
import com.google.firebase.Timestamp
import java.util.Locale

fun homeShortcutIcon(shortcutId: String): ImageVector = when (shortcutId) {
    "electronics" -> Icons.Filled.Devices
    "vehicles" -> Icons.Filled.DirectionsCar
    "property" -> Icons.Filled.Apartment
    "furniture" -> Icons.Filled.Chair
    "fashion" -> Icons.Filled.Checkroom
    "home" -> Icons.Filled.Home
    "jobs" -> Icons.Filled.Work
    "services" -> Icons.Filled.Build
    "pets" -> Icons.Filled.Pets
    "boats" -> Icons.Filled.DirectionsBoat
    "community" -> Icons.Filled.Groups
    else -> Icons.Filled.Inventory2
}

@Composable
fun HomeCategoryShortcutsBar(
    selectedL1: String?,
    selectedL2: String?,
    onShortcutClick: (HomeCategoryShortcut) -> Unit,
    onClearCategory: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 2.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        items(MarketplaceCategories.homeCategoryShortcuts, key = { it.id }) { shortcut ->
            val isSelected = selectedL1.equals(shortcut.level1, ignoreCase = true) &&
                (shortcut.level2 == null || selectedL2.equals(shortcut.level2, ignoreCase = true))
            val bgColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
            val fgColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            val borderCol = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            Surface(
                onClick = {
                    if (isSelected) onClearCategory() else onShortcutClick(shortcut)
                },
                color = bgColor,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .border(1.dp, borderCol, RoundedCornerShape(14.dp))
                    .testTag("home_cat_${shortcut.id}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Icon(
                        imageVector = homeShortcutIcon(shortcut.id),
                        contentDescription = shortcut.label,
                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = shortcut.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = fgColor,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun ListingCardSkeleton(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "listing_skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeleton_alpha"
    )
    val shimmerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha)
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(shimmerColor)
            )
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.62f)
                        .height(18.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(shimmerColor)
                )
                Box(
                    modifier = Modifier
                        .width(68.dp)
                        .height(22.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(shimmerColor)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(shimmerColor)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.5f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(shimmerColor)
            )
        }
    }
}

fun categoryIcon(category: ListingCategory): ImageVector = when (category) {
    ListingCategory.PRODUCTS -> Icons.Filled.Inventory2
    ListingCategory.SERVICES -> Icons.Filled.Handyman
    ListingCategory.VEHICLES -> Icons.Filled.DirectionsCar
    ListingCategory.HOUSING -> Icons.Filled.Apartment
    ListingCategory.COMMUNITY -> Icons.Filled.Groups
}

@Composable
fun categoryTint(category: ListingCategory): Color {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return when (category) {
        ListingCategory.PRODUCTS -> MaterialTheme.colorScheme.primary
        ListingCategory.SERVICES -> MaterialTheme.colorScheme.secondary
        ListingCategory.VEHICLES -> MaterialTheme.colorScheme.tertiary
        ListingCategory.HOUSING -> if (isDark) CategoryHousingDark else CategoryHousingLight
        ListingCategory.COMMUNITY -> if (isDark) CategoryCommunityDark else CategoryCommunityLight
    }
}

@Composable
fun CategoryBadge(
    category: ListingCategory,
    compact: Boolean = true,
    labelOverride: String? = null
) {
    val catTint = categoryTint(category)
    Surface(
        color = catTint.copy(alpha = 0.14f),
        shape = RoundedCornerShape(50)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp),
            modifier = Modifier.padding(
                horizontal = if (compact) 9.dp else 10.dp,
                vertical = if (compact) 4.dp else 5.dp
            )
        ) {
            Icon(
                imageVector = categoryIcon(category),
                contentDescription = null,
                tint = catTint,
                modifier = Modifier.size(if (compact) 13.dp else 14.dp)
            )
            Text(
                text = labelOverride?.takeIf { it.isNotBlank() }
                    ?: if (compact) category.shortLabel else category.label,
                style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                color = catTint,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PromotionBadge(
    tier: PromotionTier,
    paymentMode: PremiumPaymentMode = PremiumPaymentMode.NONE
) {
    if (tier == PromotionTier.NONE) return
    val isTop = tier == PromotionTier.FEATURED_TOP
    val suffix = when (paymentMode) {
        PremiumPaymentMode.ONE_TIME_PAID -> " · PAID"
        PremiumPaymentMode.PLAN_CREDIT -> " · PLAN"
        PremiumPaymentMode.NONE -> ""
    }
    Surface(
        color = if (isTop) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.tertiaryContainer,
        shape = RoundedCornerShape(50)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Icon(
                imageVector = if (isTop) Icons.Filled.Star else Icons.Filled.Bolt,
                contentDescription = null,
                tint = if (isTop) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = "${tier.badgeText.uppercase()}$suffix",
                style = MaterialTheme.typography.labelSmall,
                color = if (isTop) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onTertiaryContainer,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun BusinessBadge() {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(50)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Storefront,
                contentDescription = "Business seller",
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = "BUSINESS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun VerificationBadge(
    verified: Boolean,
    compact: Boolean = false
) {
    val bgColor = if (verified) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val fgColor = if (verified) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(50),
        modifier = if (!verified) {
            Modifier.border(0.75.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
        } else {
            Modifier
        }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 9.dp,
                vertical = if (compact) 3.dp else 4.dp
            )
        ) {
            Icon(
                imageVector = if (verified) Icons.Filled.VerifiedUser else Icons.Outlined.GppMaybe,
                contentDescription = if (verified) "Verified profile" else "Unverified profile",
                tint = fgColor,
                modifier = Modifier.size(if (compact) 11.dp else 13.dp)
            )
            Text(
                text = if (verified) "VERIFIED" else "UNVERIFIED",
                style = MaterialTheme.typography.labelSmall,
                color = fgColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun RatingBadge(
    ratingAverage: Double,
    reviewCount: Int,
    positiveCount: Int = 0,
    negativeCount: Int = 0,
    compact: Boolean = true
) {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
        shape = RoundedCornerShape(50)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 10.dp,
                vertical = if (compact) 3.dp else 4.dp
            )
        ) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = "Rating",
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(if (compact) 12.dp else 14.dp)
            )
            Text(
                text = when {
                    reviewCount <= 0 -> "New"
                    compact && reviewCount < 3 -> "New"
                    else -> "${String.format(Locale.US, "%.1f", ratingAverage)} ($reviewCount)"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                fontWeight = FontWeight.Bold
            )
            if (!compact && reviewCount > 0) {
                Text("·", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                Icon(
                    imageVector = Icons.Filled.ThumbUp,
                    contentDescription = "Positive reviews",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = positiveCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
                Icon(
                    imageVector = Icons.Filled.ThumbDown,
                    contentDescription = "Negative reviews",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = negativeCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun LastSeenLabel(
    timestamp: Timestamp?,
    modifier: Modifier = Modifier,
    showLastSeen: Boolean = true
) {
    val presence = remember(timestamp, showLastSeen) {
        formatPresenceStatus(timestamp = timestamp, showLastSeen = showLastSeen)
    }
    val containerColor = when (presence.state) {
        PresenceState.ONLINE -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
        PresenceState.OFFLINE -> MaterialTheme.colorScheme.surfaceVariant
        PresenceState.HIDDEN -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    }
    val dotColor = when (presence.state) {
        PresenceState.ONLINE -> MaterialTheme.colorScheme.secondary
        PresenceState.OFFLINE -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        PresenceState.HIDDEN -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
    }
    val textColor = when (presence.state) {
        PresenceState.ONLINE -> MaterialTheme.colorScheme.onSecondaryContainer
        PresenceState.OFFLINE -> MaterialTheme.colorScheme.onSurfaceVariant
        PresenceState.HIDDEN -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
    }
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(50),
        modifier = modifier.testTag("presence_status_badge")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = presence.label,
                style = MaterialTheme.typography.labelSmall,
                color = textColor,
                fontWeight = if (presence.state == PresenceState.ONLINE) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DistancePill(
    distanceLabel: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.NearMe,
                contentDescription = "GPS distance",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(11.dp)
            )
            Text(
                text = distanceLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun BuyerProtectionBadge(
    compact: Boolean = true,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f),
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 9.dp,
                vertical = if (compact) 3.dp else 4.dp
            )
        ) {
            Icon(
                imageVector = Icons.Filled.Security,
                contentDescription = "Safe Meetup Tracker",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(if (compact) 11.dp else 13.dp)
            )
            Text(
                text = if (compact) "SAFE MEETUP" else "SAFE-MEETUP ORDER",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun SafeZonePill(
    zoneName: String,
    compact: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (zoneName.isBlank()) return
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 9.dp,
                vertical = if (compact) 3.dp else 4.dp
            )
        ) {
            Icon(
                imageVector = Icons.Filled.LocationOn,
                contentDescription = "Safe Meetup Zone",
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(if (compact) 11.dp else 13.dp)
            )
            Text(
                text = if (compact) "Safe Zone" else zoneName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CrossBorderBadge(
    assessment: CrossBorderAssessment,
    modifier: Modifier = Modifier
) {
    if (!assessment.shouldWarnBuyer) return
    val isWarning = assessment.severity == CrossBorderSeverity.WARNING
    val containerColor = if (isWarning) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
    }
    val contentColor = if (isWarning) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    val icon = if (isWarning) Icons.Filled.WarningAmber else Icons.Filled.Public
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(6.dp),
        modifier = modifier.border(
            width = 0.75.dp,
            color = if (isWarning) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
            shape = RoundedCornerShape(6.dp)
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = assessment.bannerTitle,
                tint = contentColor,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = assessment.badgeText,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CrossBorderWarningBanner(
    assessment: CrossBorderAssessment,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    if (!assessment.shouldWarnBuyer) return
    val isWarning = assessment.severity == CrossBorderSeverity.WARNING
    val containerColor = if (isWarning) {
        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.92f)
    } else {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
    }
    val contentColor = if (isWarning) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    val borderColor = if (isWarning) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
    }
    Surface(
        color = containerColor,
        shape = if (compact) RoundedCornerShape(0.dp) else RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = borderColor,
                shape = if (compact) RoundedCornerShape(0.dp) else RoundedCornerShape(16.dp)
            )
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(
                horizontal = if (compact) 14.dp else 14.dp,
                vertical = if (compact) 8.dp else 12.dp
            )
        ) {
            Icon(
                imageVector = if (isWarning) Icons.Filled.WarningAmber else Icons.Filled.Public,
                contentDescription = assessment.bannerTitle,
                tint = borderColor,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(if (compact) 18.dp else 20.dp)
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = assessment.bannerTitle,
                    style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleSmall,
                    color = contentColor,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (compact) {
                        "${assessment.sellerCountryName} origin signal — avoid upfront deposits or off-platform payments."
                    } else {
                        assessment.bannerBody
                    },
                    style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall,
                    color = contentColor
                )
                if (!compact) {
                    Text(
                        text = "Never send wire transfers, deposits, or gift cards. Verify item & identity in person or use protected payment. Cross-border rules/customs may apply.",
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor.copy(alpha = 0.9f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ListingCard(
    listing: Listing,
    isSaved: Boolean,
    isOwnListing: Boolean,
    onClick: () -> Unit,
    onToggleSave: () -> Unit,
    modifier: Modifier = Modifier,
    sellerProfile: SellerProfile? = null,
    distanceLabel: String? = null,
    businessPage: BusinessPage? = null,
    dataSaverEnabled: Boolean = false,
    compareModeActive: Boolean = false,
    isSelectedForCompare: Boolean = false,
    onToggleCompare: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    val cardDensity = LocalCardDensity.current
    val reducedMotion = LocalReducedMotion.current
    val isCompact = cardDensity == CardDensity.COMPACT
    val photoHeight = if (isCompact) 142.dp else 188.dp
    val contentPadVertical = if (isCompact) 9.dp else 12.dp
    var showSaveBurst by remember(listing.id) { mutableStateOf(false) }
    LaunchedEffect(showSaveBurst) {
        if (showSaveBurst) {
            delay(650L)
            showSaveBurst = false
        }
    }
    val burstScale by animateFloatAsState(
        targetValue = if (showSaveBurst) 1.15f else 0.4f,
        animationSpec = if (reducedMotion) {
            tween(durationMillis = 0)
        } else {
            spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow)
        },
        label = "listing_double_tap_burst_scale"
    )
    val burstAlpha by animateFloatAsState(
        targetValue = if (showSaveBurst) 1f else 0f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 180),
        label = "listing_double_tap_burst_alpha"
    )
    val bookmarkScale by animateFloatAsState(
        targetValue = if (isSaved) 1.18f else 1.0f,
        animationSpec = if (reducedMotion) {
            tween(durationMillis = 0)
        } else {
            spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)
        },
        label = "listing_bookmark_pop"
    )
    val borderColor = when {
        isSelectedForCompare -> MaterialTheme.colorScheme.primary
        listing.promotionTierEnum == PromotionTier.FEATURED_TOP -> MaterialTheme.colorScheme.tertiary
        listing.promotionTierEnum == PromotionTier.SPOTLIGHT -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
    }
    val effectiveVerified = sellerProfile?.verified ?: listing.sellerVerified
    val effectiveRating = sellerProfile?.ratingAverage ?: listing.sellerRating
    val effectiveReviewCount = sellerProfile?.reviewCount ?: listing.sellerReviewCount
    val hasPhoto = listing.photoUrls.isNotEmpty()
    val photoModel = remember(listing.photoUrls, dataSaverEnabled, context) {
        if (!hasPhoto) null
        else {
            val raw = MediaPickerUtils.decodeDisplayModel(listing.photoUrls.first())
            ImageRequest.Builder(context)
                .data(raw)
                .size(if (dataSaverEnabled) 360 else 540)
                .allowRgb565(dataSaverEnabled)
                .build()
        }
    }

    val lineTwoParts = remember(
        listing.id,
        listing.condition,
        listing.attributes,
        listing.category,
        listing.countryCode
    ) {
        buildList {
            if (listing.effectiveCondition.isNotBlank()) {
                add(listing.effectiveCondition)
            }
            listing.displayAttributes.entries.take(2).forEach { (k, v) ->
                val label = CategoryAttributeRegistry.fieldLabelFor(
                    key = k,
                    selection = listing.categorySelection,
                    listingCategory = listing.categoryEnum,
                    countryCode = listing.countryCode
                )
                add("$label: $v")
            }
        }
    }

    val lineThreeLocation = remember(
        listing.id,
        listing.shortLocation,
        distanceLabel,
        listing.createdAt
    ) {
        buildString {
            append(listing.shortLocation)
            if (!distanceLabel.isNullOrBlank()) {
                append(" · ")
                append(distanceLabel)
            }
            append(" · ")
            append(listing.formattedPostedDate)
        }
    }

    val effectiveCardClick = if (compareModeActive && onToggleCompare != null) onToggleCompare else onClick

    Surface(
        onClick = effectiveCardClick,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = if (isSelectedForCompare) 3.dp else if (listing.promoted) 2.dp else 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = when {
                    isSelectedForCompare -> 2.dp
                    listing.promotionTierEnum == PromotionTier.FEATURED_TOP -> 1.5.dp
                    else -> 1.dp
                },
                color = borderColor,
                shape = RoundedCornerShape(18.dp)
            )
    ) {
        Column {
            if (hasPhoto) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(photoHeight)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .pointerInput(listing.id, isOwnListing, isSaved, compareModeActive) {
                            detectTapGestures(
                                onTap = {
                                    if (compareModeActive && onToggleCompare != null) {
                                        haptics.tick()
                                        onToggleCompare()
                                    } else {
                                        onClick()
                                    }
                                },
                                onDoubleTap = if (!isOwnListing && !compareModeActive) {
                                    {
                                        haptics.tick()
                                        if (!isSaved) onToggleSave()
                                        showSaveBurst = true
                                    }
                                } else null
                            )
                        }
                ) {
                    AsyncImage(
                        model = photoModel,
                        contentDescription = "${listing.title} photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(photoHeight)
                    )
                    if (burstAlpha > 0.01f) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(76.dp)
                                .scale(burstScale)
                                .alpha(burstAlpha)
                                .clip(CircleShape)
                                .background(MediaScrimMedium)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                    val effectiveStatus = listing.effectiveStatusEnum()
                    if (listing.promoted || effectiveStatus != ListingStatus.ACTIVE) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                        ) {
                            if (listing.promoted) {
                                PromotionBadge(listing.promotionTierEnum, listing.premiumPaymentModeEnum)
                            }
                            if (effectiveStatus != ListingStatus.ACTIVE) {
                                val isReserved = effectiveStatus == ListingStatus.RESERVED
                                Surface(
                                    color = if (isReserved) MaterialTheme.colorScheme.tertiaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = effectiveStatus.label.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isReserved) MaterialTheme.colorScheme.onTertiaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (compareModeActive && onToggleCompare != null) {
                        IconButton(
                            onClick = {
                                haptics.tick()
                                onToggleCompare()
                            },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .testTag("compare_toggle_${listing.id}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelectedForCompare) MaterialTheme.colorScheme.primary
                                        else MediaScrimMedium
                                    )
                            ) {
                                Icon(
                                    imageVector = if (isSelectedForCompare) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                    contentDescription = if (isSelectedForCompare) "Selected to compare" else "Select to compare",
                                    tint = if (isSelectedForCompare) MaterialTheme.colorScheme.onPrimary else Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    } else if (!isOwnListing) {
                        IconButton(
                            onClick = {
                                haptics.tick()
                                onToggleSave()
                            },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .scale(bookmarkScale)
                                    .clip(CircleShape)
                                    .background(MediaScrimMedium)
                            ) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    contentDescription = if (isSaved) "Remove bookmark" else "Save listing",
                                    tint = if (isSaved) MaterialTheme.colorScheme.primaryContainer else Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    if (listing.photoUrls.size > 1) {
                        Surface(
                            color = MediaScrimPill,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PhotoLibrary,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "${listing.photoUrls.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 6.dp),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = contentPadVertical)
            ) {
                val effectiveCardStatus = listing.effectiveStatusEnum()
                if (!hasPhoto && (listing.promoted || effectiveCardStatus != ListingStatus.ACTIVE)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (listing.promoted) {
                            PromotionBadge(listing.promotionTierEnum, listing.premiumPaymentModeEnum)
                        }
                        if (effectiveCardStatus != ListingStatus.ACTIVE) {
                            val isReserved = effectiveCardStatus == ListingStatus.RESERVED
                            Surface(
                                color = if (isReserved) MaterialTheme.colorScheme.tertiaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = effectiveCardStatus.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isReserved) MaterialTheme.colorScheme.onTertiaryContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }

                // Line 0: Crisp Category › Subcategory › Sub-subcategory path (compact, single line)
                if (!listing.categorySelection.isEmpty) {
                    val catTint = categoryTint(listing.categoryEnum)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.testTag("listing_card_category_path_${listing.id}")
                    ) {
                        Icon(
                            imageVector = categoryIcon(listing.categoryEnum),
                            contentDescription = null,
                            tint = catTint,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = listing.categoryBreadcrumb,
                            style = MaterialTheme.typography.labelSmall,
                            color = catTint,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Line 1: Price + Price Drop + Title (+ Bookmark when no photo)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = listing.formattedPrice,
                            style = MaterialTheme.typography.titleSmall.tabularNums(),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    if (listing.hasPriceDrop && listing.previousPrice != null) {
                        Text(
                            text = MarketplaceRegions.formatCurrencyAmount(
                                amount = listing.previousPrice,
                                currencyCode = listing.effectiveCurrencyCode,
                                countryCode = listing.countryCode
                            ),
                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                            textDecoration = TextDecoration.LineThrough,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "PRICE DROP -${listing.priceDropPercent}%",
                                style = MaterialTheme.typography.labelSmall.tabularNums(),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = listing.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (!hasPhoto && !isOwnListing) {
                        IconButton(
                            onClick = {
                                haptics.tick()
                                onToggleSave()
                            }
                        ) {
                            Icon(
                                imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                contentDescription = if (isSaved) "Remove bookmark" else "Save listing",
                                tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.scale(bookmarkScale)
                            )
                        }
                    }
                }

                // Line 2: Condition + 1-2 key specs
                if (lineTwoParts.isNotEmpty()) {
                    Text(
                        text = lineTwoParts.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Feature Badges: Buyer-only Cross-Border Warning, Carryability, Stock Quantity, Garage Sale Tag, Service Quote
                val crossBorder = remember(listing, businessPage, isOwnListing) {
                    if (isOwnListing) null
                    else listing.assessCrossBorder(businessPage).takeIf { it.shouldWarnBuyer }
                }
                val showCarryBadge = listing.carryabilityEnum != CarryabilityTier.NONE
                val showQtyBadge = listing.availableCount > 1 && listing.effectiveStatusEnum() == ListingStatus.ACTIVE
                val showGarageBadge = listing.hasGarageSale
                val showServiceBadge = listing.categoryEnum == ListingCategory.SERVICES
                val showWantedBadge = listing.isWantedPost
                val exchangeMode = listing.exchangeModeEnum
                val showExchangeBadge = exchangeMode == ExchangeMode.SWAP || exchangeMode == ExchangeMode.LOAN
                val showCampusBadge = listing.campusTag.isNotBlank()
                val showPickupByBadge = listing.pickupByLabel.isNotBlank()
                if (crossBorder != null || showCarryBadge || showQtyBadge || showGarageBadge ||
                    showServiceBadge || showWantedBadge || showExchangeBadge || showCampusBadge || showPickupByBadge
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (crossBorder != null) {
                            CrossBorderBadge(
                                assessment = crossBorder,
                                modifier = Modifier.testTag("cross_border_badge_${listing.id}")
                            )
                        }
                        if (showWantedBadge) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Campaign,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "WANTED",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        if (showExchangeBadge) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SwapHoriz,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = if (exchangeMode == ExchangeMode.SWAP) "SWAP" else "LOAN",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        if (showCampusBadge) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.School,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = listing.campusTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (showPickupByBadge) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "By ${listing.pickupByLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (showServiceBadge) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Handyman,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "Quote Request",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        if (showCarryBadge) {
                            val carryText = buildString {
                                append(listing.carryabilityEnum.shortLabel)
                                if (listing.estimatedDimensions.isNotBlank()) {
                                    append(" · ${listing.estimatedDimensions}")
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LocalShipping,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = carryText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (showQtyBadge) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "${listing.availableCount} left",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (showGarageBadge) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.8f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Storefront,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = listing.garageSaleTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Line 3: Location/distance + Posted date + positive seller trust & rating
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = lineThreeLocation,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (effectiveVerified) {
                            Icon(
                                imageVector = Icons.Filled.VerifiedUser,
                                contentDescription = "Verified seller",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        if (effectiveReviewCount > 0) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = "Seller rating",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = String.format(Locale.US, "%.1f", effectiveRating),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            Text(
                                text = listing.sellerName,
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
}

@Composable
fun ListingGridCard(
    listing: Listing,
    isSaved: Boolean,
    isOwnListing: Boolean,
    onClick: () -> Unit,
    onToggleSave: () -> Unit,
    modifier: Modifier = Modifier,
    sellerProfile: SellerProfile? = null,
    distanceLabel: String? = null,
    dataSaverEnabled: Boolean = false,
    compareModeActive: Boolean = false,
    isSelectedForCompare: Boolean = false,
    onToggleCompare: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    val isCompact = LocalCardDensity.current == CardDensity.COMPACT
    val reducedMotion = LocalReducedMotion.current
    val photoHeight = if (isCompact) 114.dp else 138.dp
    val effectiveVerified = sellerProfile?.verified ?: listing.sellerVerified
    val hasPhoto = listing.photoUrls.isNotEmpty()
    val photoModel = remember(listing.photoUrls, dataSaverEnabled, context) {
        if (!hasPhoto) null
        else {
            val raw = MediaPickerUtils.decodeDisplayModel(listing.photoUrls.first())
            ImageRequest.Builder(context)
                .data(raw)
                .size(if (dataSaverEnabled) 300 else 420)
                .allowRgb565(dataSaverEnabled)
                .build()
        }
    }
    val bookmarkScale by animateFloatAsState(
        targetValue = if (isSaved) 1.18f else 1.0f,
        animationSpec = if (reducedMotion) {
            tween(durationMillis = 0)
        } else {
            spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)
        },
        label = "grid_bookmark_pop"
    )
    val borderColor = when {
        isSelectedForCompare -> MaterialTheme.colorScheme.primary
        listing.promotionTierEnum == PromotionTier.FEATURED_TOP -> MaterialTheme.colorScheme.tertiary
        listing.promotionTierEnum == PromotionTier.SPOTLIGHT -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
    }

    Surface(
        onClick = {
            if (compareModeActive && onToggleCompare != null) {
                haptics.tick()
                onToggleCompare()
            } else {
                onClick()
            }
        },
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = if (listing.promoted || isSelectedForCompare) 2.dp else 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = if (isSelectedForCompare) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(photoHeight)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (hasPhoto) {
                    AsyncImage(
                        model = photoModel,
                        contentDescription = "${listing.title} photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(photoHeight)
                    )
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxWidth().height(photoHeight)
                    ) {
                        Icon(
                            imageVector = categoryIcon(listing.categoryEnum),
                            contentDescription = null,
                            tint = categoryTint(listing.categoryEnum),
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                if (listing.hasPriceDrop) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = "-${listing.priceDropPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
                if (compareModeActive && onToggleCompare != null) {
                    IconButton(
                        onClick = {
                            haptics.tick()
                            onToggleCompare()
                        },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .testTag("compare_toggle_${listing.id}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelectedForCompare) MaterialTheme.colorScheme.primary
                                    else MediaScrimMedium
                                )
                        ) {
                            Icon(
                                imageVector = if (isSelectedForCompare) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                contentDescription = if (isSelectedForCompare) "Selected to compare" else "Select to compare",
                                tint = if (isSelectedForCompare) MaterialTheme.colorScheme.onPrimary else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else if (!isOwnListing) {
                    IconButton(
                        onClick = {
                            haptics.tick()
                            onToggleSave()
                        },
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(30.dp)
                                .scale(bookmarkScale)
                                .clip(CircleShape)
                                .background(MediaScrimMedium)
                        ) {
                            Icon(
                                imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                contentDescription = if (isSaved) "Remove bookmark" else "Save listing",
                                tint = if (isSaved) MaterialTheme.colorScheme.primaryContainer else Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(7.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                ) {
                    Text(
                        text = listing.formattedPrice,
                        style = MaterialTheme.typography.labelLarge.tabularNums(),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = if (isCompact) 7.dp else 9.dp)
            ) {
                if (!listing.categorySelection.isEmpty) {
                    val compactPath = remember(listing.categorySelection, listing.countryCode) {
                        val parts = listing.categorySelection.segments(listing.countryCode.takeIf { it.isNotBlank() })
                        if (parts.size >= 2) parts.takeLast(2).joinToString(" › ")
                        else parts.joinToString(" › ")
                    }
                    if (compactPath.isNotBlank()) {
                        Text(
                            text = compactPath,
                            style = MaterialTheme.typography.labelSmall,
                            color = categoryTint(listing.categoryEnum),
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("listing_grid_category_path_${listing.id}")
                        )
                    }
                }
                Text(
                    text = listing.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = buildString {
                            append(listing.shortLocation)
                            if (!distanceLabel.isNullOrBlank()) {
                                append(" · ")
                                append(distanceLabel)
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (effectiveVerified) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = "Verified seller",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PromotedSpotlightCard(
    listing: Listing,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sellerProfile: SellerProfile? = null,
    distanceLabel: String? = null,
    isOwnListing: Boolean = false,
    businessPage: BusinessPage? = null
) {
    val tint = categoryTint(listing.categoryEnum)
    val effectiveVerified = sellerProfile?.verified ?: listing.sellerVerified
    val effectiveRating = sellerProfile?.ratingAverage ?: listing.sellerRating
    val effectiveReviews = sellerProfile?.reviewCount ?: listing.sellerReviewCount
    val crossBorder = remember(listing, businessPage, isOwnListing) {
        if (isOwnListing) null
        else listing.assessCrossBorder(businessPage).takeIf { it.shouldWarnBuyer }
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .width(272.dp)
            .border(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    PromotionBadge(listing.promotionTierEnum, listing.premiumPaymentModeEnum)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (listing.hasPriceDrop && listing.previousPrice != null) {
                            Text(
                                text = "-${listing.priceDropPercent}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = listing.formattedPrice,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = listing.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (crossBorder != null) {
                    CrossBorderBadge(
                        assessment = crossBorder,
                        modifier = Modifier.testTag("cross_border_badge_${listing.id}")
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (effectiveVerified) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = "Verified seller",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    RatingBadge(
                        ratingAverage = effectiveRating,
                        reviewCount = effectiveReviews,
                        compact = true
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = categoryIcon(listing.categoryEnum),
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${listing.sellerName} · ${listing.shortLocation}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (distanceLabel != null) {
                        Spacer(modifier = Modifier.width(4.dp))
                        DistancePill(distanceLabel = distanceLabel)
                    }
                }
            }
        }
    }
}

@Composable
fun SeoPreviewCard(
    slugPrefix: String,
    slug: String,
    title: String,
    tags: List<String>,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Public,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "SEO & SHAREABLE LINK PREVIEW",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "https://localtrust.app/$slugPrefix/$slug",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            if (title.isNotBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (tags.isNotEmpty()) {
                Text(
                    text = "Keywords: ${tags.joinToString(" · ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.GppMaybe
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ai.MediaPickerUtils
import com.example.model.AccountType
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.model.ListingStatus
import com.example.model.PremiumPaymentMode
import com.example.model.PromotionTier
import com.example.model.SellerProfile
import com.example.model.formatLastSeen
import com.google.firebase.Timestamp
import java.util.Locale

fun categoryIcon(category: ListingCategory): ImageVector = when (category) {
    ListingCategory.PRODUCTS -> Icons.Filled.Inventory2
    ListingCategory.SERVICES -> Icons.Filled.Handyman
    ListingCategory.VEHICLES -> Icons.Filled.DirectionsCar
    ListingCategory.HOUSING -> Icons.Filled.Apartment
    ListingCategory.COMMUNITY -> Icons.Filled.Groups
}

@Composable
fun categoryTint(category: ListingCategory): Color = when (category) {
    ListingCategory.PRODUCTS -> MaterialTheme.colorScheme.primary
    ListingCategory.SERVICES -> MaterialTheme.colorScheme.secondary
    ListingCategory.VEHICLES -> MaterialTheme.colorScheme.tertiary
    ListingCategory.HOUSING -> Color(0xFF5D4E8C)
    ListingCategory.COMMUNITY -> Color(0xFF2B6F8E)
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
                text = if (reviewCount > 0) {
                    "${String.format(Locale.US, "%.1f", ratingAverage)} ($reviewCount)"
                } else {
                    "New"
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
    modifier: Modifier = Modifier
) {
    val label = formatLastSeen(timestamp)
    val isOnline = label == "Online now"
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(
                    if (isOnline) MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isOnline) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (isOnline) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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
    distanceLabel: String? = null
) {
    val catTint = categoryTint(listing.categoryEnum)
    val borderColor = when (listing.promotionTierEnum) {
        PromotionTier.FEATURED_TOP -> MaterialTheme.colorScheme.tertiary
        PromotionTier.SPOTLIGHT -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
        PromotionTier.NONE -> MaterialTheme.colorScheme.outline
    }
    val effectiveVerified = sellerProfile?.verified ?: listing.sellerVerified
    val effectiveRating = sellerProfile?.ratingAverage ?: listing.sellerRating
    val effectiveReviewCount = sellerProfile?.reviewCount ?: listing.sellerReviewCount
    val effectiveLastSeen = sellerProfile?.effectiveLastSeen ?: listing.sellerLastSeenAt ?: listing.updatedAt

    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        tonalElevation = if (listing.promoted) 2.dp else 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = if (listing.promotionTierEnum == PromotionTier.FEATURED_TOP) 1.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(20.dp)
            )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    val primaryBadgeText = remember(listing.id, listing.categorySelection) {
                        listing.categorySelection.level1.takeIf { it.isNotBlank() }
                    }
                    CategoryBadge(
                        category = listing.categoryEnum,
                        compact = true,
                        labelOverride = primaryBadgeText
                    )

                    if (listing.promoted) {
                        PromotionBadge(listing.promotionTierEnum, listing.premiumPaymentModeEnum)
                    }

                    if (listing.statusEnum != ListingStatus.ACTIVE) {
                        val isReserved = listing.statusEnum == ListingStatus.RESERVED
                        Surface(
                            color = if (isReserved) MaterialTheme.colorScheme.tertiaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = listing.statusEnum.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isReserved) MaterialTheme.colorScheme.onTertiaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (isReserved) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                if (!isOwnListing) {
                    IconButton(
                        onClick = onToggleSave,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = if (isSaved) "Remove bookmark" else "Save listing",
                            tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (listing.photoUrls.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    AsyncImage(
                        model = MediaPickerUtils.decodeDisplayModel(listing.photoUrls.first()),
                        contentDescription = "${listing.title} photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(148.dp)
                    )
                    if (listing.photoUrls.size > 1) {
                        Surface(
                            color = Color(0xB31C1917),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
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
                                    text = "${listing.photoUrls.size} photos",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = listing.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                )
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = listing.formattedPrice,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = listing.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (!listing.categorySelection.isEmpty) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = listing.categoryBreadcrumb,
                    style = MaterialTheme.typography.labelSmall,
                    color = catTint,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val attributeChips = remember(listing.id, listing.attributes, listing.category) {
                listing.displayAttributes.entries.take(3).map { (k, v) ->
                    val label = listing.categoryEnum.customFields.firstOrNull { it.key == k }?.label ?: k
                    label to v
                }
            }
            if (attributeChips.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    attributeChips.forEach { (label, v) ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "$label: $v",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Seller Credibility, Rating & Badges Row
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(catTint.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = listing.sellerName.firstOrNull()?.uppercase() ?: "S",
                            style = MaterialTheme.typography.labelSmall,
                            color = catTint,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = listing.sellerName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (listing.sellerAccountTypeEnum == AccountType.BUSINESS) {
                    BusinessBadge()
                }
                if (listing.buyerProtectionEnabled) {
                    BuyerProtectionBadge(compact = true)
                }
                VerificationBadge(verified = effectiveVerified, compact = true)
                RatingBadge(
                    ratingAverage = effectiveRating,
                    reviewCount = effectiveReviewCount,
                    compact = true
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                LastSeenLabel(timestamp = effectiveLastSeen)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (distanceLabel != null) {
                        DistancePill(distanceLabel = distanceLabel)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = listing.shortLocation,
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

@Composable
fun PromotedSpotlightCard(
    listing: Listing,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sellerProfile: SellerProfile? = null,
    distanceLabel: String? = null
) {
    val tint = categoryTint(listing.categoryEnum)
    val effectiveVerified = sellerProfile?.verified ?: listing.sellerVerified
    val effectiveRating = sellerProfile?.ratingAverage ?: listing.sellerRating
    val effectiveReviews = sellerProfile?.reviewCount ?: listing.sellerReviewCount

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
                    Text(
                        text = listing.formattedPrice,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = listing.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VerificationBadge(verified = effectiveVerified, compact = true)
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

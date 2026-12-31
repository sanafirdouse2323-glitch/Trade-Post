package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.InAppNotificationItem
import com.example.model.NotificationKind
import com.example.ui.theme.ThemeMode

@Composable
fun OfflineStatusBanner(
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = modifier
            .fillMaxWidth()
            .testTag("offline_status_banner")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.CloudOff,
                contentDescription = "Offline",
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Offline — showing saved data. Reconnect to send messages or publish updates.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class OnboardingPage(
    val icon: ImageVector,
    val roleLabel: String,
    val title: String,
    val whyUseful: String,
    val body: String,
    val highlights: List<String> = emptyList()
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingTourDialog(
    onDismiss: () -> Unit,
    reducedMotion: Boolean = false,
    onOpenStudentPass: (() -> Unit)? = null,
    onOpenAdvertiserShowcase: (() -> Unit)? = null,
    onOpenPromoPopup: (() -> Unit)? = null,
    onOpenPhoneSignIn: (() -> Unit)? = null
) {
    val pages = remember {
        listOf(
            OnboardingPage(
                icon = Icons.Filled.Explore,
                roleLabel = "Buyers",
                title = "How LocalTrust Works",
                whyUseful = "1. Browse nearby · 2. Chat & verify · 3. Pay on pickup",
                body = "Explore 12 categories and nested subcategories with smart filters, nearby map pins, saved searches, and side-by-side comparison for up to 3 listings.",
                highlights = listOf("12 Categories", "Nearby Map", "Compare 2–3")
            ),
            OnboardingPage(
                icon = Icons.Filled.AddCircleOutline,
                roleLabel = "Sellers",
                title = "Post Fast & Declutter",
                whyUseful = "Turn clutter or dorm move-outs into cash in one flow",
                body = "Use Quick Listing for a one-screen post, or the 5-step Wizard for specs, safe-meetup zones, expiry options (30/60/90d), Quality Score ring, and batch Snap & Split.",
                highlights = listOf("Quick Post", "Quality Ring", "Snap & Split")
            ),
            OnboardingPage(
                icon = Icons.Filled.AutoAwesome,
                roleLabel = "AI Studio",
                title = "AI Studio & Deep Research",
                whyUseful = "Price fairly, generate SVG flyers & run 2-pass web research",
                body = "7 built-in AI tools help you draft listings, check photos, translate chats, run live fact-checked searches, score rules, and compile cited Deep Research reports.",
                highlights = listOf("Deep Research", "SVG Flyers", "Live Translate")
            ),
            OnboardingPage(
                icon = Icons.AutoMirrored.Filled.Chat,
                roleLabel = "Students",
                title = "Campus Pass & Safe-Meetup",
                whyUseful = "Built for university dorm moves, swaps & safe handovers",
                body = "Filter by university, request .edu email review, negotiate offers or swaps, and confirm in-person pickups with a 4-digit PIN at Safe-Meetup Zones.",
                highlights = listOf("Campus Pass", "Swap & Free", "4-Digit PIN")
            ),
            OnboardingPage(
                icon = Icons.Filled.Storefront,
                roleLabel = "Sponsors",
                title = "Storefronts & Promo Ads",
                whyUseful = "Reach nearby shoppers with transparent, reviewed promotions",
                body = "Launch a Business Page with boosts and an inquiry guarantee. Local advertisers can preview and book clearly labeled Sponsored cards and spotlight pop-up ads.",
                highlights = listOf("Business Page", "Pop-Up Ad", "Boost Guarantee")
            ),
            OnboardingPage(
                icon = Icons.Filled.Shield,
                roleLabel = "Safety",
                title = "Sign In, Privacy & Safety",
                whyUseful = "Google Sign-In, optional SMS OTP, Scam Shield & 6 languages",
                body = "Browse locally or sync with Google Sign-In and optional SMS phone verification. Exact GPS stays private (~1.1 km public), chats get scam alerts, and Settings supports 6 languages & RTL.",
                highlights = listOf("Google + SMS OTP", "Scam Shield", "6 Languages")
            )
        )
    }
    var pageIndex by remember { mutableIntStateOf(0) }
    val isFirst = pageIndex == 0
    val isLast = pageIndex == pages.lastIndex
    val quickJumpRoles = remember {
        listOf("Buyers" to 0, "Sellers" to 1, "Students" to 3, "Sponsors" to 4)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        tonalElevation = 6.dp,
        modifier = Modifier.testTag("onboarding_tour_dialog"),
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "${pageIndex + 1} of ${pages.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .testTag("onboarding_step_label")
                        )
                    }
                    if (!isLast) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("onboarding_skip_button")
                        ) {
                            Text("Skip")
                        }
                    } else {
                        Spacer(modifier = Modifier.height(48.dp))
                    }
                }
                val haptics = rememberAppHaptics()
                // Role quick-jump pills for instant exploration
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    quickJumpRoles.forEach { (label, targetIdx) ->
                        val active = pageIndex == targetIdx
                        val pillBg by animateColorAsState(
                            targetValue = if (active) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            animationSpec = tween(if (reducedMotion) 0 else 180),
                            label = "onboarding_role_bg_$label"
                        )
                        val pillFg by animateColorAsState(
                            targetValue = if (active) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            animationSpec = tween(if (reducedMotion) 0 else 180),
                            label = "onboarding_role_fg_$label"
                        )
                        Surface(
                            color = pillBg,
                            shape = RoundedCornerShape(50),
                            onClick = {
                                if (!active) haptics.tick()
                                pageIndex = targetIdx
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("onboarding_role_${label.lowercase()}")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = pillFg,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
                AnimatedContent(
                    targetState = pageIndex,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else {
                            val dir = if (targetState > initialState) 1 else -1
                            (slideInHorizontally(tween(220)) { it / 4 * dir } + fadeIn(tween(200))) togetherWith
                                (slideOutHorizontally(tween(220)) { -it / 4 * dir } + fadeOut(tween(160)))
                        }
                    },
                    label = "onboarding_header"
                ) { idx ->
                    val current = pages[idx]
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (idx == 0 || idx == 4) {
                            val artRes = if (idx == 4) R.drawable.img_promo_popup_ad else R.drawable.img_feature_spotlight
                            val artPreview = if (LocalInspectionMode.current) painterResource(artRes) else null
                            AsyncImage(
                                model = artRes,
                                contentDescription = if (idx == 4) "LocalTrust promotional ad preview" else "LocalTrust feature highlights",
                                placeholder = artPreview,
                                error = artPreview,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .heightIn(max = 136.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                        } else {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                            ) {
                                Icon(
                                    imageVector = current.icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Text(
                            text = current.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                AnimatedContent(
                    targetState = pageIndex,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else {
                            fadeIn(tween(200)) togetherWith fadeOut(tween(160))
                        }
                    },
                    label = "onboarding_body"
                ) { idx ->
                    val current = pages[idx]
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = current.whyUseful,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                        Text(
                            text = current.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (current.highlights.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                current.highlights.forEach { label ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (idx == 3 && onOpenStudentPass != null) {
                            TextButton(
                                onClick = {
                                    onDismiss()
                                    onOpenStudentPass()
                                },
                                modifier = Modifier.testTag("onboarding_open_student_pass_button")
                            ) {
                                Text("Preview Campus Pass")
                            }
                        } else if (idx == 4 && (onOpenAdvertiserShowcase != null || onOpenPromoPopup != null)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                            ) {
                                if (onOpenPromoPopup != null) {
                                    TextButton(
                                        onClick = {
                                            onDismiss()
                                            onOpenPromoPopup()
                                        },
                                        modifier = Modifier.testTag("onboarding_open_promo_popup_button")
                                    ) {
                                        Text("Open Promo Ad Pop-Up")
                                    }
                                }
                                if (onOpenAdvertiserShowcase != null) {
                                    TextButton(
                                        onClick = {
                                            onDismiss()
                                            onOpenAdvertiserShowcase()
                                        },
                                        modifier = Modifier.testTag("onboarding_open_ads_showcase_button")
                                    ) {
                                        Text("Preview Sponsor Ads")
                                    }
                                }
                            }
                        } else if (idx == 5 && onOpenPhoneSignIn != null) {
                            TextButton(
                                onClick = {
                                    onDismiss()
                                    onOpenPhoneSignIn()
                                },
                                modifier = Modifier.testTag("onboarding_open_phone_signin_button")
                            ) {
                                Text("Sign In / Verify via SMS")
                            }
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    pages.indices.forEach { idx ->
                        val active = idx == pageIndex
                        val pillWidth by animateDpAsState(
                            targetValue = if (active) 22.dp else 6.dp,
                            animationSpec = tween(if (reducedMotion) 0 else 200),
                            label = "onboarding_dot_$idx"
                        )
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(pillWidth)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                )
                        )
                    }
                }
            }
        },
        dismissButton = {
            if (!isFirst) {
                TextButton(
                    onClick = { pageIndex -= 1 },
                    modifier = Modifier.testTag("onboarding_back_button")
                ) {
                    Text("Back")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isLast) onDismiss() else pageIndex += 1
                },
                modifier = Modifier.testTag("onboarding_next_button")
            ) {
                Text(if (isLast) "Get Started" else "Next")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InAppNotificationCenterSheet(
    items: List<InAppNotificationItem>,
    onDismiss: () -> Unit,
    onItemClick: (InAppNotificationItem) -> Unit,
    quietHoursActiveLabel: String? = null,
    onOpenSettings: (() -> Unit)? = null
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("notification_center_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Notifications",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (!quietHoursActiveLabel.isNullOrBlank()) {
                        Text(
                            text = "Quiet hours active ($quietHoursActiveLabel)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onOpenSettings != null) {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("notification_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = "Notification settings"
                            )
                        }
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Done")
                    }
                }
            }

            if (items.isEmpty()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsNone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = "You're all caught up",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Unread messages, Safe-Meetup order updates, price drops on saved items, and expiring listings appear here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(items, key = { it.id }) { item ->
                        val (icon, tint) = when (item.kind) {
                            NotificationKind.MESSAGE -> Icons.AutoMirrored.Filled.Chat to MaterialTheme.colorScheme.primary
                            NotificationKind.OFFER -> Icons.Filled.LocalOffer to MaterialTheme.colorScheme.tertiary
                            NotificationKind.ORDER_UPDATE -> Icons.Filled.CheckCircle to MaterialTheme.colorScheme.secondary
                            NotificationKind.DISPUTE -> Icons.Filled.WarningAmber to MaterialTheme.colorScheme.error
                            NotificationKind.EXPIRING_LISTING -> Icons.Filled.Schedule to MaterialTheme.colorScheme.tertiary
                            NotificationKind.PRICE_DROP -> Icons.AutoMirrored.Filled.TrendingDown to MaterialTheme.colorScheme.primary
                            NotificationKind.FOLLOWED_SELLER -> Icons.Filled.Storefront to MaterialTheme.colorScheme.secondary
                            NotificationKind.VERIFICATION -> Icons.Filled.VerifiedUser to MaterialTheme.colorScheme.primary
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onItemClick(item) }
                                .testTag("notification_item_${item.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(tint.copy(alpha = 0.14f))
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = tint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceSettingsCard(
    themeMode: ThemeMode,
    reducedMotion: Boolean,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleReducedMotion: (Boolean) -> Unit,
    onReplayTour: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("appearance_settings_card")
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
                    imageVector = Icons.Filled.Palette,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Appearance & Comfort",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = themeMode == mode,
                        onClick = { onSelectThemeMode(mode) },
                        label = { Text(mode.label, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Reduced Motion",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Minimize animated transitions across screens.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = reducedMotion,
                    onCheckedChange = onToggleReducedMotion,
                    modifier = Modifier.testTag("reduced_motion_switch")
                )
            }
            TextButton(
                onClick = onReplayTour,
                modifier = Modifier.testTag("replay_onboarding_tour_button")
            ) {
                Text("Replay Safety Quick Tour")
            }
        }
    }
}

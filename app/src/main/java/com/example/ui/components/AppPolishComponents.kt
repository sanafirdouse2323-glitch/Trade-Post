package com.example.ui.components

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
    onOpenAdvertiserShowcase: (() -> Unit)? = null
) {
    val pages = remember {
        listOf(
            OnboardingPage(
                icon = Icons.Filled.Explore,
                roleLabel = "Buyers",
                title = "Welcome & Browse Nearby",
                whyUseful = "Find verified neighborhood deals without endless scrolling",
                body = "Explore local listings by category, search, saved searches, distance radius, and Quick filters — switch smoothly between list and grid views or compare up to 3 listings side by side.",
                highlights = listOf("Discover", "Compare 2–3", "Quick Filters")
            ),
            OnboardingPage(
                icon = Icons.Filled.AddCircleOutline,
                roleLabel = "Sellers",
                title = "Post in Seconds",
                whyUseful = "Turn clutter or dorm move-outs into cash in one flow",
                body = "Start with Quick Listing for a fast one-screen post, or jump into Full Wizard for specs, safe-zone, carryability, drafts, Quality Score ring, and batch Snap & Split.",
                highlights = listOf("Quick Listing", "Quality Ring", "Snap & Split")
            ),
            OnboardingPage(
                icon = Icons.Filled.AutoAwesome,
                roleLabel = "AI Studio",
                title = "Quiet Smart Helpers",
                whyUseful = "Price fairly, check photos, and translate chats with one tap",
                body = "Helpful Gemini AI sits inside your tools when you need it — photo auto-fill, condition checks, fair-price hints, and inline message translation — never interrupting your flow.",
                highlights = listOf("Photo Auto-Fill", "Price Hints", "Translation")
            ),
            OnboardingPage(
                icon = Icons.AutoMirrored.Filled.Chat,
                roleLabel = "Students",
                title = "Campus Pass & Safe-Meetup",
                whyUseful = "Built for university dorm moves, textbook swaps & safe handovers",
                body = "Use the classic Campus Marketplace Pass to filter by university, request .edu email review, send offers or swaps, and confirm in-person pickups with a 4-digit PIN at Safe-Meetup Zones.",
                highlights = listOf("Campus Pass", "Swap & Free", "4-Digit PIN")
            ),
            OnboardingPage(
                icon = Icons.Filled.Storefront,
                roleLabel = "Sponsors",
                title = "Storefronts & Local Ads",
                whyUseful = "Give local shops and external sponsors transparent reach",
                body = "Manage your Business Page, Reviews, and Boost Credits in Studio. External advertisers can book separate, clearly labeled Sponsored placements with DSA / FTC transparency.",
                highlights = listOf("Business Page", "Sponsored Ads", "Ad Preview")
            ),
            OnboardingPage(
                icon = Icons.Filled.Shield,
                roleLabel = "Safety",
                title = "Privacy, Safety & Controls",
                whyUseful = "Exact addresses stay private and scams get flagged early",
                body = "Automatic scam alerts protect chats, ads stay transparently labeled, and Settings lets you adjust region, currency, theme, data export, and replay this guide anytime.",
                highlights = listOf("Scam Shield", "Privacy", "Regional Controls")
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
                // Role quick-jump pills for instant exploration
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    quickJumpRoles.forEach { (label, targetIdx) ->
                        val active = pageIndex == targetIdx
                        Surface(
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(50),
                            onClick = { pageIndex = targetIdx },
                            modifier = Modifier.testTag("onboarding_role_${label.lowercase()}")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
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
                        } else if (idx == 4 && onOpenAdvertiserShowcase != null) {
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

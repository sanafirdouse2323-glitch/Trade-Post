package com.example.ui.screens

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ai.TradePostImageLoader
import com.example.model.CardDensity
import com.example.model.DiscoverLayoutMode
import com.example.model.DistanceUnit
import com.example.model.EuComplianceContent
import com.example.model.EuPolicySection
import com.example.model.NotificationPrefs
import com.example.model.RegionalComplianceRegistry
import com.example.ui.components.rememberAppHaptics
import com.example.ui.state.SortOption
import com.example.ui.theme.ThemeMode
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    dynamicColorEnabled: Boolean,
    reducedMotion: Boolean,
    hapticsEnabled: Boolean,
    cardDensity: CardDensity,
    discoverLayoutMode: DiscoverLayoutMode,
    distanceUnit: DistanceUnit,
    defaultSortOption: SortOption,
    defaultRadiusKm: Long,
    dataSaverEnabled: Boolean,
    notificationPrefs: NotificationPrefs,
    blockedUsersCount: Int,
    isCloudSignedIn: Boolean,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onToggleReducedMotion: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onSelectCardDensity: (CardDensity) -> Unit,
    onSelectDiscoverLayoutMode: (DiscoverLayoutMode) -> Unit,
    onSelectDistanceUnit: (DistanceUnit) -> Unit,
    onSelectDefaultSortOption: (SortOption) -> Unit,
    onChangeDefaultRadiusKm: (Long) -> Unit,
    onToggleDataSaver: (Boolean) -> Unit,
    onUpdateNotificationPrefs: ((NotificationPrefs) -> NotificationPrefs) -> Unit,
    onReplayTour: () -> Unit,
    onOpenEuCompliance: (EuPolicySection) -> Unit,
    onOpenPrivacyNotice: () -> Unit,
    onSignInWithGoogleClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onDeleteAccountConfirmed: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberAppHaptics()

    var cacheSizeBytes by remember { mutableLongStateOf(0L) }
    var isClearingCache by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val currentHour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val quietActiveNow = notificationPrefs.isWithinQuietHours(currentHour)

    LaunchedEffect(context) {
        cacheSizeBytes = TradePostImageLoader.estimateCacheSizeBytes(context)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 36.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .testTag("settings_screen_list")
        ) {
            // 1. Appearance & Accessibility
            item(key = "settings_appearance") {
                SettingsSectionCard(
                    icon = Icons.Filled.Palette,
                    title = "Appearance & Accessibility",
                    subtitle = "Theme, wallpaper colors, spacing & tactile feedback"
                ) {
                    Text(
                        text = "Theme",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = {
                                    haptics.tick()
                                    onSelectThemeMode(mode)
                                },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("settings_theme_${mode.name.lowercase()}")
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    SettingsSwitchRow(
                        title = "Dynamic Color (Material You)",
                        subtitle = if (supportsDynamicColor) {
                            "Adapt accents to your wallpaper instead of LocalTrust terracotta."
                        } else {
                            "Requires Android 12 or newer (using LocalTrust palette)."
                        },
                        checked = dynamicColorEnabled && supportsDynamicColor,
                        enabled = supportsDynamicColor,
                        onCheckedChange = {
                            haptics.tick()
                            onToggleDynamicColor(it)
                        },
                        testTag = "settings_dynamic_color_switch"
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = "Discover layout",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DiscoverLayoutMode.entries.forEach { mode ->
                            FilterChip(
                                selected = discoverLayoutMode == mode,
                                onClick = {
                                    haptics.tick()
                                    onSelectDiscoverLayoutMode(mode)
                                },
                                label = { Text(if (mode == DiscoverLayoutMode.GRID) "2-Column Grid" else "Detailed List") },
                                modifier = Modifier.testTag("settings_layout_${mode.name.lowercase()}")
                            )
                        }
                    }

                    Text(
                        text = "Card spacing",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CardDensity.entries.forEach { density ->
                            FilterChip(
                                selected = cardDensity == density,
                                onClick = {
                                    haptics.tick()
                                    onSelectCardDensity(density)
                                },
                                label = { Text(density.label) },
                                modifier = Modifier.testTag("settings_density_${density.name.lowercase()}")
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    SettingsSwitchRow(
                        title = "Haptic Feedback",
                        subtitle = "Subtle tactile ticks when saving, filtering, or verifying PINs.",
                        checked = hapticsEnabled,
                        onCheckedChange = { onToggleHaptics(it) },
                        testTag = "settings_haptics_switch"
                    )
                    SettingsSwitchRow(
                        title = "Reduced Motion",
                        subtitle = "Minimize animated transitions and save-button bounce.",
                        checked = reducedMotion,
                        onCheckedChange = {
                            haptics.tick()
                            onToggleReducedMotion(it)
                        },
                        testTag = "settings_reduced_motion_switch"
                    )
                    TextButton(
                        onClick = {
                            haptics.tick()
                            onReplayTour()
                            onBack()
                        },
                        modifier = Modifier.testTag("settings_replay_tour_button")
                    ) {
                        Text("Replay Safety Quick Tour")
                    }
                }
            }

            // 2. Notifications & Quiet Hours
            item(key = "settings_notifications") {
                SettingsSectionCard(
                    icon = Icons.Filled.NotificationsActive,
                    title = "Notifications & Quiet Hours",
                    subtitle = "${notificationPrefs.enabledTopicsCount} of 6 alert topics enabled"
                ) {
                    SettingsSwitchRow(
                        title = "Messages",
                        subtitle = "New buyer and seller chat messages.",
                        checked = notificationPrefs.messagesEnabled,
                        onCheckedChange = { v ->
                            haptics.tick()
                            onUpdateNotificationPrefs { it.copy(messagesEnabled = v) }
                        },
                        testTag = "settings_notif_messages"
                    )
                    SettingsSwitchRow(
                        title = "Offers & Counter-Offers",
                        subtitle = "Alerts when a buyer submits or edits an offer.",
                        checked = notificationPrefs.offersEnabled,
                        onCheckedChange = { v ->
                            haptics.tick()
                            onUpdateNotificationPrefs { it.copy(offersEnabled = v) }
                        },
                        testTag = "settings_notif_offers"
                    )
                    SettingsSwitchRow(
                        title = "Price Drops",
                        subtitle = "Notified when saved listings drop in price.",
                        checked = notificationPrefs.priceDropsEnabled,
                        onCheckedChange = { v ->
                            haptics.tick()
                            onUpdateNotificationPrefs { it.copy(priceDropsEnabled = v) }
                        },
                        testTag = "settings_notif_price_drops"
                    )
                    SettingsSwitchRow(
                        title = "Followed Sellers",
                        subtitle = "New listings posted by sellers you follow.",
                        checked = notificationPrefs.followedSellersEnabled,
                        onCheckedChange = { v ->
                            haptics.tick()
                            onUpdateNotificationPrefs { it.copy(followedSellersEnabled = v) }
                        },
                        testTag = "settings_notif_followed"
                    )
                    SettingsSwitchRow(
                        title = "Safe-Meetup Reminders",
                        subtitle = "Handover updates, PIN status, and dispute alerts.",
                        checked = notificationPrefs.meetupRemindersEnabled,
                        onCheckedChange = { v ->
                            haptics.tick()
                            onUpdateNotificationPrefs { it.copy(meetupRemindersEnabled = v) }
                        },
                        testTag = "settings_notif_meetup"
                    )
                    SettingsSwitchRow(
                        title = "Listing Expiry Nudges",
                        subtitle = "48-hour heads-up before your ads expire.",
                        checked = notificationPrefs.listingExpiryEnabled,
                        onCheckedChange = { v ->
                            haptics.tick()
                            onUpdateNotificationPrefs { it.copy(listingExpiryEnabled = v) }
                        },
                        testTag = "settings_notif_expiry"
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    SettingsSwitchRow(
                        title = "Quiet Hours",
                        subtitle = if (notificationPrefs.quietHoursEnabled) {
                            "${notificationPrefs.quietHoursLabel}${if (quietActiveNow) " · Active now" else ""}"
                        } else {
                            "Mute in-app alert banners overnight."
                        },
                        checked = notificationPrefs.quietHoursEnabled,
                        onCheckedChange = { v ->
                            haptics.tick()
                            onUpdateNotificationPrefs { it.copy(quietHoursEnabled = v) }
                        },
                        testTag = "settings_quiet_hours_switch"
                    )

                    AnimatedVisibility(visible = notificationPrefs.quietHoursEnabled) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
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
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Bedtime,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = notificationPrefs.quietHoursLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    HourStepperChip(
                                        label = "Start",
                                        hour = notificationPrefs.quietStartHour,
                                        onStep = { delta ->
                                            haptics.tick()
                                            onUpdateNotificationPrefs {
                                                it.copy(quietStartHour = (it.quietStartHour + delta + 24) % 24)
                                            }
                                        }
                                    )
                                    HourStepperChip(
                                        label = "End",
                                        hour = notificationPrefs.quietEndHour,
                                        onStep = { delta ->
                                            haptics.tick()
                                            onUpdateNotificationPrefs {
                                                it.copy(quietEndHour = (it.quietEndHour + delta + 24) % 24)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Browsing & Data Saver
            item(key = "settings_browsing") {
                SettingsSectionCard(
                    icon = Icons.Filled.Tune,
                    title = "Browsing & Data Saver",
                    subtitle = "Default feed sort, distance units & image bandwidth"
                ) {
                    Text(
                        text = "Default sort order",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SortOption.entries.forEach { option ->
                            FilterChip(
                                selected = defaultSortOption == option,
                                onClick = {
                                    haptics.tick()
                                    onSelectDefaultSortOption(option)
                                },
                                label = { Text(option.label, style = MaterialTheme.typography.labelMedium) },
                                modifier = Modifier.testTag("settings_sort_${option.name.lowercase()}")
                            )
                        }
                    }

                    Text(
                        text = "Distance unit",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DistanceUnit.entries.forEach { unit ->
                            FilterChip(
                                selected = distanceUnit == unit,
                                onClick = {
                                    haptics.tick()
                                    onSelectDistanceUnit(unit)
                                },
                                label = { Text(unit.label) },
                                modifier = Modifier.testTag("settings_unit_${unit.name.lowercase()}")
                            )
                        }
                    }

                    val radiusLabel = if (defaultRadiusKm <= 0L) {
                        "Unlimited (all distances)"
                    } else if (distanceUnit == DistanceUnit.MI) {
                        "${(defaultRadiusKm * 0.621371).roundToInt()} mi"
                    } else {
                        "$defaultRadiusKm km"
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Default GPS radius",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = radiusLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = defaultRadiusKm.toFloat(),
                            onValueChange = { onChangeDefaultRadiusKm(it.roundToInt().toLong()) },
                            valueRange = 0f..80f,
                            steps = 15,
                            modifier = Modifier.testTag("settings_radius_slider")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    SettingsSwitchRow(
                        leadingIcon = Icons.Filled.DataSaverOn,
                        title = "Data Saver Mode",
                        subtitle = "Prefer lighter WebP thumbnails and reduce background image memory.",
                        checked = dataSaverEnabled,
                        onCheckedChange = {
                            haptics.tick()
                            onToggleDataSaver(it)
                        },
                        testTag = "settings_data_saver_switch"
                    )
                }
            }

            // 4. Privacy, Safety & Legal
            item(key = "settings_privacy_legal") {
                SettingsSectionCard(
                    icon = Icons.Filled.Shield,
                    title = "Privacy, Safety & Legal",
                    subtitle = if (blockedUsersCount > 0) "$blockedUsersCount blocked account(s)" else "Data controls, policies & billing terms"
                ) {
                    SettingsLinkRow(
                        icon = Icons.Filled.Shield,
                        title = "Privacy & AI Notice",
                        subtitle = "Approximate GPS rounding & on-demand Gemini processing",
                        onClick = {
                            showPrivacyDialog = true
                            onOpenPrivacyNotice()
                        },
                        testTag = "settings_privacy_notice_row"
                    )
                    SettingsLinkRow(
                        icon = Icons.Filled.Gavel,
                        title = "Policies, Cookies & Legal Hub",
                        subtitle = "Privacy, regional safety & data export",
                        onClick = { onOpenEuCompliance(EuPolicySection.OVERVIEW) },
                        testTag = "settings_legal_hub_row"
                    )
                    SettingsLinkRow(
                        icon = Icons.Filled.Payment,
                        title = "Payments & Billing Policy",
                        subtitle = "Safe-Meetup pay on pickup & advertising terms",
                        onClick = { onOpenEuCompliance(EuPolicySection.PAYMENTS_LEMON_SQUEEZY) },
                        testTag = "settings_billing_policy_row"
                    )
                }
            }

            // 4b. Launch Readiness Diagnostics (real live checks)
            item(key = "settings_launch_readiness") {
                val firebaseConfigured = remember(context) {
                    runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
                }
                val pendingLegalTodos = remember {
                    listOf(
                        EuComplianceContent.OPERATOR_LEGAL_NAME,
                        EuComplianceContent.OPERATOR_ADDRESS,
                        EuComplianceContent.OPERATOR_REGISTRATION,
                        EuComplianceContent.OPERATOR_VAT_ID,
                        EuComplianceContent.OPERATOR_SUPPORT_EMAIL,
                        EuComplianceContent.OPERATOR_DPO_EMAIL,
                        EuComplianceContent.OPERATOR_DSA_EMAIL,
                        EuComplianceContent.OPERATOR_SUPERVISORY_AUTHORITY,
                        EuComplianceContent.OPERATOR_DSC_AUTHORITY,
                        EuComplianceContent.OPERATOR_DISPUTE_BODY,
                        EuComplianceContent.LEMON_SQUEEZY_STORE_URL,
                        RegionalComplianceRegistry.SAFETY_EMAIL,
                        RegionalComplianceRegistry.DMCA_AGENT_EMAIL,
                        RegionalComplianceRegistry.GRIEVANCE_OFFICER
                    ).count { it.contains("[TODO", ignoreCase = true) }
                }
                SettingsSectionCard(
                    icon = Icons.AutoMirrored.Filled.FactCheck,
                    title = stringResource(R.string.settings_launch_readiness_title),
                    subtitle = stringResource(R.string.settings_launch_readiness_subtitle)
                ) {
                    ReadinessStatusRow(
                        label = "Cloud backend (Firebase)",
                        detail = if (firebaseConfigured) "Connected" else "Offline Guest Mode (add google-services.json)",
                        isReady = firebaseConfigured
                    )
                    ReadinessStatusRow(
                        label = "App Check protection",
                        detail = if (BuildConfig.DEBUG) "Debug token build (debugImplementation)" else "Release reCAPTCHA provider",
                        isReady = !BuildConfig.DEBUG
                    )
                    ReadinessStatusRow(
                        label = "Operator legal fields",
                        detail = if (pendingLegalTodos == 0) "All operator fields filled" else "$pendingLegalTodos [TODO] operator field(s) remaining",
                        isReady = pendingLegalTodos == 0
                    )
                    ReadinessStatusRow(
                        label = "Core UI languages",
                        detail = "English, Deutsch, Français, Español, हिन्दी",
                        isReady = true
                    )
                    ReadinessStatusRow(
                        label = "Guided CameraX capture",
                        detail = "Available with Photo Picker fallback",
                        isReady = true
                    )
                    if (pendingLegalTodos > 0) {
                        SettingsLinkRow(
                            icon = Icons.Filled.Gavel,
                            title = "Review Legal Launch Checklist",
                            subtitle = "See remaining fields before Play Store release",
                            onClick = { onOpenEuCompliance(EuPolicySection.LAUNCH_CHECKLIST) },
                            testTag = "settings_readiness_checklist_link"
                        )
                    }
                }
            }

            // 4b. Launch Readiness Diagnostics (real live checks)
            item(key = "settings_launch_readiness") {
                val firebaseConfigured = remember(context) {
                    runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
                }
                val pendingLegalTodos = remember {
                    listOf(
                        EuComplianceContent.OPERATOR_LEGAL_NAME,
                        EuComplianceContent.OPERATOR_ADDRESS,
                        EuComplianceContent.OPERATOR_REGISTRATION,
                        EuComplianceContent.OPERATOR_VAT_ID,
                        EuComplianceContent.OPERATOR_SUPPORT_EMAIL,
                        EuComplianceContent.OPERATOR_DPO_EMAIL,
                        EuComplianceContent.OPERATOR_DSA_EMAIL,
                        EuComplianceContent.OPERATOR_SUPERVISORY_AUTHORITY,
                        EuComplianceContent.OPERATOR_DSC_AUTHORITY,
                        EuComplianceContent.OPERATOR_DISPUTE_BODY,
                        EuComplianceContent.LEMON_SQUEEZY_STORE_URL,
                        RegionalComplianceRegistry.SAFETY_EMAIL,
                        RegionalComplianceRegistry.DMCA_AGENT_EMAIL,
                        RegionalComplianceRegistry.GRIEVANCE_OFFICER
                    ).count { it.contains("[TODO", ignoreCase = true) }
                }
                SettingsSectionCard(
                    icon = Icons.AutoMirrored.Filled.FactCheck,
                    title = stringResource(R.string.settings_launch_readiness_title),
                    subtitle = stringResource(R.string.settings_launch_readiness_subtitle)
                ) {
                    ReadinessStatusRow(
                        label = "Cloud backend (Firebase)",
                        detail = if (firebaseConfigured) "Connected" else "Offline Guest Mode (add google-services.json)",
                        isReady = firebaseConfigured
                    )
                    ReadinessStatusRow(
                        label = "App Check protection",
                        detail = if (BuildConfig.DEBUG) "Debug token build (debugImplementation)" else "Release reCAPTCHA provider",
                        isReady = !BuildConfig.DEBUG
                    )
                    ReadinessStatusRow(
                        label = "Operator legal fields",
                        detail = if (pendingLegalTodos == 0) "All operator fields filled" else "$pendingLegalTodos [TODO] operator field(s) remaining",
                        isReady = pendingLegalTodos == 0
                    )
                    ReadinessStatusRow(
                        label = "Core UI languages",
                        detail = "English, Deutsch, Français, Español, हिन्दी",
                        isReady = true
                    )
                    ReadinessStatusRow(
                        label = "Guided CameraX capture",
                        detail = "Available with Photo Picker fallback",
                        isReady = true
                    )
                    if (pendingLegalTodos > 0) {
                        SettingsLinkRow(
                            icon = Icons.Filled.Gavel,
                            title = "Review Legal Launch Checklist",
                            subtitle = "See remaining fields before Play Store release",
                            onClick = { onOpenEuCompliance(EuPolicySection.LAUNCH_CHECKLIST) },
                            testTag = "settings_readiness_checklist_link"
                        )
                    }
                }
            }

            // 5. Storage & Account
            item(key = "settings_storage_account") {
                SettingsSectionCard(
                    icon = Icons.Filled.Storage,
                    title = "Storage & Account",
                    subtitle = "Image cache & account sync controls"
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Cached Images",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Using ${TradePostImageLoader.formatByteSize(cacheSizeBytes)} on device",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("settings_cache_size_label")
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                if (isClearingCache) return@OutlinedButton
                                haptics.tick()
                                scope.launch {
                                    isClearingCache = true
                                    val freed = TradePostImageLoader.clearCaches(context)
                                    cacheSizeBytes = TradePostImageLoader.estimateCacheSizeBytes(context)
                                    isClearingCache = false
                                    onShowMessage("Cleared ${TradePostImageLoader.formatByteSize(freed)} of cached images.")
                                }
                            },
                            enabled = !isClearingCache,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("settings_clear_cache_button")
                        ) {
                            Text(if (isClearingCache) "Clearing..." else "Clear Cache")
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (isCloudSignedIn) Icons.Filled.CloudDone else Icons.Filled.CloudQueue,
                                contentDescription = null,
                                tint = if (isCloudSignedIn) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = if (isCloudSignedIn) "Cloud Sync Active" else "Local Guest Mode",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = if (isCloudSignedIn) "Synced with Google account" else "Optional Google Sign-In for cloud sync",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        TextButton(
                            onClick = {
                                haptics.tick()
                                if (isCloudSignedIn) onSignOutClick() else onSignInWithGoogleClick()
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(if (isCloudSignedIn) "Sign Out" else "Sign In")
                        }
                    }

                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        enabled = !isBusy,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_delete_account_button")
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isCloudSignedIn) "Delete Account & Data" else "Clear Local Profile & Ads")
                    }
                }
            }
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy & AI Notice") },
            text = {
                Text(
                    "Public listings round GPS coordinates to ~1.1 km for safety. Photos are compressed locally to WebP with EXIF/GPS stripped before saving. AI tools only process content you explicitly submit.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Got it") }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(if (isCloudSignedIn) "Delete account & data?" else "Clear local profile & ads?") },
            text = {
                Text(
                    if (isCloudSignedIn) {
                        "This permanently removes your listings, profile, and saved preferences from cloud sync."
                    } else {
                        "This clears all local guest listings, messages, and saved settings from this device."
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccountConfirmed()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(if (isCloudSignedIn) "Delete" else "Clear")
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(vertical = 2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SettingsLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp)
        )
    }
}

@Composable
private fun HourStepperChip(
    label: String,
    hour: Int,
    onStep: (Int) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            IconButton(onClick = { onStep(-1) }) {
                Icon(Icons.Filled.Remove, contentDescription = "Decrease $label hour", modifier = Modifier.size(16.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    String.format(Locale.US, "%02d", hour.coerceIn(0, 23)),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = { onStep(1) }) {
                Icon(Icons.Filled.Add, contentDescription = "Increase $label hour", modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun ReadinessStatusRow(
    label: String,
    detail: String,
    isReady: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = if (isReady) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
            contentDescription = if (isReady) "Ready" else "Action needed",
            tint = if (isReady) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ReadinessStatusRow(
    label: String,
    detail: String,
    isReady: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = if (isReady) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
            contentDescription = if (isReady) "Ready" else "Action needed",
            tint = if (isReady) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.automirrored.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.SellerProfile
import com.example.ui.theme.CrestGoldFoil
import com.example.ui.theme.CrestIndigoEnd
import com.example.ui.theme.CrestIndigoStart
import com.example.ui.theme.CrestIvyEnd
import com.example.ui.theme.CrestIvyStart
import com.example.ui.theme.CrestMutedText
import com.example.ui.theme.CrestOxbloodEnd
import com.example.ui.theme.CrestOxbloodStart
import com.example.ui.theme.CrestParchmentText
import com.example.ui.theme.tabularNums
import com.example.util.QrCodeImage
import java.util.Locale

enum class CampusCrestTheme(
    val label: String,
    val start: Color,
    val end: Color
) {
    INDIGO("Classic Indigo", CrestIndigoStart, CrestIndigoEnd),
    IVY("Ivy Emerald", CrestIvyStart, CrestIvyEnd),
    OXBLOOD("Oxblood Crest", CrestOxbloodStart, CrestOxbloodEnd)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StudentCampusPassSheet(
    profile: SellerProfile?,
    currentCampusFilter: String?,
    availableCampuses: List<Pair<String, Int>>,
    isCloudSignedIn: Boolean,
    onSelectCampus: (String?) -> Unit,
    onOpenVerification: () -> Unit,
    onPostCampusListing: () -> Unit,
    onOpenStudentDeals: () -> Unit,
    onOpenSwapFilter: () -> Unit,
    onDismiss: () -> Unit,
    onSearchCourseCode: ((String) -> Unit)? = null,
    onOpenNearbyMap: (() -> Unit)? = null,
    onOpenWantedFilter: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberAppHaptics()
    var selectedCrest by rememberSaveable { mutableStateOf(CampusCrestTheme.INDIGO) }
    var campusInput by rememberSaveable(currentCampusFilter) {
        mutableStateOf(currentCampusFilter.orEmpty())
    }
    var courseCodeInput by rememberSaveable { mutableStateOf("") }

    val isVerifiedStudent = profile?.verified == true &&
        profile.verificationMethod.contains("Student", ignoreCase = true)
    val isVerifiedMember = profile?.verified == true
    val displayName = profile?.displayName?.takeIf { it.isNotBlank() } ?: "Campus Member"
    val activeCampusLabel = campusInput.trim().ifBlank {
        currentCampusFilter?.takeIf { it.isNotBlank() } ?: "Select Your University"
    }
    val locationLabel = listOfNotNull(
        profile?.city?.takeIf { it.isNotBlank() },
        profile?.countryName?.takeIf { it.isNotBlank() }
    ).joinToString(", ").ifBlank { "Global Campus Network" }
    val memberCode = remember(profile?.userId, activeCampusLabel) {
        val raw = (profile?.userId?.ifBlank { "guest" } ?: "guest").take(6).uppercase(Locale.US)
        val tag = activeCampusLabel.filter { it.isLetterOrDigit() }.take(3).uppercase(Locale.US).ifBlank { "UNI" }
        "LT-$tag-$raw"
    }
    val qrPayload = remember(memberCode, activeCampusLabel) {
        val slug = activeCampusLabel.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "-").trim('-').ifBlank { "global" }
        "localtrust://campus/$slug/$memberCode"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("student_campus_pass_sheet")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
        ) {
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
                        imageVector = Icons.Filled.School,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "Campus Marketplace Pass",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Classic student identity card for trusted campus trades",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_student_pass_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Campus Pass")
                }
            }

            // Classic Heirloom University Membership Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 8.dp,
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, CrestGoldFoil.copy(alpha = 0.85f), RoundedCornerShape(22.dp))
                    .testTag("campus_pass_card")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(selectedCrest.start, selectedCrest.end)
                            )
                        )
                        .padding(18.dp)
                ) {
                    // Header crest bar
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(CrestGoldFoil.copy(alpha = 0.16f))
                                    .border(1.dp, CrestGoldFoil, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.School,
                                    contentDescription = "University crest",
                                    tint = CrestGoldFoil,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "LOCALTRUST COLLEGIATE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrestGoldFoil,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = activeCampusLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CrestParchmentText,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            color = CrestGoldFoil.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, CrestGoldFoil.copy(alpha = 0.7f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isVerifiedStudent || isVerifiedMember) Icons.Filled.VerifiedUser else Icons.Filled.Shield,
                                    contentDescription = null,
                                    tint = CrestGoldFoil,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = when {
                                        isVerifiedStudent -> "Verified Student"
                                        isVerifiedMember -> "Verified"
                                        else -> "Member"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrestParchmentText,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = CrestGoldFoil.copy(alpha = 0.35f), thickness = 1.dp)

                    // Member identity + QR
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleLarge,
                                color = CrestParchmentText,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = locationLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = CrestMutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = memberCode,
                                    style = MaterialTheme.typography.labelMedium.tabularNums(),
                                    color = CrestGoldFoil,
                                    fontWeight = FontWeight.Bold
                                )
                                if ((profile?.reviewCount ?: 0) > 0) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Star,
                                            contentDescription = null,
                                            tint = CrestGoldFoil,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.1f", profile?.ratingAverage ?: 0.0),
                                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                                            color = CrestParchmentText,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                            Text(
                                text = when {
                                    isVerifiedStudent -> "Student email reviewed by moderator"
                                    isVerifiedMember -> "Account verified · add .edu check for Campus Badge"
                                    isCloudSignedIn -> "Verify university email to unlock Campus Trust Badge"
                                    else -> "Guest preview · sign in to request student verification"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = CrestMutedText,
                                maxLines = 2
                            )
                        }
                        QrCodeImage(
                            content = qrPayload,
                            description = "LocalTrust Campus Pass QR code for $displayName",
                            modifier = Modifier.size(82.dp)
                        )
                    }

                    // Honest non-official notice inside bottom rim
                    Text(
                        text = "Community marketplace pass only — not an official university or government ID.",
                        style = MaterialTheme.typography.labelSmall,
                        color = CrestMutedText.copy(alpha = 0.9f),
                        maxLines = 2
                    )
                }
            }

            // Classic Crest Palette Picker
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Card Finish",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CampusCrestTheme.entries.forEach { crest ->
                        val selected = selectedCrest == crest
                        Surface(
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    haptics.tick()
                                    selectedCrest = crest
                                }
                                .testTag("crest_theme_${crest.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(crest.start)
                                        .border(1.dp, CrestGoldFoil, CircleShape)
                                )
                                Text(
                                    text = crest.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // University / Campus Selector across any school
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Filter Listings by Campus",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = campusInput,
                        onValueChange = { campusInput = it.take(48) },
                        label = { Text("University or college") },
                        placeholder = { Text("e.g. Oxford, MIT, NUS, Toronto") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("campus_pass_input")
                    )
                    Button(
                        onClick = {
                            haptics.tick()
                            val clean = campusInput.trim().takeIf { it.isNotBlank() }
                            onSelectCampus(clean)
                            onDismiss()
                        },
                        modifier = Modifier.testTag("campus_pass_apply_button")
                    ) {
                        Text("Apply")
                    }
                }
                if (availableCampuses.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        availableCampuses.take(6).forEach { (campus, count) ->
                            val isSelected = campus.equals(currentCampusFilter, ignoreCase = true)
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    haptics.tick()
                                    campusInput = if (isSelected) "" else campus
                                    onSelectCampus(if (isSelected) null else campus)
                                    onDismiss()
                                },
                                label = { Text("$campus · $count", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Tip: Type your university name above to tag or explore dorm & textbook listings near campus.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Student Hub Quick Actions
            Text(
                text = "Student Shortcuts",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                StudentShortcutTile(
                    icon = Icons.Filled.LocalOffer,
                    title = "Free & ≤ 20",
                    subtitle = "Budget dorm deals",
                    onClick = {
                        haptics.tick()
                        onOpenStudentDeals()
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("campus_shortcut_budget")
                )
                StudentShortcutTile(
                    icon = Icons.Filled.SwapHoriz,
                    title = "Swap & Trade",
                    subtitle = "Books & gear",
                    onClick = {
                        haptics.tick()
                        onOpenSwapFilter()
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("campus_shortcut_swap")
                )
            }

            if (onOpenWantedFilter != null) {
                StudentShortcutTile(
                    icon = Icons.AutoMirrored.Filled.PlaylistAddCheck,
                    title = stringResource(R.string.campus_shortcut_wanted),
                    subtitle = stringResource(R.string.campus_shortcut_wanted_sub),
                    onClick = {
                        haptics.tick()
                        onOpenWantedFilter()
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("campus_shortcut_wanted")
                )
            }

            if (onOpenWantedFilter != null) {
                StudentShortcutTile(
                    icon = Icons.AutoMirrored.Filled.PlaylistAddCheck,
                    title = stringResource(R.string.campus_shortcut_wanted),
                    subtitle = stringResource(R.string.campus_shortcut_wanted_sub),
                    onClick = {
                        haptics.tick()
                        onOpenWantedFilter()
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("campus_shortcut_wanted")
                )
            }

            if (onSearchCourseCode != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = courseCodeInput,
                        onValueChange = { courseCodeInput = it.take(24) },
                        label = { Text("Find textbook by course code") },
                        placeholder = { Text("e.g. CS 101, ECON 202") },
                        leadingIcon = {
                            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("campus_course_code_input")
                    )
                    Button(
                        enabled = courseCodeInput.isNotBlank(),
                        onClick = {
                            haptics.tick()
                            onSearchCourseCode(courseCodeInput.trim())
                            onDismiss()
                        },
                        modifier = Modifier.testTag("campus_course_code_search_button")
                    ) {
                        Text("Find")
                    }
                }
            }

            if (onOpenNearbyMap != null) {
                OutlinedButton(
                    onClick = {
                        haptics.tick()
                        onDismiss()
                        onOpenNearbyMap()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("campus_open_map_button")
                ) {
                    Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Explore Safe-Meetup Zones on Map")
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = {
                        haptics.tick()
                        onOpenVerification()
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("campus_verify_button")
                ) {
                    Icon(
                        imageVector = if (isVerifiedStudent) Icons.Filled.CheckCircle else Icons.Filled.Groups,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isVerifiedStudent) "View Studio" else "Verify .edu")
                }
                OutlinedButton(
                    onClick = {
                        haptics.tick()
                        onPostCampusListing()
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("campus_post_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddCircleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Post Item")
                }
            }

            if (!currentCampusFilter.isNullOrBlank()) {
                TextButton(
                    onClick = {
                        haptics.tick()
                        onSelectCampus(null)
                        onDismiss()
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Clear campus filter")
                }
            }
        }
    }
}

@Composable
private fun StudentShortcutTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

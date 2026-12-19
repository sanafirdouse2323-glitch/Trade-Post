package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.EuConsentPrefs
import com.example.model.ComplianceJurisdiction
import com.example.model.EuComplianceContent
import com.example.model.EuPolicySection
import com.example.model.RegionalComplianceRegistry

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EuComplianceScreen(
    initialSection: EuPolicySection = EuPolicySection.OVERVIEW,
    activeCountryCode: String = "DE",
    consentPrefs: EuConsentPrefs = EuConsentPrefs(),
    onBack: () -> Unit,
    onSelectComplianceCountry: (String) -> Unit = {},
    onUpdateConsent: (
        analyticsEnabled: Boolean,
        personalizedRecommendationsEnabled: Boolean,
        marketingCookiesEnabled: Boolean,
        doNotSellOrShareOptOut: Boolean
    ) -> Unit = { _, _, _, _ -> },
    onAcknowledgePolicies: (jurisdictionName: String) -> Unit = {},
    onExportMyData: () -> Unit = {},
    onOpenStudioAccountControls: () -> Unit = {}
) {
    var activeSection by rememberSaveable(initialSection) { mutableStateOf(initialSection) }
    var selectedJurisdiction by rememberSaveable(activeCountryCode, consentPrefs.selectedComplianceCountry) {
        mutableStateOf(
            ComplianceJurisdiction.fromCountryCode(
                consentPrefs.selectedComplianceCountry.ifBlank { activeCountryCode }
            )
        )
    }

    val bundle = remember(selectedJurisdiction) {
        RegionalComplianceRegistry.bundleFor(selectedJurisdiction)
    }
    val effectiveCountryForHint = remember(selectedJurisdiction, activeCountryCode, consentPrefs.selectedComplianceCountry) {
        val candidate = consentPrefs.selectedComplianceCountry.ifBlank { activeCountryCode }
        if (ComplianceJurisdiction.fromCountryCode(candidate) == selectedJurisdiction) candidate
        else ComplianceJurisdiction.defaultCountryCodeFor(selectedJurisdiction)
    }
    val countryHighlight = remember(effectiveCountryForHint) {
        ComplianceJurisdiction.countrySpecificHighlight(effectiveCountryForHint)
    }

    BackHandler {
        if (activeSection != EuPolicySection.OVERVIEW && initialSection == EuPolicySection.OVERVIEW) {
            activeSection = EuPolicySection.OVERVIEW
        } else {
            onBack()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "${selectedJurisdiction.flagEmoji} ${activeSection.title}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${selectedJurisdiction.displayName} · v${EuComplianceContent.POLICY_VERSION}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (activeSection != EuPolicySection.OVERVIEW && initialSection == EuPolicySection.OVERVIEW) {
                                activeSection = EuPolicySection.OVERVIEW
                            } else {
                                onBack()
                            }
                        },
                        modifier = Modifier.testTag("eu_compliance_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Country / Jurisdiction Switcher
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("compliance_jurisdiction_chips")
            ) {
                items(ComplianceJurisdiction.entries, key = { it.name }) { jur ->
                    FilterChip(
                        selected = selectedJurisdiction == jur,
                        onClick = {
                            selectedJurisdiction = jur
                            onSelectComplianceCountry(
                                ComplianceJurisdiction.defaultCountryCodeFor(jur)
                            )
                        },
                        label = { Text("${jur.flagEmoji} ${jur.shortLabel}") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("jurisdiction_chip_${jur.name.lowercase()}")
                    )
                }
            }

            // Section Navigation Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("eu_compliance_section_chips")
            ) {
                items(EuPolicySection.entries, key = { it.name }) { section ->
                    FilterChip(
                        selected = activeSection == section,
                        onClick = { activeSection = section },
                        label = { Text(section.shortLabel) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("eu_section_chip_${section.name.lowercase()}")
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("eu_compliance_content_list")
            ) {
                item(key = "section_header") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Public,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = selectedJurisdiction.primaryLaws,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = activeSection.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        if (!countryHighlight.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = countryHighlight,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f),
                                    RoundedCornerShape(14.dp)
                                )
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = bundle.disclaimerBanner,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                when (activeSection) {
                    EuPolicySection.OVERVIEW -> {
                        val overviewSections = EuPolicySection.entries.filter { it != EuPolicySection.OVERVIEW }
                        items(overviewSections, key = { "overview_${it.name}" }) { section ->
                            Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                                OverviewNavigationCard(
                                    section = section,
                                    subtitle = when (section) {
                                        EuPolicySection.COOKIES -> selectedJurisdiction.cookieLawLabel
                                        EuPolicySection.DSA_CENTER -> "${selectedJurisdiction.safetyLawLabel} · Notice-and-Action, ads & ranking"
                                        EuPolicySection.PAYMENTS_LEMON_SQUEEZY -> "Lemon Squeezy MoR · ${selectedJurisdiction.taxLabel}"
                                        else -> section.subtitle
                                    },
                                    icon = sectionIconFor(section),
                                    onClick = { activeSection = section }
                                )
                            }
                        }
                    }

                    EuPolicySection.IMPRINT -> {
                        items(bundle.imprintClauses, key = { "imprint_${it.heading}" }) { clause ->
                            Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                                EuPolicyClauseCard(clause.heading, clause.body, clause.highlights, clause.reference)
                            }
                        }
                    }

                    EuPolicySection.PRIVACY_GDPR -> {
                        items(bundle.privacyClauses, key = { "privacy_${it.heading}" }) { clause ->
                            Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                                EuPolicyClauseCard(clause.heading, clause.body, clause.highlights, clause.reference)
                            }
                        }
                    }

                    EuPolicySection.COOKIES -> {
                        items(bundle.cookieClauses, key = { "cookies_${it.heading}" }) { clause ->
                            Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                                EuPolicyClauseCard(clause.heading, clause.body, clause.highlights, clause.reference)
                            }
                        }
                    }

                    EuPolicySection.TERMS_RULES -> {
                        items(bundle.termsClauses, key = { "terms_${it.heading}" }) { clause ->
                            Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                                EuPolicyClauseCard(clause.heading, clause.body, clause.highlights, clause.reference)
                            }
                        }
                    }

                    EuPolicySection.DSA_CENTER -> {
                        items(bundle.safetyClauses, key = { "safety_${it.heading}" }) { clause ->
                            Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                                EuPolicyClauseCard(clause.heading, clause.body, clause.highlights, clause.reference)
                            }
                        }
                    }

                    EuPolicySection.CONSUMER_DAC7_GPSR -> {
                        items(bundle.consumerTaxClauses, key = { "consumer_${it.heading}" }) { clause ->
                            Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                                EuPolicyClauseCard(clause.heading, clause.body, clause.highlights, clause.reference)
                            }
                        }
                    }

                    EuPolicySection.PAYMENTS_LEMON_SQUEEZY -> {
                        item(key = "lemon_squeezy_body") {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
                            ) {
                                RegionalLemonSqueezySection(
                                    jurisdiction = selectedJurisdiction,
                                    clauses = bundle.billingClauses
                                )
                            }
                        }
                    }

                    EuPolicySection.CONSENT_DATA -> {
                        item(key = "consent_prefs_card") {
                            Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                                EuConsentPreferencesCard(
                                    jurisdiction = selectedJurisdiction,
                                    consentPrefs = consentPrefs,
                                    onUpdateConsent = onUpdateConsent,
                                    onAcknowledgePolicies = {
                                        onAcknowledgePolicies(selectedJurisdiction.name)
                                    }
                                )
                            }
                        }
                        item(key = "gdpr_data_rights_card") {
                            Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                                EuGdprDataRightsCard(
                                    onExportMyData = onExportMyData,
                                    onOpenStudioAccountControls = onOpenStudioAccountControls
                                )
                            }
                        }
                    }

                    EuPolicySection.LAUNCH_CHECKLIST -> {
                        item(key = "launch_checklist_body") {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
                            ) {
                                RegionalLaunchChecklistSection(
                                    jurisdiction = selectedJurisdiction,
                                    items = bundle.checklist
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewNavigationCard(
    section: EuPolicySection,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            .testTag("eu_overview_card_${section.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(10.dp).size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = section.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Open ${section.title}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun sectionIconFor(section: EuPolicySection): ImageVector = when (section) {
    EuPolicySection.OVERVIEW -> Icons.Filled.Gavel
    EuPolicySection.IMPRINT -> Icons.Filled.Description
    EuPolicySection.PRIVACY_GDPR -> Icons.Filled.PrivacyTip
    EuPolicySection.COOKIES -> Icons.Filled.Cookie
    EuPolicySection.TERMS_RULES -> Icons.Filled.Gavel
    EuPolicySection.DSA_CENTER -> Icons.Filled.VerifiedUser
    EuPolicySection.CONSUMER_DAC7_GPSR -> Icons.Filled.Balance
    EuPolicySection.PAYMENTS_LEMON_SQUEEZY -> Icons.Filled.Payment
    EuPolicySection.CONSENT_DATA -> Icons.Filled.Security
    EuPolicySection.LAUNCH_CHECKLIST -> Icons.Filled.Checklist
}

package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.EuConsentPrefs
import com.example.model.ComplianceJurisdiction
import com.example.model.EuChecklistItem
import com.example.model.EuComplianceContent
import com.example.model.EuPolicyClause
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun EuPolicyClauseCard(
    heading: String,
    body: String,
    highlights: List<String> = emptyList(),
    reference: String = ""
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = heading,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (reference.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = reference,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            highlights.forEach { bullet ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = bullet,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
internal fun RegionalLemonSqueezySection(
    jurisdiction: ComplianceJurisdiction,
    clauses: List<EuPolicyClause>
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .testTag("eu_lemon_squeezy_status_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Payment,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Lemon Squeezy · ${jurisdiction.displayName}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Text(
                text = "Digital fees only (Seller Pro plans, boosts, ad invoices). Tax handled via Merchant of Record: ${jurisdiction.taxLabel}. No real card charges occur in this build.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Filled.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "Physical P2P rule (${jurisdiction.p2pPaymentLawLabel}): Never route physical item sales through Lemon Squeezy or hold user funds in your own bank account. Keep pickup payments direct or integrate a licensed marketplace PSP.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }

    clauses.forEach { clause ->
        EuPolicyClauseCard(
            heading = clause.heading,
            body = clause.body,
            highlights = clause.highlights,
            reference = clause.reference
        )
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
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
                    imageVector = Icons.Filled.Key,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = "Server-Side Setup Requirements",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "Keep all billing credentials on your backend (Cloud Functions / server). Never hardcode or ship secret keys inside the Android APK.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            EuComplianceContent.lemonSqueezySecrets.forEachIndexed { index, item ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = item.keyName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = item.location,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = item.purpose,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
internal fun EuConsentPreferencesCard(
    jurisdiction: ComplianceJurisdiction,
    consentPrefs: EuConsentPrefs,
    onUpdateConsent: (
        analyticsEnabled: Boolean,
        personalizedRecommendationsEnabled: Boolean,
        marketingCookiesEnabled: Boolean,
        doNotSellOrShareOptOut: Boolean
    ) -> Unit,
    onAcknowledgePolicies: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = "Cookies, Storage & Privacy Controls",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${jurisdiction.flagEmoji} ${jurisdiction.displayName} · ${jurisdiction.cookieConsentMode.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Text(
                text = "Governing rule: ${jurisdiction.cookieLawLabel}. Choices are persisted on this device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            ConsentToggleRow(
                title = "Strictly Necessary Storage",
                description = "Required for sign-in, saved drafts, fraud protection, and core app stability.",
                checked = true,
                enabled = false,
                testTag = "eu_consent_necessary_switch",
                onCheckedChange = {}
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ConsentToggleRow(
                title = "Personalized Ranking Signals",
                description = "Allows Discover \"All\" feed to use your saved preferences. Turn off to browse strictly non-personalized feeds (Recent/Nearby).",
                checked = consentPrefs.personalizedRecommendationsEnabled,
                enabled = true,
                testTag = "eu_consent_ranking_switch",
                onCheckedChange = { checked ->
                    onUpdateConsent(
                        consentPrefs.analyticsEnabled,
                        checked,
                        consentPrefs.marketingCookiesEnabled,
                        consentPrefs.doNotSellOrShareOptOut
                    )
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ConsentToggleRow(
                title = "Optional Diagnostics & Analytics",
                description = "Off by default. Enables future privacy-friendly reliability telemetry only with your consent.",
                checked = consentPrefs.analyticsEnabled,
                enabled = true,
                testTag = "eu_consent_analytics_switch",
                onCheckedChange = { checked ->
                    onUpdateConsent(
                        checked,
                        consentPrefs.personalizedRecommendationsEnabled,
                        consentPrefs.marketingCookiesEnabled,
                        consentPrefs.doNotSellOrShareOptOut
                    )
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ConsentToggleRow(
                title = "Optional Marketing & Ad Measurement",
                description = "Off by default. Prevents promotional attribution or cross-context marketing tracking unless enabled.",
                checked = consentPrefs.marketingCookiesEnabled,
                enabled = true,
                testTag = "eu_consent_marketing_switch",
                onCheckedChange = { checked ->
                    onUpdateConsent(
                        consentPrefs.analyticsEnabled,
                        consentPrefs.personalizedRecommendationsEnabled,
                        checked,
                        consentPrefs.doNotSellOrShareOptOut
                    )
                }
            )

            if (jurisdiction.hasDoNotSellOptOut) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        ConsentToggleRow(
                            title = "Do Not Sell or Share My Personal Info",
                            description = "US CCPA/CPRA & state opt-out toggle. Turn ON to block any cross-context behavioral ad sharing.",
                            checked = consentPrefs.doNotSellOrShareOptOut,
                            enabled = true,
                            testTag = "us_do_not_sell_switch",
                            onCheckedChange = { checked ->
                                onUpdateConsent(
                                    consentPrefs.analyticsEnabled,
                                    consentPrefs.personalizedRecommendationsEnabled,
                                    if (checked) false else consentPrefs.marketingCookiesEnabled,
                                    checked
                                )
                            }
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            val ackLabel = if (consentPrefs.isCurrentPolicyAcknowledged) {
                val formatted = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
                    .format(Date(consentPrefs.acknowledgedAtMillis))
                val jurLabel = consentPrefs.acknowledgedJurisdiction.ifBlank { jurisdiction.shortLabel }
                "Acknowledged ${EuComplianceContent.POLICY_VERSION} ($jurLabel) on $formatted"
            } else {
                "Policy version ${EuComplianceContent.POLICY_VERSION} not yet acknowledged on this device."
            }
            Text(
                text = ackLabel,
                style = MaterialTheme.typography.labelSmall,
                color = if (consentPrefs.isCurrentPolicyAcknowledged) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )

            Button(
                onClick = onAcknowledgePolicies,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("eu_acknowledge_policies_button")
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (consentPrefs.isCurrentPolicyAcknowledged) {
                        "Re-confirm ${jurisdiction.shortLabel} Policies"
                    } else {
                        "Acknowledge ${jurisdiction.shortLabel} Policies"
                    }
                )
            }
        }
    }
}

@Composable
internal fun EuGdprDataRightsCard(
    onExportMyData: () -> Unit,
    onOpenStudioAccountControls: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Your Data Export & Deletion Rights",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Download a portable JSON copy of your profile, active listings, saved bookmarks, active region, and cookie/opt-out preferences, or permanently delete your account in Seller Studio.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onExportMyData,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("eu_export_data_button")
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Export My Data (JSON)")
            }
            OutlinedButton(
                onClick = onOpenStudioAccountControls,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("eu_open_studio_controls_button")
            ) {
                Icon(Icons.Filled.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Open Seller Studio · Delete Account")
            }
        }
    }
}

@Composable
private fun ConsentToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    enabled: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
internal fun RegionalLaunchChecklistSection(
    jurisdiction: ComplianceJurisdiction,
    items: List<EuChecklistItem>
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "${jurisdiction.flagEmoji} ${jurisdiction.displayName} Checklist (${items.size} items)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                text = "Complete these items with qualified local legal/tax counsel before opening LocalTrust in ${jurisdiction.displayName}.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }

    items.forEachIndexed { index, item ->
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "${index + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = item.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Owner: ${item.owner}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

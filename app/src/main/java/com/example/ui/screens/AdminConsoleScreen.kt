package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.AdvertisingCampaign
import com.example.model.EscrowOrder
import com.example.model.EscrowStatus
import com.example.model.ListingStatus
import com.example.model.SafetyReport
import com.example.model.VerificationRequest
import com.example.ui.state.UiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminConsoleScreen(
    isAdmin: Boolean,
    isBusy: Boolean,
    activeCurrency: String,
    initialTab: AdminConsoleTab = AdminConsoleTab.REPORTS,
    moderationReportsState: UiState<List<SafetyReport>>,
    moderationVerificationRequestsState: UiState<List<VerificationRequest>>,
    moderationDisputedOrdersState: UiState<List<EscrowOrder>>,
    adminAdvertisingCampaignsState: UiState<List<AdvertisingCampaign>>,
    onBack: () -> Unit,
    onInspectListing: (String) -> Unit,
    onReviewSafetyReport: (String, String, String) -> Unit,
    onModerateReportedListing: (String, ListingStatus, String, String) -> Unit,
    onReviewVerificationRequest: (VerificationRequest, Boolean, String) -> Unit,
    onResolveDisputedOrder: (EscrowOrder, EscrowStatus, String) -> Unit,
    onQuoteAdvertisingCampaign: (String, Double, String, String) -> Unit,
    onVerifyAdvertisingCampaignPayment: (String) -> Unit,
    onPublishAdvertisingCampaign: (String) -> Unit,
    onPauseAdvertisingCampaign: (String) -> Unit,
    onRejectAdvertisingCampaign: (String, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by rememberSaveable { mutableStateOf(initialTab) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var reportStatusFilter by rememberSaveable { mutableStateOf(AdminReportStatusFilter.PENDING) }
    var reportTargetFilter by rememberSaveable { mutableStateOf(AdminReportTargetFilter.ALL) }
    var verificationFilter by rememberSaveable { mutableStateOf(AdminVerificationStatusFilter.PENDING) }
    var disputeFilter by rememberSaveable { mutableStateOf(AdminDisputeStatusFilter.DISPUTED) }
    var adFilter by rememberSaveable { mutableStateOf(AdminAdFilter.NEEDS_QUOTE) }
    var dialogState by remember { mutableStateOf<AdminActionDialogState?>(null) }

    val allReports = (moderationReportsState as? UiState.Success)?.data.orEmpty()
    val allVerifications = (moderationVerificationRequestsState as? UiState.Success)?.data.orEmpty()
    val allDisputes = (moderationDisputedOrdersState as? UiState.Success)?.data.orEmpty()
    val allAds = (adminAdvertisingCampaignsState as? UiState.Success)?.data.orEmpty()
    val kpis = remember(allReports, allVerifications, allDisputes, allAds) {
        computeAdminKpiSummary(allReports, allVerifications, allDisputes, allAds)
    }

    val filteredReports = remember(allReports, reportStatusFilter, reportTargetFilter, searchQuery) {
        filterAdminReports(allReports, reportStatusFilter, reportTargetFilter, searchQuery)
    }
    val filteredVerifications = remember(allVerifications, verificationFilter, searchQuery) {
        filterAdminVerifications(allVerifications, verificationFilter, searchQuery)
    }
    val filteredDisputes = remember(allDisputes, disputeFilter, searchQuery) {
        filterAdminDisputes(allDisputes, disputeFilter, searchQuery)
    }
    val filteredAds = remember(allAds, adFilter, searchQuery) {
        filterAdminCampaigns(allAds, adFilter, searchQuery)
    }

    fun showFeedback(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text("Admin Console", fontWeight = FontWeight.Bold)
                        if (isAdmin && kpis.totalPending > 0) {
                            AdminStatusPill(
                                label = "${kpis.totalPending} pending",
                                highlightError = true
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_console_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        if (!isAdmin) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                        .testTag("admin_console_locked_card")
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(36.dp)
                        )
                        Text("Admin Access Required", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "This console is reserved for verified LocalTrust moderators.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(onClick = onBack) { Text("Return to Studio") }
                    }
                }
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // KPI summary strip
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().testTag("admin_kpi_strip")
            ) {
                item {
                    AdminKpiTile("Pending Reports", kpis.pendingReports, kpis.pendingReports > 0) {
                        activeTab = AdminConsoleTab.REPORTS
                        reportStatusFilter = AdminReportStatusFilter.PENDING
                    }
                }
                item {
                    AdminKpiTile("Verifications", kpis.pendingVerifications, kpis.pendingVerifications > 0) {
                        activeTab = AdminConsoleTab.VERIFICATIONS
                        verificationFilter = AdminVerificationStatusFilter.PENDING
                    }
                }
                item {
                    AdminKpiTile("Disputes", kpis.openDisputes, kpis.openDisputes > 0) {
                        activeTab = AdminConsoleTab.DISPUTES
                        disputeFilter = AdminDisputeStatusFilter.DISPUTED
                    }
                }
                item {
                    AdminKpiTile("Ad Requests", kpis.adRequests, kpis.adRequests > 0) {
                        activeTab = AdminConsoleTab.ADS
                        adFilter = AdminAdFilter.NEEDS_QUOTE
                    }
                }
                item {
                    AdminKpiTile("Live Ads", kpis.liveAds, false) {
                        activeTab = AdminConsoleTab.ADS
                        adFilter = AdminAdFilter.LIVE
                    }
                }
            }

            // Tab bar
            PrimaryScrollableTabRow(
                selectedTabIndex = activeTab.ordinal,
                edgePadding = 12.dp,
                modifier = Modifier.testTag("admin_console_tabs")
            ) {
                AdminConsoleTab.entries.forEach { tab ->
                    val count = when (tab) {
                        AdminConsoleTab.REPORTS -> kpis.pendingReports
                        AdminConsoleTab.VERIFICATIONS -> kpis.pendingVerifications
                        AdminConsoleTab.DISPUTES -> kpis.openDisputes
                        AdminConsoleTab.ADS -> kpis.adRequests
                    }
                    Tab(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        text = {
                            Text(
                                text = if (count > 0) "${tab.label} ($count)" else tab.label,
                                fontWeight = if (activeTab == tab) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}")
                    )
                }
            }

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search ${activeTab.label.lowercase()}…") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("admin_search_input")
            )

            // Context filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (activeTab) {
                    AdminConsoleTab.REPORTS -> {
                        AdminReportStatusFilter.entries.forEach { f ->
                            FilterChip(
                                selected = reportStatusFilter == f,
                                onClick = { reportStatusFilter = f },
                                label = { Text(f.label) }
                            )
                        }
                        AdminReportTargetFilter.entries.forEach { tf ->
                            FilterChip(
                                selected = reportTargetFilter == tf,
                                onClick = { reportTargetFilter = tf },
                                label = { Text(tf.label) }
                            )
                        }
                    }
                    AdminConsoleTab.VERIFICATIONS -> {
                        AdminVerificationStatusFilter.entries.forEach { f ->
                            FilterChip(
                                selected = verificationFilter == f,
                                onClick = { verificationFilter = f },
                                label = { Text(f.label) }
                            )
                        }
                    }
                    AdminConsoleTab.DISPUTES -> {
                        AdminDisputeStatusFilter.entries.forEach { f ->
                            FilterChip(
                                selected = disputeFilter == f,
                                onClick = { disputeFilter = f },
                                label = { Text(f.label) }
                            )
                        }
                    }
                    AdminConsoleTab.ADS -> {
                        AdminAdFilter.entries.forEach { f ->
                            FilterChip(
                                selected = adFilter == f,
                                onClick = { adFilter = f },
                                label = { Text(f.label) }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            val activeStateError = when (activeTab) {
                AdminConsoleTab.REPORTS -> (moderationReportsState as? UiState.Error)?.message
                AdminConsoleTab.VERIFICATIONS -> (moderationVerificationRequestsState as? UiState.Error)?.message
                AdminConsoleTab.DISPUTES -> (moderationDisputedOrdersState as? UiState.Error)?.message
                AdminConsoleTab.ADS -> (adminAdvertisingCampaignsState as? UiState.Error)?.message
            }
            val activeStateLoading = when (activeTab) {
                AdminConsoleTab.REPORTS -> moderationReportsState is UiState.Loading
                AdminConsoleTab.VERIFICATIONS -> moderationVerificationRequestsState is UiState.Loading
                AdminConsoleTab.DISPUTES -> moderationDisputedOrdersState is UiState.Loading
                AdminConsoleTab.ADS -> adminAdvertisingCampaignsState is UiState.Loading
            }

            when {
                activeStateLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                activeStateError != null -> {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(activeStateError, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (activeTab) {
                            AdminConsoleTab.REPORTS -> {
                                if (filteredReports.isEmpty()) {
                                    item {
                                        AdminEmptyQueueCard(
                                            message = if (searchQuery.isNotBlank()) "No reports match \"$searchQuery\"."
                                            else "Queue is zero — nice work.",
                                            onShowAll = {
                                                searchQuery = ""
                                                reportStatusFilter = AdminReportStatusFilter.ALL
                                                reportTargetFilter = AdminReportTargetFilter.ALL
                                            },
                                            showAllVisible = reportStatusFilter != AdminReportStatusFilter.ALL || searchQuery.isNotBlank()
                                        )
                                    }
                                } else {
                                    items(filteredReports, key = { it.id.ifBlank { it.hashCode().toString() } }) { report ->
                                        AdminReportCard(
                                            report = report,
                                            isBusy = isBusy,
                                            onInspectListing = onInspectListing,
                                            onRequestAction = { dialogState = it }
                                        )
                                    }
                                }
                            }
                            AdminConsoleTab.VERIFICATIONS -> {
                                if (filteredVerifications.isEmpty()) {
                                    item {
                                        AdminEmptyQueueCard(
                                            message = if (searchQuery.isNotBlank()) "No verification requests match \"$searchQuery\"."
                                            else "Queue is zero — nice work.",
                                            onShowAll = {
                                                searchQuery = ""
                                                verificationFilter = AdminVerificationStatusFilter.ALL
                                            },
                                            showAllVisible = verificationFilter != AdminVerificationStatusFilter.ALL || searchQuery.isNotBlank()
                                        )
                                    }
                                } else {
                                    items(filteredVerifications, key = { it.id.ifBlank { it.hashCode().toString() } }) { req ->
                                        AdminVerificationCard(
                                            request = req,
                                            isBusy = isBusy,
                                            onRequestDecision = { dialogState = it }
                                        )
                                    }
                                }
                            }
                            AdminConsoleTab.DISPUTES -> {
                                if (filteredDisputes.isEmpty()) {
                                    item {
                                        AdminEmptyQueueCard(
                                            message = if (searchQuery.isNotBlank()) "No disputes match \"$searchQuery\"."
                                            else "Queue is zero — nice work.",
                                            onShowAll = {
                                                searchQuery = ""
                                                disputeFilter = AdminDisputeStatusFilter.ALL
                                            },
                                            showAllVisible = disputeFilter != AdminDisputeStatusFilter.ALL || searchQuery.isNotBlank()
                                        )
                                    }
                                } else {
                                    items(filteredDisputes, key = { it.id.ifBlank { it.hashCode().toString() } }) { order ->
                                        AdminDisputeCard(
                                            order = order,
                                            isBusy = isBusy,
                                            onInspectListing = onInspectListing,
                                            onRequestResolution = { dialogState = it }
                                        )
                                    }
                                }
                            }
                            AdminConsoleTab.ADS -> {
                                item {
                                    Text(
                                        text = "Confirm payments only after verifying actual funds in your approved payment channel. Previews load https:// links only.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (filteredAds.isEmpty()) {
                                    item {
                                        AdminEmptyQueueCard(
                                            message = if (searchQuery.isNotBlank()) "No ad campaigns match \"$searchQuery\"."
                                            else "Queue is zero — nice work.",
                                            onShowAll = {
                                                searchQuery = ""
                                                adFilter = AdminAdFilter.ALL
                                            },
                                            showAllVisible = adFilter != AdminAdFilter.ALL || searchQuery.isNotBlank()
                                        )
                                    }
                                } else {
                                    items(filteredAds, key = { it.id.ifBlank { it.hashCode().toString() } }) { campaign ->
                                        AdminCampaignCard(
                                            campaign = campaign,
                                            activeCurrency = activeCurrency,
                                            isBusy = isBusy,
                                            onOpenUrl = { url ->
                                                if (isSafeHttpsUrl(url)) {
                                                    runCatching {
                                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                                    }.onFailure { showFeedback("Unable to open browser link.") }
                                                }
                                            },
                                            onQuote = { id, amt, cur, note ->
                                                onQuoteAdvertisingCampaign(id, amt, cur, note)
                                                showFeedback("Quote submitted ($amt $cur).")
                                            },
                                            onVerifyPayment = { id ->
                                                onVerifyAdvertisingCampaignPayment(id)
                                                showFeedback("Payment marked verified.")
                                            },
                                            onPublish = { id ->
                                                onPublishAdvertisingCampaign(id)
                                                showFeedback("Campaign published live.")
                                            },
                                            onRequestPause = { dialogState = AdminActionDialogState.AdPause(it) },
                                            onRequestReject = { dialogState = AdminActionDialogState.AdReject(it) }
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

    dialogState?.let { current ->
        AdminActionConfirmDialog(
            state = current,
            onDismiss = { dialogState = null },
            onConfirmReport = { report, listingStatus, nextStatus, note ->
                dialogState = null
                if (listingStatus != null && report.targetId.isNotBlank()) {
                    onModerateReportedListing(report.targetId, listingStatus, report.id, note)
                    showFeedback("Listing set to ${listingStatus.label}.")
                } else {
                    onReviewSafetyReport(report.id, nextStatus, note)
                    showFeedback("Report marked $nextStatus.")
                }
            },
            onConfirmVerification = { req, approve, note ->
                dialogState = null
                onReviewVerificationRequest(req, approve, note)
                showFeedback(if (approve) "Verification approved." else "Verification rejected.")
            },
            onConfirmDispute = { order, nextStatus, note ->
                dialogState = null
                onResolveDisputedOrder(order, nextStatus, note)
                showFeedback("Dispute resolved as ${nextStatus.label}.")
            },
            onConfirmPauseAd = { campaign ->
                dialogState = null
                onPauseAdvertisingCampaign(campaign.id)
                showFeedback("Campaign paused.")
            },
            onConfirmRejectAd = { campaign, note ->
                dialogState = null
                onRejectAdvertisingCampaign(campaign.id, note)
                showFeedback("Campaign rejected.")
            }
        )
    }
}

@Composable
private fun AdminKpiTile(
    label: String,
    count: Int,
    urgent: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (urgent) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .width(126.dp)
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = if (urgent) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (urgent) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AdminEmptyQueueCard(
    message: String,
    showAllVisible: Boolean,
    onShowAll: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            if (showAllVisible) {
                TextButton(onClick = onShowAll) { Text("View History / All Items") }
            }
        }
    }
}

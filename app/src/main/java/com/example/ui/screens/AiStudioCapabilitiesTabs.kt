package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.ManageSearch
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.DeepResearchFocus
import com.example.ai.DeepResearchReport
import com.example.ai.GroundedAnswer
import com.example.ai.MediaPickerUtils
import com.example.ai.SearchAgentMode
import com.example.ai.SearchAgentTurn
import com.example.ai.SortScoreDecisionResult
import com.example.ai.SortScoreMode
import com.example.location.MapsLauncher
import com.example.ui.state.AiTaskState
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AiDeepResearchTab(
    deepResearchState: AiTaskState<DeepResearchReport>,
    deepResearchProgress: String,
    onRunDeepResearch: (question: String, focus: DeepResearchFocus) -> Unit,
    onClearDeepResearch: () -> Unit
) {
    val context = LocalContext.current
    var question by remember { mutableStateOf("") }
    var selectedFocus by remember { mutableStateOf(DeepResearchFocus.GENERAL) }
    val isLoading = deepResearchState is AiTaskState.Loading

    val sampleTopics = listOf(
        "Compare refurbished OLED TVs vs Mini-LED resale reliability in 2025-2026",
        "Consumer protection rules & safe-meetup best practices for peer-to-peer bike sales",
        "What factors drive battery health & depreciation in used electric scooters?"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                .testTag("ai_deep_research_card")
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ManageSearch, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Autonomous Deep Research", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    text = "Breaks complex questions into targeted web investigations, gathers grounded Search evidence across sources, and compiles a structured, cited report.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text("Research Focus", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DeepResearchFocus.entries.forEach { focus ->
                        FilterChip(
                            selected = selectedFocus == focus,
                            onClick = { selectedFocus = focus },
                            label = { Text(focus.label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("deep_research_focus_${focus.name.lowercase()}")
                        )
                    }
                }

                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = { Text("Complex research question") },
                    placeholder = { Text("Ask a multi-part question to investigate across the web...") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_deep_research_input")
                )

                if (deepResearchState is AiTaskState.Idle) {
                    Text("Try a sample investigation", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    sampleTopics.forEach { sample ->
                        SuggestionChip(
                            onClick = { question = sample },
                            label = { Text(sample, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onRunDeepResearch(question, selectedFocus) },
                        enabled = !isLoading,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_deep_research_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(if (isLoading) "Investigating..." else "Run Deep Research")
                    }
                    if (deepResearchState is AiTaskState.Success || deepResearchState is AiTaskState.Error) {
                        OutlinedButton(onClick = onClearDeepResearch) {
                            Text("Reset")
                        }
                    }
                }

                if (isLoading) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text(
                                text = deepResearchProgress.ifBlank { "Investigating web sources..." },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                if (deepResearchState is AiTaskState.Error) {
                    Text(
                        text = deepResearchState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        if (deepResearchState is AiTaskState.Success) {
            val report = deepResearchState.data
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    .testTag("ai_deep_research_report")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Cited Research Report",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "${report.sources.size} sources",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = "${report.focusArea} · ${report.topic}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Executive Summary",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = report.executiveSummary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    if (report.investigatedSubQuestions.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Angles Investigated",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            report.investigatedSubQuestions.forEachIndexed { idx, subQ ->
                                Text(
                                    text = "${idx + 1}. $subQ",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    report.sections.forEach { section ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = section.heading,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (section.summary.isNotBlank()) {
                                    Text(
                                        text = section.summary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = section.details,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (section.confidenceNote.isNotBlank()) {
                                    Text(
                                        text = "Evidence note: ${section.confidenceNote}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    if (report.keyTakeaways.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Key Takeaways", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            report.keyTakeaways.forEach { takeaway ->
                                Text("• $takeaway", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    if (report.limitations.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Caveats: ${report.limitations}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (report.sources.isNotEmpty()) {
                        HorizontalDivider()
                        Text("Cited Web Sources", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            report.sources.forEach { src ->
                                OutlinedButton(onClick = { MapsLauncher.openUrl(context, src.uri) }) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(src.title, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    if (report.followUpQuestions.isNotEmpty()) {
                        Text("Follow-up Research", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            report.followUpQuestions.forEach { nextQ ->
                                SuggestionChip(
                                    onClick = {
                                        question = nextQ
                                        onRunDeepResearch(nextQ, selectedFocus)
                                    },
                                    label = { Text(nextQ, style = MaterialTheme.typography.labelSmall) }
                                )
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
internal fun AiSearchAgentTab(
    messages: List<SearchAgentTurn>,
    searchAgentState: AiTaskState<GroundedAnswer>,
    onSendQuery: (query: String, mode: SearchAgentMode) -> Unit,
    onClearConversation: () -> Unit
) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf(SearchAgentMode.CURRENT_EVENTS) }
    val isBusy = searchAgentState is AiTaskState.Loading || searchAgentState is AiTaskState.Streaming

    val quickPrompts = listOf(
        "What are the latest headlines on EU right-to-repair electronics rules?",
        "Fact-check: Are lithium e-bike batteries banned on commuter trains?",
        "Recent camera & laptop resale market trends this month"
    )

    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Public, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text("Live Google Search Agent", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    if (messages.isNotEmpty()) {
                        TextButton(onClick = onClearConversation) { Text("Clear") }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SearchAgentMode.entries.forEach { mode ->
                        FilterChip(
                            selected = selectedMode == mode,
                            onClick = { selectedMode = mode },
                            leadingIcon = {
                                Icon(
                                    if (mode == SearchAgentMode.FACT_CHECK) Icons.AutoMirrored.Filled.FactCheck else Icons.Filled.Public,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("search_agent_mode_${mode.name.lowercase()}")
                        )
                    }
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (messages.isEmpty() && !isBusy) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                            .testTag("ai_search_agent_empty_card")
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Discuss Current Events, News & Fact-Check", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Connected directly to real-time Google Search results for multi-turn Q&A, news summaries, and claim verification with clickable source links.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            quickPrompts.forEachIndexed { idx, prompt ->
                                SuggestionChip(
                                    onClick = {
                                        val mode = if (idx == 1) SearchAgentMode.FACT_CHECK else SearchAgentMode.RECENT_NEWS
                                        selectedMode = mode
                                        onSendQuery(prompt, mode)
                                    },
                                    label = { Text(prompt, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { turn ->
                Row(
                    horizontalArrangement = if (turn.isUser) Arrangement.End else Arrangement.Start,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = if (turn.isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .widthIn(max = 330.dp)
                            .then(
                                if (!turn.isUser) Modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                                else Modifier
                            )
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!turn.isUser) {
                                Text(
                                    text = "${turn.mode.label} · Google Search Grounded",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = turn.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (turn.isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                            if (!turn.isUser && turn.sources.isNotEmpty()) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    turn.sources.forEach { src ->
                                        OutlinedButton(onClick = { MapsLauncher.openUrl(context, src.uri) }) {
                                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(src.title, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (searchAgentState is AiTaskState.Loading || searchAgentState is AiTaskState.Streaming) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.widthIn(max = 330.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text(
                                text = (searchAgentState as? AiTaskState.Streaming)?.partialText ?: "Searching Google...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            if (searchAgentState is AiTaskState.Error) {
                item {
                    Text(
                        text = searchAgentState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(12.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = {
                        Text(
                            when (selectedMode) {
                                SearchAgentMode.CURRENT_EVENTS -> "Ask about current events..."
                                SearchAgentMode.RECENT_NEWS -> "Ask for recent news & updates..."
                                SearchAgentMode.FACT_CHECK -> "Enter a claim to fact-check..."
                            }
                        )
                    },
                    maxLines = 3,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_search_agent_input")
                )
                IconButton(
                    onClick = {
                        val query = input.trim()
                        if (query.isNotEmpty() && !isBusy) {
                            input = ""
                            onSendQuery(query, selectedMode)
                        }
                    },
                    enabled = input.isNotBlank() && !isBusy,
                    modifier = Modifier.testTag("ai_search_agent_send")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Search with Google")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AiSortScoreDecideTab(
    sortScoreDecideState: AiTaskState<SortScoreDecisionResult>,
    onRunSortScoreDecide: (
        mode: SortScoreMode,
        inputText: String,
        rulesOrCategories: String,
        photoBitmap: Bitmap?
    ) -> Unit,
    onClearResult: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedMode by remember { mutableStateOf(SortScoreMode.CHECK_RULES) }
    var inputText by remember { mutableStateOf("") }
    var criteriaText by remember { mutableStateOf("") }
    var pickedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pickerError by remember { mutableStateOf<String?>(null) }
    val isLoading = sortScoreDecideState is AiTaskState.Loading

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                MediaPickerUtils.loadScaledBitmap(context, uri)
                    .onSuccess { bmp ->
                        pickedBitmap = bmp
                        pickerError = null
                    }.onFailure { err ->
                        pickerError = err.localizedMessage
                    }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                .testTag("ai_sort_score_card")
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Assessment, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Sort, Score & Decide", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    text = "Automatically check rules, sort items into categories, or grade submissions with confidence scores across text and photos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SortScoreMode.entries.forEach { mode ->
                        FilterChip(
                            selected = selectedMode == mode,
                            onClick = { selectedMode = mode },
                            leadingIcon = {
                                Icon(
                                    when (mode) {
                                        SortScoreMode.CHECK_RULES -> Icons.AutoMirrored.Filled.Rule
                                        SortScoreMode.SORT_CATEGORIES -> Icons.Filled.Category
                                        SortScoreMode.GRADE_SUBMISSION -> Icons.Filled.AutoAwesome
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("sort_score_mode_${mode.name.lowercase()}")
                        )
                    }
                }

                // Quick fill template per mode
                SuggestionChip(
                    onClick = {
                        when (selectedMode) {
                            SortScoreMode.CHECK_RULES -> {
                                criteriaText = "1. Genuine item photo or clear model details\n2. Safe public pickup only (no wire/gift cards)\n3. Clear asking price included"
                                inputText = "Selling Sony WH-1000XM4 headphones, gently used with carrying case. $185 firm. Cash or instant transfer upon inspection at Central Library lobby."
                            }
                            SortScoreMode.SORT_CATEGORIES -> {
                                criteriaText = "Electronics, Home & Furniture, Vehicles & Mobility, Services, Needs Verification"
                                inputText = "1) Dyson V11 cordless vacuum\n2) Oak 4-seater dining table\n3) Same-day plumbing leak repair\n4) Brompton 6-speed folding bike"
                            }
                            SortScoreMode.GRADE_SUBMISSION -> {
                                criteriaText = "Clarity (30%), Spec completeness (35%), Trust & meetup safety (35%)"
                                inputText = "2022 MacBook Air M2 16GB/512GB Silver, battery cycle count 48, includes MagSafe charger & original box. Asking $760, happy to verify serial number at Midtown Station safe zone."
                            }
                        }
                    },
                    label = { Text("Load ${selectedMode.label} example", style = MaterialTheme.typography.labelSmall) }
                )

                OutlinedTextField(
                    value = criteriaText,
                    onValueChange = { criteriaText = it },
                    label = { Text(selectedMode.criteriaLabel) },
                    placeholder = { Text(selectedMode.criteriaPlaceholder) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_sort_score_criteria_input")
                )

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    label = { Text("Text or item(s) to evaluate") },
                    placeholder = { Text(selectedMode.inputPlaceholder) },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_sort_score_text_input")
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.testTag("ai_sort_score_pick_photo_button")
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (pickedBitmap != null) "Change Photo" else "Attach Photo")
                    }
                    if (pickedBitmap != null) {
                        IconButton(
                            onClick = { pickedBitmap = null },
                            modifier = Modifier.testTag("ai_sort_score_clear_photo_button")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Remove attached photo")
                        }
                    }
                }

                pickedBitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Attached photo for evaluation",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }

                pickerError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            onRunSortScoreDecide(selectedMode, inputText, criteriaText, pickedBitmap)
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_sort_score_run_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(if (isLoading) "Evaluating..." else "Run ${selectedMode.label}")
                    }
                    if (sortScoreDecideState is AiTaskState.Success || sortScoreDecideState is AiTaskState.Error) {
                        OutlinedButton(onClick = onClearResult) {
                            Text("Clear")
                        }
                    }
                }

                if (sortScoreDecideState is AiTaskState.Error) {
                    Text(
                        text = sortScoreDecideState.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        if (sortScoreDecideState is AiTaskState.Success) {
            val res = sortScoreDecideState.data
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    .testTag("ai_sort_score_result_card")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = res.taskMode.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = res.overallDecision,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = res.primaryCategory,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Score", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${res.score}/100", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                LinearProgressIndicator(
                                    progress = { res.score / 100f },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Confidence", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${res.confidenceScore}%", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                LinearProgressIndicator(
                                    progress = { res.confidenceScore / 100f },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    Text(res.summary, style = MaterialTheme.typography.bodyMedium)

                    if (res.ruleChecks.isNotEmpty()) {
                        Text("Rule & Criteria Checks", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        res.ruleChecks.forEach { check ->
                            val (statusColor, statusIcon) = when (check.status) {
                                "PASS" -> MaterialTheme.colorScheme.secondary to Icons.Filled.CheckCircle
                                "FAIL" -> MaterialTheme.colorScheme.error to Icons.Filled.ErrorOutline
                                else -> MaterialTheme.colorScheme.tertiary to Icons.AutoMirrored.Filled.HelpOutline
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(statusIcon, contentDescription = check.status, tint = statusColor, modifier = Modifier.size(16.dp))
                                            Text(check.rule, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        }
                                        Text(
                                            text = "${check.status} · ${check.confidenceScore}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = statusColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (check.evidence.isNotBlank()) {
                                        Text(check.evidence, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }

                    if (res.sortedItems.isNotEmpty()) {
                        Text("Sorted & Scored Breakdown", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        res.sortedItems.forEach { item ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = item.itemLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${item.assignedCategory} (${item.score}/100 · ${item.confidenceScore}% conf.)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (item.rationale.isNotBlank()) {
                                        Text(item.rationale, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }

                    if (res.recommendations.isNotEmpty()) {
                        Text("Recommendations", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        res.recommendations.forEach { rec ->
                            Text("• $rec", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

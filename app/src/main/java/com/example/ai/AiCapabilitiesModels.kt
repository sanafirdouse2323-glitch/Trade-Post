package com.example.ai

import com.example.model.CarryabilityEstimator
import com.example.model.CarryabilityTier
import com.example.model.ConditionWordingAudit
import com.example.model.ListingCategory
import com.example.model.safeEnum
import java.util.Locale

enum class DeepResearchFocus(val label: String, val guidance: String) {
    GENERAL("General Web", "Balanced investigation across authoritative primary and reference web sources."),
    MARKET_CONSUMER("Market & Value", "Compare real-world pricing, reliability, alternatives, and buyer/seller considerations."),
    POLICY_SAFETY("Policy & Compliance", "Inspect regulations, official guidelines, safety advisories, and consumer protections."),
    CURRENT_TRENDS("News & Trends", "Prioritize recent developments, timelines, and verified reporting.")
}

enum class DeepResearchDepth(
    val label: String,
    val subtitle: String,
    val maxAngles: Int,
    val enableGapFillPass: Boolean
) {
    STANDARD(
        label = "Standard",
        subtitle = "2–3 angles · 1 search pass",
        maxAngles = 3,
        enableGapFillPass = false
    ),
    DEEP(
        label = "Deep (2-Pass)",
        subtitle = "Up to 5 angles + gap-fill pass",
        maxAngles = 5,
        enableGapFillPass = true
    )
}

data class DeepResearchPlan(
    val question: String,
    val researchObjective: String,
    val subQuestions: List<String>,
    val focus: DeepResearchFocus,
    val depth: DeepResearchDepth
)

data class DeepResearchProgress(
    val completedSteps: Int = 0,
    val totalSteps: Int = 1,
    val statusMessage: String = "",
    val stepLog: List<String> = emptyList()
) {
    val fraction: Float
        get() = if (totalSteps <= 0) 0f else (completedSteps.toFloat() / totalSteps.toFloat()).coerceIn(0f, 1f)
}

data class ResearchReportSection(
    val heading: String,
    val summary: String,
    val details: String,
    val confidenceNote: String
)

data class DeepResearchReport(
    val topic: String,
    val focusArea: String,
    val executiveSummary: String,
    val investigatedSubQuestions: List<String>,
    val sections: List<ResearchReportSection>,
    val keyTakeaways: List<String>,
    val limitations: String,
    val followUpQuestions: List<String>,
    val sources: List<GroundingSource>,
    val depthLabel: String = DeepResearchDepth.STANDARD.label,
    val passesExecuted: Int = 1
) {
    fun toShareableMarkdown(): String = buildString {
        appendLine("# Deep Research Report")
        appendLine("**Topic:** $topic")
        appendLine("**Focus:** $focusArea · **Mode:** $depthLabel ($passesExecuted-pass)")
        appendLine()
        appendLine("## Executive Summary")
        appendLine(executiveSummary)
        if (investigatedSubQuestions.isNotEmpty()) {
            appendLine()
            appendLine("## Angles Investigated")
            investigatedSubQuestions.forEachIndexed { idx, q ->
                appendLine("${idx + 1}. $q")
            }
        }
        sections.forEach { sec ->
            appendLine()
            appendLine("## ${sec.heading}")
            if (sec.summary.isNotBlank()) appendLine("**${sec.summary}**")
            if (sec.details.isNotBlank()) appendLine(sec.details)
            if (sec.confidenceNote.isNotBlank()) appendLine("*Evidence note:* ${sec.confidenceNote}")
        }
        if (keyTakeaways.isNotEmpty()) {
            appendLine()
            appendLine("## Key Takeaways")
            keyTakeaways.forEach { appendLine("- $it") }
        }
        if (limitations.isNotBlank()) {
            appendLine()
            appendLine("## Caveats & Limitations")
            appendLine(limitations)
        }
        val safeSources = sources.filter {
            val u = it.uri.trim().lowercase(Locale.ROOT)
            u.startsWith("https://") || u.startsWith("http://")
        }.distinctBy { it.uri }
        if (safeSources.isNotEmpty()) {
            appendLine()
            appendLine("## Cited Web Sources")
            safeSources.forEachIndexed { idx, src ->
                appendLine("${idx + 1}. [${src.title.ifBlank { src.uri }}](${src.uri})")
            }
        }
    }.trim()
}

enum class SearchAgentMode(val label: String, val promptHint: String) {
    CURRENT_EVENTS(
        "Current Events",
        "Answer using live Google Search data about recent or ongoing developments with clear dates and verified web citations."
    ),
    RECENT_NEWS(
        "Recent News",
        "Summarize the latest verified news coverage using Google Search, highlighting key timelines and multiple reputable outlets."
    ),
    FACT_CHECK(
        "Fact-Check",
        "Evaluate the claim against real-time Google Search evidence. State a clear verdict (Supported, Partially Supported, Misleading, False, or Unverified) followed by evidence and cited sources."
    )
}

data class SearchAgentTurn(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val mode: SearchAgentMode = SearchAgentMode.CURRENT_EVENTS,
    val sources: List<GroundingSource> = emptyList()
)

enum class SortScoreMode(
    val label: String,
    val criteriaLabel: String,
    val criteriaPlaceholder: String,
    val inputPlaceholder: String
) {
    CHECK_RULES(
        label = "Check Rules",
        criteriaLabel = "Rules / Policy checklist",
        criteriaPlaceholder = "e.g. No off-platform payment links, clear photo matches description, price included",
        inputPlaceholder = "Paste text, listing draft, or submission details (and/or attach a photo)..."
    ),
    SORT_CATEGORIES(
        label = "Sort Categories",
        criteriaLabel = "Target categories / buckets",
        criteriaPlaceholder = "e.g. Electronics, Furniture, Services, Needs Inspection, Urgent",
        inputPlaceholder = "Paste one or more items/lines to sort into categories (and/or attach a photo)..."
    ),
    GRADE_SUBMISSION(
        label = "Grade Submission",
        criteriaLabel = "Grading rubric / criteria",
        criteriaPlaceholder = "e.g. Accuracy 40%, Completeness 30%, Clarity & evidence 30%",
        inputPlaceholder = "Paste submission, pitch, or attach photo work to grade..."
    )
}

data class RuleCheckItem(
    val rule: String,
    val status: String,
    val confidenceScore: Int,
    val evidence: String
)

data class SortedItemDecision(
    val itemLabel: String,
    val assignedCategory: String,
    val score: Int,
    val confidenceScore: Int,
    val rationale: String
)

data class SortScoreDecisionResult(
    val taskMode: SortScoreMode,
    val overallDecision: String,
    val primaryCategory: String,
    val score: Int,
    val confidenceScore: Int,
    val summary: String,
    val ruleChecks: List<RuleCheckItem>,
    val sortedItems: List<SortedItemDecision>,
    val recommendations: List<String>
)

data class ItemValuationEstimate(
    val identifiedItem: String,
    val detectedCondition: String,
    val currencyCode: String,
    val currencySymbol: String,
    val quickSalePrice: Double,
    val fairMarketPrice: Double,
    val topConditionPrice: Double,
    val newRetailBenchmark: Double?,
    val confidenceScore: Int,
    val conditionImpact: String,
    val pricingFactors: List<String>,
    val marketSummary: String,
    val sources: List<GroundingSource> = emptyList()
)

data class SnapSplitDraftItem(
    val draftId: String,
    val photoIndices: List<Int>,
    val title: String,
    val description: String,
    val category: ListingCategory,
    val condition: String,
    val quickSalePrice: Double,
    val fairMarketPrice: Double,
    val topConditionPrice: Double,
    val currencyCode: String,
    val currencySymbol: String,
    val extractedSpecs: Map<String, String> = emptyMap(),
    val carryability: CarryabilityTier = CarryabilityTier.NONE,
    val estimatedDimensions: String = "",
    val tags: List<String> = emptyList()
)

data class SnapSplitBatchResult(
    val summary: String,
    val drafts: List<SnapSplitDraftItem>
)

enum class ListingDescriptionTone(val label: String, val guidance: String) {
    BALANCED("Balanced", "Clear, neighborly, and honest overview with key condition and pickup details."),
    NEIGHBORLY("Friendly", "Warm, conversational neighborhood tone emphasizing care and easy safe meetup."),
    SPEC_FOCUSED("Spec-Focused", "Crisp technical facts, exact model/measurements, accessories, and flaws first."),
    QUICK_SALE("Quick Sale", "Punchy, high-clarity pitch emphasizing value and fast local pickup availability.")
}

data class ListingDescriptionDraft(
    val headline: String,
    val description: String,
    val detectedCondition: String = "",
    val extractedSpecs: Map<String, String> = emptyMap(),
    val suggestedTags: List<String> = emptyList(),
    val sellingPoints: List<String> = emptyList(),
    val tone: ListingDescriptionTone = ListingDescriptionTone.BALANCED,
    val meetupTip: String = ""
)

internal object AiCapabilitiesJsonParser {

    fun stripMarkdownFences(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("```")) return trimmed
        val firstNewline = trimmed.indexOf('\n')
        val withoutStart = if (firstNewline >= 0) trimmed.substring(firstNewline + 1) else trimmed.removePrefix("```")
        val endIndex = withoutStart.lastIndexOf("```")
        return if (endIndex >= 0) withoutStart.substring(0, endIndex).trim() else withoutStart.trim()
    }

    fun parseSubQuestions(
        rawJson: String,
        fallbackQuestion: String,
        maxAngles: Int = 3
    ): List<String> {
        val cleaned = stripMarkdownFences(rawJson)
        val obj = runCatching { MiniJsonReader(cleaned).parseObject() }.getOrNull()
            ?: return listOf(fallbackQuestion)
        val arr = obj.array("subQuestions") ?: return listOf(fallbackQuestion)
        val limit = maxAngles.coerceIn(1, 6)
        val parsed = arr.mapNotNull { entry ->
            (entry as? String)?.trim()?.takeIf { it.isNotBlank() }
        }.distinct().take(limit)
        return parsed.ifEmpty { listOf(fallbackQuestion) }
    }

    fun parseResearchPlan(
        rawJson: String,
        question: String,
        focus: DeepResearchFocus,
        depth: DeepResearchDepth
    ): DeepResearchPlan {
        val cleaned = stripMarkdownFences(rawJson)
        val obj = runCatching { MiniJsonReader(cleaned).parseObject() }.getOrNull()
        val objective = obj?.string("researchObjective").orEmpty().trim()
            .ifBlank { "Investigate key facts, trade-offs, and verified sources for: $question" }
        val subQuestions = parseSubQuestions(rawJson, question, maxAngles = depth.maxAngles)
        return DeepResearchPlan(
            question = question,
            researchObjective = objective,
            subQuestions = subQuestions,
            focus = focus,
            depth = depth
        )
    }

    fun parseGapFollowUpQuestions(rawJson: String, maxQueries: Int = 2): List<String> {
        val cleaned = stripMarkdownFences(rawJson)
        val obj = runCatching { MiniJsonReader(cleaned).parseObject() }.getOrNull() ?: return emptyList()
        val arr = obj.array("followUpSearchQueries") ?: return emptyList()
        return arr.mapNotNull { entry ->
            (entry as? String)?.trim()?.takeIf { it.length >= 6 }
        }.distinct().take(maxQueries.coerceIn(1, 3))
    }

    fun parseDeepResearchReport(
        rawJson: String,
        topic: String,
        focusArea: String,
        investigatedSubQuestions: List<String>,
        sources: List<GroundingSource>,
        depthLabel: String = DeepResearchDepth.STANDARD.label,
        passesExecuted: Int = 1
    ): DeepResearchReport {
        val cleaned = stripMarkdownFences(rawJson)
        val obj = MiniJsonReader(cleaned).parseObject()

        val sections = obj.array("sections").orEmpty().mapIndexedNotNull { i, item ->
            val sec = item as? MiniJsonObject ?: return@mapIndexedNotNull null
            val heading = sec.string("heading")
            val summary = sec.string("summary")
            val details = sec.string("details")
            if (heading.isBlank() && summary.isBlank() && details.isBlank()) {
                null
            } else {
                ResearchReportSection(
                    heading = heading.ifBlank { "Finding ${i + 1}" },
                    summary = summary,
                    details = details.ifBlank { summary },
                    confidenceNote = sec.string("confidenceNote").ifBlank { "Grounded in web search results" }
                )
            }
        }

        val takeaways = obj.array("keyTakeaways").orEmpty().mapNotNull { item ->
            (item as? String)?.trim()?.takeIf { it.isNotBlank() }
        }

        val followUps = obj.array("followUpQuestions").orEmpty().mapNotNull { item ->
            (item as? String)?.trim()?.takeIf { it.isNotBlank() }
        }

        val execSummary = obj.string("executiveSummary")
        if (execSummary.isBlank() && sections.isEmpty()) {
            throw IllegalStateException("Deep research compiler returned an empty report.")
        }

        return DeepResearchReport(
            topic = topic,
            focusArea = focusArea,
            executiveSummary = execSummary.ifBlank { sections.firstOrNull()?.summary.orEmpty() },
            investigatedSubQuestions = investigatedSubQuestions,
            sections = sections,
            keyTakeaways = takeaways,
            limitations = obj.string("limitations")
                .ifBlank { "Findings reflect publicly indexed web sources retrieved at the time of research." },
            followUpQuestions = followUps,
            sources = sources.distinctBy { it.uri },
            depthLabel = depthLabel,
            passesExecuted = passesExecuted
        )
    }

    fun parseSortScoreDecision(
        rawJson: String,
        mode: SortScoreMode
    ): SortScoreDecisionResult {
        val cleaned = stripMarkdownFences(rawJson)
        val obj = MiniJsonReader(cleaned).parseObject()

        val rules = obj.array("ruleChecks").orEmpty().mapNotNull { entry ->
            val item = entry as? MiniJsonObject ?: return@mapNotNull null
            val ruleText = item.string("rule")
            if (ruleText.isBlank()) return@mapNotNull null
            val rawStatus = item.string("status").uppercase()
            val status = when (rawStatus) {
                "PASS", "FAIL", "UNCLEAR" -> rawStatus
                else -> "UNCLEAR"
            }
            RuleCheckItem(
                rule = ruleText,
                status = status,
                confidenceScore = item.int("confidenceScore", 75).coerceIn(0, 100),
                evidence = item.string("evidence")
            )
        }

        val sortedItems = obj.array("sortedItems").orEmpty().mapIndexedNotNull { i, entry ->
            val item = entry as? MiniJsonObject ?: return@mapIndexedNotNull null
            val label = item.string("itemLabel")
            val category = item.string("assignedCategory")
            if (label.isBlank() && category.isBlank()) return@mapIndexedNotNull null
            SortedItemDecision(
                itemLabel = label.ifBlank { "Item ${i + 1}" },
                assignedCategory = category.ifBlank { "Uncategorized" },
                score = item.int("score", 75).coerceIn(0, 100),
                confidenceScore = item.int("confidenceScore", 75).coerceIn(0, 100),
                rationale = item.string("rationale")
            )
        }

        val recommendations = obj.array("recommendations").orEmpty().mapNotNull { entry ->
            (entry as? String)?.trim()?.takeIf { it.isNotBlank() }
        }

        val decision = obj.string("overallDecision")
        val summary = obj.string("summary")
        if (decision.isBlank() && summary.isBlank()) {
            throw IllegalStateException("Evaluation returned an empty decision.")
        }

        return SortScoreDecisionResult(
            taskMode = mode,
            overallDecision = decision.ifBlank { "REVIEW" },
            primaryCategory = obj.string("primaryCategory").ifBlank { "General" },
            score = obj.int("score", 0).coerceIn(0, 100),
            confidenceScore = obj.int("confidenceScore", 0).coerceIn(0, 100),
            summary = summary.ifBlank { "Evaluation completed." },
            ruleChecks = rules,
            sortedItems = sortedItems,
            recommendations = recommendations
        )
    }

    fun parseItemValuationEstimate(
        rawJson: String,
        fallbackItemLabel: String,
        currencyCode: String,
        currencySymbol: String,
        sources: List<GroundingSource> = emptyList()
    ): ItemValuationEstimate {
        val cleaned = stripMarkdownFences(rawJson)
        val obj = MiniJsonReader(cleaned).parseObject()

        fun round2(value: Double): Double = kotlin.math.round(value.coerceAtLeast(0.0) * 100.0) / 100.0

        val rawFair = round2(obj.double("fairMarketPrice", 0.0))
        val rawQuick = round2(obj.double("quickSalePrice", rawFair * 0.85))
        val rawTop = round2(obj.double("topConditionPrice", rawFair * 1.15))

        val fair = if (rawFair > 0.0) rawFair else listOf(rawQuick, rawTop).filter { it > 0.0 }.average().takeIf { !it.isNaN() }?.let(::round2) ?: 0.0
        val quick = if (fair > 0.0) minOf(if (rawQuick > 0.0) rawQuick else round2(fair * 0.85), fair) else 0.0
        val top = if (fair > 0.0) maxOf(if (rawTop > 0.0) rawTop else round2(fair * 1.15), fair) else 0.0

        val retailRaw = obj.double("newRetailBenchmark", 0.0)
        val retail = retailRaw.takeIf { it > 0.0 }?.let(::round2)

        val factors = obj.array("pricingFactors").orEmpty().mapNotNull { entry ->
            (entry as? String)?.trim()?.takeIf { it.isNotBlank() }
        }.take(6)

        val identified = obj.string("identifiedItem").ifBlank { fallbackItemLabel.ifBlank { "Marketplace Item" } }
        val summary = obj.string("marketSummary")
        if (fair <= 0.0 && summary.isBlank()) {
            throw IllegalStateException("Item valuation returned empty pricing data.")
        }

        return ItemValuationEstimate(
            identifiedItem = identified,
            detectedCondition = obj.string("detectedCondition").ifBlank { "Good" },
            currencyCode = currencyCode,
            currencySymbol = currencySymbol,
            quickSalePrice = quick,
            fairMarketPrice = fair,
            topConditionPrice = top,
            newRetailBenchmark = retail,
            confidenceScore = obj.int("confidenceScore", 75).coerceIn(0, 100),
            conditionImpact = obj.string("conditionImpact")
                .ifBlank { "Pricing reflects visible cosmetic wear, accessories, and local resale demand." },
            pricingFactors = factors,
            marketSummary = summary.ifBlank { "Suggested local neighborhood price band in $currencyCode." },
            sources = sources.distinctBy { it.uri }
        )
    }

    fun normalizeSpecKey(rawKey: String): String {
        val cleaned = rawKey.trim()
            .replace(Regex("[^A-Za-z0-9_ ]"), " ")
            .trim()
        if (cleaned.isBlank()) return ""
        val parts = cleaned.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (parts.isEmpty()) return ""
        val camel = buildString {
            parts.forEachIndexed { idx, part ->
                val lower = part.lowercase(Locale.US)
                if (idx == 0) append(lower)
                else append(lower.replaceFirstChar { it.titlecase(Locale.US) })
            }
        }
        return camel.take(32)
    }

    fun parseExtractedSpecsList(rawList: List<Any?>?): Map<String, String> {
        if (rawList.isNullOrEmpty()) return emptyMap()
        val forbiddenKeys = setOf("cat_l1", "cat_l2", "cat_l3", "cat_l4", "condition", "visualAiCheck")
        val result = linkedMapOf<String, String>()
        for (entry in rawList) {
            val obj = entry as? MiniJsonObject ?: continue
            val key = normalizeSpecKey(obj.string("key"))
            val value = obj.string("value").trim().take(60)
            if (key.isNotBlank() && key !in forbiddenKeys && value.isNotBlank()) {
                result[key] = value
                if (result.size >= 5) break
            }
        }
        return result
    }

    fun parseExtractedSpecsFromJson(rawJson: String): Map<String, String> {
        val cleaned = stripMarkdownFences(rawJson)
        val obj = runCatching { MiniJsonReader(cleaned).parseObject() }.getOrNull() ?: return emptyMap()
        return parseExtractedSpecsList(obj.array("extractedSpecs"))
    }

    fun parseCarryability(raw: String): CarryabilityTier =
        safeEnum(raw.trim().uppercase(Locale.US), CarryabilityTier.NONE)

    fun parseSnapSplitResult(
        rawJson: String,
        totalPhotos: Int,
        currencyCode: String,
        currencySymbol: String
    ): SnapSplitBatchResult {
        val cleaned = stripMarkdownFences(rawJson)
        val obj = MiniJsonReader(cleaned).parseObject()
        val summary = obj.string("batchSummary")
            .ifBlank { "Grouped your photos into ready-to-publish marketplace drafts." }
        val maxIdx = (totalPhotos - 1).coerceAtLeast(0)
        fun round2(value: Double): Double = kotlin.math.round(value.coerceAtLeast(0.0) * 100.0) / 100.0

        val draftsRaw = obj.array("drafts").orEmpty()
        val drafts = draftsRaw.mapIndexedNotNull { idx, entry ->
            val item = entry as? MiniJsonObject ?: return@mapIndexedNotNull null
            val title = item.string("title").take(100)
            if (title.isBlank()) return@mapIndexedNotNull null
            val description = item.string("description")
                .ifBlank { "$title — local pickup available. Ask in chat for any additional measurements." }
                .take(1000)
            val category = safeEnum(item.string("category"), ListingCategory.PRODUCTS)
            val condition = ConditionWordingAudit.normalizeConditionLabel(item.string("condition"))
                .ifBlank { if (category == ListingCategory.SERVICES || category == ListingCategory.COMMUNITY) "" else "Good" }
            val rawIndices = item.array("photoIndices").orEmpty().mapNotNull { idxEntry ->
                when (idxEntry) {
                    is Number -> idxEntry.toInt()
                    is String -> idxEntry.toIntOrNull()
                    else -> null
                }?.takeIf { it in 0..maxIdx }
            }.distinct()
            val resolvedIndices = if (rawIndices.isNotEmpty()) {
                rawIndices
            } else {
                listOf(idx.coerceAtMost(maxIdx))
            }

            val rawFair = round2(item.double("fairMarketPrice", 0.0))
            val rawQuick = round2(item.double("quickSalePrice", rawFair * 0.85))
            val rawTop = round2(item.double("topConditionPrice", rawFair * 1.15))
            val fair = if (rawFair > 0.0) rawFair else listOf(rawQuick, rawTop).filter { it > 0.0 }.average().takeIf { !it.isNaN() }?.let(::round2) ?: 0.0
            val quick = if (fair > 0.0) minOf(if (rawQuick > 0.0) rawQuick else round2(fair * 0.85), fair) else 0.0
            val top = if (fair > 0.0) maxOf(if (rawTop > 0.0) rawTop else round2(fair * 1.15), fair) else 0.0

            val specs = parseExtractedSpecsList(item.array("extractedSpecs"))
            val parsedCarryability = parseCarryability(item.string("carryability"))
            val parsedDimensions = item.string("estimatedDimensions").take(60)
            val (fallbackCarryability, fallbackDims) = CarryabilityEstimator.estimate(
                category = category,
                title = title,
                description = description,
                dimensionsHint = parsedDimensions
            )
            val finalCarryability = if (parsedCarryability != CarryabilityTier.NONE) parsedCarryability else fallbackCarryability
            val finalDimensions = parsedDimensions.ifBlank { fallbackDims }
            val tags = item.array("tags").orEmpty().mapNotNull { t ->
                (t as? String)?.trim()?.lowercase(Locale.US)?.takeIf { it.isNotBlank() }?.take(30)
            }.distinct().take(5)

            SnapSplitDraftItem(
                draftId = "snap_${idx + 1}",
                photoIndices = resolvedIndices,
                title = title,
                description = description,
                category = category,
                condition = condition,
                quickSalePrice = quick,
                fairMarketPrice = fair,
                topConditionPrice = top,
                currencyCode = currencyCode,
                currencySymbol = currencySymbol,
                extractedSpecs = specs,
                carryability = finalCarryability,
                estimatedDimensions = finalDimensions,
                tags = tags
            )
        }
        if (drafts.isEmpty()) {
            throw IllegalStateException("Snap & Split did not find distinct items in the uploaded photos.")
        }
        return SnapSplitBatchResult(
            summary = summary,
            drafts = drafts
        )
    }

    fun parseListingDescriptionDraft(
        rawJson: String,
        fallbackTitle: String,
        tone: ListingDescriptionTone,
        supportsCondition: Boolean
    ): ListingDescriptionDraft {
        val cleaned = stripMarkdownFences(rawJson)
        val obj = MiniJsonReader(cleaned).parseObject()

        val headline = obj.string("headline")
            .ifBlank { fallbackTitle }
            .take(100)
        val description = obj.string("description")
            .take(1000)
        if (headline.isBlank() && description.isBlank()) {
            throw IllegalStateException("Description generator returned an empty draft.")
        }

        val detectedCondition = if (supportsCondition) {
            ConditionWordingAudit.normalizeConditionLabel(obj.string("detectedCondition"))
        } else {
            ""
        }
        val specs = parseExtractedSpecsList(obj.array("extractedSpecs"))
        val tags = obj.array("suggestedTags").orEmpty().mapNotNull { entry ->
            (entry as? String)?.trim()?.lowercase(Locale.US)?.takeIf { it.isNotBlank() }?.take(30)
        }.distinct().take(6)
        val points = obj.array("sellingPoints").orEmpty().mapNotNull { entry ->
            (entry as? String)?.trim()?.takeIf { it.isNotBlank() }?.take(120)
        }.distinct().take(4)

        return ListingDescriptionDraft(
            headline = headline.ifBlank { "Local Marketplace Listing" },
            description = description.ifBlank {
                "$headline — available for local pickup. Message in chat for inspection or meetup details."
            },
            detectedCondition = detectedCondition,
            extractedSpecs = specs,
            suggestedTags = tags,
            sellingPoints = points,
            tone = tone
        )
    }
}

private class MiniJsonObject(private val fields: Map<String, Any?>) {
    fun string(key: String): String = (fields[key] as? String)?.trim().orEmpty()
    fun int(key: String, defaultValue: Int): Int {
        val raw = fields[key] ?: return defaultValue
        return when (raw) {
            is Number -> {
                val d = raw.toDouble()
                if (d.isFinite() && d >= Int.MIN_VALUE && d <= Int.MAX_VALUE) d.toInt() else defaultValue
            }
            is String -> {
                val d = raw.toDoubleOrNull()
                if (d != null && d.isFinite() && d >= Int.MIN_VALUE && d <= Int.MAX_VALUE) d.toInt() else defaultValue
            }
            else -> defaultValue
        }
    }
    fun double(key: String, defaultValue: Double): Double {
        val raw = fields[key] ?: return defaultValue
        return when (raw) {
            is Number -> raw.toDouble().takeIf { it.isFinite() } ?: defaultValue
            is String -> raw.toDoubleOrNull()?.takeIf { it.isFinite() } ?: defaultValue
            else -> defaultValue
        }
    }
    fun array(key: String): List<Any?>? {
        @Suppress("UNCHECKED_CAST")
        return fields[key] as? List<Any?>
    }
}

/**
 * Lightweight RFC 8259 JSON parser in pure Kotlin so unit tests run identically
 * on unmocked JVM as well as on Android devices.
 */
private class MiniJsonReader(private val input: String) {
    private var index = 0

    fun parseObject(): MiniJsonObject {
        skipWhitespace()
        val value = readValue()
        return value as? MiniJsonObject
            ?: throw IllegalArgumentException("Expected JSON object.")
    }

    private fun readValue(): Any? {
        skipWhitespace()
        if (index >= input.length) throw IllegalArgumentException("Unexpected end of JSON input.")
        return when (val ch = input[index]) {
            '{' -> readObject()
            '[' -> readArray()
            '"' -> readString()
            't', 'f' -> readBoolean()
            'n' -> readNull()
            '-', in '0'..'9' -> readNumber()
            else -> throw IllegalArgumentException("Unexpected JSON token '$ch' at $index")
        }
    }

    private fun readObject(): MiniJsonObject {
        expect('{')
        val map = linkedMapOf<String, Any?>()
        skipWhitespace()
        if (peek() == '}') {
            index++
            return MiniJsonObject(map)
        }
        while (true) {
            skipWhitespace()
            val key = readString()
            skipWhitespace()
            expect(':')
            val value = readValue()
            map[key] = value
            skipWhitespace()
            when (peek()) {
                ',' -> index++
                '}' -> {
                    index++
                    return MiniJsonObject(map)
                }
                else -> throw IllegalArgumentException("Expected ',' or '}' at $index")
            }
        }
    }

    private fun readArray(): List<Any?> {
        expect('[')
        val list = mutableListOf<Any?>()
        skipWhitespace()
        if (peek() == ']') {
            index++
            return list
        }
        while (true) {
            list += readValue()
            skipWhitespace()
            when (peek()) {
                ',' -> index++
                ']' -> {
                    index++
                    return list
                }
                else -> throw IllegalArgumentException("Expected ',' or ']' at $index")
            }
        }
    }

    private fun readString(): String {
        expect('"')
        val sb = StringBuilder()
        while (index < input.length) {
            val ch = input[index++]
            when (ch) {
                '"' -> return sb.toString()
                '\\' -> {
                    if (index >= input.length) throw IllegalArgumentException("Unterminated escape in JSON string.")
                    when (val esc = input[index++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (index + 4 > input.length) throw IllegalArgumentException("Invalid unicode escape.")
                            val code = input.substring(index, index + 4).toInt(16)
                            sb.append(code.toChar())
                            index += 4
                        }
                        else -> sb.append(esc)
                    }
                }
                else -> sb.append(ch)
            }
        }
        throw IllegalArgumentException("Unterminated JSON string.")
    }

    private fun readBoolean(): Boolean {
        return if (input.startsWith("true", index)) {
            index += 4
            true
        } else if (input.startsWith("false", index)) {
            index += 5
            false
        } else {
            throw IllegalArgumentException("Invalid boolean at $index")
        }
    }

    private fun readNull(): Any? {
        if (input.startsWith("null", index)) {
            index += 4
            return null
        }
        throw IllegalArgumentException("Invalid null literal at $index")
    }

    private fun readNumber(): Number {
        val start = index
        if (input[index] == '-') index++
        while (index < input.length && input[index] in '0'..'9') index++
        var isFloat = false
        if (index < input.length && input[index] == '.') {
            isFloat = true
            index++
            while (index < input.length && input[index] in '0'..'9') index++
        }
        if (index < input.length && (input[index] == 'e' || input[index] == 'E')) {
            isFloat = true
            index++
            if (index < input.length && (input[index] == '+' || input[index] == '-')) index++
            while (index < input.length && input[index] in '0'..'9') index++
        }
        val numStr = input.substring(start, index)
        return if (isFloat) numStr.toDouble() else numStr.toLongOrNull() ?: numStr.toDouble()
    }

    private fun skipWhitespace() {
        while (index < input.length && input[index].isWhitespace()) index++
    }

    private fun peek(): Char = if (index < input.length) input[index] else '\u0000'

    private fun expect(expected: Char) {
        if (index >= input.length || input[index] != expected) {
            throw IllegalArgumentException("Expected '$expected' at $index")
        }
        index++
    }
}

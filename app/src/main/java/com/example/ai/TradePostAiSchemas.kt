package com.example.ai

import com.example.model.CarryabilityTier
import com.example.model.LISTING_CONDITION_OPTIONS
import com.example.model.ListingCategory
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig

/**
 * Pure declarative Gemini JSON response schemas and generation configurations
 * extracted from [TradePostAiService] to keep AI inference logic concise and readable.
 */
internal object TradePostAiSchemas {

    val listingAnalysisSchema = Schema.obj(
        properties = mapOf(
            "score" to Schema.integer(description = "Quality, completeness, and trust score from 0 to 100"),
            "verdict" to Schema.string(description = "Short decision label: Ready, Needs Polish, or Review Details"),
            "suggestedTitle" to Schema.string(description = "Clear marketplace headline (3-80 chars)"),
            "suggestedDescription" to Schema.string(description = "Helpful marketplace description"),
            "suggestedCategory" to Schema.enumeration(
                values = ListingCategory.entries.map { it.name },
                description = "Best matching LocalTrust category"
            ),
            "suggestedPrice" to Schema.double(description = "Seller's asking price echoed back if provided, otherwise 0.0"),
            "suggestedTags" to Schema.array(
                items = Schema.string(),
                description = "Up to 5 short lowercase search tags"
            ),
            "tips" to Schema.array(
                items = Schema.string(),
                description = "Up to 3 short actionable improvement tips"
            ),
            "detectedCondition" to Schema.enumeration(
                values = LISTING_CONDITION_OPTIONS,
                description = "Visually observed item condition from photo (New only if factory sealed or clearly unused with tags/wrap intact)"
            ),
            "looksBrandNew" to Schema.boolean(
                description = "True only if the photo clearly shows an unused, unopened, factory-sealed, or tag-intact brand new item; false if opened, used, worn, scratched, or unverified"
            ),
            "visualConditionEvidence" to Schema.string(
                description = "Concise 1-sentence visual evidence from the photo (seals, packaging, scratches, creases, or wear)"
            ),
            "extractedSpecs" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "key" to Schema.string(description = "Short normalized spec key such as storage, unlocked, brand, year, mileage, bedrooms, dimensions, material, size, color"),
                        "value" to Schema.string(description = "Concise extracted spec value such as 256GB, Yes, 2021, 42,000 km, 2 Bed, Solid Oak")
                    )
                ),
                description = "Up to 5 structured buyer-filterable specs extracted from the title, description, or photo"
            ),
            "carryability" to Schema.enumeration(
                values = CarryabilityTier.entries.map { it.name },
                description = "Transport/pickup requirement for physical goods: BACKPACK, CAR_TRUNK, SUV_OR_VAN, or NONE for services/housing/cars"
            ),
            "estimatedDimensions" to Schema.string(
                description = "Approximate physical dimensions (e.g. '140 × 80 × 75 cm') if relevant for transport, or empty string"
            )
        ),
        optionalProperties = listOf(
            "detectedCondition",
            "looksBrandNew",
            "visualConditionEvidence",
            "extractedSpecs",
            "carryability",
            "estimatedDimensions"
        )
    )

    fun listingAnalysisConfig(level: ThinkingLevel) = jsonConfig(listingAnalysisSchema, 4096, level)

    val visualConditionSchema = Schema.obj(
        properties = mapOf(
            "detectedCondition" to Schema.enumeration(
                values = LISTING_CONDITION_OPTIONS,
                description = "Visually accurate condition: New, Like New, Good, Fair, or For Parts"
            ),
            "looksBrandNew" to Schema.boolean(
                description = "True ONLY if photos visibly show brand-new, factory-sealed, unopened, or tag-intact condition with zero wear"
            ),
            "confidence" to Schema.enumeration(
                values = listOf("HIGH", "MEDIUM", "LOW"),
                description = "Confidence in the visual condition determination"
            ),
            "evidence" to Schema.string(
                description = "One concise sentence describing concrete visual cues in the photo (packaging seal, scratches, wear, dirt, scuffs, or tags)"
            ),
            "wordingMismatch" to Schema.boolean(
                description = "True if seller wording or claimed condition overstates the item as New/Sealed/Mint despite visible signs of opening or wear in the photo"
            ),
            "mismatchReason" to Schema.string(
                description = "If wordingMismatch is true, explain briefly how the wording conflicts with what is visible in the photo"
            )
        ),
        optionalProperties = listOf("mismatchReason")
    )

    fun visualConditionConfig(level: ThinkingLevel) = jsonConfig(visualConditionSchema, 2048, level)

    val searchMatchSchema = Schema.obj(
        properties = mapOf(
            "matches" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "listingId" to Schema.string(description = "Exact id from the provided catalog"),
                        "matchScore" to Schema.integer(description = "Relevance score from 0 to 100"),
                        "reason" to Schema.string(description = "One-sentence explanation of why it matches")
                    )
                ),
                description = "Ranked matching listings, highest score first"
            )
        )
    )

    fun searchMatchConfig(level: ThinkingLevel) = jsonConfig(searchMatchSchema, 4096, level)

    val safetyCheckSchema = Schema.obj(
        properties = mapOf(
            "riskLevel" to Schema.enumeration(
                values = listOf("SAFE", "CAUTION", "HIGH_RISK"),
                description = "Overall trust & safety risk assessment"
            ),
            "isDuplicateLikely" to Schema.boolean(description = "True if the draft closely duplicates an existing listing"),
            "visualConditionMismatch" to Schema.boolean(
                description = "True if an attached photo visibly contradicts the claimed New/Sealed condition or description wording"
            ),
            "visualDetectedCondition" to Schema.enumeration(
                values = LISTING_CONDITION_OPTIONS,
                description = "Visually observed condition of the item in the attached photo"
            ),
            "visualEvidence" to Schema.string(
                description = "Concise visual observation from the photo if a photo was attached"
            ),
            "riskReasons" to Schema.array(
                items = Schema.string(),
                description = "Short specific reasons for any duplicate, unrealistic price, visual condition mismatch, or off-platform payment/phishing flags"
            ),
            "recommendation" to Schema.string(description = "One-sentence practical guidance for publishing safely")
        ),
        optionalProperties = listOf("visualConditionMismatch", "visualDetectedCondition", "visualEvidence")
    )

    fun safetyCheckConfig(level: ThinkingLevel) = jsonConfig(safetyCheckSchema, 2048, level)

    val photoAssistSchema = Schema.obj(
        properties = mapOf(
            "overallSummary" to Schema.string(description = "One-sentence summary of photo readiness"),
            "isClean" to Schema.boolean(description = "True if photos are genuine, clear, and policy-compliant"),
            "hasWatermarkOrStockRisk" to Schema.boolean(description = "True if any photo looks like a catalog stock image, watermarked screenshot, or collage"),
            "prohibitedSignal" to Schema.string(description = "Short description if any prohibited item is visible; empty string if none"),
            "itemNotes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "slotIndex" to Schema.integer(description = "0-based photo index"),
                        "clarity" to Schema.enumeration(
                            values = listOf("Sharp", "Slightly Soft", "Blurry", "Dark", "Stock/Screenshot"),
                            description = "Visual clarity classification"
                        ),
                        "isSuitable" to Schema.boolean(description = "True if photo helps buyers evaluate the item"),
                        "suggestion" to Schema.string(description = "Brief concrete improvement suggestion")
                    )
                ),
                description = "Per-photo observations"
            ),
            "recommendedTips" to Schema.array(
                items = Schema.string(),
                description = "Up to 3 actionable tips to improve listing photos"
            )
        ),
        optionalProperties = listOf("prohibitedSignal")
    )

    fun photoAssistConfig(level: ThinkingLevel) = jsonConfig(photoAssistSchema, 2048, level)

    val chatFraudSchema = Schema.obj(
        properties = mapOf(
            "riskLevel" to Schema.enumeration(
                values = listOf("LOW", "MEDIUM", "HIGH"),
                description = "Fraud risk level for the analyzed chat message"
            ),
            "patternCategory" to Schema.enumeration(
                values = listOf(
                    "COURIER_ADVANCE_FEE",
                    "PHISHING_LINK",
                    "OTP_TAKEOVER",
                    "OFF_PLATFORM_BYPASS",
                    "FAKE_ESCROW",
                    "BENIGN"
                ),
                description = "Primary scam pattern category or BENIGN"
            ),
            "explanation" to Schema.string(description = "Clear 1-2 sentence plain-language explanation of the risk"),
            "recommendedAction" to Schema.string(description = "One concrete, practical next step for the user")
        )
    )

    fun chatFraudConfig(level: ThinkingLevel) = jsonConfig(chatFraudSchema, 1024, level)

    val researchPlanSchema = Schema.obj(
        properties = mapOf(
            "researchObjective" to Schema.string(description = "Refined core objective for the investigation"),
            "subQuestions" to Schema.array(
                items = Schema.string(),
                description = "Focused, non-overlapping web search questions (2-3 for Standard, 4-5 for Deep) needed to thoroughly answer the main question"
            )
        )
    )

    fun researchPlanConfig(level: ThinkingLevel) = jsonConfig(researchPlanSchema, 1536, level)

    val researchGapSchema = Schema.obj(
        properties = mapOf(
            "gapsSummary" to Schema.string(description = "Brief note on missing evidence, conflicting numbers, or outdated points"),
            "followUpSearchQueries" to Schema.array(
                items = Schema.string(),
                description = "0 to 2 targeted follow-up web search questions to verify missing facts or resolve conflicts"
            )
        ),
        optionalProperties = listOf("gapsSummary")
    )

    fun researchGapConfig(level: ThinkingLevel) = jsonConfig(researchGapSchema, 1024, level)

    val deepResearchReportSchema = Schema.obj(
        properties = mapOf(
            "executiveSummary" to Schema.string(description = "Clear 2-4 sentence executive synthesis of the findings"),
            "sections" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "heading" to Schema.string(description = "Section title"),
                        "summary" to Schema.string(description = "Key finding headline for this section"),
                        "details" to Schema.string(description = "Detailed evidence, comparisons, figures, and context gathered from web sources"),
                        "confidenceNote" to Schema.string(description = "Source consensus or confidence note for this section")
                    )
                ),
                description = "3 to 5 structured analytical report sections"
            ),
            "keyTakeaways" to Schema.array(
                items = Schema.string(),
                description = "3 to 6 concise, actionable bullet takeaways"
            ),
            "limitations" to Schema.string(description = "Any conflicting evidence, recency caveats, or gaps discovered"),
            "followUpQuestions" to Schema.array(
                items = Schema.string(),
                description = "Up to 3 useful follow-up research questions"
            )
        ),
        optionalProperties = listOf("limitations", "followUpQuestions")
    )

    fun deepResearchCompilerConfig(level: ThinkingLevel) = jsonConfig(deepResearchReportSchema, 4096, level)

    fun deepResearchDeepCompilerConfig(level: ThinkingLevel) = jsonConfig(deepResearchReportSchema, 8192, level)

    val sortScoreDecisionSchema = Schema.obj(
        properties = mapOf(
            "overallDecision" to Schema.string(description = "Final verdict, e.g. PASS, FAIL, NEEDS_REVIEW, grade letter, or top category"),
            "primaryCategory" to Schema.string(description = "Primary category or bucket assigned to the input"),
            "score" to Schema.integer(description = "Overall numeric score from 0 to 100"),
            "confidenceScore" to Schema.integer(description = "Model confidence score from 0 to 100"),
            "summary" to Schema.string(description = "Concise 1-3 sentence explanation of the decision and key evidence"),
            "ruleChecks" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "rule" to Schema.string(description = "Specific rule or criterion evaluated"),
                        "status" to Schema.enumeration(
                            values = listOf("PASS", "FAIL", "UNCLEAR"),
                            description = "Rule evaluation status"
                        ),
                        "confidenceScore" to Schema.integer(description = "Confidence score from 0 to 100"),
                        "evidence" to Schema.string(description = "Specific text or visual photo evidence supporting this status")
                    )
                ),
                description = "Rule-by-rule check results when checking rules or grading criteria"
            ),
            "sortedItems" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "itemLabel" to Schema.string(description = "Item, submission section, or entity evaluated"),
                        "assignedCategory" to Schema.string(description = "Assigned category or classification label"),
                        "score" to Schema.integer(description = "Item quality or fit score from 0 to 100"),
                        "confidenceScore" to Schema.integer(description = "Classification confidence from 0 to 100"),
                        "rationale" to Schema.string(description = "Brief reason for category assignment and score")
                    )
                ),
                description = "Per-item sorting, classification, or rubric breakdown"
            ),
            "recommendations" to Schema.array(
                items = Schema.string(),
                description = "Up to 4 concrete next steps or fixes"
            )
        ),
        optionalProperties = listOf("ruleChecks", "sortedItems", "recommendations")
    )

    fun sortScoreDecisionConfig(level: ThinkingLevel) = jsonConfig(sortScoreDecisionSchema, 4096, level)

    val itemValuationSchema = Schema.obj(
        properties = mapOf(
            "identifiedItem" to Schema.string(description = "Specific brand, model, or item type identified from description and/or photos"),
            "detectedCondition" to Schema.enumeration(
                values = LISTING_CONDITION_OPTIONS,
                description = "Realistic condition based on description and visible wear in photos"
            ),
            "quickSalePrice" to Schema.double(description = "Competitive local asking price for a fast same-week sale in requested currency (strictly <= fairMarketPrice)"),
            "fairMarketPrice" to Schema.double(description = "Balanced fair neighborhood market price in requested currency"),
            "topConditionPrice" to Schema.double(description = "Higher asking price if condition/accessories/demand support it in requested currency (strictly >= fairMarketPrice)"),
            "newRetailBenchmark" to Schema.double(description = "Approximate brand-new retail price in requested currency, or 0 if unknown/vintage"),
            "confidenceScore" to Schema.integer(description = "Pricing confidence from 0 to 100 based on detail specificity, photos, and market clarity"),
            "conditionImpact" to Schema.string(description = "1-2 sentence explanation of how condition, wear, or included accessories from photos/text affect value"),
            "pricingFactors" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 concise bullets explaining key price drivers (model spec, wear, local demand, included extras)"
            ),
            "marketSummary" to Schema.string(description = "Concise 2-sentence neighborhood pricing advice for this seller")
        ),
        optionalProperties = listOf("newRetailBenchmark", "pricingFactors")
    )

    fun itemValuationConfig(level: ThinkingLevel) = jsonConfig(itemValuationSchema, 2048, level)

    val listingDescriptionSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Clear, searchable marketplace title (8-80 chars)"),
            "description" to Schema.string(
                description = "Well-structured, honest marketplace listing description matching the requested tone, covering condition, key specs, included items, and local pickup guidance"
            ),
            "detectedCondition" to Schema.enumeration(
                values = LISTING_CONDITION_OPTIONS,
                description = "Accurate item condition inferred from photos and seller notes"
            ),
            "extractedSpecs" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "key" to Schema.string(description = "Short normalized spec key such as brand, model, storage, dimensions, material, year, size, color"),
                        "value" to Schema.string(description = "Concise spec value")
                    )
                ),
                description = "Up to 5 buyer-filterable specs extracted from seller notes or photos"
            ),
            "suggestedTags" to Schema.array(
                items = Schema.string(),
                description = "Up to 6 short lowercase search tags"
            ),
            "sellingPoints" to Schema.array(
                items = Schema.string(),
                description = "Up to 3 short key highlights buyers care about"
            )
        ),
        optionalProperties = listOf("detectedCondition", "extractedSpecs", "suggestedTags", "sellingPoints")
    )

    fun listingDescriptionConfig(level: ThinkingLevel) = jsonConfig(listingDescriptionSchema, 2048, level)

    val snapAndSplitSchema = Schema.obj(
        properties = mapOf(
            "batchSummary" to Schema.string(
                description = "One-sentence overview of how the uploaded photos were grouped into distinct items"
            ),
            "drafts" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "photoIndices" to Schema.array(
                            items = Schema.integer(),
                            description = "0-based indices of the uploaded photos belonging to this specific item"
                        ),
                        "title" to Schema.string(description = "Clear marketplace listing title (3-80 chars)"),
                        "description" to Schema.string(description = "Concise 2-sentence buyer-ready description noting condition and pickup"),
                        "category" to Schema.enumeration(
                            values = ListingCategory.entries.map { it.name },
                            description = "Best LocalTrust category"
                        ),
                        "condition" to Schema.enumeration(
                            values = LISTING_CONDITION_OPTIONS,
                            description = "Visually observed item condition"
                        ),
                        "quickSalePrice" to Schema.double(description = "Competitive fast-sale local price in requested currency"),
                        "fairMarketPrice" to Schema.double(description = "Fair neighborhood market price in requested currency"),
                        "topConditionPrice" to Schema.double(description = "Upper local asking price in requested currency"),
                        "extractedSpecs" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "key" to Schema.string(description = "Short spec key e.g. brand, storage, year, material, size, dimensions, color"),
                                    "value" to Schema.string(description = "Concise spec value")
                                )
                            ),
                            description = "Up to 4 structured specs for buyer filtering"
                        ),
                        "carryability" to Schema.enumeration(
                            values = CarryabilityTier.entries.map { it.name },
                            description = "Transport size needed: BACKPACK, CAR_TRUNK, SUV_OR_VAN, or NONE"
                        ),
                        "estimatedDimensions" to Schema.string(
                            description = "Approximate physical dimensions e.g. '~120 × 60 × 75 cm'"
                        ),
                        "tags" to Schema.array(
                            items = Schema.string(),
                            description = "Up to 4 short lowercase search tags"
                        )
                    ),
                    optionalProperties = listOf("extractedSpecs", "carryability", "estimatedDimensions", "tags")
                ),
                description = "One draft listing per distinct item identified across the uploaded photos"
            )
        )
    )

    fun snapAndSplitConfig(level: ThinkingLevel) = jsonConfig(snapAndSplitSchema, 6144, level)

    private fun jsonConfig(
        schema: Schema,
        maxTokens: Int,
        level: ThinkingLevel
    ) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = maxTokens
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }
}

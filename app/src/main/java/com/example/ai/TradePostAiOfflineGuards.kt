package com.example.ai

import com.example.model.ChatFraudAnalysis
import com.example.model.Listing
import com.example.model.ListingStatus
import com.example.model.ModerationRiskLevel
import com.example.model.ModerationTriageOutcome
import com.example.model.OnDevicePhotoReport
import com.example.model.PhotoQualitySeverity
import com.example.model.ScamSafetyDetector
import kotlin.math.abs

/**
 * Pure deterministic safety, prohibited-item, duplicate, and chat-fraud guardrails.
 * Runs locally with zero network dependency and never auto-bans any account.
 */
object TradePostAiOfflineGuards {

    private val PROHIBITED_ITEM_PATTERNS = listOf(
        Regex("\\b(firearm|handgun|glock|rifle|shotgun|ammunition|ammo|silencer)\\b", RegexOption.IGNORE_CASE),
        Regex("\\b(counterfeit|1:1 replica|superclone|fake id|forged passport|stolen property)\\b", RegexOption.IGNORE_CASE),
        Regex("\\b(xanax|oxycodone|adderall|fentanyl|prescription pills|controlled substance|cannabis edibles)\\b", RegexOption.IGNORE_CASE),
        Regex("\\b(pyramid scheme|ponzi|get rich quick|guaranteed daily profit|carding|cvv dump)\\b", RegexOption.IGNORE_CASE)
    )

    fun evaluatePublishModerationOffline(
        title: String,
        description: String,
        price: Double,
        existingListings: List<Listing>,
        editingListingId: String? = null,
        photoReports: List<OnDevicePhotoReport> = emptyList(),
        unconfirmedVisualMismatch: Boolean = false,
        recentListingsLast24hCount: Int = 0,
        comparableMedianPrice: Double? = null
    ): ModerationTriageOutcome {
        val combinedText = "$title\n$description"
        val scamWarnings = ScamSafetyDetector.detectWarnings(combinedText)
        val prohibitedHits = PROHIBITED_ITEM_PATTERNS.mapNotNull { pattern ->
            pattern.find(combinedText)?.value?.let { matched ->
                "Potentially prohibited item or misleading offer term: \"$matched\""
            }
        }

        val cleanTitle = title.trim()
        val titleTokens = cleanTitle.lowercase().split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }.toSet()
        val duplicateHits = existingListings
            .filter { it.id != editingListingId }
            .take(40)
            .mapNotNull { item ->
                val otherTokens = item.title.lowercase().split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }.toSet()
                val overlap = titleTokens.intersect(otherTokens).size
                val union = titleTokens.union(otherTokens).size.coerceAtLeast(1)
                val jaccard = overlap.toDouble() / union.toDouble()
                val exactTitle = item.title.trim().equals(cleanTitle, ignoreCase = true)
                val samePrice = price > 0.0 && abs(item.price - price) < 0.01
                if (exactTitle || jaccard >= 0.72 || (jaccard >= 0.50 && samePrice)) {
                    "${item.title} (${item.formattedPrice})"
                } else {
                    null
                }
            }
            .take(3)

        val photoDupCount = photoReports.count { it.isDuplicate }
        val criticalPhotoDup = photoReports.any { r -> r.issues.any { it.severity == PhotoQualitySeverity.CRITICAL } }
        val hasVelocityBurst = recentListingsLast24hCount >= 5
        val hasSevereUnderpricing = comparableMedianPrice != null &&
            comparableMedianPrice > 0.0 &&
            price > 0.0 &&
            price < comparableMedianPrice * 0.30

        val reasons = buildList {
            addAll(prohibitedHits)
            addAll(scamWarnings)
            if (unconfirmedVisualMismatch) {
                add("Photo condition appears more worn than the 'New/Sealed' wording in your draft.")
            }
            if (duplicateHits.isNotEmpty()) {
                add("Closely resembles existing listing(s): ${duplicateHits.joinToString(", ")}")
            }
            if (photoDupCount > 0) {
                add("$photoDupCount photo(s) flagged as duplicate of another slot or active listing.")
            }
            if (hasVelocityBurst) {
                add("High posting velocity ($recentListingsLast24hCount listings in 24h) — routed for spam-flood review.")
            }
            if (hasSevereUnderpricing) {
                add("Asking price is more than 70% below comparable local listings — verify price & authenticity before listing.")
            }
        }.distinct()

        val isHighRisk = prohibitedHits.isNotEmpty() ||
            scamWarnings.size >= 2 ||
            (scamWarnings.isNotEmpty() && duplicateHits.isNotEmpty()) ||
            (prohibitedHits.isEmpty() && scamWarnings.isNotEmpty() && unconfirmedVisualMismatch) ||
            (hasVelocityBurst && (hasSevereUnderpricing || scamWarnings.isNotEmpty() || duplicateHits.isNotEmpty()))

        val riskLevel = when {
            isHighRisk -> ModerationRiskLevel.HIGH_RISK
            reasons.isNotEmpty() || criticalPhotoDup -> ModerationRiskLevel.CAUTION
            else -> ModerationRiskLevel.SAFE
        }

        return ModerationTriageOutcome(
            riskLevel = riskLevel,
            reasons = reasons,
            recommendedStatus = if (riskLevel == ModerationRiskLevel.HIGH_RISK) {
                ListingStatus.PENDING
            } else {
                ListingStatus.ACTIVE
            },
            summary = when (riskLevel) {
                ModerationRiskLevel.HIGH_RISK ->
                    "Submitted for human moderator review (Pending) due to safety policy signals. Account status is unaffected."
                ModerationRiskLevel.CAUTION ->
                    "Minor trust/quality notes found — verify details before or after publishing."
                ModerationRiskLevel.SAFE ->
                    "Clear of automated scam, prohibited-item, and duplicate signals."
            }
        )
    }

    fun analyzeChatFraudOffline(
        targetMessage: String,
        recentMessages: List<String> = emptyList()
    ): ChatFraudAnalysis {
        val combined = (recentMessages.takeLast(4) + targetMessage).joinToString("\n")
        val lower = targetMessage.lowercase()
        val contextLower = combined.lowercase()
        val warnings = ScamSafetyDetector.detectWarnings(targetMessage)

        if (ScamSafetyDetector.containsOtpRequest(targetMessage) ||
            ScamSafetyDetector.containsOtpRequest(contextLower)
        ) {
            return ChatFraudAnalysis(
                riskLevel = "HIGH",
                patternCategory = "OTP_TAKEOVER",
                explanation = "This message mentions a one-time passcode or verification code. Scammers use 6-digit codes to hijack your account.",
                recommendedAction = "Never share any SMS, email, or authenticator code. End this thread and report the user if they persist."
            )
        }

        if (ScamSafetyDetector.containsExternalUrl(targetMessage) ||
            lower.contains("verify your card") ||
            lower.contains("bank login")
        ) {
            return ChatFraudAnalysis(
                riskLevel = "HIGH",
                patternCategory = "PHISHING_LINK",
                explanation = "Contains an external web or shortened link that LocalTrust blocked to protect your account and card details.",
                recommendedAction = "Do not open external links or enter banking details. Keep every step inside LocalTrust."
            )
        }

        if (listOf("escrow link", "payment portal", "receive funds", "confirm payment link", "click to accept payment").any { it in contextLower }) {
            return ChatFraudAnalysis(
                riskLevel = "HIGH",
                patternCategory = "FAKE_ESCROW",
                explanation = "References a third-party escrow or payment-confirmation link. LocalTrust uses in-person Safe-Meetup orders without external payment portals.",
                recommendedAction = "Refuse off-app payment portals and complete your exchange in person at a public Safe Meetup Zone."
            )
        }

        if (listOf("courier", "shipping label", "prepaid label", "fedex", "dhl", "ups", "agent will pick up", "insurance fee", "advance fee").any { it in contextLower }) {
            return ChatFraudAnalysis(
                riskLevel = "HIGH",
                patternCategory = "COURIER_ADVANCE_FEE",
                explanation = "Mentions a third-party courier pickup or prepaid label fee, which is a common advance-fee classifieds scam.",
                recommendedAction = "Decline remote couriers and meet locally in person at a daylight public Safe Zone."
            )
        }

        if (warnings.isNotEmpty() || listOf("cashapp", "venmo", "zelle", "paypal friends").any { it in contextLower }) {
            return ChatFraudAnalysis(
                riskLevel = "MEDIUM",
                patternCategory = "OFF_PLATFORM_BYPASS",
                explanation = warnings.firstOrNull()
                    ?: "Asks to move chat or irreversible payment outside LocalTrust, removing buyer/seller protections.",
                recommendedAction = "Keep messaging inside LocalTrust and inspect the item in person before paying."
            )
        }

        return ChatFraudAnalysis(
            riskLevel = "LOW",
            patternCategory = "BENIGN",
            explanation = "No phishing, OTP harvesting, courier advance-fee, or off-platform payment red flags detected in this message.",
            recommendedAction = "Proceed normally, choose a public Safe Meetup Zone, and inspect the item before confirming handover."
        )
    }
}

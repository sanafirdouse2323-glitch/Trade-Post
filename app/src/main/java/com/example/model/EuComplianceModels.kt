package com.example.model

enum class EuPolicySection(
    val shortLabel: String,
    val title: String,
    val subtitle: String,
    val citation: String
) {
    OVERVIEW(
        shortLabel = "Overview",
        title = "Legal, Privacy & Billing Hub",
        subtitle = "Country-specific rules, cookies, privacy, safety, and billing disclosures tailored to your selected region.",
        citation = "EU · UK · US · CA · AU · CH · SG · MY · IN"
    ),
    IMPRINT(
        shortLabel = "Imprint",
        title = "Legal Notice / Operator Info",
        subtitle = "Entity identity, registration, tax ID, and required legal/regulatory contacts.",
        citation = "Mandatory Operator Disclosures"
    ),
    PRIVACY_GDPR(
        shortLabel = "Privacy",
        title = "Privacy Policy",
        subtitle = "Lawful bases, data categories, AI disclosures, retention limits, and regional privacy rights.",
        citation = "GDPR · UK GDPR · CCPA · PIPEDA · DPDP"
    ),
    COOKIES(
        shortLabel = "Cookies",
        title = "Cookies & Local Storage Policy",
        subtitle = "Opt-in, opt-out, Global Privacy Control (GPC), and device storage rules for your region.",
        citation = "ePrivacy · PECR · CPRA · Law 25"
    ),
    TERMS_RULES(
        shortLabel = "Terms",
        title = "Terms & Marketplace Rules",
        subtitle = "Role of the platform, private vs. business sellers, prohibited items, and moderation.",
        citation = "Platform Terms & Prohibited Items"
    ),
    DSA_CENTER(
        shortLabel = "Safety",
        title = "Safety, Reporting & Ad Rules",
        subtitle = "Illegal content reporting, takedown/appeals, trader checks, ranking, and ad transparency.",
        citation = "DSA · OSA · DMCA · IT Rules · eSafety"
    ),
    CONSUMER_DAC7_GPSR(
        shortLabel = "Consumer",
        title = "Consumer, Tax & Product Safety",
        subtitle = "Cancellation rights, platform tax reporting thresholds, product recalls, and fair pricing.",
        citation = "CRD · CRA · INFORM · DAC7 · GPSR · ACL"
    ),
    PAYMENTS_LEMON_SQUEEZY(
        shortLabel = "Billing",
        title = "Payments & Lemon Squeezy",
        subtitle = "Merchant of Record billing for digital fees, local VAT/Sales Tax/GST, and P2P payment limits.",
        citation = "VAT / Sales Tax / GST · PSD2 · Play Billing"
    ),
    CONSENT_DATA(
        shortLabel = "Consent",
        title = "Consent, Opt-Out & My Data",
        subtitle = "Manage cookies, analytics, marketing, Do Not Sell/Share opt-out, and export your data.",
        citation = "Privacy Controls & Data Portability"
    ),
    LAUNCH_CHECKLIST(
        shortLabel = "Checklist",
        title = "Launch Readiness Checklist",
        subtitle = "Replace operator placeholders and verify regional compliance items before public release.",
        citation = "Pre-Launch Legal Verification"
    );

    companion object {
        fun fromRouteArg(raw: String?): EuPolicySection =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OVERVIEW
    }
}

data class EuPolicyClause(
    val heading: String,
    val body: String,
    val highlights: List<String> = emptyList(),
    val reference: String = ""
)

data class EuChecklistItem(
    val id: String,
    val title: String,
    val detail: String,
    val owner: String
)

data class LemonSqueezySecretItem(
    val keyName: String,
    val location: String,
    val purpose: String
)

object EuComplianceContent {
    const val POLICY_VERSION = "2026-12-v1"
    const val LAST_UPDATED = "December 2026"
    const val BRAND_NAME = "LocalTrust"

    // Replace all [TODO: ...] operator fields before publishing to Google Play / EU markets.
    const val OPERATOR_LEGAL_NAME = "[TODO: Legal Entity Name, e.g., LocalTrust Marketplace GmbH / Ltd.]"
    const val OPERATOR_ADDRESS = "[TODO: Street Address, Postal Code, City, EU Country]"
    const val OPERATOR_REGISTRATION = "[TODO: Commercial Register Number & Court]"
    const val OPERATOR_VAT_ID = "[TODO: EU VAT Identification Number (e.g., DE/IE/NL...)]"
    const val OPERATOR_SUPPORT_EMAIL = "[TODO: support@your-domain.eu]"
    const val OPERATOR_DPO_EMAIL = "[TODO: dpo@your-domain.eu]"
    const val OPERATOR_DSA_EMAIL = "[TODO: dsa-contact@your-domain.eu]"
    const val OPERATOR_SUPERVISORY_AUTHORITY = "[TODO: National Data Protection Authority & URL]"
    const val OPERATOR_DSC_AUTHORITY = "[TODO: Digital Services Coordinator (DSA)]"
    const val OPERATOR_DISPUTE_BODY = "[TODO: Certified Out-of-Court Dispute Settlement Body (DSA Art. 21)]"
    const val LEMON_SQUEEZY_STORE_URL = "[TODO: https://your-store.lemonsqueezy.com]"

    const val DISCLAIMER_BANNER =
        "Template Notice: Operator details marked [TODO] must be completed and reviewed by a qualified EU attorney before commercial launch in the EEA."

    val imprintClauses = listOf(
        EuPolicyClause(
            heading = "Service Provider & Legal Entity",
            body = "LocalTrust is operated by $OPERATOR_LEGAL_NAME, registered at $OPERATOR_ADDRESS.",
            highlights = listOf(
                "Commercial Register: $OPERATOR_REGISTRATION",
                "VAT ID: $OPERATOR_VAT_ID",
                "Managing Director(s) / Legal Representative(s): [TODO: Full Name(s)]"
            ),
            reference = "E-Commerce Directive Art. 5 · DDG § 5"
        ),
        EuPolicyClause(
            heading = "Contact & Single Point of Contact",
            body = "Users and EU authorities can reach the platform rapidly through electronic communication channels:",
            highlights = listOf(
                "General & Consumer Support: $OPERATOR_SUPPORT_EMAIL",
                "Data Protection Officer (GDPR): $OPERATOR_DPO_EMAIL",
                "DSA Single Point of Contact (Authorities & Users): $OPERATOR_DSA_EMAIL",
                "Languages accepted for authority notices: [TODO: English + local EU language(s)]"
            ),
            reference = "DSA Art. 11–12"
        ),
        EuPolicyClause(
            heading = "Regulatory Oversight & Dispute Notice",
            body = "Identify your lead supervisory authorities and out-of-court dispute resolution bodies for the member state where your legal entity is established.",
            highlights = listOf(
                "Data Protection Authority: $OPERATOR_SUPERVISORY_AUTHORITY",
                "Digital Services Coordinator: $OPERATOR_DSC_AUTHORITY",
                "Out-of-court Dispute Settlement (DSA Art. 21): $OPERATOR_DISPUTE_BODY",
                "Note: The EU Online Dispute Resolution (ODR) platform was discontinued in July 2025; provide direct national ADR contact details instead."
            ),
            reference = "DSA Art. 21 · ADR Directive"
        )
    )

    val privacyGdprClauses = listOf(
        EuPolicyClause(
            heading = "1. Data Controller & Lawful Bases",
            body = "Controller: $OPERATOR_LEGAL_NAME ($OPERATOR_DPO_EMAIL). LocalTrust processes personal data only under valid GDPR Article 6 lawful bases:",
            highlights = listOf(
                "Contract necessity (Art. 6(1)(b)): account setup, publishing listings, messaging, saved items, and safe-meetup order coordination.",
                "Consent (Art. 6(1)(a)): optional diagnostics/analytics, personalized ranking toggles, camera/photo picker access, and precise GPS lookups.",
                "Legal obligation (Art. 6(1)(c)): tax invoicing records, DAC7 seller reporting (when applicable), and DSA moderation logs.",
                "Legitimate interest (Art. 6(1)(f)): fraud prevention, abuse defense, rate limiting, and platform security."
            ),
            reference = "GDPR Art. 6, Art. 13"
        ),
        EuPolicyClause(
            heading = "2. Categories of Data & Location Privacy",
            body = "We collect only data strictly needed for local classifieds functionality:",
            highlights = listOf(
                "Account & Profile: Google Sign-In name, email, avatar, account type (private vs. business), and optional business storefront info.",
                "Listings & Media: titles, descriptions, category specs, prices, condition, photos, and safe-meetup zone name.",
                "Location Minimization: public listings and storefronts round coordinates to ~1.1 km (2 decimals). Exact coordinates stay in your private user record.",
                "Country-Level Safety Signals: approximate country-level region signals may be used internally for buyer safety and cross-border transparency; exact coordinates are never disclosed publicly.",
                "Safety & Moderation: reports, blocked users, verification requests, and moderation decisions."
            ),
            reference = "GDPR Art. 5(1)(c) Data Minimization"
        ),
        EuPolicyClause(
            heading = "3. Processors & International Transfers",
            body = "LocalTrust relies on vetted infrastructure processors. Any transfers outside the EEA must use EU adequacy decisions (e.g., EU-U.S. Data Privacy Framework) or Standard Contractual Clauses (SCCs).",
            highlights = listOf(
                "Google Firebase (Firestore, Auth, Storage, App Check): hosting, real-time sync, authentication, and abuse protection.",
                "Google Gemini via Firebase AI Logic: runs only when you invoke AI Auto-Fill, AI Valuation, Flyer Studio, or translation on submitted inputs. Never upload IDs, bank numbers, or passwords.",
                "Lemon Squeezy (Planned Merchant of Record): processes billing details, EU VAT, and invoicing for digital platform fees only when connected server-side."
            ),
            reference = "GDPR Art. 28, Art. 44–49"
        ),
        EuPolicyClause(
            heading = "4. Retention Periods",
            body = "Personal data is kept only as long as needed for its stated purpose or legal mandate:",
            highlights = listOf(
                "Active account & listings: retained until deleted by you or removed for policy violation.",
                "Local guest drafts & preferences: stored on-device until cleared or app uninstall.",
                "Completed order records, safety reports, & tax/VAT invoices: retained for statutory audit/dispute periods (typically 6–10 years for accounting/tax invoices).",
                "Inactive accounts: [TODO: Define inactivity deletion period, e.g., 24 months with prior notice]."
            ),
            reference = "GDPR Art. 5(1)(e)"
        ),
        EuPolicyClause(
            heading = "5. Your GDPR Rights",
            body = "You can exercise your rights anytime from the Consent & Data tab or by emailing $OPERATOR_DPO_EMAIL:",
            highlights = listOf(
                "Access & Portability (Art. 15 & 20): export a JSON copy of your profile, listings, saved items, and preferences in this hub.",
                "Rectification (Art. 16): edit your profile, storefront, and listings directly in Seller Studio.",
                "Erasure (Art. 17): delete your account and personal records from Seller Studio.",
                "Restriction & Objection (Art. 18 & 21): pause personalized ranking or contact our DPO.",
                "Right to Complain (Art. 77): lodge a complaint with $OPERATOR_SUPERVISORY_AUTHORITY."
            ),
            reference = "GDPR Art. 15–21, Art. 77"
        )
    )

    val termsClauses = listOf(
        EuPolicyClause(
            heading = "1. Marketplace Role (Intermediary)",
            body = "LocalTrust is an online classifieds marketplace connecting local buyers and sellers. LocalTrust is not the seller, owner, insurer, or custodian of physical goods advertised by users, and does not guarantee item condition, legality, or fulfillment.",
            reference = "E-Commerce Directive · DSA"
        ),
        EuPolicyClause(
            heading = "2. Private (P2P) vs. Business Sellers",
            body = "Sellers must accurately declare whether they act as private individuals or professional/commercial traders.",
            highlights = listOf(
                "Private sellers: occasional sales of personal items; EU statutory 14-day cooling-off right generally does not apply unless explicitly offered.",
                "Business sellers: must provide legal business name, address, contact details, VAT/registration info, return/withdrawal policy, and clear total pricing including taxes."
            ),
            reference = "CRD · DSA Art. 30"
        ),
        EuPolicyClause(
            heading = "3. Prohibited & Restricted Listings",
            body = "Posting illegal, unsafe, counterfeit, or deceptive items is strictly prohibited and may lead to immediate removal and account suspension.",
            highlights = listOf(
                "Stolen goods, counterfeit/pirated items, and IP-infringing merchandise.",
                "Weapons, ammunition, explosives, hazardous chemicals, and illegal drugs/prescription medicines.",
                "Recalled products, unsafe electronics without required CE markings, and non-compliant children's items.",
                "Adult/explicit content, hate speech, wildlife products, and fraudulent financial/advance-fee schemes.",
                "Personal ID documents, payment cards, or leaked personal data."
            ),
            reference = "EU Product & Content Safety Laws"
        ),
        EuPolicyClause(
            heading = "4. Safe-Meetup & Order Tracking",
            body = "In-person exchanges should take place in well-lit public Safe-Exchange Zones. Buyers should inspect items thoroughly before paying the seller directly. Safe-meetup status tracking coordinates handoff and PIN confirmation—it is not a regulated bank escrow service.",
            reference = "PSD2 Notice"
        ),
        EuPolicyClause(
            heading = "5. Moderation, Suspension & Governing Law",
            body = "LocalTrust may limit visibility, suspend, or remove listings or accounts violating these terms or EU law. Every restriction includes a clear Statement of Reasons and appeal path. Governing law: [TODO: EU Member State Law], without depriving EU consumers of mandatory protections in their country of residence (Rome I Regulation Art. 6).",
            reference = "DSA Art. 14 & 17 · Rome I"
        )
    )

    val dsaClauses = listOf(
        EuPolicyClause(
            heading = "Notice-and-Action Illegal Content Reporting (Art. 16)",
            body = "Anyone can report suspected illegal or unsafe listings, chats, or profiles using the Report button on each listing or conversation, or by emailing $OPERATOR_DSA_EMAIL.",
            highlights = listOf(
                "Provide why the content is illegal/violating, exact listing or chat reference, and contact email for updates.",
                "LocalTrust logs receipt, reviews reports objectively and promptly, and notifies both reporter and seller of the outcome.",
                "Abusive repeat reporting or manifestly illegal postings may trigger proportional suspension after warning (Art. 23)."
            ),
            reference = "DSA Art. 16 & 23"
        ),
        EuPolicyClause(
            heading = "Statement of Reasons & Appeals (Art. 17 & 20)",
            body = "Whenever a listing is removed, demoted, or an account is suspended, LocalTrust sends a clear explanation stating the exact rule or legal ground, whether automated tools assisted review, and how to appeal.",
            highlights = listOf(
                "Internal complaint handling system: free appeal within 6 months via $OPERATOR_DSA_EMAIL (Art. 20).",
                "Out-of-court dispute settlement: independent certified body $OPERATOR_DISPUTE_BODY (Art. 21).",
                "Human oversight accompanies any automated/AI safety flagging before permanent account bans."
            ),
            reference = "DSA Art. 17, 20, 21"
        ),
        EuPolicyClause(
            heading = "Traceability of Traders (KYBC — Art. 30)",
            body = "Before commercial traders sell goods or services on EU marketplaces, operators must verify and display key identity information (business name, address, phone, email, commercial register ID, and payment/self-certification details). Sellers use the Business Verification flow in Seller Studio.",
            reference = "DSA Art. 30"
        ),
        EuPolicyClause(
            heading = "Recommender & Feed Ranking Transparency (Art. 27)",
            body = "LocalTrust ranks listings using straightforward parameters you can control directly on the Discover tab:",
            highlights = listOf(
                "All: blends relevance, active status, optional promoted visibility (clearly labeled), and recency.",
                "Recent: non-personalized chronological order (newest listings first).",
                "Nearby: distance from your selected region or GPS point (rounded for privacy).",
                "Popular: ranked by aggregated marketplace engagement signals (saves/views).",
                "Turn off personalized ranking signals anytime in the Consent & Data tab."
            ),
            reference = "DSA Art. 27"
        ),
        EuPolicyClause(
            heading = "Advertising Transparency (Art. 26)",
            body = "Paid advertisements and boosted listings are clearly labeled \"SPONSORED\" or \"Featured\". Advertisers must identify who paid for the ad and why it appears (location, category, or homepage placement). Sensitive personal attributes and minor profiling must never be used for ad targeting.",
            reference = "DSA Art. 26 & 28"
        )
    )

    val consumerDac7GpsrClauses = listOf(
        EuPolicyClause(
            heading = "Consumer Rights & 14-Day Withdrawal",
            body = "Under the EU Consumer Rights Directive (2011/83/EU), purchases from Business (Trader) sellers at a distance generally include a 14-day right of withdrawal and a minimum 2-year legal conformity guarantee (1 year minimum for used goods if lawfully agreed).",
            highlights = listOf(
                "Private (P2P) sales between two individuals are NOT covered by statutory 14-day withdrawal rights.",
                "Digital platform services (e.g., instant listing boosts): if the user requests immediate execution and acknowledges waiving withdrawal right during checkout, the 14-day right may lapse once performed."
            ),
            reference = "CRD 2011/83/EU · Sale of Goods Directive"
        ),
        EuPolicyClause(
            heading = "DAC7 Tax Reporting Thresholds",
            body = "If an EU marketplace facilitates paid sales or rentals of goods/services, EU Directive (EU) 2021/514 (DAC7) may require collecting seller TIN/date of birth/address and reporting annual earnings to national tax authorities.",
            highlights = listOf(
                "Small-seller exemption threshold for goods: fewer than 30 sales AND under €2,000 in annual consideration.",
                "If LocalTrust remains a classifieds/listing board without collecting purchase funds or knowing transaction totals, verify applicability with a tax advisor before adding in-app payments."
            ),
            reference = "Directive (EU) 2021/514 (DAC7)"
        ),
        EuPolicyClause(
            heading = "Product Safety & Recalls (GPSR)",
            body = "Under the EU General Product Safety Regulation (2023/988), marketplaces must act quickly on dangerous product alerts, display manufacturer/EU responsible person info on trader offers where required, and cooperate with the EU Safety Gate portal.",
            highlights = listOf(
                "Dangerous or recalled items must be removed within tight statutory timelines (generally 2 working days after Safety Gate notice).",
                "Sellers listing electrical, toy, baby, or helmet gear should include model numbers, CE markings, and safety warnings."
            ),
            reference = "Regulation (EU) 2023/988 (GPSR)"
        ),
        EuPolicyClause(
            heading = "Omnibus Directive: Price Drops & Reviews",
            body = "Commercial price-reduction claims (e.g., \"-10% off\") must reference the lowest price offered in the preceding 30 days. Reviews labeled \"Verified\" must come strictly from users who completed an eligible transaction—LocalTrust ties verified reviews to completed order IDs.",
            reference = "Directive (EU) 2019/2161 (Omnibus)"
        ),
        EuPolicyClause(
            heading = "EU AI Act Transparency",
            body = "LocalTrust clearly labels AI-assisted tools (Auto-Fill, Valuation, Flyer Studio, Trust Summaries, Translation). AI valuation ranges are estimates, never binding appraisals. Automated moderation flags are reviewed before permanent enforcement.",
            reference = "Regulation (EU) 2024/1689 (EU AI Act)"
        )
    )

    val lemonSqueezyClauses = listOf(
        EuPolicyClause(
            heading = "What Lemon Squeezy Collects (Merchant of Record)",
            body = "LocalTrust plans to use Lemon Squeezy ($LEMON_SQUEEZY_STORE_URL) as Merchant of Record strictly for digital platform fees—not for buying or selling physical goods between users.",
            highlights = listOf(
                "Covered digital fees: Seller Pro/Business plans, Listing Boost credits, Featured placements, and Sponsored Ad campaign invoices.",
                "EU VAT & Sales Tax: Lemon Squeezy calculates, collects, files, and remits EU VAT (including OSS / reverse charge for valid B2B EU VAT IDs).",
                "Invoicing, Receipts & Chargebacks: Lemon Squeezy issues VAT-compliant invoices, manages payment disputes/chargebacks, and processes subscription renewals/cancellations.",
                "Supported EU checkout methods: cards, Apple Pay / Google Pay, and SEPA/local options enabled on your Lemon Squeezy store."
            ),
            reference = "Merchant of Record Model"
        ),
        EuPolicyClause(
            heading = "Current App Status (No Live Card Charges)",
            body = "Lemon Squeezy live checkout and webhooks are NOT yet connected to this build. Tapping plan upgrade, boost, or ad submission creates a request marked \"Pending Payment Verification\" without charging any card. Entitlements activate only after verified webhook confirmation or manual admin review.",
            reference = "Safe Pre-Integration State"
        ),
        EuPolicyClause(
            heading = "CRITICAL: Physical Goods P2P Payments & PSD2",
            body = "Do NOT collect or hold funds from physical item sales between buyers and sellers inside your own bank account or via Lemon Squeezy. Lemon Squeezy supports digital software/services, NOT third-party physical marketplace payouts/escrow.",
            highlights = listOf(
                "For in-person classifieds: keep buyer-to-seller payment direct at pickup (cash, instant bank transfer, or card reader owned by the seller).",
                "If adding online escrow/split payouts later: you must integrate a licensed EU Payment Service Provider supporting marketplace accounts (e.g., Stripe Connect / Adyen for Platforms / Mangopay) to avoid unlicensed money transmission under PSD2 (Directive (EU) 2015/2366)."
            ),
            reference = "PSD2 · Payment Services Rules"
        ),
        EuPolicyClause(
            heading = "Google Play Billing Policy Note (Android)",
            body = "For Android apps distributed on Google Play in the EEA, check current Google Play Payments Policy before linking external Lemon Squeezy web checkout inside the app:",
            highlights = listOf(
                "Digital features/subscriptions unlocked inside the Play Store app (e.g., Pro plan, in-app boosts) normally require Google Play Billing OR enrollment in Google Play's EEA User Choice Billing / External Offers program where eligible.",
                "Web-only B2B ad-booking portals or physical goods transactions follow different rules—confirm your exact flow in Play Console before launch."
            ),
            reference = "Google Play EEA Billing Rules"
        ),
        EuPolicyClause(
            heading = "Refunds & 14-Day Digital Withdrawal Notice",
            body = "Digital subscriptions and one-time boosts display total price including applicable VAT before purchase. For immediate delivery of digital boosts/plans, display an explicit checkbox consenting to immediate performance and acknowledging waiver of the 14-day EU withdrawal right once delivered. Subscription renewals can be canceled anytime prior to the next billing date via the Lemon Squeezy customer portal.",
            reference = "CRD Art. 16(m)"
        )
    )

    val lemonSqueezySecrets = listOf(
        LemonSqueezySecretItem(
            keyName = "LEMON_SQUEEZY_API_KEY",
            location = "Cloud Functions / Backend ONLY (never in APK)",
            purpose = "Create checkout sessions, inspect orders, and fetch VAT invoices."
        ),
        LemonSqueezySecretItem(
            keyName = "LEMON_SQUEEZY_WEBHOOK_SECRET",
            location = "Cloud Functions / Backend ONLY",
            purpose = "Verify HMAC X-Signature headers on order_created, subscription_updated, and order_refunded events."
        ),
        LemonSqueezySecretItem(
            keyName = "LEMON_SQUEEZY_STORE_ID & VARIANT_IDS",
            location = "Backend config / remote config",
            purpose = "Map Seller Pro plan, Boost packs, and Ad tiers to live Lemon Squeezy products."
        ),
        LemonSqueezySecretItem(
            keyName = "LEMON_SQUEEZY_PORTAL_URL",
            location = "Public HTTPS link",
            purpose = "Allow subscribers to manage invoices, VAT IDs, and cancellations."
        )
    )

    val launchChecklist = listOf(
        EuChecklistItem(
            id = "entity_imprint",
            title = "Complete Legal Notice (Impressum)",
            detail = "Replace all [TODO] fields with your legal entity, physical EU address, registration number, VAT ID, and managing directors.",
            owner = "Legal / Operator"
        ),
        EuChecklistItem(
            id = "dpo_dsa_contacts",
            title = "Publish Active DPO & DSA Emails",
            detail = "Verify support@, dpo@, and dsa-contact@ mailboxes are monitored and add required EU authority languages.",
            owner = "Operations"
        ),
        EuChecklistItem(
            id = "gdpr_dpa",
            title = "Sign Processor DPAs & Check Transfers",
            detail = "Accept Google Firebase/Cloud DPA, document AI Logic processing, and confirm EU-U.S. DPF / SCC transfer safeguards.",
            owner = "Legal / Security"
        ),
        EuChecklistItem(
            id = "dsa_workflows",
            title = "Operationalize DSA Notice-and-Action & Appeals",
            detail = "Staff moderation queues, send Statement of Reasons emails, verify commercial traders (Art. 30), and list a certified Art. 21 dispute body.",
            owner = "Trust & Safety"
        ),
        EuChecklistItem(
            id = "lemon_squeezy_backend",
            title = "Connect Lemon Squeezy via Secure Backend",
            detail = "Verify store approval, configure EU VAT & B2B reverse charge, create server-side checkout & signed webhook Cloud Functions updating Firestore entitlements.",
            owner = "Backend / Finance"
        ),
        EuChecklistItem(
            id = "play_billing_check",
            title = "Confirm Google Play EEA Billing Compliance",
            detail = "Verify whether in-app plans/boosts must use Google Play Billing or an eligible EEA alternative/external offer program.",
            owner = "Release Manager"
        ),
        EuChecklistItem(
            id = "dac7_gpsr_review",
            title = "Tax (DAC7) & Product Safety (GPSR) Sign-Off",
            detail = "Confirm whether DAC7 reporting applies to your revenue model and add Safety Gate recall monitoring.",
            owner = "Tax / Legal"
        ),
        EuChecklistItem(
            id = "play_data_safety",
            title = "Align Google Play Data Safety Form",
            detail = "Ensure Play Console Data Safety disclosures match GDPR policy (location, Google Sign-In, photos, audio/AI prompts, deletion link).",
            owner = "Release Manager"
        )
    )
}

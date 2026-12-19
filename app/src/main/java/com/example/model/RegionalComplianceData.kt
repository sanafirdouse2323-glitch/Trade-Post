package com.example.model

object RegionalComplianceRegistry {
    const val OPERATOR_NAME = EuComplianceContent.OPERATOR_LEGAL_NAME
    const val OPERATOR_ADDR = EuComplianceContent.OPERATOR_ADDRESS
    const val SUPPORT_EMAIL = EuComplianceContent.OPERATOR_SUPPORT_EMAIL
    const val DPO_EMAIL = EuComplianceContent.OPERATOR_DPO_EMAIL
    const val SAFETY_EMAIL = "[TODO: trust-safety@your-domain.com]"
    const val DMCA_AGENT_EMAIL = "[TODO: dmca-agent@your-domain.com]"
    const val GRIEVANCE_OFFICER = "[TODO: Named Grievance Officer, Address & Phone]"

    fun bundleFor(jurisdiction: ComplianceJurisdiction): RegionalPolicyBundle = when (jurisdiction) {
        ComplianceJurisdiction.EU_EEA -> euBundle()
        ComplianceJurisdiction.UK -> ukBundle()
        ComplianceJurisdiction.US -> usBundle()
        ComplianceJurisdiction.CANADA -> canadaBundle()
        ComplianceJurisdiction.AUSTRALIA -> australiaBundle()
        ComplianceJurisdiction.SWITZERLAND -> switzerlandBundle()
        ComplianceJurisdiction.SINGAPORE -> singaporeBundle()
        ComplianceJurisdiction.MALAYSIA -> malaysiaBundle()
        ComplianceJurisdiction.INDIA -> indiaBundle()
        ComplianceJurisdiction.GLOBAL -> globalBundle()
    }

    private fun sharedBillingSecretsNote() = EuPolicyClause(
        heading = "Lemon Squeezy Integration Scope (No Live Charges Yet)",
        body = "Live checkout and webhooks are NOT yet active in this build. Plan upgrades, boosts, and ad requests create a \"Pending Payment Verification\" record with zero card charge. Keep all API keys and webhook signing secrets strictly on your server/Cloud Functions—never inside the Android APK.",
        reference = "Pre-Integration Status"
    )

    private fun sharedAiClause(ref: String) = EuPolicyClause(
        heading = "AI-Assisted Features & Automated Inputs",
        body = "Optional AI tools (Auto-Fill, Valuation, Flyer Studio, Trust Summaries, Translation) send only the text, photo, document, or audio you actively submit to Google Gemini via Firebase AI Logic. Never upload IDs, bank details, or passwords. AI valuations are estimates only.",
        reference = ref
    )

    private fun euBundle() = RegionalPolicyBundle(
        jurisdiction = ComplianceJurisdiction.EU_EEA,
        disclaimerBanner = EuComplianceContent.DISCLAIMER_BANNER,
        imprintClauses = EuComplianceContent.imprintClauses,
        privacyClauses = EuComplianceContent.privacyGdprClauses,
        cookieClauses = listOf(
            EuPolicyClause(
                heading = "Strict Opt-In Rule for Non-Essential Storage",
                body = "Under the EU ePrivacy Directive and GDPR, non-essential cookies, analytics SDKs, and marketing trackers must remain OFF until you actively opt in. Declining must be just as easy as accepting.",
                highlights = listOf(
                    "Strictly Necessary (Always On): auth session, security/App Check tokens, saved listing drafts, and consent choices.",
                    "Personalized Ranking (Controllable): influences Discover \"All\" feed; \"Recent\" stays strictly chronological.",
                    "Optional Analytics (Off by Default): diagnostic/usage telemetry only runs after explicit consent.",
                    "Marketing / Ad Measurement (Off by Default): no cross-app ad tracking or sensitive profiling."
                ),
                reference = "ePrivacy Directive Art. 5(3) · GDPR"
            ),
            EuPolicyClause(
                heading = "Local Android Storage Disclosure",
                body = "LocalTrust is a native Android app and stores user preferences locally via Jetpack Preferences DataStore and guest listings in an on-device Room database instead of browser cookies. Clearing app storage or deleting your account removes local entries.",
                reference = "Data Minimization · GDPR Art. 5"
            )
        ),
        termsClauses = EuComplianceContent.termsClauses,
        safetyClauses = EuComplianceContent.dsaClauses,
        consumerTaxClauses = EuComplianceContent.consumerDac7GpsrClauses,
        billingClauses = EuComplianceContent.lemonSqueezyClauses,
        checklist = EuComplianceContent.launchChecklist,
        shortConsumerHint = "EU Rights: Private (P2P) sales exclude statutory 14-day withdrawal; verified Business traders must honor EU consumer guarantees.",
        shortSellerHint = "EU Seller Guidelines: Do not post illegal, counterfeit, or recalled items (GPSR). Include CE/safety info for electronics & toys, and declare Business status if selling commercially (DSA Art. 30)."
    )

    private fun ukBundle() = RegionalPolicyBundle(
        jurisdiction = ComplianceJurisdiction.UK,
        disclaimerBanner = "UK Template Notice: Replace [TODO] company, Companies House, and ICO registration fields and have terms reviewed by a UK solicitor before public launch.",
        imprintClauses = listOf(
            EuPolicyClause(
                heading = "UK Company & Contact Disclosures",
                body = "Operated by $OPERATOR_NAME at $OPERATOR_ADDR.",
                highlights = listOf(
                    "Companies House Number: [TODO: 8-digit UK Company Number]",
                    "UK VAT Registration (HMRC): [TODO: GBXXXXXXXXX]",
                    "ICO Data Protection Registration: [TODO: ZBXXXXXX]",
                    "Support Email: $SUPPORT_EMAIL · Data Protection: $DPO_EMAIL"
                ),
                reference = "Companies Act 2006 · E-Commerce Regs 2002"
            )
        ),
        privacyClauses = listOf(
            EuPolicyClause(
                heading = "UK GDPR & Data Protection Act 2018",
                body = "We process personal data under UK GDPR lawful bases: contract necessity, consent, legal obligation, and legitimate interests. Public listings round coordinates to ~1.1 km.",
                highlights = listOf(
                    "Rights: access, rectification, erasure, restriction, portability, objection, and automated decision safeguards.",
                    "Supervisory Authority: Information Commissioner's Office (ICO) — ico.org.uk.",
                    "International Transfers: UK International Data Transfer Agreement (IDTA) or UK Addendum to EU SCCs.",
                    "Country-Level Safety Signals: approximate country-level region signals may be used internally for buyer safety and cross-border transparency; exact coordinates are never disclosed publicly."
                ),
                reference = "UK GDPR · DPA 2018"
            ),
            sharedAiClause("UK GDPR Transparency")
        ),
        cookieClauses = listOf(
            EuPolicyClause(
                heading = "PECR Cookies & Local Storage Rules",
                body = "Under UK PECR, only strictly necessary storage may run without consent. Optional analytics and marketing/ad measurement remain OFF by default until you enable them in Consent & Data.",
                highlights = listOf(
                    "Strictly Necessary: authentication, App Check security, drafts, and saved consent record.",
                    "Analytics & Marketing SDKs: require opt-in consent and can be withdrawn anytime with one tap."
                ),
                reference = "PECR Reg. 6 · ICO Guidance"
            )
        ),
        termsClauses = listOf(
            EuPolicyClause(
                heading = "Marketplace Intermediary Role & Prohibited Goods",
                body = "LocalTrust connects buyers and sellers in the UK and is not the seller of physical goods. Prohibited items include stolen/counterfeit goods, weapons, bladed articles restricted under UK law, illegal drugs, recalled items, and fraudulent offers.",
                reference = "UK Online Marketplace Terms"
            ),
            EuPolicyClause(
                heading = "Governing Law",
                body = "[TODO: Laws of England and Wales / Scotland / Northern Ireland], without removing mandatory UK consumer protections.",
                reference = "UK Consumer Law"
            )
        ),
        safetyClauses = listOf(
            EuPolicyClause(
                heading = "UK Online Safety Act (OSA) Duties",
                body = "Under Ofcom oversight, LocalTrust must run proportionate illegal-content and fraud risk assessments, provide easy reporting for scam/illegal listings, remove illegal content promptly, and protect children from harmful content.",
                highlights = listOf(
                    "Report suspicious listings or messages anytime using in-app Report controls or $SAFETY_EMAIL.",
                    "Sponsored ads and boosted listings are clearly labeled \"SPONSORED\" or \"Featured\"."
                ),
                reference = "Online Safety Act 2023"
            )
        ),
        consumerTaxClauses = listOf(
            EuPolicyClause(
                heading = "Consumer Rights Act 2015 & DMCC Act 2024",
                body = "Private (P2P) sales between individuals are sold as described without statutory 14-day cancellation rights. Business traders must honor the Consumer Rights Act 2015, Consumer Contracts Regulations 2013 (14-day distance cancellation), and DMCC Act rules against fake reviews and drip pricing.",
                highlights = listOf(
                    "HMRC Digital Platform Reporting: like EU DAC7, platforms facilitating paid goods/services may have to report sellers meeting ≥30 transactions or ~£1,700/year (€2,000).",
                    "Product Safety: comply with UK product safety rules (UKCA/CE transition) and remove OPSS-recalled products."
                ),
                reference = "CRA 2015 · DMCC 2024 · HMRC"
            )
        ),
        billingClauses = listOf(
            EuPolicyClause(
                heading = "Lemon Squeezy Billing (UK VAT)",
                body = "Lemon Squeezy acts as Merchant of Record for digital platform fees (Pro plans, boosts, ad invoices) and calculates/remits UK VAT to HMRC. Digital boosts delivered immediately require explicit waiver acknowledgement of the 14-day cancellation right.",
                reference = "Merchant of Record · UK VAT"
            ),
            EuPolicyClause(
                heading = "Physical P2P Payments & FCA Rules",
                body = "Do NOT route physical item sales through Lemon Squeezy or hold buyer money in your own bank account. Keep pickup payments direct, or use an FCA-regulated marketplace PSP under UK Payment Services Regulations 2017.",
                reference = "PSRs 2017 · FCA"
            ),
            sharedBillingSecretsNote()
        ),
        checklist = listOf(
            EuChecklistItem("uk_ico", "Register with the UK ICO", "Pay annual data protection fee and list ICO number in Privacy Policy.", "Legal / Operator"),
            EuChecklistItem("uk_osa", "Complete OSA Risk Assessments", "Document illegal content, fraud, and children's safety risk assessments per Ofcom codes.", "Trust & Safety"),
            EuChecklistItem("uk_dmcc", "Check DMCC Pricing & Reviews", "Show total VAT-inclusive fees upfront and keep Verified reviews order-linked.", "Product"),
            EuChecklistItem("uk_hmrc", "Confirm HMRC Platform Reporting", "Review with a UK accountant before adding in-app payment collection.", "Tax / Finance"),
            EuChecklistItem("uk_ls", "Connect Lemon Squeezy (UK VAT)", "Configure UK VAT & server-side webhooks; verify Google Play UK billing rules.", "Backend")
        ),
        shortConsumerHint = "UK Rights: Private (P2P) sales exclude statutory 14-day cancellation; Business traders must honor Consumer Rights Act 2015.",
        shortSellerHint = "UK Seller Guidelines: No illegal, counterfeit, restricted bladed/age-gated, or recalled items. Business traders must display total pricing & return terms."
    )

    private fun usBundle() = RegionalPolicyBundle(
        jurisdiction = ComplianceJurisdiction.US,
        disclaimerBanner = "US Template Notice: Replace [TODO] entity, registered agent, and DMCA Agent details and review with US counsel covering your target states (including California).",
        imprintClauses = listOf(
            EuPolicyClause(
                heading = "Business Operator & Legal Agent",
                body = "Operated by $OPERATOR_NAME, mailing address: $OPERATOR_ADDR.",
                highlights = listOf(
                    "State of Incorporation / Registration: [TODO: e.g., Delaware LLC / Inc.]",
                    "DMCA Designated Copyright Agent (17 U.S.C. § 512): $DMCA_AGENT_EMAIL",
                    "Privacy & CCPA Requests: $DPO_EMAIL · General Support: $SUPPORT_EMAIL"
                ),
                reference = "US Corporate & DMCA Disclosures"
            )
        ),
        privacyClauses = listOf(
            EuPolicyClause(
                heading = "CCPA/CPRA & Multi-State Privacy Rights",
                body = "Residents of California, Virginia, Colorado, Connecticut, Texas, Oregon, Utah, and other US states with comprehensive privacy laws have strong rights over their personal information.",
                highlights = listOf(
                    "Right to Know / Access & Portability: export a JSON copy of your profile, listings, and preferences anytime.",
                    "Right to Delete & Correct: delete your account in Seller Studio or edit profile fields directly.",
                    "Right to Opt Out of \"Sale\" or \"Sharing\" for Cross-Context Behavioral Ads: use the dedicated toggle in Consent & Data.",
                    "Right to Non-Discrimination: exercising privacy rights never penalizes your account or listing prices.",
                    "Sensitive Data & Location: public listings round GPS coordinates to ~1.1 km; exact coordinates remain private."
                ),
                reference = "CCPA/CPRA · State Privacy Acts"
            ),
            EuPolicyClause(
                heading = "Children's Privacy (COPPA)",
                body = "LocalTrust is not directed to children under 13. We do not knowingly collect personal information from children under 13 and will promptly delete any such account if notified.",
                reference = "COPPA (15 U.S.C. § 6501)"
            ),
            sharedAiClause("FTC AI & Privacy Transparency")
        ),
        cookieClauses = listOf(
            EuPolicyClause(
                heading = "US Cookies, Tracking & Do Not Sell / Share",
                body = "Unlike EU strict opt-in rules, most US states operate on a transparent notice + opt-out model—while honoring Global Privacy Control (GPC) browser/platform opt-out signals where applicable.",
                highlights = listOf(
                    "Strictly Necessary Storage (Always On): auth session, App Check security, drafts, and opt-out record.",
                    "Do Not Sell or Share Opt-Out: turn ON in Consent & Data to block any future cross-context ad sharing.",
                    "Optional Analytics & Marketing: kept OFF by default in LocalTrust."
                ),
                reference = "CPRA § 1798.120 · GPC"
            )
        ),
        termsClauses = listOf(
            EuPolicyClause(
                heading = "Intermediary Role, Section 230 & Liability Limits",
                body = "LocalTrust is a local classifieds platform connecting buyers and sellers. User-submitted listings and messages are third-party content (47 U.S.C. § 230). Sellers are solely responsible for listing legality, authenticity, and fulfillment.",
                reference = "47 U.S.C. § 230"
            ),
            EuPolicyClause(
                heading = "Prohibited Items & Arbitration Notice",
                body = "Strictly prohibited: firearms/ammunition/explosives, illegal drugs, counterfeit goods, stolen property, recalled items (CPSC), hazardous materials, and scams. Review dispute/arbitration & class-action clauses with US counsel before launch.",
                reference = "US Marketplace Terms"
            )
        ),
        safetyClauses = listOf(
            EuPolicyClause(
                heading = "DMCA Notice-and-Takedown (17 U.S.C. § 512)",
                body = "Copyright owners may send written takedown notices identifying the copyrighted work, exact listing URL/ID, good-faith statement, and signature to $DMCA_AGENT_EMAIL. Register your designated agent with the U.S. Copyright Office to preserve safe harbor.",
                reference = "DMCA § 512"
            ),
            EuPolicyClause(
                heading = "FTC Truth-in-Advertising & Fake Review Ban",
                body = "Sponsored ads and boosted listings must be clearly labeled (\"SPONSORED\" / \"Featured\") under FTC Endorsement Guides. Suppressing negative reviews, posting fake reviews, or hiding mandatory fees violates the FTC Act and Consumer Review Rule.",
                reference = "FTC Act § 5 · 16 CFR Part 465"
            )
        ),
        consumerTaxClauses = listOf(
            EuPolicyClause(
                heading = "INFORM Consumers Act & High-Volume Sellers",
                body = "If an online marketplace processes payments for third-party sellers of NEW consumer products, federal law requires verifying identity/bank/tax ID for sellers with ≥200 discrete sales AND ≥$5,000 gross in any 12-month period, and displaying seller contact info above $20,000.",
                reference = "INFORM Consumers Act"
            ),
            EuPolicyClause(
                heading = "IRS Form 1099-K & CPSC Product Safety",
                body = "Marketplaces settling third-party seller payments face federal/state Form 1099-K reporting obligations (verify current federal/state thresholds with a CPA). Recalled or dangerous items flagged by CPSC (cpsc.gov) must be removed promptly.",
                reference = "IRS 1099-K · CPSA"
            )
        ),
        billingClauses = listOf(
            EuPolicyClause(
                heading = "Lemon Squeezy Billing (US Sales Tax)",
                body = "Lemon Squeezy acts as Merchant of Record for digital platform fees (Pro plans, boosts, ad campaigns) and handles US state/local sales tax calculation, filing, invoices, refunds, and chargebacks.",
                reference = "Merchant of Record · US Sales Tax"
            ),
            EuPolicyClause(
                heading = "Physical P2P Payments & Money Transmitter Rules",
                body = "Do NOT collect or hold funds from physical P2P sales inside Lemon Squeezy or your corporate bank account—that can trigger FinCEN MSB registration and state Money Transmitter Licensing across dozens of states. Use direct pickup payment or a licensed PSP (Stripe Connect, PayPal, etc.).",
                reference = "FinCEN · State MTL Laws"
            ),
            sharedBillingSecretsNote()
        ),
        checklist = listOf(
            EuChecklistItem("us_dmca", "Register DMCA Designated Agent", "File designation on copyright.gov (small statutory fee) and list agent email.", "Legal"),
            EuChecklistItem("us_ccpa", "Verify State Privacy & Opt-Out Links", "Publish CCPA/state notices, Honor GPC, and ensure deletion & export flows work.", "Legal / Product"),
            EuChecklistItem("us_ftc", "Audit Ad Labels & Review Rule", "Keep \"SPONSORED\" labels prominent and order-verified reviews unmanipulated.", "Product"),
            EuChecklistItem("us_inform", "Check INFORM Act & 1099-K Scope", "Confirm exemptions for pure classifieds vs. obligations if adding online checkout.", "Tax / Legal"),
            EuChecklistItem("us_play", "Verify Google Play US Billing Policy", "Confirm approved billing path for digital Pro plans/boosts inside the Android app.", "Release Manager")
        ),
        shortConsumerHint = "US Notice: Private sales are typically 'as-is' unless agreed otherwise. Verify items before paying in person and report counterfeit or recalled goods.",
        shortSellerHint = "US Seller Guidelines: No firearms, illegal drugs, stolen, counterfeit, or CPSC-recalled items. Disclose commercial seller status and accurate item condition."
    )

    private fun canadaBundle() = RegionalPolicyBundle(
        jurisdiction = ComplianceJurisdiction.CANADA,
        disclaimerBanner = "Canada Template Notice: Replace [TODO] fields and ensure French translations are available if serving Quebec (Bill 96 / Law 25).",
        imprintClauses = listOf(
            EuPolicyClause(
                heading = "Operator & Privacy Officer Contact",
                body = "Operated by $OPERATOR_NAME at $OPERATOR_ADDR. Privacy Officer (required under PIPEDA & Quebec Law 25): $DPO_EMAIL.",
                highlights = listOf("Support: $SUPPORT_EMAIL", "Safety & Reports: $SAFETY_EMAIL"),
                reference = "PIPEDA · Quebec Law 25"
            )
        ),
        privacyClauses = listOf(
            EuPolicyClause(
                heading = "PIPEDA, Quebec Law 25 & Provincial PIPA",
                body = "Personal data is collected for identified marketplace purposes with meaningful consent. Quebec Law 25 requires Privacy-by-Default settings (analytics/tracking OFF by default), French notices, and Privacy Impact Assessments for cross-border transfers.",
                highlights = listOf("Oversight: Office of the Privacy Commissioner of Canada (OPC) and Commission d'accès à l'information (Quebec)."),
                reference = "PIPEDA · Law 25 · PIPA"
            ),
            sharedAiClause("Canadian Privacy Transparency")
        ),
        cookieClauses = listOf(
            EuPolicyClause(
                heading = "Cookies, Tracking & CASL Messaging Rules",
                body = "Under Quebec Law 25, profiling/tracking/analytics technologies must be deactivated by default until the user opts in. Under CASL, commercial emails/push promotions require express consent and an instant unsubscribe option.",
                reference = "Law 25 · CASL"
            )
        ),
        termsClauses = listOf(
            EuPolicyClause(
                heading = "Marketplace Role & Prohibited Items",
                body = "LocalTrust connects Canadian buyers and sellers as an intermediary. Prohibited items include illegal substances, weapons/prohibited firearms, counterfeit goods, stolen property, and Health Canada recalled products.",
                reference = "Canadian Marketplace Terms"
            )
        ),
        safetyClauses = listOf(
            EuPolicyClause(
                heading = "Competition Act: Drip Pricing & Fake Reviews",
                body = "All-in pricing must show mandatory platform fees upfront (no hidden drip pricing). Sponsored listings and ads must be clearly distinguished from organic listings.",
                reference = "Competition Act"
            )
        ),
        consumerTaxClauses = listOf(
            EuPolicyClause(
                heading = "Tax Reporting (Part XX) & Product Safety (CCPSA)",
                body = "Canada's Income Tax Act Part XX (DAC7-equivalent) requires qualifying platform operators facilitating paid sales to report high-volume sellers (≥30 sales or CA$2,800/yr). Check Health Canada recalls for unsafe consumer goods.",
                reference = "ITA Part XX · CCPSA"
            )
        ),
        billingClauses = listOf(
            EuPolicyClause(
                heading = "Lemon Squeezy Billing (GST / HST / QST)",
                body = "Lemon Squeezy handles Merchant of Record billing, invoicing, and Canadian federal/provincial sales taxes (GST/HST/PST/QST) for digital platform fees only.",
                reference = "Merchant of Record · CA Tax"
            ),
            EuPolicyClause(
                heading = "Physical P2P Payments & RPAA",
                body = "Keep physical item payments direct at meetup or use a licensed PSP registered under Canada's Retail Payment Activities Act (RPAA) supervised by the Bank of Canada.",
                reference = "RPAA · Bank of Canada"
            ),
            sharedBillingSecretsNote()
        ),
        checklist = listOf(
            EuChecklistItem("ca_quebec", "Quebec Law 25 & French Readiness", "Provide French policy wording if open in Quebec and keep optional trackers OFF by default.", "Legal"),
            EuChecklistItem("ca_casl", "CASL Consent & Unsubscribe", "Capture opt-in consent before any promotional email/notification campaigns.", "Marketing"),
            EuChecklistItem("ca_tax", "Review Part XX Tax Scope", "Confirm reporting obligations before adding online P2P checkout.", "Tax"),
            EuChecklistItem("ca_ls", "Connect Lemon Squeezy (GST/HST)", "Enable Canadian tax registrations & backend webhooks.", "Backend")
        ),
        shortConsumerHint = "Canada Notice: Provincial consumer protection laws apply mainly to Business sellers; private P2P sales are usually final.",
        shortSellerHint = "Canada Seller Guidelines: Show honest condition & all-in pricing. No prohibited, counterfeit, or Health Canada recalled goods."
    )

    private fun australiaBundle() = RegionalPolicyBundle(
        jurisdiction = ComplianceJurisdiction.AUSTRALIA,
        disclaimerBanner = "Australia/NZ Template Notice: Replace [TODO] fields and include ABN/ACN details where trading commercially.",
        imprintClauses = listOf(
            EuPolicyClause(
                heading = "Operator Identity (Australia / NZ)",
                body = "Operated by $OPERATOR_NAME ($OPERATOR_ADDR). ABN/ACN: [TODO: Business Number]. Contact: $SUPPORT_EMAIL · Privacy: $DPO_EMAIL.",
                reference = "Australian Business Notice"
            )
        ),
        privacyClauses = listOf(
            EuPolicyClause(
                heading = "Privacy Act 1988 (APPs) & NZ Privacy Act 2020",
                body = "LocalTrust adheres to the Australian Privacy Principles (collection limitation, transparent notice, access/correction, security, and cross-border disclosure) and NZ Information Privacy Principles.",
                highlights = listOf("Supervisory Authorities: OAIC (oaic.gov.au) in Australia; Office of the Privacy Commissioner in New Zealand."),
                reference = "APPs · NZ Privacy Act"
            ),
            sharedAiClause("APP 1 / APP 5 Transparency")
        ),
        cookieClauses = listOf(
            EuPolicyClause(
                heading = "Local Storage, Analytics & Spam Act 2003",
                body = "Strictly necessary app storage runs for login and drafts. Optional analytics/marketing remain OFF by default and commercial electronic messages require consent plus a working unsubscribe mechanism.",
                reference = "APPs · Spam Act 2003"
            )
        ),
        termsClauses = listOf(
            EuPolicyClause(
                heading = "Intermediary Role & Prohibited Goods",
                body = "No weapons, illegal substances, counterfeit goods, stolen items, or ACCC/Product Safety Australia recalled goods.",
                reference = "AU/NZ Marketplace Rules"
            )
        ),
        safetyClauses = listOf(
            EuPolicyClause(
                heading = "eSafety Online Safety Act & Scam Prevention",
                body = "Report unlawful, abusive, or scam listings immediately via in-app controls or $SAFETY_EMAIL. Sponsored listings are labeled clearly to comply with ACCC misleading-conduct rules.",
                reference = "Online Safety Act 2021 (Cth)"
            )
        ),
        consumerTaxClauses = listOf(
            EuPolicyClause(
                heading = "Australian Consumer Law (ACL) & SERR",
                body = "ACL statutory guarantees (acceptable quality, fit for purpose) apply to sales by commercial businesses/traders—not private one-off household sales. Platforms processing paid transactions must also evaluate ATO Sharing Economy Reporting Regime (SERR) obligations.",
                reference = "ACL · ATO SERR"
            )
        ),
        billingClauses = listOf(
            EuPolicyClause(
                heading = "Lemon Squeezy Billing (AU/NZ GST)",
                body = "Lemon Squeezy acts as Merchant of Record for digital fees, applying 10% Australian GST (or 15% NZ GST) and issuing tax invoices.",
                reference = "Merchant of Record · GST"
            ),
            EuPolicyClause(
                heading = "Physical P2P Payments",
                body = "Keep pickup payments direct or use a licensed AU/NZ marketplace PSP complying with ASIC and AUSTRAC obligations.",
                reference = "ASIC · AUSTRAC"
            ),
            sharedBillingSecretsNote()
        ),
        checklist = listOf(
            EuChecklistItem("au_abn", "Add ABN/ACN & OAIC Contact", "Populate business identity and Australian privacy complaint contact.", "Legal"),
            EuChecklistItem("au_acl", "Display Business vs Private Seller Clearly", "Ensure ACL guarantees are distinguished from private sales.", "Product"),
            EuChecklistItem("au_serr", "Review ATO SERR Applicability", "Confirm whether classifieds-only mode is exempt.", "Tax"),
            EuChecklistItem("au_ls", "Configure Lemon Squeezy GST", "Verify AU/NZ GST settings and backend webhooks.", "Backend")
        ),
        shortConsumerHint = "AU/NZ Notice: ACL / Consumer Guarantees Act protections apply to Business traders, not private one-off sales.",
        shortSellerHint = "AU/NZ Seller Guidelines: Do not list illegal, counterfeit, or ACCC-recalled goods. Commercial sellers must follow ACL guarantees."
    )

    private fun switzerlandBundle() = RegionalPolicyBundle(
        jurisdiction = ComplianceJurisdiction.SWITZERLAND,
        disclaimerBanner = "Switzerland Template Notice: Switzerland is outside the EU/EEA; revFADP (revised DSG) and Swiss UCA Impressum rules apply.",
        imprintClauses = listOf(
            EuPolicyClause(
                heading = "Swiss Impressum (UCA Art. 3(1)(s))",
                body = "Operated by $OPERATOR_NAME ($OPERATOR_ADDR). UID/Commercial Register: [TODO: CHE-XXX.XXX.XXX]. Email: $SUPPORT_EMAIL.",
                reference = "UCA Art. 3(1)(s)"
            )
        ),
        privacyClauses = listOf(
            EuPolicyClause(
                heading = "Swiss revFADP (Revised Federal Act on Data Protection)",
                body = "Transparent processing, purpose limitation, profiling disclosures, and access/deletion/portability rights apply. Oversight: Federal Data Protection and Information Commissioner (FDPIC).",
                reference = "revFADP (DSG)"
            ),
            sharedAiClause("revFADP Art. 19")
        ),
        cookieClauses = listOf(
            EuPolicyClause(
                heading = "Swiss Cookies & Local Storage (TCA Art. 45c)",
                body = "Inform users about stored data and purpose and allow refusal/opt-out. Optional analytics and marketing stay OFF by default.",
                reference = "TCA Art. 45c · revFADP"
            )
        ),
        termsClauses = listOf(
            EuPolicyClause(
                heading = "Marketplace Role & Prohibited Goods",
                body = "Intermediary platform governed by Swiss Code of Obligations. Illegal, counterfeit, weapon, drug, and recalled items are prohibited.",
                reference = "Swiss CO"
            )
        ),
        safetyClauses = listOf(
            EuPolicyClause(
                heading = "Notice, Appeals & Ad Labeling",
                body = "Paid advertisements are marked \"SPONSORED\". Report unlawful or fraudulent listings via Report controls or $SAFETY_EMAIL.",
                reference = "UCA Fairness Rules"
            )
        ),
        consumerTaxClauses = listOf(
            EuPolicyClause(
                heading = "Swiss Consumer & Price Indication Rules",
                body = "Prices displayed to consumers must be total prices including mandatory fees/VAT (Price Indication Ordinance — PBV). Private sales generally follow \"sold as seen\" subject to warranty waivers allowed by law.",
                reference = "PBV · Swiss CO"
            )
        ),
        billingClauses = listOf(
            EuPolicyClause(
                heading = "Lemon Squeezy Billing (Swiss VAT)",
                body = "Lemon Squeezy manages digital platform fee checkout, invoicing, and applicable Swiss VAT (MWST/TVA).",
                reference = "Merchant of Record · CH VAT"
            ),
            EuPolicyClause(
                heading = "Physical P2P Payments & FINMA",
                body = "Do not pool buyer funds for physical goods without FINMA authorization/partnering with a licensed Swiss payment provider.",
                reference = "FINMA"
            ),
            sharedBillingSecretsNote()
        ),
        checklist = listOf(
            EuChecklistItem("ch_uid", "Add Swiss UID & Impressum", "Replace [TODO] fields with entity address and email.", "Legal"),
            EuChecklistItem("ch_pbv", "Check PBV Total Pricing", "Ensure CHF prices include mandatory digital fees.", "Product"),
            EuChecklistItem("ch_ls", "Verify Lemon Squeezy CH VAT", "Enable Swiss VAT handling via server-side integration.", "Backend")
        ),
        shortConsumerHint = "Switzerland Notice: Total prices include mandatory fees (PBV). Confirm warranty terms directly with the seller.",
        shortSellerHint = "Switzerland Seller Guidelines: Quote clear CHF total prices and never list illegal, counterfeit, or unsafe items."
    )

    private fun singaporeBundle() = RegionalPolicyBundle(
        jurisdiction = ComplianceJurisdiction.SINGAPORE,
        disclaimerBanner = "Singapore Template Notice: Replace [TODO] ACRA UEN and DPO contact details before launch.",
        imprintClauses = listOf(
            EuPolicyClause(
                heading = "Operator & DPO Contact",
                body = "Operated by $OPERATOR_NAME ($OPERATOR_ADDR). ACRA UEN: [TODO: UEN]. Designated Data Protection Officer (DPO): $DPO_EMAIL.",
                reference = "PDPA · Business Registration"
            )
        ),
        privacyClauses = listOf(
            EuPolicyClause(
                heading = "Personal Data Protection Act (PDPA)",
                body = "We collect, use, and disclose personal data with consent for clear marketplace purposes, protect it securely, and support access/correction requests via $DPO_EMAIL. Oversight: PDPC Singapore.",
                reference = "SG PDPA 2012"
            ),
            sharedAiClause("PDPC AI Guidelines")
        ),
        cookieClauses = listOf(
            EuPolicyClause(
                heading = "Cookies, Consent & Spam / DNC Rules",
                body = "Optional analytics and marketing remain OFF by default. Never send unsolicited telemarketing SMS/calls without checking Singapore's Do Not Call (DNC) Registry.",
                reference = "PDPA · Spam Control Act · DNC"
            )
        ),
        termsClauses = listOf(
            EuPolicyClause(
                heading = "Prohibited Items & Scam Prevention",
                body = "Strictly prohibited: controlled drugs, vapes/e-vaporisers, counterfeit goods, weapons, stolen goods, and advance-fee scams. Meet in public places and verify items before PayNow/cash payment.",
                reference = "SG Marketplace Rules"
            )
        ),
        safetyClauses = listOf(
            EuPolicyClause(
                heading = "Online Safety & Anti-Scam Notice",
                body = "Report scams or egregious harmful content via Report controls or $SAFETY_EMAIL. Sponsored listings are labeled clearly.",
                reference = "Online Safety Act"
            )
        ),
        consumerTaxClauses = listOf(
            EuPolicyClause(
                heading = "CPFTA & E-Commerce Marketplace Guidance",
                body = "Commercial traders must avoid unfair practices under the Consumer Protection (Fair Trading) Act (CPFTA) and accurately represent item condition, price, and seller identity.",
                reference = "CPFTA · CCCS"
            )
        ),
        billingClauses = listOf(
            EuPolicyClause(
                heading = "Lemon Squeezy Billing (Singapore GST)",
                body = "Lemon Squeezy processes digital platform fee billing and applicable Singapore GST (9%) for overseas digital services.",
                reference = "Merchant of Record · SG GST"
            ),
            EuPolicyClause(
                heading = "Physical P2P Payments & MAS PSA",
                body = "Holding third-party P2P funds triggers licensing under the MAS Payment Services Act (PSA). Keep pickup payments direct (e.g., PayNow / cash) or use an MAS-licensed PSP.",
                reference = "MAS PSA"
            ),
            sharedBillingSecretsNote()
        ),
        checklist = listOf(
            EuChecklistItem("sg_dpo", "Publish DPO Business Contact", "Mandatory under Singapore PDPA.", "Legal"),
            EuChecklistItem("sg_scam", "Maintain Scam Reporting Queue", "Respond swiftly to scam/phishing reports and prohibited vape/controlled listings.", "Trust & Safety"),
            EuChecklistItem("sg_ls", "Configure Lemon Squeezy SG GST", "Enable GST billing & backend webhooks.", "Backend")
        ),
        shortConsumerHint = "Singapore Notice: Always inspect items before paying via PayNow or cash. Report suspected scams immediately.",
        shortSellerHint = "Singapore Seller Guidelines: No vapes/e-vaporisers, controlled items, counterfeits, or misleading prices."
    )

    private fun malaysiaBundle() = RegionalPolicyBundle(
        jurisdiction = ComplianceJurisdiction.MALAYSIA,
        disclaimerBanner = "Malaysia Template Notice: PDPA 2010 (2024 Amendments) expects dual-language (English & Bahasa Malaysia) privacy notices and appointed DPO contacts.",
        imprintClauses = listOf(
            EuPolicyClause(
                heading = "Operator & DPO Details",
                body = "Operated by $OPERATOR_NAME ($OPERATOR_ADDR). SSM Registration: [TODO: SSM Number]. DPO: $DPO_EMAIL · Support: $SUPPORT_EMAIL.",
                reference = "Consumer Protection (Electronic Trade) Regs"
            )
        ),
        privacyClauses = listOf(
            EuPolicyClause(
                heading = "PDPA 2010 & 2024 Amendments",
                body = "Personal data for commercial transactions is processed under the 7 PDPA Principles (General, Notice & Choice, Disclosure, Security, Retention, Data Integrity, Access). 2024 amendments introduce mandatory breach notification, data portability rights, and DPO appointment thresholds.",
                reference = "MY PDPA 2010 (Act 709)"
            ),
            sharedAiClause("PDPA Notice & Choice")
        ),
        cookieClauses = listOf(
            EuPolicyClause(
                heading = "Cookies & Consent Notice",
                body = "Provide clear notice and choice before collecting non-essential analytics or marketing identifiers. Optional toggles stay OFF by default in LocalTrust.",
                reference = "PDPA Notice & Choice"
            )
        ),
        termsClauses = listOf(
            EuPolicyClause(
                heading = "Prohibited Content & Marketplace Terms",
                body = "Prohibited: illegal drugs, weapons, counterfeits, pirated media, and content violating Malaysia's Communications and Multimedia Act 1998 (CMA).",
                reference = "CMA 1998"
            )
        ),
        safetyClauses = listOf(
            EuPolicyClause(
                heading = "Reporting & Content Moderation",
                body = "Report scams, hate speech, or prohibited goods via in-app Report buttons or $SAFETY_EMAIL. Ads and boosts are clearly labeled.",
                reference = "MCMC / Safety Guidelines"
            )
        ),
        consumerTaxClauses = listOf(
            EuPolicyClause(
                heading = "Electronic Trade Transactions & LHDN",
                body = "Commercial online sellers must disclose business name, registration, email/phone, full price (including taxes/delivery), and delivery terms. Verify SST/STLV and LHDN e-Invoicing rules with a Malaysian tax advisor.",
                reference = "CPA 1999 · LHDN"
            )
        ),
        billingClauses = listOf(
            EuPolicyClause(
                heading = "Lemon Squeezy Billing (Malaysia Tax)",
                body = "Lemon Squeezy handles Merchant of Record checkout and applicable Malaysian digital Service Tax (SToDS) on platform plans, boosts, and ad fees.",
                reference = "Merchant of Record · SToDS"
            ),
            EuPolicyClause(
                heading = "Physical P2P Payments & BNM",
                body = "Do not hold buyer funds in personal/corporate accounts without Bank Negara Malaysia (BNM) e-money/payment licensing. Keep pickup payments direct (e.g., DuitNow QR / cash).",
                reference = "BNM FSA / IFSA"
            ),
            sharedBillingSecretsNote()
        ),
        checklist = listOf(
            EuChecklistItem("my_bm", "Add Bahasa Malaysia Privacy Notice", "PDPA requires English & BM versions for Malaysian users.", "Legal"),
            EuChecklistItem("my_dpo", "Appoint DPO & Breach Plan", "Meet PDPA 2024 Amendment DPO & breach notification duties.", "Legal / Security"),
            EuChecklistItem("my_ls", "Verify Lemon Squeezy SToDS", "Confirm Malaysia digital tax settings on backend checkout.", "Backend")
        ),
        shortConsumerHint = "Malaysia Notice: Verify item condition before paying directly via DuitNow or cash. Commercial traders must state full prices & terms.",
        shortSellerHint = "Malaysia Seller Guidelines: Include honest pricing, condition, and contact info. No illegal, counterfeit, or CMA-prohibited items."
    )

    private fun indiaBundle() = RegionalPolicyBundle(
        jurisdiction = ComplianceJurisdiction.INDIA,
        disclaimerBanner = "India Template Notice: Replace [TODO] Grievance Officer & corporate details — Indian IT Rules 2021 require a resident Grievance Officer with strict response timelines.",
        imprintClauses = listOf(
            EuPolicyClause(
                heading = "Operator & Mandatory Grievance Officer",
                body = "Operated by $OPERATOR_NAME ($OPERATOR_ADDR). CIN / GSTIN: [TODO: Corporate & Tax ID].",
                highlights = listOf(
                    "Grievance Officer (IT Rules 2021 & E-Commerce Rules): $GRIEVANCE_OFFICER",
                    "Acknowledgment timeline: within 24 hours · Resolution timeline: within 15 days.",
                    "Support: $SUPPORT_EMAIL · Privacy/Data Fiduciary: $DPO_EMAIL"
                ),
                reference = "IT Rules 2021 · CPA E-Commerce Rules"
            )
        ),
        privacyClauses = listOf(
            EuPolicyClause(
                heading = "Digital Personal Data Protection Act (DPDP Act 2023)",
                body = "LocalTrust processes digital personal data based on free, specific, informed, unconditional consent or legitimate uses, with clear notice, correction, erasure, grievance redressal, and nomination rights.",
                highlights = listOf(
                    "Children (<18): verifiable parental consent required before processing children's data; no behavioral tracking of minors.",
                    "Oversight: Data Protection Board of India (DPBI)."
                ),
                reference = "DPDP Act 2023"
            ),
            sharedAiClause("DPDP Notice Transparency")
        ),
        cookieClauses = listOf(
            EuPolicyClause(
                heading = "Consent Notice & Optional Storage",
                body = "Under the DPDP Act 2023, non-essential analytics and marketing trackers stay OFF by default until explicit consent is given. Withdrawing consent is as easy as granting it.",
                reference = "DPDP Act § 6"
            )
        ),
        termsClauses = listOf(
            EuPolicyClause(
                heading = "Intermediary Safe Harbour & Prohibited Items",
                body = "Users must not post obscene, defamatory, infringing, counterfeit, banned, weapon, drug, or fraudulent listings under IT Rules Rule 3(1)(b).",
                reference = "IT Act § 79 · IT Rules 2021"
            )
        ),
        safetyClauses = listOf(
            EuPolicyClause(
                heading = "Grievance Redressal & Takedown Timelines",
                body = "Report illegal or infringing listings via Report buttons or directly to the Grievance Officer. Respond to user complaints within 24 hours/15 days and lawful government/court orders within statutory timelines.",
                reference = "IT Rules Rule 3(2)"
            )
        ),
        consumerTaxClauses = listOf(
            EuPolicyClause(
                heading = "E-Commerce Rules 2020 & GST/TCS",
                body = "Commercial marketplace sellers should show country of origin, total price breakup, return/refund policy, and warranty details. If facilitating paid sales, check GST TCS (Section 52 CGST Act) and Income Tax Section 194-O TDS.",
                reference = "CPA E-Commerce Rules · GST"
            )
        ),
        billingClauses = listOf(
            EuPolicyClause(
                heading = "Lemon Squeezy Billing (India GST / OIDAR)",
                body = "Lemon Squeezy acts as Merchant of Record for digital platform fees, calculating applicable India GST (18% on OIDAR/digital SaaS) and issuing receipts. Check RBI recurring e-mandate / card tokenization rules for INR subscriptions.",
                reference = "Merchant of Record · IN GST"
            ),
            EuPolicyClause(
                heading = "Physical P2P Payments & RBI Guidelines",
                body = "Do NOT collect or settle buyer-to-seller funds without an RBI-authorized Payment Aggregator (PA/PG). Keep pickup exchanges direct (UPI / cash) at public safe zones.",
                reference = "RBI PA/PG Guidelines"
            ),
            sharedBillingSecretsNote()
        ),
        checklist = listOf(
            EuChecklistItem("in_grievance", "Appoint India Grievance Officer", "Publish name, email, phone, and 24h/15d SLA.", "Legal / Ops"),
            EuChecklistItem("in_dpdp", "DPDP Consent & Under-18 Notice", "Maintain clear consent notice, withdrawal, and erasure paths.", "Legal / Product"),
            EuChecklistItem("in_gst", "Check GST / TCS / 194-O Scope", "Verify tax advisor guidance before enabling online P2P checkout.", "Tax"),
            EuChecklistItem("in_ls", "Verify Lemon Squeezy INR / GST", "Confirm cross-border card/UPI & OIDAR GST behavior.", "Backend")
        ),
        shortConsumerHint = "India Notice: Inspect items before paying directly via UPI or cash. Contact the Grievance Officer for unresolved listing complaints.",
        shortSellerHint = "India Seller Guidelines: Commercial sellers must state honest pricing & country of origin. No prohibited, infringing, or IT Rules-banned listings."
    )

    private fun globalBundle() = RegionalPolicyBundle(
        jurisdiction = ComplianceJurisdiction.GLOBAL,
        disclaimerBanner = "Global Baseline Template: Always verify specific privacy, consumer protection, tax, and payment-licensing rules in each country where you launch.",
        imprintClauses = listOf(
            EuPolicyClause(
                heading = "Operator Identity & Support",
                body = "Operated by $OPERATOR_NAME ($OPERATOR_ADDR). Support: $SUPPORT_EMAIL · Privacy: $DPO_EMAIL · Safety: $SAFETY_EMAIL.",
                reference = "Global Transparency Notice"
            )
        ),
        privacyClauses = listOf(
            EuPolicyClause(
                heading = "Baseline Global Privacy Principles",
                body = "We collect only data needed for local classifieds, round public GPS coordinates to ~1.1 km, support portable JSON export and account deletion, and disclose third-party cloud/AI processors. Approximate country-level region signals may be used internally for buyer safety and cross-border transparency.",
                reference = "Fair Information Practices"
            ),
            sharedAiClause("AI Feature Transparency")
        ),
        cookieClauses = listOf(
            EuPolicyClause(
                heading = "Cookies & Local Storage Notice",
                body = "Strictly necessary device storage powers login, drafts, and safety. Optional analytics and marketing SDKs remain OFF by default until you turn them on.",
                reference = "Global Consent Standard"
            )
        ),
        termsClauses = EuComplianceContent.termsClauses,
        safetyClauses = listOf(
            EuPolicyClause(
                heading = "Illegal Content Reporting & Ad Labeling",
                body = "Use Report controls or email $SAFETY_EMAIL for illegal, counterfeit, unsafe, or fraudulent listings. Paid placements are clearly labeled \"SPONSORED\" or \"Featured\".",
                reference = "Trust & Safety Baseline"
            )
        ),
        consumerTaxClauses = listOf(
            EuPolicyClause(
                heading = "Local Consumer, Safety & Tax Laws",
                body = "Private (P2P) vs. commercial seller obligations vary by country. Commercial sellers must follow applicable local tax, warranty, price transparency, and product-recall laws.",
                reference = "Local Laws Apply"
            )
        ),
        billingClauses = listOf(
            EuPolicyClause(
                heading = "Lemon Squeezy Global Merchant of Record",
                body = "Lemon Squeezy manages global digital platform fee billing (Pro plans, boosts, ad campaigns), local VAT/GST/sales tax calculation, invoicing, refunds, and chargebacks.",
                reference = "Global MoR Model"
            ),
            EuPolicyClause(
                heading = "Physical P2P Payments",
                body = "Keep physical item payments direct at pickup or integrate a locally licensed marketplace payment provider—never route physical P2P goods through Lemon Squeezy.",
                reference = "Payment Licensing Notice"
            ),
            sharedBillingSecretsNote()
        ),
        checklist = EuComplianceContent.launchChecklist,
        shortConsumerHint = "Notice: Consumer & return rights depend on your country and whether the seller is Private or Business. Inspect before paying in person.",
        shortSellerHint = "Seller Guidelines: Never post illegal, counterfeit, unsafe, or recalled items. Follow your local consumer & tax rules."
    )
}

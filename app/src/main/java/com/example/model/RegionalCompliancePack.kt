package com.example.model

enum class CookieConsentMode(val label: String) {
    OPT_IN_STRICT("Strict Opt-In Required"),
    OPT_OUT_DO_NOT_SELL("Opt-Out & GPC Honored"),
    NOTICE_AND_CONSENT("Notice & Choice")
}

enum class ComplianceJurisdiction(
    val shortLabel: String,
    val displayName: String,
    val flagEmoji: String,
    val primaryLaws: String,
    val cookieLawLabel: String,
    val cookieConsentMode: CookieConsentMode,
    val safetyLawLabel: String,
    val taxLabel: String,
    val p2pPaymentLawLabel: String,
    val privacyShortLink: String,
    val safetyShortLink: String,
    val billingShortLink: String,
    val hasDoNotSellOptOut: Boolean = false
) {
    EU_EEA(
        shortLabel = "EU / EEA",
        displayName = "European Union & EEA",
        flagEmoji = "🇪🇺",
        primaryLaws = "GDPR · DSA · ePrivacy · CRD · DAC7 · GPSR · AI Act",
        cookieLawLabel = "ePrivacy Directive & GDPR Art. 6(1)(a)",
        cookieConsentMode = CookieConsentMode.OPT_IN_STRICT,
        safetyLawLabel = "DSA",
        taxLabel = "EU VAT (OSS & B2B Reverse Charge)",
        p2pPaymentLawLabel = "EU PSD2 (Directive (EU) 2015/2366)",
        privacyShortLink = "GDPR Privacy",
        safetyShortLink = "DSA",
        billingShortLink = "EU Billing"
    ),
    UK(
        shortLabel = "UK",
        displayName = "United Kingdom",
        flagEmoji = "🇬🇧",
        primaryLaws = "UK GDPR · DPA 2018 · PECR · OSA · CRA 2015 · DMCC",
        cookieLawLabel = "PECR (Privacy & Electronic Communications Regulations)",
        cookieConsentMode = CookieConsentMode.OPT_IN_STRICT,
        safetyLawLabel = "OSA",
        taxLabel = "UK VAT (HMRC)",
        p2pPaymentLawLabel = "UK PSRs 2017 (FCA Regulated)",
        privacyShortLink = "UK GDPR",
        safetyShortLink = "Online Safety",
        billingShortLink = "UK Billing"
    ),
    US(
        shortLabel = "United States",
        displayName = "United States",
        flagEmoji = "🇺🇸",
        primaryLaws = "CCPA/CPRA · State Privacy · FTC · INFORM · Sec 230 · DMCA · 1099-K",
        cookieLawLabel = "CCPA/CPRA · State Opt-Out & Global Privacy Control (GPC)",
        cookieConsentMode = CookieConsentMode.OPT_OUT_DO_NOT_SELL,
        safetyLawLabel = "DMCA / Sec 230",
        taxLabel = "US State & Local Sales Tax",
        p2pPaymentLawLabel = "FinCEN & State Money Transmitter Laws",
        privacyShortLink = "US Privacy / CCPA",
        safetyShortLink = "DMCA / Safety",
        billingShortLink = "US Billing",
        hasDoNotSellOptOut = true
    ),
    CANADA(
        shortLabel = "Canada",
        displayName = "Canada",
        flagEmoji = "🇨🇦",
        primaryLaws = "PIPEDA · Quebec Law 25 · CASL · Part XX (Tax) · CCPSA",
        cookieLawLabel = "PIPEDA · Quebec Law 25 & CASL",
        cookieConsentMode = CookieConsentMode.OPT_IN_STRICT,
        safetyLawLabel = "Safety & IP",
        taxLabel = "GST / HST / PST / QST",
        p2pPaymentLawLabel = "RPAA (Bank of Canada Retail Payments)",
        privacyShortLink = "PIPEDA Privacy",
        safetyShortLink = "Safety & Rules",
        billingShortLink = "CA Billing"
    ),
    AUSTRALIA(
        shortLabel = "Australia",
        displayName = "Australia",
        flagEmoji = "🇦🇺",
        primaryLaws = "Privacy Act 1988 (APPs) · ACL · Online Safety Act · SERR · Spam Act",
        cookieLawLabel = "Privacy Act 1988 (APPs) & Spam Act 2003",
        cookieConsentMode = CookieConsentMode.NOTICE_AND_CONSENT,
        safetyLawLabel = "eSafety",
        taxLabel = "Australian GST (10%)",
        p2pPaymentLawLabel = "ASIC / AUSTRAC Payment Rules",
        privacyShortLink = "Privacy (APPs)",
        safetyShortLink = "eSafety",
        billingShortLink = "AU Billing"
    ),
    SWITZERLAND(
        shortLabel = "Switzerland",
        displayName = "Switzerland",
        flagEmoji = "🇨🇭",
        primaryLaws = "revFADP (DSG) · UCA (UWG) · Swiss Code of Obligations",
        cookieLawLabel = "revFADP & Swiss Telecommunications Act (Art. 45c)",
        cookieConsentMode = CookieConsentMode.NOTICE_AND_CONSENT,
        safetyLawLabel = "Notice & Safety",
        taxLabel = "Swiss VAT (MWST / TVA)",
        p2pPaymentLawLabel = "FINMA Financial Market Rules",
        privacyShortLink = "revFADP Privacy",
        safetyShortLink = "Safety & Rules",
        billingShortLink = "CH Billing"
    ),
    SINGAPORE(
        shortLabel = "Singapore",
        displayName = "Singapore",
        flagEmoji = "🇸🇬",
        primaryLaws = "PDPA · Online Safety Act · CPFTA · Spam Control Act · IRAS",
        cookieLawLabel = "PDPA Consent & Purpose Limitation",
        cookieConsentMode = CookieConsentMode.NOTICE_AND_CONSENT,
        safetyLawLabel = "Online Safety",
        taxLabel = "Singapore GST (9%)",
        p2pPaymentLawLabel = "MAS Payment Services Act (PSA)",
        privacyShortLink = "PDPA Privacy",
        safetyShortLink = "Online Safety",
        billingShortLink = "SG Billing"
    ),
    MALAYSIA(
        shortLabel = "Malaysia",
        displayName = "Malaysia",
        flagEmoji = "🇲🇾",
        primaryLaws = "PDPA 2010 (2024 Amendments) · CMA 1998 · Consumer Protection Act · LHDN",
        cookieLawLabel = "PDPA 2010 Notice & Choice Principle",
        cookieConsentMode = CookieConsentMode.NOTICE_AND_CONSENT,
        safetyLawLabel = "CMA / Safety",
        taxLabel = "Malaysian Service Tax / STLV",
        p2pPaymentLawLabel = "Bank Negara Malaysia (BNM) e-Money Rules",
        privacyShortLink = "PDPA Privacy",
        safetyShortLink = "Safety & Rules",
        billingShortLink = "MY Billing"
    ),
    INDIA(
        shortLabel = "India",
        displayName = "India",
        flagEmoji = "🇮🇳",
        primaryLaws = "DPDP Act 2023 · IT Rules 2021 · Consumer Protection E-Commerce Rules · GST",
        cookieLawLabel = "DPDP Act 2023 Verifiable Consent & Notice",
        cookieConsentMode = CookieConsentMode.OPT_IN_STRICT,
        safetyLawLabel = "IT Rules / Grievance",
        taxLabel = "India GST (18% Digital / OIDAR)",
        p2pPaymentLawLabel = "RBI Payment Aggregator (PA) Guidelines",
        privacyShortLink = "DPDP Privacy",
        safetyShortLink = "Grievance",
        billingShortLink = "IN Billing"
    ),
    GLOBAL(
        shortLabel = "Global",
        displayName = "Global / Other Regions",
        flagEmoji = "🌐",
        primaryLaws = "Baseline Privacy · Local Storage Notice · Safety & Prohibited Items · Local Tax",
        cookieLawLabel = "Transparent Local Storage & Consent Notice",
        cookieConsentMode = CookieConsentMode.NOTICE_AND_CONSENT,
        safetyLawLabel = "Trust & Safety",
        taxLabel = "Applicable Local VAT / GST / Sales Tax",
        p2pPaymentLawLabel = "Local Licensed Payment & Money Transmitter Laws",
        privacyShortLink = "Privacy",
        safetyShortLink = "Safety",
        billingShortLink = "Billing"
    );

    companion object {
        private val EU_EEA_CODES = setOf(
            "AT", "BE", "BG", "HR", "CY", "CZ", "DK", "EE", "FI", "FR",
            "DE", "GR", "HU", "IE", "IT", "LV", "LT", "LU", "MT", "NL",
            "PL", "PT", "RO", "SK", "SI", "ES", "SE", "IS", "LI", "NO"
        )

        fun fromCountryCode(countryCode: String?): ComplianceJurisdiction {
            val normalized = countryCode?.trim()?.uppercase().orEmpty()
            return when {
                normalized in EU_EEA_CODES -> EU_EEA
                normalized == "GB" || normalized == "UK" -> UK
                normalized == "US" -> US
                normalized == "CA" -> CANADA
                normalized == "AU" || normalized == "NZ" -> AUSTRALIA
                normalized == "CH" -> SWITZERLAND
                normalized == "SG" -> SINGAPORE
                normalized == "MY" -> MALAYSIA
                normalized == "IN" -> INDIA
                else -> GLOBAL
            }
        }

        fun fromRouteArg(raw: String?): ComplianceJurisdiction? {
            if (raw.isNullOrBlank()) return null
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
                ?: fromCountryCode(raw).takeIf { raw.length == 2 }
        }

        fun defaultCountryCodeFor(jurisdiction: ComplianceJurisdiction): String = when (jurisdiction) {
            EU_EEA -> "DE"
            UK -> "GB"
            US -> "US"
            CANADA -> "CA"
            AUSTRALIA -> "AU"
            SWITZERLAND -> "CH"
            SINGAPORE -> "SG"
            MALAYSIA -> "MY"
            INDIA -> "IN"
            GLOBAL -> "DE"
        }

        fun countrySpecificHighlight(countryCode: String?): String? = when (countryCode?.trim()?.uppercase()) {
            "DE" -> "Germany Add-on: DDG § 5 Impressum (former TMG § 5), MStV § 18(2) editorial contact if applicable, and local Land Data Protection Authority (BfDI / state LfD)."
            "FR" -> "France Add-on: LCEN legal notice, French-language consumer terms (Loi Toubon), CNIL cookie rules (equal Accept/Reject prominence), and Triman/repairability notes for applicable goods."
            "NL" -> "Netherlands Add-on: KvK Chamber of Commerce number, BTW VAT ID, Autoriteit Persoonsgegevens (AP), and ACM consumer transparency guidelines."
            "SE" -> "Sweden Add-on: Bolagsverket org.nr, IMY supervisory authority, and Konsumentverket distance-selling disclosures."
            "NO" -> "Norway (EEA) Add-on: GDPR applies via EEA Agreement; include Foretaksregisteret org.nr, Datatilsynet, and Forbrukertilsynet."
            "FI" -> "Finland Add-on: Y-tunnus Business ID, Office of the Data Protection Ombudsman, and KKV Consumer Authority."
            "DK" -> "Denmark Add-on: CVR number, Datatilsynet, and Forbrugerombudsmanden marketing rules."
            "IE" -> "Ireland Add-on: CRO company number, Data Protection Commission (DPC), and Coimisiún na Meán (DSA coordinator)."
            "ES" -> "Spain Add-on: LSSI-CE legal notice, NIF/CIF tax ID, AEPD data protection authority, and consumer arbitration details."
            "IT" -> "Italy Add-on: Partita IVA / Codice Fiscale, REA number, Garante Privacy, and AGCOM/AGCM consumer disclosures."
            "AT" -> "Austria Add-on: ECG § 5 / MedienG § 25 Impressum, Firmenbuchnummer, and Österreichische Datenschutzbehörde."
            "PL" -> "Poland Add-on: KRS / NIP / REGON details, UODO data protection authority, and UOKiK consumer/Omnibus enforcement."
            "BE" -> "Belgium Add-on: BCE/KBO enterprise number, Belgian DPA (APD/GBA), and SPF Economy consumer notices."
            "PT" -> "Portugal Add-on: NIF / commercial registry, CNPD authority, and mandatory Electronic Complaints Book (Livro de Reclamações) link if trading commercially."
            "GB", "UK" -> "United Kingdom: England & Wales / Scotland / Northern Ireland governing law options, Companies House number, ICO registration fee/number, and Ofcom OSA oversight."
            "US" -> "United States: State-level privacy rights apply by residence (CA CCPA/CPRA, VA VCDPA, CO CPA, CT CTDPA, TX TDPSA, etc.), plus federal FTC, INFORM Consumers Act, DMCA, and Section 230."
            "CA" -> "Canada: Quebec residents receive Law 25 rights (French-first privacy notice, opt-in profiling/cookies, Privacy Officer contact); Alberta & BC follow provincial PIPA statutes."
            "AU" -> "Australia: Include ABN/ACN on commercial notices, OAIC complaint path, and ACL mandatory warranty wording where commercial sellers offer warranties."
            "CH" -> "Switzerland: Not in EU/EEA — revFADP applies alongside Swiss UCA Art. 3(1)(s) Impressum duties and FDPIC oversight."
            "SG" -> "Singapore: Display ACRA UEN for commercial entities, appoint a DPO reachable via business email, and check PDPC Do-Not-Call (DNC) rules before SMS marketing."
            "MY" -> "Malaysia: PDPA 2010 (2024 Amendments) requires mandatory DPO appointment above thresholds, breach notification, and Bahasa Malaysia + English privacy notices."
            "IN" -> "India: Publish a named Grievance Officer (name, email, phone) in India with 24-hour acknowledgment and 15-day resolution under IT Rules 2021."
            else -> null
        }
    }
}

data class RegionalPolicyBundle(
    val jurisdiction: ComplianceJurisdiction,
    val disclaimerBanner: String,
    val imprintClauses: List<EuPolicyClause>,
    val privacyClauses: List<EuPolicyClause>,
    val cookieClauses: List<EuPolicyClause>,
    val termsClauses: List<EuPolicyClause>,
    val safetyClauses: List<EuPolicyClause>,
    val consumerTaxClauses: List<EuPolicyClause>,
    val billingClauses: List<EuPolicyClause>,
    val checklist: List<EuChecklistItem>,
    val shortConsumerHint: String,
    val shortSellerHint: String
)

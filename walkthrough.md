# Security Summary

LocalTrust (`com.aistudio.tradepost.mrxkqp`) underwent a line-by-line audit across Firestore security rules, cloud and local repositories, guest-to-cloud migration, AI prompts, Room migrations, backup configuration, and Compose navigation flows. All confirmed issues below have been fixed in code and verified by automated builds and tests.

## Fixes Applied During This Audit

1. **Unpromoted Listing Mark-as-Sold Flow (`firestore.rules`)**
   - Previously, sellers could not mark an already-unpromoted `ACTIVE`, `PAUSED`, or `EXPIRED` listing as `SOLD` because the status-only update rule excluded `SOLD`.
   - Updated the status-only listing rule to allow `ACTIVE`, `PAUSED`, or `EXPIRED` -> `SOLD` when promotion fields remain cleared (`promoted == false`, `promotionTier == 'NONE'`, `premiumPaymentMode == 'NONE'`, `oneTimePaidAmount == 0`).

2. **Moderator Disputed-Order Stock Resolution (`firestore.rules`)**
   - Previously, resolving a disputed multi-quantity order as `RELEASED` failed because the moderator listing update allowlist omitted `availableCount`.
   - Added `availableCount` to the moderator allowlist with integer bounds validation (`0..9999`).

3. **Settled Billing Record Protection & Account Deletion (`firestore.rules`, `MarketplaceRepository.kt`)**
   - Previously, users could delete `VERIFIED` or `REJECTED` checkout records under `/users/{userId}/checkouts/{checkoutId}`.
   - Restricted owner deletion to `PENDING_PAYMENT_VERIFICATION` intents only and updated `deleteMyAccount()` so settled billing records are preserved while pending intents are cleaned up.

4. **Active Safe-Meetup PIN Protection (`firestore.rules`)**
   - Previously, a buyer could delete `/users/{buyerId}/privatePins/{orderId}` while an order was active (`ESCROW_HELD` or `MEETUP_SCHEDULED`), blocking delivery confirmation until disputed.
   - Added a rule guard preventing PIN deletion while the paired order is active (account deletion already requires active orders to be settled first).

5. **Conversation Unread-Badge Abuse Prevention (`firestore.rules`)**
   - Previously, a chat participant could set the other party's unread count to any arbitrarily high number in a single update.
   - Capped each message update to at most a `+1` increment on the recipient's unread counter.

6. **Promotion Hold & Ownership Integrity (`MarketplaceRepository.kt`, `LocalMarketplaceRepository.kt`)**
   - Deferred boost credit deduction, guarantee expiry tracking, and one-time boost checkout receipts when a newly created listing is held in `PENDING` moderation review.
   - Added an explicit seller ownership check on one-time promotion checkout creation (`promoteListing(payOneTime = true)`) before writing a checkout intent.

7. **Media URL Validation (`MarketplaceDataSource.kt`, `MarketplaceRepository.kt`, `LocalMarketplaceRepository.kt`, `GuestToCloudMigrator.kt`)**
   - Added a shared safe image URL check requiring `https://` or raster base64 data URIs (`jpeg`, `jpg`, `png`, `webp`) with no whitespace and a `140,000`-character limit (blocking `content://`, `file://`, `javascript:`, `http://`, and `svg+xml` payloads).
   - Applied this check consistently across listing photos, business banners/logos, chat photo attachments, and guest-to-cloud migration.

8. **Large-Catalog Profile Update Reliability (`MarketplaceRepository.kt`)**
   - Chunked seller profile listing sync updates into batches of `400` documents so sellers with more than `500` active listings do not hit Firestore's per-batch limit.

9. **Guest Profile Sync Completeness (`GuestToCloudMigrator.kt`)**
   - Included region fields (`countryCode`, `state`, `city`, `locality`) and privacy visibility (`showLastSeen`) in customization detection and forwarded `showLastSeen` during cloud profile migration.

10. **AI Prompt Boundary Hardening & Schema Consistency (`TradePostAiService.kt`)**
    - Neutralized closing delimiter sequences (`</` -> `&lt;/`) across untrusted catalog, listing, seller, chat, submission, and web-note text inserted into prompts.
    - Aligned `listingAnalysisSchema` descriptions for `verdict` (`Review Details`) and `suggestedPrice` (echo asking price if provided, otherwise `0.0`) with the prompt instructions.
    - Ensured coroutine cancellation propagates cleanly in chat fraud analysis instead of being swallowed by fallback handling.

## Existing Safeguards Verified

- **Google Sign-In & Re-Authentication**: Account deletion checks `lastSignInTimestamp` and triggers Google re-authentication via Credential Manager when the session is older than 4 minutes (`TradePostDetailRoutes.kt`).
- **Billing & Entitlement Separation**: Paid upgrades and one-time boosts create `PENDING_PAYMENT_VERIFICATION` intents rather than mutating privileges client-side.
- **Privacy & Backups**: `LocationPrivacyHelper` rounds public coordinates to neighborhood precision; exact GPS stays in owner-only `/users/{userId}/private/location`; `backup_rules.xml` and `data_extraction_rules.xml` exclude local database, App Check, guest sync, and DataStore files.
- **Local Database Continuity**: `TradePostDatabase` is at version `15` with sequential migrations `MIGRATION_1_2` through `MIGRATION_14_15` and no destructive fallback.
- **UI & Code Hygiene**: Zero hardcoded hex colors outside theme files, zero `!!` non-null assertions in `app/src/main/`, and Navigation Compose manages screen routing and backstack cleanly.

## Needs Follow-Up

- **Firebase Client Config (`app/google-services.json`)**: Not included in the imported repository. Add it (or provision Firebase in AI Studio) to test live Google Sign-In, Firestore cloud sync, App Check, and Gemini AI Logic features. Until then, the app compiles and runs locally in offline guest mode via Room.
- **Regional Legal Entity Details**: Replace intentional `[TODO: ...]` operator placeholders in `EuComplianceModels.kt` and `RegionalComplianceData.kt` with real legal entity, registration, tax, and support contact details prior to store publication.
- **Legacy Order Field**: `firestore.rules` still accepts the optional legacy `handoffPin` field on orders to preserve compatibility with existing emulator test cases; current Android app code writes PINs only to owner-private `privatePins`.

## PoC Verification

- **Firestore Security Rules (`firebase emulators:exec --project demo-tradepost --only firestore "node --test firestore.test.js"`)**:
  - **25/25 tests passed** (0 failed, 0 skipped), including the new regression test covering:
    - Rejection of owner deletion of `VERIFIED` checkout records.
    - Rejection of active order `privatePins` deletion.
    - Rejection of `sellerUnreadCount` jumps greater than `+1` and acceptance of `+1`.
    - Rejection of negative `availableCount` updates and acceptance of valid moderator decrements (`3 -> 2`).
    - Acceptance of unpromoted seller status-only `ACTIVE -> SOLD` updates.
- **Android Unit & Robolectric Tests (`./gradlew :app:testDebugUnitTest --console=plain`)**:
  - **159/159 tests passed** (0 failed, 0 skipped, 0 errors across 11 suites: `AdminConsoleTest` 6, `ExampleRobolectricTest` 50, `ExampleUnitTest` 49, `GlobalTaxonomyTest` 4, `MediaCompressionAndPlayReadinessTest` 3, `ProductionUpgradesTest` 8, `SettingsAndUxTest` 7, `StressHardeningRobolectricTest` 3, `StressHardeningUnitTest` 12, `StudentFeaturesTest` 7, `UxSmoothnessRobolectricTest` 10).
- **Android Debug Compilation (`compile_applet`)**:
  - **Build succeeded** with zero errors.
- **Not Verified in This Environment**:
  - Live cloud Firestore deployment, real Google Sign-In, and live Gemini API requests could not be exercised here because `app/google-services.json` is absent.

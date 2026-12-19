# Security Summary

LocalTrust (`com.aistudio.tradepost.mrxkqp`) has been updated across Firestore rules, data models, repositories, Room storage, backup configuration, and Jetpack Compose screens to enforce server-authoritative trust boundaries, data integrity, and user privacy:

1. **Billing & Entitlement Integrity**
   - Client code can no longer self-upgrade subscription tiers (`PRO_BUSINESS`, `LOCAL_PARTNER`), inflate `promoCredits`, self-grant `ONE_TIME_PAID` listing boosts, or mint `COMPLETED` billing receipts.
   - Paid plan and listing promotion requests now record a `PENDING_PAYMENT_VERIFICATION` checkout intent in `/users/{userId}/checkouts/{checkoutId}` without mutating `plan`, `promoCredits`, `isVerified`, or `promoTier` fields client-side.
   - `firestore.rules` explicitly blocks client-side increases to privileged entitlements, self-verification flags, and `COMPLETED` receipts, reserving entitlement settlement for a trusted server webhook or Google Play Billing backend.

2. **Safe-Meetup Order Integrity & Honest UX Copy**
   - `firestore.rules` enforces listing parity on `/orders/{orderId}` creation (`status == 'ACTIVE'`, matching `sellerId`, `amount`, and `currencyCode`) and strictly blocks buyers or sellers from skipping directly to `RELEASED` prior to `DELIVERED_CONFIRMED`.
   - Repository logic and UI flows (`MessagesScreen`, `ListingDetailSections`, `SellerProfileScreen`) clearly present the feature as **Safe-Meetup Order Tracker (Pay-on-Pickup Prototype)** rather than a live financial escrow processor.

3. **Transaction-Backed Reputation & Review Integrity**
   - Public `/sellers/{userId}` and `/businesses/{businessId}` documents cannot have `ratingAverage` or `ratingCount` overwritten by arbitrary outsiders.
   - Seller reviews under `/sellers/{userId}/reviews/{reviewId}` require a deterministic document ID (`${orderId}_${reviewerId}`), verify an existing `RELEASED` order between the buyer and seller, prevent self-reviews, and compute aggregate scores dynamically from observed review documents.

4. **Authorized Moderator Workflow**
   - `/admins/{adminId}` grants read-only access strictly to the signed-in owner of that admin document (`request.auth.uid == adminId`) with all client writes denied.
   - Reports (`/reports/{reportId}`) and verification requests (`/verificationRequests/{requestId}`) are readable and moderatable only by verified admins (`isAdmin()`), and the Moderator Queue UI in Seller Studio renders strictly when `isAdmin` is true.
   - Note: Initial moderator documents (`/admins/{uid}`) must be provisioned out-of-band via Firebase Console or Admin SDK.

5. **Neighborhood Location Privacy**
   - `LocationPrivacyHelper` rounds public coordinates on `Listing`, `SellerProfile`, and `BusinessPage` to 2 decimal places (~1.11 km neighborhood precision) and rejects out-of-range or non-finite values.
   - Precise coordinates are isolated to owner-only `/users/{userId}/private/location` and never exposed on public marketplace cards or profiles.

6. **Local Storage Migrations, Backup Exclusions & Guest Sync**
   - Removed destructive database fallback; bumped `TradePostDatabase` to version `14` with explicit `MIGRATION_1_2` through `MIGRATION_13_14`.
   - Updated `backup_rules.xml` and `data_extraction_rules.xml` to exclude `tradepost_local.db`, `tradepost_local.db-wal`, `tradepost_local.db-shm`, `localtrust_appcheck.xml`, and `guest_sync_prefs.xml` from cloud backups and device transfers.
   - Added idempotent `GuestToCloudMigrator` to sync guest profile edits, guest listings, and saved bookmarks upon Google Sign-In.

7. **Honest AI & Safety Affordances**
   - Clarified UI labels across AI and messaging tools (**Push-to-Talk Voice Translator**, **Keyword & link heuristic alert**, and regional currency guidance / non-binding valuation estimate disclaimers).

## PoC Verification

- **Firestore Security Rules (`node --test firestore.test.js` against local Firestore emulator)**:
  - Verified 9 rule test suites covering billing tamper rejection, listing-order parity and `DELIVERED_CONFIRMED` -> `RELEASED` transition enforcement, transaction-backed review creation and outsider rating locks, owner-only `/admins/{uid}` reads, moderator report/verification handling, and private location isolation: **9/9 passed**.
- **Deployed Rules**:
  - Deployed updated `firestore.rules` to the configured Firebase project (`DeployRules` succeeded).
- **JVM Unit & Robolectric Tests (`./gradlew :app:testDebugUnitTest`)**:
  - `ExampleUnitTest`: **16/16 passed** (0 skipped, 0 failures, 0 errors), covering listing localization, scam heuristics, safe-meetup transitions, order/review integrity guards, `LocationPrivacyHelper`, and ViewModel state behaviors.
  - `ExampleRobolectricTest`: **17/17 passed** (0 skipped, 0 failures, 0 errors), covering Room v1-to-v5 migrations, `GuestToCloudMigrator` idempotency, QR rendering, and Jetpack Compose screen flows across Discover, Listing Detail, Post Listing, Messages, Seller Studio, and AI Assistant.
- **Full Android Build (`compile_applet`)**:
  - Verified clean compilation of the complete debug application APK with zero errors.

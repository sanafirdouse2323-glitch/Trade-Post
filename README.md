# LocalTrust (Trade-Post) Android App

LocalTrust is a Kotlin & Jetpack Compose local classifieds and community marketplace supporting offline guest mode (Room) and cloud sync (Firebase Auth + Cloud Firestore + Firebase AI Logic).

## Architecture Overview

- **UI Layer (`app/src/main/java/com/example/ui`)**: Material 3 Jetpack Compose screens (`DiscoverScreen`, `BusinessDirectoryScreen`, `ListingDetailScreen`, `PostListingScreen`, `MessagesScreen`, `SellerProfileScreen`, `AiAssistantScreen`), adaptive `NavigationBar` / `NavigationRail`, and `MarketplaceViewModel` / `AiViewModel`.
- **Data Layer (`app/src/main/java/com/example/data`)**:
  - `MarketplaceDataSource`: Unified repository contract.
  - `LocalMarketplaceRepository` + `TradePostDatabase`: Room SQLite offline-first guest mode (`version = 5`, explicit `MIGRATION_1_2`..`MIGRATION_4_5`).
  - `MarketplaceRepository`: Cloud Firestore implementation using `FirebaseFirestore.getInstance(databaseId)` (`R.string.firestore_database_id`), Google Sign-In via Jetpack `CredentialManager`, and Firebase App Check.
  - `GuestToCloudMigrator`: Idempotent migration of local guest profile edits, listings, and saved bookmarks into the user's Google account upon sign-in.
- **Privacy & Security Controls**:
  - **Location Privacy**: Public coordinates on listings, seller profiles, and business pages are rounded to ~1.1 km neighborhood precision (2 decimal places via `LocationPrivacyHelper`). Exact GPS coordinates are stored only in owner-restricted `/users/{userId}/private/location`.
  - **Billing & Entitlements**: Paid plans (`PRO_BUSINESS`, `LOCAL_PARTNER`), `promoCredits`, and one-time paid listing boosts are locked against client mutation in `firestore.rules`. Client requests log `"PENDING_PAYMENT_VERIFICATION"` intents under `/users/{userId}/checkouts/{checkoutId}` awaiting server-side billing verification.
  - **Safe-Meetup Order Tracker**: Prototype pay-on-pickup meetup tracker (`/orders/{orderId}`) enforcing listing price/currency/seller parity on creation and sequential handover confirmation (`DELIVERED_CONFIRMED` -> `RELEASED`) before completion.
  - **Transaction-Backed Reviews**: Seller reviews (`/sellers/{userId}/reviews/{orderId}_{reviewerId}`) require a completed `RELEASED` meetup order with that seller, preventing unverified reviews or rating tampering.
  - **Moderation & Verification**: `/verificationRequests` and `/reports` are reviewable only by server-provisioned `/admins/{adminId}` moderators; sellers cannot self-verify.
  - **Backup Exclusions**: Local Room database files and preference stores (`localtrust_appcheck.xml`, `guest_sync_prefs.xml`) are excluded from Android Auto Backup and device transfers.

## Local Setup & Prerequisites

1. **Firebase Project & App Config**:
   - Ensure `app/google-services.json`, `app/src/main/res/values/firebase_applet_config.xml` (including `firestore_database_id` and `default_web_client_id`), and App Check configuration are provisioned for your Firebase project.
2. **Android Signing**:
   - Debug builds use `debug.keystore` at the repository root (auto-generated in CI/build environments).
   - Release builds read `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` environment variables (see `app/build.gradle.kts`).
3. **Secrets**:
   - No `GEMINI_API_KEY` is required in source code; AI capabilities use Firebase AI Logic (`Firebase.ai`) with App Check.
   - Any optional custom environment properties belong in `.env` (never commit secrets; see `.env.example`).

## Verification & Testing

- **Firestore Security Rules Tests** (requires Firebase Firestore Emulator on `127.0.0.1:8085`):
  ```bash
  FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
  ```
- **Unit & Robolectric Tests**:
  ```bash
  ./gradlew :app:testDebugUnitTest
  ```
- **Build Debug APK**:
  ```bash
  ./gradlew :app:assembleDebug
  ```

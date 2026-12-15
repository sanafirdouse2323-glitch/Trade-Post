const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_seller_1";
const BOB_UID = "bob_buyer_2";
const CHARLIE_UID = "charlie_outsider_3";
const ADMIN_UID = "mod_admin_9";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
}

// --- 1. Unauthenticated Denial ---

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("listings").where("status", "==", "ACTIVE").get());
  await assertFails(unauthDb.collection("businesses").where("active", "==", true).get());
  await assertFails(unauthDb.collection("sellers").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("sellers").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Anon",
      neighborhood: "Downtown",
      accountType: "PERSONAL",
      monetizationPlan: "FREE",
      promoCredits: 3,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

// --- 2. Seller Profiles, Locked Verification/Plans/Ratings & Business Pages ---

test("SellerProfile: blocks self-verification, plan escalation, credit inflation, and outsider rating tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = pastDate(8000);

  // Create valid FREE profile
  await assertSucceeds(
    aliceDb.collection("sellers").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Craft",
      bio: "Handcrafted oak tables",
      neighborhood: "Maple District",
      accountType: "PERSONAL",
      monetizationPlan: "FREE",
      promoCredits: 3,
      responseRate: "Usually replies in < 1 hr",
      verified: false,
      verificationMethod: "Unverified Account",
      ratingAverage: 0,
      reviewCount: 0,
      positiveCount: 0,
      negativeCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Self-verification on create is denied
  await assertFails(
    bobDb.collection("sellers").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob Fake Verified",
      neighborhood: "Westside",
      accountType: "PERSONAL",
      monetizationPlan: "FREE",
      promoCredits: 3,
      verified: true,
      verificationMethod: "Fake ID",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Self-granting paid plan or inflated credits on create is denied
  await assertFails(
    bobDb.collection("sellers").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob Free Pro",
      neighborhood: "Westside",
      accountType: "BUSINESS",
      monetizationPlan: "PRO_BUSINESS",
      promoCredits: 3,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("sellers").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob Infinite Credits",
      neighborhood: "Westside",
      accountType: "PERSONAL",
      monetizationPlan: "FREE",
      promoCredits: 999,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Self-seeding fake review ratings on create is denied
  await assertFails(
    bobDb.collection("sellers").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob Fake Rating",
      neighborhood: "Westside",
      accountType: "PERSONAL",
      monetizationPlan: "FREE",
      promoCredits: 3,
      ratingAverage: 5.0,
      reviewCount: 40,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid partial profile update succeeds (including credit spend)
  await assertSucceeds(
    aliceDb.collection("sellers").doc(ALICE_UID).update({
      displayName: "Alice Woodworks",
      accountType: "BUSINESS",
      promoCredits: 2,
      updatedAt: pastDate(5000),
    })
  );

  // Owner cannot inflate promoCredits, upgrade plan, mutate verification, or forge ratings
  await assertFails(
    aliceDb.collection("sellers").doc(ALICE_UID).update({
      promoCredits: 50,
      updatedAt: pastDate(4500),
    })
  );
  await assertFails(
    aliceDb.collection("sellers").doc(ALICE_UID).update({
      monetizationPlan: "LOCAL_PARTNER",
      updatedAt: pastDate(4400),
    })
  );
  await assertFails(
    aliceDb.collection("sellers").doc(ALICE_UID).update({
      verified: true,
      updatedAt: pastDate(4300),
    })
  );
  await assertFails(
    aliceDb.collection("sellers").doc(ALICE_UID).update({
      verificationMethod: "Government ID Verified",
      updatedAt: pastDate(4200),
    })
  );
  await assertFails(
    aliceDb.collection("sellers").doc(ALICE_UID).update({
      ratingAverage: 5.0,
      reviewCount: 100,
      updatedAt: pastDate(4100),
    })
  );

  // Outsider CANNOT mutate Alice's rating aggregates or profile
  await assertFails(
    bobDb.collection("sellers").doc(ALICE_UID).update({
      ratingAverage: 1.0,
      reviewCount: 99,
      positiveCount: 0,
      negativeCount: 99,
      updatedAt: pastDate(4000),
    })
  );
  await assertFails(
    charlieDb.collection("sellers").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: pastDate(3900),
    })
  );

  // Unverified review (no RELEASED order) MUST FAIL
  await assertFails(
    bobDb.collection("sellers").doc(ALICE_UID).collection("reviews").doc("ord_missing_" + BOB_UID).set({
      targetUserId: ALICE_UID,
      reviewerId: BOB_UID,
      reviewerName: "Bob",
      orderId: "ord_missing",
      rating: 1,
      sentiment: "NEGATIVE",
      comment: "Review bombing without buying!",
      listingTitle: "Oak Desk",
      createdAt: pastDate(3800),
    })
  );
});

test("BusinessPage: owner creates FREE page; blocks self-verify, plan escalation, and outsider rating tamper", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  await assertFails(
    bobDb.collection("businesses").doc(BOB_UID).set({
      ownerId: BOB_UID,
      businessName: "Fake Verified Biz",
      categoryFocus: "PRODUCTS",
      neighborhood: "Westside",
      seoSlug: "fake-verified-biz",
      serviceTags: ["test"],
      active: true,
      planTier: "FREE",
      verified: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    aliceDb.collection("businesses").doc(ALICE_UID).set({
      ownerId: ALICE_UID,
      businessName: "Fake Pro Biz",
      categoryFocus: "PRODUCTS",
      neighborhood: "Maple District",
      seoSlug: "fake-pro-biz",
      serviceTags: ["oak"],
      active: true,
      planTier: "PRO_BUSINESS",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("businesses").doc(ALICE_UID).set({
      ownerId: ALICE_UID,
      businessName: "Maple Oak Studio",
      tagline: "Custom heirloom furniture",
      description: "Local studio crafting solid oak desks and benches.",
      categoryFocus: "PRODUCTS",
      neighborhood: "Maple District",
      hoursText: "Mon-Sat 9am-6pm",
      websiteOrHandle: "@mapleoakstudio",
      seoSlug: "maple-oak-studio",
      serviceTags: ["oak", "custom-furniture"],
      active: true,
      planTier: "FREE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    aliceDb.collection("businesses").doc(ALICE_UID).update({
      verified: true,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("businesses").doc(ALICE_UID).update({
      planTier: "LOCAL_PARTNER",
      updatedAt: pastDate(900),
    })
  );
  await assertFails(
    bobDb.collection("businesses").doc(ALICE_UID).update({
      ratingAverage: 1.0,
      reviewCount: 25,
      negativeCount: 25,
      updatedAt: pastDate(800),
    })
  );

  await assertSucceeds(bobDb.collection("businesses").where("active", "==", true).get());
  await assertFails(bobDb.collection("businesses").get());
});

// --- 3. Listings: Plan Credit Promotions Allowed, Paid Boost Forgery Blocked, Terminal SOLD Lock ---

test("Listing: blocks paid boost forgery and sellerVerified tampering; allows PLAN_CREDIT boost with credits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  // Seed Alice seller profile with 3 starter promoCredits and active business page
  await assertSucceeds(
    aliceDb.collection("sellers").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Maple Oak Studio",
      neighborhood: "Maple District",
      accountType: "BUSINESS",
      monetizationPlan: "FREE",
      promoCredits: 3,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("businesses").doc(ALICE_UID).set({
      ownerId: ALICE_UID,
      businessName: "Maple Oak Studio",
      categoryFocus: "PRODUCTS",
      neighborhood: "Maple District",
      seoSlug: "maple-oak-studio",
      serviceTags: ["oak"],
      active: true,
      planTier: "FREE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cannot create BUSINESS listing with someone else's businessId
  await assertFails(
    aliceDb.collection("listings").doc("listing_bad_biz").set({
      sellerId: ALICE_UID,
      sellerName: "Maple Oak Studio",
      sellerAccountType: "BUSINESS",
      businessId: BOB_UID,
      title: "Spoofed Business Item",
      description: "Attempting to attach another owner's businessId.",
      category: "PRODUCTS",
      price: 50.0,
      priceType: "FIXED",
      locationName: "Maple District",
      attributes: {},
      tags: [],
      seoSlug: "spoofed-biz-item",
      promotionTier: "NONE",
      promoted: false,
      status: "ACTIVE",
      inquiriesCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cannot create PERSONAL listing while attaching businessId
  await assertFails(
    aliceDb.collection("listings").doc("listing_personal_with_biz").set({
      sellerId: ALICE_UID,
      sellerName: "Alice",
      sellerAccountType: "PERSONAL",
      businessId: ALICE_UID,
      title: "Personal With BizId",
      description: "Attempting to include businessId on a PERSONAL listing.",
      category: "PRODUCTS",
      price: 50.0,
      priceType: "FIXED",
      locationName: "Maple District",
      attributes: {},
      tags: [],
      seoSlug: "personal-with-biz",
      promotionTier: "NONE",
      promoted: false,
      status: "ACTIVE",
      inquiriesCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cannot create listing claiming sellerVerified: true
  await assertFails(
    aliceDb.collection("listings").doc("listing_spoof").set({
      sellerId: ALICE_UID,
      sellerName: "Alice",
      sellerAccountType: "PERSONAL",
      title: "Spoofed Verified Item",
      description: "Attempting to claim verified status",
      category: "PRODUCTS",
      price: 50.0,
      priceType: "FIXED",
      locationName: "Mitte",
      attributes: {},
      tags: [],
      seoSlug: "spoofed-item",
      promotionTier: "NONE",
      promoted: false,
      status: "ACTIVE",
      inquiriesCount: 0,
      sellerVerified: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cannot self-grant ONE_TIME_PAID boost from client
  await assertFails(
    aliceDb.collection("listings").doc("listing_paid_spoof").set({
      sellerId: ALICE_UID,
      sellerName: "Alice",
      sellerAccountType: "BUSINESS",
      businessId: ALICE_UID,
      title: "Forged Paid Boost Item",
      description: "Attempting to mark ONE_TIME_PAID promoted without payment verification.",
      category: "PRODUCTS",
      price: 150.0,
      priceType: "FIXED",
      locationName: "Maple District",
      attributes: {},
      tags: [],
      seoSlug: "forged-paid-boost",
      promotionTier: "FEATURED_TOP",
      promoted: true,
      premiumPaymentMode: "ONE_TIME_PAID",
      oneTimePaidAmount: 7.5,
      status: "ACTIVE",
      inquiriesCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // A client cannot attach the genuine business ID while publishing a fabricated business name.
  await assertFails(
    aliceDb.collection("listings").doc("listing_spoofed_business_name").set({
      sellerId: ALICE_UID,
      sellerName: "Impersonated Premium Store",
      sellerAccountType: "BUSINESS",
      businessId: ALICE_UID,
      title: "Misrepresented Business Listing",
      description: "The display name does not match the owner's business page.",
      category: "PRODUCTS",
      price: 50.0,
      priceType: "FIXED",
      locationName: "Maple District",
      attributes: {},
      tags: [],
      seoSlug: "misrepresented-business",
      promotionTier: "NONE",
      promoted: false,
      status: "ACTIVE",
      inquiriesCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("listings").doc("listing_1").set({
      sellerId: ALICE_UID,
      sellerName: "Maple Oak Studio",
      sellerAccountType: "BUSINESS",
      businessId: ALICE_UID,
      title: "Mid-Century Oak Desk",
      description: "Handcrafted solid white oak desk in great condition.",
      category: "PRODUCTS",
      price: 420.0,
      priceType: "NEGOTIABLE",
      currencyCode: "EUR",
      locationName: "Maple District",
      attributes: { condition: "Like New", brand: "Maple Oak", delivery: "Both" },
      tags: ["oak", "desk"],
      photoUrls: ["https://example.local/photo1.jpg", "https://example.local/photo2.jpg"],
      safeZoneName: "Central Police Station Safe Exchange Lobby",
      buyerProtectionEnabled: true,
      seoSlug: "mid-century-oak-desk",
      promotionTier: "NONE",
      promoted: false,
      premiumPaymentMode: "NONE",
      oneTimePaidAmount: 0,
      status: "ACTIVE",
      inquiriesCount: 0,
      sellerVerified: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // A seller cannot rename an existing listing to impersonate another business.
  await assertFails(
    aliceDb.collection("listings").doc("listing_1").update({
      sellerName: "Impersonated Premium Store",
      updatedAt: pastDate(4100),
    })
  );

  // Cannot upgrade to ONE_TIME_PAID on update either
  await assertFails(
    aliceDb.collection("listings").doc("listing_1").update({
      promotionTier: "FEATURED_TOP",
      promoted: true,
      premiumPaymentMode: "ONE_TIME_PAID",
      oneTimePaidAmount: 7.5,
      updatedAt: pastDate(4000),
    })
  );

  // Seller CAN boost using PLAN_CREDIT because Alice has 3 promoCredits
  await assertSucceeds(
    aliceDb.collection("listings").doc("listing_1").update({
      promotionTier: "FEATURED_TOP",
      promoted: true,
      premiumPaymentMode: "PLAN_CREDIT",
      oneTimePaidAmount: 0,
      updatedAt: pastDate(3000),
    })
  );

  // Listing Comments / Q&A
  await assertSucceeds(
    bobDb.collection("listings").doc("listing_1").collection("comments").doc("c_1").set({
      listingId: "listing_1",
      authorId: BOB_UID,
      authorName: "Bob",
      text: "Does the top come off for easy transport?",
      commentKind: "QUESTION",
      createdAt: pastDate(2900),
    })
  );

  // Seller cannot mutate sellerVerified
  await assertFails(
    aliceDb.collection("listings").doc("listing_1").update({
      sellerVerified: true,
      updatedAt: pastDate(2800),
    })
  );

  // Buyer increments inquiriesCount by +1 only
  await assertSucceeds(
    bobDb.collection("listings").doc("listing_1").update({
      inquiriesCount: 1,
      updatedAt: pastDate(2500),
    })
  );

  // Sellers cannot manufacture a reservation or interfere with a buyer's active reservation.
  await assertFails(
    aliceDb.collection("listings").doc("listing_1").update({
      status: "RESERVED",
      updatedAt: pastDate(1800),
    })
  );

  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("listings").doc("listing_1").update({
      status: "RESERVED",
      updatedAt: pastDate(1750),
    });
  });

  await assertFails(
    aliceDb.collection("listings").doc("listing_1").update({
      title: "Changed while reserved",
      updatedAt: pastDate(1700),
    })
  );
  await assertFails(
    aliceDb.collection("listings").doc("listing_1").update({
      status: "SOLD",
      promoted: false,
      promotionTier: "NONE",
      premiumPaymentMode: "NONE",
      oneTimePaidAmount: 0,
      updatedAt: pastDate(1650),
    })
  );

  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("listings").doc("listing_1").update({
      status: "ACTIVE",
      updatedAt: pastDate(1600),
    });
  });

  // Seller marks SOLD (terminal state) clearing promotion
  await assertSucceeds(
    aliceDb.collection("listings").doc("listing_1").update({
      status: "SOLD",
      promoted: false,
      promotionTier: "NONE",
      premiumPaymentMode: "NONE",
      oneTimePaidAmount: 0,
      updatedAt: pastDate(1500),
    })
  );

  // Subsequent edit after SOLD is locked
  await assertFails(
    aliceDb.collection("listings").doc("listing_1").update({
      price: 100.0,
      updatedAt: pastDate(1000),
    })
  );
});

// --- 4. Saved Listings, Blocked Users, Pending Checkouts & Private GPS ---

test("SavedListings, BlockedUsers, Checkouts (pending-only), and Private GPS owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("saved").doc("listing_1").set({
      userId: BOB_UID,
      listingId: "listing_1",
      title: "Mid-Century Oak Desk",
      price: 420.0,
      priceType: "NEGOTIABLE",
      category: "PRODUCTS",
      sellerName: "Maple Oak Studio",
      locationName: "Maple District",
      savedAt: pastDate(1000),
    })
  );
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).collection("saved").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("saved").get());

  // Blocked users
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("blocked").doc(CHARLIE_UID).set({
      userId: BOB_UID,
      blockedUserId: CHARLIE_UID,
      blockedName: "Charlie",
      reason: "Requested gift cards off-platform",
      createdAt: pastDate(900),
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("blocked").get());

  // Client CANNOT mint COMPLETED checkout receipt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("checkouts").doc("chk_fake").set({
      userId: ALICE_UID,
      itemType: "PLAN_UPGRADE",
      itemLabel: "Pro Storefront",
      amount: 17.5,
      currencyCode: "EUR",
      formattedTotal: "€17.50",
      paymentMethodLabel: "Google Pay · LocalTrust Checkout",
      status: "COMPLETED",
      createdAt: pastDate(800),
    })
  );

  // Client CAN submit PENDING_PAYMENT_VERIFICATION intent, cannot modify it afterward
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("checkouts").doc("chk_intent_1").set({
      userId: ALICE_UID,
      itemType: "PLAN_UPGRADE",
      itemLabel: "Pro Storefront",
      amount: 17.5,
      currencyCode: "EUR",
      formattedTotal: "€17.50",
      paymentMethodLabel: "Google Play Billing · Pending Server Verification",
      status: "PENDING_PAYMENT_VERIFICATION",
      createdAt: pastDate(800),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("checkouts").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("checkouts").doc("chk_intent_1").update({
      status: "VERIFIED",
    })
  );

  // Owner-only private exact GPS
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("location").set({
      userId: ALICE_UID,
      latitude: 52.538842,
      longitude: 13.424417,
      accuracyLabel: "Exact device GPS (private only)",
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("location").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("private").doc("location").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private").doc("location").set({
      userId: BOB_UID,
      latitude: 1.0,
      longitude: 1.0,
      updatedAt: pastDate(400),
    })
  );
});

// --- 5. Admin Moderation: Reports & Verification Requests ---

test("SafetyReports & VerificationRequests: non-admins blocked from reading/approving others; admins can moderate", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const ts = pastDate(5000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(ADMIN_UID).set({ role: "MODERATOR" });
    await ctx.firestore().collection("sellers").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      neighborhood: "Mitte",
      accountType: "BUSINESS",
      monetizationPlan: "FREE",
      promoCredits: 3,
      verified: false,
      verificationMethod: "Unverified Account",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // Users can only check their own /admins/{uid} doc; non-admins fail on others and cannot write
  await assertSucceeds(adminDb.collection("admins").doc(ADMIN_UID).get());
  await assertFails(bobDb.collection("admins").doc(ADMIN_UID).get());
  await assertFails(bobDb.collection("admins").doc(BOB_UID).set({ role: "ADMIN" }));

  // Bob files safety report; Alice cannot read or resolve it
  await assertSucceeds(
    bobDb.collection("reports").doc("rep_1").set({
      reporterId: BOB_UID,
      targetType: "LISTING",
      targetId: "listing_1",
      targetLabel: "Suspicious Wire Request",
      reason: "OFF_PLATFORM_PAYMENT",
      details: "Seller asked to pay via crypto before meetup.",
      status: "OPEN",
      createdAt: pastDate(1000),
    })
  );
  await assertFails(aliceDb.collection("reports").where("reporterId", "==", BOB_UID).get());
  await assertFails(
    aliceDb.collection("reports").doc("rep_1").update({
      status: "DISMISSED",
      reviewedBy: ALICE_UID,
      updatedAt: pastDate(800),
    })
  );

  // Admin can list and resolve safety reports
  await assertSucceeds(adminDb.collection("reports").get());
  await assertSucceeds(
    adminDb.collection("reports").doc("rep_1").update({
      status: "RESOLVED",
      reviewedBy: ADMIN_UID,
      resolutionNote: "Warning issued and off-platform payment message flagged.",
      updatedAt: pastDate(700),
    })
  );

  // Verification request must be PENDING_REVIEW
  await assertFails(
    aliceDb.collection("verificationRequests").doc("vr_bad").set({
      userId: ALICE_UID,
      requestedMethod: "ID_DOCUMENT",
      submittedNote: "Self approving",
      countryCode: "DE",
      status: "APPROVED",
      createdAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("verificationRequests").doc("vr_1").set({
      userId: ALICE_UID,
      requestedMethod: "BUSINESS_REGISTRY",
      submittedNote: "Handelsregister HRB 12345 Berlin",
      countryCode: "DE",
      status: "PENDING_REVIEW",
      createdAt: pastDate(1000),
    })
  );
  await assertFails(bobDb.collection("verificationRequests").where("userId", "==", ALICE_UID).get());
  await assertFails(
    aliceDb.collection("verificationRequests").doc("vr_1").update({
      status: "APPROVED",
      reviewedBy: ALICE_UID,
      updatedAt: pastDate(600),
    })
  );

  // Admin approves verification request & updates seller profile verified status
  await assertSucceeds(adminDb.collection("verificationRequests").get());
  await assertSucceeds(
    adminDb.collection("verificationRequests").doc("vr_1").update({
      status: "APPROVED",
      reviewedBy: ADMIN_UID,
      decisionNote: "Verified against Berlin Handelsregister.",
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    adminDb.collection("sellers").doc(ALICE_UID).update({
      verified: true,
      verificationMethod: "Business Registry Verified",
      updatedAt: pastDate(400),
    })
  );
});

// --- 6. Safe-Meetup Orders & Transaction-Backed Reviews ---

test("Orders & Reviews: enforces listing price/seller parity, sequential release step, and single review per RELEASED order", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = pastDate(8000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("listings").doc("listing_escrow").set({
      sellerId: ALICE_UID,
      sellerName: "Alice",
      sellerAccountType: "PERSONAL",
      title: "Vintage Bike",
      description: "Steel frame road bike.",
      category: "VEHICLES",
      price: 350.0,
      priceType: "FIXED",
      currencyCode: "EUR",
      locationName: "Mitte, Berlin",
      attributes: {},
      tags: [],
      seoSlug: "vintage-bike",
      promotionTier: "NONE",
      promoted: false,
      status: "ACTIVE",
      inquiriesCount: 0,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const orderId = "ord_1";
  const participants = [BOB_UID, ALICE_UID];

  // Tampered order price (e.g. €1 instead of €350) or wrong sellerId MUST FAIL
  await assertFails(
    bobDb.collection("orders").doc("ord_tampered_price").set({
      listingId: "listing_escrow",
      listingTitle: "Vintage Bike",
      buyerId: BOB_UID,
      buyerName: "Bob",
      sellerId: ALICE_UID,
      sellerName: "Alice",
      participantUids: participants,
      amount: 1.0,
      currencyCode: "EUR",
      formattedAmount: "€1",
      safeZoneName: "Alexanderplatz Police Desk",
      status: "ESCROW_HELD",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("orders").doc("ord_wrong_seller").set({
      listingId: "listing_escrow",
      listingTitle: "Vintage Bike",
      buyerId: BOB_UID,
      buyerName: "Bob",
      sellerId: CHARLIE_UID,
      sellerName: "Charlie",
      participantUids: [BOB_UID, CHARLIE_UID],
      amount: 350.0,
      currencyCode: "EUR",
      formattedAmount: "€350",
      safeZoneName: "Alexanderplatz Police Desk",
      status: "ESCROW_HELD",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid order matching listing price, currency, and sellerId
  await assertSucceeds(
    bobDb.collection("orders").doc(orderId).set({
      listingId: "listing_escrow",
      listingTitle: "Vintage Bike",
      buyerId: BOB_UID,
      buyerName: "Bob",
      sellerId: ALICE_UID,
      sellerName: "Alice",
      participantUids: participants,
      amount: 350.0,
      currencyCode: "EUR",
      formattedAmount: "€350",
      safeZoneName: "Alexanderplatz Police Desk",
      status: "ESCROW_HELD",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Buyer CANNOT skip DELIVERED_CONFIRMED straight to RELEASED
  await assertFails(
    bobDb.collection("orders").doc(orderId).update({
      status: "RELEASED",
      updatedAt: pastDate(5000),
    })
  );

  // Seller schedules meetup
  await assertSucceeds(
    aliceDb.collection("orders").doc(orderId).update({
      status: "MEETUP_SCHEDULED",
      updatedAt: pastDate(4500),
    })
  );

  // Still cannot skip DELIVERED_CONFIRMED
  await assertFails(
    bobDb.collection("orders").doc(orderId).update({
      status: "RELEASED",
      updatedAt: pastDate(4200),
    })
  );

  // Review before RELEASED MUST FAIL
  await assertFails(
    bobDb.collection("sellers").doc(ALICE_UID).collection("reviews").doc(`${orderId}_${BOB_UID}`).set({
      targetUserId: ALICE_UID,
      reviewerId: BOB_UID,
      reviewerName: "Bob",
      orderId: orderId,
      rating: 5,
      sentiment: "POSITIVE",
      comment: "Too early review",
      listingTitle: "Vintage Bike",
      createdAt: pastDate(4100),
    })
  );

  // Seller confirms handover
  await assertSucceeds(
    aliceDb.collection("orders").doc(orderId).update({
      status: "DELIVERED_CONFIRMED",
      updatedAt: pastDate(3000),
    })
  );

  // Seller CANNOT self-complete
  await assertFails(
    aliceDb.collection("orders").doc(orderId).update({
      status: "RELEASED",
      updatedAt: pastDate(2500),
    })
  );

  // Buyer completes after handover confirmation
  await assertSucceeds(
    bobDb.collection("orders").doc(orderId).update({
      status: "RELEASED",
      updatedAt: pastDate(2000),
    })
  );

  // Buyer CAN now submit a single deterministic review `${orderId}_${BOB_UID}`
  await assertSucceeds(
    bobDb.collection("sellers").doc(ALICE_UID).collection("reviews").doc(`${orderId}_${BOB_UID}`).set({
      targetUserId: ALICE_UID,
      reviewerId: BOB_UID,
      reviewerName: "Bob",
      orderId: orderId,
      rating: 5,
      sentiment: "POSITIVE",
      comment: "Smooth meetup at Alexanderplatz and bike matches listing!",
      listingTitle: "Vintage Bike",
      createdAt: pastDate(1500),
    })
  );

  // Duplicate review for the same order with arbitrary ID MUST FAIL
  await assertFails(
    bobDb.collection("sellers").doc(ALICE_UID).collection("reviews").doc("second_review_same_order").set({
      targetUserId: ALICE_UID,
      reviewerId: BOB_UID,
      reviewerName: "Bob",
      orderId: orderId,
      rating: 5,
      sentiment: "POSITIVE",
      comment: "Trying to stuff ratings",
      listingTitle: "Vintage Bike",
      createdAt: pastDate(1200),
    })
  );

  // Seller cannot review themselves
  await assertFails(
    aliceDb.collection("sellers").doc(ALICE_UID).collection("reviews").doc(`${orderId}_${ALICE_UID}`).set({
      targetUserId: ALICE_UID,
      reviewerId: ALICE_UID,
      reviewerName: "Alice",
      orderId: orderId,
      rating: 5,
      sentiment: "POSITIVE",
      comment: "Self review",
      createdAt: pastDate(1000),
    })
  );

  // Outsider blocked from orders
  await assertFails(charlieDb.collection("orders").doc(orderId).get());
  await assertFails(charlieDb.collection("orders").where("participantUids", "array-contains", BOB_UID).get());
});

// --- 7. Buyer-Seller Instant Messaging & Participant Isolation ---

test("Conversations & Messages: buyer & seller chat works; third party is blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = pastDate(8000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("listings").doc("listing_1").set({
      sellerId: ALICE_UID,
      sellerName: "Alice",
      sellerAccountType: "PERSONAL",
      title: "Oak Desk",
      description: "Solid white oak desk.",
      category: "PRODUCTS",
      price: 400.0,
      priceType: "FIXED",
      locationName: "Maple",
      attributes: {},
      tags: [],
      seoSlug: "oak-desk",
      promotionTier: "NONE",
      promoted: false,
      status: "ACTIVE",
      inquiriesCount: 0,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const convId = `listing_1_${BOB_UID}`;
  const participants = [BOB_UID, ALICE_UID];

  await assertSucceeds(
    bobDb.collection("conversations").doc(convId).set({
      listingId: "listing_1",
      listingTitle: "Oak Desk",
      listingPriceLabel: "€400",
      listingCategory: "PRODUCTS",
      sellerId: ALICE_UID,
      sellerName: "Alice",
      buyerId: BOB_UID,
      buyerName: "Bob",
      participantUids: participants,
      lastMessageText: "Is this still available?",
      lastSenderId: BOB_UID,
      offerAmount: 360.0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    bobDb.collection("conversations").doc(convId).collection("messages").doc("msg_1").set({
      conversationId: convId,
      senderId: BOB_UID,
      senderName: "Bob",
      text: "Is this still available?",
      offerPrice: 360.0,
      participantUids: participants,
      createdAt: pastDate(4000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("conversations").where("participantUids", "array-contains", ALICE_UID).get()
  );
  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).collection("messages")
      .where("participantUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(charlieDb.collection("conversations").doc(convId).get());
  await assertFails(charlieDb.collection("conversations").doc(convId).collection("messages").doc("msg_1").get());
});

// --- 8. Multi-Country Regional & Currency Fields ---

test("Regional fields (DE, GB, MY, SE, NO, FI) & currencyCode succeed; oversized countryCode fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("sellers").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Nordic Wood",
      neighborhood: "Södermalm",
      accountType: "PERSONAL",
      monetizationPlan: "FREE",
      promoCredits: 3,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("listings").doc("listing_se_1").set({
      sellerId: ALICE_UID,
      sellerName: "Nordic Wood",
      sellerAccountType: "PERSONAL",
      title: "Nordic Birch Desk",
      description: "Scandinavian birch sit-stand desk in Stockholm.",
      category: "PRODUCTS",
      price: 3400.0,
      priceType: "NEGOTIABLE",
      currencyCode: "SEK",
      locationName: "Södermalm, Stockholm",
      countryCode: "SE",
      countryName: "Sweden",
      state: "Stockholm County",
      city: "Stockholm",
      locality: "Södermalm",
      attributes: { condition: "Like New" },
      tags: ["stockholm", "desk"],
      seoSlug: "nordic-birch-desk",
      promotionTier: "NONE",
      promoted: false,
      status: "ACTIVE",
      inquiriesCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    aliceDb.collection("listings").doc("listing_bad_cc").set({
      sellerId: ALICE_UID,
      sellerName: "Nordic Wood",
      sellerAccountType: "PERSONAL",
      title: "Invalid Country Code",
      description: "Testing countryCode length cap.",
      category: "PRODUCTS",
      price: 50.0,
      priceType: "FIXED",
      currencyCode: "EUR",
      locationName: "Mitte, Berlin",
      countryCode: "GERMANY_EU_TOO_LONG",
      attributes: {},
      tags: [],
      seoSlug: "invalid-cc",
      promotionTier: "NONE",
      promoted: false,
      status: "ACTIVE",
      inquiriesCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

// --- 9. Multi-Index Array Validation, RESERVED Status, and Lazy Media Subcollection ---

test("Array validation, seller identity, transaction-owned RESERVED state, and owner-write media rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("sellers").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      neighborhood: "Mitte",
      accountType: "PERSONAL",
      monetizationPlan: "FREE",
      promoCredits: 3,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Seller names on personal listings must match the authenticated seller profile.
  await assertFails(
    aliceDb.collection("listings").doc("listing_spoofed_personal_name").set({
      sellerId: ALICE_UID,
      sellerName: "Impersonated Alice",
      sellerAccountType: "PERSONAL",
      title: "Impersonated Seller Listing",
      description: "The seller name does not match the authoritative profile.",
      category: "PRODUCTS",
      price: 60.0,
      priceType: "FIXED",
      locationName: "Mitte, Berlin",
      attributes: {},
      tags: [],
      seoSlug: "impersonated-seller",
      promotionTier: "NONE",
      promoted: false,
      status: "ACTIVE",
      inquiriesCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject listing with valid index 0 but oversized photoUrls[1]
  const oversizedStr = "a".repeat(140005);
  await assertFails(
    aliceDb.collection("listings").doc("listing_bad_photo_idx1").set({
      sellerId: ALICE_UID,
      sellerName: "Alice",
      sellerAccountType: "PERSONAL",
      title: "Bad Second Photo",
      description: "Valid index 0 but oversized index 1.",
      category: "PRODUCTS",
      price: 60.0,
      priceType: "FIXED",
      locationName: "Mitte, Berlin",
      attributes: {},
      tags: ["ok", "ok2"],
      photoUrls: ["data:image/webp;base64,valid0", oversizedStr],
      seoSlug: "bad-second-photo",
      promotionTier: "NONE",
      promoted: false,
      status: "ACTIVE",
      inquiriesCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject listing with valid tag[0] but oversized tag[1]
  await assertFails(
    aliceDb.collection("listings").doc("listing_bad_tag_idx1").set({
      sellerId: ALICE_UID,
      sellerName: "Alice",
      sellerAccountType: "PERSONAL",
      title: "Bad Second Tag",
      description: "Valid tag 0 but oversized tag 1.",
      category: "PRODUCTS",
      price: 60.0,
      priceType: "FIXED",
      locationName: "Mitte, Berlin",
      attributes: {},
      tags: ["ok", "tag_exceeding_forty_characters_length_limit_check"],
      seoSlug: "bad-second-tag",
      promotionTier: "NONE",
      promoted: false,
      status: "ACTIVE",
      inquiriesCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Create valid listing and transition ACTIVE -> RESERVED
  await assertSucceeds(
    aliceDb.collection("listings").doc("listing_res_1").set({
      sellerId: ALICE_UID,
      sellerName: "Alice",
      sellerAccountType: "PERSONAL",
      title: "Studio Monitor Pair",
      description: "Clean nearfield monitors for pickup.",
      category: "PRODUCTS",
      price: 290.0,
      priceType: "FIXED",
      locationName: "Mitte, Berlin",
      attributes: {},
      tags: ["audio", "studio"],
      photoUrls: ["data:image/webp;base64,coverthumb"],
      seoSlug: "studio-monitor-pair",
      promotionTier: "NONE",
      promoted: false,
      status: "ACTIVE",
      inquiriesCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // A seller cannot manufacture a RESERVED state outside a paired buyer order transaction.
  await assertFails(
    aliceDb.collection("listings").doc("listing_res_1").update({
      status: "RESERVED",
      updatedAt: pastDate(3000),
    })
  );

  // Listing owner can store gallery photos under /listings/{id}/media/gallery
  await assertSucceeds(
    aliceDb.collection("listings").doc("listing_res_1").collection("media").doc("gallery").set({
      listingId: "listing_res_1",
      photoUrls: ["data:image/webp;base64,fullres1", "data:image/webp;base64,fullres2"],
      updatedAt: pastDate(2500),
    })
  );

  // Signed-in buyer can read gallery media, cannot overwrite or delete it
  await assertSucceeds(
    bobDb.collection("listings").doc("listing_res_1").collection("media").doc("gallery").get()
  );
  await assertFails(
    bobDb.collection("listings").doc("listing_res_1").collection("media").doc("gallery").set({
      listingId: "listing_res_1",
      photoUrls: ["data:image/webp;base64,tampered"],
      updatedAt: pastDate(2000),
    })
  );
  await assertFails(
    bobDb.collection("listings").doc("listing_res_1").collection("media").doc("gallery").delete()
  );

  // Full 5-photo + 8-tag update stays well under expression limits and validates index[4]
  await assertSucceeds(
    aliceDb.collection("listings").doc("listing_res_1").update({
      photoUrls: [
        "data:image/webp;base64,p0",
        "data:image/webp;base64,p1",
        "data:image/webp;base64,p2",
        "data:image/webp;base64,p3",
        "data:image/webp;base64,p4"
      ],
      tags: ["t1", "t2", "t3", "t4", "t5", "t6", "t7", "t8"],
      updatedAt: pastDate(1500),
    })
  );

  await assertFails(
    aliceDb.collection("listings").doc("listing_res_1").update({
      photoUrls: [
        "data:image/webp;base64,p0",
        "data:image/webp;base64,p1",
        "data:image/webp;base64,p2",
        "data:image/webp;base64,p3",
        oversizedStr
      ],
      updatedAt: pastDate(1000),
    })
  );

  // A valid paired reservation is represented by the order flow; seed the resulting state here
  // to keep this focused media test independent of the full order fixture.
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("listings").doc("listing_res_1").update({
      status: "RESERVED",
      updatedAt: pastDate(900),
    });
  });

  // Buyers can still view a RESERVED listing, but sellers cannot edit it.
  await assertSucceeds(bobDb.collection("listings").doc("listing_res_1").get());
  await assertFails(
    aliceDb.collection("listings").doc("listing_res_1").update({
      title: "Edit during buyer reservation",
      updatedAt: pastDate(800),
    })
  );
});

// --- 10. Atomic Buyer Order <-> Listing Status Sync, Protection Check & Reactivation ---

test("Atomic Order & Listing sync: enforces buyerProtectionEnabled, paired RESERVED/CANCELLED/SOLD batches", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(8000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("listings").doc("listing_unprotected").set({
      sellerId: ALICE_UID,
      sellerName: "Alice",
      sellerAccountType: "PERSONAL",
      title: "Cash Only Chair",
      description: "Buyer protection disabled on this listing.",
      category: "PRODUCTS",
      price: 90.0,
      priceType: "FIXED",
      currencyCode: "EUR",
      locationName: "Mitte, Berlin",
      buyerProtectionEnabled: false,
      attributes: {},
      tags: [],
      seoSlug: "cash-only-chair",
      promotionTier: "NONE",
      promoted: false,
      status: "ACTIVE",
      inquiriesCount: 0,
      createdAt: ts,
      updatedAt: ts,
    });
    await ctx.firestore().collection("listings").doc("listing_protected").set({
      sellerId: ALICE_UID,
      sellerName: "Alice",
      sellerAccountType: "PERSONAL",
      title: "Protected Camera",
      description: "Mirrorless camera with safe-meetup tracker enabled.",
      category: "PRODUCTS",
      price: 550.0,
      priceType: "FIXED",
      currencyCode: "EUR",
      locationName: "Mitte, Berlin",
      buyerProtectionEnabled: true,
      attributes: {},
      tags: [],
      seoSlug: "protected-camera",
      promotionTier: "SPOTLIGHT",
      promoted: true,
      premiumPaymentMode: "PLAN_CREDIT",
      oneTimePaidAmount: 0,
      status: "ACTIVE",
      inquiriesCount: 0,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const orderId = `listing_protected_${BOB_UID}`;

  // Cannot create Safe-Meetup order when buyerProtectionEnabled == false
  await assertFails(
    bobDb.collection("orders").doc(`listing_unprotected_${BOB_UID}`).set({
      listingId: "listing_unprotected",
      listingTitle: "Cash Only Chair",
      buyerId: BOB_UID,
      buyerName: "Bob",
      sellerId: ALICE_UID,
      sellerName: "Alice",
      participantUids: [BOB_UID, ALICE_UID],
      amount: 90.0,
      currencyCode: "EUR",
      formattedAmount: "€90",
      safeZoneName: "Central Station",
      status: "ESCROW_HELD",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Buyer cannot reserve listing alone without creating paired order
  await assertFails(
    bobDb.collection("listings").doc("listing_protected").update({
      status: "RESERVED",
      updatedAt: pastDate(7000),
    })
  );

  // Atomic batch: buyer creates order + sets listing status to RESERVED
  const reserveBatch = bobDb.batch();
  reserveBatch.set(bobDb.collection("orders").doc(orderId), {
    listingId: "listing_protected",
    listingTitle: "Protected Camera",
    buyerId: BOB_UID,
    buyerName: "Bob",
    sellerId: ALICE_UID,
    sellerName: "Alice",
    participantUids: [BOB_UID, ALICE_UID],
    amount: 550.0,
    currencyCode: "EUR",
    formattedAmount: "€550",
    safeZoneName: "Central Station",
    status: "ESCROW_HELD",
    createdAt: ts,
    updatedAt: ts,
  });
  reserveBatch.update(bobDb.collection("listings").doc("listing_protected"), {
    status: "RESERVED",
    updatedAt: pastDate(6500),
  });
  await assertSucceeds(reserveBatch.commit());

  // Move to MEETUP_SCHEDULED, then buyer cancels and atomically releases listing to ACTIVE
  await assertSucceeds(
    aliceDb.collection("orders").doc(orderId).update({
      status: "MEETUP_SCHEDULED",
      updatedAt: pastDate(6000),
    })
  );
  const cancelBatch = bobDb.batch();
  cancelBatch.update(bobDb.collection("orders").doc(orderId), {
    status: "CANCELLED",
    updatedAt: pastDate(5500),
  });
  cancelBatch.update(bobDb.collection("listings").doc("listing_protected"), {
    status: "ACTIVE",
    updatedAt: pastDate(5500),
  });
  await assertSucceeds(cancelBatch.commit());

  // Buyer reactivates CANCELLED order -> ESCROW_HELD + RESERVED atomically
  const reactivateBatch = bobDb.batch();
  reactivateBatch.update(bobDb.collection("orders").doc(orderId), {
    status: "ESCROW_HELD",
    safeZoneName: "Alexanderplatz Desk",
    amount: 550.0,
    formattedAmount: "€550",
    listingTitle: "Protected Camera",
    buyerName: "Bob",
    sellerName: "Alice",
    updatedAt: pastDate(5000),
  });
  reactivateBatch.update(bobDb.collection("listings").doc("listing_protected"), {
    status: "RESERVED",
    updatedAt: pastDate(5000),
  });
  await assertSucceeds(reactivateBatch.commit());

  // Seller marks DELIVERED_CONFIRMED, then buyer completes RELEASED + SOLD atomically (clearing promo)
  await assertSucceeds(
    aliceDb.collection("orders").doc(orderId).update({
      status: "DELIVERED_CONFIRMED",
      updatedAt: pastDate(4500),
    })
  );
  const completeBatch = bobDb.batch();
  completeBatch.update(bobDb.collection("orders").doc(orderId), {
    status: "RELEASED",
    updatedAt: pastDate(4000),
  });
  completeBatch.update(bobDb.collection("listings").doc("listing_protected"), {
    status: "SOLD",
    promoted: false,
    promotionTier: "NONE",
    premiumPaymentMode: "NONE",
    oneTimePaidAmount: 0,
    updatedAt: pastDate(4000),
  });
  await assertSucceeds(completeBatch.commit());
});

// --- 11. Verified-Buyer Listing Comments & Q&A ---

test("ListingComments: blocks rating on QUESTION and unverified REVIEW; allows REVIEW after RELEASED order", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = pastDate(6000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("listings").doc("listing_cmt_1").set({
      sellerId: ALICE_UID,
      sellerName: "Alice",
      sellerAccountType: "PERSONAL",
      title: "Studio Keyboard",
      description: "Mechanical keyboard with tactile switches.",
      category: "PRODUCTS",
      price: 110.0,
      priceType: "FIXED",
      currencyCode: "EUR",
      locationName: "Mitte, Berlin",
      attributes: {},
      tags: [],
      seoSlug: "studio-keyboard",
      promotionTier: "NONE",
      promoted: false,
      status: "ACTIVE",
      inquiriesCount: 0,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // QUESTION cannot include a star rating
  await assertFails(
    bobDb.collection("listings").doc("listing_cmt_1").collection("comments").doc("q_bad").set({
      listingId: "listing_cmt_1",
      authorId: BOB_UID,
      authorName: "Bob",
      text: "Trying to sneak a star rating into Q&A",
      commentKind: "QUESTION",
      rating: 1,
      createdAt: ts,
    })
  );

  // REVIEW without completed order fails
  await assertFails(
    bobDb.collection("listings").doc("listing_cmt_1").collection("comments").doc("rev_unverified").set({
      listingId: "listing_cmt_1",
      authorId: BOB_UID,
      authorName: "Bob",
      text: "Fake review without purchase!",
      commentKind: "REVIEW",
      rating: 1,
      createdAt: ts,
    })
  );

  // Seed RELEASED order for Bob
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("orders").doc(`listing_cmt_1_${BOB_UID}`).set({
      listingId: "listing_cmt_1",
      listingTitle: "Studio Keyboard",
      buyerId: BOB_UID,
      buyerName: "Bob",
      sellerId: ALICE_UID,
      sellerName: "Alice",
      participantUids: [BOB_UID, ALICE_UID],
      amount: 110.0,
      currencyCode: "EUR",
      formattedAmount: "€110",
      safeZoneName: "Central Station",
      status: "RELEASED",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // Seller still cannot review their own listing
  await assertFails(
    aliceDb.collection("listings").doc("listing_cmt_1").collection("comments").doc("rev_self").set({
      listingId: "listing_cmt_1",
      authorId: ALICE_UID,
      authorName: "Alice",
      text: "Self five-star review",
      commentKind: "REVIEW",
      rating: 5,
      createdAt: ts,
    })
  );

  // Unrelated user Charlie still cannot review
  await assertFails(
    charlieDb.collection("listings").doc("listing_cmt_1").collection("comments").doc("rev_charlie").set({
      listingId: "listing_cmt_1",
      authorId: CHARLIE_UID,
      authorName: "Charlie",
      text: "Never bought it",
      commentKind: "REVIEW",
      rating: 2,
      createdAt: ts,
    })
  );

  // Verified buyer Bob can now post a REVIEW
  await assertSucceeds(
    bobDb.collection("listings").doc("listing_cmt_1").collection("comments").doc("rev_bob").set({
      listingId: "listing_cmt_1",
      authorId: BOB_UID,
      authorName: "Bob",
      text: "Keys feel crisp and meetup was right on time.",
      commentKind: "REVIEW",
      rating: 5,
      createdAt: ts,
    })
  );
});

// --- 12. Conversations Listing Validation, Atomic Batch, and Owner Account Deletion ---

test("Conversations & Account Deletion: validates listing sellerId/status, atomic initial message batch, and owner deletes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(8000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("listings").doc("listing_chat_active").set({
      sellerId: ALICE_UID,
      sellerName: "Alice",
      sellerAccountType: "PERSONAL",
      title: "Reading Lamp",
      description: "Warm brass desk lamp.",
      category: "PRODUCTS",
      price: 45.0,
      priceType: "FIXED",
      currencyCode: "EUR",
      locationName: "Mitte, Berlin",
      attributes: {},
      tags: [],
      seoSlug: "reading-lamp",
      promotionTier: "NONE",
      promoted: false,
      status: "ACTIVE",
      inquiriesCount: 0,
      createdAt: ts,
      updatedAt: ts,
    });
    await ctx.firestore().collection("listings").doc("listing_chat_sold").set({
      sellerId: ALICE_UID,
      sellerName: "Alice",
      sellerAccountType: "PERSONAL",
      title: "Sold Lamp",
      description: "Already sold item.",
      category: "PRODUCTS",
      price: 45.0,
      priceType: "FIXED",
      currencyCode: "EUR",
      locationName: "Mitte, Berlin",
      attributes: {},
      tags: [],
      seoSlug: "sold-lamp",
      promotionTier: "NONE",
      promoted: false,
      status: "SOLD",
      inquiriesCount: 0,
      createdAt: ts,
      updatedAt: ts,
    });
    await ctx.firestore().collection("sellers").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      neighborhood: "Mitte",
      accountType: "BUSINESS",
      monetizationPlan: "FREE",
      promoCredits: 3,
      createdAt: ts,
      updatedAt: ts,
    });
    await ctx.firestore().collection("businesses").doc(ALICE_UID).set({
      ownerId: ALICE_UID,
      businessName: "Alice Brass",
      categoryFocus: "PRODUCTS",
      neighborhood: "Mitte",
      seoSlug: "alice-brass",
      serviceTags: ["lamps"],
      active: true,
      planTier: "FREE",
      createdAt: ts,
      updatedAt: ts,
    });
    await ctx.firestore().collection("listings").doc("listing_chat_active").collection("media").doc("gallery").set({
      listingId: "listing_chat_active",
      photoUrls: ["data:image/webp;base64,lamp1"],
      updatedAt: ts,
    });
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("checkouts").doc("chk_del_1").set({
      userId: ALICE_UID,
      itemType: "PLAN_UPGRADE",
      itemLabel: "Pro Storefront",
      amount: 17.5,
      currencyCode: "EUR",
      formattedTotal: "€17.50",
      paymentMethodLabel: "Pending Billing Verification",
      status: "PENDING_PAYMENT_VERIFICATION",
      createdAt: ts,
    });
  });

  // Spoofed sellerId on conversation create MUST FAIL
  await assertFails(
    bobDb.collection("conversations").doc(`listing_chat_active_${BOB_UID}`).set({
      listingId: "listing_chat_active",
      listingTitle: "Reading Lamp",
      listingPriceLabel: "€45",
      listingCategory: "PRODUCTS",
      sellerId: CHARLIE_UID,
      sellerName: "Charlie",
      buyerId: BOB_UID,
      buyerName: "Bob",
      participantUids: [BOB_UID, CHARLIE_UID],
      lastMessageText: "Spoofing sellerId",
      lastSenderId: BOB_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Starting conversation on SOLD listing MUST FAIL
  await assertFails(
    bobDb.collection("conversations").doc(`listing_chat_sold_${BOB_UID}`).set({
      listingId: "listing_chat_sold",
      listingTitle: "Sold Lamp",
      listingPriceLabel: "€45",
      listingCategory: "PRODUCTS",
      sellerId: ALICE_UID,
      sellerName: "Alice",
      buyerId: BOB_UID,
      buyerName: "Bob",
      participantUids: [BOB_UID, ALICE_UID],
      lastMessageText: "Still available?",
      lastSenderId: BOB_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Atomic batch creating conversation + initial message SUCCEEDS
  const convId = `listing_chat_active_${BOB_UID}`;
  const convBatch = bobDb.batch();
  convBatch.set(bobDb.collection("conversations").doc(convId), {
    listingId: "listing_chat_active",
    listingTitle: "Reading Lamp",
    listingPriceLabel: "€45",
    listingCategory: "PRODUCTS",
    sellerId: ALICE_UID,
    sellerName: "Alice",
    buyerId: BOB_UID,
    buyerName: "Bob",
    participantUids: [BOB_UID, ALICE_UID],
    lastMessageText: "Can I pick up this lamp today?",
    lastSenderId: BOB_UID,
    createdAt: ts,
    updatedAt: ts,
  });
  convBatch.set(bobDb.collection("conversations").doc(convId).collection("messages").doc("msg_init"), {
    conversationId: convId,
    senderId: BOB_UID,
    senderName: "Bob",
    text: "Can I pick up this lamp today?",
    participantUids: [BOB_UID, ALICE_UID],
    createdAt: ts,
  });
  await assertSucceeds(convBatch.commit());

  // Outsider Bob cannot delete Alice's checkout, business, seller, or listing
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("checkouts").doc("chk_del_1").delete());
  await assertFails(bobDb.collection("businesses").doc(ALICE_UID).delete());
  await assertFails(bobDb.collection("sellers").doc(ALICE_UID).delete());
  await assertFails(bobDb.collection("listings").doc("listing_chat_active").delete());

  // Owner Alice can delete her own media, listing, checkout, business, and seller profile
  await assertSucceeds(aliceDb.collection("listings").doc("listing_chat_active").collection("media").doc("gallery").delete());
  await assertSucceeds(aliceDb.collection("listings").doc("listing_chat_active").delete());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("checkouts").doc("chk_del_1").delete());
  await assertSucceeds(aliceDb.collection("businesses").doc(ALICE_UID).delete());
  await assertSucceeds(aliceDb.collection("sellers").doc(ALICE_UID).delete());
});



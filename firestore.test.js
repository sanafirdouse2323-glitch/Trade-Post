const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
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

  // Cannot boost with PLAN_CREDIT without atomically deducting promoCredits
  await assertFails(
    aliceDb.collection("listings").doc("listing_1").update({
      promotionTier: "FEATURED_TOP",
      promoted: true,
      premiumPaymentMode: "PLAN_CREDIT",
      oneTimePaidAmount: 0,
      updatedAt: pastDate(3000),
    })
  );

  // Seller CAN boost using PLAN_CREDIT when paired with atomic credit deduction (3 -> 1)
  const boostBatch = aliceDb.batch();
  boostBatch.update(aliceDb.collection("listings").doc("listing_1"), {
    promotionTier: "FEATURED_TOP",
    promoted: true,
    premiumPaymentMode: "PLAN_CREDIT",
    oneTimePaidAmount: 0,
    updatedAt: pastDate(3000),
  });
  boostBatch.update(aliceDb.collection("sellers").doc(ALICE_UID), {
    promoCredits: 1,
    updatedAt: pastDate(3000),
  });
  await assertSucceeds(boostBatch.commit());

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

  // Legacy inquiry counts and the new verified counter cannot be changed
  // independently of a newly-created first inquiry conversation.
  await assertFails(
    bobDb.collection("listings").doc("listing_1").update({
      inquiriesCount: 1,
      updatedAt: pastDate(2500),
    })
  );
  await assertFails(
    bobDb.collection("listings").doc("listing_1").update({
      verifiedInquiryCount: 1,
      updatedAt: pastDate(2450),
    })
  );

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

test("Array validation checks indices 1..4/7, RESERVED listing transitions work, and /listings/{id}/media is owner-write protected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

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

  const reservedRef = aliceDb.collection("listings").doc("listing_res_1");
  const galleryRef = reservedRef.collection("media").doc("gallery");

  // Full 5-photo + 8-tag gallery update is committed together while the listing is ACTIVE.
  const galleryUpdate = aliceDb.batch();
  galleryUpdate.update(reservedRef, {
    photoUrls: [
      "data:image/webp;base64,p0",
      "data:image/webp;base64,p1",
      "data:image/webp;base64,p2",
      "data:image/webp;base64,p3",
      "data:image/webp;base64,p4"
    ],
    tags: ["t1", "t2", "t3", "t4", "t5", "t6", "t7", "t8"],
    updatedAt: pastDate(3500),
  });
  galleryUpdate.set(galleryRef, {
    listingId: "listing_res_1",
    photoUrls: [
      "data:image/webp;base64,p0",
      "data:image/webp;base64,p1",
      "data:image/webp;base64,p2",
      "data:image/webp;base64,p3",
      "data:image/webp;base64,p4"
    ],
    updatedAt: pastDate(3500),
  });
  await assertSucceeds(galleryUpdate.commit());

  await assertSucceeds(
    reservedRef.update({
      status: "RESERVED",
      updatedAt: pastDate(3000),
    })
  );

  // Buyers can still view a RESERVED listing and its existing gallery.
  await assertSucceeds(bobDb.collection("listings").doc("listing_res_1").get());
  await assertSucceeds(galleryRef.get());

  // Neither the seller nor a buyer can alter gallery content while RESERVED.
  await assertFails(galleryRef.set({
    listingId: "listing_res_1",
    photoUrls: ["data:image/webp;base64,tampered"],
    updatedAt: pastDate(2000),
  }));
  await assertFails(galleryRef.delete());
  await assertFails(reservedRef.update({
    photoUrls: ["data:image/webp;base64,tampered"],
    tags: ["changed"],
    updatedAt: pastDate(2000),
  }));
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
    photoUrl: "data:image/webp;base64,lamp_quote_ref",
    participantUids: [BOB_UID, ALICE_UID],
    createdAt: ts,
  });
  await assertSucceeds(convBatch.commit());

  // Oversized message photoUrl (> 140000 chars) MUST FAIL
  await assertFails(
    bobDb.collection("conversations").doc(convId).collection("messages").doc("msg_too_big").set({
      conversationId: convId,
      senderId: BOB_UID,
      senderName: "Bob",
      text: "Here is an oversized attachment",
      photoUrl: "x".repeat(140005),
      participantUids: [BOB_UID, ALICE_UID],
      createdAt: ts,
    })
  );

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

// --- 13. Unread Message Counts, Mark-Read Updates, and Admin Listing Moderation ---

test("Conversations unread counts & mark-read; Listings condition/expiresAt/PENDING/EXPIRED and admin moderation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const ts = pastDate(8000);
  const futureExpiry = new Date(Date.now() + 30 * 86400 * 1000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(ADMIN_UID).set({ role: "MODERATOR" });
  });

  // Seller creates ACTIVE listing with condition & expiresAt
  await assertSucceeds(
    aliceDb.collection("listings").doc("listing_mod_1").set({
      sellerId: ALICE_UID,
      sellerName: "Alice",
      sellerAccountType: "PERSONAL",
      title: "Road Bike 54cm",
      description: "Lightweight commuter bike ready for pickup.",
      category: "VEHICLES",
      condition: "Like New",
      price: 480.0,
      priceType: "FIXED",
      currencyCode: "USD",
      locationName: "Austin, TX",
      countryCode: "US",
      attributes: { year: "2022", mileage: "420 mi" },
      tags: ["bike"],
      seoSlug: "road-bike-54cm",
      promotionTier: "NONE",
      promoted: false,
      status: "ACTIVE",
      inquiriesCount: 0,
      verifiedInquiryCount: 0,
      expiresAt: futureExpiry,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Buyer creates the conversation, first message and one inquiry count together.
  const convId = `listing_mod_1_${BOB_UID}`;
  const firstInquiryBatch = bobDb.batch();
  firstInquiryBatch.set(bobDb.collection("conversations").doc(convId), {
    listingId: "listing_mod_1",
    listingTitle: "Road Bike 54cm",
    listingPriceLabel: "$480",
    listingCategory: "VEHICLES",
    sellerId: ALICE_UID,
    sellerName: "Alice",
    buyerId: BOB_UID,
    buyerName: "Bob",
    participantUids: [BOB_UID, ALICE_UID],
    lastMessageText: "Is it still available?",
    lastSenderId: BOB_UID,
    buyerUnreadCount: 0,
    sellerUnreadCount: 1,
    createdAt: ts,
    updatedAt: ts,
  });
  firstInquiryBatch.set(
    bobDb.collection("conversations").doc(convId).collection("messages").doc("initial"),
    {
      conversationId: convId,
      senderId: BOB_UID,
      senderName: "Bob",
      text: "Is it still available?",
      participantUids: [BOB_UID, ALICE_UID],
      createdAt: ts,
    }
  );
  firstInquiryBatch.update(bobDb.collection("listings").doc("listing_mod_1"), {
    verifiedInquiryCount: 1,
    updatedAt: pastDate(7000),
  });
  await assertSucceeds(firstInquiryBatch.commit());

  // The same buyer cannot increment a listing again without a new conversation.
  await assertFails(
    bobDb.collection("listings").doc("listing_mod_1").update({
      verifiedInquiryCount: 2,
      updatedAt: pastDate(6500),
    })
  );

  // A conversation without its first message cannot increase Popular ranking.
  const charlieConvId = `listing_mod_1_${CHARLIE_UID}`;
  const emptyConversationBatch = charlieDb.batch();
  emptyConversationBatch.set(charlieDb.collection("conversations").doc(charlieConvId), {
    listingId: "listing_mod_1",
    listingTitle: "Road Bike 54cm",
    listingPriceLabel: "$480",
    listingCategory: "VEHICLES",
    sellerId: ALICE_UID,
    sellerName: "Alice",
    buyerId: CHARLIE_UID,
    buyerName: "Charlie",
    participantUids: [CHARLIE_UID, ALICE_UID],
    lastMessageText: "Can I view the bike?",
    lastSenderId: CHARLIE_UID,
    buyerUnreadCount: 0,
    sellerUnreadCount: 1,
    createdAt: ts,
    updatedAt: ts,
  });
  emptyConversationBatch.update(charlieDb.collection("listings").doc("listing_mod_1"), {
    verifiedInquiryCount: 2,
    updatedAt: pastDate(6200),
  });
  await assertFails(emptyConversationBatch.commit());

  // A different buyer may add one additional genuine first-time inquiry.
  const secondInquiryBatch = charlieDb.batch();
  secondInquiryBatch.set(charlieDb.collection("conversations").doc(charlieConvId), {
    listingId: "listing_mod_1",
    listingTitle: "Road Bike 54cm",
    listingPriceLabel: "$480",
    listingCategory: "VEHICLES",
    sellerId: ALICE_UID,
    sellerName: "Alice",
    buyerId: CHARLIE_UID,
    buyerName: "Charlie",
    participantUids: [CHARLIE_UID, ALICE_UID],
    lastMessageText: "Can I view the bike?",
    lastSenderId: CHARLIE_UID,
    buyerUnreadCount: 0,
    sellerUnreadCount: 1,
    createdAt: ts,
    updatedAt: ts,
  });
  secondInquiryBatch.set(
    charlieDb.collection("conversations").doc(charlieConvId).collection("messages").doc("initial"),
    {
      conversationId: charlieConvId,
      senderId: CHARLIE_UID,
      senderName: "Charlie",
      text: "Can I view the bike?",
      participantUids: [CHARLIE_UID, ALICE_UID],
      createdAt: ts,
    }
  );
  secondInquiryBatch.update(charlieDb.collection("listings").doc("listing_mod_1"), {
    verifiedInquiryCount: 2,
    updatedAt: pastDate(6000),
  });
  await assertSucceeds(secondInquiryBatch.commit());

  // Seller cannot tamper with buyer's unread count via mark-read
  await assertFails(
    aliceDb.collection("conversations").doc(convId).update({
      buyerUnreadCount: 0,
    })
  );

  // Seller cannot mutate lastMessageText during a mark-read-only update without setting lastSenderId to self
  await assertFails(
    aliceDb.collection("conversations").doc(convId).update({
      sellerUnreadCount: 0,
      lastMessageText: "Tampered text",
    })
  );

  // Seller marks own unread count to 0
  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).update({
      sellerUnreadCount: 0,
    })
  );

  // Seller cannot overwrite cached listingTitle / listingPriceLabel on conversation update
  await assertFails(
    aliceDb.collection("conversations").doc(convId).update({
      lastMessageText: "Changed title",
      lastSenderId: ALICE_UID,
      listingTitle: "Tampered Title",
      listingPriceLabel: "$1",
      updatedAt: pastDate(2100),
    })
  );

  // Seller replies -> buyerUnreadCount increments to 1
  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).update({
      lastMessageText: "Yes, free this evening.",
      lastSenderId: ALICE_UID,
      buyerUnreadCount: 1,
      sellerUnreadCount: 0,
      updatedAt: pastDate(2000),
    })
  );

  // Seller cannot clear buyer's unread count while sending a reply
  await assertFails(
    aliceDb.collection("conversations").doc(convId).update({
      lastMessageText: "Clearing your unread",
      lastSenderId: ALICE_UID,
      buyerUnreadCount: 0,
      sellerUnreadCount: 0,
      updatedAt: pastDate(1900),
    })
  );

  // Buyer marks own unread count to 0
  await assertSucceeds(
    bobDb.collection("conversations").doc(convId).update({
      buyerUnreadCount: 0,
    })
  );

  // Non-admin Bob cannot moderate Alice's listing status
  await assertFails(
    bobDb.collection("listings").doc("listing_mod_1").update({
      status: "PAUSED",
      updatedAt: pastDate(1500),
    })
  );

  // Admin moderator CAN read & pause/expire a reported listing
  await assertSucceeds(adminDb.collection("listings").doc("listing_mod_1").get());
  await assertSucceeds(
    adminDb.collection("listings").doc("listing_mod_1").update({
      status: "PAUSED",
      promoted: false,
      promotionTier: "NONE",
      premiumPaymentMode: "NONE",
      oneTimePaidAmount: 0,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("listings").doc("listing_mod_1").update({
      status: "EXPIRED",
      updatedAt: pastDate(500),
    })
  );
});

test("ProfileReview: allows optional reasonTag and single public sellerReply by reviewed seller", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(8000);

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

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("orders").doc("listing_rev_1_" + BOB_UID).set({
      listingId: "listing_rev_1",
      listingTitle: "Oak Stool",
      buyerId: BOB_UID,
      buyerName: "Bob",
      sellerId: ALICE_UID,
      sellerName: "Alice",
      participantUids: [BOB_UID, ALICE_UID],
      amount: 45,
      currencyCode: "EUR",
      formattedAmount: "€45",
      safeZoneName: "Central Station",
      status: "RELEASED",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const reviewId = "listing_rev_1_" + BOB_UID + "_" + BOB_UID;
  const reviewRefAlice = aliceDb.collection("sellers").doc(ALICE_UID).collection("reviews").doc(reviewId);
  const reviewRefBob = bobDb.collection("sellers").doc(ALICE_UID).collection("reviews").doc(reviewId);

  await assertSucceeds(
    reviewRefBob.set({
      targetUserId: ALICE_UID,
      reviewerId: BOB_UID,
      reviewerName: "Bob",
      orderId: "listing_rev_1_" + BOB_UID,
      rating: 2,
      sentiment: "NEGATIVE",
      reasonTag: "LATE_NO_SHOW",
      comment: "Arrived 25 minutes late to pickup.",
      listingTitle: "Oak Stool",
      createdAt: pastDate(5000),
    })
  );

  // Reviewer cannot edit own review or post sellerReply
  await assertFails(
    reviewRefBob.update({
      sellerReply: "Sorry!",
      sellerReplyAt: pastDate(4000),
    })
  );

  // Reviewed seller cannot edit buyer's rating or comment alongside sellerReply
  await assertFails(
    reviewRefAlice.update({
      rating: 5,
      sellerReply: "Thanks for the feedback",
      sellerReplyAt: pastDate(4000),
    })
  );

  // Reviewed seller CAN post one public reply
  await assertSucceeds(
    reviewRefAlice.update({
      sellerReply: "Apologies for the tram delay that day—thank you for waiting!",
      sellerReplyAt: pastDate(3000),
    })
  );

  // Second reply/edit is blocked
  await assertFails(
    reviewRefAlice.update({
      sellerReply: "Trying to overwrite reply",
      sellerReplyAt: pastDate(2000),
    })
  );
});

// --- 14. Bidirectional Blocking, Reserved Delete Protection, 2-Way Reviews, Admin Dispute Resolution & New Fields ---

test("Bidirectional block enforcement blocks chat & orders; RESERVED listing cannot be deleted", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = pastDate(9000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("listings").doc("listing_blk_1").set({
      sellerId: ALICE_UID,
      sellerName: "Alice",
      sellerAccountType: "PERSONAL",
      title: "Vintage Kettle",
      description: "Clean brushed steel kettle.",
      category: "PRODUCTS",
      price: 35,
      previousPrice: 48,
      priceType: "FIXED",
      currencyCode: "EUR",
      locationName: "Berlin",
      attributes: {},
      tags: ["kitchen"],
      seoSlug: "vintage-kettle",
      promotionTier: "NONE",
      promoted: false,
      status: "ACTIVE",
      inquiriesCount: 0,
      sellerShowLastSeen: false,
      createdAt: ts,
      updatedAt: ts,
    });
    await ctx.firestore().collection("listings").doc("listing_reserved_1").set({
      sellerId: ALICE_UID,
      sellerName: "Alice",
      sellerAccountType: "PERSONAL",
      title: "Reserved Table",
      description: "Reserved for pickup.",
      category: "PRODUCTS",
      price: 80,
      priceType: "FIXED",
      currencyCode: "EUR",
      locationName: "Berlin",
      attributes: {},
      tags: ["furniture"],
      seoSlug: "reserved-table",
      promotionTier: "NONE",
      promoted: false,
      status: "RESERVED",
      inquiriesCount: 1,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // Seller CANNOT delete or edit a RESERVED listing, or mark it sold outside
  // the buyer/order completion transition.
  const reservedRef = aliceDb.collection("listings").doc("listing_reserved_1");
  await assertFails(reservedRef.delete());
  await assertFails(reservedRef.update({
    title: "Changed while reserved",
    updatedAt: pastDate(8500),
  }));
  await assertFails(reservedRef.update({
    status: "SOLD",
    promoted: false,
    promotionTier: "NONE",
    premiumPaymentMode: "NONE",
    oneTimePaidAmount: 0,
    updatedAt: pastDate(8400),
  }));
  // Buyers cannot start a new conversation once an advertisement is reserved.
  await assertFails(
    bobDb.collection("conversations").doc(`listing_reserved_1_${BOB_UID}`).set({
      listingId: "listing_reserved_1",
      listingTitle: "Reserved Table",
      listingPriceLabel: "€80",
      listingCategory: "PRODUCTS",
      sellerId: ALICE_UID,
      sellerName: "Alice",
      buyerId: BOB_UID,
      buyerName: "Bob",
      participantUids: [BOB_UID, ALICE_UID],
      lastMessageText: "Can I make an offer?",
      lastSenderId: BOB_UID,
      buyerUnreadCount: 0,
      sellerUnreadCount: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // A manual reservation may be released, but only through a status-only update.
  await assertSucceeds(reservedRef.update({
    status: "ACTIVE",
    updatedAt: pastDate(8300),
  }));

  // Seller reservation controls still work, but only change status.
  const manualReserveRef = aliceDb.collection("listings").doc("listing_blk_1");
  await assertSucceeds(manualReserveRef.update({
    status: "RESERVED",
    updatedAt: pastDate(8200),
  }));
  await assertFails(manualReserveRef.update({
    price: 30,
    updatedAt: pastDate(8100),
  }));
  await assertSucceeds(manualReserveRef.update({
    status: "ACTIVE",
    updatedAt: pastDate(8000),
  }));

  // Alice blocks Bob
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("blocked").doc(BOB_UID).set({
      userId: ALICE_UID,
      blockedUserId: BOB_UID,
      blockedName: "Bob",
      reason: "Spam",
      createdAt: ts,
    })
  );

  // Blocked user Bob CANNOT start a conversation on Alice's listing
  await assertFails(
    bobDb.collection("conversations").doc(`listing_blk_1_${BOB_UID}`).set({
      listingId: "listing_blk_1",
      listingTitle: "Vintage Kettle",
      listingPriceLabel: "€35",
      listingCategory: "PRODUCTS",
      sellerId: ALICE_UID,
      sellerName: "Alice",
      buyerId: BOB_UID,
      buyerName: "Bob",
      participantUids: [BOB_UID, ALICE_UID],
      lastMessageText: "Hello",
      lastSenderId: BOB_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Blocked user Bob CANNOT create an escrow order on Alice's listing
  await assertFails(
    bobDb.collection("orders").doc(`listing_blk_1_${BOB_UID}`).set({
      listingId: "listing_blk_1",
      listingTitle: "Vintage Kettle",
      buyerId: BOB_UID,
      buyerName: "Bob",
      sellerId: ALICE_UID,
      sellerName: "Alice",
      participantUids: [BOB_UID, ALICE_UID],
      amount: 35,
      currencyCode: "EUR",
      formattedAmount: "€35",
      safeZoneName: "Central Station",
      status: "ESCROW_HELD",
      handoffPin: "4821",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Unblocked user Charlie CAN start chat and create an order with handoffPin
  const charlieConvId = `listing_blk_1_${CHARLIE_UID}`;
  const charlieBatch = charlieDb.batch();
  charlieBatch.set(charlieDb.collection("conversations").doc(charlieConvId), {
    listingId: "listing_blk_1",
    listingTitle: "Vintage Kettle",
    listingPriceLabel: "€35",
    listingCategory: "PRODUCTS",
    sellerId: ALICE_UID,
    sellerName: "Alice",
    buyerId: CHARLIE_UID,
    buyerName: "Charlie",
    participantUids: [CHARLIE_UID, ALICE_UID],
    lastMessageText: "Can I buy this?",
    lastSenderId: CHARLIE_UID,
    createdAt: ts,
    updatedAt: ts,
  });
  charlieBatch.set(charlieDb.collection("conversations").doc(charlieConvId).collection("messages").doc("m1"), {
    conversationId: charlieConvId,
    senderId: CHARLIE_UID,
    senderName: "Charlie",
    text: "Can I buy this?",
    participantUids: [CHARLIE_UID, ALICE_UID],
    createdAt: ts,
  });
  await assertSucceeds(charlieBatch.commit());

  await assertSucceeds(
    charlieDb.collection("orders").doc(`listing_blk_1_${CHARLIE_UID}`).set({
      listingId: "listing_blk_1",
      listingTitle: "Vintage Kettle",
      buyerId: CHARLIE_UID,
      buyerName: "Charlie",
      sellerId: ALICE_UID,
      sellerName: "Alice",
      participantUids: [CHARLIE_UID, ALICE_UID],
      amount: 35,
      currencyCode: "EUR",
      formattedAmount: "€35",
      safeZoneName: "Central Station",
      status: "ESCROW_HELD",
      handoffPin: "7391",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("2-way buyer/seller review parity, privacy/business fields, and admin DISPUTED resolution", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const ts = pastDate(8000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(ADMIN_UID).set({ role: "MODERATOR" });
    await ctx.firestore().collection("orders").doc(`listing_2way_${BOB_UID}`).set({
      listingId: "listing_2way",
      listingTitle: "Espresso Grinder",
      buyerId: BOB_UID,
      buyerName: "Bob",
      sellerId: ALICE_UID,
      sellerName: "Alice",
      participantUids: [BOB_UID, ALICE_UID],
      amount: 120,
      currencyCode: "EUR",
      formattedAmount: "€120",
      safeZoneName: "Library Plaza",
      status: "RELEASED",
      handoffPin: "2468",
      createdAt: ts,
      updatedAt: ts,
    });
    await ctx.firestore().collection("orders").doc(`listing_disp_${BOB_UID}`).set({
      listingId: "listing_disp",
      listingTitle: "Tablet Pro",
      buyerId: BOB_UID,
      buyerName: "Bob",
      sellerId: ALICE_UID,
      sellerName: "Alice",
      participantUids: [BOB_UID, ALICE_UID],
      amount: 300,
      currencyCode: "EUR",
      formattedAmount: "€300",
      safeZoneName: "Library Plaza",
      status: "MEETUP_SCHEDULED",
      handoffPin: "9912",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // SellerProfile with showLastSeen=false + BusinessPage with returnPolicy & invoiceAvailable
  await assertSucceeds(
    aliceDb.collection("sellers").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Studio",
      neighborhood: "Mitte",
      accountType: "PERSONAL",
      monetizationPlan: "FREE",
      promoCredits: 3,
      showLastSeen: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("businesses").doc(ALICE_UID).set({
      ownerId: ALICE_UID,
      businessName: "Alice Coffee Gear",
      categoryFocus: "PRODUCTS",
      neighborhood: "Mitte",
      hoursText: "Mon-Sat 9am-6pm",
      returnPolicy: "7-day pickup inspection guarantee",
      invoiceAvailable: true,
      seoSlug: "alice-coffee-gear",
      serviceTags: ["coffee"],
      active: true,
      planTier: "FREE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Seller Alice CAN review Buyer Bob with BUYER_REVIEW on a RELEASED order
  await assertSucceeds(
    aliceDb.collection("sellers").doc(BOB_UID).collection("reviews").doc(`listing_2way_${BOB_UID}_${ALICE_UID}`).set({
      targetUserId: BOB_UID,
      reviewerId: ALICE_UID,
      reviewerName: "Alice",
      orderId: `listing_2way_${BOB_UID}`,
      reviewRole: "BUYER_REVIEW",
      rating: 5,
      sentiment: "POSITIVE",
      reasonTag: "SHOWED_ON_TIME",
      comment: "Punctual buyer, smooth cashless confirmation.",
      listingTitle: "Espresso Grinder",
      createdAt: pastDate(5000),
    })
  );

  // Buyer Bob CANNOT fake a BUYER_REVIEW against himself or impersonate seller
  await assertFails(
    bobDb.collection("sellers").doc(ALICE_UID).collection("reviews").doc(`listing_2way_${BOB_UID}_${BOB_UID}`).set({
      targetUserId: ALICE_UID,
      reviewerId: BOB_UID,
      reviewerName: "Bob",
      orderId: `listing_2way_${BOB_UID}`,
      reviewRole: "BUYER_REVIEW",
      rating: 5,
      sentiment: "POSITIVE",
      comment: "Wrong role test.",
      createdAt: pastDate(4500),
    })
  );

  // Participant moves order to DISPUTED with disputeReason
  await assertSucceeds(
    bobDb.collection("orders").doc(`listing_disp_${BOB_UID}`).update({
      status: "DISPUTED",
      safeZoneName: "Library Plaza",
      disputeReason: "Item screen had crack not shown in listing photos.",
      updatedAt: pastDate(3000),
    })
  );

  // Participant CANNOT resolve their own DISPUTED order or set disputeResolutionNote
  await assertFails(
    bobDb.collection("orders").doc(`listing_disp_${BOB_UID}`).update({
      status: "CANCELLED",
      safeZoneName: "Library Plaza",
      disputeResolutionNote: "Self resolved",
      updatedAt: pastDate(2000),
    })
  );

  // Admin CAN resolve DISPUTED order to CANCELLED with disputeResolutionNote
  await assertSucceeds(
    adminDb.collection("orders").doc(`listing_disp_${BOB_UID}`).update({
      status: "CANCELLED",
      disputeResolutionNote: "Verified photo evidence; refunded & released listing reservation.",
      updatedAt: pastDate(1000),
    })
  );
});







// --- Advertising campaigns: advertiser ownership, admin-only billing lifecycle, and public live ads ---

test("Advertising campaigns: advertisers cannot self-quote or publish; only admins can verify and publish", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const ts = pastDate(5000);
  const campaignRef = aliceDb.collection("adCampaigns").doc("campaign_ads_1");

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(ADMIN_UID).set({ role: "MODERATOR" });
  });

  const submittedCampaign = {
    advertiserId: ALICE_UID,
    advertiserName: "Alice",
    businessName: "Maple Oak Studio",
    headline: "Custom solid-oak furniture",
    description: "Visit our local workshop for handmade tables and shelves.",
    imageUrl: "https://example.com/maple-oak-banner.jpg",
    destinationUrl: "https://example.com/maple-oak",
    placements: ["HOMEPAGE_HERO", "CATEGORY_BANNER"],
    categoryTargets: ["home_personal"],
    countryCode: "US",
    state: "TX",
    city: "Austin",
    locality: "North Loop",
    requestedDurationDays: 7,
    quotedPrice: 0,
    currencyCode: "",
    paymentStatus: "UNQUOTED",
    status: "SUBMITTED",
    adminNotes: "",
    reviewedBy: "",
    createdAt: ts,
    updatedAt: ts,
  };

  await assertSucceeds(campaignRef.set(submittedCampaign));
  await assertFails(bobDb.collection("adCampaigns").doc("campaign_ads_1").get());
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("adCampaigns").doc("campaign_ads_1").get());

  // Advertiser cannot alter quote, payment status, publication status or admin notes.
  await assertFails(campaignRef.update({
    status: "LIVE",
    paymentStatus: "VERIFIED",
    quotedPrice: 1,
    updatedAt: pastDate(4000),
  }));
  await assertFails(campaignRef.update({
    quotedPrice: 99,
    currencyCode: "USD",
    updatedAt: pastDate(3900),
  }));

  // Advertisers cannot create a pre-approved or pre-paid campaign.
  await assertFails(
    aliceDb.collection("adCampaigns").doc("campaign_ads_forged").set({
      ...submittedCampaign,
      status: "LIVE",
      paymentStatus: "VERIFIED",
      quotedPrice: 99,
      currencyCode: "USD",
    })
  );

  // Admin quotes the request and provides payment instructions.
  const adminCampaignRef = adminDb.collection("adCampaigns").doc("campaign_ads_1");
  await assertSucceeds(adminCampaignRef.update({
    status: "PAYMENT_PENDING",
    paymentStatus: "AWAITING_MANUAL_CONFIRMATION",
    quotedPrice: 75,
    currencyCode: "USD",
    adminNotes: "Pay using the verified business payment instructions.",
    reviewedBy: ADMIN_UID,
    updatedAt: pastDate(3000),
  }));

  // A non-admin cannot confirm payment or approve campaign publication.
  await assertFails(campaignRef.update({
    paymentStatus: "VERIFIED",
    reviewedBy: ALICE_UID,
    updatedAt: pastDate(2500),
  }));
  await assertFails(campaignRef.update({
    status: "LIVE",
    startAt: pastDate(2000),
    endAt: new Date(Date.now() + 7 * 86400000),
    reviewedBy: ALICE_UID,
    updatedAt: pastDate(2000),
  }));

  // Payment verification is a separate admin action.
  await assertSucceeds(adminCampaignRef.update({
    paymentStatus: "VERIFIED",
    reviewedBy: ADMIN_UID,
    updatedAt: pastDate(1800),
  }));

  // Publishing still requires a verified payment and a valid active window.
  await assertSucceeds(adminCampaignRef.update({
    status: "LIVE",
    startAt: pastDate(1500),
    endAt: new Date(Date.now() + 7 * 86400000),
    reviewedBy: ADMIN_UID,
    updatedAt: pastDate(1400),
  }));

  // Published, verified adverts are visible to other signed-in marketplace users.
  await assertSucceeds(bobDb.collection("adCampaigns")
    .where("status", "==", "LIVE")
    .where("paymentStatus", "==", "VERIFIED")
    .get());
  await assertSucceeds(bobDb.collection("adCampaigns").doc("campaign_ads_1").get());
  await assertSucceeds(unauthDb.collection("adCampaigns")
    .where("status", "==", "LIVE")
    .where("paymentStatus", "==", "VERIFIED")
    .get());

  // A second campaign cannot be published until its payment is verified.
  const unpaidRef = aliceDb.collection("adCampaigns").doc("campaign_ads_unpaid");
  const adminUnpaidRef = adminDb.collection("adCampaigns").doc("campaign_ads_unpaid");
  await assertSucceeds(unpaidRef.set({
    ...submittedCampaign,
    createdAt: pastDate(1300),
    updatedAt: pastDate(1300),
  }));
  await assertSucceeds(adminUnpaidRef.update({
    status: "PAYMENT_PENDING",
    paymentStatus: "AWAITING_MANUAL_CONFIRMATION",
    quotedPrice: 50,
    currencyCode: "USD",
    adminNotes: "Awaiting payment.",
    reviewedBy: ADMIN_UID,
    updatedAt: pastDate(1200),
  }));
  await assertFails(adminUnpaidRef.update({
    status: "LIVE",
    startAt: pastDate(1000),
    endAt: new Date(Date.now() + 7 * 86400000),
    reviewedBy: ADMIN_UID,
    updatedAt: pastDate(900),
  }));

  // All 12 live categories including community and boats are accepted; unknown IDs fail.
  await assertSucceeds(aliceDb.collection("adCampaigns").doc("campaign_ads_comm_boats").set({
    ...submittedCampaign,
    categoryTargets: ["community", "boats"],
    createdAt: pastDate(800),
    updatedAt: pastDate(800),
  }));
  await assertFails(aliceDb.collection("adCampaigns").doc("campaign_ads_bad_cat").set({
    ...submittedCampaign,
    categoryTargets: ["nonexistent_category"],
    createdAt: pastDate(700),
    updatedAt: pastDate(700),
  }));

  // Brand-new listings cannot be created directly in terminal or reserved states.
  const baseListing = {
    sellerId: ALICE_UID,
    sellerName: "Alice",
    sellerAccountType: "PERSONAL",
    title: "Status Check Bike",
    description: "Clean city commuter bike ready to ride.",
    category: "PRODUCTS",
    price: 120,
    priceType: "FIXED",
    locationName: "North Loop",
    attributes: {},
    tags: ["bike"],
    seoSlug: "status-check-bike",
    promotionTier: "NONE",
    promoted: false,
    inquiriesCount: 0,
    createdAt: pastDate(600),
    updatedAt: pastDate(600),
  };
  for (const badStatus of ["RESERVED", "SOLD", "EXPIRED"]) {
    await assertFails(
      aliceDb.collection("listings").doc(`listing_bad_init_${badStatus.toLowerCase()}`).set({
        ...baseListing,
        status: badStatus,
      })
    );
  }
});

test("Expired ACTIVE listings cannot start buyer inquiries or escrow orders", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);
  const expiredAt = pastDate(1000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("listings").doc("listing_expired_1").set({
      sellerId: ALICE_UID,
      sellerName: "Alice",
      sellerAccountType: "PERSONAL",
      title: "Expired Camera",
      description: "Camera listing whose expiry has passed.",
      category: "PRODUCTS",
      price: 50,
      priceType: "FIXED",
      currencyCode: "USD",
      locationName: "Austin",
      attributes: {},
      tags: ["camera"],
      photoUrls: [],
      seoSlug: "expired-camera",
      promotionTier: "NONE",
      promoted: false,
      status: "ACTIVE",
      inquiriesCount: 0,
      verifiedInquiryCount: 0,
      buyerProtectionEnabled: true,
      expiresAt: expiredAt,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const conversationId = "listing_expired_1_" + BOB_UID;
  const inquiryBatch = bobDb.batch();
  inquiryBatch.set(bobDb.collection("conversations").doc(conversationId), {
    listingId: "listing_expired_1",
    listingTitle: "Expired Camera",
    listingPriceLabel: "$50",
    listingCategory: "PRODUCTS",
    sellerId: ALICE_UID,
    sellerName: "Alice",
    buyerId: BOB_UID,
    buyerName: "Bob",
    participantUids: [BOB_UID, ALICE_UID],
    lastMessageText: "Is this still available?",
    lastSenderId: BOB_UID,
    buyerUnreadCount: 0,
    sellerUnreadCount: 1,
    createdAt: ts,
    updatedAt: ts,
  });
  inquiryBatch.set(
    bobDb.collection("conversations").doc(conversationId).collection("messages").doc("initial"),
    {
      conversationId,
      senderId: BOB_UID,
      senderName: "Bob",
      text: "Is this still available?",
      participantUids: [BOB_UID, ALICE_UID],
      createdAt: ts,
    }
  );
  inquiryBatch.update(bobDb.collection("listings").doc("listing_expired_1"), {
    verifiedInquiryCount: 1,
    updatedAt: ts,
  });
  await assertFails(inquiryBatch.commit());

  await assertFails(
    bobDb.collection("orders").doc("listing_expired_1_" + BOB_UID).set({
      listingId: "listing_expired_1",
      listingTitle: "Expired Camera",
      buyerId: BOB_UID,
      buyerName: "Bob",
      sellerId: ALICE_UID,
      sellerName: "Alice",
      participantUids: [BOB_UID, ALICE_UID],
      amount: 50,
      currencyCode: "USD",
      formattedAmount: "$50",
      safeZoneName: "Public Meetup Point",
      status: "ESCROW_HELD",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // An expired listing cannot be edited without assigning a future expiry.
  const expiredListingRef = aliceDb.collection("listings").doc("listing_expired_1");
  await assertFails(expiredListingRef.update({
    title: "Attempted edit without renewal",
    updatedAt: pastDate(900),
  }));
  await assertSucceeds(expiredListingRef.update({
    title: "Renewed Camera",
    expiresAt: new Date(Date.now() + 7 * 86400000),
    updatedAt: pastDate(800),
  }));

  // Once renewed, the same first-time inquiry transaction becomes valid.
  const renewedInquiryBatch = bobDb.batch();
  renewedInquiryBatch.set(bobDb.collection("conversations").doc(conversationId), {
    listingId: "listing_expired_1",
    listingTitle: "Renewed Camera",
    listingPriceLabel: "$50",
    listingCategory: "PRODUCTS",
    sellerId: ALICE_UID,
    sellerName: "Alice",
    buyerId: BOB_UID,
    buyerName: "Bob",
    participantUids: [BOB_UID, ALICE_UID],
    lastMessageText: "Is this still available?",
    lastSenderId: BOB_UID,
    buyerUnreadCount: 0,
    sellerUnreadCount: 1,
    createdAt: ts,
    updatedAt: ts,
  });
  renewedInquiryBatch.set(
    bobDb.collection("conversations").doc(conversationId).collection("messages").doc("initial"),
    {
      conversationId,
      senderId: BOB_UID,
      senderName: "Bob",
      text: "Is this still available?",
      participantUids: [BOB_UID, ALICE_UID],
      createdAt: ts,
    }
  );
  renewedInquiryBatch.update(bobDb.collection("listings").doc("listing_expired_1"), {
    verifiedInquiryCount: 1,
    updatedAt: pastDate(700),
  });
  await assertSucceeds(renewedInquiryBatch.commit());
});

test("Listing creation and gallery creation can succeed in one atomic batch", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(2000);
  const listingRef = aliceDb.collection("listings").doc("listing_gallery_atomic");
  const galleryRef = listingRef.collection("media").doc("gallery");
  const batch = aliceDb.batch();

  batch.set(listingRef, {
    sellerId: ALICE_UID,
    sellerName: "Alice",
    sellerAccountType: "PERSONAL",
    title: "Atomic Gallery Listing",
    description: "A listing and its gallery are saved together.",
    category: "PRODUCTS",
    price: 25,
    priceType: "FIXED",
    currencyCode: "USD",
    locationName: "Austin",
    attributes: {},
    tags: ["gallery"],
    photoUrls: ["data:image/webp;base64,cover"],
    seoSlug: "atomic-gallery-listing",
    promotionTier: "NONE",
    promoted: false,
    status: "ACTIVE",
    inquiriesCount: 0,
    verifiedInquiryCount: 0,
    expiresAt: new Date(Date.now() + 86400000),
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(galleryRef, {
    listingId: "listing_gallery_atomic",
    photoUrls: [
      "data:image/webp;base64,cover",
      "data:image/webp;base64,detail"
    ],
    updatedAt: ts,
  });

  await assertSucceeds(batch.commit());
  await assertSucceeds(bobDb.collection("listings").doc("listing_gallery_atomic").get());
  await assertSucceeds(bobDb.collection("listings").doc("listing_gallery_atomic").collection("media").doc("gallery").get());

  // A rejected gallery write must also reject the paired listing update.
  const rejectedBatch = aliceDb.batch();
  rejectedBatch.update(listingRef, {
    title: "This update must roll back",
    updatedAt: pastDate(1000),
  });
  rejectedBatch.set(galleryRef, {
    listingId: "listing_gallery_atomic",
    photoUrls: ["x".repeat(140005)],
    updatedAt: pastDate(1000),
  });
  await assertFails(rejectedBatch.commit());
  const finalListing = await listingRef.get();
  assert.equal(finalListing.data().title, "Atomic Gallery Listing");
});

test("Owner can delete a sold listing and its gallery in one atomic batch", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const listingRef = aliceDb.collection("listings").doc("listing_delete_gallery_atomic");
  const galleryRef = listingRef.collection("media").doc("gallery");

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("listings").doc("listing_delete_gallery_atomic").set({
      sellerId: ALICE_UID,
      status: "SOLD",
    });
    await ctx.firestore().collection("listings").doc("listing_delete_gallery_atomic")
      .collection("media").doc("gallery").set({
        listingId: "listing_delete_gallery_atomic",
        photoUrls: ["data:image/webp;base64,cover"],
        updatedAt: pastDate(500),
      });
  });

  const batch = aliceDb.batch();
  batch.delete(galleryRef);
  batch.delete(listingRef);
  await assertSucceeds(batch.commit());

  let remaining = { listingExists: true, galleryExists: true };
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const [listing, gallery] = await Promise.all([
      db.collection("listings").doc("listing_delete_gallery_atomic").get(),
      db.collection("listings").doc("listing_delete_gallery_atomic")
        .collection("media").doc("gallery").get(),
    ]);
    remaining = { listingExists: listing.exists, galleryExists: gallery.exists };
  });
  assert.equal(remaining.listingExists, false);
  assert.equal(remaining.galleryExists, false);
});

// --- 15. Carryability, Garage Sale Bundles, Multi-Qty Inventory & Inquiry Guarantee Credits ---

test("Listings: validates carryability, garageSale fields, multi-qty order release, and zero-trust Inquiry Guarantee credit refunds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(8000);
  const futureExpiry = new Date(Date.now() + 30 * 86400 * 1000);

  await assertSucceeds(
    aliceDb.collection("sellers").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Shop",
      neighborhood: "Mitte",
      accountType: "PERSONAL",
      monetizationPlan: "FREE",
      promoCredits: 2,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Invalid carryability enum fails
  await assertFails(
    aliceDb.collection("listings").doc("listing_bad_carry").set({
      sellerId: ALICE_UID,
      sellerName: "Alice Shop",
      sellerAccountType: "PERSONAL",
      title: "Bad Carry Item",
      description: "Invalid carryability value.",
      category: "PRODUCTS",
      price: 40,
      priceType: "FIXED",
      locationName: "Mitte",
      attributes: {},
      tags: [],
      seoSlug: "bad-carry",
      promotionTier: "NONE",
      promoted: false,
      status: "ACTIVE",
      carryability: "HELICOPTER",
      inquiriesCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Multi-qty listing with carryability, garage sale fields, and atomic credit deduction (2 -> 1) succeeds
  const multiRef = aliceDb.collection("listings").doc("listing_multi_qty");
  const multiBoostBatch = aliceDb.batch();
  multiBoostBatch.set(multiRef, {
    sellerId: ALICE_UID,
    sellerName: "Alice Shop",
    sellerAccountType: "PERSONAL",
    title: "Vintage Folding Chair",
    description: "Refurbished beechwood folding chair, 3 units available.",
    category: "PRODUCTS",
    price: 45,
    priceType: "FIXED",
    currencyCode: "EUR",
    locationName: "Mitte, Berlin",
    attributes: { material: "Beechwood", color: "Natural" },
    tags: ["chair", "garage-sale"],
    buyerProtectionEnabled: true,
    seoSlug: "vintage-folding-chair",
    promotionTier: "SPOTLIGHT",
    promoted: true,
    premiumPaymentMode: "PLAN_CREDIT",
    oneTimePaidAmount: 0,
    boostGuaranteeCredits: 1,
    boostGuaranteeExpiresAt: new Date(Date.now() + 7 * 86400 * 1000),
    boostGuaranteeRefunded: false,
    carryability: "CAR_TRUNK",
    estimatedDimensions: "50 x 45 x 82 cm",
    garageSaleTag: "Mitte Moving Sale",
    garageSaleWindow: "Sat-Sun 9am-4pm",
    availableCount: 3,
    status: "ACTIVE",
    inquiriesCount: 0,
    verifiedInquiryCount: 0,
    expiresAt: futureExpiry,
    createdAt: ts,
    updatedAt: ts,
  });
  multiBoostBatch.update(aliceDb.collection("sellers").doc(ALICE_UID), {
    promoCredits: 1,
    updatedAt: ts,
  });
  await assertSucceeds(multiBoostBatch.commit());

  // Buyer completes Safe-Meetup order on multi-qty listing: keeps listing ACTIVE and decrements availableCount 3 -> 2
  const orderRef = bobDb.collection("orders").doc(`listing_multi_qty_${BOB_UID}`);
  await assertSucceeds(
    orderRef.set({
      listingId: "listing_multi_qty",
      listingTitle: "Vintage Folding Chair",
      buyerId: BOB_UID,
      buyerName: "Bob",
      sellerId: ALICE_UID,
      sellerName: "Alice Shop",
      participantUids: [BOB_UID, ALICE_UID],
      amount: 45,
      currencyCode: "EUR",
      formattedAmount: "€45",
      safeZoneName: "Central Station",
      status: "ESCROW_HELD",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("orders").doc(`listing_multi_qty_${BOB_UID}`).update({
      status: "DELIVERED_CONFIRMED",
      updatedAt: pastDate(4000),
    })
  );

  const releaseBatch = bobDb.batch();
  releaseBatch.update(orderRef, {
    status: "RELEASED",
    updatedAt: pastDate(3000),
  });
  releaseBatch.update(bobDb.collection("listings").doc("listing_multi_qty"), {
    availableCount: 2,
    status: "ACTIVE",
    updatedAt: pastDate(3000),
  });
  await assertSucceeds(releaseBatch.commit());

  // Seed a listing whose 7-day Inquiry Guarantee window has expired with 0 inquiries
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("listings").doc("listing_guarantee_expired").set({
      sellerId: ALICE_UID,
      sellerName: "Alice Shop",
      sellerAccountType: "PERSONAL",
      title: "Studio Monitor Stand",
      description: "Boosted stand with zero verified inquiries in 7 days.",
      category: "PRODUCTS",
      price: 70,
      priceType: "FIXED",
      currencyCode: "EUR",
      locationName: "Mitte",
      attributes: {},
      tags: ["studio"],
      seoSlug: "studio-monitor-stand",
      promotionTier: "FEATURED_TOP",
      promoted: true,
      premiumPaymentMode: "PLAN_CREDIT",
      oneTimePaidAmount: 0,
      boostGuaranteeCredits: 2,
      boostGuaranteeExpiresAt: pastDate(60000),
      boostGuaranteeRefunded: false,
      status: "ACTIVE",
      inquiriesCount: 0,
      verifiedInquiryCount: 0,
      expiresAt: futureExpiry,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // Seller CANNOT mint +1 promoCredits on seller doc alone without paired listing refund (1 -> 2)
  await assertFails(
    aliceDb.collection("sellers").doc(ALICE_UID).update({
      promoCredits: 2,
      lastGuaranteeRefundListingId: "listing_guarantee_expired",
      updatedAt: pastDate(2000),
    })
  );

  // Seller CANNOT claim refund on listing whose guarantee window hasn't expired yet
  const activeGuaranteeBatch = aliceDb.batch();
  activeGuaranteeBatch.update(multiRef, {
    boostGuaranteeRefunded: true,
    promoted: false,
    promotionTier: "NONE",
    premiumPaymentMode: "NONE",
    oneTimePaidAmount: 0,
    updatedAt: pastDate(1800),
  });
  activeGuaranteeBatch.update(aliceDb.collection("sellers").doc(ALICE_UID), {
    promoCredits: 2,
    lastGuaranteeRefundListingId: "listing_multi_qty",
    updatedAt: pastDate(1800),
  });
  await assertFails(activeGuaranteeBatch.commit());

  // Valid atomic claim: refunds +1 promoCredit (1 -> 2) and marks boostGuaranteeRefunded = true
  const refundListingRef = aliceDb.collection("listings").doc("listing_guarantee_expired");
  const sellerRef = aliceDb.collection("sellers").doc(ALICE_UID);
  const validRefundBatch = aliceDb.batch();
  validRefundBatch.update(refundListingRef, {
    boostGuaranteeRefunded: true,
    promoted: false,
    promotionTier: "NONE",
    premiumPaymentMode: "NONE",
    oneTimePaidAmount: 0,
    updatedAt: pastDate(1500),
  });
  validRefundBatch.update(sellerRef, {
    promoCredits: 2,
    lastGuaranteeRefundListingId: "listing_guarantee_expired",
    updatedAt: pastDate(1500),
  });
  await assertSucceeds(validRefundBatch.commit());

  // Second refund claim for the same listing MUST FAIL
  const duplicateRefundBatch = aliceDb.batch();
  duplicateRefundBatch.update(refundListingRef, {
    boostGuaranteeRefunded: true,
    promoted: false,
    promotionTier: "NONE",
    premiumPaymentMode: "NONE",
    oneTimePaidAmount: 0,
    updatedAt: pastDate(1000),
  });
  duplicateRefundBatch.update(sellerRef, {
    promoCredits: 3,
    lastGuaranteeRefundListingId: "listing_guarantee_expired",
    updatedAt: pastDate(1000),
  });
  await assertFails(duplicateRefundBatch.commit());
});

test("Listings: allows up to 20 country/category attributes on create and update, and rejects 21", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(8000);
  const futureExpiry = new Date(Date.now() + 30 * 86400 * 1000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("sellers").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Global",
      neighborhood: "Bangsar",
      accountType: "PERSONAL",
      monetizationPlan: "FREE",
      promoCredits: 3,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const makeAttrs = (count) => {
    const out = {
      cat_l1: "Property",
      cat_l2: "Properties for Sale",
      cat_l3: "Houses",
      cat_l4: "Terrace / Link House",
      tenure: "Freehold",
      lotStatus: "Non-Bumi Lot",
      bedrooms: "4 Bed",
      bathrooms: "3 Bath",
      area: "2200 sq ft",
      landSize: "1650 sq ft",
      furnishing: "Partly Furnished",
      facing: "North",
      parking: "2 Cars",
      security: "Gated & Guarded",
      renovation: "Extended Kitchen",
      completionYear: "2019",
      maintenanceFee: "180 MYR/mo",
      titleType: "Individual Title",
      occupancy: "Vacant",
      extraNote: "Corner unit",
    };
    const entries = Object.entries(out).slice(0, count);
    while (entries.length < count) {
      entries.push([`spec_${entries.length + 1}`, `val_${entries.length + 1}`]);
    }
    return Object.fromEntries(entries);
  };

  const baseListing = (attrs) => ({
    sellerId: ALICE_UID,
    sellerName: "Alice Global",
    sellerAccountType: "PERSONAL",
    sellerVerified: false,
    title: "Renovated Corner Terrace House",
    description: "Freehold corner unit near park and LRT station.",
    category: "HOUSING",
    price: 980000,
    priceType: "NEGOTIABLE",
    currencyCode: "MYR",
    locationName: "Bangsar, Kuala Lumpur",
    countryCode: "MY",
    countryName: "Malaysia",
    attributes: attrs,
    tags: ["terrace", "freehold"],
    photoUrls: [],
    seoSlug: "renovated-corner-terrace-house",
    promotionTier: "NONE",
    promoted: false,
    premiumPaymentMode: "NONE",
    oneTimePaidAmount: 0,
    status: "ACTIVE",
    inquiriesCount: 0,
    expiresAt: futureExpiry,
    createdAt: ts,
    updatedAt: ts,
  });

  // 20 attributes succeed on create
  const ref20 = aliceDb.collection("listings").doc("listing_attrs_20");
  await assertSucceeds(ref20.set(baseListing(makeAttrs(20))));

  // 21 attributes fail on create
  await assertFails(aliceDb.collection("listings").doc("listing_attrs_21").set(baseListing(makeAttrs(21))));

  // 20 attributes succeed on update
  await assertSucceeds(
    ref20.update({
      title: "Renovated Corner Terrace House Updated",
      description: "Freehold corner unit near park and LRT station with solar.",
      category: "HOUSING",
      price: 990000,
      priceType: "NEGOTIABLE",
      locationName: "Bangsar, Kuala Lumpur",
      attributes: makeAttrs(20),
      promotionTier: "NONE",
      promoted: false,
      status: "ACTIVE",
      updatedAt: pastDate(1000),
    })
  );

  // 21 attributes fail on update
  await assertFails(
    ref20.update({
      title: "Renovated Corner Terrace House Updated",
      description: "Freehold corner unit near park and LRT station with solar.",
      category: "HOUSING",
      price: 990000,
      priceType: "NEGOTIABLE",
      locationName: "Bangsar, Kuala Lumpur",
      attributes: makeAttrs(21),
      promotionTier: "NONE",
      promoted: false,
      status: "ACTIVE",
      updatedAt: pastDate(900),
    })
  );
});

test("Account deletion collectionGroup queries only expose caller-authored comments and reviews", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("listings").doc("cg_listing_1").set({
      sellerId: BOB_UID,
      sellerName: "Bob Seller",
      sellerAccountType: "PERSONAL",
      title: "Vintage Desk Lamp",
      description: "Warm brass desk lamp in great shape.",
      category: "PRODUCTS",
      price: 45,
      priceType: "FIXED",
      locationName: "Downtown",
      attributes: {},
      tags: [],
      seoSlug: "vintage-desk-lamp",
      promotionTier: "NONE",
      promoted: false,
      status: "ACTIVE",
      inquiriesCount: 0,
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    });
    await db.collection("listings").doc("cg_listing_1").collection("comments").doc("c_alice").set({
      listingId: "cg_listing_1",
      authorId: ALICE_UID,
      authorName: "Alice",
      text: "Is the cord intact?",
      commentKind: "QUESTION",
      createdAt: pastDate(3000),
    });
    await db.collection("sellers").doc(BOB_UID).collection("reviews").doc("o1_" + ALICE_UID).set({
      targetUserId: BOB_UID,
      reviewerId: ALICE_UID,
      reviewerName: "Alice",
      orderId: "o1",
      rating: 5,
      sentiment: "POSITIVE",
      comment: "Smooth pickup and exact match.",
      createdAt: pastDate(2000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // Owner can list own authored comments and reviews across collection groups
  await assertSucceeds(aliceDb.collectionGroup("comments").where("authorId", "==", ALICE_UID).get());
  await assertSucceeds(aliceDb.collectionGroup("reviews").where("reviewerId", "==", ALICE_UID).get());

  // Outsider cannot read another user's comments/reviews or run unfiltered collectionGroup queries
  await assertFails(charlieDb.collectionGroup("comments").where("authorId", "==", ALICE_UID).get());
  await assertFails(charlieDb.collectionGroup("reviews").where("reviewerId", "==", ALICE_UID).get());
  await assertFails(charlieDb.collectionGroup("comments").get());
  await assertFails(charlieDb.collectionGroup("reviews").get());
});

test("Audit fixes: unpromoted mark-as-sold, admin dispute availableCount, settled checkout immutability, active PIN delete guard, unread +1 cap", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("admins").doc(ADMIN_UID).set({ role: "moderator" });
    await db.collection("listings").doc("audit_unpromoted").set({
      sellerId: BOB_UID,
      sellerName: "Bob Seller",
      sellerAccountType: "PERSONAL",
      title: "Unpromoted Study Desk",
      description: "Solid birch desk for campus apartments.",
      category: "PRODUCTS",
      price: 60,
      priceType: "FIXED",
      currencyCode: "EUR",
      locationName: "Mitte",
      attributes: {},
      tags: [],
      seoSlug: "unpromoted-study-desk",
      promotionTier: "NONE",
      promoted: false,
      premiumPaymentMode: "NONE",
      oneTimePaidAmount: 0,
      status: "ACTIVE",
      availableCount: 3,
      inquiriesCount: 0,
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    });
    await db.collection("users").doc(ALICE_UID).collection("checkouts").doc("chk_verified_audit").set({
      userId: ALICE_UID,
      itemType: "PLAN_UPGRADE",
      itemLabel: "Pro Storefront",
      amount: 19.99,
      currencyCode: "EUR",
      formattedTotal: "€19.99",
      paymentMethodLabel: "Card Verified",
      status: "VERIFIED",
      createdAt: pastDate(4000),
    });
    await db.collection("orders").doc("audit_unpromoted_" + ALICE_UID).set({
      listingId: "audit_unpromoted",
      listingTitle: "Unpromoted Study Desk",
      buyerId: ALICE_UID,
      buyerName: "Alice Buyer",
      sellerId: BOB_UID,
      sellerName: "Bob Seller",
      participantUids: [ALICE_UID, BOB_UID],
      amount: 60,
      currencyCode: "EUR",
      formattedAmount: "€60.00",
      safeZoneName: "Central Library",
      status: "ESCROW_HELD",
      handoffPinRequired: true,
      createdAt: pastDate(3000),
      updatedAt: pastDate(3000),
    });
    await db.collection("users").doc(ALICE_UID).collection("privatePins").doc("audit_unpromoted_" + ALICE_UID).set({
      buyerId: ALICE_UID,
      orderId: "audit_unpromoted_" + ALICE_UID,
      pin: "5824",
      updatedAt: pastDate(3000),
    });
    await db.collection("conversations").doc("audit_unpromoted_" + ALICE_UID).set({
      listingId: "audit_unpromoted",
      listingTitle: "Unpromoted Study Desk",
      listingPriceLabel: "€60",
      listingCategory: "PRODUCTS",
      sellerId: BOB_UID,
      sellerName: "Bob Seller",
      buyerId: ALICE_UID,
      buyerName: "Alice Buyer",
      participantUids: [ALICE_UID, BOB_UID],
      lastMessageText: "Still available?",
      lastSenderId: ALICE_UID,
      buyerUnreadCount: 0,
      sellerUnreadCount: 1,
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const now = new Date();

  // 1. Settled checkout receipts cannot be deleted by the owner
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("checkouts").doc("chk_verified_audit").delete()
  );

  // 2. Active Safe-Meetup order handoff PIN cannot be deleted while order is active
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("privatePins").doc("audit_unpromoted_" + ALICE_UID).delete()
  );

  // 3. Buyer cannot jump sellerUnreadCount by > 1 in a single message update
  await assertFails(
    aliceDb.collection("conversations").doc("audit_unpromoted_" + ALICE_UID).update({
      lastMessageText: "Hello again",
      lastSenderId: ALICE_UID,
      sellerUnreadCount: 50,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("conversations").doc("audit_unpromoted_" + ALICE_UID).update({
      lastMessageText: "Hello again",
      lastSenderId: ALICE_UID,
      sellerUnreadCount: 2,
      updatedAt: now,
    })
  );

  // 4. Admin can decrement availableCount on a disputed order resolution, but negative values fail
  await assertFails(
    adminDb.collection("listings").doc("audit_unpromoted").update({
      availableCount: -1,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("listings").doc("audit_unpromoted").update({
      availableCount: 2,
      updatedAt: now,
    })
  );

  // 5. Seller can mark an unpromoted ACTIVE listing as SOLD with a status-only update
  await assertSucceeds(
    bobDb.collection("listings").doc("audit_unpromoted").update({
      status: "SOLD",
      updatedAt: now,
    })
  );
});



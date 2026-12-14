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

// --- 2. Seller Profiles, Server-Locked Verification & Business Pages ---

test("SellerProfile: owner can create and update; server-locked verification & ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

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

  // Partial update succeeds
  await assertSucceeds(
    aliceDb.collection("sellers").doc(ALICE_UID).update({
      displayName: "Alice Woodworks",
      accountType: "BUSINESS",
      updatedAt: pastDate(1000),
    })
  );

  // Owner cannot mutate `verified` or `verificationMethod`
  await assertFails(
    aliceDb.collection("sellers").doc(ALICE_UID).update({
      verified: true,
      updatedAt: pastDate(900),
    })
  );
  await assertFails(
    aliceDb.collection("sellers").doc(ALICE_UID).update({
      verificationMethod: "Government ID Verified",
      updatedAt: pastDate(900),
    })
  );

  // Bob cannot overwrite Alice's seller profile
  await assertFails(
    bobDb.collection("sellers").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: pastDate(500),
    })
  );

  // Shadow/ghost field injection rejected
  await assertFails(
    bobDb.collection("sellers").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      neighborhood: "Westside",
      accountType: "PERSONAL",
      monetizationPlan: "FREE",
      promoCredits: 3,
      isAdmin: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Aligned sellers list query succeeds
  await assertSucceeds(
    bobDb.collection("sellers").where("accountType", "in", ["PERSONAL", "BUSINESS"]).get()
  );

  // Bob can write a review on Alice's profile & update aggregates, cannot self-review
  await assertSucceeds(
    bobDb.collection("sellers").doc(ALICE_UID).collection("reviews").doc("rev_1").set({
      targetUserId: ALICE_UID,
      reviewerId: BOB_UID,
      reviewerName: "Bob",
      rating: 5,
      sentiment: "POSITIVE",
      comment: "Fast pickup and great workbench!",
      listingTitle: "Oak Desk",
      createdAt: pastDate(400),
    })
  );
  await assertFails(
    aliceDb.collection("sellers").doc(ALICE_UID).collection("reviews").doc("rev_self").set({
      targetUserId: ALICE_UID,
      reviewerId: ALICE_UID,
      reviewerName: "Alice",
      rating: 5,
      sentiment: "POSITIVE",
      comment: "Self rating",
      createdAt: pastDate(400),
    })
  );
  await assertSucceeds(
    bobDb.collection("sellers").doc(ALICE_UID).update({
      ratingAverage: 5.0,
      reviewCount: 1,
      positiveCount: 1,
      negativeCount: 0,
      updatedAt: pastDate(300),
    })
  );
});

test("BusinessPage: owner creates active page; cannot self-verify; public list query aligned", async () => {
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
      planTier: "PRO_BUSINESS",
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

  await assertSucceeds(bobDb.collection("businesses").where("active", "==", true).get());
  await assertFails(bobDb.collection("businesses").get());
  await assertFails(
    bobDb.collection("businesses").doc(ALICE_UID).update({
      businessName: "Stolen Studio",
      updatedAt: pastDate(500),
    })
  );
});

// --- 3. Listings: Multi-Photo, Safe Zone, Comments, Terminal Sold Lock ---

test("Listing: create with photos & safeZone, comments, inquiries increment & terminal SOLD lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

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
      locationName: "Maple District",
      attributes: { condition: "Like New", brand: "Maple Oak", delivery: "Both" },
      tags: ["oak", "desk"],
      photoUrls: ["https://example.local/photo1.jpg", "https://example.local/photo2.jpg"],
      safeZoneName: "Central Police Station Safe Exchange Lobby",
      buyerProtectionEnabled: true,
      seoSlug: "mid-century-oak-desk",
      promotionTier: "NONE",
      promoted: false,
      status: "ACTIVE",
      inquiriesCount: 0,
      sellerVerified: false,
      createdAt: ts,
      updatedAt: ts,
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
      createdAt: pastDate(5000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("listings").doc("listing_1").collection("comments").get()
  );
  await assertFails(
    bobDb.collection("listings").doc("listing_1").collection("comments").doc("c_1").update({
      text: "Edited",
    })
  );

  // Aligned queries
  await assertSucceeds(bobDb.collection("listings").where("status", "==", "ACTIVE").get());
  await assertSucceeds(aliceDb.collection("listings").where("sellerId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("listings").get());

  // Seller promotes listing
  await assertSucceeds(
    aliceDb.collection("listings").doc("listing_1").update({
      promotionTier: "FEATURED_TOP",
      promoted: true,
      updatedAt: pastDate(3000),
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
  await assertFails(
    bobDb.collection("listings").doc("listing_1").update({
      inquiriesCount: 10,
      updatedAt: pastDate(2000),
    })
  );

  // Seller marks SOLD (terminal state)
  await assertSucceeds(
    aliceDb.collection("listings").doc("listing_1").update({
      status: "SOLD",
      promoted: false,
      promotionTier: "NONE",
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

// --- 4. Saved Listings, Blocked Users & Checkouts ---

test("SavedListings, BlockedUsers, and CheckoutReceipts: owner-scoped isolation", async () => {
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
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).collection("blocked").doc(BOB_UID).set({
      userId: BOB_UID,
      blockedUserId: BOB_UID,
      blockedName: "Self",
      createdAt: pastDate(900),
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("blocked").get());

  // Checkout receipts
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("checkouts").doc("chk_1").set({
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
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("checkouts").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("checkouts").doc("chk_1").update({
      amount: 0,
    })
  );
});

// --- 5. Reports & Verification Requests ---

test("SafetyReports & VerificationRequests: own-create only; cannot self-approve verification", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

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
});

// --- 6. Buyer-Protected Escrow Orders ---

test("EscrowOrders: buyer creates, seller confirms delivery, buyer releases, outsider blocked", async () => {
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

  // Seller schedules meetup & confirms delivery
  await assertSucceeds(
    aliceDb.collection("orders").doc(orderId).update({
      status: "MEETUP_SCHEDULED",
      updatedAt: pastDate(4000),
    })
  );
  // Seller CANNOT self-release escrow funds
  await assertFails(
    aliceDb.collection("orders").doc(orderId).update({
      status: "RELEASED",
      updatedAt: pastDate(3500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("orders").doc(orderId).update({
      status: "DELIVERED_CONFIRMED",
      updatedAt: pastDate(3000),
    })
  );
  // Buyer releases escrow
  await assertSucceeds(
    bobDb.collection("orders").doc(orderId).update({
      status: "RELEASED",
      updatedAt: pastDate(2000),
    })
  );

  // Outsider blocked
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

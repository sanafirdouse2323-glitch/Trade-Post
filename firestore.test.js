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

// --- 2. Seller Profiles & Business Pages ---

test("SellerProfile: owner can create and update; cross-user mutation & ghost fields fail", async () => {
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

test("BusinessPage: owner creates active page; public list query aligned; cross-user update fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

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

  // Aligned public directory query succeeds
  await assertSucceeds(bobDb.collection("businesses").where("active", "==", true).get());
  // Unfiltered business directory query fails
  await assertFails(bobDb.collection("businesses").get());
  // Cross-user update fails
  await assertFails(
    bobDb.collection("businesses").doc(ALICE_UID).update({
      businessName: "Stolen Studio",
      updatedAt: pastDate(500),
    })
  );
});

// --- 3. Listings: Mixed Categories, Custom Attributes, Terminal Sold Lock & Query Alignment ---

test("Listing: Kotlin create, update, promote, inquiry increment & terminal SOLD lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  // Create listing (no @DocumentId `id` field)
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
      seoSlug: "mid-century-oak-desk",
      promotionTier: "NONE",
      promoted: false,
      status: "ACTIVE",
      inquiriesCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject listing payload containing `@DocumentId` `id` field
  await assertFails(
    aliceDb.collection("listings").doc("listing_bad").set({
      id: "listing_bad",
      sellerId: ALICE_UID,
      sellerName: "Alice",
      sellerAccountType: "PERSONAL",
      title: "Bad ID Field",
      description: "Should fail due to id field",
      category: "PRODUCTS",
      price: 20.0,
      priceType: "FIXED",
      locationName: "Downtown",
      attributes: {},
      tags: [],
      seoSlug: "bad-id-field",
      promotionTier: "NONE",
      promoted: false,
      status: "ACTIVE",
      inquiriesCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Client aligned active listing query succeeds; unfiltered query fails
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

  // Buyer increments inquiriesCount by +1 only
  await assertSucceeds(
    bobDb.collection("listings").doc("listing_1").update({
      inquiriesCount: 1,
      updatedAt: pastDate(2500),
    })
  );
  // Buyer cannot tamper inquiriesCount by +10 or edit title
  await assertFails(
    bobDb.collection("listings").doc("listing_1").update({
      inquiriesCount: 10,
      updatedAt: pastDate(2000),
    })
  );
  await assertFails(
    bobDb.collection("listings").doc("listing_1").update({
      title: "Free Desk!",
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

// --- 4. Saved Listings Subcollection ---

test("SavedListings: user-scoped CRUD succeeds for owner and denies cross-user", async () => {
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
});

// --- 5. Buyer-Seller Instant Messaging & Participant Isolation ---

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
      listingPriceLabel: "$400",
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

  // Buyer writes first message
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

  // Seller replies & queries messages with participantUids filter
  await assertSucceeds(
    aliceDb.collection("conversations").where("participantUids", "array-contains", ALICE_UID).get()
  );
  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).collection("messages")
      .where("participantUids", "array-contains", ALICE_UID).get()
  );
  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).collection("messages").doc("msg_2").set({
      conversationId: convId,
      senderId: ALICE_UID,
      senderName: "Alice",
      text: "Yes! Pickup works today.",
      participantUids: participants,
      createdAt: pastDate(2000),
    })
  );

  // Outsider Charlie cannot read conversation, read msg_1, run unfiltered/Bob query, or write messages
  await assertFails(charlieDb.collection("conversations").doc(convId).get());
  await assertFails(charlieDb.collection("conversations").doc(convId).collection("messages").doc("msg_1").get());
  await assertFails(charlieDb.collection("conversations").doc(convId).collection("messages").get());
  await assertFails(
    charlieDb.collection("conversations").doc(convId).collection("messages")
      .where("participantUids", "array-contains", BOB_UID).get()
  );
  await assertFails(
    charlieDb.collection("conversations").doc(convId).collection("messages").doc("msg_bad").set({
      conversationId: convId,
      senderId: CHARLIE_UID,
      senderName: "Charlie",
      text: "Snooping",
      participantUids: participants,
      createdAt: pastDate(1000),
    })
  );
});

// --- 6. Multi-Country Regional & Currency Fields ---

test("Regional fields (DE, GB, MY, SE, NO, FI) & currencyCode succeed; oversized countryCode fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("sellers").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Nordic & EU Trader",
      neighborhood: "Kreuzberg, Berlin",
      countryCode: "DE",
      countryName: "Germany",
      state: "Berlin",
      city: "Berlin",
      locality: "Kreuzberg",
      accountType: "BUSINESS",
      monetizationPlan: "PRO_BUSINESS",
      promoCredits: 10,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("businesses").doc(ALICE_UID).set({
      ownerId: ALICE_UID,
      businessName: "Berliner Holzwerk",
      categoryFocus: "PRODUCTS",
      neighborhood: "Kreuzberg, Berlin",
      countryCode: "DE",
      countryName: "Germany",
      state: "Berlin",
      city: "Berlin",
      locality: "Kreuzberg",
      seoSlug: "berliner-holzwerk",
      serviceTags: ["oak", "berlin"],
      active: true,
      planTier: "PRO_BUSINESS",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("listings").doc("listing_se_1").set({
      sellerId: ALICE_UID,
      sellerName: "Berliner Holzwerk",
      sellerAccountType: "BUSINESS",
      businessId: ALICE_UID,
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

  await assertSucceeds(
    aliceDb.collection("listings").doc("listing_se_1").update({
      currencyCode: "MYR",
      countryCode: "MY",
      countryName: "Malaysia",
      state: "Selangor",
      city: "Petaling Jaya",
      locality: "SS2",
      locationName: "SS2, Petaling Jaya",
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("saved").doc("listing_se_1").set({
      userId: BOB_UID,
      listingId: "listing_se_1",
      title: "Nordic Birch Desk",
      price: 3400.0,
      priceType: "NEGOTIABLE",
      currencyCode: "MYR",
      category: "PRODUCTS",
      sellerName: "Berliner Holzwerk",
      locationName: "SS2, Petaling Jaya",
      countryCode: "MY",
      countryName: "Malaysia",
      state: "Selangor",
      city: "Petaling Jaya",
      locality: "SS2",
      savedAt: pastDate(500),
    })
  );

  // Oversized countryCode (> 8 chars) rejected
  await assertFails(
    aliceDb.collection("listings").doc("listing_bad_cc").set({
      sellerId: ALICE_UID,
      sellerName: "Berliner Holzwerk",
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

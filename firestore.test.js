const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid_01";
const BOB = "bob_uid_02";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastTs = (offsetMs = 5000) => new Date(Date.now() - offsetMs);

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users are denied everywhere", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE).get());
  await assertFails(db.collection("stores").where("open", "==", true).get());
  await assertFails(db.collection("orders").where("userId", "==", ALICE).get());
  await assertFails(db.collection("bookings").where("userId", "==", ALICE).get());
  await assertFails(db.collection("slotLocks").doc("prov1_2026-12-24_09_00_am").get());
});

test("User profile and addresses are strictly isolated to owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = pastTs();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).set({
      uid: ALICE,
      name: "Aarav Rao",
      email: "aarav@example.com",
      phone: "9876543210",
      profileComplete: true,
      favoriteStoreIds: [],
      favoriteItemKeys: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject cross-user read and write
  await assertFails(bobDb.collection("users").doc(ALICE).get());
  await assertFails(bobDb.collection("users").doc(ALICE).update({ name: "Hijack", updatedAt: pastTs(1000) }));

  // Owner address create & list
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("addresses").doc("addr_1").set({
      label: "Home",
      fullAddress: "12th Main, Indiranagar",
      city: "Bengaluru",
      pincode: "560038",
      defaultAddress: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE).collection("addresses").get());
  await assertFails(bobDb.collection("users").doc(ALICE).collection("addresses").get());
});

test("Catalog queries align with rules and support demo seeding", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const ts = pastTs();

  await assertSucceeds(
    aliceDb.collection("config").doc("app").set({
      deliveryFee: 25,
      freeDeliveryAbove: 299,
      platformFee: 5,
      demoMode: true,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("stores").doc("rest_1").set({
      name: "Spice Route Kitchen",
      vertical: "FOOD",
      cuisineOrCategory: "North Indian",
      rating: 4.6,
      reviewCount: 120,
      etaMinutes: 25,
      distanceKm: 1.8,
      costForTwo: 500,
      vegOnly: false,
      imageKey: "food_curry",
      open: true,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("stores").doc("rest_1").collection("items").doc("item_1").set({
      storeId: "rest_1",
      vertical: "FOOD",
      name: "Butter Chicken",
      category: "Mains",
      price: 349,
      mrp: 399,
      veg: false,
      stock: 10,
      updatedAt: ts,
    })
  );

  // Matches Kotlin queries
  await assertSucceeds(aliceDb.collection("stores").where("open", "==", true).get());
  await assertSucceeds(
    aliceDb.collection("stores").doc("rest_1").collection("items").where("storeId", "==", "rest_1").get()
  );
});

test("Order lifecycle enforces owner isolation, step transitions, and cancel only while PLACED", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = pastTs(30000);

  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").set({
      userId: ALICE,
      storeId: "rest_1",
      storeName: "Spice Route",
      vertical: "FOOD",
      items: [{ itemId: "item_1", name: "Butter Chicken", quantity: 1, unitPrice: 349, addOnTotal: 0, addOnNames: [], veg: false, unitLabel: "1 bowl" }],
      subtotal: 349,
      deliveryFee: 0,
      platformFee: 5,
      discount: 0,
      total: 354,
      addressText: "12th Main, Indiranagar, Bengaluru",
      paymentMethod: "CASH_ON_DELIVERY",
      status: "PLACED",
      deliveryOtp: "4821",
      etaMinutes: 25,
      statusChangedAtMs: Date.now() - 25000,
      reviewed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered query succeeds, unfiltered fails
  await assertSucceeds(aliceDb.collection("orders").where("userId", "==", ALICE).get());
  await assertFails(aliceDb.collection("orders").get());
  await assertFails(bobDb.collection("orders").doc("ord_1").get());

  // Cannot skip PLACED -> DELIVERED
  await assertFails(
    aliceDb.collection("orders").doc("ord_1").update({
      status: "DELIVERED",
      etaMinutes: 0,
      statusChangedAtMs: Date.now(),
      updatedAt: pastTs(1000),
    })
  );

  // Valid demo step PLACED -> ACCEPTED
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").update({
      status: "ACCEPTED",
      etaMinutes: 20,
      statusChangedAtMs: Date.now(),
      updatedAt: pastTs(1000),
    })
  );

  // Cannot cancel after ACCEPTED
  await assertFails(
    aliceDb.collection("orders").doc("ord_1").update({
      status: "CANCELLED",
      statusChangedAtMs: Date.now(),
      updatedAt: pastTs(500),
    })
  );
});

test("SlotLock prevents cross-user hijack and allows owner release", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const lockId = "prov_elec_1_2026-12-24_09_00_am";

  await assertSucceeds(
    aliceDb.collection("slotLocks").doc(lockId).set({
      userId: ALICE,
      providerId: "prov_elec_1",
      dateKey: "2026-12-24",
      slot: "09:00 AM",
      bookingId: "book_1",
      locked: true,
      updatedAt: pastTs(),
    })
  );

  // Bob cannot list slotLocks or overwrite Alice's locked slot
  await assertFails(bobDb.collection("slotLocks").get());
  await assertFails(
    bobDb.collection("slotLocks").doc(lockId).update({
      userId: BOB,
      bookingId: "book_2",
      locked: true,
      updatedAt: pastTs(500),
    })
  );

  // Alice releases lock on cancel
  await assertSucceeds(
    aliceDb.collection("slotLocks").doc(lockId).update({
      locked: false,
      bookingId: "",
      updatedAt: pastTs(500),
    })
  );

  // Now Bob can claim the released slot
  await assertSucceeds(
    bobDb.collection("slotLocks").doc(lockId).update({
      userId: BOB,
      bookingId: "book_2",
      locked: true,
      updatedAt: pastTs(200),
    })
  );
});

test("AppConfig accepts valid HTTPS update metadata and rejects unsafe URLs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const ts = pastTs();

  await assertSucceeds(
    aliceDb.collection("config").doc("app").set({
      deliveryFee: 25,
      freeDeliveryAbove: 299,
      platformFee: 5,
      demoMode: true,
      latestVersionCode: 2,
      minVersionCode: 1,
      latestVersionName: "1.1",
      updateTitle: "New Quicki Update",
      updateMessage: "Bug fixes and faster checkout.",
      updateUrl: "https://github.com/example/quicki/releases/latest",
      forceUpdate: false,
      updatedAt: ts,
    })
  );

  // Reject http://
  await assertFails(
    aliceDb.collection("config").doc("app").update({
      updateUrl: "http://example.com/quicki.apk",
      updatedAt: pastTs(1000),
    })
  );

  // Reject javascript:
  await assertFails(
    aliceDb.collection("config").doc("app").update({
      updateUrl: "javascript:alert(1)",
      updatedAt: pastTs(1000),
    })
  );

  // Allow clearing URL to empty string
  await assertSucceeds(
    aliceDb.collection("config").doc("app").update({
      updateUrl: "",
      updatedAt: pastTs(500),
    })
  );

  // Once demoMode is turned off, client updates to config/app are blocked
  await assertSucceeds(
    aliceDb.collection("config").doc("app").update({
      demoMode: false,
      updatedAt: pastTs(200),
    })
  );
  await assertFails(
    aliceDb.collection("config").doc("app").update({
      latestVersionCode: 99,
      updatedAt: pastTs(100),
    })
  );
});

test("Quicki Coins ledger and referral codes enforce owner & increment rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = pastTs();

  await assertSucceeds(
    aliceDb.collection("referrals").doc("QUICKIALICE1").set({
      code: "QUICKIALICE1",
      ownerUid: ALICE,
      ownerName: "Aarav",
      uses: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Friend Bob can increment uses by +1
  await assertSucceeds(
    bobDb.collection("referrals").doc("QUICKIALICE1").update({
      uses: 1,
      updatedAt: pastTs(500),
    })
  );

  // Friend Bob cannot jump uses by +5 or alter ownerUid
  await assertFails(
    bobDb.collection("referrals").doc("QUICKIALICE1").update({
      uses: 6,
      updatedAt: pastTs(400),
    })
  );

  // Coin transaction isolated to owner
  await assertSucceeds(
    aliceDb.collection("coinTransactions").doc("tx_1").set({
      userId: ALICE,
      title: "Welcome Bonus",
      amount: 50,
      type: "WELCOME",
      createdAt: ts,
    })
  );
  await assertFails(bobDb.collection("coinTransactions").doc("tx_1").get());
  await assertFails(
    bobDb.collection("coinTransactions").doc("tx_2").set({
      userId: ALICE,
      title: "Spoof",
      amount: 500,
      type: "EARN",
      createdAt: ts,
    })
  );
});

test("Orders support Razorpay payment fields and coin discounts", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const ts = pastTs(30000);

  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_rzp").set({
      userId: ALICE,
      storeId: "rest_1",
      storeName: "Spice Route",
      vertical: "FOOD",
      items: [{ itemId: "item_1", name: "Butter Chicken", quantity: 1, unitPrice: 349, addOnTotal: 0, addOnNames: [], veg: false, unitLabel: "1 bowl" }],
      subtotal: 349,
      deliveryFee: 0,
      platformFee: 5,
      discount: 0,
      coinsRedeemed: 20,
      coinDiscount: 20,
      coinsEarned: 16,
      paymentMethod: "RAZORPAY",
      paymentStatus: "PAID",
      paymentId: "pay_test_123456",
      total: 334,
      addressText: "12th Main, Indiranagar, Bengaluru",
      status: "PLACED",
      deliveryOtp: "4821",
      etaMinutes: 25,
      statusChangedAtMs: Date.now() - 25000,
      reviewed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Quicki Wallet balance, walletTransactions ledger, and WALLET orders enforce isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = pastTs(30000);

  // Create profile with walletBalance = 0
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).set({
      uid: ALICE,
      name: "Aarav Rao",
      email: "aarav@example.com",
      phone: "9876543210",
      profileComplete: true,
      coinsBalance: 50,
      walletBalance: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner tops up walletBalance
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).update({
      walletBalance: 500,
      updatedAt: pastTs(1000),
    })
  );

  // Negative walletBalance rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({
      walletBalance: -10,
      updatedAt: pastTs(500),
    })
  );

  // Create walletTransaction (matches Kotlin payload)
  await assertSucceeds(
    aliceDb.collection("walletTransactions").doc("wtx_1").set({
      userId: ALICE,
      title: "Added via Test Pay",
      amount: 500,
      type: "CREDIT",
      paymentMethod: "TEST_PAY",
      paymentId: "topup_wtx_1",
      referenceId: "wtx_1",
      createdAt: ts,
    })
  );

  // Owner can list own transactions; cross-user cannot read, list, or spoof
  await assertSucceeds(aliceDb.collection("walletTransactions").where("userId", "==", ALICE).get());
  await assertFails(bobDb.collection("walletTransactions").doc("wtx_1").get());
  await assertFails(bobDb.collection("walletTransactions").where("userId", "==", ALICE).get());
  await assertFails(
    aliceDb.collection("walletTransactions").doc("wtx_1").update({ amount: 9999 })
  );
  await assertFails(
    bobDb.collection("walletTransactions").doc("wtx_2").set({
      userId: ALICE,
      title: "Spoof Credit",
      amount: 5000,
      type: "CREDIT",
      paymentMethod: "TEST_PAY",
      createdAt: ts,
    })
  );

  // Place order paid with WALLET
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_wallet").set({
      userId: ALICE,
      storeId: "rest_1",
      storeName: "Spice Route",
      vertical: "FOOD",
      items: [{ itemId: "item_1", name: "Butter Chicken", quantity: 1, unitPrice: 349, addOnTotal: 0, addOnNames: [], veg: false, unitLabel: "1 bowl" }],
      subtotal: 349,
      deliveryFee: 0,
      platformFee: 5,
      discount: 0,
      coinsRedeemed: 0,
      coinDiscount: 0,
      coinsEarned: 17,
      paymentMethod: "WALLET",
      paymentStatus: "PAID",
      paymentId: "wallet_ord_wallet",
      total: 354,
      addressText: "12th Main, Indiranagar, Bengaluru",
      status: "PLACED",
      deliveryOtp: "4821",
      etaMinutes: 25,
      statusChangedAtMs: Date.now() - 25000,
      reviewed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

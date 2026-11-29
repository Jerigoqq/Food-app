const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CUSTOMER_A = "customer_a_uid";
const CUSTOMER_B = "customer_b_uid";
const OWNER_UID = "owner_admin_uid";
const OWNER_EMAIL = "gk29857@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validOrderPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    customerName: "Aarav Sharma",
    customerPhone: "+919876543210",
    deliveryAddress: "Flat 302, Saffron Residency, MG Road, Pune",
    instructions: "Ring the doorbell once",
    items: [
      {
        menuItemId: "veg_hakka_noodles",
        name: "Veg Hakka Noodles",
        unitPrice: 99,
        quantity: 2,
      },
      {
        menuItemId: "masala_dosa",
        name: "Masala Dosa",
        unitPrice: 99,
        quantity: 1,
      },
    ],
    totalItems: 3,
    totalAmount: 297,
    status: "NEW",
    trackingConsent: true,
    hasLocation: true,
    latitude: 18.5204,
    longitude: 73.8567,
    locationUpdatedAt: now,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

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

test("Unauthenticated users cannot read or write users, admins, or orders", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("orders").get());
  await assertFails(unauthDb.collection("users").doc(CUSTOMER_A).get());
  await assertFails(unauthDb.collection("admins").doc(OWNER_UID).get());
  await assertFails(
    unauthDb.collection("orders").doc("order_1").set(validOrderPayload(CUSTOMER_A))
  );
});

test("Customer can create and update their own profile, but cannot access other profiles", async () => {
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_A).firestore();
  const bobDb = testEnv.authenticatedContext(CUSTOMER_B).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(CUSTOMER_A).set({
      userId: CUSTOMER_A,
      name: "Aarav Sharma",
      phone: "9876543210",
      defaultAddress: "Flat 302, Saffron Residency, Pune",
      email: "aarav@example.com",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(CUSTOMER_A).update({
      phone: "9988776655",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(bobDb.collection("users").doc(CUSTOMER_A).get());
  await assertFails(bobDb.collection("users").get());
});

test("Customer can place a valid ₹99 order, query own orders, and update live GPS while active", async () => {
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_A).firestore();

  await assertSucceeds(
    aliceDb.collection("orders").doc("order_1").set(validOrderPayload(CUSTOMER_A))
  );

  // Filtered query matching Kotlin repository
  await assertSucceeds(
    aliceDb.collection("orders").where("userId", "==", CUSTOMER_A).get()
  );

  // Unfiltered list query by customer must fail
  await assertFails(aliceDb.collection("orders").get());

  // Live GPS location update while order is NEW
  await assertSucceeds(
    aliceDb.collection("orders").doc("order_1").update({
      trackingConsent: true,
      hasLocation: true,
      latitude: 18.5212,
      longitude: 73.8581,
      locationUpdatedAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Customer cannot escalate order status to DELIVERED or tamper price
  await assertFails(
    aliceDb.collection("orders").doc("order_1").update({
      status: "DELIVERED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("orders").doc("order_2").set(
      validOrderPayload(CUSTOMER_A, {
        totalAmount: 10, // Price tampering must fail (must equal totalItems * 99)
      })
    )
  );
  await assertFails(
    aliceDb.collection("orders").doc("order_3").set(
      validOrderPayload(CUSTOMER_A, {
        id: "order_3", // @DocumentId field must not be stored in document body
      })
    )
  );
});

test("Cross-user isolation: Customer B cannot read or modify Customer A order", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("orders")
      .doc("order_a")
      .set(validOrderPayload(CUSTOMER_A));
  });

  const bobDb = testEnv.authenticatedContext(CUSTOMER_B).firestore();
  await assertFails(bobDb.collection("orders").doc("order_a").get());
  await assertFails(
    bobDb.collection("orders").doc("order_a").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Admin security: verified owner email can list all orders and advance status; terminal state blocks customer GPS updates", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("orders")
      .doc("order_live")
      .set(validOrderPayload(CUSTOMER_A));
  });

  // Spoof attack: unverified email matching owner email MUST fail
  const spoofDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: OWNER_EMAIL,
      email_verified: false,
    })
    .firestore();
  await assertFails(spoofDb.collection("orders").get());
  await assertFails(
    spoofDb.collection("orders").doc("order_live").update({
      status: "ACCEPTED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Verified owner admin succeeds
  const ownerDb = testEnv
    .authenticatedContext(OWNER_UID, {
      email: OWNER_EMAIL,
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(ownerDb.collection("orders").get());
  await assertSucceeds(
    ownerDb.collection("orders").doc("order_live").update({
      status: "OUT_FOR_DELIVERY",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    ownerDb.collection("orders").doc("order_live").update({
      status: "DELIVERED",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Terminal state lock: once DELIVERED, customer can no longer update GPS location
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_A).firestore();
  await assertFails(
    aliceDb.collection("orders").doc("order_live").update({
      trackingConsent: true,
      hasLocation: true,
      latitude: 18.53,
      longitude: 73.86,
      locationUpdatedAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Shadow update with ghost field and future timestamps are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_A).firestore();
  await assertFails(
    aliceDb.collection("orders").doc("order_ghost").set(
      validOrderPayload(CUSTOMER_A, { isVerified: true })
    )
  );
  await assertFails(
    aliceDb.collection("orders").doc("order_future").set(
      validOrderPayload(CUSTOMER_A, {
        createdAt: new Date(Date.now() + 120000),
      })
    )
  );
});

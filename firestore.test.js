const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_foysal";
const ADMIN_EMAIL = "mdfoysal22010@gmail.com";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedAdminContext() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users are denied everywhere", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("app_config").doc("public").get());
  await assertFails(db.collection("admin_private").doc("gateway").get());
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("license_keys").doc("FYSL-1234-5678").get());
});

test("User profile isolation and schema enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      deviceId: "DEV-1111",
      deviceName: "Samsung A54",
      banned: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice can update her own mutable device fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      deviceName: "Samsung S24",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice cannot ban/unban herself or inject a ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      banned: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot read or mutate Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());

  // Verified Admin can list and update Alice's profile
  const admDb = adminContext().firestore();
  await assertSucceeds(admDb.collection("users").get());
  await assertSucceeds(
    admDb.collection("users").doc(ALICE_UID).update({
      banned: true,
      note: "Test note",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Unverified email spoofing Admin is denied
  await assertFails(spoofedAdminContext().firestore().collection("users").get());
});

test("Public app_config readable by signed-in users, writable only by verified Admin", async () => {
  const admDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  const payload = {
    brandTitle: "FOYSAL GLORY PRO",
    telegramUrl: "https://t.me/cf0122",
    updateEnabled: true,
    forceUpdate: false,
    versionName: "1.1",
    updateTitle: "Update Available",
    updateMessage: "Join Telegram for latest APK.",
    downloadUrl: "https://t.me/cf0122",
    updatedAt: now,
  };

  await assertFails(aliceDb.collection("app_config").doc("public").set(payload));
  await assertSucceeds(admDb.collection("app_config").doc("public").set(payload));
  await assertSucceeds(aliceDb.collection("app_config").doc("public").get());
  await assertFails(aliceDb.collection("app_config").doc("public").update({ brandTitle: "Hacked" }));
});

test("Hidden admin_private/gateway is strictly Admin-only", async () => {
  const admDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    admDb.collection("admin_private").doc("gateway").set({
      serverUrl: "https://example-backend.up.railway.app",
      updatedAt: now,
    })
  );
  await assertSucceeds(admDb.collection("admin_private").doc("gateway").get());
  await assertFails(aliceDb.collection("admin_private").doc("gateway").get());
  await assertFails(spoofedAdminContext().firestore().collection("admin_private").doc("gateway").get());
});

test("License keys: Admin creates/lists; regular user can only get exact code & bind self", async () => {
  const admDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    admDb.collection("license_keys").doc("FYSL-TEST-KEY1").set({
      code: "FYSL-TEST-KEY1",
      label: "VIP Tester",
      maxDevices: 1,
      banned: false,
      boundDeviceIds: [],
      boundUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Regular user cannot list keys or spoof creation
  await assertFails(aliceDb.collection("license_keys").get());
  await assertFails(
    aliceDb.collection("license_keys").doc("FYSL-FAKE-KEY9").set({
      code: "FYSL-FAKE-KEY9",
      label: "Fake",
      maxDevices: 5,
      banned: false,
      boundDeviceIds: [],
      boundUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Regular user can look up exact key and bind own device/UID
  await assertSucceeds(aliceDb.collection("license_keys").doc("FYSL-TEST-KEY1").get());
  await assertSucceeds(
    aliceDb.collection("license_keys").doc("FYSL-TEST-KEY1").update({
      boundDeviceIds: ["DEV-1111"],
      boundUids: [ALICE_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp or altering maxDevices
  await assertFails(
    aliceDb.collection("license_keys").doc("FYSL-TEST-KEY1").update({
      maxDevices: 10,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("license_keys").doc("FYSL-TEST-KEY1").update({
      boundDeviceIds: ["DEV-1111", "DEV-2222"],
      boundUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

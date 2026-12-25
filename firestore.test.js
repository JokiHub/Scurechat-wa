const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any user data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("contacts").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("messages")
      .doc("msg_1")
      .set({
        userId: ALICE_UID,
        chatId: "contact_1",
        senderId: "me",
        ciphertext: "ENC:AES256:abc",
        status: "delivered",
        createdAt: new Date(Date.now() - 1000),
      })
  );
});

test("Owner can create and partially update profile; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Alice",
      username: "alice",
      email: "alice@example.com",
      phone: "+628123456789",
      bio: "Halo!",
      avatarColorIndex: 2,
      coinBalance: 0,
      plan: "Gratis",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      name: "Alice Updated",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      name: "Future Alice",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      name: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can manage contacts, encrypted messages, statuses, and calls", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Contacts
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("contacts")
      .doc("contact_1")
      .set({
        userId: ALICE_UID,
        name: "Rina",
        phone: "+62811111111",
        about: "Available",
        avatarColor: "#25D366",
        online: true,
        lastSeen: "Online",
        publicKeyFingerprint: "AB CD EF",
        createdAt: now,
        updatedAt: now,
      })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("contacts").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("contacts").get()
  );

  // Messages
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("messages")
      .doc("msg_1")
      .set({
        userId: ALICE_UID,
        chatId: "contact_1",
        senderId: "me",
        ciphertext: "ENC:AES256:secretpayload",
        status: "delivered",
        createdAt: now,
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("messages")
      .where("chatId", "==", "contact_1")
      .get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("messages")
      .doc("msg_bad")
      .set({
        id: "msg_bad",
        userId: ALICE_UID,
        chatId: "contact_1",
        senderId: "me",
        ciphertext: "ENC:AES256:secret",
        status: "delivered",
        createdAt: now,
      })
  );

  // Statuses
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("statuses")
      .doc("status_1")
      .set({
        userId: ALICE_UID,
        contactId: "me",
        contactName: "Alice",
        text: "Halo semua!",
        createdAt: now,
      })
  );

  // Calls
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("calls")
      .doc("call_1")
      .set({
        userId: ALICE_UID,
        contactId: "contact_1",
        contactName: "Rina",
        callType: "outgoing",
        video: false,
        duration: "01:30",
        createdAt: now,
      })
  );
});

test("Only verified primary admin jokihub.ai@gmail.com can manage admin assistants", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const primaryDb = testEnv
    .authenticatedContext("primary_admin_uid", {
      email: "jokihub.ai@gmail.com",
      email_verified: true,
    })
    .firestore();
  const assistantDb = testEnv
    .authenticatedContext("assistant_uid", {
      email: "asisten@example.com",
      email_verified: true,
    })
    .firestore();
  const regularDb = testEnv
    .authenticatedContext(BOB_UID, {
      email: "bob@example.com",
      email_verified: true,
    })
    .firestore();
  const unverifiedPrimaryDb = testEnv
    .authenticatedContext("fake_primary_uid", {
      email: "jokihub.ai@gmail.com",
      email_verified: false,
    })
    .firestore();
  const now = new Date(Date.now() - 2000);

  // Unauthenticated cannot read or write adminRoles
  await assertFails(unauthDb.collection("appConfig").doc("adminRoles").get());

  // Regular user cannot create/update adminRoles
  await assertFails(
    regularDb.collection("appConfig").doc("adminRoles").set({
      primaryAdminEmail: "jokihub.ai@gmail.com",
      assistantEmails: ["bob@example.com"],
      updatedBy: BOB_UID,
      updatedAt: now,
    })
  );

  // Unverified email spoofing primary admin is denied
  await assertFails(
    unverifiedPrimaryDb.collection("appConfig").doc("adminRoles").set({
      primaryAdminEmail: "jokihub.ai@gmail.com",
      assistantEmails: ["bob@example.com"],
      updatedBy: "fake_primary_uid",
      updatedAt: now,
    })
  );

  // Primary admin cannot change primaryAdminEmail to another address
  await assertFails(
    primaryDb.collection("appConfig").doc("adminRoles").set({
      primaryAdminEmail: "other@example.com",
      assistantEmails: ["asisten@example.com"],
      updatedBy: "primary_admin_uid",
      updatedAt: now,
    })
  );

  // Verified primary admin can add an assistant
  await assertSucceeds(
    primaryDb.collection("appConfig").doc("adminRoles").set({
      primaryAdminEmail: "jokihub.ai@gmail.com",
      assistantEmails: ["asisten@example.com"],
      updatedBy: "primary_admin_uid",
      updatedAt: now,
    })
  );

  // Signed-in users can read adminRoles to resolve access
  await assertSucceeds(assistantDb.collection("appConfig").doc("adminRoles").get());
  await assertSucceeds(regularDb.collection("appConfig").doc("adminRoles").get());

  // List query is denied
  await assertFails(regularDb.collection("appConfig").get());

  // Assistant cannot escalate or edit assistants list
  await assertFails(
    assistantDb.collection("appConfig").doc("adminRoles").update({
      primaryAdminEmail: "jokihub.ai@gmail.com",
      assistantEmails: ["asisten@example.com", "friend@example.com"],
      updatedBy: "assistant_uid",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Primary admin can remove assistant and cannot delete the doc
  await assertSucceeds(
    primaryDb.collection("appConfig").doc("adminRoles").update({
      primaryAdminEmail: "jokihub.ai@gmail.com",
      assistantEmails: [],
      updatedBy: "primary_admin_uid",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(primaryDb.collection("appConfig").doc("adminRoles").delete());
});


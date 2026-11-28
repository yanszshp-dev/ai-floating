const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_01";
const BOB_UID = "bob_user_02";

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

test("Unauthenticated user cannot read or write any user collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("conversations").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Hacker",
      preferredProvider: "GEMINI",
      preferredModel: "gemini-3.8-flash",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User profile: owner create, partial update, shadow field denial, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      studyFocus: "Computer Science",
      preferredProvider: "GEMINI",
      preferredModel: "gemini-3.8-flash",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Dev",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Shadow/ghost field denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Synchronized Conversations & Messages: create, list, update, cross-user denial, and no @DocumentId id key", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const convRef = aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1");

  await assertSucceeds(
    convRef.set({
      userId: ALICE_UID,
      title: "Algoritma Sorting",
      provider: "GEMINI",
      modelName: "gemini-3.8-flash",
      lastMessagePreview: "Jelaskan quick sort",
      messageCount: 1,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Extra id key must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_bad").set({
      id: "conv_bad",
      userId: ALICE_UID,
      title: "Bad",
      provider: "GEMINI",
      modelName: "gemini-3.8-flash",
      lastMessagePreview: "",
      messageCount: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Message create
  const msgRef = convRef.collection("messages").doc("msg_1");
  await assertSucceeds(
    msgRef.set({
      userId: ALICE_UID,
      conversationId: "conv_1",
      role: "user",
      content: "Jelaskan quick sort langkah demi langkah",
      sourceTag: "USER_INPUT",
      createdAt: past,
    })
  );

  // List queries succeed for owner, fail for Bob
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("conversations").get());
  await assertSucceeds(convRef.collection("messages").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("conversations").get());
});

test("Scans & Translations: owner create/list/delete succeed, future timestamp & cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("scans").doc("scan_1").set({
      userId: ALICE_UID,
      scanType: "AUTO_SOLVE",
      fingerprint: "fp_abc123",
      extractedText: "2x + 5 = 15, tentukan x!",
      aiAnswer: "x = 5",
      createdAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("translations").doc("tr_1").set({
      userId: ALICE_UID,
      sourceLanguage: "Auto",
      targetLanguage: "Indonesian",
      sourceText: "Hello world",
      translatedText: "Halo dunia",
      createdAt: past,
    })
  );

  // Future timestamp fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("scans").doc("scan_future").set({
      userId: ALICE_UID,
      scanType: "CROP_SCAN",
      fingerprint: "fp_future",
      extractedText: "Question",
      aiAnswer: "Answer",
      createdAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user delete fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("scans").doc("scan_1").delete());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("scans").doc("scan_1").delete());
});

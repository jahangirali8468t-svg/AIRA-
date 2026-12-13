const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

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

test("Unauthenticated user: denied across settings, conversations, messages, and memories", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      assistantName: "AIRA",
      preferredLanguage: "AUTO",
      speechRate: 1.0,
      themeMode: "DARK",
      memoryEnabled: true,
      saveHistoryEnabled: true,
      notificationsEnabled: false,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("conversations").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("memories").get());
});

test("UserSettings: owner create, partial update, cross-user denial, and bounds validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Valid create (no selectedVoiceName optional field)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      assistantName: "AIRA",
      preferredLanguage: "AUTO",
      speechRate: 1.0,
      themeMode: "DARK",
      memoryEnabled: true,
      saveHistoryEnabled: true,
      notificationsEnabled: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update with expanded multilingual code
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      assistantName: "Nova",
      preferredLanguage: "BN",
      selectedVoiceName: "en-us-x-sfg-local",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid language code
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "INVALID_LANG",
      updatedAt: new Date(Date.now() - 900),
    })
  );

  // Reject ghost field & immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject cross-user access
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      assistantName: "Hacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Conversations and Messages: Kotlin-aligned create, update, list queries, and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  const convRef = aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1");
  await assertSucceeds(
    convRef.set({
      userId: ALICE_UID,
      title: "Quantum Computing Chat",
      lastMessagePreview: "Explain qubits simply",
      mode: "CHAT",
      messageCount: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  const searchConvRef = aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_search");
  await assertSucceeds(
    searchConvRef.set({
      userId: ALICE_UID,
      title: "Live Web Search",
      lastMessagePreview: "Latest space mission",
      mode: "SEARCH",
      messageCount: 2,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject @DocumentId `id` field inside payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_2").set({
      id: "conv_2",
      userId: ALICE_UID,
      title: "Bad Payload",
      lastMessagePreview: "Has id field",
      mode: "CHAT",
      messageCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid conversation update
  await assertSucceeds(
    convRef.update({
      lastMessagePreview: "A qubit can exist in superposition.",
      messageCount: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // List query matching Kotlin repository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").orderBy("updatedAt", "desc").get()
  );

  // Message create (with optional detectedLanguage)
  const msgRef = convRef.collection("messages").doc("msg_1");
  await assertSucceeds(
    msgRef.set({
      userId: ALICE_UID,
      conversationId: "conv_1",
      role: "user",
      text: "Explain qubits simply",
      hasImage: false,
      detectedLanguage: "en",
      createdAt: new Date(Date.now() - 2000),
    })
  );

  // Messages are immutable (update denied)
  await assertFails(msgRef.update({ text: "Tampered" }));

  // Message list query matching Kotlin repository
  await assertSucceeds(
    convRef.collection("messages").orderBy("createdAt", "asc").get()
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("conversations").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").collection("messages").get());
});

test("Memories: approved-only creation, update, delete, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  const memRef = aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1");
  await assertSucceeds(
    memRef.set({
      userId: ALICE_UID,
      content: "Prefers concise bullet-point explanations in Hindi and English.",
      category: "PREFERENCE",
      approved: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject unapproved memory write
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_2").set({
      userId: ALICE_UID,
      content: "Unapproved item",
      category: "FACT",
      approved: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Update memory content
  await assertSucceeds(
    memRef.update({
      content: "Prefers concise explanations in Hinglish.",
      category: "LANGUAGE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // List & delete
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("memories").get());
  await assertSucceeds(memRef.delete());

  // Bob denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("memories").get());
});

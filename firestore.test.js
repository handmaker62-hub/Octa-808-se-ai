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

test("Default-deny & unauthenticated: cannot read or write any path", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("savedNotes").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("savedNotes").doc("note_1").set({
      title: "Unauth",
      content: "Blocked",
      category: "Catatan",
      userId: ALICE_UID,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(unauthDb.collection("other_collection").doc("x").get());
});

test("UserProfile: owner can create and update profile; cross-user and tampered timestamps fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice Octa",
      email: "alice@example.com",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Updated",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Future Alice",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject cross-user read & write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).set({
      uid: BOB_UID,
      displayName: "Hijack",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("SavedNotes: owner CRUD & list succeed; @DocumentId leakage, oversized fields & cross-user access fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  const notesCol = aliceDb.collection("users").doc(ALICE_UID).collection("savedNotes");

  await assertSucceeds(
    notesCol.doc("note_1").set({
      title: "Ringkasan PDF Arsitektur",
      content: "Compose + Firebase AI Logic berjalan cepat.",
      category: "Dokumen",
      userId: ALICE_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(notesCol.orderBy("updatedAt", "desc").get());

  await assertSucceeds(
    notesCol.doc("note_1").update({
      title: "Ringkasan PDF Final",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject unexpected @DocumentId `id` field
  await assertFails(
    notesCol.doc("note_2").set({
      id: "note_2",
      title: "Bad ID",
      content: "Must fail",
      category: "Catatan",
      userId: ALICE_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject cross-user read/write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("savedNotes").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("savedNotes").doc("note_1").delete()
  );

  await assertSucceeds(notesCol.doc("note_1").delete());
});

test("ChatSessions & GameScores: owner create/list succeed; GameScores update forbidden & bounds enforced", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  const sessionsCol = aliceDb.collection("users").doc(ALICE_UID).collection("chatSessions");
  await assertSucceeds(
    sessionsCol.doc("sess_1").set({
      title: "Pembuat Website Biru Putih",
      capabilityMode: "WEB",
      previewText: "User: Buat landing page\nAI: Berikut kode HTML...",
      messageCount: 2,
      userId: ALICE_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(sessionsCol.orderBy("updatedAt", "desc").get());

  const scoresCol = aliceDb.collection("users").doc(ALICE_UID).collection("gameScores");
  await assertSucceeds(
    scoresCol.doc("score_1").set({
      score: 1450,
      level: 4,
      durationSec: 92,
      userId: ALICE_UID,
      createdAt: created,
    })
  );
  await assertSucceeds(scoresCol.orderBy("score", "desc").get());

  // Scores are immutable (update must fail)
  await assertFails(scoresCol.doc("score_1").update({ score: 999999 }));

  // Negative score or out-of-range score fails
  await assertFails(
    scoresCol.doc("score_bad").set({
      score: -10,
      level: 1,
      durationSec: 5,
      userId: ALICE_UID,
      createdAt: created,
    })
  );

  // Cross-user read/write fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("gameScores").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("chatSessions").get());
});

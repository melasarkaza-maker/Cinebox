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

test("Unauthenticated user cannot read or write watchlist or watch_history", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("watchlist").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("watch_history").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("subj_1").set({
      userId: ALICE_UID,
      subjectId: "subj_1",
      title: "Dune",
      subjectType: 1,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create, list, partial update, and delete watchlist item", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("8906247916759695608").set({
      userId: ALICE_UID,
      subjectId: "8906247916759695608",
      title: "Inception",
      posterUrl: "https://pbcdn.aoneroom.com/image/inception.jpg",
      subjectType: 1,
      releaseYear: "2010",
      rating: 8.8,
      detailPath: "inception-123",
      genreLabel: "Sci-Fi, Action",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("8906247916759695608").update({
      rating: 9.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("8906247916759695609").set({
      userId: ALICE_UID,
      subjectId: "8906247916759695609",
      title: "Ghost",
      subjectType: 1,
      isAdmin: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject @DocumentId 'id' field in payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("8906247916759695610").set({
      id: "8906247916759695610",
      userId: ALICE_UID,
      subjectId: "8906247916759695610",
      title: "With Id",
      subjectType: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("8906247916759695608").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("8906247916759695611").set({
      userId: ALICE_UID,
      subjectId: "8906247916759695611",
      title: "Future",
      subjectType: 1,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("8906247916759695608").delete()
  );
});

test("Owner can create, update, and list watch_history while cross-user access is denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watch_history").doc("subj_99_s1_e2").set({
      userId: ALICE_UID,
      subjectId: "subj_99",
      title: "Severance",
      posterUrl: "https://pbcdn.aoneroom.com/image/sev.jpg",
      subjectType: 2,
      seasonNumber: 1,
      episodeNumber: 2,
      episodeTitle: "Half Loop",
      positionMs: 120000,
      durationMs: 2800000,
      detailPath: "severance-s1",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watch_history").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watch_history").doc("subj_99_s1_e2").update({
      positionMs: 450000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("watch_history").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("watch_history").doc("subj_99_s1_e2").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("watch_history").doc("subj_99_s1_e2").update({
      positionMs: 999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("hacked").set({
      userId: ALICE_UID,
      subjectId: "hacked",
      title: "Spoof",
      subjectType: 1,
      createdAt: now,
      updatedAt: now,
    })
  );
});

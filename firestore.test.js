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

function validRanking(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    displayName: "Player One",
    highestLevel: 12,
    levelsCompleted: 11,
    totalStars: 29,
    bestTimeSeconds: 14,
    totalTimeSeconds: 320,
    rankTier: "SILVER",
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write rankings", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("rankings").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("rankings").get());
  await assertFails(unauthDb.collection("rankings").doc(ALICE_UID).set(validRanking(ALICE_UID)));
});

test("Owner can create, update, and read ranking entries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("rankings").doc(ALICE_UID).set(validRanking(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("rankings").doc(ALICE_UID).get());

  await assertSucceeds(
    aliceDb.collection("rankings").doc(ALICE_UID).update({
      highestLevel: 26,
      levelsCompleted: 25,
      totalStars: 76,
      bestTimeSeconds: 11,
      totalTimeSeconds: 610,
      rankTier: "GOLD",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user writes are denied while authenticated ranking reads succeed", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("rankings").doc(BOB_UID).set(validRanking(BOB_UID, { displayName: "Bob", rankTier: "GOLD", totalStars: 88 }));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("rankings").doc(BOB_UID).get());
  await assertSucceeds(
    aliceDb.collection("rankings").where("rankTier", "in", ["BRONZE", "SILVER", "GOLD", "PLATINUM", "DIAMOND", "LEGEND"]).limit(100).get()
  );
  await assertSucceeds(
    aliceDb.collection("rankings").where("rankTier", "==", "GOLD").limit(100).get()
  );
  await assertFails(aliceDb.collection("rankings").doc(BOB_UID).update({ totalStars: 1 }));
  await assertFails(aliceDb.collection("rankings").doc(BOB_UID).delete());
});

test("Invalid payloads, shadow fields, future timestamps, and immutable mutations are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Ghost / shadow field rejected
  await assertFails(aliceDb.collection("rankings").doc(ALICE_UID).set(validRanking(ALICE_UID, { isAdmin: true })));

  // Invalid @DocumentId 'id' field rejected
  await assertFails(aliceDb.collection("rankings").doc(ALICE_UID).set(validRanking(ALICE_UID, { id: ALICE_UID })));

  // Invalid rankTier rejected
  await assertFails(aliceDb.collection("rankings").doc(ALICE_UID).set(validRanking(ALICE_UID, { rankTier: "MYTHIC" })));

  // Out-of-bounds stars rejected
  await assertFails(aliceDb.collection("rankings").doc(ALICE_UID).set(validRanking(ALICE_UID, { totalStars: 99999 })));

  // Tampered future timestamp rejected
  await assertFails(aliceDb.collection("rankings").doc(ALICE_UID).set(validRanking(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })));

  // Valid create, then attempt to overwrite immutable createdAt
  await assertSucceeds(aliceDb.collection("rankings").doc(ALICE_UID).set(validRanking(ALICE_UID)));
  await assertFails(
    aliceDb.collection("rankings").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

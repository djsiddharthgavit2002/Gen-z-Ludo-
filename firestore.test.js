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

function validSavedGameCreate(uid, overrides = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    userId: uid,
    currentPlayerIndex: 0,
    diceValue: 6,
    hasRolled: true,
    winnerIndex: -1,
    turnCount: 1,
    tokenSteps: [0, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1],
    playerNames: ["Red", "Blue", "Green", "Yellow"],
    voiceEnabled: true,
    voiceVolume: 0.85,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validMatchCreate(uid, overrides = {}) {
  return {
    userId: uid,
    winnerIndex: 2,
    winnerName: "Sheru Bhai",
    winnerColor: "GREEN",
    playerNames: ["Red", "Blue", "Sheru Bhai", "Yellow"],
    turnCount: 48,
    createdAt: new Date(Date.now() - 2000),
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

test("Unauthenticated user cannot read or write savedGames or matchHistory", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("savedGames").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("savedGames").doc("current").set(validSavedGameCreate(ALICE_UID))
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("matchHistory").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("matchHistory").doc("m1").set(validMatchCreate(ALICE_UID))
  );
});

test("Owner can create, update, list, get, and delete savedGames with Kotlin-mirrored payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const gameRef = aliceDb.collection("users").doc(ALICE_UID).collection("savedGames").doc("current");

  // List empty subcollection succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("savedGames").get());

  // Create
  await assertSucceeds(gameRef.set(validSavedGameCreate(ALICE_UID)));

  // Get
  await assertSucceeds(gameRef.get());

  // Partial update (preserving createdAt & userId)
  await assertSucceeds(
    gameRef.update({
      currentPlayerIndex: 1,
      diceValue: 0,
      hasRolled: false,
      turnCount: 2,
      tokenSteps: [5, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1],
      playerNames: ["Anime", "Faaaa", "Sheru", "Raja"],
      voiceEnabled: false,
      voiceVolume: 0.5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    gameRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field or @DocumentId 'id' field on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("savedGames").doc("slot2").set({
      ...validSavedGameCreate(ALICE_UID),
      id: "slot2",
    })
  );

  // Reject invalid tokenSteps length
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("savedGames").doc("slot3").set(
      validSavedGameCreate(ALICE_UID, { tokenSteps: [0, 1] })
    )
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("savedGames").doc("slot4").set(
      validSavedGameCreate(ALICE_UID, { updatedAt: new Date(Date.now() + 60000) })
    )
  );

  // Delete succeeds for owner
  await assertSucceeds(gameRef.delete());
});

test("Cross-user isolation: Bob cannot read, write, update, or delete Alice's savedGames or matchHistory", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(ALICE_UID).collection("savedGames").doc("current").set(validSavedGameCreate(ALICE_UID));
    await adminDb.collection("users").doc(ALICE_UID).collection("matchHistory").doc("match_1").set(validMatchCreate(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("savedGames").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("savedGames").doc("current").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("savedGames").doc("current").update({ turnCount: 99 }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("savedGames").doc("current").delete());

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("matchHistory").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("matchHistory").doc("match_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("matchHistory").doc("match_1").delete());
});

test("Owner can create, list, and delete matchHistory; updates are forbidden (immutable records)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const matchRef = aliceDb.collection("users").doc(ALICE_UID).collection("matchHistory").doc("match_1");

  await assertSucceeds(matchRef.set(validMatchCreate(ALICE_UID)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matchHistory").orderBy("createdAt", "desc").get()
  );

  // Terminal/immutable lock: update rejected
  await assertFails(matchRef.update({ winnerName: "Cheater" }));

  // Invalid color enum rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("matchHistory").doc("match_2").set(
      validMatchCreate(ALICE_UID, { winnerColor: "PURPLE" })
    )
  );

  // Invalid @DocumentId 'id' rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("matchHistory").doc("match_3").set({
      ...validMatchCreate(ALICE_UID),
      id: "match_3",
    })
  );

  await assertSucceeds(matchRef.delete());
});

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

function validProfilePayload(uid, now = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    displayName: "Franklin",
    activeCharacter: "DARIUS",
    cash: 15000,
    completedMissions: ["mission_repo"],
    unlockedWeapons: ["FISTS", "PISTOL"],
    ownedVehicleColor: "MIDNIGHT_BLUE",
    totalArrests: 0,
    totalEliminations: 4,
    highestWantedLevel: 2,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user cannot read or write career profile or heist logs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("heistLogs").get());
});

test("Owner can create, read, and partially update CareerProfile with valid bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      cash: 65000,
      activeCharacter: "MARCUS",
      completedMissions: ["mission_repo", "mission_vangelico"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field / shadow update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid character enum and negative cash
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeCharacter: "HACKER",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      cash: -100,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice profile and heistLogs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("heistLogs").doc("log_1").set({
      userId: ALICE_UID,
      missionId: "mission_repo",
      missionTitle: "Simeon's Repo",
      characterId: "DARIUS",
      payout: 15000,
      rating: "GOLD",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ cash: 0, updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("heistLogs").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("heistLogs").doc("log_2").set({
    userId: BOB_UID,
    missionId: "hack",
    missionTitle: "Hack",
    characterId: "CRAZ",
    payout: 100,
    rating: "BRONZE",
    createdAt: new Date(Date.now() - 1000),
  }));
});

test("Owner heistLogs support list, create, delete, and block update", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("heistLogs").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("heistLogs").doc("heist_01").set({
      userId: ALICE_UID,
      missionId: "mission_vangelico",
      missionTitle: "Vangelico Jewel Heist",
      characterId: "MARCUS",
      payout: 50000,
      rating: "GOLD",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("heistLogs").doc("heist_01").update({
      payout: 999999,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("heistLogs").doc("heist_01").delete()
  );
});

const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid_1";
const BOB = "bob_uid_2";
const CAROL = "carol_uid_3";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowPast() {
  return new Date(Date.now() - 1000);
}

function validProfile(uid) {
  const ts = nowPast();
  return {
    userId: uid,
    displayName: "Игрок",
    coins: 200,
    wins: 1,
    losses: 0,
    foundTotal: 2,
    selectedCharId: "fox",
    shirtColorHex: "#FF6B35",
    accessoryId: "none",
    unlockedChars: ["fox", "cat", "bunny", "bear"],
    unlockedAccessories: ["none"],
    dailyStreak: 1,
    lastDailyClaimDay: 20441,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validRoom(code, hostUid) {
  const ts = nowPast();
  return {
    roomCode: code,
    hostId: hostUid,
    mapId: "SCHOOL",
    status: "WAITING",
    openMatch: true,
    maxPlayers: 8,
    roundNumber: 1,
    seekerId: "",
    phaseEndsAtMs: 0,
    winnerSide: "",
    playerCount: 1,
    memberUids: [hostUid],
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPlayer(uid, role = "HIDER") {
  return {
    userId: uid,
    displayName: "Алиса",
    charId: "fox",
    shirtColorHex: "#00D4FF",
    accessoryId: "cap",
    role,
    found: false,
    hiddenInSpot: false,
    crouching: false,
    moving: true,
    running: false,
    posX: 1.5,
    posY: 0.0,
    posZ: -2.0,
    yaw: 90.0,
    updatedAt: nowPast(),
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users are blocked everywhere", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE).get());
  await assertFails(unauth.collection("users").doc(ALICE).set(validProfile(ALICE)));
  await assertFails(unauth.collection("leaderboard").where("publicEntry", "==", true).get());
  await assertFails(unauth.collection("rooms").where("openMatch", "==", true).where("status", "==", "WAITING").get());
});

test("User profile: owner create/update works; cross-user & ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE).set(validProfile(ALICE)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE).update({ coins: 350, wins: 2, updatedAt: nowPast() }));

  await assertFails(bobDb.collection("users").doc(ALICE).get());
  await assertFails(bobDb.collection("users").doc(ALICE).update({ coins: 9999, updatedAt: nowPast() }));
  await assertFails(aliceDb.collection("users").doc(ALICE).update({ ghostField: true, updatedAt: nowPast() }));
  await assertFails(aliceDb.collection("users").doc(ALICE).update({ createdAt: nowPast(), updatedAt: nowPast() }));
  await assertFails(aliceDb.collection("users").doc(ALICE).update({ updatedAt: new Date(Date.now() + 60000) }));
});

test("Leaderboard: owner writes, others read publicEntry query, unfiltered list fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE).set({
      userId: ALICE,
      displayName: "Алиса",
      wins: 5,
      losses: 2,
      coins: 500,
      selectedCharId: "fox",
      publicEntry: true,
      updatedAt: nowPast(),
    })
  );
  await assertSucceeds(bobDb.collection("leaderboard").where("publicEntry", "==", true).get());
  await assertFails(bobDb.collection("leaderboard").get());
  await assertFails(bobDb.collection("leaderboard").doc(ALICE).update({ wins: 99, updatedAt: nowPast() }));
});

test("Rooms: create, quick-match query, join, seeker tag, non-member denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL).firestore();
  const code = "AB12CD";

  await assertSucceeds(aliceDb.collection("rooms").doc(code).set(validRoom(code, ALICE)));
  await assertSucceeds(bobDb.collection("rooms").where("openMatch", "==", true).where("status", "==", "WAITING").get());
  await assertFails(bobDb.collection("rooms").get());

  // Bob joins waiting room
  await assertSucceeds(
    bobDb.collection("rooms").doc(code).update({
      memberUids: [ALICE, BOB],
      playerCount: 2,
      updatedAt: nowPast(),
    })
  );

  // Players write their own docs
  await assertSucceeds(aliceDb.collection("rooms").doc(code).collection("players").doc(ALICE).set(validPlayer(ALICE, "SEEKER")));
  await assertSucceeds(bobDb.collection("rooms").doc(code).collection("players").doc(BOB).set(validPlayer(BOB, "HIDER")));

  // Members can read each other; Carol (non-member) cannot read Bob
  await assertSucceeds(aliceDb.collection("rooms").doc(code).collection("players").doc(BOB).get());
  await assertFails(carolDb.collection("rooms").doc(code).collection("players").doc(BOB).get());

  // Host starts SEEKING phase with Alice as seeker
  await assertSucceeds(
    aliceDb.collection("rooms").doc(code).update({
      status: "SEEKING",
      seekerId: ALICE,
      phaseEndsAtMs: Date.now() + 300000,
      updatedAt: nowPast(),
    })
  );

  // Seeker can tag Bob as found
  await assertSucceeds(
    aliceDb.collection("rooms").doc(code).collection("players").doc(BOB).update({
      found: true,
      hiddenInSpot: false,
      updatedAt: nowPast(),
    })
  );

  // Bob cannot tag himself or alter Alice's position
  await assertFails(
    bobDb.collection("rooms").doc(code).collection("players").doc(ALICE).update({
      posX: 50,
      updatedAt: nowPast(),
    })
  );
});

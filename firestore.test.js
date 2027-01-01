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
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write user data", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("goals").get());
  await assertFails(db.collection("shared_goals").get());
});

test("Owner can create, update, and list goals; cross-user access denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("goals").doc("goal_1").set({
      userId: ALICE_UID,
      title: "Achieve IELTS 8.0",
      description: "Six-month structured plan",
      category: "Education",
      priority: "HIGH",
      status: "IN_PROGRESS",
      startDate: "2027-01-01",
      deadline: "2027-07-01",
      targetValue: 8.0,
      currentValue: 6.5,
      unit: "band",
      smartScore: 90,
      milestones: ["Mock test 1", "Mock test 2"],
      completedMilestones: ["Mock test 1"],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("goals").doc("goal_1").update({
      currentValue: 7.0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("goals").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("goals").doc("goal_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("goals").get());

  // Reject ghost field and @DocumentId "id"
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("goals").doc("goal_bad").set({
      id: "goal_bad",
      userId: ALICE_UID,
      title: "Bad",
      category: "Education",
      priority: "LOW",
      status: "NOT_STARTED",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Achievements block duplicate update claims", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("achievements").doc("first_goal").set({
      userId: ALICE_UID,
      badgeKey: "first_goal",
      xpAwarded: 50,
      createdAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("achievements").doc("first_goal").update({
      xpAwarded: 9999,
    })
  );
});

test("Shared goals allow get by signed-in users and scoped owner list only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);
  await assertSucceeds(
    aliceDb.collection("shared_goals").doc("share_1").set({
      ownerId: ALICE_UID,
      ownerName: "Alice",
      title: "Run Half Marathon",
      progressPercent: 45,
      status: "IN_PROGRESS",
      createdAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("shared_goals").doc("share_1").get());
  await assertSucceeds(aliceDb.collection("shared_goals").where("ownerId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("shared_goals").get());
});

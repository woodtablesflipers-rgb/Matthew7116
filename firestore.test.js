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

function validProfilePayload(uid) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    displayName: "Alex Runner",
    ageConfirmed16Plus: true,
    fitnessGoal: "HYBRID_ATHLETE",
    experienceLevel: "INTERMEDIATE",
    weeklyMileGoal: 15.0,
    membershipStatus: "FREE",
    membershipPlanPriceUsd: 0.0,
    membershipPassCode: "SC-FREE-9042",
    aiPlansUsedToday: 0,
    createdAt: now,
    updatedAt: now,
  };
}

function validWorkoutPayload(uid, status = "IN_PROGRESS") {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    title: "Upper Body Power",
    category: "STRENGTH",
    durationMinutes: 35,
    caloriesBurned: 280,
    completedExercises: status === "COMPLETED" ? 5 : 2,
    totalExercises: 5,
    exerciseSummary: "Push-ups, Rows, Shoulder Press, Planks, Dips",
    aiGenerated: false,
    status,
    createdAt: now,
    updatedAt: now,
  };
}

function validRunPayload(uid) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    title: "Morning Tempo Miles",
    distanceMiles: 3.15,
    durationSeconds: 1620,
    avgPaceSecPerMile: 514,
    caloriesBurned: 340,
    trackingSource: "GPS",
    notes: "Felt strong on the final mile",
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user cannot read or write any profile, workout, or run", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("workouts").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("runs").get());
});

test("Authenticated owner can create and update AthleteProfile including $5.99/mo pass", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(profileRef.set(validProfilePayload(ALICE_UID)));
  await assertSucceeds(profileRef.get());

  // Cannot list /users collection
  await assertFails(aliceDb.collection("users").get());

  // Activate $5.99/mo Pro Pass
  const now = new Date(Date.now() - 500);
  await assertSucceeds(
    profileRef.update({
      membershipStatus: "PRO_ACTIVE",
      membershipPlanPriceUsd: 5.99,
      membershipPassCode: "SC-PRO-8821",
      membershipUpdatedAt: now,
      updatedAt: now,
    })
  );

  // Reject price mismatch (e.g. PRO_ACTIVE with $0.00)
  await assertFails(
    profileRef.update({
      membershipStatus: "PRO_ACTIVE",
      membershipPlanPriceUsd: 0.0,
      membershipPassCode: "SC-PRO-8821",
      membershipUpdatedAt: now,
      updatedAt: now,
    })
  );

  // Reject shadow/ghost field injection
  await assertFails(
    profileRef.update({
      fitnessGoal: "RUNNING_ENDURANCE",
      isAdmin: true,
      updatedAt: now,
    })
  );

  // Reject under-16 profile creation
  const badProfile = { ...validProfilePayload(BOB_UID), ageConfirmed16Plus: false };
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(BOB_UID).set(badProfile));
});

test("Cross-user isolation blocks reading or writing another user's data", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workouts").doc("w_1").set(validWorkoutPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("runs").doc("r_1").set(validRunPayload(ALICE_UID))
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("workouts").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("runs").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("runs").doc("r_2").set(validRunPayload(ALICE_UID))
  );
});

test("Workouts enforce schema, @DocumentId exclusion, and terminal COMPLETED lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const workoutsCol = aliceDb.collection("users").doc(ALICE_UID).collection("workouts");

  // List on empty subcollection succeeds for owner
  await assertSucceeds(workoutsCol.get());

  // Reject payload containing @DocumentId 'id'
  await assertFails(
    workoutsCol.doc("w_bad").set({ id: "w_bad", ...validWorkoutPayload(ALICE_UID) })
  );

  // Create in-progress workout
  await assertSucceeds(workoutsCol.doc("w_1").set(validWorkoutPayload(ALICE_UID, "IN_PROGRESS")));

  // Complete workout
  const now = new Date(Date.now() - 500);
  await assertSucceeds(
    workoutsCol.doc("w_1").update({
      completedExercises: 5,
      status: "COMPLETED",
      updatedAt: now,
    })
  );

  // Terminal state lock: once COMPLETED, cannot mutate back or update
  await assertFails(
    workoutsCol.doc("w_1").update({
      completedExercises: 1,
      status: "IN_PROGRESS",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Owner can delete workout
  await assertSucceeds(workoutsCol.doc("w_1").delete());
});

test("Runs enforce valid miles, pace, future timestamp rejection, and AI feedback updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const runsCol = aliceDb.collection("users").doc(ALICE_UID).collection("runs");

  await assertSucceeds(runsCol.doc("r_1").set(validRunPayload(ALICE_UID)));

  // Attach AI feedback
  await assertSucceeds(
    runsCol.doc("r_1").update({
      aiFeedback: "Strong negative split! Keep cadence high on recovery runs.",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  const futureRun = { ...validRunPayload(ALICE_UID), createdAt: new Date(Date.now() + 60000) };
  await assertFails(runsCol.doc("r_future").set(futureRun));

  // Reject immutable createdAt modification
  await assertFails(
    runsCol.doc("r_1").update({
      createdAt: new Date(Date.now() - 300),
      updatedAt: new Date(Date.now() - 300),
    })
  );
});

const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid_001";
const BOB = "bob_uid_002";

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

const pastTs = () => new Date(Date.now() - 2000);
const futureTs = () => new Date(Date.now() + 60000);

function validProfile(uid, ts = pastTs()) {
  return {
    userId: uid,
    fullName: "Abebe Bikila",
    age: 26,
    gender: "Male",
    heightCm: 175.0,
    currentWeightKg: 70.0,
    targetWeightKg: 72.0,
    experience: "Intermediate",
    goal: "Muscle gain",
    workoutLocation: "Gym",
    equipment: "Dumbbells, Barbell",
    daysPerWeek: 4,
    workoutDurationMin: 45,
    dietaryPreferences: "Balanced / Local foods",
    allergies: "None",
    foodBudget: "Budget-friendly",
    country: "Ethiopia",
    city: "Addis Ababa",
    activityLevel: "Moderately Active",
    calorieTarget: 2600,
    proteinTargetG: 140,
    carbsTargetG: 320,
    fatTargetG: 72,
    waterTargetMl: 2500,
    onboardingComplete: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users are denied across private and public collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE).get());
  await assertFails(db.collection("users").doc(ALICE).collection("food_logs").get());
  await assertFails(db.collection("challenges").where("visibility", "==", "PUBLIC").get());
  await assertFails(db.collection("community_posts").where("visibility", "==", "PUBLIC").get());
});

test("Owner can create and update profile; cross-user & ghost fields rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const created = pastTs();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE).set(validProfile(ALICE, created)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).update({
      city: "Hawassa",
      calorieTarget: 2700,
      updatedAt: pastTs(),
    })
  );

  // Reject cross-user read & write
  await assertFails(bobDb.collection("users").doc(ALICE).get());
  await assertFails(bobDb.collection("users").doc(ALICE).update({ city: "Hack", updatedAt: pastTs() }));

  // Reject ghost field & future timestamp & @DocumentId 'id'
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({ isAdmin: true, updatedAt: pastTs() })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({ calorieTarget: 2800, updatedAt: futureTs() })
  );
  await assertFails(
    bobDb.collection("users").doc(BOB).set({ ...validProfile(BOB, created), id: BOB })
  );
});

test("Workout create & terminal COMPLETED locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const ts = pastTs();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("workouts").doc("wk_1").set({
      userId: ALICE,
      title: "Upper Body Strength",
      focusArea: "Chest & Back",
      status: "COMPLETED",
      durationMinutes: 45,
      totalSets: 12,
      totalReps: 120,
      totalVolumeKg: 2400.5,
      estimatedCalories: 330,
      energyLevel: 4,
      notes: "Felt strong",
      exerciseSummaries: ["Bench Press: 4 sets"],
      dateKey: "2026-12-20",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Completed workout cannot be mutated
  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("workouts").doc("wk_1").update({
      title: "Altered",
      updatedAt: pastTs(),
    })
  );
});

test("Food log, hydration, grocery, measurement, recovery & AI message CRUD", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = pastTs();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("food_logs").doc("f1").set({
      userId: ALICE,
      name: "Injera & Misir Wot",
      mealType: "LUNCH",
      servingSize: "1 plate",
      calories: 470,
      proteinG: 19.2,
      carbsG: 80.0,
      fatG: 7.0,
      fiberG: 12.7,
      source: "VERIFIED_LOCAL",
      dateKey: "2026-12-20",
      notes: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE).collection("food_logs").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("hydration_logs").doc("h1").set({
      userId: ALICE,
      amountMl: 500,
      dateKey: "2026-12-20",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("grocery_items").doc("g1").set({
      userId: ALICE,
      name: "Red Lentils",
      category: "LEGUMES",
      quantityLabel: "1 kg",
      estimatedPriceEtb: 180.0,
      purchased: false,
      localSourceHint: "Local market",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("grocery_items").doc("g1").update({
      purchased: true,
      updatedAt: pastTs(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("measurements").doc("m1").set({
      userId: ALICE,
      weightKg: 70.5,
      waistCm: 82.0,
      chestCm: 98.0,
      armCm: 35.0,
      thighCm: 56.0,
      dateKey: "2026-12-20",
      note: "Morning check",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("recovery_logs").doc("r1").set({
      userId: ALICE,
      sleepHours: 7.5,
      sleepQuality: 4,
      sorenessLevel: 2,
      fatigueLevel: 2,
      note: "Good energy",
      dateKey: "2026-12-20",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("ai_messages").doc("a1").set({
      userId: ALICE,
      role: "USER",
      content: "Build me a high protein Ethiopian meal plan",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Public challenges & posts allow filtered query, reject unfiltered list", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = pastTs();

  await assertSucceeds(
    aliceDb.collection("challenges").doc("ch_1").set({
      creatorId: ALICE,
      creatorName: "Abebe",
      title: "30-Day Consistency",
      description: "Train or walk 20+ minutes daily for 30 days.",
      category: "CONSISTENCY",
      targetDays: 30,
      visibility: "PUBLIC",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered query matches rule
  await assertSucceeds(bobDb.collection("challenges").where("visibility", "==", "PUBLIC").get());
  // Unfiltered query denied
  await assertFails(bobDb.collection("challenges").get());
  // Bob cannot delete Alice's challenge
  await assertFails(bobDb.collection("challenges").doc("ch_1").delete());

  await assertSucceeds(
    aliceDb.collection("community_posts").doc("p_1").set({
      creatorId: ALICE,
      creatorName: "Abebe",
      message: "Completed my first week!",
      achievementTag: "Streak",
      visibility: "PUBLIC",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(bobDb.collection("community_posts").where("visibility", "==", "PUBLIC").get());
  await assertFails(bobDb.collection("community_posts").get());
});

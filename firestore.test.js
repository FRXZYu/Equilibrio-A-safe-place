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

function validUserPayload(uid, ts) {
  return {
    uid,
    email: "usuario@ejemplo.com",
    name: "Andrea",
    photoBase64: "AQIDBA==",
    birthDate: "15/06/1998",
    zodiacSign: "",
    zodiacSymbol: "",
    monthlyGoal: "Dormir mejor y disfrutar cada día",
    chosenFocusDimensions: [0, 2],
    currentScores: { "0": 7, "1": 6, "2": 8, "3": 7, "4": 6, "5": 7 },
    previousScores: { "0": 5, "1": 5, "2": 5, "3": 5, "4": 5, "5": 5 },
    profileCompleted: true,
    assessmentCompleted: true,
    assessmentLastUpdatedMillis: 1700000000000,
    savedMissionIds: ["m1"],
    themeMode: "SYSTEM",
    firstDayOfWeek: "MONDAY",
    dailyGoalCount: 3,
    confirmHabitCompletion: true,
    lastGoalChangeReason: "",
    dailyReminderEnabled: false,
    dailyReminderHour: 20,
    dailyReminderMinute: 0,
    streakGuardianEnabled: false,
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated user: cannot read or write users or subcollections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, past)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("completions").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("customMissions").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("cosmetics").get());
});

test("Owner create, read, and partial update on /users/{userId} succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, created))
  );

  // Create without zodiacSign/zodiacSymbol succeeds
  const payloadWithoutZodiac = validUserPayload("alice_no_zodiac", created);
  delete payloadWithoutZodiac.zodiacSign;
  delete payloadWithoutZodiac.zodiacSymbol;
  await assertSucceeds(
    testEnv.authenticatedContext("alice_no_zodiac").firestore()
      .collection("users").doc("alice_no_zodiac").set(payloadWithoutZodiac)
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      monthlyGoal: "Nueva meta de calma",
      lastGoalChangeReason: "Priorizar descanso",
      updatedAt: updated,
    })
  );

  // Reject tampering with createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: updated,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      monthlyGoal: "Meta futura",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user access is denied on user profile and subcollections", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, created));
    await db.collection("users").doc(BOB_UID).collection("completions").doc("m1_2026-12-08").set({
      userId: BOB_UID,
      missionId: "m1",
      dimensionIndex: 0,
      date: "2026-12-08",
      reflectionNote: "Privado",
      completedAtMillis: 1700000000000,
      expAwarded: 20,
      countsTowardDailyCap: true,
      updatedAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).update({ name: "Hack", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("completions").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("customMissions").doc("cm1").set({
      userId: ALICE_UID,
      missionId: "cm1",
      dimensionIndex: 0,
      title: "Hijack",
      description: "",
      benefit: "",
      durationLabel: "10 min",
      durationMinutes: 10,
      frequency: "Diariamente",
      habit: true,
      expReward: 20,
      difficulty: "Media",
      habitDays: "1,2,3",
      habitEndRule: "Nunca",
      createdAtMillis: 1700000000000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can manage customMissions, completions, streakFreezes, and dailyPlans", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 1000);

  // customMissions
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("customMissions").doc("custom_1").set({
      userId: ALICE_UID,
      missionId: "custom_1",
      dimensionIndex: 2,
      title: "Leer 15 minutos",
      description: "Antes de dormir",
      benefit: "Mejor descanso",
      durationLabel: "15 min",
      durationMinutes: 15,
      frequency: "Diariamente",
      habit: true,
      expReward: 30,
      difficulty: "Fácil",
      habitDays: "1,2,3,4,5",
      habitEndRule: "Nunca",
      habitRepeatWeeks: 2,
      createdAtMillis: 1700000000000,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("customMissions").get());

  // completions (with and without optional helpfulRating)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("completions").doc("custom_1_2026-12-08").set({
      userId: ALICE_UID,
      missionId: "custom_1",
      dimensionIndex: 2,
      date: "2026-12-08",
      helpfulRating: "HELPFUL",
      reflectionNote: "Me ayudó mucho a desconectar",
      completedAtMillis: 1700000000000,
      expAwarded: 30,
      countsTowardDailyCap: true,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("completions").doc("m2_2026-12-08").set({
      userId: ALICE_UID,
      missionId: "m2",
      dimensionIndex: 0,
      date: "2026-12-08",
      reflectionNote: "",
      completedAtMillis: 1700000005000,
      expAwarded: 20,
      countsTowardDailyCap: true,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("completions").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("completions").doc("m2_2026-12-08").delete());

  // streakFreezes
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("streakFreezes").doc("2026-12-08").set({
      userId: ALICE_UID,
      date: "2026-12-08",
      expSpent: 100,
      createdAtMillis: 1700000000000,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("streakFreezes").get());

  // dailyPlans
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyPlans").doc("2026-12-08_0").set({
      userId: ALICE_UID,
      date: "2026-12-08",
      slotIndex: 0,
      missionId: "custom_1",
      dimensionIndex: 2,
      wasSwapped: false,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("dailyPlans").get());

  // cosmetics & equipped cosmetics on user doc
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cosmetics").doc("theme_ocre_sol").set({
      userId: ALICE_UID,
      cosmeticId: "theme_ocre_sol",
      expSpent: 60,
      unlockedAtMillis: 1700000000000,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("cosmetics").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(
      {
        ...validUserPayload(ALICE_UID, ts),
        equippedThemeId: "theme_ocre_sol",
        equippedFrameId: "frame_aro_ocre",
      }
    )
  );

  // cross-user cannot read or write cosmetics
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cosmetics").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("cosmetics").doc("theme_ocre_sol").set({
      userId: BOB_UID,
      cosmeticId: "theme_ocre_sol",
      expSpent: 60,
      unlockedAtMillis: 1700000000000,
      updatedAt: ts,
    })
  );
});

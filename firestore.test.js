const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_flowstate_123";
const BOB_UID = "bob_flowstate_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

test("Unauthenticated user cannot read or write profiles, screen time, or routines", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const pastTime = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("daily_screen_time")
      .get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .set({
        userId: ALICE_UID,
        weeklyBudgetMinutes: 1680,
        alertAt80Percent: true,
        alertAt100Percent: true,
        dailyFocusGoalMinutes: 30,
        careerPoints: 100,
        currentStreakDays: 2,
        createdAt: pastTime,
        updatedAt: pastTime,
      })
  );
});

test("Authenticated owner: valid UserCloudProfile create, partial update, and immutable guards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      weeklyBudgetMinutes: 1680,
      alertAt80Percent: true,
      alertAt100Percent: true,
      dailyFocusGoalMinutes: 45,
      careerPoints: 250,
      currentStreakDays: 4,
      lastSyncedDevice: "Pixel 8",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      weeklyBudgetMinutes: 1260,
      careerPoints: 300,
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

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      weeklyBudgetMinutes: 1200,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Authenticated owner: daily_screen_time and routines subcollections enforce Kotlin payload parity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // Empty subcollection list works safely for owner
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("daily_screen_time")
      .get()
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("daily_screen_time")
      .doc("2026-11-25")
      .set({
        userId: ALICE_UID,
        dateKey: "2026-11-25",
        totalScreenTimeSeconds: 5400,
        focusActualSeconds: 1800,
        focusIntendedSeconds: 1800,
        totalAppOpens: 12,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject @DocumentId "id" field leaked into body
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("daily_screen_time")
      .doc("2026-11-24")
      .set({
        id: "2026-11-24",
        userId: ALICE_UID,
        dateKey: "2026-11-24",
        totalScreenTimeSeconds: 3600,
        focusActualSeconds: 900,
        focusIntendedSeconds: 900,
        totalAppOpens: 5,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Routine create & update
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("routines")
      .doc("R_WORK")
      .set({
        userId: ALICE_UID,
        name: "Deep Morning",
        category: "DEEP_WORK",
        difficulty: "STRICT",
        enabled: true,
        startHour: 9,
        startMinute: 0,
        endHour: 12,
        endMinute: 0,
        daysOfWeek: [1, 2, 3, 4, 5],
        blockedAppPackages: ["com.instagram.android"],
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("routines")
      .doc("R_WORK")
      .update({
        enabled: false,
        updatedAt: updated,
      })
  );
});

test("Cross-user isolation: Bob cannot read or modify Alice's data", async () => {
  const past = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      weeklyBudgetMinutes: 1680,
      alertAt80Percent: true,
      alertAt100Percent: true,
      dailyFocusGoalMinutes: 30,
      careerPoints: 50,
      currentStreakDays: 1,
      createdAt: past,
      updatedAt: past,
    });
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("daily_screen_time")
      .doc("2026-11-25")
      .set({
        userId: ALICE_UID,
        dateKey: "2026-11-25",
        totalScreenTimeSeconds: 4200,
        focusActualSeconds: 1200,
        focusIntendedSeconds: 1500,
        totalAppOpens: 9,
        createdAt: past,
        updatedAt: past,
      });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("daily_screen_time")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("daily_screen_time")
      .doc("2026-11-25")
      .update({ totalScreenTimeSeconds: 0, updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("routines").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("focus_sessions").get()
  );
});

test("Authenticated owner: focus_sessions subcollection enforces schema and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("focus_sessions")
      .doc("WFH_1700000000000_1")
      .set({
        userId: ALICE_UID,
        startedAtMillis: 1700000000000,
        endedAtMillis: 1700001500000,
        intendedDurationSeconds: 1500,
        actualDurationSeconds: 1500,
        modeTitle: "Pomodoro (Watch)",
        lockdownMode: true,
        completedNaturally: true,
        earnedPoints: 37,
        sourceDevice: "Watch",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("focus_sessions")
      .doc("WFH_1700000000000_1")
      .update({
        earnedPoints: 40,
        updatedAt: updated,
      })
  );

  // Reject ghost field / tampered points beyond bounds
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("focus_sessions")
      .doc("WFH_BAD")
      .set({
        userId: ALICE_UID,
        startedAtMillis: 1700000000000,
        endedAtMillis: 1700001500000,
        intendedDurationSeconds: 1500,
        actualDurationSeconds: 1500,
        modeTitle: "Pomodoro",
        lockdownMode: true,
        completedNaturally: true,
        earnedPoints: 9999999,
        sourceDevice: "Watch",
        createdAt: created,
        updatedAt: created,
      })
  );
});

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function pastDate() {
  return new Date(Date.now() - 2000);
}

test("Unauthenticated user cannot read or write any SideQuest data", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Intruder",
      globalXp: 0,
      globalLevel: 1,
      onboardingCompleted: false,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("User profile create, partial update, and cross-user isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  // Valid create matching SideQuestRepository.ensureUserDocumentExists
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_q",
      displayName: "Alice",
      bio: "",
      photoUrl: "crest_default",
      selectedTitle: "Initiate",
      globalXp: 0,
      globalLevel: 1,
      onboardingCompleted: false,
      tosAcceptedVersion: "",
      tosAcceptedAtMillis: 0,
      themeMode: "DARK",
      accentKey: "ELECTRIC_BLUE",
      soundEnabled: true,
      soundVolume: 0.7,
      animationsEnabled: true,
      notificationsEnabled: false,
      taskRemindersEnabled: true,
      morningSummaryEnabled: true,
      weeklySummaryEnabled: true,
      morningSummaryHour: 8,
      morningSummaryMinute: 0,
      dashboardOrder: ["PROGRESSION", "SUMMARY", "INCOMPLETE", "COMPLETED"],
      lastSettledDate: "2026-12-22",
      effectiveTimeZone: "UTC",
      deletionRequestedAtMillis: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user read & write denied
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).update({ displayName: "Hijacked", updatedAt: pastDate() })
  );

  // Shadow/ghost field denied
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({ isAdmin: true, updatedAt: pastDate() })
  );

  // Negative XP denied
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({ globalXp: -10, updatedAt: pastDate() })
  );

  // Future timestamp denied
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      displayName: "Alice",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Valid partial update including curated accent keys
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Vanguard",
      accentKey: "EMERALD_SAGE",
      globalXp: 150,
      globalLevel: 2,
      updatedAt: pastDate(),
    })
  );

  // Invalid accent key denied
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      accentKey: "INVALID_NEON",
      updatedAt: pastDate(),
    })
  );
});

test("Category creation, hex guard, XP updates, and cross-user denial", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("categories").doc("cat_fitness").set({
      userId: ALICE_UID,
      name: "Fitness",
      description: "Gym and basketball",
      colorHex: "#E65C4F",
      iconKey: "fitness",
      categoryXp: 0,
      categoryLevel: 1,
      archived: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Invalid color hex rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("categories").doc("cat_bad").set({
      userId: ALICE_UID,
      name: "Bad",
      colorHex: "red",
      iconKey: "star",
      categoryXp: 0,
      categoryLevel: 1,
      archived: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot list Alice's categories
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("categories").get());
  // Alice can list her own (even unfiltered under /users/{uid}/...)
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("categories").get());
});

test("Task creation enforces fixed priority XP & locks category/date/deadline on update", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate();

  // Mismatched XP for priority MUST FAIL (tampering prevention)
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("tasks").doc("tsk_tamper").set({
      userId: ALICE_UID,
      title: "Easy task",
      categoryId: "cat_fitness",
      priority: "LOW",
      xpValue: 150, // forged! LOW must be 5
      assignedDate: "2026-12-22",
      recurring: false,
      recurrenceType: "NONE",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid task creation
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("tasks").doc("tsk_1").set({
      userId: ALICE_UID,
      title: "Evening Basketball",
      description: "Full court run",
      notes: "",
      categoryId: "cat_fitness",
      priority: "HIGH",
      xpValue: 40,
      assignedDate: "2026-12-22",
      deadlineTime: "19:00",
      recurring: false,
      recurrenceType: "NONE",
      recurrenceDays: [],
      recurrenceIntervalDays: 1,
      recurrenceCustomDates: [],
      recurrenceEndDate: "",
      recurrencePaused: false,
      recurrenceRestartDate: "",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Category locked after creation -> MUST FAIL
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("tasks").doc("tsk_1").update({
      categoryId: "cat_work",
      updatedAt: pastDate(),
    })
  );

  // Priority change with matching XP -> SUCCEEDS
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("tasks").doc("tsk_1").update({
      priority: "URGENT",
      xpValue: 150,
      updatedAt: pastDate(),
    })
  );
});

test("Occurrence locks title/description after completion while permitting priority XP recalculation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("occurrences").doc("tsk_1_2026-12-22").set({
      userId: ALICE_UID,
      taskId: "tsk_1",
      title: "Morning Lift",
      description: "Push day",
      notes: "",
      categoryId: "cat_fitness",
      priority: "MEDIUM",
      xpValue: 20,
      scheduledDate: "2026-12-22",
      originalDate: "2026-12-22",
      deadlineTime: "",
      recurring: true,
      status: "PENDING",
      awardedXp: 0,
      completedAtMillis: 0,
      settledAtMillis: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Complete occurrence
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("occurrences").doc("tsk_1_2026-12-22").update({
      status: "COMPLETED",
      awardedXp: 20,
      completedAtMillis: Date.now(),
      updatedAt: pastDate(),
    })
  );

  // Editing title AFTER completion MUST FAIL
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("occurrences").doc("tsk_1_2026-12-22").update({
      title: "Changed After Done",
      updatedAt: pastDate(),
    })
  );

  // Priority recalculation AFTER completion MUST SUCCEED
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("occurrences").doc("tsk_1_2026-12-22").update({
      priority: "HIGH",
      xpValue: 40,
      awardedXp: 40,
      updatedAt: pastDate(),
    })
  );
});

test("XP transactions are append-only immutable records", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("xpTransactions").doc("reward_occ1").set({
      userId: ALICE_UID,
      occurrenceId: "occ1",
      taskId: "tsk_1",
      categoryId: "cat_fitness",
      txType: "COMPLETION_REWARD",
      deltaXp: 40,
      dateKey: "2026-12-22",
      description: "Completed: Morning Lift",
      createdAt: ts,
    })
  );

  // Updating an immutable XP transaction MUST FAIL
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("xpTransactions").doc("reward_occ1").update({
      deltaXp: 150,
    })
  );
});

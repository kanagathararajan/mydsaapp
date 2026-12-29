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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastTs = (offsetMs = 5000) => new Date(Date.now() - offsetMs);

function makeProfile(uid, ts = pastTs()) {
  return {
    userId: uid,
    displayName: "Tharaka",
    timezone: "Asia/Kolkata",
    placementDate: "2027-07-01",
    currentTopicId: "foundation_arrays",
    lightStudyMode: false,
    mentorLanguage: "ENGLISH",
    darkThemeMode: "SYSTEM",
    internshipStartTime: "17:30",
    internshipEndTime: "19:30",
    createdAt: ts,
    updatedAt: ts,
  };
}

function makeDailyLog(uid, dateKey = "2026-12-29", ts = pastTs()) {
  return {
    userId: uid,
    dateKey,
    minutesSpent: 25,
    problemsCount: 1,
    independentCount: 1,
    hintsCount: 0,
    assistedCount: 0,
    approachSummary: "Tried brute force first, then used prefix sum.",
    keyTakeaway: "Negative numbers break sliding window.",
    minimalMode: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

function makeProblem(uid, ts = pastTs()) {
  return {
    userId: uid,
    title: "Subarray Sum Equals K",
    leetcodeNumber: 560,
    url: "https://leetcode.com/problems/subarray-sum-equals-k/",
    difficulty: "MEDIUM",
    topic: "Prefix Sum",
    dateKey: "2026-12-29",
    timeSpentMinutes: 35,
    status: "SOLVED_WITH_HINTS",
    cppCode: "int subarraySum(vector<int>& nums, int k) { return 0; }",
    initialApproach: "Tried sliding window, failed on negatives.",
    mistakesMade: "Forgot mp[0] = 1.",
    conceptsLearned: "Prefix sum + hashmap.",
    personalNotes: "Revisit in 3 days.",
    revisionDate: "2027-01-01",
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user is denied all reads and writes", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(makeProfile(ALICE_UID)));
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("dailyLogs").get()
  );
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("problems").get()
  );
});

test("Owner can create and partially update profile; cross-user and extra keys fail", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).set(makeProfile(ALICE_UID)));
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      mentorLanguage: "TAMIL",
      lightStudyMode: true,
      updatedAt: pastTs(1000),
    })
  );

  // Cross-user access denied
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).update({ displayName: "Hack" }));

  // Future timestamp denied
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      displayName: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Immutable createdAt mutation denied
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      createdAt: pastTs(500),
      updatedAt: pastTs(500),
    })
  );

  // Ghost field denied
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastTs(500),
    })
  );
});

test("Daily logs enforce dateKey parity, genuine non-empty approach, and strict isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const col = alice.collection("users").doc(ALICE_UID).collection("dailyLogs");

  await assertSucceeds(col.doc("2026-12-29").set(makeDailyLog(ALICE_UID, "2026-12-29")));
  await assertSucceeds(col.get());
  await assertSucceeds(
    col.doc("2026-12-29").update({
      minutesSpent: 50,
      problemsCount: 2,
      updatedAt: pastTs(1000),
    })
  );

  // Mismatched dateKey vs doc ID rejected
  await assertFails(col.doc("2026-12-28").set(makeDailyLog(ALICE_UID, "2026-12-29")));

  // Empty approach rejected (must record genuine attempt)
  await assertFails(
    col.doc("2026-12-30").set({ ...makeDailyLog(ALICE_UID, "2026-12-30"), approachSummary: "" })
  );

  // Extra @DocumentId 'id' rejected
  await assertFails(
    col.doc("2026-12-31").set({ ...makeDailyLog(ALICE_UID, "2026-12-31"), id: "2026-12-31" })
  );

  // Cross-user list denied
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("dailyLogs").get()
  );
});

test("Problems, timetable, reminders, confusion notes, and roadmap progress enforce schema", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const base = alice.collection("users").doc(ALICE_UID);
  const ts = pastTs();

  // Problems
  await assertSucceeds(base.collection("problems").doc("prob_1").set(makeProblem(ALICE_UID, ts)));
  await assertSucceeds(base.collection("problems").get());
  await assertFails(
    base.collection("problems").doc("prob_bad").set({ ...makeProblem(ALICE_UID, ts), status: "FAKE" })
  );

  // Timetable
  await assertSucceeds(
    base.collection("timetable").doc("wd_05").set({
      userId: ALICE_UID,
      scheduleType: "WEEKDAY",
      title: "SDE class & primary DSA practice",
      category: "DSA",
      startMinutes: 720,
      endMinutes: 900,
      lightStudyMinutes: 15,
      completedToday: "",
      sortOrder: 5,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // endMinutes <= startMinutes must fail
  await assertFails(
    base.collection("timetable").doc("wd_bad").set({
      userId: ALICE_UID,
      scheduleType: "WEEKDAY",
      title: "Invalid",
      category: "DSA",
      startMinutes: 900,
      endMinutes: 720,
      lightStudyMinutes: 15,
      completedToday: "",
      sortOrder: 6,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reminders
  await assertSucceeds(
    base.collection("reminders").doc("rem_dsa_start").set({
      userId: ALICE_UID,
      label: "Start DSA Practice",
      message: "Start your DSA practice.",
      hour: 12,
      minute: 0,
      enabled: true,
      snoozedUntilEpochMs: 0,
      sortOrder: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Confusion notes
  await assertSucceeds(
    base.collection("confusionNotes").doc("cn_1").set({
      userId: ALICE_UID,
      title: "Prefix Sum",
      noteType: "PATTERN_MIXUP",
      confusingWith: "Sliding Window",
      description: "Negatives break sliding window monotonicity.",
      understandingLevel: "LEARNING",
      nextRevisionDate: "2026-12-30",
      revisionStage: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Roadmap progress
  await assertSucceeds(
    base.collection("roadmapProgress").doc("foundation_arrays").set({
      userId: ALICE_UID,
      topicId: "foundation_arrays",
      status: "IN_PROGRESS",
      completedProblems: ["arr_1"],
      revisionDone: false,
      notes: "Felt smooth!",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

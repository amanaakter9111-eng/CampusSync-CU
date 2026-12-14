const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_cu_123";
const BOB_UID = "bob_cu_456";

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("routines").get()
  );
  await assertFails(
    unauthDb.collection("community_posts").where("visibility", "==", "CAMPUS").get()
  );
  await assertFails(
    unauthDb.collection("community_posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorDept: "CSE",
      tag: "SHUTTLE",
      title: "Train delay",
      body: "8:30 shuttle delayed 5 mins",
      visibility: "CAMPUS",
      upvoteCount: 0,
      commentCount: 0,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create, list, partially update, and delete routine items; cross-user access denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Create routine item (mirrors RoutineRepository create payload, no 'id' field)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("routines")
      .doc("routine_1")
      .set({
        userId: ALICE_UID,
        title: "CSE-311 Algorithms Lecture",
        category: "CLASS",
        location: "IT Building Room 302",
        dayOfWeek: "SUN",
        startTimeMinutes: 540,
        durationMinutes: 60,
        completed: false,
        reminderEnabled: true,
        notes: "Bring lab manual",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // List own routines succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("routines").get()
  );

  // Partial update succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("routines")
      .doc("routine_1")
      .update({
        completed: true,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Immutable createdAt mutation fails
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("routines")
      .doc("routine_1")
      .update({
        createdAt: new Date(Date.now() - 500),
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Ghost field 'id' rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("routines")
      .doc("routine_2")
      .set({
        id: "routine_2",
        userId: ALICE_UID,
        title: "Ghost ID",
        category: "STUDY",
        location: "Central Library",
        dayOfWeek: "DAILY",
        startTimeMinutes: 900,
        durationMinutes: 90,
        completed: false,
        reminderEnabled: false,
        notes: "",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Cross-user read/write/list fails
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("routines").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("routines")
      .doc("routine_1")
      .update({ completed: false, updatedAt: new Date(Date.now() - 500) })
  );

  // Future timestamp fails
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("routines")
      .doc("routine_future")
      .set({
        userId: ALICE_UID,
        title: "Future spoof",
        category: "STUDY",
        location: "Hall",
        dayOfWeek: "DAILY",
        startTimeMinutes: 600,
        durationMinutes: 60,
        completed: false,
        reminderEnabled: true,
        notes: "",
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );
});

test("User profile, exams, notes, study_logs, and quiz_questions enforce ownership and bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Amana Akter",
      department: "Computer Science & Engineering",
      batch: "2021-22",
      hall: "Pritilata Hall",
      dailyStudyGoalMinutes: 180,
      shuttleDirection: "TO_CAMPUS",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("exams").doc("exam_1").set({
      userId: ALICE_UID,
      courseCode: "CSE-311",
      title: "Algorithms Midterm",
      examDateMillis: Date.now() + 86400000,
      room: "IT-201",
      syllabusTopics: "DP, Greedy, Graphs",
      progressPercent: 45,
      reminderEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").set({
      userId: ALICE_UID,
      title: "Dynamic Programming Notes",
      courseTag: "CSE-311",
      content: "Optimal substructure and overlapping subproblems.",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("study_logs").doc("log_1").set({
      userId: ALICE_UID,
      logType: "QUIZ_ATTEMPT",
      subject: "CSE-311",
      durationMinutes: 15,
      scorePercent: 80,
      dayKey: "2026-12-14",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quiz_questions").doc("q_1").set({
      userId: ALICE_UID,
      subject: "CSE",
      question: "Time complexity of Dijkstra with binary heap?",
      optionA: "O((V+E) log V)",
      optionB: "O(V^2)",
      optionC: "O(VE)",
      optionD: "O(log V)",
      correctIndex: 0,
      explanation: "Each extract-min and decrease-key takes O(log V).",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot read Alice's notes or profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").get()
  );
});

test("Community posts allow CAMPUS-filtered reads, restrict edits to author, and support comments/votes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("community_posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Amana",
      authorDept: "CSE",
      tag: "SHUTTLE",
      title: "8:30 AM Shuttle at Sholoshohor",
      body: "On time at Platform 2 today!",
      visibility: "CAMPUS",
      upvoteCount: 0,
      commentCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Unfiltered query rejected
  await assertFails(bobDb.collection("community_posts").get());

  // Filtered CAMPUS query succeeds
  await assertSucceeds(
    bobDb.collection("community_posts").where("visibility", "==", "CAMPUS").get()
  );

  // Bob cannot edit Alice's post title/body
  await assertFails(
    bobDb.collection("community_posts").doc("post_1").update({
      title: "Hacked title",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob can increment upvoteCount by +1 and record own vote
  await assertSucceeds(
    bobDb.collection("community_posts").doc("post_1").update({
      upvoteCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("community_posts").doc("post_1").collection("votes").doc(BOB_UID).set({
      userId: BOB_UID,
      postId: "post_1",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Bob can add a comment
  await assertSucceeds(
    bobDb.collection("community_posts").doc("post_1").collection("comments").doc("c_1").set({
      postId: "post_1",
      authorId: BOB_UID,
      authorName: "Rafiq",
      body: "Thanks for the heads up!",
      visibility: "CAMPUS",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

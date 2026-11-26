const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_speakup_1";
const BOB_UID = "bob_speakup_2";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function validUserProfile(uid) {
  const ts = pastDate();
  return {
    userId: uid,
    fullName: "Arjun Nair",
    email: "arjun@example.com",
    proficiencyLevel: "INTERMEDIATE",
    explanationLanguage: "MALAYALAM",
    learningGoal: "Job Interview Preparation",
    targetJobRole: "MERN Stack Developer",
    dailyGoalMinutes: 15,
    correctionMode: "AFTER_SENTENCE",
    onboardingCompleted: true,
    xp: 120,
    streakDays: 3,
    lastActiveDate: "2026-11-26",
    completedLessonIds: ["l1_greetings"],
    completedChallengeKeys: ["2026-11-26_ch_vocab"],
    unlockedAchievements: ["first_step"],
    speakingMinutes: 20,
    grammarChecksCount: 10,
    grammarAccurateCount: 8,
    weeklyXp: [20, 40, 0, 30, 30, 0, 0],
    dailyReminderEnabled: true,
    streakReminderEnabled: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validLeaderboardEntry(uid) {
  const ts = pastDate();
  return {
    userId: uid,
    displayName: "Arjun Nair",
    proficiencyLevel: "INTERMEDIATE",
    xp: 120,
    streakDays: 3,
    weeklyXpTotal: 120,
    publicVisible: true,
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

test("Unauthenticated users cannot read or write any SpeakUp collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("leaderboard").where("publicVisible", "==", true).get()
  );
});

test("User profile: owner create, partial updates, ghost-field & cross-user rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Valid create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID))
  );

  // Valid Action 1 (settings/profile) update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fullName: "Arjun K",
      explanationLanguage: "ENGLISH",
      updatedAt: pastDate(1000),
    })
  );

  // Valid Action 2 (progress/gamification) update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 170,
      streakDays: 4,
      updatedAt: pastDate(500),
    })
  );

  // Reject ghost field / privilege escalation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // Reject future tampered timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 200,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user PII read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      xp: 9999,
      updatedAt: pastDate(500),
    })
  );
});

test("Leaderboard split collection: filtered query succeeds; unfiltered query fails; cross-user write fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb
      .collection("leaderboard")
      .doc(ALICE_UID)
      .set(validLeaderboardEntry(ALICE_UID))
  );

  // Filtered query matching allow list rule succeeds
  await assertSucceeds(
    bobDb.collection("leaderboard").where("publicVisible", "==", true).get()
  );

  // Unfiltered list query rejected
  await assertFails(bobDb.collection("leaderboard").get());

  // Cross-user overwrite rejected
  await assertFails(
    bobDb
      .collection("leaderboard")
      .doc(ALICE_UID)
      .update({ xp: 1, updatedAt: pastDate(500) })
  );
});

test("User subcollections: vocab, conversations + messages, grammar mistakes, resumes, prep plans", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  // Vocab CRUD
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("vocab")
      .doc("word_1")
      .set({
        word: "Articulate",
        meaning: "Expressing ideas clearly and effectively",
        malayalamMeaning: "വ്യക്തമായി ആശയങ്ങൾ അവതരിപ്പിക്കുക",
        exampleSentence: "She can articulate complex technical ideas smoothly.",
        synonyms: ["eloquent", "clear"],
        antonyms: ["unclear"],
        favorite: true,
        masteryLevel: 2,
        nextReviewDate: "2026-11-28",
        createdAt: ts,
        updatedAt: ts,
      })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vocab").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("vocab").get()
  );

  // Conversation + Message Parent Gate
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("conversations")
      .doc("conv_1")
      .set({
        title: "Self-Introduction Practice",
        scenario: "Self-introduction",
        mode: "Topic-Based",
        proficiency: "INTERMEDIATE",
        correctionMode: "AFTER_SENTENCE",
        messageCount: 1,
        mistakeCount: 1,
        lastMessagePreview: "I went to college yesterday.",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("conversations")
      .doc("conv_1")
      .collection("messages")
      .doc("msg_1")
      .set({
        sender: "user",
        text: "I am go to college yesterday.",
        hasMistake: true,
        correctedSentence: "I went to college yesterday.",
        explanationEn: "Use past tense 'went' for yesterday.",
        explanationMl: "ഇന്നലെ നടന്ന കാര്യമായതിനാൽ past tense ആയ 'went' ഉപയോഗിക്കണം.",
        betterSentence: "Yesterday, I went to college.",
        mistakeCategory: "Tenses",
        createdAt: ts,
      })
  );

  // Orphaned message without existing parent conversation fails Parent Gate
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("conversations")
      .doc("nonexistent_conv")
      .collection("messages")
      .doc("msg_orphan")
      .set({
        sender: "user",
        text: "Orphan message",
        hasMistake: false,
        createdAt: ts,
      })
  );

  // Grammar mistake & Resume & Prep Plan
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("grammar_mistakes")
      .doc("gm_1")
      .set({
        originalSentence: "I am go to college yesterday.",
        correctedSentence: "I went to college yesterday.",
        explanationEn: "Use past tense 'went'.",
        explanationMl: "ഇന്നലെ നടന്ന കാര്യമായതിനാൽ went ഉപയോഗിക്കണം.",
        betterSentence: "Yesterday, I went to college.",
        category: "Tenses",
        practiced: false,
        createdAt: ts,
        updatedAt: ts,
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("grammar_mistakes")
      .doc("gm_1")
      .update({ practiced: true, updatedAt: pastDate(500) })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("resumes")
      .doc("res_1")
      .set({
        fileName: "arjun_resume.pdf",
        summary: "MERN developer with internship experience.",
        skills: ["React", "Node.js", "MongoDB"],
        projects: ["SpeakUp"],
        education: "B.Tech CS",
        experience: "6 months internship",
        tailoredQuestions: ["Explain your SpeakUp architecture."],
        createdAt: ts,
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("resumes")
      .doc("res_1")
      .delete()
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("prep_plans")
      .doc("plan_1")
      .set({
        planType: "role",
        jobRole: "MERN Stack Developer",
        companyName: "",
        experienceLevel: "Fresher",
        difficulty: "Intermediate",
        requiredSkills: ["React", "Node.js", "MongoDB"],
        skillGaps: ["Testing"],
        topics: ["React Hooks", "JWT Auth"],
        completedTopics: [],
        roadmapSummary: "Focus on core React hooks and REST APIs.",
        createdAt: ts,
        updatedAt: ts,
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("prep_plans")
      .doc("plan_1")
      .update({ completedTopics: ["React Hooks"], updatedAt: pastDate(500) })
  );
});

test("Interview report: terminal state locking once completed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("interviews")
      .doc("int_1")
      .set({
        jobRole: "MERN Stack Developer",
        experienceLevel: "Fresher",
        interviewType: "Technical Interview",
        difficulty: "Intermediate",
        targetCompany: "Acme Tech",
        status: "in_progress",
        technicalScore: 0,
        communicationScore: 0,
        grammarScore: 0,
        overallSummary: "",
        strengths: [],
        improvements: [],
        recommendedTopics: [],
        questionCount: 1,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Transition to completed succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("interviews")
      .doc("int_1")
      .update({
        status: "completed",
        technicalScore: 82,
        communicationScore: 78,
        grammarScore: 85,
        overallSummary: "Good foundation in React and Express.",
        strengths: ["Clear examples"],
        improvements: ["Explain async error handling"],
        recommendedTopics: ["Node.js Event Loop"],
        questionCount: 5,
        updatedAt: pastDate(500),
      })
  );

  // Subsequent modification after completed is rejected (terminal lock)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("interviews")
      .doc("int_1")
      .update({
        technicalScore: 100,
        updatedAt: pastDate(100),
      })
  );
});

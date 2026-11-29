import { createRequire } from "node:module";
import test, { before, after, beforeEach } from "node:test";
import fs from "node:fs";

const require = createRequire(import.meta.url);
const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const CHARLIE_UID = "charlie_789";
const ADMIN_UID = "admin_001";
const ADMIN_EMAIL = "jesselukolongo@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowDate() {
  return new Date(Date.now() - 2000);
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

// --- 1. UNAUTHENTICATED DENIALS ---
test("Unauthenticated user: cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("families").doc("FAM_TEST1").get());
  await assertFails(unauth.collection("community_themes").where("status", "==", "approved").get());
});

// --- 2. USER PROFILE & PII ISOLATION ---
test("User profile: owner can create/read, cross-user cannot read PII, ghost field rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const validProfile = {
    userId: ALICE_UID,
    displayName: "Alice",
    email: "alice@example.com",
    familyType: "couple_with_children",
    childrenCount: 2,
    childrenAges: [6, 10],
    familyId: "FAM_ALICE1",
    familyRole: "owner",
    serviceProfile: "regular_50",
    onboardingCompleted: true,
    createdAt: nowDate(),
    updatedAt: nowDate(),
  };

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  // Cross-user PII read rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Ghost field / self-privilege escalation rejected
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...validProfile,
      userId: BOB_UID,
      isAdmin: true,
    })
  );
});

// --- 3. PRIVACY: ETUDE INDIVIDUELLE MUST STAY STRICTLY PRIVATE EVEN WITHIN SAME FAMILY ---
test("Personal study & service logs: strictly private to owner even for spouse in same family", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("families").doc("FAM_COUPLE").set({
      ownerId: ALICE_UID,
      familyName: "Foyer Couple",
      familyType: "couple",
      childrenCount: 0,
      childrenAges: [],
      members: [ALICE_UID, BOB_UID],
      createdAt: nowDate(),
      updatedAt: nowDate(),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Alice writes a private personal study session
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("personal_sessions").doc("personal_0_1").set({
      userId: ALICE_UID,
      monthIndex: 0,
      week: 1,
      monthName: "Novembre 2026",
      mondayDateIso: "2026-11-02",
      mondayDateShortFr: "2 nov.",
      objective: "Pionnier",
      theme: "Ma méditation privée",
      references: "Ps 1:1-3",
      chosenArticle: "",
      notes: "Réflexion personnelle secrète",
      isCompleted: true,
      isCustomTheme: false,
      createdAt: nowDate(),
      updatedAt: nowDate(),
    })
  );

  // Alice writes a private service log
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("service_logs").doc("log_1").set({
      userId: ALICE_UID,
      dateIso: "2026-11-13",
      monthKey: "2026-11",
      yearKey: "2026",
      activityType: "Prédication",
      minutes: 120,
      note: "Bonnes discussions",
      createdAt: nowDate(),
      updatedAt: nowDate(),
    })
  );

  // Spouse Bob in same family CANNOT read or list Alice's personal_sessions or service_logs
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("personal_sessions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("personal_sessions").doc("personal_0_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("service_logs").get());
});

// --- 4. FAMILY WORSHIP SHARED EXCLUSIVELY WITH FAMILY MEMBERS ---
test("Family worship: spouse joins household and shares family_sessions while outsider is denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("families").doc("FAM_SHARED1").set({
      ownerId: ALICE_UID,
      familyName: "Famille Dupont",
      familyType: "couple_with_children",
      childrenCount: 1,
      childrenAges: [8],
      members: [ALICE_UID],
      createdAt: nowDate(),
      updatedAt: nowDate(),
    })
  );

  // Bob joins with family code
  await assertSucceeds(
    bobDb.collection("families").doc("FAM_SHARED1").update({
      members: [ALICE_UID, BOB_UID],
      updatedAt: nowDate(),
    })
  );

  // Alice creates a shared family_session
  await assertSucceeds(
    aliceDb.collection("families").doc("FAM_SHARED1").collection("family_sessions").doc("family_0_1").set({
      familyId: "FAM_SHARED1",
      memberUids: [ALICE_UID, BOB_UID],
      monthIndex: 0,
      week: 1,
      monthName: "Novembre 2026",
      mondayDateIso: "2026-11-02",
      mondayDateShortFr: "2 nov.",
      objective: "Famille",
      theme: "La prière en famille",
      references: "Ps 25:14",
      chosenArticle: "",
      notes: "Notes communes",
      isCompleted: false,
      isCustomTheme: false,
      updatedBy: ALICE_UID,
      createdAt: nowDate(),
      updatedAt: nowDate(),
    })
  );

  // Spouse Bob CAN read & list family_sessions with array-contains filter
  await assertSucceeds(
    bobDb.collection("families").doc("FAM_SHARED1").collection("family_sessions")
      .where("memberUids", "array-contains", BOB_UID)
      .get()
  );

  // Outsider Charlie CANNOT read family or family_sessions
  await assertFails(charlieDb.collection("families").doc("FAM_SHARED1").get());
  await assertFails(
    charlieDb.collection("families").doc("FAM_SHARED1").collection("family_sessions")
      .where("memberUids", "array-contains", BOB_UID)
      .get()
  );
});

// --- 5. COMMUNITY THEMES & ADMIN-ONLY MODERATION ---
test("Community themes: users can propose pending themes, only verified Admin can approve", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const spoofAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false, // Unverified email must FAIL
  }).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const pendingTheme = {
    authorId: ALICE_UID,
    authorName: "Alice",
    title: "Cultiver la joie dans les épreuves",
    references: "Jacq 1:2-4",
    material: "Étude des versets clés et discussion pratique en famille.",
    category: "Qualité chrétienne",
    targetAudience: "all",
    status: "pending",
    reviewedBy: "",
    createdAt: nowDate(),
    updatedAt: nowDate(),
  };

  // Author CANNOT create pre-approved theme
  await assertFails(
    aliceDb.collection("community_themes").doc("theme_bad").set({
      ...pendingTheme,
      status: "approved",
    })
  );

  // Author creates pending theme
  await assertSucceeds(aliceDb.collection("community_themes").doc("theme_1").set(pendingTheme));

  // Unapproved pending theme is NOT visible to Bob
  await assertFails(bobDb.collection("community_themes").doc("theme_1").get());

  // Author CANNOT approve her own theme
  await assertFails(
    aliceDb.collection("community_themes").doc("theme_1").update({
      status: "approved",
      reviewedBy: ALICE_UID,
      updatedAt: nowDate(),
    })
  );

  // Unverified email spoof CANNOT approve theme
  await assertFails(
    spoofAdminDb.collection("community_themes").doc("theme_1").update({
      status: "approved",
      reviewedBy: "spoof_uid",
      updatedAt: nowDate(),
    })
  );

  // Verified Admin CAN approve theme
  await assertSucceeds(
    realAdminDb.collection("community_themes").doc("theme_1").update({
      status: "approved",
      reviewedBy: ADMIN_UID,
      updatedAt: nowDate(),
    })
  );

  // Once approved, Bob CAN list & read approved community themes
  await assertSucceeds(
    bobDb.collection("community_themes").where("status", "==", "approved").get()
  );
  await assertSucceeds(bobDb.collection("community_themes").doc("theme_1").get());

  // Age-bracket audience community theme is accepted on create
  await assertSucceeds(
    aliceDb.collection("community_themes").doc("theme_kids").set({
      ...pendingTheme,
      title: "Activités bibliques pour tout-petits",
      targetAudience: "kids_under_6",
    })
  );
});

// --- 6. MONTHLY SERVICE REPORT (BIBLE STUDIES COUNT) ---
test("Service monthly reports: owner can create and update bibleStudiesCount, cross-user and invalid bounds denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const reportRef = aliceDb.collection("users").doc(ALICE_UID).collection("service_monthly_reports").doc("2026-11");

  const createdAt = nowDate();
  await assertSucceeds(
    reportRef.set({
      userId: ALICE_UID,
      monthKey: "2026-11",
      bibleStudiesCount: 3,
      createdAt,
      updatedAt: createdAt,
    })
  );

  // Update bibleStudiesCount while preserving createdAt
  await assertSucceeds(
    reportRef.update({
      bibleStudiesCount: 4,
      updatedAt: nowDate(),
    })
  );

  // Spouse/other user CANNOT read or write Alice's monthly report
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("service_monthly_reports").doc("2026-11").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("service_monthly_reports").doc("2026-11").update({
      bibleStudiesCount: 9,
      updatedAt: nowDate(),
    })
  );

  // Invalid negative or oversized bibleStudiesCount rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("service_monthly_reports").doc("2026-12").set({
      userId: ALICE_UID,
      monthKey: "2026-12",
      bibleStudiesCount: -1,
      createdAt,
      updatedAt: createdAt,
    })
  );
});

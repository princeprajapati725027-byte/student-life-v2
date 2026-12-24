const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const STUDENT_UID = "student_alice";
const OTHER_UID = "student_bob";
const COMPANY_UID = "company_acme";
const ADVERTISER_UID = "adv_brand";
const ADMIN_EMAIL = "princeprajapati725027@gmail.com";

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

const past = () => new Date(Date.now() - 5000);
const adminCtx = () =>
  testEnv.authenticatedContext("admin_uid", { email: ADMIN_EMAIL, email_verified: true }).firestore();

test("Unauthenticated users cannot read or write profiles or orders", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(STUDENT_UID).get());
  await assertFails(unauth.collection("timetable_orders").get());
  await assertFails(unauth.collection("work_projects").get());
});

test("User profile isolation and RBAC protection", async () => {
  const aliceDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const bobDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const ts = past();

  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_UID).set({
      userId: STUDENT_UID,
      fullName: "Alice Sharma",
      role: "STUDENT",
      classLevel: 10,
      board: "CBSE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cannot self-assign ADMIN role
  await assertFails(
    bobDb.collection("users").doc(OTHER_UID).set({
      userId: OTHER_UID,
      fullName: "Bob",
      role: "ADMIN",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cannot read another user's profile
  await assertFails(bobDb.collection("users").doc(STUDENT_UID).get());

  // Spoofed unverified admin email rejected
  const spoofDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  await assertFails(spoofDb.collection("users").get());

  // Verified admin email allowed
  await assertSucceeds(adminCtx().collection("users").get());
});

test("Anti-duplicate UTR registry prevents reuse", async () => {
  const aliceDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const bobDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const utr = "123456789012";

  await assertSucceeds(
    aliceDb.collection("used_utrs").doc(utr).set({
      utr,
      userId: STUDENT_UID,
      purpose: "TIMETABLE_ORDER",
      amountInr: 199,
      createdAt: past(),
    })
  );

  await assertFails(
    bobDb.collection("used_utrs").doc(utr).set({
      utr,
      userId: OTHER_UID,
      purpose: "AD_PAYMENT",
      amountInr: 499,
      createdAt: past(),
    })
  );
});

test("Advertiser call approval cannot be self-unlocked by advertiser", async () => {
  const advDb = testEnv.authenticatedContext(ADVERTISER_UID).firestore();
  const ts = past();

  await assertFails(
    advDb.collection("ad_threads").doc(ADVERTISER_UID).set({
      advertiserId: ADVERTISER_UID,
      advertiserName: "EduBrand",
      callApproved: true,
      lastMessage: "Hi",
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    advDb.collection("ad_threads").doc(ADVERTISER_UID).set({
      advertiserId: ADVERTISER_UID,
      advertiserName: "EduBrand",
      callApproved: false,
      lastMessage: "Hello Admin",
      updatedAt: ts,
    })
  );

  // Advertiser cannot flip callApproved
  await assertFails(
    advDb.collection("ad_threads").doc(ADVERTISER_UID).update({
      callApproved: true,
      updatedAt: past(),
    })
  );

  // Admin can unlock call
  await assertSucceeds(
    adminCtx().collection("ad_threads").doc(ADVERTISER_UID).update({
      callApproved: true,
      updatedAt: past(),
    })
  );
});

test("Company projects and student applications enforce proper scoping", async () => {
  const compDb = testEnv.authenticatedContext(COMPANY_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const bobDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const ts = past();

  await assertSucceeds(
    compDb.collection("work_projects").doc("proj_1").set({
      companyId: COMPANY_UID,
      companyName: "NoteCraft Labs",
      companyVerified: false,
      title: "Create Class 10 Notes",
      category: "Notes Creation",
      description: "Summarize chapters 1-5",
      requiredSkills: ["Writing", "Notes Creation"],
      budgetInr: 800,
      deadline: "15 Jan 2027",
      status: "OPEN",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("work_applications").doc("app_1").set({
      projectId: "proj_1",
      projectTitle: "Create Class 10 Notes",
      companyId: COMPANY_UID,
      studentId: STUDENT_UID,
      studentName: "Alice",
      studentSkills: ["Notes Creation"],
      pitch: "I scored 98% in Class 10 boards.",
      budgetInr: 800,
      status: "APPLIED",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Unrelated student cannot read Alice's application
  await assertFails(bobDb.collection("work_applications").doc("app_1").get());

  // Company can shortlist Alice
  await assertSucceeds(
    compDb.collection("work_applications").doc("app_1").update({
      status: "SHORTLISTED",
      updatedAt: past(),
    })
  );

  // Filtered query succeeds for owner student
  await assertSucceeds(
    aliceDb.collection("work_applications").where("studentId", "==", STUDENT_UID).get()
  );
  // Unfiltered query fails
  await assertFails(aliceDb.collection("work_applications").get());
});

test("Transactions require PENDING on create and only Admin can approve/refund", async () => {
  const aliceDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const ts = past();

  await assertFails(
    aliceDb.collection("transactions").doc("tx_bad").set({
      userId: STUDENT_UID,
      txType: "WITHDRAWAL",
      amountInr: 500,
      status: "SUCCESSFUL",
      description: "Hack",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("transactions").doc("tx_1").set({
      userId: STUDENT_UID,
      userName: "Alice",
      userRole: "STUDENT",
      txType: "WITHDRAWAL",
      amountInr: 500,
      commissionInr: 0,
      netAmountInr: 500,
      status: "PENDING",
      payoutDetails: "alice@upi",
      guardianConfirmed: true,
      description: "Withdrawal request",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    aliceDb.collection("transactions").doc("tx_1").update({ status: "SUCCESSFUL", updatedAt: past() })
  );

  await assertSucceeds(
    adminCtx().collection("transactions").doc("tx_1").update({ status: "SUCCESSFUL", updatedAt: past() })
  );
});

test("Phase 4 personal utilities are strictly isolated to owner or Admin", async () => {
  const aliceDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const bobDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const ts = past();

  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_UID).collection("career_progress").doc("nda").set({
      trackId: "nda",
      completedSteps: ["Complete NCERT Maths Algebra & Calculus"],
      notes: "Focus on calculus",
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(STUDENT_UID).collection("career_progress").doc("nda").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_UID).collection("attendance").doc("phy").set({
      subjectName: "Physics",
      presentCount: 9,
      absentCount: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(STUDENT_UID).collection("attendance").doc("phy").update({
      presentCount: 0,
      updatedAt: past(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_UID).collection("budget_entries").doc("b1").set({
      title: "Allowance",
      category: "Pocket Money",
      entryType: "INCOME",
      amountInr: 1000,
      dateLabel: "24 Dec 2026",
      createdAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(STUDENT_UID).collection("budget_entries").doc("b1").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_UID).collection("certificates").doc("c1").set({
      title: "Science Olympiad Gold",
      issuer: "SOF",
      dateLabel: "20 Dec 2026",
      imageData: "",
      createdAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(STUDENT_UID).collection("certificates").doc("c1").get()
  );
});

test("Scholarships and notifications are readable by signed-in users but writable only by Admin", async () => {
  const aliceDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const ts = past();

  await assertFails(
    aliceDb.collection("scholarships_events").doc("sch_1").set({
      title: "Fake Scholarship",
      entryType: "SCHOLARSHIP",
      eligibility: "All",
      deadline: "Soon",
      amountOrPrize: "₹5000",
      applyUrl: "https://example.com",
      description: "Nope",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    adminCtx().collection("scholarships_events").doc("sch_1").set({
      title: "Official Merit Scholarship",
      entryType: "SCHOLARSHIP",
      eligibility: "Class 10–12",
      deadline: "30 Jan 2027",
      amountOrPrize: "₹15,000",
      applyUrl: "https://scholarships.gov.in",
      description: "Merit based.",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("scholarships_events").get());

  await assertFails(
    aliceDb.collection("notifications").doc("n1").set({
      title: "Spam",
      message: "Unauthorized",
      createdAt: ts,
    })
  );
  await assertSucceeds(
    adminCtx().collection("notifications").doc("n1").set({
      title: "Welcome to Phase 4",
      message: "Explore Career & Skills Hub!",
      createdAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("notifications").get());
});

test("Support tickets enforce OPEN on create and owner/admin scoping", async () => {
  const aliceDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const bobDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const ts = past();

  await assertFails(
    aliceDb.collection("support_tickets").doc("t_bad").set({
      userId: STUDENT_UID,
      userName: "Alice",
      userRole: "STUDENT",
      issueType: "Technical Issue",
      description: "Cannot upload",
      status: "RESOLVED",
      adminReply: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("t1").set({
      userId: STUDENT_UID,
      userName: "Alice",
      userRole: "STUDENT",
      issueType: "Payment / UTR",
      description: "Need UTR status check",
      status: "OPEN",
      adminReply: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(bobDb.collection("support_tickets").doc("t1").get());
  await assertFails(aliceDb.collection("support_tickets").get());
  await assertSucceeds(aliceDb.collection("support_tickets").where("userId", "==", STUDENT_UID).get());

  await assertFails(
    aliceDb.collection("support_tickets").doc("t1").update({ status: "RESOLVED", updatedAt: past() })
  );
  await assertSucceeds(
    adminCtx().collection("support_tickets").doc("t1").update({
      status: "RESOLVED",
      adminReply: "Verified and updated!",
      updatedAt: past(),
    })
  );
});


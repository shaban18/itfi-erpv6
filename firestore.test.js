const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_shaban";
const OWNER_EMAIL = "shaban635227@gmail.com";
const STAFF_UID = "staff_emp_1";
const STAFF_EMAIL = "trainer@itfiinstitute.com";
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users are denied everywhere", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("students").get());
  await assertFails(unauth.collection("payments").get());
  await assertFails(unauth.collection("settings").doc("institute_profile").get());
  await assertFails(unauth.collection("users").doc("x").get());
});

test("Non-owner cannot self-promote to OWNER or ADMIN", async () => {
  const empDb = testEnv.authenticatedContext(STAFF_UID, {
    email: STAFF_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(empDb.collection("users").doc(STAFF_UID).set({
    uid: STAFF_UID,
    email: STAFF_EMAIL,
    displayName: "Rogue Trainer",
    role: "OWNER",
    accountStatus: "ACTIVE",
    permissions: ["ALL"],
    createdAt: now,
    updatedAt: now,
  }));

  await assertSucceeds(empDb.collection("users").doc(STAFF_UID).set({
    uid: STAFF_UID,
    email: STAFF_EMAIL,
    displayName: "Pending Trainer",
    role: "PENDING",
    accountStatus: "PENDING_APPROVAL",
    permissions: [],
    createdAt: now,
    updatedAt: now,
  }));

  // Cannot mutate own role afterward
  await assertFails(empDb.collection("users").doc(STAFF_UID).update({
    role: "ADMIN",
    accountStatus: "ACTIVE",
    updatedAt: new Date(Date.now() - 500),
  }));

  // Can update own displayName
  await assertSucceeds(empDb.collection("users").doc(STAFF_UID).update({
    displayName: "Tariq Mahmood",
    updatedAt: new Date(Date.now() - 500),
  }));
});

test("Bootstrapped verified owner can create profile, settings, and courses; spoofed unverified email denied", async () => {
  const spoofedDb = testEnv.authenticatedContext("spoof_uid", {
    email: OWNER_EMAIL,
    email_verified: false,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(spoofedDb.collection("settings").doc("institute_profile").set({
    instituteName: "ITFI Institute of Computer & Languages",
    address: "Aziz Plaza, 2nd Floor, Main GT Road, Kharian, Pakistan",
    phone: "0311-7600904",
    email: "info@itfiinstitute.com",
    currencyCode: "PKR",
    timezone: "Asia/Karachi",
    updatedAt: now,
  }));

  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(ownerDb.collection("users").doc(OWNER_UID).set({
    uid: OWNER_UID,
    email: OWNER_EMAIL,
    displayName: "Muhammad Shaban",
    role: "OWNER",
    accountStatus: "ACTIVE",
    permissions: ["ALL"],
    createdAt: now,
    updatedAt: now,
  }));

  await assertSucceeds(ownerDb.collection("settings").doc("institute_profile").set({
    instituteName: "ITFI Institute of Computer & Languages",
    address: "Aziz Plaza, 2nd Floor, Main GT Road, Kharian, Pakistan",
    phone: "0311-7600904",
    email: "info@itfiinstitute.com",
    currencyCode: "PKR",
    timezone: "Asia/Karachi",
    updatedAt: now,
  }));

  await assertSucceeds(ownerDb.collection("courses").doc("crs_ms_office").set({
    code: "MSO-01",
    name: "MS Office Management",
    category: "Computer Skills",
    status: "ACTIVE",
    feeOneMonthPaisa: 2000000,
    feeTwoMonthsPaisa: 3000000,
    feeThreeMonthsPaisa: 4000000,
    createdByUid: OWNER_UID,
    createdAt: now,
    updatedAt: now,
  }));
});

test("Financial ledger immutability and audit log append-only rules hold", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(ownerDb.collection("payments").doc("pay_001").set({
    receiptNumber: "ITFI-RCP-2026-000001",
    enrollmentId: "enr_1",
    studentId: "stu_1",
    amountPaisa: 1500000,
    method: "CASH",
    verificationStatus: "VERIFIED",
    recordedByUid: OWNER_UID,
    createdAt: now,
    updatedAt: now,
  }));

  // Cannot tamper with payment amount or delete
  await assertFails(ownerDb.collection("payments").doc("pay_001").update({
    amountPaisa: 500000,
    updatedAt: new Date(Date.now() - 500),
  }));
  await assertFails(ownerDb.collection("payments").doc("pay_001").delete());

  // Audit logs append-only
  await assertSucceeds(ownerDb.collection("audit_logs").doc("log_001").set({
    actorUid: OWNER_UID,
    actorEmail: OWNER_EMAIL,
    action: "BOOTSTRAP_OWNER",
    module: "AUTH",
    recordId: OWNER_UID,
    createdAt: now,
  }));
  await assertFails(ownerDb.collection("audit_logs").doc("log_001").update({ action: "TAMPERED" }));
  await assertFails(ownerDb.collection("audit_logs").doc("log_001").delete());
});

test("Future timestamp tampering and @DocumentId id key are rejected", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const future = new Date(Date.now() + 60000);

  await assertFails(ownerDb.collection("users").doc(OWNER_UID).set({
    uid: OWNER_UID,
    email: OWNER_EMAIL,
    displayName: "Future User",
    role: "OWNER",
    accountStatus: "ACTIVE",
    permissions: ["ALL"],
    createdAt: future,
    updatedAt: future,
  }));

  await assertFails(ownerDb.collection("users").doc(OWNER_UID).set({
    id: OWNER_UID,
    uid: OWNER_UID,
    email: OWNER_EMAIL,
    displayName: "Extra Id Key",
    role: "OWNER",
    accountStatus: "ACTIVE",
    permissions: ["ALL"],
    createdAt: new Date(Date.now() - 2000),
    updatedAt: new Date(Date.now() - 2000),
  }));
});

test("Double-entry journal_entries require exact balance and are immutable", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  // Unbalanced entry rejected
  await assertFails(ownerDb.collection("journal_entries").doc("je_bad").set({
    entryNumber: "JE-20261223-BAD",
    entryDate: "2026-12-23",
    referenceType: "MANUAL",
    referenceId: "m1",
    description: "Unbalanced",
    totalDebitPaisa: 50000,
    totalCreditPaisa: 40000,
    status: "POSTED",
    createdByUid: OWNER_UID,
    createdAt: now,
  }));

  // Balanced posted entry allowed
  await assertSucceeds(ownerDb.collection("journal_entries").doc("je_ok").set({
    entryNumber: "JE-20261223-OK",
    entryDate: "2026-12-23",
    referenceType: "INVOICE",
    referenceId: "inv_1",
    description: "Tuition invoice accrual",
    totalDebitPaisa: 1000000,
    totalCreditPaisa: 1000000,
    status: "POSTED",
    createdByUid: OWNER_UID,
    createdAt: now,
  }));

  // Journal lines allowed on create, immutable on update/delete
  await assertSucceeds(ownerDb.collection("journal_entries").doc("je_ok").collection("lines").doc("l1").set({
    accountCode: "1100",
    accountName: "Student Fee Receivable",
    debitPaisa: 1000000,
    creditPaisa: 0,
    memo: "ITFI-INV-2026-001",
  }));
  await assertFails(ownerDb.collection("journal_entries").doc("je_ok").update({ description: "Tampered" }));
  await assertFails(ownerDb.collection("journal_entries").doc("je_ok").delete());
  await assertFails(ownerDb.collection("journal_entries").doc("je_ok").collection("lines").doc("l1").delete());
});

test("Invoices lock invoiceNumber/totalPaisa, refunds and sync_operations are immutable", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const pendingDb = testEnv.authenticatedContext(STAFF_UID, {
    email: STAFF_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(ownerDb.collection("invoices").doc("inv_01").set({
    invoiceNumber: "ITFI-INV-2026-0001",
    studentId: "stu_1",
    totalPaisa: 1000000,
    paidPaisa: 0,
    status: "UNPAID",
  }));
  await assertFails(ownerDb.collection("invoices").doc("inv_01").update({
    invoiceNumber: "ITFI-INV-2026-0001",
    totalPaisa: 500000,
    paidPaisa: 0,
    status: "UNPAID",
  }));
  await assertSucceeds(ownerDb.collection("invoices").doc("inv_01").update({
    invoiceNumber: "ITFI-INV-2026-0001",
    totalPaisa: 1000000,
    paidPaisa: 400000,
    status: "PARTIAL",
  }));
  await assertFails(ownerDb.collection("invoices").doc("inv_01").delete());

  await assertSucceeds(ownerDb.collection("refunds").doc("ref_01").set({
    paymentId: "pay_01",
    amountPaisa: 100000,
    reason: "Overpayment",
    status: "POSTED",
  }));
  await assertFails(ownerDb.collection("refunds").doc("ref_01").update({ amountPaisa: 200000 }));
  await assertFails(ownerDb.collection("refunds").doc("ref_01").delete());

  await assertSucceeds(ownerDb.collection("academic_sessions").doc("ses_2026").set({
    code: "2026-W",
    name: "Winter 2026",
    isCurrent: true,
  }));
  await assertFails(pendingDb.collection("academic_sessions").doc("ses_2026").get());

  await assertSucceeds(ownerDb.collection("inventory_assets").doc("ast_01").set({
    assetTag: "PC-01",
    name: "Lab Computer",
    quantity: 10,
  }));
  await assertFails(ownerDb.collection("inventory_assets").doc("ast_01").delete());

  await assertSucceeds(ownerDb.collection("sync_operations").doc("op_123").set({
    actorUid: OWNER_UID,
    entityType: "invoices",
    entityId: "inv_01",
    operation: "CREATE",
  }));
  await assertFails(ownerDb.collection("sync_operations").doc("op_123").update({ operation: "MUTATED" }));
  await assertFails(ownerDb.collection("sync_operations").doc("op_123").delete());
  await assertFails(pendingDb.collection("sync_operations").doc("op_123").get());
});


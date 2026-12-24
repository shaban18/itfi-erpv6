import { FieldValue } from "firebase-admin/firestore";
import { onCall, HttpsError } from "firebase-functions/v2/https";
import {
  assertRole,
  getErpDb,
  requireNonEmptyString,
  requireNonNegativeIntPaisa,
  requirePositiveIntPaisa,
  writeServerAuditLog,
} from "./validation";

interface JournalLineInput {
  accountCode: string;
  accountName: string;
  debitPaisa: number;
  creditPaisa: number;
  memo?: string;
}

function assertBalancedLines(lines: JournalLineInput[]): { totalDebit: number; totalCredit: number } {
  if (!Array.isArray(lines) || lines.length < 2) {
    throw new HttpsError("invalid-argument", "Journal entry requires at least 2 balanced lines.");
  }
  let totalDebit = 0;
  let totalCredit = 0;
  for (const line of lines) {
    const dr = requireNonNegativeIntPaisa(line.debitPaisa, "debitPaisa");
    const cr = requireNonNegativeIntPaisa(line.creditPaisa, "creditPaisa");
    if ((dr > 0 && cr > 0) || (dr === 0 && cr === 0)) {
      throw new HttpsError("invalid-argument", "Each journal line must have either debit or credit > 0.");
    }
    totalDebit += dr;
    totalCredit += cr;
  }
  if (totalDebit !== totalCredit || totalDebit <= 0) {
    throw new HttpsError(
      "failed-precondition",
      `Unbalanced double-entry journal: debits=${totalDebit} paisa != credits=${totalCredit} paisa.`,
    );
  }
  return { totalDebit, totalCredit };
}

/**
 * Trusted server-side payment recording with strict idempotency key (duplicate prevention)
 * and automatic balanced double-entry journal posting (Dr Cash/Bank, Cr Fee Income).
 */
export const recordVerifiedPayment = onCall({ region: "asia-southeast1" }, async (request) => {
  const actor = await assertRole(request, ["SUPER_ADMIN", "OWNER", "ADMIN", "ACCOUNTANT", "RECEPTIONIST"]);
  const body = (request.data ?? {}) as Record<string, unknown>;

  const idempotencyKey = requireNonEmptyString(body.idempotencyKey, "idempotencyKey", 128);
  const studentId = requireNonEmptyString(body.studentId, "studentId", 128);
  const studentName = requireNonEmptyString(body.studentName, "studentName", 120);
  const amountPaisa = requirePositiveIntPaisa(body.amountPaisa, "amountPaisa");
  const method = requireNonEmptyString(body.method ?? "CASH", "method", 40).toUpperCase();
  const reference = typeof body.reference === "string" ? body.reference.trim().slice(0, 100) : "";

  const db = getErpDb();
  const opRef = db.collection("sync_operations").doc(`pay_${idempotencyKey}`);
  const studentRef = db.collection("students").doc(studentId);
  const paymentRef = db.collection("payments").doc(`pay_${idempotencyKey}`);
  const journalRef = db.collection("journal_entries").doc(`je_pay_${idempotencyKey}`);

  const result = await db.runTransaction(async (tx) => {
    const existingOp = await tx.get(opRef);
    if (existingOp.exists) {
      return { duplicate: true, paymentId: paymentRef.id, receiptNumber: existingOp.data()?.receiptNumber ?? "" };
    }

    const stuSnap = await tx.get(studentRef);
    if (!stuSnap.exists) {
      throw new HttpsError("not-found", "Referenced student record does not exist.");
    }

    const stuData = stuSnap.data() ?? {};
    const currentPaid = Number(stuData.feePaidPaisa ?? 0);
    const receiptNumber = `ITFI-RCP-${new Date().getFullYear()}-${idempotencyKey.slice(0, 8).toUpperCase()}`;
    const cashAccountCode = method === "CASH" ? "1010" : "1020";
    const cashAccountName = method === "CASH" ? "Cash in Hand" : "Bank / Digital Wallet";
    const isoDate = new Date().toISOString().slice(0, 10);

    tx.set(paymentRef, {
      receiptNumber,
      enrollmentId: "",
      studentId,
      studentName,
      amountPaisa,
      method,
      reference,
      verificationStatus: actor.role === "RECEPTIONIST" ? "PENDING_VERIFICATION" : "VERIFIED",
      recordedByUid: actor.uid,
      verifiedByUid: actor.role === "RECEPTIONIST" ? "" : actor.uid,
      reversalReason: "",
      idempotencyKey,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });

    tx.update(studentRef, {
      feePaidPaisa: currentPaid + amountPaisa,
      updatedAt: FieldValue.serverTimestamp(),
    });

    tx.set(journalRef, {
      entryNumber: `JE-${receiptNumber}`,
      entryDate: isoDate,
      referenceType: "PAYMENT",
      referenceId: paymentRef.id,
      description: `Student fee payment from ${studentName} (${receiptNumber})`,
      totalDebitPaisa: amountPaisa,
      totalCreditPaisa: amountPaisa,
      status: "POSTED",
      createdByUid: actor.uid,
      createdAt: FieldValue.serverTimestamp(),
    });

    tx.set(journalRef.collection("lines").doc("line_1"), {
      accountCode: cashAccountCode,
      accountName: cashAccountName,
      debitPaisa: amountPaisa,
      creditPaisa: 0,
      memo: `Receipt ${receiptNumber}`,
    });
    tx.set(journalRef.collection("lines").doc("line_2"), {
      accountCode: "4010",
      accountName: "Tuition Fee Income",
      debitPaisa: 0,
      creditPaisa: amountPaisa,
      memo: `Student ${studentName}`,
    });

    tx.set(opRef, {
      operationId: idempotencyKey,
      type: "RECORD_PAYMENT",
      paymentId: paymentRef.id,
      receiptNumber,
      actorUid: actor.uid,
      createdAt: FieldValue.serverTimestamp(),
    });

    return { duplicate: false, paymentId: paymentRef.id, receiptNumber };
  });

  if (!result.duplicate) {
    await writeServerAuditLog(
      actor,
      "SERVER_RECORD_PAYMENT",
      "FINANCE",
      result.paymentId,
      `Receipt ${result.receiptNumber} for ${amountPaisa} paisa`,
    );
  }
  return result;
});

/**
 * Reverses a posted payment without deleting historical records.
 * Creates an offsetting refund record and reversing double-entry journal entry.
 */
export const reversePaymentWithOffset = onCall({ region: "asia-southeast1" }, async (request) => {
  const actor = await assertRole(request, ["SUPER_ADMIN", "OWNER", "ADMIN", "ACCOUNTANT"]);
  const body = (request.data ?? {}) as Record<string, unknown>;

  const paymentId = requireNonEmptyString(body.paymentId, "paymentId", 128);
  const reason = requireNonEmptyString(body.reason, "reason", 250);

  const db = getErpDb();
  const paymentRef = db.collection("payments").doc(paymentId);
  const revJournalRef = db.collection("journal_entries").doc(`je_rev_${paymentId}`);
  const refundRef = db.collection("refunds").doc(`ref_${paymentId}`);

  await db.runTransaction(async (tx) => {
    const paySnap = await tx.get(paymentRef);
    if (!paySnap.exists) {
      throw new HttpsError("not-found", "Payment record not found.");
    }
    const pay = paySnap.data() ?? {};
    if (pay.verificationStatus === "REVERSED") {
      throw new HttpsError("failed-precondition", "Payment has already been reversed.");
    }
    const amountPaisa = requirePositiveIntPaisa(Number(pay.amountPaisa), "amountPaisa");
    const studentId = String(pay.studentId ?? "");
    const studentName = String(pay.studentName ?? "");
    const method = String(pay.method ?? "CASH");
    const cashAccountCode = method === "CASH" ? "1010" : "1020";
    const cashAccountName = method === "CASH" ? "Cash in Hand" : "Bank / Digital Wallet";

    tx.update(paymentRef, {
      verificationStatus: "REVERSED",
      reversalReason: reason,
      verifiedByUid: actor.uid,
      updatedAt: FieldValue.serverTimestamp(),
    });

    if (studentId) {
      const stuRef = db.collection("students").doc(studentId);
      const stuSnap = await tx.get(stuRef);
      if (stuSnap.exists) {
        const currentPaid = Number(stuSnap.data()?.feePaidPaisa ?? 0);
        tx.update(stuRef, {
          feePaidPaisa: Math.max(0, currentPaid - amountPaisa),
          updatedAt: FieldValue.serverTimestamp(),
        });
      }
    }

    tx.set(refundRef, {
      paymentId,
      studentId,
      studentName,
      amountPaisa,
      reason,
      status: "POSTED",
      createdByUid: actor.uid,
      createdAt: FieldValue.serverTimestamp(),
    });

    tx.set(revJournalRef, {
      entryNumber: `JE-REV-${paymentId.slice(0, 10).toUpperCase()}`,
      entryDate: new Date().toISOString().slice(0, 10),
      referenceType: "REVERSAL",
      referenceId: paymentId,
      description: `Reversal of payment ${pay.receiptNumber ?? paymentId}: ${reason}`,
      totalDebitPaisa: amountPaisa,
      totalCreditPaisa: amountPaisa,
      status: "POSTED",
      createdByUid: actor.uid,
      createdAt: FieldValue.serverTimestamp(),
    });

    tx.set(revJournalRef.collection("lines").doc("line_1"), {
      accountCode: "4010",
      accountName: "Tuition Fee Income",
      debitPaisa: amountPaisa,
      creditPaisa: 0,
      memo: `Reversal: ${reason}`,
    });
    tx.set(revJournalRef.collection("lines").doc("line_2"), {
      accountCode: cashAccountCode,
      accountName: cashAccountName,
      debitPaisa: 0,
      creditPaisa: amountPaisa,
      memo: `Refund/Reversal ${pay.receiptNumber ?? paymentId}`,
    });
  });

  await writeServerAuditLog(actor, "SERVER_REVERSE_PAYMENT", "FINANCE", paymentId, reason);
  return { ok: true, paymentId };
});

/**
 * Posts a validated, strictly balanced double-entry journal entry (integer paisa).
 */
export const postBalancedJournalEntry = onCall({ region: "asia-southeast1" }, async (request) => {
  const actor = await assertRole(request, ["SUPER_ADMIN", "OWNER", "ADMIN", "ACCOUNTANT"]);
  const body = (request.data ?? {}) as Record<string, unknown>;

  const description = requireNonEmptyString(body.description, "description", 240);
  const entryDate = requireNonEmptyString(body.entryDate, "entryDate", 20);
  const referenceType = requireNonEmptyString(body.referenceType ?? "MANUAL", "referenceType", 40);
  const referenceId = typeof body.referenceId === "string" ? body.referenceId.slice(0, 128) : "";
  const lines = (body.lines ?? []) as JournalLineInput[];

  const { totalDebit, totalCredit } = assertBalancedLines(lines);

  const db = getErpDb();
  const journalRef = db.collection("journal_entries").doc();
  const batch = db.batch();
  const entryNumber = `JE-${entryDate.replace(/-/g, "")}-${journalRef.id.slice(0, 6).toUpperCase()}`;

  batch.set(journalRef, {
    entryNumber,
    entryDate,
    referenceType,
    referenceId,
    description,
    totalDebitPaisa: totalDebit,
    totalCreditPaisa: totalCredit,
    status: "POSTED",
    createdByUid: actor.uid,
    createdAt: FieldValue.serverTimestamp(),
  });

  lines.forEach((line, idx) => {
    batch.set(journalRef.collection("lines").doc(`line_${idx + 1}`), {
      accountCode: requireNonEmptyString(line.accountCode, "accountCode", 20),
      accountName: requireNonEmptyString(line.accountName, "accountName", 120),
      debitPaisa: line.debitPaisa,
      creditPaisa: line.creditPaisa,
      memo: typeof line.memo === "string" ? line.memo.slice(0, 200) : "",
    });
  });

  await batch.commit();
  await writeServerAuditLog(actor, "POST_JOURNAL_ENTRY", "ACCOUNTING", journalRef.id, `${entryNumber}: ${totalDebit} paisa`);
  return { ok: true, journalEntryId: journalRef.id, entryNumber };
});

"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.postBalancedJournalEntry = exports.reversePaymentWithOffset = exports.recordVerifiedPayment = void 0;
const firestore_1 = require("firebase-admin/firestore");
const https_1 = require("firebase-functions/v2/https");
const validation_1 = require("./validation");
function assertBalancedLines(lines) {
    if (!Array.isArray(lines) || lines.length < 2) {
        throw new https_1.HttpsError("invalid-argument", "Journal entry requires at least 2 balanced lines.");
    }
    let totalDebit = 0;
    let totalCredit = 0;
    for (const line of lines) {
        const dr = (0, validation_1.requireNonNegativeIntPaisa)(line.debitPaisa, "debitPaisa");
        const cr = (0, validation_1.requireNonNegativeIntPaisa)(line.creditPaisa, "creditPaisa");
        if ((dr > 0 && cr > 0) || (dr === 0 && cr === 0)) {
            throw new https_1.HttpsError("invalid-argument", "Each journal line must have either debit or credit > 0.");
        }
        totalDebit += dr;
        totalCredit += cr;
    }
    if (totalDebit !== totalCredit || totalDebit <= 0) {
        throw new https_1.HttpsError("failed-precondition", `Unbalanced double-entry journal: debits=${totalDebit} paisa != credits=${totalCredit} paisa.`);
    }
    return { totalDebit, totalCredit };
}
/**
 * Trusted server-side payment recording with strict idempotency key (duplicate prevention)
 * and automatic balanced double-entry journal posting (Dr Cash/Bank, Cr Fee Income).
 */
exports.recordVerifiedPayment = (0, https_1.onCall)({ region: "asia-southeast1" }, async (request) => {
    const actor = await (0, validation_1.assertRole)(request, ["SUPER_ADMIN", "OWNER", "ADMIN", "ACCOUNTANT", "RECEPTIONIST"]);
    const body = (request.data ?? {});
    const idempotencyKey = (0, validation_1.requireNonEmptyString)(body.idempotencyKey, "idempotencyKey", 128);
    const studentId = (0, validation_1.requireNonEmptyString)(body.studentId, "studentId", 128);
    const studentName = (0, validation_1.requireNonEmptyString)(body.studentName, "studentName", 120);
    const amountPaisa = (0, validation_1.requirePositiveIntPaisa)(body.amountPaisa, "amountPaisa");
    const method = (0, validation_1.requireNonEmptyString)(body.method ?? "CASH", "method", 40).toUpperCase();
    const reference = typeof body.reference === "string" ? body.reference.trim().slice(0, 100) : "";
    const db = (0, validation_1.getErpDb)();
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
            throw new https_1.HttpsError("not-found", "Referenced student record does not exist.");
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
            createdAt: firestore_1.FieldValue.serverTimestamp(),
            updatedAt: firestore_1.FieldValue.serverTimestamp(),
        });
        tx.update(studentRef, {
            feePaidPaisa: currentPaid + amountPaisa,
            updatedAt: firestore_1.FieldValue.serverTimestamp(),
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
            createdAt: firestore_1.FieldValue.serverTimestamp(),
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
            createdAt: firestore_1.FieldValue.serverTimestamp(),
        });
        return { duplicate: false, paymentId: paymentRef.id, receiptNumber };
    });
    if (!result.duplicate) {
        await (0, validation_1.writeServerAuditLog)(actor, "SERVER_RECORD_PAYMENT", "FINANCE", result.paymentId, `Receipt ${result.receiptNumber} for ${amountPaisa} paisa`);
    }
    return result;
});
/**
 * Reverses a posted payment without deleting historical records.
 * Creates an offsetting refund record and reversing double-entry journal entry.
 */
exports.reversePaymentWithOffset = (0, https_1.onCall)({ region: "asia-southeast1" }, async (request) => {
    const actor = await (0, validation_1.assertRole)(request, ["SUPER_ADMIN", "OWNER", "ADMIN", "ACCOUNTANT"]);
    const body = (request.data ?? {});
    const paymentId = (0, validation_1.requireNonEmptyString)(body.paymentId, "paymentId", 128);
    const reason = (0, validation_1.requireNonEmptyString)(body.reason, "reason", 250);
    const db = (0, validation_1.getErpDb)();
    const paymentRef = db.collection("payments").doc(paymentId);
    const revJournalRef = db.collection("journal_entries").doc(`je_rev_${paymentId}`);
    const refundRef = db.collection("refunds").doc(`ref_${paymentId}`);
    await db.runTransaction(async (tx) => {
        const paySnap = await tx.get(paymentRef);
        if (!paySnap.exists) {
            throw new https_1.HttpsError("not-found", "Payment record not found.");
        }
        const pay = paySnap.data() ?? {};
        if (pay.verificationStatus === "REVERSED") {
            throw new https_1.HttpsError("failed-precondition", "Payment has already been reversed.");
        }
        const amountPaisa = (0, validation_1.requirePositiveIntPaisa)(Number(pay.amountPaisa), "amountPaisa");
        const studentId = String(pay.studentId ?? "");
        const studentName = String(pay.studentName ?? "");
        const method = String(pay.method ?? "CASH");
        const cashAccountCode = method === "CASH" ? "1010" : "1020";
        const cashAccountName = method === "CASH" ? "Cash in Hand" : "Bank / Digital Wallet";
        tx.update(paymentRef, {
            verificationStatus: "REVERSED",
            reversalReason: reason,
            verifiedByUid: actor.uid,
            updatedAt: firestore_1.FieldValue.serverTimestamp(),
        });
        if (studentId) {
            const stuRef = db.collection("students").doc(studentId);
            const stuSnap = await tx.get(stuRef);
            if (stuSnap.exists) {
                const currentPaid = Number(stuSnap.data()?.feePaidPaisa ?? 0);
                tx.update(stuRef, {
                    feePaidPaisa: Math.max(0, currentPaid - amountPaisa),
                    updatedAt: firestore_1.FieldValue.serverTimestamp(),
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
            createdAt: firestore_1.FieldValue.serverTimestamp(),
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
            createdAt: firestore_1.FieldValue.serverTimestamp(),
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
    await (0, validation_1.writeServerAuditLog)(actor, "SERVER_REVERSE_PAYMENT", "FINANCE", paymentId, reason);
    return { ok: true, paymentId };
});
/**
 * Posts a validated, strictly balanced double-entry journal entry (integer paisa).
 */
exports.postBalancedJournalEntry = (0, https_1.onCall)({ region: "asia-southeast1" }, async (request) => {
    const actor = await (0, validation_1.assertRole)(request, ["SUPER_ADMIN", "OWNER", "ADMIN", "ACCOUNTANT"]);
    const body = (request.data ?? {});
    const description = (0, validation_1.requireNonEmptyString)(body.description, "description", 240);
    const entryDate = (0, validation_1.requireNonEmptyString)(body.entryDate, "entryDate", 20);
    const referenceType = (0, validation_1.requireNonEmptyString)(body.referenceType ?? "MANUAL", "referenceType", 40);
    const referenceId = typeof body.referenceId === "string" ? body.referenceId.slice(0, 128) : "";
    const lines = (body.lines ?? []);
    const { totalDebit, totalCredit } = assertBalancedLines(lines);
    const db = (0, validation_1.getErpDb)();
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
        createdAt: firestore_1.FieldValue.serverTimestamp(),
    });
    lines.forEach((line, idx) => {
        batch.set(journalRef.collection("lines").doc(`line_${idx + 1}`), {
            accountCode: (0, validation_1.requireNonEmptyString)(line.accountCode, "accountCode", 20),
            accountName: (0, validation_1.requireNonEmptyString)(line.accountName, "accountName", 120),
            debitPaisa: line.debitPaisa,
            creditPaisa: line.creditPaisa,
            memo: typeof line.memo === "string" ? line.memo.slice(0, 200) : "",
        });
    });
    await batch.commit();
    await (0, validation_1.writeServerAuditLog)(actor, "POST_JOURNAL_ENTRY", "ACCOUNTING", journalRef.id, `${entryNumber}: ${totalDebit} paisa`);
    return { ok: true, journalEntryId: journalRef.id, entryNumber };
});
//# sourceMappingURL=financeEngine.js.map
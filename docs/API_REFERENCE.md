# ITFI Institute ERP — Cloud Functions v2 API Reference

**Source Directory**: `functions/src/` (TypeScript 5.7, Node.js 20, `firebase-functions` v6, `firebase-admin` v13)  
**Target Database**: `ai-studio-android-itfiinst-061e14a6-789b-4b62-9730-771e2c3cc71d` (named Firestore database via `getErpDb()`)  
**Status**: `BACKEND IMPLEMENTED` & TypeScript compiled cleanly (`npm --prefix functions run build`). **Requires Firebase Blaze plan and manual `firebase deploy --only functions` for live hosting.**

---

## 1. `syncOwnCustomClaims`
**File**: `functions/src/authAdmin.ts`  
- **Auth**: Any signed-in Firebase Auth user.  
- **Purpose**: Reads caller's `/users/{uid}` profile (or recognizes verified owner `shaban635227@gmail.com`) and sets Firebase Auth custom claims (`role`, `active`) so Storage Rules and Cloud Functions evaluate RBAC without extra reads.  
- **Request**: `{}`  
- **Response**: `{ role: string, active: boolean }`  
- **Errors**: `unauthenticated`

## 2. `setUserRoleAndStatus`
**File**: `functions/src/authAdmin.ts`  
- **Auth**: `SUPER_ADMIN`, `OWNER`, or `ADMIN` (cannot mutate `SUPER_ADMIN`/`OWNER` unless caller is verified owner).  
- **Purpose**: Updates target user's `/users/{targetUid}` document, updates custom claims, revokes refresh tokens when status transitions to `DEACTIVATED`, and appends an audit log entry.  
- **Request**: `{ targetUid: string, role: string, accountStatus: "ACTIVE" | "PENDING_APPROVAL" | "DEACTIVATED", permissions?: string[], reason?: string }`  
- **Response**: `{ ok: true, targetUid: string, role: string, accountStatus: string }`  
- **Errors**: `unauthenticated`, `permission-denied`, `invalid-argument`

## 3. `recordVerifiedPayment`
**File**: `functions/src/financeEngine.ts`  
- **Auth**: `SUPER_ADMIN`, `OWNER`, `ADMIN`, or `ACCOUNTANT` (`active == true`).  
- **Purpose**: Idempotent, atomic Firestore transaction that records a verified payment in integer paisa, optionally updates an invoice's `paidPaisa`/`status`, posts a balanced double-entry journal (`Dr Cash/Bank`, `Cr Student Fee Receivable`), records `/sync_operations/{operationId}`, and writes an audit log.  
- **Request**: `{ operationId: string, studentId: string, studentName: string, invoiceId?: string, amountPaisa: number (safe int > 0), method: string, reference?: string }`  
- **Response**: `{ ok: true, paymentId: string, receiptNumber: string, deduplicated: boolean }`  
- **Errors**: `unauthenticated`, `permission-denied`, `invalid-argument`, `not-found`

## 4. `reversePaymentWithOffset`
**File**: `functions/src/financeEngine.ts`  
- **Auth**: `SUPER_ADMIN`, `OWNER`, `ADMIN`, or `ACCOUNTANT`.  
- **Purpose**: Reverses a payment safely without deleting history: marks payment status `REVERSED`, creates an immutable `/refunds` document, posts an offsetting reversing journal entry (`Dr Refunds & Reversals`, `Cr Cash/Bank`), and logs to `/audit_logs`.  
- **Request**: `{ operationId: string, paymentId: string, reason: string (min 3 chars), method?: string }`  
- **Response**: `{ ok: true, refundId: string, deduplicated: boolean }`  
- **Errors**: `unauthenticated`, `permission-denied`, `invalid-argument`, `not-found`, `failed-precondition`

## 5. `postBalancedJournalEntry`
**File**: `functions/src/financeEngine.ts`  
- **Auth**: `SUPER_ADMIN`, `OWNER`, `ADMIN`, or `ACCOUNTANT`.  
- **Purpose**: Posts an arbitrary balanced multi-line double-entry journal strictly validated in integer paisa (`sum(debitPaisa) === sum(creditPaisa) > 0`), storing lines in `/journal_entries/{entryId}/lines/{lineId}` and appending an audit log.  
- **Request**: `{ operationId: string, entryDate: string, referenceType: string, referenceId: string, description: string, lines: Array<{ accountCode, accountName, debitPaisa, creditPaisa, memo? }> }`  
- **Response**: `{ ok: true, entryId: string, entryNumber: string, totalDebitPaisa: number, deduplicated: boolean }`  
- **Errors**: `unauthenticated`, `permission-denied`, `invalid-argument`

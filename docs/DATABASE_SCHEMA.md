# ITFI Institute ERP — Database Schema

## 1. Local SQLite Database (Room v3)
- **Database File**: `itfi_erp_local.db`
- **Class**: `com.example.data.local.ItfiLocalDatabase`
- **Schema Version**: `3` (35 entity classes)
- **Migrations**:
  - `MIGRATION_1_2`: Non-destructive upgrade adding 18 core ERP tables while preserving `sync_outbox` and `cached_erp_snapshots`.
  - `MIGRATION_2_3`: Non-destructive upgrade adding 15 enterprise tables (sync queue, double-entry ledger, billing, academic sessions, German CEFR, documents metadata, inventory/assets). Tested in `EnterpriseV3Test.migration2To3IsNonDestructiveAndPreservesExistingRows`.
- **Monetary Convention**: All monetary columns end in `Paisa` and are stored as `INTEGER` (`Long`). `100 paisa = 1 PKR`.

### v1 Legacy Tables (Preserved)
| Table | Primary Key | Purpose |
|---|---|---|
| `sync_outbox` | `localId` | Legacy outbox records |
| `cached_erp_snapshots` | `cacheKey` | Cached JSON snapshot blobs |

### v2 Core ERP Tables (Preserved)
| Table | Primary Key | Key Columns |
|---|---|---|
| `institute_settings` | `id` | `instituteName`, `address`, `phone`, `email`, `currencyCode` (`PKR`), `timezone` (`Asia/Karachi`), shift hours |
| `courses` | `id` | `code`, `name`, `category`, `feeOneMonthPaisa`, `feeTwoMonthsPaisa`, `feeThreeMonthsPaisa`, `status` |
| `students` | `id` | `studentCode`, `fullName`, `fatherName`, `phone`, `courseName`, `batchName`, `feeAgreedPaisa`, `feePaidPaisa`, `status` |
| `enquiries` | `id` | `applicantName`, `phone`, `interestedCourse`, `source`, `status` |
| `batches` | `id` | `code`, `name`, `courseId`, `trainerName`, `scheduleText`, `classroom`, `capacity`, `enrolledCount` |
| `employees` | `id` | `employeeCode`, `fullName`, `email`, `role`, `department`, `linkedAuthUid`, `monthlySalaryPaisa`, `employmentStatus` |
| `staff_attendance` | `id` | `employeeId`, `attendanceDate`, `monthKey`, `status`, `checkInTime`, `checkOutTime`, `lateMinutes`, `workingMinutes` |
| `leave_requests` | `id` | `employeeId`, `leaveType`, `startDate`, `endDate`, `status`, `reviewedByUid` |
| `student_attendance` | `id` | `studentId`, `batchId`, `attendanceDate`, `sessionKey`, `status` |
| `payments` | `id` | `receiptNumber`, `enrollmentId`, `studentId`, `amountPaisa`, `method`, `verificationStatus`, `reversalReason` |
| `expenses` | `id` | `voucherNumber`, `category`, `amountPaisa`, `method`, `recipient`, `status` |
| `payroll_records` | `id` | `employeeId`, `monthKey`, `basicSalaryPaisa`, `allowancePaisa`, `deductionPaisa`, `netSalaryPaisa`, `status` |
| `exams` | `id` | `title`, `courseName`, `batchName`, `examDate`, `totalMarks`, `status` |
| `exam_results` | `id` | `examId`, `studentId`, `obtainedMarks`, `totalMarks`, `percentage`, `grade` |
| `certificates` | `id` | `certificateNumber`, `studentName`, `courseName`, `grade`, `issuedDate`, `status` |
| `ausbildung_candidates` | `id` | `candidateName`, `phone`, `targetTrade`, `germanLevel`, `stage` |
| `notifications` | `id` | `title`, `message`, `category`, `createdAtMs` |
| `audit_logs` | `id` | `actorUid`, `actorEmail`, `action`, `module`, `recordId`, `reason`, `createdAtMs` |

### v3 Enterprise Tables (Added by `MIGRATION_2_3`)
| Table | Primary Key | Key Columns & Constraints |
|---|---|---|
| `sync_operations` | `operationId` (UUID) | `entityType`, `entityId`, `operation`, `targetCollection`, `payloadJson`, `status`, `retryCount`, `baseServerVersion` |
| `sync_metadata` | `entityKey` | `entityType`, `entityId`, `syncStatus`, `serverVersion`, `lastSyncedAtMs`, `pendingOpId`, `conflictSummary` |
| `chart_of_accounts` | `code` | `name`, `accountType` (`ASSET`/`LIABILITY`/`EQUITY`/`INCOME`/`EXPENSE`), `normalBalance`, `isSystemAccount`, `isActive` |
| `fee_plans` | `id` | `code`, `name`, `courseName`, `durationMonths`, `totalFeePaisa`, `installmentCount`, `status` |
| `invoices` | `id` | `invoiceNumber`, `studentId`, `subtotalPaisa`, `discountPaisa`, `totalPaisa`, `paidPaisa`, `dueDate`, `status` |
| `installments` | `id` | `invoiceId`, `installmentNumber`, `dueDate`, `amountPaisa`, `paidPaisa`, `status` (sum equals invoice `totalPaisa`) |
| `discounts_scholarships` | `id` | `studentId`, `invoiceId`, `kind`, `reason`, `amountPaisa`, `approvedByUid`, `status` |
| `payment_allocations` | `id` | `paymentId`, `invoiceId`, `installmentId`, `allocatedPaisa` (FIFO allocation) |
| `refunds` | `id` | `paymentId`, `studentId`, `amountPaisa`, `reason`, `status`, `createdByUid` |
| `journal_entries` | `id` | `entryNumber`, `entryDate`, `referenceType`, `referenceId`, `totalDebitPaisa`, `totalCreditPaisa`, `status` (`POSTED`) |
| `journal_lines` | `id` | `journalEntryId`, `accountCode`, `accountName`, `debitPaisa`, `creditPaisa`, `memo` |
| `academic_sessions` | `id` | `code`, `name`, `startDate`, `endDate`, `status`, `isCurrent` |
| `german_progress` | `id` | `studentId`, `cefrLevel` (`A1`–`B2`), `examTrack` (`GOETHE`/`TELC`/`OSD`), 4 skill scores (0–100) |
| `documents_meta` | `id` | `title`, `ownerType`, `ownerId`, `fileName`, `mimeType`, `sizeBytes`, `localUri`, `storagePath`, `syncStatus` |
| `inventory_assets` | `id` | `assetTag`, `name`, `category`, `quantity`, `condition`, `location`, `purchaseCostPaisa`, `purchaseDate` |

## 2. Default Chart of Accounts (13 System Accounts)
- **Assets (`1xxx`)**: `1010` Cash in Hand, `1020` Bank & Digital Wallet, `1100` Student Fee Receivable, `1500` Institute Equipment & Assets
- **Liabilities (`2xxx`)**: `2010` Salaries Payable, `2020` Advance Fees Liability
- **Equity (`3xxx`)**: `3010` Institute Capital / Equity
- **Income (`4xxx`)**: `4010` Tuition Fee Income, `4020` Admission & Registration Income
- **Expenses (`5xxx` + Contra `4090`)**: `4090` Fee Discounts & Scholarships, `5010` Operating Expenses, `5020` Staff Payroll Expense, `5030` Refunds & Reversals

## 3. Cloud Firestore Collections (Named DB)
Matches Room collections plus security collections:
- `/admins/{uid}` — Owner bootstrap marker
- `/users/{uid}` — User role, status, and permissions (strict `hasOnly` allowlist on create)
- `/journal_entries/{entryId}/lines/{lineId}` — Immutable balanced journal entries & lines
- `/sync_operations/{opId}` — Immutable client idempotency ledger
- Composite indexes defined in `/firestore.indexes.json` for `payments`, `invoices`, `journal_entries`, `staff_attendance`, `leave_requests`, `audit_logs`, `documents_meta`, and `german_progress`.

## 4. Backup JSON Envelope (Schema v2)
```json
{
  "app": "ITFI Institute of Computer & Languages",
  "schemaVersion": 2,
  "exportedAtMs": 1766520000000,
  "exportedAt": "23 Dec 2026, 05:00 PM",
  "sha256": "<64-char hex digest of payload string>",
  "payload": "<serialized JSON covering all 30 ERP tables>"
}
```
Legacy `schemaVersion: 1` backups without an envelope remain readable with `checksumValid = null`.

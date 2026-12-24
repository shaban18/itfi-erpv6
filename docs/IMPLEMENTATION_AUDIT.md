# ITFI Institute ERP — Implementation Audit

**Audit Date**: 2026-12-23  
**Project**: `ITFI Institute of Computer & Languages` ERP (`com.aistudio.itfiinstitute.kharnp`)  
**Namespace**: `com.example`  
**Toolchain**: AGP 9.1.1 · Kotlin 2.4.21 · KSP 2.3.14 · Compose BOM 2026.06.01 · Firebase BoM 35.1.0 · Room 2.7.0  
**Local Tooling Verified**: Node.js `v22.24.0`, npm `10.9.9`, OpenJDK `21.0.13.1`, Firebase CLI `/usr/local/bin/firebase`

## Status Scale
1. `NOT IMPLEMENTED` — Missing from codebase.
2. `UI ONLY` — Visual screen exists without backing persistence or business logic.
3. `LOCAL IMPLEMENTATION` — Works on-device via Room SQLite (`itfi_erp_local.db`) without cloud integration.
4. `BACKEND IMPLEMENTED` — Cloud backend/rules/functions source exists, not yet connected to client.
5. `INTEGRATED` — Client wired to local + cloud services in source code.
6. `TESTED` — Covered by automated tests executed successfully in this environment.
7. `VERIFIED IN DEPLOYED ENVIRONMENT` — Deployed to live Firebase cloud and verified on target physical Android device.

---

## Baseline Audit (Prior to Enterprise Upgrade Pass)

### Security, Authentication & Cloud Infrastructure
| Area | Baseline Status | Evidence (Actual Files) | Gap Summary |
|---|---|---|---|
| Firebase Auth (Google Sign-In / Credential Manager) | `NOT IMPLEMENTED` | Commented out in `app/build.gradle.kts:114-119`; `AuthDiagnostics.kt`, `GoogleAuthHelper.kt`, `Phase1AuthScreens.kt`, `LoginScreen.kt` absent | Removed in prior direct-launch no-login pass. Needs restoration via Jetpack Credential Manager (`GetSignInWithGoogleOption`). |
| Email/Password Auth & Password Reset | `NOT IMPLEMENTED` | Removed | Backend platform provisions Google Sign-In only (must NOT call `signInWithEmailAndPassword()` in `app/src/main/`); manual Firebase Console enablement required for email/password. |
| Account Activation / Suspension & RBAC | `NOT IMPLEMENTED` | `USER_ACCOUNTS` omitted in `ItfiPhase1App.kt:257-259`; `ErpRole`/`AccountStatus` exist in `ErpModels.kt:9-49` | Rules exist in `firestore.rules:182-215`, client UI/repo removed. |
| Owner Bootstrap (`shaban635227@gmail.com`) | `BACKEND IMPLEMENTED` | `firestore.rules:18-26`, `InstituteConstants.kt:36-37`, `firestore.test.js:89-144` | Verified in rules tests; client bootstrap flow missing. |
| Firestore Security Rules | `BACKEND IMPLEMENTED` | `firestore.rules` (405 lines), `firebase.json`, `firestore.test.js` (215 lines) | Strong base rules exist; missing new collections (accounting ledger, invoices, fee plans, sessions, German progress, documents, assets, sync ops). |
| Firebase Storage & `storage.rules` | `NOT IMPLEMENTED` | No `storage.rules` file | Missing rules, repository, and Document Management integration. |
| Cloud Functions v2 (TypeScript) | `NOT IMPLEMENTED` | No `functions/` directory | Missing server-side trusted financial engine, custom claims, idempotency, notifications. |
| Firestore Composite Indexes | `NOT IMPLEMENTED` | No `firestore.indexes.json` | Needed for multi-field ERP queries. |
| Firebase App Check | `NOT IMPLEMENTED` | Commented out in `app/build.gradle.kts:118-119` | Needs activation + documentation of debug/reCAPTCHA configuration. |
| Push Notifications (FCM) | `NOT IMPLEMENTED` | Not in `app/build.gradle.kts` or `AndroidManifest.xml` | Only in-app `notifications` Room table exists. |
| Offline-First Sync Queue & WorkManager | `LOCAL IMPLEMENTATION` | `SyncOutboxEntity`/`ItfiErpDao` in `ItfiRoomDatabase.kt:17-59` | Tables exist from v1, no worker, retry, conflict detection, or cloud sync engine. |
| Structured Error Handling | `NOT IMPLEMENTED` | `FirestoreErrorHandler.kt` absent | Needs restoration following `handleFirestoreError()` JSON log spec. |

### 28 Required ERP Modules
| # | Module | Baseline Status | Evidence | Gaps |
|---|---|---|---|---|
| 1 | Super Admin Dashboard | `LOCAL IMPLEMENTATION` | `Phase1DashboardScreen.kt`, `DashboardMetrics.kt` | Needs cloud sync status, double-entry ledger KPIs, role gating. |
| 2 | Admissions & Enquiries | `LOCAL IMPLEMENTATION` | `AcademicLiveScreens.kt`, `ItfiLocalErpRepository.kt` | Needs cloud sync & pagination. |
| 3 | Student Management | `TESTED` | `AcademicLiveScreens.kt`, `EnterpriseRobolectricTest.kt:99-130` | Edit/delete/share & audit-preserving delete tested locally; needs cloud sync & pagination. |
| 4 | Course Management | `TESTED` | `AcademicLiveScreens.kt`, `OfficialCourseCatalog` (`ErpModels.kt:539-560`) | 14 official courses seeded; needs cloud sync. |
| 5 | Batch Management | `LOCAL IMPLEMENTATION` | `AcademicLiveScreens.kt`, `batches` table | Needs cloud sync & session linkage. |
| 6 | Academic Sessions | `NOT IMPLEMENTED` | None | Needs entity, DAO, repository, UI, Firestore collection. |
| 7 | Attendance (Student & Staff) | `TESTED` | `TeacherAttendanceLiveScreen.kt`, `AcademicLiveScreens.kt`, `EnterpriseRobolectricTest.kt:133-169` | Duplicate check-in prevention tested; needs cloud sync. |
| 8 | Timetable | `LOCAL IMPLEMENTATION` | `BatchesAndTimetableLiveScreen` in `AcademicLiveScreens.kt` | Basic batch schedule view; needs cloud sync. |
| 9 | Employee Management | `TESTED` | `StaffManagementLiveScreen.kt`, `employees` table | Needs cloud sync & auth UID linking UI. |
| 10 | HR & Leave Management | `TESTED` | `LeaveManagementLiveScreen.kt`, `EnterpriseRobolectricTest.kt:162-169` | Approval-to-attendance `LEAVE` sync tested; needs cloud sync. |
| 11 | Fee Management | `LOCAL IMPLEMENTATION` | `FinanceAndReportsLiveScreens.kt`, `payments` table | Missing fee plans, invoices, installments, discounts, scholarships, allocations. |
| 12 | Financial Accounting | `NOT IMPLEMENTED` | Cashbook inflow/outflow summary only (`CashbookLiveScreen`) | Missing Chart of Accounts, Double-Entry Journal Entries, Trial Balance, Financial Statements. |
| 13 | Expenses | `LOCAL IMPLEMENTATION` | `FinanceAndReportsLiveScreens.kt`, `expenses` table | Needs journal posting & cloud sync. |
| 14 | Payroll | `LOCAL IMPLEMENTATION` | `FinanceAndReportsLiveScreens.kt`, `payroll_records` table | Needs double-entry journal posting & cloud sync. |
| 15 | Examinations | `LOCAL IMPLEMENTATION` | `AcademicLiveScreens.kt`, `exams` table | Needs cloud sync. |
| 16 | Results | `LOCAL IMPLEMENTATION` | `AcademicLiveScreens.kt`, `exam_results` table | Needs cloud sync & transcript sharing. |
| 17 | Certificates | `LOCAL IMPLEMENTATION` | `AcademicLiveScreens.kt`, `certificates` table | Needs cloud sync & verification code. |
| 18 | German Language Management | `NOT IMPLEMENTED` | Only course names (`German B1`, `German B2`) in catalog | Missing CEFR A1–B2 progression tracker, Goethe/TELC mock exams, skill scores. |
| 19 | Ausbildung Management | `LOCAL IMPLEMENTATION` | `ausbildung_candidates` table & `AusbildungLiveScreen` | Needs stage updates & cloud sync. |
| 20 | Document Management | `NOT IMPLEMENTED` | None | Needs metadata table, SAF zero-permission picker, Firebase Storage rules & upload handler. |
| 21 | Notifications | `LOCAL IMPLEMENTATION` | `notifications` table & `NotificationsCenterScreen` | In-app only; no FCM service yet. |
| 22 | Reporting & Analytics | `LOCAL IMPLEMENTATION` | `ReportsLiveScreen`, `ItfiCharts.kt`, CSV export | Needs Trial Balance, Income Statement, Balance Sheet, Cashflow statement. |
| 23 | Inventory & Assets | `NOT IMPLEMENTED` | None | Needs entity, DAO, CRUD screen, assignments, cloud collection. |
| 24 | User & Permission Management | `NOT IMPLEMENTED` | Removed in prior no-login pass | Needs restoration (`UserAccountsAndPermissionsScreen`). |
| 25 | System Settings | `TESTED` | `Phase1SystemScreens.kt`, `institute_settings` table | Needs sync configuration & cloud status. |
| 26 | Backup & Recovery | `TESTED` | `ErpBackupManager.kt`, `EnterpriseRobolectricTest.kt:172-188` | v1 JSON omits 6 tables (`student_attendance`, `exams`, `exam_results`, `ausbildung_candidates`, `notifications`, `audit_logs`); lacks SHA-256 integrity hash, restore preview, referential checks. |
| 27 | Data Import & Export | `LOCAL IMPLEMENTATION` | Financial CSV export in `ErpBackupManager.kt:363-376` | Missing validated CSV import with preview. |
| 28 | Audit Logs | `LOCAL IMPLEMENTATION` | `audit_logs` table, `AuditTrailScreen` | Needs cloud sync & append-only verification for all mutations. |

---

## Key Architectural Decisions Preserved
- **Zero destructive changes**: `applicationId`, `namespace`, `signingConfigs`, `MIGRATION_1_2`, Room database name (`itfi_erp_local.db`), ITFI crest/logo, `ItfiSplashScreen`, `Phase1DashboardScreen`, and existing tests are preserved.
- **Integer paisa arithmetic**: All monetary values use `Long` paisa via `ErpMoney.parsePaisa` / `ErpMoney.formatRs` (no floating-point calculations).
- **Platform authentication boundary**: Android app uses Google Sign-In via Jetpack `CredentialManager` (`GetSignInWithGoogleOption`) and never calls `signInAnonymously()` or `signInWithEmailAndPassword()` in `app/src/main/`. Email/Password auth instructions are documented in `docs/DEPLOYMENT.md` for optional manual Firebase Console activation.
- **Named Firestore database**: All client instances strictly use `FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))`.

---

## Post-Upgrade Verification Update (2026-12-23)
Following the baseline audit above, the enterprise upgrade pass completed Phase 1–5 implementation and verification:
- See **`docs/IMPLEMENTATION_STATUS.md`** for updated per-module statuses (28 modules + platform/security matrix).
- See **`docs/TEST_REPORT.md`** for exact test results: **36/36** Android JVM/Robolectric tests passed, **7/7** Firestore emulator rules tests passed (caught and fixed a missing `hasOnly` allowlist on `/users` create), Cloud Functions v2 TypeScript build exited `0`, and `firestore.rules` deployed live via `deploy_firebase`.
- See **`docs/DEPLOYMENT.md`** for remaining manual Firebase Console steps (SHA-1/SHA-256 registration, Storage bucket activation, Blaze plan for Functions v2, indexes/storage/functions CLI deploy).


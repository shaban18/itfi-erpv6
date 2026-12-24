# ITFI Institute ERP — Verification & Test Report

**Test Date**: 2026-12-23  
**Environment**: Cloud Linux build container (Node.js `v22.24.0`, OpenJDK `21.0.13.1`, Firebase CLI, no ADB/physical emulator available).

---

## 1. Automated Test Results Summary
| Suite / Check | Command Executed | Result | Exact Counts |
|---|---|---|---|
| Android Kotlin Compile | `./gradlew :app:compileDebugKotlin --console=plain` | **PASS** | `BUILD SUCCESSFUL in 8s` |
| Android JVM & Robolectric Tests | `./gradlew :app:testDebugUnitTest --console=plain` | **PASS** | **36 passed, 0 failed, 0 skipped, 0 errors** (`BUILD SUCCESSFUL in 33s`) |
| Cloud Functions v2 TypeScript Build | `npm --prefix functions install && npm --prefix functions run build` | **PASS** | Exit code `0` (`tsc` clean build) |
| Firestore Security Rules Emulator Suite | `firebase emulators:exec --only firestore --project demo-no-project 'FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js'` | **PASS** | **7 passed, 0 failed, 0 cancelled, 0 skipped** (exit code `0`) |
| Static Auth / Firestore Safety Scan | `grep -rnE 'signInAnonymously\|signInWithEmailAndPassword\|\.apps\.googleusercontent\.com\|FirebaseFirestore\.getInstance\(\)\|Firebase\.firestore\b' app/src/main/` | **PASS** | **0 code violations** (matched only explanatory doc comments) |
| Live Firestore Rules Deploy | `deploy_firebase` tool | **PASS** | `Firestore rules deploy completed` |

## 2. Breakdown of Android Unit & Robolectric Tests (36 Total)
From `app/build/test-results/testDebugUnitTest/*.xml`:
- `com.example.BusinessRulesTest`: **7 / 7 passed** (`0.16s`)
- `com.example.EnterpriseRobolectricTest`: **6 / 6 passed** (`16.951s`) — RecentSearchStore, ThemePreferenceStore, 14 official courses, atomic payment/reversal & audit-preserving student delete, staff duplicate check-in & leave approval sync, backup export/restore.
- `com.example.EnterpriseV3Test`: **7 / 7 passed** (`0.854s`):
  1. `doubleEntryJournalRejectsUnbalancedAndAcceptsBalanced`
  2. `invoiceSplitsInstallmentsWithExactPaisaRemainderAndAllocatesFifo`
  3. `syncQueueRetriesFailedOperations`
  4. `enterpriseModulesSessionsGermanDocsAndAssetsPersist`
  5. `backupV2VerifiesChecksumRejectsTamperingAndReadsV1`
  6. `migration2To3IsNonDestructiveAndPreservesExistingRows`
  7. `permissionEngineEnforcesOwnerBootstrapAndRbac`
- `com.example.ErpFoundationTest`: **14 / 14 passed** (`0.033s`)
- `com.example.ExampleRobolectricTest`: **1 / 1 passed** (`0.052s`)
- `com.example.ExampleUnitTest`: **1 / 1 passed** (`0.0s`)

## 3. Firestore Emulator Security Rules Tests (7 Total)
1. `Unauthenticated users are denied everywhere` — **PASS**
2. `Non-owner cannot self-promote to OWNER or ADMIN` — **PASS**
3. `Bootstrapped verified owner can create profile, settings, and courses; spoofed unverified email denied` — **PASS**
4. `Financial ledger immutability and audit log append-only rules hold` — **PASS**
5. `Future timestamp tampering and @DocumentId id key are rejected` — **PASS** *(Caught missing `hasOnly` allowlist on `/users` create during run 1, fixed in `firestore.rules:192`, passed on run 2!)*
6. `Double-entry journal_entries require exact balance and are immutable` — **PASS**
7. `Invoices lock invoiceNumber/totalPaisa, refunds and sync_operations are immutable` — **PASS**

## 4. Not Executed / Outside Container Scope
- **Physical Android Device / Interactive UI E2E**: No ADB or Android Emulator is accessible inside this cloud container. Verify Google Sign-In, touch targets, SAF Document/Backup pickers, and dark/light rendering on your target device (e.g., Vivo V2043_21) after confirming SHA-1/SHA-256 registration in Firebase Console.
- **Note on `compile_applet`**: The AI Studio HTTP proxy returned a `504 Gateway Time-out` on the initial compile call, while direct `./gradlew :app:compileDebugKotlin` and `./gradlew :app:testDebugUnitTest` succeeded cleanly immediately afterward.
- **Live Cloud Functions / Storage / Indexes**: Verified via local build/rules only; live deployment requires manual steps in `docs/DEPLOYMENT.md`.

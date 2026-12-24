# ITFI Institute ERP — AI Engineer Handoff

## Project Snapshot
- **App**: ITFI Institute of Computer & Languages ERP (`com.aistudio.itfiinstitute.kharnp`, namespace `com.example`)
- **Owner**: Shaban Ali (`shaban635227@gmail.com`)
- **Named Firestore DB**: `ai-studio-android-itfiinst-061e14a6-789b-4b62-9730-771e2c3cc71d` (always via `ItfiFirestoreProvider.getDatabase(context)` / `getErpDb()`).
- **Room DB**: `itfi_erp_local.db`, version **3** (35 entities, non-destructive `MIGRATION_1_2` and `MIGRATION_2_3`).

## What Was Built & Verified
1. **Security & Auth Restored**: `GoogleAuthHelper.kt` (Credential Manager, zero `signInAnonymously`/`signInWithEmailAndPassword`), `PermissionEngine.kt`, `FirestoreErrorHandler.kt`, `UserAccountRepository.kt`, `AuthGateScreens.kt`.
2. **Backend Infrastructure**: `firestore.rules` (deployed live via `deploy_firebase`, **7/7** emulator tests passing), `storage.rules`, `firestore.indexes.json`, `functions/` TypeScript Cloud Functions v2 (5 callables, `tsc` build passing), `FirebaseStorageService.kt`, `ItfiMessagingService.kt`.
3. **Enterprise Room v3, Sync & Double-Entry Accounting**: `EnterpriseEntities.kt`, `EnterpriseDao.kt`, `EnterpriseRepository.kt` (strict integer paisa, balanced journal entries, exact-remainder installment splits, FIFO allocations, refunds), `ErpSyncEngine.kt` (WorkManager UUID idempotency + retry), `ErpBackupManager.kt` v2 (30 tables + SHA-256 checksum + `previewBackup()` + v1 backward compat).
4. **New ERP Screens**: `FeePlansAndInvoicesScreen`, `GeneralLedgerStatementsScreen`, `AcademicSessionsScreen`, `GermanLanguageCefrScreen`, `DocumentVaultScreen`, `InventoryAssetsScreen`, `SyncCenterScreen`, `UserAccountsAndPermissionsScreen`.
5. **Automated Verification**: `36/36` Android JVM/Robolectric tests passing (`EnterpriseV3Test` + `EnterpriseRobolectricTest` + existing suites), `7/7` Firestore rules tests passing, `functions/` build exit `0`.

## Recommended Next Tasks
1. Complete manual Firebase Console setup in `docs/DEPLOYMENT.md` (SHA-1/SHA-256, Storage activation, Blaze plan, deploy indexes/storage/functions).
2. Wire `ErpBackupManager.previewBackup()` confirmation modal into `Phase1SystemScreens.kt` before executing JSON restore.
3. Add pagination (`Paging 3` or keyset queries) for very large student/payment/journal lists once live cloud datasets grow beyond a few thousand rows.
4. Connect `ErpSyncWorker` to call the deployed `recordVerifiedPayment` / `reversePaymentWithOffset` / `postBalancedJournalEntry` Cloud Functions once Blaze functions are live.
5. Do **not** alter `applicationId`, `namespace`, `signingConfigs`, or add destructive Room fallback migrations.

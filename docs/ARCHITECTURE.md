# ITFI Institute ERP — System Architecture

## 1. High-Level Layers
```
+-------------------------------------------------------------------+
| Jetpack Compose UI (Material 3, Edge-to-Edge)                     |
|  - AuthGateScreens (SignIn, AccountStatusGate, UserAccounts)      |
|  - Phase1DashboardScreen, Academic, HR, Finance, Enterprise UIs   |
|  - ViewModel: ErpPhase1ViewModel (StateFlow / lifecycle-aware)    |
+---------------------------------+---------------------------------+
                                  |
         +------------------------+------------------------+
         v                                                 v
+---------------------------------+     +-----------------------------------+
| Domain & Security Core          |     | Remote Integration Layer          |
|  - ErpModels / EnterpriseModels |     |  - GoogleAuthHelper (CredMgr)     |
|  - PermissionEngine (RBAC)      |     |  - UserAccountRepository          |
|  - ErpMoney (Long paisa only)   |     |  - ItfiFirestoreProvider (named)  |
|  - FirestoreErrorHandler        |     |  - FirebaseStorageService (SAF)   |
+---------------------------------+     |  - ItfiMessagingService (FCM)     |
         |                              +-----------------------------------+
         v                                                 |
+---------------------------------+                        |
| Local Persistence (Room v3)     |                        |
|  - ItfiLocalDatabase (35 ents)  | <---- WorkManager ---->+
|  - ItfiLocalErpRepository       |     ErpSyncEngine      |
|  - EnterpriseRepository         |     (UUID idempotency, |
|  - ErpBackupManager (v2 SHA256) |      conflict check,   |
+---------------------------------+      backoff retry)    |
                                                           v
                                        +-----------------------------------+
                                        | Firebase Backend (Named DB)       |
                                        |  - Cloud Firestore + Rules/Idx    |
                                        |  - Cloud Storage + storage.rules  |
                                        |  - Cloud Functions v2 (TS/Node20) |
                                        +-----------------------------------+
```

## 2. Authentication & RBAC Startup Flow
1. `ItfiSplashScreen` displays official ITFI crest and branding.
2. `ItfiPhase1App` checks `Firebase.auth.currentUser`:
   - If `null`: renders `ItfiSignInScreen` (Jetpack `CredentialManager` Google Sign-In via `GetSignInWithGoogleOption`).
   - If signed in: ensures `/users/{uid}` exists via `UserAccountRepository.ensureUserProfile()`:
     - Verified owner (`shaban635227@gmail.com` with `email_verified == true`) bootstraps as `SUPER_ADMIN` / `ACTIVE` + `/admins/{uid}`.
     - All other first-time users strictly receive `PENDING` / `PENDING_APPROVAL` with empty permissions.
   - If `accountStatus != ACTIVE` or `role == PENDING`: renders `AccountStatusGateScreen` (blocks ERP workspace access).
   - If `ACTIVE`: mounts `key(uid) { ErpWorkspaceRoot(...) }`, scheduling periodic sync via `ErpSyncScheduler` and filtering navigation via `PermissionEngine.allowedDestinations()`.

## 3. Named Firestore Database Isolation
- Database ID (from `app/src/main/res/values/firebase_applet_config.xml`): `ai-studio-android-itfiinst-061e14a6-789b-4b62-9730-771e2c3cc71d`.
- Every Android Firestore reference is obtained via `ItfiFirestoreProvider.getDatabase(context)` — never parameterless `FirebaseFirestore.getInstance()` or `Firebase.firestore`.
- Cloud Functions v2 obtain the exact same named database via `getErpDb()` in `functions/src/validation.ts`.

## 4. Offline-First Sync Architecture
- Local financial and operational mutations write atomically inside a Room `withTransaction` block **and** append a `SyncOperationEntity` (`status = "PENDING_SYNC"`) with a fresh UUID `operationId` (idempotency key) plus `baseServerVersion`.
- `ErpSyncWorker` (WorkManager `CoroutineWorker`) drains pending operations with exponential backoff, checks server state to detect version conflicts, and writes immutable sync receipts to `/sync_operations/{operationId}`.
- Financial payments created offline remain marked `PENDING_SYNC` until verified server-side.

## 5. Monetary Integrity (Integer Paisa)
- **Zero floating-point math** is used for monetary fields anywhere in Room entities, repositories, Firestore rules, or Cloud Functions.
- `1 PKR = 100 paisa` (`Long` in Kotlin, `int` in Firestore rules, safe integer in TypeScript).
- Installment splitting performs integer division and assigns the exact remainder to the final installment so `sum(installments) == netTotalPaisa`.
- Every invoice accrual, payment allocation, and refund posts a strictly balanced double-entry journal (`totalDebitPaisa == totalCreditPaisa > 0`).

# ITFI Institute ERP — Security Architecture & Rules Audit

## 1. Zero-Trust Default-Deny Posture
- **`firestore.rules`**: Starts with `match /{document=**} { allow read, write: if false; }`. Every collection explicitly validates caller identity, account activation, role, document ID regex (`^[a-zA-Z0-9_\-]+$`), timestamps (`<= request.time`), and integer paisa types. **Deployed to live database** via `deploy_firebase` and tested 7/7 on the local Firestore Emulator.
- **`storage.rules`**: Default-deny, RBAC token claims + verified owner email check, 15 MB max file size, strict MIME allowlist (`pdf`, `jpeg`, `png`, `webp`, `csv`, `docx`), path confinement, and zero deletion on financial vouchers/receipts.

## 2. Authentication & Owner Bootstrap
- **Android Client Policy**: Uses Firebase Auth via Jetpack `CredentialManager` (`GetSignInWithGoogleOption` & `GetGoogleIdOption`). Verified zero calls to `signInAnonymously()`, `signInWithEmailAndPassword()`, or hardcoded `.apps.googleusercontent.com` client IDs in `app/src/main/`.
- **Verified Owner Bootstrap**: `shaban635227@gmail.com` is granted `SUPER_ADMIN` / `ACTIVE` **only** when `request.auth.token.email_verified == true`. Unverified spoofing is explicitly denied in `firestore.rules` and verified by emulator test (`firestore.test.js` test 3).
- **Self-Promotion Prevention**: Non-owners can only self-create `/users/{uid}` with `role: "PENDING"`, `accountStatus: "PENDING_APPROVAL"`, `permissions: []`, and strictly allowlisted keys (`hasOnly` — rejects injected `id` or extra fields). Subsequent role/status mutation by the user is denied.
- **Session Revocation**: `setUserRoleAndStatus` Cloud Function calls `revokeRefreshTokens()` when deactivating a user account.

## 3. RBAC Matrix (`PermissionEngine.kt` & `firestore.rules`)
| Role | Academic / Students / German | HR / Staff / Leave | Finance / Billing / Ledger | Users / Permissions / Settings | Audit Logs |
|---|---|---|---|---|---|
| `SUPER_ADMIN` / `OWNER` | Full | Full | Full | Full | Read all + append |
| `ADMIN` | Full | Full | Full | Manage non-owner users | Read all + append |
| `HR_MANAGER` | No | Full | No | No | Read all + append |
| `ACCOUNTANT` | No | No | Full (verify/reverse/journal) | No | Read own + append |
| `RECEPTIONIST` | Enquiries / Students / Invoices read / German | No | Read invoices/installments | No | Read own + append |
| `TEACHER` / `TRAINER` | Assigned academics / German CEFR | No | No | No | Read own + append |
| `STAFF` | Read self | Read/create own | No | No | Read own + append |
| `PENDING` / `DEACTIVATED` | Blocked (`AccountStatusGateScreen`) | Blocked | Blocked | Blocked | Blocked |

## 4. Immutable Financial & Audit Ledgers
- `payments`, `refunds`, `payment_allocations`, `journal_entries`, `journal_entries/{id}/lines`, `audit_logs`, and `sync_operations` **forbid deletion** (`allow delete: if false`).
- `journal_entries` enforce `totalDebitPaisa == totalCreditPaisa && totalDebitPaisa > 0 && status == 'POSTED'` on create and forbid updates.
- `invoices` lock `invoiceNumber` and `totalPaisa` against tampering on update.
- Local backups (`ErpBackupManager` v2) embed a SHA-256 payload digest and abort restoration if tampered.

## 5. Honest Security Limitations & Pending Hardening
- **No secrets hardcoded**: API/service credentials remain outside source code (`google-services.json` is client config only).
- **App Check enforcement**: `firebase-appcheck-recaptcha` and `firebase-appcheck-debug` dependencies are included, but live enforcement must be toggled in Firebase Console after registering app tokens.
- **Storage & Cloud Functions**: Source rules and TypeScript functions are complete on disk; they do not enforce in production until deployed via Firebase CLI on an enabled project (Blaze plan for Functions v2).
- **Physical device token testing**: Full end-to-end Google Sign-In on a physical device (including Vivo V2043_21) depends on registering the exact debug/release SHA-1 and SHA-256 fingerprints in Firebase Console.

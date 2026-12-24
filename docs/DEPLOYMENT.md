# ITFI Institute ERP — Deployment & Operations Guide

## Firebase Project Details
- **Project ID**: `gen-lang-client-0808584920`
- **Project Number**: `1022383638461`
- **Android Package / Application ID**: `com.aistudio.itfiinstitute.kharnp`
- **Named Firestore Database ID**: `ai-studio-android-itfiinst-061e14a6-789b-4b62-9730-771e2c3cc71d`
- **Storage Bucket**: `gen-lang-client-0808584920.firebasestorage.app`
- **Verified Owner Email**: `shaban635227@gmail.com`

---

## 1. Already Completed in This Environment
- `firestore.rules` verified on local Firestore Emulator (`7/7` tests passed) and **deployed** to `ai-studio-android-itfiinst-061e14a6-789b-4b62-9730-771e2c3cc71d` via `deploy_firebase`.
- Cloud Functions v2 TypeScript backend compiled cleanly (`functions/lib/` built with `tsc`).
- Android debug APK Kotlin sources compiled cleanly and all `36/36` JVM/Robolectric unit tests passed.

## 2. Manual Steps Required in Firebase Console
1. **Register Android Signing Fingerprints (Fixes Google Sign-In on Physical Devices)**:
   - Open Firebase Console → Project Settings → Your Apps → `com.aistudio.itfiinstitute.kharnp`.
   - Add **both** your debug and release **SHA-1** and **SHA-256** fingerprints.
   - Re-download `google-services.json` if OAuth client IDs change, and ensure `Google` provider is **Enabled** under Authentication → Sign-in method.
2. **Optional Email/Password Provider**:
   - The AI Studio Android app intentionally uses Google Sign-In via Credential Manager (`GetSignInWithGoogleOption`) and omits `signInWithEmailAndPassword()` client calls.
   - If you separately want Email/Password authentication in a custom fork, enable **Email/Password** in Firebase Console → Authentication → Sign-in method and wire a verified email/password flow in your fork.
3. **Enable Cloud Storage Bucket**:
   - Open Firebase Console → Build → Storage → Get Started (select region matching your Firestore database).
4. **Upgrade to Blaze Plan (Required for Cloud Functions v2)**:
   - Open Firebase Console → Usage and Billing → Upgrade to Blaze (pay-as-you-go; free tier still applies for low institutional traffic).
5. **Configure Firebase App Check (Recommended before production)**:
   - Firebase Console → App Check → Register Android app (`Play Integrity` for release, `Debug` token for internal QA builds).
   - Enable enforcement on Firestore and Storage only after verifying your signed release APK works.
6. **Verify FCM Push Notifications**:
   - Confirm Firebase Cloud Messaging API (V1) is enabled in Google Cloud Console for project `1022383638461`.

## 3. Deploy Remaining Backend Assets from Your Workstation
Run from project root after `firebase login`:
```bash
# 1. Confirm project
firebase use gen-lang-client-0808584920

# 2. Deploy Firestore rules & composite indexes
firebase deploy --only firestore:rules,firestore:indexes

# 3. Deploy Cloud Storage security rules
firebase deploy --only storage

# 4. Build & deploy Cloud Functions v2
npm --prefix functions install
npm --prefix functions run build
firebase deploy --only functions
```

## 4. Release APK / AAB & Rollback Notes
- Export APK/AAB from AI Studio or build locally with your release keystore (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` via environment/Secrets panel — never commit keys).
- **Backup before upgrading**: Always export a v2 JSON backup from **System Settings → Backup & Recovery** before installing a major version upgrade. Room migrations (`1→2→3`) are non-destructive and preserve existing records.

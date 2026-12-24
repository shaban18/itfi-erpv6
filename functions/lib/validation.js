"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.OWNER_EMAIL = exports.DATABASE_ID = void 0;
exports.getErpDb = getErpDb;
exports.requireAuth = requireAuth;
exports.assertRole = assertRole;
exports.requireNonEmptyString = requireNonEmptyString;
exports.requirePositiveIntPaisa = requirePositiveIntPaisa;
exports.requireNonNegativeIntPaisa = requireNonNegativeIntPaisa;
exports.writeServerAuditLog = writeServerAuditLog;
const firestore_1 = require("firebase-admin/firestore");
const https_1 = require("firebase-functions/v2/https");
exports.DATABASE_ID = "ai-studio-android-itfiinst-061e14a6-789b-4b62-9730-771e2c3cc71d";
exports.OWNER_EMAIL = "shaban635227@gmail.com";
function getErpDb() {
    return (0, firestore_1.getFirestore)(exports.DATABASE_ID);
}
function requireAuth(request) {
    if (!request.auth) {
        throw new https_1.HttpsError("unauthenticated", "Sign-in is required to perform this action.");
    }
    return {
        uid: request.auth.uid,
        email: String(request.auth.token.email ?? ""),
        emailVerified: request.auth.token.email_verified === true,
    };
}
async function assertRole(request, allowedRoles) {
    const authInfo = requireAuth(request);
    const isBootstrappedOwner = authInfo.email.toLowerCase() === exports.OWNER_EMAIL && authInfo.emailVerified;
    if (isBootstrappedOwner) {
        return { uid: authInfo.uid, email: authInfo.email, role: "SUPER_ADMIN", isOwner: true };
    }
    const db = getErpDb();
    const userSnap = await db.collection("users").doc(authInfo.uid).get();
    if (!userSnap.exists) {
        throw new https_1.HttpsError("permission-denied", "User account profile not found.");
    }
    const data = userSnap.data() ?? {};
    const role = String(data.role ?? "PENDING");
    const accountStatus = String(data.accountStatus ?? "PENDING_APPROVAL");
    if (accountStatus !== "ACTIVE" || role === "PENDING") {
        throw new https_1.HttpsError("permission-denied", "Account is not active or is awaiting approval.");
    }
    if (!allowedRoles.includes(role)) {
        throw new https_1.HttpsError("permission-denied", `Role '${role}' is not authorized for this operation.`);
    }
    return { uid: authInfo.uid, email: authInfo.email, role, isOwner: role === "SUPER_ADMIN" || role === "OWNER" };
}
function requireNonEmptyString(val, field, maxLen = 200) {
    if (typeof val !== "string") {
        throw new https_1.HttpsError("invalid-argument", `${field} must be a string.`);
    }
    const trimmed = val.trim();
    if (trimmed.length === 0 || trimmed.length > maxLen) {
        throw new https_1.HttpsError("invalid-argument", `${field} must be 1..${maxLen} characters.`);
    }
    return trimmed;
}
function requirePositiveIntPaisa(val, field) {
    if (typeof val !== "number" || !Number.isInteger(val) || val <= 0) {
        throw new https_1.HttpsError("invalid-argument", `${field} must be a positive integer (paisa).`);
    }
    return val;
}
function requireNonNegativeIntPaisa(val, field) {
    if (typeof val !== "number" || !Number.isInteger(val) || val < 0) {
        throw new https_1.HttpsError("invalid-argument", `${field} must be a non-negative integer (paisa).`);
    }
    return val;
}
async function writeServerAuditLog(actor, action, module, recordId, reason) {
    const db = getErpDb();
    await db.collection("audit_logs").doc().set({
        actorUid: actor.uid,
        actorEmail: actor.email || "system@itfiinstitute.com",
        action: action.slice(0, 80),
        module: module.slice(0, 60),
        recordId: recordId.slice(0, 128),
        reason: reason.slice(0, 300),
        source: "CLOUD_FUNCTION",
        createdAt: firestore_1.FieldValue.serverTimestamp(),
    });
}
//# sourceMappingURL=validation.js.map
"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.setUserRoleAndStatus = exports.syncOwnCustomClaims = void 0;
const auth_1 = require("firebase-admin/auth");
const firestore_1 = require("firebase-admin/firestore");
const https_1 = require("firebase-functions/v2/https");
const validation_1 = require("./validation");
const VALID_ROLES = new Set([
    "SUPER_ADMIN",
    "ADMIN",
    "HR_MANAGER",
    "ACCOUNTANT",
    "RECEPTIONIST",
    "TEACHER",
    "STAFF",
    "CUSTOM",
    "PENDING",
]);
const VALID_STATUSES = new Set(["ACTIVE", "PENDING_APPROVAL", "DEACTIVATED"]);
/**
 * Bootstraps custom claims for the verified owner (`shaban635227@gmail.com`).
 * Non-owners cannot elevate their own role; this only mirrors their authoritative Firestore doc.
 */
exports.syncOwnCustomClaims = (0, https_1.onCall)({ region: "asia-southeast1" }, async (request) => {
    const authInfo = (0, validation_1.requireAuth)(request);
    const db = (0, validation_1.getErpDb)();
    if (authInfo.email.toLowerCase() === validation_1.OWNER_EMAIL && authInfo.emailVerified) {
        await (0, auth_1.getAuth)().setCustomUserClaims(authInfo.uid, {
            role: "SUPER_ADMIN",
            active: true,
        });
        await db.collection("admins").doc(authInfo.uid).set({
            uid: authInfo.uid,
            email: authInfo.email,
            createdAt: firestore_1.FieldValue.serverTimestamp(),
        }, { merge: true });
        return { role: "SUPER_ADMIN", active: true };
    }
    const userSnap = await db.collection("users").doc(authInfo.uid).get();
    if (!userSnap.exists) {
        await (0, auth_1.getAuth)().setCustomUserClaims(authInfo.uid, { role: "PENDING", active: false });
        return { role: "PENDING", active: false };
    }
    const data = userSnap.data() ?? {};
    const role = String(data.role ?? "PENDING");
    const active = String(data.accountStatus ?? "PENDING_APPROVAL") === "ACTIVE" && role !== "PENDING";
    await (0, auth_1.getAuth)().setCustomUserClaims(authInfo.uid, { role, active });
    return { role, active };
});
/**
 * Admin/Owner action: assigns role, activation status, granular permissions,
 * updates Firebase Auth custom claims, revokes refresh tokens on suspension,
 * and logs an immutable audit entry.
 */
exports.setUserRoleAndStatus = (0, https_1.onCall)({ region: "asia-southeast1" }, async (request) => {
    const actor = await (0, validation_1.assertRole)(request, ["SUPER_ADMIN", "OWNER", "ADMIN"]);
    const body = (request.data ?? {});
    const targetUid = (0, validation_1.requireNonEmptyString)(body.targetUid, "targetUid", 128);
    const role = (0, validation_1.requireNonEmptyString)(body.role, "role", 40);
    const accountStatus = (0, validation_1.requireNonEmptyString)(body.accountStatus, "accountStatus", 30);
    const reason = (0, validation_1.requireNonEmptyString)(body.reason, "reason", 250);
    const rawPerms = Array.isArray(body.permissions) ? body.permissions : [];
    const permissions = rawPerms.filter((p) => typeof p === "string").slice(0, 60);
    if (!VALID_ROLES.has(role)) {
        throw new https_1.HttpsError("invalid-argument", `Unsupported role: ${role}`);
    }
    if (!VALID_STATUSES.has(accountStatus)) {
        throw new https_1.HttpsError("invalid-argument", `Unsupported accountStatus: ${accountStatus}`);
    }
    if (role === "SUPER_ADMIN" && !actor.isOwner) {
        throw new https_1.HttpsError("permission-denied", "Only the Super Admin Owner may grant SUPER_ADMIN.");
    }
    const db = (0, validation_1.getErpDb)();
    const userRef = db.collection("users").doc(targetUid);
    const snap = await userRef.get();
    if (!snap.exists) {
        throw new https_1.HttpsError("not-found", "Target user profile does not exist.");
    }
    await userRef.update({
        role,
        accountStatus,
        permissions: role === "PENDING" ? [] : permissions,
        updatedAt: firestore_1.FieldValue.serverTimestamp(),
    });
    const active = accountStatus === "ACTIVE" && role !== "PENDING";
    await (0, auth_1.getAuth)().setCustomUserClaims(targetUid, { role, active });
    if (!active) {
        await (0, auth_1.getAuth)().revokeRefreshTokens(targetUid);
    }
    await (0, validation_1.writeServerAuditLog)(actor, "SERVER_SET_USER_ACCESS", "RBAC", targetUid, `${reason} (role=${role}, status=${accountStatus})`);
    return { ok: true, targetUid, role, accountStatus, active };
});
//# sourceMappingURL=authAdmin.js.map
import { getAuth } from "firebase-admin/auth";
import { FieldValue } from "firebase-admin/firestore";
import { onCall, HttpsError } from "firebase-functions/v2/https";
import {
  assertRole,
  getErpDb,
  requireNonEmptyString,
  writeServerAuditLog,
  OWNER_EMAIL,
  requireAuth,
} from "./validation";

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
export const syncOwnCustomClaims = onCall({ region: "asia-southeast1" }, async (request) => {
  const authInfo = requireAuth(request);
  const db = getErpDb();

  if (authInfo.email.toLowerCase() === OWNER_EMAIL && authInfo.emailVerified) {
    await getAuth().setCustomUserClaims(authInfo.uid, {
      role: "SUPER_ADMIN",
      active: true,
    });
    await db.collection("admins").doc(authInfo.uid).set(
      {
        uid: authInfo.uid,
        email: authInfo.email,
        createdAt: FieldValue.serverTimestamp(),
      },
      { merge: true },
    );
    return { role: "SUPER_ADMIN", active: true };
  }

  const userSnap = await db.collection("users").doc(authInfo.uid).get();
  if (!userSnap.exists) {
    await getAuth().setCustomUserClaims(authInfo.uid, { role: "PENDING", active: false });
    return { role: "PENDING", active: false };
  }
  const data = userSnap.data() ?? {};
  const role = String(data.role ?? "PENDING");
  const active = String(data.accountStatus ?? "PENDING_APPROVAL") === "ACTIVE" && role !== "PENDING";
  await getAuth().setCustomUserClaims(authInfo.uid, { role, active });
  return { role, active };
});

/**
 * Admin/Owner action: assigns role, activation status, granular permissions,
 * updates Firebase Auth custom claims, revokes refresh tokens on suspension,
 * and logs an immutable audit entry.
 */
export const setUserRoleAndStatus = onCall({ region: "asia-southeast1" }, async (request) => {
  const actor = await assertRole(request, ["SUPER_ADMIN", "OWNER", "ADMIN"]);
  const body = (request.data ?? {}) as Record<string, unknown>;

  const targetUid = requireNonEmptyString(body.targetUid, "targetUid", 128);
  const role = requireNonEmptyString(body.role, "role", 40);
  const accountStatus = requireNonEmptyString(body.accountStatus, "accountStatus", 30);
  const reason = requireNonEmptyString(body.reason, "reason", 250);
  const rawPerms = Array.isArray(body.permissions) ? body.permissions : [];
  const permissions = rawPerms.filter((p): p is string => typeof p === "string").slice(0, 60);

  if (!VALID_ROLES.has(role)) {
    throw new HttpsError("invalid-argument", `Unsupported role: ${role}`);
  }
  if (!VALID_STATUSES.has(accountStatus)) {
    throw new HttpsError("invalid-argument", `Unsupported accountStatus: ${accountStatus}`);
  }
  if (role === "SUPER_ADMIN" && !actor.isOwner) {
    throw new HttpsError("permission-denied", "Only the Super Admin Owner may grant SUPER_ADMIN.");
  }

  const db = getErpDb();
  const userRef = db.collection("users").doc(targetUid);
  const snap = await userRef.get();
  if (!snap.exists) {
    throw new HttpsError("not-found", "Target user profile does not exist.");
  }

  await userRef.update({
    role,
    accountStatus,
    permissions: role === "PENDING" ? [] : permissions,
    updatedAt: FieldValue.serverTimestamp(),
  });

  const active = accountStatus === "ACTIVE" && role !== "PENDING";
  await getAuth().setCustomUserClaims(targetUid, { role, active });
  if (!active) {
    await getAuth().revokeRefreshTokens(targetUid);
  }

  await writeServerAuditLog(
    actor,
    "SERVER_SET_USER_ACCESS",
    "RBAC",
    targetUid,
    `${reason} (role=${role}, status=${accountStatus})`,
  );

  return { ok: true, targetUid, role, accountStatus, active };
});

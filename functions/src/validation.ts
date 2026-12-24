import { getFirestore, FieldValue } from "firebase-admin/firestore";
import { HttpsError, CallableRequest } from "firebase-functions/v2/https";

export const DATABASE_ID = "ai-studio-android-itfiinst-061e14a6-789b-4b62-9730-771e2c3cc71d";
export const OWNER_EMAIL = "shaban635227@gmail.com";

export function getErpDb() {
  return getFirestore(DATABASE_ID);
}

export type ErpRole =
  | "SUPER_ADMIN"
  | "OWNER"
  | "ADMIN"
  | "HR_MANAGER"
  | "ACCOUNTANT"
  | "RECEPTIONIST"
  | "TEACHER"
  | "TRAINER"
  | "STAFF"
  | "CUSTOM"
  | "PENDING";

export interface AuthenticatedContext {
  uid: string;
  email: string;
  role: ErpRole;
  isOwner: boolean;
}

export function requireAuth(request: CallableRequest<unknown>): { uid: string; email: string; emailVerified: boolean } {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Sign-in is required to perform this action.");
  }
  return {
    uid: request.auth.uid,
    email: String(request.auth.token.email ?? ""),
    emailVerified: request.auth.token.email_verified === true,
  };
}

export async function assertRole(
  request: CallableRequest<unknown>,
  allowedRoles: ErpRole[],
): Promise<AuthenticatedContext> {
  const authInfo = requireAuth(request);
  const isBootstrappedOwner =
    authInfo.email.toLowerCase() === OWNER_EMAIL && authInfo.emailVerified;

  if (isBootstrappedOwner) {
    return { uid: authInfo.uid, email: authInfo.email, role: "SUPER_ADMIN", isOwner: true };
  }

  const db = getErpDb();
  const userSnap = await db.collection("users").doc(authInfo.uid).get();
  if (!userSnap.exists) {
    throw new HttpsError("permission-denied", "User account profile not found.");
  }
  const data = userSnap.data() ?? {};
  const role = String(data.role ?? "PENDING") as ErpRole;
  const accountStatus = String(data.accountStatus ?? "PENDING_APPROVAL");

  if (accountStatus !== "ACTIVE" || role === "PENDING") {
    throw new HttpsError("permission-denied", "Account is not active or is awaiting approval.");
  }
  if (!allowedRoles.includes(role)) {
    throw new HttpsError("permission-denied", `Role '${role}' is not authorized for this operation.`);
  }
  return { uid: authInfo.uid, email: authInfo.email, role, isOwner: role === "SUPER_ADMIN" || role === "OWNER" };
}

export function requireNonEmptyString(val: unknown, field: string, maxLen = 200): string {
  if (typeof val !== "string") {
    throw new HttpsError("invalid-argument", `${field} must be a string.`);
  }
  const trimmed = val.trim();
  if (trimmed.length === 0 || trimmed.length > maxLen) {
    throw new HttpsError("invalid-argument", `${field} must be 1..${maxLen} characters.`);
  }
  return trimmed;
}

export function requirePositiveIntPaisa(val: unknown, field: string): number {
  if (typeof val !== "number" || !Number.isInteger(val) || val <= 0) {
    throw new HttpsError("invalid-argument", `${field} must be a positive integer (paisa).`);
  }
  return val;
}

export function requireNonNegativeIntPaisa(val: unknown, field: string): number {
  if (typeof val !== "number" || !Number.isInteger(val) || val < 0) {
    throw new HttpsError("invalid-argument", `${field} must be a non-negative integer (paisa).`);
  }
  return val;
}

export async function writeServerAuditLog(
  actor: AuthenticatedContext,
  action: string,
  module: string,
  recordId: string,
  reason: string,
): Promise<void> {
  const db = getErpDb();
  await db.collection("audit_logs").doc().set({
    actorUid: actor.uid,
    actorEmail: actor.email || "system@itfiinstitute.com",
    action: action.slice(0, 80),
    module: module.slice(0, 60),
    recordId: recordId.slice(0, 128),
    reason: reason.slice(0, 300),
    source: "CLOUD_FUNCTION",
    createdAt: FieldValue.serverTimestamp(),
  });
}

package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.core.InstituteConstants
import com.example.core.OperationType
import com.example.core.PermissionEngine
import com.example.core.handleFirestoreError
import com.example.domain.AccountStatus
import com.example.domain.ErpRole
import com.example.domain.UserAccountDto
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Factory resolving the named Firestore database ID from firebase_applet_config.xml.
 * NEVER uses parameterless FirebaseFirestore.getInstance() or Firebase.firestore.
 */
object ItfiFirestoreProvider {
    fun getDatabase(context: Context): FirebaseFirestore =
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        )
}

/**
 * Manages authenticated user profiles, owner bootstrap, RBAC role assignments,
 * account activation/suspension, and append-only security audit logs in Firestore.
 */
class UserAccountRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(ItfiFirestoreProvider.getDatabase(context))

    private val auth get() = Firebase.auth

    private fun requireUser(): FirebaseUser =
        auth.currentUser ?: throw IllegalStateException("Authentication required.")

    /**
     * Ensures `/users/{uid}` exists for the currently signed-in user.
     * - Verified owner (`shaban635227@gmail.com`, email_verified=true) is bootstrapped as SUPER_ADMIN + `/admins/{uid}`.
     * - All other new users are strictly created as PENDING / PENDING_APPROVAL with empty permissions.
     */
    suspend fun ensureUserProfile(user: FirebaseUser): Result<UserAccountDto> {
        val docPath = "users/${user.uid}"
        return try {
            val userRef = db.collection("users").document(user.uid)
            val snap = userRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserAccountDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null) return Result.success(existing)
            }

            val isVerifiedOwner = PermissionEngine.isVerifiedOwnerEmail(user.email, user.isEmailVerified)
            val role = if (isVerifiedOwner) ErpRole.SUPER_ADMIN else ErpRole.PENDING
            val status = if (isVerifiedOwner) AccountStatus.ACTIVE else AccountStatus.PENDING_APPROVAL
            val perms = if (isVerifiedOwner) PermissionEngine.defaultPermissionsForRole(ErpRole.SUPER_ADMIN) else emptyList()
            val email = user.email?.takeIf { it.isNotBlank() } ?: "unknown@itfiinstitute.com"
            val displayName = (user.displayName?.takeIf { it.isNotBlank() }
                ?: if (isVerifiedOwner) InstituteConstants.OWNER_BOOTSTRAP_NAME else email.substringBefore("@"))
                .take(120)

            val payload = mapOf(
                "uid" to user.uid,
                "email" to email,
                "displayName" to displayName,
                "phone" to (user.phoneNumber ?: "").take(30),
                "department" to if (isVerifiedOwner) "Executive Administration" else "",
                "employeeId" to "",
                "role" to role.name,
                "accountStatus" to status.name,
                "permissions" to perms,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            userRef.set(payload).await()

            if (isVerifiedOwner) {
                runCatching {
                    db.collection("admins").document(user.uid).set(
                        mapOf(
                            "uid" to user.uid,
                            "email" to email,
                            "createdAt" to FieldValue.serverTimestamp(),
                        ),
                    ).await()
                }
            }

            writeSecurityAuditLog(
                actorUid = user.uid,
                actorEmail = email,
                action = if (isVerifiedOwner) "BOOTSTRAP_OWNER" else "REQUEST_ACCESS",
                module = "AUTH",
                recordId = user.uid,
                reason = if (isVerifiedOwner) "Verified owner bootstrap" else "New user awaiting approval",
            )

            Result.success(
                UserAccountDto(
                    id = user.uid,
                    uid = user.uid,
                    email = email,
                    displayName = displayName,
                    role = role.name,
                    accountStatus = status.name,
                    permissions = perms,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeCurrentUserProfile(uid: String): Flow<UserAccountDto?> = flow {
        if (uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserAccountDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fse = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fse == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fse ?: error, OperationType.GET, path)
                    }
                    throw error
                },
        )
    }

    fun observeAllUsers(currentUid: String): Flow<List<UserAccountDto>> = flow {
        if (currentUid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserAccountDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayName.lowercase() }
                }
                .catch { error ->
                    val fse = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fse == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == currentUid) {
                        handleFirestoreError(fse ?: error, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun updateUserRoleAndAccess(
        targetUser: UserAccountDto,
        newRole: ErpRole,
        newStatus: AccountStatus,
        newPermissions: List<String>,
        reason: String,
    ): Result<Unit> {
        val docPath = "users/${targetUser.uid}"
        return try {
            val actor = requireUser()
            val cleanPerms = if (newRole == ErpRole.PENDING) emptyList() else newPermissions.distinct().take(60)
            db.collection("users").document(targetUser.uid).update(
                mapOf(
                    "role" to newRole.name,
                    "accountStatus" to newStatus.name,
                    "permissions" to cleanPerms,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()

            writeSecurityAuditLog(
                actorUid = actor.uid,
                actorEmail = actor.email ?: "admin@itfiinstitute.com",
                action = "UPDATE_USER_ACCESS",
                module = "RBAC",
                recordId = targetUser.uid,
                reason = "$reason -> role=${newRole.name}, status=${newStatus.name}".take(300),
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun writeSecurityAuditLog(
        actorUid: String,
        actorEmail: String,
        action: String,
        module: String,
        recordId: String,
        reason: String,
    ) {
        runCatching {
            db.collection("audit_logs").document().set(
                mapOf(
                    "actorUid" to actorUid,
                    "actorEmail" to actorEmail.take(160),
                    "action" to action.take(80),
                    "module" to module.take(60),
                    "recordId" to recordId.take(128),
                    "reason" to reason.take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        }.onFailure { e ->
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.CREATE, "audit_logs")
        }
    }
}

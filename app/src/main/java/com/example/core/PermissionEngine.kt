package com.example.core

import com.example.domain.AccountStatus
import com.example.domain.ErpDestination
import com.example.domain.ErpRole
import com.example.domain.PermissionAction
import com.example.domain.UserAccountDto

/**
 * Centralized Role-Based Access Control (RBAC) & granular permission evaluator.
 * Mirrors firestore.rules role checks on the client. Backend security rules and
 * Cloud Functions remain the authoritative enforcement boundary.
 */
object PermissionEngine {

    fun isVerifiedOwnerEmail(email: String?, emailVerified: Boolean): Boolean =
        emailVerified && email?.trim()?.equals(InstituteConstants.OWNER_BOOTSTRAP_EMAIL, ignoreCase = true) == true

    fun defaultPermissionsForRole(role: ErpRole): List<String> = when (role) {
        ErpRole.SUPER_ADMIN -> listOf(PermissionAction.ALL.code)
        ErpRole.ADMIN -> listOf(
            PermissionAction.VIEW.code,
            PermissionAction.CREATE.code,
            PermissionAction.EDIT.code,
            PermissionAction.APPROVE.code,
            PermissionAction.VERIFY.code,
            PermissionAction.EXPORT.code,
            PermissionAction.ARCHIVE.code,
        )
        ErpRole.HR_MANAGER -> listOf(
            PermissionAction.VIEW.code,
            PermissionAction.CREATE.code,
            PermissionAction.EDIT.code,
            PermissionAction.APPROVE.code,
            PermissionAction.EXPORT.code,
        )
        ErpRole.ACCOUNTANT -> listOf(
            PermissionAction.VIEW.code,
            PermissionAction.CREATE.code,
            PermissionAction.EDIT.code,
            PermissionAction.VERIFY.code,
            PermissionAction.EXPORT.code,
        )
        ErpRole.RECEPTIONIST -> listOf(
            PermissionAction.VIEW.code,
            PermissionAction.CREATE.code,
            PermissionAction.EDIT.code,
        )
        ErpRole.TEACHER -> listOf(
            PermissionAction.VIEW.code,
            PermissionAction.CREATE.code,
            PermissionAction.EDIT.code,
        )
        ErpRole.STAFF -> listOf(PermissionAction.VIEW.code, PermissionAction.CREATE.code)
        ErpRole.CUSTOM -> listOf(PermissionAction.VIEW.code)
        ErpRole.PENDING -> emptyList()
    }

    fun isActive(account: UserAccountDto?): Boolean =
        account != null &&
            account.parsedStatus == AccountStatus.ACTIVE &&
            account.parsedRole != ErpRole.PENDING

    fun hasPermission(account: UserAccountDto?, action: PermissionAction): Boolean {
        if (!isActive(account)) return false
        val perms = account!!.permissions
        return perms.contains(PermissionAction.ALL.code) ||
            account.parsedRole == ErpRole.SUPER_ADMIN ||
            perms.contains(action.code)
    }

    fun canAccessDestination(account: UserAccountDto?, destination: ErpDestination): Boolean {
        if (!isActive(account)) return false
        val role = account!!.parsedRole
        if (role == ErpRole.SUPER_ADMIN) return true
        return destination.allowedRoles.contains(role)
    }

    fun allowedDestinations(account: UserAccountDto?): List<ErpDestination> {
        if (!isActive(account)) return emptyList()
        return ErpDestination.entries.filter { canAccessDestination(account, it) }
    }

    fun canManageUsers(account: UserAccountDto?): Boolean =
        isActive(account) && account!!.parsedRole.isAdminLevel

    fun canManageFinance(account: UserAccountDto?): Boolean =
        isActive(account) && account!!.parsedRole.isFinanceLevel

    fun canVerifyOrReversePayments(account: UserAccountDto?): Boolean =
        isActive(account) && account!!.parsedRole.isFinanceLevel &&
            (hasPermission(account, PermissionAction.VERIFY) || account.parsedRole.isAdminLevel)

    fun canManageHr(account: UserAccountDto?): Boolean =
        isActive(account) && account!!.parsedRole.isHrLevel

    fun canManageAcademics(account: UserAccountDto?): Boolean =
        isActive(account) && account!!.parsedRole in setOf(
            ErpRole.SUPER_ADMIN,
            ErpRole.ADMIN,
            ErpRole.RECEPTIONIST,
            ErpRole.TEACHER,
        )
}

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.InstituteConstants
import com.example.core.PermissionEngine
import com.example.domain.AccountStatus
import com.example.domain.ErpRole
import com.example.domain.PermissionAction
import com.example.domain.UserAccountDto
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ItfiBrandCrest
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalItfiColors

/**
 * Branded Enterprise Sign-In Gate using Jetpack Credential Manager (Google Sign-In).
 * Email/Password auth requires optional manual enablement in Firebase Console; see docs/DEPLOYMENT.md.
 */
@Composable
fun ItfiSignInScreen(
    isLoading: Boolean,
    errorMessage: String?,
    onGoogleSignInClick: () -> Unit,
    onRetryClearError: () -> Unit,
) {
    val colors = LocalItfiColors.current
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                ItfiBrandCrest(sizeDp = 88)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = InstituteConstants.INSTITUTE_NAME,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = InstituteConstants.TAGLINE,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Enterprise ERP & Staff Management",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Authorized Staff Sign-In",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            )
                        }
                        Text(
                            text = "Sign in with your verified Google account. New staff accounts remain pending until approved by the Super Administrator.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        if (!errorMessage.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.dangerContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        tint = colors.danger,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Sign-in could not complete",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = colors.onDangerContainer,
                                        )
                                        Text(
                                            text = errorMessage,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onDangerContainer,
                                        )
                                    }
                                    TextButton(onClick = onRetryClearError) {
                                        Text("Dismiss")
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = onGoogleSignInClick,
                            enabled = !isLoading,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("google_sign_in_button"),
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp,
                                )
                                Spacer(modifier = Modifier.size(10.dp))
                                Text("Signing in…")
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Shield,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text("Sign in with Google", style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            text = "Owner bootstrap: verified owner account (${InstituteConstants.OWNER_BOOTSTRAP_EMAIL}) receives Super Administrator access automatically.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Text(
                    text = "${InstituteConstants.ADDRESS}\n${InstituteConstants.PHONE} · ${InstituteConstants.EMAIL}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
fun AccountStatusGateScreen(
    account: UserAccountDto?,
    isDeactivated: Boolean,
    errorMessage: String?,
    onRefresh: () -> Unit,
    onSignOut: () -> Unit,
) {
    val colors = LocalItfiColors.current
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    ItfiBrandCrest(sizeDp = 56)
                    Icon(
                        imageVector = if (isDeactivated) Icons.Outlined.Block else Icons.Outlined.HourglassTop,
                        contentDescription = null,
                        tint = if (isDeactivated) colors.danger else colors.warning,
                        modifier = Modifier.size(44.dp),
                    )
                    Text(
                        text = if (isDeactivated) "Account Suspended" else "Approval Pending",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = if (isDeactivated) {
                            "Your ERP access has been deactivated by an institute administrator. Contact ${InstituteConstants.PHONE} or ${InstituteConstants.EMAIL} for assistance."
                        } else {
                            "Your account (${account?.email ?: ""}) is verified and awaiting role assignment from the ITFI Super Administrator. Once approved, tap Refresh Status."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    if (!errorMessage.isNullOrBlank()) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.danger,
                            textAlign = TextAlign.Center,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("gate_sign_out_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Sign Out")
                        }
                        Button(
                            onClick = onRefresh,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("gate_refresh_button"),
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Refresh")
                        }
                    }
                }
            }
        }
    }
}

/**
 * RBAC User Account & Granular Permissions Management Screen (Owner / Admin only).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UserAccountsAndPermissionsScreen(
    users: List<UserAccountDto>,
    currentAccount: UserAccountDto?,
    isBusy: Boolean,
    onUpdateAccess: (UserAccountDto, ErpRole, AccountStatus, List<String>, String) -> Unit,
) {
    val colors = LocalItfiColors.current
    var editingUser by remember { mutableStateOf<UserAccountDto?>(null) }
    val canManage = PermissionEngine.canManageUsers(currentAccount)

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "User Accounts & RBAC",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = "${users.size} accounts · ${users.count { it.parsedStatus == AccountStatus.PENDING_APPROVAL }} awaiting approval",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        if (users.isEmpty()) {
            EmptyStatePanel(
                icon = Icons.Outlined.AdminPanelSettings,
                title = "No Cloud User Accounts Loaded",
                message = "Signed-in staff accounts will appear here when connected to Cloud Firestore.",
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(users, key = { it.uid.ifBlank { it.id } }) { user ->
                    val statusColor = when (user.parsedStatus) {
                        AccountStatus.ACTIVE -> colors.successContainer to colors.onSuccessContainer
                        AccountStatus.PENDING_APPROVAL -> colors.warningContainer to colors.onWarningContainer
                        AccountStatus.DEACTIVATED -> colors.dangerContainer to colors.onDangerContainer
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth().testTag("user_card_${user.uid}"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = user.displayName.ifBlank { "Unnamed Staff" },
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    )
                                    Text(
                                        text = user.email,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                StatusBadge(
                                    label = user.parsedStatus.label.uppercase(),
                                    containerColor = statusColor.first,
                                    contentColor = statusColor.second,
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                StatusBadge(
                                    label = user.parsedRole.badge,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                user.permissions.take(5).forEach { perm ->
                                    StatusBadge(
                                        label = perm,
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (canManage && user.uid != currentAccount?.uid) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                ) {
                                    if (user.parsedStatus == AccountStatus.PENDING_APPROVAL) {
                                        TextButton(
                                            onClick = { editingUser = user },
                                            enabled = !isBusy,
                                            modifier = Modifier.testTag("approve_user_${user.uid}"),
                                        ) {
                                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.size(6.dp))
                                            Text("Review & Approve")
                                        }
                                    } else {
                                        TextButton(
                                            onClick = { editingUser = user },
                                            enabled = !isBusy,
                                            modifier = Modifier.testTag("edit_user_${user.uid}"),
                                        ) {
                                            Text("Manage Role & Permissions")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingUser?.let { target ->
        EditUserAccessDialog(
            target = target,
            isSuperAdminActor = currentAccount?.parsedRole == ErpRole.SUPER_ADMIN,
            onDismiss = { editingUser = null },
            onSave = { role, status, perms, reason ->
                onUpdateAccess(target, role, status, perms, reason)
                editingUser = null
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditUserAccessDialog(
    target: UserAccountDto,
    isSuperAdminActor: Boolean,
    onDismiss: () -> Unit,
    onSave: (ErpRole, AccountStatus, List<String>, String) -> Unit,
) {
    val assignableRoles = remember(isSuperAdminActor) {
        ErpRole.entries.filter { it != ErpRole.SUPER_ADMIN || isSuperAdminActor }
    }
    var selectedRole by remember(target) {
        mutableStateOf(if (target.parsedRole == ErpRole.PENDING) ErpRole.TEACHER else target.parsedRole)
    }
    var selectedStatus by remember(target) {
        mutableStateOf(
            if (target.parsedStatus == AccountStatus.PENDING_APPROVAL) AccountStatus.ACTIVE else target.parsedStatus,
        )
    }
    val selectedPerms = remember(target) {
        mutableStateListOf<String>().apply {
            addAll(target.permissions.ifEmpty { PermissionEngine.defaultPermissionsForRole(selectedRole) })
        }
    }
    var reason by remember { mutableStateOf("Admin role & access update") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manage Access: ${target.displayName}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(target.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Account Status", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AccountStatus.entries.forEach { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = st },
                            label = { Text(st.label) },
                        )
                    }
                }
                Text("Assigned Role", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    assignableRoles.forEach { role ->
                        FilterChip(
                            selected = selectedRole == role,
                            onClick = {
                                selectedRole = role
                                selectedPerms.clear()
                                selectedPerms.addAll(PermissionEngine.defaultPermissionsForRole(role))
                            },
                            label = { Text(role.badge) },
                        )
                    }
                }
                Text("Granular Permissions", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PermissionAction.entries.forEach { perm ->
                        val checked = selectedPerms.contains(perm.code)
                        FilterChip(
                            selected = checked,
                            onClick = {
                                if (checked) selectedPerms.remove(perm.code) else selectedPerms.add(perm.code)
                            },
                            label = { Text(perm.code) },
                        )
                    }
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Audit Reason") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedRole, selectedStatus, selectedPerms.toList(), reason.ifBlank { "Access updated" }) },
                colors = if (selectedStatus == AccountStatus.DEACTIVATED) {
                    ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                } else ButtonDefaults.buttonColors(),
            ) {
                Text("Save Access")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.ErpDates
import com.example.domain.EmployeeDto
import com.example.domain.LeaveRequestDto
import com.example.domain.LeaveType
import com.example.domain.UserAccountDto
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ItfiCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalItfiColors

@Composable
fun LeaveManagementLiveScreen(
    currentAccount: UserAccountDto,
    myEmployee: EmployeeDto?,
    leaves: List<LeaveRequestDto>,
    isHrOrAdmin: Boolean,
    isBusy: Boolean,
    onSubmitLeave: (String, String, String, LeaveType, String, String, String) -> Unit,
    onReviewLeave: (LeaveRequestDto, Boolean, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showApplyDialog by remember { mutableStateOf(false) }
    val colors = LocalItfiColors.current

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showApplyDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Apply for leave")
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding).widthIn(max = 880.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { SectionHeader(title = "Leave Requests (${leaves.size})") }
            if (leaves.isEmpty()) {
                item { EmptyStatePanel(Icons.Outlined.EventBusy, "No Leave Requests", "Tap + to submit a casual, sick, annual, or emergency leave request.") }
            } else {
                items(leaves, key = { it.id }) { req ->
                    val (bg, fg) = when (req.status) {
                        "APPROVED" -> colors.successContainer to colors.onSuccessContainer
                        "REJECTED" -> colors.dangerContainer to colors.onDangerContainer
                        else -> colors.warningContainer to colors.onWarningContainer
                    }
                    ItfiCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(req.employeeName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                StatusBadge(req.status, bg, fg)
                            }
                            Text("${LeaveType.fromRaw(req.leaveType).label} • ${req.startDate} to ${req.endDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            Text(req.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (req.reviewRemarks.isNotBlank()) {
                                Text("Admin Note: ${req.reviewRemarks}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (isHrOrAdmin && req.status == "PENDING") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { onReviewLeave(req, true, "Approved") }, enabled = !isBusy, modifier = Modifier.weight(1f)) { Text("Approve") }
                                    OutlinedButton(onClick = { onReviewLeave(req, false, "Declined") }, enabled = !isBusy, modifier = Modifier.weight(1f)) { Text("Reject") }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (showApplyDialog) {
        var leaveType by remember { mutableStateOf(LeaveType.CASUAL) }
        var startDate by remember { mutableStateOf(ErpDates.todayIso()) }
        var endDate by remember { mutableStateOf(ErpDates.todayIso()) }
        var reason by remember { mutableStateOf("") }
        var expanded by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showApplyDialog = false },
            title = { Text("Submit Leave Request") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column {
                        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) { Text("Type: ${leaveType.label}") }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            LeaveType.entries.forEach { t -> DropdownMenuItem(text = { Text(t.label) }, onClick = { leaveType = t; expanded = false }) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = startDate, onValueChange = { startDate = it }, label = { Text("From") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = endDate, onValueChange = { endDate = it }, label = { Text("To") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSubmitLeave(
                        myEmployee?.id ?: currentAccount.uid,
                        myEmployee?.fullName ?: currentAccount.displayName,
                        myEmployee?.department ?: currentAccount.department.ifBlank { "General" },
                        leaveType, startDate, endDate, reason,
                    )
                    showApplyDialog = false
                }) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { showApplyDialog = false }) { Text("Cancel") } },
        )
    }
}

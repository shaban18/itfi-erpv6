package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.ErpDates
import com.example.core.ErpMoney
import com.example.domain.EmployeeDto
import com.example.domain.ErpRole
import com.example.domain.LeaveRequestDto
import com.example.domain.PayrollRecordDto
import com.example.domain.StaffAttendanceDto
import com.example.domain.StaffAttendanceStatus
import com.example.domain.UserAccountDto
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.InitialAvatar
import com.example.ui.components.ItfiCard
import com.example.ui.components.ItfiSearchBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalItfiColors
import com.example.ui.theme.MonoFontFamily

@Composable
fun StaffManagementLiveScreen(
    employees: List<EmployeeDto>,
    users: List<UserAccountDto>,
    attendance: List<StaffAttendanceDto>,
    leaves: List<LeaveRequestDto>,
    payroll: List<PayrollRecordDto>,
    canManage: Boolean,
    isBusy: Boolean,
    onSaveEmployee: (
        existingId: String?, code: String, fullName: String, email: String, phone: String,
        role: ErpRole, department: String, designation: String, qualification: String,
        joiningDate: String, assignedCourses: String, assignedBatches: String,
        salaryPaisa: Long, status: String, linkedAuthUid: String,
    ) -> Unit,
    onSetStatus: (EmployeeDto, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("ALL") }
    var editing by remember { mutableStateOf<EmployeeDto?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var viewing by remember { mutableStateOf<EmployeeDto?>(null) }
    val colors = LocalItfiColors.current

    val filtered = remember(employees, query, filter) {
        employees.filter { emp ->
            val matchesFilter = when (filter) {
                "TEACHERS" -> emp.parsedRole == ErpRole.TEACHER
                "STAFF" -> emp.parsedRole != ErpRole.TEACHER
                "ACTIVE" -> emp.isActive
                "INACTIVE" -> !emp.isActive
                else -> true
            }
            val matchesQuery = query.isBlank() ||
                emp.fullName.contains(query, true) ||
                emp.employeeCode.contains(query, true) ||
                emp.department.contains(query, true) ||
                emp.email.contains(query, true)
            matchesFilter && matchesQuery
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            if (canManage) {
                FloatingActionButton(
                    onClick = { showCreate = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_employee_fab"),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add employee")
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .widthIn(max = 920.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                ItfiSearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Search teacher, code, department, email",
                    testTag = "staff_search_input",
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("ALL" to "All (${employees.size})", "TEACHERS" to "Teachers", "STAFF" to "Admin/Staff", "ACTIVE" to "Active", "INACTIVE" to "Inactive").forEach { (key, label) ->
                        FilterChip(
                            selected = filter == key,
                            onClick = { filter = key },
                            label = { Text(label) },
                        )
                    }
                }
            }
            item {
                SectionHeader(title = "Staff Directory (${filtered.size})")
            }
            if (filtered.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Outlined.Badge,
                        title = "No Staff Records Found",
                        message = if (canManage) "Tap + to add teachers, trainers, or administrative staff to the local ERP database." else "No matching employee profile found.",
                    )
                }
            } else {
                items(filtered, key = { it.id }) { emp ->
                    ItfiCard(modifier = Modifier.fillMaxWidth(), onClick = { viewing = emp }) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            InitialAvatar(
                                name = emp.fullName,
                                backgroundColor = if (emp.isActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (emp.isActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(emp.fullName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                Text(
                                    "${emp.employeeCode} • ${emp.designation.ifBlank { emp.parsedRole.displayName }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    "${emp.department.ifBlank { "General" }} • ${emp.phone}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusBadge(
                                        label = emp.parsedRole.badge,
                                        containerColor = colors.infoContainer,
                                        contentColor = colors.onInfoContainer,
                                    )
                                    StatusBadge(
                                        label = emp.employmentStatus,
                                        containerColor = if (emp.isActive) colors.successContainer else colors.dangerContainer,
                                        contentColor = if (emp.isActive) colors.onSuccessContainer else colors.onDangerContainer,
                                    )
                                    if (emp.monthlySalaryPaisa > 0L) {
                                        StatusBadge(
                                            label = ErpMoney.formatRs(emp.monthlySalaryPaisa),
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (showCreate || editing != null) {
        EmployeeEditorDialog(
            initial = editing,
            users = users,
            onDismiss = { showCreate = false; editing = null },
            onSave = { code, name, email, phone, role, dept, desig, qual, joinDate, courses, batches, salaryPaisa, status, linkedUid ->
                onSaveEmployee(editing?.id, code, name, email, phone, role, dept, desig, qual, joinDate, courses, batches, salaryPaisa, status, linkedUid)
                showCreate = false
                editing = null
            },
        )
    }

    viewing?.let { emp ->
        val empAtt = attendance.filter { it.employeeId == emp.id }
        val present = empAtt.count { it.parsedStatus == StaffAttendanceStatus.PRESENT || it.parsedStatus == StaffAttendanceStatus.LATE }
        val attPct = if (empAtt.isEmpty()) 0 else (present * 100) / empAtt.size
        val totalHours = ErpDates.formatDurationMinutes(empAtt.sumOf { it.effectiveWorkingMinutes })
        val empLeaves = leaves.count { it.employeeId == emp.id }
        val empPayroll = payroll.filter { it.employeeId == emp.id }.sortedByDescending { it.monthKey }
        AlertDialog(
            onDismissRequest = { viewing = null },
            title = { Text(emp.fullName) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProfileDetailRow("Employee Code", emp.employeeCode)
                    ProfileDetailRow("Role", emp.parsedRole.displayName)
                    ProfileDetailRow("Department", emp.department.ifBlank { "General" })
                    ProfileDetailRow("Qualification", emp.qualification.ifBlank { "—" })
                    ProfileDetailRow("Joining Date", emp.joiningDate.ifBlank { "—" })
                    ProfileDetailRow("Email", emp.email)
                    ProfileDetailRow("Phone", emp.phone)
                    ProfileDetailRow("Assigned Batches", emp.assignedBatches.ifBlank { "—" })
                    ProfileDetailRow("Basic Salary", ErpMoney.formatRs(emp.monthlySalaryPaisa))
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    ProfileDetailRow("Attendance Rate", if (empAtt.isEmpty()) "—" else "$attPct% ($present/${empAtt.size})")
                    ProfileDetailRow("Logged Working Hrs", totalHours)
                    ProfileDetailRow("Leave Requests", "$empLeaves record(s)")
                    if (empPayroll.isNotEmpty()) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Text("Recent Payroll History", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        empPayroll.take(4).forEach { pr ->
                            ProfileDetailRow(
                                "${pr.monthKey} (${pr.status})",
                                ErpMoney.formatRs(pr.netSalaryPaisa),
                            )
                        }
                    }
                    if (canManage) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { editing = emp; viewing = null },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Edit")
                            }
                            OutlinedButton(
                                onClick = {
                                    onSetStatus(emp, if (emp.isActive) "INACTIVE" else "ACTIVE")
                                    viewing = null
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(if (emp.isActive) Icons.Outlined.PersonOff else Icons.Outlined.PersonOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (emp.isActive) "Deactivate" else "Activate")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewing = null }) { Text("Close") }
            },
        )
    }
}

@Composable
private fun ProfileDetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium))
    }
}

@Composable
private fun EmployeeEditorDialog(
    initial: EmployeeDto?,
    users: List<UserAccountDto>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, ErpRole, String, String, String, String, String, String, Long, String, String) -> Unit,
) {
    var code by remember { mutableStateOf(initial?.employeeCode ?: "EMP-${(10..99).random()}") }
    var fullName by remember { mutableStateOf(initial?.fullName ?: "") }
    var email by remember { mutableStateOf(initial?.email ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "03") }
    var department by remember { mutableStateOf(initial?.department ?: "Computer Skills") }
    var designation by remember { mutableStateOf(initial?.designation ?: "Instructor") }
    var qualification by remember { mutableStateOf(initial?.qualification ?: "") }
    var joiningDate by remember { mutableStateOf(initial?.joiningDate ?: ErpDates.todayIso()) }
    var courses by remember { mutableStateOf(initial?.assignedCourses ?: "") }
    var batches by remember { mutableStateOf(initial?.assignedBatches ?: "") }
    var salary by remember { mutableStateOf(initial?.monthlySalaryPaisa?.div(100L)?.toString() ?: "40000") }
    var role by remember { mutableStateOf(initial?.parsedRole ?: ErpRole.TEACHER) }
    var status by remember { mutableStateOf(initial?.employmentStatus ?: "ACTIVE") }
    var linkedUid by remember { mutableStateOf(initial?.linkedAuthUid ?: "") }
    var roleExpanded by remember { mutableStateOf(false) }
    var userExpanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Teacher / Staff" else "Edit Employee") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Code") }, singleLine = true, modifier = Modifier.weight(0.4f))
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.weight(0.6f))
                }
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone (PK)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Column {
                    OutlinedButton(onClick = { roleExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Role: ${role.displayName}")
                    }
                    DropdownMenu(expanded = roleExpanded, onDismissRequest = { roleExpanded = false }) {
                        listOf(ErpRole.TEACHER, ErpRole.ADMIN, ErpRole.HR_MANAGER, ErpRole.ACCOUNTANT, ErpRole.RECEPTIONIST, ErpRole.STAFF).forEach { r ->
                            DropdownMenuItem(text = { Text(r.displayName) }, onClick = { role = r; roleExpanded = false })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = department, onValueChange = { department = it }, label = { Text("Department") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = designation, onValueChange = { designation = it }, label = { Text("Designation") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = qualification, onValueChange = { qualification = it }, label = { Text("Qualification") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = joiningDate, onValueChange = { joiningDate = it }, label = { Text("Joining (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = salary, onValueChange = { salary = it.filter(Char::isDigit) }, label = { Text("Salary (PKR)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = courses, onValueChange = { courses = it }, label = { Text("Assigned Courses") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = batches, onValueChange = { batches = it }, label = { Text("Assigned Batches") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (users.isNotEmpty()) {
                    Column {
                        val linkedUser = users.firstOrNull { it.uid == linkedUid }
                        OutlinedButton(onClick = { userExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("Link Account: ${linkedUser?.email ?: "Optional"}")
                        }
                        DropdownMenu(expanded = userExpanded, onDismissRequest = { userExpanded = false }) {
                            DropdownMenuItem(text = { Text("None") }, onClick = { linkedUid = ""; userExpanded = false })
                            users.forEach { u ->
                                DropdownMenuItem(
                                    text = { Text("${u.displayName} (${u.email})") },
                                    onClick = { linkedUid = u.uid; if (email.isBlank()) email = u.email; userExpanded = false },
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (fullName.trim().length < 2 || !email.contains("@") || phone.trim().length < 7) {
                    error = "Fill valid Name, Email, and Phone."
                } else {
                    val paisa = ErpMoney.parsePaisa(salary) ?: 0L
                    onSave(code, fullName, email, phone, role, department, designation, qualification, joiningDate, courses, batches, paisa, status, linkedUid)
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

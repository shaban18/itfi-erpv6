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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.Batch
import com.example.domain.BusinessRules
import com.example.domain.Student
import com.example.domain.StudentStatus
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.InitialAvatar
import com.example.ui.components.ItfiCard
import com.example.ui.components.ItfiSearchBar
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalItfiColors
import com.example.ui.theme.MonoFontFamily

@Composable
fun StudentsScreen(
    students: List<Student>,
    batches: List<Batch>,
    onRegisterStudent: (fullName: String, guardian: String, phone: String, batchId: String, discount: String) -> String?,
    onCollectFeeForStudent: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<StudentStatus?>(null) }
    var duesOnly by remember { mutableStateOf(false) }
    var selectedStudent by remember { mutableStateOf<Student?>(null) }
    var showRegisterDialog by remember { mutableStateOf(false) }

    val filtered = remember(students, query, statusFilter, duesOnly) {
        students.filter { student ->
            val matchesQuery = query.isBlank() ||
                student.fullName.contains(query, ignoreCase = true) ||
                student.rollNumber.contains(query, ignoreCase = true) ||
                student.batchCode.contains(query, ignoreCase = true) ||
                student.phone.contains(query, ignoreCase = true)
            val matchesStatus = statusFilter == null || student.status == statusFilter
            val matchesDues = !duesOnly || student.balancePaisa > 0L
            matchesQuery && matchesStatus && matchesDues
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showRegisterDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_student_fab"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Register student")
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                ItfiSearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Search name, roll #, phone, or batch",
                    testTag = "student_search_input",
                )
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = statusFilter == null && !duesOnly,
                        onClick = {
                            statusFilter = null
                            duesOnly = false
                        },
                        label = { Text("All (${students.size})") },
                    )
                    FilterChip(
                        selected = duesOnly,
                        onClick = { duesOnly = !duesOnly },
                        label = {
                            Text("Pending Dues (${students.count { it.balancePaisa > 0 }})")
                        },
                    )
                    StudentStatus.entries.forEach { status ->
                        FilterChip(
                            selected = statusFilter == status,
                            onClick = { statusFilter = if (statusFilter == status) null else status },
                            label = { Text(status.label) },
                        )
                    }
                }
            }
            if (filtered.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Outlined.PersonSearch,
                        title = "No matching students",
                        message = "Try clearing your search or status filter.",
                    )
                }
            } else {
                items(filtered, key = { it.id }) { student ->
                    StudentCard(
                        student = student,
                        onClick = { selectedStudent = student },
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    selectedStudent?.let { student ->
        StudentDetailDialog(
            student = student,
            onDismiss = { selectedStudent = null },
            onCollectFee = {
                selectedStudent = null
                onCollectFeeForStudent(student.id)
            },
        )
    }

    if (showRegisterDialog) {
        RegisterStudentDialog(
            batches = batches,
            onDismiss = { showRegisterDialog = false },
            onConfirm = onRegisterStudent,
        )
    }
}

@Composable
private fun StudentCard(
    student: Student,
    onClick: () -> Unit,
) {
    val colors = LocalItfiColors.current
    val statusColors = when (student.status) {
        StudentStatus.ACTIVE -> colors.successContainer to colors.onSuccessContainer
        StudentStatus.GRADUATED -> colors.infoContainer to colors.onInfoContainer
        StudentStatus.PAUSED -> colors.warningContainer to colors.onWarningContainer
        StudentStatus.DROPPED -> colors.dangerContainer to colors.onDangerContainer
    }
    val feeProgress = if (student.netFeePaisa <= 0L) 1f else {
        (student.paidPaisa.toFloat() / student.netFeePaisa.toFloat()).coerceIn(0f, 1f)
    }

    ItfiCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("student_card_${student.rollNumber}"),
        onClick = onClick,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                InitialAvatar(
                    name = student.fullName,
                    backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = student.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${student.rollNumber} • ${student.batchCode}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                StatusBadge(
                    label = student.status.label,
                    containerColor = statusColors.first,
                    contentColor = statusColors.second,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = student.courseTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (student.balancePaisa > 0L) {
                        "Due ${BusinessRules.formatRs(student.balancePaisa)}"
                    } else {
                        "Paid in Full"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = if (student.balancePaisa > 0L) colors.warning else colors.success,
                )
            }
            LinearProgressIndicator(
                progress = { feeProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(MaterialTheme.shapes.extraSmall),
                color = if (student.balancePaisa == 0L) colors.success else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Paid ${BusinessRules.formatRs(student.paidPaisa)} / ${BusinessRules.formatRs(student.netFeePaisa)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Attendance ${student.attendancePercent}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (student.attendancePercent < 80) colors.danger else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun StudentDetailDialog(
    student: Student,
    onDismiss: () -> Unit,
    onCollectFee: () -> Unit,
) {
    val colors = LocalItfiColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(student.fullName, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "${student.rollNumber} • ${student.batchCode}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailRow("Course", student.courseTitle)
                DetailRow("Guardian", student.guardianName)
                DetailRow("Student Mobile", student.phone, icon = Icons.Outlined.Call)
                DetailRow("Guardian Mobile", student.guardianPhone)
                DetailRow("CNIC (Last 4)", "••••-${student.cnicLastFour}", icon = Icons.Outlined.Badge)
                DetailRow("Enrolled Date", student.enrolledDate)
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                DetailRow("Standard Fee", BusinessRules.formatRs(student.agreedFeePaisa), mono = true)
                DetailRow("Discount", BusinessRules.formatRs(student.discountPaisa), mono = true)
                DetailRow("Collected", BusinessRules.formatRs(student.paidPaisa), mono = true)
                DetailRow(
                    "Balance Due",
                    BusinessRules.formatRs(student.balancePaisa),
                    mono = true,
                    highlightColor = if (student.balancePaisa > 0L) colors.warning else colors.success,
                )
            }
        },
        confirmButton = {
            if (student.balancePaisa > 0L) {
                Button(onClick = onCollectFee) {
                    Text("Collect Fee")
                }
            } else {
                Button(onClick = onDismiss) {
                    Text("Done")
                }
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    mono: Boolean = false,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    highlightColor: androidx.compose.ui.graphics.Color? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = if (mono) MonoFontFamily else MaterialTheme.typography.labelMedium.fontFamily,
            ),
            color = highlightColor ?: MaterialTheme.colorScheme.onSurface,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RegisterStudentDialog(
    batches: List<Batch>,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, String) -> String?,
) {
    var fullName by remember { mutableStateOf("") }
    var guardian by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("0300-") }
    var discount by remember { mutableStateOf("") }
    var selectedBatch by remember { mutableStateOf(batches.firstOrNull()) }
    var expanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Register New Student", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; error = null },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = guardian,
                    onValueChange = { guardian = it },
                    label = { Text("Guardian Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; error = null },
                    label = { Text("Pakistani Mobile (03XX-XXXXXXX)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded },
                ) {
                    OutlinedTextField(
                        value = selectedBatch?.let { "${it.code} • ${it.title}" } ?: "Select batch",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Batch") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                    ) {
                        batches.filter { it.active }.forEach { batch ->
                            DropdownMenuItem(
                                text = {
                                    Text("${batch.code} — ${BusinessRules.formatRs(batch.standardFeePaisa)}")
                                },
                                onClick = {
                                    selectedBatch = batch
                                    expanded = false
                                },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = discount,
                    onValueChange = { discount = it; error = null },
                    label = { Text("Scholarship / Discount (PKR, optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error != null) {
                    Text(
                        text = error!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val err = onConfirm(
                        fullName,
                        guardian,
                        phone,
                        selectedBatch?.id.orEmpty(),
                        discount,
                    )
                    if (err != null) {
                        error = err
                    } else {
                        onDismiss()
                    }
                },
            ) { Text("Enroll") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

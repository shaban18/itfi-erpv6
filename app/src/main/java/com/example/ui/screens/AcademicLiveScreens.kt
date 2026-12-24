package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.ErpDates
import com.example.core.ErpMoney
import com.example.domain.BatchDto
import com.example.domain.CourseDto
import com.example.domain.EmployeeDto
import com.example.domain.EnquiryDto
import com.example.domain.PaymentDto
import com.example.domain.StudentAttendanceDto
import com.example.domain.StudentDto
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ItfiCard
import com.example.ui.components.ItfiSearchBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalItfiColors
import com.example.ui.theme.MonoFontFamily

@Composable
fun StudentsLiveScreen(
    students: List<StudentDto>,
    payments: List<PaymentDto>,
    attendance: List<StudentAttendanceDto>,
    canCreate: Boolean,
    onAddStudent: (String, String, String, String, String, Long) -> Unit,
    onUpdateStudent: (StudentDto, String, String, String, String, String, Long, String) -> Unit,
    onUpdateStatus: (StudentDto, String) -> Unit,
    onDeleteStudent: (StudentDto) -> Unit,
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }
    var viewing by remember { mutableStateOf<StudentDto?>(null) }
    var editing by remember { mutableStateOf<StudentDto?>(null) }
    var deleting by remember { mutableStateOf<StudentDto?>(null) }
    val colors = LocalItfiColors.current
    val filtered = remember(students, query) {
        if (query.isBlank()) students
        else students.filter {
            it.fullName.contains(query, true) || it.studentCode.contains(query, true) ||
                it.phone.contains(query) || it.courseName.contains(query, true)
        }
    }

    Scaffold(
        floatingActionButton = {
            if (canCreate) {
                FloatingActionButton(onClick = { showAdd = true }, containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                    Icon(Icons.Outlined.Add, contentDescription = "Register student")
                }
            }
        },
    ) { pad ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(pad).widthIn(max = 920.dp), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { ItfiSearchBar(query, { query = it }, "Search student name, code, phone, course") }
            item { SectionHeader("Students (${filtered.size})") }
            if (filtered.isEmpty()) {
                item { EmptyStatePanel(Icons.Outlined.School, "No Students Yet", "Tap + to register a student into the local ERP database.") }
            } else {
                items(filtered, key = { it.id }) { s ->
                    val balance = (s.feeAgreedPaisa - s.feePaidPaisa).coerceAtLeast(0L)
                    ItfiCard(modifier = Modifier.fillMaxWidth(), onClick = { viewing = s }) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(s.fullName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusBadge(s.status, if (s.status == "ACTIVE") colors.successContainer else colors.warningContainer, if (s.status == "ACTIVE") colors.onSuccessContainer else colors.onWarningContainer)
                                    StatusBadge(s.studentCode, colors.infoContainer, colors.onInfoContainer)
                                }
                            }
                            Text("S/O ${s.fatherName} • ${s.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${s.courseName.ifBlank { "Course Unassigned" }} • ${s.batchName.ifBlank { "Batch Unassigned" }}", style = MaterialTheme.typography.bodySmall)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Paid: ${ErpMoney.formatRs(s.feePaidPaisa)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = colors.success)
                                Text("Due: ${ErpMoney.formatRs(balance)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = if (balance > 0L) colors.warning else colors.success)
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    viewing?.let { stu ->
        val stuPayments = payments.filter { it.studentId == stu.id || it.studentName.equals(stu.fullName, true) }
        val stuAtt = attendance.filter { it.studentId == stu.id }
        val present = stuAtt.count { it.status == "PRESENT" }
        val pct = if (stuAtt.isEmpty()) 0 else (present * 100) / stuAtt.size
        val due = (stu.feeAgreedPaisa - stu.feePaidPaisa).coerceAtLeast(0L)
        AlertDialog(
            onDismissRequest = { viewing = null },
            title = { Text("${stu.fullName} (${stu.studentCode})") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DetailKV("Father / Guardian", stu.fatherName)
                    DetailKV("Phone", stu.phone)
                    DetailKV("Course / Batch", "${stu.courseName.ifBlank { "—" }} • ${stu.batchName.ifBlank { "—" }}")
                    DetailKV("Status", stu.status)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    DetailKV("Agreed Fee", ErpMoney.formatRs(stu.feeAgreedPaisa))
                    DetailKV("Total Paid", ErpMoney.formatRs(stu.feePaidPaisa))
                    DetailKV("Balance Due", ErpMoney.formatRs(due))
                    DetailKV("Attendance", if (stuAtt.isEmpty()) "No records" else "$pct% ($present/${stuAtt.size})")
                    if (stuPayments.isNotEmpty()) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Text("Recent Receipts (${stuPayments.size})", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        stuPayments.take(5).forEach { p ->
                            DetailKV("${p.receiptNumber} (${p.verificationStatus})", ErpMoney.formatRs(p.amountPaisa))
                        }
                    }
                    if (canCreate) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { editing = stu; viewing = null },
                                modifier = Modifier.weight(1f).testTag("student_edit_button"),
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Edit")
                            }
                            OutlinedButton(
                                onClick = {
                                    val next = when (stu.status) {
                                        "ACTIVE" -> "GRADUATED"
                                        "GRADUATED" -> "INACTIVE"
                                        else -> "ACTIVE"
                                    }
                                    onUpdateStatus(stu, next)
                                    viewing = null
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                val nextLabel = when (stu.status) {
                                    "ACTIVE" -> "Graduate"
                                    "GRADUATED" -> "Deactivate"
                                    else -> "Activate"
                                }
                                Text(nextLabel)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val summary = buildString {
                                        appendLine("ITFI Institute of Computer & Languages")
                                        appendLine("Student Profile: ${stu.fullName} (${stu.studentCode})")
                                        appendLine("Course: ${stu.courseName} | Batch: ${stu.batchName.ifBlank { "—" }}")
                                        appendLine("Phone: ${stu.phone}")
                                        appendLine("Agreed Fee: ${ErpMoney.formatRs(stu.feeAgreedPaisa)}")
                                        appendLine("Paid: ${ErpMoney.formatRs(stu.feePaidPaisa)}")
                                        appendLine("Balance Due: ${ErpMoney.formatRs(due)}")
                                    }
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, summary)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share Student Summary"))
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Share")
                            }
                            TextButton(
                                onClick = { deleting = stu; viewing = null },
                                modifier = Modifier.weight(1f).testTag("student_delete_button"),
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Delete", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { viewing = null }) { Text("Close") } },
        )
    }

    editing?.let { stu ->
        var name by remember(stu.id) { mutableStateOf(stu.fullName) }
        var father by remember(stu.id) { mutableStateOf(stu.fatherName) }
        var phone by remember(stu.id) { mutableStateOf(stu.phone) }
        var course by remember(stu.id) { mutableStateOf(stu.courseName) }
        var batch by remember(stu.id) { mutableStateOf(stu.batchName) }
        var fee by remember(stu.id) { mutableStateOf((stu.feeAgreedPaisa / 100L).toString()) }
        var status by remember(stu.id) { mutableStateOf(stu.status) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Edit Student (${stu.studentCode})") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(father, { father = it }, label = { Text("Father / Guardian Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(phone, { phone = it }, label = { Text("Phone (PK)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(course, { course = it }, label = { Text("Course") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(batch, { batch = it }, label = { Text("Batch") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(fee, { fee = it.filter(Char::isDigit) }, label = { Text("Agreed Fee (PKR)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ACTIVE", "GRADUATED", "INACTIVE").forEach { st ->
                            TextButton(onClick = { status = st }) {
                                Text(
                                    text = st,
                                    color = if (status == st) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (status == st) FontWeight.Bold else FontWeight.Normal,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateStudent(stu, name, father, phone, course, batch, ErpMoney.parsePaisa(fee) ?: stu.feeAgreedPaisa, status)
                    editing = null
                }) { Text("Save Changes") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } },
        )
    }

    deleting?.let { stu ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete Student?") },
            text = { Text("Remove ${stu.fullName} (${stu.studentCode}) from the local ERP database? Recorded payment receipts remain preserved in the audit ledger.") },
            confirmButton = {
                Button(onClick = { onDeleteStudent(stu); deleting = null }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var father by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("03") }
        var course by remember { mutableStateOf("") }
        var batch by remember { mutableStateOf("") }
        var fee by remember { mutableStateOf("20000") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Register Student") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(father, { father = it }, label = { Text("Father / Guardian Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(phone, { phone = it }, label = { Text("Phone (PK)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(course, { course = it }, label = { Text("Course") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(batch, { batch = it }, label = { Text("Batch") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(fee, { fee = it.filter(Char::isDigit) }, label = { Text("Agreed Fee (PKR)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { onAddStudent(name, father, phone, course, batch, ErpMoney.parsePaisa(fee) ?: 0L); showAdd = false }) { Text("Register") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun DetailKV(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium))
    }
}

@Composable
fun AdmissionsLiveScreen(
    enquiries: List<EnquiryDto>,
    onAddEnquiry: (String, String, String, String, String) -> Unit,
    onConvertToStudent: (EnquiryDto, String, String, Long) -> Unit,
) {
    var showAdd by remember { mutableStateOf(false) }
    var converting by remember { mutableStateOf<EnquiryDto?>(null) }
    val colors = LocalItfiColors.current
    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }, containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                Icon(Icons.Outlined.Add, contentDescription = "Add enquiry")
            }
        },
    ) { pad ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(pad).widthIn(max = 880.dp), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { SectionHeader("Admissions & Enquiries (${enquiries.size})") }
            if (enquiries.isEmpty()) {
                item { EmptyStatePanel(Icons.Outlined.ContactPhone, "No Enquiries Yet", "Tap + to record walk-in, phone, or WhatsApp admission leads.") }
            } else {
                items(enquiries, key = { it.id }) { e ->
                    ItfiCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(e.applicantName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                StatusBadge(
                                    e.status,
                                    if (e.status == "CONVERTED") colors.successContainer else colors.infoContainer,
                                    if (e.status == "CONVERTED") colors.onSuccessContainer else colors.onInfoContainer,
                                )
                            }
                            Text("${e.phone} • ${e.interestedCourse} • ${e.source}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (e.notes.isNotBlank()) Text(e.notes, style = MaterialTheme.typography.bodySmall)
                            if (e.status != "CONVERTED") {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(onClick = { converting = e }) { Text("Convert to Student") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    converting?.let { enq ->
        var father by remember { mutableStateOf("") }
        var batch by remember { mutableStateOf("") }
        var fee by remember { mutableStateOf("20000") }
        AlertDialog(
            onDismissRequest = { converting = null },
            title = { Text("Enroll ${enq.applicantName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Atomically registers ${enq.applicantName} for ${enq.interestedCourse} and marks this enquiry CONVERTED.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(father, { father = it }, label = { Text("Father / Guardian Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(batch, { batch = it }, label = { Text("Batch Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(fee, { fee = it.filter(Char::isDigit) }, label = { Text("Agreed Fee (PKR)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onConvertToStudent(enq, father, batch, ErpMoney.parsePaisa(fee) ?: 0L)
                    converting = null
                }) { Text("Enroll Student") }
            },
            dismissButton = { TextButton(onClick = { converting = null }) { Text("Cancel") } },
        )
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("03") }
        var course by remember { mutableStateOf("") }
        var source by remember { mutableStateOf("Walk-in") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("New Admission Enquiry") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Applicant Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(phone, { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(course, { course = it }, label = { Text("Interested Course") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(source, { source = it }, label = { Text("Source (Walk-in/Call/WhatsApp)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { Button(onClick = { onAddEnquiry(name, phone, course, source, notes); showAdd = false }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun CoursesLiveScreen(
    courses: List<CourseDto>,
    canManage: Boolean,
    onSaveCourse: (existingId: String?, code: String, name: String, category: String, fee1: Long, fee2: Long, fee3: Long, status: String) -> Unit,
    onSeedOfficial: () -> Unit,
) {
    var editing by remember { mutableStateOf<CourseDto?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    val colors = LocalItfiColors.current
    Scaffold(
        floatingActionButton = {
            if (canManage) {
                FloatingActionButton(onClick = { showAdd = true }, containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add course")
                }
            }
        },
    ) { pad ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(pad).widthIn(max = 920.dp), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                SectionHeader("Courses (${courses.size})", actionLabel = if (canManage && courses.isEmpty()) "Seed 14" else null, onActionClick = onSeedOfficial)
            }
            if (courses.isEmpty()) {
                item { EmptyStatePanel(Icons.Outlined.MenuBook, "No Courses Loaded", "Tap Seed 14 or + to add courses to the local ERP database.") }
            } else {
                items(courses, key = { it.id }) { c ->
                    ItfiCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("${c.code} • ${c.name}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                    StatusBadge(c.status, if (c.status == "ACTIVE") colors.successContainer else colors.warningContainer, if (c.status == "ACTIVE") colors.onSuccessContainer else colors.onWarningContainer)
                                }
                                Text(c.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("1M: ${ErpMoney.formatRs(c.feeOneMonthPaisa)}  •  2M: ${ErpMoney.formatRs(c.feeTwoMonthsPaisa)}  •  3M: ${ErpMoney.formatRs(c.feeThreeMonthsPaisa)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = MaterialTheme.colorScheme.primary)
                            }
                            if (canManage) {
                                IconButton(onClick = { editing = c }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit course")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showAdd || editing != null) {
        val init = editing
        var code by remember(init) { mutableStateOf(init?.code ?: "") }
        var name by remember(init) { mutableStateOf(init?.name ?: "") }
        var cat by remember(init) { mutableStateOf(init?.category ?: "Computer Skills") }
        var status by remember(init) { mutableStateOf(init?.status ?: "ACTIVE") }
        var f1 by remember(init) { mutableStateOf((init?.feeOneMonthPaisa?.div(100L) ?: 20000L).toString()) }
        var f2 by remember(init) { mutableStateOf((init?.feeTwoMonthsPaisa?.div(100L) ?: 30000L).toString()) }
        var f3 by remember(init) { mutableStateOf((init?.feeThreeMonthsPaisa?.div(100L) ?: 40000L).toString()) }
        AlertDialog(
            onDismissRequest = { showAdd = false; editing = null },
            title = { Text(if (init == null) "Add Course" else "Edit Course") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(code, { code = it }, label = { Text("Code (e.g., CS-02)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(name, { name = it }, label = { Text("Course Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(cat, { cat = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(f1, { f1 = it.filter(Char::isDigit) }, label = { Text("1M PKR") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(f2, { f2 = it.filter(Char::isDigit) }, label = { Text("2M PKR") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(f3, { f3 = it.filter(Char::isDigit) }, label = { Text("3M PKR") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedButton(onClick = { status = if (status == "ACTIVE") "INACTIVE" else "ACTIVE" }, modifier = Modifier.fillMaxWidth()) {
                        Text("Status: $status (tap to toggle)")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveCourse(init?.id, code, name, cat, ErpMoney.parsePaisa(f1) ?: 0L, ErpMoney.parsePaisa(f2) ?: 0L, ErpMoney.parsePaisa(f3) ?: 0L, status)
                    showAdd = false; editing = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false; editing = null }) { Text("Cancel") } },
        )
    }
}

@Composable
fun BatchesAndTimetableLiveScreen(
    batches: List<BatchDto>,
    employees: List<EmployeeDto>,
    isTimetableView: Boolean,
    canManage: Boolean,
    onSaveBatch: (existingId: String?, code: String, name: String, courseName: String, trainerUid: String, trainerName: String, schedule: String, room: String, cap: Long, status: String) -> Unit,
) {
    var editing by remember { mutableStateOf<BatchDto?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    val colors = LocalItfiColors.current
    Scaffold(
        floatingActionButton = {
            if (canManage && !isTimetableView) {
                FloatingActionButton(onClick = { showAdd = true }, containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add batch")
                }
            }
        },
    ) { pad ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(pad).widthIn(max = 920.dp), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { SectionHeader(if (isTimetableView) "Institute Timetable (${batches.size})" else "Batches (${batches.size})") }
            if (batches.isEmpty()) {
                item { EmptyStatePanel(if (isTimetableView) Icons.Outlined.Schedule else Icons.Outlined.CalendarMonth, "No Batches Scheduled", "Create batches to populate schedules and trainer timetables.") }
            } else {
                items(batches, key = { it.id }) { b ->
                    ItfiCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("${b.code} • ${b.name}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                    StatusBadge(b.status, if (b.status == "ACTIVE") colors.successContainer else colors.warningContainer, if (b.status == "ACTIVE") colors.onSuccessContainer else colors.onWarningContainer)
                                }
                                Text("${b.courseName} • Trainer: ${b.trainerName.ifBlank { "Assigned" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Schedule: ${b.scheduleText.ifBlank { "TBD" }} • Room: ${b.classroom.ifBlank { "Lab" }} • Cap: ${b.capacity}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = MaterialTheme.colorScheme.primary)
                            }
                            if (canManage && !isTimetableView) {
                                IconButton(onClick = { editing = b }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit batch")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showAdd || editing != null) {
        val init = editing
        var code by remember(init) { mutableStateOf(init?.code ?: "") }
        var name by remember(init) { mutableStateOf(init?.name ?: "") }
        var course by remember(init) { mutableStateOf(init?.courseName ?: "") }
        var trainerUid by remember(init) { mutableStateOf(init?.trainerUid ?: "") }
        var trainerName by remember(init) { mutableStateOf(init?.trainerName ?: "") }
        var schedule by remember(init) { mutableStateOf(init?.scheduleText ?: "Mon-Fri 10:00 AM") }
        var room by remember(init) { mutableStateOf(init?.classroom ?: "Lab 1") }
        var cap by remember(init) { mutableStateOf((init?.capacity ?: 25L).toString()) }
        var status by remember(init) { mutableStateOf(init?.status ?: "ACTIVE") }
        var trainerMenu by remember { mutableStateOf(false) }
        val activeStaff = employees.filter { it.isActive }
        AlertDialog(
            onDismissRequest = { showAdd = false; editing = null },
            title = { Text(if (init == null) "Create Batch" else "Edit Batch") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(code, { code = it }, label = { Text("Batch Code") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(name, { name = it }, label = { Text("Batch Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(course, { course = it }, label = { Text("Course") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (activeStaff.isNotEmpty()) {
                        Column {
                            OutlinedButton(onClick = { trainerMenu = true }, modifier = Modifier.fillMaxWidth()) {
                                Text("Trainer: ${trainerName.ifBlank { "Select Staff" }}")
                            }
                            DropdownMenu(expanded = trainerMenu, onDismissRequest = { trainerMenu = false }) {
                                activeStaff.forEach { emp ->
                                    DropdownMenuItem(
                                        text = { Text("${emp.fullName} (${emp.employeeCode})") },
                                        onClick = { trainerUid = emp.linkedAuthUid.ifBlank { emp.id }; trainerName = emp.fullName; trainerMenu = false },
                                    )
                                }
                            }
                        }
                    } else {
                        OutlinedTextField(trainerName, { trainerName = it }, label = { Text("Trainer Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    OutlinedTextField(schedule, { schedule = it }, label = { Text("Days & Time") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(room, { room = it }, label = { Text("Room/Lab") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(cap, { cap = it.filter(Char::isDigit) }, label = { Text("Capacity") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedButton(onClick = { status = if (status == "ACTIVE") "COMPLETED" else "ACTIVE" }, modifier = Modifier.fillMaxWidth()) {
                        Text("Status: $status (tap to toggle)")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveBatch(init?.id, code, name, course, trainerUid, trainerName, schedule, room, cap.toLongOrNull() ?: 25L, status)
                    showAdd = false; editing = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false; editing = null }) { Text("Cancel") } },
        )
    }
}

@Composable
fun StudentAttendanceLiveScreen(
    students: List<StudentDto>,
    attendance: List<StudentAttendanceDto>,
    onMark: (StudentDto, String, String) -> Unit,
) {
    val today = ErpDates.todayIso()
    val todayMap = remember(attendance, today) { attendance.filter { it.attendanceDate == today }.associateBy { it.studentId } }
    val colors = LocalItfiColors.current

    LazyColumn(modifier = Modifier.fillMaxSize().widthIn(max = 920.dp), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { SectionHeader("Student Attendance — ${ErpDates.todayDisplay()}") }
        if (students.isEmpty()) {
            item { EmptyStatePanel(Icons.Outlined.CalendarMonth, "No Students Enrolled", "Register students first to take daily roll call.") }
        } else {
            items(students, key = { it.id }) { s ->
                val cur = todayMap[s.id]?.status
                ItfiCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(s.fullName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                Text("${s.studentCode} • ${s.batchName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (cur != null) StatusBadge(cur, colors.infoContainer, colors.onInfoContainer)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("PRESENT" to "P", "ABSENT" to "A", "LATE" to "L", "LEAVE" to "LV").forEach { (st, code) ->
                                if (cur == st) {
                                    Button(onClick = { onMark(s, today, st) }, modifier = Modifier.weight(1f)) { Text(code) }
                                } else {
                                    OutlinedButton(onClick = { onMark(s, today, st) }, modifier = Modifier.weight(1f)) { Text(code) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

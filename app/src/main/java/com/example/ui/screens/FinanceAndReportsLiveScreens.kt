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
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.ErpAcademics
import com.example.core.ErpDates
import com.example.core.ErpMoney
import com.example.core.InstituteConstants
import com.example.domain.LiveDashboardMetrics
import com.example.domain.AusbildungCandidateDto
import com.example.domain.CashbookEntry
import com.example.domain.CertificateDto
import com.example.domain.EmployeeDto
import com.example.domain.ExamDto
import com.example.domain.ExamResultDto
import com.example.domain.ExpenseDto
import com.example.domain.PaymentDto
import com.example.domain.PayrollRecordDto
import com.example.domain.StudentDto
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ItfiCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.VoidReasonDialog
import com.example.ui.theme.LocalItfiColors
import com.example.ui.theme.MonoFontFamily

@Composable
fun PaymentsLiveScreen(
    payments: List<PaymentDto>,
    students: List<StudentDto>,
    isReceiptsOnly: Boolean,
    canReverse: Boolean,
    onRecordPayment: (StudentDto?, String, Long, String, String) -> Unit,
    onReversePayment: (PaymentDto, String) -> Unit,
) {
    val context = LocalContext.current
    var showAdd by remember { mutableStateOf(false) }
    var voiding by remember { mutableStateOf<PaymentDto?>(null) }
    val colors = LocalItfiColors.current
    val totalCollected = payments.filter { it.verificationStatus == "VERIFIED" }.sumOf { it.amountPaisa }

    Scaffold(
        floatingActionButton = {
            if (!isReceiptsOnly) {
                FloatingActionButton(onClick = { showAdd = true }, containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                    Icon(Icons.Outlined.Add, contentDescription = "Record payment")
                }
            }
        },
    ) { pad ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(pad).widthIn(max = 920.dp), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { SectionHeader(if (isReceiptsOnly) "Fee Receipts (${payments.size})" else "Fees & Payments (${ErpMoney.formatRs(totalCollected)})") }
            if (payments.isEmpty()) {
                item { EmptyStatePanel(Icons.Outlined.Payments, "No Payments Recorded", "Tap + to collect fees and generate an immutable ITFI receipt.") }
            } else {
                items(payments, key = { it.id }) { p ->
                    val isReversed = p.verificationStatus == "REVERSED"
                    ItfiCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(p.receiptNumber, style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                Text(
                                    ErpMoney.formatRs(p.amountPaisa),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                    color = if (isReversed) colors.danger else colors.success,
                                )
                            }
                            Text("${p.studentName} • ${p.method}${if (p.reference.isNotBlank()) " • Ref: ${p.reference}" else ""}", style = MaterialTheme.typography.bodySmall)
                            if (p.reversalReason.isNotBlank()) {
                                Text("Voided: ${p.reversalReason}", style = MaterialTheme.typography.labelSmall, color = colors.danger)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                StatusBadge(
                                    p.verificationStatus,
                                    if (isReversed) colors.dangerContainer else colors.successContainer,
                                    if (isReversed) colors.onDangerContainer else colors.onSuccessContainer,
                                )
                                Row {
                                    if (canReverse && !isReversed) {
                                        TextButton(onClick = { voiding = p }) {
                                            Icon(Icons.Outlined.Undo, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Void")
                                        }
                                    }
                                    TextButton(onClick = {
                                        val text = "${InstituteConstants.INSTITUTE_NAME}\nOfficial Fee Receipt\nReceipt: ${p.receiptNumber}\nStudent: ${p.studentName}\nAmount: ${ErpMoney.formatRs(p.amountPaisa)}\nMethod: ${p.method}\nStatus: ${p.verificationStatus}\nRef: ${p.reference.ifBlank { "N/A" }}\n${InstituteConstants.PHONE}"
                                        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }, "Share Receipt"))
                                    }) {
                                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Share")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    voiding?.let { pay ->
        VoidReasonDialog(
            title = "Reverse Payment Receipt",
            recordLabel = "${pay.receiptNumber} (${ErpMoney.formatRs(pay.amountPaisa)})",
            onDismiss = { voiding = null },
            onConfirm = { reason ->
                if (reason.trim().length < 5) "Enter at least 5 characters explaining the reversal."
                else { onReversePayment(pay, reason); null }
            },
        )
    }

    if (showAdd) {
        var studentName by remember { mutableStateOf(students.firstOrNull()?.fullName ?: "") }
        var amount by remember { mutableStateOf("") }
        var method by remember { mutableStateOf("CASH") }
        var ref by remember { mutableStateOf("") }
        var studentMenu by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Record Fee Payment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (students.isNotEmpty()) {
                        Column {
                            OutlinedButton(onClick = { studentMenu = true }, modifier = Modifier.fillMaxWidth()) {
                                Text("Student: ${studentName.ifBlank { "Select Student" }}")
                            }
                            DropdownMenu(expanded = studentMenu, onDismissRequest = { studentMenu = false }) {
                                students.forEach { s ->
                                    DropdownMenuItem(text = { Text("${s.fullName} (${s.studentCode})") }, onClick = { studentName = s.fullName; studentMenu = false })
                                }
                            }
                        }
                    } else {
                        OutlinedTextField(studentName, { studentName = it }, label = { Text("Student Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    OutlinedTextField(amount, { amount = it.filter(Char::isDigit) }, label = { Text("Amount (PKR)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(method, { method = it.uppercase() }, label = { Text("Method (CASH/BANK_TRANSFER/EASYPAISA/JAZZCASH)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(ref, { ref = it }, label = { Text("Reference # (if online)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val match = students.firstOrNull { it.fullName.equals(studentName.trim(), true) }
                    onRecordPayment(match, studentName, ErpMoney.parsePaisa(amount) ?: 0L, method, ref)
                    showAdd = false
                }) { Text("Save Receipt") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun ExpensesLiveScreen(
    expenses: List<ExpenseDto>,
    canReverse: Boolean,
    onAddExpense: (String, String, String, Long, String) -> Unit,
    onReverseExpense: (ExpenseDto, String) -> Unit,
) {
    var showAdd by remember { mutableStateOf(false) }
    var voiding by remember { mutableStateOf<ExpenseDto?>(null) }
    val colors = LocalItfiColors.current
    val total = expenses.filter { it.status == "ACTIVE" }.sumOf { it.amountPaisa }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }, containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                Icon(Icons.Outlined.Add, contentDescription = "Add expense")
            }
        },
    ) { pad ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(pad).widthIn(max = 920.dp), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { SectionHeader("Expenses (${ErpMoney.formatRs(total)})") }
            if (expenses.isEmpty()) {
                item { EmptyStatePanel(Icons.Outlined.AccountBalanceWallet, "No Expenses Recorded", "Tap + to log rent, utilities, supplies, or maintenance vouchers.") }
            } else {
                items(expenses, key = { it.id }) { e ->
                    val isRev = e.status == "REVERSED"
                    ItfiCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${e.voucherNumber} • ${e.description}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                    Text("${e.category} • ${e.recipient} • ${e.method}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(ErpMoney.formatRs(e.amountPaisa), style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = if (isRev) colors.danger else colors.warning)
                            }
                            if (e.reversalReason.isNotBlank()) {
                                Text("Voided: ${e.reversalReason}", style = MaterialTheme.typography.labelSmall, color = colors.danger)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                StatusBadge(e.status, if (isRev) colors.dangerContainer else colors.warningContainer, if (isRev) colors.onDangerContainer else colors.onWarningContainer)
                                if (canReverse && !isRev) {
                                    TextButton(onClick = { voiding = e }) { Text("Void Voucher") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    voiding?.let { exp ->
        VoidReasonDialog(
            title = "Void Expense Voucher",
            recordLabel = "${exp.voucherNumber} (${ErpMoney.formatRs(exp.amountPaisa)})",
            onDismiss = { voiding = null },
            onConfirm = { reason ->
                if (reason.trim().length < 5) "Enter at least 5 characters explaining the reversal."
                else { onReverseExpense(exp, reason); null }
            },
        )
    }

    if (showAdd) {
        var cat by remember { mutableStateOf("Utilities") }
        var desc by remember { mutableStateOf("") }
        var rec by remember { mutableStateOf("") }
        var amt by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Expense Voucher") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(cat, { cat = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(desc, { desc = it }, label = { Text("Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(rec, { rec = it }, label = { Text("Paid To") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(amt, { amt = it.filter(Char::isDigit) }, label = { Text("Amount (PKR)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { Button(onClick = { onAddExpense(cat, desc, rec, ErpMoney.parsePaisa(amt) ?: 0L, "CASH"); showAdd = false }) { Text("Save Voucher") } },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }
}

/**
 * Merged chronological Cashbook ledger combining verified fee inflows and active expense outflows
 * with an accurate running balance.
 */
@Composable
fun CashbookLiveScreen(
    payments: List<PaymentDto>,
    expenses: List<ExpenseDto>,
) {
    val context = LocalContext.current
    val colors = LocalItfiColors.current
    val entries = remember(payments, expenses) {
        val raw = buildList {
            payments.filter { it.verificationStatus == "VERIFIED" }.forEach { p ->
                add(
                    CashbookEntry(
                        id = "in_${p.id}",
                        referenceNumber = p.receiptNumber,
                        title = p.studentName,
                        subtitle = "Fee Receipt • ${p.method}",
                        amountPaisa = p.amountPaisa,
                        isInflow = true,
                        timestampMillis = p.createdAt?.toDate()?.time ?: 0L,
                        status = p.verificationStatus,
                    )
                )
            }
            expenses.filter { it.status == "ACTIVE" }.forEach { e ->
                add(
                    CashbookEntry(
                        id = "out_${e.id}",
                        referenceNumber = e.voucherNumber,
                        title = e.description,
                        subtitle = "${e.category} • ${e.recipient}",
                        amountPaisa = e.amountPaisa,
                        isInflow = false,
                        timestampMillis = e.createdAt?.toDate()?.time ?: 0L,
                        status = e.status,
                    )
                )
            }
        }.sortedBy { it.timestampMillis }
        var running = 0L
        raw.map { entry ->
            running += if (entry.isInflow) entry.amountPaisa else -entry.amountPaisa
            entry.copy(runningBalancePaisa = running)
        }.reversed()
    }
    val totalIn = payments.filter { it.verificationStatus == "VERIFIED" }.sumOf { it.amountPaisa }
    val totalOut = expenses.filter { it.status == "ACTIVE" }.sumOf { it.amountPaisa }
    val net = totalIn - totalOut

    LazyColumn(modifier = Modifier.fillMaxSize().widthIn(max = 920.dp), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { SectionHeader("Institute Cashbook (${entries.size} entries)") }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiMetricCard("Inflows", ErpMoney.formatRs(totalIn), "Verified fees", Icons.Outlined.Payments, colors.success, colors.successContainer, Modifier.weight(1f))
                KpiMetricCard("Outflows", ErpMoney.formatRs(totalOut), "Active expenses", Icons.Outlined.AccountBalanceWallet, colors.warning, colors.warningContainer, Modifier.weight(1f))
            }
        }
        item {
            ItfiCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Closing Net Cash Balance", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(ErpMoney.formatRs(net), style = MaterialTheme.typography.headlineSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = if (net >= 0L) colors.success else colors.danger)
                    }
                    OutlinedButton(onClick = {
                        val header = "ITFI Institute Cashbook\nTotal In: ${ErpMoney.formatRs(totalIn)} | Out: ${ErpMoney.formatRs(totalOut)} | Net: ${ErpMoney.formatRs(net)}\nRef,Type,Title,Amount,Running Balance\n"
                        val body = entries.joinToString("\n") {
                            "${it.referenceNumber},${if (it.isInflow) "IN" else "OUT"},${it.title},${ErpMoney.formatRs(it.amountPaisa)},${ErpMoney.formatRs(it.runningBalancePaisa)}"
                        }
                        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, header + body) }, "Export Cashbook"))
                    }) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export")
                    }
                }
            }
        }
        if (entries.isEmpty()) {
            item { EmptyStatePanel(Icons.Outlined.AccountBalanceWallet, "Cashbook Is Empty", "Verified fee receipts and active expense vouchers appear here with a running balance.") }
        } else {
            items(entries, key = { it.id }) { e ->
                ItfiCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${e.referenceNumber} • ${e.title}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text(e.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Bal: ${ErpMoney.formatRs(e.runningBalancePaisa)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = MaterialTheme.colorScheme.primary)
                        }
                        Text(
                            "${if (e.isInflow) "+" else "-"}${ErpMoney.formatRs(e.amountPaisa)}",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                            color = if (e.isInflow) colors.success else colors.warning,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PayrollLiveScreen(
    employees: List<EmployeeDto>,
    payroll: List<PayrollRecordDto>,
    onSavePayroll: (EmployeeDto, String, Long, Long, Boolean, Boolean) -> Unit,
) {
    val monthKey = ErpDates.currentMonthKey()
    val colors = LocalItfiColors.current
    var processing by remember { mutableStateOf<EmployeeDto?>(null) }

    LazyColumn(modifier = Modifier.fillMaxSize().widthIn(max = 920.dp), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { SectionHeader("Payroll — ${ErpDates.formatMonthLabel(monthKey)}") }
        if (employees.isEmpty()) {
            item { EmptyStatePanel(Icons.Outlined.Payments, "No Employees Found", "Add staff/teachers in Staff Management to process payroll.") }
        } else {
            items(employees, key = { it.id }) { emp ->
                val rec = payroll.firstOrNull { it.employeeId == emp.id && it.monthKey == monthKey }
                ItfiCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(emp.fullName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text(
                                if (rec != null) "Net: ${ErpMoney.formatRs(rec.netSalaryPaisa)} (Basic ${ErpMoney.formatRs(rec.basicSalaryPaisa)})"
                                else "Basic: ${ErpMoney.formatRs(emp.monthlySalaryPaisa)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (rec != null && rec.status == "PAID") {
                            StatusBadge("PAID", colors.successContainer, colors.onSuccessContainer)
                        } else {
                            Button(onClick = { processing = emp }) { Text("Process") }
                        }
                    }
                }
            }
        }
    }

    processing?.let { emp ->
        var allowance by remember { mutableStateOf("0") }
        var deduction by remember { mutableStateOf("0") }
        var postAsExpense by remember { mutableStateOf(true) }
        val net = (emp.monthlySalaryPaisa + (ErpMoney.parsePaisa(allowance) ?: 0L) - (ErpMoney.parsePaisa(deduction) ?: 0L)).coerceAtLeast(0L)
        AlertDialog(
            onDismissRequest = { processing = null },
            title = { Text("Process Payroll: ${emp.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Basic Salary: ${ErpMoney.formatRs(emp.monthlySalaryPaisa)} • Month: $monthKey", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(allowance, { allowance = it.filter(Char::isDigit) }, label = { Text("Allowance / Bonus (PKR)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(deduction, { deduction = it.filter(Char::isDigit) }, label = { Text("Deduction (PKR)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Net Payable: ${ErpMoney.formatRs(net)}", style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = postAsExpense, onCheckedChange = { postAsExpense = it })
                        Text("Post salary voucher to Expenses / Cashbook", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSavePayroll(emp, monthKey, ErpMoney.parsePaisa(allowance) ?: 0L, ErpMoney.parsePaisa(deduction) ?: 0L, true, postAsExpense)
                    processing = null
                }) { Text("Mark Paid") }
            },
            dismissButton = { TextButton(onClick = { processing = null }) { Text("Cancel") } },
        )
    }
}

@Composable
fun ExamsLiveScreen(
    exams: List<ExamDto>,
    examResults: List<ExamResultDto>,
    students: List<StudentDto>,
    onAddExam: (String, String, String, String, Long) -> Unit,
    onSaveExamResult: (ExamDto, StudentDto, Long, String) -> Unit,
) {
    var showAdd by remember { mutableStateOf(false) }
    var selectedExam by remember { mutableStateOf<ExamDto?>(null) }
    Scaffold(floatingActionButton = { FloatingActionButton(onClick = { showAdd = true }) { Icon(Icons.Outlined.Add, contentDescription = "Schedule exam") } }) { pad ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(pad).widthIn(max = 880.dp), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { SectionHeader("Examinations & Results (${exams.size})") }
            if (exams.isEmpty()) item { EmptyStatePanel(Icons.Outlined.Assessment, "No Exams Scheduled", "Tap + to schedule mid-term or final assessments.") }
            else items(exams, key = { it.id }) { e ->
                val count = examResults.count { it.examId == e.id }
                ItfiCard(modifier = Modifier.fillMaxWidth(), onClick = { selectedExam = e }) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(e.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text("$count graded", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Text("${e.courseName} • ${e.batchName} • ${e.examDate} • Total Marks: ${e.totalMarks}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Tap to enter student marks & grades", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }

    selectedExam?.let { exam ->
        val existingForExam = examResults.filter { it.examId == exam.id }
        var studentIdx by remember { mutableStateOf(0) }
        var menuOpen by remember { mutableStateOf(false) }
        var marks by remember { mutableStateOf("") }
        var remarks by remember { mutableStateOf("") }
        val chosen = students.getOrNull(studentIdx)
        val previewMarks = marks.toLongOrNull() ?: 0L
        AlertDialog(
            onDismissRequest = { selectedExam = null },
            title = { Text("Results: ${exam.title}") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (students.isEmpty()) {
                        Text("Register students first to enter marks.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        OutlinedButton(onClick = { menuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("Student: ${chosen?.fullName ?: "Select"}")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            students.forEachIndexed { idx, s ->
                                DropdownMenuItem(text = { Text("${s.fullName} (${s.studentCode})") }, onClick = { studentIdx = idx; menuOpen = false })
                            }
                        }
                        OutlinedTextField(marks, { marks = it.filter(Char::isDigit) }, label = { Text("Obtained Marks (out of ${exam.totalMarks})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                        Text("Auto Grade: ${ErpAcademics.computePercentage(previewMarks, exam.totalMarks)}% (${ErpAcademics.computeGrade(previewMarks, exam.totalMarks)})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        OutlinedTextField(remarks, { remarks = it }, label = { Text("Remarks (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    if (existingForExam.isNotEmpty()) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Text("Recorded Marks (${existingForExam.size})", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        existingForExam.forEach { r ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(r.studentName, style = MaterialTheme.typography.bodySmall)
                                Text("${r.obtainedMarks}/${r.totalMarks} • ${r.grade}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (chosen != null) {
                    Button(onClick = {
                        onSaveExamResult(exam, chosen, previewMarks.coerceIn(0L, exam.totalMarks), remarks)
                        marks = ""; remarks = ""
                    }) { Text("Save Result") }
                }
            },
            dismissButton = { TextButton(onClick = { selectedExam = null }) { Text("Close") } },
        )
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var course by remember { mutableStateOf("") }
        var batch by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(ErpDates.todayIso()) }
        var marks by remember { mutableStateOf("100") }
        AlertDialog(
            onDismissRequest = { showAdd = false }, title = { Text("Schedule Exam") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Exam Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(course, { course = it }, label = { Text("Course") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(batch, { batch = it }, label = { Text("Batch") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(date, { date = it }, label = { Text("Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(marks, { marks = it.filter(Char::isDigit) }, label = { Text("Total Marks") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { Button(onClick = { onAddExam(title, course, batch, date, marks.toLongOrNull() ?: 100L); showAdd = false }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun CertificatesLiveScreen(
    certs: List<CertificateDto>,
    students: List<StudentDto>,
    onIssue: (String, String, String) -> Unit,
) {
    var showAdd by remember { mutableStateOf(false) }
    val colors = LocalItfiColors.current
    Scaffold(floatingActionButton = { FloatingActionButton(onClick = { showAdd = true }) { Icon(Icons.Outlined.Add, contentDescription = "Issue certificate") } }) { pad ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(pad).widthIn(max = 880.dp), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { SectionHeader("Certificates (${certs.size})") }
            if (certs.isEmpty()) item { EmptyStatePanel(Icons.Outlined.WorkspacePremium, "No Certificates Issued", "Tap + to issue an ITFI completion certificate.") }
            else items(certs, key = { it.id }) { c ->
                ItfiCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(c.studentName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text("${c.certificateNumber} • ${c.courseName} • Grade ${c.grade}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusBadge(c.status, colors.successContainer, colors.onSuccessContainer)
                    }
                }
            }
        }
    }
    if (showAdd) {
        var name by remember { mutableStateOf(students.firstOrNull()?.fullName ?: "") }
        var course by remember { mutableStateOf(students.firstOrNull()?.courseName ?: "") }
        var grade by remember { mutableStateOf("A") }
        var menuOpen by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showAdd = false }, title = { Text("Issue Certificate") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (students.isNotEmpty()) {
                        OutlinedButton(onClick = { menuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("Student: ${name.ifBlank { "Select Student" }}")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            students.forEach { s ->
                                DropdownMenuItem(text = { Text("${s.fullName} — ${s.courseName}") }, onClick = { name = s.fullName; course = s.courseName; menuOpen = false })
                            }
                        }
                    } else {
                        OutlinedTextField(name, { name = it }, label = { Text("Student Name") }, modifier = Modifier.fillMaxWidth())
                    }
                    OutlinedTextField(course, { course = it }, label = { Text("Course") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(grade, { grade = it }, label = { Text("Grade (A+/A/B)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { Button(onClick = { onIssue(name, course, grade); showAdd = false }) { Text("Issue") } },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun AusbildungLiveScreen(candidates: List<AusbildungCandidateDto>, onAdd: (String, String, String, String, String) -> Unit) {
    var showAdd by remember { mutableStateOf(false) }
    val colors = LocalItfiColors.current
    Scaffold(floatingActionButton = { FloatingActionButton(onClick = { showAdd = true }) { Icon(Icons.Outlined.Add, contentDescription = "Add candidate") } }) { pad ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(pad).widthIn(max = 880.dp), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { SectionHeader("German Ausbildung Tracking (${candidates.size})") }
            if (candidates.isEmpty()) item { EmptyStatePanel(Icons.Outlined.School, "No Candidates Yet", "Track German B1/B2 language levels and Ausbildung placement stages.") }
            else items(candidates, key = { it.id }) { c ->
                ItfiCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(c.candidateName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text("${c.targetTrade} • ${c.phone} • Level ${c.germanLevel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusBadge(c.stage, colors.infoContainer, colors.onInfoContainer)
                    }
                }
            }
        }
    }
    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("03") }
        var trade by remember { mutableStateOf("Nursing / Healthcare") }
        var level by remember { mutableStateOf("B1") }
        var stage by remember { mutableStateOf("LANGUAGE_PREP") }
        AlertDialog(
            onDismissRequest = { showAdd = false }, title = { Text("Add Ausbildung Candidate") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Candidate Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(phone, { phone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(trade, { trade = it }, label = { Text("Target Trade") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(level, { level = it }, label = { Text("German Level (A1/A2/B1/B2)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(stage, { stage = it }, label = { Text("Stage") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { Button(onClick = { onAdd(name, phone, trade, level, stage); showAdd = false }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun ReportsLiveScreen(metrics: LiveDashboardMetrics) {
    val context = LocalContext.current
    val colors = LocalItfiColors.current
    LazyColumn(modifier = Modifier.fillMaxSize().widthIn(max = 920.dp), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { SectionHeader("Reports & Analytics — ${ErpDates.todayDisplay()}") }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard("Active Students", "${metrics.activeStudents}", "${metrics.totalStudents} total", Icons.Outlined.School, MaterialTheme.colorScheme.primary, colors.infoContainer, Modifier.weight(1f))
                KpiMetricCard("Active Staff", "${metrics.totalActiveEmployees}", "${metrics.activeTeachers} teachers", Icons.Outlined.Assessment, colors.success, colors.successContainer, Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard("Revenue", ErpMoney.formatRs(metrics.verifiedPaymentsPaisa), "Pending: ${ErpMoney.formatRs(metrics.pendingFeesPaisa)}", Icons.Outlined.Payments, colors.success, colors.successContainer, Modifier.weight(1f))
                KpiMetricCard("Expenses", ErpMoney.formatRs(metrics.activeExpensesPaisa), "Net: ${ErpMoney.formatRs(metrics.netSurplusPaisa)}", Icons.Outlined.AccountBalanceWallet, colors.warning, colors.warningContainer, Modifier.weight(1f))
            }
        }
        item {
            Button(
                onClick = {
                    val report = buildString {
                        appendLine("${InstituteConstants.INSTITUTE_NAME} — Executive Summary Report")
                        appendLine("Date: ${ErpDates.todayDisplay()} (Asia/Karachi)")
                        appendLine("Students: ${metrics.activeStudents} active / ${metrics.totalStudents} total")
                        appendLine("Staff: ${metrics.totalActiveEmployees} active (${metrics.activeTeachers} teachers)")
                        appendLine("Staff Attendance Today: ${metrics.staffPresentToday} P, ${metrics.staffLateToday} L, ${metrics.staffAbsentToday} A, ${metrics.staffOnLeaveToday} LV (${metrics.staffAttendanceCompletionPercent}% marked)")
                        appendLine("Revenue Verified: ${ErpMoney.formatRs(metrics.verifiedPaymentsPaisa)}")
                        appendLine("Pending Fees: ${ErpMoney.formatRs(metrics.pendingFeesPaisa)}")
                        appendLine("Expenses: ${ErpMoney.formatRs(metrics.activeExpensesPaisa)}")
                        appendLine("Payroll Paid: ${ErpMoney.formatRs(metrics.monthlyPayrollPaidPaisa)} (Pending: ${ErpMoney.formatRs(metrics.monthlyPayrollPendingPaisa)})")
                        appendLine("Net Surplus: ${ErpMoney.formatRs(metrics.netSurplusPaisa)}")
                    }
                    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_SUBJECT, "ITFI Summary Report"); putExtra(Intent.EXTRA_TEXT, report) }, "Export Executive Report"))
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Export / Share Summary Report")
            }
        }
    }
}

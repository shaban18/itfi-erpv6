package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.local.ChartAccountEntity
import com.example.data.local.DiscountScholarshipEntity
import com.example.data.local.FeePlanEntity
import com.example.data.local.InstallmentEntity
import com.example.data.local.InvoiceEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.RefundEntity
import com.example.domain.FinancialStatementsSnapshot
import com.example.domain.StudentDto
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalItfiColors

/**
 * Fee Plans, Student Invoices, Installments, Discounts/Scholarships, Payment Allocation & Refunds.
 * Strictly integer paisa arithmetic.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeePlansAndInvoicesScreen(
    feePlans: List<FeePlanEntity>,
    invoices: List<InvoiceEntity>,
    installments: List<InstallmentEntity>,
    discounts: List<DiscountScholarshipEntity>,
    refunds: List<RefundEntity>,
    students: List<StudentDto>,
    canWrite: Boolean,
    onCreateFeePlan: (String, String, String, Int, Long, Int) -> Unit,
    onCreateInvoice: (String, String, String, Long, Long, Int, String) -> Unit,
    onAllocatePayment: (String, Long, String) -> Unit,
    onRecordRefund: (String, String, String, Long, String, String) -> Unit,
) {
    val colors = LocalItfiColors.current
    var tab by remember { mutableIntStateOf(0) }
    var showPlanDialog by remember { mutableStateOf(false) }
    var showInvoiceDialog by remember { mutableStateOf(false) }
    var allocatingInvoice by remember { mutableStateOf<InvoiceEntity?>(null) }
    var showRefundDialog by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            if (canWrite) {
                FloatingActionButton(
                    onClick = {
                        when (tab) {
                            1 -> showPlanDialog = true
                            2 -> showRefundDialog = true
                            else -> showInvoiceDialog = true
                        }
                    },
                    modifier = Modifier.testTag("billing_fab"),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add billing record")
                }
            }
        },
    ) { pad ->
        Column(modifier = Modifier.fillMaxSize().padding(pad).padding(horizontal = 16.dp)) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Invoices (${invoices.size})") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Fee Plans (${feePlans.size})") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Discounts & Refunds") })
            }
            Spacer(modifier = Modifier.height(10.dp))

            when (tab) {
                0 -> if (invoices.isEmpty()) {
                    EmptyStatePanel(
                        icon = Icons.Outlined.Receipt,
                        title = "No Invoices Created",
                        message = "Generate student invoices with exact installment splits and automatic double-entry accrual journals.",
                    )
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 84.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(invoices, key = { it.id }) { inv ->
                            val remaining = (inv.totalPaisa - inv.paidPaisa).coerceAtLeast(0L)
                            val invInsts = installments.filter { it.invoiceId == inv.id }
                            Card(
                                modifier = Modifier.fillMaxWidth().testTag("invoice_card_${inv.id}"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(inv.invoiceNumber, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                            Text("${inv.studentName} · ${inv.courseName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        val badgeColors = when (inv.status) {
                                            "PAID" -> colors.successContainer to colors.onSuccessContainer
                                            "PARTIAL" -> colors.warningContainer to colors.onWarningContainer
                                            else -> colors.dangerContainer to colors.onDangerContainer
                                        }
                                        StatusBadge(inv.status, badgeColors.first, badgeColors.second)
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Total: ${ErpMoney.formatRs(inv.totalPaisa)}", style = MaterialTheme.typography.bodySmall)
                                        Text("Paid: ${ErpMoney.formatRs(inv.paidPaisa)}", style = MaterialTheme.typography.bodySmall, color = colors.success)
                                        Text("Due: ${ErpMoney.formatRs(remaining)}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = if (remaining > 0L) colors.danger else colors.success)
                                    }
                                    if (invInsts.isNotEmpty()) {
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            invInsts.forEach { inst ->
                                                StatusBadge(
                                                    label = "#${inst.installmentNumber} ${ErpMoney.formatRs(inst.amountPaisa)} (${inst.status})",
                                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                    if (canWrite && remaining > 0L) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                            TextButton(onClick = { allocatingInvoice = inv }) {
                                                Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.size(6.dp))
                                                Text("Allocate Payment")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> if (feePlans.isEmpty()) {
                    EmptyStatePanel(
                        icon = Icons.Outlined.AccountBalance,
                        title = "No Fee Plans Configured",
                        message = "Create reusable course fee plans with default duration and installment schedules.",
                    )
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 84.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(feePlans, key = { it.id }) { plan ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("${plan.code} · ${plan.name}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text("${plan.courseName} · ${plan.durationMonths} month(s) · ${plan.installmentCount} installment(s)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(ErpMoney.formatRs(plan.totalFeePaisa), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
                2 -> {
                    LazyColumn(contentPadding = PaddingValues(bottom = 84.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            Text("Discounts & Scholarships (${discounts.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        }
                        if (discounts.isEmpty()) {
                            item { Text("No discounts or scholarships recorded yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        } else {
                            items(discounts, key = { it.id }) { d ->
                                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column {
                                            Text("${d.kind}: ${d.studentName}", style = MaterialTheme.typography.labelLarge)
                                            Text(d.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(ErpMoney.formatRs(d.amountPaisa), style = MaterialTheme.typography.labelLarge, color = colors.warning)
                                    }
                                }
                            }
                        }
                        item {
                            Spacer(Modifier.height(8.dp))
                            Text("Posted Refunds (${refunds.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        }
                        if (refunds.isEmpty()) {
                            item { Text("No refunds issued.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        } else {
                            items(refunds, key = { it.id }) { r ->
                                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column {
                                            Text(r.studentName, style = MaterialTheme.typography.labelLarge)
                                            Text(r.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text("-${ErpMoney.formatRs(r.amountPaisa)}", style = MaterialTheme.typography.labelLarge, color = colors.danger)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPlanDialog) {
        var code by remember { mutableStateOf("") }
        var name by remember { mutableStateOf("") }
        var course by remember { mutableStateOf("") }
        var months by remember { mutableStateOf("3") }
        var totalRs by remember { mutableStateOf("40000") }
        var instCount by remember { mutableStateOf("2") }
        AlertDialog(
            onDismissRequest = { showPlanDialog = false },
            title = { Text("New Fee Plan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(code, { code = it }, label = { Text("Plan Code (e.g. FP-IELTS-3M)") }, singleLine = true)
                    OutlinedTextField(name, { name = it }, label = { Text("Plan Name") }, singleLine = true)
                    OutlinedTextField(course, { course = it }, label = { Text("Course") }, singleLine = true)
                    OutlinedTextField(months, { months = it }, label = { Text("Duration (Months)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(totalRs, { totalRs = it }, label = { Text("Total Fee (PKR)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    OutlinedTextField(instCount, { instCount = it }, label = { Text("Installments (1-12)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val paisa = ErpMoney.parsePaisa(totalRs) ?: return@Button
                    onCreateFeePlan(code, name, course, months.toIntOrNull() ?: 1, paisa, instCount.toIntOrNull() ?: 1)
                    showPlanDialog = false
                }) { Text("Save Plan") }
            },
            dismissButton = { TextButton(onClick = { showPlanDialog = false }) { Text("Cancel") } },
        )
    }

    if (showInvoiceDialog) {
        var studentName by remember { mutableStateOf(students.firstOrNull()?.fullName ?: "") }
        var studentId by remember { mutableStateOf(students.firstOrNull()?.id ?: "") }
        var course by remember { mutableStateOf(students.firstOrNull()?.courseName ?: "") }
        var subtotalRs by remember { mutableStateOf("20000") }
        var discountRs by remember { mutableStateOf("0") }
        var instCount by remember { mutableStateOf("2") }
        var dueDate by remember { mutableStateOf(ErpDates.todayIso()) }
        AlertDialog(
            onDismissRequest = { showInvoiceDialog = false },
            title = { Text("Create Invoice & Installments") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(studentName, { studentName = it }, label = { Text("Student Name") }, singleLine = true)
                    OutlinedTextField(course, { course = it }, label = { Text("Course") }, singleLine = true)
                    OutlinedTextField(subtotalRs, { subtotalRs = it }, label = { Text("Subtotal (PKR)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    OutlinedTextField(discountRs, { discountRs = it }, label = { Text("Discount / Scholarship (PKR)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    OutlinedTextField(instCount, { instCount = it }, label = { Text("Installments (1-12)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(dueDate, { dueDate = it }, label = { Text("Due Date (yyyy-MM-dd)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val sub = ErpMoney.parsePaisa(subtotalRs) ?: return@Button
                    val disc = ErpMoney.parsePaisa(discountRs) ?: 0L
                    onCreateInvoice(studentId, studentName, course, sub, disc, instCount.toIntOrNull() ?: 1, dueDate)
                    showInvoiceDialog = false
                }) { Text("Create & Post Journal") }
            },
            dismissButton = { TextButton(onClick = { showInvoiceDialog = false }) { Text("Cancel") } },
        )
    }

    allocatingInvoice?.let { inv ->
        val rem = (inv.totalPaisa - inv.paidPaisa).coerceAtLeast(0L)
        var amountRs by remember(inv) { mutableStateOf((rem / 100L).toString()) }
        var method by remember { mutableStateOf("CASH") }
        AlertDialog(
            onDismissRequest = { allocatingInvoice = null },
            title = { Text("Allocate Payment: ${inv.invoiceNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Remaining balance: ${ErpMoney.formatRs(rem)}", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(amountRs, { amountRs = it }, label = { Text("Amount (PKR)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("CASH", "BANK", "EASYPAISA", "JAZZCASH").forEach { m ->
                            FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) })
                        }
                    }
                    Text("Saved locally as PENDING_SYNC until cloud verification.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val p = ErpMoney.parsePaisa(amountRs) ?: return@Button
                    onAllocatePayment(inv.id, p, method)
                    allocatingInvoice = null
                }) { Text("Allocate") }
            },
            dismissButton = { TextButton(onClick = { allocatingInvoice = null }) { Text("Cancel") } },
        )
    }

    if (showRefundDialog) {
        var studentName by remember { mutableStateOf(students.firstOrNull()?.fullName ?: "") }
        var amountRs by remember { mutableStateOf("") }
        var reason by remember { mutableStateOf("") }
        var method by remember { mutableStateOf("CASH") }
        AlertDialog(
            onDismissRequest = { showRefundDialog = false },
            title = { Text("Post Immutable Refund") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(studentName, { studentName = it }, label = { Text("Student Name") }, singleLine = true)
                    OutlinedTextField(amountRs, { amountRs = it }, label = { Text("Refund Amount (PKR)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    OutlinedTextField(reason, { reason = it }, label = { Text("Audit Reason") }, singleLine = false)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("CASH", "BANK").forEach { m ->
                            FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val p = ErpMoney.parsePaisa(amountRs) ?: return@Button
                    onRecordRefund("", "", studentName, p, reason, method)
                    showRefundDialog = false
                }) { Text("Post Refund") }
            },
            dismissButton = { TextButton(onClick = { showRefundDialog = false }) { Text("Cancel") } },
        )
    }
}

/**
 * Double-Entry General Ledger, Chart of Accounts, Trial Balance, Income Statement & Balance Sheet.
 */
@Composable
fun GeneralLedgerStatementsScreen(
    chartOfAccounts: List<ChartAccountEntity>,
    journalEntries: List<JournalEntryEntity>,
    statements: FinancialStatementsSnapshot,
) {
    val colors = LocalItfiColors.current
    var tab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(10.dp))
        // Ledger Balance Integrity Banner
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = if (statements.isBalanced) colors.successContainer else colors.dangerContainer,
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = if (statements.isBalanced) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = if (statements.isBalanced) colors.success else colors.danger,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (statements.isBalanced) "Double-Entry Ledger Balanced" else "Ledger Imbalance Detected",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (statements.isBalanced) colors.onSuccessContainer else colors.onDangerContainer,
                    )
                    Text(
                        text = "Dr ${ErpMoney.formatRs(statements.totalDebitsPaisa)} = Cr ${ErpMoney.formatRs(statements.totalCreditsPaisa)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (statements.isBalanced) colors.onSuccessContainer else colors.onDangerContainer,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Statements") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Trial Bal.") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Journals (${journalEntries.size})") })
            Tab(selected = tab == 3, onClick = { tab = 3 }, text = { Text("Accounts") })
        }
        Spacer(Modifier.height(10.dp))

        when (tab) {
            0 -> LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    StatementCard(
                        title = "Income Statement (Profit & Loss)",
                        rows = listOf(
                            "Total Fee & Other Income" to ErpMoney.formatRs(statements.totalIncomePaisa),
                            "Total Expenses (incl. Discounts/Refunds)" to ErpMoney.formatRs(statements.totalExpensesPaisa),
                            "Net Surplus / (Deficit)" to ErpMoney.formatRs(statements.netProfitOrSurplusPaisa),
                        ),
                    )
                }
                item {
                    StatementCard(
                        title = "Balance Sheet Snapshot",
                        rows = listOf(
                            "Total Assets" to ErpMoney.formatRs(statements.totalAssetsPaisa),
                            "Total Liabilities" to ErpMoney.formatRs(statements.totalLiabilitiesPaisa),
                            "Institute Equity" to ErpMoney.formatRs(statements.totalEquityPaisa),
                            "Outstanding Student Invoices" to ErpMoney.formatRs(statements.totalOutstandingInvoicesPaisa),
                        ),
                    )
                }
            }
            1 -> if (statements.trialBalance.isEmpty()) {
                EmptyStatePanel(Icons.Outlined.Balance, "Trial Balance Empty", "Posted invoices, payments, expenses, and refunds automatically populate the trial balance.")
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(statements.trialBalance, key = { it.accountCode }) { row ->
                        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("${row.accountCode} · ${row.accountName}", style = MaterialTheme.typography.labelLarge)
                                    Text(row.accountType, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Dr ${ErpMoney.formatRs(row.debitTotalPaisa)}", style = MaterialTheme.typography.bodySmall)
                                    Text("Cr ${ErpMoney.formatRs(row.creditTotalPaisa)}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
            2 -> if (journalEntries.isEmpty()) {
                EmptyStatePanel(Icons.Outlined.AccountBalance, "No Journal Entries", "Every posted financial mutation generates an immutable balanced double-entry journal.")
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(journalEntries, key = { it.id }) { je ->
                        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(je.entryNumber, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                    StatusBadge(je.referenceType, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                                Text(je.description, style = MaterialTheme.typography.bodySmall)
                                Text("${je.entryDate} · Dr/Cr ${ErpMoney.formatRs(je.totalDebitPaisa)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            3 -> LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(chartOfAccounts, key = { it.code }) { acct ->
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("${acct.code} · ${acct.name}", style = MaterialTheme.typography.labelLarge)
                                Text("Normal: ${acct.normalBalance}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusBadge(acct.accountType, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatementCard(title: String, rows: List<Pair<String, String>>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            rows.forEachIndexed { idx, (label, value) ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(label, style = if (idx == rows.lastIndex) MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodyMedium)
                    Text(value, style = if (idx == rows.lastIndex) MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodyMedium, color = if (idx == rows.lastIndex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

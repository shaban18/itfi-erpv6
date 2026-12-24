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
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.BusinessRules
import com.example.domain.PaymentMethod
import com.example.domain.PaymentRecord
import com.example.domain.PaymentStatus
import com.example.domain.Student
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ItfiCard
import com.example.ui.components.ItfiSearchBar
import com.example.ui.components.StatusBadge
import com.example.ui.components.VoidReasonDialog
import com.example.ui.theme.LocalItfiColors
import com.example.ui.theme.MonoFontFamily

@Composable
fun PaymentsScreen(
    payments: List<PaymentRecord>,
    students: List<Student>,
    onRecordPayment: (studentId: String, amountInput: String, method: PaymentMethod, reference: String) -> String?,
    onVoidPayment: (paymentId: String, reason: String) -> String?,
    onOpenReceipt: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    var methodFilter by remember { mutableStateOf<PaymentMethod?>(null) }
    var showVoidedOnly by remember { mutableStateOf(false) }
    var showRecordDialog by remember { mutableStateOf(false) }
    var voidTarget by remember { mutableStateOf<PaymentRecord?>(null) }

    val activeSum = remember(payments) {
        payments.filter { it.status == PaymentStatus.ACTIVE }.sumOf { it.amountPaisa }
    }
    val voidedCount = remember(payments) {
        payments.count { it.status == PaymentStatus.VOIDED }
    }
    val filtered = remember(payments, query, methodFilter, showVoidedOnly) {
        payments.filter { p ->
            val q = query.isBlank() ||
                p.studentName.contains(query, true) ||
                p.receiptNumber.contains(query, true) ||
                (p.referenceNumber?.contains(query, true) == true)
            val m = methodFilter == null || p.method == methodFilter
            val s = !showVoidedOnly || p.status == PaymentStatus.VOIDED
            q && m && s
        }
    }
    val colors = LocalItfiColors.current

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showRecordDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("record_payment_fab"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Record fee payment")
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
                ItfiCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "Active Collections",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = BusinessRules.formatRs(activeSum),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = colors.success,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${payments.count { it.status == PaymentStatus.ACTIVE }} active",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "$voidedCount voided (audit kept)",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (voidedCount > 0) colors.danger else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item {
                ItfiSearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Search student, receipt #, or reference",
                    testTag = "payment_search_input",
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
                        selected = methodFilter == null && !showVoidedOnly,
                        onClick = { methodFilter = null; showVoidedOnly = false },
                        label = { Text("All") },
                    )
                    FilterChip(
                        selected = showVoidedOnly,
                        onClick = { showVoidedOnly = !showVoidedOnly },
                        label = { Text("Voided ($voidedCount)") },
                    )
                    PaymentMethod.entries.forEach { method ->
                        FilterChip(
                            selected = methodFilter == method,
                            onClick = { methodFilter = if (methodFilter == method) null else method },
                            label = { Text(method.label) },
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Outlined.Payments,
                        title = "No matching payments",
                        message = "Try adjusting your search or method filter.",
                    )
                }
            } else {
                items(filtered, key = { it.id }) { payment ->
                    PaymentCard(
                        payment = payment,
                        onViewReceipt = { onOpenReceipt(payment.id) },
                        onVoid = { voidTarget = payment },
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (showRecordDialog) {
        RecordPaymentDialog(
            students = students,
            onDismiss = { showRecordDialog = false },
            onConfirm = onRecordPayment,
        )
    }

    voidTarget?.let { target ->
        VoidReasonDialog(
            title = "Void Payment Receipt",
            recordLabel = target.receiptNumber,
            onDismiss = { voidTarget = null },
            onConfirm = { reason -> onVoidPayment(target.id, reason) },
        )
    }
}

@Composable
private fun PaymentCard(
    payment: PaymentRecord,
    onViewReceipt: () -> Unit,
    onVoid: () -> Unit,
) {
    val colors = LocalItfiColors.current
    val isVoided = payment.status == PaymentStatus.VOIDED

    ItfiCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = payment.studentName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = payment.receiptNumber,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = BusinessRules.formatRs(payment.amountPaisa),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        textDecoration = if (isVoided) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                    color = if (isVoided) colors.danger else MaterialTheme.colorScheme.onSurface,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusBadge(
                    label = payment.method.label,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                StatusBadge(
                    label = if (isVoided) "VOIDED" else BusinessRules.receiptCopyLabel(payment.printCount),
                    containerColor = if (isVoided) colors.dangerContainer else colors.successContainer,
                    contentColor = if (isVoided) colors.onDangerContainer else colors.onSuccessContainer,
                )
                if (!payment.referenceNumber.isNullOrBlank()) {
                    Text(
                        text = payment.referenceNumber,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (isVoided && !payment.voidReason.isNullOrBlank()) {
                Text(
                    text = "Audit reason: ${payment.voidReason}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.danger,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${payment.collectedAt} • ${payment.collectedBy}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = onViewReceipt) {
                        Icon(Icons.AutoMirrored.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Receipt")
                    }
                    if (!isVoided) {
                        TextButton(onClick = onVoid) {
                            Icon(Icons.Outlined.Block, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.danger)
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("Void", color = colors.danger)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordPaymentDialog(
    students: List<Student>,
    onDismiss: () -> Unit,
    onConfirm: (String, String, PaymentMethod, String) -> String?,
) {
    val withBalance = remember(students) { students.filter { it.balancePaisa > 0L } }
    var selectedStudent by remember { mutableStateOf(withBalance.firstOrNull() ?: students.firstOrNull()) }
    var studentExpanded by remember { mutableStateOf(false) }
    var selectedMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var methodExpanded by remember { mutableStateOf(false) }
    var amount by remember { mutableStateOf("") }
    var reference by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Collect Fee Payment", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExposedDropdownMenuBox(
                    expanded = studentExpanded,
                    onExpandedChange = { studentExpanded = !studentExpanded },
                ) {
                    OutlinedTextField(
                        value = selectedStudent?.let {
                            "${it.fullName} (Due ${BusinessRules.formatRs(it.balancePaisa)})"
                        } ?: "Select student",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Student") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = studentExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = studentExpanded,
                        onDismissRequest = { studentExpanded = false },
                    ) {
                        withBalance.forEach { st ->
                            DropdownMenuItem(
                                text = {
                                    Text("${st.fullName} • Due ${BusinessRules.formatRs(st.balancePaisa)}")
                                },
                                onClick = {
                                    selectedStudent = st
                                    studentExpanded = false
                                    error = null
                                },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it; error = null },
                    label = { Text("Amount (PKR)") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                    modifier = Modifier.fillMaxWidth(),
                )
                ExposedDropdownMenuBox(
                    expanded = methodExpanded,
                    onExpandedChange = { methodExpanded = !methodExpanded },
                ) {
                    OutlinedTextField(
                        value = selectedMethod.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Payment Method") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = methodExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = methodExpanded,
                        onDismissRequest = { methodExpanded = false },
                    ) {
                        PaymentMethod.entries.forEach { method ->
                            DropdownMenuItem(
                                text = { Text(method.label) },
                                onClick = {
                                    selectedMethod = method
                                    methodExpanded = false
                                    error = null
                                },
                            )
                        }
                    }
                }
                if (selectedMethod.requiresReference) {
                    OutlinedTextField(
                        value = reference,
                        onValueChange = { reference = it; error = null },
                        label = { Text("Transaction Reference (required)") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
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
                        selectedStudent?.id.orEmpty(),
                        amount,
                        selectedMethod,
                        reference,
                    )
                    if (err != null) {
                        error = err
                    } else {
                        onDismiss()
                    }
                },
            ) { Text("Issue Receipt") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

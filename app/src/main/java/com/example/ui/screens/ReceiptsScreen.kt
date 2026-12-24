package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.BusinessRules
import com.example.domain.PaymentRecord
import com.example.domain.PaymentStatus
import com.example.ui.components.ItfiBrandCrest
import com.example.ui.components.ItfiCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalItfiColors
import com.example.ui.theme.MonoFontFamily

@Composable
fun ReceiptsScreen(
    payments: List<PaymentRecord>,
    selectedReceiptId: String?,
    onMarkReprint: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeId by remember(selectedReceiptId, payments) {
        mutableStateOf(selectedReceiptId ?: payments.firstOrNull()?.id)
    }
    val selected = payments.firstOrNull { it.id == activeId } ?: payments.firstOrNull()
    val colors = LocalItfiColors.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (selected != null) {
            item {
                OfficialReceiptCard(
                    payment = selected,
                    onMarkReprint = { onMarkReprint(selected.id) },
                )
            }
        }
        item {
            SectionHeader(title = "All Issued Receipts (${payments.size})")
        }
        items(payments, key = { it.id }) { payment ->
            val isSelected = payment.id == selected?.id
            val isVoided = payment.status == PaymentStatus.VOIDED
            Surface(
                onClick = { activeId = payment.id },
                shape = MaterialTheme.shapes.medium,
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = payment.receiptNumber,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                        Text(
                            text = "${payment.studentName} • ${payment.collectedAt}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = BusinessRules.formatRs(payment.amountPaisa),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = if (isVoided) colors.danger else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (isVoided) "VOIDED" else BusinessRules.receiptCopyLabel(payment.printCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isVoided) colors.danger else colors.success,
                        )
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun OfficialReceiptCard(
    payment: PaymentRecord,
    onMarkReprint: () -> Unit,
) {
    val colors = LocalItfiColors.current
    val isVoided = payment.status == PaymentStatus.VOIDED

    ItfiCard(modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ItfiBrandCrest(sizeDp = 42)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ITFI Institute",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = "Kharian, Punjab, Pakistan • Official Fee Receipt",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    StatusBadge(
                        label = if (isVoided) "VOIDED" else BusinessRules.receiptCopyLabel(payment.printCount),
                        containerColor = if (isVoided) colors.dangerContainer else colors.successContainer,
                        contentColor = if (isVoided) colors.onDangerContainer else colors.onSuccessContainer,
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                ReceiptField("Receipt #", payment.receiptNumber, mono = true)
                ReceiptField("Date / Time", payment.collectedAt, mono = true)
                ReceiptField("Student", "${payment.studentName} (${payment.rollNumber})")
                ReceiptField("Batch", payment.batchCode, mono = true)
                ReceiptField("Payment Method", payment.method.label)
                if (!payment.referenceNumber.isNullOrBlank()) {
                    ReceiptField("Reference #", payment.referenceNumber, mono = true)
                }
                ReceiptField("Collected By", payment.collectedBy)

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Amount Received", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = BusinessRules.formatRs(payment.amountPaisa, includeDecimals = true),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = if (isVoided) colors.danger else MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                if (isVoided && !payment.voidReason.isNullOrBlank()) {
                    Surface(
                        color = colors.dangerContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "VOIDED: ${payment.voidReason}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onDangerContainer,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                Button(
                    onClick = onMarkReprint,
                    enabled = !isVoided,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("reprint_receipt_button"),
                ) {
                    Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = if (payment.printCount == 0) "Mark Original Printed" else "Print Copy #${payment.printCount + 1}",
                    )
                }

                Text(
                    text = "Rule 5: Server-issued sequential number • Never cached in offline static storage.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ReceiptField(
    label: String,
    value: String,
    mono: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = if (mono) MonoFontFamily else MaterialTheme.typography.labelMedium.fontFamily,
            ),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

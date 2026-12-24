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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.BusinessRules
import com.example.domain.ExpenseRecord
import com.example.domain.MonthlyFinancePoint
import com.example.domain.PaymentRecord
import com.example.domain.Student
import com.example.ui.components.CashFlowBarChart
import com.example.ui.components.ItfiCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalItfiColors
import com.example.ui.theme.MonoFontFamily

@Composable
fun ReportsScreen(
    students: List<Student>,
    payments: List<PaymentRecord>,
    expenses: List<ExpenseRecord>,
    monthlyFinance: List<MonthlyFinancePoint>,
    modifier: Modifier = Modifier,
) {
    val colors = LocalItfiColors.current
    val (activeCollections, activeExpenses) = remember(payments, expenses) {
        BusinessRules.computeTotals(payments, expenses)
    }
    val netCash = activeCollections - activeExpenses
    val expensesByCategory = remember(expenses) {
        expenses
            .filter { !it.voided }
            .groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amountPaisa } }
            .entries
            .sortedByDescending { it.value }
    }
    val outstandingByBatch = remember(students) {
        students
            .groupBy { it.batchCode }
            .mapValues { (_, list) -> list.sumOf { it.balancePaisa } }
            .entries
            .filter { it.value > 0L }
            .sortedByDescending { it.value }
    }
    val totalOutstanding = outstandingByBatch.sumOf { it.value }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                KpiMetricCard(
                    title = "Active Collections",
                    value = BusinessRules.formatRsCompact(activeCollections),
                    subtitle = "Rule 11 CSV-verified sum",
                    icon = Icons.Outlined.TrendingUp,
                    accentColor = colors.success,
                    accentContainer = colors.successContainer,
                    modifier = Modifier.weight(1f),
                )
                KpiMetricCard(
                    title = "Active Expenses",
                    value = BusinessRules.formatRsCompact(activeExpenses),
                    subtitle = "Excludes voided vouchers",
                    icon = Icons.Outlined.TrendingDown,
                    accentColor = colors.warning,
                    accentContainer = colors.warningContainer,
                    modifier = Modifier.weight(1f),
                )
            }
        }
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
                            text = "Net Ledger Cash Flow (Sample Period)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = BusinessRules.formatRs(netCash),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = if (netCash >= 0L) colors.success else colors.danger,
                        )
                    }
                    StatusBadge(
                        label = if (netCash >= 0L) "Surplus" else "Deficit",
                        containerColor = if (netCash >= 0L) colors.successContainer else colors.dangerContainer,
                        contentColor = if (netCash >= 0L) colors.onSuccessContainer else colors.onDangerContainer,
                        icon = Icons.Outlined.AccountBalance,
                    )
                }
            }
        }

        item {
            ItfiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SectionHeader(title = "Monthly Collections vs Expenses")
                    Spacer(modifier = Modifier.height(8.dp))
                    CashFlowBarChart(points = monthlyFinance)
                }
            }
        }

        item {
            ItfiCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SectionHeader(title = "Expenses by Category")
                    val maxExp = expensesByCategory.firstOrNull()?.value?.coerceAtLeast(1L) ?: 1L
                    expensesByCategory.forEach { (category, sum) ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(category.label, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = BusinessRules.formatRs(sum),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (sum.toFloat() / maxExp.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(MaterialTheme.shapes.extraSmall),
                                color = colors.warning,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        item {
            ItfiCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Outstanding Dues by Batch", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = BusinessRules.formatRs(totalOutstanding),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = colors.danger,
                        )
                    }
                    val maxDue = outstandingByBatch.firstOrNull()?.value?.coerceAtLeast(1L) ?: 1L
                    outstandingByBatch.forEach { (batchCode, due) ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = batchCode,
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                )
                                Text(
                                    text = BusinessRules.formatRs(due),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                    color = colors.warning,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (due.toFloat() / maxDue.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(MaterialTheme.shapes.extraSmall),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

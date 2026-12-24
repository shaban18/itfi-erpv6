package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.ErpMoney
import com.example.domain.MonthlyFinancePoint
import com.example.ui.theme.LocalItfiColors
import com.example.ui.theme.MonoFontFamily

/**
 * Lightweight, theme-aware Compose Canvas bar chart comparing Revenue, Expenses, and Payroll Outflow.
 */
@Composable
fun RevenueVsExpenseBarChart(
    revenuePaisa: Long,
    expensePaisa: Long,
    payrollPaidPaisa: Long,
    modifier: Modifier = Modifier,
) {
    val colors = LocalItfiColors.current
    val revenueColor = colors.success
    val expenseColor = colors.warning
    val payrollColor = colors.info
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val maxVal = maxOf(revenuePaisa, expensePaisa, payrollPaidPaisa, 1L)

    ItfiCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Financial Flow Breakdown",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
                val net = revenuePaisa - expensePaisa
                Text(
                    text = "Net ${ErpMoney.formatRs(net)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.SemiBold),
                    color = if (net >= 0L) colors.success else colors.danger,
                )
            }

            if (revenuePaisa == 0L && expensePaisa == 0L && payrollPaidPaisa == 0L) {
                Text(
                    text = "No verified revenue, expenses, or paid payroll in this period yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp),
                ) {
                    val bars = listOf(
                        revenuePaisa to revenueColor,
                        expensePaisa to expenseColor,
                        payrollPaidPaisa to payrollColor,
                    )
                    val slotWidth = size.width / bars.size
                    val barWidth = (slotWidth * 0.44f).coerceAtMost(72.dp.toPx())
                    val maxBarHeight = size.height - 8.dp.toPx()
                    val corner = CornerRadius(8.dp.toPx(), 8.dp.toPx())

                    bars.forEachIndexed { idx, (value, color) ->
                        val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(left, 4.dp.toPx()),
                            size = Size(barWidth, maxBarHeight),
                            cornerRadius = corner,
                        )
                        val ratio = (value.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                        val filledH = (maxBarHeight * ratio).coerceAtLeast(if (value > 0L) 6.dp.toPx() else 0f)
                        if (filledH > 0f) {
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(left, 4.dp.toPx() + (maxBarHeight - filledH)),
                                size = Size(barWidth, filledH),
                                cornerRadius = corner,
                            )
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    ChartLegendColumn("Revenue", ErpMoney.formatRs(revenuePaisa), revenueColor, Modifier.weight(1f))
                    ChartLegendColumn("Expenses", ErpMoney.formatRs(expensePaisa), expenseColor, Modifier.weight(1f))
                    ChartLegendColumn("Payroll", ErpMoney.formatRs(payrollPaidPaisa), payrollColor, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ChartLegendColumn(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(value, style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.SemiBold), maxLines = 1)
    }
}

/**
 * Stacked horizontal distribution bar showing today's staff attendance breakdown.
 */
@Composable
fun StaffAttendanceBreakdownBar(
    present: Int,
    late: Int,
    onLeave: Int,
    absent: Int,
    totalActive: Int,
    modifier: Modifier = Modifier,
) {
    val colors = LocalItfiColors.current
    val marked = present + late + onLeave + absent
    val unmarked = (totalActive - marked).coerceAtLeast(0)
    val denom = maxOf(totalActive, marked, 1).toFloat()

    val presentColor = colors.success
    val lateColor = colors.warning
    val leaveColor = colors.info
    val absentColor = colors.danger
    val unmarkedColor = MaterialTheme.colorScheme.surfaceVariant

    ItfiCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Staff Attendance Distribution",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = "$marked / $totalActive marked",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(unmarkedColor),
            ) {
                Canvas(modifier = Modifier.fillMaxWidth().height(14.dp)) {
                    var x = 0f
                    val segments = listOf(
                        present to presentColor,
                        late to lateColor,
                        onLeave to leaveColor,
                        absent to absentColor,
                        unmarked to unmarkedColor,
                    )
                    segments.forEach { (count, segColor) ->
                        if (count > 0) {
                            val w = (count / denom) * size.width
                            drawRect(color = segColor, topLeft = Offset(x, 0f), size = Size(w, size.height))
                            x += w
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                InlineDotStat("Present", present, presentColor)
                InlineDotStat("Late", late, lateColor)
                InlineDotStat("Leave", onLeave, leaveColor)
                InlineDotStat("Absent", absent, absentColor)
                InlineDotStat("Unmarked", unmarked, MaterialTheme.colorScheme.outline)
            }
        }
    }
}

@Composable
private fun InlineDotStat(label: String, count: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
            Text("$count", style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold))
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Multi-month grouped bar chart comparing fee collections and expenses (used by preview screens).
 */
@Composable
fun CashFlowBarChart(
    points: List<MonthlyFinancePoint>,
    modifier: Modifier = Modifier,
) {
    val colors = LocalItfiColors.current
    val collectionsColor = colors.success
    val expensesColor = colors.warning
    val maxVal = points.maxOfOrNull { maxOf(it.collectionsPaisa, it.expensesPaisa) }?.coerceAtLeast(1L) ?: 1L

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (points.isEmpty()) {
            Text(
                text = "No monthly cash flow data available.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
            ) {
                val groupCount = points.size
                val groupWidth = size.width / groupCount
                val barWidth = (groupWidth * 0.28f).coerceAtMost(24.dp.toPx())
                val gap = (groupWidth * 0.08f).coerceAtMost(6.dp.toPx())
                val chartHeight = size.height - 8.dp.toPx()
                val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())

                points.forEachIndexed { idx, point ->
                    val centerX = idx * groupWidth + groupWidth / 2f
                    val colH = ((point.collectionsPaisa.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) * chartHeight)
                        .coerceAtLeast(if (point.collectionsPaisa > 0L) 4.dp.toPx() else 0f)
                    val expH = ((point.expensesPaisa.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) * chartHeight)
                        .coerceAtLeast(if (point.expensesPaisa > 0L) 4.dp.toPx() else 0f)

                    if (colH > 0f) {
                        drawRoundRect(
                            color = collectionsColor,
                            topLeft = Offset(centerX - barWidth - gap / 2f, size.height - colH),
                            size = Size(barWidth, colH),
                            cornerRadius = corner,
                        )
                    }
                    if (expH > 0f) {
                        drawRoundRect(
                            color = expensesColor,
                            topLeft = Offset(centerX + gap / 2f, size.height - expH),
                            size = Size(barWidth, expH),
                            cornerRadius = corner,
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                points.forEach { point ->
                    Text(
                        text = point.monthLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LegendSwatch("Collections", collectionsColor)
                LegendSwatch("Expenses", expensesColor)
            }
        }
    }
}

/**
 * Donut chart summarizing attendance counts across present, late, absent, and excused statuses.
 */
@Composable
fun AttendanceDonutChart(
    presentCount: Int,
    lateCount: Int,
    absentCount: Int,
    excusedCount: Int,
    modifier: Modifier = Modifier,
) {
    val colors = LocalItfiColors.current
    val total = presentCount + lateCount + absentCount + excusedCount
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val segments = listOf(
        Triple("Present", presentCount, colors.success),
        Triple("Late", lateCount, colors.warning),
        Triple("Absent", absentCount, colors.danger),
        Triple("Excused", excusedCount, colors.info),
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Box(modifier = Modifier.size(116.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(116.dp)) {
                val strokeWidth = 16.dp.toPx()
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Butt)

                if (total <= 0) {
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = stroke,
                    )
                } else {
                    var startAngle = -90f
                    segments.forEach { (_, count, segColor) ->
                        if (count > 0) {
                            val sweep = (count.toFloat() / total.toFloat()) * 360f
                            drawArc(
                                color = segColor,
                                startAngle = startAngle,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = stroke,
                            )
                            startAngle += sweep
                        }
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val pct = if (total > 0) ((presentCount + lateCount) * 100) / total else 0
                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Text(
                    text = "Attendance",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            segments.forEach { (label, count, color) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LegendSwatch(label, color)
                    Text(
                        text = "$count",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendSwatch(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}


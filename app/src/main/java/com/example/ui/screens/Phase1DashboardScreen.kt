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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.ErpDates
import com.example.core.ErpMoney
import com.example.core.InstituteConstants
import com.example.domain.LiveDashboardMetrics
import com.example.domain.AuditLogDto
import com.example.domain.CourseDto
import com.example.domain.DashboardDateFilter
import com.example.domain.ErpDestination
import com.example.domain.InstituteSettingsDto
import com.example.domain.UserAccountDto
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ItfiBrandCrest
import com.example.ui.components.ItfiCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.RevenueVsExpenseBarChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.StaffAttendanceBreakdownBar
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalItfiColors
import com.example.ui.theme.MonoFontFamily

@Composable
fun Phase1DashboardScreen(
    account: UserAccountDto,
    isAdmin: Boolean,
    settings: InstituteSettingsDto?,
    metrics: LiveDashboardMetrics,
    dateFilter: DashboardDateFilter,
    courses: List<CourseDto>,
    recentLogs: List<AuditLogDto>,
    pendingOutboxCount: Int,
    isBusy: Boolean,
    onSelectDateFilter: (DashboardDateFilter) -> Unit,
    onInitializeInstitute: () -> Unit,
    onNavigate: (ErpDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalItfiColors.current
    val needsSetup = isAdmin && (!metrics.hasSettingsInitialized || courses.isEmpty())

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 1040.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Brand & User Executive Header
        item {
            ItfiCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    ItfiBrandCrest(sizeDp = 52)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ITFI Institute ERP",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = settings?.instituteName?.ifBlank { InstituteConstants.INSTITUTE_NAME } ?: InstituteConstants.INSTITUTE_NAME,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusBadge(
                                label = "${ErpDates.todayDisplay()} • PKT",
                                containerColor = colors.infoContainer,
                                contentColor = colors.onInfoContainer,
                            )
                            StatusBadge(
                                label = if (pendingOutboxCount > 0) "$pendingOutboxCount queued" else "Local SQLite",
                                containerColor = if (pendingOutboxCount > 0) colors.warningContainer else colors.successContainer,
                                contentColor = if (pendingOutboxCount > 0) colors.onWarningContainer else colors.onSuccessContainer,
                                icon = if (pendingOutboxCount > 0) Icons.Outlined.CloudSync else Icons.Outlined.CloudDone,
                            )
                        }
                    }
                }
            }
        }

        // First-Run Setup CTA
        if (needsSetup) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.RocketLaunch, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Complete Institute Initialization", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        }
                        Text(
                            text = "Configure official ITFI Kharian settings (working hours 09:00–17:00 PKT, PKR, Asia/Karachi) and load the 14 official courses into the local database.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Button(
                            onClick = onInitializeInstitute,
                            enabled = !isBusy,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("initialize_institute_button"),
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Initializing...")
                            } else {
                                Text("Initialize ITFI Settings & 14 Courses")
                            }
                        }
                    }
                }
            }
        }

        // Quick Operational Actions
        item {
            SectionHeader(title = "Quick Actions")
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onNavigate(ErpDestination.TEACHER_ATTENDANCE) },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("quick_staff_attendance"),
                ) {
                    Icon(Icons.Outlined.EventAvailable, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Check-In", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onNavigate(ErpDestination.GLOBAL_SEARCH) },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("quick_global_search"),
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Search", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onNavigate(ErpDestination.STUDENTS) },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("quick_students"),
                ) {
                    Icon(Icons.Outlined.School, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Students", maxLines = 1)
                }
            }
        }

        // Date Filter Strip for Executive Figures
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DashboardDateFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = dateFilter == filter,
                        onClick = { onSelectDateFilter(filter) },
                        label = { Text(filter.label) },
                        modifier = Modifier.testTag("dashboard_filter_${filter.name.lowercase()}"),
                    )
                }
            }
        }

        // Live KPI Grid
        item { SectionHeader(title = if (metrics.isLoading) "Loading Live Figures..." else "Live Institute Overview") }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard(
                    title = "Active Students",
                    value = metrics.activeStudents.toString(),
                    subtitle = "${metrics.totalStudents} total • ${metrics.newAdmissionsCount} new enquiries",
                    icon = Icons.Outlined.School,
                    accentColor = MaterialTheme.colorScheme.primary,
                    accentContainer = colors.infoContainer,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(ErpDestination.STUDENTS) },
                )
                KpiMetricCard(
                    title = "Teachers & Staff",
                    value = metrics.totalActiveEmployees.toString(),
                    subtitle = "${metrics.activeTeachers} active teachers",
                    icon = Icons.Outlined.Groups,
                    accentColor = colors.success,
                    accentContainer = colors.successContainer,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(ErpDestination.EMPLOYEES) },
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard(
                    title = "Staff Att. Today",
                    value = "${metrics.staffAttendanceCompletionPercent}%",
                    subtitle = "${metrics.staffPresentToday} P • ${metrics.staffLateToday} L • ${metrics.staffOnLeaveToday} LV",
                    icon = Icons.Outlined.EventAvailable,
                    accentColor = colors.success,
                    accentContainer = colors.successContainer,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(ErpDestination.TEACHER_ATTENDANCE) },
                )
                KpiMetricCard(
                    title = "Student Att. Today",
                    value = if (metrics.studentAttendanceTodayTotal == 0) "—" else "${metrics.studentAttendanceTodayPercent}%",
                    subtitle = "${metrics.studentAttendanceTodayPresent}/${metrics.studentAttendanceTodayTotal} present today",
                    icon = Icons.Outlined.CalendarMonth,
                    accentColor = colors.info,
                    accentContainer = colors.infoContainer,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(ErpDestination.ATTENDANCE) },
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard(
                    title = "Revenue (${dateFilter.label})",
                    value = ErpMoney.formatRs(metrics.verifiedPaymentsPaisa),
                    subtitle = "Pending fees: ${ErpMoney.formatRs(metrics.pendingFeesPaisa)}",
                    icon = Icons.Outlined.Payments,
                    accentColor = colors.success,
                    accentContainer = colors.successContainer,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(ErpDestination.FINANCE) },
                )
                KpiMetricCard(
                    title = "Expenses (${dateFilter.label})",
                    value = ErpMoney.formatRs(metrics.activeExpensesPaisa),
                    subtitle = "Net: ${ErpMoney.formatRs(metrics.netSurplusPaisa)}",
                    icon = Icons.Outlined.AccountBalanceWallet,
                    accentColor = colors.warning,
                    accentContainer = colors.warningContainer,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(ErpDestination.CASHBOOK) },
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard(
                    title = "Payroll Paid",
                    value = ErpMoney.formatRs(metrics.monthlyPayrollPaidPaisa),
                    subtitle = "Pending: ${ErpMoney.formatRs(metrics.monthlyPayrollPendingPaisa)}",
                    icon = Icons.Outlined.Badge,
                    accentColor = colors.info,
                    accentContainer = colors.infoContainer,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(ErpDestination.PAYROLL) },
                )
                KpiMetricCard(
                    title = "Pending Leaves",
                    value = "${metrics.pendingLeaveRequests}",
                    subtitle = "${metrics.pendingPaymentsCount} payments pending",
                    icon = Icons.Outlined.WarningAmber,
                    accentColor = colors.warning,
                    accentContainer = colors.warningContainer,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(ErpDestination.LEAVE_MANAGEMENT) },
                )
            }
        }

        // Visual Analytics Charts
        item {
            RevenueVsExpenseBarChart(
                revenuePaisa = metrics.verifiedPaymentsPaisa,
                expensePaisa = metrics.activeExpensesPaisa,
                payrollPaidPaisa = metrics.monthlyPayrollPaidPaisa,
            )
        }
        item {
            StaffAttendanceBreakdownBar(
                present = metrics.staffPresentToday,
                late = metrics.staffLateToday,
                onLeave = metrics.staffOnLeaveToday,
                absent = metrics.staffAbsentToday,
                totalActive = metrics.totalActiveEmployees,
            )
        }

        // Attention Alerts
        val hasAlerts = metrics.pendingLeaveRequests > 0 || metrics.pendingPaymentsCount > 0 || !metrics.hasSettingsInitialized
        if (hasAlerts) {
            item { SectionHeader(title = "Needs Attention") }
            item {
                ItfiCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (metrics.pendingLeaveRequests > 0) {
                            DashboardAlertRow("${metrics.pendingLeaveRequests} leave request(s) awaiting decision", "Open") {
                                onNavigate(ErpDestination.LEAVE_MANAGEMENT)
                            }
                        }
                        if (metrics.pendingPaymentsCount > 0) {
                            DashboardAlertRow("${metrics.pendingPaymentsCount} fee payment(s) pending verification", "Verify") {
                                onNavigate(ErpDestination.FINANCE)
                            }
                        }
                        if (!metrics.hasSettingsInitialized) {
                            DashboardAlertRow("Institute profile & working hours not initialized yet", "Setup") {
                                onNavigate(ErpDestination.SETTINGS)
                            }
                        }
                    }
                }
            }
        }

        // Recent Live Activities from Audit Trail
        item {
            SectionHeader(
                title = "Recent Activities",
                actionLabel = "View All",
                onActionClick = { onNavigate(ErpDestination.AUDIT_LOGS) },
            )
        }
        if (recentLogs.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Outlined.CheckCircle,
                    title = "No Recent Activity",
                    message = "Check-ins, staff updates, student enrollments, and financial entries appear here automatically.",
                )
            }
        } else {
            item {
                ItfiCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        recentLogs.take(5).forEachIndexed { idx, log ->
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        log.action,
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        log.createdAt?.toDate()?.time?.let { ErpDates.formatDisplayDate(it) } ?: "Now",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (log.reason.isNotBlank()) {
                                    Text(log.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (idx < recentLogs.take(5).lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun DashboardAlertRow(
    text: String,
    cta: String,
    onClick: () -> Unit,
) {
    val colors = LocalItfiColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Icons.Outlined.TrendingUp, contentDescription = null, tint = colors.warning, modifier = Modifier.size(18.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        OutlinedButton(onClick = onClick, shape = RoundedCornerShape(10.dp)) {
            Text(cta, style = MaterialTheme.typography.labelSmall)
        }
    }
}

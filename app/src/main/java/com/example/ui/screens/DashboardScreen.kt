package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.ActivityLogItem
import com.example.domain.AppScreen
import com.example.domain.AttendanceStatus
import com.example.domain.BusinessRules
import com.example.domain.DashboardMetrics
import com.example.domain.InstituteUiState
import com.example.ui.components.AttendanceDonutChart
import com.example.ui.components.CashFlowBarChart
import com.example.ui.components.InfoBannerStrip
import com.example.ui.components.ItfiCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalItfiColors
import com.example.ui.theme.MonoFontFamily

@Composable
fun DashboardScreen(
    state: InstituteUiState,
    metrics: DashboardMetrics,
    onNavigate: (AppScreen) -> Unit,
    onSyncNow: () -> Unit,
    onDismissBanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalItfiColors.current
    val allAttendance = state.attendanceByBatch.values.flatten()
    val presentCount = allAttendance.count { it.status == AttendanceStatus.PRESENT }
    val lateCount = allAttendance.count { it.status == AttendanceStatus.LATE }
    val excusedCount = allAttendance.count { it.status == AttendanceStatus.EXCUSED }
    val absentCount = allAttendance.count { it.status == AttendanceStatus.ABSENT }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (state.statusBanner != null) {
            item {
                InfoBannerStrip(
                    message = state.statusBanner,
                    onDismiss = onDismissBanner,
                )
            }
        }

        // Executive Hero Summary Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF1A4F8B),
                                Color(0xFF0E2D55),
                            ),
                        ),
                    )
                    .padding(18.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Assalam-o-Alaikum, ${state.currentUser.fullName.substringBefore(" ")}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "ITFI Kharian Campus • Dec 23, 2026",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD5E4F7),
                            )
                        }
                        StatusBadge(
                            label = state.currentUser.role.badgeCode,
                            containerColor = Color(0x33FFFFFF),
                            contentColor = Color.White,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Column {
                            Text(
                                text = "Net Cash Position (MTD)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFC5DAF5),
                            )
                            Text(
                                text = BusinessRules.formatRs(metrics.netCashPaisa),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = Color.White,
                            )
                        }
                        Surface(
                            onClick = { onNavigate(AppScreen.REPORTS) },
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0x2BFFFFFF),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.TrendingUp,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = Color(0xFF6EE7B7),
                                )
                                Text(
                                    text = "View Reports",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2x2 KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    KpiMetricCard(
                        title = "Active Students",
                        value = metrics.activeStudents.toString(),
                        subtitle = "${metrics.activeBatches} active batches",
                        icon = Icons.Outlined.School,
                        accentColor = MaterialTheme.colorScheme.primary,
                        accentContainer = MaterialTheme.colorScheme.primaryContainer,
                        onClick = { onNavigate(AppScreen.STUDENTS) },
                        modifier = Modifier.weight(1f),
                    )
                    KpiMetricCard(
                        title = "Today's Attendance",
                        value = "${metrics.todayAttendancePercent}%",
                        subtitle = "${metrics.presentToday}/${metrics.totalScheduledToday} present/late",
                        icon = Icons.Outlined.CheckCircle,
                        accentColor = colors.success,
                        accentContainer = colors.successContainer,
                        onClick = { onNavigate(AppScreen.ATTENDANCE) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    KpiMetricCard(
                        title = "Collections",
                        value = BusinessRules.formatRsCompact(metrics.monthCollectionsPaisa),
                        subtitle = "${state.payments.count { it.status.label == "Active" }} active receipts",
                        icon = Icons.Outlined.Payments,
                        accentColor = colors.success,
                        accentContainer = colors.successContainer,
                        onClick = { onNavigate(AppScreen.PAYMENTS) },
                        modifier = Modifier.weight(1f),
                    )
                    KpiMetricCard(
                        title = "Outstanding Dues",
                        value = BusinessRules.formatRsCompact(metrics.totalOutstandingPaisa),
                        subtitle = "Expenses: ${BusinessRules.formatRsCompact(metrics.monthExpensesPaisa)}",
                        icon = Icons.Outlined.PendingActions,
                        accentColor = colors.warning,
                        accentContainer = colors.warningContainer,
                        onClick = { onNavigate(AppScreen.EXPENSES) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Pending offline sync alert card
        if (metrics.pendingSyncCount > 0) {
            item {
                Surface(
                    onClick = onSyncNow,
                    shape = MaterialTheme.shapes.medium,
                    color = colors.warningContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_sync_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = colors.onWarningContainer,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${metrics.pendingSyncCount} attendance records queued offline",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.onWarningContainer,
                            )
                            Text(
                                text = "Tap to simulate syncing queued records.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onWarningContainer.copy(alpha = 0.85f),
                            )
                        }
                        Text(
                            text = "Sync",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onWarningContainer,
                        )
                    }
                }
            }
        }

        // Quick Module Shortcuts
        item {
            SectionHeader(title = "Institute Modules")
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuickActionTile("Batches", Icons.Outlined.CalendarMonth, Modifier.weight(1f)) {
                    onNavigate(AppScreen.BATCHES)
                }
                QuickActionTile("Expenses", Icons.Outlined.AccountBalanceWallet, Modifier.weight(1f)) {
                    onNavigate(AppScreen.EXPENSES)
                }
                QuickActionTile("Staff", Icons.Outlined.Groups, Modifier.weight(1f)) {
                    onNavigate(AppScreen.STAFF)
                }
                QuickActionTile("Receipts", Icons.AutoMirrored.Outlined.ReceiptLong, Modifier.weight(1f)) {
                    onNavigate(AppScreen.RECEIPTS)
                }
            }
        }

        // Cash Flow Visualization
        item {
            ItfiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SectionHeader(
                        title = "6-Month Cash Flow",
                        actionLabel = "Reports",
                        onActionClick = { onNavigate(AppScreen.REPORTS) },
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    CashFlowBarChart(points = state.monthlyFinance)
                }
            }
        }

        // Attendance Distribution Chart
        item {
            ItfiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SectionHeader(
                        title = "Attendance Snapshot",
                        actionLabel = "Take Roll",
                        onActionClick = { onNavigate(AppScreen.ATTENDANCE) },
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    AttendanceDonutChart(
                        presentCount = presentCount,
                        lateCount = lateCount,
                        absentCount = absentCount,
                        excusedCount = excusedCount,
                    )
                }
            }
        }

        // Recent Activity & Audit Trail
        item {
            SectionHeader(
                title = "Recent Activity & Audit Log",
                actionLabel = "Payments",
                onActionClick = { onNavigate(AppScreen.PAYMENTS) },
            )
        }
        item {
            ItfiCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    state.recentActivities.take(5).forEachIndexed { idx, act ->
                        ActivityRow(item = act)
                        if (idx < state.recentActivities.take(5).lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    ItfiCard(
        modifier = modifier.testTag("quick_action_${label.lowercase()}"),
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    modifier = Modifier.size(19.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ActivityRow(item: ActivityLogItem) {
    val colors = LocalItfiColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(if (item.isWarning) colors.warning else colors.success),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.action,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${item.target} • by ${item.actor}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = item.timestamp,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

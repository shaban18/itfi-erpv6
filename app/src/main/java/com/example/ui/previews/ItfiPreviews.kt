package com.example.ui.previews

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.domain.AppScreen
import com.example.domain.DashboardMetrics
import com.example.domain.InstituteUiState
import com.example.domain.PreviewData
import com.example.ui.AuthenticatedShell
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.BatchesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.PaymentsScreen
import com.example.ui.screens.ReceiptsScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.StaffScreen
import com.example.ui.screens.StudentsScreen
import com.example.ui.theme.ItfiInstituteTheme

@Preview(name = "Light", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO, widthDp = 412, heightDp = 915)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 412, heightDp = 915)
annotation class ItfiThemePreviews

private val sampleMetrics = DashboardMetrics(
    activeStudents = 7,
    activeBatches = 5,
    todayAttendancePercent = 82,
    presentToday = 13,
    totalScheduledToday = 16,
    monthCollectionsPaisa = 89_500_00L,
    monthExpensesPaisa = 323_100_00L,
    totalOutstandingPaisa = 83_000_00L,
    pendingSyncCount = 2,
)

private val sampleState = InstituteUiState()

@ItfiThemePreviews
@Composable
fun DashboardScreenPreview() {
    ItfiInstituteTheme {
        AuthenticatedShell(
            state = sampleState.copy(currentScreen = AppScreen.DASHBOARD),
            isDark = false,
            onToggleTheme = {},
            onNavigate = {},
            onBack = {},
            onSyncNow = {},
            onDismissBanner = {},
            onSignOut = {},
        ) {
            DashboardScreen(
                state = sampleState,
                metrics = sampleMetrics,
                onNavigate = {},
                onSyncNow = {},
                onDismissBanner = {},
            )
        }
    }
}

@Preview(name = "Tablet Dashboard", showBackground = true, widthDp = 900, heightDp = 700)
@Composable
fun DashboardTabletPreview() {
    ItfiInstituteTheme {
        AuthenticatedShell(
            state = sampleState.copy(currentScreen = AppScreen.DASHBOARD),
            isDark = false,
            onToggleTheme = {},
            onNavigate = {},
            onBack = {},
            onSyncNow = {},
            onDismissBanner = {},
            onSignOut = {},
        ) {
            DashboardScreen(
                state = sampleState,
                metrics = sampleMetrics,
                onNavigate = {},
                onSyncNow = {},
                onDismissBanner = {},
            )
        }
    }
}

@ItfiThemePreviews
@Composable
fun StudentsScreenPreview() {
    ItfiInstituteTheme {
        StudentsScreen(
            students = PreviewData.students,
            batches = PreviewData.batches,
            onRegisterStudent = { _, _, _, _, _ -> null },
            onCollectFeeForStudent = {},
        )
    }
}

@ItfiThemePreviews
@Composable
fun AttendanceScreenPreview() {
    ItfiInstituteTheme {
        AttendanceScreen(
            currentUser = PreviewData.staff.first(),
            batches = PreviewData.batches,
            selectedBatchId = "b1",
            attendanceByBatch = PreviewData.attendanceByBatch,
            staffAttendance = PreviewData.staffAttendance,
            pendingSyncCount = 2,
            onSelectBatch = {},
            onMarkAttendance = { _, _, _ -> },
            onMarkAllPresent = {},
            onSyncQueue = {},
        )
    }
}

@ItfiThemePreviews
@Composable
fun BatchesScreenPreview() {
    ItfiInstituteTheme {
        BatchesScreen(
            batches = PreviewData.batches,
            courses = PreviewData.courses,
            onOpenBatchAttendance = {},
        )
    }
}

@ItfiThemePreviews
@Composable
fun PaymentsScreenPreview() {
    ItfiInstituteTheme {
        PaymentsScreen(
            payments = PreviewData.payments,
            students = PreviewData.students,
            onRecordPayment = { _, _, _, _ -> null },
            onVoidPayment = { _, _ -> null },
            onOpenReceipt = {},
        )
    }
}

@ItfiThemePreviews
@Composable
fun ExpensesScreenPreview() {
    ItfiInstituteTheme {
        ExpensesScreen(
            expenses = PreviewData.expenses,
            onAddExpense = { _, _, _, _, _ -> null },
            onVoidExpense = { _, _ -> null },
        )
    }
}

@ItfiThemePreviews
@Composable
fun ReportsScreenPreview() {
    ItfiInstituteTheme {
        ReportsScreen(
            students = PreviewData.students,
            payments = PreviewData.payments,
            expenses = PreviewData.expenses,
            monthlyFinance = PreviewData.monthlyFinance,
        )
    }
}

@ItfiThemePreviews
@Composable
fun StaffScreenPreview() {
    ItfiInstituteTheme {
        StaffScreen(
            currentUser = PreviewData.staff.first(),
            staff = PreviewData.staff,
            onToggleActive = { null },
            onAddStaff = { _, _, _, _, _ -> null },
            onSwitchPreviewRole = {},
        )
    }
}

@ItfiThemePreviews
@Composable
fun ReceiptsScreenPreview() {
    ItfiInstituteTheme {
        ReceiptsScreen(
            payments = PreviewData.payments,
            selectedReceiptId = PreviewData.payments.first().id,
            onMarkReprint = {},
        )
    }
}

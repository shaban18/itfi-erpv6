package com.example.domain

/**
 * Live aggregated KPI snapshot computed directly from persisted ERP records.
 */
data class LiveDashboardMetrics(
    val isLoading: Boolean = false,
    val totalStudents: Int = 0,
    val activeStudents: Int = 0,
    val newAdmissionsCount: Int = 0,
    val totalActiveEmployees: Int = 0,
    val activeTeachers: Int = 0,
    val staffPresentToday: Int = 0,
    val staffLateToday: Int = 0,
    val staffOnLeaveToday: Int = 0,
    val staffAbsentToday: Int = 0,
    val studentAttendanceTodayPresent: Int = 0,
    val studentAttendanceTodayTotal: Int = 0,
    val pendingApprovalUsers: Int = 0,
    val pendingLeaveRequests: Int = 0,
    val pendingPaymentsCount: Int = 0,
    val pendingFeesPaisa: Long = 0L,
    val verifiedPaymentsPaisa: Long = 0L,
    val activeExpensesPaisa: Long = 0L,
    val monthlyPayrollPaidPaisa: Long = 0L,
    val monthlyPayrollPendingPaisa: Long = 0L,
    val totalCourses: Int = 0,
    val hasSettingsInitialized: Boolean = false,
    val error: String? = null,
) {
    val netSurplusPaisa: Long get() = verifiedPaymentsPaisa - activeExpensesPaisa
    val staffMarkedToday: Int get() = staffPresentToday + staffLateToday + staffOnLeaveToday + staffAbsentToday
    val staffAttendanceCompletionPercent: Int
        get() = if (totalActiveEmployees == 0) 0 else ((staffMarkedToday * 100) / totalActiveEmployees).coerceIn(0, 100)
    val studentAttendanceTodayPercent: Int
        get() = if (studentAttendanceTodayTotal == 0) 0
        else ((studentAttendanceTodayPresent * 100) / studentAttendanceTodayTotal).coerceIn(0, 100)
}

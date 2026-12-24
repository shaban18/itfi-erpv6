package com.example.domain

enum class StaffRole(val displayName: String, val badgeCode: String) {
    SUPER_ADMIN("Super Administrator", "SUPER ADMIN"),
    ADMIN("Institute Admin", "ADMIN"),
    ACCOUNTANT("Accountant", "ACCOUNTANT"),
    TEACHER("Teacher", "TEACHER"),
    ATTENDANCE_OFFICER("Attendance Officer", "ATTENDANCE"),
    RECEPTIONIST("Receptionist", "RECEPTION"),
}

enum class StudentStatus(val label: String) {
    ACTIVE("Active"),
    GRADUATED("Graduated"),
    PAUSED("Paused"),
    DROPPED("Dropped"),
}

enum class AttendanceStatus(val label: String, val shortCode: String) {
    PRESENT("Present", "P"),
    ABSENT("Absent", "A"),
    LATE("Late", "L"),
    EXCUSED("Excused", "E"),
}

enum class PaymentMethod(val label: String, val requiresReference: Boolean) {
    CASH("Cash", false),
    BANK_TRANSFER("Bank Transfer", true),
    JAZZCASH("JazzCash", true),
    EASYPAISA("Easypaisa", true),
    ONLINE("Online Portal", true),
}

enum class PaymentStatus(val label: String) {
    ACTIVE("Active"),
    VOIDED("Voided"),
}

enum class ExpenseCategory(val label: String) {
    SALARIES("Salaries"),
    RENT("Building Rent"),
    UTILITIES("Utilities & Power"),
    EQUIPMENT("Lab Equipment"),
    MARKETING("Marketing"),
    SUPPLIES("Office Supplies"),
    MAINTENANCE("Maintenance"),
}

enum class SyncState(val label: String) {
    SYNCED("Synced"),
    PENDING("Pending Sync"),
    OFFLINE_PREVIEW("Preview Mode"),
}

enum class AppScreen(val title: String, val shortLabel: String) {
    LOGIN("Sign In", "Login"),
    DASHBOARD("Dashboard", "Home"),
    STUDENTS("Students", "Students"),
    ATTENDANCE("Attendance", "Attendance"),
    PAYMENTS("Payments", "Payments"),
    BATCHES("Batches & Courses", "Batches"),
    EXPENSES("Expenses", "Expenses"),
    REPORTS("Reports & Analytics", "Reports"),
    STAFF("Staff & Roles", "Staff"),
    RECEIPTS("Receipts Archive", "Receipts"),
}

data class StaffMember(
    val id: String,
    val fullName: String,
    val username: String,
    val role: StaffRole,
    val phone: String,
    val email: String,
    val assignedBatchIds: List<String>,
    val active: Boolean,
    val joinedDate: String,
    val monthlySalaryPaisa: Long,
)

data class Course(
    val id: String,
    val code: String,
    val title: String,
    val department: String,
    val durationWeeks: Int,
    val standardFeePaisa: Long,
)

data class Batch(
    val id: String,
    val courseId: String,
    val courseTitle: String,
    val code: String,
    val title: String,
    val instructorName: String,
    val instructorId: String,
    val room: String,
    val scheduleDays: String,
    val timeSlot: String,
    val capacity: Int,
    val enrolledCount: Int,
    val standardFeePaisa: Long,
    val active: Boolean,
)

data class Student(
    val id: String,
    val rollNumber: String,
    val fullName: String,
    val guardianName: String,
    val phone: String,
    val guardianPhone: String,
    val cnicLastFour: String,
    val batchId: String,
    val batchCode: String,
    val courseTitle: String,
    val enrolledDate: String,
    val status: StudentStatus,
    val agreedFeePaisa: Long,
    val discountPaisa: Long,
    val paidPaisa: Long,
    val attendancePercent: Int,
) {
    val netFeePaisa: Long
        get() = (agreedFeePaisa - discountPaisa).coerceAtLeast(0L)

    val balancePaisa: Long
        get() = (netFeePaisa - paidPaisa).coerceAtLeast(0L)
}

data class AttendanceEntry(
    val studentId: String,
    val studentName: String,
    val rollNumber: String,
    val status: AttendanceStatus,
    val remarks: String = "",
    val correctionCount: Int = 0,
    val synced: Boolean = true,
)

data class StaffAttendanceEntry(
    val staffId: String,
    val fullName: String,
    val role: StaffRole,
    val date: String,
    val checkIn: String,
    val checkOut: String,
    val status: AttendanceStatus,
)

data class PaymentRecord(
    val id: String,
    val receiptNumber: String,
    val studentId: String,
    val studentName: String,
    val rollNumber: String,
    val batchCode: String,
    val amountPaisa: Long,
    val method: PaymentMethod,
    val referenceNumber: String?,
    val collectedBy: String,
    val collectedAt: String,
    val status: PaymentStatus,
    val voidReason: String? = null,
    val printCount: Int = 0,
    val idempotencyKey: String = "",
)

data class ExpenseRecord(
    val id: String,
    val voucherNumber: String,
    val title: String,
    val category: ExpenseCategory,
    val vendor: String,
    val amountPaisa: Long,
    val expenseDate: String,
    val recordedBy: String,
    val paymentMethod: PaymentMethod,
    val voided: Boolean = false,
    val voidReason: String? = null,
)

data class MonthlyFinancePoint(
    val monthLabel: String,
    val collectionsPaisa: Long,
    val expensesPaisa: Long,
)

data class ActivityLogItem(
    val id: String,
    val actor: String,
    val action: String,
    val target: String,
    val timestamp: String,
    val isWarning: Boolean = false,
)

data class DashboardMetrics(
    val activeStudents: Int,
    val activeBatches: Int,
    val todayAttendancePercent: Int,
    val presentToday: Int,
    val totalScheduledToday: Int,
    val monthCollectionsPaisa: Long,
    val monthExpensesPaisa: Long,
    val totalOutstandingPaisa: Long,
    val pendingSyncCount: Int,
) {
    val netCashPaisa: Long
        get() = monthCollectionsPaisa - monthExpensesPaisa
}

data class InstituteUiState(
    val isAuthenticated: Boolean = true,
    val currentScreen: AppScreen = AppScreen.DASHBOARD,
    val currentUser: StaffMember = PreviewData.staff.first(),
    val darkThemeOverride: Boolean? = null,
    val isPreviewMode: Boolean = true,
    val serverUrl: String = "https://api.itfi-institute.edu.pk",
    val syncState: SyncState = SyncState.OFFLINE_PREVIEW,
    val students: List<Student> = PreviewData.students,
    val courses: List<Course> = PreviewData.courses,
    val batches: List<Batch> = PreviewData.batches,
    val selectedBatchId: String = PreviewData.batches.first().id,
    val attendanceByBatch: Map<String, List<AttendanceEntry>> = PreviewData.attendanceByBatch,
    val staffAttendance: List<StaffAttendanceEntry> = PreviewData.staffAttendance,
    val payments: List<PaymentRecord> = PreviewData.payments,
    val expenses: List<ExpenseRecord> = PreviewData.expenses,
    val staff: List<StaffMember> = PreviewData.staff,
    val monthlyFinance: List<MonthlyFinancePoint> = PreviewData.monthlyFinance,
    val recentActivities: List<ActivityLogItem> = PreviewData.activities,
    val selectedReceiptId: String? = null,
    val pendingSyncItems: Int = 2,
    val statusBanner: String? = null,
    val loginError: String? = null,
)

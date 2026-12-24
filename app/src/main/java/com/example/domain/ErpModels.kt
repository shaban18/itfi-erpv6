package com.example.domain

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ErpRole(val displayName: String, val badge: String) {
    SUPER_ADMIN("Super Administrator", "SUPER ADMIN"),
    ADMIN("Administrator", "ADMIN"),
    HR_MANAGER("HR Manager", "HR"),
    ACCOUNTANT("Accountant", "ACCOUNTANT"),
    RECEPTIONIST("Receptionist", "RECEPTION"),
    TEACHER("Teacher / Trainer", "TEACHER"),
    STAFF("Administrative Staff", "STAFF"),
    CUSTOM("Custom Role", "CUSTOM"),
    PENDING("Awaiting Approval", "PENDING");

    val isSuperAdmin: Boolean get() = this == SUPER_ADMIN
    val isAdminLevel: Boolean get() = this == SUPER_ADMIN || this == ADMIN
    val isHrLevel: Boolean get() = this == SUPER_ADMIN || this == ADMIN || this == HR_MANAGER
    val isFinanceLevel: Boolean get() = this == SUPER_ADMIN || this == ADMIN || this == ACCOUNTANT

    companion object {
        fun fromRaw(raw: String?): ErpRole = when (raw?.trim()?.uppercase()) {
            "SUPER_ADMIN", "OWNER" -> SUPER_ADMIN
            "ADMIN" -> ADMIN
            "HR_MANAGER" -> HR_MANAGER
            "ACCOUNTANT" -> ACCOUNTANT
            "RECEPTIONIST" -> RECEPTIONIST
            "TEACHER", "TRAINER" -> TEACHER
            "STAFF" -> STAFF
            "CUSTOM" -> CUSTOM
            else -> PENDING
        }
    }
}

enum class AccountStatus(val label: String) {
    ACTIVE("Active"),
    PENDING_APPROVAL("Pending Approval"),
    DEACTIVATED("Deactivated");

    companion object {
        fun fromRaw(raw: String?): AccountStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING_APPROVAL
    }
}

enum class StaffAttendanceStatus(val label: String, val shortCode: String) {
    PRESENT("Present", "P"),
    ABSENT("Absent", "A"),
    LATE("Late", "L"),
    HALF_DAY("Half-Day", "HD"),
    LEAVE("Leave", "LV"),
    HOLIDAY("Holiday", "H");

    companion object {
        fun fromRaw(raw: String?): StaffAttendanceStatus =
            entries.firstOrNull { it.name == raw } ?: ABSENT
    }
}

enum class LeaveType(val label: String) {
    CASUAL("Casual Leave"),
    SICK("Sick Leave"),
    ANNUAL("Annual Leave"),
    EMERGENCY("Emergency Leave"),
    UNPAID("Unpaid Leave");

    companion object {
        fun fromRaw(raw: String?): LeaveType =
            entries.firstOrNull { it.name == raw } ?: CASUAL
    }
}

enum class PermissionAction(val code: String, val label: String) {
    ALL("ALL", "Full System Access"),
    VIEW("VIEW", "View Records"),
    CREATE("CREATE", "Create Records"),
    EDIT("EDIT", "Edit Records"),
    APPROVE("APPROVE", "Approve Workflows"),
    VERIFY("VERIFY", "Verify Payments"),
    EXPORT("EXPORT", "Export Reports"),
    ARCHIVE("ARCHIVE", "Archive Records"),
    DELETE("DELETE", "Authorized Delete"),
}

enum class SyncStatusLabel(val label: String) {
    SAVED_LOCALLY("Saved locally"),
    PENDING_SYNC("Pending synchronization"),
    SYNCED("Successfully synchronized"),
    FAILED("Failed synchronization"),
    NEEDS_ATTENTION("Requires attention"),
}

private val ALL_ACTIVE_ROLES = setOf(
    ErpRole.SUPER_ADMIN,
    ErpRole.ADMIN,
    ErpRole.HR_MANAGER,
    ErpRole.ACCOUNTANT,
    ErpRole.RECEPTIONIST,
    ErpRole.TEACHER,
    ErpRole.STAFF,
    ErpRole.CUSTOM,
)

enum class ErpDestination(
    val title: String,
    val shortLabel: String,
    val section: String,
    val allowedRoles: Set<ErpRole>,
) {
    DASHBOARD("Dashboard", "Home", "Overview", ALL_ACTIVE_ROLES),
    STUDENTS("Students", "Students", "Academics", setOf(ErpRole.SUPER_ADMIN, ErpRole.ADMIN, ErpRole.RECEPTIONIST, ErpRole.TEACHER)),
    ADMISSIONS("Admissions & Enquiries", "Enquiries", "Academics", setOf(ErpRole.SUPER_ADMIN, ErpRole.ADMIN, ErpRole.RECEPTIONIST)),
    COURSES("Courses", "Courses", "Academics", setOf(ErpRole.SUPER_ADMIN, ErpRole.ADMIN, ErpRole.RECEPTIONIST, ErpRole.TEACHER)),
    BATCHES("Batches", "Batches", "Academics", setOf(ErpRole.SUPER_ADMIN, ErpRole.ADMIN, ErpRole.TEACHER)),
    ATTENDANCE("Student Attendance", "Stu. Att.", "Academics", setOf(ErpRole.SUPER_ADMIN, ErpRole.ADMIN, ErpRole.TEACHER)),
    TIMETABLE("Timetable", "Timetable", "Academics", setOf(ErpRole.SUPER_ADMIN, ErpRole.ADMIN, ErpRole.TEACHER)),
    ACADEMIC_SESSIONS("Academic Sessions", "Sessions", "Academics", setOf(ErpRole.SUPER_ADMIN, ErpRole.ADMIN)),
    CLASS_REPORTS("Class Reports", "Class Logs", "Academics", setOf(ErpRole.SUPER_ADMIN, ErpRole.ADMIN, ErpRole.TEACHER)),

    TEACHER_ATTENDANCE("Teacher & Staff Attendance", "Staff Att.", "Staff & HR", ALL_ACTIVE_ROLES),
    EMPLOYEES("Staff & Employees", "Staff", "Staff & HR", setOf(ErpRole.SUPER_ADMIN, ErpRole.ADMIN, ErpRole.HR_MANAGER)),
    LEAVE_MANAGEMENT("Leave Management", "Leaves", "Staff & HR", ALL_ACTIVE_ROLES),
    USER_ACCOUNTS("User Accounts & Roles", "Accounts", "Staff & HR", setOf(ErpRole.SUPER_ADMIN, ErpRole.ADMIN)),

    FINANCE("Fees & Payments", "Fees", "Finance", setOf(ErpRole.SUPER_ADMIN, ErpRole.ADMIN, ErpRole.ACCOUNTANT, ErpRole.RECEPTIONIST)),
    INVOICES_BILLING("Fee Plans & Invoices", "Invoices", "Finance", setOf(ErpRole.SUPER_ADMIN, ErpRole.ADMIN, ErpRole.ACCOUNTANT, ErpRole.RECEPTIONIST)),
    RECEIPTS("Receipts", "Receipts", "Finance", setOf(ErpRole.SUPER_ADMIN, ErpRole.ADMIN, ErpRole.ACCOUNTANT, ErpRole.RECEPTIONIST)),
    EXPENSES("Expenses", "Expenses", "Finance", setOf(ErpRole.SUPER_ADMIN, ErpRole.ADMIN, ErpRole.ACCOUNTANT)),
    CASHBOOK("Cashbook", "Cashbook", "Finance", setOf(ErpRole.SUPER_ADMIN, ErpRole.ADMIN, ErpRole.ACCOUNTANT)),
    ACCOUNTING_LEDGER("General Ledger & Statements", "Ledger", "Finance", setOf(ErpRole.SUPER_ADMIN, ErpRole.ADMIN, ErpRole.ACCOUNTANT)),
    PAYROLL("Payroll", "Payroll", "Finance", setOf(ErpRole.SUPER_ADMIN, ErpRole.ADMIN, ErpRole.HR_MANAGER, ErpRole.ACCOUNTANT)),

    EXAMINATIONS("Examinations & Results", "Exams", "Performance", setOf(ErpRole.SUPER_ADMIN, ErpRole.ADMIN, ErpRole.TEACHER)),
    CERTIFICATES("Certificates", "Certs", "Performance", setOf(ErpRole.SUPER_ADMIN, ErpRole.ADMIN)),
    GERMAN_LANGUAGE("German Language (CEFR)", "German", "Performance", setOf(ErpRole.SUPER_ADMIN, ErpRole.ADMIN, ErpRole.TEACHER, ErpRole.RECEPTIONIST)),
    AUSBILDUNG("Ausbildung Tracking", "Ausbildung", "Performance", setOf(ErpRole.SUPER_ADMIN, ErpRole.ADMIN, ErpRole.RECEPTIONIST)),

    DOCUMENTS("Document Vault", "Docs", "Operations", setOf(ErpRole.SUPER_ADMIN, ErpRole.ADMIN, ErpRole.HR_MANAGER, ErpRole.ACCOUNTANT, ErpRole.RECEPTIONIST)),
    INVENTORY_ASSETS("Inventory & Assets", "Assets", "Operations", ALL_ACTIVE_ROLES),
    SYNC_CENTER("Cloud Sync & Outbox", "Sync", "Operations", ALL_ACTIVE_ROLES),

    GLOBAL_SEARCH("Global Search", "Search", "System", ALL_ACTIVE_ROLES),
    REPORTS("Reports & Analytics", "Reports", "System", setOf(ErpRole.SUPER_ADMIN, ErpRole.ADMIN, ErpRole.HR_MANAGER, ErpRole.ACCOUNTANT)),
    NOTIFICATIONS("Notifications", "Alerts", "System", ALL_ACTIVE_ROLES),
    AUDIT_LOGS("Audit Logs", "Audit", "System", setOf(ErpRole.SUPER_ADMIN, ErpRole.ADMIN, ErpRole.HR_MANAGER)),
    SETTINGS("Settings", "Settings", "System", ALL_ACTIVE_ROLES),
}

enum class DashboardDateFilter(val label: String) {
    THIS_MONTH("This Month"),
    LAST_30_DAYS("Last 30 Days"),
    ALL_TIME("All Time"),
}

@Keep
@IgnoreExtraProperties
data class UserAccountDto(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val phone: String = "",
    val department: String = "",
    val employeeId: String = "",
    val role: String = ErpRole.PENDING.name,
    val accountStatus: String = AccountStatus.PENDING_APPROVAL.name,
    val permissions: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedRole: ErpRole get() = ErpRole.fromRaw(role)
    val parsedStatus: AccountStatus get() = AccountStatus.fromRaw(accountStatus)
}

@Keep
@IgnoreExtraProperties
data class InstituteSettingsDto(
    @DocumentId val id: String = "",
    val instituteName: String = "",
    val tagline: String = "",
    val address: String = "",
    val phone: String = "",
    val email: String = "",
    val website: String = "",
    val currencyCode: String = "PKR",
    val currencySymbol: String = "Rs.",
    val timezone: String = "Asia/Karachi",
    val dateFormat: String = "dd MMM yyyy",
    val attendanceWarningThreshold: Long = 75L,
    val ausbildungProgramYear: Long = 2026L,
    val workStartHHmm: String = "09:00",
    val workEndHHmm: String = "17:00",
    val lateGraceMinutes: Long = 15L,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class EmployeeDto(
    @DocumentId val id: String = "",
    val employeeCode: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = ErpRole.TEACHER.name,
    val department: String = "",
    val designation: String = "",
    val qualification: String = "",
    val joiningDate: String = "",
    val linkedAuthUid: String = "",
    val assignedCourses: String = "",
    val assignedBatches: String = "",
    val monthlySalaryPaisa: Long = 0L,
    val employmentStatus: String = "ACTIVE",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedRole: ErpRole get() = ErpRole.fromRaw(role)
    val isActive: Boolean get() = employmentStatus == "ACTIVE"
}

@Keep
@IgnoreExtraProperties
data class StaffAttendanceDto(
    @DocumentId val id: String = "",
    val employeeId: String = "",
    val employeeName: String = "",
    val employeeCode: String = "",
    val department: String = "",
    val role: String = ErpRole.TEACHER.name,
    val authUid: String = "",
    val attendanceDate: String = "",
    val monthKey: String = "",
    val status: String = StaffAttendanceStatus.PRESENT.name,
    val checkInTime: String = "",
    val checkOutTime: String = "",
    val lateMinutes: Long = 0L,
    val earlyDepartureMinutes: Long = 0L,
    val workingMinutes: Long = 0L,
    val markedByUid: String = "",
    val remarks: String = "",
    val correctionReason: String = "",
    val correctionCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedStatus: StaffAttendanceStatus get() = StaffAttendanceStatus.fromRaw(status)
    val effectiveWorkingMinutes: Int
        get() = if (workingMinutes > 0L) workingMinutes.toInt()
        else if (checkInTime.isNotBlank() && checkOutTime.isNotBlank()) {
            com.example.core.ErpDates.computeWorkingMinutes(checkInTime, checkOutTime)
        } else 0
}

@Keep
@IgnoreExtraProperties
data class LeaveRequestDto(
    @DocumentId val id: String = "",
    val employeeId: String = "",
    val employeeName: String = "",
    val authUid: String = "",
    val department: String = "",
    val leaveType: String = LeaveType.CASUAL.name,
    val startDate: String = "",
    val endDate: String = "",
    val reason: String = "",
    val status: String = "PENDING",
    val reviewedByUid: String = "",
    val reviewRemarks: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CourseDto(
    @DocumentId val id: String = "",
    val code: String = "",
    val name: String = "",
    val category: String = "",
    val description: String = "",
    val status: String = "ACTIVE",
    val feeOneMonthPaisa: Long = 20_000_00L,
    val feeTwoMonthsPaisa: Long = 30_000_00L,
    val feeThreeMonthsPaisa: Long = 40_000_00L,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StudentDto(
    @DocumentId val id: String = "",
    val studentCode: String = "",
    val fullName: String = "",
    val fatherName: String = "",
    val phone: String = "",
    val whatsapp: String = "",
    val city: String = "",
    val courseName: String = "",
    val batchName: String = "",
    val feeAgreedPaisa: Long = 0L,
    val feePaidPaisa: Long = 0L,
    val status: String = "ACTIVE",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class EnquiryDto(
    @DocumentId val id: String = "",
    val applicantName: String = "",
    val phone: String = "",
    val interestedCourse: String = "",
    val source: String = "Walk-in",
    val status: String = "NEW",
    val notes: String = "",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BatchDto(
    @DocumentId val id: String = "",
    val code: String = "",
    val name: String = "",
    val courseId: String = "",
    val courseName: String = "",
    val trainerUid: String = "",
    val trainerName: String = "",
    val scheduleText: String = "",
    val classroom: String = "",
    val capacity: Long = 25L,
    val enrolledCount: Long = 0L,
    val status: String = "ACTIVE",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StudentAttendanceDto(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val batchId: String = "",
    val attendanceDate: String = "",
    val sessionKey: String = "MAIN",
    val status: String = "PRESENT",
    val markedByUid: String = "",
    val remarks: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PaymentDto(
    @DocumentId val id: String = "",
    val receiptNumber: String = "",
    val enrollmentId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val amountPaisa: Long = 0L,
    val method: String = "CASH",
    val reference: String = "",
    val verificationStatus: String = "PENDING_VERIFICATION",
    val recordedByUid: String = "",
    val verifiedByUid: String = "",
    val reversalReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ExpenseDto(
    @DocumentId val id: String = "",
    val voucherNumber: String = "",
    val category: String = "",
    val description: String = "",
    val amountPaisa: Long = 0L,
    val method: String = "CASH",
    val recipient: String = "",
    val recordedByUid: String = "",
    val status: String = "ACTIVE",
    val reversalReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PayrollRecordDto(
    @DocumentId val id: String = "",
    val employeeId: String = "",
    val employeeName: String = "",
    val monthKey: String = "",
    val basicSalaryPaisa: Long = 0L,
    val allowancePaisa: Long = 0L,
    val deductionPaisa: Long = 0L,
    val netSalaryPaisa: Long = 0L,
    val status: String = "PENDING",
    val paymentDate: String = "",
    val recordedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ExamDto(
    @DocumentId val id: String = "",
    val title: String = "",
    val courseName: String = "",
    val batchName: String = "",
    val examDate: String = "",
    val totalMarks: Long = 100L,
    val status: String = "SCHEDULED",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ExamResultDto(
    @DocumentId val id: String = "",
    val examId: String = "",
    val examTitle: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val obtainedMarks: Long = 0L,
    val totalMarks: Long = 100L,
    val percentage: Long = 0L,
    val grade: String = "F",
    val remarks: String = "",
    val recordedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class CashbookEntry(
    val id: String,
    val referenceNumber: String,
    val title: String,
    val subtitle: String,
    val amountPaisa: Long,
    val isInflow: Boolean,
    val timestampMillis: Long,
    val status: String,
    val runningBalancePaisa: Long = 0L,
)

enum class GlobalSearchCategory(val label: String) {
    ALL("All"),
    STUDENTS("Students"),
    STAFF("Staff"),
    COURSES("Courses"),
    BATCHES("Batches"),
    PAYMENTS("Payments"),
    ATTENDANCE("Attendance"),
    CERTIFICATES("Certificates"),
}

data class GlobalSearchItem(
    val id: String,
    val category: GlobalSearchCategory,
    val title: String,
    val subtitle: String,
    val badge: String,
    val destination: ErpDestination,
)

@Keep
@IgnoreExtraProperties
data class CertificateDto(
    @DocumentId val id: String = "",
    val certificateNumber: String = "",
    val studentName: String = "",
    val courseName: String = "",
    val grade: String = "A",
    val issuedDate: String = "",
    val status: String = "ISSUED",
    val issuedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AusbildungCandidateDto(
    @DocumentId val id: String = "",
    val candidateName: String = "",
    val phone: String = "",
    val targetTrade: String = "",
    val germanLevel: String = "A1",
    val stage: String = "ENROLLED",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NotificationItemDto(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "GENERAL",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AuditLogDto(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val module: String = "",
    val recordId: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class CourseSeedSpec(
    val docId: String,
    val code: String,
    val name: String,
    val category: String,
    val description: String,
)

/** Official ITFI Institute initial course catalog (configurable after seeding). */
object OfficialCourseCatalog {
    val defaultOneMonthPaisa: Long = 20_000_00L
    val defaultTwoMonthsPaisa: Long = 30_000_00L
    val defaultThreeMonthsPaisa: Long = 40_000_00L

    val items: List<CourseSeedSpec> = listOf(
        CourseSeedSpec("crs_ms_office", "CS-01", "MS Office Management", "Computer Skills", "Word, Excel, PowerPoint, and office productivity."),
        CourseSeedSpec("crs_graphic_design", "CR-01", "Graphic Designing", "Creative", "Photoshop, Illustrator, branding, and visual media."),
        CourseSeedSpec("crs_digital_marketing", "MK-01", "Digital Marketing", "Marketing", "Meta Ads, SEO, Google Ads, and campaign analytics."),
        CourseSeedSpec("crs_web_dev", "DV-01", "Website Development", "Development", "Modern HTML, CSS, JavaScript, and responsive web apps."),
        CourseSeedSpec("crs_ai_essentials", "AI-01", "AI Essentials", "Artificial Intelligence", "Practical AI workflows, prompting, and productivity."),
        CourseSeedSpec("crs_youtube_auto", "CM-01", "YouTube Automation", "Content and Media", "Channel strategy, scripting, editing, and monetization."),
        CourseSeedSpec("crs_shopify", "EC-01", "Shopify", "Ecommerce", "Store setup, product research, and order fulfillment."),
        CourseSeedSpec("crs_amazon", "EC-02", "Amazon", "Ecommerce", "FBA/FBM seller central, listing, and PPC basics."),
        CourseSeedSpec("crs_ielts", "LG-01", "IELTS", "Languages", "Listening, Reading, Writing, and Speaking exam prep."),
        CourseSeedSpec("crs_pte", "LG-02", "PTE", "Languages", "Computer-based PTE Academic test preparation."),
        CourseSeedSpec("crs_languagecert", "LG-03", "LanguageCert", "Languages", "LanguageCert ESOL preparation and mock testing."),
        CourseSeedSpec("crs_spoken_english", "LG-04", "Spoken English", "Languages", "Fluency, pronunciation, and workplace communication."),
        CourseSeedSpec("crs_german_b1", "LG-05", "German B1", "Languages", "Goethe/TELC B1 intermediate German proficiency."),
        CourseSeedSpec("crs_german_b2", "LG-06", "German B2", "Languages", "Upper-intermediate B2 preparation for Ausbildung."),
    )
}

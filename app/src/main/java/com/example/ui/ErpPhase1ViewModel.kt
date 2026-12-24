package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ErpDates
import com.example.core.InstituteConstants
import com.example.data.local.AcademicSessionEntity
import com.example.data.local.ChartAccountEntity
import com.example.data.local.DiscountScholarshipEntity
import com.example.data.local.DocumentMetaEntity
import com.example.data.local.EnterpriseRepository
import com.example.data.local.ErpBackupManager
import com.example.data.local.FeePlanEntity
import com.example.data.local.GermanProgressEntity
import com.example.data.local.InstallmentEntity
import com.example.data.local.InventoryAssetEntity
import com.example.data.local.InvoiceEntity
import com.example.data.local.ItfiLocalDatabase
import com.example.data.local.ItfiLocalErpRepository
import com.example.data.local.JournalEntryEntity
import com.example.data.local.RefundEntity
import com.example.data.local.SyncOperationEntity
import com.example.domain.AccountStatus
import com.example.domain.AuditLogDto
import com.example.domain.FinancialStatementsSnapshot
import com.example.domain.SyncHealthSnapshot
import com.example.domain.AusbildungCandidateDto
import com.example.domain.BatchDto
import com.example.domain.CertificateDto
import com.example.domain.CourseDto
import com.example.domain.DashboardDateFilter
import com.example.domain.EmployeeDto
import com.example.domain.EnquiryDto
import com.example.domain.ErpDestination
import com.example.domain.ErpRole
import com.example.domain.ExamDto
import com.example.domain.ExamResultDto
import com.example.domain.ExpenseDto
import com.example.domain.InstituteSettingsDto
import com.example.domain.LeaveRequestDto
import com.example.domain.LeaveType
import com.example.domain.LiveDashboardMetrics
import com.example.domain.NotificationItemDto
import com.example.domain.PaymentDto
import com.example.domain.PayrollRecordDto
import com.example.domain.StaffAttendanceDto
import com.example.domain.StaffAttendanceStatus
import com.example.domain.StudentAttendanceDto
import com.example.domain.StudentDto
import com.example.domain.UserAccountDto
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface StartupState {
    data object Initializing : StartupState
    data object Ready : StartupState
    data class Failed(val message: String) : StartupState
}

/**
 * Direct-launch ViewModel for ITFI Institute ERP (Internal No-Login Mode).
 * Backed entirely by persistent on-device Room SQLite (`itfi_erp_local.db`) with atomic
 * transactions, duplicate prevention, JSON backup/restore, and CSV export support.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ErpPhase1ViewModel(
    private val db: ItfiLocalDatabase,
    private val repo: ItfiLocalErpRepository = ItfiLocalErpRepository(db),
    val enterpriseRepo: EnterpriseRepository = EnterpriseRepository(db),
) : ViewModel() {

    /** Active local operator identity (no login or verification required in internal mode). */
    val localOperatorAccount = UserAccountDto(
        id = "local_admin",
        uid = "local_admin",
        email = InstituteConstants.EMAIL,
        displayName = InstituteConstants.OWNER_BOOTSTRAP_NAME,
        role = ErpRole.SUPER_ADMIN.name,
        accountStatus = AccountStatus.ACTIVE.name,
        permissions = listOf("ALL"),
    )

    private val _startupState = MutableStateFlow<StartupState>(StartupState.Initializing)
    val startupState: StateFlow<StartupState> = _startupState.asStateFlow()

    private val _startupStatusText = MutableStateFlow("Initializing institute workspace…")
    val startupStatusText: StateFlow<String> = _startupStatusText.asStateFlow()

    private val _currentDestination = MutableStateFlow(ErpDestination.DASHBOARD)
    val currentDestination: StateFlow<ErpDestination> = _currentDestination.asStateFlow()

    private val _dateFilter = MutableStateFlow(DashboardDateFilter.THIS_MONTH)
    val dateFilter: StateFlow<DashboardDateFilter> = _dateFilter.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    // Reactive Room streams
    val settings: StateFlow<InstituteSettingsDto?> = repo.observeSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), null)

    val courses: StateFlow<List<CourseDto>> = repo.observeCourses()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val students: StateFlow<List<StudentDto>> = repo.observeStudents()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val enquiries: StateFlow<List<EnquiryDto>> = repo.observeEnquiries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val batches: StateFlow<List<BatchDto>> = repo.observeBatches()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val employees: StateFlow<List<EmployeeDto>> = repo.observeEmployees()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val staffAttendance: StateFlow<List<StaffAttendanceDto>> = repo.observeStaffAttendance()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val leaves: StateFlow<List<LeaveRequestDto>> = repo.observeLeaves()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val studentAttendance: StateFlow<List<StudentAttendanceDto>> = repo.observeStudentAttendance()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val payments: StateFlow<List<PaymentDto>> = repo.observePayments()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val expenses: StateFlow<List<ExpenseDto>> = repo.observeExpenses()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val payroll: StateFlow<List<PayrollRecordDto>> = repo.observePayroll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val exams: StateFlow<List<ExamDto>> = repo.observeExams()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val examResults: StateFlow<List<ExamResultDto>> = repo.observeExamResults()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val certificates: StateFlow<List<CertificateDto>> = repo.observeCertificates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val ausbildung: StateFlow<List<AusbildungCandidateDto>> = repo.observeAusbildung()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val notifications: StateFlow<List<NotificationItemDto>> = repo.observeNotifications()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val auditLogs: StateFlow<List<AuditLogDto>> = repo.observeAuditLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val dashboardMetrics: StateFlow<LiveDashboardMetrics> = _dateFilter
        .flatMapLatest { filter -> repo.observeDashboardMetrics(filter) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), LiveDashboardMetrics(isLoading = true))

    val pendingOutboxCount: StateFlow<Int> = db.erpDao().observePendingCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), 0)

    // Enterprise v3 streams (Double-entry accounting, billing, sessions, German CEFR, docs, assets, sync)
    val chartOfAccounts: StateFlow<List<ChartAccountEntity>> = enterpriseRepo.observeChartOfAccounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val feePlans: StateFlow<List<FeePlanEntity>> = enterpriseRepo.observeFeePlans()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val invoices: StateFlow<List<InvoiceEntity>> = enterpriseRepo.observeInvoices()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val installments: StateFlow<List<InstallmentEntity>> = enterpriseRepo.observeInstallments()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val discounts: StateFlow<List<DiscountScholarshipEntity>> = enterpriseRepo.observeDiscounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val refunds: StateFlow<List<RefundEntity>> = enterpriseRepo.observeRefunds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val journalEntries: StateFlow<List<JournalEntryEntity>> = enterpriseRepo.observeJournalEntries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val financialStatements: StateFlow<FinancialStatementsSnapshot> = enterpriseRepo.observeFinancialStatements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), FinancialStatementsSnapshot())

    val academicSessions: StateFlow<List<AcademicSessionEntity>> = enterpriseRepo.observeAcademicSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val germanProgress: StateFlow<List<GermanProgressEntity>> = enterpriseRepo.observeGermanProgress()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val documents: StateFlow<List<DocumentMetaEntity>> = enterpriseRepo.observeDocuments()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val assets: StateFlow<List<InventoryAssetEntity>> = enterpriseRepo.observeAssets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val syncOperations: StateFlow<List<SyncOperationEntity>> = enterpriseRepo.observeSyncOperations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val syncHealth: StateFlow<SyncHealthSnapshot> = enterpriseRepo.observeSyncHealth()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), SyncHealthSnapshot())

    init {
        initializeWorkspace()
    }

    fun initializeWorkspace() {
        viewModelScope.launch {
            _startupState.value = StartupState.Initializing
            _startupStatusText.value = "Preparing ERP database & chart of accounts…"
            val startMs = System.currentTimeMillis()
            enterpriseRepo.ensureDefaultsSeeded()
            repo.ensureOfficialDefaultsInitialized()
                .onSuccess {
                    _startupStatusText.value = "Workspace ready"
                    // Keep splash readable briefly without introducing an artificial long delay
                    val elapsed = System.currentTimeMillis() - startMs
                    if (elapsed < 650L) delay(650L - elapsed)
                    _startupState.value = StartupState.Ready
                }
                .onFailure { err ->
                    _startupState.value = StartupState.Failed(
                        err.localizedMessage ?: "Failed to initialize local ERP database.",
                    )
                }
        }
    }

    fun navigateTo(destination: ErpDestination) {
        _currentDestination.value = destination
    }

    fun navigateBackToDashboard() {
        _currentDestination.value = ErpDestination.DASHBOARD
    }

    fun setDateFilter(filter: DashboardDateFilter) {
        _dateFilter.value = filter
    }

    fun clearFeedback() {
        _actionMessage.value = null
        _actionError.value = null
    }

    private fun runAction(successMessage: String, block: suspend () -> Result<Any?>) {
        viewModelScope.launch {
            _isBusy.value = true
            _actionError.value = null
            _actionMessage.value = null
            block()
                .onSuccess { result ->
                    _actionMessage.value = if (result is String && result.isNotBlank()) {
                        "$successMessage ($result)"
                    } else successMessage
                }
                .onFailure { err ->
                    _actionError.value = err.localizedMessage ?: "Operation failed."
                }
            _isBusy.value = false
        }
    }

    // --- Official Setup & Settings ---
    fun initializeOfficialInstitute() = runAction("Official ITFI settings & 14 courses verified.") {
        repo.initializeOfficialInstitute()
    }

    fun saveSettings(
        instituteName: String,
        tagline: String,
        address: String,
        phone: String,
        email: String,
        website: String,
        threshold: Int,
        year: Int,
        workStart: String,
        workEnd: String,
        graceMinutes: Int,
    ) = runAction("Institute settings saved.") {
        repo.saveSettings(instituteName, tagline, address, phone, email, website, threshold, year, workStart, workEnd, graceMinutes)
    }

    // --- Courses ---
    fun saveCourse(
        existingId: String?,
        code: String,
        name: String,
        category: String,
        description: String,
        status: String,
        fee1Paisa: Long,
        fee2Paisa: Long,
        fee3Paisa: Long,
    ) = runAction(if (existingId == null) "Course added." else "Course updated.") {
        repo.saveCourse(existingId, code, name, category, description, status, fee1Paisa, fee2Paisa, fee3Paisa)
    }

    // --- Students ---
    fun addStudent(fullName: String, fatherName: String, phone: String, courseName: String, batchName: String, feeAgreedPaisa: Long) =
        runAction("Student registered.") {
            repo.addStudent(fullName, fatherName, phone, courseName, batchName, feeAgreedPaisa)
        }

    fun updateStudent(
        existing: StudentDto,
        fullName: String,
        fatherName: String,
        phone: String,
        courseName: String,
        batchName: String,
        feeAgreedPaisa: Long,
        status: String,
    ) = runAction("Student record updated.") {
        repo.updateStudent(existing, fullName, fatherName, phone, courseName, batchName, feeAgreedPaisa, status)
    }

    fun updateStudentStatus(student: StudentDto, newStatus: String) =
        runAction("Student marked $newStatus.") {
            repo.updateStudentStatus(student, newStatus)
        }

    fun deleteStudent(student: StudentDto) =
        runAction("Student removed.") {
            repo.deleteStudent(student)
        }

    // --- Admissions & Enquiries ---
    fun addEnquiry(name: String, phone: String, course: String, source: String, notes: String) =
        runAction("Enquiry saved.") {
            repo.addEnquiry(name, phone, course, source, notes)
        }

    fun convertEnquiryToStudent(enquiry: EnquiryDto, fatherName: String, batchName: String, feeAgreedPaisa: Long) =
        runAction("Enquiry converted to enrolled student.") {
            repo.convertEnquiryToStudent(enquiry, fatherName, batchName, feeAgreedPaisa)
        }

    // --- Batches & Timetable ---
    fun saveBatch(
        existingId: String?,
        code: String,
        name: String,
        courseName: String,
        trainerName: String,
        scheduleText: String,
        classroom: String,
        capacity: Long,
        status: String,
    ) = runAction(if (existingId == null) "Batch created." else "Batch updated.") {
        repo.saveBatch(existingId, code, name, courseName, trainerName, scheduleText, classroom, capacity, status)
    }

    // --- Staff & Employees ---
    fun saveEmployee(
        existingId: String?,
        code: String,
        fullName: String,
        email: String,
        phone: String,
        role: ErpRole,
        department: String,
        designation: String,
        qualification: String,
        joiningDate: String,
        assignedCourses: String,
        assignedBatches: String,
        salaryPaisa: Long,
        status: String,
        linkedAuthUid: String,
    ) = runAction(if (existingId == null) "Staff member added." else "Staff profile updated.") {
        repo.saveEmployee(
            existingId, code, fullName, email, phone, role, department, designation,
            qualification, joiningDate, assignedCourses, assignedBatches, salaryPaisa, status, linkedAuthUid,
        )
    }

    fun setEmployeeStatus(employee: EmployeeDto, newStatus: String) =
        runAction("Staff status updated to $newStatus.") {
            repo.setEmployeeStatus(employee, newStatus)
        }

    // --- Staff Attendance ---
    fun staffSelfCheckIn(employee: EmployeeDto?) {
        val target = employee ?: employees.value.firstOrNull { it.isActive }
        if (target == null) {
            _actionError.value = "Add an active employee in Staff & Employees first before checking in."
            return
        }
        runAction("Checked in ${target.fullName} at ${ErpDates.nowTimeHHmm()}.") {
            repo.staffCheckIn(target, settings.value)
        }
    }

    fun staffSelfCheckOut(employee: EmployeeDto?) {
        val target = employee ?: employees.value.firstOrNull { it.isActive }
        if (target == null) {
            _actionError.value = "Add an active employee in Staff & Employees first."
            return
        }
        runAction("Checked out ${target.fullName} at ${ErpDates.nowTimeHHmm()}.") {
            repo.staffCheckOut(target, settings.value)
        }
    }

    fun adminCorrectStaffAttendance(
        employee: EmployeeDto,
        isoDate: String,
        status: StaffAttendanceStatus,
        checkInTime: String,
        checkOutTime: String,
        correctionReason: String,
    ) = runAction("Attendance record saved with audit reason.") {
        repo.adminCorrectStaffAttendance(employee, isoDate, status, checkInTime, checkOutTime, correctionReason)
    }

    fun markHolidayForAll(isoDate: String, reason: String) =
        runAction("Holiday applied to all active staff.") {
            repo.markHolidayForAll(isoDate, reason)
        }

    // --- Leaves ---
    fun submitLeave(
        employeeId: String,
        employeeName: String,
        department: String,
        leaveType: LeaveType,
        startDate: String,
        endDate: String,
        reason: String,
    ) = runAction("Leave application submitted.") {
        repo.submitLeave(employeeId, employeeName, department, leaveType, startDate, endDate, reason)
    }

    fun reviewLeave(request: LeaveRequestDto, approve: Boolean, remarks: String) =
        runAction(if (approve) "Leave approved & synced to attendance." else "Leave rejected.") {
            repo.reviewLeave(request, approve, remarks)
        }

    // --- Student Attendance ---
    fun markStudentAttendance(student: StudentDto, isoDate: String, status: String) =
        runAction("Marked ${student.fullName} as $status.") {
            repo.markStudentAttendance(student, isoDate, status)
        }

    // --- Finance & Payroll ---
    fun recordPayment(student: StudentDto?, manualName: String, amountPaisa: Long, method: String, reference: String) =
        runAction("Payment recorded & receipt issued") {
            repo.recordPayment(student, manualName, amountPaisa, method, reference)
        }

    fun reversePayment(payment: PaymentDto, reason: String) =
        runAction("Payment reversed & balance adjusted.") {
            repo.reversePayment(payment, reason)
        }

    fun recordExpense(category: String, description: String, amountPaisa: Long, method: String, recipient: String) =
        runAction("Expense voucher recorded.") {
            repo.recordExpense(category, description, amountPaisa, method, recipient)
        }

    fun reverseExpense(expense: ExpenseDto, reason: String) =
        runAction("Expense voucher reversed.") {
            repo.reverseExpense(expense, reason)
        }

    fun recordPayroll(
        employee: EmployeeDto,
        monthKey: String,
        allowancePaisa: Long,
        deductionPaisa: Long,
        status: String,
        postAsExpense: Boolean,
    ) = runAction("Payroll record saved.") {
        repo.recordPayroll(employee, monthKey, allowancePaisa, deductionPaisa, status, postAsExpense)
    }

    // --- Examinations, Certificates, Ausbildung, Notifications ---
    fun addExam(title: String, courseName: String, batchName: String, examDate: String, totalMarks: Long) =
        runAction("Examination scheduled.") {
            repo.addExam(title, courseName, batchName, examDate, totalMarks)
        }

    fun saveExamResult(exam: ExamDto, student: StudentDto, obtainedMarks: Long, remarks: String) =
        runAction("Exam marks & grade saved.") {
            repo.saveExamResult(exam, student, obtainedMarks, remarks)
        }

    fun issueCertificate(studentName: String, courseName: String, grade: String) =
        runAction("Certificate issued") {
            repo.issueCertificate(studentName, courseName, grade)
        }

    fun addAusbildungCandidate(name: String, phone: String, targetTrade: String, germanLevel: String, stage: String) =
        runAction("Ausbildung candidate added.") {
            repo.addAusbildungCandidate(name, phone, targetTrade, germanLevel, stage)
        }

    fun postNotification(title: String, message: String, category: String) =
        runAction("Announcement published.") {
            repo.postNotification(title, message, category)
        }

    // --- Enterprise v3 Financial Engine & Modules ---
    fun createFeePlan(code: String, name: String, course: String, durationMonths: Int, totalFeePaisa: Long, installmentCount: Int) =
        runAction("Fee plan created.") {
            enterpriseRepo.saveFeePlan(code, name, course, durationMonths, totalFeePaisa, installmentCount)
        }

    fun createInvoice(studentId: String, studentName: String, course: String, subtotalPaisa: Long, discountPaisa: Long, installmentCount: Int, dueDate: String, actorUid: String) =
        runAction("Invoice & balanced journal created.") {
            enterpriseRepo.createInvoiceWithInstallments(studentId, studentName, course, subtotalPaisa, discountPaisa, installmentCount, dueDate, actorUid)
        }

    fun allocatePaymentToInvoice(invoiceId: String, amountPaisa: Long, method: String, actorUid: String) =
        runAction("Payment allocated & queued as PENDING_SYNC.") {
            enterpriseRepo.allocatePaymentToInvoice(invoiceId, amountPaisa, method, actorUid)
        }

    fun recordRefund(paymentId: String, studentId: String, studentName: String, amountPaisa: Long, reason: String, method: String, actorUid: String) =
        runAction("Refund & offsetting journal posted.") {
            enterpriseRepo.recordRefund(paymentId, studentId, studentName, amountPaisa, reason, method, actorUid)
        }

    fun saveAcademicSession(existingId: String?, code: String, name: String, startDate: String, endDate: String, status: String, makeCurrent: Boolean) =
        runAction("Academic session saved.") {
            enterpriseRepo.saveAcademicSession(existingId, code, name, startDate, endDate, status, makeCurrent)
        }

    fun saveGermanProgress(studentId: String, studentName: String, cefr: String, track: String, l: Int, r: Int, w: Int, s: Int, date: String, status: String, remarks: String) =
        runAction("German CEFR evaluation saved.") {
            enterpriseRepo.saveGermanProgress(studentId, studentName, cefr, track, l, r, w, s, date, status, remarks)
        }

    fun registerDocument(title: String, ownerType: String, ownerId: String, ownerName: String, fileName: String, mimeType: String, sizeBytes: Long, localUri: String, actorUid: String) =
        runAction("Document indexed locally & queued for upload.") {
            val safePath = "itfi/${ownerType.lowercase()}/${ownerId.ifBlank { "general" }}/$fileName"
            enterpriseRepo.registerDocument(title, ownerType, ownerId, ownerName, fileName, mimeType, sizeBytes, localUri, safePath, "LOCAL_ONLY", actorUid)
        }

    fun saveAsset(existingId: String?, tag: String, name: String, category: String, qty: Int, condition: String, location: String, assignedTo: String, costPaisa: Long, purchaseDate: String, remarks: String) =
        runAction("Asset saved.") {
            enterpriseRepo.saveAsset(existingId, tag, name, category, qty, condition, location, assignedTo, costPaisa, purchaseDate, remarks)
        }

    fun retryFailedSyncOps() = viewModelScope.launch {
        val count = enterpriseRepo.retryFailedSyncOps()
        _actionMessage.value = if (count > 0) "Queued $count failed operation(s) for retry." else "No failed operations to retry."
    }

    fun notifyMessage(msg: String) {
        _actionMessage.value = msg
    }

    fun notifyError(msg: String) {
        _actionError.value = msg
    }

    // --- Backup, Restore & CSV Export ---
    suspend fun exportBackupJson(): Result<String> = runCatching {
        ErpBackupManager.exportToJson(db)
    }

    fun importBackupJson(rawJson: String) = viewModelScope.launch {
        _isBusy.value = true
        ErpBackupManager.importFromJson(db, rawJson)
            .onSuccess { count -> _actionMessage.value = "Restored $count records from backup (SHA-256 verified)." }
            .onFailure { err -> _actionError.value = err.localizedMessage ?: "Failed to restore backup file." }
        _isBusy.value = false
    }

    suspend fun exportFinancialCsv(): Result<String> = runCatching {
        ErpBackupManager.buildFinancialCsv(db)
    }
}

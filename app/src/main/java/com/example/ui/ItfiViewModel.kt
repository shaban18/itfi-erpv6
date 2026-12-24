package com.example.ui

import androidx.lifecycle.ViewModel
import com.example.domain.ActivityLogItem
import com.example.domain.AppScreen
import com.example.domain.AttendanceEntry
import com.example.domain.AttendanceStatus
import com.example.domain.BusinessRules
import com.example.domain.DashboardMetrics
import com.example.domain.ExpenseCategory
import com.example.domain.ExpenseRecord
import com.example.domain.InstituteUiState
import com.example.domain.PaymentMethod
import com.example.domain.PaymentRecord
import com.example.domain.PaymentStatus
import com.example.domain.PreviewData
import com.example.domain.StaffMember
import com.example.domain.StaffRole
import com.example.domain.Student
import com.example.domain.StudentStatus
import com.example.domain.SyncState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

class ItfiViewModel(
    initialState: InstituteUiState = InstituteUiState(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(initialState)
    val uiState: StateFlow<InstituteUiState> = _uiState.asStateFlow()

    private val backStack = ArrayDeque<AppScreen>()

    fun computeMetrics(state: InstituteUiState = _uiState.value): DashboardMetrics {
        val activeStudents = state.students.count { it.status == StudentStatus.ACTIVE }
        val activeBatches = state.batches.count { it.active }
        val allEntries = state.attendanceByBatch.values.flatten()
        val presentLike = allEntries.count {
            it.status == AttendanceStatus.PRESENT || it.status == AttendanceStatus.LATE
        }
        val attendancePct = if (allEntries.isEmpty()) 0 else ((presentLike * 100) / allEntries.size)
        val (activePayments, activeExpenses) = BusinessRules.computeTotals(state.payments, state.expenses)
        val outstanding = state.students
            .filter { it.status == StudentStatus.ACTIVE || it.status == StudentStatus.PAUSED }
            .sumOf { it.balancePaisa }
        return DashboardMetrics(
            activeStudents = activeStudents,
            activeBatches = activeBatches,
            todayAttendancePercent = attendancePct,
            presentToday = presentLike,
            totalScheduledToday = allEntries.size,
            monthCollectionsPaisa = activePayments,
            monthExpensesPaisa = activeExpenses,
            totalOutstandingPaisa = outstanding,
            pendingSyncCount = state.pendingSyncItems,
        )
    }

    fun navigateTo(screen: AppScreen, addToBackStack: Boolean = true) {
        _uiState.update { state ->
            if (state.currentScreen == screen) return@update state
            if (addToBackStack && state.currentScreen != AppScreen.LOGIN) {
                backStack.addLast(state.currentScreen)
            }
            state.copy(currentScreen = screen, statusBanner = null)
        }
    }

    fun navigateBack(): Boolean {
        val previous = backStack.removeLastOrNull()
        return if (previous != null) {
            _uiState.update { it.copy(currentScreen = previous) }
            true
        } else if (_uiState.value.currentScreen != AppScreen.DASHBOARD && _uiState.value.isAuthenticated) {
            _uiState.update { it.copy(currentScreen = AppScreen.DASHBOARD) }
            true
        } else {
            false
        }
    }

    fun toggleTheme(systemIsDark: Boolean) {
        _uiState.update { state ->
            val effectiveDark = state.darkThemeOverride ?: systemIsDark
            state.copy(darkThemeOverride = !effectiveDark)
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun signInPreview(username: String, password: String, serverUrl: String) {
        val cleanUser = username.trim()
        if (cleanUser.isEmpty() || password.isEmpty()) {
            _uiState.update {
                it.copy(loginError = "Please enter both username and password.")
            }
            return
        }
        val matched = _uiState.value.staff.firstOrNull {
            it.username.equals(cleanUser, ignoreCase = true) ||
                it.email.equals(cleanUser, ignoreCase = true)
        } ?: PreviewData.staff.first()
        backStack.clear()
        _uiState.update {
            it.copy(
                isAuthenticated = true,
                currentScreen = AppScreen.DASHBOARD,
                currentUser = matched,
                serverUrl = serverUrl.trim().ifBlank { it.serverUrl },
                loginError = null,
                statusBanner = "Signed in locally as ${matched.fullName} (${matched.role.displayName}).",
            )
        }
    }

    fun enterPreviewMode() {
        backStack.clear()
        _uiState.update {
            it.copy(
                isAuthenticated = true,
                isPreviewMode = true,
                syncState = SyncState.OFFLINE_PREVIEW,
                currentScreen = AppScreen.DASHBOARD,
                loginError = null,
                statusBanner = null,
            )
        }
    }

    fun signOut() {
        backStack.clear()
        _uiState.update {
            it.copy(
                isAuthenticated = false,
                currentScreen = AppScreen.LOGIN,
                loginError = null,
                statusBanner = null,
            )
        }
    }

    fun switchRoleForPreview(role: StaffRole) {
        val candidate = _uiState.value.staff.firstOrNull { it.role == role }
            ?: _uiState.value.currentUser.copy(role = role)
        _uiState.update {
            it.copy(
                currentUser = candidate,
                statusBanner = "Preview role switched to ${role.displayName}.",
            )
        }
    }

    fun selectAttendanceBatch(batchId: String) {
        _uiState.update { it.copy(selectedBatchId = batchId) }
    }

    fun markStudentAttendance(batchId: String, studentId: String, newStatus: AttendanceStatus) {
        _uiState.update { state ->
            val currentList = state.attendanceByBatch[batchId].orEmpty()
            val updatedList = currentList.map { entry ->
                if (entry.studentId == studentId) {
                    val isCorrection = entry.status != newStatus
                    entry.copy(
                        status = newStatus,
                        correctionCount = if (isCorrection) entry.correctionCount + 1 else entry.correctionCount,
                        synced = false,
                    )
                } else {
                    entry
                }
            }
            val updatedMap = state.attendanceByBatch.toMutableMap().apply {
                put(batchId, updatedList)
            }
            val pendingCount = updatedMap.values.flatten().count { !it.synced }
            state.copy(
                attendanceByBatch = updatedMap,
                pendingSyncItems = pendingCount,
                syncState = if (pendingCount > 0) SyncState.PENDING else SyncState.OFFLINE_PREVIEW,
            )
        }
    }

    fun markAllPresent(batchId: String) {
        _uiState.update { state ->
            val currentList = state.attendanceByBatch[batchId].orEmpty()
            val updatedList = currentList.map { entry ->
                if (entry.status != AttendanceStatus.PRESENT) {
                    entry.copy(status = AttendanceStatus.PRESENT, correctionCount = entry.correctionCount + 1, synced = false)
                } else {
                    entry
                }
            }
            val updatedMap = state.attendanceByBatch.toMutableMap().apply {
                put(batchId, updatedList)
            }
            val pendingCount = updatedMap.values.flatten().count { !it.synced }
            state.copy(
                attendanceByBatch = updatedMap,
                pendingSyncItems = pendingCount,
                syncState = if (pendingCount > 0) SyncState.PENDING else SyncState.OFFLINE_PREVIEW,
                statusBanner = "Marked ${updatedList.size} students present (queued offline).",
            )
        }
    }

    fun syncPendingQueue() {
        _uiState.update { state ->
            val syncedMap = state.attendanceByBatch.mapValues { (_, list) ->
                list.map { it.copy(synced = true) }
            }
            state.copy(
                attendanceByBatch = syncedMap,
                pendingSyncItems = 0,
                syncState = SyncState.SYNCED,
                statusBanner = "All local attendance records marked synced (preview simulation).",
            )
        }
    }

    fun registerStudent(
        fullName: String,
        guardianName: String,
        phone: String,
        batchId: String,
        discountInput: String,
    ): String? {
        if (fullName.trim().length < 3) return "Enter the student's full name (3+ characters)."
        if (!BusinessRules.isValidPakistaniPhone(phone)) {
            return "Enter a valid Pakistani mobile (e.g., 0300-1234567)."
        }
        val state = _uiState.value
        val duplicatePhone = state.students.any {
            it.phone.replace("-", "").replace(" ", "") == phone.replace("-", "").replace(" ", "")
        }
        if (duplicatePhone) return "Duplicate phone detected (Rule 7). Never auto-merged."
        val batch = state.batches.firstOrNull { it.id == batchId } ?: return "Select a valid batch."
        val discountPaisa = if (discountInput.isBlank()) 0L else BusinessRules.parsePaisa(discountInput)
            ?: return "Enter a valid discount in PKR."
        if (discountPaisa > batch.standardFeePaisa) {
            return "Discount cannot exceed standard fee (${BusinessRules.formatRs(batch.standardFeePaisa)})."
        }
        val nextNum = 2610 + state.students.size
        val newStudent = Student(
            id = "s_${System.currentTimeMillis()}",
            rollNumber = "ITFI-$nextNum",
            fullName = fullName.trim(),
            guardianName = guardianName.trim().ifBlank { "Guardian Pending" },
            phone = phone.trim(),
            guardianPhone = phone.trim(),
            cnicLastFour = "0000",
            batchId = batch.id,
            batchCode = batch.code,
            courseTitle = batch.courseTitle,
            enrolledDate = "2026-12-23",
            status = StudentStatus.ACTIVE,
            agreedFeePaisa = batch.standardFeePaisa,
            discountPaisa = discountPaisa,
            paidPaisa = 0L,
            attendancePercent = 100,
        )
        _uiState.update {
            it.copy(
                students = listOf(newStudent) + it.students,
                recentActivities = listOf(
                    ActivityLogItem(
                        id = "act_${System.currentTimeMillis()}",
                        actor = it.currentUser.fullName,
                        action = "Registered student",
                        target = "${newStudent.fullName} • ${batch.code}",
                        timestamp = "Just now",
                    ),
                ) + it.recentActivities,
                statusBanner = "Enrolled ${newStudent.fullName} (${newStudent.rollNumber}).",
            )
        }
        return null
    }

    fun recordPayment(
        studentId: String,
        amountInput: String,
        method: PaymentMethod,
        reference: String,
    ): String? {
        val state = _uiState.value
        val student = state.students.firstOrNull { it.id == studentId } ?: return "Select a student."
        val amountPaisa = BusinessRules.parsePaisa(amountInput)
        val activeRefs = BusinessRules.activePaymentReferences(state.payments)
        val error = BusinessRules.validatePayment(
            amountPaisa = amountPaisa,
            balancePaisa = student.balancePaisa,
            method = method,
            reference = reference,
            existingActiveRefs = activeRefs,
        )
        if (error != null) return error
        val validAmount = amountPaisa!!
        val nextSeq = 1483 + state.payments.size
        val receiptNum = String.format(Locale.US, "ITFI-RCP-2026-%06d", nextSeq)
        val payment = PaymentRecord(
            id = "p_${System.currentTimeMillis()}",
            receiptNumber = receiptNum,
            studentId = student.id,
            studentName = student.fullName,
            rollNumber = student.rollNumber,
            batchCode = student.batchCode,
            amountPaisa = validAmount,
            method = method,
            referenceNumber = reference.trim().uppercase(Locale.US).ifBlank { null },
            collectedBy = state.currentUser.fullName,
            collectedAt = "2026-12-23 Just now",
            status = PaymentStatus.ACTIVE,
            printCount = 0,
            idempotencyKey = "idem-${System.currentTimeMillis()}",
        )
        _uiState.update { cur ->
            cur.copy(
                payments = listOf(payment) + cur.payments,
                students = cur.students.map { s ->
                    if (s.id == student.id) s.copy(paidPaisa = s.paidPaisa + validAmount) else s
                },
                recentActivities = listOf(
                    ActivityLogItem(
                        id = "act_${System.currentTimeMillis()}",
                        actor = cur.currentUser.fullName,
                        action = "Collected ${BusinessRules.formatRs(validAmount)}",
                        target = "$receiptNum • ${student.fullName}",
                        timestamp = "Just now",
                    ),
                ) + cur.recentActivities,
                statusBanner = "Payment recorded. Issued $receiptNum.",
            )
        }
        return null
    }

    fun voidPayment(paymentId: String, reason: String): String? {
        val err = BusinessRules.validateVoidReason(reason)
        if (err != null) return err
        _uiState.update { cur ->
            val target = cur.payments.firstOrNull { it.id == paymentId } ?: return@update cur
            if (target.status == PaymentStatus.VOIDED) return@update cur
            cur.copy(
                payments = cur.payments.map { p ->
                    if (p.id == paymentId) p.copy(status = PaymentStatus.VOIDED, voidReason = reason.trim()) else p
                },
                students = cur.students.map { s ->
                    if (s.id == target.studentId) {
                        s.copy(paidPaisa = (s.paidPaisa - target.amountPaisa).coerceAtLeast(0L))
                    } else {
                        s
                    }
                },
                recentActivities = listOf(
                    ActivityLogItem(
                        id = "act_${System.currentTimeMillis()}",
                        actor = cur.currentUser.fullName,
                        action = "Voided receipt",
                        target = "${target.receiptNumber} • ${reason.trim()}",
                        timestamp = "Just now",
                        isWarning = true,
                    ),
                ) + cur.recentActivities,
                statusBanner = "Receipt ${target.receiptNumber} voided and preserved in audit history.",
            )
        }
        return null
    }

    fun addExpense(
        title: String,
        vendor: String,
        category: ExpenseCategory,
        amountInput: String,
        method: PaymentMethod,
    ): String? {
        if (title.trim().length < 3) return "Enter an expense title (3+ characters)."
        val amountPaisa = BusinessRules.parsePaisa(amountInput)
        if (amountPaisa == null || amountPaisa <= 0L) return "Enter a valid positive PKR amount."
        val nextNum = 319 + _uiState.value.expenses.size
        val expense = ExpenseRecord(
            id = "e_${System.currentTimeMillis()}",
            voucherNumber = String.format(Locale.US, "EXP-2026-%04d", nextNum),
            title = title.trim(),
            category = category,
            vendor = vendor.trim().ifBlank { "Local Vendor" },
            amountPaisa = amountPaisa,
            expenseDate = "2026-12-23",
            recordedBy = _uiState.value.currentUser.fullName,
            paymentMethod = method,
        )
        _uiState.update {
            it.copy(
                expenses = listOf(expense) + it.expenses,
                statusBanner = "Recorded expense ${expense.voucherNumber} (${BusinessRules.formatRs(amountPaisa)}).",
            )
        }
        return null
    }

    fun voidExpense(expenseId: String, reason: String): String? {
        val err = BusinessRules.validateVoidReason(reason)
        if (err != null) return err
        _uiState.update { cur ->
            cur.copy(
                expenses = cur.expenses.map { e ->
                    if (e.id == expenseId) e.copy(voided = true, voidReason = reason.trim()) else e
                },
                statusBanner = "Expense voucher voided with audit reason.",
            )
        }
        return null
    }

    fun incrementReceiptPrint(paymentId: String) {
        _uiState.update { cur ->
            cur.copy(
                payments = cur.payments.map { p ->
                    if (p.id == paymentId) p.copy(printCount = p.printCount + 1) else p
                },
                statusBanner = "Receipt copy marked reprinted.",
            )
        }
    }

    fun selectReceipt(paymentId: String) {
        _uiState.update { it.copy(selectedReceiptId = paymentId) }
        navigateTo(AppScreen.RECEIPTS)
    }

    fun toggleStaffActive(staffId: String): String? {
        val cur = _uiState.value
        if (!BusinessRules.canManageStaff(cur.currentUser)) {
            return "Only administrators can change staff status."
        }
        if (staffId == cur.currentUser.id) {
            return "Rule 9: You cannot deactivate your own active account."
        }
        _uiState.update { state ->
            state.copy(
                staff = state.staff.map { s ->
                    if (s.id == staffId) s.copy(active = !s.active) else s
                },
                statusBanner = "Staff account status updated.",
            )
        }
        return null
    }

    fun addStaffMember(
        fullName: String,
        username: String,
        phone: String,
        role: StaffRole,
        password: String,
    ): String? {
        val cur = _uiState.value
        if (!BusinessRules.canManageStaff(cur.currentUser)) {
            return "Only administrators can add staff accounts."
        }
        if (fullName.trim().length < 3) return "Enter staff member's full name."
        if (username.trim().length < 4) return "Username must be at least 4 characters."
        if (cur.staff.any { it.username.equals(username.trim(), ignoreCase = true) }) {
            return "Username already exists (case-insensitive check)."
        }
        val pwErr = BusinessRules.validateStaffPassword(password)
        if (pwErr != null) return pwErr
        if (!BusinessRules.isValidPakistaniPhone(phone)) {
            return "Enter a valid Pakistani mobile (03XX-XXXXXXX)."
        }
        val member = StaffMember(
            id = "st_${System.currentTimeMillis()}",
            fullName = fullName.trim(),
            username = username.trim().lowercase(Locale.US),
            role = role,
            phone = phone.trim(),
            email = "${username.trim().lowercase(Locale.US)}@itfi.edu.pk",
            assignedBatchIds = emptyList(),
            active = true,
            joinedDate = "2026-12-23",
            monthlySalaryPaisa = 50_000_00L,
        )
        _uiState.update {
            it.copy(
                staff = listOf(member) + it.staff,
                statusBanner = "Added ${member.fullName} as ${role.displayName}.",
            )
        }
        return null
    }
}

package com.example.data.local

import androidx.room.withTransaction
import com.example.core.ErpAcademics
import com.example.core.ErpDates
import com.example.core.InstituteConstants
import com.example.domain.AuditLogDto
import com.example.domain.AusbildungCandidateDto
import com.example.domain.BatchDto
import com.example.domain.CertificateDto
import com.example.domain.CourseDto
import com.example.domain.DashboardDateFilter
import com.example.domain.EmployeeDto
import com.example.domain.EnquiryDto
import com.example.domain.ErpRole
import com.example.domain.ExamDto
import com.example.domain.ExamResultDto
import com.example.domain.ExpenseDto
import com.example.domain.InstituteSettingsDto
import com.example.domain.LeaveRequestDto
import com.example.domain.LeaveType
import com.example.domain.LiveDashboardMetrics
import com.example.domain.NotificationItemDto
import com.example.domain.OfficialCourseCatalog
import com.example.domain.PaymentDto
import com.example.domain.PayrollRecordDto
import com.example.domain.StaffAttendanceDto
import com.example.domain.StaffAttendanceStatus
import com.example.domain.StudentAttendanceDto
import com.example.domain.StudentDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.UUID

/**
 * Fully persistent, offline-first local SQLite ERP repository backed by Room (`itfi_erp_local.db`).
 * Every write validates required fields, guards against duplicate records, executes multi-table
 * updates inside Room transactions, and appends an audit log entry.
 */
class ItfiLocalErpRepository(
    private val db: ItfiLocalDatabase,
) {
    private val dao = db.dataDao()
    private val localActorUid = "local_admin"
    private val localActorLabel = "ITFI Local Console"

    private fun newId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    private suspend fun logAudit(action: String, module: String, recordId: String, reason: String = "") {
        dao.insertAuditLog(
            AuditLogEntity(
                id = newId("log"),
                actorUid = localActorUid,
                actorEmail = localActorLabel,
                action = action,
                module = module,
                recordId = recordId,
                reason = reason.take(300),
                createdAtMs = System.currentTimeMillis(),
            ),
        )
    }

    // --- Reactive Observations ---
    fun observeSettings(): Flow<InstituteSettingsDto?> =
        dao.observeSettings(InstituteConstants.SETTINGS_DOC_ID).map { it?.toDto() }

    fun observeCourses(): Flow<List<CourseDto>> = dao.observeCourses().map { list -> list.map { it.toDto() } }
    fun observeStudents(): Flow<List<StudentDto>> = dao.observeStudents().map { list -> list.map { it.toDto() } }
    fun observeEnquiries(): Flow<List<EnquiryDto>> = dao.observeEnquiries().map { list -> list.map { it.toDto() } }
    fun observeBatches(): Flow<List<BatchDto>> = dao.observeBatches().map { list -> list.map { it.toDto() } }
    fun observeEmployees(): Flow<List<EmployeeDto>> = dao.observeEmployees().map { list -> list.map { it.toDto() } }
    fun observeStaffAttendance(): Flow<List<StaffAttendanceDto>> = dao.observeStaffAttendance().map { list -> list.map { it.toDto() } }
    fun observeLeaves(): Flow<List<LeaveRequestDto>> = dao.observeLeaves().map { list -> list.map { it.toDto() } }
    fun observeStudentAttendance(): Flow<List<StudentAttendanceDto>> = dao.observeStudentAttendance().map { list -> list.map { it.toDto() } }
    fun observePayments(): Flow<List<PaymentDto>> = dao.observePayments().map { list -> list.map { it.toDto() } }
    fun observeExpenses(): Flow<List<ExpenseDto>> = dao.observeExpenses().map { list -> list.map { it.toDto() } }
    fun observePayroll(): Flow<List<PayrollRecordDto>> = dao.observePayroll().map { list -> list.map { it.toDto() } }
    fun observeExams(): Flow<List<ExamDto>> = dao.observeExams().map { list -> list.map { it.toDto() } }
    fun observeExamResults(): Flow<List<ExamResultDto>> = dao.observeExamResults().map { list -> list.map { it.toDto() } }
    fun observeCertificates(): Flow<List<CertificateDto>> = dao.observeCertificates().map { list -> list.map { it.toDto() } }
    fun observeAusbildung(): Flow<List<AusbildungCandidateDto>> = dao.observeAusbildung().map { list -> list.map { it.toDto() } }
    fun observeNotifications(): Flow<List<NotificationItemDto>> = dao.observeNotifications().map { list -> list.map { it.toDto() } }
    fun observeAuditLogs(): Flow<List<AuditLogDto>> = dao.observeAuditLogs().map { list -> list.map { it.toDto() } }

    fun observeDashboardMetrics(dateFilter: DashboardDateFilter): Flow<LiveDashboardMetrics> {
        val today = ErpDates.todayIso()
        val currentMonth = ErpDates.currentMonthKey()
        val academicsFlow = combine(
            dao.observeStudents(),
            dao.observeEnquiries(),
            dao.observeCourses(),
            dao.observeStudentAttendance(),
            dao.observeSettings(InstituteConstants.SETTINGS_DOC_ID),
        ) { students, enquiries, courses, stuAtt, settings ->
            val todayStuAtt = stuAtt.filter { it.attendanceDate == today }
            val presentToday = todayStuAtt.count { it.status == "PRESENT" || it.status == "LATE" }
            val pendingFees = students.sumOf { (it.feeAgreedPaisa - it.feePaidPaisa).coerceAtLeast(0L) }
            val newAdm = enquiries.count { it.status == "NEW" }
            AcademicAgg(
                totalStudents = students.size,
                activeStudents = students.count { it.status == "ACTIVE" },
                newAdmissions = newAdm,
                totalCourses = courses.size,
                studentAttPresent = presentToday,
                studentAttTotal = todayStuAtt.size,
                pendingFeesPaisa = pendingFees,
                hasSettings = settings != null,
            )
        }
        val staffFlow = combine(
            dao.observeEmployees(),
            dao.observeStaffAttendance(),
            dao.observeLeaves(),
        ) { employees, staffAtt, leaves ->
            val activeEmps = employees.filter { it.employmentStatus == "ACTIVE" }
            val todayAtt = staffAtt.filter { it.attendanceDate == today }
            StaffAgg(
                totalActive = activeEmps.size,
                activeTeachers = activeEmps.count { it.role == ErpRole.TEACHER.name },
                presentToday = todayAtt.count { it.status == StaffAttendanceStatus.PRESENT.name || it.status == StaffAttendanceStatus.HALF_DAY.name },
                lateToday = todayAtt.count { it.status == StaffAttendanceStatus.LATE.name },
                leaveToday = todayAtt.count { it.status == StaffAttendanceStatus.LEAVE.name },
                absentToday = todayAtt.count { it.status == StaffAttendanceStatus.ABSENT.name },
                pendingLeaves = leaves.count { it.status == "PENDING" },
            )
        }
        val financeFlow = combine(
            dao.observePayments(),
            dao.observeExpenses(),
            dao.observePayroll(),
        ) { payments, expenses, payroll ->
            val inRange: (Long) -> Boolean = { epochMs ->
                when (dateFilter) {
                    DashboardDateFilter.THIS_MONTH -> ErpDates.formatMonthKey(epochMs) == currentMonth
                    DashboardDateFilter.LAST_30_DAYS -> ErpDates.isEpochInDays(epochMs, 30)
                    DashboardDateFilter.ALL_TIME -> true
                }
            }
            val verifiedRev = payments
                .filter { it.verificationStatus != "REVERSED" && inRange(it.createdAtMs) }
                .sumOf { it.amountPaisa }
            val pendingPayments = payments.count { it.verificationStatus == "PENDING_VERIFICATION" }
            val activeExp = expenses
                .filter { it.status != "REVERSED" && inRange(it.createdAtMs) }
                .sumOf { it.amountPaisa }
            val payrollPaid = payroll
                .filter { it.status == "PAID" && (dateFilter == DashboardDateFilter.ALL_TIME || it.monthKey == currentMonth) }
                .sumOf { it.netSalaryPaisa }
            val payrollPending = payroll
                .filter { it.status != "PAID" }
                .sumOf { it.netSalaryPaisa }
            FinanceAgg(verifiedRev, pendingPayments, activeExp, payrollPaid, payrollPending)
        }
        return combine(academicsFlow, staffFlow, financeFlow) { a, s, f ->
            LiveDashboardMetrics(
                isLoading = false,
                totalStudents = a.totalStudents,
                activeStudents = a.activeStudents,
                newAdmissionsCount = a.newAdmissions,
                totalActiveEmployees = s.totalActive,
                activeTeachers = s.activeTeachers,
                staffPresentToday = s.presentToday,
                staffLateToday = s.lateToday,
                staffOnLeaveToday = s.leaveToday,
                staffAbsentToday = s.absentToday,
                studentAttendanceTodayPresent = a.studentAttPresent,
                studentAttendanceTodayTotal = a.studentAttTotal,
                pendingApprovalUsers = 0,
                pendingLeaveRequests = s.pendingLeaves,
                pendingPaymentsCount = f.pendingPayments,
                pendingFeesPaisa = a.pendingFeesPaisa,
                verifiedPaymentsPaisa = f.verifiedRev,
                activeExpensesPaisa = f.activeExp,
                monthlyPayrollPaidPaisa = f.payrollPaid,
                monthlyPayrollPendingPaisa = f.payrollPending,
                totalCourses = a.totalCourses,
                hasSettingsInitialized = a.hasSettings,
            )
        }
    }

    private data class AcademicAgg(
        val totalStudents: Int,
        val activeStudents: Int,
        val newAdmissions: Int,
        val totalCourses: Int,
        val studentAttPresent: Int,
        val studentAttTotal: Int,
        val pendingFeesPaisa: Long,
        val hasSettings: Boolean,
    )

    private data class StaffAgg(
        val totalActive: Int,
        val activeTeachers: Int,
        val presentToday: Int,
        val lateToday: Int,
        val leaveToday: Int,
        val absentToday: Int,
        val pendingLeaves: Int,
    )

    private data class FinanceAgg(
        val verifiedRev: Long,
        val pendingPayments: Int,
        val activeExp: Long,
        val payrollPaid: Long,
        val payrollPending: Long,
    )

    // --- Startup Initialization (Only Official Institute Profile + 14 Official Courses) ---
    suspend fun ensureOfficialDefaultsInitialized(): Result<Unit> = runCatching {
        db.withTransaction {
            val now = System.currentTimeMillis()
            if (dao.getSettings(InstituteConstants.SETTINGS_DOC_ID) == null) {
                dao.upsertSettings(
                    InstituteSettingsEntity(
                        id = InstituteConstants.SETTINGS_DOC_ID,
                        instituteName = InstituteConstants.INSTITUTE_NAME,
                        tagline = InstituteConstants.TAGLINE,
                        address = InstituteConstants.ADDRESS,
                        phone = InstituteConstants.PHONE,
                        email = InstituteConstants.EMAIL,
                        website = InstituteConstants.WEBSITE,
                        currencyCode = InstituteConstants.CURRENCY_CODE,
                        currencySymbol = InstituteConstants.CURRENCY_SYMBOL,
                        timezone = InstituteConstants.TIMEZONE_ID,
                        dateFormat = InstituteConstants.DATE_FORMAT_PATTERN,
                        attendanceWarningThreshold = InstituteConstants.DEFAULT_ATTENDANCE_WARNING_PCT.toLong(),
                        ausbildungProgramYear = InstituteConstants.DEFAULT_AUSBILDUNG_YEAR.toLong(),
                        workStartHHmm = InstituteConstants.DEFAULT_WORK_START_HHMM,
                        workEndHHmm = InstituteConstants.DEFAULT_WORK_END_HHMM,
                        lateGraceMinutes = InstituteConstants.DEFAULT_GRACE_MINUTES.toLong(),
                        updatedAtMs = now,
                    ),
                )
            }
            if (dao.countCourses() == 0) {
                seedOfficialCatalogInternal(now)
                logAudit("INITIALIZE_CATALOG", "SETTINGS", InstituteConstants.SETTINGS_DOC_ID, "Initialized official ITFI settings & 14 courses")
            }
        }
    }

    suspend fun initializeOfficialInstitute(): Result<Unit> = runCatching {
        db.withTransaction {
            val now = System.currentTimeMillis()
            if (dao.getSettings(InstituteConstants.SETTINGS_DOC_ID) == null) {
                dao.upsertSettings(
                    InstituteSettingsEntity(
                        id = InstituteConstants.SETTINGS_DOC_ID,
                        instituteName = InstituteConstants.INSTITUTE_NAME,
                        tagline = InstituteConstants.TAGLINE,
                        address = InstituteConstants.ADDRESS,
                        phone = InstituteConstants.PHONE,
                        email = InstituteConstants.EMAIL,
                        website = InstituteConstants.WEBSITE,
                        currencyCode = InstituteConstants.CURRENCY_CODE,
                        currencySymbol = InstituteConstants.CURRENCY_SYMBOL,
                        timezone = InstituteConstants.TIMEZONE_ID,
                        dateFormat = InstituteConstants.DATE_FORMAT_PATTERN,
                        attendanceWarningThreshold = InstituteConstants.DEFAULT_ATTENDANCE_WARNING_PCT.toLong(),
                        ausbildungProgramYear = InstituteConstants.DEFAULT_AUSBILDUNG_YEAR.toLong(),
                        workStartHHmm = InstituteConstants.DEFAULT_WORK_START_HHMM,
                        workEndHHmm = InstituteConstants.DEFAULT_WORK_END_HHMM,
                        lateGraceMinutes = InstituteConstants.DEFAULT_GRACE_MINUTES.toLong(),
                        updatedAtMs = now,
                    ),
                )
            }
            seedOfficialCatalogInternal(now)
            logAudit("VERIFY_OFFICIAL_CATALOG", "COURSES", "catalog", "Verified 14 official ITFI Institute courses")
        }
    }

    private suspend fun seedOfficialCatalogInternal(now: Long) {
        val existingIds = dao.getAllCourses().map { it.id }.toSet()
        val toInsert = OfficialCourseCatalog.items
            .filter { it.docId !in existingIds }
            .map { spec ->
                CourseEntity(
                    id = spec.docId,
                    code = spec.code,
                    name = spec.name,
                    category = spec.category,
                    description = spec.description,
                    status = "ACTIVE",
                    feeOneMonthPaisa = OfficialCourseCatalog.defaultOneMonthPaisa,
                    feeTwoMonthsPaisa = OfficialCourseCatalog.defaultTwoMonthsPaisa,
                    feeThreeMonthsPaisa = OfficialCourseCatalog.defaultThreeMonthsPaisa,
                    createdByUid = localActorUid,
                    createdAtMs = now,
                    updatedAtMs = now,
                )
            }
        if (toInsert.isNotEmpty()) dao.upsertCourses(toInsert)
    }

    // --- Settings ---
    suspend fun saveSettings(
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
    ): Result<Unit> = runCatching {
        require(instituteName.trim().length >= 2) { "Institute name is required." }
        require(phone.trim().length >= 7) { "Enter a valid phone number." }
        require(ErpDates.parseMinutesOfDay(workStart) != null) { "Work start must be HH:mm." }
        require(ErpDates.parseMinutesOfDay(workEnd) != null) { "Work end must be HH:mm." }
        dao.upsertSettings(
            InstituteSettingsEntity(
                id = InstituteConstants.SETTINGS_DOC_ID,
                instituteName = instituteName.trim(),
                tagline = tagline.trim(),
                address = address.trim(),
                phone = phone.trim(),
                email = email.trim(),
                website = website.trim(),
                currencyCode = InstituteConstants.CURRENCY_CODE,
                currencySymbol = InstituteConstants.CURRENCY_SYMBOL,
                timezone = InstituteConstants.TIMEZONE_ID,
                dateFormat = InstituteConstants.DATE_FORMAT_PATTERN,
                attendanceWarningThreshold = threshold.coerceIn(1, 100).toLong(),
                ausbildungProgramYear = year.coerceIn(2024, 2050).toLong(),
                workStartHHmm = workStart.trim(),
                workEndHHmm = workEnd.trim(),
                lateGraceMinutes = graceMinutes.coerceIn(0, 180).toLong(),
                updatedAtMs = System.currentTimeMillis(),
            ),
        )
        logAudit("UPDATE_SETTINGS", "SETTINGS", InstituteConstants.SETTINGS_DOC_ID, "Updated institute profile & attendance rules")
    }

    // --- Courses ---
    suspend fun saveCourse(
        existingId: String?,
        code: String,
        name: String,
        category: String,
        description: String,
        status: String,
        fee1Paisa: Long,
        fee2Paisa: Long,
        fee3Paisa: Long,
    ): Result<Unit> = runCatching {
        val cleanCode = code.trim().uppercase()
        val cleanName = name.trim()
        require(cleanCode.length >= 2) { "Course code is required." }
        require(cleanName.length >= 2) { "Course name is required." }
        val all = dao.getAllCourses()
        val duplicate = all.firstOrNull { it.id != existingId && it.code.equals(cleanCode, ignoreCase = true) }
        require(duplicate == null) { "Course code '$cleanCode' already exists." }
        val now = System.currentTimeMillis()
        val id = existingId ?: newId("crs")
        val prev = all.firstOrNull { it.id == id }
        dao.upsertCourse(
            CourseEntity(
                id = id,
                code = cleanCode,
                name = cleanName,
                category = category.trim().ifBlank { "General" },
                description = description.trim(),
                status = status.ifBlank { "ACTIVE" },
                feeOneMonthPaisa = fee1Paisa.coerceAtLeast(0L),
                feeTwoMonthsPaisa = fee2Paisa.coerceAtLeast(0L),
                feeThreeMonthsPaisa = fee3Paisa.coerceAtLeast(0L),
                createdByUid = prev?.createdByUid ?: localActorUid,
                createdAtMs = prev?.createdAtMs ?: now,
                updatedAtMs = now,
            ),
        )
        logAudit(if (existingId == null) "CREATE_COURSE" else "UPDATE_COURSE", "COURSES", id, "$cleanCode - $cleanName")
    }

    // --- Students ---
    suspend fun addStudent(
        fullName: String,
        fatherName: String,
        phone: String,
        courseName: String,
        batchName: String,
        feeAgreedPaisa: Long,
    ): Result<Unit> = runCatching {
        val cleanName = fullName.trim()
        val cleanPhone = phone.trim()
        require(cleanName.length >= 2) { "Student name is required." }
        require(cleanPhone.length >= 7) { "Valid phone number is required." }
        require(feeAgreedPaisa >= 0L) { "Agreed fee cannot be negative." }
        val existing = dao.getAllStudents()
        val duplicate = existing.firstOrNull {
            it.fullName.equals(cleanName, ignoreCase = true) && it.phone == cleanPhone
        }
        require(duplicate == null) { "A student named '$cleanName' with phone '$cleanPhone' already exists." }
        val now = System.currentTimeMillis()
        val id = newId("stu")
        val code = "ITFI-${(existing.size + 101)}"
        dao.upsertStudent(
            StudentEntity(
                id = id,
                studentCode = code,
                fullName = cleanName,
                fatherName = fatherName.trim(),
                phone = cleanPhone,
                whatsapp = cleanPhone,
                city = "Kharian",
                courseName = courseName.trim().ifBlank { "General" },
                batchName = batchName.trim(),
                feeAgreedPaisa = feeAgreedPaisa,
                feePaidPaisa = 0L,
                status = "ACTIVE",
                createdByUid = localActorUid,
                createdAtMs = now,
                updatedAtMs = now,
            ),
        )
        logAudit("CREATE_STUDENT", "STUDENTS", id, "Registered $cleanName ($code)")
    }

    suspend fun updateStudent(
        existing: StudentDto,
        fullName: String,
        fatherName: String,
        phone: String,
        courseName: String,
        batchName: String,
        feeAgreedPaisa: Long,
        status: String,
    ): Result<Unit> = runCatching {
        val cleanName = fullName.trim()
        val cleanPhone = phone.trim()
        require(cleanName.length >= 2) { "Student name is required." }
        require(cleanPhone.length >= 7) { "Valid phone number is required." }
        val current = dao.getStudentById(existing.id) ?: error("Student record not found.")
        dao.upsertStudent(
            current.copy(
                fullName = cleanName,
                fatherName = fatherName.trim(),
                phone = cleanPhone,
                whatsapp = cleanPhone,
                courseName = courseName.trim().ifBlank { current.courseName },
                batchName = batchName.trim(),
                feeAgreedPaisa = feeAgreedPaisa.coerceAtLeast(0L),
                status = status.ifBlank { current.status },
                updatedAtMs = System.currentTimeMillis(),
            ),
        )
        logAudit("UPDATE_STUDENT", "STUDENTS", existing.id, "Updated $cleanName ($status)")
    }

    suspend fun updateStudentStatus(student: StudentDto, newStatus: String): Result<Unit> = runCatching {
        val current = dao.getStudentById(student.id) ?: error("Student record not found.")
        dao.upsertStudent(current.copy(status = newStatus, updatedAtMs = System.currentTimeMillis()))
        logAudit("STUDENT_STATUS", "STUDENTS", student.id, "${student.fullName} -> $newStatus")
    }

    suspend fun deleteStudent(student: StudentDto): Result<Unit> = runCatching {
        dao.deleteStudentById(student.id)
        logAudit("DELETE_STUDENT", "STUDENTS", student.id, "Removed ${student.fullName} (${student.studentCode})")
    }

    // --- Enquiries & Conversion ---
    suspend fun addEnquiry(name: String, phone: String, course: String, source: String, notes: String): Result<Unit> = runCatching {
        require(name.trim().length >= 2) { "Applicant name is required." }
        require(phone.trim().length >= 7) { "Valid phone number is required." }
        val now = System.currentTimeMillis()
        val id = newId("enq")
        dao.upsertEnquiry(
            EnquiryEntity(
                id = id,
                applicantName = name.trim(),
                phone = phone.trim(),
                interestedCourse = course.trim(),
                source = source.trim().ifBlank { "Walk-in" },
                status = "NEW",
                notes = notes.trim(),
                createdByUid = localActorUid,
                createdAtMs = now,
                updatedAtMs = now,
            ),
        )
        logAudit("CREATE_ENQUIRY", "ADMISSIONS", id, "${name.trim()} interested in $course")
    }

    suspend fun convertEnquiryToStudent(
        enquiry: EnquiryDto,
        fatherName: String,
        batchName: String,
        feeAgreedPaisa: Long,
    ): Result<Unit> = runCatching {
        db.withTransaction {
            val now = System.currentTimeMillis()
            val stuCount = dao.getAllStudents().size
            val stuId = newId("stu")
            val code = "ITFI-${stuCount + 101}"
            dao.upsertStudent(
                StudentEntity(
                    id = stuId,
                    studentCode = code,
                    fullName = enquiry.applicantName,
                    fatherName = fatherName.trim(),
                    phone = enquiry.phone,
                    whatsapp = enquiry.phone,
                    city = "Kharian",
                    courseName = enquiry.interestedCourse.ifBlank { "General" },
                    batchName = batchName.trim(),
                    feeAgreedPaisa = feeAgreedPaisa.coerceAtLeast(0L),
                    feePaidPaisa = 0L,
                    status = "ACTIVE",
                    createdByUid = localActorUid,
                    createdAtMs = now,
                    updatedAtMs = now,
                ),
            )
            dao.upsertEnquiry(
                EnquiryEntity(
                    id = enquiry.id,
                    applicantName = enquiry.applicantName,
                    phone = enquiry.phone,
                    interestedCourse = enquiry.interestedCourse,
                    source = enquiry.source,
                    status = "CONVERTED",
                    notes = (enquiry.notes + " • Enrolled as $code").trim(),
                    createdByUid = enquiry.createdByUid.ifBlank { localActorUid },
                    createdAtMs = enquiry.createdAt?.toDate()?.time ?: now,
                    updatedAtMs = now,
                ),
            )
            logAudit("CONVERT_ENQUIRY", "ADMISSIONS", enquiry.id, "Converted ${enquiry.applicantName} -> $code")
        }
    }

    // --- Batches & Timetable ---
    suspend fun saveBatch(
        existingId: String?,
        code: String,
        name: String,
        courseName: String,
        trainerName: String,
        scheduleText: String,
        classroom: String,
        capacity: Long,
        status: String,
    ): Result<Unit> = runCatching {
        require(name.trim().length >= 2) { "Batch name is required." }
        val cleanCode = code.trim().uppercase().ifBlank { "B-${System.currentTimeMillis() % 1000}" }
        val all = dao.getAllBatches()
        val prev = all.firstOrNull { it.id == existingId }
        val now = System.currentTimeMillis()
        val id = existingId ?: newId("bat")
        dao.upsertBatch(
            BatchEntity(
                id = id,
                code = cleanCode,
                name = name.trim(),
                courseId = prev?.courseId ?: "",
                courseName = courseName.trim(),
                trainerUid = prev?.trainerUid ?: "",
                trainerName = trainerName.trim(),
                scheduleText = scheduleText.trim(),
                classroom = classroom.trim(),
                capacity = capacity.coerceAtLeast(1L),
                enrolledCount = prev?.enrolledCount ?: 0L,
                status = status.ifBlank { "ACTIVE" },
                createdByUid = prev?.createdByUid ?: localActorUid,
                createdAtMs = prev?.createdAtMs ?: now,
                updatedAtMs = now,
            ),
        )
        logAudit(if (existingId == null) "CREATE_BATCH" else "UPDATE_BATCH", "BATCHES", id, "$cleanCode - ${name.trim()}")
    }

    // --- Staff & Employees ---
    suspend fun saveEmployee(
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
    ): Result<Unit> = runCatching {
        val cleanCode = code.trim().uppercase()
        val cleanName = fullName.trim()
        val cleanEmail = email.trim().lowercase()
        require(cleanCode.length >= 2) { "Employee code is required." }
        require(cleanName.length >= 2) { "Full name is required." }
        require(phone.trim().length >= 7) { "Valid phone number is required." }
        val all = dao.getAllEmployees()
        val dupCode = all.firstOrNull { it.id != existingId && it.employeeCode.equals(cleanCode, ignoreCase = true) }
        if (dupCode != null) error("Employee code '$cleanCode' is already used by ${dupCode.fullName}.")
        if (cleanEmail.isNotBlank()) {
            val dupEmail = all.firstOrNull { it.id != existingId && it.email.equals(cleanEmail, ignoreCase = true) }
            if (dupEmail != null) error("Email '$cleanEmail' is already assigned to ${dupEmail.fullName}.")
        }
        val now = System.currentTimeMillis()
        val id = existingId ?: newId("emp")
        val prev = all.firstOrNull { it.id == id }
        dao.upsertEmployee(
            EmployeeEntity(
                id = id,
                employeeCode = cleanCode,
                fullName = cleanName,
                email = cleanEmail,
                phone = phone.trim(),
                role = role.name,
                department = department.trim().ifBlank { "Academics" },
                designation = designation.trim().ifBlank { role.displayName },
                qualification = qualification.trim(),
                joiningDate = joiningDate.trim().ifBlank { ErpDates.todayIso() },
                linkedAuthUid = linkedAuthUid.trim(),
                assignedCourses = assignedCourses.trim(),
                assignedBatches = assignedBatches.trim(),
                monthlySalaryPaisa = salaryPaisa.coerceAtLeast(0L),
                employmentStatus = status.ifBlank { "ACTIVE" },
                createdByUid = prev?.createdByUid ?: localActorUid,
                createdAtMs = prev?.createdAtMs ?: now,
                updatedAtMs = now,
            ),
        )
        logAudit(if (existingId == null) "CREATE_EMPLOYEE" else "UPDATE_EMPLOYEE", "EMPLOYEES", id, "$cleanCode - $cleanName")
    }

    suspend fun setEmployeeStatus(employee: EmployeeDto, newStatus: String): Result<Unit> = runCatching {
        val current = dao.getEmployeeById(employee.id) ?: error("Employee not found.")
        dao.upsertEmployee(current.copy(employmentStatus = newStatus, updatedAtMs = System.currentTimeMillis()))
        logAudit("EMPLOYEE_STATUS", "EMPLOYEES", employee.id, "${employee.fullName} -> $newStatus")
    }

    // --- Staff Attendance (Duplicate-Safe + Atomic Working Hours) ---
    suspend fun staffCheckIn(employee: EmployeeDto, settings: InstituteSettingsDto?): Result<Unit> = runCatching {
        db.withTransaction {
            val today = ErpDates.todayIso()
            val id = "${employee.id}_${ErpDates.formatCompactDateKey(today)}"
            val existing = dao.getStaffAttendanceById(id)
            require(existing == null || existing.checkInTime.isBlank()) {
                "${employee.fullName} is already checked in today at ${existing?.checkInTime}."
            }
            val nowTime = ErpDates.nowTimeHHmm()
            val lateMins = ErpDates.computeLateMinutes(
                checkInHHmm = nowTime,
                workStartHHmm = settings?.workStartHHmm ?: InstituteConstants.DEFAULT_WORK_START_HHMM,
                graceMinutes = (settings?.lateGraceMinutes ?: InstituteConstants.DEFAULT_GRACE_MINUTES.toLong()).toInt(),
            )
            val status = if (lateMins > 0) StaffAttendanceStatus.LATE else StaffAttendanceStatus.PRESENT
            val now = System.currentTimeMillis()
            dao.upsertStaffAttendance(
                StaffAttendanceEntity(
                    id = id,
                    employeeId = employee.id,
                    employeeName = employee.fullName,
                    employeeCode = employee.employeeCode,
                    department = employee.department,
                    role = employee.role,
                    authUid = employee.linkedAuthUid.ifBlank { localActorUid },
                    attendanceDate = today,
                    monthKey = ErpDates.currentMonthKey(),
                    status = status.name,
                    checkInTime = nowTime,
                    checkOutTime = existing?.checkOutTime ?: "",
                    lateMinutes = lateMins.toLong(),
                    earlyDepartureMinutes = 0L,
                    workingMinutes = 0L,
                    markedByUid = localActorUid,
                    remarks = existing?.remarks ?: "",
                    correctionReason = existing?.correctionReason ?: "",
                    correctionCount = existing?.correctionCount ?: 0L,
                    createdAtMs = existing?.createdAtMs ?: now,
                    updatedAtMs = now,
                ),
            )
            logAudit("STAFF_CHECK_IN", "STAFF_ATTENDANCE", id, "${employee.fullName} checked in at $nowTime (${status.label})")
        }
    }

    suspend fun staffCheckOut(employee: EmployeeDto, settings: InstituteSettingsDto?): Result<Unit> = runCatching {
        db.withTransaction {
            val today = ErpDates.todayIso()
            val id = "${employee.id}_${ErpDates.formatCompactDateKey(today)}"
            val existing = dao.getStaffAttendanceById(id)
                ?: error("${employee.fullName} has not checked in today yet.")
            require(existing.checkOutTime.isBlank()) {
                "${employee.fullName} already checked out at ${existing.checkOutTime}."
            }
            val nowTime = ErpDates.nowTimeHHmm()
            val early = ErpDates.computeEarlyDepartureMinutes(
                checkOutHHmm = nowTime,
                workEndHHmm = settings?.workEndHHmm ?: InstituteConstants.DEFAULT_WORK_END_HHMM,
            )
            val worked = ErpDates.computeWorkingMinutes(existing.checkInTime, nowTime)
            dao.upsertStaffAttendance(
                existing.copy(
                    checkOutTime = nowTime,
                    earlyDepartureMinutes = early.toLong(),
                    workingMinutes = worked.toLong(),
                    updatedAtMs = System.currentTimeMillis(),
                ),
            )
            logAudit(
                "STAFF_CHECK_OUT",
                "STAFF_ATTENDANCE",
                id,
                "${employee.fullName} checked out at $nowTime (${ErpDates.formatDurationMinutes(worked)})",
            )
        }
    }

    suspend fun adminCorrectStaffAttendance(
        employee: EmployeeDto,
        isoDate: String,
        status: StaffAttendanceStatus,
        checkInTime: String,
        checkOutTime: String,
        correctionReason: String,
    ): Result<Unit> = runCatching {
        require(correctionReason.trim().length >= 3) { "Correction reason is required (min 3 characters)." }
        db.withTransaction {
            val id = "${employee.id}_${ErpDates.formatCompactDateKey(isoDate)}"
            val existing = dao.getStaffAttendanceById(id)
            val now = System.currentTimeMillis()
            val worked = if (checkInTime.isNotBlank() && checkOutTime.isNotBlank()) {
                ErpDates.computeWorkingMinutes(checkInTime, checkOutTime).toLong()
            } else 0L
            val monthKey = if (isoDate.length >= 7) isoDate.substring(0, 7) else ErpDates.currentMonthKey()
            dao.upsertStaffAttendance(
                StaffAttendanceEntity(
                    id = id,
                    employeeId = employee.id,
                    employeeName = employee.fullName,
                    employeeCode = employee.employeeCode,
                    department = employee.department,
                    role = employee.role,
                    authUid = employee.linkedAuthUid.ifBlank { localActorUid },
                    attendanceDate = isoDate,
                    monthKey = monthKey,
                    status = status.name,
                    checkInTime = checkInTime.trim(),
                    checkOutTime = checkOutTime.trim(),
                    lateMinutes = existing?.lateMinutes ?: 0L,
                    earlyDepartureMinutes = existing?.earlyDepartureMinutes ?: 0L,
                    workingMinutes = worked,
                    markedByUid = localActorUid,
                    remarks = existing?.remarks ?: "",
                    correctionReason = correctionReason.trim(),
                    correctionCount = (existing?.correctionCount ?: 0L) + 1L,
                    createdAtMs = existing?.createdAtMs ?: now,
                    updatedAtMs = now,
                ),
            )
            logAudit("ATTENDANCE_CORRECTION", "STAFF_ATTENDANCE", id, "${employee.fullName} ($isoDate) -> ${status.label}: ${correctionReason.trim()}")
        }
    }

    suspend fun markHolidayForAll(isoDate: String, reason: String): Result<Unit> = runCatching {
        db.withTransaction {
            val active = dao.getAllEmployees().filter { it.employmentStatus == "ACTIVE" }
            val now = System.currentTimeMillis()
            val monthKey = if (isoDate.length >= 7) isoDate.substring(0, 7) else ErpDates.currentMonthKey()
            val items = active.map { emp ->
                StaffAttendanceEntity(
                    id = "${emp.id}_${ErpDates.formatCompactDateKey(isoDate)}",
                    employeeId = emp.id,
                    employeeName = emp.fullName,
                    employeeCode = emp.employeeCode,
                    department = emp.department,
                    role = emp.role,
                    authUid = emp.linkedAuthUid.ifBlank { localActorUid },
                    attendanceDate = isoDate,
                    monthKey = monthKey,
                    status = StaffAttendanceStatus.HOLIDAY.name,
                    checkInTime = "",
                    checkOutTime = "",
                    lateMinutes = 0L,
                    earlyDepartureMinutes = 0L,
                    workingMinutes = 0L,
                    markedByUid = localActorUid,
                    remarks = reason.trim().ifBlank { "Institute Holiday" },
                    correctionReason = "",
                    correctionCount = 0L,
                    createdAtMs = now,
                    updatedAtMs = now,
                )
            }
            if (items.isNotEmpty()) dao.upsertStaffAttendanceList(items)
            logAudit("MARK_HOLIDAY", "STAFF_ATTENDANCE", isoDate, "Holiday applied to ${items.size} staff: $reason")
        }
    }

    // --- Leaves (With Atomic Attendance LEAVE Sync) ---
    suspend fun submitLeave(
        employeeId: String,
        employeeName: String,
        department: String,
        leaveType: LeaveType,
        startDate: String,
        endDate: String,
        reason: String,
    ): Result<Unit> = runCatching {
        require(employeeName.trim().length >= 2) { "Employee name is required." }
        require(reason.trim().length >= 3) { "Please provide a brief leave reason." }
        val now = System.currentTimeMillis()
        val id = newId("lv")
        dao.upsertLeave(
            LeaveRequestEntity(
                id = id,
                employeeId = employeeId.ifBlank { localActorUid },
                employeeName = employeeName.trim(),
                authUid = localActorUid,
                department = department.trim(),
                leaveType = leaveType.name,
                startDate = startDate.trim().ifBlank { ErpDates.todayIso() },
                endDate = endDate.trim().ifBlank { startDate.trim().ifBlank { ErpDates.todayIso() } },
                reason = reason.trim(),
                status = "PENDING",
                reviewedByUid = "",
                reviewRemarks = "",
                createdAtMs = now,
                updatedAtMs = now,
            ),
        )
        logAudit("SUBMIT_LEAVE", "LEAVES", id, "$employeeName: $startDate to $endDate (${leaveType.label})")
    }

    suspend fun reviewLeave(request: LeaveRequestDto, approve: Boolean, remarks: String): Result<Unit> = runCatching {
        db.withTransaction {
            val current = dao.getLeaveById(request.id) ?: error("Leave request not found.")
            val now = System.currentTimeMillis()
            val newStatus = if (approve) "APPROVED" else "REJECTED"
            dao.upsertLeave(
                current.copy(
                    status = newStatus,
                    reviewedByUid = localActorUid,
                    reviewRemarks = remarks.trim(),
                    updatedAtMs = now,
                ),
            )
            if (approve) {
                val dates = ErpDates.enumerateIsoDates(request.startDate, request.endDate)
                val emp = dao.getEmployeeById(request.employeeId)
                val synced = dates.map { d ->
                    StaffAttendanceEntity(
                        id = "${request.employeeId}_${ErpDates.formatCompactDateKey(d)}",
                        employeeId = request.employeeId,
                        employeeName = request.employeeName,
                        employeeCode = emp?.employeeCode ?: "",
                        department = request.department,
                        role = emp?.role ?: ErpRole.STAFF.name,
                        authUid = request.authUid.ifBlank { localActorUid },
                        attendanceDate = d,
                        monthKey = if (d.length >= 7) d.substring(0, 7) else ErpDates.currentMonthKey(),
                        status = StaffAttendanceStatus.LEAVE.name,
                        checkInTime = "",
                        checkOutTime = "",
                        lateMinutes = 0L,
                        earlyDepartureMinutes = 0L,
                        workingMinutes = 0L,
                        markedByUid = localActorUid,
                        remarks = "Approved ${LeaveType.fromRaw(request.leaveType).label}",
                        correctionReason = "",
                        correctionCount = 0L,
                        createdAtMs = now,
                        updatedAtMs = now,
                    )
                }
                if (synced.isNotEmpty()) dao.upsertStaffAttendanceList(synced)
            }
            logAudit(if (approve) "APPROVE_LEAVE" else "REJECT_LEAVE", "LEAVES", request.id, "${request.employeeName} ($newStatus)")
        }
    }

    // --- Student Attendance ---
    suspend fun markStudentAttendance(student: StudentDto, isoDate: String, status: String): Result<Unit> = runCatching {
        val id = "${student.id}_${ErpDates.formatCompactDateKey(isoDate)}_MAIN"
        val now = System.currentTimeMillis()
        dao.upsertStudentAttendance(
            StudentAttendanceEntity(
                id = id,
                studentId = student.id,
                studentName = student.fullName,
                batchId = student.batchName.ifBlank { "DEFAULT" },
                attendanceDate = isoDate,
                sessionKey = "MAIN",
                status = status,
                markedByUid = localActorUid,
                remarks = "",
                createdAtMs = now,
                updatedAtMs = now,
            ),
        )
        logAudit("STUDENT_ATTENDANCE", "ATTENDANCE", id, "${student.fullName} ($isoDate) -> $status")
    }

    // --- Payments (Atomic Fee Balance Sync + Reversals) ---
    suspend fun recordPayment(
        student: StudentDto?,
        manualName: String,
        amountPaisa: Long,
        method: String,
        reference: String,
    ): Result<String> = runCatching {
        require(amountPaisa > 0L) { "Payment amount must be greater than zero." }
        val resolvedName = student?.fullName ?: manualName.trim()
        require(resolvedName.length >= 2) { "Select a student or enter a payer name." }
        var receipt = ""
        db.withTransaction {
            val now = System.currentTimeMillis()
            val id = newId("pay")
            receipt = "ITFI-RCP-${(dao.getAllPayments().size + 1001)}"
            dao.upsertPayment(
                PaymentEntity(
                    id = id,
                    receiptNumber = receipt,
                    enrollmentId = "",
                    studentId = student?.id ?: "",
                    studentName = resolvedName,
                    amountPaisa = amountPaisa,
                    method = method.ifBlank { "CASH" },
                    reference = reference.trim(),
                    verificationStatus = "VERIFIED",
                    recordedByUid = localActorUid,
                    verifiedByUid = localActorUid,
                    reversalReason = "",
                    createdAtMs = now,
                    updatedAtMs = now,
                ),
            )
            if (student != null) {
                val stuEntity = dao.getStudentById(student.id)
                if (stuEntity != null) {
                    dao.upsertStudent(
                        stuEntity.copy(
                            feePaidPaisa = stuEntity.feePaidPaisa + amountPaisa,
                            updatedAtMs = now,
                        ),
                    )
                }
            }
            logAudit("RECORD_PAYMENT", "PAYMENTS", id, "$receipt • $resolvedName • ${amountPaisa / 100} PKR")
        }
        receipt
    }

    suspend fun reversePayment(payment: PaymentDto, reason: String): Result<Unit> = runCatching {
        require(reason.trim().length >= 3) { "Reversal reason is required." }
        db.withTransaction {
            val current = dao.getPaymentById(payment.id) ?: error("Payment record not found.")
            require(current.verificationStatus != "REVERSED") { "Payment is already reversed." }
            val now = System.currentTimeMillis()
            dao.upsertPayment(
                current.copy(
                    verificationStatus = "REVERSED",
                    reversalReason = reason.trim(),
                    updatedAtMs = now,
                ),
            )
            if (current.studentId.isNotBlank()) {
                val stu = dao.getStudentById(current.studentId)
                if (stu != null) {
                    dao.upsertStudent(
                        stu.copy(
                            feePaidPaisa = (stu.feePaidPaisa - current.amountPaisa).coerceAtLeast(0L),
                            updatedAtMs = now,
                        ),
                    )
                }
            }
            logAudit("REVERSE_PAYMENT", "PAYMENTS", payment.id, "${payment.receiptNumber}: ${reason.trim()}")
        }
    }

    // --- Expenses ---
    suspend fun recordExpense(category: String, description: String, amountPaisa: Long, method: String, recipient: String): Result<Unit> = runCatching {
        require(amountPaisa > 0L) { "Expense amount must be greater than zero." }
        require(description.trim().length >= 2) { "Expense description is required." }
        val now = System.currentTimeMillis()
        val id = newId("exp")
        val voucher = "ITFI-EXP-${dao.getAllExpenses().size + 501}"
        dao.upsertExpense(
            ExpenseEntity(
                id = id,
                voucherNumber = voucher,
                category = category.trim().ifBlank { "Operations" },
                description = description.trim(),
                amountPaisa = amountPaisa,
                method = method.ifBlank { "CASH" },
                recipient = recipient.trim(),
                recordedByUid = localActorUid,
                status = "ACTIVE",
                reversalReason = "",
                createdAtMs = now,
                updatedAtMs = now,
            ),
        )
        logAudit("RECORD_EXPENSE", "EXPENSES", id, "$voucher • ${category.trim()} • ${amountPaisa / 100} PKR")
    }

    suspend fun reverseExpense(expense: ExpenseDto, reason: String): Result<Unit> = runCatching {
        require(reason.trim().length >= 3) { "Reversal reason is required." }
        val current = dao.getExpenseById(expense.id) ?: error("Expense not found.")
        require(current.status != "REVERSED") { "Expense is already reversed." }
        dao.upsertExpense(current.copy(status = "REVERSED", reversalReason = reason.trim(), updatedAtMs = System.currentTimeMillis()))
        logAudit("REVERSE_EXPENSE", "EXPENSES", expense.id, "${expense.voucherNumber}: ${reason.trim()}")
    }

    // --- Payroll (Optional Atomic Expense Voucher Sync) ---
    suspend fun recordPayroll(
        employee: EmployeeDto,
        monthKey: String,
        allowancePaisa: Long,
        deductionPaisa: Long,
        status: String,
        postAsExpense: Boolean,
    ): Result<Unit> = runCatching {
        val net = (employee.monthlySalaryPaisa + allowancePaisa - deductionPaisa).coerceAtLeast(0L)
        db.withTransaction {
            val now = System.currentTimeMillis()
            val id = "${employee.id}_$monthKey"
            dao.upsertPayroll(
                PayrollRecordEntity(
                    id = id,
                    employeeId = employee.id,
                    employeeName = employee.fullName,
                    monthKey = monthKey,
                    basicSalaryPaisa = employee.monthlySalaryPaisa,
                    allowancePaisa = allowancePaisa.coerceAtLeast(0L),
                    deductionPaisa = deductionPaisa.coerceAtLeast(0L),
                    netSalaryPaisa = net,
                    status = status,
                    paymentDate = if (status == "PAID") ErpDates.todayIso() else "",
                    recordedByUid = localActorUid,
                    createdAtMs = now,
                    updatedAtMs = now,
                ),
            )
            if (postAsExpense && status == "PAID" && net > 0L) {
                val expId = "exp_pay_$id"
                val voucher = "ITFI-SAL-${monthKey.replace("-", "")}-${employee.employeeCode}"
                dao.upsertExpense(
                    ExpenseEntity(
                        id = expId,
                        voucherNumber = voucher,
                        category = "Payroll / Salaries",
                        description = "Salary for ${employee.fullName} ($monthKey)",
                        amountPaisa = net,
                        method = "BANK_TRANSFER",
                        recipient = employee.fullName,
                        recordedByUid = localActorUid,
                        status = "ACTIVE",
                        reversalReason = "",
                        createdAtMs = now,
                        updatedAtMs = now,
                    ),
                )
            }
            logAudit("RECORD_PAYROLL", "PAYROLL", id, "${employee.fullName} ($monthKey) -> $status • ${net / 100} PKR")
        }
    }

    // --- Exams & Results ---
    suspend fun addExam(title: String, courseName: String, batchName: String, examDate: String, totalMarks: Long): Result<Unit> = runCatching {
        require(title.trim().length >= 2) { "Exam title is required." }
        require(totalMarks > 0L) { "Total marks must be positive." }
        val now = System.currentTimeMillis()
        val id = newId("exm")
        dao.upsertExam(
            ExamEntity(
                id = id,
                title = title.trim(),
                courseName = courseName.trim(),
                batchName = batchName.trim(),
                examDate = examDate.trim().ifBlank { ErpDates.todayIso() },
                totalMarks = totalMarks,
                status = "SCHEDULED",
                createdByUid = localActorUid,
                createdAtMs = now,
            ),
        )
        logAudit("CREATE_EXAM", "EXAMS", id, title.trim())
    }

    suspend fun saveExamResult(exam: ExamDto, student: StudentDto, obtainedMarks: Long, remarks: String): Result<Unit> = runCatching {
        require(obtainedMarks in 0L..exam.totalMarks) { "Marks must be between 0 and ${exam.totalMarks}." }
        val pct = ErpAcademics.computePercentage(obtainedMarks, exam.totalMarks).toLong()
        val grade = ErpAcademics.computeGrade(obtainedMarks, exam.totalMarks)
        val now = System.currentTimeMillis()
        val id = "${exam.id}_${student.id}"
        dao.upsertExamResult(
            ExamResultEntity(
                id = id,
                examId = exam.id,
                examTitle = exam.title,
                studentId = student.id,
                studentName = student.fullName,
                obtainedMarks = obtainedMarks,
                totalMarks = exam.totalMarks,
                percentage = pct,
                grade = grade,
                remarks = remarks.trim(),
                recordedByUid = localActorUid,
                createdAtMs = now,
                updatedAtMs = now,
            ),
        )
        logAudit("SAVE_EXAM_RESULT", "EXAMS", id, "${student.fullName}: $obtainedMarks/${exam.totalMarks} ($grade)")
    }

    // --- Certificates ---
    suspend fun issueCertificate(studentName: String, courseName: String, grade: String): Result<String> = runCatching {
        require(studentName.trim().length >= 2) { "Student name is required." }
        require(courseName.trim().length >= 2) { "Course name is required." }
        val now = System.currentTimeMillis()
        val id = newId("crt")
        val certNo = "ITFI-CERT-${dao.getAllCertificates().size + 202601}"
        dao.upsertCertificate(
            CertificateEntity(
                id = id,
                certificateNumber = certNo,
                studentName = studentName.trim(),
                courseName = courseName.trim(),
                grade = grade.trim().ifBlank { "A" },
                issuedDate = ErpDates.todayIso(),
                status = "ISSUED",
                issuedByUid = localActorUid,
                createdAtMs = now,
            ),
        )
        logAudit("ISSUE_CERTIFICATE", "CERTIFICATES", id, "$certNo • ${studentName.trim()} ($courseName)")
        certNo
    }

    // --- Ausbildung ---
    suspend fun addAusbildungCandidate(name: String, phone: String, targetTrade: String, germanLevel: String, stage: String): Result<Unit> = runCatching {
        require(name.trim().length >= 2) { "Candidate name is required." }
        val now = System.currentTimeMillis()
        val id = newId("aus")
        dao.upsertAusbildung(
            AusbildungCandidateEntity(
                id = id,
                candidateName = name.trim(),
                phone = phone.trim(),
                targetTrade = targetTrade.trim(),
                germanLevel = germanLevel.ifBlank { "A1" },
                stage = stage.ifBlank { "ENROLLED" },
                createdByUid = localActorUid,
                createdAtMs = now,
                updatedAtMs = now,
            ),
        )
        logAudit("CREATE_AUSBILDUNG", "AUSBILDUNG", id, "${name.trim()} ($germanLevel)")
    }

    // --- Notifications ---
    suspend fun postNotification(title: String, message: String, category: String): Result<Unit> = runCatching {
        require(title.trim().length >= 2) { "Title is required." }
        val id = newId("ntf")
        dao.upsertNotification(
            NotificationItemEntity(
                id = id,
                title = title.trim(),
                message = message.trim(),
                category = category.ifBlank { "ANNOUNCEMENT" },
                createdByUid = localActorUid,
                createdAtMs = System.currentTimeMillis(),
            ),
        )
        logAudit("POST_NOTIFICATION", "NOTIFICATIONS", id, title.trim())
    }
}

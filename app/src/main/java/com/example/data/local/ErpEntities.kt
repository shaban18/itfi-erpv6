package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.AuditLogDto
import com.example.domain.AusbildungCandidateDto
import com.example.domain.BatchDto
import com.example.domain.CertificateDto
import com.example.domain.CourseDto
import com.example.domain.EmployeeDto
import com.example.domain.EnquiryDto
import com.example.domain.ExamDto
import com.example.domain.ExamResultDto
import com.example.domain.ExpenseDto
import com.example.domain.InstituteSettingsDto
import com.example.domain.LeaveRequestDto
import com.example.domain.NotificationItemDto
import com.example.domain.PaymentDto
import com.example.domain.PayrollRecordDto
import com.example.domain.StaffAttendanceDto
import com.example.domain.StudentAttendanceDto
import com.example.domain.StudentDto
import com.google.firebase.Timestamp
import java.util.Date

private fun Long.toTs(): Timestamp? = if (this > 0L) Timestamp(Date(this)) else null

@Entity(tableName = "institute_settings")
data class InstituteSettingsEntity(
    @PrimaryKey val id: String,
    val instituteName: String,
    val tagline: String,
    val address: String,
    val phone: String,
    val email: String,
    val website: String,
    val currencyCode: String,
    val currencySymbol: String,
    val timezone: String,
    val dateFormat: String,
    val attendanceWarningThreshold: Long,
    val ausbildungProgramYear: Long,
    val workStartHHmm: String,
    val workEndHHmm: String,
    val lateGraceMinutes: Long,
    val updatedAtMs: Long,
) {
    fun toDto() = InstituteSettingsDto(
        id = id,
        instituteName = instituteName,
        tagline = tagline,
        address = address,
        phone = phone,
        email = email,
        website = website,
        currencyCode = currencyCode,
        currencySymbol = currencySymbol,
        timezone = timezone,
        dateFormat = dateFormat,
        attendanceWarningThreshold = attendanceWarningThreshold,
        ausbildungProgramYear = ausbildungProgramYear,
        workStartHHmm = workStartHHmm,
        workEndHHmm = workEndHHmm,
        lateGraceMinutes = lateGraceMinutes,
        updatedAt = updatedAtMs.toTs(),
    )
}

@Entity(tableName = "courses")
data class CourseEntity(
    @PrimaryKey val id: String,
    val code: String,
    val name: String,
    val category: String,
    val description: String,
    val status: String,
    val feeOneMonthPaisa: Long,
    val feeTwoMonthsPaisa: Long,
    val feeThreeMonthsPaisa: Long,
    val createdByUid: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
) {
    fun toDto() = CourseDto(
        id = id, code = code, name = name, category = category, description = description,
        status = status, feeOneMonthPaisa = feeOneMonthPaisa, feeTwoMonthsPaisa = feeTwoMonthsPaisa,
        feeThreeMonthsPaisa = feeThreeMonthsPaisa, createdByUid = createdByUid,
        createdAt = createdAtMs.toTs(), updatedAt = updatedAtMs.toTs(),
    )
}

@Entity(tableName = "students")
data class StudentEntity(
    @PrimaryKey val id: String,
    val studentCode: String,
    val fullName: String,
    val fatherName: String,
    val phone: String,
    val whatsapp: String,
    val city: String,
    val courseName: String,
    val batchName: String,
    val feeAgreedPaisa: Long,
    val feePaidPaisa: Long,
    val status: String,
    val createdByUid: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
) {
    fun toDto() = StudentDto(
        id = id, studentCode = studentCode, fullName = fullName, fatherName = fatherName,
        phone = phone, whatsapp = whatsapp, city = city, courseName = courseName,
        batchName = batchName, feeAgreedPaisa = feeAgreedPaisa, feePaidPaisa = feePaidPaisa,
        status = status, createdByUid = createdByUid,
        createdAt = createdAtMs.toTs(), updatedAt = updatedAtMs.toTs(),
    )
}

@Entity(tableName = "enquiries")
data class EnquiryEntity(
    @PrimaryKey val id: String,
    val applicantName: String,
    val phone: String,
    val interestedCourse: String,
    val source: String,
    val status: String,
    val notes: String,
    val createdByUid: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
) {
    fun toDto() = EnquiryDto(
        id = id, applicantName = applicantName, phone = phone, interestedCourse = interestedCourse,
        source = source, status = status, notes = notes, createdByUid = createdByUid,
        createdAt = createdAtMs.toTs(), updatedAt = updatedAtMs.toTs(),
    )
}

@Entity(tableName = "batches")
data class BatchEntity(
    @PrimaryKey val id: String,
    val code: String,
    val name: String,
    val courseId: String,
    val courseName: String,
    val trainerUid: String,
    val trainerName: String,
    val scheduleText: String,
    val classroom: String,
    val capacity: Long,
    val enrolledCount: Long,
    val status: String,
    val createdByUid: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
) {
    fun toDto() = BatchDto(
        id = id, code = code, name = name, courseId = courseId, courseName = courseName,
        trainerUid = trainerUid, trainerName = trainerName, scheduleText = scheduleText,
        classroom = classroom, capacity = capacity, enrolledCount = enrolledCount, status = status,
        createdByUid = createdByUid, createdAt = createdAtMs.toTs(), updatedAt = updatedAtMs.toTs(),
    )
}

@Entity(tableName = "employees")
data class EmployeeEntity(
    @PrimaryKey val id: String,
    val employeeCode: String,
    val fullName: String,
    val email: String,
    val phone: String,
    val role: String,
    val department: String,
    val designation: String,
    val qualification: String,
    val joiningDate: String,
    val linkedAuthUid: String,
    val assignedCourses: String,
    val assignedBatches: String,
    val monthlySalaryPaisa: Long,
    val employmentStatus: String,
    val createdByUid: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
) {
    fun toDto() = EmployeeDto(
        id = id, employeeCode = employeeCode, fullName = fullName, email = email, phone = phone,
        role = role, department = department, designation = designation, qualification = qualification,
        joiningDate = joiningDate, linkedAuthUid = linkedAuthUid, assignedCourses = assignedCourses,
        assignedBatches = assignedBatches, monthlySalaryPaisa = monthlySalaryPaisa,
        employmentStatus = employmentStatus, createdByUid = createdByUid,
        createdAt = createdAtMs.toTs(), updatedAt = updatedAtMs.toTs(),
    )
}

@Entity(tableName = "staff_attendance")
data class StaffAttendanceEntity(
    @PrimaryKey val id: String,
    val employeeId: String,
    val employeeName: String,
    val employeeCode: String,
    val department: String,
    val role: String,
    val authUid: String,
    val attendanceDate: String,
    val monthKey: String,
    val status: String,
    val checkInTime: String,
    val checkOutTime: String,
    val lateMinutes: Long,
    val earlyDepartureMinutes: Long,
    val workingMinutes: Long,
    val markedByUid: String,
    val remarks: String,
    val correctionReason: String,
    val correctionCount: Long,
    val createdAtMs: Long,
    val updatedAtMs: Long,
) {
    fun toDto() = StaffAttendanceDto(
        id = id, employeeId = employeeId, employeeName = employeeName, employeeCode = employeeCode,
        department = department, role = role, authUid = authUid, attendanceDate = attendanceDate,
        monthKey = monthKey, status = status, checkInTime = checkInTime, checkOutTime = checkOutTime,
        lateMinutes = lateMinutes, earlyDepartureMinutes = earlyDepartureMinutes,
        workingMinutes = workingMinutes, markedByUid = markedByUid, remarks = remarks,
        correctionReason = correctionReason, correctionCount = correctionCount,
        createdAt = createdAtMs.toTs(), updatedAt = updatedAtMs.toTs(),
    )
}

@Entity(tableName = "leave_requests")
data class LeaveRequestEntity(
    @PrimaryKey val id: String,
    val employeeId: String,
    val employeeName: String,
    val authUid: String,
    val department: String,
    val leaveType: String,
    val startDate: String,
    val endDate: String,
    val reason: String,
    val status: String,
    val reviewedByUid: String,
    val reviewRemarks: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
) {
    fun toDto() = LeaveRequestDto(
        id = id, employeeId = employeeId, employeeName = employeeName, authUid = authUid,
        department = department, leaveType = leaveType, startDate = startDate, endDate = endDate,
        reason = reason, status = status, reviewedByUid = reviewedByUid,
        reviewRemarks = reviewRemarks, createdAt = createdAtMs.toTs(), updatedAt = updatedAtMs.toTs(),
    )
}

@Entity(tableName = "student_attendance")
data class StudentAttendanceEntity(
    @PrimaryKey val id: String,
    val studentId: String,
    val studentName: String,
    val batchId: String,
    val attendanceDate: String,
    val sessionKey: String,
    val status: String,
    val markedByUid: String,
    val remarks: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
) {
    fun toDto() = StudentAttendanceDto(
        id = id, studentId = studentId, studentName = studentName, batchId = batchId,
        attendanceDate = attendanceDate, sessionKey = sessionKey, status = status,
        markedByUid = markedByUid, remarks = remarks,
        createdAt = createdAtMs.toTs(), updatedAt = updatedAtMs.toTs(),
    )
}

@Entity(tableName = "payments")
data class PaymentEntity(
    @PrimaryKey val id: String,
    val receiptNumber: String,
    val enrollmentId: String,
    val studentId: String,
    val studentName: String,
    val amountPaisa: Long,
    val method: String,
    val reference: String,
    val verificationStatus: String,
    val recordedByUid: String,
    val verifiedByUid: String,
    val reversalReason: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
) {
    fun toDto() = PaymentDto(
        id = id, receiptNumber = receiptNumber, enrollmentId = enrollmentId,
        studentId = studentId, studentName = studentName, amountPaisa = amountPaisa,
        method = method, reference = reference, verificationStatus = verificationStatus,
        recordedByUid = recordedByUid, verifiedByUid = verifiedByUid, reversalReason = reversalReason,
        createdAt = createdAtMs.toTs(), updatedAt = updatedAtMs.toTs(),
    )
}

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey val id: String,
    val voucherNumber: String,
    val category: String,
    val description: String,
    val amountPaisa: Long,
    val method: String,
    val recipient: String,
    val recordedByUid: String,
    val status: String,
    val reversalReason: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
) {
    fun toDto() = ExpenseDto(
        id = id, voucherNumber = voucherNumber, category = category, description = description,
        amountPaisa = amountPaisa, method = method, recipient = recipient,
        recordedByUid = recordedByUid, status = status, reversalReason = reversalReason,
        createdAt = createdAtMs.toTs(), updatedAt = updatedAtMs.toTs(),
    )
}

@Entity(tableName = "payroll_records")
data class PayrollRecordEntity(
    @PrimaryKey val id: String,
    val employeeId: String,
    val employeeName: String,
    val monthKey: String,
    val basicSalaryPaisa: Long,
    val allowancePaisa: Long,
    val deductionPaisa: Long,
    val netSalaryPaisa: Long,
    val status: String,
    val paymentDate: String,
    val recordedByUid: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
) {
    fun toDto() = PayrollRecordDto(
        id = id, employeeId = employeeId, employeeName = employeeName, monthKey = monthKey,
        basicSalaryPaisa = basicSalaryPaisa, allowancePaisa = allowancePaisa,
        deductionPaisa = deductionPaisa, netSalaryPaisa = netSalaryPaisa, status = status,
        paymentDate = paymentDate, recordedByUid = recordedByUid,
        createdAt = createdAtMs.toTs(), updatedAt = updatedAtMs.toTs(),
    )
}

@Entity(tableName = "exams")
data class ExamEntity(
    @PrimaryKey val id: String,
    val title: String,
    val courseName: String,
    val batchName: String,
    val examDate: String,
    val totalMarks: Long,
    val status: String,
    val createdByUid: String,
    val createdAtMs: Long,
) {
    fun toDto() = ExamDto(
        id = id, title = title, courseName = courseName, batchName = batchName,
        examDate = examDate, totalMarks = totalMarks, status = status,
        createdByUid = createdByUid, createdAt = createdAtMs.toTs(),
    )
}

@Entity(tableName = "exam_results")
data class ExamResultEntity(
    @PrimaryKey val id: String,
    val examId: String,
    val examTitle: String,
    val studentId: String,
    val studentName: String,
    val obtainedMarks: Long,
    val totalMarks: Long,
    val percentage: Long,
    val grade: String,
    val remarks: String,
    val recordedByUid: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
) {
    fun toDto() = ExamResultDto(
        id = id, examId = examId, examTitle = examTitle, studentId = studentId,
        studentName = studentName, obtainedMarks = obtainedMarks, totalMarks = totalMarks,
        percentage = percentage, grade = grade, remarks = remarks,
        recordedByUid = recordedByUid, createdAt = createdAtMs.toTs(), updatedAt = updatedAtMs.toTs(),
    )
}

@Entity(tableName = "certificates")
data class CertificateEntity(
    @PrimaryKey val id: String,
    val certificateNumber: String,
    val studentName: String,
    val courseName: String,
    val grade: String,
    val issuedDate: String,
    val status: String,
    val issuedByUid: String,
    val createdAtMs: Long,
) {
    fun toDto() = CertificateDto(
        id = id, certificateNumber = certificateNumber, studentName = studentName,
        courseName = courseName, grade = grade, issuedDate = issuedDate, status = status,
        issuedByUid = issuedByUid, createdAt = createdAtMs.toTs(),
    )
}

@Entity(tableName = "ausbildung_candidates")
data class AusbildungCandidateEntity(
    @PrimaryKey val id: String,
    val candidateName: String,
    val phone: String,
    val targetTrade: String,
    val germanLevel: String,
    val stage: String,
    val createdByUid: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
) {
    fun toDto() = AusbildungCandidateDto(
        id = id, candidateName = candidateName, phone = phone, targetTrade = targetTrade,
        germanLevel = germanLevel, stage = stage, createdByUid = createdByUid,
        createdAt = createdAtMs.toTs(), updatedAt = updatedAtMs.toTs(),
    )
}

@Entity(tableName = "notifications")
data class NotificationItemEntity(
    @PrimaryKey val id: String,
    val title: String,
    val message: String,
    val category: String,
    val createdByUid: String,
    val createdAtMs: Long,
) {
    fun toDto() = NotificationItemDto(
        id = id, title = title, message = message, category = category,
        createdByUid = createdByUid, createdAt = createdAtMs.toTs(),
    )
}

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val actorUid: String,
    val actorEmail: String,
    val action: String,
    val module: String,
    val recordId: String,
    val reason: String,
    val createdAtMs: Long,
) {
    fun toDto() = AuditLogDto(
        id = id, actorUid = actorUid, actorEmail = actorEmail, action = action,
        module = module, recordId = recordId, reason = reason,
        createdAt = createdAtMs.toTs(),
    )
}

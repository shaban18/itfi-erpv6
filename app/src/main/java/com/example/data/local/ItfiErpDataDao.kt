package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ItfiErpDataDao {
    // Settings
    @Query("SELECT * FROM institute_settings WHERE id = :id LIMIT 1")
    fun observeSettings(id: String): Flow<InstituteSettingsEntity?>

    @Query("SELECT * FROM institute_settings WHERE id = :id LIMIT 1")
    suspend fun getSettings(id: String): InstituteSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(item: InstituteSettingsEntity)

    // Courses
    @Query("SELECT * FROM courses ORDER BY code ASC")
    fun observeCourses(): Flow<List<CourseEntity>>

    @Query("SELECT * FROM courses ORDER BY code ASC")
    suspend fun getAllCourses(): List<CourseEntity>

    @Query("SELECT COUNT(*) FROM courses")
    suspend fun countCourses(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCourse(item: CourseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCourses(items: List<CourseEntity>)

    // Students
    @Query("SELECT * FROM students ORDER BY createdAtMs DESC")
    fun observeStudents(): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students ORDER BY createdAtMs DESC")
    suspend fun getAllStudents(): List<StudentEntity>

    @Query("SELECT * FROM students WHERE id = :id LIMIT 1")
    suspend fun getStudentById(id: String): StudentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudent(item: StudentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudents(items: List<StudentEntity>)

    @Query("DELETE FROM students WHERE id = :id")
    suspend fun deleteStudentById(id: String)

    // Enquiries
    @Query("SELECT * FROM enquiries ORDER BY createdAtMs DESC")
    fun observeEnquiries(): Flow<List<EnquiryEntity>>

    @Query("SELECT * FROM enquiries ORDER BY createdAtMs DESC")
    suspend fun getAllEnquiries(): List<EnquiryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEnquiry(item: EnquiryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEnquiries(items: List<EnquiryEntity>)

    // Batches
    @Query("SELECT * FROM batches ORDER BY name ASC")
    fun observeBatches(): Flow<List<BatchEntity>>

    @Query("SELECT * FROM batches ORDER BY name ASC")
    suspend fun getAllBatches(): List<BatchEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBatch(item: BatchEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBatches(items: List<BatchEntity>)

    // Employees
    @Query("SELECT * FROM employees ORDER BY fullName ASC")
    fun observeEmployees(): Flow<List<EmployeeEntity>>

    @Query("SELECT * FROM employees ORDER BY fullName ASC")
    suspend fun getAllEmployees(): List<EmployeeEntity>

    @Query("SELECT * FROM employees WHERE id = :id LIMIT 1")
    suspend fun getEmployeeById(id: String): EmployeeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEmployee(item: EmployeeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEmployees(items: List<EmployeeEntity>)

    // Staff Attendance
    @Query("SELECT * FROM staff_attendance ORDER BY attendanceDate DESC, employeeName ASC")
    fun observeStaffAttendance(): Flow<List<StaffAttendanceEntity>>

    @Query("SELECT * FROM staff_attendance ORDER BY attendanceDate DESC")
    suspend fun getAllStaffAttendance(): List<StaffAttendanceEntity>

    @Query("SELECT * FROM staff_attendance WHERE id = :id LIMIT 1")
    suspend fun getStaffAttendanceById(id: String): StaffAttendanceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStaffAttendance(item: StaffAttendanceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStaffAttendanceList(items: List<StaffAttendanceEntity>)

    // Leave Requests
    @Query("SELECT * FROM leave_requests ORDER BY createdAtMs DESC")
    fun observeLeaves(): Flow<List<LeaveRequestEntity>>

    @Query("SELECT * FROM leave_requests ORDER BY createdAtMs DESC")
    suspend fun getAllLeaves(): List<LeaveRequestEntity>

    @Query("SELECT * FROM leave_requests WHERE id = :id LIMIT 1")
    suspend fun getLeaveById(id: String): LeaveRequestEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLeave(item: LeaveRequestEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLeaves(items: List<LeaveRequestEntity>)

    // Student Attendance
    @Query("SELECT * FROM student_attendance ORDER BY attendanceDate DESC, studentName ASC")
    fun observeStudentAttendance(): Flow<List<StudentAttendanceEntity>>

    @Query("SELECT * FROM student_attendance ORDER BY attendanceDate DESC")
    suspend fun getAllStudentAttendance(): List<StudentAttendanceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudentAttendance(item: StudentAttendanceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudentAttendanceList(items: List<StudentAttendanceEntity>)

    // Payments
    @Query("SELECT * FROM payments ORDER BY createdAtMs DESC")
    fun observePayments(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments ORDER BY createdAtMs DESC")
    suspend fun getAllPayments(): List<PaymentEntity>

    @Query("SELECT * FROM payments WHERE id = :id LIMIT 1")
    suspend fun getPaymentById(id: String): PaymentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayment(item: PaymentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayments(items: List<PaymentEntity>)

    // Expenses
    @Query("SELECT * FROM expenses ORDER BY createdAtMs DESC")
    fun observeExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY createdAtMs DESC")
    suspend fun getAllExpenses(): List<ExpenseEntity>

    @Query("SELECT * FROM expenses WHERE id = :id LIMIT 1")
    suspend fun getExpenseById(id: String): ExpenseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpense(item: ExpenseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpenses(items: List<ExpenseEntity>)

    // Payroll
    @Query("SELECT * FROM payroll_records ORDER BY monthKey DESC, employeeName ASC")
    fun observePayroll(): Flow<List<PayrollRecordEntity>>

    @Query("SELECT * FROM payroll_records ORDER BY monthKey DESC")
    suspend fun getAllPayroll(): List<PayrollRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayroll(item: PayrollRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayrollList(items: List<PayrollRecordEntity>)

    // Exams & Results
    @Query("SELECT * FROM exams ORDER BY examDate DESC, createdAtMs DESC")
    fun observeExams(): Flow<List<ExamEntity>>

    @Query("SELECT * FROM exams ORDER BY examDate DESC")
    suspend fun getAllExams(): List<ExamEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExam(item: ExamEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExams(items: List<ExamEntity>)

    @Query("SELECT * FROM exam_results ORDER BY updatedAtMs DESC")
    fun observeExamResults(): Flow<List<ExamResultEntity>>

    @Query("SELECT * FROM exam_results ORDER BY updatedAtMs DESC")
    suspend fun getAllExamResults(): List<ExamResultEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExamResult(item: ExamResultEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExamResults(items: List<ExamResultEntity>)

    // Certificates
    @Query("SELECT * FROM certificates ORDER BY createdAtMs DESC")
    fun observeCertificates(): Flow<List<CertificateEntity>>

    @Query("SELECT * FROM certificates ORDER BY createdAtMs DESC")
    suspend fun getAllCertificates(): List<CertificateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCertificate(item: CertificateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCertificates(items: List<CertificateEntity>)

    // Ausbildung
    @Query("SELECT * FROM ausbildung_candidates ORDER BY createdAtMs DESC")
    fun observeAusbildung(): Flow<List<AusbildungCandidateEntity>>

    @Query("SELECT * FROM ausbildung_candidates ORDER BY createdAtMs DESC")
    suspend fun getAllAusbildung(): List<AusbildungCandidateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAusbildung(item: AusbildungCandidateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAusbildungList(items: List<AusbildungCandidateEntity>)

    // Notifications
    @Query("SELECT * FROM notifications ORDER BY createdAtMs DESC")
    fun observeNotifications(): Flow<List<NotificationItemEntity>>

    @Query("SELECT * FROM notifications ORDER BY createdAtMs DESC")
    suspend fun getAllNotifications(): List<NotificationItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotification(item: NotificationItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotifications(items: List<NotificationItemEntity>)

    // Audit Logs
    @Query("SELECT * FROM audit_logs ORDER BY createdAtMs DESC LIMIT 500")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs ORDER BY createdAtMs DESC")
    suspend fun getAllAuditLogs(): List<AuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(item: AuditLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLogs(items: List<AuditLogEntity>)
}

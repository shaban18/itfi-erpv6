package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "sync_outbox")
data class SyncOutboxEntity(
    @PrimaryKey val localId: String,
    val module: String,
    val operation: String,
    val targetPath: String,
    val payloadJson: String,
    val syncStatus: String,
    val attemptCount: Int = 0,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val lastError: String? = null,
)

@Entity(tableName = "cached_erp_snapshots")
data class CachedSnapshotEntity(
    @PrimaryKey val cacheKey: String,
    val payloadJson: String,
    val syncedAtEpochMs: Long = System.currentTimeMillis(),
)

@Dao
interface ItfiErpDao {
    @Query("SELECT * FROM sync_outbox ORDER BY createdAtEpochMs DESC")
    fun observeOutbox(): Flow<List<SyncOutboxEntity>>

    @Query("SELECT COUNT(*) FROM sync_outbox WHERE syncStatus != 'SYNCED'")
    fun observePendingCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOutboxItem(item: SyncOutboxEntity)

    @Query("UPDATE sync_outbox SET syncStatus = :status, attemptCount = attemptCount + 1, lastError = :error WHERE localId = :localId")
    suspend fun updateOutboxStatus(localId: String, status: String, error: String?)

    @Query("SELECT * FROM cached_erp_snapshots WHERE cacheKey = :key LIMIT 1")
    fun observeSnapshot(key: String): Flow<CachedSnapshotEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putSnapshot(snapshot: CachedSnapshotEntity)

    @Query("DELETE FROM cached_erp_snapshots")
    suspend fun clearAllSnapshots()
}

@Database(
    entities = [
        SyncOutboxEntity::class,
        CachedSnapshotEntity::class,
        InstituteSettingsEntity::class,
        CourseEntity::class,
        StudentEntity::class,
        EnquiryEntity::class,
        BatchEntity::class,
        EmployeeEntity::class,
        StaffAttendanceEntity::class,
        LeaveRequestEntity::class,
        StudentAttendanceEntity::class,
        PaymentEntity::class,
        ExpenseEntity::class,
        PayrollRecordEntity::class,
        ExamEntity::class,
        ExamResultEntity::class,
        CertificateEntity::class,
        AusbildungCandidateEntity::class,
        NotificationItemEntity::class,
        AuditLogEntity::class,
        SyncOperationEntity::class,
        SyncMetadataEntity::class,
        ChartAccountEntity::class,
        FeePlanEntity::class,
        InvoiceEntity::class,
        InstallmentEntity::class,
        DiscountScholarshipEntity::class,
        PaymentAllocationEntity::class,
        RefundEntity::class,
        JournalEntryEntity::class,
        JournalLineEntity::class,
        AcademicSessionEntity::class,
        GermanProgressEntity::class,
        DocumentMetaEntity::class,
        InventoryAssetEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class ItfiLocalDatabase : RoomDatabase() {
    abstract fun erpDao(): ItfiErpDao
    abstract fun dataDao(): ItfiErpDataDao
    abstract fun enterpriseDao(): EnterpriseDao

    companion object {
        @Volatile
        private var INSTANCE: ItfiLocalDatabase? = null

        /**
         * Non-destructive migration from v1 (outbox/cache only) to v2 (full local ERP schema).
         * Preserves existing sync_outbox and cached_erp_snapshots records.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `institute_settings` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `instituteName` TEXT NOT NULL,
                        `tagline` TEXT NOT NULL,
                        `address` TEXT NOT NULL,
                        `phone` TEXT NOT NULL,
                        `email` TEXT NOT NULL,
                        `website` TEXT NOT NULL,
                        `currencyCode` TEXT NOT NULL,
                        `currencySymbol` TEXT NOT NULL,
                        `timezone` TEXT NOT NULL,
                        `dateFormat` TEXT NOT NULL,
                        `attendanceWarningThreshold` INTEGER NOT NULL,
                        `ausbildungProgramYear` INTEGER NOT NULL,
                        `workStartHHmm` TEXT NOT NULL,
                        `workEndHHmm` TEXT NOT NULL,
                        `lateGraceMinutes` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `courses` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `code` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `feeOneMonthPaisa` INTEGER NOT NULL,
                        `feeTwoMonthsPaisa` INTEGER NOT NULL,
                        `feeThreeMonthsPaisa` INTEGER NOT NULL,
                        `createdByUid` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `students` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `studentCode` TEXT NOT NULL,
                        `fullName` TEXT NOT NULL,
                        `fatherName` TEXT NOT NULL,
                        `phone` TEXT NOT NULL,
                        `whatsapp` TEXT NOT NULL,
                        `city` TEXT NOT NULL,
                        `courseName` TEXT NOT NULL,
                        `batchName` TEXT NOT NULL,
                        `feeAgreedPaisa` INTEGER NOT NULL,
                        `feePaidPaisa` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `createdByUid` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `enquiries` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `applicantName` TEXT NOT NULL,
                        `phone` TEXT NOT NULL,
                        `interestedCourse` TEXT NOT NULL,
                        `source` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `createdByUid` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `batches` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `code` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `courseId` TEXT NOT NULL,
                        `courseName` TEXT NOT NULL,
                        `trainerUid` TEXT NOT NULL,
                        `trainerName` TEXT NOT NULL,
                        `scheduleText` TEXT NOT NULL,
                        `classroom` TEXT NOT NULL,
                        `capacity` INTEGER NOT NULL,
                        `enrolledCount` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `createdByUid` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `employees` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `employeeCode` TEXT NOT NULL,
                        `fullName` TEXT NOT NULL,
                        `email` TEXT NOT NULL,
                        `phone` TEXT NOT NULL,
                        `role` TEXT NOT NULL,
                        `department` TEXT NOT NULL,
                        `designation` TEXT NOT NULL,
                        `qualification` TEXT NOT NULL,
                        `joiningDate` TEXT NOT NULL,
                        `linkedAuthUid` TEXT NOT NULL,
                        `assignedCourses` TEXT NOT NULL,
                        `assignedBatches` TEXT NOT NULL,
                        `monthlySalaryPaisa` INTEGER NOT NULL,
                        `employmentStatus` TEXT NOT NULL,
                        `createdByUid` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `staff_attendance` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `employeeId` TEXT NOT NULL,
                        `employeeName` TEXT NOT NULL,
                        `employeeCode` TEXT NOT NULL,
                        `department` TEXT NOT NULL,
                        `role` TEXT NOT NULL,
                        `authUid` TEXT NOT NULL,
                        `attendanceDate` TEXT NOT NULL,
                        `monthKey` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `checkInTime` TEXT NOT NULL,
                        `checkOutTime` TEXT NOT NULL,
                        `lateMinutes` INTEGER NOT NULL,
                        `earlyDepartureMinutes` INTEGER NOT NULL,
                        `workingMinutes` INTEGER NOT NULL,
                        `markedByUid` TEXT NOT NULL,
                        `remarks` TEXT NOT NULL,
                        `correctionReason` TEXT NOT NULL,
                        `correctionCount` INTEGER NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `leave_requests` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `employeeId` TEXT NOT NULL,
                        `employeeName` TEXT NOT NULL,
                        `authUid` TEXT NOT NULL,
                        `department` TEXT NOT NULL,
                        `leaveType` TEXT NOT NULL,
                        `startDate` TEXT NOT NULL,
                        `endDate` TEXT NOT NULL,
                        `reason` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `reviewedByUid` TEXT NOT NULL,
                        `reviewRemarks` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `student_attendance` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `studentId` TEXT NOT NULL,
                        `studentName` TEXT NOT NULL,
                        `batchId` TEXT NOT NULL,
                        `attendanceDate` TEXT NOT NULL,
                        `sessionKey` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `markedByUid` TEXT NOT NULL,
                        `remarks` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `payments` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `receiptNumber` TEXT NOT NULL,
                        `enrollmentId` TEXT NOT NULL,
                        `studentId` TEXT NOT NULL,
                        `studentName` TEXT NOT NULL,
                        `amountPaisa` INTEGER NOT NULL,
                        `method` TEXT NOT NULL,
                        `reference` TEXT NOT NULL,
                        `verificationStatus` TEXT NOT NULL,
                        `recordedByUid` TEXT NOT NULL,
                        `verifiedByUid` TEXT NOT NULL,
                        `reversalReason` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `expenses` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `voucherNumber` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `amountPaisa` INTEGER NOT NULL,
                        `method` TEXT NOT NULL,
                        `recipient` TEXT NOT NULL,
                        `recordedByUid` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `reversalReason` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `payroll_records` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `employeeId` TEXT NOT NULL,
                        `employeeName` TEXT NOT NULL,
                        `monthKey` TEXT NOT NULL,
                        `basicSalaryPaisa` INTEGER NOT NULL,
                        `allowancePaisa` INTEGER NOT NULL,
                        `deductionPaisa` INTEGER NOT NULL,
                        `netSalaryPaisa` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `paymentDate` TEXT NOT NULL,
                        `recordedByUid` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `exams` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `title` TEXT NOT NULL,
                        `courseName` TEXT NOT NULL,
                        `batchName` TEXT NOT NULL,
                        `examDate` TEXT NOT NULL,
                        `totalMarks` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `createdByUid` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `exam_results` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `examId` TEXT NOT NULL,
                        `examTitle` TEXT NOT NULL,
                        `studentId` TEXT NOT NULL,
                        `studentName` TEXT NOT NULL,
                        `obtainedMarks` INTEGER NOT NULL,
                        `totalMarks` INTEGER NOT NULL,
                        `percentage` INTEGER NOT NULL,
                        `grade` TEXT NOT NULL,
                        `remarks` TEXT NOT NULL,
                        `recordedByUid` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `certificates` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `certificateNumber` TEXT NOT NULL,
                        `studentName` TEXT NOT NULL,
                        `courseName` TEXT NOT NULL,
                        `grade` TEXT NOT NULL,
                        `issuedDate` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `issuedByUid` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ausbildung_candidates` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `candidateName` TEXT NOT NULL,
                        `phone` TEXT NOT NULL,
                        `targetTrade` TEXT NOT NULL,
                        `germanLevel` TEXT NOT NULL,
                        `stage` TEXT NOT NULL,
                        `createdByUid` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `notifications` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `title` TEXT NOT NULL,
                        `message` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `createdByUid` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `audit_logs` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `actorUid` TEXT NOT NULL,
                        `actorEmail` TEXT NOT NULL,
                        `action` TEXT NOT NULL,
                        `module` TEXT NOT NULL,
                        `recordId` TEXT NOT NULL,
                        `reason` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        /**
         * Non-destructive migration from v2 to v3 adding enterprise sync queue, double-entry
         * accounting ledger (integer paisa), billing, academic sessions, German language
         * tracking, documents metadata, and inventory/assets. Preserves all v1 & v2 records.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sync_operations` (
                        `operationId` TEXT NOT NULL PRIMARY KEY,
                        `entityType` TEXT NOT NULL,
                        `entityId` TEXT NOT NULL,
                        `operation` TEXT NOT NULL,
                        `targetCollection` TEXT NOT NULL,
                        `payloadJson` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `retryCount` INTEGER NOT NULL,
                        `baseServerVersion` INTEGER NOT NULL,
                        `lastError` TEXT,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sync_metadata` (
                        `entityKey` TEXT NOT NULL PRIMARY KEY,
                        `entityType` TEXT NOT NULL,
                        `entityId` TEXT NOT NULL,
                        `syncStatus` TEXT NOT NULL,
                        `serverVersion` INTEGER NOT NULL,
                        `lastSyncedAtMs` INTEGER NOT NULL,
                        `pendingOpId` TEXT,
                        `conflictSummary` TEXT
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `chart_of_accounts` (
                        `code` TEXT NOT NULL PRIMARY KEY,
                        `name` TEXT NOT NULL,
                        `accountType` TEXT NOT NULL,
                        `normalBalance` TEXT NOT NULL,
                        `isSystemAccount` INTEGER NOT NULL,
                        `isActive` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `fee_plans` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `code` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `courseName` TEXT NOT NULL,
                        `durationMonths` INTEGER NOT NULL,
                        `totalFeePaisa` INTEGER NOT NULL,
                        `installmentCount` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `invoices` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `invoiceNumber` TEXT NOT NULL,
                        `studentId` TEXT NOT NULL,
                        `studentName` TEXT NOT NULL,
                        `courseName` TEXT NOT NULL,
                        `feePlanId` TEXT NOT NULL,
                        `subtotalPaisa` INTEGER NOT NULL,
                        `discountPaisa` INTEGER NOT NULL,
                        `totalPaisa` INTEGER NOT NULL,
                        `paidPaisa` INTEGER NOT NULL,
                        `dueDate` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `createdByUid` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `installments` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `invoiceId` TEXT NOT NULL,
                        `installmentNumber` INTEGER NOT NULL,
                        `dueDate` TEXT NOT NULL,
                        `amountPaisa` INTEGER NOT NULL,
                        `paidPaisa` INTEGER NOT NULL,
                        `status` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `discounts_scholarships` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `studentId` TEXT NOT NULL,
                        `studentName` TEXT NOT NULL,
                        `invoiceId` TEXT NOT NULL,
                        `kind` TEXT NOT NULL,
                        `reason` TEXT NOT NULL,
                        `amountPaisa` INTEGER NOT NULL,
                        `approvedByUid` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `payment_allocations` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `paymentId` TEXT NOT NULL,
                        `invoiceId` TEXT NOT NULL,
                        `installmentId` TEXT NOT NULL,
                        `allocatedPaisa` INTEGER NOT NULL,
                        `createdAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `refunds` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `paymentId` TEXT NOT NULL,
                        `studentId` TEXT NOT NULL,
                        `studentName` TEXT NOT NULL,
                        `amountPaisa` INTEGER NOT NULL,
                        `reason` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `createdByUid` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `journal_entries` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `entryNumber` TEXT NOT NULL,
                        `entryDate` TEXT NOT NULL,
                        `referenceType` TEXT NOT NULL,
                        `referenceId` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `totalDebitPaisa` INTEGER NOT NULL,
                        `totalCreditPaisa` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `createdByUid` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `journal_lines` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `journalEntryId` TEXT NOT NULL,
                        `accountCode` TEXT NOT NULL,
                        `accountName` TEXT NOT NULL,
                        `debitPaisa` INTEGER NOT NULL,
                        `creditPaisa` INTEGER NOT NULL,
                        `memo` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `academic_sessions` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `code` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `startDate` TEXT NOT NULL,
                        `endDate` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `isCurrent` INTEGER NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `german_progress` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `studentId` TEXT NOT NULL,
                        `studentName` TEXT NOT NULL,
                        `cefrLevel` TEXT NOT NULL,
                        `examTrack` TEXT NOT NULL,
                        `listeningScore` INTEGER NOT NULL,
                        `readingScore` INTEGER NOT NULL,
                        `writingScore` INTEGER NOT NULL,
                        `speakingScore` INTEGER NOT NULL,
                        `mockExamDate` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `remarks` TEXT NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `documents_meta` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `title` TEXT NOT NULL,
                        `ownerType` TEXT NOT NULL,
                        `ownerId` TEXT NOT NULL,
                        `ownerName` TEXT NOT NULL,
                        `fileName` TEXT NOT NULL,
                        `mimeType` TEXT NOT NULL,
                        `sizeBytes` INTEGER NOT NULL,
                        `localUri` TEXT NOT NULL,
                        `storagePath` TEXT NOT NULL,
                        `syncStatus` TEXT NOT NULL,
                        `uploadedByUid` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `inventory_assets` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `assetTag` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `quantity` INTEGER NOT NULL,
                        `condition` TEXT NOT NULL,
                        `location` TEXT NOT NULL,
                        `assignedTo` TEXT NOT NULL,
                        `purchaseCostPaisa` INTEGER NOT NULL,
                        `purchaseDate` TEXT NOT NULL,
                        `remarks` TEXT NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): ItfiLocalDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ItfiLocalDatabase::class.java,
                    "itfi_erp_local.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}

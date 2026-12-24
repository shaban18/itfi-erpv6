package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

// --- Sync Engine Tables ---

@Entity(tableName = "sync_operations")
data class SyncOperationEntity(
    @PrimaryKey val operationId: String,
    val entityType: String,
    val entityId: String,
    val operation: String,
    val targetCollection: String,
    val payloadJson: String,
    val status: String, // PENDING_SYNC, IN_FLIGHT, SYNCED, CONFLICT, FAILED
    val retryCount: Int = 0,
    val baseServerVersion: Long = 0L,
    val lastError: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "sync_metadata")
data class SyncMetadataEntity(
    @PrimaryKey val entityKey: String, // "$entityType:$entityId"
    val entityType: String,
    val entityId: String,
    val syncStatus: String,
    val serverVersion: Long = 0L,
    val lastSyncedAtMs: Long = 0L,
    val pendingOpId: String? = null,
    val conflictSummary: String? = null,
)

// --- Double-Entry Financial Engine Tables (Strictly Integer Paisa) ---

@Entity(tableName = "chart_of_accounts")
data class ChartAccountEntity(
    @PrimaryKey val code: String,
    val name: String,
    val accountType: String, // ASSET, LIABILITY, EQUITY, INCOME, EXPENSE
    val normalBalance: String, // DEBIT, CREDIT
    val isSystemAccount: Boolean = true,
    val isActive: Boolean = true,
)

@Entity(tableName = "fee_plans")
data class FeePlanEntity(
    @PrimaryKey val id: String,
    val code: String,
    val name: String,
    val courseName: String,
    val durationMonths: Int,
    val totalFeePaisa: Long,
    val installmentCount: Int,
    val status: String,
    val createdAtMs: Long,
)

@Entity(tableName = "invoices")
data class InvoiceEntity(
    @PrimaryKey val id: String,
    val invoiceNumber: String,
    val studentId: String,
    val studentName: String,
    val courseName: String,
    val feePlanId: String,
    val subtotalPaisa: Long,
    val discountPaisa: Long,
    val totalPaisa: Long,
    val paidPaisa: Long,
    val dueDate: String,
    val status: String, // UNPAID, PARTIAL, PAID, VOID
    val createdByUid: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Entity(tableName = "installments")
data class InstallmentEntity(
    @PrimaryKey val id: String,
    val invoiceId: String,
    val installmentNumber: Int,
    val dueDate: String,
    val amountPaisa: Long,
    val paidPaisa: Long,
    val status: String, // DUE, PARTIAL, PAID, OVERDUE
)

@Entity(tableName = "discounts_scholarships")
data class DiscountScholarshipEntity(
    @PrimaryKey val id: String,
    val studentId: String,
    val studentName: String,
    val invoiceId: String,
    val kind: String, // DISCOUNT, SCHOLARSHIP
    val reason: String,
    val amountPaisa: Long,
    val approvedByUid: String,
    val status: String, // APPLIED, REVERSED
    val createdAtMs: Long,
)

@Entity(tableName = "payment_allocations")
data class PaymentAllocationEntity(
    @PrimaryKey val id: String,
    val paymentId: String,
    val invoiceId: String,
    val installmentId: String,
    val allocatedPaisa: Long,
    val createdAtMs: Long,
)

@Entity(tableName = "refunds")
data class RefundEntity(
    @PrimaryKey val id: String,
    val paymentId: String,
    val studentId: String,
    val studentName: String,
    val amountPaisa: Long,
    val reason: String,
    val status: String, // POSTED
    val createdByUid: String,
    val createdAtMs: Long,
)

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey val id: String,
    val entryNumber: String,
    val entryDate: String,
    val referenceType: String, // PAYMENT, EXPENSE, PAYROLL, REVERSAL, INVOICE, DISCOUNT, MANUAL
    val referenceId: String,
    val description: String,
    val totalDebitPaisa: Long,
    val totalCreditPaisa: Long,
    val status: String, // POSTED (immutable)
    val createdByUid: String,
    val createdAtMs: Long,
)

@Entity(tableName = "journal_lines")
data class JournalLineEntity(
    @PrimaryKey val id: String,
    val journalEntryId: String,
    val accountCode: String,
    val accountName: String,
    val debitPaisa: Long,
    val creditPaisa: Long,
    val memo: String,
)

// --- New ERP Module Tables (Phase 5) ---

@Entity(tableName = "academic_sessions")
data class AcademicSessionEntity(
    @PrimaryKey val id: String,
    val code: String,
    val name: String,
    val startDate: String,
    val endDate: String,
    val status: String, // UPCOMING, ACTIVE, CLOSED
    val isCurrent: Boolean,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Entity(tableName = "german_progress")
data class GermanProgressEntity(
    @PrimaryKey val id: String,
    val studentId: String,
    val studentName: String,
    val cefrLevel: String, // A1, A2, B1, B2
    val examTrack: String, // GOETHE, TELC, OSD
    val listeningScore: Int,
    val readingScore: Int,
    val writingScore: Int,
    val speakingScore: Int,
    val mockExamDate: String,
    val status: String, // IN_PROGRESS, READY_FOR_EXAM, PASSED, NEEDS_RETRY
    val remarks: String,
    val updatedAtMs: Long,
)

@Entity(tableName = "documents_meta")
data class DocumentMetaEntity(
    @PrimaryKey val id: String,
    val title: String,
    val ownerType: String, // STUDENT, STAFF, FINANCE, AUSBILDUNG, INSTITUTE
    val ownerId: String,
    val ownerName: String,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val localUri: String,
    val storagePath: String,
    val syncStatus: String, // LOCAL_ONLY, PENDING_UPLOAD, UPLOADED, FAILED
    val uploadedByUid: String,
    val createdAtMs: Long,
)

@Entity(tableName = "inventory_assets")
data class InventoryAssetEntity(
    @PrimaryKey val id: String,
    val assetTag: String,
    val name: String,
    val category: String, // COMPUTER, FURNITURE, NETWORK, AUDIO_VISUAL, BOOKS, OTHER
    val quantity: Int,
    val condition: String, // GOOD, NEEDS_REPAIR, RETIRED
    val location: String,
    val assignedTo: String,
    val purchaseCostPaisa: Long,
    val purchaseDate: String,
    val remarks: String,
    val updatedAtMs: Long,
)

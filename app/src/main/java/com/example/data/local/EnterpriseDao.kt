package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EnterpriseDao {
    // --- Sync Engine ---
    @Query("SELECT * FROM sync_operations ORDER BY createdAtMs DESC LIMIT 200")
    fun observeSyncOperations(): Flow<List<SyncOperationEntity>>

    @Query("SELECT * FROM sync_operations WHERE status IN ('PENDING_SYNC', 'FAILED') ORDER BY createdAtMs ASC LIMIT 50")
    suspend fun getRetryableSyncOperations(): List<SyncOperationEntity>

    @Query("SELECT COUNT(*) FROM sync_operations WHERE status IN ('PENDING_SYNC', 'IN_FLIGHT')")
    fun observePendingSyncCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM sync_operations WHERE status = 'FAILED'")
    fun observeFailedSyncCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM sync_operations WHERE status = 'CONFLICT'")
    fun observeConflictSyncCount(): Flow<Int>

    @Query("SELECT MAX(updatedAtMs) FROM sync_operations WHERE status = 'SYNCED'")
    fun observeLastSyncedAtMs(): Flow<Long?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyncOperation(op: SyncOperationEntity)

    @Query("UPDATE sync_operations SET status = :status, retryCount = :retryCount, lastError = :lastError, updatedAtMs = :updatedAtMs WHERE operationId = :opId")
    suspend fun updateSyncOpState(opId: String, status: String, retryCount: Int, lastError: String?, updatedAtMs: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyncMetadata(meta: SyncMetadataEntity)

    @Query("SELECT * FROM sync_metadata WHERE entityKey = :key LIMIT 1")
    suspend fun getSyncMetadata(key: String): SyncMetadataEntity?

    // --- Chart of Accounts ---
    @Query("SELECT * FROM chart_of_accounts ORDER BY code ASC")
    fun observeChartOfAccounts(): Flow<List<ChartAccountEntity>>

    @Query("SELECT * FROM chart_of_accounts ORDER BY code ASC")
    suspend fun getAllChartOfAccounts(): List<ChartAccountEntity>

    @Query("SELECT COUNT(*) FROM chart_of_accounts")
    suspend fun countChartOfAccounts(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChartAccounts(items: List<ChartAccountEntity>)

    // --- Fee Plans ---
    @Query("SELECT * FROM fee_plans ORDER BY name ASC")
    fun observeFeePlans(): Flow<List<FeePlanEntity>>

    @Query("SELECT * FROM fee_plans ORDER BY name ASC")
    suspend fun getAllFeePlans(): List<FeePlanEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFeePlan(item: FeePlanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFeePlans(items: List<FeePlanEntity>)

    // --- Invoices & Installments ---
    @Query("SELECT * FROM invoices ORDER BY createdAtMs DESC")
    fun observeInvoices(): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoices ORDER BY createdAtMs DESC")
    suspend fun getAllInvoices(): List<InvoiceEntity>

    @Query("SELECT * FROM invoices WHERE id = :id LIMIT 1")
    suspend fun getInvoiceById(id: String): InvoiceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInvoice(item: InvoiceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInvoices(items: List<InvoiceEntity>)

    @Query("SELECT * FROM installments ORDER BY dueDate ASC, installmentNumber ASC")
    fun observeInstallments(): Flow<List<InstallmentEntity>>

    @Query("SELECT * FROM installments WHERE invoiceId = :invoiceId ORDER BY installmentNumber ASC")
    suspend fun getInstallmentsForInvoice(invoiceId: String): List<InstallmentEntity>

    @Query("SELECT * FROM installments ORDER BY dueDate ASC")
    suspend fun getAllInstallments(): List<InstallmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInstallment(item: InstallmentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInstallments(items: List<InstallmentEntity>)

    // --- Discounts / Scholarships / Allocations / Refunds ---
    @Query("SELECT * FROM discounts_scholarships ORDER BY createdAtMs DESC")
    fun observeDiscounts(): Flow<List<DiscountScholarshipEntity>>

    @Query("SELECT * FROM discounts_scholarships ORDER BY createdAtMs DESC")
    suspend fun getAllDiscounts(): List<DiscountScholarshipEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDiscount(item: DiscountScholarshipEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDiscounts(items: List<DiscountScholarshipEntity>)

    @Query("SELECT * FROM payment_allocations ORDER BY createdAtMs DESC")
    suspend fun getAllPaymentAllocations(): List<PaymentAllocationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPaymentAllocation(item: PaymentAllocationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPaymentAllocations(items: List<PaymentAllocationEntity>)

    @Query("SELECT * FROM refunds ORDER BY createdAtMs DESC")
    fun observeRefunds(): Flow<List<RefundEntity>>

    @Query("SELECT * FROM refunds ORDER BY createdAtMs DESC")
    suspend fun getAllRefunds(): List<RefundEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRefund(item: RefundEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRefunds(items: List<RefundEntity>)

    // --- Journal Entries & Lines (Immutable Posted Ledger) ---
    @Query("SELECT * FROM journal_entries ORDER BY entryDate DESC, createdAtMs DESC")
    fun observeJournalEntries(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries ORDER BY entryDate DESC, createdAtMs DESC")
    suspend fun getAllJournalEntries(): List<JournalEntryEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertJournalEntry(item: JournalEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun restoreJournalEntries(items: List<JournalEntryEntity>)

    @Query("SELECT * FROM journal_lines ORDER BY journalEntryId ASC")
    fun observeJournalLines(): Flow<List<JournalLineEntity>>

    @Query("SELECT * FROM journal_lines ORDER BY journalEntryId ASC")
    suspend fun getAllJournalLines(): List<JournalLineEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertJournalLines(items: List<JournalLineEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun restoreJournalLines(items: List<JournalLineEntity>)

    // --- Academic Sessions ---
    @Query("SELECT * FROM academic_sessions ORDER BY startDate DESC")
    fun observeAcademicSessions(): Flow<List<AcademicSessionEntity>>

    @Query("SELECT * FROM academic_sessions ORDER BY startDate DESC")
    suspend fun getAllAcademicSessions(): List<AcademicSessionEntity>

    @Query("UPDATE academic_sessions SET isCurrent = 0")
    suspend fun clearCurrentSessionFlag()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAcademicSession(item: AcademicSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAcademicSessions(items: List<AcademicSessionEntity>)

    // --- German Language Progress ---
    @Query("SELECT * FROM german_progress ORDER BY updatedAtMs DESC")
    fun observeGermanProgress(): Flow<List<GermanProgressEntity>>

    @Query("SELECT * FROM german_progress ORDER BY updatedAtMs DESC")
    suspend fun getAllGermanProgress(): List<GermanProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGermanProgress(item: GermanProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGermanProgressList(items: List<GermanProgressEntity>)

    // --- Documents Metadata ---
    @Query("SELECT * FROM documents_meta ORDER BY createdAtMs DESC")
    fun observeDocuments(): Flow<List<DocumentMetaEntity>>

    @Query("SELECT * FROM documents_meta ORDER BY createdAtMs DESC")
    suspend fun getAllDocuments(): List<DocumentMetaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDocument(item: DocumentMetaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDocuments(items: List<DocumentMetaEntity>)

    // --- Inventory & Assets ---
    @Query("SELECT * FROM inventory_assets ORDER BY assetTag ASC")
    fun observeAssets(): Flow<List<InventoryAssetEntity>>

    @Query("SELECT * FROM inventory_assets ORDER BY assetTag ASC")
    suspend fun getAllAssets(): List<InventoryAssetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAsset(item: InventoryAssetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAssets(items: List<InventoryAssetEntity>)
}

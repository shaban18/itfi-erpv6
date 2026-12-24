package com.example.domain

/**
 * Computed double-entry trial balance row (strictly integer paisa).
 */
data class TrialBalanceRow(
    val accountCode: String,
    val accountName: String,
    val accountType: String,
    val debitTotalPaisa: Long,
    val creditTotalPaisa: Long,
) {
    val netDebitPaisa: Long get() = (debitTotalPaisa - creditTotalPaisa).coerceAtLeast(0L)
    val netCreditPaisa: Long get() = (creditTotalPaisa - debitTotalPaisa).coerceAtLeast(0L)
}

data class FinancialStatementsSnapshot(
    val trialBalance: List<TrialBalanceRow> = emptyList(),
    val totalDebitsPaisa: Long = 0L,
    val totalCreditsPaisa: Long = 0L,
    val totalIncomePaisa: Long = 0L,
    val totalExpensesPaisa: Long = 0L,
    val totalAssetsPaisa: Long = 0L,
    val totalLiabilitiesPaisa: Long = 0L,
    val totalEquityPaisa: Long = 0L,
    val totalDiscountsPaisa: Long = 0L,
    val totalRefundsPaisa: Long = 0L,
    val totalInvoicedPaisa: Long = 0L,
    val totalOutstandingInvoicesPaisa: Long = 0L,
) {
    val isBalanced: Boolean get() = totalDebitsPaisa == totalCreditsPaisa
    val netProfitOrSurplusPaisa: Long get() = totalIncomePaisa - totalExpensesPaisa
}

data class SyncHealthSnapshot(
    val pendingCount: Int = 0,
    val failedCount: Int = 0,
    val conflictCount: Int = 0,
    val lastSyncedAtMs: Long? = null,
    val isSyncing: Boolean = false,
) {
    val summaryLabel: String
        get() = when {
            conflictCount > 0 -> "$conflictCount conflicts need review"
            failedCount > 0 -> "$failedCount failed (retry queued)"
            pendingCount > 0 -> "$pendingCount pending sync"
            lastSyncedAtMs != null -> "Synced"
            else -> "Local ready"
        }
}

data class BackupPreviewSummary(
    val schemaVersion: Int,
    val exportedAt: String,
    val checksumValid: Boolean?,
    val totalRecords: Int,
    val tableCounts: Map<String, Int>,
    val integrityWarnings: List<String>,
)

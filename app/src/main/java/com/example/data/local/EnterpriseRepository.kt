package com.example.data.local

import androidx.room.withTransaction
import com.example.core.ErpDates
import com.example.domain.FinancialStatementsSnapshot
import com.example.domain.SyncHealthSnapshot
import com.example.domain.TrialBalanceRow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import org.json.JSONObject
import java.util.UUID

/**
 * Enterprise repository for the double-entry financial engine (strictly integer paisa),
 * fee plans/invoices/installments, academic sessions, German CEFR progress, document vault,
 * inventory/assets, and idempotent offline-first sync queue enqueueing.
 */
class EnterpriseRepository(private val db: ItfiLocalDatabase) {

    private val dao = db.enterpriseDao()

    companion object {
        val DEFAULT_CHART_OF_ACCOUNTS: List<ChartAccountEntity> = listOf(
            ChartAccountEntity("1010", "Cash in Hand", "ASSET", "DEBIT"),
            ChartAccountEntity("1020", "Bank & Digital Wallet", "ASSET", "DEBIT"),
            ChartAccountEntity("1100", "Student Fee Receivable", "ASSET", "DEBIT"),
            ChartAccountEntity("1500", "Institute Equipment & Assets", "ASSET", "DEBIT"),
            ChartAccountEntity("2010", "Salaries Payable", "LIABILITY", "CREDIT"),
            ChartAccountEntity("2020", "Advance Fees Liability", "LIABILITY", "CREDIT"),
            ChartAccountEntity("3010", "Institute Capital / Equity", "EQUITY", "CREDIT"),
            ChartAccountEntity("4010", "Tuition Fee Income", "INCOME", "CREDIT"),
            ChartAccountEntity("4020", "Admission & Registration Income", "INCOME", "CREDIT"),
            ChartAccountEntity("4090", "Fee Discounts & Scholarships", "EXPENSE", "DEBIT"),
            ChartAccountEntity("5010", "Operating Expenses", "EXPENSE", "DEBIT"),
            ChartAccountEntity("5020", "Staff Payroll Expense", "EXPENSE", "DEBIT"),
            ChartAccountEntity("5030", "Refunds & Reversals", "EXPENSE", "DEBIT"),
        )
    }

    suspend fun ensureDefaultsSeeded(): Result<Unit> = runCatching {
        if (dao.countChartOfAccounts() == 0) {
            dao.upsertChartAccounts(DEFAULT_CHART_OF_ACCOUNTS)
        }
    }

    // --- Observable Streams ---
    fun observeChartOfAccounts(): Flow<List<ChartAccountEntity>> = dao.observeChartOfAccounts()
    fun observeFeePlans(): Flow<List<FeePlanEntity>> = dao.observeFeePlans()
    fun observeInvoices(): Flow<List<InvoiceEntity>> = dao.observeInvoices()
    fun observeInstallments(): Flow<List<InstallmentEntity>> = dao.observeInstallments()
    fun observeDiscounts(): Flow<List<DiscountScholarshipEntity>> = dao.observeDiscounts()
    fun observeRefunds(): Flow<List<RefundEntity>> = dao.observeRefunds()
    fun observeJournalEntries(): Flow<List<JournalEntryEntity>> = dao.observeJournalEntries()
    fun observeJournalLines(): Flow<List<JournalLineEntity>> = dao.observeJournalLines()
    fun observeAcademicSessions(): Flow<List<AcademicSessionEntity>> = dao.observeAcademicSessions()
    fun observeGermanProgress(): Flow<List<GermanProgressEntity>> = dao.observeGermanProgress()
    fun observeDocuments(): Flow<List<DocumentMetaEntity>> = dao.observeDocuments()
    fun observeAssets(): Flow<List<InventoryAssetEntity>> = dao.observeAssets()
    fun observeSyncOperations(): Flow<List<SyncOperationEntity>> = dao.observeSyncOperations()

    fun observeSyncHealth(): Flow<SyncHealthSnapshot> = combine(
        dao.observePendingSyncCount(),
        dao.observeFailedSyncCount(),
        dao.observeConflictSyncCount(),
        dao.observeLastSyncedAtMs(),
    ) { pending, failed, conflicts, lastSynced ->
        SyncHealthSnapshot(
            pendingCount = pending,
            failedCount = failed,
            conflictCount = conflicts,
            lastSyncedAtMs = lastSynced,
        )
    }

    fun observeFinancialStatements(): Flow<FinancialStatementsSnapshot> = combine(
        dao.observeChartOfAccounts(),
        dao.observeJournalLines(),
        dao.observeInvoices(),
        dao.observeDiscounts(),
        dao.observeRefunds(),
    ) { accounts, lines, invoices, discounts, refunds ->
        val accountMap = accounts.associateBy { it.code }
        val grouped = lines.groupBy { it.accountCode }
        val rows = (accounts.map { it.code } + grouped.keys).distinct().sorted().map { code ->
            val acct = accountMap[code]
            val acctLines = grouped[code].orEmpty()
            val dr = acctLines.sumOf { it.debitPaisa }
            val cr = acctLines.sumOf { it.creditPaisa }
            TrialBalanceRow(
                accountCode = code,
                accountName = acct?.name ?: acctLines.firstOrNull()?.accountName ?: "Account $code",
                accountType = acct?.accountType ?: "ASSET",
                debitTotalPaisa = dr,
                creditTotalPaisa = cr,
            )
        }.filter { it.debitTotalPaisa > 0L || it.creditTotalPaisa > 0L }

        val totalDebits = rows.sumOf { it.debitTotalPaisa }
        val totalCredits = rows.sumOf { it.creditTotalPaisa }
        val totalIncome = rows.filter { it.accountType == "INCOME" }.sumOf { it.creditTotalPaisa - it.debitTotalPaisa }
        val totalExpenses = rows.filter { it.accountType == "EXPENSE" }.sumOf { it.debitTotalPaisa - it.creditTotalPaisa }
        val totalAssets = rows.filter { it.accountType == "ASSET" }.sumOf { it.debitTotalPaisa - it.creditTotalPaisa }
        val totalLiabilities = rows.filter { it.accountType == "LIABILITY" }.sumOf { it.creditTotalPaisa - it.debitTotalPaisa }
        val totalEquity = rows.filter { it.accountType == "EQUITY" }.sumOf { it.creditTotalPaisa - it.debitTotalPaisa }

        FinancialStatementsSnapshot(
            trialBalance = rows,
            totalDebitsPaisa = totalDebits,
            totalCreditsPaisa = totalCredits,
            totalIncomePaisa = totalIncome,
            totalExpensesPaisa = totalExpenses,
            totalAssetsPaisa = totalAssets,
            totalLiabilitiesPaisa = totalLiabilities,
            totalEquityPaisa = totalEquity,
            totalDiscountsPaisa = discounts.filter { it.status == "APPLIED" }.sumOf { it.amountPaisa },
            totalRefundsPaisa = refunds.sumOf { it.amountPaisa },
            totalInvoicedPaisa = invoices.filter { it.status != "VOID" }.sumOf { it.totalPaisa },
            totalOutstandingInvoicesPaisa = invoices.filter { it.status != "VOID" }
                .sumOf { (it.totalPaisa - it.paidPaisa).coerceAtLeast(0L) },
        )
    }

    // --- Double-Entry Journal Helper (Atomic, Immutable, Integer Paisa) ---
    suspend fun postBalancedJournal(
        entryDate: String,
        referenceType: String,
        referenceId: String,
        description: String,
        lines: List<JournalLineSpec>,
        actorUid: String,
    ): Result<String> = runCatching {
        require(lines.size >= 2) { "A double-entry journal requires at least 2 lines." }
        var totalDr = 0L
        var totalCr = 0L
        lines.forEach {
            require(it.debitPaisa >= 0L && it.creditPaisa >= 0L) { "Journal amounts cannot be negative." }
            require((it.debitPaisa > 0L) xor (it.creditPaisa > 0L)) {
                "Each journal line must contain either a positive debit or a positive credit."
            }
            totalDr += it.debitPaisa
            totalCr += it.creditPaisa
        }
        require(totalDr == totalCr && totalDr > 0L) {
            "Unbalanced journal entry: debits ($totalDr) != credits ($totalCr)."
        }

        val entryId = "je_${UUID.randomUUID().toString().take(12)}"
        val entryNumber = "JE-${entryDate.replace("-", "")}-${entryId.takeLast(6).uppercase()}"
        val now = System.currentTimeMillis()
        db.withTransaction {
            dao.insertJournalEntry(
                JournalEntryEntity(
                    id = entryId,
                    entryNumber = entryNumber,
                    entryDate = entryDate,
                    referenceType = referenceType,
                    referenceId = referenceId,
                    description = description.take(240),
                    totalDebitPaisa = totalDr,
                    totalCreditPaisa = totalCr,
                    status = "POSTED",
                    createdByUid = actorUid,
                    createdAtMs = now,
                ),
            )
            dao.insertJournalLines(
                lines.mapIndexed { idx, spec ->
                    JournalLineEntity(
                        id = "${entryId}_l${idx + 1}",
                        journalEntryId = entryId,
                        accountCode = spec.accountCode,
                        accountName = spec.accountName,
                        debitPaisa = spec.debitPaisa,
                        creditPaisa = spec.creditPaisa,
                        memo = spec.memo.take(200),
                    )
                },
            )
            enqueueSyncOp(
                entityType = "journal_entries",
                entityId = entryId,
                operation = "CREATE",
                targetCollection = "journal_entries",
                payload = JSONObject()
                    .put("entryNumber", entryNumber)
                    .put("entryDate", entryDate)
                    .put("referenceType", referenceType)
                    .put("referenceId", referenceId)
                    .put("description", description)
                    .put("totalDebitPaisa", totalDr)
                    .put("totalCreditPaisa", totalCr)
                    .put("status", "POSTED")
                    .put("createdByUid", actorUid),
            )
        }
        entryNumber
    }

    // --- Fee Plans & Invoices (with exact paisa installment splitting) ---
    suspend fun saveFeePlan(
        code: String,
        name: String,
        courseName: String,
        durationMonths: Int,
        totalFeePaisa: Long,
        installmentCount: Int,
    ): Result<String> = runCatching {
        require(code.isNotBlank() && name.isNotBlank()) { "Code and plan name are required." }
        require(totalFeePaisa > 0L) { "Fee plan amount must be positive." }
        val cleanInst = installmentCount.coerceIn(1, 12)
        val id = "fp_${UUID.randomUUID().toString().take(10)}"
        val now = System.currentTimeMillis()
        val plan = FeePlanEntity(
            id = id,
            code = code.trim().uppercase(),
            name = name.trim(),
            courseName = courseName.trim(),
            durationMonths = durationMonths.coerceIn(1, 36),
            totalFeePaisa = totalFeePaisa,
            installmentCount = cleanInst,
            status = "ACTIVE",
            createdAtMs = now,
        )
        db.withTransaction {
            dao.upsertFeePlan(plan)
            enqueueSyncOp("fee_plans", id, "CREATE", "fee_plans", JSONObject()
                .put("code", plan.code).put("name", plan.name).put("courseName", plan.courseName)
                .put("durationMonths", plan.durationMonths).put("totalFeePaisa", plan.totalFeePaisa)
                .put("installmentCount", plan.installmentCount).put("status", plan.status))
        }
        plan.code
    }

    suspend fun createInvoiceWithInstallments(
        studentId: String,
        studentName: String,
        courseName: String,
        subtotalPaisa: Long,
        discountPaisa: Long,
        installmentCount: Int,
        dueDateIso: String,
        actorUid: String,
    ): Result<String> = runCatching {
        require(studentName.isNotBlank()) { "Student name is required." }
        require(subtotalPaisa > 0L) { "Invoice subtotal must be positive." }
        require(discountPaisa in 0L until subtotalPaisa) { "Discount must be less than subtotal." }
        val netTotal = subtotalPaisa - discountPaisa
        val count = installmentCount.coerceIn(1, 12)
        val now = System.currentTimeMillis()
        val invId = "inv_${UUID.randomUUID().toString().take(10)}"
        val invNumber = "ITFI-INV-${ErpDates.todayIso().take(4)}-${invId.takeLast(5).uppercase()}"

        // Exact integer paisa division — remainder applied to final installment so sum == netTotal
        val baseAmount = netTotal / count
        val remainder = netTotal - (baseAmount * count)
        val installments = (1..count).map { idx ->
            val amt = if (idx == count) baseAmount + remainder else baseAmount
            InstallmentEntity(
                id = "${invId}_inst_$idx",
                invoiceId = invId,
                installmentNumber = idx,
                dueDate = dueDateIso,
                amountPaisa = amt,
                paidPaisa = 0L,
                status = "DUE",
            )
        }

        val invoice = InvoiceEntity(
            id = invId,
            invoiceNumber = invNumber,
            studentId = studentId,
            studentName = studentName.trim(),
            courseName = courseName.trim(),
            feePlanId = "",
            subtotalPaisa = subtotalPaisa,
            discountPaisa = discountPaisa,
            totalPaisa = netTotal,
            paidPaisa = 0L,
            dueDate = dueDateIso,
            status = "UNPAID",
            createdByUid = actorUid,
            createdAtMs = now,
            updatedAtMs = now,
        )

        db.withTransaction {
            dao.upsertInvoice(invoice)
            dao.upsertInstallments(installments)
            if (discountPaisa > 0L) {
                dao.upsertDiscount(
                    DiscountScholarshipEntity(
                        id = "disc_${UUID.randomUUID().toString().take(10)}",
                        studentId = studentId,
                        studentName = studentName.trim(),
                        invoiceId = invId,
                        kind = "DISCOUNT",
                        reason = "Invoice initial discount",
                        amountPaisa = discountPaisa,
                        approvedByUid = actorUid,
                        status = "APPLIED",
                        createdAtMs = now,
                    ),
                )
            }
            enqueueSyncOp("invoices", invId, "CREATE", "invoices", JSONObject()
                .put("invoiceNumber", invNumber).put("studentId", studentId)
                .put("studentName", invoice.studentName).put("courseName", invoice.courseName)
                .put("subtotalPaisa", subtotalPaisa).put("discountPaisa", discountPaisa)
                .put("totalPaisa", netTotal).put("paidPaisa", 0L).put("dueDate", dueDateIso).put("status", "UNPAID"))
        }

        // Post balanced accrual journal: Dr Receivable (+ Dr Discount), Cr Tuition Income
        val lines = mutableListOf(
            JournalLineSpec("1100", "Student Fee Receivable", debitPaisa = netTotal, creditPaisa = 0L, memo = invNumber),
        )
        if (discountPaisa > 0L) {
            lines.add(JournalLineSpec("4090", "Fee Discounts & Scholarships", debitPaisa = discountPaisa, creditPaisa = 0L, memo = invNumber))
        }
        lines.add(JournalLineSpec("4010", "Tuition Fee Income", debitPaisa = 0L, creditPaisa = subtotalPaisa, memo = invNumber))
        postBalancedJournal(ErpDates.todayIso(), "INVOICE", invId, "Invoice $invNumber for $studentName", lines, actorUid).getOrThrow()

        invNumber
    }

    suspend fun allocatePaymentToInvoice(
        invoiceId: String,
        amountPaisa: Long,
        method: String,
        actorUid: String,
    ): Result<String> = runCatching {
        require(amountPaisa > 0L) { "Allocation amount must be positive." }
        val inv = dao.getInvoiceById(invoiceId) ?: error("Invoice not found.")
        val remaining = (inv.totalPaisa - inv.paidPaisa).coerceAtLeast(0L)
        require(amountPaisa <= remaining) { "Payment exceeds remaining invoice balance ($remaining paisa)." }

        val now = System.currentTimeMillis()
        val payId = "pay_${UUID.randomUUID().toString().take(10)}"
        val rcp = "ITFI-RCP-${ErpDates.todayIso().take(4)}-${payId.takeLast(5).uppercase()}"

        db.withTransaction {
            val newPaid = inv.paidPaisa + amountPaisa
            val newStatus = if (newPaid >= inv.totalPaisa) "PAID" else "PARTIAL"
            dao.upsertInvoice(inv.copy(paidPaisa = newPaid, status = newStatus, updatedAtMs = now))

            var toAllocate = amountPaisa
            val insts = dao.getInstallmentsForInvoice(invoiceId)
            insts.forEach { inst ->
                if (toAllocate <= 0L) return@forEach
                val due = (inst.amountPaisa - inst.paidPaisa).coerceAtLeast(0L)
                if (due <= 0L) return@forEach
                val alloc = minOf(due, toAllocate)
                val instPaid = inst.paidPaisa + alloc
                dao.upsertInstallment(
                    inst.copy(paidPaisa = instPaid, status = if (instPaid >= inst.amountPaisa) "PAID" else "PARTIAL"),
                )
                dao.insertPaymentAllocation(
                    PaymentAllocationEntity(
                        id = "alloc_${UUID.randomUUID().toString().take(10)}",
                        paymentId = payId,
                        invoiceId = invoiceId,
                        installmentId = inst.id,
                        allocatedPaisa = alloc,
                        createdAtMs = now,
                    ),
                )
                toAllocate -= alloc
            }

            enqueueSyncOp("payments", payId, "PAYMENT", "payments", JSONObject()
                .put("receiptNumber", rcp).put("studentId", inv.studentId)
                .put("studentName", inv.studentName).put("amountPaisa", amountPaisa)
                .put("method", method).put("verificationStatus", "PENDING_SYNC")
                .put("recordedByUid", actorUid))
        }

        val cashCode = if (method.equals("CASH", true)) "1010" else "1020"
        val cashName = if (method.equals("CASH", true)) "Cash in Hand" else "Bank & Digital Wallet"
        postBalancedJournal(
            ErpDates.todayIso(),
            "PAYMENT",
            payId,
            "Payment $rcp applied to ${inv.invoiceNumber}",
            listOf(
                JournalLineSpec(cashCode, cashName, debitPaisa = amountPaisa, creditPaisa = 0L, memo = rcp),
                JournalLineSpec("1100", "Student Fee Receivable", debitPaisa = 0L, creditPaisa = amountPaisa, memo = inv.invoiceNumber),
            ),
            actorUid,
        ).getOrThrow()

        rcp
    }

    suspend fun recordRefund(
        paymentId: String,
        studentId: String,
        studentName: String,
        amountPaisa: Long,
        reason: String,
        method: String,
        actorUid: String,
    ): Result<String> = runCatching {
        require(amountPaisa > 0L && reason.trim().length >= 3) { "Valid refund amount and reason are required." }
        val refId = "ref_${UUID.randomUUID().toString().take(10)}"
        val now = System.currentTimeMillis()
        db.withTransaction {
            dao.insertRefund(
                RefundEntity(refId, paymentId, studentId, studentName.trim(), amountPaisa, reason.trim(), "POSTED", actorUid, now),
            )
            enqueueSyncOp("refunds", refId, "REVERSAL", "refunds", JSONObject()
                .put("paymentId", paymentId).put("studentId", studentId)
                .put("studentName", studentName.trim()).put("amountPaisa", amountPaisa)
                .put("reason", reason.trim()).put("status", "POSTED").put("createdByUid", actorUid))
        }
        val cashCode = if (method.equals("CASH", true)) "1010" else "1020"
        val cashName = if (method.equals("CASH", true)) "Cash in Hand" else "Bank & Digital Wallet"
        postBalancedJournal(
            ErpDates.todayIso(),
            "REVERSAL",
            refId,
            "Refund for $studentName: $reason",
            listOf(
                JournalLineSpec("5030", "Refunds & Reversals", debitPaisa = amountPaisa, creditPaisa = 0L, memo = reason),
                JournalLineSpec(cashCode, cashName, debitPaisa = 0L, creditPaisa = amountPaisa, memo = refId),
            ),
            actorUid,
        ).getOrThrow()
        refId
    }

    // --- Academic Sessions ---
    suspend fun saveAcademicSession(
        existingId: String?,
        code: String,
        name: String,
        startDate: String,
        endDate: String,
        status: String,
        makeCurrent: Boolean,
    ): Result<String> = runCatching {
        require(code.isNotBlank() && name.isNotBlank()) { "Session code and name are required." }
        val id = existingId ?: "ses_${UUID.randomUUID().toString().take(10)}"
        val now = System.currentTimeMillis()
        db.withTransaction {
            if (makeCurrent) dao.clearCurrentSessionFlag()
            val entity = AcademicSessionEntity(
                id = id, code = code.trim().uppercase(), name = name.trim(),
                startDate = startDate.trim(), endDate = endDate.trim(),
                status = status, isCurrent = makeCurrent,
                createdAtMs = now, updatedAtMs = now,
            )
            dao.upsertAcademicSession(entity)
            enqueueSyncOp("academic_sessions", id, if (existingId == null) "CREATE" else "UPDATE", "academic_sessions",
                JSONObject().put("code", entity.code).put("name", entity.name)
                    .put("startDate", entity.startDate).put("endDate", entity.endDate)
                    .put("status", entity.status).put("isCurrent", entity.isCurrent))
        }
        code.uppercase()
    }

    // --- German Language CEFR Tracking ---
    suspend fun saveGermanProgress(
        studentId: String,
        studentName: String,
        cefrLevel: String,
        examTrack: String,
        listening: Int,
        reading: Int,
        writing: Int,
        speaking: Int,
        mockExamDate: String,
        status: String,
        remarks: String,
    ): Result<String> = runCatching {
        require(studentName.isNotBlank()) { "Student name is required." }
        val id = "de_${UUID.randomUUID().toString().take(10)}"
        val now = System.currentTimeMillis()
        val entity = GermanProgressEntity(
            id = id, studentId = studentId, studentName = studentName.trim(),
            cefrLevel = cefrLevel.uppercase(), examTrack = examTrack.uppercase(),
            listeningScore = listening.coerceIn(0, 100),
            readingScore = reading.coerceIn(0, 100),
            writingScore = writing.coerceIn(0, 100),
            speakingScore = speaking.coerceIn(0, 100),
            mockExamDate = mockExamDate, status = status, remarks = remarks.trim(),
            updatedAtMs = now,
        )
        db.withTransaction {
            dao.upsertGermanProgress(entity)
            enqueueSyncOp("german_progress", id, "CREATE", "german_progress",
                JSONObject().put("studentId", entity.studentId).put("studentName", entity.studentName)
                    .put("cefrLevel", entity.cefrLevel).put("examTrack", entity.examTrack)
                    .put("listeningScore", entity.listeningScore).put("readingScore", entity.readingScore)
                    .put("writingScore", entity.writingScore).put("speakingScore", entity.speakingScore)
                    .put("status", entity.status))
        }
        "${entity.cefrLevel} ${entity.examTrack}"
    }

    // --- Document Vault Metadata ---
    suspend fun registerDocument(
        title: String,
        ownerType: String,
        ownerId: String,
        ownerName: String,
        fileName: String,
        mimeType: String,
        sizeBytes: Long,
        localUri: String,
        storagePath: String,
        syncStatus: String,
        uploadedByUid: String,
    ): Result<String> = runCatching {
        require(title.isNotBlank() && fileName.isNotBlank()) { "Document title and file are required." }
        val id = "doc_${UUID.randomUUID().toString().take(10)}"
        val now = System.currentTimeMillis()
        val entity = DocumentMetaEntity(
            id = id, title = title.trim(), ownerType = ownerType, ownerId = ownerId,
            ownerName = ownerName.trim(), fileName = fileName.trim(), mimeType = mimeType,
            sizeBytes = sizeBytes, localUri = localUri, storagePath = storagePath,
            syncStatus = syncStatus, uploadedByUid = uploadedByUid, createdAtMs = now,
        )
        db.withTransaction {
            dao.upsertDocument(entity)
            enqueueSyncOp("documents_meta", id, "CREATE", "documents_meta",
                JSONObject().put("title", entity.title).put("ownerType", entity.ownerType)
                    .put("ownerId", entity.ownerId).put("fileName", entity.fileName)
                    .put("mimeType", entity.mimeType).put("sizeBytes", entity.sizeBytes)
                    .put("storagePath", entity.storagePath).put("uploadedByUid", entity.uploadedByUid))
        }
        entity.title
    }

    // --- Inventory & Assets ---
    suspend fun saveAsset(
        existingId: String?,
        assetTag: String,
        name: String,
        category: String,
        quantity: Int,
        condition: String,
        location: String,
        assignedTo: String,
        purchaseCostPaisa: Long,
        purchaseDate: String,
        remarks: String,
    ): Result<String> = runCatching {
        require(assetTag.isNotBlank() && name.isNotBlank()) { "Asset tag and name are required." }
        require(quantity > 0) { "Quantity must be positive." }
        require(purchaseCostPaisa >= 0L) { "Cost cannot be negative." }
        val id = existingId ?: "ast_${UUID.randomUUID().toString().take(10)}"
        val now = System.currentTimeMillis()
        val entity = InventoryAssetEntity(
            id = id, assetTag = assetTag.trim().uppercase(), name = name.trim(),
            category = category.uppercase(), quantity = quantity, condition = condition.uppercase(),
            location = location.trim(), assignedTo = assignedTo.trim(),
            purchaseCostPaisa = purchaseCostPaisa, purchaseDate = purchaseDate.trim(),
            remarks = remarks.trim(), updatedAtMs = now,
        )
        db.withTransaction {
            dao.upsertAsset(entity)
            enqueueSyncOp("inventory_assets", id, if (existingId == null) "CREATE" else "UPDATE", "inventory_assets",
                JSONObject().put("assetTag", entity.assetTag).put("name", entity.name)
                    .put("category", entity.category).put("quantity", entity.quantity)
                    .put("condition", entity.condition).put("location", entity.location)
                    .put("purchaseCostPaisa", entity.purchaseCostPaisa))
        }
        entity.assetTag
    }

    // --- Queue Idempotent Operation ---
    private suspend fun enqueueSyncOp(
        entityType: String,
        entityId: String,
        operation: String,
        targetCollection: String,
        payload: JSONObject,
    ) {
        val opId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val metaKey = "$entityType:$entityId"
        val existingMeta = dao.getSyncMetadata(metaKey)
        dao.upsertSyncOperation(
            SyncOperationEntity(
                operationId = opId,
                entityType = entityType,
                entityId = entityId,
                operation = operation,
                targetCollection = targetCollection,
                payloadJson = payload.toString(),
                status = "PENDING_SYNC",
                retryCount = 0,
                baseServerVersion = existingMeta?.serverVersion ?: 0L,
                lastError = null,
                createdAtMs = now,
                updatedAtMs = now,
            ),
        )
        dao.upsertSyncMetadata(
            SyncMetadataEntity(
                entityKey = metaKey,
                entityType = entityType,
                entityId = entityId,
                syncStatus = "PENDING_SYNC",
                serverVersion = existingMeta?.serverVersion ?: 0L,
                lastSyncedAtMs = existingMeta?.lastSyncedAtMs ?: 0L,
                pendingOpId = opId,
                conflictSummary = null,
            ),
        )
    }

    suspend fun retryFailedSyncOps(): Int {
        val retryable = dao.getRetryableSyncOperations().filter { it.status == "FAILED" }
        val now = System.currentTimeMillis()
        retryable.forEach {
            dao.updateSyncOpState(it.operationId, "PENDING_SYNC", it.retryCount, null, now)
        }
        return retryable.size
    }
}

data class JournalLineSpec(
    val accountCode: String,
    val accountName: String,
    val debitPaisa: Long,
    val creditPaisa: Long,
    val memo: String = "",
)

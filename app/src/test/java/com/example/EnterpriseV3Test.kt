package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.core.PermissionEngine
import com.example.data.local.EnterpriseRepository
import com.example.data.local.ErpBackupManager
import com.example.data.local.ItfiLocalDatabase
import com.example.data.local.JournalLineSpec
import com.example.domain.AccountStatus
import com.example.domain.ErpDestination
import com.example.domain.ErpRole
import com.example.domain.PermissionAction
import com.example.domain.UserAccountDto
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EnterpriseV3Test {

    private lateinit var context: Context
    private lateinit var db: ItfiLocalDatabase
    private lateinit var repo: EnterpriseRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, ItfiLocalDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = EnterpriseRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun doubleEntryJournalRejectsUnbalancedAndAcceptsBalanced() = runBlocking {
        repo.ensureDefaultsSeeded().getOrThrow()
        assertEquals(13, repo.observeChartOfAccounts().first().size)

        val unbalanced = repo.postBalancedJournal(
            entryDate = "2026-12-23",
            referenceType = "MANUAL",
            referenceId = "m_1",
            description = "Unbalanced test",
            lines = listOf(
                JournalLineSpec("1010", "Cash in Hand", debitPaisa = 50_000L, creditPaisa = 0L),
                JournalLineSpec("4010", "Tuition Fee Income", debitPaisa = 0L, creditPaisa = 40_000L),
            ),
            actorUid = "owner_1",
        )
        assertTrue("Unbalanced journal must be rejected", unbalanced.isFailure)

        val balanced = repo.postBalancedJournal(
            entryDate = "2026-12-23",
            referenceType = "MANUAL",
            referenceId = "m_2",
            description = "Balanced capital deposit",
            lines = listOf(
                JournalLineSpec("1010", "Cash in Hand", debitPaisa = 1_000_000L, creditPaisa = 0L),
                JournalLineSpec("3010", "Institute Capital / Equity", debitPaisa = 0L, creditPaisa = 1_000_000L),
            ),
            actorUid = "owner_1",
        )
        assertTrue(balanced.isSuccess)

        val stmt = repo.observeFinancialStatements().first()
        assertEquals(1_000_000L, stmt.totalDebitsPaisa)
        assertEquals(1_000_000L, stmt.totalCreditsPaisa)
        assertTrue(stmt.isBalanced)
        assertEquals(1_000_000L, stmt.totalAssetsPaisa)
        assertEquals(1_000_000L, stmt.totalEquityPaisa)
    }

    @Test
    fun invoiceSplitsInstallmentsWithExactPaisaRemainderAndAllocatesFifo() = runBlocking {
        repo.ensureDefaultsSeeded().getOrThrow()

        // Rs. 10,000.00 = 1,000,000 paisa split 3 ways -> 333,333 + 333,333 + 333,334 = 1,000,000
        repo.createInvoiceWithInstallments(
            studentId = "stu_100",
            studentName = "Zainab Bibi",
            courseName = "German A1",
            subtotalPaisa = 1_000_000L,
            discountPaisa = 0L,
            installmentCount = 3,
            dueDateIso = "2027-01-15",
            actorUid = "acc_1",
        ).getOrThrow()

        val invoice = repo.observeInvoices().first().single()
        val installments = repo.observeInstallments().first().sortedBy { it.installmentNumber }
        assertEquals(3, installments.size)
        assertEquals(333_333L, installments[0].amountPaisa)
        assertEquals(333_333L, installments[1].amountPaisa)
        assertEquals(333_334L, installments[2].amountPaisa)
        assertEquals(1_000_000L, installments.sumOf { it.amountPaisa })

        // Pay Rs. 4,000.00 (400,000 paisa) -> pays installment 1 fully, installment 2 partially
        repo.allocatePaymentToInvoice(invoice.id, 400_000L, "CASH", "acc_1").getOrThrow()

        val updatedInsts = repo.observeInstallments().first().sortedBy { it.installmentNumber }
        assertEquals("PAID", updatedInsts[0].status)
        assertEquals(333_333L, updatedInsts[0].paidPaisa)
        assertEquals("PARTIAL", updatedInsts[1].status)
        assertEquals(66_667L, updatedInsts[1].paidPaisa)
        assertEquals("DUE", updatedInsts[2].status)

        val updatedInv = repo.observeInvoices().first().single()
        assertEquals("PARTIAL", updatedInv.status)
        assertEquals(400_000L, updatedInv.paidPaisa)

        // Trial balance stays balanced across accrual + cash collection
        val stmt = repo.observeFinancialStatements().first()
        assertTrue(stmt.isBalanced)
        assertEquals(1_000_000L, stmt.totalIncomePaisa)
        assertEquals(600_000L, stmt.totalOutstandingInvoicesPaisa)

        // Refund posts offsetting balanced journal
        repo.recordRefund("pay_test", "stu_100", "Zainab Bibi", 50_000L, "Duplicate fee adjustment", "CASH", "acc_1").getOrThrow()
        val afterRefund = repo.observeFinancialStatements().first()
        assertTrue(afterRefund.isBalanced)
        assertEquals(50_000L, afterRefund.totalRefundsPaisa)
        assertEquals(50_000L, afterRefund.totalExpensesPaisa)

        // Offline sync ops queued cleanly as PENDING_SYNC
        val ops = repo.observeSyncOperations().first()
        assertTrue(ops.isNotEmpty())
        assertTrue(ops.all { it.status == "PENDING_SYNC" })
    }

    @Test
    fun syncQueueRetriesFailedOperations() = runBlocking {
        repo.saveFeePlan("FP-IELTS", "IELTS Standard", "IELTS", 2, 2_500_000L, 2).getOrThrow()
        val op = repo.observeSyncOperations().first().single()
        db.enterpriseDao().updateSyncOpState(op.operationId, "FAILED", 1, "Network timeout", System.currentTimeMillis())
        assertEquals(1, repo.observeSyncHealth().first().failedCount)

        val reset = repo.retryFailedSyncOps()
        assertEquals(1, reset)
        assertEquals(0, repo.observeSyncHealth().first().failedCount)
        assertEquals(1, repo.observeSyncHealth().first().pendingCount)
    }

    @Test
    fun enterpriseModulesSessionsGermanDocsAndAssetsPersist() = runBlocking {
        repo.saveAcademicSession(null, "2026-W", "Winter 2026", "2026-11-01", "2027-02-28", "ACTIVE", true).getOrThrow()
        repo.saveAcademicSession(null, "2027-S", "Spring 2027", "2027-03-01", "2027-06-30", "PLANNED", true).getOrThrow()
        val sessions = repo.observeAcademicSessions().first()
        assertEquals(2, sessions.size)
        assertEquals(1, sessions.count { it.isCurrent })
        assertEquals("2027-S", sessions.single { it.isCurrent }.code)

        repo.saveGermanProgress("stu_g1", "Hamza Ali", "b1", "goethe", 82, 78, 70, 88, "2027-02-10", "READY", "Strong speaking").getOrThrow()
        val german = repo.observeGermanProgress().first().single()
        assertEquals("B1", german.cefrLevel)
        assertEquals("GOETHE", german.examTrack)

        repo.registerDocument("CNIC Copy", "STUDENT", "stu_g1", "Hamza Ali", "cnic.pdf", "application/pdf", 123_456L, "content://doc/1", "documents/student/stu_g1/cnic.pdf", "LOCAL_ONLY", "uid_1").getOrThrow()
        assertEquals(1, repo.observeDocuments().first().size)

        repo.saveAsset(null, "PC-01", "Lab Desktop PC", "COMPUTERS", 12, "GOOD", "Computer Lab 1", "IT Dept", 6_500_000L, "2026-08-01", "Core i5").getOrThrow()
        assertEquals("PC-01", repo.observeAssets().first().single().assetTag)
    }

    @Test
    fun backupV2VerifiesChecksumRejectsTamperingAndReadsV1() = runBlocking {
        repo.ensureDefaultsSeeded().getOrThrow()
        repo.saveAsset(null, "PROJ-02", "Classroom Projector", "ELECTRONICS", 2, "GOOD", "Room 3", "Admin", 8_000_000L, "2026-09-10", "HDMI").getOrThrow()
        repo.saveAcademicSession(null, "2026-F", "Fall 2026", "2026-09-01", "2026-12-31", "ACTIVE", true).getOrThrow()

        val exportedV2 = ErpBackupManager.exportToJson(db)
        val preview = ErpBackupManager.previewBackup(exportedV2).getOrThrow()
        assertEquals(2, preview.schemaVersion)
        assertEquals(true, preview.checksumValid)
        assertTrue(preview.integrityWarnings.isEmpty())
        assertEquals(1, preview.tableCounts["inventoryAssets"])
        assertEquals(1, preview.tableCounts["academicSessions"])

        // Tamper with payload without recomputing sha256
        val tampered = exportedV2.replace("PROJ-02", "PROJ-99")
        val tamperedPreview = ErpBackupManager.previewBackup(tampered).getOrThrow()
        assertEquals(false, tamperedPreview.checksumValid)
        val importTampered = ErpBackupManager.importFromJson(db, tampered)
        assertTrue("Tampered v2 backup must fail SHA-256 verification", importTampered.isFailure)

        // Restore into clean DB
        val db2 = Room.inMemoryDatabaseBuilder(context, ItfiLocalDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val count = ErpBackupManager.importFromJson(db2, exportedV2).getOrThrow()
            assertTrue(count >= 15) // 13 CoA + 1 asset + 1 session
            assertEquals("PROJ-02", db2.enterpriseDao().getAllAssets().single().assetTag)
        } finally {
            db2.close()
        }

        // Backward compatibility with legacy v1 root format (no envelope/sha256)
        val v1Json = JSONObject()
            .put("schemaVersion", 1)
            .toString()
        val v1Preview = ErpBackupManager.previewBackup(v1Json).getOrThrow()
        assertEquals(1, v1Preview.schemaVersion)
        assertNull(v1Preview.checksumValid)
    }

    @Test
    fun migration2To3IsNonDestructiveAndPreservesExistingRows() {
        val dbName = "migration_v2_to_v3_test.db"
        context.deleteDatabase(dbName)
        val factory = FrameworkSQLiteOpenHelperFactory()
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE IF NOT EXISTS `sync_outbox` (`localId` TEXT NOT NULL PRIMARY KEY, `module` TEXT NOT NULL, `operation` TEXT NOT NULL, `targetPath` TEXT NOT NULL, `payloadJson` TEXT NOT NULL, `syncStatus` TEXT NOT NULL, `attemptCount` INTEGER NOT NULL, `createdAtEpochMs` INTEGER NOT NULL, `lastError` TEXT)")
                    db.execSQL("CREATE TABLE IF NOT EXISTS `cached_erp_snapshots` (`cacheKey` TEXT NOT NULL PRIMARY KEY, `payloadJson` TEXT NOT NULL, `syncedAtEpochMs` INTEGER NOT NULL)")
                    ItfiLocalDatabase.MIGRATION_1_2.migrate(db)
                    db.execSQL(
                        "INSERT INTO `students` (`id`,`studentCode`,`fullName`,`fatherName`,`phone`,`whatsapp`,`city`,`courseName`,`batchName`,`feeAgreedPaisa`,`feePaidPaisa`,`status`,`createdByUid`,`createdAtMs`,`updatedAtMs`) " +
                            "VALUES ('stu_legacy','ITFI-001','Legacy Student','Father Name','03001112223','03001112223','Kharian','MS Office','M1',2000000,1000000,'ACTIVE','u1',1000,1000)",
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        val v2Helper = factory.create(config)
        v2Helper.writableDatabase.close()

        val migratedDb = Room.databaseBuilder(context, ItfiLocalDatabase::class.java, dbName)
            .addMigrations(ItfiLocalDatabase.MIGRATION_1_2, ItfiLocalDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()
        try {
            runBlocking {
                val students = migratedDb.dataDao().getAllStudents()
                assertEquals(1, students.size)
                assertEquals("Legacy Student", students.single().fullName)
                assertEquals(1_000_000L, students.single().feePaidPaisa)
                // New v3 table exists and accepts writes cleanly
                migratedDb.enterpriseDao().upsertChartAccounts(EnterpriseRepository.DEFAULT_CHART_OF_ACCOUNTS)
                assertEquals(13, migratedDb.enterpriseDao().countChartOfAccounts())
            }
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun permissionEngineEnforcesOwnerBootstrapAndRbac() {
        assertTrue(PermissionEngine.isVerifiedOwnerEmail("shaban635227@gmail.com", true))
        assertTrue(PermissionEngine.isVerifiedOwnerEmail("  SHABAN635227@GMAIL.COM ", true))
        assertFalse(PermissionEngine.isVerifiedOwnerEmail("shaban635227@gmail.com", false))
        assertFalse(PermissionEngine.isVerifiedOwnerEmail("other@itfiinstitute.com", true))

        val pending = UserAccountDto(
            uid = "u_pending",
            email = "new@itfiinstitute.com",
            displayName = "New Staff",
            role = ErpRole.PENDING.name,
            accountStatus = AccountStatus.PENDING_APPROVAL.name,
            permissions = emptyList(),
        )
        assertFalse(PermissionEngine.isActive(pending))
        assertTrue(PermissionEngine.allowedDestinations(pending).isEmpty())
        assertFalse(PermissionEngine.canManageFinance(pending))

        val accountant = UserAccountDto(
            uid = "u_acc",
            email = "acc@itfiinstitute.com",
            displayName = "Accountant",
            role = ErpRole.ACCOUNTANT.name,
            accountStatus = AccountStatus.ACTIVE.name,
            permissions = PermissionEngine.defaultPermissionsForRole(ErpRole.ACCOUNTANT),
        )
        assertTrue(PermissionEngine.canManageFinance(accountant))
        assertTrue(PermissionEngine.canVerifyOrReversePayments(accountant))
        assertTrue(PermissionEngine.canAccessDestination(accountant, ErpDestination.ACCOUNTING_LEDGER))
        assertFalse(PermissionEngine.canManageUsers(accountant))
        assertFalse(PermissionEngine.canAccessDestination(accountant, ErpDestination.USER_ACCOUNTS))

        val teacher = UserAccountDto(
            uid = "u_tch",
            email = "tch@itfiinstitute.com",
            displayName = "Teacher",
            role = ErpRole.TEACHER.name,
            accountStatus = AccountStatus.ACTIVE.name,
            permissions = PermissionEngine.defaultPermissionsForRole(ErpRole.TEACHER),
        )
        assertTrue(PermissionEngine.canManageAcademics(teacher))
        assertTrue(PermissionEngine.hasPermission(teacher, PermissionAction.EDIT))
        assertFalse(PermissionEngine.canManageFinance(teacher))
        assertFalse(PermissionEngine.canAccessDestination(teacher, ErpDestination.ACCOUNTING_LEDGER))
    }
}

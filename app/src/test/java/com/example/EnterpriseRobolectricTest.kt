package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.ErpDates
import com.example.core.RecentSearchStore
import com.example.core.ThemeMode
import com.example.core.ThemePreferenceStore
import com.example.data.local.ErpBackupManager
import com.example.data.local.ItfiLocalDatabase
import com.example.data.local.ItfiLocalErpRepository
import com.example.domain.ErpRole
import com.example.domain.LeaveType
import com.example.domain.StaffAttendanceStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EnterpriseRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: ItfiLocalDatabase
    private lateinit var repo: ItfiLocalErpRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("itfi_search_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("itfi_theme_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        db = Room.inMemoryDatabaseBuilder(context, ItfiLocalDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = ItfiLocalErpRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun recentSearchStorePersistsDeduplicatesCapsAndRemoves() {
        val store = RecentSearchStore(context)
        assertTrue(store.recentQueries.value.isEmpty())

        store.recordQuery("IELTS")
        store.recordQuery("German B1")
        store.recordQuery("ielts")
        assertEquals(listOf("ielts", "German B1"), store.recentQueries.value)

        val reloaded = RecentSearchStore(context)
        assertEquals(listOf("ielts", "German B1"), reloaded.recentQueries.value)

        reloaded.removeQuery("German B1")
        assertEquals(listOf("ielts"), reloaded.recentQueries.value)

        for (i in 1..10) reloaded.recordQuery("Query $i")
        assertEquals(8, reloaded.recentQueries.value.size)

        reloaded.clearAll()
        assertTrue(reloaded.recentQueries.value.isEmpty())
    }

    @Test
    fun themePreferenceStorePersistsAcrossInstances() {
        val store = ThemePreferenceStore(context)
        store.setThemeMode(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, store.themeMode.value)

        val reloaded = ThemePreferenceStore(context)
        assertEquals(ThemeMode.DARK, reloaded.themeMode.value)

        reloaded.setThemeMode(ThemeMode.LIGHT)
        assertEquals(ThemeMode.LIGHT, ThemePreferenceStore(context).themeMode.value)
    }

    @Test
    fun officialDefaultsInitializeSettingsAnd14Courses() = runBlocking {
        val res = repo.ensureOfficialDefaultsInitialized()
        assertTrue(res.isSuccess)
        val settings = repo.observeSettings().first()
        val courses = repo.observeCourses().first()
        assertEquals("PKR", settings?.currencyCode)
        assertEquals("Asia/Karachi", settings?.timezone)
        assertEquals(14, courses.size)
    }

    @Test
    fun studentPaymentReversalUpdatesFeeBalanceAtomically() = runBlocking {
        repo.addStudent("Ayesha Khan", "Tariq Khan", "0300-1234567", "IELTS", "Morning-A", 40_000_00L).getOrThrow()
        // Duplicate prevention
        val dup = repo.addStudent("Ayesha Khan", "Tariq Khan", "0300-1234567", "IELTS", "Morning-A", 40_000_00L)
        assertTrue("Duplicate student must be rejected", dup.isFailure)

        val stu = repo.observeStudents().first().single()
        val rcp = repo.recordPayment(stu, "", 15_000_00L, "CASH", "REF-1").getOrThrow()
        assertTrue(rcp.startsWith("ITFI-RCP-"))

        val afterPay = repo.observeStudents().first().single()
        assertEquals(15_000_00L, afterPay.feePaidPaisa)

        val payment = repo.observePayments().first().single()
        repo.reversePayment(payment, "Entered wrong receipt amount").getOrThrow()

        val afterRev = repo.observeStudents().first().single()
        assertEquals(0L, afterRev.feePaidPaisa)
        assertEquals("REVERSED", repo.observePayments().first().single().verificationStatus)

        // Edit and verify update persists
        repo.updateStudent(afterRev, "Ayesha Tariq", "Tariq Khan", "0300-1234567", "German B1", "Evening-B", 35_000_00L, "GRADUATED").getOrThrow()
        val updated = repo.observeStudents().first().single()
        assertEquals("Ayesha Tariq", updated.fullName)
        assertEquals("GRADUATED", updated.status)
        assertEquals(35_000_00L, updated.feeAgreedPaisa)

        // Delete and verify student removal preserves payment audit trail
        repo.deleteStudent(updated).getOrThrow()
        assertTrue(repo.observeStudents().first().isEmpty())
        assertEquals(1, repo.observePayments().first().size)
    }

    @Test
    fun staffAttendancePreventsDuplicateCheckInAndLeaveApprovalSyncsLeaveRows() = runBlocking {
        repo.saveEmployee(
            existingId = null,
            code = "EMP-01",
            fullName = "Bilal Ahmed",
            email = "bilal@itfiinstitute.com",
            phone = "0312-9998887",
            role = ErpRole.TEACHER,
            department = "Languages",
            designation = "Senior Trainer",
            qualification = "M.Phil English",
            joiningDate = ErpDates.todayIso(),
            assignedCourses = "IELTS",
            assignedBatches = "B1",
            salaryPaisa = 60_000_00L,
            status = "ACTIVE",
            linkedAuthUid = "",
        ).getOrThrow()

        val emp = repo.observeEmployees().first().single()
        repo.staffCheckIn(emp, null).getOrThrow()
        val dupCheckIn = repo.staffCheckIn(emp, null)
        assertTrue("Duplicate check-in must fail", dupCheckIn.isFailure)

        repo.staffCheckOut(emp, null).getOrThrow()
        val att = repo.observeStaffAttendance().first().single()
        assertTrue(att.checkOutTime.isNotBlank())

        // Leave request approval auto-creates LEAVE attendance entries
        repo.submitLeave(emp.id, emp.fullName, emp.department, LeaveType.CASUAL, "2026-12-28", "2026-12-29", "Family event").getOrThrow()
        val leave = repo.observeLeaves().first().single()
        repo.reviewLeave(leave, approve = true, remarks = "Approved").getOrThrow()

        val allAtt = repo.observeStaffAttendance().first()
        val leaveDays = allAtt.filter { it.status == StaffAttendanceStatus.LEAVE.name }
        assertEquals(2, leaveDays.size)
    }

    @Test
    fun backupExportAndRestorePreservesRecords() = runBlocking {
        repo.ensureOfficialDefaultsInitialized().getOrThrow()
        repo.addStudent("Usman Raza", "Raza Ali", "0301-7776655", "German B1", "Evening", 30_000_00L).getOrThrow()
        val json = ErpBackupManager.exportToJson(db)
        assertTrue(json.contains("Usman Raza"))

        val db2 = Room.inMemoryDatabaseBuilder(context, ItfiLocalDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val restoredCount = ErpBackupManager.importFromJson(db2, json).getOrThrow()
            assertTrue(restoredCount >= 16) // 1 settings + 14 courses + 1 student
            assertEquals("Usman Raza", db2.dataDao().getAllStudents().single().fullName)
        } finally {
            db2.close()
        }
    }
}

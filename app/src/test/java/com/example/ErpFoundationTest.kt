package com.example

import com.example.core.ErpDates
import com.example.core.ErpMoney
import com.example.core.InstituteConstants
import com.example.domain.AccountStatus
import com.example.domain.ErpDestination
import com.example.domain.ErpRole
import com.example.domain.OfficialCourseCatalog
import com.example.domain.StaffAttendanceStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ErpFoundationTest {

    @Test
    fun moneyParsesWholePaisaWithoutFloatingPointDrift() {
        assertEquals(20_000_00L, ErpMoney.parsePaisa("20000"))
        assertEquals(30_000_50L, ErpMoney.parsePaisa("Rs. 30,000.50"))
        assertEquals(40_000_00L, ErpMoney.parsePaisa("PKR 40,000"))
        assertNull(ErpMoney.parsePaisa("-500"))
        assertNull(ErpMoney.parsePaisa("invalid"))
        assertNull(ErpMoney.parsePaisa(""))
    }

    @Test
    fun moneyFormatsRupeesWithSymbol() {
        assertEquals("Rs. 20,000", ErpMoney.formatRs(20_000_00L))
        assertEquals("Rs. 30,000.50", ErpMoney.formatRs(30_000_50L))
        assertEquals("Rs. 40,000.00", ErpMoney.formatRs(40_000_00L, showDecimals = true))
        assertEquals("-Rs. 1,500", ErpMoney.formatRs(-1_500_00L))
    }

    @Test
    fun datesFollowAsiaKarachiAndDdMmmYyyy() {
        // 2026-01-15T00:00:00Z -> 2026-01-15 05:00 PKT
        val epochMillis = 1768435200000L
        assertEquals("2026-01-15", ErpDates.formatIsoDate(epochMillis))
        assertEquals("15 Jan 2026", ErpDates.formatDisplayDate(epochMillis))
        assertEquals("20260115", ErpDates.formatCompactDateKey("2026-01-15"))
    }

    @Test
    fun staffAttendanceLateAndEarlyCalculationsRespectGracePeriod() {
        assertEquals(0, ErpDates.computeLateMinutes("09:00", "09:00", 15))
        assertEquals(0, ErpDates.computeLateMinutes("09:15", "09:00", 15))
        assertEquals(5, ErpDates.computeLateMinutes("09:20", "09:00", 15))
        assertEquals(45, ErpDates.computeLateMinutes("10:00", "09:00", 15))
        assertEquals(0, ErpDates.computeLateMinutes("invalid", "09:00", 15))

        assertEquals(0, ErpDates.computeEarlyDepartureMinutes("17:00", "17:00"))
        assertEquals(0, ErpDates.computeEarlyDepartureMinutes("17:30", "17:00"))
        assertEquals(30, ErpDates.computeEarlyDepartureMinutes("16:30", "17:00"))
        assertEquals(0, ErpDates.computeEarlyDepartureMinutes("bad", "17:00"))
    }

    @Test
    fun monthHelpersReturnAccurateDayCountsAndShifts() {
        assertEquals(28, ErpDates.daysInMonth("2026-02"))
        assertEquals(29, ErpDates.daysInMonth("2024-02"))
        assertEquals(31, ErpDates.daysInMonth("2026-01"))
        assertEquals(30, ErpDates.daysInMonth("2026-04"))
        assertEquals("2026-01", ErpDates.shiftMonth("2025-12", 1))
        assertEquals("2025-12", ErpDates.shiftMonth("2026-01", -1))
    }

    @Test
    fun rolesStatusesAndAttendanceEnumSafelyDefault() {
        assertEquals(ErpRole.PENDING, ErpRole.fromRaw(null))
        assertEquals(ErpRole.PENDING, ErpRole.fromRaw("UNKNOWN_ROLE"))
        assertEquals(ErpRole.SUPER_ADMIN, ErpRole.fromRaw("SUPER_ADMIN"))
        assertEquals(ErpRole.SUPER_ADMIN, ErpRole.fromRaw("OWNER"))
        assertEquals(ErpRole.TEACHER, ErpRole.fromRaw("TEACHER"))
        assertEquals(ErpRole.TEACHER, ErpRole.fromRaw("TRAINER"))

        assertEquals(AccountStatus.PENDING_APPROVAL, AccountStatus.fromRaw(null))
        assertEquals(AccountStatus.PENDING_APPROVAL, AccountStatus.fromRaw("INVALID"))
        assertEquals(AccountStatus.ACTIVE, AccountStatus.fromRaw("ACTIVE"))

        assertEquals(StaffAttendanceStatus.ABSENT, StaffAttendanceStatus.fromRaw(null))
        assertEquals(StaffAttendanceStatus.ABSENT, StaffAttendanceStatus.fromRaw("NOPE"))
        assertEquals(StaffAttendanceStatus.LATE, StaffAttendanceStatus.fromRaw("LATE"))
        assertEquals("HD", StaffAttendanceStatus.HALF_DAY.shortCode)
    }

    @Test
    fun destinationsRespectRbacBoundaries() {
        assertTrue(ErpRole.SUPER_ADMIN in ErpDestination.SETTINGS.allowedRoles)
        assertTrue(ErpRole.SUPER_ADMIN in ErpDestination.AUDIT_LOGS.allowedRoles)
        assertTrue(ErpRole.HR_MANAGER in ErpDestination.EMPLOYEES.allowedRoles)
        assertTrue(ErpRole.TEACHER in ErpDestination.TEACHER_ATTENDANCE.allowedRoles)
        assertTrue(ErpRole.TEACHER in ErpDestination.LEAVE_MANAGEMENT.allowedRoles)
        assertFalse(ErpRole.TEACHER in ErpDestination.PAYROLL.allowedRoles)
        assertFalse(ErpRole.RECEPTIONIST in ErpDestination.EXPENSES.allowedRoles)
        assertTrue(ErpRole.ACCOUNTANT in ErpDestination.FINANCE.allowedRoles)
        assertTrue(ErpRole.TEACHER in ErpDestination.ATTENDANCE.allowedRoles)
        ErpDestination.entries.forEach { dest ->
            assertFalse("PENDING role must never access ${dest.name}", ErpRole.PENDING in dest.allowedRoles)
        }
    }

    @Test
    fun officialCourseCatalogContainsFourteenCoursesAndEightCategories() {
        val items = OfficialCourseCatalog.items
        assertEquals(14, items.size)
        assertEquals(14, items.map { it.docId }.distinct().size)
        assertEquals(14, items.map { it.code }.distinct().size)
        assertEquals(8, items.map { it.category }.distinct().size)
        assertEquals(20_000_00L, OfficialCourseCatalog.defaultOneMonthPaisa)
        assertEquals(30_000_00L, OfficialCourseCatalog.defaultTwoMonthsPaisa)
        assertEquals(40_000_00L, OfficialCourseCatalog.defaultThreeMonthsPaisa)
    }

    @Test
    fun instituteConstantsMatchOfficialIdentity() {
        assertEquals("PKR", InstituteConstants.CURRENCY_CODE)
        assertEquals("Rs.", InstituteConstants.CURRENCY_SYMBOL)
        assertEquals("Asia/Karachi", InstituteConstants.TIMEZONE_ID)
        assertEquals("dd MMM yyyy", InstituteConstants.DATE_FORMAT_PATTERN)
        assertEquals("0311-7600904", InstituteConstants.PHONE)
        assertEquals("info@itfiinstitute.com", InstituteConstants.EMAIL)
        assertEquals("Shaban Ali", InstituteConstants.OWNER_BOOTSTRAP_NAME)
        assertEquals("09:00", InstituteConstants.DEFAULT_WORK_START_HHMM)
        assertEquals("17:00", InstituteConstants.DEFAULT_WORK_END_HHMM)
        assertEquals(15, InstituteConstants.DEFAULT_GRACE_MINUTES)
    }

    @Test
    fun workingMinutesAndDurationFormatAccurately() {
        assertEquals(480, ErpDates.computeWorkingMinutes("09:00", "17:00"))
        assertEquals(275, ErpDates.computeWorkingMinutes("09:15", "13:50"))
        assertEquals(0, ErpDates.computeWorkingMinutes("17:00", "09:00"))
        assertEquals(0, ErpDates.computeWorkingMinutes("bad", "17:00"))

        assertEquals("—", ErpDates.formatDurationMinutes(0))
        assertEquals("8h", ErpDates.formatDurationMinutes(480))
        assertEquals("4h 35m", ErpDates.formatDurationMinutes(275))
        assertEquals("45m", ErpDates.formatDurationMinutes(45))
    }

    @Test
    fun enumerateIsoDatesHandlesRangesAndCapsAtMaxDays() {
        assertEquals(
            listOf("2026-03-01", "2026-03-02", "2026-03-03"),
            ErpDates.enumerateIsoDates("2026-03-01", "2026-03-03"),
        )
        assertEquals(
            listOf("2026-03-05"),
            ErpDates.enumerateIsoDates("2026-03-05", "2026-03-02"),
        )
        assertEquals(5, ErpDates.enumerateIsoDates("2026-03-01", "2026-03-20", maxDays = 5).size)
    }

    @Test
    fun epochWindowFilterRespectsDayBoundaries() {
        val now = 1_768_435_200_000L
        assertTrue(ErpDates.isEpochInDays(now - 5L * 86_400_000L, 30, nowMillis = now))
        assertTrue(ErpDates.isEpochInDays(now - 30L * 86_400_000L, 30, nowMillis = now))
        assertFalse(ErpDates.isEpochInDays(now - 31L * 86_400_000L, 30, nowMillis = now))
    }

    @Test
    fun academicsCalculatesPercentagesAndGradesCorrectly() {
        assertEquals(95, com.example.core.ErpAcademics.computePercentage(95L, 100L))
        assertEquals(0, com.example.core.ErpAcademics.computePercentage(50L, 0L))
        assertEquals("A+", com.example.core.ErpAcademics.computeGrade(90L, 100L))
        assertEquals("A", com.example.core.ErpAcademics.computeGrade(82L, 100L))
        assertEquals("B", com.example.core.ErpAcademics.computeGrade(72L, 100L))
        assertEquals("C", com.example.core.ErpAcademics.computeGrade(62L, 100L))
        assertEquals("D", com.example.core.ErpAcademics.computeGrade(50L, 100L))
        assertEquals("F", com.example.core.ErpAcademics.computeGrade(49L, 100L))
    }

    @Test
    fun cashbookAndGlobalSearchDestinationsAreConfigured() {
        assertTrue(ErpRole.ACCOUNTANT in ErpDestination.CASHBOOK.allowedRoles)
        assertFalse(ErpRole.TEACHER in ErpDestination.CASHBOOK.allowedRoles)
        assertTrue(ErpRole.TEACHER in ErpDestination.GLOBAL_SEARCH.allowedRoles)
        assertEquals(3, com.example.domain.DashboardDateFilter.entries.size)
    }
}


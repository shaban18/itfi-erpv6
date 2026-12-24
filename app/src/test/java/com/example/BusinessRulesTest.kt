package com.example

import com.example.domain.BusinessRules
import com.example.domain.PaymentMethod
import com.example.domain.PreviewData
import com.example.domain.StaffRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BusinessRulesTest {

    @Test
    fun parsePaisa_handlesDecimalsAndCommas() {
        assertEquals(18_500_00L, BusinessRules.parsePaisa("18,500"))
        assertEquals(12_345_50L, BusinessRules.parsePaisa("Rs. 12345.50"))
        assertNull(BusinessRules.parsePaisa("-100"))
        assertNull(BusinessRules.parsePaisa("invalid"))
    }

    @Test
    fun formatRs_formatsPKRCorrectly() {
        assertEquals("Rs. 18,500", BusinessRules.formatRs(18_500_00L))
        assertEquals("Rs. 18,500.00", BusinessRules.formatRs(18_500_00L, includeDecimals = true))
        assertEquals("-Rs. 500", BusinessRules.formatRs(-500_00L))
    }

    @Test
    fun validatePayment_refusesOverpaymentAndDuplicateReference() {
        val refs = BusinessRules.activePaymentReferences(PreviewData.payments)
        // HBL-8829104 is active
        assertTrue("HBL-8829104" in refs)
        // MCB-3301982 is voided so reference is freed
        assertFalse("MCB-3301982" in refs)

        assertNotNull(
            BusinessRules.validatePayment(
                amountPaisa = 50_000_00L,
                balancePaisa = 10_000_00L,
                method = PaymentMethod.CASH,
                reference = "",
                existingActiveRefs = refs,
            ),
        )
        assertNotNull(
            BusinessRules.validatePayment(
                amountPaisa = 5_000_00L,
                balancePaisa = 10_000_00L,
                method = PaymentMethod.BANK_TRANSFER,
                reference = "HBL-8829104",
                existingActiveRefs = refs,
            ),
        )
        assertNull(
            BusinessRules.validatePayment(
                amountPaisa = 5_000_00L,
                balancePaisa = 10_000_00L,
                method = PaymentMethod.BANK_TRANSFER,
                reference = "MCB-3301982",
                existingActiveRefs = refs,
            ),
        )
    }

    @Test
    fun validateVoidReason_enforcesMinimumLength() {
        assertNotNull(BusinessRules.validateVoidReason("bad"))
        assertNull(BusinessRules.validateVoidReason("Duplicate entry"))
    }

    @Test
    fun receiptRules_validateFormatAndLabels() {
        assertTrue(BusinessRules.isValidReceiptNumber("ITFI-RCP-2026-001482"))
        assertFalse(BusinessRules.isValidReceiptNumber("RCP-123"))
        assertEquals("ORIGINAL", BusinessRules.receiptCopyLabel(0))
        assertEquals("REPRINT #2", BusinessRules.receiptCopyLabel(2))
    }

    @Test
    fun phoneAndStaffRules_enforceValidationAndRbac() {
        assertTrue(BusinessRules.isValidPakistaniPhone("0300-5124890"))
        assertTrue(BusinessRules.isValidPakistaniPhone("+923217412098"))
        assertFalse(BusinessRules.isValidPakistaniPhone("12345"))

        val teacher = PreviewData.staff.first { it.role == StaffRole.TEACHER }
        assertTrue(BusinessRules.canMarkBatch(teacher, teacher.assignedBatchIds.first()))
        assertFalse(BusinessRules.canMarkBatch(teacher, "b5"))
        assertFalse(BusinessRules.canManageStaff(teacher))

        assertNotNull(BusinessRules.validateStaffPassword("short"))
        assertNull(BusinessRules.validateStaffPassword("StrongPass!23"))
    }

    @Test
    fun staffAttendanceTimes_validatesRange() {
        assertNull(BusinessRules.validateStaffTimes("08:30", "17:00"))
        assertNotNull(BusinessRules.validateStaffTimes("17:00", "08:30"))
        assertNotNull(BusinessRules.validateStaffTimes("9:30", "17:00"))
    }
}

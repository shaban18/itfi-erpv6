package com.example.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

/**
 * Core ITFI Institute business rules enforced strictly without floating-point currency math.
 * Matches the institute's 11 accounting, validation, attendance, and RBAC rules.
 */
object BusinessRules {

    private val receiptRegex = Regex("^ITFI-RCP-\\d{4}-\\d{6}$")
    private val pkPhoneRegex = Regex("^(?:\\+92|0)3\\d{2}[-\\s]?\\d{7}$")
    private val timeRegex = Regex("^([01]\\d|2[0-3]):([0-5]\\d)$")

    /** Parses a PKR rupee decimal string into whole paisa (1 PKR = 100 paisa). */
    fun parsePaisa(input: String): Long? {
        val cleaned = input.trim().replace(",", "").removePrefix("Rs.").removePrefix("PKR").trim()
        if (cleaned.isEmpty()) return null
        return try {
            val bd = BigDecimal(cleaned)
            if (bd.signum() < 0) return null
            bd.multiply(BigDecimal(100))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
        } catch (_: Exception) {
            null
        }
    }

    /** Formats whole paisa as PKR display string, e.g., `Rs. 18,500`. */
    fun formatRs(paisa: Long, includeDecimals: Boolean = false): String {
        val isNegative = paisa < 0
        val absPaisa = kotlin.math.abs(paisa)
        val rupees = absPaisa / 100L
        val remainder = absPaisa % 100L
        val formatter = NumberFormat.getIntegerInstance(Locale.US)
        val formattedRupees = formatter.format(rupees)
        val sign = if (isNegative) "-" else ""
        return if (includeDecimals || remainder != 0L) {
            "${sign}Rs. $formattedRupees.${remainder.toString().padStart(2, '0')}"
        } else {
            "${sign}Rs. $formattedRupees"
        }
    }

    /** Compact PKR formatting for chart axes and tight metric tiles, e.g., `185k`. */
    fun formatRsCompact(paisa: Long): String {
        val rupees = paisa / 100.0
        return when {
            kotlin.math.abs(rupees) >= 1_000_000 ->
                String.format(Locale.US, "Rs. %.1fM", rupees / 1_000_000.0)
            kotlin.math.abs(rupees) >= 1_000 ->
                String.format(Locale.US, "Rs. %.0fk", rupees / 1_000.0)
            else -> formatRs(paisa)
        }
    }

    /** Rule 2: Balance = net fee - active payments. */
    fun computeBalancePaisa(agreedFeePaisa: Long, discountPaisa: Long, activePaidPaisa: Long): Long {
        val netFee = (agreedFeePaisa - discountPaisa).coerceAtLeast(0L)
        return (netFee - activePaidPaisa).coerceAtLeast(0L)
    }

    /** Rule 3: Bank/online payment methods require a unique reference across active payments. */
    fun activePaymentReferences(payments: List<PaymentRecord>): Set<String> =
        payments.asSequence()
            .filter { it.status == PaymentStatus.ACTIVE }
            .mapNotNull { it.referenceNumber?.trim()?.uppercase(Locale.US) }
            .filter { it.isNotEmpty() }
            .toSet()

    fun validatePayment(
        amountPaisa: Long?,
        balancePaisa: Long,
        method: PaymentMethod,
        reference: String,
        existingActiveRefs: Set<String>,
    ): String? {
        if (amountPaisa == null || amountPaisa <= 0L) {
            return "Enter a valid positive amount in PKR."
        }
        if (amountPaisa > balancePaisa) {
            return "Overpayment refused. Maximum payable balance is ${formatRs(balancePaisa)}."
        }
        val normalizedRef = reference.trim().uppercase(Locale.US)
        if (method.requiresReference) {
            if (normalizedRef.length < 4) {
                return "${method.label} requires a valid transaction reference (4+ chars)."
            }
            if (normalizedRef in existingActiveRefs) {
                return "Reference $normalizedRef is already used by an active payment."
            }
        }
        return null
    }

    /** Rule 4: Financial records are never deleted; voiding requires a reason >= 5 characters. */
    fun validateVoidReason(reason: String): String? {
        val trimmed = reason.trim()
        return if (trimmed.length < 5) {
            "Void reason must be at least 5 characters for audit compliance."
        } else {
            null
        }
    }

    /** Rule 5: Server-issued receipt number pattern & ORIGINAL/REPRINT stamp. */
    fun isValidReceiptNumber(number: String): Boolean = receiptRegex.matches(number.trim())

    fun receiptCopyLabel(printCount: Int): String =
        if (printCount <= 0) "ORIGINAL" else "REPRINT #$printCount"

    /** Rule 7: Pakistani mobile validation (03XX-XXXXXXX or +923XXXXXXXXX). */
    fun isValidPakistaniPhone(phone: String): Boolean = pkPhoneRegex.matches(phone.trim())

    /** Rule 8: Teachers can only mark attendance for assigned batches. */
    fun canMarkBatch(user: StaffMember, batchId: String): Boolean =
        when (user.role) {
            StaffRole.SUPER_ADMIN, StaffRole.ADMIN, StaffRole.ATTENDANCE_OFFICER -> true
            StaffRole.TEACHER -> batchId in user.assignedBatchIds
            StaffRole.ACCOUNTANT, StaffRole.RECEPTIONIST -> false
        }

    /** Rule 9: Only admins manage staff; password must be >= 10 chars. */
    fun canManageStaff(user: StaffMember): Boolean =
        user.role == StaffRole.SUPER_ADMIN || user.role == StaffRole.ADMIN

    fun validateStaffPassword(password: String): String? =
        if (password.length < 10) "Password must be at least 10 characters." else null

    /** Rule 10: Validate staff attendance HH:mm range. */
    fun validateStaffTimes(checkIn: String, checkOut: String): String? {
        if (!timeRegex.matches(checkIn.trim())) return "Check-in must use HH:mm (24h) format."
        if (checkOut.isNotBlank() && !timeRegex.matches(checkOut.trim())) {
            return "Check-out must use HH:mm (24h) format."
        }
        if (checkOut.isNotBlank() && checkOut.trim() < checkIn.trim()) {
            return "Check-out time cannot be earlier than check-in time."
        }
        return null
    }

    /** Rule 11: Collections = sum of active payments; Net Cash = collections - active expenses. */
    fun computeTotals(
        payments: List<PaymentRecord>,
        expenses: List<ExpenseRecord>,
    ): Pair<Long, Long> {
        val activeCollections = payments
            .filter { it.status == PaymentStatus.ACTIVE }
            .sumOf { it.amountPaisa }
        val activeExpenses = expenses
            .filter { !it.voided }
            .sumOf { it.amountPaisa }
        return activeCollections to activeExpenses
    }
}

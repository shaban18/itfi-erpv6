package com.example.core

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Authoritative institutional configuration defaults for ITFI Institute of Computer & Languages.
 * Editable values live in Firestore `/settings/institute_profile`.
 */
object InstituteConstants {
    const val INSTITUTE_NAME = "ITFI Institute of Computer & Languages"
    const val SHORT_NAME = "ITFI Institute"
    const val TAGLINE = "Empowering Minds Through Technology & Language"
    const val ADDRESS = "Aziz Plaza, 2nd Floor, Main GT Road, Kharian, Pakistan"
    const val PHONE = "0311-7600904"
    const val EMAIL = "info@itfiinstitute.com"
    const val WEBSITE = "https://itfiinstitute.com/"
    const val CURRENCY_CODE = "PKR"
    const val CURRENCY_SYMBOL = "Rs."
    const val TIMEZONE_ID = "Asia/Karachi"
    const val DATE_FORMAT_PATTERN = "dd MMM yyyy"
    const val LOCALE_LANGUAGE = "en"
    const val LOCALE_COUNTRY = "PK"
    const val SETTINGS_DOC_ID = "institute_profile"
    const val DEFAULT_ATTENDANCE_WARNING_PCT = 75
    const val DEFAULT_AUSBILDUNG_YEAR = 2026
    const val DEFAULT_WORK_START_HHMM = "09:00"
    const val DEFAULT_WORK_END_HHMM = "17:00"
    const val DEFAULT_GRACE_MINUTES = 15
    const val OWNER_BOOTSTRAP_EMAIL = "shaban635227@gmail.com"
    const val OWNER_BOOTSTRAP_NAME = "Shaban Ali"
}

object ErpMoney {
    fun parsePaisa(raw: String): Long? {
        val cleaned = raw.trim()
            .replace(",", "")
            .removePrefix("Rs.")
            .removePrefix("PKR")
            .trim()
        if (cleaned.isEmpty()) return null
        return try {
            val bd = BigDecimal(cleaned)
            if (bd.signum() < 0) null
            else bd.multiply(BigDecimal(100))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
        } catch (_: Exception) {
            null
        }
    }

    fun formatRs(paisa: Long, showDecimals: Boolean = false): String {
        val negative = paisa < 0L
        val abs = kotlin.math.abs(paisa)
        val rupees = abs / 100L
        val rem = abs % 100L
        val fmt = NumberFormat.getIntegerInstance(Locale.US).format(rupees)
        val sign = if (negative) "-" else ""
        return if (showDecimals || rem != 0L) {
            "$sign${InstituteConstants.CURRENCY_SYMBOL} $fmt.${rem.toString().padStart(2, '0')}"
        } else {
            "$sign${InstituteConstants.CURRENCY_SYMBOL} $fmt"
        }
    }
}

object ErpDates {
    val karachiTz: TimeZone = TimeZone.getTimeZone(InstituteConstants.TIMEZONE_ID)
    private val pkLocale: Locale = Locale.Builder()
        .setLanguage(InstituteConstants.LOCALE_LANGUAGE)
        .setRegion(InstituteConstants.LOCALE_COUNTRY)
        .build()

    fun formatDisplayDate(epochMillis: Long): String {
        val sdf = SimpleDateFormat(InstituteConstants.DATE_FORMAT_PATTERN, pkLocale)
        sdf.timeZone = karachiTz
        return sdf.format(Date(epochMillis))
    }

    fun formatDisplayDateTime(epochMillis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", pkLocale)
        sdf.timeZone = karachiTz
        return sdf.format(Date(epochMillis))
    }

    fun formatIsoDate(epochMillis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = karachiTz
        return sdf.format(Date(epochMillis))
    }

    fun formatCompactDateKey(isoDate: String): String = isoDate.replace("-", "")

    fun formatTimeHHmm(epochMillis: Long): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.US)
        sdf.timeZone = karachiTz
        return sdf.format(Date(epochMillis))
    }

    fun formatMonthKey(epochMillis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
        sdf.timeZone = karachiTz
        return sdf.format(Date(epochMillis))
    }

    fun formatMonthLabel(monthKey: String): String {
        return try {
            val parser = SimpleDateFormat("yyyy-MM", Locale.US).apply { timeZone = karachiTz }
            val date = parser.parse(monthKey) ?: return monthKey
            SimpleDateFormat("MMMM yyyy", pkLocale).apply { timeZone = karachiTz }.format(date)
        } catch (_: Exception) {
            monthKey
        }
    }

    fun todayIso(): String = formatIsoDate(System.currentTimeMillis())

    fun todayDisplay(): String = formatDisplayDate(System.currentTimeMillis())

    fun nowTimeHHmm(): String = formatTimeHHmm(System.currentTimeMillis())

    fun currentMonthKey(): String = formatMonthKey(System.currentTimeMillis())

    fun shiftMonth(monthKey: String, deltaMonths: Int): String {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM", Locale.US).apply { timeZone = karachiTz }
            val cal = Calendar.getInstance(karachiTz)
            cal.time = sdf.parse(monthKey) ?: Date()
            cal.add(Calendar.MONTH, deltaMonths)
            sdf.format(cal.time)
        } catch (_: Exception) {
            currentMonthKey()
        }
    }

    fun daysInMonth(monthKey: String): Int {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM", Locale.US).apply { timeZone = karachiTz }
            val cal = Calendar.getInstance(karachiTz)
            cal.time = sdf.parse(monthKey) ?: Date()
            cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        } catch (_: Exception) {
            30
        }
    }

    fun parseMinutesOfDay(hhmm: String): Int? {
        val parts = hhmm.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    fun computeLateMinutes(
        checkInHHmm: String,
        workStartHHmm: String = InstituteConstants.DEFAULT_WORK_START_HHMM,
        graceMinutes: Int = InstituteConstants.DEFAULT_GRACE_MINUTES,
    ): Int {
        val inMin = parseMinutesOfDay(checkInHHmm) ?: return 0
        val startMin = parseMinutesOfDay(workStartHHmm) ?: return 0
        val threshold = startMin + graceMinutes.coerceAtLeast(0)
        return (inMin - threshold).coerceAtLeast(0)
    }

    fun computeEarlyDepartureMinutes(
        checkOutHHmm: String,
        workEndHHmm: String = InstituteConstants.DEFAULT_WORK_END_HHMM,
    ): Int {
        val outMin = parseMinutesOfDay(checkOutHHmm) ?: return 0
        val endMin = parseMinutesOfDay(workEndHHmm) ?: return 0
        return (endMin - outMin).coerceAtLeast(0)
    }

    fun computeWorkingMinutes(checkInHHmm: String, checkOutHHmm: String): Int {
        val inMin = parseMinutesOfDay(checkInHHmm) ?: return 0
        val outMin = parseMinutesOfDay(checkOutHHmm) ?: return 0
        return (outMin - inMin).coerceAtLeast(0)
    }

    fun formatDurationMinutes(minutes: Int): String {
        if (minutes <= 0) return "—"
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
    }

    /** Enumerates ISO dates (`yyyy-MM-dd`) inclusive, capped at [maxDays] to prevent accidental huge batches. */
    fun enumerateIsoDates(startIso: String, endIso: String, maxDays: Int = 31): List<String> {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = karachiTz
                isLenient = false
            }
            val start = sdf.parse(startIso.trim()) ?: return emptyList()
            val end = sdf.parse(endIso.trim().ifBlank { startIso.trim() }) ?: start
            if (end.before(start)) return listOf(startIso.trim())
            val cal = Calendar.getInstance(karachiTz).apply { time = start }
            val results = mutableListOf<String>()
            while (!cal.time.after(end) && results.size < maxDays) {
                results.add(sdf.format(cal.time))
                cal.add(Calendar.DAY_OF_MONTH, 1)
            }
            results
        } catch (_: Exception) {
            listOf(startIso.trim())
        }
    }

    fun isEpochInDays(epochMillis: Long, days: Int, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val cutoff = nowMillis - days * 86_400_000L
        return epochMillis >= cutoff
    }
}

object ErpAcademics {
    fun computePercentage(obtained: Long, total: Long): Int {
        if (total <= 0L) return 0
        return ((obtained.coerceIn(0L, total) * 100L) / total).toInt()
    }

    fun computeGrade(obtained: Long, total: Long): String {
        val pct = computePercentage(obtained, total)
        return when {
            pct >= 90 -> "A+"
            pct >= 80 -> "A"
            pct >= 70 -> "B"
            pct >= 60 -> "C"
            pct >= 50 -> "D"
            else -> "F"
        }
    }
}


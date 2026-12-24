package com.example.data.local

import androidx.room.withTransaction
import com.example.core.ErpDates
import com.example.core.ErpMoney
import com.example.core.InstituteConstants
import com.example.domain.BackupPreviewSummary
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

/**
 * Full-fidelity versioned (v2) JSON backup/restore & CSV export utility for ITFI Institute ERP.
 * - Backward-compatible with v1 backup JSON files.
 * - Exports ALL Room v3 tables including academic, HR, exams, audit logs, double-entry ledger, and assets.
 * - Embeds & verifies SHA-256 integrity checksum on payload before safe transactional restoration.
 * - Uses Android Storage Access Framework URIs (zero broad storage permissions).
 */
object ErpBackupManager {
    private const val BACKUP_SCHEMA_VERSION = 2

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    suspend fun exportToJson(db: ItfiLocalDatabase): String {
        val dao = db.dataDao()
        val entDao = db.enterpriseDao()
        val data = JSONObject()

        dao.getSettings(InstituteConstants.SETTINGS_DOC_ID)?.let { s ->
            data.put(
                "settings",
                JSONObject()
                    .put("id", s.id).put("instituteName", s.instituteName).put("tagline", s.tagline)
                    .put("address", s.address).put("phone", s.phone).put("email", s.email)
                    .put("website", s.website).put("currencyCode", s.currencyCode).put("currencySymbol", s.currencySymbol)
                    .put("timezone", s.timezone).put("dateFormat", s.dateFormat)
                    .put("attendanceWarningThreshold", s.attendanceWarningThreshold)
                    .put("ausbildungProgramYear", s.ausbildungProgramYear)
                    .put("workStartHHmm", s.workStartHHmm).put("workEndHHmm", s.workEndHHmm)
                    .put("lateGraceMinutes", s.lateGraceMinutes).put("updatedAtMs", s.updatedAtMs),
            )
        }

        // Core v2 tables
        data.put("courses", JSONArray().apply {
            dao.getAllCourses().forEach {
                put(JSONObject().put("id", it.id).put("code", it.code).put("name", it.name)
                    .put("category", it.category).put("description", it.description).put("status", it.status)
                    .put("feeOneMonthPaisa", it.feeOneMonthPaisa).put("feeTwoMonthsPaisa", it.feeTwoMonthsPaisa)
                    .put("feeThreeMonthsPaisa", it.feeThreeMonthsPaisa).put("createdByUid", it.createdByUid)
                    .put("createdAtMs", it.createdAtMs).put("updatedAtMs", it.updatedAtMs))
            }
        })
        data.put("students", JSONArray().apply {
            dao.getAllStudents().forEach {
                put(JSONObject().put("id", it.id).put("studentCode", it.studentCode).put("fullName", it.fullName)
                    .put("fatherName", it.fatherName).put("phone", it.phone).put("whatsapp", it.whatsapp)
                    .put("city", it.city).put("courseName", it.courseName).put("batchName", it.batchName)
                    .put("feeAgreedPaisa", it.feeAgreedPaisa).put("feePaidPaisa", it.feePaidPaisa)
                    .put("status", it.status).put("createdByUid", it.createdByUid)
                    .put("createdAtMs", it.createdAtMs).put("updatedAtMs", it.updatedAtMs))
            }
        })
        data.put("enquiries", JSONArray().apply {
            dao.getAllEnquiries().forEach {
                put(JSONObject().put("id", it.id).put("applicantName", it.applicantName).put("phone", it.phone)
                    .put("interestedCourse", it.interestedCourse).put("source", it.source).put("status", it.status)
                    .put("notes", it.notes).put("createdByUid", it.createdByUid)
                    .put("createdAtMs", it.createdAtMs).put("updatedAtMs", it.updatedAtMs))
            }
        })
        data.put("batches", JSONArray().apply {
            dao.getAllBatches().forEach {
                put(JSONObject().put("id", it.id).put("code", it.code).put("name", it.name)
                    .put("courseId", it.courseId).put("courseName", it.courseName).put("trainerUid", it.trainerUid)
                    .put("trainerName", it.trainerName).put("scheduleText", it.scheduleText)
                    .put("classroom", it.classroom).put("capacity", it.capacity).put("enrolledCount", it.enrolledCount)
                    .put("status", it.status).put("createdByUid", it.createdByUid)
                    .put("createdAtMs", it.createdAtMs).put("updatedAtMs", it.updatedAtMs))
            }
        })
        data.put("employees", JSONArray().apply {
            dao.getAllEmployees().forEach {
                put(JSONObject().put("id", it.id).put("employeeCode", it.employeeCode).put("fullName", it.fullName)
                    .put("email", it.email).put("phone", it.phone).put("role", it.role)
                    .put("department", it.department).put("designation", it.designation)
                    .put("qualification", it.qualification).put("joiningDate", it.joiningDate)
                    .put("linkedAuthUid", it.linkedAuthUid).put("assignedCourses", it.assignedCourses)
                    .put("assignedBatches", it.assignedBatches).put("monthlySalaryPaisa", it.monthlySalaryPaisa)
                    .put("employmentStatus", it.employmentStatus).put("createdByUid", it.createdByUid)
                    .put("createdAtMs", it.createdAtMs).put("updatedAtMs", it.updatedAtMs))
            }
        })
        data.put("staffAttendance", JSONArray().apply {
            dao.getAllStaffAttendance().forEach {
                put(JSONObject().put("id", it.id).put("employeeId", it.employeeId).put("employeeName", it.employeeName)
                    .put("employeeCode", it.employeeCode).put("department", it.department).put("role", it.role)
                    .put("authUid", it.authUid).put("attendanceDate", it.attendanceDate).put("monthKey", it.monthKey)
                    .put("status", it.status).put("checkInTime", it.checkInTime).put("checkOutTime", it.checkOutTime)
                    .put("lateMinutes", it.lateMinutes).put("earlyDepartureMinutes", it.earlyDepartureMinutes)
                    .put("workingMinutes", it.workingMinutes).put("markedByUid", it.markedByUid)
                    .put("remarks", it.remarks).put("correctionReason", it.correctionReason)
                    .put("correctionCount", it.correctionCount).put("createdAtMs", it.createdAtMs).put("updatedAtMs", it.updatedAtMs))
            }
        })
        data.put("leaves", JSONArray().apply {
            dao.getAllLeaves().forEach {
                put(JSONObject().put("id", it.id).put("employeeId", it.employeeId).put("employeeName", it.employeeName)
                    .put("authUid", it.authUid).put("department", it.department).put("leaveType", it.leaveType)
                    .put("startDate", it.startDate).put("endDate", it.endDate).put("reason", it.reason)
                    .put("status", it.status).put("reviewedByUid", it.reviewedByUid).put("reviewRemarks", it.reviewRemarks)
                    .put("createdAtMs", it.createdAtMs).put("updatedAtMs", it.updatedAtMs))
            }
        })
        data.put("studentAttendance", JSONArray().apply {
            dao.getAllStudentAttendance().forEach {
                put(JSONObject().put("id", it.id).put("studentId", it.studentId).put("studentName", it.studentName)
                    .put("batchId", it.batchId).put("attendanceDate", it.attendanceDate).put("sessionKey", it.sessionKey)
                    .put("status", it.status).put("markedByUid", it.markedByUid).put("remarks", it.remarks)
                    .put("createdAtMs", it.createdAtMs).put("updatedAtMs", it.updatedAtMs))
            }
        })
        data.put("payments", JSONArray().apply {
            dao.getAllPayments().forEach {
                put(JSONObject().put("id", it.id).put("receiptNumber", it.receiptNumber).put("enrollmentId", it.enrollmentId)
                    .put("studentId", it.studentId).put("studentName", it.studentName).put("amountPaisa", it.amountPaisa)
                    .put("method", it.method).put("reference", it.reference).put("verificationStatus", it.verificationStatus)
                    .put("recordedByUid", it.recordedByUid).put("verifiedByUid", it.verifiedByUid)
                    .put("reversalReason", it.reversalReason).put("createdAtMs", it.createdAtMs).put("updatedAtMs", it.updatedAtMs))
            }
        })
        data.put("expenses", JSONArray().apply {
            dao.getAllExpenses().forEach {
                put(JSONObject().put("id", it.id).put("voucherNumber", it.voucherNumber).put("category", it.category)
                    .put("description", it.description).put("amountPaisa", it.amountPaisa).put("method", it.method)
                    .put("recipient", it.recipient).put("recordedByUid", it.recordedByUid).put("status", it.status)
                    .put("reversalReason", it.reversalReason).put("createdAtMs", it.createdAtMs).put("updatedAtMs", it.updatedAtMs))
            }
        })
        data.put("payroll", JSONArray().apply {
            dao.getAllPayroll().forEach {
                put(JSONObject().put("id", it.id).put("employeeId", it.employeeId).put("employeeName", it.employeeName)
                    .put("monthKey", it.monthKey).put("basicSalaryPaisa", it.basicSalaryPaisa)
                    .put("allowancePaisa", it.allowancePaisa).put("deductionPaisa", it.deductionPaisa)
                    .put("netSalaryPaisa", it.netSalaryPaisa).put("status", it.status).put("paymentDate", it.paymentDate)
                    .put("recordedByUid", it.recordedByUid).put("createdAtMs", it.createdAtMs).put("updatedAtMs", it.updatedAtMs))
            }
        })
        data.put("exams", JSONArray().apply {
            dao.getAllExams().forEach {
                put(JSONObject().put("id", it.id).put("title", it.title).put("courseName", it.courseName)
                    .put("batchName", it.batchName).put("examDate", it.examDate).put("totalMarks", it.totalMarks)
                    .put("status", it.status).put("createdByUid", it.createdByUid).put("createdAtMs", it.createdAtMs))
            }
        })
        data.put("examResults", JSONArray().apply {
            dao.getAllExamResults().forEach {
                put(JSONObject().put("id", it.id).put("examId", it.examId).put("examTitle", it.examTitle)
                    .put("studentId", it.studentId).put("studentName", it.studentName)
                    .put("obtainedMarks", it.obtainedMarks).put("totalMarks", it.totalMarks)
                    .put("percentage", it.percentage).put("grade", it.grade).put("remarks", it.remarks)
                    .put("recordedByUid", it.recordedByUid).put("createdAtMs", it.createdAtMs).put("updatedAtMs", it.updatedAtMs))
            }
        })
        data.put("certificates", JSONArray().apply {
            dao.getAllCertificates().forEach {
                put(JSONObject().put("id", it.id).put("certificateNumber", it.certificateNumber)
                    .put("studentName", it.studentName).put("courseName", it.courseName).put("grade", it.grade)
                    .put("issuedDate", it.issuedDate).put("status", it.status)
                    .put("issuedByUid", it.issuedByUid).put("createdAtMs", it.createdAtMs))
            }
        })
        data.put("ausbildung", JSONArray().apply {
            dao.getAllAusbildung().forEach {
                put(JSONObject().put("id", it.id).put("candidateName", it.candidateName).put("phone", it.phone)
                    .put("targetTrade", it.targetTrade).put("germanLevel", it.germanLevel).put("stage", it.stage)
                    .put("createdByUid", it.createdByUid).put("createdAtMs", it.createdAtMs).put("updatedAtMs", it.updatedAtMs))
            }
        })
        data.put("notifications", JSONArray().apply {
            dao.getAllNotifications().forEach {
                put(JSONObject().put("id", it.id).put("title", it.title).put("message", it.message)
                    .put("category", it.category).put("createdByUid", it.createdByUid).put("createdAtMs", it.createdAtMs))
            }
        })
        data.put("auditLogs", JSONArray().apply {
            dao.getAllAuditLogs().forEach {
                put(JSONObject().put("id", it.id).put("actorUid", it.actorUid).put("actorEmail", it.actorEmail)
                    .put("action", it.action).put("module", it.module).put("recordId", it.recordId)
                    .put("reason", it.reason).put("createdAtMs", it.createdAtMs))
            }
        })

        // Enterprise v3 tables (Financial Engine + Modules)
        data.put("chartOfAccounts", JSONArray().apply {
            entDao.getAllChartOfAccounts().forEach {
                put(JSONObject().put("code", it.code).put("name", it.name).put("accountType", it.accountType)
                    .put("normalBalance", it.normalBalance).put("isSystemAccount", it.isSystemAccount).put("isActive", it.isActive))
            }
        })
        data.put("feePlans", JSONArray().apply {
            entDao.getAllFeePlans().forEach {
                put(JSONObject().put("id", it.id).put("code", it.code).put("name", it.name)
                    .put("courseName", it.courseName).put("durationMonths", it.durationMonths)
                    .put("totalFeePaisa", it.totalFeePaisa).put("installmentCount", it.installmentCount)
                    .put("status", it.status).put("createdAtMs", it.createdAtMs))
            }
        })
        data.put("invoices", JSONArray().apply {
            entDao.getAllInvoices().forEach {
                put(JSONObject().put("id", it.id).put("invoiceNumber", it.invoiceNumber).put("studentId", it.studentId)
                    .put("studentName", it.studentName).put("courseName", it.courseName).put("feePlanId", it.feePlanId)
                    .put("subtotalPaisa", it.subtotalPaisa).put("discountPaisa", it.discountPaisa)
                    .put("totalPaisa", it.totalPaisa).put("paidPaisa", it.paidPaisa).put("dueDate", it.dueDate)
                    .put("status", it.status).put("createdByUid", it.createdByUid)
                    .put("createdAtMs", it.createdAtMs).put("updatedAtMs", it.updatedAtMs))
            }
        })
        data.put("installments", JSONArray().apply {
            entDao.getAllInstallments().forEach {
                put(JSONObject().put("id", it.id).put("invoiceId", it.invoiceId)
                    .put("installmentNumber", it.installmentNumber).put("dueDate", it.dueDate)
                    .put("amountPaisa", it.amountPaisa).put("paidPaisa", it.paidPaisa).put("status", it.status))
            }
        })
        data.put("discounts", JSONArray().apply {
            entDao.getAllDiscounts().forEach {
                put(JSONObject().put("id", it.id).put("studentId", it.studentId).put("studentName", it.studentName)
                    .put("invoiceId", it.invoiceId).put("kind", it.kind).put("reason", it.reason)
                    .put("amountPaisa", it.amountPaisa).put("approvedByUid", it.approvedByUid)
                    .put("status", it.status).put("createdAtMs", it.createdAtMs))
            }
        })
        data.put("paymentAllocations", JSONArray().apply {
            entDao.getAllPaymentAllocations().forEach {
                put(JSONObject().put("id", it.id).put("paymentId", it.paymentId).put("invoiceId", it.invoiceId)
                    .put("installmentId", it.installmentId).put("allocatedPaisa", it.allocatedPaisa).put("createdAtMs", it.createdAtMs))
            }
        })
        data.put("refunds", JSONArray().apply {
            entDao.getAllRefunds().forEach {
                put(JSONObject().put("id", it.id).put("paymentId", it.paymentId).put("studentId", it.studentId)
                    .put("studentName", it.studentName).put("amountPaisa", it.amountPaisa).put("reason", it.reason)
                    .put("status", it.status).put("createdByUid", it.createdByUid).put("createdAtMs", it.createdAtMs))
            }
        })
        data.put("journalEntries", JSONArray().apply {
            entDao.getAllJournalEntries().forEach {
                put(JSONObject().put("id", it.id).put("entryNumber", it.entryNumber).put("entryDate", it.entryDate)
                    .put("referenceType", it.referenceType).put("referenceId", it.referenceId)
                    .put("description", it.description).put("totalDebitPaisa", it.totalDebitPaisa)
                    .put("totalCreditPaisa", it.totalCreditPaisa).put("status", it.status)
                    .put("createdByUid", it.createdByUid).put("createdAtMs", it.createdAtMs))
            }
        })
        data.put("journalLines", JSONArray().apply {
            entDao.getAllJournalLines().forEach {
                put(JSONObject().put("id", it.id).put("journalEntryId", it.journalEntryId)
                    .put("accountCode", it.accountCode).put("accountName", it.accountName)
                    .put("debitPaisa", it.debitPaisa).put("creditPaisa", it.creditPaisa).put("memo", it.memo))
            }
        })
        data.put("academicSessions", JSONArray().apply {
            entDao.getAllAcademicSessions().forEach {
                put(JSONObject().put("id", it.id).put("code", it.code).put("name", it.name)
                    .put("startDate", it.startDate).put("endDate", it.endDate).put("status", it.status)
                    .put("isCurrent", it.isCurrent).put("createdAtMs", it.createdAtMs).put("updatedAtMs", it.updatedAtMs))
            }
        })
        data.put("germanProgress", JSONArray().apply {
            entDao.getAllGermanProgress().forEach {
                put(JSONObject().put("id", it.id).put("studentId", it.studentId).put("studentName", it.studentName)
                    .put("cefrLevel", it.cefrLevel).put("examTrack", it.examTrack)
                    .put("listeningScore", it.listeningScore).put("readingScore", it.readingScore)
                    .put("writingScore", it.writingScore).put("speakingScore", it.speakingScore)
                    .put("mockExamDate", it.mockExamDate).put("status", it.status).put("remarks", it.remarks)
                    .put("updatedAtMs", it.updatedAtMs))
            }
        })
        data.put("documents", JSONArray().apply {
            entDao.getAllDocuments().forEach {
                put(JSONObject().put("id", it.id).put("title", it.title).put("ownerType", it.ownerType)
                    .put("ownerId", it.ownerId).put("ownerName", it.ownerName).put("fileName", it.fileName)
                    .put("mimeType", it.mimeType).put("sizeBytes", it.sizeBytes).put("localUri", it.localUri)
                    .put("storagePath", it.storagePath).put("syncStatus", it.syncStatus)
                    .put("uploadedByUid", it.uploadedByUid).put("createdAtMs", it.createdAtMs))
            }
        })
        data.put("inventoryAssets", JSONArray().apply {
            entDao.getAllAssets().forEach {
                put(JSONObject().put("id", it.id).put("assetTag", it.assetTag).put("name", it.name)
                    .put("category", it.category).put("quantity", it.quantity).put("condition", it.condition)
                    .put("location", it.location).put("assignedTo", it.assignedTo)
                    .put("purchaseCostPaisa", it.purchaseCostPaisa).put("purchaseDate", it.purchaseDate)
                    .put("remarks", it.remarks).put("updatedAtMs", it.updatedAtMs))
            }
        })

        val payloadString = data.toString()
        val envelope = JSONObject()
            .put("app", InstituteConstants.INSTITUTE_NAME)
            .put("schemaVersion", BACKUP_SCHEMA_VERSION)
            .put("exportedAtMs", System.currentTimeMillis())
            .put("exportedAt", ErpDates.formatDisplayDateTime(System.currentTimeMillis()))
            .put("sha256", sha256Hex(payloadString))
            .put("payload", payloadString)
        return envelope.toString(2)
    }

    /** Unwraps v2 envelope (verifying SHA-256) or falls back cleanly to v1 root format. */
    private fun extractPayloadAndChecksum(rawJson: String): Triple<Int, JSONObject, Boolean?> {
        val root = JSONObject(rawJson)
        require(root.has("schemaVersion")) { "Invalid ITFI backup file." }
        val version = root.getInt("schemaVersion")
        return if (version >= 2 && root.has("payload")) {
            val payloadStr = root.getString("payload")
            val expectedHash = root.optString("sha256")
            val checksumValid = if (expectedHash.isNotBlank()) sha256Hex(payloadStr) == expectedHash else null
            Triple(version, JSONObject(payloadStr), checksumValid)
        } else {
            Triple(version, root, null)
        }
    }

    fun previewBackup(rawJson: String): Result<BackupPreviewSummary> = runCatching {
        val root = JSONObject(rawJson)
        val (version, data, checksumValid) = extractPayloadAndChecksum(rawJson)
        val warnings = mutableListOf<String>()
        if (checksumValid == false) warnings.add("Integrity checksum mismatch — file may be modified or corrupted.")

        val counts = linkedMapOf<String, Int>()
        fun countArr(key: String) {
            data.optJSONArray(key)?.let { if (it.length() > 0) counts[key] = it.length() }
        }
        if (data.has("settings")) counts["settings"] = 1
        listOf(
            "courses", "students", "enquiries", "batches", "employees", "staffAttendance",
            "leaves", "studentAttendance", "payments", "expenses", "payroll", "exams",
            "examResults", "certificates", "ausbildung", "notifications", "auditLogs",
            "chartOfAccounts", "feePlans", "invoices", "installments", "discounts",
            "paymentAllocations", "refunds", "journalEntries", "journalLines",
            "academicSessions", "germanProgress", "documents", "inventoryAssets",
        ).forEach(::countArr)

        // Referential check: balanced journals
        data.optJSONArray("journalEntries")?.let { arr ->
            for (i in 0 until arr.length()) {
                val je = arr.getJSONObject(i)
                if (je.optLong("totalDebitPaisa") != je.optLong("totalCreditPaisa")) {
                    warnings.add("Unbalanced journal entry detected: ${je.optString("entryNumber")}")
                }
            }
        }

        BackupPreviewSummary(
            schemaVersion = version,
            exportedAt = root.optString("exportedAt", "Unknown"),
            checksumValid = checksumValid,
            totalRecords = counts.values.sum(),
            tableCounts = counts,
            integrityWarnings = warnings,
        )
    }

    suspend fun importFromJson(db: ItfiLocalDatabase, rawJson: String): Result<Int> = runCatching {
        val (_, data, checksumValid) = extractPayloadAndChecksum(rawJson)
        require(checksumValid != false) { "Backup integrity check (SHA-256) failed. Restore aborted." }

        val dao = db.dataDao()
        val entDao = db.enterpriseDao()
        var count = 0
        db.withTransaction {
            data.optJSONObject("settings")?.let { o ->
                dao.upsertSettings(
                    InstituteSettingsEntity(
                        id = o.optString("id", InstituteConstants.SETTINGS_DOC_ID),
                        instituteName = o.optString("instituteName", InstituteConstants.INSTITUTE_NAME),
                        tagline = o.optString("tagline", InstituteConstants.TAGLINE),
                        address = o.optString("address", InstituteConstants.ADDRESS),
                        phone = o.optString("phone", InstituteConstants.PHONE),
                        email = o.optString("email", InstituteConstants.EMAIL),
                        website = o.optString("website", InstituteConstants.WEBSITE),
                        currencyCode = o.optString("currencyCode", InstituteConstants.CURRENCY_CODE),
                        currencySymbol = o.optString("currencySymbol", InstituteConstants.CURRENCY_SYMBOL),
                        timezone = o.optString("timezone", InstituteConstants.TIMEZONE_ID),
                        dateFormat = o.optString("dateFormat", InstituteConstants.DATE_FORMAT_PATTERN),
                        attendanceWarningThreshold = o.optLong("attendanceWarningThreshold", 75L),
                        ausbildungProgramYear = o.optLong("ausbildungProgramYear", 2026L),
                        workStartHHmm = o.optString("workStartHHmm", InstituteConstants.DEFAULT_WORK_START_HHMM),
                        workEndHHmm = o.optString("workEndHHmm", InstituteConstants.DEFAULT_WORK_END_HHMM),
                        lateGraceMinutes = o.optLong("lateGraceMinutes", 15L),
                        updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis()),
                    ),
                )
                count++
            }
            data.optJSONArray("courses")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    CourseEntity(
                        id = o.getString("id"), code = o.getString("code"), name = o.getString("name"),
                        category = o.optString("category"), description = o.optString("description"),
                        status = o.optString("status", "ACTIVE"), feeOneMonthPaisa = o.optLong("feeOneMonthPaisa"),
                        feeTwoMonthsPaisa = o.optLong("feeTwoMonthsPaisa"), feeThreeMonthsPaisa = o.optLong("feeThreeMonthsPaisa"),
                        createdByUid = o.optString("createdByUid"), createdAtMs = o.optLong("createdAtMs"), updatedAtMs = o.optLong("updatedAtMs"),
                    )
                }
                dao.upsertCourses(list); count += list.size
            }
            data.optJSONArray("students")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    StudentEntity(
                        id = o.getString("id"), studentCode = o.optString("studentCode"), fullName = o.getString("fullName"),
                        fatherName = o.optString("fatherName"), phone = o.optString("phone"), whatsapp = o.optString("whatsapp"),
                        city = o.optString("city"), courseName = o.optString("courseName"), batchName = o.optString("batchName"),
                        feeAgreedPaisa = o.optLong("feeAgreedPaisa"), feePaidPaisa = o.optLong("feePaidPaisa"),
                        status = o.optString("status", "ACTIVE"), createdByUid = o.optString("createdByUid"),
                        createdAtMs = o.optLong("createdAtMs"), updatedAtMs = o.optLong("updatedAtMs"),
                    )
                }
                dao.upsertStudents(list); count += list.size
            }
            data.optJSONArray("enquiries")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    EnquiryEntity(
                        id = o.getString("id"), applicantName = o.optString("applicantName"), phone = o.optString("phone"),
                        interestedCourse = o.optString("interestedCourse"), source = o.optString("source", "Walk-in"),
                        status = o.optString("status", "NEW"), notes = o.optString("notes"),
                        createdByUid = o.optString("createdByUid"), createdAtMs = o.optLong("createdAtMs"), updatedAtMs = o.optLong("updatedAtMs"),
                    )
                }
                dao.upsertEnquiries(list); count += list.size
            }
            data.optJSONArray("batches")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    BatchEntity(
                        id = o.getString("id"), code = o.optString("code"), name = o.optString("name"),
                        courseId = o.optString("courseId"), courseName = o.optString("courseName"),
                        trainerUid = o.optString("trainerUid"), trainerName = o.optString("trainerName"),
                        scheduleText = o.optString("scheduleText"), classroom = o.optString("classroom"),
                        capacity = o.optLong("capacity", 25L), enrolledCount = o.optLong("enrolledCount"),
                        status = o.optString("status", "ACTIVE"), createdByUid = o.optString("createdByUid"),
                        createdAtMs = o.optLong("createdAtMs"), updatedAtMs = o.optLong("updatedAtMs"),
                    )
                }
                dao.upsertBatches(list); count += list.size
            }
            data.optJSONArray("employees")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    EmployeeEntity(
                        id = o.getString("id"), employeeCode = o.optString("employeeCode"), fullName = o.getString("fullName"),
                        email = o.optString("email"), phone = o.optString("phone"), role = o.optString("role", "TEACHER"),
                        department = o.optString("department"), designation = o.optString("designation"),
                        qualification = o.optString("qualification"), joiningDate = o.optString("joiningDate"),
                        linkedAuthUid = o.optString("linkedAuthUid"), assignedCourses = o.optString("assignedCourses"),
                        assignedBatches = o.optString("assignedBatches"), monthlySalaryPaisa = o.optLong("monthlySalaryPaisa"),
                        employmentStatus = o.optString("employmentStatus", "ACTIVE"), createdByUid = o.optString("createdByUid"),
                        createdAtMs = o.optLong("createdAtMs"), updatedAtMs = o.optLong("updatedAtMs"),
                    )
                }
                dao.upsertEmployees(list); count += list.size
            }
            data.optJSONArray("staffAttendance")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    StaffAttendanceEntity(
                        id = o.getString("id"), employeeId = o.optString("employeeId"), employeeName = o.optString("employeeName"),
                        employeeCode = o.optString("employeeCode"), department = o.optString("department"),
                        role = o.optString("role", "TEACHER"), authUid = o.optString("authUid"),
                        attendanceDate = o.optString("attendanceDate"), monthKey = o.optString("monthKey"),
                        status = o.optString("status", "PRESENT"), checkInTime = o.optString("checkInTime"),
                        checkOutTime = o.optString("checkOutTime"), lateMinutes = o.optLong("lateMinutes"),
                        earlyDepartureMinutes = o.optLong("earlyDepartureMinutes"), workingMinutes = o.optLong("workingMinutes"),
                        markedByUid = o.optString("markedByUid"), remarks = o.optString("remarks"),
                        correctionReason = o.optString("correctionReason"), correctionCount = o.optLong("correctionCount"),
                        createdAtMs = o.optLong("createdAtMs"), updatedAtMs = o.optLong("updatedAtMs"),
                    )
                }
                dao.upsertStaffAttendanceList(list); count += list.size
            }
            data.optJSONArray("leaves")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    LeaveRequestEntity(
                        id = o.getString("id"), employeeId = o.optString("employeeId"), employeeName = o.optString("employeeName"),
                        authUid = o.optString("authUid"), department = o.optString("department"),
                        leaveType = o.optString("leaveType", "CASUAL"), startDate = o.optString("startDate"),
                        endDate = o.optString("endDate"), reason = o.optString("reason"),
                        status = o.optString("status", "PENDING"), reviewedByUid = o.optString("reviewedByUid"),
                        reviewRemarks = o.optString("reviewRemarks"), createdAtMs = o.optLong("createdAtMs"), updatedAtMs = o.optLong("updatedAtMs"),
                    )
                }
                dao.upsertLeaves(list); count += list.size
            }
            data.optJSONArray("studentAttendance")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    StudentAttendanceEntity(
                        id = o.getString("id"), studentId = o.optString("studentId"), studentName = o.optString("studentName"),
                        batchId = o.optString("batchId"), attendanceDate = o.optString("attendanceDate"),
                        sessionKey = o.optString("sessionKey", "MAIN"), status = o.optString("status", "PRESENT"),
                        markedByUid = o.optString("markedByUid"), remarks = o.optString("remarks"),
                        createdAtMs = o.optLong("createdAtMs"), updatedAtMs = o.optLong("updatedAtMs"),
                    )
                }
                dao.upsertStudentAttendanceList(list); count += list.size
            }
            data.optJSONArray("payments")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    PaymentEntity(
                        id = o.getString("id"), receiptNumber = o.optString("receiptNumber"), enrollmentId = o.optString("enrollmentId"),
                        studentId = o.optString("studentId"), studentName = o.optString("studentName"),
                        amountPaisa = o.optLong("amountPaisa"), method = o.optString("method", "CASH"),
                        reference = o.optString("reference"), verificationStatus = o.optString("verificationStatus", "VERIFIED"),
                        recordedByUid = o.optString("recordedByUid"), verifiedByUid = o.optString("verifiedByUid"),
                        reversalReason = o.optString("reversalReason"), createdAtMs = o.optLong("createdAtMs"), updatedAtMs = o.optLong("updatedAtMs"),
                    )
                }
                dao.upsertPayments(list); count += list.size
            }
            data.optJSONArray("expenses")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    ExpenseEntity(
                        id = o.getString("id"), voucherNumber = o.optString("voucherNumber"), category = o.optString("category"),
                        description = o.optString("description"), amountPaisa = o.optLong("amountPaisa"),
                        method = o.optString("method", "CASH"), recipient = o.optString("recipient"),
                        recordedByUid = o.optString("recordedByUid"), status = o.optString("status", "ACTIVE"),
                        reversalReason = o.optString("reversalReason"), createdAtMs = o.optLong("createdAtMs"), updatedAtMs = o.optLong("updatedAtMs"),
                    )
                }
                dao.upsertExpenses(list); count += list.size
            }
            data.optJSONArray("payroll")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    PayrollRecordEntity(
                        id = o.getString("id"), employeeId = o.optString("employeeId"), employeeName = o.optString("employeeName"),
                        monthKey = o.optString("monthKey"), basicSalaryPaisa = o.optLong("basicSalaryPaisa"),
                        allowancePaisa = o.optLong("allowancePaisa"), deductionPaisa = o.optLong("deductionPaisa"),
                        netSalaryPaisa = o.optLong("netSalaryPaisa"), status = o.optString("status", "PENDING"),
                        paymentDate = o.optString("paymentDate"), recordedByUid = o.optString("recordedByUid"),
                        createdAtMs = o.optLong("createdAtMs"), updatedAtMs = o.optLong("updatedAtMs"),
                    )
                }
                dao.upsertPayrollList(list); count += list.size
            }
            data.optJSONArray("exams")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    ExamEntity(
                        id = o.getString("id"), title = o.optString("title"), courseName = o.optString("courseName"),
                        batchName = o.optString("batchName"), examDate = o.optString("examDate"),
                        totalMarks = o.optLong("totalMarks", 100L), status = o.optString("status", "SCHEDULED"),
                        createdByUid = o.optString("createdByUid"), createdAtMs = o.optLong("createdAtMs"),
                    )
                }
                dao.upsertExams(list); count += list.size
            }
            data.optJSONArray("examResults")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    ExamResultEntity(
                        id = o.getString("id"), examId = o.optString("examId"), examTitle = o.optString("examTitle"),
                        studentId = o.optString("studentId"), studentName = o.optString("studentName"),
                        obtainedMarks = o.optLong("obtainedMarks"), totalMarks = o.optLong("totalMarks", 100L),
                        percentage = o.optLong("percentage"), grade = o.optString("grade", "F"),
                        remarks = o.optString("remarks"), recordedByUid = o.optString("recordedByUid"),
                        createdAtMs = o.optLong("createdAtMs"), updatedAtMs = o.optLong("updatedAtMs"),
                    )
                }
                dao.upsertExamResults(list); count += list.size
            }
            data.optJSONArray("certificates")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    CertificateEntity(
                        id = o.getString("id"), certificateNumber = o.optString("certificateNumber"),
                        studentName = o.optString("studentName"), courseName = o.optString("courseName"),
                        grade = o.optString("grade", "A"), issuedDate = o.optString("issuedDate"),
                        status = o.optString("status", "ISSUED"), issuedByUid = o.optString("issuedByUid"),
                        createdAtMs = o.optLong("createdAtMs"),
                    )
                }
                dao.upsertCertificates(list); count += list.size
            }
            data.optJSONArray("ausbildung")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    AusbildungCandidateEntity(
                        id = o.getString("id"), candidateName = o.optString("candidateName"), phone = o.optString("phone"),
                        targetTrade = o.optString("targetTrade"), germanLevel = o.optString("germanLevel", "A1"),
                        stage = o.optString("stage", "ENROLLED"), createdByUid = o.optString("createdByUid"),
                        createdAtMs = o.optLong("createdAtMs"), updatedAtMs = o.optLong("updatedAtMs"),
                    )
                }
                dao.upsertAusbildungList(list); count += list.size
            }
            data.optJSONArray("notifications")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    NotificationItemEntity(
                        id = o.getString("id"), title = o.optString("title"), message = o.optString("message"),
                        category = o.optString("category", "GENERAL"), createdByUid = o.optString("createdByUid"),
                        createdAtMs = o.optLong("createdAtMs"),
                    )
                }
                dao.upsertNotifications(list); count += list.size
            }
            data.optJSONArray("auditLogs")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    AuditLogEntity(
                        id = o.getString("id"), actorUid = o.optString("actorUid"), actorEmail = o.optString("actorEmail"),
                        action = o.optString("action"), module = o.optString("module"), recordId = o.optString("recordId"),
                        reason = o.optString("reason"), createdAtMs = o.optLong("createdAtMs"),
                    )
                }
                dao.insertAuditLogs(list); count += list.size
            }
            data.optJSONArray("chartOfAccounts")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    ChartAccountEntity(o.getString("code"), o.getString("name"), o.getString("accountType"),
                        o.getString("normalBalance"), o.optBoolean("isSystemAccount", true), o.optBoolean("isActive", true))
                }
                entDao.upsertChartAccounts(list); count += list.size
            }
            data.optJSONArray("feePlans")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    FeePlanEntity(o.getString("id"), o.getString("code"), o.getString("name"), o.optString("courseName"),
                        o.optInt("durationMonths", 1), o.optLong("totalFeePaisa"), o.optInt("installmentCount", 1),
                        o.optString("status", "ACTIVE"), o.optLong("createdAtMs"))
                }
                entDao.upsertFeePlans(list); count += list.size
            }
            data.optJSONArray("invoices")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    InvoiceEntity(o.getString("id"), o.getString("invoiceNumber"), o.optString("studentId"),
                        o.optString("studentName"), o.optString("courseName"), o.optString("feePlanId"),
                        o.optLong("subtotalPaisa"), o.optLong("discountPaisa"), o.optLong("totalPaisa"),
                        o.optLong("paidPaisa"), o.optString("dueDate"), o.optString("status", "UNPAID"),
                        o.optString("createdByUid"), o.optLong("createdAtMs"), o.optLong("updatedAtMs"))
                }
                entDao.upsertInvoices(list); count += list.size
            }
            data.optJSONArray("installments")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    InstallmentEntity(o.getString("id"), o.getString("invoiceId"), o.optInt("installmentNumber", 1),
                        o.optString("dueDate"), o.optLong("amountPaisa"), o.optLong("paidPaisa"), o.optString("status", "DUE"))
                }
                entDao.upsertInstallments(list); count += list.size
            }
            data.optJSONArray("discounts")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    DiscountScholarshipEntity(o.getString("id"), o.optString("studentId"), o.optString("studentName"),
                        o.optString("invoiceId"), o.optString("kind", "DISCOUNT"), o.optString("reason"),
                        o.optLong("amountPaisa"), o.optString("approvedByUid"), o.optString("status", "APPLIED"), o.optLong("createdAtMs"))
                }
                entDao.upsertDiscounts(list); count += list.size
            }
            data.optJSONArray("paymentAllocations")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    PaymentAllocationEntity(o.getString("id"), o.getString("paymentId"), o.getString("invoiceId"),
                        o.getString("installmentId"), o.optLong("allocatedPaisa"), o.optLong("createdAtMs"))
                }
                entDao.insertPaymentAllocations(list); count += list.size
            }
            data.optJSONArray("refunds")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    RefundEntity(o.getString("id"), o.optString("paymentId"), o.optString("studentId"),
                        o.optString("studentName"), o.optLong("amountPaisa"), o.optString("reason"),
                        o.optString("status", "POSTED"), o.optString("createdByUid"), o.optLong("createdAtMs"))
                }
                entDao.insertRefunds(list); count += list.size
            }
            data.optJSONArray("journalEntries")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    JournalEntryEntity(o.getString("id"), o.getString("entryNumber"), o.optString("entryDate"),
                        o.optString("referenceType"), o.optString("referenceId"), o.optString("description"),
                        o.optLong("totalDebitPaisa"), o.optLong("totalCreditPaisa"), o.optString("status", "POSTED"),
                        o.optString("createdByUid"), o.optLong("createdAtMs"))
                }
                entDao.restoreJournalEntries(list); count += list.size
            }
            data.optJSONArray("journalLines")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    JournalLineEntity(o.getString("id"), o.getString("journalEntryId"), o.getString("accountCode"),
                        o.getString("accountName"), o.optLong("debitPaisa"), o.optLong("creditPaisa"), o.optString("memo"))
                }
                entDao.restoreJournalLines(list); count += list.size
            }
            data.optJSONArray("academicSessions")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    AcademicSessionEntity(o.getString("id"), o.getString("code"), o.getString("name"),
                        o.optString("startDate"), o.optString("endDate"), o.optString("status", "ACTIVE"),
                        o.optBoolean("isCurrent", false), o.optLong("createdAtMs"), o.optLong("updatedAtMs"))
                }
                entDao.upsertAcademicSessions(list); count += list.size
            }
            data.optJSONArray("germanProgress")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    GermanProgressEntity(o.getString("id"), o.optString("studentId"), o.optString("studentName"),
                        o.optString("cefrLevel", "A1"), o.optString("examTrack", "GOETHE"),
                        o.optInt("listeningScore"), o.optInt("readingScore"), o.optInt("writingScore"),
                        o.optInt("speakingScore"), o.optString("mockExamDate"), o.optString("status", "IN_PROGRESS"),
                        o.optString("remarks"), o.optLong("updatedAtMs"))
                }
                entDao.upsertGermanProgressList(list); count += list.size
            }
            data.optJSONArray("documents")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    DocumentMetaEntity(o.getString("id"), o.getString("title"), o.optString("ownerType"),
                        o.optString("ownerId"), o.optString("ownerName"), o.optString("fileName"),
                        o.optString("mimeType"), o.optLong("sizeBytes"), o.optString("localUri"),
                        o.optString("storagePath"), o.optString("syncStatus", "LOCAL_ONLY"),
                        o.optString("uploadedByUid"), o.optLong("createdAtMs"))
                }
                entDao.upsertDocuments(list); count += list.size
            }
            data.optJSONArray("inventoryAssets")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    InventoryAssetEntity(o.getString("id"), o.getString("assetTag"), o.getString("name"),
                        o.optString("category", "OTHER"), o.optInt("quantity", 1), o.optString("condition", "GOOD"),
                        o.optString("location"), o.optString("assignedTo"), o.optLong("purchaseCostPaisa"),
                        o.optString("purchaseDate"), o.optString("remarks"), o.optLong("updatedAtMs"))
                }
                entDao.upsertAssets(list); count += list.size
            }
        }
        count
    }

    suspend fun buildFinancialCsv(db: ItfiLocalDatabase): String {
        val dao = db.dataDao()
        val sb = StringBuilder()
        sb.appendLine("Type,Reference,Party/Category,Method,Status,Amount (PKR),Date")
        dao.getAllPayments().forEach { p ->
            val dt = ErpDates.formatDisplayDate(p.createdAtMs)
            sb.appendLine("PAYMENT,${csv(p.receiptNumber)},${csv(p.studentName)},${p.method},${p.verificationStatus},${ErpMoney.formatRs(p.amountPaisa)},${csv(dt)}")
        }
        dao.getAllExpenses().forEach { e ->
            val dt = ErpDates.formatDisplayDate(e.createdAtMs)
            sb.appendLine("EXPENSE,${csv(e.voucherNumber)},${csv("${e.category} - ${e.description}")},${e.method},${e.status},-${ErpMoney.formatRs(e.amountPaisa)},${csv(dt)}")
        }
        return sb.toString()
    }

    private fun csv(value: String): String = "\"${value.replace("\"", "\"\"")}\""
}

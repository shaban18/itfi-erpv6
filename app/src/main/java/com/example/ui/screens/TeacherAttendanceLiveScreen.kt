package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Login
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.ErpDates
import com.example.core.InstituteConstants
import com.example.domain.EmployeeDto
import com.example.domain.ErpRole
import com.example.domain.InstituteSettingsDto
import com.example.domain.StaffAttendanceDto
import com.example.domain.StaffAttendanceStatus
import com.example.domain.UserAccountDto
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ItfiCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalItfiColors
import com.example.ui.theme.MonoFontFamily

@Composable
fun TeacherAttendanceLiveScreen(
    currentAccount: UserAccountDto,
    isHrOrAdmin: Boolean,
    settings: InstituteSettingsDto?,
    employees: List<EmployeeDto>,
    attendanceRecords: List<StaffAttendanceDto>,
    isBusy: Boolean,
    onCheckIn: (EmployeeDto?) -> Unit,
    onCheckOut: (EmployeeDto?) -> Unit,
    onAdminCorrect: (EmployeeDto, String, StaffAttendanceStatus, String, String, String) -> Unit,
    onMarkHoliday: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    val today = ErpDates.todayIso()
    val workStart = settings?.workStartHHmm ?: InstituteConstants.DEFAULT_WORK_START_HHMM
    val workEnd = settings?.workEndHHmm ?: InstituteConstants.DEFAULT_WORK_END_HHMM
    val graceMins = (settings?.lateGraceMinutes ?: InstituteConstants.DEFAULT_GRACE_MINUTES.toLong()).toInt()

    val myEmployee = remember(employees, currentAccount.uid) {
        employees.firstOrNull { it.linkedAuthUid == currentAccount.uid || it.email.equals(currentAccount.email, true) }
    }
    val myTodayRecord = remember(attendanceRecords, myEmployee, currentAccount.uid, today) {
        val targetEmpId = myEmployee?.id ?: currentAccount.uid
        attendanceRecords.firstOrNull { it.attendanceDate == today && (it.employeeId == targetEmpId || it.authUid == currentAccount.uid) }
    }

    var correctingTarget by remember { mutableStateOf<Pair<EmployeeDto, StaffAttendanceDto?>?>(null) }
    var showHolidayDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Today") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Monthly") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("History") })
        }

        when (tab) {
            0 -> TodayAttendanceTab(
                myEmployee = myEmployee,
                myTodayRecord = myTodayRecord,
                employees = employees,
                records = attendanceRecords,
                today = today,
                workStart = workStart,
                workEnd = workEnd,
                graceMins = graceMins,
                isHrOrAdmin = isHrOrAdmin,
                isBusy = isBusy,
                onCheckIn = { onCheckIn(myEmployee) },
                onCheckOut = { onCheckOut(myEmployee) },
                onOpenCorrect = { emp, rec -> correctingTarget = emp to rec },
                onOpenHoliday = { showHolidayDialog = true },
            )
            1 -> MonthlyCalendarTab(
                employees = employees,
                myEmployee = myEmployee,
                records = attendanceRecords,
                isHrOrAdmin = isHrOrAdmin,
                onExportReport = { title, csv ->
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, title)
                        putExtra(Intent.EXTRA_TEXT, csv)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share Monthly Attendance Sheet"))
                },
            )
            else -> HistoryTab(records = attendanceRecords)
        }
    }

    correctingTarget?.let { (emp, rec) ->
        AdminCorrectionDialog(
            employee = emp,
            existing = rec,
            isoDate = rec?.attendanceDate ?: today,
            onDismiss = { correctingTarget = null },
            onConfirm = { status, inTime, outTime, reason ->
                onAdminCorrect(emp, rec?.attendanceDate ?: today, status, inTime, outTime, reason)
                correctingTarget = null
            },
        )
    }

    if (showHolidayDialog) {
        var holidayName by remember { mutableStateOf("Public Holiday") }
        var holidayDate by remember { mutableStateOf(today) }
        AlertDialog(
            onDismissRequest = { showHolidayDialog = false },
            title = { Text("Mark Institute Holiday") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Marks all active employees without an existing record as HOLIDAY for the chosen date.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = holidayDate, onValueChange = { holidayDate = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = holidayName, onValueChange = { holidayName = it }, label = { Text("Holiday Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { onMarkHoliday(holidayDate, holidayName); showHolidayDialog = false }) { Text("Mark Holiday") }
            },
            dismissButton = { TextButton(onClick = { showHolidayDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun TodayAttendanceTab(
    myEmployee: EmployeeDto?,
    myTodayRecord: StaffAttendanceDto?,
    employees: List<EmployeeDto>,
    records: List<StaffAttendanceDto>,
    today: String,
    workStart: String,
    workEnd: String,
    graceMins: Int,
    isHrOrAdmin: Boolean,
    isBusy: Boolean,
    onCheckIn: () -> Unit,
    onCheckOut: () -> Unit,
    onOpenCorrect: (EmployeeDto, StaffAttendanceDto?) -> Unit,
    onOpenHoliday: () -> Unit,
) {
    val colors = LocalItfiColors.current
    val todayRecords = remember(records, today) { records.filter { it.attendanceDate == today } }
    val activeEmps = remember(employees) { employees.filter { it.isActive } }
    val activeTeachers = activeEmps.count { it.parsedRole == ErpRole.TEACHER }
    val presentCount = todayRecords.count { it.parsedStatus == StaffAttendanceStatus.PRESENT }
    val lateCount = todayRecords.count { it.parsedStatus == StaffAttendanceStatus.LATE }
    val absentCount = todayRecords.count { it.parsedStatus == StaffAttendanceStatus.ABSENT }
    val leaveCount = todayRecords.count { it.parsedStatus == StaffAttendanceStatus.LEAVE }
    val completionPct = if (activeEmps.isEmpty()) 0 else ((todayRecords.size * 100) / activeEmps.size).coerceIn(0, 100)
    var statusFilter by remember { mutableStateOf("ALL") }

    val hasCheckedIn = myTodayRecord != null && myTodayRecord.checkInTime.isNotBlank()
    val hasCheckedOut = myTodayRecord != null && myTodayRecord.checkOutTime.isNotBlank()

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 960.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ItfiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("My Daily Attendance", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Text(
                                "${ErpDates.todayDisplay()} • PKT (${ErpDates.nowTimeHHmm()}) • Shift $workStart–$workEnd (grace ${graceMins}m)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (myTodayRecord != null) {
                            StatusBadge(
                                label = myTodayRecord.parsedStatus.label,
                                containerColor = statusContainerColor(myTodayRecord.parsedStatus).first,
                                contentColor = statusContainerColor(myTodayRecord.parsedStatus).second,
                            )
                        }
                    }

                    if (myTodayRecord != null) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("IN: ${myTodayRecord.checkInTime.ifBlank { "--:--" }}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily))
                            Text("OUT: ${myTodayRecord.checkOutTime.ifBlank { "--:--" }}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily))
                            Text("HRS: ${ErpDates.formatDurationMinutes(myTodayRecord.effectiveWorkingMinutes)}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.primary)
                        }
                        if (myTodayRecord.lateMinutes > 0L) {
                            Text("Late arrival recorded: ${myTodayRecord.lateMinutes} min past grace period.", style = MaterialTheme.typography.labelSmall, color = colors.warning)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onCheckIn,
                            enabled = !isBusy && !hasCheckedIn,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("staff_check_in_button"),
                        ) {
                            Icon(Icons.Outlined.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (hasCheckedIn) "Checked In" else "Check In")
                        }
                        OutlinedButton(
                            onClick = onCheckOut,
                            enabled = !isBusy && hasCheckedIn && !hasCheckedOut,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("staff_check_out_button"),
                        ) {
                            Icon(Icons.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (hasCheckedOut) "Checked Out" else "Check Out")
                        }
                    }
                    if (myEmployee == null) {
                        Text("Note: Link your account to an Employee Profile in Staff Management for complete roster tracking.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        if (isHrOrAdmin) {
            item {
                SectionHeader(
                    title = "Admin Attendance Dashboard",
                    actionLabel = "Mark Holiday",
                    onActionClick = onOpenHoliday,
                )
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard("Active Teachers", "$activeTeachers", "${activeEmps.size} total active staff", Icons.Outlined.EventAvailable, MaterialTheme.colorScheme.primary, colors.infoContainer, Modifier.weight(1f))
                    KpiMetricCard("Completion", "$completionPct%", "${todayRecords.size}/${activeEmps.size} marked", Icons.Outlined.CalendarMonth, colors.success, colors.successContainer, Modifier.weight(1f))
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniStatTile("Present", "$presentCount", colors.successContainer, colors.onSuccessContainer, Modifier.weight(1f))
                    MiniStatTile("Late", "$lateCount", colors.warningContainer, colors.onWarningContainer, Modifier.weight(1f))
                    MiniStatTile("Absent", "$absentCount", colors.dangerContainer, colors.onDangerContainer, Modifier.weight(1f))
                    MiniStatTile("Leave", "$leaveCount", colors.infoContainer, colors.onInfoContainer, Modifier.weight(1f))
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL" to "All", "UNMARKED" to "Unmarked", "PRESENT" to "Present", "LATE" to "Late", "ABSENT" to "Absent", "LEAVE" to "Leave").forEach { (k, l) ->
                        FilterChip(selected = statusFilter == k, onClick = { statusFilter = k }, label = { Text(l) })
                    }
                }
            }
            val displayEmps = activeEmps.filter { emp ->
                val rec = todayRecords.firstOrNull { it.employeeId == emp.id }
                when (statusFilter) {
                    "UNMARKED" -> rec == null
                    "ALL" -> true
                    else -> rec?.status == statusFilter
                }
            }
            if (displayEmps.isEmpty()) {
                item {
                    EmptyStatePanel(Icons.Outlined.EventAvailable, "No Matching Staff", "Add active teachers/employees in Staff Management to track daily attendance.")
                }
            } else {
                items(displayEmps, key = { it.id }) { emp ->
                    val rec = todayRecords.firstOrNull { it.employeeId == emp.id }
                    ItfiCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(emp.fullName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                Text("${emp.employeeCode} • ${emp.department.ifBlank { "General" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    if (rec != null) {
                                        val hrs = if (rec.effectiveWorkingMinutes > 0) " • ${ErpDates.formatDurationMinutes(rec.effectiveWorkingMinutes)}" else ""
                                        "IN ${rec.checkInTime.ifBlank { "--:--" }}  OUT ${rec.checkOutTime.ifBlank { "--:--" }}$hrs${if (rec.correctionCount > 0) " • ×${rec.correctionCount}" else ""}"
                                    } else "Not marked yet today",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (rec != null) {
                                val (bg, fg) = statusContainerColor(rec.parsedStatus)
                                StatusBadge(rec.parsedStatus.label, bg, fg)
                            }
                            IconButton(onClick = { onOpenCorrect(emp, rec) }) {
                                Icon(Icons.Outlined.EditNote, contentDescription = "Mark or correct attendance")
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun MonthlyCalendarTab(
    employees: List<EmployeeDto>,
    myEmployee: EmployeeDto?,
    records: List<StaffAttendanceDto>,
    isHrOrAdmin: Boolean,
    onExportReport: (title: String, csv: String) -> Unit,
) {
    val colors = LocalItfiColors.current
    var monthKey by remember { mutableStateOf(ErpDates.currentMonthKey()) }
    var selectedEmpId by remember(employees, myEmployee) {
        mutableStateOf(myEmployee?.id ?: employees.firstOrNull()?.id ?: "")
    }
    var empExpanded by remember { mutableStateOf(false) }

    val selectedEmp = employees.firstOrNull { it.id == selectedEmpId }
    val monthRecords = remember(records, selectedEmpId, monthKey) {
        records.filter { it.monthKey == monthKey && (selectedEmpId.isBlank() || it.employeeId == selectedEmpId) }
    }
    val byDay = remember(monthRecords) {
        monthRecords.associateBy { it.attendanceDate.takeLast(2).toIntOrNull() ?: 0 }
    }
    val daysCount = remember(monthKey) { ErpDates.daysInMonth(monthKey) }
    val present = monthRecords.count { it.parsedStatus == StaffAttendanceStatus.PRESENT }
    val late = monthRecords.count { it.parsedStatus == StaffAttendanceStatus.LATE }
    val halfDay = monthRecords.count { it.parsedStatus == StaffAttendanceStatus.HALF_DAY }
    val absent = monthRecords.count { it.parsedStatus == StaffAttendanceStatus.ABSENT }
    val leave = monthRecords.count { it.parsedStatus == StaffAttendanceStatus.LEAVE }
    val holiday = monthRecords.count { it.parsedStatus == StaffAttendanceStatus.HOLIDAY }
    val totalMinutes = monthRecords.sumOf { it.effectiveWorkingMinutes }
    val workingDays = (present + late + halfDay + absent + leave).coerceAtLeast(0)
    val attendancePct = if (workingDays == 0) 0 else (((present + late + halfDay) * 100) / workingDays)

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 920.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ItfiCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { monthKey = ErpDates.shiftMonth(monthKey, -1) }) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Previous month")
                    }
                    Text(ErpDates.formatMonthLabel(monthKey), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    IconButton(onClick = { monthKey = ErpDates.shiftMonth(monthKey, 1) }) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Next month")
                    }
                }
            }
        }
        if (isHrOrAdmin && employees.isNotEmpty()) {
            item {
                Column {
                    OutlinedButton(onClick = { empExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Employee: ${selectedEmp?.fullName ?: "Select Employee"}")
                    }
                    DropdownMenu(expanded = empExpanded, onDismissRequest = { empExpanded = false }) {
                        employees.forEach { emp ->
                            DropdownMenuItem(text = { Text("${emp.fullName} (${emp.employeeCode})") }, onClick = { selectedEmpId = emp.id; empExpanded = false })
                        }
                    }
                }
            }
        }
        item {
            ItfiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("Monthly Attendance Calendar", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text("Total Worked: ${ErpDates.formatDurationMinutes(totalMinutes)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("$attendancePct%", style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                    }
                    val weeks = (1..daysCount).chunked(7)
                    weeks.forEach { week ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            week.forEach { day ->
                                val rec = byDay[day]
                                val (bg, fg) = if (rec != null) statusContainerColor(rec.parsedStatus) else (MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant)
                                Box(
                                    modifier = Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(8.dp)).background(bg),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("$day", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = fg)
                                        Text(rec?.parsedStatus?.shortCode ?: "·", style = MaterialTheme.typography.labelSmall, color = fg)
                                    }
                                }
                            }
                            repeat(7 - week.size) { Spacer(modifier = Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStatTile("Work", "$workingDays", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
                MiniStatTile("P", "$present", colors.successContainer, colors.onSuccessContainer, Modifier.weight(1f))
                MiniStatTile("L", "$late", colors.warningContainer, colors.onWarningContainer, Modifier.weight(1f))
                MiniStatTile("A", "$absent", colors.dangerContainer, colors.onDangerContainer, Modifier.weight(1f))
                MiniStatTile("LV", "$leave", colors.infoContainer, colors.onInfoContainer, Modifier.weight(1f))
                MiniStatTile("H", "$holiday", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, Modifier.weight(1f))
            }
        }
        item {
            Button(
                onClick = {
                    val header = "ITFI Institute Monthly Staff Attendance Sheet\nEmployee: ${selectedEmp?.fullName ?: "All"}\nMonth: ${ErpDates.formatMonthLabel(monthKey)}\nTotal Working Hours: ${ErpDates.formatDurationMinutes(totalMinutes)}\nDate,Status,Check-In,Check-Out,Working Hours,Late(min),Early(min),Remarks\n"
                    val rows = monthRecords.sortedBy { it.attendanceDate }.joinToString("\n") {
                        "${it.attendanceDate},${it.status},${it.checkInTime},${it.checkOutTime},${ErpDates.formatDurationMinutes(it.effectiveWorkingMinutes)},${it.lateMinutes},${it.earlyDepartureMinutes},${it.correctionReason.ifBlank { it.remarks }}"
                    }
                    onExportReport("ITFI Attendance $monthKey", header + rows)
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("export_attendance_sheet_button"),
            ) {
                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Export / Print Attendance Sheet (CSV)")
            }
        }
    }
}

@Composable
private fun HistoryTab(records: List<StaffAttendanceDto>) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 920.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { SectionHeader(title = "Attendance History (${records.size})") }
        if (records.isEmpty()) {
            item { EmptyStatePanel(Icons.Outlined.History, "No History Recorded", "Daily check-ins, check-outs, and manual marks persist here permanently.") }
        } else {
            items(records, key = { it.id }) { rec ->
                val (bg, fg) = statusContainerColor(rec.parsedStatus)
                ItfiCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${rec.employeeName} • ${rec.attendanceDate}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text(
                                "IN ${rec.checkInTime.ifBlank { "--:--" }} • OUT ${rec.checkOutTime.ifBlank { "--:--" }} • Hrs ${ErpDates.formatDurationMinutes(rec.effectiveWorkingMinutes)} • Late ${rec.lateMinutes}m",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (rec.correctionReason.isNotBlank()) {
                                Text("Audit: ${rec.correctionReason}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        StatusBadge(rec.parsedStatus.label, bg, fg)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminCorrectionDialog(
    employee: EmployeeDto,
    existing: StaffAttendanceDto?,
    isoDate: String,
    onDismiss: () -> Unit,
    onConfirm: (StaffAttendanceStatus, String, String, String) -> Unit,
) {
    var status by remember { mutableStateOf(existing?.parsedStatus ?: StaffAttendanceStatus.PRESENT) }
    var checkIn by remember { mutableStateOf(existing?.checkInTime?.ifBlank { "09:00" } ?: "09:00") }
    var checkOut by remember { mutableStateOf(existing?.checkOutTime ?: "") }
    var reason by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mark / Correct Attendance") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${employee.fullName} • $isoDate", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Column {
                    OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Status: ${status.label}")
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        StaffAttendanceStatus.entries.forEach { st ->
                            DropdownMenuItem(text = { Text(st.label) }, onClick = { status = st; expanded = false })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = checkIn, onValueChange = { checkIn = it }, label = { Text("In (HH:mm)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = checkOut, onValueChange = { checkOut = it }, label = { Text("Out (HH:mm)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it; err = null },
                    label = { Text("Mandatory Audit Reason") },
                    isError = err != null,
                    supportingText = err?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                if (reason.trim().length < 4) err = "Enter a reason (min 4 characters)."
                else onConfirm(status, checkIn, checkOut, reason)
            }) { Text("Save & Log") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun MiniStatTile(label: String, value: String, bg: Color, fg: Color, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, color = bg, shape = RoundedCornerShape(10.dp)) {
        Column(modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), color = fg)
            Text(label, style = MaterialTheme.typography.labelSmall, color = fg, maxLines = 1, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun statusContainerColor(status: StaffAttendanceStatus): Pair<Color, Color> {
    val c = LocalItfiColors.current
    return when (status) {
        StaffAttendanceStatus.PRESENT -> c.successContainer to c.onSuccessContainer
        StaffAttendanceStatus.LATE -> c.warningContainer to c.onWarningContainer
        StaffAttendanceStatus.HALF_DAY -> c.warningContainer to c.onWarningContainer
        StaffAttendanceStatus.ABSENT -> c.dangerContainer to c.onDangerContainer
        StaffAttendanceStatus.LEAVE -> c.infoContainer to c.onInfoContainer
        StaffAttendanceStatus.HOLIDAY -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    }
}

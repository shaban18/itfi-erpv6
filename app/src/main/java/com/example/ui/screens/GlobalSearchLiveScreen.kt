package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.ErpMoney
import com.example.domain.BatchDto
import com.example.domain.CertificateDto
import com.example.domain.CourseDto
import com.example.domain.EmployeeDto
import com.example.domain.ErpDestination
import com.example.domain.GlobalSearchCategory
import com.example.domain.GlobalSearchItem
import com.example.domain.PaymentDto
import com.example.domain.StaffAttendanceDto
import com.example.domain.StudentDto
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ItfiCard
import com.example.ui.components.ItfiSearchBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalItfiColors

/**
 * Unified real-time Global Search across all role-permitted ITFI Institute modules
 * with category filter chips and persisted recent search history.
 */
@Composable
fun GlobalSearchLiveScreen(
    students: List<StudentDto>,
    employees: List<EmployeeDto>,
    courses: List<CourseDto>,
    batches: List<BatchDto>,
    payments: List<PaymentDto>,
    staffAttendance: List<StaffAttendanceDto>,
    certificates: List<CertificateDto>,
    allowedDestinations: List<ErpDestination>,
    recentQueries: List<String>,
    onRecordQuery: (String) -> Unit,
    onRemoveQuery: (String) -> Unit,
    onClearHistory: () -> Unit,
    onNavigate: (ErpDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalItfiColors.current
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(GlobalSearchCategory.ALL) }

    val results = remember(query, selectedCategory, students, employees, courses, batches, payments, staffAttendance, certificates, allowedDestinations) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return@remember emptyList<GlobalSearchItem>()
        val all = buildList {
            if (ErpDestination.STUDENTS in allowedDestinations && (selectedCategory == GlobalSearchCategory.ALL || selectedCategory == GlobalSearchCategory.STUDENTS)) {
                students.filter {
                    it.fullName.contains(q, true) || it.studentCode.contains(q, true) ||
                        it.phone.contains(q) || it.courseName.contains(q, true) || it.batchName.contains(q, true)
                }.forEach { s ->
                    add(GlobalSearchItem("stu_${s.id}", GlobalSearchCategory.STUDENTS, s.fullName, "${s.studentCode} • ${s.courseName} • ${s.phone}", s.status, ErpDestination.STUDENTS))
                }
            }
            if (ErpDestination.EMPLOYEES in allowedDestinations && (selectedCategory == GlobalSearchCategory.ALL || selectedCategory == GlobalSearchCategory.STAFF)) {
                employees.filter {
                    it.fullName.contains(q, true) || it.employeeCode.contains(q, true) ||
                        it.email.contains(q, true) || it.department.contains(q, true) || it.phone.contains(q)
                }.forEach { e ->
                    add(GlobalSearchItem("emp_${e.id}", GlobalSearchCategory.STAFF, e.fullName, "${e.employeeCode} • ${e.department} • ${e.parsedRole.displayName}", e.employmentStatus, ErpDestination.EMPLOYEES))
                }
            }
            if (ErpDestination.COURSES in allowedDestinations && (selectedCategory == GlobalSearchCategory.ALL || selectedCategory == GlobalSearchCategory.COURSES)) {
                courses.filter {
                    it.name.contains(q, true) || it.code.contains(q, true) || it.category.contains(q, true)
                }.forEach { c ->
                    add(GlobalSearchItem("crs_${c.id}", GlobalSearchCategory.COURSES, "${c.code} • ${c.name}", "${c.category} • 1M ${ErpMoney.formatRs(c.feeOneMonthPaisa)}", c.status, ErpDestination.COURSES))
                }
            }
            if (ErpDestination.BATCHES in allowedDestinations && (selectedCategory == GlobalSearchCategory.ALL || selectedCategory == GlobalSearchCategory.BATCHES)) {
                batches.filter {
                    it.name.contains(q, true) || it.code.contains(q, true) || it.courseName.contains(q, true) || it.trainerName.contains(q, true)
                }.forEach { b ->
                    add(GlobalSearchItem("bat_${b.id}", GlobalSearchCategory.BATCHES, "${b.code} • ${b.name}", "${b.courseName} • ${b.trainerName} • ${b.scheduleText}", b.status, ErpDestination.BATCHES))
                }
            }
            if (ErpDestination.FINANCE in allowedDestinations && (selectedCategory == GlobalSearchCategory.ALL || selectedCategory == GlobalSearchCategory.PAYMENTS)) {
                payments.filter {
                    it.receiptNumber.contains(q, true) || it.studentName.contains(q, true) || it.reference.contains(q, true) || it.method.contains(q, true)
                }.forEach { p ->
                    add(GlobalSearchItem("pay_${p.id}", GlobalSearchCategory.PAYMENTS, "${p.receiptNumber} • ${p.studentName}", "${ErpMoney.formatRs(p.amountPaisa)} • ${p.method}", p.verificationStatus, ErpDestination.FINANCE))
                }
            }
            if (ErpDestination.TEACHER_ATTENDANCE in allowedDestinations && (selectedCategory == GlobalSearchCategory.ALL || selectedCategory == GlobalSearchCategory.ATTENDANCE)) {
                staffAttendance.filter {
                    it.employeeName.contains(q, true) || it.attendanceDate.contains(q, true) || it.status.contains(q, true)
                }.take(25).forEach { a ->
                    add(GlobalSearchItem("att_${a.id}", GlobalSearchCategory.ATTENDANCE, "${a.employeeName} (${a.attendanceDate})", "IN ${a.checkInTime.ifBlank { "--:--" }} • OUT ${a.checkOutTime.ifBlank { "--:--" }}", a.status, ErpDestination.TEACHER_ATTENDANCE))
                }
            }
            if (ErpDestination.CERTIFICATES in allowedDestinations && (selectedCategory == GlobalSearchCategory.ALL || selectedCategory == GlobalSearchCategory.CERTIFICATES)) {
                certificates.filter {
                    it.studentName.contains(q, true) || it.certificateNumber.contains(q, true) || it.courseName.contains(q, true)
                }.forEach { c ->
                    add(GlobalSearchItem("crt_${c.id}", GlobalSearchCategory.CERTIFICATES, "${c.certificateNumber} • ${c.studentName}", "${c.courseName} • Grade ${c.grade}", c.status, ErpDestination.CERTIFICATES))
                }
            }
        }
        all
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().widthIn(max = 920.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ItfiSearchBar(
                query = query,
                onQueryChange = { query = it },
                placeholder = "Search students, staff, courses, receipts, certs...",
                testTag = "global_search_input",
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GlobalSearchCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) },
                    )
                }
            }
        }

        if (query.isBlank()) {
            if (recentQueries.isNotEmpty()) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Recent Searches", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                        }
                        TextButton(onClick = onClearHistory) { Text("Clear All") }
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        recentQueries.forEach { item ->
                            InputChip(
                                selected = false,
                                onClick = { query = item },
                                label = { Text(item) },
                                trailingIcon = {
                                    IconButton(onClick = { onRemoveQuery(item) }, modifier = Modifier.size(18.dp)) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Remove $item", modifier = Modifier.size(14.dp))
                                    }
                                },
                            )
                        }
                    }
                }
            }
            item {
                EmptyStatePanel(
                    icon = Icons.Outlined.Search,
                    title = "Search Across ITFI Institute",
                    message = "Type a student name, employee code, course, batch, receipt number, or certificate ID to jump directly to its module.",
                )
            }
        } else {
            item { SectionHeader("Search Results (${results.size})") }
            if (results.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Outlined.Search,
                        title = "No Matches Found",
                        message = "No permitted records match \"$query\" in ${selectedCategory.label}.",
                    )
                }
            } else {
                items(results, key = { it.id }) { item ->
                    ItfiCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            onRecordQuery(query)
                            onNavigate(item.destination)
                        },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                StatusBadge(item.category.label, colors.infoContainer, colors.onInfoContainer)
                                Text(item.badge, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

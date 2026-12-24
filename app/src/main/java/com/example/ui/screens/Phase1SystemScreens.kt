package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.ErpDates
import com.example.core.InstituteConstants
import com.example.core.ThemeMode
import com.example.domain.AuditLogDto
import com.example.domain.ErpDestination
import com.example.domain.InstituteSettingsDto
import com.example.domain.LiveDashboardMetrics
import com.example.domain.NotificationItemDto
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ItfiBrandCrest
import com.example.ui.components.ItfiCard
import com.example.ui.components.ItfiSearchBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalItfiColors
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.launch

@Composable
fun InstituteSettingsScreen(
    settings: InstituteSettingsDto?,
    themeMode: ThemeMode,
    isBusy: Boolean,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSave: (
        instituteName: String, tagline: String, address: String, phone: String, email: String,
        website: String, threshold: Int, year: Int, workStart: String, workEnd: String, graceMinutes: Int,
    ) -> Unit,
    onSeedOfficialCatalog: () -> Unit,
    onExportBackupJson: suspend () -> Result<String>,
    onImportBackupJson: (String) -> Unit,
    onShareFinancialCsv: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = LocalItfiColors.current
    var backupStatus by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                onExportBackupJson()
                    .onSuccess { json ->
                        runCatching {
                            context.contentResolver.openOutputStream(uri)?.use { out ->
                                out.write(json.toByteArray(Charsets.UTF_8))
                            }
                        }.onSuccess {
                            backupStatus = "Backup saved successfully."
                        }.onFailure { err ->
                            backupStatus = "Failed writing backup: ${err.localizedMessage}"
                        }
                    }
                    .onFailure { err ->
                        backupStatus = "Failed creating backup: ${err.localizedMessage}"
                    }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.onSuccess { raw ->
                if (!raw.isNullOrBlank()) {
                    onImportBackupJson(raw)
                    backupStatus = "Restore started from selected backup file."
                } else {
                    backupStatus = "Selected backup file is empty."
                }
            }.onFailure { err ->
                backupStatus = "Could not read backup file: ${err.localizedMessage}"
            }
        }
    }

    var name by remember(settings) { mutableStateOf(settings?.instituteName?.ifBlank { InstituteConstants.INSTITUTE_NAME } ?: InstituteConstants.INSTITUTE_NAME) }
    var tagline by remember(settings) { mutableStateOf(settings?.tagline?.ifBlank { InstituteConstants.TAGLINE } ?: InstituteConstants.TAGLINE) }
    var address by remember(settings) { mutableStateOf(settings?.address?.ifBlank { InstituteConstants.ADDRESS } ?: InstituteConstants.ADDRESS) }
    var phone by remember(settings) { mutableStateOf(settings?.phone?.ifBlank { InstituteConstants.PHONE } ?: InstituteConstants.PHONE) }
    var email by remember(settings) { mutableStateOf(settings?.email?.ifBlank { InstituteConstants.EMAIL } ?: InstituteConstants.EMAIL) }
    var website by remember(settings) { mutableStateOf(settings?.website?.ifBlank { InstituteConstants.WEBSITE } ?: InstituteConstants.WEBSITE) }
    var threshold by remember(settings) { mutableStateOf((settings?.attendanceWarningThreshold ?: InstituteConstants.DEFAULT_ATTENDANCE_WARNING_PCT.toLong()).toString()) }
    var ausbildungYear by remember(settings) { mutableStateOf((settings?.ausbildungProgramYear ?: InstituteConstants.DEFAULT_AUSBILDUNG_YEAR.toLong()).toString()) }
    var workStart by remember(settings) { mutableStateOf(settings?.workStartHHmm?.ifBlank { InstituteConstants.DEFAULT_WORK_START_HHMM } ?: InstituteConstants.DEFAULT_WORK_START_HHMM) }
    var workEnd by remember(settings) { mutableStateOf(settings?.workEndHHmm?.ifBlank { InstituteConstants.DEFAULT_WORK_END_HHMM } ?: InstituteConstants.DEFAULT_WORK_END_HHMM) }
    var grace by remember(settings) { mutableStateOf((settings?.lateGraceMinutes ?: InstituteConstants.DEFAULT_GRACE_MINUTES.toLong()).toString()) }

    LazyColumn(
        modifier = modifier.fillMaxSize().widthIn(max = 760.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Appearance / Theme Preference
        item {
            ItfiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Appearance & Theme", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text("Applies across the entire ERP and persists across restarts.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}"),
                            )
                        }
                    }
                }
            }
        }

        // Backup, Restore & Export (Zero-Permission SAF)
        item {
            ItfiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Backup, Restore & Data Export", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    }
                    Text(
                        "Export a full JSON snapshot of all local ERP records (students, staff, attendance, leaves, fees, expenses, payroll, certificates), restore from a previous backup, or share a financial CSV report.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (backupStatus != null) {
                        Text(backupStatus!!, style = MaterialTheme.typography.labelMedium, color = colors.success)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { exportLauncher.launch("itfi_erp_backup_${ErpDates.todayIso()}.json") },
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("settings_backup_export"),
                        ) {
                            Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Backup JSON")
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("settings_backup_restore"),
                        ) {
                            Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore")
                        }
                    }
                    OutlinedButton(
                        onClick = onShareFinancialCsv,
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_export_csv"),
                    ) {
                        Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export Financial Report (CSV)")
                    }
                }
            }
        }

        // Official Institutional Profile
        item {
            ItfiCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ItfiBrandCrest(sizeDp = 48)
                    Column {
                        Text("Official Institutional Profile", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text("Saved locally to Room SQLite • Logged to Audit Trail", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        item {
            ItfiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Institute Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(tagline, { tagline = it }, label = { Text("Official Tagline") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(address, { address = it }, label = { Text("Campus Address") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(phone, { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(website, { website = it }, label = { Text("Website") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Staff Working Hours & Attendance Rules (PKT)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(workStart, { workStart = it }, label = { Text("Start (HH:mm)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(workEnd, { workEnd = it }, label = { Text("End (HH:mm)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(grace, { grace = it.filter(Char::isDigit) }, label = { Text("Grace min") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(threshold, { threshold = it.filter(Char::isDigit) }, label = { Text("Alert (%)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(ausbildungYear, { ausbildungYear = it.filter(Char::isDigit) }, label = { Text("Ausbildung Year") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    }

                    Button(
                        onClick = {
                            onSave(
                                name, tagline, address, phone, email, website,
                                threshold.toIntOrNull() ?: 75, ausbildungYear.toIntOrNull() ?: 2026,
                                workStart, workEnd, grace.toIntOrNull() ?: 15,
                            )
                        },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_save_button"),
                    ) {
                        if (isBusy) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        else {
                            Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save Settings")
                        }
                    }
                    OutlinedButton(onClick = onSeedOfficialCatalog, enabled = !isBusy, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("Verify / Load 14 Official Courses")
                    }
                }
            }
        }

        // Security & Storage Architecture Disclosure
        item {
            ItfiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Security, contentDescription = null, tint = colors.warning)
                        Text("Security & Storage Notice", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    Text(
                        "• Direct-Launch Internal Mode: Login, sign-up, and verification have been removed per institute configuration. Anyone with access to this installed app can view and edit ERP records.\n" +
                            "• On-Device Persistence: All active records are stored locally in Room SQLite (itfi_erp_local.db) and persist across restarts.\n" +
                            "• Cloud Database Protection: Remote Firestore rules (firestore.rules) remain strictly locked (authentication required) so institute data is never exposed to the public internet. Take regular JSON backups above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // About & Developer Info
        item {
            ItfiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("About ITFI Institute ERP", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    Text("${InstituteConstants.INSTITUTE_NAME}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                    Text("${InstituteConstants.ADDRESS}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Phone: ${InstituteConstants.PHONE} • Email: ${InstituteConstants.EMAIL}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Website: ${InstituteConstants.WEBSITE}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Currency: PKR (Rs.) • Timezone: Asia/Karachi • Developer: ${InstituteConstants.OWNER_BOOTSTRAP_NAME}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = MaterialTheme.colorScheme.outline)
                }
            }
        }
    }
}

@Composable
fun AuditTrailScreen(logs: List<AuditLogDto>, modifier: Modifier = Modifier) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(logs, query) {
        if (query.isBlank()) logs
        else logs.filter { it.action.contains(query, true) || it.module.contains(query, true) || it.actorEmail.contains(query, true) || it.reason.contains(query, true) }
    }
    LazyColumn(modifier = modifier.fillMaxSize().widthIn(max = 880.dp), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ItfiSearchBar(query, { query = it }, "Search action, module, reason", testTag = "audit_search_input") }
        item { SectionHeader("Append-Only Audit Logs (${filtered.size})") }
        if (filtered.isEmpty()) {
            item { EmptyStatePanel(Icons.Outlined.History, "No Audit Entries Yet", "Student edits, attendance markings, fee entries, and settings changes appear permanently here.") }
        } else {
            items(filtered, key = { it.id }) { entry ->
                val dateText = entry.createdAt?.toDate()?.time?.let { ErpDates.formatDisplayDateTime(it) } ?: "Now"
                ItfiCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(entry.action, style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily), color = MaterialTheme.colorScheme.primary)
                            Text(dateText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("${entry.module} • ${entry.recordId}", style = MaterialTheme.typography.bodySmall)
                        if (entry.reason.isNotBlank()) Text(entry.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Source: ${entry.actorEmail}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsCenterScreen(
    metrics: LiveDashboardMetrics,
    announcements: List<NotificationItemDto>,
    isHrOrAdmin: Boolean,
    onPostAnnouncement: (String, String, String) -> Unit,
    onNavigate: (ErpDestination) -> Unit,
) {
    val colors = LocalItfiColors.current
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            if (isHrOrAdmin) {
                FloatingActionButton(onClick = { showAdd = true }) { Icon(Icons.Outlined.Add, contentDescription = "Post announcement") }
            }
        },
    ) { pad ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(pad).widthIn(max = 820.dp), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { SectionHeader("Alerts & Announcements") }
            if (metrics.pendingLeaveRequests > 0) {
                item {
                    ItfiCard(modifier = Modifier.fillMaxWidth(), onClick = { onNavigate(ErpDestination.LEAVE_MANAGEMENT) }) {
                        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = colors.warning)
                            Column {
                                Text("Pending Leave Requests", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                Text("${metrics.pendingLeaveRequests} employee leave request(s) awaiting decision.", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
            if (announcements.isEmpty() && metrics.pendingLeaveRequests == 0) {
                item { EmptyStatePanel(Icons.Outlined.NotificationsNone, "All Caught Up", "Institute announcements and operational reminders appear here.") }
            } else {
                items(announcements, key = { it.id }) { a ->
                    ItfiCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(a.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                StatusBadge(a.category, colors.infoContainer, colors.onInfoContainer)
                            }
                            Text(a.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var msg by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false }, title = { Text("Post Announcement") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(msg, { msg = it }, label = { Text("Message") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { Button(onClick = { onPostAnnouncement(title, msg, "ANNOUNCEMENT"); showAdd = false }) { Text("Publish") } },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }
}

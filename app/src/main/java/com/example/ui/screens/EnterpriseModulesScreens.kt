package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.ErpDates
import com.example.core.ErpMoney
import com.example.data.local.AcademicSessionEntity
import com.example.data.local.DocumentMetaEntity
import com.example.data.local.GermanProgressEntity
import com.example.data.local.InventoryAssetEntity
import com.example.data.local.SyncOperationEntity
import com.example.domain.SyncHealthSnapshot
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalItfiColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AcademicSessionsScreen(
    sessions: List<AcademicSessionEntity>,
    canManage: Boolean,
    onSaveSession: (String?, String, String, String, String, String, Boolean) -> Unit,
) {
    val colors = LocalItfiColors.current
    var showDialog by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            if (canManage) {
                FloatingActionButton(onClick = { showDialog = true }, modifier = Modifier.testTag("sessions_fab")) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add academic session")
                }
            }
        },
    ) { pad ->
        if (sessions.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)) {
                EmptyStatePanel(Icons.Outlined.CalendarMonth, "No Academic Sessions", "Create intake sessions (e.g., Spring 2027) and mark the active campus term.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(pad).padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(sessions, key = { it.id }) { s ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${s.code} · ${s.name}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text("${s.startDate} → ${s.endDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (s.isCurrent) StatusBadge("CURRENT", colors.successContainer, colors.onSuccessContainer)
                                StatusBadge(s.status, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var code by remember { mutableStateOf("2027-S1") }
        var name by remember { mutableStateOf("Spring 2027 Intake") }
        var start by remember { mutableStateOf(ErpDates.todayIso()) }
        var end by remember { mutableStateOf(ErpDates.todayIso()) }
        var status by remember { mutableStateOf("ACTIVE") }
        var makeCurrent by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("New Academic Session") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(code, { code = it }, label = { Text("Session Code") }, singleLine = true)
                    OutlinedTextField(name, { name = it }, label = { Text("Session Name") }, singleLine = true)
                    OutlinedTextField(start, { start = it }, label = { Text("Start Date (yyyy-MM-dd)") }, singleLine = true)
                    OutlinedTextField(end, { end = it }, label = { Text("End Date (yyyy-MM-dd)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("UPCOMING", "ACTIVE", "CLOSED").forEach { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                        }
                    }
                    FilterChip(selected = makeCurrent, onClick = { makeCurrent = !makeCurrent }, label = { Text("Set as Current Session") })
                }
            },
            confirmButton = {
                Button(onClick = { onSaveSession(null, code, name, start, end, status, makeCurrent); showDialog = false }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GermanLanguageCefrScreen(
    records: List<GermanProgressEntity>,
    onAddProgress: (String, String, String, String, Int, Int, Int, Int, String, String, String) -> Unit,
) {
    val colors = LocalItfiColors.current
    var showDialog by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showDialog = true }, modifier = Modifier.testTag("german_fab")) {
                Icon(Icons.Outlined.Add, contentDescription = "Add German CEFR evaluation")
            }
        },
    ) { pad ->
        if (records.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)) {
                EmptyStatePanel(Icons.Outlined.Translate, "No German CEFR Evaluations", "Track A1–B2 Hören, Lesen, Schreiben, and Sprechen mock exam scores for Goethe/TELC/ÖSD candidates.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(pad).padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(records, key = { it.id }) { rec ->
                    val avg = (rec.listeningScore + rec.readingScore + rec.writingScore + rec.speakingScore) / 4
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(rec.studentName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusBadge("${rec.cefrLevel} · ${rec.examTrack}", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                                    StatusBadge(
                                        rec.status,
                                        if (rec.status == "PASSED") colors.successContainer else colors.warningContainer,
                                        if (rec.status == "PASSED") colors.onSuccessContainer else colors.onWarningContainer,
                                    )
                                }
                            }
                            Text("Listening ${rec.listeningScore}% · Reading ${rec.readingScore}% · Writing ${rec.writingScore}% · Speaking ${rec.speakingScore}% (Avg $avg%)", style = MaterialTheme.typography.bodySmall)
                            if (rec.remarks.isNotBlank()) {
                                Text(rec.remarks, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var name by remember { mutableStateOf("") }
        var level by remember { mutableStateOf("B1") }
        var track by remember { mutableStateOf("GOETHE") }
        var l by remember { mutableStateOf("75") }
        var r by remember { mutableStateOf("78") }
        var w by remember { mutableStateOf("70") }
        var s by remember { mutableStateOf("72") }
        var remarks by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Add CEFR Mock Assessment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(name, { name = it }, label = { Text("Student Name") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("A1", "A2", "B1", "B2").forEach { lv ->
                            FilterChip(selected = level == lv, onClick = { level = lv }, label = { Text(lv) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("GOETHE", "TELC", "OSD").forEach { tr ->
                            FilterChip(selected = track == tr, onClick = { track = tr }, label = { Text(tr) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(l, { l = it }, label = { Text("Listen") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(r, { r = it }, label = { Text("Read") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(w, { w = it }, label = { Text("Write") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(s, { s = it }, label = { Text("Speak") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(remarks, { remarks = it }, label = { Text("Examiner Remarks") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val li = l.toIntOrNull() ?: 0
                    val ri = r.toIntOrNull() ?: 0
                    val wi = w.toIntOrNull() ?: 0
                    val si = s.toIntOrNull() ?: 0
                    val avg = (li + ri + wi + si) / 4
                    val st = if (avg >= 60) "PASSED" else "NEEDS_RETRY"
                    onAddProgress("", name, level, track, li, ri, wi, si, ErpDates.todayIso(), st, remarks)
                    showDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } },
        )
    }
}

/**
 * Zero-permission Document Vault using Android Storage Access Framework (`OpenDocument`).
 */
@Composable
fun DocumentVaultScreen(
    documents: List<DocumentMetaEntity>,
    onRegisterDocument: (String, String, String, String, String, String, Long, String) -> Unit,
) {
    val context = LocalContext.current
    var pendingTitle by remember { mutableStateOf("Student Document") }
    var pendingOwnerType by remember { mutableStateOf("STUDENT") }
    var pendingOwnerName by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "document"
            onRegisterDocument(pendingTitle, pendingOwnerType, "", pendingOwnerName, name, mime, 0L, uri.toString())
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(10.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Attach & Index Document", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                OutlinedTextField(pendingTitle, { pendingTitle = it }, label = { Text("Document Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(pendingOwnerName, { pendingOwnerName = it }, label = { Text("Person / Record Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("STUDENT", "STAFF", "FINANCE", "AUSBILDUNG").forEach { t ->
                        FilterChip(selected = pendingOwnerType == t, onClick = { pendingOwnerType = t }, label = { Text(t) })
                    }
                }
                Button(
                    onClick = { picker.launch(arrayOf("application/pdf", "image/*", "text/csv")) },
                    modifier = Modifier.fillMaxWidth().testTag("doc_pick_button"),
                ) {
                    Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text("Pick File (PDF / Image / CSV)")
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        if (documents.isEmpty()) {
            EmptyStatePanel(Icons.Outlined.FolderOpen, "Vault Is Empty", "Selected files are indexed locally and queued for Firebase Cloud Storage upload when connected.")
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(documents, key = { it.id }) { doc ->
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(doc.title, style = MaterialTheme.typography.labelLarge)
                                Text("${doc.ownerType} · ${doc.ownerName.ifBlank { "General" }} · ${doc.fileName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusBadge(doc.syncStatus, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InventoryAssetsScreen(
    assets: List<InventoryAssetEntity>,
    canManage: Boolean,
    onSaveAsset: (String?, String, String, String, Int, String, String, String, Long, String, String) -> Unit,
) {
    val colors = LocalItfiColors.current
    var showDialog by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            if (canManage) {
                FloatingActionButton(onClick = { showDialog = true }, modifier = Modifier.testTag("assets_fab")) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add inventory asset")
                }
            }
        },
    ) { pad ->
        if (assets.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)) {
                EmptyStatePanel(Icons.Outlined.Inventory2, "No Assets Logged", "Track computers, projectors, furniture, networking gear, and books across classrooms.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(pad).padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(assets, key = { it.id }) { a ->
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${a.assetTag} · ${a.name}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                StatusBadge(
                                    a.condition,
                                    if (a.condition == "GOOD") colors.successContainer else colors.warningContainer,
                                    if (a.condition == "GOOD") colors.onSuccessContainer else colors.onWarningContainer,
                                )
                            }
                            Text("${a.category} · Qty ${a.quantity} · ${a.location}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (a.purchaseCostPaisa > 0L) {
                                Text("Value: ${ErpMoney.formatRs(a.purchaseCostPaisa)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var tag by remember { mutableStateOf("ITFI-PC-01") }
        var name by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf("COMPUTER") }
        var qty by remember { mutableStateOf("1") }
        var loc by remember { mutableStateOf("Lab 1") }
        var costRs by remember { mutableStateOf("0") }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Add Institute Asset") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(tag, { tag = it }, label = { Text("Asset Tag") }, singleLine = true)
                    OutlinedTextField(name, { name = it }, label = { Text("Item Name") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("COMPUTER", "FURNITURE", "NETWORK", "BOOKS").forEach { c ->
                            FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c) })
                        }
                    }
                    OutlinedTextField(qty, { qty = it }, label = { Text("Quantity") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(loc, { loc = it }, label = { Text("Location / Lab") }, singleLine = true)
                    OutlinedTextField(costRs, { costRs = it }, label = { Text("Purchase Cost (PKR)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val cost = ErpMoney.parsePaisa(costRs) ?: 0L
                    onSaveAsset(null, tag, name, cat, qty.toIntOrNull() ?: 1, "GOOD", loc, "", cost, ErpDates.todayIso(), "")
                    showDialog = false
                }) { Text("Save Asset") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun SyncCenterScreen(
    health: SyncHealthSnapshot,
    operations: List<SyncOperationEntity>,
    onSyncNow: () -> Unit,
    onRetryFailed: () -> Unit,
) {
    val colors = LocalItfiColors.current
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(10.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(Modifier.weight(1f)) {
                        Text("Offline-First Sync Status", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text(health.summaryLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text(
                    text = "Pending: ${health.pendingCount} · Failed: ${health.failedCount} · Conflicts: ${health.conflictCount} · Last synced: ${health.lastSyncedAtMs?.let { ErpDates.formatDisplayDateTime(it) } ?: "Never"}",
                    style = MaterialTheme.typography.labelMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = onSyncNow, modifier = Modifier.weight(1f).testTag("sync_now_button")) {
                        Icon(Icons.Outlined.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Sync Now")
                    }
                    OutlinedButton(onClick = onRetryFailed, modifier = Modifier.weight(1f).testTag("sync_retry_button")) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Retry Failed")
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        if (operations.isEmpty()) {
            EmptyStatePanel(Icons.Outlined.CloudSync, "Sync Queue Clear", "All offline mutations generate unique operation IDs for safe, duplicate-free cloud sync.")
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(operations, key = { it.operationId }) { op ->
                    val badge = when (op.status) {
                        "SYNCED" -> colors.successContainer to colors.onSuccessContainer
                        "FAILED", "CONFLICT" -> colors.dangerContainer to colors.onDangerContainer
                        else -> colors.warningContainer to colors.onWarningContainer
                    }
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${op.operation} · ${op.entityType}", style = MaterialTheme.typography.labelLarge)
                                StatusBadge(op.status, badge.first, badge.second)
                            }
                            Text("Op ID: ${op.operationId.take(12)}… · Retries: ${op.retryCount}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            op.lastError?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = colors.danger)
                            }
                        }
                    }
                }
            }
        }
    }
}

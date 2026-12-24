package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.AttendanceEntry
import com.example.domain.AttendanceStatus
import com.example.domain.Batch
import com.example.domain.BusinessRules
import com.example.domain.StaffAttendanceEntry
import com.example.domain.StaffMember
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ItfiCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalItfiColors
import com.example.ui.theme.MonoFontFamily

@Composable
fun AttendanceScreen(
    currentUser: StaffMember,
    batches: List<Batch>,
    selectedBatchId: String,
    attendanceByBatch: Map<String, List<AttendanceEntry>>,
    staffAttendance: List<StaffAttendanceEntry>,
    pendingSyncCount: Int,
    onSelectBatch: (String) -> Unit,
    onMarkAttendance: (batchId: String, studentId: String, status: AttendanceStatus) -> Unit,
    onMarkAllPresent: (batchId: String) -> Unit,
    onSyncQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val activeBatches = remember(batches) { batches.filter { it.active } }
    val entries = attendanceByBatch[selectedBatchId].orEmpty()
    val canEditBatch = BusinessRules.canMarkBatch(currentUser, selectedBatchId)
    val colors = LocalItfiColors.current

    Column(modifier = modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Student Roll Call") },
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Staff Logs") },
            )
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Batch selector chips
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        activeBatches.forEach { batch ->
                            FilterChip(
                                selected = batch.id == selectedBatchId,
                                onClick = { onSelectBatch(batch.id) },
                                label = { Text("${batch.code} • ${batch.room}") },
                                modifier = Modifier.testTag("batch_chip_${batch.code}"),
                            )
                        }
                    }
                }

                // Offline Queue & Bulk Actions Bar
                item {
                    ItfiCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = if (pendingSyncCount > 0) Icons.Outlined.CloudUpload else Icons.Outlined.CloudDone,
                                contentDescription = null,
                                tint = if (pendingSyncCount > 0) colors.warning else colors.success,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (pendingSyncCount > 0) {
                                        "$pendingSyncCount offline changes queued"
                                    } else {
                                        "Roll call synced (Dec 23)"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = if (canEditBatch) {
                                        "Rule 8: Re-marks are logged as corrections."
                                    } else {
                                        "Read-only: Batch not assigned to your role."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (pendingSyncCount > 0) {
                                Button(
                                    onClick = onSyncQueue,
                                    modifier = Modifier.testTag("sync_now_button"),
                                ) {
                                    Text("Sync")
                                }
                            } else if (canEditBatch && entries.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = { onMarkAllPresent(selectedBatchId) },
                                    modifier = Modifier.testTag("mark_all_present_button"),
                                ) {
                                    Icon(Icons.Outlined.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text("All P")
                                }
                            }
                        }
                    }
                }

                if (!canEditBatch) {
                    item {
                        Surface(
                            color = colors.warningContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Outlined.Lock, contentDescription = null, tint = colors.onWarningContainer)
                                Text(
                                    text = "${currentUser.role.displayName} cannot modify this batch's roll call.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onWarningContainer,
                                )
                            }
                        }
                    }
                }

                if (entries.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Outlined.Schedule,
                            title = "No roster loaded",
                            message = "Select an active batch with enrolled students.",
                        )
                    }
                } else {
                    items(entries, key = { "${selectedBatchId}_${it.studentId}" }) { entry ->
                        AttendanceRowCard(
                            entry = entry,
                            enabled = canEditBatch,
                            onStatusChange = { newStatus ->
                                onMarkAttendance(selectedBatchId, entry.studentId, newStatus)
                            },
                        )
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(staffAttendance, key = { it.staffId }) { record ->
                    StaffAttendanceCard(record)
                }
            }
        }
    }
}

@Composable
private fun AttendanceRowCard(
    entry: AttendanceEntry,
    enabled: Boolean,
    onStatusChange: (AttendanceStatus) -> Unit,
) {
    val colors = LocalItfiColors.current
    ItfiCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.studentName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildString {
                            append(entry.rollNumber)
                            if (entry.remarks.isNotBlank()) append(" • ${entry.remarks}")
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (entry.correctionCount > 0) {
                        StatusBadge(
                            label = "Edited ×${entry.correctionCount}",
                            containerColor = colors.warningContainer,
                            contentColor = colors.onWarningContainer,
                        )
                    }
                    if (!entry.synced) {
                        StatusBadge(
                            label = "Queued",
                            containerColor = colors.infoContainer,
                            contentColor = colors.onInfoContainer,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AttendanceStatus.entries.forEach { status ->
                    val isSelected = entry.status == status
                    val (activeBg, activeFg) = when (status) {
                        AttendanceStatus.PRESENT -> colors.success to Color.White
                        AttendanceStatus.ABSENT -> colors.danger to Color.White
                        AttendanceStatus.LATE -> colors.warning to Color.White
                        AttendanceStatus.EXCUSED -> colors.info to Color.White
                    }
                    Surface(
                        onClick = { if (enabled) onStatusChange(status) },
                        enabled = enabled,
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) activeBg else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .height(48.dp)
                            .testTag("att_${entry.studentId}_${status.shortCode}"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = status.shortCode,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelected) activeFg else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.size(3.dp))
                            Text(
                                text = status.label.take(4),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) activeFg.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StaffAttendanceCard(record: StaffAttendanceEntry) {
    val colors = LocalItfiColors.current
    val (bg, fg) = when (record.status) {
        AttendanceStatus.PRESENT -> colors.successContainer to colors.onSuccessContainer
        AttendanceStatus.LATE -> colors.warningContainer to colors.onWarningContainer
        AttendanceStatus.ABSENT -> colors.dangerContainer to colors.onDangerContainer
        AttendanceStatus.EXCUSED -> colors.infoContainer to colors.onInfoContainer
    }
    ItfiCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(record.fullName, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${record.role.displayName} • ${record.date}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "IN ${record.checkIn}   OUT ${record.checkOut.ifBlank { "--:--" }}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            StatusBadge(label = record.status.label, containerColor = bg, contentColor = fg)
        }
    }
}

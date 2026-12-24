package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.AppScreen
import com.example.domain.InstituteUiState
import com.example.ui.components.ItfiBrandCrest
import com.example.ui.components.SyncStatusPill
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.BatchesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.PaymentsScreen
import com.example.ui.screens.ReceiptsScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.StaffScreen
import com.example.ui.screens.StudentsScreen
import com.example.ui.theme.ItfiInstituteTheme

private data class NavItem(
    val screen: AppScreen,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
)

private val PrimaryBottomNavItems = listOf(
    NavItem(AppScreen.DASHBOARD, "Home", Icons.Outlined.Dashboard, Icons.Filled.Dashboard),
    NavItem(AppScreen.STUDENTS, "Students", Icons.Outlined.School, Icons.Filled.School),
    NavItem(AppScreen.ATTENDANCE, "Attendance", Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth),
    NavItem(AppScreen.PAYMENTS, "Payments", Icons.Outlined.Payments, Icons.Filled.Payments),
)

private val SecondaryModuleItems = listOf(
    NavItem(AppScreen.BATCHES, "Batches & Courses", Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth),
    NavItem(AppScreen.EXPENSES, "Expenses", Icons.Outlined.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    NavItem(AppScreen.REPORTS, "Reports & Analytics", Icons.Outlined.Assessment, Icons.Outlined.Assessment),
    NavItem(AppScreen.STAFF, "Staff & Roles", Icons.Outlined.Groups, Icons.Outlined.Groups),
    NavItem(AppScreen.RECEIPTS, "Receipts Archive", Icons.AutoMirrored.Outlined.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong),
)

@Composable
fun ItfiApp(
    viewModel: ItfiViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val isDark = state.darkThemeOverride ?: systemDark

    ItfiInstituteTheme(darkTheme = isDark) {
        val metrics = remember(state.students, state.batches, state.attendanceByBatch, state.payments, state.expenses, state.pendingSyncItems) {
            viewModel.computeMetrics(state)
        }
        AuthenticatedShell(
            state = state,
            isDark = isDark,
            onToggleTheme = { viewModel.toggleTheme(systemDark) },
            onNavigate = viewModel::navigateTo,
            onBack = { viewModel.navigateBack() },
            onSyncNow = viewModel::syncPendingQueue,
            onDismissBanner = viewModel::dismissBanner,
            onSignOut = viewModel::signOut,
            content = {
                ScreenHost(
                    state = state,
                    metrics = metrics,
                    viewModel = viewModel,
                )
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthenticatedShell(
    state: InstituteUiState,
    isDark: Boolean,
    onToggleTheme: () -> Unit,
    onNavigate: (AppScreen) -> Unit,
    onBack: () -> Unit,
    onSyncNow: () -> Unit,
    onDismissBanner: () -> Unit,
    onSignOut: () -> Unit,
    content: @Composable () -> Unit,
) {
    var showMoreSheet by remember { mutableStateOf(false) }
    val isSecondaryScreen = SecondaryModuleItems.any { it.screen == state.currentScreen }

    if (state.currentScreen != AppScreen.DASHBOARD) {
        BackHandler(enabled = true) { onBack() }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    navigationIcon = {
                        if (isSecondaryScreen) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("topbar_back_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = "Navigate back",
                                )
                            }
                        } else {
                            Box(modifier = Modifier.padding(start = 12.dp, end = 4.dp)) {
                                ItfiBrandCrest(sizeDp = 34)
                            }
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = if (state.currentScreen == AppScreen.DASHBOARD) "ITFI Institute" else state.currentScreen.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (state.isPreviewMode) "Kharian Campus • Preview" else state.currentUser.role.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    actions = {
                        SyncStatusPill(
                            syncState = state.syncState,
                            pendingCount = state.pendingSyncItems,
                            onClick = onSyncNow,
                        )
                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier.testTag("topbar_theme_toggle"),
                        ) {
                            Icon(
                                imageVector = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                contentDescription = "Toggle theme",
                            )
                        }
                    },
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        PrimaryBottomNavItems.forEach { item ->
                            val selected = state.currentScreen == item.screen
                            NavigationBarItem(
                                selected = selected,
                                onClick = { onNavigate(item.screen) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.icon,
                                        contentDescription = item.label,
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${item.screen.name.lowercase()}"),
                            )
                        }
                        NavigationBarItem(
                            selected = isSecondaryScreen,
                            onClick = { showMoreSheet = true },
                            icon = {
                                Icon(
                                    imageVector = if (isSecondaryScreen) Icons.Filled.MoreHoriz else Icons.Outlined.MoreHoriz,
                                    contentDescription = "More modules",
                                )
                            },
                            label = { Text("More", maxLines = 1) },
                            modifier = Modifier.testTag("nav_more"),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        PrimaryBottomNavItems.forEach { item ->
                            val selected = state.currentScreen == item.screen
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onNavigate(item.screen) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.icon,
                                        contentDescription = item.label,
                                    )
                                },
                                label = { Text(item.label) },
                            )
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp))
                        SecondaryModuleItems.forEach { item ->
                            val selected = state.currentScreen == item.screen
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onNavigate(item.screen) },
                                icon = {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.label,
                                    )
                                },
                                label = { Text(item.screen.shortLabel) },
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        NavigationRailItem(
                            selected = false,
                            onClick = onSignOut,
                            icon = { Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = "Sign out") },
                            label = { Text("Exit") },
                        )
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    content()
                }
            }
        }
    }

    if (showMoreSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showMoreSheet = false },
            sheetState = sheetState,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                Text(
                    text = "Institute Modules",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                SecondaryModuleItems.forEach { item ->
                    val selected = state.currentScreen == item.screen
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showMoreSheet = false
                                onNavigate(item.screen)
                            }
                            .padding(vertical = 14.dp)
                            .testTag("more_item_${item.screen.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showMoreSheet = false
                            onSignOut()
                        }
                        .padding(vertical = 14.dp)
                        .testTag("sign_out_action"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Logout,
                        contentDescription = "Sign out",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "Sign Out (Return to Login)",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun ScreenHost(
    state: InstituteUiState,
    metrics: com.example.domain.DashboardMetrics,
    viewModel: ItfiViewModel,
) {
    when (state.currentScreen) {
        AppScreen.DASHBOARD -> DashboardScreen(
            state = state,
            metrics = metrics,
            onNavigate = { viewModel.navigateTo(it) },
            onSyncNow = viewModel::syncPendingQueue,
            onDismissBanner = viewModel::dismissBanner,
        )
        AppScreen.STUDENTS -> StudentsScreen(
            students = state.students,
            batches = state.batches,
            onRegisterStudent = viewModel::registerStudent,
            onCollectFeeForStudent = { viewModel.navigateTo(AppScreen.PAYMENTS) },
        )
        AppScreen.ATTENDANCE -> AttendanceScreen(
            currentUser = state.currentUser,
            batches = state.batches,
            selectedBatchId = state.selectedBatchId,
            attendanceByBatch = state.attendanceByBatch,
            staffAttendance = state.staffAttendance,
            pendingSyncCount = state.pendingSyncItems,
            onSelectBatch = viewModel::selectAttendanceBatch,
            onMarkAttendance = viewModel::markStudentAttendance,
            onMarkAllPresent = viewModel::markAllPresent,
            onSyncQueue = viewModel::syncPendingQueue,
        )
        AppScreen.PAYMENTS -> PaymentsScreen(
            payments = state.payments,
            students = state.students,
            onRecordPayment = viewModel::recordPayment,
            onVoidPayment = viewModel::voidPayment,
            onOpenReceipt = viewModel::selectReceipt,
        )
        AppScreen.BATCHES -> BatchesScreen(
            batches = state.batches,
            courses = state.courses,
            onOpenBatchAttendance = { batchId ->
                viewModel.selectAttendanceBatch(batchId)
                viewModel.navigateTo(AppScreen.ATTENDANCE)
            },
        )
        AppScreen.EXPENSES -> ExpensesScreen(
            expenses = state.expenses,
            onAddExpense = viewModel::addExpense,
            onVoidExpense = viewModel::voidExpense,
        )
        AppScreen.REPORTS -> ReportsScreen(
            students = state.students,
            payments = state.payments,
            expenses = state.expenses,
            monthlyFinance = state.monthlyFinance,
        )
        AppScreen.STAFF -> StaffScreen(
            currentUser = state.currentUser,
            staff = state.staff,
            onToggleActive = viewModel::toggleStaffActive,
            onAddStaff = viewModel::addStaffMember,
            onSwitchPreviewRole = viewModel::switchRoleForPreview,
        )
        AppScreen.RECEIPTS -> ReceiptsScreen(
            payments = state.payments,
            selectedReceiptId = state.selectedReceiptId,
            onMarkReprint = viewModel::incrementReceiptPrint,
        )
        AppScreen.LOGIN -> Unit
    }
}

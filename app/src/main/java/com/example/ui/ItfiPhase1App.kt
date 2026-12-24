package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.core.InstituteConstants
import com.example.core.RecentSearchStore
import com.example.core.ThemeMode
import com.example.core.ThemePreferenceStore
import com.example.data.local.ItfiLocalDatabase
import com.example.domain.ErpDestination
import com.example.ui.components.ItfiBrandCrest
import com.example.ui.components.StatusBadge
import com.example.ui.screens.AdmissionsLiveScreen
import com.example.ui.screens.AuditTrailScreen
import com.example.ui.screens.AusbildungLiveScreen
import com.example.ui.screens.BatchesAndTimetableLiveScreen
import com.example.ui.screens.CashbookLiveScreen
import com.example.ui.screens.CertificatesLiveScreen
import com.example.ui.screens.CoursesLiveScreen
import com.example.ui.screens.ExamsLiveScreen
import com.example.ui.screens.ExpensesLiveScreen
import com.example.ui.screens.GlobalSearchLiveScreen
import com.example.ui.screens.InstituteSettingsScreen
import com.example.ui.screens.ItfiSplashScreen
import com.example.ui.screens.LeaveManagementLiveScreen
import com.example.ui.screens.NotificationsCenterScreen
import com.example.ui.screens.PaymentsLiveScreen
import com.example.ui.screens.PayrollLiveScreen
import com.example.ui.screens.Phase1DashboardScreen
import com.example.ui.screens.ReportsLiveScreen
import com.example.ui.screens.StaffManagementLiveScreen
import com.example.ui.screens.StudentAttendanceLiveScreen
import com.example.ui.screens.StudentsLiveScreen
import com.example.ui.screens.TeacherAttendanceLiveScreen
import com.example.ui.theme.ItfiInstituteTheme
import com.example.ui.theme.LocalItfiColors
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.credentials.CredentialManager
import com.example.core.PermissionEngine
import com.example.core.friendlyFirestoreMessage
import com.example.data.remote.GoogleAuthHelper
import com.example.data.remote.UserAccountRepository
import com.example.data.sync.ErpSyncScheduler
import com.example.domain.AccountStatus
import com.example.domain.ErpRole
import com.example.domain.UserAccountDto
import com.example.ui.screens.AcademicSessionsScreen
import com.example.ui.screens.AccountStatusGateScreen
import com.example.ui.screens.DocumentVaultScreen
import com.example.ui.screens.FeePlansAndInvoicesScreen
import com.example.ui.screens.GeneralLedgerStatementsScreen
import com.example.ui.screens.GermanLanguageCefrScreen
import com.example.ui.screens.InventoryAssetsScreen
import com.example.ui.screens.ItfiSignInScreen
import com.example.ui.screens.SyncCenterScreen
import com.example.ui.screens.UserAccountsAndPermissionsScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

/**
 * Enterprise root entry point for ITFI Institute ERP.
 * Flow: Branded Splash -> Firebase Google Sign-In Gate (Credential Manager) ->
 * Account Approval/Status Gate -> Role-Filtered Responsive ERP Workspace (Room + Cloud Sync).
 */
@Composable
fun ItfiPhase1App() {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val themeStore = remember(appContext) { ThemePreferenceStore(appContext) }
    val themeMode by themeStore.themeMode.collectAsStateWithLifecycle()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val userRepo = remember(appContext) { UserAccountRepository(appContext) }

    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val cycleTheme = { themeStore.cycleTheme(isDark) }

    var currentFirebaseUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var userProfile by remember { mutableStateOf<UserAccountDto?>(null) }
    var profileLoading by remember { mutableStateOf(false) }
    var profileError by remember { mutableStateOf<String?>(null) }
    var refreshTick by remember { mutableStateOf(0) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentFirebaseUser = auth.currentUser
            if (auth.currentUser == null) {
                userProfile = null
                profileError = null
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    // Attempt silent Google Sign-In once on cold start
    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            GoogleAuthHelper.attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = { currentFirebaseUser = Firebase.auth.currentUser },
                onUnauthenticated = { /* Show interactive button */ },
            )
        }
    }

    // Bootstrap & load Firestore user profile when authenticated
    LaunchedEffect(currentFirebaseUser?.uid, refreshTick) {
        val user = currentFirebaseUser ?: return@LaunchedEffect
        profileLoading = true
        profileError = null
        userRepo.ensureUserProfile(user)
            .onSuccess { profile ->
                userProfile = profile
                if (PermissionEngine.isActive(profile)) {
                    ErpSyncScheduler.schedulePeriodicSync(appContext)
                }
            }
            .onFailure { err ->
                profileError = friendlyFirestoreMessage(err, "Unable to verify account profile in cloud.")
            }
        profileLoading = false
    }

    // Real-time user profile updates (role changes / deactivation)
    LaunchedEffect(currentFirebaseUser?.uid) {
        val uid = currentFirebaseUser?.uid ?: return@LaunchedEffect
        try {
            userRepo.observeCurrentUserProfile(uid).collect { live ->
                if (live != null) userProfile = live
            }
        } catch (_: Exception) {
            // Handled via structured logger inside repository
        }
    }

    ItfiInstituteTheme(darkTheme = isDark) {
        val signedInUser = currentFirebaseUser
        when {
            signedInUser == null -> ItfiSignInScreen(
                isLoading = isSigningIn,
                errorMessage = authError,
                onGoogleSignInClick = {
                    isSigningIn = true
                    authError = null
                    GoogleAuthHelper.signInWithGoogleInteractive(
                        context = context,
                        credentialManager = credentialManager,
                        scope = scope,
                        onAuthSuccess = {
                            isSigningIn = false
                            currentFirebaseUser = Firebase.auth.currentUser
                        },
                        onAuthCancelled = { isSigningIn = false },
                        onAuthError = { msg ->
                            isSigningIn = false
                            authError = msg
                        },
                    )
                },
                onRetryClearError = { authError = null },
            )
            profileLoading && userProfile == null -> ItfiSplashScreen(
                isError = false,
                errorMessage = null,
                statusText = "Verifying account permissions…",
                onRetry = { refreshTick++ },
            )
            userProfile == null -> AccountStatusGateScreen(
                account = null,
                isDeactivated = false,
                errorMessage = profileError ?: "Could not load account profile.",
                onRefresh = { refreshTick++ },
                onSignOut = {
                    GoogleAuthHelper.signOut(credentialManager, scope) {
                        currentFirebaseUser = null
                        userProfile = null
                    }
                },
            )
            userProfile!!.parsedStatus == AccountStatus.DEACTIVATED -> AccountStatusGateScreen(
                account = userProfile,
                isDeactivated = true,
                errorMessage = null,
                onRefresh = { refreshTick++ },
                onSignOut = {
                    GoogleAuthHelper.signOut(credentialManager, scope) {
                        currentFirebaseUser = null
                        userProfile = null
                    }
                },
            )
            !PermissionEngine.isActive(userProfile) -> AccountStatusGateScreen(
                account = userProfile,
                isDeactivated = false,
                errorMessage = null,
                onRefresh = { refreshTick++ },
                onSignOut = {
                    GoogleAuthHelper.signOut(credentialManager, scope) {
                        currentFirebaseUser = null
                        userProfile = null
                    }
                },
            )
            else -> {
                val activeAccount = userProfile!!
                key(signedInUser.uid) {
                    val viewModel: ErpPhase1ViewModel = viewModel(
                        key = signedInUser.uid,
                        factory = viewModelFactory {
                            initializer {
                                val db = ItfiLocalDatabase.getInstance(appContext)
                                ErpPhase1ViewModel(db = db)
                            }
                        },
                    )
                    val startupState by viewModel.startupState.collectAsStateWithLifecycle()
                    val startupStatus by viewModel.startupStatusText.collectAsStateWithLifecycle()

                    Crossfade(
                        targetState = startupState,
                        animationSpec = tween(durationMillis = 300),
                        label = "startup_crossfade",
                    ) { state ->
                        when (state) {
                            is StartupState.Initializing -> ItfiSplashScreen(
                                isError = false,
                                errorMessage = null,
                                statusText = startupStatus,
                                onRetry = viewModel::initializeWorkspace,
                            )
                            is StartupState.Failed -> ItfiSplashScreen(
                                isError = true,
                                errorMessage = state.message,
                                statusText = startupStatus,
                                onRetry = viewModel::initializeWorkspace,
                            )
                            StartupState.Ready -> ErpWorkspaceRoot(
                                viewModel = viewModel,
                                activeAccount = activeAccount,
                                userRepo = userRepo,
                                themeMode = themeMode,
                                isDark = isDark,
                                onSetThemeMode = themeStore::setThemeMode,
                                onToggleTheme = cycleTheme,
                                onSignOut = {
                                    GoogleAuthHelper.signOut(credentialManager, scope) {
                                        currentFirebaseUser = null
                                        userProfile = null
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ErpWorkspaceRoot(
    viewModel: ErpPhase1ViewModel,
    activeAccount: UserAccountDto,
    userRepo: UserAccountRepository,
    themeMode: ThemeMode,
    isDark: Boolean,
    onSetThemeMode: (ThemeMode) -> Unit,
    onToggleTheme: () -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val recentSearchStore = remember(context.applicationContext) { RecentSearchStore(context.applicationContext) }
    val recentSearches by recentSearchStore.recentQueries.collectAsStateWithLifecycle()

    val account = activeAccount
    val isAdmin = PermissionEngine.canManageUsers(account)
    val isHrOrAdmin = PermissionEngine.canManageHr(account)
    val isFinance = PermissionEngine.canManageFinance(account)
    var cloudUsers by remember { mutableStateOf<List<UserAccountDto>>(emptyList()) }
    LaunchedEffect(account.uid, isHrOrAdmin) {
        if (isHrOrAdmin) {
            try {
                userRepo.observeAllUsers(account.uid).collect { cloudUsers = it }
            } catch (_: Exception) { /* Logged in repo */ }
        }
    }

    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val dateFilter by viewModel.dateFilter.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val courses by viewModel.courses.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val employees by viewModel.employees.collectAsStateWithLifecycle()
    val staffAttendance by viewModel.staffAttendance.collectAsStateWithLifecycle()
    val leaves by viewModel.leaves.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val enquiries by viewModel.enquiries.collectAsStateWithLifecycle()
    val batches by viewModel.batches.collectAsStateWithLifecycle()
    val studentAttendance by viewModel.studentAttendance.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val payroll by viewModel.payroll.collectAsStateWithLifecycle()
    val exams by viewModel.exams.collectAsStateWithLifecycle()
    val examResults by viewModel.examResults.collectAsStateWithLifecycle()
    val certificates by viewModel.certificates.collectAsStateWithLifecycle()
    val ausbildung by viewModel.ausbildung.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val pendingOutboxCount by viewModel.pendingOutboxCount.collectAsStateWithLifecycle()
    val chartOfAccounts by viewModel.chartOfAccounts.collectAsStateWithLifecycle()
    val feePlans by viewModel.feePlans.collectAsStateWithLifecycle()
    val invoices by viewModel.invoices.collectAsStateWithLifecycle()
    val installments by viewModel.installments.collectAsStateWithLifecycle()
    val discounts by viewModel.discounts.collectAsStateWithLifecycle()
    val refunds by viewModel.refunds.collectAsStateWithLifecycle()
    val journalEntries by viewModel.journalEntries.collectAsStateWithLifecycle()
    val financialStatements by viewModel.financialStatements.collectAsStateWithLifecycle()
    val academicSessions by viewModel.academicSessions.collectAsStateWithLifecycle()
    val germanProgress by viewModel.germanProgress.collectAsStateWithLifecycle()
    val documents by viewModel.documents.collectAsStateWithLifecycle()
    val assets by viewModel.assets.collectAsStateWithLifecycle()
    val syncOperations by viewModel.syncOperations.collectAsStateWithLifecycle()
    val syncHealth by viewModel.syncHealth.collectAsStateWithLifecycle()
    val currentDestination by viewModel.currentDestination.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val actionError by viewModel.actionError.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionMessage, actionError) {
        val msg = actionError ?: actionMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val activeDestinations = remember(account) {
        PermissionEngine.allowedDestinations(account)
    }

    ResponsiveErpShell(
        account = account,
        syncHealthLabel = syncHealth.summaryLabel,
        themeMode = themeMode,
        isDark = isDark,
        currentDestination = currentDestination,
        allowedDestinations = activeDestinations,
        snackbarHostState = snackbarHostState,
        onSetThemeMode = onSetThemeMode,
        onToggleTheme = onToggleTheme,
        onNavigate = viewModel::navigateTo,
        onBackToDashboard = viewModel::navigateBackToDashboard,
        onSignOut = onSignOut,
    ) {
        when (currentDestination) {
            ErpDestination.DASHBOARD -> Phase1DashboardScreen(
                account = account,
                isAdmin = true,
                settings = settings,
                metrics = metrics,
                dateFilter = dateFilter,
                courses = courses,
                recentLogs = auditLogs,
                pendingOutboxCount = pendingOutboxCount,
                isBusy = isBusy,
                onSelectDateFilter = viewModel::setDateFilter,
                onInitializeInstitute = viewModel::initializeOfficialInstitute,
                onNavigate = viewModel::navigateTo,
            )
            ErpDestination.GLOBAL_SEARCH -> GlobalSearchLiveScreen(
                students = students,
                employees = employees,
                courses = courses,
                batches = batches,
                payments = payments,
                staffAttendance = staffAttendance,
                certificates = certificates,
                allowedDestinations = activeDestinations,
                recentQueries = recentSearches,
                onRecordQuery = recentSearchStore::recordQuery,
                onRemoveQuery = recentSearchStore::removeQuery,
                onClearHistory = recentSearchStore::clearAll,
                onNavigate = viewModel::navigateTo,
            )
            ErpDestination.TEACHER_ATTENDANCE -> TeacherAttendanceLiveScreen(
                currentAccount = account,
                isHrOrAdmin = true,
                settings = settings,
                employees = employees,
                attendanceRecords = staffAttendance,
                isBusy = isBusy,
                onCheckIn = viewModel::staffSelfCheckIn,
                onCheckOut = viewModel::staffSelfCheckOut,
                onAdminCorrect = viewModel::adminCorrectStaffAttendance,
                onMarkHoliday = viewModel::markHolidayForAll,
            )
            ErpDestination.EMPLOYEES -> StaffManagementLiveScreen(
                employees = employees,
                users = emptyList(),
                attendance = staffAttendance,
                leaves = leaves,
                payroll = payroll,
                canManage = true,
                isBusy = isBusy,
                onSaveEmployee = viewModel::saveEmployee,
                onSetStatus = viewModel::setEmployeeStatus,
            )
            ErpDestination.LEAVE_MANAGEMENT -> LeaveManagementLiveScreen(
                currentAccount = account,
                myEmployee = employees.firstOrNull { it.isActive },
                leaves = leaves,
                isHrOrAdmin = true,
                isBusy = isBusy,
                onSubmitLeave = viewModel::submitLeave,
                onReviewLeave = viewModel::reviewLeave,
            )
            ErpDestination.USER_ACCOUNTS -> UserAccountsAndPermissionsScreen(
                users = cloudUsers,
                currentAccount = account,
                isBusy = isBusy,
                onUpdateAccess = { target, role, status, perms, reason ->
                    scope.launch {
                        userRepo.updateUserRoleAndAccess(target, role, status, perms, reason)
                            .onSuccess { viewModel.notifyMessage("Access updated for ${target.displayName}.") }
                            .onFailure { viewModel.notifyError(friendlyFirestoreMessage(it)) }
                    }
                },
            )
            ErpDestination.STUDENTS -> StudentsLiveScreen(
                students = students,
                payments = payments,
                attendance = studentAttendance,
                canCreate = true,
                onAddStudent = viewModel::addStudent,
                onUpdateStudent = viewModel::updateStudent,
                onUpdateStatus = viewModel::updateStudentStatus,
                onDeleteStudent = viewModel::deleteStudent,
            )
            ErpDestination.ADMISSIONS -> AdmissionsLiveScreen(
                enquiries = enquiries,
                onAddEnquiry = viewModel::addEnquiry,
                onConvertToStudent = viewModel::convertEnquiryToStudent,
            )
            ErpDestination.COURSES -> CoursesLiveScreen(
                courses = courses,
                canManage = true,
                onSaveCourse = { existingId, code, name, category, fee1, fee2, fee3, status ->
                    viewModel.saveCourse(existingId, code, name, category, "", status, fee1, fee2, fee3)
                },
                onSeedOfficial = viewModel::initializeOfficialInstitute,
            )
            ErpDestination.BATCHES -> BatchesAndTimetableLiveScreen(
                batches = batches,
                employees = employees,
                isTimetableView = false,
                canManage = true,
                onSaveBatch = { existingId, code, name, courseName, _, trainerName, schedule, room, cap, status ->
                    viewModel.saveBatch(existingId, code, name, courseName, trainerName, schedule, room, cap, status)
                },
            )
            ErpDestination.TIMETABLE -> BatchesAndTimetableLiveScreen(
                batches = batches,
                employees = employees,
                isTimetableView = true,
                canManage = true,
                onSaveBatch = { existingId, code, name, courseName, _, trainerName, schedule, room, cap, status ->
                    viewModel.saveBatch(existingId, code, name, courseName, trainerName, schedule, room, cap, status)
                },
            )
            ErpDestination.ATTENDANCE,
            ErpDestination.CLASS_REPORTS -> StudentAttendanceLiveScreen(
                students = students,
                attendance = studentAttendance,
                onMark = viewModel::markStudentAttendance,
            )
            ErpDestination.FINANCE -> PaymentsLiveScreen(
                payments = payments,
                students = students,
                isReceiptsOnly = false,
                canReverse = true,
                onRecordPayment = viewModel::recordPayment,
                onReversePayment = viewModel::reversePayment,
            )
            ErpDestination.RECEIPTS -> PaymentsLiveScreen(
                payments = payments,
                students = students,
                isReceiptsOnly = true,
                canReverse = true,
                onRecordPayment = viewModel::recordPayment,
                onReversePayment = viewModel::reversePayment,
            )
            ErpDestination.EXPENSES -> ExpensesLiveScreen(
                expenses = expenses,
                canReverse = true,
                onAddExpense = { cat, desc, rec, amountPaisa, method ->
                    viewModel.recordExpense(cat, desc, amountPaisa, method, rec)
                },
                onReverseExpense = viewModel::reverseExpense,
            )
            ErpDestination.CASHBOOK -> CashbookLiveScreen(
                payments = payments,
                expenses = expenses,
            )
            ErpDestination.PAYROLL -> PayrollLiveScreen(
                employees = employees,
                payroll = payroll,
                onSavePayroll = { emp, monthKey, allowance, deduction, markPaid, postAsExpense ->
                    viewModel.recordPayroll(
                        employee = emp,
                        monthKey = monthKey,
                        allowancePaisa = allowance,
                        deductionPaisa = deduction,
                        status = if (markPaid) "PAID" else "PENDING",
                        postAsExpense = postAsExpense,
                    )
                },
            )
            ErpDestination.EXAMINATIONS -> ExamsLiveScreen(
                exams = exams,
                examResults = examResults,
                students = students,
                onAddExam = viewModel::addExam,
                onSaveExamResult = viewModel::saveExamResult,
            )
            ErpDestination.CERTIFICATES -> CertificatesLiveScreen(
                certs = certificates,
                students = students,
                onIssue = viewModel::issueCertificate,
            )
            ErpDestination.AUSBILDUNG -> AusbildungLiveScreen(
                candidates = ausbildung,
                onAdd = viewModel::addAusbildungCandidate,
            )
            ErpDestination.INVOICES_BILLING -> FeePlansAndInvoicesScreen(
                feePlans = feePlans,
                invoices = invoices,
                installments = installments,
                discounts = discounts,
                refunds = refunds,
                students = students,
                canWrite = isFinance || account.parsedRole == ErpRole.RECEPTIONIST,
                onCreateFeePlan = viewModel::createFeePlan,
                onCreateInvoice = { sid, sname, course, sub, disc, inst, due ->
                    viewModel.createInvoice(sid, sname, course, sub, disc, inst, due, account.uid)
                },
                onAllocatePayment = { invId, amt, method ->
                    viewModel.allocatePaymentToInvoice(invId, amt, method, account.uid)
                },
                onRecordRefund = { payId, sid, sname, amt, reason, method ->
                    viewModel.recordRefund(payId, sid, sname, amt, reason, method, account.uid)
                },
            )
            ErpDestination.ACCOUNTING_LEDGER -> GeneralLedgerStatementsScreen(
                chartOfAccounts = chartOfAccounts,
                journalEntries = journalEntries,
                statements = financialStatements,
            )
            ErpDestination.ACADEMIC_SESSIONS -> AcademicSessionsScreen(
                sessions = academicSessions,
                canManage = isAdmin,
                onSaveSession = viewModel::saveAcademicSession,
            )
            ErpDestination.GERMAN_LANGUAGE -> GermanLanguageCefrScreen(
                records = germanProgress,
                onAddProgress = viewModel::saveGermanProgress,
            )
            ErpDestination.DOCUMENTS -> DocumentVaultScreen(
                documents = documents,
                onRegisterDocument = { title, ownerType, ownerId, ownerName, fileName, mime, size, uri ->
                    viewModel.registerDocument(title, ownerType, ownerId, ownerName, fileName, mime, size, uri, account.uid)
                },
            )
            ErpDestination.INVENTORY_ASSETS -> InventoryAssetsScreen(
                assets = assets,
                canManage = isAdmin,
                onSaveAsset = viewModel::saveAsset,
            )
            ErpDestination.SYNC_CENTER -> SyncCenterScreen(
                health = syncHealth,
                operations = syncOperations,
                onSyncNow = {
                    ErpSyncScheduler.enqueueImmediateSync(context)
                    viewModel.notifyMessage("Cloud sync job scheduled.")
                },
                onRetryFailed = { viewModel.retryFailedSyncOps() },
            )
            ErpDestination.REPORTS -> ReportsLiveScreen(metrics = metrics)
            ErpDestination.NOTIFICATIONS -> NotificationsCenterScreen(
                metrics = metrics,
                announcements = notifications,
                isHrOrAdmin = true,
                onPostAnnouncement = viewModel::postNotification,
                onNavigate = viewModel::navigateTo,
            )
            ErpDestination.AUDIT_LOGS -> AuditTrailScreen(logs = auditLogs)
            ErpDestination.SETTINGS -> InstituteSettingsScreen(
                settings = settings,
                themeMode = themeMode,
                isBusy = isBusy,
                onSetThemeMode = onSetThemeMode,
                onSave = viewModel::saveSettings,
                onSeedOfficialCatalog = viewModel::initializeOfficialInstitute,
                onExportBackupJson = { viewModel.exportBackupJson() },
                onImportBackupJson = viewModel::importBackupJson,
                onShareFinancialCsv = {
                    scope.launch {
                        viewModel.exportFinancialCsv()
                            .onSuccess { csv ->
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/csv"
                                    putExtra(Intent.EXTRA_SUBJECT, "ITFI Institute Financial Report")
                                    putExtra(Intent.EXTRA_TEXT, csv)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Export Financial CSV"))
                            }
                    }
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ResponsiveErpShell(
    account: UserAccountDto,
    syncHealthLabel: String,
    themeMode: ThemeMode,
    isDark: Boolean,
    currentDestination: ErpDestination,
    allowedDestinations: List<ErpDestination>,
    snackbarHostState: SnackbarHostState,
    onSetThemeMode: (ThemeMode) -> Unit,
    onToggleTheme: () -> Unit,
    onNavigate: (ErpDestination) -> Unit,
    onBackToDashboard: () -> Unit,
    onSignOut: () -> Unit,
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var sidebarExpandedOnTablet by remember { mutableStateOf(true) }
    val isOnHome = currentDestination == ErpDestination.DASHBOARD

    if (!isOnHome) {
        BackHandler(enabled = !drawerState.isOpen) { onBackToDashboard() }
    }
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    val primaryBarItems = remember {
        listOf(
            ErpDestination.DASHBOARD,
            ErpDestination.TEACHER_ATTENDANCE,
            ErpDestination.STUDENTS,
            ErpDestination.FINANCE,
        )
    }

    val topBarTitle = if (isOnHome) InstituteConstants.SHORT_NAME else currentDestination.title

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 840.dp

        val scaffoldContent: @Composable (onMenuClick: () -> Unit) -> Unit = { onMenuClick ->
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        navigationIcon = {
                            if (!isOnHome && !isWideScreen) {
                                IconButton(
                                    onClick = onBackToDashboard,
                                    modifier = Modifier.testTag("topbar_back_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                        contentDescription = stringResource(R.string.cd_back),
                                    )
                                }
                            } else {
                                IconButton(
                                    onClick = onMenuClick,
                                    modifier = Modifier.testTag("topbar_menu_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Menu,
                                        contentDescription = stringResource(R.string.cd_more_options),
                                    )
                                }
                            }
                        },
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (isOnHome && !isWideScreen) {
                                    ItfiBrandCrest(sizeDp = 30)
                                }
                                Column {
                                    Text(
                                        text = topBarTitle,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${account.parsedRole.badge} • $syncHealthLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { onNavigate(ErpDestination.GLOBAL_SEARCH) },
                                modifier = Modifier.testTag("topbar_search_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = "Global search",
                                )
                            }
                            IconButton(
                                onClick = { onNavigate(ErpDestination.NOTIFICATIONS) },
                                modifier = Modifier.testTag("topbar_notifications_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Notifications,
                                    contentDescription = stringResource(R.string.cd_notifications),
                                )
                            }
                            IconButton(
                                onClick = onToggleTheme,
                                modifier = Modifier.testTag("topbar_theme_toggle"),
                            ) {
                                Icon(
                                    imageVector = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                    contentDescription = stringResource(R.string.cd_toggle_theme),
                                )
                            }
                        },
                    )
                },
                bottomBar = {
                    if (!isWideScreen) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            primaryBarItems.forEach { dest ->
                                val selected = currentDestination == dest
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { onNavigate(dest) },
                                    icon = {
                                        Icon(
                                            imageVector = destinationIcon(dest, selected),
                                            contentDescription = dest.title,
                                        )
                                    },
                                    label = { Text(dest.shortLabel, maxLines = 1) },
                                    modifier = Modifier.testTag("nav_${dest.name.lowercase()}"),
                                )
                            }
                            NavigationBarItem(
                                selected = drawerState.isOpen || !primaryBarItems.contains(currentDestination),
                                onClick = { scope.launch { drawerState.open() } },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Menu,
                                        contentDescription = "Open menu",
                                    )
                                },
                                label = { Text("Menu", maxLines = 1) },
                                modifier = Modifier.testTag("nav_menu"),
                            )
                        }
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    content()
                }
            }
        }

        if (isWideScreen) {
            if (sidebarExpandedOnTablet) {
                PermanentNavigationDrawer(
                    drawerContent = {
                        PermanentDrawerSheet(
                            modifier = Modifier.width(288.dp),
                            drawerContainerColor = MaterialTheme.colorScheme.surface,
                        ) {
                            ItfiSidebarContent(
                                account = account,
                                syncHealthLabel = syncHealthLabel,
                                themeMode = themeMode,
                                currentDestination = currentDestination,
                                allowedDestinations = allowedDestinations,
                                onSetThemeMode = onSetThemeMode,
                                onSelectDestination = onNavigate,
                                onSignOut = onSignOut,
                            )
                        }
                    },
                ) {
                    scaffoldContent { sidebarExpandedOnTablet = false }
                }
            } else {
                scaffoldContent { sidebarExpandedOnTablet = true }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        modifier = Modifier.width(304.dp),
                        drawerContainerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        ItfiSidebarContent(
                            account = account,
                            syncHealthLabel = syncHealthLabel,
                            themeMode = themeMode,
                            currentDestination = currentDestination,
                            allowedDestinations = allowedDestinations,
                            onSetThemeMode = onSetThemeMode,
                            onSelectDestination = { dest ->
                                scope.launch { drawerState.close() }
                                onNavigate(dest)
                            },
                            onSignOut = {
                                scope.launch { drawerState.close() }
                                onSignOut()
                            },
                        )
                    }
                },
            ) {
                scaffoldContent { scope.launch { drawerState.open() } }
            }
        }
    }
}

@Composable
private fun ItfiSidebarContent(
    account: UserAccountDto,
    syncHealthLabel: String,
    themeMode: ThemeMode,
    currentDestination: ErpDestination,
    allowedDestinations: List<ErpDestination>,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSelectDestination: (ErpDestination) -> Unit,
    onSignOut: () -> Unit,
) {
    val colors = LocalItfiColors.current
    var navQuery by remember { mutableStateOf("") }
    val filteredDestinations = remember(allowedDestinations, navQuery) {
        if (navQuery.isBlank()) allowedDestinations
        else allowedDestinations.filter {
            it.title.contains(navQuery, true) || it.section.contains(navQuery, true) || it.shortLabel.contains(navQuery, true)
        }
    }
    val grouped = remember(filteredDestinations) { filteredDestinations.groupBy { it.section } }
    val expandedSections = remember(currentDestination) {
        mutableStateMapOf<String, Boolean>().apply {
            ErpDestination.entries.map { it.section }.distinct().forEach { section ->
                put(section, section == "Overview" || section == "Staff & HR" || section == currentDestination.section)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Brand Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ItfiBrandCrest(sizeDp = 42)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = InstituteConstants.SHORT_NAME,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = InstituteConstants.TAGLINE,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Local Workspace Indicator (No Login Mode)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Storage,
                    contentDescription = null,
                    tint = colors.success,
                    modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = account.displayName.ifBlank { "ITFI Staff" },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = account.email,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    StatusBadge(
                        label = "${account.parsedRole.badge} · $syncHealthLabel",
                        containerColor = colors.successContainer,
                        contentColor = colors.onSuccessContainer,
                    )
                }
            }
        }

        // Searchable Navigation Filter
        OutlinedTextField(
            value = navQuery,
            onValueChange = { navQuery = it },
            placeholder = { Text("Filter modules...", style = MaterialTheme.typography.bodySmall) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            trailingIcon = {
                if (navQuery.isNotEmpty()) {
                    IconButton(onClick = { navQuery = "" }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Clear filter", modifier = Modifier.size(16.dp))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag("sidebar_search_input"),
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 4.dp),
            color = MaterialTheme.colorScheme.outlineVariant,
        )

        // Expandable Navigation Sections
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            grouped.forEach { (section, items) ->
                val isExpanded = navQuery.isNotBlank() || (expandedSections[section] ?: (section == currentDestination.section))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { expandedSections[section] = !isExpanded }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = section.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Icon(
                        imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse $section" else "Expand $section",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }

                AnimatedVisibility(visible = isExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        items.forEach { dest ->
                            val selected = currentDestination == dest
                            val bg = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                            val fg = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(bg)
                                    .clickable { onSelectDestination(dest) }
                                    .padding(horizontal = 12.dp, vertical = 11.dp)
                                    .testTag("drawer_item_${dest.name.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = destinationIcon(dest, selected),
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = dest.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    ),
                                    color = fg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Persisted Theme Selector + Sign Out
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = themeMode == mode,
                    onClick = { onSetThemeMode(mode) },
                    label = {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("drawer_theme_${mode.name.lowercase()}"),
                )
            }
            IconButton(
                onClick = onSignOut,
                modifier = Modifier.testTag("drawer_sign_out_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Logout,
                    contentDescription = "Sign out",
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

private fun destinationIcon(dest: ErpDestination, selected: Boolean): ImageVector = when (dest) {
    ErpDestination.DASHBOARD -> if (selected) Icons.Filled.Dashboard else Icons.Outlined.Dashboard
    ErpDestination.STUDENTS -> if (selected) Icons.Filled.School else Icons.Outlined.School
    ErpDestination.ADMISSIONS -> Icons.Outlined.ContactPhone
    ErpDestination.COURSES -> Icons.Outlined.MenuBook
    ErpDestination.BATCHES -> Icons.Outlined.Groups
    ErpDestination.ATTENDANCE -> if (selected) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth
    ErpDestination.TIMETABLE -> Icons.Outlined.Schedule
    ErpDestination.ACADEMIC_SESSIONS -> Icons.Outlined.CalendarMonth
    ErpDestination.CLASS_REPORTS -> Icons.Outlined.History
    ErpDestination.TEACHER_ATTENDANCE -> if (selected) Icons.Filled.EventAvailable else Icons.Outlined.EventAvailable
    ErpDestination.EMPLOYEES -> Icons.Outlined.Badge
    ErpDestination.LEAVE_MANAGEMENT -> Icons.Outlined.EventBusy
    ErpDestination.USER_ACCOUNTS -> Icons.Outlined.Badge
    ErpDestination.FINANCE -> if (selected) Icons.Filled.Payments else Icons.Outlined.Payments
    ErpDestination.INVOICES_BILLING -> Icons.Outlined.Receipt
    ErpDestination.RECEIPTS -> Icons.AutoMirrored.Outlined.ReceiptLong
    ErpDestination.EXPENSES -> Icons.Outlined.AccountBalanceWallet
    ErpDestination.CASHBOOK -> Icons.Outlined.AccountBalance
    ErpDestination.ACCOUNTING_LEDGER -> Icons.Outlined.Balance
    ErpDestination.PAYROLL -> Icons.Outlined.Payments
    ErpDestination.EXAMINATIONS -> Icons.Outlined.Assessment
    ErpDestination.CERTIFICATES -> Icons.Outlined.WorkspacePremium
    ErpDestination.GERMAN_LANGUAGE -> Icons.Outlined.Translate
    ErpDestination.AUSBILDUNG -> Icons.Outlined.School
    ErpDestination.DOCUMENTS -> Icons.Outlined.FolderOpen
    ErpDestination.INVENTORY_ASSETS -> Icons.Outlined.Inventory2
    ErpDestination.SYNC_CENTER -> Icons.Outlined.CloudSync
    ErpDestination.GLOBAL_SEARCH -> Icons.Outlined.Search
    ErpDestination.REPORTS -> Icons.Outlined.Assessment
    ErpDestination.NOTIFICATIONS -> Icons.Outlined.Notifications
    ErpDestination.AUDIT_LOGS -> Icons.Outlined.History
    ErpDestination.SETTINGS -> Icons.Outlined.Settings
}

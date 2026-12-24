package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.Phase4Repository
import com.example.data.PlatformEcosystemRepository
import com.example.data.StudentCoreRepository
import com.example.data.UserRole
import com.example.ui.admin.AdminDashboardScreen
import com.example.ui.advertiser.AdvertiserDashboardScreen
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.signOut
import com.example.ui.company.CompanyDashboardScreen
import com.example.ui.components.BadgeTone
import com.example.ui.components.StatusBadge
import com.example.ui.student.CareerSkillsScreen
import com.example.ui.student.CommunityScreen
import com.example.ui.student.DietPlannerScreen
import com.example.ui.student.HomeScreen
import com.example.ui.student.ProfileScreen
import com.example.ui.student.SportsScreen
import com.example.ui.student.StudentWalletScreen
import com.example.ui.student.StudyPlannerScreen
import com.example.ui.student.ToolsHubScreen
import com.example.ui.student.WorkHubScreen
import com.example.ui.theme.StudentLifeTheme
import com.example.viewmodel.StudentLifeViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StudentLifeTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var selectedStartRole by remember { mutableStateOf(UserRole.STUDENT) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            selectedRole = selectedStartRole,
            onRoleSelected = { selectedStartRole = it },
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            val vm: StudentLifeViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val dbId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(dbId)
                        val coreRepo = StudentCoreRepository(db)
                        val ecoRepo = PlatformEcosystemRepository(db, coreRepo)
                        val phase4Repo = Phase4Repository(db)
                        StudentLifeViewModel(
                            coreRepo = coreRepo,
                            ecoRepo = ecoRepo,
                            phase4Repo = phase4Repo,
                            currentUserId = user.uid,
                            userEmail = user.email.orEmpty(),
                            userDisplayName = user.displayName.orEmpty().ifBlank { "Student" },
                            isEmailVerified = user.isEmailVerified,
                            initialRole = selectedStartRole
                        )
                    }
                }
            )
            MainAuthenticatedScaffold(
                vm = vm,
                onSignOut = {
                    signOut(credentialManager, scope) {
                        currentUser = null
                    }
                }
            )
        }
    }
}

private data class NavTab(val route: String, val label: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainAuthenticatedScaffold(
    vm: StudentLifeViewModel,
    onSignOut: () -> Unit
) {
    val activeRole by vm.activeRole.collectAsStateWithLifecycle()
    val demoMode by vm.demoMode.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val slots by vm.timetableSlots.collectAsStateWithLifecycle()
    val exams by vm.exams.collectAsStateWithLifecycle()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val dietPlans by vm.dietPlans.collectAsStateWithLifecycle()
    val sportsLogs by vm.sportsLogs.collectAsStateWithLifecycle()
    val materials by vm.studyMaterials.collectAsStateWithLifecycle()
    val paymentQr by vm.paymentQr.collectAsStateWithLifecycle()
    val settings by vm.platformSettings.collectAsStateWithLifecycle()
    val ttPackages by vm.timetablePackages.collectAsStateWithLifecycle()
    val adPackages by vm.adPackages.collectAsStateWithLifecycle()
    val myOrders by vm.myOrders.collectAsStateWithLifecycle()
    val projects by vm.workProjects.collectAsStateWithLifecycle()
    val myStudentApps by vm.myStudentApps.collectAsStateWithLifecycle()
    val myCompanyApps by vm.myCompanyApps.collectAsStateWithLifecycle()
    val posts by vm.communityPosts.collectAsStateWithLifecycle()
    val approvedAds by vm.approvedAds.collectAsStateWithLifecycle()
    val myAds by vm.myAds.collectAsStateWithLifecycle()
    val myAdThread by vm.myAdThread.collectAsStateWithLifecycle()
    val myAdMessages by vm.myAdMessages.collectAsStateWithLifecycle()
    val myTx by vm.myTransactions.collectAsStateWithLifecycle()

    // Admin flows
    val allUsers by vm.allUsers.collectAsStateWithLifecycle()
    val allOrders by vm.allOrders.collectAsStateWithLifecycle()
    val allReports by vm.allReports.collectAsStateWithLifecycle()
    val allAds by vm.allAds.collectAsStateWithLifecycle()
    val allThreads by vm.allAdThreads.collectAsStateWithLifecycle()
    val allTx by vm.allTransactions.collectAsStateWithLifecycle()
    val allTickets by vm.allTickets.collectAsStateWithLifecycle()

    // Phase 4 flows
    val careerProgress by vm.careerProgress.collectAsStateWithLifecycle()
    val scholarships by vm.scholarshipsEvents.collectAsStateWithLifecycle()
    val attendance by vm.attendanceRecords.collectAsStateWithLifecycle()
    val budgetEntries by vm.budgetEntries.collectAsStateWithLifecycle()
    val languageLogs by vm.languageLogs.collectAsStateWithLifecycle()
    val certificates by vm.certificates.collectAsStateWithLifecycle()
    val myTickets by vm.myTickets.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()

    var currentRoute by remember(activeRole) {
        mutableStateOf(
            when (activeRole) {
                UserRole.COMPANY -> "company"
                UserRole.ADVERTISER -> "advertiser"
                UserRole.ADMIN -> "admin"
                UserRole.STUDENT -> "home"
            }
        )
    }
    var showMoreSheet by remember { mutableStateOf(false) }
    var showNotifDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(vm) {
        vm.toastMessage.collect { msg ->
            if (msg.isNotBlank()) snackbarHostState.showSnackbar(msg)
        }
    }

    val homeRoute = when (activeRole) {
        UserRole.COMPANY -> "company"
        UserRole.ADVERTISER -> "advertiser"
        UserRole.ADMIN -> "admin"
        UserRole.STUDENT -> "home"
    }
    if (currentRoute != homeRoute) {
        BackHandler { currentRoute = homeRoute }
    }

    val primaryTabs = when (activeRole) {
        UserRole.STUDENT -> listOf(
            NavTab("home", "Home", Icons.Outlined.Home),
            NavTab("study", "Study", Icons.AutoMirrored.Outlined.MenuBook),
            NavTab("community", "Community", Icons.Outlined.Forum),
            NavTab("work", "Work Hub", Icons.Outlined.WorkOutline)
        )
        UserRole.COMPANY -> listOf(
            NavTab("company", "Company", Icons.Outlined.Business),
            NavTab("work", "Work Hub", Icons.Outlined.WorkOutline),
            NavTab("profile", "Profile", Icons.Outlined.Person)
        )
        UserRole.ADVERTISER -> listOf(
            NavTab("advertiser", "Ads Hub", Icons.Outlined.Campaign),
            NavTab("home", "Preview", Icons.Outlined.Home),
            NavTab("profile", "Profile", Icons.Outlined.Person)
        )
        UserRole.ADMIN -> listOf(
            NavTab("admin", "Admin", Icons.Outlined.AdminPanelSettings),
            NavTab("community", "Community", Icons.Outlined.Forum),
            NavTab("profile", "Profile", Icons.Outlined.Person)
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Student Life", style = MaterialTheme.typography.titleLarge)
                        StatusBadge(
                            label = activeRole.label,
                            tone = when (activeRole) {
                                UserRole.ADMIN -> BadgeTone.ERROR
                                UserRole.COMPANY -> BadgeTone.PRIMARY
                                UserRole.ADVERTISER -> BadgeTone.PENDING
                                UserRole.STUDENT -> BadgeTone.SUCCESS
                            },
                            modifier = Modifier.clickable { currentRoute = "profile" }
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showNotifDialog = true },
                        modifier = Modifier.testTag("notifications_bell_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (notifications.isNotEmpty()) {
                                    Badge { Text("${notifications.size}") }
                                }
                            }
                        ) {
                            Icon(Icons.Outlined.Notifications, contentDescription = "Notifications")
                        }
                    }
                    IconButton(onClick = { showMoreSheet = true }, modifier = Modifier.testTag("more_menu_button")) {
                        Icon(Icons.Filled.Menu, contentDescription = "More modules")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        bottomBar = {
            NavigationBar(
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                primaryTabs.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = { currentRoute = tab.route },
                        icon = { Icon(if (tab.route == "home" && currentRoute == "home") Icons.Filled.Home else tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label, maxLines = 1) },
                        modifier = Modifier.testTag("nav_${tab.route}")
                    )
                }
                NavigationBarItem(
                    selected = showMoreSheet,
                    onClick = { showMoreSheet = true },
                    icon = { Icon(Icons.Filled.Menu, contentDescription = "More") },
                    label = { Text("More") },
                    modifier = Modifier.testTag("nav_more")
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (currentRoute) {
                "home" -> HomeScreen(
                    profile = profile,
                    fallbackName = vm.userDisplayName,
                    slots = slots,
                    exams = exams,
                    tasks = tasks,
                    approvedAds = approvedAds,
                    onNavigate = { currentRoute = it }
                )
                "study" -> StudyPlannerScreen(
                    profile = profile,
                    slots = slots,
                    exams = exams,
                    tasks = tasks,
                    materials = materials,
                    orders = myOrders,
                    packages = ttPackages,
                    qrConfig = paymentQr,
                    approvedAds = approvedAds,
                    onAddSlot = vm::addSlot,
                    onDeleteSlot = vm::deleteSlot,
                    onAddExam = vm::addExam,
                    onDeleteExam = vm::deleteExam,
                    onAddTask = vm::addTask,
                    onToggleTask = vm::toggleTask,
                    onDeleteTask = vm::deleteTask,
                    onSubmitOrder = vm::submitTimetableOrder,
                    onApplyDeliveredSlots = vm::applyDeliveredTimetable,
                    onToast = vm::toast
                )
                "diet" -> DietPlannerScreen(
                    savedPlans = dietPlans,
                    onSavePlan = vm::saveDietPlan,
                    onDeletePlan = vm::deleteDietPlan
                )
                "sports" -> SportsScreen(
                    logs = sportsLogs,
                    onAddLog = vm::addSportsLog,
                    onDeleteLog = vm::deleteSportsLog
                )
                "community" -> CommunityScreen(
                    currentUserId = vm.currentUserId,
                    posts = posts,
                    approvedAds = approvedAds,
                    observeComments = vm::observeCommentsForPost,
                    onCreatePost = vm::createPost,
                    onToggleLike = vm::toggleLike,
                    onAddComment = vm::addComment,
                    onReportPost = vm::reportPost,
                    onToast = vm::toast
                )
                "work" -> WorkHubScreen(
                    profile = profile,
                    projects = projects,
                    myApplications = myStudentApps,
                    onSaveSkillProfile = vm::updateProfile,
                    onApply = vm::applyToProject
                )
                "wallet" -> StudentWalletScreen(
                    profile = profile,
                    commissionPercent = settings.commissionPercent,
                    transactions = myTx,
                    onSubmitWithdrawal = vm::submitWithdrawal,
                    onToast = vm::toast
                )
                "career" -> CareerSkillsScreen(
                    progressList = careerProgress,
                    onToggleStep = vm::toggleCareerStep,
                    onSaveNotes = vm::saveCareerNotes,
                    onToast = vm::toast
                )
                "tools" -> ToolsHubScreen(
                    scholarships = scholarships,
                    attendance = attendance,
                    budgetEntries = budgetEntries,
                    languageLogs = languageLogs,
                    certificates = certificates,
                    myTickets = myTickets,
                    onAddSubject = vm::addAttendanceSubject,
                    onMarkAttendance = vm::markAttendance,
                    onDeleteSubject = vm::deleteAttendanceSubject,
                    onAddBudget = vm::addBudgetEntry,
                    onDeleteBudget = vm::deleteBudgetEntry,
                    onAddLanguageLog = vm::addLanguageLog,
                    onAddCertificate = vm::addCertificate,
                    onDeleteCertificate = vm::deleteCertificate,
                    onSubmitTicket = vm::submitSupportTicket,
                    onToast = vm::toast
                )
                "company" -> CompanyDashboardScreen(
                    profile = profile,
                    applications = myCompanyApps,
                    transactions = myTx,
                    qrConfig = paymentQr,
                    commissionPercent = settings.commissionPercent,
                    onPostProject = vm::createWorkProject,
                    onUpdateApplication = vm::updateApplicationStatus,
                    onSubmitRecharge = vm::submitRecharge,
                    onToast = vm::toast
                )
                "advertiser" -> AdvertiserDashboardScreen(
                    currentUserId = vm.currentUserId,
                    profile = profile,
                    adPackages = adPackages,
                    myAds = myAds,
                    thread = myAdThread,
                    messages = myAdMessages,
                    qrConfig = paymentQr,
                    onSubmitAd = vm::submitAd,
                    onSendMessage = vm::sendAdMessage,
                    onToast = vm::toast
                )
                "admin" -> AdminDashboardScreen(
                    users = allUsers,
                    orders = allOrders,
                    reports = allReports,
                    ads = allAds,
                    threads = allThreads,
                    transactions = allTx,
                    scholarships = scholarships,
                    tickets = allTickets,
                    notifications = notifications,
                    qrConfig = paymentQr,
                    timetablePackages = ttPackages,
                    adPackages = adPackages,
                    commissionPercent = settings.commissionPercent,
                    observeMessages = vm::observeMessagesForThread,
                    onUpdateOrder = vm::adminUpdateOrder,
                    onSaveQr = vm::savePaymentQr,
                    onDeleteQr = vm::deletePaymentQr,
                    onSaveSettings = vm::savePlatformSettings,
                    onVerifyCompany = vm::adminVerifyCompany,
                    onResolveReport = vm::resolveReport,
                    onUpdateAdStatus = vm::updateAdStatus,
                    onSendAdminReply = vm::sendAdMessage,
                    onSetCallApproval = vm::setCallApproval,
                    onUpdateTxStatus = vm::adminUpdateTx,
                    onSaveScholarship = vm::saveScholarshipEvent,
                    onDeleteScholarship = vm::deleteScholarshipEvent,
                    onReplyTicket = vm::replySupportTicket,
                    onSendBroadcast = vm::sendBroadcastNotification,
                    onDeleteNotification = vm::deleteNotification,
                    onToast = vm::toast
                )
                "profile" -> ProfileScreen(
                    profile = profile,
                    userEmail = vm.userEmail,
                    isEmailVerified = vm.isEmailVerified,
                    isTrueAdmin = vm.isTrueAdmin,
                    activeRole = activeRole,
                    demoMode = demoMode,
                    onSwitchRole = vm::switchRole,
                    onToggleDemoMode = vm::toggleDemoMode,
                    onSeedDemoData = vm::seedDemoData,
                    onSaveProfile = vm::updateProfile,
                    onSignOut = onSignOut,
                    onToast = vm::toast
                )
            }
        }
    }

    if (showNotifDialog) {
        AlertDialog(
            onDismissRequest = { showNotifDialog = false },
            title = { Text("Notifications (${notifications.size})") },
            text = {
                if (notifications.isEmpty()) {
                    Text("No announcements yet. Important updates from Admin will appear here.", style = MaterialTheme.typography.bodySmall)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        notifications.take(8).forEach { n ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(n.title, style = MaterialTheme.typography.titleSmall)
                                    Text(n.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNotifDialog = false }) { Text("Close") }
            }
        )
    }

    if (showMoreSheet) {
        val sheetState = rememberModalBottomSheetState()
        ModalBottomSheet(onDismissRequest = { showMoreSheet = false }, sheetState = sheetState) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                Text(
                    "All Modules & Dashboards",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                val items = listOf(
                    Triple("career", "Career & Skills Hub", Icons.Outlined.RocketLaunch),
                    Triple("tools", "Tools, Attendance, Budget & Vault", Icons.Outlined.Build),
                    Triple("diet", "Budget Diet Planner", Icons.Outlined.Restaurant),
                    Triple("sports", "Sports & Athletics", Icons.Outlined.DirectionsRun),
                    Triple("wallet", "Student Wallet & Withdrawals", Icons.Outlined.AccountBalanceWallet),
                    Triple("study", "Study Planner & Custom Timetable", Icons.AutoMirrored.Outlined.MenuBook),
                    Triple("company", "Company Dashboard", Icons.Outlined.Business),
                    Triple("advertiser", "Advertiser Hub & Chat", Icons.Outlined.Campaign),
                    Triple("admin", "Admin Dashboard", Icons.Outlined.AdminPanelSettings),
                    Triple("profile", "Profile & Role Switcher", Icons.Outlined.Person)
                )
                items.forEach { (route, label, icon) ->
                    ListItem(
                        headlineContent = { Text(label) },
                        leadingContent = { Icon(icon, contentDescription = null) },
                        modifier = Modifier.clickable {
                            showMoreSheet = false
                            when (route) {
                                "admin" -> if (vm.isTrueAdmin) { vm.switchRole(UserRole.ADMIN); currentRoute = "admin" }
                                    else vm.toast("Admin dashboard requires verified admin email.")
                                "company" -> { vm.switchRole(UserRole.COMPANY); currentRoute = "company" }
                                "advertiser" -> { vm.switchRole(UserRole.ADVERTISER); currentRoute = "advertiser" }
                                else -> currentRoute = route
                            }
                        }
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

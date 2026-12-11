package com.aistudio.classroomlms.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Grading
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.outlined.Grading
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import android.net.Uri
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.classroomlms.data.entity.StudentEntity
import com.aistudio.classroomlms.ui.components.ClassroomHeader
import com.aistudio.classroomlms.ui.dialogs.InterventionDialog
import com.aistudio.classroomlms.ui.screens.AddEditAssignmentDialog
import com.aistudio.classroomlms.ui.screens.AddEditClassroomDialog
import com.aistudio.classroomlms.ui.screens.AcademicWorkScreen
import com.aistudio.classroomlms.ui.screens.AddEditStudentDialog
import com.aistudio.classroomlms.ui.screens.AnalyticsScreen
import com.aistudio.classroomlms.ui.screens.AssignmentsScreen
import com.aistudio.classroomlms.ui.screens.AttendanceScreen
import com.aistudio.classroomlms.ui.screens.ClassesScreen
import com.aistudio.classroomlms.ui.screens.DashboardScreen
import com.aistudio.classroomlms.ui.screens.GradeSubmissionDialog
import com.aistudio.classroomlms.ui.screens.GradebookScreen
import com.aistudio.classroomlms.ui.screens.HomeworkCheckScreen
import com.aistudio.classroomlms.ui.screens.ReportExportDialog
import com.aistudio.classroomlms.ui.screens.StudentDetailDialog
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.ui.platform.LocalContext
import com.aistudio.classroomlms.ui.dialogs.UpdateAlertDialog
import com.aistudio.classroomlms.ui.screens.GenerateReportDialog
import com.aistudio.classroomlms.ui.screens.LiveAssessmentDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import com.aistudio.classroomlms.BuildConfig
import com.aistudio.classroomlms.ui.screens.AcademicCalendarScreen
import com.aistudio.classroomlms.ui.screens.AddEditExamDialog
import com.aistudio.classroomlms.ui.screens.ClassroomActivityHubScreen
import com.aistudio.classroomlms.ui.screens.ClassroomScheduleScreen
import com.aistudio.classroomlms.ui.screens.DisciplineLogDialog
import com.aistudio.classroomlms.ui.screens.LinkGoogleSheetDialog
import com.aistudio.classroomlms.ui.screens.PlannerScreen
import com.aistudio.classroomlms.ui.screens.SchoolManagementScreen
import com.aistudio.classroomlms.ui.screens.SchoolSelectionScreen
import com.aistudio.classroomlms.ui.screens.SettingsScreen
import com.aistudio.classroomlms.ui.screens.StudentRosterScreen
import com.aistudio.classroomlms.ui.screens.TeacherLandingScreen
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.common.api.ApiException
import kotlinx.coroutines.launch
import androidx.compose.runtime.CompositionLocalProvider
import com.aistudio.classroomlms.ui.util.LocalWindowSizeCategory
import com.aistudio.classroomlms.ui.util.rememberWindowSizeCategory
import com.aistudio.classroomlms.ui.viewmodel.AnalyticsViewModel
import com.aistudio.classroomlms.ui.viewmodel.GradingViewModel
import com.aistudio.classroomlms.ui.viewmodel.AttendanceViewModel
import com.aistudio.classroomlms.ui.viewmodel.ExamViewModel
import com.aistudio.classroomlms.ui.viewmodel.PlannerViewModel
import com.aistudio.classroomlms.ui.viewmodel.SchoolViewModel
import com.aistudio.classroomlms.ui.viewmodel.ClassroomActivityViewModel
import com.aistudio.classroomlms.ui.viewmodel.ClassroomViewModel
import com.aistudio.classroomlms.ui.viewmodel.LmsTab
import com.aistudio.classroomlms.ui.viewmodel.RosterViewModel
import com.aistudio.classroomlms.ui.viewmodel.SettingsViewModel
import com.aistudio.classroomlms.ui.viewmodel.StudentSupportViewModel
import com.aistudio.classroomlms.ui.viewmodel.SyncViewModel
import com.aistudio.classroomlms.ui.viewmodel.SessionLockViewModel
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun LmsMainScreen(
    viewModel: ClassroomViewModel,
    modifier: Modifier = Modifier,
    onAuthenticate: (() -> Unit)? = null,
    sessionLockViewModel: SessionLockViewModel = hiltViewModel(),
    upgradeViewModel: com.aistudio.classroomlms.ui.viewmodel.DatabaseUpgradeViewModel = hiltViewModel(),
    studentSupportViewModel: StudentSupportViewModel = hiltViewModel(),
    syncViewModel: SyncViewModel = hiltViewModel(),
    analyticsViewModel: AnalyticsViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    rosterViewModel: RosterViewModel = hiltViewModel(),
    gradingViewModel: GradingViewModel = hiltViewModel(),
    examViewModel: ExamViewModel = hiltViewModel(),
    plannerViewModel: PlannerViewModel = hiltViewModel(),
    schoolViewModel: SchoolViewModel = hiltViewModel(),
    classroomActivityViewModel: ClassroomActivityViewModel = hiltViewModel(),
    attendanceViewModel: AttendanceViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val upgradeState by upgradeViewModel.upgradeState.collectAsStateWithLifecycle()
    val examUiState by examViewModel.uiState.collectAsStateWithLifecycle()
    val plannerUiState by plannerViewModel.uiState.collectAsStateWithLifecycle()
    val schoolUiState by schoolViewModel.uiState.collectAsStateWithLifecycle()
    val activityUiState by classroomActivityViewModel.uiState.collectAsStateWithLifecycle()

    // 1. Guard against unmigrated or failed database upgrades
    when (val state = upgradeState) {
        is com.aistudio.classroomlms.ui.viewmodel.DatabaseUpgradeState.Upgrading -> {
            com.aistudio.classroomlms.ui.screens.DatabaseUpgradingScreen(modifier = modifier)
            return
        }
        is com.aistudio.classroomlms.ui.viewmodel.DatabaseUpgradeState.Failed -> {
            val exportLegacyLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/json")
            ) { uri: Uri? ->
                if (uri != null) {
                    val result = upgradeViewModel.exportLegacyDatabaseBackup(uri)
                    if (result.isSuccess) {
                        viewModel.showToast("Legacy data successfully exported to JSON backup")
                    } else {
                        viewModel.showToast("Export failed: ${result.exceptionOrNull()?.message}")
                    }
                }
            }

            com.aistudio.classroomlms.ui.screens.DatabaseUpgradeFailedScreen(
                errorMessage = state.message,
                onRetry = { upgradeViewModel.retryMigration() },
                onExportLegacy = {
                    val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                    exportLegacyLauncher.launch("classroom_lms_legacy_backup_$timeStamp.json")
                },
                modifier = modifier
            )
            return
        }
        else -> {
            // Upgrade not required or completed; continue to standard app flow
        }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val syncUiState by syncViewModel.uiState.collectAsStateWithLifecycle()
    val isSessionLocked by sessionLockViewModel.isLocked.collectAsStateWithLifecycle()
    val rosterUiState by rosterViewModel.uiState.collectAsStateWithLifecycle()
    val supportUiState by studentSupportViewModel.uiState.collectAsStateWithLifecycle()
    val gradingUiState by gradingViewModel.uiState.collectAsStateWithLifecycle()
    val settingsUiState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val analyticsUiState by analyticsViewModel.uiState.collectAsStateWithLifecycle()
    val attendanceUiState by attendanceViewModel.uiState.collectAsStateWithLifecycle()

    if (isSessionLocked) {
        LaunchedEffect(isSessionLocked) {
            if (isSessionLocked) {
                onAuthenticate?.invoke()
            }
        }
        AppLockScreen(
            onUnlockClick = { onAuthenticate?.invoke() },
            modifier = modifier
        )
        return
    }

    val isStudentRosterOpen = rosterUiState.isStudentRosterOpen
    val isAddEditClassroomOpen = rosterUiState.isAddEditClassroomOpen
    val isAddEditStudentOpen = rosterUiState.isAddEditStudentOpen
    val isAddInterventionOpen = supportUiState.isAddInterventionOpen
    val isAddEditDisciplineOpen = supportUiState.isAddEditDisciplineOpen
    val isLiveAssessmentDialogOpen = supportUiState.isLiveAssessmentDialogOpen
    val isAddEditAssignmentOpen = gradingUiState.isAddEditAssignmentOpen

    val snackbarHostState = remember { SnackbarHostState() }

    var studentToDelete by remember { mutableStateOf<StudentEntity?>(null) }

    // Silently check for app updates on startup
    LaunchedEffect(Unit) {
        settingsViewModel.checkForUpdates(isManual = false)
    }

    // Display messages via Snackbar across all active ViewModels
    val pendingNotification = listOfNotNull(
        uiState.userNotificationMessage?.let { it to { viewModel.clearNotificationMessage() } },
        syncUiState.userNotificationMessage?.let { it to { syncViewModel.clearToast() } },
        rosterUiState.userNotificationMessage?.let { it to { rosterViewModel.clearToast() } },
        gradingUiState.userNotificationMessage?.let { it to { gradingViewModel.clearToast() } },
        supportUiState.userNotificationMessage?.let { it to { studentSupportViewModel.clearToast() } },
        examUiState.userNotificationMessage?.let { it to { examViewModel.clearToast() } },
        plannerUiState.userNotificationMessage?.let { it to { plannerViewModel.clearToast() } },
        settingsUiState.userNotificationMessage?.let { it to { settingsViewModel.clearToast() } },
        analyticsUiState.userNotificationMessage?.let { it to { analyticsViewModel.clearToast() } },
        attendanceUiState.userNotificationMessage?.let { it to { attendanceViewModel.clearToast() } }
    ).firstOrNull()

    LaunchedEffect(pendingNotification?.first) {
        pendingNotification?.let { (msg, clear) ->
            snackbarHostState.showSnackbar(
                message = msg,
                withDismissAction = true,
                duration = SnackbarDuration.Short
            )
            clear()
        }
    }

    var showLinkSheetDialog by remember { mutableStateOf(false) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        uri?.let { settingsViewModel.exportBackup(it) }
    }

    var showRestoreWarningDialog by remember { mutableStateOf(false) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            pendingRestoreUri = uri
            showRestoreWarningDialog = true
        }
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val authManager = syncViewModel.authManager
    var academicInitialSubTab by rememberSaveable { mutableIntStateOf(0) }
    var showLandingScreen by rememberSaveable { mutableStateOf(true) }
    var showSchoolSelector by rememberSaveable { mutableStateOf(true) }
    var isSchoolManagementOpen by rememberSaveable { mutableStateOf(false) }
    var isActivityHubOpen by rememberSaveable { mutableStateOf(false) }
    var isAcademicCalendarOpen by rememberSaveable { mutableStateOf(false) }

    // Return to Launch Landing Screen when pressing Back from inside a class workspace
    BackHandler(enabled = !showLandingScreen && !isAcademicCalendarOpen && !isSchoolManagementOpen && !isActivityHubOpen) {
        showLandingScreen = true
    }
    BackHandler(enabled = isSchoolManagementOpen) {
        isSchoolManagementOpen = false
    }
    BackHandler(enabled = isActivityHubOpen) {
        isActivityHubOpen = false
    }
    BackHandler(enabled = isAcademicCalendarOpen) {
        isAcademicCalendarOpen = false
    }

    // Handle system back gesture / button on all overlays
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }
    BackHandler(enabled = uiState.isScheduleScreenOpen) {
        viewModel.closeScheduleScreen()
    }
    BackHandler(enabled = uiState.isPlannerOpen) {
        viewModel.closePlanner()
    }
    BackHandler(enabled = isStudentRosterOpen) {
        rosterViewModel.closeStudentRoster()
    }
    BackHandler(enabled = uiState.selectedStudentProfile != null) {
        viewModel.closeStudentProfile()
    }
    BackHandler(enabled = isAddEditClassroomOpen) {
        rosterViewModel.closeAddEditClassroom()
        rosterViewModel.closeDialogs()
    }
    BackHandler(enabled = isAddEditStudentOpen) {
        rosterViewModel.closeAddEditStudent()
        rosterViewModel.closeDialogs()
    }
    BackHandler(enabled = isAddEditAssignmentOpen) {
        gradingViewModel.closeAddEditAssignment()
    }
    BackHandler(enabled = gradingUiState.isGradingSubmissionOpen) {
        gradingViewModel.closeGradingDialog()
    }
    BackHandler(enabled = uiState.isExportReportOpen) {
        viewModel.closeExportReport()
    }
    BackHandler(enabled = uiState.isGenerateReportDialogOpen) {
        viewModel.closeGenerateReportDialog()
    }
    BackHandler(enabled = isLiveAssessmentDialogOpen) {
        studentSupportViewModel.closeLiveAssessmentDialog()
    }
    BackHandler(enabled = isAddInterventionOpen) {
        studentSupportViewModel.closeInterventionDialog()
    }
    BackHandler(enabled = isAddEditDisciplineOpen) {
        studentSupportViewModel.closeDisciplineDialog()
    }
    BackHandler(enabled = examUiState.gradingExam != null) {
        examViewModel.closeGradingWorkspace()
    }
    BackHandler(enabled = uiState.isSettingsOpen) {
        viewModel.closeSettings()
    }
    
    // We observe a simple state variable for the Google Account to trigger recomposition when signed in/out
    var googleAccount by remember { mutableStateOf(authManager.getSignedInAccount()) }

    val signInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                task.getResult(ApiException::class.java)
                googleAccount = authManager.getSignedInAccount()
                syncViewModel.checkSignInStatus()
                viewModel.showToast("Signed in successfully")
            } catch (e: Exception) {
                viewModel.showToast("Sign in failed: ${e.message}")
            }
        }
    }

    val windowSizeCategory = rememberWindowSizeCategory()

    CompositionLocalProvider(LocalWindowSizeCategory provides windowSizeCategory) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
            ModalDrawerSheet {
                Spacer(Modifier.height(24.dp))
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                NavigationDrawerItem(
                    label = { Text("Home (All Classes)") },
                    selected = showLandingScreen && !isAcademicCalendarOpen && !isSchoolManagementOpen && !isActivityHubOpen,
                    onClick = {
                        scope.launch { drawerState.close() }
                        isAcademicCalendarOpen = false
                        isSchoolManagementOpen = false
                        isActivityHubOpen = false
                        showLandingScreen = true
                    },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                NavigationDrawerItem(
                    label = { Text("Schools & Colleges") },
                    selected = isSchoolManagementOpen,
                    onClick = {
                        scope.launch { drawerState.close() }
                        isSchoolManagementOpen = true
                    },
                    icon = { Icon(Icons.Default.Apartment, contentDescription = "Schools & Colleges") },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                NavigationDrawerItem(
                    label = { Text("Academic Year / Calendar") },
                    selected = isAcademicCalendarOpen,
                    onClick = {
                        scope.launch { drawerState.close() }
                        isAcademicCalendarOpen = true
                    },
                    icon = { Icon(Icons.Default.CalendarMonth, contentDescription = "Academic Calendar") },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                NavigationDrawerItem(
                    label = { Text("Class Games & Toolkit") },
                    selected = isActivityHubOpen,
                    onClick = {
                        scope.launch { drawerState.close() }
                        isActivityHubOpen = true
                    },
                    icon = { Icon(Icons.Default.EmojiEvents, contentDescription = "Class Games & Toolkit") },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                NavigationDrawerItem(
                    label = { Text("Manage Classes") },
                    selected = false,
                    onClick = { 
                        scope.launch { drawerState.close() }
                        showLandingScreen = false
                        viewModel.selectTab(LmsTab.CLASSES)
                    },
                    icon = { Icon(Icons.Default.School, contentDescription = "Classes") },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                NavigationDrawerItem(
                    label = { Text("Student Roster") },
                    selected = false,
                    onClick = { 
                        scope.launch { drawerState.close() }
                        rosterViewModel.openStudentRoster()
                    },
                    icon = { Icon(Icons.Default.People, contentDescription = "Student Roster") },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                
                NavigationDrawerItem(
                    label = { Text("Progress Analytics") },
                    selected = !showLandingScreen && uiState.selectedTab == LmsTab.ANALYTICS,
                    onClick = {
                        scope.launch { drawerState.close() }
                        showLandingScreen = false
                        viewModel.selectTab(LmsTab.ANALYTICS)
                    },
                    icon = { Icon(Icons.Default.Assessment, contentDescription = "Progress Analytics") },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                NavigationDrawerItem(
                    label = { Text("Examinations Hub") },
                    selected = false,
                    onClick = { 
                        scope.launch { drawerState.close() }
                        showLandingScreen = false
                        academicInitialSubTab = 1
                        viewModel.selectTab(LmsTab.ACADEMIC)
                    },
                    icon = { Icon(Icons.Default.Assessment, contentDescription = "Examinations Hub") },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                NavigationDrawerItem(
                    label = { Text("Teacher Planner & Diary") },
                    selected = false,
                    onClick = { 
                        scope.launch { drawerState.close() }
                        viewModel.openPlanner()
                    },
                    icon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = "Planner") },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                NavigationDrawerItem(
                    label = { Text("Classroom Schedule") },
                    selected = false,
                    onClick = { 
                        scope.launch { drawerState.close() }
                        viewModel.openScheduleScreen()
                    },
                    icon = { Icon(Icons.Default.Schedule, contentDescription = "Classroom Schedule") },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                NavigationDrawerItem(
                    label = { Text("Generate Reports") },
                    selected = false,
                    onClick = { 
                        scope.launch { drawerState.close() }
                        viewModel.openGenerateReportDialog()
                    },
                    icon = { Icon(Icons.Default.Assessment, contentDescription = "Generate Reports") },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                NavigationDrawerItem(
                    label = { Text("Settings") },
                    selected = uiState.isSettingsOpen,
                    onClick = { 
                        scope.launch { drawerState.close() }
                        viewModel.openSettings()
                    },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                NavigationDrawerItem(
                    label = { Text("Export Backup (JSON)") },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                        exportBackupLauncher.launch("classroom_lms_backup_$stamp.json")
                    },
                    icon = { Icon(Icons.Default.CloudUpload, contentDescription = "Export Backup") },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                NavigationDrawerItem(
                    label = { Text("Restore from Backup") },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                    },
                    icon = { Icon(Icons.Default.CloudDownload, contentDescription = "Restore Backup") },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                NavigationDrawerItem(
                    label = { 
                        Text(if (settingsUiState.isCheckingForUpdates) "Checking for Updates..." else "Check for Updates") 
                    },
                    selected = false,
                    onClick = { 
                        scope.launch { drawerState.close() }
                        settingsViewModel.checkForUpdates(isManual = true)
                    },
                    icon = { Icon(Icons.Default.SystemUpdate, contentDescription = "Check for Updates") },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                Spacer(modifier = Modifier.weight(1f))
                
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Classroom LMS v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.outline
                    )
                }

                NavigationDrawerItem(
                    label = { Text("Go Back") },
                    selected = false,
                    onClick = { scope.launch { drawerState.close() } },
                    icon = { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Go Back") },
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 16.dp)
                )
            }
        }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
        if (showLandingScreen) {
            if (showSchoolSelector && schoolUiState.schools.isNotEmpty()) {
                SchoolSelectionScreen(
                    schools = schoolUiState.schools,
                    classrooms = schoolUiState.classrooms,
                    teacherName = googleAccount?.givenName ?: googleAccount?.displayName,
                    onSelectSchool = { schoolId ->
                        schoolViewModel.selectSchoolFilter(schoolId)
                        showSchoolSelector = false
                    },
                    onManageSchools = { isSchoolManagementOpen = true }
                )
            } else {
                TeacherLandingScreen(
                    teacherName = googleAccount?.givenName ?: googleAccount?.displayName,
                    onLoginClick = { signInLauncher.launch(authManager.getSignInIntent()) },
                    onMenuClick = { scope.launch { drawerState.open() } },
                    onOpenAcademicCalendar = { isAcademicCalendarOpen = true },
                    onOpenClass = { cls, targetTab ->
                        viewModel.selectClassroom(cls.id)
                        viewModel.selectTab(targetTab)
                        showLandingScreen = false
                    },
                    onCreateClass = { rosterViewModel.openAddClassroom() },
                    onOpenPlanner = { viewModel.openPlanner() },
                    onOpenTimetable = { viewModel.openScheduleScreen() },
                    selectedSchoolFilterId = schoolUiState.selectedSchoolFilterId,
                    schools = schoolUiState.schools,
                    onSwitchSchool = { showSchoolSelector = true }
                )
            }
        } else {
        Scaffold(
            modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            val headerClassrooms = remember(uiState.classrooms, schoolUiState.selectedSchoolFilterId, uiState.activeClassroom) {
                val filterId = schoolUiState.selectedSchoolFilterId
                if (filterId == null) {
                    uiState.classrooms
                } else {
                    val filtered = uiState.classrooms.filter { it.schoolId == filterId }
                    val active = uiState.activeClassroom
                    if (active != null && filtered.none { it.id == active.id }) {
                        listOf(active) + filtered
                    } else {
                        filtered
                    }
                }
            }
            ClassroomHeader(
                activeClassroom = uiState.activeClassroom,
                classrooms = headerClassrooms,
                onSelectClassroom = { viewModel.selectClassroom(it.id) },
                onMenuClick = { scope.launch { drawerState.open() } },
                onManageClassrooms = { viewModel.selectTab(LmsTab.CLASSES) },
                onHomeClick = { showLandingScreen = true }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                val tabs = listOf(
                    Triple(LmsTab.DASHBOARD, Icons.Filled.Dashboard to Icons.Outlined.Dashboard, "Overview"),
                    Triple(LmsTab.CLASSES, Icons.Filled.School to Icons.Filled.School, "Classes"),
                    Triple(LmsTab.ACADEMIC, Icons.AutoMirrored.Filled.Grading to Icons.AutoMirrored.Outlined.Grading, "Academic"),
                    Triple(LmsTab.STUDENTS, Icons.Filled.People to Icons.Outlined.People, "Students"),
                    Triple(LmsTab.ATTENDANCE, Icons.Filled.EventAvailable to Icons.Outlined.EventAvailable, "Attend")
                )

                tabs.forEach { (tab, icons, label) ->
                    val isSelected = uiState.selectedTab == tab
                    val (filledIcon, outlinedIcon) = icons

                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { viewModel.selectTab(tab) },
                        icon = {
                            Icon(
                                imageVector = if (isSelected) filledIcon else outlinedIcon,
                                contentDescription = label
                            )
                        },
                        label = {
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.testTag("nav_tab_${label.lowercase()}")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                when (uiState.selectedTab) {
                    LmsTab.DASHBOARD -> DashboardScreen(
                        uiState = uiState,
                        viewModel = viewModel,
                        onOpenHomework = {
                            academicInitialSubTab = 3
                            viewModel.selectTab(LmsTab.ACADEMIC)
                        },
                        onOpenGamesHub = { isActivityHubOpen = true },
                        rosterViewModel = rosterViewModel,
                        studentSupportViewModel = studentSupportViewModel
                    )
                    LmsTab.CLASSES -> ClassesScreen(
                        classrooms = uiState.classrooms,
                        archivedClassrooms = rosterUiState.archivedClassrooms,
                        activeClassroomId = uiState.activeClassroom?.id,
                        onSelectClassroom = { viewModel.selectClassroom(it.id) },
                        onAddClassroom = { rosterViewModel.openAddClassroom() },
                        onEditClassroom = { rosterViewModel.openEditClassroom(it) },
                        onArchiveClassroom = {
                            rosterViewModel.archiveClassroom(it, uiState.activeClassroom?.id)
                        },
                        onRestoreClassroom = { rosterViewModel.restoreClassroom(it) }
                    )
                    LmsTab.ANALYTICS -> AnalyticsScreen(
                        uiState = uiState,
                        viewModel = viewModel,
                        studentSupportViewModel = studentSupportViewModel
                    )
                    LmsTab.STUDENTS -> com.aistudio.classroomlms.ui.screens.StudentDirectoryScreen(
                        uiState = uiState,
                        viewModel = viewModel,
                        rosterViewModel = rosterViewModel,
                        studentSupportViewModel = studentSupportViewModel
                    )
                    LmsTab.ACADEMIC -> AcademicWorkScreen(
                        uiState = uiState,
                        viewModel = viewModel,
                        initialSubTab = academicInitialSubTab,
                        rosterViewModel = rosterViewModel,
                        selectedSubTabOverride = academicInitialSubTab,
                        onSubTabChange = { academicInitialSubTab = it }
                    )
                    LmsTab.ATTENDANCE -> AttendanceScreen(uiState = uiState, viewModel = viewModel)
                }
            }
        }
    }
        }

    // --- MODAL DIALOGS & BOTTOM SHEETS ---

    if (isAcademicCalendarOpen) {
        AcademicCalendarScreen(
            onBack = { isAcademicCalendarOpen = false }
        )
    }

    if (isSchoolManagementOpen) {
        SchoolManagementScreen(
            onBack = { isSchoolManagementOpen = false }
        )
    }

    if (isActivityHubOpen) {
        ClassroomActivityHubScreen(
            classroomName = uiState.activeClassroom?.name ?: "Classroom",
            onBack = { isActivityHubOpen = false }
        )
    }

    if (examUiState.gradingExam != null) {
        com.aistudio.classroomlms.ui.screens.FullMarksEntryWorkspace(
            exam = examUiState.gradingExam!!,
            uiState = uiState,
            examViewModel = examViewModel,
            examUiState = examUiState,
            onBack = { examViewModel.closeGradingWorkspace() }
        )
    }

    if (uiState.isScheduleScreenOpen) {
        ClassroomScheduleScreen(
            uiState = uiState,
            viewModel = viewModel,
            onBack = { viewModel.closeScheduleScreen() }
        )
    }

    // 1. Add / Edit Classroom Dialog
    if (isAddEditClassroomOpen) {
        val initialClassroom = rosterUiState.editingClassroom
        AddEditClassroomDialog(
            initialClassroom = initialClassroom,
            onDismiss = {
                rosterViewModel.closeAddEditClassroom()
                rosterViewModel.closeDialogs()
            },
            onSave = { classroom ->
                rosterViewModel.saveClassroom(classroom)
            }
        )
    }

    // 2. Add / Edit Student Dialog
    if (isAddEditStudentOpen) {
        val activeClassId = rosterUiState.editingStudent?.classroomId ?: uiState.activeClassroom?.id
        if (activeClassId == null) {
            LaunchedEffect(Unit) {
                rosterViewModel.closeAddEditStudent()
                viewModel.showToast("Create or select a class before adding students")
            }
        } else {
            val isClassroomLinked = !uiState.activeClassroom?.linkedSpreadsheetId.isNullOrBlank()
            val initialStudent = rosterUiState.editingStudent
            AddEditStudentDialog(
                classroomId = activeClassId,
                initialStudent = initialStudent,
                isClassroomLinked = isClassroomLinked,
                onDismiss = {
                    rosterViewModel.closeAddEditStudent()
                    rosterViewModel.closeDialogs()
                },
                onSave = { student ->
                    rosterViewModel.saveStudent(student)
                }
            )
        }
    }

    // 3. Add / Edit Assignment Dialog
    if (isAddEditAssignmentOpen) {
        val activeClassId = gradingUiState.editingAssignment?.classroomId ?: uiState.activeClassroom?.id
        if (activeClassId == null) {
            LaunchedEffect(Unit) {
                gradingViewModel.closeAddEditAssignment()
                viewModel.showToast("Create or select a class before adding assignments")
            }
        } else {
            val initialAssignment = gradingUiState.editingAssignment
            AddEditAssignmentDialog(
                classroomId = activeClassId,
                initialAssignment = initialAssignment,
                onDismiss = {
                    gradingViewModel.closeAddEditAssignment()
                },
                onSave = { assignment ->
                    gradingViewModel.saveAssignment(assignment)
                },
                prefillTitle = gradingUiState.prefillAssignmentTitle,
                prefillDescription = gradingUiState.prefillAssignmentDescription
            )
        }
    }


    // 4. Grading Dialog
    if (gradingUiState.isGradingSubmissionOpen && gradingUiState.gradingSubmission != null && gradingUiState.gradingAssignment != null && gradingUiState.gradingStudent != null) {
        GradeSubmissionDialog(
            submission = gradingUiState.gradingSubmission!!,
            assignment = gradingUiState.gradingAssignment!!,
            student = gradingUiState.gradingStudent!!,
            onDismiss = { gradingViewModel.closeGradingDialog() },
            onSave = { updatedSub ->
                gradingViewModel.saveSubmission(updatedSub)
            }
        )
    }

    // 5. Student Detail Modal Sheet
    if (uiState.selectedStudentProfile != null) {
        val student = uiState.selectedStudentProfile!!.student
        val trajectory = uiState.analytics.studentTrajectories.find { it.student.id == student.id }
        val studentInterventions = uiState.interventions.filter { it.studentId == student.id }

        val studentDiscipline = uiState.disciplineRecords.filter { it.studentId == student.id }
        val studentLiveAssessments = uiState.liveAssessments.filter { it.studentId == student.id }
        val studentActivities = activityUiState.activities.filter {
            it.firstWinnerStudentId == student.id ||
                it.secondWinnerStudentId == student.id ||
                it.thirdWinnerStudentId == student.id
        }

        StudentDetailDialog(
            summary = uiState.selectedStudentProfile!!,
            trajectory = trajectory,
            interventions = studentInterventions,
            disciplineRecords = studentDiscipline,
            liveAssessments = studentLiveAssessments,
            studentActivities = studentActivities,
            classroomName = uiState.activeClassroom?.name ?: "Classroom",
            isClassroomLinked = !uiState.activeClassroom?.linkedSpreadsheetId.isNullOrBlank(),
            onDismiss = { viewModel.closeStudentProfile() },
            onEditStudent = {
                viewModel.closeStudentProfile()
                rosterViewModel.openEditStudent(student)
            },
            onDeleteStudent = {
                studentToDelete = student
                viewModel.closeStudentProfile()
            },
            onLogIntervention = {
                viewModel.closeStudentProfile()
                studentSupportViewModel.openAddIntervention(student)
            },
            onLogDiscipline = {
                viewModel.closeStudentProfile()
                studentSupportViewModel.openAddDiscipline(student)
            },
            onLogLiveAssessment = {
                viewModel.closeStudentProfile()
                studentSupportViewModel.openLiveAssessment(student)
            },
            onExportDisciplineIncidentSlip = { record ->
                studentSupportViewModel.exportDisciplineIncidentSlip(context, student, record)
            },
            onSendWhatsAppRemark = { record ->
                studentSupportViewModel.sendWhatsAppRemark(context, student, record)
            },
            onSendSmsRemark = { record ->
                studentSupportViewModel.sendSmsRemark(context, student, record)
            },
            onExportReport = {
                val report = viewModel.generateStudentPortfolioReportText(student.id)
                viewModel.openExportReport(report, "Student Progress Portfolio - ${student.name}")
            }
        )
    }

    // 6. Teacher Intervention & Action Note Dialog
    if (isAddInterventionOpen) {
        InterventionDialog(
            intervention = supportUiState.editingIntervention,
            initialStudent = supportUiState.interventionStudent,
            students = supportUiState.students,
            onDismiss = {
                studentSupportViewModel.closeInterventionDialog()
            },
            onSave = { studentId, type, title, notes, date, resolved ->
                studentSupportViewModel.saveIntervention(studentId, type, title, notes, date, resolved)
            },
            onDelete = { id ->
                studentSupportViewModel.deleteIntervention(id)
            }
        )
    }

    // 8. Report Export Sheet
    if (uiState.isExportReportOpen && uiState.exportReportContent.isNotEmpty()) {
        ReportExportDialog(
            reportText = uiState.exportReportContent,
            reportTitle = uiState.exportReportTitle,
            onDismiss = {
                viewModel.closeExportReport()
            }
        )
    }

    // Full student roster (scoped to active classroom)
    if (isStudentRosterOpen) {
        StudentRosterScreen(
            students = uiState.students,
            classrooms = uiState.classrooms,
            activeClassroomId = uiState.activeClassroom?.id,
            onBack = { rosterViewModel.closeStudentRoster() },
            onAddStudent = { rosterViewModel.openAddStudent() },
            onEditStudent = { rosterViewModel.openEditStudent(it) },
            onDeleteStudent = { rosterViewModel.deleteStudent(it.id) },
            onReassignClassroom = { student, newId ->
                rosterViewModel.reassignStudentClassroom(student, newId)
            },
            onLogDiscipline = { student ->
                studentSupportViewModel.openAddDiscipline(student)
            },
            onImportCsv = { uri ->
                val classroomId = uiState.activeClassroom?.id ?: return@StudentRosterScreen
                rosterViewModel.importStudentsFromCsv(classroomId, uri)
            }
        )
    }

    // Discipline & Behavior Logging Dialog
    if (isAddEditDisciplineOpen && supportUiState.disciplineStudent != null) {
        val student = supportUiState.disciplineStudent!!
        val activeClassId = uiState.activeClassroom?.id ?: student.classroomId
        val availableStudents = if (supportUiState.students.isNotEmpty()) supportUiState.students else uiState.students
        DisciplineLogDialog(
            student = student,
            students = availableStudents,
            initialRecord = supportUiState.editingDisciplineRecord,
            classroomId = activeClassId,
            onDismiss = {
                studentSupportViewModel.closeDisciplineDialog()
            },
            onSave = { record ->
                studentSupportViewModel.saveDisciplineRecord(record)
            },
            onDelete = { record ->
                studentSupportViewModel.deleteDisciplineRecord(record)
            },
            onSaveAndSendWhatsApp = { targetStudent, record ->
                studentSupportViewModel.saveDisciplineRecord(record)
                studentSupportViewModel.sendWhatsAppRemark(context, targetStudent, record)
            },
            onSaveAndSendSms = { targetStudent, record ->
                studentSupportViewModel.saveDisciplineRecord(record)
                studentSupportViewModel.sendSmsRemark(context, targetStudent, record)
            }
        )
    }

    // Live Class Formative Assessment Dialog
    if (isLiveAssessmentDialogOpen) {
        val activeClassId = uiState.activeClassroom?.id
        if (activeClassId == null) {
            LaunchedEffect(Unit) {
                studentSupportViewModel.closeLiveAssessmentDialog()
                viewModel.showToast("Create or select a class before logging assessments")
            }
        } else {
            val suggestedTopics = remember(plannerUiState.lessonPlans, plannerUiState.lessonPlanSessions) {
                (plannerUiState.lessonPlanSessions.mapNotNull { s ->
                    s.evaluationNote.takeIf { it.isNotBlank() } ?: s.learningOutcome.takeIf { it.isNotBlank() && !s.isClosingSession }
                } + plannerUiState.lessonPlans.map { it.unitTitle })
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .distinct()
                    .take(12)
            }
            LiveAssessmentDialog(
                initialStudent = supportUiState.liveAssessmentStudent,
                students = supportUiState.students,
                initialAssessment = supportUiState.editingLiveAssessment,
                classroomId = activeClassId,
                onDismiss = {
                    studentSupportViewModel.closeLiveAssessmentDialog()
                },
                onSave = { assessment ->
                    studentSupportViewModel.saveLiveAssessment(assessment)
                },
                onDelete = { assessment ->
                    studentSupportViewModel.deleteLiveAssessment(assessment)
                },
                prefillTopic = supportUiState.prefillLiveAssessmentTopic,
                prefillTaskType = supportUiState.prefillLiveAssessmentTaskType,
                suggestedTopics = suggestedTopics
            )
        }
    }

    // Delete Student Confirmation Dialog
    if (studentToDelete != null) {
        AlertDialog(
            onDismissRequest = { studentToDelete = null },
            title = { Text("Delete Student") },
            text = { Text("Are you sure you want to remove '${studentToDelete?.name}'? All grades, attendance, and homework records for this student will be deleted.") },
            confirmButton = {
                Button(
                    onClick = {
                        studentToDelete?.let { rosterViewModel.deleteStudent(it.id) }
                        studentToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { studentToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (uiState.isPlannerOpen && uiState.activeClassroom != null) {
        PlannerScreen(
            classroomId = uiState.activeClassroom!!.id,
            viewModel = viewModel,
            onBack = { viewModel.closePlanner() }
        )
    }

    if (uiState.isSettingsOpen) {
        val settingsUiState by settingsViewModel.uiState.collectAsStateWithLifecycle()
        SettingsScreen(
            uiState = settingsUiState,
            viewModel = settingsViewModel,
            syncViewModel = syncViewModel,
            googleAccountName = googleAccount?.displayName,
            googleAccountEmail = googleAccount?.email,
            onGoogleSignIn = { signInLauncher.launch(authManager.getSignInIntent()) },
            onGoogleSignOut = {
                scope.launch {
                    try {
                        authManager.signOutUser()
                        googleAccount = null
                        syncViewModel.checkSignInStatus()
                        viewModel.showToast("Signed out of Google Sheets")
                    } catch (_: Exception) {
                        viewModel.showToast("Could not complete Google sign-out. Please try again.")
                    }
                }
            },
            onLinkGoogleSheet = {
                if (uiState.activeClassroom == null) {
                    viewModel.showToast("Create or select a class before linking a spreadsheet")
                } else {
                    showLinkSheetDialog = true
                }
            },
            onUnlinkGoogleSheet = {
                uiState.activeClassroom?.id?.let { syncViewModel.linkSpreadsheet(it, "") }
            },
            onDismiss = {
                viewModel.closeSettings()
            }
        )
    }

    if (showLinkSheetDialog && uiState.activeClassroom != null) {
        val currentClassroom = uiState.activeClassroom!!
        LinkGoogleSheetDialog(
            classroom = currentClassroom,
            onDismiss = { showLinkSheetDialog = false },
            onLink = { spreadsheetId ->
                showLinkSheetDialog = false
                syncViewModel.linkSpreadsheet(currentClassroom.id, spreadsheetId)
            },
            onUnlink = {
                showLinkSheetDialog = false
                syncViewModel.linkSpreadsheet(currentClassroom.id, "")
            }
        )
    }

    // App Update Dialog
    if (settingsUiState.isUpdateDialogOpen && settingsUiState.updateInfo != null) {
        UpdateAlertDialog(
            updateInfo = settingsUiState.updateInfo!!,
            isDownloading = settingsUiState.isDownloadingUpdate,
            downloadProgress = settingsUiState.updateDownloadProgress,
            downloadedApkPath = settingsUiState.downloadedApkPath,
            downloadError = settingsUiState.updateDownloadError,
            onDownloadUpdate = { settingsViewModel.downloadAndPrepareUpdate() },
            onDismiss = { settingsViewModel.closeUpdateDialog() }
        )
    }

    // Generate Custom Report Dialog Center
    if (uiState.isGenerateReportDialogOpen) {
        GenerateReportDialog(
            classrooms = uiState.classrooms,
            activeClassroomId = uiState.activeClassroom?.id,
            onDismiss = { viewModel.closeGenerateReportDialog() },
            onGeneratePdf = { reportType, targetClassId, dateRange, atRisk, diff, dist, att ->
                viewModel.generateAndShareCustomPdf(reportType = reportType,
                    targetClassroomId = targetClassId,
                    dateRange = dateRange,
                    includeAtRisk = atRisk,
                    includeDifficulty = diff,
                    includeDistribution = dist,
                    includeAttendance = att
                )
            },
            onPreviewText = { reportType, targetClassId, dateRange, atRisk, diff, dist, att ->
                val reportText = analyticsViewModel.generateCustomReportText(
                    reportType = reportType,
                    targetClassroomId = targetClassId,
                    dateRange = dateRange,
                    includeAtRisk = atRisk,
                    includeDifficulty = diff,
                    includeDistribution = dist,
                    includeAttendance = att
                )
                viewModel.closeGenerateReportDialog()
                viewModel.openExportReport(reportText, "${reportType.title} Preview")
            }
        )
    }

    // Restore Backup Confirmation Dialog
    if (showRestoreWarningDialog && pendingRestoreUri != null) {
        AlertDialog(
            onDismissRequest = {
                showRestoreWarningDialog = false
                pendingRestoreUri = null
            },
            title = { Text("Restore Database Backup?", fontWeight = FontWeight.Bold) },
            text = { Text("Restoring from a backup file will replace all current classrooms, students, grades, and records with the data from the backup file. This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        val uriToRestore = pendingRestoreUri
                        showRestoreWarningDialog = false
                        pendingRestoreUri = null
                        scope.launch { drawerState.close() }
                        uriToRestore?.let { settingsViewModel.restoreBackup(it) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showRestoreWarningDialog = false
                    pendingRestoreUri = null
                }) {
                    Text("Cancel")
                }
            }
        )
    }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp)
            )
        }
    }
}
}

@Composable
fun AppLockScreen(
    onUnlockClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(88.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "App Locked",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Classroom LMS Locked",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Biometric authentication is required to view and manage student records and gradebooks.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = onUnlockClick,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp)
            ) {
                Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Unlock Application", fontWeight = FontWeight.Bold)
            }
        }
    }
}

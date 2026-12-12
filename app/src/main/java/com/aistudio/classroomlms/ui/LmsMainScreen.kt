package com.aistudio.classroomlms.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Quiz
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import com.aistudio.classroomlms.ui.components.MojoMotion
import com.aistudio.classroomlms.ui.components.mojoHeroGradient
import com.aistudio.classroomlms.ui.components.rememberCollapsibleHeaderState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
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

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var academicInitialSubTab by rememberSaveable { mutableIntStateOf(0) }
    var lastNonClassesTab by rememberSaveable { mutableStateOf(LmsTab.DASHBOARD) }
    LaunchedEffect(uiState.selectedTab) {
        if (uiState.selectedTab != LmsTab.CLASSES) {
            lastNonClassesTab = uiState.selectedTab
        }
    }
    var showLandingScreen by rememberSaveable { mutableStateOf(true) }
    var showSchoolSelector by rememberSaveable { mutableStateOf(true) }
    var isSchoolManagementOpen by rememberSaveable { mutableStateOf(false) }
    var isActivityHubOpen by rememberSaveable { mutableStateOf(false) }
    var isAcademicCalendarOpen by rememberSaveable { mutableStateOf(false) }
    var isWebReviewOpen by rememberSaveable { mutableStateOf(false) }

    // Silently check for app updates once per process lifecycle
    LaunchedEffect(Unit) {
        settingsViewModel.checkForUpdates(isManual = false)
    }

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

    val isAddEditClassroomOpen = rosterUiState.isAddEditClassroomOpen
    val isAddEditStudentOpen = rosterUiState.isAddEditStudentOpen
    val isAddInterventionOpen = supportUiState.isAddInterventionOpen
    val isAddEditDisciplineOpen = supportUiState.isAddEditDisciplineOpen
    val isLiveAssessmentDialogOpen = supportUiState.isLiveAssessmentDialogOpen
    val isAddEditAssignmentOpen = gradingUiState.isAddEditAssignmentOpen

    val snackbarHostState = remember { SnackbarHostState() }

    var studentToDelete by remember { mutableStateOf<StudentEntity?>(null) }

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

    val scope = rememberCoroutineScope()
    val authManager = syncViewModel.authManager

    // Return to Launch Landing Screen when pressing Back from inside a class workspace
    BackHandler(enabled = !showLandingScreen && !isAcademicCalendarOpen && !isSchoolManagementOpen && !isActivityHubOpen && !isWebReviewOpen) {
        showLandingScreen = true
    }
    BackHandler(enabled = isWebReviewOpen) {
        isWebReviewOpen = false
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
        val drawerHaptics = LocalHapticFeedback.current
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    modifier = Modifier.width(308.dp)
                ) {
                    val heroBrush = mojoHeroGradient()
                    val teacherLabel = googleAccount?.displayName
                        ?: googleAccount?.givenName
                        ?: "Offline Teacher Mode"
                    val teacherSub = googleAccount?.email
                        ?: "Records stored on this device"

                    @Composable
                    fun DrawerSectionLabel(title: String) {
                        Text(
                            text = title.uppercase(Locale.US),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 24.dp, end = 16.dp, top = 14.dp, bottom = 4.dp)
                        )
                    }

                    @Composable
                    fun DrawerNavItem(
                        label: String,
                        icon: ImageVector,
                        selected: Boolean = false,
                        onClick: () -> Unit
                    ) {
                        NavigationDrawerItem(
                            label = {
                                Text(
                                    text = label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            selected = selected,
                            onClick = {
                                drawerHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                scope.launch { drawerState.close() }
                                onClick()
                            },
                            icon = { Icon(icon, contentDescription = label) },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 1.dp)
                        )
                    }

                    // Branded Hero Header
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(heroBrush)
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(horizontal = 20.dp, vertical = 18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.School,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Classroom LMS",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = teacherLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.White.copy(alpha = 0.9f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = teacherSub,
                                        fontSize = 11.sp,
                                        color = Color.White.copy(alpha = 0.72f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            uiState.activeClassroom?.let { activeCls ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "Active: ${activeCls.name}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Scrollable Grouped Items
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 6.dp)
                    ) {
                        DrawerSectionLabel("Workspace")
                        DrawerNavItem(
                            label = "Home (All Classes)",
                            icon = Icons.Default.Home,
                            selected = showLandingScreen && !isAcademicCalendarOpen && !isSchoolManagementOpen && !isActivityHubOpen,
                            onClick = {
                                isAcademicCalendarOpen = false
                                isSchoolManagementOpen = false
                                isActivityHubOpen = false
                                showLandingScreen = true
                            }
                        )
                        DrawerNavItem(
                            label = "Schools & Colleges",
                            icon = Icons.Default.Apartment,
                            selected = isSchoolManagementOpen,
                            onClick = { isSchoolManagementOpen = true }
                        )
                        DrawerNavItem(
                            label = "Academic Year / Calendar",
                            icon = Icons.Default.CalendarMonth,
                            selected = isAcademicCalendarOpen,
                            onClick = { isAcademicCalendarOpen = true }
                        )
                        DrawerNavItem(
                            label = "Classroom Schedule",
                            icon = Icons.Default.Schedule,
                            selected = uiState.isScheduleScreenOpen,
                            onClick = { viewModel.openScheduleScreen() }
                        )
                        DrawerNavItem(
                            label = "Teacher Planner & Diary",
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            selected = uiState.isPlannerOpen,
                            onClick = { viewModel.openPlanner() }
                        )

                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                        DrawerSectionLabel("Classroom & Insights")
                        DrawerNavItem(
                            label = "Manage Classes",
                            icon = Icons.Default.School,
                            selected = !showLandingScreen && uiState.selectedTab == LmsTab.CLASSES,
                            onClick = {
                                showLandingScreen = false
                                viewModel.selectTab(LmsTab.CLASSES)
                            }
                        )
                        DrawerNavItem(
                            label = "Student Roster",
                            icon = Icons.Default.People,
                            selected = !showLandingScreen && uiState.selectedTab == LmsTab.STUDENTS,
                            onClick = {
                                showLandingScreen = false
                                viewModel.selectTab(LmsTab.STUDENTS)
                            }
                        )
                        DrawerNavItem(
                            label = "Progress Analytics",
                            icon = Icons.Default.AutoGraph,
                            selected = !showLandingScreen && uiState.selectedTab == LmsTab.ANALYTICS,
                            onClick = {
                                showLandingScreen = false
                                viewModel.selectTab(LmsTab.ANALYTICS)
                            }
                        )
                        DrawerNavItem(
                            label = "Examinations Hub",
                            icon = Icons.Default.Quiz,
                            selected = !showLandingScreen && uiState.selectedTab == LmsTab.ACADEMIC && academicInitialSubTab == 1,
                            onClick = {
                                showLandingScreen = false
                                academicInitialSubTab = 1
                                viewModel.selectTab(LmsTab.ACADEMIC)
                            }
                        )
                        DrawerNavItem(
                            label = "Web Review",
                            icon = Icons.Default.CloudSync,
                            selected = isWebReviewOpen,
                            onClick = { isWebReviewOpen = true }
                        )
                        DrawerNavItem(
                            label = "Class Games & Toolkit",
                            icon = Icons.Default.EmojiEvents,
                            selected = isActivityHubOpen,
                            onClick = { isActivityHubOpen = true }
                        )
                        DrawerNavItem(
                            label = "Generate Reports",
                            icon = Icons.Default.Description,
                            onClick = { viewModel.openGenerateReportDialog() }
                        )

                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                        DrawerSectionLabel("System & Data")
                        DrawerNavItem(
                            label = "Settings",
                            icon = Icons.Default.Settings,
                            selected = uiState.isSettingsOpen,
                            onClick = { viewModel.openSettings() }
                        )
                        DrawerNavItem(
                            label = "Export Backup (JSON)",
                            icon = Icons.Default.CloudUpload,
                            onClick = {
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                exportBackupLauncher.launch("classroom_lms_backup_$stamp.json")
                            }
                        )
                        DrawerNavItem(
                            label = "Restore from Backup",
                            icon = Icons.Default.CloudDownload,
                            onClick = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) }
                        )
                        DrawerNavItem(
                            label = if (settingsUiState.isCheckingForUpdates) "Checking for Updates..." else "Check for Updates",
                            icon = Icons.Default.SystemUpdate,
                            onClick = { settingsViewModel.checkForUpdates(isManual = true) }
                        )
                    }

                    // Slim Version Footer
                    HorizontalDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Classroom LMS v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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
        val headerScrollState = rememberCollapsibleHeaderState()
        LaunchedEffect(uiState.selectedTab) {
            headerScrollState.expand()
        }
        Scaffold(
            modifier = modifier
                .fillMaxSize()
                .nestedScroll(headerScrollState.nestedScrollConnection),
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
                onManageClassrooms = {
                    if (uiState.selectedTab == LmsTab.CLASSES) {
                        viewModel.selectTab(lastNonClassesTab)
                    } else {
                        viewModel.selectTab(LmsTab.CLASSES)
                    }
                },
                onHomeClick = { showLandingScreen = true },
                isClassesOpen = uiState.selectedTab == LmsTab.CLASSES,
                collapsibleState = headerScrollState
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                val haptics = LocalHapticFeedback.current
                val tabs = listOf(
                    Triple(LmsTab.DASHBOARD, Icons.Filled.Dashboard to Icons.Outlined.Dashboard, "Overview"),
                    Triple(LmsTab.ACADEMIC, Icons.AutoMirrored.Filled.Grading to Icons.AutoMirrored.Outlined.Grading, "Academic"),
                    Triple(LmsTab.STUDENTS, Icons.Filled.People to Icons.Outlined.People, "Students"),
                    Triple(LmsTab.ATTENDANCE, Icons.Filled.EventAvailable to Icons.Outlined.EventAvailable, "Attend")
                )

                tabs.forEach { (tab, icons, label) ->
                    val isSelected = uiState.selectedTab == tab
                    val (filledIcon, outlinedIcon) = icons

                    NavigationBarItem(
                        selected = isSelected,
                        onClick = {
                            if (!isSelected) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.selectTab(tab)
                            }
                        },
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
                AnimatedContent(
                    targetState = uiState.selectedTab,
                    transitionSpec = {
                        val direction = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                        val animSpec = tween<IntOffset>(
                            durationMillis = MojoMotion.TabTransitionMs,
                            easing = FastOutSlowInEasing
                        )
                        val fadeSpec = tween<Float>(
                            durationMillis = MojoMotion.TabTransitionMs,
                            easing = FastOutSlowInEasing
                        )
                        (fadeIn(fadeSpec) + slideInHorizontally(animSpec) { (it * 0.06f * direction).toInt() })
                            .togetherWith(
                                fadeOut(tween(140)) + slideOutHorizontally(animSpec) { -(it * 0.05f * direction).toInt() }
                            )
                    },
                    label = "mainTabTransition"
                ) { activeTab ->
                    when (activeTab) {
                        LmsTab.DASHBOARD -> DashboardScreen(
                            uiState = uiState,
                            viewModel = viewModel,
                            onOpenHomework = {
                                academicInitialSubTab = 3
                                viewModel.selectTab(LmsTab.ACADEMIC)
                            },
                            onOpenExams = {
                                academicInitialSubTab = 1
                                viewModel.selectTab(LmsTab.ACADEMIC)
                            },
                            onOpenWebReview = { isWebReviewOpen = true },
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
        }

    LmsDialogsHost(
        uiState = uiState,
        viewModel = viewModel,
        rosterUiState = rosterUiState,
        rosterViewModel = rosterViewModel,
        gradingUiState = gradingUiState,
        gradingViewModel = gradingViewModel,
        supportUiState = supportUiState,
        studentSupportViewModel = studentSupportViewModel,
        examUiState = examUiState,
        examViewModel = examViewModel,
        settingsUiState = settingsUiState,
        settingsViewModel = settingsViewModel,
        analyticsViewModel = analyticsViewModel,
        syncViewModel = syncViewModel,
        activityUiState = activityUiState,
        plannerUiState = plannerUiState,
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
        onCloseDrawer = { scope.launch { drawerState.close() } },
        isAcademicCalendarOpen = isAcademicCalendarOpen,
        onCloseAcademicCalendar = { isAcademicCalendarOpen = false },
        isSchoolManagementOpen = isSchoolManagementOpen,
        onCloseSchoolManagement = { isSchoolManagementOpen = false },
        isActivityHubOpen = isActivityHubOpen,
        onCloseActivityHub = { isActivityHubOpen = false },
        isAddEditClassroomOpen = isAddEditClassroomOpen,
        isAddEditStudentOpen = isAddEditStudentOpen,
        isAddInterventionOpen = isAddInterventionOpen,
        isAddEditDisciplineOpen = isAddEditDisciplineOpen,
        isLiveAssessmentDialogOpen = isLiveAssessmentDialogOpen,
        isAddEditAssignmentOpen = isAddEditAssignmentOpen,
        studentToDelete = studentToDelete,
        onSetStudentToDelete = { studentToDelete = it },
        showLinkSheetDialog = showLinkSheetDialog,
        onOpenLinkSheetDialog = { showLinkSheetDialog = true },
        onDismissLinkSheetDialog = { showLinkSheetDialog = false },
        showRestoreWarningDialog = showRestoreWarningDialog,
        pendingRestoreUri = pendingRestoreUri,
        onDismissRestoreWarning = {
            showRestoreWarningDialog = false
            pendingRestoreUri = null
        }
    )
            if (isWebReviewOpen) {
                com.aistudio.classroomlms.ui.screens.WebReviewScreen(
                    onBack = { isWebReviewOpen = false }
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

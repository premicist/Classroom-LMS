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
internal fun LmsDialogsHost(
    uiState: com.aistudio.classroomlms.ui.viewmodel.LmsUiState,
    viewModel: ClassroomViewModel,
    rosterUiState: com.aistudio.classroomlms.ui.viewmodel.RosterUiState,
    rosterViewModel: RosterViewModel,
    gradingUiState: com.aistudio.classroomlms.ui.viewmodel.GradingUiState,
    gradingViewModel: GradingViewModel,
    supportUiState: com.aistudio.classroomlms.ui.viewmodel.StudentSupportUiState,
    studentSupportViewModel: StudentSupportViewModel,
    examUiState: com.aistudio.classroomlms.ui.viewmodel.ExamUiState,
    examViewModel: ExamViewModel,
    settingsUiState: com.aistudio.classroomlms.ui.viewmodel.SettingsUiState,
    settingsViewModel: SettingsViewModel,
    analyticsViewModel: AnalyticsViewModel,
    syncViewModel: SyncViewModel,
    activityUiState: com.aistudio.classroomlms.ui.viewmodel.ClassroomActivityUiState,
    plannerUiState: com.aistudio.classroomlms.ui.viewmodel.PlannerUiState,
    googleAccountName: String?,
    googleAccountEmail: String?,
    onGoogleSignIn: () -> Unit,
    onGoogleSignOut: () -> Unit,
    onCloseDrawer: () -> Unit,
    isAcademicCalendarOpen: Boolean,
    onCloseAcademicCalendar: () -> Unit,
    isSchoolManagementOpen: Boolean,
    onCloseSchoolManagement: () -> Unit,
    isActivityHubOpen: Boolean,
    onCloseActivityHub: () -> Unit,
    isAddEditClassroomOpen: Boolean,
    isAddEditStudentOpen: Boolean,
    isAddInterventionOpen: Boolean,
    isAddEditDisciplineOpen: Boolean,
    isLiveAssessmentDialogOpen: Boolean,
    isAddEditAssignmentOpen: Boolean,
    studentToDelete: StudentEntity?,
    onSetStudentToDelete: (StudentEntity?) -> Unit,
    showLinkSheetDialog: Boolean,
    onOpenLinkSheetDialog: () -> Unit,
    onDismissLinkSheetDialog: () -> Unit,
    showRestoreWarningDialog: Boolean,
    pendingRestoreUri: Uri?,
    onDismissRestoreWarning: () -> Unit
) {
    val context = LocalContext.current
    // --- MODAL DIALOGS & BOTTOM SHEETS ---

    if (isAcademicCalendarOpen) {
        AcademicCalendarScreen(
            onBack = onCloseAcademicCalendar
        )
    }

    if (isSchoolManagementOpen) {
        SchoolManagementScreen(
            onBack = onCloseSchoolManagement
        )
    }

    if (isActivityHubOpen) {
        ClassroomActivityHubScreen(
            classroomName = uiState.activeClassroom?.name ?: "Classroom",
            onBack = onCloseActivityHub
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
                onSetStudentToDelete(student)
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
            onDismissRequest = { onSetStudentToDelete(null) },
            title = { Text("Delete Student") },
            text = { Text("Are you sure you want to remove '${studentToDelete?.name}'? All grades, attendance, and homework records for this student will be deleted.") },
            confirmButton = {
                Button(
                    onClick = {
                        studentToDelete?.let { rosterViewModel.deleteStudent(it.id) }
                        onSetStudentToDelete(null)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { onSetStudentToDelete(null) }) {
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
            googleAccountName = googleAccountName,
            googleAccountEmail = googleAccountEmail,
            onGoogleSignIn = onGoogleSignIn,
            onGoogleSignOut = onGoogleSignOut,
            onLinkGoogleSheet = {
                if (uiState.activeClassroom == null) {
                    viewModel.showToast("Create or select a class before linking a spreadsheet")
                } else {
                    onOpenLinkSheetDialog()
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
            onDismiss = onDismissLinkSheetDialog,
            onLink = { spreadsheetId ->
                onDismissLinkSheetDialog()
                syncViewModel.linkSpreadsheet(currentClassroom.id, spreadsheetId)
            },
            onUnlink = {
                onDismissLinkSheetDialog()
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
            onDismissRequest = onDismissRestoreWarning,
            title = { Text("Restore Database Backup?", fontWeight = FontWeight.Bold) },
            text = { Text("Restoring from a backup file will replace all current classrooms, students, grades, and records with the data from the backup file. This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        val uriToRestore = pendingRestoreUri
                        onDismissRestoreWarning()
                        onCloseDrawer()
                        uriToRestore?.let { settingsViewModel.restoreBackup(it) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissRestoreWarning) {
                    Text("Cancel")
                }
            }
        )
    }
}

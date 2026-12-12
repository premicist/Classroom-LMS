package com.aistudio.classroomlms.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Grade
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.classroomlms.data.entity.SubmissionStatus
import com.aistudio.classroomlms.ui.components.AlertBanner
import com.aistudio.classroomlms.ui.components.AssignmentTypeBadge
import com.aistudio.classroomlms.ui.components.GradeBadge
import com.aistudio.classroomlms.ui.components.GradeDistributionBarChart
import com.aistudio.classroomlms.ui.components.QuickStatCard
import com.aistudio.classroomlms.ui.components.DashboardSkeleton
import com.aistudio.classroomlms.ui.components.EmptyState
import com.aistudio.classroomlms.ui.components.StudentAvatar
import com.aistudio.classroomlms.ui.components.tactilePress
import com.aistudio.classroomlms.ui.theme.statusInfo
import com.aistudio.classroomlms.ui.theme.statusSuccess
import com.aistudio.classroomlms.ui.theme.statusWarning
import com.aistudio.classroomlms.ui.util.LocalWindowSizeCategory
import com.aistudio.classroomlms.ui.util.adaptiveGridColumns
import com.aistudio.classroomlms.ui.util.adaptiveHorizontalPadding
import androidx.hilt.navigation.compose.hiltViewModel
import com.aistudio.classroomlms.ui.viewmodel.ClassroomViewModel
import com.aistudio.classroomlms.ui.viewmodel.GradingViewModel
import com.aistudio.classroomlms.ui.viewmodel.AnalyticsViewModel
import com.aistudio.classroomlms.ui.viewmodel.StudentSupportViewModel
import com.aistudio.classroomlms.ui.viewmodel.RosterViewModel
import com.aistudio.classroomlms.ui.viewmodel.LmsTab
import com.aistudio.classroomlms.ui.viewmodel.LmsUiState

data class ServicePortalTile(
    val title: String,
    val icon: ImageVector,
    val color: Color,
    val onClick: () -> Unit
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    uiState: LmsUiState,
    viewModel: ClassroomViewModel,
    modifier: Modifier = Modifier,
    onOpenHomework: () -> Unit = { viewModel.selectTab(LmsTab.ACADEMIC) },
    onOpenExams: () -> Unit = { viewModel.selectTab(LmsTab.ACADEMIC) },
    onOpenWebReview: () -> Unit = {},
    onOpenGamesHub: () -> Unit = {},
    gradingViewModel: GradingViewModel = hiltViewModel(),
    rosterViewModel: RosterViewModel = hiltViewModel(),
    analyticsViewModel: AnalyticsViewModel = hiltViewModel(),
    studentSupportViewModel: StudentSupportViewModel = hiltViewModel()
) {
    val analytics = uiState.analytics
    var showBehaviorStudentPicker by remember { mutableStateOf(false) }

    val portalTiles = listOf(
        ServicePortalTile(
            title = "Attendance",
            icon = Icons.Default.EventAvailable,
            color = MaterialTheme.colorScheme.statusSuccess,
            onClick = { viewModel.selectTab(LmsTab.ATTENDANCE) }
        ),
        ServicePortalTile(
            title = "Homework",
            icon = Icons.AutoMirrored.Filled.MenuBook,
            color = MaterialTheme.colorScheme.primary,
            onClick = onOpenHomework
        ),
        ServicePortalTile(
            title = "New Task",
            icon = Icons.Default.Add,
            color = MaterialTheme.colorScheme.primary,
            onClick = { gradingViewModel.openAddAssignment() }
        ),
        ServicePortalTile(
            title = "Roster",
            icon = Icons.Default.People,
            color = MaterialTheme.colorScheme.tertiary,
            onClick = { viewModel.selectTab(LmsTab.STUDENTS) }
        ),
        ServicePortalTile(
            title = "Timetable",
            icon = Icons.Default.Schedule,
            color = MaterialTheme.colorScheme.tertiary,
            onClick = { viewModel.openScheduleScreen() }
        ),
        ServicePortalTile(
            title = "Planner",
            icon = Icons.AutoMirrored.Filled.EventNote,
            color = MaterialTheme.colorScheme.secondary,
            onClick = { viewModel.openPlanner() }
        ),
        ServicePortalTile(
            title = "Behavior",
            icon = Icons.Default.Warning,
            color = MaterialTheme.colorScheme.secondary,
            onClick = {
                when (uiState.students.size) {
                    0 -> viewModel.showToast("Add a student to log behavior")
                    1 -> studentSupportViewModel.openAddDiscipline(uiState.students.first())
                    else -> showBehaviorStudentPicker = true
                }
            }
        ),
        ServicePortalTile(
            title = "PDF Reports",
            icon = Icons.Default.Share,
            color = MaterialTheme.colorScheme.statusInfo,
            onClick = { viewModel.openGenerateReportDialog() }
        ),
        ServicePortalTile(
            title = "Assessment",
            icon = Icons.Default.Grade,
            color = MaterialTheme.colorScheme.error,
            onClick = { studentSupportViewModel.openLiveAssessment() }
        ),
        ServicePortalTile(
            title = "Class Games",
            icon = Icons.Default.EmojiEvents,
            color = Color(0xFFD97706),
            onClick = onOpenGamesHub
        ),
        ServicePortalTile(
            title = "Exams",
            icon = Icons.Default.Quiz,
            color = MaterialTheme.colorScheme.secondary,
            onClick = onOpenExams
        ),
        ServicePortalTile(
            title = "Web Review",
            icon = Icons.Default.CloudSync,
            color = MaterialTheme.colorScheme.statusInfo,
            onClick = onOpenWebReview
        ),
        ServicePortalTile(
            title = "AI Insights",
            icon = Icons.Default.AutoAwesome,
            color = MaterialTheme.colorScheme.primary,
            onClick = {
                val report = analyticsViewModel.generateProgressAnalyticsReportText()
                viewModel.openExportReport(report, title = "TCMS AI Progress Insights & Audit")
            }
        )
    )

    val windowSize = LocalWindowSizeCategory.current
    val isCompact = windowSize.isCompact
    val portalColumns = windowSize.adaptiveGridColumns(compact = 2, medium = 3, expanded = 4)
    val horizontalPadding = windowSize.adaptiveHorizontalPadding()

    if (uiState.isLoading) {
        DashboardSkeleton(
            modifier = modifier.padding(horizontal = horizontalPadding)
        )
        return
    }

    if (uiState.classrooms.isNotEmpty() && uiState.activeClassroom == null) {
        val firstClassroom = uiState.classrooms.first()
        EmptyState(
            icon = Icons.Default.School,
            title = "Select a classroom",
            message = "Choose a classroom to view its attendance, assignments, and progress.",
            actionLabel = "Open ${firstClassroom.name}",
            onAction = { viewModel.selectClassroom(firstClassroom.id) },
            modifier = modifier.fillMaxSize()
        )
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = horizontalPadding),
        contentPadding = PaddingValues(top = 12.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(if (isCompact) 12.dp else 16.dp)
    ) {
        // Empty Classroom Welcome State
        if (uiState.classrooms.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = "No Classrooms",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Welcome to Classroom LMS",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "No classrooms found. Add your first classroom to begin managing student rosters, daily attendance, and grading.",
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { rosterViewModel.openAddClassroom() },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Create First Classroom")
                        }
                    }
                }
            }
        }

        // Today's Routine Hero Banner
        item {
            val (isHoliday, summaryMessage) = viewModel.getTodayClassesSummary()

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isHoliday) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                    else MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(1.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(if (isCompact) 12.dp else 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isCompact) 38.dp else 44.dp)
                            .clip(CircleShape)
                            .background(
                                if (isHoliday) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.primaryContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isHoliday) Icons.Default.BeachAccess else Icons.Default.Schedule,
                            contentDescription = null,
                            tint = if (isHoliday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(if (isCompact) 20.dp else 22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(if (isCompact) 10.dp else 14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Today's Schedule Routine",
                            fontSize = if (isCompact) 13.sp else 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = summaryMessage,
                            fontSize = if (isCompact) 12.sp else 13.sp,
                            fontWeight = if (isHoliday) FontWeight.Bold else FontWeight.Medium,
                            color = if (isHoliday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    OutlinedButton(
                        onClick = { viewModel.openScheduleScreen() },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = if (isCompact) 8.dp else 10.dp, vertical = 4.dp)
                    ) {
                        Text("Routine", fontSize = if (isCompact) 10.sp else 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Quick-Portal Service Grid
        item {
            Column {
                Text(
                    text = "Quick Portal & Services",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("portal_service_grid"),
                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp),
                    maxItemsInEachRow = portalColumns
                ) {
                    portalTiles.forEach { tile ->
                        PortalTileCard(
                            tile = tile,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // At-Risk Alert Banner (if any)
        if (analytics.atRiskStudents.isNotEmpty()) {
            item {
                AlertBanner(
                    title = "${analytics.atRiskStudents.size} Students Require Attention",
                    message = "Low grades, chronic attendance issues, or missing assignments flagged.",
                    actionText = "Review",
                    onAction = { viewModel.selectTab(LmsTab.ANALYTICS) }
                )
            }
        }

        // Class Performance Metrics
        item {
            Column {
                Text(
                    text = "Class Performance Overview",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickStatCard(
                        title = "Class Average",
                        value = "${"%.1f".format(analytics.averagePercentage)}%",
                        subtitle = "GPA: ${"%.2f".format(analytics.averageGpa)}",
                        icon = Icons.Default.Grade,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.selectTab(LmsTab.ANALYTICS) }
                    )
                    QuickStatCard(
                        title = "Attendance Rate",
                        value = "${"%.1f".format(analytics.todayAttendanceRate)}%",
                        subtitle = "Today's check-in",
                        icon = Icons.Default.EventAvailable,
                        accentColor = MaterialTheme.colorScheme.statusSuccess,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.selectTab(LmsTab.ATTENDANCE) }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickStatCard(
                        title = "Students",
                        value = "${analytics.totalStudents}",
                        subtitle = "Tap to manage roster",
                        icon = Icons.Default.People,
                        accentColor = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.selectTab(LmsTab.STUDENTS) }
                    )
                    QuickStatCard(
                        title = "Pending Grading",
                        value = "${analytics.pendingGradingCount}",
                        subtitle = "${analytics.totalAssignments} total tasks",
                        icon = Icons.AutoMirrored.Filled.Assignment,
                        accentColor = if (analytics.pendingGradingCount > 0) MaterialTheme.colorScheme.statusWarning else MaterialTheme.colorScheme.statusSuccess,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.selectTab(LmsTab.ACADEMIC) }
                    )
                }
            }
        }

        // Grade Distribution Histogram Card with Rounded Formatting Fix
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Grade Distribution",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "High: ${analytics.highestPercentage.toInt()}% • Low: ${analytics.lowestPercentage.toInt()}%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    GradeDistributionBarChart(
                        distribution = analytics.distribution,
                        totalStudents = analytics.totalStudents
                    )
                }
            }
        }

        // Active Assignments Preview
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Upcoming & Recent Assignments",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "View All",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { viewModel.selectTab(LmsTab.ACADEMIC) }
                                .padding(4.dp)
                        )
                    }

                    if (uiState.assignments.isEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No assignments created yet. Tap '+ New Task' above to create one.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Spacer(modifier = Modifier.height(8.dp))
                        uiState.assignments.take(3).forEach { assignment ->
                            val subs = uiState.submissions.filter { it.assignmentId == assignment.id }
                            val graded = subs.count { it.status == SubmissionStatus.GRADED }
                            val total = uiState.students.size.coerceAtLeast(1)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { viewModel.selectTab(LmsTab.ACADEMIC) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AssignmentTypeBadge(type = assignment.type)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = assignment.title,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Due: ${assignment.dueDate} • ${assignment.maxPoints.toInt()} pts",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "$graded/$total Graded",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (graded == total) MaterialTheme.colorScheme.statusSuccess else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Performers
        if (uiState.studentGradeSummaries.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(1.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Top Academic Performers",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        uiState.studentGradeSummaries.take(3).forEachIndexed { index, summary ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { viewModel.openStudentProfile(summary) }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#${index + 1}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.width(28.dp)
                                )
                                StudentAvatar(
                                    name = summary.student.name,
                                    colorHex = summary.student.avatarColorHex,
                                    photoPath = summary.student.photoPath,
                                    sizeDp = 34
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = summary.student.name,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "HW: ${"%.1f".format(summary.homeworkCompletionRate)}% • Attendance: ${"%.1f".format(summary.attendanceRate)}%",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                GradeBadge(
                                    letterGrade = summary.letterGrade,
                                    percentage = summary.percentage
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBehaviorStudentPicker) {
        AlertDialog(
            onDismissRequest = { showBehaviorStudentPicker = false },
            title = { Text("Select Student", fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(280.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(uiState.students, key = { it.id }) { s ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    showBehaviorStudentPicker = false
                                    studentSupportViewModel.openAddDiscipline(s)
                                }
                                .padding(vertical = 8.dp, horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StudentAvatar(name = s.name, colorHex = s.avatarColorHex, photoPath = s.photoPath, sizeDp = 32)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(s.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                if (s.studentNumber.isNotBlank()) {
                                    Text("ID: ${s.studentNumber}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showBehaviorStudentPicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun PortalTileCard(
    tile: ServicePortalTile,
    modifier: Modifier = Modifier
) {
    val isCompact = LocalWindowSizeCategory.current.isCompact

    Surface(
        modifier = modifier
            .tactilePress(pressedScale = 0.94f, onClick = tile.onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        ),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    vertical = if (isCompact) 10.dp else 12.dp,
                    horizontal = if (isCompact) 6.dp else 8.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(if (isCompact) 40.dp else 44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(tile.color.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tile.icon,
                    contentDescription = tile.title,
                    tint = tile.color,
                    modifier = Modifier.size(if (isCompact) 20.dp else 22.dp)
                )
            }
            Spacer(modifier = Modifier.height(if (isCompact) 6.dp else 8.dp))
            Text(
                text = tile.title,
                fontSize = if (isCompact) 11.sp else 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

package com.aistudio.classroomlms.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.classroomlms.data.entity.AttendanceStatus
import com.aistudio.classroomlms.ui.components.QuickAttendanceSelector
import com.aistudio.classroomlms.ui.components.CircularProgressGauge
import com.aistudio.classroomlms.ui.components.EmptyState
import com.aistudio.classroomlms.ui.components.StudentAvatar
import com.aistudio.classroomlms.ui.components.StudentSortControl
import com.aistudio.classroomlms.ui.theme.onStatusSuccess
import com.aistudio.classroomlms.ui.theme.statusSuccess
import com.aistudio.classroomlms.ui.theme.statusWarning
import com.aistudio.classroomlms.ui.util.LocalWindowSizeCategory
import com.aistudio.classroomlms.ui.util.adaptiveHorizontalPadding
import com.aistudio.classroomlms.ui.util.StudentSortOrder
import com.aistudio.classroomlms.ui.util.sortedByStudent
import com.aistudio.classroomlms.ui.viewmodel.AttendanceUiState
import com.aistudio.classroomlms.ui.viewmodel.AttendanceViewModel
import com.aistudio.classroomlms.ui.viewmodel.ClassroomViewModel
import com.aistudio.classroomlms.ui.viewmodel.LmsUiState
import com.aistudio.classroomlms.util.NepaliDateConverter
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun AttendanceScreen(
    uiState: LmsUiState,
    viewModel: ClassroomViewModel,
    modifier: Modifier = Modifier,
    attendanceViewModel: AttendanceViewModel = hiltViewModel()
) {
    val attendanceUiState by attendanceViewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Daily Check-in, 1 = Automated Reports
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val todayStr = remember { dateFormat.format(Date()) }
    val yesterdayStr = remember {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        dateFormat.format(cal.time)
    }

    var selectedDate by remember { mutableStateOf(todayStr) }
    var showFaceScanner by remember { mutableStateOf(false) }

    if (showFaceScanner && uiState.activeClassroom != null) {
        val activeClassroom = uiState.activeClassroom!!
        FaceAttendanceScreen(
            classroomId = activeClassroom.id,
            classroomName = activeClassroom.name,
            selectedDate = selectedDate,
            onBack = { showFaceScanner = false }
        )
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Tab Header
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Daily Check-in", fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Automated Reports", fontWeight = FontWeight.Bold) }
            )
        }

        if (selectedTab == 0) {
            // --- DAILY CHECK-IN VIEW ---
            DailyAttendanceCheckInView(
                uiState = uiState,
                viewModel = viewModel,
                attendanceViewModel = attendanceViewModel,
                attendanceUiState = attendanceUiState,
                selectedDate = selectedDate,
                todayStr = todayStr,
                yesterdayStr = yesterdayStr,
                onDateSelected = { selectedDate = it },
                onOpenFaceScanner = { showFaceScanner = true }
            )
        } else {
            // --- AUTOMATED ATTENDANCE REPORTS VIEW ---
            AutomatedAttendanceReportsView(
                uiState = uiState,
                viewModel = viewModel,
                attendanceViewModel = attendanceViewModel,
                attendanceUiState = attendanceUiState
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DailyAttendanceCheckInView(
    uiState: LmsUiState,
    viewModel: ClassroomViewModel,
    attendanceViewModel: AttendanceViewModel,
    attendanceUiState: AttendanceUiState,
    selectedDate: String,
    todayStr: String,
    yesterdayStr: String,
    onDateSelected: (String) -> Unit,
    onOpenFaceScanner: () -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
                        cal.timeInMillis = millis
                        onDateSelected(dateFormat.format(cal.time))
                    }
                    showDatePicker = false
                }) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    val context = LocalContext.current
    val allStudents = if (attendanceUiState.students.isNotEmpty()) attendanceUiState.students else uiState.students
    val allAttendance = if (attendanceUiState.attendanceRecords.isNotEmpty()) attendanceUiState.attendanceRecords else uiState.attendanceRecords
    val dateRecords = allAttendance.filter { it.date == selectedDate }
    var studentSortOrder by rememberSaveable { mutableStateOf(StudentSortOrder.NAME) }
    var isGroupedByStatus by rememberSaveable(selectedDate) {
        mutableStateOf(selectedDate != todayStr && dateRecords.isNotEmpty())
    }
    val sortedStudents = allStudents.sortedByStudent(studentSortOrder) { it }
    val isCompact = LocalWindowSizeCategory.current.isCompact
    val horizontalPadding = LocalWindowSizeCategory.current.adaptiveHorizontalPadding()
    val recordMap = dateRecords.associateBy { it.studentId }

    val recordedDates = remember(allAttendance, todayStr, yesterdayStr) {
        allAttendance
            .groupBy { it.date }
            .keys
            .filter { it != todayStr && it != yesterdayStr }
            .sortedDescending()
            .take(15)
    }

    fun shiftDate(days: Int) {
        runCatching {
            val parsed = dateFormat.parse(selectedDate) ?: Date()
            val cal = Calendar.getInstance().apply {
                time = parsed
                add(Calendar.DAY_OF_YEAR, days)
            }
            onDateSelected(dateFormat.format(cal.time))
        }
    }

    val presCount = dateRecords.count { it.status == AttendanceStatus.PRESENT }
    val absCount = dateRecords.count { it.status == AttendanceStatus.ABSENT }
    val lateCount = dateRecords.count { it.status == AttendanceStatus.LATE }
    val excusCount = dateRecords.count { it.status == AttendanceStatus.EXCUSED }
    val totalStudents = allStudents.size.coerceAtLeast(1)
    val attendanceRate = (((presCount + excusCount).toDouble() / totalStudents) * 100.0).toInt()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = horizontalPadding),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(if (isCompact) 10.dp else 14.dp)
    ) {
        // Optional Face-Scan Auto Attendance Trigger (additive alongside manual attendance)
        if (uiState.activeClassroom != null && allStudents.isNotEmpty()) {
            item {
                OutlinedButton(
                    onClick = onOpenFaceScanner,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Face,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Scan Faces (Auto-Mark Present)", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Date & Summary Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(1.dp)
            ) {
                Column(modifier = Modifier.padding(if (isCompact) 12.dp else 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            IconButton(
                                onClick = { shiftDate(-1) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Previous Day",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = "Date",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            val bsDateSubtitle = remember(selectedDate) {
                                NepaliDateConverter.adDateStringToBsDevanagari(selectedDate, includeWeekday = true)
                            }
                            Column {
                                Text(
                                    text = selectedDate,
                                    fontSize = if (isCompact) 14.sp else 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (bsDateSubtitle.isNotBlank()) {
                                    Text(
                                        text = bsDateSubtitle,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            IconButton(
                                onClick = { shiftDate(1) },
                                enabled = selectedDate < todayStr,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Next Day",
                                    tint = if (selectedDate < todayStr) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                )
                            }
                        }

                        IconButton(
                            onClick = { showDatePicker = true },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = "Pick Date",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Quick & Recorded Back-Date Strip
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item {
                            DatePill(
                                label = "Today",
                                isSelected = selectedDate == todayStr,
                                onClick = { onDateSelected(todayStr) }
                            )
                        }
                        item {
                            DatePill(
                                label = "Yesterday",
                                isSelected = selectedDate == yesterdayStr,
                                onClick = { onDateSelected(yesterdayStr) }
                            )
                        }
                        items(recordedDates) { pastDate ->
                            val pastCount = allAttendance.count { it.date == pastDate && it.status == AttendanceStatus.ABSENT }
                            val shortDate = pastDate.takeLast(5) // MM-DD
                            val label = if (pastCount > 0) "$shortDate (${pastCount}A)" else "$shortDate ✓"
                            DatePill(
                                label = label,
                                isSelected = selectedDate == pastDate,
                                onClick = {
                                    onDateSelected(pastDate)
                                    isGroupedByStatus = true
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Metrics row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .padding(if (isCompact) 8.dp else 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = if (isCompact) "Rate" else "Attendance Rate", fontSize = if (isCompact) 10.sp else 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(text = "$attendanceRate%", fontSize = if (isCompact) 14.sp else 16.sp, fontWeight = FontWeight.Bold, color = if (attendanceRate >= 85) MaterialTheme.colorScheme.statusSuccess else MaterialTheme.colorScheme.error)
                        }
                        Column {
                            Text(text = "Present", fontSize = if (isCompact) 10.sp else 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(text = "$presCount", fontSize = if (isCompact) 14.sp else 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.statusSuccess)
                        }
                        Column {
                            Text(text = "Absent", fontSize = if (isCompact) 10.sp else 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(text = "$absCount", fontSize = if (isCompact) 14.sp else 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                        }
                        Column {
                            Text(text = "Late", fontSize = if (isCompact) 10.sp else 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(text = "$lateCount", fontSize = if (isCompact) 14.sp else 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.statusWarning)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Mark All Present Action
                    Button(
                        onClick = { attendanceViewModel.markAllPresent(selectedDate) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.statusSuccess,
                            contentColor = MaterialTheme.colorScheme.onStatusSuccess
                        )
                    ) {
                        Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Mark All Students Present", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Student Roster
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Class Roster (${allStudents.size})",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Tap badge to change",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { isGroupedByStatus = !isGroupedByStatus },
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.ViewList, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isGroupedByStatus) "Roster Order" else "Group by Status",
                        fontSize = 11.sp
                    )
                }

                StudentSortControl(
                    order = studentSortOrder,
                    onOrderSelected = { studentSortOrder = it }
                )
            }
        }

        if (allStudents.isNotEmpty() && dateRecords.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Default.EventAvailable,
                    title = "No attendance recorded",
                    message = "Review the roster below and mark attendance for $selectedDate.",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (allStudents.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Default.School,
                    title = "No students enrolled",
                    message = "Add students to this classroom before taking attendance.",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (isGroupedByStatus && allStudents.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Grouped Attendance Summary", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Absent → Late → Excused → Present", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedButton(
                            onClick = {
                                val summary = attendanceViewModel.buildAttendanceSummaryText(selectedDate)
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Attendance Summary", summary))
                                attendanceViewModel.showToast("Summary copied to clipboard")
                            },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy", fontSize = 11.sp)
                        }
                    }
                }
            }

            val groupOrder = listOf(
                AttendanceStatus.ABSENT to Color(0xFFDC2626),
                AttendanceStatus.LATE to Color(0xFFD97706),
                AttendanceStatus.EXCUSED to Color(0xFF2563EB),
                AttendanceStatus.PRESENT to Color(0xFF16A34A)
            )

            groupOrder.forEach { (statusGroup, groupColor) ->
                val groupStudents = sortedStudents.filter {
                    (recordMap[it.id]?.status ?: AttendanceStatus.PRESENT) == statusGroup
                }
                if (groupStudents.isNotEmpty()) {
                    item(key = "header_${statusGroup.name}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(groupColor)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${statusGroup.displayName} (${groupStudents.size})",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = groupColor
                            )
                        }
                    }

                    items(groupStudents, key = { "grp_${statusGroup.name}_${it.id}" }) { student ->
                        val record = recordMap[student.id]
                        val currentStatus = record?.status ?: AttendanceStatus.PRESENT
                        AttendanceStudentRowCard(
                            student = student,
                            remarks = record?.remarks,
                            currentStatus = currentStatus,
                            onStatusSelected = { status ->
                                attendanceViewModel.recordAttendanceStatus(
                                    studentId = student.id,
                                    date = selectedDate,
                                    status = status
                                )
                            }
                        )
                    }
                }
            }
        } else {
            items(sortedStudents, key = { it.id }) { student ->
                val record = recordMap[student.id]
                val currentStatus = record?.status ?: AttendanceStatus.PRESENT
                AttendanceStudentRowCard(
                    student = student,
                    remarks = record?.remarks,
                    currentStatus = currentStatus,
                    onStatusSelected = { status ->
                        attendanceViewModel.recordAttendanceStatus(
                            studentId = student.id,
                            date = selectedDate,
                            status = status
                        )
                    }
                )
            }
        }

        if (allStudents.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = {
                        attendanceViewModel.submitAttendanceForDate(selectedDate)
                        isGroupedByStatus = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isGroupedByStatus) "Re-Submit & Refresh Groups" else "Submit Attendance",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun AttendanceStudentRowCard(
    student: com.aistudio.classroomlms.data.entity.StudentEntity,
    remarks: String?,
    currentStatus: AttendanceStatus,
    onStatusSelected: (AttendanceStatus) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(0.5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StudentAvatar(
                name = student.name,
                colorHex = student.avatarColorHex,
                photoPath = student.photoPath,
                sizeDp = 36
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = student.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = student.studentNumber,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!remarks.isNullOrEmpty()) {
                    Text(
                        text = "Note: $remarks",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.statusWarning
                    )
                }
            }

            QuickAttendanceSelector(
                status = currentStatus,
                onStatusSelected = onStatusSelected,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AutomatedAttendanceReportsView(
    uiState: LmsUiState,
    viewModel: ClassroomViewModel,
    attendanceViewModel: AttendanceViewModel,
    attendanceUiState: AttendanceUiState
) {
    val context = LocalContext.current
    val report = attendanceUiState.attendanceReport ?: uiState.attendanceReport
    var reportSortOrder by rememberSaveable { mutableStateOf(StudentSortOrder.NAME) }

    if (report == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("No attendance data logged yet.")
        }
        return
    }

    val windowSize = LocalWindowSizeCategory.current
    val isCompact = windowSize.isCompact
    val horizontalPadding = windowSize.adaptiveHorizontalPadding()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = horizontalPadding),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(if (isCompact) 10.dp else 14.dp)
    ) {
        // Executive Attendance Analytics Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(1.dp)
            ) {
                Column(modifier = Modifier.padding(if (isCompact) 12.dp else 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Automated Attendance Report",
                                fontSize = if (isCompact) 14.sp else 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = report.dateRangeText,
                                fontSize = if (isCompact) 10.sp else 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Button(
                                onClick = {
                                    val text = attendanceViewModel.generateFormattedAttendanceReportText()
                                    viewModel.openExportReport(text)
                                },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = if (isCompact) 6.dp else 8.dp, vertical = 4.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Export", fontSize = if (isCompact) 10.sp else 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = {
                                    attendanceViewModel.exportAttendanceRollSheet(context)
                                },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = if (isCompact) 6.dp else 8.dp, vertical = 4.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Assessment, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Print Roll", fontSize = if (isCompact) 10.sp else 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        CircularProgressGauge(
                            percentage = report.overallAttendanceRate,
                            title = "Overall Rate",
                            sizeDp = if (isCompact) 78 else 90,
                            strokeWidthDp = if (isCompact) 7 else 9,
                            accentColor = if (report.overallAttendanceRate >= 85) MaterialTheme.colorScheme.statusSuccess else MaterialTheme.colorScheme.error
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ReportStatLine("Total Sessions", "${report.totalDaysRecorded} days", MaterialTheme.colorScheme.primary)
                            ReportStatLine("Present Logged", "${report.totalPresent}", MaterialTheme.colorScheme.statusSuccess)
                            ReportStatLine("Absent Logged", "${report.totalAbsent}", MaterialTheme.colorScheme.error)
                            ReportStatLine("Late Logged", "${report.totalLate}", MaterialTheme.colorScheme.statusWarning)
                        }
                    }
                }
            }
        }

        // Chronic Absenteeism Alerts (<85%)
        if (report.chronicAbsentees.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Alert",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Chronic Absenteeism Alert (${report.chronicAbsentees.size})",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        report.chronicAbsentees.forEach { s ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "• ${s.student.name}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = "${s.attendanceRate}% (${s.absentCount} absences)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }

        // Perfect Attendance Honor Roll (100%)
        if (report.perfectAttendance.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Star",
                                tint = MaterialTheme.colorScheme.statusSuccess,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Perfect Attendance Honor Roll (${report.perfectAttendance.size})",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        report.perfectAttendance.forEach { s ->
                            Text(
                                text = "★ ${s.student.name} (${s.student.studentNumber})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        // Student Roster Attendance Breakdown Table
        item {
            Text(
                text = "Student Attendance Records",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                StudentSortControl(
                    order = reportSortOrder,
                    onOrderSelected = { reportSortOrder = it }
                )
            }
        }

        items(report.studentSummaries.sortedByStudent(reportSortOrder) { it.student }, key = { it.student.id }) { s ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(0.5.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudentAvatar(
                        name = s.student.name,
                        colorHex = s.student.avatarColorHex,
                        photoPath = s.student.photoPath,
                        sizeDp = 34
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = s.student.name,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Pres: ${s.presentCount} • Abs: ${s.absentCount} • Late: ${s.lateCount}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Rate Badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (s.attendanceRate >= 90) MaterialTheme.colorScheme.statusSuccess.copy(alpha = 0.15f)
                                else if (s.attendanceRate >= 85) MaterialTheme.colorScheme.statusWarning.copy(alpha = 0.15f)
                                else MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${s.attendanceRate}%",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (s.attendanceRate >= 90) MaterialTheme.colorScheme.statusSuccess
                            else if (s.attendanceRate >= 85) MaterialTheme.colorScheme.statusWarning
                            else MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportStatLine(label: String, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "$label: ",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DatePill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isSelected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

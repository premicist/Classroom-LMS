package com.aistudio.classroomlms.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Grade
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.classroomlms.data.entity.ExamCategory
import com.aistudio.classroomlms.data.entity.ExamEntity
import com.aistudio.classroomlms.data.entity.ExamMarkEntity
import com.aistudio.classroomlms.data.entity.StudentEntity
import com.aistudio.classroomlms.domain.merit.LeaderboardSummary
import com.aistudio.classroomlms.domain.merit.StudentExamAggregate
import com.aistudio.classroomlms.domain.merit.SubjectTopper
import com.aistudio.classroomlms.ui.components.StudentSortControl
import com.aistudio.classroomlms.ui.components.WebReviewTab
import com.aistudio.classroomlms.ui.theme.statusSuccess
import com.aistudio.classroomlms.ui.util.LocalWindowSizeCategory
import com.aistudio.classroomlms.ui.util.StudentSortOrder
import com.aistudio.classroomlms.ui.util.adaptiveHorizontalPadding
import com.aistudio.classroomlms.ui.util.sortedByStudent
import com.aistudio.classroomlms.ui.viewmodel.ClassroomViewModel
import com.aistudio.classroomlms.ui.viewmodel.ExamHubTab
import com.aistudio.classroomlms.ui.viewmodel.ExamUiState
import com.aistudio.classroomlms.ui.viewmodel.ExamViewModel
import com.aistudio.classroomlms.ui.viewmodel.LmsUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


@Composable
fun FullMarksEntryWorkspace(
    exam: ExamEntity,
    uiState: LmsUiState,
    examViewModel: ExamViewModel,
    examUiState: ExamUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    BackHandler(onBack = onBack)

    var studentSortOrder by rememberSaveable { mutableStateOf(StudentSortOrder.NAME) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var isSearchVisible by rememberSaveable { mutableStateOf(false) }

    val allStudents = if (examUiState.students.isNotEmpty()) examUiState.students else uiState.students
    val marks = examUiState.examMarks.filter { it.examId == exam.id }

    val sortedStudents = allStudents.sortedByStudent(studentSortOrder) { it }
    val filteredStudents = remember(sortedStudents, searchQuery) {
        if (searchQuery.isBlank()) {
            sortedStudents
        } else {
            val q = searchQuery.trim().lowercase(Locale.getDefault())
            sortedStudents.filter {
                it.name.lowercase(Locale.getDefault()).contains(q) ||
                it.studentNumber.lowercase(Locale.getDefault()).contains(q)
            }
        }
    }

    val totalStudents = allStudents.size.coerceAtLeast(1)
    val gradedCount = marks.count { it.marksObtained != null || it.isAbsent }
    val absentCount = marks.count { it.isAbsent }
    val passedCount = marks.count { it.marksObtained != null && !it.isAbsent && it.marksObtained >= exam.passMarks }
    val failedCount = marks.count { it.marksObtained != null && !it.isAbsent && it.marksObtained < exam.passMarks }
    val progressFraction = (gradedCount.toFloat() / totalStudents.toFloat()).coerceIn(0f, 1f)

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            // 1. Sleek Top Bar
            Surface(
                tonalElevation = 2.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = exam.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${exam.category.displayName} â€¢ Full: ${exam.fullMarks.toInt()} â€¢ Pass: ${exam.passMarks.toInt()}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }

                        IconButton(onClick = { isSearchVisible = !isSearchVisible }) {
                            Icon(
                                if (isSearchVisible) Icons.Default.Close else Icons.Default.Search,
                                contentDescription = "Search Student",
                                tint = if (isSearchVisible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        StudentSortControl(
                            order = studentSortOrder,
                            onOrderSelected = { studentSortOrder = it }
                        )

                        IconButton(onClick = { examViewModel.exportExamReport(context, exam) }) {
                            Icon(
                                Icons.Default.Share,
                                contentDescription = "Export PDF",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (isSearchVisible) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search by student name or roll number...", fontSize = 12.sp) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
            }

            // 2. Grading Progress & Statistics Strip
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Grading Progress: $gradedCount / $totalStudents (${(progressFraction * 100).toInt()}%)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.statusSuccess.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "$passedCount Pass",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.statusSuccess,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            if (failedCount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = "$failedCount Fail",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (absentCount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFFF97316).copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = "$absentCount Absent",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFEA580C),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }

            // 3. Virtualized Students LazyColumn with imePadding and bottom spacing
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredStudents, key = { it.id }) { student ->
                    val markRecord = marks.find { it.studentId == student.id }
                    FullMarksEntryStudentCard(
                        student = student,
                        exam = exam,
                        markRecord = markRecord,
                        onSaveMark = { mark -> examViewModel.saveExamMark(mark) }
                    )
                }
            }
        }
    }
}

@Composable
fun FullMarksEntryStudentCard(
    student: StudentEntity,
    exam: ExamEntity,
    markRecord: ExamMarkEntity?,
    onSaveMark: (ExamMarkEntity) -> Unit
) {
    var textValue by remember(markRecord?.marksObtained) {
        mutableStateOf(markRecord?.marksObtained?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "")
    }
    var isAbsent by remember(markRecord?.isAbsent) {
        mutableStateOf(markRecord?.isAbsent ?: false)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isAbsent) {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Student Initials / Avatar
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (isAbsent) MaterialTheme.colorScheme.error.copy(alpha = 0.2f)
                        else MaterialTheme.colorScheme.primaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = student.name.split(" ").mapNotNull { it.firstOrNull()?.toString() }.take(2).joinToString("").ifEmpty { "S" },
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = if (isAbsent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Student Name & Roll Number
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = student.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Roll #${student.studentNumber.ifBlank { student.id.toString() }}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(3.dp))
                // Absent Toggle Chip
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isAbsent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.clickable {
                        val newAbsent = !isAbsent
                        isAbsent = newAbsent
                        if (newAbsent) {
                            textValue = ""
                            onSaveMark(
                                ExamMarkEntity(
                                    id = markRecord?.id ?: 0L,
                                    examId = exam.id,
                                    studentId = student.id,
                                    marksObtained = null,
                                    isAbsent = true,
                                    remarks = markRecord?.remarks.orEmpty()
                                )
                            )
                        } else {
                            onSaveMark(
                                ExamMarkEntity(
                                    id = markRecord?.id ?: 0L,
                                    examId = exam.id,
                                    studentId = student.id,
                                    marksObtained = null,
                                    isAbsent = false,
                                    remarks = markRecord?.remarks.orEmpty()
                                )
                            )
                        }
                    }
                ) {
                    Text(
                        text = if (isAbsent) "ABSENT" else "Mark Absent",
                        fontSize = 10.sp,
                        fontWeight = if (isAbsent) FontWeight.Bold else FontWeight.Medium,
                        color = if (isAbsent) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Right side: Spacious Marks Box + Max Suffix + Pass/Fail Pill
            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = textValue,
                        onValueChange = { input ->
                            if (input.isEmpty() || input.toDoubleOrNull() != null) {
                                textValue = input
                                val markDouble = input.toDoubleOrNull()
                                if (markDouble != null) {
                                    isAbsent = false
                                    onSaveMark(
                                        ExamMarkEntity(
                                            id = markRecord?.id ?: 0L,
                                            examId = exam.id,
                                            studentId = student.id,
                                            marksObtained = markDouble.coerceIn(0.0, exam.fullMarks),
                                            isAbsent = false,
                                            remarks = markRecord?.remarks.orEmpty()
                                        )
                                    )
                                } else if (input.isEmpty()) {
                                    onSaveMark(
                                        ExamMarkEntity(
                                            id = markRecord?.id ?: 0L,
                                            examId = exam.id,
                                            studentId = student.id,
                                            marksObtained = null,
                                            isAbsent = false,
                                            remarks = markRecord?.remarks.orEmpty()
                                        )
                                    )
                                }
                            }
                        },
                        placeholder = { Text("-", fontSize = 16.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .width(86.dp)
                            .height(50.dp),
                        textStyle = LocalTextStyle.current.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        ),
                        shape = RoundedCornerShape(10.dp),
                        enabled = !isAbsent
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Text(
                        text = "/ ${exam.fullMarks.toInt()}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Pass / Fail / Absent status badge
                val currentScore = markRecord?.marksObtained
                val isPassed = currentScore != null && currentScore >= exam.passMarks
                val percentage = if (currentScore != null && exam.fullMarks > 0) (currentScore / exam.fullMarks * 100).toInt() else null

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = when {
                        isAbsent -> MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                        currentScore == null -> MaterialTheme.colorScheme.surfaceVariant
                        isPassed -> MaterialTheme.colorScheme.statusSuccess.copy(alpha = 0.15f)
                        else -> MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                    }
                ) {
                    Text(
                        text = when {
                            isAbsent -> "ABSENT"
                            currentScore == null -> "PENDING"
                            isPassed -> "PASS â€¢ $percentage%"
                            else -> "FAIL â€¢ $percentage%"
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            isAbsent -> MaterialTheme.colorScheme.error
                            currentScore == null -> MaterialTheme.colorScheme.onSurfaceVariant
                            isPassed -> MaterialTheme.colorScheme.statusSuccess
                            else -> MaterialTheme.colorScheme.error
                        },
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

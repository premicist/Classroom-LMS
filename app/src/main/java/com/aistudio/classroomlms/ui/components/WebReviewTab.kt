package com.aistudio.classroomlms.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.aistudio.classroomlms.data.entity.ExamEntity
import com.aistudio.classroomlms.data.entity.StudentEntity
import com.aistudio.classroomlms.data.entity.WebSubmissionEntity
import com.aistudio.classroomlms.ui.viewmodel.WebReviewUiState
import com.aistudio.classroomlms.ui.viewmodel.WebReviewViewModel
import com.aistudio.classroomlms.ui.viewmodel.WebSourceFilter
import org.json.JSONObject

private data class ParsedWebAnswer(
    val key: String,
    val text: String,
    val fileUrls: List<String>
)

@Composable
fun WebReviewTab(
    modifier: Modifier = Modifier,
    webViewModel: WebReviewViewModel = hiltViewModel()
) {
    val state by webViewModel.uiState.collectAsStateWithLifecycle()
    var showRosterDialog by remember { mutableStateOf(false) }
    var showConfigDialog by remember { mutableStateOf(false) }
    var showLinkDialog by remember { mutableStateOf(false) }

    val isClassroomLinked = state.linkedWebClass.isNotBlank() && state.linkedWebSection.isNotBlank()

    // Strict per-classroom isolation with flexible format matching (e.g. "Grade 12" == "12", "12C-1" -> Class 12, Sec C, Roll 1)
    val filteredSubmissions = remember(
        state.submissions,
        state.sourceFilter,
        state.searchQuery,
        state.linkedWebClass,
        state.linkedWebSection,
        state.classroomStudents
    ) {
        if (!isClassroomLinked) return@remember emptyList()
        val normClass = normalizeWebClass(state.linkedWebClass)
        val normSection = state.linkedWebSection.trim().replace(Regex("\\s+"), " ").lowercase()
        val derivedPairs = state.classroomStudents.mapNotNull { st ->
            Regex("^(\\d+)\\s*([A-Za-z]+)\\s*-\\s*(\\d+)$").matchEntire(st.studentNumber.trim())?.let { m ->
                m.groupValues[1] to m.groupValues[2].lowercase()
            }
        }.toSet()

        val q = state.searchQuery.trim().lowercase()
        state.submissions.filter { item ->
            val itemCls = normalizeWebClass(item.studentClass)
            val itemSec = item.section.trim().replace(Regex("\\s+"), " ").lowercase()
            val matchesLink = itemCls == normClass && itemSec == normSection
            val matchesDerived = (itemCls to itemSec) in derivedPairs
            if (!matchesLink && !matchesDerived) return@filter false

            val matchesFilter = when (state.sourceFilter) {
                WebSourceFilter.ALL -> true
                WebSourceFilter.PRACTICE -> item.sourceType == "PRACTICE"
                WebSourceFilter.SCHEDULED -> item.sourceType == "SCHEDULED"
            }
            val matchesQuery = q.isEmpty() ||
                item.studentName.lowercase().contains(q) ||
                item.rollNo.lowercase().contains(q) ||
                item.setOrTestId.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    state.selectedSubmission?.let { selected ->
        WebSubmissionReviewDialog(
            submission = selected,
            exams = state.classroomExams,
            students = state.classroomStudents,
            isSaving = state.isSavingGrade,
            errorMessage = state.errorMessage,
            onDismiss = { webViewModel.closeSubmission() },
            onSave = { grade, remarks, examId, studentId ->
                webViewModel.saveGradeAndOptionalExamMark(
                    submission = selected,
                    grade = grade,
                    remarks = remarks,
                    targetExamId = examId,
                    targetStudentId = studentId
                )
            }
        )
    }

    if (showRosterDialog) {
        PushRosterDialog(
            defaultClass = state.linkedWebClass.ifBlank {
                state.activeClassroom?.gradeLevel?.ifBlank { state.activeClassroom?.name.orEmpty() }.orEmpty()
            },
            defaultSection = state.linkedWebSection.ifBlank {
                state.activeClassroom?.roomNumber?.ifBlank { "A" } ?: "A"
            },
            studentCount = state.classroomStudents.size,
            onDismiss = { showRosterDialog = false },
            onConfirm = { cls, sec ->
                showRosterDialog = false
                webViewModel.pushRosterToWeb(cls, sec)
            }
        )
    }

    if (showLinkDialog) {
        LinkClassroomDialog(
            classroomName = state.activeClassroom?.name ?: "Active Classroom",
            defaultClass = state.linkedWebClass.ifBlank {
                state.activeClassroom?.gradeLevel?.ifBlank { state.activeClassroom?.name.orEmpty() }.orEmpty()
            },
            defaultSection = state.linkedWebSection.ifBlank {
                state.activeClassroom?.roomNumber?.ifBlank { "A" } ?: "A"
            },
            onDismiss = { showLinkDialog = false },
            onConfirm = { cls, sec ->
                showLinkDialog = false
                webViewModel.linkClassroomToWeb(cls, sec)
            }
        )
    }

    if (showConfigDialog) {
        WebSyncSettingsDialog(
            initialPracticeUrl = state.practiceUrl,
            initialScheduledUrl = state.scheduledUrl,
            initialPracticeToken = state.practiceToken,
            initialScheduledToken = state.scheduledToken,
            onDismiss = { showConfigDialog = false },
            onSave = { pUrl, sUrl, pToken, sToken ->
                showConfigDialog = false
                webViewModel.saveWebConfig(pUrl, sUrl, pToken, sToken)
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Action Bar: Sync Submissions + Push Roster + Settings
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { webViewModel.syncAllSubmissions() },
                enabled = !state.isSyncing,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                if (state.isSyncing) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text(if (state.isSyncing) "Syncing…" else "Sync Web Work", fontSize = 12.sp)
            }

            OutlinedButton(
                onClick = { showRosterDialog = true },
                enabled = !state.isPushingRoster,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (state.isPushingRoster) "Pushing…" else "Push Roster", fontSize = 12.sp)
            }

            IconButton(onClick = { showConfigDialog = true }) {
                Icon(Icons.Default.Settings, contentDescription = "Web sync settings")
            }
        }

        // Status / Error banners
        state.statusMessage?.let { msg ->
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(msg, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = { webViewModel.clearMessages() }, modifier = Modifier.size(20.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Dismiss", modifier = Modifier.size(14.dp))
                    }
                }
            }
        }

        state.errorMessage?.let { err ->
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(err, fontSize = 12.sp, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.weight(1f))
                    IconButton(onClick = { webViewModel.clearMessages() }, modifier = Modifier.size(20.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Dismiss", modifier = Modifier.size(14.dp))
                    }
                }
            }
        }

        // Active Classroom Scope Banner (strict isolation)
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isClassroomLinked) {
                        "Showing only: Class ${state.linkedWebClass} · Section ${state.linkedWebSection}"
                    } else {
                        "Link ${state.activeClassroom?.name ?: "this classroom"} to a Web Class & Section to view its submissions"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { showLinkDialog = true }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                    Text(if (isClassroomLinked) "Change" else "Link Now", fontSize = 12.sp)
                }
            }
        }

        // Source Filter + Search
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(WebSourceFilter.entries) { filter ->
                FilterChip(
                    selected = state.sourceFilter == filter,
                    onClick = { webViewModel.setSourceFilter(filter) },
                    label = { Text(filter.label, fontSize = 11.sp) },
                    modifier = Modifier.height(30.dp)
                )
            }
        }

        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = { webViewModel.setSearchQuery(it) },
            placeholder = { Text("Search student, roll no, or test ID…", fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        // Submissions List
        if (!isClassroomLinked) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "This classroom is not linked to a Web Class & Section yet.\nTap \"Link Now\" or \"Push Roster\" so only this class's students appear here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = { showLinkDialog = true }) {
                        Text("Link Class & Section")
                    }
                }
            }
        } else if (filteredSubmissions.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "No submissions for Class ${state.linkedWebClass} · Section ${state.linkedWebSection} yet.\nTap \"Sync Web Work\" to pull new answers.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                // Show "Publish Top-10 Results" banner for each Scheduled Test in this class
                val scheduledByTest = filteredSubmissions
                    .filter { it.sourceType == "SCHEDULED" }
                    .groupBy { it.setOrTestId }
                scheduledByTest.forEach { (testId, list) ->
                    val gradedCount = list.count { it.teacherGrade.isNotBlank() }
                    item(key = "publish-$testId") {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(testId, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "$gradedCount / ${list.size} checked",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                                Button(
                                    onClick = { webViewModel.publishTestResults(testId, true) },
                                    enabled = !state.isPublishingResults && gradedCount > 0,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        if (state.isPublishingResults) "Publishing…" else "Publish Results",
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }

                items(filteredSubmissions, key = { it.id }) { item ->
                    WebSubmissionCard(
                        item = item,
                        onClick = { webViewModel.openSubmission(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun WebSubmissionCard(item: WebSubmissionEntity, onClick: () -> Unit) {
    val isGraded = item.teacherGrade.isNotBlank()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.studentName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                AssistChip(
                    onClick = onClick,
                    label = {
                        Text(
                            if (isGraded) "Graded: ${item.teacherGrade}" else "Pending Review",
                            fontSize = 11.sp
                        )
                    }
                )
            }
            Text(
                text = "Class ${item.studentClass}-${item.section} • Roll #${item.rollNo} • ${item.sourceType}",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = item.setOrTestId,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (item.numericalScore != null && item.numericalTotal != null) {
                    Text(
                        text = "Auto: ${item.numericalScore.toInt()}/${item.numericalTotal.toInt()}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WebSubmissionReviewDialog(
    submission: WebSubmissionEntity,
    exams: List<ExamEntity>,
    students: List<StudentEntity>,
    isSaving: Boolean,
    errorMessage: String? = null,
    onDismiss: () -> Unit,
    onSave: (grade: String, remarks: String, examId: Long?, studentId: Long?) -> Unit
) {
    val context = LocalContext.current
    var gradeText by remember(submission.id) { mutableStateOf(submission.teacherGrade) }
    var remarksText by remember(submission.id) { mutableStateOf(submission.teacherRemarks) }

    // Auto-match local student by Roll No. (supports "12C-1" vs "1") or Name
    val matchedStudent = remember(submission, students) {
        val normRoll = extractTrailingRoll(submission.rollNo)
        students.find {
            extractTrailingRoll(it.studentNumber).equals(normRoll, ignoreCase = true)
        } ?: students.find {
            it.name.trim().replace(Regex("\\s+"), " ").equals(
                submission.studentName.trim().replace(Regex("\\s+"), " "),
                ignoreCase = true
            )
        }
    }
    var selectedExam by remember { mutableStateOf<ExamEntity?>(exams.firstOrNull()) }
    var recordToExam by remember { mutableStateOf(matchedStudent != null && exams.isNotEmpty()) }
    var examDropdownExpanded by remember { mutableStateOf(false) }

    val parsedAnswers = remember(submission.answersJson) { parseAnswersJson(submission.answersJson) }
    val perQuestionMarks = remember(submission.id) { mutableStateMapOf<String, String>() }
    val compiledTotal = remember(perQuestionMarks.toMap()) {
        val values = perQuestionMarks.values.mapNotNull { it.trim().toDoubleOrNull() }
        if (values.isEmpty()) null else values.sum()
    }
    LaunchedEffect(compiledTotal) {
        if (compiledTotal != null) {
            gradeText = if (compiledTotal % 1.0 == 0.0) {
                compiledTotal.toInt().toString()
            } else {
                String.format(java.util.Locale.US, "%.2f", compiledTotal).trimEnd('0').trimEnd('.')
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(submission.studentName, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "Class ${submission.studentClass}-${submission.section} • Roll #${submission.rollNo}",
                                fontSize = 12.sp
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                )
            },
            bottomBar = {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!errorMessage.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorMessage,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                        Button(
                            onClick = {
                                onSave(
                                    gradeText,
                                    remarksText,
                                    if (recordToExam) selectedExam?.id else null,
                                    if (recordToExam) matchedStudent?.id else null
                                )
                            },
                            enabled = !isSaving && gradeText.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isSaving) "Saving…" else "Save Marks & Sync to Sheet")
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Summary Banner
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Set / Test: ${submission.setOrTestId}", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        if (submission.numericalScore != null && submission.numericalTotal != null) {
                            Text("Auto Numerical Score: ${submission.numericalScore} / ${submission.numericalTotal}", fontSize = 13.sp)
                        }
                        if (submission.submittedAt.isNotBlank()) {
                            Text("Submitted: ${submission.submittedAt}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                // Per-question Answers
                Text("Submitted Answers", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                parsedAnswers.forEach { ans ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(ans.key.uppercase(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            if (ans.text.isNotBlank()) {
                                Text(ans.text, fontSize = 14.sp)
                            }
                            ans.fileUrls.forEachIndexed { urlIdx, fileUrl ->
                                if (ans.fileUrls.size > 1) {
                                    Text("Page ${urlIdx + 1} of ${ans.fileUrls.size}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                val directImgUrl = toDriveImagePreviewUrl(fileUrl)
                                if (directImgUrl != null) {
                                    AsyncImage(
                                        model = directImgUrl,
                                        contentDescription = "Student attachment ${urlIdx + 1} for ${ans.key}",
                                        contentScale = ContentScale.FillWidth,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 260.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fileUrl)))
                                            }
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fileUrl)))
                                    }
                                ) {
                                    Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (ans.fileUrls.size > 1) "Open Page ${urlIdx + 1} (Image / PDF)"
                                        else "Open Attachment (Image / PDF)"
                                    )
                                }
                            }
                            // Per-question Marks input (auto-compiles Total below)
                            OutlinedTextField(
                                value = perQuestionMarks[ans.key] ?: "",
                                onValueChange = { perQuestionMarks[ans.key] = it },
                                label = { Text("Marks for ${ans.key.uppercase()}") },
                                placeholder = { Text("e.g. 1, 4.5, 8") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Live Compiled Total Summary
                if (compiledTotal != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Compiled Total Marks", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(gradeText, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                HorizontalDivider()

                // Grading Form
                Text("Assign Marks & Feedback", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = gradeText,
                    onValueChange = { gradeText = it },
                    label = { Text("Marks / Grade (e.g. 24 or 24/30)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = remarksText,
                    onValueChange = { remarksText = it },
                    label = { Text("Teacher Remarks") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                if (matchedStudent != null && exams.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = recordToExam, onCheckedChange = { recordToExam = it })
                        Text("Also save numeric mark to Classroom Exam (${matchedStudent.name})", fontSize = 13.sp)
                    }
                    if (recordToExam) {
                        ExposedDropdownMenuBox(
                            expanded = examDropdownExpanded,
                            onExpandedChange = { examDropdownExpanded = !examDropdownExpanded }
                        ) {
                            OutlinedTextField(
                                value = selectedExam?.title ?: "Select Exam",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Target Exam") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = examDropdownExpanded) },
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = examDropdownExpanded,
                                onDismissRequest = { examDropdownExpanded = false }
                            ) {
                                exams.forEach { exam ->
                                    DropdownMenuItem(
                                        text = { Text("${exam.title} (/${exam.fullMarks.toInt()})") },
                                        onClick = {
                                            selectedExam = exam
                                            examDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LinkClassroomDialog(
    classroomName: String,
    defaultClass: String,
    defaultSection: String,
    onDismiss: () -> Unit,
    onConfirm: (studentClass: String, section: String) -> Unit
) {
    var studentClass by remember { mutableStateOf(defaultClass) }
    var section by remember { mutableStateOf(defaultSection) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Link $classroomName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Only web submissions matching this exact Class and Section will appear when this classroom is active.")
                OutlinedTextField(
                    value = studentClass,
                    onValueChange = { studentClass = it },
                    label = { Text("Web Class (e.g. 11)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = section,
                    onValueChange = { section = it },
                    label = { Text("Web Section (e.g. A)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(studentClass, section) },
                enabled = studentClass.isNotBlank() && section.isNotBlank()
            ) {
                Text("Save Link")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun PushRosterDialog(
    defaultClass: String,
    defaultSection: String,
    studentCount: Int,
    onDismiss: () -> Unit,
    onConfirm: (studentClass: String, section: String) -> Unit
) {
    var studentClass by remember { mutableStateOf(defaultClass) }
    var section by remember { mutableStateOf(defaultSection) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Push Roster to Scheduled Tests") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("This will sync $studentCount students from the active classroom to the Class_Roster tab in your Scheduled Tests Google Sheet.")
                OutlinedTextField(
                    value = studentClass,
                    onValueChange = { studentClass = it },
                    label = { Text("Class (as students type it on website)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = section,
                    onValueChange = { section = it },
                    label = { Text("Section") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(studentClass, section) },
                enabled = studentClass.isNotBlank() && section.isNotBlank() && studentCount > 0
            ) {
                Text("Push $studentCount Students")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun WebSyncSettingsDialog(
    initialPracticeUrl: String,
    initialScheduledUrl: String,
    initialPracticeToken: String,
    initialScheduledToken: String,
    onDismiss: () -> Unit,
    onSave: (practiceUrl: String, scheduledUrl: String, practiceToken: String, scheduledToken: String) -> Unit
) {
    var practiceUrl by remember { mutableStateOf(initialPracticeUrl) }
    var scheduledUrl by remember { mutableStateOf(initialScheduledUrl) }
    var practiceToken by remember { mutableStateOf(initialPracticeToken) }
    var scheduledToken by remember { mutableStateOf(initialScheduledToken) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Web Sync Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = practiceUrl,
                    onValueChange = { practiceUrl = it },
                    label = { Text("Practice Web App URL") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = practiceToken,
                    onValueChange = { practiceToken = it },
                    label = { Text("Practice API Token") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = scheduledUrl,
                    onValueChange = { scheduledUrl = it },
                    label = { Text("Scheduled Tests Web App URL") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = scheduledToken,
                    onValueChange = { scheduledToken = it },
                    label = { Text("Scheduled Tests API Token") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(practiceUrl, scheduledUrl, practiceToken, scheduledToken) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun parseAnswersJson(rawJson: String): List<ParsedWebAnswer> {
    return try {
        val obj = JSONObject(rawJson)
        val keys = obj.keys().asSequence().toList().sortedBy { key ->
            key.replace(Regex("[^0-9]"), "").toIntOrNull() ?: 0
        }
        keys.map { key ->
            val value = obj.opt(key)
            if (value is JSONObject) {
                val text = value.optString("text", "")
                val urlsArray = value.optJSONArray("file_urls")
                val urls = if (urlsArray != null && urlsArray.length() > 0) {
                    (0 until urlsArray.length()).mapNotNull { idx ->
                        urlsArray.optString(idx, "").takeIf { it.isNotBlank() }
                    }
                } else {
                    listOfNotNull(
                        value.optString("file_url", "").ifBlank { value.optString("image_url", "") }.ifBlank { null }
                    )
                }
                ParsedWebAnswer(key, text, urls)
            } else {
                val str = value?.toString().orEmpty()
                val matches = Regex("https://drive\\.google\\.com/[^\\s]+").findAll(str).map { it.value }.toList()
                if (matches.isNotEmpty()) {
                    val cleanedText = matches.fold(str) { acc, u -> acc.replace(u, "") }.trim()
                    ParsedWebAnswer(key, cleanedText, matches)
                } else {
                    ParsedWebAnswer(key, str, emptyList())
                }
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}

private fun toDriveImagePreviewUrl(driveUrl: String): String? {
    val fileId = Regex("/file/d/([a-zA-Z0-9_-]+)").find(driveUrl)?.groupValues?.getOrNull(1)
        ?: Regex("[?&]id=([a-zA-Z0-9_-]+)").find(driveUrl)?.groupValues?.getOrNull(1)
    return fileId?.let { "https://drive.google.com/uc?export=view&id=$it" }
}

private fun normalizeWebClass(raw: String): String {
    val cleaned = raw.trim().replace(Regex("\\s+"), " ").lowercase()
    return Regex("\\d+").find(cleaned)?.value ?: cleaned
}

private fun extractTrailingRoll(raw: String): String {
    val trimmed = raw.trim()
    val comp = Regex("^\\d+\\s*[A-Za-z]+\\s*-\\s*(\\d+)$").matchEntire(trimmed)
    val rollPart = comp?.groupValues?.get(1) ?: trimmed
    return rollPart.trimStart('0').ifEmpty { "0" }
}

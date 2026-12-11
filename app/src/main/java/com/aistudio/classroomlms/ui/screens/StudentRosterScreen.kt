package com.aistudio.classroomlms.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.classroomlms.data.entity.ClassroomEntity
import com.aistudio.classroomlms.data.entity.StudentEntity
import com.aistudio.classroomlms.ui.components.StudentSortControl
import com.aistudio.classroomlms.ui.util.StudentSortOrder
import com.aistudio.classroomlms.ui.util.sortedByStudent

/**
 * Full student roster: view, search, add, edit, delete, and re-assign classroom.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentRosterScreen(
    students: List<StudentEntity>,
    classrooms: List<ClassroomEntity>,
    activeClassroomId: Long?,
    onBack: () -> Unit,
    onAddStudent: () -> Unit,
    onEditStudent: (StudentEntity) -> Unit,
    onDeleteStudent: (StudentEntity) -> Unit,
    onReassignClassroom: (StudentEntity, Long) -> Unit,
    onLogDiscipline: (StudentEntity) -> Unit = {},
    onImportCsv: ((Uri) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val csvPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { onImportCsv?.invoke(it) }
    }

    var searchQuery by remember { mutableStateOf("") }
    var studentSortOrder by rememberSaveable { mutableStateOf(StudentSortOrder.NAME) }
    var studentToDelete by remember { mutableStateOf<StudentEntity?>(null) }
    var studentToReassign by remember { mutableStateOf<StudentEntity?>(null) }

    val classroomMap = remember(classrooms) { classrooms.associateBy { it.id } }
    val activeClassroom = activeClassroomId?.let { classroomMap[it] }
    val isClassroomLinked = !activeClassroom?.linkedSpreadsheetId.isNullOrBlank()

    val filtered = remember(students, searchQuery, activeClassroomId, studentSortOrder) {
        students.filter { s ->
            val matchesClass = activeClassroomId == null || s.classroomId == activeClassroomId
            val q = searchQuery.trim().lowercase()
            val matchesSearch = q.isEmpty() ||
                s.name.lowercase().contains(q) ||
                s.studentNumber.lowercase().contains(q) ||
                s.email.lowercase().contains(q)
            matchesClass && matchesSearch
        }.sortedByStudent(studentSortOrder) { it }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Student Roster", fontWeight = FontWeight.Bold)
                        Text(
                            text = buildString {
                                activeClassroom?.name?.let {
                                    append(it)
                                    append(" • ")
                                }
                                append("${filtered.size} student${if (filtered.size == 1) "" else "s"}")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onImportCsv != null) {
                            IconButton(onClick = {
                                csvPickerLauncher.launch(
                                    arrayOf("text/csv", "text/comma-separated-values", "text/tab-separated-values", "text/plain", "*/*")
                                )
                            }) {
                                Icon(Icons.Default.FileUpload, contentDescription = "Import CSV Roster")
                            }
                        }
                        FilledTonalButton(
                            onClick = onAddStudent,
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isClassroomLinked) {
                item(key = "linked_banner") {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Linked to Google Sheet • 2-way sync enabled (upload pushes offline changes)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            item(key = "search_sort") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Search name, ID, or email") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        StudentSortControl(
                            order = studentSortOrder,
                            onOrderSelected = { studentSortOrder = it }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item(key = "empty_state") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.People,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (searchQuery.isNotEmpty()) "No matching students" else "No students yet",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (searchQuery.isBlank() && activeClassroomId != null) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(onClick = onAddStudent) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add student")
                                }
                            }
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { student ->
                    StudentRosterRow(
                        student = student,
                        classroomName = classroomMap[student.classroomId]?.name ?: "—",
                        canReassign = classrooms.size > 1,
                        onEdit = { onEditStudent(student) },
                        onDelete = { studentToDelete = student },
                        onReassign = { studentToReassign = student },
                        onLogDiscipline = { onLogDiscipline(student) }
                    )
                }
            }
        }
    }

    // Delete confirmation
    studentToDelete?.let { student ->
        AlertDialog(
            onDismissRequest = { studentToDelete = null },
            title = { Text("Remove student?") },
            text = {
                Text("Remove ${student.name} from the roster? Grades and attendance for this student will also be removed.")
            },
            confirmButton = {
                Button(onClick = {
                    onDeleteStudent(student)
                    studentToDelete = null
                }) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { studentToDelete = null }) { Text("Cancel") }
            }
        )
    }

    // Re-assign classroom dialog
    studentToReassign?.let { student ->
        ReassignClassroomDialog(
            student = student,
            classrooms = classrooms,
            currentClassroomId = student.classroomId,
            onDismiss = { studentToReassign = null },
            onConfirm = { newClassroomId ->
                onReassignClassroom(student, newClassroomId)
                studentToReassign = null
            }
        )
    }
}

@Composable
private fun StudentRosterRow(
    student: StudentEntity,
    classroomName: String,
    canReassign: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onReassign: () -> Unit,
    onLogDiscipline: () -> Unit = {}
) {
    var showMenu by remember { mutableStateOf(false) }
    val subtitleText = remember(student.studentNumber, student.email, classroomName) {
        listOfNotNull(
            student.studentNumber.takeIf { it.isNotBlank() }?.let { "ID: $it" },
            student.email.takeIf { it.isNotBlank() }
        ).joinToString(" • ").ifBlank { classroomName }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color(student.avatarColorHex)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = student.name.take(1).uppercase(),
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = student.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitleText,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Student actions",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Log Behavior / Discipline") },
                        onClick = {
                            showMenu = false
                            onLogDiscipline()
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Default.AddComment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    )
                    if (canReassign) {
                        DropdownMenuItem(
                            text = { Text("Re-assign class") },
                            onClick = {
                                showMenu = false
                                onReassign()
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.SwapHoriz,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Edit") },
                        onClick = {
                            showMenu = false
                            onEdit()
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Edit, contentDescription = null)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Remove", color = MaterialTheme.colorScheme.error) },
                        onClick = {
                            showMenu = false
                            onDelete()
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReassignClassroomDialog(
    student: StudentEntity,
    classrooms: List<ClassroomEntity>,
    currentClassroomId: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var selectedId by remember { mutableLongStateOf(currentClassroomId) }
    val selectedName = classrooms.find { it.id == selectedId }?.name ?: "Select class"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Re-assign classroom") },
        text = {
            Column {
                Text(
                    text = "Move ${student.name} to another classroom.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(16.dp))
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Classroom") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        classrooms.forEach { c ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "${c.name} (${c.subject})",
                                        fontWeight = if (c.id == currentClassroomId) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    selectedId = c.id
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedId) },
                enabled = selectedId != currentClassroomId
            ) {
                Text("Move student")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

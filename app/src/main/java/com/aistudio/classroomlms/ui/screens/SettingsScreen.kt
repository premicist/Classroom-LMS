package com.aistudio.classroomlms.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aistudio.classroomlms.data.database.LmsSettings
import com.aistudio.classroomlms.ui.viewmodel.SyncViewModel
import com.aistudio.classroomlms.ui.viewmodel.SettingsUiState
import com.aistudio.classroomlms.ui.viewmodel.SettingsViewModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    viewModel: SettingsViewModel,
    syncViewModel: SyncViewModel,
    googleAccountName: String?,
    googleAccountEmail: String?,
    onGoogleSignIn: () -> Unit,
    onGoogleSignOut: () -> Unit,
    onLinkGoogleSheet: () -> Unit,
    onUnlinkGoogleSheet: () -> Unit,
    onDismiss: () -> Unit
) {
    val syncUiState by syncViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    BackHandler { onDismiss() }

    var schoolName by remember(uiState.settings) { mutableStateOf(uiState.settings.schoolName) }
    var reportHeader by remember(uiState.settings) { mutableStateOf(uiState.settings.reportHeader) }
    var reportFooter by remember(uiState.settings) { mutableStateOf(uiState.settings.reportFooter) }
    var signaturePlaceholder by remember(uiState.settings) { mutableStateOf(uiState.settings.signaturePlaceholder) }
    var backgroundTemplatePath by remember(uiState.settings) { mutableStateOf(uiState.settings.backgroundTemplatePath) }
    var isLandscapeA4 by remember(uiState.settings) { mutableStateOf(uiState.settings.isLandscapeA4) }
    var isBiometricLockEnabled by remember(uiState.settings) { mutableStateOf(uiState.settings.isBiometricLockEnabled) }

    fun performSave() {
        val updatedSettings = uiState.settings.copy(
            schoolName = schoolName,
            reportHeader = reportHeader,
            reportFooter = reportFooter,
            signaturePlaceholder = signaturePlaceholder,
            backgroundTemplatePath = backgroundTemplatePath,
            isLandscapeA4 = isLandscapeA4,
            isBiometricLockEnabled = isBiometricLockEnabled
        )
        viewModel.saveSettings(updatedSettings)
        onDismiss()
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    runCatching {
                        val dir = File(context.filesDir, "templates").apply { mkdirs() }
                        val destFile = File(dir, "report_bg_${System.currentTimeMillis()}.jpg")
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            destFile.outputStream().use { output -> input.copyTo(output) }
                        } ?: return@runCatching null
                        destFile.absolutePath
                    }.getOrNull()
                }
                if (savedPath != null) {
                    backgroundTemplatePath = savedPath
                } else {
                    viewModel.showToast("Could not copy selected image")
                }
            }
        }
    }

    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = { Text("Settings Hub & Templates", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { performSave() }) {
                        Icon(Icons.Default.Save, contentDescription = "Save")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Google Sheets",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (googleAccountEmail != null) {
                            "Signed in${googleAccountName?.let { " as $it" } ?: ""} ($googleAccountEmail)"
                        } else {
                            "Not signed in. Sign-in is optional and only used for Google Sheets."
                        },
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (googleAccountEmail == null) {
                        Button(onClick = onGoogleSignIn, modifier = Modifier.fillMaxWidth()) {
                            Text("Sign in with Google")
                        }
                    } else {
                        OutlinedButton(onClick = onGoogleSignOut, modifier = Modifier.fillMaxWidth()) {
                            Text("Sign out of Google Sheets")
                        }
                    }

                    HorizontalDivider()

                    val classroom = syncUiState.activeClassroom
                    Text(
                        text = classroom?.let { "Class: ${it.name}" } ?: "No active class",
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (classroom?.linkedSpreadsheetId.isNullOrBlank()) {
                            "No spreadsheet linked."
                        } else {
                            "A Google Sheet is linked to this class."
                        },
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        if (com.aistudio.classroomlms.ui.viewmodel.SyncViewModel.SHEETS_DOWNLOAD_ENABLED) {
                            "Download imports Sheets data to this device. Upload exports local classroom records to the linked Sheet."
                        } else {
                            "Upload exports local classroom records to the linked Sheet. Download is temporarily paused until v1.8.0 to protect local data."
                        },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onLinkGoogleSheet,
                        enabled = classroom != null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (classroom?.linkedSpreadsheetId.isNullOrBlank()) "Link spreadsheet" else "Change spreadsheet")
                    }
                    if (!classroom?.linkedSpreadsheetId.isNullOrBlank()) {
                        TextButton(
                            onClick = onUnlinkGoogleSheet,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Unlink spreadsheet")
                        }
                    }

                    if (com.aistudio.classroomlms.ui.viewmodel.SyncViewModel.SHEETS_DOWNLOAD_ENABLED) {
                        Button(
                            onClick = { classroom?.id?.let(syncViewModel::downloadFromSheet) },
                            enabled = googleAccountEmail != null &&
                                !classroom?.linkedSpreadsheetId.isNullOrBlank() &&
                                !syncUiState.isTransferRunning,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (syncUiState.isDownloading) "Downloading…" else "Download from Sheet")
                        }
                        Text(
                            text = syncUiState.lastDownloadResult?.let { "Last download: $it" }
                                ?: "No download recorded yet.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = { classroom?.id?.let(syncViewModel::uploadToSheet) },
                        enabled = googleAccountEmail != null &&
                            !classroom?.linkedSpreadsheetId.isNullOrBlank() &&
                            !syncUiState.isTransferRunning,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (syncUiState.isUploading) "Uploading…" else "Upload to Sheet")
                    }
                    Text(
                        text = syncUiState.lastUploadResult?.let { "Last upload: $it" }
                            ?: "No upload recorded yet.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    syncUiState.transferProgressMessage?.let { progress ->
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(progress, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            // SECTION 1: EXAM, REPORT & PORTFOLIO TEMPLATE CUSTOMIZATION
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Exam, Report & Portfolio Templates",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Create Exam Marks Templates, customize headers, footers, and upload background A4 images for official PDF exports.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = schoolName,
                        onValueChange = { schoolName = it },
                        label = { Text("Institution / School Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = reportHeader,
                        onValueChange = { reportHeader = it },
                        label = { Text("Default Report Header Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = reportFooter,
                        onValueChange = { reportFooter = it },
                        label = { Text("Default Report Footer Text") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = signaturePlaceholder,
                        onValueChange = { signaturePlaceholder = it },
                        label = { Text("Signature Line Placeholder") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Create Exam Marks Template (PDF Background Overlay)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Upload a designed A4 school letterhead or marksheet layout. Exam results will be overlaid onto this image.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(onClick = {
                            imagePickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }) {
                            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Upload Background")
                        }

                        if (backgroundTemplatePath != null) {
                            Text(
                                text = "Background Selected",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Text(
                                text = "No background image",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("A4 Orientation: ${if (isLandscapeA4) "Landscape" else "Portrait"}", fontSize = 13.sp)
                        Switch(
                            checked = isLandscapeA4,
                            onCheckedChange = { isLandscapeA4 = it }
                        )
                    }
                }
            }

            // SECTION 2: GRADING RULES & TERM WEIGHTING INFO
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Grading Rules & Term Weighting",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Term weighting (Homework/Quiz, Project, and Exam percentages) is configured directly in Academic → Gradebook → Term Weighting so it stays synced with your live gradebook.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // SECTION 3: SECURITY & STUDENT DATA PRIVACY
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Security & Student Data Privacy",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Require device biometric authentication (Fingerprint / Face ID / Screen PIN) when opening Classroom LMS to safeguard student grades, disciplinary records, and guardian contact details.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Biometric / Screen PIN Lock", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = if (isBiometricLockEnabled) "Enabled — Authenticate on app launch" else "Disabled — Instant access without lock",
                                fontSize = 12.sp,
                                color = if (isBiometricLockEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isBiometricLockEnabled,
                            onCheckedChange = { isBiometricLockEnabled = it }
                        )
                    }

                    HorizontalDivider()

                    var showDeleteBiometricsDialog by remember { mutableStateOf(false) }
                    Text(
                        text = "On-Device Facial Recognition",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Face templates are computed and stored locally in the encrypted database on this device only. They are never uploaded or included in JSON backups.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showDeleteBiometricsDialog = true },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Text("Delete Face Data", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://prempokhrel.com.np/privacy-policy"))
                                runCatching { context.startActivity(intent) }
                                    .onFailure { viewModel.showToast("Could not open Privacy Policy link") }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Privacy Policy", fontSize = 12.sp)
                        }
                    }

                    if (showDeleteBiometricsDialog) {
                        AlertDialog(
                            onDismissRequest = { showDeleteBiometricsDialog = false },
                            title = { Text("Delete all face data?") },
                            text = {
                                Text("This permanently deletes all saved student facial recognition templates from this device. Student photos and attendance records are not affected.")
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        showDeleteBiometricsDialog = false
                                        viewModel.deleteAllFaceEmbeddings()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                ) {
                                    Text("Delete All")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showDeleteBiometricsDialog = false }) {
                                    Text("Cancel")
                                }
                            }
                        )
                    }
                }
            }

            Button(
                onClick = { performSave() },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Save All Settings & Rules", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}

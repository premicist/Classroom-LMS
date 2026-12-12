package com.aistudio.classroomlms.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.media.AudioManager
import android.media.ToneGenerator
import android.util.Size
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as ComposeSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.classroomlms.ui.viewmodel.FaceAttendanceViewModel
import com.aistudio.classroomlms.ui.viewmodel.FaceOverlayState
import java.util.concurrent.Executors
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun FaceAttendanceScreen(
    classroomId: Long,
    classroomName: String,
    selectedDate: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    faceViewModel: FaceAttendanceViewModel = hiltViewModel()
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val uiState by faceViewModel.uiState.collectAsStateWithLifecycle()

    val consentPrefs = remember(context) {
        context.getSharedPreferences("biometric_disclosure_prefs", android.content.Context.MODE_PRIVATE)
    }
    var biometricDisclosureAccepted by remember {
        mutableStateOf(consentPrefs.getBoolean("accepted_v1", false))
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var useFrontCamera by remember { mutableStateOf(false) }
    var previewViewSize by remember { mutableStateOf(IntSize.Zero) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(classroomId, selectedDate, biometricDisclosureAccepted) {
        if (biometricDisclosureAccepted) {
            faceViewModel.startSession(classroomId, selectedDate)
        }
    }

    LaunchedEffect(biometricDisclosureAccepted) {
        if (biometricDisclosureAccepted && !hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (!biometricDisclosureAccepted) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = onBack,
            title = { Text("On-Device Facial Recognition Notice") },
            text = {
                Text(
                    "Face Attendance processes camera frames strictly on this device to match enrolled student portraits for attendance. " +
                        "Biometric templates are stored inside your encrypted local database, never uploaded to any server, and never included in JSON backups. " +
                        "You can delete all face templates anytime in Settings → Security & Student Data Privacy.\n\n" +
                        "By continuing, you confirm you have appropriate school/guardian permission to use facial recognition."
                )
            },
            confirmButton = {
                Button(onClick = {
                    consentPrefs.edit().putBoolean("accepted_v1", true).apply()
                    biometricDisclosureAccepted = true
                }) {
                    Text("I Understand & Continue")
                }
            },
            dismissButton = {
                TextButton(onClick = onBack) {
                    Text("Cancel")
                }
            }
        )
        return
    }

    // Reuse a single ToneGenerator for the lifetime of this screen
    val toneGenerator = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 45) }.getOrNull()
    }
    DisposableEffect(Unit) {
        onDispose {
            try {
                toneGenerator?.release()
            } catch (_: Exception) {
            }
        }
    }

    // Play subtle haptic + beep on each new auto-mark
    LaunchedEffect(uiState.autoMarkEventCounter) {
        if (uiState.autoMarkEventCounter > 0) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            try {
                toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 120)
            } catch (_: Exception) {
                // Ignore if audio is unavailable
            }
        }
    }

    val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) {
        onDispose { analyzerExecutor.shutdown() }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (!hasCameraPermission) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Camera permission is required for Face Attendance.",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                    Text("Grant Camera Permission")
                }
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = onBack) {
                    Text("Back to Attendance", color = Color.White.copy(alpha = 0.8f))
                }
            }
        } else {
            val previewView = remember {
                PreviewView(context).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
            }

            DisposableEffect(useFrontCamera, lifecycleOwner) {
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                val listener = Runnable {
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.setSurfaceProvider(previewView.surfaceProvider)
                        }
                        val resolutionSelector = ResolutionSelector.Builder()
                            .setResolutionStrategy(
                                ResolutionStrategy(
                                    Size(640, 480),
                                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                )
                            )
                            .build()
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .setResolutionSelector(resolutionSelector)
                            .build()

                        analysis.setAnalyzer(analyzerExecutor) { imageProxy ->
                            val bitmap = imageProxy.toRotatedBitmap(mirror = useFrontCamera)
                            imageProxy.close()
                            if (bitmap != null) {
                                faceViewModel.processFrame(bitmap)
                            }
                        }

                        val selector = if (useFrontCamera) {
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        } else {
                            CameraSelector.DEFAULT_BACK_CAMERA
                        }

                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
                    } catch (_: Exception) {
                        // Camera bind error handled silently
                    }
                }
                cameraProviderFuture.addListener(listener, ContextCompat.getMainExecutor(context))
                onDispose {
                    try {
                        if (cameraProviderFuture.isDone) {
                            cameraProviderFuture.get().unbindAll()
                        }
                    } catch (_: Exception) {
                    }
                }
            }

            AndroidView(
                factory = { previewView },
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { previewViewSize = it }
            )

            // Face bounding-box overlay (FILL_CENTER coordinate mapping)
            val vw = previewViewSize.width.toFloat().coerceAtLeast(1f)
            val vh = previewViewSize.height.toFloat().coerceAtLeast(1f)
            val fw = uiState.frameWidth.toFloat().coerceAtLeast(1f)
            val fh = uiState.frameHeight.toFloat().coerceAtLeast(1f)
            val scale = max(vw / fw, vh / fh)
            val offsetX = (vw - fw * scale) / 2f
            val offsetY = (vh - fh * scale) / 2f

            Canvas(modifier = Modifier.fillMaxSize()) {
                for (face in uiState.overlayFaces) {
                    val left = face.rect.left * scale + offsetX
                    val top = face.rect.top * scale + offsetY
                    val width = face.rect.width() * scale
                    val height = face.rect.height() * scale
                    val color = when (face.state) {
                        FaceOverlayState.JUST_MARKED, FaceOverlayState.ALREADY_PRESENT -> Color(0xFF22C55E)
                        FaceOverlayState.CHECKING -> Color(0xFFFACC15)
                        FaceOverlayState.BAD_POSE -> Color(0xFFF97316)
                        FaceOverlayState.UNKNOWN -> Color(0xFF94A3B8)
                    }
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(left, top),
                        size = ComposeSize(width, height),
                        cornerRadius = CornerRadius(18f, 18f),
                        style = Stroke(width = 6f)
                    )
                }
            }

            // Label pills above each detected face
            for (face in uiState.overlayFaces) {
                val left = (face.rect.left * scale + offsetX).roundToInt().coerceAtLeast(12)
                val top = (face.rect.top * scale + offsetY - 70f).roundToInt().coerceAtLeast(120)
                val bgColor = when (face.state) {
                    FaceOverlayState.JUST_MARKED -> Color(0xFF16A34A)
                    FaceOverlayState.ALREADY_PRESENT -> Color(0xFF15803D)
                    FaceOverlayState.CHECKING -> Color(0xFFCA8A04)
                    FaceOverlayState.BAD_POSE -> Color(0xFFEA580C)
                    FaceOverlayState.UNKNOWN -> Color(0xFF475569)
                }
                Surface(
                    color = bgColor.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.padding(
                        start = 0.dp
                    ).offsetPx(left, top)
                ) {
                    Text(
                        text = face.label,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = classroomName,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "$selectedDate • ${uiState.enrolledCount}/${uiState.totalStudents} faces ready",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = Color(0xFF16A34A).copy(alpha = 0.9f),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        text = "${uiState.presentCount} / ${uiState.totalStudents}",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                IconButton(
                    onClick = { useFrontCamera = !useFrontCamera },
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                ) {
                    Icon(Icons.Default.Cameraswitch, contentDescription = "Switch Camera", tint = Color.White)
                }
            }
        }

        // Bottom Controls & Undo Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!uiState.isModelAvailable) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Face model missing (assets/mobilefacenet.tflite).",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (uiState.isEnrolling) {
                Surface(
                    color = Color.Black.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Indexing student portraits (${uiState.enrollDone}/${uiState.enrollTotal})...",
                                color = Color.White,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        val progress = if (uiState.enrollTotal > 0) {
                            uiState.enrollDone.toFloat() / uiState.enrollTotal.toFloat()
                        } else 0f
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            uiState.pendingOverrideConfirmation?.let { pending ->
                AlertDialog(
                    onDismissRequest = { faceViewModel.dismissPendingOverride() },
                    title = { Text("Confirm Attendance Change") },
                    text = {
                        Text(
                            "${pending.studentName} is currently marked ${pending.existingRecord.status.name}. " +
                                "Change their status to PRESENT?"
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = { faceViewModel.confirmPendingOverride() }) {
                            Text("Mark Present")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { faceViewModel.dismissPendingOverride() }) {
                            Text("Keep ${pending.existingRecord.status.name}")
                        }
                    }
                )
            }

            uiState.lastAutoMark?.let { last ->
                Surface(
                    color = Color(0xFF14532D).copy(alpha = 0.94f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Marked Present: ${last.studentName}",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { faceViewModel.undoLastMark() }) {
                            Icon(Icons.Default.Undo, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Undo", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (uiState.statusMessage != null || (!uiState.isEnrolling && uiState.enrolledCount < uiState.totalStudents)) {
                Surface(
                    color = Color.Black.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = uiState.statusMessage
                                ?: "${uiState.totalStudents - uiState.enrolledCount} student(s) not indexed yet.",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { faceViewModel.syncPortraits() }) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sync", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

private fun Modifier.offsetPx(x: Int, y: Int): Modifier =
    this.offset { IntOffset(x, y) }

private fun ImageProxy.toRotatedBitmap(mirror: Boolean): Bitmap? {
    return try {
        val raw = toBitmap()
        val rotation = imageInfo.rotationDegrees.toFloat()
        if (rotation == 0f && !mirror) {
            raw
        } else {
            val matrix = Matrix().apply {
                if (rotation != 0f) postRotate(rotation)
                if (mirror) postScale(-1f, 1f, raw.width / 2f, raw.height / 2f)
            }
            val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
            if (rotated !== raw) raw.recycle()
            rotated
        }
    } catch (_: Exception) {
        null
    }
}

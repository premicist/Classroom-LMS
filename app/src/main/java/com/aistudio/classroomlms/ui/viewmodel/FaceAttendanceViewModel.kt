package com.aistudio.classroomlms.ui.viewmodel

import android.graphics.Bitmap
import android.graphics.Rect
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aistudio.classroomlms.data.dao.AttendanceDao
import com.aistudio.classroomlms.data.dao.StudentDao
import com.aistudio.classroomlms.data.dao.StudentFaceEmbeddingDao
import com.aistudio.classroomlms.data.database.PreferencesManager
import com.aistudio.classroomlms.data.entity.AttendanceRecordEntity
import com.aistudio.classroomlms.data.entity.AttendanceStatus
import com.aistudio.classroomlms.data.entity.StudentEntity
import com.aistudio.classroomlms.data.face.FaceEmbeddingEngine
import com.aistudio.classroomlms.data.face.FaceEnrollmentReport
import com.aistudio.classroomlms.data.face.FaceEnrollmentRepository
import com.aistudio.classroomlms.domain.face.FaceCandidate
import com.aistudio.classroomlms.domain.face.FaceConfirmationTracker
import com.aistudio.classroomlms.domain.face.FaceEmbeddingMath
import com.aistudio.classroomlms.domain.face.FaceMatchResult
import com.aistudio.classroomlms.domain.face.FaceMatcher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

enum class FaceOverlayState {
    ALREADY_PRESENT,
    JUST_MARKED,
    CHECKING,
    UNKNOWN,
    BAD_POSE
}

data class FaceOverlayBox(
    val rect: Rect,
    val label: String,
    val state: FaceOverlayState
)

data class LastAutoMark(
    val studentId: Long,
    val studentName: String,
    val previousRecord: AttendanceRecordEntity?,
    val timestampMs: Long
)

data class PendingAttendanceOverride(
    val studentId: Long,
    val studentName: String,
    val existingRecord: AttendanceRecordEntity,
    val timestampMs: Long
)

data class FaceAttendanceUiState(
    val isModelAvailable: Boolean = true,
    val isEnrolling: Boolean = false,
    val enrollDone: Int = 0,
    val enrollTotal: Int = 0,
    val enrollmentReport: FaceEnrollmentReport? = null,
    val totalStudents: Int = 0,
    val enrolledCount: Int = 0,
    val presentCount: Int = 0,
    val frameWidth: Int = 1,
    val frameHeight: Int = 1,
    val overlayFaces: List<FaceOverlayBox> = emptyList(),
    val lastAutoMark: LastAutoMark? = null,
    val pendingOverrideConfirmation: PendingAttendanceOverride? = null,
    val autoMarkEventCounter: Int = 0,
    val statusMessage: String? = null
)

@HiltViewModel
class FaceAttendanceViewModel @Inject constructor(
    private val studentDao: StudentDao,
    private val attendanceDao: AttendanceDao,
    private val embeddingDao: StudentFaceEmbeddingDao,
    private val embeddingEngine: FaceEmbeddingEngine,
    private val enrollmentRepository: FaceEnrollmentRepository,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(FaceAttendanceUiState())
    val uiState: StateFlow<FaceAttendanceUiState> = _uiState.asStateFlow()

    private val matcher = FaceMatcher(threshold = FaceMatcher.DEFAULT_THRESHOLD)
    private val tracker = FaceConfirmationTracker(requiredConsecutiveFrames = 3, windowMs = 2_000L)
    private val isProcessing = AtomicBoolean(false)

    private var activeClassroomId: Long? = null
    private var activeDate: String = ""
    private var sessionJob: Job? = null
    @Volatile private var currentStudents: List<StudentEntity> = emptyList()
    @Volatile private var currentCandidates: List<FaceCandidate> = emptyList()
    @Volatile private var currentAttendanceByStudent: Map<Long, AttendanceRecordEntity> = emptyMap()
    private val justMarkedUntilMs = ConcurrentHashMap<Long, Long>()

    fun startSession(classroomId: Long, date: String) {
        if (activeClassroomId == classroomId && activeDate == date) return
        activeClassroomId = classroomId
        activeDate = date
        tracker.reset()
        justMarkedUntilMs.clear()

        val modelOk = embeddingEngine.isModelAvailable()
        _uiState.update { it.copy(isModelAvailable = modelOk, overlayFaces = emptyList(), lastAutoMark = null) }

        sessionJob?.cancel()
        sessionJob = viewModelScope.launch {
            combine(
                studentDao.getStudentsByClassroom(classroomId),
                embeddingDao.getEmbeddingsForClassroom(classroomId),
                attendanceDao.getAttendanceForClassroom(classroomId)
            ) { students, embeddings, allAttendance ->
                Triple(students, embeddings, allAttendance)
            }.collect { (students, embeddings, allAttendance) ->
                currentStudents = students
                val studentById = students.associateBy { it.id }
                currentCandidates = embeddings.mapNotNull { emb ->
                    val student = studentById[emb.studentId] ?: return@mapNotNull null
                    FaceCandidate(
                        studentId = student.id,
                        name = student.name,
                        embedding = FaceEmbeddingMath.byteArrayToFloatArray(emb.embedding)
                    )
                }
                val dateRecords = allAttendance.filter { it.date == activeDate }
                currentAttendanceByStudent = dateRecords.associateBy { it.studentId }
                val presentCount = dateRecords.count { it.status == AttendanceStatus.PRESENT }

                _uiState.update { state ->
                    state.copy(
                        totalStudents = students.size,
                        enrolledCount = currentCandidates.size,
                        presentCount = presentCount
                    )
                }
            }
        }

        if (modelOk) {
            viewModelScope.launch(Dispatchers.IO) {
                val clearedByUser = preferencesManager.faceTemplatesClearedFlow.first()
                if (!clearedByUser) {
                    syncPortraits()
                } else {
                    _uiState.update {
                        it.copy(statusMessage = "Face templates were deleted. Tap Sync to re-enroll from student photos.")
                    }
                }
            }
        }
    }

    fun syncPortraits() {
        val classroomId = activeClassroomId ?: return
        if (_uiState.value.isEnrolling) return

        viewModelScope.launch(Dispatchers.IO) {
            preferencesManager.setFaceTemplatesCleared(false)
            val students = studentDao.getStudentsByClassroomOnce(classroomId)
            _uiState.update {
                it.copy(
                    isEnrolling = true,
                    enrollDone = 0,
                    enrollTotal = students.size,
                    statusMessage = null
                )
            }
            val report = enrollmentRepository.enrollFromPortraits(
                classroomId = classroomId,
                students = students,
                onProgress = { done, total ->
                    _uiState.update { it.copy(enrollDone = done, enrollTotal = total) }
                }
            )
            val summary = buildString {
                if (report.enrolledNow > 0) append("Indexed ${report.enrolledNow} portrait(s). ")
                if (report.failedNames.isNotEmpty()) append("${report.failedNames.size} photo(s) had no clear face. ")
                if (report.missingPortraitCount > 0) append("${report.missingPortraitCount} student(s) missing photo.")
            }.trim().ifBlank { null }

            _uiState.update {
                it.copy(
                    isEnrolling = false,
                    enrollmentReport = report,
                    statusMessage = summary
                )
            }
        }
    }

    fun processFrame(bitmap: Bitmap) {
        if (!isProcessing.compareAndSet(false, true)) {
            bitmap.recycle()
            return
        }
        viewModelScope.launch(Dispatchers.Default) {
            try {
                val now = System.currentTimeMillis()
                tracker.pruneStale(now)
                justMarkedUntilMs.entries.removeAll { (_, until) -> now > until }

                val width = bitmap.width
                val height = bitmap.height
                val detected = embeddingEngine.detectAndEmbed(bitmap)
                val overlays = mutableListOf<FaceOverlayBox>()

                for (face in detected) {
                    if (!face.poseAcceptable || face.embedding == null) {
                        overlays.add(FaceOverlayBox(face.boundingBox, "Look straight", FaceOverlayState.BAD_POSE))
                        continue
                    }

                    when (val result = matcher.match(face.embedding, currentCandidates)) {
                        is FaceMatchResult.Unknown -> {
                            overlays.add(FaceOverlayBox(face.boundingBox, "Unknown", FaceOverlayState.UNKNOWN))
                        }
                        is FaceMatchResult.Matched -> {
                            val existing = currentAttendanceByStudent[result.studentId]
                            val alreadyPresent = existing?.status == AttendanceStatus.PRESENT
                            val isJustMarked = justMarkedUntilMs.containsKey(result.studentId)

                            when {
                                isJustMarked -> {
                                    overlays.add(
                                        FaceOverlayBox(
                                            face.boundingBox,
                                            "${result.name} ✓ Present",
                                            FaceOverlayState.JUST_MARKED
                                        )
                                    )
                                }
                                alreadyPresent -> {
                                    overlays.add(
                                        FaceOverlayBox(
                                            face.boundingBox,
                                            "${result.name} (Present)",
                                            FaceOverlayState.ALREADY_PRESENT
                                        )
                                    )
                                }
                                tracker.recordHit(result.studentId, now) -> {
                                    if (existing != null && existing.status != AttendanceStatus.PRESENT) {
                                        // Require explicit teacher confirmation before overriding Absent/Late/Excused
                                        if (_uiState.value.pendingOverrideConfirmation?.studentId != result.studentId) {
                                            _uiState.update {
                                                it.copy(
                                                    pendingOverrideConfirmation = PendingAttendanceOverride(
                                                        studentId = result.studentId,
                                                        studentName = result.name,
                                                        existingRecord = existing,
                                                        timestampMs = now
                                                    )
                                                )
                                            }
                                        }
                                        overlays.add(
                                            FaceOverlayBox(
                                                face.boundingBox,
                                                "${result.name} (${existing.status.name})",
                                                FaceOverlayState.CHECKING
                                            )
                                        )
                                    } else {
                                        autoMarkPresent(result.studentId, result.name, existing, now)
                                        overlays.add(
                                            FaceOverlayBox(
                                                face.boundingBox,
                                                "${result.name} ✓ Present",
                                                FaceOverlayState.JUST_MARKED
                                            )
                                        )
                                    }
                                }
                                else -> {
                                    overlays.add(
                                        FaceOverlayBox(
                                            face.boundingBox,
                                            "${result.name}...",
                                            FaceOverlayState.CHECKING
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                _uiState.update {
                    it.copy(
                        frameWidth = width.coerceAtLeast(1),
                        frameHeight = height.coerceAtLeast(1),
                        overlayFaces = overlays
                    )
                }
            } finally {
                bitmap.recycle()
                isProcessing.set(false)
            }
        }
    }

    private suspend fun autoMarkPresent(
        studentId: Long,
        studentName: String,
        previousRecord: AttendanceRecordEntity?,
        nowMs: Long
    ) {
        val classroomId = activeClassroomId ?: return
        val date = activeDate
        if (date.isBlank()) return

        justMarkedUntilMs[studentId] = nowMs + JUST_MARKED_BADGE_MS

        if (previousRecord != null) {
            attendanceDao.updateAttendanceRecord(
                previousRecord.copy(status = AttendanceStatus.PRESENT)
            )
        } else {
            attendanceDao.insertAttendanceRecord(
                AttendanceRecordEntity(
                    classroomId = classroomId,
                    studentId = studentId,
                    date = date,
                    status = AttendanceStatus.PRESENT,
                    remarks = "Face scan"
                )
            )
        }

        _uiState.update {
            it.copy(
                lastAutoMark = LastAutoMark(
                    studentId = studentId,
                    studentName = studentName,
                    previousRecord = previousRecord,
                    timestampMs = nowMs
                ),
                autoMarkEventCounter = it.autoMarkEventCounter + 1
            )
        }
    }

    fun undoLastMark() {
        val last = _uiState.value.lastAutoMark ?: return
        val date = activeDate
        justMarkedUntilMs.remove(last.studentId)
        tracker.reset()

        viewModelScope.launch(Dispatchers.IO) {
            val current = currentAttendanceByStudent[last.studentId]
            if (last.previousRecord != null) {
                attendanceDao.updateAttendanceRecord(last.previousRecord)
            } else if (current != null && current.date == date) {
                attendanceDao.deleteAttendanceRecord(current)
            }
            _uiState.update { it.copy(lastAutoMark = null) }
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun confirmPendingOverride() {
        val pending = _uiState.value.pendingOverrideConfirmation ?: return
        _uiState.update { it.copy(pendingOverrideConfirmation = null) }
        viewModelScope.launch(Dispatchers.IO) {
            autoMarkPresent(pending.studentId, pending.studentName, pending.existingRecord, System.currentTimeMillis())
        }
    }

    fun dismissPendingOverride() {
        tracker.reset()
        _uiState.update { it.copy(pendingOverrideConfirmation = null) }
    }

    companion object {
        private const val JUST_MARKED_BADGE_MS = 3_500L
    }
}

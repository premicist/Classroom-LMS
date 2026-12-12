package com.aistudio.classroomlms.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aistudio.classroomlms.data.dao.ClassroomDao
import com.aistudio.classroomlms.data.dao.ExamDao
import com.aistudio.classroomlms.data.dao.StudentDao
import com.aistudio.classroomlms.data.dao.WebSubmissionDao
import com.aistudio.classroomlms.data.database.PreferencesManager
import com.aistudio.classroomlms.data.entity.ClassroomEntity
import com.aistudio.classroomlms.data.entity.ExamEntity
import com.aistudio.classroomlms.data.entity.ExamMarkEntity
import com.aistudio.classroomlms.data.entity.StudentEntity
import com.aistudio.classroomlms.data.entity.WebSubmissionEntity
import com.aistudio.classroomlms.data.repository.WebExamSyncRepository
import com.aistudio.classroomlms.util.SafeLogger
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

enum class WebSourceFilter(val label: String) {
    ALL("All"),
    PRACTICE("Practice"),
    SCHEDULED("Scheduled Tests")
}

data class WebReviewUiState(
    val submissions: List<WebSubmissionEntity> = emptyList(),
    val sourceFilter: WebSourceFilter = WebSourceFilter.ALL,
    val searchQuery: String = "",
    val activeClassroom: ClassroomEntity? = null,
    val linkedWebClass: String = "",
    val linkedWebSection: String = "",
    val classroomExams: List<ExamEntity> = emptyList(),
    val classroomStudents: List<StudentEntity> = emptyList(),
    val selectedSubmission: WebSubmissionEntity? = null,
    val practiceUrl: String = PreferencesManager.DEFAULT_PRACTICE_URL,
    val scheduledUrl: String = PreferencesManager.DEFAULT_SCHEDULED_URL,
    val practiceToken: String = "",
    val scheduledToken: String = "",
    val isSyncing: Boolean = false,
    val isPushingRoster: Boolean = false,
    val isSavingGrade: Boolean = false,
    val isPublishingResults: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class WebReviewViewModel @Inject constructor(
    private val webSyncRepository: WebExamSyncRepository,
    private val webSubmissionDao: WebSubmissionDao,
    private val classroomDao: ClassroomDao,
    private val examDao: ExamDao,
    private val studentDao: StudentDao,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(WebReviewUiState())
    val uiState: StateFlow<WebReviewUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val classroomDataFlow = preferencesManager.activeClassroomIdFlow.flatMapLatest { classroomId ->
                if (classroomId != null) {
                    combine(
                        classroomDao.getClassroomById(classroomId),
                        examDao.getExamsForClassroom(classroomId),
                        studentDao.getStudentsByClassroom(classroomId),
                        preferencesManager.classroomWebMappingFlow(classroomId)
                    ) { classroom, exams, students, mapping ->
                        Quadruple(classroom, exams, students, mapping)
                    }
                } else {
                    flowOf(Quadruple(null, emptyList(), emptyList(), "" to ""))
                }
            }

            val tokensFlow = combine(
                preferencesManager.webPracticeTokenFlow,
                preferencesManager.webScheduledTokenFlow
            ) { pToken, sToken -> pToken to sToken }

            combine(
                webSubmissionDao.getAllSubmissions(),
                classroomDataFlow,
                preferencesManager.webPracticeUrlFlow,
                preferencesManager.webScheduledUrlFlow,
                tokensFlow
            ) { submissions, (classroom, exams, students, mapping), practiceUrl, scheduledUrl, (practiceToken, scheduledToken) ->
                WebReviewUiState(
                    submissions = submissions,
                    sourceFilter = _uiState.value.sourceFilter,
                    searchQuery = _uiState.value.searchQuery,
                    activeClassroom = classroom,
                    linkedWebClass = mapping.first,
                    linkedWebSection = mapping.second,
                    classroomExams = exams,
                    classroomStudents = students,
                    selectedSubmission = _uiState.value.selectedSubmission?.let { sel ->
                        submissions.find { it.id == sel.id } ?: sel
                    },
                    practiceUrl = practiceUrl,
                    scheduledUrl = scheduledUrl,
                    practiceToken = practiceToken,
                    scheduledToken = scheduledToken,
                    isSyncing = _uiState.value.isSyncing,
                    isPushingRoster = _uiState.value.isPushingRoster,
                    isSavingGrade = _uiState.value.isSavingGrade,
                    isPublishingResults = _uiState.value.isPublishingResults,
                    statusMessage = _uiState.value.statusMessage,
                    errorMessage = _uiState.value.errorMessage
                )
            }.collect { next ->
                _uiState.value = next
            }
        }
    }

    fun setSourceFilter(filter: WebSourceFilter) {
        _uiState.update { it.copy(sourceFilter = filter) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun openSubmission(submission: WebSubmissionEntity) {
        _uiState.update { it.copy(selectedSubmission = submission, errorMessage = null, statusMessage = null) }
    }

    fun closeSubmission() {
        _uiState.update { it.copy(selectedSubmission = null) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    fun saveWebConfig(
        practiceUrl: String,
        scheduledUrl: String,
        practiceToken: String,
        scheduledToken: String
    ) {
        viewModelScope.launch {
            preferencesManager.saveWebSyncConfig(practiceUrl, scheduledUrl, practiceToken, scheduledToken)
            _uiState.update { it.copy(statusMessage = "Web sync settings saved.", errorMessage = null) }
        }
    }

    fun linkClassroomToWeb(studentClass: String, section: String) {
        val classroomId = _uiState.value.activeClassroom?.id ?: return
        viewModelScope.launch {
            preferencesManager.saveClassroomWebMapping(classroomId, studentClass, section)
            _uiState.update {
                it.copy(
                    statusMessage = "Classroom linked to Class ${studentClass.trim()} · Section ${section.trim()}.",
                    errorMessage = null
                )
            }
        }
    }

    fun syncAllSubmissions() {
        val state = _uiState.value
        if (state.isSyncing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, statusMessage = null, errorMessage = null) }
            val practiceRes = webSyncRepository.fetchPracticeSubmissions(state.practiceUrl, state.practiceToken)
            val scheduledRes = webSyncRepository.fetchScheduledSubmissions(state.scheduledUrl, state.scheduledToken)

            val pCount = practiceRes.getOrNull()
            val sCount = scheduledRes.getOrNull()
            val errors = listOfNotNull(practiceRes.exceptionOrNull()?.message, scheduledRes.exceptionOrNull()?.message)

            if (errors.isEmpty()) {
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        statusMessage = "Synced ${pCount ?: 0} practice & ${sCount ?: 0} scheduled submissions."
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        errorMessage = errors.joinToString(" | ")
                    )
                }
            }
        }
    }

    fun pushRosterToWeb(studentClass: String, section: String) {
        val state = _uiState.value
        if (state.isPushingRoster) return
        val students = state.classroomStudents
        if (students.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "No students in the active classroom to sync.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isPushingRoster = true, statusMessage = null, errorMessage = null) }
            val result = webSyncRepository.syncRosterToWeb(
                scheduledUrl = state.scheduledUrl,
                token = state.scheduledToken,
                studentClass = studentClass,
                section = section,
                students = students
            )
            result.onSuccess { count ->
                state.activeClassroom?.id?.let { cid ->
                    preferencesManager.saveClassroomWebMapping(cid, studentClass, section)
                }
                _uiState.update {
                    it.copy(
                        isPushingRoster = false,
                        statusMessage = "Pushed $count students ($studentClass - $section) to Scheduled Tests roster."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isPushingRoster = false, errorMessage = err.message ?: "Roster sync failed")
                }
            }
        }
    }

    fun saveGradeAndOptionalExamMark(
        submission: WebSubmissionEntity,
        grade: String,
        remarks: String,
        targetExamId: Long?,
        targetStudentId: Long?
    ) {
        val state = _uiState.value
        if (state.isSavingGrade) return
        val scriptUrl = if (submission.sourceType == "PRACTICE") state.practiceUrl else state.scheduledUrl
        val token = if (submission.sourceType == "PRACTICE") state.practiceToken else state.scheduledToken

        viewModelScope.launch {
            try {
                val numericMark = grade.trim().toDoubleOrNull()
                if (targetExamId != null && targetStudentId != null && numericMark != null) {
                    val targetExam = withContext(Dispatchers.IO) {
                        examDao.getAllExamsOnce().find { it.id == targetExamId }
                    }
                    if (targetExam != null && (numericMark < 0.0 || numericMark > targetExam.fullMarks)) {
                        _uiState.update {
                            it.copy(
                                isSavingGrade = false,
                                errorMessage = "Mark $numericMark is out of range (0–${targetExam.fullMarks}) for ${targetExam.title}."
                            )
                        }
                        return@launch
                    }
                }

                _uiState.update { it.copy(isSavingGrade = true, statusMessage = null, errorMessage = null) }
                val sheetRes = webSyncRepository.saveGradeToSheet(
                    scriptUrl = scriptUrl,
                    token = token,
                    submission = submission,
                    grade = grade,
                    remarks = remarks
                )

                var examSaveError: String? = null
                if (targetExamId != null && targetStudentId != null && numericMark != null) {
                    runCatching {
                        withContext(Dispatchers.IO) {
                            val existing = examDao.getMarksForExamOnce(targetExamId)
                                .find { it.studentId == targetStudentId }
                            if (existing != null) {
                                examDao.updateMark(
                                    existing.copy(
                                        marksObtained = numericMark,
                                        remarks = remarks.trim(),
                                        isAbsent = false,
                                        updatedAt = System.currentTimeMillis()
                                    )
                                )
                            } else {
                                examDao.insertMark(
                                    ExamMarkEntity(
                                        examId = targetExamId,
                                        studentId = targetStudentId,
                                        marksObtained = numericMark,
                                        remarks = remarks.trim(),
                                        isAbsent = false
                                    )
                                )
                            }
                        }
                    }.onFailure { err ->
                        SafeLogger.e("WebReviewViewModel", "Failed to save exam mark locally", err)
                        examSaveError = err.message ?: "Failed to save mark to Exam Markbook."
                    }
                }

                sheetRes.onSuccess {
                    if (examSaveError != null) {
                        _uiState.update {
                            it.copy(
                                isSavingGrade = false,
                                errorMessage = "Saved to Sheet, but Exam Markbook update failed: $examSaveError"
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isSavingGrade = false,
                                selectedSubmission = null,
                                errorMessage = null,
                                statusMessage = "Saved grade to Google Sheet" +
                                    if (targetExamId != null && numericMark != null) " & Exam Markbook." else "."
                            )
                        }
                    }
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(isSavingGrade = false, errorMessage = err.message ?: "Failed to save grade")
                    }
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                SafeLogger.e("WebReviewViewModel", "Unexpected error saving web review grade", e)
                _uiState.update {
                    it.copy(isSavingGrade = false, errorMessage = e.message ?: "Unexpected error while saving grade.")
                }
            }
        }
    }

    fun publishTestResults(testId: String, published: Boolean = true) {
        val state = _uiState.value
        if (state.isPublishingResults) return
        viewModelScope.launch {
            _uiState.update { it.copy(isPublishingResults = true, statusMessage = null, errorMessage = null) }
            val res = webSyncRepository.publishResults(
                scheduledUrl = state.scheduledUrl,
                token = state.scheduledToken,
                testId = testId,
                published = published
            )
            res.onSuccess {
                _uiState.update {
                    it.copy(
                        isPublishingResults = false,
                        statusMessage = if (published) {
                            "Published Top-10 results for $testId to the website!"
                        } else {
                            "Unpublished results for $testId."
                        }
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isPublishingResults = false,
                        errorMessage = err.message ?: "Failed to publish results"
                    )
                }
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

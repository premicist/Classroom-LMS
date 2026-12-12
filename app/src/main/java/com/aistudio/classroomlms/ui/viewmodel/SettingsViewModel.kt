package com.aistudio.classroomlms.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aistudio.classroomlms.BuildConfig
import com.aistudio.classroomlms.data.database.AppDatabase
import com.aistudio.classroomlms.data.database.LmsSettings
import com.aistudio.classroomlms.data.database.PreferencesManager
import com.aistudio.classroomlms.data.entity.ClassScheduleEntity
import com.aistudio.classroomlms.data.repository.DatabaseBackupManager
import com.aistudio.classroomlms.data.repository.UpdateInfo
import com.aistudio.classroomlms.data.repository.UpdateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar
import javax.inject.Inject

data class SettingsUiState(
    val settings: LmsSettings = LmsSettings(),
    val isCheckingForUpdates: Boolean = false,
    val updateInfo: UpdateInfo? = null,
    val isUpdateDialogOpen: Boolean = false,
    val isDownloadingUpdate: Boolean = false,
    val updateDownloadProgress: Float = 0f,
    val downloadedApkPath: String? = null,
    val updateDownloadError: String? = null,
    val userNotificationMessage: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val application: Application,
    private val preferencesManager: PreferencesManager,
    private val database: AppDatabase,
    private val updateRepository: UpdateRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val backupManager by lazy { DatabaseBackupManager(application, database) }

    init {
        viewModelScope.launch {
            preferencesManager.settingsFlow.collect { settings ->
                _uiState.update { state ->
                    state.copy(settings = settings)
                }
            }
        }
    }

    fun saveSettings(settings: LmsSettings) {
        viewModelScope.launch {
            try {
                preferencesManager.saveSettings(settings)
                showToast("Settings & Templates Saved Successfully!")
            } catch (e: Exception) {
                showToast("Failed to save settings")
            }
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = backupManager.exportDatabaseBackup(uri)
            result.onSuccess {
                _uiState.update { it.copy(userNotificationMessage = "Backup exported successfully!") }
            }.onFailure { e ->
                _uiState.update { it.copy(userNotificationMessage = "Failed to export backup: ${e.message}") }
            }
        }
    }

    fun restoreBackup(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = backupManager.importDatabaseBackup(uri)
            result.onSuccess {
                val classrooms = database.classroomDao().getAllClassroomsOnce()
                if (classrooms.isNotEmpty()) {
                    preferencesManager.saveActiveClassroomId(classrooms.first().id)
                } else {
                    preferencesManager.saveActiveClassroomId(null)
                }
                _uiState.update { it.copy(userNotificationMessage = "Database restored successfully!") }
            }.onFailure { e ->
                _uiState.update { it.copy(userNotificationMessage = "Restore failed: ${e.message}") }
            }
        }
    }

    fun checkForUpdates(isManual: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingForUpdates = true) }
            val result = updateRepository.checkLatestRelease()
            result.onSuccess { updateInfo ->
                _uiState.update {
                    it.copy(
                        isCheckingForUpdates = false,
                        updateInfo = updateInfo,
                        isUpdateDialogOpen = updateInfo.isUpdateAvailable
                    )
                }
                if (!updateInfo.isUpdateAvailable && isManual) {
                    showToast("Classroom LMS is up to date (${updateInfo.currentVersionName})")
                }
            }.onFailure { error ->
                _uiState.update { it.copy(isCheckingForUpdates = false) }
                if (isManual) {
                    showToast("Unable to check for updates: ${error.localizedMessage ?: "Network error"}")
                }
            }
        }
    }

    fun deleteAllFaceEmbeddings() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                database.studentFaceEmbeddingDao().deleteAll()
                preferencesManager.setFaceTemplatesCleared(true)
                _uiState.update { it.copy(userNotificationMessage = "All face recognition templates deleted.") }
            } catch (e: Exception) {
                _uiState.update { it.copy(userNotificationMessage = "Failed to delete face templates.") }
            }
        }
    }

    fun downloadAndPrepareUpdate() {
        if (!BuildConfig.SELF_UPDATE_ENABLED) {
            _uiState.update {
                it.copy(
                    updateDownloadError = "In-app APK updates are disabled for Google Play builds. Please update via Google Play."
                )
            }
            return
        }
        val info = _uiState.value.updateInfo ?: return
        if (_uiState.value.isDownloadingUpdate) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloadingUpdate = true,
                    updateDownloadProgress = 0f,
                    downloadedApkPath = null,
                    updateDownloadError = null
                )
            }
            val destFile = File(application.cacheDir, "updates/classroom_lms_update.apk")
            val result = updateRepository.downloadApk(
                downloadUrl = info.downloadUrl,
                destinationFile = destFile,
                expectedSha256 = info.sha256
            ) { progress ->
                _uiState.update { it.copy(updateDownloadProgress = progress) }
            }
            result.onSuccess { file ->
                _uiState.update {
                    it.copy(
                        isDownloadingUpdate = false,
                        updateDownloadProgress = 1f,
                        downloadedApkPath = file.absolutePath
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isDownloadingUpdate = false,
                        updateDownloadError = error.localizedMessage ?: "Download failed"
                    )
                }
            }
        }
    }

    fun closeUpdateDialog() {
        _uiState.update {
            it.copy(
                isUpdateDialogOpen = false,
                isDownloadingUpdate = false,
                updateDownloadProgress = 0f,
                downloadedApkPath = null,
                updateDownloadError = null
            )
        }
    }

    suspend fun getTodayClassesSummary(): Pair<Boolean, String> {
        val cal = Calendar.getInstance()
        val dayOfWeek = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "MONDAY"
            Calendar.TUESDAY -> "TUESDAY"
            Calendar.WEDNESDAY -> "WEDNESDAY"
            Calendar.THURSDAY -> "THURSDAY"
            Calendar.FRIDAY -> "FRIDAY"
            Calendar.SATURDAY -> "SATURDAY"
            Calendar.SUNDAY -> "SUNDAY"
            else -> "MONDAY"
        }
        if (dayOfWeek == "SATURDAY" || dayOfWeek == "SUNDAY") {
            return Pair(true, "Today is Holiday, Relax")
        }
        return withContext(Dispatchers.IO) {
            val masterSchedules = database.classScheduleDao().getAllSchedulesOnce()
            val todaySchedules = masterSchedules
                .filter { it.dayOfWeek.equals(dayOfWeek, ignoreCase = true) }
                .distinctBy { "${it.classroomName}_${it.startMinutes}" }
                .sortedBy { it.startMinutes }
            if (todaySchedules.isEmpty()) {
                Pair(false, "No classes today.")
            } else {
                val formatted = todaySchedules.joinToString(", ") { entry ->
                    "\"${entry.classroomName}\" @ ${entry.startTime}"
                }
                Pair(true, formatted)
            }
        }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(userNotificationMessage = message) }
    }

    fun clearToast() {
        _uiState.update { it.copy(userNotificationMessage = null) }
    }
}

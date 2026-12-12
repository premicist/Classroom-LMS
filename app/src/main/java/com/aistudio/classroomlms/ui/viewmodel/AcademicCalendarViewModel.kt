package com.aistudio.classroomlms.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aistudio.classroomlms.data.dao.AcademicEventDao
import com.aistudio.classroomlms.data.entity.AcademicEventCategory
import com.aistudio.classroomlms.data.entity.AcademicEventEntity
import com.aistudio.classroomlms.data.repository.AcademicCalendarJsonCodec
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class AcademicCalendarUiState(
    val events: List<AcademicEventEntity> = emptyList(),
    val selectedCategory: AcademicEventCategory? = null,
    val isAddEditDialogOpen: Boolean = false,
    val editingEvent: AcademicEventEntity? = null,
    val prefillDate: String = "",
    val userNotificationMessage: String? = null
)

@HiltViewModel
class AcademicCalendarViewModel @Inject constructor(
    private val academicEventDao: AcademicEventDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(AcademicCalendarUiState())
    val uiState: StateFlow<AcademicCalendarUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            academicEventDao.getAllEvents().collect { list ->
                _uiState.update { it.copy(events = list) }
            }
        }
    }

    fun selectCategoryFilter(category: AcademicEventCategory?) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun openAddEvent(prefillDate: String = "") {
        _uiState.update { it.copy(isAddEditDialogOpen = true, editingEvent = null, prefillDate = prefillDate) }
    }

    fun openEditEvent(event: AcademicEventEntity) {
        _uiState.update { it.copy(isAddEditDialogOpen = true, editingEvent = event, prefillDate = "") }
    }

    fun closeDialog() {
        _uiState.update { it.copy(isAddEditDialogOpen = false, editingEvent = null, prefillDate = "") }
    }

    fun saveEvent(event: AcademicEventEntity) {
        viewModelScope.launch {
            try {
                if (event.id == 0L) {
                    academicEventDao.insertEvent(event)
                    showToast("Academic event added")
                } else {
                    academicEventDao.updateEvent(event)
                    showToast("Academic event updated")
                }
                closeDialog()
            } catch (e: Exception) {
                showToast("Failed to save event: ${e.message ?: "Unknown error"}")
            }
        }
    }

    fun deleteEvent(event: AcademicEventEntity) {
        viewModelScope.launch {
            try {
                academicEventDao.deleteEvent(event)
                showToast("Event removed")
            } catch (e: Exception) {
                showToast("Failed to delete event")
            }
        }
    }

    fun importCalendarJson(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val rawJson = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: throw IllegalStateException("Could not open selected file.")
                }
                val parsed = AcademicCalendarJsonCodec.decode(rawJson).getOrElse { error ->
                    showToast("Import failed: ${error.message ?: "Invalid calendar file"}")
                    return@launch
                }
                val added = withContext(Dispatchers.IO) {
                    val existingKeys = academicEventDao.getAllEventsOnce()
                        .map { Triple(it.title.trim(), it.startDate, it.endDate) }
                        .toSet()
                    val missing = parsed.filter {
                        Triple(it.title.trim(), it.startDate, it.endDate) !in existingKeys
                    }
                    if (missing.isNotEmpty()) {
                        academicEventDao.insertEventsSync(missing)
                    }
                    missing.size
                }
                val skipped = parsed.size - added
                showToast(
                    when {
                        added > 0 && skipped > 0 -> "Imported $added event(s) ($skipped already existed)"
                        added > 0 -> "Imported $added calendar event(s)"
                        else -> "All ${parsed.size} event(s) are already in the calendar"
                    }
                )
            } catch (e: Exception) {
                showToast("Import failed: ${e.message ?: "Unknown error"}")
            }
        }
    }

    fun exportCalendarJson(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val count = withContext(Dispatchers.IO) {
                    val events = academicEventDao.getAllEventsOnce()
                    val json = AcademicCalendarJsonCodec.encode(events)
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
                        ?: throw IllegalStateException("Could not write to selected file.")
                    events.size
                }
                showToast("Exported $count calendar event(s)")
            } catch (e: Exception) {
                showToast("Export failed: ${e.message ?: "Unknown error"}")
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

package com.aistudio.classroomlms.fake

import android.content.Context
import com.aistudio.classroomlms.data.database.LmsSettings
import com.aistudio.classroomlms.data.database.PreferencesManager
import com.aistudio.classroomlms.data.entity.TermWeightConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakePreferencesManager(context: Context) : PreferencesManager(context) {

    val activeClassroomIdState = MutableStateFlow<Long?>(null)
    val settingsState = MutableStateFlow(LmsSettings())
    val termWeightConfigState = MutableStateFlow(TermWeightConfig())

    override val activeClassroomIdFlow: Flow<Long?> = activeClassroomIdState
    override val settingsFlow: Flow<LmsSettings> = settingsState
    override val termWeightConfigFlow: Flow<TermWeightConfig> = termWeightConfigState

    override suspend fun saveActiveClassroomId(id: Long?) {
        activeClassroomIdState.value = id
    }

    override suspend fun saveSettings(settings: LmsSettings) {
        settingsState.value = settings
    }

    override suspend fun saveTermWeightConfig(config: TermWeightConfig) {
        termWeightConfigState.value = config
    }
}

package com.gunplan.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gunplan.app.GunPlanApp
import com.gunplan.app.data.AppData
import com.gunplan.app.data.HourlyTask
import com.gunplan.app.data.ImportantEvent
import com.gunplan.app.data.StudyBlock
import com.gunplan.app.data.ThemeMode
import com.gunplan.app.sync.GitHubGistSync
import com.gunplan.app.sync.SyncConfig
import com.gunplan.app.sync.SyncDirection
import com.gunplan.app.ui.util.DateTimeUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class AppTab(val label: String) {
    HOME("Ana Sayfa"),
    DAILY("Günlük"),
    STUDY("Ders Programı"),
    EVENTS("Önemli Günler")
}

class GunPlanViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as GunPlanApp).repository
    private val gistSync = GitHubGistSync(application)

    val appData: StateFlow<AppData> = repository.data

    private val _selectedTab = MutableStateFlow(AppTab.HOME)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _selectedDateIso = MutableStateFlow(DateTimeUtils.todayIso())
    val selectedDateIso: StateFlow<String> = _selectedDateIso.asStateFlow()

    private val _selectedStudyDay = MutableStateFlow(LocalDate.now().dayOfWeek.value)
    val selectedStudyDay: StateFlow<Int> = _selectedStudyDay.asStateFlow()

    private val _syncConfig = MutableStateFlow(gistSync.loadConfig())
    val syncConfig: StateFlow<SyncConfig> = _syncConfig.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private var autoSyncJob: Job? = null

    init {
        repository.onLocalDataChanged = {
            scheduleAutoSync()
        }
        // Smart sync on startup if configured
        if (_syncConfig.value.isConfigured && _syncConfig.value.autoSync) {
            syncNow(SyncDirection.SMART)
        }
    }

    private fun scheduleAutoSync() {
        val cfg = _syncConfig.value
        if (!cfg.isConfigured || !cfg.autoSync) return
        autoSyncJob?.cancel()
        autoSyncJob = viewModelScope.launch {
            delay(1_500L)
            syncNow(SyncDirection.SMART)
        }
    }

    fun saveSyncConfigAndSync(
        token: String,
        gistId: String,
        autoSync: Boolean,
        onComplete: (Boolean, String) -> Unit
    ) {
        gistSync.saveConfig(token, gistId, autoSync)
        _syncConfig.value = gistSync.loadConfig()
        syncNow(SyncDirection.SMART, onComplete)
    }

    fun updateAutoSync(enabled: Boolean) {
        val current = _syncConfig.value
        gistSync.saveConfig(current.token, current.gistId, enabled)
        _syncConfig.value = gistSync.loadConfig()
    }

    fun disconnectCloudSync() {
        autoSyncJob?.cancel()
        gistSync.clearConfig()
        _syncConfig.value = gistSync.loadConfig()
    }

    fun syncNow(
        direction: SyncDirection = SyncDirection.SMART,
        onComplete: ((Boolean, String) -> Unit)? = null
    ) {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                val result = gistSync.sync(appData.value, direction)
                if (result.success && result.updatedData != null) {
                    repository.applyCloudData(result.updatedData)
                }
                _syncConfig.value = gistSync.loadConfig()
                onComplete?.invoke(result.success, result.message)
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun selectDate(dateIso: String) {
        _selectedDateIso.value = dateIso
    }

    fun selectStudyDay(dayOfWeek: Int) {
        _selectedStudyDay.value = dayOfWeek.coerceIn(1, 7)
    }

    fun setThemeMode(mode: ThemeMode) {
        repository.setThemeMode(mode)
    }

    fun toggleDarkLight() {
        val next = when (appData.value.themeMode) {
            ThemeMode.DARK -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.SYSTEM -> ThemeMode.LIGHT
        }
        repository.setThemeMode(next)
    }

    // Hourly Tasks
    fun saveHourlyTask(task: HourlyTask) = repository.upsertHourlyTask(task)
    fun toggleHourlyTask(id: String) = repository.toggleHourlyTask(id)
    fun deleteHourlyTask(id: String) = repository.deleteHourlyTask(id)

    // Important Events
    fun saveImportantEvent(event: ImportantEvent) = repository.upsertImportantEvent(event)
    fun toggleImportantEvent(id: String) = repository.toggleImportantEventDone(id)
    fun deleteImportantEvent(id: String) = repository.deleteImportantEvent(id)

    // Study Blocks
    fun saveStudyBlock(block: StudyBlock) = repository.upsertStudyBlock(block)
    fun addStudyBlocksForDays(template: StudyBlock, days: List<Int>) =
        repository.addStudyBlocksForDays(template, days)
    fun toggleStudyBlock(id: String, dateIso: String) =
        repository.toggleStudyBlockCompleted(id, dateIso)
    fun deleteStudyBlock(id: String) = repository.deleteStudyBlock(id)
    fun copyStudyDay(fromDay: Int, toDay: Int) = repository.copyStudyDay(fromDay, toDay)

    // Backup & Restore
    fun exportBackupJson(): String = repository.exportJson()
    fun importBackupJson(raw: String): Result<AppData> = repository.importJson(raw)
}

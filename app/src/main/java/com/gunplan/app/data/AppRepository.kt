package com.gunplan.app.data

import android.content.Context
import com.gunplan.app.notifications.NotificationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

class AppRepository(private val context: Context) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val dataFile: File
        get() = File(context.filesDir, "gunplan_data.json")

    private val lock = Any()

    private val _data = MutableStateFlow(loadFromDisk())
    val data: StateFlow<AppData> = _data.asStateFlow()

    var onLocalDataChanged: (() -> Unit)? = null

    private fun loadFromDisk(): AppData {
        return try {
            if (!dataFile.exists()) {
                AppData(lastUpdatedMillis = 0L)
            } else {
                val raw = dataFile.readText(Charsets.UTF_8)
                if (raw.isBlank()) AppData(lastUpdatedMillis = 0L) else json.decodeFromString<AppData>(raw)
            }
        } catch (_: Exception) {
            AppData(lastUpdatedMillis = 0L)
        }
    }

    private fun saveToDisk(newData: AppData, preserveTimestamp: Boolean = false, triggerSync: Boolean = true) {
        synchronized(lock) {
            val updated = if (preserveTimestamp) {
                newData
            } else {
                newData.copy(lastUpdatedMillis = System.currentTimeMillis())
            }
            val tmpFile = File(context.filesDir, "gunplan_data.json.tmp")
            tmpFile.writeText(json.encodeToString(updated), Charsets.UTF_8)
            if (dataFile.exists()) {
                dataFile.delete()
            }
            if (!tmpFile.renameTo(dataFile)) {
                dataFile.writeText(json.encodeToString(updated), Charsets.UTF_8)
                tmpFile.delete()
            }
            _data.value = updated
            NotificationHelper.rescheduleAll(context, updated)
        }
        if (triggerSync) {
            onLocalDataChanged?.invoke()
        }
    }

    fun applyCloudData(remoteData: AppData) {
        saveToDisk(remoteData, preserveTimestamp = true, triggerSync = false)
    }

    fun setThemeMode(mode: ThemeMode) {
        saveToDisk(_data.value.copy(themeMode = mode))
    }

    // --- Hourly Tasks ---
    fun upsertHourlyTask(task: HourlyTask) {
        val current = _data.value.hourlyTasks.toMutableList()
        val idx = current.indexOfFirst { it.id == task.id }
        if (idx >= 0) current[idx] = task else current.add(task)
        saveToDisk(_data.value.copy(hourlyTasks = current))
    }

    fun toggleHourlyTask(taskId: String) {
        val updated = _data.value.hourlyTasks.map {
            if (it.id == taskId) it.copy(isCompleted = !it.isCompleted) else it
        }
        saveToDisk(_data.value.copy(hourlyTasks = updated))
    }

    fun deleteHourlyTask(taskId: String) {
        val updated = _data.value.hourlyTasks.filterNot { it.id == taskId }
        saveToDisk(_data.value.copy(hourlyTasks = updated))
    }

    // --- Important Events ---
    fun upsertImportantEvent(event: ImportantEvent) {
        val current = _data.value.importantEvents.toMutableList()
        val idx = current.indexOfFirst { it.id == event.id }
        if (idx >= 0) current[idx] = event else current.add(event)
        saveToDisk(_data.value.copy(importantEvents = current))
    }

    fun toggleImportantEventDone(eventId: String) {
        val updated = _data.value.importantEvents.map {
            if (it.id == eventId) it.copy(isDone = !it.isDone) else it
        }
        saveToDisk(_data.value.copy(importantEvents = updated))
    }

    fun deleteImportantEvent(eventId: String) {
        val updated = _data.value.importantEvents.filterNot { it.id == eventId }
        saveToDisk(_data.value.copy(importantEvents = updated))
    }

    // --- Study Blocks ---
    fun upsertStudyBlock(block: StudyBlock) {
        val current = _data.value.studyBlocks.toMutableList()
        val idx = current.indexOfFirst { it.id == block.id }
        if (idx >= 0) current[idx] = block else current.add(block)
        saveToDisk(_data.value.copy(studyBlocks = current))
    }

    fun addStudyBlocksForDays(template: StudyBlock, days: List<Int>) {
        val current = _data.value.studyBlocks.toMutableList()
        days.distinct().forEach { day ->
            current.add(
                template.copy(
                    id = UUID.randomUUID().toString(),
                    dayOfWeek = day
                )
            )
        }
        saveToDisk(_data.value.copy(studyBlocks = current))
    }

    fun toggleStudyBlockCompleted(blockId: String, dateIso: String) {
        val updated = _data.value.studyBlocks.map { block ->
            if (block.id == blockId) {
                val dates = block.completedDates.toMutableList()
                if (dates.contains(dateIso)) {
                    dates.remove(dateIso)
                } else {
                    dates.add(dateIso)
                }
                block.copy(completedDates = dates)
            } else block
        }
        saveToDisk(_data.value.copy(studyBlocks = updated))
    }

    fun deleteStudyBlock(blockId: String) {
        val updated = _data.value.studyBlocks.filterNot { it.id == blockId }
        saveToDisk(_data.value.copy(studyBlocks = updated))
    }

    fun copyStudyDay(fromDayOfWeek: Int, toDayOfWeek: Int) {
        if (fromDayOfWeek == toDayOfWeek) return
        val source = _data.value.studyBlocks.filter { it.dayOfWeek == fromDayOfWeek }
        if (source.isEmpty()) return
        val current = _data.value.studyBlocks.toMutableList()
        source.forEach { block ->
            current.add(
                block.copy(
                    id = UUID.randomUUID().toString(),
                    dayOfWeek = toDayOfWeek,
                    completedDates = emptyList()
                )
            )
        }
        saveToDisk(_data.value.copy(studyBlocks = current))
    }

    // --- Backup & Restore ---
    fun exportJson(): String {
        return json.encodeToString(_data.value)
    }

    fun importJson(rawJson: String): Result<AppData> {
        return try {
            val parsed = json.decodeFromString<AppData>(rawJson)
            saveToDisk(parsed)
            Result.success(parsed)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun rescheduleNotifications() {
        NotificationHelper.rescheduleAll(context, _data.value)
    }
}

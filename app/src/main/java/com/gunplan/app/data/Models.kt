package com.gunplan.app.data

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class ThemeMode(val label: String) {
    DARK("Koyu"),
    LIGHT("Açık"),
    SYSTEM("Sistem")
}

@Serializable
enum class TaskCategory(val label: String, val colorHex: Long) {
    WORK("İş", 0xFF3B82F6),
    STUDY("Ders", 0xFF8B5CF6),
    SPORT("Spor", 0xFF10B981),
    PERSONAL("Kişisel", 0xFFF59E0B),
    HEALTH("Sağlık", 0xFFEC4899),
    PROJECT("Proje", 0xFF06B6D4),
    OTHER("Diğer", 0xFF64748B)
}

@Serializable
enum class EventPriority(val label: String, val colorHex: Long) {
    CRITICAL("Kritik", 0xFFEF4444),
    HIGH("Yüksek", 0xFFF97316),
    MEDIUM("Orta", 0xFF6366F1),
    LOW("Düşük", 0xFF10B981)
}

@Serializable
data class HourlyTask(
    val id: String = UUID.randomUUID().toString(),
    val dateIso: String,
    val startMinute: Int,
    val endMinute: Int,
    val title: String,
    val notes: String = "",
    val category: TaskCategory = TaskCategory.PERSONAL,
    val isCompleted: Boolean = false,
    val reminderEnabled: Boolean = true,
    val reminderMinutesBefore: Int = 10
)

@Serializable
data class ImportantEvent(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val notes: String = "",
    val dateIso: String,
    val timeMinute: Int = 9 * 60,
    val priority: EventPriority = EventPriority.HIGH,
    val category: TaskCategory = TaskCategory.PERSONAL,
    val isDone: Boolean = false,
    val reminderEnabled: Boolean = true,
    val reminderHoursBefore: Int = 24
)

@Serializable
data class StudyBlock(
    val id: String = UUID.randomUUID().toString(),
    val dayOfWeek: Int, // 1 = Pazartesi .. 7 = Pazar
    val startMinute: Int,
    val endMinute: Int,
    val subject: String,
    val topic: String = "",
    val colorHex: Long = 0xFF8B5CF6,
    val reminderEnabled: Boolean = true,
    val reminderMinutesBefore: Int = 10,
    val completedDates: List<String> = emptyList()
)

@Serializable
data class AppData(
    val version: Int = 1,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val hourlyTasks: List<HourlyTask> = emptyList(),
    val importantEvents: List<ImportantEvent> = emptyList(),
    val studyBlocks: List<StudyBlock> = emptyList(),
    val lastUpdatedMillis: Long = System.currentTimeMillis()
)

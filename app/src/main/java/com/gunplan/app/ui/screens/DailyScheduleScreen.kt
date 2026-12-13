package com.gunplan.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gunplan.app.data.HourlyTask
import com.gunplan.app.data.TaskCategory
import com.gunplan.app.ui.components.CategoryBadge
import com.gunplan.app.ui.components.EmptyStateCard
import com.gunplan.app.ui.components.SimpleDatePickerDialog
import com.gunplan.app.ui.components.color
import com.gunplan.app.ui.util.DateTimeUtils
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun DailyScheduleScreen(
    selectedDateIso: String,
    allTasks: List<HourlyTask>,
    onSelectDate: (String) -> Unit,
    onAddTaskAtMinute: (Int) -> Unit,
    onEditTask: (HourlyTask) -> Unit,
    onToggleTask: (String) -> Unit
) {
    val selectedDate = DateTimeUtils.parseDate(selectedDateIso)
    val today = LocalDate.now()
    val isToday = selectedDate == today
    val currentHour = LocalTime.now().hour

    var selectedCategory by remember { mutableStateOf<TaskCategory?>(null) }
    var showFull24Hours by remember { mutableStateOf(true) }
    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        SimpleDatePickerDialog(
            initialDateIso = selectedDateIso,
            onDismiss = { showDatePicker = false },
            onConfirm = { onSelectDate(it); showDatePicker = false }
        )
    }

    val dayTasksAll = allTasks
        .filter { it.dateIso == selectedDateIso }
        .sortedBy { it.startMinute }
    val dayTasks = if (selectedCategory == null) {
        dayTasksAll
    } else {
        dayTasksAll.filter { it.category == selectedCategory }
    }

    val completedCount = dayTasksAll.count { it.isCompleted }
    val completionRatio = if (dayTasksAll.isEmpty()) 0f else completedCount.toFloat() / dayTasksAll.size

    // 7-day strip centered around selectedDate (Monday..Sunday of selectedDate's week)
    val mondayOfWeek = selectedDate.minusDays((selectedDate.dayOfWeek.value - 1).toLong())
    val weekDates = (0..6).map { mondayOfWeek.plusDays(it.toLong()) }

    val listState = rememberLazyListState()
    LaunchedEffect(showFull24Hours) {
        if (showFull24Hours) {
            val scrollTarget = if (isToday) (currentHour - 1).coerceAtLeast(0) else 7
            listState.scrollToItem(scrollTarget)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Header + Calendar jump
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Günlük Program",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = DateTimeUtils.formatTurkishDateFull(selectedDate),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!isToday) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .clickable { onSelectDate(DateTimeUtils.todayIso()) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Bugün",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = "Tarih Seç",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Week Day Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                weekDates.forEach { date ->
                    val iso = DateTimeUtils.formatIso(date)
                    val isSel = iso == selectedDateIso
                    val isDayToday = date == today
                    val hasTasks = allTasks.any { it.dateIso == iso }
                    Column(
                        modifier = Modifier
                            .width(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                when {
                                    isSel -> MaterialTheme.colorScheme.primary
                                    isDayToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                    else -> Color.Transparent
                                }
                            )
                            .clickable { onSelectDate(iso) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = DateTimeUtils.dayNameShort(date.dayOfWeek.value),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${date.dayOfMonth}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        !hasTasks -> Color.Transparent
                                        isSel -> MaterialTheme.colorScheme.onPrimary
                                        else -> MaterialTheme.colorScheme.primary
                                    }
                                )
                        )
                    }
                }
            }

            // Progress Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LinearProgressIndicator(
                    progress = { completionRatio },
                    modifier = Modifier
                        .weight(1f)
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
                Text(
                    text = if (dayTasksAll.isEmpty()) "0 görev" else "$completedCount/${dayTasksAll.size} (%${(completionRatio * 100).toInt()})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Mode toggle + Category filter row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = showFull24Hours,
                    onClick = { showFull24Hours = !showFull24Hours },
                    label = { Text(if (showFull24Hours) "24 Saat Çizelgesi" else "Planlı Bloklar") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("Tümü") }
                )
                TaskCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(cat.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = cat.color().copy(alpha = 0.2f),
                            selectedLabelColor = cat.color()
                        )
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Content: 24-hour timeline OR compact list
        if (showFull24Hours) {
            val tasksByHour = dayTasks.groupBy { (it.startMinute / 60).coerceIn(0, 23) }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items((0..23).toList(), key = { it }) { hour ->
                    val slotTasks = tasksByHour[hour].orEmpty()
                    val isCurrentHour = isToday && hour == currentHour
                    HourSlotRow(
                        hour = hour,
                        isCurrentHour = isCurrentHour,
                        tasks = slotTasks,
                        onClickEmptySlot = { onAddTaskAtMinute(hour * 60) },
                        onToggleTask = onToggleTask,
                        onEditTask = onEditTask
                    )
                }
                item { Spacer(modifier = Modifier.height(84.dp)) }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (dayTasks.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Schedule,
                            title = "Bu gün için planlı görev yok",
                            subtitle = "Sağ alttaki + butonuna veya 24 saat çizelgesinde istediğin saate dokunarak görev ekleyebilirsin.",
                            actionLabel = "+ Saatlik Görev Ekle",
                            onAction = { onAddTaskAtMinute(9 * 60) }
                        )
                    }
                } else {
                    items(dayTasks, key = { it.id }) { task ->
                        HourlyTaskCard(
                            task = task,
                            onToggle = { onToggleTask(task.id) },
                            onClick = { onEditTask(task) }
                        )
                    }
                }
                item { Spacer(modifier = Modifier.height(84.dp)) }
            }
        }
    }
}

@Composable
private fun HourSlotRow(
    hour: Int,
    isCurrentHour: Boolean,
    tasks: List<HourlyTask>,
    onClickEmptySlot: () -> Unit,
    onToggleTask: (String) -> Unit,
    onEditTask: (HourlyTask) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(
            modifier = Modifier
                .width(54.dp)
                .padding(top = 6.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = "%02d:00".format(hour),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isCurrentHour) FontWeight.ExtraBold else FontWeight.Medium,
                color = if (isCurrentHour) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (isCurrentHour) {
                Text(
                    text = "ŞİMDİ",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HorizontalDivider(
                thickness = if (isCurrentHour) 2.dp else 0.75.dp,
                color = if (isCurrentHour) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            )

            if (tasks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onClickEmptySlot)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Saat %02d:00 için ekle".format(hour),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f)
                        )
                    }
                }
            } else {
                tasks.forEach { task ->
                    HourlyTaskCard(
                        task = task,
                        onToggle = { onToggleTask(task.id) },
                        onClick = { onEditTask(task) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HourlyTaskCard(
    task: HourlyTask,
    onToggle: () -> Unit,
    onClick: () -> Unit
) {
    val accent = task.category.color()
    val duration = (task.endMinute - task.startMinute).coerceAtLeast(15)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (task.isCompleted) MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.surfaceContainer
            )
            .border(1.dp, accent.copy(alpha = if (task.isCompleted) 0.18f else 0.35f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .width(5.dp)
                .height(44.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(accent.copy(alpha = if (task.isCompleted) 0.4f else 1f))
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "${DateTimeUtils.formatMinute(task.startMinute)} - ${DateTimeUtils.formatMinute(task.endMinute)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent
                )
                Text(
                    text = "• ${DateTimeUtils.formatDuration(duration)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (task.reminderEnabled) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            Text(
                text = task.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CategoryBadge(category = task.category)
                if (task.notes.isNotBlank()) {
                    Text(
                        text = task.notes,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (task.isCompleted) accent else Color.Transparent)
                .border(2.dp, if (task.isCompleted) accent else MaterialTheme.colorScheme.outline, CircleShape)
                .clickable(onClick = onToggle),
            contentAlignment = Alignment.Center
        ) {
            if (task.isCompleted) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Tamamlandı",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
